// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciLab.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F6): kimyanın eskiden sabit olan düzenekleri parametreli ve canlanır oldu: titrasyon, damıtma, NaCl örgüsü,
// pH çizelgesi. Kimlikler aynıdır; varsayılan durgun görünüm eski çizimin aynısıdır.

/// Laboratuvar sporu (altlık ve çubuk). 
fileprivate func rack(_ p: Pen, _ x: Double, _ top: Double, _ y: Double, _ l: Double, _ r: Double) { p.rrect(l, y, r - l, 0.04, 0.01).fill("#B0BEC5").wd(1.0); p.rect(x - 0.013, top, 0.026, y - top).fill(Sc.METAL).wd(0.9) }
/// Eğik çubuk: (x1,y1)-(x2,y2), yarı kalınlık [w]. 
fileprivate func rod(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ w: Double) -> [Double] { let l = max(hypot(x2 - x1, y2 - y1), 1e-9); let a = -(y2 - y1) / l * w; let b = (x2 - x1) / l * w; return [x1 + a, y1 + b, x2 + a, y2 + b, x2 - a, y2 - b, x1 - a, y1 - b] }
/// Erlenmeyer: boyun yarı genişliği [nh], taban [bh], sıvı yüzeyi [lq]. 
fileprivate func conical(_ p: Pen, _ x: Double, _ top: Double, _ sh: Double, _ bot: Double, _ nh: Double, _ bh: Double, _ lq: Double, _ c: String) {
    let cr = 0.03; let l = hypot(bh - nh, bot - sh); let ux = (bh - nh) / l * cr; let uy = (bot - sh) / l * cr; var r = [Double]()
    // sağ yan: dipten boyna; yuvarlak köşe
    for i in (span(6)) { let t = i.toDouble() / 5; r.add((1 - t) * (1 - t) * (bh - cr) + 2 * t * (1 - t) * bh + t * t * (bh - ux)); r.add((1 - t) * (1 - t) * bot + 2 * t * (1 - t) * bot + t * t * (bot - uy)) }
    let w = nh + (bh - nh) * (lq - sh) / (bot - sh); var g = [Double](); var f = [Double](); var o = [Double](); o.add(x - nh); o.add(top); o.add(x - nh); o.add(sh); g.add(x - nh); g.add(top); g.add(x - nh); g.add(sh); f.add(x - w); f.add(lq)
    for i in (span(6)) { let j = 5 - i; g.add(x - r[2 * j]); g.add(r[2 * j + 1]); f.add(x - r[2 * j]); f.add(r[2 * j + 1]); o.add(x - r[2 * j]); o.add(r[2 * j + 1]) }
    for i in (span(6)) { g.add(x + r[2 * i]); g.add(r[2 * i + 1]); f.add(x + r[2 * i]); f.add(r[2 * i + 1]); o.add(x + r[2 * i]); o.add(r[2 * i + 1]) }
    g.add(x + nh); g.add(sh); g.add(x + nh); g.add(top); o.add(x + nh); o.add(sh); o.add(x + nh); o.add(top); f.add(x + w); f.add(lq)
    p.poly(g, true).fill(Sc.GLASS).noStroke(); p.poly(f, true).fill(c).noStroke().tag("liquid"); p.line(x - w, lq, x + w, lq).stroke("#6FA8C8").wd(0.6); p.poly(o).wd(1.3); p.line(x - nh - 0.015, top, x + nh + 0.015, top).wd(1.3)
}
fileprivate func drop(_ p: Pen, _ x: Double, _ y: Double, _ s: Double, _ c: String) { p.smooth([x, y - 0.02 * s, x + 0.008 * s, y, x + 0.006 * s, y + 0.011 * s, x, y + 0.014 * s, x - 0.006 * s, y + 0.011 * s, x - 0.008 * s, y], true).fill(c).wd(0.6).tag("drop") }
fileprivate func flame(_ p: Pen, _ x: Double, _ y: Double, _ w: Double, _ h: Double, _ c: String, _ e: String) { p.smooth([x - w, y, x - w * 1.15, y - h * 0.3, x - w * 0.35, y - h * 0.7, x, y - h, x + w * 0.35, y - h * 0.7, x + w * 1.15, y - h * 0.3, x + w, y], true).fill(c).stroke(e).wd(0.7) }

