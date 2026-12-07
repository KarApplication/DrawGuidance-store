import XCTest
@testable import DrawGuidance

/// v59 K13 (C5) modele boyama: boya katmanları ve kanalları, malzeme dokuları, taşırma, doku ayarları, kayıt biçimi,
/// dokulu OBJ ve USDZ dışa aktarma, model paketi imzası, ekran modeli. Android `V59K13Test` ile aynı denetimler.
@MainActor
final class V59K13Tests: XCTestCase {
    private var store: [String: Texture] = [:]
    private func tex(_ id: String) -> Texture? { PaintLayers3.cached(id) ?? store[id] }
    private func solid(_ w: Int, _ h: Int, _ c: UInt32) -> Texture { Texture(w, h, [UInt32](repeating: c, count: w * h)) }

    /// Kameraya bakan levha (doku koordinatlı, 1×1).
    private func plate(_ id: String = "p", _ mat: Material = Material()) -> Part {
        let mesh = Mesh([-0.5, -0.5, 0, 0.5, -0.5, 0, 0.5, 0.5, 0, -0.5, 0.5, 0], [[0, 1, 2, 3]], [[0, 1, 1, 1, 1, 0, 0, 0]])
        return Part(id, "Levha", mesh, nil, material: mat, uv: .MESH)
    }

    func testPaintLayersFlattenIntoColorRoughAndMetal() throws {
        store["base"] = solid(8, 8, 0xFF00_00FF)
        store["l1"] = Texture(8, 8, (0..<64).map { $0 < 32 ? 0xFFFF_0000 : 0 })
        store["r1"] = Texture(8, 8, [UInt32](repeating: PaintLayers3.gray(0.1), count: 64))
        var mat = Material(); mat.color = -1; mat.texture = "base"
        var part = plate("p", mat)
        part.paintLayers = [PaintLayer3(id: "L1", name: "Katman 1", opacity: 0.5, color: "l1", rough: "r1"),
                            PaintLayer3(id: "L2", name: "Gizli", visible: false, color: "base")]
        let flat = PaintLayers3.flatten(part, tex)
        XCTAssertTrue(flat.paintLayers.isEmpty)
        let c = try XCTUnwrap(tex(flat.material.texture!))
        // Üst yarı: mavinin üstüne yarı örtücü kırmızı; alt yarı mavi
        XCTAssertEqual(c.px[0], 0xFF80_0080)
        XCTAssertEqual(c.px[40], 0xFF00_00FF)
        XCTAssertNotNil(flat.material.roughnessMap)
        XCTAssertTrue(flat.material.texture!.hasPrefix(PaintLayers3.COMP))
        // Önbellek: aynı katmanlar aynı kimlik
        XCTAssertEqual(PaintLayers3.flatten(part, tex).material.texture, flat.material.texture)
        // Görünür katman yoksa düzleştirmeye gerek yok
        var hidden = part; hidden.paintLayers = hidden.paintLayers.map { var l = $0; l.visible = false; return l }
        XCTAssertFalse(PaintLayers3.needsFlatten(Model3D("m", "M", [hidden])))
        XCTAssertTrue(PaintLayers3.needsFlatten(Model3D("m", "M", [part])))
        XCTAssertTrue(Layers3.needsSoftware(Model3D("m", "M", [part])))
    }

    func testStampDilateAndCoverage() {
        var px = [UInt32](repeating: 0, count: 32 * 32)
        PaintLayers3.stampLayer(&px, 32, 32, 0.5, 0.5, 4, 0xFF43_A047, 1, hardness: 1)
        XCTAssertEqual(px[16 * 32 + 16], 0xFF43_A047)
        XCTAssertEqual(px[0], 0)
        let mesh = plate().mesh
        let cov = PaintLayers3.coverage(mesh, 32, 32)
        XCTAssertTrue(cov.allSatisfy { $0 }, "levha bütün dokuyu kaplar")
        // Taşırma: kaplanmayan piksellere komşu renk yayılır
        var row = [UInt32](repeating: 0, count: 8); row[3] = 0xFFFF_0000
        PaintLayers3.dilate(&row, 8, 1, (0..<8).map { $0 == 3 }, 2)
        XCTAssertEqual(row[4], 0xFFFF_0000); XCTAssertEqual(row[1], 0xFFFF_0000); XCTAssertEqual(row[7], 0)
    }

