// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciEcology.kt`'den üretilir; elle değiştirmeyin.
import Foundation


// v64 K13 (biyoloji B4, B5, B7, B8): ekoloji, bitkiler, bağışıklık ve mikrobiyoloji, mikroskopta ölçme.

fileprivate func find(_ l: [String], _ s: String) -> Int { for i in (span(l.count)) { if (l[i] == s) { return i } }; return -1 }
/// "çim > çekirge > kurbağa; çim > tavşan": canlılar ve bağlar (yenen, yiyen sıra numaraları). 
final class Web {
    let who: [String]; let a: [Int]; let b: [Int]; let level: [Int]; let cycle: Bool
    init(_ who: [String], _ a: [Int], _ b: [Int], _ level: [Int], _ cycle: Bool) { self.who = who; self.a = a; self.b = b; self.level = level; self.cycle = cycle }
}
func parseWeb(_ s: String) -> Web {
    var names = [String](); var a = [Int](); var b = [Int]()
    for chain in (parts(s.replace("→", ">").replace(",", ";"), ";")) { var last = -1; for w in (parts(chain, ">")) { var i = find(names, w); if (i < 0) { names.add(w); i = names.count - 1 }; if (last >= 0 && last != i) { var dup = false; for e in (span(a.count)) { if (a[e] == last && b[e] == i) { dup = true } }; if (!dup) { a.add(last); b.add(i) } }; last = i } }
    // basamak: üreticiden en uzun yol; canlı sayısına ulaşırsa döngü vardır
    var lv = [Int](); for i in (span(names.count)) { lv.add(0) }; var cycle = false
    for k in (span(names.count + 1)) { for e in (span(a.count)) { if (lv[b[e]] < lv[a[e]] + 1 && lv[a[e]] < names.count) { lv[b[e]] = lv[a[e]] + 1 } } }; for x in (lv) { if (x >= names.count) { cycle = true } }
    return Web(names, a, b, lv, cycle)
}
final class FoodWebModel: SciModel {
    static let shared = FoodWebModel()
    private init() { super.init("sci.bio.food_web", "Besin zinciri ve besin ağı", 1.5, 1.0, "besin zinciri, besin ağı, üretici, tüketici, otçul, etçil, ekosistem") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [txtP("web", "Canlılar (yenen > yiyen; zincirler ; ile ayrılır)", "çim > çekirge > kurbağa > yılan; çim > tavşan > yılan; tavşan > kartal; yılan > kartal")]
    fileprivate func alone(_ w: Web, _ i: Int) -> Bool { for e in (span(w.a.count)) { if (w.a[e] == i || w.b[e] == i) { return false } }; return true }
    override func notes(_ v: ParamValues) -> [String] { let w = parseWeb(v.text("web")); var r = [String](); var lone = false; for i in (span(w.who.count)) { if (alone(w, i)) { lone = true } }; if (lone) { r.add("FOOD_ALONE") }; if (w.cycle) { r.add("FOOD_CYCLE") }; if (w.who.count > 14) { r.add("FOOD_MANY") }; return r }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let w = parseWeb(v.text("web")); let n = w.who.count; if (n == 0 || n > 14) { return }; var top = 0; for i in (span(n)) { top = max(top, w.level[i]) }; if (w.cycle) { p.txt(0.75, 0.5, "?", 0.3, Sc.RED); return }
        var xs = [Double](); var ys = [Double](); let gap = pick(top > 0, 0.76 / max(top.toDouble(), 1.0), 0.0)
        for i in (span(n)) { var c = 0; var k = 0; for j in (span(n)) { if (w.level[j] == w.level[i]) { if (j < i) { k = k + 1 }; c = c + 1 } }; xs.add(0.38 + 1.08 * (k.toDouble() + 0.5 + pick(w.level[i] % 2 == 1 && c < 3, 0.12, 0.0)) / c.toDouble()); ys.add(0.89 - gap * w.level[i].toDouble()) }
        let rank = ["üretici", "birincil tüketici", "ikincil tüketici", "üçüncül tüketici", "dördüncül tüketici"]; for i in (span(min(top + 1, 5))) { p.txtL(0.01, 0.89 - gap * i.toDouble(), rank[i], 0.034, "#546E7A") }
        for e in (span(w.a.count)) { let x1 = xs[w.a[e]]; let y1 = ys[w.a[e]]; let x2 = xs[w.b[e]]; let y2 = ys[w.b[e]]; p.vec(x1, y1 - 0.05, mix(x2, x1, 0.06), y2 + 0.055, "", "#455A64") }
        for i in (span(n)) { let t = w.who[i]; let f = 0.045; let hw = p.tw(t, f) / 2 + 0.03; p.rrect(xs[i] - hw, ys[i] - 0.045, 2 * hw, 0.09, 0.03).fill( (w.level[i] == 0 ? "#C8E6C9" : (w.level[i] == 1 ? "#FFF9C4" : (w.level[i] == 2 ? "#FFE0B2" : "#FFCDD2")))).stroke( (alone(w, i) ? Sc.RED : "#37474F")).wd(1.3).tag("node"); p.txt(xs[i], ys[i], t, f) }
    }
}

/// Basamakların örnek canlıları: çim, çekirge, kurbağa, yılan, kartal. 
fileprivate func creature(_ a: Art, _ i: Int, _ x: Double, _ y: Double, _ s: Double) {
    if (i == 0) { grassArt(a, x + s * 0.1, y + s * 0.36, s * 3.4) }
    else if (i == 1) { a.cord(put([0.02, 0.05, 0.16, -0.22, 0.3, 0.2], x, y, s, 0.0), s * 0.035, s * 0.016, "#4F7F2A"); a.cord(put([-0.1, 0.08, -0.12, 0.2, -0.17, 0.24], x, y, s, 0.0), s * 0.016, s * 0.01, "#4F7F2A"); a.cord(put([-0.02, 0.08, -0.01, 0.2, -0.05, 0.25], x, y, s, 0.0), s * 0.016, s * 0.01, "#4F7F2A"); a.body(put(capsule(0.05, 0.02, 0.26, 0.075, -6.0, 7), x, y, s, 0.0), "#7DB049", s * 0.04, 4, 0.9); a.ball(x - s * 0.22, y + s * 0.03, s * 0.085, s * 0.095, 0.0, "#8CC152"); a.dot(x - s * 0.245, y + s * 0.0, s * 0.024, "#1E1410"); a.cord(put([-0.27, -0.03, -0.36, -0.14, -0.44, -0.16], x, y, s, 0.0), s * 0.008, s * 0.005, "#4F7F2A") }
    else if (i == 2) { a.body(cat(put([-0.3, 0.02, -0.18, -0.16, 0.02, -0.18, 0.2, -0.05, 0.28, 0.12, 0.2, 0.2, -0.1, 0.2, -0.28, 0.12], x, y, s, 0.0), true, 6), "#5FA84C", s * 0.12, 5, 1.0); a.body(cat(put([0.02, 0.12, 0.12, 0.0, 0.28, 0.02, 0.32, 0.14, 0.2, 0.22, 0.06, 0.22], x, y, s, 0.0), true, 5), "#4C9140", s * 0.06, 4, 0.9); a.cord(put([-0.12, 0.12, -0.16, 0.2, -0.24, 0.24], x, y, s, 0.0), s * 0.03, s * 0.018, "#4C9140"); a.cord(put([0.24, 0.2, 0.12, 0.24, 0.3, 0.25], x, y, s, 0.0), s * 0.024, s * 0.016, "#4C9140"); a.ball(x - s * 0.17, y - s * 0.15, s * 0.06, s * 0.06, 0.0, "#E9D98A"); a.dot(x - s * 0.18, y - s * 0.15, s * 0.026, "#1E1410"); a.line(put([-0.29, 0.04, -0.2, 0.06, -0.1, 0.02], x, y, s, 0.0), "#2C5A25", 0.9) }
    else if (i == 3) { let l = put([0.34, 0.2, 0.16, 0.12, -0.02, 0.22, -0.2, 0.14, -0.1, 0.0, 0.1, 0.02, 0.2, -0.1, 0.04, -0.2, -0.16, -0.17], x, y, s, 0.0); a.cord(l, s * 0.03, s * 0.068, "#6B4F2A"); a.cord(l, s * 0.018, s * 0.05, "#C49A52"); for j in (span(9)) { let z = along(l, 0.08 + 0.1 * j.toDouble()); a.ball(z[0], z[1], s * 0.022, s * 0.022, 0.0, "#7A5A2E") }; a.ball(x - s * 0.2, y - s * 0.17, s * 0.085, s * 0.062, 0.0, "#C49A52"); a.dot(x - s * 0.22, y - s * 0.185, s * 0.017, "#1E1410"); a.poly(put([-0.28, -0.165, -0.35, -0.16, -0.38, -0.18], x, y, s, 0.0), "#D32F2F", 1.0) }
    else { for d in ([-1.0, 1.0]) { a.body(cat(put([d * 0.05, -0.05, d * 0.2, -0.2, d * 0.44, -0.24, d * 0.5, -0.12, d * 0.4, -0.06, d * 0.42, 0.0, d * 0.3, 0.02, d * 0.28, 0.07, d * 0.08, 0.08], x, y, s, 0.0), true, 4), "#6D4A2C", s * 0.07, 4, 0.9) }; a.flat(put([-0.05, 0.1, 0.05, 0.1, 0.1, 0.28, 0.0, 0.25, -0.1, 0.28], x, y, s, 0.0), "#F2EDE3", 0.8); a.ball(x, y + s * 0.03, s * 0.09, s * 0.15, 0.0, "#6D4A2C"); a.ball(x, y - s * 0.14, s * 0.07, s * 0.072, 0.0, "#F4EFE6"); a.flat(put([-0.03, -0.12, 0.03, -0.12, 0.0, -0.05], x, y, s, 0.0), "#F2A71B", 0.6); a.dot(x - s * 0.026, y - s * 0.155, s * 0.011, "#1E1410"); a.dot(x + s * 0.026, y - s * 0.155, s * 0.011, "#1E1410") }
}
final class EcoPyramidModel: SciModel {
    static let shared = EcoPyramidModel()
    private init() { super.init("sci.bio.eco_pyramid", "Ekolojik piramitler", 1.4, 1.0, "enerji piramidi, biyokütle, sayı piramidi, yüzde on kuralı, besin zinciri") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Piramit", ["pyr_energy", "pyr_biomass", "pyr_number"]), numP("E", "E₁", "Üreticilerdeki miktar", 10000.0, 1.0, 1000000.0, 100.0), numP("k", "%", "Üst basamağa geçen oran", 10.0, 1.0, 50.0, 1.0), intP("n", "n", "Basamak sayısı", 4.0, 2.0, 5.0), togP("turn", "Üretici", "pyr_inverted")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "turn" || v.text("kind") != "pyr_energy" }
    override func notes(_ v: ParamValues) -> [String] { (v["k"] < 5 || v["k"] > 20 ? ["NOT_TEN_PERCENT"] : []) }
    fileprivate func amount(_ v: ParamValues, _ i: Int) -> Double { let inv = v.text("turn") != "" && v.text("kind") != "pyr_energy"; return (inv && i == 0 ? pick(v.text("kind") == "pyr_number", 1.0, v["E"] * v["k"] / 100 * 0.3) : v["E"] * pw(v["k"] / 100, i.toDouble()))}
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = v["n"].toInt(); let u = sel(v.text("kind") == "pyr_energy", " kJ", sel(v.text("kind") == "pyr_biomass", " g/m²", "")); let h = 0.86 / n.toDouble(); let cs = ["#7CB85C", "#F2CF55", "#F0A04B", "#DE6B5C", "#A874C9"]; let who = ["üretici", "birincil tüketici", "ikincil tüketici", "üçüncül tüketici", "dördüncül tüketici"]; var lo = 1e18; var hi = 0.0; let a = art(p)
        for i in (span(n)) { lo = min(lo, amount(v, i)); hi = max(hi, amount(v, i)) }
        for i in (span(n)) {
            // üç boyutlu basamak: ön yüz, üst yüz, yan yüz
            let m = amount(v, i); let q = ln(m / lo) / max(ln(hi / lo), 1e-9); let w = 0.2 + 0.62 * q; let y = 0.96 - h * (i.toDouble() + 1); let x0 = 0.45 - w / 2; let x1 = 0.45 + w / 2; let d = 0.045; let c = cs[i]; let dy = d * 0.62
            a.flat([x0, y + dy, x0 + d, y, x1 + d, y, x1, y + dy], mixC(c, "#FFFFFF", 0.35), 1.1); a.flat([x1, y + dy, x1 + d, y, x1 + d, y + h - dy, x1, y + h], mixC(c, "#24060F", 0.3), 1.1); a.flat([x0, y + dy, x1, y + dy, x1, y + h, x0, y + h], c, 1.1); a.glass([x0, y + dy, x1, y + dy, x1, y + dy + (h - dy) * 0.28, x0, y + dy + (h - dy) * 0.28], "#FFFFFF", 0.18)
            p.txt(0.45, y + (h + dy) / 2, big(m) + u, min(0.05, w * 0.95 / max(p.tw(big(m) + u, 1.0), 1.0))); creature(a, i, 0.97, y + h * 0.5, min(h, 0.2)); p.txtL(1.07, y + h * 0.5, who[i], 0.04); if (i > 0 && v.text("turn") == "") { p.txtL(1.07, y + h * 0.97, "↑ \(nm(v["k"])) %", 0.034, Sc.RED) }
        }
    }
}

