package com.karapp.drawguidance.content.model3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v59 C1.2 3B fırça dokuları (Swift `Grain3` ile aynı değerler). İlk altısı 2B fırçaların yerleşik dokularıyla aynı
 * formül (`V56Textures`: kağıt, tuval, kömür, kum, noktalar, tarama); "kuru fırça" yalnız 3B'de (çizgi boyunca uzayan
 * lifler). Karo [SIZE]×[SIZE], değer 0..1 (1: boya tutar).
 */
object Grain3 {
    const val NONE = 0
    const val PAPER = 1
    const val CANVAS = 2
    const val CHARCOAL = 3
    const val NOISE = 4
    const val DOTS = 5
    const val HATCH = 6
    const val DRYBRUSH = 7
    const val COUNT = 7

    /** Davranış: çizgi boyunca kayar, düzleme/yüzeye sabit (kağıt) ya da kamerayı (ekranı) izler. */
    const val MOVING = 0
    const val PLANE = 1
    const val SCREEN = 2

    const val SIZE = 128

    /** Düzleme sabit dokunun bir karosunun dünya boyu (ölçek 1'de). */
    const val PLANE_TILE = 0.6f

    val NAMES = listOf("paper", "canvas", "charcoal", "noise", "dots", "hatch", "drybrush")

    private fun hash(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f
    }

    private fun noise(x: Int, y: Int, cx: Int, cy: Int, seed: Int): Float {
        val nx = SIZE / cx; val ny = SIZE / cy
        val ix = x / cx; val iy = y / cy
        val fx = (x % cx).toFloat() / cx; val fy = (y % cy).toFloat() / cy
        val sx = fx * fx * (3f - 2f * fx); val sy = fy * fy * (3f - 2f * fy)
        val a = hash(ix % nx, iy % ny, seed); val b = hash((ix + 1) % nx, iy % ny, seed)
        val c = hash(ix % nx, (iy + 1) % ny, seed); val d = hash((ix + 1) % nx, (iy + 1) % ny, seed)
        val top = a + (b - a) * sx; val bottom = c + (d - c) * sx
        return top + (bottom - top) * sy
    }

    private fun ramp(v: Float, lo: Float, hi: Float): Float = ((v - lo) / (hi - lo)).coerceIn(0f, 1f)

    private fun tri(t: Int, p: Int): Float { val f = (t % p).toFloat() / p * 2f - 1f; return if (f < 0f) -f else f }

    /** Karodaki (x, y) değeri; [grain] 1..[COUNT]. */
    fun value(grain: Int, x: Int, y: Int): Float {
        val px = Math.floorMod(x, SIZE); val py = Math.floorMod(y, SIZE)
        return when (grain) {
            PAPER -> ramp(0.5f * noise(px, py, 16, 16, 1) + 0.3f * noise(px, py, 8, 8, 2) + 0.2f * noise(px, py, 4, 4, 3), 0.3f, 0.62f)
            CANVAS -> {
                val thread = if ((px / 8 + py / 8) % 2 == 0) 1f - tri(py, 8) else 1f - tri(px, 8)
                (0.3f + 0.6f * thread + 0.1f * noise(px, py, 4, 4, 5)).coerceIn(0f, 1f)
            }
            CHARCOAL -> ramp(0.6f * noise(px, py, 32, 4, 7) + 0.4f * noise(px, py, 8, 8, 8), 0.35f, 0.6f)
            NOISE -> ramp(0.6f * noise(px, py, 2, 2, 11) + 0.4f * noise(px, py, 4, 4, 12), 0.25f, 0.75f)
            DOTS -> {
                val dx = (px % 16) - 7.5f; val dy = (py % 16) - 7.5f
                1f - 0.85f * ramp(dx * dx + dy * dy, 16f, 36f)
            }
            HATCH -> if ((px + py) % 12 < 3) 1f else 0.15f
            // Kuru fırça: x yönünde (çizgi boyunca) uzun lifler, aralarında boşluklar
            DRYBRUSH -> ramp(0.65f * noise(px, py, 64, 2, 21) + 0.35f * noise(px, py, 16, 4, 22), 0.32f, 0.58f)
            else -> 1f
        }
    }

    private val tiles = arrayOfNulls<FloatArray>(COUNT + 1)

    /** Bütün karo (satır satır); önbellekli. */
    fun tile(grain: Int): FloatArray {
        val g = grain.coerceIn(1, COUNT)
        return tiles[g] ?: synchronized(tiles) { tiles[g] ?: FloatArray(SIZE * SIZE) { value(g, it % SIZE, it / SIZE) }.also { tiles[g] = it } }
    }

