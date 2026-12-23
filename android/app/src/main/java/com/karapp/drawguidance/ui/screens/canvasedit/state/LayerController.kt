package com.karapp.drawguidance.ui.screens.canvasedit.state

import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.Layers
import java.util.UUID

/**
 * Katmanlar: ekleme (yeni katman en üste eklenir ve etkin olur; eski katmanlar etkilenmez), silme (içindekilerle),
 * yeniden adlandırma, sıra değiştirme, gizleme ve kilitleme, seçili elemanları başka katmana taşıma. Yeni elemanlar
 * etkin katmana eklenir ([EditorStore.commit]). Her işlem geri alınabilir.
 */
class LayerController(private val store: EditorStore) {

    val active get() = store.activeLayer

    private fun layers(): List<Layer> = store.canvas.value?.layers ?: listOf(Layer.Default)

    fun setActive(id: String) {
        // v64 K3 grup çizim almaz: en üstteki alt katmanı etkin olur
        val target = com.karapp.drawguidance.data.model.LayerTree.drawable(layers(), id) ?: return
        val layer = layers().firstOrNull { it.id == target } ?: return
        store.activeLayer.value = layer.id
        if (store.maskEdit.value != layer.id) store.maskEdit.value = null
    }

    // --- v59 K14b katman maskesi ---

    /** Maskesi düzenlenen katman (null: içerik çiziliyor). */
    val maskEdit get() = store.maskEdit

    /** Maskesi olan katmanlar (geçerli belgenin bütün sayfalarında). */
    fun withMask(): Set<String> {
        val canvas = store.canvas.value ?: return emptySet()
        val current = layers()
        return canvas.pages.flatMapTo(HashSet()) { Layers.withMask(it, current) }
    }

    /**
     * Katmanın maskesini düzenlemeye başlar (maske yoksa ilk çizgiyle oluşur): katman etkin olur, maske kapalıysa açılır.
     * Bundan sonra çizilen fırça izleri ve silgiler maskeye gider.
     */
    fun editMask(id: String) {
        val layer = layers().firstOrNull { it.id == id } ?: return
        if (layer.locked) return
        store.activeLayer.value = id
        if (layer.maskOff) store.commitLayers(layers().map { if (it.id == id) it.copy(maskOff = false) else it })
        store.maskEdit.value = id
        store.select(emptySet())
    }

    /** Maske düzenlemesini bitirir (çizim yeniden katmanın içeriğine gider). */
    fun endMaskEdit() { store.maskEdit.value = null }

