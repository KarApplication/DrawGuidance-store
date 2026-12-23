import Foundation

/// v64 K7 kategori 10 (piksel ve palet), 11 (morfolojik), 12 (özel görüntü işleme) — Android `FxMisc.kt`.
enum FxMisc {
    static func pixelate(_ src: FxImage, _ cell: Int) -> FxImage {
        let c = max(1, cell)
        var out = [UInt32](repeating: 0, count: src.px.count)
        var by = 0
        while by < src.h {
            var bx = 0
            while bx < src.w {
                var sa = 0, sr = 0, sg = 0, sb = 0, n = 0
                for y in by..<min(src.h, by + c) { for x in bx..<min(src.w, bx + c) { let p = src.px[y * src.w + x]; sa += Fx.a(p); sr += Fx.r(p); sg += Fx.g(p); sb += Fx.b(p); n += 1 } }
                let v = Fx.argb(sa / n, sr / n, sg / n, sb / n)
                for y in by..<min(src.h, by + c) { for x in bx..<min(src.w, bx + c) { out[y * src.w + x] = v } }
                bx += c
            }
            by += c
        }
        return FxImage(src.w, src.h, out)
    }

    private static func cells(_ src: FxImage, _ cell: Int, _ seed: Int32) -> ([UInt32], [Float]) {
        let c = max(2, cell), gw = (src.w + c - 1) / c, gh = (src.h + c - 1) / c
        let rng = Rng(seed)
        var cx = [Float](repeating: 0, count: gw * gh), cy = cx
        for j in 0..<gh { for i in 0..<gw { cx[j * gw + i] = (Float(i) + rng.unit()) * Float(c); cy[j * gw + i] = (Float(j) + rng.unit()) * Float(c) } }
        var owner = [Int](repeating: 0, count: src.px.count), edge = [Float](repeating: 0, count: src.px.count)
        for y in 0..<src.h { for x in 0..<src.w {
            let gi = x / c, gj = y / c
            var best = -1, bd = Float.greatestFiniteMagnitude, second = Float.greatestFiniteMagnitude
            for j in (gj - 1)...(gj + 1) { for i in (gi - 1)...(gi + 1) {
                if i < 0 || j < 0 || i >= gw || j >= gh { continue }
                let k = j * gw + i, d = (cx[k] - Float(x)) * (cx[k] - Float(x)) + (cy[k] - Float(y)) * (cy[k] - Float(y))
                if d < bd { second = bd; bd = d; best = k } else if d < second { second = d }
            } }
            owner[y * src.w + x] = best; edge[y * src.w + x] = second.squareRoot() - bd.squareRoot()
        } }
        var sums = [[Int]](repeating: [0, 0, 0, 0, 0], count: gw * gh)
        for i in 0..<owner.count { let p = src.px[i], o = owner[i]; sums[o][0] += Fx.a(p); sums[o][1] += Fx.r(p); sums[o][2] += Fx.g(p); sums[o][3] += Fx.b(p); sums[o][4] += 1 }
        let col: [UInt32] = sums.map { s in s[4] == 0 ? 0 : Fx.argb(s[0] / s[4], s[1] / s[4], s[2] / s[4], s[3] / s[4]) }
        return (owner.map { col[$0] }, edge)
    }

    private static func bayer(_ n: Int) -> [[Int]] {
        var m = [[0, 2], [3, 1]]
        while m.count < n {
            let s = m.count
            var nm = [[Int]](repeating: [Int](repeating: 0, count: s * 2), count: s * 2)
            for y in 0..<s { for x in 0..<s { let v = m[y][x] * 4; nm[y][x] = v; nm[y][x + s] = v + 2; nm[y + s][x] = v + 3; nm[y + s][x + s] = v + 1 } }
            m = nm
        }
        return m
    }

    private static func ordered(_ src: FxImage, _ levels: Int, _ size: Int) -> FxImage {
        let m = bayer(size), n = m.count, q = levels - 1
        return FxImage(src.w, src.h, (0..<src.px.count).map { i in
            let x = i % src.w, y = i / src.w, t = (Float(m[y % n][x % n]) + 0.5) / Float(n * n) - 0.5, c = src.px[i]
            func ch(_ v: Int) -> Int { Fx.clamp(Fx.round(Fx.cl(Float(v) / 255 * Float(q) + t, 0, Float(q))) * 255 / q) }
            return Fx.argb(Fx.a(c), ch(Fx.r(c)), ch(Fx.g(c)), ch(Fx.b(c)))
        })
    }

