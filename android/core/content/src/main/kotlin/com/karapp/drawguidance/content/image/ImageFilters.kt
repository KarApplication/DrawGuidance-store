package com.karapp.drawguidance.content.image

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** v59 C6 Procreate'teki filtreler. */
enum class FilterKind { NONE, MOTION_BLUR, PERSPECTIVE_BLUR, BLOOM, GLITCH, CHROMATIC }

/**
 * v59 C6 filtre ayarı: [amount] 0..1 güç; [angle] hareket bulanıklığının yönü (derece); [cx],[cy] perspektif
 * bulanıklığının ve renk sapmasının merkezi (0..1); [seed] glitch'in rastgeleliği (aynı tohum aynı sonuç).
 */
data class FilterSpec(
    val kind: FilterKind = FilterKind.NONE,
    val amount: Float = 0.5f,
    val angle: Float = 0f,
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
    val seed: Int = 1,
) {
    val isIdentity: Boolean get() = kind == FilterKind.NONE || amount <= 0f
}

/** v59 C6 gradyan harita: parlaklık 0..1 → renk (duraklar artan sırada); [strength] özgün renkle karışım. */
data class GradientMap(val id: String, val stops: List<Pair<Float, Int>>, val strength: Float = 1f) {
    fun withStrength(s: Float) = copy(strength = s.coerceIn(0f, 1f))
}

/**
 * v59 C6 filtreler ve gradyan harita (saf Kotlin, ARGB; saydamlık korunur). iOS `ImageFilters` aynı formüllerle
 * aynı sonucu verir (testlerde karşılaştırılır).
 */
object ImageFilters {

    /** Hazır gradyan haritalar (Procreate'teki kütüphane gibi); adlar `gm_<id>` metin anahtarlarında. */
    val PRESETS: List<GradientMap> = listOf(
        GradientMap("noir", listOf(0f to 0xFF000000.toInt(), 1f to 0xFFFFFFFF.toInt())),
        GradientMap("sunset", listOf(0f to 0xFF1B1035.toInt(), 0.45f to 0xFFC2185B.toInt(), 0.75f to 0xFFFF8F00.toInt(), 1f to 0xFFFFF59D.toInt())),
        GradientMap("ocean", listOf(0f to 0xFF02111F.toInt(), 0.5f to 0xFF0277BD.toInt(), 1f to 0xFFB3E5FC.toInt())),
        GradientMap("neon", listOf(0f to 0xFF12002B.toInt(), 0.5f to 0xFFD500F9.toInt(), 1f to 0xFF00E5FF.toInt())),
        GradientMap("forest", listOf(0f to 0xFF0B1A0B.toInt(), 0.5f to 0xFF2E7D32.toInt(), 1f to 0xFFDCEDC8.toInt())),
        GradientMap("fire", listOf(0f to 0xFF000000.toInt(), 0.35f to 0xFF8B0000.toInt(), 0.7f to 0xFFFF6F00.toInt(), 1f to 0xFFFFFF8D.toInt())),
        GradientMap("lavender", listOf(0f to 0xFF2A1B3D.toInt(), 0.5f to 0xFF7E57C2.toInt(), 1f to 0xFFF3E5F5.toInt())),
        GradientMap("sepia", listOf(0f to 0xFF2B1A0E.toInt(), 0.6f to 0xFFA67C52.toInt(), 1f to 0xFFFFF3E0.toInt())),
    )

    fun preset(id: String): GradientMap? = PRESETS.firstOrNull { it.id == id }

    fun apply(src: IntArray, w: Int, h: Int, spec: FilterSpec): IntArray {
        require(src.size >= w * h && w > 0 && h > 0)
        if (spec.isIdentity) return src.copyOf()
        val a = spec.amount.coerceIn(0f, 1f)
        return when (spec.kind) {
            FilterKind.NONE -> src.copyOf()
            FilterKind.MOTION_BLUR -> motionBlur(src, w, h, max(1, (a * min(w, h) * 0.05f).roundToInt()), spec.angle)
            FilterKind.PERSPECTIVE_BLUR -> perspectiveBlur(src, w, h, a, spec.cx, spec.cy)
            FilterKind.BLOOM -> bloom(src, w, h, a)
            FilterKind.GLITCH -> glitch(src, w, h, a, spec.seed)
            FilterKind.CHROMATIC -> chromatic(src, w, h, a, spec.cx, spec.cy)
        }
    }

