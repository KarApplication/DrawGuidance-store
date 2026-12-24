// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciSolids.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F6): geometrinin eskiden sabit olan şekilleri parametreli ve canlanır oldu: merkez açı–çevre açı, Pisagor,
// açınımlar (katlanıp açılır), cisimler (döner). Kimlikler aynıdır; varsayılan durgun görünüm eski çizimin aynısıdır.

fileprivate let NET_A = "#E3F2FD"
fileprivate let NET_B = "#FFF3E0"
fileprivate let NET_C = "#E8F5E9"
fileprivate let BLUE_MARK = "#1E88E5"

/// Üç boyutlu parça: [xyz] köşeler (y yukarı). [line] yalnız çizgi; [c] dolgu ya da çizgi rengi, [w] kenar kalınlığı (0: kenarsız). 
final class Face3 {
    let xyz: [Double]; let c: String; let w: Double; let line: Bool
    init(_ xyz: [Double], _ c: String, _ w: Double, _ line: Bool) { self.xyz = xyz; self.c = c; self.w = w; self.line = line }
}
/// Noktaları önce düşey eksende [yaw], sonra yatay eksende [pitch] derece döndürür (x sağa, y yukarı, z bize doğru). 
func spin(_ v: [Double], _ yaw: Double, _ pitch: Double) -> [Double] {
    let a = cos(rd(yaw)); let b = sin(rd(yaw)); let c = cos(rd(pitch)); let d = sin(rd(pitch)); var r = [Double]()
    for i in (span(v.count / 3)) { let x = v[3 * i] * a + v[3 * i + 2] * b; let z = v[3 * i + 2] * a - v[3 * i] * b; let y = v[3 * i + 1]; r.add(x); r.add(y * c - z * d); r.add(y * d + z * c) }
    return r
}
/// Uzaktan yakına sıra: [z] derinlikler. 
func depthOrder(_ z: [Double]) -> [Int] {
    var r = [Int]()
    for i in (span(z.count)) { var j = r.count; while (j > 0 && z[r[j - 1]] > z[i] + 1e-7) { j = j - 1 }; r.add(i); var k = r.count - 1; while (k > j) { r[k] = r[k - 1]; k = k - 1 }; r[j] = i }
    return r
}
/// Parçaları [yaw], [pitch] bakışıyla ([ox],[oy]) merkezli, [s] ölçekli çizer; bakan yüz açık, yan yüz koyu. 
func faces3(_ p: Pen, _ l: [Face3], _ yaw: Double, _ pitch: Double, _ ox: Double, _ oy: Double, _ s: Double) {
    var q = [[Double]](); var z = [Double]()
    for f in (l) { let v = spin(f.xyz, yaw, pitch); q.add(v); var m = 0.0; let n = v.count / 3; for i in (span(n)) { m = m + v[3 * i + 2] / n.toDouble() }; z.add(m + pick(f.line, 0.05 / s, 0.0)) }
    for k in (depthOrder(z)) {
        let v = q[k]; let f = l[k]; let n = v.count / 3; var xy = [Double](); for i in (span(n)) { xy.add(ox + s * v[3 * i]); xy.add(oy - s * v[3 * i + 1]) }
        if (f.line) { p.poly(xy).stroke(f.c).wd(f.w) } else {
            var nx = 0.0; var ny = 0.0; var nz = 0.0; for i in (span(n)) { let j = (i + 1) % n; nx = nx + v[3 * i + 1] * v[3 * j + 2] - v[3 * i + 2] * v[3 * j + 1]; ny = ny + v[3 * i + 2] * v[3 * j] - v[3 * i] * v[3 * j + 2]; nz = nz + v[3 * i] * v[3 * j + 1] - v[3 * i + 1] * v[3 * j] }
            let m = max(sqrt(nx * nx + ny * ny + nz * nz), 1e-12); let e = (nz < 0 ? -1.0 : 1.0); let t = sc(e * (nz * 0.87 + ny * 0.42 - nx * 0.26) / m / 0.87, 0.0, 1.0); let c = mixC(mixC(f.c, "#37474F", 0.38), f.c, t)
            let o = p.poly(xy, true).fill(c); if (f.w > 0) { o.wd(f.w) } else { o.stroke(c).wd(0.6) }
        }
    }
}
/// Dışbükey cisim: köşeler [vs], yüzler [fs]; görünen yüzler tonlu, gizli ayrıtlar kesikli. Köşelerin ekran yerleri döner. 
func solid3(_ p: Pen, _ vs: [Double], _ fs: [[Int]], _ yaw: Double, _ pitch: Double, _ w: Double, _ h: Double, _ cx: Double, _ cy: Double) -> [Double] {
    // ölçek bütün dönme boyunca aynıdır: en geniş ve en yüksek duruş kutuya sığar
    var rho = 0.0; var hi = -1e9; var lo = 1e9; let a = cos(rd(pitch)); let b = sin(rd(pitch)); let n = vs.count / 3
    for i in (span(n)) { let r = hypot(vs[3 * i], vs[3 * i + 2]); rho = max(rho, r); hi = max(hi, vs[3 * i + 1] * a + r * b); lo = min(lo, vs[3 * i + 1] * a - r * b) }
    let s = min(w / (2 * rho), h / (hi - lo)); let v = spin(vs, yaw, pitch); var xy = [Double](); for i in (span(n)) { xy.add(cx + s * v[3 * i]); xy.add(cy - s * (v[3 * i + 1] - (hi + lo) / 2)) }
    var ea = [Int](); var eb = [Int](); var ev = [Bool]()
    for f in (fs) {
        var nx = 0.0; var ny = 0.0; var nz = 0.0; var mx = 0.0; var my = 0.0; var mz = 0.0; let m = f.count
        for k in (span(m)) { let i = f[k]; let j = f[(k + 1) % m]; nx = nx + v[3 * i + 1] * v[3 * j + 2] - v[3 * i + 2] * v[3 * j + 1]; ny = ny + v[3 * i + 2] * v[3 * j] - v[3 * i] * v[3 * j + 2]; nz = nz + v[3 * i] * v[3 * j + 1] - v[3 * i + 1] * v[3 * j]; mx = mx + v[3 * i]; my = my + v[3 * i + 1]; mz = mz + v[3 * i + 2] }
        let e = pick(nx * mx + ny * my + nz * mz < 0, -1.0, 1.0); let l = e / max(sqrt(nx * nx + ny * ny + nz * nz), 1e-12); let see = nz * l > 1e-6
        if (see) { let t = sc((-0.4 * nx + 0.7 * ny + 0.6 * nz) * l / 1.005, 0.0, 1.0); var q = [Double](); for i in (f) { q.add(xy[2 * i]); q.add(xy[2 * i + 1]) }; p.poly(q, true).fill(mixC("#B3D4EF", "#EAF4FC", t)).noStroke() }
        for k in (span(m)) { let i = min(f[k], f[(k + 1) % m]); let j = max(f[k], f[(k + 1) % m]); var at = -1; for g in (span(ea.count)) { if (ea[g] == i && eb[g] == j) { at = g } }; if (at < 0) { ea.add(i); eb.add(j); ev.add(see) } else if (see) { ev[at] = true } }
    }
    for g in (span(ea.count)) { if (!ev[g]) { p.line(xy[2 * ea[g]], xy[2 * ea[g] + 1], xy[2 * eb[g]], xy[2 * eb[g] + 1]).dashed().wd(0.8) } }
    for g in (span(ea.count)) { if (ev[g]) { p.line(xy[2 * ea[g]], xy[2 * ea[g] + 1], xy[2 * eb[g]], xy[2 * eb[g] + 1]).wd(1.3) } }
    return xy
}
/// Her yöndeki ([ns]) en uç köşelerin oluşturduğu yüzler (çevresel sırada). 
fileprivate func hull(_ vs: [Double], _ ns: [Double]) -> [[Int]] {
    var r = [[Int]](); let n = vs.count / 3
    for q in (span(ns.count / 3)) {
        let a = ns[3 * q]; let b = ns[3 * q + 1]; let c = ns[3 * q + 2]; var m = -1e9; for i in (span(n)) { m = max(m, vs[3 * i] * a + vs[3 * i + 1] * b + vs[3 * i + 2] * c) }
        var f = [Int](); for i in (span(n)) { if (vs[3 * i] * a + vs[3 * i + 1] * b + vs[3 * i + 2] * c > m - 1e-6) { f.add(i) } }
        // yüzün içinde iki dik eksen ve köşelerin açısı
        var x = 0.0; var y = 0.0; var z = 0.0; let k = f.count.toDouble(); for i in (f) { x = x + vs[3 * i] / k; y = y + vs[3 * i + 1] / k; z = z + vs[3 * i + 2] / k }
        let ux = vs[3 * f[0]] - x; let uy = vs[3 * f[0] + 1] - y; let uz = vs[3 * f[0] + 2] - z; let l = sqrt(a * a + b * b + c * c); let wx = (b * uz - c * uy) / l; let wy = (c * ux - a * uz) / l; let wz = (a * uy - b * ux) / l
        var an = [Double](); for i in (f) { let dx = vs[3 * i] - x; let dy = vs[3 * i + 1] - y; let dz = vs[3 * i + 2] - z; an.add(md(atan2(dx * wx + dy * wy + dz * wz, dx * ux + dy * uy + dz * uz) + 1e-9, 2 * PI)) }
        var g = [Int](); for o in (depthOrder(an)) { g.add(f[o]) }; r.add(g)
    }
    return r
}
fileprivate func rotP() -> ParamDef { angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0) }
fileprivate func turn(_ v: ParamValues) -> Double { v["rot"] + 360 * tm(v) / 8 }
fileprivate func foldP() -> ParamDef { numP("fold", "k", "Katlanma", 0.0, 0.0, 100.0, 5.0, "%") }
/// Katlanma oranı 0..1; canlandırmada açık durur, katlanır, kapalı durur, açılır. 
fileprivate func fold(_ v: ParamValues) -> Double { let t = tm(v); if (v.time == nil) { return v["fold"] / 100 }; let q = md(t, 8.0) / 8; let u = sc(pick(q < 0.5, (q - 0.08) / 0.34, (0.92 - q) / 0.34), 0.0, 1.0); return u * u * (3 - 2 * u) }

