import Foundation

// v64 K13 (fen planı F4) önceden sabit olan fizik şekilleri artık parametreli (Android `ParamPhysics3.kt`): düz ayna,
// prizma, çubuk mıknatıs, basit devre, boyuna dalga, termometre, manometre. Kimlikler aynıdır.

fileprivate func n(_ v: Double, _ d: Int = 2) -> String { ParamModel.num(v, d) }
fileprivate func clamp<T: Comparable>(_ v: T, _ a: T, _ b: T) -> T { min(max(v, a), b) }

/// Düz ayna: yansıma açısı gelme açısına eşittir. Tutamak: gelen ışının başı.
final class PlaneMirrorModel: ParamModel {
    static let shared = PlaneMirrorModel()
    private init() {
        super.init("sci.phys.plane_mirror", "Düz aynada yansıma", w: 1.4, h: 1,
                   tags: ["ayna", "yansıma", "gelme açısı", "yansıma açısı", "normal", "optik", "formül"])
    }
    private static let D = [ParamDef("i", "i", "Gelme açısı", kind: .ANGLE, default: 40, min: 0, max: 85, step: 5, unit: "°")]
    override var defs: [ParamDef] { Self.D }
    private static let DV = [Derived("r", "Yansıma açısı", unit: "°", solveFor: "i") { $0["i"] }]
    override var derived: [Derived] { Self.DV }
    override func label(_ v: ParamValues) -> [String] { ["r = i", "i = r = \(n(v["i"], 1))°"] }
    override var labelSize: Float { 0.055 }

    private static let OX: Float = 0.7, OY: Float = 0.78, L: Float = 0.6
    private func source(_ v: ParamValues) -> P { P(Self.OX - Self.L * Float(sin(rad(v["i"]))), Self.OY - Self.L * Float(cos(rad(v["i"])))) }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let OX = Self.OX, OY = Self.OY, i = v.f("i")
        b.rect(0.12, OY, 1.16, 0.035).fill(Sc.LENS).width(0.8)
        b.hatch(0.12, OY + 0.035, 1.28, OY + 0.035, side: 1, gap: 0.06, len: 0.05)
        b.line(0.12, OY, 1.28, OY).width(1.8)
        b.line(OX, OY, OX, 0.14).dashed().width(0.8).tag("normal")
        lb.c(OX, 0.1, "N", 0.07)
        let s = source(v)
        b.ray(s.x, s.y, OX, OY)
        b.ray(OX, OY, 2 * OX - s.x, s.y)
        b.line(OX, OY, 2 * OX - s.x, s.y).width(0).tag("reflected")
        if i > 4 {
            b.angleArc(OX, OY, 0.17, -90 - i, i)
            b.angleArc(OX, OY, 0.17, -90, i)
            let pi = onCircle(OX, OY, 0.24, -90 - i / 2), pr = onCircle(OX, OY, 0.24, -90 + i / 2)
            lb.c(pi.x, pi.y, "i", 0.075)
            lb.c(pr.x, pr.y, "r", 0.075)
        }
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] { let s = source(v); return [ParamHandle(key: "ray", x: s.x, y: s.y)] }
    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        let dx = Double(Self.OX - x), dy = Double(Self.OY - y)
        if key != "ray" || dy <= 0.01 { return nil }
        return ["i": clamp(degOf(atan2(dx, dy)), 0, 85)]
    }
}

/// Prizma: iki yüzde Snell kırılması, sapma δ = i + e − A; renklerin kırılma indisi n ± Δn/2.
final class PrismModel: ParamModel {
    static let shared = PrismModel()
    private init() {
        super.init("sci.phys.prism", "Prizmada ışığın ayrışması", w: 1.6, h: 1,
                   tags: ["prizma", "tayf", "renkler", "kırılma", "beyaz ışık", "optik", "sapma açısı", "formül"])
    }
    private static let D = [
        ParamDef("A", "A", "Tepe açısı", kind: .ANGLE, default: 60, min: 30, max: 75, step: 5, unit: "°"),
        ParamDef("n", "n", "Prizmanın kırılma indisi", default: 1.5, min: 1, max: 2, step: 0.05),
        ParamDef("i", "i", "Gelme açısı", kind: .ANGLE, default: 50, min: 0, max: 85, step: 5, unit: "°"),
        ParamDef("dn", "Δn", "Renklerin ayrılması (abartılı)", default: 0.12, min: 0, max: 0.3, step: 0.02),
    ]
    override var defs: [ParamDef] { Self.D }

