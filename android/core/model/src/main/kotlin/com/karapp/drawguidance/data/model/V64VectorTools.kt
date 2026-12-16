package com.karapp.drawguidance.data.model

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * v64 K2 vektörel çizimin Düzenle › Vektör araçları: fırça gibi sürüklenen şekillendirme araçları (genişlik, bük,
 * girdap, büzüştür, şişir, tarak, kristalleştir, buruştur, yumuşat, yol silgisi), yolları birleştir, eğrilik çemberi
 * (3 noktadan çember), vektör kalemin sadeleştirmesi ve içine alan kement. Saf hesap; iOS `V64VectorTools.swift` ile
 * aynı formüller.
 *
 * Araçlar seçili vektör elemanlara (seçim yoksa sayfadaki bütün vektör elemanlara) uygulanır. Bir sürükleme tek geri
 * alma adımıdır (denetleyici sürükleme sonunda kaydeder).
 */
object V64VectorTools {
    enum class Reshape { WIDTH, WARP, TWIRL, PUCKER, BLOAT, SCALLOP, CRYSTALLIZE, WRINKLE, SMOOTH, PATH_ERASER }

    /** Genişlik aracının en büyük kalınlık çarpanı (iz [BrushParams.tip] `maxSize` olarak taşır). */
    const val WIDTH_MAX = 2.5f
    private const val WIDTH_EXP = 0.7f

    /** Sıklaştırmada en uzun parça (tuval px): araçların etkisi yumuşak görünsün diye. */
    const val MAX_SEGMENT = 6f

    /** Bu araç bu elemana uygulanır mı (vektör çizgi ya da şekil; resim, yazı, şema, formül, silgi izi değil). */
    fun canReshape(s: Stroke, tool: Reshape? = null): Boolean {
        if (s.hidden || !V56Arrange.canEffect(s) || s.text != null || s.diagram != null || s.formula != null) return false
        if (s.brushType.isRaster) return false
        // Genişlik ve yol silgisi yalnız serbest çizgilerde (şeklin kenarı tek kalınlıktır, kapalı yol kesilmez)
        return when (tool) {
            Reshape.WIDTH, Reshape.PATH_ERASER -> s.shape == null
            else -> s.shape?.graph == null
        }
    }

    /** Hedef elemanlar: seçim varsa seçimin uygun olanları, yoksa sayfadaki bütün uygun elemanlar ([skip] hariç). */
    fun targets(strokes: List<Stroke>, selected: Set<String>, tool: Reshape, skip: Set<String> = emptySet()): Set<String> =
        strokes.asSequence().filter { (selected.isEmpty() || it.id in selected) && it.id !in skip && canReshape(it, tool) }.map { it.id }.toSet()

    // --- Sıklaştırma ---

    private fun densifyRun(points: List<StrokePoint>, closed: Boolean, maxSeg: Float): List<StrokePoint> {
        if (points.size < 2) return points
        val out = ArrayList<StrokePoint>(points.size * 2)
        val n = points.size
        val segs = if (closed) n else n - 1
        for (i in 0 until segs) {
            val a = points[i]; val b = points[(i + 1) % n]
            val k = max(1, ceil(hypot(b.x - a.x, b.y - a.y) / maxSeg).toInt())
            for (j in 0 until k) {
                val f = j / k.toFloat()
                out += a.copy(x = a.x + (b.x - a.x) * f, y = a.y + (b.y - a.y) * f, pressure = a.pressure + (b.pressure - a.pressure) * f)
            }
        }
        if (!closed) out += points.last()
        return out
    }