final class InscribedAngleModel: SciModel {
    static let shared = InscribedAngleModel()
    private init() { super.init("sci.geo.inscribed_angle", "Merkez açı ve çevre açı", 1.0, 1.0, "çember, merkez açı, çevre açı, yay, açı", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [angP("alpha", "α", "Çevre açı", 60.0, 5.0, 85.0), numP("c", "C", "C noktasının yeri", 50.0, 3.0, 97.0, 5.0, "%")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("β", "Merkez açı", unit: "°", solveFor: "alpha") { 2 * $0["alpha"] }]
    override func label(_ v: ParamValues) -> [String] { ["β = 2·α", "α = \(nm(v["alpha"], 1))°; β = \(nm(2 * v["alpha"], 1))°"] }
    override var labelSize: Float { 0.05 }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    fileprivate func at(_ v: ParamValues) -> Double { let a = v["alpha"]; let t = tm(v); let f = (v.time != nil ? 0.5 + 0.44 * sin(2 * PI * t / 8) : v["c"] / 100); return mix(90 + a, 450 - a, f) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let o = 0.5; let r = 0.37; let al = v["alpha"]; p.circle(o, o, r).wd(1.4); p.arc(o, o, r, r, 90 - al, 2 * al).stroke(BLUE_MARK).wd(2.8)
        let ax = o + r * cos(rd(90 - al)); let ay = o + r * sin(rd(90 - al)); let bx = o + r * cos(rd(90 + al)); let by = ay; let g = at(v); let cx = o + r * cos(rd(g)); let cy = o + r * sin(rd(g))
        p.poly([ax, ay, o, o, bx, by]).wd(1.2); p.poly([ax, ay, cx, cy, bx, by]).wd(1.2); p.arc(o, o, 0.07, 0.07, 90 - al, 2 * al).wd(0.9)
        let s = dg(atan2(ay - cy, ax - cx)); p.arc(cx, cy, 0.1, 0.1, s, al).wd(0.8)
        p.dot(o, o, 0.012); p.dot(ax, ay, 0.012); p.dot(bx, by, 0.012); p.dot(cx, cy, 0.012)
        let m = rd(s + al / 2); p.txt(o, o + 0.12, "2α", 0.07); p.txt(cx + 0.15 * cos(m), cy + 0.15 * sin(m), "α", 0.07); p.txt(o + 0.055, o - 0.02, "O", 0.08)
        p.txt(o + (r + 0.06) * cos(rd(90 - al)), o + (r + 0.06) * sin(rd(90 - al)), "A", 0.075); p.txt(o + (r + 0.06) * cos(rd(90 + al)), o + (r + 0.06) * sin(rd(90 + al)), "B", 0.075); p.txt(o + (r + 0.06) * cos(rd(g)), o + (r + 0.06) * sin(rd(g)), "C", 0.075)
    }
    override func grips(_ v: ParamValues) -> [Grip] { let a = rd(90 - v["alpha"]); let g = rd(at(v)); return [Grip("alpha", 0.5 + 0.37 * cos(a), 0.5 + 0.37 * sin(a)), Grip("c", 0.5 + 0.37 * cos(g), 0.5 + 0.37 * sin(g))] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] {
        let g = dg(atan2(y - 0.5, x - 0.5)); if (key == "alpha") { return ["alpha": sc(90 - g, 5.0, 85.0)] }
        let a = v["alpha"]; let q = md(g - 90 - a, 360.0) / (360 - 2 * a); return ["c": sc(pick(q > 1.2, 0.0, q) * 100, 3.0, 97.0)]
    }
}

/// Çokgenin ([xy]) [y] çizgisinin altında kalan parçası. 
fileprivate func below(_ xy: [Double], _ y: Double) -> [Double] {
    var r = [Double](); let n = xy.count / 2
    for i in (span(n)) { let j = (i + 1) % n; let y1 = xy[2 * i + 1]; let y2 = xy[2 * j + 1]; if (y1 >= y) { r.add(xy[2 * i]); r.add(y1) }; if ((y1 - y) * (y2 - y) < 0) { r.add(xy[2 * i] + (xy[2 * j] - xy[2 * i]) * (y - y1) / (y2 - y1)); r.add(y) } }
    return r
}
fileprivate func areaOf(_ xy: [Double]) -> Double { let n = xy.count / 2; var a = 0.0; for i in (span(n)) { let j = (i + 1) % n; a = a + xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1] }; return abs(a) / 2 }
/// [f] oranında dolu kabın sıvısı. 
fileprivate func filled(_ xy: [Double], _ f: Double) -> [Double] { var a = 1e9; var b = -1e9; for i in (span(xy.count / 2)) { a = min(a, xy[2 * i + 1]); b = max(b, xy[2 * i + 1]) }; let w = areaOf(xy) * f; for i in (span(30)) { let m = (a + b) / 2; if (areaOf(below(xy, m)) > w) { a = m } else { b = m } }; return below(xy, (a + b) / 2) }

final class PythagorasModel: SciModel {
    static let shared = PythagorasModel()
    private init() { super.init("sci.geo.pythagoras", "Pisagor bağıntısı", 1.0, 1.0, "pisagor, dik üçgen, hipotenüs, kare, 3-4-5", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "a dik kenarı", 3.0, 0.5, 20.0, 1.0), numP("b", "b", "b dik kenarı", 4.0, 0.5, 20.0, 1.0)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("c", "Hipotenüs", unit: "", solveFor: "a") { sqrt($0["a"] * $0["a"] + $0["b"] * $0["b"]) }]
    override func label(_ v: ParamValues) -> [String] { ["c² = a² + b²", "\(nm(pw(v["a"], 2.0) + pw(v["b"], 2.0))) = \(nm(pw(v["a"], 2.0))) + \(nm(pw(v["b"], 2.0)))", "c = \(nm(sqrt(pw(v["a"], 2.0) + pw(v["b"], 2.0)), 3))"] }
    override func steps(_ v: ParamValues) -> [String] { st("c = √(a² + b²)", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 9.0 }
    fileprivate func u(_ v: ParamValues) -> Double { min(0.84 / (2 * v["a"] + v["b"]), 0.88 / (v["a"] + 2 * v["b"])) }
    fileprivate func square(_ p: Pen, _ xy: [Double], _ side: Double, _ c: String, _ w: String, _ f: Double) {
        p.poly(xy, true).fill( (f < 1 ? mixC(c, "#FFFFFF", 0.75) : c)).wd(1.2); if (f < 1 && f > 0.002) { p.poly(filled(xy, f), true).fill(w).noStroke().tag("water") }
        let n = rnd(side).toInt(); if (abs(side - rnd(side)) < 1e-6 && n <= 14) { for k in 1..<(n) { let t = k.toDouble() / n.toDouble(); p.line(mix(xy[0], xy[2], t), mix(xy[1], xy[3], t), mix(xy[6], xy[4], t), mix(xy[7], xy[5], t)).wd(0.4); p.line(mix(xy[0], xy[6], t), mix(xy[1], xy[7], t), mix(xy[2], xy[4], t), mix(xy[3], xy[5], t)).wd(0.4) } }
        p.poly(xy, true).wd(1.2)
    }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let u = u(v); let a = v["a"] * u; let b = v["b"] * u; let x = 0.5 - (2 * a + b) / 2 + a; let y = 0.5 + (a + 2 * b) / 2 - b; let c = hypot(v["a"], v["b"])
        var fa = 1.0; var fb = 1.0; var fc = 1.0
        if (v.time != nil) { let t = tm(v); let q = md(t, 9.0); fa = 1 - sc((q - 0.8) / 2.6, 0.0, 1.0); fb = 1 - sc((q - 3.8) / 2.6, 0.0, 1.0); fc = ((1 - fa) * a * a + (1 - fb) * b * b) / (a * a + b * b); if (q > 8.2) { fa = (q - 8.2) / 0.8; fb = fa; fc = 1 - fa } }
        square(p, [x, y, x + b, y, x + b, y + b, x, y + b], v["b"], "#C8E6C9", "#A5D6A7", fb); square(p, [x, y - a, x, y, x - a, y, x - a, y - a], v["a"], "#BBDEFB", "#90CAF9", fa)
        square(p, [x, y - a, x + b, y, x + b + a, y - b, x + a, y - a - b], c, "#FFE0B2", "#FFB74D", fc)
        p.poly([x + b, y, x, y - a, x, y], true).fill("#FFFFFF").wd(1.5); let m = 0.035; p.poly([x + m, y, x + m, y - m, x, y - m]).wd(0.8)
        let s = sc(min(a, b) * 0.4, 0.035, 0.09); p.txt(x + b / 2, y + b / 2, "b²", sc(b * 0.4, 0.035, 0.09)); p.txt(x - a / 2, y - a / 2, "a²", sc(a * 0.4, 0.035, 0.09)); p.txt(x + (a + b) / 2, y - (a + b) / 2, "c²", 0.09)
        let k = min(s, 0.06); p.txt(x + b * 0.32, y - k * 0.6, "b", k); let z = k * 0.8 / hypot(a, b); p.txt(x + k * 0.5, y - a / 2, "a", k); p.txt(x + b / 2 - a * z, y - a / 2 + b * z, "c", k)
    }
    override func grips(_ v: ParamValues) -> [Grip] { let u = u(v); let a = v["a"] * u; let b = v["b"] * u; let x = 0.5 - (2 * a + b) / 2 + a; let y = 0.5 + (a + 2 * b) / 2 - b; return [Grip("a", x, y - a), Grip("b", x + b, y)] }
    override func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { let u = u(v); let a = v["a"] * u; let b = v["b"] * u; let ox = 0.5 - (2 * a + b) / 2 + a; let oy = 0.5 + (a + 2 * b) / 2 - b; let n = (key == "a" ? (oy - y) / u : (x - ox) / u); return [key: sc(rnd(n * 2) / 2, 0.5, 20.0)] }
}

final class ConeNetModel: SciModel {
    static let shared = ConeNetModel()
    private init() { super.init("sci.geo.cone_net", "Koni açınımı", 1.6, 1.0, "koni, açınım, ana doğru, yanal alan, daire dilimi") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("r", "r", "Taban yarıçapı", 2.0, 0.5, 20.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 5.7, 0.5, 40.0, 0.5, "cm"), foldP()]
    fileprivate func sl(_ v: ParamValues) -> Double { hypot(v["r"], v["h"]) }
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("l", "Ana doğru", unit: "cm", solveFor: "h") { hypot($0["r"], $0["h"]) }, Derived("α", "Daire diliminin açısı", unit: "°", solveFor: "r") { 360 * $0["r"] / hypot($0["r"], $0["h"]) }, Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "r") { PI * $0["r"] * ($0["r"] + hypot($0["r"], $0["h"])) }, Derived("V", "Hacim", unit: "cm³", solveFor: "h") { PI * $0["r"] * $0["r"] * $0["h"] / 3 }]
    override func steps(_ v: ParamValues) -> [String] { st("l = √(r² + h²)", v) + st("α = 360·r/l", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let r = v["r"]; let h = v["h"]; let l = sl(v); let k = min(0.24 / r, 0.78 / h); let rx = r * k; let ry = rx * 0.29; let ty = 0.84 - h * k; let x = 0.3
        // cisim
        var q = [Double](); q.add(x); q.add(ty); for i in (span(25)) { let a = PI * i.toDouble() / 24; q.add(x + rx * cos(a)); q.add(0.84 + ry * sin(a)) }; p.poly(q, true).fill(NET_B).noStroke()
        p.arc(x, 0.84, rx, ry, 0.0, 180.0).wd(1.3); p.arc(x, 0.84, rx, ry, 180.0, 180.0).dashed().wd(0.8); p.line(x, ty, x - rx, 0.84).wd(1.3); p.line(x, ty, x + rx, 0.84).wd(1.3); p.line(x, ty, x, 0.84).dashed().wd(0.8); p.line(x, 0.84, x + rx, 0.84).dashed().wd(0.8)
        p.poly([x, 0.81, x + 0.03, 0.81, x + 0.03, 0.84]).wd(0.8); p.dot(x, 0.84, 0.01); p.txt(x - 0.035, (ty + 0.84) / 2, "h", 0.07); p.txt(x + rx / 2, 0.8, "r", 0.07); p.txt(x + rx / 2 + 0.05, (ty + 0.84) / 2, "l", 0.07)
        // açınım: yarıçapı l, merkez açısı 360·r/l olan daire dilimi ve taban dairesi; katlanırken eğim ile sarılma birlikte değişir (uzunluklar korunur)
        let f = fold(v); let half = 180 * r / l; let up = pick(half > 90, -l * cos(rd(half)), 0.0); let wide = pick(half > 90, l, l * sin(rd(half))); let s = min(0.92 / (up + l + 2 * r), 0.42 / max(wide, r)); let oy = 0.04 + s * up
        let end = dg(asin(r / l)); let sg = rd(mix(90.0, end, f)); let c = min(r / l / sin(sg), 1.0); var g = [Face3](); let n = 40; let ca = cos(sg); let sa = sin(sg); var rim = [Double]()
        for i in (span(n + 1)) { let t = PI * c * (2 * i.toDouble() / n.toDouble() - 1); rim.add(l * sa * sin(t)); rim.add(l * (ca * sa - sa * ca * cos(t))); rim.add(l * (ca * ca + sa * sa * cos(t))) }
        for i in (span(n)) { g.add(Face3([0.0, 0.0, 0.0, rim[3 * i], rim[3 * i + 1], rim[3 * i + 2], rim[3 * i + 3], rim[3 * i + 4], rim[3 * i + 5]], NET_B, 0.0, false)); g.add(Face3([rim[3 * i], rim[3 * i + 1], rim[3 * i + 2], rim[3 * i + 3], rim[3 * i + 4], rim[3 * i + 5]], "#212121", 1.3, true)) }
        for i in ([0, n]) { for j in (span(6)) { let a = j.toDouble() / 6; let b = a + 1.0 / 6; g.add(Face3([rim[3 * i] * a, rim[3 * i + 1] * a, rim[3 * i + 2] * a, rim[3 * i] * b, rim[3 * i + 1] * b, rim[3 * i + 2] * b], "#212121", 1.3, true)) } }
        let ph = rd(f * (90 + end)); var disc = [Double](); for i in (span(36)) { let t = 2 * PI * i.toDouble() / 36; let d = r + r * sin(t); disc.add(r * cos(t)); disc.add(d * sin(ph)); disc.add(l + d * cos(ph)) }; g.add(Face3(disc, NET_A, 1.3, false))
        faces3(p, g, 0.0, mix(90.0, 104 + end, f), 1.12, mix(oy, 0.14, f), s * mix(1.0, 1.35, f))
        if (f < 0.02) {
            let by = oy + s * (l + r); p.line(1.12, by, 1.12 + s * r, by).dashed().wd(0.8); p.dot(1.12, by, 0.01); p.txt(1.12 + s * r / 2, by - 0.04, "r", 0.07); let a = rd(90 + half); p.txt(1.12 + s * l / 2 * cos(a) - 0.035, oy + s * l / 2 * sin(a) - 0.03, "l", 0.07)
            p.arc(1.12, oy, 0.06, 0.06, 90 - half, 2 * half).wd(0.8); p.txt(1.12, oy + 0.1, "α", 0.06)
        }
    }
}

