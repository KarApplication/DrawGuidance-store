import Foundation

// v45 (8) formülden çizilen molekül şekilleri (Android `ParamChemistry.kt`).

/// Molekül görünümleri (kayıtta saklanan anahtarlar).
enum MolView {
    static let STRUCTURAL = "structural"
    static let CONDENSED = "condensed"
    static let SKELETAL = "skeletal"
    static let BALL = "3d"
    // v64 K13 (Madde 3)
    static let LEWIS = "lewis"
    static let WEDGE = "wedge"
    static let CPK = "cpk"
    static let WIRE = "wire"
    static let NEWMAN = "newman"
    static let FISCHER = "fischer"
    static let HAWORTH = "haworth"
    static let all = [STRUCTURAL, CONDENSED, SKELETAL, LEWIS, WEDGE, BALL, CPK, WIRE, NEWMAN, FISCHER, HAWORTH]
    /// v64 K13 yalnız uygun moleküllerde gösterilen izdüşümler.
    static let projections = [NEWMAN, FISCHER, HAWORTH]

    /// v64 K13 açılıp kapanan bilgi katmanları (kayıt anahtarları).
    static let NUMBERS = "numbers"
    static let GROUPS = "groups"
    static let GEOMETRY = "geometry"
    static let POLARITY = "polarity"
    static let COMPOSITION = "composition"
    static let STEREO = "stereo"
    static let layers = [NUMBERS, GROUPS, GEOMETRY, POLARITY, COMPOSITION, STEREO]
}

final class MoleculeModel: ParamModel {
    static let STRUCTURE = "structure"
    static let DIHEDRAL = "dihedral"
    static let ANOMER = "anomer"
    private static let ATOM_LAYERS: Set<String> = [MolView.NUMBERS, MolView.POLARITY, MolView.STEREO]

    /// v64 K13 görünüm bu moleküle uygulanabilir mi.
    private func fits(_ view: String, _ m: Molecule) -> Bool {
        switch view {
        case MolView.NEWMAN: return MolProject.newman(m) != nil
        case MolView.FISCHER: return MolProject.fischer(m) != nil
        case MolView.HAWORTH: return Stereo.form(m)?.ring != nil
        default: return true
        }
    }

    private func viewOf(_ v: ParamValues) -> String { MolView.all.contains(v.text("view")) ? v.text("view") : defaultView }

    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool {
        if d.key == Self.DIHEDRAL { return viewOf(v) == MolView.NEWMAN && result(v).map { fits(MolView.NEWMAN, $0.mol) } == true }
        if d.key == Self.ANOMER { return viewOf(v) == MolView.HAWORTH && result(v).map { fits(MolView.HAWORTH, $0.mol) } == true }
        if Self.ATOM_LAYERS.contains(d.key) { return !MolView.projections.contains(viewOf(v)) }
        return true
    }

    override func choicesFor(_ d: ParamDef, _ v: ParamValues) -> [String] {
        if d.key != "view" { return d.choices }
        let m = result(v)?.mol
        return d.choices.filter { c in !MolView.projections.contains(c) || (m.map { fits(c, $0) } ?? false) }
    }
    private let defaultFormula: String
    private let defaultView: String

    init(_ id: String, _ title: String, _ defaultFormula: String, _ defaultView: String, w: Float, h: Float, fit: Fit = .BOX, tags: [String]) {
        self.defaultFormula = defaultFormula
        self.defaultView = defaultView
        super.init(id, title, w: w, h: h, fit: fit, tags: tags + ["molekül", "formül", "kimya"])
    }

    private lazy var _defs = [
        ParamDef("formula", "", "Formül", kind: .TEXT, defaultText: defaultFormula),
        ParamDef("view", "", "Görünüm", kind: .TEXT, defaultText: defaultView, choices: MolView.all),
        // v64 K13 "Başka yapı": kapalı formülün seçilen yapısı (SMILES); boşsa formülden okunan yapı
        ParamDef(Self.STRUCTURE, "", "Yapı", kind: .TEXT, advanced: true),
    ] + MolView.layers.map { ParamDef($0, "", $0, kind: .TEXT, choices: [$0]) } + [ // tek seçenekli metin: aç/kapa
        // v64 K13 izdüşüm ayarları
        ParamDef(Self.DIHEDRAL, "φ", "Dönme açısı", kind: .ANGLE, default: 180, min: 0, max: 360, step: 15, unit: "°"),
        ParamDef(Self.ANOMER, "", "Anomer", kind: .TEXT, defaultText: "beta", choices: ["alpha", "beta"]),
    ]
    override var defs: [ParamDef] { _defs }

