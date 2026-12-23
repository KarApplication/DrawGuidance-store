// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciWaves.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F3, F9): dalgalar, ses, optik, modern fizik ve ölçme araçları.

final class InterferenceModel: SciModel {
    static let shared = InterferenceModel()
    private init() { super.init("sci.phys.interference", "İki dalganın girişimi", 1.6, 1.1, "girişim, üst üste binme, yapıcı, yıkıcı, faz farkı, dalga, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("A1", "A₁", "1. dalganın genliği", 1.0, 0.0, 5.0, 0.1), numP("A2", "A₂", "2. dalganın genliği", 1.0, 0.0, 5.0, 0.1), numP("l1", "λ₁", "1. dalganın dalga boyu", 2.0, 0.2, 10.0, 0.1, "m"), numP("l2", "λ₂", "2. dalganın dalga boyu", 2.0, 0.2, 10.0, 0.1, "m"), angP("phi", "φ", "Faz farkı", 0.0, 0.0, 360.0, 15.0)]
    override func label(_ v: ParamValues) -> [String] { let a = sqrt(max(v["A1"] * v["A1"] + v["A2"] * v["A2"] + 2 * v["A1"] * v["A2"] * cos(rd(v["phi"])), 0.0)); return (v["l1"] == v["l2"] ? ["A = √(A₁² + A₂² + 2A₁·A₂·cosφ)", "A = \(nm(a))"] : ["y = y₁ + y₂"])}
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = 2 * PI * md(tm(v), 3.0) / 3; let m = max(v["A1"] + v["A2"], 0.1); let names = ["y₁", "y₂", "y"]
        for s in (span(3)) {
            let y = [0.3, 0.55, 0.88][s]; p.line(0.16, y, 1.55, y).stroke("#B0BEC5").wd(0.7); p.txt(0.08, y, names[s], 0.05); var xy = [Double]()
            for i in (span(161)) { let q = i.toDouble() / 160; let x = 6 * q; let a = v["A1"] * sin(2 * PI * x / v["l1"] - t); let b = v["A2"] * sin(2 * PI * x / v["l2"] - t + rd(v["phi"])); xy.add(0.16 + 1.39 * q); xy.add(y - 0.19 / m * pick(s == 0, a, pick(s == 1, b, a + b))) }
            p.poly(xy).stroke([Sc.BLUE, Sc.GREEN, Sc.RED][s]).wd(1.6).tag("wave:\(s)")
        }
    }
}

fileprivate func hK(_ v: ParamValues) -> Double { pick(v.text("kind") == "pipe_closed", 2 * v["n"] - 1, v["n"]) }
final class HarmonicsModel: SciModel {
    static let shared = HarmonicsModel()
    private init() { super.init("sci.phys.harmonics", "Duran dalga ve harmonikler", 1.6, 1.0, "duran dalga, düğüm, karın, tel, boru, harmonik, rezonans, ses, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Ortam", ["str_fixed", "pipe_open", "pipe_closed"]), intP("n", "n", "Kaçıncı harmonik", 3.0, 1.0, 8.0), numP("L", "L", "Uzunluk", 1.0, 0.05, 100.0, 0.1, "m"), numP("v", "v", "Dalganın hızı", 340.0, 1.0, 6000.0, 10.0, "m/s")]
    fileprivate func div(_ v: ParamValues) -> Double { pick(v.text("kind") == "pipe_closed", 4.0, 2.0) }
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("kind") == "pipe_closed", "λ = 4L/(2n − 1);  f = v/λ", "λ = 2L/n;  f = v/λ"), "λ = \(nm(div(v) * v["L"] / hK(v), 3)) m; f = \(nm(v["v"] * hK(v) / (div(v) * v["L"]), 1)) Hz"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let y = 0.58; let x0 = 0.15; let w = 1.3; let c = (v.time == nil ? 1.0 : cos(2 * PI * md(tm(v), 2.0) / 2)); let q = hK(v) * pick(k == "pipe_closed", 0.5, 1.0); let open = k == "pipe_open"
        if (k == "str_fixed") { p.box(x0 - 0.03, y, 0.04, 0.3, "", Sc.METAL); p.box(x0 + w + 0.03, y, 0.04, 0.3, "", Sc.METAL) } else { p.line(x0, y - 0.18, x0 + w, y - 0.18).wd(2.2); p.line(x0, y + 0.18, x0 + w, y + 0.18).wd(2.2); if (k == "pipe_closed") { p.line(x0, y - 0.18, x0, y + 0.18).wd(2.6) } }
        for s in (span(3)) { let a = pick(s == 0, c, pick(s == 1, 1.0, -1.0)) * 0.15; var xy = [Double](); for i in (span(121)) { let z = i.toDouble() / 120; xy.add(x0 + w * z); xy.add(y - a * pick(open, cos(PI * q * z), sin(PI * q * z))) }; if (s == 0) { p.poly(xy).stroke(Sc.RED).wd(1.9).tag("now") } else { p.poly(xy).stroke("#90A4AE").dashed().wd(0.9) } }
        let n = (q + 0.01).toInt(); for i in (span(n + 1)) { let z = (i.toDouble() + pick(open, 0.5, 0.0)) / q; if (z <= 1.0001) { p.dot(x0 + w * z, y, 0.014).tag("node") } }
        p.txt(x0 + w * pick(open, 0.5, 0.0) / q + pick(open, 0.0, 0.04), y + 0.25, "D", 0.045); p.txt(x0 + w * pick(open, 0.0, 0.5) / q + pick(open, 0.03, 0.0), y + 0.25, "K", 0.045, Sc.RED); p.dim(x0, 0.92, x0 + w, 0.92, ""); p.txt(0.8, 0.88, "L", 0.05); p.txtL(1.12, 0.3, "D: düğüm", 0.042); p.txtL(1.12, 0.36, "K: karın", 0.042, Sc.RED)
    }
}

final class SoundWaveModel: SciModel {
    static let shared = SoundWaveModel()
    private init() { super.init("sci.phys.sound_wave", "Ses dalgası", 1.6, 1.0, "ses, frekans, genlik, ince, kalın, şiddet, desibel, boyuna dalga, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f", "f", "Frekans", 440.0, 1.0, 100000.0, 10.0, "Hz"), numP("A", "A", "Genlik (ses şiddeti)", 0.6, 0.05, 1.0, 0.05), numP("v", "v", "Sesin hızı", 340.0, 100.0, 6000.0, 10.0, "m/s")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("λ", "Dalga boyu", unit: "m", solveFor: "f") { $0["v"] / $0["f"] }, Derived("T", "Periyot", unit: "ms", solveFor: "f") { 1000 / $0["f"] }]
    override func label(_ v: ParamValues) -> [String] { ["λ = v/f", "λ = \(nm(v["v"] / v["f"], 3)) m; T = \(nm(1000 / v["f"], 3)) ms", sel(v["f"] < 20, "Ses altı (duyulmaz)", sel(v["f"] > 20000, "Ses üstü (duyulmaz)", sel(v["f"] > 1000, "İnce ses", sel(v["f"] < 250, "Kalın ses", "Orta ses"))))] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        // gösterim: penceredeki dalga sayısı frekansın logaritmasıyla artar
        let k = sc(1 + 1.6 * ln(v["f"] / 20) / 2.3, 1.0, 9.0); let t = md(tm(v), 2.0) / 2; let x0 = 0.3; let w = 1.24
        p.poly([0.06, 0.42, 0.14, 0.42, 0.24, 0.32, 0.24, 0.62, 0.14, 0.52, 0.06, 0.52], true).fill(Sc.METAL).wd(1.2)
        for i in (span(70)) { let q = (i.toDouble() + 0.5) / 70; let x = q - v["A"] / (2 * PI * k) * 0.95 * sin(2 * PI * (k * q - t)); p.line(x0 + w * sc(x, 0.0, 1.0), 0.32, x0 + w * sc(x, 0.0, 1.0), 0.62).stroke("#546E7A").wd(0.9).tag("air") }
        var xy = [Double](); for i in (span(161)) { let q = i.toDouble() / 160; xy.add(x0 + w * q); xy.add(0.82 - 0.12 * v["A"] * cos(2 * PI * (k * q - t))) }
        p.vec(x0, 0.82, x0 + w + 0.03, 0.82); p.poly(xy).stroke(Sc.RED).wd(1.6).tag("wave"); p.txt(0.23, 0.76, "P", 0.045); p.dim(x0 + w * (t + 0.0) / k, 0.97, x0 + w * (t + 1) / k * 1.0, 0.97, ""); p.txt(sc(x0 + w * (t + 0.5) / k, 0.3, 1.5), 0.935, "λ", 0.045)
    }
}

