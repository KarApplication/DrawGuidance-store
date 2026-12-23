import Foundation

/// v64 K6 kategori 5 (sanatsal), 6 (kenar ve kontur), 8 (ışık ve gölge) — Android `FxArt.kt`.
enum FxArt {
    static func edges(_ src: FxImage) -> [Float] {
        let (gx, gy) = Fx.sobel(src)
        return (0..<gx.count).map { min(255, (gx[$0] * gx[$0] + gy[$0] * gy[$0]).squareRoot() / 4) }
    }

    private static func gray(_ src: FxImage, _ v: [Float]) -> FxImage { FxImage(src.w, src.h, (0..<v.count).map { Fx.gray(Fx.a(src.px[$0]), Fx.clampF(v[$0])) }) }

    static func oil(_ src: FxImage, _ radius: Int, _ levels: Int) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        var cnt = [Int](repeating: 0, count: levels), sr = cnt, sg = cnt, sb = cnt
        for y in 0..<src.h { for x in 0..<src.w {
            for k in 0..<levels { cnt[k] = 0; sr[k] = 0; sg[k] = 0; sb[k] = 0 }
            for dy in -radius...radius { for dx in -radius...radius {
                let c = src[x + dx, y + dy], k = Fx.lum(c) * (levels - 1) / 255
                cnt[k] += 1; sr[k] += Fx.r(c); sg[k] += Fx.g(c); sb[k] += Fx.b(c)
            } }
            var best = 0
            for k in 1..<levels where cnt[k] > cnt[best] { best = k }
            out[y * src.w + x] = Fx.argb(Fx.a(src.px[y * src.w + x]), sr[best] / cnt[best], sg[best] / cnt[best], sb[best] / cnt[best])
        } }
        return FxImage(src.w, src.h, out)
    }

    static func sketch(_ src: FxImage, _ radius: Float) -> FxImage {
        let l = Fx.luma(src), g0 = gray(src, l)
        let inv = Fx.gauss(Fx.map(g0) { r, _, _ in let v = 255 - r; return Fx.rgb(v, v, v) }, radius)
        return FxImage(src.w, src.h, (0..<l.count).map { i in
            let base = l[i], bl = Float(Fx.r(inv.px[i]))
            let v: Float = bl >= 255 ? 255 : min(255, base * 255 / (255 - bl))
            return Fx.gray(Fx.a(src.px[i]), Fx.clampF(v))
        })
    }

    private static func posterize(_ src: FxImage, _ n: Int) -> FxImage {
        Fx.lut(src, Fx.table { Float(Fx.round(Float($0) / 255 * Float(n - 1))) * 255 / Float(n - 1) })
    }

    private static func inkOver(_ base: FxImage, _ src: FxImage, _ threshold: Float, _ color: UInt32 = 0x111111) -> FxImage {
        let e = edges(Fx.gauss(src, 1))
        return FxImage(base.w, base.h, (0..<e.count).map { e[$0] > threshold ? (base.px[$0] & Fx.alphaMask) | color : base.px[$0] })
    }

    private static func hatch(_ x: Int, _ y: Int, _ angle: Float, _ spacing: Float, _ ink: Float) -> Bool {
        let u = Float(x) * cos(angle) + Float(y) * sin(angle)
        let f = ((u / spacing).truncatingRemainder(dividingBy: 1) + 1).truncatingRemainder(dividingBy: 1)
        return f < ink
    }

    private static func halftone(_ src: FxImage, _ cell: Float, _ angle: Float, _ color: Bool) -> FxImage {
        let ca = cos(angle), sa = sin(angle)
        return FxImage(src.w, src.h, (0..<src.px.count).map { i in
            let x = Float(i % src.w), y = Float(i / src.w)
            let u = x * ca + y * sa, v = -x * sa + y * ca
            let cu = ((u / cell).rounded(.down) + 0.5) * cell, cv = ((v / cell).rounded(.down) + 0.5) * cell
            let sx = cu * ca - cv * sa, sy = cu * sa + cv * ca
            let c = Fx.sample(src, sx, sy), dark = 1 - Float(Fx.lum(c)) / 255
            let d = Fx.dist(u - cu, v - cv) / (cell * 0.5)
            let on = d < dark.squareRoot() * 1.1
            let ink: UInt32 = color ? c | Fx.alphaMask : Fx.alphaMask
            return on ? (ink & 0xFFFFFF) | (src.px[i] & Fx.alphaMask) : (src.px[i] & Fx.alphaMask) | 0xFFFFFF
        })
    }

    private static func stipple(_ src: FxImage, _ density: Float, _ size: Float, _ colored: Bool, _ seed: Int32) -> FxImage {
        var out = src.px.map { ($0 & Fx.alphaMask) | 0xFFFFFF }
        let rng = Rng(seed), n = min(400000, Fx.ti(Float(src.w * src.h) * density / (size * size)))
        let rr = max(1, Fx.ti(size))
        for _ in 0..<max(0, n) {
            let x = Fx.cli(Fx.ti(rng.unit() * Float(src.w)), 0, src.w - 1), y = Fx.cli(Fx.ti(rng.unit() * Float(src.h)), 0, src.h - 1)
            let c = src[x, y]
            if rng.unit() < 1 - Float(Fx.lum(c)) / 255 || colored {
                let ink: UInt32 = colored ? c & 0xFFFFFF : 0x111111
                for dy in -rr...rr { for dx in -rr...rr where dx * dx + dy * dy <= rr * rr {
                    let xx = x + dx, yy = y + dy
                    if xx >= 0 && xx < src.w && yy >= 0 && yy < src.h { out[yy * src.w + xx] = (out[yy * src.w + xx] & Fx.alphaMask) | ink }
                } }
            }
        }
        return FxImage(src.w, src.h, out)
    }

    private static func alphaBlur(_ src: FxImage, _ radius: Float, _ dx: Int = 0, _ dy: Int = 0) -> [Float] {
        let m = FxImage(src.w, src.h, (0..<src.px.count).map { i in Fx.gray(255, Fx.a(src[i % src.w - dx, i / src.w - dy])) })
        let bl = Fx.gauss(m, radius)
        return bl.px.map { Float(Fx.r($0)) / 255 }
    }

    private static func under(_ src: FxImage, _ mask: [Float], _ color: UInt32, _ opacity: Float) -> FxImage {
        FxImage(src.w, src.h, (0..<src.px.count).map { i in
            let c = src.px[i], ca = Float(Fx.a(c)) / 255, sa = mask[i] * opacity
            let outA = ca + sa * (1 - ca)
            if outA <= 0 { return 0 }
            func ch(_ s: UInt32) -> Float { (Float(Fx.ch(c, s)) * ca + Float(Fx.ch(color, s)) * sa * (1 - ca)) / outA }
            return Fx.argbF(Fx.clampF(outA * 255), ch(16), ch(8), ch(0))
        })
    }

    private static func lightBlend(_ src: FxImage, _ light: [Float], _ color: UInt32) -> FxImage {
        FxImage(src.w, src.h, (0..<src.px.count).map { i in
            let c = src.px[i], t = Fx.cl(light[i], 0, 1)
            func ch(_ s: UInt32) -> Float { 255 * Fx.screen(Float(Fx.ch(c, s)) / 255, Float(Fx.ch(color, s)) / 255 * t) }
            return Fx.argbF(Fx.a(c), ch(16), ch(8), ch(0))
        })
    }

    private static func blendWith(_ src: FxImage, _ color: UInt32, _ amount: Float, _ mode: @escaping (Float, Float) -> Float) -> FxImage {
        Fx.map(src) { r, g, b in
            func ch(_ v: Int, _ s: UInt32) -> Int { Fx.clampF(255 * Fx.mix(Float(v) / 255, mode(Float(v) / 255, Float(Fx.ch(color, s)) / 255), amount)) }
            return Fx.rgb(ch(r, 16), ch(g, 8), ch(b, 0))
        }
    }

    static func emboss(_ src: FxImage, _ angle: Float, _ depth: Float, _ colored: Bool) -> FxImage {
        let dx = cos(Fx.rad(angle)), dy = -sin(Fx.rad(angle))
        let l = Fx.luma(src), rx = Fx.round(dx), ry = Fx.round(dy)
        return FxImage(src.w, src.h, (0..<l.count).map { i in
            let x = i % src.w, y = i / src.w
            func L(_ xx: Int, _ yy: Int) -> Float { l[Fx.cli(yy, 0, src.h - 1) * src.w + Fx.cli(xx, 0, src.w - 1)] }
            let d = (L(x + rx, y + ry) - L(x - rx, y - ry)) * depth
            let c = src.px[i]
            return colored ? Fx.argbF(Fx.a(c), Float(Fx.r(c)) + d, Float(Fx.g(c)) + d, Float(Fx.b(c)) + d) : Fx.gray(Fx.a(c), Fx.clampF(128 + d))
        })
    }

    private static func screenAdd(_ s: FxImage, _ q0: FxImage, _ k: Float) -> FxImage {
        FxImage(s.w, s.h, (0..<s.px.count).map { i in
            let c = s.px[i], q = q0.px[i]
            return Fx.argbF(Fx.a(c), 255 * Fx.screen(Float(Fx.r(c)) / 255, min(1, Float(Fx.r(q)) / 255 * k)), 255 * Fx.screen(Float(Fx.g(c)) / 255, min(1, Float(Fx.g(q)) / 255 * k)),
                            255 * Fx.screen(Float(Fx.b(c)) / 255, min(1, Float(Fx.b(q)) / 255 * k)))
        })
    }

    private static func bright(_ s: FxImage, _ t: Int) -> FxImage { Fx.map(s) { r, g, b in (r * 299 + g * 587 + b * 114) / 1000 > t ? Fx.rgb(r, g, b) : 0 } }

    static let defs: [FxDef] = artDefs + edgeDefs + lightDefs

    private static let artDefs: [FxDef] = [
        fxd("oil_painting", 5, "Yağlı boya", "Oil Painting", [fxpi("radius", "Fırça boyu", 1, 6, 3), fxpi("levels", "Detay", 4, 30, 16)]) { s, p in oil(s, p.i("radius"), p.i("levels")) },
        fxd("watercolor", 5, "Suluboya", "Watercolor", [fxpi("radius", "Yarıçap", 1, 5, 2), fxp("edge", "Kenar koyuluğu", 0, 1, 0.5)]) { s, p in
            let m = Fx.gauss(Fx.median(s, p.i("radius")), 1.5), e = edges(m), k = p["edge"]
            let base = FxImage(s.w, s.h, (0..<e.count).map { i in let c = m.px[i], d = 1 - k * e[i] / 255; return Fx.argbF(Fx.a(c), Float(Fx.r(c)) * d + 20, Float(Fx.g(c)) * d + 20, Float(Fx.b(c)) * d + 20) })
            return FxColor.texture(base, 0.25) { x, y in 0.5 + 0.5 * Fx.fbm(Float(x) / 6, Float(y) / 6, 41) }
        },
        fxd("gouache", 5, "Guaj", "Gouache", [fxpi("levels", "Düzey", 3, 12, 6), fxpi("radius", "Yarıçap", 1, 4, 2)]) { s, p in posterize(Fx.median(s, p.i("radius")), p.i("levels")) },
        fxd("acrylic", 5, "Akrilik boya", "Acrylic Painting", [fxpi("radius", "Fırça boyu", 1, 5, 2)]) { s, p in
            Fx.map(oil(s, p.i("radius"), 12)) { r, g, b in let h = Fx.toHsl(r, g, b); return Fx.fromHsl(h.0, min(1, h.1 * 1.25), h.2) }
        },
        fxd("pastel", 5, "Pastel", "Pastel", [fxp("softness", "Yumuşaklık", 1, 10, 3)]) { s, p in
            let bl = Fx.gauss(s, p["softness"])
            return FxColor.texture(Fx.map(bl) { r, g, b in Fx.rgb(Fx.clampF(Float(r) * 0.75 + 70), Fx.clampF(Float(g) * 0.75 + 70), Fx.clampF(Float(b) * 0.75 + 70)) }, 0.3) { x, y in
                0.4 + 0.6 * Fx.valueNoise(Float(x) / 2, Float(y) / 7, 42)
            }
        },
        fxd("colored_pencil", 5, "Kuru boya", "Colored Pencil", [fxp("radius", "Yarıçap", 1, 8, 3)]) { s, p in
            let sk = sketch(s, p["radius"])
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], t = Float(Fx.r(sk.px[i])) / 255, hatchOn: Float = hatch(i % s.w, i / s.w, 0.8, 4, 0.5) ? 0.85 : 1
                return Fx.argbF(Fx.a(c), Fx.mix(Float(Fx.r(c)), 255, t) * hatchOn, Fx.mix(Float(Fx.g(c)), 255, t) * hatchOn, Fx.mix(Float(Fx.b(c)), 255, t) * hatchOn)
            })
        },
        fxd("pencil_sketch", 5, "Karakalem eskiz", "Pencil Sketch", [fxp("radius", "Yarıçap", 1, 20, 6)]) { s, p in sketch(s, p["radius"]) },
        fxd("charcoal", 5, "Kömür kalem", "Charcoal", [fxp("radius", "Yarıçap", 1, 20, 5)]) { s, p in
            let sk = sketch(s, p["radius"]), rng = Rng(43)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let v = Fx.r(sk.px[i]); let d = Float(255 - v) * 1.6 + rng.signed() * 18; return Fx.gray(Fx.a(s.px[i]), Fx.clampF(255 - d)) })
        },
        fxd("ink_drawing", 5, "Mürekkep çizim", "Ink Drawing", [fxp("threshold", "Eşik", 5, 120, 35)]) { s, p in
            let e = edges(Fx.gauss(s, 1)); return FxImage(s.w, s.h, (0..<e.count).map { Fx.gray(Fx.a(s.px[$0]), e[$0] > p["threshold"] ? 15 : 255) })
        },
        fxd("pen_ink", 5, "Kalem ve mürekkep", "Pen and Ink", [fxp("threshold", "Eşik", 5, 120, 40), fxp("spacing", "Tarama aralığı", 3, 12, 5)]) { s, p in
            let e = edges(Fx.gauss(s, 1)), sp = p["spacing"]
            return FxImage(s.w, s.h, (0..<e.count).map { i in
                let l = Fx.lum(s.px[i]), x = i % s.w, y = i / s.w
                let ink = e[i] > p["threshold"] || (l < 110 && hatch(x, y, 0.785, sp, 0.3)) || (l < 60 && hatch(x, y, -0.785, sp, 0.3))
                return Fx.gray(Fx.a(s.px[i]), ink ? 20 : 250)
            })
        },
        fxd("comic_book", 5, "Çizgi roman", "Comic Book", [fxpi("levels", "Düzey", 3, 8, 4)]) { s, p in inkOver(posterize(Fx.gauss(s, 1), p.i("levels")), s, 45) },
        fxd("manga", 5, "Manga", "Manga", [fxp("cell", "Tram boyu", 3, 12, 5)]) { s, p in
            let g0 = Fx.map(s) { r, g, b in let l = (r * 299 + g * 587 + b * 114) / 1000; return Fx.rgb(l, l, l) }
            return inkOver(halftone(g0, p["cell"], Fx.rad(45), false), s, 40)
        },
        fxd("halftone", 5, "Yarım ton (raster nokta)", "Halftone", [fxp("cell", "Nokta aralığı", 3, 24, 8), fxp("angle", "Açı", 0, 90, 45), fxpi("color", "Renkli", 0, 1, 1)]) { s, p in
            halftone(s, p["cell"], Fx.rad(p["angle"]), p.i("color") == 1)
        },
        fxd("crosshatching", 5, "Çapraz tarama", "Crosshatching", [fxp("spacing", "Aralık", 3, 14, 6)]) { s, p in
            let sp = p["spacing"]
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let l = Fx.lum(s.px[i]), x = i % s.w, y = i / s.w
                let ink = (l < 200 && hatch(x, y, 0.785, sp, 0.25)) || (l < 140 && hatch(x, y, -0.785, sp, 0.25)) || (l < 80 && hatch(x, y, 0, sp, 0.25)) || (l < 40 && hatch(x, y, 1.571, sp, 0.25))
                return Fx.gray(Fx.a(s.px[i]), ink ? 25 : 250)
            })
        },
        fxd("stippling", 5, "Noktalama", "Stippling", [fxp("density", "Yoğunluk", 0.1, 2, 0.8)]) { s, p in stipple(s, p["density"], 1, false, 44) },
        fxd("pointillism", 5, "Noktacılık", "Pointillism", [fxp("size", "Nokta boyu", 1, 6, 3)]) { s, p in stipple(s, 1.6, p["size"], true, 45) },
        fxd("line_art", 5, "Çizgi sanatı", "Line Art", [fxp("threshold", "Eşik", 2, 60, 12)]) { s, p in
            let g1 = Fx.gauss(s, 1), g2 = Fx.gauss(s, 3)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in Fx.gray(Fx.a(s.px[i]), Float(Fx.lum(g2.px[i]) - Fx.lum(g1.px[i])) > p["threshold"] ? 0 : 255) })
        },
        fxd("cartoon", 5, "Karikatür", "Cartoon", [fxpi("levels", "Renk düzeyi", 3, 10, 6), fxp("edges", "Kenar eşiği", 10, 120, 40)]) { s, p in
            inkOver(posterize(FxBlur.bilateral(s, 3, 40), p.i("levels")), s, p["edges"])
        },
        fxd("cel_shading", 5, "Cel gölgelendirme", "Cel Shading", [fxpi("levels", "Gölge düzeyi", 2, 6, 3)]) { s, p in
            let n = Float(p.i("levels"))
            return inkOver(Fx.map(Fx.gauss(s, 1.5)) { r, g, b in let h = Fx.toHsl(r, g, b); let l = Float(Fx.round(h.2 * (n - 1))) / (n - 1); return Fx.fromHsl(h.0, h.1, 0.15 + 0.75 * l) }, s, 50)
        },
        fxd("pop_art", 5, "Pop art", "Pop Art", [fxpi("palette", "Palet", 0, 2, 0)]) { s, p in
            let pals: [[UInt32]] = [[0x1D1D9B, 0xFF2E88, 0xFFE600, 0xFFFFFF], [0x111111, 0xE63946, 0x00B4D8, 0xFFF1A8], [0x3A0CA3, 0x06D6A0, 0xFF9F1C, 0xF7F7F7]]
            let pal = pals[Fx.cli(p.i("palette"), 0, 2)]
            return Fx.map(s) { r, g, b in pal[min(3, (r * 299 + g * 587 + b * 114) / 1000 * 4 / 256)] }
        },
        fxd("vintage_poster", 5, "Eski afiş", "Vintage Poster", [fxpi("levels", "Düzey", 3, 8, 5)]) { s, p in
            FxColor.texture(Fx.map(posterize(s, p.i("levels"))) { r, g, b in Fx.rgb(Fx.clampF(Float(r) * 0.85 + 40), Fx.clampF(Float(g) * 0.8 + 30), Fx.clampF(Float(b) * 0.65 + 20)) }, 0.2) { x, y in
                0.5 + 0.5 * Fx.fbm(Float(x) / 5, Float(y) / 5, 46)
            }
        },
        fxd("woodcut", 5, "Ahşap baskı", "Woodcut", [fxpi("threshold", "Eşik", 40, 220, 120), fxp("grain", "Lif", 0, 1, 0.5)]) { s, p in
            FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = Float(i % s.w), y = Float(i / s.w)
                let wood = sin((y + 6 * Fx.fbm(x / 40, y / 8, 47)) * 0.6) * 30 * p["grain"]
                return Fx.gray(Fx.a(s.px[i]), Float(Fx.lum(s.px[i])) + wood > p["threshold"] ? 235 : 30)
            })
        },
        fxd("linocut", 5, "Linol baskı", "Linocut", [fxpi("threshold", "Eşik", 40, 220, 110)]) { s, p in
            let sm = Fx.median(s, 2), rng = Rng(48)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in Fx.gray(Fx.a(s.px[i]), Float(Fx.lum(sm.px[i])) + rng.signed() * 10 > p["threshold"] ? 240 : 25) })
        },
        fxd("engraving", 5, "Gravür", "Engraving", [fxp("spacing", "Çizgi aralığı", 3, 12, 5), fxp("angle", "Açı", 0, 180, 30)]) { s, p in
            let sp = p["spacing"], an = Fx.rad(p["angle"])
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let dark = 1 - Float(Fx.lum(s.px[i])) / 255
                return Fx.gray(Fx.a(s.px[i]), hatch(i % s.w, i / s.w, an, sp, dark * 0.9) ? 20 : 245)
            })
        },
        fxd("etching", 5, "Asitle oyma (etching)", "Etching", [fxp("spacing", "Çizgi aralığı", 2, 8, 3)]) { s, p in
            let sp = p["spacing"]
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = i % s.w, y = i / s.w, dark = 1 - Float(Fx.lum(s.px[i])) / 255
                let ink = hatch(x, y, 0.5, sp, dark * 0.6) || (dark > 0.55 && hatch(x, y, -0.9, sp, dark - 0.55))
                return Fx.argb(Fx.a(s.px[i]), ink ? 45 : 240, ink ? 35 : 232, ink ? 25 : 215)
            })
        },
        fxd("lithography", 5, "Taş baskı", "Lithography", [fxpi("threshold", "Eşik", 40, 220, 128), fxp("grain", "Gren", 0, 80, 40)]) { s, p in
            let rng = Rng(49)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in Fx.gray(Fx.a(s.px[i]), Float(Fx.lum(s.px[i])) + rng.signed() * p["grain"] > p["threshold"] ? 245 : 30) })
        },
        fxd("pixel_art", 5, "Piksel sanatı", "Pixel Art", [fxpi("cell", "Piksel boyu", 2, 32, 6), fxpi("colors", "Renk sayısı", 2, 32, 12)]) { s, p in
            let px = FxMisc.pixelate(s, p.i("cell")), pal = Fx.palette(px, p.i("colors"))
            return Fx.map(px) { r, g, b in Fx.nearest(pal, r, g, b) }
        },
    ]

    private static let edgeDefs: [FxDef] = [
        fxd("edge_detection", 6, "Kenar bulma", "Edge Detection") { s, _ in
            let l = Fx.luma(s)
            func L(_ x: Int, _ y: Int) -> Float { l[Fx.cli(y, 0, s.h - 1) * s.w + Fx.cli(x, 0, s.w - 1)] }
            return gray(s, (0..<l.count).map { i in let x = i % s.w, y = i / s.w; return min(255, abs(4 * L(x, y) - L(x - 1, y) - L(x + 1, y) - L(x, y - 1) - L(x, y + 1)) * 2) })
        },
        fxd("sobel_edge", 6, "Sobel kenarı", "Sobel Edge") { s, _ in gray(s, edges(s)) },
        fxd("canny_edge", 6, "Canny kenarı", "Canny Edge", [fxp("low", "Alt eşik", 5, 100, 20), fxp("high", "Üst eşik", 10, 200, 50)]) { s, p in FxMisc.canny(s, p["low"], p["high"]) },
        fxd("laplacian_edge", 6, "Laplace kenarı", "Laplacian Edge") { s, _ in
            Fx.map(Fx.conv3(Fx.gauss(s, 1), [-1, -1, -1, -1, 8, -1, -1, -1, -1])) { r, g, b in let l = min(255, r + g + b); return Fx.rgb(l, l, l) }
        },
        fxd("prewitt_edge", 6, "Prewitt kenarı", "Prewitt Edge") { s, _ in
            let l = Fx.luma(s)
            func L(_ x: Int, _ y: Int) -> Float { l[Fx.cli(y, 0, s.h - 1) * s.w + Fx.cli(x, 0, s.w - 1)] }
            return gray(s, (0..<l.count).map { i in
                let x = i % s.w, y = i / s.w
                let gx = (L(x + 1, y - 1) + L(x + 1, y) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + L(x - 1, y) + L(x - 1, y + 1))
                let gy = (L(x - 1, y + 1) + L(x, y + 1) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + L(x, y - 1) + L(x + 1, y - 1))
                return min(255, (gx * gx + gy * gy).squareRoot() / 3)
            })
        },
        fxd("contour_detection", 6, "Kontur bulma", "Contour Detection", [fxpi("levels", "Kontur sayısı", 2, 16, 6)]) { s, p in
            let n = Float(p.i("levels")), l = Fx.luma(Fx.gauss(s, 1.5))
            return FxImage(s.w, s.h, (0..<l.count).map { i in
                let x = i % s.w, y = i / s.w
                let k = Fx.ti(l[i] * n / 256), kr = Fx.ti(l[y * s.w + min(s.w - 1, x + 1)] * n / 256), kd = Fx.ti(l[min(s.h - 1, y + 1) * s.w + x] * n / 256)
                return Fx.gray(Fx.a(s.px[i]), k != kr || k != kd ? 20 : 255)
            })
        },
        fxd("outline", 6, "Dış çizgi", "Outline", [fxpi("width", "Kalınlık", 1, 10, 3)]) { s, p in
            let w = p.i("width")
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = i % s.w, y = i / s.w, c = s.px[i]
                if Fx.a(c) > 127 { return c }
                for dy in -w...w { for dx in -w...w where dx * dx + dy * dy <= w * w && Fx.a(s[x + dx, y + dy]) > 127 { return 0xFF11_1111 } }
                return c
            })
        },
        fxd("find_edges", 6, "Kenarları bul", "Find Edges") { s, _ in
            let (gx, gy) = Fx.sobel(s)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], m = min(1, (gx[i] * gx[i] + gy[i] * gy[i]).squareRoot() / 400)
                return Fx.argbF(Fx.a(c), 255 - Float(255 - Fx.r(c)) * m - 255 * m * 0.3, 255 - Float(255 - Fx.g(c)) * m - 255 * m * 0.3, 255 - Float(255 - Fx.b(c)) * m - 255 * m * 0.3)
            })
        },
        fxd("edge_glow", 6, "Kenar parıltısı", "Edge Glow", [fxp("radius", "Yarıçap", 0.5, 8, 2), fxp("intensity", "Yoğunluk", 0.5, 4, 2)]) { s, p in
            let e = edges(s)
            let gl = Fx.gauss(FxImage(s.w, s.h, (0..<e.count).map { i in let c = s.px[i], t = e[i] / 255; return Fx.argbF(255, Float(Fx.r(c)) * t, Float(Fx.g(c)) * t, Float(Fx.b(c)) * t) }), p["radius"])
            let o = Fx.map(gl) { r, g, b in Fx.rgb(Fx.clampF(Float(r) * p["intensity"]), Fx.clampF(Float(g) * p["intensity"]), Fx.clampF(Float(b) * p["intensity"])) }
            return FxImage(s.w, s.h, (0..<s.px.count).map { (o.px[$0] & 0xFFFFFF) | (s.px[$0] & Fx.alphaMask) })
        },
        fxd("line_extraction", 6, "Çizgi çıkarma", "Line Extraction", [fxp("threshold", "Eşik", 2, 60, 10), fxp("radius", "Yarıçap", 1, 6, 2)]) { s, p in
            let g1 = Fx.gauss(s, 0.8), g2 = Fx.gauss(s, p["radius"] + 1)
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in Fx.gray(Fx.a(s.px[i]), Float(Fx.lum(g2.px[i]) - Fx.lum(g1.px[i])) > p["threshold"] ? 0 : 255) })
        },
        fxd("sketch_edges", 6, "Eskiz kenarları", "Sketch Edges", [fxp("strength", "Güç", 0.5, 3, 1.4)]) { s, p in
            let e = edges(Fx.gauss(s, 1)); return gray(s, e.map { 255 - min(255, $0 * p["strength"]) })
        },
        fxd("emboss", 6, "Kabartma", "Emboss", [fxp("angle", "Işık açısı", 0, 360, 135), fxp("depth", "Derinlik", 0.5, 6, 2)]) { s, p in emboss(s, p["angle"], p["depth"], false) },
        fxd("relief", 6, "Rölyef", "Relief", [fxp("angle", "Işık açısı", 0, 360, 135), fxp("depth", "Derinlik", 0.2, 4, 1.2)]) { s, p in emboss(s, p["angle"], p["depth"], true) },
        fxd("bevel", 6, "Eğim", "Bevel", [fxpi("width", "Genişlik", 1, 20, 6), fxp("angle", "Işık açısı", 0, 360, 135)]) { s, p in FxGeo.bevel(s, p.i("width"), p["angle"], 1) },
    ]

    private static let lightDefs: [FxDef] = [
        fxd("drop_shadow", 8, "Gölge", "Drop Shadow", [fxpi("dx", "Kaydırma X", -40, 40, 8), fxpi("dy", "Kaydırma Y", -40, 40, 8), fxp("blur", "Yumuşaklık", 0, 30, 6), fxp("opacity", "Opaklık", 0, 1, 0.6)]) { s, p in
            under(s, alphaBlur(s, p["blur"], p.i("dx"), p.i("dy")), 0x000000, p["opacity"])
        },
        fxd("inner_shadow", 8, "İç gölge", "Inner Shadow", [fxpi("dx", "Kaydırma X", -30, 30, 5), fxpi("dy", "Kaydırma Y", -30, 30, 5), fxp("blur", "Yumuşaklık", 0, 20, 5), fxp("opacity", "Opaklık", 0, 1, 0.6)]) { s, p in
            let m = alphaBlur(s, p["blur"], p.i("dx"), p.i("dy"))
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let c = s.px[i], t = (1 - m[i]) * p["opacity"]; return Fx.argbF(Fx.a(c), Float(Fx.r(c)) * (1 - t), Float(Fx.g(c)) * (1 - t), Float(Fx.b(c)) * (1 - t)) })
        },
        fxd("outer_glow", 8, "Dış parıltı", "Outer Glow", [fxp("radius", "Yarıçap", 1, 40, 10), fxp("opacity", "Opaklık", 0, 1, 0.8), fxpi("hue", "Renk tonu", 0, 360, 50)]) { s, p in
            under(s, alphaBlur(s, p["radius"]), Fx.fromHsl(p["hue"], 1, 0.6), p["opacity"])
        },
        fxd("inner_glow", 8, "İç parıltı", "Inner Glow", [fxp("radius", "Yarıçap", 1, 30, 8), fxp("opacity", "Opaklık", 0, 1, 0.7), fxpi("hue", "Renk tonu", 0, 360, 50)]) { s, p in
            let m = alphaBlur(s, p["radius"]); return lightBlend(s, m.map { (1 - $0) * p["opacity"] * 2 }, Fx.fromHsl(p["hue"], 1, 0.65))
        },
        fxd("bloom", 8, "Işıma (bloom)", "Bloom", [fxpi("threshold", "Eşik", 100, 250, 180), fxp("radius", "Yarıçap", 2, 40, 12), fxp("intensity", "Yoğunluk", 0, 2, 0.8)]) { s, p in
            screenAdd(s, Fx.gauss(bright(s, p.i("threshold")), p["radius"]), p["intensity"])
        },
        fxd("gaussian_glow", 8, "Gauss parıltısı", "Gaussian Glow", [fxp("radius", "Yarıçap", 2, 40, 10), fxp("intensity", "Yoğunluk", 0, 1, 0.5)]) { s, p in
            let bl = Fx.gauss(s, p["radius"]), k = p["intensity"]
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], q = bl.px[i]
                return Fx.argbF(Fx.a(c), 255 * Fx.screen(Float(Fx.r(c)) / 255, Float(Fx.r(q)) / 255 * k), 255 * Fx.screen(Float(Fx.g(c)) / 255, Float(Fx.g(q)) / 255 * k), 255 * Fx.screen(Float(Fx.b(c)) / 255, Float(Fx.b(q)) / 255 * k))
            })
        },
        fxd("light_rays", 8, "Işık hüzmeleri", "Light Rays", [fxp("angle", "Açı", 0, 360, 300), fxp("length", "Uzunluk", 5, 120, 50), fxp("intensity", "Yoğunluk", 0, 2, 0.8)]) { s, p in
            screenAdd(s, FxBlur.motion(bright(s, 170), p["angle"], p["length"], true), p["intensity"])
        },
        fxd("god_rays", 8, "Tanrı ışınları", "God Rays", [fxp("cx", "Işık X", 0, 1, 0.5), fxp("cy", "Işık Y", 0, 1, 0.15), fxp("length", "Uzunluk", 0.05, 0.8, 0.35), fxp("intensity", "Yoğunluk", 0, 2, 0.9)]) { s, p in
            screenAdd(s, FxBlur.zoom(bright(s, 160), p["length"], p["cx"] * Float(s.w), p["cy"] * Float(s.h)), p["intensity"] * 1.5)
        },
        fxd("lens_flare", 8, "Mercek parlaması", "Lens Flare", [fxp("cx", "Işık X", 0, 1, 0.75), fxp("cy", "Işık Y", 0, 1, 0.25), fxp("intensity", "Yoğunluk", 0, 2, 1)]) { s, p in
            let lx = p["cx"] * Float(s.w), ly = p["cy"] * Float(s.h), ox = Float(s.w) - lx, oy = Float(s.h) - ly, sz = Float(min(s.w, s.h))
            let light: [Float] = (0..<s.px.count).map { i in
                let x = Float(i % s.w), y = Float(i / s.w)
                var v = pow(max(0, 1 - Fx.dist(x - lx, y - ly) / (sz * 0.25)), 3) * 1.5
                for k in 1...4 {
                    let t = Float(k) / 5, gx = Fx.mix(lx, ox, t * 1.3), gy = Fx.mix(ly, oy, t * 1.3), rr = sz * (0.02 + 0.03 * Float(k))
                    let d = Fx.dist(x - gx, y - gy); if d < rr { v += 0.25 * (1 - d / rr) }
                }
                return v * p["intensity"]
            }
            return lightBlend(s, light, 0xFFF2D0)
        },
        fxd("vignette", 8, "Vinyet", "Vignette", [fxp("amount", "Miktar", -100, 100, 50), fxp("size", "Boyut", 0.2, 1.5, 0.8)]) { s, p in
            let cx = Float(s.w) / 2, cy = Float(s.h) / 2, m = Fx.dist(cx, cy) * p["size"], k = p["amount"] / 100
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], d = Fx.cl(Fx.dist(Float(i % s.w) - cx, Float(i / s.w) - cy) / m, 0, 1.5), f = d * d * k
                let r = Float(Fx.r(c)), g = Float(Fx.g(c)), b = Float(Fx.b(c))
                return f >= 0 ? Fx.argbF(Fx.a(c), r * (1 - f), g * (1 - f), b * (1 - f)) : Fx.argbF(Fx.a(c), r - f * (255 - r), g - f * (255 - g), b - f * (255 - b))
            })
        },
        fxd("ambient_light", 8, "Ortam ışığı", "Ambient Light", [fxp("amount", "Miktar", 0, 1, 0.3), fxpi("hue", "Renk tonu", 0, 360, 40)]) { s, p in
            blendWith(s, Fx.fromHsl(p["hue"], 0.8, 0.6), p["amount"]) { Fx.softLight($0, $1) }
        },
        fxd("rim_light", 8, "Kenar ışığı", "Rim Light", [fxp("width", "Genişlik", 1, 20, 5), fxp("intensity", "Yoğunluk", 0, 2, 1)]) { s, p in
            let m = alphaBlur(s, p["width"])
            return lightBlend(s, (0..<m.count).map { Fx.a(s.px[$0]) > 0 ? (1 - m[$0]) * 2 * p["intensity"] : 0 }, 0xFFFFFF)
        },
        fxd("highlight", 8, "Vurgular", "Highlight", [fxp("amount", "Miktar", -100, 100, -30)]) { s, p in
            let k = p["amount"] / 100; return Fx.lut(s, Fx.table { v in let t = Fx.cl((Float(v) - 128) / 127, 0, 1); return Float(v) + k * t * t * 120 })
        },
        fxd("shadow_enhance", 8, "Gölge güçlendirme", "Shadow Enhancement", [fxp("amount", "Miktar", -100, 100, 30)]) { s, p in
            let k = p["amount"] / 100; return Fx.lut(s, Fx.table { v in let t = Fx.cl((128 - Float(v)) / 128, 0, 1); return Float(v) + k * t * t * 120 })
        },
        fxd("dodge", 8, "Açma (dodge)", "Dodge", [fxp("amount", "Miktar", 0, 1, 0.3)]) { s, p in
            let k = p["amount"]; return Fx.lut(s, Fx.table { v in min(255, Float(v) / (1 - k * 0.7 * (1 - abs(Float(v) - 128) / 128) + 1e-3)) })
        },
        fxd("burn", 8, "Yakma (burn)", "Burn", [fxp("amount", "Miktar", 0, 1, 0.3)]) { s, p in
            let k = p["amount"]; return Fx.lut(s, Fx.table { v in 255 - min(255, (255 - Float(v)) / (1 - k * 0.7 * (1 - abs(Float(v) - 128) / 128) + 1e-3)) })
        },
        fxd("soft_light", 8, "Yumuşak ışık", "Soft Light", [fxpi("hue", "Renk tonu", 0, 360, 30), fxp("amount", "Miktar", 0, 1, 0.6)]) { s, p in
            blendWith(s, Fx.fromHsl(p["hue"], 0.7, 0.55), p["amount"]) { Fx.softLight($0, $1) }
        },
        fxd("hard_light", 8, "Sert ışık", "Hard Light", [fxpi("hue", "Renk tonu", 0, 360, 200), fxp("amount", "Miktar", 0, 1, 0.5)]) { s, p in
            blendWith(s, Fx.fromHsl(p["hue"], 0.7, 0.55), p["amount"]) { Fx.hardLight($0, $1) }
        },
    ]
}
