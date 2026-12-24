import XCTest
@testable import DrawGuidance

/// v59 K10 (C1.1–C1.8) 3B fırça: Android `V59BrushLookTest` ile aynı ayarlar, sayılar ve çizim davranışı; Metal sahnesi.
final class V59BrushLookTests: XCTestCase {

    private func line(_ n: Int) -> [Float] { (0..<n).map { Float($0) } }

    func testNewFieldsEncodeDecodeAndPresets() {
        var s = BrushStyle3.preset(BrushStyle3.PEN)
        s.hardness = 0.3; s.roundness = 0.4; s.tipAngle = 45; s.grain = Grain3.CANVAS; s.grainMode = Grain3.SCREEN; s.grainScale = 2
        s.grainDepth = 0.9; s.spacing = 1.5; s.jitterLong = 0.4; s.tiltColor = 0.7; s.secondColor = Int32(bitPattern: 0xFF10_2030)
        s.wetEdge = 0.5; s.burntEdge = 0.6; s.dilution = 0.2; s.load = 0.3; s.wetJitter = 0.1; s.material = Material3.METAL; s.gloss = 0.8
        s.stamp = Stamp3.STAR; s.stampRotation = 0.5
        let text = s.encode()
        XCTAssertTrue(text.contains("c2=FF102030"), text)
        XCTAssertEqual(BrushStyle3.decode(text), s)
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.WATERCOLOR).encode(), "p=watercolor")
        XCTAssertEqual(BrushStyle3.decode("p=ink;zz=4;c2=xyz;hd=abc"), BrushStyle3.preset(BrushStyle3.INK))
        let marker = BrushStyle3.preset(BrushStyle3.MARKER)
        XCTAssertEqual(marker.hardness, 0.7); XCTAssertEqual(marker.grain, Grain3.NOISE)
        let wc = BrushStyle3.preset(BrushStyle3.WATERCOLOR)
        XCTAssertEqual(wc.grain, Grain3.PAPER); XCTAssertEqual(wc.grainMode, Grain3.PLANE); XCTAssertGreaterThan(wc.wetEdge, 0)
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.CHARCOAL).grain, Grain3.CHARCOAL)
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.GOUACHE).grain, Grain3.DRYBRUSH)
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.SPRAY).stamp, Stamp3.DOT)
        XCTAssertFalse(StrokeLook3.of(BrushStyle3.preset(BrushStyle3.PEN)).advanced)
        XCTAssertTrue(StrokeLook3.of(wc).advanced)
        XCTAssertTrue(StrokeLook3.of(BrushStyle3.preset(BrushStyle3.WIDE)).accumulate)
        let st = Stroke3("a", [0, 0, 0, 1, 0, 0], 0, 0.1, style: text)
        XCTAssertEqual(StrokeLook3.of(st).stampKind, Stamp3.STAR)
    }

    func testRoundnessTiltColorAndWetMixMatchAndroid() {
        let s = line(21)
        var e = BrushStyle3.preset(BrushStyle3.PEN)
        e.pressureSize = 0; e.taperStart = 0; e.taperEnd = 0; e.roundness = 0.3; e.tipAngle = 0
        let along = Dynamics3.apply(e, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: [Float](repeating: 0, count: 21), orients: nil, color: 0, seed: 1)
        let across = Dynamics3.apply(e, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: [Float](repeating: .pi / 2, count: 21), orients: nil, color: 0, seed: 1)
        XCTAssertEqual(along.widths[10], 0.3, accuracy: 1e-3)
        XCTAssertEqual(across.widths[10], 1, accuracy: 1e-3)
        var tc = BrushStyle3.preset(BrushStyle3.PEN)
        tc.tiltColor = 1; tc.secondColor = Int32(bitPattern: 0xFF00_FF00)
        let red = Int32(bitPattern: 0xFFFF_0000)
        let up = Dynamics3.apply(tc, line(5), 4, pressures: nil, tilts: [Float](repeating: 0, count: 5), speeds: nil, dirs: nil, orients: nil, color: red, seed: 7)
        let flat = Dynamics3.apply(tc, line(5), 4, pressures: nil, tilts: [Float](repeating: 1, count: 5), speeds: nil, dirs: nil, orients: nil, color: red, seed: 7)
        XCTAssertEqual(up.colors![2], red)
        XCTAssertEqual(flat.colors![2], Int32(bitPattern: 0xFF00_FF00))
        XCTAssertEqual(BrushStyle3.preset(BrushStyle3.PEN).secondOf(red), Int32(bitPattern: 0xFF73_0000))
        var base = BrushStyle3.preset(BrushStyle3.PEN)
        base.taperStart = 0; base.taperEnd = 0
        var dil = base; dil.dilution = 1
        XCTAssertEqual(Dynamics3.apply(dil, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil, color: 0, seed: 1).opacities![10], 0.3, accuracy: 1e-4)
        var ld = base; ld.load = 0
        let load = Dynamics3.apply(ld, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil, color: 0, seed: 1, baseWidth: 1)
        XCTAssertGreaterThan(load.opacities![0], 0.99); XCTAssertLessThan(load.opacities![20], 0.2)
        var wj = base; wj.wetJitter = 0.8; wj.strokeHue = 0.05
        let a = Dynamics3.apply(wj, s, 20, pressures: nil, tilts: nil, speeds: nil, dirs: nil, orients: nil, color: Int32(bitPattern: 0xFF33_66CC), seed: 99)
        // Android `V59BrushLookTest` ile aynı sayılar
        XCTAssertEqual(a.opacities![0], 0.53955, accuracy: 1e-5)
        XCTAssertEqual(a.opacities![10], 0.82268, accuracy: 1e-5)
    }

    func testGrainsStampsMaterialAndPlaneMatchAndroid() {
        for g in 1...Grain3.COUNT { XCTAssertTrue(Grain3.tile(g).allSatisfy { $0 >= 0 && $0 <= 1 }) }
        XCTAssertEqual(Grain3.tile(Grain3.PAPER).reduce(0, +), 10118.46, accuracy: 0.05)
        XCTAssertEqual(Grain3.tile(Grain3.DRYBRUSH).reduce(0, +), 10027.038, accuracy: 0.05)
        XCTAssertEqual(Grain3.tile(Grain3.HATCH), V56Textures.tile(V56Textures.PREFIX + "hatch"))
        XCTAssertEqual(Stamp3.radial(Stamp3.DOT, 0.6, 0.8), 1, accuracy: 1e-5)
        XCTAssertEqual(Stamp3.radial(Stamp3.LEAF, 1, 0), 1, accuracy: 1e-5)
        XCTAssertEqual(Stamp3.radial(Stamp3.STAR, 0, -1), 1, accuracy: 1e-4)
        let l: [Float] = [0, 1, 0, 1]
        XCTAssertEqual(Material3.shade(Material3.TOON, 0.5, Int32(bitPattern: 0xFF80_8080), 0, l, 0.3, 1), Int32(bitPattern: 0xFF80_8080))
        XCTAssertEqual(Material3.shade(Material3.MATTE, 0.5, Int32(bitPattern: 0xFF80_8080), 0, l, 0.3, 1), Int32(bitPattern: 0xFF80_8080))
        let n = Stroke3Geom.planeNormal((0..<30).map { i -> Float in let a = Float(i / 3) * 0.6; return i % 3 == 0 ? cos(a) : i % 3 == 1 ? sin(a) : 2 }, nil)!
        XCTAssertEqual(abs(n.z), 1, accuracy: 1e-4)
        XCTAssertEqual(Stroke3Geom.planeNormal([0, 0, 0, 1, 0, 0, 2, 0, 0], "top"), V3(0, 1, 0))
        XCTAssertNil(Stroke3Geom.planeNormal([0, 0, 0, 1, 0, 0, 2, 0, 0], "camera"))
        let pts: [Float] = (0..<33).map { $0 % 3 == 0 ? Float($0 / 3) * 0.1 : 0 }
        let st = Stroke3("s", pts, Int32(bitPattern: 0xFF00_0000), 0.1, seed: 5)
        XCTAssertEqual(Stroke3Geom.stamps(st, StrokeLook3(stamp: Stamp3.DOT, spacing: 1)).count, 11)
        let j = Stroke3Geom.stamps(st, StrokeLook3(stamp: Stamp3.LEAF, spacing: 1, jitterLong: 1, stampRotation: 1))
        XCTAssertEqual(j.pos[3], 0.13805, accuracy: 1e-5)
        XCTAssertEqual(j.rot[0], 2.39261, accuracy: 1e-5)
    }

    // MARK: yazılım çizicisi (Android ile aynı denetimler)

    private let view = View3(Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0, 0)), 200, 100, 40, 100, 50)

    private func render(_ strokes: [Stroke3], _ v: View3? = nil, light: Light = Light()) -> [UInt32] {
        let m = Model3D("m", "M", [], strokes: strokes, scene: SceneSettings(light: light, shadow: false, edges: false, ground: false))
        return Renderer3D.render(m, v ?? view, RenderOptions(supersample: 1, ground: false, shadow: false, background: 0xFFFF_FFFF)).color
    }

    private func lum(_ c: UInt32) -> Int {
        let r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF
        return Int(r + g + b) / 3
    }

    private func stroke(_ style: BrushStyle3, _ pts: [Float] = [-2, 0, 0, 0, 0, 0, 2, 0, 0], width: Float = 1,
                        color: Int32 = Int32(bitPattern: 0xFF00_0000), facing: Int = Stroke3.FACING_CAMERA, plane: String? = nil) -> Stroke3 {
        Stroke3("s", pts, color, width, plane: plane, style: style.encode(), facing: facing, seed: 3)
    }

    func testSoftEdgeGrainWetAndPlaneFacing() {
        let pen = BrushStyle3.preset(BrushStyle3.PEN)
        var softS = pen; softS.hardness = 0
        let hard = render([stroke(pen)]), soft = render([stroke(softS)])
        XCTAssertLessThan(lum(hard[66 * 200 + 100]), 20)
        XCTAssertGreaterThan(lum(soft[66 * 200 + 100]), 120)
        var gr = pen; gr.grain = Grain3.HATCH; gr.grainMode = Grain3.SCREEN; gr.grainDepth = 1
        let g = render([stroke(gr)])
        let inside = (40...160).map { lum(g[50 * 200 + $0]) }
        XCTAssertGreaterThan(inside.max()! - inside.min()!, 150)
        var wet = pen; wet.wetEdge = 1
        let w = render([stroke(wet)])
        XCTAssertGreaterThan(lum(w[50 * 200 + 100]), lum(w[65 * 200 + 100]) + 40)
        let side = View3(Camera3(yaw: 80, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0, 0)), 200, 100, 40, 100, 50)
        let vpts: [Float] = [0, -1, 0, 0, 0, 0, 0, 1, 0]
        func covered(_ px: [UInt32]) -> Int { px.filter { lum($0) < 128 }.count }
        let cam = covered(render([stroke(pen, vpts)], side))
        let flat = covered(render([stroke(pen, vpts, facing: Stroke3.FACING_PLANE, plane: "front")], side))
        XCTAssertLessThan(flat * 3, cam)
        var dots = pen; dots.stamp = Stamp3.DOT; dots.spacing = 2.5
        let d = render([stroke(dots, width: 0.5)])
        let row = (30...170).map { lum(d[50 * 200 + $0]) }
        XCTAssertTrue(row.contains { $0 > 200 } && row.contains { $0 < 50 })
        var gl = pen; gl.material = Material3.GLOSSY; gl.gloss = 1
        let lit = Light(yaw: 0, pitch: 0)
        XCTAssertEqual(lum(render([stroke(pen, color: Int32(bitPattern: 0xFF60_6060))], light: lit)[50 * 200 + 100]), 0x60)
        XCTAssertGreaterThan(lum(render([stroke(gl, color: Int32(bitPattern: 0xFF60_6060))], light: lit)[50 * 200 + 100]), 0x90)
    }

    func testMetalStrokeDraws() {
        let pen = BrushStyle3.preset(BrushStyle3.PEN)
        func scene(_ s: Stroke3) -> MetalRenderer3.Scene {
            MetalRenderer3.build(Model3D("m", "M", [], strokes: [s], scene: SceneSettings(shadow: false, edges: false, ground: false)), view)
        }
        // Sert, opak şerit: 2 parça × 2 üçgen
        let hard = scene(stroke(pen))
        XCTAssertEqual(hard.strokes.count, 1)
        XCTAssertFalse(hard.strokes[0].translucent)
        XCTAssertEqual(hard.strokes[0].verts.count, 2 * 6 * MetalRenderer3.STROKE_FLOATS)
        // Yumuşak kenar: saydam ve sır (Karışım işlemede sır değil)
        var soft = pen; soft.hardness = 0.2
        XCTAssertTrue(scene(stroke(soft)).strokes[0].glaze)
        var blend = soft; blend.render = BrushStyle3.RENDER_BLEND
        XCTAssertFalse(scene(stroke(blend)).strokes[0].glaze)
        // Damga: damga başına 6 köşe; şekil kodu köşede (yıldız 3)
        var star = pen; star.stamp = Stamp3.STAR; star.spacing = 1
        let st = scene(stroke(star)).strokes[0]
        let f = MetalRenderer3.STROKE_FLOATS
        XCTAssertEqual(st.verts.count % (6 * f), 0)
        XCTAssertEqual(st.verts[14], 3)
        // Doku sırası ve malzeme köşede
        var g = pen; g.grain = Grain3.PAPER; g.material = Material3.METAL
        let gv = scene(stroke(g)).strokes[0].verts
        XCTAssertEqual(gv[19], Float(Grain3.PAPER)); XCTAssertEqual(gv[21], Float(Material3.METAL))
    }
}
