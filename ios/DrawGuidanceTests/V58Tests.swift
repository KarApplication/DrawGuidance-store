import XCTest
@testable import DrawGuidance

/// v58 K0 (Android `V58K0Test`): Çiz menüsündeki hazır ayarlar (parıltı, ışık, gölge, doku) tekrar dokununca fırçayı
/// normal haline döndürür; kullanılmayan ışık/gölge katmanı kalmaz; başka fırça seçilince hazır ayar kapanır (karar a).
@MainActor
final class V58Tests: XCTestCase {
    private func makeEditor(kind: CanvasKind = .ART) async throws -> EditorViewModel {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("v58-\(UUID().uuidString)")
        let canvases = CanvasStore(directory: dir)
        let c = canvases.create(kind: kind, name: "V58")
        let defaults = try XCTUnwrap(UserDefaults(suiteName: "v58-\(UUID().uuidString)"))
        let deps = EditorDependencies(canvases: canvases, prefs: EditorPrefsStore(defaults: defaults),
                                      palette: ColorPaletteStore(defaults: defaults), images: nil, models3d: nil, model3dResults: nil)
        let vm = EditorViewModel(canvasLocalId: c.localId, deps: deps)
        for _ in 0..<250 where !vm.loaded { try await Task.sleep(nanoseconds: 20_000_000) }
        XCTAssertTrue(vm.loaded, "tuval yüklenmedi")
        return vm
    }

    func testTexturePresetRestoresBrushSizeAndGrain() async throws {
        let vm = try await makeEditor()
        // Greni desteklemeyen 3B fırça: doku keçeli kaleme geçirir, kapatınca 3B fırçaya döner
        vm.selectBrush(.BRUSH_3D)
        vm.brush.updateSize(9)
        vm.updateBrushColor("#123456")
        let before = vm.brush.settings
        vm.useTextureBrush(V56Textures.BUILTIN[0])
        XCTAssertEqual(vm.drawPreset, "texture")
        XCTAssertEqual(vm.brush.settings.brushType, .MARKER)
        XCTAssertEqual(vm.brush.settings.tuning.grain?.textureId, V56Textures.BUILTIN[0])
        // Başka moda geçip dönmek hazır ayarı kapatmaz
        vm.setMode(.SELECT)
        vm.setMode(.DRAW)
        XCTAssertEqual(vm.drawPreset, "texture")
        vm.cancelDrawPreset()
        XCTAssertNil(vm.drawPreset)
        XCTAssertEqual(vm.brush.settings.brushType, before.brushType)
        XCTAssertEqual(vm.brush.settings.sizePx, before.sizePx, accuracy: 0.01)
        XCTAssertEqual(vm.brush.settings.colorHex, before.colorHex)
        XCTAssertEqual(vm.brush.settings.opacity, before.opacity, accuracy: 0.001)
        // Keçeli kalemde doku kalmadı
        vm.selectBrush(.MARKER)
        XCTAssertNil(vm.brush.settings.tuning.grain)
    }

    func testTextureOnGrainBrushKeepsBrushAndClearsGrain() async throws {
        let vm = try await makeEditor()
        vm.selectBrush(.PENCIL)
        vm.brush.updateSize(6)
        vm.useTextureBrush(V56Textures.BUILTIN[1])
        XCTAssertEqual(vm.brush.settings.brushType, .PENCIL)
        XCTAssertEqual(vm.brush.settings.tuning.grain?.textureId, V56Textures.BUILTIN[1])
        vm.cancelDrawPreset()
        XCTAssertEqual(vm.brush.settings.brushType, .PENCIL)
        XCTAssertEqual(vm.brush.settings.sizePx, 6, accuracy: 0.01)
        XCTAssertNil(vm.brush.settings.tuning.grain)
    }

    func testUnusedLightAndShadowLayersAreRemoved() async throws {
        let vm = try await makeEditor()
        vm.selectBrush(.INK_PEN)
        vm.updateBrushColor("#000000")
        let baseCount = vm.store.canvas?.layers.count ?? 0
        let baseActive = vm.store.activeLayer
        vm.addPresetLayer(.LIGHT)
        XCTAssertEqual(vm.store.canvas?.layers.count, baseCount + 1)
        XCTAssertEqual(vm.drawPreset, "light")
        vm.cancelDrawPreset()
        XCTAssertEqual(vm.store.canvas?.layers.count, baseCount)
        XCTAssertEqual(vm.store.activeLayer, baseActive)
        XCTAssertEqual(vm.brush.settings.brushType, .INK_PEN)
        XCTAssertEqual(vm.brush.settings.colorHex, "#000000")
        // Gölgeden ışığa geçerken boş gölge katmanı da kalmaz
        vm.addPresetLayer(.SHADOW)
        vm.addPresetLayer(.LIGHT)
        XCTAssertEqual(vm.store.canvas?.layers.count, baseCount + 1)
        XCTAssertEqual(vm.drawPreset, "light")
    }

