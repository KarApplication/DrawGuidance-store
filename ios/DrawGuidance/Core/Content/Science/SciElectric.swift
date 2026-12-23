// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciElectric.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F5, F8): devreler, elektrostatik, manyetizma ve indüksiyon.

/// Seri/paralel direnç ağacı. [op] 'v' değer, 's' seri, 'p' paralel. 
final class RNode {
    let op: String; let value: Double; let kids: [RNode]
    init(_ op: String, _ value: Double, _ kids: [RNode]) { self.op = op; self.value = value; self.kids = kids }
    fileprivate func r() -> Double {
        if (op == "v") { return value }
        var sum = 0.0
        for k in (kids) { sum = sum + (op == "s" ? k.r() : 1 / max(k.r(), 1e-9))}
        return (op == "s" ? sum : 1 / sum)
    }
    /// Yan yana sığan sütun ve üst üste sığan satır sayısı. 
    fileprivate func cols() -> Double { if (op == "v") { return 1.0 }; var a = 0.0; for k in (kids) { a = (op == "s" ? a + k.cols() : max(a, k.cols()))}; return a }
    fileprivate func rows() -> Double { if (op == "v") { return 1.0 }; var a = 0.0; for k in (kids) { a = (op == "p" ? a + k.rows() : max(a, k.rows()))}; return a }
}
/// "10 + (20 // 30)" yazımını okur: + seri, // paralel, parantez. Hatalıysa null. 
fileprivate func parseNet(_ s: String) -> RNode? {
    let cs = s.replace("//", "|").replace("‖", "|").replace(",", ".").replace("Ω", "")
    var vals = [[RNode]](); var ops = [[String]]()
    var cur = [RNode](); var op = [String](); var num = ""; var count = 0
    for ch in ("\(cs)#") {
        let c = "\(ch)"
        if ("0123456789.".contains(c)) { num = num + c; continue }
        if (c == " " && num == "") { continue }
        if (num != "") { let q = num.toDoubleOrNull(); let x = q ?? 0.0; if (x <= 0 || cur.count != op.count) { return nil }; cur.add(RNode("v", x, [])); num = ""; count = count + 1 }
        if (c == " ") { continue }
        if (c == "+" || c == "|") { if (cur.count != op.count + 1) { return nil }; op.add(c) }
        else if (c == "(") { if (cur.count != op.count) { return nil }; vals.add(cur); ops.add(op); cur = [RNode](); op = [String]() }
        else if (c == ")" || c == "#") {
            if (cur.count != op.count + 1) { return nil }
            let node = joinNet(cur, op)
            if (c == "#") { return (vals.count == 0 && count <= 9 ? node : nil)}
            if (vals.count == 0) { return nil }
            cur = [RNode](); for k in (vals[vals.count - 1]) { cur.add(k) }; cur.add(node); op = [String](); for k in (ops[ops.count - 1]) { op.add(k) }
            vals.dropLast1(); ops.dropLast1()
        } else { return nil }
    }
    return nil
}
fileprivate func joinNet(_ cur: [RNode], _ op: [String]) -> RNode {
    // paralel önceliklidir
    var terms = [RNode](); var group = [RNode](); group.add(cur[0])
    for i in (span(op.count)) { if (op[i] == "|") { group.add(cur[i + 1]) } else { terms.add(packNet("p", group)); group = [RNode](); group.add(cur[i + 1]) } }
    terms.add(packNet("p", group))
    return packNet("s", terms)
}
fileprivate func packNet(_ op: String, _ k: [RNode]) -> RNode {
    if (k.count == 1) { return k[0] }
    var flat = [RNode](); for x in (k) { if (x.op == op) { for y in (x.kids) { flat.add(y) } } else { flat.add(x) } }
    return RNode(op, 0.0, flat)
}
final class ResistorNetModel: SciModel {
    static let shared = ResistorNetModel()
    private init() { super.init("sci.phys.resistor_net", "Direnç devresi kurucu", 1.8, 1.1, "devre, direnç, seri, paralel, eşdeğer direnç, akım, gerilim, ohm, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [txtP("net", "Dirençler (+ seri, // paralel)", "4 + (6 // 12)"), numP("V", "V", "Pilin gerilimi", 12.0, 0.0, 1000.0, 1.0, "V")]
    fileprivate func net(_ v: ParamValues) -> RNode { parseNet(v.text("net")) ?? RNode("v", 1.0, []) }
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("R", "Eşdeğer direnç", unit: "Ω", solveFor: "V") { netR($0) }, Derived("I", "Toplam akım", unit: "A", solveFor: "V") { $0["V"] / netR($0) }, Derived("P", "Güç", unit: "W", solveFor: "V") { $0["V"] * $0["V"] / netR($0) }]
    override func label(_ v: ParamValues) -> [String] { ["I = V/R", "R = \(nm(netR(v))) Ω; I = \(nm(v["V"] / netR(v))) A; P = \(nm(v["V"] * v["V"] / netR(v))) W"] }
    override func notes(_ v: ParamValues) -> [String] { (parseNet(v.text("net")) == nil ? ["NET_SYNTAX"] : []) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v["V"] > 0 ? 2.0 : nil) }
    /// [n] ağını x1..x2 arasında, y ekseni etrafında [h] yüksekliğe çizer; [i] akımı. 
    fileprivate func put(_ p: Pen, _ n: RNode, _ x1: Double, _ x2: Double, _ y: Double, _ h: Double, _ i: Double) {
        if (n.op == "v") {
            let m = (x1 + x2) / 2; let a = min(0.09, (x2 - x1) * 0.4); let z = min(0.035, h * 0.2); var xy = [Double](); xy.add(m - a); xy.add(y)
            for k in (span(6)) { xy.add(m - a + a * 2 * (k.toDouble() + 0.5) / 6); xy.add(y + pick(k % 2 == 0, -z, z)) }
            xy.add(m + a); xy.add(y); p.line(x1, y, m - a, y); p.line(m + a, y, x2, y); p.poly(xy).wd(1.2).tag("resistor")
            p.txt(m, y - z - 0.03, "\(nm(n.value)) Ω", 0.036); p.txt(m, y + z + 0.03, "\(nm(i)) A; \(nm(i * n.value)) V", 0.032, Sc.BLUE); return
        }
        if (n.op == "s") { var x = x1; for k in (n.kids) { let w = (x2 - x1) * k.cols() / n.cols(); put(p, k, x, x + w, y, h, i); x = x + w }; return }
        let a = x1 + min(0.05, (x2 - x1) * 0.08); let b = x2 - min(0.05, (x2 - x1) * 0.08); var t = y - h / 2; let r = n.r(); var y0 = y; var y1 = y
        for k in (n.kids) { let q = h * k.rows() / n.rows(); let yy = t + q / 2; put(p, k, a, b, yy, q, i * r / k.r()); y0 = min(y0, yy); y1 = max(y1, yy); t = t + q }
        p.line(a, y0, a, y1); p.line(b, y0, b, y1); p.line(x1, y, a, y); p.line(b, y, x2, y); p.dot(a, y, 0.01); p.dot(b, y, 0.01)
    }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = net(v); let y = 0.5; let b = 0.96; let i = v["V"] / n.r()
        p.line(0.15, y, 0.25, y); p.line(1.6, y, 1.7, y); p.line(1.7, y, 1.7, b); p.line(0.15, b, 1.7, b); p.cellV(0.15, y, b, "V"); put(p, n, 0.25, 1.6, y, 0.68, i)
        p.vec(0.6, b, 0.45, b, "", Sc.RED); p.txt(0.52, b - 0.055, "I", 0.05, Sc.RED)
        if (v.time != nil) { for k in (span(8)) { p.dot(0.3 + 1.35 * md(1 - (k.toDouble() + md(tm(v), 2.0) / 2) / 8, 1.0), b, 0.012, Sc.BLUE).tag("charge") } }
    }
}
fileprivate func netR(_ v: ParamValues) -> Double { (parseNet(v.text("net")) ?? RNode("v", 1.0, [])).r() }

