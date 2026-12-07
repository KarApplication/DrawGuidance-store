package com.karapp.drawguidance.ui.screens.canvasedit.tutorial

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.geometry.Offset
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.ClipMask
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.V56Selection
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * v56 yenilik eğitimi (resim, çizgi roman, basit resim; not alma ve çocuk modunda yok): hızlı fırça seçici (yalnız resim
 * ve basit resim), kement dolgu, seçimle boyama (seçim alanının dışına taşmayan fırça) ve katman karışım modları
 * (Çoğalt ile gölge). iOS `TutorialV56` ile aynı.
 */
internal object TutorialV56 {
    private const val INK = "#263238"
    private const val SKY = "#4FC3F7"
    private const val SUN = "#FFB300"
    private const val LEAF = "#43A047"
    private const val SHADOW = "#7E57C2"

    /** Hızlı fırça düğmesi (tuvalin köşesinde). */
    const val QUICK_BRUSH = "quick_brush"
    const val LASSO_FILL = "select_lasso_fill"
    const val LASSO_SELECT = "select_lasso"

    /** Merkez [c], yarıçaplar [rx], [ry] olan elips noktaları (kapalı). */
    private fun ellipse(c: Offset, rx: Float, ry: Float, n: Int = 48): List<Offset> =
        (0..n).map { i -> val a = 2.0 * PI * i / n; Offset(c.x + rx * cos(a).toFloat(), c.y + ry * sin(a).toFloat()) }

    /** Elle çizilmiş gibi dalgalı kapalı şekil (yaprak/bulut). */
    private fun blob(c: Offset, r: Float, seed: Int, n: Int = 40): List<Offset> =
        (0..n).map { i ->
            val a = 2.0 * PI * i / n
            val k = 1f + 0.16f * sin(a * 3 + seed).toFloat() + 0.07f * cos(a * 5 + seed * 2).toFloat()
            Offset(c.x + r * k * cos(a).toFloat(), c.y + r * k * sin(a).toFloat())
        }

    /** Kement izi canlı gösterilir (kesik çizgi gibi ince), sonra [after] çalışır. */
    private suspend fun TutorialDemo.lasso(path: List<Offset>) {
        if (fast) return
        val frames = 26
        for (f in 1..frames) {
            if (fast) break
            val n = (path.size * f / frames).coerceIn(2, path.size)
            val pts = path.subList(0, n).map { StrokePoint(it.x, it.y) }
            val s = com.karapp.drawguidance.data.model.Stroke(UUID.randomUUID().toString(), pts, "#1E88E5", BrushType.FINELINER, u * 0.003f, 0.9f, 0)
            live(TutorialLive(listOf(s), pointer = path[n - 1], pressed = true))
            pause(TutorialDemo.FRAME_MS)
        }
        live(TutorialLive())
    }

    /** [poly] içine düşen yatay tarama çizgileri (seçimle boyama gösterimi; dışarı taşan uçlar maskeyle kesilir). */
    private fun hatch(poly: List<Offset>, step: Float, overshoot: Float): List<List<Offset>> {
        val top = poly.minOf { it.y }; val bottom = poly.maxOf { it.y }
        val left = poly.minOf { it.x } - overshoot; val right = poly.maxOf { it.x } + overshoot
        val out = ArrayList<List<Offset>>()
        var y = top + step / 2; var flip = false
        while (y < bottom) {
            out += if (flip) listOf(Offset(right, y), Offset(left, y + step * 0.3f)) else listOf(Offset(left, y), Offset(right, y + step * 0.3f))
            y += step; flip = !flip
        }
        return out
    }