    override func editText(_ raw: [String: String]?) -> String { values(raw).text("formula") }

    private static var cache: [String: ChemResult?] = [:]
    private static let lock = NSLock()

    /// Formül → okuma sonucu (son okunanlar önbellekte).
    func result(_ formula: String, smiles: Bool = false) -> ChemResult? {
        let key = smiles ? "=" + formula : formula
        if let hit = Self.lock.withLock({ Self.cache[key] }) { return hit }
        let r = smiles ? Chem.readSmiles(formula) : Chem.tryRead(formula).0
        Self.store(key, r)
        return r
    }

    private static func store(_ key: String, _ r: ChemResult?) {
        lock.withLock {
            if cache.count >= 64 { cache.removeAll() }
            cache[key] = .some(r)
        }
    }

    /// v64 K13 seçilen yapı (kapalı formülü tutuyorsa) ya da formülün okunan yapısı.
    func result(_ v: ParamValues) -> ChemResult? {
        guard let base = result(v.text("formula")) else { return nil }
        let chosen = v.text(Self.STRUCTURE)
        guard !chosen.isEmpty, let r = result(chosen, smiles: true), r.mol.hill() == base.mol.hill() else { return base }
        var warn = base.warnings.filter { $0 != .EXAMPLE_ISOMER }
        if r.known == nil { warn.append(.EXAMPLE_ISOMER) }
        return ChemResult(mol: r.mol, input: base.input, known: r.known, example: r.known == nil, kind: base.kind, warnings: warn)
    }

    private static var isomers: [String: [Isomers.Entry]] = [:]

    /// v64 K13 kapalı formülle çizilen molekülün izomerleri (Android ile aynı).
    override func variants(_ raw: [String: String]?) -> ParamVariants? {
        let v = values(raw)
        guard let r = result(v), r.kind == .FORMULA, let base = result(v.text("formula")) else { return nil }
        let hill = r.mol.hill()
        let list: [Isomers.Entry]
        if let hit = Self.lock.withLock({ Self.isomers[hill] }) { list = hit } else {
            list = Isomers.of(base.mol)
            Self.lock.withLock { if Self.isomers.count >= 16 { Self.isomers.removeAll() }; Self.isomers[hill] = list }
        }
        if list.count < 2 { return nil }
        let own = r.mol.signature()
        return ParamVariants(key: Self.STRUCTURE, items: list.map { (text: $0.smiles, name: $0.known.map { MoleculeNames.name($0) } ?? "") },
                             current: list.firstIndex { $0.mol.signature() == own } ?? 0)
    }

    override func apply(_ raw: [String: String]?, _ text: String) -> ParamApply {
        let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
        let (res, err) = Chem.tryRead(t)
        guard let res else { return .failed(ParamError(code: .CHEMISTRY, detail: err?.description ?? "", chem: err)) }
        Self.store(t, res)
        var out = raw ?? [:]
        out["formula"] = t
        out[Self.STRUCTURE] = nil
        return .ok(out)
    }

    override func notes(_ v: ParamValues) -> [String] {
        guard let r = result(v) else { return [] }
        return r.warnings.map(\.rawValue) + (fits(viewOf(v), r.mol) ? [] : ["VIEW_NOT_APPLICABLE"])
    }

    override func label(_ v: ParamValues) -> [String] {
        let f = v.text("formula")
        guard let r = result(v) else { return [Chem.pretty(f)] }
        let hill = Chem.pretty(r.mol.hill())
        let first = r.kind == .NAME || textWidth(Chem.pretty(f), labelSize) > w - 0.06 ? hill : Chem.pretty(f) // v64 K13 sığmayan yazım yerine kapalı formül
        let name = r.example ? MoleculeNames.sample() : (r.known.map { MoleculeNames.name($0) } ?? "")
        let second = [name.isEmpty ? nil : name, hill != first ? hill : nil, "M = \(num(r.mol.mass(), 2)) g/mol"].compactMap { $0 }.joined(separator: " · ")
        return [first, second]
    }

