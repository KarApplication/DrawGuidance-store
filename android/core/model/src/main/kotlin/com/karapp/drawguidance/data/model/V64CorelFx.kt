package com.karapp.drawguidance.data.model

import com.karapp.drawguidance.data.model.V56Bool.P
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * v64 K3 vektörel çizimin CorelDRAW tarzı vektör efektleri (Nesne › Efektler). Saf hesap; iOS `V64CorelFx.swift` ile aynı.
 *
 * - Karışım (blend): iki nesne arasında ara şekiller (biçim, renk, kalınlık, opaklık geçişli).
 * - Kontur (contour): içe ya da dışa eş aralıklı kopyalar, renk son renge geçer.
 * - Bozma (distort): it-çek, fermuar, burgu; canlı efekt ([VectorEffect], sonradan değiştirilir ya da kaldırılır).
 * - Gölge, iç gölge, blok gölge, ekstrüzyon (yan yüzler ışığa göre gölgeli), eğim (bevel), mercek, saydamlık.
 * - Zarf, perspektif ve PowerClip uygulamadaki zarf, bozma dönüşümü ve kırpma maskesini kullanır (arayüzde bağlanır).
 *
 * Üretilen parçalar kaynakla aynı gruba alınır (kaynak grupta değilse yeni grup); tek geri alma adımıdır.
 */
object V64CorelFx {
    enum class Kind {
        BLEND, CONTOUR, PUSH_PULL, ZIPPER, TWISTER, DROP_SHADOW, INNER_SHADOW, BLOCK_SHADOW, EXTRUDE, BEVEL, LENS, TRANSPARENCY,
        ENVELOPE, PERSPECTIVE, POWERCLIP,
    }

    enum class Lens { TINT, BRIGHTEN, INVERT, MAGNIFY, TRANSPARENT }
    enum class Fade { UNIFORM, LINEAR, RADIAL }

    /**
     * Ayarlar: [steps] adım (karışım, kontur), [distance] aralık (kontur, eğim genişliği), [dx]/[dy] kayma (gölgeler,
     * ekstrüzyon derinliği), [colorHex] renk (gölge, kontur son rengi, mercek rengi), [opacity] (gölge, mercek, saydamlık
     * başı), [feather] gölge yumuşaklığı (px), [inward] konturda içe, [light] ışık açısı (derece; eğim ve ekstrüzyon),
     * [amount] bozma miktarı (-1..1), [detail] bozma sıklığı, [lens], [magnify] büyütme, [fade] saydamlık türü, [angle]
     * doğrusal saydamlığın açısı.
     */
    data class Params(
        val steps: Int = 8,
        val distance: Float = 12f,
        val dx: Float = 14f,
        val dy: Float = 14f,
        val colorHex: String = "#000000",
        val opacity: Float = 0.45f,
        val feather: Float = 0f,
        val inward: Boolean = false,
        val light: Float = -45f,
        val amount: Float = 0.4f,
        val detail: Float = 8f,
        val lens: Lens = Lens.TINT,
        val magnify: Float = 2f,
        val fade: Fade = Fade.LINEAR,
        val angle: Float = 0f,
    )

    /** Uygulamadaki mevcut araca bağlanan türler (zarf, perspektif, PowerClip). */
    val delegated = setOf(Kind.ENVELOPE, Kind.PERSPECTIVE, Kind.POWERCLIP)

    /** Seçimde bu efekt uygulanabilir mi (karışım iki nesne ister, ötekiler en az bir vektör nesne). */
    fun canApply(kind: Kind, sel: List<Stroke>): Boolean {
        val ops = sel.filter(::usable)
        return when (kind) {
            Kind.BLEND -> ops.size == 2
            Kind.ENVELOPE, Kind.POWERCLIP -> sel.size >= 2
            Kind.PERSPECTIVE -> sel.isNotEmpty()
            else -> ops.isNotEmpty()
        }
    }

    private fun usable(s: Stroke): Boolean = V56PathOps.operable(s) && s.brushType != BrushType.LASSO_FILL || (s.brushType == BrushType.LASSO_FILL && s.points.size >= 3)