    /** Elemanın yolunu sıklaştırır (şekilde alt yol sayıları güncellenir). Değişiklik yoksa aynı eleman döner. */
    fun densify(s: Stroke, maxSeg: Float = MAX_SEGMENT): Stroke {
        val shape = s.shape
        if (shape != null && shape.subpaths.isNotEmpty() && shape.subpaths.sumOf { it.count } == s.points.size) {
            var at = 0
            val pts = ArrayList<StrokePoint>()
            val subs = shape.subpaths.map { sp ->
                val part = s.points.subList(at, at + sp.count); at += sp.count
                val d = densifyRun(part, sp.closed, maxSeg)
                pts += d
                sp.copy(count = d.size)
            }
            return if (pts.size == s.points.size) s else s.copy(points = pts, shape = shape.copy(subpaths = subs))
        }
        if (shape != null) return s
        val d = densifyRun(s.points, false, maxSeg)
        return if (d.size == s.points.size) s else s.copy(points = d)
    }

    /** Hedefleri bir kez sıklaştırır (oturum başında). */
    fun prepare(strokes: List<Stroke>, ids: Set<String>, maxSeg: Float = MAX_SEGMENT): List<Stroke> =
        strokes.map { if (it.id in ids) densify(it, maxSeg) else it }

    // --- Genişlik profili ---

    /** İz genişlik profili taşıyor mu (basınç tam etkili, en büyük boyut [WIDTH_MAX]). */
    fun hasWidthProfile(s: Stroke): Boolean = s.params?.pen?.pressure == 1f && s.params.tip?.maxSize == WIDTH_MAX

    /** Noktadaki kalınlık çarpanı (profil yoksa basınçtan yaklaşık). */
    fun widthAt(s: Stroke, i: Int): Float {
        val p = s.points.getOrNull(i)?.pressure ?: 1f
        return if (hasWidthProfile(s)) p.coerceIn(0f, 1f).pow(WIDTH_EXP) * WIDTH_MAX else 1f
    }

    private fun pressureFor(width: Float): Float = (width.coerceIn(0.05f, WIDTH_MAX) / WIDTH_MAX).pow(1f / WIDTH_EXP)

    /** İzi genişlik profiline çevirir: görünen kalınlık değişmez (eski basınç yok sayılır, her nokta 1×). */
    fun withWidthProfile(s: Stroke): Stroke {
        if (hasWidthProfile(s)) return s
        val p0 = pressureFor(1f)
        val params = (s.params ?: BrushParams())
        return s.copy(
            points = s.points.map { it.copy(pressure = p0) },
            params = params.copy(
                tip = (params.tip ?: TipParams()).copy(minSize = 0f, maxSize = WIDTH_MAX),
                pen = (params.pen ?: PenDynamics()).copy(pressure = 1f),
            ),
        )
    }

    // --- Fırça adımı ---

    /** Sözde rastgele (aynı girdiyle aynı sonuç; önizleme ve kayıt aynı olsun). */
    private fun hash(i: Int, seed: Int): Float {
        var h = i * 374761393 + seed * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f * 2f - 1f
    }

