package com.karapp.drawguidance.data.model

/**
 * v64 K3 katman hiyerarşisi (madde 5.2). Katman listesi aşağıdan yukarı sıralı kalır; bir grup katmanının ([Layer.group])
 * alt katmanları ([Layer.parentId]) listede grubun hemen altında art arda durur: `[alt1, alt2, …, grup]`. Grup çizim
 * taşımaz; görünürlüğü, kilidi ve opaklığı alt katmanlarına geçer ([effective]). iOS `LayerTree.swift` ile aynı kurallar.
 */
object LayerTree {
    /** Hiyerarşi var mı (yoksa her işlem listeyi aynen döndürür). */
    fun hasTree(layers: List<Layer>): Boolean = layers.any { it.parentId != null || it.group }

    /**
     * Üst gruplarıyla birleşmiş görünürlük, kilit ve opaklık (çizim, seçim ve kilit kuralları bununla çalışır).
     * Hiyerarşi yoksa aynı liste.
     */
    fun effective(layers: List<Layer>): List<Layer> {
        if (layers.none { it.parentId != null }) return layers
        val byId = layers.associateBy { it.id }
        return layers.map { l ->
            var visible = l.visible; var locked = l.locked; var opacity = l.opacity
            var p = l.parentId?.let(byId::get)
            var guard = 0
            while (p != null && guard++ < 64) {
                visible = visible && p.visible; locked = locked || p.locked; opacity *= p.opacity
                p = p.parentId?.let(byId::get)
            }
            if (visible == l.visible && locked == l.locked && opacity == l.opacity) l else l.copy(visible = visible, locked = locked, opacity = opacity)
        }
    }

    /** Katmanın derinliği (en üst düzey 0). */
    fun depth(layers: List<Layer>, id: String): Int {
        val byId = layers.associateBy { it.id }
        var d = 0
        var p = byId[id]?.parentId?.let(byId::get)
        while (p != null && d < 64) { d++; p = p.parentId?.let(byId::get) }
        return d
    }

    /** [id] katmanı [ancestor] grubunun (dolaylı) alt katmanı mı. */
    fun isUnder(layers: List<Layer>, id: String, ancestor: String): Boolean {
        val byId = layers.associateBy { it.id }
        var p = byId[id]?.parentId
        var guard = 0
        while (p != null && guard++ < 64) { if (p == ancestor) return true; p = byId[p]?.parentId }
        return false
    }

    /** Panelde gizli mi (üst gruplarından biri kapalı). */
    fun folded(layers: List<Layer>, id: String): Boolean {
        val byId = layers.associateBy { it.id }
        var p = byId[id]?.parentId?.let(byId::get)
        var guard = 0
        while (p != null && guard++ < 64) { if (p.collapsed) return true; p = p.parentId?.let(byId::get) }
        return false
    }

    /** Katmanın bloğu (kendisi ve alt katmanları) [başlangıç, son] dizinleri; son katmanın kendisidir. */
    fun block(layers: List<Layer>, id: String): IntRange {
        val top = layers.indexOfFirst { it.id == id }
        if (top < 0) return IntRange.EMPTY
        var start = top
        while (start - 1 >= 0 && isUnder(layers, layers[start - 1].id, id)) start--
        return start..top
    }

    /** Çizim alabilen (grup olmayan) katman: grup için en üstteki alt katman. */
    fun drawable(layers: List<Layer>, id: String): String? {
        val l = layers.firstOrNull { it.id == id } ?: return null
        if (!l.group) return l.id
        val b = block(layers, id)
        return b.reversed().map { layers[it] }.firstOrNull { !it.group }?.id
    }

    /** [id] katmanını yeni bir gruba alır (grup katmanın hemen üstünde, aynı düzeyde). */
    fun group(layers: List<Layer>, id: String, groupId: String, name: String): List<Layer> {
        val b = block(layers, id)
        if (b.isEmpty()) return layers
        val l = layers[b.last]
        val g = Layer(groupId, name, group = true, parentId = l.parentId)
        val out = layers.toMutableList()
        out[b.last] = l.copy(parentId = groupId)
        out.add(b.last + 1, g)
        return out
    }