    override var labelSize: Float { 0.07 * min(w, h) }
    var top: Float { labelSize * 2.6 + 0.02 }

    /// v64 K13 (F6) 3B görünümlerde molekül düşey eksende döner.
    override func motionPeriod(_ v: ParamValues) -> Double? { [MolView.BALL, MolView.CPK, MolView.WIRE].contains(viewOf(v)) ? MolPlaced.SPIN_PERIOD : nil }

    override func draw(_ b: VectorBuilder, _ lb: Lb, _ v: ParamValues) {
        guard let r = result(v) ?? result(defaultFormula) else { return }
        let view = fits(viewOf(v), r.mol) ? viewOf(v) : MolView.STRUCTURAL
        let newman = view == MolView.NEWMAN ? MolProject.newman(r.mol) : nil
        let fischer = view == MolView.FISCHER ? MolProject.fischer(r.mol) : nil
        var lead: [String] = []
        if let newman {
            let c = MolProject.conformation(v[Self.DIHEDRAL], newman.named)
            lead = ["φ = \(num(v[Self.DIHEDRAL], 2))°" + (c.isEmpty ? "" : ": " + MoleculeInfo.name(c))]
        } else if let fischer {
            lead = [MolProject.formName(r.mol, nil), fischer.rows.contains { $0.free } ? "* " + MoleculeInfo.name("unspecified") : nil].compactMap { $0 }
        } else if view == MolView.HAWORTH {
            lead = [MolProject.formName(r.mol, v.text(Self.ANOMER))].compactMap { $0 }
        }
        let x = MolExtras(r.mol, v, w, h, labelSize, lead)
        x.drawFooter(lb)
        let low = h - 0.04 - x.footer
        switch view {
        case MolView.NEWMAN: MolProject.drawNewman(b, lb, newman!, v[Self.DIHEDRAL], w, top, low)
        case MolView.FISCHER: MolProject.drawFischer(b, lb, fischer!, w, top, low)
        case MolView.HAWORTH: MolProject.drawHaworth(b, lb, Stereo.form(r.mol)!.ring!, v.text(Self.ANOMER) != "alpha", w, top, low)
        case MolView.LEWIS: draw2D(b, lb, r.mol.explicitH(), MolView.LEWIS, x)
        case MolView.WEDGE: drawWedge(b, lb, r.mol, x)
        case MolView.CPK: drawSpace(b, lb, r.mol, x)
        case MolView.WIRE: drawWire(b, lb, r.mol, x)
        case MolView.BALL: drawBall(b, lb, r.mol, x)
        case MolView.CONDENSED: draw2D(b, lb, r.mol, MolView.CONDENSED, x)
        case MolView.SKELETAL: draw2D(b, lb, r.mol, MolView.SKELETAL, x)
        default: draw2D(b, lb, r.mol.explicitH(), MolView.STRUCTURAL, x)
        }
    }

    // MARK: 2B

    func sup(_ charge: Int) -> String {
        if charge == 0 { return "" }
        let sign = charge > 0 ? "⁺" : "⁻"
        if abs(charge) == 1 { return sign }
        let digits = Array("²³⁴⁵⁶")
        let k = abs(charge) - 2
        return (k < digits.count ? String(digits[k]) : "") + sign
    }

    private func hs(_ n: Int) -> String {
        switch n {
        case 0: return ""
        case 1: return "H"
        default: let d = Array("₀₁₂₃₄₅₆₇₈₉"); return "H" + (n < d.count ? String(d[n]) : String(n))
        }
    }

    private func atomText(_ m: Molecule, _ i: Int, _ view: String, _ left: Bool) -> String {
        let a = m.atoms[i]
        let c = sup(a.charge)
        switch view {
        case MolView.STRUCTURAL, MolView.LEWIS: return a.el + c
        case MolView.SKELETAL:
            if a.el == "C" && a.charge == 0 && m.degree(i) > 0 { return "" }
            return left ? hs(a.h) + a.el + c : a.el + hs(a.h) + c
        default: return left ? hs(a.h) + a.el + c : a.el + hs(a.h) + c
        }
    }

    private func textWidth(_ s: String, _ size: Float) -> Float {
        var sum = 0.0
        for ch in s { sum += "₀₁₂₃₄₅₆₇₈₉⁺⁻²³".contains(ch) ? 0.4 : ch.isUppercase ? 0.68 : 0.56 }
        return Float(sum) * size
    }

