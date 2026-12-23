import Foundation
import SwiftUI

/// v64 K4c sanatsal çizimin Krita gibi çalışan kuralları (Android `V64Krita`). Eşdeğer tablosu `belgeler/v64-k4c-krita.md`.
enum V64Krita {
    static let toolShapes: Set<String> = [ShapeKind.LINE.rawValue, ShapeKind.ELLIPSE.rawValue, ShapeKind.RECTANGLE.rawValue,
                                          ShapeKind.HEXAGON.rawValue, InkFill.FREE_PATH]

    static func applies(_ kind: CanvasKind?) -> Bool { kind == .SIMPLE_ART }

    static func isVectorLayer(_ layers: [Layer], _ id: String?) -> Bool { layers.first { $0.id == id }?.vector == true }

    static func densify(_ points: [P], step: Float = 4) -> [P] {
        guard points.count >= 2 else { return points }
        var out: [P] = [points[0]]
        for i in 1..<points.count {
            let a = points[i - 1], b = points[i]
            let d = hypotf(b.x - a.x, b.y - a.y)
            let n = max(1, Int(d / step))
            for k in 1...n { let t = Float(k) / Float(n); out.append(P(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)) }
        }
        return out
    }

    /// Şekli boya katmanı için fırça izlerine çevirir (Android `rasterize`).
    static func rasterize(_ shape: Stroke, brush: BrushType, sizePx: Float, opacity: Float) -> [Stroke] {
        guard let spec = shape.shape else { return [shape] }
        let color = spec.style.strokeColorHex
        let usable: BrushType = (brush == .ERASER || brush.isQuad) ? .PENCIL : brush
        var out: [Stroke] = []
        for (i, p) in ShapeFactory.subPaths(shape).enumerated() where p.points.count >= 2 {
            let pts = densify(p.closed ? p.points + [p.points[0]] : p.points)
            let id = i == 0 ? shape.id : "\(shape.id)-\(i)"
            let ink = Stroke(id: id, points: pts.map { StrokePoint($0.x, $0.y) }, colorHex: color, brushType: usable, sizePx: sizePx,
                             opacity: opacity, order: shape.order, groupId: shape.groupId, layerId: shape.layerId)
            if p.closed, let fill = spec.style.fillColorHex, var f = InkFill.fill(ink, fill) {
                let g = shape.groupId ?? shape.id
                f.groupId = g; f.layerId = shape.layerId
                var i2 = ink; i2.groupId = g
                out.append(f); out.append(i2)
            } else {
                out.append(ink)
            }
        }
        return out.isEmpty ? [shape] : out
    }

    static func ellipse(_ a: P, _ b: P, n: Int = 48) -> [P] {
        let cx = (a.x + b.x) / 2, cy = (a.y + b.y) / 2, rx = abs(b.x - a.x) / 2, ry = abs(b.y - a.y) / 2
        return (0..<n).map { i in let t = 2 * Float.pi * Float(i) / Float(n); return P(cx + rx * cos(t), cy + ry * sin(t)) }
    }

    static func insideEllipse(_ a: P, _ b: P, _ p: P) -> Bool {
        let rx = abs(b.x - a.x) / 2, ry = abs(b.y - a.y) / 2
        if rx < 0.5 || ry < 0.5 { return false }
        let dx = (p.x - (a.x + b.x) / 2) / rx, dy = (p.y - (a.y + b.y) / 2) / ry
        return dx * dx + dy * dy <= 1
    }

    static func magnetic(_ path: [P], _ strokes: [Stroke], radius: Float) -> [P] {
        let anchors = strokes.filter { !$0.hidden }.flatMap { $0.points.map { P($0.x, $0.y) } }
        if anchors.isEmpty { return path }
        return path.map { p in
            var best = p, bd = radius * radius
            for a in anchors { let d = (a.x - p.x) * (a.x - p.x) + (a.y - p.y) * (a.y - p.y); if d < bd { bd = d; best = a } }
            return best
        }
    }

