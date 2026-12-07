import XCTest
@testable import DrawGuidance

/// v58 B7 OBJ içe aktarma, otomatik doku yerleşimi, ışından doku koordinatı, damga ve modelin üzerine boyama (Android
/// `V58UvPaintTest` ve `V58PaintViewModelTest` ile aynı).
@MainActor
final class V58UvPaintTests: XCTestCase {
    private let cubeObj = """
    mtllib kup.mtl
    o Kup
    v -0.5 0 -0.5
    v 0.5 0 -0.5
    v 0.5 1 -0.5
    v -0.5 1 -0.5
    v -0.5 0 0.5
    v 0.5 0 0.5
    v 0.5 1 0.5
    v -0.5 1 0.5
    vt 0 0
    vt 1 0
    vt 1 1
    vt 0 1
    usemtl Kirmizi
    f 5/1 6/2 7/3 8/4
    f 2/1 1/2 4/3 3/4
    f 1/1 5/2 8/3 4/4
    f 6/1 2/2 3/3 7/4
    f 8/1 7/2 3/3 4/4
    f 1/1 2/2 6/3 5/4
    """

    private func decode(_ b: [UInt8], _ mime: String?) -> Texture? { PixelCodec.decode(b) }

    func testObjWithMtlAndTextureImports() throws {
        let png = try XCTUnwrap(PixelCodec.encode([UInt32](repeating: 0xFF21_96F3, count: 64), 8, 8))
        let mtl = Array("newmtl Kirmizi\nKd 0.9 0.1 0.1\nmap_Kd dokular/kare.png\n".utf8)
        let glb = try ObjImport.toGlb(cubeObj, files: ["kup.mtl": mtl, "kare.png": [UInt8](png)])
        let imp = try Gltf3.importModel(glb, "Küp", 5000, decode)
        let part = try XCTUnwrap(imp.model.parts.first)
        XCTAssertEqual(imp.model.parts.count, 1)
        XCTAssertEqual(part.uv, .MESH)
        XCTAssertEqual(imp.textures.count, 1)
        XCTAssertEqual(part.material.texture, imp.textures.first?.id)
        let box = ModelEdit.worldBounds(part)
        XCTAssertEqual(box.max.y - box.min.y, 1.6, accuracy: 0.02)
        let plain = try Gltf3.importModel(try ObjImport.toGlb(cubeObj, files: ["kup.mtl": Array("newmtl Kirmizi\nKd 0.9 0.1 0.1\n".utf8)]), "K", 5000, decode)
        let c = UInt32(bitPattern: plain.model.parts[0].material.color)
        XCTAssertEqual(Float(c >> 16 & 0xFF), 230, accuracy: 3)
        XCTAssertEqual(Float(c >> 8 & 0xFF), 26, accuracy: 3)
    }

    func testObjErrors() throws {
        for (text, msg) in [("v 0 0 0\nf 1 2 3\n", ObjImport.BAD), ("# boş\n", ObjImport.NO_FACES), ("v a b c\n", ObjImport.BAD)] {
            XCTAssertThrowsError(try ObjImport.toGlb(text)) { e in XCTAssertEqual((e as? ObjImport.ObjError)?.description, msg) }
        }
        let glb = try ObjImport.toGlb("v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nf -4 -3 -2 -1\n")
        XCTAssertEqual(try Gltf3.importModel(glb, "q", 100, decode).model.parts[0].mesh.faceCount, 2)
    }

    func testAtlasAndRayToUvAndStamp() throws {
        let prepared = UvPaint.prepare(ModelEdit.newPart(.CUBE, "c", 0))
        XCTAssertTrue(UvPaint.hasUv(prepared))
        for u in prepared.mesh.uvs! { for x in u { XCTAssertTrue(x >= 0 && x <= 1) } }
        let mesh = Mesh([-1, 0, 0, 1, 0, 0, 1, 2, 0, -1, 2, 0], [[0, 1, 2, 3]], [[0, 1, 1, 1, 1, 0, 0, 0]])
        var part = Part("q", "q", mesh, nil)
        part.uv = .MESH
        let model = Model3D("m", "m", [part], camera: Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 1, 0)))
        let view = View3.editor(model.camera, 400, 400)
        let c = view.project(V3(0, 1, 0))
        let hit = try XCTUnwrap(Pick3.pick(model, view, c[0], c[1]))
        let uv = try XCTUnwrap(UvPaint.uvAt(part, hit.face, hit.point))
        XCTAssertEqual(uv.0, 0.5, accuracy: 1e-3); XCTAssertEqual(uv.1, 0.5, accuracy: 1e-3)
        let base = UvPaint.basePixels(part, nil, 64)
        let w = base.0, h = base.1
        var px = base.2
        UvPaint.stamp(&px, w, h, 0.5, 0.5, 4, Int32(bitPattern: 0xFFFF_0000), 1)
        XCTAssertEqual(px[32 * 64 + 32], 0xFFFF_0000)
        UvPaint.stamp(&px, w, h, 0, 0.5, 3, Int32(bitPattern: 0xFF00_FF00), 1)
        XCTAssertEqual(px[32 * 64 + 63], 0xFF00_FF00)
        let a = view.project(V3(-0.8, 1, 0)), b = view.project(V3(0.8, 1, 0))
        let dabs = UvPaint.dabs(model, view, [a[0], a[1], b[0], b[1]], 10, { _ in (256, 256) })
        XCTAssertGreaterThan(dabs.count, 5)
        for i in 1..<dabs.count { XCTAssertGreaterThan(dabs[i].u, dabs[i - 1].u) }
    }

    func testModelPaintUndoFillAndSelectedOnly() throws {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", []))
        vm.setViewport(600, 600)
        vm.addPrimitive(.CUBE)
        vm.addPrimitive(.CUBE)
        vm.presetView(1)
        let parts = vm.model!.parts
        let c = vm.currentView()!.project(ModelEdit.worldBounds(parts[0]).center)
        vm.setTool(.PAINT)
        XCTAssertEqual(vm.paintStroke([c[0] - 30, c[1], c[0] + 30, c[1]]), parts[0].id)
        let texId = try XCTUnwrap(vm.model!.parts[0].material.texture)
        XCTAssertTrue(texId.hasPrefix(UvPaint.PREFIX))
        XCTAssertEqual(vm.model!.parts[0].uv, .MESH)
        vm.undo()
        XCTAssertNil(vm.model!.parts[0].material.texture)
        // Yalnız seçili (arkadaki) parça
        XCTAssertEqual(vm.selection, [parts[1].id])
        vm.setPaintSelected(true)
        XCTAssertEqual(vm.paintStroke([c[0], c[1]]), parts[1].id)
        XCTAssertNil(vm.model!.parts[0].material.texture)
        // Doldur
        vm.setPaintFill(true)
        vm.setColor(Int32(bitPattern: 0xFF1E_88E5))
        vm.paintStroke([c[0], c[1]])
        let t = try XCTUnwrap(vm.textures.cached(vm.model!.parts[1].material.texture!))
        XCTAssertTrue(t.px.allSatisfy { $0 == 0xFF1E_88E5 })
        XCTAssertNil(vm.paintStroke([2, 2]))
        vm.setPaintSize(99_999)
        XCTAssertLessThanOrEqual(vm.paintSize, 4096)
    }
}
