import Foundation

/// v59 madde 3 ve 7: fırça listelerinde fırçanın ucunu temsil eden küçük, saydam zeminli simge (Kotlin `TipGlyph.kt` ile
/// aynı ilkeller ve aynı sıra; rastgelelik sabit tohumlu olduğundan simge iki platformda aynıdır).
enum TipKind: Int, CaseIterable {
    case ROUND, SQUARE, FLAT, CHISEL, NIB, BRISTLE, SPONGE, SPLATTER, SPRAY, CLOUD, STAR, HEART, LEAF, GRID, HATCH, ZIGZAG, LINES, DRIP, SPARK
}

struct TipGlyph: Equatable {
    var kind: TipKind
    var hardness: Float = 1
    var angle: Float = 0
    var aspect: Float = 1
    var grain: Float = 0
    var wetEdge = false
    var metallic = false
    var size: Float = 0.85
    var alpha: Float = 0.9
}

/// Simgenin çizim ilkeleri (birim kare, y aşağı).
enum TipPrim {
    /// Dolu elips; `soft` > 0 ise kenara doğru solar; `shine` metal geçişi.
    case ellipse(cx: Float, cy: Float, rx: Float, ry: Float, rotation: Float, alpha: Float, soft: Float, shine: Bool)
    /// Dolu çokgen (x0, y0, x1, y1, …); `soft` kenar bulanıklığı.
    case polygon(points: [Float], alpha: Float, soft: Float)
    /// Yuvarlak uçlu çizgi (alpha 0: boşluk açar).
    case line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, alpha: Float)
    case ring(cx: Float, cy: Float, r: Float, width: Float, alpha: Float)
    /// Önceki çizimden daire biçiminde boşluk (gren).
    case hole(cx: Float, cy: Float, r: Float)
}

enum TipGlyphs {

    /// Sabit tohumlu sayı üreteci (Kotlin ile aynı: 31 bitlik doğrusal eşlenik).
    struct Rng {
        private var s: Int64
        init(_ seed: Int) { s = Int64(seed) & 0x7FFF_FFFF }
        mutating func next() -> Float {
            s = (s &* 1_103_515_245 &+ 12_345) & 0x7FFF_FFFF
            return Float(s) / 2_147_483_648
        }
    }

    private static let C: Float = 0.5

    private static func rotate(_ x: Float, _ y: Float, _ deg: Float) -> (Float, Float) {
        let a = deg * .pi / 180
        let c = cos(a), s = sin(a)
        let dx = x - C, dy = y - C
        return (C + dx * c - dy * s, C + dx * s + dy * c)
    }

    private static func poly(_ deg: Float, _ xy: [Float]) -> [Float] {
        var out = [Float](repeating: 0, count: xy.count)
        var i = 0
        while i < xy.count {
            let (x, y) = rotate(xy[i], xy[i + 1], deg)
            out[i] = x; out[i + 1] = y
            i += 2
        }
        return out
    }

    private static func clamp(_ v: Float, _ lo: Float, _ hi: Float) -> Float { min(max(v, lo), hi) }

