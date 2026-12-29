package com.karapp.drawguidance.ui.screens.canvasedit.state

import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.TimeLapse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * v59 K14d animasyon yardımcısı: açık/kapalı, oturumluk ayarlar, oynatma ve GIF/MP4 dışa aktarma. Kareler açık
 * sayfanın katmanlarıdır ([AnimationAssist]); etkin kare etkin katmandır. Oynatma katmanları değiştirmez, yalnız
 * ekranda gösterilen kareyi ([playFrame]) değiştirir.
 */
class AnimationController(
    private val store: EditorStore,
    private val host: EditorHost,
    private val imagesRepository: ImagesRepository,
    private val layerOps: LayerController,
) {
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _settings = MutableStateFlow(AnimationAssist.Settings())
    val settings: StateFlow<AnimationAssist.Settings> = _settings.asStateFlow()

    /** Oynatılırken gösterilen kare (null: oynatılmıyor, etkin kare gösterilir). */
    private val _playFrame = MutableStateFlow<Int?>(null)
    val playFrame: StateFlow<Int?> = _playFrame.asStateFlow()

    private var playJob: Job? = null

    private fun layers(): List<Layer> = store.canvas.value?.layers ?: listOf(Layer.Default)

    fun setEnabled(on: Boolean) {
        if (!on) stop()
        _enabled.value = on
    }

    fun toggle() = setEnabled(!_enabled.value)

    fun update(settings: AnimationAssist.Settings) { _settings.value = settings.normalized() }

    fun frameCount(): Int = AnimationAssist.frameIndices(layers().size, _settings.value).size

    /** Etkin kare (0'dan). */
    fun currentFrame(): Int = AnimationAssist.frameOf(layers(), store.activeLayer.value, _settings.value)

    /** Ekranda gösterilecek katmanlar (kapalıyken aynı liste). */
    fun displayLayers(layers: List<Layer>, active: String?, playing: Int?): List<Layer> {
        if (!_enabled.value) return layers
        val s = _settings.value
        val frame = playing ?: AnimationAssist.frameOf(layers, active, s)
        // Oynatırken soğan kabuğu gösterilmez
        return AnimationAssist.displayLayers(layers, frame, s, onion = playing == null)
    }

    /** [index]. kareye geçer (etkin katman olur). */
    fun select(index: Int) {
        val ls = layers()
        val frames = AnimationAssist.frameIndices(ls.size, _settings.value)
        val i = frames.getOrNull(index) ?: return
        layerOps.setActive(ls[i].id)
    }

    fun step(delta: Int) {
        val n = frameCount()
        if (n == 0) return
        select(((currentFrame() + delta) % n + n) % n)
    }

    fun addFrame(prefix: String): String = layerOps.addFrame(prefix)

    fun duplicateFrame(): String? = layerOps.duplicate(store.activeLayer.value)

    fun play() {
        if (playJob?.isActive == true) return
        val n = frameCount()
        if (n < 2) return
        playJob = host.scope.launch {
            var tick = 0
            val loop = _settings.value.loop
            // Etkin kareden başlar
            val start = AnimationAssist.sequence(n, loop).indexOf(currentFrame()).coerceAtLeast(0)
            while (isActive) {
                val s = _settings.value
                val count = frameCount()
                if (count < 2) break
                _playFrame.value = AnimationAssist.playFrame(start + tick, count, s.loop)
                if (AnimationAssist.finished(start + tick, count, s.loop)) break
                delay(1000L / s.fps.coerceIn(AnimationAssist.MIN_FPS, AnimationAssist.MAX_FPS))
                tick++
            }
            _playFrame.value = null
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _playFrame.value = null
    }

    fun togglePlay() { if (playJob?.isActive == true) stop() else play() }

    // --- Dışa aktarma ---

    private val _export = MutableStateFlow<V40ExportController.TimeLapseState>(V40ExportController.TimeLapseState.Idle)
    val export: StateFlow<V40ExportController.TimeLapseState> = _export.asStateFlow()

    @Volatile private var cancel = false

    /** Varsayılan kayıt yeri (gösterilen). */
    fun locationLabel(mime: String): String = imagesRepository.mediaLocationLabel(mime)

    fun export(format: TimeLapse.Format, maxSide: Int, fileName: String, target: com.karapp.drawguidance.data.images.SaveTarget = com.karapp.drawguidance.data.images.SaveTarget.Default) {
        val current = store.canvas.value ?: return
        if (_export.value is V40ExportController.TimeLapseState.Exporting) return
        if (frameCount() == 0) return
        cancel = false
        _export.value = V40ExportController.TimeLapseState.Exporting(0f)
        val s = _settings.value
        host.scope.launch {
            var lastShown = -1
            _export.value = try {
                val r = imagesRepository.exportAnimation(current, s, format, maxSide, fileName, target, progress = { p ->
                    val pct = (p * 100).toInt()
                    if (pct != lastShown) { lastShown = pct; _export.value = V40ExportController.TimeLapseState.Exporting(p) }
                }, cancelled = { cancel })
                if (r == null) V40ExportController.TimeLapseState.Cancelled
                else V40ExportController.TimeLapseState.Done(r)
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                com.karapp.drawguidance.diagnostics.AppLog.e("Animation", "Animasyon yazılamadı", e, userVisible = true)
                V40ExportController.TimeLapseState.Failed
            }
        }
    }

    fun cancelExport() { cancel = true }

    fun dismissExport() { if (_export.value !is V40ExportController.TimeLapseState.Exporting) _export.value = V40ExportController.TimeLapseState.Idle }
}
