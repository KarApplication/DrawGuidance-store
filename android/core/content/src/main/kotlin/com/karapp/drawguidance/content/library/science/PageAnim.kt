package com.karapp.drawguidance.content.library.science

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * v64 K13 (fen planı F7) not sayfasının canlandırmayla dışa aktarılması: şekil başına ayar, süre, kareler ve hedef boyuta sığdırma.
 * Saf (iOS `PageAnim` ile aynı); kareleri uygulama çizer.
 */
object PageAnim {
    const val MAX_SECONDS = 30
    /** Süre seçenekleri (s); 0: otomatik (en uzun canlandırmanın bir turu). */
    val SECONDS = listOf(0, 5, 10, 20, 30)
    val FPS = listOf(10, 15, 24)
    val GIF_SIDES = listOf(360, 480, 600, 720)
    val MP4_SIDES = listOf(720, 1080)
    /** Hedef dosya boyutu (MB); 0: yok. */
    val TARGETS = listOf(0, 1, 5, 16)
    val SPEEDS = listOf(0.5, 1.0, 2.0)
    val DELAYS = listOf(0.0, 1.0, 2.0, 3.0, 5.0)
    /** Taramanın bir gidip gelmesi (s). */
    const val SWEEP = 4.0

    enum class Quality(val colors: Int, val bpp: Double) { SMALL(63, 0.05), BALANCED(127, 0.09), HIGH(255, 0.16) }

    /** Sayfadaki canlandırılabilir şekil ve dışa aktarma ayarı. [sweep] doluysa o değer aralığında gidip gelir. */
    data class Item(
        val id: String, val model: ParamModel, val raw: Map<String, String>, val include: Boolean = true,
        val delay: Double = 0.0, val speed: Double = 1.0, val loop: Boolean = true, val trace: Boolean = false, val sweep: String? = null,
    )

    /** Şeklin varsayılan canlandırması; hareketi ve taranacak değeri yoksa null. */
    fun item(id: String, model: ParamModel, raw: Map<String, String>): Item? {
        val v = model.values(raw)
        if (model.motionPeriod(v) != null) return Item(id, model, raw)
        val d = model.sweepable(v).firstOrNull() ?: return null
        return Item(id, model, raw, sweep = d.key)
    }

    /** Bir tur (s, 1× hızda). */
    fun period(i: Item): Double = if (i.sweep != null) SWEEP else (i.model.motionPeriod(i.model.values(i.raw)) ?: SWEEP).coerceIn(0.3, 30.0)

    /** [t] saniyedeki değerler. */
    fun raw(i: Item, t: Double): Map<String, String> {
        val p = period(i); var q = max(0.0, t - i.delay) * i.speed
        if (!i.loop) q = min(q, p)
        val d = i.sweep?.let { i.model.def(it) }
        if (d != null) {
            val f = (q % p) / p; val tri = if (f < 0.5) f * 2 else 2 - f * 2
            val (lo, hi) = i.model.sweepRange(d, i.model.values(i.raw))
            return i.raw + (d.key to ParamModel.store(lo + (hi - lo) * tri))
        }
        return i.raw + (ParamValues.TIME to ParamModel.store(q)) + (if (i.trace) mapOf(ParamValues.TRACE to "1") else emptyMap())
    }

    /** Kaydın süresi (s): seçilen ya da en uzun canlandırmanın bir turu (gecikmesiyle). */
    fun seconds(items: List<Item>, chosen: Int): Double {
        if (chosen > 0) return chosen.coerceAtMost(MAX_SECONDS).toDouble()
        return (items.filter { it.include }.maxOfOrNull { it.delay + period(it) / it.speed } ?: 1.0).coerceIn(1.0, MAX_SECONDS.toDouble())
    }

    fun frames(seconds: Double, fps: Int): Int = max(1, (seconds * fps).roundToInt())

    /** Kare boyutu: oran korunur, uzun kenar [side]; kenarlar çift (H.264). En çok 2× büyütülür (seçili alan). */
    fun size(w: Double, h: Double, side: Int): Pair<Int, Int> {
        val k = min(2.0, side / max(1.0, max(w, h)))
        fun even(v: Double) = max(2, (v / 2).roundToInt() * 2)
        return even(w * k) to even(h * k)
    }

    /** Video bit hızı: hareketli piksel oranına ([motion] 0..1) göre; hedef verilmişse onu aşmaz. */
    fun bitrate(w: Int, h: Int, fps: Int, q: Quality, motion: Double, seconds: Double, targetMb: Int): Int {
        val b = w.toDouble() * h * fps * q.bpp * (0.35 + 5 * motion.coerceIn(0.0, 0.25))
        val cap = if (targetMb > 0) targetMb * 1e6 * 8 * 0.9 / max(seconds, 1.0) else 1e9
        return min(b, cap).coerceIn(150_000.0, 40_000_000.0).toInt()
    }

    /**
     * Hedefe sığacak (kenar, kare hızı): önce 15 kareye, sonra adım adım küçük kenara, en son 10 kareye iner. [bytes] şimdiki
     * ayarın tahmini ya da gerçek boyutu. En küçük ayar bile sığmıyorsa o döner.
     */
    fun fit(bytes: Long, targetMb: Int, side: Int, fps: Int, sides: List<Int>): Pair<Int, Int> {
        if (targetMb <= 0 || bytes <= limit(targetMb)) return side to fps
        fun guess(s: Int, f: Int) = bytes * (s.toDouble() / side).pow(1.6) * (f.toDouble() / fps).pow(0.9)
        val down = (sides.filter { it < side }.sortedDescending() + listOf(240).filter { it < side })
        val steps = ArrayList<Pair<Int, Int>>()
        val f1 = min(fps, 15); if (f1 < fps) steps += side to f1
        for (s in down) steps += s to f1
        if (f1 > 10) { steps += side to 10; for (s in down) steps += s to 10 }
        steps.sortWith(compareByDescending<Pair<Int, Int>> { guess(it.first, it.second) }.thenByDescending { it.first })
        return steps.firstOrNull { guess(it.first, it.second) <= limit(targetMb) } ?: steps.lastOrNull() ?: (side to fps)
    }

    /** Hedefin güvenli sınırı (bayt). */
    fun limit(targetMb: Int): Long = (targetMb * 1_000_000L * 95) / 100
}
