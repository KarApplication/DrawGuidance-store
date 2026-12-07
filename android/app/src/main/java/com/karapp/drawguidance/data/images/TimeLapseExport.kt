package com.karapp.drawguidance.data.images

import android.content.Context
import android.graphics.Bitmap
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Layers
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.screens.sketch3d.OrbitMp4
import java.io.File

/**
 * v59 K14c zaman atlamalı kaydın Android yazıcısı: her kare açık sayfanın o anki hali olarak (kağıt, arka plan,
 * katmanlar ve maskelerle; kılavuz çizgileri olmadan) çizilir ve H.264 MP4'e ya da GIF'e yazılır. Dosya önce
 * önbellekte oluşur, sonra galeriye (Movies/DrawGuidance ya da GIF için Pictures/DrawGuidance) kopyalanır.
 */
object TimeLapseExport {
    /** Kodlanmış dosya (önbellekte). [progress] 0..1; [cancelled] true dönerse durur ve null döner. */
    fun encode(
        context: Context, exporter: ImageExporter, canvas: CanvasUi, options: TimeLapse.Options, fileName: String,
        progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false },
    ): File? {
        val page = canvas.currentPage
        val strokes = Layers.visible(canvas.pages.getOrElse(page) { canvas.strokes }, canvas.layers)
        val (w, h) = TimeLapse.size(canvas.width, canvas.height, options)
        val frames = TimeLapse.frameCount(options)
        val dir = File(context.cacheDir, "timelapse").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, ImageExporter.safeName(fileName.ifBlank { ImageExporter.defaultFileName(canvas.name) }) + "." + options.format.extension)
        var stopped = false
        var last: IntArray? = null
        var lastCount = -1
        var lastPoints = -1
        val pixels: (Int) -> IntArray = { i ->
            progress(i.toFloat() / frames)
            if (cancelled()) stopped = true
            val shown = TimeLapse.frame(strokes, i, options)
            // Bekleme karelerinde ve değişmeyen karelerde (nesne beklerken) aynı resim yeniden çizilmez
            val points = shown.lastOrNull()?.points?.size ?: 0
            val prev = last
            if (prev != null && (stopped || (shown.size == lastCount && points == lastPoints))) prev
            else frame(exporter, canvas, page, shown, w, h).also { last = it; lastCount = shown.size; lastPoints = points }
        }
        when (options.format) {
            TimeLapse.Format.MP4 -> OrbitMp4.encode(out, w, h, options.fps, frames) { pixels(it) }
            TimeLapse.Format.GIF -> {
                val g = com.karapp.drawguidance.content.model3d.GifWriter(w, h, delayCs = 100 / options.fps)
                for (i in 0 until frames) { g.addFrame(pixels(i)); if (stopped) break }
                if (!stopped) out.writeBytes(g.finish())
            }
        }
        progress(1f)
        if (stopped) { out.delete(); return null }
        return out
    }

    /** Bir karenin ARGB pikselleri (w·h). */
    fun frame(exporter: ImageExporter, canvas: CanvasUi, page: Int, shown: List<com.karapp.drawguidance.data.model.Stroke>, w: Int, h: Int): IntArray {
        val pages = canvas.pages.toMutableList()
        if (page in pages.indices) pages[page] = shown else pages.add(shown)
        val doc = canvas.copy(pages = pages, currentPage = page)
        val bmp = exporter.render(doc, w.toFloat() / canvas.width.coerceAtLeast(1), includeGuides = false, page = page)
        val sized = if (bmp.width == w && bmp.height == h) bmp else Bitmap.createScaledBitmap(bmp, w, h, true).also { if (it !== bmp) bmp.recycle() }
        return try {
            IntArray(w * h).also { sized.getPixels(it, 0, w, 0, 0, w, h) }
        } finally { sized.recycle() }
    }
}
