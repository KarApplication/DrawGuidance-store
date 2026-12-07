package com.karapp.drawguidance

import com.karapp.drawguidance.data.history.EditHistory
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CollabSync
import com.karapp.drawguidance.data.model.LiveDiff
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** v59 K23 ortak yayının birleştirme kuralları (iOS `V59K23Tests` aynı sonuçları denetler). */
class V59K23CollabTest {
    private fun s(id: String, color: String = "#000000") =
        Stroke(id, listOf(StrokePoint(0f, 0f), StrokePoint(10f, 10f)), color, BrushType.INK_PEN, 4f, 1f, 0)

    private val a = s("a"); private val b = s("b"); private val c = s("c"); private val d = s("d")

    @Test
    fun mergeKeepsBothSidesAndLastAcceptedWins() {
        // Yayıncı b'yi kırmızı yaptı, c ekledi; izleyen d ekledi, a'yı sildi: hepsi kalır
        val host = listOf(a, b.copy(colorHex = "#FF0000"), c)
        val guest = LiveDiff.Diff(listOf(d), listOf("a"), listOf("b", "d"))
        assertEquals(listOf("b", "c", "d"), CollabSync.merge(host, guest).map { it.id })
        // Aynı ögeye dokunuldu: son kabul edilen (izleyenin mavi b'si) kazanır; izleyenin sırası yok sayılır
        val blue = LiveDiff.Diff(listOf(b.copy(colorHex = "#0000FF")), emptyList(), null)
        assertEquals("#0000FF", CollabSync.merge(host, blue)[1].colorHex)
        // Olmayan kimliğin silinmesi zararsız
        assertEquals(host, CollabSync.merge(host, LiveDiff.Diff(emptyList(), listOf("x"), null)))
    }

    @Test
    fun rebaseAndRemoteOnly() {
        val e1 = CollabSync.Edit("1", 0, LiveDiff.Diff(listOf(d), emptyList(), null))
        val e2 = CollabSync.Edit("2", 0, LiveDiff.Diff(emptyList(), listOf("a"), null))
        val other = CollabSync.Edit("3", 1, LiveDiff.Diff(listOf(c), emptyList(), null))
        assertEquals(listOf("b", "d"), CollabSync.rebase(listOf(a, b), listOf(e1, e2, other), 0).map { it.id })
        // Yayıncıdan gelen farkta izleyenin kendi d'si ve kendi sildiği a çıkar; yayıncının c'si kalır
        val own = HashMap<String, Stroke?>()
        CollabSync.remember(own, e1.diff); CollabSync.remember(own, e2.diff)
        val fromHost = LiveDiff.Diff(listOf(c, d), listOf("a"), listOf("b", "c", "d"))
        val r = CollabSync.remoteOnly(fromHost, own)
        assertEquals(listOf("c"), r.upserts.map { it.id })
        assertEquals(emptyList<String>(), r.removed)
        // Yayıncı izleyenin d'sini değiştirdiyse değişiklik karşıdan gelmiş sayılır
        assertEquals(listOf("d"), CollabSync.remoteOnly(LiveDiff.Diff(listOf(d.copy(colorHex = "#123456")), emptyList(), null), own).upserts.map { it.id })
    }

    @Test
    fun historyTransformUndoesOnlyOwnChange() {
        // Kişi c'yi ekledi (geçmiş: [a] → [a, c]); karşı taraf b ekledi
        val h = EditHistory<List<List<Stroke>>>()
        h.record(listOf(listOf(a)), listOf(listOf(a, c)))
        val remote = LiveDiff.Diff(listOf(b), emptyList(), null)
        h.transform { pages -> CollabSync.transformPages(pages, 0, remote) }
        // Geri al: kendi c'si gider, karşının b'si kalır
        assertEquals(listOf("a", "b"), h.undo()!![0].map { it.id })
        assertEquals(listOf("a", "c", "b"), h.redo()!![0].map { it.id })
        // Olmayan sayfa ve boş fark değişmez
        val pages = listOf(listOf(a))
        assertSame(pages, CollabSync.transformPages(pages, 3, remote))
        assertSame(pages, CollabSync.transformPages(pages, 0, LiveDiff.Diff(emptyList(), emptyList(), listOf("a"))))
    }

    @Test
    fun labelColorsMatchIos() {
        assertEquals("#E53935", CollabSync.labelColor(""))
        assertEquals(CollabSync.labelColor("Ahmet'in Tableti"), CollabSync.labelColor("Ahmet'in Tableti"))
        // iOS ile aynı değerler (V59K23Tests.testLabelColors)
        assertEquals(listOf("#43A047", "#6D4C41", "#00ACC1"), listOf("iPad", "Pixel 9", "Ahmet").map(CollabSync::labelColor))
    }
}