final class CylinderNetModel: SciModel {
    static let shared = CylinderNetModel()
    private init() { super.init("sci.geo.cylinder_net", "Silindir açınımı", 1.6, 1.0, "silindir, açınım, yanal yüz, taban, dikdörtgen") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("r", "r", "Taban yarıçapı", 3.0, 0.5, 20.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 11.0, 0.5, 60.0, 0.5, "cm"), foldP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "r") { 2 * PI * $0["r"] * ($0["r"] + $0["h"]) }, Derived("V", "Hacim", unit: "cm³", solveFor: "h") { PI * $0["r"] * $0["r"] * $0["h"] }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 2π·r·(r + h)", v) + st("V = π·r²·h", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let r = v["r"]; let h = v["h"]; let k = min(0.2 / r, 0.68 / h); let rx = r * k; let ry = rx * 0.3; let x = 0.28; let top = 0.5 - h * k / 2; let bot = 0.5 + h * k / 2
        var q = [Double](); q.add(x + rx); q.add(top); for i in (span(25)) { let a = PI * i.toDouble() / 24; q.add(x + rx * cos(a)); q.add(bot + ry * sin(a)) }; q.add(x - rx); q.add(top); p.poly(q, true).fill(NET_C).noStroke()
        p.oval(x, top, rx, ry).fill(NET_A).wd(1.3); p.line(x - rx, top, x - rx, bot).wd(1.3); p.line(x + rx, top, x + rx, bot).wd(1.3); p.arc(x, bot, rx, ry, 0.0, 180.0).wd(1.3); p.arc(x, bot, rx, ry, 180.0, 180.0).dashed().wd(0.8); p.line(x, top, x + rx, top).dashed().wd(0.8); p.dot(x, top, 0.01)
        p.txt(x + rx / 2, top - 0.035, "r", 0.065); p.txt(x + rx + 0.04, 0.5, "h", 0.07)
        let f = fold(v); let s = min(0.8 / (2 * PI * r), 0.92 / (h + 4 * r)); var g = [Face3](); let n = 40; var m = [Double]()
        // yanal yüz, uzunluğu 2πr kalarak yarıçapı r/k olan yaya sarılır
        for i in (span(n + 1)) { let a = PI * r * (2 * i.toDouble() / n.toDouble() - 1); if (f < 0.001) { m.add(a); m.add(0.0) } else { let c = r / f; m.add(c * sin(a / c)); m.add(c * (1 - cos(a / c))) } }
        for i in (span(n)) {
            let x1 = m[2 * i]; let y1 = m[2 * i + 1]; let x2 = m[2 * i + 2]; let y2 = m[2 * i + 3]; g.add(Face3([x1, y1, -h / 2, x2, y2, -h / 2, x2, y2, h / 2, x1, y1, h / 2], NET_C, 0.0, false))
            for z in ([-h / 2, h / 2]) { g.add(Face3([x1, y1, z, x2, y2, z], "#212121", 1.3, true)) }
        }
        for i in ([0, n]) { g.add(Face3([m[2 * i], m[2 * i + 1], -h / 2, m[2 * i], m[2 * i + 1], h / 2], "#212121", 1.3, true)) }
        let ph = rd(90 * f); for e in ([-1.0, 1.0]) { var d1 = [Double](); for i in (span(36)) { let t = 2 * PI * i.toDouble() / 36; let d = r + r * sin(t); d1.add(r * cos(t)); d1.add(d * sin(ph)); d1.add(e * (h / 2 + d * cos(ph))) }; g.add(Face3(d1, NET_A, 1.3, false)) }
        faces3(p, g, 0.0, mix(90.0, 112.0, f), 1.1, 0.5 - s * r * 0.4 * f, s * mix(1.0, 1.2, f))
        if (f < 0.02) {
            let w = PI * r * s; let ty = 0.5 - s * (h / 2 + r); p.line(1.1, ty, 1.1 + s * r, ty).dashed().wd(0.8); p.txt(1.1 + s * r / 2, ty - 0.035, "r", 0.065); p.txt(min(1.1 + w + 0.04, 1.56), 0.5, "h", 0.07); p.txt(1.1 - w * 0.6, 0.5, "2πr", 0.07); let y = 0.5 + min(0.07, s * h * 0.3); p.dim(1.1 - w, y, 1.1 + w, y)
        }
    }
}

