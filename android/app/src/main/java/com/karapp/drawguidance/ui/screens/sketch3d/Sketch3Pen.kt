package com.karapp.drawguidance.ui.screens.sketch3d

/**
 * v58 B5 3B Çizim'de kalem girdisi: 2B tuvalle aynı kurallar (Android `PenInput`, `Stylus`).
 *
 * - **Avuç reddi:** kalemle çizerken öteki dokunuşlar (avuç, parmak) yok sayılır; çizgi iptal olmaz, döndürme ya da
 *   kaydırmaya geçilmez.
 * - **Ara noktalar:** hızlı kalemde olayın içindeki geçmiş noktalar (basınç, eğim, yön dahil) çizgiye eklenir.
 * - **Silgi:** kalemin silgi ucu ya da (ayar açıksa) yan tuşu o çizgi için silgiye geçirir.
 * - **Ayarlar:** kalem tanıma kapalıysa kalem parmak gibi çizer; basınç ya da eğim ayarı kapalıysa o değer kullanılmaz.
 */
object Sketch3Pen {
    /** Bir kalem örneği (ekran px, ms, basınç 0..1, eğim 0..1 (0 dik), yön 0..1 (0 bilinmiyor)). */
    data class Sample(val x: Float, val y: Float, val t: Long, val pressure: Float = 1f, val tilt: Float = 0f, val orient: Float = 0f)

    /** Kalem ayarları (uygulamada `Stylus`; testlerde elle). */
    data class Settings(val penFeatures: Boolean = true, val pressure: Boolean = true, val tilt: Boolean = true, val sideButtonErases: Boolean = true)

    /** Bu dokunuşta kullanılacak araç: kalem silgi ucu ya da yan tuşu silgiye geçirir (yalnız kalem aracında). */
    fun toolFor(selected: SketchTool, eraserTip: Boolean, sideButton: Boolean, settings: Settings): SketchTool {
        if (selected != SketchTool.PEN) return selected
        val erase = eraserTip || (settings.penFeatures && settings.sideButtonErases && sideButton)
        return if (erase) SketchTool.ERASER else selected
    }

    /** Kaydedilecek basınç: parmakta, kalem tanıma ya da basınç ayarı kapalıyken 1. */
    fun pressure(raw: Float, stylus: Boolean, settings: Settings): Float =
        if (!stylus || !settings.penFeatures || !settings.pressure || !raw.isFinite()) 1f else raw.coerceIn(0f, 1f)

    fun tilt(raw: Float, stylus: Boolean, settings: Settings): Float =
        if (!stylus || !settings.penFeatures || !settings.tilt || !raw.isFinite()) 0f else raw.coerceIn(0f, 1f)

    fun orient(raw: Float, stylus: Boolean, settings: Settings): Float =
        if (!stylus || !settings.penFeatures || !settings.tilt || !raw.isFinite()) 0f else raw.coerceIn(0f, 1f)

    /**
     * v59 C2 hareket tahmini (B5.9): son iki noktanın hızıyla bir kare sonrası tahmini nokta (yalnız önizlemede çizilir,
     * çizgiye girmez). Uzunluk [maxPx] ile sınırlı; hareket yoksa null.
     */
    fun predict(xs: List<Float>, ys: List<Float>, maxPx: Float = 40f): Pair<Float, Float>? {
        val n = minOf(xs.size, ys.size)
        if (n < 2) return null
        var dx = xs[n - 1] - xs[n - 2]; var dy = ys[n - 1] - ys[n - 2]
        val l = kotlin.math.sqrt(dx * dx + dy * dy)
        if (l < 0.5f) return null
        if (l > maxPx) { dx *= maxPx / l; dy *= maxPx / l }
        return (xs[n - 1] + dx) to (ys[n - 1] + dy)
    }

    /** Kalemle çizilirken (kalem ya da silgi ucuyla başlamış çizim) öteki dokunuşlar yok sayılır. */
    fun palmRejects(penDrawing: Boolean, pressedCount: Int): Boolean = penDrawing && pressedCount >= 2

    /** Örneklerin basınçları: hepsi 1 ise null (düz kalınlık). */
    fun pressures(samples: List<Sample>): FloatArray? =
        if (samples.all { it.pressure == 1f }) null else FloatArray(samples.size) { samples[it].pressure }

    fun xy(samples: List<Sample>): FloatArray = FloatArray(samples.size * 2) { i -> if (i % 2 == 0) samples[i / 2].x else samples[i / 2].y }
}
