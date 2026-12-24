import Foundation

/// Kristal örgüsü.
struct Lattice { let kind: String, title: String, description: String, facts: String }

/// v64 K13 (fen planı Madde 4) formülden gerçek 3B model (Android `Chem3D.kt`): küre ve silindirlerden kurulan molekül ve
/// kristal örgüleri. Kimlikler `mol:<görünüm>:<formül ya da ad>`, `lat:<tür>:<görünüm>:<hücre sayısı>`; `Catalog3D.byId` çözer.
enum Chem3D {
    static let BALL = "ball", FILL = "fill", WIRE = "wire"
    static let views = [BALL, FILL, WIRE]
    static let MOL = "mol:", LAT = "lat:"
    static let MAX_CELLS = 3
    static let MAX_ATOMS = 200

    static func viewTitle(_ v: String) -> String { v == FILL ? "Dolu küre" : v == WIRE ? "Tel kafes" : "Top-çubuk" }
    static func molId(_ view: String, _ text: String) -> String { "\(MOL)\(view):\(text.trimmingCharacters(in: .whitespacesAndNewlines))" }
    static func latId(_ kind: String, _ view: String, _ cells: Int) -> String { "\(LAT)\(kind):\(view):\(cells)" }
    static func dynamic(_ id: String) -> Bool { id.hasPrefix(MOL) || id.hasPrefix(LAT) }

    static let lattices: [Lattice] = [
        Lattice(kind: "nacl", title: "NaCl kristal örgüsü", description: "Yüzey merkezli kübik örgü: Na⁺ (mor), Cl⁻ (yeşil)", facts: "Koordinasyon sayısı 6 : 6; birim hücrede 4 Na⁺ ve 4 Cl⁻"),
        Lattice(kind: "cscl", title: "CsCl kristal örgüsü", description: "Küp köşelerinde Cl⁻, merkezde Cs⁺", facts: "Koordinasyon sayısı 8 : 8; birim hücrede 1 Cs⁺ ve 1 Cl⁻"),
        Lattice(kind: "diamond", title: "Elmas örgüsü", description: "Her karbon dört karbona bağlı (109,5°)", facts: "Koordinasyon sayısı 4; birim hücrede 8 karbon; doluluk %34"),
        Lattice(kind: "graphite", title: "Grafit örgüsü", description: "Altıgen katmanlar; katman arası 0,335 nm", facts: "Her karbon üç karbona bağlı; katmanlar arasında zayıf çekim"),
        Lattice(kind: "bcc", title: "Hacim merkezli kübik (bcc)", description: "Köşelerde ve merkezde atom: Fe, Na, W", facts: "Koordinasyon sayısı 8; birim hücrede 2 atom; doluluk %68"),
        Lattice(kind: "fcc", title: "Yüzey merkezli kübik (fcc)", description: "Köşelerde ve yüzlerde atom: Cu, Al, Au", facts: "Koordinasyon sayısı 12; birim hücrede 4 atom; doluluk %74"),
        Lattice(kind: "hcp", title: "Sıkı istifli altıgen (hcp)", description: "ABAB dizilen katmanlar: Mg, Zn, Ti", facts: "Koordinasyon sayısı 12; altıgen hücrede 6 atom; doluluk %74"),
    ]

    static func read(_ text: String) -> ChemResult? { Chem.tryRead(text).0 }
    static func tooLarge(_ r: ChemResult) -> Bool { r.mol.explicitH().atoms.count > MAX_ATOMS }
    static func name(_ r: ChemResult, _ text: String) -> String { r.known.map { MoleculeNames.name($0) } ?? Chem.pretty(text.trimmingCharacters(in: .whitespacesAndNewlines)) }

    static func item(_ id: String) -> CatalogItem? {
        if id.hasPrefix(MOL) {
            let rest = String(id.dropFirst(MOL.count))
            guard let c = rest.firstIndex(of: ":") else { return nil }
            let view = String(rest[..<c]), text = String(rest[rest.index(after: c)...])
            guard views.contains(view), let r = read(text), !tooLarge(r) else { return nil }
            let nm = name(r, text)
            return CatalogItem(id: id, name: nm, category: Catalog3D.CHEMISTRY, description: viewTitle(view)) { moleculeModel(id, nm, text, view)! }
        }
        if id.hasPrefix(LAT) {
            let p = id.dropFirst(LAT.count).split(separator: ":", omittingEmptySubsequences: false).map(String.init)
            guard let l = lattices.first(where: { $0.kind == p[0] }) else { return nil }
            let view = p.count > 1 && views.contains(p[1]) && p[1] != WIRE ? p[1] : BALL
            let n = min(max(p.count > 2 ? Int(p[2]) ?? 1 : 1, 1), MAX_CELLS)
            return CatalogItem(id: id, name: l.title, category: Catalog3D.CHEMISTRY, description: l.facts) { latticeModel(id, l.title, l, view, n) }
        }
        return nil
    }