final class TitrationSetupModel: SciModel {
    static let shared = TitrationSetupModel()
    private init() { super.init("sci.chem.titration", "Büret ve titrasyon düzeneği", 0.8, 1.1, "büret, titrasyon, asit baz, erlenmeyer, laboratuvar") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("V", "V", "Eklenen baz hacmi", 2.0, 0.0, 50.0, 1.0, "mL"), numP("Ve", "Vₑ", "Dönüm noktası hacmi", 25.0, 5.0, 45.0, 1.0, "mL")]
    override var labelRight: Bool { true }
    override var labelSize: Float { 0.045 }
    fileprivate func vol(_ v: ParamValues) -> Double { if (v.time == nil) { return v["V"] }; let q = md(tm(v), 10.0) / 10; return min(v["Ve"] * 1.12 * sc(q / 0.85, 0.0, 1.0), 50.0) }
    override func label(_ v: ParamValues) -> [String] { let q = vol(v); return (v.time == nil && v.raw["V"] == nil && v.raw["Ve"] == nil ? [""] : ["V = \(nm(q, 1)) mL", sel(q < v["Ve"] * 0.985, "Asidik", sel(q < v["Ve"] * 1.03, "Dönüm noktası", "Bazik"))])}
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.47; let w = 0.026; let q = vol(v); let plain = v.time == nil && v.raw["V"] == nil && v.raw["Ve"] == nil; let e = q / v["Ve"]
        rack(p, 0.13, 0.03, 1.02, 0.04, 0.72); p.rect(0.143, 0.289, x - w - 0.143, 0.022).fill(Sc.METAL).wd(0.8)
        let ty = 0.08 + 0.52 * q / 50 + 0.02; p.rect(x - w, 0.03, w * 2, 0.64).fill(Sc.GLASS).noStroke(); p.rect(x - w, ty, w * 2, 0.67 - ty).fill(Sc.LIQUID).noStroke().tag("burette")
        for i in (span(14)) { let y = 0.08 + i.toDouble() * 0.04; p.line(x - w, y, x - w + pick(i % 5 == 0, 0.03, 0.016), y).wd(0.5) }
        p.line(x - w, 0.03, x - w, 0.67).wd(1.2); p.line(x + w, 0.03, x + w, 0.67).wd(1.2); p.rrect(x - w - 0.012, 0.285, (w + 0.012) * 2, 0.03, 0.008).fill(Sc.METAL_DARK).wd(0.8)
        p.poly([x - w, 0.67, x + w, 0.67, x + 0.009, 0.8, x - 0.009, 0.8], true).fill(Sc.GLASS).wd(1.1); p.rect(x - 0.035, 0.69, 0.07, 0.04).fill("#90A4AE").wd(1.0); p.rrect(x - 0.12, 0.7, 0.24, 0.018, 0.008).fill("#607D8B").wd(0.8)
        // renksiz (asit) → dönüm noktasında kalıcı açık pembe → fazla bazda koyu pembe
        let lq = 0.955 - 0.045 * q / 50; let c = (plain ? "#F8BBD0" : (e < 0.9 ? "#EAF4FA" : (e < 1 ? mixC("#EAF4FA", "#F8BBD0", (e - 0.9) / 0.1) : mixC("#F8BBD0", "#D81B7A", sc((e - 1) / 0.12, 0.0, 1.0)))))
        let pour = v.time == nil || md(tm(v), 10.0) < 8.5; conical(p, x, 0.78, 0.84, 1.02, 0.04, 0.17, lq, c)
        if (pour) { let d = (v.time == nil ? 0.25 : md(tm(v) * 2, 1.0)); drop(p, x, 0.825 + (lq - 0.845) * d * d + 0.012 * pick(v.time == nil, 1.0, 0.0), 1.0, Sc.LIQUID); if (v.time != nil && d < 0.35 && e > 0.55 && e < 1) { p.oval(x, lq + 0.02, 0.03 + 0.09 * d, 0.012 + 0.03 * d).fill("#F06292").noStroke().op(0.75 - 2 * d) } }
    }
}

