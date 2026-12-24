import XCTest
@testable import DrawGuidance

/// v64 K4e (Android `V64K4eRulesTest`, `V64K4eUiTest`): boya kutusu önce seçer sonra boyar (şekil, kapalı kalem
/// çizimi, boşta arka plan), gradyan aynı yolla uygulanır; gradyan aracının durak kuralları; yalnız sanatsal/vektörel.
@MainActor
final class V64K4eTests: XCTestCase {
    private func makeEditor(kind: CanvasKind) async throws -> EditorViewModel {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("k4e-\(UUID().uuidString)")
        let canvases = CanvasStore(directory: dir)
        let c = canvases.create(kind: kind, name: "K4e")
        let defaults = try XCTUnwrap(UserDefaults(suiteName: "k4e-\(UUID().uuidString)"))
        let deps = EditorDependencies(canvases: canvases, prefs: EditorPrefsStore(defaults: defaults),
                                      palette: ColorPaletteStore(defaults: defaults), images: nil, models3d: nil, model3dResults: nil)
        let vm = EditorViewModel(canvasLocalId: c.localId, deps: deps)
        for _ in 0..<250 where !vm.loaded { try await Task.sleep(nanoseconds: 20_000_000) }
        XCTAssertTrue(vm.loaded, "tuval yüklenmedi")
        return vm
    }

    func testGradientStops() {
        let g = GradientSpec(colors: ["#000000", "#FFFFFF"])
        let a = V64Gradient.addStop(g, 0)
        XCTAssertEqual(a.0.colors, ["#000000", "#000000", "#FFFFFF"]); XCTAssertEqual(a.1, 1)
        let m = V64Gradient.moveStop(V64Gradient.setStop(a.0, 1, "#ff0000"), 1, 1)
        XCTAssertEqual(m.0.colors, ["#000000", "#FFFFFF", "#FF0000"]); XCTAssertEqual(m.1, 2)
        XCTAssertEqual(V64Gradient.moveStop(m.0, 2, 1).0, m.0)
        let r = V64Gradient.removeStop(m.0, 2)
        XCTAssertEqual(r.0.colors, ["#000000", "#FFFFFF"]); XCTAssertEqual(r.1, 1)
        XCTAssertEqual(V64Gradient.removeStop(r.0, 0).0, r.0)
        var big = g
        for _ in 0..<10 { big = V64Gradient.addStop(big, 0).0 }
        XCTAssertEqual(big.colors.count, V64Gradient.maxStops)
        XCTAssertEqual(V64Gradient.reverse(g).colors, ["#FFFFFF", "#000000"])
        XCTAssertEqual(V64Gradient.angle(GradientSpec(colors: g.colors, radial: true), -10).angle, 350)
        XCTAssertTrue(V64BucketRules.applies(.ART) && V64BucketRules.applies(.SIMPLE_ART))
        XCTAssertFalse(V64BucketRules.applies(.NOTES) || V64BucketRules.applies(.COMIC) || V64BucketRules.applies(.KIDS))
    }

