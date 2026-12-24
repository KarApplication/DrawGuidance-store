import Foundation

/*
 * v64 K13 (fen planı Madde 3) molekülün yeni görünümleri ve bilgi katmanları (Android `ParamChemistry.kt` ile aynı):
 * Lewis yalın çiftleri, kama-kesikli, dolu küre (CPK), tel kafes; numara, fonksiyonel grup, geometri, polarite, bileşim.
 */

/// Atomun çevresinde bağlardan (ve önce yerleşenlerden) en uzak yönler.
final class MolFreeSides {
    private var taken: [Double] = []
    /// Ekran açıları (y aşağı): dik yönler, çaprazlar, sonra 15° adımlar.
    private static let ALL: [Int] = [-90, 90, 180, 0, -45, 45, -135, 135] + stride(from: -165, through: 165, by: 15).filter { $0 % 45 != 0 }
    private static let DIAGONAL: [Int] = [-45, -135, 45, 135, -90, 90, 0, 180] + ALL.dropFirst(8)

    init(_ m: Molecule, _ i: Int, _ at: (Int) -> P) {
        let p = at(i)
        for n in m.neighbors(i) {
            let q = at(n)
            if hypotf(q.x - p.x, q.y - p.y) > 1e-5 { taken.append(atan2(Double(q.y - p.y), Double(q.x - p.x))) }
        }
    }

    private func apart(_ a: Double, _ b: Double) -> Double {
        let x = abs(a - b).truncatingRemainder(dividingBy: 2 * .pi)
        return min(x, 2 * .pi - x)
    }

    /// Bilgi yazısı için tek yön.
    func next() -> Double {
        var best = 0.0, score = -1.0
        for d in Self.DIAGONAL {
            let a = Double(d) * .pi / 180
            let near = taken.map { apart(a, $0) }.min() ?? .pi
            if near > score + 1e-6 { score = near; best = a }
        }
        taken.append(best)
        return best
    }

    /// Birbirinden ve bağlardan en uzak n yön.
    func pick(_ n: Int) -> [Double] {
        if n <= 0 { return [] }
        var best: [Double] = []
        var score = -1.0
        func go(_ from: Int, _ cur: [Double], _ near: Double) {
            if near <= score + 1e-6 { return }
            if cur.count == n { score = near; best = cur; return }
            var k = from
            while k < Self.ALL.count {
                let a = Double(Self.ALL[k]) * .pi / 180
                let bonds = taken.map { apart(a, $0) }.min() ?? .pi
                let others = cur.map { apart(a, $0) }.min() ?? .pi
                go(k + 1, cur + [a], min(near, min(bonds, others)))
                k += 1
            }
        }
        go(0, [], .pi + 1)
        taken += best
        return best
    }
}

/// Bilgi katmanları: vurgu, numara, kısmi yük ve alttaki açıklama satırları.
final class MolExtras {
    struct Item { let text: String; let color: String?; let width: Float }
    static let MAX_ROWS = 5
    private let on: Set<String>
    let annotated: Bool
    private let size: Float
    private let h: Float
    private(set) var rows: [[Item]] = []
    let footer: Float
    /// v64 K13 (F6) canlandırmada dönme açısı (durgunken nil).
    let spin: Double?

