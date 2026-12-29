import AVFoundation
import XCTest
@testable import DrawGuidance

/// v66 kaydetme: her biçim (resim, PDF, CBZ, CMYK, SVG/PSD/DXF, canlandırma, zaman atlamalı kayıt, animasyon, 3B model)
/// seçilen yere yazılır ve Kaydedilenler'e girer; videolar gerçek kodlayıcıyla yazılıp geri okunur (Android `V66SavingTest`
/// ve cihazda çalışan `V66VideoDeviceTest`).
@MainActor
final class V66SavingTests: XCTestCase {
    private var root: URL!
    private var images: ImagesRepository!

    override func setUp() async throws {
        root = FileManager.default.temporaryDirectory.appendingPathComponent("v66-save-\(UUID().uuidString)")
        try FileManager.default.createDirectory(at: root.appendingPathComponent("Secilen"), withIntermediateDirectories: true)
        images = ImagesRepository(store: SavedImagesStore(file: root.appendingPathComponent("saved.json")), exporter: ImageExporter(root: root.appendingPathComponent("out")))
        SavedFolder.defaults = try XCTUnwrap(UserDefaults(suiteName: "v66-save-\(UUID().uuidString)"))
    }

    override func tearDown() async throws { SavedFolder.defaults = .standard; try? FileManager.default.removeItem(at: root) }

    private func shape(_ id: String, _ kind: String, _ x: Float, _ y: Float, _ w: Float, _ h: Float) throws -> Stroke {
        try XCTUnwrap(ShapeFactory.build(ShapeLibrary.PREFIX + kind, P(x, y), P(x + w, y + h), style: ShapeStyle(strokeColorHex: "#263238", strokeWidth: 3), id: id, order: 0))
    }

    private func notes(_ w: Int = 1240, _ h: Int = 1754) throws -> CanvasUi {
        let a = try shape("a", "sci.phys.pendulum", 40, 40, 300, 300), b = try shape("b", "sci.chem.ph_scale", 60, 420, 600, 190)
        return CanvasUi(localId: "not", name: "Not", width: w, height: h, backgroundColorHex: "#FFFFFF", aiEnabled: false, pages: [[a], [b]], createdAt: 0, updatedAt: 0, kind: .NOTES)
    }

    private func item(_ s: Stroke) throws -> PageAnim.Item {
        let spec = try XCTUnwrap(s.shape)
        return try XCTUnwrap(PageAnim.item(s.id, XCTUnwrap(ShapeFactory.paramModel(spec.kind)), spec.params ?? [:]))
    }

    /// Videonun kare sayısı, süresi ve boyutu; 0. ve 0,7. saniyeleri arasında değişen piksel sayısı.
    private func video(_ url: URL) async throws -> (frames: Int, seconds: Double, size: CGSize, moved: Int) {
        let asset = AVURLAsset(url: url)
        let tracks = try await asset.loadTracks(withMediaType: .video)
        let track = try XCTUnwrap(tracks.first)
        let reader = try AVAssetReader(asset: asset), out = AVAssetReaderTrackOutput(track: track, outputSettings: nil)
        reader.add(out); reader.startReading()
        var n = 0
        while let b = out.copyNextSampleBuffer() { n += CMSampleBufferGetNumSamples(b) }
        let g = AVAssetImageGenerator(asset: asset); g.requestedTimeToleranceBefore = .zero; g.requestedTimeToleranceAfter = .zero
        let p = HarmonyRenderer.argbPixels(try await g.image(at: .zero).image, 200, 200)
        let q = HarmonyRenderer.argbPixels(try await g.image(at: CMTime(value: 7, timescale: 10)).image, 200, 200)
        let moved = zip(p, q).filter { abs(Int($0 & 255) - Int($1 & 255)) > 40 }.count
        let duration = try await asset.load(.duration).seconds, size = try await track.load(.naturalSize)
        return (n, duration, size, moved)
    }