/// Döngü oku: ad, kırık çizgi, yazının yeri. 
final class CycleArrow {
    let id: String; let xy: [Double]; let tx: Double; let ty: Double; let c: String
    init(_ id: String, _ xy: [Double], _ tx: Double, _ ty: Double, _ c: String) { self.id = id; self.xy = xy; self.tx = tx; self.ty = ty; self.c = c }
}
fileprivate let WATER: [CycleArrow] = [CycleArrow("cy_evaporate", [1.2, 0.74, 1.2, 0.36], 1.37, 0.56, "#1E88E5"), CycleArrow("cy_transpire", [0.68, 0.56, 0.72, 0.36], 0.88, 0.5, "#43A047"), CycleArrow("cy_condense", [1.1, 0.12, 0.75, 0.12], 0.92, 0.06, "#546E7A"), CycleArrow("cy_rain", [0.34, 0.3, 0.24, 0.5], 0.12, 0.38, "#1565C0"), CycleArrow("cy_runoff", [0.36, 0.66, 0.6, 0.76, 0.96, 0.8], 0.82, 0.84, "#1E88E5"), CycleArrow("cy_infiltrate", [0.3, 0.78, 0.32, 0.92, 0.95, 0.94], 0.6, 0.97, "#5D4037")]
fileprivate let CARBON: [CycleArrow] = [CycleArrow("cy_photosynthesis", [0.5, 0.2, 0.62, 0.45], 0.4, 0.33, "#43A047"), CycleArrow("cy_feed", [0.76, 0.6, 0.92, 0.64], 0.86, 0.53, "#FB8C00"), CycleArrow("cy_respire", [1.02, 0.56, 0.92, 0.2], 1.13, 0.42, "#E53935"), CycleArrow("cy_decay", [1.0, 0.72, 0.9, 0.88], 1.13, 0.8, "#6D4C41"), CycleArrow("cy_decomposer", [0.62, 0.9, 0.34, 0.74, 0.3, 0.2], 0.42, 0.68, "#8D6E63"), CycleArrow("cy_burn", [0.13, 0.52, 0.16, 0.2], 0.14, 0.41, "#424242"), CycleArrow("cy_ocean", [1.32, 0.2, 1.32, 0.7], 1.38, 0.28, "#1E88E5")]
fileprivate let NITRO: [CycleArrow] = [CycleArrow("cy_fixation", [0.3, 0.2, 0.42, 0.82], 0.22, 0.46, "#1E88E5"), CycleArrow("cy_nitrify", [0.6, 0.9, 0.84, 0.9], 0.72, 0.955, "#6D4C41"), CycleArrow("cy_uptake", [0.84, 0.86, 0.7, 0.68], 0.93, 0.76, "#43A047"), CycleArrow("cy_feed", [0.76, 0.6, 0.92, 0.64], 0.86, 0.53, "#FB8C00"), CycleArrow("cy_ammonify", [1.04, 0.72, 1.2, 0.9, 0.62, 0.84], 1.27, 0.8, "#8D6E63"), CycleArrow("cy_denitrify", [0.95, 0.86, 1.3, 0.6, 1.16, 0.2], 1.31, 0.45, "#E53935")]
fileprivate func arrowIds(_ l: [CycleArrow]) -> [String] { var r = [String](); r.add("mark_none"); for a in (l) { r.add(a.id) }; return r }
/// Zemin: üst çizgisi yumuşak, yanları ve altı düz. 
fileprivate func ground(_ top: [Double], _ x0: Double, _ x1: Double, _ y1: Double) -> [Double] { var r = [Double](); for z in (cat(top, false, 4)) { r.add(z) }; r.add(x1); r.add(y1); r.add(x0); r.add(y1); return r }
final class CycleModel: SciModel {
    static let shared = CycleModel()
    private init() { super.init("sci.bio.matter_cycles", "Madde döngüleri", 1.5, 1.0, "su döngüsü, karbon döngüsü, azot döngüsü, buharlaşma, fotosentez, ayrıştırıcı, nitrifikasyon") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Döngü", ["cyc_water", "cyc_carbon", "cyc_nitrogen"]), optP("mw", "Su döngüsünde vurgulanan", arrowIds(WATER)), optP("mc", "Karbon döngüsünde vurgulanan", arrowIds(CARBON)), optP("mn", "Azot döngüsünde vurgulanan", arrowIds(NITRO))]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let k = v.text("kind"); return (d.key == "mw" ? k == "cyc_water" : (d.key == "mc" ? k == "cyc_carbon" : (d.key == "mn" ? k == "cyc_nitrogen" : true)))}
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let water = k == "cyc_water"; let l = (water ? WATER : (k == "cyc_carbon" ? CARBON : NITRO)); let m = v.text( (water ? "mw" : (k == "cyc_carbon" ? "mc" : "mn")))
        let g = art(p); for i in (span(6)) { let y = 0.12 * i.toDouble(); g.flat([0.0, y, 1.5, y, 1.5, y + 0.1205, 0.0, y + 0.1205], mixC("#8CC9F0", "#EEF8FD", i.toDouble() / 5), 0.0) }
        g.flat(ground([0.0, 0.62, 0.2, 0.58, 0.45, 0.63, 0.7, 0.59, 0.95, 0.62, 1.2, 0.6, 1.5, 0.63], 0.0, 1.5, 0.78), "#A9CFA0", 0.0); if (water) { mountainArt(g, 0.0, 0.56, 0.7, 0.3) }
        // toprak kesiti: çim, humus, kum, kayaç
        g.flat([0.0, 0.69, 0.5, 0.71, 1.0, 0.735, 1.08, 1.0, 0.0, 1.0], "#B98D5E", 0.0); g.flat(ground([0.0, 0.76, 0.3, 0.775, 0.6, 0.77, 1.015, 0.79], 0.0, 1.08, 1.0), "#CBA877", 0.0); g.flat([0.0, 0.965, 0.4, 0.955, 0.8, 0.965, 1.07, 0.96, 1.08, 1.0, 0.0, 1.0], "#8E8478", 0.0); for i in (span(34)) { g.ball(0.02 + 1.0 * noise(i, 15.0), 0.78 + 0.17 * noise(i, 16.0), 0.004 + 0.007 * noise(i, 17.0), 0.004 + 0.005 * noise(i, 18.0), 0.0, "#9C7A50") }
        g.flat([0.0, 0.665, 0.5, 0.7, 1.0, 0.725, 1.005, 0.745, 0.5, 0.722, 0.0, 0.7], "#5C9E3F", 0.0); for i in (span(40)) { let x = 0.98 * i.toDouble() / 39; g.poly([x, 0.69 + 0.04 * x, x + 0.004, 0.672 + 0.04 * x], "#7DB955", 1.0) }
        if (k != "cyc_nitrogen") { for i in (span(5)) { let y = 0.75 + 0.05 * i.toDouble(); g.flat([1.0 + 0.016 * i.toDouble(), y, 1.5, y, 1.5, 1.0, 1.08, 1.0], mixC("#5DB7E3", "#1F6FA8", i.toDouble() / 4), 0.0) }; for i in (span(4)) { let y = 0.755 + 0.035 * i.toDouble(); let x = 1.03 + 0.012 * i.toDouble(); g.line([x, y, x + 0.09, y - 0.007, x + 0.18, y, x + 0.27, y - 0.007, x + 0.36, y, 1.49, y - 0.005], "#D6F0FB", 1.1) } }
        if (water) { sunArt(g, 1.41, 0.09, 0.05); cloudArt(g, 0.42, 0.2, 1.0, "#AEBBC5"); cloudArt(g, 1.24, 0.2, 0.95, "#F3F8FB"); for i in (span(9)) { g.cord([0.3 + 0.03 * i.toDouble(), 0.27 + 0.02 * (i % 3).toDouble(), 0.294 + 0.03 * i.toDouble(), 0.295 + 0.02 * (i % 3).toDouble()], 0.0022, 0.0035, "#3E8FD0") } }
        else { cloudArt(g, 0.4, 0.12, 1.0, "#E4EEF4"); cloudArt(g, 1.2, 0.12, 1.0, "#E4EEF4"); p.rrect(0.55, 0.075, 0.5, 0.085, 0.04).fill("#FFFFFF").op(0.85).wd(0.8); p.txt(0.8, 0.118, sel(k == "cyc_carbon", "atmosferde CO₂", "atmosferde N₂"), 0.045) }
        treeArt(g, 0.68, 0.722, 0.85); if (!water) { cowArt(g, 1.0, 0.65, 0.85) }
        if (k == "cyc_carbon") { factoryArt(g, 0.13, 0.69, 0.95); g.body(cat([0.55, 0.905, 0.72, 0.885, 0.9, 0.905, 0.91, 0.945, 0.72, 0.965, 0.55, 0.945], true, 5), "#6B4A33", 0.02, 3, 1.0); p.txt(0.73, 0.925, "ölü maddeler", 0.042, "#FFFFFF") }
        if (k == "cyc_nitrogen") { g.body(ring(0.5, 0.88, 0.095, 0.042, 0.0, 26), "#F2C84B", 0.02, 3, 1.0); p.txt(0.5, 0.88, "NH₄⁺", 0.048); g.body(ring(0.95, 0.9, 0.095, 0.042, 0.0, 26), "#9CCB6B", 0.02, 3, 1.0); p.txt(0.95, 0.9, "NO₃⁻", 0.048) }
        for a in (l) {
            let on = m == a.id; let w = pick(on, 3.0, 1.6); let c = (m == "mark_none" || on ? a.c : "#B0BEC5"); let n = a.xy.count
            p.smooth(a.xy).stroke(c).wd(w).tag("arrow:\(a.id)"); p.head(a.xy[n - 2], a.xy[n - 1], a.xy[n - 2] - a.xy[n - 4], a.xy[n - 1] - a.xy[n - 3], c); let tx = SciChoices.names[a.id] ?? ""; let fs = pick(on, 0.042, 0.036); let tw = p.tw(tx, fs) + 0.024; p.rrect(sc(a.tx, tw / 2, 1.5 - tw / 2) - tw / 2 - 0.006, a.ty - fs * 0.72, tw, fs * 1.44, fs * 0.5).fill("#FFFFFF").noStroke().op(0.82); p.txt(sc(a.tx, tw / 2, 1.5 - tw / 2), a.ty, tx, fs, mixC(c, "#000000", 0.25))
            if (v.time != nil) { for i in (span(3)) { let q = along(a.xy, md(tm(v) / 4 + i.toDouble() / 3, 1.0)); p.circle(q[0], q[1], 0.014).fill(a.c).wd(0.7).tag("flow") } }
        }
    }
}

