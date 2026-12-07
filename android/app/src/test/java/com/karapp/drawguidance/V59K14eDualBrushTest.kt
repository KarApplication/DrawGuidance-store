package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.DualBrush
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TipShape
import com.karapp.drawguidance.data.settings.BrushTuning
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K14e çift fırça çizimi: iz ikinci ucun damgalarıyla kesilir (vektör ve piksel fırçalarda); ayar çizgiye işlenir. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14eDualBrushTest {
    @After fun tearDown() = stopKoin()

    private fun painted(strokes: List<Stroke>): Int {
        val bmp = StrokeRenderer.renderViewportCache(strokes, 400, 200, 1f, Offset.Zero, Rect(0f, 0f, 400f, 200f)).asAndroidBitmap()
        val px = IntArray(400 * 200).also { bmp.getPixels(it, 0, 400, 0, 0, 400, 200) }
        return px.count { (it ushr 24) > 40 }
    }

    private fun line(type: BrushType, params: BrushParams?) =
        Stroke("dual-1", List(30) { StrokePoint(30f + it * 11f, 100f) }, "#203040", type, 40f, 1f, 0, params = params)

    @Test
    fun dualCutsTheStroke() {
        val spec = DualBrush(shape = TipShape.SPLATTER, size = 0.4f, spacing = 0.6f, scatter = 0.6f)
        for (t in listOf(BrushType.MARKER, BrushType.INK_PEN, BrushType.CHARCOAL)) {
            val plain = painted(listOf(line(t, null)))
            val cut = painted(listOf(line(t, BrushParams(dual = spec))))
            assertTrue("$t: düz=$plain çift=$cut", plain > 1000 && cut in 50 until (plain * 0.85f).toInt())
            // Aynı çizgi aynı sonucu verir (tohum çizgi kimliğinden)
            assertEquals(cut, painted(listOf(line(t, BrushParams(dual = spec)))))
        }
    }

    @Test
    fun tuningCarriesDualToStrokeParams() {
        val t = BrushTuning(dual = DualBrush(size = 9f))
        assertEquals(2f, t.params(BrushType.MARKER)?.dual?.size)
        assertNull("silgide çift fırça yok", t.params(BrushType.ERASER)?.dual)
        assertNull(BrushTuning().params(BrushType.MARKER))
    }
}
