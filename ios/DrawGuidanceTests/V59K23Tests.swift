import Combine
import XCTest
@testable import DrawGuidance

/// v59 K23 bellek içi bağlantı: iki paylaşım yöneticisi yerel ağ yerine bununla konuşur (Android `V59K23LiveTest.Loop`).
final class LoopLink: ShareChannel {
    weak var delegate: LanTransportDelegate?
    let name: String
    let platform: String
    weak var other: LoopLink?
    /// Giden mesajı değiştirir; nil dönerse mesaj gönderilmez.
    var hook: ((Data) -> Data?)?

    init(name: String, platform: String) { self.name = name; self.platform = platform }

    func start(name: String, instanceId: String) {}
    func stop() {}
    func connect(_ endpoint: String, intent: String?, title: String?) {
        guard let o = other else { return }
        o.delegate?.lanRequest(name, name: name, platform: platform, needsCode: false, intent: intent, title: title)
    }
    func accept(_ endpoint: String) {
        guard let o = other else { return }
        delegate?.lanConnected(o.name, name: o.name, platform: o.platform)
        o.delegate?.lanConnected(name, name: name, platform: platform)
    }
    func reject(_ endpoint: String, reason: String) {}
    func disconnect(_ endpoint: String) {
        guard let o = other else { return }
        delegate?.lanDisconnected(o.name)
        o.delegate?.lanDisconnected(name)
    }
    func send(_ endpoint: String, _ message: Data) {
        let m: Data
        if let h = hook { guard let changed = h(message) else { return }; m = changed } else { m = message }
        other?.delegate?.lanMessage(name, m)
    }
    func submitCode(_ endpoint: String, _ code: String) {}
    func cancelCode(_ endpoint: String) {}
}

/// v59 K23 ortak canlı yayın (Android `V59K23CollabTest`, `V59K23GuestTest`, `V59K23LiveTest` ile aynı denetimler).
@MainActor
final class V59K23Tests: XCTestCase {
    private func s(_ id: String, _ color: String = "#000000") -> Stroke {
        Stroke(id: id, points: [StrokePoint(0, 0), StrokePoint(10, 10)], colorHex: color, brushType: .INK_PEN, sizePx: 4, opacity: 1, order: 0)
    }

    private func line(_ id: String, _ x: Float, _ color: String = "#1E1E1E") -> Stroke {
        Stroke(id: id, points: [StrokePoint(x, 10), StrokePoint(x + 50, 60)], colorHex: color, brushType: .MARKER, sizePx: 6, opacity: 1, order: 0)
    }

    // MARK: Kurallar

    func testMergeRebaseRemoteOnly() {
        let a = s("a"), b = s("b"), c = s("c"), d = s("d")
        var red = b; red.colorHex = "#FF0000"
        let host = [a, red, c]
        XCTAssertEqual(CollabSync.merge(host, LiveDiff.Diff(upserts: [d], removed: ["a"], order: ["b", "d"])).map(\.id), ["b", "c", "d"])
        var blue = b; blue.colorHex = "#0000FF"
        XCTAssertEqual(CollabSync.merge(host, LiveDiff.Diff(upserts: [blue], removed: [], order: nil))[1].colorHex, "#0000FF")
        let e1 = CollabSync.Edit(id: "1", page: 0, diff: LiveDiff.Diff(upserts: [d], removed: [], order: nil))
        let e2 = CollabSync.Edit(id: "2", page: 0, diff: LiveDiff.Diff(upserts: [], removed: ["a"], order: nil))
        let other = CollabSync.Edit(id: "3", page: 1, diff: LiveDiff.Diff(upserts: [c], removed: [], order: nil))
        XCTAssertEqual(CollabSync.rebase([a, b], pending: [e1, e2, other], page: 0).map(\.id), ["b", "d"])
        var own: [String: Stroke?] = [:]
        CollabSync.remember(&own, e1.diff); CollabSync.remember(&own, e2.diff)
        let r = CollabSync.remoteOnly(LiveDiff.Diff(upserts: [c, d], removed: ["a"], order: ["b", "c", "d"]), own: own)
        XCTAssertEqual(r.upserts.map(\.id), ["c"])
        XCTAssertEqual(r.removed, [])
    }

