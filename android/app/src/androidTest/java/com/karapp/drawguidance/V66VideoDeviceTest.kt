package com.karapp.drawguidance

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.PageAnimExport
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** v66 not sayfasının canlandırması cihazın gerçek video kodlayıcısıyla: dosya açılır, süresi ve kare sayısı doğru, kareler değişir. */
@RunWith(AndroidJUnit4::class)
class V66VideoDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val exporter = ImageExporter(context)
    private fun shape(id: String, kind: String, x: Float, y: Float, w: Float, h: Float): Stroke = ShapeFactory.build(
        ShapeLibrary.PREFIX + kind, Offset(x, y), Offset(x + w, y + h), ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = id, order = 0,
    )!!
    private fun item(s: Stroke) = PageAnim.item(s.id, ShapeRegistry.paramModel(s.shape!!.kind)!!, s.shape!!.params.orEmpty())!!

    private fun check(name: String, cw: Int, ch: Int, side: Int, fps: Int, crop: List<Float>? = null, seconds: Int = 2) {
        val a = shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f)
        val canvas = CanvasUi("c", "Not", cw, ch, "#FFFFFF", false, listOf(listOf(a)), 0, 0)
        val o = PageAnimExport.Options(TimeLapse.Format.MP4, side, fps, seconds, crop = crop, items = mapOf(0 to listOf(item(a))), fileName = name)
        val start = System.nanoTime()
        val r = PageAnimExport.encode(context, exporter, canvas, o)!!
        val f = r.files.single()
        val x = MediaExtractor().apply { setDataSource(f.path) }
        assertEquals("$name iz", 1, x.trackCount)
        val format = x.getTrackFormat(0); x.selectTrack(0)
        var n = 0; var last = -1L; while (x.sampleTime >= 0) { last = maxOf(last, x.sampleTime); n++; if (!x.advance()) break }
        x.release()
        val m = MediaMetadataRetriever().apply { setDataSource(f.path) }
        val ms = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        val p = m.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST)!!; val q = m.getFrameAtTime(700_000, MediaMetadataRetriever.OPTION_CLOSEST)!!
        var diff = 0; for (i in 0 until p.width step 2) for (j in 0 until p.height step 2) if (abs((p.getPixel(i, j) and 255) - (q.getPixel(i, j) and 255)) > 40) diff++
        m.release()
        println("DGVIDEO $name ${format.getInteger(MediaFormat.KEY_WIDTH)}x${format.getInteger(MediaFormat.KEY_HEIGHT)} kare=$n sure=$ms son=$last bayt=${f.length()} fark=$diff yazma=${(System.nanoTime() - start) / 1_000_000} ms")
        android.util.Log.i("DGVIDEO", "$name kare=$n sure=$ms bayt=${f.length()} fark=$diff yazma=${(System.nanoTime() - start) / 1_000_000}")
        assertEquals("$name kare", seconds * fps, n)
        assertTrue("$name süre $ms", ms in seconds * 1000L - 120..seconds * 1000L + 120)
        assertTrue("$name hareket $diff", diff > 20)
        assertTrue("$name dosya", File(f.path).length() > 1000)
    }

    @Test fun a4Portrait() = check("a4", 1240, 1754, 720, 24)
    @Test fun a4Large() = check("a4buyuk", 1240, 1754, 1080, 15)
    @Test fun wide() = check("yatay", 800, 400, 720, 10)
    @Test fun selection() = check("secim", 1240, 1754, 720, 24, crop = listOf(150f, 60f, 230f, 340f))
    @Test fun oddSize() = check("tek", 1011, 1333, 720, 24)
}
