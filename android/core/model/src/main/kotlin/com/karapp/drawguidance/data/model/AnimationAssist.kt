package com.karapp.drawguidance.data.model

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

/**
 * v59 K14d animasyon yardımcısı: açık sayfanın katmanları kare olarak kullanılır (alttaki katman 1. kare). Düzenlerken
 * yalnız etkin kare tam görünür; soğan kabuğu açıksa önceki ve sonraki birkaç kare azalan opaklıkla altta görünür.
 * İstenirse ilk katman arka plan, son katman ön plan olarak her karede kalır. Oynatma ve dışa aktarma (GIF/MP4) aynı
 * kare sırasını kullanır. Ayarlar oturumluktur (dosyaya yazılmaz). Saf (Android ve iOS'ta aynı kural; Swift
 * `AnimationAssist`).
 */
object AnimationAssist {
    enum class Loop { LOOP, PING_PONG, ONE_SHOT }

    data class Settings(
        val fps: Int = 8,
        /** Soğan kabuğunda her yönde gösterilen kare sayısı (0 kapalı). */
        val onionFrames: Int = 2,
        /** En yakın soğan karesinin opaklığı (uzaklaştıkça azalır). */
        val onionOpacity: Float = 0.35f,
        val loop: Loop = Loop.LOOP,
        /** İlk katman her karede görünür (kare sayılmaz). */
        val background: Boolean = false,
        /** Son katman her karede görünür (kare sayılmaz). */
        val foreground: Boolean = false,
    ) {
        fun normalized(): Settings = copy(
            fps = fps.coerceIn(MIN_FPS, MAX_FPS),
            onionFrames = onionFrames.coerceIn(0, MAX_ONION),
            onionOpacity = onionOpacity.coerceIn(0.05f, 1f),
        )
    }

    const val MIN_FPS = 1
    const val MAX_FPS = 30
    const val MAX_ONION = 5
    /** MP4 bu hızın altına inmez: her kare birkaç kez yazılır (bazı oynatıcılar düşük hızı sevmez). */
    const val VIDEO_MIN_FPS = 24

    /** Kare olan katmanların indeksleri (alttan üste); arka/ön plan katmanı kare değildir. */
    fun frameIndices(layerCount: Int, s: Settings): List<Int> {
        if (layerCount <= 0) return emptyList()
        val bg = s.background && layerCount >= 2
        val fg = s.foreground && layerCount - (if (bg) 1 else 0) >= 2
        val from = if (bg) 1 else 0
        val to = if (fg) layerCount - 2 else layerCount - 1
        return (from..to).toList()
    }

    /** Etkin katmana göre etkin kare (etkin katman kare değilse en yakın kare). */
    fun frameOf(layers: List<Layer>, activeId: String?, s: Settings): Int {
        val frames = frameIndices(layers.size, s)
        if (frames.isEmpty()) return 0
        val i = layers.indexOfFirst { it.id == activeId }.let { if (it < 0) frames.first() else it }
        val exact = frames.indexOf(i)
        if (exact >= 0) return exact
        return frames.indices.minByOrNull { abs(frames[it] - i) } ?: 0
    }

    /**
     * Ekranda gösterilecek katmanlar: [frame]. kare olduğu gibi; arka/ön plan olduğu gibi; [onion] açıksa yakın
     * kareler görünür ve opaklığı `onionOpacity·(1 − (d−1)/n)` ile çarpılır; kalan kareler gizli. Gizli katman
     * (kullanıcının kapattığı) gizli kalır.
     */
    fun displayLayers(layers: List<Layer>, frame: Int, s: Settings, onion: Boolean = true): List<Layer> {
        val frames = frameIndices(layers.size, s)
        if (frames.isEmpty()) return layers
        val n = if (onion) s.onionFrames.coerceIn(0, MAX_ONION) else 0
        val cur = frame.coerceIn(0, frames.lastIndex)
        return layers.mapIndexed { i, l ->
            val f = frames.indexOf(i)
            when {
                f < 0 -> l
                f == cur -> l
                n > 0 && abs(f - cur) <= n -> {
                    val d = abs(f - cur)
                    val k = s.onionOpacity.coerceIn(0.05f, 1f) * (1f - (d - 1).toFloat() / n)
                    l.copy(opacity = l.opacity * k)
                }
                else -> l.copy(visible = false)
            }
        }
    }

    /** Bir oynatma turundaki kare sırası (ileri-geri: 0..n-1..1). */
    fun sequence(frameCount: Int, loop: Loop): List<Int> {
        if (frameCount <= 0) return emptyList()
        val fwd = (0 until frameCount).toList()
        return if (loop == Loop.PING_PONG && frameCount > 2) fwd + (frameCount - 2 downTo 1) else fwd
    }

    /** Oynatmada [tick]. adımın karesi; tek seferlikte son karede durur. */
    fun playFrame(tick: Int, frameCount: Int, loop: Loop): Int {
        val seq = sequence(frameCount, loop)
        if (seq.isEmpty()) return 0
        if (loop == Loop.ONE_SHOT) return seq[tick.coerceIn(0, seq.lastIndex)]
        return seq[((tick % seq.size) + seq.size) % seq.size]
    }

    /** Tek seferlik oynatma bitti mi. */
    fun finished(tick: Int, frameCount: Int, loop: Loop): Boolean = loop == Loop.ONE_SHOT && tick >= frameCount - 1

    /** Dışa aktarmada kare başına yazılan video karesi sayısı ve video hızı (MP4). */
    fun videoRepeat(fps: Int): Int = max(1, ceil(VIDEO_MIN_FPS.toDouble() / fps.coerceIn(MIN_FPS, MAX_FPS)).toInt())

    fun videoFps(fps: Int): Int = fps.coerceIn(MIN_FPS, MAX_FPS) * videoRepeat(fps)

    /** GIF kare gecikmesi (santisaniye, en az 2: tarayıcılar daha kısasını yavaşlatır). */
    fun gifDelayCs(fps: Int): Int = max(2, Math.round(100f / fps.coerceIn(MIN_FPS, MAX_FPS)))

    /** Yeni kare katmanının adı ("Kare 3" gibi; [prefix] dile göre). */
    fun nextFrameName(prefix: String, layers: List<Layer>): String {
        var n = layers.size + 1
        while (layers.any { it.name == "$prefix $n" }) n++
        return "$prefix $n"
    }
}