    func testHistoryTransformUndoesOnlyOwnChange() {
        let a = s("a"), b = s("b"), c = s("c")
        let h = EditHistory<[[Stroke]]>()
        h.record(before: [[a]], after: [[a, c]])
        let remote = LiveDiff.Diff(upserts: [b], removed: [], order: nil)
        h.transform { CollabSync.transformPages($0, page: 0, remote) }
        XCTAssertEqual(h.undo()?[0].map(\.id), ["a", "b"])
        XCTAssertEqual(h.redo()?[0].map(\.id), ["a", "c", "b"])
    }

    func testLabelColors() {
        XCTAssertEqual(CollabSync.labelColor(""), "#E53935")
        XCTAssertEqual(["iPad", "Pixel 9", "Ahmet"].map(CollabSync.labelColor), ["#43A047", "#6D4C41", "#00ACC1"])
    }

    func testGuestLocalRemoteAck() {
        var n = 0
        let g = CollabGuest { n += 1; return "e\(n)" }
        var host0 = CanvasStore(directory: FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)).create(kind: .ART, name: "c")
        host0.pages = [[s("a")], [s("p")]]
        g.start(host0)
        var ed = host0; ed.pages = [[], [s("p"), s("d")]]
        let edits = g.local(ed)
        XCTAssertEqual(edits.map(\.page), [0, 1])
        XCTAssertTrue(edits.allSatisfy { $0.diff.order == nil })
        var f1 = host0; f1.pages = [[s("a"), s("b")], [s("p")]]
        let r = g.remote(f1)
        XCTAssertFalse(r.structural)
        XCTAssertEqual(r.shown.pages.map { $0.map(\.id) }, [["b"], ["p", "d"]])
        XCTAssertEqual(r.forHistory[0]?.upserts.map(\.id), ["b"])
        var f2 = host0; f2.pages = [[s("b")], [s("p"), s("d")]]
        XCTAssertTrue(g.remote(f2).forHistory.values.allSatisfy { $0.upserts.isEmpty && $0.removed.isEmpty })
        XCTAssertNil(g.ack(["e1", "e2"], accepted: true))
        XCTAssertTrue(g.pendingEdits.isEmpty)
        var bad = f2; bad.pages[0] = [s("b"), s("x")]
        _ = g.local(bad)
        XCTAssertEqual(g.ack(["e3"], accepted: false)?.shown.pages[0].map(\.id), ["b"])
    }

    func testWireIsBackwardCompatible() throws {
        let old = try JSONDecoder().decode(ShareOffer.self, from: Data(#"{"id":"o","type":"live","title":"T","bytes":3}"#.utf8))
        XCTAssertFalse(old.collab)
        let ink = try JSONDecoder().decode(ShareInk.self, from: Data(##"{"stroke":"s","brush":"PEN","color":"#000000","size":2.0}"##.utf8))
        XCTAssertEqual(ink.who, "")
        let ack = try JSONDecoder().decode(ShareCollabAck.self, from: Data(#"{"edits":["e1"]}"#.utf8))
        XCTAssertTrue(ack.accepted)
        let hello = try JSONDecoder().decode(ShareHello.self, from: Data(#"{"name":"x","platform":"android","features":["collab","future"]}"#.utf8))
        XCTAssertEqual(hello.features, ["collab", "future"])
        // Android'in ürettiği mesaj biçimi (tür + JSON uzunluğu + JSON) çözülür
        let mode = try ShareWire.decode(ShareWire.encode(ShareWire.LIVE_MODE, ShareCollabMode(collab: true))).header(ShareCollabMode.self)
        XCTAssertTrue(mode.collab)
        XCTAssertEqual([ShareWire.LIVE_MODE, ShareWire.LIVE_EDIT, ShareWire.LIVE_ACK], [18, 19, 21])
    }

    // MARK: Uçtan uca (iki yönetici)

    private var bag = Set<AnyCancellable>()

    private func spin(_ what: String, timeout: TimeInterval = 8, _ cond: () -> Bool) {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if cond() { return }
            RunLoop.main.run(until: Date().addingTimeInterval(0.02))
        }
        XCTFail("\(what) \(timeout) sn içinde sağlanmadı")
    }

    private func pair(guestHook: ((Data) -> Data?)? = nil) -> (ShareManager, ShareManager, LoopLink) {
        let a = LoopLink(name: "Tablet", platform: "android"), b = LoopLink(name: "Telefon", platform: "ios")
        a.other = b; b.other = a
        b.hook = guestHook
        let host = ShareManager(transport: a, settings: .shared, registry: .shared)
        let guest = ShareManager(transport: b, settings: .shared, registry: .shared)
        host.lanFound("Telefon", name: "Telefon", platform: "ios")
        guest.lanFound("Tablet", name: "Tablet", platform: "android")
        spin("bulma") { host.peers.count == 1 && guest.peers.count == 1 }
        return (host, guest, b)
    }

    private func start(_ host: ShareManager, _ guest: ShareManager, collab: Bool) -> (CanvasUi, String) {
        let store = EditorDependencies.shared.canvases
        var c = store.create(kind: .ART, name: "Ortak tuval")
        c.pages = [[line("a", 0)]]
        store.save(c)
        host.startLive("Telefon", c, collab: collab)
        spin("yayın onayı") { guest.liveRequest != nil }
        guest.answerLiveRequest(true)
        spin("ilk paket") { guest.liveCanvas != nil && host.liveOut != nil }
        host.attachEditor(c.localId, owner: "ed")
        XCTAssertEqual(guest.liveCanvas?.pages.first?.map(\.id), ["a"])
        return (c, guest.liveIn!.canvasId)
    }

    func testOneWayBroadcastEndToEnd() {
        let (host, guest, link) = pair()
        let (first, _) = start(host, guest, collab: false)
        XCTAssertFalse(host.liveOut!.collab)
        XCTAssertFalse(guest.liveIn!.collab)
        var next = first; next.pages = [[line("a", 0), line("b", 60)]]
        host.publishLive(next)
        spin("fark") { guest.liveCanvas?.pages.first?.map(\.id) == ["a", "b"] }
        host.publishInk(first.localId, stroke: "s1", brush: "MARKER", color: "#FF0000", size: 5, opacity: 1, points: [StrokePoint(1, 2), StrokePoint(3, 4)])
        spin("mürekkep") { guest.liveInk["s1"]?.pts.count == 6 }
        host.pauseLive(first.localId, owner: "ed")
        spin("ara") { guest.liveIn?.paused == true }
        host.resumeLive(first.localId, owner: "ed")
        spin("sürdür") { guest.liveIn?.paused == false }
        link.send("Tablet", ShareWire.encode(ShareWire.LIVE_RESYNC, Data("{}".utf8)))
        RunLoop.main.run(until: Date().addingTimeInterval(0.3))
        var third = next; third.pages = [[line("a", 0), line("b", 60), line("c", 120)]]
        host.publishLive(third)
        spin("tam paket") { guest.liveCanvas?.pages.first?.map(\.id) == ["a", "b", "c"] }
        host.stopLive()
        spin("bitti") { guest.liveIn?.ended == true }
    }

    func testCollabEditsFlowBothWaysAndPermission() {
        let (host, guest, _) = pair()
        let (first, guestId) = start(host, guest, collab: true)
        XCTAssertTrue(host.liveOut!.collab && host.liveOut!.collabCapable)
        XCTAssertTrue(guest.liveIn!.collab)
        var hostDoc = first
        host.collabEdits.sink { e in
            hostDoc.pages[e.page] = CollabSync.merge(hostDoc.pages[e.page], e.diff)
            host.collabApplied(e.editId)
            host.publishLive(hostDoc)
        }.store(in: &bag)
        let editor0 = guest.liveCanvas!
        XCTAssertEqual(editor0.localId, guestId)
        guest.guestAttach(editor0)
        guest.publishGuestInk(guestId, stroke: "g1", brush: "MARKER", color: "#0000FF", size: 6, opacity: 1, points: [StrokePoint(1, 1), StrokePoint(2, 2)])
        spin("izleyen mürekkebi") { host.remoteInk["g1"] != nil }
        var drawn = editor0; drawn.pages = [editor0.pages[0] + [line("g1", 80, "#0000FF")]]
        guest.guestLocal(drawn)
        spin("yayıncıda") { hostDoc.pages[0].map(\.id) == ["a", "g1"] }
        spin("izleyende") { guest.liveCanvas?.pages.first?.map(\.id) == ["a", "g1"] }
        let back = guest.guestRemote(guest.liveCanvas!, editor: drawn)
        XCTAssertEqual(back.shown.pages[0].map(\.id), ["a", "g1"])
        XCTAssertTrue(back.forHistory.values.allSatisfy { $0.upserts.isEmpty })
        hostDoc.pages = [hostDoc.pages[0] + [line("h1", 140)]]
        host.publishLive(hostDoc)
        spin("yayıncı çizgisi") { guest.liveCanvas?.pages.first?.map(\.id) == ["a", "g1", "h1"] }
        host.setCollab(false)
        spin("izin kapandı") { guest.liveIn?.collab == false }
        var g2 = back.shown; g2.pages = [back.shown.pages[0] + [line("g2", 30)]]
        guest.guestLocal(g2)
        RunLoop.main.run(until: Date().addingTimeInterval(0.5))
        XCTAssertFalse(hostDoc.pages[0].contains { $0.id == "g2" })
        host.setCollab(true)
        spin("izin açıldı") { guest.liveIn?.collab == true }
        host.pauseLive(first.localId, owner: "ed")
        spin("ara") { guest.liveIn?.paused == true }
        var g3 = back.shown; g3.pages = [back.shown.pages[0] + [line("g3", 30)]]
        guest.guestLocal(g3)
        RunLoop.main.run(until: Date().addingTimeInterval(0.4))
        XCTAssertFalse(hostDoc.pages[0].contains { $0.id == "g3" })
        host.resumeLive(first.localId, owner: "ed")
        spin("bekleyen gönderildi") { hostDoc.pages[0].contains { $0.id == "g3" } }
        host.stopLive()
        spin("bitti") { guest.liveIn?.ended == true }
    }

    func testRejectedEditRevertsOnGuest() throws {
        var held: [Data] = []
        var hold = false
        let (host, guest, link) = pair(guestHook: { d in
            if hold, (try? ShareWire.decode(d))?.type == ShareWire.LIVE_EDIT { held.append(d); return nil }
            return d
        })
        _ = start(host, guest, collab: true)
        let editor0 = guest.liveCanvas!
        guest.guestAttach(editor0)
        var reverted: CollabGuest.Remote?
        guest.guestRevert.sink { reverted = $0 }.store(in: &bag)
        hold = true
        var bad = editor0; bad.pages = [editor0.pages[0] + [line("bad", 10)]]
        guest.guestLocal(bad)
        spin("yolda") { !held.isEmpty }
        host.setCollab(false)
        spin("izin kapandı") { guest.liveIn?.collab == false }
        hold = false
        for d in held { link.send("Tablet", d) }
        spin("ret") { reverted != nil }
        XCTAssertEqual(reverted?.shown.pages[0].map(\.id), ["a"])
        host.stopLive()
    }

    func testOldGuestWithoutCollabSeesOneWay() throws {
        let (host, guest, _) = pair(guestHook: { d in
            guard let m = try? ShareWire.decode(d), m.type == ShareWire.HELLO, var h = try? m.header(ShareHello.self) else { return d }
            h.features = []
            return ShareWire.encode(ShareWire.HELLO, h)
        })
        _ = start(host, guest, collab: true)
        XCTAssertFalse(host.liveOut!.collabCapable)
        XCTAssertFalse(host.liveOut!.collab)
        host.stopLive()
    }
}
