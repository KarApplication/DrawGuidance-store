package com.karapp.drawguidance.ui.screens.canvasedit.state

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.isQuad
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.screens.canvasedit.editor.ElementOps
import com.karapp.drawguidance.ui.screens.canvasedit.editor.InkFill
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v64 K4c sanatsal çizimin Krita gibi çalışan kuralları. Krita araç kutusu eşdeğerleri `belgeler/v64-k4c-krita.md`.
 *
 * Katman modeli: boya (raster) katmanı ve vektör katmanı ([Layer.vector]). Çizim araçları (çizgi, elips, dikdörtgen,
 * çokgen, çoklu çizgi, Bezier, serbest yol) vektör katmanında düzenlenebilir şekil olur; boya katmanında seçili fırçayla
 * çizgiye dönüşür ([rasterize]). Şekil seçme/düzenleme yalnız vektör katmanında anlamlıdır (boya katmanında şekil kalmaz).
 */
object V64Krita {
    /** Boya katmanında fırçaya dönüştürülen çizim aracı şekilleri. */
    val TOOL_SHAPES: Set<String> = setOf(
        ShapeKind.LINE.name, ShapeKind.ELLIPSE.name, ShapeKind.RECTANGLE.name, ShapeKind.HEXAGON.name, ShapeRegistry.FREE_PATH,
    )

    fun isVectorLayer(layers: List<Layer>, id: String?): Boolean = layers.firstOrNull { it.id == id }?.vector == true

    /** Noktaları [step] aralıkla sıklaştırır (köşeli şekiller fırçayla çizilince köşeleri yuvarlanmasın). */
    fun densify(points: List<Offset>, step: Float = 4f): List<Offset> {
        if (points.size < 2) return points
        val out = ArrayList<Offset>(points.size * 4)
        out += points.first()
        for (i in 1 until points.size) {
            val a = points[i - 1]; val b = points[i]
            val d = (b - a).getDistance()
            val n = max(1, (d / step).toInt())
            for (k in 1..n) out += a + (b - a) * (k / n.toFloat())
        }
        return out
    }

    /**
     * Şekli boya katmanı için fırça izlerine çevirir: her alt yol (kapalıysa kapatılarak) [brush] fırçasıyla, şeklin kenar
     * rengi ve [sizePx] kalınlıkla çizilir. Şeklin dolgusu varsa kapalı yolun içi fırça izinin altına dolgu olarak eklenir
     * ([InkFill]). Dönüştürülemezse şeklin kendisi döner.
     */
    fun rasterize(shape: Stroke, brush: BrushType, sizePx: Float, opacity: Float): List<Stroke> {
        val spec = shape.shape ?: return listOf(shape)
        val color = spec.style.strokeColorHex
        val usable = if (brush == BrushType.ERASER || brush == BrushType.IMAGE || brush.isQuad) BrushType.PENCIL else brush
        val out = ArrayList<Stroke>()
        ShapeFactory.subPaths(shape).forEachIndexed { i, p ->
            if (p.points.size < 2) return@forEachIndexed
            val pts = densify(if (p.closed) p.points + p.points.first() else p.points)
            val id = if (i == 0) shape.id else "${shape.id}-$i"
            val ink = Stroke(
                id, pts.map { StrokePoint(it.x, it.y) }, color, usable, sizePx, opacity, shape.order,
                groupId = shape.groupId, layerId = shape.layerId,
            )
            val fill = spec.style.fillColorHex
            if (p.closed && fill != null) InkFill.fill(ink, fill)?.let { f -> val g = shape.groupId ?: shape.id; out += f.copy(groupId = g, layerId = shape.layerId); out += ink.copy(groupId = g) }
            else out += ink
        }
        return out.ifEmpty { listOf(shape) }
    }

    /** Kutunun iç teğet elipsi ([n] noktalı çokgen; seçim alanı olarak). */
    fun ellipse(a: Offset, b: Offset, n: Int = 48): List<Offset> {
        val cx = (a.x + b.x) / 2f; val cy = (a.y + b.y) / 2f
        val rx = kotlin.math.abs(b.x - a.x) / 2f; val ry = kotlin.math.abs(b.y - a.y) / 2f
        return List(n) { i -> val t = 2.0 * Math.PI * i / n; Offset(cx + rx * cos(t).toFloat(), cy + ry * sin(t).toFloat()) }
    }

