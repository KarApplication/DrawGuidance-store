import Foundation

/// v59 C6 Procreate'teki filtreler (Android `FilterKind`).
enum FilterKind: String, KotlinEnum {
    case NONE, MOTION_BLUR, PERSPECTIVE_BLUR, BLOOM, GLITCH, CHROMATIC
    static var fallback: FilterKind { .NONE }
}

/// v59 C6 filtre ayarı (Android `FilterSpec`).
struct FilterSpec: Equatable, Codable {
    var kind: FilterKind = .NONE
    var amount: Float = 0.5
    var angle: Float = 0
    var cx: Float = 0.5
    var cy: Float = 0.5
    var seed: Int = 1
    var isIdentity: Bool { kind == .NONE || amount <= 0 }
}

/// v59 C6 gradyan harita (Android `GradientMap`): parlaklık 0..1 → renk.
struct GradientMap: Equatable {
    let id: String
    let stops: [(Float, UInt32)]
    var strength: Float = 1
    func withStrength(_ s: Float) -> GradientMap { var c = self; c.strength = min(max(s, 0), 1); return c }
    static func == (a: GradientMap, b: GradientMap) -> Bool {
        a.id == b.id && a.strength == b.strength && a.stops.count == b.stops.count &&
            zip(a.stops, b.stops).allSatisfy { $0.0 == $1.0 && $0.1 == $1.1 }
    }
}

/// v59 C6 filtreler ve gradyan harita (Android `ImageFilters` ile aynı formüller; ARGB, saydamlık korunur).
enum ImageFilters {

    static let PRESETS: [GradientMap] = [
        GradientMap(id: "noir", stops: [(0, 0xFF000000), (1, 0xFFFFFFFF)]),
        GradientMap(id: "sunset", stops: [(0, 0xFF1B1035), (0.45, 0xFFC2185B), (0.75, 0xFFFF8F00), (1, 0xFFFFF59D)]),
        GradientMap(id: "ocean", stops: [(0, 0xFF02111F), (0.5, 0xFF0277BD), (1, 0xFFB3E5FC)]),
        GradientMap(id: "neon", stops: [(0, 0xFF12002B), (0.5, 0xFFD500F9), (1, 0xFF00E5FF)]),
        GradientMap(id: "forest", stops: [(0, 0xFF0B1A0B), (0.5, 0xFF2E7D32), (1, 0xFFDCEDC8)]),
        GradientMap(id: "fire", stops: [(0, 0xFF000000), (0.35, 0xFF8B0000), (0.7, 0xFFFF6F00), (1, 0xFFFFFF8D)]),
        GradientMap(id: "lavender", stops: [(0, 0xFF2A1B3D), (0.5, 0xFF7E57C2), (1, 0xFFF3E5F5)]),
        GradientMap(id: "sepia", stops: [(0, 0xFF2B1A0E), (0.6, 0xFFA67C52), (1, 0xFFFFF3E0)]),
    ]

    static func preset(_ id: String) -> GradientMap? { PRESETS.first { $0.id == id } }

    @inline(__always) private static func rk(_ v: Float) -> Int { ImageEffects.roundK(v) }
    @inline(__always) private static func cl(_ v: Int, _ lo: Int, _ hi: Int) -> Int { min(max(v, lo), hi) }
    @inline(__always) private static func clamp8(_ v: Float) -> UInt32 { v <= 0 ? 0 : v >= 255 ? 255 : UInt32(Int(v + 0.5)) }

    static func apply(_ src: [UInt32], _ w: Int, _ h: Int, _ spec: FilterSpec) -> [UInt32] {
        precondition(src.count >= w * h && w > 0 && h > 0)
        if spec.isIdentity { return src }
        let a = min(max(spec.amount, 0), 1)
        switch spec.kind {
        case .NONE: return src
        case .MOTION_BLUR: return motionBlur(src, w, h, max(1, rk(a * Float(min(w, h)) * 0.05)), spec.angle)
        case .PERSPECTIVE_BLUR: return perspectiveBlur(src, w, h, a, spec.cx, spec.cy)
        case .BLOOM: return bloom(src, w, h, a)
        case .GLITCH: return glitch(src, w, h, a, spec.seed)
        case .CHROMATIC: return chromatic(src, w, h, a, spec.cx, spec.cy)
        }
    }

