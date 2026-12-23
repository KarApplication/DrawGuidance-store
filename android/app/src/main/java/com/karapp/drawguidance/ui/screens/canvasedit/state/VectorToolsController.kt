package com.karapp.drawguidance.ui.screens.canvasedit.state

import androidx.compose.ui.geometry.Offset
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.V64VectorTools
import com.karapp.drawguidance.data.model.isQuad
import com.karapp.drawguidance.data.model.isRaster
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** v64 K2 Vektör araçları panelinin tuvalde çalışan araçları. */
enum class VectorTool(val reshape: V64VectorTools.Reshape? = null) {
    WIDTH(V64VectorTools.Reshape.WIDTH), WARP(V64VectorTools.Reshape.WARP), TWIRL(V64VectorTools.Reshape.TWIRL),
    PUCKER(V64VectorTools.Reshape.PUCKER), BLOAT(V64VectorTools.Reshape.BLOAT), SCALLOP(V64VectorTools.Reshape.SCALLOP),
    CRYSTALLIZE(V64VectorTools.Reshape.CRYSTALLIZE), WRINKLE(V64VectorTools.Reshape.WRINKLE),
    SMOOTH(V64VectorTools.Reshape.SMOOTH), PATH_ERASER(V64VectorTools.Reshape.PATH_ERASER),
    PENCIL, CURVATURE_CIRCLE, POLY_LASSO, ENCLOSE_LASSO;

    /** Fırça dairesiyle sürüklenen araç mı (boyut ve güç ayarı var). */
    val isBrush: Boolean get() = reshape != null

    /** v64 K4b aracın bulunduğu menü: Düzenle › Şekillendir, Çiz, Seç. */
    val group: VectorToolGroup get() = when {
        isBrush -> VectorToolGroup.RESHAPE
        this == PENCIL || this == CURVATURE_CIRCLE -> VectorToolGroup.DRAW
        else -> VectorToolGroup.SELECT
    }
}

/** v64 K4b vektör araçlarının menüleri: Düzenle › Şekillendir, Çiz, Seç, Düzenle › Yol. */
enum class VectorToolGroup { RESHAPE, DRAW, SELECT, PATH }

/**
 * v64 K2 vektörel çizimin Düzenle › Vektör araçları: şekillendirme fırçaları, vektör kalem, eğrilik çemberi, çokgen ve
 * içine alan kement. Her sürükleme (ya da tamamlanan çember/kalem) tek geri alma adımıdır; sürerken önizlenir.
 */
