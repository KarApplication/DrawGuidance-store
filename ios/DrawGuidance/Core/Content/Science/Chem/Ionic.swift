import Foundation

/*
 * v64 K13 (fen planı Madde 6 kalanı) iyonik ve net iyonik denklem (Android `chem/Ionic.kt`; aynı sonuç).
 */
enum Ionic {
    struct Term: Equatable {
        var coef: Int
        let formula: String
        let charge: Int
        let state: String?
        var spectator = false
        func pretty() -> String { (formula == "e" ? "e" : Chem.pretty(formula)) + Equation.chargeText(charge) }
        func same(_ o: Term) -> Bool { formula == o.formula && charge == o.charge && state == o.state }
    }

    struct Result {
        let left: [Term], right: [Term], netLeft: [Term], netRight: [Term], assumed: Bool
        var spectators: [Term] { left.filter { $0.spectator } }
        var noReaction: Bool { netLeft.isEmpty || netRight.isEmpty }
    }

    private static let CATIONS: [String: [Int]] = [
        "NH4": [1], "Li": [1], "Na": [1], "K": [1], "Rb": [1], "Cs": [1], "Ag": [1],
        "Mg": [2], "Ca": [2], "Sr": [2], "Ba": [2], "Zn": [2], "Cd": [2], "Ni": [2],
        "Co": [2, 3], "Mn": [2], "Pb": [2], "Sn": [2, 4], "Hg": [2], "Al": [3], "Cr": [3, 2],
        "Fe": [2, 3], "Cu": [2, 1],
    ]
    private static let ANIONS: [String: Int] = [
        "OH": 1, "NO3": 1, "NO2": 1, "F": 1, "Cl": 1, "Br": 1, "I": 1, "SO4": 2, "SO3": 2, "HSO4": 1, "HSO3": 1, "CO3": 2, "HCO3": 1,
        "PO4": 3, "HPO4": 2, "H2PO4": 1, "S": 2, "HS": 1, "CH3COO": 1, "C2H3O2": 1, "CN": 1, "SCN": 1, "ClO4": 1, "ClO3": 1, "ClO2": 1,
        "ClO": 1, "BrO3": 1, "IO3": 1, "MnO4": 1, "CrO4": 2, "Cr2O7": 2, "C2O4": 2, "S2O3": 2,
    ]
    private static let STRONG_ACIDS: [String: (Int, String)] = [
        "HCl": (1, "Cl"), "HBr": (1, "Br"), "HI": (1, "I"), "HNO3": (1, "NO3"), "HClO4": (1, "ClO4"), "HClO3": (1, "ClO3"), "H2SO4": (2, "SO4"),
    ]
    private static let ALKALI: Set<String> = ["NH4", "Li", "Na", "K", "Rb", "Cs"]
    private static let GASES: Set<String> = ["H2", "O2", "N2", "O3", "F2", "Cl2", "CO2", "CO", "SO2", "NO", "NO2", "N2O", "H2S", "NH3", "CH4", "He", "Ne", "Ar"]
    private static let WATER: Set<String> = ["aq", "suda"]

    private struct Salt { let cation: String; let n: Int; let charge: Int; let anion: String; let k: Int }