    private static func floyd(_ src: FxImage, _ levels: Int, _ pal: [UInt32]? = nil) -> FxImage {
        let w = src.w, h = src.h
        var er = src.px.map { Float(Fx.r($0)) }, eg = src.px.map { Float(Fx.g($0)) }, eb = src.px.map { Float(Fx.b($0)) }
        var out = [UInt32](repeating: 0, count: w * h)
        let q = max(1, levels - 1)
        for y in 0..<h { for x in 0..<w {
            let i = y * w + x, ro = Fx.cl(er[i], 0, 255), go = Fx.cl(eg[i], 0, 255), bo = Fx.cl(eb[i], 0, 255)
            let nc: UInt32
            if let pal = pal { nc = Fx.nearest(pal, Fx.ti(ro), Fx.ti(go), Fx.ti(bo)) } else {
                nc = Fx.rgb(Fx.clamp(Fx.round(ro / 255 * Float(q)) * 255 / q), Fx.clamp(Fx.round(go / 255 * Float(q)) * 255 / q), Fx.clamp(Fx.round(bo / 255 * Float(q)) * 255 / q))
            }
            out[i] = (nc & 0xFFFFFF) | (src.px[i] & Fx.alphaMask)
            let dr = ro - Float(Fx.r(nc)), dg = go - Float(Fx.g(nc)), db = bo - Float(Fx.b(nc))
            func spread(_ xx: Int, _ yy: Int, _ f: Float) { if xx >= 0 && xx < w && yy < h { let j = yy * w + xx; er[j] += dr * f; eg[j] += dg * f; eb[j] += db * f } }
            spread(x + 1, y, 7.0 / 16); spread(x - 1, y + 1, 3.0 / 16); spread(x, y + 1, 5.0 / 16); spread(x + 1, y + 1, 1.0 / 16)
        } }
        return FxImage(w, h, out)
    }

    static let palettes: [[UInt32]] = [
        [0x000000, 0x1D2B53, 0x7E2553, 0x008751, 0xAB5236, 0x5F574F, 0xC2C3C7, 0xFFF1E8, 0xFF004D, 0xFFA300, 0xFFEC27, 0x00E436, 0x29ADFF, 0x83769C, 0xFF77A8, 0xFFCCAA],
        [0x0F380F, 0x306230, 0x8BAC0F, 0x9BBC0F],
        [0x000000, 0xFFFFFF, 0x880000, 0xAAFFEE, 0xCC44CC, 0x00CC55, 0x0000AA, 0xEEEE77, 0xDD8855, 0x664400, 0xFF7777, 0x333333, 0x777777, 0xAAFF66, 0x0088FF, 0xBBBBBB],
        [0x2E3440, 0x4C566A, 0xD8DEE9, 0xECEFF4, 0x88C0D0, 0x5E81AC, 0xBF616A, 0xD08770, 0xEBCB8B, 0xA3BE8C, 0xB48EAD],
    ]

    private static let webSafe: [UInt32] = (0..<216).map { k in Fx.rgb((k / 36) * 51, (k / 6 % 6) * 51, k % 6 * 51) }

    static func canny(_ src: FxImage, _ low: Float, _ high: Float) -> FxImage {
        let w = src.w, h = src.h, (gx, gy) = Fx.sobel(Fx.gauss(src, 1.4))
        let mag: [Float] = (0..<(w * h)).map { (i: Int) -> Float in
            let e: Float = gx[i] * gx[i] + gy[i] * gy[i]
            return e.squareRoot() / 4
        }
        var nms = [Float](repeating: 0, count: w * h)
        if w > 2 && h > 2 {
            for y in 1..<(h - 1) { for x in 1..<(w - 1) {
                let i = y * w + x
                var ang = Double(atan2(gy[i], gx[i])) * 180 / .pi + 180
                ang = ang.truncatingRemainder(dividingBy: 180)
                let (a1, a2): (Float, Float)
                if ang < 22.5 || ang >= 157.5 { (a1, a2) = (mag[i - 1], mag[i + 1]) } else if ang < 67.5 { (a1, a2) = (mag[i - w + 1], mag[i + w - 1]) }
                else if ang < 112.5 { (a1, a2) = (mag[i - w], mag[i + w]) } else { (a1, a2) = (mag[i - w - 1], mag[i + w + 1]) }
                nms[i] = mag[i] >= a1 && mag[i] >= a2 ? mag[i] : 0
            } }
        }
        var edge = [Bool](repeating: false, count: w * h), stack: [Int] = []
        for i in 0..<nms.count where nms[i] >= high { edge[i] = true; stack.append(i) }
        while let i = stack.popLast() {
            let x = i % w, y = i / w
            for dy in -1...1 { for dx in -1...1 {
                let xx = x + dx, yy = y + dy
                if xx < 0 || xx >= w || yy < 0 || yy >= h { continue }
                let j = yy * w + xx
                if !edge[j] && nms[j] >= low { edge[j] = true; stack.append(j) }
            } }
        }
        return FxImage(w, h, (0..<(w * h)).map { Fx.gray(Fx.a(src.px[$0]), edge[$0] ? 255 : 0) })
    }

