import Foundation

// v64 K12 (fen planı F5) Snell kırılması, dairesel hareket, vektör toplama (Android `ParamPhysics2.kt`).

fileprivate func n(_ v: Double, _ d: Int = 2) -> String { ParamModel.num(v, d) }

final class SnellModel: ParamModel {
    static let shared = SnellModel()
    private init() {
        super.init("sci.phys.snell", "Kırılma (Snell yasası)", w: 1.4, h: 1,
                   tags: ["kırılma", "snell", "kırılma indisi", "tam yansıma", "kritik açı", "optik", "ışık", "formül"])
    }
    private static let D = [
        ParamDef("n1", "n₁", "1. ortamın kırılma indisi", default: 1, min: 1, max: 2.5, step: 0.05),
        ParamDef("n2", "n₂", "2. ortamın kırılma indisi", default: 1.33, min: 1, max: 2.5, step: 0.05),
        ParamDef("theta1", "θ₁", "Gelme açısı", kind: .ANGLE, default: 40, min: 0, max: 89, step: 5, unit: "°"),
    ]
    override var defs: [ParamDef] { Self.D }

    static func refracted(_ v: ParamValues) -> Double? {
        let s = v["n1"] * sin(rad(v["theta1"])) / v["n2"]
        return s > 1 ? nil : degOf(asin(s))
    }
    static func critical(_ v: ParamValues) -> Double? { v["n1"] > v["n2"] ? degOf(asin(v["n2"] / v["n1"])) : nil }

    private static let DV = [
        Derived("θ₂", "Kırılma açısı", unit: "°", solveFor: "theta1") { SnellModel.refracted($0) ?? .nan },
        Derived("θc", "Kritik açı", unit: "°", solveFor: "n1") { SnellModel.critical($0) ?? .nan },
    ]
    override var derived: [Derived] { Self.DV }

    override func label(_ v: ParamValues) -> [String] {
        let t2 = Self.refracted(v), c = Self.critical(v)
        var out = ["n₁·sinθ₁ = n₂·sinθ₂", t2 != nil ? "θ₂ = \(n(t2!, 1))°" : "θ₁ > θc = \(n(c ?? 90, 1))°"]
        if let c, t2 != nil { out.append("θc = \(n(c, 1))°") }
        return out
    }
    override func notes(_ v: ParamValues) -> [String] { Self.refracted(v) == nil ? ["TOTAL_REFLECTION"] : [] }
    override var labelSize: Float { 0.055 }
    override var labelRight: Bool { true }

    private static let X0: Float = 0.62, Y0: Float = 0.55, R: Float = 0.42

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let X0 = Self.X0, Y0 = Self.Y0, R = Self.R
        let t1 = v["theta1"], t2 = Self.refracted(v)
        b.rect(0.04, Y0, 1.32, 0.42).fill(v["n2"] >= v["n1"] ? Sc.LIQUID : Sc.GLASS).noStroke()
        b.line(0.04, Y0, 1.36, Y0).width(1.2)
        b.line(X0, Y0 - R - 0.04, X0, Y0 + R + 0.02).dashed().width(0.7).tag("normal")
        lb.c(0.12, Y0 - 0.06, "n₁", 0.065)
        lb.c(0.12, Y0 + 0.07, "n₂", 0.065)
        let inc = P(X0 - R * Float(sin(rad(t1))), Y0 - R * Float(cos(rad(t1))))
        b.ray(inc.x, inc.y, X0, Y0)
        let refl = P(X0 + R * Float(sin(rad(t1))), Y0 - R * Float(cos(rad(t1))))
        if t2 == nil {
            b.ray(X0, Y0, refl.x, refl.y)
            b.line(X0, Y0, refl.x, refl.y).width(0).tag("reflected")
        } else {
            b.line(X0, Y0, refl.x, refl.y).dotted().width(0.8).stroke(Sc.RAY).tag("reflected")
        }
        if let t2 {
            let out = P(X0 + R * Float(sin(rad(t2))), Y0 + R * Float(cos(rad(t2))))
            b.ray(X0, Y0, out.x, out.y)
            b.line(X0, Y0, out.x, out.y).width(0).tag("refracted")
            if t2 > 2 {
                b.angleArc(X0, Y0, 0.12, 90 - Float(t2), Float(t2))
                let pt = onCircle(X0, Y0, 0.18, 90 - Float(t2) / 2)
                lb.c(pt.x, pt.y, "θ₂", 0.055)
            }
        }
        if t1 > 2 {
            b.angleArc(X0, Y0, 0.12, -90 - Float(t1), Float(t1))
            let pt = onCircle(X0, Y0, 0.18, -90 - Float(t1) / 2)
            lb.c(pt.x, pt.y, "θ₁", 0.055)
        }
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] {
        let t1 = rad(v["theta1"])
        return [ParamHandle(key: "ray", x: Self.X0 - Self.R * Float(sin(t1)), y: Self.Y0 - Self.R * Float(cos(t1)))]
    }

    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        if key != "ray" { return nil }
        let dx = Double(Self.X0 - x), dy = Double(Self.Y0 - y)
        if dy <= 0.01 { return nil }
        return ["theta1": min(max(degOf(atan2(dx, dy)), 0), 89)]
    }
}