    static func r1(_ v: ParamValues, _ nn: Double? = nil) -> Double { degOf(asin(clamp(sin(rad(v["i"])) / (nn ?? v["n"]), -1, 1))) }
    static func exit(_ v: ParamValues, _ nn: Double? = nil) -> Double? {
        let m = nn ?? v["n"]
        let s = m * sin(rad(v["A"] - r1(v, m)))
        return abs(s) > 1 ? nil : degOf(asin(s))
    }
    private static let DV = [
        Derived("e", "Çıkış açısı", unit: "°", solveFor: "i") { PrismModel.exit($0) ?? .nan },
        Derived("δ", "Sapma açısı", unit: "°", solveFor: "i") { v in PrismModel.exit(v).map { v["i"] + $0 - v["A"] } ?? .nan },
    ]
    override var derived: [Derived] { Self.DV }

    override func label(_ v: ParamValues) -> [String] {
        guard let e = Self.exit(v) else { return ["δ = i + e − A", "r₂ = \(n(v["A"] - Self.r1(v), 1))° > θc"] }
        return ["δ = i + e − A", "δ = \(n(v["i"] + e - v["A"], 1))°"]
    }
    override func steps(_ v: ParamValues) -> [String] {
        let a = Self.r1(v), r2 = v["A"] - a
        var out = ["sin i = n·sin r₁", "r₁ = \(n(a, 1))°", "r₂ = A − r₁ = \(n(v["A"]))° − \(n(a, 1))° = \(n(r2, 1))°", "sin e = n·sin r₂"]
        if let e = Self.exit(v) {
            let d = v["i"] + e - v["A"]
            out.append("e = \(n(e, 1))°")
            out.append("δ = i + e − A = \(n(v["i"]))° + \(n(e, 1))° − \(n(v["A"]))° = \(n(d, 1))°")
        }
        return out
    }
    override func notes(_ v: ParamValues) -> [String] { Self.exit(v) == nil ? ["TOTAL_REFLECTION"] : [] }
    override var labelSize: Float { 0.055 }

    private static let APEX = P(0.78, 0.14), HGT: Float = 0.62354, SCREEN: Float = 1.5

    private struct Geo {
        let left: P, right: P, pin: P, inward: P, up: P, out: P, down: P
        init(_ v: ParamValues) {
            let H = PrismModel.HGT, A = PrismModel.APEX
            let hw = H * Float(tan(rad(v["A"] / 2)))
            let len = hypotf(hw, H)
            left = P(A.x - hw, A.y + H); right = P(A.x + hw, A.y + H)
            pin = sciLerp(left, A, 0.5)
            inward = P(H / len, hw / len); up = P(hw / len, -H / len)
            out = P(H / len, -hw / len); down = P(hw / len, H / len)
        }
        func dir(_ deg: Double, _ a: P, _ t: P) -> P {
            let c = Float(cos(rad(deg))), s = Float(sin(rad(deg)))
            return P(c * a.x + s * t.x, c * a.y + s * t.y)
        }
    }

    private func source(_ v: ParamValues, _ g: Geo) -> P {
        let d = g.dir(v["i"], g.inward, g.up)
        let tx = (g.pin.x - 0.04) / max(d.x, 0.05)
        let ty = d.y < 0 ? (0.96 - g.pin.y) / -d.y : (g.pin.y - 0.2) / max(d.y, 0.05)
        let t = min(tx, ty)
        return P(g.pin.x - d.x * t, g.pin.y - d.y * t)
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let g = Geo(v), APEX = Self.APEX, SCREEN = Self.SCREEN
        b.rect(SCREEN, 0.3, 0.045, 0.6).fill("#ECEFF1").width(0.9)
        let s = source(v, g)
        b.ray(s.x, s.y, g.pin.x, g.pin.y, color: nil, width: 1.6)
        let body = [APEX, g.left, g.right]
        b.points(body, closed: true).fill("#E6F3FB").width(1.3)
        let k = Sc.SPECTRUM.count
        for c in 0..<k {
            let col = Sc.SPECTRUM[c]
            let nc = max(1.0, v["n"] + v["dn"] * (Double(c) / Double(k - 1) - 0.5))
            let d = g.dir(Self.r1(v, nc), g.inward, g.up)
            let cr = d.x * g.down.y - d.y * g.down.x
            let num = (APEX.x - g.pin.x) * g.down.y - (APEX.y - g.pin.y) * g.down.x
            let tr: Float = abs(cr) < 1e-6 ? 9 : num / cr
            let tb: Float = d.y > 1e-6 ? (g.left.y - g.pin.y) / d.y : 9
            let hitsBase = tb < tr || tr <= 0
            let t = hitsBase ? tb : tr
            let e = P(g.pin.x + d.x * t, g.pin.y + d.y * t)
            b.line(g.pin.x, g.pin.y, e.x, e.y).stroke(col).width(1.1).tag("inside:\(c)")
            guard !hitsBase, let out = Self.exit(v, nc) else { continue }
            let o = g.dir(out, g.out, g.down)
            let tx: Float = o.x > 0.02 ? (SCREEN - e.x) / o.x : 9
            let ty: Float = o.y > 0 ? (0.97 - e.y) / o.y : o.y < 0 ? (e.y - 0.03) / -o.y : 9
            let q = min(tx, ty)
            let end = P(e.x + o.x * q, e.y + o.y * q)
            b.line(e.x, e.y, end.x, end.y).stroke(col).width(1.4).tag("out:\(c)")
            if tx <= ty && end.y >= 0.31 && end.y <= 0.89 { b.rect(SCREEN, end.y - 0.017, 0.045, 0.034).fill(col).noStroke() }
        }
        b.points(body, closed: true).width(1.3)
        lb.c(APEX.x, APEX.y + 0.13, "A", 0.055)
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] { let s = source(v, Geo(v)); return [ParamHandle(key: "ray", x: s.x, y: s.y)] }
    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        if key != "ray" { return nil }
        let g = Geo(v), dx = g.pin.x - x, dy = g.pin.y - y
        let c = dx * g.inward.x + dy * g.inward.y, t = dx * g.up.x + dy * g.up.y
        if c <= 0.01 { return nil }
        return ["i": clamp(degOf(atan2(Double(t), Double(c))), 0, 85)]
    }
}

