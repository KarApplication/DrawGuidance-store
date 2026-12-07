import XCTest
@testable import DrawGuidance

/// v58 B4 3B çizim kılavuzları ve B6.4 yüzeye çizim (Android `V58GuidesTest` ve `V58GuidesViewModelTest` ile aynı):
/// simetri kopyaları, grup seçimi ve silme, ızgara/izometrik yaslama, katman başına yaslama, her fırçayla yüzeye çizim.
@MainActor
final class V58GuidesTests: XCTestCase {
    private let pts: [Float] = [1, 2, 3, 0.5, 0.2, -0.4]

    func testMirrorsAroundCenterAndTwiceIsIdentity() {
        let c = V3(0.25, 0.5, -1)
        for k in [Symmetry3.mirrorX, Symmetry3.mirrorY, Symmetry3.mirrorZ] {
            let s = Symmetry3(k, center: c)
            let copies = s.copies(pts)
            XCTAssertEqual(copies.count, 2)
            XCTAssertEqual(copies[0], pts)
            let twice = s.transform(s.matrices()[1], copies[1])
            for i in pts.indices { XCTAssertEqual(pts[i], twice[i], accuracy: 1e-5) }
            let axis = k - 1
            for i in 0..<(pts.count / 3) {
                for a in 0...2 {
                    let o = pts[3 * i + a], m = copies[1][3 * i + a]
                    if a == axis { XCTAssertEqual(o - c.get(a), c.get(a) - m, accuracy: 1e-5) } else { XCTAssertEqual(o, m, accuracy: 1e-6) }
                }
            }
        }
        XCTAssertEqual(Symmetry3(Symmetry3.quad).copies(pts).count, 4)
        XCTAssertEqual(Symmetry3().copies(pts).count, 1)
        XCTAssertFalse(Symmetry3().active)
    }

    func testRadialCopiesAreEvenlySpaced() {
        let c = V3(0, 0.5, 0)
        let copies = Symmetry3(Symmetry3.radial, center: c, count: 6).copies([1, 0.8, 0])
        XCTAssertEqual(copies.count, 6)
        var angles: [Double] = []
        for p in copies {
            XCTAssertEqual(p[1], 0.8, accuracy: 1e-5)
            XCTAssertEqual(hypot(p[0] - c.x, p[2] - c.z), 1, accuracy: 1e-5)
            let d = Double(atan2(p[2] - c.z, p[0] - c.x)) * 180 / .pi
            angles.append((d + 360).truncatingRemainder(dividingBy: 360))
        }
        let sorted = angles.sorted()
        for i in 1..<sorted.count { XCTAssertEqual(sorted[i] - sorted[i - 1], 60, accuracy: 1e-3) }
        let m = Symmetry3(Symmetry3.radial, center: c, count: 6, mirrored: true).copies([1, 0.8, 0.3])
        XCTAssertEqual(m.count, 12)
        for p in m { XCTAssertEqual(hypot(p[0], p[2]), hypot(1, 0.3), accuracy: 1e-5) }
        XCTAssertEqual(Symmetry3(Symmetry3.radial, count: 1).matrices().count, 2)
        XCTAssertEqual(Symmetry3(Symmetry3.radial, count: 99).matrices().count, 24)
    }

