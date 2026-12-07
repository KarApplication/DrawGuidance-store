import XCTest
@testable import DrawGuidance

/// v59 K24 (Android `V59K24*` ile aynı beklentiler).
final class V59K24Tests: XCTestCase {
    private func alpha(_ strokes: [Stroke]) -> [UInt8] {
        let img = StrokeRenderer.render(strokes, canvasWidth: 400, canvasHeight: 300, scale: 1)
        return HarmonyRenderer.argbPixels(img, 400, 300).map { UInt8(($0 >> 24) & 0xFF) }
    }

    /// Silgi hatası: temizlik gerekli silgiyi atıp silinen yeri geri getirmemeli (kurşun kalem, uç boyu, eğim, 3B gölge).
    func testPruningNeverBringsErasedInkBack() {
        let variants: [(String, BrushParams?)] = [
            ("plain", nil),
            ("tipMax2", BrushParams(tip: { var t = TipParams(); t.minSize = 2; t.maxSize = 2; return t }())),
            ("tilt2", BrushParams(tiltWidth: 2)),
            ("tube", BrushParams(tube: TubeParams(shadow: 1))),
        ]
        var problems: [String] = []
        for (name, params) in variants {
            for t in [BrushType.PENCIL, .INK_PEN, .MARKER, .CHARCOAL, .BRUSH_3D, .OIL_PAINT] {
                let line = Stroke(id: "l", points: (0..<20).map { StrokePoint(40 + Float($0) * 15, 150, pressure: 1, tilt: 1) }, colorHex: "#203040",
                                  brushType: t, sizePx: 30, opacity: 1, order: 0, params: params)
                let edge = Stroke(id: "e", points: (0..<20).map { StrokePoint(30 + Float($0) * 17, 128) }, colorHex: "#000000",
                                  brushType: .ERASER, sizePx: 8, opacity: 1, order: 1)
                let set = [line, edge]
                let pruned = ErasedStrokePruner.prune(set)
                let a = alpha(set), b = alpha(pruned)
                let d = zip(a, b).filter { abs(Int($0) - Int($1)) > 40 }.count
                if d > 10 { problems.append("\(name) \(t): \(pruned.map(\.id)) fark=\(d)") }
            }
        }
        XCTAssertTrue(problems.isEmpty, problems.joined(separator: "\n"))
    }

    func testUselessEraserAndFullyErasedStillRemoved() {
        let line = Stroke(id: "l", points: (0..<20).map { StrokePoint(40 + Float($0) * 15, 150) }, colorHex: "#203040", brushType: .INK_PEN, sizePx: 10, opacity: 1, order: 0)
        let far = Stroke(id: "far", points: [StrokePoint(30, 20), StrokePoint(370, 20)], colorHex: "#000000", brushType: .ERASER, sizePx: 10, opacity: 1, order: 1)
        XCTAssertEqual(ErasedStrokePruner.prune([line, far]).map(\.id), ["l"])
        let cover = Stroke(id: "c", points: (0..<20).map { StrokePoint(30 + Float($0) * 18, 150) }, colorHex: "#000000", brushType: .ERASER, sizePx: 60, opacity: 1, order: 1)
        XCTAssertTrue(ErasedStrokePruner.prune([line, cover]).isEmpty)
    }

    // MARK: Fırça ön ayarları

    func testPresetTable() {
        let all = BrushPresets2D.all
        XCTAssertEqual(all.count, 62)
        XCTAssertEqual(Set(all.map(\.id)).count, all.count)
        XCTAssertEqual(BrushPresets2D.of(.PENCILS).count, 12)
        XCTAssertEqual(BrushPresets2D.of(.INKING).count, 15)
        XCTAssertEqual(BrushPresets2D.of(.CALLIGRAPHY).count, 7)
        XCTAssertEqual(BrushPresets2D.of(.MARKERS).count, 9)
        XCTAssertEqual(BrushPresets2D.of(.PAINTING).count, 19)
        XCTAssertEqual(BrushPresets2D.byId("pencil_2b")?.base, .PENCIL)
        XCTAssertEqual(BrushPresets2D.byId("pencil_coarse")?.params?.grain?.textureId, "builtin:charcoal")
        XCTAssertEqual(BrushPresets2D.byId("ink_pixel")?.params?.tip?.shape, .SQUARE)
        for p in all {
            XCTAssertNotEqual(p.base, .ERASER)
            XCTAssertNotEqual(L(p.nameKey), p.nameKey, "ad çevrilmemiş: \(p.id)")
        }
        for c in BrushPresets2D.Category.allCases { XCTAssertNotEqual(L("v59_bpc_" + c.rawValue), "v59_bpc_" + c.rawValue) }
    }

    func testArtisticDrawingFeatures() {
        for f in [V56Flags.Feature.SYMMETRY, .TRANSFORM_PANEL, .ADV_TRANSFORM, .ADV_REPEAT, .ADV_APPEARANCE, .ADV_EFFECTS] {
            XCTAssertTrue(V56Flags.enabled(f, .SIMPLE_ART), "\(f)")
        }
        XCTAssertFalse(V56Flags.enabled(.ADV_PATHFINDER, .SIMPLE_ART))
    }
}
