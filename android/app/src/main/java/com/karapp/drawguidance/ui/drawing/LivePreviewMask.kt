package com.karapp.drawguidance.ui.drawing

import android.graphics.Canvas
import android.graphics.Path
import com.karapp.drawguidance.data.model.ClipMask

/**
 * v58 A1.2 seçim alanı varken çizilmekte olan çizginin önizlemesi alanla kırpılır (bırakınca kaydedilen çizgi zaten
 * alanla kırpılıyordu: `V56Selection.applyArea`). Önizleme ekran koordinatında çizildiği için alan da ekrana çevrilir;
 * ters seçimde alanın dışı kalır. Yumuşatma önizlemede uygulanmaz (kenar keskin görünür, kayıtta yumuşar).
 */
object LivePreviewMask {
    /** Alanın ekran koordinatındaki yolu ya da null (alan yok, kırpma maskesi ya da 3 noktadan az). */
    fun screenPath(area: ClipMask?, scale: Float, offsetX: Float, offsetY: Float): Path? {
        val a = area ?: return null
        if (a.source != null || a.points.size < 3) return null
        val p = a.points
        return Path().apply {
            moveTo(offsetX + scale * p[0].x, offsetY + scale * p[0].y)
            for (i in 1 until p.size) lineTo(offsetX + scale * p[i].x, offsetY + scale * p[i].y)
            close()
            if (a.inverted) fillType = Path.FillType.INVERSE_WINDING
        }
    }

    /** [block] alanla kırpılmış tuvale çizer (yol yoksa doğrudan). */
    inline fun draw(canvas: Canvas, mask: Path?, block: (Canvas) -> Unit) {
        if (mask == null) return block(canvas)
        val save = canvas.save()
        canvas.clipPath(mask)
        block(canvas)
        canvas.restoreToCount(save)
    }
}
