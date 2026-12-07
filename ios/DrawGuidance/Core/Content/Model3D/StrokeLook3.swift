import Foundation

/// v59 C1.2 3B fırça dokuları (Android `Grain3` ile aynı değerler). İlk altısı 2B fırçaların yerleşik dokuları
/// (`V56Textures`); "kuru fırça" yalnız 3B'de (çizgi boyunca uzayan lifler). Karo `SIZE`×`SIZE`, değer 0..1.
enum Grain3 {
    static let NONE = 0, PAPER = 1, CANVAS = 2, CHARCOAL = 3, NOISE = 4, DOTS = 5, HATCH = 6, DRYBRUSH = 7
    static let COUNT = 7
    /// Davranış: çizgi boyunca kayar, düzleme/yüzeye sabit (kağıt) ya da ekranı izler.
    static let MOVING = 0, PLANE = 1, SCREEN = 2
    static let SIZE = 128
    /// Düzleme sabit dokunun bir karosunun dünya boyu (ölçek 1'de).
    static let PLANE_TILE: Float = 0.6
    static let NAMES = ["paper", "canvas", "charcoal", "noise", "dots", "hatch", "drybrush"]

    private static func hash(_ x: Int, _ y: Int, _ seed: Int) -> Float {
        var h = Int32(truncatingIfNeeded: x) &* 374761393 &+ Int32(truncatingIfNeeded: y) &* 668265263 &+ Int32(truncatingIfNeeded: seed) &* 1442695041
        h = (h ^ Int32(bitPattern: UInt32(bitPattern: h) >> 13)) &* 1274126177
        h = h ^ Int32(bitPattern: UInt32(bitPattern: h) >> 16)
        return Float(h & 0xFFFF) / 65535
    }

    private static func noise(_ x: Int, _ y: Int, _ cx: Int, _ cy: Int, _ seed: Int) -> Float {
        let nx = SIZE / cx, ny = SIZE / cy
        let ix = x / cx, iy = y / cy
        let fx = Float(x % cx) / Float(cx), fy = Float(y % cy) / Float(cy)
        let sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy)
        let a = hash(ix % nx, iy % ny, seed), b = hash((ix + 1) % nx, iy % ny, seed)
        let c = hash(ix % nx, (iy + 1) % ny, seed), d = hash((ix + 1) % nx, (iy + 1) % ny, seed)
        let top = a + (b - a) * sx, bottom = c + (d - c) * sx
        return top + (bottom - top) * sy
    }

    private static func ramp(_ v: Float, _ lo: Float, _ hi: Float) -> Float { min(max((v - lo) / (hi - lo), 0), 1) }

    /// Karodaki (x, y) değeri; `grain` 1..`COUNT`.
    static func value(_ grain: Int, _ x: Int, _ y: Int) -> Float {
        if grain >= 1 && grain <= 6 { return V56Textures.value(V56Textures.PREFIX + NAMES[grain - 1], x, y) }
        guard grain == DRYBRUSH else { return 1 }
        let px = Bitmaps.floorMod(x, SIZE), py = Bitmaps.floorMod(y, SIZE)
        let v1: Float = 0.65 * noise(px, py, 64, 2, 21)
        let v2: Float = 0.35 * noise(px, py, 16, 4, 22)
        return ramp(v1 + v2, 0.32, 0.58)
    }

    private static var tiles: [Int: [Float]] = [:]
    private static let lock = NSLock()

    /// Bütün karo (satır satır); önbellekli.
    static func tile(_ grain: Int) -> [Float] {
        let g = min(max(grain, 1), COUNT)
        lock.lock(); defer { lock.unlock() }
        if let t = tiles[g] { return t }
        let t = (0..<(SIZE * SIZE)).map { value(g, $0 % SIZE, $0 / SIZE) }
        tiles[g] = t
        return t
    }

    /// Karo birimindeki (u, v) noktasında çift doğrusal değer, döşenir.
    static func sample(_ grain: Int, _ u: Float, _ v: Float) -> Float {
        if grain == NONE { return 1 }
        let t = tile(grain)
        let x = u * Float(SIZE) - 0.5, y = v * Float(SIZE) - 0.5
        let x0 = Int(x.rounded(.down)), y0 = Int(y.rounded(.down))
        let fx = x - Float(x0), fy = y - Float(y0)
        func at(_ ix: Int, _ iy: Int) -> Float { t[Bitmaps.floorMod(iy, SIZE) * SIZE + Bitmaps.floorMod(ix, SIZE)] }
        let a = at(x0, y0) + (at(x0 + 1, y0) - at(x0, y0)) * fx
        let b = at(x0, y0 + 1) + (at(x0 + 1, y0 + 1) - at(x0, y0 + 1)) * fx
        return a + (b - a) * fy
    }

    /// Dokunun örtücülüğe etkisi: derinlik 0 → 1, derinlik 1 → değerin kendisi.
    static func factor(_ value: Float, _ depth: Float) -> Float { 1 - min(max(depth, 0), 1) * (1 - value) }

    /// Düzlemin iki ekseni (normale dik).
    static func planeAxes(_ n: V3) -> (V3, V3) {
        let up = abs(n.y) > 0.9 ? V3(1, 0, 0) : V3(0, 1, 0)
        let u = n.cross(up).normalized()
        return (u, n.cross(u).normalized())
    }
}

