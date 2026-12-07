package com.karapp.drawguidance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.karapp.drawguidance.content.model3d.TipGlyph
import com.karapp.drawguidance.content.model3d.TipGlyphs
import com.karapp.drawguidance.content.model3d.TipPrim

/**
 * v59 madde 3 ve 7: fırçanın ucunu temsil eden küçük, saydam zeminli simge ([TipGlyphs.primitives]). Gren delikleri
 * yalnız simgenin kendi katmanında açılır (arkadaki yüzey görünür).
 */
@Composable
fun TipGlyphIcon(glyph: TipGlyph, color: Color, modifier: Modifier = Modifier) {
    val prims = remember(glyph) { TipGlyphs.primitives(glyph) }
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        drawTipPrims(prims, color)
    }
}

internal fun DrawScope.drawTipPrims(prims: List<TipPrim>, color: Color) {
    val s = size.minDimension
    val ox = (size.width - s) / 2f; val oy = (size.height - s) / 2f
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    for (prim in prims) when (prim) {
        is TipPrim.Ellipse -> {
            val c = p(prim.cx, prim.cy)
            val rx = (prim.rx * s).coerceAtLeast(0.5f); val ry = (prim.ry * s).coerceAtLeast(0.5f)
            val col = color.copy(alpha = color.alpha * prim.alpha)
            rotate(prim.rotation, c) {
                scale(1f, ry / rx, c) {
                    val brush = when {
                        prim.shine -> Brush.radialGradient(
                            listOf(lerp(col, Color.White, 0.8f), col, lerp(col, Color.Black, 0.45f)),
                            center = Offset(c.x - rx * 0.35f, c.y - rx * 0.35f), radius = rx * 1.4f,
                        )
                        prim.soft > 0.02f -> Brush.radialGradient(
                            0f to col, (1f - prim.soft).coerceIn(0f, 0.98f) to col, 1f to col.copy(alpha = 0f), center = c, radius = rx,
                        )
                        else -> null
                    }
                    if (brush != null) drawCircle(brush, rx, c) else drawCircle(col, rx, c)
                }
            }
        }
        is TipPrim.Polygon -> {
            val pts = prim.points
            if (pts.size < 6) continue
            val path = Path().apply {
                moveTo(ox + pts[0] * s, oy + pts[1] * s)
                for (i in 2 until pts.size step 2) lineTo(ox + pts[i] * s, oy + pts[i + 1] * s)
                close()
            }
            val col = color.copy(alpha = color.alpha * prim.alpha)
            if (prim.soft > 0.005f) {
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = col.toArgb()
                    maskFilter = android.graphics.BlurMaskFilter((prim.soft * s).coerceAtLeast(0.5f), android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
                drawContext.canvas.nativeCanvas.drawPath(path.asAndroidPath(), paint)
            } else drawPath(path, col)
        }
        is TipPrim.Line -> {
            // Saydamlığı 0 olan çizgi yaprağın damarı gibi boşluk açar
            val cut = prim.alpha <= 0f
            drawLine(
                if (cut) Color.Black else color.copy(alpha = color.alpha * prim.alpha), p(prim.x0, prim.y0), p(prim.x1, prim.y1),
                strokeWidth = (prim.width * s).coerceAtLeast(1f), cap = StrokeCap.Round,
                blendMode = if (cut) BlendMode.DstOut else BlendMode.SrcOver,
            )
        }
        is TipPrim.Ring -> drawCircle(color.copy(alpha = color.alpha * prim.alpha), prim.r * s - prim.width * s / 2f, p(prim.cx, prim.cy), style = Stroke(prim.width * s))
        is TipPrim.Hole -> drawCircle(Color.Black, (prim.r * s).coerceAtLeast(0.6f), p(prim.cx, prim.cy), blendMode = BlendMode.DstOut)
    }
}

