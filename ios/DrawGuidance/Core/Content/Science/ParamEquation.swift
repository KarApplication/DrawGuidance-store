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
    /// v64 K13 görünümler: formüller, formül + molekül çizimi, iyonik ve net iyonik denklem.
    static let FORMULAS = "eq_formulas"
    static let STRUCTURES = "eq_structures"
    static let IONIC = "eq_ionic"
    static let NET = "eq_net"

    private static let D = [
        ParamDef("equation", "", "Denklem", kind: .TEXT, defaultText: DEFAULT),
        ParamDef("view", "", "Görünüm", kind: .TEXT, defaultText: FORMULAS, choices: [FORMULAS, STRUCTURES, IONIC, NET]),
    ]
    override var defs: [ParamDef] { Self.D }

    override func choicesFor(_ d: ParamDef, _ v: ParamValues) -> [String] {
        if d.key != "view" { return d.choices }
        guard let r = result(v.text("equation")) else { return [Self.FORMULAS] }
        return d.choices.filter { c in
            c == Self.FORMULAS || (c == Self.STRUCTURES ? (r.left + r.right).contains { molecule($0) != nil } : Ionic.of(r) != nil)
        }
    }

    override func notes(_ v: ParamValues) -> [String] {
        let view = v.text("view")
        if view != Self.IONIC && view != Self.NET { return [] }
        guard let r = result(v.text("equation")), let i = Ionic.of(r) else { return ["EQ_NOT_IONIC"] }
        return (i.assumed ? ["EQ_STATES_ASSUMED"] : []) + (i.noReaction ? ["EQ_NO_NET"] : [])
    }

    private var molecules: [String: Molecule?] = [:]

    /// Türün çizilebilen molekülü (yüklü iyon ve okunamayan formülde nil).
    private func molecule(_ s: Equation.Species) -> Molecule? {
        if s.formula == "e" || s.charge != 0 { return nil }
        lock.lock(); defer { lock.unlock() }
        if let hit = molecules[s.formula] { return hit }
        var m: Molecule?
        if s.counts.count == 1, let one = s.counts.first, one.value == 1 { m = Molecule([Atom(one.key)]) }
        else if let x = (Ionic.model(s.formula) ?? Chem.tryRead(s.formula).0?.mol)?.explicitH(), x.atoms.count <= 60 { m = x }
        molecules[s.formula] = .some(m)
        return m
    }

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
        let view = v.text("view")
        let ionic = view == Self.IONIC || view == Self.NET ? Ionic.of(r) : nil
        if let ionic {
            let net = view == Self.NET && !ionic.noReaction
            line(b, lb, r, (net ? ionic.netLeft : ionic.left).map(tok), (net ? ionic.netRight : ionic.right).map(tok), 0.34)
            footer(lb, view == Self.NET && ionic.noReaction ? MoleculeInfo.name("nonet") : spectators(ionic))
        } else if view == Self.STRUCTURES && drawStructures(b, lb, r) {
            footer(lb, atoms(r), 0.74)
        } else {
            func terms(_ list: [Equation.Species], _ off: Int) -> [Tok] { list.enumerated().map { Tok(text: coef(r.coefs[off + $0.offset]) + $0.element.pretty(), state: $0.element.state) } }
            line(b, lb, r, terms(r.left, 0), terms(r.right, r.left.count), 0.34)
            footer(lb, atoms(r))
        }
    }

    private struct Tok { let text: String; let state: String?; var arrow = false; var color: String? = nil }

    private func coef(_ c: Int) -> String { c == 1 ? "" : "\(c)" }
    /// Seyirci iyonlar gri.
    private func tok(_ t: Ionic.Term) -> Tok { Tok(text: coef(t.coef) + t.pretty(), state: t.state, color: t.spectator ? "#9E9E9E" : nil) }
    private func spectators(_ i: Ionic.Result) -> String {
        i.spectators.isEmpty ? "" : MoleculeInfo.name("spectators") + ": " + i.spectators.map { $0.pretty() }.joined(separator: ", ")
    }
    private func atoms(_ r: Equation.Result) -> String { r.atomTable().map { "\($0.0): \($0.1) = \($0.2)" }.joined(separator: "   ") }

    private func footer(_ lb: Lb, _ text: String, _ y: Float = 0.66) {
        if !text.isEmpty { lb.c(w / 2, y, text, min(0.075, (w - 0.1) / max(Lb.width(text, 1), 0.01)), "#607D8B").tag("atoms") }
    }

    private func arrow(_ b: VectorBuilder, _ lb: Lb, _ r: Equation.Result, _ x: Float, _ y: Float, _ tw: Float, _ size: Float) {
        if r.parsed.arrow == "⇌" {
            b.line(x, y - size * 0.12, x + tw, y - size * 0.12).width(1.2).tag("arrow")
            b.line(x + tw, y - size * 0.12, x + tw - size * 0.25, y - size * 0.3).width(1.2)
            b.line(x, y + size * 0.12, x + tw, y + size * 0.12).width(1.2)
            b.line(x, y + size * 0.12, x + size * 0.25, y + size * 0.3).width(1.2)
        } else {
            b.arrow(x, y, x + tw, y, head: size * 0.28).width(1.3).tag("arrow")
        }
        if let c = r.parsed.condition { lb.c(x + tw / 2, y - size * 0.6, c, size * 0.55).tag("condition") }
    }

    /// Denklem satırı: kutuya sığan en büyük yazıyla; uzunsa iki satır (altta ok ve ürünler).
    private func line(_ b: VectorBuilder, _ lb: Lb, _ r: Equation.Result, _ left: [Tok], _ right: [Tok], _ y: Float) {
        func side(_ list: [Tok]) -> [Tok] { list.enumerated().flatMap { $0.offset > 0 ? [Tok(text: "+", state: nil), $0.element] : [$0.element] } }
        let l = side(left), rr = [Tok(text: "", state: nil, arrow: true)] + side(right)
        let gap: Float = 0.18, arrowLen: Float = 1.6, stateScale: Float = 0.55
        func unitWidth(_ t: Tok) -> Float { t.arrow ? arrowLen : Lb.wide(t.text, 1) + (t.state.map { Lb.wide("(\($0))", stateScale) } ?? 0) }
        func total(_ t: [Tok]) -> Float { t.reduce(Float(0)) { $0 + unitWidth($1) } + gap * Float(t.count - 1) }
        let rows = (w - 0.12) / total(l + rr) >= 0.105 ? [l + rr] : [l, rr]
        let size = min(rows.count == 1 ? 0.2 : 0.15, (w - 0.12) / rows.map(total).max()!)
        for (k, row) in rows.enumerated() {
            let ry = rows.count == 1 ? y : y + Float(k * 2 - 1) * 0.13
            var x = (w - total(row) * size) / 2
            for t in row {
                let tw = unitWidth(t) * size
                if t.arrow { arrow(b, lb, r, x, ry, tw, size) } else {
                    lb.c(x + Lb.width(t.text, size) / 2, ry, t.text, size, t.color).tag(t.text == "+" ? "plus" : "species")
                    if let st = t.state {
                        let ss = size * stateScale
                        lb.c(x + Lb.wide(t.text, size) + Lb.width("(\(st))", ss) / 2, ry + size * 0.3, "(\(st))", ss, "#607D8B").tag("state")
                    }
                }
                x += tw + gap * size
            }
        }
    }

    /// Her türün üstünde top-çubuk modeli (aynı ölçekte), altında katsayılı formül; hiç model yoksa false.
    private func drawStructures(_ b: VectorBuilder, _ lb: Lb, _ r: Equation.Result) -> Bool {
        let all = r.left + r.right
        let models = all.map { molecule($0).map { MiniMolecule($0) } }
        if !models.contains(where: { $0 != nil }) { return false }
        let plus: Float = 0.1, arrowW: Float = 0.26
        let slot = (w - 0.08 - plus * Float(all.count - 2) - arrowW) / Float(all.count)
        let s = min(models.compactMap { $0 }.map { min((slot - 0.02) / $0.width, 0.42 / $0.height) }.min()!, 0.09)
        let texts = all.indices.map { coef(r.coefs[$0]) + all[$0].pretty() }
        let size = min(0.13, texts.map { (slot - 0.01) / Lb.wide($0, 1) }.min()!)
        var x: Float = 0.04
        let my: Float = 0.27, ty: Float = 0.58
        for i in all.indices {
            if i == r.left.count { arrow(b, lb, r, x + 0.03, my, arrowW - 0.06, 0.13); x += arrowW }
            else if i > 0 { lb.c(x + plus / 2, my, "+", 0.12).tag("plus"); x += plus }
            models[i]?.draw(b, lb, x + slot / 2, my, s)
            let t = texts[i]
            lb.c(x + (slot - Lb.wide(t, size) + Lb.width(t, size)) / 2, ty, t, size).tag("species")
            x += slot
        }
        return true
    }
}