/// v59 C1.7 damga şekilleri (Android `Stamp3`). Yerel koordinatlar −1..1; `radial` kenarda 1.
enum Stamp3 {
    static let NONE = 0, DOT = 1, LEAF = 2, STAR = 3
    static let ALL = [NONE, DOT, LEAF, STAR]
    private static let LEAF_C: Float = 0.75, LEAF_R: Float = 1.25, STAR_INNER: Float = 0.45

    static func radial(_ kind: Int, _ x: Float, _ y: Float) -> Float {
        switch kind {
        case LEAF:
            let a = (x * x + (y - LEAF_C) * (y - LEAF_C)).squareRoot()
            let b = (x * x + (y + LEAF_C) * (y + LEAF_C)).squareRoot()
            return max(a, b) / LEAF_R
        case STAR:
            let r = (x * x + y * y).squareRoot()
            let a = atan2(y, x) + Float.pi / 2
            var f = a * 5 / (2 * Float.pi)
            f -= f.rounded(.down)
            let edge = STAR_INNER + (1 - STAR_INNER) * abs(f - 0.5) * 2
            return r / edge
        default:
            return (x * x + y * y).squareRoot()
        }
    }

    static func defaultSpacing(_ kind: Int) -> Float { kind == LEAF ? 0.9 : kind == STAR ? 1.1 : 0.5 }
}

/// v59 C1.6 çizgi malzemesi (Android `Material3` ile aynı formül).
enum Material3 {
    static let TOON = 0, MATTE = 1, SATIN = 2, GLOSSY = 3, METAL = 4
    static let ALL = [TOON, MATTE, SATIN, GLOSSY, METAL]

    /// (parlama gücü, üs, yayınık çarpanı).
    static func params(_ kind: Int, _ gloss: Float) -> (Float, Float, Float) {
        let g = min(max(gloss, 0), 1), k = 0.4 + 0.6 * g
        switch kind {
        case SATIN: return (0.25 * k, 8 + 16 * g, 1)
        case GLOSSY: return (0.6 * k, 24 + 72 * g, 1)
        case METAL: return (0.9 * k, 16 + 48 * g, 0.6)
        default: return (0, 1, 1)
        }
    }

