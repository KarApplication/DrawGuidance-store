package com.karapp.drawguidance.ui.screens.canvasedit.state

import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.images.PageAnimExport
import com.karapp.drawguidance.data.model.Layers
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.data.settings.EditorPrefsStore
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** v64 K13 (fen planı F7) sayfayı canlandırmalarıyla GIF/MP4 kaydetme: şekil listesi, ayarlar, tahmini boyut ve ilerleme. */
class PageAnimController(
    private val store: EditorStore,
    private val host: EditorHost,
    private val images: ImagesRepository,
    private val prefs: EditorPrefsStore,
    /** Oynayan canlandırmayı durdurur (şekil eski haline döner) ve şekillerin bu oturumdaki son oynatma ayarlarını verir. */
    private val played: () -> Map<String, ParamShapeController.Anim>,
) {
    /** "Canlandırmalar eklensin mi?" */
    enum class Choice { ALL, NONE, PICK }

    sealed interface State {
        data object Idle : State
        data class Exporting(val progress: Float) : State
        data class Done(val saved: List<ImagesRepository.SavedMedia>, val result: PageAnimExport.Result, val mime: String) : State
        data object Failed : State
        data object Cancelled : State
    }

    data class Ui(
        val options: PageAnimExport.Options = PageAnimExport.Options(),
        /** Sayfa sırası → canlandırılabilir şekiller. */
        val items: Map<Int, List<PageAnim.Item>> = emptyMap(),
        val choice: Choice = Choice.ALL,
        /** Soru gösterilsin mi ("bir daha sorma" ile kapanır). */
        val ask: Boolean = true,
        val allPages: Boolean = false,
        val selectionOnly: Boolean = false,
        val hasSelection: Boolean = false,
        val estimate: PageAnimExport.Estimate? = null,
    ) {
        /** Bu kayda giren sayfalardaki şekiller. */
        val listed: List<PageAnim.Item> get() = if (allPages) items.toSortedMap().values.flatten() else items[options.pages.firstOrNull() ?: 0].orEmpty()
        /** Kayıtta hareket var mı. */
        val moves: Boolean get() = choice != Choice.NONE && listed.any { choice == Choice.ALL || it.include }
    }

    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui.asStateFlow()
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()
    @Volatile private var cancel = false
    private var guess: Job? = null

    /** Tuvalde canlandırılabilir bir ders şekli var mı. */
    fun available(): Boolean = store.canvas.value?.let { c -> c.pages.ifEmpty { listOf(c.strokes) }.any { p -> p.any { s -> s.shape?.let { spec -> ShapeRegistry.paramModel(spec.kind)?.let { PageAnim.item(s.id, it, spec.params.orEmpty()) } } != null } } } ?: false

    /** Kaydet sekmesi açılınca: şekiller yeniden okunur, daha önceki ayarlar korunur. */
    fun refresh() {
        if (_state.value is State.Failed) dismiss()
        val settings = played()
        val c = store.canvas.value ?: return
        val old = _ui.value.items.values.flatten().associateBy { it.id }
        val pages = c.pages.ifEmpty { listOf(c.strokes) }
        val items = pages.mapIndexed { i, p ->
            i to Layers.visible(p, c.layers).mapNotNull { s ->
                val spec = s.shape ?: return@mapNotNull null
                val m = ShapeRegistry.paramModel(spec.kind) ?: return@mapNotNull null
                val raw = spec.params.orEmpty()
                val fresh = PageAnim.item(s.id, m, raw) ?: return@mapNotNull null
                val was = old[s.id]?.takeIf { it.raw == raw }
                val a = settings[s.id]
                was ?: if (a == null) fresh else fresh.copy(speed = a.speed.toDouble(), loop = a.loop, trace = a.trace, sweep = if (a.sweep != null) a.sweep else fresh.sweep)
            }
        }.toMap().filterValues { it.isNotEmpty() }
        val sel = store.selection.isNotEmpty()
        _ui.value = _ui.value.copy(
            items = items, hasSelection = sel, selectionOnly = _ui.value.selectionOnly && sel, choice = runCatching { Choice.valueOf(prefs.pageAnimChoice) }.getOrDefault(Choice.ALL), ask = prefs.pageAnimAsk,
            options = _ui.value.options.copy(pages = listOf(c.currentPage)),
        )
        estimate()
    }

    private fun set(change: (Ui) -> Ui) { _ui.value = change(_ui.value); estimate() }

    fun options(change: (PageAnimExport.Options) -> PageAnimExport.Options) = set { it.copy(options = change(it.options)) }

    /** Biçim değişince kenar o biçimin seçeneklerine uyar. */
    fun format(f: TimeLapse.Format) = options { o -> o.copy(format = f, side = if (f == TimeLapse.Format.GIF) 480 else 720, fps = if (f == TimeLapse.Format.GIF) 15 else 24) }

    fun choose(c: Choice) { prefs.pageAnimChoice = c.name; set { it.copy(choice = c) } }
    fun ask(on: Boolean) { prefs.pageAnimAsk = on; _ui.value = _ui.value.copy(ask = on) }
    fun allPages(on: Boolean) = set { it.copy(allPages = on, selectionOnly = it.selectionOnly && !on) }
    fun selectionOnly(on: Boolean) = set { it.copy(selectionOnly = on && it.hasSelection, allPages = it.allPages && !on) }
    fun item(id: String, change: (PageAnim.Item) -> PageAnim.Item) = set { u -> u.copy(items = u.items.mapValues { (_, l) -> l.map { if (it.id == id) change(it) else it } }) }

    /** Şimdiki ayarlarla yazılacak kayıt. */
    fun request(fileName: String = ""): PageAnimExport.Options? {
        val c = store.canvas.value ?: return null
        val u = _ui.value
        val pages = if (u.allPages) (0 until c.pageCount.coerceAtLeast(1)).toList() else listOf(c.currentPage)
        val crop = if (u.selectionOnly) com.karapp.drawguidance.ui.screens.canvasedit.editor.ElementOps.selectionBounds(c.strokes, store.selection)?.let { b ->
            val m = 16f; listOf((b.left - m).coerceAtLeast(0f), (b.top - m).coerceAtLeast(0f), (b.right + m).coerceAtMost(c.width.toFloat()), (b.bottom + m).coerceAtMost(c.height.toFloat())).takeIf { it[2] - it[0] > 8f && it[3] - it[1] > 8f }
        } else null
        val items = if (u.choice == Choice.NONE) emptyMap() else u.items.mapValues { (_, l) -> l.map { if (u.choice == Choice.ALL) it.copy(include = true) else it } }
        return u.options.copy(pages = pages, crop = crop, items = items, fileName = fileName)
    }

    private fun estimate() {
        guess?.cancel()
        _ui.value = _ui.value.copy(estimate = null)
        if (!_ui.value.moves) return
        guess = host.scope.launch {
            delay(350)
            val c = store.canvas.value ?: return@launch; val o = request() ?: return@launch
            val e = runCatching { images.estimatePageAnim(c, o) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
            _ui.value = _ui.value.copy(estimate = e)
        }
    }

    /** Varsayılan kayıt yeri (gösterilen). */
    fun locationLabel(mime: String): String = images.mediaLocationLabel(mime)

    fun export(fileName: String, target: com.karapp.drawguidance.data.images.SaveTarget = com.karapp.drawguidance.data.images.SaveTarget.Default) {
        val c = store.canvas.value ?: return; val o = request(fileName) ?: return
        if (_state.value is State.Exporting) return
        guess?.cancel(); cancel = false; _state.value = State.Exporting(0f)
        host.scope.launch {
            var shown = -1
            _state.value = try {
                val r = images.exportPageAnim(c, o, target, progress = { p -> val pct = (p * 100).toInt(); if (pct != shown) { shown = pct; _state.value = State.Exporting(p) } }, cancelled = { cancel })
                if (r == null) State.Cancelled else State.Done(r.second, r.first, o.format.mime)
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                com.karapp.drawguidance.diagnostics.AppLog.e("PageAnim", "Sayfa canlandırması yazılamadı", e, userVisible = true)
                State.Failed
            }
        }
    }

    fun cancelExport() { cancel = true }
    fun dismiss() { if (_state.value !is State.Exporting) _state.value = State.Idle }
}
