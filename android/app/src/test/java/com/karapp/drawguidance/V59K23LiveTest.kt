package com.karapp.drawguidance

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.local.FolderRepository
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.CollabSync
import com.karapp.drawguidance.data.model.LiveDiff
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.share.CollabGuest
import com.karapp.drawguidance.data.share.CollabHostEdit
import com.karapp.drawguidance.data.share.ShareCollabAck
import com.karapp.drawguidance.data.share.ShareHello
import com.karapp.drawguidance.data.share.ShareInk
import com.karapp.drawguidance.data.share.ShareManager
import com.karapp.drawguidance.data.share.ShareOffer
import com.karapp.drawguidance.data.share.SharePackages
import com.karapp.drawguidance.data.share.ShareRoute
import com.karapp.drawguidance.data.share.ShareSettings
import com.karapp.drawguidance.data.share.ShareTransport
import com.karapp.drawguidance.data.share.ShareWire
import com.karapp.drawguidance.data.share.SharedCanvasRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import java.util.concurrent.Executors

/** v59 K23 izleyenin durumu (saf; iOS `V59K23Tests` aynı senaryoyu denetler). */
class V59K23GuestTest {
    private fun s(id: String, color: String = "#000000") = Stroke(id, listOf(StrokePoint(0f, 0f), StrokePoint(10f, 10f)), color, BrushType.INK_PEN, 4f, 1f, 0)
    private fun canvas(vararg pages: List<Stroke>) = CanvasUi("c", "Tuval", 100, 100, "#FFFFFF", false, pages.toList(), 0, 0)

    @Test
    fun localRemoteAck() {
        var n = 0
        val g = CollabGuest { "e${++n}" }
        val host0 = canvas(listOf(s("a")), listOf(s("p")))
        g.start(host0)
        // İzleyen ikinci sayfaya d ekledi, a'yı sildi: sayfa başına bir değişiklik
        val edits = g.local(canvas(emptyList(), listOf(s("p"), s("d"))))
        assertEquals(listOf("e1" to 0, "e2" to 1), edits.map { it.id to it.page })
        assertTrue(edits.all { it.diff.order == null })
        assertTrue(g.local(g.shown!!).isEmpty())
        // Yayıncının yeni hali (henüz izleyenin değişikliği yok, kendisi b ekledi): bekleyenler üstte kalır
        val r = g.remote(canvas(listOf(s("a"), s("b")), listOf(s("p"))))
        assertFalse(r.structural)
        assertEquals(listOf(listOf("b"), listOf("p", "d")), r.shown.pages.map { p -> p.map { it.id } })
        assertEquals(listOf("b"), r.forHistory[0]!!.upserts.map { it.id })
        // Yayıncı değişiklikleri birleştirip yolladı: izleyenin kendileri geçmiş farkından çıkar
        val r2 = g.remote(canvas(listOf(s("b")), listOf(s("p"), s("d"))))
        assertTrue(r2.forHistory.values.all { it.upserts.isEmpty() && it.removed.isEmpty() })
        g.ack(listOf("e1", "e2"), accepted = true)
        assertTrue(g.pendingEdits.isEmpty())
        // Reddedilen değişiklik geri alınır: gösterilen hal yayıncınınkine döner
        g.local(canvas(listOf(s("b"), s("x")), listOf(s("p"), s("d"))))
        val back = g.ack(listOf("e3"), accepted = false)!!
        assertEquals(listOf("b"), back.shown.pages[0].map { it.id })
        // Yapı değişikliği (sayfa eklendi) gönderilmez, yeniden yükleme sayılır
        assertTrue(g.local(canvas(listOf(s("b")), listOf(s("p"), s("d")), emptyList())).isEmpty())
        assertTrue(g.remote(canvas(listOf(s("b")), listOf(s("p"), s("d")), emptyList(), emptyList())).structural)
    }
}