    /**
     * Fırçanın bir adımı: ([cx], [cy]) merkezli [radius] yarıçaplı dairedeki noktalar [tool] ile değişir; ([dx], [dy])
     * sürükleme farkı (Bük). [strength] 0..1. [invert]: genişlikte incelt, yumuşatmada etkisiz. [newId] yol
     * silgisinin böldüğü parçalara yeni kimlik verir.
     */
    fun brush(
        strokes: List<Stroke>, ids: Set<String>, tool: Reshape, cx: Float, cy: Float, dx: Float, dy: Float,
        radius: Float, strength: Float, invert: Boolean = false, newId: () -> String = { java.util.UUID.randomUUID().toString() },
    ): List<Stroke> {
        val r = max(1f, radius)
        val k = strength.coerceIn(0f, 1f)
        if (tool == Reshape.PATH_ERASER) return erase(strokes, ids, cx, cy, r, newId)
        return strokes.map { s ->
            if (s.id !in ids) return@map s
            // Kutu dışındaysa dokunma
            val bb = TransformOps.pointsBounds(listOf(s)) ?: return@map s
            if (cx + r < bb[0] || cx - r > bb[2] || cy + r < bb[1] || cy - r > bb[3]) return@map s
            if (tool == Reshape.WIDTH) return@map width(s, cx, cy, r, k, invert)
            if (tool == Reshape.SMOOTH) return@map smooth(s, cx, cy, r, k)
            val seed = s.id.hashCode()
            var changed = false
            val pts = s.points.mapIndexed { i, p ->
                val ox = p.x - cx; val oy = p.y - cy
                val d = hypot(ox, oy)
                if (d >= r) return@mapIndexed p
                val f = (1f - d / r).let { it * it } * k
                changed = true
                when (tool) {
                    Reshape.WARP -> p.at(p.x + dx * f, p.y + dy * f)
                    Reshape.TWIRL -> {
                        val a = (if (invert) -0.3f else 0.3f) * f
                        p.at(cx + ox * cos(a) - oy * sin(a), cy + ox * sin(a) + oy * cos(a))
                    }
                    Reshape.PUCKER -> p.at(p.x - ox * 0.12f * f, p.y - oy * 0.12f * f)
                    Reshape.BLOAT -> p.at(p.x + ox * 0.12f * f, p.y + oy * 0.12f * f)
                    // Tarak: merkeze doğru, noktadan noktaya dalgalı çekiş (yay yay kıvrımlar)
                    Reshape.SCALLOP -> {
                        val w = 0.5f + 0.5f * sin(i * 0.9f)
                        p.at(p.x - ox * 0.14f * f * w, p.y - oy * 0.14f * f * w)
                    }
                    // Kristalleştir: her üç noktadan biri dışa sivrilir, kalanlar hafif içe
                    Reshape.CRYSTALLIZE -> {
                        val w = if (i % 3 == 0) 0.22f else -0.05f
                        p.at(p.x + ox * w * f, p.y + oy * w * f)
                    }
                    // Buruştur: noktaya özgü küçük rastgele kayma
                    Reshape.WRINKLE -> {
                        val a = r * 0.06f * f
                        p.at(p.x + hash(i, seed) * a, p.y + hash(i + 7919, seed) * a)
                    }
                    else -> p
                }
            }
            if (changed) s.copy(points = pts) else s
        }
    }

    private fun width(s: Stroke, cx: Float, cy: Float, r: Float, k: Float, thinner: Boolean): Stroke {
        if (s.points.none { hypot(it.x - cx, it.y - cy) < r }) return s
        val w = withWidthProfile(s)
        return w.copy(points = w.points.mapIndexed { i, p ->
            val d = hypot(p.x - cx, p.y - cy)
            if (d >= r) p else {
                val f = (1f - d / r).let { it * it } * k
                val cur = widthAt(w, i)
                p.copy(pressure = pressureFor(cur * (1f + (if (thinner) -0.08f else 0.08f) * f)))
            }
        })
    }

    private fun smooth(s: Stroke, cx: Float, cy: Float, r: Float, k: Float): Stroke {
        val shape = s.shape
        val runs: List<Pair<Int, Pair<Int, Boolean>>> = if (shape != null && shape.subpaths.sumOf { it.count } == s.points.size) {
            var at = 0
            shape.subpaths.map { sp -> (at to (sp.count to sp.closed)).also { at += sp.count } }
        } else listOf(0 to (s.points.size to false))
        val src = s.points
        val out = src.toMutableList()
        var changed = false
        for ((start, rest) in runs) {
            val (count, closed) = rest
            if (count < 3) continue
            for (j in 0 until count) {
                if (!closed && (j == 0 || j == count - 1)) continue
                val p = src[start + j]
                val d = hypot(p.x - cx, p.y - cy)
                if (d >= r) continue
                val f = (1f - d / r).let { it * it } * k * 0.6f
                val a = src[start + (j - 1 + count) % count]; val b = src[start + (j + 1) % count]
                out[start + j] = p.at(p.x + ((a.x + b.x) / 2f - p.x) * f, p.y + ((a.y + b.y) / 2f - p.y) * f)
                changed = true
            }
        }
        return if (changed) s.copy(points = out) else s
    }