    init(_ mol: Molecule, _ v: ParamValues, _ w: Float, _ h: Float, _ labelSize: Float, _ lead: [String] = []) {
        let active = Set(MolView.layers.filter { !v.text($0).isEmpty })
        on = active
        spin = v.model.motionPeriod(v) == nil ? nil : v.time.map { 360 * $0 / MolPlaced.SPIN_PERIOD }
        annotated = active.contains(MolView.NUMBERS) || active.contains(MolView.POLARITY) || active.contains(MolView.STEREO)
        let size = labelSize * 0.72
        self.size = size
        self.h = h
        var parts: [[(String, String?)]] = lead.isEmpty ? [] : [lead.map { ($0, nil) }]
        if active.contains(MolView.GROUPS) {
            var seen = Set<String>()
            var list: [(String, String?)] = []
            for g in MoleculeInfo.groups(mol) where seen.insert(g.key).inserted { list.append(("● " + MoleculeInfo.name(g.key), g.color)) }
            parts.append(list)
        }
        if active.contains(MolView.GEOMETRY) {
            let m = mol.explicitH()
            var seen = Set<String>()
            var list: [(String, String?)] = []
            for g in MoleculeInfo.geometries(m, Embed3D.embed(m)) {
                let t = "\(m.atoms[g.atom].el): \(MoleculeInfo.name(g.key)), \(ParamModel.num(g.angle, 1))°"
                if seen.insert(t).inserted { list.append((t, nil)) }
            }
            parts.append(list)
        }
        if active.contains(MolView.COMPOSITION) {
            let tr = MoleculeNames.language == "tr"
            parts.append(MoleculeInfo.composition(mol).map { (el, p) -> (String, String?) in
                (tr ? "\(el) %\(ParamModel.num(p, 1))" : "\(el) \(ParamModel.num(p, 1))%", nil)
            })
        }
        if active.contains(MolView.STEREO), Stereo.centers(mol).contains(where: { mol.chiral[$0] == nil }) { parts.append([("* " + MoleculeInfo.name("unspecified"), "#AD1457")]) }
        var out: [[Item]] = []
        for p in parts {
            var row: [Item] = []
            var used: Float = 0
            for (t, c) in p {
                let wd = Self.wide(t, size)
                if !row.isEmpty && used + wd > w - 0.08 { out.append(row); row = []; used = 0 }
                row.append(Item(text: t, color: c, width: wd)); used += wd + size
            }
            if !row.isEmpty { out.append(row) }
        }
        rows = Array(out.prefix(Self.MAX_ROWS))
        footer = Float(rows.count) * size * 1.35
    }

    private static func wide(_ s: String, _ size: Float) -> Float {
        var sum = 0.0
        for u in s.utf16 {
            let ch = Character(UnicodeScalar(u) ?? " ")
            if u >= 0x1100 { sum += 1.05 } else if " ,:il".contains(ch) { sum += 0.32 } else if ch.isUppercase { sum += 0.72 } else { sum += 0.58 }
        }
        return Float(sum) * size
    }

    func drawFooter(_ lb: Lb) {
        for (r, row) in rows.enumerated() {
            let y = h - 0.03 - footer + Float(r) * size * 1.35
            var x: Float = 0.04
            for it in row { lb.t(x, y, it.text, size, it.color ?? ParamModel.LABEL_COLOR).tag("info:\(r)"); x += it.width + size }
        }
    }

    func highlight(_ b: VectorBuilder, _ m: Molecule, _ at: (Int) -> P, _ radius: (Int) -> Float) {
        if !on.contains(MolView.GROUPS) { return }
        for g in MoleculeInfo.groups(m) {
            for bd in m.bonds where g.atoms.contains(bd.a) && g.atoms.contains(bd.b) {
                let p = at(bd.a), q = at(bd.b)
                if hypotf(q.x - p.x, q.y - p.y) > 1e-5 {
                    b.bar(p.x, p.y, q.x, q.y, min(radius(bd.a), radius(bd.b)) * 0.8).fill(g.color).noStroke().alpha(0.3).tag("group:\(g.key)")
                }
            }
            for i in g.atoms { let p = at(i); b.circle(p.x, p.y, radius(i)).fill(g.color).noStroke().alpha(0.3).tag("group:\(g.key)") }
        }
    }

