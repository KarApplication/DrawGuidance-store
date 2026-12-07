import XCTest
@testable import DrawGuidance

/// v59 C9 "Paket içerikleri" penceresi (Android `PackWindows` testleri): modun pencereleri, taban paketlerin uygulamada
/// zaten olan öğelerinin atlanması, paket yoksa düğmenin gizlenmesi, zorunlu güncelleme penceresi metni.
@MainActor
final class V59K9Tests: XCTestCase {
    private var root: URL!

    override func setUp() async throws {
        root = FileManager.default.temporaryDirectory.appendingPathComponent("packs-\(UUID().uuidString)")
    }

    override func tearDown() async throws { try? FileManager.default.removeItem(at: root) }

    private func install(_ mode: String, _ id: String, _ items: [PackStore.Item]) throws {
        let dir = root.appendingPathComponent(mode.lowercased()).appendingPathComponent(id)
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let m = PackStore.Manifest(id: id, name: id, mode: mode, version: 1, items: items)
        try JSONEncoder().encode(m).write(to: dir.appendingPathComponent(PackStore.MANIFEST))
    }

    func testWindowsPerModeAndBuiltinItemsSkipped() throws {
        XCTAssertEqual(PackWindows.forMode("comic"), ["balloons", "shapes"])
        XCTAssertEqual(PackWindows.forMode("NOTES"), ["shapes", "diagrams"])
        XCTAssertEqual(PackWindows.forMode("ART"), ["shapes"])
        XCTAssertEqual(PackWindows.forMode("KIDS"), [])
        let builtinDiagram = "diagram-" + DiagramKind.FLOW.rawValue.lowercased()
        try install("NOTES", "base-notes", [
            PackStore.Item(id: builtinDiagram, window: "diagrams", title: "Akış", file: "d/flow.png"),
            PackStore.Item(id: "diagram-yeni", window: "diagrams", title: "Yeni", file: "d/yeni.png", w: 200, h: 100),
        ])
        try install("NOTES", "uzay", [PackStore.Item(id: builtinDiagram, window: "diagrams", title: "Akış 2", file: "d/flow.png")])
        let packs = PackStore(root: root).packs
        XCTAssertTrue(PackWindows.builtin("diagrams", builtinDiagram))
        XCTAssertFalse(PackWindows.builtin("diagrams", "diagram-yeni"))
        let items = PackWindows.items(packs, mode: "NOTES", window: "diagrams")
        // Taban paketin yerleşik öğesi atlanır; taban olmayan paketin aynı kimlikli öğesi kalır
        XCTAssertEqual(Set(items.map { $0.pack.id + "/" + $0.item.id }), ["base-notes/diagram-yeni", "uzay/\(builtinDiagram)"])
        XCTAssertTrue(PackWindows.hasAny(packs, mode: "NOTES"))
        XCTAssertFalse(PackWindows.hasAny(packs, mode: "ART"))
        XCTAssertFalse(PackWindows.hasAny([], mode: "NOTES"))
        XCTAssertEqual(PackWindows.titleKey("diagrams"), "v43_pack_window_diagrams")
    }

    func testBalloonBuiltinAndUpdateText() {
        let id = "balloon-" + (BalloonStyle.allCases.first?.rawValue.lowercased() ?? "")
        XCTAssertTrue(PackWindows.builtin("balloons", id))
        XCTAssertFalse(PackWindows.builtin("balloons", "balloon-yok"))
        // Zorunlu güncelleme metni App Store'u söyler (Android metni Google Play der)
        let text = NSLocalizedString("ios.inbox.update_required_text", comment: "")
        XCTAssertNotEqual(text, "ios.inbox.update_required_text")
        XCTAssertTrue(text.contains("App Store"))
        XCTAssertEqual(ForceUpdateView.storeURL.absoluteString, "itms-apps://apps.apple.com/app/id6834536997")
    }
}