    static func motionBlur(_ src: [UInt32], _ w: Int, _ h: Int, _ r: Int, _ angle: Float) -> [UInt32] {
        let rad = Double(angle) * 0.017453292519943295
        let dx = Float(cos(rad)), dy = Float(sin(rad))
        let n = 2 * r + 1
        let offX = (0..<n).map { rk(Float($0 - r) * dx) }
        let offY = (0..<n).map { rk(Float($0 - r) * dy) }
        var out = [UInt32](repeating: 0, count: w * h)
        for y in 0..<h { for x in 0..<w {
            var sa: UInt32 = 0, sr: UInt32 = 0, sg: UInt32 = 0, sb: UInt32 = 0
            for k in 0..<n {
                let c = src[cl(y + offY[k], 0, h - 1) * w + cl(x + offX[k], 0, w - 1)]
                sa += c >> 24; sr += c >> 16 & 0xFF; sg += c >> 8 & 0xFF; sb += c & 0xFF
            }
            let un = UInt32(n)
            out[y * w + x] = (sa / un) << 24 | (sr / un) << 16 | (sg / un) << 8 | (sb / un)
        } }
        return out
    }

    static func perspectiveBlur(_ src: [UInt32], _ w: Int, _ h: Int, _ amount: Float, _ cx: Float, _ cy: Float) -> [UInt32] {
        let px = cx * Float(w - 1), py = cy * Float(h - 1)
        let steps = 12
        let s = amount * 0.25
        var out = [UInt32](repeating: 0, count: w * h)
        for y in 0..<h { for x in 0..<w {
            var sa: UInt32 = 0, sr: UInt32 = 0, sg: UInt32 = 0, sb: UInt32 = 0
            for i in 0..<steps {
                let t = 1 - s * Float(i) / Float(steps - 1)
                let sx = cl(rk(px + (Float(x) - px) * t), 0, w - 1)
                let sy = cl(rk(py + (Float(y) - py) * t), 0, h - 1)
                let c = src[sy * w + sx]
                sa += c >> 24; sr += c >> 16 & 0xFF; sg += c >> 8 & 0xFF; sb += c & 0xFF
            }
            let us = UInt32(steps)
            out[y * w + x] = (sa / us) << 24 | (sr / us) << 16 | (sg / us) << 8 | (sb / us)
        } }
        return out
    }

    static func lum(_ c: UInt32) -> Float {
        (0.2126 * Float(c >> 16 & 0xFF) + 0.7152 * Float(c >> 8 & 0xFF) + 0.0722 * Float(c & 0xFF)) / 255
    }

    static func bloom(_ src: [UInt32], _ w: Int, _ h: Int, _ amount: Float) -> [UInt32] {
        let thr: Float = 0.6
        let bright = src.prefix(w * h).map { c -> UInt32 in
            let k = min(max((lum(c) - thr) / (1 - thr), 0), 1) * (Float(c >> 24) / 255)
            return 0xFF00_0000 | clamp8(Float(c >> 16 & 0xFF) * k) << 16 | clamp8(Float(c >> 8 & 0xFF) * k) << 8 | clamp8(Float(c & 0xFF) * k)
        }
        let r = max(1, rk(Float(min(w, h)) * 0.03 * (0.4 + amount)))
        let blurred = ImageEffects.blur(Array(bright), w, h, r)
        let k = 0.5 + amount * 1.5
        return (0..<(w * h)).map { i in
            let c = src[i], b = blurred[i]
            func ch(_ s: UInt32) -> UInt32 {
                let v = Float(c >> s & 0xFF) / 255
                let g = min(max(Float(b >> s & 0xFF) / 255 * k, 0), 1)
                return clamp8((1 - (1 - v) * (1 - g)) * 255)
            }
            return (c & 0xFF00_0000) | ch(16) << 16 | ch(8) << 8 | ch(0)
        }
    }

    /// Tohumlu rastgele sayı (Android `ImageFilters.Lcg` ile aynı dizi).
    struct Lcg {
        private var s: Int64
        init(_ seed: Int) { let v = Int64(seed) & 0x7FFF_FFFF; s = v == 0 ? 1 : v }
        mutating func next() -> Int { s = (s &* 1_103_515_245 &+ 12345) & 0x7FFF_FFFF; return Int(s) }
        mutating func float() -> Float { Float(next()) / 2_147_483_647 }
    }