    func annotate(_ lb: Lb, _ m: Molecule, _ size: Float, _ place: (Int, Float) -> P) {
        if on.contains(MolView.STEREO) {
            let c = m.collapsedH()
            let heavy = m.atoms.indices.filter { m.atoms[$0].el != "H" }
            if c.atoms.count == heavy.count {
                for i in Stereo.centers(c) { let p = place(heavy[i], size); lb.c(p.x, p.y, Stereo.rs(c, i).map { "(\($0))" } ?? "*", size, "#AD1457").tag("stereo:\(heavy[i])") }
                for g in c.geo { if let t = Stereo.ez(c, g) { let p = place(heavy[g.a], size); lb.c(p.x, p.y, "(\(t))", size, "#AD1457").tag("stereo:\(heavy[g.a])") } }
            }
        }
        if on.contains(MolView.POLARITY) {
            for i in m.atoms.indices {
                let d = MoleculeInfo.partial(m, i)
                if d != 0 { let p = place(i, size); lb.c(p.x, p.y, d < 0 ? "δ⁻" : "δ⁺", size, d < 0 ? "#C62828" : "#1565C0").tag("delta:\(i)") }
            }
        }
        if on.contains(MolView.NUMBERS) {
            var n = 0
            for i in m.atoms.indices where m.atoms[i].el != "H" { n += 1; let p = place(i, size); lb.c(p.x, p.y, "\(n)", size, "#7B1FA2").tag("num:\(i)") }
        }
    }
}

/// Kutuya sığdırılmış 3B konumlar.
struct MolPlaced {
    let p: [Embed3D.V]
    let s: Float
    private let minX: Double, maxY: Double, ox: Float, oy: Float

    init(_ m: Molecule, wedge: Bool, _ x: MolExtras, _ rad: [Double], _ cap: Double, w: Float, h: Float, top: Float) {
        let raw = Embed3D.embed(m)
        let spin = wedge ? nil : x.spin, mid = Self.centered(raw)
        let q = spin != nil ? Embed3D.view(mid, 22 + spin!, 16) : Embed3D.planar(raw) ? raw : wedge && m.atoms.count <= 60 ? Self.flattest(m, raw) : Embed3D.view(raw, 22, 16)
        p = q
        var x0 = q.indices.map { q[$0].x - rad[$0] }.min()!, x1 = q.indices.map { q[$0].x + rad[$0] }.max()!
        var y0 = q.indices.map { q[$0].y - rad[$0] }.min()!, y1 = q.indices.map { q[$0].y + rad[$0] }.max()!
        if spin != nil { // dönerken ölçek değişmesin: bütün tur boyunca en geniş duruş
            let c = cos(16 * Double.pi / 180), n = sin(16 * Double.pi / 180), r = mid.map { hypot($0.x, $0.z) }
            x1 = mid.indices.map { r[$0] + rad[$0] }.max()!; x0 = -x1
            y0 = mid.indices.map { mid[$0].y * c - r[$0] * n - rad[$0] }.min()!; y1 = mid.indices.map { mid[$0].y * c + r[$0] * n + rad[$0] }.max()!
        }
        let availW = w - 0.08, availH = h - top - 0.04 - x.footer
        let fit = min(Double(availW) / (x1 - x0), Double(availH) / (y1 - y0))
        let sc = Float(min(fit, cap * Double(min(w, h))))
        s = sc
        minX = x0; maxY = y1
        ox = 0.04 + (availW - Float(x1 - x0) * sc) / 2
        oy = top + (availH - Float(y1 - y0) * sc) / 2
    }

    func at(_ i: Int) -> P { P(ox + Float(p[i].x - minX) * s, oy + Float(maxY - p[i].y) * s) }

    static let SPIN_PERIOD = 8.0
    private static func centered(_ p: [Embed3D.V]) -> [Embed3D.V] {
        let n = Double(p.count), c = Embed3D.V(p.reduce(0) { $0 + $1.x } / n, p.reduce(0) { $0 + $1.y } / n, p.reduce(0) { $0 + $1.z } / n)
        return p.map { $0 - c }
    }

    static func length(_ v: Embed3D.V) -> Double { (v.x * v.x + v.y * v.y + v.z * v.z).squareRoot() }

    /// Bağın iki ucunun derinlik farkı / bağ boyu bundan küçükse bağ düzlemde sayılır.
    static let IN_PLANE = 0.35