    // MARK: molekül

    private static let VDW: [String: Double] = ["H": 1.2, "C": 1.7, "N": 1.55, "O": 1.52, "F": 1.47, "P": 1.8, "S": 1.8, "Cl": 1.75, "Br": 1.85, "I": 1.98]
    private static func colorOf(_ el: String) -> UInt32 {
        if el == "C" { return 0xFF42_4242 }
        if el == "H" { return 0xFFF5_F5F5 }
        return 0xFF00_0000 | (UInt32((Elements[el]?.color ?? "#9E9E9E").dropFirst(), radix: 16) ?? 0x9E9E9E)
    }
    private static func nameOf(_ el: String) -> String { PeriodicTable.find(el)?.name ?? el }
    private static func covalent(_ el: String) -> Double { Elements[el]?.radius ?? 0.75 }

    /// Aynı renkli küre ve silindirler tek parça olur.
    private final class Bag {
        let b: Catalog3D.B
        var order: [String] = [], groups: [String: (UInt32, [Mesh])] = [:]
        init(_ b: Catalog3D.B) { self.b = b }
        func add(_ name: String, _ color: UInt32, _ mesh: Mesh) {
            if groups[name] == nil { order.append(name); groups[name] = (color, []) }
            groups[name]!.1.append(mesh)
        }
        func done() { for n in order { let g = groups[n]!; b.mesh(n, Mesh.concat(g.1), g.0, smooth: true, shine: 0.6) } }
    }

    static func moleculeModel(_ id: String, _ name: String, _ text: String, _ view: String, boat: Bool = false) -> Model3D? {
        guard let r = read(text) else { return nil }
        let m = r.mol.explicitH(), pos = Embed3D.embedFull(m, boat: boat)
        return Catalog3D.model(id, name, 25, 14) { b in let bag = Bag(b); atoms(bag, m, pos, view); bag.done() }
    }