/// v64 K13 verilen merkez ve ölçekle küçük top-çubuk modeli (denklemde, bütün türler aynı ölçekte).
struct MiniMolecule {
    private let m: Molecule
    private let rad: [Double]
    private let p: [Embed3D.V]
    private let x0: Double, x1: Double, y0: Double, y1: Double
    var width: Float { Float(x1 - x0) }
    var height: Float { Float(y1 - y0) }

    init(_ m: Molecule) {
        self.m = m
        let rad: [Double] = m.atoms.map { (a: Atom) -> Double in let r: Double = Elements[a.el]?.radius ?? 0.7; return 0.2 + 0.3 * r }
        let raw = Embed3D.embed(m)
        let q = Self.pack(m, rad, Embed3D.planar(raw) ? raw : Embed3D.view(raw, 22, 16))
        self.rad = rad; p = q
        var a = Double.infinity, b = -Double.infinity, c = Double.infinity, d = -Double.infinity
        for i in q.indices {
            a = min(a, q[i].x - rad[i]); b = max(b, q[i].x + rad[i])
            c = min(c, q[i].y - rad[i]); d = max(d, q[i].y + rad[i])
        }
        x0 = a; x1 = b; y0 = c; y1 = d
    }

    /// Ayrı parçalar (iyonlar) yan yana sıkışık dizilir; üçten çoksa iki sıra.
    private static func pack(_ m: Molecule, _ rad: [Double], _ q: [Embed3D.V]) -> [Embed3D.V] {
        let parts = m.components()
        if parts.count < 2 { return q }
        var out = q
        let perRow = parts.count > 3 ? (parts.count + 1) / 2 : parts.count
        var x = 0.0
        for (k, c) in parts.enumerated() {
            let r = k / perRow
            if k % perRow == 0 { x = 0 }
            let a = c.map { q[$0].x - rad[$0] }.min()!, b = c.map { q[$0].x + rad[$0] }.max()!
            let low: Double = c.map { q[$0].y - rad[$0] }.min()!, high: Double = c.map { q[$0].y + rad[$0] }.max()!
            let my: Double = (low + high) / 2, shift: Double = x - a + (r % 2 == 1 ? 0.35 : 0), down: Double = my + Double(r) * 1.5
            for i in c { out[i] = Embed3D.V(q[i].x + shift, q[i].y - down, q[i].z) }
            x += b - a + 0.1
        }
        return out
    }