    /**
     * Efekti uygular; dönen yeni çizim listesi (sıra numaraları yenilenir) ya da uygulanamazsa null. [delegated] türler
     * burada uygulanmaz (null).
     */
    fun apply(strokes: List<Stroke>, ids: Set<String>, kind: Kind, p: Params, newId: () -> String): List<Stroke>? {
        val sel = strokes.filter { it.id in ids && !it.hidden && usable(it) }
        if (sel.isEmpty() || kind in delegated) return null
        val out: List<Stroke>? = when (kind) {
            Kind.BLEND -> if (sel.size == 2) blend(strokes, sel[0], sel[1], p, newId) else null
            Kind.PUSH_PULL, Kind.ZIPPER, Kind.TWISTER -> distort(strokes, sel, kind, p)
            Kind.LENS -> lens(strokes, sel.last(), p, newId)
            Kind.TRANSPARENCY -> transparency(strokes, sel, p, newId)
            else -> {
                var cur = strokes
                for (s in sel) {
                    val src = cur.first { it.id == s.id }
                    val (below, above) = when (kind) {
                        Kind.CONTOUR -> contour(src, p, newId)
                        Kind.DROP_SHADOW -> dropShadow(src, p, newId) to emptyList()
                        Kind.INNER_SHADOW -> emptyList<Stroke>() to innerShadow(src, p, newId)
                        Kind.BLOCK_SHADOW -> blockShadow(src, p, newId) to emptyList()
                        Kind.EXTRUDE -> extrude(src, p, newId) to emptyList()
                        Kind.BEVEL -> emptyList<Stroke>() to bevel(src, p, newId)
                        else -> emptyList<Stroke>() to emptyList()
                    }
                    if (below.isEmpty() && above.isEmpty()) continue
                    cur = insert(cur, src, below, above, newId)
                }
                cur.takeIf { it !== strokes }
            }
        }
        return out?.mapIndexed { i, s -> if (s.order == i) s else s.copy(order = i) }
    }

    // ------------------------------------------------------------------ yardımcılar

    /** Parçaları kaynağın altına/üstüne ekler; hepsi kaynağın grubunda (yoksa yeni grup). */
    private fun insert(strokes: List<Stroke>, src: Stroke, below: List<Stroke>, above: List<Stroke>, newId: () -> String): List<Stroke> {
        val gid = src.groupId ?: newId()
        val out = ArrayList<Stroke>(strokes.size + below.size + above.size)
        for (s in strokes) {
            if (s.id == src.id) {
                below.forEach { out += it.copy(groupId = gid, layerId = src.layerId) }
                out += if (src.groupId == null) s.copy(groupId = gid) else s
                above.forEach { out += it.copy(groupId = gid, layerId = src.layerId) }
            } else out += s
        }
        return out
    }

