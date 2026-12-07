package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TipParams
import com.karapp.drawguidance.data.model.TubeParams
import com.karapp.drawguidance.ui.drawing.ErasedStrokePruner
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v59 K24 silgi hatası: silinen yerler geri geliyordu. Temizlik, kurşun kalem gibi dokulu/eğimle genişleyen izlerde
 * silginin eriştiği mürekkebi geometrik tahminle eksik sayıp gerekli silgiyi veriden atıyordu. Artık silginin gerekliliği
 * gerçek piksellerle denetleniyor: temizlikten önceki ve sonraki görüntü aynı olmalı.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K24EraserTest {
    @After fun tearDown() = stopKoin()

    private fun px(strokes: List<Stroke>): IntArray {
        val bmp = StrokeRenderer.renderViewportCache(strokes, 400, 300, 1f, Offset.Zero, Rect(0f, 0f, 400f, 300f)).asAndroidBitmap()
        return IntArray(400 * 300).also { bmp.getPixels(it, 0, 400, 0, 0, 400, 300) }
    }

    private fun diff(a: IntArray, b: IntArray) = a.indices.count { kotlin.math.abs((a[it] ushr 24) - (b[it] ushr 24)) > 40 }

    @Test
    fun pruningNeverBringsErasedInkBack() {
        val variants = listOf(
            "plain" to null,
            "tipMax2" to BrushParams(tip = TipParams(maxSize = 2f, minSize = 2f)),
            "tilt2" to BrushParams(tiltWidth = 2f),
            "tube" to BrushParams(tube = TubeParams(shadow = 1f)),
        )
        val problems = ArrayList<String>()
        for ((name, params) in variants) for (t in listOf(BrushType.PENCIL, BrushType.INK_PEN, BrushType.MARKER, BrushType.CHARCOAL, BrushType.BRUSH_3D, BrushType.OIL_PAINT)) {
            val line = Stroke("l", List(20) { k -> StrokePoint(40f + k * 15f, 150f, 1f, 1f) }, "#203040", t, 30f, 1f, 0, params = params)
            // Silgi yalnız çizginin üst kenarına değer (merkezden ~22 birim yukarıda)
            val edge = Stroke("e", List(20) { k -> StrokePoint(30f + k * 17f, 128f) }, "#000000", BrushType.ERASER, 8f, 1f, 1)
            val set = listOf(line, edge)
            val pruned = ErasedStrokePruner.prune(set, null)
            val d = diff(px(set), px(pruned))
            if (d > 10) problems += "$name $t: ${pruned.map { it.id }} fark=$d"
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun uselessEraserAndFullyErasedStrokesAreStillRemoved() {
        val line = Stroke("l", List(20) { k -> StrokePoint(40f + k * 15f, 150f) }, "#203040", BrushType.INK_PEN, 10f, 1f, 0)
        val far = Stroke("far", listOf(StrokePoint(30f, 20f), StrokePoint(370f, 20f)), "#000000", BrushType.ERASER, 10f, 1f, 1)
        assertEquals("hiçbir şeye değmeyen silgi atılır", listOf("l"), ErasedStrokePruner.prune(listOf(line, far), null).map { it.id })
        val cover = Stroke("c", List(20) { k -> StrokePoint(30f + k * 18f, 150f) }, "#000000", BrushType.ERASER, 60f, 1f, 1)
        assertTrue("tamamen silinen çizgi ve silgisi atılır", ErasedStrokePruner.prune(listOf(line, cover), null).isEmpty())
    }
}