    static func primitives(_ g: TipGlyph) -> [TipPrim] {
        var out: [TipPrim] = []
        let r = 0.42 * clamp(g.size, 0.2, 1)
        let a = clamp(g.alpha, 0.1, 1)
        let soft = clamp(1 - g.hardness, 0, 1)
        var rng = Rng(17 + g.kind.rawValue * 31)
        let inner = g.wetEdge ? a * 0.45 : a
        let twoPi = 2 * Float.pi
        switch g.kind {
        case .ROUND:
            out.append(.ellipse(cx: C, cy: C, rx: r, ry: r * clamp(g.aspect, 0.1, 1), rotation: g.angle, alpha: inner, soft: soft, shine: g.metallic))
        case .SQUARE:
            let h = r * 0.86
            out.append(.polygon(points: poly(g.angle, [C - h, C - h * g.aspect, C + h, C - h * g.aspect, C + h, C + h * g.aspect, C - h, C + h * g.aspect]),
                                alpha: inner, soft: soft * 0.08))
        case .FLAT:
            let w = r, h = r * 0.32
            out.append(.polygon(points: poly(g.angle, [C - w, C - h, C + w, C - h, C + w, C + h, C - w, C + h]), alpha: inner, soft: soft * 0.06))
        case .CHISEL:
            let w = r, h = r * 0.55 * clamp(g.aspect, 0.3, 1)
            out.append(.polygon(points: poly(g.angle, [C - w * 0.55, C - h, C + w, C - h, C + w * 0.55, C + h, C - w, C + h]), alpha: inner, soft: soft * 0.06))
        case .NIB:
            out.append(.ellipse(cx: C, cy: C, rx: r, ry: r * 0.2, rotation: g.angle != 0 ? g.angle : 35, alpha: inner, soft: soft * 0.5, shine: false))
        case .BRISTLE:
            for i in 0..<7 {
                let t = -0.75 + Float(i) * 0.25
                let (x, y) = rotate(C + t * r, C + (rng.next() - 0.5) * r * 0.25, g.angle)
                let ry = r * (0.55 + rng.next() * 0.25)
                let al = inner * (0.75 + rng.next() * 0.25)
                out.append(.ellipse(cx: x, cy: y, rx: r * 0.075, ry: ry, rotation: g.angle, alpha: al, soft: soft * 0.4, shine: false))
            }
        case .SPONGE:
            for _ in 0..<9 {
                let ang = rng.next() * twoPi; let d = sqrt(rng.next()) * r * 0.62
                let rx = r * (0.22 + rng.next() * 0.16), ry = r * (0.2 + rng.next() * 0.16), rot = rng.next() * 180
                out.append(.ellipse(cx: C + cos(ang) * d, cy: C + sin(ang) * d, rx: rx, ry: ry, rotation: rot, alpha: inner * 0.85, soft: soft * 0.5, shine: false))
            }
            for _ in 0..<7 {
                let ang = rng.next() * twoPi; let d = sqrt(rng.next()) * r * 0.75
                out.append(.hole(cx: C + cos(ang) * d, cy: C + sin(ang) * d, r: r * (0.05 + rng.next() * 0.06)))
            }
        case .SPLATTER:
            out.append(.ellipse(cx: C, cy: C, rx: r * 0.42, ry: r * 0.38, rotation: 20, alpha: inner, soft: 0, shine: false))
            for _ in 0..<12 {
                let ang = rng.next() * twoPi; let d = r * (0.55 + rng.next() * 0.5)
                let rx = r * (0.04 + rng.next() * 0.1), ry = r * (0.04 + rng.next() * 0.1)
                out.append(.ellipse(cx: C + cos(ang) * d, cy: C + sin(ang) * d, rx: rx, ry: ry, rotation: 0, alpha: inner, soft: 0, shine: false))
            }
        case .SPRAY:
            for _ in 0..<26 {
                let ang = rng.next() * twoPi; let d1 = rng.next(); let d = d1 * rng.next() * r * 1.05
                let dr = r * (0.035 + rng.next() * 0.05)
                let al = inner * (0.6 + rng.next() * 0.4)
                out.append(.ellipse(cx: C + cos(ang) * d, cy: C + sin(ang) * d, rx: dr, ry: dr, rotation: 0, alpha: al, soft: 0, shine: false))
            }
        case .CLOUD:
            let pts: [Float] = [-0.38, 0.1, 0.62, 0.32, 0.16, 0.66, 0, -0.3, 0.6, 0.05, 0.05, 0.5]
            var i = 0
            while i < pts.count {
                out.append(.ellipse(cx: C + pts[i] * r, cy: C + pts[i + 1] * r, rx: r * pts[i + 2], ry: r * pts[i + 2], rotation: 0, alpha: inner * 0.55, soft: 0.8, shine: false))
                i += 3
            }
        case .STAR, .SPARK:
            let n = g.kind == .STAR ? 5 : 4
            let ri: Float = g.kind == .STAR ? 0.45 : 0.28
            var p = [Float](repeating: 0, count: n * 4)
            for i in 0..<(n * 2) {
                let ang = -Float.pi / 2 + Float(i) * Float.pi / Float(n) + g.angle * .pi / 180
                let rr = i % 2 == 0 ? r : r * ri
                p[2 * i] = C + cos(ang) * rr; p[2 * i + 1] = C + sin(ang) * rr
            }
            out.append(.polygon(points: p, alpha: inner, soft: soft * 0.05))
        case .HEART:
            let n = 40
            var p = [Float](repeating: 0, count: n * 2)
            for i in 0..<n {
                let t = Float(i) * twoPi / Float(n)
                let x = 16 * sin(t) * sin(t) * sin(t)
                let y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
                p[2 * i] = C + x / 17 * r; p[2 * i + 1] = C - y / 17 * r + r * 0.08
            }
            out.append(.polygon(points: p, alpha: inner, soft: soft * 0.05))
        case .LEAF:
            let n = 32
            let ang = g.angle != 0 ? g.angle : -35
            var p = [Float](repeating: 0, count: n * 2)
            for i in 0..<n {
                let t = Float(i) / Float(n)
                let x: Float, y: Float
                if t < 0.5 { let u = t * 2; x = C - r + 2 * r * u; y = C - sin(u * .pi) * r * 0.45 }
                else { let u = (t - 0.5) * 2; x = C + r - 2 * r * u; y = C + sin(u * .pi) * r * 0.45 }
                let (rx, ry) = rotate(x, y, ang)
                p[2 * i] = rx; p[2 * i + 1] = ry
            }
            out.append(.polygon(points: p, alpha: inner, soft: 0))
            let (x0, y0) = rotate(C - r * 0.85, C, ang)
            let (x1, y1) = rotate(C + r * 0.85, C, ang)
            out.append(.line(x0: x0, y0: y0, x1: x1, y1: y1, width: 0.025, alpha: 0))
        case .GRID:
            for iy in -2...2 {
                for ix in -2...2 {
                    let x = C + Float(ix) * r * 0.42, y = C + Float(iy) * r * 0.42
                    let d = sqrt((x - C) * (x - C) + (y - C) * (y - C))
                    if d > r * 1.02 { continue }
                    let dr = r * 0.13 * (1 - d / (r * 1.6))
                    out.append(.ellipse(cx: x, cy: y, rx: dr, ry: dr, rotation: 0, alpha: inner, soft: 0, shine: false))
                }
            }
        case .HATCH:
            for k in -3...3 {
                let o = Float(k) * r * 0.32
                let half = sqrt(max(r * r - o * o / 2, 0))
                out.append(.line(x0: C + o - half * 0.7, y0: C - half * 0.7, x1: C + o + half * 0.7, y1: C + half * 0.7, width: 0.04 * g.size, alpha: inner))
            }
        case .ZIGZAG:
            let n = 6
            var px = C - r, py = C + r * 0.3
            for i in 1...n {
                let x = C - r + 2 * r * Float(i) / Float(n)
                let y = i % 2 == 1 ? C - r * 0.3 : C + r * 0.3
                out.append(.line(x0: px, y0: py, x1: x, y1: y, width: 0.06 * max(g.size, 0.6), alpha: inner))
                px = x; py = y
            }
        case .LINES:
            for k in -2...2 {
                let y = C + Float(k) * r * 0.4
                let half = sqrt(max(r * r - (y - C) * (y - C), 0))
                let (x0, y0) = rotate(C - half, y, g.angle)
                let (x1, y1) = rotate(C + half, y, g.angle)
                out.append(.line(x0: x0, y0: y0, x1: x1, y1: y1, width: 0.07 * max(g.size, 0.6) * (1 - Float(abs(k)) * 0.18), alpha: inner))
            }
        case .DRIP:
            out.append(.ellipse(cx: C, cy: C - r * 0.25, rx: r * 0.62, ry: r * 0.55, rotation: 0, alpha: inner, soft: soft * 0.4, shine: false))
            out.append(.polygon(points: [C - r * 0.16, C, C + r * 0.16, C, C + r * 0.1, C + r * 0.75, C - r * 0.1, C + r * 0.75], alpha: inner, soft: 0))
            out.append(.ellipse(cx: C, cy: C + r * 0.8, rx: r * 0.16, ry: r * 0.18, rotation: 0, alpha: inner, soft: 0, shine: false))
        }
        if g.wetEdge { out.append(.ring(cx: C, cy: C, r: r * 0.96, width: r * 0.16, alpha: a)) }
        if g.grain > 0.01 {
            let n = Int(8 + g.grain * 30)
            for _ in 0..<n {
                let ang = rng.next() * twoPi; let d = sqrt(rng.next()) * r
                out.append(.hole(cx: C + cos(ang) * d, cy: C + sin(ang) * d, r: r * (0.025 + rng.next() * 0.05 * g.grain)))
            }
        }
        return out
    }