final class PyramidNetModel: SciModel {
    static let shared = PyramidNetModel()
    private init() { super.init("sci.geo.pyramid_net", "Kare piramit açınımı", 1.0, 1.0, "piramit, açınım, kare dik piramit, yanal yüz, taban", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "Taban ayrıtı", 4.0, 0.5, 40.0, 0.5, "cm"), numP("H", "H", "Cisim yüksekliği", 2.2, 0.5, 40.0, 0.5, "cm"), foldP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("h", "Yan yüz yüksekliği", unit: "cm", solveFor: "H") { hypot($0["H"], $0["a"] / 2) }, Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "a") { $0["a"] * $0["a"] + 2 * $0["a"] * hypot($0["H"], $0["a"] / 2) }, Derived("V", "Hacim", unit: "cm³", solveFor: "H") { $0["a"] * $0["a"] * $0["H"] / 3 }]
    override func steps(_ v: ParamValues) -> [String] { st("h = √(H² + (a/2)²)", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let a = v["a"]; let e = a / 2; let sl = hypot(v["H"], e); let f = fold(v); let ph = f * (PI - atan2(v["H"], e)); let s = 0.8 / (a + 2 * sl); let d = e + sl * cos(ph); let y = sl * sin(ph); var g = [Face3]()
        g.add(Face3([-e, 0.0, -e, e, 0.0, -e, e, 0.0, e, -e, 0.0, e], NET_A, 0.0, false))
        g.add(Face3([-e, 0.0, -e, e, 0.0, -e, 0.0, y, -d], NET_B, 1.3, false)); g.add(Face3([e, 0.0, -e, e, 0.0, e, d, y, 0.0], NET_B, 1.3, false)); g.add(Face3([e, 0.0, e, -e, 0.0, e, 0.0, y, d], NET_B, 1.3, false)); g.add(Face3([-e, 0.0, e, -e, 0.0, -e, -d, y, 0.0], NET_B, 1.3, false))
        let z = min(mix(1.0, 1.7, f), 0.62 / (s * max(a * 1.35, v["H"]))); faces3(p, g, -28 * f, mix(90.0, 24.0, f), 0.5, 0.5 + s * z * v["H"] * 0.4 * f, s * mix(1.0, z, f))
        if (f < 0.02) { let h = s * e; p.poly([0.5 - h, 0.5 - h, 0.5 + h, 0.5 - h, 0.5 + h, 0.5 + h, 0.5 - h, 0.5 + h], true).stroke("#FFFFFF").wd(1.6); p.poly([0.5 - h, 0.5 - h, 0.5 + h, 0.5 - h, 0.5 + h, 0.5 + h, 0.5 - h, 0.5 + h], true).dashed().wd(0.9); p.line(0.5, 0.5 - h, 0.5, 0.1).dotted().wd(0.8); p.txt(0.53, 0.1 + s * sl * 0.6, "h", 0.065); p.txt(0.5, 0.5 + h - 0.045, "a", 0.07) }
    }
}

