// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciMechanics.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F3, F5, F9): mekanik. iOS karşılığı üretilir (ios/tools/sci-port/port.py).

fileprivate func flight(_ v: ParamValues) -> Double { (v["v"] * sin(rd(v["a"])) + sqrt(pw(v["v"] * sin(rd(v["a"])), 2.0) + 2 * v["g"] * v["h"])) / v["g"] + 1e-9 }
fileprivate func reach(_ v: ParamValues) -> Double { v["v"] * cos(rd(v["a"])) * flight(v) }
fileprivate func topH(_ v: ParamValues) -> Double { v["h"] + pw(max(v["v"] * sin(rd(v["a"])), 0.0), 2.0) / (2 * v["g"]) }
/// Hava dirençli yörünge (b/m = k): x, y çiftleri. 
fileprivate func dragPath(_ v: ParamValues) -> [Double] {
    var out = [Double]()
    var x = 0.0; var y = v["h"]; var vx = v["v"] * cos(rd(v["a"])); var vy = v["v"] * sin(rd(v["a"]))
    let dt = flight(v) / 400
    for i in (span(1200)) {
        if (i % 8 == 0) { out.add(x); out.add(y) }
        vx = vx - v["k"] * vx * dt; vy = vy - (v["g"] + v["k"] * vy) * dt
        x = x + vx * dt; y = y + vy * dt
        if (y < 0) { break }
    }
    out.add(x); out.add(0.0)
    return out
}

