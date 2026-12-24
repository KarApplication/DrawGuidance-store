import Foundation

// v64 K13 yeni parametreli fen şekillerinin ortak araçları (Android `SciKit.kt`'nin elle yazılmış eşi). `Sci*.swift`
// modelleri `ios/tools/sci-port/port.py` ile Kotlin'den üretilir; elle değiştirilmez.

let PI = Double.pi
func rd(_ d: Double) -> Double { d * PI / 180 }
func dg(_ r: Double) -> Double { r * 180 / PI }
func nm(_ v: Double, _ d: Int = 2) -> String { ParamModel.num(v, d) }
func pw(_ a: Double, _ b: Double) -> Double { pow(a, b) }
func md(_ a: Double, _ b: Double) -> Double { a - b * floor(a / b) }
func rnd(_ a: Double) -> Double { kround(a) }
func sc(_ x: Double, _ a: Double, _ b: Double) -> Double { min(max(x, a), b) }
func pick(_ c: Bool, _ a: Double, _ b: Double) -> Double { c ? a : b }
func sel(_ c: Bool, _ a: String, _ b: String) -> String { c ? a : b }
func mix(_ a: Double, _ b: Double, _ t: Double) -> Double { a + (b - a) * t }
func span(_ n: Int) -> [Int] { Array(0..<max(n, 0)) }
func ln(_ x: Double) -> Double { log(x) }

func big(_ v: Double) -> String {
    if !v.isFinite { return nm(v) }
    if v == 0 || (abs(v) >= 0.01 && abs(v) < 100000) { return nm(v, abs(v) < 1 ? 4 : 2) }
    let e = Int(floor(log10(abs(v)) + 1e-12))
    let digits = Array("⁰¹²³⁴⁵⁶⁷⁸⁹")
    let sup = String(String(e).map { c in c.isASCII && c.isNumber ? digits[Int(String(c))!] : "⁻" })
    return "\(nm(v / pow(10.0, Double(e))))·10\(sup)"
}

func numP(_ key: String, _ symbol: String, _ title: String, _ def: Double, _ min: Double, _ max: Double, _ step: Double, _ unit: String = "") -> ParamDef {
    ParamDef(key, symbol, title, default: def, min: min, max: max, step: step, unit: unit)
}
func angP(_ key: String, _ symbol: String, _ title: String, _ def: Double, _ min: Double, _ max: Double, _ step: Double = 5) -> ParamDef {
    ParamDef(key, symbol, title, kind: .ANGLE, default: def, min: min, max: max, step: step, unit: "°")
}
func intP(_ key: String, _ symbol: String, _ title: String, _ def: Double, _ min: Double, _ max: Double, _ unit: String = "") -> ParamDef {
    ParamDef(key, symbol, title, kind: .INT, default: def, min: min, max: max, step: 1, unit: unit)
}
func optP(_ key: String, _ title: String, _ ids: [String]) -> ParamDef { ParamDef(key, "", title, kind: .TEXT, defaultText: ids[0], choices: ids) }
func togP(_ key: String, _ title: String, _ id: String) -> ParamDef { ParamDef(key, "", title, kind: .TEXT, choices: [id]) }
func txtP(_ key: String, _ title: String, _ def: String) -> ParamDef { ParamDef(key, "", title, kind: .TEXT, defaultText: def) }

func chars(_ s: String) -> [String] { s.map { String($0) } }
func parts(_ s: String, _ sep: String) -> [String] { s.components(separatedBy: sep).map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { $0 != "" } }
func upr(_ s: String) -> String { s.uppercased() }
func lwr(_ s: String) -> String { s.lowercased() }
func has(_ s: String, _ x: String) -> Bool { s.contains(x) }
func joined(_ l: [String], _ sep: String) -> String { l.joined(separator: sep) }

private func hexOf(_ s: String) -> [Double] { let v = Int(s.dropFirst().prefix(6), radix: 16) ?? 0; return [Double(v >> 16), Double((v >> 8) & 255), Double(v & 255)] }
private let mixLock = NSLock()
nonisolated(unsafe) private var mixed: [String: String] = [:]
/// İki rengin karışımı (`t` 0: `a`, 1: `b`).
func mixC(_ a: String, _ b: String, _ t: Double) -> String {
    let n = (t * 1000).toInt(), key = "\(a)\(b)\(n)"
    mixLock.lock(); defer { mixLock.unlock() }
    if let r = mixed[key] { return r }
    let x = hexOf(a), y = hexOf(b), q = Double(n) / 1000, digits = Array("0123456789ABCDEF")
    let r = "#" + (0..<3).map { i in let v = min(max(Int(floor(x[i] + (y[i] - x[i]) * q + 0.5)), 0), 255); return "\(digits[v / 16])\(digits[v % 16])" }.joined()
    mixed[key] = r
    return r
}