    private static func atoms(_ bag: Bag, _ m: Molecule, _ pos: [Embed3D.V], _ view: String) {
        let rad: [Double] = m.atoms.map { a in view == FILL ? (VDW[a.el] ?? covalent(a.el) + 0.8) : view == WIRE ? 0.11 : 0.2 + 0.3 * covalent(a.el) }
        var lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9]
        for (i, p) in pos.enumerated() { let c = [p.x, p.y, p.z]; for k in 0..<3 { lo[k] = min(lo[k], c[k] - rad[i]); hi[k] = max(hi[k], c[k] + rad[i]) } }
        let k = min(0.45, 1.6 / max(hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]))
        func at(_ i: Int) -> V3 { V3(Float((pos[i].x - (lo[0] + hi[0]) / 2) * k), Float((pos[i].y - lo[1]) * k), Float((pos[i].z - (lo[2] + hi[2]) / 2) * k)) }
        let seg = m.atoms.count > 60 ? 10 : m.atoms.count > 24 ? 12 : 16
        for i in m.atoms.indices { bag.add(nameOf(m.atoms[i].el), colorOf(m.atoms[i].el), Generators3D.sphere(at(i), Float(rad[i] * k), view == WIRE ? 8 : seg, view == WIRE ? 4 : seg / 2)) }
        if view == FILL { return }
        for b in m.bonds {
            let p = at(b.a), q = at(b.b), side = sideOf(m, pos, b.a, b.b)
            let r = Float((view == WIRE ? 0.075 : b.order == 1 ? 0.085 : 0.06) * k), gap = Float((view == WIRE ? 0.2 : 0.13) * k)
            let offs: [Float] = b.order == 2 ? [-gap, gap] : b.order == 3 ? [-gap * 1.5, 0, gap * 1.5] : [0]
            for o in offs {
                let d = side * o
                if view == WIRE {
                    let c = (p + q) * 0.5 + d
                    bag.add(nameOf(m.atoms[b.a].el), colorOf(m.atoms[b.a].el), Generators3D.cylinder(p + d, c, r, 7))
                    bag.add(nameOf(m.atoms[b.b].el), colorOf(m.atoms[b.b].el), Generators3D.cylinder(c, q + d, r, 7))
                } else { bag.add("Bağlar", 0xFFCF_D8DC, Generators3D.cylinder(p + d, q + d, r, m.atoms.count > 60 ? 6 : 8)) }
            }
        }
    }

    /// Çift bağın ayrılma yönü: molekül düzleminde, bağa dik.
    private static func sideOf(_ m: Molecule, _ pos: [Embed3D.V], _ a: Int, _ b: Int) -> V3 {
        let d = (pos[b] - pos[a]).norm()
        for (i, o) in [(a, b), (b, a)] { for n in m.neighbors(i) where n != o { let e = pos[n] - pos[i], u = e - d * e.dot(d); if u.len() > 0.2 { let z = u.norm(); return V3(Float(z.x), Float(z.y), Float(z.z)) } } }
        let t = abs(d.y) < 0.9 ? Embed3D.V(0, 1, 0) : Embed3D.V(1, 0, 0), z = (t - d * t.dot(d)).norm()
        return V3(Float(z.x), Float(z.y), Float(z.z))
    }

    // MARK: kristal örgüleri

    private struct Site { let x: Double, y: Double, z: Double, el: Int }

    private static func basis(_ kind: String) -> [Site] {
        let f: [(Double, Double, Double)] = [(0, 0, 0), (0, 0.5, 0.5), (0.5, 0, 0.5), (0.5, 0.5, 0)]
        let base = f.map { Site(x: $0.0, y: $0.1, z: $0.2, el: 0) }
        switch kind {
        case "nacl": return base + f.map { Site(x: ($0.0 + 0.5).truncatingRemainder(dividingBy: 1), y: $0.1, z: $0.2, el: 1) }
        case "cscl": return [Site(x: 0, y: 0, z: 0, el: 0), Site(x: 0.5, y: 0.5, z: 0.5, el: 1)]
        case "diamond": return base + f.map { Site(x: $0.0 + 0.25, y: $0.1 + 0.25, z: $0.2 + 0.25, el: 0) }
        case "bcc": return [Site(x: 0, y: 0, z: 0, el: 0), Site(x: 0.5, y: 0.5, z: 0.5, el: 0)]
        default: return base
        }
    }

    private static func kinds(_ kind: String) -> [(name: String, color: UInt32, r: Double)] {
        switch kind {
        case "nacl": return [("Klor (Cl⁻)", 0xFF66_BB6A, 0.321), ("Sodyum (Na⁺)", 0xFF95_75CD, 0.179)]
        case "cscl": return [("Klor (Cl⁻)", 0xFF66_BB6A, 0.44), ("Sezyum (Cs⁺)", 0xFF7E_57C2, 0.426)]
        case "diamond": return [("Karbon", 0xFF45_5A64, 3.0.squareRoot() / 8)]
        case "graphite": return [("Karbon", 0xFF45_5A64, 0.5)]
        case "bcc": return [("Metal atomu", 0xFF90_A4AE, 3.0.squareRoot() / 4)]
        case "fcc": return [("Metal atomu", 0xFFD9_8E4A, 2.0.squareRoot() / 4)]
        default: return [("Metal atomu", 0xFFB0_BEC5, 0.5)]
        }
    }

    static func latticeModel(_ id: String, _ name: String, _ l: Lattice, _ view: String, _ cells: Int) -> Model3D {
        Catalog3D.model(id, name, 28, 16) { b in
            let bag = Bag(b)
            if l.kind == "graphite" || l.kind == "hcp" { hexagonal(bag, l.kind, view, cells) } else { cubic(bag, l.kind, view, cells) }
            bag.done()
        }
    }

    private static func cubic(_ bag: Bag, _ kind: String, _ view: String, _ n: Int) {
        let ks = kinds(kind), fill = view == FILL, s = 1.5 / Double(n), h = Double(n) / 2, lim = Double(n) + 1e-6
        var sites: [Site] = [], seen = Set<[Int]>()
        for i in 0...n { for j in 0...n { for k in 0...n { for b in basis(kind) {
            let x = Double(i) + b.x, y = Double(j) + b.y, z = Double(k) + b.z
            if x > lim || y > lim || z > lim { continue }
            if seen.insert([Int(x * 8 + 0.5), Int(y * 8 + 0.5), Int(z * 8 + 0.5)]).inserted { sites.append(Site(x: x, y: y, z: z, el: b.el)) }
        } } } }
        func at(_ a: Site) -> V3 { V3(Float((a.x - h) * s), Float((a.y + (fill ? ks[a.el].r : 0.16)) * s), Float((a.z - h) * s)) }
        let scale = fill ? 1.0 : kind == "diamond" ? 0.42 : ks.count == 2 ? 0.42 : 0.4, seg = sites.count > 200 ? 8 : sites.count > 60 ? 10 : 14
        for a in sites { bag.add(ks[a.el].name, ks[a.el].color, Generators3D.sphere(at(a), Float(ks[a.el].r * scale * s), seg, seg / 2)) }
        if fill { return }
        if kind != "bcc" && kind != "fcc" {
            let d0 = kind == "nacl" ? 0.5 : kind == "cscl" ? 3.0.squareRoot() / 2 : 3.0.squareRoot() / 4, r = Float((kind == "diamond" ? 0.03 : 0.014) * s)
            for i in sites.indices { for j in sites.indices where j > i {
                let a = sites[i], b = sites[j], dx = a.x - b.x, dy = a.y - b.y, dz = a.z - b.z
                if abs((dx * dx + dy * dy + dz * dz).squareRoot() - d0) < 1e-3 { bag.add("Bağlar", 0xFFCF_D8DC, Generators3D.cylinder(at(a), at(b), r, 6)) }
            } }
        }
        if kind != "nacl" { frame(bag, n, s) }
    }

    private static func frame(_ bag: Bag, _ n: Int, _ s: Double) {
        func p(_ x: Int, _ y: Int, _ z: Int) -> V3 { V3(Float((Double(x) - Double(n) / 2) * s), Float((Double(y) + 0.16) * s), Float((Double(z) - Double(n) / 2) * s)) }
        let r = Float(0.012 * s)
        for i in 0...n { for j in 0...n { for (a, b) in [(p(0, i, j), p(n, i, j)), (p(i, 0, j), p(i, n, j)), (p(i, j, 0), p(i, j, n))] { bag.add("Birim hücre", 0xFF60_7D8B, Generators3D.cylinder(a, b, r, 6)) } } }
    }

    private static func hexagonal(_ bag: Bag, _ kind: String, _ view: String, _ n: Int) {
        let k0 = kinds(kind)[0], fill = view == FILL, graphite = kind == "graphite", q3 = 3.0.squareRoot()
        let h = graphite ? 0.335 / 0.142 : (8.0 / 3).squareRoot()
        var pts: [(Double, Double, Double)] = []
        if graphite {
            let rMax = 1 + 1.7 * Double(n)
            for l in 0...2 { let shift = l == 1 ? 1.0 : 0; for i in -8...8 { for j in -8...8 { for b in 0...1 {
                let x = 1.5 * Double(i + j) + Double(b) + 1, z = q3 / 2 * Double(i - j)
                if (x * x + z * z).squareRoot() <= rMax { pts.append((x + shift, Double(l) * h, z)) }
            } } } }
        } else {
            for l in 0...(2 * n) { for i in -6...6 { for j in -6...6 {
                let b = l % 2 == 1, x = Double(i) + Double(j) / 2 + (b ? 0.5 : 0), z = q3 / 2 * Double(j) + (b ? q3 / 6 : 0)
                if max(abs(z) * 2 / q3, abs(x) + abs(z) / q3) <= Double(n) + 1e-6 { pts.append((x, Double(l) * h / 2, z)) }
            } } }
        }
        let ext = pts.map { max(abs($0.0), abs($0.2)) }.max()! * 2 + 1, s = min(1.7 / ext, 1.7 / (pts.map(\.1).max()! + 1)), rr = k0.r * (fill ? 1 : graphite ? 0.3 : 0.4)
        func at(_ p: (Double, Double, Double)) -> V3 { V3(Float(p.0 * s), Float((p.1 + rr) * s), Float(p.2 * s)) }
        let seg = pts.count > 60 ? 8 : 14
        for p in pts { bag.add(k0.name, k0.color, Generators3D.sphere(at(p), Float(rr * s), seg, seg / 2)) }
        if fill { return }
        if graphite {
            for i in pts.indices { for j in pts.indices where j > i {
                let a = pts[i], b = pts[j], dx = a.0 - b.0, dz = a.2 - b.2
                if a.1 == b.1 && abs((dx * dx + dz * dz).squareRoot() - 1) < 1e-3 { bag.add("Bağlar", 0xFFCF_D8DC, Generators3D.cylinder(at(a), at(b), Float(0.06 * s), 5)) }
            } }
            return
        }
        let r = Float(0.025 * s), c: [(Double, Double)] = (0..<6).map { i in let t = Double.pi / 3 * Double(i); return (Double(n) * cos(t), Double(n) * sin(t)) }
        for l in 0...n { for i in 0..<6 { let a = c[i], b = c[(i + 1) % 6]; bag.add("Birim hücre", 0xFF60_7D8B, Generators3D.cylinder(at((a.0, Double(l) * h, a.1)), at((b.0, Double(l) * h, b.1)), r, 6)) } }
        for a in c { bag.add("Birim hücre", 0xFF60_7D8B, Generators3D.cylinder(at((a.0, 0, a.1)), at((a.0, Double(n) * h, a.1)), r, 6)) }
    }
}