    private func draw2D(_ b: VectorBuilder, _ lb: Lb, _ m: Molecule, _ view: String, _ x: MolExtras) {
        let full = view == MolView.STRUCTURAL || view == MolView.LEWIS
        let pts = Layout2D.layout(m, crossH: full)
        if pts.isEmpty { return }
        let minX = pts.map(\.x).min()!, maxX = pts.map(\.x).max()!
        let minY = pts.map(\.y).min()!, maxY = pts.map(\.y).max()!
        let availW = w - 0.08, availH = h - top - 0.04 - x.footer
        let pad = view == MolView.LEWIS ? 1.6 : x.annotated ? 1.5 : 1.1
        let s = Float(min(min(Double(availW) / (maxX - minX + pad), Double(availH) / (maxY - minY + pad)), 0.3 * Double(min(w, h))))
        let ox = 0.04 + (availW - Float(maxX - minX) * s) / 2
        let oy = top + (availH - Float(maxY - minY) * s) / 2
        func at(_ i: Int) -> P { P(ox + Float(pts[i].x - minX) * s, oy + Float(maxY - pts[i].y) * s) }
        let fs: Float = s * (full ? 0.42 : 0.38)
        let texts = m.atoms.indices.map { i -> String in
            let p = at(i)
            let nbs = m.neighbors(i)
            let left = !nbs.isEmpty && nbs.allSatisfy { at($0).x > p.x + 0.01 }
            return atomText(m, i, view, left)
        }
        func gap(_ i: Int, _ dx: Float, _ dy: Float) -> Float {
            let t = texts[i]
            if t.isEmpty { return 0 }
            let hw = textWidth(t, fs) / 2 + fs * 0.12
            let hh = fs * 0.55
            let ax = abs(dx), ay = abs(dy)
            return min(min(ax < 1e-6 ? 9 : hw / ax, ay < 1e-6 ? 9 : hh / ay), 0.45 * s)
        }
        let rings = m.rings()
        x.highlight(b, m, at) { _ in s * 0.36 }
        let stereoBonds = self.stereoBonds(m, pts)
        for bd in m.bonds {
            let pa = at(bd.a), pb = at(bd.b)
            let len = hypotf(pb.x - pa.x, pb.y - pa.y)
            if len < 1e-6 { continue }
            let ux = (pb.x - pa.x) / len, uy = (pb.y - pa.y) / len
            let ga = gap(bd.a, ux, uy), gb = gap(bd.b, ux, uy)
            let a = P(pa.x + ux * ga, pa.y + uy * ga), c = P(pb.x - ux * gb, pb.y - uy * gb)
            let nx = -uy, ny = ux
            let off = s * 0.1
            let ring = rings.first { $0.contains(bd.a) && $0.contains(bd.b) }
            switch bd.order {
            case 1:
                if let (from, up) = stereoBonds[bd] {
                    // v64 K13 yapılandırması yazılmış merkezin bağı: dolu ya da kesikli kama (dar uç merkezde)
                    wedgeBond(b, from == bd.a ? a : c, from == bd.a ? c : a, s * 0.11, up)
                } else { b.line(a.x, a.y, c.x, c.y).width(1.3).tag("bond") }
            case 2:
                if let ring {
                    let cx = ring.map { at($0).x }.reduce(0, +) / Float(ring.count)
                    let cy = ring.map { at($0).y }.reduce(0, +) / Float(ring.count)
                    let side: Float = (cx - (pa.x + pb.x) / 2) * nx + (cy - (pa.y + pb.y) / 2) * ny > 0 ? 1 : -1
                    b.line(a.x, a.y, c.x, c.y).width(1.3).tag("bond")
                    let sx = side * nx * off * 1.4, sy = side * ny * off * 1.4
                    let k = 0.16 * len
                    b.line(a.x + sx + ux * k, a.y + sy + uy * k, c.x + sx - ux * k, c.y + sy - uy * k).width(1.3).tag("bond")
                } else {
                    b.line(a.x + nx * off, a.y + ny * off, c.x + nx * off, c.y + ny * off).width(1.3).tag("bond")
                    b.line(a.x - nx * off, a.y - ny * off, c.x - nx * off, c.y - ny * off).width(1.3).tag("bond")
                }
            default:
                b.line(a.x, a.y, c.x, c.y).width(1.2).tag("bond")
                let o3 = off * 1.3
                b.line(a.x + nx * o3, a.y + ny * o3, c.x + nx * o3, c.y + ny * o3).width(1.2).tag("bond")
                b.line(a.x - nx * o3, a.y - ny * o3, c.x - nx * o3, c.y - ny * o3).width(1.2).tag("bond")
            }
        }
        for i in m.atoms.indices {
            let t = texts[i]
            if t.isEmpty { continue }
            let p = at(i)
            lb.c(p.x, p.y, t, fs, textColor(m.atoms[i].el)).tag("atom:\(i)")
        }
        // v64 K13 yalın çiftler (Lewis) ve bilgi yazıları: atomun boş yanlarına
        let free = m.atoms.indices.map { MolFreeSides(m, $0, at) }
        func edge(_ i: Int, _ a: Double, _ extra: Float) -> P {
            let dx = Float(cos(a)), dy = Float(sin(a))
            let t = texts[i]
            let hw: Float = t.isEmpty ? 0 : textWidth(t, fs) / 2, hh: Float = t.isEmpty ? 0 : fs * 0.5
            let d = min(abs(dx) < 1e-6 ? 9 : hw / abs(dx), abs(dy) < 1e-6 ? 9 : hh / abs(dy)) + extra
            let p = at(i)
            return P(p.x + dx * d, p.y + dy * d)
        }
        if view == MolView.LEWIS {
            for i in m.atoms.indices {
                for a in free[i].pick(m.lonePairs(i)) {
                    let c = edge(i, a, fs * 0.2)
                    let qx = Float(-sin(a)) * fs * 0.15, qy = Float(cos(a)) * fs * 0.15
                    for k in [Float(-1), Float(1)] { b.circle(c.x + qx * k, c.y + qy * k, fs * 0.065).solid("#37474F").width(0.3).tag("lone:\(i)") }
                }
            }
        }
        x.annotate(lb, m, fs * 0.62) { i, size in edge(i, free[i].next(), size * 0.75) }
    }

