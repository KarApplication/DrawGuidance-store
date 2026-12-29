import Foundation

/// v40 sayfa ayarları (sayfa numarası, üst ve alt bilgi; tuval başına kaydedilir) ve çizgi roman arşivi (.cbz)
/// dışa aktarma (Android `V40ExportController`).
@MainActor
final class V40ExportController: ObservableObject {
    private let store: EditorStore
    private let images: ImagesRepository?
    private weak var repository: CanvasPersistence?

    init(_ store: EditorStore, images: ImagesRepository?, repository: CanvasPersistence?) {
        self.store = store; self.images = images; self.repository = repository
    }

    // MARK: Sayfa ayarları

    @Published private(set) var pageSettingsOpen = false

    func openPageSettings() { pageSettingsOpen = true }
    func closePageSettings() { pageSettingsOpen = false }

    /// Ayarları tuvale uygular (hemen görünür) ve kaydeder.
    func setPageSettings(_ settings: PageSettings) {
        guard let current = store.canvas, current.pageSettings != settings else { return }
        // v64 K23 ders kapsamı geri alınabilir (tek adım); öteki sayfa ayarları görünüm ayarıdır
        if current.pageSettings.basicLessons != settings.basicLessons { store.commitLessonScope(settings.basicLessons) }
        if store.canvas?.pageSettings == settings { return }
        store.updateCanvas { c in var n = c; n.pageSettings = settings; return n }
        repository?.savePageSettings(store.canvasLocalId, settings)
    }

    // MARK: CBZ

    @Published private(set) var cbzOptions: CbzOptions?
    @Published private(set) var cbz: PdfExportState = .idle

    func openCbz() {
        guard let current = store.canvas, cbz != .exporting else { return }
        cbzOptions = CbzOptions(fileName: ImageExporter.defaultFileName(current.name), toPage: max(current.pageCount, 1))
    }

    func closeCbz() { cbzOptions = nil }

    func exportCbz(_ options: CbzOptions) {
        guard let current = store.canvas, let images else { return }
        cbzOptions = nil
        if cbz == .exporting { return }
        cbz = .exporting
        Task {
            await Task.yield()
            do { cbz = .done(try images.exportCbz(current, options)) } catch {
                AppLog.e("CbzExport", "CBZ kaydedilemedi", error)
                cbz = .failed
            }
        }
    }

    func dismissCbz() { cbz = .idle }

    // MARK: v56 aşama 9 SVG / PSD / DXF

    enum DocState: Equatable {
        case idle, exporting, failed
        case done(ExportedFile, Int)
        static func == (a: DocState, b: DocState) -> Bool {
            switch (a, b) {
            case (.idle, .idle), (.exporting, .exporting), (.failed, .failed): return true
            case let (.done(f1, s1), .done(f2, s2)): return f1.url == f2.url && s1 == s2
            default: return false
            }
        }
    }

    @Published private(set) var doc: DocState = .idle

    func exportDoc(_ format: DocFormat, _ fileName: String, target: SaveTarget = .defaultLocation) {
        guard let current = store.canvas, let images, doc != .exporting else { return }
        doc = .exporting
        Task {
            await Task.yield()
            do { let r = try images.exportDoc(current, format, fileName, target: target); doc = .done(r.file, r.skipped) } catch {
                AppLog.e("DocExport", "\(format.rawValue) kaydedilemedi", error)
                doc = .failed
            }
        }
    }

    func dismissDoc() { doc = .idle }

    // MARK: v59 K14c zaman atlamalı kayıt (time-lapse)

    enum TimeLapseState: Equatable {
        case idle, exporting(Float), done(SavedImage), failed, cancelled
    }

    @Published private(set) var timeLapse: TimeLapseState = .idle
    /// Arka plandaki yazıcının okuduğu vazgeçme bayrağı.
    private final class Flag: @unchecked Sendable { var on = false }
    private var cancelFlag = Flag()

    /// Açık sayfanın oluşumunu video (MP4) ya da GIF olarak yazar, `target` yerine kaydeder (Kaydedilenler'e girer; `photos`: Fotoğraflar'a da); ilerleme `timeLapse`'te.
    func exportTimeLapse(_ options: TimeLapse.Options, _ fileName: String, target: SaveTarget = .defaultLocation, photos: Bool = false) {
        guard let current = store.canvas, let images else { return }
        if case .exporting = timeLapse { return }
        let flag = Flag()
        cancelFlag = flag
        timeLapse = .exporting(0)
        Task {
            let url: URL? = await Task.detached(priority: .userInitiated) { () -> URL? in
                var lastShown = -1
                return images.exportTimeLapse(current, options, fileName, progress: { p in
                    let pct = Int(p * 100)
                    if pct != lastShown {
                        lastShown = pct
                        Task { @MainActor [weak self] in if case .exporting = self?.timeLapse { self?.timeLapse = .exporting(p) } }
                    }
                }, cancelled: { flag.on })
            }.value
            guard let url else {
                timeLapse = flag.on ? .cancelled : .failed
                if !flag.on { AppLog.e("TimeLapse", "Zaman atlamalı kayıt yazılamadı", nil) }
                return
            }
            let size = TimeLapse.size(current.width, current.height, options)
            timeLapse = await images.saveMedia(url, current, format: options.format, width: size.0, height: size.1, target: target, photos: photos).map { .done($0) } ?? .failed
        }
    }

    func cancelTimeLapse() { cancelFlag.on = true }

    func dismissTimeLapse() { if case .exporting = timeLapse { return }; timeLapse = .idle }

    /// Açık sayfada zaman atlamalı kayda girecek bir şey var mı.
    var hasTimeLapseContent: Bool {
        guard let c = store.canvas else { return false }
        return !Layers.content(Layers.visible(c.strokes, c.layers)).isEmpty
    }

    func defaultDocName() -> String { store.canvas.map { ImageExporter.defaultFileName($0.name) } ?? "" }

    var documentLocation: String { images?.pdfLocationLabel ?? ImageExporter.FOLDER }
}
