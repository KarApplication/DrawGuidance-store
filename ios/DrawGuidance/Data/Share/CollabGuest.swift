import Foundation

/// v59 K23 ortak yayında izleyenin durumu (Android `CollabGuest` ile aynı): düzenleyicinin değişiklikleri sayfa sayfa
/// farka çevrilir ve bekletilir; yayıncıdan gelen hal üstüne bekleyenler eklenir; geçmişe uygulanacak fark izleyenin
/// kendi gönderdikleri çıkarılarak bulunur; onay gelince bekleyenden çıkar.
final class CollabGuest {
    private(set) var host: CanvasUi?
    private(set) var shown: CanvasUi?
    private var pending: [CollabSync.Edit] = []
    private var own: [String: Stroke?] = [:]
    private let newId: () -> String

    init(newId: @escaping () -> String = { UUID().uuidString.lowercased() }) { self.newId = newId }

    var pendingEdits: [CollabSync.Edit] { pending }

    struct Remote {
        let shown: CanvasUi
        let forHistory: [Int: LiveDiff.Diff]
        let structural: Bool
    }

    static func structural(_ a: CanvasUi, _ b: CanvasUi) -> Bool {
        a.pages.count != b.pages.count || a.layers != b.layers || a.width != b.width || a.height != b.height
    }

    func start(_ hostCanvas: CanvasUi, editor: CanvasUi? = nil) {
        host = hostCanvas
        shown = editor ?? hostCanvas
    }

    func reset() { host = nil; shown = nil; pending = []; own = [:] }

    func local(_ editor: CanvasUi) -> [CollabSync.Edit] {
        guard let before = shown else { return [] }
        if Self.structural(before, editor) { shown = editor; return [] }
        var out: [CollabSync.Edit] = []
        for i in editor.pages.indices where before.pages[i] != editor.pages[i] {
            var d = LiveDiff.diff(before.pages[i], editor.pages[i])
            d.order = nil
            if d.upserts.isEmpty && d.removed.isEmpty { continue }
            let e = CollabSync.Edit(id: newId(), page: i, diff: d)
            out.append(e)
            pending.append(e)
            CollabSync.remember(&own, d)
        }
        shown = editor
        return out
    }

    func remote(_ frame: CanvasUi, editor: CanvasUi? = nil) -> Remote {
        let ed = editor ?? shown
        let prev = host
        let keepPage = ed?.currentPage ?? frame.currentPage
        var structural = prev == nil || ed == nil
        if let prev, Self.structural(prev, frame) { structural = true }
        if let ed, Self.structural(ed, frame) { structural = true }
        let pages = frame.pages.indices.map { CollabSync.rebase(frame.pages[$0], pending: pending, page: $0) }
        var hist: [Int: LiveDiff.Diff] = [:]
        if !structural, let prev {
            for i in frame.pages.indices where prev.pages[i] != frame.pages[i] {
                hist[i] = CollabSync.remoteOnly(LiveDiff.diff(prev.pages[i], frame.pages[i]), own: own)
            }
        }
        var newShown = frame
        newShown.pages = pages
        newShown.currentPage = max(0, min(keepPage, pages.count - 1))
        host = frame
        shown = newShown
        return Remote(shown: newShown, forHistory: hist, structural: structural)
    }

    func ack(_ ids: [String], accepted: Bool) -> Remote? {
        let set = Set(ids)
        let dropped = pending.filter { set.contains($0.id) }
        pending.removeAll { set.contains($0.id) }
        guard !accepted, !dropped.isEmpty, let h = host, let cur = shown else { return nil }
        var newShown = cur
        newShown.pages = h.pages.indices.map { CollabSync.rebase(h.pages[$0], pending: pending, page: $0) }
        shown = newShown
        return Remote(shown: newShown, forHistory: [:], structural: Self.structural(cur, newShown))
    }
}
