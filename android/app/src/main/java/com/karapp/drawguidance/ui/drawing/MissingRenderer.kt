package com.karapp.drawguidance.ui.drawing

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.LruCache
import com.karapp.drawguidance.data.model.Compat
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.diagnostics.AppErrors

/**
 * v64 yer tutucu: bu sürümde olmayan (ya da çizilirken hata veren) elemanın yerinde kesik çizgili kutu ve ortasında
 * soru işareti. Eleman seçilip taşınabilir, silinebilir; özgün bilgisi kayıtta kalır. iOS karşılığı
 * `MissingRenderer.swift`.
 */
object MissingRenderer {
    /** Çizilirken hata veren elemanlar: aynı hata her karede yinelenmez (eleman değişince yeniden denenir). */
    private val failed = LruCache<String, Stroke>(256)

    fun needed(s: Stroke): Boolean = Compat.isMissing(s) || failed.get(s.id) === s

    fun markFailed(s: Stroke, error: Throwable) {
        failed.put(s.id, s)
        AppErrors.report("draw-${s.brushType.name.lowercase()}", error)
    }

    fun draw(canvas: Canvas, s: Stroke, dx: Float = 0f, dy: Float = 0f) {
        val b = Compat.box(s) ?: return
        drawBox(canvas, floatArrayOf(b[0] + dx, b[1] + dy, b[2] + dx, b[1] + dy, b[2] + dx, b[3] + dy, b[0] + dx, b[3] + dy))
    }

    /** [q] dört köşe (sol üstten saat yönünde): döndürülmüş resmin yeri de kendi açısıyla gösterilir. */
    fun drawBox(canvas: Canvas, q: FloatArray) {
        val w = kotlin.math.hypot(q[2] - q[0], q[3] - q[1]); val h = kotlin.math.hypot(q[6] - q[0], q[7] - q[1])
        val side = minOf(w, h)
        if (!(side > 0f) || !side.isFinite()) return
        val line = (side * 0.02f).coerceIn(1f, 6f)
        val path = Path().apply { moveTo(q[0], q[1]); lineTo(q[2], q[3]); lineTo(q[4], q[5]); lineTo(q[6], q[7]); close() }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL; paint.color = FILL
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.STROKE; paint.color = INK; paint.strokeWidth = line
        paint.pathEffect = DashPathEffect(floatArrayOf(line * 4f, line * 3f), 0f)
        canvas.drawPath(path, paint)
        paint.pathEffect = null; paint.style = Paint.Style.FILL; paint.textAlign = Paint.Align.CENTER
        paint.textSize = side * 0.45f
        val cx = (q[0] + q[4]) / 2f; val cy = (q[1] + q[5]) / 2f
        canvas.drawText("?", cx, cy - (paint.ascent() + paint.descent()) / 2f, paint)
    }

    private val FILL = Color.argb(28, 90, 100, 120)
    private val INK = Color.argb(200, 110, 120, 140)
}
