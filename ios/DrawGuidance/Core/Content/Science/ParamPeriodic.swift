import Foundation

/// v64 K12 (fen planı Madde 5) tam periyodik tablo (Android `PeriodicTableModel`).
final class PeriodicTableModel: ParamModel {
    static let shared = PeriodicTableModel()
    static let KIND = "kind", EN = "en"
    private init() {
        super.init("sci.chem.periodic_table", "Periyodik tablo", w: 2.0, h: 1.3,
                   tags: ["periyodik tablo", "element", "grup", "periyot", "blok", "elektronegatiflik", "elektron dizilimi", "kimya"])
    }
    private static let D = [
        ParamDef("highlight", "", "Vurgu", kind: .TEXT, defaultText: ""),
        ParamDef("color", "", "Renk", kind: .TEXT, defaultText: KIND, choices: [KIND, EN]),
    ]
    override var defs: [ParamDef] { Self.D }
    override func editText(_ raw: [String: String]?) -> String { values(raw).text("highlight") }

    enum Pick { case one(PtElement), group(Int), period(Int), block(Character) }

    static func pick(_ text: String) -> Pick? {
        let t = text.trimmingCharacters(in: .whitespaces).lowercased()
        if t.isEmpty { return nil }
        func num(_ pattern: String) -> Int? {
            guard let r = t.range(of: pattern, options: .regularExpression) else { return nil }
            return Int(String(t[r]).filter { $0.isNumber })
        }
        if let g = num("^(g|grup|group|gr)\\\\s*:?\\\\s*[0-9]{1,2}$"), (1...18).contains(g) { return .group(g) }
        if let p = num("^(p|periyot|period)\\\\s*:?\\\\s*[0-9]$"), (1...7).contains(p) { return .period(p) }
        if t.range(of: "^[spdf]( *-? *(blok|block))?$", options: .regularExpression) != nil { return .block(t.first!) }
        return PeriodicTable.find(text).map { .one($0) }
    }

    private static func lit(_ p: Pick?, _ e: PtElement) -> Bool {
        guard let p else { return true }
        switch p {
        case .one(let x): return x.z == e.z
        case .group(let g): return PeriodicTable.position(e.z).0 == g
        case .period(let n): return PeriodicTable.position(e.z).1 == n
        case .block(let b): return PeriodicTable.block(e.z) == b
        }
    }

    override func apply(_ raw: [String: String]?, _ text: String) -> ParamApply {
        let t = text.trimmingCharacters(in: .whitespaces)
        if !t.isEmpty && Self.pick(t) == nil { return .failed(ParamError(code: .NO_MATCH, detail: t)) }
        var out = raw ?? [:]
        out["highlight"] = t
        return .ok(out)
    }

    override func label(_ v: ParamValues) -> [String] {
        guard case .one(let e)? = Self.pick(v.text("highlight")) else { return [] }
        let en = PeriodicTable.electronegativity(e.z)
        return ["\(e.symbol) — \(e.name)", "Z = \(e.z); A = \(ParamModel.num(e.mass, 2))",
                PeriodicTable.configuration(e.z) + (en > 0 ? "; EN = \(ParamModel.num(en, 2))" : "")]
    }
    override var labelRight: Bool { true }
    override var labelSize: Float { 0.05 }

    private static let CW: Float = 0.105, X0: Float = 0.055, Y0: Float = 0.24

    static func cellAt(_ z: Int) -> (Float, Float) {
        let (g, p) = PeriodicTable.position(z)
        if g == 0 {
            let row: Float = p == 6 ? 0 : 1
            let start = p == 6 ? 57 : 89
            return (X0 + Float(2 + z - start) * CW, Y0 + 7.35 * CW + row * CW)
        }
        return (X0 + Float(g - 1) * CW, Y0 + Float(p - 1) * CW)
    }

    private static func heat(_ en: Double) -> String {
        if en <= 0 { return "#ECEFF1" }
        let t = min(max((en - 0.7) / (3.98 - 0.7), 0), 1)
        let a = [0xE3, 0xF2, 0xFD], b = [0xC6, 0x28, 0x28]
        return "#" + (0..<3).map { String(format: "%02X", Int(Double(a[$0]) + Double(b[$0] - a[$0]) * t)) }.joined()
    }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        let p = Self.pick(v.text("highlight"))
        let mode = v.text("color") == Self.EN ? Self.EN : Self.KIND
        let CW = Self.CW, X0 = Self.X0, Y0 = Self.Y0
        var single = false
        if case .one? = p { single = true }
        for e in PeriodicTable.all {
            let (x, y) = Self.cellAt(e.z)
            let on = Self.lit(p, e)
            let fill = mode == Self.EN ? Self.heat(PeriodicTable.electronegativity(e.z)) : e.kind.color
            let cell = b.rect(x, y, CW * 0.94, CW * 0.94).fill(fill).width(single && on ? 1.8 : 0.5).tag("cell:\(e.z)")
            if !on { cell.alpha(0.25) }
            let zt = lb.t(x + 0.006, y + 0.004, String(e.z), 0.018)
            let st = lb.c(x + CW * 0.47, y + CW * 0.56, e.symbol, 0.042)
            if !on { zt.alpha(0.3); st.alpha(0.3) }
        }
        for g in 1...18 { lb.c(X0 + Float(g - 1) * CW + CW * 0.47, Y0 - 0.025, String(g), 0.022, "#78909C") }
        for pp in 1...7 { lb.c(X0 - 0.03, Y0 + Float(pp - 1) * CW + CW * 0.47, String(pp), 0.022, "#78909C") }
        lb.c(X0 + 2 * CW + CW * 0.47, Y0 + 5 * CW + CW * 0.47, "*", 0.04, "#78909C")
        lb.c(X0 + 2 * CW + CW * 0.47, Y0 + 6 * CW + CW * 0.47, "**", 0.04, "#78909C")
        lb.c(X0 + CW + CW * 0.47, Y0 + 7.35 * CW + CW * 0.47, "*", 0.04, "#78909C")
        lb.c(X0 + CW + CW * 0.47, Y0 + 8.35 * CW + CW * 0.47, "**", 0.04, "#78909C")
    }
}