    /** Karo birimindeki (u, v) noktasında (1 = bir karo) çift doğrusal değer, döşenir. */
    fun sample(grain: Int, u: Float, v: Float): Float {
        if (grain == NONE) return 1f
        val t = tile(grain)
        val x = u * SIZE - 0.5f; val y = v * SIZE - 0.5f
        val x0 = floor(x).toInt(); val y0 = floor(y).toInt()
        val fx = x - x0; val fy = y - y0
        fun at(ix: Int, iy: Int) = t[Math.floorMod(iy, SIZE) * SIZE + Math.floorMod(ix, SIZE)]
        val a = at(x0, y0) + (at(x0 + 1, y0) - at(x0, y0)) * fx
        val b = at(x0, y0 + 1) + (at(x0 + 1, y0 + 1) - at(x0, y0 + 1)) * fx
        return a + (b - a) * fy
    }

    /** Dokunun örtücülüğe etkisi: derinlik 0 → 1, derinlik 1 → değerin kendisi. */
    fun factor(value: Float, depth: Float): Float = 1f - depth.coerceIn(0f, 1f) * (1f - value)

    /** Düzlemin iki ekseni (normale dik; GLES, Metal ve yazılım çizicide aynı). */
    fun planeAxes(n: V3): Pair<V3, V3> {
        val up = if (abs(n.y) > 0.9f) V3(1f, 0f, 0f) else V3(0f, 1f, 0f)
        val u = n.cross(up).normalized()
        return u to n.cross(u).normalized()
    }
}

/** v59 C1.7 damga şekilleri. Yerel koordinatlar −1..1; [radial] şeklin kenarında 1, dışında > 1. */
object Stamp3 {
    const val NONE = 0
    const val DOT = 1
    const val LEAF = 2
    const val STAR = 3
    val ALL = listOf(NONE, DOT, LEAF, STAR)

    private const val LEAF_C = 0.75f
    private const val LEAF_R = 1.25f
    private const val STAR_INNER = 0.45f

    /** Yerel (x, y) noktasının şekle göre uzaklığı (0 merkez, 1 kenar). x çizgi yönünde. */
    fun radial(kind: Int, x: Float, y: Float): Float = when (kind) {
        LEAF -> max(sqrt(x * x + (y - LEAF_C) * (y - LEAF_C)), sqrt(x * x + (y + LEAF_C) * (y + LEAF_C))) / LEAF_R
        STAR -> {
            val r = sqrt(x * x + y * y)
            val a = atan2(y, x) + (PI / 2).toFloat()
            var f = a * 5f / (2f * PI.toFloat())
            f -= floor(f)
            val edge = STAR_INNER + (1f - STAR_INNER) * abs(f - 0.5f) * 2f
            r / edge
        }
        else -> sqrt(x * x + y * y)
    }

    /** Şekle göre varsayılan damga aralığı (kalınlığın katı). */
    fun defaultSpacing(kind: Int): Float = when (kind) { LEAF -> 0.9f; STAR -> 1.1f; else -> 0.5f }
}

/**
 * v59 C1.6 çizgi malzemesi: Toon (bugünkü düz renk), Mat, Saten, Parlak, Metal. Normal: kameraya dönük çizgi bir tüp
 * gibi (kesitte n = S·v + T·√(1−v²)), düzleme yatık çizgide düzlemin normali. GLES, Metal ve yazılım çizicide aynı
 * formül ([shade]).
 */
object Material3 {
    const val TOON = 0
    const val MATTE = 1
    const val SATIN = 2
    const val GLOSSY = 3
    const val METAL = 4
    val ALL = listOf(TOON, MATTE, SATIN, GLOSSY, METAL)

    /** (parlama gücü, üs, yayınık çarpanı) [kind] ve parlaklık [gloss] için. */
    fun params(kind: Int, gloss: Float): FloatArray {
        val g = gloss.coerceIn(0f, 1f); val k = 0.4f + 0.6f * g
        return when (kind) {
            SATIN -> floatArrayOf(0.25f * k, 8f + 16f * g, 1f)
            GLOSSY -> floatArrayOf(0.6f * k, 24f + 72f * g, 1f)
            METAL -> floatArrayOf(0.9f * k, 16f + 48f * g, 0.6f)
            else -> floatArrayOf(0f, 1f, 1f)
        }
    }

