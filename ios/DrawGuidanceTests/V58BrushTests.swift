import XCTest
@testable import DrawGuidance

/// v58 B1 3B fırça (Android `V58BrushTest` ve `V58Brush3ViewModelTest` ile aynı beklenen değerler): ön ayarlar ve kayıt
/// metni, dinamikler, renk titreşimi, yazılım ve Metal çizicide nokta başına renk ve örtücülük, ön ayar başına ayarlar.
@MainActor
final class V58BrushTests: XCTestCase {
    func testPresetsAndEncoding() {
        // v59 K11 kütüphaneye 7 ön ayar eklendi (ilk 10 aynı sırada)
        XCTAssertEqual(Array(BrushStyle3.PRESETS.map(\.preset).prefix(10)),
                       ["pen", "ink", "marker", "wide", "graphite", "charcoal", "gouache", "watercolor", "spray", "calligraphy"])
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.WATERCOLOR).encode(), "p=watercolor")
        var changed = BrushStyle3.preset(BrushStyle3.WATERCOLOR)
        changed.streamline = 0.45; changed.taperEnd = 0.1; changed.render = BrushStyle3.RENDER_BLEND
        XCTAssertEqual(changed.encode(), "p=watercolor;sl=0.45;te=0.1;rm=2")
        XCTAssertEqual(BrushStyle3.decode(changed.encode()), changed)
        XCTAssertNil(BrushStyle3.decode(nil))
        XCTAssertEqual(BrushStyle3.decode("p=ink;zz=3"), BrushStyle3.preset(BrushStyle3.INK))
        XCTAssertEqual(BrushStyle3.forBrush(.MARKER).preset, BrushStyle3.MARKER)
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.WATERCOLOR).facing, Stroke3.FACING_PLANE)
    }

    private func line(_ n: Int) -> [Float] { (0..<n).map { Float($0) } }

    func testTaperPressureTiltAndFade() {
        let s = line(21)
        let ink = BrushStyle3.preset(BrushStyle3.INK)
        let r = Dynamics3.apply(ink, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil, color: Int32(bitPattern: 0xFF00_0000), seed: 1)
        XCTAssertEqual(r.widths[0], ink.minTip, accuracy: 1e-4)
        XCTAssertEqual(r.widths[20], ink.minTip, accuracy: 1e-4)
        XCTAssertEqual(r.widths[10], 1, accuracy: 1e-4)
        XCTAssertNil(r.opacities)
        let g = BrushStyle3.preset(BrushStyle3.GRAPHITE)
        let flat = Dynamics3.apply(g, s, 20, pressures: nil, tilts: [Float](repeating: 0.2, count: 21), speeds: nil, dirs: nil, orients: nil, color: 0, seed: 1)
        let tilted = Dynamics3.apply(g, s, 20, pressures: nil, tilts: [Float](repeating: 0.9, count: 21), speeds: nil, dirs: nil, orients: nil, color: 0, seed: 1)
        XCTAssertGreaterThan(tilted.widths[10], flat.widths[10] * 1.5)
        XCTAssertLessThan(tilted.opacities![10], 0.75)
        XCTAssertNil(flat.opacities)
        let sp = Dynamics3.apply(BrushStyle3.preset(BrushStyle3.SPRAY), s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil, color: 0, seed: 1)
        XCTAssertEqual(sp.opacities![0], 1, accuracy: 1e-4)
        XCTAssertEqual(sp.opacities![20], 0.4, accuracy: 1e-4)
        let c = BrushStyle3.preset(BrushStyle3.CALLIGRAPHY)
        let along = Dynamics3.apply(c, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: [Float](repeating: 30 * .pi / 180, count: 21), orients: nil, color: 0, seed: 1)
        let across = Dynamics3.apply(c, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: [Float](repeating: 120 * .pi / 180, count: 21), orients: nil, color: 0, seed: 1)
        XCTAssertEqual(along.widths[10], c.nibMin, accuracy: 1e-3)
        XCTAssertEqual(across.widths[10], 1, accuracy: 1e-3)
    }

    func testColorDynamicsMatchAndroid() {
        let wc = BrushStyle3.preset(BrushStyle3.WATERCOLOR)
        let a = Dynamics3.apply(wc, line(5), 4, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil,
                                color: Int32(bitPattern: 0xFF33_66CC), seed: Rng3.seedOf("stroke-1"))
        XCTAssertEqual(Set(a.colors!).count, 1)
        XCTAssertEqual(a.colors![0], Int32(bitPattern: 0xFF3F_78CC), "Android ile aynı renk")
        let hsv = Dynamics3.rgbToHsv(Int32(bitPattern: 0xFF33_66CC))
        XCTAssertEqual(Dynamics3.hsvToRgb(hsv.0, hsv.1, hsv.2, 0xFF), Int32(bitPattern: 0xFF33_66CC))
    }

    private func pointStroke() -> Stroke3 {
        Stroke3("s", [-2, 0, 0, 0, 0, 0, 2, 0, 0], Int32(bitPattern: 0xFF00_0000), 0.5, opacities: [1, 0.6, 0.2],
                colors: [Int32(bitPattern: 0xFFFF_0000), Int32(bitPattern: 0xFFFF_0000), Int32(bitPattern: 0xFF00_00FF)])
    }

    func testSoftwareRendererUsesPointOpacityAndColor() {
        let view = View3(Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0, 0)), 200, 100, 40, 100, 50)
        let m = Model3D("m", "M", [], strokes: [pointStroke()], scene: SceneSettings(shadow: false, edges: false, ground: false))
        let f = Renderer3D.render(m, view, RenderOptions(supersample: 1, ground: false, shadow: false, background: 0xFFFF_FFFF))
        let left = f.color[50 * 200 + 30], right = f.color[50 * 200 + 170]
        XCTAssertGreaterThan(left >> 16 & 0xFF, 230); XCTAssertLessThan(left & 0xFF, 30)
        XCTAssertGreaterThan(right & 0xFF, 230); XCTAssertGreaterThan(right >> 16 & 0xFF, 150)
    }

    func testMetalSceneHasPointColors() {
        let view = View3(Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0, 0)), 200, 100, 40, 100, 50)
        let m = Model3D("m", "M", [], strokes: [pointStroke()], scene: SceneSettings(shadow: false, edges: false, ground: false))
        let sc = MetalRenderer3.build(m, view)
        XCTAssertTrue(sc.opaque.isEmpty)
        // v59: çizgi kendi çizim çağrısında, yarı saydam (sır şablonuyla)
        XCTAssertEqual(sc.strokes.count, 1)
        XCTAssertTrue(sc.strokes[0].translucent && sc.strokes[0].glaze)
        let f = MetalRenderer3.STROKE_FLOATS
        let v = sc.strokes[0].verts
        var alphas = Set<Float>(), blues = Set<Float>()
        for i in stride(from: 0, to: v.count, by: f) { alphas.insert(v[i + 6]); blues.insert(v[i + 5]) }
        XCTAssertTrue(alphas.contains(1)); XCTAssertTrue(alphas.contains { abs($0 - 0.2) < 1e-4 })
        XCTAssertTrue(blues.contains(1), "son noktanın mavisi")
    }

    private func sketch() -> Sketch3DModel {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", [], camera: Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0.5, 0))))
        vm.styleDefaults = UserDefaults(suiteName: "v58-brush-\(UUID().uuidString)")!
        vm.setViewport(900, 900)
        return vm
    }

    private func xyLine(_ x0: Float, _ y0: Float, _ x1: Float, _ y1: Float, _ n: Int = 40) -> [Float] {
        var out = [Float](repeating: 0, count: n * 2)
        for i in 0..<(n * 2) {
            let t: Float = Float(i / 2) / Float(n - 1)
            if i % 2 == 0 { out[i] = x0 + (x1 - x0) * t } else { out[i] = y0 + (y1 - y0) * t }
        }
        return out
    }

    func testPresetsProduceStyledStrokesAndSprayStaysInPlane() throws {
        let vm = sketch()
        vm.setPreset(BrushStyle3.WATERCOLOR)
        XCTAssertEqual(vm.brush, .INK)
        let id = try XCTUnwrap(vm.finishStroke(xyLine(200, 400, 700, 420), (0..<40).map { 0.3 + Float($0) * 0.015 }, straight: false))
        let s = try XCTUnwrap(vm.model?.strokes.first { $0.id == id })
        XCTAssertTrue(s.style!.hasPrefix("p=watercolor"))
        XCTAssertLessThanOrEqual(s.opacity, 0.5)
        XCTAssertNotNil(s.opacities); XCTAssertNotNil(s.colors)
        XCTAssertEqual(s.facing, Stroke3.FACING_PLANE)
        let back = try Model3DCodec.decode(Model3DCodec.encode(vm.model!)).strokes.first { $0.id == id }
        XCTAssertEqual(back, s)
        vm.setPreset(BrushStyle3.SPRAY)
        let sid = try XCTUnwrap(vm.finishStroke(xyLine(200, 600, 700, 600), nil, straight: false))
        let sp = try XCTUnwrap(vm.model?.strokes.first { $0.id == sid })
        for i in 0..<sp.count { XCTAssertEqual(sp.points[3 * i + 2], vm.plane.origin.z, accuracy: 1e-4) }
        XCTAssertNotNil(sp.opacities)
        vm.setBrush(.MARKER)
        XCTAssertEqual(vm.brushStyle.preset, BrushStyle3.MARKER)
    }

    func testSettingsAreRememberedPerPresetAndReset() {
        let vm = sketch()
        vm.setPreset(BrushStyle3.INK)
        vm.updateBrushStyle { $0.taperEnd = 0.4 }
        vm.setPreset(BrushStyle3.PEN)
        XCTAssertEqual(vm.brushStyle, BrushStyle3.preset(BrushStyle3.PEN))
        vm.setPreset(BrushStyle3.INK)
        XCTAssertEqual(vm.brushStyle.taperEnd, 0.4, accuracy: 1e-6)
        let vm2 = sketch()
        vm2.styleDefaults = vm.styleDefaults
        vm2.setPreset(BrushStyle3.INK)
        XCTAssertEqual(vm2.brushStyle.taperEnd, 0.4, accuracy: 1e-6, "yeni açılışta da hatırlanır")
        vm2.resetBrushStyle()
        XCTAssertEqual(vm2.brushStyle, BrushStyle3.preset(BrushStyle3.INK))
        XCTAssertNil(vm2.styleDefaults.string(forKey: Sketch3DModel.KEY_BRUSH3 + BrushStyle3.INK))
    }
}
