import Foundation

/*
 * v64 K13 (fen planı Madde 7) "Başka yapı" (Android `chem/Isomers.kt`; aynı sıra, aynı sonuç): kapalı formülü aynı
 * olan yapılar, değerlikleri ve hidrojen sayısını koruyan bağ taşımalarıyla bulunur.
 */
enum Isomers {
    static let MAX_HEAVY = 12
    static let LIMIT = 40
    static let BUDGET = 3000
    private static let IMPOSSIBLE = 20

    struct Entry {
        let mol: Molecule
        let known: KnownMolecule?
        var smiles: String { SmilesWriter.write(mol) }
    }

    /// `mol` ile aynı kapalı formüldeki yapılar (kendisi dahil); iyon ve tuzlarda boş.
    static func of(_ mol: Molecule) -> [Entry] {
        let start = mol.collapsedH()
        if start.atoms.contains(where: { $0.charge != 0 || Elements[$0.el]?.metal != false }) || start.components().count != 1 { return [] }
        let hill = start.hill()
        var seen = Set<String>()
        var found: [(String, Molecule)] = []
        func visit(_ m: Molecule) { let s = m.signature(); if seen.insert(s).inserted { found.append((s, m)) } }
        visit(start)
        let known = KnownMolecules.all.filter { $0.hill == hill && $0.molecule().atoms.allSatisfy { $0.charge == 0 } }
        for k in known { visit(k.molecule()) }
        if start.atoms.filter({ $0.el != "H" }).count <= MAX_HEAVY {
            var left = BUDGET
            var head = 0
            while head < found.count && left > 0 {
                let m = found[head].1
                head += 1
                for n in neighbors(m) { visit(n); left -= 1; if left <= 0 { break } }
            }
        }
        var rank: [String: Int] = [:]
        for (i, k) in known.enumerated() { rank[k.signature] = i }
        let own = start.signature()
        // Kotlin `sortedBy` gibi kararlı sıralama
        struct Row { let sig: String; let mol: Molecule; let key: Int; let at: Int }
        var rows: [Row] = []
        for (at, f) in found.enumerated() {
            let key: Int
            if let r = rank[f.0] { key = r - 1000 } else { key = score(f.1) }
            if key < IMPOSSIBLE || f.0 == own { rows.append(Row(sig: f.0, mol: f.1, key: key, at: at)) }
        }
        rows.sort { (a: Row, b: Row) -> Bool in a.key != b.key ? a.key < b.key : a.at < b.at }
        var list: [Row] = Array(rows.prefix(LIMIT))
        if !list.contains(where: { $0.sig == own }) { list.removeLast(); list.append(Row(sig: own, mol: start, key: 0, at: 0)) }
        return list.map { e in Entry(mol: e.mol, known: rank[e.sig] != nil ? KnownMolecules.bySignature(e.mol) : nil) }
    }

    private static func neighbors(_ m: Molecule) -> [Molecule] {
        var out: [Molecule] = []
        func add(_ c: Molecule, _ i: Int, _ j: Int) -> Bool {
            guard let b = c.bondBetween(i, j) else { c.bond(i, j); return true }
            if b.order >= 3 { return false }
            b.order += 1
            return true
        }
        func cut(_ c: Molecule, _ i: Int, _ j: Int) {
            let b = c.bondBetween(i, j)!
            if b.order > 1 { b.order -= 1 } else { c.bonds.removeAll { $0 === b } }
        }
        for bd in m.bonds {
            for (a, b) in [(bd.a, bd.b), (bd.b, bd.a)] {
                for c in m.atoms.indices where c != a && c != b && m.atoms[c].h > 0 {
                    let n = m.copy()
                    cut(n, a, b)
                    if !add(n, a, c) { continue }
                    n.atoms[b].h += 1; n.atoms[c].h -= 1
                    if n.components().count == 1 { out.append(n) }
                }
            }
        }
        for i in m.bonds.indices {
            for j in m.bonds.indices where j > i {
                let p = m.bonds[i], q = m.bonds[j]
                if p.has(q.a) || p.has(q.b) { continue }
                for (c, d) in [(q.a, q.b), (q.b, q.a)] {
                    let n = m.copy()
                    cut(n, p.a, p.b); cut(n, c, d)
                    if add(n, p.a, c) && add(n, p.b, d) && n.components().count == 1 { out.append(n) }
                }
            }
        }
        return out
    }

