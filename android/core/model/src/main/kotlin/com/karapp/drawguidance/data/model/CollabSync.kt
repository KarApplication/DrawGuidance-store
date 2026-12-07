package com.karapp.drawguidance.data.model

/**
 * v59 K23 ortak (iki taraflı) canlı yayının birleştirme kuralları (saf; Android ve iOS'ta aynı, Swift `CollabSync`).
 *
 * - Yayıncı tek doğruluk kaynağıdır: izleyenin değişiklikleri ([Edit]) yayıncıya fark olarak gider, yayıncı birleştirir
 *   ([merge]) ve son hali iki tarafa yayar.
 * - Ögeler kimlikle eşlenir: farklı ögelere yapılan değişikliklerin hepsi kalır; aynı ögeye aynı anda dokunulursa
 *   yayıncının son kabul ettiği kazanır (değişiklikler geliş sırasıyla uygulanır); silme kimlikle.
 * - İzleyen, yayıncıdan gelen son halin üstünde henüz onaylanmamış kendi değişikliklerini görür ([rebase]).
 * - Geri al/yinele yalnız kişinin kendi değişikliklerini geri alır: karşıdan gelen değişiklik geçmişteki her duruma da
 *   uygulanır ([transformPages]); izleyende yayıncının geri yolladığı kendi değişiklikleri bu farktan çıkarılır
 *   ([remoteOnly]).
 */
object CollabSync {
    /** İzleyenin bir değişikliği: sayfa ve fark (sıra bilgisi taşımaz; yeni ögeler sona eklenir). */
    data class Edit(val id: String, val page: Int, val diff: LiveDiff.Diff)

    /** Yayıncıda izleyen farkının uygulanması: silinenler çıkar, değişenler yerinde, yeniler sona (izleyenin sırası yok sayılır). */
    fun merge(page: List<Stroke>, d: LiveDiff.Diff): List<Stroke> = LiveDiff.apply(page, d.copy(order = null))

    /** İzleyenin gördüğü sayfa: yayıncının hali + bu sayfadaki onaylanmamış değişiklikler (sırayla). */
    fun rebase(hostPage: List<Stroke>, pending: List<Edit>, page: Int): List<Stroke> =
        pending.filter { it.page == page }.fold(hostPage) { p, e -> merge(p, e.diff) }

    /**
     * Yayıncıdan gelen farkın karşı taraftan gelen kısmı: izleyenin kendi gönderdiği sürümle aynı olan ögeler ve kendi
     * sildikleri çıkarılır. [own]: öge kimliği → izleyenin son gönderdiği hali (null: izleyen sildi).
     */
    fun remoteOnly(d: LiveDiff.Diff, own: Map<String, Stroke?>): LiveDiff.Diff = LiveDiff.Diff(
        upserts = d.upserts.filterNot { own.containsKey(it.id) && own[it.id] == it },
        removed = d.removed.filterNot { own.containsKey(it) && own[it] == null },
        order = null,
    )

    /** Geçmişteki bir durumun sayfalarına karşıdan gelen fark uygulanır (sayfa yoksa değişmez). */
    fun transformPages(pages: List<List<Stroke>>, page: Int, d: LiveDiff.Diff): List<List<Stroke>> {
        if (page !in pages.indices || (d.upserts.isEmpty() && d.removed.isEmpty())) return pages
        val out = pages.toMutableList()
        out[page] = merge(pages[page], d)
        return out
    }

    /** Bir farkın kendi ögelerini kaydeder (izleyen gönderdiği sürümü hatırlar). */
    fun remember(own: MutableMap<String, Stroke?>, d: LiveDiff.Diff) {
        d.upserts.forEach { own[it.id] = it }
        d.removed.forEach { own[it] = null }
    }

    /** Kişi etiketinin rengi (ad aynıysa iki platformda aynı renk): sekiz canlı renkten biri. */
    val LABEL_COLORS = listOf("#E53935", "#1E88E5", "#43A047", "#FB8C00", "#8E24AA", "#00ACC1", "#D81B60", "#6D4C41")

    fun labelColor(name: String): String {
        var h = 0
        name.forEach { h = (h * 31 + it.code) and 0x7FFFFFFF }
        return LABEL_COLORS[h % LABEL_COLORS.size]
    }
}
