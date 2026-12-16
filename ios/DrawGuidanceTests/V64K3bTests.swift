import XCTest
@testable import DrawGuidance

/// v64 K3 (Android `V64K3bRulesTest` ile aynı): katman hiyerarşisi, sayıyla konum/boyut ve döndürme.
final class V64K3bTests: XCTestCase {
    let a = Layer(id: "a", name: "A"), b = Layer(id: "b", name: "B"), c = Layer(id: "c", name: "C")

    func testGroupUngroupLeaveEnterMove() {
        var ls = LayerTree.group([a, b, c], "b", "g", "Grup 1")
        XCTAssertEqual(ls.map(\.id), ["a", "b", "g", "c"])
        XCTAssertEqual(ls[1].parentId, "g"); XCTAssertTrue(ls[2].group)
        XCTAssertEqual(LayerTree.depth(ls, "b"), 1)
        XCTAssertEqual(LayerTree.drawable(ls, "g"), "b")
        ls = LayerTree.enter(ls, "a", up: true)!
        XCTAssertEqual(ls.map(\.id), ["b", "a", "g", "c"])
        ls = LayerTree.move(ls, "g", 1)!
        XCTAssertEqual(ls.map(\.id), ["c", "b", "a", "g"])
        XCTAssertNil(LayerTree.move(ls, "g", 1))
        XCTAssertEqual(LayerTree.move(ls, "b", 1)!.map(\.id), ["c", "a", "b", "g"])
        ls = LayerTree.leave(ls, "a")
        XCTAssertEqual(ls.map(\.id), ["c", "b", "g", "a"])
        ls = LayerTree.ungroup(ls, "g")
        XCTAssertEqual(ls.map(\.id), ["c", "b", "a"])
    }

    func testEffective() {
        let ls = LayerTree.group([a, b], "a", "g", "G").map { l -> Layer in var o = l; if o.id == "g" { o.visible = false; o.locked = true; o.opacity = 0.5 }; return o }
        let ea = LayerTree.effective(ls).first { $0.id == "a" }!
        XCTAssertFalse(ea.visible); XCTAssertTrue(ea.locked); XCTAssertEqual(ea.opacity, 0.5, accuracy: 1e-6)
        let s1 = Stroke(id: "s1", points: [StrokePoint(0, 0), StrokePoint(1, 1)], colorHex: "#000000", brushType: .INK_PEN, sizePx: 2, opacity: 1, order: 0, layerId: "a")
        var s2 = s1; s2.id = "s2"; s2.layerId = "b"
        XCTAssertEqual(Layers.visible([s1, s2], ls).map(\.id), ["s2"])
        XCTAssertEqual(Layers.lockedIds([s1, s2], ls), ["s1"])
    }

    func testNumericBoxAndRotation() {
        let s = Stroke(id: "s", points: [StrokePoint(10, 20), StrokePoint(110, 70)], colorHex: "#000000", brushType: .INK_PEN, sizePx: 4, opacity: 1, order: 0)
        let out = V64Props.setBox([s], ["s"], 0, 0, 200, 100)!
        let bb = V56Vector.pointBounds(out)!
        XCTAssertEqual(bb[2], 200, accuracy: 0.01); XCTAssertEqual(bb[3], 100, accuracy: 0.01)
        let rb = V56Vector.pointBounds(V64Props.rotate([s], ["s"], 90)!)!
        XCTAssertEqual(rb[2] - rb[0], 50, accuracy: 0.05); XCTAssertEqual(rb[3] - rb[1], 100, accuracy: 0.05)
    }
}