    /** Yol silgisi: dairedeki noktalar silinir, iz parçalara bölünür (2 noktadan kısa parçalar atılır). */
    private fun erase(strokes: List<Stroke>, ids: Set<String>, cx: Float, cy: Float, r: Float, newId: () -> String): List<Stroke> {
        val out = ArrayList<Stroke>(strokes.size + 4)
        for (s in strokes) {
            if (s.id !in ids || s.shape != null || s.points.none { hypot(it.x - cx, it.y - cy) < r }) { out += s; continue }
            val parts = ArrayList<List<StrokePoint>>()
            var cur = ArrayList<StrokePoint>()
            for (p in s.points) {
                if (hypot(p.x - cx, p.y - cy) < r) { if (cur.size >= 2) parts += cur; cur = ArrayList() } else cur += p
            }
            if (cur.size >= 2) parts += cur
            parts.forEachIndexed { i, pts -> out += s.copy(id = if (i == 0) s.id else newId(), points = pts) }
        }
        return out
    }

    // --- Birleştir ---

    /**
     * Seçili açık yolları birleştirir: en yakın uçlar art arda bağlanır (gerekirse yön çevrilir), tek yol olur; biçim
     * ilk yoldan. Tek yol seçiliyse uçları birleştirilip kapatılır. Uygun yol yoksa null.
     */
    fun join(strokes: List<Stroke>, ids: Set<String>): List<Stroke>? {
        val open = strokes.filter { it.id in ids && canReshape(it, Reshape.PATH_ERASER) && it.points.size >= 2 }
        if (open.isEmpty()) return null
        if (open.size == 1) {
            val s = open[0]
            if (s.points.first() == s.points.last()) return null
            val closed = s.copy(points = s.points + s.points.first())
            return strokes.map { if (it.id == s.id) closed else it }
        }
        val rest = open.drop(1).toMutableList()
        var path = open[0].points
        while (rest.isNotEmpty()) {
            var best = 0; var bestD = Float.MAX_VALUE; var mode = 0
            rest.forEachIndexed { i, o ->
                val a = path.first(); val b = path.last(); val c = o.points.first(); val d = o.points.last()
                listOf(hypot(b.x - c.x, b.y - c.y), hypot(b.x - d.x, b.y - d.y), hypot(a.x - d.x, a.y - d.y), hypot(a.x - c.x, a.y - c.y))
                    .forEachIndexed { m, dist -> if (dist < bestD) { bestD = dist; best = i; mode = m } }
            }
            val o = rest.removeAt(best).points
            path = when (mode) {
                0 -> path + o
                1 -> path + o.asReversed()
                2 -> o + path
                else -> o.asReversed() + path
            }
        }
        // Çakışan art arda noktalar atılır
        val clean = path.filterIndexed { i, p -> i == 0 || hypot(p.x - path[i - 1].x, p.y - path[i - 1].y) > 0.01f }
        val keep = open[0].copy(points = clean)
        val drop = open.drop(1).mapTo(HashSet()) { it.id }
        return strokes.filter { it.id !in drop }.map { if (it.id == keep.id) keep else it }
    }

    // --- Eğrilik çemberi ---