    func testGridAndIsoAssist() {
        let plane = Plane3(V3(0, 0, 0), V3(1, 0, 0), V3(0, 1, 0))
        var rng = Rng3(3)
        var wobbly: [Float] = []
        for k in 0..<30 { wobbly += [0.1 + Float(k) * 0.03, 0.4 + Float(k) * 0.004 + 0.01 * rng.nextSigned(), 0] }
        let snapped = Assist3.snapWorld(wobbly, plane, Assist3.grid)
        for k in 0..<30 { XCTAssertEqual(snapped[3 * k + 1], wobbly[1], accuracy: 1e-5); XCTAssertEqual(snapped[3 * k + 2], 0, accuracy: 1e-6) }
        let sv = Assist3.snapWorld([0, 0, 0, 0.05, 1, 0], plane, Assist3.grid)
        XCTAssertEqual(sv[3], 0, accuracy: 1e-5); XCTAssertEqual(sv[4], 1, accuracy: 0.01)
        XCTAssertEqual(Assist3.snapWorld(wobbly, plane, Assist3.off), wobbly)
        // Normali (1,1,1) olan düzlemde üç izometrik eksen 120° aralıklı; noktalar düzlemde kalır
        let n = V3(1, 1, 1).normalized()
        let u = V3(-1, 1, 0).normalized()
        let tilted = Plane3(V3(0, 0.5, 0), u, n.cross(u).normalized())
        let axes = Assist3.axes(tilted, Assist3.iso)
        XCTAssertEqual(axes.count, 3)
        for i in 0..<3 {
            for j in (i + 1)..<3 {
                let dot: Float = axes[i][0] * axes[j][0] + axes[i][1] * axes[j][1]
                XCTAssertEqual(abs(dot), 0.5, accuracy: 1e-3)
            }
        }
        var world: [Float] = []
        for k in 0..<10 {
            let along: Float = Float(k) * 0.1
            let off: Float = 0.01 * Float(k % 2)
            let a: Float = axes[0][0] * along - axes[0][1] * off
            let b: Float = axes[0][1] * along + axes[0][0] * off
            let p = tilted.world(a, b)
            world += [p.x, p.y, p.z]
        }
        let s = Assist3.snapWorld(world, tilted, Assist3.iso)
        for k in 0..<10 {
            let q = V3(s[3 * k], s[3 * k + 1], s[3 * k + 2])
            let d: Float = (q - tilted.origin).dot(tilted.normal)
            XCTAssertEqual(d, 0, accuracy: 1e-4)
        }
        XCTAssertEqual(Assist3.axes(plane, Assist3.iso).count, 2)
    }

    private func vm() -> Sketch3DModel {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", []))
        vm.styleDefaults = UserDefaults(suiteName: "v58guides")!
        vm.styleDefaults.removePersistentDomain(forName: "v58guides")
        vm.setViewport(900, 900)
        return vm
    }

    private func line(_ x0: Float, _ y0: Float, _ x1: Float, _ y1: Float, n: Int = 30, wobble: Float = 0) -> [Float] {
        var rng = Rng3(5)
        var out: [Float] = []
        for k in 0..<n {
            let t = Float(k) / Float(n - 1)
            out += [x0 + (x1 - x0) * t, y0 + (y1 - y0) * t + wobble * rng.nextSigned()]
        }
        return out
    }

    func testMirrorCopiesShareAGroupAndAreSelectedAndDeletedTogether() throws {
        let vm = vm()
        vm.setPreset(BrushStyle3.PEN)
        vm.setSymmetry(Symmetry3.mirrorX)
        let center = vm.symmetry.center
        XCTAssertEqual(center, vm.camera.target)
        let id = try XCTUnwrap(vm.finishStroke(line(500, 300, 700, 500), nil, straight: false))
        let strokes = vm.model!.strokes
        XCTAssertEqual(strokes.count, 2)
        let group = try XCTUnwrap(strokes.first { $0.id == id }?.sym)
        XCTAssertTrue(strokes.allSatisfy { $0.sym == group })
        let a = strokes[0], b = strokes[1]
        for i in 0..<a.count {
            XCTAssertEqual(a.points[3 * i] - center.x, center.x - b.points[3 * i], accuracy: 1e-4)
            XCTAssertEqual(a.points[3 * i + 1], b.points[3 * i + 1], accuracy: 1e-6)
        }
        vm.setMode(.SELECT)
        let s = vm.currentView()!.project(V3(b.points[0], b.points[1], b.points[2]))
        vm.tapSelect(s[0], s[1], 24)
        XCTAssertEqual(vm.selection, [a.id, b.id])
        vm.deleteSelected()
        XCTAssertTrue(vm.model!.strokes.isEmpty)
        vm.undo()
        XCTAssertEqual(vm.model!.strokes.count, 2)
        let back = try Model3DCodec.decode(Model3DCodec.encode(vm.model!))
        XCTAssertTrue(back.strokes.allSatisfy { $0.sym == group })
    }

