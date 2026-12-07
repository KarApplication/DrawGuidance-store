package com.karapp.drawguidance.data.images

import android.content.Context
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.screens.sketch3d.OrbitMp4
import java.io.File

/**
 * v59 K14d animasyonun Android yazıcısı: her kare açık sayfanın yalnız o kare katmanıyla (ve arka/ön plan katmanıyla;
 * soğan kabuğu olmadan) çizilir. GIF sonsuz döner; MP4 bir tur (ileri-geri seçiliyse dönüşüyle) yazılır. Boyut ve
 * biçim kuralları zaman atlamalı kayıtla aynı ([TimeLapse.size]).
 */
object AnimationExport {
    fun encode(
        context: Context, exporter: ImageExporter, canvas: CanvasUi, settings: AnimationAssist.Settings,
        format: TimeLapse.Format, maxSide: Int, fileName: String,
        progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ): File? {
        val s = settings.normalized()
        val page = canvas.currentPage
        val strokes = canvas.pages.getOrElse(page) { canvas.strokes }
        val frames = AnimationAssist.frameIndices(canvas.layers.size, s)
        if (frames.isEmpty()) return null
        val seq = AnimationAssist.sequence(frames.size, s.loop)
        val (w, h) = TimeLapse.size(canvas.width, canvas.height, TimeLapse.Options(format = format, maxSide = maxSide))
        val dir = File(context.cacheDir, "animation").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, ImageExporter.safeName(fileName.ifBlank { ImageExporter.defaultFileName(canvas.name) }) + "." + format.extension)
        // Her kare bir kez çizilir (ileri-geride dönüş kareleri yeniden kullanılır)
        val cache = HashMap<Int, IntArray>()
        var stopped = false
        fun pixels(f: Int): IntArray = cache.getOrPut(f) {
            val doc = canvas.copy(layers = AnimationAssist.displayLayers(canvas.layers, f, s, onion = false))
            TimeLapseExport.frame(exporter, doc, page, strokes, w, h)
        }
        when (format) {
            TimeLapse.Format.GIF -> {
                val g = com.karapp.drawguidance.content.model3d.GifWriter(w, h, delayCs = AnimationAssist.gifDelayCs(s.fps))
                for ((i, f) in seq.withIndex()) {
                    if (cancelled()) { stopped = true; break }
                    progress(i.toFloat() / seq.size)
                    g.addFrame(pixels(f))
                }
                if (!stopped) out.writeBytes(g.finish())
            }
            TimeLapse.Format.MP4 -> {
                val rep = AnimationAssist.videoRepeat(s.fps)
                val total = seq.size * rep
                OrbitMp4.encode(out, w, h, AnimationAssist.videoFps(s.fps), total) { i ->
                    progress(i.toFloat() / total)
                    if (cancelled()) stopped = true
                    pixels(seq[(i / rep).coerceIn(0, seq.lastIndex)])
                }
            }
        }
        progress(1f)
        if (stopped) { out.delete(); return null }
        return out
    }
}
