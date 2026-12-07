import Foundation

/// v58 B4.3 3B simetri (Android `Symmetry3` ile aynı): X, Y ya da Z düzlemine göre ayna; dörtlü (X ve Z aynası); bir eksen
/// çevresinde N kopya (dönel; `mirrored` ise her dilimin aynası da). Dönüşümler `center` çevresinde uygulanır. Kopyalar aynı
/// simetri grup kimliğini (`Stroke3.sym`) taşır; birlikte seçilir ve silinir.
struct Symmetry3: Equatable {
    static let none = 0
    static let mirrorX = 1
    static let mirrorY = 2
    static let mirrorZ = 3
    static let quad = 4
    static let radial = 5

    static let identity: [Float] = [1, 0, 0, 0, 1, 0, 0, 0, 1]

    var kind: Int = Symmetry3.none
    var center: V3 = V3(0, 0, 0)
    /// Dairesel simetride kopya sayısı (2–24).
    var count: Int = 6
    var mirrored: Bool = false
    /// Dairesel simetrinin ekseni (0 X, 1 Y, 2 Z).
    var axis: Int = 1

    init(_ kind: Int = Symmetry3.none, center: V3 = V3(0, 0, 0), count: Int = 6, mirrored: Bool = false, axis: Int = 1) {
        self.kind = kind; self.center = center; self.count = count; self.mirrored = mirrored; self.axis = axis
    }

    var active: Bool { kind != Symmetry3.none }

    /// Asıl dahil bütün kopyaların 3×3 dönüşümleri (satır sıralı; ilki birim).
    func matrices() -> [[Float]] {
        switch kind {
        case Symmetry3.mirrorX: return [Symmetry3.identity, Symmetry3.diag(-1, 1, 1)]
        case Symmetry3.mirrorY: return [Symmetry3.identity, Symmetry3.diag(1, -1, 1)]
        case Symmetry3.mirrorZ: return [Symmetry3.identity, Symmetry3.diag(1, 1, -1)]
        case Symmetry3.quad: return [Symmetry3.identity, Symmetry3.diag(-1, 1, 1), Symmetry3.diag(1, 1, -1), Symmetry3.diag(-1, 1, -1)]
        case Symmetry3.radial:
            let n = min(max(count, 2), 24)
            let rots = (0..<n).map { k in Symmetry3.rotation(axis, 2.0 * Double.pi * Double(k) / Double(n)) }
            // Aynalı dairesel: eksenden geçen düzleme göre ayna, sonra her açıyla döndürme
            return mirrored ? rots + rots.map { Symmetry3.mul($0, Symmetry3.mirrorFor(axis)) } : rots
        default: return [Symmetry3.identity]
        }
    }

    /// `points` (x y z üçlüleri) için kopyalar; ilki asıl noktalar.
    func copies(_ points: [Float]) -> [[Float]] {
        matrices().enumerated().map { i, m in i == 0 ? points : transform(m, points) }
    }

    func transform(_ m: [Float], _ points: [Float]) -> [Float] {
        var out = [Float](repeating: 0, count: points.count)
        var i = 0
        while i + 2 < points.count {
            let x = points[i] - center.x, y = points[i + 1] - center.y, z = points[i + 2] - center.z
            out[i] = m[0] * x + m[1] * y + m[2] * z + center.x
            out[i + 1] = m[3] * x + m[4] * y + m[5] * z + center.y
            out[i + 2] = m[6] * x + m[7] * y + m[8] * z + center.z
            i += 3
        }
        return out
    }

    private static func diag(_ a: Float, _ b: Float, _ c: Float) -> [Float] { [a, 0, 0, 0, b, 0, 0, 0, c] }

    private static func mirrorFor(_ axis: Int) -> [Float] { axis == 0 ? diag(1, -1, 1) : diag(-1, 1, 1) }

    static func rotation(_ axis: Int, _ rad: Double) -> [Float] {
        let c = Float(cos(rad)), s = Float(sin(rad))
        switch axis {
        case 0: return [1, 0, 0, 0, c, -s, 0, s, c]
        case 1: return [c, 0, s, 0, 1, 0, -s, 0, c]
        default: return [c, -s, 0, s, c, 0, 0, 0, 1]
        }
    }

    static func mul(_ a: [Float], _ b: [Float]) -> [Float] {
        (0..<9).map { k in
            let r = k / 3, c = k % 3
            return a[3 * r] * b[c] + a[3 * r + 1] * b[3 + c] + a[3 * r + 2] * b[6 + c]
        }
    }
}

/// v58 B4.1/B4.2/B4.4 çizim kılavuzu yaslaması (Android `Assist3` ile aynı): çizgi düzlemin yerel koordinatlarında en yakın
/// eksene (ızgara: düzlemin iki ekseni; izometrik: dünya X, Y ve Z eksenlerinin düzlemdeki izleri) yaslanır ve başlangıç
/// noktasından geçen düz çizgi olur.
enum Assist3 {
    static let off = 0
    static let grid = 1
    static let iso = 2