final class KirchhoffModel: SciModel {
    static let shared = KirchhoffModel()
    private init() { super.init("sci.phys.kirchhoff", "Kirchhoff kuralları (iki halkalı devre)", 1.6, 1.1, "kirchhoff, halka, düğüm, akım, gerilim, devre, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("E1", "ε₁", "1. pilin gerilimi", 12.0, -100.0, 100.0, 1.0, "V"), numP("E2", "ε₂", "2. pilin gerilimi", 6.0, -100.0, 100.0, 1.0, "V"), numP("R1", "R₁", "1. direnç", 2.0, 0.1, 1000.0, 1.0, "Ω"), numP("R2", "R₂", "2. direnç", 3.0, 0.1, 1000.0, 1.0, "Ω"), numP("R3", "R₃", "Orta koldaki direnç", 6.0, 0.1, 1000.0, 1.0, "Ω")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("I₁", "1. koldaki akım", unit: "A", solveFor: "E1") { ($0["E1"] - kirU($0)) / $0["R1"] }, Derived("I₂", "2. koldaki akım", unit: "A", solveFor: "E2") { ($0["E2"] - kirU($0)) / $0["R2"] }, Derived("I₃", "Orta koldaki akım", unit: "A", solveFor: "R3") { kirU($0) / $0["R3"] }]
    override func label(_ v: ParamValues) -> [String] { ["I₁ + I₂ = I₃;  ε₁ = I₁·R₁ + I₃·R₃;  ε₂ = I₂·R₂ + I₃·R₃", "I₁ = \(nm((v["E1"] - kirU(v)) / v["R1"])) A; I₂ = \(nm((v["E2"] - kirU(v)) / v["R2"])) A; I₃ = \(nm(kirU(v) / v["R3"])) A"] }
    override var labelSize: Float { 0.048 }
    fileprivate func flow(_ p: Pen, _ x: Double, _ y: Double, _ i: Double, _ up: Bool, _ s: String) { let d = pick(i >= 0, 1.0, -1.0); if (up) { p.vec(x, y + 0.06 * d, x, y - 0.06 * d, "", Sc.RED) } else { p.vec(x - 0.06 * d, y, x + 0.06 * d, y, "", Sc.RED) }; p.txt(x + pick(up, 0.07, 0.0), y - pick(up, 0.0, 0.05), s, 0.048, Sc.RED) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let u = kirU(v); let t = 0.36; let b = 0.96
        p.cellV(0.2, t, b, "ε₁"); p.cellV(1.4, t, b, "ε₂"); p.resistor(0.2, 0.8, t, "R₁"); p.resistor(0.8, 1.4, t, "R₂"); p.resistorV(0.8, t, b, "R₃"); p.line(0.2, b, 1.4, b); p.dot(0.8, t); p.dot(0.8, b)
        flow(p, 0.32, t + 0.07, (v["E1"] - u) / v["R1"], false, "I₁"); flow(p, 1.28, t + 0.07, -(v["E2"] - u) / v["R2"], false, "I₂"); flow(p, 0.72, 0.84, -u / v["R3"], true, "")
        p.txt(0.65, 0.84, "I₃", 0.048, Sc.RED); p.arc(0.5, 0.68, 0.09, 0.09, -200.0, 260.0).dashed().wd(0.8); p.arc(1.13, 0.68, 0.09, 0.09, -200.0, 260.0).dashed().wd(0.8); p.txt(0.5, 0.68, "1", 0.05); p.txt(1.13, 0.68, "2", 0.05)
    }
}
fileprivate func kirU(_ v: ParamValues) -> Double { (v["E1"] / v["R1"] + v["E2"] / v["R2"]) / (1 / v["R1"] + 1 / v["R2"] + 1 / v["R3"]) }

fileprivate func batE(_ v: ParamValues) -> Double { v["e"] * pick(v.text("kind") == "parallel", 1.0, v["n"]) }
fileprivate func batR(_ v: ParamValues) -> Double { pick(v.text("kind") == "parallel", v["r"] / v["n"], v["r"] * v["n"]) }
final class CellsModel: SciModel {
    static let shared = CellsModel()
    private init() { super.init("sci.phys.cells", "İç dirençli piller", 1.6, 1.0, "emk, iç direnç, uç gerilimi, seri pil, paralel pil, devre, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Bağlama", ["series", "parallel"]), numP("e", "ε", "Bir pilin elektromotor kuvveti", 1.5, 0.1, 100.0, 0.5, "V"), numP("r", "r", "Bir pilin iç direnci", 0.5, 0.0, 100.0, 0.1, "Ω"), intP("n", "n", "Pil sayısı", 3.0, 1.0, 4.0), numP("R", "R", "Dış direnç", 3.0, 0.1, 1000.0, 0.5, "Ω")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("I", "Akım", unit: "A", solveFor: "R") { batE($0) / ($0["R"] + batR($0)) }, Derived("U", "Uç gerilimi", unit: "V", solveFor: "R") { batE($0) * $0["R"] / ($0["R"] + batR($0)) }]
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("kind") == "parallel", "I = ε/(R + r/n);  U = I·R", "I = n·ε/(R + n·r);  U = I·R"), "I = \(nm(batE(v) / (v["R"] + batR(v)), 3)) A; U = \(nm(batE(v) * v["R"] / (v["R"] + batR(v)), 3)) V"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let n = v["n"].toInt(); let b = 0.92; let t = 0.34; p.resistor(pick(v.text("kind") == "parallel", 0.3 + 0.26 * (n - 1).toDouble(), 0.3), 1.4, b, "R"); let d = pick(v.text("kind") == "parallel", -0.06, 0.06); p.vec(1.24 - d, b, 1.24 + d, b, "", Sc.RED); p.txt(1.24, b - 0.06, "I", 0.05, Sc.RED)
        if (v.text("kind") == "parallel") {
            for i in (span(n)) { let x = 0.3 + 0.26 * i.toDouble(); p.cellV(x, t, b, sel(i == 0, "ε, r", "")) }
            p.line(0.3, t, 1.4, t); p.line(1.4, t, 1.4, b); p.line(0.3, b, 0.3 + 0.26 * (n - 1).toDouble(), b)
        } else {
            let s = (b - 0.12 - t) / 2; p.line(0.3, t, 0.3, b); p.line(1.4, t, 1.4, b)
            for i in (span(n)) { let x = 0.3 + 1.1 * (i.toDouble() + 0.5) / n.toDouble(); p.line(x - 0.02, t - 0.07, x - 0.02, t + 0.07).wd(1.3); p.line(x + 0.02, t - 0.035, x + 0.02, t + 0.035).wd(2.6); p.line(x - 1.1 / n.toDouble() / 2, t, x - 0.02, t); p.line(x + 0.02, t, x + 1.1 / n.toDouble() / 2, t); p.txt(x, t + 0.11, "ε, r", 0.042); p.txt(x - 0.06, t - 0.07, "+", 0.042) }
            p.dim(0.3, t + 0.17 + s * 0, 1.4, t + 0.17, ""); p.txt(0.85, t + 0.22, "U", 0.05)
        }
    }
}

final class WheatstoneModel: SciModel {
    static let shared = WheatstoneModel()
    private init() { super.init("sci.phys.wheatstone", "Gerilim bölücü ve Wheatstone köprüsü", 1.4, 1.1, "wheatstone, köprü, gerilim bölücü, potansiyometre, denge, direnç, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Devre", ["ckt_bridge", "ckt_divider"]), numP("V", "V", "Pilin gerilimi", 12.0, 0.0, 1000.0, 1.0, "V"), numP("R1", "R₁", "1. direnç", 10.0, 0.1, 100000.0, 5.0, "Ω"), numP("R2", "R₂", "2. direnç", 20.0, 0.1, 100000.0, 5.0, "Ω"), numP("R3", "R₃", "3. direnç", 15.0, 0.1, 100000.0, 5.0, "Ω"), numP("R4", "R₄", "4. direnç", 30.0, 0.1, 100000.0, 5.0, "Ω")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { v.text("kind") == "ckt_bridge" || (d.key != "R3" && d.key != "R4") }
    fileprivate func u(_ v: ParamValues) -> Double { v["V"] * (v["R2"] / (v["R1"] + v["R2"]) - v["R4"] / (v["R3"] + v["R4"])) }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "ckt_divider" ? ["U = V·R₂/(R₁ + R₂)", "U = \(nm(v["V"] * v["R2"] / (v["R1"] + v["R2"]))) V"] : ["R₁·R₄ = R₂·R₃", "Uab = \(nm(u(v), 3)) V;  Uab = 0: R₄ = \(nm(v["R2"] * v["R3"] / v["R1"])) Ω"]) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        if (v.text("kind") == "ckt_divider") {
            p.cellV(0.25, 0.3, 1.0, "V"); p.line(0.25, 0.3, 0.75, 0.3); p.line(0.25, 1.0, 1.15, 1.0); p.resistorV(0.75, 0.3, 0.65, "R₁"); p.resistorV(0.75, 0.65, 1.0, "R₂"); p.dot(0.75, 0.65); p.line(0.75, 0.65, 1.15, 0.65); p.line(1.15, 0.65, 1.15, 0.76); p.line(1.15, 0.89, 1.15, 1.0); p.meter(1.15, 0.825, "V"); p.txt(1.28, 0.825, "U")
        } else {
            let l = 0.32; let r = 1.08; let c = 0.7; let t = 0.28; let b = 0.84; let m = 0.56
            for i in (span(4)) {
                let x1 = pick(i == 0 || i == 2, l, c); let y1 = pick(i == 0 || i == 2, m, pick(i == 1, t, b)); let x2 = pick(i == 0 || i == 2, c, r); let y2 = pick(i == 0, t, pick(i == 2, b, m)); let dx = x2 - x1; let dy = y2 - y1; let q = hypot(dx, dy); var xy = [Double]()
                xy.add(x1); xy.add(y1); for k in (span(6)) { let f = 0.33 + 0.34 * (k.toDouble() + 0.5) / 6; let z = pick(k % 2 == 0, 0.03, -0.03); xy.add(x1 + dx * f - dy / q * z); xy.add(y1 + dy * f + dx / q * z) }; xy.add(x2); xy.add(y2)
                p.poly(xy).wd(1.2); let s = pick(i < 2, -1.0, 1.0); p.txt((x1 + x2) / 2 + pick(i == 0 || i == 2, -0.09, 0.09), (y1 + y2) / 2 + 0.07 * s, ["R₁", "R₂", "R₃", "R₄"][i], 0.048)
            }
            p.line(c, t, c, m - 0.06); p.line(c, m + 0.06, c, b); p.meter(c, m, "G"); let a = rd(-90 + sc(u(v) / max(v["V"], 0.1) * 200, -60.0, 60.0)); p.vec(c, m + 0.045, c + 0.085 * cos(a), m + 0.045 + 0.085 * sin(a), "", Sc.RED)
            p.line(l, m, 0.18, m); p.line(0.18, m, 0.18, 1.0); p.line(r, m, 1.22, m); p.line(1.22, m, 1.22, 1.0); p.line(0.18, 1.0, 0.67, 1.0); p.line(0.73, 1.0, 1.22, 1.0); p.line(0.67, 0.93, 0.67, 1.07).wd(1.3); p.line(0.73, 0.965, 0.73, 1.035).wd(2.6); p.txt(0.6, 0.94, "V", 0.048)
            p.dot(c, t); p.dot(c, b); p.txt(c + 0.05, t - 0.03, "a", 0.045); p.txt(c + 0.05, b + 0.04, "b", 0.045)
        }
    }
}

fileprivate func capC(_ v: ParamValues) -> Double { pick(v.text("kind") == "parallel", v["C1"] + v["C2"], v["C1"] * v["C2"] / (v["C1"] + v["C2"])) }
final class CapacitorsModel: SciModel {
    static let shared = CapacitorsModel()
    private init() { super.init("sci.phys.capacitors", "Kondansatörlerin bağlanması", 1.4, 1.0, "kondansatör, sığa, yük, enerji, seri, paralel, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Bağlama", ["series", "parallel"]), numP("C1", "C₁", "1. kondansatörün sığası", 4.0, 0.01, 10000.0, 1.0, "µF"), numP("C2", "C₂", "2. kondansatörün sığası", 12.0, 0.01, 10000.0, 1.0, "µF"), numP("V", "V", "Pilin gerilimi", 12.0, 0.0, 10000.0, 1.0, "V")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("C", "Eşdeğer sığa", unit: "µF", solveFor: "C1") { capC($0) }, Derived("Q", "Toplam yük", unit: "µC", solveFor: "V") { capC($0) * $0["V"] }, Derived("E", "Depolanan enerji", unit: "µJ", solveFor: "V") { capC($0) * $0["V"] * $0["V"] / 2 }]
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("kind") == "parallel", "C = C₁ + C₂;  Q = C·V;  E = C·V²/2", "1/C = 1/C₁ + 1/C₂;  Q = C·V;  E = C·V²/2"), "C = \(nm(capC(v))) µF; Q = \(nm(capC(v) * v["V"], 1)) µC; E = \(nm(capC(v) * v["V"] * v["V"] / 2, 1)) µJ"] }
    override var labelSize: Float { 0.05 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = 0.3; let b = 0.92; p.cellV(0.25, t, b, "V"); p.line(0.25, t, 0.75, t); p.line(0.25, b, 0.75, b); let s = v.text("kind") != "parallel"; let q = capC(v) * v["V"]
        if (s) { p.capV(0.75, t, 0.61, "C₁ = \(nm(v["C1"])) µF"); p.capV(0.75, 0.61, b, "C₂ = \(nm(v["C2"])) µF"); p.txtL(0.84, 0.53, "V₁ = \(nm(q / v["C1"])) V", 0.042, Sc.BLUE); p.txtL(0.84, 0.845, "V₂ = \(nm(q / v["C2"])) V", 0.042, Sc.BLUE) }
        else { p.capV(0.62, t, b, "C₁"); p.capV(1.05, t, b, "C₂"); p.line(0.62, t, 1.05, t); p.line(0.62, b, 1.05, b); p.txt(0.72, 0.79, "\(nm(v["C1"] * v["V"], 1)) µC", 0.042, Sc.BLUE); p.txt(1.18, 0.79, "\(nm(v["C2"] * v["V"], 1)) µC", 0.042, Sc.BLUE) }
    }
}

