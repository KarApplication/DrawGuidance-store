import Foundation

/// v63 boya kovası (Android `InkRegionFill`): birden çok çizginin (fırça izleri ve şekil kenarları birlikte) çevirdiği
/// kapalı alanı boyar. Tek şeklin alanı ve tek kapalı çizginin içi (`InkFill`) bulunamazsa kullanılır. Dolgu, alanı
/// çeviren en alttaki çizginin hemen altına kenarsız bir şekil olarak eklenir (kimliği `regionfill-…`); aynı alana yeniden
/// dokununca rengi değişir.
enum InkRegionFill {
    static let PREFIX = "regionfill-"

    static func isFill(_ s: Stroke) -> Bool { s.id.hasPrefix(PREFIX) }

    private static func isWall(_ s: Stroke) -> Bool {
        if s.hidden || isFill(s) || s.id.hasPrefix(InkFill.PREFIX) || s.id.hasPrefix(KidsBrush.PREFIX) { return false }
        if s.text != nil || s.diagram != nil || s.formula != nil { return false }
        switch s.brushType {
        case .ERASER, .IMAGE, .TEXT, .DIAGRAM, .FORMULA, .LASSO_FILL: return false
        default: return s.shape != nil || s.points.count >= 2
        }
    }

    private static func linesOf(_ s: Stroke) -> [RegionFill.Line] {
        guard let spec = s.shape else {
            let w = max(0.3, s.brushType.inkWidth(s.sizePx, strength: s.strength))
            return [RegionFill.Line(s.points.map(\.p), false, w)]
        }
        let style = spec.style
        return ShapeFactory.subPaths(s).compactMap { p in
            if p.label != nil || p.tag == VectorEdit.VNODE || KidsBrush.isPaintLayer(p.tag) || p.tag == "guide" || p.points.count < 2 { return nil }
            let scale = p.widthScale ?? 1
            let width: Float
            if scale > 0 { width = max(0.3, style.strokeWidth * scale) }
            else if p.closed && (p.fillColorHex ?? style.fillColorHex) != nil { width = 0.3 }
            else { return nil }
            return RegionFill.Line(p.points, p.closed, width)
        }
    }

    private static func pointsOf(_ s: Stroke) -> [P] {
        s.shape != nil ? ShapeFactory.subPaths(s).flatMap(\.points) : s.points.map(\.p)
    }

    /// [point] noktasını çeviren kapalı alan ve alanı çeviren çizimler; alan kapalı değilse nil.
    static func regionAt(_ visible: [Stroke], _ point: P) -> (region: [P], around: [Stroke])? {
        let walls = visible.filter(isWall)
        if walls.isEmpty { return nil }
        var lines: [RegionFill.Line] = []
        for s in walls { lines.append(contentsOf: linesOf(s)) }
        guard let minWidth = lines.map(\.width).min() else { return nil }
        guard let region = RegionFill.region(lines, point) ?? RegionFill.region(lines, point, gap: (minWidth * 1.5).coerceIn(1.5, 8)),
              !region.isEmpty else { return nil }
        let xs = region.map(\.x), ys = region.map(\.y)
        let l = xs.min()! - 2, r = xs.max()! + 2, t = ys.min()! - 2, b = ys.max()! + 2
        let around = walls.filter { s in
            let pts = pointsOf(s)
            guard !pts.isEmpty else { return false }
            let px = pts.map(\.x), py = pts.map(\.y)
            return px.max()! >= l && px.min()! <= r && py.max()! >= t && py.min()! <= b
        }
        return (region, around.isEmpty ? walls : around)
    }

    /// [point] noktasını içeren en üstteki boya dolgusu.
    static func fillAt(_ strokes: [Stroke], _ point: P) -> Stroke? {
        strokes.reversed().first { s in
            isFill(s) && !s.hidden && (ShapeFactory.subPaths(s).first.map { AreaSelect.inside($0.points, point) } ?? false)
        }
    }

    private static func area(_ p: [P]) -> Float {
        var a: Float = 0
        for i in p.indices { let j = (i + 1) % p.count; a += p[i].x * p[j].y - p[j].x * p[i].y }
        return abs(a / 2)
    }

    /// Alanı [colorHex] ile boyar (boş renk: dokunulan dolgu kalkar). Değişen liste ya da boyanacak alan yoksa nil.
    static func apply(_ all: [Stroke], visible: [Stroke], locked: Set<String>, _ point: P, _ colorHex: String) -> [Stroke]? {
        let existing = fillAt(visible, point).flatMap { locked.contains($0.id) ? nil : $0 }
        if colorHex.isEmpty {
            guard let e = existing else { return nil }
            return all.filter { $0.id != e.id }
        }
        guard let found = regionAt(visible, point) else { return nil }
        let poly = found.region
        if let e = existing, let old = ShapeFactory.subPaths(e).first?.points, old.count >= 3 {
            let a = area(poly)
            if abs(area(old) - a) <= max(a * 0.08, 4) {
                return all.map { s in
                    guard s.id == e.id, var shape = s.shape else { return s }
                    shape.style.fillColorHex = colorHex
                    shape.style.strokeColorHex = colorHex
                    var c = s; c.colorHex = colorHex; c.shape = shape
                    return c
                }
            }
        }
        let ids = Set(found.around.map(\.id))
        guard let index = all.firstIndex(where: { ids.contains($0.id) }) else { return nil }
        let anchor = all[index]
        if locked.contains(anchor.id) { return nil }
        let style = ShapeStyle(strokeColorHex: colorHex, strokeWidth: 0.5, fillColorHex: colorHex)
        guard var fill = ShapeFactory.fromPaths(InkFill.FREE_PATH, [ShapePath(points: poly + [poly[0]], closed: true)], style: style, graph: nil,
                                                id: PREFIX + UUID().uuidString.lowercased(), order: anchor.order) else { return nil }
        fill.layerId = anchor.layerId
        var out = all
        out.insert(fill, at: index)
        return out
    }
}
