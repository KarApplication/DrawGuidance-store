import Foundation

/// v58 B1.3 fırça sabitleme (Android `Stabilizer3` ile aynı hesap; ekran koordinatında, 3B'ye izdüşümden önce):
///
/// - **StreamLine** (0..1): üstel izleme; güç arttıkça çizgi kalemin biraz gerisinden gelir, titreme kaybolur.
/// - **Stabilization** (0..1): son `1 + 20 × güç` noktanın ortalaması.
/// - **Motion filtering** (0..1) ve **ifade** (0..1): önceki 8 noktanın en iyi doğrusundan (asal eksen) uzak sapma
///   kırpılır; kırpılanın ifade kadarı geri eklenir.
///
/// Bütün güçler 0'ken çıktı girdiyle aynıdır. Kalem kalkınca [finish] kuyruğu kalemin son noktasına yetiştirir.
final class Stabilizer3 {
    static let WINDOW = 64
    /// Hareket süzgecinin en büyük sapması (güç 0'da; px).
    static let MOTION_PX: Float = 24

    let streamline: Float, stabilization: Float, motion: Float, expression: Float
    private var sx: Float = 0, sy: Float = 0
    private var started = false
    private var wx = [Float](repeating: 0, count: Stabilizer3.WINDOW)
    private var wy = [Float](repeating: 0, count: Stabilizer3.WINDOW)
    private var count = 0
    private var lastX: Float = 0, lastY: Float = 0

    init(streamline: Float = 0, stabilization: Float = 0, motion: Float = 0, expression: Float = 0) {
        self.streamline = streamline; self.stabilization = stabilization; self.motion = motion; self.expression = expression
    }

    var passthrough: Bool { streamline <= 0 && stabilization <= 0 && motion <= 0 }

    /// Yeni kalem noktası → sabitlenmiş nokta.
    func push(_ x: Float, _ y: Float) -> (Float, Float) {
        let W = Stabilizer3.WINDOW
        if !started { sx = x; sy = y; started = true } else {
            let k: Float = 1 - 0.92 * min(max(streamline, 0), 1)
            sx += (x - sx) * k; sy += (y - sy) * k
        }
        wx[count % W] = sx; wy[count % W] = sy; count += 1
        let n = min(count, 1 + Int(min(max(stabilization, 0), 1) * 20))
        var px: Float = 0, py: Float = 0
        for j in 0..<n { let k = (count - 1 - j) % W; px += wx[k]; py += wy[k] }
        px /= Float(n); py /= Float(n)
        if motion > 0 && count >= 3 {
            // Önceki (en çok 8) noktanın en iyi doğrusu (asal eksen; trigonometri yok: iki platformda aynı sonuç)
            let m = min(count - 1, 8)
            var mx: Float = 0, my: Float = 0
            for j in 1...m { let k = (count - 1 - j) % W; mx += wx[k]; my += wy[k] }
            mx /= Float(m); my /= Float(m)
            var sxx: Float = 0, sxy: Float = 0, syy: Float = 0
            for j in 1...m {
                let k = (count - 1 - j) % W
                let dx = wx[k] - mx, dy = wy[k] - my
                sxx += dx * dx; sxy += dx * dy; syy += dy * dy
            }
            let half = (sxx - syy) / 2
            let lambda = (sxx + syy) / 2 + (half * half + sxy * sxy).squareRoot()
            var ux = sxy, uy = lambda - sxx
            if ux * ux + uy * uy < (lambda - syy) * (lambda - syy) + sxy * sxy { ux = lambda - syy; uy = sxy }
            let len = (ux * ux + uy * uy).squareRoot()
            if len > 1e-6 {
                ux /= len; uy /= len
                let t = (px - mx) * ux + (py - my) * uy
                let cx = mx + ux * t, cy = my + uy * t
                let ox = px - cx, oy = py - cy
                let off = (ox * ox + oy * oy).squareRoot()
                let limit = (1 - min(max(motion, 0), 1)) * Stabilizer3.MOTION_PX
                let keep: Float = off > limit && off > 0 ? limit / off : 1
                let e = min(max(expression, 0), 1)
                px = cx + ox * keep + ox * (1 - keep) * e
                py = cy + oy * keep + oy * (1 - keep) * e
            }
        }
        lastX = px; lastY = py
        return (px, py)
    }

    /// Kalem kalkınca: son çıktıdan kalemin son noktasına (en çok 4 px adımla, en çok 32 adım) ara noktalar.
    func finish(_ x: Float, _ y: Float) -> [(Float, Float)] {
        if !started || passthrough { return [] }
        let dx = x - lastX, dy = y - lastY
        let d = (dx * dx + dy * dy).squareRoot()
        if d < 0.5 { return [] }
        let steps = min(32, max(1, Int(d / 4)))
        return (0..<steps).map { i in let t = Float(i + 1) / Float(steps); return (lastX + dx * t, lastY + dy * t) }
    }

    /// Bütün noktaları sırayla sabitler ve sona kalemin son noktasına yetişen kuyruğu ekler.
    func run(_ xy: [Float]) -> [Float] {
        if passthrough || xy.count < 4 { return xy }
        var out: [Float] = []
        out.reserveCapacity(xy.count + 16)
        for i in 0..<(xy.count / 2) { let p = push(xy[2 * i], xy[2 * i + 1]); out += [p.0, p.1] }
        for p in finish(xy[xy.count - 2], xy[xy.count - 1]) { out += [p.0, p.1] }
        return out
    }
}

/// v58 iki platformda aynı diziyi veren küçük rastgele sayı üreteci (xorshift32; Android `Rng3`).
struct Rng3 {
    private var x: UInt32

    init(_ seed: Int32) { x = seed == 0 ? 0x9E37_79B9 : UInt32(bitPattern: seed) }

    mutating func nextInt() -> Int32 {
        var v = x
        v ^= v << 13
        v ^= v >> 17
        v ^= v << 5
        x = v
        return Int32(bitPattern: v)
    }

    /// 0..1 (1 hariç).
    mutating func nextFloat() -> Float { Float(UInt32(bitPattern: nextInt()) >> 8) / 16_777_216 }

    /// -1..1.
    mutating func nextSigned() -> Float { nextFloat() * 2 - 1 }

    /// Kimlikten tohum (FNV-1a 32, UTF-8 baytları).
    static func seedOf(_ id: String) -> Int32 {
        var h: UInt32 = 0x811C_9DC5
        for b in id.utf8 { h ^= UInt32(b); h = h &* 0x0100_0193 }
        return Int32(bitPattern: h)
    }
}
