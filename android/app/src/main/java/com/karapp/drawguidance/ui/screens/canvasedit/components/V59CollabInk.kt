package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.karapp.drawguidance.data.share.LiveInkStroke

/** v59 K23 ortak yayında karşı tarafın çizmekte olduğu çizgiler (düzenleyicide geçici katman). */
val LocalCollabInk = staticCompositionLocalOf<List<LiveInkStroke>> { emptyList() }

/**
 * v59 K23 karşı tarafın canlı mürekkebi tuval koordinatında çizilir; çizginin ucunda kişinin renginde küçük imleç ve ad
 * etiketi. [scale]: görünüm ölçeği (etiket ekranda sabit boyutta kalır).
 */
fun DrawScope.drawCollabInk(ink: List<LiveInkStroke>, page: Int, scale: Float) {
    ink.forEach { s ->
        if (s.page >= 0 && s.page != page || s.pts.size < 3) return@forEach
        val path = Path()
        var i = 0
        var last = Offset.Zero
        while (i + 1 < s.pts.size) {
            last = Offset(s.pts[i], s.pts[i + 1])
            if (i == 0) path.moveTo(last.x, last.y) else path.lineTo(last.x, last.y)
            i += 3
        }
        val color = runCatching { com.karapp.drawguidance.ui.common.hexToColor(s.color) }.getOrDefault(Color.Black)
        drawPath(
            path, color.copy(alpha = color.alpha * s.opacity.coerceIn(0.05f, 1f)),
            style = Stroke(width = s.size.coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (s.who.isBlank()) return@forEach
        val tag = runCatching { com.karapp.drawguidance.ui.common.hexToColor(com.karapp.drawguidance.data.model.CollabSync.labelColor(s.who)) }.getOrDefault(Color.Red)
        val r = 6f / scale
        drawCircle(Color.White, r * 1.4f, last)
        drawCircle(tag, r, last)
        drawIntoCanvas { c ->
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 12f / scale * 2.2f; this.color = android.graphics.Color.WHITE; isFakeBoldText = true
            }
            val w = paint.measureText(s.who)
            val pad = 4f / scale * 1.5f
            val x = last.x + r * 1.8f
            val y = last.y - r * 1.8f
            val bg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.argb(230, (tag.red * 255).toInt(), (tag.green * 255).toInt(), (tag.blue * 255).toInt()) }
            c.nativeCanvas.drawRoundRect(x, y - paint.textSize - pad, x + w + pad * 2, y + pad, pad * 2, pad * 2, bg)
            c.nativeCanvas.drawText(s.who, x + pad, y - pad * 0.3f, paint)
        }
    }
}