/// Etiket dili: uygulama `look`'u verir (dil kodu, boşsa uygulamanın dili). Yazıya eklenen `KEEP` yeniden çevrilmesini önler.
enum SciLang {
    nonisolated(unsafe) static var look: (String, String) -> String = { _, s in s }
    static let KEEP = "\u{200B}"
    static func name(_ lang: String, _ s: String) -> String { look(lang, s) }
    /// Ondalık işareti: Türkçe, Rusça ve Kazakçada virgül, öteki dillerde nokta.
    nonisolated(unsafe) static var decimal = ","
    /// Şeklin içindeki yazı uygulamanın dilinde (tek harfli simgeler ve formüller olduğu gibi kalır).
    static func drawn(_ s: String) -> String { s.hasSuffix(KEEP) || !hasWord(s) ? s : look("", s) }
    private static func hasWord(_ s: String) -> Bool { var n = 0; for c in s { n = c.isLetter && c.isLowercase ? n + 1 : 0; if n >= 3 { return true } }; return false }
}

struct Pen {
    typealias Part = VectorBuilder.Part
    let b: VectorBuilder
    let lb: Lb
    @discardableResult func line(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double) -> Part { b.line(Float(x1), Float(y1), Float(x2), Float(y2)) }
    @discardableResult func rect(_ x: Double, _ y: Double, _ w: Double, _ h: Double) -> Part { b.rect(Float(x), Float(y), Float(w), Float(h)) }
    @discardableResult func rrect(_ x: Double, _ y: Double, _ w: Double, _ h: Double, _ r: Double) -> Part { b.roundRect(Float(x), Float(y), Float(w), Float(h), Float(r)) }
    @discardableResult func circle(_ x: Double, _ y: Double, _ r: Double) -> Part { b.circle(Float(x), Float(y), Float(r)) }
    @discardableResult func oval(_ x: Double, _ y: Double, _ rx: Double, _ ry: Double, _ rot: Double = 0) -> Part { b.ellipse(Float(x), Float(y), Float(rx), Float(ry), rotate: Float(rot)) }
    @discardableResult func arc(_ x: Double, _ y: Double, _ rx: Double, _ ry: Double, _ start: Double, _ sweep: Double) -> Part { b.arc(Float(x), Float(y), Float(rx), Float(ry), Float(start), Float(sweep)) }
    private func pts(_ xy: [Double]) -> [P] { (0..<(xy.count / 2)).map { P(Float(xy[$0 * 2]), Float(xy[$0 * 2 + 1])) } }
    @discardableResult func poly(_ xy: [Double], _ closed: Bool = false) -> Part { b.points(pts(xy), closed: closed) }
    @discardableResult func smooth(_ xy: [Double], _ closed: Bool = false) -> Part { b.points(VectorBuilder.catmullRom(pts(xy), closed), closed: closed) }
    @discardableResult func dot(_ x: Double, _ y: Double, _ r: Double = 0.014, _ color: String = INK_COLOR) -> Part { circle(x, y, r).fill(color).noStroke() }
    func hatch(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ side: Double = 1) { b.hatch(Float(x1), Float(y1), Float(x2), Float(y2), side: Float(side)) }
    func coil(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ turns: Int, _ r: Double) { b.coil(Float(x1), Float(y1), Float(x2), Float(y2), turns: turns, r: Float(r)) }
    func tw(_ s: String, _ size: Double) -> Double { Double(Lb.width(SciLang.drawn(s), Float(size))) }
    func ray(_ xy: [Double], _ color: String = Sc.RAY) { b.ray(xy.map { Float($0) }, color: color) }