final class PlatesModel: SciModel {
    static let shared = PlatesModel()
    private init() { super.init("sci.phys.plates", "Paralel levhalar ve elektrik alan", 1.4, 1.0, "paralel levha, kondansatör, elektrik alan, gerilim, sığa, dielektrik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("V", "V", "Gerilim", 100.0, 1.0, 100000.0, 10.0, "V"), numP("d", "d", "Levhalar arası uzaklık", 2.0, 0.1, 50.0, 0.5, "mm"), numP("S", "S", "Levha alanı", 100.0, 1.0, 10000.0, 10.0, "cm²"), numP("er", "εr", "Dielektrik katsayısı", 1.0, 1.0, 100.0, 0.5)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("E", "Elektrik alan", unit: "V/m", solveFor: "V") { $0["V"] / $0["d"] * 1000 }, Derived("C", "Sığa", unit: "pF", solveFor: "S") { 0.8854 * $0["er"] * $0["S"] / $0["d"] }]
    override func label(_ v: ParamValues) -> [String] { ["E = V/d;  C = ε₀·εr·S/d", "E = \(big(v["V"] / v["d"] * 1000)) V/m; C = \(nm(0.8854 * v["er"] * v["S"] / v["d"])) pF"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 3.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let g = 0.16 + 0.24 * sc(v["d"] / 10, 0.0, 1.0); let w = 0.25 + 0.2 * sc(sqrt(v["S"]) / 40, 0.0, 1.0); let y = 0.58; let x = 0.62; let t = y - g / 2; let b = y + g / 2
        if (v["er"] > 1) { p.rect(x - w, t, 2 * w, g).fill("#E1BEE7").noStroke().op(0.7).tag("dielectric"); p.txt(x + w + 0.07, y, "εr", 0.05) }
        p.rect(x - w, t - 0.035, 2 * w, 0.035).fill("#EF9A9A").wd(1.2); p.rect(x - w, b, 2 * w, 0.035).fill("#90CAF9").wd(1.2)
        let n = sc(rnd(4 + 3 * ln(v["V"] / v["d"]) / 2.3), 3.0, 12.0).toInt()
        for i in (span(n)) { let q = x - w + 2 * w * (i.toDouble() + 0.5) / n.toDouble(); p.vec(q, t, q, b, "", Sc.ORANGE); p.txt(q, t - 0.018, "+", 0.036); p.txt(q, b + 0.018, "−", 0.036) }
        p.dim(x - w - 0.1, t, x - w - 0.1, b, ""); p.txt(x - w - 0.16, y, "d"); p.txt(x + 0.02, b + 0.12, "E", 0.055, Sc.ORANGE)
        if (v.time != nil) { let q = md(tm(v), 3.0) / 3; p.circle(x + 0.02, b - 0.03 - (g - 0.06) * q * q, 0.02).fill(Sc.BLUE).wd(0.8).tag("electron") }
    }
}

final class RcModel: SciModel {
    static let shared = RcModel()
    private init() { super.init("sci.phys.rc", "RC devresi: dolma ve boşalma", 1.7, 1.0, "rc devresi, kondansatör, dolma, boşalma, zaman sabiti, grafik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Durum", ["rc_charge", "rc_discharge"]), numP("V", "V", "Gerilim", 10.0, 0.1, 1000.0, 1.0, "V"), numP("R", "R", "Direnç", 10.0, 0.001, 10000.0, 1.0, "kΩ"), numP("C", "C", "Sığa", 100.0, 0.001, 100000.0, 10.0, "µF")]
    fileprivate func tau(_ v: ParamValues) -> Double { v["R"] * v["C"] / 1000 }
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("τ", "Zaman sabiti", unit: "s", solveFor: "R") { $0["R"] * $0["C"] / 1000 }, Derived("I₀", "Baştaki akım", unit: "mA", solveFor: "V") { $0["V"] / $0["R"] }]
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("kind") == "rc_discharge", "Vc = V·e^(−t/τ);  τ = R·C", "Vc = V·(1 − e^(−t/τ));  τ = R·C"), "τ = \(big(tau(v))) s; I₀ = \(nm(v["V"] / v["R"], 3)) mA"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 5 * tau(v) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let dis = v.text("kind") == "rc_discharge"; let t = 0.32; let b = 0.88
        if (dis) { p.line(0.18, t, 0.18, b) } else { p.cellV(0.18, t, b, "V") }
        p.resistor(0.18, 0.62, t, "R"); p.capV(0.62, t, b, "C"); p.line(0.18, b, 0.62, b); p.vec(0.36, b, 0.36 + pick(dis, 0.12, -0.12), b, "", Sc.RED); p.txt(0.4, b - 0.05, "I", 0.045, Sc.RED)
        p.axes(0.95, 0.88, 0.7, 0.6, "t/τ", "V, I"); let now = (v.time == nil ? 5.0 : md(tm(v) / tau(v), 5.0))
        p.graph(0.95, 0.88, 0.64, 0.52, 5.0, 0.0, 1.0, "#CFD8DC") { x in pick(dis, exp(-x), 1 - exp(-x)) }; p.graph(0.95, 0.88, 0.64, 0.52, 5.0, 0.0, 1.0, Sc.BLUE) { x in pick(dis, exp(-min(x, now)), 1 - exp(-min(x, now))) }.tag("vc"); p.graph(0.95, 0.88, 0.64, 0.52, 5.0, 0.0, 1.0, Sc.RED) { x in exp(-x) }.dashed()
        p.line(1.078, 0.88, 1.078, 0.36).dotted().wd(0.7); p.txt(1.078, 0.92, "1", 0.042); let yk = 0.88 - 0.52 * pick(dis, 0.368, 0.632); p.dot(1.078, yk, 0.014); p.txtL(1.1, yk + pick(dis, -0.04, 0.03), sel(dis, "0,37", "0,63"), 0.042)
    }
}