    private static func skeleton(_ m: [Bool], _ w: Int, _ h: Int) -> [Bool] {
        var img = m, changed = true, it = 0
        while changed && it < 60 {
            changed = false; it += 1
            for step in 0...1 {
                var del: [Int] = []
                if w > 2 && h > 2 {
                    for y in 1..<(h - 1) { for x in 1..<(w - 1) {
                        let i = y * w + x; if !img[i] { continue }
                        let n = [img[i - w], img[i - w + 1], img[i + 1], img[i + w + 1], img[i + w], img[i + w - 1], img[i - 1], img[i - w - 1]]
                        let bn = n.filter { $0 }.count; if bn < 2 || bn > 6 { continue }
                        var an = 0; for k in 0..<8 where !n[k] && n[(k + 1) % 8] { an += 1 }
                        if an != 1 { continue }
                        if step == 0 && ((n[0] && n[2] && n[4]) || (n[2] && n[4] && n[6])) { continue }
                        if step == 1 && ((n[0] && n[2] && n[6]) || (n[0] && n[4] && n[6])) { continue }
                        del.append(i)
                    } }
                }
                if !del.isEmpty { changed = true; for d in del { img[d] = false } }
            }
        }
        return img
    }

    private static func distance(_ m: [Bool], _ w: Int, _ h: Int) -> [Float] {
        var d: [Float] = m.map { $0 ? 0 : 1e9 }
        let s2: Float = 1.4142
        for y in 0..<h { for x in 0..<w {
            let i = y * w + x; var v = d[i]
            if x > 0 { v = min(v, d[i - 1] + 1) }; if y > 0 { v = min(v, d[i - w] + 1) }
            if x > 0 && y > 0 { v = min(v, d[i - w - 1] + s2) }; if x < w - 1 && y > 0 { v = min(v, d[i - w + 1] + s2) }
            d[i] = v
        } }
        for y in stride(from: h - 1, through: 0, by: -1) { for x in stride(from: w - 1, through: 0, by: -1) {
            let i = y * w + x; var v = d[i]
            if x < w - 1 { v = min(v, d[i + 1] + 1) }; if y < h - 1 { v = min(v, d[i + w] + 1) }
            if x < w - 1 && y < h - 1 { v = min(v, d[i + w + 1] + s2) }; if x > 0 && y < h - 1 { v = min(v, d[i + w - 1] + s2) }
            d[i] = v
        } }
        return d
    }

    private static func borderColor(_ src: FxImage) -> UInt32 {
        var sr = 0, sg = 0, sb = 0, n = 0
        for x in 0..<src.w { for y in [0, src.h - 1] { let c = src[x, y]; sr += Fx.r(c); sg += Fx.g(c); sb += Fx.b(c); n += 1 } }
        for y in 0..<src.h { for x in [0, src.w - 1] { let c = src[x, y]; sr += Fx.r(c); sg += Fx.g(c); sb += Fx.b(c); n += 1 } }
        return Fx.rgb(sr / n, sg / n, sb / n)
    }

    private static func bgMask(_ src: FxImage, _ tolerance: Float) -> [Float] {
        let bc = borderColor(src), tol = max(1, tolerance * 4.41)
        let raw = FxImage(src.w, src.h, src.px.map { (c: UInt32) -> UInt32 in
            let dr = Fx.r(c) - Fx.r(bc), dg = Fx.g(c) - Fx.g(bc), db = Fx.b(c) - Fx.b(bc)
            let d = Float(dr * dr + dg * dg + db * db).squareRoot()
            return Fx.gray(255, d < tol ? 255 : 0)
        })
        return Fx.gauss(raw, 2).px.map { Float(Fx.r($0)) / 255 }
    }

