package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.ui.drawing.LayerCompositor
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K14b 2B katman maskesi: siyah gizler, gri yarı saydam, beyaz/silgi geri açar; kapalı maske etkisiz. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14bLayerMaskTest {
    @After fun tearDown() = stopKoin()

    private val base = Layer.Default
    private val top = Layer("t", "Üst")

    /** Yatay çizgi (y=50), [x0]..[x1]. */
    private fun hline(id: String, x0: Float, x1: Float, color: String = "#FF0000", layer: String? = "t", mask: Boolean = false, width: Float = 20f, type: BrushType = BrushType.INK_PEN) = Stroke(
        id, listOf(StrokePoint(x0, 50f), StrokePoint((x0 + x1) / 2, 50f), StrokePoint(x1, 50f)), color, type, width, 1f, 0,
        layerId = layer, params = if (mask) BrushParams(layerMask = true) else null,
    )

    private fun alphaAt(strokes: List<Stroke>, layers: List<Layer>, x: Int, y: Int = 50): Int {
        val bmp = StrokeRenderer.renderViewportCache(strokes, 200, 100, 1f, Offset.Zero, Rect(0f, 0f, 200f, 100f), layers = layers)
        return android.graphics.Color.alpha(bmp.asAndroidBitmap().getPixel(x, y))
    }

    @Test
    fun blackMaskHidesOnlyWhereMaskIsPainted() {
        val strokes = listOf(hline("a", 10f, 190f), hline("m", 120f, 190f, "#000000", mask = true, width = 40f))
        val layers = listOf(base, top)
        assertTrue("maskesiz yer görünür", alphaAt(strokes, layers, 50) > 200)
        assertEquals("siyah maske gizler", 0, alphaAt(strokes, layers, 160))
        assertTrue("kapalı maske etkisiz", alphaAt(strokes, listOf(base, top.copy(maskOff = true)), 160) > 200)
    }

    @Test
    fun greyMaskMakesHalfTransparentAndWhiteOrEraserReveals() {
        val ink = hline("a", 10f, 190f)
        val grey = listOf(ink, hline("m", 10f, 190f, "#808080", mask = true, width = 40f))
        val g = alphaAt(grey, listOf(base, top), 100)
        assertTrue("gri yarı saydam: $g", g in 90..170)
        // Siyahla gizleyip sonra beyazla ve silgiyle geri açma: sonraki maske çizgisi öncekinin üstüne yazar
        val restored = listOf(
            ink, hline("k", 10f, 190f, "#000000", mask = true, width = 40f),
            hline("w", 10f, 60f, "#FFFFFF", mask = true, width = 40f),
            hline("e", 140f, 190f, "#000000", mask = true, width = 40f, type = BrushType.ERASER),
        )
        assertTrue("beyaz geri açar", alphaAt(restored, listOf(base, top), 35) > 200)
        assertTrue("silgi geri açar", alphaAt(restored, listOf(base, top), 165) > 200)
        assertEquals("arada gizli kalır", 0, alphaAt(restored, listOf(base, top), 100))
    }

    @Test
    fun maskAppliesOnlyToItsLayerAndMaskStrokesAreNeverInk() {
        // Alttaki katmanın çizgisi üstteki katmanın maskesinden etkilenmez
        val strokes = listOf(hline("b", 10f, 190f, layer = null), hline("m", 10f, 190f, "#000000", mask = true, width = 40f))
        assertTrue(alphaAt(strokes, listOf(base, top), 100) > 200)
        // Maske çizgisi tek başına hiçbir şey çizmez (katman listesi olmadan da)
        val onlyMask = listOf(hline("m", 10f, 190f, "#000000", mask = true, layer = null))
        assertEquals(0, alphaAt(onlyMask, emptyList(), 100))
        assertEquals(0, alphaAt(onlyMask, listOf(base), 100))
    }

    @Test
    fun clippedLayerFollowsMaskedBase() {
        val clip = Layer("c", "Gölge", clipToBelow = true)
        val strokes = listOf(
            hline("a", 10f, 190f), hline("m", 120f, 190f, "#000000", mask = true, width = 40f),
            hline("c1", 10f, 190f, "#0000FF", layer = "c"),
        )
        val layers = listOf(base, top, clip)
        assertTrue(alphaAt(strokes, layers, 50) > 200)
        assertEquals("taban maskelenen yerde kırpılan katman da görünmez", 0, alphaAt(strokes, layers, 160))
    }

    @Test
    fun appendIsUnsafeForMaskOrMaskedLayer() {
        val layers = listOf(base, top)
        val all = listOf(hline("a", 0f, 10f), hline("m", 0f, 10f, mask = true))
        assertFalse(LayerCompositor.appendSafe(listOf(hline("m2", 0f, 10f, mask = true)), layers, all))
        assertFalse("maskeli katmana ekleme", LayerCompositor.appendSafe(listOf(hline("n", 0f, 10f)), layers, all))
        assertTrue("maskesiz katmana ekleme", LayerCompositor.appendSafe(listOf(hline("n", 0f, 10f, layer = null)), layers, all))
        assertTrue(LayerCompositor.needed(layers, all))
        assertFalse(LayerCompositor.needed(layers, all.take(1)))
    }
}
