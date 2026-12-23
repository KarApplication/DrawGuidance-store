import Foundation

/*
 * v64 K13 (fen planı Madde 2–3) stereokimya (Android `chem/Stereo.kt`; aynı sonuç): CIP öncelikleri, R/S ve E/Z, doğal
 * şeker ve amino asit biçimleri.
 */
enum Stereo {
    private final class Node {
        let z: Int, atom: Int, path: Set<Int>, parent: Int, depth: Int
        var kids: [Node]?
        init(_ z: Int, _ atom: Int, _ path: Set<Int>, _ parent: Int, _ depth: Int) { self.z = z; self.atom = atom; self.path = path; self.parent = parent; self.depth = depth }
    }

    private static let MAX_DEPTH = 12
    private static func z(_ el: String) -> Int { PeriodicTable.find(el)?.z ?? 0 }

    private final class Ranker {
        let m: Molecule, center: Int
        private var budget = 6000
        init(_ m: Molecule, _ center: Int) { self.m = m; self.center = center }

        func root(_ n: Int) -> Node { n == IMPLICIT_H ? Node(1, -1, [], -1, 0) : Node(Stereo.z(m.atoms[n].el), n, [center, n], center, 0) }

        private func kids(_ n: Node) -> [Node] {
            if let k = n.kids { return k }
            if n.atom < 0 || n.depth >= MAX_DEPTH || budget <= 0 { n.kids = []; return [] }
            var out: [Node] = []
            func ghost(_ o: Int, _ times: Int) { for _ in 0..<max(times, 0) { out.append(Node(Stereo.z(m.atoms[o].el), -1, [], -1, n.depth + 1)) } }
            for b in m.bondsOf(n.atom) {
                let o = b.other(n.atom)
                if o == n.parent { ghost(o, b.order - 1) }
                else if n.path.contains(o) { ghost(o, b.order) }
                else { out.append(Node(Stereo.z(m.atoms[o].el), o, n.path.union([o]), n.atom, n.depth + 1)); ghost(o, b.order - 1) }
            }
            for _ in 0..<m.atoms[n.atom].h { out.append(Node(1, -1, [], -1, n.depth + 1)) }
            budget -= out.count
            // kararlı ekleme sıralaması (en yüksek önce)
            var sorted: [Node] = []
            for x in out {
                var i = sorted.count
                while i > 0 && compare(x, sorted[i - 1]) > 0 { i -= 1 }
                sorted.insert(x, at: i)
            }
            n.kids = sorted
            return sorted
        }

        func compare(_ a: Node, _ b: Node) -> Int {
            if a.z != b.z { return a.z - b.z }
            var la = [a], lb = [b]
            while !la.isEmpty || !lb.isEmpty {
                let ka = la.map { kids($0) }, kb = lb.map { kids($0) }
                for i in 0..<max(ka.count, kb.count) {
                    let x = i < ka.count ? ka[i] : [], y = i < kb.count ? kb[i] : []
                    for j in 0..<max(x.count, y.count) {
                        let d = (j < x.count ? x[j].z : 0) - (j < y.count ? y[j].z : 0)
                        if d != 0 { return d }
                    }
                }
                la = ka.flatMap { $0 }; lb = kb.flatMap { $0 }
            }
            return 0
        }
    }

    /// center'ın list komşularını önceliğe göre sıralar (en yüksek önce); eşit iki dal varsa nil.
    static func ranked(_ m: Molecule, _ center: Int, _ list: [Int]) -> [Int]? {
        let r = Ranker(m, center)
        var nodes: [(Int, Node)] = []
        for n in list {
            let x = r.root(n)
            var i = nodes.count
            while i > 0 {
                let c = r.compare(x, nodes[i - 1].1)
                if c == 0 { return nil }
                if c < 0 { break }
                i -= 1
            }
            nodes.insert((n, x), at: i)
        }
        return nodes.map { $0.0 }
    }

    private static func even(_ from: [Int], _ to: [Int]) -> Bool {
        let p = to.map { from.firstIndex(of: $0) ?? 0 }
        var inv = 0
        for i in p.indices { for j in p.indices where j > i && p[i] > p[j] { inv += 1 } }
        return inv % 2 == 0
    }

    private static func four(_ m: Molecule, _ c: Int) -> [Int]? {
        let a = m.atoms[c]
        if a.el != "C" || a.h > 1 || m.bondsOf(c).contains(where: { $0.order != 1 }) { return nil }
        let l = m.neighbors(c) + [Int](repeating: IMPLICIT_H, count: a.h)
        return l.count == 4 ? l : nil
    }

    static func centers(_ m: Molecule) -> [Int] { m.atoms.indices.filter { c in four(m, c).map { ranked(m, c, $0) != nil } ?? false } }

    static func rs(_ m: Molecule, _ c: Int) -> String? {
        guard let l = m.chiral[c], let r = ranked(m, c, l) else { return nil }
        return even(l, [r[3], r[0], r[1], r[2]]) ? "R" : "S"
    }

