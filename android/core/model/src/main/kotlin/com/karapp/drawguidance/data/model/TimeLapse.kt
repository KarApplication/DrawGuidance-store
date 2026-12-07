package com.karapp.drawguidance.data.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * v59 K14c zaman atlamalı kayıt (time-lapse): açık sayfanın çizimi, çizim sırasıyla (listedeki sıra) baştan sona
 * yeniden oluşturulur. Fırça izleri noktaları ilerledikçe uzar; nesneler (şekil, yazı, resim, formül, kement dolgu)
 * sıraları gelince bütün olarak belirir. Süre çizgilere nokta sayılarıyla (üst sınırlı) dağıtılır; böylece kısa bir
 * çizgi bir kareden, uzun bir gölgelendirme birkaç saniyeden fazla sürmez. Video sonunda bitmiş resim bir süre durur.
 * Saf (Android ve iOS'ta aynı kural; Swift `TimeLapse`).
 */
object TimeLapse {
    enum class Format(val extension: String, val mime: String) { MP4("mp4", "video/mp4"), GIF("gif", "image/gif") }

    data class Options(
        /** Çizimin oluşma süresi (saniye; bitmiş resmin beklemesi hariç). */
        val seconds: Int = 10,
        val format: Format = Format.MP4,
        /** Uzun kenar (piksel). GIF en çok [GIF_MAX_SIDE]. */
        val maxSide: Int = 1080,
        /** Sonda bitmiş resmin bekleme süresi (saniye). */
        val holdSeconds: Float = 2f,
    ) {
        val fps: Int get() = if (format == Format.GIF) GIF_FPS else VIDEO_FPS
    }

    const val VIDEO_FPS = 30
    const val GIF_FPS = 12
    const val GIF_MAX_SIDE = 480
    val SECONDS = listOf(5, 10, 20, 30)
    val SIDES = listOf(720, 1080)

    /** Bir fırça izinin süre payı en çok bu kadar nokta sayılır (uzun izler videoyu yutmasın). */
    private const val MAX_WEIGHT = 240
    /** Nesnenin süre payı. */
    private const val OBJECT_WEIGHT = 12

    /** Çizim noktalarıyla ilerler mi (değilse bütün olarak belirir). */
    fun grows(s: Stroke): Boolean =
        !s.brushType.isObject && s.brushType != BrushType.LASSO_FILL && s.points.size > 2

    fun weight(s: Stroke): Int = if (grows(s)) min(MAX_WEIGHT, max(1, s.points.size)) else OBJECT_WEIGHT

    /** Video boyutu: tuval oranı korunur, uzun kenar [maxSide] (tuvalden büyük değil), kenarlar çift (H.264). */
    fun size(canvasW: Int, canvasH: Int, options: Options): Pair<Int, Int> {
        val side = if (options.format == Format.GIF) min(options.maxSide, GIF_MAX_SIDE) else options.maxSide
        val long = max(1, max(canvasW, canvasH))
        val k = min(1f, side.toFloat() / long)
        fun even(v: Float) = max(2, (v.roundToInt() / 2) * 2)
        return even(canvasW * k) to even(canvasH * k)
    }

    /** Toplam kare: oluşma kareleri + bekleme kareleri. */
    fun frameCount(options: Options): Int = buildFrames(options) + holdFrames(options)

    fun buildFrames(options: Options): Int = max(1, options.seconds.coerceIn(1, 120) * options.fps)

    fun holdFrames(options: Options): Int = (options.holdSeconds.coerceIn(0f, 10f) * options.fps).roundToInt()

    /**
     * Çizimin [t] (0..1) anındaki hali: baştan tamamlanmış çizimler ve sıradaki çizimin noktalarının baştaki kısmı
     * (en az iki nokta). t=1 bütün liste (aynı nesne).
     */
    fun at(strokes: List<Stroke>, t: Float): List<Stroke> {
        if (strokes.isEmpty() || t >= 1f) return strokes
        if (t <= 0f) return emptyList()
        val total = strokes.sumOf { weight(it).toLong() }.coerceAtLeast(1)
        var budget = t.toDouble() * total
        for ((i, s) in strokes.withIndex()) {
            val w = weight(s)
            if (budget >= w) { budget -= w; continue }
            val done = strokes.subList(0, i)
            if (!grows(s)) return done.toList()
            val n = (s.points.size * (budget / w)).toInt()
            if (n < 2) return done.toList()
            return done + s.copy(points = s.points.subList(0, n))
        }
        return strokes
    }

    /** [frame]. karenin çizimleri ([frameCount] karede; bekleme karelerinde bütün çizim). */
    fun frame(strokes: List<Stroke>, frame: Int, options: Options): List<Stroke> {
        val build = buildFrames(options)
        if (frame >= build - 1) return strokes
        return at(strokes, (frame + 1).toFloat() / build)
    }
}