    /// Alışılmadıklık puanı (Android ile aynı).
    static func score(_ m: Molecule) -> Int {
        var s = 0
        func el(_ i: Int) -> String { m.atoms[i].el }
        let hetero: Set<String> = ["O", "N", "S", "P", "Se"]
        let halogen: Set<String> = ["F", "Cl", "Br", "I"]
        for b in m.bonds {
            if hetero.contains(el(b.a)) && hetero.contains(el(b.b)) { s += 5 }
            if (halogen.contains(el(b.a)) && el(b.b) != "C") || (halogen.contains(el(b.b)) && el(b.a) != "C") { s += 6 }
        }
        for i in m.atoms.indices where el(i) == "C" {
            let bs = m.bondsOf(i)
            let doubles = bs.filter { $0.order == 2 }.count
            let toHetero = bs.contains { el($0.other(i)) != "C" }
            if doubles >= 2 { s += toHetero ? 6 : 4 }
            let singles = bs.filter { $0.order == 1 && hetero.contains(el($0.other(i))) }
            let oh = singles.contains { m.atoms[$0.other(i)].h > 0 }
            let multiC = bs.contains { $0.order >= 2 && el($0.other(i)) == "C" }
            let carbonyl = bs.contains { $0.order == 2 && el($0.other(i)) != "C" }
            if oh && multiC { s += 4 }
            if singles.count >= 2 && !carbonyl { s += 4 }
            if bs.contains(where: { $0.order == 2 && el($0.other(i)) == "N" }) { s += 2 }
        }
        for r in m.rings() {
            let rb = m.bonds.filter { r.contains($0.a) && r.contains($0.b) }
            if r.count == 3 { s += 4 } else if r.count == 4 { s += 3 } else if r.count > 7 { s += 3 }
            if r.count <= 4 && rb.contains(where: { $0.order == 2 }) { s += 6 }
            if r.count < 8 && rb.contains(where: { $0.order == 3 }) { s += IMPOSSIBLE }
            if r.count < 8 && r.contains(where: { i in rb.filter { $0.has(i) && $0.order == 2 }.count >= 2 }) { s += IMPOSSIBLE }
        }
        return s
    }
}

/// Molekülü SMILES yazar (Android `SmilesWriter`; `Smiles.parse` ile aynı yapıya döner).
enum SmilesWriter {
    private static let ORGANIC: Set<String> = ["B", "C", "N", "O", "P", "S", "F", "Cl", "Br", "I"]

    static func write(_ m: Molecule) -> String {
        var seen = [Bool](repeating: false, count: m.atoms.count)
        var ring = [Int?](repeating: nil, count: m.bonds.count)
        var children = [[Int]](repeating: [], count: m.atoms.count)
        var count = 0
        func explore(_ i: Int, _ via: Int) {
            seen[i] = true
            for k in m.bonds.indices {
                let b = m.bonds[k]
                if k == via || !b.has(i) || ring[k] != nil { continue }
                let o = b.other(i)
                if seen[o] { count += 1; ring[k] = count } else { children[i].append(k); explore(o, k) }
            }
        }
        func sign(_ order: Int) -> String { order == 2 ? "=" : order == 3 ? "#" : "" }
        func atom(_ i: Int) -> String {
            let a = m.atoms[i]
            let used = m.bondSum(i)
            let implicit = Elements.valences(a.el, 0).first { $0 >= used }.map { $0 - used }
            if a.charge == 0 && ORGANIC.contains(a.el) && implicit == a.h { return a.el }
            let h = a.h == 0 ? "" : a.h == 1 ? "H" : "H\(a.h)"
            let c = a.charge == 0 ? "" : a.charge == 1 ? "+" : a.charge == -1 ? "-" : a.charge > 0 ? "+\(a.charge)" : "\(a.charge)"
            return "[\(a.el)\(h)\(c)]"
        }
        func emit(_ i: Int) -> String {
            var out = atom(i)
            for k in m.bonds.indices where m.bonds[k].has(i) {
                if let n = ring[k] { out += sign(m.bonds[k].order) + (n < 10 ? "\(n)" : "%\(n)") }
            }
            for (x, k) in children[i].enumerated() {
                let part = sign(m.bonds[k].order) + emit(m.bonds[k].other(i))
                out += x < children[i].count - 1 ? "(\(part))" : part
            }
            return out
        }
        var parts: [String] = []
        for i in m.atoms.indices where !seen[i] { explore(i, -1); parts.append(emit(i)) }
        return parts.joined(separator: ".")
    }
}
