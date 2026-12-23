import Foundation

/// v64 K2 Vektör araçları panelinin tuvalde çalışan araçları (Android `VectorTool`).
enum VectorTool: String, CaseIterable {
    case WIDTH, WARP, TWIRL, PUCKER, BLOAT, SCALLOP, CRYSTALLIZE, WRINKLE, SMOOTH, PATH_ERASER
    case PENCIL, CURVATURE_CIRCLE, POLY_LASSO, ENCLOSE_LASSO

    var reshape: V64VectorTools.Reshape? { V64VectorTools.Reshape(rawValue: rawValue) }
    /// Fırça dairesiyle sürüklenen araç mı (boyut ve güç ayarı var).
    var isBrush: Bool { reshape != nil }

    /// v64 K4b aracın bulunduğu menü: Düzenle › Şekillendir, Çiz, Seç.
    var group: VectorToolGroup {
        if isBrush { return .RESHAPE }
        return self == .PENCIL || self == .CURVATURE_CIRCLE ? .DRAW : .SELECT
    }
}

/// v64 K4b vektör araçlarının menüleri (Android `VectorToolGroup`).
enum VectorToolGroup: String { case RESHAPE, DRAW, SELECT, PATH }

/// v64 K2 vektörel çizimin Düzenle › Vektör araçları (Android `VectorToolsController`): şekillendirme fırçaları, vektör
/// kalem, eğrilik çemberi, çokgen ve içine alan kement, birleştir. Her sürükleme tek geri alma adımıdır.
@MainActor
final class VectorToolsController: ObservableObject {
    private let store: EditorStore
    private let inkColor: () -> String
    private let brushSize: () -> Float
    private let brushType: () -> BrushType
    private let shapeStyle: () -> ShapeStyle
    private let selectInPolygon: ([P]) -> Void
    private let selectEnclosed: ([StrokePoint]) -> Void

    @Published private(set) var panel = false
    @Published private(set) var tool: VectorTool?
    /// v64 K4b alt panelde gösterilen menü grubu.
    @Published private(set) var group: VectorToolGroup = .RESHAPE
    @Published private(set) var radius: Float = 60
    @Published private(set) var strength: Float = 0.5
    @Published private(set) var invert = false
    @Published private(set) var points: [StrokePoint] = []
    @Published private(set) var circlePreview: [Float]?

    init(_ store: EditorStore, inkColor: @escaping () -> String, brushSize: @escaping () -> Float, brushType: @escaping () -> BrushType,
         shapeStyle: @escaping () -> ShapeStyle, selectInPolygon: @escaping ([P]) -> Void, selectEnclosed: @escaping ([StrokePoint]) -> Void) {
        self.store = store; self.inkColor = inkColor; self.brushSize = brushSize; self.brushType = brushType
        self.shapeStyle = shapeStyle; self.selectInPolygon = selectInPolygon; self.selectEnclosed = selectEnclosed
    }

    /// v64 K17 araç açılınca öbür tuval araçlarını kapatmak için.
    var onToolStart: (() -> Void)?

    func openPanel(_ g: VectorToolGroup = .RESHAPE) {
        if tool?.group != g { cancelGesture(); tool = nil }
        group = g; panel = true
    }
    func closePanel() { cancelGesture(); panel = false; tool = nil }

    func select(_ t: VectorTool?, openPanel: Bool = true) {
        cancelGesture()
        tool = tool == t ? nil : t
        if let t = tool { group = t.group; onToolStart?() }
        if tool != nil && openPanel { panel = true }
    }

    func stopTool() { cancelGesture(); tool = nil }
    func setRadius(_ r: Float) { radius = r.coerceIn(5, 400) }
    func setStrength(_ s: Float) { strength = s.coerceIn(0.05, 1) }
    func setInvert(_ v: Bool) { invert = v }

    // MARK: Şekillendirme fırçaları

    private var original: [Stroke]?
    private var prepared: [Stroke] = []
    private var preparedIds: Set<String> = []
    private var working: [Stroke] = []
    private var targets: Set<String> = []

    @discardableResult
    func begin(_ x: Float, _ y: Float) -> Bool {
        guard let t = tool else { return false }
        if let r = t.reshape {
            let strokes = store.strokes
            let ids = V64VectorTools.targets(strokes, store.selection, r, skip: store.lockedIds())
            if ids.isEmpty { return false }
            original = strokes; targets = ids
            prepared = V64VectorTools.prepare(strokes, ids)
            preparedIds = Set(prepared.map(\.id))
            working = prepared
            drag(x, y, 0, 0)
            return true
        }
        switch t {
        case .PENCIL, .ENCLOSE_LASSO: points = [StrokePoint(x, y)]
        case .CURVATURE_CIRCLE: if points.count == 2 { circleDrag(x, y) } else { points.append(StrokePoint(x, y)) }
        default: return false
        }
        return true
    }

    func drag(_ x: Float, _ y: Float, _ dx: Float, _ dy: Float) {
        guard let t = tool else { return }
        if let r = t.reshape {
            guard original != nil else { return }
            working = V64VectorTools.brush(working, targets, r, x, y, dx, dy, radius: radius, strength: strength, invert: invert)
            if t == .PATH_ERASER { targets.formUnion(working.map(\.id).filter { !preparedIds.contains($0) }) }
            store.previewStrokes(working)
            return
        }
        switch t {
        case .PENCIL, .ENCLOSE_LASSO:
            if let last = points.last, hypot(last.x - x, last.y - y) < 1.5 { break }
            points.append(StrokePoint(x, y))
            if t == .PENCIL { previewPencil() }
        case .CURVATURE_CIRCLE: circleDrag(x, y)
        default: break
        }
    }