    static func measure(_ a: P, _ b: P) -> (Float, Float) {
        let len = hypotf(b.x - a.x, b.y - a.y)
        var ang = atan2f(a.y - b.y, b.x - a.x) * 180 / .pi
        if ang < 0 { ang += 360 }
        return (len, ang)
    }

    static func colorDistance(_ a: String?, _ b: String?) -> Float {
        guard let x = a.flatMap(ArgbColor.parse), let y = b.flatMap(ArgbColor.parse) else { return 1 }
        func c(_ v: UInt32, _ s: UInt32) -> Float { Float((v >> s) & 0xFF) }
        let d = sqrtf(powf(c(x, 16) - c(y, 16), 2) + powf(c(x, 8) - c(y, 8), 2) + powf(c(x, 0) - c(y, 0), 2))
        return d / 441.7
    }

    static func contiguous(_ strokes: [Stroke], _ startId: String, gap: Float, tolerance: Float, locked: Set<String> = []) -> Set<String> {
        let live = strokes.filter { !$0.hidden && !locked.contains($0.id) && $0.brushType != .ERASER }
        guard let start = live.first(where: { $0.id == startId }) else { return [] }
        var boxes: [String: FRect] = [:]
        for s in live { boxes[s.id] = (ElementOps.bounds(s) ?? FRect(0, 0, 0, 0)).inflate(gap) }
        let color = ElementOps.fillColorOf(start) ?? start.colorHex
        var out: Set<String> = [start.id]
        var queue = [start]
        while !queue.isEmpty {
            let cur = queue.removeFirst()
            guard let box = boxes[cur.id] else { continue }
            for s in live where !out.contains(s.id) {
                guard let b = boxes[s.id], box.overlaps(b) else { continue }
                if colorDistance(color, ElementOps.fillColorOf(s) ?? s.colorHex) > tolerance { continue }
                out.insert(s.id); queue.append(s)
            }
        }
        return out
    }
}

extension EditorViewModel {
    func activeLayerIsVector() -> Bool { V64Krita.isVectorLayer(store.canvas?.layers ?? [], store.activeLayer) }
    @discardableResult func addVectorLayer() -> String { layers.addVector() }
    func setLayerVector(_ id: String, _ vector: Bool) { layers.setVector(id, vector) }

    func kritaNewStroke(_ s: Stroke) -> [Stroke]? {
        guard V64Krita.applies(store.canvas?.kind) else { return nil }
        if colorize && s.shape == nil && s.text == nil && s.brushType != .ERASER && s.brushType != .IMAGE { colorizeIds.append(s.id) }
        if referencePending && s.brushType == .IMAGE {
            referencePending = false
            var r = s; r.layerId = layers.referenceLayer(I18n.tr("Referans"))
            return [r]
        }
        let ls = store.canvas?.layers ?? []
        if activeLayerIsVector() || V64Krita.isVectorLayer(ls, s.layerId) { return nil }
        let b = brush.settings
        if vectorTools.tool == .PENCIL && s.shape == nil && s.brushType != b.brushType && b.brushType != .ERASER {
            var r = s; r.brushType = b.brushType; r.sizePx = b.sizePx; r.opacity = b.opacity
            return [r]
        }
        guard let spec = s.shape, kritaTool, V64Krita.toolShapes.contains(spec.kind) else { return nil }
        return V64Krita.rasterize(s, brush: b.brushType, sizePx: b.sizePx, opacity: b.opacity)
    }

    func toggleColorize() {
        if !colorize { exclusiveTool(.COLORIZE) }
        colorize.toggle()
        if colorize { colorizeIds = []; if mode != .DRAW { setMode(.DRAW) } }
    }

    @discardableResult
    func applyColorize() -> Int {
        guard let c = store.canvas else { return 0 }
        let ids = Set(colorizeIds)
        let hints = c.strokes.filter { ids.contains($0.id) && !$0.points.isEmpty }
        colorizeIds = []; colorize = false
        if hints.isEmpty { return 0 }
        store.commit(c.strokes.filter { !ids.contains($0.id) })
        let locked = store.lockedIds()
        let before = shapes.regionColor
        var painted = 0
        for h in hints {
            shapes.setRegionColor(h.colorHex.uppercased())
            if shapes.paintAt(P(h.points[0].x, h.points[0].y), locked: locked) { painted += 1 }
        }
        shapes.setRegionColor(before)
        store.select([])
        return painted
    }

