import XCTest
@testable import DrawGuidance

/// v59 K11: çift fırça (C1.9), fırça kütüphanesi ve kişisel fırçalar (C1.11), leke (C1.12), Pencil Pro sıkma (C2).
/// Android `V59K11Test` ile aynı denetimler.
@MainActor
final class V59K11Tests: XCTestCase {
    func testDualBrushAndLibraryPresets() {
        var pen = BrushStyle3.preset(BrushStyle3.PEN)
        pen.dual = BrushStyle3.CHARCOAL
        XCTAssertEqual(pen.encode(), "p=pen;du=charcoal")
        XCTAssertEqual(BrushStyle3.decode("p=pen;du=charcoal"), pen)
        XCTAssertNil(BrushStyle3.decode("p=pen;du=bilinmeyen")?.dual)
        let look = StrokeLook3.of(pen)
        XCTAssertEqual(look.grain, Grain3.CHARCOAL); XCTAssertEqual(look.hardness, 1)
        var leaves = BrushStyle3.preset(BrushStyle3.PEN); leaves.dual = BrushStyle3.LEAVES
        XCTAssertEqual(StrokeLook3.of(leaves).stampKind, Stamp3.LEAF)
        XCTAssertEqual(BrushStyle3.PRESETS.count, 17)
        for id in [BrushStyle3.PASTEL, BrushStyle3.FELT, BrushStyle3.OIL, BrushStyle3.BALLPOINT, BrushStyle3.CHROME, BrushStyle3.LEAVES, BrushStyle3.STARS] {
            XCTAssertEqual(BrushStyle3.preset(id).encode(), "p=\(id)")
        }
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.CHROME).material, Material3.METAL)
        XCTAssertEqual(Sketch3DView.BRUSH_PRESETS.count, 17)
    }

    func testSmudge() {
        let pts: [Float] = (0..<15).map { $0 % 3 == 0 ? Float($0 / 3) : 0 }
        let blue = Int32(bitPattern: 0xFF00_00FF), red = Int32(bitPattern: 0xFFFF_0000)
        let s = Stroke3("s", pts, blue, 0.1)
        let (out, carried) = Smudge3.stroke(s, [0, 1, 0.5, 0, 0], red, 1)
        XCTAssertEqual(out.colors![1], red)
        XCTAssertEqual(out.colors![0], blue)
        XCTAssertNotEqual(out.colors![2], blue)
        XCTAssertGreaterThan(UInt32(bitPattern: carried) & 0xFF, 0)
        XCTAssertEqual(Smudge3.stroke(s, [0, 0, 0, 0, 0], red, 1).0, s)
        var px = (0..<256).map { $0 % 32 < 16 ? UInt32(0xFFFF_0000) : UInt32(0xFF00_00FF) }
        let dabs: [(Float, Float, Float)] = [(0.25, 0.5, 3), (0.5625, 0.5, 3), (0.6875, 0.5, 3)]
        Smudge3.texture(&px, 32, 8, dabs, 0.8)
        XCTAssertGreaterThan(px[4 * 32 + 20] >> 16 & 0xFF, 60)
    }

    func testPersonalBrushesAndSqueeze() {
        let defaults = UserDefaults(suiteName: "v59k11-\(UUID().uuidString)")!
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("m", "M", []))
        vm.styleDefaults = defaults
        vm.loadPersonal()
        vm.setPreset(BrushStyle3.OIL)
        vm.updateBrushStyle { $0.hardness = 0.33; $0.dual = BrushStyle3.CHARCOAL }
        let id = vm.savePersonalBrush("Yağlı")
        XCTAssertEqual(vm.personalId, id)
        vm.updateBrushStyle { $0.hardness = 0.7 }
        XCTAssertEqual(vm.personal.first?.style.hardness, 0.7)
        vm.setPreset(BrushStyle3.OIL)
        XCTAssertNil(vm.personalId)
        XCTAssertEqual(vm.brushStyle.hardness, 0.33)
        let vm2 = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("m2", "M", []))
        vm2.styleDefaults = defaults
        vm2.loadPersonal()
        XCTAssertEqual(vm2.personal.count, 1)
        vm2.setPersonal(id)
        XCTAssertEqual(vm2.brushStyle.dual, BrushStyle3.CHARCOAL)
        vm2.deletePersonal(id)
        XCTAssertTrue(vm2.personal.isEmpty)
        // Sıkma: silgiye geç eylemi silgiyi açar, ikinci sıkma geri döner; palet eylemi fırça ayarlarını açar
        vm2.setTool(.PEN)
        vm2.pencilSqueeze(.switchEraser)
        XCTAssertEqual(vm2.tool, .ERASER)
        vm2.pencilSqueeze(.switchEraser)
        XCTAssertEqual(vm2.tool, .PEN)
        let before = vm2.squeezeOpensBrush
        vm2.pencilSqueeze(.showInkAttributes)
        XCTAssertNotEqual(vm2.squeezeOpensBrush, before)
        vm2.pencilSqueeze(.ignore)
        XCTAssertEqual(vm2.tool, .PEN)
    }
}