    /** Grubu çözer: alt katmanları grubun üst düzeyine geçer, grup katmanı kalkar. */
    fun ungroup(layers: List<Layer>, groupId: String): List<Layer> {
        val g = layers.firstOrNull { it.id == groupId && it.group } ?: return layers
        return layers.filter { it.id != groupId }.map { if (it.parentId == groupId) it.copy(parentId = g.parentId) else it }
    }

    /** Katmanı (bloğuyla) bulunduğu gruptan çıkarır: grubun hemen üstüne, grubun düzeyine. */
    fun leave(layers: List<Layer>, id: String): List<Layer> {
        val l = layers.firstOrNull { it.id == id } ?: return layers
        val parent = layers.firstOrNull { it.id == l.parentId } ?: return layers
        val b = block(layers, id)
        val moved = layers.slice(b).map { if (it.id == id) it.copy(parentId = parent.parentId) else it }
        val rest = layers.filterIndexed { i, _ -> i !in b }.toMutableList()
        val at = rest.indexOfFirst { it.id == parent.id } + 1
        rest.addAll(at, moved)
        return rest
    }

    /** Katmanı (bloğuyla) hemen altındaki ya da üstündeki kardeş gruba ekler ([up]: üstteki). Uygun grup yoksa null. */
    fun enter(layers: List<Layer>, id: String, up: Boolean): List<Layer>? {
        val l = layers.firstOrNull { it.id == id } ?: return null
        val b = block(layers, id)
        val target = if (up) {
            // Üstteki kardeş bloğun en üstü
            var j = b.last + 1
            var found: Layer? = null
            while (j < layers.size) {
                val c = layers[j]
                if (c.parentId == l.parentId) { if (block(layers, c.id).first == b.last + 1) found = c; break }
                j++
            }
            found
        } else layers.getOrNull(b.first - 1)?.takeIf { it.parentId == l.parentId }
        if (target == null || !target.group) return null
        val moved = layers.slice(b).map { if (it.id == id) it.copy(parentId = target.id) else it }
        val rest = layers.filterIndexed { i, _ -> i !in b }.toMutableList()
        // Grubun en üst alt katmanı olarak (grubun hemen altı)
        val at = rest.indexOfFirst { it.id == target.id }
        rest.addAll(at, moved)
        return rest
    }

    /** Katmanı (bloğuyla) aynı düzeydeki komşu bloğun üstüne (+1) ya da altına (-1) taşır; yer yoksa null. */
    fun move(layers: List<Layer>, id: String, direction: Int): List<Layer>? {
        val l = layers.firstOrNull { it.id == id } ?: return null
        val b = block(layers, id)
        if (direction > 0) {
            // Üstteki kardeş blok: başlangıcı b.last + 1 olan kardeş
            var j = b.last + 1
            while (j < layers.size && layers[j].parentId != l.parentId) j++
            if (j >= layers.size) return null
            val nb = block(layers, layers[j].id)
            if (nb.first != b.last + 1) return null
            return layers.slice(0 until b.first) + layers.slice(nb) + layers.slice(b) + layers.slice(nb.last + 1 until layers.size)
        } else {
            val below = layers.getOrNull(b.first - 1) ?: return null
            if (below.parentId != l.parentId) return null
            val nb = block(layers, below.id)
            return layers.slice(0 until nb.first) + layers.slice(b) + layers.slice(nb) + layers.slice(b.last + 1 until layers.size)
        }
    }

    /** Grup ve bütün alt katmanlarının kimlikleri (silme için). */
    fun subtree(layers: List<Layer>, id: String): Set<String> = block(layers, id).map { layers[it].id }.toSet()
}
