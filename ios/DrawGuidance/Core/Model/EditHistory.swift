import Foundation

/// Belgenin geri alınabilir durumu.
struct DocumentState: Equatable {
    var pages: [[Stroke]]
    var width: Int
    var height: Int
    var background: String
    var page: Int
    var layers: [Layer] = [Layer.Default]
    var pageBackgrounds: [PageBackground?] = []
    var sharedBackground: BackgroundSpec? = nil
    var sharedBackgroundFull = false
    /// v64 K23 ders kapsamı (yalnız bu ayarın değiştiği adımda; nil: bu adımda değişmedi).
    var basicLessons: Bool? = nil
}

/// Geri al / yinele geçmişi; aynı anahtarla kısa aralıklarla gelen değişiklikler birleşir.
final class EditHistory<S> {
    private final class Entry {
        let before: S
        var after: S
        let key: String?
        var at: Int64
        init(before: S, after: S, key: String?, at: Int64) { self.before = before; self.after = after; self.key = key; self.at = at }
    }

    private let maxSize: Int
    private let coalesceWindowMs: Int64
    private var undoStack: [Entry] = []
    private var redoStack: [Entry] = []
    private var coalescing = true

    init(maxSize: Int = 100, coalesceWindowMs: Int64 = 2_500) {
        self.maxSize = maxSize
        self.coalesceWindowMs = coalesceWindowMs
    }

    var canUndo: Bool { !undoStack.isEmpty }
    var canRedo: Bool { !redoStack.isEmpty }
    var undoSize: Int { undoStack.count }
    var redoSize: Int { redoStack.count }

    func record(before: S, after: S, key: String? = nil, now: Int64 = 0) {
        redoStack.removeAll()
        if coalescing, let key, let top = undoStack.last, top.key == key, now - top.at <= coalesceWindowMs {
            top.after = after
            top.at = now
        } else {
            undoStack.append(Entry(before: before, after: after, key: key, at: now))
            while undoStack.count > maxSize { undoStack.removeFirst() }
        }
        coalescing = true
    }

    func undo() -> S? {
        guard let entry = undoStack.popLast() else { return nil }
        redoStack.append(entry)
        coalescing = false
        return entry.before
    }

    func redo() -> S? {
        guard let entry = redoStack.popLast() else { return nil }
        undoStack.append(entry)
        coalescing = false
        return entry.after
    }

    func breakCoalescing() { coalescing = false }

    /// v59 K23 ortak yayında karşıdan gelen değişiklik geçmişteki her duruma uygulanır (Android `transform`).
    func transform(_ f: (S) -> S) {
        undoStack = undoStack.map { Entry(before: f($0.before), after: f($0.after), key: $0.key, at: $0.at) }
        redoStack = redoStack.map { Entry(before: f($0.before), after: f($0.after), key: $0.key, at: $0.at) }
    }

    func clear() {
        undoStack.removeAll()
        redoStack.removeAll()
    }
}
