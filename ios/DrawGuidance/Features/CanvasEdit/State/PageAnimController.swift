import Foundation

/// v64 K13 (fen planı F7) sayfayı canlandırmalarıyla GIF/MP4 kaydetme (Android `PageAnimController`): şekil listesi, ayarlar,
/// tahmini boyut ve ilerleme.
@MainActor
final class PageAnimController: ObservableObject {
    /// "Canlandırmalar eklensin mi?"
    enum Choice: String { case ALL, NONE, PICK }

    enum State: Equatable { case idle, exporting(Float), done(PageAnimExport.Result, [SavedImage]), failed, cancelled }

    /// Arka plandaki işin okuduğu vazgeçme bayrağı.
    private final class Flag: @unchecked Sendable { var on = false }

    private let store: EditorStore
    private let images: ImagesRepository?
    private let prefs: EditorPrefsStore
    private let params: ParamShapeController

    init(_ store: EditorStore, images: ImagesRepository?, prefs: EditorPrefsStore, params: ParamShapeController) {
        self.store = store; self.images = images; self.prefs = prefs; self.params = params
    }

    @Published private(set) var options = PageAnimExport.Options()
    /// Sayfa sırası → canlandırılabilir şekiller.
    @Published private(set) var items: [Int: [PageAnim.Item]] = [:]
    @Published private(set) var choice: Choice = .ALL
    /// Soru gösterilsin mi ("bir daha sorma" ile kapanır).
    @Published private(set) var asks = true
    @Published private(set) var allPages = false
    @Published private(set) var selectionOnly = false
    @Published private(set) var hasSelection = false
    @Published private(set) var estimate: PageAnimExport.Estimate?
    @Published private(set) var state: State = .idle
    private var guess: Task<Void, Never>?
    private var guessFlag = Flag(), cancelFlag = Flag()

    /// Bu kayda giren sayfalardaki şekiller.
    var listed: [PageAnim.Item] { allPages ? items.keys.sorted().flatMap { items[$0]! } : items[store.canvas?.currentPage ?? 0] ?? [] }
    /// Kayıtta hareket var mı.
    var moves: Bool { choice != .NONE && listed.contains { choice == .ALL || $0.include } }

    private func pages(_ c: CanvasUi) -> [[Stroke]] { c.pages.isEmpty ? [c.strokes] : c.pages }
    private func fresh(_ s: Stroke) -> PageAnim.Item? {
        guard let spec = s.shape, let m = ShapeFactory.paramModel(spec.kind) else { return nil }
        return PageAnim.item(s.id, m, spec.params ?? [:])
    }

    /// Tuvalde canlandırılabilir bir ders şekli var mı.
    func available() -> Bool { store.canvas.map { c in pages(c).contains { $0.contains { fresh($0) != nil } } } ?? false }