/// Lotka–Volterra: [i] adımda av ve avcı (RK4). 
fileprivate func lotka(_ v: ParamValues, _ n: Int, _ dt: Double) -> [Double] {
    var x = v["N"]; var y = v["P"]; let a = v["a"]; let b = v["b"]; let c = v["c"]; let d = v["d"]; var r = [Double](); r.add(x); r.add(y)
    for i in (span(n)) {
        let k1 = x * (a - b * y); let l1 = y * (d * x - c); let x2 = x + k1 * dt / 2; let y2 = y + l1 * dt / 2; let k2 = x2 * (a - b * y2); let l2 = y2 * (d * x2 - c); let x3 = x + k2 * dt / 2; let y3 = y + l2 * dt / 2; let k3 = x3 * (a - b * y3); let l3 = y3 * (d * x3 - c); let x4 = x + k3 * dt; let y4 = y + l3 * dt
        x = sc(x + dt / 6 * (k1 + 2 * k2 + 2 * k3 + x4 * (a - b * y4)), 0.0, 1e6); y = sc(y + dt / 6 * (l1 + 2 * l2 + 2 * l3 + y4 * (d * x4 - c)), 0.0, 1e6); r.add(x); r.add(y)
    }
    return r
}
final class PredatorPreyModel: SciModel {
    static let shared = PredatorPreyModel()
    private init() { super.init("sci.bio.predator_prey", "Av–avcı ilişkisi", 1.5, 1.0, "av, avcı, popülasyon, tavşan, vaşak, Lotka-Volterra, grafik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Grafik", ["lv_time", "lv_phase"]), numP("N", "N₀", "Başlangıçta av", 40.0, 1.0, 200.0, 5.0), numP("P", "P₀", "Başlangıçta avcı", 9.0, 1.0, 100.0, 1.0), numP("a", "a", "Avın çoğalma hızı", 0.6, 0.05, 2.0, 0.05, "1/yıl"), numP("b", "b", "Avlanma hızı", 0.03, 0.005, 0.2, 0.005), numP("c", "c", "Avcının ölüm hızı", 0.8, 0.05, 2.0, 0.05, "1/yıl"), numP("d", "d", "Avın avcıya katkısı", 0.026, 0.002, 0.2, 0.002)]
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func label(_ v: ParamValues) -> [String] { ["dN/dt = aN − bNP;  dP/dt = dNP − cP", "N* = c/d = \(nm(v["c"] / v["d"], 1));  P* = a/b = \(nm(v["a"] / v["b"], 1))"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = 1600; let r = lotka(v, n, 0.025); var m1 = 1.0; var m2 = 1.0; for i in (span(n + 1)) { m1 = max(m1, r[2 * i]); m2 = max(m2, r[2 * i + 1]) }; let m = max(m1, m2); let q = (v.time == nil ? 1.0 : md(tm(v), 8.0) / 8); let last = max((q * n.toDouble()).toInt(), 8)
        let x0 = 0.14; let y0 = 0.9; let t = v.text("kind") == "lv_time"; var a = [Double](); var b = [Double]()
        for i in (span(last / 8 + 1)) { let j = i * 8; if (t) { let x = x0 + 1.2 * j.toDouble() / n.toDouble(); a.add(x); a.add(y0 - 0.6 * r[2 * j] / m); b.add(x); b.add(y0 - 0.6 * r[2 * j + 1] / m) } else { a.add(x0 + 1.2 * r[2 * j] / m1); a.add(y0 - 0.6 * r[2 * j + 1] / m2) } }
        if (t) { p.axes(x0, y0, 1.26, 0.66, "yıl", "N, P"); p.poly(a).stroke(Sc.GREEN).wd(1.8).tag("prey"); p.poly(b).stroke(Sc.RED).wd(1.8).tag("predator"); for i in (span(4)) { p.txt(x0 + 0.3 * (i.toDouble() + 1), y0 + 0.045, "\(10 * (i + 1))", 0.036) }; p.txt(x0 - 0.07, y0 - 0.6, nm(m, 0), 0.036); p.txt(1.2, 0.18, "av", 0.05, Sc.GREEN); p.txt(1.38, 0.18, "avcı", 0.05, Sc.RED) }
        else { p.axes(x0, y0, 1.26, 0.66, "av", "avcı"); p.poly(a).stroke(Sc.ORANGE).wd(1.8).tag("phase"); p.dot(x0 + 1.2 * v["c"] / v["d"] / m1, y0 - 0.6 * v["a"] / v["b"] / m2, 0.014, Sc.BLUE).tag("eq"); p.txt(x0 - 0.07, y0 - 0.6, nm(m2, 0), 0.036); p.txt(x0 + 1.2, y0 + 0.045, nm(m1, 0), 0.036) }
        let z = a.count; p.dot(a[z - 2], a[z - 1], 0.018, sel(t, Sc.GREEN, Sc.ORANGE)).tag("now"); if (t) { p.dot(b[z - 2], b[z - 1], 0.018, Sc.RED).tag("now") }
    }
}

fileprivate func fLight(_ l: Double) -> Double { 1 - exp(-l / 15) }
fileprivate func fCo2(_ c: Double) -> Double { 1 - exp(-c / 0.04) }
/// Sıcaklık: 30 °C'de en yüksek, 0 ve 45 °C'de sıfır. 
fileprivate func fTemp(_ t: Double) -> Double { pick(t <= 0 || t >= 45, 0.0, pick(t < 30, pw(t / 30, 1.3), 1 - pw((t - 30) / 15, 2.0))) }
final class PhotoRateModel: SciModel {
    static let shared = PhotoRateModel()
    private init() { super.init("sci.bio.photosynthesis_rate", "Fotosentez hızı", 1.5, 1.0, "fotosentez, ışık şiddeti, karbondioksit, sıcaklık, sınırlayıcı etken, hız grafiği") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Yatay eksen", ["px_light", "px_co2", "px_temp"]), numP("L", "I", "Işık şiddeti", 30.0, 0.0, 100.0, 5.0, "klx"), numP("C", "CO₂", "CO₂ derişimi", 0.04, 0.0, 0.2, 0.01, "%"), numP("T", "T", "Sıcaklık", 25.0, 0.0, 50.0, 1.0, "°C")]
    fileprivate func rate(_ l: Double, _ c: Double, _ t: Double) -> Double { 100 * min(min(fLight(l), fCo2(c)), fTemp(t)) }
    override func label(_ v: ParamValues) -> [String] { let a = fLight(v["L"]); let b = fCo2(v["C"]); let c = fTemp(v["T"]); return ["v = \(nm(rate(v["L"], v["C"], v["T"]), 1)) %", (c <= a && c <= b ? "Sınırlayan etken: sıcaklık" : (a <= b ? "Sınırlayan etken: ışık" : "Sınırlayan etken: karbondioksit"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let x0 = 0.16; let y0 = 0.88; let l = v["L"]; let c = v["C"]; let t = v["T"]; let m = (k == "px_light" ? 100.0 : (k == "px_co2" ? 0.2 : 50.0))
        p.axes(x0, y0, 1.26, 0.64, (k == "px_light" ? "klx" : (k == "px_co2" ? "CO₂ %" : "°C")), "%"); for i in (span(5)) { let z = m * (i.toDouble() + 1) / 5; p.txt(x0 + 1.18 * (i.toDouble() + 1) / 5, y0 + 0.045, nm(z), 0.036) }; p.txt(0.08, y0 - 0.56, "100", 0.036)
        p.graph(x0, y0, 1.18, 0.56, m, 0.0, 100.0, Sc.GREEN) { z in (k == "px_light" ? rate(z, c, t) : (k == "px_co2" ? rate(l, z, t) : rate(l, c, z)))}.tag("curve")
        p.graph(x0, y0, 1.18, 0.56, m, 0.0, 100.0, "#B0BEC5") { z in (k == "px_light" ? 100 * fLight(z) : (k == "px_co2" ? 100 * fCo2(z) : 100 * fTemp(z)))}.dashed().wd(1.0)
        let x = (k == "px_light" ? l : (k == "px_co2" ? c : t)); p.dot(x0 + 1.18 * x / m, y0 - 0.56 * rate(l, c, t) / 100, 0.02, Sc.RED).tag("now")
    }
    override func grips(_ v: ParamValues) -> [Grip] { let k = v.text("kind"); let m = (k == "px_light" ? v["L"] / 100 : (k == "px_co2" ? v["C"] / 0.2 : v["T"] / 50)); return [Grip("x", 0.16 + 1.18 * m, 0.88 - 0.56 * rate(v["L"], v["C"], v["T"]) / 100)] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { let q = sc((x - 0.16) / 1.18, 0.0, 1.0); let k = v.text("kind"); return (k == "px_light" ? ["L": rnd(q * 100)] : (k == "px_co2" ? ["C": rnd(q * 20) / 100] : ["T": rnd(q * 50)]))}
}

/// Yaprakta net gaz alışverişi: fotosentez (0–10) − solunum (2). 
fileprivate func gross(_ l: Double) -> Double { 10 * fLight(l) }
final class PhotoRespModel: SciModel {
    static let shared = PhotoRespModel()
    private init() { super.init("sci.bio.photosynthesis_respiration", "Fotosentez ve solunum", 1.5, 1.0, "fotosentez, solunum, gündüz, gece, oksijen, karbondioksit, kompanzasyon noktası, kloroplast, mitokondri") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("L", "I", "Işık şiddeti", 40.0, 0.0, 100.0, 5.0, "klx")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func label(_ v: ParamValues) -> [String] { let g = gross(v["L"]); return ["6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂", (abs(g - 2) < 0.3 ? "Fotosentez hızı solunum hızına eşit" : (g > 2 ? "Fotosentez daha hızlı: oksijen verilir" : "Solunum daha hızlı: oksijen alınır"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let g = gross(v["L"]); let l = v["L"] / 100; let t = tm(v) / 3; if (l > 0.02) { for i in (span(3)) { let y = 0.42 + 0.05 * i.toDouble(); p.vec(0.25, y, 0.25 + 0.12 + 0.12 * l, y + 0.05, "", Sc.ORANGE) } }
        let a = art(p); if (l > 0.02) { sunArt(a, 0.16, 0.36, 0.07) } else { a.ball(0.16, 0.36, 0.08, 0.08, 0.0, "#CFD8DC") }
        a.cord([0.36, 0.95, 0.45, 0.86, 0.52, 0.78], 0.012, 0.016, "#5C9E3F"); a.body(cat([0.42, 0.78, 0.47, 0.5, 0.68, 0.31, 0.98, 0.26, 1.3, 0.34, 1.29, 0.62, 1.12, 0.84, 0.82, 0.93, 0.56, 0.9], true, 8), "#74B34A", 0.07, 6, 1.5); let vn = "#B9DE93"; a.cord([0.46, 0.86, 0.75, 0.68, 1.27, 0.36], 0.009, 0.003, vn); for i in (span(6)) { let z = along([0.46, 0.86, 0.75, 0.68, 1.27, 0.36], 0.12 + 0.14 * i.toDouble()); a.line([z[0], z[1], z[0] + 0.03, z[1] - 0.1, z[0] + 0.1, z[1] - 0.18], vn, 0.9); a.line([z[0], z[1], z[0] + 0.1, z[1] + 0.02, z[0] + 0.17, z[1] + 0.08], vn, 0.9) }
        chloroArt(a, 0.72, 0.57, 0.17, 0.095, 0.0); mitoArt(a, 1.08, 0.59, 0.14, 0.078, 0.0); for c in (span(2)) { p.rrect(pick(c == 0, 0.61, 0.97), 0.685, 0.22, 0.055, 0.02).fill("#FFFFFF").noStroke().op(0.75) }; p.txt(0.72, 0.712, "kloroplast", 0.04); p.txt(1.08, 0.712, "mitokondri", 0.04)
        if (g > 0.05) { p.vec(0.88, 0.545, 0.96, 0.555, "", Sc.BLUE); p.txt(0.93, 0.49, "O₂", 0.042, Sc.BLUE) }; p.vec(0.97, 0.655, 0.89, 0.645, "", "#6D4C41"); p.txt(0.93, 0.7, "CO₂", 0.036, "#6D4C41")
        // yaprağın dışarıyla net alışverişi
        let net = (g - 2) / 8; let af = abs(net); if (af > 0.04) { let out = net > 0; let w = 1 + 3 * af; let e = 0.12 + 0.1 * af; let x1 = 1.24; let x2 = x1 + e; p.line(mix(x1, x2, pick(out, 0.0, 0.25)), pick(out, 0.42, 0.405), mix(x1, x2, pick(out, 0.75, 1.0)), pick(out, 0.375, 0.36)).stroke(Sc.BLUE).wd(w).tag("net"); p.head(pick(out, x2, x1), pick(out, 0.36, 0.42), pick(out, 1.0, -1.0), pick(out, -0.5, 0.5), Sc.BLUE); p.txt(1.42, 0.28, "O₂", 0.055, Sc.BLUE); p.line(mix(x1, x2, pick(out, 0.25, 0.0)), pick(out, 0.775, 0.76), mix(x1, x2, pick(out, 1.0, 0.75)), pick(out, 0.82, 0.805)).stroke("#6D4C41").wd(w).tag("net"); p.head(pick(out, x1, x2), pick(out, 0.76, 0.82), pick(out, -1.0, 1.0), pick(out, -0.5, 0.5), "#6D4C41"); p.txt(1.41, 0.9, "CO₂", 0.055, "#6D4C41")
            if (v.time != nil) { for i in (span(3)) { let z = md(t + i.toDouble() / 3, 1.0); let q = pick(out, z, 1 - z); p.dot(mix(x1, x2, q), mix(0.42, 0.36, q), 0.012, Sc.BLUE).tag("flow"); p.dot(mix(x1, x2, 1 - q), mix(0.76, 0.82, 1 - q), 0.012, "#6D4C41").tag("flow") } } }
        else { p.txt(1.4, 0.6, "=", 0.1, Sc.RED) }
    }
}

/// Stoma: iki bekçi hücresi (iç çeperi kalın), kloroplastlar. [o] açıklık. 
fileprivate func stomaArt(_ a: Art, _ x: Double, _ y: Double, _ r: Double, _ o: Double) { a.flat(ring(x, y, r * (0.12 + 0.6 * o), r * 0.78, 0.0, 30), "#24361B", 0.0); for s in ([-1.0, 1.0]) { let g = r * (0.06 + 0.5 * o); let q = cat([x, y - r, x + s * (g * 0.8 + r * 0.05), y - r * 0.58, x + s * g, y, x + s * (g * 0.8 + r * 0.05), y + r * 0.58, x, y + r, x + s * (g + r * 0.4), y + r * 0.78, x + s * (g + r * 0.56), y, x + s * (g + r * 0.4), y - r * 0.78], true, 7); a.body(q, "#7FB653", r * 0.13, 5, 1.3); a.line([x, y - r * 0.93, x + s * (g * 0.8 + r * 0.06), y - r * 0.55, x + s * (g + r * 0.02), y, x + s * (g * 0.8 + r * 0.06), y + r * 0.55, x, y + r * 0.93], "#3F6B25", 2.2); for i in (span(6)) { let t = (i.toDouble() - 2.5) / 3.4; a.ball(x + s * (g * (1 - 0.3 * t * t) + r * 0.3), y + r * 0.8 * t, r * 0.062, r * 0.045, s * 40 * t, "#2F7A2B") }; a.ball(x + s * (g + r * 0.31), y, r * 0.09, r * 0.09, 0.0, "#A58BD6") } }
fileprivate func note(_ p: Pen, _ x: Double, _ y: Double, _ s: String, _ ax: Double, _ ay: Double) { let t = p.tw(s, 0.04); let side = ax > x + t || ax < x; let lx = pick(ax > x + t, x + t + 0.012, pick(ax < x, x - 0.012, x + t / 2)); p.line(lx, y + pick(side, 0.0, pick(ay > y, 0.03, -0.03)), ax, ay).stroke("#455A64").wd(0.8); p.dot(ax, ay, 0.007, "#455A64"); p.txtL(x, y, s, 0.04) }
fileprivate func stomaCells(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ o: Double) { for s in ([-1.0, 1.0]) { let g = r * (0.1 + 0.55 * o); p.smooth([x, y - r, x + s * (g * 0.8 + r * 0.05), y - r * 0.55, x + s * g, y, x + s * (g * 0.8 + r * 0.05), y + r * 0.55, x, y + r, x + s * (g + r * 0.42), y + r * 0.7, x + s * (g + r * 0.5), y, x + s * (g + r * 0.42), y - r * 0.7], true).fill("#9CCC65").wd(1.3).tag("guard"); for i in (span(3)) { p.oval(x + s * (g + r * 0.25), y - r * 0.4 + r * 0.4 * i.toDouble(), r * 0.08, r * 0.05).fill("#33691E").noStroke() } } }
final class LeafModel: SciModel {
    static let shared = LeafModel()
    private init() { super.init("sci.bio.leaf", "Yaprağın yapısı ve stoma", 1.6, 1.0, "yaprak kesiti, stoma, epidermis, palizat, sünger parankiması, kütikula, terleme, bekçi hücresi") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Görünüm", ["lf_section", "lf_stoma"]), numP("o", "%", "Stomanın açıklığı", 80.0, 0.0, 100.0, 10.0), togP("hide", "Etiketler", "hide_labels")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 5.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let o = (v.time == nil ? v["o"] / 100 : (1 - cos(2 * PI * tm(v) / 5)) / 2); let lab = v.text("hide") == ""; let a = art(p)
        if (v.text("kind") == "lf_stoma") {
            // yaprak yüzeyi: yapboz gibi kenetlenen epidermis hücreleri
            a.flat([0.0, 0.0, 1.31, 0.0, 1.31, 1.0, 0.0, 1.0], "#5E8F3E", 0.0); for i in (span(5)) { for j in (span(4)) { let cx = 0.13 + 0.262 * i.toDouble() + 0.02 * sin(j.toDouble() * 2.4); let cy = 0.125 + 0.25 * j.toDouble(); var q = [Double](); for z in (span(20)) { let t = 2 * PI * z.toDouble() / 20; let w = 1 + 0.1 * sin(5 * t + i.toDouble() + 2 * j.toDouble()); q.add(sc(cx + 0.128 * w * pw(abs(cos(t)), 0.62) * pick(cos(t) < 0, -1.0, 1.0), 0.0, 1.31)); q.add(sc(cy + 0.121 * w * pw(abs(sin(t)), 0.62) * pick(sin(t) < 0, -1.0, 1.0), 0.0, 1.0)) }; a.body(cat(q, true, 3), "#A9D27F", 0.03, 3, 0.9) } }
            a.flat(ring(0.665, 0.51, 0.3, 0.315, 0.0, 40), "#8DBD62", 1.0); stomaArt(a, 0.665, 0.51, 0.27, o); stomaArt(a, 0.17, 0.83, 0.1, o); stomaArt(a, 1.16, 0.17, 0.1, o)
            if (o > 0.15) { p.vec(0.665, 0.16, 0.665, 0.44, "", "#6D4C41"); p.txt(0.665, 0.11, "CO₂", 0.05, "#4E342E"); p.vec(0.665, 0.58, 0.665, 0.86, "", Sc.BLUE); p.txt(0.665, 0.91, "H₂O, O₂", 0.05, "#0D47A1") }
            if (lab) { note(p, 1.34, 0.4, "bekçi hücresi", 0.665 + 0.27 * (0.35 + 0.5 * o), 0.45); note(p, 1.34, 0.55, "stoma açıklığı", 0.67, 0.52); note(p, 1.34, 0.72, "epidermis", 1.2, 0.8) }; p.txt(1.46, 0.12, sel(o > 0.5, "turgor yüksek", "turgor düşük"), 0.036, Sc.RED); return
        }
        let w = 1.18; let n = 11; a.flat([0.0, 0.06, w, 0.06, w, 0.93, 0.0, 0.93], "#EDF6DF", 0.0); a.body([0.0, 0.045, w * 0.3, 0.041, w * 0.7, 0.047, w, 0.043, w, 0.075, w * 0.5, 0.078, 0.0, 0.076], "#F2D86B", 0.01, 3, 0.9)
        func cellBox(_ x0: Double, _ y0: Double, _ x1: Double, _ y1: Double, _ r: Double) -> [Double] { var l = [Double](); let c = [x1 - r, y0 + r, -90.0, x1 - r, y1 - r, 0.0, x0 + r, y1 - r, 90.0, x0 + r, y0 + r, 180.0]; for i in (span(4)) { for j in (span(4)) { let t = rd(c[3 * i + 2] + 30 * j.toDouble()); l.add(c[3 * i] + r * cos(t)); l.add(c[3 * i + 1] + r * sin(t)) } }; return l }
        for i in (span(n)) { let x = w * i.toDouble() / n.toDouble(); a.body(cellBox(x + 0.002, 0.078, x + w / n.toDouble() - 0.002, 0.162, 0.02), "#D8EBC0", 0.018, 3, 0.9) }
        for i in (span(15)) { let x = w * i.toDouble() / 15; let c = x + w / 30; let y1 = 0.425 + 0.018 * sin(i.toDouble() * 2.1); a.body(cellBox(x + 0.003, 0.167, x + w / 15 - 0.003, y1, 0.03), "#A6D178", 0.02, 3, 0.9); for j in (span(6)) { let y = 0.2 + 0.037 * j.toDouble(); for s in ([-1.0, 1.0]) { a.ball(c + s * 0.0205, y + 0.012 * (i % 2).toDouble(), 0.0085, 0.014, 0.0, "#2F8A34") } }; a.ball(c, 0.385 + 0.018 * sin(i.toDouble() * 2.1), 0.01, 0.01, 0.0, "#8F74CE") }
        // sünger dokusu ve iletim demeti
        let sp = [0.085, 0.5, 0.21, 0.47, 0.34, 0.51, 0.88, 0.49, 1.0, 0.47, 1.1, 0.52, 0.085, 0.6, 0.17, 0.59, 0.3, 0.64, 0.42, 0.72, 0.9, 0.61, 1.02, 0.6, 1.13, 0.65, 0.09, 0.74, 0.22, 0.72, 0.33, 0.78, 0.81, 0.72, 0.94, 0.73, 1.07, 0.77, 0.14, 0.82, 0.49, 0.8, 0.86, 0.81]
        for i in (span(22)) { let x = sp[2 * i]; let y = sp[2 * i + 1]; var q = [Double](); for z in (span(9)) { let t = 2 * PI * z.toDouble() / 9; let r = 0.85 + 0.3 * noise(i * 9 + z, 19.0); q.add(x + 0.066 * r * cos(t)); q.add(y + 0.05 * r * sin(t)) }; a.body(cat(q, true, 4), "#B9DD92", 0.022, 3, 0.9); for z in (span(5)) { let t = 2 * PI * z.toDouble() / 5 + i.toDouble(); a.ball(x + 0.04 * cos(t), y + 0.028 * sin(t), 0.0105, 0.0075, dg(t) + 90, "#2F8A34") } }
        a.body(ring(0.6, 0.575, 0.145, 0.125, 0.0, 34), "#DCE99A", 0.025, 3, 1.1); for i in (span(9)) { let x = 0.505 + 0.047 * (i % 5).toDouble() + pick(i > 4, 0.024, 0.0); let y = pick(i > 4, 0.557, 0.515); a.hollow(ring(x, y, 0.0205, 0.0205, 0.0, 16), "#E06A5F", 0.01, 2, 1.0) }; for i in (span(11)) { let x = 0.515 + 0.033 * (i % 6).toDouble() + pick(i > 5, 0.016, 0.0); let y = pick(i > 5, 0.655, 0.622); a.body(ring(x, y, 0.0145, 0.013, 0.0, 14), "#6FA8E0", 0.006, 2, 0.8) }
        let gx = 0.62; for i in (span(n)) { let x = w * i.toDouble() / n.toDouble(); if (abs(x + w / 22 - gx) > 0.1) { a.body(cellBox(x + 0.002, 0.853, x + w / n.toDouble() - 0.002, 0.925, 0.018), "#D8EBC0", 0.016, 3, 0.9) } }; let g = 0.01 + 0.03 * o; for s in ([-1.0, 1.0]) { a.body(ring(gx + s * (g + 0.036), 0.888, 0.036, 0.042, 0.0, 22), "#7FB653", 0.018, 4, 1.1); a.ball(gx + s * (g + 0.044), 0.888, 0.01, 0.01, 0.0, "#2F8A34"); a.body(cellBox(min(gx + s * (g + 0.074), gx + s * 0.155), 0.856, max(gx + s * (g + 0.074), gx + s * 0.155), 0.922, 0.012), "#D8EBC0", 0.012, 2, 0.8) }
        if (o > 0.15) { p.vec(gx - 0.012, 0.995, gx - 0.012, 0.79, "", "#6D4C41"); p.vec(gx + 0.014, 0.79, gx + 0.014, 0.995, "", Sc.BLUE); p.txt(gx - 0.14, 0.965, "CO₂", 0.04, "#6D4C41"); p.txt(gx + 0.17, 0.965, "H₂O, O₂", 0.04, Sc.BLUE) }
        if (lab) { note(p, 1.24, 0.05, "kütikula", 1.15, 0.062); note(p, 1.24, 0.13, "üst epidermis", 1.12, 0.12); note(p, 1.24, 0.29, "palizat doku", 1.12, 0.3); note(p, 1.24, 0.45, "ksilem", 0.7, 0.52); note(p, 1.24, 0.57, "floem", 0.69, 0.635); note(p, 1.24, 0.68, "sünger doku", 1.09, 0.76); note(p, 1.24, 0.79, "alt epidermis", 1.12, 0.89); note(p, 1.24, 0.91, "stoma", gx + g + 0.05, 0.9) }
    }
}

/// İletim demeti: içte ksilem (kırmızı, kalın çeperli), dışta floem (mavi); [t] merkezden dışa açı. 
fileprivate func bundle(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ t: Double) { let a = art(p); let c = cos(t); let s = sin(t); a.body(ring(x, y, r * 1.22, r * 0.82, dg(t), 26), "#C9DDA0", r * 0.2, 3, 0.9); a.flat(ring(x + c * r * 0.62, y + s * r * 0.62, r * 0.42, r * 0.66, dg(t), 20), "#BFD9F2", 0.5); for i in (span(9)) { let u = r * (0.45 + 0.17 * (i / 3).toDouble()); let w = r * 0.36 * ((i % 3).toDouble() - 1); a.body(ring(x + c * u - s * w, y + s * u + c * w, r * 0.13, r * 0.13, 0.0, 10), "#6FA8E0", r * 0.05, 2, 0.6) }; for i in (span(5)) { let u = r * [-0.3, -0.3, -0.62, -0.62, -0.9][i]; let w = r * [-0.32, 0.32, -0.2, 0.2, 0.0][i]; let q = r * [0.26, 0.26, 0.19, 0.19, 0.13][i]; a.hollow(ring(x + c * u - s * w, y + s * u + c * w, q, q, 0.0, 14), "#E06A5F", q * 0.5, 2, 0.9) } }
final class TransportModel: SciModel {
    static let shared = TransportModel()
    private init() { super.init("sci.bio.plant_transport", "Bitkide taşıma (kök, gövde)", 1.5, 1.0, "ksilem, floem, odun boruları, soymuk boruları, kök kesiti, gövde kesiti, terleme, iletim demeti") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Görünüm", ["tr_flow", "tr_dicot", "tr_monocot", "tr_root"])]
    override func motionPeriod(_ v: ParamValues) -> Double? { (v.text("kind") == "tr_flow" ? 4.0 : nil) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let cx = 0.5; let cy = 0.5; let a = art(p)
        if (k == "tr_flow") {
            for i in (span(5)) { let y = 0.14 * i.toDouble(); a.flat([0.0, y, 1.5, y, 1.5, y + 0.1405, 0.0, y + 0.1405], mixC("#A9D8F3", "#F0F9FD", i.toDouble() / 4), 0.0) }; a.flat([0.0, 0.7, 1.5, 0.7, 1.5, 1.0, 0.0, 1.0], "#A67C4F", 0.0); a.flat(ground([0.0, 0.78, 0.5, 0.8, 1.0, 0.77, 1.5, 0.79], 0.0, 1.5, 1.0), "#8C6540", 0.0); for i in (span(46)) { a.ball(1.49 * noise(i, 23.0), 0.74 + 0.25 * noise(i, 24.0), 0.004 + 0.008 * noise(i, 25.0), 0.003 + 0.006 * noise(i, 26.0), 0.0, "#B98F63") }; a.flat([0.0, 0.685, 0.75, 0.69, 1.5, 0.685, 1.5, 0.712, 0.0, 0.712], "#5C9E3F", 0.0)
            let x = 0.725; for s in ([-1.0, 1.0]) { a.tube([x + s * 0.03, 0.7, x + s * 0.1, 0.78, x + s * 0.22, 0.83, x + s * 0.4, 0.87], 0.026, 0.006, "#D9B98C", true); a.tube([x + s * 0.02, 0.74, x + s * 0.07, 0.86, x + s * 0.17, 0.95], 0.02, 0.005, "#D9B98C", true); for i in (span(12)) { let z = along([x + s * 0.1, 0.78, x + s * 0.22, 0.83, x + s * 0.4, 0.87], 0.2 + 0.07 * i.toDouble()); a.line([z[0], z[1], z[0] + s * 0.006, z[1] + 0.03], "#D9B98C", 0.9); a.line([z[0], z[1], z[0] + s * 0.012, z[1] - 0.026], "#D9B98C", 0.9) } }; a.tube([x, 0.7, x + 0.005, 0.85, x - 0.005, 0.98], 0.034, 0.006, "#D9B98C", true)
            leafArt(a, x - 0.07, 0.42, 0.5, 0.1, -154.0, "#5FAE46"); leafArt(a, x + 0.07, 0.42, 0.5, 0.1, -26.0, "#5FAE46"); leafArt(a, x, 0.21, 0.2, 0.045, -122.0, "#7DC45C"); leafArt(a, x, 0.21, 0.2, 0.045, -58.0, "#7DC45C"); a.tube([x, 0.73, x, 0.45, x, 0.19], 0.088, 0.078, "#8CC46A", false); a.flat([x - 0.068, 0.73, x - 0.06, 0.2, x + 0.06, 0.2, x + 0.068, 0.73], "#DDEFC4", 0.9)
            a.tube([x - 0.035, 0.73, x - 0.033, 0.45, x - 0.031, 0.2], 0.026, 0.024, "#E0695E", false); a.tube([x + 0.035, 0.73, x + 0.033, 0.45, x + 0.031, 0.2], 0.026, 0.024, "#5A96DB", false); for i in (span(12)) { let y = 0.24 + 0.041 * i.toDouble(); a.line([x - 0.057, y, x - 0.034, y + 0.008, x - 0.011, y], "#A83B32", 0.9); if (i % 3 == 1) { a.line([x + 0.011, y, x + 0.057, y], "#2C5E9E", 1.4) } }
            p.vec(x - 0.034, 0.66, x - 0.034, 0.26, "", "#FFFFFF"); p.vec(x + 0.034, 0.26, x + 0.034, 0.66, "", "#FFFFFF"); p.vec(0.36, 0.95, 0.5, 0.89, "", "#BBDEFB"); p.vec(0.28, 0.2, 0.2, 0.08, "", "#1565C0"); note(p, 1.05, 0.5, "ksilem: su ve mineral", x - 0.02, 0.55); note(p, 1.05, 0.6, "floem: besin", x + 0.045, 0.6); p.txt(0.2, 0.93, "su ve mineral", 0.04, "#FFFFFF"); p.txt(0.3, 0.05, "terleme", 0.045, "#1565C0"); sunArt(a, 1.38, 0.1, 0.055); p.txt(1.15, 0.12, "fotosentez", 0.042, "#1B5E20")
            if (v.time != nil) { for i in (span(7)) { let z = md(tm(v) / 4 + i.toDouble() / 7, 1.0); a.ball(x - 0.034, mix(0.71, 0.21, z), 0.0115, 0.0115, 0.0, "#4FC3F7"); a.ball(x + 0.034, mix(0.21, 0.71, z), 0.0115, 0.0115, 0.0, "#FFD54F") } }; return
        }
        // enine kesit: hücre hücre doku
        let root = k == "tr_root"; a.body(ring(cx, cy, 0.445, 0.445, 0.0, 72), sel(root, "#D9B98C", "#7FB653"), 0.02, 3, 1.6); a.flat(ring(cx, cy, 0.425, 0.425, 0.0, 64), sel(root, "#FBF3E2", "#EEF6DF"), 0.8)
        for i in (span(56)) { let t = 2 * PI * i.toDouble() / 56; a.body(ring(cx + 0.41 * cos(t), cy + 0.41 * sin(t), 0.0165, 0.0215, dg(t) + 90, 10), sel(root, "#EBD3A8", "#A9D27F"), 0.008, 2, 0.7) }; let rows = (root ? 6 : 11); for j in (span(rows)) { let r = 0.375 - 0.034 * j.toDouble(); let m = (2 * PI * r / 0.037).toInt(); if (r > 0.02) { for i in (span(m)) { let t = 2 * PI * (i.toDouble() + 0.5 * (j % 2).toDouble()) / m.toDouble(); a.flat(ring(cx + r * cos(t), cy + r * sin(t), 0.0165, 0.0165, 0.0, 9), sel(root, "#FFF9EC", sel(j < 2, "#CDE6AE", "#F3F9E6")), 0.7) } } }
        if (k == "tr_dicot") { a.flat(ring(cx, cy, 0.0, 0.0, 0.0, 8), "#FFFFFF", 0.0); let cam = ring(cx, cy, 0.285, 0.285, 0.0, 60); p.poly(cam, true).stroke("#8D6E63").wd(1.8).tag("cambium"); for i in (span(8)) { let t = 2 * PI * i.toDouble() / 8; bundle(p, cx + 0.28 * cos(t), cy + 0.28 * sin(t), 0.075, t) }; note(p, 1.0, 0.2, "epidermis", 0.84, 0.235); note(p, 1.0, 0.35, "floem", cx + 0.33, cy); note(p, 1.0, 0.5, "ksilem", cx + 0.245, cy + 0.01); note(p, 1.0, 0.65, "kambiyum", cx + 0.285 * cos(0.4), cy + 0.285 * sin(0.4)); note(p, 1.0, 0.8, "öz", cx + 0.05, cy + 0.08) }
        else if (k == "tr_monocot") { for i in (span(28)) { let r = 0.37 * sqrt((i.toDouble() + 0.6) / 28); let t = i.toDouble() * 2.39996; bundle(p, cx + r * cos(t), cy + r * sin(t), 0.035, t) }; note(p, 1.0, 0.25, "epidermis", 0.86, 0.27); note(p, 1.0, 0.45, "dağınık iletim demetleri", 0.8, 0.5); note(p, 1.0, 0.65, "parankima", 0.86, 0.66) }
        else {
            for i in (span(22)) { let t = 2 * PI * i.toDouble() / 22; a.tube([cx + 0.425 * cos(t), cy + 0.425 * sin(t), cx + 0.47 * cos(t + 0.02), cy + 0.47 * sin(t + 0.02), cx + 0.495 * cos(t), cy + 0.495 * sin(t)], 0.0085, 0.0055, "#EBD3A8", true) }; for i in (span(26)) { let t = 2 * PI * i.toDouble() / 26; a.body(ring(cx + 0.185 * cos(t), cy + 0.185 * sin(t), 0.0155, 0.0215, dg(t) + 90, 12), "#C98B4B", 0.007, 2, 0.9) }; a.flat(ring(cx, cy, 0.168, 0.168, 0.0, 40), "#F3E3BF", 0.7)
            for i in (span(4)) { let t = PI / 2 * i.toDouble(); for j in (span(4)) { let r = 0.035 + 0.036 * j.toDouble(); a.hollow(ring(cx + r * cos(t), cy + r * sin(t), 0.0235 - 0.0035 * j.toDouble(), 0.0235 - 0.0035 * j.toDouble(), 0.0, 16), "#E06A5F", 0.011, 2, 1.1) }; for j in (span(7)) { let z = t + PI / 4 + 0.16 * ((j % 4).toDouble() - 1.5); let r = pick(j < 4, 0.125, 0.098); a.body(ring(cx + r * cos(z), cy + r * sin(z), 0.0115, 0.0115, 0.0, 12), "#6FA8E0", 0.005, 2, 0.8) } }; a.hollow(ring(cx, cy, 0.026, 0.026, 0.0, 18), "#E06A5F", 0.012, 2, 1.1)
            note(p, 1.0, 0.2, "emici tüy", cx + 0.48 * cos(-0.7), cy + 0.48 * sin(-0.7)); note(p, 1.0, 0.35, "korteks", 0.8, 0.4); note(p, 1.0, 0.5, "ksilem", 0.62, 0.5); note(p, 1.0, 0.65, "floem", 0.59, 0.59); note(p, 1.0, 0.8, "endodermis", cx + 0.185 * cos(0.9), cy + 0.185 * sin(0.9))
        }
    }
}

final class GerminationModel: SciModel {
    static let shared = GerminationModel()
    private init() { super.init("sci.bio.germination", "Tohum ve çimlenme", 1.5, 1.0, "tohum, çimlenme, embriyo, çenek, radikula, fasulye, mısır, su, oksijen, sıcaklık") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Görünüm", ["sd_grow", "sd_bean", "sd_corn"]), numP("q", "%", "Gelişme", 100.0, 0.0, 100.0, 5.0), optP("env", "Ortam", ["env_ok", "env_dry", "env_no_o2", "env_cold", "env_dark"])]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key == "kind" || v.text("kind") == "sd_grow" }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v.text("kind") == "sd_grow" ? 8.0 : nil) }
    override func notes(_ v: ParamValues) -> [String] { let e = v.text("env"); return (v.text("kind") == "sd_grow" && (e == "env_dry" || e == "env_no_o2" || e == "env_cold") ? ["NO_GERMINATION"] : [])}
    fileprivate func bean(_ p: Pen, _ x: Double, _ y: Double, _ r: Double) { art(p).blob([x - r, y, x - r * 0.7, y - r * 0.62, x, y - r * 0.72, x + r * 0.75, y - r * 0.6, x + r, y, x + r * 0.7, y + r * 0.55, x + r * 0.15, y + r * 0.42, x - r * 0.3, y + r * 0.45, x - r * 0.75, y + r * 0.5], "#B9743F", r * 0.35); art(p).ball(x + r * 0.05, y + r * 0.36, r * 0.12, r * 0.05, 0.0, "#F3E3C4") }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind")
        let a = art(p); if (k == "sd_bean") { a.blob([0.1, 0.5, 0.22, 0.2, 0.55, 0.12, 0.88, 0.22, 0.98, 0.5, 0.85, 0.8, 0.6, 0.72, 0.4, 0.74, 0.2, 0.82], "#A1562F", 0.03); a.blob([0.15, 0.5, 0.26, 0.25, 0.55, 0.17, 0.84, 0.27, 0.93, 0.5, 0.82, 0.73, 0.6, 0.66, 0.4, 0.68, 0.23, 0.75], "#F6E3B4", 0.13); for i in (span(5)) { a.line([0.62 + 0.05 * i.toDouble(), 0.26 + 0.02 * i.toDouble(), 0.66 + 0.05 * i.toDouble(), 0.44, 0.64 + 0.04 * i.toDouble(), 0.6], "#E3C684", 0.8) }
            a.tube([0.475, 0.45, 0.46, 0.52, 0.5, 0.6, 0.57, 0.655], 0.045, 0.016, "#EFE6A6", true); leafArt(a, 0.49, 0.47, 0.26, 0.065, -128.0, "#8CC152"); leafArt(a, 0.49, 0.47, 0.22, 0.05, -100.0, "#A5D66B"); note(p, 1.05, 0.22, "tohum kabuğu", 0.955, 0.4); note(p, 1.05, 0.42, "çenek (besin deposu)", 0.75, 0.42); note(p, 1.05, 0.58, "embriyonik gövde", 0.42, 0.37); note(p, 1.05, 0.74, "embriyonik kök", 0.53, 0.6); return }
        if (k == "sd_corn") { a.blob([0.5, 0.08, 0.78, 0.2, 0.84, 0.5, 0.68, 0.82, 0.5, 0.95, 0.32, 0.82, 0.16, 0.5, 0.22, 0.2], "#E8A31F", 0.03); a.blob([0.5, 0.14, 0.73, 0.24, 0.78, 0.5, 0.64, 0.76, 0.5, 0.86, 0.36, 0.76, 0.22, 0.5, 0.27, 0.24], "#F8DF8E", 0.1); for i in (span(60)) { let t = 2 * PI * noise(i, 27.0); let r = sqrt(noise(i, 28.0)); let x = 0.5 + 0.23 * r * cos(t); let y = 0.4 + 0.22 * r * sin(t); if (y < 0.42 || abs(x - 0.5) > 0.14) { a.ball(x, y, 0.0085, 0.0085, 0.0, "#FBEFC2") } }
            a.blob([0.5, 0.4, 0.6, 0.55, 0.6, 0.75, 0.5, 0.88, 0.4, 0.75, 0.4, 0.55], "#DCE59A", 0.04); leafArt(a, 0.5, 0.65, 0.19, 0.036, -90.0, "#8CC152"); a.tube([0.5, 0.65, 0.5, 0.74, 0.5, 0.82], 0.03, 0.022, "#D3B58C", true); note(p, 1.0, 0.18, "tohum kabuğu", 0.755, 0.2); note(p, 1.0, 0.33, "besin doku (endosperm)", 0.66, 0.35); note(p, 1.0, 0.5, "embriyonik gövde", 0.51, 0.54); note(p, 1.0, 0.65, "tek çenek", 0.58, 0.65); note(p, 1.0, 0.8, "embriyonik kök", 0.51, 0.75); return }
        let e = v.text("env"); let stop = e == "env_dry" || e == "env_no_o2" || e == "env_cold"; let q = min( (v.time == nil ? v["q"] / 100 : md(tm(v), 8.0) / 7), (stop ? 0.08 : 1.0)); let dark = e == "env_dark"; let gy = 0.6; let x = 0.75; for i in (span(5)) { let y = gy * i.toDouble() / 5; a.flat([0.0, y, 1.5, y, 1.5, y + gy / 5 + 0.0005, 0.0, y + gy / 5 + 0.0005], (dark ? mixC("#5B6670", "#8A959E", i.toDouble() / 4) : mixC("#A9D8F3", "#F0F9FD", i.toDouble() / 4)), 0.0) }; a.flat([0.0, gy, 1.5, gy, 1.5, 1.0, 0.0, 1.0], sel(e == "env_dry", "#C9A877", "#7A5232"), 0.0); a.flat(ground([0.0, gy + 0.1, 0.5, gy + 0.12, 1.0, gy + 0.09, 1.5, gy + 0.11], 0.0, 1.5, 1.0), sel(e == "env_dry", "#B9925E", "#694427"), 0.0); for i in (span(60)) { a.ball(1.49 * noise(i, 33.0), gy + 0.02 + 0.37 * noise(i, 34.0), 0.004 + 0.009 * noise(i, 35.0), 0.003 + 0.007 * noise(i, 36.0), 0.0, sel(e == "env_dry", "#D9BE93", "#94693F")) }; if (!dark && !stop) { sunArt(a, 1.36, 0.13, 0.055) }
        let root = sc((q - 0.1) / 0.5, 0.0, 1.0); let shoot = sc((q - 0.3) / 0.7, 0.0, 1.0); let leaf = sc((q - 0.7) / 0.3, 0.0, 1.0); let sy = gy + 0.12; let up = 0.44 * shoot; let c = sel(dark, "#E9E3A6", "#7DB955")
        if (root > 0.02) { let r = [x, sy + 0.02, x + 0.015, sy + 0.03 + 0.1 * root, x - 0.005, sy + 0.03 + 0.22 * root]; for i in (span(5)) { let z = 0.25 + 0.14 * i.toDouble(); if (root > z + 0.1) { for s in ([-1.0, 1.0]) { let l = 0.17 * (root - z); a.tube([x, sy + 0.03 + 0.2 * z, x + s * l * 0.6, sy + 0.045 + 0.21 * z, x + s * l, sy + 0.07 + 0.23 * z], 0.0062, 0.002, "#F0E2C4", true) } } }; a.tube(r, 0.0155, 0.004, "#F0E2C4", true) }
        if (shoot > 0.02) { let hook = pick(shoot < 0.35, 1.0, 0.0); a.tube([x, sy, x + 0.012, sy - up * 0.5, x + 0.03 * hook, sy - up, x + 0.0, sy - up + 0.02 * hook], 0.017, 0.013, c, true) }
        if (shoot < 0.35) { bean(p, x, sy, 0.085) } else { let y = sy - up * 0.8; for s in ([-1.0, 1.0]) { a.body(cat(put([0.0, 0.0, s * 0.05, -0.035, s * 0.11, -0.03, s * 0.13, 0.0, s * 0.09, 0.025, s * 0.03, 0.02], x, y, 1.0, 0.0), true, 5), "#C9B25A", 0.025, 4, 1.0) } }
        if (leaf > 0.05) { let z = pick(dark, 0.4, 1.0); leafArt(a, x, sy - up, 0.27 * leaf * z, 0.075 * leaf * z, -150.0, sel(dark, "#EFEBAE", "#5FAE46")); leafArt(a, x, sy - up, 0.27 * leaf * z, 0.075 * leaf * z, -30.0, sel(dark, "#EFEBAE", "#5FAE46")); leafArt(a, x, sy - up, 0.13 * leaf * z, 0.035 * leaf * z, -100.0, sel(dark, "#F4F1C4", "#8CC97A")) }
        p.txtL(0.02, 0.07, (stop ? "" : (q < 0.1 ? "Su alıp şişer" : (q < 0.3 ? "Kök çıkar" : (q < 0.7 || dark ? "Gövde uzar" : "Yapraklar açılır: fotosentez başlar")))), 0.045); if (dark && leaf > 0.05) { p.txt(1.2, 0.14, "ışıksızda klorofil oluşmaz", 0.036, Sc.RED) }
    }
}

final class PollinationModel: SciModel {
    static let shared = PollinationModel()
    private init() { super.init("sci.bio.pollination", "Tozlaşma ve döllenme", 1.3, 1.0, "tozlaşma, döllenme, polen, polen tüpü, dişicik tepesi, yumurta, endosperm, çift döllenme") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("q", "%", "Gelişme", 60.0, 0.0, 100.0, 5.0)]
    override func motionPeriod(_ v: ParamValues) -> Double? { 7.0 }
    override func label(_ v: ParamValues) -> [String] { let q = (v.time == nil ? v["q"] / 100 : min(md(tm(v), 7.0) / 6, 1.0)); return [ (q < 0.2 ? "Tozlaşma: polen dişicik tepesine konar" : (q < 0.85 ? "Polen tüpü yumurtalığa uzar" : "Çift döllenme"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let q = (v.time == nil ? v["q"] / 100 : min(md(tm(v), 7.0) / 6, 1.0)); let x = 0.5; let a = art(p)
        a.blob([0.44, 0.6, 0.31, 0.7, 0.28, 0.84, 0.4, 0.96, 0.6, 0.96, 0.72, 0.84, 0.69, 0.7, 0.56, 0.6], "#7DB548", 0.05); a.cave([0.5, 0.66, 0.38, 0.71, 0.33, 0.82, 0.41, 0.92, 0.59, 0.92, 0.67, 0.82, 0.62, 0.71], "#D9EDAE", 0.03); a.tube([x, 0.64, x, 0.42, x, 0.25], 0.052, 0.044, "#A7CF6B", false); a.flat([x - 0.02, 0.69, x - 0.018, 0.25, x + 0.018, 0.25, x + 0.02, 0.69], "#E4F1C4", 0.0); a.body(cat([0.37, 0.235, 0.42, 0.205, 0.5, 0.215, 0.58, 0.205, 0.63, 0.235, 0.58, 0.27, 0.5, 0.275, 0.42, 0.27], true, 6), "#C8DE6E", 0.025, 4, 1.2); for i in (span(13)) { a.ball(0.39 + 0.018 * i.toDouble(), 0.212 + 0.004 * (i % 2).toDouble(), 0.008, 0.01, 0.0, "#DCEB8E") }
        // tohum taslağı ve embriyo kesesi
        a.tube([x + 0.1, 0.9, x + 0.12, 0.86, x + 0.09, 0.82], 0.012, 0.012, "#A7CF6B", true); a.blob([x, 0.715, x + 0.075, 0.74, x + 0.115, 0.81, x + 0.08, 0.89, x, 0.91, x - 0.08, 0.89, x - 0.115, 0.81, x - 0.075, 0.74], "#F2E3A0", 0.03); a.blob([x, 0.735, x + 0.055, 0.765, x + 0.08, 0.82, x + 0.05, 0.875, x, 0.885, x - 0.05, 0.875, x - 0.08, 0.82, x - 0.055, 0.765], "#FFF9DE", 0.03); for s in ([-1.0, 1.0]) { a.ball(x + s * 0.026, 0.768, 0.011, 0.014, 0.0, "#F6B7C6"); a.ball(x + s * 0.015, 0.82, 0.0145, 0.0145, 0.0, "#B57BD0") }; for i in (span(3)) { a.ball(x - 0.022 + 0.022 * i.toDouble(), 0.87, 0.0095, 0.0095, 0.0, "#CFE0A0") }; a.ball(x, 0.764, 0.0175, 0.0195, 0.0, "#EE7FA6")
        let land = min(q / 0.15, 1.0); let px = mix(0.95, 0.47, land); let py = mix(0.1, 0.178, land); let t = sc((q - 0.2) / 0.65, 0.0, 1.0)
        if (t > 0) { let e = mix(0.21, 0.742, t); a.tube([px, 0.2, 0.488, mix(0.21, e, 0.5), x, e], 0.0125, 0.0125, "#F5B83D", true); if (q < 0.85) { a.ball(mix(px, x, t), max(e - 0.022, 0.19), 0.008, 0.0095, 0.0, "#8E44AD"); for i in (span(2)) { a.ball(mix(px, x, t), max(e - 0.05 - 0.03 * i.toDouble(), 0.19), 0.0095, 0.0115, 0.0, "#3A6FC4") } } }
        for i in (span(12)) { let an = PI / 6 * i.toDouble() + 3 * (1 - land); a.flat([px + 0.036 * cos(an - 0.16), py + 0.036 * sin(an - 0.16), px + 0.036 * cos(an + 0.16), py + 0.036 * sin(an + 0.16), px + 0.052 * cos(an), py + 0.052 * sin(an)], "#D9930F", 0.5) }; a.ball(px, py, 0.039, 0.039, 0.0, "#F5B021"); a.ball(0.585, 0.19, 0.026, 0.026, 0.0, "#F5B021")
        if (q >= 0.85) { a.ball(x, 0.764, 0.0095, 0.011, 0.0, "#3A6FC4"); a.ball(x, 0.82, 0.0095, 0.011, 0.0, "#3A6FC4") }
        note(p, 0.86, 0.24, "dişicik tepesi", 0.61, 0.24); note(p, 0.86, 0.42, "dişicik borusu", 0.54, 0.42); note(p, 0.86, 0.7, "yumurta hücresi", 0.515, 0.76); note(p, 0.86, 0.8, "polar çekirdekler", 0.525, 0.82); note(p, 0.86, 0.9, "yumurtalık", 0.67, 0.88); note(p, 0.03, 0.42, "polen tüpü", 0.485, 0.42)
        if (q >= 0.85) { p.txtL(0.02, 0.74, "zigot", 0.042, Sc.RED); p.txtL(0.02, 0.81, "endosperm", 0.042, Sc.RED) }
    }
}

final class AntibodyModel: SciModel {
    static let shared = AntibodyModel()
    private init() { super.init("sci.bio.antibody", "Antikor ve antijen", 1.4, 1.1, "antikor, antijen, bağışıklık, bağlanma, özgüllük, B lenfosit, nötrleştirme") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Görünüm", ["ab_bind", "ab_structure"]), optP("ag", "Antijen", ["ag_match", "ag_other"]), numP("q", "%", "Yaklaşma", 100.0, 0.0, 100.0, 10.0)]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key == "kind" || v.text("kind") == "ab_bind" }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v.text("kind") == "ab_bind" ? 4.0 : nil) }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "ab_structure" ? [] : [sel(v.text("ag") == "ag_match", "Antikor yalnız kendi antijenine bağlanır", "Biçimi uymayan antijene bağlanamaz")]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = art(p)
        if (v.text("kind") == "ab_structure") {
            // on iki küresel bölge: ağır zincirler mavi, hafif zincirler yeşil, değişken uçlar sarı
            let x = 0.45; for s in ([-1.0, 1.0]) { a.cord([x + s * 0.045, 0.87, x + s * 0.042, 0.6, x + s * 0.05, 0.5, x + s * 0.13, 0.4, x + s * 0.225, 0.27], 0.012, 0.012, "#3E57A8"); a.cord([x + s * 0.21, 0.455, x + s * 0.305, 0.325], 0.011, 0.011, "#2E8B7A"); a.ball(x + s * 0.052, 0.87, 0.06, 0.066, 0.0, "#5C7BD6"); a.ball(x + s * 0.052, 0.72, 0.058, 0.066, 0.0, "#5C7BD6"); a.ball(x + s * 0.135, 0.395, 0.062, 0.052, s * -52, "#5C7BD6"); a.ball(x + s * 0.21, 0.455, 0.058, 0.049, s * -52, "#4DB6A3"); a.ball(x + s * 0.225, 0.27, 0.06, 0.05, s * -52, "#F2C230"); a.ball(x + s * 0.305, 0.325, 0.057, 0.048, s * -52, "#F2C230") }
            a.poly([x - 0.04, 0.58, x + 0.04, 0.58], "#D32F2F", 2.4); a.poly([x - 0.04, 0.62, x + 0.04, 0.62], "#D32F2F", 2.4); a.poly([x - 0.16, 0.47, x - 0.12, 0.44], "#D32F2F", 2.4); a.poly([x + 0.16, 0.47, x + 0.12, 0.44], "#D32F2F", 2.4); note(p, 0.95, 0.2, "antijen bağlanma yeri", 0.77, 0.27); note(p, 0.95, 0.4, "hafif zincir", 0.69, 0.44); note(p, 0.95, 0.6, "disülfit bağı", 0.48, 0.6); note(p, 0.95, 0.8, "ağır zincir", 0.53, 0.8); return
        }
        let ok = v.text("ag") == "ag_match"; let q = ( (v.time == nil ? v["q"] / 100 : min(md(tm(v), 4.0) / 2.5, 1.0))) * pick(ok, 1.0, 0.5); let cx = 0.7; let cy = 0.6
        for i in (span(12)) { let t = 30 * i.toDouble(); let c = cos(rd(t)); let s = sin(rd(t)); a.cord([cx + 0.14 * c, cy + 0.14 * s, cx + 0.182 * c, cy + 0.182 * s], 0.008, 0.007, sel(ok, "#B3414A", "#3E7F45")); if (ok) { a.ball(cx + 0.19 * c, cy + 0.19 * s, 0.018, 0.014, t + 90, "#E5555F") } else { a.flat(put([-0.004, -0.02, 0.026, 0.0, -0.004, 0.02], cx + 0.182 * c, cy + 0.182 * s, 1.0, t), "#5FB56A", 1.0) } }; a.ball(cx, cy, 0.152, 0.152, 0.0, sel(ok, "#E08A7A", "#A9C98A")); for i in (span(26)) { let t = 2 * PI * noise(i, 37.0); let r = 0.13 * sqrt(noise(i, 38.0)); a.dot(cx + r * cos(t), cy + r * sin(t), 0.0065, sel(ok, "#B85F50", "#6F9A52")) }
        for i in (span(6)) { let t = 60 * i.toDouble(); let h = t + 90 + 51; let f = 1.35; let z = put([0.09, -0.046], 0.0, 0.0, f, h); let r = mix(0.27, 0.205, q); antibodyArt(a, cx + r * cos(rd(t)) - z[0], cy + r * sin(rd(t)) - z[1], f, h) }
    }
}

/// Antikor miktarı (göreli): maruz kalmadan [t] gün sonra yükselme ve sönme. 
fileprivate func titer(_ t: Double, _ lag: Double, _ rise: Double, _ top: Double, _ fall: Double) -> Double { pick(t <= lag, 0.0, top * (1 - exp(-(t - lag) / rise)) * exp(-max(t - lag - 3 * rise, 0.0) / fall)) }
final class ImmuneResponseModel: SciModel {
    static let shared = ImmuneResponseModel()
    private init() { super.init("sci.bio.immune_response", "Bağışıklık yanıtı ve aşı", 1.5, 1.0, "aşı, birincil yanıt, ikincil yanıt, bellek hücresi, antikor, bağışıklık, grafik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("first", "İlk karşılaşma", ["im_vaccine", "im_disease"]), numP("t2", "t₂", "İkinci karşılaşma", 40.0, 20.0, 80.0, 5.0, "gün"), togP("only", "Karşılaştırma", "im_single")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 6.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x0 = 0.15; let y0 = 0.86; let t2 = v["t2"]; let m = 100.0; let one = v.text("only") != ""; let q = (v.time == nil ? 1.0 : md(tm(v), 6.0) / 6)
        p.axes(x0, y0, 1.28, 0.72, "gün", "antikor"); for i in (span(5)) { p.txt(x0 + 1.2 * (i.toDouble() + 1) / 5, y0 + 0.045, "\(20 * (i + 1))", 0.036) }
        var xy = [Double](); for i in (span(201)) { let t = m * i.toDouble() / 200; if (t <= m * q + 0.6) { let a = titer(t, 5.0, 4.0, 0.22, 25.0); let b = (one ? 0.0 : titer(t - t2, 1.5, 2.5, 0.95, 90.0)); xy.add(x0 + 1.2 * t / m); xy.add(y0 - 0.62 * min(a + b, 1.0)) } }; p.poly(xy).stroke("#5C6BC0").wd(2.2).tag("curve")
        p.vec(x0 + 0.012, y0 - 0.32, x0 + 0.012, y0 - 0.02, "", Sc.GREEN); p.txtL(x0 + 0.03, y0 - 0.34, sel(v.text("first") == "im_vaccine", "aşı", "ilk hastalık"), 0.045, Sc.GREEN); p.txt(x0 + 0.27, y0 - 0.25, "birincil yanıt", 0.042)
        if (!one) { let x = x0 + 1.2 * t2 / m; p.vec(x, y0 - 0.2, x, y0 - 0.02, "", Sc.RED); p.txt(x, y0 - 0.23, "mikrop", 0.045, Sc.RED); p.txt(min(x + 0.12, 1.25), y0 - 0.67, "ikincil yanıt: hızlı ve güçlü", 0.042); p.txt(min(x + 0.32, 1.24), y0 - 0.28, "bellek hücreleri", 0.04, "#5C6BC0") }
    }
}

/// log10 sayı: uyum, üreme (ikiye katlanma), durağan, ölüm. 
fileprivate func lgCount(_ v: ParamValues, _ t: Double) -> Double { let a = ln(v["N0"]) / ln(10.0); let k = max(ln(v["K"]) / ln(10.0), a); let r = ln(2.0) / ln(10.0) / v["g"] * 60; let t1 = v["lag"]; let t2 = t1 + (k - a) / r; let t3 = t2 + v["st"]; return (t <= t1 ? a : (t <= t2 ? a + r * (t - t1) : (t <= t3 ? k : max(k - r * 0.45 * (t - t3), 0.0))))}
final class BacterialGrowthModel: SciModel {
    static let shared = BacterialGrowthModel()
    private init() { super.init("sci.bio.bacterial_growth", "Bakteri büyüme eğrisi", 1.5, 1.0, "bakteri, üreme, ikiye katlanma, büyüme eğrisi, uyum evresi, logaritmik evre, durağan evre, ölüm evresi") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("N0", "N₀", "Başlangıçtaki bakteri", 100.0, 1.0, 1000000.0, 10.0), numP("g", "g", "İkiye katlanma süresi", 20.0, 5.0, 240.0, 5.0, "dk"), numP("lag", "t₁", "Uyum süresi", 2.0, 0.0, 10.0, 0.5, "sa"), numP("K", "K", "En yüksek sayı", 1e9, 1000.0, 1e12, 1e6), numP("st", "t₃", "Durağan evrenin süresi", 5.0, 0.0, 24.0, 1.0, "sa"), numP("t", "t", "Süre", 6.0, 0.0, 48.0, 0.5, "sa")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 6.0 }
    fileprivate func end(_ v: ParamValues) -> Double { let a = ln(v["N0"]); let r = ln(2.0) / v["g"] * 60; let t2 = v["lag"] + max(ln(v["K"]) - a, 0.0) / r; return max(t2 + v["st"] + max(t2 - v["lag"], 2.0) * 0.8, max(v["t"], 1.0)) }
    override func label(_ v: ParamValues) -> [String] { let e = end(v); let t = (v.time == nil ? v["t"] : e * md(tm(v), 6.0) / 6); return ["N = N₀·2^(t/g)", "t = \(nm(t, 1)) sa; N = \(big(pw(10.0, lgCount(v, t))))"] }
    override var labelRight: Bool { true }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x0 = 0.17; let y0 = 0.88; let e = end(v); let top = max(ln(v["K"]) / ln(10.0), ln(v["N0"]) / ln(10.0)) + 0.5; p.axes(x0, y0, 1.26, 0.64, "sa", "log N"); p.graph(x0, y0, 1.18, 0.58, e, 0.0, top, Sc.GREEN) { t in lgCount(v, t) }.wd(2.0).tag("curve")
        let a = ln(v["N0"]); let r = ln(2.0) / v["g"] * 60; let t1 = v["lag"]; let t2 = t1 + max(ln(v["K"]) - a, 0.0) / r; let t3 = t2 + v["st"]; let ts = [0.0, t1, t2, t3, e]; let ns = ["uyum", "üreme", "durağan", "ölüm"]; for i in (span(4)) { let u = x0 + 1.18 * ts[i] / e; let w = x0 + 1.18 * ts[i + 1] / e; if (i > 0) { p.line(u, y0, u, y0 - 0.6).dashed().stroke("#90A4AE").wd(0.8) }; if (w - u > 0.02) { p.txt((u + w) / 2, y0 + 0.05, ns[i], min(0.042, (w - u) * 1.6 / max(p.tw(ns[i], 1.0), 1.0))) } }
        let t = (v.time == nil ? v["t"] : e * md(tm(v), 6.0) / 6); p.dot(x0 + 1.18 * t / e, y0 - 0.58 * min(lgCount(v, t) / top, 1.0), 0.02, Sc.RED).tag("now")
    }
}

fileprivate func phage(_ p: Pen, _ x: Double, _ y: Double, _ s: Double, _ full: Bool) { phageArt(artAt(p, x - 0.35 * 0.2 * s, y - 0.74 * 0.2 * s, 0.2 * s), pick(full, 0.0, 1.0)) }
fileprivate let LYTIC: [String] = ["lyt_attach", "lyt_inject", "lyt_copy", "lyt_assemble", "lyt_burst"]
fileprivate let LYSO: [String] = ["lyt_attach", "lyt_inject", "lys_integrate", "lys_divide", "lys_induce"]
final class PhageCycleModel: SciModel {
    static let shared = PhageCycleModel()
    private init() { super.init("sci.bio.phage_cycle", "Virüsün çoğalması (litik ve lizojenik)", 1.5, 1.0, "virüs, bakteriyofaj, litik döngü, lizojenik döngü, profaj, bakteri, çoğalma") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Döngü", ["ph_lytic", "ph_lysogenic"]), optP("s1", "Litik döngünün evresi", LYTIC), optP("s2", "Lizojenik döngünün evresi", LYSO)]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let l = v.text("kind") == "ph_lytic"; return (d.key == "s1" ? l : (d.key == "s2" ? !l : true))}
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    fileprivate func stage(_ v: ParamValues) -> Int { let l = v.text("kind") == "ph_lytic"; return (v.time == nil ? find( (l ? LYTIC : LYSO), v.text( (l ? "s1" : "s2"))) : min((md(tm(v), 10.0) / 2).toInt(), 4))}
    override func label(_ v: ParamValues) -> [String] { let l = v.text("kind") == "ph_lytic"; let i = max(stage(v), 0); return [SciChoices.names[ (l ? LYTIC[i] : LYSO[i])] ?? ""] }
    fileprivate func cell(_ p: Pen, _ x: Double, _ y: Double, _ w: Double, _ h: Double, _ own: Bool) {
        let a = art(p); let l = w / 2; let r = h / 2; for i in (span(26)) { let t = 2 * PI * (i.toDouble() + 0.5) / 26; let c = cos(t); let s = sin(t); let px = x + sc(c * l, -(l - r), l - r) + r * c; let py = y + r * s; a.cord([px, py, px + 0.035 * c, py + 0.035 * s], 0.0035, 0.0018, "#9CB36A") }
        a.body(capsule(x, y, l, r, 0.0, 14), "#7CB342", 0.018, 3, 1.4); a.body(capsule(x, y, l - 0.022, r - 0.022, 0.0, 14), "#E0A93A", 0.01, 2, 0.9); a.flat(capsule(x, y, l - 0.034, r - 0.034, 0.0, 14), "#EAF0C2", 0.5); a.flat(capsule(x - 0.008, y - 0.01, l - 0.07, max(r - 0.075, 0.02), 0.0, 12), "#F5F8DF", 0.0); for i in (span(34)) { let u = (l - 0.07) * (2 * noise(i, 45.0) - 1); let w2 = (r - 0.055) * (2 * noise(i, 46.0) - 1); if (abs(u) < l - r || hypot(abs(u) - (l - r), w2) < r - 0.05) { a.ball(x + u, y + w2, 0.0065, 0.006, 0.0, "#B5653A") } }
        if (own) { var q = [Double](); for i in (span(56)) { let u = 2 * PI * i.toDouble() / 55; q.add(x + l * 0.4 * cos(u * 3 + 0.5 * sin(5 * u)) * (0.75 + 0.25 * sin(7 * u))); q.add(y + r * 0.08 + r * 0.42 * sin(u * 4 + 0.4 * cos(3 * u))) }; a.cord(q, 0.0062, 0.0062, "#1F4E9E"); a.cord(q, 0.003, 0.003, "#7FA9EA") }
    }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let l = v.text("kind") == "ph_lytic"; let i = max(stage(v), 0); let cx = 0.75; let cy = 0.6
        let a = art(p); if (l && i == 4) { for q in ([[0.35, 0.42, 0.28, 0.5, 0.27, 0.65, 0.36, 0.77, 0.55, 0.8], [0.95, 0.8, 1.14, 0.77, 1.23, 0.65, 1.22, 0.5, 1.15, 0.42], [0.6, 0.4, 0.75, 0.38, 0.9, 0.4]]) { a.cord(q, 0.016, 0.012, "#4F7F2A"); a.cord(q, 0.011, 0.008, "#8CC152") }; for j in (span(40)) { a.ball(0.2 + 1.1 * noise(j, 47.0), 0.36 + 0.5 * noise(j, 48.0), 0.0065, 0.006, 0.0, "#B5653A") }; for j in (span(9)) { let t = 2 * PI * j.toDouble() / 9; phage(p, cx + 0.5 * cos(t), cy + 0.05 + 0.27 * sin(t), 0.85, true) }; return }
        if (!l && i == 3) { for s in ([-1.0, 1.0]) { cell(p, cx + s * 0.34, cy, 0.56, 0.36, true); a.cord([cx + s * 0.34 + 0.05, cy - 0.035, cx + s * 0.34 + 0.1, cy, cx + s * 0.34 + 0.06, cy + 0.045], 0.0085, 0.0085, "#D32F2F") }; return }
        cell(p, cx, cy, 1.0, 0.48, !(l && i >= 2)); if (i == 0) { phage(p, cx, cy - 0.27, 1.2, true); phage(p, 0.22, 0.2, 0.9, true); return }
        if (i == 1) { phage(p, cx, cy - 0.27, 1.2, false); a.cord([cx, cy - 0.21, cx + 0.02, cy - 0.17, cx - 0.02, cy - 0.13, cx + 0.04, cy - 0.09, cx + 0.08, cy - 0.11], 0.0065, 0.0065, "#D32F2F"); return }
        if (l) { if (i == 2) { for j in (span(7)) { let x = 0.4 + 0.115 * j.toDouble(); let y = cy - 0.09 + 0.17 * (j % 2).toDouble(); a.cord([x, y, x + 0.03, y - 0.03, x + 0.05, y + 0.01, x + 0.02, y + 0.03, x + 0.045, y + 0.045], 0.0055, 0.0055, "#D32F2F") }; for j in (span(5)) { a.flat(ring(0.46 + 0.14 * j.toDouble(), cy + 0.005, 0.021, 0.021, 30.0, 6), "#9C84DC", 1.0) } } else { for j in (span(6)) { phage(p, 0.42 + 0.33 * (j % 3).toDouble(), cy - 0.01 + 0.165 * (j / 3).toDouble(), 0.85, true) } }; return }
        if (i == 2) { a.cord([cx + 0.1, cy - 0.08, cx + 0.19, cy - 0.03, cx + 0.17, cy + 0.06, cx + 0.08, cy + 0.1], 0.0085, 0.0085, "#D32F2F"); p.txt(cx + 0.3, cy + 0.02, "profaj", 0.045, Sc.RED) } else { a.cord([cx + 0.25, cy - 0.02, cx + 0.29, cy - 0.09, cx + 0.35, cy - 0.02, cx + 0.29, cy + 0.05, cx + 0.25, cy - 0.02], 0.0085, 0.0085, "#D32F2F"); p.vec(cx + 0.14, cy - 0.04, cx + 0.23, cy - 0.04, "", "#455A64"); p.txt(cx, cy + 0.33, "Litik döngü başlar", 0.05, Sc.RED) }
    }
}

/// Soğan zarı hücresi. 
fileprivate func oneCell(_ a: Art, _ x: Double, _ y: Double, _ w: Double, _ h: Double, _ mid: Bool) { var l = [Double](); let c = [-0.5, 0.0, -0.42, -0.5, 0.0, -0.47, 0.42, -0.5, 0.5, 0.0, 0.42, 0.5, 0.0, 0.47, -0.42, 0.5]; for i in (span(8)) { l.add(x + w * c[2 * i]); l.add(y + h * c[2 * i + 1]) }; a.body(l, sel(mid, "#C7DE8B", "#EBD9E6"), h * 0.16, 3, 0.9) }
final class MagnificationModel: SciModel {
    static let shared = MagnificationModel()
    private init() { super.init("sci.bio.magnification", "Mikroskopta büyütme ve ölçme", 1.5, 1.0, "mikroskop, büyütme, oküler, objektif, görüş alanı, hücre boyu, ölçek") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("ok", "Mok", "Oküler büyütmesi", 10.0, 1.0, 25.0, 1.0, "×"), numP("ob", "Mob", "Objektif büyütmesi", 40.0, 1.0, 100.0, 1.0, "×"), numP("FN", "FN", "Oküler alan sayısı", 18.0, 5.0, 30.0, 1.0, "mm"), intP("n", "n", "Çap boyunca sığan hücre", 9.0, 1.0, 40.0)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("M", "Toplam büyütme", unit: "×", solveFor: "ob") { $0["ok"] * $0["ob"] }, Derived("D", "Görüş alanının çapı", unit: "µm", solveFor: "FN") { $0["FN"] / $0["ob"] * 1000 }, Derived("d", "Hücrenin boyu", unit: "µm", solveFor: "FN") { $0["FN"] / $0["ob"] * 1000 / $0["n"] }]
    override func label(_ v: ParamValues) -> [String] { let d = v["FN"] / v["ob"] * 1000; return ["M = Mok·Mob = \(nm(v["ok"] * v["ob"]))×", "D = FN/Mob = \(nm(d, 1)) µm; d = D/n = \(nm(d / v["n"], 1)) µm"] }
    override func steps(_ v: ParamValues) -> [String] { st("M = ok·ob".replace("ok", "Mok").replace("ob", "Mob"), v) }
    override func notes(_ v: ParamValues) -> [String] { (v["ok"] * v["ob"] > 1500 ? ["EMPTY_MAGNIFICATION"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let cx = 0.75; let cy = 0.6; let r = 0.36; let n = v["n"].toInt(); let w = 2 * r / n.toDouble(); p.circle(cx, cy, r).fill("#F1F8E9").wd(2.6).tag("field"); let rows = min(n, 41); let h = w * 0.62
        let up = (r / h).toInt(); for j in (span(2 * up + 1)) { let y = cy + h * (j.toDouble() - up.toDouble()); let off = pick(j % 2 == 0, 0.0, 0.5); let mid = j == up; for i in (span(rows + 1)) { let x = cx - r + w * (i.toDouble() + 0.5 - ( (mid ? 0.0 : off))); let far = hypot(abs(x - cx) + w / 2, abs(y - cy) + h / 2); if (n <= 24 && (far <= r || (mid && i < n))) { let a = art(p); oneCell(a, x, y, w, h, mid); if (n < 16) { a.ball(x - w * (0.1 + 0.18 * noise(i + 40 * j, 49.0)), y + h * 0.2 * (noise(i + 40 * j, 50.0) - 0.5), h * 0.13, h * 0.12, 0.0, "#A77BC9") } } } }
        if (n > 24) { for i in (span(n + 1)) { p.line(cx - r + w * i.toDouble(), cy - 0.02, cx - r + w * i.toDouble(), cy + 0.02).wd(0.7) } }
        p.dim(cx - r, cy, cx + r, cy, ""); p.txt(cx, cy + r + 0.0 - 0.33 + 0.05, "D", 0.06, Sc.RED); p.txt(0.2, 0.5, "FN = \(nm(v["FN"])) mm", 0.045)
    }
}

let SCI_ECOLOGY: [ParamModel] = [
    FoodWebModel.shared, EcoPyramidModel.shared, CycleModel.shared, PredatorPreyModel.shared, PhotoRespModel.shared, PhotoRateModel.shared, LeafModel.shared, TransportModel.shared, GerminationModel.shared, PollinationModel.shared, AntibodyModel.shared, ImmuneResponseModel.shared, BacterialGrowthModel.shared, PhageCycleModel.shared, MagnificationModel.shared,
]
