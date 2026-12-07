package com.karapp.drawguidance.ui.drawing

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.karapp.drawguidance.data.model.DualBrush
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TipShape
import com.karapp.drawguidance.data.model.isObject

/**
 * v59 K14e 2B çift fırça çizimi: iz ara katmanda çizilir, ikinci ucun damgaları ayrı bir `DstIn` katmanında birleşip
 * izi çarpar (iz yalnız damgaların değdiği yerde kalır). Damgalar [DualBrush.stamps] ile (iki platformda aynı) bulunur.
 */
object DualRenderer {
    fun dualOf(stroke: Stroke): DualBrush? = stroke.params?.dual?.takeIf { stroke.points.isNotEmpty() && !stroke.brushType.isObject }

    /** [block] ile çizilen izi çift fırça damgalarıyla çarpar. */
    inline fun withDual(canvas: Canvas, stroke: Stroke, dual: DualBrush, offsetX: Float, offsetY: Float, block: () -> Unit) {
        val bounds = RectF(-1e6f, -1e6f, 1e6f, 1e6f)
        val save = canvas.saveLayer(bounds, null)
        block()
        applyMask(canvas, stroke.points, stroke.sizePx, dual, DualBrush.seedOf(stroke.id), offsetX, offsetY)
        canvas.restoreToCount(save)
    }

    /** Açık katmanın içeriğini damgalarla çarpar (canlı izde de kullanılır). */
    fun applyMask(canvas: Canvas, points: List<StrokePoint>, sizePx: Float, dual: DualBrush, seed: Int, offsetX: Float, offsetY: Float) {
        val mask = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        val save = canvas.saveLayer(RectF(-1e6f, -1e6f, 1e6f, 1e6f), mask)
        drawStamps(canvas, points, sizePx, dual, seed, offsetX, offsetY)
        canvas.restoreToCount(save)
    }

    fun drawStamps(canvas: Canvas, points: List<StrokePoint>, sizePx: Float, dual: DualBrush, seed: Int, offsetX: Float, offsetY: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        val shape = dual.shape
        for (st in DualBrush.stamps(points, sizePx, dual, seed)) {
            if (shape == TipShape.SQUARE) {
                canvas.save()
                canvas.rotate(st.angle, st.x + offsetX, st.y + offsetY)
                canvas.drawRect(st.x + offsetX - st.r, st.y + offsetY - st.r, st.x + offsetX + st.r, st.y + offsetY + st.r, paint)
                canvas.restore()
            } else {
                for (c in DualBrush.circles(st, shape)) canvas.drawCircle(c[0] + offsetX, c[1] + offsetY, c[2], paint)
            }
        }
    }
}
