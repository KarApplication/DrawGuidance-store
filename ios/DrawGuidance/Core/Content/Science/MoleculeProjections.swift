import Foundation

/*
 * v64 K13 (fen planı Madde 3) izdüşümler (Android `MoleculeProjections.kt`): Newman, Fischer, Haworth.
 */
struct Newman { let front: [String]; let back: [String]; let named: Bool }

struct Fischer {
    struct Row { let left: String; let right: String; let doubled: Bool; let free: Bool }
    let topText: String, bottomText: String, rows: [Row]
}

enum MolProject {
    static func group(_ m: Molecule, _ start: Int, _ without: Set<Int>, left: Bool = false) -> String {
        if start == IMPLICIT_H { return "H" }
        var seen: Set<Int> = [start]
        var part = [start]
        var head = 0
        while head < part.count {
            let x = part[head]; head += 1
            for y in m.neighbors(x) where !without.contains(y) && seen.insert(y).inserted { part.append(y) }
        }
        let a = m.atoms[start]
        func h(_ n: Int) -> String { n == 0 ? "" : n == 1 ? "H" : String(Chem.pretty("H\(n)")) }
        if part.count == 1 { return left && a.h > 0 ? h(a.h) + a.el : a.el + h(a.h) }
        var counts: ElementCounts = []
        func add(_ k: String, _ n: Int) { if let i = counts.firstIndex(where: { $0.0 == k }) { counts[i].1 += n } else { counts.append((k, n)) } }
        for i in part { add(m.atoms[i].el, 1) }
        let kinds = counts.count
        let carbons = part.filter { m.atoms[$0].el == "C" }.count
        let hs = part.reduce(0) { $0 + m.atoms[$1].h }
        let o = part.filter { m.atoms[$0].el == "O" }.count
        if a.el == "C" && kinds == 2 && carbons == 1 {
            if o == 2 && a.h == 0 && hs == 1 { return left ? "HOOC" : "COOH" }
            if o == 1 && a.h == 1 && hs == 1 { return left ? "OHC" : "CHO" }
            if o == 1 && a.h == 2 && hs == 3 { return left ? "HOH₂C" : "CH₂OH" }
        }
        if hs > 0 { add("H", hs) }
        return Chem.pretty(Chem.hill(counts))
    }

    /// Kotlin `maxByOrNull`: eşitlikte ilk eleman.
    private static func firstMax(_ n: Int, _ key: (Int) -> Int) -> Int {
        var best = 0
        var bk = Int.min
        for i in 0..<n { let k = key(i); if k > bk { bk = k; best = i } }
        return best
    }

    // MARK: Newman

    private static func sp3(_ m: Molecule, _ i: Int) -> Bool { m.atoms[i].el == "C" && m.neighbors(i).count + m.atoms[i].h == 4 }

    static func newman(_ m: Molecule) -> Newman? {
        var inRing = Set<[Int]>()
        for r in m.rings() { for k in r.indices { inRing.insert([r[k], r[(k + 1) % r.count]].sorted()) } }
        let list = m.bonds.filter { $0.order == 1 && sp3(m, $0.a) && sp3(m, $0.b) && !inRing.contains([$0.a, $0.b].sorted()) }
        if list.isEmpty { return nil }
        let bond = list[firstMax(list.count) { k in
            let b = list[k]
            return 1000 * min(m.degree(b.a), m.degree(b.b)) + min(Stereo.fragment(m, b.a, b.b).count, Stereo.fragment(m, b.b, b.a).count)
        }]
        let f = min(bond.a, bond.b), b = bond.other(f)
        func side(_ c: Int, _ other: Int, _ viewerOnOther: Bool) -> [Int] {
            let l = Stereo.ccwFrom(m, c, other) ?? (m.neighbors(c).filter { $0 != other } + [Int](repeating: IMPLICIT_H, count: m.atoms[c].h))
            let cw = viewerOnOther ? Array(l.reversed()) : l
            let big = firstMax(cw.count) { weight(m, cw[$0], c) }
            return (0..<3).map { cw[(big + $0) % 3] }
        }
        let fs = side(f, b, false), bs = side(b, f, true)
        let named = weight(m, fs[0], f) > 1 && weight(m, bs[0], b) > 1
        return Newman(front: fs.enumerated().map { group(m, $0.element, [f], left: $0.offset == 2) }, back: bs.map { group(m, $0, [b]) }, named: named)
    }