    /// Işıklı renk; `v` kesitteki konum, `lt` = (S·L, T·L, S·H, T·H).
    static func shade(_ kind: Int, _ gloss: Float, _ color: Int32, _ v: Float, _ lt: [Float], _ ambient: Float, _ intensity: Float) -> Int32 {
        if kind == TOON { return color }
        let q = max(0, 1 - v * v).squareRoot()
        let ndl = lt[0] * v + lt[1] * q, ndh = lt[2] * v + lt[3] * q
        let p = params(kind, gloss)
        let diff = (ambient + (1 - ambient) * max(ndl, 0) * intensity) * p.2
        let spec: Float = p.0 > 0 ? p.0 * pow(max(ndh, 0), p.1) : 0
        let metal = kind == METAL
        let u = UInt32(bitPattern: color)
        func ch(_ sh: UInt32) -> UInt32 {
            let c = Float((u >> sh) & 0xFF) / 255
            let out = c * diff + spec * (metal ? c : 1)
            return UInt32(min(max(out, 0), 1) * 255 + 0.5) << sh
        }
        return Int32(bitPattern: (u & 0xFF00_0000) | ch(16) | ch(8) | ch(0))
    }

    static func terms(_ s: V3, _ t: V3, _ l: V3, _ e: V3) -> [Float] {
        let h = (l + e).normalized()
        return [s.dot(l), t.dot(l), s.dot(h), t.dot(h)]
    }
}

/// v59 çizginin çizimde kullanılan görünüşü (Android `StrokeLook3`).
struct StrokeLook3 {
    var hardness: Float = 1
    var grain: Int = Grain3.NONE
    var grainMode: Int = Grain3.MOVING
    var grainScale: Float = 1
    var grainDepth: Float = 0.6
    var wetEdge: Float = 0
    var burntEdge: Float = 0
    var material: Int = Material3.TOON
    var gloss: Float = 0.5
    var stamp: Int = Stamp3.NONE
    var spacing: Float = 0
    var jitterLong: Float = 0
    var stampRotation: Float = 0
    var glaze = false
    var accumulate = false

    static let PLAIN = StrokeLook3()

    var stamped: Bool { stamp != Stamp3.NONE || spacing > 0 }
    var advanced: Bool { hardness < 0.999 || grain != Grain3.NONE || wetEdge > 0 || burntEdge > 0 || material != Material3.TOON || stamped }
    var stampKind: Int { stamp != Stamp3.NONE ? stamp : spacing > 0 ? Stamp3.DOT : Stamp3.NONE }
    var stampSpacing: Float { spacing > 0 ? spacing : Stamp3.defaultSpacing(stampKind) }

    static func smoothstep(_ e0: Float, _ e1: Float, _ x: Float) -> Float {
        let t = min(max((x - e0) / (e1 - e0), 0), 1)
        return t * t * (3 - 2 * t)
    }

    /// Kesitteki `v` için örtücülük çarpanı: kenar sertliği ve ıslak kenar.
    func profile(_ v: Float) -> Float {
        let a = abs(v)
        if a > 1 { return 0 }
        var f: Float = hardness >= 0.999 ? 1 : 1 - StrokeLook3.smoothstep(min(max(hardness, 0), 0.995), 1, a)
        if wetEdge > 0 { f *= (1 - 0.55 * wetEdge) + 0.55 * wetEdge * StrokeLook3.smoothstep(0.35, 0.95, a) }
        return f
    }

    /// Yanık kenar: kenara doğru koyulaşan renk.
    func burn(_ color: Int32, _ v: Float) -> Int32 {
        guard burntEdge > 0 else { return color }
        let k = 1 - 0.45 * burntEdge * StrokeLook3.smoothstep(0.5, 1, abs(v))
        let u = UInt32(bitPattern: color)
        func ch(_ sh: UInt32) -> UInt32 { UInt32(min(max(Int(Float((u >> sh) & 0xFF) * k + 0.5), 0), 255)) << sh }
        return Int32(bitPattern: (u & 0xFF00_0000) | ch(16) | ch(8) | ch(0))
    }