    @discardableResult func txt(_ x: Double, _ y: Double, _ s: String, _ size: Double = 0.055, _ color: String = INK_COLOR) -> Part { lb.c(Float(x), Float(y), s, Float(size), color == INK_COLOR ? nil : color) }
    @discardableResult func txtL(_ x: Double, _ y: Double, _ s: String, _ size: Double = 0.055, _ color: String = INK_COLOR) -> Part { lb.t(Float(x), Float(y - size * 0.52), s, Float(size), color == INK_COLOR ? nil : color) }

    func vec(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ name: String = "", _ color: String = INK_COLOR) {
        let l = hypot(x2 - x1, y2 - y1)
        if l < 0.02 { return }
        b.vec(Float(x1), Float(y1), Float(x2), Float(y2), head: 0.035, color: color == INK_COLOR ? nil : color, width: 1.2)
        if !name.isEmpty { b.arrowGroup { txt(x2 + (x2 - x1) / l * 0.05, y2 + (y2 - y1) / l * 0.05, name, 0.055, color) } }
    }
    func dim(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ name: String = "") {
        let l = hypot(x2 - x1, y2 - y1)
        if l < 0.05 { return }
        b.dim(Float(x1), Float(y1), Float(x2), Float(y2), head: 0.028)
        if !name.isEmpty { txt((x1 + x2) / 2 + (y1 - y2) / l * 0.045, (y1 + y2) / 2 + (x2 - x1) / l * 0.045, name) }
    }
    @discardableResult func box(_ cx: Double, _ cy: Double, _ w: Double, _ h: Double, _ s: String = "", _ color: String = Sc.BLOCK) -> Part {
        let r = rect(cx - w / 2, cy - h / 2, w, h).fill(color).width(1.1)
        if !s.isEmpty { txt(cx, cy, s) }
        return r
    }
    func head(_ x: Double, _ y: Double, _ dx: Double, _ dy: Double, _ color: String = INK_COLOR) { b.arrowHead(Float(x), Float(y), Float(dx), Float(dy), size: 0.035, filled: true).fill(color).width(0.6) }

    func axes(_ x: Double, _ y: Double, _ w: Double, _ h: Double, _ xl: String, _ yl: String) {
        vec(x, y, x + w, y); vec(x, y, x, y - h)
        txt(x + w, y + 0.045, xl, 0.045); txt(x, y - h - 0.035, yl, 0.045)
    }
    @discardableResult func graph(_ x: Double, _ y: Double, _ w: Double, _ h: Double, _ xm: Double, _ y0: Double, _ y1: Double, _ color: String, _ f: (Double) -> Double) -> Part {
        let n = 160
        var xy: [Double] = []
        for i in 0...n {
            let t = xm * Double(i) / Double(n)
            let q = min(max((f(t) - y0) / (y1 - y0), 0), 1)
            xy.append(x + w * Double(i) / Double(n)); xy.append(y - h * q)
        }
        return poly(xy).stroke(color).width(1.5)
    }
    func resistor(_ x1: Double, _ x2: Double, _ y: Double, _ name: String = "") {
        let m = (x1 + x2) / 2, a = 0.09
        line(x1, y, m - a, y); line(m + a, y, x2, y)
        var xy = [m - a, y]
        for i in 0..<6 { xy.append(m - a + a * 2 * (Double(i) + 0.5) / 6); xy.append(y + (i % 2 == 0 ? -0.035 : 0.035)) }
        xy += [m + a, y]
        poly(xy).width(1.2)
        if !name.isEmpty { txt(m, y - 0.075, name, 0.048) }
    }
    func resistorV(_ x: Double, _ y1: Double, _ y2: Double, _ name: String = "") {
        let m = (y1 + y2) / 2, a = 0.09
        line(x, y1, x, m - a); line(x, m + a, x, y2)
        var xy = [x, m - a]
        for i in 0..<6 { xy.append(x + (i % 2 == 0 ? -0.035 : 0.035)); xy.append(m - a + a * 2 * (Double(i) + 0.5) / 6) }
        xy += [x, m + a]
        poly(xy).width(1.2)
        if !name.isEmpty { txtL(x + 0.05, m, name, 0.048) }
    }
    func cellV(_ x: Double, _ y1: Double, _ y2: Double, _ name: String = "") {
        let m = (y1 + y2) / 2
        line(x, y1, x, m - 0.02); line(x, m + 0.02, x, y2)
        line(x - 0.07, m - 0.02, x + 0.07, m - 0.02).width(1.3); line(x - 0.035, m + 0.02, x + 0.035, m + 0.02).width(2.6)
        txt(x + 0.075, m - 0.055, "+", 0.045)
        if !name.isEmpty { txt(x - 0.12, m, name, 0.048) }
    }
    func capV(_ x: Double, _ y1: Double, _ y2: Double, _ name: String = "") {
        let m = (y1 + y2) / 2
        line(x, y1, x, m - 0.02); line(x, m + 0.02, x, y2)
        line(x - 0.07, m - 0.02, x + 0.07, m - 0.02).width(1.6); line(x - 0.07, m + 0.02, x + 0.07, m + 0.02).width(1.6)
        if !name.isEmpty { txtL(x + 0.085, m, name, 0.048) }
    }
    @discardableResult func meter(_ x: Double, _ y: Double, _ s: String, _ r: Double = 0.06, _ color: String = "#FFFFFF") -> Part { let c = circle(x, y, r).fill(color).width(1.2); txt(x, y, s, r); return c }
}