final class CubeNetModel: SciModel {
    static let shared = CubeNetModel()
    private init() { super.init("sci.geo.cube_net", "Küp açınımı", 1.0, 0.75, "küp, açınım, yüz, ayrıt") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), foldP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "a") { 6 * $0["a"] * $0["a"] }, Derived("V", "Hacim", unit: "cm³", solveFor: "a") { pw($0["a"], 3.0) }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 6·a²", v) + st("V = a³", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let f = fold(v); let ph = f * PI / 2; let c = cos(ph); let n = sin(ph); let e = 0.5; let d = e + c; var g = [Face3]()
        g.add(Face3([-e, 0.0, -e, e, 0.0, -e, e, 0.0, e, -e, 0.0, e], NET_B, 1.2, false)); g.add(Face3([-e, 0.0, -e, -d, n, -e, -d, n, e, -e, 0.0, e], NET_A, 1.2, false)); g.add(Face3([e, 0.0, -e, d, n, -e, d, n, e, e, 0.0, e], NET_C, 1.2, false))
        let x = d + cos(2 * ph); let y = n + sin(2 * ph); g.add(Face3([d, n, -e, x, y, -e, x, y, e, d, n, e], "#F3E5F5", 1.2, false)); g.add(Face3([-e, 0.0, -e, e, 0.0, -e, e, n, -d, -e, n, -d], "#FFFDE7", 1.2, false)); g.add(Face3([-e, 0.0, e, e, 0.0, e, e, n, d, -e, n, d], "#FCE4EC", 1.2, false))
        faces3(p, g, -32 * f, mix(90.0, 24.0, f), mix(0.39, 0.5, f), mix(0.375, 0.53, f), mix(0.22, 0.36, f))
        if (f < 0.02) { let s = 0.22; let x0 = 0.06; let y0 = 0.265; for l in ([[x0 + s, y0, x0 + 2 * s, y0], [x0 + s, y0 + s, x0 + 2 * s, y0 + s], [x0 + s, y0, x0 + s, y0 + s], [x0 + 2 * s, y0, x0 + 2 * s, y0 + s], [x0 + 3 * s, y0, x0 + 3 * s, y0 + s]]) { p.line(l[0], l[1], l[2], l[3]).stroke("#FFFFFF").wd(1.8); p.line(l[0], l[1], l[2], l[3]).dashed().wd(0.9) } }
    }
}

