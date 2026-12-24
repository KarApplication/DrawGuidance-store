import Foundation

// v46 (4) yazılan elemente göre yeniden çizilen element şekilleri (Android `ParamElements.kt`).

class ElementModel: ParamModel {
    private let defaultZ: Int

    init(_ id: String, _ title: String, w: Float, h: Float, fit: Fit, tags: [String], defaultZ: Int) {
        self.defaultZ = defaultZ
        super.init(id, title, w: w, h: h, fit: fit, tags: tags + ["element", "formül", "kimya"])
    }

    private lazy var _defs = [
        ParamDef("z", "Z", "Atom numarası", kind: .INT, default: Double(defaultZ), min: 1, max: 118, step: 1),
        // v64 K12 iyon yükü ve izotop kütle numarası (0: en yaygın)
        ParamDef("q", "q", "Yük", kind: .INT, default: 0, min: -4, max: 8, step: 1, advanced: true),
        ParamDef("A", "A", "Kütle numarası", kind: .INT, default: 0, min: 0, max: 300, step: 1, advanced: true),
    ]
    override var defs: [ParamDef] { _defs }

    func element(_ v: ParamValues) -> PtElement { PeriodicTable[Int(v.num("z"))] ?? PeriodicTable[defaultZ]! }

    func charge(_ v: ParamValues) -> Int { min(Int(v.num("q")), element(v).z) }
    private func isotope(_ v: ParamValues) -> Int? { let a = Int(v.num("A")); return a >= element(v).z ? a : nil }
    func massNumber(_ v: ParamValues) -> Int { isotope(v) ?? element(v).massNumber }

    /// v64 K12 iyonun katmanları: katyonda dış katmandan alınır, anyonda dış katmana eklenir.
    func ionShells(_ v: ParamValues) -> [Int] {
        var sh = element(v).shells
        var q = charge(v)
        if q < 0 { sh[sh.count - 1] -= q }
        while q > 0, let last = sh.last {
            let take = min(q, last)
            sh[sh.count - 1] -= take; q -= take
            if sh.last == 0 { sh.removeLast() }
        }
        return sh.isEmpty ? [0] : sh
    }

    func pretty(_ v: ParamValues) -> String {
        let sup = Array("⁰¹²³⁴⁵⁶⁷⁸⁹")
        func up(_ n: Int) -> String { String(String(n).map { sup[Int(String($0))!] }) }
        let q = charge(v)
        let c = q == 0 ? "" : (abs(q) == 1 ? "" : up(abs(q))) + (q > 0 ? "⁺" : "⁻")
        return (isotope(v).map(up) ?? "") + element(v).symbol + c
    }

    override func editText(_ raw: [String: String]?) -> String {
        let v = values(raw), a = isotope(v), q = charge(v)
        let c = q == 0 ? "" : (a != nil ? "^" : "") + (abs(q) == 1 ? "" : String(abs(q))) + (q > 0 ? "+" : "-")
        return element(v).symbol + (a.map { "-\($0)" } ?? "") + c
    }

    /// v64 K12 iyon/izotop yazımı → (element, kütle numarası (0: yok), yük).
    static func parseIon(_ text: String) -> (PtElement, Int, Int)? {
        let sup = Array("⁰¹²³⁴⁵⁶⁷⁸⁹")
        let t = String(text.trimmingCharacters(in: .whitespaces).map { c -> Character in
            if let i = sup.firstIndex(of: c) { return Character(String(i)) }
            return c == "⁺" ? "+" : c == "⁻" ? "-" : c
        })
        guard let re = try? NSRegularExpression(pattern: "^(\\d+)?\\s*([\\p{L}\\p{M}]+)\\s*(?:-\\s*(\\d+))?\\s*(\\^?\\d*[+-])?$"),
              let m = re.firstMatch(in: t, range: NSRange(t.startIndex..., in: t)) else { return nil }
        func g(_ i: Int) -> String { Range(m.range(at: i), in: t).map { String(t[$0]) } ?? "" }
        guard let el = PeriodicTable.find(g(2)) else { return nil }
        let a = Int(g(1).isEmpty ? g(3) : g(1)) ?? 0
        var ch = g(4)
        if ch.hasPrefix("^") { ch.removeFirst() }
        let q = ch.isEmpty ? 0 : (Int(ch.dropLast()) ?? 1) * (ch.last == "+" ? 1 : -1)
        if a == 0 && q == 0 { return nil }
        return (el, a, q)
    }