    /**
     * Işıklı renk (ARGB, alfa korunur). [v] kesitteki konum (−1..1); [lt] = (S·L, T·L, S·H, T·H) ışık ve yarı vektörle
     * nokta çarpımları. Toon'da renk değişmez.
     */
    fun shade(kind: Int, gloss: Float, color: Int, v: Float, lt: FloatArray, ambient: Float, intensity: Float): Int {
        if (kind == TOON) return color
        val q = sqrt(max(0f, 1f - v * v))
        val ndl = lt[0] * v + lt[1] * q
        val ndh = lt[2] * v + lt[3] * q
        val p = params(kind, gloss)
        val diff = (ambient + (1f - ambient) * max(ndl, 0f) * intensity) * p[2]
        val spec = if (p[0] > 0f) p[0] * max(ndh, 0f).pow(p[1]) else 0f
        val metal = kind == METAL
        fun ch(sh: Int): Int {
            val c = ((color shr sh) and 0xFF) / 255f
            val out = c * diff + spec * (if (metal) c else 1f)
            return (out.coerceIn(0f, 1f) * 255f + 0.5f).toInt() shl sh
        }
        return (color and 0xFF000000.toInt()) or ch(16) or ch(8) or ch(0)
    }

    /** Kesit ışık katsayıları: yan vektör [s], ön vektör [t], ışık [l], bakana yön [e]. */
    fun terms(s: V3, t: V3, l: V3, e: V3): FloatArray {
        val h = (l + e).normalized()
        return floatArrayOf(s.dot(l), t.dot(l), s.dot(h), t.dot(h))
    }
}

/**
 * v59 çizginin çizimde kullanılan görünüşü (kayıttaki fırça ayarlarından; dört çizicide aynı): kenar sertliği, doku,
 * ıslak ve yanık kenar, malzeme, damga.
 */
class StrokeLook3(
    val hardness: Float = 1f,
    val grain: Int = Grain3.NONE,
    val grainMode: Int = Grain3.MOVING,
    val grainScale: Float = 1f,
    val grainDepth: Float = 0.6f,
    val wetEdge: Float = 0f,
    val burntEdge: Float = 0f,
    val material: Int = Material3.TOON,
    val gloss: Float = 0.5f,
    val stamp: Int = Stamp3.NONE,
    val spacing: Float = 0f,
    val jitterLong: Float = 0f,
    val stampRotation: Float = 0f,
    val glaze: Boolean = false,
    /** Karışım (Blend) işleme: çizgi kendi üstüne binince birikir (sır değil). */
    val accumulate: Boolean = false,
) {
    /** Yalnız sert, dokusuz, düz renkli şerit değilse true (çizici gelişmiş yolu kullanır). */
    val advanced: Boolean get() = hardness < 0.999f || grain != Grain3.NONE || wetEdge > 0f || burntEdge > 0f || material != Material3.TOON || stamped

    /** Damga modunda mı (şekil seçili ya da aralık > 0: aralıkta nokta damgası). */
    val stamped: Boolean get() = stamp != Stamp3.NONE || spacing > 0f

    val stampKind: Int get() = if (stamp != Stamp3.NONE) stamp else if (spacing > 0f) Stamp3.DOT else Stamp3.NONE

    val stampSpacing: Float get() = if (spacing > 0f) spacing else Stamp3.defaultSpacing(stampKind)

    /** Kesitteki [v] (0 orta, 1 kenar) için örtücülük çarpanı: kenar sertliği ve ıslak kenar. */
    fun profile(v: Float): Float {
        val a = abs(v)
        if (a > 1f) return 0f
        var f = if (hardness >= 0.999f) 1f else 1f - smoothstep(hardness.coerceIn(0f, 0.995f), 1f, a)
        if (wetEdge > 0f) f *= (1f - 0.55f * wetEdge) + 0.55f * wetEdge * smoothstep(0.35f, 0.95f, a)
        return f
    }

    /** Yanık kenar: kenara doğru koyulaşan renk. */
    fun burn(color: Int, v: Float): Int {
        if (burntEdge <= 0f) return color
        val k = 1f - 0.45f * burntEdge * smoothstep(0.5f, 1f, abs(v))
        fun ch(sh: Int) = ((((color shr sh) and 0xFF) * k) + 0.5f).toInt().coerceIn(0, 255) shl sh
        return (color and 0xFF000000.toInt()) or ch(16) or ch(8) or ch(0)
    }

    companion object {
        val PLAIN = StrokeLook3()

        fun smoothstep(e0: Float, e1: Float, x: Float): Float {
            val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }

        private val cache = java.util.concurrent.ConcurrentHashMap<String, StrokeLook3>()

        /**
         * Fırça ayarlarından görünüş. v59 C1.9 çift fırça: uç (sertlik, ıslak kenar, malzeme) bu fırçadan; doku ve (bu
         * fırçada yoksa) damga ikinci fırçadan.
         */
        fun of(style: BrushStyle3): StrokeLook3 {
            val d = style.dual?.let { BrushStyle3.preset(it) } ?: return single(style)
            var s = style
            if (d.grain != Grain3.NONE) s = s.copy(grain = d.grain, grainMode = d.grainMode, grainScale = d.grainScale, grainDepth = d.grainDepth)
            if (style.stamp == Stamp3.NONE && style.spacing <= 0f && (d.stamp != Stamp3.NONE || d.spacing > 0f))
                s = s.copy(stamp = d.stamp, spacing = d.spacing, jitterLong = d.jitterLong, stampRotation = d.stampRotation)
            return single(s)
        }

        private fun single(style: BrushStyle3): StrokeLook3 = StrokeLook3(
            hardness = style.hardness.coerceIn(0f, 1f), grain = style.grain.coerceIn(0, Grain3.COUNT), grainMode = style.grainMode,
            grainScale = style.grainScale.coerceIn(0.1f, 4f), grainDepth = style.grainDepth.coerceIn(0f, 1f), wetEdge = style.wetEdge.coerceIn(0f, 1f),
            burntEdge = style.burntEdge.coerceIn(0f, 1f), material = style.material, gloss = style.gloss, stamp = style.stamp,
            spacing = style.spacing.coerceIn(0f, 3f), jitterLong = style.jitterLong.coerceIn(0f, 1f), stampRotation = style.stampRotation.coerceIn(0f, 1f),
            glaze = style.render == BrushStyle3.RENDER_GLAZE, accumulate = style.render == BrushStyle3.RENDER_BLEND,
        )

        /** Çizginin görünüşü (kayıttaki ayar metninden; önbellekli). Ayarsız (v2) çizgi düz. */
        fun of(stroke: Stroke3): StrokeLook3 {
            val key = stroke.style ?: return PLAIN
            return cache[key] ?: (BrushStyle3.decode(key)?.let { of(it) } ?: PLAIN).also { if (cache.size < 512) cache[key] = it }
        }
    }
}

