import Foundation

/// v64 K12 (Madde 5) orbital kutu diyagramı (Android `OrbitalDiagramModel`).
final class OrbitalDiagramModel: ElementModel {
    static let shared = OrbitalDiagramModel()
    private init() {
        super.init("sci.chem.orbital_diagram", "Orbital kutu diyagramı", w: 1.8, h: 0.7, fit: .BOX,
                   tags: ["orbital", "hund kuralı", "pauli ilkesi", "elektron dizilimi", "spin"], defaultZ: 8)
    }
    override func label(_ v: ParamValues) -> [String] { [pretty(v)] }
    override var labelSize: Float { 0.07 }

    func valence(_ v: ParamValues) -> (String?, [(Int, Int, Int)]) {
        let z = element(v).z
        let occ = PeriodicTable.occupancy(z, charge(v))
        guard let core = [(86, "[Rn]"), (54, "[Xe]"), (36, "[Kr]"), (18, "[Ar]"), (10, "[Ne]"), (2, "[He]")].first(where: { $0.0 < z }) else { return (nil, occ) }
        let coreOcc = PeriodicTable.occupancy(core.0)
        func count(_ list: [(Int, Int, Int)], _ n: Int, _ l: Int) -> Int? { list.first { $0.0 == n && $0.1 == l }?.2 }
        let intact = coreOcc.allSatisfy { c in count(occ, c.0, c.1) == c.2 }
        if !intact { return (nil, occ) }
        let rest = occ.filter { o in count(coreOcc, o.0, o.1) != o.2 }.sorted { $0.0 != $1.0 ? $0.0 < $1.0 : $0.1 < $1.1 }
        return (core.1, rest)
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let (core, subs) = valence(v)
        let box: Float = 0.11, gap: Float = 0.06
        let total = (core.map { Lb.width($0, 0.08) + gap } ?? 0) + subs.reduce(Float(0)) { $0 + Float(2 * $1.1 + 1) * box } + gap * Float(max(subs.count - 1, 0))
        let s = min(1, (w - 0.1) / max(total, 0.01))
        var x = (w - total * s) / 2
        let y: Float = 0.32, bs = box * s
        if let core {
            lb.c(x + Lb.width(core, 0.08 * s) / 2, y + bs / 2, core, 0.08 * s)
            x += (Lb.width(core, 0.08) + gap) * s
        }
        let spdf = Array("spdf")
        for (n, l, c) in subs {
            let k = 2 * l + 1
            for i in 0..<k {
                let bx = x + Float(i) * bs
                b.rect(bx, y, bs, bs).width(1.1).tag("box")
                let up = c > i, down = c > k + i
                let ux = bx + bs * (down ? 0.32 : 0.5)
                if up { b.arrow(ux, y + bs * 0.85, ux, y + bs * 0.15, head: bs * 0.22).width(1.1).tag("up") }
                if down { b.arrow(bx + bs * 0.68, y + bs * 0.15, bx + bs * 0.68, y + bs * 0.85, head: bs * 0.22).width(1.1).tag("down") }
            }
            lb.c(x + Float(k) * bs / 2, y + bs + 0.07 * s + 0.02, "\(n)\(spdf[l])", 0.065 * s).tag("sub")
            x += Float(k) * bs + gap * s
        }
    }
}

/// v64 K12 Lewis nokta simgesi (Android `LewisDotModel`).
final class LewisDotModel: ElementModel {
    static let shared = LewisDotModel()
    private init() {
        super.init("sci.chem.lewis_dot", "Lewis nokta simgesi", w: 1, h: 1, fit: .SQUARE,
                   tags: ["lewis", "değerlik elektronu", "nokta yapısı", "iyon", "oktet"], defaultZ: 8)
    }
    override func label(_ v: ParamValues) -> [String] { ["\(pretty(v)): \(dots(v)) e⁻"] }
    override var labelSize: Float { 0.06 }

    func dots(_ v: ParamValues) -> Int {
        let e = element(v), z = e.z
        let g = PeriodicTable.position(z).0
        let valence: Int
        if z == 2 { valence = 2 } else if (1...2).contains(g) { valence = g } else if (13...18).contains(g) { valence = g - 10 }
        else { valence = PeriodicTable.occupancy(z).filter { $0.0 == e.period }.reduce(0) { $0 + $1.2 } }
        let q = charge(v)
        return q > 0 ? max(valence - q, 0) : min(8, valence - q)
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let sym = element(v).symbol, n = dots(v)
        let cx: Float = 0.5, cy: Float = 0.52
        let size: Float = sym.count > 1 ? 0.26 : 0.32
        lb.c(cx, cy, sym, size).tag("symbol")
        let half = Lb.width(sym, size) / 2 + 0.07
        var per = [0, 0, 0, 0]
        for i in 0..<max(n, 0) { per[i % 4] += 1 }
        for side in 0..<4 {
            let cnt = per[side]
            for j in 0..<cnt {
                let off: Float = cnt == 1 ? 0 : (j == 0 ? -0.05 : 0.05)
                let p: (Float, Float)
                switch side {
                case 0: p = (cx + off, cy - size * 0.55 - 0.07)
                case 1: p = (cx + half, cy + off)
                case 2: p = (cx + off, cy + size * 0.55 + 0.07)
                default: p = (cx - half, cy + off)
                }
                b.circle(p.0, p.1, 0.022).fill("#263238").width(0).tag("dot")
            }
        }
        let q = charge(v)
        if q != 0 {
            let bx = half + 0.1, by = size * 0.55 + 0.14
            b.poly(cx - bx + 0.05, cy - by, cx - bx, cy - by, cx - bx, cy + by, cx - bx + 0.05, cy + by).width(1.3).tag("bracket")
            b.poly(cx + bx - 0.05, cy - by, cx + bx, cy - by, cx + bx, cy + by, cx + bx - 0.05, cy + by).width(1.3).tag("bracket")
            let c = (abs(q) == 1 ? "" : String(abs(q))) + (q > 0 ? "+" : "−")
            lb.c(cx + bx + 0.07, cy - by + 0.03, c, 0.09).tag("charge")
        }
    }
}