/**
 * v59 K23 uçtan uca: iki ayrı veritabanında iki paylaşım yöneticisi, bellek içi döngü bağlantısıyla (yerel ağın yerine).
 * Tek taraflı yayın: teklif, onay, ilk paket, fark güncellemeleri, canlı mürekkep, ara ver/sürdür, yeniden eşitleme,
 * durdurma. Ortak yayın: izleyenin çizgisi yayıncıda ve geri izleyende, izin kapatma, eski sürüm uyumu.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K23LiveTest {
    @After fun tearDown() { scope.cancel(); dbs.forEach { it.close() }; stopKoin() }

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbs = mutableListOf<AppDatabase>()
    private val q = ContentCodec::quantize

    private fun line(id: String, x: Float, color: String = "#1E1E1E") = Stroke(
        id = id, points = listOf(StrokePoint(q(x), q(10f)), StrokePoint(q(x + 50f), q(60f))),
        colorHex = color, brushType = BrushType.MARKER, sizePx = 6f, opacity = 1f, order = 0,
    )

    /** Bellek içi bağlantı: iki uç, mesajlar tek iş parçacığında sırayla teslim edilir. */
    private class Loop(override val route: ShareRoute = ShareRoute.LAN, val name: String, val platform: String = "android") : ShareTransport {
        override var listener: ShareTransport.Listener? = null
        lateinit var other: Loop
        val delivery = Executors.newSingleThreadExecutor()
        /** Giden mesajı değiştirir; null dönerse mesaj gönderilmez (yolda tutulur). */
        @Volatile var hook: ((ByteArray) -> ByteArray?)? = null
        override fun start(name: String, instanceId: String) {}
        override fun stop() {}
        override fun connect(endpoint: String, intent: String?, title: String?) {
            delivery.execute { other.listener?.onRequest(route, name, name, platform, false, intent, title) }
        }
        override fun accept(endpoint: String) {
            delivery.execute {
                listener?.onConnected(route, other.name, other.name, other.platform)
                other.listener?.onConnected(route, name, name, platform)
            }
        }
        override fun reject(endpoint: String, reason: String) {}
        override fun disconnect(endpoint: String) {
            delivery.execute { listener?.onDisconnected(route, other.name); other.listener?.onDisconnected(route, name) }
        }
        override fun send(endpoint: String, message: ByteArray) {
            val h = hook
            val m = if (h == null) message else h(message) ?: return
            other.delivery.execute { other.listener?.onMessage(route, name, m) }
        }
        override fun shutdown() { delivery.shutdownNow() }
    }

    private class Side(val manager: ShareManager, val repo: CanvasRepository, val db: AppDatabase, val loop: Loop)

    private fun side(name: String, loop: Loop): Side {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build().also { dbs += it }
        val settings = ShareSettings(context)
        val assets = CanvasAssetStore(db.canvasAssetDao())
        val canvases = CanvasRepository(db.canvasDao(), assets, db)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context), assets, db.folderDao())
        val packages = SharePackages(db.canvasDao(), db.canvasAssetDao(), FolderRepository(db.folderDao(), canvases, images), settings) { "Paylaşılanlar" }
        val m = ShareManager(context, settings, SharedCanvasRegistry(context), packages, db.canvasDao(), assets, images, listOf(loop))
        return Side(m, canvases, db, loop)
    }

    private fun pair(guestHook: ((ByteArray) -> ByteArray?)? = null): Pair<Side, Side> {
        val a = Loop(name = "Tablet"); val b = Loop(name = "Telefon", platform = "ios")
        a.other = b; b.other = a
        val host = side("Tablet", a); val guest = side("Telefon", b)
        b.hook = guestHook
        // Cihazlar birbirini bulur
        host.manager.onFound(ShareRoute.LAN, "Telefon", "Telefon", "ios")
        guest.manager.onFound(ShareRoute.LAN, "Tablet", "Tablet", "android")
        return host to guest
    }

    private fun waitUntil(ms: Long = 8_000, what: String = "koşul", f: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) { if (f()) return; Thread.sleep(20) }
        throw AssertionError("$what ${ms} ms içinde sağlanmadı")
    }

    private fun start(host: Side, guest: Side, collab: Boolean): Pair<CanvasUi, String> {
        val c = runBlocking { host.repo.createCanvas("Ortak tuval", 400, 300, "#FFFFFF", aiEnabled = false, kind = CanvasKind.ART) }
        runBlocking { host.repo.saveStrokes(c.localId, listOf(listOf(line("a", 0f)))) }
        val first = runBlocking { host.repo.getCanvas(c.localId)!! }
        host.manager.startLive("LAN:Telefon", first, collab)
        // İzleyende onay sorulur (bağlantı canlı yayın için)
        waitUntil(what = "yayın onayı") { guest.manager.liveRequest.value != null }
        assertEquals("Ortak tuval", guest.manager.liveRequest.value!!.title)
        guest.manager.answerLiveRequest(true)
        waitUntil(what = "ilk paket") { guest.manager.liveCanvas.value != null && host.manager.liveOut.value != null }
        // Yayıncının düzenleyicisi açık sayılır (yayın ara verilmez)
        host.manager.attachEditor(c.localId, "ed")
        val guestId = guest.manager.liveIn.value!!.canvasId
        assertEquals(listOf("a"), guest.manager.liveCanvas.value!!.pages[0].map { it.id })
        return first to guestId
    }

    @Test
    fun oneWayBroadcastEndToEnd() {
        val (host, guest) = pair()
        val (first, _) = start(host, guest, collab = false)
        assertFalse(host.manager.liveOut.value!!.collab)
        assertFalse(guest.manager.liveIn.value!!.collab)
        // Fark güncellemesi: çizgi eklenir
        val next = first.copy(pages = listOf(listOf(line("a", 0f), line("b", 60f))))
        host.manager.publishLive(next)
        waitUntil(what = "fark") { guest.manager.liveCanvas.value?.pages?.get(0)?.map { it.id } == listOf("a", "b") }
        // Canlı mürekkep
        host.manager.publishInk(first.localId, "s1", "MARKER", "#FF0000", 5f, 1f, listOf(StrokePoint(1f, 2f), StrokePoint(3f, 4f)))
        waitUntil(what = "mürekkep") { guest.manager.liveInk.value["s1"]?.pts?.size == 6 }
        assertEquals("Tablet".isNotEmpty(), guest.manager.liveInk.value["s1"]!!.who.isNotEmpty())
        // Ara ver / sürdür
        host.manager.pauseLive(first.localId, "ed")
        waitUntil(what = "ara") { guest.manager.liveIn.value?.paused == true }
        host.manager.resumeLive(first.localId, "ed")
        waitUntil(what = "sürdür") { guest.manager.liveIn.value?.paused == false }
        // Yeniden eşitleme: izleyen tam paket ister, sonraki kare tam gider
        guest.loop.send("Tablet", ShareWire.encode(ShareWire.LIVE_RESYNC, "{}"))
        val third = next.copy(pages = listOf(listOf(line("a", 0f), line("b", 60f), line("c", 120f))))
        Thread.sleep(300)
        host.manager.publishLive(third)
        waitUntil(what = "tam paket") { guest.manager.liveCanvas.value?.pages?.get(0)?.map { it.id } == listOf("a", "b", "c") }
        // Tek taraflı yayında izleyenin değişikliği gönderilmez
        guest.manager.guestLocal(guest.manager.liveCanvas.value!!.let { it.copy(pages = listOf(it.pages[0] + line("x", 5f))) })
        Thread.sleep(400)
        assertFalse(host.manager.liveOut.value!!.collab)
        // Durdurma
        host.manager.stopLive()
        waitUntil(what = "bitti") { guest.manager.liveIn.value?.ended == true }
    }

    @Test
    fun collabEditsFlowBothWaysAndPermissionCanBeRevoked() {
        val (host, guest) = pair()
        val (first, guestId) = start(host, guest, collab = true)
        assertTrue(host.manager.liveOut.value!!.collab && host.manager.liveOut.value!!.collabCapable)
        assertTrue(guest.manager.liveIn.value!!.collab)
        // Yayıncının düzenleyicisi: gelen değişikliği uygular, yeni hali yayınlar (test burada düzenleyicinin yerine)
        var hostDoc = first
        scope.launch {
            host.manager.collabEdits.collect { e: CollabHostEdit ->
                hostDoc = hostDoc.copy(pages = hostDoc.pages.toMutableList().also { it[e.page] = CollabSync.merge(it[e.page], e.diff) })
                host.manager.collabApplied(e.editId)
                host.manager.publishLive(hostDoc)
            }
        }
        // İzleyenin düzenleyicisi açıldı ve çizdi
        val editor0 = guest.manager.liveCanvas.value!!
        assertEquals(guestId, editor0.localId)
        guest.manager.guestAttach(editor0)
        val drawn = editor0.copy(pages = listOf(editor0.pages[0] + line("g1", 80f, "#0000FF")))
        // İzleyenin canlı mürekkebi yayıncıda (ad etiketiyle)
        guest.manager.publishGuestInk(guestId, "g1", "MARKER", "#0000FF", 6f, 1f, listOf(StrokePoint(1f, 1f), StrokePoint(2f, 2f)))
        waitUntil(what = "izleyen mürekkebi") { host.manager.remoteInk.value["g1"] != null }
        guest.manager.guestLocal(drawn)
        // Yayıncıda birleşti, geri izleyene döndü
        waitUntil(what = "yayıncıda") { hostDoc.pages[0].map { it.id } == listOf("a", "g1") }
        assertTrue("değişiklik gelince geçici mürekkep silinir", host.manager.remoteInk.value.isEmpty())
        waitUntil(what = "izleyende") { guest.manager.liveCanvas.value?.pages?.get(0)?.map { it.id } == listOf("a", "g1") }
        val back = guest.manager.guestRemote(guest.manager.liveCanvas.value!!, drawn)
        assertEquals(listOf("a", "g1"), back.shown.pages[0].map { it.id })
        assertTrue("kendi çizgisi geçmiş farkına girmez", back.forHistory.values.all { it.upserts.isEmpty() })
        // Yayıncı da çizdi: izleyene gelir
        hostDoc = hostDoc.copy(pages = listOf(hostDoc.pages[0] + line("h1", 140f)))
        host.manager.publishLive(hostDoc)
        waitUntil(what = "yayıncı çizgisi") { guest.manager.liveCanvas.value?.pages?.get(0)?.map { it.id } == listOf("a", "g1", "h1") }
        // Yayıncı çizmeyi kapattı: izleyenin değişikliği gönderilmez/reddedilir
        host.manager.setCollab(false)
        waitUntil(what = "izin kapandı") { guest.manager.liveIn.value?.collab == false }
        val before = hostDoc
        guest.manager.guestLocal(back.shown.copy(pages = listOf(back.shown.pages[0] + line("g2", 30f))))
        Thread.sleep(500)
        assertEquals(before.pages, hostDoc.pages)
        assertFalse(hostDoc.pages[0].any { it.id == "g2" })
        // İzin yeniden açıldı; yayıncıya ara verilmişken izleyenin değişikliği bekler, sürdürülünce gider
        host.manager.setCollab(true)
        waitUntil(what = "izin açıldı") { guest.manager.liveIn.value?.collab == true }
        host.manager.pauseLive(first.localId, "ed")
        waitUntil(what = "ara") { guest.manager.liveIn.value?.paused == true }
        guest.manager.guestLocal(back.shown.copy(pages = listOf(back.shown.pages[0] + line("g3", 30f))))
        Thread.sleep(400)
        assertFalse(hostDoc.pages[0].any { it.id == "g3" })
        host.manager.resumeLive(first.localId, "ed")
        waitUntil(what = "bekleyen gönderildi") { hostDoc.pages[0].any { it.id == "g3" } }
        host.manager.stopLive()
        waitUntil(what = "bitti") { guest.manager.liveIn.value?.ended == true }
    }

    @Test
    fun rejectedEditRevertsOnGuest() {
        val held = java.util.concurrent.CopyOnWriteArrayList<ByteArray>()
        val hold = java.util.concurrent.atomic.AtomicBoolean(false)
        val (host, guest) = pair(guestHook = { bytes -> if (hold.get() && ShareWire.decode(bytes).type == ShareWire.LIVE_EDIT) { held += bytes; null } else bytes })
        start(host, guest, collab = true)
        val editor0 = guest.manager.liveCanvas.value!!
        guest.manager.guestAttach(editor0)
        var reverted: CollabGuest.Remote? = null
        val job = scope.launch { guest.manager.guestRevert.collect { reverted = it } }
        // İzleyen çizdi; değişiklik yoldayken yayıncı çizmeyi kapattı
        hold.set(true)
        guest.manager.guestLocal(editor0.copy(pages = listOf(editor0.pages[0] + line("bad", 10f))))
        waitUntil(what = "yolda") { held.isNotEmpty() }
        host.manager.setCollab(false)
        waitUntil(what = "izin kapandı") { guest.manager.liveIn.value?.collab == false }
        hold.set(false)
        held.forEach { guest.loop.send("Tablet", it) }
        // Yayıncı reddeder; izleyende gösterilen hal yayıncınınkine döner
        waitUntil(what = "ret") { reverted != null }
        assertEquals(listOf("a"), reverted!!.shown.pages[0].map { it.id })
        job.cancel()
    }

    @Test
    fun oldGuestWithoutCollabSeesOneWay() {
        // Eski sürüm: tanışmada özellik bildirmez; ortak teklif tek taraflı olur
        val (host, guest) = pair(guestHook = { bytes ->
            val m = ShareWire.decode(bytes)
            if (m.type != ShareWire.HELLO) bytes
            else ShareWire.encode(ShareWire.HELLO, ShareWire.text(ShareWire.header<ShareHello>(m).copy(features = emptyList())))
        })
        start(host, guest, collab = true)
        assertFalse(host.manager.liveOut.value!!.collabCapable)
        assertFalse(host.manager.liveOut.value!!.collab)
        host.manager.stopLive()
    }

    @Test
    fun wireIsBackwardCompatible() {
        // Eski sürümün teklifi (collab yok) tek taraflı çözülür; yeni alanlar eski çözücüyü bozmaz
        val old = ShareWire.json.decodeFromString(ShareOffer.serializer(), """{"id":"o","type":"live","title":"T","bytes":3}""")
        assertFalse(old.collab)
        val ink = ShareWire.json.decodeFromString(ShareInk.serializer(), """{"stroke":"s","brush":"PEN","color":"#000000","size":2.0}""")
        assertEquals("", ink.who)
        val ack = ShareWire.json.decodeFromString(ShareCollabAck.serializer(), """{"edits":["e1"]}""")
        assertTrue(ack.accepted)
        assertNull(ack.assets["x"])
        assertNotNull(ShareWire.json.decodeFromString(ShareHello.serializer(), """{"name":"x","platform":"ios","features":["collab","future"]}"""))
    }
}