    func testRadialQuadAndPreview() {
        let vm = vm()
        vm.setSymmetry(Symmetry3.radial, count: 5)
        vm.finishStroke(line(480, 300, 640, 360), nil, straight: false)
        XCTAssertEqual(vm.model!.strokes.count, 5)
        vm.setSymmetry(Symmetry3.radial, mirrored: true)
        XCTAssertEqual(vm.symmetry.count, 5)
        XCTAssertEqual(vm.symmetryPreview([CGPoint(x: 480, y: 300), CGPoint(x: 560, y: 330), CGPoint(x: 640, y: 360)]).count, 9)
        vm.setSymmetry(Symmetry3.quad)
        vm.finishStroke(line(480, 300, 640, 360), nil, straight: false)
        XCTAssertEqual(vm.model!.strokes.count, 9)
        vm.setSymmetry(Symmetry3.none)
        XCTAssertTrue(vm.symmetryPreview([CGPoint(x: 480, y: 300), CGPoint(x: 640, y: 360)]).isEmpty)
        vm.finishStroke(line(480, 300, 640, 360), nil, straight: false)
        XCTAssertNil(vm.model!.strokes.last!.sym)
    }

    func testAssistIsPerLayer() throws {
        let vm = vm()
        vm.setPreset(BrushStyle3.PEN)
        vm.setAssist(Assist3.grid)
        let id = try XCTUnwrap(vm.finishStroke(line(300, 450, 700, 470, wobble: 6), nil, straight: false))
        let s = vm.model!.strokes.first { $0.id == id }!
        let plane = vm.plane
        let b0 = plane.local(V3(s.points[0], s.points[1], s.points[2])).1
        for i in 0..<s.count { XCTAssertEqual(plane.local(V3(s.points[3 * i], s.points[3 * i + 1], s.points[3 * i + 2])).1, b0, accuracy: 1e-4) }
        let first = vm.activeLayer
        vm.addLayer()
        XCTAssertEqual(vm.assist, Assist3.off)
        let free = try XCTUnwrap(vm.finishStroke(line(300, 450, 700, 470, wobble: 6), nil, straight: false))
        let fs = vm.model!.strokes.first { $0.id == free }!
        let bs = (0..<fs.count).map { plane.local(V3(fs.points[3 * $0], fs.points[3 * $0 + 1], fs.points[3 * $0 + 2])).1 }
        XCTAssertGreaterThan(bs.max()! - bs.min()!, 0.005)
        vm.setActiveLayer(first)
        XCTAssertEqual(vm.assist, Assist3.grid)
    }

    func testSurfaceDrawSendsAnyBrushOntoTheSurface() throws {
        let vm = vm()
        vm.addPrimitive(.CUBE)
        vm.presetView(1)
        let cube = vm.model!.parts[0]
        let c = vm.currentView()!.project(ModelEdit.worldBounds(cube).center)
        vm.setPreset(BrushStyle3.GRAPHITE)
        var xy = [Float](repeating: c[1], count: 40)
        for i in stride(from: 0, to: 40, by: 2) { xy[i] = c[0] - 60 + Float(i / 2) * 6 }
        let flat = try XCTUnwrap(vm.finishStroke(xy, nil, straight: false))
        XCTAssertNotEqual(vm.model!.strokes.first { $0.id == flat }!.plane, Sketch3DModel.SURFACE_PLANE)
        vm.setSurfaceDraw(true)
        let on = try XCTUnwrap(vm.finishStroke(xy, [Float](repeating: 0.5, count: 20), straight: false))
        let s = vm.model!.strokes.first { $0.id == on }!
        XCTAssertEqual(s.plane, Sketch3DModel.SURFACE_PLANE)
        XCTAssertTrue(s.style!.hasPrefix("p=graphite"))
        let front = ModelEdit.worldBounds(cube).max.z
        for i in 0..<s.count { XCTAssertEqual(s.points[3 * i + 2], front, accuracy: 0.02) }
        // B6.4 temel cisimlere Halka
        vm.addPrimitive(.TORUS)
        XCTAssertEqual(vm.model!.parts.last?.primitive?.kind, .TORUS)
    }
}