    /** Maskeyi devre dışı bırakır ya da yeniden uygular (çizgileri saklanır). */
    fun toggleMaskOff(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(maskOff = !it.maskOff) else it })
        if (store.maskEdit.value == id) store.maskEdit.value = null
    }

    /** Katmanın maskesini (bütün sayfalarda) siler; geri alınabilir. */
    fun deleteMask(id: String) {
        val canvas = store.canvas.value ?: return
        val current = layers()
        val pages = Layers.dropMask(canvas.pages, id, current)
        store.commitLayers(current.map { if (it.id == id) it.copy(maskOff = false) else it }, pages)
        if (store.maskEdit.value == id) store.maskEdit.value = null
        store.select(emptySet())
    }

    /** Yeni katman en üste eklenir ve etkin olur. */
    fun add(): String {
        val current = layers()
        val names = current.map { it.name }.toSet()
        var n = current.size + 1
        while (com.karapp.drawguidance.i18n.I18n.trf("Katman {0}", n) in names) n++
        val layer = Layer(UUID.randomUUID().toString(), com.karapp.drawguidance.i18n.I18n.trf("Katman {0}", n))
        store.commitLayers(current + layer)
        store.activeLayer.value = layer.id
        return layer.id
    }

    /** v64 K4c sanatsal çizimde yeni vektör katmanı ("Vektör n"); etkin olur. */
    fun addVector(): String {
        val current = layers()
        val names = current.map { it.name }.toSet()
        var n = current.count { it.vector } + 1
        while (com.karapp.drawguidance.i18n.I18n.trf("Vektör {0}", n) in names) n++
        val layer = Layer(UUID.randomUUID().toString(), com.karapp.drawguidance.i18n.I18n.trf("Vektör {0}", n), vector = true)
        store.commitLayers(current + layer)
        store.activeLayer.value = layer.id
        return layer.id
    }

    /** v64 K4c katman türünü değiştirir (boya ↔ vektör); var olan çizimler olduğu gibi kalır. */
    fun setVector(id: String, vector: Boolean) {
        val current = layers()
        if (current.none { it.id == id && !it.group }) return
        store.commitLayers(current.map { if (it.id == id) it.copy(vector = vector) else it })
    }

    /** v64 K4c referans katmanı: en üstte, yarı saydam ve kilitli ("Referans"); varsa onu döndürür. */
    fun referenceLayer(name: String): String {
        val current = layers()
        current.firstOrNull { it.name == name && it.locked }?.let { return it.id }
        val layer = Layer(UUID.randomUUID().toString(), name, locked = true, opacity = 0.5f)
        store.commitLayers(current + layer)
        return layer.id
    }

    /** v59 K14d animasyon: etkin katmanın hemen üstüne boş kare katmanı ("Kare n"); yeni kare etkin olur. */
    fun addFrame(prefix: String): String {
        val current = layers()
        val at = current.indexOfFirst { it.id == store.activeLayer.value }.let { if (it < 0) current.lastIndex else it } + 1
        val layer = Layer(UUID.randomUUID().toString(), com.karapp.drawguidance.data.model.AnimationAssist.nextFrameName(prefix, current))
        store.commitLayers(current.toMutableList().apply { add(at.coerceIn(0, size), layer) })
        store.activeLayer.value = layer.id
        store.select(emptySet())
        return layer.id
    }

    /** Katmanı içindeki elemanlarla siler (en az bir katman kalır). v64 K3 grup alt katmanlarıyla silinir. */
    fun remove(id: String) {
        val current = layers()
        val gone = com.karapp.drawguidance.data.model.LayerTree.subtree(current, id).ifEmpty { setOf(id) }
        if (current.count { it.id !in gone && !it.group } < 1) return
        val canvas = store.canvas.value ?: return
        val pages = canvas.pages.map { page -> page.filterNot { Layers.of(it, current) in gone } }
        val remaining = current.filterNot { it.id in gone }
        // İlk katman silinirse yeni ilk katmanın elemanları kimliksiz (ilk katman) sayılır: kimlikler korunur
        store.commitLayers(remaining, pages)
        if (store.activeLayer.value in gone) store.activeLayer.value = remaining.lastOrNull { !it.group }?.id ?: remaining.last().id
        store.select(emptySet())
    }

    fun rename(id: String, name: String) {
        if (name.isBlank()) return
        store.commitLayers(layers().map { if (it.id == id) it.copy(name = name.trim()) else it }, coalesce = "layer-name-$id")
    }

    fun toggleVisible(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(visible = !it.visible) else it })
        store.select(store.selection)
    }

    fun toggleLocked(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(locked = !it.locked) else it })
        store.select(store.selection)
    }

    /** v56 katman opaklığı (0..1); kaydırırken tek geri alma adımı. */
    fun setOpacity(id: String, opacity: Float) {
        val v = opacity.coerceIn(0f, 1f)
        store.commitLayers(layers().map { if (it.id == id) it.copy(opacity = v) else it }, coalesce = "layer-opacity-$id")
    }

    /** v56 katman karışım modu. */
    fun setBlend(id: String, blend: com.karapp.drawguidance.data.model.LayerBlend) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(blend = blend) else it })
    }

    /** v56 alfa kilidi: açıkken bu katmana çizilen fırça izleri yalnız katmanın boyalı yerlerinde görünür. */
    fun toggleAlphaLock(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(alphaLock = !it.alphaLock) else it })
    }

    /** v56 alttakine kırp (en alttaki katmanda etkisiz). */
    fun toggleClip(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(clipToBelow = !it.clipToBelow) else it })
    }

    /** Katmanı bir üste (+1) ya da alta (-1) taşır; çizimler yeni sıraya göre dizilir. */
    fun move(id: String, direction: Int) {
        if (com.karapp.drawguidance.data.model.LayerTree.hasTree(layers())) {
            com.karapp.drawguidance.data.model.LayerTree.move(layers(), id, direction)?.let { commitTree(it) }
            return
        }
        val current = layers().toMutableList()
        val i = current.indexOfFirst { it.id == id }
        val j = i + direction
        if (i < 0 || j !in current.indices) return
        val canvas = store.canvas.value ?: return
        val firstBefore = current.first().id
        val layer = current.removeAt(i)
        current.add(j, layer)
        // İlk katman değişirse "kimliksiz" (ilk katman) elemanlar eski ilk katmanın kimliğini açıkça alır
        val pages = if (current.first().id != firstBefore) {
            canvas.pages.map { page -> page.map { s -> if (s.layerId == null || s.layerId == "") s.copy(layerId = firstBefore) else s } }
        } else canvas.pages
        store.commitLayers(current, pages)
    }

    /** Seçili elemanları [id] katmanına taşır. */
    fun moveSelectionTo(id: String) {
        val ids = store.selection
        if (ids.isEmpty()) return
        val canvas = store.canvas.value ?: return
        val target = layers().firstOrNull { it.id == id } ?: return
        if (target.locked || !target.visible) return
        val first = layers().first().id
        val pages = canvas.pages.mapIndexed { index, page ->
            if (index != canvas.currentPage) page
            else page.map { s -> if (s.id in ids) s.copy(layerId = if (id == first) null else id) else s }
        }
        store.commitLayers(layers(), pages)
        store.select(ids)
    }

    /** v56 aşama 7: katmanı çoğalt (hemen üstte "<ad> (kopya)", bütün sayfalardaki elemanlar yeni kimlikle); yeni katman etkin olur. */
    fun duplicate(id: String): String? {
        val canvas = store.canvas.value ?: return null
        val layer = layers().firstOrNull { it.id == id } ?: return null
        val copyId = UUID.randomUUID().toString()
        val (outLayers, pages) = com.karapp.drawguidance.data.model.LayerOps.duplicate(
            layers(), canvas.pages, id, copyId, layer.name + com.karapp.drawguidance.i18n.I18n.tr(" (kopya)"),
        ) { UUID.randomUUID().toString() }
        store.commitLayers(outLayers, pages)
        store.activeLayer.value = copyId
        store.select(emptySet())
        return copyId
    }

    /** v56 aşama 7: katmanları vektör olarak birleştirir (en üstteki seçili katmanın yerinde; tek geri alma adımı). */
    fun mergeVector(ids: Set<String>): Boolean {
        val canvas = store.canvas.value ?: return false
        val current = layers()
        if (current.count { it.id in ids } < 2) return false
        val target = current.last { it.id in ids }
        val (outLayers, pages) = com.karapp.drawguidance.data.model.LayerOps.mergeVector(current, canvas.pages, ids)
        store.commitLayers(outLayers, pages)
        store.activeLayer.value = target.id
        store.select(emptySet())
        return true
    }

    /**
     * v56 aşama 7: birleştirmenin resimli hali. [images] sayfa başına seçili katmanların resme çevrilmiş hali (yoksa
     * null); seçili katmanların elemanları kalkar, resim hedef katmana girer, hedef katman Normal ve opaklık 1 olur.
     */
    fun mergeRaster(ids: Set<String>, images: List<com.karapp.drawguidance.data.model.Stroke?>): Boolean {
        val canvas = store.canvas.value ?: return false
        val current = layers()
        if (current.count { it.id in ids } < 2) return false
        val target = current.last { it.id in ids }
        val outLayers = current.filter { it.id !in ids || it.id == target.id }
            .map { if (it.id == target.id) it.copy(opacity = 1f, blend = com.karapp.drawguidance.data.model.LayerBlend.NORMAL, alphaLock = false, clipToBelow = false) else it }
        val pages = canvas.pages.mapIndexed { i, page ->
            val kept = page.filterNot { Layers.of(it, current) in ids }
            val img = images.getOrNull(i)
            if (img == null) kept else kept + img.copy(layerId = target.id, order = kept.size)
        }
        store.commitLayers(outLayers, pages)
        store.activeLayer.value = target.id
        store.select(emptySet())
        return true
    }

    // --- v64 K3 katman hiyerarşisi ---

    /** Yeni sıra ile kaydeder; ilk katman değişirse kimliksiz (ilk katman) elemanlar eski ilk katmanın kimliğini alır. */
    private fun commitTree(next: List<Layer>) {
        val current = layers()
        val canvas = store.canvas.value ?: return
        val firstBefore = current.first().id
        val pages = if (next.first().id != firstBefore) {
            canvas.pages.map { page -> page.map { s -> if (s.layerId == null || s.layerId == "") s.copy(layerId = firstBefore) else s } }
        } else canvas.pages
        store.commitLayers(next, pages)
    }

    /** Katmanı yeni bir gruba alır ("Grup n"). */
    fun group(id: String): String? {
        val current = layers()
        val names = current.map { it.name }.toSet()
        var n = current.count { it.group } + 1
        while (com.karapp.drawguidance.i18n.I18n.trf("Grup {0}", n) in names) n++
        val gid = UUID.randomUUID().toString()
        val next = com.karapp.drawguidance.data.model.LayerTree.group(current, id, gid, com.karapp.drawguidance.i18n.I18n.trf("Grup {0}", n))
        if (next === current) return null
        commitTree(next)
        return gid
    }

    /** Grubu çözer (alt katmanlar kalır). */
    fun ungroup(id: String) {
        val next = com.karapp.drawguidance.data.model.LayerTree.ungroup(layers(), id)
        if (next !== layers()) commitTree(next)
    }

    /** Katmanı gruptan çıkarır. */
    fun leaveGroup(id: String) {
        val next = com.karapp.drawguidance.data.model.LayerTree.leave(layers(), id)
        if (next !== layers()) commitTree(next)
    }

    /** Katmanı komşu gruba ekler ([up]: üstteki grup). */
    fun enterGroup(id: String, up: Boolean): Boolean {
        val next = com.karapp.drawguidance.data.model.LayerTree.enter(layers(), id, up) ?: return false
        commitTree(next)
        return true
    }

    /** Grubu panelde açar ya da kapatır (geri alma geçmişine girer). */
    fun toggleCollapsed(id: String) {
        store.commitLayers(layers().map { if (it.id == id) it.copy(collapsed = !it.collapsed) else it })
    }
}