extension VectorBuilder.Part {
    @discardableResult func wd(_ w: Double) -> VectorBuilder.Part { width(Float(w)) }
    @discardableResult func op(_ a: Double) -> VectorBuilder.Part { alpha(Float(a)) }
}

struct Grip { let key: String; let x: Double; let y: Double; init(_ key: String, _ x: Double, _ y: Double) { self.key = key; self.x = x; self.y = y } }

/// Yeni fen şekillerinin tabanı: çizimin tamamı `paint`'te; hareketliler `v.time`'ı kullanır.
class SciModel: ParamModel {
    init(_ id: String, _ title: String, _ w: Double, _ h: Double, _ tags: String, _ square: Bool = false) {
        super.init(id, title, w: Float(w), h: Float(h), fit: square ? .SQUARE : .BOX, tags: tags.components(separatedBy: ", "))
    }
    override func steps(_ v: ParamValues) -> [String] { [] }
    override var labelSize: Float { 0.055 }
    func paint(_ p: Pen, _ v: ParamValues) {}
    func grips(_ v: ParamValues) -> [Grip] { [] }
    func pull(_ v: ParamValues, _ key: String, _ x: Double, _ y: Double) -> [String: Double] { [:] }
    final override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) { paint(Pen(b: b, lb: lb), v) }
    final override func handles(_ v: ParamValues) -> [ParamHandle] { grips(v).map { ParamHandle(key: $0.key, x: Float($0.x), y: Float($0.y)) } }
    final override func drag(_ v: ParamValues, _ key: String, _ x: Float, _ y: Float) -> [String: Double]? { let r = pull(v, key, Double(x), Double(y)); return r.isEmpty ? nil : r }
    func st(_ formula: String, _ v: ParamValues) -> [String] { stepsFor(formula, v) }
}

extension Collection { var isNotEmpty: Bool { !isEmpty } }
extension Double { func toInt() -> Int { isNaN ? 0 : Int(Swift.max(-2147483648, Swift.min(2147483647, rounded(.towardZero)))) } }
func tm(_ v: ParamValues) -> Double { v.time ?? 0 }
extension Array { mutating func add(_ x: Element) { append(x) }; mutating func addAll(_ x: [Element]) { append(contentsOf: x) } }
func gravP() -> ParamDef { ParamDef("g", "g", "Yer çekimi ivmesi", default: 9.8, min: 0.5, max: 30, step: 0.1, unit: "m/s²", advanced: true) }

/// v64 K13'te eklenen parametreli şekiller (Android ile aynı sırada).
let SCI_PHYSICS: [ParamModel] = SCI_MECHANICS + SCI_MATTER + SCI_ELECTRIC + SCI_WAVES
let SCI_BIOLOGY: [ParamModel] = SCI_CELL + SCI_ECOLOGY + SCI_BODY
let SCI_MODELS: [ParamModel] = SCI_PHYSICS + SCI_CHEMISTRY + SCI_BIOLOGY + SCI_ORGANS + SCI_SOLIDS + SCI_LAB + SCI_SPACE
extension Array { mutating func dropLast1() { removeLast() } }
extension String { func toDoubleOrNull() -> Double? { Double(self) }; func replace(_ a: String, _ b: String) -> String { replacingOccurrences(of: a, with: b) } }
extension String { func indexOf(_ s: String) -> Int { range(of: s).map { distance(from: startIndex, to: $0.lowerBound) } ?? -1 } }