/// Çubuk mıknatıs: tek ya da birbirini çeken/iten iki mıknatıs.
final class MagnetModel: ParamModel {
    static let shared = MagnetModel()
    static let ONE = "mag_one", ATTRACT = "mag_attract", REPEL = "mag_repel", FLIP = "mag_flip"
    private init() {
        super.init("sci.phys.bar_magnet", "Çubuk mıknatıs ve alan çizgileri", w: 1.6, h: 1,
                   tags: ["mıknatıs", "manyetik alan", "kutup", "N", "S", "manyetizma", "itme", "çekme"])
    }
    private static let D = [
        ParamDef("setup", "", "Düzen", kind: .TEXT, defaultText: ONE, choices: [ONE, ATTRACT, REPEL]),
        ParamDef("flip", "", "Kutupları değiştir", kind: .TEXT, choices: [FLIP]),
        ParamDef("lines", "N", "Alan çizgisi sayısı", kind: .INT, default: 6, min: 3, max: 10, step: 1),
    ]
    override var defs: [ParamDef] { Self.D }
    /// Çizgi sayısı fizik büyüklüğü değildir: taranmaz.
    override func sweepable(_ v: ParamValues? = nil) -> [ParamDef] { [] }

    private static let CY: Float = 0.5
    struct Pole { let x: Float; let sign: Int }

    static func poles(_ v: ParamValues) -> [Pole] {
        let f = v.text("flip").isEmpty ? 1 : -1
        switch v.text("setup") {
        case ATTRACT: return [Pole(x: 0.28, sign: f), Pole(x: 0.6, sign: -f), Pole(x: 1.0, sign: f), Pole(x: 1.32, sign: -f)]
        case REPEL: return [Pole(x: 0.28, sign: -f), Pole(x: 0.6, sign: f), Pole(x: 1.0, sign: f), Pole(x: 1.32, sign: -f)]
        default: return [Pole(x: 0.56, sign: f), Pole(x: 1.04, sign: -f)]
        }
    }

    private static func field(_ poles: [Pole], _ p: P) -> P {
        var x: Float = 0, y: Float = 0
        for q in poles {
            let dx = p.x - q.x, dy = p.y - CY
            let d2 = dx * dx + dy * dy
            let d3 = d2 * d2.squareRoot()
            let s = Float(q.sign)
            x += s * dx / d3; y += s * dy / d3
        }
        return P(x, y)
    }

    private static func trace(_ poles: [Pole], _ from: Pole, _ angle: Float) -> ([P], Bool) {
        var p = onCircle(from.x, CY, 0.03, angle)
        var pts = [p]
        let s = Float(from.sign)
        for _ in 0..<900 {
            let e = field(poles, p)
            if hypotf(e.x, e.y) < 1e-4 { return (pts, false) }
            let u = sciUnit(e.x * s, e.y * s)
            p = P(p.x + u.x * 0.01, p.y + u.y * 0.01)
            if p.x < 0.02 || p.x > 1.58 || p.y < 0.02 || p.y > 0.98 { return (pts, false) }
            pts.append(p)
            if poles.contains(where: { $0.sign != from.sign && hypotf(p.x - $0.x, p.y - CY) < 0.03 }) { return (pts, true) }
        }
        return (pts, false)
    }