/** v59 çizgi geometrisi yardımcıları (düzlem normali, damgalar); Swift `Stroke3Geom` ile aynı sonuç. */
object Stroke3Geom {
    /**
     * Düzleme yatık çizginin düzlem normali: ardışık yönlerin çapraz çarpımlarının (işareti hizalı) toplamı; düz çizgide
     * hazır düzlemin kimliğinden (ön, yan, üst). Bulunamazsa null (çizgi kameraya dönük çizilir).
     */
    fun planeNormal(points: FloatArray, planeId: String?): V3? {
        val n = points.size / 3
        var sx = 0f; var sy = 0f; var sz = 0f
        var len = 0f
        if (n >= 3) {
            var px = points[3] - points[0]; var py = points[4] - points[1]; var pz = points[5] - points[2]
            for (i in 2 until n) {
                val dx = points[3 * i] - points[3 * i - 3]; val dy = points[3 * i + 1] - points[3 * i - 2]; val dz = points[3 * i + 2] - points[3 * i - 1]
                var cx = py * dz - pz * dy; var cy = pz * dx - px * dz; var cz = px * dy - py * dx
                if (cx * sx + cy * sy + cz * sz < 0f) { cx = -cx; cy = -cy; cz = -cz }
                sx += cx; sy += cy; sz += cz
                len += sqrt(dx * dx + dy * dy + dz * dz)
                px = dx; py = dy; pz = dz
            }
        }
        val m = sqrt(sx * sx + sy * sy + sz * sz)
        // Eğrilik yeterliyse (toplam uzunluğun karesine göre) çizginin kendi düzlemi
        if (m > 1e-4f * max(len * len, 1e-6f) && m > 1e-9f) return V3(sx / m, sy / m, sz / m)
        return when (planeId) {
            "front" -> V3(0f, 0f, 1f)
            "side" -> V3(1f, 0f, 0f)
            "top" -> V3(0f, 1f, 0f)
            else -> null
        }
    }

    /** Damgalar: konum (x y z), yön (x y z), boy (kalınlık çarpanı dahil dünya), dönme, yay uzunluğu, örtücülük, renk. */
    class Stamps(val count: Int, val pos: FloatArray, val dir: FloatArray, val size: FloatArray, val rot: FloatArray, val arc: FloatArray,
                 val opacity: FloatArray, val color: IntArray)

    const val MAX_STAMPS = 6000
    private const val STAMP_SALT = 0x5A17C0DE