    private static func hiPass(_ s: FxImage, _ lowImg: FxImage, _ hiImg: FxImage) -> FxImage {
        FxImage(s.w, s.h, (0..<s.px.count).map { i in let c = hiImg.px[i], d = lowImg.px[i]; return Fx.argb(Fx.a(s.px[i]), Fx.r(c) - Fx.r(d) + 128, Fx.g(c) - Fx.g(d) + 128, Fx.b(c) - Fx.b(d) + 128) })
    }

    static let defs: [FxDef] = pixelDefs + morphDefs + specialDefs

    private static let pixelDefs: [FxDef] = [
        fxd("pixelize", 10, "Pikselleştir", "Pixelize", [fxpi("cell", "Hücre boyu", 2, 64, 8)]) { s, p in pixelate(s, p.i("cell")) },
        fxd("mosaic", 10, "Mozaik", "Mosaic", [fxpi("cell", "Hücre boyu", 4, 64, 12), fxpi("grout", "Derz", 0, 4, 1)]) { s, p in
            let c = p.i("cell"), gr = p.i("grout"), px = pixelate(s, c)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let x = i % s.w, y = i / s.w; return x % c < gr || y % c < gr ? (s.px[i] & Fx.alphaMask) | 0x3A3A3A : px.px[i] })
        },
        fxd("crystallize", 10, "Kristalleştir", "Crystallize", [fxpi("cell", "Hücre boyu", 4, 80, 16)]) { s, p in FxImage(s.w, s.h, cells(s, p.i("cell"), 71).0) },
        fxd("pointillize", 10, "Noktala", "Pointillize", [fxpi("cell", "Nokta boyu", 3, 40, 10)]) { s, p in
            let (col, edge) = cells(s, p.i("cell"), 72), rr = Float(p.i("cell")) * 0.35
            return FxImage(s.w, s.h, (0..<s.px.count).map { edge[$0] > rr * 0.6 ? col[$0] : (s.px[$0] & Fx.alphaMask) | 0xFFFFFF })
        },
        fxd("color_quantization", 10, "Renk nicemleme", "Color Quantization", [fxpi("colors", "Renk sayısı", 2, 64, 16)]) { s, p in
            let pal = Fx.palette(s, p.i("colors")); return Fx.map(s) { r, g, b in Fx.nearest(pal, r, g, b) }
        },
        fxd("palettize", 10, "Paletle", "Palettize", [fxpi("palette", "Palet", 0, 3, 0), fxpi("dither", "Titreşim", 0, 1, 0)]) { s, p in
            let pal = palettes[Fx.cli(p.i("palette"), 0, palettes.count - 1)]
            return p.i("dither") == 1 ? floyd(s, 2, pal) : Fx.map(s) { r, g, b in Fx.nearest(pal, r, g, b) }
        },
        fxd("index_color", 10, "Dizinli renk", "Index Color", [fxpi("dither", "Titreşim", 0, 1, 1)]) { s, p in
            p.i("dither") == 1 ? floyd(s, 2, webSafe) : Fx.map(s) { r, g, b in Fx.nearest(webSafe, r, g, b) }
        },
        fxd("dithering", 10, "Titreşim (dithering)", "Dithering", [fxpi("levels", "Düzey", 2, 8, 2)]) { s, p in
            let rng = Rng(73), q = p.i("levels") - 1
            return FxImage(s.w, s.h, s.px.map { c -> UInt32 in
                let t = rng.unit() - 0.5
                func ch(_ v: Int) -> Int { Fx.clamp(Fx.round(Fx.cl(Float(v) / 255 * Float(q) + t, 0, Float(q))) * 255 / q) }
                return Fx.argb(Fx.a(c), ch(Fx.r(c)), ch(Fx.g(c)), ch(Fx.b(c)))
            })
        },
        fxd("ordered_dithering", 10, "Sıralı titreşim", "Ordered Dithering", [fxpi("levels", "Düzey", 2, 8, 2)]) { s, p in ordered(s, p.i("levels"), 4) },
        fxd("floyd_steinberg", 10, "Floyd-Steinberg titreşimi", "Floyd-Steinberg Dithering", [fxpi("levels", "Düzey", 2, 8, 2)]) { s, p in floyd(s, p.i("levels")) },
        fxd("bayer_dithering", 10, "Bayer titreşimi", "Bayer Dithering", [fxpi("size", "Matris", 2, 8, 8), fxpi("levels", "Düzey", 2, 8, 2)]) { s, p in
            let z = p.i("size"); return ordered(s, p.i("levels"), z <= 2 ? 2 : (z <= 4 ? 4 : 8))
        },
        fxd("color_reduction", 10, "Renk azaltma", "Color Reduction", [fxpi("bits", "Kanal biti", 1, 7, 3)]) { s, p in
            let sh = 8 - p.i("bits"), mask = (0xFF << sh) & 0xFF
            return Fx.lut(s, (0..<256).map { Fx.clamp(($0 & mask) + (1 << sh) / 2) })
        },
        fxd("palette_extraction", 10, "Palet çıkarma", "Palette Extraction", [fxpi("colors", "Renk sayısı", 2, 16, 6)]) { s, p in
            let pal = Fx.palette(s, p.i("colors")); return Fx.map(s) { r, g, b in Fx.nearest(pal, r, g, b) }
        },
    ]

    private static let morphDefs: [FxDef] = [
        fxd("erosion", 11, "Aşındırma", "Erosion", [fxpi("radius", "Yarıçap", 1, 10, 2)]) { s, p in Fx.minMax(s, p.i("radius"), takeMax: true) },
        fxd("dilation", 11, "Genişletme", "Dilation", [fxpi("radius", "Yarıçap", 1, 10, 2)]) { s, p in Fx.minMax(s, p.i("radius"), takeMax: false) },
        fxd("opening", 11, "Açma", "Opening", [fxpi("radius", "Yarıçap", 1, 10, 2)]) { s, p in Fx.minMax(Fx.minMax(s, p.i("radius"), takeMax: true), p.i("radius"), takeMax: false) },
        fxd("closing", 11, "Kapama", "Closing", [fxpi("radius", "Yarıçap", 1, 10, 2)]) { s, p in Fx.minMax(Fx.minMax(s, p.i("radius"), takeMax: false), p.i("radius"), takeMax: true) },
        fxd("skeletonization", 11, "İskeletleştirme", "Skeletonization", [fxpi("threshold", "Eşik", 20, 240, 128)]) { s, p in Fx.fromMask(s, skeleton(Fx.mask(s, p.i("threshold")), s.w, s.h)) },
        fxd("morph_gradient", 11, "Morfolojik gradyan", "Morphological Gradient", [fxpi("radius", "Yarıçap", 1, 6, 1)]) { s, p in
            let d = Fx.minMax(s, p.i("radius"), takeMax: false), e = Fx.minMax(s, p.i("radius"), takeMax: true)
            return FxImage(s.w, s.h, (0..<s.px.count).map { Fx.gray(Fx.a(s.px[$0]), abs(Fx.lum(d.px[$0]) - Fx.lum(e.px[$0]))) })
        },
        fxd("distance_transform", 11, "Uzaklık dönüşümü", "Distance Transform", [fxpi("threshold", "Eşik", 20, 240, 128), fxp("scale", "Ölçek", 0.5, 10, 3)]) { s, p in
            let d = distance(Fx.mask(s, p.i("threshold")), s.w, s.h); return FxImage(s.w, s.h, d.map { Fx.gray(255, Fx.clampF(min(255, $0 * p["scale"]))) })
        },
        fxd("contour_extraction", 11, "Kontur çıkarma", "Contour Extraction", [fxpi("threshold", "Eşik", 20, 240, 128)]) { s, p in
            let m = Fx.mask(s, p.i("threshold")), w = s.w
            return FxImage(s.w, s.h, (0..<m.count).map { i -> UInt32 in
                let x = i % w, y = i / w
                let edge = m[i] && (x == 0 || y == 0 || x == w - 1 || y == s.h - 1 || !m[i - 1] || !m[i + 1] || !m[i - w] || !m[i + w])
                return edge ? 0xFF00_0000 : 0xFFFF_FFFF
            })
        },
        fxd("shape_smoothing", 11, "Şekil yumuşatma", "Shape Smoothing", [fxp("radius", "Yarıçap", 1, 10, 3), fxpi("threshold", "Eşik", 20, 240, 128)]) { s, p in
            let bl = Fx.gauss(Fx.fromMask(s, Fx.mask(s, p.i("threshold"))), p["radius"])
            return FxImage(s.w, s.h, bl.px.map { Fx.r($0) < 128 ? 0xFF00_0000 : 0xFFFF_FFFF })
        },
        fxd("corner_rounding", 11, "Köşe yuvarlatma", "Corner Rounding", [fxpi("radius", "Yarıçap", 1, 12, 4)]) { s, p in
            let rr = p.i("radius"), opened = Fx.minMax(Fx.minMax(s, rr, takeMax: true), rr, takeMax: false)
            return Fx.minMax(Fx.minMax(opened, rr, takeMax: false), rr, takeMax: true)
        },
    ]

    private static let specialDefs: [FxDef] = [
        fxd("auto_color", 12, "Otomatik renk", "Auto Color", [fxp("clip", "Kırpma %", 0, 5, 0.5)]) { s, p in FxColor.stretch(s, p["clip"], true) },
        fxd("auto_white_balance", 12, "Otomatik beyaz dengesi", "Auto White Balance") { s, _ in
            var sr = 0, sg = 0, sb = 0, n = 0
            for c in s.px where Fx.a(c) > 0 { sr += Fx.r(c); sg += Fx.g(c); sb += Fx.b(c); n += 1 }
            if n == 0 { return s.copy() }
            let mr = max(1, Float(sr) / Float(n)), mg = max(1, Float(sg) / Float(n)), mb = max(1, Float(sb) / Float(n)), m = (mr + mg + mb) / 3
            return Fx.lut(s, Fx.table { Float($0) * m / mr }, Fx.table { Float($0) * m / mg }, Fx.table { Float($0) * m / mb })
        },
        fxd("color_replacement", 12, "Renk değiştirme", "Color Replacement", [fxp("from", "Kaynak ton", 0, 360, 0), fxp("to", "Hedef ton", 0, 360, 200), fxp("range", "Aralık", 5, 90, 30)]) { s, p in
            Fx.map(s) { r, g, b in
                let h = Fx.toHsl(r, g, b), d = abs(((h.0 - p["from"] + 540).truncatingRemainder(dividingBy: 360)) - 180)
                if d > p["range"] || h.1 < 0.08 { return Fx.rgb(r, g, b) }
                let t = 1 - d / p["range"]
                return Fx.fromHsl(h.0 + ((p["to"] - p["from"] + 540).truncatingRemainder(dividingBy: 360) - 180) * t, h.1, h.2)
            }
        },
        fxd("selective_blur", 12, "Seçici bulanıklık", "Selective Blur", [fxpi("radius", "Yarıçap", 1, 8, 3), fxp("threshold", "Eşik", 2, 60, 15)]) { s, p in
            FxBlur.bilateral(s, p.i("radius"), 50, threshold: p["threshold"])
        },
        fxd("background_blur", 12, "Arka plan bulanıklığı", "Background Blur", [fxp("radius", "Yarıçap", 2, 40, 12), fxp("tolerance", "Tolerans", 5, 80, 25)]) { s, p in
            let m = bgMask(s, p["tolerance"]), bl = Fx.gauss(s, p["radius"])
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], q = bl.px[i], t = m[i]
                return Fx.argbF(Fx.a(c), Fx.mix(Float(Fx.r(c)), Float(Fx.r(q)), t), Fx.mix(Float(Fx.g(c)), Float(Fx.g(q)), t), Fx.mix(Float(Fx.b(c)), Float(Fx.b(q)), t))
            })
        },
        fxd("background_removal", 12, "Arka plan kaldırma", "Background Removal", [fxp("tolerance", "Tolerans", 5, 80, 25)]) { s, p in
            let m = bgMask(s, p["tolerance"])
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let c = s.px[i]; return (UInt32(Fx.clampF(Float(Fx.a(c)) * (1 - m[i]))) << 24) | (c & 0xFFFFFF) })
        },
        fxd("foreground_extraction", 12, "Ön plan çıkarma", "Foreground Extraction", [fxp("tolerance", "Tolerans", 5, 80, 25), fxpi("feather", "Yumuşatma", 0, 8, 2)]) { s, p in
            let m = bgMask(s, p["tolerance"])
            let fm = Fx.gauss(FxImage(s.w, s.h, m.map { Fx.gray(255, Fx.clampF((1 - $0) * 255)) }), Float(p.i("feather")))
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], k = Float(Fx.r(fm.px[i])) / 255
                return (UInt32(Fx.clampF(Float(Fx.a(c)) * (k > 0.5 ? 1 : k * 2))) << 24) | (c & 0xFFFFFF)
            })
        },
        fxd("alpha_mask", 12, "Saydamlık maskesi", "Alpha Mask", [fxpi("invert", "Ters", 0, 1, 0)]) { s, p in
            let inv = p.i("invert") == 1
            return FxImage(s.w, s.h, s.px.map { c in let l = Fx.lum(c); let al = inv ? 255 - l : l; return (UInt32(Fx.clamp(Fx.a(c) * al / 255)) << 24) | (c & 0xFFFFFF) })
        },
        fxd("transparency", 12, "Saydamlık ayarı", "Transparency Adjustment", [fxp("opacity", "Opaklık", 0, 1, 0.6)]) { s, p in
            FxImage(s.w, s.h, s.px.map { c in (UInt32(Fx.clampF(Float(Fx.a(c)) * p["opacity"])) << 24) | (c & 0xFFFFFF) })
        },
        fxd("channel_isolation", 12, "Kanal ayırma", "Channel Isolation", [fxpi("channel", "Kanal", 0, 2, 0), fxpi("gray", "Gri", 0, 1, 0)]) { s, p in
            let ch = p.i("channel"), gr = p.i("gray") == 1
            return Fx.map(s) { r, g, b in
                let v = ch == 0 ? r : (ch == 1 ? g : b)
                if gr { return Fx.rgb(v, v, v) }
                return ch == 0 ? Fx.rgb(r, 0, 0) : (ch == 1 ? Fx.rgb(0, g, 0) : Fx.rgb(0, 0, b))
            }
        },
        fxd("channel_maximize", 12, "Kanal en büyük", "Channel Maximize") { s, _ in
            Fx.map(s) { r, g, b in let m = max(r, max(g, b)); return Fx.rgb(r == m ? r : 0, g == m ? g : 0, b == m ? b : 0) }
        },
        fxd("channel_minimize", 12, "Kanal en küçük", "Channel Minimize") { s, _ in
            Fx.map(s) { r, g, b in let m = min(r, min(g, b)); return Fx.rgb(r == m ? r : 255, g == m ? g : 255, b == m ? b : 255) }
        },
        fxd("normalize", 12, "Normalleştir", "Normalize") { s, _ in FxColor.stretch(s, 0, false) },
        fxd("wavelet_decompose", 12, "Dalgacık ayrıştırma", "Wavelet Decompose", [fxpi("level", "Düzey", 1, 5, 2)]) { s, p in
            let lv = p.i("level"); var cur = s, prev = s
            for k in 1...max(1, lv) { prev = cur; cur = Fx.boxBlur(cur, 1 << (k - 1)) }
            return hiPass(s, cur, prev)
        },
        fxd("frequency_separation", 12, "Frekans ayırma", "Frequency Separation", [fxp("radius", "Yarıçap", 1, 30, 6), fxpi("part", "Katman", 0, 1, 0)]) { s, p in
            let low = Fx.gauss(s, p["radius"]); return p.i("part") == 0 ? low : hiPass(s, low, s)
        },
        fxd("texture_synthesis", 12, "Doku sentezi", "Texture Synthesis", [fxpi("patch", "Parça boyu", 8, 128, 32)]) { s, p in
            let ps = min(p.i("patch"), min(s.w, s.h)), rng = Rng(81)
            var out = [UInt32](repeating: 0, count: s.px.count)
            var by = 0
            while by < s.h {
                var bx = 0
                while bx < s.w {
                    let sx = Fx.ti(rng.unit() * Float(max(1, s.w - ps))), sy = Fx.ti(rng.unit() * Float(max(1, s.h - ps)))
                    for y in by..<min(s.h, by + ps) { for x in bx..<min(s.w, bx + ps) { out[y * s.w + x] = s[sx + x - bx, sy + y - by] } }
                    bx += ps
                }
                by += ps
            }
            let o = FxImage(s.w, s.h, out)
            return Fx.blend(o, Fx.boxBlur(o, 2), 0.25)
        },
        fxd("pattern_generation", 12, "Desen üretme", "Pattern Generation", [fxpi("type", "Desen", 0, 3, 0), fxp("scale", "Ölçek", 4, 80, 20), fxp("amount", "Miktar", 0, 1, 0.5)]) { s, p in
            let t = p.i("type"), sc = p["scale"]
            return FxColor.texture(s, p["amount"]) { xi, yi in
                let x = Float(xi), y = Float(yi)
                switch t {
                case 0: return Fx.ti((x + y) / sc) % 2 == 0 ? 1 : 0.4
                case 1: return (Fx.ti(x / sc) + Fx.ti(y / sc)) % 2 == 0 ? 1 : 0.4
                case 2: let fx = x.truncatingRemainder(dividingBy: sc) - sc / 2, fy = y.truncatingRemainder(dividingBy: sc) - sc / 2; return (fx * fx + fy * fy).squareRoot() < sc * 0.3 ? 0.4 : 1
                default: return 0.7 + 0.3 * sin(x / sc * 6.283 + sin(y / sc * 3.14) * 2)
                }
            }
        },
        fxd("fractal_generation", 12, "Fraktal üretme", "Fractal Generation", [fxpi("type", "Tür", 0, 1, 0), fxp("zoom", "Yakınlık", 0.5, 6, 1), fxp("amount", "Miktar", 0, 1, 0.6)]) { s, p in
            let jul = p.i("type") == 1, sc = 3 / (Float(min(s.w, s.h)) * p["zoom"])
            let fr = FxImage(s.w, s.h, (0..<s.px.count).map { i -> UInt32 in
                let x0 = (Float(i % s.w) - Float(s.w) / 2) * sc - (jul ? 0 : 0.5), y0 = (Float(i / s.w) - Float(s.h) / 2) * sc
                var zx: Float = jul ? x0 : 0, zy: Float = jul ? y0 : 0
                let cx: Float = jul ? -0.8 : x0, cy: Float = jul ? 0.156 : y0
                var it = 0
                while it < 64 && zx * zx + zy * zy < 4 { let t = zx * zx - zy * zy + cx; zy = 2 * zx * zy + cy; zx = t; it += 1 }
                return it >= 64 ? 0xFF00_0000 : 0xFF00_0000 | Fx.fromHsl(200 + Float(it) * 9, 0.8, 0.5)
            })
            return Fx.blend(s, FxImage(s.w, s.h, (0..<s.px.count).map { (fr.px[$0] & 0xFFFFFF) | (s.px[$0] & Fx.alphaMask) }), p["amount"])
        },
        fxd("raindrops", 12, "Yağmur damlaları", "Raindrops", [fxpi("count", "Damla sayısı", 10, 400, 80), fxp("size", "Boyut", 2, 40, 12)]) { s, p in
            let rng = Rng(82), n = p.i("count")
            var drops: [[Float]] = []
            for _ in 0..<n { let a = rng.unit() * Float(s.w), b = rng.unit() * Float(s.h), c = p["size"] * (0.4 + rng.unit()); drops.append([a, b, c]) }
            var out = s.px
            for d in drops {
                let rr = d[2], x0 = Fx.ti((d[0] - rr).rounded(.down)), y0 = Fx.ti((d[1] - rr).rounded(.down)), span = Fx.ti(2 * rr)
                for y in y0...(y0 + span) { for x in x0...(x0 + span) {
                    if x < 0 || x >= s.w || y < 0 || y >= s.h { continue }
                    let dx = (Float(x) - d[0]) / rr, dy = (Float(y) - d[1]) / rr, q = dx * dx + dy * dy
                    if q > 1 { continue }
                    let k = 1 - (1 - q).squareRoot()
                    let c = Fx.sample(s, d[0] + dx * rr * (1 - k) * 0.5, d[1] + dy * rr * (1 - k) * 0.5)
                    let light: Float = dx < -0.2 && dy < -0.2 ? 40 * (1 - q) : 0
                    out[y * s.w + x] = Fx.argbF(Fx.a(s.px[y * s.w + x]), Float(Fx.r(c)) * 0.9 + light, Float(Fx.g(c)) * 0.9 + light, Float(Fx.b(c)) * 0.95 + light)
                } }
            }
            return FxImage(s.w, s.h, out)
        },
        fxd("small_tiles", 12, "Küçük karolar", "Small Tiles", [fxpi("size", "Karo boyu", 4, 60, 14), fxpi("gap", "Aralık", 0, 6, 2)]) { s, p in
            let c = p.i("size"), gp = p.i("gap"), px = pixelate(s, c)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = i % s.w, y = i / s.w, lx = x % c, ly = y % c
                if lx < gp || ly < gp { return (s.px[i] & Fx.alphaMask) | 0xF2F2F2 }
                let q = px.px[i], sh: Float = lx == gp || ly == gp ? 30 : (lx == c - 1 || ly == c - 1 ? -30 : 0)
                return Fx.argbF(Fx.a(q), Float(Fx.r(q)) + sh, Float(Fx.g(q)) + sh, Float(Fx.b(q)) + sh)
            })
        },
    ]
}
