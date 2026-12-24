import XCTest
@testable import DrawGuidance

/// v59 son teslim 2 (Android `V59FinalDeliveryTest` ile aynı beklentiler): 3B çizimin kendiliğinden kaydı ve "Bırakıp
/// kapattıkların", dönen videonun Kaydedilenler'e yazılması ve durdurulması, e-posta doğrulama koşulu, çocuk görevlerinin
/// tamamı ücretsiz.
@MainActor
final class V59FinalDeliveryTests: XCTestCase {
    private var root: URL!

    override func setUp() async throws {
        root = FileManager.default.temporaryDirectory.appendingPathComponent("v59-final-\(UUID().uuidString)")
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
    }

    override func tearDown() async throws { try? FileManager.default.removeItem(at: root) }

    private func defaults() throws -> UserDefaults { try XCTUnwrap(UserDefaults(suiteName: "v59-final-\(UUID().uuidString)")) }

    private func repo() throws -> ImagesRepository {
        ImagesRepository(store: SavedImagesStore(file: root.appendingPathComponent("saved.json")),
                         exporter: ImageExporter(root: root.appendingPathComponent("out")))
    }

    func testAutosaveOnExitSavesAndListsInRecents() async throws {
        let d = try defaults()
        d.set(Model3DRepository.FORMAT_SKETCH, forKey: "m3d.format")
        let models = Model3DRepository(directory: root.appendingPathComponent("m3d"), defaults: d)
        let recent = RecentCanvasStore(try defaults())
        let vm = Sketch3DModel(repository: models, modelId: nil, recent: recent)
        for _ in 0..<50 where vm.model == nil { try await Task.sleep(nanoseconds: 20_000_000) }
        vm.openExample()
        let id = try XCTUnwrap(vm.model?.id)
        XCTAssertEqual(recent.entries.first?.canvasId, Sketch3DModel.recentKey(id))
        vm.autosave(exit: true)
        for _ in 0..<1500 where vm.event != .exit { try await Task.sleep(nanoseconds: 20_000_000) }
        XCTAssertEqual(vm.event, .exit)
        XCTAssertFalse(vm.dirty)
        XCTAssertTrue(models.models.contains { $0.id == id && $0.source == Model3DRepository.USER })
        let e = try XCTUnwrap(recent.entries.first { $0.canvasId == "sk3:" + id })
        XCTAssertGreaterThan(e.closedAt, 0)
    }

    func testEmptySketchIsNotSavedAndLeavesRecents() async throws {
        let recent = RecentCanvasStore(try defaults())
        let vm = Sketch3DModel(repository: nil, modelId: nil, recent: recent)
        for _ in 0..<50 where vm.model == nil { try await Task.sleep(nanoseconds: 20_000_000) }
        XCTAssertFalse(recent.entries.isEmpty)
        vm.autosave()
        for _ in 0..<50 where !recent.entries.isEmpty { try await Task.sleep(nanoseconds: 20_000_000) }
        XCTAssertTrue(recent.entries.isEmpty)
    }

    func testVideoIsMovedIntoSavedWithType() throws {
        let images = try repo()
        let src = root.appendingPathComponent("tmp.mp4")
        try Data(repeating: 7, count: 1234).write(to: src)
        let saved = try XCTUnwrap(images.saveVideo(src, title: "Kule", source: "sk3:x", mime: "video/mp4", width: 1920, height: 1080))
        XCTAssertEqual(saved.typeLabel, "MP4")
        XCTAssertFalse(saved.isImage)
        XCTAssertEqual(saved.sizeBytes, 1234)
        XCTAssertTrue(FileManager.default.fileExists(atPath: images.url(saved).path))
        XCTAssertFalse(FileManager.default.fileExists(atPath: src.path))
        XCTAssertEqual(images.store.images.first?.id, saved.id)
        XCTAssertEqual(SavedImage(id: 0, canvasLocalId: "", title: "", path: "a.gif", width: 1, height: 1, createdAt: 0, location: "",
                                  mime: "image/gif").typeLabel, "GIF")
    }

    func testVideoExportCanBeStopped() async throws {
        let images = try repo()
        let vm = Sketch3DModel(repository: nil, modelId: nil, images: images)
        for _ in 0..<50 where vm.model == nil { try await Task.sleep(nanoseconds: 20_000_000) }
        vm.openExample()
        vm.exportVideo(VideoSpec(gif: true, degrees: 360, seconds: 4), outDir: root.appendingPathComponent("v"))
        XCTAssertNotNil(vm.videoProgress)
        vm.cancelVideo()
        XCTAssertNil(vm.videoProgress)
        try await Task.sleep(nanoseconds: 1_500_000_000)
        XCTAssertTrue(images.store.images.isEmpty)
        XCTAssertNil(vm.videoSavedAt)
    }

    func testVerifyOnlyForEmailSignIn() {
        func user(_ m: SignInMethod, _ email: String?, _ verified: Bool) -> LocalUser {
            LocalUser(id: "1", firebaseUid: "u", email: email, emailVerified: verified, birthDate: "", method: m)
        }
        XCTAssertTrue(AccountSettingsView.needsVerify(user(.email, "a@b.c", false)))
        // Google ve Apple girişlerinde doğrulama istenmez
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.google, "a@b.c", false)))
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.apple, "a@b.c", false)))
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.email, nil, false)))
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.email, "a@b.c", true)))
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.apple, nil, false)))
        XCTAssertFalse(AccountSettingsView.needsVerify(user(.apple, " ", false)))
    }

    func testAllKidsChallengesFree() {
        XCTAssertEqual(ChallengeLevels.FREE_LEVELS, 50)
        XCTAssertFalse((0..<50).contains { ChallengeLevels.isPremium($0) })
    }
}