    /// 3B Çizim fırçasının uç simgesi (Kotlin `TipGlyphs.forStyle3` ile aynı).
    static func forStyle3(_ s: BrushStyle3) -> TipGlyph {
        let size = clamp(0.42 + clamp(s.sizeScale, 0.3, 3) * 0.2, 0.38, 1)
        let alpha = clamp(0.5 + 0.45 * clamp(s.maxOpacity, 0, 1), 0.4, 0.95)
        let grain: Float
        switch s.grain {
        case Grain3.NONE: grain = 0
        case Grain3.CHARCOAL: grain = 0.85
        case Grain3.PAPER: grain = 0.55
        case Grain3.CANVAS: grain = 0.45
        default: grain = clamp(s.grainDepth * 0.8, 0, 0.8)
        }
        var b = TipGlyph(kind: .ROUND, hardness: s.hardness, angle: s.tipAngle, aspect: clamp(s.roundness, 0.1, 1), grain: grain,
                         wetEdge: s.wetEdge > 0.2, size: size, alpha: alpha)
        if s.stamp == Stamp3.DOT { b.kind = .SPRAY; b.grain = 0; b.size = 0.9 }
        else if s.stamp == Stamp3.LEAF { b.kind = .LEAF; b.grain = 0; b.size = 0.9; b.angle = 0 }
        else if s.stamp == Stamp3.STAR { b.kind = .STAR; b.grain = 0; b.size = 0.9; b.angle = 0 }
        else if s.material == Material3.METAL { b.metallic = true; b.hardness = 1; b.grain = 0; b.alpha = 0.95 }
        else if s.nibAngle >= 0 { b.kind = .NIB; b.angle = s.nibAngle }
        else if s.grain == Grain3.DRYBRUSH { b.kind = .BRISTLE; b.grain = 0 }
        else if s.base == .WIDE { b.kind = .FLAT }
        else if s.base == .MARKER && s.grain == Grain3.NONE { b.kind = .CHISEL; b.angle = 25 }
        else if s.material == Material3.SATIN && s.grain == Grain3.CANVAS { b.kind = .BRISTLE; b.grain = 0.2 }
        return b
    }
}