    private fun steps(quick: Boolean, simple: Boolean): List<TutorialStep> = listOfNotNull(
        // 1. Hızlı fırça seçici: tuvalin köşesindeki düğmeden fırça değiştirip çizmek
        if (quick) TutorialStep(QUICK_BRUSH, R.string.v56_tut_quick_t, R.string.v56_tut_quick_b, mode = if (simple) null else EditMode.DRAW) {
            tapAnchor(QUICK_BRUSH)
            val y0 = h * 0.18f
            listOf(BrushType.PENCIL to INK, BrushType.MARKER to SKY, BrushType.SOFT_ROUND to SUN).forEachIndexed { i, (b, col) ->
                val y = y0 + i * u * 0.09f
                val path = TutorialArt.smooth((0..6).map { k -> Offset(w * 0.12f + k * w * 0.12f, y + (if (k % 2 == 0) 0f else u * 0.025f)) })
                stroke(path, b, col, u * (if (b == BrushType.PENCIL) 0.006f else 0.018f), opacity = if (b == BrushType.SOFT_ROUND) 0.7f else 1f)
                if (i < 2) tapAnchor(QUICK_BRUSH)
            }
        } else null,
        // 2. Kement dolgu: parmakla çevrilen alan tek dokunuşta dolar
        TutorialStep(LASSO_FILL, R.string.v56_tut_lasso_t, R.string.v56_tut_lasso_b, mode = EditMode.SELECT) {
            tapAnchor(LASSO_FILL)
            val shapes = listOf(blob(p(0.3f, 0.6f), u * 0.13f, 1) to LEAF, blob(p(0.62f, 0.62f), u * 0.1f, 4) to SKY)
            for ((path, col) in shapes) {
                lasso(path)
                val fill = V56Selection.lassoFill(UUID.randomUUID().toString(), path.map { StrokePoint(it.x, it.y) }, col, 0.95f, 0)
                place(null, listOf(fill))
                stroke(path, BrushType.INK_PEN, INK, u * 0.004f, taper = false, speed = 2f)
            }
        },
        // 3. Seçimle boyama: seçili alanın dışına boya taşmaz
        TutorialStep(LASSO_SELECT, R.string.v56_tut_area_t, R.string.v56_tut_area_b, mode = EditMode.SELECT) {
            tapAnchor(LASSO_SELECT)
            val c = p(0.5f, 0.32f)
            val area = ellipse(c, u * 0.2f, u * 0.13f)
            lasso(area)
            val mask = ClipMask(area.map { StrokePoint(it.x, it.y) })
            mode(EditMode.DRAW)
            val lines = hatch(area, u * 0.045f, u * 0.08f)
            lines.forEachIndexed { i, l ->
                val s = stroke(l, BrushType.MARKER, if (i % 2 == 0) SUN else "#FB8C00", u * 0.04f, speed = 2.6f, taper = false)
                host.mutate { list -> list.map { if (it.id == s.id) it.copy(mask = mask) else it } }
            }
            stroke(area, BrushType.INK_PEN, INK, u * 0.004f, taper = false, speed = 2f)
        },
        // 4. Katman modları: üstteki katman Çoğalt modunda; gölge alttaki renkleri koyulaştırır
        TutorialStep(TutorialAnchor.LAYERS, R.string.v56_tut_blend_t, R.string.v56_tut_blend_b, mode = if (simple) null else EditMode.DRAW) {
            tapAnchor(TutorialAnchor.LAYERS)
            if (host.canvas()?.strokes.isNullOrEmpty()) {
                val f = V56Selection.lassoFill(UUID.randomUUID().toString(), blob(p(0.4f, 0.55f), u * 0.16f, 2).map { StrokePoint(it.x, it.y) }, LEAF, 1f, 0)
                place(null, listOf(f))
            }
            val layer = host.demoLayer(LayerBlend.MULTIPLY) ?: return@TutorialStep
            pause(400)
            val shadow = blob(p(0.48f, 0.62f), u * 0.17f, 7)
            val s = stroke(TutorialArt.smooth(shadow, 2), BrushType.MARKER, SHADOW, u * 0.06f, opacity = 0.75f, speed = 1.4f)
            host.mutate { list -> list.map { if (it.id == s.id) it.copy(layerId = layer) else it } }
            val fillShadow = V56Selection.lassoFill(UUID.randomUUID().toString(), shadow.map { StrokePoint(it.x, it.y) }, SHADOW, 0.55f, 0, layerId = layer)
            place(null, listOf(fillShadow))
            pause(500)
        },
    )

    private fun group(kind: CanvasKind, quick: Boolean, simple: Boolean) = TutorialGroup(
        id = "v56_new_${kind.name.lowercase()}", kind = kind, title = R.string.v56_tut_title, summary = R.string.v56_tut_summary,
        icon = Icons.Filled.AutoAwesome, ai = false, steps = steps(quick, simple),
    )

    /** Türün v56 yenilik grubu (not alma ve çocukta yok). */
    fun forKind(kind: CanvasKind): TutorialGroup? = when (kind) {
        CanvasKind.ART -> group(kind, quick = true, simple = false)
        CanvasKind.COMIC -> group(kind, quick = false, simple = false)
        CanvasKind.SIMPLE_ART -> group(kind, quick = true, simple = true)
        else -> null
    }

}
