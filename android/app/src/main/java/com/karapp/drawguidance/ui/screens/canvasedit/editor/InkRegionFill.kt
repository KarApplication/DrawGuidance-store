package com.karapp.drawguidance.ui.screens.canvasedit.editor

import androidx.compose.ui.geometry.Offset
import com.karapp.drawguidance.content.fill.RegionFill
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapePath
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.drawing.VectorEdit
import com.karapp.drawguidance.ui.drawing.inkWidth
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

/**
 * v63 boya kovası: birden çok çizginin (fırça izleri ve şekil kenarları birlikte) çevirdiği kapalı alanı boyar. Tek
 * şeklin alanı ([com.karapp.drawguidance.ui.screens.canvasedit.state.ShapeController.paintAt]) ve tek kapalı çizginin içi
 * ([InkFill]) bulunamazsa kullanılır. Dolgu, alanı çeviren en alttaki çizginin hemen altına, kenarsız bir şekil olarak
 * eklenir (kimliği `regionfill-…`); aynı alana yeniden dokununca rengi değişir. Saf ve durumsuzdur.
 */
object InkRegionFill {
    const val PREFIX = "regionfill-"

    fun isFill(s: Stroke): Boolean = s.id.startsWith(PREFIX)

    /** Sınır sayılan çizgi mi: fırça izi (silgi, resim, yazı değil) ya da şekil; boya dolguları sınır değildir. */
    private fun isWall(s: Stroke): Boolean {
        if (s.hidden || isFill(s) || s.id.startsWith(InkFill.PREFIX) || s.id.startsWith(KidsBrush.PREFIX)) return false
        if (s.text != null || s.diagram != null || s.formula != null) return false
        return when (s.brushType) {
            BrushType.ERASER, BrushType.IMAGE, BrushType.TEXT, BrushType.DIAGRAM, BrushType.FORMULA, BrushType.LASSO_FILL -> false
            else -> if (s.shape != null) true else s.points.size >= 2
        }
    }

    /** Çizimin sınır çizgileri (şekilde her parça ayrı çizgi). */
    private fun linesOf(s: Stroke): List<RegionFill.Line> {
        val spec = s.shape
        if (spec == null) {
            val w = max(0.3f, s.brushType.inkWidth(s.sizePx, s.strength))
            return listOf(RegionFill.Line(s.points.map { P(it.x, it.y) }, closed = false, width = w))
        }
        val style = spec.style
        return ShapeFactory.subPaths(s).mapNotNull { p ->
            if (p.label != null || p.tag == VectorEdit.VNODE || KidsBrush.isPaintLayer(p.tag) || p.tag == "guide" || p.points.size < 2) return@mapNotNull null
            val scale = p.widthScale ?: 1f
            val width = when {
                scale > 0f -> max(0.3f, style.strokeWidth * scale)
                p.closed && (p.fillColorHex ?: style.fillColorHex) != null -> 0.3f
                else -> return@mapNotNull null
            }
            RegionFill.Line(p.points.map { P(it.x, it.y) }, p.closed, width)
        }
    }

    /** [point] noktasını çeviren kapalı alan ve alanı çeviren çizimler; alan kapalı değilse null. */
    fun regionAt(visible: List<Stroke>, point: Offset): Pair<List<P>, List<Stroke>>? {
        val walls = visible.filter(::isWall)
        if (walls.isEmpty()) return null
        val lines = ArrayList<RegionFill.Line>()
        val owners = ArrayList<Stroke>()
        for (s in walls) for (l in linesOf(s)) { lines += l; owners += s }
        if (lines.isEmpty()) return null
        val tap = P(point.x, point.y)
        val minWidth = lines.minOf { it.width }
        val region = RegionFill.region(lines, tap)
            ?: RegionFill.region(lines, tap, gap = (minWidth * 1.5f).coerceIn(1.5f, 8f))
            ?: return null
        // Alanı çeviren çizimler: kutusu alanın kutusuna değen çizimler
        val l = region.minOf { it.x } - 2f; val r = region.maxOf { it.x } + 2f
        val t = region.minOf { it.y } - 2f; val b = region.maxOf { it.y } + 2f
        val around = walls.filter { s ->
            val pts = if (s.shape != null) ShapeFactory.subPaths(s).flatMap { it.points } else s.points.map { Offset(it.x, it.y) }
            pts.isNotEmpty() && pts.maxOf { it.x } >= l && pts.minOf { it.x } <= r && pts.maxOf { it.y } >= t && pts.minOf { it.y } <= b
        }
        return region to around.ifEmpty { owners.distinct() }
    }

    /** [point] noktasını içeren en üstteki boya dolgusu. */
    fun fillAt(strokes: List<Stroke>, point: Offset): Stroke? = strokes.asReversed().firstOrNull { s ->
        isFill(s) && !s.hidden && ShapeFactory.subPaths(s).firstOrNull()?.points?.let { AreaSelect.inside(it, point) } == true
    }

    private fun area(p: List<Offset>): Float {
        var a = 0f
        for (i in p.indices) { val j = (i + 1) % p.size; a += p[i].x * p[j].y - p[j].x * p[i].y }
        return abs(a / 2f)
    }

    /**
     * Alanı [colorHex] ile boyar (boş renk: dokunulan dolgu kalkar). [all] sayfanın bütün çizimleri, [visible] görünür
     * katmanlardakiler, [locked] kilitli katmanlardaki çizimler. Değişen liste ya da boyanacak alan yoksa null.
     */
    fun apply(all: List<Stroke>, visible: List<Stroke>, locked: Set<String>, point: Offset, colorHex: String): List<Stroke>? {
        val existing = fillAt(visible, point)?.takeIf { it.id !in locked }
        if (colorHex.isEmpty()) return existing?.let { e -> all.filterNot { it.id == e.id } }
        val found = regionAt(visible, point) ?: return null
        val (region, around) = found
        val poly = region.map { Offset(it.x, it.y) }
        if (existing != null) {
            val old = ShapeFactory.subPaths(existing).firstOrNull()?.points.orEmpty()
            val a = area(poly)
            if (old.size >= 3 && abs(area(old) - a) <= max(a * 0.08f, 4f)) {
                return all.map { s ->
                    if (s.id != existing.id) s else {
                        val shape = s.shape ?: return@map s
                        s.copy(colorHex = colorHex, shape = shape.copy(style = shape.style.copy(fillColorHex = colorHex, strokeColorHex = colorHex)))
                    }
                }
            }
        }
        // Dolgu, alanı çeviren en alttaki çizginin hemen altına ve onun katmanına
        val index = all.withIndex().filter { (_, s) -> around.any { it.id == s.id } }.minByOrNull { it.index } ?: return null
        val anchor = index.value
        if (anchor.id in locked) return null
        val style = ShapeStyle(strokeColorHex = colorHex, strokeWidth = 0.5f, fillColorHex = colorHex)
        val fill = ShapeFactory.fromPaths(
            ShapeRegistry.FREE_PATH, listOf(ShapePath(poly + poly.first(), closed = true)), style, null,
            PREFIX + UUID.randomUUID().toString(), anchor.order,
        )?.copy(layerId = anchor.layerId) ?: return null
        return all.toMutableList().apply { add(index.index, fill) }
    }
}
