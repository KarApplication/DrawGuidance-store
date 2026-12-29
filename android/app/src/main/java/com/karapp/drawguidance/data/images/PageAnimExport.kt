package com.karapp.drawguidance.data.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.content.model3d.SmartGif
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.screens.sketch3d.OrbitMp4
import java.io.File

/**
 * v64 K13 (fen planı F7) not sayfasının GIF/MP4 yazıcısı: canlandırılan bütün şekiller aynı anda, her biri kendi ayarıyla
 * oynar; yazı, çizim ve resimler sabittir. Kareler hedef boyutta doğrudan çizilir. Boyut küçültme: [SmartGif] (sayfaya özel
 * palet, kare farkı, aynı karelerin birleşmesi), MP4'te harekete göre bit hızı; hedef boyut verilirse kenar ve kare hızı iner.
 */
object PageAnimExport {
    data class Options(
        val format: TimeLapse.Format = TimeLapse.Format.GIF,
        val side: Int = 480,
        val fps: Int = 15,
        /** 0: otomatik (en uzun canlandırmanın bir turu). */
        val seconds: Int = 0,
        val loop: Boolean = true,
        /** Yalnız GIF. */
        val transparent: Boolean = false,
        val quality: PageAnim.Quality = PageAnim.Quality.BALANCED,
        val targetMb: Int = 0,
        /** Yalnız bu bölge (tuval biriminde: sol, üst, sağ, alt); null: bütün sayfa. */
        val crop: List<Float>? = null,
        val pages: List<Int> = listOf(0),
        /** Birden çok sayfa tek dosyada art arda; false: her sayfa ayrı dosya. */
        val joined: Boolean = true,
        /** Canlandırılan şekiller (sayfa sırası → ayarlar); dahil edilmeyenler durur. */
        val items: Map<Int, List<PageAnim.Item>> = emptyMap(),
        val fileName: String = "",
    )

    class Estimate(val bytes: Long, val width: Int, val height: Int, val seconds: Double, val side: Int, val fps: Int)

    /** [before]: aynı kareler küçültmesiz yazılsaydı yaklaşık boyut. [fits] false: en küçük ayar bile hedefe sığmadı. */
    class Result(val files: List<File>, val bytes: Long, val before: Long, val side: Int, val fps: Int, val fits: Boolean, val width: Int = 0, val height: Int = 0)

    /** Bir dosyaya girecek sayfaların karelerini çizer. */
    private class Source(val exporter: ImageExporter, val canvas: CanvasUi, val o: Options, val pages: List<Int>, side: Int, val fps: Int) {
        val box = o.crop ?: listOf(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat())
        val cw = (box[2] - box[0]).coerceAtLeast(1f); val ch = (box[3] - box[1]).coerceAtLeast(1f)
        val size = PageAnim.size(cw.toDouble(), ch.toDouble(), side)
        val w: Int = size.first
        val h: Int = size.second
        private val secs = pages.map { PageAnim.seconds(o.items[it].orEmpty(), o.seconds) }
        private val counts = secs.map { PageAnim.frames(it, fps) }
        val frames: Int = counts.sum()
        val seconds: Double = secs.sum()
        private var lastKey: Any? = null
        private var last: IntArray? = null

        fun pixels(index: Int): IntArray {
            var i = index; var p = 0
            while (p < counts.lastIndex && i >= counts[p]) { i -= counts[p]; p++ }
            val page = pages[p]; val t = i.toDouble() / fps
            val raws = o.items[page].orEmpty().filter { it.include }.associate { it.id to PageAnim.raw(it, t) }
            // değişmeyen kare yeniden çizilmez
            val key = page to raws; last?.let { if (key == lastKey) return it }
            val strokes = canvas.pages.getOrElse(page) { canvas.strokes }.map { s -> raws[s.id]?.let { rebuilt(s, it) } ?: s }
            return render(page, strokes).also { last = it; lastKey = key }
        }

        private fun rebuilt(s: Stroke, raw: Map<String, String>): Stroke? { val spec = s.shape ?: return null; return ShapeFactory.rebuild(s, spec.style, spec.graph, raw) }