    // MARK: 3B top-çubuk

    func light(_ hex: String) -> Bool {
        let c = Int(hex.hasPrefix("#") ? String(hex.dropFirst()) : hex, radix: 16) ?? 0
        let r = (c >> 16) & 255, g = (c >> 8) & 255, bl = c & 255
        return 0.299 * Double(r) + 0.587 * Double(g) + 0.114 * Double(bl) > 150
    }

    private func ballR(_ el: String) -> Double { 0.2 + 0.3 * (Elements[el]?.radius ?? 0.7) }

    private func drawBall(_ b: VectorBuilder, _ lb: Lb, _ mol: Molecule, _ x: MolExtras) {
        let m = mol.explicitH()
        let rad = m.atoms.map { ballR($0.el) }
        let pl = MolPlaced(m, wedge: false, x, x.annotated ? rad.map { $0 + 0.35 } : rad, 0.34, w: w, h: h, top: top)
        let p = pl.p, s = pl.s
        let zMax = max(1.0, p.map { abs($0.z) }.max() ?? 0)
        func at(_ i: Int) -> P { pl.at(i) }
        func persp(_ i: Int) -> Float { Float(1 + 0.08 * p[i].z / zMax) }
        x.highlight(b, m, at) { Float(rad[$0]) * s + s * 0.16 }
        for bd in byDepth(m, p) {
            let a = at(bd.a), c = at(bd.b)
            let hw = s * 0.07
            if bd.order == 1 { b.bar(a.x, a.y, c.x, c.y, hw).fill("#B8BEC6").width(0.8).tag("bond") }
            else {
                let u = sciUnit(c.x - a.x, c.y - a.y)
                let k = bd.order
                for j in 0..<k {
                    let o = (Float(j) - Float(k - 1) / 2) * hw * 1.9
                    b.bar(a.x - u.y * o, a.y + u.x * o, c.x - u.y * o, c.y + u.x * o, hw * 0.6).fill("#B8BEC6").width(0.7).tag("bond")
                }
            }
        }
        let order = m.atoms.indices.sorted { p[$0].z != p[$1].z ? p[$0].z < p[$1].z : $0 < $1 }
        for i in order {
            let col = Elements[m.atoms[i].el]?.color ?? "#9E9E9E"
            let c = at(i)
            let r = Float(rad[i]) * s * persp(i)
            b.circle(c.x, c.y, r).fill(col).width(1).tag("atom:\(i)")
            b.shine(c.x, c.y, r)
            lb.c(c.x, c.y + r * 0.04, m.atoms[i].el + sup(m.atoms[i].charge), r * 0.95, light(col) ? nil : "#FFFFFF")
        }
        annotate3D(lb, m, x, pl, s * 0.34) { Float(rad[$0]) * s }
    }
}