    /// Alan çizgileri, N'den S'ye yönlü.
    static func fieldLines(_ poles: [Pole], _ m: Int) -> [[P]] {
        let alphas: [Float] = m == 6 ? [0, 26, 52, 80, 112, 148] : (0..<m).map { 150 * Float($0) / Float(m - 1) }
        var out: [[P]] = []
        for (k, q) in poles.enumerated() {
            let outward: Float = k % 2 == 0 ? 180 : 0
            for a in alphas {
                for s in (a == 0 ? [1] : [1, -1]) as [Float] {
                    let (pts, closed) = trace(poles, q, outward + s * a)
                    if q.sign > 0 { out.append(pts) } else if !closed { out.append(pts.reversed()) }
                }
            }
        }
        return out
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let ps = Self.poles(v), CY = Self.CY
        let mid = Float(ps.map { Double($0.x) }.reduce(0, +) / Double(ps.count))
        let hw: Float = ps.count == 2 ? 0.3 : 0.22
        for pts in Self.fieldLines(ps, Int(v["lines"])) {
            if pts.count < 6 { continue }
            b.points(pts).width(0.9).tag("field")
            func cost(_ q: P) -> Float { abs(q.x - mid) + (abs(q.y - CY) < 0.12 ? 5 : 0) }
            var idx = 0, best = cost(pts[0])
            for j in 1..<pts.count { let c = cost(pts[j]); if c < best { best = c; idx = j } }
            let i = ps.count == 2 && abs(pts[idx].x - mid) < 0.05 ? idx : pts.count / 2
            let q = pts[i]
            let onBody = abs(q.y - CY) < 0.09 && stride(from: 0, to: ps.count, by: 2).contains { abs(q.x - (ps[$0].x + ps[$0 + 1].x) / 2) < hw + 0.01 }
            if i < 1 || onBody { continue }
            b.arrowHead(q.x, q.y, q.x - pts[i - 1].x, q.y - pts[i - 1].y, size: 0.035, filled: true).fill(INK_COLOR).width(0.6)
        }
        for k in stride(from: 0, to: ps.count, by: 2) {
            let c = (ps[k].x + ps[k + 1].x) / 2
            for (q, x) in [(ps[k], c - hw), (ps[k + 1], c)] {
                b.rect(x, CY - 0.07, hw, 0.14).fill(q.sign > 0 ? "#E53935" : "#1E88E5").width(1.3)
                lb.c(x + hw / 2, CY, q.sign > 0 ? "N" : "S", 0.09, "#FFFFFF").tag("pole")
            }
        }
    }
}

/// Basit devre: pil, ampul, anahtar. Kapalıyken I = V/R, P = V·I; ampul güce göre parlar.
final class CircuitModel: ParamModel {
    static let shared = CircuitModel()
    static let CLOSED = "circuit_closed"
    private init() {
        super.init("sci.phys.circuit", "Basit elektrik devresi", w: 1.4, h: 1,
                   tags: ["devre", "pil", "ampul", "anahtar", "akım", "elektrik", "ohm", "güç", "formül"])
    }
    private static let D = [
        ParamDef("switch", "", "Anahtar", kind: .TEXT, choices: [CLOSED]),
        ParamDef("V", "V", "Pilin gerilimi", default: 6, min: 0, max: 24, step: 1.5, unit: "V"),
        ParamDef("R", "R", "Ampulün direnci", default: 3, min: 0.5, max: 100, step: 0.5, unit: "Ω"),
    ]
    override var defs: [ParamDef] { Self.D }
    private static let DV = [
        Derived("I", "Akım", unit: "A", solveFor: "R") { $0["V"] / $0["R"] },
        Derived("P", "Güç", unit: "W", solveFor: "R") { $0["V"] * $0["V"] / $0["R"] },
    ]
    override var derived: [Derived] { Self.DV }
    private func closed(_ v: ParamValues) -> Bool { !v.text("switch").isEmpty }

    override func label(_ v: ParamValues) -> [String] {
        let i = v["V"] / v["R"]
        return closed(v) ? ["I = V/R", "I = \(n(i)) A; P = \(n(v["V"] * i)) W"] : ["V = \(n(v["V"])) V; R = \(n(v["R"])) Ω", "I = 0"]
    }
    override func steps(_ v: ParamValues) -> [String] { closed(v) ? stepsFor("I = V/R", v) + stepsFor("P = V²/R", v) : [] }
    override var labelSize: Float { 0.055 }
    /// Akım noktalarının bir aralık ilerleme süresi; açık devrede hareket yok.
    override func motionPeriod(_ v: ParamValues) -> Double? { closed(v) && v["V"] > 0 ? clamp(2 * v["R"] / v["V"], 0.3, 10) : nil }