    func end() {
        guard let t = tool else { return }
        if t.isBrush { finishBrush(); return }
        switch t {
        case .PENCIL: finishPencil()
        case .ENCLOSE_LASSO:
            let poly = points
            points = []
            if poly.count >= 3 { selectEnclosed(poly) }
        case .CURVATURE_CIRCLE: if circlePreview != nil { commitCircle() }
        default: break
        }
    }

    private func finishBrush() {
        guard let orig = original else { return }
        let origById = Dictionary(orig.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        let prepById = Dictionary(prepared.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        // Dokunulmayan elemanlar sıklaştırılmamış özgün hâlleriyle kalır
        let result = working.map { w in prepById[w.id] == w ? (origById[w.id] ?? w) : w }
        let changed = result != orig
        store.endPreview()
        if changed { store.commit(result, useArea: false) }
        original = nil; prepared = []; preparedIds = []; working = []; targets = []
    }

    func cancelGesture() {
        if original != nil { store.endPreview(); original = nil; prepared = []; preparedIds = []; working = []; targets = [] }
        if pencilPreviewing { store.endPreview(); pencilPreviewing = false; pencilBase = nil }
        points = []; circlePreview = nil
    }

    // MARK: Dokunma

    @discardableResult
    func tap(_ x: Float, _ y: Float, tolerance: Float) -> Bool {
        switch tool {
        case .CURVATURE_CIRCLE?:
            let pts = points + [StrokePoint(x, y)]
            if pts.count < 3 { points = pts; return true }
            points = Array(pts.prefix(2))
            circleDrag(x, y)
            commitCircle()
            return true
        case .POLY_LASSO?:
            if V64VectorTools.closesPolygon(points, x, y, tolerance) { closePolygon() } else { points.append(StrokePoint(x, y)) }
            return true
        default: return false
        }
    }

    func closePolygon() {
        let pts = points
        points = []
        if pts.count >= 3 { selectInPolygon(pts.map { P($0.x, $0.y) }) }
    }

    func undoPoint() { if !points.isEmpty { points.removeLast() }; circlePreview = nil }

    private func circleDrag(_ x: Float, _ y: Float) {
        guard points.count >= 2 else { return }
        circlePreview = V64VectorTools.circleThrough(points[0].x, points[0].y, points[1].x, points[1].y, x, y)
    }

    private func commitCircle() {
        let c = circlePreview
        circlePreview = nil
        points = []
        guard let c, let current = store.canvas else { return }
        guard let stroke = ShapeFactory.build(ShapeKind.CIRCLE.rawValue, P(c[0] - c[2], c[1] - c[2]), P(c[0] + c[2], c[1] + c[2]),
                                              style: shapeStyle(), id: UUID().uuidString.lowercased(), order: current.strokes.count) else { return }
        store.commit(current.strokes + [stroke])
        store.select([stroke.id])
    }

    // MARK: Vektör kalem

    private var pencilPreviewing = false
    private var pencilBase: [Stroke]?
    private var pencilId = UUID().uuidString.lowercased()

    private func pencilBrush() -> BrushType {
        let t = brushType()
        return t.isRaster || t == .ERASER || t.isQuad ? .FINELINER : t
    }

    private func pencilStroke(_ base: [Stroke], _ pts: [StrokePoint], _ id: String) -> ([Stroke], String) {
        let path = V64VectorTools.pencilPath(pts, 1.2)
        if let from = pts.first,
           let cont = V64VectorTools.continueFrom(base, from.x, from.y, max(8, brushSize()), candidates: store.selection.isEmpty ? nil : store.selection) {
            let (sid, atEnd) = cont
            // Açık bir yolun ucundan başlandı: yol uzatılır
            return (base.map { s in
                guard s.id == sid else { return s }
                var o = s
                o.points = atEnd ? s.points + path.dropFirst() : path.reversed() + s.points.dropFirst()
                return o
            }, sid)
        }
        let stroke = Stroke(id: id, points: path, colorHex: inkColor(), brushType: pencilBrush(), sizePx: brushSize(), opacity: 1, order: base.count)
        return (base + [stroke], id)
    }

    private func previewPencil() {
        guard points.count >= 2 else { return }
        let base: [Stroke]
        if let b = pencilBase { base = b } else { base = store.strokes; pencilBase = base; pencilId = UUID().uuidString.lowercased() }
        store.previewStrokes(pencilStroke(base, points, pencilId).0)
        pencilPreviewing = true
    }

    private func finishPencil() {
        let pts = points
        let base = pencilBase
        if pencilPreviewing { store.endPreview() }
        pencilPreviewing = false; pencilBase = nil
        points = []
        guard let base, pts.count >= 2 else { return }
        let (result, id) = pencilStroke(base, pts, pencilId)
        store.commit(result)
        store.select([id])
    }

    // MARK: Birleştir

    @discardableResult
    func join() -> Bool {
        guard let current = store.canvas,
              let result = V64VectorTools.join(current.strokes, store.selection.subtracting(store.lockedIds())) else { return false }
        store.commit(result, useArea: false)
        let ids = Set(result.map(\.id))
        store.select(store.selection.filter { ids.contains($0) })
        return true
    }
}