class VectorToolsController(
    private val store: EditorStore,
    private val inkColor: () -> String,
    private val brushSize: () -> Float,
    private val brushType: () -> BrushType,
    private val shapeStyle: () -> ShapeStyle,
    private val selectInPolygon: (List<Offset>) -> Unit,
    private val selectEnclosed: (List<StrokePoint>) -> Unit,
    /** v64 K17 araç açılınca öbür tuval araçlarını kapatmak için. */
    private val onToolStart: () -> Unit = {},
) {
    private val _panel = MutableStateFlow(false)
    /** Vektör araçları paneli (alt panel sekmesi) açık mı. */
    val panel: StateFlow<Boolean> = _panel.asStateFlow()

    private val _tool = MutableStateFlow<VectorTool?>(null)
    /** Tuvalde çalışan araç (null: tuval normal çalışır). */
    val tool: StateFlow<VectorTool?> = _tool.asStateFlow()

    private val _radius = MutableStateFlow(60f)
    val radius: StateFlow<Float> = _radius.asStateFlow()
    private val _strength = MutableStateFlow(0.5f)
    val strength: StateFlow<Float> = _strength.asStateFlow()
    private val _invert = MutableStateFlow(false)
    /** Genişlikte incelt, girdapta ters yön. */
    val invert: StateFlow<Boolean> = _invert.asStateFlow()

    private val _points = MutableStateFlow<List<StrokePoint>>(emptyList())
    /** Kalemin, kementin ya da eğrilik çemberinin o ana kadarki noktaları (tuval). */
    val points: StateFlow<List<StrokePoint>> = _points.asStateFlow()

    private val _preview = MutableStateFlow<FloatArray?>(null)
    /** Eğrilik çemberinin önizlemesi (merkez x, y, yarıçap). */
    val circlePreview: StateFlow<FloatArray?> = _preview.asStateFlow()

    private val _group = MutableStateFlow(VectorToolGroup.RESHAPE)
    /** v64 K4b alt panelde gösterilen menü grubu. */
    val group: StateFlow<VectorToolGroup> = _group.asStateFlow()

    fun openPanel(g: VectorToolGroup = VectorToolGroup.RESHAPE) {
        if (_tool.value?.group != g) { cancelGesture(); _tool.value = null }
        _group.value = g; _panel.value = true
    }
    fun closePanel() { cancelGesture(); _panel.value = false; _tool.value = null }

    fun select(t: VectorTool?, openPanel: Boolean = true) {
        cancelGesture()
        _tool.value = if (_tool.value == t) null else t
        _tool.value?.let { _group.value = it.group; onToolStart() }
        if (_tool.value != null && openPanel) _panel.value = true
    }

    /** Tuvaldeki aracı bırakır (panel açık kalır). */
    fun stopTool() { cancelGesture(); _tool.value = null }

    fun setRadius(r: Float) { _radius.value = r.coerceIn(5f, 400f) }
    fun setStrength(s: Float) { _strength.value = s.coerceIn(0.05f, 1f) }
    fun setInvert(v: Boolean) { _invert.value = v }

    // --- Şekillendirme fırçaları ---

    private var original: List<Stroke>? = null
    private var prepared: List<Stroke> = emptyList()
    private var working: List<Stroke> = emptyList()
    private var targets: Set<String> = emptySet()
    private var preparedIds: Set<String> = emptySet()

    /** Sürükleme başı (tuval). Fırçada uygun eleman yoksa false. */
    fun begin(x: Float, y: Float): Boolean {
        val t = _tool.value ?: return false
        val strokes = store.strokes
        when {
            t.isBrush -> {
                val r = t.reshape!!
                val ids = V64VectorTools.targets(strokes, store.selection, r, store.lockedIds())
                if (ids.isEmpty()) return false
                original = strokes; targets = ids
                prepared = V64VectorTools.prepare(strokes, ids)
                working = prepared
                preparedIds = prepared.mapTo(HashSet()) { it.id }
                drag(x, y, 0f, 0f)
            }
            t == VectorTool.PENCIL || t == VectorTool.ENCLOSE_LASSO -> _points.value = listOf(StrokePoint(x, y))
            t == VectorTool.CURVATURE_CIRCLE -> {
                // İki nokta konduysa üçüncüyü sürükleyerek önizle
                if (_points.value.size == 2) circleDrag(x, y) else _points.value = _points.value + StrokePoint(x, y)
            }
            else -> return false
        }
        return true
    }

    /** Sürükleme adımı: ([x], [y]) yeni yer, ([dx], [dy]) fark (tuval). */
    fun drag(x: Float, y: Float, dx: Float, dy: Float) {
        val t = _tool.value ?: return
        when {
            t.isBrush -> {
                if (original == null) return
                working = V64VectorTools.brush(working, targets, t.reshape!!, x, y, dx, dy, _radius.value, _strength.value, _invert.value)
                // Yol silgisi yeni parçalar üretir: onlar da hedef
                if (t == VectorTool.PATH_ERASER) targets = targets + working.asSequence().map { it.id }.filter { it !in preparedIds }
                store.previewStrokes(working)
            }
            t == VectorTool.PENCIL || t == VectorTool.ENCLOSE_LASSO -> {
                val last = _points.value.lastOrNull()
                if (last == null || kotlin.math.hypot(last.x - x, last.y - y) >= 1.5f) _points.value = _points.value + StrokePoint(x, y)
                if (t == VectorTool.PENCIL) previewPencil()
            }
            t == VectorTool.CURVATURE_CIRCLE -> circleDrag(x, y)
            else -> {}
        }
    }

    /** Sürükleme sonu: fırçada tek geri alma adımı; kalem ve kement tamamlanır. */
    fun end() {
        val t = _tool.value ?: return
        when {
            t.isBrush -> finishBrush()
            t == VectorTool.PENCIL -> finishPencil()
            t == VectorTool.ENCLOSE_LASSO -> {
                val poly = _points.value
                _points.value = emptyList()
                if (poly.size >= 3) selectEnclosed(poly)
            }
            t == VectorTool.CURVATURE_CIRCLE -> if (_preview.value != null) commitCircle()
            else -> {}
        }
    }

    private fun finishBrush() {
        val orig = original ?: return
        val origById = orig.associateBy { it.id }
        val prepById = prepared.associateBy { it.id }
        // Dokunulmayan elemanlar sıklaştırılmamış özgün hâlleriyle kalır
        val result = working.map { w -> if (prepById[w.id] === w) origById[w.id] ?: w else w }
        val changed = result.size != orig.size || result.indices.any { result[it] !== orig[it] }
        store.endPreview()
        if (changed) store.commit(result, useArea = false)
        original = null; prepared = emptyList(); working = emptyList(); targets = emptySet()
    }

    /** Yarım kalan hareketi bırakır (belge değişmez). */
    fun cancelGesture() {
        if (original != null) { store.endPreview(); original = null; prepared = emptyList(); working = emptyList(); targets = emptySet() }
        if (pencilPreviewing) { store.endPreview(); pencilPreviewing = false }
        _points.value = emptyList(); _preview.value = null
    }

    // --- Dokunma (eğrilik çemberi, çokgen kement) ---

    /** Dokunma ([tolerance] tuval px). Ele alındıysa true. */
    fun tap(x: Float, y: Float, tolerance: Float): Boolean {
        when (_tool.value) {
            VectorTool.CURVATURE_CIRCLE -> {
                val pts = _points.value + StrokePoint(x, y)
                if (pts.size < 3) { _points.value = pts; return true }
                _points.value = pts.take(2)
                circleDrag(x, y)
                commitCircle()
                return true
            }
            VectorTool.POLY_LASSO -> {
                val pts = _points.value
                if (V64VectorTools.closesPolygon(pts, x, y, tolerance)) closePolygon() else _points.value = pts + StrokePoint(x, y)
                return true
            }
            else -> return false
        }
    }

    /** Çokgen kementi kapatır ve içindeki elemanları seçer. */
    fun closePolygon() {
        val pts = _points.value
        _points.value = emptyList()
        if (pts.size >= 3) selectInPolygon(pts.map { Offset(it.x, it.y) })
    }

    /** Son konan noktayı geri alır (çokgen kement, eğrilik çemberi). */
    fun undoPoint() { _points.value = _points.value.dropLast(1); _preview.value = null }

    private fun circleDrag(x: Float, y: Float) {
        val pts = _points.value
        if (pts.size < 2) return
        _preview.value = V64VectorTools.circleThrough(pts[0].x, pts[0].y, pts[1].x, pts[1].y, x, y)
    }

    private fun commitCircle() {
        val c = _preview.value
        _preview.value = null
        _points.value = emptyList()
        val current = store.canvas.value ?: return
        c ?: return
        val stroke = ShapeFactory.build(
            kind = com.karapp.drawguidance.ui.drawing.ShapeKind.CIRCLE, start = Offset(c[0] - c[2], c[1] - c[2]), end = Offset(c[0] + c[2], c[1] + c[2]),
            style = shapeStyle(), id = UUID.randomUUID().toString(), order = current.strokes.size,
        ) ?: return
        store.commit(current.strokes + stroke)
        store.select(setOf(stroke.id))
    }

    // --- Vektör kalem ---

    private var pencilPreviewing = false
    private var pencilBase: List<Stroke>? = null

    /** Kalemin çizdiği yolun fırçası: seçili fırça vektörse o, değilse ince uçlu kalem. */
    private fun pencilBrush(): BrushType = brushType().takeIf { !it.isRaster && it != BrushType.ERASER && !it.isQuad } ?: BrushType.FINELINER

    private fun pencilStroke(base: List<Stroke>, pts: List<StrokePoint>, id: String): Pair<List<Stroke>, String> {
        val tolerance = 1.2f
        val from = _points.value.firstOrNull()
        val cont = from?.let { V64VectorTools.continueFrom(base, it.x, it.y, maxOf(8f, brushSize()), store.selection.ifEmpty { null }) }
        val path = V64VectorTools.pencilPath(pts, tolerance)
        if (cont != null) {
            // Açık bir yolun ucundan başlandı: yol uzatılır
            val (sid, atEnd) = cont
            return base.map { s ->
                if (s.id != sid) s else s.copy(points = if (atEnd) s.points + path.drop(1) else path.asReversed() + s.points.drop(1))
            } to sid
        }
        val stroke = Stroke(
            id = id, points = path, colorHex = inkColor(), brushType = pencilBrush(), sizePx = brushSize(), opacity = 1f,
            order = base.size,
        )
        return (base + stroke) to id
    }

    private var pencilId: String = UUID.randomUUID().toString()

    private fun previewPencil() {
        val pts = _points.value
        if (pts.size < 2) return
        val base = pencilBase ?: store.strokes.also { pencilBase = it; pencilId = UUID.randomUUID().toString() }
        store.previewStrokes(pencilStroke(base, pts, pencilId).first)
        pencilPreviewing = true
    }

    private fun finishPencil() {
        val pts = _points.value
        val base = pencilBase
        if (pencilPreviewing) store.endPreview()
        pencilPreviewing = false; pencilBase = null
        if (base == null || pts.size < 2) { _points.value = emptyList(); return }
        val (result, id) = pencilStroke(base, pts, pencilId)
        _points.value = emptyList()
        store.commit(result)
        store.select(setOf(id))
    }

    // --- Birleştir ---

    /** Seçili açık yolları birleştirir (tek yol seçiliyse kapatır). Bir şey değiştiyse true. */
    fun join(): Boolean {
        val current = store.canvas.value ?: return false
        val result = V64VectorTools.join(current.strokes, store.selection - store.lockedIds()) ?: return false
        store.commit(result, useArea = false)
        store.select(store.selection.filterTo(HashSet()) { id -> result.any { it.id == id } })
        return true
    }
}