    fun insideEllipse(a: Offset, b: Offset, p: Offset): Boolean {
        val rx = kotlin.math.abs(b.x - a.x) / 2f; val ry = kotlin.math.abs(b.y - a.y) / 2f
        if (rx < 0.5f || ry < 0.5f) return false
        val dx = (p.x - (a.x + b.x) / 2f) / rx; val dy = (p.y - (a.y + b.y) / 2f) / ry
        return dx * dx + dy * dy <= 1f
    }

    /**
     * Manyetik kement: çizilen yolun her noktası [radius] içindeki en yakın çizim noktasına (kenara) yapışır; yakında kenar
     * yoksa olduğu gibi kalır.
     */
    fun magnetic(path: List<Offset>, strokes: List<Stroke>, radius: Float): List<Offset> {
        val anchors = ArrayList<Offset>()
        strokes.forEach { s -> if (!s.hidden) s.points.forEach { anchors += Offset(it.x, it.y) } }
        if (anchors.isEmpty()) return path
        val r2 = radius * radius
        return path.map { p ->
            var best = p; var bd = r2
            for (a in anchors) {
                val dx = a.x - p.x; val dy = a.y - p.y
                val d = dx * dx + dy * dy
                if (d < bd) { bd = d; best = a }
            }
            best
        }
    }

    /** İki nokta arası uzunluk ve açı (derece, saat yönünün tersi, 0..360; ekran y aşağı). */
    fun measure(a: Offset, b: Offset): Pair<Float, Float> {
        val len = hypot(b.x - a.x, b.y - a.y)
        val ang = Math.toDegrees(atan2((a.y - b.y).toDouble(), (b.x - a.x).toDouble())).toFloat().let { if (it < 0f) it + 360f else it }
        return len to ang
    }

    private fun rgb(hex: String?): IntArray? {
        val h = hex?.removePrefix("#") ?: return null
        val v = h.takeLast(6).toLongOrNull(16) ?: return null
        return intArrayOf(((v shr 16) and 0xFF).toInt(), ((v shr 8) and 0xFF).toInt(), (v and 0xFF).toInt())
    }

    /** İki rengin uzaklığı (0..1). */
    fun colorDistance(a: String?, b: String?): Float {
        val x = rgb(a) ?: return 1f; val y = rgb(b) ?: return 1f
        val d = sqrt(((x[0] - y[0]) * (x[0] - y[0]) + (x[1] - y[1]) * (x[1] - y[1]) + (x[2] - y[2]) * (x[2] - y[2])).toFloat())
        return d / 441.7f
    }

    /**
     * Bitişik seçim (Krita "bitişik seçim"): [startId] elemanından başlayarak kutuları [gap] kadar yakın ya da kesişen ve
     * rengi [tolerance] (0..1) içinde benzeyen elemanlar zincirleme seçilir.
     */
    fun contiguous(strokes: List<Stroke>, startId: String, gap: Float, tolerance: Float, locked: Set<String> = emptySet()): Set<String> {
        val live = strokes.filter { !it.hidden && it.id !in locked && it.brushType != BrushType.ERASER }
        val start = live.firstOrNull { it.id == startId } ?: return emptySet()
        val boxes = live.associate { s -> s.id to (ElementOps.bounds(s) ?: Rect.Zero).inflate(gap) }
        val color = ElementOps.fillColorOf(start) ?: start.colorHex
        val out = linkedSetOf(start.id)
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val box = boxes.getValue(cur.id)
            for (s in live) {
                if (s.id in out) continue
                if (!box.overlaps(boxes.getValue(s.id))) continue
                if (colorDistance(color, ElementOps.fillColorOf(s) ?: s.colorHex) > tolerance) continue
                out += s.id; queue += s
            }
        }
        return out
    }
}