    /// Atomların üst üste binmediği, bağların çoğunun düzlemde kaldığı bakış açısı.
    private static func flattest(_ m: Molecule, _ raw: [Embed3D.V]) -> [Embed3D.V] {
        var best = raw
        var score = -1e9
        for pitch in [0, 15, -15, 30, -30, 45, -45, 60, -60] {
            for yaw in [0, 15, -15, 30, -30, 45, -45, 60, -60, 75, -75, 90] {
                let p = Embed3D.view(raw, Double(yaw), Double(pitch))
                var near = 0.75
                for i in p.indices { for j in p.indices where j > i { near = min(near, hypot(p[i].x - p[j].x, p[i].y - p[j].y)) } }
                var out = 0.0
                for b in m.bonds where abs(p[b.a].z - p[b.b].z) > IN_PLANE * length(p[b.a] - p[b.b]) {
                    out += m.atoms[b.a].el == "H" || m.atoms[b.b].el == "H" ? 0.03 : 0.12
                }
                let v = near - out - 0.0002 * Double(abs(pitch) + abs(yaw))
                if v > score + 1e-9 { score = v; best = p }
            }
        }
        return best
    }
}

extension MoleculeModel {
    func textColor(_ el: String) -> String? {
        switch el {
        case "O": return "#C62828"
        case "N": return "#1565C0"
        case "S": return "#9E7C00"
        case "Cl", "F": return "#2E7D32"
        case "Br": return "#6D4C41"
        case "P": return "#E65100"
        default: return nil
        }
    }

    /// v64 K13 2B yerleşimde her kiral merkez için bir bağ: (merkez, öne mi).
    func stereoBonds(_ m: Molecule, _ pts: [Layout2D.Pt]) -> [Bond: (Int, Bool)] {
        if m.chiral.isEmpty { return [:] }
        var out: [Bond: (Int, Bool)] = [:]
        let rings = m.rings()
        for c in m.chiral.keys.sorted() {
            let l = m.chiral[c]!
            func rank(_ n: Int) -> [Int] { [rings.contains { $0.contains(c) && $0.contains(n) } ? 1 : 0, m.chiral[n] != nil ? 1 : 0, m.degree(n), n] }
            let order = l.filter { $0 >= 0 && out[m.bondBetween(c, $0)!] == nil }.sorted { rank($0).lexicographicallyPrecedes(rank($1)) }
            for n in order {
                var sum = [0.0, 0.0, 0.0]
                var v: [[Double]?] = []
                for i in l {
                    if i < 0 { v.append(nil); continue }
                    let d = [pts[i].x - pts[c].x, pts[i].y - pts[c].y, i == n ? 1.0 : 0.0]
                    for k in 0...2 { sum[k] += d[k] }
                    v.append(d)
                }
                let f = Stereo.sign(v.map { $0 ?? [-sum[0], -sum[1], -1] })
                if abs(f) < 0.05 { continue }
                out[m.bondBetween(c, n)!] = (c, f > 0)
                break
            }
        }
        return out
    }

    /// Dolu (up) ya da kesikli kama; dar uç p.
    func wedgeBond(_ b: VectorBuilder, _ p: P, _ q: P, _ hw: Float, _ up: Bool) {
        let u = sciUnit(q.x - p.x, q.y - p.y)
        if up { b.poly([p.x, p.y, q.x - u.y * hw, q.y + u.x * hw, q.x + u.y * hw, q.y - u.x * hw], closed: true).solid("#37474F").width(0.5).tag("wedge"); return }
        for k in 0...5 {
            let t = (Float(k) + 0.5) / 6
            let x = p.x + (q.x - p.x) * t, y = p.y + (q.y - p.y) * t, o = hw * t
            b.line(x - u.y * o, y + u.x * o, x + u.y * o, y - u.x * o).width(1.2).tag("dash")
        }
    }