        private fun render(page: Int, strokes: List<Stroke>): IntArray {
            val pages = canvas.pages.toMutableList(); if (page in pages.indices) pages[page] = strokes else pages.add(strokes)
            val clear = o.transparent && o.format == TimeLapse.Format.GIF
            val bmp = exporter.render(
                canvas.copy(pages = pages, currentPage = page), w / cw, includeGuides = false, page = page,
                background = if (clear) androidx.compose.ui.graphics.Color.Transparent else null, decor = !clear,
            )
            val k = bmp.width.toFloat() / canvas.width
            val x = (box[0] * k).toInt().coerceIn(0, bmp.width - 1); val y = (box[1] * k).toInt().coerceIn(0, bmp.height - 1)
            val part = if (o.crop == null) Rect(0, 0, bmp.width, bmp.height) else Rect(x, y, (x + (cw * k).toInt().coerceAtLeast(1)).coerceAtMost(bmp.width), (y + (ch * k).toInt().coerceAtLeast(1)).coerceAtMost(bmp.height))
            val sized = if (part.width() == w && part.height() == h && o.crop == null) bmp else Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                android.graphics.Canvas(it).drawBitmap(bmp, part, Rect(0, 0, w, h), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)); bmp.recycle()
            }
            return try { IntArray(w * h).also { sized.getPixels(it, 0, w, 0, 0, w, h) } } finally { sized.recycle() }
        }
    }

    private fun gif(s: Source) = SmartGif(s.w, s.h, s.fps, s.o.quality.colors, s.o.loop, s.o.transparent)
    private fun spots(n: Int, k: Int): List<Int> = List(k) { ((n - 1).toLong() * it / (k - 1).coerceAtLeast(1)).toInt() }.distinct()

    /** Birkaç kare çiftinden boyut (bayt) ve küçültmesiz boyut. */
    private fun measure(s: Source): Triple<Long, Long, Double> {
        val at = spots(s.frames, 4)
        val pairs = at.map { i -> s.pixels(i) to s.pixels((i + 1).coerceAtMost(s.frames - 1)) }
        val motion = pairs.map { (a, b) -> var n = 0; for (i in a.indices) if (a[i] != b[i]) n++; n.toDouble() / a.size }.average()
        if (s.o.format == TimeLapse.Format.MP4) {
            val rate = PageAnim.bitrate(s.w, s.h, s.fps, s.o.quality, motion, s.seconds, s.o.targetMb)
            return Triple((rate / 8.0 * s.seconds).toLong(), (s.w.toLong() * s.h * 4 / 8 * s.seconds).toLong(), motion)
        }
        val g = gif(s); pairs.forEach { g.sample(it.first); g.sample(it.second) }
        var first = 0; var moving = 0L
        pairs.forEachIndexed { i, (a, b) -> g.add(a); if (i == 0) first = g.lastBytes; g.add(b); moving += g.lastBytes }
        val old = com.karapp.drawguidance.content.model3d.GifWriter(s.w, s.h).also { it.addFrame(pairs[0].first) }.finish().size
        return Triple(first + 800L + moving / pairs.size * (s.frames - 1), old.toLong() * s.frames, motion)
    }

    private fun groups(o: Options): List<List<Int>> = if (o.joined || o.pages.size < 2) listOf(o.pages) else o.pages.map { listOf(it) }
    private fun sides(o: Options) = if (o.format == TimeLapse.Format.GIF) PageAnim.GIF_SIDES else PageAnim.MP4_SIDES + listOf(480)

    fun estimate(exporter: ImageExporter, canvas: CanvasUi, o: Options): Estimate {
        var side = o.side; var fps = o.fps; var total = 0L; var src: Source? = null; var secs = 0.0
        repeat(3) {
            total = 0; secs = 0.0
            for (g in groups(o)) { val s = Source(exporter, canvas, o, g, side, fps); total = maxOf(total, measure(s).first); secs += s.seconds; src = s }
            val (a, b) = PageAnim.fit(total, o.targetMb, side, fps, sides(o))
            if (a == side && b == fps) return@repeat
            side = a; fps = b
        }
        val s = src!!
        return Estimate(total, s.w, s.h, secs, side, fps)
    }

    /** Dosyalar önbellekte oluşur. [progress] 0..1; [cancelled] true dönerse null. Hedefe sığmazsa daha küçük ayarla (en çok 4 kez) yeniden yazılır. */
    fun encode(context: Context, exporter: ImageExporter, canvas: CanvasUi, o: Options, progress: (Float) -> Unit = {}, cancelled: () -> Boolean = { false }): Result? {
        val dir = File(context.cacheDir, "pageanim").apply { mkdirs() }; dir.listFiles()?.forEach { it.delete() }
        val base = ImageExporter.safeName(o.fileName.ifBlank { ImageExporter.defaultFileName(canvas.name) })
        val list = groups(o); val files = ArrayList<File>(); var bytes = 0L; var before = 0L; var side = o.side; var fps = o.fps; var fits = true
        for ((gi, g) in list.withIndex()) {
            val out = File(dir, base + (if (list.size > 1) "-${g[0] + 1}" else "") + "." + o.format.extension)
            var tries = 0
            while (true) {
                val s = Source(exporter, canvas, o, g, side, fps)
                val (guess, old, motion) = measure(s)
                if (cancelled()) return null
                // tahmin bile sığmıyorsa boşuna yazılmaz
                val pre = PageAnim.fit(guess, o.targetMb, side, fps, sides(o))
                if (tries < 3 && pre != side to fps) { side = pre.first; fps = pre.second; tries++; continue }
                if (!write(out, s, motion, { progress((gi + it) / list.size) }, cancelled)) { files.forEach { it.delete() }; out.delete(); return null }
                val next = PageAnim.fit(out.length(), o.targetMb, side, fps, sides(o))
                if (next == side to fps || ++tries > 4) { before += old; break }
                side = next.first; fps = next.second
            }
            if (o.targetMb > 0 && out.length() > o.targetMb * 1_000_000L) fits = false
            files += out; bytes += out.length()
        }
        progress(1f)
        val size = Source(exporter, canvas, o, list.last(), side, fps)
        return Result(files, bytes, before, side, fps, fits, size.w, size.h)
    }

    private fun write(out: File, s: Source, motion: Double, progress: (Float) -> Unit, cancelled: () -> Boolean): Boolean {
        var stopped = false
        if (s.o.format == TimeLapse.Format.GIF) {
            val g = gif(s); for (i in spots(s.frames, 9)) g.sample(s.pixels(i))
            for (i in 0 until s.frames) { if (cancelled()) return false; g.add(s.pixels(i)); progress((i + 1f) / s.frames) }
            out.writeBytes(g.finish())
        } else {
            val rate = PageAnim.bitrate(s.w, s.h, s.fps, s.o.quality, motion, s.seconds, s.o.targetMb)
            OrbitMp4.encode(out, s.w, s.h, s.fps, s.frames, cancelled = { cancelled().also { if (it) stopped = true } }, bitrate = rate) { i -> progress(i.toFloat() / s.frames); s.pixels(i) }
        }
        return !stopped
    }
}
