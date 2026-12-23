// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciChem.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (kimya Madde 5 kalanı ve Madde 8): maddenin hâlleri, çözeltiler, bağlar, tepkimeler, denge, asit–baz, elektrokimya, gazlar.

/// 0..1 arasında gidip gelen konum (duvarlardan yansıma). 
fileprivate func bounce(_ x: Double) -> Double { 1 - abs(1 - md(x, 2.0)) }

final class StatesModel: SciModel {
    static let shared = StatesModel()
    private init() { super.init("sci.chem.states", "Maddenin hâlleri (tanecik modeli)", 1.0, 1.0, "katı, sıvı, gaz, tanecik, hâl, sıcaklık, maddenin hâlleri") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("T", "T", "Sıcaklık", 25.0, -100.0, 300.0, 5.0, "°C"), numP("Te", "Te", "Erime noktası", 0.0, -100.0, 300.0, 5.0, "°C"), numP("Tk", "Tk", "Kaynama noktası", 100.0, -100.0, 300.0, 5.0, "°C")]
    override func label(_ v: ParamValues) -> [String] { [sel(v["T"] < v["Te"], "Katı", sel(v["T"] < v["Tk"], "Sıvı", "Gaz")), "T = \(nm(v["T"])) °C"] }
    override func notes(_ v: ParamValues) -> [String] { (v["Tk"] <= v["Te"] ? ["BOIL_BELOW_MELT"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = tm(v); let k = sqrt((v["T"] + 273.15) / 298); let solid = v["T"] < v["Te"]; let gas = !solid && v["T"] >= v["Tk"]; let r = 0.036
        p.poly([0.2, 0.24, 0.2, 0.92, 0.8, 0.92, 0.8, 0.24]).wd(1.8); if (gas) { p.line(0.2, 0.24, 0.8, 0.24).wd(1.8) }
        if (!solid && !gas) { p.rect(0.2, 0.6, 0.6, 0.32).fill("#E3F2FD").noStroke() }
        for i in (span( (gas ? 12 : 28))) {
            let z = i.toDouble(); let a = 2 * PI * md(z * 0.618, 1.0); var x = 0.5; var y = 0.5
            if (solid) { let w = 0.007 * k; x = 0.284 + 0.072 * (i % 7).toDouble() + w * sin(2 * PI * t * 2 + a); y = 0.88 - 0.075 * (i / 7).toDouble() + w * cos(2 * PI * t * 2 + 2 * a) }
            else if (gas) { x = 0.24 + 0.52 * bounce(md(z * 0.618, 1.0) * 2 + 0.5 * k * t * cos(a)); y = 0.28 + 0.6 * bounce(md(z * 0.7548, 1.0) * 2 + 0.5 * k * t * sin(a)) }
            else { x = 0.262 + 0.08 * (i % 7).toDouble() + 0.01 * sin(PI * t + a); y = 0.88 - 0.077 * (i / 7).toDouble() + 0.007 * cos(PI * t + 2 * a) - 0.012 * (i % 2).toDouble() }
            p.circle(x, y, r).fill(sel(solid, "#64B5F6", sel(gas, "#EF9A9A", "#4FC3F7"))).wd(0.9).tag("particle")
        }
    }
}

/// Suyun yaklaşık faz sınırları (log10 P(atm)); üçlü nokta 0,01 °C / 0,00604 atm, kritik nokta 374 °C / 218 atm. 
/// 1/T ile doğrusal iki parça: üçlü nokta → 100 °C (1 atm) → kritik nokta. 
fileprivate func lgVap(_ t: Double) -> Double { let u = 1 / (t + 273.15); return pick(t < 100, mix(-2.219, 0.0, (1 / 273.16 - u) / (1 / 273.16 - 1 / 373.15)), mix(0.0, 2.338, (1 / 373.15 - u) / (1 / 373.15 - 1 / 647.1))) }
fileprivate func lgSub(_ t: Double) -> Double { -2.219 - (1 / (t + 273.15) - 1 / 273.16) * 2668 }
fileprivate func waterPhase(_ t: Double, _ lp: Double) -> String { let melt = 0.01 - 0.0074 * pw(10.0, lp); return (t < 0.01 && lp < lgSub(t) ? "Gaz" : (t < melt ? "Katı" : (t > 374 && lp > 2.338 ? "Süperkritik akışkan" : (lp < lgVap(min(t, 374.0)) || t > 374 ? "Gaz" : "Sıvı"))))}
final class PhaseDiagramModel: SciModel {
    static let shared = PhaseDiagramModel()
    private init() { super.init("sci.chem.phase_diagram", "Suyun faz diyagramı", 1.3, 1.0, "faz diyagramı, üçlü nokta, kritik nokta, basınç, sıcaklık, hâl değişimi") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("T", "T", "Sıcaklık", 25.0, -100.0, 450.0, 5.0, "°C"), numP("P", "P", "Basınç", 1.0, 0.0001, 1000.0, 0.5, "atm")]
    override func label(_ v: ParamValues) -> [String] { [waterPhase(v["T"], ln(v["P"]) / ln(10.0)), "T = \(nm(v["T"])) °C; P = \(nm(v["P"], 4)) atm"] }
    fileprivate func px(_ t: Double) -> Double { 0.2 + 1.0 * (t + 100) / 550 }
    fileprivate func py(_ l: Double) -> Double { 0.88 - 0.6 * (l + 4) / 7 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        var vap = [Double](); var sub = [Double](); var melt = [Double]()
        for i in (span(41)) { let q = i.toDouble() / 40; vap.add(px(0.01 + 373.99 * q)); vap.add(py(lgVap(0.01 + 373.99 * q))); let t = -60 + 60.01 * q; sub.add(px(t)); sub.add(py(max(lgSub(t), -4.0))); let l = -2.219 + 5.219 * q; melt.add(px(0.01 - 0.0074 * pw(10.0, l))); melt.add(py(l)) }
        p.poly(vap).stroke(Sc.RED).wd(1.7).tag("vap"); p.poly(sub).stroke(Sc.GREEN).wd(1.7).tag("sub"); p.poly(melt).stroke(Sc.BLUE).wd(1.7).tag("melt"); p.axes(0.2, 0.88, 1.05, 0.64, "°C", "atm")
        for l in ([-3.0, 0.0, 2.0]) { p.txt(0.12, py(l), sel(l < -1, "0,001", sel(l < 1, "1", "100")), 0.036); p.line(0.19, py(l), 0.21, py(l)) }; for t in ([0.0, 100.0, 374.0]) { p.txt(px(t), 0.925, nm(t), 0.036); p.line(px(t), 0.87, px(t), 0.89) }
        p.txt(px(-60.0), py(1.0), "katı", 0.048); p.txt(px(130.0), py(1.6), "sıvı", 0.048); p.txt(px(260.0), py(-1.8), "gaz", 0.048); p.dot(px(0.01), py(-2.219), 0.014); p.dot(px(374.0), py(2.338), 0.014); p.txtL(px(20.0), py(-2.6), "üçlü nokta", 0.036); p.txtL(px(330.0), py(2.75), "kritik nokta", 0.036)
        let lp = ln(v["P"]) / ln(10.0); p.dot(px(v["T"]), py(lp), 0.02, Sc.ORANGE).tag("now")
    }
}

fileprivate let SALTS: [String] = ["salt_kno3", "salt_nacl", "salt_kcl", "salt_co2"]
/// 100 g suda çözünürlük (g), 0–100 °C. 
fileprivate func solub(_ k: String, _ t: Double) -> Double {
    let a = (k == "salt_kno3" ? [13.3, 31.6, 63.9, 110.0, 169.0, 246.0] : (k == "salt_nacl" ? [35.7, 36.0, 36.6, 37.3, 38.4, 39.8] : (k == "salt_kcl" ? [27.6, 34.0, 40.0, 45.5, 51.1, 56.7] : [0.335, 0.169, 0.097, 0.058, 0.02, 0.0])))
    let q = sc(t / 20, 0.0, 5.0); let i = min(q.toInt(), 4); return mix(a[i], a[i + 1], q - i.toDouble())
}
final class SolubilityModel: SciModel {
    static let shared = SolubilityModel()
    private init() { super.init("sci.chem.solubility", "Çözünürlük ve sıcaklık", 1.6, 1.0, "çözünürlük, doymuş, doymamış, aşırı doymuş, çökelme, sıcaklık, grafik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Madde", SALTS), numP("T", "T", "Sıcaklık", 40.0, 0.0, 100.0, 5.0, "°C"), numP("m", "m", "100 g suya eklenen", 80.0, 0.0, 250.0, 5.0, "g")]
    override func label(_ v: ParamValues) -> [String] { let s = solub(v.text("kind"), v["T"]); return ["S = \(nm(s, (s < 1 ? 3 : 1))) g/100 g", sel(v["m"] < s - 1e-9, "Doymamış çözelti", "Doymuş çözelti"), (v["m"] > s ? "m − S = \(nm(v["m"] - s, 1)) g ↓" : "")] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let s = solub(k, v["T"]); let top = pick(k == "salt_co2", 0.4, pick(k == "salt_kno3", 250.0, 80.0)); let x0 = 0.75; let y0 = 0.88
        p.axes(x0, y0, 0.8, 0.62, "°C", "g/100 g"); p.graph(x0, y0, 0.74, 0.56, 100.0, 0.0, top, Sc.RED) { t in solub(k, t) }.tag("curve"); for i in (span(5)) { p.txt(x0 + 0.148 * (i.toDouble() + 1), 0.925, "\(20 * (i + 1))", 0.036) }
        p.line(x0 + 0.0074 * v["T"], y0, x0 + 0.0074 * v["T"], y0 - 0.56 * min(s / top, 1.0)).dashed().wd(0.7); p.dot(x0 + 0.0074 * v["T"], y0 - 0.56 * sc(v["m"] / top, 0.0, 1.0), 0.02, sel(v["m"] > s, Sc.ORANGE, Sc.BLUE)).tag("now")
        p.rect(0.14, 0.5, 0.4, 0.4).fill("#CDE9F8").noStroke(); p.poly([0.14, 0.38, 0.14, 0.9, 0.54, 0.9, 0.54, 0.38]).wd(1.8)
        let rest = max(v["m"] - s, 0.0); let gas = k == "salt_co2"; if (rest > 0 && !gas) { let h = 0.03 + 0.13 * min(rest / 120, 1.0); p.smooth([0.16, 0.89, 0.24, 0.89 - h * 0.7, 0.34, 0.89 - h, 0.44, 0.89 - h * 0.7, 0.52, 0.89], true).fill("#ECEFF1").wd(1.0).tag("solid") }
        let n = sc(rnd(min(v["m"], s) / top * 26) + 3, 0.0, 30.0).toInt(); if (v["m"] > 0) { for i in (span(n)) { p.dot(0.17 + 0.34 * md(i.toDouble() * 0.618, 1.0), 0.53 + 0.2 * md(i.toDouble() * 0.7548, 1.0), 0.008, Sc.BLUE).tag("ion") } }
        if (gas && rest > 0) { for i in (span(6)) { p.circle(0.19 + 0.06 * i.toDouble(), 0.6 - 0.045 * (i % 3).toDouble(), 0.014).fill("#FFFFFF").wd(0.8).tag("bubble") } }
    }
}

final class SolutionModel: SciModel {
    static let shared = SolutionModel()
    private init() { super.init("sci.chem.solution", "Derişim ve seyreltme", 1.6, 1.0, "derişim, molarite, seyreltme, yüzde, çözelti, mol, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("m", "m", "Çözünenin kütlesi", 5.85, 0.001, 1000.0, 1.0, "g"), numP("MA", "MA", "Mol kütlesi", 58.44, 1.0, 1000.0, 1.0, "g/mol"), numP("V1", "V₁", "Çözeltinin hacmi", 100.0, 1.0, 10000.0, 10.0, "mL"), numP("Vs", "Vsu", "Eklenen su", 100.0, 0.0, 10000.0, 10.0, "mL")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("n", "Mol sayısı", unit: "mol", solveFor: "m") { $0["m"] / $0["MA"] }, Derived("C₁", "Derişim", unit: "mol/L", solveFor: "m") { $0["m"] / $0["MA"] / $0["V1"] * 1000 }, Derived("C₂", "Seyreltilmiş derişim", unit: "mol/L", solveFor: "Vs") { $0["m"] / $0["MA"] / ($0["V1"] + $0["Vs"]) * 1000 }]
    override func label(_ v: ParamValues) -> [String] { ["C = n/V;  C₁·V₁ = C₂·V₂", "C₁ = \(nm(v["m"] / v["MA"] / v["V1"] * 1000, 3)) mol/L; C₂ = \(nm(v["m"] / v["MA"] / (v["V1"] + v["Vs"]) * 1000, 3)) mol/L; m/V = \(nm(v["m"] / v["V1"] * 100, 2)) %"] }
    override var labelSize: Float { 0.05 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let vt = v["V1"] + v["Vs"]; let h1 = max(0.5 * v["V1"] / vt, 0.02); let c = v["m"] / v["MA"] / v["V1"] * 1000; let a = sc(0.2 + 0.3 * ln(1 + c * 2), 0.12, 1.0); let n = 18
        for s in (span(2)) { let x = pick(s == 0, 0.2, 0.98); let h = pick(s == 0, h1, 0.5); p.rect(x, 0.9 - h, 0.4, h).fill("#1E88E5").noStroke().op(pick(s == 0, a, a * v["V1"] / vt)).tag("fill:\(s)"); p.poly([x, 0.32, x, 0.9, x + 0.4, 0.9, x + 0.4, 0.32]).wd(1.8)
            for i in (span(n)) { p.dot(x + 0.03 + 0.34 * md(i.toDouble() * 0.618 + 0.3, 1.0), 0.88 - max(h - 0.04, 0.0) * md(i.toDouble() * 0.7548, 1.0), 0.011, Sc.RED).tag("solute") }; p.txt(x + 0.2, 0.95, sel(s == 0, "C₁, V₁", "C₂, V₂"), 0.05) }
        p.vec(0.68, 0.6, 0.9, 0.6, ""); p.txt(0.79, 0.54, "+ H₂O", 0.05)
    }
}

final class SeparationModel: SciModel {
    static let shared = SeparationModel()
    private init() { super.init("sci.chem.separation", "Karışımları ayırma", 1.3, 1.0, "karışım, süzme, damıtma, mıknatıs, ayırma hunisi, kromatografi, kristallendirme") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Yöntem", ["sep_filter", "sep_magnet", "sep_funnel", "sep_evaporate", "sep_chroma"]), numP("q", "%", "Ayrılma oranı", 50.0, 0.0, 100.0, 5.0)]
    override func motionPeriod(_ v: ParamValues) -> Double? { 5.0 }
    fileprivate func beaker(_ p: Pen, _ x: Double, _ y: Double, _ w: Double, _ h: Double, _ l: Double, _ c: String) { if (l > 0) { p.rect(x, y - l, w, l).fill(c).noStroke().tag("liquid") }; p.poly([x, y - h, x, y, x + w, y, x + w, y - h]).wd(1.7) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let q = (v.time == nil ? v["q"] / 100 : md(tm(v), 5.0) / 5)
        if (k == "sep_filter") {
            p.poly([0.4, 0.2, 0.62, 0.48, 0.62, 0.62, 0.68, 0.62, 0.68, 0.48, 0.9, 0.2]).wd(1.7); let l = 0.17 * (1 - q); if (l > 0.01) { let w = 0.22 * l / 0.24; p.poly([0.65 - w * 1.0, 0.46 - l, 0.65 + w * 1.0, 0.46 - l, 0.65, 0.46], true).fill("#C9B08A").noStroke().tag("mix") }; p.poly([0.44, 0.22, 0.65, 0.47, 0.86, 0.22]).dashed().wd(1.0)
            for i in (span(9)) { p.dot(0.61 + 0.02 * (i % 5).toDouble(), 0.44 - 0.02 * (i / 5).toDouble(), 0.011, "#8D6E63").tag("solid") }; beaker(p, 0.45, 0.94, 0.4, 0.26, 0.02 + 0.17 * q, "#CDE9F8"); if (q < 0.98) { p.oval(0.65, 0.66, 0.008, 0.013).fill(Sc.LIQUID_DARK).noStroke() }; p.txt(1.08, 0.34, "süzgeç kâğıdı", 0.04)
        } else if (k == "sep_magnet") {
            let y = 0.36; p.rect(0.42, y - 0.12, 0.23, 0.12).fill(Sc.RED).wd(1.2); p.rect(0.65, y - 0.12, 0.23, 0.12).fill(Sc.BLUE).wd(1.2); p.txt(0.53, y - 0.06, "N", 0.06, "#FFFFFF"); p.txt(0.77, y - 0.06, "S", 0.06, "#FFFFFF"); p.line(0.2, 0.9, 1.1, 0.9).wd(1.6)
            for i in (span(40)) { let x = 0.3 + 0.7 * md(i.toDouble() * 0.618, 1.0); let yy = 0.885 - 0.05 * md(i.toDouble() * 0.7548, 1.0); if (i % 2 == 0) { p.dot(x, yy, 0.013, "#FBC02D").tag("sulfur") } else { let up = min(q * 1.6, 1.0) * pick(i.toDouble() / 40 < q * 1.2, 1.0, 0.0); p.dot(mix(x, 0.45 + 0.4 * md(i.toDouble() * 0.33, 1.0), up), mix(yy, y + 0.015 + 0.02 * (i % 3).toDouble(), up), 0.013, "#546E7A").tag("iron") } }
            p.txt(1.1, 0.42, "demir", 0.045); p.txt(1.18, 0.84, "kükürt", 0.045)
        } else if (k == "sep_funnel") {
            let w = 0.17 * (1 - q); p.oval(0.65, 0.38, 0.2, 0.2).fill("#FFFFFF").wd(1.7); var lo = [Double](); let yw = 0.56 - 1.7 * w * 0.85; for i in (span(25)) { let y = mix(yw, 0.575, i.toDouble() / 24); lo.add(0.65 + sqrt(max(0.038 - pw(y - 0.38, 2.0), 0.0))); lo.add(y) }; for i in (span(25)) { let y = mix(0.575, yw, i.toDouble() / 24); lo.add(0.65 - sqrt(max(0.038 - pw(y - 0.38, 2.0), 0.0))); lo.add(y) }
            var hi = [Double](); let yo = yw - 0.11; for i in (span(25)) { let y = mix(yo, yw, i.toDouble() / 24); hi.add(0.65 + sqrt(max(0.038 - pw(y - 0.38, 2.0), 0.0))); hi.add(y) }; for i in (span(25)) { let y = mix(yw, yo, i.toDouble() / 24); hi.add(0.65 - sqrt(max(0.038 - pw(y - 0.38, 2.0), 0.0))); hi.add(y) }
            p.poly(hi, true).fill("#FFE082").noStroke().tag("oil"); p.poly(lo, true).fill("#90CAF9").noStroke().tag("water"); p.line(0.62, 0.18, 0.62, 0.12).wd(1.5); p.line(0.68, 0.18, 0.68, 0.12).wd(1.5); p.line(0.635, 0.58, 0.635, 0.7).wd(1.4); p.line(0.665, 0.58, 0.665, 0.7).wd(1.4); p.rect(0.59, 0.61, 0.12, 0.025).fill(Sc.METAL).wd(1.0); beaker(p, 0.45, 0.95, 0.4, 0.2, 0.15 * q, "#90CAF9"); p.txt(1.02, max(yw - 0.05, 0.2), "yağ", 0.045); p.txt(1.02, 0.5, "su", 0.045)
        } else if (k == "sep_evaporate") {
            p.arc(0.65, 0.5, 0.32, 0.2, 0.0, 180.0).wd(1.8); p.line(0.33, 0.5, 0.97, 0.5).wd(1.2); let l = 0.13 * (1 - q); let w = 0.3 * sqrt(max(1 - pw(1 - l / 0.2 - 0.0, 2.0), 0.0)); if (l > 0.005) { var xy = [Double](); for i in (span(25)) { let a = PI * i.toDouble() / 24; xy.add(0.65 + w * cos(a)); xy.add(0.7 - l + l * sin(a) * 0.95) }; p.poly(xy, true).fill("#90CAF9").noStroke().tag("water") }
            for i in (span((q * 14).toInt())) { p.box(0.54 + 0.018 * i.toDouble(), 0.685 - 0.012 * (i % 2).toDouble() - 0.1 * pw(abs(0.018 * i.toDouble() - 0.11), 2.0) * 10, 0.016, 0.016, "", "#FFFFFF").tag("crystal") }
            p.line(0.4, 0.62, 0.3, 0.95).wd(1.5); p.line(0.9, 0.62, 1.0, 0.95).wd(1.5); p.smooth([0.65, 0.78, 0.71, 0.88, 0.69, 0.94, 0.61, 0.94, 0.59, 0.88], true).fill(Sc.FLAME_OUT).wd(0.9); if (q < 0.98) { for s in (span(3)) { let x = 0.52 + 0.13 * s.toDouble(); let z = md(tm(v), 1.0) * 0.03; p.smooth([x, 0.44 - z, x + 0.025, 0.38 - z, x, 0.32 - z, x + 0.025, 0.26 - z]).stroke("#90A4AE").wd(1.2) } }; p.txt(1.12, 0.68, "tuz", 0.045)
        } else {
            p.rect(0.5, 0.18, 0.3, 0.68).fill("#FFFFFF").wd(1.3); beaker(p, 0.38, 0.95, 0.54, 0.4, 0.12, "#CDE9F8"); p.line(0.5, 0.78, 0.8, 0.78).dashed().wd(0.8); let f = 0.78 - 0.55 * q; p.line(0.5, f, 0.8, f).stroke("#90A4AE").wd(1.0); p.rect(0.5, f, 0.3, 0.83 - f).fill("#CDE9F8").noStroke().op(0.4)
            let rf = [0.35, 0.6, 0.85]; let c = [Sc.BLUE, Sc.RED, "#FBC02D"]; for i in (span(3)) { p.oval(0.65, 0.78 - 0.55 * q * rf[i], 0.03, 0.018).fill(c[i]).noStroke().tag("spot"); p.txtL(0.95, 0.78 - 0.55 * q * rf[i], "Rf = \(nm(rf[i]))", 0.036, c[i]) }
        }
    }
}

final class BondingModel: SciModel {
    static let shared = BondingModel()
    private init() { super.init("sci.chem.bonding", "Kimyasal bağlar ve etkileşimler", 1.5, 1.0, "iyonik bağ, kovalent bağ, metalik bağ, hidrojen bağı, dipol, london, molekül arası etkileşim") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Bağ", ["bond_ionic", "bond_covalent", "bond_polar", "bond_metallic", "bond_hydrogen", "bond_dipole", "bond_london"]), numP("q", "%", "Oluşma aşaması", 100.0, 0.0, 100.0, 10.0)]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let k = v.text("kind"); return d.key == "kind" || k == "bond_ionic" || k == "bond_covalent" || k == "bond_polar" }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    /// Halkalar üzerinde elektronlar: [shell] katmanlardaki sayılar. 
    fileprivate func atom(_ p: Pen, _ x: Double, _ y: Double, _ s: String, _ shell: [Int], _ c: String, _ turn: Double, _ skip: Double) {
        p.circle(x, y, 0.055).fill(c).wd(1.1); p.txt(x, y, s, 0.05)
        for i in (span(shell.count)) { let r = 0.095 + 0.055 * i.toDouble(); p.circle(x, y, r).stroke("#90A4AE").wd(0.8); let n = shell[i]; let last = i == shell.count - 1; for j in (span(n)) { let a = 2 * PI * j.toDouble() / n.toDouble() + turn; if (!(last && abs(j.toDouble() - skip) < 0.1)) { p.dot(x + r * cos(a), y + r * sin(a), 0.013, Sc.BLUE).tag("e") } } }
    }
    fileprivate func water(_ p: Pen, _ x: Double, _ y: Double, _ a: Double, _ tag: Bool) { for s in ([-1.0, 1.0]) { let t = a + s * rd(52.0); p.line(x, y, x + 0.1 * cos(t), y + 0.1 * sin(t)).wd(1.6); p.circle(x + 0.1 * cos(t), y + 0.1 * sin(t), 0.033).fill("#FFFFFF").wd(1.0) }; p.circle(x, y, 0.052).fill("#EF9A9A").wd(1.1); if (tag) { p.txt(x, y, "δ⁻", 0.042) } else { p.txt(x, y, "O", 0.045) } }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let t = tm(v); let q = (v.time == nil ? v["q"] / 100 : min(md(t, 4.0) / 3, 1.0))
        if (k == "bond_ionic") {
            let done = q > 0.98; let x1 = 0.44; let x2 = 1.04; let y = 0.56; atom(p, x1, y, sel(done, "Na⁺", "Na"), (done ? [2, 8] : [2, 8, 1]), "#CE93D8", 0.0, 0.0); atom(p, x2, y, sel(done, "Cl⁻", "Cl"), [2, 8, (done ? 8 : 7)], "#A5D6A7", (done ? PI : PI + PI / 7), -1.0)
            if (!done) { p.dot(mix(x1 + 0.205, x2 - 0.205, q), y - 0.12 * sin(PI * q), 0.017, Sc.RED).tag("moving"); p.vec(x1 + 0.23, y - 0.2, x2 - 0.23, y - 0.2, "e⁻", Sc.RED) } else { p.txt(0.74, y, "⟷", 0.08); p.txt(0.74, 0.9, "Na⁺ + Cl⁻ → NaCl", 0.055) }
        } else if (k == "bond_covalent" || k == "bond_polar") {
            let po = k == "bond_polar"; let d = mix(0.32, 0.14, q); let r1 = pick(po, 0.13, 0.19); let y = 0.56; let x1 = 0.75 - d; let x2 = 0.75 + d; p.circle(x1, y, r1).stroke("#90A4AE").wd(1.0); p.circle(x2, y, 0.19).stroke("#90A4AE").wd(1.0); p.circle(x1, y, 0.05).fill(sel(po, "#FFFFFF", "#A5D6A7")).wd(1.1); p.txt(x1, y, sel(po, "H", "Cl"), 0.05); p.circle(x2, y, 0.05).fill("#A5D6A7").wd(1.1); p.txt(x2, y, "Cl", 0.05)
            let sh = pick(po, 0.03, 0.0); let z = pick(q > 0.95, 1.0, 0.0); p.dot(mix(x1 + r1, 0.75 + sh, z), y - 0.03, 0.015, Sc.RED).tag("shared"); p.dot(mix(x2 - 0.19, 0.75 + sh, z), y + 0.03, 0.015, Sc.BLUE).tag("shared")
            for s in (span(2)) { if (s == 0 && po) { continue }; let x = pick(s == 0, x1, x2); for i in (span(3)) { let a = pick(s == 0, PI, 0.0) + rd(80.0) * (i.toDouble() - 1); for e in ([-1.0, 1.0]) { p.dot(x + 0.19 * cos(a + 0.1 * e), y + 0.19 * sin(a + 0.1 * e), 0.012, sel(s == 0, Sc.RED, Sc.BLUE)) } } }
            if (z > 0) { p.txt(0.75, 0.9, sel(po, "H–Cl", "Cl–Cl"), 0.06); if (po) { p.txt(x1 - 0.04, 0.32, "δ⁺", 0.055); p.txt(x2, 0.32, "δ⁻", 0.055); p.vec(x1 + 0.05, 0.32, x2 - 0.07, 0.32, "", Sc.ORANGE) } }
        } else if (k == "bond_metallic") {
            for i in (span(15)) { let x = 0.31 + 0.22 * (i % 5).toDouble(); let y = 0.36 + 0.22 * (i / 5).toDouble(); p.circle(x, y, 0.065).fill("#FFCC80").wd(1.1).tag("cation"); p.txt(x, y, "+", 0.07) }
            for i in (span(26)) { let z = i.toDouble(); let a = 2 * PI * md(z * 0.38, 1.0); p.dot(0.2 + 1.1 * bounce(md(z * 0.618, 1.0) * 2 + 0.25 * t * cos(a)), 0.26 + 0.64 * bounce(md(z * 0.7548, 1.0) * 2 + 0.25 * t * sin(a)), 0.012, Sc.BLUE).tag("e") }
        } else if (k == "bond_hydrogen") {
            let w = 0.008 * sin(2 * PI * t / 2); water(p, 0.46, 0.52 + w, rd(18.0), true); water(p, 0.98, 0.66 - w, rd(20.0), true); water(p, 0.72, 0.3 + w, rd(60.0), true); let hx = 0.46 + 0.1 * cos(rd(18.0 + 52)); p.line(0.46 + 0.1 * cos(rd(70.0)) + 0.03, 0.52 + w + 0.1 * sin(rd(70.0)) + 0.005 + 0 * hx, 0.93, 0.66 - w).dotted().stroke(Sc.RED).wd(1.8).tag("hbond"); p.line(0.72 + 0.1 * cos(rd(112.0)) - 0.02, 0.3 + w + 0.1 * sin(rd(112.0)) + 0.03, 0.5, 0.49 + w).dotted().stroke(Sc.RED).wd(1.8).tag("hbond"); p.txt(0.75, 0.92, "O–H ··· O", 0.055)
        } else {
            let dip = k == "bond_dipole"; let s = pick(dip, 1.0, 0.5 + 0.5 * sin(2 * PI * t / 4 + PI / 2))
            for i in (span(4)) { let x = 0.45 + 0.6 * (i % 2).toDouble(); let y = 0.4 + 0.32 * (i / 2).toDouble(); p.oval(x, y, 0.2, 0.09).fill("#ECEFF1").wd(1.2); p.oval(x - 0.09, y, 0.1, 0.082).fill("#EF9A9A").noStroke().op(0.75 * s); p.oval(x + 0.09, y, 0.1, 0.082).fill("#90CAF9").noStroke().op(0.75 * s).tag("cloud"); if (s > 0.4) { p.txt(x - 0.12, y, "δ⁺", 0.05); p.txt(x + 0.12, y, "δ⁻", 0.05) } }
            for y in ([0.4, 0.72]) { p.line(0.66, y, 0.84, y).dotted().stroke(Sc.RED).wd(1.7) }
        }
    }
}

final class MoleModel: SciModel {
    static let shared = MoleModel()
    private init() { super.init("sci.chem.mole", "Mol hesabı", 1.4, 1.0, "mol, kütle, tanecik, avogadro, hacim, normal koşullar, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("m", "m", "Kütle", 36.0, 0.001, 100000.0, 1.0, "g"), numP("MA", "MA", "Mol kütlesi", 18.0, 1.0, 1000.0, 1.0, "g/mol")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("n", "Mol sayısı", unit: "mol", solveFor: "m") { $0["m"] / $0["MA"] }, Derived("V", "Gaz hacmi (0 °C, 1 atm)", unit: "L", solveFor: "m") { $0["m"] / $0["MA"] * 22.4 }]
    override func label(_ v: ParamValues) -> [String] { ["n = m/MA = N/Nₐ = V/22,4"] }
    override func steps(_ v: ParamValues) -> [String] { st("n = m/MA", v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = v["m"] / v["MA"]; let s = ["n = \(big(n)) mol", "m = \(nm(v["m"])) g", "N = \(big(n * 6.022e23))", "V = \(big(n * 22.4)) L"]; let xs = [0.7, 0.26, 0.7, 1.14]; let ys = [0.45, 0.45, 0.85, 0.45]; let c = ["#FFE082", "#BBDEFB", "#C8E6C9", "#FFCCBC"]
        for i in (span(4)) { p.rrect(xs[i] - 0.19, ys[i] - 0.08, 0.38, 0.16, 0.03).fill(c[i]).wd(1.2); p.txt(xs[i], ys[i], s[i], min(0.045, 0.34 / Lb.wide(s[i], 1).toDouble())) }
        p.vec(0.45, 0.42, 0.51, 0.42); p.vec(0.51, 0.48, 0.45, 0.48); p.txt(0.48, 0.32, "÷ MA", 0.038); p.txt(0.48, 0.58, "× MA", 0.038); p.vec(0.95, 0.48, 0.89, 0.48); p.vec(0.89, 0.42, 0.95, 0.42); p.txt(0.92, 0.32, "× 22,4", 0.038); p.txt(0.92, 0.58, "÷ 22,4", 0.038); p.vec(0.67, 0.55, 0.67, 0.75); p.vec(0.73, 0.75, 0.73, 0.55); p.txt(0.57, 0.65, "× Nₐ", 0.038); p.txt(0.83, 0.65, "÷ Nₐ", 0.038)
    }
}

final class LimitingModel: SciModel {
    static let shared = LimitingModel()
    private init() { super.init("sci.chem.limiting", "Sınırlayıcı bileşen ve verim", 1.7, 1.0, "sınırlayıcı bileşen, artan madde, verim, stokiyometri, tepkime, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [intP("a", "a", "A'nın katsayısı", 1.0, 1.0, 6.0), intP("b", "b", "B'nin katsayısı", 3.0, 1.0, 6.0), intP("c", "c", "C'nin katsayısı", 2.0, 1.0, 6.0), numP("nA", "nA", "A'nın molü", 3.0, 0.0, 100.0, 1.0, "mol"), numP("nB", "nB", "B'nin molü", 6.0, 0.0, 100.0, 1.0, "mol"), numP("y", "%", "Verim", 100.0, 1.0, 100.0, 5.0)]
    fileprivate func x(_ v: ParamValues) -> Double { min(v["nA"] / v["a"], v["nB"] / v["b"]) }
    override func label(_ v: ParamValues) -> [String] { let d = v["nA"] / v["a"] - v["nB"] / v["b"]; return ["\(nm(v["a"]))A + \(nm(v["b"]))B → \(nm(v["c"]))C", "nC = \(nm(x(v) * v["c"] * v["y"] / 100)) mol; A: \(nm(v["nA"] - x(v) * v["a"])) mol; B: \(nm(v["nB"] - x(v) * v["b"])) mol", sel(abs(d) < 1e-9, "Artan madde yok", sel(d < 0, "Sınırlayıcı: A", "Sınırlayıcı: B"))] }
    fileprivate func dots(_ p: Pen, _ x: Double, _ y: Double, _ n: Double, _ k: Double, _ c: String, _ s: String, _ w: Int) -> Double { let m = rnd(n * k).toInt(); for i in (span(m)) { p.circle(x + 0.062 * (i % w).toDouble(), y + 0.062 * (i / w).toDouble(), 0.026).fill(c).wd(0.8).tag(s) }; return y + 0.062 * ((m + w - 1) / w).toDouble() }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let top = max(max(v["nA"] + v["nB"], 1.0), v["nA"] - x(v) * v["a"] + v["nB"] - x(v) * v["b"] + x(v) * v["c"]); let k = min(36 / top, pick(top <= 36, 1.0, 9.0))
        p.rrect(0.08, 0.28, 0.62, 0.66, 0.03).wd(1.2); p.rrect(1.0, 0.28, 0.62, 0.66, 0.03).wd(1.2); p.vec(0.75, 0.6, 0.95, 0.6)
        var y = dots(p, 0.13, 0.34, v["nA"], k, "#EF9A9A", "A", 9); dots(p, 0.13, y + 0.02, v["nB"], k, "#90CAF9", "B", 9); y = dots(p, 1.05, 0.34, x(v) * v["c"] * v["y"] / 100, k, "#A5D6A7", "C", 9); y = dots(p, 1.05, y + 0.02, v["nA"] - x(v) * v["a"], k, "#EF9A9A", "A2", 9); dots(p, 1.05, y + 0.02, v["nB"] - x(v) * v["b"], k, "#90CAF9", "B2", 9)
        for i in (span(3)) { p.circle(0.79, 0.76 + 0.07 * i.toDouble(), 0.024).fill(["#EF9A9A", "#90CAF9", "#A5D6A7"][i]).wd(0.8); p.txt(0.87, 0.76 + 0.07 * i.toDouble(), ["A", "B", "C"][i], 0.05) }
    }
}

final class ReactionTypesModel: SciModel {
    static let shared = ReactionTypesModel()
    private init() { super.init("sci.chem.reaction_types", "Tepkime türleri", 1.6, 0.8, "tepkime, sentez, analiz, yanma, çökelme, nötrleşme, redoks, yer değiştirme") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Tepkime türü", ["rx_synth", "rx_decomp", "rx_single", "rx_double", "rx_burn", "rx_neutral"])]
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); return [sel(k == "rx_synth", "2H₂ + O₂ → 2H₂O", sel(k == "rx_decomp", "CaCO₃ → CaO + CO₂", sel(k == "rx_single", "Zn + CuSO₄ → ZnSO₄ + Cu", sel(k == "rx_double", "AgNO₃ + NaCl → AgCl↓ + NaNO₃", sel(k == "rx_burn", "CH₄ + 2O₂ → CO₂ + 2H₂O", "HCl + NaOH → NaCl + H₂O")))))] }
    fileprivate func ball(_ p: Pen, _ x: Double, _ y: Double, _ s: String) { p.circle(x, y, 0.068).fill(sel(s == "A" || s == "H", "#EF9A9A", sel(s == "B", "#90CAF9", sel(s == "C", "#A5D6A7", sel(s == "O", "#FFAB91", "#FFE082"))))).wd(1.2).tag("ball"); p.txt(x, y, s, 0.06) }
    /// Parçalar: harfler bitişik toplar, boşluk "+", ">" ok. 
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let s = sel(k == "rx_synth", "A B>AB", sel(k == "rx_decomp", "AB>A B", sel(k == "rx_single", "A BC>AC B", sel(k == "rx_double", "AB CD>AD CB", sel(k == "rx_burn", "A O>AO D", "HA BO>BA HO"))))); var w = 0.0
        for ch in (s) { let c = "\(ch)"; w = w + (c == " " ? 0.14 : (c == ">" ? 0.3 : 0.13))}
        var x = 0.8 - w / 2; for ch in (s) { let c = "\(ch)"; if (c == " ") { p.txt(x + 0.07, 0.48, "+", 0.08); x = x + 0.14 } else if (c == ">") { p.vec(x + 0.06, 0.48, x + 0.24, 0.48); x = x + 0.3 } else { ball(p, x + 0.065, 0.48, c); x = x + 0.13 } }
        if (k == "rx_burn") { p.smooth([0.8, 0.6, 0.86, 0.7, 0.84, 0.77, 0.76, 0.77, 0.74, 0.7], true).fill(Sc.FLAME_OUT).wd(0.9) }; if (k == "rx_double") { p.vec(1.2, 0.58, 1.2, 0.72, "", Sc.BLUE) }
    }
}

final class EnergyDiagramModel: SciModel {
    static let shared = EnergyDiagramModel()
    private init() { super.init("sci.chem.energy_diagram", "Tepkime enerji diyagramı", 1.4, 1.0, "aktivasyon enerjisi, ekzotermik, endotermik, entalpi, katalizör, potansiyel enerji, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("Ea", "Ea", "Aktivasyon enerjisi", 80.0, 0.0, 500.0, 5.0, "kJ/mol"), numP("dH", "ΔH", "Tepkime entalpisi", -50.0, -400.0, 400.0, 5.0, "kJ/mol"), togP("cat", "Katalizör", "with_catalyst"), numP("dE", "ΔEa", "Katalizörün düşürdüğü enerji", 30.0, 0.0, 400.0, 5.0, "kJ/mol")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "dE" || v.text("cat") != "" }
    fileprivate func ea(_ v: ParamValues) -> Double { max(v["Ea"], max(v["dH"], 0.0)) }
    fileprivate func ec(_ v: ParamValues) -> Double { max(ea(v) - v["dE"], max(v["dH"], 0.0) + 1) }
    override func label(_ v: ParamValues) -> [String] { ["Ea′ = Ea − ΔH", "Ea = \(nm(ea(v))) kJ; Ea′ = \(nm(ea(v) - v["dH"])) kJ" + (v.text("cat") != "" ? "; Ea* = \(nm(ec(v))) kJ" : ""), sel(v["dH"] < 0, "Ekzotermik", sel(v["dH"] > 0, "Endotermik", ""))] }
    override func notes(_ v: ParamValues) -> [String] { (v["Ea"] < v["dH"] ? ["EA_BELOW_DH"] : []) }
    fileprivate func f(_ x: Double, _ e: Double, _ h: Double) -> Double { pick(x < 0.45, e * (1 - cos(PI * sc((x - 0.12) / 0.33, 0.0, 1.0))) / 2, mix(h, e, (1 + cos(PI * sc((x - 0.45) / 0.35, 0.0, 1.0))) / 2)) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let lo = min(v["dH"], 0.0); let hi = max(ea(v), 1.0); let x0 = 0.18; let y0 = 0.88; let w = 1.05; let h = 0.56; let lo2 = lo - (hi - lo) * 0.18
        p.axes(x0, y0, w + 0.1, h + 0.04, "", "E (kJ)"); p.graph(x0, y0, w, h, 1.0, lo2, hi, Sc.RED) { x in f(x, ea(v), v["dH"]) }.tag("curve"); if (v.text("cat") != "") { p.graph(x0, y0, w, h, 1.0, lo2, hi, Sc.GREEN) { x in f(x, ec(v), v["dH"]) }.dashed().tag("cat") }
        let yr = y0 - h * (0 - lo2) / (hi - lo2); let yp = y0 - h * (v["dH"] - lo2) / (hi - lo2); let yt = y0 - h * (ea(v) - lo2) / (hi - lo2); p.line(x0 + 0.05, yr, x0 + w, yr).dotted().wd(0.6); p.dim(x0 + 0.45 * w, yt, x0 + 0.45 * w, yr, ""); p.txt(x0 + 0.45 * w - 0.06, (yt + yr) / 2, "Ea", 0.048); p.dim(x0 + 0.93 * w, yr, x0 + 0.93 * w, yp, ""); p.txt(x0 + 0.93 * w + 0.07, (yr + yp) / 2, "ΔH", 0.048)
        p.txt(x0 + 0.13, yr + 0.045, "girenler", 0.04); p.txt(x0 + 0.86 * w, yp + 0.045, "ürünler", 0.04)
    }
}

final class RateModel: SciModel {
    static let shared = RateModel()
    private init() { super.init("sci.chem.rate", "Tepkime hızı", 1.5, 1.0, "tepkime hızı, derece, hız sabiti, arrhenius, derişim, sıcaklık, grafik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Grafik", ["rate_time", "rate_conc", "rate_temp"]), intP("n", "n", "Tepkime derecesi", 1.0, 0.0, 2.0), numP("k", "k", "Hız sabiti", 0.1, 0.0001, 10.0, 0.05), numP("C0", "C₀", "Başlangıç derişimi", 1.0, 0.01, 10.0, 0.1, "mol/L"), numP("Ea", "Ea", "Aktivasyon enerjisi", 50.0, 1.0, 400.0, 5.0, "kJ/mol"), numP("T", "T", "Sıcaklık", 298.0, 200.0, 1000.0, 5.0, "K")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let t = v.text("kind") == "rate_temp"; return d.key == "kind" || d.key == "k" || (t && (d.key == "Ea" || d.key == "T")) || (!t && (d.key == "n" || d.key == "C0")) }
    fileprivate func half(_ v: ParamValues) -> Double { pick(v["n"] < 0.5, v["C0"] / (2 * v["k"]), pick(v["n"] < 1.5, ln(2.0) / v["k"], 1 / (v["k"] * v["C0"]))) }
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); return (k == "rate_temp" ? ["k = A·e^(−Ea/RT)", "k(T + 10)/k(T) = \(nm(exp(v["Ea"] * 1000 / 8.314 * (1 / v["T"] - 1 / (v["T"] + 10)))))"] : ["v = k·[A]^n", "v₀ = \(big(v["k"] * pw(v["C0"], v["n"]))); t½ = \(big(half(v))) s"])}
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let x = 0.22; let y = 0.86; p.axes(x, y, 1.15, 0.6, sel(k == "rate_time", "t (s)", sel(k == "rate_conc", "[A]", "T (K)")), sel(k == "rate_time", "[A]", sel(k == "rate_conc", "v", "k"))); let c0 = v["C0"]; let n = v["n"]; let kk = v["k"]
        if (k == "rate_time") { let tm5 = 4 * half(v); p.graph(x, y, 1.05, 0.52, tm5, 0.0, c0, Sc.RED) { t in max(pick(n < 0.5, c0 - kk * t, pick(n < 1.5, c0 * exp(-kk * t), c0 / (1 + kk * c0 * t))), 0.0) }.tag("curve"); p.line(x + 1.05 / 4, y, x + 1.05 / 4, y - 0.26).dashed().wd(0.7); p.line(x, y - 0.26, x + 1.05 / 4, y - 0.26).dashed().wd(0.7); p.txt(x + 1.05 / 4, y + 0.05, "t½", 0.045); p.txt(x - 0.09, y - 0.26, "C₀/2", 0.042); p.txt(x - 0.07, y - 0.52, "C₀", 0.042) }
        else if (k == "rate_conc") { p.graph(x, y, 1.05, 0.52, 2 * c0, 0.0, kk * pw(2 * c0, n) * pick(n < 0.5, 2.0, 1.0), Sc.RED) { c in kk * pw(c, n) }.tag("curve"); p.txt(x + 0.525, y + 0.05, "C₀", 0.042); p.line(x + 0.525, y, x + 0.525, y - 0.52).dotted().wd(0.7) }
        else { let e = v["Ea"] * 1000 / 8.314; let t0 = v["T"] - 60; p.graph(x, y, 1.05, 0.52, 120.0, 0.0, exp(e * (1 / v["T"] - 1 / (v["T"] + 60))), Sc.RED) { t in exp(e * (1 / v["T"] - 1 / (t0 + t))) }.tag("curve"); p.txt(x + 0.525, y + 0.05, "T", 0.045); p.line(x + 0.525, y, x + 0.525, y - 0.52 / exp(e * (1 / v["T"] - 1 / (v["T"] + 60)))).dashed().wd(0.7) }
    }
}

final class CollisionTheoryModel: SciModel {
    static let shared = CollisionTheoryModel()
    private init() { super.init("sci.chem.collision_theory", "Çarpışma teorisi", 1.5, 0.9, "çarpışma teorisi, etkin çarpışma, yönelme, aktivasyon enerjisi, tepkime") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("E", "E", "Çarpışma enerjisi", 90.0, 0.0, 300.0, 10.0, "kJ/mol"), numP("Ea", "Ea", "Aktivasyon enerjisi", 60.0, 0.0, 300.0, 10.0, "kJ/mol"), togP("wrong", "Yönelme", "wrong_orientation")]
    fileprivate func ok(_ v: ParamValues) -> Bool { v["E"] >= v["Ea"] && v.text("wrong") == "" }
    override func label(_ v: ParamValues) -> [String] { [sel(ok(v), "Etkin çarpışma: ürün oluşur", sel(v["E"] < v["Ea"], "Enerji yetersiz: tanecikler geri döner", "Yönelme uygun değil: tanecikler geri döner")), "AB + C → A + BC"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = (v.time == nil ? 0.25 : md(tm(v), 3.0) / 3); let y = 0.52; let w = v.text("wrong") != ""; let hit = t > 0.5; let d = abs(t - 0.5) * 2 * 0.5; let r = 0.075; let react = hit && ok(v)
        let cx = 0.95 + d * 0.8; let bx = 0.95 - 2 * r - 0.01 - d * 0.6; let left = sel(w, "B", "A"); let right = sel(w, "A", "B"); let ax = bx - 2 * r + 0.02 - pick(react, d * 0.5, 0.0); let mid = pick(react, cx - 2 * r + 0.02, bx)
        for z in ([[ax, 0.0], [mid, 1.0], [cx, 2.0]]) { let s = pick(z[1] < 0.5, 0.0, z[1]); let n = (s < 0.5 ? left : (s < 1.5 ? right : "C")); p.circle(z[0], y, r).fill(sel(n == "A", "#EF9A9A", sel(n == "B", "#90CAF9", "#A5D6A7"))).wd(1.2).tag("atom:\(n)"); p.txt(z[0], y, n, 0.065) }
        if (!hit) { p.vec(ax - 0.02, y - 0.14, ax + 0.18, y - 0.14, "", Sc.RED); p.vec(cx + 0.05, y - 0.14, cx - 0.15, y - 0.14, "", Sc.RED) } else { p.vec(ax + 0.05, y - 0.14, ax - 0.13, y - 0.14, "", Sc.BLUE); p.vec(cx, y - 0.14, min(cx + 0.16, 1.46), y - 0.14, "", Sc.BLUE) }
        let k = 0.7 / max(max(v["E"], v["Ea"]), 1.0); p.rect(0.4, 0.76, v["E"] * k, 0.06).fill(sel(v["E"] >= v["Ea"], "#A5D6A7", "#EF9A9A")).wd(1.0).tag("bar"); p.line(0.4 + v["Ea"] * k, 0.72, 0.4 + v["Ea"] * k, 0.85).wd(1.6); p.txt(0.4 + v["Ea"] * k, 0.875, "Ea", 0.042); p.txt(0.33, 0.79, "E", 0.05)
    }
}

/// Maxwell–Boltzmann enerji dağılımı (olasılık yoğunluğu, 1/kJ·mol). 
fileprivate func mbE(_ e: Double, _ t: Double) -> Double { let k = 0.008314 * t; return 2 * sqrt(max(e, 0.0) / PI) * pw(1 / k, 1.5) * exp(-e / k) }
/// Ea'dan büyük enerjili taneciklerin oranı. 
fileprivate func mbFrac(_ ea: Double, _ t: Double) -> Double { let k = 0.008314 * t; var s = 0.0; for i in (span(400)) { s = s + mbE(ea + (i.toDouble() + 0.5) * k * 0.05, t) * k * 0.05 }; return min(s, 1.0) }
final class MaxwellModel: SciModel {
    static let shared = MaxwellModel()
    private init() { super.init("sci.chem.maxwell", "Maxwell–Boltzmann dağılımı", 1.5, 1.0, "maxwell boltzmann, enerji dağılımı, sıcaklık, aktivasyon enerjisi, tepkime hızı") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("T1", "T₁", "Düşük sıcaklık", 300.0, 100.0, 1500.0, 10.0, "K"), numP("T2", "T₂", "Yüksek sıcaklık", 500.0, 100.0, 1500.0, 10.0, "K"), numP("Ea", "Ea", "Aktivasyon enerjisi", 10.0, 0.0, 60.0, 1.0, "kJ/mol")]
    override func label(_ v: ParamValues) -> [String] { ["E > Ea: \(nm(mbFrac(v["Ea"], v["T1"]) * 100)) % (T₁); \(nm(mbFrac(v["Ea"], v["T2"]) * 100)) % (T₂)"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = min(v["T1"], v["T2"]); let em = max(0.008314 * max(v["T1"], v["T2"]) * 5.5, v["Ea"] * 1.15); let top = mbE(0.008314 * a / 2, a) * 1.06; let x = 0.2; let y = 0.88; let w = 1.15; let h = 0.64
        for s in (span(2)) { let t = pick(s == 0, v["T1"], v["T2"]); var xy = [Double](); xy.add(x + w * v["Ea"] / em); xy.add(y); for i in (span(61)) { let e = mix(v["Ea"], em, i.toDouble() / 60); xy.add(x + w * e / em); xy.add(y - h * mbE(e, t) / top) }; xy.add(x + w); xy.add(y); p.poly(xy, true).fill(sel(s == 0, "#BBDEFB", "#FFCDD2")).noStroke().op(0.8).tag("area:\(s)") }
        p.axes(x, y, w + 0.08, h + 0.04, "E", "N"); p.graph(x, y, w, h, em, 0.0, top, Sc.BLUE) { e in mbE(e, v["T1"]) }.tag("t1"); p.graph(x, y, w, h, em, 0.0, top, Sc.RED) { e in mbE(e, v["T2"]) }.tag("t2"); let xe = x + w * v["Ea"] / em; p.line(xe, y, xe, y - 0.4).dashed().wd(1.0); p.txt(xe, y + 0.05, "Ea", 0.045); p.txt(1.2, 0.3, "T₁", 0.05, Sc.BLUE); p.txt(1.3, 0.3, "T₂", 0.05, Sc.RED)
    }
}

/// N₂ + 3H₂ ⇌ 2NH₃: [t] tarafında [x] kadar ilerleyince Q; dengede Q = K çözülür (ikiye bölme). 
fileprivate func haber(_ n: Double, _ h: Double, _ a: Double, _ k: Double) -> Double {
    var lo = -a / 2 + 1e-9; var hi = min(n, h / 3) - 1e-9
    for i in (span(60)) { let m = (lo + hi) / 2; let q = pw(a + 2 * m, 2.0) / ((n - m) * pw(h - 3 * m, 3.0)); if (q < k) { lo = m } else { hi = m } }
    return (lo + hi) / 2
}
final class EquilibriumModel: SciModel {
    static let shared = EquilibriumModel()
    private init() { super.init("sci.chem.equilibrium", "Denge ve Le Chatelier ilkesi", 1.8, 1.0, "denge, le chatelier, denge sabiti, kc, sıcaklık, basınç, derişim, grafik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Yapılan etki", ["eq_add_n2", "eq_add_nh3", "eq_heat", "eq_cool", "eq_compress", "eq_expand", "eq_catalyst"]), numP("Kc", "Kc", "Denge sabiti", 0.5, 0.001, 100.0, 0.1), numP("N", "[N₂]", "Başlangıç N₂", 1.0, 0.1, 5.0, 0.1, "mol/L"), numP("H", "[H₂]", "Başlangıç H₂", 2.0, 0.1, 5.0, 0.1, "mol/L")]
    fileprivate func state(_ v: ParamValues) -> [Double] {
        let x = haber(v["N"], v["H"], 0.0, v["Kc"]); let n = v["N"] - x; let h = v["H"] - 3 * x; let a = 2 * x; let k = v.text("kind"); let s = pick(k == "eq_compress", 2.0, pick(k == "eq_expand", 0.5, 1.0)); let n1 = n * s + pick(k == "eq_add_n2", 1.0, 0.0); let h1 = h * s; let a1 = a * s + pick(k == "eq_add_nh3", 0.8, 0.0); let k1 = v["Kc"] * pick(k == "eq_heat", 0.25, pick(k == "eq_cool", 4.0, 1.0)); let y = haber(n1, h1, a1, k1)
        return [n, h, a, n1, h1, a1, n1 - y, h1 - 3 * y, a1 + 2 * y, k1]
    }
    override func label(_ v: ParamValues) -> [String] { let s = state(v); let d = s[8] - s[5]; return ["N₂ + 3H₂ ⇌ 2NH₃   ΔH < 0", "Kc = [NH₃]²/([N₂]·[H₂]³) = \(nm(s[9], 3))", sel(abs(d) < 1e-4, "Denge kaymaz", sel(d > 0, "Denge ürünlere kayar →", "Denge girenlere kayar ←"))] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 6.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let s = state(v); let x = 0.16; let y = 0.9; let w = 1.5; let h = 0.58; let top = max(max(max(s[1], s[4]), s[7]), max(max(s[5], s[3]), max(v["H"], s[8]))) * 1.06; let c = [Sc.BLUE, "#90A4AE", Sc.RED]; let st = [v["N"], v["H"], 0.0]; let now = (v.time == nil ? 1.0 : md(tm(v), 6.0) / 6)
        p.axes(x, y, w + 0.08, h + 0.03, "t", "mol/L"); p.line(x + w * 0.5, y, x + w * 0.5, y - h).dashed().wd(0.7)
        for i in (span(3)) { var xy = [Double](); for j in (span(121)) { let q = j.toDouble() / 120; if (q > now) { break }; let a = pick(q < 0.5, s[i] + (st[i] - s[i]) * exp(-q * 14), s[6 + i] + (s[3 + i] - s[6 + i]) * exp(-(q - 0.5) * 14)); xy.add(x + w * q); xy.add(y - h * a / top) }; if (xy.count > 3) { p.poly(xy).stroke(c[i]).wd(1.7).tag("c:\(i)") }; p.line(1.18 + 0.2 * i.toDouble(), 0.27, 1.22 + 0.2 * i.toDouble(), 0.27).stroke(c[i]).wd(2.0); p.txt(1.28 + 0.2 * i.toDouble(), 0.27, ["N₂", "H₂", "NH₃"][i], 0.042, c[i]) }
    }
}

/// Asit çözeltisine kuvvetli baz eklenince pH. [ka] < 0 kuvvetli asit. 
fileprivate func titrPh(_ ca: Double, _ va: Double, _ cb: Double, _ vb: Double, _ ka: Double) -> Double {
    var lo = 0.0; var hi = 14.0; let na = cb * vb / (va + vb); let ct = ca * va / (va + vb)
    for i in (span(50)) { let m = (lo + hi) / 2; let h = pw(10.0, -m); let f = h + na - 1e-14 / h - pick(ka < 0, ct, ct * ka / (ka + h)); if (f > 0) { lo = m } else { hi = m } }
    return (lo + hi) / 2
}
fileprivate func indicator(_ ph: Double, _ k: String) -> String { (k == "ind_litmus" ? sel(ph < 5, "#E53935", sel(ph > 8, "#3949AB", "#8E24AA")) : (k == "ind_methyl" ? sel(ph < 3.1, "#E53935", sel(ph > 4.4, "#FDD835", "#FB8C00")) : (k == "ind_phenol" ? sel(ph < 8.2, "#FFFFFF", sel(ph > 10, "#D81B60", "#F48FB1")) : ["#D32F2F", "#E64A19", "#F57C00", "#FFA000", "#FBC02D", "#CDDC39", "#8BC34A", "#4CAF50", "#26A69A", "#0097A7", "#1976D2", "#303F9F", "#512DA8", "#6A1B9A", "#4A148C"][sc(rnd(ph), 0.0, 14.0).toInt()]))) }
fileprivate let INDICATORS: [String] = ["ind_universal", "ind_litmus", "ind_methyl", "ind_phenol"]
final class TitrationCurveModel: SciModel {
    static let shared = TitrationCurveModel()
    private init() { super.init("sci.chem.titration_curve", "Titrasyon eğrisi", 1.8, 1.0, "titrasyon, asit, baz, eşdeğerlik noktası, indikatör, ph, grafik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Asit", ["acid_strong", "acid_weak"]), numP("Ca", "Ca", "Asidin derişimi", 0.1, 0.001, 5.0, 0.05, "mol/L"), numP("Va", "Va", "Asidin hacmi", 25.0, 1.0, 500.0, 5.0, "mL"), numP("Cb", "Cb", "Bazın derişimi", 0.1, 0.001, 5.0, 0.05, "mol/L"), numP("Vb", "Vb", "Eklenen baz", 20.0, 0.0, 1000.0, 1.0, "mL"), numP("pKa", "pKa", "Asidin pKa değeri", 4.76, 0.0, 12.0, 0.1), optP("ind", "İndikatör", ["ind_phenol", "ind_litmus", "ind_methyl", "ind_universal"])]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "pKa" || v.text("kind") == "acid_weak" }
    fileprivate func ka(_ v: ParamValues) -> Double { pick(v.text("kind") == "acid_weak", pw(10.0, -v["pKa"]), -1.0) }
    fileprivate func ve(_ v: ParamValues) -> Double { v["Ca"] * v["Va"] / v["Cb"] }
    override func label(_ v: ParamValues) -> [String] { ["Ca·Va = Cb·Ve", "Ve = \(nm(ve(v))) mL; pH = \(nm(titrPh(v["Ca"], v["Va"], v["Cb"], v["Vb"], ka(v)))); pH(Ve) = \(nm(titrPh(v["Ca"], v["Va"], v["Cb"], ve(v), ka(v))))"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.8; let y = 0.88; let w = 0.86; let h = 0.6; let vm = max(2 * ve(v), v["Vb"] * 1.1); let vb = (v.time == nil ? v["Vb"] : vm * md(tm(v), 8.0) / 8); let k = ka(v); let ph = titrPh(v["Ca"], v["Va"], v["Cb"], vb, k)
        p.axes(x, y, w + 0.08, h + 0.03, "Vb", "pH"); p.graph(x, y, w, h, vm, 0.0, 14.0, Sc.RED) { q in titrPh(v["Ca"], v["Va"], v["Cb"], q, k) }.tag("curve"); let xe = x + w * ve(v) / vm; p.line(xe, y, xe, y - h).dashed().wd(0.7); p.txt(xe, y + 0.045, "Ve", 0.042); p.line(x, y - h / 2, x + w, y - h / 2).dotted().wd(0.6); p.txt(x - 0.05, y - h / 2, "7", 0.042); p.txt(x - 0.05, y - h, "14", 0.042); p.dot(x + w * vb / vm, y - h * ph / 14, 0.02, Sc.BLUE).tag("now")
        // büret ve erlen
        p.rect(0.31, 0.24, 0.05, 0.36).fill("#FFFFFF").wd(1.3); let l = 0.35 * sc(1 - vb / vm, 0.0, 1.0); p.rect(0.312, 0.6 - l, 0.046, l).fill("#90CAF9").noStroke().tag("burette"); p.line(0.335, 0.6, 0.335, 0.66).wd(1.4); p.rect(0.3, 0.605, 0.07, 0.018).fill(Sc.METAL).wd(0.9); p.oval(0.335, 0.69, 0.007, 0.011).fill(Sc.LIQUID_DARK).noStroke()
        p.poly([0.19 + 0.045, 0.84, 0.48 - 0.045, 0.84, 0.48, 0.93, 0.19, 0.93], true).fill(indicator(ph, v.text("ind"))).noStroke().tag("flask"); p.poly([0.3, 0.71, 0.3, 0.76, 0.18, 0.93, 0.49, 0.93, 0.37, 0.76, 0.37, 0.71]).wd(1.6)
    }
}

final class PhModel: SciModel {
    static let shared = PhModel()
    private init() { super.init("sci.chem.ph", "pH ölçeği ve indikatörler", 1.8, 0.9, "ph, poh, asit, baz, indikatör, turnusol, fenolftalein, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("pH", "pH", "pH", 3.0, 0.0, 14.0, 0.5), optP("ind", "İndikatör", INDICATORS)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("pOH", "pOH", unit: "", solveFor: "pH") { 14 - $0["pH"] }]
    override func label(_ v: ParamValues) -> [String] { ["pH = −log[H⁺];  pH + pOH = 14", "[H⁺] = \(big(pw(10.0, -v["pH"]))); [OH⁻] = \(big(pw(10.0, v["pH"] - 14))) mol/L", sel(v["pH"] < 7, "Asidik", sel(v["pH"] > 7, "Bazik", "Nötr"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        for i in (span(15)) { let x = 0.12 + 0.104 * i.toDouble(); p.rect(x, 0.42, 0.104, 0.16).fill(indicator(i.toDouble(), v.text("ind"))).wd(0.8).tag("cell"); p.txt(x + 0.052, 0.63, "\(i)", 0.045) }
        let x = 0.172 + 0.104 * v["pH"]; p.poly([x, 0.41, x - 0.03, 0.34, x + 0.03, 0.34], true).fill(Sc.RED).wd(1.0).tag("pointer"); p.vec(0.8, 0.74, 0.2, 0.74, "", Sc.RED); p.vec(1.0, 0.74, 1.6, 0.74, "", Sc.BLUE); p.txt(0.45, 0.8, "asit", 0.05, Sc.RED); p.txt(1.35, 0.8, "baz", 0.05, Sc.BLUE); p.txt(0.9, 0.74, "7", 0.05)
    }
    override func grips(_ v: ParamValues) -> [Grip] { [Grip("pH", 0.172 + 0.104 * v["pH"], 0.37)] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { ["pH": rnd(sc((x - 0.172) / 0.104, 0.0, 14.0) * 10) / 10] }
}

final class BufferModel: SciModel {
    static let shared = BufferModel()
    private init() { super.init("sci.chem.buffer", "Tampon çözelti", 1.5, 1.0, "tampon, henderson hasselbalch, zayıf asit, konjuge baz, ph, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("pKa", "pKa", "Asidin pKa değeri", 4.76, 0.0, 14.0, 0.1), numP("nA", "nHA", "Zayıf asidin molü", 0.1, 0.001, 10.0, 0.05, "mol"), numP("nB", "nA⁻", "Konjuge bazın molü", 0.1, 0.001, 10.0, 0.05, "mol"), numP("x", "x", "Eklenen kuvvetli baz (eksi: asit)", 0.0, -1.0, 1.0, 0.01, "mol")]
    fileprivate func ph(_ v: ParamValues) -> Double { let x = sc(v["x"], -v["nB"] * 0.999, v["nA"] * 0.999); return v["pKa"] + ln((v["nB"] + x) / (v["nA"] - x)) / ln(10.0) }
    override func label(_ v: ParamValues) -> [String] { ["pH = pKa + log(nA⁻/nHA)", "pH = \(nm(ph(v)))"] }
    override func notes(_ v: ParamValues) -> [String] { (v["x"] >= v["nA"] || v["x"] <= -v["nB"] ? ["BUFFER_EXCEEDED"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = sc(v["x"], -v["nB"], v["nA"]); let a = v["nA"] - x; let b = v["nB"] + x; let m = v["nA"] + v["nB"]; for i in (span(2)) { let h = 0.55 * pick(i == 0, a, b) / m; p.rect(0.18 + 0.22 * i.toDouble(), 0.88 - h, 0.16, h).fill(sel(i == 0, "#EF9A9A", "#90CAF9")).wd(1.1).tag("bar:\(i)"); p.txt(0.26 + 0.22 * i.toDouble(), 0.93, sel(i == 0, "HA", "A⁻"), 0.05) }
        p.axes(0.78, 0.88, 0.66, 0.6, "nA⁻/n", "pH"); let pk = v["pKa"]; p.graph(0.78, 0.88, 0.6, 0.54, 1.0, pk - 2.5, pk + 2.5, Sc.RED) { q in pk + ln(sc(q, 0.002, 0.998) / (1 - sc(q, 0.002, 0.998))) / ln(10.0) }.tag("curve"); p.rect(0.78, 0.88 - 0.54 * 0.7, 0.6, 0.54 * 0.4).fill("#C8E6C9").noStroke().op(0.5); p.dot(0.78 + 0.6 * b / m, 0.88 - 0.54 * sc((ph(v) - pk + 2.5) / 5, 0.0, 1.0), 0.02, Sc.BLUE).tag("now"); p.txt(0.7, 0.61, "pKa", 0.042); p.line(0.78, 0.61, 1.38, 0.61).dotted().wd(0.7)
    }
}

fileprivate let METALS: [String] = ["metal_zn", "metal_cu", "metal_ag", "metal_fe", "metal_mg", "metal_al", "metal_ni", "metal_pb"]
fileprivate func metE(_ k: String) -> Double { [-0.76, 0.34, 0.8, -0.44, -2.37, -1.66, -0.25, -0.13][metI(k)] }
fileprivate func metI(_ k: String) -> Int { var r = 0; for i in (span(METALS.count)) { if (METALS[i] == k) { r = i } }; return r }
fileprivate func metN(_ k: String) -> Double { [2.0, 2.0, 1.0, 2.0, 2.0, 3.0, 2.0, 2.0][metI(k)] }
fileprivate func metS(_ k: String) -> String { ["Zn", "Cu", "Ag", "Fe", "Mg", "Al", "Ni", "Pb"][metI(k)] }
fileprivate func metC(_ k: String) -> String { ["#90A4AE", "#D88A5B", "#CFD8DC", "#78909C", "#B0BEC5", "#BDBDBD", "#A1A99E", "#607D8B"][metI(k)] }
fileprivate func metQ(_ k: String) -> String { metS(k) + ["⁺", "²⁺", "³⁺"][metN(k).toInt() - 1] }
final class GalvanicModel: SciModel {
    static let shared = GalvanicModel()
    private init() { super.init("sci.chem.galvanic", "Galvanik pil", 1.6, 1.1, "galvanik pil, daniell, anot, katot, tuz köprüsü, elektrot potansiyeli, nernst, elektrokimya, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("a", "1. elektrot", METALS), optP("b", "2. elektrot", ["metal_cu", "metal_zn", "metal_ag", "metal_fe", "metal_mg", "metal_al", "metal_ni", "metal_pb"]), numP("ca", "C₁", "1. çözeltinin derişimi", 1.0, 0.0001, 10.0, 0.1, "mol/L"), numP("cb", "C₂", "2. çözeltinin derişimi", 1.0, 0.0001, 10.0, 0.1, "mol/L")]
    fileprivate func e(_ k: String, _ c: Double) -> Double { metE(k) + 0.0592 / metN(k) * ln(c) / ln(10.0) }
    fileprivate func ea(_ v: ParamValues) -> Double { e(v.text("a"), v["ca"]) }
    fileprivate func eb(_ v: ParamValues) -> Double { e(v.text("b"), v["cb"]) }
    override func label(_ v: ParamValues) -> [String] { let l = ea(v) <= eb(v); let a = (l ? v.text("a") : v.text("b")); let k = (l ? v.text("b") : v.text("a")); return ["E = Ek − Ea", "E = \(nm(abs(eb(v) - ea(v)), 3)) V", "\(metS(a)) → \(metQ(a)) + \(nm(metN(a)))e⁻;  \(metQ(k)) + \(nm(metN(k)))e⁻ → \(metS(k))"] }
    override func notes(_ v: ParamValues) -> [String] { (abs(ea(v) - eb(v)) < 1e-9 ? ["SAME_ELECTRODE"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (abs(ea(v) - eb(v)) < 1e-9 ? nil : 3.0) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let left = ea(v) <= eb(v); let t = md(tm(v), 3.0) / 3
        for i in (span(2)) { let x = 0.18 + 0.78 * i.toDouble(); let k = sel(i == 0, v.text("a"), v.text("b")); p.rect(x, 0.68, 0.46, 0.32).fill(sel(metS(k) == "Cu", "#81D4FA", "#E3F2FD")).noStroke(); p.poly([x, 0.6, x, 1.0, x + 0.46, 1.0, x + 0.46, 0.6]).wd(1.7); p.rect(x + pick(i == 0, 0.08, 0.29), 0.46, 0.09, 0.44).fill(metC(k)).wd(1.2).tag("electrode"); p.txt(x + pick(i == 0, 0.125, 0.335), 0.62, metS(k), 0.05); p.txt(x + pick(i == 0, 0.32, 0.13), 0.94, metQ(k), 0.045); p.txt(x + pick(i == 0, 0.03, 0.43), 0.54, sel((i == 0) == left, "−", "+"), 0.08, sel((i == 0) == left, Sc.BLUE, Sc.RED)) }
        p.poly([0.5, 0.86, 0.5, 0.56, 1.1, 0.56, 1.1, 0.86]).stroke("#FFE0B2").wd(9.0); p.txt(0.8, 0.5, "tuz köprüsü", 0.036); p.poly([0.305, 0.46, 0.305, 0.32, 0.72, 0.32]).wd(1.3); p.poly([0.88, 0.32, 1.295, 0.32, 1.295, 0.46]).wd(1.3); p.meter(0.8, 0.32, "V", 0.075)
        let d = pick(left, 1.0, -1.0); if (abs(ea(v) - eb(v)) > 1e-9) { p.vec(0.52 - 0.08 * d, 0.38, 0.52 + 0.08 * d, 0.38, "", Sc.RED); p.txt(0.4, 0.38, "e⁻", 0.045, Sc.RED); for i in (span(4)) { p.dot(0.36 + 0.88 * pick(left, md(i.toDouble() / 4 + t, 1.0), 1 - md(i.toDouble() / 4 + t, 1.0)), 0.32, 0.011, Sc.BLUE).tag("e") } }
        p.txt(0.18 + 0.23, 1.055, sel(left, "anot", "katot"), 0.045); p.txt(0.96 + 0.23, 1.055, sel(left, "katot", "anot"), 0.045)
    }
}

final class ElectrolysisModel: SciModel {
    static let shared = ElectrolysisModel()
    private init() { super.init("sci.chem.electrolysis", "Elektroliz", 1.4, 1.1, "elektroliz, faraday, su, erimiş tuz, kaplama, anot, katot, elektrokimya, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Elektrolit", ["el_water", "el_nacl", "el_cuso4"]), numP("I", "I", "Akım", 2.0, 0.01, 1000.0, 0.5, "A"), numP("t", "t", "Süre", 30.0, 0.0, 10000.0, 5.0, "min")]
    fileprivate func ne(_ v: ParamValues) -> Double { v["I"] * v["t"] * 60 / 96485 }
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); let n = ne(v); return ["n(e⁻) = I·t/F", "n(e⁻) = \(big(n)) mol", sel(k == "el_water", "H₂: \(nm(n / 2 * 22.4, 3)) L;  O₂: \(nm(n / 4 * 22.4, 3)) L", sel(k == "el_nacl", "Na: \(nm(n * 22.99, 3)) g;  Cl₂: \(nm(n / 2 * 22.4, 3)) L", "Cu: \(nm(n / 2 * 63.55, 3)) g"))] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let t = md(tm(v), 3.0) / 3; let w = k == "el_water"; let c = k == "el_cuso4"; p.rect(0.25, 0.56, 0.9, 0.42).fill(sel(w, "#CDE9F8", sel(c, "#81D4FA", "#FFE0B2"))).noStroke(); p.poly([0.25, 0.46, 0.25, 0.98, 1.15, 0.98, 1.15, 0.46]).wd(1.8)
        for i in (span(2)) { let x = pick(i == 0, 0.48, 0.92); p.rect(x - 0.03, 0.62, 0.06, 0.28).fill(sel(c, "#D88A5B", "#546E7A")).wd(1.2).tag("electrode"); p.line(x, 0.62, x, 0.34).wd(1.3); p.txt(x, 1.04, sel(i == 0, "katot (−)", "anot (+)"), 0.045) }
        p.line(0.48, 0.34, 0.68, 0.34).wd(1.3); p.line(0.72, 0.34, 0.92, 0.34).wd(1.3); p.line(0.68, 0.305, 0.68, 0.375).wd(2.6); p.line(0.72, 0.27, 0.72, 0.41).wd(1.3); p.txt(0.77, 0.27, "+", 0.05)
        // katyonlar katoda, anyonlar anoda
        let pos = sel(w, "H⁺", sel(c, "Cu²⁺", "Na⁺")); let neg = sel(w, "OH⁻", sel(c, "SO₄²⁻", "Cl⁻")); for i in (span(2)) { let y = 0.7 + 0.15 * i.toDouble(); p.circle(mix(0.68, 0.55, t), y, 0.035).fill("#EF9A9A").wd(0.8).tag("cation"); p.txt(mix(0.68, 0.55, t), y, pos, 0.032); p.circle(mix(0.74, 0.85, t), y + 0.07, 0.035).fill("#90CAF9").wd(0.8).tag("anion"); p.txt(mix(0.74, 0.85, t), y + 0.07, neg, 0.032) }
        for i in (span(8)) { let y = 0.88 - 0.3 * md(i.toDouble() / 8 + t, 1.0); if (w) { p.circle(0.42 + 0.012 * (i % 2).toDouble(), y, 0.01).fill("#FFFFFF").wd(0.7).tag("h2") }; if ((w && i % 2 == 0) || k == "el_nacl") { p.circle(0.97 + 0.012 * (i % 2).toDouble(), y, 0.012).fill(sel(w, "#FFFFFF", "#C5E1A5")).wd(0.7).tag("gas") } }
        if (c) { let g = 0.004 + 0.03 * min(ne(v) * 8, 1.0); p.rect(0.45 - g, 0.7, g, 0.2).fill("#BF6B3B").wd(0.7).tag("deposit") }
    }
}

final class ActivityModel: SciModel {
    static let shared = ActivityModel()
    private init() { super.init("sci.chem.activity", "Aktiflik sırası", 1.7, 1.0, "aktiflik, metal, yer değiştirme, redoks, tepkime, elektrokimya") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("a", "Metal", METALS), optP("b", "Çözeltideki iyon", ["metal_cu", "metal_zn", "metal_ag", "metal_fe", "metal_mg", "metal_al", "metal_ni", "metal_pb"])]
    fileprivate func go(_ v: ParamValues) -> Bool { metE(v.text("a")) < metE(v.text("b")) - 1e-9 }
    override func label(_ v: ParamValues) -> [String] { ["\(metS(v.text("a"))) + \(metQ(v.text("b"))) → " + (go(v) ? "\(metQ(v.text("a"))) + \(metS(v.text("b")))" : "✕"), sel(go(v), "Tepkime olur: metal daha aktif", "Tepkime olmaz: metal daha aktif değil")] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let o = ["Mg", "Al", "Zn", "Fe", "Ni", "Pb", "H", "Cu", "Ag"]; let a = metS(v.text("a")); let b = metS(v.text("b"))
        for i in (span(9)) { let x = 0.12 + 0.164 * i.toDouble(); p.rrect(x, 0.34, 0.15, 0.13, 0.02).fill(sel(o[i] == a, "#A5D6A7", sel(o[i] == b, "#90CAF9", sel(o[i] == "H", "#FFF59D", "#ECEFF1")))).wd(1.1).tag("cell"); p.txt(x + 0.075, 0.405, o[i], 0.05) }; p.vec(1.55, 0.53, 0.15, 0.53, "", Sc.RED); p.txt(0.85, 0.58, "aktiflik artar", 0.042, Sc.RED)
        p.rect(0.6, 0.72, 0.5, 0.22).fill(sel(b == "Cu", "#81D4FA", "#E3F2FD")).noStroke(); p.poly([0.6, 0.65, 0.6, 0.94, 1.1, 0.94, 1.1, 0.65]).wd(1.6); p.rect(0.81, 0.63, 0.08, 0.27).fill(metC(v.text("a"))).wd(1.1); if (go(v)) { for i in (span(12)) { p.dot(pick(i % 2 == 0, 0.805, 0.895), 0.74 + 0.026 * (i / 2).toDouble(), 0.014, metC(v.text("b"))).tag("deposit") } }; p.txt(1.02, 0.88, metQ(v.text("b")), 0.042)
    }
}

final class CorrosionModel: SciModel {
    static let shared = CorrosionModel()
    private init() { super.init("sci.chem.corrosion", "Demirin paslanması", 1.5, 0.9, "korozyon, pas, demir, oksijen, su, çinko kaplama, kurban elektrot, elektrokimya") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [togP("dry", "Su", "no_water"), togP("vac", "Oksijen", "no_oxygen"), togP("zn", "Koruma", "zinc_coat"), numP("t", "t", "Süre", 30.0, 0.0, 365.0, 5.0, "d")]
    fileprivate func on(_ v: ParamValues) -> Bool { v.text("dry") == "" && v.text("vac") == "" && v.text("zn") == "" }
    override func label(_ v: ParamValues) -> [String] { ["4Fe + 3O₂ + 2xH₂O → 2Fe₂O₃·xH₂O", sel(on(v), "Paslanma olur", sel(v.text("zn") != "", "Çinko demirden önce yükseltgenir", "Paslanma olmaz: su ve oksijen birlikte gerekir"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        p.rect(0.2, 0.62, 1.1, 0.24).fill("#90A4AE").wd(1.3); p.txt(0.75, 0.78, "Fe", 0.07); if (v.text("zn") != "") { p.rect(0.2, 0.585, 1.1, 0.035).fill("#CFD8DC").wd(1.0).tag("zinc"); p.txt(1.38, 0.6, "Zn", 0.05) }; let y = pick(v.text("zn") != "", 0.585, 0.62)
        if (v.text("dry") == "") { var xy = [Double](); for i in (span(25)) { let a = PI * i.toDouble() / 24; xy.add(0.75 + 0.3 * cos(a)); xy.add(y - 0.2 * sin(a)) }; p.poly(xy, true).fill("#90CAF9").wd(1.1).op(0.85).tag("water"); p.txt(0.95, y - 0.05, "H₂O", 0.042) }
        if (v.text("vac") == "") { for i in (span(4)) { let x = 0.3 + 0.3 * i.toDouble(); p.circle(x, 0.3, 0.022).fill("#EF9A9A").wd(0.8); p.circle(x + 0.036, 0.3, 0.022).fill("#EF9A9A").wd(0.8).tag("o2"); p.vec(x + 0.018, 0.34, x + 0.018, 0.4, "", Sc.RED) } }
        if (on(v)) { let n = (sc(v["t"] / 365, 0.0, 1.0) * 50 + 4).toInt(); for i in (span(n)) { let a = 2 * PI * i.toDouble() * 0.618; let r = sqrt(i.toDouble() / 54); p.dot(0.75 + 0.24 * r * cos(a), y + 0.012 + 0.045 * r * abs(sin(a)), 0.022, sel(i % 2 == 0, "#BF5B2C", "#D2743C")).tag("rust") }; p.txt(0.58, y - 0.05, "e⁻ →", 0.045) }
    }
}

fileprivate func gasP(_ v: ParamValues) -> Double { v["P"] * pick(v.text("kind") == "gas_charles", 1.0, pick(v.text("kind") == "gas_boyle", v["V"] / v["V2"], v["T2"] / v["T"])) }
fileprivate func gasV(_ v: ParamValues) -> Double { pick(v.text("kind") == "gas_boyle", v["V2"], pick(v.text("kind") == "gas_charles", v["V"] * v["T2"] / v["T"], v["V"])) }
final class GasLawsModel: SciModel {
    static let shared = GasLawsModel()
    private init() { super.init("sci.chem.gas_laws", "Gaz yasaları (Boyle, Charles, Gay-Lussac)", 1.8, 1.0, "boyle, charles, gay lussac, gaz, basınç, hacim, sıcaklık, piston, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Yasa", ["gas_boyle", "gas_charles", "gas_gaylussac"]), numP("P", "P₁", "İlk basınç", 1.0, 0.1, 100.0, 0.1, "atm"), numP("V", "V₁", "İlk hacim", 10.0, 0.5, 100.0, 1.0, "L"), numP("T", "T₁", "İlk sıcaklık", 300.0, 50.0, 1500.0, 10.0, "K"), numP("V2", "V₂", "Son hacim", 5.0, 0.5, 100.0, 1.0, "L"), numP("T2", "T₂", "Son sıcaklık", 450.0, 50.0, 1500.0, 10.0, "K")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { (d.key != "V2" || v.text("kind") == "gas_boyle") && (d.key != "T2" || v.text("kind") != "gas_boyle") && (d.key != "T" || v.text("kind") != "gas_boyle") }
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); return [sel(k == "gas_boyle", "P₁·V₁ = P₂·V₂", sel(k == "gas_charles", "V₁/T₁ = V₂/T₂", "P₁/T₁ = P₂/T₂")), sel(k == "gas_charles", "V₂ = \(nm(gasV(v))) L", "P₂ = \(nm(gasP(v))) atm")] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let q = (v.time == nil ? 1.0 : (1 - cos(2 * PI * md(tm(v), 4.0) / 4)) / 2); let vt = max(v["V"], gasV(v)); let b = 0.88
        for s in (span(2)) { let x = 0.12 + 0.4 * s.toDouble(); let vol = pick(s == 0, v["V"], mix(v["V"], gasV(v), q)); let tt = pick(s == 0 || k == "gas_boyle", v["T"], mix(v["T"], v["T2"], q)); let h = 0.08 + 0.4 * vol / vt; p.rect(x, b - h, 0.3, h).fill(sel(tt > v["T"] * 1.02, "#FFCDD2", sel(tt < v["T"] * 0.98, "#B3E5FC", "#E3F2FD"))).noStroke().tag("gas:\(s)"); p.poly([x, 0.3, x, b, x + 0.3, b, x + 0.3, 0.3]).wd(1.6); p.rect(x + 0.004, b - h - 0.035, 0.292, 0.035).fill(Sc.METAL).wd(1.1); for i in (span(10)) { p.dot(x + 0.03 + 0.24 * bounce(md(i.toDouble() * 0.618, 1.0) * 2 + 0.6 * tm(v) * cos(i.toDouble())), b - 0.02 - (h - 0.04) * bounce(md(i.toDouble() * 0.7548, 1.0) * 2 + 0.6 * tm(v) * sin(i.toDouble())), 0.011, Sc.BLUE).tag("mol") }; if (k == "gas_gaylussac") { p.hatch(x, b - h - 0.035, x + 0.3, b - h - 0.035, -1.0) }; p.txt(x + 0.15, 0.93, sel(s == 0, "1", "2"), 0.05) }
        let x0 = 1.08; let xm = pick(k == "gas_boyle", max(v["V"], v["V2"]), max(v["T"], v["T2"])) * 1.15; let y1 = pick(k == "gas_charles", v["V"], v["P"]); let y2 = pick(k == "gas_charles", gasV(v), gasP(v)); let ym = max(y1, y2) * 1.15; p.axes(x0, b, 0.64, 0.58, sel(k == "gas_boyle", "V", "T"), sel(k == "gas_charles", "V", "P")); let t0 = pick(k == "gas_boyle", v["P"] * v["V"] / ym, 0.0); var cv = [Double](); for i in (span(61)) { let z = mix(t0, xm, i.toDouble() / 60); cv.add(x0 + 0.58 * z / xm); cv.add(b - 0.52 * pick(k == "gas_boyle", v["P"] * v["V"] / max(z, 1e-9), y1 * z / v["T"]) / ym) }; p.poly(cv).stroke(Sc.RED).wd(1.6).tag("curve")
        let a1 = pick(k == "gas_boyle", v["V"], v["T"]); let a2 = pick(k == "gas_boyle", v["V2"], v["T2"]); p.dot(x0 + 0.58 * a1 / xm, b - 0.52 * y1 / ym, 0.017); p.dot(x0 + 0.58 * a2 / xm, b - 0.52 * y2 / ym, 0.017, Sc.BLUE); p.txt(x0 + 0.58 * a1 / xm + 0.045, b - 0.52 * y1 / ym - 0.03, "1", 0.042); p.txt(x0 + 0.58 * a2 / xm + 0.045, b - 0.52 * y2 / ym - 0.03, "2", 0.042)
    }
}

final class GasMixModel: SciModel {
    static let shared = GasMixModel()
    private init() { super.init("sci.chem.gas_mix", "Kısmi basınç ve difüzyon", 1.7, 0.9, "kısmi basınç, dalton, graham, difüzyon, efüzyon, gaz, mol kesri, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Konu", ["mix_dalton", "mix_graham"]), numP("n1", "n₁", "1. gazın molü", 2.0, 0.0, 100.0, 0.5, "mol"), numP("n2", "n₂", "2. gazın molü", 1.0, 0.0, 100.0, 0.5, "mol"), numP("P", "P", "Toplam basınç", 3.0, 0.01, 1000.0, 0.5, "atm"), numP("M1", "M₁", "1. gazın mol kütlesi", 17.0, 1.0, 400.0, 1.0, "g/mol"), numP("M2", "M₂", "2. gazın mol kütlesi", 36.5, 1.0, 400.0, 1.0, "g/mol")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let g = v.text("kind") == "mix_graham"; return d.key == "kind" || g == (d.key == "M1" || d.key == "M2") }
    override func label(_ v: ParamValues) -> [String] { let s = max(v["n1"] + v["n2"], 1e-9); return (v.text("kind") == "mix_graham" ? ["v₁/v₂ = √(M₂/M₁)", "v₁/v₂ = \(nm(sqrt(v["M2"] / v["M1"]), 3))"] : ["P₁ = P·n₁/(n₁ + n₂)", "P₁ = \(nm(v["P"] * v["n1"] / s)) atm; P₂ = \(nm(v["P"] * v["n2"] / s)) atm"])}
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        if (v.text("kind") == "mix_graham") {
            let r = sqrt(v["M2"] / v["M1"]); let x = 0.2 + 1.3 * r / (1 + r); let q = (v.time == nil ? 1.0 : min(md(tm(v), 4.0) / 3, 1.0)); p.rrect(0.2, 0.46, 1.3, 0.16, 0.04).fill("#F5FBFF").wd(1.5); p.box(0.23, 0.54, 0.06, 0.12, "", "#EF9A9A"); p.box(1.47, 0.54, 0.06, 0.12, "", "#90CAF9"); p.txt(0.23, 0.38, "M₁", 0.05); p.txt(1.47, 0.38, "M₂", 0.05)
            for i in (span(6)) { let z = i.toDouble() / 6; p.dot(mix(0.28, x, q * (1 - z * 0.7)), 0.5 + 0.016 * i.toDouble(), 0.013, Sc.RED).tag("g1"); p.dot(mix(1.42, x, q * (1 - z * 0.7)), 0.5 + 0.016 * i.toDouble(), 0.013, Sc.BLUE).tag("g2") }; if (q >= 1.0) { p.oval(x, 0.54, 0.018, 0.075).fill("#FFFFFF").wd(1.2).tag("ring") }; p.dim(0.26, 0.72, x, 0.72, ""); p.dim(x, 0.72, 1.44, 0.72, ""); p.txt((0.26 + x) / 2, 0.77, "v₁·t", 0.045); p.txt((1.44 + x) / 2, 0.77, "v₂·t", 0.045)
        } else {
            let s = max(v["n1"] + v["n2"], 1e-9); let k = min(24 / s, 6.0); let a = rnd(v["n1"] * k).toInt(); let b = rnd(v["n2"] * k).toInt()
            for j in (span(3)) { let x = 0.1 + 0.52 * j.toDouble(); p.rrect(x, 0.3, 0.42, 0.42, 0.03).fill("#FAFAFA").wd(1.5); for i in (span(a + b)) { let one = i < a; if (j == 2 || (j == 0) == one) { p.dot(x + 0.03 + 0.36 * bounce(md(i.toDouble() * 0.618, 1.0) * 2 + 0.4 * tm(v) * cos(i.toDouble())), 0.33 + 0.36 * bounce(md(i.toDouble() * 0.7548, 1.0) * 2 + 0.4 * tm(v) * sin(i.toDouble())), 0.014, sel(one, Sc.RED, Sc.BLUE)).tag("mol") } }; p.txt(x + 0.21, 0.8, ["P₁", "P₂", "P = P₁ + P₂"][j], 0.05) }; p.txt(0.57, 0.51, "+", 0.07); p.txt(1.09, 0.51, "=", 0.07)
        }
    }
}

final class PolymerModel: SciModel {
    static let shared = PolymerModel()
    private init() { super.init("sci.chem.polymer", "Polimerleşme", 1.7, 0.9, "polimer, monomer, polietilen, pvc, organik, katılma polimerleşmesi, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Monomer", ["poly_pe", "poly_pvc", "poly_pp", "poly_ptfe"]), intP("n", "n", "Çizilen birim sayısı", 4.0, 1.0, 6.0)]
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); return [sel(k == "poly_pe", "n CH₂=CH₂ → (–CH₂–CH₂–)ₙ", sel(k == "poly_pvc", "n CH₂=CHCl → (–CH₂–CHCl–)ₙ", sel(k == "poly_pp", "n CH₂=CHCH₃ → (–CH₂–CH(CH₃)–)ₙ", "n CF₂=CF₂ → (–CF₂–CF₂–)ₙ")))] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 5.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let n = v["n"].toInt(); let q = (v.time == nil ? 1.0 : min(md(tm(v), 5.0) / 3.5, 1.0)); let z = sel(k == "poly_ptfe", "F", "H"); let x4 = sel(k == "poly_pvc", "Cl", sel(k == "poly_pp", "CH₃", z)); let u = 0.24; let x0 = 0.85 - u * n.toDouble() / 2; let y = 0.52
        for i in (span(n)) {
            // birimler soldan sağa sırayla bağlanır
            let join = sc(q * n.toDouble() - i.toDouble() + 0.0, 0.0, 1.0); let sep = (1 - join) * 0.02; let dy = (1 - join) * pick(i % 2 == 0, -0.1, 0.1); let a = x0 + u * i.toDouble() + 0.06 + sep; let b = a + 0.12 - sep; let yy = y + dy
            p.line(a, yy - pick(join < 1, 0.012, 0.0), b, yy - pick(join < 1, 0.012, 0.0)).wd(1.5); if (join < 1) { p.line(a, yy + 0.012, b, yy + 0.012).wd(1.5).tag("double") } else { p.line(a - 0.06, y, a, y).wd(1.5).tag("link"); p.line(b, y, b + 0.06, y).wd(1.5) }
            for s in (span(2)) { let x = pick(s == 0, a, b); for d in ([-1.0, 1.0]) { p.line(x, yy, x, yy + 0.12 * d).wd(1.2); let t = (s == 1 && d > 0 ? x4 : z); p.circle(x, yy + 0.13 * d, 0.032).fill(sel(t == "H", "#FFFFFF", sel(t == "CH₃", "#B0BEC5", "#A5D6A7"))).wd(0.9); p.txt(x, yy + 0.13 * d, t, (t == "CH₃" ? 0.028 : 0.036)) }; p.circle(x, yy, 0.034).fill("#546E7A").wd(1.0).tag("C"); p.txt(x, yy, "C", 0.04, "#FFFFFF") }
        }
        p.txt(0.85, 0.82, "M = n·\(sel(k == "poly_pe", "28,05", sel(k == "poly_pvc", "62,50", sel(k == "poly_pp", "42,08", "100,02")))) g/mol", 0.048)
    }
}

final class FunctionalGroupsModel: SciModel {
    static let shared = FunctionalGroupsModel()
    private init() { super.init("sci.chem.functional_groups", "Fonksiyonel gruplar", 1.4, 1.2, "organik, fonksiyonel grup, alkol, aldehit, keton, karboksilli asit, ester, eter, amin, amit") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [intP("n", "n", "Vurgulanan satır (0 hiçbiri)", 1.0, 0.0, 10.0)]
    override func sweepable(_ v: ParamValues? = nil) -> [ParamDef] { [] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = ["alken", "alkin", "alkol", "eter", "aldehit", "keton", "karboksilli asit", "ester", "amin", "amit"]; let b = ["C=C", "C≡C", "R–OH", "R–O–R′", "R–CHO", "R–CO–R′", "R–COOH", "R–COO–R′", "R–NH₂", "R–CONH₂"]; let c = ["CH₂=CH₂", "HC≡CH", "C₂H₅OH", "CH₃OCH₃", "CH₃CHO", "CH₃COCH₃", "CH₃COOH", "CH₃COOC₂H₅", "CH₃NH₂", "CH₃CONH₂"]
        for i in (span(10)) { let y = 0.08 + 0.104 * i.toDouble(); let on = rnd(v["n"]) == i.toDouble() + 1; p.rect(0.06, y, 1.28, 0.104).fill(sel(on, "#FFF59D", sel(i % 2 == 0, "#F5F7F8", "#FFFFFF"))).wd(pick(on, 1.6, 0.6)).tag("row"); p.txtL(0.09, y + 0.052, a[i], 0.044); p.txtL(0.54, y + 0.052, b[i], 0.044, Sc.RED); p.txtL(0.93, y + 0.052, c[i], 0.044) }
        p.line(0.51, 0.08, 0.51, 1.12).wd(0.7); p.line(0.9, 0.08, 0.9, 1.12).wd(0.7)
    }
}

final class LabVesselModel: SciModel {
    static let shared = LabVesselModel()
    private init() { super.init("sci.chem.lab_vessel", "Laboratuvar kabı ve hacim okuma", 0.9, 1.1, "beher, erlen, dereceli silindir, balon joje, büret, deney tüpü, hacim okuma, laboratuvar") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Kap", ["vs_cylinder", "vs_beaker", "vs_flask", "vs_tube", "vs_volumetric", "vs_burette"]), numP("max", "Vm", "Kabın hacmi", 100.0, 1.0, 5000.0, 10.0, "mL"), numP("V", "V", "Sıvının hacmi", 62.0, 0.0, 5000.0, 1.0, "mL"), optP("color", "Sıvının rengi", ["liq_blue", "liq_red", "liq_green", "liq_yellow", "liq_none"]), togP("heat", "Isıtma", "heating"), togP("hide", "Okuma alıştırması", "hide_reading")]
    override func label(_ v: ParamValues) -> [String] { [ (v.text("hide") != "" ? "V = ?" : "V = \(nm(v["V"])) mL")] }
    override func notes(_ v: ParamValues) -> [String] { (v["V"] > v["max"] ? ["OVERFLOW"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v.text("heat") != "" ? 2.0 : nil) }
    /// Kabın yarı genişliği; [q] 0 dip, 1 ağız. 
    fileprivate func half(_ k: String, _ q: Double) -> Double { pick(k == "vs_cylinder", 0.085, pick(k == "vs_beaker", 0.2, pick(k == "vs_tube", 0.06 * sqrt(1 - pw(1 - min(q / 0.08, 1.0), 2.0)) + 0.001, pick(k == "vs_burette", 0.035, pick(k == "vs_flask", pick(q < 0.72, mix(0.24, 0.06, q / 0.72), 0.06), pick(q < 0.45, 0.02 + 0.19 * sqrt(max(1 - pw((q - 0.21) / 0.24, 2.0), 0.0)), 0.032)))))) }
    /// Doluluk oranı → yükseklik oranı (kesit alanına göre; kabın %90'ı ölçek sonu). 
    fileprivate func level(_ k: String, _ f: Double) -> Double { var sum = 0.0; for i in (span(90)) { let h = half(k, (i.toDouble() + 0.5) / 100); sum = sum + h * h }; var s = 0.0; for i in (span(90)) { let h = half(k, (i.toDouble() + 0.5) / 100); if (s + h * h >= f * sum) { return (i.toDouble() + (f * sum - s) / (h * h)) / 100 }; s = s + h * h }; return 0.9 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let x = 0.42; let y0 = 0.9; let h = pick(k == "vs_beaker" || k == "vs_flask", 0.5, 0.68); let f = sc(v["V"] / v["max"], 0.0, 1.05); let q = level(k, f); let c = v.text("color"); let col = sel(c == "liq_red", "#EF9A9A", sel(c == "liq_green", "#A5D6A7", sel(c == "liq_yellow", "#FFF59D", sel(c == "liq_none", "#EAF6FC", "#90CAF9"))))
        var l = [Double](); for i in (span(41)) { let z = q * i.toDouble() / 40; l.add(x + half(k, z)); l.add(y0 - h * z) }; for i in (span(41)) { let z = q * (1 - i.toDouble() / 40); l.add(x - half(k, z)); l.add(y0 - h * z) }; if (v["V"] > 0) { p.poly(l, true).fill(col).noStroke().tag("liquid") }
        for s in ([-1.0, 1.0]) { var w = [Double](); for i in (span(61)) { let z = i.toDouble() / 60; w.add(x + s * half(k, z)); w.add(y0 - h * z) }; p.poly(w).wd(1.6) }; p.line(x - half(k, 0.0), y0, x + half(k, 0.0), y0).wd(1.6); if (k == "vs_cylinder") { p.rect(x - 0.15, y0, 0.3, 0.025).fill(Sc.GLASS).wd(1.3) }
        if (k == "vs_volumetric") { let z = level(k, 1.0); p.line(x - 0.045, y0 - h * z, x + 0.045, y0 - h * z).stroke(Sc.RED).wd(1.4); p.txtL(x + 0.08, y0 - h * z, "\(nm(v["max"])) mL", 0.042) }
        else if (k != "vs_tube") { for i in (span(11)) { let z = level(k, i.toDouble() / 10); let yy = y0 - h * z; let hw = half(k, z); let m = i % 5 == 0; p.line(x + hw - pick(m, 0.05, 0.03) * pick(k == "vs_burette", 0.6, 1.0), yy, x + hw, yy).wd(pick(m, 1.1, 0.7)); if (m) { let t = pick(k == "vs_burette", v["max"] * (1 - i.toDouble() / 10), v["max"] * i.toDouble() / 10); p.txtL(x + hw + 0.02, yy, nm(t), 0.04) } } }
        if (v["V"] > 0) { p.line(x - half(k, q), y0 - h * q, x + half(k, q), y0 - h * q).stroke(Sc.LIQUID_DARK).wd(1.2).tag("surface") }
        if (v.text("heat") != "") { p.smooth([x, 0.94, x + 0.05, 1.02, x + 0.035, 1.07, x - 0.035, 1.07, x - 0.05, 1.02], true).fill(Sc.FLAME_OUT).wd(0.9).tag("flame"); for i in (span(7)) { let z = q * md(i.toDouble() / 7 + md(tm(v), 2.0) / 2, 1.0); p.circle(x + half(k, z) * 0.7 * sin(i.toDouble() * 2.4), y0 - h * z - 0.004, 0.009).fill("#FFFFFF").wd(0.6).tag("bubble") } }
    }
}

/// Aufbau sırası ve elektron dizilimi (Z ≤ 36; Cr ve Cu istisnaları). 1s 2s 2p 3s 3p 4s 3d 4p. 
fileprivate func shells(_ z: Int) -> [Int] { let cap = [2, 2, 6, 2, 6, 2, 10, 6]; var out = [Int](); var r = z; for c in (cap) { let k = min(c, r); out.add(k); r = r - k }; return (z == 24 ? [2, 2, 6, 2, 6, 1, 5, 0] : (z == 29 ? [2, 2, 6, 2, 6, 1, 10, 0] : out))}
final class SubshellModel: SciModel {
    static let shared = SubshellModel()
    private init() { super.init("sci.chem.subshell", "Alt kabuk enerji diyagramı", 1.5, 1.1, "orbital, alt kabuk, aufbau, elektron dizilimi, enerji, hund, pauli") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [intP("Z", "Z", "Atom numarası", 26.0, 1.0, 36.0)]
    override func label(_ v: ParamValues) -> [String] { let e = shells(v["Z"].toInt()); let n = ["1s", "2s", "2p", "3s", "3p", "4s", "3d", "4p"]; let o = [0, 1, 2, 3, 4, 6, 5, 7]; var s = ""; for i in (o) { if (e[i] > 0) { var t = ""; for ch in ("\(e[i])") { t = t + ["⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹"]["0123456789".indexOf("\(ch)")] }; s = s + n[i] + t + " " } }; return [s] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let e = shells(v["Z"].toInt()); let n = ["1s", "2s", "2p", "3s", "3p", "4s", "3d", "4p"]; let cnt = [1, 1, 3, 1, 3, 1, 5, 3]; let xs = [0.3, 0.3, 0.62, 0.3, 0.62, 0.3, 1.04, 0.62]; let ys = [1.0, 0.8, 0.7, 0.55, 0.46, 0.35, 0.31, 0.22]; p.vec(0.12, 1.05, 0.12, 0.16, "E")
        for i in (span(8)) { for j in (span(cnt[i])) { let x = xs[i] + 0.085 * j.toDouble(); let y = ys[i]; p.line(x, y, x + 0.07, y).wd(1.6).tag("orbital"); let up = e[i] > j; let dn = e[i] > cnt[i] + j; if (up) { p.vec(x + 0.022, y - 0.005, x + 0.022, y - 0.075, "", Sc.RED) }; if (dn) { p.vec(x + 0.048, y - 0.075, x + 0.048, y - 0.005, "", Sc.BLUE) } }; p.txt(xs[i] - 0.045, ys[i], n[i], 0.042) }
    }
}

let SCI_CHEMISTRY: [ParamModel] = [
    StatesModel.shared, PhaseDiagramModel.shared, SolubilityModel.shared, SolutionModel.shared, SeparationModel.shared, SubshellModel.shared, BondingModel.shared, MoleModel.shared, LimitingModel.shared, ReactionTypesModel.shared, EnergyDiagramModel.shared, RateModel.shared, CollisionTheoryModel.shared, MaxwellModel.shared,
    EquilibriumModel.shared, TitrationCurveModel.shared, PhModel.shared, BufferModel.shared, GalvanicModel.shared, ElectrolysisModel.shared, ActivityModel.shared, CorrosionModel.shared, GasLawsModel.shared, GasMixModel.shared, PolymerModel.shared, FunctionalGroupsModel.shared, LabVesselModel.shared,
]