    /// v59 C1.9 çift fırça: uç bu fırçadan; doku ve (bu fırçada yoksa) damga ikinci fırçadan (Android ile aynı).
    static func of(_ style: BrushStyle3) -> StrokeLook3 {
        guard let id = style.dual else { return single(style) }
        let d = BrushStyle3.preset(id)
        var s = style
        if d.grain != Grain3.NONE { s.grain = d.grain; s.grainMode = d.grainMode; s.grainScale = d.grainScale; s.grainDepth = d.grainDepth }
        if style.stamp == Stamp3.NONE && style.spacing <= 0 && (d.stamp != Stamp3.NONE || d.spacing > 0) {
            s.stamp = d.stamp; s.spacing = d.spacing; s.jitterLong = d.jitterLong; s.stampRotation = d.stampRotation
        }
        return single(s)
    }

    private static func single(_ style: BrushStyle3) -> StrokeLook3 {
        StrokeLook3(
            hardness: min(max(style.hardness, 0), 1), grain: min(max(style.grain, 0), Grain3.COUNT), grainMode: style.grainMode,
            grainScale: min(max(style.grainScale, 0.1), 4), grainDepth: min(max(style.grainDepth, 0), 1), wetEdge: min(max(style.wetEdge, 0), 1),
            burntEdge: min(max(style.burntEdge, 0), 1), material: style.material, gloss: style.gloss, stamp: style.stamp,
            spacing: min(max(style.spacing, 0), 3), jitterLong: min(max(style.jitterLong, 0), 1), stampRotation: min(max(style.stampRotation, 0), 1),
            glaze: style.render == BrushStyle3.RENDER_GLAZE, accumulate: style.render == BrushStyle3.RENDER_BLEND)
    }

    private static var cache: [String: StrokeLook3] = [:]
    private static let lock = NSLock()

    /// Çizginin görünüşü (kayıttaki ayar metninden; önbellekli). Ayarsız (v2) çizgi düz.
    static func of(_ stroke: Stroke3) -> StrokeLook3 {
        guard let key = stroke.style else { return PLAIN }
        lock.lock(); defer { lock.unlock() }
        if let c = cache[key] { return c }
        let look = BrushStyle3.decode(key).map { of($0) } ?? PLAIN
        if cache.count < 512 { cache[key] = look }
        return look
    }
}

/// v59 çizgi geometrisi yardımcıları (Android `Stroke3Geom` ile aynı sonuç).
enum Stroke3Geom {
    /// Düzleme yatık çizginin düzlem normali (ardışık yönlerin çapraz çarpımları; düz çizgide hazır düzlemden).
    static func planeNormal(_ points: [Float], _ planeId: String?) -> V3? {
        let n = points.count / 3
        var sx: Float = 0, sy: Float = 0, sz: Float = 0, len: Float = 0
        if n >= 3 {
            var px = points[3] - points[0], py = points[4] - points[1], pz = points[5] - points[2]
            for i in 2..<n {
                let dx = points[3 * i] - points[3 * i - 3], dy = points[3 * i + 1] - points[3 * i - 2], dz = points[3 * i + 2] - points[3 * i - 1]
                var cx = py * dz - pz * dy, cy = pz * dx - px * dz, cz = px * dy - py * dx
                if cx * sx + cy * sy + cz * sz < 0 { cx = -cx; cy = -cy; cz = -cz }
                sx += cx; sy += cy; sz += cz
                len += (dx * dx + dy * dy + dz * dz).squareRoot()
                px = dx; py = dy; pz = dz
            }
        }
        let m = (sx * sx + sy * sy + sz * sz).squareRoot()
        if m > 1e-4 * max(len * len, 1e-6), m > 1e-9 { return V3(sx / m, sy / m, sz / m) }
        switch planeId {
        case "front": return V3(0, 0, 1)
        case "side": return V3(1, 0, 0)
        case "top": return V3(0, 1, 0)
        default: return nil
        }
    }