    private static let L: Float = 0.18, R: Float = 1.22, T: Float = 0.26, B: Float = 0.84

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let on = closed(v), L = Self.L, R = Self.R, T = Self.T, B = Self.B
        let lampY: Float = 0.55
        b.poly(0.66, T, L, T, L, B, 0.56, B).width(1.3)
        b.poly(0.74, T, R, T, R, lampY - 0.09).width(1.3)
        b.poly(R, lampY + 0.09, R, B, 0.84, B).width(1.3)
        b.line(0.66, T - 0.11, 0.66, T + 0.11).width(1.4)
        b.line(0.74, T - 0.055, 0.74, T + 0.055).width(3)
        lb.c(0.6, T + 0.1, "+", 0.08)
        lb.c(0.8, T + 0.1, "−", 0.08)
        let glow: Float = on ? Float(clamp(v["V"] * v["V"] / v["R"] / 24, 0, 1)) : 0
        if glow > 0.01 { b.circle(R, lampY, 0.09 + 0.07 * glow).fill("#FFD54F").noStroke().alpha(0.25 + 0.5 * glow).tag("glow") }
        b.circle(R, lampY, 0.09).fill(glow > 0.01 ? "#FFEB3B" : "#FFF6C2").width(1.3).tag("lamp")
        let d: Float = 0.09 * 0.7071
        b.line(R - d, lampY - d, R + d, lampY + d).width(1.1)
        b.line(R - d, lampY + d, R + d, lampY - d).width(1.1)
        if on { b.line(0.56, B, 0.84, B).width(1.4).tag("switch") } else { b.line(0.56, B, 0.8, B - 0.12).width(1.4).tag("switch") }
        b.circle(0.56, B, 0.016).fill("#FFFFFF").width(1)
        b.circle(0.84, B, 0.016).fill("#FFFFFF").width(1)
        b.arrowHead(L, 0.57, 0, 1, size: 0.05, filled: true).fill(INK_COLOR)
        lb.c(L - 0.07, 0.54, "I", 0.08)
    }

    override func drawMotion(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues, _ t: Double) {
        let L = Self.L, R = Self.R, T = Self.T, B = Self.B
        let path = [P(0.66, T), P(L, T), P(L, B), P(R, B), P(R, T), P(0.74, T)]
        let lens = (0..<path.count - 1).map { sciDist(path[$0], path[$0 + 1]) }
        let count = 16
        let step = lens.reduce(0, +) / Float(count)
        let shift = Float((t / (motionPeriod(v) ?? 1)).truncatingRemainder(dividingBy: 1))
        for k in 0..<count {
            var s = (Float(k) + shift) * step
            var i = 0
            while i < lens.count - 1 && s > lens[i] { s -= lens[i]; i += 1 }
            let p = sciLerp(path[i], path[i + 1], clamp(s / lens[i], 0, 1))
            b.circle(p.x, p.y, 0.014).fill(Sc.BLUE).noStroke().tag("charge")
        }
    }
}

/// Boyuna dalga: v = λ·f; sıkışma ve genleşmeler canlandırmada ilerler. Pencere 6 m'dir.
final class LongitudinalWaveModel: ParamModel {
    static let shared = LongitudinalWaveModel()
    private init() {
        super.init("sci.phys.longitudinal_wave", "Boyuna dalga", w: 2.2, h: 0.8,
                   tags: ["dalga", "yay", "sıkışma", "genleşme", "ses", "dalga boyu", "frekans", "formül"])
    }
    private static let D = [
        ParamDef("lambda", "λ", "Dalga boyu", default: 2, min: 1, max: 6, step: 0.5, unit: "m"),
        ParamDef("f", "f", "Frekans", default: 1, min: 0.1, max: 20000, step: 0.5, unit: "Hz"),
        ParamDef("a", "a", "Sıkışma miktarı", default: 0.66, min: 0, max: 0.9, step: 0.05),
    ]
    override var defs: [ParamDef] { Self.D }
    private static let DV = [
        Derived("v", "Dalganın hızı", unit: "m/s", solveFor: "f") { $0["lambda"] * $0["f"] },
        Derived("T", "Periyot", unit: "s", solveFor: "f") { 1 / $0["f"] },
    ]
    override var derived: [Derived] { Self.DV }
    override func label(_ v: ParamValues) -> [String] { ["v = λ·f", "v = \(n(v["lambda"] * v["f"])) m/s"] }
    override func steps(_ v: ParamValues) -> [String] { stepsFor("v = λ·f", v) + stepsFor("T = 1/f", v) }
    override var labelSize: Float { 0.055 }
    override func motionPeriod(_ v: ParamValues) -> Double? { 1 / v["f"] }

