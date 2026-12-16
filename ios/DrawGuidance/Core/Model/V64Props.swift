import Foundation

/// v64 K3 Özellikler › Dönüştür (Android `V64Props.kt` ile aynı): sayıyla konum ve boyut, döndürme.
enum V64Props {
    static func box(_ strokes: [Stroke], _ ids: Set<String>) -> [Float]? { V56Vector.pointBounds(strokes.filter { ids.contains($0.id) && !$0.hidden }) }

    static func setBox(_ strokes: [Stroke], _ ids: Set<String>, _ x: Float, _ y: Float, _ w: Float, _ h: Float) -> [Stroke]? {
        guard let b = box(strokes, ids) else { return nil }
        let bw = b[2] - b[0], bh = b[3] - b[1]
        let sx = bw < 1e-3 ? 1 : max(w, 1) / bw
        let sy = bh < 1e-3 ? 1 : max(h, 1) / bh
        if abs(sx - 1) < 1e-4 && abs(sy - 1) < 1e-4 && abs(x - b[0]) < 1e-3 && abs(y - b[1]) < 1e-3 { return nil }
        let m = CloneLink(source: "", a: sx, b: 0, c: 0, d: sy, tx: x - b[0] * sx, ty: y - b[1] * sy)
        return strokes.map { ids.contains($0.id) && !$0.hidden ? V56Vector.apply($0, m) : $0 }
    }

    static func rotate(_ strokes: [Stroke], _ ids: Set<String>, _ deg: Float) -> [Stroke]? {
        guard let b = box(strokes, ids), abs(deg) >= 1e-3 else { return nil }
        let m = V56Vector.about((b[0] + b[2]) / 2, (b[1] + b[3]) / 2, deg, 1, 0, 0)
        return strokes.map { ids.contains($0.id) && !$0.hidden ? V56Vector.apply($0, m) : $0 }
    }
}