    @discardableResult
    func makeReference() -> Bool {
        guard let c = store.canvas else { return false }
        guard let image = c.strokes.first(where: { store.selection.contains($0.id) && $0.brushType == .IMAGE }) else { referencePending = true; return false }
        let layer = layers.referenceLayer(I18n.tr("Referans"))
        guard let now = store.canvas else { return false }
        store.commit(now.strokes.map { s in var n = s; if s.id == image.id { n.layerId = layer }; return n })
        store.select([])
        return true
    }

    /// Seçili resim referans olur; resim seçili değilse sıradaki eklenen resim (Ekle › Resim) referans katmanına konur.
    func requestReference() {
        if !makeReference() { referencePick += 1; emit(.message(I18n.tr("Bir resim ekleyin; referans katmanına konur."))) }
    }

    /// v64 K16 referans katmanı (kilitli, "Referans" adlı); yoksa nil.
    func referenceLayerId() -> String? {
        let name = I18n.tr("Referans")
        return store.canvas?.layers.first { $0.locked && $0.name == name }?.id
    }

    /// v64 K16 referans görselini gizler ya da gösterir.
    func toggleReferenceVisible() { if let id = referenceLayerId() { layers.toggleVisible(id) } }

    /// v64 K16 referans görselini katmanıyla birlikte kaldırır.
    func removeReference() { if let id = referenceLayerId() { layers.remove(id) } }

    func kritaGesture(_ pick: CanvasPick, _ points: [P], tolerance: Float = 8) {
        guard let c = store.canvas, let first = points.first, let last = points.last else { return }
        switch pick {
        case .ELLIPSE_SELECT:
            if abs(last.x - first.x) < 2 || abs(last.y - first.y) < 2 { return }
            store.lastArea = V64Krita.ellipse(first, last).map { StrokePoint($0.x, $0.y) }
            if selection.selectInArea(add: false, { V64Krita.insideEllipse(first, last, $0) }) > 0 { startAction(.SCALE) }
        case .MAGNETIC_SELECT:
            lassoSelect(V64Krita.magnetic(points, store.visibleStrokes(), radius: 18))
        case .SMART_PATCH:
            smartPatch(points)
        case .MEASURE:
            lastMeasure = (first, last)
            let (len, ang) = V64Krita.measure(first, last)
            emit(.message(I18n.trf("Uzunluk {0} px · Açı {1}°", Int(len), Int(ang))))
        case .CONTIGUOUS_SELECT:
            guard let hit = ElementOps.hitTest(store.currentIndex(), first, tolerance: tolerance, skip: store.lockedIds()) else { store.select([]); return }
            var ids: Set<String> = []
            for id in hit.strokeIds { ids.formUnion(V64Krita.contiguous(c.strokes, id, gap: tolerance, tolerance: wandTolerance, locked: store.lockedIds())) }
            store.select(ids)
        case .SIMILAR_SELECT:
            wandCriterion = .COLOR
            magicWand(first, tolerance: tolerance)
        default:
            break
        }
    }

    /// Akıllı yama: alanın içinde kalan fırça izleri kalkar, alan kenar renklerinin ortalamasıyla doldurulur.
    func smartPatch(_ points: [P]) {
        guard let c = store.canvas, AreaSelect.usable(points, minSize: 4) else { return }
        var rs = 0, gs = 0, bs = 0, n = 0
        for i in 0..<24 {
            let p = points[min(points.count - 1, i * points.count / 24)]
            if let h = ColorSampler.sample(c, p.x, p.y), let v = ArgbColor.parse(h) {
                rs += Int((v >> 16) & 0xFF); gs += Int((v >> 8) & 0xFF); bs += Int(v & 0xFF); n += 1
            }
        }
        let avg = n > 0 ? String(format: "#%02X%02X%02X", rs / n, gs / n, bs / n) : c.pagePaperHex
        let locked = store.lockedIds()
        let inside = Set(c.strokes.filter { s in
            !locked.contains(s.id) && !s.hidden && s.shape == nil && s.text == nil && s.brushType != .IMAGE && !s.points.isEmpty &&
                s.points.allSatisfy { AreaSelect.inside(points, P($0.x, $0.y)) }
        }.map(\.id))
        if !inside.isEmpty { store.commit(c.strokes.filter { !inside.contains($0.id) }, coalesce: "v64-patch") }
        _ = selection.lassoFill(points.map { StrokePoint($0.x, $0.y) }, colorHex: avg, opacity: 1)
    }
}