fileprivate func rlcX(_ v: ParamValues) -> Double { 2 * PI * v["f"] * v["L"] / 1000 }
fileprivate func rlcY(_ v: ParamValues) -> Double { 1e6 / (2 * PI * v["f"] * v["C"]) }
fileprivate func rlcZ(_ v: ParamValues) -> Double { hypot(v["R"], rlcX(v) - rlcY(v)) }
fileprivate func rlcI(_ v: ParamValues, _ f: Double) -> Double { v["V"] / hypot(v["R"], 2 * PI * f * v["L"] / 1000 - 1e6 / (2 * PI * f * v["C"])) }
final class RlcModel: SciModel {
    static let shared = RlcModel()
    private init() { super.init("sci.phys.rlc", "RLC devresi ve rezonans", 1.7, 1.0, "rlc, empedans, rezonans, bobin, kondansatör, alternatif akım, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("R", "R", "Direnç", 20.0, 0.1, 10000.0, 5.0, "Ω"), numP("L", "L", "Özindükleme katsayısı", 100.0, 0.01, 10000.0, 10.0, "mH"), numP("C", "C", "Sığa", 50.0, 0.001, 10000.0, 5.0, "µF"), numP("f", "f", "Frekans", 50.0, 1.0, 100000.0, 5.0, "Hz"), numP("V", "V", "Etkin gerilim", 10.0, 0.1, 1000.0, 1.0, "V")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("Z", "Empedans", unit: "Ω", solveFor: "R") { rlcZ($0) }, Derived("I", "Etkin akım", unit: "A", solveFor: "V") { $0["V"] / rlcZ($0) }, Derived("f₀", "Rezonans frekansı", unit: "Hz", solveFor: "C") { 1 / (2 * PI * sqrt($0["L"] / 1000 * $0["C"] * 1e-6)) }]
    override func label(_ v: ParamValues) -> [String] { ["Z = √(R² + (XL − XC)²);  f₀ = 1/(2π√(L·C))", "XL = \(nm(rlcX(v), 1)) Ω; XC = \(nm(rlcY(v), 1)) Ω; Z = \(nm(rlcZ(v), 1)) Ω; I = \(nm(v["V"] / rlcZ(v), 3)) A"] }
    override var labelSize: Float { 0.048 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = 0.34; let b = 0.88; p.resistor(0.18, 0.46, t, "R"); p.coil(0.46, t, 0.74, t, 6, 0.035); p.txt(0.6, t - 0.075, "L", 0.048); p.capV(0.74, t, b, "C"); p.line(0.18, b, 0.74, b); p.line(0.18, t, 0.18, 0.54); p.line(0.18, 0.68, 0.18, b); p.circle(0.18, 0.61, 0.07).fill("#FFFFFF").wd(1.2)
        var xy = [Double](); for i in (span(21)) { let q = i.toDouble() / 20; xy.add(0.135 + 0.09 * q); xy.add(0.61 - 0.03 * sin(2 * PI * q)) }; p.poly(xy).wd(1.0)
        let f0 = 1 / (2 * PI * sqrt(v["L"] / 1000 * v["C"] * 1e-6)); let fm = max(f0 * 2.5, v["f"] * 1.2); let im = v["V"] / v["R"]
        p.axes(1.0, 0.88, 0.66, 0.56, "f", "I"); p.graph(1.0, 0.88, 0.6, 0.5, fm, 0.0, im, Sc.BLUE) { f in rlcI(v, max(f, fm / 1000)) }.tag("curve")
        p.line(1.0 + 0.6 * f0 / fm, 0.88, 1.0 + 0.6 * f0 / fm, 0.38).dashed().wd(0.7); p.txt(1.0 + 0.6 * f0 / fm, 0.925, "f₀", 0.042); p.dot(1.0 + 0.6 * v["f"] / fm, 0.88 - 0.5 * v["V"] / rlcZ(v) / im, 0.018, Sc.RED)
    }
}

final class AcModel: SciModel {
    static let shared = AcModel()
    private init() { super.init("sci.phys.ac", "Alternatif akım ve fazör", 1.8, 1.0, "alternatif akım, sinüs, etkin değer, tepe değeri, faz farkı, fazör, osiloskop, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("Vm", "Vm", "Tepe gerilimi", 311.0, 0.1, 100000.0, 1.0, "V"), numP("Im", "Im", "Tepe akımı", 5.0, 0.01, 10000.0, 0.5, "A"), numP("f", "f", "Frekans", 50.0, 0.1, 100000.0, 1.0, "Hz"), angP("phi", "φ", "Akımın gerilimden geri kalması", 30.0, -90.0, 90.0)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("Ve", "Etkin gerilim", unit: "V", solveFor: "Vm") { $0["Vm"] / sqrt(2.0) }, Derived("Ie", "Etkin akım", unit: "A", solveFor: "Im") { $0["Im"] / sqrt(2.0) }, Derived("T", "Periyot", unit: "ms", solveFor: "f") { 1000 / $0["f"] }, Derived("P", "Ortalama güç", unit: "W", solveFor: "Im") { $0["Vm"] * $0["Im"] / 2 * cos(rd($0["phi"])) }]
    override func label(_ v: ParamValues) -> [String] { ["V = Vm·sin(ωt);  Ve = Vm/√2;  P = Ve·Ie·cosφ", "Ve = \(nm(v["Vm"] / sqrt(2.0), 1)) V; Ie = \(nm(v["Im"] / sqrt(2.0))) A; P = \(nm(v["Vm"] * v["Im"] / 2 * cos(rd(v["phi"])), 1)) W"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = (v.time == nil ? PI / 4 : 2 * PI * md(tm(v), 4.0) / 4); let ph = rd(v["phi"]); let y = 0.6; let x = 0.38; let r = 0.27; let q = 0.19
        p.circle(x, y, r).dotted().wd(0.7); p.line(x - 0.31, y, x + 0.31, y).wd(0.6); p.line(x, y - 0.31, x, y + 0.31).wd(0.6)
        p.vec(x, y, x + r * cos(a), y - r * sin(a), "V", Sc.RED); p.vec(x, y, x + q * cos(a - ph), y - q * sin(a - ph), "I", Sc.BLUE)
        p.rrect(0.84, 0.26, 0.92, 0.68, 0.04).fill("#ECEFF1").wd(1.2); for i in (span(5)) { let g = 0.9 + 0.2 * i.toDouble(); p.line(g, 0.3, g, 0.9).stroke("#B0BEC5").wd(0.5) }; p.line(0.88, y, 1.72, y).stroke("#90A4AE").wd(0.7)
        for s in (span(2)) { var xy = [Double](); for i in (span(121)) { let z = i.toDouble() / 120; xy.add(0.9 + 0.8 * z); xy.add(y - pick(s == 0, r, q) * sin(4 * PI * z - pick(s == 0, 0.0, ph))) }; p.poly(xy).stroke(sel(s == 0, Sc.RED, Sc.BLUE)).wd(1.6).tag("wave:\(s)") }
        let z = a / (4 * PI); p.line(x + r * cos(a), y - r * sin(a), 0.9 + 0.8 * z, y - r * sin(a)).dashed().wd(0.6); p.dot(0.9 + 0.8 * z, y - r * sin(a), 0.016, Sc.RED)
    }
}

final class TransformerModel: SciModel {
    static let shared = TransformerModel()
    private init() { super.init("sci.phys.transformer", "Transformatör", 1.4, 1.0, "transformatör, sarım, gerilim, akım, verim, indüksiyon, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("N1", "N₁", "Birincil sarım sayısı", 1000.0, 1.0, 100000.0, 50.0), numP("N2", "N₂", "İkincil sarım sayısı", 200.0, 1.0, 100000.0, 50.0), numP("V1", "V₁", "Birincil gerilim", 220.0, 0.1, 1000000.0, 10.0, "V"), numP("I2", "I₂", "İkincil akım", 5.0, 0.0, 10000.0, 0.5, "A"), numP("eta", "η", "Verim", 100.0, 1.0, 100.0, 5.0, "%")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("V₂", "İkincil gerilim", unit: "V", solveFor: "N2") { $0["V1"] * $0["N2"] / $0["N1"] }, Derived("I₁", "Birincil akım", unit: "A", solveFor: "I2") { $0["I2"] * $0["N2"] / $0["N1"] / $0["eta"] * 100 }]
    override func label(_ v: ParamValues) -> [String] { ["V₁/V₂ = N₁/N₂;  η·V₁·I₁ = V₂·I₂", "V₂ = \(nm(v["V1"] * v["N2"] / v["N1"])) V; I₁ = \(nm(v["I2"] * v["N2"] / v["N1"] / v["eta"] * 100, 3)) A", sel(v["N2"] > v["N1"], "Yükseltici", sel(v["N2"] < v["N1"], "Alçaltıcı", ""))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        p.rect(0.42, 0.34, 0.56, 0.56).fill(Sc.METAL).wd(1.3); p.rect(0.54, 0.46, 0.32, 0.32).fill("#FFFFFF").wd(1.2)
        let m = max(v["N1"], v["N2"]); let a = sc(rnd(9 * v["N1"] / m), 2.0, 9.0).toInt(); let b = sc(rnd(9 * v["N2"] / m), 2.0, 9.0).toInt()
        for i in (span(a)) { let y = 0.62 + 0.032 * (i.toDouble() - (a - 1).toDouble() / 2); p.line(0.4, y + 0.012, 0.56, y - 0.012).stroke(Sc.RED).wd(2.0).tag("n1") }
        for i in (span(b)) { let y = 0.62 + 0.032 * (i.toDouble() - (b - 1).toDouble() / 2); p.line(0.84, y + 0.012, 1.0, y - 0.012).stroke(Sc.BLUE).wd(2.0).tag("n2") }
        let ya = 0.032 * (a - 1).toDouble() / 2; let yb = 0.032 * (b - 1).toDouble() / 2; p.line(0.4, 0.62 - ya, 0.15, 0.62 - ya); p.line(0.4, 0.632 + ya, 0.15, 0.632 + ya); p.line(1.0, 0.62 - yb, 1.25, 0.62 - yb); p.line(1.0, 0.632 + yb, 1.25, 0.632 + yb)
        p.txt(0.13, 0.55 - ya, "V₁"); p.txt(1.27, 0.55 - yb, "V₂"); p.txt(0.3, 0.7 + ya, "N₁", 0.05); p.txt(1.1, 0.7 + yb, "N₂", 0.05); p.vec(0.6, 0.4, 0.8, 0.4, "", Sc.GREEN); p.vec(0.8, 0.84, 0.6, 0.84, "", Sc.GREEN); p.txt(0.7, 0.62, "Φ", 0.06, Sc.GREEN)
    }
}

final class RectifierModel: SciModel {
    static let shared = RectifierModel()
    private init() { super.init("sci.phys.rectifier", "Diyotla doğrultma", 1.8, 1.0, "diyot, doğrultucu, yarım dalga, tam dalga, köprü, filtre, kondansatör") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Doğrultma", ["rect_half", "rect_full"]), numP("Vm", "Vm", "Tepe gerilimi", 12.0, 1.0, 1000.0, 1.0, "V"), numP("Vd", "Vd", "Diyot gerilim düşümü", 0.7, 0.0, 3.0, 0.1, "V"), numP("k", "RC/T", "Filtre (0 filtresiz)", 0.0, 0.0, 10.0, 0.5)]
    fileprivate func raw(_ v: ParamValues, _ t: Double) -> Double { let s = sin(2 * PI * t); return (v.text("kind") == "rect_full" ? max(v["Vm"] * abs(s) - 2 * v["Vd"], 0.0) : max(v["Vm"] * s - v["Vd"], 0.0))}
    override func label(_ v: ParamValues) -> [String] { let full = v.text("kind") == "rect_full"; let pk = max(v["Vm"] - pick(full, 2.0, 1.0) * v["Vd"], 0.0); return [sel(full, "Vç = |V| − 2Vd", "Vç = V − Vd"), "Vm = \(nm(pk)) V"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let full = v.text("kind") == "rect_full"; let n = 240; var xi = [Double](); var xo = [Double](); var xf = [Double](); var hold = 0.0
        for i in (span(n + 1)) {
            let t = 2 * i.toDouble() / n.toDouble(); let u = raw(v, t); hold = (v["k"] > 0 ? max(u, hold * exp(-2.0 / n.toDouble() / v["k"])) : u); let x = 0.86 + 0.84 * i.toDouble() / n.toDouble()
            xi.add(x); xi.add(0.42 - 0.12 * sin(2 * PI * t)); xo.add(x); xo.add(0.92 - 0.26 * u / v["Vm"]); xf.add(x); xf.add(0.92 - 0.26 * hold / v["Vm"])
        }
        p.vec(0.86, 0.42, 1.76, 0.42); p.poly(xi).stroke(Sc.RED).wd(1.5).tag("in"); p.vec(0.86, 0.92, 1.76, 0.92); if (v["k"] > 0) { p.poly(xo).stroke("#B0BEC5").wd(1.0) }; p.poly(xf).stroke(Sc.BLUE).wd(1.7).tag("out"); p.txt(0.8, 0.42, "V", 0.045); p.txt(0.79, 0.86, "Vç", 0.045)
        // devre
        p.circle(0.12, 0.62, 0.06).fill("#FFFFFF").wd(1.2); p.txt(0.12, 0.62, "~", 0.07)
        if (full) {
            let c = 0.38; let y = 0.62; let r = 0.15; let a = [c - r, y, c, y - r, c, y - r, c + r, y, c - r, y, c, y + r, c, y + r, c + r, y]
            for i in (span(4)) { let x1 = a[i * 4]; let y1 = a[i * 4 + 1]; let x2 = a[i * 4 + 2]; let y2 = a[i * 4 + 3]; p.line(x1, y1, x2, y2); let s = pick(i == 0 || i == 3, 1.0, 1.0); diode(p, (x1 + x2) / 2, (y1 + y2) / 2, (x2 - x1) * s, (y2 - y1) * s) }
            p.poly([0.12, 0.56, 0.12, 0.38, c, 0.38, c, y - r]); p.poly([0.12, 0.68, 0.12, 0.86, c, 0.86, c, y + r]); p.line(c + r, y, 0.66, y); p.line(0.66, y, 0.66, 0.65); p.poly([c - r, y, 0.2, y, 0.2, 0.93, 0.66, 0.93, 0.66, 0.89]); p.rect(0.63, 0.65, 0.06, 0.24).fill("#FFFFFF").wd(1.2); p.txt(0.73, 0.77, "R", 0.042)
        } else {
            p.poly([0.12, 0.56, 0.12, 0.42, 0.6, 0.42, 0.6, 0.52]); diode(p, 0.36, 0.42, 1.0, 0.0); p.poly([0.12, 0.68, 0.12, 0.84, 0.6, 0.84, 0.6, 0.76]); p.rect(0.57, 0.52, 0.06, 0.24).fill("#FFFFFF").wd(1.2); p.txt(0.68, 0.64, "R", 0.045)
            if (v["k"] > 0) { p.capV(0.46, 0.42, 0.84, "") }
        }
    }
    fileprivate func diode(_ p: Pen, _ x: Double, _ y: Double, _ dx: Double, _ dy: Double) { let l = hypot(dx, dy); let u = dx / l * 0.035; let w = dy / l * 0.035; p.poly([x - u - w, y - w + u, x - u + w, y - w - u, x + u, y + w], true).fill("#263238").wd(1.0).tag("diode"); p.line(x + u - w, y + w + u, x + u + w, y + w - u).wd(1.6) }
}

final class TransistorModel: SciModel {
    static let shared = TransistorModel()
    private init() { super.init("sci.phys.transistor", "Transistör: anahtar ve yükselteç", 1.3, 1.1, "transistör, beyz, kollektör, emiter, anahtar, yükselteç, kazanç, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("Ib", "Ib", "Beyz akımı", 0.1, 0.0, 10.0, 0.05, "mA"), numP("b", "β", "Akım kazancı", 100.0, 10.0, 500.0, 10.0), numP("Vcc", "Vcc", "Besleme gerilimi", 12.0, 1.0, 100.0, 1.0, "V"), numP("Rc", "Rc", "Kollektör direnci", 0.5, 0.01, 100.0, 0.1, "kΩ")]
    fileprivate func ic(_ v: ParamValues) -> Double { min(v["b"] * v["Ib"], (v["Vcc"] - 0.2) / v["Rc"]) }
    override func label(_ v: ParamValues) -> [String] { ["Ic = β·Ib;  Vce = Vcc − Ic·Rc", "Ic = \(nm(ic(v))) mA; Vce = \(nm(v["Vcc"] - ic(v) * v["Rc"])) V", sel(v["Ib"] == 0.0, "Kesim (anahtar açık)", sel(v["b"] * v["Ib"] > ic(v) + 1e-9, "Doyum (anahtar kapalı)", "Aktif bölge (yükselteç)"))] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.66; let y = 0.72; let on = ic(v) * v["Rc"] / v["Vcc"]
        p.circle(x, y, 0.13).fill("#FFFFFF").wd(1.2); p.line(x - 0.05, y - 0.08, x - 0.05, y + 0.08).wd(2.6); p.line(x - 0.05, y - 0.03, x + 0.07, y - 0.1).wd(1.3); p.line(x - 0.05, y + 0.03, x + 0.07, y + 0.1).wd(1.3); p.head(x + 0.05, y + 0.088, 0.12, 0.07)
        p.line(0.2, y, x - 0.05, y); p.line(x + 0.07, y - 0.1, x + 0.07, 0.56); p.line(x + 0.07, y + 0.1, x + 0.07, 1.0); p.hatch(x - 0.05, 1.0, x + 0.19, 1.0); p.resistorV(x + 0.07, 0.365, 0.57, "Rc"); p.line(x + 0.07, 0.57, x + 0.07, y - 0.1); p.line(x + 0.07, 0.24, x + 0.07, 0.275); p.txtL(x + 0.1, 0.25, "+Vcc", 0.045)
        p.vec(0.26, y - 0.05, 0.26 + 0.12, y - 0.05, "", Sc.BLUE); p.txt(0.32, y - 0.1, "Ib", 0.045, Sc.BLUE); p.vec(x, 0.4, x, 0.4 + 0.13 * sc(on, 0.0, 1.0), "", Sc.RED); p.txt(x - 0.07, 0.47, "Ic", 0.045, Sc.RED); p.txt(0.2, y + 0.06, "B", 0.05); p.txt(x + 0.15, 0.6, "C", 0.05); p.txt(x + 0.15, 0.88, "E", 0.05)
let lx = x + 0.07; p.circle(lx, 0.32, 0.05 + 0.035 * on).fill("#FFD54F").noStroke().op(0.6 * on).tag("glow"); p.circle(lx, 0.32, 0.045).fill(sel(on > 0.02, "#FFEB3B", "#FFF6C2")).wd(1.2); p.line(lx - 0.032, 0.288, lx + 0.032, 0.352); p.line(lx - 0.032, 0.352, lx + 0.032, 0.288)
    }
}

fileprivate func gateOut(_ k: String, _ a: Bool, _ b: Bool) -> Bool { (k == "gate_and" && a && b) || (k == "gate_or" && (a || b)) || (k == "gate_not" && !a) || (k == "gate_nand" && !(a && b)) || (k == "gate_nor" && !(a || b)) || (k == "gate_xor" && a != b) }
final class LogicGateModel: SciModel {
    static let shared = LogicGateModel()
    private init() { super.init("sci.phys.logic_gate", "Mantık kapıları", 1.6, 1.0, "mantık kapısı, ve, veya, değil, doğruluk tablosu, dijital") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Kapı", ["gate_and", "gate_or", "gate_not", "gate_nand", "gate_nor", "gate_xor"]), togP("a", "A girişi", "bit_a"), togP("b", "B girişi", "bit_b")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "b" || v.text("kind") != "gate_not" }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let a = v.text("a") != ""; let b = v.text("b") != "" && k != "gate_not"; let out = gateOut(k, a, b); let x = 0.36; let y = 0.52; let on = Sc.RED; let off = "#90A4AE"; let one = k == "gate_not"
        p.line(0.14, y - pick(one, 0.0, 0.08), x + 0.06, y - pick(one, 0.0, 0.08)).stroke(sel(a, on, off)).wd(2.0).tag("inA"); p.txt(0.08, y - pick(one, 0.0, 0.08), sel(a, "1", "0"), 0.06); if (!one) { p.line(0.14, y + 0.08, x + 0.06, y + 0.08).stroke(sel(b, on, off)).wd(2.0).tag("inB"); p.txt(0.08, y + 0.08, sel(b, "1", "0"), 0.06) }
        let inv = k == "gate_not" || k == "gate_nand" || k == "gate_nor"; p.line(x + 0.3, y, 0.86, y).stroke(sel(out, on, off)).wd(2.0).tag("out"); p.txt(0.92, y, sel(out, "1", "0"), 0.07, sel(out, on, INK))
        if (one) { p.poly([x, y - 0.13, x + 0.26, y, x, y + 0.13], true).fill(Sc.BLOCK).wd(1.4) }
        else if (k == "gate_and" || k == "gate_nand") { var xy = [Double](); xy.add(x); xy.add(y - 0.15); for i in (span(21)) { let t = rd(-90 + 9 * i.toDouble()); xy.add(x + 0.13 + 0.15 * cos(t)); xy.add(y + 0.15 * sin(t)) }; xy.add(x); xy.add(y + 0.15); p.poly(xy, true).fill(Sc.BLOCK).wd(1.4) }
        else { var xy = [Double](); for i in (span(13)) { let t = i.toDouble() / 12; xy.add(x + 0.28 * t); xy.add(y - 0.15 * (1 - t * t)) }; for i in (span(13)) { let t = 1 - i.toDouble() / 12; xy.add(x + 0.28 * t); xy.add(y + 0.15 * (1 - t * t)) }; for i in (span(9)) { let t = 1 - 2 * (i.toDouble() + 0.5) / 9; xy.add(x + 0.06 * (1 - t * t)); xy.add(y + 0.15 * t) }; p.poly(xy, true).fill(Sc.BLOCK).wd(1.4); if (k == "gate_xor") { p.smooth([x - 0.04, y - 0.15, x + 0.02, y, x - 0.04, y + 0.15]).wd(1.4) } }
        if (inv) { p.circle(x + 0.285 + pick(one, -0.005, 0.015), y, 0.018).fill("#FFFFFF").wd(1.3) }
        p.txt(0.52, 0.28, sel(k == "gate_and", "Q = A·B", sel(k == "gate_or", "Q = A + B", sel(one, "Q = A′", sel(k == "gate_nand", "Q = (A·B)′", sel(k == "gate_nor", "Q = (A + B)′", "Q = A ⊕ B"))))), 0.06)
        // doğruluk tablosu; şimdiki satır boyalı
        let n = pick(one, 2.0, 4.0).toInt(); let tx = 1.06; let h = 0.12
        for r in (span(n)) { let ra = (one ? r == 1 : r >= 2); let rb = !one && r % 2 == 1; let ty = 0.38 + h * r.toDouble(); if (ra == a && rb == b) { p.rect(tx, ty, 0.44, h).fill("#FFF59D").noStroke().tag("row") }; p.txt(tx + 0.07, ty + h / 2, sel(ra, "1", "0"), 0.05); if (!one) { p.txt(tx + 0.21, ty + h / 2, sel(rb, "1", "0"), 0.05) }; p.txt(tx + 0.37, ty + h / 2, sel(gateOut(k, ra, rb), "1", "0"), 0.05, Sc.RED) }
        p.txt(tx + 0.07, 0.32, "A", 0.05); if (!one) { p.txt(tx + 0.21, 0.32, "B", 0.05) }; p.txt(tx + 0.37, 0.32, "Q", 0.05, Sc.RED); p.rect(tx, 0.26, 0.44, 0.12 + h * n.toDouble()).wd(1.2); p.line(tx, 0.38, tx + 0.44, 0.38); p.line(tx + 0.29, 0.26, tx + 0.29, 0.38 + h * n.toDouble())
    }
}
fileprivate let INK: String = "@ink"

final class WireFieldModel: SciModel {
    static let shared = WireFieldModel()
    private init() { super.init("sci.phys.wire_field", "Akımın manyetik alanı", 1.4, 1.0, "manyetik alan, düz tel, halka, selenoid, akım makarası, sağ el kuralı, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "İletkenin biçimi", ["wire_straight", "wire_loop", "wire_coil"]), numP("I", "I", "Akım", 5.0, 0.1, 10000.0, 1.0, "A"), numP("d", "d", "Tele uzaklık", 10.0, 0.1, 1000.0, 1.0, "cm"), numP("r", "r", "Halkanın yarıçapı", 10.0, 0.1, 1000.0, 1.0, "cm"), numP("N", "N", "Sarım sayısı", 200.0, 1.0, 100000.0, 10.0), numP("L", "L", "Makaranın uzunluğu", 20.0, 0.1, 1000.0, 5.0, "cm")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let k = v.text("kind"); return d.key == "kind" || d.key == "I" || (k == "wire_straight" && d.key == "d") || (k == "wire_loop" && (d.key == "r" || d.key == "N")) || (k == "wire_coil" && (d.key == "N" || d.key == "L")) }
    fileprivate func f(_ v: ParamValues) -> Double { let k = v.text("kind"); return pick(k == "wire_straight", 2e-7 * v["I"] / (v["d"] / 100), pick(k == "wire_loop", 2e-7 * PI * v["N"] * v["I"] / (v["r"] / 100), 4e-7 * PI * v["N"] * v["I"] / (v["L"] / 100))) }
    override func label(_ v: ParamValues) -> [String] { let k = v.text("kind"); return [sel(k == "wire_straight", "B = µ₀·I/(2π·d)", sel(k == "wire_loop", "B = µ₀·N·I/(2r)", "B = µ₀·N·I/L")), "B = \(big(f(v))) T"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind")
        if (k == "wire_straight") { for i in (span(4)) { let r = 0.09 + 0.075 * i.toDouble(); p.oval(0.7, 0.6, r * 1.6, r * 0.55).stroke(Sc.BLUE).wd(1.1).tag("field"); p.head(0.7 + r * 0.8, 0.6 + r * 0.476, 1.386, -0.275, Sc.BLUE) }; p.line(0.7, 0.22, 0.7, 0.98).stroke("#6D4C41").wd(3.2); p.vec(0.79, 0.42, 0.79, 0.24, "I", Sc.RED); p.txt(1.24, 0.7, "B", 0.055, Sc.BLUE) }
        else if (k == "wire_loop") { for i in (span(3)) { let r = 0.07 + 0.06 * i.toDouble(); p.circle(0.42, 0.58, r).stroke(Sc.BLUE).wd(1.0).tag("field"); p.circle(0.98, 0.58, r).stroke(Sc.BLUE).wd(1.0); p.head(0.42 + r, 0.57, 0.0, -1.0, Sc.BLUE); p.head(0.98 - r, 0.57, 0.0, -1.0, Sc.BLUE) }; p.vec(0.7, 0.86, 0.7, 0.26, "B", Sc.BLUE); p.oval(0.7, 0.58, 0.28, 0.09).stroke("#6D4C41").wd(3.0); p.vec(0.62, 0.67, 0.78, 0.67, "", Sc.RED); p.txt(0.72, 0.73, "I", 0.05, Sc.RED) }
        else { for i in (span(3)) { let y = 0.6 + 0.07 * (i.toDouble() - 1); p.vec(0.14, y, 1.26, y, "", Sc.BLUE) }; for s in ([-1.0, 1.0]) { p.smooth([1.1, 0.6 + 0.1 * s, 1.22, 0.6 + 0.24 * s, 0.7, 0.6 + 0.33 * s, 0.18, 0.6 + 0.24 * s, 0.3, 0.6 + 0.1 * s]).stroke(Sc.BLUE).wd(1.1).tag("field"); p.head(0.68, 0.6 + 0.33 * s, -1.0, 0.0, Sc.BLUE) }; let n = sc(rnd(4 + 2 * ln(v["N"])), 4.0, 18.0).toInt(); for i in (span(n)) { let x = 0.3 + 0.8 * (i.toDouble() + 0.5) / n.toDouble(); p.oval(x, 0.6, 0.02, 0.16).stroke("#6D4C41").wd(1.8).tag("turn") }; p.txt(1.31, 0.6, "B", 0.055, Sc.BLUE); p.txt(1.18, 0.38, "N", 0.07, Sc.RED); p.txt(0.22, 0.38, "S", 0.07, Sc.BLUE) }
    }
}

final class LorentzModel: SciModel {
    static let shared = LorentzModel()
    private init() { super.init("sci.phys.lorentz", "Manyetik kuvvet", 1.2, 1.0, "manyetik kuvvet, lorentz, yük, tel, sağ el kuralı, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Neye etki ediyor", ["lor_charge", "lor_wire"]), numP("q", "q", "Yük", 1.6, -100.0, 100.0, 0.5, "·10⁻¹⁹ C"), numP("v", "v", "Hız", 2.0, 0.01, 1000.0, 0.5, "·10⁶ m/s"), numP("B", "B", "Manyetik alan", 0.5, 0.001, 100.0, 0.1, "T"), numP("m", "m", "Taneciğin kütlesi", 1.67, 0.0009, 1000.0, 0.1, "·10⁻²⁷ kg"), numP("I", "I", "Akım", 4.0, -1000.0, 1000.0, 1.0, "A"), numP("L", "L", "Telin uzunluğu", 0.3, 0.01, 100.0, 0.1, "m")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let w = v.text("kind") == "lor_wire"; return d.key == "kind" || d.key == "B" || (w && (d.key == "I" || d.key == "L")) || (!w && (d.key == "q" || d.key == "v" || d.key == "m")) }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "lor_wire" ? ["F = B·I·L", "F = \(nm(v["B"] * abs(v["I"]) * v["L"], 4)) N"] : ["F = q·v·B;  r = m·v/(q·B)", "F = \(big(abs(v["q"]) * 1e-19 * v["v"] * 1e6 * v["B"])) N; r = \(big(v["m"] * 1e-27 * v["v"] * 1e6 / (max(abs(v["q"]), 1e-6) * 1e-19 * v["B"]))) m"]) }
    override func motionPeriod(_ v: ParamValues) -> Double? { (v.text("kind") == "lor_wire" || v["q"] == 0.0 ? nil : 4.0) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        // alan sayfaya giriyor (×)
        for i in (span(6)) { for j in (span(4)) { p.txt(0.15 + 0.18 * i.toDouble(), 0.3 + 0.2 * j.toDouble(), "×", 0.05, "#90A4AE") } }
        p.txt(1.14, 0.94, "B", 0.055, "#607D8B")
        if (v.text("kind") == "lor_wire") { let s = pick(v["I"] >= 0, 1.0, -1.0); p.line(0.2, 0.62, 1.0, 0.62).stroke("#6D4C41").wd(3.4); if (v["I"] != 0.0) { p.vec(0.6 - 0.14 * s, 0.7, 0.6 + 0.14 * s, 0.7, "I", Sc.RED); p.vec(0.6, 0.62, 0.6, 0.62 - 0.24 * s, "F", Sc.BLUE) }; p.dim(0.2, 0.84, 1.0, 0.84, "") ; p.txt(0.6, 0.88, "L", 0.05) }
        else { let g = pick(v["q"] > 0, 1.0, -1.0); let r = 0.24; let w = 2 * PI * md(tm(v), 4.0) / 4; if (v["q"] == 0.0) { p.vec(0.6, 0.62, 0.86, 0.62, "v", Sc.RED); p.circle(0.6, 0.62, 0.035).fill("#ECEFF1").wd(1.1) } else { p.circle(0.6, 0.62, r).dashed().wd(0.9); let x = 0.6 + r * sin(w); let y = 0.62 + g * r * cos(w); p.vec(x, y, x + 0.22 * cos(w), y - g * 0.22 * sin(w), "v", Sc.RED); p.vec(x, y, x + (0.6 - x) * 0.7, y + (0.62 - y) * 0.7, "F", Sc.BLUE); p.circle(x, y, 0.035).fill(sel(v["q"] > 0, "#EF9A9A", "#90CAF9")).wd(1.1).tag("q"); p.txt(x, y, sel(v["q"] > 0, "+", "−"), 0.05) } }
    }
}

final class InductionModel: SciModel {
    static let shared = InductionModel()
    private init() { super.init("sci.phys.induction", "Elektromanyetik indüksiyon", 1.6, 1.0, "indüksiyon, faraday, lenz, bobin, mıknatıs, galvanometre, emk, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("N", "N", "Sarım sayısı", 200.0, 1.0, 100000.0, 10.0), numP("dF", "ΔΦ", "Akı değişimi", 5.0, 0.01, 10000.0, 1.0, "mWb"), numP("dt", "Δt", "Süre", 0.2, 0.001, 100.0, 0.1, "s"), numP("x", "x", "Mıknatısın yeri", 0.4, 0.0, 1.0, 0.1)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("ε", "İndüksiyon elektromotor kuvveti", unit: "V", solveFor: "N") { $0["N"] * $0["dF"] / 1000 / $0["dt"] }]
    override func label(_ v: ParamValues) -> [String] { ["ε = −N·ΔΦ/Δt", "|ε| = \(nm(v["N"] * v["dF"] / 1000 / v["dt"], 3)) V"] }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let w = 2 * PI * md(tm(v), 4.0) / 4; let q = (v.time == nil ? v["x"] : (1 - cos(w)) / 2); let sp = (v.time == nil ? 0.7 : sin(w)); let mx = 0.04 + 0.5 * q; let y = 0.46
        p.rect(mx, y - 0.055, 0.2, 0.11).fill(Sc.BLUE).wd(1.2); p.rect(mx + 0.2, y - 0.055, 0.2, 0.11).fill(Sc.RED).wd(1.2).tag("magnet"); p.txt(mx + 0.1, y, "S", 0.06, "#FFFFFF"); p.txt(mx + 0.3, y, "N", 0.06, "#FFFFFF")
        if (abs(sp) > 0.1) { p.vec(mx + 0.2 - 0.08 * sp, y - 0.11, mx + 0.2 + 0.08 * sp, y - 0.11, "v", Sc.GREEN) }
        for i in (span(9)) { p.oval(0.78 + 0.055 * i.toDouble(), y, 0.022, 0.13).stroke("#6D4C41").wd(1.8).tag("turn") }
        p.poly([0.78, y + 0.13, 0.78, 0.82, 0.93, 0.82]); p.poly([1.22, y + 0.13, 1.22, 0.82, 1.07, 0.82]); p.circle(1.0, 0.82, 0.1).fill("#FFFFFF").wd(1.3); let a = rd(-90 + 55 * sp); p.vec(1.0, 0.87, 1.0 + 0.12 * cos(a), 0.87 + 0.12 * sin(a), "", Sc.RED); p.txt(1.0, 0.95, "G", 0.045)
        if (abs(sp) > 0.1) { p.vec(1.3, 0.62 + 0.07 * sp, 1.3, 0.62 - 0.07 * sp, "", Sc.RED); p.txt(1.37, 0.62, "I", 0.05, Sc.RED) }
    }
}

final class GeneratorModel: SciModel {
    static let shared = GeneratorModel()
    private init() { super.init("sci.phys.generator", "Elektrik motoru ve jeneratör", 1.7, 1.0, "jeneratör, motor, dinamo, dönen bobin, alternatif akım, emk, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Aygıt", ["gen_generator", "gen_motor"]), numP("N", "N", "Sarım sayısı", 100.0, 1.0, 10000.0, 10.0), numP("B", "B", "Manyetik alan", 0.2, 0.001, 10.0, 0.1, "T"), numP("S", "S", "Bobinin alanı", 200.0, 0.1, 100000.0, 10.0, "cm²"), numP("f", "f", "Dönme frekansı", 50.0, 0.1, 1000.0, 5.0, "Hz"), numP("I", "I", "Akım", 2.0, 0.01, 1000.0, 0.5, "A")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { let g = v.text("kind") == "gen_generator"; return (d.key != "I" || !g) && (d.key != "f" || g) }
    fileprivate func a(_ v: ParamValues) -> Double { v["N"] * v["B"] * v["S"] / 10000 }
    override func label(_ v: ParamValues) -> [String] { (v.text("kind") == "gen_motor" ? ["τ = N·B·I·S·sinθ", "τm = \(nm(a(v) * v["I"], 4)) N·m"] : ["ε = N·B·S·ω·sin(ωt)", "εm = \(nm(a(v) * 2 * PI * v["f"], 3)) V; εe = \(nm(a(v) * 2 * PI * v["f"] / sqrt(2.0), 3)) V"]) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 4.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let gen = v.text("kind") == "gen_generator"; let th = (v.time == nil ? PI / 3 : 2 * PI * md(tm(v), 4.0) / 4); let x = 0.44; let y = 0.52; let c = cos(th); let s = sin(th)
        p.rect(0.06, y - 0.16, 0.14, 0.32).fill(Sc.RED).wd(1.3); p.rect(0.68, y - 0.16, 0.14, 0.32).fill(Sc.BLUE).wd(1.3); p.txt(0.13, y, "N", 0.07, "#FFFFFF"); p.txt(0.75, y, "S", 0.07, "#FFFFFF")
        for i in (span(3)) { let yy = y + 0.1 * (i.toDouble() - 1); p.vec(0.22, yy, 0.66, yy, "", "#B0BEC5") }
        // bobinin önden görünüşü: iki kenarı (içeri ×, dışarı •)
        p.line(x - 0.15 * s, y - 0.15 * c, x + 0.15 * s, y + 0.15 * c).stroke("#6D4C41").wd(3.0).tag("coil"); for k in ([-1.0, 1.0]) { let cx = x + 0.15 * s * k; let cy = y + 0.15 * c * k; p.circle(cx, cy, 0.028).fill("#FFE0B2").wd(1.2); if (k > 0) { p.dot(cx, cy, 0.009) } else { p.txt(cx, cy, "×", 0.05) }; if (!gen) { p.vec(cx, cy + 0.03 * k, cx, cy + 0.17 * k, "F", Sc.GREEN) } }
        p.arc(x, y, 0.21, 0.21, 200.0, 70.0).stroke(Sc.GREEN).wd(1.2); let e = rd(270.0); p.head(x + 0.21 * cos(e), y + 0.21 * sin(e), 1.0, 0.0, Sc.GREEN)
        p.poly([0.36, y + 0.21, 0.36, 0.88]).wd(1.1); p.poly([0.52, y + 0.21, 0.52, 0.88]).wd(1.1); if (gen) { p.circle(0.44, 0.88, 0.05).fill(sel(abs(s) > 0.3, "#FFEB3B", "#FFF6C2")).wd(1.2); p.line(0.36, 0.88, 0.39, 0.88); p.line(0.49, 0.88, 0.52, 0.88) } else { p.line(0.36, 0.88, 0.42, 0.88); p.line(0.46, 0.88, 0.52, 0.88); p.line(0.42, 0.83, 0.42, 0.93).wd(1.3); p.line(0.46, 0.855, 0.46, 0.905).wd(2.6) }
        var xy = [Double](); for i in (span(81)) { let z = i.toDouble() / 80; xy.add(1.0 + 0.6 * z); xy.add(0.6 - 0.24 * (gen ? sin(2 * PI * z) : abs(sin(2 * PI * z)))) }
        p.vec(1.0, 0.6, 1.66, 0.6); p.vec(1.0, 0.88, 1.0, 0.28); p.poly(xy).stroke(Sc.RED).wd(1.6).tag("wave"); p.txt(1.0, 0.24, sel(gen, "ε", "τ"), 0.05); p.txt(1.66, 0.645, "θ", 0.045); p.dot(1.0 + 0.6 * md(th / (2 * PI), 1.0), 0.6 - 0.24 * (gen ? s : abs(s)), 0.018, Sc.BLUE)
    }
}

/// İki yükün alanının birim yönü. 
fileprivate func eqX(_ a: Double, _ b: Double, _ x: Double, _ y: Double) -> Double { let u = a * (x - 0.52) / pw(hypot(x - 0.52, y - 0.58), 3.0) + b * (x - 1.08) / pw(hypot(x - 1.08, y - 0.58), 3.0); return u / max(hypot(u, eqV(a, b, x, y)), 1e-9) }
fileprivate func eqY(_ a: Double, _ b: Double, _ x: Double, _ y: Double) -> Double { let u = a * (x - 0.52) / pw(hypot(x - 0.52, y - 0.58), 3.0) + b * (x - 1.08) / pw(hypot(x - 1.08, y - 0.58), 3.0); let w = eqV(a, b, x, y); return w / max(hypot(u, w), 1e-9) }
fileprivate func eqV(_ a: Double, _ b: Double, _ x: Double, _ y: Double) -> Double { (y - 0.58) * (a / pw(hypot(x - 0.52, y - 0.58), 3.0) + b / pw(hypot(x - 1.08, y - 0.58), 3.0)) }
final class CoulombModel: SciModel {
    static let shared = CoulombModel()
    private init() { super.init("sci.phys.coulomb", "Coulomb kuvveti ve elektrik alan çizgileri", 1.6, 1.0, "coulomb, elektrik alan, yük, çekme, itme, eş potansiyel, elektrostatik, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("q1", "q₁", "1. yük", 2.0, -10.0, 10.0, 1.0, "µC"), numP("q2", "q₂", "2. yük", -2.0, -10.0, 10.0, 1.0, "µC"), numP("r", "r", "Yükler arası uzaklık", 0.3, 0.01, 100.0, 0.1, "m"), togP("eq", "Eş potansiyel çizgiler", "show_equi")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("F", "Kuvvet", unit: "N", solveFor: "r") { abs(8.988e-3 * $0["q1"] * $0["q2"]) / ($0["r"] * $0["r"]) }]
    override func label(_ v: ParamValues) -> [String] { ["F = k·q₁·q₂/r²", "F = \(big(abs(8.988e-3 * v["q1"] * v["q2"]) / (v["r"] * v["r"]))) N"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = v["q1"]; let b = v["q2"]; let y = 0.58; let m = max(max(abs(a), abs(b)), 0.1)
        for s in (span(2)) {
            let q = pick(s == 0, a, b); let x0 = pick(s == 0, 0.52, 1.08); if (q == 0.0) { continue }
            // çizgiler güçlü yükten başlar; zıt işaretli zayıf yükten yalnız kendi payı kadar
            let n = rnd(16 * abs(q) / m).toInt(); if (a * b < 0 && abs(q) < m) { continue }; if (a * b < 0 && abs(a) == abs(b) && s == 1) { continue }
            for i in (span(n)) {
                let t = 2 * PI * (i.toDouble() + 0.5) / n.toDouble(); var x = x0 + 0.035 * cos(t); var yy = y + 0.035 * sin(t); let d = pick(q > 0, 1.0, -1.0); var xy = [Double](); xy.add(x); xy.add(yy)
                for k in (span(260)) {
                    let r1 = pw(hypot(x - 0.52, yy - y), 3.0); let r2 = pw(hypot(x - 1.08, yy - y), 3.0); let ex = a * (x - 0.52) / r1 + b * (x - 1.08) / r2; let ey = a * (yy - y) / r1 + b * (yy - y) / r2; let e = hypot(ex, ey)
                    if (e < 1e-6) { break }
                    x = x + d * ex / e * 0.01; yy = yy + d * ey / e * 0.01; if (x < 0.03 || x > 1.57 || yy < 0.2 || yy > 0.97) { break }
                    xy.add(x); xy.add(yy); if (hypot(x - 0.52, yy - y) < 0.03 || hypot(x - 1.08, yy - y) < 0.03) { break }
                }
                p.poly(xy).stroke("#607D8B").wd(0.9).tag("field"); let h = xy.count / 4 * 2; if (h >= 2 && xy.count > 12) { p.head(xy[h], xy[h + 1], (xy[h] - xy[h - 2]) * d, (xy[h + 1] - xy[h - 1]) * d, "#607D8B") }
            }
        }
        if (v.text("eq") != "") { for s in (span(2)) { let q = pick(s == 0, a, b); let x0 = pick(s == 0, 0.52, 1.08); if (q != 0.0) { for k in (span(3)) { equi(p, a, b, x0, 0.07 + 0.05 * k.toDouble()) } } } }
        if (a * b != 0.0) { let d = pick(a * b < 0, 1.0, -1.0) * 0.17; p.vec(0.52, y, 0.52 + d, y, "", Sc.RED); p.vec(1.08, y, 1.08 - d, y, "", Sc.RED) }
        for s in (span(2)) { let q = pick(s == 0, a, b); p.circle(pick(s == 0, 0.52, 1.08), y, 0.04).fill(sel(q > 0, "#EF9A9A", sel(q < 0, "#90CAF9", "#ECEFF1"))).wd(1.2).tag("charge:\(s)"); if (q != 0.0) { p.txt(pick(s == 0, 0.52, 1.08), y, sel(q > 0, "+", "−"), 0.06) } }
        p.dim(0.52, 0.94, 1.08, 0.94, ""); p.txt(0.8, 0.9, "r", 0.05)
    }
    /// (x0 + r0, y) noktasından geçen eş potansiyel eğri: alana dik izlenir. 
    fileprivate func equi(_ p: Pen, _ a: Double, _ b: Double, _ x0: Double, _ r0: Double) {
        var x = x0; var yy = 0.58 - r0; var xy = [Double](); xy.add(x); xy.add(yy); let x1 = x; let y1 = yy
        for k in (span(1400)) {
            // orta nokta yöntemi: düz adımda eğri dışa açılıp kapanmıyor
            let mx = x - eqY(a, b, x, yy) * 0.003; let my = yy + eqX(a, b, x, yy) * 0.003; x = x - eqY(a, b, mx, my) * 0.006; yy = yy + eqX(a, b, mx, my) * 0.006
            if (x < 0.03 || x > 1.57 || yy < 0.2 || yy > 0.97) { break }
            xy.add(x); xy.add(yy); if (k > 10 && hypot(x - x1, yy - y1) < 0.006) { break }
        }
        p.poly(xy).stroke(Sc.GREEN).dashed().wd(1.0).tag("equi")
    }
}

final class ElectroscopeModel: SciModel {
    static let shared = ElectroscopeModel()
    private init() { super.init("sci.phys.electroscope", "Elektroskop ve topraklama", 1.1, 1.1, "elektroskop, yük, etki ile elektriklenme, dokunma, topraklama, elektrostatik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("kind", "Elektriklenme", ["es_induce", "es_touch", "es_ground"]), optP("sign", "Çubuğun yükü", ["rod_negative", "rod_positive"]), numP("d", "d", "Çubuğun uzaklığı", 5.0, 1.0, 20.0, 1.0, "cm")]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "d" || v.text("kind") != "es_touch" }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let k = v.text("kind"); let s = sel(v.text("sign") == "rod_positive", "+", "−"); let o = sel(s == "+", "−", "+"); let touch = k == "es_touch"; let near = pick(touch, 1.0, 1 - (v["d"] - 1) / 25); let ang = pick(k == "es_ground", 0.0, 38 * near); let x = 0.42
        p.rrect(x - 0.22, 0.52, 0.44, 0.5, 0.05).fill("#F5FBFF").wd(1.4); p.rect(x - 0.04, 0.48, 0.08, 0.07).fill("#8D6E63").wd(1.1); p.line(x, 0.3, x, 0.7).wd(2.6); p.circle(x, 0.28, 0.06).fill(Sc.METAL).wd(1.3)
        for d in ([-1.0, 1.0]) { let a = rd(ang); p.line(x, 0.7, x + d * 0.2 * sin(a), 0.7 + 0.2 * cos(a)).stroke("#F9A825").wd(3.0).tag("leaf"); if (ang > 5) { p.txt(x + d * (0.2 * sin(a) + 0.045), 0.7 + 0.17 * cos(a), s, 0.05) } }
        let rx = pick(touch, x + 0.06, x + 0.06 + 0.006 * v["d"] + 0.02); p.poly([rx, 0.26, rx + 0.42, 0.1, rx + 0.45, 0.16, rx + 0.02, 0.32], true).fill(sel(s == "+", "#EF9A9A", "#90CAF9")).wd(1.2).tag("rod"); for i in (span(4)) { p.txt(rx + 0.07 + 0.1 * i.toDouble(), 0.255 - 0.038 * i.toDouble(), s, 0.045) }
        if (touch) { p.txt(x, 0.28, s, 0.06) } else { p.txt(x + 0.02, 0.25, o, 0.05); p.txt(x + 0.02, 0.31, o, 0.05) }
        if (k == "es_ground") { p.poly([x - 0.06, 0.28, 0.12, 0.28, 0.12, 0.42]).wd(1.2); for i in (span(3)) { let w = 0.06 - 0.018 * i.toDouble(); p.line(0.12 - w, 0.42 + 0.025 * i.toDouble(), 0.12 + w, 0.42 + 0.025 * i.toDouble()).wd(1.3) }; let e = pick(s == "−", 0.06, -0.06); p.vec(0.24 + e, 0.23, 0.24 - e, 0.23, "", Sc.RED); p.txt(0.24, 0.18, "e⁻", 0.05, Sc.RED) }
    }
}

final class FaradayCageModel: SciModel {
    static let shared = FaradayCageModel()
    private init() { super.init("sci.phys.faraday_cage", "Faraday kafesi", 1.4, 0.9, "faraday kafesi, elektrik alan, iletken, elektrostatik") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [togP("cage", "Kafes", "cage_off"), numP("E", "E", "Dış elektrik alan", 100.0, 0.0, 100000.0, 10.0, "V/m")]
    override func label(_ v: ParamValues) -> [String] { [sel(v.text("cage") == "cage_off", "E = \(nm(v["E"])) V/m", "E = 0")] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let on = v.text("cage") != "cage_off"; let x = 0.7; let y = 0.52; let r = 0.24
        if (v["E"] > 0) { for i in (span(7)) {
            let b = 0.05 * (i.toDouble() - 3) * 2; if (!on) { p.vec(0.06, y + b * 1.1, 1.34, y + b * 1.1, "", Sc.ORANGE); continue }
            // iletken silindir çevresindeki alan çizgisi: b = y·(1 + r²/ρ²)
            for s in ([-1.0, 1.0]) { var xy = [Double](); for k in (span(41)) { let q = 0.64 * (1 - k.toDouble() / 40); var yy = b * 1.1; for z in (span(40)) { yy = yy - 0.35 * (yy * (1 + r * r / max(q * q + yy * yy, r * r)) - b * 1.9) * 0.6 }; if (hypot(q, yy) < r) { break }; xy.add(x + s * q); xy.add(sc(y + yy, 0.17, 0.88)) }; if (xy.count > 6) { p.poly(xy).stroke(Sc.ORANGE).wd(1.2).tag("field"); let m = xy.count / 4 * 2; p.head(xy[m], xy[m + 1], -s * (xy[m + 2] - xy[m]), -s * (xy[m + 3] - xy[m + 1]), Sc.ORANGE) } }
        } }
        if (on) { p.circle(x, y, r).fill("#FAFAFA").wd(2.0).tag("cage"); for i in (span(7)) { let a = rd(-60 + 20 * i.toDouble()); if (v["E"] > 0) { p.txt(x - (r + 0.03) * cos(a), y + (r + 0.03) * sin(a), "−", 0.045, Sc.BLUE); p.txt(x + (r + 0.03) * cos(a), y + (r + 0.03) * sin(a), "+", 0.045, Sc.RED) } } }
        p.circle(x, y - 0.05, 0.035).fill("#FFE0B2").wd(1.0); p.line(x, y - 0.015, x, y + 0.06).wd(1.3); p.line(x - 0.045, y + 0.015, x + 0.045, y + 0.015).wd(1.2); p.line(x, y + 0.06, x - 0.03, y + 0.12).wd(1.2); p.line(x, y + 0.06, x + 0.03, y + 0.12).wd(1.2)
    }
}

final class HomeEnergyModel: SciModel {
    static let shared = HomeEnergyModel()
    private init() { super.init("sci.phys.home_energy", "Ev tesisatı ve enerji tüketimi", 1.6, 1.1, "ev elektriği, enerji tüketimi, kilowatt saat, sigorta, topraklı priz, paralel, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("P1", "P₁", "Isıtıcının gücü", 2000.0, 0.0, 5000.0, 100.0, "W"), numP("P2", "P₂", "Buzdolabının gücü", 150.0, 0.0, 5000.0, 50.0, "W"), numP("P3", "P₃", "Lambaların gücü", 60.0, 0.0, 5000.0, 10.0, "W"), numP("t", "t", "Günlük kullanma süresi", 3.0, 0.0, 24.0, 0.5, "h"), numP("Is", "Is", "Sigorta", 16.0, 1.0, 63.0, 1.0, "A")]
    fileprivate func sum(_ v: ParamValues) -> Double { v["P1"] + v["P2"] + v["P3"] }
    override func label(_ v: ParamValues) -> [String] { ["E = P·t;  I = P/V", "P = \(nm(sum(v))) W; I = \(nm(sum(v) / 230)) A; E = \(nm(sum(v) * v["t"] / 1000)) kWh; 30 d: \(nm(sum(v) * v["t"] * 30 / 1000, 1)) kWh"] }
    override var labelSize: Float { 0.05 }
    override func notes(_ v: ParamValues) -> [String] { (sum(v) / 230 > v["Is"] ? ["FUSE_BLOWN"] : []) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let off = sum(v) / 230 > v["Is"]; let live = sel(off, "#B0BEC5", "#8D6E63")
        p.line(0.08, 0.36, 0.22, 0.36).stroke("#8D6E63").wd(2.0); p.rrect(0.22, 0.29, 0.2, 0.14, 0.02).fill(sel(off, "#FFCDD2", "#E8F5E9")).wd(1.3).tag("fuse"); if (off) { p.line(0.26, 0.38, 0.38, 0.32).wd(1.6) } else { p.line(0.26, 0.36, 0.38, 0.36).wd(1.6) }; p.line(0.42, 0.36, 1.5, 0.36).stroke(live).wd(2.0); p.line(0.08, 0.98, 1.5, 0.98).stroke(Sc.BLUE).wd(2.0); p.txt(0.05, 0.36, "L", 0.05); p.txt(0.05, 0.98, "N", 0.05); p.txt(0.32, 0.47, "\(nm(v["Is"])) A", 0.04)
        for i in (span(3)) {
            let x = 0.62 + 0.36 * i.toDouble(); let w = v["P\(i + 1)"]; p.line(x, 0.36, x, 0.55).stroke(live).wd(1.4); p.line(x, 0.79, x, 0.98).stroke(Sc.BLUE).wd(1.4); p.dot(x, 0.36, 0.012); p.dot(x, 0.98, 0.012)
            p.rrect(x - 0.12, 0.55, 0.24, 0.24, 0.03).fill(sel(off || w == 0.0, "#ECEFF1", ["#FFCCBC", "#BBDEFB", "#FFF59D"][i])).wd(1.2).tag("load:\(i)"); p.txt(x, 0.7, "\(nm(w)) W", 0.042)
            if (i == 0) { p.poly([x - 0.08, 0.62, x - 0.05, 0.59, x - 0.02, 0.65, x + 0.02, 0.59, x + 0.05, 0.65, x + 0.08, 0.62]).wd(1.1) } else if (i == 1) { p.rect(x - 0.035, 0.57, 0.07, 0.08).wd(1.0); p.line(x - 0.035, 0.6, x + 0.035, 0.6) } else { p.circle(x, 0.615, 0.035).wd(1.0); p.line(x - 0.025, 0.59, x + 0.025, 0.64); p.line(x - 0.025, 0.64, x + 0.025, 0.59) }
        }
        p.txt(0.22, 0.75, "230 V", 0.05)
    }
}

final class OhmLinesModel: SciModel {
    static let shared = OhmLinesModel()
    private init() { super.init("sci.phys.ohm_lines", "Dirençlerin akım–gerilim grafiği", 1.3, 1.0, "ohm, direnç, eğim, güç, grafik, akım, gerilim, formül") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("R1", "R₁", "1. direnç", 2.0, 0.1, 1000.0, 1.0, "Ω"), numP("R2", "R₂", "2. direnç", 4.0, 0.1, 1000.0, 1.0, "Ω"), numP("R3", "R₃", "3. direnç", 8.0, 0.1, 1000.0, 1.0, "Ω"), numP("I", "I", "Akım", 2.0, 0.1, 100.0, 0.5, "A")]
    override func label(_ v: ParamValues) -> [String] { ["V = I·R;  P = V·I", "P₁ = \(nm(v["I"] * v["I"] * v["R1"])) W; P₂ = \(nm(v["I"] * v["I"] * v["R2"])) W; P₃ = \(nm(v["I"] * v["I"] * v["R3"])) W"] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let im = v["I"] * 1.6; let vm = im * max(max(v["R1"], v["R2"]), v["R3"]); p.axes(0.18, 0.88, 0.95, 0.62, "I (A)", "V (V)"); let x = 0.18 + 0.88 / 1.6
        for i in (span(3)) { let r = v["R\(i + 1)"]; let y = 0.88 - 0.55 * im * r / vm; let c = [Sc.RED, Sc.BLUE, Sc.GREEN][i]; p.line(0.18, 0.88, 1.06, y).stroke(c).wd(1.7).tag("r:\(i)"); p.txt(1.13, y, ["R₁", "R₂", "R₃"][i], 0.048, c); p.dot(x, 0.88 - 0.55 * v["I"] * r / vm, 0.016, c) }
        p.line(x, 0.88, x, 0.36).dashed().wd(0.7); p.txt(x, 0.925, nm(v["I"]), 0.042)
    }
}

let SCI_ELECTRIC: [ParamModel] = [
    OhmLinesModel.shared, ResistorNetModel.shared, KirchhoffModel.shared, CellsModel.shared, WheatstoneModel.shared, CapacitorsModel.shared, PlatesModel.shared, RcModel.shared, RlcModel.shared, AcModel.shared, TransformerModel.shared,
    RectifierModel.shared, TransistorModel.shared, LogicGateModel.shared, WireFieldModel.shared, LorentzModel.shared, InductionModel.shared, GeneratorModel.shared, CoulombModel.shared, ElectroscopeModel.shared, FaradayCageModel.shared, HomeEnergyModel.shared,
]