    /// Düzlemin yerel koordinatlarında (birim) eksen yönleri.
    static func axes(_ plane: Plane3, _ mode: Int) -> [[Float]] {
        switch mode {
        case grid: return [[1, 0], [0, 1]]
        case iso:
            var out: [[Float]] = []
            for w in [V3(1, 0, 0), V3(0, 1, 0), V3(0, 0, 1)] {
                let a = w.dot(plane.u), b = w.dot(plane.v)
                let len = (a * a + b * b).squareRoot()
                if len < 0.3 { continue }
                let d: [Float] = [a / len, b / len]
                // Neredeyse aynı yöndekiler bir kez
                if !out.contains(where: { abs($0[0] * d[0] + $0[1] * d[1]) > 0.995 }) { out.append(d) }
            }
            return out
        default: return []
        }
    }

    /// Yerel noktaları (`ab` a b çiftleri) başlangıçtan en yakın eksen boyunca düz çizgiye indirir; eksen yoksa aynen.
    static func snap(_ ab: [Float], _ axes: [[Float]]) -> [Float] {
        if axes.isEmpty || ab.count < 4 { return ab }
        let sa = ab[0], sb = ab[1]
        let da = ab[ab.count - 2] - sa, db = ab[ab.count - 1] - sb
        let len = (da * da + db * db).squareRoot()
        if len < 1e-6 { return ab }
        let axis = axes.max(by: { abs($0[0] * da + $0[1] * db) < abs($1[0] * da + $1[1] * db) })!
        var out = [Float](repeating: 0, count: ab.count)
        for i in 0..<(ab.count / 2) {
            let t = (ab[2 * i] - sa) * axis[0] + (ab[2 * i + 1] - sb) * axis[1]
            out[2 * i] = sa + axis[0] * t; out[2 * i + 1] = sb + axis[1] * t
        }
        return out
    }

    /// Dünya noktalarını düzlemde yaslar (düzlemden çıkmaz).
    static func snapWorld(_ points: [Float], _ plane: Plane3, _ mode: Int) -> [Float] {
        let ax = axes(plane, mode)
        if ax.isEmpty || points.count < 6 { return points }
        let n = points.count / 3
        var ab = [Float](repeating: 0, count: n * 2)
        for i in 0..<n {
            let (a, b) = plane.local(V3(points[3 * i], points[3 * i + 1], points[3 * i + 2]))
            ab[2 * i] = a; ab[2 * i + 1] = b
        }
        let s = snap(ab, ax)
        var out = [Float](repeating: 0, count: points.count)
        for i in 0..<n {
            let w = plane.world(s[2 * i], s[2 * i + 1])
            out[3 * i] = w.x; out[3 * i + 1] = w.y; out[3 * i + 2] = w.z
        }
        return out
    }
}


/// v59 C3 kılavuzların ekranda çizimi: ızgara/izometrik çizgileri (dünya parçaları) ve ufuk çizgisi. Kotlin `GuideLines3`
/// ile aynı sonuç.
enum GuideLines3 {
    /// Izgara görünüşü: aralık (dünya), renk (ARGB), örtücülük, kalınlık (nokta).
    struct Style: Equatable {
        var spacing: Float = 0.25
        var color: Int32 = Int32(bitPattern: 0xFF4A_90E2)
        var opacity: Float = 0.35
        var width: Float = 1
    }

    /// Etkin düzlemde, merkez çevresinde `extent` yarıçaplı kare içinde ızgara çizgileri (her çizgi 6 sayı); en çok 400.
    static func lines(_ plane: Plane3, _ mode: Int, _ spacing: Float, _ extent: Float = 2) -> [Float] {
        if mode == Assist3.off || spacing <= 0 { return [] }
        let axes = Assist3.axes(plane, mode)
        var out: [Float] = []
        let n = min(Int(extent / spacing), 60)
        for ax in axes {
            let px = -ax[1], py = ax[0]
            for k in -n...n {
                let off = Float(k) * spacing
                let a0 = px * off - ax[0] * extent, b0 = py * off - ax[1] * extent
                let a1 = px * off + ax[0] * extent, b1 = py * off + ax[1] * extent
                let p = plane.world(a0, b0), q = plane.world(a1, b1)
                out += [p.x, p.y, p.z, q.x, q.y, q.z]
                if out.count >= 400 * 6 { return out }
            }
        }
        return out
    }

    /// Ufuk çizgisi: göz yüksekliğindeki yatay düzlemin sonsuzdaki izi (ekran x0 y0 x1 y1); dik bakışta nil.
    static func horizon(_ view: View3) -> [Float]? {
        let t = view.toViewer
        let fx = -t.x, fz = -t.z
        let fl = (fx * fx + fz * fz).squareRoot()
        if fl < 1e-3 { return nil }
        let f = V3(fx / fl, 0, fz / fl)
        let r = V3(-f.z, 0, f.x)
        let eye = view.perspective ? view.eye : V3(0, 0, 0)
        let d: Float = 1e4
        if !view.perspective && abs(t.y) > 0.98 { return nil }
        let pa = eye + f * d - r * (d * 2), pb = eye + f * d + r * (d * 2)
        let a = view.project(pa), b = view.project(pb)
        if a[3] <= 0 || b[3] <= 0 { return nil }
        return [a[0], a[1], b[0], b[1]]
    }
}