final class CircularMotionModel: ParamModel {
    static let shared = CircularMotionModel()
    private init() {
        super.init("sci.phys.circular_motion", "Dairesel hareket", w: 1.2, h: 1,
                   tags: ["dairesel hareket", "merkezcil kuvvet", "merkezcil ivme", "periyot", "mekanik", "formül"])
    }
    private static let D = [
        ParamDef("r", "r", "Yarıçap", default: 2, min: 0.2, max: 10, step: 0.1, unit: "m"),
        ParamDef("v", "v", "Hız", default: 4, min: 0.1, max: 50, step: 0.5, unit: "m/s"),
        ParamDef("m", "m", "Kütle", default: 1, min: 0.1, max: 100, step: 0.5, unit: "kg"),
    ]
    override var defs: [ParamDef] { Self.D }
    private static let DV = [
        Derived("a", "Merkezcil ivme", unit: "m/s²", solveFor: "v") { $0["v"] * $0["v"] / $0["r"] },
        Derived("F", "Merkezcil kuvvet", unit: "N", solveFor: "v") { $0["m"] * $0["v"] * $0["v"] / $0["r"] },
        Derived("T", "Periyot", unit: "s", solveFor: "r") { 2 * .pi * $0["r"] / $0["v"] },
    ]
    override var derived: [Derived] { Self.DV }
    override func label(_ v: ParamValues) -> [String] {
        ["F = m·v²/r", "a = \(n(v["v"] * v["v"] / v["r"])) m/s²; F = \(n(v["m"] * v["v"] * v["v"] / v["r"])) N", "T = \(n(2 * .pi * v["r"] / v["v"])) s"]
    }
    override var labelRight: Bool { true }
    override var labelSize: Float { 0.055 }
    override func steps(_ v: ParamValues) -> [String] { stepsFor("F = m·v²/r", v) + stepsFor("a = v²/r", v) + stepsFor("T = 2π·r/v", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2 * .pi * v["r"] / v["v"] }

    private static let CX: Float = 0.5, CY: Float = 0.58, RR: Float = 0.3, START = 30.0

    private func body(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues, _ phi: Double) {
        let p = onCircle(Self.CX, Self.CY, Self.RR, Float(-phi))
        let ux = (Self.CX - p.x) / Self.RR, uy = (Self.CY - p.y) / Self.RR
        let tx = -uy, ty = ux
        let vl = min(0.08 + 0.006 * v.f("v"), 0.3)
        b.vec(p.x, p.y, p.x + tx * vl, p.y + ty * vl, head: 0.035, width: 1.1)
        lb.c(p.x + tx * (vl + 0.05), p.y + ty * (vl + 0.05), "v", 0.06)
        b.vec(p.x, p.y, p.x + ux * 0.17, p.y + uy * 0.17, head: 0.035, color: Sc.RED, width: 1)
        lb.c(p.x + ux * 0.24, p.y + uy * 0.24, "F", 0.06, Sc.RED)
        b.circle(p.x, p.y, 0.04).fill(Sc.BLOCK).width(1.1).tag("body")
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        b.circle(Self.CX, Self.CY, Self.RR).dashed().width(0.9)
        b.dot(Self.CX, Self.CY, 0.014)
        let e = onCircle(Self.CX, Self.CY, Self.RR, 180)
        b.line(Self.CX, Self.CY, e.x, e.y).width(0.8)
        lb.c((Self.CX + e.x) / 2, Self.CY - 0.04, "r", 0.06)
        if v.time == nil { body(b, lb, v, Self.START) }
    }

    override func drawMotion(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues, _ t: Double) {
        body(b, lb, v, Self.START + 360 * t / (motionPeriod(v) ?? 1))
    }
}

final class VectorAddModel: ParamModel {
    static let shared = VectorAddModel()
    private init() {
        super.init("sci.phys.vector_add", "Vektör toplama", w: 1.4, h: 1,
                   tags: ["vektör", "bileşke", "paralelkenar", "uç uca", "kuvvet", "mekanik", "formül"])
    }
    private static let D = [
        ParamDef("a", "A", "A vektörünün boyu", default: 3, min: 0, max: 10, step: 0.5),
        ParamDef("alpha", "α", "A vektörünün açısı", kind: .ANGLE, default: 0, min: -180, max: 180, step: 15, unit: "°"),
        ParamDef("b", "B", "B vektörünün boyu", default: 4, min: 0, max: 10, step: 0.5),
        ParamDef("beta", "β", "B vektörünün açısı", kind: .ANGLE, default: 90, min: -180, max: 180, step: 15, unit: "°"),
    ]
    override var defs: [ParamDef] { Self.D }
    static func comps(_ v: ParamValues) -> (Double, Double) {
        (v["a"] * cos(rad(v["alpha"])) + v["b"] * cos(rad(v["beta"])), v["a"] * sin(rad(v["alpha"])) + v["b"] * sin(rad(v["beta"])))
    }
    private static let DV = [
        Derived("R", "Bileşke", unit: "", solveFor: "a") { let c = VectorAddModel.comps($0); return hypot(c.0, c.1) },
        Derived("θ", "Bileşkenin açısı", unit: "°", solveFor: "beta") { let c = VectorAddModel.comps($0); return degOf(atan2(c.1, c.0)) },
    ]
    override var derived: [Derived] { Self.DV }
    override func label(_ v: ParamValues) -> [String] {
        let c = Self.comps(v)
        return ["R = A + B", "R = \(n(hypot(c.0, c.1))); θ = \(n(degOf(atan2(c.1, c.0)), 1))°"]
    }
    override func steps(_ v: ParamValues) -> [String] { stepsFor("R = √(A² + B² + 2A·B·cos(β − α))", v) }
    override var labelRight: Bool { true }
    override var labelSize: Float { 0.055 }