    private static let X0: Float = 0.12, X1: Float = 2.12, LEAD: Float = 0.03, WINDOW = 6.0

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let X0 = Self.X0, X1 = Self.X1, LEAD = Self.LEAD
        let y: Float = 0.4
        let k = Self.WINDOW / v["lambda"], a = v["a"]
        let phase = v.time.map { ($0 * v["f"]).truncatingRemainder(dividingBy: 1) } ?? 0
        b.hatch(X0, 0.62, X0, 0.18, side: -1, gap: 0.05, len: 0.04)
        b.coil(X0, y, X1, y, turns: 30, r: 0.13, lead: LEAD, tilt: 0.12) { sf in
            let s = Double(sf)
            let edge = min(1.0, Double(min(sf, 1 - sf)) * 20.0)
            let w = 2 * Double.pi * (k * s - phase)
            return Float(s + edge * a / (2 * Double.pi * k) * sin(w))
        }
        let lc = X1 - X0 - 2 * LEAD
        func xs(_ s: Double) -> Float { X0 + LEAD + Float(s) * lc }
        let first = (0.5 + phase) / k
        let c1 = xs(first)
        if a > 0.02 {
            if first + 1 / k <= 1 {
                let c2 = xs(first + 1 / k)
                b.line(c1, 0.09, c1, 0.25).dashed().width(0.6)
                b.line(c2, 0.09, c2, 0.25).dashed().width(0.6)
                b.dim(c1, 0.13, c2, 0.13)
                lb.c((c1 + c2) / 2, 0.07, "λ", 0.08).tag("lambda")
            }
            if first <= 1 {
                b.line(c1, 0.56, c1, 0.61).width(0.7).tag("compression")
                lb.c(max(c1, 0.2), 0.66, "sıkışma", 0.07)
            }
            var rare = first + 0.5 / k
            while rare <= 0.97 && abs(xs(rare) - c1) <= 0.4 { rare += 1 / k }
            if rare <= 0.97 {
                let r2 = xs(rare)
                b.line(r2, 0.56, r2, 0.61).width(0.7).tag("rarefaction")
                lb.c(min(r2, 2.0), 0.66, "genleşme", 0.07)
            }
        }
        b.vec(1.72, 0.755, 2.06, 0.755, head: 0.04, width: 1)
        lb.c(1.66, 0.75, "v", 0.06)
    }
}

/// Termometre: °C, °F, K; laboratuvar, oda ve vücut ölçekleri. Tutamak: sıvının üst yüzeyi.
final class ThermometerModel: ParamModel {
    static let shared = ThermometerModel()
    static let C = "temp_c", F = "temp_f", K = "temp_k"
    private static let RANGES: [(String, Double, Double)] = [("range_lab", 0, 100), ("range_room", -30, 50), ("range_body", 35, 42)]
    private init() {
        super.init("sci.phys.thermometer", "Termometre", w: 0.5, h: 1,
                   tags: ["sıcaklık", "derece", "ısı", "ölçüm", "celsius", "fahrenheit", "kelvin", "formül"])
    }
    private static let D = [
        ParamDef("T", "T", "Sıcaklık", default: 63, min: -273.15, max: 1000, step: 1, unit: "°C"),
        ParamDef("unit", "", "Birim", kind: .TEXT, defaultText: C, choices: [C, F, K]),
        ParamDef("range", "", "Ölçek", kind: .TEXT, defaultText: "range_lab", choices: RANGES.map(\.0)),
    ]
    override var defs: [ParamDef] { Self.D }
    private static let DV = [
        Derived("F", "Fahrenheit", unit: "°F", solveFor: "T") { $0["T"] * 1.8 + 32 },
        Derived("K", "Kelvin", unit: "K", solveFor: "T") { $0["T"] + 273.15 },
    ]
    override var derived: [Derived] { Self.DV }
    override func steps(_ v: ParamValues) -> [String] {
        switch v.text("unit") {
        case Self.F: return ["F = 1,8·T + 32", "F = 1,8·\(n(v["T"])) + 32", "F = \(n(v["T"] * 1.8 + 32)) °F"]
        case Self.K: return ["K = T + 273,15", "K = \(n(v["T"])) + 273,15", "K = \(n(v["T"] + 273.15)) K"]
        default: return []
        }
    }
    /// Seçenek düğmesinin yazısı (birim ve aralık her dilde aynıdır); başka seçeneklerde nil.
    static func choiceText(_ c: String) -> String? {
        if [C, F, K].contains(c) { return unitText(c) }
        return RANGES.first { $0.0 == c }.map { "\(n($0.1)) … \(n($0.2)) °C" }
    }
    override func sweepRange(_ d: ParamDef, _ v: ParamValues) -> (Double, Double) { Self.range(v) }
    private static func range(_ v: ParamValues) -> (Double, Double) { RANGES.first { $0.0 == v.text("range") }.map { ($0.1, $0.2) } ?? (0, 100) }
    override func notes(_ v: ParamValues) -> [String] { let r = Self.range(v); return v["T"] < r.0 || v["T"] > r.1 ? ["OUT_OF_SCALE"] : [] }