    override func apply(_ raw: [String: String]?, _ text: String) -> ParamApply {
        // "Z = 11" ya da yalın "11", "Na", "sodyum"
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        var t = trimmed
        if let r = trimmed.range(of: "^[Zz]\\s*=\\s*(.+)$", options: .regularExpression) {
            let s = String(trimmed[r])
            if let eq = s.firstIndex(of: "=") { t = s[s.index(after: eq)...].trimmingCharacters(in: .whitespaces) }
        }
        if let e = PeriodicTable.find(t) { return .ok(withValue(withValue(withValue(raw, "z", Double(e.z)), "q", 0), "A", 0)) }
        if let ion = Self.parseIon(t) {
            let (el, a, q) = ion
            if q > el.z { return .failed(ParamError(code: .OUT_OF_RANGE, detail: "q", key: "q")) }
            if a != 0 && (a < el.z || a > 300) { return .failed(ParamError(code: .OUT_OF_RANGE, detail: "A", key: "A")) }
            return .ok(withValue(withValue(withValue(raw, "z", Double(el.z)), "q", Double(q)), "A", Double(a)))
        }
        return super.apply(raw, text)
    }
}

/// Periyodik tablo hücresi.
final class PeriodicCellModel: ElementModel {
    static let shared = PeriodicCellModel()
    private init() {
        super.init("sci.chem.periodic_cell", "Periyodik tablo hücresi", w: 0.9, h: 1, fit: .BOX,
                   tags: ["periyodik tablo", "atom numarası", "kütle numarası", "sembol"], defaultZ: 6)
    }
    override func label(_ v: ParamValues) -> [String] { [element(v).kind.title] }
    override var labelRight: Bool { true }
    override var labelSize: Float { 0.045 }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let e = element(v)
        b.roundRect(0.05, 0.1, 0.8, 0.85, 0.04).fill(e.kind.color).width(1.5).tag("cell")
        lb.t(0.11, 0.15, "\(e.z)", 0.12).tag("z")
        let symSize: Float = e.symbol.count > 1 ? 0.3 : 0.36
        lb.c(0.45, 0.49, e.symbol, symSize).tag("symbol")
        let nameSize = min(0.1, 0.62 / Float(max(1, e.name.count)) / 0.56)
        lb.c(0.45, 0.75, e.name, nameSize).tag("name")
        let mass = e.stable ? ParamModel.num(e.mass, 3) : "(\(e.massNumber))"
        lb.c(0.45, 0.87, mass, 0.085).tag("mass")
    }
}

/// Bohr atom modeli.
final class BohrAtomModel: ElementModel {
    static let shared = BohrAtomModel()
    private init() {
        super.init("sci.chem.bohr_atom", "Bohr atom modeli", w: 1, h: 1, fit: .SQUARE,
                   tags: ["atom", "elektron", "çekirdek", "katman", "yörünge", "proton", "nötron"], defaultZ: 11)
    }
    override func label(_ v: ParamValues) -> [String] {
        ["\(pretty(v)): \(ionShells(v).map(String.init).joined(separator: ", "))"]
    }
    override var labelSize: Float { 0.06 }

    /// v64 K13 (F6) elektronlar döner: iç katman hızlı; bir turda her katman tam sayıda dolanır.
    override func motionPeriod(_ v: ParamValues) -> Double? { ionShells(v).reduce(0, +) > 0 ? 8 : nil }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let e = element(v)
        let shells = ionShells(v)
        let c: Float = 0.5, nucR: Float = 0.085, outer: Float = 0.41
        let gap = (outer - nucR - 0.03) / Float(shells.count)
        let radii = shells.indices.map { nucR + 0.03 + gap * Float($0 + 1) }
        for r in radii { b.circle(c, c, r).width(0.9).tag("shell") }
        b.circle(c, c, nucR).fill("#FFCDD2").width(1).tag("nucleus")
        lb.c(c, c - 0.025, "\(e.z)p", 0.042, "#C62828")
        lb.c(c, c + 0.03, "\(massNumber(v) - e.z)n", 0.042, "#455A64")
        for k in shells.indices {
            let n = shells[k]
            if n == 0 { continue }
            let r = radii[k]
            let turn = v.time.map { Float(-360 * $0 / 8 * Double(shells.count - k)) } ?? 0
            let er = min(0.022, (2 * Float.pi * r / Float(n)) * 0.32)
            for i in 0..<n {
                let p = onCircle(c, c, r, -90 + 360 * Float(i) / Float(n) + Float(k) * 17 + turn)
                b.circle(p.x, p.y, er).fill(Sc.BLUE).width(0.6).tag("electron")
            }
        }
        lb.c(c, 0.96, e.name, 0.05)
    }
}