    /** Çizgi boyunca eşit aralıklı (kalınlığa göre) damgalar; boyuna saçılma ve dönme tohumlu. */
    fun stamps(s: Stroke3, look: StrokeLook3): Stamps {
        val n = s.count
        val arc = Dynamics3.arcLengths(s.points)
        val total = arc.lastOrNull() ?: 0f
        val rng = Rng3(s.seed xor STAMP_SALT)
        val pos = ArrayList<Float>(); val dir = ArrayList<Float>(); val size = ArrayList<Float>(); val rot = ArrayList<Float>()
        val at = ArrayList<Float>(); val op = ArrayList<Float>(); val col = ArrayList<Int>()
        var d = 0f
        var seg = 0
        var count = 0
        val spacing = look.stampSpacing
        while (count < MAX_STAMPS && n > 0) {
            if (d > total + 1e-6f) break
            while (seg < n - 2 && arc[seg + 1] < d) seg++
            val i0 = seg; val i1 = min(seg + 1, n - 1)
            val segLen = arc[i1] - arc[i0]
            val t = if (segLen > 1e-9f) ((d - arc[i0]) / segLen).coerceIn(0f, 1f) else 0f
            val w = s.widthAt(i0) + (s.widthAt(i1) - s.widthAt(i0)) * t
            // Boyuna saçılma: damga aralığın yarısına kadar ileri ya da geri
            val step = max(max(spacing * w, s.width * 0.05f), 1e-5f)
            val jitter = if (look.jitterLong > 0f) rng.nextSigned() * look.jitterLong * 0.5f * step else 0f
            val dd = (d + jitter).coerceIn(0f, total)
            var j = seg
            while (j > 0 && arc[j] > dd) j--
            while (j < n - 2 && arc[j + 1] < dd) j++
            val a0 = j; val a1 = min(j + 1, n - 1)
            val l = arc[a1] - arc[a0]
            val u = if (l > 1e-9f) ((dd - arc[a0]) / l).coerceIn(0f, 1f) else 0f
            for (k in 0..2) pos += s.points[3 * a0 + k] + (s.points[3 * a1 + k] - s.points[3 * a0 + k]) * u
            if (n >= 2) {
                val b0 = if (a1 == a0) max(0, a0 - 1) else a0
                val dx = s.points[3 * a1] - s.points[3 * b0]; val dy = s.points[3 * a1 + 1] - s.points[3 * b0 + 1]; val dz = s.points[3 * a1 + 2] - s.points[3 * b0 + 2]
                val m = sqrt(dx * dx + dy * dy + dz * dz).takeIf { it > 1e-9f } ?: 1f
                dir += dx / m; dir += dy / m; dir += dz / m
            } else { dir += 1f; dir += 0f; dir += 0f }
            size += w
            rot += if (look.stampRotation > 0f) rng.nextSigned() * look.stampRotation * PI.toFloat() else 0f
            at += dd
            op += s.opacityAt(a0) + (s.opacityAt(a1) - s.opacityAt(a0)) * u
            col += if (u < 0.5f) s.colorAt(a0) else s.colorAt(a1)
            count++
            d += step
        }
        return Stamps(count, pos.toFloatArray(), dir.toFloatArray(), size.toFloatArray(), rot.toFloatArray(), at.toFloatArray(),
            op.toFloatArray(), col.toIntArray())
    }

    /** Dokunun karo koordinatı: çizgi boyunca kayan doku (yay [s], kesit [v], taban kalınlık [width]). */
    fun movingUv(s: Float, v: Float, width: Float, scale: Float): FloatArray {
        val k = 4f * scale * max(width, 1e-5f)
        return floatArrayOf(s / k, (v * 0.5f + 0.5f) / (4f * scale))
    }

    /** Düzleme sabit doku: dünya noktasının düzlem eksenlerindeki yeri. */
    fun planeUv(p: V3, axes: Pair<V3, V3>, scale: Float): FloatArray {
        val t = Grain3.PLANE_TILE * scale
        return floatArrayOf(p.dot(axes.first) / t, p.dot(axes.second) / t)
    }

    /** Ekranı izleyen doku: ekran pikseli. */
    fun screenUv(x: Float, y: Float, scale: Float): FloatArray = floatArrayOf(x / (Grain3.SIZE * scale), y / (Grain3.SIZE * scale))

    @Suppress("unused")
    private fun rot2(x: Float, y: Float, a: Float): FloatArray = floatArrayOf(x * cos(a) - y * sin(a), x * sin(a) + y * cos(a))
}