    private static func shownValue(_ t: Double, _ unit: String) -> Double { unit == F ? t * 1.8 + 32 : unit == K ? t + 273.15 : t }
    private static func unitText(_ unit: String) -> String { unit == F ? "°F" : unit == K ? "K" : "°C" }

    private static let CX: Float = 0.21, LOW: Float = 0.74, HIGH: Float = 0.14
    private func level(_ v: ParamValues) -> Float {
        let r = Self.range(v)
        let y = Double(Self.LOW) - Double(Self.LOW - Self.HIGH) * ((v["T"] - r.0) / (r.1 - r.0))
        return clamp(Float(y), Self.HIGH - 0.03, Self.LOW + 0.04)
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let unit = v.text("unit"), r = Self.range(v), CX = Self.CX, LOW = Self.LOW
        b.roundRect(CX - 0.07, 0.04, 0.14, 0.8, 0.07).fill("#F7FBFE").width(1.2)
        b.line(CX - 0.015, 0.1, CX - 0.015, 0.8).stroke("#B0BEC5").width(0.5)
        b.line(CX + 0.015, 0.1, CX + 0.015, 0.8).stroke("#B0BEC5").width(0.5)
        let y0 = level(v)
        b.rect(CX - 0.015, y0, 0.03, 0.84 - y0).fill(Sc.RED).noStroke().tag("fluid")
        b.circle(CX, 0.88, 0.085).fill(Sc.RED).width(1.2)
        b.shine(CX, 0.88, 0.085)
        for i in 0...20 {
            let y = LOW - Float(i) * 0.03
            let major = i % 2 == 0
            b.line(CX + 0.03, y, CX + (major ? 0.07 : 0.052), y).width(major ? 0.8 : 0.5)
            if i % 4 == 0 {
                let t = r.0 + (r.1 - r.0) * Double(i) / 20
                lb.t(CX + 0.09, y - 0.018, n(Self.shownValue(t, unit), 1), 0.04).tag("scale")
            }
        }
        lb.t(CX + 0.09, 0.025, Self.unitText(unit), 0.05)
        let text = "\(n(Self.shownValue(v["T"], unit), 1)) \(Self.unitText(unit))"
        lb.t(CX + 0.1, 0.87, text, min(0.045, 0.18 / Lb.wide(text, 1)), Sc.RED).tag("reading")
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] { [ParamHandle(key: "T", x: Self.CX, y: level(v))] }
    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        if key != "T" { return nil }
        let r = Self.range(v)
        let t = r.0 + (r.1 - r.0) * clamp(Double((Self.LOW - y) / (Self.LOW - Self.HIGH)), 0, 1)
        let step = r.1 - r.0 < 20 ? 10.0 : 1.0
        return ["T": (t * step + 0.5).rounded(.down) / step]
    }
}

/// U borulu manometre: ΔP = ρ·g·h, P = P₀ + ΔP. Tutamak: açık koldaki sıvı düzeyi.
final class ManometerModel: ParamModel {
    static let shared = ManometerModel()
    private init() {
        super.init("sci.phys.manometer", "U borulu manometre", w: 1.3, h: 1,
                   tags: ["basınç", "gaz basıncı", "u borusu", "sıvı", "ölçüm", "açık hava basıncı", "formül"])
    }
    private static let D = [
        ParamDef("h", "h", "Sıvı düzeyleri arasındaki fark", default: 12, min: -10, max: 25, step: 1, unit: "cm"),
        ParamDef("rho", "ρ", "Sıvının yoğunluğu", default: 1000, min: 500, max: 13600, step: 100, unit: "kg/m³"),
        ParamDef("P0", "P₀", "Açık hava basıncı", default: 101.3, min: 0, max: 200, step: 1, unit: "kPa"),
        ParamDef("g", "g", "Yer çekimi ivmesi", default: 9.8, min: 0.1, max: 30, step: 0.1, unit: "m/s²", advanced: true),
    ]
    override var defs: [ParamDef] { Self.D }
    /// Basınç farkı (kPa).
    static func diff(_ v: ParamValues) -> Double { v["rho"] * v["g"] * v["h"] / 100 / 1000 }
    private static let DV = [
        Derived("ΔP", "Basınç farkı", unit: "kPa", solveFor: "h") { ManometerModel.diff($0) },
        Derived("P", "Gazın basıncı", unit: "kPa", solveFor: "h") { $0["P0"] + ManometerModel.diff($0) },
    ]
    override var derived: [Derived] { Self.DV }
    override func label(_ v: ParamValues) -> [String] { let d = Self.diff(v); return ["P = P₀ + ρ·g·h", "ΔP = \(n(d)) kPa; P = \(n(v["P0"] + d)) kPa"] }
    override func steps(_ v: ParamValues) -> [String] {
        let d = Self.diff(v)
        return ["ΔP = ρ·g·h", "ΔP = \(n(v["rho"]))·\(n(v["g"]))·\(n(v["h"] / 100, 4)) = \(n(d * 1000)) Pa", "P = P₀ + ΔP = \(n(v["P0"])) + \(n(d)) = \(n(v["P0"] + d)) kPa"]
    }
    override var labelSize: Float { 0.05 }

