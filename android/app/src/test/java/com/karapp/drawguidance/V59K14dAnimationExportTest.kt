package com.karapp.drawguidance

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.images.AnimationExport
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.TimeLapseExport
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Layer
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

/** v59 K14d animasyon dışa aktarma: her kare yalnız kendi katmanını gösterir; GIF yazılır; vazgeçme. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14dAnimationExportTest {
    @After fun tearDown() = stopKoin()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val exporter = ImageExporter(context, useGallery = false)

    /** Üç kare: kırmızı nokta solda, ortada, sağda (katman başına bir çizgi). */
    private fun dot(id: String, x: Float, layer: String?) =
        Stroke(id, List(6) { StrokePoint(x + it, 50f) }, "#FF0000", BrushType.INK_PEN, 24f, 1f, 0, layerId = layer)

    private val layers = listOf(Layer("A", "Kare 1"), Layer("B", "Kare 2"), Layer("C", "Kare 3"))
    private val canvas = CanvasUi(
        "c", "Animasyon", 300, 100, "#FFFFFF", false,
        listOf(listOf(dot("a", 30f, null), dot("b", 150f, "B"), dot("c", 270f, "C"))), 0, 0,
    ).copy(layers = layers)

    /** GIF'teki resim sayısı (blokları atlayarak). */
    private fun gifFrames(b: ByteArray): Int {
        fun u(i: Int) = b[i].toInt() and 0xFF
        var i = 13
        if (u(10) and 0x80 != 0) i += 3 * (1 shl ((u(10) and 7) + 1))
        fun skipSub(start: Int): Int { var j = start; while (u(j) != 0) j += u(j) + 1; return j + 1 }
        var n = 0
        while (i < b.size) {
            when (u(i)) {
                0x21 -> i = skipSub(i + 2)
                0x2C -> {
                    n++
                    val flags = u(i + 9)
                    i += 10
                    if (flags and 0x80 != 0) i += 3 * (1 shl ((flags and 7) + 1))
                    i = skipSub(i + 1)
                }
                else -> return n
            }
        }
        return n
    }

    private fun red(px: Int) = (px shr 16 and 0xFF) > 200 && (px shr 8 and 0xFF) < 80

    @Test
    fun eachFrameShowsOnlyItsLayer() {
        val s = AnimationAssist.Settings()
        val strokes = canvas.pages[0]
        fun frame(i: Int): IntArray {
            val doc = canvas.copy(layers = AnimationAssist.displayLayers(canvas.layers, i, s, onion = false))
            return TimeLapseExport.frame(exporter, doc, 0, strokes, 300, 100)
        }
        fun at(px: IntArray, x: Int) = px[50 * 300 + x]
        val f0 = frame(0); val f1 = frame(1); val f2 = frame(2)
        assertTrue(red(at(f0, 32)) && !red(at(f0, 152)) && !red(at(f0, 272)))
        assertTrue(!red(at(f1, 32)) && red(at(f1, 152)) && !red(at(f1, 272)))
        assertTrue(!red(at(f2, 32)) && !red(at(f2, 152)) && red(at(f2, 272)))
    }

    @Test
    fun gifIsWrittenAndCancelStops() {
        var progress = 0f
        val file = AnimationExport.encode(
            context, exporter, canvas, AnimationAssist.Settings(fps = 6, loop = AnimationAssist.Loop.PING_PONG),
            TimeLapse.Format.GIF, 480, "anim", progress = { progress = it },
        )
        assertNotNull(file)
        val bytes = file!!.readBytes()
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertTrue(file.name.endsWith(".gif"))
        assertEquals(1f, progress)
        // İleri-geri: 0,1,2,1 = 4 kare (GIF'te kare başına bir Graphic Control Extension 0x21 0xF9)
        assertEquals(4, gifFrames(bytes))
        assertNull(AnimationExport.encode(context, exporter, canvas, AnimationAssist.Settings(), TimeLapse.Format.GIF, 480, "iptal", cancelled = { true }))
    }
}