    /// Seçili şeklin saydam menüsündeki Canlandır: alt panelde kendi sekmesini açar ve oynatır; canlandırılamayan şekilde yok.
    func testAnimateFromSelectionMenu() async throws {
        let vm = try await makeEditor(kind: .NOTES)
        let style = ShapeStyle(strokeColorHex: "#000000", strokeWidth: 3)
        let pendulum = try XCTUnwrap(ShapeFactory.build("lib.sci.phys.pendulum", P(100, 100), P(500, 500), style: style, id: "sarkac", order: 0))
        let rect = try XCTUnwrap(ShapeFactory.build("RECTANGLE", P(600, 600), P(700, 700), style: style, id: "kutu", order: 1))
        vm.store.commit([pendulum, rect])
        vm.store.select(["kutu"])
        XCTAssertFalse(vm.canAnimateSelected())
        vm.store.select(["sarkac"])
        XCTAssertTrue(vm.canAnimateSelected())
        vm.animateSelected()
        let ctl = vm.shapes.paramShapes
        XCTAssertEqual(ctl.anim?.strokeId, "sarkac")
        // Şekil düzenleme açılmaz; alt panelde kendi sekmesi var
        XCTAssertNotEqual(vm.mode, .SHAPE_EDIT)
        XCTAssertEqual(vm.animPanel, "sarkac")
        func params() -> [String: String] { vm.store.canvas?.strokes.first { $0.id == "sarkac" }?.shape?.params ?? [:] }
        let before = pendulum.shape?.params ?? [:]
        ctl.seek(0.5)
        XCTAssertNotNil(params()[ParamValues.TIME])
        // Durdur: şekil eski haline döner, sekme açık kalır ve ayarlar yine değişir
        ctl.resetAnim()
        XCTAssertEqual(params(), before)
        XCTAssertEqual(vm.animPanel, "sarkac")
        ctl.setSpeed(2)
        XCTAssertEqual(ctl.anim?.speed, 2)
        // Önizleme sürerken belge değişirse kare değerleri belgeye yazılmaz
        ctl.seek(0.4)
        vm.store.commit((vm.store.canvas?.strokes ?? []).filter { $0.id != "kutu" })
        XCTAssertFalse(vm.store.inPreview)
        XCTAssertEqual(params(), before)
        ctl.seek(0.4)
        vm.store.undo()
        XCTAssertEqual(vm.store.canvas?.strokes.count, 2)
        XCTAssertEqual(params(), before)
        ctl.closePanel()
        XCTAssertNil(ctl.anim)
        XCTAssertNil(vm.animPanel)
        // Düzenlerken Canlandır: düzenleme kapanır
        vm.store.select(["sarkac"])
        vm.shapes.editSelected()
        XCTAssertEqual(vm.mode, .SHAPE_EDIT)
        vm.animateSelected()
        XCTAssertEqual(vm.mode, .SELECT)
        XCTAssertEqual(vm.store.selection, ["sarkac"])
        XCTAssertEqual(vm.animPanel, "sarkac")
        ctl.closePanel()
    }

    func testBucketSelectsThenPaints() async throws {
        let vm = try await makeEditor(kind: .SIMPLE_ART)
        let rect = try XCTUnwrap(ShapeFactory.build("RECTANGLE", P(100, 100), P(300, 300),
                                                    style: ShapeStyle(strokeColorHex: "#000000", strokeWidth: 4, fillColorHex: "#FFFFFF"), id: "rect", order: 0))
        let pts = (0...60).map { i -> StrokePoint in
            let a = Double(i) / 60 * 2 * .pi
            return StrokePoint(x: 700 + 120 * Float(cos(a)), y: 700 + 120 * Float(sin(a)))
        }
        let ring = Stroke(id: "ring", points: pts, colorHex: "#000000", brushType: .PENCIL, sizePx: 6, opacity: 1, order: 1)
        XCTAssertTrue(InkFill.isClosed(ring))
        vm.store.commit([rect, ring])
        vm.startBucket(BucketPaint(colorHex: "#E53935"))
        XCTAssertEqual(vm.canvasPick, .BUCKET)
        XCTAssertEqual(vm.bucketAt(P(200, 200), tolerance: 8), "element")
        XCTAssertEqual(vm.store.selection, ["rect"])
        XCTAssertEqual(vm.store.canvas?.strokes.first { $0.id == "rect" }?.shape?.style.fillColorHex, "#E53935")
        XCTAssertEqual(vm.bucketAt(P(700, 700), tolerance: 8), "element")
        XCTAssertTrue(vm.store.canvas?.strokes.contains { $0.id == InkFill.PREFIX + "ring" } == true)
        XCTAssertTrue(vm.store.selection.contains("ring"))
        XCTAssertEqual(vm.bucketAt(P(900, 100), tolerance: 8), "background")
        XCTAssertEqual(vm.store.canvas?.pagePaperHex.uppercased(), "#E53935")
        XCTAssertTrue(vm.store.selection.isEmpty)
        let g = GradientSpec(colors: ["#1E88E5", "#8E24AA"], angle: 45)
        vm.startBucket(BucketPaint(gradient: g))
        XCTAssertEqual(vm.bucketAt(P(150, 150), tolerance: 8), "element")
        XCTAssertEqual(vm.store.canvas?.strokes.first { $0.id == "rect" }?.shape?.style.fillGradient, g)
        XCTAssertEqual(vm.bucketAt(P(950, 950), tolerance: 8), "background")
        XCTAssertEqual(vm.store.canvas?.pageBackground.gradient, g)
        vm.setMode(.ADD)
        XCTAssertNil(vm.bucket)
        XCTAssertEqual(vm.canvasPick, .NONE)
    }
}
