import Foundation

/// v59 C1.12 leke (Android `Smudge3` ile aynı): fırça bir renk taşır; dokunduğu yerde taşıdığı rengi bırakır ve oradaki
/// rengi alır. 3B çizgilerde nokta renklerine, modele boyamada dokuya uygulanır.
enum Smudge3 {
    private static func pickup(_ strength: Float) -> Float { 0.15 + 0.6 * (1 - min(max(strength, 0), 1)) }

    /// Çizgiye leke: `weights` nokta başına etki (0..1). Değişen çizgi ve yeni taşınan renk.
    static func stroke(_ s: Stroke3, _ weights: [Float], _ carried: Int32, _ strength: Float) -> (Stroke3, Int32) {
        var c = carried
        var colors = (0..<s.count).map { s.colorAt($0) }
        var changed = false
        let k = min(max(strength, 0), 1)
        for i in 0..<s.count {
            let w = i < weights.count ? weights[i] : 0
            if w <= 0 { continue }
            let before = colors[i]
            colors[i] = Dynamics3.mix(before, c, k * w)
            c = Dynamics3.mix(c, before, pickup(strength) * w)
            if colors[i] != before { changed = true }
        }
        guard changed else { return (s, c) }
        var out = s
        out.colors = colors
        return (out, c)
    }

    /// Dokuda (`u`, `v` 0..1) `radius` piksel içindeki ortalama renk (sararak).
    static func average(_ px: [UInt32], _ w: Int, _ h: Int, _ u: Float, _ v: Float, _ radius: Float) -> Int32 {
        let cx = (u - u.rounded(.down)) * Float(w), cy = (v - v.rounded(.down)) * Float(h)
        let r = max(radius, 0.7)
        var sr: Int64 = 0, sg: Int64 = 0, sb: Int64 = 0, n: Int64 = 0
        for y in Int((cy - r).rounded(.down))...Int((cy + r).rounded(.up)) {
            for x in Int((cx - r).rounded(.down))...Int((cx + r).rounded(.up)) {
                let dx = Float(x) + 0.5 - cx, dy = Float(y) + 0.5 - cy
                if dx * dx + dy * dy > r * r { continue }
                let p = px[Bitmaps.floorMod(y, h) * w + Bitmaps.floorMod(x, w)]
                sr += Int64(p >> 16 & 0xFF); sg += Int64(p >> 8 & 0xFF); sb += Int64(p & 0xFF); n += 1
            }
        }
        if n == 0 { return Int32(bitPattern: px[0]) }
        let out: UInt32 = 0xFF00_0000 | UInt32(sr / n) << 16 | UInt32(sg / n) << 8 | UInt32(sb / n)
        return Int32(bitPattern: out)
    }

    /// Modelin dokusuna leke: damgalar (u, v, yarıçap) sırayla. Son taşınan renk.
    @discardableResult
    static func texture(_ px: inout [UInt32], _ w: Int, _ h: Int, _ dabs: [(Float, Float, Float)], _ strength: Float,
                        hardness: Float = 0.6, carried: Int32? = nil) -> Int32 {
        guard let first = dabs.first else { return carried ?? 0 }
        var c = carried ?? average(px, w, h, first.0, first.1, first.2)
        for (u, v, r) in dabs {
            let here = average(px, w, h, u, v, r)
            UvPaint.stamp(&px, w, h, u, v, r, c, min(max(strength, 0), 1), hardness: hardness)
            c = Dynamics3.mix(c, here, pickup(strength))
        }
        return c
    }
}