    /// Not sayfası video olarak: A4, tek sayılı boyut ve dar seçim (kodlayıcı küçük boyutu açmıyordu).
    func testPageAnimationVideo() async throws {
        for (w, h, crop) in [(1240, 1754, nil), (1011, 1333, nil), (1240, 1754, FRect(150, 60, 230, 340))] as [(Int, Int, FRect?)] {
            let c = try notes(w, h)
            var o = PageAnimExport.Options()
            o.format = .MP4; o.side = 720; o.fps = 24; o.seconds = 2; o.crop = crop; o.items = [0: [try item(c.pages[0][0])]]; o.fileName = "salınım"
            let r = try XCTUnwrap(PageAnimExport.encode(images.exporter, c, o), "\(w)x\(h)")
            let v = try await video(r.files[0])
            XCTAssertEqual(v.frames, 48); XCTAssertEqual(v.seconds, 2, accuracy: 0.05)
            XCTAssertGreaterThan(v.moved, 10, "\(w)x\(h)")
            XCTAssertGreaterThanOrEqual(min(v.size.width, v.size.height), CGFloat(OrbitVideo.MIN_SIDE))
        }
    }

    /// Hareketli kayıtların üçü de seçilen klasöre yazılır, Kaydedilenler'e girer ve oradan açılır.
    func testMediaGoesToChosenFolderAndSavedList() async throws {
        let folder = root.appendingPathComponent("Secilen")
        let target = try XCTUnwrap(SavedFolder.target(folder))
        let c = try notes(400, 560)
        let editor = EditorStore(saveQueue: nil, canvasLocalId: c.localId)
        editor.canvas = c
        let v40 = V40ExportController(editor, images: images, repository: nil)
        v40.exportTimeLapse(TimeLapse.Options(seconds: 1, format: .MP4, maxSide: 360, holdSeconds: 0), "kurulus", target: target)
        for _ in 0..<1500 { if case .exporting = v40.timeLapse { try await Task.sleep(nanoseconds: 20_000_000) } else { break } }
        guard case let .done(tl) = v40.timeLapse else { return XCTFail("\(v40.timeLapse)") }
        XCTAssertEqual((tl.path as NSString).lastPathComponent, "kurulus.mp4"); XCTAssertEqual(tl.typeLabel, "MP4"); XCTAssertFalse(tl.defaultLocation)
        XCTAssertTrue(FileManager.default.fileExists(atPath: folder.appendingPathComponent("kurulus.mp4").path))
        for f in DocFormat.allCases {
            v40.exportDoc(f, "belge", target: target)
            for _ in 0..<500 where v40.doc == .exporting { try await Task.sleep(nanoseconds: 20_000_000) }
            guard case .done = v40.doc else { return XCTFail("\(f)") }
            v40.dismissDoc()
        }
        XCTAssertEqual(images.store.images.map(\.typeLabel), ["DXF", "PSD", "SVG", "MP4"])
        XCTAssertFalse(images.store.images.contains(where: \.isImage))
        for i in images.store.images { XCTAssertTrue(FileManager.default.isReadableFile(atPath: images.url(i).path), i.path) }
        images.delete(tl.id)
        XCTAssertFalse(FileManager.default.fileExists(atPath: folder.appendingPathComponent("kurulus.mp4").path))
    }

    /// Kaydet penceresinin Canlandırma sekmesi: MP4 seçilip kaydedilince dosya Kaydedilenler'e girer.
    func testPageAnimationTabSavesVideo() async throws {
        let canvases = CanvasStore(directory: root.appendingPathComponent("tuval"))
        let made = canvases.create(kind: .NOTES, name: "Ders")
        let d = try XCTUnwrap(UserDefaults(suiteName: "v66-pa-\(UUID().uuidString)"))
        let vm = EditorViewModel(canvasLocalId: made.localId, deps: EditorDependencies(canvases: canvases, prefs: EditorPrefsStore(defaults: d),
                                 palette: ColorPaletteStore(defaults: d), images: images, models3d: nil, model3dResults: nil))
        for _ in 0..<250 where !vm.loaded { try await Task.sleep(nanoseconds: 20_000_000) }
        let pages = try notes().pages
        vm.store.updateCanvas { c in var n = c; n.pages = pages; return n }
        XCTAssertTrue(vm.saveTabs().contains(.PAGE_ANIM))
        let ctl = vm.pageAnim
        ctl.refresh(); ctl.choose(.ALL); ctl.format(.MP4); ctl.set { $0.fps = 10 }
        ctl.export("ders-videosu")
        for _ in 0..<3000 { if case .exporting = ctl.state { try await Task.sleep(nanoseconds: 20_000_000) } else { break } }
        guard case let .done(_, saved) = ctl.state else { return XCTFail("\(ctl.state)") }
        XCTAssertEqual(saved.count, 1); XCTAssertEqual(images.store.images, saved)
        XCTAssertEqual(saved[0].path, "ders-videosu.mp4"); XCTAssertEqual(saved[0].canvasLocalId, made.localId)
        let v = try await video(images.url(saved[0]))
        XCTAssertGreaterThan(v.moved, 10)
    }

