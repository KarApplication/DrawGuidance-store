import Foundation

/// v64 K5–K7 efekt motorunun temel parçaları (Android `FxCore.kt` ile aynı algoritmalar). Pikseller ARGB (düz alfa)
/// `[UInt32]`. Tamsayı taşmaları Kotlin'deki gibi sarmalanır (`&+`, `&*`), yuvarlama `floor(x + 0.5)`.
final class FxImage {
    let w: Int
    let h: Int
    var px: [UInt32]
    init(_ w: Int, _ h: Int, _ px: [UInt32]) { self.w = w; self.h = h; self.px = px }
    func copy() -> FxImage { FxImage(w, h, px) }
    subscript(x: Int, y: Int) -> UInt32 { px[min(max(y, 0), h - 1) * w + min(max(x, 0), w - 1)] }
}

/// Deterministik rastgele (xorshift32), Kotlin `Rng` ile aynı dizi.
final class Rng {
    private var s: Int32
    init(_ seed: Int32) { s = seed == 0 ? 0x2545F491 : seed }
    func next() -> Int32 {
        var x = s
        x ^= x << 13
        x ^= Int32(bitPattern: UInt32(bitPattern: x) >> 17)
        x ^= x << 5
        s = x
        return x
    }
    func unit() -> Float { Float(UInt32(bitPattern: next()) >> 8) / 16777216 }
    func signed() -> Float { unit() * 2 - 1 }
    func gauss() -> Float { var t: Float = 0; for _ in 0..<12 { t += unit() }; return t - 6 }
}

enum Fx {
    @inline(__always) static func a(_ c: UInt32) -> Int { Int((c >> 24) & 0xFF) }
    @inline(__always) static func r(_ c: UInt32) -> Int { Int((c >> 16) & 0xFF) }
    @inline(__always) static func g(_ c: UInt32) -> Int { Int((c >> 8) & 0xFF) }
    @inline(__always) static func b(_ c: UInt32) -> Int { Int(c & 0xFF) }
    @inline(__always) static func ch(_ c: UInt32, _ s: UInt32) -> Int { Int((c >> s) & 0xFF) }
    @inline(__always) static func clamp(_ v: Int) -> Int { v < 0 ? 0 : (v > 255 ? 255 : v) }
    /// Kotlin `roundToInt` (floor(x + 0.5)); NaN 0, sonsuz sınırda.
    @inline(__always) static func round(_ v: Float) -> Int {
        if v.isNaN { return 0 }
        let f = (v + 0.5).rounded(.down)
        if f >= 2_000_000_000 { return 2_000_000_000 }
        if f <= -2_000_000_000 { return -2_000_000_000 }
        return Int(f)
    }
    /// Kotlin `toInt()` (sıfıra doğru), güvenli.
    @inline(__always) static func ti(_ v: Float) -> Int {
        if v.isNaN { return 0 }
        if v >= 2_000_000_000 { return 2_000_000_000 }
        if v <= -2_000_000_000 { return -2_000_000_000 }
        return Int(v)
    }
    @inline(__always) static func clampF(_ v: Float) -> Int { clamp(round(v)) }
    @inline(__always) static func argb(_ a: Int, _ r: Int, _ g: Int, _ b: Int) -> UInt32 {
        (UInt32(clamp(a)) << 24) | (UInt32(clamp(r)) << 16) | (UInt32(clamp(g)) << 8) | UInt32(clamp(b))
    }
    @inline(__always) static func argbF(_ a: Int, _ r: Float, _ g: Float, _ b: Float) -> UInt32 { argb(a, round(r), round(g), round(b)) }
    @inline(__always) static func rgb(_ r: Int, _ g: Int, _ b: Int) -> UInt32 { (UInt32(clamp(r)) << 16) | (UInt32(clamp(g)) << 8) | UInt32(clamp(b)) }
    @inline(__always) static func lum(_ c: UInt32) -> Int { (r(c) * 299 + g(c) * 587 + b(c) * 114 + 500) / 1000 }
    @inline(__always) static func lumF(_ r: Float, _ g: Float, _ b: Float) -> Float { 0.299 * r + 0.587 * g + 0.114 * b }
    @inline(__always) static func gray(_ a: Int, _ v: Int) -> UInt32 { argb(a, v, v, v) }
    @inline(__always) static func mix(_ a: Float, _ b: Float, _ t: Float) -> Float { a + (b - a) * t }
    @inline(__always) static func cl(_ v: Float, _ lo: Float, _ hi: Float) -> Float { min(max(v, lo), hi) }
    @inline(__always) static func cli(_ v: Int, _ lo: Int, _ hi: Int) -> Int { min(max(v, lo), hi) }
    static let alphaMask: UInt32 = 0xFF00_0000

