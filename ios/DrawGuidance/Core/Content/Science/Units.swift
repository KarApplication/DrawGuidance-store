import Foundation

/// v64 K13 (fen planı F2) şekilde gösterilen birimler (Android `Units.kt`): hesap taban birimde, gösterim seçilen birimde.
/// Kayıt anahtarı `__u:<taban>`.
enum Units {
    struct Opt { let name: String, k: Double, off: Double; init(_ name: String, _ k: Double, _ off: Double = 0) { self.name = name; self.k = k; self.off = off } }
    static let KEY = "__u:"

    private static let TABLE: [String: [Opt]] = [
        "m": [Opt("cm", 100.0), Opt("mm", 1000.0), Opt("km", 0.001)],
        "cm": [Opt("mm", 10.0), Opt("m", 0.01)],
        "mm": [Opt("cm", 0.1), Opt("m", 0.001)],
        "km": [Opt("m", 1000.0)],
        "µm": [Opt("nm", 1000.0), Opt("mm", 0.001)],
        "nm": [Opt("µm", 0.001)],
        "kg": [Opt("g", 1000.0), Opt("t", 0.001)],
        "g": [Opt("mg", 1000.0), Opt("kg", 0.001)],
        "N": [Opt("kN", 0.001), Opt("kgf", 1.0 / 9.80665)],
        "s": [Opt("ms", 1000.0), Opt("dk", 1.0 / 60.0)],
        "m/s": [Opt("km/sa", 3.6), Opt("cm/s", 100.0)],
        "°C": [Opt("K", 1.0, 273.15), Opt("°F", 1.8, 32.0)],
        "K": [Opt("°C", 1.0, -273.15), Opt("°F", 1.8, -459.67)],
        "V": [Opt("mV", 1000.0), Opt("kV", 0.001)],
        "A": [Opt("mA", 1000.0)],
        "mA": [Opt("A", 0.001)],
        "Ω": [Opt("kΩ", 0.001)],
        "kΩ": [Opt("Ω", 1000.0)],
        "W": [Opt("kW", 0.001)],
        "J": [Opt("kJ", 0.001), Opt("cal", 1.0 / 4.184)],
        "kJ": [Opt("J", 1000.0), Opt("kcal", 1.0 / 4.184)],
        "kJ/mol": [Opt("kcal/mol", 1.0 / 4.184)],
        "Pa": [Opt("kPa", 0.001)],
        "kPa": [Opt("Pa", 1000.0), Opt("atm", 1.0 / 101.325), Opt("mmHg", 7.500617)],
        "atm": [Opt("kPa", 101.325), Opt("mmHg", 760.0)],
        "mmHg": [Opt("kPa", 0.1333224), Opt("atm", 1.0 / 760.0)],
        "L": [Opt("mL", 1000.0)],
        "mL": [Opt("L", 0.001), Opt("cm³", 1.0)],
        "cm²": [Opt("m²", 0.0001)],
        "m²": [Opt("cm²", 10000.0)],
        "kg/m³": [Opt("g/cm³", 0.001)],
        "Hz": [Opt("kHz", 0.001)],
        "N/m": [Opt("N/cm", 0.01)],
    ]

    static func options(_ base: String) -> [Opt] { TABLE[base] ?? [] }
    static func chosen(_ raw: [String: String], _ base: String) -> Opt? { raw[KEY + base].flatMap { n in options(base).first { $0.name == n } } }
    static func name(_ raw: [String: String], _ base: String) -> String { chosen(raw, base)?.name ?? base }
    static func show(_ raw: [String: String], _ base: String, _ x: Double) -> Double { chosen(raw, base).map { x * $0.k + $0.off } ?? x }
    static func back(_ raw: [String: String], _ base: String, _ y: Double) -> Double { chosen(raw, base).map { (y - $0.off) / $0.k } ?? y }

    static func num(_ v: Double) -> String {
        let a = abs(v), dec = a < 1e-12 ? 0 : min(max(2 - Int(floor(log10(a))), a >= 1000 ? 0 : 1), 6)
        return ParamModel.num(v, dec)
    }
    static func shown(_ raw: [String: String], _ base: String, _ x: Double) -> String { chosen(raw, base) == nil ? ParamModel.num(x, 2) : num(show(raw, base, x)) }
    static func active(_ raw: [String: String]) -> Bool { raw.keys.contains { $0.hasPrefix(KEY) && chosen(raw, String($0.dropFirst(KEY.count))) != nil } }

    static func text(_ raw: [String: String], _ s: String) -> String {
        if !active(raw) || !s.contains(where: { $0.isASCII && $0.isNumber }) { return s }
        let bases = TABLE.keys.filter { chosen(raw, $0) != nil }.sorted { ($0.count, $1) > ($1.count, $0) }
        let pat = "(?<![\\d,.])([−-]?\\d+(?:[.,]\\d+)?)( ?)(" + bases.map { NSRegularExpression.escapedPattern(for: $0) }.joined(separator: "|") + ")(?![\\p{L}\\p{M}/·²³⁻¹⁰^\\d])"
        guard let re = try? NSRegularExpression(pattern: pat) else { return s }
        let ns = s as NSString
        var out = "", last = 0
        for m in re.matches(in: s, range: NSRange(location: 0, length: ns.length)) {
            out += ns.substring(with: NSRange(location: last, length: m.range.location - last))
            let o = chosen(raw, ns.substring(with: m.range(at: 3)))!, sep = ns.substring(with: m.range(at: 2))
            let x = Double(ns.substring(with: m.range(at: 1)).replacingOccurrences(of: ",", with: ".").replacingOccurrences(of: "−", with: "-")) ?? 0
            let head = ns.substring(to: m.range.location), diff = (head.split(separator: ";", omittingEmptySubsequences: false).last ?? "").contains("Δ")
            out += num(x * o.k + (diff ? 0 : o.off)) + (sep.isEmpty ? (o.name.hasPrefix("°") ? "" : " ") : sep) + o.name
            last = m.range.location + m.range.length
        }
        return out + ns.substring(from: last)
    }
}