    func testAdjustHueAndCurve() {
        let green = solid(4, 4, 0xFF00_FF00)
        var a = PaintLayers3.Adjust(); a.hue = 180
        XCTAssertEqual(PaintLayers3.adjust(green, a).px[0], 0xFFFF_00FF)
        XCTAssertTrue(PaintLayers3.Adjust().isIdentity)
        var c = PaintLayers3.Adjust(); c.curveBlack = 0.5
        let lut = PaintLayers3.curveLut(c)
        XCTAssertEqual(lut[0], 0, accuracy: 1e-4)
        XCTAssertEqual(lut[lut.count - 1], 1, accuracy: 1e-4)
        let gray = solid(2, 2, 0xFF40_4040)
        XCTAssertEqual(PaintLayers3.adjust(gray, c).px[0] & 0xFF, 0, "siyah noktanın altı siyaha iner")
    }

    func testCodecKeepsPaintLayersAndMaps() throws {
        var mat = Material(); mat.texture = "c"; mat.roughnessMap = "r"; mat.metallicMap = "m"; mat.normalMap = "n"; mat.aoMap = "a"
        var part = plate("p", mat)
        part.paintLayers = [PaintLayer3(id: "L1", name: "Katman 1", visible: false, opacity: 0.3, color: "lc", rough: "lr", metal: nil)]
        let model = Model3D("m", "M", [part])
        let back = try Model3DCodec.decode(Model3DCodec.encode(model))
        let p = back.parts[0]
        XCTAssertEqual(p.paintLayers, part.paintLayers)
        XCTAssertEqual(p.material.roughnessMap, "r"); XCTAssertEqual(p.material.metallicMap, "m")
        XCTAssertEqual(p.material.normalMap, "n"); XCTAssertEqual(p.material.aoMap, "a")
        XCTAssertTrue(p.material.hasMaps)
    }

    func testTexturedObjAndUsdz() throws {
        store["c"] = solid(4, 4, 0xFFE5_3935)
        var mat = Material(); mat.texture = "c"; mat.roughnessMap = "c"
        let model = Model3D("m", "Kupa", [plate("p", mat)])
        let obj = ModelExport3.obj(model, tex)
        let names = obj.map { $0.0 }
        XCTAssertTrue(names.contains("model.obj") && names.contains("model.mtl"))
        XCTAssertTrue(names.contains { $0.hasPrefix("textures/color_") })
        let mtl = String(decoding: obj.first { $0.0 == "model.mtl" }!.1, as: UTF8.self)
        XCTAssertTrue(mtl.contains("map_Kd"))
        let usdz = ModelExport3.usdz(model, tex)
        XCTAssertTrue(InboxRepository.isModel(usdz))
        // USDZ: her dosyanın verisi 64 baytlık sınırda başlar
        var i = 0
        while i + 30 <= usdz.count, usdz[i] == 0x50, usdz[i + 1] == 0x4B, usdz[i + 2] == 3, usdz[i + 3] == 4 {
            let n = Int(usdz[i + 26]) | Int(usdz[i + 27]) << 8, x = Int(usdz[i + 28]) | Int(usdz[i + 29]) << 8
            let size = Int(usdz[i + 18]) | Int(usdz[i + 19]) << 8 | Int(usdz[i + 20]) << 16 | Int(usdz[i + 21]) << 24
            let data = i + 30 + n + x
            XCTAssertEqual(data % 64, 0)
            i = data + size
        }
        XCTAssertGreaterThan(i, 0)
    }

    func testModelSignature() {
        var glb = [UInt8](repeating: 0, count: 20)
        glb[0] = 0x67; glb[1] = 0x6C; glb[2] = 0x54; glb[3] = 0x46; glb[4] = 2; glb[8] = 20
        XCTAssertTrue(InboxRepository.isModel(glb))
        glb[8] = 21
        XCTAssertFalse(InboxRepository.isModel(glb))
        XCTAssertFalse(InboxRepository.isModel([0x89, 0x50, 0x4E, 0x47]))
        XCTAssertEqual(InboxRepository.modelExtension("https://x/a.USDZ?t=1"), "usdz")
        XCTAssertEqual(InboxRepository.modelExtension("https://x/a.glb"), "glb")
    }