    struct Stamps {
        var count = 0
        var pos: [Float] = []
        var dir: [Float] = []
        var size: [Float] = []
        var rot: [Float] = []
        var arc: [Float] = []
        var opacity: [Float] = []
        var color: [Int32] = []
    }

    static let MAX_STAMPS = 6000
    private static let STAMP_SALT: Int32 = 0x5A17_C0DE

    /// Çizgi boyunca eşit aralıklı (kalınlığa göre) damgalar; boyuna saçılma ve dönme tohumlu.
    static func stamps(_ s: Stroke3, _ look: StrokeLook3) -> Stamps {
        let n = s.count
        let arc = Dynamics3.arcLengths(s.points)
        let total = arc.last ?? 0
        var rng = Rng3(s.seed ^ STAMP_SALT)
        var out = Stamps()
        var d: Float = 0
        var seg = 0
        let spacing = look.stampSpacing
        while out.count < MAX_STAMPS && n > 0 {
            if d > total + 1e-6 { break }
            while seg < n - 2 && arc[seg + 1] < d { seg += 1 }
            let i0 = seg, i1 = min(seg + 1, n - 1)
            let segLen = arc[i1] - arc[i0]
            let t: Float = segLen > 1e-9 ? min(max((d - arc[i0]) / segLen, 0), 1) : 0
            let w = s.widthAt(i0) + (s.widthAt(i1) - s.widthAt(i0)) * t
            let step = max(max(spacing * w, s.width * 0.05), 1e-5)
            let jitter: Float = look.jitterLong > 0 ? rng.nextSigned() * look.jitterLong * 0.5 * step : 0
            let dd = min(max(d + jitter, 0), total)
            var j = seg
            while j > 0 && arc[j] > dd { j -= 1 }
            while j < n - 2 && arc[j + 1] < dd { j += 1 }
            let a0 = j, a1 = min(j + 1, n - 1)
            let l = arc[a1] - arc[a0]
            let u: Float = l > 1e-9 ? min(max((dd - arc[a0]) / l, 0), 1) : 0
            for k in 0..<3 { out.pos.append(s.points[3 * a0 + k] + (s.points[3 * a1 + k] - s.points[3 * a0 + k]) * u) }
            if n >= 2 {
                let b0 = a1 == a0 ? max(0, a0 - 1) : a0
                let dx = s.points[3 * a1] - s.points[3 * b0], dy = s.points[3 * a1 + 1] - s.points[3 * b0 + 1], dz = s.points[3 * a1 + 2] - s.points[3 * b0 + 2]
                var m = (dx * dx + dy * dy + dz * dz).squareRoot()
                if m <= 1e-9 { m = 1 }
                out.dir += [dx / m, dy / m, dz / m]
            } else {
                out.dir += [1, 0, 0]
            }
            out.size.append(w)
            out.rot.append(look.stampRotation > 0 ? rng.nextSigned() * look.stampRotation * Float.pi : 0)
            out.arc.append(dd)
            out.opacity.append(s.opacityAt(a0) + (s.opacityAt(a1) - s.opacityAt(a0)) * u)
            out.color.append(u < 0.5 ? s.colorAt(a0) : s.colorAt(a1))
            out.count += 1
            d += step
        }
        return out
    }

    static func movingUv(_ s: Float, _ v: Float, _ width: Float, _ scale: Float) -> (Float, Float) {
        let k = 4 * scale * max(width, 1e-5)
        return (s / k, (v * 0.5 + 0.5) / (4 * scale))
    }

    static func planeUv(_ p: V3, _ axes: (V3, V3), _ scale: Float) -> (Float, Float) {
        let t = Grain3.PLANE_TILE * scale
        return (p.dot(axes.0) / t, p.dot(axes.1) / t)
    }

    static func screenUv(_ x: Float, _ y: Float, _ scale: Float) -> (Float, Float) {
        (x / (Float(Grain3.SIZE) * scale), y / (Float(Grain3.SIZE) * scale))
    }
}
