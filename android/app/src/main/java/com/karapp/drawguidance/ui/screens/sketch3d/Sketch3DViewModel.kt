package com.karapp.drawguidance.ui.screens.sketch3d

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karapp.drawguidance.content.model3d.Brush3D
import com.karapp.drawguidance.content.model3d.Camera3
import com.karapp.drawguidance.content.model3d.Layer3
import com.karapp.drawguidance.content.model3d.Material
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.content.model3d.ModelEdit
import com.karapp.drawguidance.content.model3d.Part
import com.karapp.drawguidance.content.model3d.Pick3
import com.karapp.drawguidance.content.model3d.Plane3
import com.karapp.drawguidance.content.model3d.PlaneSnap
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.RenderOptions
import com.karapp.drawguidance.content.model3d.Renderer
import com.karapp.drawguidance.content.model3d.RenderStyle
import com.karapp.drawguidance.content.model3d.Sketch3Fill
import com.karapp.drawguidance.content.model3d.SceneSettings
import com.karapp.drawguidance.content.model3d.Stroke3
import com.karapp.drawguidance.content.model3d.V3
import com.karapp.drawguidance.content.model3d.View3
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.settings.Model3DPrefs
import com.karapp.drawguidance.ui.screens.model3d.Budget3D
import com.karapp.drawguidance.ui.screens.model3d.Image3DExporter
import com.karapp.drawguidance.ui.screens.model3d.ImageExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** v56 3B Çizim modları (alt mod çubuğu). */
enum class SketchMode { DRAW, PLANE, SELECT, ADD, VIEW }

/** Çiz modunun araçları. */
/** v59 C1.12 SMUDGE: çizgilerin rengini lekeler. */
enum class SketchTool { PEN, ERASER, FILL, PAINT, SMUDGE }

/** Seç modunda sürüklemenin yaptığı (Dönüştür panelinin kipleri). */
enum class SketchXform { MOVE, ROTATE, SCALE }

/** Kaydetme, çıkış ve bildirim olayları. */
sealed interface SketchEvent {
    data class Saved(val name: String) : SketchEvent
    data object Exit : SketchEvent
    data class Message(val text: String) : SketchEvent
    /** v56 aşama 13 dönen video kaydedildi ([uri] galeri ya da dosya; [file] paylaşım için). */
    data class VideoSaved(val uri: String?, val file: java.io.File, val mime: String) : SketchEvent
    /** v56 aşama 12 resim tuvale bırakıldı; ekran o tuvale geçer. */
    data class AddedToCanvas(val canvasId: String) : SketchEvent
    /** v58 B7.7 model dosyası (dokulu GLB) hazır; paylaşılır. */
    data class ModelExported(val file: java.io.File, val mime: String, val location: String? = null) : SketchEvent
}

/**
 * v56 3B Çizim ekranının ViewModel'i: eskiz ([Model3D]: çizgiler, cisimler, katmanlar, son düzlem), mod ve araç,
 * görünür çizim düzlemi ([Plane3]; hazır yönler, yüze/çizgi ucuna/kesişime yapıştırma, 15° döndürme), basınçlı çizgi,
 * silgi (çizgiyi değdiği yerden böler), seçim ve dönüştürme (taşı, döndür, ölçekle; Bitti tek geri alma adımı),
 * temel cisimler, katmanlar ve geri al/yinele. Kayıt D3 v2 olarak 3B Çizimlerim'e yazılır; çıktı resimdir.
 */