    /** Üç noktadan geçen çember (merkez x, merkez y, yarıçap); noktalar doğrudaşsa null. */
    fun circleThrough(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): FloatArray? {
        val d = 2f * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by))
        if (abs(d) < 1e-3f) return null
        val a2 = ax * ax + ay * ay; val b2 = bx * bx + by * by; val c2 = cx * cx + cy * cy
        val ux = (a2 * (by - cy) + b2 * (cy - ay) + c2 * (ay - by)) / d
        val uy = (a2 * (cx - bx) + b2 * (ax - cx) + c2 * (bx - ax)) / d
        val r = hypot(ax - ux, ay - uy)
        return if (r.isFinite() && r > 0.5f) floatArrayOf(ux, uy, r) else null
    }

    // --- Vektör kalem ---

    /** Ramer–Douglas–Peucker sadeleştirme ([tolerance] tuval px). */
    fun simplify(points: List<StrokePoint>, tolerance: Float): List<StrokePoint> {
        if (points.size < 3) return points
        val keep = BooleanArray(points.size); keep[0] = true; keep[points.size - 1] = true
        val stack = ArrayDeque<Pair<Int, Int>>(); stack.addLast(0 to points.size - 1)
        while (stack.isNotEmpty()) {
            val (a, b) = stack.removeLast()
            if (b - a < 2) continue
            val pa = points[a]; val pb = points[b]
            val lx = pb.x - pa.x; val ly = pb.y - pa.y
            val len = max(1e-6f, hypot(lx, ly))
            var far = -1; var farD = tolerance
            for (i in a + 1 until b) {
                val p = points[i]
                val d = abs(lx * (pa.y - p.y) - (pa.x - p.x) * ly) / len
                if (d > farD) { farD = d; far = i }
            }
            if (far >= 0) { keep[far] = true; stack.addLast(a to far); stack.addLast(far to b) }
        }
        return points.filterIndexed { i, _ -> keep[i] }
    }

    /** Kalemin yolu: titremeyi alır (komşu ortalaması, [passes] tur), sonra sadeleştirir ve yeniden sıklaştırır. */
    fun pencilPath(raw: List<StrokePoint>, tolerance: Float, passes: Int = 2): List<StrokePoint> {
        if (raw.size < 3) return raw
        var pts = raw
        repeat(passes) {
            pts = pts.mapIndexed { i, p ->
                if (i == 0 || i == pts.size - 1) p else {
                    val a = pts[i - 1]; val b = pts[i + 1]
                    p.at((a.x + 2f * p.x + b.x) / 4f, (a.y + 2f * p.y + b.y) / 4f)
                }
            }
        }
        return densifyRun(simplify(pts, tolerance), false, MAX_SEGMENT * 1.5f)
    }

    /**
     * Kalem bir açık yolun ucundan başladıysa o yol ve hangi ucu ([startNear] noktasına [tolerance] uzaklıkta).
     * Dönen: (yolun kimliği, true: sondan devam, false: baştan).
     */
    fun continueFrom(strokes: List<Stroke>, x: Float, y: Float, tolerance: Float, candidates: Set<String>? = null): Pair<String, Boolean>? {
        var best: Pair<String, Boolean>? = null; var bestD = tolerance
        for (s in strokes) {
            if (candidates != null && s.id !in candidates) continue
            if (!canReshape(s, Reshape.PATH_ERASER) || s.points.size < 2) continue
            val a = s.points.first(); val b = s.points.last()
            val da = hypot(a.x - x, a.y - y); val db = hypot(b.x - x, b.y - y)
            if (db <= bestD) { bestD = db; best = s.id to true }
            if (da < bestD) { bestD = da; best = s.id to false }
        }
        return best
    }

    // --- İçine alan kement ---

    /** Çift-tek kuralı (çokgen kendiliğinden kapanır). */
    fun inside(poly: List<StrokePoint>, x: Float, y: Float): Boolean {
        if (poly.size < 3) return false
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]; val b = poly[j]
            if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }

    /** Kutu (sol, üst, sağ, alt) bütünüyle kementin içinde mi (dört köşe ve orta). */
    fun encloses(poly: List<StrokePoint>, l: Float, t: Float, r: Float, b: Float): Boolean =
        inside(poly, l, t) && inside(poly, r, t) && inside(poly, r, b) && inside(poly, l, b) && inside(poly, (l + r) / 2f, (t + b) / 2f)

    /** Çokgen kementte nokta ilk noktaya yakın mı (kapatmak için). */
    fun closesPolygon(poly: List<StrokePoint>, x: Float, y: Float, tolerance: Float): Boolean =
        poly.size >= 3 && hypot(poly[0].x - x, poly[0].y - y) <= tolerance
}