final class SphereModel: SciModel {
    static let shared = SphereModel()
    private init() { super.init("sci.geo.sphere", "Küre", 1.0, 1.0, "küre, yarıçap, büyük çember, merkez, cisim", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("r", "r", "Yarıçap", 5.0, 0.1, 1000.0, 0.5, "cm"), rotP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "r") { 4 * PI * $0["r"] * $0["r"] }, Derived("V", "Hacim", unit: "cm³", solveFor: "r") { 4 * PI * pw($0["r"], 3.0) / 3 }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 4π·r²", v) + st("V = 4π·r³/3", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let c = 0.5; let r = 0.4; p.circle(c, c, r).fill("#EEF6FB").wd(1.4); p.oval(c - r * 0.38, c - r * 0.42, r * 0.22, r * 0.13, -35.0).fill("#FFFFFF").noStroke().op(0.8)
        let a = turn(v); let e = asin(0.26)
        // dönerken görünen meridyen (ön yarısı düz, arka yarısı kesikli)
        if (v.time != nil || v["rot"] != 0.0) { for k in (span(3)) { var f = [Double](); var b = [Double](); let m = rd(a + 60 * k.toDouble()); for i in (span(49)) { let t = 2 * PI * i.toDouble() / 48; let y = sin(t); let z = cos(t) * cos(m); let x = c + r * cos(t) * sin(m); let yy = c - r * (y * cos(e) - z * sin(e)); let near = y * sin(e) + z * cos(e) >= 0; if (near) { f.add(x); f.add(yy) } else { b.add(x); b.add(yy) } }; arcs(p, f, false); arcs(p, b, true) } }
        p.arc(c, c, r, r * 0.26, 0.0, 180.0).wd(1.2); p.arc(c, c, r, r * 0.26, 180.0, 180.0).dashed().wd(0.8); let x = c + r * cos(rd(a)); let y = c - r * 0.26 * sin(rd(a)); p.line(c, c, x, y).wd(1.1); p.dot(c, c, 0.012); p.txt(c - 0.04, c + 0.045, "O", 0.075); p.txt((c + x) / 2, (c + y) / 2 - 0.045, "r", 0.075)
    }
    /// Dizideki kopukluklardan (ön/arka geçişi) bölünmüş yaylar. 
    fileprivate func arcs(_ p: Pen, _ l: [Double], _ back: Bool) { var q = [Double](); for i in (span(l.count / 2)) { if (q.count > 0 && hypot(l[2 * i] - q[q.count - 2], l[2 * i + 1] - q[q.count - 1]) > 0.12) { if (q.count > 3) { arc(p, q, back) }; q = [Double]() }; q.add(l[2 * i]); q.add(l[2 * i + 1]) }; if (q.count > 3) { arc(p, q, back) } }
    fileprivate func arc(_ p: Pen, _ q: [Double], _ back: Bool) { if (back) { p.poly(q).stroke("#78909C").dashed().wd(0.6) } else { p.poly(q).stroke("#546E7A").wd(0.8) } }
}

