import Foundation

/// v64 K11 (fen planı Madde 6) kimyasal denklem şekli (Android `EquationModel`): denkleştirme, denetim, ok ve koşul,
/// altında element sayıları.
final class EquationModel: ParamModel {
    static let shared = EquationModel()
    private static let DEFAULT = "CH4 + O2 -> CO2 + H2O"
    private init() {
        super.init("sci.chem.equation", "Kimyasal denklem", w: 2.4, h: 0.8,
                   tags: ["denklem", "tepkime", "denkleştirme", "katsayı", "kütlenin korunumu", "kimya", "formül"])
    }
    private static let D = [ParamDef("equation", "", "Denklem", kind: .TEXT, defaultText: DEFAULT)]
    override var defs: [ParamDef] { Self.D }

    override func editText(_ raw: [String: String]?) -> String { values(raw).text("equation") }

    private var cache: [String: Equation.Result] = [:]
    private let lock = NSLock()

    func result(_ text: String) -> Equation.Result? {
        lock.lock(); defer { lock.unlock() }
        if let r = cache[text] { return r }
        guard let r = Equation.trySolve(text).0 else { return nil }
        if cache.count > 32 { cache.removeAll() }
        cache[text] = r
        return r
    }

    override func apply(_ raw: [String: String]?, _ text: String) -> ParamApply {
        let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
        let (res, err) = Equation.trySolve(t)
        guard res != nil else { return .failed(ParamError(code: .CHEMISTRY, detail: err?.description ?? "", chem: err ?? ChemError(code: .SYNTAX))) }
        var out = raw ?? [:]
        out["equation"] = t
        return .ok(out)
    }

    override func label(_ v: ParamValues) -> [String] { [] }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        guard let r = result(v.text("equation")) ?? result(Self.DEFAULT) else { return }
        struct Tok { let text: String; let state: String?; var arrow = false }
        var toks: [Tok] = []
        func side(_ list: [Equation.Species], _ off: Int) {
            for (i, s) in list.enumerated() {
                if i > 0 { toks.append(Tok(text: "+", state: nil)) }
                let c = r.coefs[off + i]
                toks.append(Tok(text: (c == 1 ? "" : "\(c)") + s.pretty(), state: s.state))
            }
        }
        side(r.left, 0)
        toks.append(Tok(text: "", state: nil, arrow: true))
        side(r.right, r.left.count)
        let gap: Float = 0.18, arrowLen: Float = 1.6, stateScale: Float = 0.55
        func unitWidth(_ t: Tok) -> Float { t.arrow ? arrowLen : Lb.width(t.text, 1) + (t.state.map { Lb.width("(\($0))", stateScale) } ?? 0) }
        let total = toks.reduce(Float(0)) { $0 + unitWidth($1) } + gap * Float(toks.count - 1)
        let size = min(0.2, (w - 0.12) / total)
        let y: Float = 0.34
        var x = (w - total * size) / 2
        for t in toks {
            let tw = unitWidth(t) * size
            if t.arrow {
                if r.parsed.arrow == "⇌" {
                    b.line(x, y - size * 0.12, x + tw, y - size * 0.12).width(1.2).tag("arrow")
                    b.line(x + tw, y - size * 0.12, x + tw - size * 0.25, y - size * 0.3).width(1.2)
                    b.line(x, y + size * 0.12, x + tw, y + size * 0.12).width(1.2)
                    b.line(x, y + size * 0.12, x + size * 0.25, y + size * 0.3).width(1.2)
                } else {
                    b.arrow(x, y, x + tw, y, head: size * 0.28).width(1.3).tag("arrow")
                }
                if let c = r.parsed.condition { lb.c(x + tw / 2, y - size * 0.6, c, size * 0.55).tag("condition") }
            } else {
                let main = Lb.width(t.text, size)
                lb.c(x + main / 2, y, t.text, size).tag(t.text == "+" ? "plus" : "species")
                if let st = t.state {
                    lb.c(x + main + Lb.width("(\(st))", size * stateScale) / 2, y + size * 0.3, "(\(st))", size * stateScale, "#607D8B").tag("state")
                }
            }
            x += tw + gap * size
        }
        let table = r.atomTable().map { "\($0.0): \($0.1) = \($0.2)" }.joined(separator: "   ")
        lb.c(w / 2, 0.66, table, min(0.075, (w - 0.1) / max(Lb.width(table, 1), 0.01)), "#607D8B").tag("atoms")
    }
}