    static func glitch(_ src: [UInt32], _ w: Int, _ h: Int, _ amount: Float, _ seed: Int) -> [UInt32] {
        var out = Array(src.prefix(w * h))
        var rnd = Lcg(seed)
        let bands = 4 + rk(amount * 20)
        let maxShift = max(1, rk(Float(w) * 0.08 * amount))
        for _ in 0..<bands {
            let bh = max(2, rk(rnd.float() * Float(h) * 0.05))
            let y0 = rk(rnd.float() * Float(h - 1))
            let shift = rk((rnd.float() * 2 - 1) * Float(maxShift))
            let red = rk((rnd.float() * 2 - 1) * Float(maxShift) * 0.5)
            if y0 >= min(h, y0 + bh) { continue }
            for y in y0..<min(h, y0 + bh) { for x in 0..<w {
                let base = src[y * w + cl(x - shift, 0, w - 1)]
                let rc = src[y * w + cl(x - shift - red, 0, w - 1)]
                out[y * w + x] = (base & 0xFF00_FFFF) | (rc & 0x00FF_0000)
            } }
        }
        return out
    }

    static func chromatic(_ src: [UInt32], _ w: Int, _ h: Int, _ amount: Float, _ cx: Float, _ cy: Float) -> [UInt32] {
        let px = cx * Float(w - 1), py = cy * Float(h - 1)
        let k = amount * 0.02
        func at(_ x: Int, _ y: Int, _ s: Float) -> UInt32 {
            let sx = cl(rk(px + (Float(x) - px) * s), 0, w - 1)
            let sy = cl(rk(py + (Float(y) - py) * s), 0, h - 1)
            return src[sy * w + sx]
        }
        return (0..<(w * h)).map { i in
            let x = i % w, y = i / w
            let c = src[i]
            let r = at(x, y, 1 - k) >> 16 & 0xFF
            let b = at(x, y, 1 + k) & 0xFF
            return (c & 0xFF00_FF00) | r << 16 | b
        }
    }

    static func mapColor(_ map: GradientMap, _ t: Float) -> UInt32 {
        let stops = map.stops
        if t <= stops.first!.0 { return stops.first!.1 }
        if t >= stops.last!.0 { return stops.last!.1 }
        for i in 1..<stops.count {
            let (t1, c1) = stops[i]
            if t <= t1 {
                let (t0, c0) = stops[i - 1]
                let f = (t - t0) / (t1 - t0)
                func mix(_ s: UInt32) -> UInt32 {
                    let a = Float(c0 >> s & 0xFF), b = Float(c1 >> s & 0xFF)
                    return clamp8(a + (b - a) * f)
                }
                return 0xFF00_0000 | mix(16) << 16 | mix(8) << 8 | mix(0)
            }
        }
        return stops.last!.1
    }

    static func gradientMap(_ src: [UInt32], _ map: GradientMap) -> [UInt32] {
        let st = min(max(map.strength, 0), 1)
        let lut = (0..<256).map { mapColor(map, Float($0) / 255) }
        return src.map { c in
            let m = lut[cl(Int(lum(c) * 255 + 0.5), 0, 255)]
            func mix(_ s: UInt32) -> UInt32 {
                let a = Float(c >> s & 0xFF), b = Float(m >> s & 0xFF)
                return clamp8(a + (b - a) * st)
            }
            return (c & 0xFF00_0000) | mix(16) << 16 | mix(8) << 8 | mix(0)
        }
    }

    /// Efekt penceresinin sırası: görünüm ve ayarlar, sonra filtre, en son gradyan harita.
    static func applyAll(_ src: [UInt32], _ w: Int, _ h: Int, look: ImageLook, adjust: ImageAdjust, filter: FilterSpec,
                         gradient: GradientMap?, cancelled: () -> Bool = { false }) -> [UInt32] {
        var px = ImageEffects.apply(src, w, h, look: look, adjust: adjust, cancelled: cancelled)
        if cancelled() { return px }
        if !filter.isIdentity { px = apply(px, w, h, filter) }
        if let g = gradient, g.strength > 0 { px = gradientMap(px, g) }
        return px
    }
}