    static func ez(_ m: Molecule, _ g: DoubleGeo) -> String? {
        func top(_ a: Int, _ other: Int) -> Int? {
            let l = m.neighbors(a).filter { $0 != other } + [Int](repeating: IMPLICIT_H, count: m.atoms[a].h)
            if l.count == 1 { return l[0] }
            return l.count == 2 ? ranked(m, a, l)?.first : nil
        }
        guard let p = top(g.a, g.b), let q = top(g.b, g.a) else { return nil }
        let cis = (p == g.x) == (q == g.y) ? g.cis : !g.cis
        return cis ? "Z" : "E"
    }

    static func ccwFrom(_ m: Molecule, _ c: Int, _ from: Int) -> [Int]? {
        guard let l = m.chiral[c] else { return nil }
        let rest = l.filter { $0 != from }
        if rest.count != 3 { return nil }
        return even(l, [from] + rest) ? rest : [rest[0], rest[2], rest[1]]
    }

    /// Komşu yönleri yapılandırmayla uyumlu mu: artı uyumlu, eksi ters.
    static func sign(_ v: [[Double]]) -> Double {
        var n = [0.0, 0.0, 0.0]
        for (i, j) in [(1, 2), (2, 3), (3, 1)] {
            let a = v[i], b = v[j]
            n[0] += a[1] * b[2] - a[2] * b[1]
            n[1] += a[2] * b[0] - a[0] * b[2]
            n[2] += a[0] * b[1] - a[1] * b[0]
        }
        return n[0] * v[0][0] + n[1] * v[0][1] + n[2] * v[0][2]
    }

    /// start'tan without atomuna uğramadan ulaşılan atomlar.
    static func fragment(_ m: Molecule, _ start: Int, _ without: Int) -> [Int] {
        var seen: Set<Int> = [start]
        var q = [start]
        var head = 0
        while head < q.count {
            let x = q[head]; head += 1
            for y in m.neighbors(x) where y != without && seen.insert(y).inserted { q.append(y) }
        }
        return q
    }

    // MARK: doğal biçimler

    struct Ring { let size: Int; let anomerDown: String; let anomerUp: String; let carbons: [(String, String)] }

    final class Form {
        let prefix: String, smiles: String, ring: Ring?
        private(set) lazy var molecule: Molecule = try! Smiles.parse(smiles)
        init(_ prefix: String, _ smiles: String, _ ring: Ring? = nil) { self.prefix = prefix; self.smiles = smiles; self.ring = ring }
    }

    static let forms: [String: Form] = {
        var out: [String: Form] = [
            "glucose": Form("D", "O=C[C@H](O)[C@@H](O)[C@H](O)[C@H](O)CO", Ring(size: 6, anomerDown: "OH", anomerUp: "H", carbons: [("H", "OH"), ("OH", "H"), ("H", "OH"), ("CH₂OH", "H")])),
            "fructose": Form("D", "OCC(=O)[C@@H](O)[C@H](O)[C@H](O)CO", Ring(size: 5, anomerDown: "OH", anomerUp: "CH₂OH", carbons: [("OH", "H"), ("H", "OH"), ("CH₂OH", "H")])),
            "ribose": Form("D", "O=C[C@H](O)[C@H](O)[C@H](O)CO", Ring(size: 5, anomerDown: "OH", anomerUp: "H", carbons: [("H", "OH"), ("H", "OH"), ("CH₂OH", "H")])),
            "deoxyribose": Form("D", "O=CC[C@H](O)[C@H](O)CO", Ring(size: 5, anomerDown: "OH", anomerUp: "H", carbons: [("H", "H"), ("H", "OH"), ("CH₂OH", "H")])),
            "isoleucine": Form("L", "CC[C@H](C)[C@H](N)C(=O)O"), "threonine": Form("L", "C[C@@H](O)[C@H](N)C(=O)O"),
        ]
        let side: [(String, String)] = [
            ("alanine", "C"), ("valine", "C(C)C"), ("leucine", "CC(C)C"), ("phenylalanine", "CC1=CC=CC=C1"), ("tryptophan", "CC1=CNC2=CC=CC=C12"),
            ("methionine", "CCSC"), ("serine", "CO"), ("cysteine", "CS"), ("tyrosine", "CC1=CC=C(O)C=C1"), ("asparagine", "CC(N)=O"),
            ("glutamine", "CCC(N)=O"), ("aspartic acid", "CC(=O)O"), ("glutamic acid", "CCC(=O)O"), ("lysine", "CCCCN"),
            ("arginine", "CCCNC(N)=N"), ("histidine", "CC1=CN=CN1"),
        ]
        for (n, r) in side { out[n] = Form("L", "N[C@@H](\(r))C(=O)O") }
        return out
    }()

    /// Yapılandırması yazılmamış bilinen molekülün doğal biçimi (yazılmışsa nil).
    static func form(_ m: Molecule) -> Form? { m.chiral.isEmpty ? KnownMolecules.bySignature(m).flatMap { forms[$0.en] } : nil }
}
