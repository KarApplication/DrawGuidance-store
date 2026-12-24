package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.Preview
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.model3d.GifWriter
import com.karapp.drawguidance.content.model3d.SmartGif
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.abs

/** v64 K13 (F7) sayfa canlandırması ve küçük dosyalı GIF. iOS eşi `V64K13PageAnimTests`. */
class V64K13PageAnimTest {
    private fun model(id: String) = ShapeLibrary.categories.flatMap { it.shapes }.mapNotNull { it.param }.first { it.id == id }
    private fun item(id: String, raw: Map<String, String> = emptyMap()) = PageAnim.item(id, model(id), raw)!!

    /** Dosyayı çözer: birleştirilmiş kareler (ARGB) ve gecikmeler (1/100 s). */
    private fun decode(b: ByteArray): Pair<List<IntArray>, List<Int>> {
        val r = ImageIO.getImageReadersByFormatName("gif").next(); r.input = ImageIO.createImageInputStream(b.inputStream())
        val n = r.getNumImages(true); val w = ((b[6].toInt() and 255) or ((b[7].toInt() and 255) shl 8)); val h = ((b[8].toInt() and 255) or ((b[9].toInt() and 255) shl 8))
        val cv = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); val out = ArrayList<IntArray>(); val delays = ArrayList<Int>()
        for (i in 0 until n) {
            val root = r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0")
            fun node(name: String) = (0 until root.childNodes.length).map { root.childNodes.item(it) }.first { it.nodeName == name }.attributes
            val d = node("ImageDescriptor"); val x = d.getNamedItem("imageLeftPosition").nodeValue.toInt(); val y = d.getNamedItem("imageTopPosition").nodeValue.toInt()
            val c = node("GraphicControlExtension"); delays += c.getNamedItem("delayTime").nodeValue.toInt()
            val img = r.read(i); val g = cv.createGraphics(); g.drawImage(img, x, y, null)
            out += cv.getRGB(0, 0, w, h, null, 0, w)
            if (c.getNamedItem("disposalMethod").nodeValue == "restoreToBackgroundColor") { g.composite = java.awt.AlphaComposite.Clear; g.fillRect(x, y, img.width, img.height) }
            g.dispose()
        }
        return out to delays
    }

    private fun frame(i: PageAnim.Item, t: Double, w: Int, h: Int): IntArray {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, w, h)
        Preview.draw(g, i.model.paths(PageAnim.raw(i, t)), 10f, 10f, w - 20f, h - 20f, 1.4f); g.dispose()
        return img.getRGB(0, 0, w, h, null, 0, w)
    }

    @Test
    fun durationsAndSettings() {
        val pend = item("sci.phys.pendulum"); assertNull(pend.sweep); val ph = item("sci.chem.ph_scale"); assertEquals("ph", ph.sweep); assertEquals(PageAnim.SWEEP, PageAnim.period(ph), 0.0)
        val cube = item("sci.geo.cube_net"); assertEquals(8.0, PageAnim.period(cube), 0.0)
        assertEquals("otomatik: en uzun tur ve gecikmesi", 10.0, PageAnim.seconds(listOf(pend, cube.copy(delay = 2.0)), 0), 1e-9); assertEquals("hız", 4.0, PageAnim.seconds(listOf(cube.copy(speed = 2.0)), 0), 1e-9)
        assertEquals("dahil edilmeyen sayılmaz", PageAnim.period(pend).coerceAtLeast(1.0), PageAnim.seconds(listOf(pend, cube.copy(include = false)), 0), 1e-9); assertEquals(5.0, PageAnim.seconds(listOf(cube), 5), 0.0)
        // gecikme bitene kadar ilk kare; döngüsüzde sonda durur
        val d = cube.copy(delay = 3.0, loop = false); assertEquals("0", PageAnim.raw(d, 2.0)[ParamValues.TIME]); assertEquals("8", PageAnim.raw(d, 30.0)[ParamValues.TIME]); assertEquals("1", PageAnim.raw(cube.copy(trace = true), 1.0)[ParamValues.TRACE])
        // tarama: en küçük → en büyük → en küçük
        assertEquals(listOf("0", "7", "14", "7"), listOf(0.0, 1.0, 2.0, 3.0).map { PageAnim.raw(ph, it)["ph"] })
        assertEquals(720 to 540, PageAnim.size(1200.0, 900.0, 720)); assertEquals("küçük seçim en çok 2 kat", 200 to 100, PageAnim.size(100.0, 50.0, 720)); assertEquals(120, PageAnim.frames(8.0, 15))
    }

    @Test
    fun targetSize() {
        assertEquals(720 to 24, PageAnim.fit(500_000, 1, 720, 24, PageAnim.GIF_SIDES)); assertEquals(720 to 24, PageAnim.fit(50_000_000, 0, 720, 24, PageAnim.GIF_SIDES))
        val (s, f) = PageAnim.fit(3_000_000, 1, 720, 24, PageAnim.GIF_SIDES); assertTrue("$s $f", s < 720 && f <= 15); assertEquals(240 to 10, PageAnim.fit(900_000_000, 1, 720, 24, PageAnim.GIF_SIDES))
        val a = PageAnim.bitrate(1280, 720, 24, PageAnim.Quality.BALANCED, 0.02, 10.0, 0); val b = PageAnim.bitrate(1280, 720, 24, PageAnim.Quality.BALANCED, 0.2, 10.0, 0); assertTrue("$a $b", a < b)
        assertTrue(PageAnim.bitrate(1920, 1080, 24, PageAnim.Quality.HIGH, 1.0, 10.0, 1) <= 720_000)
    }

    /** Her kare çözülünce özgün kareye çok yakın; dosya eski yazıcının yarısından küçük. */
    @Test
    fun gifIsFaithfulAndSmall() {
        val i = item("sci.phys.pendulum"); val w = 480; val h = 360; val sec = PageAnim.seconds(listOf(i), 0); val n = PageAnim.frames(sec, 15)
        val frames = List(n) { frame(i, it / 15.0, w, h) }; val g = SmartGif(w, h, 15, 127); frames.filterIndexed { k, _ -> k % 6 == 0 }.forEach { g.sample(it) }; val old = GifWriter(w, h, 7)
        frames.forEach { g.add(it); old.addFrame(it) }; val out = g.finish(); val (dec, delays) = decode(out)
        Preview.dir?.let { java.io.File(it, "pendulum.gif").writeBytes(out) }
        assertEquals(n, g.added); assertEquals(g.written, dec.size); assertEquals("toplam süre", Math.round(n * 100f / 15), delays.sum())
        var at = 0; var worst = 0.0
        for ((k, d) in dec.withIndex()) { val src = frames[Math.round(at * 15 / 100.0).toInt().coerceAtMost(n - 1)]; at += delays[k]; var e = 0L; for (q in src.indices) { val a = src[q]; val b = d[q]; e += abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255)) }; worst = maxOf(worst, e / 3.0 / src.size) }
        assertTrue("ortalama sapma $worst", worst < 1.0)
        val before = old.finish().size; println("GIF ${out.size} eski $before"); assertTrue("${out.size} / $before", out.size * 2 < before)
    }

    @Test
    fun sameFramesMergeAndTransparency() {
        val a = IntArray(100) { 0xFFFFFFFF.toInt() }; val b = a.copyOf().also { it[55] = 0xFFFF0000.toInt() }
        val g = SmartGif(10, 10, 10); g.sample(a); g.sample(b); for (f in listOf(a, a, a, b, b, a)) g.add(f); val (d, t) = decode(g.finish())
        assertEquals(3, d.size); assertEquals(listOf(30, 20, 10), t); assertEquals(0xFFFF0000.toInt(), d[1][55]); assertTrue(d[2].contentEquals(a))
        // saydam zemin: her kare öncekini siler
        val x = IntArray(100).also { it[11] = 0xFF00FF00.toInt() }; val y = IntArray(100).also { it[88] = 0xFF0000FF.toInt() }
        val s = SmartGif(10, 10, 10, transparent = true); s.sample(x); s.sample(y); s.add(x); s.add(y); val r = decode(s.finish()).first
        assertEquals(0xFF00FF00.toInt(), r[0][11]); assertEquals(0, r[1][11] ushr 24); assertEquals(0xFF0000FF.toInt(), r[1][88]); assertEquals(0, r[1][0] ushr 24)
    }

    /** iOS ile aynı baytlar (karşılaştırma dosyası). */
    @Test
    fun dumpForParity() {
        val dir = Preview.dir ?: return; val n = 6; val w = 64; val h = 48
        val g = SmartGif(w, h, 15, 63); val fs = List(n) { k -> IntArray(w * h) { i -> val x = i % w; val y = i / w; val on = (x - 10 - 6 * k) * (x - 10 - 6 * k) + (y - 24) * (y - 24) < 80; val c = if (on) ((x * 4) shl 16) or ((y * 5) shl 8) or (k * 30) else 0xFFFFFF - ((x / 8) shl 3); 0xFF000000.toInt() or c } }
        fs.forEach { g.sample(it) }; fs.forEach { g.add(it) }; java.io.File(dir, "parity.gif").writeBytes(g.finish())
    }
}
