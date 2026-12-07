import XCTest
@testable import DrawGuidance

/// v59 K12: kılavuz çizgileri ve ufuk (C3); karışım modları, gruplar, kırpma ve katman maskesi, gölge, 11 ortam,
/// ızgaralı zemin, GLB ışıkları, TIFF ve PNG dizisi (C4). Android `V59K12Test` ile aynı denetimler.
@MainActor
final class V59K12Tests: XCTestCase {
    private let white: UInt32 = 0xFFFF_FFFF
    private let view = View3(Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0, 0)), 200, 100, 40, 100, 50)

    func testGridLinesAndHorizon() {
        let plane = Plane3(V3(0, 0, 0), V3(1, 0, 0), V3(0, 1, 0))
        XCTAssertTrue(GuideLines3.lines(plane, Assist3.off, 0.25).isEmpty)
        let g = GuideLines3.lines(plane, Assist3.grid, 0.5, 2)
        XCTAssertEqual(g.count, 18 * 6)
        for i in 0..<(g.count / 3) { XCTAssertEqual(g[3 * i + 2], 0, accuracy: 1e-5) }
        let iso = Plane3(V3(0, 0, 0), V3(1, 0, -1).normalized(), V3(-1, 2, -1).normalized())
        XCTAssertEqual(GuideLines3.lines(iso, Assist3.iso, 0.5, 2).count, 27 * 6)
        XCTAssertLessThanOrEqual(GuideLines3.lines(iso, Assist3.iso, 0.01, 100).count, 400 * 6)
        let v = View3(Camera3(yaw: 0, pitch: 20, persp: 0.6, zoom: 1, target: V3(0, 0, 0)), 400, 300, 80, 200, 150)
        let h = GuideLines3.horizon(v)!
        XCTAssertEqual(h[1], h[3], accuracy: 1.5)
        XCTAssertLessThan(h[1], 150)
        let far = v.project(v.eye + V3(0, 0, -1) * 5000)
        XCTAssertEqual(far[1], h[1], accuracy: 2)
    }

    func testBlendFormulas() {
        func b(_ m: Int, _ s: Float, _ d: Float) -> Float { Layers3.blend(m, s, s, s, d, d, d).0 }
        XCTAssertEqual(b(Layer3.BLEND_MULTIPLY, 0.5, 0.5), 0.25, accuracy: 1e-5)
        XCTAssertEqual(b(Layer3.BLEND_OVERLAY, 0.8, 0.2), 0.32, accuracy: 1e-5)
        XCTAssertEqual(b(Layer3.BLEND_COLOR_DODGE, 0.5, 0.2), 0.4, accuracy: 1e-5)
        XCTAssertEqual(b(Layer3.BLEND_DIFFERENCE, 0.8, 0.2), 0.6, accuracy: 1e-5)
        XCTAssertEqual(b(Layer3.BLEND_EXCLUSION, 0.8, 0.2), 0.68, accuracy: 1e-5)
        XCTAssertEqual(b(Layer3.BLEND_SOFT_LIGHT, 0.5, 0.2), 0.2, accuracy: 1e-5)
        let lum = Layers3.blend(Layer3.BLEND_LUMINOSITY, 0.9, 0.9, 0.9, 1, 0, 0)
        XCTAssertEqual(Layers3.lum(lum.0, lum.1, lum.2), 0.9, accuracy: 0.02)
        let col = Layers3.blend(Layer3.BLEND_COLOR, 0, 0, 1, 0.5, 0.5, 0.5)
        XCTAssertEqual(Layers3.lum(col.0, col.1, col.2), 0.5, accuracy: 0.02)
        XCTAssertTrue(Layer3.gpuBlend(Layer3.BLEND_ADD)); XCTAssertFalse(Layer3.gpuBlend(Layer3.BLEND_OVERLAY))
    }

    private func stroke(_ id: String, _ x0: Float, _ x1: Float, _ layer: String, _ color: UInt32 = 0xFF00_0000) -> Stroke3 {
        Stroke3(id, [x0, 0, 0, x1, 0, 0], Int32(bitPattern: color), 1, layer: layer)
    }

    private func render(_ m: Model3D) -> [UInt32] {
        Renderer3D.render(m, view, RenderOptions(supersample: 1, ground: false, shadow: false, background: white)).color
    }

    private func scene() -> SceneSettings { var s = SceneSettings(); s.edges = false; s.ground = false; s.shadow = false; return s }

    func testClipMaskAndGroups() {
        // Kırpma: tabanın dışında görünmez
        var m = Model3D("m", "M", [], strokes: [stroke("s1", -0.5, 0.5, "A"), stroke("s2", -2, 2, "B", 0xFFFF_0000)], scene: scene(),
                        layers: [Layer3("A", "A"), Layer3("B", "B", clip: true)])
        XCTAssertTrue(Layers3.plan(m).of("B").dependent)
        var px = render(m)
        XCTAssertEqual(px[50 * 200 + 100], 0xFFFF_0000)
        XCTAssertEqual(px[50 * 200 + 160], white)
        // Maske: çizdiği yerde gizler, kendisi görünmez
        m = Model3D("m", "M", [], strokes: [stroke("s1", -2, 2, "A"), stroke("s2", 0.5, 2, "M", 0xFFFF_0000)], scene: scene(),
                    layers: [Layer3("A", "A", mask: "M"), Layer3("M", "Maske", isMask: true)])
        px = render(m)
        XCTAssertLessThan(px[50 * 200 + 60] & 0xFF_FFFF, 0x30_3030)
        XCTAssertEqual(px[50 * 200 + 160], white)
        XCTAssertTrue(Layers3.needsSoftware(m))
        // Fark modu
        m = Model3D("m", "M", [], strokes: [stroke("s1", -1, 1, "A", 0xFF80_8080), stroke("s2", -1, 1, "B", white)], scene: scene(),
                    layers: [Layer3("A", "A"), Layer3("B", "B", blend: Layer3.BLEND_DIFFERENCE)])
        XCTAssertLessThanOrEqual(abs(Int((render(m)[50 * 200 + 100] >> 16) & 0xFF) - 0x7F), 3)
        // Grup: görünürlük, örtücülük, karışım modu
        let g = Layer3("G", "Grup", opacity: 0.5, blend: Layer3.BLEND_MULTIPLY, isGroup: true)
        let a = Layer3("A", "A", opacity: 0.5, parent: "G")
        m = Model3D("m", "M", [], strokes: [stroke("s1", -1, 1, "A")], scene: scene(), layers: [a, g])
        XCTAssertEqual(m.layerOpacity("A"), 0.25, accuracy: 1e-6)
        XCTAssertEqual(m.blendOf("A"), Layer3.BLEND_MULTIPLY)
        var hidden = g; hidden.visible = false
        XCTAssertTrue(Model3D("m", "M", [], strokes: [stroke("s1", -1, 1, "A")], layers: [a, hidden]).visibleLayers().strokes.isEmpty)
    }

    func testCodecTiffAndGlb() throws {
        var sc = SceneSettings(); sc.floorGrid = true
        let layers = [Layer3("A", "A", blend: Layer3.BLEND_LUMINOSITY, parent: "G", mask: "M"), Layer3("M", "Mk", isMask: true),
                      Layer3("B", "B", clip: true), Layer3("G", "G", isGroup: true)]
        let m = Model3D("m", "M", [], strokes: [stroke("s1", -1, 1, "A")], scene: sc, layers: layers)
        let back = try Model3DCodec.decode(Model3DCodec.encode(m))
        XCTAssertEqual(back.layers, layers)
        XCTAssertTrue(back.scene.floorGrid)
        // TIFF: Kotlin ile aynı düzen
        let t = TiffWriter.encode([0x80FF_0000, 0xFF00_FF00, 0x0000_00FF, white, 0xFF12_3456, 0x7F65_4321], 3, 2)
        XCTAssertEqual(Array(t[0..<4]), [0x49, 0x49, 42, 0])
        let off = 8 + 2 + 12 * 12 + 4 + 8 + 16
        XCTAssertEqual(t.count, off + 24)
        XCTAssertEqual(Array(t[off..<(off + 4)]), [0xFF, 0, 0, 0x80])
        XCTAssertEqual(Array(t[(off + 16)..<(off + 20)]), [0x12, 0x34, 0x56, 0xFF])
        // GLB ışıkları
        var ls = SceneSettings(); ls.light = Light(yaw: 90, pitch: 0, intensity: 1, ambient: 0.3, color: -1)
        ls.lights = [Light(yaw: 0, pitch: 90, intensity: 0.5, ambient: 0, color: Int32(bitPattern: 0xFFFF_0000))]
        let cube = Part("c", "Küp", Primitives.cube(), nil, position: V3(0, 0.5, 0))
        let glb = Gltf3.write(Model3D("m", "M", [cube], scene: ls))
        let jl = Int(glb[12]) | Int(glb[13]) << 8 | Int(glb[14]) << 16 | Int(glb[15]) << 24
        let json = String(decoding: glb[20..<(20 + jl)], as: UTF8.self)
        XCTAssertTrue(json.contains("KHR_lights_punctual"))
        XCTAssertEqual(json.components(separatedBy: "\"directional\"").count - 1, 2)
        let q = Gltf3.rotationZTo(Light(yaw: 90, pitch: 0).direction)
        // +Z → +X: x = 0, y = sin(45°), w = cos(45°)
        XCTAssertEqual(q[1], 0.7071, accuracy: 1e-3); XCTAssertEqual(q[3], 0.7071, accuracy: 1e-3)
        XCTAssertEqual(try Gltf3.read(glb)?.parts.count, 1)
    }

    func testShadowEnvironmentsFloorAndVideo() {
        XCTAssertEqual(Lighting3.PRESETS.count, 11)
        for id in ["golden", "moonlight", "neon", "rim", "candle"] { XCTAssertNotNil(Lighting3.preset(id)) }
        XCTAssertEqual(Layers3.shadowFactor(Layer3.BLEND_SCREEN, 1), 0)
        XCTAssertEqual(Layers3.shadowFactor(Layer3.BLEND_OVERLAY, 0.5), 0.25, accuracy: 1e-6)
        let cube = Part("c", "Küp", Primitives.cube(), nil, position: V3(0, 0.5, 0), material: Material(color: Int32(bitPattern: 0xFF30_80FF)), layer: "A")
        var sc = SceneSettings(); sc.edges = false; sc.shadow = false; sc.floorGrid = true
        let m = Model3D("m", "M", [cube], scene: sc, layers: [Layer3("A", "A")])
        let v = View3.fit(m, Camera3(yaw: 30, pitch: 25, persp: 0, zoom: 1, target: V3(0, 0.5, 0)), 200, 200, 0.3)
        let floor = Renderer3D.floorColor(m, v)
        let px = Renderer3D.render(m, v, RenderOptions(supersample: 1, shadow: false, background: white)).color
        XCTAssertGreaterThan(px.filter { $0 == floor }.count, 500)
        // Ekran modlu katman gölge düşürmez
        func shadowPixels(_ blend: Int) -> Int {
            var s = SceneSettings(); s.edges = false; s.ground = false; s.shadow = true; s.light = Light(yaw: 35, pitch: 55)
            let mm = Model3D("m", "M", [cube], scene: s, layers: [Layer3("A", "A", blend: blend)])
            let vv = View3.fit(mm, Camera3(yaw: 30, pitch: 35, persp: 0, zoom: 1, target: V3(0, 0.5, 0)), 200, 200, 0.2)
            return Renderer3D.render(mm, vv, RenderOptions(supersample: 1, ground: false, shadow: true, background: white)).color
                .filter { c in c != 0xFFFF_FFFF && (c & 0xFF) == ((c >> 16) & 0xFF) && (c & 0xFF) < 250 }.count
        }
        XCTAssertGreaterThan(shadowPixels(Layer3.BLEND_NORMAL), 50)
        XCTAssertEqual(shadowPixels(Layer3.BLEND_SCREEN), 0)
        let p = VideoSpec(transparent: true, format: VideoSpec.FORMAT_PNGS)
        XCTAssertTrue(p.pngSequence); XCTAssertEqual(p.fileExtension, "zip"); XCTAssertTrue(p.transparentBackground)
        XCTAssertTrue(VideoSpec(format: VideoSpec.FORMAT_HEVC).hevc)
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("k12.zip")
        XCTAssertTrue(OrbitVideo.writePngSequence(url, 4, 3, 3) { i in [UInt32](repeating: 0x80FF_0000 + UInt32(i), count: 12) })
        let data = (try? Data(contentsOf: url)) ?? Data()
        XCTAssertEqual(data.prefix(2), Data([0x50, 0x4B]))
        XCTAssertNotNil(String(decoding: data, as: UTF8.self).range(of: "frame_0003.png"))
        var e = ImageExport(); e.tiff = true; e.jpeg = true
        XCTAssertEqual(e.fileExtension, "tif")
    }

    func testViewModelGuidesAndLayers() {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("m", "M", []))
        vm.setViewport(900, 900)
        XCTAssertTrue(vm.guideScreenLines().isEmpty)
        vm.setAssist(Assist3.grid)
        XCTAssertGreaterThanOrEqual(vm.guideScreenLines().count, 8)
        var st = vm.guideStyle; st.spacing = 5; st.opacity = 0; st.width = 99
        vm.setGuideStyle(st)
        XCTAssertEqual(vm.guideStyle.spacing, 2); XCTAssertEqual(vm.guideStyle.opacity, 0.05); XCTAssertEqual(vm.guideStyle.width, 6)
        vm.setGuideVisible(false)
        XCTAssertTrue(vm.guideScreenLines().isEmpty)
        XCTAssertNil(vm.horizonLine())
        vm.setHorizon(true)
        XCTAssertNotNil(vm.horizonLine())
        // Simetri ekseni ve merkezi
        vm.setSymmetry(Symmetry3.radial, count: 4)
        vm.setSymmetryAxis(2)
        XCTAssertEqual(vm.symmetry.axis, 2)
        let c0 = vm.symmetry.center
        let s0 = vm.symmetryCenterOnScreen()!
        vm.setPickingCenter(true)
        XCTAssertTrue(vm.setSymmetryCenterAt(Float(s0.x) + 120, Float(s0.y)))
        XCTAssertFalse(vm.pickingCenter)
        XCTAssertNotEqual(vm.symmetry.center, c0)
        vm.setSymmetry(Symmetry3.mirrorX)
        XCTAssertEqual(vm.symmetry.axis, 2)
        vm.resetSymmetryCenter()
        XCTAssertEqual(vm.symmetry.center, c0)
        // Gruplar ve maskeler
        let base = vm.activeLayer
        let gid = vm.groupLayer()!
        XCTAssertEqual(vm.model?.layers.first { $0.id == base }?.parent, gid)
        vm.setActiveLayer(gid)
        XCTAssertNil(vm.finishStroke([300, 400, 400, 400, 500, 400], nil, straight: false))
        vm.setActiveLayer(base)
        let mk = vm.addMask(base)!
        XCTAssertEqual(vm.activeLayer, mk)
        XCTAssertNil(vm.addMask(base))
        vm.removeMask(base)
        XCTAssertNil(vm.model?.layers.first { $0.id == base }?.mask)
        vm.deleteLayer(gid)
        XCTAssertNil(vm.model?.layers.first { $0.id == base }?.parent)
        vm.setLayerBlend(base, 99)
        XCTAssertEqual(vm.model?.layers.first { $0.id == base }?.blend, Layer3.BLEND_COUNT - 1)
        vm.setFloorGrid(true)
        XCTAssertEqual(vm.model?.scene.floorGrid, true)
        vm.applyLightPreset("neon")
        XCTAssertEqual(vm.model?.scene.light.color, Lighting3.preset("neon")!.light.color)
        XCTAssertEqual(LayerSettings3.blendKey(Layer3.BLEND_ADD), "v56_blend_add")
        XCTAssertEqual(LayerSettings3.blendKey(Layer3.BLEND_LUMINOSITY), "v56_blend_luminosity")
    }
}