    /// Bütün eşleşme ve grupları (eşleşmeyen grup boş); yoksa nil.
    private static func match(_ pattern: String, _ s: String) -> [String]? {
        guard let re = try? NSRegularExpression(pattern: pattern), let m = re.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)) else { return nil }
        return (0..<m.numberOfRanges).map { i in Range(m.range(at: i), in: s).map { String(s[$0]) } ?? "" }
    }

    private static func salt(_ f: String) -> Salt? {
        if let g = match("^(CH3COO|HCOO)([A-Z][a-z]?)$", f), g[1] == "CH3COO", CATIONS[g[2]]?.contains(1) == true {
            return Salt(cation: g[2], n: 1, charge: 1, anion: "CH3COO", k: 1)
        }
        if let g = match("^\\(CH3COO\\)([0-9])([A-Z][a-z]?)$", f), let k = Int(g[1]), CATIONS[g[2]]?.contains(k) == true {
            return Salt(cation: g[2], n: 1, charge: k, anion: "CH3COO", k: k)
        }
        guard let g = match("^(?:\\((NH4)\\)([0-9]+)|(NH4)|([A-Z][a-z]?)([0-9]*))(.+)$", f) else { return nil }
        let cat = !g[1].isEmpty ? g[1] : !g[3].isEmpty ? g[3] : g[4]
        let n = Int(g[2].isEmpty ? g[5] : g[2]) ?? 1
        guard let charges = CATIONS[cat] else { return nil }
        let rest = g[6]
        let an: String, k: Int
        if let r = match("^\\(([A-Za-z0-9]+)\\)([0-9]+)$", rest) { an = r[1]; k = Int(r[2]) ?? 1 }
        else if ANIONS[rest] != nil { an = rest; k = 1 }
        else if let r = match("^([A-Z][a-z]?)([0-9]+)$", rest) { an = r[1]; k = Int(r[2]) ?? 1 }
        else { return nil }
        guard let z = ANIONS[an], n > 0, z * k % n == 0, charges.contains(z * k / n) else { return nil }
        return Salt(cation: cat, n: n, charge: z * k / n, anion: an, k: k)
    }

    private static let SHAPES: [String: String] = [
        "OH": "[OH-]", "NO3": "[O-][N+](=O)[O-]", "NO2": "[O-]N=O", "SO4": "[O-]S(=O)(=O)[O-]", "SO3": "[O-]S(=O)[O-]", "HSO4": "OS(=O)(=O)[O-]",
        "CO3": "[O-]C(=O)[O-]", "HCO3": "OC(=O)[O-]", "PO4": "[O-]P(=O)([O-])[O-]", "HPO4": "OP(=O)([O-])[O-]", "H2PO4": "OP(=O)(O)[O-]",
        "CH3COO": "CC(=O)[O-]", "C2H3O2": "CC(=O)[O-]", "CN": "[C-]#N", "C2O4": "[O-]C(=O)C(=O)[O-]",
        "MnO4": "[O-][Mn](=O)(=O)=O", "CrO4": "[O-][Cr](=O)(=O)[O-]", "ClO4": "[O-][Cl](=O)(=O)=O", "ClO3": "[O-][Cl](=O)=O", "ClO": "[O-]Cl",
    ]

    /// Tuz, baz ya da metal oksidin iyonlardan oluşan modeli; çizilemiyorsa nil.
    static func model(_ f: String) -> Molecule? {
        var parts: [(String, Int)] = []
        if let s = salt(f) {
            guard let shape = SHAPES[s.anion] ?? (Elements.known(s.anion) ? "[\(s.anion)]" : nil) else { return nil }
            parts = [(s.cation == "NH4" ? "[NH4+]" : "[\(s.cation)]", s.n), (shape, s.k)]
        } else if let g = match("^([A-Z][a-z]?)([0-9]*)O([0-9]*)$", f), CATIONS[g[1]] != nil {
            parts = [("[\(g[1])]", Int(g[2]) ?? 1), ("[O]", Int(g[3]) ?? 1)]
        } else { return nil }
        if parts.reduce(0, { $0 + $1.1 }) > 6 { return nil }
        var out: [String] = []
        for k in 0..<(parts.map { $0.1 }.max() ?? 0) { for (t, n) in parts where k < n { out.append(t) } }
        return try? Smiles.parse(out.joined(separator: "."))
    }

    private static func soluble(_ s: Salt) -> Bool {
        if ALKALI.contains(s.cation) { return true }
        switch s.anion {
        case "NO3", "NO2", "CH3COO", "C2H3O2", "ClO4", "ClO3", "ClO2", "ClO", "MnO4", "HCO3", "HSO4", "HSO3", "H2PO4", "BrO3", "SCN": return true
        case "Cl", "Br", "I": return !(s.cation == "Ag" || s.cation == "Pb" || (s.cation == "Cu" && s.charge == 1) || (s.cation == "Hg" && s.anion == "I"))
        case "SO4": return !["Ba", "Sr", "Pb", "Ca", "Ag"].contains(s.cation)
        case "OH": return ["Ba", "Sr", "Ca"].contains(s.cation)
        case "S", "HS": return ["Ca", "Sr", "Ba"].contains(s.cation)
        case "F": return !["Mg", "Ca", "Sr", "Ba", "Pb"].contains(s.cation)
        case "CrO4": return ["Mg", "Ca", "Sr"].contains(s.cation)
        case "Cr2O7", "S2O3": return !["Ag", "Pb", "Ba"].contains(s.cation)
        default: return false
        }
    }

    private static func ions(_ f: String, _ checkSoluble: Bool) -> [(String, Int, Int)]? {
        if let (n, an) = STRONG_ACIDS[f] { return [("H", 1, n), (an, -ANIONS[an]!, 1)] }
        guard let s = salt(f), !checkSoluble || soluble(s) else { return nil }
        return [(s.cation, s.charge, s.n), (s.anion, -ANIONS[s.anion]!, s.k)]
    }

    private static func guess(_ f: String) -> String {
        if f == "H2O" || f == "Br2" || f == "Hg" { return "l" }
        if GASES.contains(f) { return "g" }
        if STRONG_ACIDS[f] != nil { return "aq" }
        if let s = salt(f) { return soluble(s) ? "aq" : "s" }
        let counts = (try? Equation.countAtoms(f)) ?? [:]
        return counts.count == 1 || (counts.count == 2 && counts["O"] != nil && counts.keys.contains { Elements[$0]?.metal == true }) ? "s" : "aq"
    }

    static func of(_ r: Equation.Result) -> Result? {
        let assumed = !(r.left + r.right).contains { $0.state != nil }
        func split(_ list: [Equation.Species], _ off: Int) -> [Term] {
            var out: [Term] = []
            func add(_ f: String, _ c: Int, _ st: String?, _ n: Int) {
                let t = Term(coef: n, formula: f, charge: c, state: st)
                if let i = out.firstIndex(where: { $0.same(t) }) { out[i].coef += n } else { out.append(t) }
            }
            for (i, s) in list.enumerated() {
                let c = r.coefs[off + i]
                if s.charge != 0 || s.formula == "e" { add(s.formula, s.charge, s.formula == "e" ? nil : s.state ?? "aq", c); continue }
                let st = s.state ?? guess(s.formula)
                if WATER.contains(st), let parts = ions(s.formula, s.state == nil) { for (f, z, n) in parts { add(f, z, "aq", c * n) } }
                else { add(s.formula, 0, st, c) }
            }
            return out
        }
        let left = split(r.left, 0), right = split(r.right, r.left.count)
        let ionLeft = left.contains { $0.charge != 0 && $0.formula != "e" }
        let water = r.left.count > 1 && r.left.contains { $0.formula == "H2O" } && right.contains { $0.charge != 0 }
        if !ionLeft && !water { return nil }
        if r.left.count < 2 && !r.left.contains(where: { $0.charge != 0 || WATER.contains($0.state ?? "") }) { return nil }
        func rest(_ a: [Term], _ b: [Term]) -> [Term] {
            a.compactMap { t in
                let o = b.first { $0.same(t) }?.coef ?? 0
                if t.coef <= o { return nil }
                var x = t; x.coef -= o; return x
            }
        }
        var nl = rest(left, right), nr = rest(right, left)
        var g = 0
        for t in nl + nr { var a = t.coef, b = g; while b != 0 { (a, b) = (b, a % b) }; g = a }
        if g > 1 { for i in nl.indices { nl[i].coef /= g }; for i in nr.indices { nr[i].coef /= g } }
        func mark(_ a: [Term], _ b: [Term]) -> [Term] {
            a.map { t in var x = t; x.spectator = t.charge != 0 && b.contains { $0.same(t) && $0.coef == t.coef }; return x }
        }
        return Result(left: mark(left, right), right: mark(right, left), netLeft: nl, netRight: nr, assumed: assumed)
    }
}