    /// Kama-kesikli gösterim: öne gelen bağ dolu kama, arkaya giden kesikli kama, düzlemdeki düz çizgi.
    func drawWedge(_ b: VectorBuilder, _ lb: Lb, _ mol: Molecule, _ x: MolExtras) {
        let m = mol.explicitH()
        let pl = MolPlaced(m, wedge: true, x, m.atoms.map { _ in x.annotated ? 0.7 : 0.42 }, 0.3, w: w, h: h, top: top)
        let fs = pl.s * 0.42
        x.highlight(b, m, pl.at) { _ in pl.s * 0.42 }
        for bd in m.bonds {
            let flip = m.degree(bd.b) > m.degree(bd.a)
            let i = flip ? bd.b : bd.a, j = flip ? bd.a : bd.b
            let pa = pl.at(i), pb = pl.at(j)
            let len = hypotf(pb.x - pa.x, pb.y - pa.y)
            if len < 1e-5 { continue }
            let ux = (pb.x - pa.x) / len, uy = (pb.y - pa.y) / len
            let g = min(fs * 0.62, len * 0.36)
            let ax = pa.x + ux * g, ay = pa.y + uy * g, cx = pb.x - ux * g, cy = pb.y - uy * g
            let dz = pl.p[j].z - pl.p[i].z
            let limit = MolPlaced.IN_PLANE * MolPlaced.length(pl.p[j] - pl.p[i])
            let hw = pl.s * 0.11
            if bd.order > 1 {
                for k in 0..<bd.order {
                    let o = (Float(k) - Float(bd.order - 1) / 2) * pl.s * 0.14
                    b.line(ax - uy * o, ay + ux * o, cx - uy * o, cy + ux * o).width(1.3).tag("bond")
                }
            } else if abs(dz) > limit {
                wedgeBond(b, P(ax, ay), P(cx, cy), hw, dz > 0)
            } else {
                b.line(ax, ay, cx, cy).width(1.3).tag("bond")
            }
        }
        for i in m.atoms.indices.sorted(by: { pl.p[$0].z != pl.p[$1].z ? pl.p[$0].z < pl.p[$1].z : $0 < $1 }) {
            let p = pl.at(i)
            lb.c(p.x, p.y, m.atoms[i].el + sup(m.atoms[i].charge), fs, textColor(m.atoms[i].el)).tag("atom:\(i)")
        }
        annotate3D(lb, m, x, pl, fs * 0.6) { _ in fs * 0.5 }
    }

    func annotate3D(_ lb: Lb, _ m: Molecule, _ x: MolExtras, _ pl: MolPlaced, _ size: Float, _ radius: (Int) -> Float) {
        if !x.annotated { return }
        let free = m.atoms.indices.map { MolFreeSides(m, $0, pl.at) }
        x.annotate(lb, m, size) { i, sz in
            let a = free[i].next(), p = pl.at(i), d = Double(radius(i) + sz * (0.6 + 0.35 * Float(abs(cos(a)))))
            return P(p.x + Float(cos(a) * d), p.y + Float(sin(a) * d))
        }
    }

    /// Tel kafes: her bağın yarısı kendi atomunun renginde.
    func drawWire(_ b: VectorBuilder, _ lb: Lb, _ mol: Molecule, _ x: MolExtras) {
        let m = mol.explicitH()
        let pl = MolPlaced(m, wedge: false, x, m.atoms.map { _ in x.annotated ? 0.6 : 0.15 }, 0.34, w: w, h: h, top: top)
        func col(_ i: Int) -> String { m.atoms[i].el == "H" ? "#90A4AE" : (Elements[m.atoms[i].el]?.color ?? "#9E9E9E") }
        x.highlight(b, m, pl.at) { _ in pl.s * 0.3 }
        for bd in byDepth(m, pl.p) {
            let a = pl.at(bd.a), c = pl.at(bd.b)
            let u = sciUnit(c.x - a.x, c.y - a.y)
            for k in 0..<bd.order {
                let o = (Float(k) - Float(bd.order - 1) / 2) * pl.s * 0.12
                let mx = (a.x + c.x) / 2 - u.y * o, my = (a.y + c.y) / 2 + u.x * o
                b.line(a.x - u.y * o, a.y + u.x * o, mx, my).stroke(col(bd.a)).width(2.2).tag("wire")
                b.line(mx, my, c.x - u.y * o, c.y + u.x * o).stroke(col(bd.b)).width(2.2).tag("wire")
            }
        }
        for i in m.atoms.indices where m.degree(i) == 0 { let p = pl.at(i); b.circle(p.x, p.y, pl.s * 0.12).solid(col(i)).tag("atom:\(i)") }
        annotate3D(lb, m, x, pl, pl.s * 0.3) { _ in pl.s * 0.08 }
    }

