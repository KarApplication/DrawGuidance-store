import XCTest
@testable import DrawGuidance

/// v59 C7 tek örnek çizim (Android `V59ExampleTest`, `V59ExampleViewModelTest`): gömülü veri, katman adları,
/// 3B Çizimlerim'e eklenmesi (eski örnekler silinir) ve 3B Çizim ekranından yeni çizim olarak açılması.
@MainActor
final class V59ExampleTests: XCTestCase {

    func testBundledExampleDecodesWithLayersAndLights() throws {
        let m = try XCTUnwrap(Sketch3Example.model(name: "Örnek", layerNames: ["base": "Base"]))
        XCTAssertEqual(m.id, Sketch3Example.ID)
        XCTAssertEqual(m.name, "Örnek")
        XCTAssertEqual(m.layers.map(\.id), Sketch3Example.LAYERS)
        XCTAssertEqual(m.layers.first?.name, "Base")
        XCTAssertGreaterThanOrEqual(m.parts.count, 40)
        XCTAssertGreaterThanOrEqual(m.strokes.count, 80)
        XCTAssertEqual(m.scene.lights.count, 2)
        XCTAssertTrue(m.parts.contains { $0.material.kind == .GLOW })
        // Dairesel simetri grupları kopyalarıyla birlikte (bitki başları 5, halı deseni 12)
        var counts: [String: Int] = [:]
        for s in m.strokes { if let g = s.sym { counts[g, default: 0] += 1 } }
        XCTAssertTrue(counts.values.contains(5) && counts.values.contains(12))
        let localized = try XCTUnwrap(Sketch3Example.localizedModel())
        XCTAssertEqual(localized.name, L(Sketch3Example.NAME_KEY))
        XCTAssertEqual(localized.layers.map(\.name), Sketch3Example.LAYERS.map { L("v59_ex_layer_\($0)") })
    }

    func testSeedingKeepsOnlyTheExampleAsSample() async throws {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("v59-ex-\(UUID().uuidString)")
        let defaults = try XCTUnwrap(UserDefaults(suiteName: "v59-ex-\(UUID().uuidString)"))
        defaults.set(Model3DRepository.FORMAT_SKETCH, forKey: "m3d.format")
        defaults.set(2, forKey: "m3d.samples")
        let repo = Model3DRepository(directory: dir, defaults: defaults)
        let ex = try XCTUnwrap(Sketch3Example.model())
        var old = ex; old.id = "sk-camp"; old.name = "Kamp"
        await repo.upsertForTest(old, Model3DRepository.SAMPLE)
        var mine = ex; mine.id = "benim"; mine.name = "Benim çizimim"
        _ = await repo.save(mine)
        await repo.warmUp()
        XCTAssertEqual(repo.models.filter { $0.source == Model3DRepository.SAMPLE }.map(\.id), [Sketch3Example.ID])
        XCTAssertTrue(repo.models.contains { $0.id == "benim" })
        XCTAssertEqual(defaults.integer(forKey: "m3d.samples"), Model3DRepository.SAMPLES_VERSION)
    }

    func testOpenExampleStartsNewUnsavedDrawing() async throws {
        let vm = Sketch3DModel(repository: nil, modelId: nil)
        for _ in 0..<50 where vm.model == nil { try await Task.sleep(nanoseconds: 20_000_000) }
        vm.openExample()
        let m = try XCTUnwrap(vm.model)
        XCTAssertNotEqual(m.id, Sketch3Example.ID)
        XCTAssertEqual(m.layers.map(\.id), Sketch3Example.LAYERS)
        XCTAssertEqual(vm.activeLayer, "base")
        XCTAssertTrue(vm.dirty)
        XCTAssertFalse(vm.canUndo)
    }
}
