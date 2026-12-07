package com.karapp.drawguidance.data.share

import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.CollabSync
import com.karapp.drawguidance.data.model.LiveDiff
import com.karapp.drawguidance.data.model.Stroke

/**
 * v59 K23 ortak yayında izleyenin durumu (saf, testli; Swift `CollabGuest`). Düzenleyici ile yayıncı arasında durur:
 *
 * - [local]: düzenleyicinin yeni hali, gösterilen hale ([shown]) göre sayfa sayfa farka çevrilir; her fark bir
 *   [CollabSync.Edit] olarak bekleyenlere eklenir ve yayıncıya gönderilir.
 * - [remote]: yayıncıdan gelen son hal ([host]) üstüne bekleyen değişiklikler eklenir; düzenleyicinin geçmişine
 *   uygulanacak fark, izleyenin kendi gönderdikleri çıkarılarak bulunur.
 * - [ack]: yayıncı değişikliği aldı (ya da reddetti); bekleyenden çıkar.
 *
 * Yalnız aynı yapıdaki (sayfa sayısı, katmanlar, boyut) değişiklikler gönderilir: sayfa ve katman ekleme yayıncıda.
 */
class CollabGuest(private val newId: () -> String = { java.util.UUID.randomUUID().toString() }) {
    var host: CanvasUi? = null
        private set
    var shown: CanvasUi? = null
        private set
    private val pending = mutableListOf<CollabSync.Edit>()
    private val own = HashMap<String, Stroke?>()

    val pendingEdits: List<CollabSync.Edit> get() = pending.toList()

    class Remote(val shown: CanvasUi, val forHistory: Map<Int, LiveDiff.Diff>, val structural: Boolean)

    /** Yayın başı ya da düzenleyici açıldı: yayıncının hali ve düzenleyicinin gösterdiği hal. */
    fun start(hostCanvas: CanvasUi, editor: CanvasUi = hostCanvas) {
        host = hostCanvas
        shown = editor
    }

    fun reset() {
        host = null; shown = null; pending.clear(); own.clear()
    }

    /** Düzenleyicinin yeni hali: gönderilecek değişiklikler (yapı değiştiyse hiçbiri). */
    fun local(editor: CanvasUi): List<CollabSync.Edit> {
        val before = shown ?: return emptyList()
        if (structural(before, editor)) {
            // Sayfa/katman/boyut değişikliği yayıncıda yapılır; gösterilen hal güncellenir, gönderilmez
            shown = editor
            return emptyList()
        }
        val out = ArrayList<CollabSync.Edit>()
        for (i in editor.pages.indices) {
            if (before.pages[i] == editor.pages[i]) continue
            val d = LiveDiff.diff(before.pages[i], editor.pages[i]).copy(order = null)
            if (d.upserts.isEmpty() && d.removed.isEmpty()) continue
            val e = CollabSync.Edit(newId(), i, d)
            out += e
            pending += e
            CollabSync.remember(own, d)
        }
        shown = editor
        return out
    }

    /** Yayıncıdan gelen yeni hal: düzenleyicide gösterilecek hal ve geçmişe uygulanacak farklar. */
    fun remote(frame: CanvasUi, editor: CanvasUi? = shown): Remote {
        val prev = host
        val keepPage = editor?.currentPage ?: frame.currentPage
        val structural = prev == null || editor == null || structural(prev, frame) || structural(editor, frame)
        val pages = frame.pages.mapIndexed { i, p -> CollabSync.rebase(p, pending, i) }
        val hist = HashMap<Int, LiveDiff.Diff>()
        if (!structural && prev != null) {
            for (i in frame.pages.indices) {
                if (prev.pages[i] == frame.pages[i]) continue
                hist[i] = CollabSync.remoteOnly(LiveDiff.diff(prev.pages[i], frame.pages[i]), own)
            }
        }
        val newShown = frame.copy(pages = pages, currentPage = keepPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
        host = frame
        shown = newShown
        return Remote(newShown, hist, structural)
    }

    /**
     * Yayıncı değişiklikleri aldı ([accepted]) ya da reddetti. Reddedilenler bekleyenden çıkar ve gösterilen hal
     * yayıncının haline döner (dönen değer düzenleyiciye uygulanır; kabulde null).
     */
    fun ack(ids: Collection<String>, accepted: Boolean): Remote? {
        val set = ids.toHashSet()
        val dropped = pending.filter { it.id in set }
        pending.removeAll { it.id in set }
        if (accepted || dropped.isEmpty()) return null
        val h = host ?: return null
        val cur = shown ?: return null
        val pages = h.pages.mapIndexed { i, p -> CollabSync.rebase(p, pending, i) }
        val newShown = cur.copy(pages = pages)
        // Reddedilen kendi değişiklikleri geçmişte kalır (kişi yeniden deneyebilir); gösterilen hal yayıncınınkine döner
        val hist = HashMap<Int, LiveDiff.Diff>()
        shown = newShown
        return Remote(newShown, hist, structural(cur, newShown))
    }

    companion object {
        fun structural(a: CanvasUi, b: CanvasUi): Boolean =
            a.pages.size != b.pages.size || a.layers != b.layers || a.width != b.width || a.height != b.height
    }
}