final class CliffShotModel: SciModel {
    static let shared = CliffShotModel()
    private init() { super.init("sci.phys.cliff_shot", "Yükseklikten atış", 1.6, 1.0, "atış, yatay atış, menzil, hava direnci, mekanik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("v", "v", "İlk hız", 15.0, 1.0, 60.0, 1.0, "m/s"), angP("a", "θ", "Atış açısı", 0.0, -60.0, 85.0), numP("h", "h", "Atış yüksekliği", 20.0, 0.0, 100.0, 1.0, "m"),
        numP("k", "k", "Hava direnci katsayısı", 0.0, 0.0, 2.0, 0.1, "1/s"), gravP(),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [
        Derived("t", "Uçuş süresi", unit: "s", solveFor: "h") { flight($0) }, Derived("R", "Menzil", unit: "m", solveFor: "v") { reach($0) }, Derived("H", "En büyük yükseklik", unit: "m", solveFor: "h") { topH($0) },
    ]
    override func label(_ v: ParamValues) -> [String] { ["x = v·cosθ·t;  y = h + v·sinθ·t − g·t²/2", "t = \(nm(flight(v))) s; R = \(nm(reach(v), 1)) m; H = \(nm(topH(v), 1)) m"] }
    override var labelSize: Float { 0.05 }
    override func motionPeriod(_ v: ParamValues) -> Double? { flight(v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let s = min(1.3 / max(reach(v), 1.0), 0.68 / max(topH(v), 1.0))
        let ox = 0.16; let gy = 0.92; let hy = gy - v["h"] * s
        p.line(0.04, gy, 1.56, gy).wd(1.5)
        if (v["h"] > 0) { p.poly([0.04, hy, ox, hy, ox, gy, 0.04, gy], true).fill(Sc.GROUND).wd(1.2); p.dim(0.09, hy, 0.09, gy, "") ; p.txt(0.125, (hy + gy) / 2, "h") }
        let tf = flight(v); let c = v["v"] * cos(rd(v["a"])); let u = v["v"] * sin(rd(v["a"]))
        var xy = [Double]()
        for i in (span(61)) { let t = tf * i.toDouble() / 60; xy.add(ox + c * t * s); xy.add(hy - (u * t - v["g"] * t * t / 2) * s) }
        p.poly(xy).dashed().stroke(sel(v["k"] > 0, "#90A4AE", Sc.BLUE)).wd(1.2).tag("path")
        if (v["k"] > 0) {
            let d = dragPath(v); var e = [Double]()
            for i in (span(d.count / 2)) { e.add(ox + d[i * 2] * s); e.add(gy - d[i * 2 + 1] * s) }
            p.poly(e).stroke(Sc.RED).wd(1.4).tag("drag")
        }
        p.vec(ox, hy, ox + 0.2 * cos(rd(v["a"])), hy - 0.2 * sin(rd(v["a"])), "v", Sc.RED)
        p.dim(ox, 0.96, ox + reach(v) * s, 0.96, "")
        let t = md(tm(v), tf)
        p.circle(ox + c * t * s, hy - (u * t - v["g"] * t * t / 2) * s, 0.028).fill(Sc.RED).wd(1.0).tag("ball")
    }
}

final class FreeFallModel: SciModel {
    static let shared = FreeFallModel()
    private init() { super.init("sci.phys.free_fall", "Serbest düşme", 1.0, 1.0, "serbest düşme, yer çekimi, ivme, hız, mekanik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("h", "h", "Yükseklik", 20.0, 0.5, 500.0, 1.0, "m"), gravP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("t", "Düşme süresi", unit: "s", solveFor: "h") { sqrt(2 * $0["h"] / $0["g"]) }, Derived("v", "Yere çarpma hızı", unit: "m/s", solveFor: "h") { sqrt(2 * $0["g"] * $0["h"]) }]
    override func label(_ v: ParamValues) -> [String] { ["h = g·t²/2", "t = \(nm(sqrt(2 * v["h"] / v["g"]))) s; v = \(nm(sqrt(2 * v["g"] * v["h"]))) m/s"] }
    override func steps(_ v: ParamValues) -> [String] { st("t = √(2h/g)", v) + st("v = √(2g·h)", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { sqrt(2 * v["h"] / v["g"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let y0 = 0.22; let y1 = 0.9; let tf = sqrt(2 * v["h"] / v["g"])
        p.hatch(0.1, y1 + 0.03, 0.9, y1 + 0.03)
        p.dim(0.2, y0, 0.2, y1, ""); p.txt(0.13, 0.55, "h")
        for i in (span(5)) {
            let q = i.toDouble() / 4; let y = y0 + (y1 - y0) * q * q
            p.circle(0.45, y, 0.028).fill("#FFCDD2").wd(0.8).tag("strobe")
            p.vec(0.45, y, 0.45, min(y + 0.13 * q, 0.99), "")
            p.txtL(0.54, y, "t = \(nm(tf * q)) s; v = \(nm(v["g"] * tf * q, 1)) m/s", 0.038)
        }
        let q = md(tm(v), tf) / tf
        p.circle(0.33, y0 + (y1 - y0) * q * q, 0.03).fill(Sc.RED).wd(1.0).tag("ball")
    }
}

fileprivate func boatT(_ v: ParamValues) -> Double { v["d"] / max(v["vk"] * cos(rd(v["a"])), 0.01) }
fileprivate func boatX(_ v: ParamValues) -> Double { (v["va"] - v["vk"] * sin(rd(v["a"]))) * boatT(v) }
final class RiverBoatModel: SciModel {
    static let shared = RiverBoatModel()
    private init() { super.init("sci.phys.river_boat", "Nehir ve kayık", 1.5, 1.0, "bağıl hareket, nehir, kayık, akıntı, hız, vektör, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("vk", "vk", "Kayığın suya göre hızı", 4.0, 0.5, 20.0, 0.5, "m/s"), numP("va", "va", "Akıntının hızı", 3.0, 0.0, 15.0, 0.5, "m/s"),
        angP("a", "α", "Akıntıya karşı yönelme açısı", 0.0, 0.0, 80.0), numP("d", "d", "Nehrin genişliği", 60.0, 5.0, 500.0, 5.0, "m"),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [
        Derived("t", "Geçiş süresi", unit: "s", solveFor: "d") { boatT($0) }, Derived("x", "Sürüklenme", unit: "m", solveFor: "va") { boatX($0) },
        Derived("v", "Kıyıya göre hız", unit: "m/s", solveFor: "vk") { hypot($0["vk"] * cos(rd($0["a"])), $0["va"] - $0["vk"] * sin(rd($0["a"]))) },
    ]
    override func label(_ v: ParamValues) -> [String] { ["t = d/(vk·cosα);  x = (va − vk·sinα)·t", "t = \(nm(boatT(v))) s; x = \(nm(boatX(v), 1)) m"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { boatT(v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let y1 = 0.88; let y0 = 0.28
        p.rect(0.0, y0, 1.5, y1 - y0).fill(Sc.LIQUID).noStroke(); p.line(0.0, y0, 1.5, y0).wd(1.6); p.line(0.0, y1, 1.5, y1).wd(1.6)
        for i in (span(3)) { p.vec(0.08, 0.38 + 0.2 * i.toDouble(), 0.08 + 0.02 * min(v["va"], 9.0), 0.38 + 0.2 * i.toDouble(), "", Sc.LIQUID_DARK) }
        let s = min((y1 - y0) / v["d"], 0.6 / max(abs(boatX(v)), 0.1)); let ox = pick(boatX(v) < 0, 1.0, 0.45); let ex = ox + boatX(v) * s
        let k = 0.045 * 4 / max(max(v["vk"], v["va"]), 4.0)
        p.line(ox, y1, ex, y0).dashed().wd(1.0).tag("track")
        p.line(ox, y0, ox, y1).dotted().wd(0.7)
        p.vec(ox, y1, ox - v["vk"] * sin(rd(v["a"])) * k, y1 - v["vk"] * cos(rd(v["a"])) * k, "vk", Sc.BLUE)
        p.vec(ox, y1, ox + v["va"] * k, y1, "va", Sc.GREEN)
        p.dim(1.38, y0, 1.38, y1, "d")
        p.dim(ox, 0.24, ex, 0.24, ""); p.txt((ox + ex) / 2, 0.2, "x", 0.05)
        let q = md(tm(v), boatT(v)) / boatT(v)
        p.poly([ox + (ex - ox) * q, y1 - (y1 - y0) * q - 0.05, ox + (ex - ox) * q + 0.03, y1 - (y1 - y0) * q + 0.02, ox + (ex - ox) * q - 0.03, y1 - (y1 - y0) * q + 0.02], true).fill(Sc.WOOD).wd(1.1).tag("boat")
    }
}

final class MotionGraphsModel: SciModel {
    static let shared = MotionGraphsModel()
    private init() { super.init("sci.phys.motion_graphs", "Hareket grafikleri", 1.8, 1.0, "konum zaman, hız zaman, ivme zaman, grafik, eğim, alan, kinematik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("x0", "x₀", "İlk konum", 0.0, -20.0, 20.0, 1.0, "m"), numP("v0", "v₀", "İlk hız", 2.0, -20.0, 20.0, 1.0, "m/s"), numP("a", "a", "İvme", 1.0, -10.0, 10.0, 0.5, "m/s²"), numP("t", "t", "Süre", 4.0, 1.0, 20.0, 1.0, "s"),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [
        Derived("x", "Son konum", unit: "m", solveFor: "x0") { $0["x0"] + $0["v0"] * $0["t"] + $0["a"] * $0["t"] * $0["t"] / 2 }, Derived("v", "Son hız", unit: "m/s", solveFor: "v0") { $0["v0"] + $0["a"] * $0["t"] },
        Derived("Δx", "Yer değiştirme", unit: "m", solveFor: "v0") { $0["v0"] * $0["t"] + $0["a"] * $0["t"] * $0["t"] / 2 },
    ]
    override func label(_ v: ParamValues) -> [String] { ["x = x₀ + v₀·t + a·t²/2;  v = v₀ + a·t", "x = \(nm(v["x0"] + v["v0"] * v["t"] + v["a"] * v["t"] * v["t"] / 2)) m; v = \(nm(v["v0"] + v["a"] * v["t"])) m/s"] }
    override func steps(_ v: ParamValues) -> [String] { st("x = x₀ + v₀·t + a·t²/2", v) + st("v = v₀ + a·t", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { v["t"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let tt = v["t"]; let now = (v.time == nil ? tt : md(tm(v), tt))
        for g in (span(3)) {
            let f: (Double) -> Double = { t in pick(g == 0, v["x0"] + v["v0"] * t + v["a"] * t * t / 2, pick(g == 1, v["v0"] + v["a"] * t, v["a"])) }
            var lo = min(0.0, min(f(0.0), f(tt))); var hi = max(0.0, max(f(0.0), f(tt)))
            if (g == 0 && v["a"] != 0.0) { let tv = sc(-v["v0"] / v["a"], 0.0, tt); lo = min(lo, f(tv)); hi = max(hi, f(tv)) }
            if (hi - lo < 1e-9) { hi = 1.0 }
            let x = 0.1 + 0.58 * g.toDouble(); let w = 0.46; let h = 0.52; let y = 0.88; let z = y - h * (0 - lo) / (hi - lo)
            if (g == 1) {
                var xy = [Double](); xy.add(x); xy.add(z)
                for i in (span(41)) { let t = now * i.toDouble() / 40; xy.add(x + (w - 0.06) * t / tt); xy.add(y - h * (f(t) - lo) / (hi - lo)) }
                xy.add(x + (w - 0.06) * now / tt); xy.add(z)
                p.poly(xy, true).fill("#BBDEFB").noStroke().tag("area")
            }
            p.vec(x, z, x + w, z); p.vec(x, y + 0.02, x, y - h - 0.06)
            p.txt(x + w - 0.02, z + 0.045, "t (s)", 0.04); p.txt(x + 0.07, y - h - 0.1, ["x (m)", "v (m/s)", "a (m/s²)"][g], 0.042)
            p.graph(x, y, w - 0.06, h, tt, lo, hi, [Sc.BLUE, Sc.RED, Sc.GREEN][g], f).tag("g:\(g)")
            p.dot(x + (w - 0.06) * now / tt, y - h * (f(now) - lo) / (hi - lo), 0.018, Sc.RED)
        }
    }
}

fileprivate func u1(_ v: ParamValues) -> Double { (v["m1"] * v["v1"] + v["m2"] * v["v2"] - v["m2"] * v["e"] * (v["v1"] - v["v2"])) / (v["m1"] + v["m2"]) }
fileprivate func u2(_ v: ParamValues) -> Double { (v["m1"] * v["v1"] + v["m2"] * v["v2"] + v["m1"] * v["e"] * (v["v1"] - v["v2"])) / (v["m1"] + v["m2"]) }
final class CollisionModel: SciModel {
    static let shared = CollisionModel()
    private init() { super.init("sci.phys.collision", "Çarpışma ve momentum", 1.6, 1.0, "çarpışma, momentum, esnek, esnek olmayan, kinetik enerji, mekanik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("m1", "m₁", "1. cismin kütlesi", 2.0, 0.1, 50.0, 0.5, "kg"), numP("v1", "v₁", "1. cismin hızı", 4.0, -20.0, 20.0, 0.5, "m/s"),
        numP("m2", "m₂", "2. cismin kütlesi", 1.0, 0.1, 50.0, 0.5, "kg"), numP("v2", "v₂", "2. cismin hızı", -1.0, -20.0, 20.0, 0.5, "m/s"),
        numP("e", "e", "Esneklik katsayısı (1 esnek, 0 tam esnek olmayan)", 1.0, 0.0, 1.0, 0.1),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [
        Derived("u₁", "1. cismin son hızı", unit: "m/s", solveFor: "v1") { u1($0) }, Derived("u₂", "2. cismin son hızı", unit: "m/s", solveFor: "v2") { u2($0) }, Derived("p", "Toplam momentum", unit: "kg·m/s", solveFor: "v1") { $0["m1"] * $0["v1"] + $0["m2"] * $0["v2"] },
        Derived("ΔE", "Kaybolan kinetik enerji", unit: "J", solveFor: "e") { ($0["m1"] * (pw($0["v1"], 2.0) - pw(u1($0), 2.0)) + $0["m2"] * (pw($0["v2"], 2.0) - pw(u2($0), 2.0))) / 2 },
    ]
    override func label(_ v: ParamValues) -> [String] { ["m₁·v₁ + m₂·v₂ = m₁·u₁ + m₂·u₂", "u₁ = \(nm(u1(v))) m/s; u₂ = \(nm(u2(v))) m/s; p = \(nm(v["m1"] * v["v1"] + v["m2"] * v["v2"])) kg·m/s"] }
    override func notes(_ v: ParamValues) -> [String] { (v["v1"] <= v["v2"] ? ["NO_COLLISION"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v["v1"] > v["v2"] ? 4.0 : nil) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let r1 = 0.05 + 0.03 * pw(v["m1"], 0.33); let r2 = 0.05 + 0.03 * pw(v["m2"], 0.33); let k = 0.2 / max(max(abs(v["v1"]), abs(v["v2"])), 1.0)
        for row in (span(2)) {
            let y = 0.42 + 0.36 * row.toDouble(); let a = pick(row == 0, v["v1"], u1(v)); let b = pick(row == 0, v["v2"], u2(v))
            p.line(0.05, y + 0.16, 1.55, y + 0.16).wd(1.2)
            p.txtL(0.04, y - 0.12, sel(row == 0, "Önce", "Sonra"), 0.05)
            let gap = pick(row == 0, 0.62, 0.45)
            var x1 = 0.55; var x2 = 0.55 + gap
            if (row == 1 && v["e"] == 0.0) { x2 = x1 + r1 + r2 }
            if (row == 0 && v.time != nil && v["v1"] > v["v2"]) {
                let t = md(tm(v), 4.0) - 2; let q = 0.28 / max(max(abs(v["v1"]), abs(v["v2"])), 1.0)
                x1 = 0.75 - r1 + pick(t < 0, v["v1"], u1(v)) * t * q; x2 = 0.75 + r2 + pick(t < 0, v["v2"], u2(v)) * t * q
            }
            if (x1 > 0.04 && x1 < 1.56) { p.circle(x1, y + 0.16 - r1, r1).fill("#90CAF9").wd(1.1).tag("b1"); p.txt(x1, y + 0.16 - r1, "m₁", 0.045) }
            if (x2 > 0.04 && x2 < 1.56) { p.circle(x2, y + 0.16 - r2, r2).fill("#FFCC80").wd(1.1).tag("b2"); p.txt(x2, y + 0.16 - r2, "m₂", 0.045) }
            if (v.time == nil || row == 1) {
                p.vec(x1, y - 0.06, x1 + a * k, y - 0.06, sel(row == 0, "v₁", "u₁"), Sc.BLUE); p.vec(x2, y - 0.03, x2 + b * k, y - 0.03, sel(row == 0, "v₂", "u₂"), Sc.ORANGE)
            }
        }
    }
}

fileprivate func frMax(_ v: ParamValues) -> Double { v["ms"] * v["m"] * v["g"] }
fileprivate func frNow(_ v: ParamValues) -> Double { pick(v["F"] <= frMax(v), v["F"], min(v["mk"], v["ms"]) * v["m"] * v["g"]) }
final class FrictionModel: SciModel {
    static let shared = FrictionModel()
    private init() { super.init("sci.phys.friction", "Sürtünme kuvveti", 1.7, 1.0, "sürtünme, statik, kinetik, kuvvet, ivme, mekanik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("F", "F", "Uygulanan kuvvet", 30.0, 0.0, 200.0, 5.0, "N"), numP("m", "m", "Kütle", 10.0, 0.5, 50.0, 0.5, "kg"), numP("ms", "μs", "Statik sürtünme katsayısı", 0.5, 0.0, 1.5, 0.05), numP("mk", "μk", "Kinetik sürtünme katsayısı", 0.3, 0.0, 1.5, 0.05),
        gravP(),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("fs", "En büyük statik sürtünme", unit: "N", solveFor: "ms") { frMax($0) }, Derived("f", "Sürtünme kuvveti", unit: "N", solveFor: "mk") { frNow($0) }, Derived("a", "İvme", unit: "m/s²", solveFor: "F") { ($0["F"] - frNow($0)) / $0["m"] }]
    override func label(_ v: ParamValues) -> [String] { ["fs = μs·m·g;  f = μk·m·g", "fs = \(nm(frMax(v), 1)) N; f = \(nm(frNow(v), 1)) N; a = \(nm((v["F"] - frNow(v)) / v["m"])) m/s²"] }
    override func notes(_ v: ParamValues) -> [String] { (v["F"] <= frMax(v) ? ["NO_SLIDE"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v["F"] > frMax(v) ? sqrt(2 * 2 / ((v["F"] - frNow(v)) / v["m"])) : nil) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let per = motionPeriod(v) ?? 1.0; let q = pw(md(tm(v), per) / per, 2.0) * 0.22; let x = 0.34 + q; let y = 0.66; let k = 0.22 / max(max(v["F"], frMax(v)), 1.0)
        p.hatch(0.03, 0.79, 0.86, 0.79)
        p.box(x, y, 0.22, 0.24, "m").tag("block")
        p.vec(x + 0.11, y, x + 0.11 + v["F"] * k, y, "F", Sc.RED); p.vec(x - 0.11, y + 0.09, x - 0.11 - frNow(v) * k, y + 0.09, "f", Sc.BLUE)
        p.vec(x, y - 0.12, x, y - 0.3, "N"); p.vec(x, y + 0.12, x, y + 0.27, ""); p.txt(x + 0.06, y + 0.25, "mg", 0.045)
        // sürtünme–kuvvet grafiği
        let fm = max(frMax(v) * 1.8, max(v["F"] * 1.1, 10.0)); let gx = 1.05; let gy = 0.85; let top = max(frMax(v) * 1.25, 1.0)
        p.axes(gx, gy, 0.58, 0.55, "F", "f")
        p.graph(gx, gy, 0.52, 0.5, fm, 0.0, top, Sc.BLUE) { f in pick(f <= frMax(v), f, min(v["mk"], v["ms"]) * v["m"] * v["g"]) }.tag("curve")
        p.dot(gx + 0.52 * v["F"] / fm, gy - 0.5 * frNow(v) / top, 0.018, Sc.RED)
    }
}

fileprivate func atA(_ v: ParamValues) -> Double { (v["m2"] - v["m1"]) * v["g"] / (v["m1"] + v["m2"]) }
final class AtwoodModel: SciModel {
    static let shared = AtwoodModel()
    private init() { super.init("sci.phys.atwood", "Atwood makinesi", 0.9, 1.0, "atwood, makara, ip gerilmesi, ivme, dinamik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("m1", "m₁", "1. cismin kütlesi", 2.0, 0.1, 50.0, 0.5, "kg"), numP("m2", "m₂", "2. cismin kütlesi", 3.0, 0.1, 50.0, 0.5, "kg"), gravP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("a", "İvme", unit: "m/s²", solveFor: "m2") { atA($0) }, Derived("T", "İp gerilmesi", unit: "N", solveFor: "m1") { 2 * $0["m1"] * $0["m2"] * $0["g"] / ($0["m1"] + $0["m2"]) }]
    override func label(_ v: ParamValues) -> [String] { ["a = (m₂ − m₁)·g/(m₁ + m₂)", "a = \(nm(atA(v))) m/s²; T = \(nm(2 * v["m1"] * v["m2"] * v["g"] / (v["m1"] + v["m2"]))) N"] }
    override func steps(_ v: ParamValues) -> [String] { st("a = (m₂ − m₁)·g/(m₁ + m₂)", v) + st("T = 2m₁·m₂·g/(m₁ + m₂)", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (abs(atA(v)) < 0.01 ? nil : 2 * sqrt(1 / abs(atA(v)))) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let per = motionPeriod(v) ?? 1.0; let d = pick(atA(v) >= 0, 1.0, -1.0) * pw(md(tm(v), per) / per, 2.0) * 0.16
        let y1 = 0.7 - d; let y2 = 0.7 + d
        p.hatch(0.25, 0.2, 0.65, 0.2, -1.0); p.line(0.45, 0.2, 0.45, 0.32).wd(1.4)
        p.circle(0.45, 0.32, 0.11).fill(Sc.METAL).wd(1.3); p.dot(0.45, 0.32)
        p.line(0.34, 0.32, 0.34, y1); p.line(0.56, 0.32, 0.56, y2)
        let a1 = 0.1 + 0.03 * pw(v["m1"], 0.33); let a2 = 0.1 + 0.03 * pw(v["m2"], 0.33)
        p.box(0.34 - a1 * 0.2, y1 + a1 / 2, a1, a1, "m₁", "#90CAF9").tag("m1"); p.box(0.56 + a2 * 0.2, y2 + a2 / 2, a2, a2, "m₂", "#FFCC80").tag("m2")
        p.vec(0.26, y1 - 0.02, 0.26, y1 - 0.15, "T", Sc.BLUE); p.vec(0.66, y2 - 0.02, 0.66, y2 - 0.15, "T", Sc.BLUE)
        if (abs(atA(v)) > 0.01) { p.vec(0.82, 0.62, 0.82, 0.62 + pick(atA(v) > 0, 0.15, -0.15), "a", Sc.RED) }
    }
}

fileprivate func ipF(_ v: ParamValues) -> Double { v["m2"] * v["g"] - v["m1"] * v["g"] * sin(rd(v["a"])) }
fileprivate func ipA(_ v: ParamValues) -> Double {
    let f = v["mu"] * v["m1"] * v["g"] * cos(rd(v["a"])); let d = ipF(v)
    return pick(abs(d) <= f, 0.0, (d - pick(d > 0, f, -f)) / (v["m1"] + v["m2"]))
}
final class InclinePulleyModel: SciModel {
    static let shared = InclinePulleyModel()
    private init() { super.init("sci.phys.incline_pulley", "Eğik düzlem ve makara", 1.6, 1.0, "eğik düzlem, makara, bağlı cisimler, ip gerilmesi, sürtünme, dinamik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("m1", "m₁", "Eğik düzlemdeki kütle", 4.0, 0.1, 50.0, 0.5, "kg"), numP("m2", "m₂", "Asılı kütle", 3.0, 0.1, 50.0, 0.5, "kg"), angP("a", "θ", "Eğim açısı", 30.0, 5.0, 60.0), numP("mu", "μ", "Sürtünme katsayısı", 0.0, 0.0, 1.0, 0.05),
        gravP(),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("a", "İvme", unit: "m/s²", solveFor: "m2") { ipA($0) }, Derived("T", "İp gerilmesi", unit: "N", solveFor: "m2") { $0["m2"] * ($0["g"] - ipA($0)) }]
    override func label(_ v: ParamValues) -> [String] { ["a = (m₂·g − m₁·g·sinθ ∓ μ·m₁·g·cosθ)/(m₁ + m₂)", "a = \(nm(ipA(v))) m/s²; T = \(nm(v["m2"] * (v["g"] - ipA(v)))) N"] }
    override func notes(_ v: ParamValues) -> [String] { (ipA(v) == 0.0 ? ["NO_SLIDE"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (abs(ipA(v)) < 0.01 ? nil : 2 * sqrt(1 / abs(ipA(v)))) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = rd(v["a"]); let L = min(1.0 / cos(t), 0.62 / sin(t)); let bx = 0.1; let by = 0.92; let tx = bx + L * cos(t); let ty = by - L * sin(t)
        p.poly([bx, by, tx, by, tx, ty], true).fill(Sc.GROUND).wd(1.3)
        p.arc(bx, by, 0.16, 0.16, -v["a"], v["a"]).wd(0.8); p.txt(bx + 0.21 * cos(t / 2), by - 0.21 * sin(t / 2), "θ")
        let per = motionPeriod(v) ?? 1.0; let d = pick(ipA(v) >= 0, 1.0, -1.0) * pw(md(tm(v), per) / per, 2.0) * 0.14
        let s = L * 0.45 + d; let cx = bx + s * cos(t) - 0.075 * sin(t); let cy = by - s * sin(t) - 0.075 * cos(t)
        let c = 0.09 * cos(t); let e = 0.09 * sin(t); let f = 0.07 * sin(t); let h = 0.07 * cos(t)
        p.line(cx, cy, tx + 0.02 - 0.05 * sin(t), ty - 0.03 - 0.05 * cos(t)).wd(1.0)
        p.poly([cx - c + f, cy + e + h, cx + c + f, cy - e + h, cx + c - f, cy - e - h, cx - c - f, cy + e - h], true).fill("#90CAF9").wd(1.1).tag("m1"); p.txt(cx, cy, "m₁", 0.048)
        p.circle(tx + 0.02, ty - 0.03, 0.05).fill(Sc.METAL).wd(1.2)
        let y2 = min(ty + 0.22 + d, 0.86)
        p.line(tx + 0.07, ty - 0.03, tx + 0.07, y2 - 0.07); p.box(tx + 0.07, y2, 0.13, 0.13, "m₂", "#FFCC80").tag("m2")
        p.vec(tx + 0.21, y2 - 0.05, tx + 0.21, y2 + 0.1, "", Sc.RED); p.txt(tx + 0.28, y2 + 0.05, "m₂g", 0.042, Sc.RED)
    }
}

final class ForceSumModel: SciModel {
    static let shared = ForceSumModel()
    private init() { super.init("sci.phys.force_sum", "Bileşke kuvvet", 1.2, 1.0, "kuvvet, bileşke, serbest cisim, denge, vektör, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        numP("F1", "F₁", "1. kuvvet", 10.0, 0.0, 100.0, 1.0, "N"), angP("a1", "α₁", "1. kuvvetin açısı", 0.0, -180.0, 180.0, 15.0), numP("F2", "F₂", "2. kuvvet", 8.0, 0.0, 100.0, 1.0, "N"), angP("a2", "α₂", "2. kuvvetin açısı", 120.0, -180.0, 180.0, 15.0),
        numP("F3", "F₃", "3. kuvvet", 6.0, 0.0, 100.0, 1.0, "N"), angP("a3", "α₃", "3. kuvvetin açısı", -90.0, -180.0, 180.0, 15.0),
    ]
    fileprivate func fx(_ v: ParamValues) -> Double { v["F1"] * cos(rd(v["a1"])) + v["F2"] * cos(rd(v["a2"])) + v["F3"] * cos(rd(v["a3"])) }
    fileprivate func fy(_ v: ParamValues) -> Double { v["F1"] * sin(rd(v["a1"])) + v["F2"] * sin(rd(v["a2"])) + v["F3"] * sin(rd(v["a3"])) }
    override func label(_ v: ParamValues) -> [String] { ["R = F₁ + F₂ + F₃", "Rx = \(nm(fx(v))) N; Ry = \(nm(fy(v))) N", "R = \(nm(hypot(fx(v), fy(v)))) N; \(nm(dg(atan2(fy(v), fx(v))), 1))°"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let m = max(max(v["F1"], v["F2"]), max(v["F3"], hypot(fx(v), fy(v)))); let k = 0.3 / max(m, 1.0); let x = 0.6; let y = 0.6
        p.line(0.15, y, 1.05, y).dotted().wd(0.6); p.line(x, 0.22, x, 0.98).dotted().wd(0.6)
        for i in (span(3)) {
            let f = v["F\(i + 1)"]; let a = rd(v["a\(i + 1)"])
            p.vec(x, y, x + f * k * cos(a), y - f * k * sin(a), ["F₁", "F₂", "F₃"][i], [Sc.BLUE, Sc.GREEN, Sc.ORANGE][i])
        }
        p.vec(x, y, x + fx(v) * k, y - fy(v) * k, "R", Sc.RED)
        p.circle(x, y, 0.035).fill(Sc.BLOCK).wd(1.1)
    }
    override func grips(_ v: ParamValues) -> [Grip] {
        let m = max(max(v["F1"], v["F2"]), max(v["F3"], hypot(fx(v), fy(v)))); let k = 0.3 / max(m, 1.0)
        return [Grip("1", 0.6 + v["F1"] * k * cos(rd(v["a1"])), 0.6 - v["F1"] * k * sin(rd(v["a1"]))), Grip("2", 0.6 + v["F2"] * k * cos(rd(v["a2"])), 0.6 - v["F2"] * k * sin(rd(v["a2"]))), Grip("3", 0.6 + v["F3"] * k * cos(rd(v["a3"])), 0.6 - v["F3"] * k * sin(rd(v["a3"])))]
    }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] {
        if (hypot(x - 0.6, 0.6 - y) < 0.03) { return [:] }
        return ["a\(key)": rnd(dg(atan2(0.6 - y, x - 0.6)))]
    }
}

final class TackleModel: SciModel {
    static let shared = TackleModel()
    private init() { super.init("sci.phys.tackle", "Palanga", 0.9, 1.1, "palanga, makara, basit makine, kuvvet kazancı, verim, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("G", "G", "Yük", 120.0, 1.0, 5000.0, 10.0, "N"), intP("n", "n", "Makara sayısı", 4.0, 1.0, 6.0), numP("eta", "η", "Verim", 100.0, 10.0, 100.0, 5.0, "%"), numP("h", "h", "Yükün yükselmesi", 1.0, 0.1, 20.0, 0.5, "m")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("F", "Çekme kuvveti", unit: "N", solveFor: "G") { $0["G"] / ($0["n"] * $0["eta"] / 100) }, Derived("s", "Çekilen ip", unit: "m", solveFor: "h") { $0["n"] * $0["h"] }]
    override func label(_ v: ParamValues) -> [String] { ["F = G/(n·η);  s = n·h", "F = \(nm(v["G"] / (v["n"] * v["eta"] / 100))) N; s = \(nm(v["n"] * v["h"])) m"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = v["n"].toInt(); let up = 0.12 * (1 - cos(2 * PI * md(tm(v), 4.0) / 4)) / 2
        let w = 0.115; let r = w / 2; let yt = 0.36; let yb = 0.74 - up; let x0 = 0.45 - w * n.toDouble() / 2; let pull = 0.68 + up * 1.4
        p.hatch(0.06, 0.22, 0.84, 0.22, -1.0)
        // ip kolları: n tanesi yükü taşır, sonuncusu çekilir; komşu kollar sırayla üst ve alt makaradan geçer
        for i in (span(n + 1)) { p.line(x0 + w * i.toDouble(), pick(i == 0 && n % 2 == 0, 0.22, yt), x0 + w * i.toDouble(), pick(i == n, pull, pick(i == 0 && n % 2 == 1, yb + 0.08, yb))).wd(1.0).tag("rope") }
        for i in (span(n)) {
            let x = x0 + w * i.toDouble() + r; let up1 = (n - 1 - i) % 2 == 0; let y = pick(up1, yt, yb)
            p.line(x, pick(up1, 0.22, yb), x, pick(up1, yt, yb + 0.08)).wd(1.0); p.circle(x, y, r).fill(Sc.METAL).wd(1.2).tag("pulley"); p.dot(x, y)
        }
        p.vec(x0 + w * n.toDouble(), pull, x0 + w * n.toDouble(), pull + 0.13, "F", Sc.RED)
        let xl = x0 + w * (n - 1).toDouble() / 2
        p.line(x0 - 0.02, yb + 0.08, x0 + w * (n - 1).toDouble() + 0.02, yb + 0.08).wd(1.8)
        p.box(xl, yb + 0.16, 0.2, 0.14, "G").tag("load")
    }
}

final class LeverClassModel: SciModel {
    static let shared = LeverClassModel()
    private init() { super.init("sci.phys.lever_class", "Kaldıraç türleri", 1.6, 0.9, "kaldıraç, basit makine, destek, yük, kuvvet, tork, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [
        optP("kind", "Kaldıraç türü", ["lever_1", "lever_2", "lever_3"]), numP("G", "G", "Yük", 60.0, 1.0, 2000.0, 5.0, "N"), numP("dG", "dG", "Yük kolu", 0.5, 0.1, 3.0, 0.1, "m"), numP("dF", "dF", "Kuvvet kolu", 1.5, 0.1, 3.0, 0.1, "m"),
    ]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("F", "Kuvvet", unit: "N", solveFor: "G") { $0["G"] * $0["dG"] / $0["dF"] }, Derived("k", "Kuvvet kazancı", unit: "", solveFor: "dF") { $0["dF"] / $0["dG"] }]
    override func label(_ v: ParamValues) -> [String] { ["F·dF = G·dG", "F = \(nm(v["G"] * v["dG"] / v["dF"])) N; k = \(nm(v["dF"] / v["dG"]))"] }
    override func notes(_ v: ParamValues) -> [String] { ((v.text("kind") == "lever_2" && v["dF"] <= v["dG"]) || (v.text("kind") == "lever_3" && v["dF"] >= v["dG"]) ? ["LEVER_ARMS"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let one = v.text("kind") == "lever_1"; let s = 1.2 / pick(one, v["dG"] + v["dF"], max(v["dG"], v["dF"])); let fx = pick(one, 0.2 + v["dG"] * s, 0.2); let y = 0.55
        let gx = pick(one, 0.2, 0.2 + v["dG"] * s); let kx = fx + v["dF"] * s
        p.rect(min(fx, gx) - 0.04, y, max(max(gx, kx), fx) - min(fx, gx) + 0.08, 0.035).fill(Sc.WOOD).wd(1.2)
        p.poly([fx, y + 0.035, fx + 0.06, y + 0.16, fx - 0.06, y + 0.16], true).fill(Sc.METAL).wd(1.2)
        p.box(gx, y - 0.065, 0.13, 0.13, "G").tag("load")
        p.vec(kx, y + pick(one, -0.2, 0.0), kx, y + pick(one, 0.0, -0.2), "", Sc.RED); p.txt(kx + 0.05, y - 0.17, "F", 0.055, Sc.RED)
        p.dim(fx, 0.79, gx, 0.79, ""); p.txt((fx + gx) / 2, 0.75, "dG", 0.045); p.dim(fx, 0.86, kx, 0.86, ""); p.txt((fx + kx) / 2, 0.82, "dF", 0.045)
    }
}

final class SpringComboModel: SciModel {
    static let shared = SpringComboModel()
    private init() { super.init("sci.phys.spring_combo", "Seri ve paralel yaylar", 1.0, 1.0, "yay, seri, paralel, esneklik, hooke, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Bağlama", ["series", "parallel"]), numP("k1", "k₁", "1. yayın sabiti", 100.0, 1.0, 2000.0, 10.0, "N/m"), numP("k2", "k₂", "2. yayın sabiti", 200.0, 1.0, 2000.0, 10.0, "N/m"), numP("m", "m", "Kütle", 2.0, 0.1, 50.0, 0.5, "kg"), gravP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("k", "Eşdeğer yay sabiti", unit: "N/m", solveFor: "k1") { kEq($0) }, Derived("x", "Uzama", unit: "m", solveFor: "m") { $0["m"] * $0["g"] / kEq($0) }, Derived("T", "Periyot", unit: "s", solveFor: "m") { 2 * PI * sqrt($0["m"] / kEq($0)) }]
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("kind") == "parallel", "k = k₁ + k₂", "1/k = 1/k₁ + 1/k₂"), "k = \(nm(kEq(v), 1)) N/m; x = \(nm(100 * v["m"] * v["g"] / kEq(v), 1)) cm; T = \(nm(2 * PI * sqrt(v["m"] / kEq(v)))) s"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2 * PI * sqrt(v["m"] / kEq(v)) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = sc(v["m"] * v["g"] / kEq(v), 0.0, 1.0); let per = motionPeriod(v) ?? 1.0; let ext = 0.2 * x * (1 + pick(v.time == nil, 0.0, 0.6 * cos(2 * PI * tm(v) / per)))
        p.hatch(0.2, 0.2, 0.8, 0.2, -1.0)
        if (v.text("kind") == "parallel") {
            let y = 0.52 + ext
            p.coil(0.38, 0.2, 0.38, y, 9, 0.045); p.coil(0.62, 0.2, 0.62, y, 9, 0.045); p.line(0.33, y, 0.67, y).wd(1.8)
            p.txt(0.27, 0.38, "k₁"); p.txt(0.73, 0.38, "k₂"); p.line(0.5, y, 0.5, y + 0.05); p.box(0.5, y + 0.12, 0.2, 0.14, "m").tag("mass")
        } else {
            let a = ext * (1 / v["k1"]) / (1 / v["k1"] + 1 / v["k2"]); let y1 = 0.42 + a; let y2 = 0.62 + ext
            p.coil(0.5, 0.2, 0.5, y1, 7, 0.045); p.coil(0.5, y1, 0.5, y2, 7, 0.045); p.dot(0.5, y1, 0.012)
            p.txt(0.38, (0.2 + y1) / 2, "k₁"); p.txt(0.38, (y1 + y2) / 2, "k₂"); p.box(0.5, y2 + 0.07, 0.2, 0.14, "m").tag("mass")
        }
    }
}
fileprivate func kEq(_ v: ParamValues) -> Double { pick(v.text("kind") == "parallel", v["k1"] + v["k2"], v["k1"] * v["k2"] / (v["k1"] + v["k2"])) }

final class OscEnergyModel: SciModel {
    static let shared = OscEnergyModel()
    private init() { super.init("sci.phys.osc_energy", "Basit harmonik hareketin enerjisi", 1.7, 1.0, "basit harmonik hareket, kinetik enerji, potansiyel enerji, yay, grafik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("k", "k", "Yay sabiti", 50.0, 1.0, 1000.0, 5.0, "N/m"), numP("m", "m", "Kütle", 2.0, 0.1, 50.0, 0.5, "kg"), numP("A", "A", "Genlik", 0.2, 0.01, 1.0, 0.05, "m"), numP("q", "x/A", "Konumun genliğe oranı", 0.5, -1.0, 1.0, 0.1)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("T", "Periyot", unit: "s", solveFor: "m") { 2 * PI * sqrt($0["m"] / $0["k"]) }, Derived("E", "Toplam enerji", unit: "J", solveFor: "A") { $0["k"] * $0["A"] * $0["A"] / 2 }, Derived("vm", "En büyük hız", unit: "m/s", solveFor: "A") { $0["A"] * sqrt($0["k"] / $0["m"]) }]
    override func label(_ v: ParamValues) -> [String] { ["E = k·A²/2 = m·v²/2 + k·x²/2", "T = \(nm(2 * PI * sqrt(v["m"] / v["k"]))) s; E = \(nm(v["k"] * v["A"] * v["A"] / 2, 3)) J"] }
    override func steps(_ v: ParamValues) -> [String] { st("T = 2π·√(m/k)", v) + st("E = k·A²/2", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2 * PI * sqrt(v["m"] / v["k"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let per = motionPeriod(v) ?? 1.0; let q = (v.time == nil ? v["q"] : cos(2 * PI * tm(v) / per))
        p.hatch(0.08, 0.6, 0.9, 0.6); p.hatch(0.08, 0.6, 0.08, 0.36, -1.0)
        let x = 0.5 + 0.2 * q; p.coil(0.08, 0.52, x - 0.07, 0.52, 10, 0.04); p.box(x, 0.52, 0.14, 0.16, "m").tag("mass")
        p.line(0.5, 0.36, 0.5, 0.66).dashed().wd(0.7); p.txt(0.5, 0.71, "x = 0", 0.042); p.txt(0.3, 0.71, "−A", 0.042); p.txt(0.7, 0.71, "A", 0.042)
        let e = [1 - q * q, q * q, 1.0]
        for i in (span(3)) { p.rect(0.18 + 0.22 * i.toDouble(), 0.96 - 0.19 * e[i], 0.12, 0.19 * e[i]).fill([Sc.RED, Sc.BLUE, Sc.GREEN][i]).wd(0.8).tag("bar:\(i)"); p.txtL(0.31 + 0.22 * i.toDouble(), 0.93, ["Ek", "Ep", "E"][i], 0.045) }
        p.axes(1.0, 0.9, 0.64, 0.6, "x", "E")
        p.graph(1.03, 0.9, 0.54, 0.5, 2.0, 0.0, 1.0, Sc.RED) { t in 1 - (t - 1) * (t - 1) }; p.graph(1.03, 0.9, 0.54, 0.5, 2.0, 0.0, 1.0, Sc.BLUE) { t in (t - 1) * (t - 1) }
        p.line(1.03, 0.4, 1.57, 0.4).stroke(Sc.GREEN).wd(1.5); p.line(1.3 + 0.27 * q, 0.4, 1.3 + 0.27 * q, 0.9).dashed().wd(0.7)
    }
}

let SCI_MECHANICS: [ParamModel] = [
    CliffShotModel.shared, FreeFallModel.shared, RiverBoatModel.shared, MotionGraphsModel.shared, CollisionModel.shared, FrictionModel.shared, AtwoodModel.shared, InclinePulleyModel.shared, ForceSumModel.shared, TackleModel.shared, LeverClassModel.shared, SpringComboModel.shared, OscEnergyModel.shared,
]