final class DopplerModel: SciModel {
    static let shared = DopplerModel()
    private init() { super.init("sci.phys.doppler", "Doppler olayı", 1.6, 1.0, "doppler, ses, frekans, kaynak, gözlemci, siren, şok dalgası, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f", "f", "Kaynağın frekansı", 500.0, 1.0, 100000.0, 10.0, "Hz"), numP("vs", "vk", "Kaynağın hızı", 100.0, 0.0, 600.0, 10.0, "m/s"), numP("v", "v", "Sesin hızı", 340.0, 100.0, 6000.0, 10.0, "m/s")]
    override func label(_ v: ParamValues) -> [String] { let fast = v["vs"] >= v["v"]; return ["f′ = f·v/(v ∓ vk)", (fast ? "v/vk = \(nm(v["v"] / v["vs"]))" : "f′ = \(nm(v["f"] * v["v"] / (v["v"] - v["vs"]), 1)) Hz (→); \(nm(v["f"] * v["v"] / (v["v"] + v["vs"]), 1)) Hz (←)")] }
    override func notes(_ v: ParamValues) -> [String] { (v["vs"] >= v["v"] ? ["SHOCK_WAVE"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let m = sc(v["vs"] / v["v"], 0.0, 1.8); let t = md(tm(v), 3.0) / 3; let y = 0.6; let x = 0.75 + pick(m > 0.95, 0.35, 0.12 * m)
        for i in (span(6)) { let a = (i.toDouble() + md(t * 6, 1.0)) * 0.06; let cx = x - a * m; let r = a; if (r > 0.008) { p.circle(cx, y, r).stroke(Sc.BLUE).wd(1.1).tag("front") } }
        if (m > 1) { let a = asin(1 / m); let l = 0.42; p.line(x, y, x - l * cos(a), y - l * sin(a)).stroke(Sc.RED).wd(1.6).tag("cone"); p.line(x, y, x - l * cos(a), y + l * sin(a)).stroke(Sc.RED).wd(1.6) }
        p.circle(x, y, 0.026).fill(Sc.RED).wd(1.0).tag("source"); if (m > 0) { p.vec(x, y, x + 0.12 + 0.06 * m, y, "", Sc.RED); p.txt(x + 0.1, y - 0.06, "vk", 0.05, Sc.RED) }
        for s in ([0.12, 1.48]) { p.circle(s, y - 0.06, 0.035).fill("#FFE0B2").wd(1.1); p.line(s, y - 0.025, s, y + 0.07).wd(1.4); p.line(s, y + 0.07, s - 0.03, y + 0.14).wd(1.2); p.line(s, y + 0.07, s + 0.03, y + 0.14).wd(1.2) }
    }
}

final class RippleModel: SciModel {
    static let shared = RippleModel()
    private init() { super.init("sci.phys.ripple", "Dalga leğeninde yansıma ve kırılma", 1.4, 1.0, "su dalgası, dalga leğeni, yansıma, kırılma, derinlik, dalga boyu, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Olay", ["rip_refract", "rip_reflect"]), angP("i", "i", "Gelme açısı", 35.0, 0.0, 75.0), numP("v1", "v₁", "Derin bölgedeki hız", 20.0, 1.0, 100.0, 1.0, "cm/s"), numP("v2", "v₂", "Sığ bölgedeki hız", 12.0, 1.0, 100.0, 1.0, "cm/s"), numP("f", "f", "Frekans", 5.0, 0.1, 100.0, 1.0, "Hz")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "v2" || v.text("kind") == "rip_refract" }
    fileprivate func s2(_ v: ParamValues) -> Double { sin(rd(v["i"])) * v["v2"] / v["v1"] }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "rip_reflect" ? ["i = r;  λ = v/f", "λ = \(nm(v["v1"] / v["f"])) cm"] : ["sin i/sin r = v₁/v₂ = λ₁/λ₂", "λ₁ = \(nm(v["v1"] / v["f"])) cm; λ₂ = \(nm(v["v2"] / v["f"])) cm" + (s2(v) <= 1 ? "; r = \(nm(dg(asin(s2(v))), 1))°" : "")]) }
    override func notes(_ v: ParamValues) -> [String] { (v.text("kind") == "rip_refract" && s2(v) > 1 ? ["TOTAL_REFLECTION"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 1.5 }
    /// Dalga tepeleri: [n] yönünde (birim), kutu içinde y0..y1 bandı. 
    fileprivate func crests(_ p: Pen, _ nx: Double, _ ny: Double, _ l: Double, _ ph: Double, _ y0: Double, _ y1: Double, _ color: String) {
        for i in (span(61)) {
            let c = l * (i.toDouble() - 30 + ph); var pts = [Double]()
            // nx·(x − 0,7) + ny·(y − 0,6) = c doğrusunun bantla kesişimi
            if (abs(nx) > 1e-6) { for y in ([y0, y1]) { let x = 0.7 + (c - ny * (y - 0.6)) / nx; if (x >= 0.05 && x <= 1.35) { pts.add(x); pts.add(y) } } }
            if (abs(ny) > 1e-6) { for x in ([0.05, 1.35]) { let y = 0.6 + (c - nx * (x - 0.7)) / ny; if (y >= y0 && y <= y1) { pts.add(x); pts.add(y) } } }
            if (pts.count >= 4) { p.line(pts[0], pts[1], pts[2], pts[3]).stroke(color).wd(1.2).tag("crest") }
        }
    }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = rd(v["i"]); let ph = md(tm(v), 1.5) / 1.5; let refl = v.text("kind") == "rip_reflect"; let l1 = 0.09
        p.rect(0.05, 0.2, 1.3, 0.4).fill("#B3E5FC").noStroke(); if (refl) { p.hatch(0.05, 0.6, 1.35, 0.6) } else { p.rect(0.05, 0.6, 1.3, 0.36).fill("#E1F5FE").noStroke(); p.line(0.05, 0.6, 1.35, 0.6).wd(1.4) }
        crests(p, sin(a), cos(a), l1, ph, 0.2, 0.6, Sc.BLUE); p.vec(0.7 - 0.3 * sin(a), 0.6 - 0.3 * cos(a), 0.7, 0.6, "", Sc.RED); p.line(0.7, 0.24, 0.7, pick(refl, 0.6, 0.94)).dashed().wd(0.8)
        if (refl) { crests(p, sin(a), -cos(a), l1, ph, 0.2, 0.6, "#81D4FA"); p.vec(0.7, 0.6, 0.7 + 0.3 * sin(a), 0.6 - 0.3 * cos(a), "", Sc.RED) }
        else if (s2(v) <= 1) { let b = asin(s2(v)); crests(p, sin(b), cos(b), l1 * v["v2"] / v["v1"], ph, 0.6, 0.96, Sc.BLUE); p.vec(0.7, 0.6, 0.7 + 0.3 * sin(b), 0.6 + 0.3 * cos(b), "", Sc.RED) }
    }
}

fileprivate func slitI(_ kind: String, _ a: Double, _ d: Double, _ l: Double, _ s: Double) -> Double {
    let b = PI * a * 1000 * s / l; let e = pick(abs(b) < 1e-6, 1.0, pw(sin(b) / pick(abs(b) < 1e-6, 1.0, b), 2.0)); return pick(kind == "slit_single", e, e * pw(cos(PI * d * 1000 * s / l), 2.0))
}
final class SlitModel: SciModel {
    static let shared = SlitModel()
    private init() { super.init("sci.phys.slit", "Kırınım ve çift yarıkta girişim", 1.6, 1.0, "young deneyi, çift yarık, tek yarık, kırınım, girişim, saçak, ışık, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Yarık", ["slit_double", "slit_single"]), numP("l", "λ", "Dalga boyu", 600.0, 380.0, 750.0, 10.0, "nm"), numP("d", "d", "Yarıklar arası uzaklık", 50.0, 5.0, 1000.0, 5.0, "µm"), numP("a", "w", "Yarık genişliği", 10.0, 1.0, 500.0, 5.0, "µm"), numP("L", "L", "Ekran uzaklığı", 2.0, 0.1, 50.0, 0.5, "m")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "d" || v.text("kind") == "slit_double" }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "slit_single" ? ["Δx = λ·L/w", "Δx = \(nm(v["l"] * v["L"] / v["a"], 2)) mm"] : ["Δx = λ·L/d", "Δx = \(nm(v["l"] * v["L"] / v["d"], 2)) mm"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let y = 0.58; let one = k == "slit_single"; let l = v["l"]; let col = sel(l < 450, "#5E35B1", sel(l < 495, "#1E88E5", sel(l < 570, "#43A047", sel(l < 590, "#FBC02D", sel(l < 620, "#FB8C00", "#E53935")))))
        p.vec(0.05, y, 0.36, y, "", col); for i in (span(5)) { p.line(0.1 + 0.06 * i.toDouble(), y - 0.12, 0.1 + 0.06 * i.toDouble(), y + 0.12).stroke(col).wd(1.0) }
        if (one) { p.line(0.44, 0.26, 0.44, y - 0.025).wd(3.0); p.line(0.44, y + 0.025, 0.44, 0.9).wd(3.0) } else { p.line(0.44, 0.26, 0.44, y - 0.07).wd(3.0); p.line(0.44, y - 0.035, 0.44, y + 0.035).wd(3.0); p.line(0.44, y + 0.07, 0.44, 0.9).wd(3.0) }
        let ss = (one ? [0.0] : [-0.052, 0.052])
        for s in (ss) { for i in (span(6)) { let r = 0.08 * (i.toDouble() + 1); p.arc(0.44, y + s, r, r, -40.0, 80.0).stroke(col).wd(0.9).op(0.7).tag("front") } }
        // ekrandaki şiddet: pencere, saçaklar görülecek kadar (çift yarıkta 9 saçak, tekte 3 yan)
        let sm = pick(one, 3.2 * l / (v["a"] * 1000), 4.6 * l / (v["d"] * 1000)); var xy = [Double]()
        for i in (span(65)) { let q = -1 + 2 * i.toDouble() / 64; p.rect(1.1, y + 0.32 * (q - 1.0 / 64), 0.07, 0.0105).fill(col).noStroke().op(sc(pw(slitI(k, v["a"], v["d"], l, sm * q), 0.6), 0.02, 1.0)).tag("fringe") }
        for i in (span(241)) { let q = -1 + 2 * i.toDouble() / 240; xy.add(1.22 + 0.3 * slitI(k, v["a"], v["d"], l, sm * q)); xy.add(y + 0.32 * q) }
        p.rect(1.1, y - 0.33, 0.07, 0.66).wd(1.1); p.line(1.22, y - 0.33, 1.22, y + 0.33).wd(0.7); p.poly(xy).stroke(Sc.RED).wd(1.3).tag("intensity"); p.dim(0.44, 0.95, 1.13, 0.95, ""); p.txt(0.78, 0.91, "L", 0.05)
    }
}

final class PolarizerModel: SciModel {
    static let shared = PolarizerModel()
    private init() { super.init("sci.phys.polarizer", "Polarizasyon", 1.6, 0.9, "polarizasyon, kutuplanma, malus, ışık, süzgeç, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [angP("a", "θ", "Süzgeçler arasındaki açı", 30.0, 0.0, 90.0), numP("I0", "I₀", "Gelen ışığın şiddeti", 100.0, 0.0, 100000.0, 10.0)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("I", "Geçen ışığın şiddeti", unit: "", solveFor: "a") { $0["I0"] / 2 * pw(cos(rd($0["a"])), 2.0) }]
    override func label(_ v: ParamValues) -> [String] { ["I₁ = I₀/2;  I = I₁·cos²θ", "I = \(nm(v["I0"] / 2 * pw(cos(rd(v["a"])), 2.0)))"] }
    fileprivate func filter(_ p: Pen, _ x: Double, _ a: Double) { p.oval(x, 0.52, 0.09, 0.24).fill("#E3F2FD").wd(1.4); for i in (span(5)) { let o = 0.05 * (i.toDouble() - 2) * 1.4; let c = cos(a); let s = sin(a); let l = 0.17 * sqrt(max(1 - pw(o / 0.2, 2.0), 0.0)); p.line(x + 0.4 * (o * c - l * s), 0.52 + o * s + l * c, x + 0.4 * (o * c + l * s), 0.52 + o * s - l * c).stroke("#546E7A").wd(0.9) } }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = rd(v["a"]); let c = cos(a); p.line(0.05, 0.52, 0.42, 0.52).stroke(Sc.ORANGE).wd(1.2); p.line(0.42, 0.52, 1.0, 0.52).stroke(Sc.ORANGE).wd(1.2); if (c > 0.02) { p.line(1.0, 0.52, 1.52, 0.52).stroke(Sc.ORANGE).wd(1.2) }
        for i in (span(4)) { let t = PI / 4 * i.toDouble(); p.line(0.18 - 0.05 * cos(t), 0.52 - 0.12 * sin(t), 0.18 + 0.05 * cos(t), 0.52 + 0.12 * sin(t)).stroke(Sc.RED).wd(1.2).tag("mixed") }
        p.line(0.7, 0.4, 0.7, 0.64).stroke(Sc.RED).wd(1.8); if (c > 0.02) { p.line(1.3 - 0.4 * 0.12 * c * sin(a), 0.52 + 0.12 * c * c, 1.3 + 0.4 * 0.12 * c * sin(a), 0.52 - 0.12 * c * c).stroke(Sc.RED).wd(1.8).tag("after") }
        filter(p, 0.42, 0.0); filter(p, 1.0, a); p.txt(0.18, 0.72, "I₀", 0.05); p.txt(0.7, 0.72, "I₁", 0.05); p.txt(1.3, 0.72, "I", 0.05); p.txt(1.0, 0.82, "θ = \(nm(v["a"]))°", 0.045)
    }
}

final class ShadowModel: SciModel {
    static let shared = ShadowModel()
    private init() { super.init("sci.phys.shadow", "Gölge ve yarı gölge", 1.7, 1.0, "gölge, yarı gölge, ışık kaynağı, tam gölge, optik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("rs", "rk", "Kaynağın yarıçapı", 4.0, 0.0, 50.0, 1.0, "cm"), numP("rc", "rc", "Cismin yarıçapı", 6.0, 1.0, 50.0, 1.0, "cm"), numP("a", "a", "Kaynak–cisim uzaklığı", 50.0, 10.0, 500.0, 5.0, "cm"), numP("b", "b", "Cisim–ekran uzaklığı", 50.0, 10.0, 500.0, 5.0, "cm")]
    fileprivate func um(_ v: ParamValues) -> Double { v["rc"] + (v["rc"] - v["rs"]) * v["b"] / v["a"] }
    fileprivate func pe(_ v: ParamValues) -> Double { v["rc"] + (v["rc"] + v["rs"]) * v["b"] / v["a"] }
    override func label(_ v: ParamValues) -> [String] { ["Rt = rc + (rc − rk)·b/a;  Ry = rc + (rc + rk)·b/a", "Rt = \(nm(max(um(v), 0.0), 1)) cm; Ry = \(nm(pe(v), 1)) cm"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = 1.2 / (v["a"] + v["b"]); let h = 0.32 / max(max(pe(v), v["rs"]), v["rc"]); let y = 0.6; let xs = 0.18; let xc = xs + v["a"] * k; let xe = xs + 1.2; let s = v["rs"] * h; let c = v["rc"] * h; let u = um(v) * h; let q = pe(v) * h
        p.poly([xc, y - c, xe, y - q, xe, y + q, xc, y + c], true).fill("#CFD8DC").noStroke().tag("penumbra"); if (u > 0) { p.poly([xc, y - c, xe, y - u, xe, y + u, xc, y + c], true).fill("#546E7A").noStroke().tag("umbra") } else { let t = c / max(s - c, 1e-6) * (xc - xs); p.poly([xc, y - c, xc + t, y, xc, y + c], true).fill("#546E7A").noStroke().tag("umbra") }
        for z in ([-1.0, 1.0]) { p.line(xs, y - s * z, xe, y + q * z).stroke(Sc.ORANGE).wd(0.9); p.line(xs, y + s * z, xe, y + sc(u, -0.34, 0.34) * z).stroke(Sc.ORANGE).wd(0.9) }
        p.oval(xs, y, max(s * 0.5, 0.012), max(s, 0.012)).fill("#FDD835").wd(1.1).tag("light"); p.oval(xc, y, c * 0.35, c).fill(Sc.BLOCK).wd(1.2).tag("body"); p.rect(xe, 0.24, 0.05, 0.72).fill("#FAFAFA").wd(1.2)
        p.rect(xe, y - q, 0.05, 2 * q).fill("#CFD8DC").noStroke(); if (u > 0) { p.rect(xe, y - u, 0.05, 2 * u).fill("#546E7A").noStroke() }
    }
}

fileprivate func cmDi(_ v: ParamValues) -> Double { let f = pick(v.text("kind") == "mir_convex", -v["f"], v["f"]); return 1 / (1 / f - 1 / v["d"]) }
final class CurvedMirrorModel: SciModel {
    static let shared = CurvedMirrorModel()
    private init() { super.init("sci.phys.curved_mirror", "Çukur ve tümsek ayna", 1.8, 1.0, "çukur ayna, tümsek ayna, odak, görüntü, gerçek, sanal, ışın, optik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Ayna", ["mir_concave", "mir_convex"]), numP("f", "f", "Odak uzaklığı", 10.0, 1.0, 100.0, 1.0, "cm"), numP("d", "do", "Cismin uzaklığı", 25.0, 1.0, 300.0, 1.0, "cm"), numP("h", "ho", "Cismin boyu", 6.0, 0.5, 50.0, 0.5, "cm")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("di", "Görüntünün uzaklığı", unit: "cm", solveFor: "d") { cmDi($0) }, Derived("hi", "Görüntünün boyu", unit: "cm", solveFor: "h") { -$0["h"] * cmDi($0) / $0["d"] }]
    override func label(_ v: ParamValues) -> [String] { let i = cmDi(v); if (!i.isFinite || abs(i) > 1e6) { return ["1/f = 1/do + 1/di", "di = ∞"] }; let m = -i / v["d"]; return ["1/f = 1/do + 1/di", "di = \(nm(i, 1)) cm; hi = \(nm(m * v["h"], 1)) cm; m = \(nm(m))", sel(i > 0, sel(abs(m) > 1.001, "Gerçek, ters, büyük", sel(abs(m) < 0.999, "Gerçek, ters, küçük", "Gerçek, ters, eşit")), sel(m > 1.001, "Sanal, düz, büyük", "Sanal, düz, küçük"))] }
    override func notes(_ v: ParamValues) -> [String] { (abs(cmDi(v)) > 1e6 ? ["IMAGE_INFINITE"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let cx = v.text("kind") == "mir_convex"; let i = cmDi(v); let fin = abs(i) < 1e6; let m = (fin ? -i / v["d"] : 0.0); let far = min(max(max(v["d"], 2.2 * v["f"]), pick(fin && i > 0, i, 0.0)), max(v["d"], v["f"] * 4) * 1.6); let back = pick(cx, 0.55, 0.42); let X = 1.72 - back; let k = (X - 0.08) / far; let y = 0.6; let z = min(0.3 / v["h"], pick(fin, 0.32 / max(abs(m) * v["h"], 0.01), 9.0)); let h = v["h"] * z; let f = v["f"] * k; let s = pick(cx, -1.0, 1.0); let ox = X - v["d"] * k
        p.line(0.04, y, 1.76, y).wd(0.8); var xy = [Double](); for j in (span(25)) { let q = -1 + 2 * j.toDouble() / 24; xy.add(X - s * 0.06 * q * q); xy.add(y + 0.34 * q) }; p.poly(xy).wd(2.2).tag("mirror"); for j in (span(12)) { let q = -0.92 + 1.84 * j.toDouble() / 11; p.line(X - s * 0.06 * q * q, y + 0.34 * q, X - s * 0.06 * q * q + 0.025, y + 0.34 * q - 0.025).wd(0.7) }
        let fx = X - s * f; if (fx < 1.76 && fx > 0.04) { p.dot(fx, y, 0.012); p.txt(fx, y + 0.05, "F", 0.045) }; let mx = X - 2 * s * f; if (mx < 1.76 && mx > 0.04) { p.dot(mx, y, 0.012); p.txt(mx, y + 0.05, "M", 0.045) }
        p.vec(ox, y, ox, y - h, "", Sc.GREEN)
        // asal eksene paralel gelen ışın odaktan (ya da odaktan gelir gibi), tepeye gelen simetrik yansır
        p.ray([ox, y - h, X, y - h]); let e1 = h / f * s; let e2 = h / (v["d"] * k); refl(p, X, y - h, e1, X - 0.06); refl(p, X, y, e2, X - 0.06); p.ray([ox, y - h, X, y])
        if (cx) { p.line(X, y - h, min(fx, 1.76), y - h + (min(fx, 1.76) - X) * -e1).dashed().stroke(Sc.RAY).wd(0.8) }
        if (fin) { let ix = X - i * k; if (ix > 0.03 && ix < 1.77) { if (i < 0) { p.line(X, y - h, ix, y - h + e1 * (X - ix)).dashed().stroke(Sc.RAY).wd(0.8); p.line(X, y, ix, y + e2 * (X - ix)).dashed().stroke(Sc.RAY).wd(0.8) }; p.vec(ix, y, ix, y - m * h, "", sel(i > 0, Sc.BLUE, "#90A4AE")); p.dot(ix, y - m * h, 0.008).tag("image") } }
    }
    /// ([x],[y]) noktasından sola giden yansıyan ışın: her birimde [e] aşağı; kutudan çıkana kadar. 
    fileprivate func refl(_ p: Pen, _ x: Double, _ y: Double, _ e: Double, _ w: Double) { let t = min(w, pick(e > 0, (0.96 - y) / max(e, 1e-6), (y - 0.2) / max(-e, 1e-6))); p.ray([x, y, x - t, y + e * t]) }
    override func grips(_ v: ParamValues) -> [Grip] { let cx = v.text("kind") == "mir_convex"; let i = cmDi(v); let fin = abs(i) < 1e6; let far = min(max(max(v["d"], 2.2 * v["f"]), pick(fin && i > 0, i, 0.0)), max(v["d"], v["f"] * 4) * 1.6); let X = 1.72 - pick(cx, 0.55, 0.42); return [Grip("d", X - v["d"] * (X - 0.08) / far, 0.6)] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { let cx = v.text("kind") == "mir_convex"; let i = cmDi(v); let fin = abs(i) < 1e6; let far = min(max(max(v["d"], 2.2 * v["f"]), pick(fin && i > 0, i, 0.0)), max(v["d"], v["f"] * 4) * 1.6); let X = 1.72 - pick(cx, 0.55, 0.42); return ["d": max(rnd((X - x) * far / (X - 0.08)), 1.0)] }
}

final class EyeDefectModel: SciModel {
    static let shared = EyeDefectModel()
    private init() { super.init("sci.phys.eye_defect", "Göz kusurları ve düzeltici mercek", 1.5, 0.9, "göz, miyop, hipermetrop, retina, kalın kenarlı mercek, ince kenarlı mercek, gözlük, optik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Göz", ["eye_normal", "eye_myopia", "eye_hyperopia"]), togP("lens", "Gözlük", "eye_glasses"), numP("D", "D", "Kusurun derecesi", 2.0, 0.25, 8.0, 0.25, "1/m")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key == "kind" || v.text("kind") != "eye_normal" }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "eye_normal" ? [] : ["D = 1/f", "D = \(sel(v.text("kind") == "eye_myopia", "−", "+"))\(nm(v["D"])); f = \(nm(100 / v["D"] * pick(v.text("kind") == "eye_myopia", -1.0, 1.0), 1)) cm"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let my = k == "eye_myopia"; let g = v.text("lens") != "" && k != "eye_normal"; let x = 1.02; let y = 0.52; let r = 0.28; let ret = x + r; let lx = x - 0.21; let gx = 0.4; let off = 0.02 * v["D"] + 0.03; let fx = pick(k == "eye_normal" || g, ret, pick(my, ret - off, ret + off))
        p.circle(x, y, r).fill("#FFFDF7").wd(1.5); p.arc(x, y, r, r, -60.0, 120.0).stroke(Sc.RED).wd(2.8).tag("retina"); p.arc(x - 0.2, y, 0.13, 0.16, 105.0, 150.0).wd(1.3); p.oval(lx, y, 0.03, 0.1).fill(Sc.LENS).wd(1.2)
        for s in ([-1.0, 1.0]) {
            let h = 0.075 * s; let hl = pick(g, h * pick(my, 1.25, 0.8), h); let end = min(fx, ret + 0.16); let ye = y + hl * (1 - (end - lx) / (fx - lx)); let dash = fx > ret
            if (g) { p.ray([0.05, y + h, gx, y + h]); p.ray([gx, y + h, lx, y + hl]) } else { p.ray([0.05, y + h, lx, y + h]) }
            if (dash) { p.line(lx, y + hl, ret, y + hl * (1 - (ret - lx) / (fx - lx))).stroke(Sc.RAY).wd(1.1).tag("ray"); p.line(ret, y + hl * (1 - (ret - lx) / (fx - lx)), end, ye).stroke(Sc.RAY).dashed().wd(0.9) } else { p.line(lx, y + hl, fx, y).stroke(Sc.RAY).wd(1.1).tag("ray"); if (fx < ret - 0.001) { p.line(fx, y, ret, y - hl * (ret - fx) / (fx - lx)).stroke(Sc.RAY).wd(1.1) } }
        }
        p.dot(min(fx, 1.45), y, 0.014, Sc.RED).tag("focus")
        if (g) { if (my) { p.poly([gx - 0.035, y - 0.16, gx + 0.035, y - 0.16, gx + 0.016, y - 0.08, gx + 0.01, y, gx + 0.016, y + 0.08, gx + 0.035, y + 0.16, gx - 0.035, y + 0.16, gx - 0.016, y + 0.08, gx - 0.01, y, gx - 0.016, y - 0.08], true).fill(Sc.LENS).wd(1.2).tag("lens") } else { p.oval(gx, y, 0.035, 0.16).fill(Sc.LENS).wd(1.2).tag("lens") } }
        p.txt(ret + 0.09, y - 0.24, "retina", 0.045, Sc.RED)
    }
}

fileprivate func lensNames(_ p: Pen, _ a: Double, _ b: Double) { p.txt(a, 0.27, "objektif", 0.04); p.txt(b, 0.22, "oküler", 0.04) }
final class TelescopeModel: SciModel {
    static let shared = TelescopeModel()
    private init() { super.init("sci.phys.telescope", "Teleskop (iki mercekli sistem)", 1.9, 1.0, "teleskop, dürbün, oküler, objektif, büyütme, mercek, optik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f1", "f₁", "Objektifin odak uzaklığı", 100.0, 5.0, 2000.0, 5.0, "cm"), numP("f2", "f₂", "Okülerin odak uzaklığı", 20.0, 0.5, 100.0, 1.0, "cm")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("m", "Büyütme", unit: "", solveFor: "f1") { $0["f1"] / $0["f2"] }, Derived("L", "Mercekler arası uzaklık", unit: "cm", solveFor: "f1") { $0["f1"] + $0["f2"] }]
    override func label(_ v: ParamValues) -> [String] { ["m = f₁/f₂;  L = f₁ + f₂", "m = \(nm(v["f1"] / v["f2"], 1)); L = \(nm(v["f1"] + v["f2"])) cm"] }
    override func steps(_ v: ParamValues) -> [String] { st("m = f₁/f₂", v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let y = 0.58; p.line(0.05, y, 1.85, y).wd(0.7); let q = sc(v["f1"] / (v["f1"] + v["f2"]), 0.46, 0.85); let a = 0.4; let b = 1.45; let f = a + (b - a) * q; let h = 0.07; let k = f - a; let t = b - f
        for z in ([-1.0, 0.0, 1.0]) { let yo = y + 0.15 * z; p.ray([0.06, yo - h * (a - 0.06) / k, a, yo]); p.ray([a, yo, f, y + h]); let yb = y + h + (y + h - yo) * t / k; p.ray([f, y + h, b, yb]); p.ray([b, yb, 1.82, yb - h / t * (1.82 - b)]) }
        p.oval(a, y, 0.03, 0.25).fill(Sc.LENS).wd(1.2); p.oval(b, y, 0.028, 0.18).fill(Sc.LENS).wd(1.2); p.vec(f, y, f, y + h, "", Sc.BLUE); p.dot(f, y, 0.011); p.dim(a, 0.92, f, 0.92, ""); p.txt((a + f) / 2, 0.88, "f₁", 0.045); p.dim(f, 0.92, b, 0.92, ""); p.txt((f + b) / 2, 0.88, "f₂", 0.045); lensNames(p, a, b)
    }
}
final class MicroscopeModel: SciModel {
    static let shared = MicroscopeModel()
    private init() { super.init("sci.phys.microscope_rays", "Mikroskobun ışın yolu", 1.9, 1.0, "mikroskop, oküler, objektif, büyütme, mercek, optik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f1", "f₁", "Objektifin odak uzaklığı", 0.5, 0.1, 10.0, 0.1, "cm"), numP("f2", "f₂", "Okülerin odak uzaklığı", 2.5, 0.5, 20.0, 0.5, "cm"), numP("L", "L", "Tüp uzunluğu", 16.0, 1.0, 50.0, 1.0, "cm")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("m", "Büyütme", unit: "", solveFor: "L") { $0["L"] / $0["f1"] * 25 / $0["f2"] }]
    override func label(_ v: ParamValues) -> [String] { ["m = (L/f₁)·(25/f₂)", "m = \(nm(v["L"] / v["f1"] * 25 / v["f2"], 1))"] }
    override func steps(_ v: ParamValues) -> [String] { st("m = (L/f₁)·(25/f₂)", v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        // gösterim: cisim F₁'in hemen dışında, ara görüntü okülerin odağında
        let y = 0.58; p.line(0.05, y, 1.85, y).wd(0.7); let o = 0.24; let a = 0.5; let i = 1.3; let b = 1.58; let h = 0.06; let m = (i - a) / (a - o); let yi = y + h * m
        p.vec(o, y, o, y - h, "", Sc.GREEN); p.ray([o, y - h, a, y - h, i, yi]); p.ray([o, y - h, a, y, i, yi]); p.vec(i, y, i, yi, "", Sc.BLUE)
        let y1 = yi + (yi - (y - h)) / (i - a) * (b - i); let y2 = yi + (yi - y) / (i - a) * (b - i); let e = (yi - y) / (b - i); p.ray([i, yi, b, y1]); p.ray([i, yi, b, y2]); p.ray([b, y1, 1.82, y1 - e * 0.24]); p.ray([b, y2, 1.82, y2 - e * 0.24])
        p.oval(a, y, 0.028, 0.16).fill(Sc.LENS).wd(1.2); p.oval(b, y, 0.032, 0.34).fill(Sc.LENS).wd(1.2); p.dot(i, y, 0.011); p.dim(a, 0.36, i, 0.36, ""); p.txt((a + i) / 2, 0.32, "L", 0.045); lensNames(p, a, b)
    }
}

final class FiberModel: SciModel {
    static let shared = FiberModel()
    private init() { super.init("sci.phys.fiber", "Fiber optik", 1.7, 0.9, "fiber optik, tam yansıma, kritik açı, kırılma indisi, iletişim, optik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("n1", "n₁", "Çekirdeğin kırılma indisi", 1.5, 1.01, 2.5, 0.01), numP("n2", "n₂", "Kılıfın kırılma indisi", 1.4, 1.0, 2.5, 0.01), angP("a", "θ", "Giriş açısı", 20.0, 0.0, 85.0)]
    fileprivate func inA(_ v: ParamValues) -> Double { 90 - dg(asin(sin(rd(v["a"])) / v["n1"])) }
    fileprivate func crit(_ v: ParamValues) -> Double { (v["n2"] < v["n1"] ? dg(asin(v["n2"] / v["n1"])) : 90.0) }
    override func label(_ v: ParamValues) -> [String] { ["sin θc = n₂/n₁", "θc = \(nm(crit(v), 1))°; i = \(nm(inA(v), 1))°"] }
    override func notes(_ v: ParamValues) -> [String] { (inA(v) <= crit(v) ? ["FIBER_LEAK"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x0 = 0.3; let x1 = 1.6; let y = 0.55; let r = 0.09; p.rect(x0, y - 0.18, x1 - x0, 0.36).fill("#E0E0E0").wd(1.2); p.rect(x0, y - r, x1 - x0, 2 * r).fill("#E3F2FD").wd(1.2); p.txt(1.5, y - 0.14, "n₂", 0.045); p.txt(1.5, y + 0.05, "n₁", 0.045)
        let a = rd(v["a"]); let b = rd(90 - inA(v)); p.ray([x0 - 0.22 * cos(a), y + 0.22 * sin(a), x0, y]); p.line(0.06, y, x0, y).dotted().wd(0.7)
        let ok = inA(v) > crit(v); var xy = [Double](); xy.add(x0); xy.add(y); var x = x0; var yy = y; var d = -1.0; let t = max(tan(b), 1e-4)
        while (x < x1 - 1e-6) { let dx = min((pick(d < 0, yy - (y - r), y + r - yy)) / t, x1 - x); x = x + dx; yy = yy + d * dx * t; xy.add(x); xy.add(yy); d = -d; if (!ok || xy.count > 90) { break } }
        p.poly(xy).stroke(Sc.RAY).wd(1.4).tag("ray")
        if (!ok) { let s = v["n1"] / v["n2"] * sin(rd(inA(v))); let o = asin(min(s, 1.0)); p.vec(x, yy, x + 0.3 * sin(o), yy - 0.3 * cos(o), "", Sc.RED); p.line(x, yy, min(x + 0.3, x1), yy + min(0.3, x1 - x) * t).stroke(Sc.RAY).dashed().wd(0.8).op(0.6) } else { p.vec(x1, yy, x1 + 0.07, yy + d * 0.07 * min(t, 1.0) * 1.0, "", Sc.RED) }
        if (v.time != nil && ok) { let q = md(tm(v), 3.0) / 3 * (xy.count / 2 - 1).toDouble(); let i = min(q.toInt(), xy.count / 2 - 2); p.dot(mix(xy[i * 2], xy[i * 2 + 2], q - i.toDouble()), mix(xy[i * 2 + 1], xy[i * 2 + 3], q - i.toDouble()), 0.022, "#FFC107").tag("pulse") }
    }
}

final class ColorMixModel: SciModel {
    static let shared = ColorMixModel()
    private init() { super.init("sci.phys.color_mix", "Renk karışımı", 1.2, 1.0, "renk, ışık, boya, toplamsal, çıkarmalı, birincil renk, ikincil renk, optik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Karışım", ["mix_light", "mix_paint"]), togP("a", "1. renk", "mix_a_off"), togP("b", "2. renk", "mix_b_off"), togP("c", "3. renk", "mix_c_off")]
    override func paint(_ p: Pen, _ v: ParamValues) {
        let l = v.text("kind") == "mix_light"; let on = [v.text("a") == "", v.text("b") == "", v.text("c") == ""]; let r = 0.23; let cx = [0.6, 0.45, 0.75]; let cy = [0.43, 0.68, 0.68]
        p.rrect(0.08, 0.08, 1.04, 0.87, 0.04).fill(sel(l, "#212121", "#FFFFFF")).wd(1.2); let one = (l ? ["#FF0000", "#00C853", "#2962FF"] : ["#00BCD4", "#E91E63", "#FFEB3B"])
        for i in (span(3)) { if (on[i]) { p.circle(cx[i], cy[i], r).fill(one[i]).noStroke().tag("c:\(i)") } }
        // ikili kesişimler: 0–1, 0–2, 1–2; sonra üçlü
        let two = (l ? ["#FFEB3B", "#FF4DFF", "#00E5FF"] : ["#1A237E", "#2E7D32", "#D32F2F"])
        for k in (span(3)) { let i = pick(k == 2, 1.0, 0.0).toInt(); let j = pick(k == 0, 1.0, 2.0).toInt(); if (on[i] && on[j]) { cut(p, cx, cy, [i, j], r, two[k]) } }
        if (on[0] && on[1] && on[2]) { cut(p, cx, cy, [0, 1, 2], r, sel(l, "#FFFFFF", "#212121")) }
    }
    /// Dairelerin ortak bölgesi (radyal tarama). 
    fileprivate func cut(_ p: Pen, _ cx: [Double], _ cy: [Double], _ ids: [Int], _ r: Double, _ color: String) {
        var mx = 0.0; var my = 0.0; for i in (ids) { mx = mx + cx[i] / ids.count.toDouble(); my = my + cy[i] / ids.count.toDouble() }
        var xy = [Double](); for k in (span(72)) { let t = 2 * PI * k.toDouble() / 72; var d = 9.0; for i in (ids) { let ax = mx - cx[i]; let ay = my - cy[i]; let b = ax * cos(t) + ay * sin(t); d = min(d, -b + sqrt(max(b * b - ax * ax - ay * ay + r * r, 0.0))) }; xy.add(mx + d * cos(t)); xy.add(my + d * sin(t)) }
        p.poly(xy, true).fill(color).noStroke().tag("mix:\(ids.count)")
    }
}

final class PhotoelectricModel: SciModel {
    static let shared = PhotoelectricModel()
    private init() { super.init("sci.phys.photoelectric", "Fotoelektrik olay", 1.7, 1.0, "fotoelektrik, foton, eşik frekansı, bağlanma enerjisi, kinetik enerji, modern fizik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("f", "f", "Işığın frekansı", 8.0, 1.0, 30.0, 0.5, "·10¹⁴ Hz"), numP("W", "Eb", "Bağlanma enerjisi", 2.3, 0.5, 7.0, 0.1, "eV")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("E", "Foton enerjisi", unit: "eV", solveFor: "f") { 0.41357 * $0["f"] }, Derived("Ek", "Elektronun kinetik enerjisi", unit: "eV", solveFor: "f") { max(0.41357 * $0["f"] - $0["W"], 0.0) }, Derived("f₀", "Eşik frekansı", unit: "·10¹⁴ Hz", solveFor: "W") { $0["W"] / 0.41357 }]
    override func label(_ v: ParamValues) -> [String] { ["Ek = h·f − Eb", "h·f = \(nm(0.41357 * v["f"])) eV; Ek = \(nm(max(0.41357 * v["f"] - v["W"], 0.0))) eV; f₀ = \(nm(v["W"] / 0.41357))·10¹⁴ Hz"] }
    override var labelSize: Float { 0.05 }
    override func notes(_ v: ParamValues) -> [String] { (0.41357 * v["f"] < v["W"] ? ["BELOW_THRESHOLD"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 2.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let ek = 0.41357 * v["f"] - v["W"]; let t = md(tm(v), 2.0) / 2; p.rect(0.08, 0.76, 0.7, 0.14).fill(Sc.METAL).wd(1.3); let col = sel(v["f"] < 4.8, Sc.RED, sel(v["f"] < 5.2, Sc.ORANGE, sel(v["f"] < 6, Sc.GREEN, sel(v["f"] < 6.7, Sc.BLUE, "#7E57C2"))))
        for i in (span(3)) { let x = 0.2 + 0.18 * i.toDouble(); var xy = [Double](); for j in (span(41)) { let q = j.toDouble() / 40; let s = 0.02 * sin(2 * PI * (q * (2 + v["f"] / 4) - 3 * t)); xy.add(x - 0.12 + 0.2 * q + s); xy.add(0.34 + 0.4 * q - s * 0.5) }; p.poly(xy).stroke(col).wd(1.2).tag("photon"); if (ek > 0) { let l = 0.12 + 0.1 * min(sqrt(ek), 2.6); let z = pick(v.time == nil, 1.0, t); p.vec(x + 0.1, 0.74, x + 0.1 + 0.5 * l * z, 0.74 - l * z, "", Sc.BLUE); p.circle(x + 0.1 + 0.5 * l * z, 0.74 - l * z, 0.018).fill("#90CAF9").wd(0.9).tag("electron") } }
        let f0 = v["W"] / 0.41357; let fm = max(max(f0 * 1.7, v["f"] * 1.2), 10.0); let em = 0.41357 * fm - v["W"]; p.axes(1.0, 0.76, 0.64, 0.46, "f", "Ek"); let x0 = 1.0 + 0.58 * f0 / fm; p.line(x0, 0.76, 1.58, 0.36).stroke(Sc.RED).wd(1.7).tag("line"); p.txt(x0, 0.8, "f₀", 0.042); p.line(1.0, min(0.76 + 0.4 * v["W"] / em, 0.97), x0, 0.76).dashed().wd(0.7); if (0.76 + 0.4 * v["W"] / em < 0.97) { p.txt(0.93, 0.76 + 0.4 * v["W"] / em, "−Eb", 0.042) }; p.dot(1.0 + 0.58 * v["f"] / fm, 0.76 - 0.4 * max(ek, 0.0) / em, 0.018, Sc.BLUE)
    }
}

final class EnergyLevelsModel: SciModel {
    static let shared = EnergyLevelsModel()
    private init() { super.init("sci.phys.energy_levels", "Hidrojenin enerji seviyeleri", 1.3, 1.1, "enerji seviyesi, tayf, foton, bohr, lyman, balmer, modern fizik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [intP("n2", "n₂", "Başlangıç seviyesi", 3.0, 1.0, 7.0), intP("n1", "n₁", "Bitiş seviyesi", 2.0, 1.0, 7.0), intP("Z", "Z", "Atom numarası (tek elektronlu)", 1.0, 1.0, 10.0)]
    fileprivate func e(_ v: ParamValues, _ n: Double) -> Double { -13.6 * v["Z"] * v["Z"] / (n * n) }
    fileprivate func de(_ v: ParamValues) -> Double { abs(e(v, v["n2"]) - e(v, v["n1"])) }
    override func label(_ v: ParamValues) -> [String] { ["E = −13,6·Z²/n² eV", (de(v) < 1e-9 ? "ΔE = 0" : "ΔE = \(nm(de(v), 3)) eV; λ = \(nm(1239.84 / de(v), 1)) nm"), sel(de(v) < 1e-9, "", sel(1239.84 / max(de(v), 1e-9) < 380, "Morötesi", sel(1239.84 / max(de(v), 1e-9) > 750, "Kızılötesi", "Görünür ışık")))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        // seviye aralıkları okunsun diye 1/n ölçeği
        for i in (span(7)) { let n = i.toDouble() + 1; let y = 1.02 - 0.72 * (1 - 1 / n) / (1 - 1.0 / 8); p.line(0.24, y, 0.95, y).wd(1.5).tag("level:\(i + 1)"); if (i < 5) { p.txt(0.15, y, "n = \(i + 1)", 0.036); p.txtL(0.98, y, "\(nm(e(v, n))) eV", 0.036) } }
        p.line(0.24, 0.3, 0.95, 0.3).dashed().wd(0.9); p.txtL(0.98, 0.29, "0 eV", 0.036); let a = 1.02 - 0.72 * (1 - 1 / v["n2"]) / (1 - 1.0 / 8); let b = 1.02 - 0.72 * (1 - 1 / v["n1"]) / (1 - 1.0 / 8)
        if (de(v) > 1e-9) { let l = 1239.84 / de(v); let c = sel(l < 380, "#7E57C2", sel(l < 450, "#5E35B1", sel(l < 495, Sc.BLUE, sel(l < 570, Sc.GREEN, sel(l < 620, Sc.ORANGE, Sc.RED))))); p.vec(0.5, a, 0.5, b, "", c); let m = (a + b) / 2; var xy = [Double](); for j in (span(41)) { let q = j.toDouble() / 40; xy.add(0.56 + 0.24 * q); xy.add(m - 0.022 * sin(2 * PI * q * 4)) }; p.poly(xy).stroke(c).wd(1.3).tag("photon"); p.head(pick(v["n2"] > v["n1"], 0.83, 0.55), m, pick(v["n2"] > v["n1"], 1.0, -1.0), 0.0, c); p.dot(0.5, a, 0.018, Sc.BLUE) }
    }
}

final class HalfLifeModel: SciModel {
    static let shared = HalfLifeModel()
    private init() { super.init("sci.phys.half_life", "Yarı ömür ve radyoaktif bozunma", 1.7, 1.0, "yarı ömür, radyoaktif, bozunma, aktiflik, çekirdek, modern fizik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("N0", "N₀", "Başlangıç miktarı", 100.0, 1.0, 1000000.0, 10.0, "g"), numP("T", "T½", "Yarı ömür", 8.0, 0.001, 1000000.0, 1.0, "d"), numP("t", "t", "Geçen süre", 16.0, 0.0, 10000000.0, 1.0, "d")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("N", "Kalan miktar", unit: "g", solveFor: "t") { $0["N0"] * pw(0.5, $0["t"] / $0["T"]) }, Derived("n", "Yarı ömür sayısı", unit: "", solveFor: "t") { $0["t"] / $0["T"] }]
    override func label(_ v: ParamValues) -> [String] { ["N = N₀·(1/2)^(t/T½)", "N = \(nm(v["N0"] * pw(0.5, v["t"] / v["T"]), 3)) g; t/T½ = \(nm(v["t"] / v["T"]))"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 6.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = (v.time == nil ? v["t"] / v["T"] : 5 * md(tm(v), 6.0) / 6); let nm5 = max(5.0, min(n * 1.1, 12.0)); p.axes(0.14, 0.88, 0.86, 0.62, "t/T½", "N"); p.graph(0.14, 0.88, 0.8, 0.54, nm5, 0.0, 1.0, Sc.RED) { t in pw(0.5, t) }.tag("curve")
        for i in (span(4)) { let k = i.toDouble() + 1; let x = 0.14 + 0.8 * k / nm5; let y = 0.88 - 0.54 * pw(0.5, k); p.line(x, 0.88, x, y).dashed().wd(0.6); p.line(0.14, y, x, y).dashed().wd(0.6); p.txt(x, 0.925, "\(i + 1)", 0.04) }
        if (n <= 12) { p.dot(0.14 + 0.8 * n / nm5, 0.88 - 0.54 * pw(0.5, n), 0.02, Sc.BLUE).tag("now") }
        // 100 çekirdek: bozunanlar gri (sıra sabit bir karışımla)
        let left = rnd(100 * pw(0.5, n)).toInt(); for i in (span(100)) { let r = (i * 37 + 11) % 100; p.dot(1.1 + 0.058 * (i % 10).toDouble(), 0.3 + 0.058 * (i / 10).toDouble(), 0.02, sel(r < left, Sc.RED, "#CFD8DC")).tag("nucleus") }
    }
}

final class PenetrationModel: SciModel {
    static let shared = PenetrationModel()
    private init() { super.init("sci.phys.penetration", "Alfa, beta ve gama ışınlarının girginliği", 1.6, 0.9, "alfa, beta, gama, radyasyon, girginlik, kurşun, alüminyum, kâğıt, modern fizik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [togP("paper", "Kâğıt", "no_paper"), togP("alu", "Alüminyum", "no_alu"), togP("lead", "Kurşun", "no_lead")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 2.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let pa = v.text("paper") == ""; let al = v.text("alu") == ""; let pb = v.text("lead") == ""; let t = md(tm(v), 2.0) / 2; let ys = [0.28, 0.5, 0.72]; let end = [pick(pa, 0.6, pick(al, 0.88, pick(pb, 1.18, 1.52))), pick(al, 0.88, pick(pb, 1.18, 1.52)), 1.52]; let col = [Sc.RED, Sc.BLUE, "#7E57C2"]
        p.rect(0.05, 0.16, 0.14, 0.68).fill("#FFF59D").wd(1.2); p.txt(0.12, 0.5, "☢", 0.09)
        if (pa) { p.rect(0.6, 0.16, 0.025, 0.68).fill("#FFFFFF").wd(1.1); p.txt(0.61, 0.12, "kâğıt", 0.04) }; if (al) { p.rect(0.88, 0.16, 0.05, 0.68).fill("#CFD8DC").wd(1.1); p.txt(0.9, 0.88, "alüminyum", 0.04) }; if (pb) { p.rect(1.18, 0.16, 0.12, 0.68).fill("#607D8B").wd(1.1); p.txt(1.24, 0.12, "kurşun", 0.04) }
        for i in (span(3)) { let y = ys[i]; p.txt(0.26, y - 0.06, ["α", "β", "γ"][i], 0.06, col[i])
            if (i == 2) { var xy = [Double](); for j in (span(161)) { let q = j.toDouble() / 160; let x = 0.22 + 1.28 * q; let a = pick(pb && x > 1.18, max(1 - (x - 1.18) * 6, 0.25), 1.0) * 0.025; xy.add(x); xy.add(y - a * sin(2 * PI * (q * 22 - 2 * t))) }; p.poly(xy).stroke(col[2]).wd(1.3).tag("gamma") }
            else { p.line(0.22, y, end[i], y).stroke(col[i]).wd(1.5).tag(sel(i == 0, "alpha", "beta")); for j in (span(4)) { let x = 0.22 + (end[i] - 0.22) * md((j.toDouble() + 0.5) / 4 + t, 1.0); p.circle(x, y, pick(i == 0, 0.026, 0.014)).fill(col[i]).wd(0.8) }; if (end[i] < 1.5) { p.line(end[i] - 0.02, y - 0.03, end[i] + 0.02, y + 0.03).wd(1.6); p.line(end[i] - 0.02, y + 0.03, end[i] + 0.02, y - 0.03).wd(1.6) } }
        }
    }
}

final class RelativityModel: SciModel {
    static let shared = RelativityModel()
    private init() { super.init("sci.phys.relativity", "Zaman genişlemesi ve boy kısalması", 1.6, 1.0, "görelilik, einstein, zaman genişlemesi, boy kısalması, ışık hızı, modern fizik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("b", "v/c", "Hızın ışık hızına oranı", 0.8, 0.0, 0.999, 0.05), numP("t0", "t₀", "Gemideki süre", 1.0, 0.01, 1000000.0, 1.0, "s"), numP("L0", "L₀", "Geminin durgun boyu", 100.0, 0.1, 1000000.0, 10.0, "m")]
    fileprivate func g(_ v: ParamValues) -> Double { 1 / sqrt(1 - v["b"] * v["b"]) }
    override func label(_ v: ParamValues) -> [String] { ["γ = 1/√(1 − v²/c²);  t = γ·t₀;  L = L₀/γ", "γ = \(nm(g(v), 3)); t = \(nm(g(v) * v["t0"], 3)) s; L = \(nm(v["L0"] / g(v))) m"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 6.0 }
    fileprivate func clock(_ p: Pen, _ x: Double, _ y: Double, _ a: Double) { p.circle(x, y, 0.1).fill("#FFFFFF").wd(1.3); for i in (span(12)) { let t = PI / 6 * i.toDouble(); p.line(x + 0.085 * cos(t), y + 0.085 * sin(t), x + 0.095 * cos(t), y + 0.095 * sin(t)).wd(0.8) }; p.line(x, y, x + 0.075 * sin(a), y - 0.075 * cos(a)).stroke(Sc.RED).wd(1.7).tag("hand") }
    fileprivate func ship(_ p: Pen, _ x: Double, _ y: Double, _ l: Double, _ c: String) { p.poly([x, y - 0.06, x + l * 0.7, y - 0.06, x + l, y, x + l * 0.7, y + 0.06, x, y + 0.06, x + l * 0.08, y], true).fill(c).wd(1.2).tag("ship"); p.circle(x + l * 0.6, y, min(0.022, l * 0.12)).fill("#E1F5FE").wd(0.9) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = (v.time == nil ? 2 * PI * 0.75 : 2 * PI * md(tm(v), 6.0) / 6); let k = 0.62; let y1 = 0.38; let y2 = 0.74
        ship(p, 0.12, y1, k, "#B0BEC5"); clock(p, 1.35, y1, t); p.dim(0.12, y1 + 0.1, 0.12 + k, y1 + 0.1, ""); p.txt(0.43, y1 + 0.145, "L₀", 0.045); p.txt(1.12, y1, "v = 0", 0.045); ship(p, 0.12, y2, k / g(v), "#90CAF9"); clock(p, 1.35, y2, t / g(v)); p.dim(0.12, y2 + 0.1, 0.12 + k / g(v), y2 + 0.1, ""); p.txt(0.12 + k / g(v) / 2, y2 + 0.145, "L", 0.045); p.txt(1.08, y2, "v = \(nm(v["b"], 3))c", 0.045); if (v["b"] > 0) { p.vec(0.8, y2, 0.8 + 0.15 * v["b"], y2, "", Sc.RED) }
    }
}

final class VernierModel: SciModel {
    static let shared = VernierModel()
    private init() { super.init("sci.phys.vernier", "Kumpas (verniye) okuma", 1.8, 0.8, "kumpas, verniye, ölçme, okuma, milimetre, ölçüm") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("x", "x", "Ölçülen uzunluk", 12.4, 0.0, 40.0, 0.1, "mm"), togP("hide", "Okuma alıştırması", "hide_reading")]
    override func label(_ v: ParamValues) -> [String] { (v.text("hide") != "" ? ["x = ?"] : ["x = \(nm(floor(rnd(v["x"] * 10) / 10 + 1e-9))) + \(nm(md(rnd(v["x"] * 10), 10.0)))·0,1 = \(nm(rnd(v["x"] * 10) / 10)) mm"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = rnd(v["x"] * 10) / 10; let k = 0.026; let x0 = 0.24; let y = 0.42; let s = x0 + x * k
        p.rect(0.1, y - 0.14, 1.64, 0.14).fill(Sc.METAL).wd(1.2); p.poly([0.1, y, x0, y, x0, 0.72, x0 - 0.05, 0.76, 0.1, 0.62], true).fill(Sc.METAL).wd(1.2); if (x > 0.05) { p.rect(x0, 0.6, x * k, 0.1).fill(Sc.BLOCK).wd(1.0).tag("part") }
        p.poly([s, y, min(s + 0.36, 1.78), y, min(s + 0.36, 1.78), y + 0.13, s + 0.1, y + 0.13, s + 0.05, 0.76, s, 0.72], true).fill("#ECEFF1").wd(1.2).tag("slide")
        for i in (span(56)) { let z = x0 + k * i.toDouble(); let h = pick(i % 10 == 0, 0.075, pick(i % 5 == 0, 0.055, 0.035)); p.line(z, y, z, y - h).wd(0.8); if (i % 10 == 0) { p.txt(z, y - 0.1, "\(i)", 0.04) } }
        let hit = md(rnd(x * 10), 10.0).toInt(); for i in (span(11)) { let z = s + k * 0.9 * i.toDouble(); p.line(z, y, z, y + pick(i % 5 == 0, 0.06, 0.04)).stroke(sel(i == hit && v.text("hide") == "", Sc.RED, INK2)).wd(pick(i == hit && v.text("hide") == "", 1.8, 0.8)).tag("vernier"); if (i % 5 == 0) { p.txt(z, y + 0.09, "\(i)", 0.036) } }
    }
}
fileprivate let INK2: String = "@ink"

final class MicrometerModel: SciModel {
    static let shared = MicrometerModel()
    private init() { super.init("sci.phys.micrometer", "Mikrometre okuma", 1.6, 0.8, "mikrometre, ölçme, okuma, milimetre, ölçüm") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("x", "x", "Ölçülen uzunluk", 7.38, 0.0, 15.0, 0.01, "mm"), togP("hide", "Okuma alıştırması", "hide_reading")]
    override func label(_ v: ParamValues) -> [String] { let x = rnd(v["x"] * 100) / 100; let h = floor(x * 2 + 1e-9) / 2; return (v.text("hide") != "" ? ["x = ?"] : ["x = \(nm(h)) + \(nm(rnd((x - h) * 100)))·0,01 = \(nm(x)) mm"])}
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = rnd(v["x"] * 100) / 100; let k = 0.03; let y = 0.46; let x0 = 0.52; let s = x0 + 0.05 + x * k; let h = 0.09
        p.arc(0.27, y, 0.21, 0.26, 40.0, 280.0).wd(5.0).stroke("#90A4AE"); p.rect(0.08, y - 0.035, 0.1, 0.07).fill(Sc.METAL).wd(1.1); p.rect(0.18 + x * 0.014, y - 0.03, x0 - 0.18 - x * 0.014, 0.06).fill(Sc.METAL).wd(1.1).tag("spindle")
        p.rect(x0, y - h, 0.62, 2 * h).fill("#ECEFF1").wd(1.2); p.line(x0 + 0.05, y, s, y).wd(1.0); for i in (span(31)) { let z = x0 + 0.05 + k * i.toDouble() / 2; if (z <= s + 1e-6) { p.line(z, y, z, y + pick(i % 2 == 0, -0.045, 0.04)).wd(0.8); if (i % 10 == 0) { p.txt(z, y - 0.065, "\(i / 2)", 0.036) } } }
        p.poly([s, y - h, s + 0.06, y - 0.13, 1.5, y - 0.13, 1.5, y + 0.13, s + 0.06, y + 0.13, s, y + h], true).fill("#CFD8DC").wd(1.2).tag("thimble")
        let d = md(rnd(x * 100), 50.0); for i in (span(13)) { let n = floor(d) - 6 + i.toDouble(); let yy = y - (n - d) * 0.0135; if (abs(yy - y) <= h) { let q = md(n, 50.0); p.line(s + 0.005, yy, s + pick(md(q, 5.0) == 0.0, 0.05, 0.03), yy).stroke(sel(n == d && v.text("hide") == "", Sc.RED, INK2)).wd(0.9); if (md(q, 5.0) == 0.0) { p.txt(s + 0.085, yy, nm(q), 0.036) } } }
    }
}

final class DynamometerModel: SciModel {
    static let shared = DynamometerModel()
    private init() { super.init("sci.phys.dynamometer", "Dinamometre", 0.7, 1.1, "dinamometre, kuvvet ölçme, ağırlık, yay, newton, ölçüm, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("F", "F", "Kuvvet", 6.0, 0.0, 50.0, 0.5, "N"), numP("max", "Fm", "Ölçeğin sonu", 10.0, 1.0, 50.0, 1.0, "N"), togP("hide", "Okuma alıştırması", "hide_reading")]
    override func label(_ v: ParamValues) -> [String] { (v.text("hide") != "" ? ["F = ?"] : ["F = \(nm(v["F"])) N", "m = \(nm(v["F"] / 9.8, 3)) kg"]) }
    override func notes(_ v: ParamValues) -> [String] { (v["F"] > v["max"] ? ["OUT_OF_RANGE_TOOL"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { nil }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let q = min(v["F"] / v["max"], 1.08); let x = 0.35; let y0 = 0.34; let y = y0 + 0.36 * q; p.arc(x, 0.18, 0.03, 0.03, 90.0, 270.0).wd(1.4); p.line(x, 0.21, x, 0.24).wd(1.4); p.rrect(x - 0.1, 0.24, 0.2, 0.52, 0.02).fill("#F5FBFF").wd(1.3); p.coil(x - 0.04, 0.25, x - 0.04, y, 10, 0.022); p.line(x - 0.07, y, x + 0.02, y).stroke(Sc.RED).wd(2.0).tag("pointer")
        for i in (span(11)) { let z = y0 + 0.036 * i.toDouble(); p.line(x + 0.03, z, x + pick(i % 5 == 0, 0.065, 0.05), z).wd(0.8); if (i % 5 == 0) { p.txtL(x + 0.12, z, nm(v["max"] * i.toDouble() / 10), 0.042) } }
        p.line(x - 0.04, y, x - 0.04, 0.8 + 0.06 * q).wd(1.2); p.box(x - 0.04, 0.87 + 0.06 * q, 0.16, 0.14, "", Sc.BLOCK).tag("load"); p.vec(x + 0.11, 0.84, x + 0.11, 0.84 + 0.14 * min(q + 0.15, 1.0), "", Sc.RED)
    }
}

final class BalanceModel: SciModel {
    static let shared = BalanceModel()
    private init() { super.init("sci.phys.balance", "Eşit kollu terazi", 1.4, 1.0, "eşit kollu terazi, kütle, binici, denge, ölçme, ölçüm, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("m", "m", "Cismin kütlesi", 55.0, 0.0, 1000.0, 5.0, "g"), numP("w", "M", "Ağırlıkların toplamı", 50.0, 0.0, 1000.0, 5.0, "g"), numP("r", "b", "Binicinin kütlesi", 10.0, 0.0, 50.0, 1.0, "g"), intP("n", "n", "Binicinin bölmesi (0–10)", 5.0, 0.0, 10.0)]
    fileprivate func dm(_ v: ParamValues) -> Double { v["w"] + v["r"] * v["n"] / 10 - v["m"] }
    override func label(_ v: ParamValues) -> [String] { ["m = M + b·n/10", "M + b·n/10 = \(nm(v["w"] + v["r"] * v["n"] / 10)) g", sel(abs(dm(v)) < 1e-9, "Dengede", sel(dm(v) > 0, "Sağ kefe ağır", "Sol kefe ağır"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = rd(sc(dm(v) / max(v["m"], 1.0) * 60, -12.0, 12.0)); let x = 0.7; let y = 0.34; let c = cos(a); let s = sin(a); let L = 0.48
        p.line(x, y, x, 0.9).wd(2.6); p.poly([x - 0.2, 0.94, x + 0.2, 0.94, x + 0.14, 0.89, x - 0.14, 0.89], true).fill(Sc.METAL).wd(1.2); p.line(x - L * c, y - L * s, x + L * c, y + L * s).wd(3.0).stroke("#8D6E63").tag("beam"); p.poly([x, y - 0.03, x + 0.02, y + 0.02, x - 0.02, y + 0.02], true).fill(Sc.METAL).wd(1.0)
        for i in (span(11)) { let q = 0.045 * i.toDouble(); p.line(x + q * c + 0.012 * s, y + q * s - 0.012 * c, x + q * c - 0.012 * s, y + q * s + 0.012 * c).wd(0.6) }; let q = 0.045 * v["n"]; p.box(x + q * c, y + q * s - 0.03, 0.025, 0.035, "", Sc.RED).tag("rider")
        for d in ([-1.0, 1.0]) { let px = x + d * L * c; let py = y + d * L * s; p.line(px, py, px - 0.13, py + 0.32); p.line(px, py, px + 0.13, py + 0.32); p.arc(px, py + 0.32, 0.15, 0.05, 0.0, 180.0).wd(1.4); p.line(px - 0.15, py + 0.32, px + 0.15, py + 0.32).wd(1.4); if (d < 0) { p.circle(px, py + 0.26, 0.055).fill("#90CAF9").wd(1.1); p.txt(px, py + 0.26, "m", 0.045) } else { p.box(px, py + 0.27, 0.1, 0.09, "M", Sc.BLOCK) } }
        p.line(x, y, x - 0.2 * sin(a), y + 0.2 * cos(a)).stroke(Sc.RED).wd(1.3).tag("needle")
    }
}

final class MeterReadModel: SciModel {
    static let shared = MeterReadModel()
    private init() { super.init("sci.phys.meter_read", "Ampermetre ve voltmetre okuma", 1.3, 0.9, "ampermetre, voltmetre, ölçme, okuma, ibre, ölçek, ölçüm") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Aygıt", ["met_volt", "met_amp"]), numP("max", "m", "Ölçeğin sonu", 10.0, 0.1, 1000.0, 5.0), numP("x", "x", "Değer", 6.4, 0.0, 1000.0, 0.2), togP("hide", "Okuma alıştırması", "hide_reading")]
    override func label(_ v: ParamValues) -> [String] { let u = sel(v.text("kind") == "met_amp", "A", "V"); return [ (v.text("hide") != "" ? "? \(u)" : "\(nm(v["x"])) \(u)")] }
    override func notes(_ v: ParamValues) -> [String] { (v["x"] > v["max"] ? ["OUT_OF_RANGE_TOOL"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.65; let y = 0.74; let r = 0.44; p.rrect(0.12, 0.16, 1.06, 0.7, 0.05).fill("#FAFAFA").wd(1.5)
        for i in (span(51)) { let a = rd(-150 + 120 * i.toDouble() / 50); let h = pick(i % 10 == 0, 0.06, pick(i % 5 == 0, 0.045, 0.025)); p.line(x + r * cos(a), y + r * sin(a), x + (r - h) * cos(a), y + (r - h) * sin(a)).wd(pick(i % 10 == 0, 1.1, 0.7)); if (i % 10 == 0) { p.txt(x + (r + 0.045) * cos(a), y + (r + 0.045) * sin(a), nm(v["max"] * i.toDouble() / 50), 0.042) } }
        let a = rd(-150 + 120 * min(v["x"] / v["max"], 1.04)); p.line(x, y, x + (r - 0.03) * cos(a), y + (r - 0.03) * sin(a)).stroke(Sc.RED).wd(1.7).tag("needle"); p.dot(x, y, 0.024); p.txt(x, 0.58, sel(v.text("kind") == "met_amp", "A", "V"), 0.1); p.circle(0.22, 0.79, 0.02).fill(Sc.RED).wd(1.0); p.circle(1.08, 0.79, 0.02).fill("#263238").wd(1.0)
    }
}

let SCI_WAVES: [ParamModel] = [
    InterferenceModel.shared, HarmonicsModel.shared, SoundWaveModel.shared, DopplerModel.shared, RippleModel.shared, SlitModel.shared, PolarizerModel.shared, ShadowModel.shared, CurvedMirrorModel.shared, TelescopeModel.shared, MicroscopeModel.shared, EyeDefectModel.shared, FiberModel.shared, ColorMixModel.shared,
    PhotoelectricModel.shared, EnergyLevelsModel.shared, HalfLifeModel.shared, PenetrationModel.shared, RelativityModel.shared, VernierModel.shared, MicrometerModel.shared, DynamometerModel.shared, BalanceModel.shared, MeterReadModel.shared,
]