final class DistillationModel: SciModel {
    static let shared = DistillationModel()
    private init() { super.init("sci.chem.distillation", "Damıtma düzeneği", 1.8, 1.0, "damıtma, soğutucu, kaynama noktası, ayırma, laboratuvar") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f", "f", "Damıtılan", 20.0, 0.0, 100.0, 5.0, "%")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    fileprivate func part(_ v: ParamValues) -> Double { if (v.time == nil) { return v["f"] / 100 }; let q = md(tm(v), 10.0) / 10; return pick(q < 0.94, q / 0.94, (1 - q) / 0.06) * 0.8 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.3; let y = 0.55; let r = 0.15; let h = 0.026; let f = part(v); let t = tm(v); let on = v.time != nil; rack(p, 0.08, 0.06, 0.95, 0.03, 0.56)
        // ısıtıcı ve alev
        p.rrect(x - 0.08, 0.925, 0.16, 0.025, 0.008).fill(Sc.METAL_DARK).wd(0.9); p.rect(x - 0.018, 0.81, 0.036, 0.115).fill(Sc.METAL).wd(0.9); flame(p, x, 0.812, 0.03, 0.095 + pick(on, 0.008 * sin(t * 4 * PI), 0.0), "#BBD6FA", "#5C8FE0")
        // balon ve içindeki sıvı
        let a0 = asin(h / r); var out = [Double](); out.add(x - h); out.add(0.14); for i in (span(49)) { let a = -PI / 2 - a0 - (2 * PI - 2 * a0) * i.toDouble() / 48; out.add(x + r * cos(a)); out.add(y + r * sin(a)) }; out.add(x + h); out.add(0.14); p.poly(out, true).fill(Sc.GLASS).noStroke()
        let ly = 0.565 + 0.09 * f; let b = asin((ly - y) / r); var lq = [Double](); for i in (span(25)) { let a = mix(b, PI - b, i.toDouble() / 24); lq.add(x + r * cos(a)); lq.add(y + r * sin(a)) }; p.poly(lq, true).fill(Sc.LIQUID).noStroke().tag("flask"); let hw = r * cos(b); p.line(x - hw, ly, x + hw, ly).stroke("#6FA8C8").wd(0.6)
        if (on) { for i in (span(9)) { let u = md(t * 0.7 + noise(i, 1.0), 1.0); let by = mix(0.685, ly + 0.012, u); let bx = x + (noise(i, 2.0) - 0.5) * 0.17 + 0.006 * sin(t * 6 * PI / 5 + i.toDouble()); p.circle(bx, by, 0.004 + 0.008 * u).wd(0.6) } } else { for q in ([[-0.05, 0.64, 0.012], [0.03, 0.62, 0.01], [0.07, 0.65, 0.008], [-0.01, 0.67, 0.009]]) { p.circle(x + q[0], max(q[1], ly + 0.02), q[2]).wd(0.6) } }
        // yan kol
        let sx = x + h; let sy = 0.215; let jx = 0.56; let jy = 0.31; p.poly(rod(sx - 0.005, sy + 0.013, jx, jy, 0.012), true).fill(Sc.GLASS).wd(1.1); p.poly(out).wd(1.3)
        p.rect(x - 0.036, 0.1, 0.072, 0.06).fill("#8D6E63").wd(1.0); p.rect(x - 0.008, 0.02, 0.016, 0.2).fill("#FFFFFF").wd(0.8); p.line(x, 0.05, x, 0.21).stroke(Sc.RED).wd(1.2); p.circle(x, 0.225, 0.013).fill(Sc.RED).wd(0.8); p.rect(0.093, 0.12, x - 0.129, 0.02).fill(Sc.METAL).wd(0.8)
        // soğutucu
        let ex = 1.44; let ey = 0.7; let ix = mix(jx, ex, 0.78); let iy = mix(jy, ey, 0.78); let ox = mix(jx, ex, 0.2); let oy = mix(jy, ey, 0.2)
        p.rect(ix - 0.015, iy, 0.03, 0.16).fill("#D6EEFA").wd(1.0); p.rect(ox - 0.015, oy - 0.16, 0.03, 0.16).fill("#D6EEFA").wd(1.0); let m = pick(on, 0.02 * md(t, 1.0) - 0.01, 0.0); p.vec(ix + 0.06, iy + 0.24 - m, ix + 0.06, iy + 0.12 - m, "", Sc.BLUE); p.vec(ox + 0.06, oy - 0.1 - m, ox + 0.06, oy - 0.22 - m, "", Sc.BLUE)
        p.poly(rod(mix(jx, ex, 0.1), mix(jy, ey, 0.1), mix(jx, ex, 0.86), mix(jy, ey, 0.86), 0.06), true).fill("#D6EEFA").wd(1.2)
        if (on) { for i in (span(12)) { let u = md(noise(i, 3.0) - t * 0.2, 1.0); let q = mix(0.14, 0.82, u); let s = pick(i % 2 == 0, 0.038, -0.038); p.circle(mix(jx, ex, q) - s * 0.4, mix(jy, ey, q) + s * 0.9, 0.007).stroke("#64B5F6").wd(0.7) } }
        p.poly(rod(jx, jy, ex, ey, 0.017), true).fill("#FFFFFF").wd(1.0); conical(p, 1.47, 0.66, 0.72, 0.95, 0.045, 0.17, 0.935 - 0.14 * f, Sc.LIQUID); p.poly(rod(ex - 0.02, ey - 0.009, ex, ey, 0.017), true).fill("#FFFFFF").wd(1.0)
        if (on) {
            // buhar: balondan boyna, yan koldan soğutucuya; orada yoğuşup damlar
            for i in (span(16)) {
                let u = md(t * 0.3 + i.toDouble() / 16, 1.0); let w = (noise(i, 4.0) - 0.5) * 0.024; var vx = x + w; var vy = 0.0
                if (u < 0.4) { let g = u / 0.4; vy = mix(ly - 0.01, 0.235, g); vx = x + w * mix(5.0, 1.0, sc(g * 1.6, 0.0, 1.0)) } else { let g = (u - 0.4) / 0.6; vx = mix(sx, mix(jx, ex, 0.3), g); vy = mix(sy + 0.013, mix(jy, ey, 0.3), g) + w * 0.3 }
                p.circle(vx, vy, 0.008).fill("#90CAF9").noStroke().op(0.75).tag("vapour")
            }
            for i in (span(7)) { let u = md(t * 0.3 + i.toDouble() / 7, 1.0); let q = mix(0.3, 1.0, u); p.circle(mix(jx, ex, q) - 0.003, mix(jy, ey, q) + 0.008, 0.0065).fill("#1E88E5").noStroke().tag("vapour") }
            let d = md(t * 1.5, 1.0); let bot = 0.935 - 0.14 * f; if (md(t, 10.0) < 9.4) { drop(p, ex + 0.01, mix(ey + 0.03, bot, d * d), 1.0, Sc.LIQUID) }
        }
    }
}

