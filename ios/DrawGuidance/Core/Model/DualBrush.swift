import Foundation

/// v59 K14e 2B çift fırça (Android `DualBrush` ile aynı kural): ikinci bir uç iz boyunca (saçılarak) damgalanır ve ana
/// iz yalnız bu damgaların değdiği yerde görünür. Damga konumları çizgi kimliğinden tohumlanan diziyle bulunur.
struct DualBrush: Codable, Equatable {
    var shape: TipShape = .SPONGE
    var size: Float = 0.5
    var spacing: Float = 0.3
    var scatter: Float = 0.4
    var count = 1
    var sizeJitter: Float = 0.3

    init(shape: TipShape = .SPONGE, size: Float = 0.5, spacing: Float = 0.3, scatter: Float = 0.4, count: Int = 1, sizeJitter: Float = 0.3) {
        self.shape = shape; self.size = size; self.spacing = spacing; self.scatter = scatter; self.count = count; self.sizeJitter = sizeJitter
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: AnyKey.self)
        shape = c.v("shape", TipShape.SPONGE); size = c.v("size", 0.5); spacing = c.v("spacing", 0.3)
        scatter = c.v("scatter", 0.4); count = c.v("count", 1); sizeJitter = c.v("sizeJitter", 0.3)
    }

    func encode(to encoder: Encoder) throws {
        var c = encoder.container(keyedBy: AnyKey.self)
        try c.e(shape, "shape", TipShape.SPONGE); try c.e(size, "size", 0.5); try c.e(spacing, "spacing", 0.3)
        try c.e(scatter, "scatter", 0.4); try c.e(count, "count", 1); try c.e(sizeJitter, "sizeJitter", 0.3)
    }

    func normalized() -> DualBrush {
        DualBrush(shape: shape, size: min(max(size, 0.1), 2), spacing: min(max(spacing, 0.05), 2), scatter: min(max(scatter, 0), 1.5),
                  count: min(max(count, 1), 4), sizeJitter: min(max(sizeJitter, 0), 1))
    }

    struct Stamp: Equatable { var x: Float; var y: Float; var r: Float; var angle: Float }

    static let SHAPES: [TipShape] = [.ROUND, .SQUARE, .SPONGE, .SPLATTER, .CLOUD, .BRISTLE]
    static let MAX_STAMPS = 6000

    static func blobs(_ shape: TipShape) -> [[Float]] {
        switch shape {
        case .SPONGE: return [[0, 0, 0.45], [0.5, 0.1, 0.35], [-0.45, 0.25, 0.3], [0.1, -0.55, 0.32], [-0.3, -0.4, 0.25], [0.35, 0.55, 0.28]]
        case .SPLATTER: return [[0, 0, 0.35], [0.7, 0.2, 0.15], [-0.6, 0.5, 0.12], [0.2, -0.75, 0.14], [-0.5, -0.5, 0.1], [0.55, -0.45, 0.09]]
        case .CLOUD: return [[-0.4, 0.1, 0.55], [0.35, 0.15, 0.6], [0, -0.35, 0.5]]
        case .BRISTLE: return (0..<7).map { i in [-0.9 + Float(i) * 0.3, i % 2 == 0 ? 0.1 : -0.1, 0.12] }
        default: return [[0, 0, 1]]
        }
    }

    /// Kimlikten tohum (FNV-1a 32, UTF-8).
    static func seedOf(_ id: String) -> Int32 {
        var h: UInt32 = 0x811C_9DC5
        for b in id.utf8 { h ^= UInt32(b); h = h &* 0x0100_0193 }
        return Int32(bitPattern: h)
    }

    /// İz boyunca ikinci ucun damgaları (tuval birimi).
    static func stamps(_ points: [StrokePoint], _ sizePx: Float, _ spec: DualBrush, _ seed: Int32) -> [Stamp] {
        if points.isEmpty { return [] }
        let d = spec.normalized()
        var x: UInt32 = seed == 0 ? 0x9E37_79B9 : UInt32(bitPattern: seed)
        func next() -> Float {
            x ^= x << 13; x ^= x >> 17; x ^= x << 5
            return Float(x >> 8) / 16_777_216
        }
        let base = max(1, sizePx)
        let dia = max(1, base * d.size)
        var length: Float = 0
        for i in 1..<max(points.count, 1) where i < points.count { length += hypotf(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y) }
        var step = max(1, dia * d.spacing)
        if (length / step + 1) * Float(d.count) > Float(MAX_STAMPS) { step = length * Float(d.count) / Float(MAX_STAMPS - d.count) }
        var out: [Stamp] = []
        func emit(_ px: Float, _ py: Float, _ nx: Float, _ ny: Float, _ pressure: Float) {
            let p = min(max(pressure, 0.3), 1.5)
            for _ in 0..<d.count {
                let off = (next() * 2 - 1) * d.scatter * base * 0.5
                let along = (next() * 2 - 1) * step * 0.25
                let r = dia * 0.5 * (1 - d.sizeJitter * next()) * p
                let angle = next() * 360
                out.append(Stamp(x: px + nx * off - ny * along, y: py + ny * off + nx * along, r: max(0.5, r), angle: angle))
            }
        }
        if points.count == 1 { emit(points[0].x, points[0].y, 0, 1, points[0].pressure); return out }
        var carry: Float = 0
        for i in 1..<points.count {
            let a = points[i - 1], b = points[i]
            let len = hypotf(b.x - a.x, b.y - a.y)
            if len <= 0 { continue }
            let tx = (b.x - a.x) / len, ty = (b.y - a.y) / len
            var t = carry
            while t <= len {
                let k = t / len
                emit(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k, -ty, tx, a.pressure + (b.pressure - a.pressure) * k)
                t += step
            }
            carry = t - len
        }
        return out
    }

    /// Damganın birim şekil dairelerinin döndürülmüş ve ölçeklenmiş merkezleri ve yarıçapları.
    static func circles(_ stamp: Stamp, _ shape: TipShape) -> [[Float]] {
        let rad = Double(stamp.angle) * .pi / 180
        let c = Float(cos(rad)), s = Float(sin(rad))
        return blobs(shape).map { b in [stamp.x + (b[0] * c - b[1] * s) * stamp.r, stamp.y + (b[0] * s + b[1] * c) * stamp.r, b[2] * stamp.r] }
    }
}