    func testViewModelPaintLayersChannelsAndUv() throws {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", []))
        vm.setViewport(600, 600)
        vm.addPrimitive(.CUBE)
        vm.presetView(1)
        let cube = vm.model!.parts[0]
        let c = vm.currentView()!.project(ModelEdit.worldBounds(cube).center)
        vm.setTool(.PAINT)
        let lid = vm.addPaintLayer()
        XCTAssertEqual(vm.paintLayer, lid)
        XCTAssertEqual(vm.paintLayers.count, 1)
        vm.setColor(Int32(bitPattern: 0xFF43_A047))
        vm.paintStroke([c[0] - 30, c[1], c[0] + 30, c[1]])
        var part = vm.model!.parts[0]
        XCTAssertNil(part.material.texture, "modelin kendi dokusu değişmez")
        let layer = try XCTUnwrap(part.paintLayers.first)
        XCTAssertEqual(layer.id, lid)
        let lt = try XCTUnwrap(vm.textures.cached(layer.color!))
        XCTAssertGreaterThan(lt.px.filter { $0 == 0xFF43_A047 }.count, 30)
        // Pürüzlülük kanalı aynı katmana
        vm.setPaintChannel(PaintLayers3.CHANNEL_ROUGH); vm.setPaintValue(0.1)
        vm.paintStroke([c[0], c[1] - 30, c[0], c[1] + 30])
        XCTAssertNotNil(vm.model!.parts[0].paintLayers[0].rough)
        vm.setPaintLayerOpacity(lid, 0.4)
        XCTAssertEqual(vm.model!.parts[0].paintLayers[0].opacity, 0.4)
        vm.setPaintLayerVisible(lid, false)
        XCTAssertFalse(vm.paintLayers[0].visible)
        vm.setPaintLayerVisible(lid, true)
        // Katman modelin dokusuna indirilir
        vm.mergePaintLayer(lid)
        part = vm.model!.parts[0]
        XCTAssertTrue(part.paintLayers.isEmpty)
        XCTAssertNotNil(part.material.texture); XCTAssertNotNil(part.material.roughnessMap)
        XCTAssertNil(vm.paintLayer)
        // 2B doku görünümü ve doku üzerine boyama
        vm.setPaintChannel(PaintLayers3.CHANNEL_COLOR)
        XCTAssertEqual(vm.uvTargetPart(), 0)
        let (_, p) = try XCTUnwrap(vm.uvPreview())
        let uv = try XCTUnwrap(p.mesh.uvs?.first)
        let cu = (uv[0] + uv[4]) / 2, cv = (uv[1] + uv[5]) / 2
        vm.setColor(Int32(bitPattern: 0xFF1E_88E5))
        XCTAssertTrue(vm.paintUv([cu, cv], 6))
        let t1 = try XCTUnwrap(vm.textures.cached(vm.model!.parts[0].material.texture!))
        XCTAssertEqual(t1.px[Int(cv * Float(t1.h)) * t1.w + Int(cu * Float(t1.w))], 0xFF1E_88E5)
        XCTAssertNotNil(vm.miniPreview(64))
        // Fotoğraf yansıtma ve doku ayarı
        XCTAssertEqual(vm.projectPhoto(solid(4, 4, 0xFF00_FF00), PaintLayers3.Placement(cx: 0.5, cy: 0.5, scale: 2)), 1)
        var a = PaintLayers3.Adjust(); a.hue = 180
        XCTAssertEqual(vm.adjustTexture(a), 1)
        XCTAssertEqual(vm.adjustTexture(PaintLayers3.Adjust()), 0)
        // Katman silme geri alınır
        let l2 = vm.addPaintLayer()
        vm.paintStroke([c[0] - 20, c[1], c[0] + 20, c[1]])
        vm.deletePaintLayer(l2)
        XCTAssertTrue(vm.model!.parts[0].paintLayers.isEmpty)
        vm.undo()
        XCTAssertEqual(vm.model!.parts[0].paintLayers.count, 1)
        // v59 madde 6: gömülü örnek model etkin katmana eklenir ve seçili kalır
        let before = vm.model!.parts.count
        vm.importCatalogModel("draw.chair")
        XCTAssertGreaterThan(vm.model!.parts.count, before)
        XCTAssertEqual(vm.selection.count, vm.model!.parts.count - before)
    }
}