final class NaclLatticeModel: SciModel {
    static let shared = NaclLatticeModel()
    private init() { super.init("sci.chem.nacl_lattice", "NaCl kristal örgüsü", 1.0, 1.0, "sodyum klorür, iyonik bağ, kristal, örgü, tuz", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0)]
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = 32 + v["rot"] + 36 * tm(v); var pts = [Double](); for i in (span(3)) { for j in (span(3)) { for k in (span(3)) { pts.addAll([(i.toDouble() - 1) * 0.19, (1 - j.toDouble()) * 0.19, (k.toDouble() - 1) * 0.19]) } } }
        let q = spin(pts, a, 22.0); var z = [Double](); var e = [Int](); for i in (span(27)) { z.add(q[3 * i + 2]); e.add(i); e.add(-1) }
        for i in (span(27)) { for s in ([9, 3, 1]) { let c = (s == 9 ? i / 9 : (s == 3 ? (i / 3) % 3 : i % 3)); if (c < 2) { e.add(i); e.add(i + s); z.add((q[3 * i + 2] + q[3 * (i + s) + 2]) / 2 - 0.001) } } }
        for g in (depthOrder(z)) {
            let i = e[2 * g]; let j = e[2 * g + 1]; let x = 0.5 + q[3 * i]; let y = 0.5 - q[3 * i + 1]
            if (j >= 0) { p.line(x, y, 0.5 + q[3 * j], 0.5 - q[3 * j + 1]).stroke("#78909C").wd(0.8) } else { let na = (i / 9 + (i / 3) % 3 + i % 3) % 2 == 0; let r = pick(na, 0.042, 0.068); p.circle(x, y, r).fill(sel(na, "#9575CD", "#81C784")).wd(0.8); p.oval(x - r * 0.35, y - r * 0.4, r * 0.28, r * 0.18, -35.0).fill("#FFFFFF").noStroke().op(0.6) }
        }
    }
}

