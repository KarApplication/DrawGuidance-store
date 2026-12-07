package com.karapp.drawguidance

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.TimeLapseExport
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TimeLapse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K14c zaman atlamalı kayıt: kareler çizimin o anki hali, GIF yazımı, vazgeçme. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14cTimeLapseExportTest {
    @After fun tearDown() = stopKoin()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val exporter = ImageExporter(context, useGallery = false)

    /** Soldan sağa uzanan kalın kırmızı çizgi (y=50). */
    private val line = Stroke(
        "a", List(40) { StrokePoint(10f + it * 4.5f, 50f) }, "#FF0000", BrushType.INK_PEN, 20f, 1f, 0,
    )
    private val canvas = CanvasUi("c", "Zaman", 200, 100, "#FFFFFF", false, listOf(listOf(line)), 0, 0)

    private fun red(px: Int) = (px shr 16 and 0xFF) > 200 && (px shr 8 and 0xFF) < 80

    @Test
    fun framesShowTheDrawingGrowing() {
        val o = TimeLapse.Options(seconds = 1, format = TimeLapse.Format.GIF)
        val (w, h) = TimeLapse.size(canvas.width, canvas.height, o)
        assertEquals(200 to 100, w to h)
        val first = TimeLapseExport.frame(exporter, canvas, 0, TimeLapse.frame(listOf(line), 0, o), w, h)
        val mid = TimeLapseExport.frame(exporter, canvas, 0, TimeLapse.frame(listOf(line), TimeLapse.buildFrames(o) / 2, o), w, h)
        val last = TimeLapseExport.frame(exporter, canvas, 0, TimeLapse.frame(listOf(line), TimeLapse.frameCount(o) - 1, o), w, h)
        fun at(px: IntArray, x: Int) = px[50 * w + x]
        assertTrue("kağıt beyaz", (at(first, 150) and 0xFFFFFF) == 0xFFFFFF)
        assertTrue("ortada çizginin solu var", red(at(mid, 20)))
        assertTrue("ortada çizginin sağı yok", !red(at(mid, 180)))
        assertTrue("sonda çizgi tam", red(at(last, 20)) && red(at(last, 180)))
    }

    @Test
    fun gifIsWrittenAndCancelStops() {
        val o = TimeLapse.Options(seconds = 1, format = TimeLapse.Format.GIF, holdSeconds = 0.5f)
        var progress = 0f
        val file = TimeLapseExport.encode(context, exporter, canvas, o, "deneme", progress = { progress = it })
        assertNotNull(file)
        val bytes = file!!.readBytes()
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertTrue(file.name.endsWith(".gif"))
        assertEquals(1f, progress)
        assertNull("vazgeçilince dosya yok", TimeLapseExport.encode(context, exporter, canvas, o, "iptal", cancelled = { true }))
    }
}