class Sketch3DViewModel(
    private val repository: Model3DRepository,
    private val textures: TextureRepository,
    private val modelId: String?,
    private val prefs: Model3DPrefs? = null,
    private val images: com.karapp.drawguidance.data.images.ImagesRepository? = null,
    private val initialName: String? = null,
    /** v59 son teslim: ana sayfadaki "Bırakıp kapattıkların" (3B çizimler `sk3:` önekiyle). */
    private val recent: com.karapp.drawguidance.data.settings.RecentCanvasStore? = null,
) : ViewModel(com.karapp.drawguidance.platform.safeScope()), Image3DExporter {

    private val _model = MutableStateFlow<Model3D?>(null)
    val model: StateFlow<Model3D?> = _model.asStateFlow()

    private val _mode = MutableStateFlow(SketchMode.DRAW)
    val mode: StateFlow<SketchMode> = _mode.asStateFlow()

    private val _tool = MutableStateFlow(SketchTool.PEN)
    val tool: StateFlow<SketchTool> = _tool.asStateFlow()

    private val _brush = MutableStateFlow(Brush3D.PEN)
    val brush: StateFlow<Brush3D> = _brush.asStateFlow()

    /** v58 B1 seçili fırça ön ayarı ve (kullanıcının değiştirdiği) ayarları; ön ayar başına hatırlanır. */
    private val _brushStyle = MutableStateFlow(com.karapp.drawguidance.content.model3d.BrushStyle3.preset(com.karapp.drawguidance.content.model3d.BrushStyle3.PEN))
    val brushStyle: StateFlow<com.karapp.drawguidance.content.model3d.BrushStyle3> = _brushStyle.asStateFlow()
    private val styles = HashMap<String, com.karapp.drawguidance.content.model3d.BrushStyle3>()

    private val _color = MutableStateFlow(0xFF263238.toInt())
    val color: StateFlow<Int> = _color.asStateFlow()

    /** Fırça kalınlığı (ekran pikseli; dünyaya kameranın ölçeğiyle çevrilir). */
    private val _size = MutableStateFlow(6f)
    val size: StateFlow<Float> = _size.asStateFlow()

    private val _opacity = MutableStateFlow(1f)
    val opacity: StateFlow<Float> = _opacity.asStateFlow()

    /** Silgi yarıçapı (dp). */
    private val _eraserSize = MutableStateFlow(20f)
    val eraserSize: StateFlow<Float> = _eraserSize.asStateFlow()

    private val _plane = MutableStateFlow(PlaneSnap.preset(PlaneSnap.Preset.FRONT, V3(0f, 0.5f, 0f)))
    val plane: StateFlow<Plane3> = _plane.asStateFlow()

    private val _selection = MutableStateFlow<Set<String>>(emptySet())
    val selection: StateFlow<Set<String>> = _selection.asStateFlow()

    private val _xform = MutableStateFlow(SketchXform.MOVE)
    val xform: StateFlow<SketchXform> = _xform.asStateFlow()

    /** Döndürme ekseni (0 X, 1 Y, 2 Z). */
    private val _axis = MutableStateFlow(1)
    val axis: StateFlow<Int> = _axis.asStateFlow()

    private val _activeLayer = MutableStateFlow(DEFAULT_LAYER)

    /** v58 B4.3 simetri (kapalı, X/Y/Z aynası, dörtlü, dairesel). */
    private val _symmetry = MutableStateFlow(com.karapp.drawguidance.content.model3d.Symmetry3())
    val symmetry: StateFlow<com.karapp.drawguidance.content.model3d.Symmetry3> = _symmetry.asStateFlow()

    /** v58 B4.4 yaslama (katman başına: kapalı, ızgara, izometrik); akış etkin katmanınkini gösterir. */
    private val assistByLayer = HashMap<String, Int>()
    private val _assist = MutableStateFlow(com.karapp.drawguidance.content.model3d.Assist3.OFF)
    val assist: StateFlow<Int> = _assist.asStateFlow()

    /** v58 B6.4 yüzeye çiz: açıkken her fırça cisimlerin (eğri) yüzeyine çizer; GENİŞ fırça her zaman yüzeye boyar. */
    private val _surfaceDraw = MutableStateFlow(false)
    val surfaceDraw: StateFlow<Boolean> = _surfaceDraw.asStateFlow()

    fun setSurfaceDraw(on: Boolean) { _surfaceDraw.value = on }

    /** v58 B6.3 yalnız bu katmanı göster (geçici; kaydedilmez). Seçilen katman etkin olur. */
    private val _solo = MutableStateFlow<String?>(null)
    val solo: StateFlow<String?> = _solo.asStateFlow()

    // ------------------------------------------------------------------------------------------ v58 B7 model boyama

    /** v58 B7.3 boyamada dokunma parçanın tamamını doldurur. */
    private val _paintFill = MutableStateFlow(false)
    val paintFill: StateFlow<Boolean> = _paintFill.asStateFlow()
    fun setPaintFill(on: Boolean) { _paintFill.value = on; if (on) _paintSmudge.value = false }

    /** v59 C1.12 modele boyamada leke: boyamak yerine dokudaki rengi sürükler. */
    private val _paintSmudge = MutableStateFlow(false)
    val paintSmudge: StateFlow<Boolean> = _paintSmudge.asStateFlow()
    fun setPaintSmudge(on: Boolean) { _paintSmudge.value = on; if (on) _paintFill.value = false }

    /** v58 B7.4 yalnız seçili parçaya boya (öndeki parçalar yok sayılır). */
    private val _paintSelected = MutableStateFlow(false)
    val paintSelected: StateFlow<Boolean> = _paintSelected.asStateFlow()
    fun setPaintSelected(on: Boolean) { _paintSelected.value = on }

    /** v58 B7.8 yeni boya dokusunun kenarı (512, 1024, 2048; cihaza göre en çok [Budget3D.paintMaxTexture]). */
    private val _paintSize = MutableStateFlow(com.karapp.drawguidance.content.model3d.UvPaint.DEFAULT_SIZE)
    val paintSize: StateFlow<Int> = _paintSize.asStateFlow()
    fun setPaintSize(size: Int) { _paintSize.value = size.coerceIn(256, com.karapp.drawguidance.ui.screens.model3d.Budget3D.paintMaxTexture) }

    private var paintSerial = 0

    /** Seçili tek parçanın sırası (yoksa null). */
    private fun selectedPartIndex(m: Model3D): Int? = _selection.value.mapNotNull { id -> m.parts.indexOfFirst { it.id == id }.takeIf { it >= 0 } }.singleOrNull()

    // ------------------------------------------------------------------------------------------ v59 C5 boya katmanları

    /** Arayüzdeki boya katmanı (kimliğe göre bütün parçalarda aynı ad, görünürlük ve örtücülük). */
    data class PaintLayerUi(val id: String, val name: String, val visible: Boolean, val opacity: Float)

    private val _pendingPaintLayers = MutableStateFlow<List<com.karapp.drawguidance.content.model3d.PaintLayer3>>(emptyList())
    /** Modeldeki ve yeni açılmış (henüz boyanmamış) boya katmanları, alttan üste. */
    val paintLayers: StateFlow<List<PaintLayerUi>> = combine(_model, _pendingPaintLayers) { m, pend ->
        val seen = LinkedHashMap<String, PaintLayerUi>()
        m?.parts?.forEach { p -> p.paintLayers.forEach { l -> seen.getOrPut(l.id) { PaintLayerUi(l.id, l.name, l.visible, l.opacity) } } }
        pend.forEach { l -> seen.getOrPut(l.id) { PaintLayerUi(l.id, l.name, l.visible, l.opacity) } }
        seen.values.toList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Boyanan katman (null: modelin kendi dokusu). */
    private val _paintLayer = MutableStateFlow<String?>(null)
    val paintLayer: StateFlow<String?> = _paintLayer.asStateFlow()
    /** Boyanan kanal ([PaintLayers3.CHANNEL_COLOR], pürüzlülük, metalik) ve gri kanalların değeri (0..1). */
    private val _paintChannel = MutableStateFlow(com.karapp.drawguidance.content.model3d.PaintLayers3.CHANNEL_COLOR)
    val paintChannel: StateFlow<Int> = _paintChannel.asStateFlow()
    private val _paintValue = MutableStateFlow(0.5f)
    val paintValue: StateFlow<Float> = _paintValue.asStateFlow()

    fun setPaintChannel(ch: Int) { _paintChannel.value = ch.coerceIn(0, 2) }
    fun setPaintValue(v: Float) { _paintValue.value = v.coerceIn(0f, 1f) }
    fun setPaintLayer(id: String?) { _paintLayer.value = id }

    fun addPaintLayer(): String {
        val id = "pl" + UUID.randomUUID().toString().take(6)
        val n = paintLayers.value.size + 1
        _pendingPaintLayers.value = _pendingPaintLayers.value + com.karapp.drawguidance.content.model3d.PaintLayer3(id, PAINT_LAYER_NAME.format(n))
        _paintLayer.value = id
        return id
    }

    private fun updatePaintLayer(id: String, op: (com.karapp.drawguidance.content.model3d.PaintLayer3) -> com.karapp.drawguidance.content.model3d.PaintLayer3) {
        _pendingPaintLayers.value = _pendingPaintLayers.value.map { if (it.id == id) op(it) else it }
        val m = _model.value ?: return
        if (m.parts.none { p -> p.paintLayers.any { it.id == id } }) return
        commit(m.copy(parts = m.parts.map { p -> if (p.paintLayers.none { it.id == id }) p else p.copy(paintLayers = p.paintLayers.map { if (it.id == id) op(it) else it }) }))
    }

    fun setPaintLayerVisible(id: String, on: Boolean) = updatePaintLayer(id) { it.copy(visible = on) }
    fun setPaintLayerOpacity(id: String, o: Float) = updatePaintLayer(id) { it.copy(opacity = o.coerceIn(0f, 1f)) }

    fun deletePaintLayer(id: String) {
        _pendingPaintLayers.value = _pendingPaintLayers.value.filterNot { it.id == id }
        if (_paintLayer.value == id) _paintLayer.value = null
        val m = _model.value ?: return
        if (m.parts.any { p -> p.paintLayers.any { it.id == id } }) commit(m.copy(parts = m.parts.map { p -> p.copy(paintLayers = p.paintLayers.filterNot { it.id == id }) }))
    }

    /** Katmanı modelin dokusuna indirir (katman silinir; renk, pürüzlülük ve metalik malzemeye geçer). */
    fun mergePaintLayer(id: String) {
        val m = _model.value ?: return
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val tex: (String) -> com.karapp.drawguidance.content.model3d.Texture? = { PL.cached(it) ?: texture(it) }
        val parts = m.parts.map { p ->
            val l = p.paintLayers.firstOrNull { it.id == id } ?: return@map p
            val flat = PL.flatten(p.copy(paintLayers = listOf(l)), tex)
            var mat = flat.material
            fun keep(cid: String?, name: String): String? {
                if (cid == null || !cid.startsWith(PL.COMP)) return cid
                val t = PL.cached(cid) ?: return null
                val nid = "${com.karapp.drawguidance.content.model3d.UvPaint.PREFIX}${m.id}.${p.id}.$name.${System.currentTimeMillis()}-${paintSerial++}"
                textures.putCached(nid, t)
                viewModelScope.launch(Dispatchers.IO) { runCatching { textures.saveImported(nid, p.name, t) } }
                return nid
            }
            mat = mat.copy(texture = keep(mat.texture, "c"), roughnessMap = keep(mat.roughnessMap, "r"), metallicMap = keep(mat.metallicMap, "m"))
            p.copy(material = mat, paintLayers = p.paintLayers.filterNot { it.id == id })
        }
        if (_paintLayer.value == id) _paintLayer.value = null
        commit(m.copy(parts = parts))
    }

    /** Boya sertliği (fırça ön ayarına göre). */
    private fun paintHardness(): Float = when (_brushStyle.value.preset) {
        com.karapp.drawguidance.content.model3d.BrushStyle3.WATERCOLOR, com.karapp.drawguidance.content.model3d.BrushStyle3.SPRAY -> 0.2f
        com.karapp.drawguidance.content.model3d.BrushStyle3.MARKER, com.karapp.drawguidance.content.model3d.BrushStyle3.INK -> 0.85f
        else -> 0.6f
    }

    /** Boyanan kanalın rengi: renk kanalında seçili renk, gri kanallarda değer. */
    private fun paintColor(): Int = if (_paintChannel.value == com.karapp.drawguidance.content.model3d.PaintLayers3.CHANNEL_COLOR) _color.value or (0xFF shl 24)
        else com.karapp.drawguidance.content.model3d.PaintLayers3.gray(_paintValue.value)

    /**
     * Boyamanın hedef dokusu (kopya): etkin katmanın kanalı (yoksa saydam doku) ya da modelin kendi dokusu (renk) veya
     * malzemenin pürüzlülük/metalik dokusu (yoksa malzemenin değeriyle düz doku).
     */
    private fun paintTarget(part: Part, size: Int): com.karapp.drawguidance.content.model3d.Texture {
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val ch = _paintChannel.value
        val layer = _paintLayer.value?.let { id -> part.paintLayers.firstOrNull { it.id == id } }
        val baseTex = part.material.texture?.let { textures.cached(it) }
        val w = baseTex?.w ?: size; val h = baseTex?.h ?: size
        if (_paintLayer.value != null) {
            val id = when (ch) { PL.CHANNEL_ROUGH -> layer?.rough; PL.CHANNEL_METAL -> layer?.metal; else -> layer?.color }
            val t = id?.let { textures.cached(it) }
            return if (t != null) com.karapp.drawguidance.content.model3d.Texture(t.w, t.h, t.px.copyOf()) else com.karapp.drawguidance.content.model3d.Texture(w, h, IntArray(w * h))
        }
        return when (ch) {
            PL.CHANNEL_ROUGH -> part.material.roughnessMap?.let { textures.cached(it) }?.let { com.karapp.drawguidance.content.model3d.Texture(it.w, it.h, it.px.copyOf()) }
                ?: com.karapp.drawguidance.content.model3d.Texture(w, h, IntArray(w * h) { PL.gray(1f - part.material.shine) })
            PL.CHANNEL_METAL -> part.material.metallicMap?.let { textures.cached(it) }?.let { com.karapp.drawguidance.content.model3d.Texture(it.w, it.h, it.px.copyOf()) }
                ?: com.karapp.drawguidance.content.model3d.Texture(w, h, IntArray(w * h) { PL.gray(if (part.material.kind == com.karapp.drawguidance.content.model3d.MaterialKind.METAL) 1f else 0f) })
            else -> com.karapp.drawguidance.content.model3d.UvPaint.baseTexture(part, baseTex, size)
        }
    }

    /** Boyanan dokuyu yeni kimlikle saklar ve parçaya bağlar (katmana ya da malzemeye). */
    private fun paintCommit(m: Model3D, part: Part, tex: com.karapp.drawguidance.content.model3d.Texture, visible: Boolean): Part {
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val id = "${com.karapp.drawguidance.content.model3d.UvPaint.PREFIX}${m.id}.${part.id}.${System.currentTimeMillis()}-${paintSerial++}"
        textures.putCached(id, tex)
        viewModelScope.launch(Dispatchers.IO) { runCatching { textures.saveImported(id, part.name, tex) } }
        val ch = _paintChannel.value
        val lid = _paintLayer.value
        if (lid != null) {
            val proto = part.paintLayers.firstOrNull { it.id == lid } ?: _pendingPaintLayers.value.firstOrNull { it.id == lid }
                ?: com.karapp.drawguidance.content.model3d.PaintLayer3(lid, PAINT_LAYER_NAME.format(paintLayers.value.size + 1))
            val l = when (ch) { PL.CHANNEL_ROUGH -> proto.copy(rough = id); PL.CHANNEL_METAL -> proto.copy(metal = id); else -> proto.copy(color = id) }
            val list = if (part.paintLayers.any { it.id == lid }) part.paintLayers.map { if (it.id == lid) l else it } else part.paintLayers + l
            return part.copy(paintLayers = list, visible = visible)
        }
        val mat = when (ch) {
            PL.CHANNEL_ROUGH -> part.material.copy(roughnessMap = id)
            PL.CHANNEL_METAL -> part.material.copy(metallicMap = id)
            else -> part.material.copy(texture = id)
        }
        return part.copy(material = mat, visible = visible)
    }

    /** Boyamaya hazırlanmış görünen model (doku koordinatsız parçalara otomatik yerleşim). */
    private fun paintPrepared(m: Model3D): Model3D {
        val UP = com.karapp.drawguidance.content.model3d.UvPaint
        val shown = m.visibleLayers(_solo.value)
        return shown.copy(parts = shown.parts.map { if (it.visible && !UP.hasUv(it)) UP.prepare(it) else it })
    }

    /**
     * v58 B7.3 ekran izini modelin yüzeyine boyar. v59 C5: etkin boya katmanına ve kanala (renk, pürüzlülük, metalik);
     * damga 3B yarıçapta komşu yüzlere kesintisiz geçer, adaların kenarı taşırılır. Doldurma açıksa dokunulan parça
     * tümüyle boyanır. Boyanan doku yeni kimlikle saklanır (geri alma geçmişle). Boyanan ilk parçanın kimliği.
     */
    fun paintStroke(xy: FloatArray, pressures: FloatArray? = null): String? {
        val m = _model.value ?: return null
        val view = currentView() ?: return null
        if (m.layerLocked(_activeLayer.value)) { message(MSG_LAYER_LOCKED); return null }
        val UP = com.karapp.drawguidance.content.model3d.UvPaint
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val prepared = paintPrepared(m)
        val only = if (_paintSelected.value) selectedPartIndex(m) else null
        val size = _paintSize.value
        fun texOf(i: Int) = prepared.parts[i].material.texture?.let { textures.cached(it) }
        val radius = (_size.value * (pressures?.average()?.toFloat()?.coerceIn(0.2f, 1f) ?: 1f)).coerceAtLeast(2f)
        val dabs = UP.dabs(prepared, view, xy, radius, { i -> texOf(i)?.let { it.w to it.h } ?: (size to size) }, only)
        if (dabs.isEmpty()) return null
        val opacity = min(_opacity.value, _brushStyle.value.maxOpacity)
        val hardness = paintHardness()
        val color = paintColor()
        val parts = m.parts.toMutableList()
        var first: String? = null
        for ((pi, list) in dabs.groupBy { it.part }) {
            val part = prepared.parts[pi]
            val tex = paintTarget(part, size)
            when {
                _paintFill.value -> java.util.Arrays.fill(tex.px, color)
                _paintSmudge.value -> com.karapp.drawguidance.content.model3d.Smudge3.texture(tex, list.map { Triple(it.u, it.v, it.radius) }, opacity, hardness)
                else -> {
                    val masks = HashMap<Int, BooleanArray>()
                    for (d in list) {
                        val p = d.point
                        if (p == null || PL.stampWorld(part, tex, p, d.worldRadius, color, opacity, hardness, masks) == 0) PL.stampLayer(tex, d.u, d.v, d.radius, color, opacity, hardness)
                    }
                    // Kenar taşırma: süzgeçte dikiş görünmesin
                    PL.dilate(tex, PL.coverage(part.mesh, tex.w, tex.h), 2)
                }
            }
            parts[pi] = paintCommit(m, part, tex, m.parts[pi].visible)
            if (first == null) first = part.id
        }
        _pendingPaintLayers.value = _pendingPaintLayers.value.filterNot { pl -> parts.any { p -> p.paintLayers.any { it.id == pl.id } } }
        commit(m.copy(parts = parts))
        return first
    }

    // ------------------------------------------------------------------------------------------ v59 C5 2B doku görünümü

    /** "2B dokuyu göster": parçanın açık doku görünümü (üstüne boyanabilir) ve modelin küçük canlı görünümü. */
    private val _uvView = MutableStateFlow(false)
    val uvView: StateFlow<Boolean> = _uvView.asStateFlow()
    fun setUvView(on: Boolean) { _uvView.value = on }

    /** Doku görünümündeki parça: seçili parça, yoksa görünen ilk parça. */
    fun uvTargetPart(): Int? {
        val m = _model.value ?: return null
        return selectedPartIndex(m) ?: m.parts.indexOfFirst { it.visible && it.mesh.faceCount > 0 }.takeIf { it >= 0 }
    }

    /** Doku görünümünde gösterilecek doku (boyanan kanal; katman varsa katmanların birleşimi) ve doku koordinatları. */
    fun uvPreview(): Pair<com.karapp.drawguidance.content.model3d.Texture?, Part>? {
        val m = _model.value ?: return null
        val i = uvTargetPart() ?: return null
        val part = paintPrepared(m).parts[i]
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val flat = PL.flatten(part, { PL.cached(it) ?: texture(it) })
        val id = when (_paintChannel.value) { PL.CHANNEL_ROUGH -> flat.material.roughnessMap; PL.CHANNEL_METAL -> flat.material.metallicMap; else -> flat.material.texture }
        return (id?.let { PL.cached(it) ?: texture(it) }) to part
    }

    /** Doku görünümünde boyama: [uv] (u, v) çiftleri 0..1; yarıçap doku pikseli. */
    fun paintUv(uv: FloatArray, radiusTexels: Float): Boolean {
        val m = _model.value ?: return false
        if (m.layerLocked(_activeLayer.value)) { message(MSG_LAYER_LOCKED); return false }
        val i = uvTargetPart() ?: return false
        if (uv.size < 2) return false
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val part = paintPrepared(m).parts[i]
        val tex = paintTarget(part, _paintSize.value)
        val cov = PL.coverage(part.mesh, tex.w, tex.h)
        val opacity = min(_opacity.value, _brushStyle.value.maxOpacity)
        val color = paintColor()
        if (_paintFill.value) java.util.Arrays.fill(tex.px, color)
        else {
            val step = (radiusTexels / 3f).coerceAtLeast(0.5f) / max(tex.w, tex.h)
            for (k in 0 until uv.size / 2) {
                if (k > 0) {
                    val du = uv[2 * k] - uv[2 * k - 2]; val dv = uv[2 * k + 1] - uv[2 * k - 1]
                    val n = (kotlin.math.hypot(du, dv) / step).toInt().coerceIn(0, 400)
                    for (q in 1..n) PL.stampLayer(tex, uv[2 * k - 2] + du * q / (n + 1), uv[2 * k - 1] + dv * q / (n + 1), radiusTexels, color, opacity, paintHardness(), cov)
                }
                PL.stampLayer(tex, uv[2 * k], uv[2 * k + 1], radiusTexels, color, opacity, paintHardness(), cov)
            }
            PL.dilate(tex, cov, 2)
        }
        val parts = m.parts.toMutableList()
        parts[i] = paintCommit(m, part, tex, m.parts[i].visible)
        commit(m.copy(parts = parts))
        return true
    }

    /** Modelin küçük canlı görünümü (doku görünümü açıkken; [side] piksel). */
    fun miniPreview(side: Int): IntArray? {
        val m = _model.value ?: return null
        val shown = m.visibleLayers(_solo.value)
        val v = View3.fit(shown, shown.camera, side, side, 0.1f)
        return runCatching { Renderer.render(shown, v, RenderOptions(textures = ::texture, supersample = 1, shadow = false, ground = false, style = _style.value)).color }.getOrNull()
    }

    // ------------------------------------------------------------------------------------------ v59 C5 fotoğraf yansıtma

    /**
     * Fotoğrafı kameradan modelin üstüne yansıtır: seçili parçaya (yoksa görünen bütün parçalara), boyanan katmanın renk
     * kanalına ya da modelin dokusuna. Yalnız görünen yerler boyanır. Boyanan parça sayısı.
     */
    fun projectPhoto(photo: com.karapp.drawguidance.content.model3d.Texture, place: com.karapp.drawguidance.content.model3d.PaintLayers3.Placement): Int {
        val m = _model.value ?: return 0
        val view = currentView() ?: return 0
        if (m.layerLocked(_activeLayer.value)) { message(MSG_LAYER_LOCKED); return 0 }
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val prepared = paintPrepared(m)
        val frame = Renderer.render(prepared, View3(view.camera, view.width, view.height, view.scale, view.centerX, view.centerY),
            RenderOptions(textures = ::texture, supersample = 1, ground = false, shadow = false))
        val targets = selectedPartIndex(m)?.let { listOf(it) } ?: prepared.parts.indices.filter { prepared.parts[it].visible && prepared.parts[it].mesh.faceCount > 0 }
        val ch = _paintChannel.value
        _paintChannel.value = PL.CHANNEL_COLOR
        val parts = m.parts.toMutableList()
        var n = 0
        for (i in targets) {
            val part = prepared.parts[i]
            val tex = paintTarget(part, _paintSize.value)
            if (PL.project(prepared, view, frame, i, tex, photo, place) == 0) continue
            PL.dilate(tex, PL.coverage(part.mesh, tex.w, tex.h), 2)
            parts[i] = paintCommit(m, part, tex, m.parts[i].visible)
            n++
        }
        _paintChannel.value = ch
        if (n > 0) commit(m.copy(parts = parts)) else message(MSG_PROJECT_NONE)
        return n
    }

    // ------------------------------------------------------------------------------------------ v59 C5 doku ayarları

    /**
     * Doku ayarları (ton/doygunluk/açıklık, renk dengesi, eğri): seçili parçanın (yoksa dokulu bütün parçaların) renk
     * dokusuna; boya katmanı seçiliyse katmanın renk dokusuna. Değişen parça sayısı.
     */
    fun adjustTexture(adj: com.karapp.drawguidance.content.model3d.PaintLayers3.Adjust): Int {
        val m = _model.value ?: return 0
        if (adj.isIdentity) return 0
        val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
        val sel = selectedPartIndex(m)
        val lid = _paintLayer.value
        val parts = m.parts.toMutableList()
        var n = 0
        for ((i, p) in m.parts.withIndex()) {
            if (sel != null && i != sel) continue
            val src = if (lid != null) p.paintLayers.firstOrNull { it.id == lid }?.color else p.material.texture
            val t = src?.let { textures.cached(it) } ?: continue
            val out = PL.adjust(t, adj)
            val id = "${com.karapp.drawguidance.content.model3d.UvPaint.PREFIX}${m.id}.${p.id}.adj.${System.currentTimeMillis()}-${paintSerial++}"
            textures.putCached(id, out)
            viewModelScope.launch(Dispatchers.IO) { runCatching { textures.saveImported(id, p.name, out) } }
            parts[i] = if (lid != null) p.copy(paintLayers = p.paintLayers.map { if (it.id == lid) it.copy(color = id) else it }) else p.copy(material = p.material.copy(texture = id))
            n++
        }
        if (n > 0) commit(m.copy(parts = parts))
        return n
    }

    // ------------------------------------------------------------------------------------------ v59 gömülü örnek modeller

    /**
     * v59 madde 6: örnek modeller uygulamaya gömülü ([com.karapp.drawguidance.content.model3d.Catalog3D]; dosya ya da
     * sunucu gerekmez). Seçilen modelin parçaları etkin katmana, çizim düzleminin merkezine ve zemine oturtulur; tek geri
     * alma adımıdır ve eklenenler seçili kalır.
     */
    fun importCatalogModel(id: String) {
        val m = _model.value ?: return
        if (!layerWritable()) return
        val item = com.karapp.drawguidance.content.model3d.Catalog3D.byId(id) ?: return
        val src = item.build()
        val layer = _activeLayer.value
        val at = _plane.value.origin
        val placed = com.karapp.drawguidance.content.model3d.SampleModels3.place(src.parts, V3(at.x, 0f, at.z), { UUID.randomUUID().toString() }, layer)
        if (placed.isEmpty()) return
        commit(m.copy(parts = m.parts + placed))
        _selection.value = placed.mapTo(LinkedHashSet()) { it.id }
        _mode.value = SketchMode.SELECT
    }

    /** Bir modelin bütün doku kimlikleri (malzeme, yüz malzemeleri, dokular ve boya katmanları). */
    private fun textureIds(m: Model3D): Set<String> = m.parts.flatMap { p ->
        val mats = listOf(p.material) + p.faceMaterials.values
        mats.flatMap { listOfNotNull(it.texture, it.roughnessMap, it.metallicMap, it.normalMap, it.aoMap) } +
            p.paintLayers.flatMap { listOfNotNull(it.color, it.rough, it.metal) }
    }.toSet()

    /**
     * v58 B7.1 model içe aktarma: GLB/glTF ya da OBJ (seçilen MTL ve doku dosyalarıyla). Parçalar etkin katmana eklenir;
     * dokular saklanır. Hata anlaşılır iletiyle bildirilir.
     */
    fun importModel(files: Map<String, ByteArray>, maxTriangles: Int = 20_000) {
        viewModelScope.launch {
            val r = runCatching {
                withContext(Dispatchers.Default) {
                    val objName = files.keys.firstOrNull { it.lowercase().endsWith(".obj") }
                    val glbName = files.keys.firstOrNull { it.lowercase().endsWith(".glb") || it.lowercase().endsWith(".gltf") }
                    // v59 C5 Android'de USDZ (USDA içerikli)
                    val usdzName = files.keys.firstOrNull { it.lowercase().endsWith(".usdz") }
                    val (name, glb) = when {
                        usdzName != null -> usdzName to com.karapp.drawguidance.content.model3d.UsdzImport3.toGlb(files.getValue(usdzName))
                        objName != null -> objName to com.karapp.drawguidance.content.model3d.ObjImport.toGlb(files.getValue(objName).toString(Charsets.UTF_8), files - objName)
                        glbName != null -> glbName to files.getValue(glbName)
                        else -> files.entries.firstOrNull()?.let { (n, b) -> n to b } ?: error(MSG_IMPORT_NONE)
                    }
                    repository.importGlb(glb, name.substringBeforeLast('.'), maxTriangles)
                }
            }
            r.onSuccess { imp ->
                val m = _model.value ?: return@onSuccess
                val layer = _activeLayer.value
                val added = imp.model.parts.map { it.copy(id = UUID.randomUUID().toString(), layer = layer) }
                commit(m.copy(parts = m.parts + added))
                _selection.value = added.mapTo(LinkedHashSet()) { it.id }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                message(com.karapp.drawguidance.i18n.I18n.trf(MSG_IMPORT_FAILED, com.karapp.drawguidance.i18n.I18n.tr(e.message ?: e.javaClass.simpleName)))
            }
        }
    }

    /**
     * v59 C5 dokulu OBJ (ZIP: model.obj, model.mtl ve textures klasöründe PNG dokular) ya da USDZ dışa aktarma (görünen katmanlar; boya
     * katmanları düz dokulara indirilir).
     */
    fun exportTextured(usdz: Boolean, outDir: java.io.File) {
        val m0 = _model.value ?: return
        val m = m0.visibleLayers()
        viewModelScope.launch {
            runCatching {
                textures.preload(textureIds(m))
                val tex: (String) -> com.karapp.drawguidance.content.model3d.Texture? = { com.karapp.drawguidance.content.model3d.PaintLayers3.cached(it) ?: textures.cached(it) }
                val bytes = withContext(Dispatchers.Default) {
                    if (usdz) com.karapp.drawguidance.content.model3d.ModelExport3.usdz(m, tex)
                    else java.io.ByteArrayOutputStream().also { bo ->
                        java.util.zip.ZipOutputStream(bo).use { z ->
                            for ((name, data) in com.karapp.drawguidance.content.model3d.ModelExport3.obj(m, tex)) {
                                z.putNextEntry(java.util.zip.ZipEntry(name)); z.write(data); z.closeEntry()
                            }
                        }
                    }.toByteArray()
                }
                val safe = m0.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "").ifBlank { "3d" }.take(40)
                outDir.mkdirs()
                java.io.File(outDir, "$safe.${if (usdz) "usdz" else "zip"}").also { withContext(Dispatchers.IO) { it.writeBytes(bytes) } }
            }.onSuccess { _events.emit(SketchEvent.ModelExported(it, if (usdz) "model/vnd.usdz+zip" else "application/zip", keepModel(m0, it, if (usdz) "model/vnd.usdz+zip" else "application/zip"))) }
                .onFailure { message(com.karapp.drawguidance.i18n.I18n.trf(MSG_EXPORT_FAILED, it.message ?: it.javaClass.simpleName)) }
        }
    }

    /** v66 dışa aktarılan model kayıt yerine de yazılır ve Kaydedilenler'de görünür; gösterilen konum (yazılamazsa null: paylaşım yine açılır). */
    private suspend fun keepModel(m: com.karapp.drawguidance.content.model3d.Model3D, file: java.io.File, mime: String): String? =
        runCatching {
            val target = org.koin.core.context.GlobalContext.getOrNull()?.getOrNull<com.karapp.drawguidance.data.settings.ExportSettingsStore>()?.lastTarget()
            images?.saveVideo(file, m.name, "model3d:${m.id}", mime, 0, 0, target ?: com.karapp.drawguidance.data.images.SaveTarget.Default)?.location
        }.getOrNull()

    /** v58 B7.7 dokulu GLB dışa aktarma (görünen katmanlar; dokular PNG olarak gömülür). */
    fun exportGlb(outDir: java.io.File) {
        val m0 = _model.value ?: return
        val m = m0.visibleLayers()
        viewModelScope.launch {
            runCatching {
                textures.preload(textureIds(m))
                val bytes = withContext(Dispatchers.Default) {
                    com.karapp.drawguidance.content.model3d.Gltf3.write(m, com.karapp.drawguidance.content.model3d.GltfWriteOptions(embedTextures = true, textures = textures::cached))
                }
                val safe = m0.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "").ifBlank { "3d" }.take(40)
                outDir.mkdirs()
                java.io.File(outDir, "$safe.glb").also { withContext(Dispatchers.IO) { it.writeBytes(bytes) } }
            }.onSuccess { _events.emit(SketchEvent.ModelExported(it, com.karapp.drawguidance.content.model3d.Gltf3.MIME, keepModel(m0, it, com.karapp.drawguidance.content.model3d.Gltf3.MIME))) }
                .onFailure { message(com.karapp.drawguidance.i18n.I18n.trf(MSG_EXPORT_FAILED, it.message ?: it.javaClass.simpleName)) }
        }
    }

    fun toggleSolo(id: String) {
        _solo.value = if (_solo.value == id) null else id
        if (_solo.value != null) setActiveLayer(id)
    }
    val activeLayer: StateFlow<String> = _activeLayer.asStateFlow()

    /** Parmakla çiz (kalemsiz cihazlar); kalem görülünce kapanır. Açıkken tek parmak çizer, iki parmak döndürür. */
    private val _fingerDraw = MutableStateFlow(true)
    val fingerDraw: StateFlow<Boolean> = _fingerDraw.asStateFlow()
    private var fingerDrawTouched = false

    private val _dirty = MutableStateFlow(false)
    val dirty: StateFlow<Boolean> = _dirty.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _events = MutableSharedFlow<SketchEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SketchEvent> = _events

    /** v56 aşama 12 görünüm stili ([RenderStyle]: yumuşak, toon, sadece çizgi). Kayda girmez. */
    private val _style = MutableStateFlow(RenderStyle.SOFT)
    val style: StateFlow<Int> = _style.asStateFlow()

    /** v56 aşama 13 video dışa aktarma ilerlemesi (0..1; null: çalışmıyor). */
    private val _videoProgress = MutableStateFlow<Float?>(null)
    val videoProgress: StateFlow<Float?> = _videoProgress.asStateFlow()

    /** Doku yüklenince sahne yeniden çizilsin diye artar. */
    private val _renderTick = MutableStateFlow(0)
    val renderTick: StateFlow<Int> = _renderTick.asStateFlow()

    // ------------------------------------------------------------------------------------------ çizici tercihleri

    val gpu: StateFlow<Boolean> = if (prefs == null) MutableStateFlow(false) else
        combine(prefs.gpu, prefs.available) { on, ok -> on && ok == true }.stateIn(viewModelScope, SharingStarted.Eagerly, prefs.gpu.value && prefs.available.value == true)
    val quality: StateFlow<Int> = prefs?.quality ?: MutableStateFlow(Model3DPrefs.QUALITY_BALANCED)

    fun gpuFailed(reason: String) { prefs?.gpuFailed(reason); message(GPU_FALLBACK) }
    fun gpuName(name: String) = prefs?.gpuInfo(name)

    private val undo = ArrayDeque<Model3D>()
    private val redo = ArrayDeque<Model3D>()
    private var liveBase: Model3D? = null

    init {
        prefs?.probe()
        viewModelScope.launch {
            val loaded = modelId?.let { repository.load(it) }
            val base = loaded ?: Model3D(
                id = modelId ?: UUID.randomUUID().toString(),
                name = initialName ?: DEFAULT_NAME,
                parts = emptyList(),
                camera = Camera3(yaw = 20f, pitch = 16f, target = V3(0f, 0.5f, 0f)),
            )
            // v56 K9: ana sayfadaki "3B çizim oluştur" penceresinin ayarları (arka plan, düzlem, biçim)
            val setup = if (loaded == null) com.karapp.drawguidance.content.model3d.Sketch3Setup.take() else null
            val m = withLayers(applySetup(base, setup))
            textures.preload(textureIds(m))
            _model.value = m
            m.plane?.let { _plane.value = it }
            // İlk kilitsiz katman etkin
            setActiveLayer((m.layers.firstOrNull { !it.locked } ?: m.layers.first()).id)
            if (loaded == null) _dirty.value = true
            recent?.opened(recentKey(m.id))
        }
    }

    /**
     * v59 son teslim: ekrandan çıkarken (ya da uygulama arka plana geçince) otomatik kayıt. İçinde çizim olan çizim
     * kaydedilir ve ana sayfadaki "Bırakıp kapattıkların"a girer; boş çizim kaydedilmez ve listeden çıkar. Dışa
     * aktarılan resim, video ve tuvaller bu listeye girmez (yalnız 3B çizimin kendisi). [exit] true ise kayıttan sonra
     * ekran kapanır.
     */
    fun autosave(exit: Boolean = false) {
        val m = _model.value
        if (m == null) { if (exit) viewModelScope.launch { _events.emit(SketchEvent.Exit) }; return }
        val empty = m.parts.isEmpty() && m.strokes.isEmpty()
        val key = recentKey(m.id)
        // Çıkışta ViewModel kapanacağından kayıt uygulama kapsamında sürer (yarıda kesilmez)
        val job = AUTOSAVE_SCOPE.launch {
            if (!empty && _dirty.value) { repository.save(m); _dirty.value = false }
            if (empty) recent?.remove(key) else recent?.closed(key)
        }
        if (exit) viewModelScope.launch { job.join(); _events.emit(SketchEvent.Exit) }
    }

    private fun applySetup(base: Model3D, setup: com.karapp.drawguidance.content.model3d.Sketch3Setup?): Model3D {
        if (setup == null) return base.copy(scene = base.scene.copy(background = com.karapp.drawguidance.content.model3d.Sketch3Setup.PAPER))
        _style.value = setup.style
        return base.copy(scene = base.scene.copy(background = setup.background), plane = PlaneSnap.preset(setup.plane, V3(0f, 0.5f, 0f)))
    }

    /**
     * v59 C7 örnek çizimi ("Büyü köşesi") yeni, kaydedilmemiş bir çizim olarak açar: kendi kimliği olur (kaydedince
     * kullanıcının çizimi olarak 3B Çizimlerim'e girer), adı ve katman adları uygulama dilinde. Geri alma geçmişi,
     * seçim ve tek katman sıfırlanır.
     */
    fun openExample(saveFirst: Boolean = false) {
        val current = _model.value
        if (saveFirst && current != null) {
            viewModelScope.launch {
                repository.save(current)
                _events.emit(SketchEvent.Saved(current.name))
                openExample()
            }
            return
        }
        val ex = repository.exampleModel()
        val m = ex.copy(id = UUID.randomUUID().toString())
        undo.clear(); redo.clear(); refreshFlags()
        liveBase = null
        _selection.value = emptySet()
        _solo.value = null
        _style.value = RenderStyle.SOFT
        _model.value = m
        m.plane?.let { _plane.value = it }
        setActiveLayer((m.layers.firstOrNull { !it.locked } ?: m.layers.first()).id)
        _dirty.value = true
    }

    /** Katmanı olmayan (eski) çizime ilk katman eklenir. */
    private fun withLayers(m: Model3D): Model3D =
        if (m.layers.isNotEmpty()) m else m.copy(layers = listOf(Layer3(DEFAULT_LAYER, LAYER_NAME.format(1))))

    // ------------------------------------------------------------------------------------------ dokular

    fun texture(id: String) = textures.cached(id) ?: run {
        val first = synchronized(loading) { loading.add(id) }
        if (first) viewModelScope.launch {
            textures.texture(id)?.let { _renderTick.value++ }
            synchronized(loading) { loading.remove(id) }
        }
        null
    }
    private val loading = HashSet<String>()

    // ------------------------------------------------------------------------------------------ geçmiş

    private fun commit(next: Model3D) {
        val current = _model.value ?: return
        if (next === current) return
        if (liveBase == null && next != current) pushUndo(current)
        _model.value = next
        _dirty.value = true
    }

    private fun pushUndo(m: Model3D) {
        undo.addLast(m)
        while (undo.size > com.karapp.drawguidance.platform.DeviceCaps.historyLimit(MAX_HISTORY)) undo.removeFirst()
        redo.clear()
        refreshFlags()
    }

    fun beginLive() { if (liveBase == null) liveBase = _model.value }

    fun endLive() {
        val base = liveBase ?: return
        liveBase = null
        val now = _model.value ?: return
        if (now !== base && now.copy(camera = base.camera) != base) pushUndo(base)
    }

    fun undo() {
        val current = _model.value ?: return
        val prev = undo.removeLastOrNull() ?: return
        redo.addLast(current)
        _model.value = prev.copy(camera = current.camera)
        _dirty.value = true
        cleanSelection()
        refreshFlags()
    }

    fun redo() {
        val current = _model.value ?: return
        val next = redo.removeLastOrNull() ?: return
        undo.addLast(current)
        _model.value = next.copy(camera = current.camera)
        _dirty.value = true
        cleanSelection()
        refreshFlags()
    }

    private fun refreshFlags() { _canUndo.value = undo.isNotEmpty(); _canRedo.value = redo.isNotEmpty() }

    private fun cleanSelection() {
        val m = _model.value ?: return
        val ids = m.strokes.map { it.id }.toSet() + m.parts.map { it.id }
        _selection.value = _selection.value.filter { it in ids }.toSet()
    }

    // ------------------------------------------------------------------------------------------ mod ve araç

    fun setMode(m: SketchMode) {
        if (_mode.value == SketchMode.SELECT && m != SketchMode.SELECT) _selection.value = emptySet()
        _mode.value = m
    }
    fun setTool(t: SketchTool) { _tool.value = t; _mode.value = SketchMode.DRAW }
    fun setStyle(st: Int) { _style.value = st.coerceIn(RenderStyle.SOFT, RenderStyle.LINES) }
    fun setBrush(b: Brush3D) = setPreset(com.karapp.drawguidance.content.model3d.BrushStyle3.forBrush(b).preset)

    fun styleOf(preset: String): com.karapp.drawguidance.content.model3d.BrushStyle3 = styles.getOrPut(preset) {
        com.karapp.drawguidance.content.model3d.BrushStyle3.decode(prefs?.brushStyle(preset))?.takeIf { it.preset == preset }
            ?: com.karapp.drawguidance.content.model3d.BrushStyle3.preset(preset)
    }

    /** v59 C1.11 kişisel fırça: kimlik, ad ve ayarlar. */
    data class PersonalBrush(val id: String, val name: String, val style: com.karapp.drawguidance.content.model3d.BrushStyle3)

    private val _personal = MutableStateFlow(loadPersonal())
    val personal: StateFlow<List<PersonalBrush>> = _personal.asStateFlow()
    private val _personalId = MutableStateFlow<String?>(null)
    /** Seçili kişisel fırça (yoksa null: ön ayar). */
    val personalId: StateFlow<String?> = _personalId.asStateFlow()

    private fun loadPersonal(): List<PersonalBrush> = prefs?.personalBrushes().orEmpty().mapNotNull { (id, name, enc) ->
        com.karapp.drawguidance.content.model3d.BrushStyle3.decode(enc)?.let { PersonalBrush(id, name, it) }
    }

    private fun savePersonal(list: List<PersonalBrush>) {
        _personal.value = list
        prefs?.setPersonalBrushes(list.map { Triple(it.id, it.name, it.style.encode()) })
    }

    /** Geçerli fırça ayarlarını [name] adıyla kişisel kütüphaneye kaydeder ve seçer. */
    fun savePersonalBrush(name: String): String {
        val id = "u" + UUID.randomUUID().toString().take(8)
        savePersonal(_personal.value + PersonalBrush(id, name.trim().ifEmpty { id }, _brushStyle.value))
        _personalId.value = id
        return id
    }

    fun setPersonal(id: String) {
        val b = _personal.value.firstOrNull { it.id == id } ?: return
        _brushStyle.value = b.style
        _brush.value = b.style.base
        _personalId.value = id
        _tool.value = SketchTool.PEN; _mode.value = SketchMode.DRAW
    }

    fun deletePersonal(id: String) {
        savePersonal(_personal.value.filterNot { it.id == id })
        if (_personalId.value == id) { _personalId.value = null; setPreset(_brushStyle.value.preset) }
    }

    /** v58 B1.13 ön ayar seçimi (temel fırça da değişir). */
    fun setPreset(preset: String) {
        _personalId.value = null
        val s = styleOf(preset)
        _brushStyle.value = s
        _brush.value = s.base
        _tool.value = SketchTool.PEN; _mode.value = SketchMode.DRAW
    }

    /** v58 B1.14 fırça ayarı değişikliği (ön ayar başına saklanır). */
    fun updateBrushStyle(change: (com.karapp.drawguidance.content.model3d.BrushStyle3) -> com.karapp.drawguidance.content.model3d.BrushStyle3) {
        val s = change(_brushStyle.value).copy(preset = _brushStyle.value.preset, base = _brushStyle.value.base)
        _brushStyle.value = s
        // v59 C1.11 kişisel fırça seçiliyse onun ayarı değişir
        val pid = _personalId.value
        if (pid != null) { savePersonal(_personal.value.map { if (it.id == pid) it.copy(style = s) else it }); return }
        styles[s.preset] = s
        prefs?.setBrushStyle(s.preset, s.encode())
    }

    /** "Sıfırla": ön ayarın kendi değerleri. */
    fun resetBrushStyle() {
        val d = com.karapp.drawguidance.content.model3d.BrushStyle3.preset(_brushStyle.value.preset)
        styles[d.preset] = d
        _brushStyle.value = d
        prefs?.setBrushStyle(d.preset, null)
    }
    fun setColor(c: Int) { _color.value = c }
    fun setSize(px: Float) { _size.value = px.coerceIn(1f, 80f) }
    fun setOpacity(v: Float) { _opacity.value = v.coerceIn(0.05f, 1f) }
    fun setEraserSize(dp: Float) { _eraserSize.value = dp.coerceIn(6f, 60f) }
    fun setXform(x: SketchXform) { _xform.value = x }
    fun setAxis(a: Int) { _axis.value = a.coerceIn(0, 2) }

    fun setFingerDraw(v: Boolean) { _fingerDraw.value = v; fingerDrawTouched = true }

    /** Kalem görüldü: kullanıcı elle seçmediyse parmak çizimi kapanır (avuç çizimi bozmaz). */
    fun stylusSeen() { if (!fingerDrawTouched && _fingerDraw.value) _fingerDraw.value = false }

    // ------------------------------------------------------------------------------------------ görünüm

    @Volatile private var viewW = 0
    @Volatile private var viewH = 0

    fun setViewport(w: Int, h: Int) { viewW = w; viewH = h }

    fun currentView(): View3? {
        val m = _model.value ?: return null
        if (viewW <= 0 || viewH <= 0) return null
        return View3.editor(m.camera, viewW, viewH)
    }

    fun camera(): Camera3 = _model.value?.camera ?: Camera3()

    private fun setCamera(c: Camera3) {
        val m = _model.value ?: return
        _model.value = m.copy(camera = c)
        _dirty.value = true
    }

    fun orbit(dYaw: Float, dPitch: Float) {
        val c = camera()
        setCamera(c.copy(yaw = ((c.yaw + dYaw) % 360f + 360f) % 360f, pitch = (c.pitch + dPitch).coerceIn(-89f, 89f)))
    }

    fun zoom(factor: Float) { val c = camera(); setCamera(c.copy(zoom = (c.zoom * factor).coerceIn(0.1f, 30f))) }

    fun pan(dx: Float, dy: Float) {
        val view = currentView() ?: return
        val c = camera()
        setCamera(c.copy(target = c.target + view.screenDelta(-dx, -dy)))
    }

    fun setPerspective(p: Float) = setCamera(camera().copy(persp = p.coerceIn(0f, 1f)))

    /** Hazır açılar: 0 izometrik, 1 ön, 2 yan, 3 üst. */
    fun presetView(kind: Int) {
        val m = _model.value ?: return
        val center = bounds(m)?.center ?: _plane.value.origin
        val c = camera()
        setCamera(
            when (kind) {
                1 -> c.copy(yaw = 0f, pitch = 0f, target = center)
                2 -> c.copy(yaw = 90f, pitch = 0f, target = center)
                3 -> c.copy(yaw = 0f, pitch = 89f, target = center)
                else -> c.copy(yaw = 35f, pitch = 24f, target = center)
            },
        )
    }

    fun fitView() {
        val m = _model.value ?: return
        val b = bounds(m) ?: return
        val r = b.radius.coerceAtLeast(0.2f)
        setCamera(camera().copy(target = b.center, zoom = (View3.REFERENCE_EXTENT / (r * 1.15f)).coerceIn(0.1f, 30f)))
    }

    private fun bounds(m: Model3D): com.karapp.drawguidance.content.model3d.Box3? {
        var box = ModelEdit.modelBounds(m.copy(strokes = emptyList()))
        for (s in m.strokes) for (i in 0 until s.count) {
            val p = V3(s.points[3 * i], s.points[3 * i + 1], s.points[3 * i + 2])
            val b = com.karapp.drawguidance.content.model3d.Box3(p, p)
            box = box?.union(b) ?: b
        }
        return box
    }

    /** Bir ekran pikselinin düzlemin merkezindeki dünya boyu. */
    fun pixelToWorld(): Float {
        val view = currentView() ?: return 0.01f
        val s = view.project(_plane.value.origin)
        val k = if (s[3] > 0f) s[3] else 1f
        return 1f / (view.scale * k)
    }

    fun setScene(scene: SceneSettings) { val m = _model.value ?: return; commit(m.copy(scene = scene)) }

    // ------------------------------------------------------------------------------------------ v58 B6.1 ışık stüdyosu

    private fun scene(): SceneSettings? = _model.value?.scene

    /** Hazır ortam (gün ışığı, gün batımı, gece, stüdyo, bulutlu, iç mekân). */
    /** v59 C4 model ızgaralı (dolu) zeminde durur; zemin açılır. */
    fun setFloorGrid(on: Boolean) { val s = scene() ?: return; setScene(s.copy(floorGrid = on, ground = if (on) true else s.ground)) }

    fun applyLightPreset(id: String) { val s = scene() ?: return; setScene(com.karapp.drawguidance.content.model3d.Lighting3.apply(s, id)) }

    /** [index] 0 ana ışık (gölgeyi düşüren), 1..3 ek ışıklar. */
    fun light(index: Int): com.karapp.drawguidance.content.model3d.Light? {
        val s = scene() ?: return null
        return if (index == 0) s.light else s.lights.getOrNull(index - 1)
    }

    fun updateLight(index: Int, op: (com.karapp.drawguidance.content.model3d.Light) -> com.karapp.drawguidance.content.model3d.Light) {
        val s = scene() ?: return
        if (index == 0) setScene(s.copy(light = op(s.light)))
        else s.lights.getOrNull(index - 1)?.let { l -> setScene(s.copy(lights = s.lights.toMutableList().also { it[index - 1] = op(l) })) }
    }

    /** Ek ışık ekler (en çok 3); dönen sıra yeni ışığınki, eklenemezse -1. */
    fun addLight(): Int {
        val s = scene() ?: return -1
        if (s.lights.size >= com.karapp.drawguidance.content.model3d.Lighting3.MAX_EXTRA) return -1
        // Yeni ışık ana ışığın karşısından, yarı şiddette dolgu ışığı
        val l = com.karapp.drawguidance.content.model3d.Light(yaw = (s.light.yaw + 180f) % 360f, pitch = 30f, intensity = 0.5f, ambient = 0f)
        setScene(s.copy(lights = s.lights + l))
        return s.lights.size + 1
    }

    fun removeLight(index: Int) {
        val s = scene() ?: return
        if (index < 1 || index > s.lights.size) return
        setScene(s.copy(lights = s.lights.filterIndexed { i, _ -> i != index - 1 }))
    }

    fun setExposure(v: Float) { val s = scene() ?: return; setScene(s.copy(exposure = v.coerceIn(0.3f, 2f))) }

    // ------------------------------------------------------------------------------------------ v58 B6.2 katman örtücülüğü

    fun setLayerOpacity(id: String, opacity: Float) = updateLayer(id) { it.copy(opacity = opacity.coerceIn(0f, 1f)) }

    fun setLayerBlend(id: String, blend: Int) = updateLayer(id) { it.copy(blend = blend.coerceIn(0, Layer3.BLEND_COUNT - 1)) }

    // ------------------------------------------------------------------------------------------ v59 C4 grup ve maskeler

    /** Etkin katmanı yeni bir grubun içine alır (grup katmanın yerine geçer); grup kimliği. */
    fun groupLayer(id: String = _activeLayer.value): String? {
        val m = _model.value ?: return null
        val i = m.layers.indexOfFirst { it.id == id && !it.isGroup }
        if (i < 0) return null
        val l = m.layers[i]
        val gid = "g" + UUID.randomUUID().toString().take(7)
        val g = Layer3(gid, GROUP_NAME.format(m.layers.count { it.isGroup } + 1), isGroup = true, parent = l.parent)
        val list = m.layers.toMutableList()
        list[i] = l.copy(parent = gid)
        list.add(i + 1, g)
        commit(m.copy(layers = list))
        return gid
    }

    /** Katmanı bir gruba alır ya da ([group] null) gruptan çıkarır. */
    fun setLayerParent(id: String, group: String?) {
        val m = _model.value ?: return
        if (group != null && m.layers.none { it.id == group && it.isGroup }) return
        if (group == id) return
        updateLayer(id) { it.copy(parent = group) }
    }

    /** Kırpma maskesi aç/kapat (katman altındaki katmanın göründüğü yerde görünür). */
    fun toggleClip(id: String) = updateLayer(id) { if (it.isGroup || it.isMask) it else it.copy(clip = !it.clip) }

    /** Katmana maske katmanı ekler (maskenin çizdiği yer katmanı gizler); maske etkin katman olur. */
    fun addMask(id: String = _activeLayer.value): String? {
        val m = _model.value ?: return null
        val i = m.layers.indexOfFirst { it.id == id }
        if (i < 0 || m.layers[i].isMask || m.layers[i].mask != null) return null
        val l = m.layers[i]
        val mid = "m" + UUID.randomUUID().toString().take(7)
        val mask = Layer3(mid, MASK_NAME.format(l.name), isMask = true, parent = l.parent)
        val list = m.layers.toMutableList()
        list[i] = l.copy(mask = mid)
        list.add(i + 1, mask)
        commit(m.copy(layers = list))
        setActiveLayer(mid)
        return mid
    }

    /** Katmanın maskesini (ve maske katmanını içindekilerle) kaldırır. */
    fun removeMask(id: String) {
        val m = _model.value ?: return
        val mid = m.layers.firstOrNull { it.id == id }?.mask ?: return
        commit(m.copy(layers = m.layers.map { if (it.id == id) it.copy(mask = null) else it }))
        deleteLayer(mid)
    }

    // ------------------------------------------------------------------------------------------ düzlem

    /** Görünen düzlemin yarı kenarı (çizimin boyuna göre). */
    fun planeHalf(): Float = max(1.2f, (_model.value?.let { bounds(it)?.radius } ?: 0f) * 1.3f)

    fun setPlanePreset(kind: PlaneSnap.Preset) {
        _plane.value = PlaneSnap.preset(kind, _plane.value.origin, currentView())
        persistPlane()
    }

    /** Düzlemi dokunulan yere yapıştırır: çizgi ucu / kesişim (yön korunur) ya da yüz. */
    fun snapPlaneAt(x: Float, y: Float, radiusPx: Float): Boolean {
        val m = _model.value ?: return false
        val view = currentView() ?: return false
        val visible = m.visibleLayers(_solo.value)
        PlaneSnap.snapPoint(visible, view, x, y, radiusPx)?.let { p ->
            _plane.value = _plane.value.copy(origin = p, id = "point")
            persistPlane(); message(MSG_SNAP_POINT); return true
        }
        Pick3.pick(visible, view, x, y)?.let { hit ->
            _plane.value = PlaneSnap.onFace(visible, hit)
            persistPlane(); message(MSG_SNAP_FACE); return true
        }
        message(MSG_SNAP_NONE)
        return false
    }

    /** Düzlemi normali boyunca kaydırır (ekrandaki sürükleme pikseli). */
    fun dragPlane(dyPx: Float) {
        _plane.value = PlaneSnap.offset(_plane.value, -dyPx * pixelToWorld())
    }

    fun endPlaneDrag() = persistPlane()

    fun rotatePlane(axis: Int, deg: Float) {
        _plane.value = PlaneSnap.rotate(_plane.value, axis, deg)
        persistPlane()
    }

    fun planeToCamera() {
        val view = currentView() ?: return
        _plane.value = PlaneSnap.faceCamera(_plane.value, view)
        persistPlane()
    }

    fun planeTilted(): Boolean = currentView()?.let { PlaneSnap.tooTilted(_plane.value, it) } ?: false

    /** Düzlem kayda girer (geri alma geçmişine girmez). */
    private fun persistPlane() {
        val m = _model.value ?: return
        _model.value = m.copy(plane = _plane.value)
        _dirty.value = true
    }

    // ------------------------------------------------------------------------------------------ çizim

    private fun layerWritable(): Boolean {
        val m = _model.value ?: return false
        if (m.layerLocked(_activeLayer.value)) { message(MSG_LAYER_LOCKED); return false }
        if (m.layers.any { it.id == _activeLayer.value && it.isGroup }) { message(MSG_LAYER_GROUP); return false }
        if (m.layerHidden(_activeLayer.value)) { message(MSG_LAYER_HIDDEN); return false }
        return true
    }

    /**
     * Ekranda çizilen izi ([xy] çiftler) düzleme izdüşürüp çizgi ekler. [pressures] kalem basıncı (parmakta null);
     * [straight] basılı tutulunca düz çizgi. Fırça türü kalınlık eğrisini ve örtücülüğü belirler.
     */
    /** v58 B5 son çizginin kalem eğimi ve yönü (0..1; kalemsiz ya da ayar kapalıyken null). B1 dinamikleri kullanır. */
    internal var lastPen: Pair<FloatArray?, FloatArray?> = null to null
        private set

    fun finishStroke(xy: FloatArray, pressures: FloatArray?, straight: Boolean, tilts: FloatArray? = null, orients: FloatArray? = null): String? {
        lastPen = tilts to orients
        val m = _model.value ?: return null
        val view = currentView() ?: return null
        if (xy.size < 4 || !layerWritable()) return null
        val style = _brushStyle.value
        if ((_brush.value == Brush3D.WIDE || _surfaceDraw.value) && !straight) paintSurface(m, view, xy, pressures, style)?.let { return it }
        // v58 B1.3 sabitleme: ekranda, düzleme izdüşümden önce (kuyruk kalemin son noktasına yetişir)
        val stab = if (straight) xy else style.stabilizer.run(xy)
        val src = if (straight) floatArrayOf(xy[0], xy[1], xy[xy.size - 2], xy[xy.size - 1]) else smooth(stab)
        val n = src.size / 2
        val pts = FloatArray(n * 3)
        var k = 0
        for (i in 0 until n) {
            val p = PlaneSnap.project(_plane.value, view, src[2 * i], src[2 * i + 1]) ?: continue
            pts[k++] = p.x; pts[k++] = p.y; pts[k++] = p.z
        }
        if (k < 6) return null
        // v58 B4.4 yaslama: düz çizgi en yakın ızgara/izometrik eksene iner (düzlemde kalır)
        val assistMode = assistFor(_activeLayer.value)
        val world = if (assistMode != com.karapp.drawguidance.content.model3d.Assist3.OFF)
            com.karapp.drawguidance.content.model3d.Assist3.snapWorld(pts.copyOf(k), _plane.value, assistMode) else pts.copyOf(k)
        val count = k / 3
        val b = _brush.value
        val n0 = xy.size / 2
        fun sampled(a: FloatArray?): FloatArray? = a?.takeIf { !straight && it.size == n0 }?.let { resample(it, count) }
        val press = sampled(pressures)
        val id = UUID.randomUUID().toString()
        val seed = com.karapp.drawguidance.content.model3d.Rng3.seedOf(id)
        // v58 B1 dinamikler: uç incelmesi, basınç, eğim, hız, yassı uç, solma, renk titreşimi
        val arc = com.karapp.drawguidance.content.model3d.Dynamics3.arcLengths(world)
        val w = _size.value * style.sizeScale * pixelToWorld()
        // v59 C1.4 eğimle ikinci renk, C1.5 sulandırma, yük (kalınlığa göre) ve ıslaklık titreşimi de burada
        val dyn = com.karapp.drawguidance.content.model3d.Dynamics3.apply(
            style, arc, arc.lastOrNull() ?: 0f, press, sampled(tilts), sampled(speedsOf(xy)), sampled(dirsOf(xy)), sampled(orients), _color.value, seed,
            baseWidth = w,
        )
        val widths = dyn.widths.takeIf { ws -> ws.any { kotlin.math.abs(it - 1f) > 1e-3f } }
        val opacity = min(_opacity.value, style.maxOpacity)
        val placed = if (style.jitterLateral > 0f && !straight) scatter(world, dyn.widths, w * style.jitterLateral, seed) else world
        val stroke = Stroke3(
            id, placed, _color.value, w, System.currentTimeMillis(), widths, opacity, b.ordinal, _plane.value.id, _activeLayer.value,
            style = style.encode(), opacities = dyn.opacities, colors = dyn.colors, facing = style.facing, seed = seed,
        )
        // v58 B4.3 simetri kopyaları (aynı grup kimliğiyle; tek geri alma adımı)
        val sym = _symmetry.value
        val all = if (!sym.active) listOf(stroke) else {
            val group = UUID.randomUUID().toString()
            sym.copies(stroke.points).mapIndexed { i, c ->
                if (i == 0) stroke.copy(sym = group) else stroke.copy(points = c, id = UUID.randomUUID().toString(), sym = group)
            }
        }
        commit(m.copy(strokes = m.strokes + all))
        return id
    }

    /**
     * v56 aşama 13 yüzeye boya: GENİŞ fırçanın izi cisimlerin yüzeyine düşürülür (yüzeyi ıskalayan yerde bölünür).
     * Hiç yüzeye değmezse null (çizgi düzleme çizilir). Dönen kimlik ilk parçanınki; tek geri alma adımı.
     */
    private fun paintSurface(m: Model3D, view: View3, xy: FloatArray, pressures: FloatArray?, style: com.karapp.drawguidance.content.model3d.BrushStyle3): String? {
        val visible = m.visibleLayers(_solo.value)
        if (visible.parts.none { it.visible }) return null
        val wide = _brush.value == Brush3D.WIDE
        val src = if (wide) smooth(xy) else smooth(style.stabilizer.run(xy))
        val segs = com.karapp.drawguidance.content.model3d.SurfacePaint.cast(visible, view, src)
        if (segs.isEmpty()) return null
        val now = System.currentTimeMillis()
        val sym = _symmetry.value
        val group = if (sym.active) UUID.randomUUID().toString() else null
        val added = segs.flatMap { (pts, _) ->
            val mid = pts.size / 3 / 2
            val depth = view.project(V3(pts[3 * mid], pts[3 * mid + 1], pts[3 * mid + 2])).let { if (it[3] > 0f) it[3] else 1f }
            val base = if (wide) {
                val w = _size.value * WIDE_SCALE / (view.scale * depth)
                Stroke3(UUID.randomUUID().toString(), pts, _color.value, w, now, null, min(_opacity.value, 0.9f), Brush3D.WIDE.ordinal, SURFACE_PLANE, _activeLayer.value)
            } else {
                // v58 B6.4 her fırça yüzeyde: B1 dinamikleri (uç incelmesi, basınç) aynen; kalınlık yüzeyin derinliğine göre
                val id = UUID.randomUUID().toString()
                val seed = com.karapp.drawguidance.content.model3d.Rng3.seedOf(id)
                val arc = com.karapp.drawguidance.content.model3d.Dynamics3.arcLengths(pts)
                val count = pts.size / 3
                val press = pressures?.takeIf { it.size == xy.size / 2 }?.let { resample(it, count) }
                val w = _size.value * style.sizeScale / (view.scale * depth)
                val dyn = com.karapp.drawguidance.content.model3d.Dynamics3.apply(style, arc, arc.lastOrNull() ?: 0f, press, null, null, null, null, _color.value, seed, baseWidth = w)
                val widths = dyn.widths.takeIf { ws -> ws.any { kotlin.math.abs(it - 1f) > 1e-3f } }
                Stroke3(id, pts, _color.value, w, now, widths, min(_opacity.value, style.maxOpacity), _brush.value.ordinal, SURFACE_PLANE, _activeLayer.value,
                    style = style.encode(), opacities = dyn.opacities, colors = dyn.colors, facing = style.facing, seed = seed)
            }
            if (group == null) listOf(base) else sym.copies(base.points).mapIndexed { i, c ->
                if (i == 0) base.copy(sym = group) else base.copy(points = c, id = UUID.randomUUID().toString(), sym = group)
            }
        }
        commit(m.copy(strokes = m.strokes + added))
        return added.first().id
    }

    // ------------------------------------------------------------------------------------------ dolgu

    /**
     * v56 aşama 12 dolgu (dokunma): dokunulan yeri ekranda çevreleyen kapalı çizgi (en öndeki) seçili renkle doldurulur.
     * Dolgu ayrı bir düz cisimdir ("fill-"); seçilir, taşınır, silinir. Bulunamazsa ipucu verilir.
     */
    fun fillAt(x: Float, y: Float): String? {
        val m = _model.value ?: return null
        val view = currentView() ?: return null
        if (!layerWritable()) return null
        val s = FloatArray(4)
        var best: Stroke3? = null; var bestArea = Float.MAX_VALUE
        for (st in m.strokes) {
            if (m.layerHidden(st.layer) || st.count < 3 || !Sketch3Fill.isClosed(st.points, st.width)) continue
            val poly = FloatArray(st.count * 2)
            var ok = true
            for (i in 0 until st.count) {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], s)
                if (s[3] <= 0f) { ok = false; break }
                poly[2 * i] = s[0]; poly[2 * i + 1] = s[1]
            }
            if (!ok || !Sketch3Fill.inside(poly, x, y)) continue
            // İç içe halkalarda en küçüğü (dokunulana en yakın) doldurulur
            val a = Sketch3Fill.screenArea(poly)
            if (a < bestArea) { bestArea = a; best = st }
        }
        val loop = best ?: run { message(MSG_FILL_NONE); return null }
        val part = Sketch3Fill.fromLoop(loop.points, UUID.randomUUID().toString(), _color.value, _opacity.value, _activeLayer.value, FILL_NAME)
            ?: run { message(MSG_FILL_NONE); return null }
        commit(m.copy(parts = m.parts + part))
        return part.id
    }

    /** v56 aşama 12 kement dolgu: ekranda çizilen kapalı iz çizim düzlemine düşürülüp doldurulur. */
    fun fillLasso(xy: FloatArray): String? {
        val m = _model.value ?: return null
        val view = currentView() ?: return null
        if (xy.size < 6 || !layerWritable()) return null
        if (Sketch3Fill.screenArea(xy) < MIN_LASSO_AREA) { message(MSG_FILL_NONE); return null }
        val pts = ArrayList<Float>(xy.size / 2 * 3)
        for (i in 0 until xy.size / 2) {
            val p = PlaneSnap.project(_plane.value, view, xy[2 * i], xy[2 * i + 1]) ?: continue
            pts += p.x; pts += p.y; pts += p.z
        }
        val part = Sketch3Fill.fromLoop(pts.toFloatArray(), UUID.randomUUID().toString(), _color.value, _opacity.value, _activeLayer.value, FILL_NAME)
            ?: run { message(MSG_FILL_NONE); return null }
        commit(m.copy(parts = m.parts + part))
        return part.id
    }

    /** v58 B1.8 ekran örneklerinin hızı (0..1; ~16 ms'lik örnek aralığında 40 px = 1), yumuşatılmış. */
    private fun speedsOf(xy: FloatArray): FloatArray {
        val n = xy.size / 2
        val raw = FloatArray(n) { i ->
            if (i == 0) 0f else kotlin.math.hypot(xy[2 * i] - xy[2 * i - 2], xy[2 * i + 1] - xy[2 * i - 1]) / SPEED_PX
        }
        if (n > 1) raw[0] = raw[1]
        return FloatArray(n) { i -> ((raw[maxOf(0, i - 1)] + 2f * raw[i] + raw[minOf(n - 1, i + 1)]) / 4f).coerceIn(0f, 1f) }
    }

    /** v58 yassı uç için ekrandaki yön açısı (radyan; komşu noktalardan). */
    private fun dirsOf(xy: FloatArray): FloatArray {
        val n = xy.size / 2
        return FloatArray(n) { i ->
            val a = maxOf(0, i - 1); val b = minOf(n - 1, i + 1)
            kotlin.math.atan2(xy[2 * b + 1] - xy[2 * a + 1], xy[2 * b] - xy[2 * a])
        }
    }

    /** v58 B1.6 yana saçılma (sprey): noktalar düzlemde çizgiye dik yönde tohumlu rastgele kaydırılır. */
    private fun scatter(world: FloatArray, widths: FloatArray, amount: Float, seed: Int): FloatArray {
        val pl = _plane.value
        val nx = pl.u.y * pl.v.z - pl.u.z * pl.v.y; val ny = pl.u.z * pl.v.x - pl.u.x * pl.v.z; val nz = pl.u.x * pl.v.y - pl.u.y * pl.v.x
        val rng = com.karapp.drawguidance.content.model3d.Rng3(seed xor 0x5BD1E995)
        val n = world.size / 3
        val out = world.copyOf()
        for (i in 0 until n) {
            val a = maxOf(0, i - 1); val b = minOf(n - 1, i + 1)
            val dx = world[3 * b] - world[3 * a]; val dy = world[3 * b + 1] - world[3 * a + 1]; val dz = world[3 * b + 2] - world[3 * a + 2]
            var sx = dy * nz - dz * ny; var sy = dz * nx - dx * nz; var sz = dx * ny - dy * nx
            val len = kotlin.math.sqrt(sx * sx + sy * sy + sz * sz)
            if (len < 1e-9f) continue
            sx /= len; sy /= len; sz /= len
            val d = rng.nextSigned() * amount * 0.5f * (widths.getOrNull(i) ?: 1f)
            out[3 * i] += sx * d; out[3 * i + 1] += sy * d; out[3 * i + 2] += sz * d
        }
        return out
    }

    /** Hafif yumuşatma (3 noktalı ortalama, uçlar korunur). */
    private fun smooth(xy: FloatArray): FloatArray {
        val n = xy.size / 2
        if (n < 3) return xy
        val out = xy.copyOf()
        for (i in 1 until n - 1) for (c in 0..1) out[2 * i + c] = (xy[2 * (i - 1) + c] + 2f * xy[2 * i + c] + xy[2 * (i + 1) + c]) / 4f
        return out
    }

    private fun resample(a: FloatArray, n: Int): FloatArray =
        if (a.size == n) a else FloatArray(n) { i -> a[((i.toFloat() / max(1, n - 1)) * (a.size - 1)).toInt().coerceIn(0, a.size - 1)] }

    private var erasing = false

    fun beginErase() { if (!erasing) { erasing = true; beginLive() } }

    /**
     * Silgi: ekranda ([x], [y]) çevresindeki [radiusPx] içinde kalan çizgi noktalarını siler; çizgi değdiği yerden
     * bölünür. Kilitli ve gizli katmanlar silinmez.
     */
    fun eraseAt(x: Float, y: Float, radiusPx: Float) {
        val m = _model.value ?: return
        val view = currentView() ?: return
        val s = FloatArray(4)
        val r2 = radiusPx * radiusPx
        var changed = false
        val out = ArrayList<Stroke3>(m.strokes.size)
        for (st in m.strokes) {
            if (m.layerLocked(st.layer) || m.layerHidden(st.layer)) { out += st; continue }
            val keep = BooleanArray(st.count)
            var any = false
            for (i in 0 until st.count) {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], s)
                val hit = s[3] > 0f && (s[0] - x) * (s[0] - x) + (s[1] - y) * (s[1] - y) <= r2
                keep[i] = !hit
                if (hit) any = true
            }
            if (!any) { out += st; continue }
            changed = true
            var i = 0
            var piece = 0
            while (i < st.count) {
                if (!keep[i]) { i++; continue }
                var j = i
                while (j < st.count && keep[j]) j++
                if (j - i >= 2) {
                    val pts = st.points.copyOfRange(3 * i, 3 * j)
                    val ws = st.widths?.copyOfRange(i, j)
                    out += st.copy(points = pts, widths = ws, id = if (piece == 0) st.id else "${st.id}-${UUID.randomUUID().toString().take(6)}")
                    piece++
                }
                i = j
            }
        }
        // v56 aşama 12: silgi dokunduğu dolguyu da kaldırır
        var parts = m.parts
        Pick3.pick(m.visibleLayers(_solo.value), view, x, y)?.let { hit ->
            val p = m.parts.getOrNull(hit.part)
            if (p != null && Sketch3Fill.isFill(p) && !m.layerLocked(p.layer)) { parts = m.parts - p; changed = true }
        }
        if (changed) commit(m.copy(strokes = out, parts = parts))
    }

    fun endErase() { if (erasing) { erasing = false; endLive() } }

    // ------------------------------------------------------------------------------------------ v59 C1.12 leke

    private var smudging = false
    private var smudgeColor: Int? = null

    fun beginSmudge() { if (!smudging) { smudging = true; smudgeColor = null; beginLive() } }

    /**
     * Leke: ([x], [y]) çevresindeki [radiusPx] içinde kalan çizgi noktalarının rengi taşınan renge karışır, taşınan renk
     * de onları alır (güç: örtücülük). İlk dokunuşta taşınan renk en yakın noktanın rengi. Kilitli ve gizli katmanlar
     * değişmez.
     */
    fun smudgeAt(x: Float, y: Float, radiusPx: Float) {
        val m = _model.value ?: return
        val view = currentView() ?: return
        val pr = FloatArray(4)
        val r2 = radiusPx * radiusPx
        var changed = false
        var best = Float.MAX_VALUE
        val out = m.strokes.map { st ->
            if (m.layerLocked(st.layer) || m.layerHidden(st.layer)) return@map st
            val w = FloatArray(st.count)
            var any = false
            for (i in 0 until st.count) {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], pr)
                if (pr[3] <= 0f) continue
                val d2 = (pr[0] - x) * (pr[0] - x) + (pr[1] - y) * (pr[1] - y)
                if (d2 > r2) continue
                w[i] = 1f - kotlin.math.sqrt(d2) / radiusPx
                any = true
                if (smudgeColor == null && d2 < best) best = d2
            }
            if (!any) return@map st
            if (smudgeColor == null) smudgeColor = (0 until st.count).filter { w[it] > 0f }.maxByOrNull { w[it] }?.let { st.colorAt(it) }
            val (ns, c) = com.karapp.drawguidance.content.model3d.Smudge3.stroke(st, w, smudgeColor ?: st.color, _opacity.value)
            smudgeColor = c
            if (ns !== st) changed = true
            ns
        }
        if (changed) commit(m.copy(strokes = out))
    }

    fun endSmudge() { if (smudging) { smudging = false; smudgeColor = null; endLive() } }

    fun clearDrawings() {
        val m = _model.value ?: return
        commit(m.copy(strokes = m.strokes.filter { m.layerLocked(it.layer) }))
    }

    // ------------------------------------------------------------------------------------------ seçim

    /** Dokunulan çizgi ya da cisim seçilir ([add]: seçime eklenir/çıkarılır). */
    fun tapSelect(x: Float, y: Float, radiusPx: Float, add: Boolean = false) {
        val m = _model.value ?: return
        val view = currentView() ?: return
        val visible = m.visibleLayers(_solo.value)
        val id = hitId(visible, view, x, y, radiusPx)
        val cur = _selection.value
        // v58 B4.3 simetri kopyaları birlikte seçilir
        val group = withSymmetryGroup(m, id)
        _selection.value = when {
            id == null -> if (add) cur else emptySet()
            add -> if (id in cur) cur - group else cur + group
            else -> group
        }
    }

    private fun withSymmetryGroup(m: Model3D, id: String?): Set<String> {
        id ?: return emptySet()
        val sym = m.strokes.firstOrNull { it.id == id }?.sym ?: return setOf(id)
        return m.strokes.filter { it.sym == sym }.mapTo(LinkedHashSet()) { it.id }
    }

    private fun hitId(m: Model3D, view: View3, x: Float, y: Float, radiusPx: Float): String? {
        val editable = m.copy(strokes = m.strokes.filterNot { m.layerLocked(it.layer) })
        Pick3.stroke(editable, view, x, y, radiusPx)?.let { return editable.strokes[it].id }
        val hit = Pick3.pick(m, view, x, y) ?: return null
        val part = m.parts[hit.part]
        return part.id.takeUnless { m.layerLocked(part.layer) }
    }

    /** Dokunuş seçili bir öğenin üstünde mi (sürükleme onu dönüştürür). */
    fun onSelection(x: Float, y: Float, radiusPx: Float): Boolean {
        val m = _model.value ?: return false
        val view = currentView() ?: return false
        val id = hitId(m.visibleLayers(_solo.value), view, x, y, radiusPx) ?: return false
        return id in _selection.value
    }

    fun selectAll() {
        val m = _model.value ?: return
        // v58 B6.3 tek katman açıkken yalnız o katman
        fun out(layer: String?) = m.layerLocked(layer) || m.layerHidden(layer) || (_solo.value != null && (layer ?: m.layers.firstOrNull()?.id) != _solo.value)
        _selection.value = (m.strokes.filterNot { out(it.layer) }.map { it.id } + m.parts.filterNot { out(it.layer) }.map { it.id }).toSet()
    }

    fun clearSelection() { _selection.value = emptySet() }

    fun deleteSelected() {
        val m = _model.value ?: return
        val sel = _selection.value
        if (sel.isEmpty()) return
        commit(m.copy(strokes = m.strokes.filterNot { it.id in sel }, parts = m.parts.filterNot { it.id in sel }))
        _selection.value = emptySet()
    }

    fun duplicateSelected() {
        val m = _model.value ?: return
        val sel = _selection.value
        if (sel.isEmpty()) return
        val d = _plane.value.u * 0.15f + _plane.value.v * -0.15f
        val newIds = HashSet<String>()
        val strokes = m.strokes.filter { it.id in sel }.map { s ->
            val id = UUID.randomUUID().toString(); newIds += id
            s.copy(points = translate(s.points, d), id = id)
        }
        val parts = m.parts.filter { it.id in sel }.map { p ->
            val id = UUID.randomUUID().toString(); newIds += id
            p.copy(id = id, position = p.position + d)
        }
        commit(m.copy(strokes = m.strokes + strokes, parts = m.parts + parts))
        _selection.value = newIds
    }

    /** Seçimin merkezi (döndürme ve ölçekleme bunun çevresinde). */
    fun selectionCenter(): V3? {
        val m = _model.value ?: return null
        val sel = _selection.value
        var sx = 0f; var sy = 0f; var sz = 0f; var n = 0
        m.strokes.filter { it.id in sel }.forEach { s -> for (i in 0 until s.count) { sx += s.points[3 * i]; sy += s.points[3 * i + 1]; sz += s.points[3 * i + 2]; n++ } }
        m.parts.filter { it.id in sel }.forEach { p -> val c = ModelEdit.worldBounds(p).center; sx += c.x; sy += c.y; sz += c.z; n++ }
        return if (n == 0) null else V3(sx / n, sy / n, sz / n)
    }

    /** Seçimi ekrandaki sürüklemeye göre çizim düzleminde taşır. */
    fun moveSelectedBy(dxPx: Float, dyPx: Float) {
        val view = currentView() ?: return
        val c = selectionCenter() ?: return
        val s = view.project(c)
        val a = PlaneSnap.project(_plane.value.copy(origin = c), view, s[0], s[1]) ?: return
        val b = PlaneSnap.project(_plane.value.copy(origin = c), view, s[0] + dxPx, s[1] + dyPx) ?: return
        moveSelected(b - a)
    }

    fun moveSelected(d: V3) = updateSelected({ translate(it, d) }) { it.copy(position = it.position + d) }

    /** Seçimi [axis] (0 X, 1 Y, 2 Z) dünya ekseni çevresinde döndürür. */
    fun rotateSelected(deg: Float, axis: Int = _axis.value) {
        val c = selectionCenter() ?: return
        val k = when (axis) { 0 -> V3(1f, 0f, 0f); 1 -> V3.UP; else -> V3(0f, 0f, 1f) }
        updateSelected({ pts ->
            val out = pts.copyOf()
            for (i in 0 until pts.size / 3) {
                val p = PlaneSnap.rotateAround(V3(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]) - c, k, deg) + c
                out[3 * i] = p.x; out[3 * i + 1] = p.y; out[3 * i + 2] = p.z
            }
            out
        }) { p ->
            val pos = PlaneSnap.rotateAround(p.position - c, k, deg) + c
            p.copy(position = pos, rotation = p.rotation.with(axis, p.rotation.get(axis) + deg))
        }
    }

    fun scaleSelected(f: Float) {
        val c = selectionCenter() ?: return
        updateSelected({ pts ->
            val out = pts.copyOf()
            for (i in 0 until pts.size / 3) {
                out[3 * i] = c.x + (pts[3 * i] - c.x) * f; out[3 * i + 1] = c.y + (pts[3 * i + 1] - c.y) * f; out[3 * i + 2] = c.z + (pts[3 * i + 2] - c.z) * f
            }
            out
        }, widthScale = f) { p -> p.copy(position = c + (p.position - c) * f, scale = p.scale * f) }
    }

    /** Çevir: seçim çizim düzleminin u ekseni boyunca aynalanır. */
    fun flipSelected() {
        val c = selectionCenter() ?: return
        val u = _plane.value.u.normalized()
        updateSelected({ pts ->
            val out = pts.copyOf()
            for (i in 0 until pts.size / 3) {
                val p = V3(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2])
                val q = p - u * (2f * ((p - c) dot u))
                out[3 * i] = q.x; out[3 * i + 1] = q.y; out[3 * i + 2] = q.z
            }
            out
        }) { p -> val pos = p.position - u * (2f * ((p.position - c) dot u)); p.copy(position = pos, scale = p.scale.mul(V3(if (abs(u.x) > 0.5f) -1f else 1f, if (abs(u.y) > 0.5f) -1f else 1f, if (abs(u.z) > 0.5f) -1f else 1f))) }
    }

    /** Seçili cisimleri zemine oturtur. */
    fun dropSelectedToGround() = updateSelected({ it }) { ModelEdit.dropToGround(it) }

    private fun updateSelected(strokeOp: (FloatArray) -> FloatArray, widthScale: Float = 1f, partOp: (Part) -> Part) {
        val m = _model.value ?: return
        val sel = _selection.value
        if (sel.isEmpty()) return
        commit(m.copy(
            strokes = m.strokes.map { if (it.id in sel) it.copy(points = strokeOp(it.points), width = it.width * widthScale) else it },
            parts = m.parts.map { if (it.id in sel) partOp(it) else it },
        ))
    }

    private fun translate(pts: FloatArray, d: V3): FloatArray {
        val out = pts.copyOf()
        for (i in 0 until pts.size / 3) { out[3 * i] += d.x; out[3 * i + 1] += d.y; out[3 * i + 2] += d.z }
        return out
    }

    /** Seçimin rengi (çizgi rengi, cisim malzemesi). */
    /** v56 aşama 12 seçili cisimlerin malzemesi (Parlayan: GLOW, Mat, Plastik, Metal, Cam). */
    fun materialSelected(kind: com.karapp.drawguidance.content.model3d.MaterialKind) {
        val m = _model.value ?: return
        val sel = _selection.value
        if (m.parts.none { it.id in sel }) return
        commit(m.copy(parts = m.parts.map { if (it.id in sel) it.copy(material = it.material.copy(kind = kind)) else it }))
    }

    fun colorSelected(c: Int) {
        val m = _model.value ?: return
        val sel = _selection.value
        if (sel.isEmpty()) return
        commit(m.copy(
            strokes = m.strokes.map { if (it.id in sel) it.copy(color = c) else it },
            parts = m.parts.map { if (it.id in sel) it.copy(material = it.material.copy(color = c, texture = null)) else it },
        ))
    }

    // ------------------------------------------------------------------------------------------ cisimler

    fun addPrimitive(kind: PrimitiveKind) {
        val m = _model.value ?: return
        if (!layerWritable()) return
        val id = UUID.randomUUID().toString()
        val at = _plane.value.origin
        val part = ModelEdit.newPart(kind, id, m.parts.size, V3(at.x, 0f, at.z)).let { p ->
            val placed = ModelEdit.dropToGround(p)
            placed.copy(material = Material(color = 0xFFF5F1E8.toInt(), kind = com.karapp.drawguidance.content.model3d.MaterialKind.MATTE), layer = _activeLayer.value)
        }
        commit(m.copy(parts = m.parts + part))
        _selection.value = setOf(id)
        _mode.value = SketchMode.SELECT
    }

    // ------------------------------------------------------------------------------------------ katmanlar

    fun setActiveLayer(id: String) { _activeLayer.value = id; _assist.value = assistFor(id) }

    fun assistFor(layer: String?): Int = assistByLayer[layer ?: DEFAULT_LAYER] ?: com.karapp.drawguidance.content.model3d.Assist3.OFF

    /** v58 B4.4 etkin katmanın yaslaması. */
    fun setAssist(mode: Int) {
        assistByLayer[_activeLayer.value] = mode
        _assist.value = mode
    }

    /** v58 B4.3 simetri; merkez ilk açılışta sahnenin (kameranın baktığı) merkezi, sonra v59 C3 ile taşınabilir. */
    fun setSymmetry(kind: Int, count: Int = _symmetry.value.count, mirrored: Boolean = _symmetry.value.mirrored) {
        val cur = _symmetry.value
        val center = if (cur.active || centerMoved) cur.center else camera().target
        _symmetry.value = com.karapp.drawguidance.content.model3d.Symmetry3(kind, center, count.coerceIn(2, 24), mirrored, cur.axis)
    }

    private var centerMoved = false

    /** v59 C3 dairesel simetrinin ekseni (0 X, 1 Y, 2 Z). */
    fun setSymmetryAxis(axis: Int) { _symmetry.value = _symmetry.value.copy(axis = axis.coerceIn(0, 2)) }

    /** v59 C3 simetri merkezini yerleştirme: açıkken tuvale dokunmak merkezi oraya (çizim düzlemine) taşır. */
    private val _pickingCenter = MutableStateFlow(false)
    val pickingCenter: StateFlow<Boolean> = _pickingCenter.asStateFlow()
    fun setPickingCenter(on: Boolean) { _pickingCenter.value = on }

    /** Ekran noktasının çizim düzlemindeki izdüşümü simetri merkezi olur. */
    fun setSymmetryCenterAt(x: Float, y: Float): Boolean {
        val view = currentView() ?: return false
        val p = PlaneSnap.project(_plane.value, view, x, y) ?: return false
        setSymmetryCenter(p)
        _pickingCenter.value = false
        return true
    }

    fun setSymmetryCenter(c: V3) { centerMoved = true; _symmetry.value = _symmetry.value.copy(center = c) }

    /** Merkezi sahnenin merkezine (kameranın baktığı nokta) geri al. */
    fun resetSymmetryCenter() { centerMoved = false; _symmetry.value = _symmetry.value.copy(center = camera().target) }

    /** v59 C3 ızgara/izometrik çizgilerin görünüşü (aralık, renk, örtücülük, kalınlık); ekranda gösterme. */
    private val _guideStyle = MutableStateFlow(com.karapp.drawguidance.content.model3d.GuideLines3.Style())
    val guideStyle: StateFlow<com.karapp.drawguidance.content.model3d.GuideLines3.Style> = _guideStyle.asStateFlow()
    private val _guideVisible = MutableStateFlow(true)
    val guideVisible: StateFlow<Boolean> = _guideVisible.asStateFlow()
    fun setGuideVisible(on: Boolean) { _guideVisible.value = on }
    fun setGuideStyle(st: com.karapp.drawguidance.content.model3d.GuideLines3.Style) {
        _guideStyle.value = st.copy(
            spacing = st.spacing.coerceIn(0.05f, 2f), opacity = st.opacity.coerceIn(0.05f, 1f), width = st.width.coerceIn(0.5f, 6f),
        )
    }

    /** v59 C3 ufuk çizgisi (göz yüksekliği). */
    private val _horizon = MutableStateFlow(false)
    val horizon: StateFlow<Boolean> = _horizon.asStateFlow()
    fun setHorizon(on: Boolean) { _horizon.value = on }

    /** Ekranda çizilecek kılavuz çizgileri (ekran x0 y0 x1 y1 dörtlüleri); yaslama kapalıysa ya da gizliyse boş. */
    fun guideScreenLines(): FloatArray {
        val mode = _assist.value
        if (!_guideVisible.value || mode == com.karapp.drawguidance.content.model3d.Assist3.OFF) return FloatArray(0)
        val view = currentView() ?: return FloatArray(0)
        val w = com.karapp.drawguidance.content.model3d.GuideLines3.lines(_plane.value, mode, _guideStyle.value.spacing, planeHalf())
        val out = FloatArray(w.size / 6 * 4)
        val a = FloatArray(4); val b = FloatArray(4)
        var k = 0
        for (i in 0 until w.size / 6) {
            view.project(w[6 * i], w[6 * i + 1], w[6 * i + 2], a)
            view.project(w[6 * i + 3], w[6 * i + 4], w[6 * i + 5], b)
            if (a[3] <= 0f || b[3] <= 0f) continue
            out[k++] = a[0]; out[k++] = a[1]; out[k++] = b[0]; out[k++] = b[1]
        }
        return out.copyOf(k)
    }

    fun horizonLine(): FloatArray? = if (!_horizon.value) null else currentView()?.let { com.karapp.drawguidance.content.model3d.GuideLines3.horizon(it) }

    /** Simetri merkezinin ekran konumu (etkin değilse null). */
    fun symmetryCenterOnScreen(): androidx.compose.ui.geometry.Offset? {
        val sym = _symmetry.value
        if (!sym.active) return null
        val view = currentView() ?: return null
        val s = FloatArray(4)
        view.project(sym.center.x, sym.center.y, sym.center.z, s)
        return if (s[3] > 0f) androidx.compose.ui.geometry.Offset(s[0], s[1]) else null
    }

    /** v58 B4.3 çizilmekte olan çizginin simetri kopyaları (ekran noktaları; canlı önizleme). */
    fun symmetryPreview(path: List<androidx.compose.ui.geometry.Offset>): List<List<androidx.compose.ui.geometry.Offset>> {
        val sym = _symmetry.value
        if (!sym.active || path.size < 2) return emptyList()
        val view = currentView() ?: return emptyList()
        val world = FloatArray(path.size * 3)
        var k = 0
        for (o in path) { val p = PlaneSnap.project(_plane.value, view, o.x, o.y) ?: continue; world[k++] = p.x; world[k++] = p.y; world[k++] = p.z }
        if (k < 6) return emptyList()
        val pts = world.copyOf(k)
        val s = FloatArray(4)
        return sym.copies(pts).drop(1).map { c ->
            (0 until c.size / 3).mapNotNull { i ->
                view.project(c[3 * i], c[3 * i + 1], c[3 * i + 2], s)
                if (s[3] > 0f) androidx.compose.ui.geometry.Offset(s[0], s[1]) else null
            }
        }
    }

    fun addLayer() {
        val m = _model.value ?: return
        val id = UUID.randomUUID().toString().take(8)
        val l = Layer3(id, LAYER_NAME.format(m.layers.size + 1))
        commit(m.copy(layers = m.layers + l))
        setActiveLayer(id)
    }

    fun toggleLayerVisible(id: String) = updateLayer(id) { it.copy(visible = !it.visible) }
    fun toggleLayerLocked(id: String) = updateLayer(id) { it.copy(locked = !it.locked) }
    fun renameLayer(id: String, name: String) = updateLayer(id) { it.copy(name = name.ifBlank { it.name }) }

    private fun updateLayer(id: String, op: (Layer3) -> Layer3) {
        val m = _model.value ?: return
        commit(m.copy(layers = m.layers.map { if (it.id == id) op(it) else it }))
        cleanSelection()
    }

    /** Katmanı içindekilerle siler (son katman silinmez). */
    fun deleteLayer(id: String) {
        val m = _model.value ?: return
        if (m.layers.size <= 1) return
        val first = m.layers.first().id
        fun owns(l: String?) = (l ?: first) == id
        // v59 C4 grup silinince alt katmanları gruptan çıkar; maske silinince maskeli katmanın bağı kopar
        val gone = m.layers.firstOrNull { it.id == id }
        val layers = m.layers.filterNot { it.id == id }.map { l ->
            var x = l
            if (x.parent == id) x = x.copy(parent = gone?.parent)
            if (x.mask == id) x = x.copy(mask = null)
            x
        }
        if (layers.none { !it.isGroup }) return
        commit(m.copy(layers = layers, strokes = m.strokes.filterNot { owns(it.layer) }, parts = m.parts.filterNot { owns(it.layer) }))
        if (_activeLayer.value == id) setActiveLayer(layers.first().id)
        cleanSelection()
    }

    /** Katmanı listede yukarı (−1) ya da aşağı (+1) taşır. */
    fun moveLayer(id: String, dir: Int) {
        val m = _model.value ?: return
        val i = m.layers.indexOfFirst { it.id == id }
        val j = i + dir
        if (i < 0 || j !in m.layers.indices) return
        val l = m.layers.toMutableList(); val t = l[i]; l[i] = l[j]; l[j] = t
        commit(m.copy(layers = l))
    }

    /** Seçimi etkin katmana taşır. */
    fun moveSelectionToLayer(id: String) {
        val m = _model.value ?: return
        val sel = _selection.value
        if (sel.isEmpty()) return
        commit(m.copy(strokes = m.strokes.map { if (it.id in sel) it.copy(layer = id) else it }, parts = m.parts.map { if (it.id in sel) it.copy(layer = id) else it }))
    }

    // ------------------------------------------------------------------------------------------ kaydetme ve resim

    fun rename(name: String) {
        val m = _model.value ?: return
        _model.value = m.copy(name = name.ifBlank { m.name })
        _dirty.value = true
    }

    fun save(exitAfter: Boolean = false) {
        val m = _model.value ?: return
        viewModelScope.launch {
            repository.save(m)
            _dirty.value = false
            _events.emit(SketchEvent.Saved(m.name))
            if (exitAfter) _events.emit(SketchEvent.Exit)
        }
    }

    fun saveAs(name: String) {
        val m = _model.value ?: return
        viewModelScope.launch {
            val copy = repository.saveCopy(m, name.ifBlank { m.name })
            _model.value = copy
            _dirty.value = false
            _events.emit(SketchEvent.Saved(copy.name))
        }
    }

    override val imageLocationLabel: String get() = images?.locationLabel ?: "Pictures/DrawGuidance"

    override suspend fun renderImage(e: ImageExport, previewSide: Int?): android.graphics.Bitmap? {
        val m0 = _model.value ?: return null
        val m = m0.visibleLayers() // dışa aktarmada tek katman uygulanmaz
        val long = (previewSide ?: e.size).coerceIn(64, Budget3D.exportMaxSide)
        val w = if (e.aspect >= 1f) long else (long * e.aspect).toInt().coerceAtLeast(16)
        val h = if (e.aspect >= 1f) (long / e.aspect).toInt().coerceAtLeast(16) else long
        textures.preload(textureIds(m))
        return withContext(Dispatchers.Default) {
            val maxSs = sqrt(Budget3D.exportPixels.toDouble() / (w.toLong() * h)).toInt().coerceIn(1, 3)
            val ss = e.smoothness.coerceIn(1, 3).coerceAtMost(maxSs)
            val bg = if (e.jpeg && e.background == 0) -1 else e.background
            val mm = m.copy(scene = m.scene.copy(edges = e.edges, shadow = e.shadow, ground = e.ground, background = bg))
            val view = if (e.fit) View3.fit(mm, m.camera, w, h, 0.06f) else run {
                val ref = currentView()
                if (ref == null) View3.editor(m.camera, w, h) else {
                    val k = minOf(w / ref.width.toFloat(), h / ref.height.toFloat())
                    View3(m.camera, w, h, ref.scale * k, w / 2f, h / 2f)
                }
            }
            val f = Renderer.render(mm, view, RenderOptions(textures = textures::cached, supersample = ss, ground = e.ground, shadow = e.shadow, background = bg, style = _style.value))
            android.graphics.Bitmap.createBitmap(f.color, w, h, android.graphics.Bitmap.Config.ARGB_8888)
        }
    }

    override suspend fun saveImage(e: ImageExport, target: com.karapp.drawguidance.data.images.SaveTarget): String? {
        val repo = images ?: return null
        val m = _model.value ?: return null
        val bmp = renderImage(e) ?: return null
        if (e.tiff) {
            // v59 C4 TIFF
            return try {
                val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
                repo.saveTiff(px, bmp.width, bmp.height, m.name, "model3d:${m.id}", target).uri
            } finally { bmp.recycle() }
        }
        return try {
            val format = if (e.jpeg) com.karapp.drawguidance.data.settings.ImageFormat.JPEG else com.karapp.drawguidance.data.settings.ImageFormat.PNG
            repo.saveBitmap(bmp, m.name, "model3d:${m.id}", format, target = target).uri
        } finally {
            bmp.recycle()
        }
    }

    override fun message(text: String) { _events.tryEmit(SketchEvent.Message(text)) }

    // ------------------------------------------------------------------------------------------ tuvale ekle

    /**
     * v56 aşama 12 "Tuvale ekle": çizim saydam arka planla PNG olarak çizilir ve [canvasId] tuvaline bırakılır; tuval
     * açılınca sayfanın ortasına resim elemanı olarak eklenir.
     */
    fun addToCanvas(canvasId: String, side: Int = CANVAS_SIDE) {
        viewModelScope.launch {
            val e = ImageExport(size = side, background = 0, ground = false, shadow = false, fit = true, edges = _model.value?.scene?.edges ?: true)
            val bmp = renderImage(e) ?: return@launch
            val bytes = withContext(Dispatchers.IO) {
                java.io.ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            }
            bmp.recycle()
            com.karapp.drawguidance.data.clipboard.CanvasImageInbox.post(canvasId, bytes)
            _events.emit(SketchEvent.AddedToCanvas(canvasId))
        }
    }

    // ------------------------------------------------------------------------------------------ dönen video

    /**
     * v56 aşama 13 dönen video: kamera modelin çevresinde bir tur atar. [gif] true ise 480 px GIF (saf Kotlin), değilse
     * 1080p 30 fps MP4 (MediaCodec). [speed] 0.5/1/2. Dosya [outDir]'e yazılır, galeriye de kopyalanır.
     */
    fun exportVideo(gif: Boolean, speed: Float, outDir: java.io.File, context: android.content.Context? = null) =
        exportVideo(gif, 360, (com.karapp.drawguidance.content.model3d.OrbitTrack.SECONDS / speed.coerceIn(0.5f, 4f)).toInt().coerceIn(1, com.karapp.drawguidance.content.model3d.OrbitTrack.MAX_SECONDS), outDir, context)

    /** v56 K9 madde 6: kamera [degrees] derece döner, video [seconds] saniye sürer (en çok 10 sn). */
    fun exportVideo(gif: Boolean, degrees: Int, seconds: Int, outDir: java.io.File, context: android.content.Context? = null) =
        exportVideo(com.karapp.drawguidance.content.model3d.VideoSpec(gif, degrees, seconds), outDir, context)

    /** v58 B6.5 dönme ya da sallanma, süre, yumuşak hızlanma, yakınlaşma, saydam arka plan (GIF) ve boyut. */
    fun exportVideo(
        spec: com.karapp.drawguidance.content.model3d.VideoSpec, outDir: java.io.File, context: android.content.Context? = null,
        /** v59 son teslim: kaydedileceği yer (varsayılan: Filmler/DrawGuidance; seçilen klasör ya da tek dosya). */
        target: com.karapp.drawguidance.data.images.SaveTarget = com.karapp.drawguidance.data.images.SaveTarget.Default,
    ) {
        if (_videoProgress.value != null) return
        val m0 = _model.value ?: return
        val m = m0.visibleLayers()
        val gif = spec.gif
        val degrees = spec.degrees
        val seconds = spec.seconds
        _videoProgress.value = 0f
        // v59 son teslim: bütün hazırlık ve çizim ana iş parçacığının dışında (önceden düzleştirme ve sığdırma ana
        // iş parçacığındaydı: uzun beklemede ekran donuyordu); iptal edilebilir
        val job = viewModelScope.launch(Dispatchers.Default, start = kotlinx.coroutines.CoroutineStart.LAZY) {
            var partial: java.io.File? = null
            try {
                textures.preload(textureIds(m))
                val fps = if (gif) GIF_FPS else MP4_FPS
                val n = com.karapp.drawguidance.content.model3d.OrbitTrack.framesFor(fps, seconds)
                val cams = com.karapp.drawguidance.content.model3d.OrbitTrack.path(m.camera, n, degrees.toFloat(), spec.motion, spec.ease, spec.zoom)
                val (w, h) = spec.dimensions
                val bg = if (spec.transparentBackground) 0 else m.scene.background.takeIf { it != 0 } ?: -1
                // v59 madde 5: boya katmanları bir kez düzleştirilir; kareler bütün çekirdeklerde aynı anda çizilir (iş
                // parçacığı sayısı çekirdeğe ve boş belleğe göre), gölge maskesi yarı çözünürlükte
                val baseOpts = RenderOptions(textures = textures::cached, supersample = 1, background = bg, style = _style.value, fastShadow = true)
                val opts = if (com.karapp.drawguidance.content.model3d.PaintLayers3.needsFlatten(m)) baseOpts.withTextures { com.karapp.drawguidance.content.model3d.PaintLayers3.cached(it) ?: textures.cached(it) } else baseOpts
                val mm = com.karapp.drawguidance.content.model3d.PaintLayers3.flattenModel(m.copy(scene = m.scene.copy(background = bg)), opts.textures)
                val view0 = View3.fit(mm, m.camera, w, h, 0.08f)
                fun frame(i: Int): IntArray {
                    val v = View3(cams[i], w, h, view0.scale, view0.centerX, view0.centerY)
                    return Renderer.render(mm, v, opts).color
                }
                val workers = com.karapp.drawguidance.content.model3d.VideoFrames.workersFor(w, h)
                val safe = m0.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "").ifBlank { "3d" }.take(40)
                outDir.mkdirs()
                val file = java.io.File(outDir, "$safe-${System.currentTimeMillis()}.${spec.extension}")
                partial = file
                withContext(Dispatchers.Default) {
                    val job = coroutineContext[kotlinx.coroutines.Job]
                    val cancelled = { job?.isActive == false }
                    val done = java.util.concurrent.atomic.AtomicInteger()
                    fun counted(i: Int): IntArray = frame(i).also { _videoProgress.value = done.incrementAndGet().toFloat() / n }
                    when {
                        gif -> {
                            val g = com.karapp.drawguidance.content.model3d.GifWriter(w, h, delayCs = 100 / fps, transparent = spec.transparentBackground)
                            com.karapp.drawguidance.content.model3d.VideoFrames.render(n, workers, ::counted, cancelled) { _, px -> g.addFrame(px) }
                            file.writeBytes(g.finish())
                        }
                        // v59 C4 PNG dizisi (ZIP) ve HEVC
                        spec.pngSequence -> OrbitMp4.encodePngSequence(file, w, h, n, workers, cancelled, ::counted)
                        else -> OrbitMp4.encode(file, w, h, fps, n, hevc = spec.hevc && OrbitMp4.hevcAvailable(w, h), workers = workers, cancelled = cancelled, frame = ::counted)
                    }
                }
                // Durdurulduysa yarım dosya kaydedilmez
                if (coroutineContext[kotlinx.coroutines.Job]?.isActive == false) throw kotlinx.coroutines.CancellationException("video durduruldu")
                val mime = spec.mime
                // v59 son teslim: seçilen yere yazılır ve Kaydedilenler'e girer (Resimlerim deposu yoksa yalnız galeri)
                val saved = images?.saveVideo(file, m0.name, "model3d:${m0.id}", mime, w, h, target)
                val uri = saved?.uri ?: if (spec.pngSequence) null else context?.let { withContext(Dispatchers.IO) { OrbitMp4.publish(it, file, mime) } }
                _videoSavedAt.value = saved?.location
                _events.emit(SketchEvent.VideoSaved(uri, file, mime))
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) { partial?.delete(); throw t }
                com.karapp.drawguidance.diagnostics.AppLog.e("Sketch3D", "Video yazılamadı", t, userVisible = false)
                message(MSG_VIDEO_FAILED)
            } finally {
                // Durdurulup yenisi başlatıldıysa yenisinin durumuna dokunulmaz
                if (videoJob === coroutineContext[kotlinx.coroutines.Job]) { _videoProgress.value = null; videoJob = null }
            }
        }
        videoJob = job
        job.start()
    }

    @Volatile private var videoJob: kotlinx.coroutines.Job? = null

    /** v59 son teslim: son kaydedilen videonun gösterilen konumu (pencerede). */
    private val _videoSavedAt = MutableStateFlow<String?>(null)
    val videoSavedAt: StateFlow<String?> = _videoSavedAt.asStateFlow()

    /** v59 son teslim: dönen video kaydını durdurur (yarım dosya silinir). */
    fun cancelVideo() {
        // Başlamadan durdurulan işin finally'si çalışmaz: ilerleme burada sıfırlanır
        val j = videoJob ?: return
        videoJob = null
        _videoProgress.value = null
        j.cancel()
    }

    companion object {
        /** v59 son teslim: ana sayfa listesinde 3B çizimin anahtarı. */
        const val RECENT_PREFIX = "sk3:"
        fun recentKey(id: String) = RECENT_PREFIX + id
        private val AUTOSAVE_SCOPE = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + com.karapp.drawguidance.platform.crashGuard + kotlinx.coroutines.Dispatchers.Default)
        const val DEFAULT_NAME = "Yeni 3B çizim"
        const val DEFAULT_LAYER = "L1"
        private const val MAX_HISTORY = 60
        // Metinler arayüzde çevrilir (ui.i18n); burada Türkçe kaynak metin
        const val LAYER_NAME = "Katman %d"
        const val GROUP_NAME = "Grup %d"
        const val PAINT_LAYER_NAME = "Boya %d"
        /** v59 C5 örnek model paketlerinin modu ve penceresi (sunucuda `Dist.MODE_WINDOWS`). */
        const val MSG_PROJECT_NONE = "Fotoğraf modelin görünen yerine düşmedi"
        const val MASK_NAME = "%s maskesi"
        const val MSG_LAYER_GROUP = "Grup katmanına çizilmez; içindeki bir katmanı seçin"
        const val MSG_SNAP_POINT = "Düzlem noktaya taşındı"
        const val MSG_SNAP_FACE = "Düzlem yüze yapıştı"
        const val MSG_SNAP_NONE = "Yüze, çizgi ucuna ya da kesişime dokunun"
        const val MSG_LAYER_LOCKED = "Katman kilitli"
        const val MSG_LAYER_HIDDEN = "Katman gizli"
        const val GPU_FALLBACK = "Ekran kartı çizimi açılamadı; yazılımla çiziliyor"
        const val MSG_FILL_NONE = "Doldurmak için kapalı bir çizginin içine dokunun ya da bir alan çizin"
        const val MSG_VIDEO_FAILED = "Video kaydedilemedi"
        const val MSG_IMPORT_FAILED = "Model açılamadı: {0}"
        const val MSG_EXPORT_FAILED = "Model dışa aktarılamadı: {0}"
        const val MSG_IMPORT_NONE = "Dosya seçilmedi"
        const val FILL_NAME = "Dolgu"
        const val SURFACE_PLANE = "surface"
        /** GENİŞ fırçanın kalınlık katı. */
        const val WIDE_SCALE = 2.6f
        /** v58 hız 1 sayılan örnekler arası uzaklık (px). */
        const val SPEED_PX = 40f
        private const val MIN_LASSO_AREA = 400f
        const val CANVAS_SIDE = 1024
        const val GIF_SIDE = 480
        const val GIF_FPS = 20
        const val MP4_W = 1920
        const val MP4_H = 1080
        const val MP4_FPS = 30
    }
}