    private static let Z = ["H": 1, "C": 6, "N": 7, "O": 8, "F": 9, "P": 15, "S": 16, "Cl": 17, "Br": 35, "I": 53]
    private static func weight(_ m: Molecule, _ n: Int, _ c: Int) -> Int {
        n == IMPLICIT_H ? 1 : Stereo.fragment(m, n, c).reduce(0) { $0 + (Z[m.atoms[$1].el] ?? 30) + m.atoms[$1].h }
    }

    static func conformation(_ deg: Double, _ named: Bool) -> String {
        let d = (deg.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
        let t = d.truncatingRemainder(dividingBy: 120)
        if abs(t) < 1 || abs(t - 120) < 1 { return "eclipsed" }
        if abs(t - 60) >= 1 { return "" }
        if !named { return "staggered" }
        return abs(d - 180) < 1 ? "anti" : "gauche"
    }

    static func drawNewman(_ b: VectorBuilder, _ lb: Lb, _ n: Newman, _ deg: Double, _ w: Float, _ top: Float, _ bottom: Float) {
        let hh = bottom - top
        let cx = w / 2, cy = top + hh / 2
        let r = min(hh, w * 0.8) * 0.2
        let fs = r * 0.46
        let near = (deg.truncatingRemainder(dividingBy: 120) + 120).truncatingRemainder(dividingBy: 120)
        let shown = deg + (near < 18 ? 18 - near : near > 102 ? -(near - 102) : 0)
        func dir(_ d: Double) -> P { P(Float(sin(d * .pi / 180)), Float(-cos(d * .pi / 180))) }
        func put(_ s: String, _ d: Double, _ dist: Float, _ tag: String) { let u = dir(d); lb.c(cx + u.x * dist * 1.12, cy + u.y * dist, s, fs).tag(tag) }
        for k in 0...2 {
            let d = shown + 120 * Double(k), u = dir(d)
            b.line(cx + u.x * r, cy + u.y * r, cx + u.x * r * 1.5, cy + u.y * r * 1.5).width(1.3).tag("back")
            put(n.back[k], d, r * 1.86, "backText:\(k)")
        }
        b.circle(cx, cy, r).fill("#ECEFF1").width(1.3).tag("ring")
        for k in 0...2 {
            let d = 120 * Double(k), u = dir(d)
            b.line(cx, cy, cx + u.x * r * 1.62, cy + u.y * r * 1.62).width(1.6).tag("front")
            put(n.front[k], d, r * 1.98, "frontText:\(k)")
        }
        b.circle(cx, cy, r * 0.06).solid("#263238").tag("eye")
    }

    // MARK: Fischer

    static func fischer(_ mol: Molecule) -> Fischer? {
        let m = Stereo.form(mol)?.molecule ?? mol
        if m.components().count != 1 { return nil }
        func chain(_ i: Int) -> [Int] { m.neighbors(i).filter { m.atoms[$0].el == "C" } }
        func oxid(_ i: Int) -> Int { m.bondsOf(i).filter { m.atoms[$0.other(i)].el != "C" }.reduce(0) { $0 + $1.order } }
        let ringAtoms = Set(m.rings().flatMap { $0 })
        let cs = m.atoms.indices.filter { m.atoms[$0].el == "C" && !ringAtoms.contains($0) }
        var best: [Int]?
        func better(_ a: [Int], _ b: [Int]) -> Bool {
            func het(_ p: [Int]) -> Int { p.dropFirst().dropLast().filter { oxid($0) > 0 }.count }
            if het(a) != het(b) { return het(a) > het(b) }
            if a.count != b.count { return a.count > b.count }
            for k in a.indices { let d = oxid(a[k]) - oxid(b[k]); if d != 0 { return d > 0 } }
            return false
        }
        func walk(_ path: [Int]) {
            if path.count >= 3 { if let old = best { if better(path, old) { best = path } } else { best = path } }
            for n in chain(path.last!) where !path.contains(n) && !ringAtoms.contains(n) { walk(path + [n]) }
        }
        for c in cs { walk([c]) }
        guard let p = best else { return nil }
        let inner = Array(p.dropFirst().dropLast())
        if inner.contains(where: { c in m.bondsOf(c).contains { p.contains($0.other(c)) && $0.order != 1 } }) { return nil }
        if !inner.contains(where: { sp3(m, $0) && oxid($0) > 0 }) || p.count > 10 { return nil }
        let centers = Set(Stereo.centers(m))
        var rows: [Fischer.Row] = []
        for (k, c) in inner.enumerated() {
            let up = p[k], down = p[k + 2]
            let s = m.neighbors(c).filter { $0 != up && $0 != down } + [Int](repeating: IMPLICIT_H, count: m.atoms[c].h)
            if s.count == 1 {
                let o = s[0], dbl = m.bondBetween(c, o)?.order == 2
                rows.append(.init(left: "", right: dbl ? m.atoms[o].el : group(m, o, [c]), doubled: dbl, free: false))
                continue
            }
            let ri = firstMax(s.count) { weight(m, s[$0], c) + (s[$0] != IMPLICIT_H && m.atoms[s[$0]].el != "C" ? 1000 : 0) }
            var right = s[ri], left = s[1 - ri]
            if let l = m.chiral[c] {
                let at: [Int: [Double]] = [up: [0, 1, -1], down: [0, -1, -1], left: [-1, 0, 1], right: [1, 0, 1]]
                if Stereo.sign(l.map { at[$0]! }) < 0 { swap(&left, &right) }
            }
            rows.append(.init(left: group(m, left, [c], left: true), right: group(m, right, [c]), doubled: false, free: centers.contains(c) && m.chiral[c] == nil))
        }
        return Fischer(topText: group(m, p[0], [p[1]]), bottomText: group(m, p[p.count - 1], [p[p.count - 2]]), rows: rows)
    }

    static func drawFischer(_ b: VectorBuilder, _ lb: Lb, _ f: Fischer, _ w: Float, _ top: Float, _ bottom: Float) {
        let n = f.rows.count
        let step = min((bottom - top) / (Float(n) + 1.6), w * 0.2)
        let fs = min(step * 0.42, w * 0.075)
        let cx = w / 2
        let y0 = (top + bottom) / 2 - step * Float(n + 1) / 2
        let y1 = y0 + step * Float(n + 1)
        let arm = step * 0.72
        lb.c(cx, y0 + step * 0.1, f.topText, fs).tag("end:0")
        lb.c(cx, y1 - step * 0.1, f.bottomText, fs).tag("end:1")
        b.line(cx, y0 + step * 0.1 + fs * 0.62, cx, y1 - step * 0.1 - fs * 0.62).width(1.4).tag("spine")
        for (k, r) in f.rows.enumerated() {
            let y = y0 + step * Float(k + 1)
            if r.doubled {
                for o in [Float(-1), Float(1)] { b.line(cx, y + o * step * 0.05, cx + arm, y + o * step * 0.05).width(1.3).tag("arm") }
            } else {
                if !r.left.isEmpty { b.line(cx - arm, y, cx, y).width(1.4).tag("arm") }
                b.line(cx, y, cx + arm, y).width(1.4).tag("arm")
            }
            if !r.left.isEmpty { lb.c(cx - arm - fs * 0.2 - Lb.wide(r.left, fs) / 2, y, r.left, fs).tag("left:\(k)") }
            lb.c(cx + arm + fs * 0.2 + Lb.wide(r.right, fs) / 2, y, r.right, fs).tag("right:\(k)")
            if r.free { lb.c(cx + fs * 0.35, y - fs * 0.42, "*", fs, "#C62828").tag("free:\(k)") }
        }
    }

    // MARK: Haworth

    static func drawHaworth(_ b: VectorBuilder, _ lb: Lb, _ ring: Stereo.Ring, _ beta: Bool, _ w: Float, _ top: Float, _ bottom: Float) {
        let hh = bottom - top
        let u = min(hh / 3.1, w / 4.8)
        let cx = w / 2, cy = top + hh / 2
        let six: [P] = [P(1.4, 0), P(0.7, 0.8), P(-0.7, 0.8), P(-1.4, 0), P(-0.7, -0.8), P(0.7, -0.8)]
        let five: [P] = [P(1.3, -0.05), P(0.7, 0.75), P(-0.7, 0.75), P(-1.3, -0.05), P(0, -0.75)]
        let q = (ring.size == 6 ? six : five).map { P(cx + $0.x * u, cy + $0.y * u) }
        let n = q.count, o = q.count - 1
        let fs = u * 0.34
        for k in 0..<n {
            let a = q[k], c = q[(k + 1) % n]
            let cut: Float = 0.2
            let ax = k == o ? a.x + (c.x - a.x) * cut : a.x, ay = k == o ? a.y + (c.y - a.y) * cut : a.y
            let last = (k + 1) % n == o
            let bx = last ? c.x + (a.x - c.x) * cut : c.x, by = last ? c.y + (a.y - c.y) * cut : c.y
            if k > 2 { b.line(ax, ay, bx, by).width(1.3).tag("ringBond") }
            else if k == 1 { b.bar(ax - u * 0.03, ay, bx + u * 0.03, by, u * 0.055).solid("#263238").width(0.3).tag("ringFront") }
            else {
                let thin = k == 0 ? P(ax, ay) : P(bx, by), thick = k == 0 ? P(bx, by) : P(ax, ay)
                b.poly([thin.x, thin.y, thick.x, thick.y - u * 0.055, thick.x, thick.y + u * 0.055], closed: true).solid("#263238").width(0.3).tag("ringFront")
            }
        }
        lb.c(q[o].x, q[o].y, "O", fs, "#C62828").tag("ringO")
        let anomer = beta ? (ring.anomerDown, ring.anomerUp) : (ring.anomerUp, ring.anomerDown)
        let all = [anomer] + ring.carbons
        for (k, pair) in all.enumerated() {
            let p = q[k]
            let len = u * 0.3
            for (s, dy) in [(pair.0, Float(-1)), (pair.1, Float(1))] {
                b.line(p.x, p.y, p.x, p.y + dy * len).width(1.2).tag("sub")
                let inside = ((1...2).contains(k) && dy < 0) || (ring.size == 6 && k == 4 && dy > 0)
                let shift: Float = inside || s.count < 2 ? 0 : Lb.wide(s, fs) / 2 - fs * 0.34
                let flip = s.count >= 2 && k == (ring.size == 5 ? all.count - 1 : 3)
                let t = !flip ? s : s == "OH" ? "HO" : "HOH₂C"
                lb.c(p.x + (flip ? -shift : shift), p.y + dy * (len + fs * 0.55), t, fs).tag((dy < 0 ? "up:" : "down:") + String(k))
            }
        }
    }

    static func formName(_ m: Molecule, _ anomer: String?) -> String? {
        guard let f = Stereo.form(m), let k = KnownMolecules.bySignature(m) else { return nil }
        let a = anomer == "alpha" ? "α-" : anomer == "beta" ? "β-" : ""
        let open = anomer == nil && f.ring != nil ? ", " + MoleculeInfo.name("openchain") : ""
        return a + f.prefix + "-" + MoleculeNames.name(k) + open
    }
}