    func draw(_ b: VectorBuilder, _ lb: Lb, _ cx: Float, _ cy: Float, _ s: Float) {
        let mx = (x0 + x1) / 2, my = (y0 + y1) / 2
        func at(_ i: Int) -> P { P(cx + Float((p[i].x - mx) * Double(s)), cy - Float((p[i].y - my) * Double(s))) }
        func depth(_ k: Int) -> Double { p[m.bonds[k].a].z + p[m.bonds[k].b].z }
        for k in m.bonds.indices.sorted(by: { depth($0) != depth($1) ? depth($0) < depth($1) : $0 < $1 }) {
            let bd = m.bonds[k]
            let a = at(bd.a), c = at(bd.b), u = sciUnit(c.x - a.x, c.y - a.y)
            for j in 0..<bd.order {
                let o = (Float(j) - Float(bd.order - 1) / 2) * s * 0.14
                b.bar(a.x - u.y * o, a.y + u.x * o, c.x - u.y * o, c.y + u.x * o, s * (bd.order == 1 ? 0.07 : 0.045)).fill("#B8BEC6").width(0.6).tag("bond")
            }
        }
        for i in m.atoms.indices.sorted(by: { p[$0].z != p[$1].z ? p[$0].z < p[$1].z : $0 < $1 }) {
            let c = at(i), r = Float(rad[i] * Double(s)), col = Elements[m.atoms[i].el]?.color ?? "#9E9E9E"
            b.circle(c.x, c.y, r).fill(col).width(0.8).tag("atom:\(i)")
            let v = Int(col.dropFirst(), radix: 16) ?? 0
            let light = 0.299 * Double((v >> 16) & 255) + 0.587 * Double((v >> 8) & 255) + 0.114 * Double(v & 255) > 150
            lb.c(c.x, c.y + r * 0.04, m.atoms[i].el, r * 0.95, light ? nil : "#FFFFFF").tag("atomText")
        }
    }
}