/// v59 madde 7: 3B Çizim fırçalarının kategorileri (Kotlin `BrushCategories3` aynı).
enum BrushCategories3 {
    struct Category { let id: String; let presets: [String] }

    static let ALL: [Category] = [
        Category(id: "pencil", presets: [BrushStyle3.PEN, BrushStyle3.GRAPHITE, BrushStyle3.BALLPOINT]),
        Category(id: "ink", presets: [BrushStyle3.INK, BrushStyle3.CALLIGRAPHY, BrushStyle3.FELT, BrushStyle3.MARKER]),
        Category(id: "paint", presets: [BrushStyle3.WIDE, BrushStyle3.GOUACHE, BrushStyle3.OIL, BrushStyle3.WATERCOLOR]),
        Category(id: "dry", presets: [BrushStyle3.CHARCOAL, BrushStyle3.PASTEL]),
        Category(id: "effect", presets: [BrushStyle3.SPRAY, BrushStyle3.CHROME, BrushStyle3.LEAVES, BrushStyle3.STARS]),
    ]

    static func of(_ preset: String) -> Category { ALL.first { $0.presets.contains(preset) } ?? ALL[0] }
}

/// v59 madde 6: 3B Çizim'deki "Örnek modeller" uygulamaya gömülü (Catalog3D; indirme ya da sunucu paketi yok).
enum SampleModels3 {
    static func categories() -> [(String, [CatalogItem])] { Catalog3D.categories.map { c in (c, Catalog3D.all.filter { $0.category == c }) } }

    /// Parçaların ortak kutusunun yatay merkezi `at`'e, en alt noktası zemine gelir; yeni kimlik, `layer` katmanı, grup yok.
    static func place(_ parts: [Part], at: V3, newId: () -> String, layer: String?) -> [Part] {
        let shown = parts.filter { $0.visible && $0.mesh.vertexCount > 0 }
        guard !shown.isEmpty else { return [] }
        var box: Box3? = nil
        for p in shown { let b = ModelEdit.worldBounds(p); box = box.map { $0.union(b) } ?? b }
        guard let b = box else { return [] }
        let shift = V3(at.x - b.center.x, -b.min.y, at.z - b.center.z)
        return shown.map { p in
            var q = p
            q.id = newId(); q.position = p.position + shift; q.layer = layer; q.group = nil; q.locked = false
            return q
        }
    }
}
