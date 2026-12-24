package com.karapp.drawguidance.ui.screens.canvasedit.state

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.karapp.drawguidance.content.library.science.ParamApply
import com.karapp.drawguidance.content.library.science.ParamError
import com.karapp.drawguidance.content.library.science.ParamModel
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * v45 parametreli şekillerin (fizik, geometri, molekül…) düzenlenmesi: Düzenle'de açılan değer/formül penceresinin
 * işleri ve şekil üstündeki tutamaklar. Değerler elemanın kendi kaydında (ShapeSpec.params) saklanır; her değişiklik
 * şekli bulunduğu kutuda yeniden kurar (köşedeki formül yazısı da güncellenir). Hatalı formül uygulanmaz, son geçerli
 * çizim kalır, hata [error] ile gösterilir.
 */
class ParamShapeController(
    private val store: EditorStore,
    private val selected: () -> Stroke?,
) {
    private val _error = MutableStateFlow<ParamError?>(null)
    /** Son formül uygulamasının hatası (yoksa null). */
    val error: StateFlow<ParamError?> = _error.asStateFlow()

    fun clearError() { _error.value = null; _lastInput.value = "" }

    private val _lastInput = MutableStateFlow("")
    /** v64 K9 hatalı uygulanan son metin (hata kutusunda sorunlu bölüm altı çizili gösterilir). */
    val lastInput: StateFlow<String> = _lastInput.asStateFlow()

    /** Seçili şeklin modeli (parametreli değilse null). */
    fun model(stroke: Stroke? = selected()): ParamModel? = stroke?.shape?.kind?.let { ShapeRegistry.paramModel(it) }

    /** Seçili şeklin kayıttaki değerleri. */
    fun raw(stroke: Stroke? = selected()): Map<String, String> = stroke?.shape?.params.orEmpty()

    /** Formül alanına yazılanı uygular; başarılıysa true. */
    fun applyFormula(text: String): Boolean {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        val stroke = selected() ?: return false
        val model = model(stroke) ?: return false
        return when (val r = model.apply(raw(stroke), text)) {
            is ParamApply.Ok -> { _error.value = null; commit(stroke, r.params); true }
            is ParamApply.Failed -> { _lastInput.value = text; _error.value = r.error; false }
        }
    }

    /** Tek sayısal değer (alan ya da adım düğmesi); birlikte geçersizse uygulanmaz. */
    fun setValue(key: String, value: Double): Boolean {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        val stroke = selected() ?: return false
        val model = model(stroke) ?: return false
        val next = model.setValue(raw(stroke), key, value) ?: return false
        _error.value = null
        commit(stroke, next)
        return true
    }

    /** Metin değeri (ör. molekül görünümü). */
    fun setText(key: String, text: String) {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        val stroke = selected() ?: return
        val model = model(stroke) ?: return
        commit(stroke, model.withText(raw(stroke), key, text))
    }

    /** v64 K13 (F2) gösterilen birim; [name] tabanın kendisiyse eski haline döner. */
    fun setUnit(base: String, name: String) { edit { m, raw -> m.withUnit(raw, base, name) } }

    /** v64 K13 (F2) okları ("a"), adları ("n") ya da değerleri ("v") gizler, gösterir. */
    fun toggleHidden(part: Char) { edit { m, raw -> m.toggleHidden(raw, part) } }

    private fun edit(change: (ParamModel, Map<String, String>) -> Map<String, String>) {
        stopAnim()
        val stroke = selected() ?: return
        val model = model(stroke) ?: return
        _error.value = null
        commit(stroke, change(model, raw(stroke)))
    }

    private fun rebuilt(stroke: Stroke, params: Map<String, String>): Stroke? {
        val spec = stroke.shape ?: return null
        return ShapeFactory.rebuild(stroke, spec.style, spec.graph, params)
    }

    private fun commit(stroke: Stroke, params: Map<String, String>) {
        val current = store.canvas.value ?: return
        if (params == stroke.shape?.params.orEmpty()) return
        val next = rebuilt(stroke, params) ?: return
        store.commit(current.strokes.map { if (it.id == stroke.id) next.copy(order = it.order) else it }, coalesce = "params-${stroke.id}")
        store.select(setOf(stroke.id))
    }

    // --- v64 K10 (F1) canlandırma: zamana bağlı hareket ya da parametre tarama ---

    /** Canlandırma durumu: [sweep] boşsa zamana bağlı hareket; doluysa o parametre aralığında gidip gelir. */
    data class Anim(
        val strokeId: String,
        val playing: Boolean = true,
        val speed: Float = 1f,
        val loop: Boolean = true,
        val trace: Boolean = false,
        val sweep: String? = null,
        /** Geçen süre (s). */
        val t: Double = 0.0,
        /** Bir tur (s). */
        val period: Double = 2.0,
    )

    private val _anim = MutableStateFlow<Anim?>(null)
    val anim: StateFlow<Anim?> = _anim.asStateFlow()
    /** v64 F7 şekillerin bu oturumdaki son canlandırma ayarı (sayfa GIF/MP4 olarak kaydedilirken kullanılır). */
    val lastAnim = HashMap<String, Anim>()
    private var animJob: kotlinx.coroutines.Job? = null
    private val _panel = MutableStateFlow<String?>(null)
    /** Alt paneldeki Canlandır sekmesinin açık olduğu şekil (kapalıysa null). */
    val panel: StateFlow<String?> = _panel.asStateFlow()

    init { store.previewGuard = ::settle }

    private val animScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate + kotlinx.coroutines.SupervisorJob())

    /** Seçili şekil canlandırılabilir mi (hareketi ya da taranacak parametresi var mı). */
    fun canAnimate(stroke: Stroke? = selected()): Boolean {
        val m = model(stroke) ?: return false
        return m.motionPeriod(m.values(raw(stroke))) != null || m.sweepable(m.values(raw(stroke))).isNotEmpty()
    }

    /** Canlandırmayı başlatır: hareketi olan şekilde zaman, yoksa ilk taranabilir parametre. */
    fun startAnim(sweep: String? = null) {
        val stroke = target() ?: return
        val m = model(stroke) ?: return
        val v = m.values(raw(stroke))
        val motion = m.motionPeriod(v)
        val key = sweep ?: if (motion == null) m.sweepable(v).firstOrNull()?.key else null
        if (motion == null && key == null) return
        val prev = _anim.value ?: lastAnim[stroke.id]
        _anim.value = Anim(stroke.id, sweep = key, period = periodOf(key, motion), loop = prev?.loop ?: true, trace = prev?.trace ?: false, speed = prev?.speed ?: 1f)
        frame()
        runClock()
    }

    private fun periodOf(sweep: String?, motion: Double?): Double = if (sweep != null || motion == null) 4.0 else motion.coerceIn(0.3, 30.0)

    /** Panelin şekli; panel kapalıysa seçili şekil. */
    private fun target(): Stroke? = _panel.value?.let { id -> store.canvas.value?.strokes?.firstOrNull { it.id == id } } ?: selected()

    /** v64 Canlandır sekmesini açar ve oynatır (şekil düzenlemeye girilmez). */
    fun openPanel(stroke: Stroke) {
        if (!canAnimate(stroke)) return
        if (_panel.value != stroke.id) stopAnim()
        _panel.value = stroke.id
        startAnim()
    }

    /** Sekme kapanır; şekil eski haline döner. */
    fun closePanel() { stopAnim(); _panel.value = null }

    /** Sekmede gösterilen ayarlar: süren canlandırma ya da (oynamıyorken) son ayarlarla bekleyen hali. */
    fun shown(stroke: Stroke): Anim? {
        _anim.value?.takeIf { it.strokeId == stroke.id }?.let { return it }
        val m = model(stroke) ?: return null
        val v = m.values(raw(stroke))
        val motion = m.motionPeriod(v)
        val last = lastAnim[stroke.id]
        val sweep = last?.sweep?.takeIf { k -> m.sweepable(v).any { it.key == k } } ?: if (motion == null) m.sweepable(v).firstOrNull()?.key ?: return null else null
        return Anim(stroke.id, playing = false, speed = last?.speed ?: 1f, loop = last?.loop ?: true, trace = last?.trace ?: false, sweep = sweep, period = periodOf(sweep, motion))
    }

    /** Ayar değişikliği: canlandırma yoksa bekleyen halinden başlatılır (oynatmadan). */
    private fun change(f: (Anim) -> Anim) {
        val a = _anim.value ?: target()?.let(::shown) ?: return
        _anim.value = f(a)
        if (animJob == null) runClock()
    }

    private fun runClock() {
        animJob?.cancel()
        animJob = animScope.launch {
            var last = android.os.SystemClock.uptimeMillis()
            while (true) {
                kotlinx.coroutines.delay(33)
                val now = android.os.SystemClock.uptimeMillis()
                val a = _anim.value ?: break
                if (a.playing) {
                    var t = a.t + (now - last) / 1000.0 * a.speed
                    if (t >= a.period && !a.loop) { t = a.period; _anim.value = a.copy(t = t, playing = false) } else _anim.value = a.copy(t = t)
                    frame()
                }
                last = now
            }
        }
    }

    /** Döngüsüz bitmiş canlandırma yeniden baştan oynar. */
    fun togglePlay() = change { it.copy(playing = !it.playing, t = if (!it.playing && !it.loop && it.t >= it.period) 0.0 else it.t) }
    fun setSpeed(speed: Float) = change { it.copy(speed = speed) }
    fun toggleLoop() = change { it.copy(loop = !it.loop) }
    fun toggleTrace() { change { it.copy(trace = !it.trace) }; if (store.inPreview) frame() }
    /** Zaman çubuğu: [fraction] 0..1 (bir tur içinde). */
    fun seek(fraction: Float) { change { it.copy(t = it.period * fraction.coerceIn(0f, 1f), playing = false) }; frame() }
    fun setSweep(key: String?) { startAnim(key) }

    /** Durdur: şekil eski haline ve zaman başa döner, sekme ve ayarlar kalır. */
    fun resetAnim() {
        val a = _anim.value ?: return
        _anim.value = a.copy(t = 0.0, playing = false)
        store.endPreview()
    }

    /** Belge değişmeden önce ([EditorStore.previewGuard]): önizleme biter, kare değerleri özgün değerlere çevrilir. */
    private fun settle(pages: List<List<Stroke>>): List<List<Stroke>> {
        if (_anim.value == null || !store.inPreview) return pages
        val shownParams = lastFrame
        val base = origin?.second.orEmpty()
        resetAnim()
        if (shownParams == null) return pages
        return pages.map { page -> page.map { s -> if (s.shape?.params == shownParams) (rebuilt(s, base) ?: s).copy(order = s.order) else s } }
    }

    /** Canlandırmayı bitirir; şekil eski haline döner. */
    fun stopAnim() {
        animJob?.cancel(); animJob = null
        _anim.value?.let { lastAnim[it.strokeId] = it }
        if (_anim.value != null) { _anim.value = null; store.endPreview() }
    }

    /** "Bu kareyi sabitle": o anki görünüm şekle yazılır (canlandırma biter; geri alınabilir). */
    fun freezeFrame() {
        val a = _anim.value ?: return
        val values = frameParams(a) ?: return
        stopAnim()
        val stroke = store.canvas.value?.strokes?.firstOrNull { it.id == a.strokeId } ?: return
        commit(stroke, values)
    }

    /** O anki karenin değerleri. */
    private fun frameParams(a: Anim): Map<String, String>? {
        val stroke = (store.canvas.value?.strokes)?.firstOrNull { it.id == a.strokeId } ?: return null
        val m = model(stroke) ?: return null
        val base = originalRaw(a.strokeId) ?: raw(stroke)
        if (a.sweep != null) {
            val d = m.def(a.sweep) ?: return null
            // 0 → en küçük → en büyük → en küçük (gidip gelir)
            val phase = (a.t % a.period) / a.period
            val tri = if (phase < 0.5) phase * 2 else 2 - phase * 2
            return base + (a.sweep to com.karapp.drawguidance.content.library.science.ParamModel.store(m.sweepRange(d, m.values(base)).let { (lo, hi) -> lo + (hi - lo) * tri }))
        }
        return base + (com.karapp.drawguidance.content.library.science.ParamValues.TIME to com.karapp.drawguidance.content.library.science.ParamModel.store(a.t)) +
            (if (a.trace) mapOf(com.karapp.drawguidance.content.library.science.ParamValues.TRACE to "1") else emptyMap())
    }

    private var lastFrame: Map<String, String>? = null
    private var origin: Pair<String, Map<String, String>>? = null
    private fun originalRaw(id: String): Map<String, String>? = origin?.takeIf { it.first == id }?.second

    private fun frame() {
        val a = _anim.value ?: return
        val base = if (store.inPreview) null else store.canvas.value
        if (base != null) origin = a.strokeId to (base.strokes.firstOrNull { it.id == a.strokeId }?.shape?.params.orEmpty())
        val stroke = (store.canvas.value?.strokes)?.firstOrNull { it.id == a.strokeId } ?: return
        val params = frameParams(a) ?: return
        val next = rebuilt(stroke, params) ?: return
        lastFrame = next.shape?.params
        val all = store.canvas.value?.strokes ?: return
        store.previewStrokes(all.map { if (it.id == a.strokeId) next.copy(order = it.order) else it })
    }

    // --- Tutamaklar ---

    /** Tutamakların tuvaldeki yerleri (anahtar → nokta). */
    fun handles(stroke: Stroke? = selected()): List<Pair<String, Offset>> {
        val s = stroke ?: return emptyList()
        val model = model(s) ?: return emptyList()
        val box = ShapeFactory.box(s) ?: return emptyList()
        return model.unitHandles(raw(s)).map { h -> h.key to Offset(box.left + h.x * box.width, box.top + h.y * box.height) }
    }

    private var dragKey: String? = null
    private var dragBox: Rect? = null
    private var dragRaw: Map<String, String> = emptyMap()

    /** Sürükleme bir tutamaktan mı başlıyor? */
    fun beginDrag(point: Offset, tolerance: Float): Boolean {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        dragKey = null
        val stroke = selected() ?: return false
        val hit = handles(stroke).minByOrNull { (it.second - point).getDistance() } ?: return false
        if ((hit.second - point).getDistance() > tolerance * 2.2f) return false
        dragKey = hit.first
        dragBox = ShapeFactory.box(stroke)
        dragRaw = raw(stroke)
        return true
    }

    /** Sürüklemenin vardığı noktadaki değerler (değişmezse null); hep başlangıç değerlerine ve kutusuna göre. */
    private fun dragged(to: Offset): Map<String, String>? {
        val key = dragKey ?: return null
        val box = dragBox ?: return null
        val model = model() ?: return null
        val ux = (to.x - box.left) / box.width.coerceAtLeast(1e-3f)
        val uy = (to.y - box.top) / box.height.coerceAtLeast(1e-3f)
        return model.dragUnit(dragRaw, key, ux, uy)
    }

    fun dragPreview(to: Offset): Stroke? {
        val stroke = selected() ?: return null
        val next = dragged(to) ?: return null
        return rebuilt(stroke, next)
    }

    fun endDrag(to: Offset) {
        val stroke = selected()
        val next = dragged(to)
        dragKey = null
        if (stroke != null && next != null) { _error.value = null; commit(stroke, next) }
    }
}
