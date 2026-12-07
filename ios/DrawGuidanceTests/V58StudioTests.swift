import XCTest
@testable import DrawGuidance

/// v58 B6.1 ışık stüdyosu, B6.2 katman örtücülüğü ve karışımı, B6.3 tek katman, B6.5 video seçenekleri (Android
/// `V58StudioTest` ve `V58StudioViewModelTest` ile aynı).
@MainActor
final class V58StudioTests: XCTestCase {
    private func cubeModel(_ scene: SceneSettings, layers: [Layer3] = [], strokes: [Stroke3] = [], partLayer: String? = nil) -> Model3D {
        var cube = ModelEdit.newPart(.CUBE, "c", 0)
        cube.material.color = Int32(bitPattern: 0xFF80_8080)
        cube.material.kind = .MATTE
        cube.layer = partLayer
        return Model3D("m", "M", [cube], strokes: strokes, scene: scene,
                       camera: Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: cube.position), layers: layers)
    }

    private func centerPixel(_ m: Model3D) -> UInt32 {
        let view = View3.editor(m.camera, 120, 120)
        let f = Renderer3D.render(m, view, RenderOptions(supersample: 1, ground: false, shadow: false))
        return f.color[60 * 120 + 60]
    }

    private func lum(_ c: UInt32) -> Int { (Int(c >> 16 & 0xFF) + Int(c >> 8 & 0xFF) + Int(c & 0xFF)) / 3 }

    func testCapAndPresets() {
        XCTAssertEqual(Lighting3.cap(0.5), 0.5)
        var prev: Float = 0
        for i in 0...60 { let v = Lighting3.cap(Float(i) * 0.1); XCTAssertGreaterThanOrEqual(v, prev); XCTAssertLessThanOrEqual(v, 1); prev = v }
        XCTAssertEqual(Array(Lighting3.PRESETS.map(\.id).prefix(6)), ["daylight", "sunset", "night", "studio", "overcast", "indoor"])
        for p in Lighting3.PRESETS { XCTAssertLessThanOrEqual(p.extras.count, Lighting3.MAX_EXTRA) }
        var base = SceneSettings(); base.shadow = false; base.background = Int32(bitPattern: 0xFF11_2233)
        let s = Lighting3.apply(base, "studio")
        XCTAssertEqual(s.lights.count, 2); XCTAssertFalse(s.shadow); XCTAssertEqual(s.background, base.background)
        XCTAssertEqual(Lighting3.apply(base, "yok"), base)
        let hs = Lighting3.hueSat(Lighting3.color(30, 0.5))
        XCTAssertEqual(hs.0, 30, accuracy: 1.5); XCTAssertEqual(hs.1, 0.5, accuracy: 0.02)
    }

    func testSceneAndLayerFieldsRoundTrip() throws {
        XCTAssertEqual(Model3DCodec.versionOf(cubeModel(SceneSettings())), 2)
        var scene = SceneSettings()
        scene.lights = [Light(yaw: 200, pitch: 20, intensity: 0.7, ambient: 0, color: Int32(bitPattern: 0xFFFF_8040)),
                        Light(yaw: 10, pitch: 60, intensity: 0.3, ambient: 0, color: Int32(bitPattern: 0xFF40_80FF))]
        scene.exposure = 1.3
        let layers = [Layer3("a", "A"), Layer3("b", "B", opacity: 0.5, blend: Layer3.BLEND_MULTIPLY)]
        let m = cubeModel(scene, layers: layers)
        XCTAssertEqual(Model3DCodec.versionOf(m), 3)
        let back = try Model3DCodec.decode(Model3DCodec.encode(m))
        XCTAssertEqual(back.scene.lights.map(\.yaw), [200, 10])
        XCTAssertEqual(back.scene.lights.map(\.color), scene.lights.map(\.color))
        XCTAssertEqual(back.scene.exposure, 1.3)
        XCTAssertEqual(back.layers, layers)
        let only = try Model3DCodec.decode(Model3DCodec.encode(cubeModel(SceneSettings(), layers: layers)))
        XCTAssertEqual(only.layers, layers); XCTAssertTrue(only.scene.lights.isEmpty)
    }

    func testExtraLightBrightensAndExposureDarkens() {
        var back = SceneSettings(); back.light = Light(yaw: 180, pitch: 0, intensity: 1, ambient: 0.3); back.edges = false; back.ground = false; back.shadow = false
        let dark = lum(centerPixel(cubeModel(back)))
        var withFront = back; withFront.lights = [Light(yaw: 0, pitch: 0, intensity: 1, ambient: 0)]
        let lit = lum(centerPixel(cubeModel(withFront)))
        XCTAssertGreaterThan(lit, dark + 60)
        var warm = back; warm.lights = [Light(yaw: 0, pitch: 0, intensity: 1, ambient: 0, color: Int32(bitPattern: 0xFFFF_6000))]
        let w = centerPixel(cubeModel(warm))
        XCTAssertGreaterThan(Int(w >> 16 & 0xFF), Int(w & 0xFF) + 40)
        var under = withFront; under.exposure = 0.5
        XCTAssertLessThan(lum(centerPixel(cubeModel(under))), lit - 30)
        var v57 = SceneSettings(); v57.edges = false; v57.ground = false; v57.shadow = false
        XCTAssertFalse(Lighting3.studio(v57))
    }

    func testCompositeModes() {
        let dst: UInt32 = 0xFF40_80C0
        XCTAssertEqual(Renderer3D.composite(dst, 0xFF_FFFF, 1, Layer3.BLEND_MULTIPLY), dst)
        XCTAssertEqual(Renderer3D.composite(dst, 0, 1, Layer3.BLEND_MULTIPLY), 0xFF00_0000)
        XCTAssertEqual(Renderer3D.composite(dst, 0, 1, Layer3.BLEND_SCREEN), dst)
        XCTAssertEqual(Renderer3D.composite(dst, 0xFF_FFFF, 1, Layer3.BLEND_SCREEN), 0xFFFF_FFFF)
        XCTAssertEqual(Renderer3D.composite(dst, 0x40_4040, 1, Layer3.BLEND_ADD), 0xFF80_C0FF)
        XCTAssertEqual(Renderer3D.composite(0, 0x10_2030, 1, Layer3.BLEND_MULTIPLY), 0xFF10_2030)
        XCTAssertEqual(Renderer3D.composite(dst, 0x0, 0.5, Layer3.BLEND_MULTIPLY) >> 16 & 0xFF, 0x20)
        XCTAssertEqual(Renderer3D.composite(dst, 0x12_3456, 0.4, Layer3.BLEND_NORMAL), Renderer3D.over(dst, 0x12_3456, 0.4))
    }

    func testLayerOpacityBlendAndSolo() {
        let layers = [Layer3("a", "A"), Layer3("b", "B", opacity: 0.4)]
        let st = Stroke3("s", [0, 0, 0, 1, 0, 0], Int32(bitPattern: 0xFF00_0000), 0.1, layer: "b")
        let m = cubeModel(SceneSettings(), layers: layers, strokes: [st], partLayer: "b")
        let shown = m.visibleLayers()
        XCTAssertEqual(shown.strokes[0].opacity, 0.4, accuracy: 1e-6)
        XCTAssertEqual(shown.parts[0].material.opacity, 0.4, accuracy: 1e-6)
        XCTAssertTrue(shown.parts[0].material.transparent)
        let solo = m.visibleLayers("a")
        XCTAssertTrue(solo.strokes.isEmpty); XCTAssertFalse(solo.parts[0].visible)
        XCTAssertTrue(m.visibleLayers("b").parts[0].visible)
        XCTAssertEqual(cubeModel(SceneSettings(), layers: [Layer3("a", "A", blend: Layer3.BLEND_SCREEN)]).blendOf(nil), Layer3.BLEND_SCREEN)
    }

    func testMultiplyLayerStrokeDarkensTheSurfaceBelow() {
        var scene = SceneSettings(); scene.light = Light(yaw: 0, pitch: 0, intensity: 1, ambient: 0.38); scene.edges = false; scene.ground = false; scene.shadow = false
        let layers = [Layer3("base", "Base"), Layer3("ink", "Ink", blend: Layer3.BLEND_MULTIPLY)]
        let box = ModelEdit.worldBounds(cubeModel(scene).parts[0])
        let y = box.center.y, z = box.max.z + 0.05
        let st = Stroke3("s", [box.min.x - 1, y, z, box.max.x + 1, y, z], Int32(bitPattern: 0xFFFF_0000), 0.4, layer: "ink")
        let under = centerPixel(cubeModel(scene, layers: layers, partLayer: "base"))
        let px = centerPixel(cubeModel(scene, layers: layers, strokes: [st], partLayer: "base"))
        XCTAssertEqual(Float(px >> 16 & 0xFF), Float(under >> 16 & 0xFF), accuracy: 2)
        XCTAssertEqual(px >> 8 & 0xFF, 0)
    }

    private func vm() -> Sketch3DModel {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", []))
        vm.setViewport(600, 600)
        return vm
    }

    func testModelLightsLayersSolo() {
        let vm = vm()
        XCTAssertEqual(vm.addLight(), 1); XCTAssertEqual(vm.addLight(), 2); XCTAssertEqual(vm.addLight(), 3); XCTAssertEqual(vm.addLight(), -1)
        vm.updateLight(2) { $0.intensity = 1.4 }
        vm.removeLight(1)
        XCTAssertEqual(vm.model!.scene.lights.count, 2)
        XCTAssertEqual(vm.light(1)!.intensity, 1.4, accuracy: 1e-6)
        vm.setExposure(5)
        XCTAssertEqual(vm.model!.scene.exposure, 2)
        vm.applyLightPreset("sunset")
        XCTAssertEqual(vm.model!.scene.light, Lighting3.preset("sunset")!.light)
        vm.undo()
        XCTAssertEqual(vm.model!.scene.exposure, 2)
        let first = vm.activeLayer
        vm.finishStroke([200, 300, 400, 300], nil, straight: true)
        vm.addLayer()
        let second = vm.activeLayer
        vm.finishStroke([200, 350, 400, 350], nil, straight: true)
        vm.setLayerOpacity(second, 0.25)
        // v59 C4: 17 mod; aralık dışı değer son moda sıkışır
        vm.setLayerBlend(second, 99)
        XCTAssertEqual(vm.model!.layers.first { $0.id == second }!.opacity, 0.25)
        XCTAssertEqual(vm.model!.layers.first { $0.id == second }!.blend, Layer3.BLEND_LUMINOSITY)
        vm.toggleSolo(first)
        XCTAssertEqual(vm.solo, first); XCTAssertEqual(vm.activeLayer, first)
        vm.selectAll()
        XCTAssertEqual(vm.selection.count, 1)
        vm.toggleSolo(first)
        XCTAssertNil(vm.solo)
        vm.selectAll()
        XCTAssertEqual(vm.selection.count, 2)
    }

    func testVideoSpecPathsAndTransparentGif() {
        let base = Camera3()
        let swing = OrbitTrack.path(base, 40, degrees: 90, motion: VideoSpec.SWING, ease: false, zoom: 0)
        XCTAssertEqual(swing[0].yaw, base.yaw, accuracy: 1e-4)
        XCTAssertEqual(swing.map { $0.yaw - base.yaw }.max()!, 45, accuracy: 0.5)
        let eased = OrbitTrack.path(base, 30, degrees: 180, motion: VideoSpec.SPIN, ease: true, zoom: 0)
        let linear = OrbitTrack.path(base, 30, degrees: 180, motion: VideoSpec.SPIN, ease: false, zoom: 0)
        XCTAssertLessThan(eased[1].yaw, linear[1].yaw)
        XCTAssertEqual(eased.last!.yaw, base.yaw + 180, accuracy: 1e-3)
        let zoom = OrbitTrack.path(base, 21, degrees: 360, motion: VideoSpec.SPIN, ease: false, zoom: 0.4)
        XCTAssertEqual(zoom[10].zoom, base.zoom * (1 + 0.4 * Float(sin(Double.pi * 10 / 21))), accuracy: 1e-4)
        XCTAssertTrue(VideoSpec(size: VideoSpec.SIZE_720).dimensions == (1280, 720))
        XCTAssertTrue(VideoSpec(size: VideoSpec.SIZE_4K).dimensions == (3840, 2160))
        XCTAssertTrue(VideoSpec(gif: true, size: VideoSpec.SIZE_SQUARE).dimensions == (480, 480))
        XCTAssertFalse(VideoSpec(gif: false, transparent: true).transparentBackground)
        let g = GifWriter(4, 4, delayCs: 5, transparent: true)
        let frame: [UInt32] = (0..<16).map { (i: Int) -> UInt32 in i < 8 ? 0 : 0xFFFF_0000 }
        g.addFrame(frame)
        let bytes = [UInt8](g.finish())
        let gce = (0..<(bytes.count - 7)).first { bytes[$0] == 0x21 && bytes[$0 + 1] == 0xF9 }!
        XCTAssertEqual(bytes[gce + 3], 0x09)
        XCTAssertEqual(Int(bytes[gce + 6]), GifWriter.TRANSPARENT)
    }
}