    private fun parse(hex: String): IntArray {
        val h = hex.removePrefix("#")
        val v = h.toLongOrNull(16) ?: 0L
        return when (h.length) {
            8 -> intArrayOf(((v shr 24) and 0xFF).toInt(), ((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt())
            else -> intArrayOf(255, ((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt())
        }
    }

    /** İki rengin karışımı (#RRGGBB; saydamlık varsa #AARRGGBB). */
    fun mix(a: String, b: String, t: Float): String {
        val x = parse(a); val y = parse(b)
        val c = IntArray(4) { (x[it] + (y[it] - x[it]) * t).roundToInt().coerceIn(0, 255) }
        return if (c[0] == 255) "#%02X%02X%02X".format(c[1], c[2], c[3]) else "#%02X%02X%02X%02X".format(c[0], c[1], c[2], c[3])
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun styleOf(s: Stroke): ShapeStyle = s.shape?.style ?: ShapeStyle(strokeColorHex = s.colorHex, strokeWidth = 0f, fillColorHex = s.colorHex)

    private fun filled(rings: List<List<P>>, like: Stroke, id: String, fill: String, opacity: Float = like.opacity): Stroke? =
        V56PathOps.shapeOf(rings, like, id, fill)?.copy(opacity = opacity, clip = null, mask = null, style2 = null)

    private fun translate(rings: List<List<P>>, dx: Double, dy: Double) = rings.map { r -> r.map { P(it.x + dx, it.y + dy) } }

    /** Halkayı dışa (h > 0) ya da içe ötele (yön halkanın dönüşünden). */
    private fun grow(r: List<P>, h: Double): List<P> {
        val outward = if (V56Bool.area(r) > 0) -1.0 else 1.0
        return V56PathOps.offsetLine(r, true, h * outward, JoinStyle.MITER)
    }

    /** Halkanın kenar uzunluğuna göre [n] noktaya yeniden örneklenmesi. */
    fun resampleRing(r: List<P>, n: Int, closed: Boolean = true): List<P> {
        if (r.size < 2 || n < 2) return r
        val src = if (closed) r + r.first() else r
        val acc = DoubleArray(src.size)
        for (i in 1 until src.size) acc[i] = acc[i - 1] + hypot(src[i].x - src[i - 1].x, src[i].y - src[i - 1].y)
        val total = acc.last().takeIf { it > 1e-9 } ?: return List(n) { r[0] }
        val count = if (closed) n else n - 1
        val out = ArrayList<P>(n)
        var j = 1
        for (k in 0 until n) {
            val d = total * k / count
            while (j < src.size - 1 && acc[j] < d) j++
            val seg = (acc[j] - acc[j - 1]).coerceAtLeast(1e-12)
            val t = ((d - acc[j - 1]) / seg).coerceIn(0.0, 1.0)
            out += P(src[j - 1].x + (src[j].x - src[j - 1].x) * t, src[j - 1].y + (src[j].y - src[j - 1].y) * t)
        }
        return out
    }

    private fun mainRing(s: Stroke): List<P>? = V56PathOps.rings(s).maxByOrNull { abs(V56Bool.area(it)) }

    // ------------------------------------------------------------------ karışım

    private fun blend(strokes: List<Stroke>, a0: Stroke, b0: Stroke, p: Params, newId: () -> String): List<Stroke>? {
        val ia = strokes.indexOfFirst { it.id == a0.id }; val ib = strokes.indexOfFirst { it.id == b0.id }
        val (a, b) = if (ia <= ib) a0 to b0 else b0 to a0
        val steps = p.steps.coerceIn(1, 60)
        val openA = a.shape == null && a.brushType != BrushType.LASSO_FILL
        val openB = b.shape == null && b.brushType != BrushType.LASSO_FILL
        val mids = ArrayList<Stroke>()
        if (openA && openB) {
            // İki kalem izi: yol, renk, kalınlık ve opaklık geçer
            val n = max(a.points.size, b.points.size).coerceIn(16, 256)
            val pa = resampleRing(a.points.map(V56PathOps::pt), n, false)
            var pb = resampleRing(b.points.map(V56PathOps::pt), n, false)
            if (hypot(pa[0].x - pb.last().x, pa[0].y - pb.last().y) < hypot(pa[0].x - pb[0].x, pa[0].y - pb[0].y)) pb = pb.asReversed()
            for (k in 1..steps) {
                val t = k / (steps + 1f)
                mids += a.copy(
                    id = newId(), points = pa.indices.map { i -> StrokePoint(lerp(pa[i].x.toFloat(), pb[i].x.toFloat(), t), lerp(pa[i].y.toFloat(), pb[i].y.toFloat(), t)) },
                    colorHex = mix(a.colorHex, b.colorHex, t), sizePx = lerp(a.sizePx, b.sizePx, t), opacity = lerp(a.opacity, b.opacity, t),
                    style2 = null, mask = null, clip = null, cloneOf = null,
                )
            }
        } else {
            val ra = mainRing(a) ?: return null
            var rb = mainRing(b) ?: return null
            val n = 96
            val sa = resampleRing(ra, n)
            if ((V56Bool.area(ra) > 0) != (V56Bool.area(rb) > 0)) rb = rb.asReversed()
            val sb0 = resampleRing(rb, n)
            // Başlangıç noktası: toplam uzaklığı en az olan kaydırma
            var best = 0; var bestD = Double.MAX_VALUE
            for (o in 0 until n step 2) {
                var d = 0.0
                for (i in 0 until n step 4) { val q = sb0[(i + o) % n]; d += hypot(sa[i].x - q.x, sa[i].y - q.y) }
                if (d < bestD) { bestD = d; best = o }
            }
            val sb = List(n) { sb0[(it + best) % n] }
            val stA = styleOf(a); val stB = styleOf(b)
            val fillA = V56PathOps.fillOf(a); val fillB = V56PathOps.fillOf(b)
            for (k in 1..steps) {
                val t = k / (steps + 1f)
                val ring = sa.indices.map { i -> P(sa[i].x + (sb[i].x - sa[i].x) * t, sa[i].y + (sb[i].y - sa[i].y) * t) }
                val style = ShapeStyle(
                    strokeColorHex = mix(stA.strokeColorHex, stB.strokeColorHex, t),
                    strokeWidth = lerp(stA.strokeWidth, stB.strokeWidth, t),
                    fillColorHex = mix(stA.fillColorHex ?: fillA, stB.fillColorHex ?: fillB, t),
                    fillOpacity = lerp(stA.fillOpacity, stB.fillOpacity, t),
                )
                V56PathOps.shapeOf(listOf(ring), a, newId(), style.fillColorHex!!, style)
                    ?.copy(opacity = lerp(a.opacity, b.opacity, t), clip = null, mask = null, style2 = null)?.let { mids += it }
            }
        }
        if (mids.isEmpty()) return null
        val gid = a.groupId ?: b.groupId ?: newId()
        val out = ArrayList<Stroke>()
        for (s in strokes) {
            when (s.id) {
                a.id -> { out += s.copy(groupId = gid); mids.forEach { out += it.copy(groupId = gid, layerId = a.layerId) } }
                b.id -> out += s.copy(groupId = gid)
                else -> out += s
            }
        }
        return out
    }

    // ------------------------------------------------------------------ kontur

    private fun contour(s: Stroke, p: Params, newId: () -> String): Pair<List<Stroke>, List<Stroke>> {
        val rings = V56PathOps.rings(s).filter { it.size >= 3 }
        if (rings.isEmpty()) return emptyList<Stroke>() to emptyList()
        val fill = V56PathOps.fillOf(s)
        val steps = p.steps.coerceIn(1, 40)
        val made = ArrayList<Stroke>()
        val baseArea = abs(V56PathOps.ringArea(rings))
        for (k in 1..steps) {
            val h = p.distance.toDouble() * k * (if (p.inward) -1.0 else 1.0)
            val rs = rings.map { grow(it, h) }
            val area = abs(V56PathOps.ringArea(rs))
            // İçe konturda şekil kapanınca durulur
            if (p.inward && (area < 4.0 || area >= baseArea || rs.any { V56Bool.area(it) * V56Bool.area(rings[0]) < 0 })) break
            val t = k / steps.toFloat()
            filled(rs, s, newId(), mix(fill, p.colorHex, t))?.let { made += it }
        }
        // Dışa: en büyük en altta; içe: en küçük en üstte
        return if (p.inward) emptyList<Stroke>() to made else made.asReversed() to emptyList()
    }

    // ------------------------------------------------------------------ gölgeler

    private fun dropShadow(s: Stroke, p: Params, newId: () -> String): List<Stroke> {
        val rings = translate(V56PathOps.rings(s), p.dx.toDouble(), p.dy.toDouble())
        if (rings.isEmpty()) return emptyList()
        val a = p.opacity.coerceIn(0.02f, 1f)
        if (p.feather <= 0.5f) return listOfNotNull(filled(rings, s, newId(), p.colorHex, a))
        // Yumuşak kenar: dıştan içe büyüyen saydam katmanlar
        val layers = 5
        return (layers - 1 downTo 0).mapNotNull { j ->
            val h = p.feather.toDouble() * (j / (layers - 1.0) - 0.5)
            filled(rings.map { grow(it, h) }, s, newId(), p.colorHex, a / layers * 1.6f)
        }
    }

    private fun innerShadow(s: Stroke, p: Params, newId: () -> String): List<Stroke> {
        val rings = V56PathOps.rings(s)
        if (rings.isEmpty()) return emptyList()
        val shifted = translate(rings, p.dx.toDouble(), p.dy.toDouble())
        val region = V56Bool.op(rings, shifted, V56Bool.Op.SUBTRACT)
        return listOfNotNull(filled(region, s, newId(), p.colorHex, p.opacity.coerceIn(0.02f, 1f)))
    }

    /** Kenar dörtgenleri (her halkanın her kenarı ile [dx], [dy] ötelenmiş eşi), saat yönü düzeltilmiş. */
    private fun sideQuads(rings: List<List<P>>, dx: Double, dy: Double): List<Pair<List<P>, Pair<Double, Double>>> {
        val out = ArrayList<Pair<List<P>, Pair<Double, Double>>>()
        for (r0 in rings) {
            val r = if (r0.size > 160) resampleRing(r0, 160) else r0
            val ccw = V56Bool.area(r) > 0
            for (i in r.indices) {
                val a = r[i]; val b = r[(i + 1) % r.size]
                val ex = b.x - a.x; val ey = b.y - a.y
                val len = hypot(ex, ey)
                if (len < 1e-6) continue
                // Dış normal
                val nx = if (ccw) ey / len else -ey / len
                val ny = if (ccw) -ex / len else ex / len
                var q = listOf(a, b, P(b.x + dx, b.y + dy), P(a.x + dx, a.y + dy))
                if (V56Bool.area(q) < 0) q = q.asReversed()
                out += q to (nx to ny)
            }
        }
        return out
    }

    private fun blockShadow(s: Stroke, p: Params, newId: () -> String): List<Stroke> {
        val rings = V56PathOps.rings(s).filter { it.size >= 3 }
        if (rings.isEmpty()) return emptyList()
        val dx = p.dx.toDouble(); val dy = p.dy.toDouble()
        // Kapalı dolgu (sıfır olmayan sarım): arka yüz ve bütün kenar dörtgenleri aynı yönde tek şekil
        val parts = translate(rings, dx, dy).map { if (V56Bool.area(it) < 0) it.asReversed() else it } + sideQuads(rings, dx, dy).map { it.first }
        return listOfNotNull(filled(parts, s, newId(), p.colorHex, p.opacity.coerceIn(0.05f, 1f)))
    }

    private fun extrude(s: Stroke, p: Params, newId: () -> String): List<Stroke> {
        val rings = V56PathOps.rings(s).filter { it.size >= 3 }
        if (rings.isEmpty()) return emptyList()
        val dx = p.dx.toDouble(); val dy = p.dy.toDouble()
        val base = V56PathOps.fillOf(s)
        val dark = mix(base, "#000000", 0.55f)
        val la = p.light / 180.0 * PI
        val lx = cos(la); val ly = sin(la)
        val out = ArrayList<Stroke>()
        filled(translate(rings, dx, dy), s, newId(), dark)?.let { out += it }
        // Yalnız derinlik yönüne bakan yüzler görünür; ışığa göre 6 tonda toplanır
        val buckets = HashMap<Int, MutableList<List<P>>>()
        for ((q, n) in sideQuads(rings, dx, dy)) {
            if (n.first * dx + n.second * dy <= 0) continue
            val lit = ((n.first * lx + n.second * ly + 1.0) / 2.0).coerceIn(0.0, 1.0)
            buckets.getOrPut((lit * 5).roundToInt()) { ArrayList() } += q
        }
        for (k in buckets.keys.sorted()) {
            val t = k / 5f
            filled(buckets.getValue(k), s, newId(), mix(dark, mix(base, "#FFFFFF", 0.25f), t))?.let { out += it }
        }
        return out
    }

    /** Kenar ötelemesi aynı nokta sayısıyla (her köşe açıortayı boyunca), eğim için. */
    private fun insetSame(r: List<P>, h: Double): List<P> {
        val n = r.size
        val inward = if (V56Bool.area(r) > 0) 1.0 else -1.0
        return List(n) { i ->
            val a = r[(i - 1 + n) % n]; val p = r[i]; val b = r[(i + 1) % n]
            fun nrm(x: Double, y: Double): Pair<Double, Double> { val l = hypot(x, y).coerceAtLeast(1e-9); return x / l to y / l }
            val (e1x, e1y) = nrm(p.x - a.x, p.y - a.y); val (e2x, e2y) = nrm(b.x - p.x, b.y - p.y)
            val (mx, my) = nrm(-(e1y + e2y), e1x + e2x)
            val cosHalf = (mx * -e2y + my * e2x).let { abs(it) }.coerceAtLeast(0.25)
            P(p.x + mx * h * inward / cosHalf, p.y + my * h * inward / cosHalf)
        }
    }

    private fun bevel(s: Stroke, p: Params, newId: () -> String): List<Stroke> {
        val rings = V56PathOps.rings(s).filter { it.size >= 3 }
        if (rings.isEmpty()) return emptyList()
        val w = p.distance.toDouble().coerceAtLeast(1.0)
        val la = p.light / 180.0 * PI
        val lx = cos(la); val ly = sin(la)
        val light = HashMap<Int, MutableList<List<P>>>(); val shade = HashMap<Int, MutableList<List<P>>>()
        for (r0 in rings) {
            val r = if (r0.size > 160) resampleRing(r0, 160) else r0
            val inner = insetSame(r, w)
            val ccw = V56Bool.area(r) > 0
            for (i in r.indices) {
                val j = (i + 1) % r.size
                val ex = r[j].x - r[i].x; val ey = r[j].y - r[i].y
                val len = hypot(ex, ey).takeIf { it > 1e-6 } ?: continue
                val nx = if (ccw) ey / len else -ey / len; val ny = if (ccw) -ex / len else ex / len
                // Işığa bakan kenar aydınlık, öteki gölgeli
                val d = -(nx * lx + ny * ly)
                var q = listOf(r[i], r[j], inner[j], inner[i])
                if (V56Bool.area(q) < 0) q = q.asReversed()
                val k = (abs(d) * 3).roundToInt().coerceIn(0, 3)
                if (k == 0) continue
                (if (d > 0) light else shade).getOrPut(k) { ArrayList() } += q
            }
        }
        val out = ArrayList<Stroke>()
        for ((k, qs) in light) filled(qs, s, newId(), "#FFFFFF", 0.18f * k)?.let { out += it }
        for ((k, qs) in shade) filled(qs, s, newId(), "#000000", 0.16f * k)?.let { out += it }
        return out
    }

    // ------------------------------------------------------------------ bozma (canlı)

    private fun distort(strokes: List<Stroke>, sel: List<Stroke>, kind: Kind, p: Params): List<Stroke>? {
        val ids = sel.filter(V56PathOps::effectable).map { it.id }.toSet()
        if (ids.isEmpty()) return null
        val e = when (kind) {
            Kind.PUSH_PULL -> VectorEffect(EffectKind.PUSH_PULL, amount = p.amount.coerceIn(-1f, 1f), detail = p.detail)
            Kind.TWISTER -> VectorEffect(EffectKind.TWISTER, amount = p.amount.coerceIn(-1f, 1f))
            else -> VectorEffect(EffectKind.ZIGZAG, size = abs(p.amount) * 20f + 2f, detail = p.detail)
        }
        return strokes.map { s -> if (s.id in ids) V56PathOps.withEffects(s, (s.style2?.effects ?: emptyList()) + e) else s }
    }

    // ------------------------------------------------------------------ mercek

    private fun lens(strokes: List<Stroke>, lensStroke: Stroke, p: Params, newId: () -> String): List<Stroke>? {
        val st = lensStroke.style2 ?: VectorStyle()
        val shapeStyle = styleOf(lensStroke)
        fun withFill(hex: String, blend: LayerBlend, opacity: Float): Stroke {
            val rings = V56PathOps.rings(lensStroke)
            val base = if (lensStroke.shape != null) lensStroke else (filled(rings, lensStroke, lensStroke.id, hex) ?: lensStroke)
            val sp = base.shape?.let { it.copy(style = (it.style).copy(fillColorHex = hex, fillOpacity = opacity, strokeWidth = it.style.strokeWidth)) }
            return base.copy(shape = sp, style2 = st.copy(blend = blend))
        }
        val changed: List<Stroke> = when (p.lens) {
            Lens.TINT -> listOf(withFill(p.colorHex, LayerBlend.MULTIPLY, 1f))
            Lens.BRIGHTEN -> listOf(withFill("#FFFFFF".takeIf { p.colorHex == "#000000" } ?: p.colorHex, LayerBlend.SCREEN, p.opacity.coerceIn(0.05f, 1f)))
            Lens.INVERT -> listOf(withFill("#FFFFFF", LayerBlend.DIFFERENCE, 1f))
            Lens.TRANSPARENT -> listOf(withFill(shapeStyle.fillColorHex ?: V56PathOps.fillOf(lensStroke), LayerBlend.NORMAL, p.opacity.coerceIn(0.05f, 1f)))
            Lens.MAGNIFY -> return magnify(strokes, lensStroke, p, newId)
        }
        val byId = changed.associateBy { it.id }
        return strokes.map { byId[it.id] ?: it }
    }

    /** Büyüteç: merceğin altındaki elemanların büyütülmüş kopyaları merceğin içine kırpılır (merceğin üstünde). */
    private fun magnify(strokes: List<Stroke>, lensStroke: Stroke, p: Params, newId: () -> String): List<Stroke>? {
        val ring = mainRing(lensStroke) ?: return null
        val idx = strokes.indexOfFirst { it.id == lensStroke.id }
        val l = ring.minOf { it.x }.toFloat(); val r = ring.maxOf { it.x }.toFloat(); val t = ring.minOf { it.y }.toFloat(); val b = ring.maxOf { it.y }.toFloat()
        val cx = (l + r) / 2f; val cy = (t + b) / 2f
        val k = p.magnify.coerceIn(1.1f, 8f)
        val clip = ClipMask(ring.map(V56PathOps::sp))
        val below = strokes.subList(0, idx).filter { s ->
            if (s.hidden || s.layerId != lensStroke.layerId) return@filter false
            val bb = V56Vector.pointBounds(listOf(s)) ?: return@filter false
            bb[2] >= l && bb[0] <= r && bb[3] >= t && bb[1] <= b
        }
        if (below.isEmpty()) return null
        val m = CloneLink(source = "", a = k, d = k, tx = cx - cx * k, ty = cy - cy * k)
        val copies = below.map { s -> V56Vector.apply(s, m).copy(id = newId(), mask = clip, clip = null, cloneOf = null, groupId = null, sizePx = s.sizePx * k) }
        val gid = lensStroke.groupId ?: newId()
        val out = ArrayList<Stroke>()
        for (s in strokes) {
            if (s.id == lensStroke.id) {
                out += s.copy(groupId = gid)
                copies.forEach { out += it.copy(groupId = gid, layerId = lensStroke.layerId) }
            } else out += s
        }
        return out
    }

    // ------------------------------------------------------------------ saydamlık

    private fun transparency(strokes: List<Stroke>, sel: List<Stroke>, p: Params, newId: () -> String): List<Stroke>? {
        val a = p.opacity.coerceIn(0f, 1f)
        if (p.fade == Fade.UNIFORM) {
            val ids = sel.map { it.id }.toSet()
            return strokes.map { if (it.id in ids) it.copy(opacity = (1f - a).coerceIn(0.02f, 1f)) else it }
        }
        var cur = strokes
        for (s in sel) {
            val bb = V56Vector.pointBounds(listOf(s)) ?: continue
            val pad = 2f
            val rect = listOf(
                StrokePoint(bb[0] - pad, bb[1] - pad), StrokePoint(bb[2] + pad, bb[1] - pad),
                StrokePoint(bb[2] + pad, bb[3] + pad), StrokePoint(bb[0] - pad, bb[3] + pad),
            )
            // Maske parlaklığı görünürlüktür: beyaz görünür, saydamlık oranında koyulaşır
            val end = mix("#FFFFFF", "#000000", a)
            val mask = Stroke(
                newId(), rect, "#FFFFFF", BrushType.SHAPE, 0f, 1f, 0, layerId = s.layerId,
                shape = ShapeSpec("RECTANGLE", listOf(SubPath(4, closed = true)), ShapeStyle(
                    strokeColorHex = "#FFFFFF", strokeWidth = 0f, fillColorHex = "#FFFFFF",
                    fillGradient = GradientSpec(listOf("#FFFFFF", end), angle = p.angle, radial = p.fade == Fade.RADIAL),
                )),
            )
            val i = cur.indexOfFirst { it.id == s.id }
            val withMask = cur.toMutableList().apply { add(i + 1, mask) }
            cur = V56Vector.makeOpacityMask(withMask, setOf(s.id, mask.id))
        }
        return cur.takeIf { it !== strokes }
    }
}