    func testChoosingAnotherBrushClosesPreset() async throws {
        let vm = try await makeEditor()
        vm.selectBrush(.PENCIL)
        let baseCount = vm.store.canvas?.layers.count ?? 0
        vm.addPresetLayer(.SHADOW)
        XCTAssertEqual(vm.drawPreset, "shadow")
        // Karar (a): seçilen fırçaya geçilir, hazır ayar kapanır, boş katman silinir
        vm.selectBrush(.MARKER)
        XCTAssertNil(vm.drawPreset)
        XCTAssertEqual(vm.brush.settings.brushType, .MARKER)
        XCTAssertEqual(vm.store.canvas?.layers.count, baseCount)
        vm.useGlitterBrush()
        XCTAssertEqual(vm.drawPreset, "glitter")
        vm.selectBrush(.INK_PEN)
        XCTAssertNil(vm.drawPreset)
        XCTAssertEqual(vm.brush.settings.brushType, .INK_PEN)
    }

    /// v58 mod adları: gelişmiş resim "Vektörel Çizim", basit resim "Çizim" (Android ile aynı metinler, 9 dil).
    func testModeNames() throws {
        try LangFixtures.install()
        defer { LangFixtures.emptyStore() }
        let expected: [String: (String, String)] = [
            // v64 K15: basit resim modu "Sanatsal Çizim"
            "tr": ("Vektörel Çizim", "Sanatsal Çizim"), "en": ("Vector Drawing", "Artistic Drawing"), "ar": ("رسم متجهي", "الرسم الفني"),
            "ja": ("ベクター描画", "アート描画"), "ko": ("벡터 드로잉", "예술 그리기"), "ru": ("Векторное рисование", "Художественное рисование"),
            "zh-Hans": ("矢量绘图", "艺术绘图"), "hi": ("वेक्टर ड्रॉइंग", "कलात्मक ड्रॉइंग"), "kk": ("Векторлық сурет салу", "Көркем сурет салу"),
        ]
        for (lang, names) in expected {
            // v59 K22 tablolar sıkıştırılmış pakette
            let dict = AndroidStrings.table(for: lang)
            XCTAssertFalse(dict.isEmpty, lang)
            XCTAssertEqual(dict["canvas_kind_art"], names.0, lang)
            XCTAssertEqual(dict["home_kind_art"], names.0, lang)
            XCTAssertEqual(dict["canvas_kind_simple_art"], names.1, lang)
            XCTAssertEqual(dict["home_kind_simple_art"], names.1, lang)
        }
    }

    // MARK: v58 B5 kalem

    func testPencilTapMapping() {
        XCTAssertEqual(PencilTap.of(.switchEraser), .switchEraser)
        XCTAssertEqual(PencilTap.of(.switchPrevious), .switchPrevious)
        XCTAssertEqual(PencilTap.of(.showColorPalette), .showColorPalette)
        XCTAssertEqual(PencilTap.of(.ignore), .ignore)
        XCTAssertTrue(PencilTap.switchEraser.toggles)
        XCTAssertTrue(PencilTap.switchPrevious.toggles)
        XCTAssertFalse(PencilTap.showColorPalette.toggles)
    }

    /// 2B: Pencil çift dokunma silgi ile önceki fırça arasında geçiş yapar.
    func testEditorPencilTapTogglesEraser() async throws {
        let vm = try await makeEditor()
        vm.selectBrush(.MARKER)
        vm.pencilTap(.switchEraser)
        XCTAssertEqual(vm.brush.settings.brushType, .ERASER)
        vm.pencilTap(.switchPrevious)
        XCTAssertEqual(vm.brush.settings.brushType, .MARKER)
        vm.pencilTap(.showColorPalette)
        XCTAssertEqual(vm.brush.settings.brushType, .MARKER, "öteki eylemler fırçayı değiştirmez")
    }

    /// 3B: çift dokunma silgi ile önceki araç arasında; çizgi kalem eğimi ve yönünü taşır.
    func testSketchPencilTapAndPenValues() {
        let vm = Sketch3DModel(repository: nil, modelId: nil, preloaded: Model3D("t", "T", [], camera: Camera3(yaw: 0, pitch: 0, persp: 0, zoom: 1, target: V3(0, 0.5, 0))))
        vm.setViewport(900, 900)
        vm.setTool(.FILL)
        vm.pencilTap(.switchEraser)
        XCTAssertEqual(vm.tool, .ERASER)
        vm.pencilTap(.switchEraser)
        XCTAssertEqual(vm.tool, .FILL)
        vm.pencilTap(.ignore)
        XCTAssertEqual(vm.tool, .FILL)
        vm.setTool(.PEN)
        var xy = [Float](repeating: 400, count: 24)
        for i in stride(from: 0, to: 24, by: 2) { xy[i] = 300 + Float(i / 2) * 20 }
        let tilts = [Float](repeating: 0.4, count: 12), az = [Float](repeating: 0.25, count: 12)
        XCTAssertNotNil(vm.finishStroke(xy, nil, straight: false, tilts: tilts, azimuths: az))
        XCTAssertEqual(vm.lastPen.tilts, tilts)
        XCTAssertEqual(vm.lastPen.azimuths, az)
    }
}