final class PhScaleModel: SciModel {
    static let shared = PhScaleModel()
    private init() { super.init("sci.chem.ph_scale", "pH çizelgesi", 2.4, 0.75, "ph, asit, baz, nötr, indikatör, turnusol") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("ph", "pH", "pH", 7.0, 0.0, 14.0, 0.5)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("H", "Hidrojen iyonu derişimi", unit: "mol/L", solveFor: "ph") { pw(10.0, -$0["ph"]) }, Derived("OH", "Hidroksit iyonu derişimi", unit: "mol/L", solveFor: "ph") { pw(10.0, $0["ph"] - 14) }]
    override func sweepable(_ v: ParamValues? = nil) -> [ParamDef] { defs }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let c = ["#EE1C25", "#F26724", "#F8C611", "#F5ED1C", "#B5D333", "#84C341", "#4DB749", "#33A94B", "#22B46B", "#0AB8B6", "#4690CD", "#3853A4", "#5A51A2", "#63459D", "#462C83"]; let x = 0.075; let w = 0.15; let t = 0.1; let h = 0.26
        for i in (span(15)) { p.rect(x + i.toDouble() * w, t, w, h).fill(c[i]).wd(0.8); p.txt(x + (i.toDouble() + 0.5) * w, t + h + 0.07, "\(i)", 0.075) }
        p.rect(x, t, w * 15, h).wd(1.3); let y = t + h + 0.17; p.vec(x + 6.3 * w, y, x + 0.1 * w, y); p.vec(x + 8.7 * w, y, x + 14.9 * w, y); p.txt(x + 3.2 * w, y + 0.09, "asidik", 0.08); p.txt(x + 7.5 * w, y, "nötr", 0.08); p.txt(x + 11.8 * w, y + 0.09, "bazik", 0.08)
        // gösterge yalnız değer girilince ya da taranırken görünür
        if (v.raw["ph"] != nil) { let q = v["ph"]; let g = x + (q + 0.5) * w; p.poly([g, t + 0.05, g - 0.04, t - 0.06, g + 0.04, t - 0.06], true).fill("#263238").wd(1.0).tag("pointer"); p.line(g, t + 0.05, g, t + h).stroke("#FFFFFF").wd(1.6); p.txt(x + 7.5 * w, y + 0.18, "pH = \(nm(q, 1)); [H⁺] = \(big(pw(10.0, -q))) mol/L", 0.06) }
    }
    override func grips(_ v: ParamValues) -> [Grip] { [Grip("ph", 0.075 + (v["ph"] + 0.5) * 0.15, 0.05)] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { ["ph": sc(rnd(((x - 0.075) / 0.15 - 0.5) * 10) / 10, 0.0, 14.0)] }
}

let SCI_LAB: [ParamModel] = [TitrationSetupModel.shared, DistillationModel.shared, NaclLatticeModel.shared, PhScaleModel.shared]