    private static let CX: Float = 0.8, CY: Float = 0.78, RO: Float = 0.2, RI: Float = 0.12
    private static let SPOTS: [(Float, Float)] = [(0.19, 0.26), (0.33, 0.24), (0.18, 0.46), (0.36, 0.45), (0.4, 0.33), (0.13, 0.36), (0.27, 0.22),
                                                  (0.27, 0.5), (0.14, 0.29), (0.41, 0.4), (0.22, 0.29), (0.32, 0.3), (0.14, 0.42), (0.23, 0.43)]
    private func left(_ v: ParamValues) -> Float { 0.5 + v.f("h") * 0.01 }
    private func right(_ v: ParamValues) -> Float { 0.5 - v.f("h") * 0.01 }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let CX = Self.CX, CY = Self.CY, RO = Self.RO, RI = Self.RI
        let lvlL = left(v), lvlR = right(v)
        b.path(closed: true) {
            $0.moveTo(CX - RO, lvlL); $0.lineTo(CX - RO, CY)
            $0.arcTo(CX, CY, RO, RO, 180, -180)
            $0.lineTo(CX + RO, lvlR); $0.lineTo(CX + RI, lvlR); $0.lineTo(CX + RI, CY)
            $0.arcTo(CX, CY, RI, RI, 0, 180)
            $0.lineTo(CX - RI, lvlL)
        }.fill(v["rho"] >= 10000 ? "#B0BEC5" : Sc.LIQUID).noStroke().tag("fluid")
        let gas = "#FFF3E0"
        b.circle(0.27, 0.36, 0.18).fill(gas).width(1.2)
        b.rect(0.43, 0.32, CX - RI - 0.43, 0.08).fill(gas).noStroke()
        b.rect(CX - RO, 0.32, RO - RI, lvlL - 0.32).fill(gas).noStroke()
        let count = clamp(Int(6 + Self.diff(v) * 1.2), 2, Self.SPOTS.count)
        for (x, y) in Self.SPOTS.prefix(count) { b.dot(x, y, 0.01).tag("gas") }
        b.path {
            $0.moveTo(0.44, 0.32); $0.lineTo(CX - RI, 0.32); $0.lineTo(CX - RI, CY)
            $0.arcTo(CX, CY, RI, RI, 180, -180); $0.lineTo(CX + RI, 0.2)
        }.width(1.3)
        b.path {
            $0.moveTo(0.44, 0.4); $0.lineTo(CX - RO, 0.4); $0.lineTo(CX - RO, CY)
            $0.arcTo(CX, CY, RO, RO, 180, -180); $0.lineTo(CX + RO, 0.2)
        }.width(1.3)
        b.line(CX - RO, lvlL, CX - RI, lvlL).width(0.8)
        b.line(CX + RI, lvlR, CX + RO, lvlR).width(0.8)
        let gap = abs(lvlL - lvlR)
        if gap > 0.015 {
            b.line(CX - RI, lvlL, 1.18, lvlL).dashed().width(0.6)
            b.line(CX + RO, lvlR, 1.18, lvlR).dashed().width(0.6)
            if gap > 0.08 { b.dim(1.13, min(lvlR, lvlL), 1.13, max(lvlL, lvlR)) }
            lb.c(1.21, (lvlL + lvlR) / 2, "h", 0.08)
        }
        lb.c(0.27, 0.36, "Gaz", 0.07)
        lb.c(CX + (RO + RI) / 2, 0.16, "P₀", 0.055)
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] { [ParamHandle(key: "h", x: Self.CX + (Self.RO + Self.RI) / 2, y: right(v))] }
    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        if key != "h" { return nil }
        let h = (Double((0.5 - y) / 0.01) + 0.5).rounded(.down)
        return ["h": clamp(h, -10, 25)]
    }
}