    /// Sekme açılınca: şekiller yeniden okunur, daha önceki ayarlar korunur.
    func refresh() {
        params.closePanel()
        guard let c = store.canvas else { return }
        let old = Dictionary(items.values.flatMap { $0 }.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        var next: [Int: [PageAnim.Item]] = [:]
        for (i, p) in pages(c).enumerated() {
            let l = Layers.visible(p, c.layers).compactMap { s -> PageAnim.Item? in
                guard var f = fresh(s) else { return nil }
                if let was = old[s.id], was.raw == f.raw { return was }
                if let a = params.lastAnim[s.id] { f.speed = Double(a.speed); f.loop = a.loop; f.trace = a.trace; f.sweep = a.sweep ?? f.sweep }
                return f
            }
            if !l.isEmpty { next[i] = l }
        }
        items = next
        hasSelection = !store.selection.isEmpty
        selectionOnly = selectionOnly && hasSelection
        choice = Choice(rawValue: prefs.pageAnimChoice) ?? .ALL
        asks = prefs.pageAnimAsk
        measure()
    }

    func set(_ change: (inout PageAnimExport.Options) -> Void) { change(&options); measure() }
    /// Biçim değişince kenar o biçimin seçeneklerine uyar.
    func format(_ f: TimeLapse.Format) { set { $0.format = f; $0.side = f == .GIF ? 480 : 720; $0.fps = f == .GIF ? 15 : 24 } }
    func choose(_ c: Choice) { prefs.pageAnimChoice = c.rawValue; choice = c; measure() }
    func ask(_ on: Bool) { prefs.pageAnimAsk = on; asks = on }
    func setAllPages(_ on: Bool) { allPages = on; if on { selectionOnly = false }; measure() }
    func setSelectionOnly(_ on: Bool) { selectionOnly = on && hasSelection; if on { allPages = false }; measure() }
    func item(_ id: String, _ change: (inout PageAnim.Item) -> Void) {
        for (k, l) in items { if let i = l.firstIndex(where: { $0.id == id }) { change(&items[k]![i]) } }
        measure()
    }

    /// Şimdiki ayarlarla yazılacak kayıt.
    func request(_ fileName: String = "") -> PageAnimExport.Options? {
        guard let c = store.canvas else { return nil }
        var o = options
        o.pages = allPages ? Array(0..<max(c.pageCount, 1)) : [c.currentPage]
        o.crop = nil
        if selectionOnly, let b = ElementOps.selectionBounds(c.strokes, store.selection) {
            let m: Float = 16, r = FRect(max(b.left - m, 0), max(b.top - m, 0), min(b.right + m, Float(c.width)), min(b.bottom + m, Float(c.height)))
            if r.right - r.left > 8 && r.bottom - r.top > 8 { o.crop = r }
        }
        o.items = choice == .NONE ? [:] : items.mapValues { l in l.map { i in var n = i; if choice == .ALL { n.include = true }; return n } }
        o.fileName = fileName
        return o
    }

    private func measure() {
        guess?.cancel(); guessFlag.on = true
        estimate = nil
        guard moves, let c = store.canvas, let o = request(), let images else { return }
        let flag = Flag()
        guessFlag = flag
        guess = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 350_000_000)
            if Task.isCancelled { return }
            let e = await Task.detached(priority: .utility) { images.estimatePageAnim(c, o, cancelled: { flag.on }) }.value
            if !Task.isCancelled && !flag.on { self?.estimate = e }
        }
    }

    func export(_ fileName: String, target: SaveTarget = .defaultLocation, photos: Bool = false) {
        guard let c = store.canvas, let o = request(fileName), let images else { return }
        if case .exporting = state { return }
        guess?.cancel(); guessFlag.on = true
        let flag = Flag()
        cancelFlag = flag
        state = .exporting(0)
        Task {
            let r: PageAnimExport.Result? = await Task.detached(priority: .userInitiated) { () -> PageAnimExport.Result? in
                var shown = -1
                return images.exportPageAnim(c, o, progress: { p in
                    let pct = Int(p * 100)
                    if pct != shown { shown = pct; Task { @MainActor [weak self] in if case .exporting = self?.state { self?.state = .exporting(p) } } }
                }, cancelled: { flag.on })
            }.value
            guard let r else {
                state = flag.on ? .cancelled : .failed
                if !flag.on { AppLog.e("PageAnim", "Sayfa canlandırması yazılamadı", nil) }
                return
            }
            var saved: [SavedImage] = []
            for (i, url) in r.files.enumerated() {
                let title = r.files.count > 1 ? "\(c.name) (\(i + 1))" : nil
                guard let s = await images.saveMedia(url, c, title: title, format: o.format, width: r.width, height: r.height, target: target, photos: photos) else { state = .failed; return }
                saved.append(s)
            }
            state = .done(r, saved)
        }
    }

    func cancelExport() { cancelFlag.on = true }
    func dismiss() { if case .exporting = state { return }; state = .idle }
}