    /// Rengi [f] ile değiştirir (alfa korunur); [f] RGB tamsayısı döndürür.
    static func map(_ src: FxImage, _ f: (Int, Int, Int) -> UInt32) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        for i in 0..<out.count { let c = src.px[i]; out[i] = (f(r(c), g(c), b(c)) & 0xFFFFFF) | (c & alphaMask) }
        return FxImage(src.w, src.h, out)
    }

    static func lut(_ src: FxImage, _ rl: [Int], _ gl: [Int]? = nil, _ bl: [Int]? = nil) -> FxImage {
        let g0 = gl ?? rl, b0 = bl ?? rl
        return map(src) { r, g, b in (UInt32(rl[r]) << 16) | (UInt32(g0[g]) << 8) | UInt32(b0[b]) }
    }

    static func table(_ f: (Int) -> Float) -> [Int] { (0..<256).map { clampF(f($0)) } }

    // MARK: HSL

    static func toHsl(_ r: Int, _ g: Int, _ b: Int) -> (Float, Float, Float) {
        let rf = Float(r) / 255, gf = Float(g) / 255, bf = Float(b) / 255
        let mx = max(rf, max(gf, bf)), mn = min(rf, min(gf, bf))
        let l = (mx + mn) / 2
        if mx == mn { return (0, 0, l) }
        let d = mx - mn
        let s = l > 0.5 ? d / (2 - mx - mn) : d / (mx + mn)
        var h: Float
        if mx == rf { h = (gf - bf) / d + (gf < bf ? 6 : 0) } else if mx == gf { h = (bf - rf) / d + 2 } else { h = (rf - gf) / d + 4 }
        h *= 60
        return (h, s, l)
    }

    private static func hue2rgb(_ p: Float, _ q: Float, _ t0: Float) -> Float {
        var t = t0; if t < 0 { t += 1 }; if t > 1 { t -= 1 }
        if t < 1.0 / 6.0 { return p + (q - p) * 6 * t }
        if t < 0.5 { return q }
        if t < 2.0 / 3.0 { return p + (q - p) * (2.0 / 3.0 - t) * 6 }
        return p
    }

    static func fromHsl(_ h0: Float, _ s: Float, _ l: Float) -> UInt32 {
        let h = (h0.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360) / 360
        if s <= 0 { let v = clampF(l * 255); return rgb(v, v, v) }
        let q = l < 0.5 ? l * (1 + s) : l + s - l * s
        let p = 2 * l - q
        return rgb(clampF(hue2rgb(p, q, h + 1.0 / 3.0) * 255), clampF(hue2rgb(p, q, h) * 255), clampF(hue2rgb(p, q, h - 1.0 / 3.0) * 255))
    }

    // MARK: bulanıklık ve evrişim

    static func boxBlur(_ src: FxImage, _ rad: Int) -> FxImage {
        if rad <= 0 { return src.copy() }
        let w = src.w, h = src.h, win = rad * 2 + 1
        var tmp = [UInt32](repeating: 0, count: w * h), out = tmp
        for y in 0..<h {
            var sa = 0, sr = 0, sg = 0, sb = 0
            for k in -rad...rad { let c = src.px[y * w + cli(k, 0, w - 1)]; sa += a(c); sr += r(c); sg += g(c); sb += b(c) }
            for x in 0..<w {
                tmp[y * w + x] = argb(sa / win, sr / win, sg / win, sb / win)
                let o = src.px[y * w + cli(x - rad, 0, w - 1)], n = src.px[y * w + cli(x + rad + 1, 0, w - 1)]
                sa += a(n) - a(o); sr += r(n) - r(o); sg += g(n) - g(o); sb += b(n) - b(o)
            }
        }
        for x in 0..<w {
            var sa = 0, sr = 0, sg = 0, sb = 0
            for k in -rad...rad { let c = tmp[cli(k, 0, h - 1) * w + x]; sa += a(c); sr += r(c); sg += g(c); sb += b(c) }
            for y in 0..<h {
                out[y * w + x] = argb(sa / win, sr / win, sg / win, sb / win)
                let o = tmp[cli(y - rad, 0, h - 1) * w + x], n = tmp[cli(y + rad + 1, 0, h - 1) * w + x]
                sa += a(n) - a(o); sr += r(n) - r(o); sg += g(n) - g(o); sb += b(n) - b(o)
            }
        }
        return FxImage(w, h, out)
    }

    static func gauss(_ src: FxImage, _ radius: Float) -> FxImage {
        let rr = max(radius, 0)
        if rr < 0.5 { return src.copy() }
        let b = max(1, round(rr / 2))
        return boxBlur(boxBlur(boxBlur(src, b), b), b)
    }

    static func conv3(_ src: FxImage, _ k: [Float], div: Float = 1, bias: Float = 0) -> FxImage {
        let w = src.w, h = src.h
        var out = [UInt32](repeating: 0, count: w * h)
        for y in 0..<h { for x in 0..<w {
            var sr: Float = 0, sg: Float = 0, sb: Float = 0, i = 0
            for dy in -1...1 { for dx in -1...1 { let c = src[x + dx, y + dy]; let kk = k[i]; i += 1; sr += Float(r(c)) * kk; sg += Float(g(c)) * kk; sb += Float(b(c)) * kk } }
            out[y * w + x] = argbF(a(src.px[y * w + x]), sr / div + bias, sg / div + bias, sb / div + bias)
        } }
        return FxImage(w, h, out)
    }

    static func luma(_ src: FxImage) -> [Float] { src.px.map { Float(lum($0)) } }

    static func sobel(_ src: FxImage) -> ([Float], [Float]) {
        let w = src.w, h = src.h, l = luma(src)
        func L(_ x: Int, _ y: Int) -> Float { l[cli(y, 0, h - 1) * w + cli(x, 0, w - 1)] }
        var gx = [Float](repeating: 0, count: w * h), gy = gx
        for y in 0..<h { for x in 0..<w {
            gx[y * w + x] = (L(x + 1, y - 1) + 2 * L(x + 1, y) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + 2 * L(x - 1, y) + L(x - 1, y + 1))
            gy[y * w + x] = (L(x - 1, y + 1) + 2 * L(x, y + 1) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + 2 * L(x, y - 1) + L(x + 1, y - 1))
        } }
        return (gx, gy)
    }

    static func median(_ src: FxImage, _ rad: Int) -> FxImage {
        if rad <= 0 { return src.copy() }
        let w = src.w, h = src.h
        var out = [UInt32](repeating: 0, count: w * h)
        var hr = [Int](repeating: 0, count: 256), hg = hr, hb = hr
        let n = (2 * rad + 1) * (2 * rad + 1), half = n / 2
        func med(_ hh: [Int]) -> Int { var s = 0; for v in 0...255 { s += hh[v]; if s > half { return v } }; return 255 }
        for y in 0..<h {
            for i in 0..<256 { hr[i] = 0; hg[i] = 0; hb[i] = 0 }
            for dy in -rad...rad { for dx in -rad...rad { let c = src[dx, y + dy]; hr[r(c)] += 1; hg[g(c)] += 1; hb[b(c)] += 1 } }
            for x in 0..<w {
                out[y * w + x] = argb(a(src.px[y * w + x]), med(hr), med(hg), med(hb))
                for dy in -rad...rad {
                    let o = src[x - rad, y + dy], nn = src[x + rad + 1, y + dy]
                    hr[r(o)] -= 1; hg[g(o)] -= 1; hb[b(o)] -= 1; hr[r(nn)] += 1; hg[g(nn)] += 1; hb[b(nn)] += 1
                }
            }
        }
        return FxImage(w, h, out)
    }

    static func minMax(_ src: FxImage, _ rad: Int, takeMax: Bool) -> FxImage {
        if rad <= 0 { return src.copy() }
        let w = src.w, h = src.h
        func pick(_ p: UInt32, _ q: UInt32) -> UInt32 { (lum(q) > lum(p)) == takeMax && lum(q) != lum(p) ? q : p }
        var tmp = [UInt32](repeating: 0, count: w * h), out = tmp
        for y in 0..<h { for x in 0..<w { var best = src[x, y]; for k in -rad...rad { best = pick(best, src[x + k, y]) }; tmp[y * w + x] = best } }
        let t = FxImage(w, h, tmp)
        for y in 0..<h { for x in 0..<w { var best = t[x, y]; for k in -rad...rad { best = pick(best, t[x, y + k]) }; out[y * w + x] = (best & 0xFFFFFF) | (src.px[y * w + x] & alphaMask) } }
        return FxImage(w, h, out)
    }

    static func sample(_ src: FxImage, _ fx: Float, _ fy: Float) -> UInt32 {
        let fxs = fx.isFinite ? fx : 0, fys = fy.isFinite ? fy : 0
        let x0 = ti(fxs.rounded(.down)), y0 = ti(fys.rounded(.down))
        let tx = fxs - Float(x0), ty = fys - Float(y0)
        let c00 = src[x0, y0], c10 = src[x0 + 1, y0], c01 = src[x0, y0 + 1], c11 = src[x0 + 1, y0 + 1]
        func c(_ s: UInt32) -> Float {
            let v00 = Float(ch(c00, s)), v10 = Float(ch(c10, s)), v01 = Float(ch(c01, s)), v11 = Float(ch(c11, s))
            return (v00 * (1 - tx) + v10 * tx) * (1 - ty) + (v01 * (1 - tx) + v11 * tx) * ty
        }
        return argb(round(c(24)), round(c(16)), round(c(8)), round(c(0)))
    }

    static func remap(_ src: FxImage, _ f: (Float, Float) -> (Float, Float)) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        for y in 0..<src.h { for x in 0..<src.w { let (sx, sy) = f(Float(x), Float(y)); out[y * src.w + x] = sample(src, sx, sy) } }
        return FxImage(src.w, src.h, out)
    }

    static func blend(_ a0: FxImage, _ b0: FxImage, _ t: Float) -> FxImage {
        var out = [UInt32](repeating: 0, count: a0.px.count)
        for i in 0..<out.count {
            let p = a0.px[i], q = b0.px[i]
            out[i] = argbF(a(p), mix(Float(r(p)), Float(r(q)), t), mix(Float(g(p)), Float(g(q)), t), mix(Float(b(p)), Float(b(q)), t))
        }
        return FxImage(a0.w, a0.h, out)
    }

    static func screen(_ a: Float, _ b: Float) -> Float { 1 - (1 - a) * (1 - b) }
    static func overlay(_ a: Float, _ b: Float) -> Float { a < 0.5 ? 2 * a * b : 1 - 2 * (1 - a) * (1 - b) }
    static func softLight(_ a: Float, _ b: Float) -> Float {
        b < 0.5 ? a - (1 - 2 * b) * a * (1 - a) : a + (2 * b - 1) * ((a < 0.25 ? ((16 * a - 12) * a + 4) * a : a.squareRoot()) - a)
    }
    static func hardLight(_ a: Float, _ b: Float) -> Float { overlay(b, a) }

    static func valueNoise(_ x: Float, _ y: Float, _ seed: Int) -> Float {
        let xf = x.rounded(.down), yf = y.rounded(.down)
        let xi = Int32(truncatingIfNeeded: ti(xf)), yi = Int32(truncatingIfNeeded: ti(yf)), tx = x - xf, ty = y - yf
        let sd = Int32(truncatingIfNeeded: seed)
        func hsh(_ i: Int32, _ j: Int32) -> Float {
            var v = i &* 374761393 &+ j &* 668265263 &+ sd &* 144269
            v = (v ^ Int32(bitPattern: UInt32(bitPattern: v) >> 13)) &* 1274126177
            v = v ^ Int32(bitPattern: UInt32(bitPattern: v) >> 16)
            return Float(v & 0xFFFF) / 65535
        }
        let sx = tx * tx * (3 - 2 * tx), sy = ty * ty * (3 - 2 * ty)
        return mix(mix(hsh(xi, yi), hsh(xi &+ 1, yi), sx), mix(hsh(xi, yi &+ 1), hsh(xi &+ 1, yi &+ 1), sx), sy)
    }

    static func fbm(_ x: Float, _ y: Float, _ seed: Int, _ oct: Int = 4) -> Float {
        var s: Float = 0, amp: Float = 0.5, f: Float = 1, n: Float = 0
        for k in 0..<oct { s += amp * valueNoise(x * f, y * f, seed + k); n += amp; amp *= 0.5; f *= 2 }
        return s / n
    }

    static func palette(_ src: FxImage, _ n: Int) -> [UInt32] {
        let step = max(1, src.px.count / 20000)
        var cols: [UInt32] = []
        var i = 0
        while i < src.px.count { if a(src.px[i]) > 0 { cols.append(src.px[i] & 0xFFFFFF) }; i += step }
        if cols.isEmpty { return [0] }
        var boxes: [[UInt32]] = [cols]
        while boxes.count < n {
            var bestK = -1, bestCh: UInt32 = 0, bestSpan = -1
            for (k, bx) in boxes.enumerated() where bx.count > 1 {
                let rs = bx.map { r($0) }.max()! - bx.map { r($0) }.min()!
                let gs = bx.map { g($0) }.max()! - bx.map { g($0) }.min()!
                let bs = bx.map { b($0) }.max()! - bx.map { b($0) }.min()!
                let span = max(rs, max(gs, bs))
                if span > bestSpan { bestSpan = span; bestK = k; bestCh = (rs >= gs && rs >= bs) ? 16 : (gs >= bs ? 8 : 0) }
            }
            if bestK < 0 { break }
            let box = boxes[bestK].enumerated().sorted { l, rr in
                let lv = ch(l.element, bestCh), rv = ch(rr.element, bestCh)
                return lv != rv ? lv < rv : l.offset < rr.offset
            }.map(\.element)
            boxes.remove(at: bestK)
            boxes.append(Array(box[0..<(box.count / 2)])); boxes.append(Array(box[(box.count / 2)...]))
            boxes = boxes.filter { !$0.isEmpty }
        }
        return boxes.map { bx in
            let s = bx.count
            return rgb(bx.reduce(0) { $0 + r($1) } / s, bx.reduce(0) { $0 + g($1) } / s, bx.reduce(0) { $0 + b($1) } / s)
        }
    }

    static func nearest(_ pal: [UInt32], _ r: Int, _ g: Int, _ b: Int) -> UInt32 {
        var best = pal[0], bd = Int.max
        for c in pal { let dr = r - Fx.r(c), dg = g - Fx.g(c), db = b - Fx.b(c); let d = dr * dr + dg * dg + db * db; if d < bd { bd = d; best = c } }
        return best
    }

    static func mask(_ src: FxImage, _ threshold: Int) -> [Bool] { src.px.map { a($0) > 127 && lum($0) < threshold } }

    static func fromMask(_ src: FxImage, _ m: [Bool], on: UInt32 = 0xFF00_0000, off: UInt32 = 0xFFFF_FFFF) -> FxImage { FxImage(src.w, src.h, m.map { $0 ? on : off }) }

    static func dist(_ x: Float, _ y: Float) -> Float { (x * x + y * y).squareRoot() }
    static func rad(_ d: Float) -> Float { d * .pi / 180 }
}