final class CuboidModel: SciModel {
    static let shared = CuboidModel()
    private init() { super.init("sci.geo.cuboid", "Dikdörtgenler prizması", 1.3, 1.0, "prizma, dikdörtgenler prizması, kutu, ayrıt, hacim, cisim") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "a ayrıtı", 9.0, 0.5, 100.0, 0.5, "cm"), numP("b", "b", "b ayrıtı", 5.5, 0.5, 100.0, 0.5, "cm"), numP("c", "c", "c ayrıtı", 5.0, 0.5, 100.0, 0.5, "cm"), rotP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "a") { 2 * ($0["a"] * $0["b"] + $0["b"] * $0["c"] + $0["a"] * $0["c"]) }, Derived("V", "Hacim", unit: "cm³", solveFor: "a") { $0["a"] * $0["b"] * $0["c"] }, Derived("d", "Cisim köşegeni", unit: "cm", solveFor: "a") { sqrt(pw($0["a"], 2.0) + pw($0["b"], 2.0) + pw($0["c"], 2.0)) }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 2·(a·b + b·c + a·c)", v) + st("V = a·b·c", v) + st("d = √(a² + b² + c²)", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = v["a"] / 2; let z = v["b"] / 2; let y = v["c"] / 2; let q = solid3(p, [-x, -y, -z, -x, -y, z, -x, y, -z, -x, y, z, x, -y, -z, x, -y, z, x, y, -z, x, y, z], [[0, 1, 3, 2], [4, 5, 7, 6], [0, 1, 5, 4], [2, 3, 7, 6], [0, 2, 6, 4], [1, 3, 7, 5]], turn(v) - 32, 20.0, 1.06, 0.8, 0.65, 0.5)
        let names = ["a", "b", "c"]; let e = [5, 1, 5, 4, 1, 3]; for k in (span(3)) { let i = e[2 * k]; let j = e[2 * k + 1]; let mx = (q[2 * i] + q[2 * j]) / 2; let my = (q[2 * i + 1] + q[2 * j + 1]) / 2; let l = max(hypot(mx - 0.65, my - 0.5), 1e-6); p.txt(mx + (mx - 0.65) / l * 0.06, my + (my - 0.5) / l * 0.06, names[k], 0.08) }
    }
}