    /// Resim (tek ve bütün sayfalar), PDF, CMYK, CBZ, GIF ve 3B model: varsayılan yerde de seçilen klasörde de listelenir.
    func testEveryFormatIsListed() async throws {
        let folder = try XCTUnwrap(SavedFolder.target(root.appendingPathComponent("Secilen")))
        for target in [SaveTarget.defaultLocation, folder] {
            let before = images.store.images.count
            let c = try notes(400, 560)
            for f in ImageFormat.allCases {
                var o = images.defaultOptions(c); o.format = f; o.target = target
                XCTAssertEqual(try images.saveCanvasAsImage(c, o).count, 1)
                o.allPages = true
                XCTAssertEqual(try images.saveCanvasAsImage(c, o).count, 2)
            }
            for f in CmykFormat.allCases where f.isDocument {
                var o = images.defaultOptions(c); o.cmyk = CmykOptions(); o.cmykFormat = f; o.target = target
                _ = try images.exportCmykDocument(c, o)
            }
            var pdf = images.defaultPdfOptions(c); pdf.target = target
            _ = try images.exportPdf(c, pdf)
            _ = try images.exportCbz(c, CbzOptions(fileName: "roman", target: target))
            var o = PageAnimExport.Options()
            o.side = 240; o.fps = 10; o.seconds = 1; o.items = [0: [try item(c.pages[0][0])]]; o.fileName = "gif"
            let r = try XCTUnwrap(PageAnimExport.encode(images.exporter, c, o))
            let gif = await images.saveMedia(r.files[0], c, format: .GIF, width: r.width, height: r.height, target: target, photos: false)
            XCTAssertEqual(gif?.typeLabel, "GIF")
            XCTAssertNotNil(images.saveCopy(Data("glTF".utf8), name: "model.glb", title: "Model", source: "model3d:x", mime: "model/gltf-binary", target: target))
            XCTAssertEqual(images.store.images.count - before, 6 + 2 + 1 + 1 + 1 + 1)
        }
        for i in images.store.images {
            XCTAssertTrue(FileManager.default.isReadableFile(atPath: images.url(i).path), "\(i.path) \(i.defaultLocation)")
            XCTAssertGreaterThan(i.sizeBytes, 0)
        }
        XCTAssertEqual(images.store.images.filter(\.defaultLocation).count, images.store.images.count / 2)
    }

    /// Yazılamayan klasörde kayıt kaybolmaz: varsayılan yere düşer.
    func testLostFolderFallsBack() async throws {
        let f = root.appendingPathComponent("a.gif")
        try Data(repeating: 1, count: 10).write(to: f)
        let s = await images.saveMedia(f, try notes(), format: .GIF, width: 1, height: 1, target: .folder(bookmark: Data([1, 2]), label: "Yok"), photos: false)
        XCTAssertEqual(s?.defaultLocation, true)
    }

    /// Seçilen klasör sonraki kayıtta seçili gelir; varsayılan seçilince klasör hatırlanır ama seçili gelmez.
    func testFolderChoiceIsRemembered() throws {
        XCTAssertEqual(SavedFolder.current, .defaultLocation)
        let t = try XCTUnwrap(SavedFolder.target(root.appendingPathComponent("Secilen")))
        SavedFolder.use(t)
        XCTAssertEqual(SavedFolder.current, t)
        SavedFolder.use(.defaultLocation)
        XCTAssertEqual(SavedFolder.current, .defaultLocation); XCTAssertEqual(SavedFolder.remembered, t)
        SavedFolder.use(.folder(bookmark: Data([9]), label: "silinmis"))
        XCTAssertEqual(SavedFolder.current, .defaultLocation)
    }
}