/// v64 K4c Seç satırındaki Krita seçimleri (sanatsal çizim).
struct V64KritaSelectTools: View {
    @ObservedObject var vm: EditorViewModel
    var body: some View {
        if V64Krita.applies(vm.store.canvas?.kind) {
            item(.ELLIPSE_SELECT, "circle.dashed", "v64_kr_select_ellipse")
            ChromeButton(icon: "pentagon", label: L("v64_kr_select_polygon"), selected: vm.vectorTools.tool == .POLY_LASSO, id: "v64_kr_select_polygon") {
                vm.selectVectorTool(.POLY_LASSO)
            }
            item(.MAGNETIC_SELECT, "point.topleft.down.curvedto.point.bottomright.up", "v64_kr_select_magnetic")
            item(.CONTIGUOUS_SELECT, "wand.and.rays", "v64_kr_select_contiguous")
            item(.SIMILAR_SELECT, "circle.lefthalf.filled", "v64_kr_select_similar")
        }
    }
    private func item(_ p: CanvasPick, _ icon: String, _ key: String) -> some View {
        ChromeButton(icon: icon, label: L(key), selected: vm.canvasPick == p, id: key) { vm.toggleCanvasPick(p) }
    }
}

/// v64 K4c Çiz satırındaki Krita araçları (sanatsal çizim).
struct V64KritaDrawTools: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    var body: some View {
        if V64Krita.applies(store.canvas?.kind) {
            let vector = vm.activeLayerIsVector()
            ChromeButton(icon: vector ? "point.3.connected.trianglepath.dotted" : "paintbrush", label: L(vector ? "v64_layer_kind_vector" : "v64_layer_kind_paint"),
                         selected: vector, id: "v64_kr_layer_kind") { vm.setLayerVector(store.activeLayer, !vector) }
            ChromeButton(icon: "paintpalette", label: L("v64_kr_colorize"), selected: vm.colorize, id: "v64_kr_colorize") { vm.toggleColorize() }
            if vm.colorize {
                ChromeButton(icon: "checkmark", label: L("v64_kr_colorize_apply"), id: "v64_kr_colorize_apply") { vm.applyColorize() }
            }
            ChromeButton(icon: "bandage", label: L("v64_kr_smart_patch"), selected: vm.canvasPick == .SMART_PATCH, id: "v64_kr_smart_patch") { vm.toggleCanvasPick(.SMART_PATCH) }
            ChromeButton(icon: "ruler", label: L("v64_kr_measure"), selected: vm.canvasPick == .MEASURE, id: "v64_kr_measure") { vm.toggleCanvasPick(.MEASURE) }
            ChromeButton(icon: "photo", label: L("v64_kr_reference"), id: "v64_kr_reference") { vm.requestReference() }
            // v64 K16 referans görselini gizle/göster ve kaldır
            if let rid = vm.referenceLayerId(), let ref = store.canvas?.layers.first(where: { $0.id == rid }) {
                ChromeButton(icon: ref.visible ? "eye.slash" : "eye", label: L(ref.visible ? "v64_kr_reference_hide" : "v64_kr_reference_show"),
                             selected: !ref.visible, id: "v64_kr_reference_toggle") { vm.toggleReferenceVisible() }
                ChromeButton(icon: "trash", label: L("v64_kr_reference_remove"), id: "v64_kr_reference_remove") { vm.removeReference() }
            }
        }
    }
}