    /// Bağlar uzaktan yakına (eşitlikte yazım sırası).
    func byDepth(_ m: Molecule, _ p: [Embed3D.V]) -> [Bond] {
        let keyed = m.bonds.enumerated().map { (at: $0.offset, bond: $0.element, z: (p[$0.element.a].z + p[$0.element.b].z) / 2) }
        return keyed.sorted { $0.z != $1.z ? $0.z < $1.z : $0.at < $1.at }.map { $0.bond }
    }

    private static let VDW: [String: Double] = ["H": 1.2, "C": 1.7, "N": 1.55, "O": 1.52, "F": 1.47, "P": 1.8, "S": 1.8, "Cl": 1.75, "Br": 1.85, "I": 1.98]

    /// Van der Waals yarıçapı (Å).
    func vdw(_ el: String) -> Double { Self.VDW[el] ?? ((Elements[el]?.radius ?? 0.75) + 0.8) }

    /// Dolu kürede i küresinin görünen kenarı (merkeze göre, Å; y yukarı): komşu kürelerle kesişme eğrisini izler.
    func cut(_ p: [Embed3D.V], _ rad: [Double], _ i: Int) -> [P] {
        let ri = rad[i]
        let near = p.indices.filter { $0 != i && p[$0].z + rad[$0] <= p[i].z + ri && MolPlaced.length(p[$0] - p[i]) < ri + rad[$0] }
        let n = p.count > 80 ? 36 : 72
        return (0..<n).map { k -> P in
            let th: Double = 2 * .pi * Double(k) / Double(n)
            var phi: Double = .pi / 2
            for j in near {
                let d = p[j] - p[i]
                let dd: Double = d.x * d.x + d.y * d.y + d.z * d.z
                let kk: Double = (dd + ri * ri - rad[j] * rad[j]) / (2 * ri)
                let a: Double = d.x * cos(th) + d.y * sin(th)
                let big = hypot(a, d.z)
                if big <= abs(kk) { continue }
                let f = atan2(a, d.z) - acos(kk / big)
                if f > 0 && f < phi { phi = f }
            }
            let t = ri * sin(phi)
            return P(Float(t * cos(th)), Float(t * sin(th)))
        }
    }

    /// Dolu küre (CPK).
    func drawSpace(_ b: VectorBuilder, _ lb: Lb, _ mol: Molecule, _ x: MolExtras) {
        let m = mol.explicitH()
        let rad = m.atoms.map { vdw($0.el) }
        let pl = MolPlaced(m, wedge: false, x, x.annotated ? rad.map { $0 + 0.35 } : rad, 0.34, w: w, h: h, top: top)
        let p = pl.p, s = pl.s
        x.highlight(b, m, pl.at) { Float(rad[$0]) * s + s * 0.1 }
        let front = p.indices.map { p[$0].z + rad[$0] }
        let order = m.atoms.indices.sorted { front[$0] != front[$1] ? front[$0] < front[$1] : $0 < $1 }
        for (k, i) in order.enumerated() {
            let col = Elements[m.atoms[i].el]?.color ?? "#9E9E9E"
            let c = pl.at(i)
            let r = Float(rad[i]) * s
            let e = cut(p, rad, i)
            b.points(e.map { P(c.x + $0.x * s, c.y - $0.y * s) }, closed: true).fill(col).width(1).tag("atom:\(i)")
            let shiny = e.indices.allSatisfy { q in !(2...3).contains(q * 8 / e.count) || hypotf(e[q].x, e[q].y) > 0.7 * Float(rad[i]) }
            if shiny { b.shine(c.x, c.y, r) }
            let need = 0.42 * rad[i]
            let open = e.allSatisfy { Double(hypotf($0.x, $0.y)) > need }
                && !order.dropFirst(k + 1).contains { o in hypot(p[o].x - p[i].x, p[o].y - p[i].y) < rad[o] + need }
            if open { lb.c(c.x, c.y + r * 0.04, m.atoms[i].el + sup(m.atoms[i].charge), r * 0.6, light(col) ? nil : "#FFFFFF") }
        }
        annotate3D(lb, m, x, pl, s * 0.34) { Float(rad[$0]) * s }
    }
}