    private static let OX: Float = 0.45, OY: Float = 0.62
    private func scale(_ v: ParamValues) -> Float { min(Float(0.36 / max(1, max(v["a"] + v["b"], 1) / 1.6)), 0.09) }
    private func tipA(_ v: ParamValues, _ s: Float) -> P { P(Self.OX + s * Float(v["a"] * cos(rad(v["alpha"]))), Self.OY - s * Float(v["a"] * sin(rad(v["alpha"])))) }
    private func tipB(_ v: ParamValues, _ s: Float, _ from: P) -> P { P(from.x + s * Float(v["b"] * cos(rad(v["beta"]))), from.y - s * Float(v["b"] * sin(rad(v["beta"])))) }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let s = scale(v), o = P(Self.OX, Self.OY)
        let a = tipA(v, s), bOnly = tipB(v, s, o), end = tipB(v, s, a)
        b.line(o.x, o.y, bOnly.x, bOnly.y).dashed().width(0.7)
        b.line(bOnly.x, bOnly.y, end.x, end.y).dashed().width(0.7)
        if v["a"] > 0 { b.vec(o.x, o.y, a.x, a.y, head: 0.04, color: Sc.BLUE, width: 1.3).tag("A") }
        if v["b"] > 0 { b.vec(a.x, a.y, end.x, end.y, head: 0.04, color: "#43A047", width: 1.3).tag("B") }
        if hypotf(end.x - o.x, end.y - o.y) > 0.02 { b.vec(o.x, o.y, end.x, end.y, head: 0.045, color: Sc.RED, width: 1.6).tag("R") }
        b.dot(o.x, o.y, 0.014)
        lb.c((o.x + a.x) / 2, (o.y + a.y) / 2 - 0.05, "A", 0.065, Sc.BLUE)
        lb.c((a.x + end.x) / 2 + 0.05, (a.y + end.y) / 2, "B", 0.065, "#43A047")
        lb.c((o.x + end.x) / 2 - 0.05, (o.y + end.y) / 2 + 0.03, "R", 0.065, Sc.RED)
    }

    override func handles(_ v: ParamValues) -> [ParamHandle] {
        let s = scale(v), a = tipA(v, s), e = tipB(v, s, a)
        return [ParamHandle(key: "a", x: a.x, y: a.y), ParamHandle(key: "b", x: e.x, y: e.y)]
    }

    override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? {
        let s = Double(scale(v))
        switch key {
        case "a":
            let dx = Double(x - Self.OX) / s, dy = Double(Self.OY - y) / s
            return ["a": hypot(dx, dy), "alpha": degOf(atan2(dy, dx))]
        case "b":
            let a = tipA(v, Float(s))
            let dx = Double(x - a.x) / s, dy = Double(a.y - y) / s
            return ["b": hypot(dx, dy), "beta": degOf(atan2(dy, dx))]
        default: return nil
        }
    }
}