final class FrustumModel: SciModel {
    static let shared = FrustumModel()
    private init() { super.init("sci.geo.frustum", "Kesik piramit", 1.0, 1.0, "kesik piramit, piramit, cisim, gizli ayrıt", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "Alt taban ayrıtı", 4.0, 0.5, 100.0, 0.5, "cm"), numP("b", "b", "Üst taban ayrıtı", 2.0, 0.1, 100.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 3.0, 0.5, 100.0, 0.5, "cm"), rotP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("V", "Hacim", unit: "cm³", solveFor: "h") { $0["h"] * ($0["a"] * $0["a"] + $0["a"] * $0["b"] + $0["b"] * $0["b"]) / 3 }]
    override func steps(_ v: ParamValues) -> [String] { st("V = h·(a² + a·b + b²)/3", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) { let a = v["a"] / 2; let b = v["b"] / 2; let h = v["h"] / 2; solid3(p, [-a, -h, -a, a, -h, -a, a, -h, a, -a, -h, a, -b, h, -b, b, h, -b, b, h, b, -b, h, b], [[0, 1, 2, 3], [4, 5, 6, 7], [0, 1, 5, 4], [1, 2, 6, 5], [2, 3, 7, 6], [3, 0, 4, 7]], turn(v) - 28, 20.0, 0.84, 0.8, 0.5, 0.5) }
}

final class OctahedronModel: SciModel {
    static let shared = OctahedronModel()
    private init() { super.init("sci.geo.octahedron", "Düzgün sekizyüzlü", 1.0, 1.0, "sekizyüzlü, oktahedron, düzgün çokyüzlü, platon cismi, cisim", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), rotP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "a") { 2 * sqrt(3.0) * $0["a"] * $0["a"] }, Derived("V", "Hacim", unit: "cm³", solveFor: "a") { sqrt(2.0) * pw($0["a"], 3.0) / 3 }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 2·√3·a²", v) + st("V = √2·a³/3", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) { solid3(p, [1.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, -1.0], [[0, 2, 4], [4, 2, 1], [1, 2, 5], [5, 2, 0], [0, 3, 4], [4, 3, 1], [1, 3, 5], [5, 3, 0]], turn(v) + 22, 16.0, 0.8, 0.88, 0.5, 0.5) }
}

final class DodecahedronModel: SciModel {
    static let shared = DodecahedronModel()
    private init() { super.init("sci.geo.dodecahedron", "Düzgün onikiyüzlü", 1.0, 1.0, "onikiyüzlü, dodekahedron, düzgün çokyüzlü, platon cismi, beşgen, cisim", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), rotP()]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("A", "Yüzey alanı", unit: "cm²", solveFor: "a") { 3 * sqrt(25 + 10 * sqrt(5.0)) * $0["a"] * $0["a"] }, Derived("V", "Hacim", unit: "cm³", solveFor: "a") { (15 + 7 * sqrt(5.0)) * pw($0["a"], 3.0) / 4 }]
    override func steps(_ v: ParamValues) -> [String] { st("A = 3·√(25 + 10·√5)·a²", v) + st("V = (15 + 7·√5)·a³/4", v) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let f = (1 + sqrt(5.0)) / 2; let g = 1 / f; var vs = [Double](); var ns = [Double](); let u = [-1.0, 1.0]
        for x in (u) { for y in (u) { for z in (u) { vs.addAll([x, y, z]) } } }
        for a in (u) { for b in (u) { vs.addAll([0.0, a * g, b * f]); vs.addAll([a * g, b * f, 0.0]); vs.addAll([a * f, 0.0, b * g]); ns.addAll([0.0, a * f, b]); ns.addAll([a, 0.0, b * f]); ns.addAll([a * f, b, 0.0]) } }
        solid3(p, vs, hull(vs, ns), turn(v) + 14, 48.0, 0.84, 0.84, 0.5, 0.5)
    }
}

let SCI_SOLIDS: [ParamModel] = [InscribedAngleModel.shared, PythagorasModel.shared, ConeNetModel.shared, CylinderNetModel.shared, PyramidNetModel.shared, CubeNetModel.shared, SphereModel.shared, CuboidModel.shared, FrustumModel.shared, OctahedronModel.shared, DodecahedronModel.shared]
