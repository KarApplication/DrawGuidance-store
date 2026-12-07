package com.karapp.drawguidance

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.ClipMask
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.ui.drawing.LivePreviewMask
import com.karapp.drawguidance.ui.screens.canvaslist.components.ThumbnailCache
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

/** v58 K2: A1.2 canlı çizgi önizlemesinin seçim alanıyla kırpılması, A1.3 küçük resimlerde katman karışım modu. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58K2Test {
    @After fun tearDown() = stopKoin()

    private val leftHalf = listOf(StrokePoint(0f, 0f), StrokePoint(50f, 0f), StrokePoint(50f, 100f), StrokePoint(0f, 100f))

    @Test
    fun screenPathFollowsViewportAndIgnoresClipMasks() {
        assertNull(LivePreviewMask.screenPath(null, 1f, 0f, 0f))
        assertNull("kırpma maskesi seçim alanı değil", LivePreviewMask.screenPath(ClipMask(leftHalf, source = "x"), 1f, 0f, 0f))
        assertNull("3 noktadan az", LivePreviewMask.screenPath(ClipMask(leftHalf.take(2)), 1f, 0f, 0f))
        val p = LivePreviewMask.screenPath(ClipMask(leftHalf), 2f, 10f, 20f)!!
        val b = RectF().also { p.computeBounds(it, true) }
        assertEquals(RectF(10f, 20f, 110f, 220f), b)
        assertEquals(Path.FillType.WINDING, p.fillType)
        assertEquals(Path.FillType.INVERSE_WINDING, LivePreviewMask.screenPath(ClipMask(leftHalf, inverted = true), 1f, 0f, 0f)!!.fillType)
    }

    private fun paintThrough(mask: Path?): Bitmap {
        val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        LivePreviewMask.draw(Canvas(bmp), mask) { c -> c.drawColor(Color.RED) }
        return bmp
    }

    @Test
    fun livePreviewIsPaintedOnlyInsideArea() {
        val inside = paintThrough(LivePreviewMask.screenPath(ClipMask(leftHalf), 1f, 0f, 0f))
        assertEquals(255, Color.alpha(inside.getPixel(25, 50)))
        assertEquals("alanın dışı boyanmaz", 0, Color.alpha(inside.getPixel(75, 50)))
        val inverted = paintThrough(LivePreviewMask.screenPath(ClipMask(leftHalf, inverted = true), 1f, 0f, 0f))
        assertEquals("ters seçimde içi boyanmaz", 0, Color.alpha(inverted.getPixel(25, 50)))
        assertEquals(255, Color.alpha(inverted.getPixel(75, 50)))
        val none = paintThrough(null)
        assertEquals(255, Color.alpha(none.getPixel(75, 50)))
    }

    private fun line(id: String, color: String, layer: String?) = Stroke(
        id, listOf(StrokePoint(20f, 50f), StrokePoint(100f, 50f), StrokePoint(180f, 50f)), color, BrushType.INK_PEN, 30f, 1f, 0, layerId = layer,
    )

    @Test
    fun thumbnailUsesLayerBlendMode() {
        val strokes = listOf(line("r", "#FF0000", null), line("b", "#0000FF", "t"))
        fun pixel(blend: LayerBlend): Int {
            val layers = listOf(Layer.Default, Layer("t", "Üst", blend = blend))
            val img = ThumbnailCache.render("t-${blend.name}-${System.nanoTime()}", 200, 100, "#FFFFFF", strokes, null, IntSize(200, 100), layers)
            return img.asAndroidBitmap().getPixel(100, 50)
        }
        val normal = pixel(LayerBlend.NORMAL)
        assertTrue("normalde mavi görünür: ${Integer.toHexString(normal)}", Color.blue(normal) > 200 && Color.red(normal) < 60)
        val multiply = pixel(LayerBlend.MULTIPLY)
        assertTrue("çarpmada kırmızı × mavi koyu görünür: ${Integer.toHexString(multiply)}", Color.red(multiply) < 60 && Color.blue(multiply) < 60)
        assertNotNull(multiply)
    }

    @Test
    fun thumbnailCacheKeyChangesWithLayers() {
        val strokes = listOf(line("r", "#FF0000", null))
        val a = ThumbnailCache.key(200, 100, "#FFFFFF", strokes, null, IntSize(10, 10), 0, listOf(Layer.Default))
        val b = ThumbnailCache.key(200, 100, "#FFFFFF", strokes, null, IntSize(10, 10), 0, listOf(Layer.Default.copy(blend = LayerBlend.SCREEN)))
        assertTrue(a != b)
    }
}
