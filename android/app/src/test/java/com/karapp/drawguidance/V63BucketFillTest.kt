package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.ui.screens.canvasedit.editor.InkRegionFill
import com.karapp.drawguidance.ui.screens.canvasedit.editor.ViewportState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v63 boya kovası: birden çok çizginin çevirdiği kapalı alan; zum sınırı %2500. */
class V63BucketFillTest {
    private fun line(id: String, x0: Float, y0: Float, x1: Float, y1: Float, order: Int): Stroke {
        val pts = (0..20).map { i -> val t = i / 20f; StrokePoint(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t) }
        return Stroke(id = id, points = pts, colorHex = "#000000", brushType = BrushType.PENCIL, sizePx = 4f, opacity = 1f, order = order)
    }

    /** Dört ayrı çizgiden kare (hiçbiri tek başına kapalı değil). */
    private val square = listOf(
        line("a", 100f, 100f, 300f, 100f, 0),
        line("b", 300f, 100f, 300f, 300f, 1),
        line("c", 300f, 300f, 100f, 300f, 2),
        line("d", 100f, 300f, 100f, 100f, 3),
    )

    @Test
    fun fourStrokesMakeAClosedArea() {
        val out = InkRegionFill.apply(square, square, emptySet(), Offset(200f, 200f), "#FF0000")
        assertNotNull(out)
        out!!
        assertEquals(5, out.size)
        val fill = out.first()
        assertTrue(InkRegionFill.isFill(fill))
        assertEquals("#FF0000", fill.shape?.style?.fillColorHex)
    }

    @Test
    fun secondTapRecolorsSameFill() {
        val first = InkRegionFill.apply(square, square, emptySet(), Offset(200f, 200f), "#FF0000")!!
        val second = InkRegionFill.apply(first, first, emptySet(), Offset(180f, 220f), "#00FF00")!!
        assertEquals(5, second.size)
        assertEquals("#00FF00", second.first { InkRegionFill.isFill(it) }.shape?.style?.fillColorHex)
    }

    @Test
    fun openShapeOrOutsideIsNotFilled() {
        val open = square.dropLast(1)
        assertNull(InkRegionFill.apply(open, open, emptySet(), Offset(200f, 200f), "#FF0000"))
        assertNull(InkRegionFill.apply(square, square, emptySet(), Offset(500f, 500f), "#FF0000"))
    }

    @Test
    fun clearRemovesFill() {
        val filled = InkRegionFill.apply(square, square, emptySet(), Offset(200f, 200f), "#FF0000")!!
        val cleared = InkRegionFill.apply(filled, filled, emptySet(), Offset(200f, 200f), "")!!
        assertEquals(square, cleared)
    }

    @Test
    fun zoomGoesTo2500Percent() {
        assertEquals(25f, ViewportState.MAX_ZOOM)
    }
}