    private fun clamp8(v: Float): Int = if (v <= 0f) 0 else if (v >= 255f) 255 else (v + 0.5f).toInt()

    /** Doğrusal hareket bulanıklığı: [r] piksel uzunluğunda, [angle] yönünde 2r+1 örnek ortalaması. */
    fun motionBlur(src: IntArray, w: Int, h: Int, r: Int, angle: Float): IntArray {
        val rad = Math.toRadians(angle.toDouble())
        val dx = cos(rad).toFloat(); val dy = sin(rad).toFloat()
        val offX = IntArray(2 * r + 1) { k -> ((k - r) * dx).roundToInt() }
        val offY = IntArray(2 * r + 1) { k -> ((k - r) * dy).roundToInt() }
        val out = IntArray(w * h)
        val n = 2 * r + 1
        for (y in 0 until h) for (x in 0 until w) {
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in 0 until n) {
                val c = src[(y + offY[k]).coerceIn(0, h - 1) * w + (x + offX[k]).coerceIn(0, w - 1)]
                sa += c ushr 24; sr += c shr 16 and 0xFF; sg += c shr 8 and 0xFF; sb += c and 0xFF
            }
            out[y * w + x] = (sa / n shl 24) or (sr / n shl 16) or (sg / n shl 8) or (sb / n)
        }
        return out
    }

    /** Perspektif (yakınlaşma) bulanıklığı: her piksel merkeze doğru [amount]·%25 uzunluğunda 12 örnekle. */
    fun perspectiveBlur(src: IntArray, w: Int, h: Int, amount: Float, cx: Float, cy: Float): IntArray {
        val px = cx * (w - 1); val py = cy * (h - 1)
        val steps = 12
        val s = amount * 0.25f
        val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (i in 0 until steps) {
                val t = 1f - s * i / (steps - 1)
                val sx = (px + (x - px) * t).roundToInt().coerceIn(0, w - 1)
                val sy = (py + (y - py) * t).roundToInt().coerceIn(0, h - 1)
                val c = src[sy * w + sx]
                sa += c ushr 24; sr += c shr 16 and 0xFF; sg += c shr 8 and 0xFF; sb += c and 0xFF
            }
            out[y * w + x] = (sa / steps shl 24) or (sr / steps shl 16) or (sg / steps shl 8) or (sb / steps)
        }
        return out
    }

    private fun lum(c: Int): Float = (0.2126f * (c shr 16 and 0xFF) + 0.7152f * (c shr 8 and 0xFF) + 0.0722f * (c and 0xFF)) / 255f

    /** Işıma: parlaklığı eşiğin (0,6) üstündeki yerler bulanıklaştırılıp ekran karışımıyla eklenir. */
    fun bloom(src: IntArray, w: Int, h: Int, amount: Float): IntArray {
        val thr = 0.6f
        val bright = IntArray(w * h) { i ->
            val c = src[i]
            val k = ((lum(c) - thr) / (1f - thr)).coerceIn(0f, 1f) * ((c ushr 24) / 255f)
            (0xFF shl 24) or (clamp8((c shr 16 and 0xFF) * k) shl 16) or (clamp8((c shr 8 and 0xFF) * k) shl 8) or clamp8((c and 0xFF) * k)
        }
        val r = max(1, (min(w, h) * 0.03f * (0.4f + amount)).roundToInt())
        val blurred = ImageEffects.blur(bright, w, h, r)
        val k = 0.5f + amount * 1.5f
        return IntArray(w * h) { i ->
            val c = src[i]; val b = blurred[i]
            fun ch(s: Int): Int {
                val v = (c shr s and 0xFF) / 255f; val g = ((b shr s and 0xFF) / 255f * k).coerceIn(0f, 1f)
                return clamp8((1f - (1f - v) * (1f - g)) * 255f)
            }
            (c and 0xFF000000.toInt()) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }

    /** Tohumlu rastgele sayı (iOS ile aynı dizi): doğrusal eşlik üreteci. */
    class Lcg(seed: Int) {
        private var s: Long = (seed.toLong() and 0x7FFFFFFF).let { if (it == 0L) 1L else it }
        fun next(): Int { s = (s * 1103515245L + 12345L) and 0x7FFFFFFFL; return s.toInt() }
        /** 0..1 */
        fun float(): Float = next() / 2147483647f
    }

    /** Glitch: tohumlu yatay bantlar kaydırılır, kırmızı kanal bantta ayrıca kayar. */
    fun glitch(src: IntArray, w: Int, h: Int, amount: Float, seed: Int): IntArray {
        val out = src.copyOf()
        val rnd = Lcg(seed)
        val bands = 4 + (amount * 20f).roundToInt()
        val maxShift = max(1, (w * 0.08f * amount).roundToInt())
        for (b in 0 until bands) {
            val bh = max(2, (rnd.float() * h * 0.05f).roundToInt())
            val y0 = (rnd.float() * (h - 1)).roundToInt()
            val shift = ((rnd.float() * 2f - 1f) * maxShift).roundToInt()
            val red = ((rnd.float() * 2f - 1f) * maxShift * 0.5f).roundToInt()
            for (y in y0 until min(h, y0 + bh)) for (x in 0 until w) {
                val base = src[y * w + (x - shift).coerceIn(0, w - 1)]
                val rc = src[y * w + (x - shift - red).coerceIn(0, w - 1)]
                out[y * w + x] = (base and 0xFF00FFFF.toInt()) or (rc and 0x00FF0000)
            }
        }
        return out
    }

    /** Renk sapması: kırmızı merkezden dışa, mavi içe doğru [amount]·%2 ölçekle örneklenir. */
    fun chromatic(src: IntArray, w: Int, h: Int, amount: Float, cx: Float, cy: Float): IntArray {
        val px = cx * (w - 1); val py = cy * (h - 1)
        val k = amount * 0.02f
        fun at(x: Int, y: Int, s: Float): Int {
            val sx = (px + (x - px) * s).roundToInt().coerceIn(0, w - 1)
            val sy = (py + (y - py) * s).roundToInt().coerceIn(0, h - 1)
            return src[sy * w + sx]
        }
        return IntArray(w * h) { i ->
            val x = i % w; val y = i / w
            val c = src[i]
            val r = at(x, y, 1f - k) shr 16 and 0xFF
            val b = at(x, y, 1f + k) and 0xFF
            (c and 0xFF00FF00.toInt()) or (r shl 16) or b
        }
    }

    /** Duraklar arasında renk (parlaklık [t] 0..1). */
    fun mapColor(map: GradientMap, t: Float): Int {
        val stops = map.stops
        if (t <= stops.first().first) return stops.first().second
        if (t >= stops.last().first) return stops.last().second
        for (i in 1 until stops.size) {
            val (t1, c1) = stops[i]
            if (t <= t1) {
                val (t0, c0) = stops[i - 1]
                val f = (t - t0) / (t1 - t0)
                fun mix(s: Int) = clamp8((c0 shr s and 0xFF) + ((c1 shr s and 0xFF) - (c0 shr s and 0xFF)) * f)
                return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
            }
        }
        return stops.last().second
    }

    /** Gradyan harita: her pikselin parlaklığı haritadaki renge; [GradientMap.strength] ile karışım; saydamlık korunur. */
    fun gradientMap(src: IntArray, map: GradientMap): IntArray {
        val st = map.strength.coerceIn(0f, 1f)
        val lut = IntArray(256) { mapColor(map, it / 255f) }
        return IntArray(src.size) { i ->
            val c = src[i]
            val m = lut[(lum(c) * 255f + 0.5f).toInt().coerceIn(0, 255)]
            fun mix(s: Int) = clamp8((c shr s and 0xFF) + ((m shr s and 0xFF) - (c shr s and 0xFF)) * st)
            (c and 0xFF000000.toInt()) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
        }
    }

    /** Efekt penceresinin sırası: görünüm ve ayarlar ([ImageEffects]), sonra filtre, en son gradyan harita. */
    fun applyAll(src: IntArray, w: Int, h: Int, look: ImageLook, adjust: ImageAdjust, filter: FilterSpec, gradient: GradientMap?, cancelled: () -> Boolean = { false }): IntArray {
        var px = ImageEffects.apply(src, w, h, look, adjust, cancelled)
        if (cancelled()) return px
        if (!filter.isIdentity) px = apply(px, w, h, filter)
        if (gradient != null && gradient.strength > 0f) px = gradientMap(px, gradient)
        return px
    }
}