/// Kimya kategorisindeki formülden çizilen moleküller.
enum Molecules {
    static let water = MoleculeModel("sci.chem.water_molecule", "Su molekülü (H₂O)", "H2O", MolView.BALL, w: 1.2, h: 1,
                                     tags: ["su", "molekül", "top çubuk", "bağ açısı", "kovalent bağ"])
    static let methane = MoleculeModel("sci.chem.methane", "Metan molekülü (CH₄)", "CH4", MolView.BALL, w: 1, h: 1, fit: .SQUARE,
                                       tags: ["metan", "molekül", "top çubuk", "tetrahedral", "organik", "karbon"])
    static let benzene = MoleculeModel("sci.chem.benzene", "Benzen halkası (C₆H₆)", "C6H6", MolView.STRUCTURAL, w: 1, h: 1, fit: .SQUARE,
                                       tags: ["benzen", "aromatik", "halka", "organik", "kekule"])
    static let any2d = MoleculeModel("sci.chem.molecule", "Molekül (formülden)", "C2H5OH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                     tags: ["molekül", "yapı formülü", "açık formül", "organik", "smiles"])
    static let any3d = MoleculeModel("sci.chem.molecule_3d", "Molekül modeli (3B)", "NH3", MolView.BALL, w: 1.2, h: 1,
                                     tags: ["molekül", "top çubuk", "vsepr", "molekül geometrisi", "3b"])
    static let propane = MoleculeModel("sci.chem.org.propane", "Propan (alkan)", "CH3CH2CH3", MolView.STRUCTURAL, w: 1.4, h: 1,
                                       tags: ["alkan", "propan", "doymuş hidrokarbon", "organik"])
    static let ethylene = MoleculeModel("sci.chem.org.ethylene", "Eten (alken)", "CH2=CH2", MolView.STRUCTURAL, w: 1.4, h: 1,
                                        tags: ["alken", "eten", "etilen", "çift bağ", "organik"])
    static let ethanol = MoleculeModel("sci.chem.org.ethanol", "Etanol (alkol)", "CH3CH2OH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                       tags: ["alkol", "etanol", "hidroksil", "organik"])
    static let aceticAcid = MoleculeModel("sci.chem.org.acetic_acid", "Asetik asit (karboksilli asit)", "CH3COOH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                          tags: ["karboksilli asit", "asetik asit", "sirke", "karboksil", "organik"])
    static let phenol = MoleculeModel("sci.chem.org.phenol", "Fenol (benzen türevi)", "C6H5OH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                      tags: ["benzen türevi", "fenol", "aromatik", "organik"])
    static let toluene = MoleculeModel("sci.chem.org.toluene", "Toluen (benzen türevi)", "C6H5CH3", MolView.SKELETAL, w: 1.2, h: 1,
                                       tags: ["benzen türevi", "toluen", "aromatik", "iskelet formül", "organik"])
    static let glycine = MoleculeModel("sci.chem.org.glycine", "Glisin (amino asit)", "NH2CH2COOH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                       tags: ["amino asit", "glisin", "protein", "biyokimya", "organik"])
    static let alanine = MoleculeModel("sci.chem.org.alanine", "Alanin (amino asit)", "CH3CH(NH2)COOH", MolView.STRUCTURAL, w: 1.4, h: 1,
                                       tags: ["amino asit", "alanin", "protein", "biyokimya", "organik"])
    static let glucose = MoleculeModel("sci.chem.org.glucose", "Glikoz (C₆H₁₂O₆)", "C6H12O6", MolView.SKELETAL, w: 1.2, h: 1,
                                       tags: ["glikoz", "şeker", "karbonhidrat", "monosakkarit", "biyokimya", "organik"])

    static let all: [MoleculeModel] = [water, methane, benzene, any2d, any3d, propane, ethylene, ethanol, aceticAcid, phenol, toluene, glycine, alanine, glucose]
}
