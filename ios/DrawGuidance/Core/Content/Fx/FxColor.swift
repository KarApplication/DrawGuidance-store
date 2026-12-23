import Foundation

/// v64 K5 kategori 1 (renk ve ton), 3 (keskinleştirme), 4 (gürültü ve doku) — Android `FxColor.kt`.
enum FxColor {
    static let gradientMaps: [[UInt32]] = [
        [0x000000, 0xFFFFFF], [0x1A0B2E, 0xE24A8A, 0xFFD166], [0x0B132B, 0x1C7ED6, 0xC5F6FA],
        [0x2B1B0E, 0xA0522D, 0xF5DEB3], [0x003C3C, 0x00A896, 0xF0F3BD], [0x240046, 0xFF006E, 0xFFBE0B],
    ]

    static func ramp(_ stops: [UInt32], _ t: Float) -> UInt32 {
        let x = Fx.cl(t, 0, 1) * Float(stops.count - 1)
        let i = min(stops.count - 2, Fx.ti(x)), f = x - Float(i)
        let p = stops[i], q = stops[i + 1]
        return Fx.rgb(Fx.clampF(Fx.mix(Float(Fx.r(p)), Float(Fx.r(q)), f)), Fx.clampF(Fx.mix(Float(Fx.g(p)), Float(Fx.g(q)), f)), Fx.clampF(Fx.mix(Float(Fx.b(p)), Float(Fx.b(q)), f)))
    }

    private static func lutLook(_ k: Int, _ r0: Int, _ g0: Int, _ b0: Int) -> UInt32 {
        let r = Float(r0) / 255, g = Float(g0) / 255, b = Float(b0) / 255
        let o: [Float]
        switch k {
        case 0: o = [r * 1.08 + 0.02, g * 1.0 + 0.01, b * 0.85]
        case 1: o = [r * 0.88, g * 0.98 + 0.01, b * 1.1 + 0.03]
        case 2: o = [0.12 + r * 0.8, 0.12 + g * 0.78, 0.15 + b * 0.75]
        case 3: let l = Fx.lumF(r, g, b); o = [Fx.mix(0.05, 1.0, l) + (r - l) * 0.6, Fx.mix(0.35, 0.78, l) + (g - l) * 0.6, Fx.mix(0.45, 0.55, l) + (b - l) * 0.6]
        case 4: let l = Fx.lumF(r, g, b); let c = (l - 0.5) * 1.5 + 0.5; o = [c, c, c]
        default: let l = Fx.lumF(r, g, b); o = [l * 1.07 + 0.05, l * 0.9 + 0.03, l * 0.7]
        }
        return Fx.rgb(Fx.clampF(o[0] * 255), Fx.clampF(o[1] * 255), Fx.clampF(o[2] * 255))
    }

    private static func stats(_ src: FxImage) -> ([Float], [Float]) {
        var mean: [Float] = [0, 0, 0], sd: [Float] = [0, 0, 0], n = 0
        for c in src.px where Fx.a(c) > 0 { mean[0] += Float(Fx.r(c)); mean[1] += Float(Fx.g(c)); mean[2] += Float(Fx.b(c)); n += 1 }
        if n == 0 { return (mean, [1, 1, 1]) }
        for k in 0..<3 { mean[k] /= Float(n) }
        for c in src.px where Fx.a(c) > 0 {
            sd[0] += pow(Float(Fx.r(c)) - mean[0], 2); sd[1] += pow(Float(Fx.g(c)) - mean[1], 2); sd[2] += pow(Float(Fx.b(c)) - mean[2], 2)
        }
        for k in 0..<3 { sd[k] = max(1, (sd[k] / Float(n)).squareRoot()) }
        return (mean, sd)
    }

    private static func range(_ src: FxImage, _ clip: Float, _ ch: (UInt32) -> Int) -> (Int, Int) {
        var hist = [Int](repeating: 0, count: 256), n = 0
        for c in src.px where Fx.a(c) > 0 { hist[ch(c)] += 1; n += 1 }
        if n == 0 { return (0, 255) }
        let cut = Fx.ti(Float(n) * clip / 100)
        var lo = 0, s = 0
        while lo < 255 && s + hist[lo] <= cut { s += hist[lo]; lo += 1 }
        var hi = 255; s = 0
        while hi > 0 && s + hist[hi] <= cut { s += hist[hi]; hi -= 1 }
        return hi <= lo ? (0, 255) : (lo, hi)
    }

    static func stretch(_ src: FxImage, _ clip: Float, _ perChannel: Bool) -> FxImage {
        if perChannel {
            let (rl, rh) = range(src, clip) { Fx.r($0) }, (gl, gh) = range(src, clip) { Fx.g($0) }, (bl, bh) = range(src, clip) { Fx.b($0) }
            return Fx.lut(src, Fx.table { Float($0 - rl) * 255 / Float(rh - rl) }, Fx.table { Float($0 - gl) * 255 / Float(gh - gl) }, Fx.table { Float($0 - bl) * 255 / Float(bh - bl) })
        }
        let (lo, hi) = range(src, clip) { Fx.lum($0) }
        return Fx.lut(src, Fx.table { Float($0 - lo) * 255 / Float(hi - lo) })
    }

    private static func hsl(_ src: FxImage, _ f: (inout (Float, Float, Float)) -> Void) -> FxImage {
        Fx.map(src) { r, g, b in var h = Fx.toHsl(r, g, b); f(&h); return Fx.fromHsl(h.0, Fx.cl(h.1, 0, 1), Fx.cl(h.2, 0, 1)) }
    }

    static func unsharp(_ src: FxImage, _ amount: Float, _ radius: Float, _ threshold: Int = 0) -> FxImage {
        let bl = Fx.gauss(src, radius)
        var out = [UInt32](repeating: 0, count: src.px.count)
        for i in 0..<out.count {
            let c = src.px[i], d = bl.px[i]
            func ch(_ s: UInt32) -> Float { let v = Fx.ch(c, s); let diff = v - Fx.ch(d, s); return abs(diff) < threshold ? Float(v) : Float(v) + amount * Float(diff) }
            out[i] = Fx.argbF(Fx.a(c), ch(16), ch(8), ch(0))
        }
        return FxImage(src.w, src.h, out)
    }

    private static func noise(_ src: FxImage, _ amount: Float, _ mono: Bool, _ seed: Int32, _ gen: (Rng) -> Float) -> FxImage {
        let rng = Rng(seed)
        var out = [UInt32](repeating: 0, count: src.px.count)
        for i in 0..<out.count {
            let c = src.px[i]
            let n0 = gen(rng) * amount
            let nr = n0, ng = mono ? n0 : gen(rng) * amount, nb = mono ? n0 : gen(rng) * amount
            out[i] = Fx.argbF(Fx.a(c), Float(Fx.r(c)) + nr, Float(Fx.g(c)) + ng, Float(Fx.b(c)) + nb)
        }
        return FxImage(src.w, src.h, out)
    }

    static func texture(_ src: FxImage, _ amount: Float, _ tex: (Int, Int) -> Float) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        for y in 0..<src.h { for x in 0..<src.w {
            let i = y * src.w + x, c = src.px[i], t = 1 - amount * (1 - tex(x, y))
            out[i] = Fx.argbF(Fx.a(c), Float(Fx.r(c)) * t, Float(Fx.g(c)) * t, Float(Fx.b(c)) * t)
        } }
        return FxImage(src.w, src.h, out)
    }

    static let defs: [FxDef] = [
        fxd("brightness", 1, "Parlaklık", "Brightness", [fxp("amount", "Miktar", -100, 100, 20)]) { s, p in let d = p["amount"] * 2.55; return Fx.lut(s, Fx.table { Float($0) + d }) },
        fxd("contrast", 1, "Kontrast", "Contrast", [fxp("amount", "Miktar", -100, 100, 25)]) { s, p in
            let k = (100 + p["amount"]) / 100, f = k * k; return Fx.lut(s, Fx.table { (Float($0) - 128) * f + 128 })
        },
        fxd("auto_contrast", 1, "Otomatik kontrast", "Auto Contrast", [fxp("clip", "Kırpma %", 0, 5, 0.5)]) { s, p in stretch(s, p["clip"], false) },
        fxd("exposure", 1, "Pozlama", "Exposure", [fxp("stops", "Durak", -3, 3, 0.7)]) { s, p in let m = pow(2, p["stops"]); return Fx.lut(s, Fx.table { Float($0) * m }) },
        fxd("gamma", 1, "Gama düzeltme", "Gamma Correction", [fxp("gamma", "Gama", 0.2, 5, 1.4)]) { s, p in let g = 1 / p["gamma"]; return Fx.lut(s, Fx.table { 255 * pow(Float($0) / 255, g) }) },
        fxd("levels", 1, "Düzeyler", "Levels", [fxpi("in_black", "Giriş siyahı", 0, 254, 20), fxpi("in_white", "Giriş beyazı", 1, 255, 235), fxp("gamma", "Gama", 0.2, 5, 1),
                                                 fxpi("out_black", "Çıkış siyahı", 0, 255, 0), fxpi("out_white", "Çıkış beyazı", 0, 255, 255)]) { s, p in
            let ib = p["in_black"], iw = max(ib + 1, p["in_white"]), gm = 1 / p["gamma"], ob = p["out_black"], ow = p["out_white"]
            return Fx.lut(s, Fx.table { ob + (ow - ob) * pow(Fx.cl((Float($0) - ib) / (iw - ib), 0, 1), gm) })
        },
        fxd("curves", 1, "Eğriler", "Curves", [fxp("shadows", "Gölgeler", -100, 100, -15), fxp("mids", "Orta tonlar", -100, 100, 0), fxp("highs", "Vurgular", -100, 100, 15)]) { s, p in
            let xs: [Float] = [0, 64, 128, 192, 255], ys: [Float] = [0, 64 + p["shadows"] * 0.6, 128 + p["mids"] * 0.6, 192 + p["highs"] * 0.6, 255]
            return Fx.lut(s, Fx.table { v in let k = min(3, v / 64); let t = (Float(v) - xs[k]) / (xs[k + 1] - xs[k]); let tt = t * t * (3 - 2 * t); return Fx.mix(ys[k], ys[k + 1], (t + tt) / 2) })
        },
        fxd("color_balance", 1, "Renk dengesi", "Color Balance", [fxp("cyan_red", "Camgöbeği–Kırmızı", -100, 100, 15), fxp("magenta_green", "Eflatun–Yeşil", -100, 100, 0),
                                                                fxp("yellow_blue", "Sarı–Mavi", -100, 100, -10), fxpi("range", "Ton aralığı", 0, 2, 1)]) { s, p in
            let rr = p.i("range")
            return Fx.map(s) { r, g, b in
                let l = Float(r * 299 + g * 587 + b * 114) / 255000
                let w: Float = rr == 0 ? Fx.cl(1 - l * 2, 0, 1) : (rr == 2 ? Fx.cl(l * 2 - 1, 0, 1) : 1 - abs(l - 0.5) * 2)
                return Fx.rgb(Fx.clampF(Float(r) + p["cyan_red"] * w * 0.8), Fx.clampF(Float(g) + p["magenta_green"] * w * 0.8), Fx.clampF(Float(b) + p["yellow_blue"] * w * 0.8))
            }
        },
        fxd("hue", 1, "Ton", "Hue", [fxp("shift", "Kaydırma", -180, 180, 30)]) { s, p in hsl(s) { $0.0 += p["shift"] } },
        fxd("saturation", 1, "Doygunluk", "Saturation", [fxp("amount", "Miktar", -100, 100, 30)]) { s, p in let k = 1 + p["amount"] / 100; return hsl(s) { $0.1 *= k } },
        fxd("vibrance", 1, "Canlılık", "Vibrance", [fxp("amount", "Miktar", -100, 100, 40)]) { s, p in let k = p["amount"] / 100; return hsl(s) { $0.1 += k * (1 - $0.1) * max($0.1, 0.15) } },
        fxd("temperature", 1, "Sıcaklık", "Temperature", [fxp("amount", "Miktar", -100, 100, 25)]) { s, p in
            let t = p["amount"] * 0.5; return Fx.lut(s, Fx.table { Float($0) + t }, Fx.table { Float($0) + t * 0.15 }, Fx.table { Float($0) - t })
        },
        fxd("tint", 1, "Renk tonu", "Tint", [fxp("amount", "Miktar", -100, 100, 20)]) { s, p in
            let t = p["amount"] * 0.4; return Fx.lut(s, Fx.table { Float($0) + t * 0.5 }, Fx.table { Float($0) - t }, Fx.table { Float($0) + t * 0.5 })
        },
        fxd("invert", 1, "Renkleri ters çevir", "Invert Colors") { s, _ in Fx.map(s) { r, g, b in Fx.rgb(255 - r, 255 - g, 255 - b) } },
        fxd("grayscale", 1, "Gri tonlama", "Grayscale") { s, _ in Fx.map(s) { r, g, b in let l = (r * 299 + g * 587 + b * 114 + 500) / 1000; return Fx.rgb(l, l, l) } },
        fxd("desaturate", 1, "Rengi sök", "Desaturate", [fxpi("method", "Yöntem", 0, 2, 0)]) { s, p in
            let m = p.i("method")
            return Fx.map(s) { r, g, b in let l = m == 1 ? (r + g + b) / 3 : (m == 2 ? (max(r, max(g, b)) + min(r, min(g, b))) / 2 : (r * 2126 + g * 7152 + b * 722) / 10000); return Fx.rgb(l, l, l) }
        },
        fxd("threshold", 1, "Eşik", "Threshold", [fxpi("level", "Düzey", 0, 255, 128)]) { s, p in let t = p.i("level"); return Fx.map(s) { r, g, b in (r * 299 + g * 587 + b * 114) / 1000 >= t ? 0xFFFFFF : 0 } },
        fxd("posterize", 1, "Posterleştir", "Posterize", [fxpi("levels", "Düzey sayısı", 2, 16, 5)]) { s, p in
            let n = Float(p.i("levels") - 1); return Fx.lut(s, Fx.table { Float(Fx.round(Float($0) / 255 * n)) * 255 / n })
        },
        fxd("colorize", 1, "Renklendir", "Colorize", [fxp("hue", "Ton", 0, 360, 30), fxp("saturation", "Doygunluk", 0, 100, 50), fxp("lightness", "Açıklık", -100, 100, 0)]) { s, p in
            Fx.map(s) { r, g, b in let l = Float(r * 299 + g * 587 + b * 114) / 255000; return Fx.fromHsl(p["hue"], p["saturation"] / 100, Fx.cl(l + p["lightness"] / 200, 0, 1)) }
        },
        fxd("gradient_map", 1, "Gradyan haritası", "Gradient Map", [fxpi("preset", "Gradyan", 0, 5, 1)]) { s, p in
            let st = gradientMaps[Fx.cli(p.i("preset"), 0, gradientMaps.count - 1)]; return Fx.map(s) { r, g, b in ramp(st, Float(r * 299 + g * 587 + b * 114) / 255000) }
        },
        fxd("lut", 1, "Renk arama tablosu (LUT)", "Color Lookup (LUT)", [fxpi("look", "Görünüm", 0, 5, 3), fxp("amount", "Miktar", 0, 100, 100)]) { s, p in
            let k = p.i("look"); return Fx.blend(s, Fx.map(s) { r, g, b in lutLook(k, r, g, b) }, p["amount"] / 100)
        },
        fxd("selective_color", 1, "Seçici renk", "Selective Color", [fxpi("range", "Renk aralığı", 0, 5, 0), fxp("cyan", "Camgöbeği", -100, 100, -20),
                                                                      fxp("magenta", "Eflatun", -100, 100, 0), fxp("yellow", "Sarı", -100, 100, 10), fxp("black", "Siyah", -100, 100, 0)]) { s, p in
            let center = Float(p.i("range")) * 60
            return Fx.map(s) { r, g, b in
                let h = Fx.toHsl(r, g, b); let d = abs(((h.0 - center + 540).truncatingRemainder(dividingBy: 360)) - 180)
                let w = Fx.cl(1 - d / 45, 0, 1) * h.1
                let k = p["black"] / 100 * w
                return Fx.rgb(Fx.clampF((Float(r) - p["cyan"] * 2.55 * w) * (1 - k)), Fx.clampF((Float(g) - p["magenta"] * 2.55 * w) * (1 - k)), Fx.clampF((Float(b) - p["yellow"] * 2.55 * w) * (1 - k)))
            }
        },
        fxd("channel_mixer", 1, "Kanal karıştırıcı", "Channel Mixer", [
            fxp("rr", "Kırmızı ← K", -200, 200, 100), fxp("rg", "Kırmızı ← Y", -200, 200, 0), fxp("rb", "Kırmızı ← M", -200, 200, 0),
            fxp("gr", "Yeşil ← K", -200, 200, 0), fxp("gg", "Yeşil ← Y", -200, 200, 100), fxp("gb", "Yeşil ← M", -200, 200, 0),
            fxp("br", "Mavi ← K", -200, 200, 0), fxp("bg", "Mavi ← Y", -200, 200, 30), fxp("bb", "Mavi ← M", -200, 200, 70)]) { s, p in
            Fx.map(s) { r, g, b in
                let rf = Float(r), gf = Float(g), bf = Float(b)
                return Fx.rgb(Fx.clampF((rf * p["rr"] + gf * p["rg"] + bf * p["rb"]) / 100), Fx.clampF((rf * p["gr"] + gf * p["gg"] + bf * p["gb"]) / 100), Fx.clampF((rf * p["br"] + gf * p["bg"] + bf * p["bb"]) / 100))
            }
        },
        fxd("color_transfer", 1, "Renk aktarımı", "Color Transfer", [fxpi("target", "Hedef", 0, 4, 0), fxp("amount", "Miktar", 0, 100, 80)]) { s, p in
            let targets: [[Float]] = [[200, 120, 90, 55, 45, 50], [60, 130, 170, 40, 45, 50], [70, 120, 60, 40, 45, 35], [40, 45, 90, 30, 30, 45], [170, 110, 50, 50, 40, 35]]
            let t = targets[Fx.cli(p.i("target"), 0, 4)]
            let (m, sd) = stats(s)
            return Fx.blend(s, Fx.map(s) { r, g, b in
                Fx.rgb(Fx.clampF((Float(r) - m[0]) / sd[0] * t[3] + t[0]), Fx.clampF((Float(g) - m[1]) / sd[1] * t[4] + t[1]), Fx.clampF((Float(b) - m[2]) / sd[2] * t[5] + t[2]))
            }, p["amount"] / 100)
        },
        fxd("color_to_alpha", 1, "Rengi saydamlığa çevir", "Color to Alpha", [fxpi("red", "Kırmızı", 0, 255, 255), fxpi("green", "Yeşil", 0, 255, 255), fxpi("blue", "Mavi", 0, 255, 255),
                                                                              fxp("tolerance", "Tolerans", 0, 100, 30)]) { s, p in
            let tr = p.i("red"), tg = p.i("green"), tb = p.i("blue"), tol = max(1, p["tolerance"] * 4.41)
            return FxImage(s.w, s.h, s.px.map { c in
                let d = Float((Fx.r(c) - tr) * (Fx.r(c) - tr) + (Fx.g(c) - tg) * (Fx.g(c) - tg) + (Fx.b(c) - tb) * (Fx.b(c) - tb)).squareRoot()
                let al = Fx.cl(d / tol, 0, 1)
                return (UInt32(Fx.clampF(Float(Fx.a(c)) * al)) << 24) | (c & 0xFFFFFF)
            })
        },

        // 3 Keskinleştirme ve detay
        fxd("sharpen", 3, "Keskinleştir", "Sharpen", [fxp("amount", "Miktar", 0, 200, 60)]) { s, p in
            let k = p["amount"] / 100; return Fx.conv3(s, [0, -k, 0, -k, 1 + 4 * k, -k, 0, -k, 0])
        },
        fxd("unsharp_mask", 3, "Keskinlik maskesi", "Unsharp Mask", [fxp("amount", "Miktar", 0, 300, 120), fxp("radius", "Yarıçap", 0.5, 20, 2), fxpi("threshold", "Eşik", 0, 50, 2)]) { s, p in
            unsharp(s, p["amount"] / 100, p["radius"], p.i("threshold"))
        },
        fxd("high_pass", 3, "Yüksek geçiren", "High Pass", [fxp("radius", "Yarıçap", 0.5, 30, 4)]) { s, p in
            let bl = Fx.gauss(s, p["radius"])
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let c = s.px[i], d = bl.px[i]; return Fx.argb(Fx.a(c), Fx.r(c) - Fx.r(d) + 128, Fx.g(c) - Fx.g(d) + 128, Fx.b(c) - Fx.b(d) + 128) })
        },
        fxd("clarity", 3, "Netlik", "Clarity", [fxp("amount", "Miktar", -100, 100, 40)]) { s, p in unsharp(s, p["amount"] / 150, max(8, Float(s.w) / 60)) },
        fxd("texture_enhance", 3, "Doku güçlendirme", "Texture Enhancement", [fxp("amount", "Miktar", 0, 200, 80)]) { s, p in unsharp(s, p["amount"] / 100, 2.5, 1) },
        fxd("detail_enhance", 3, "Detay güçlendirme", "Detail Enhancement", [fxp("amount", "Miktar", 0, 200, 70)]) { s, p in unsharp(unsharp(s, p["amount"] / 200, 1), p["amount"] / 300, 4) },
        fxd("edge_enhance", 3, "Kenar güçlendirme", "Edge Enhancement", [fxp("amount", "Miktar", 0, 200, 80)]) { s, p in
            let k = p["amount"] / 100; return Fx.conv3(s, [-k, -k, -k, -k, 1 + 8 * k, -k, -k, -k, -k])
        },
        fxd("local_contrast", 3, "Yerel kontrast", "Local Contrast", [fxp("amount", "Miktar", 0, 100, 40), fxp("radius", "Yarıçap", 2, 60, 15)]) { s, p in unsharp(s, p["amount"] / 100, p["radius"]) },
        fxd("high_frequency", 3, "Yüksek frekans güçlendirme", "High Frequency Enhancement", [fxp("amount", "Miktar", 0, 200, 100), fxp("radius", "Yarıçap", 0.5, 8, 1.5)]) { s, p in
            unsharp(s, p["amount"] / 100, p["radius"])
        },
        fxd("mean_removal", 3, "Ortalama çıkarma", "Mean Removal") { s, _ in Fx.conv3(s, [-1, -1, -1, -1, 9, -1, -1, -1, -1]) },

        // 4 Gürültü ve doku
        fxd("add_noise", 4, "Gürültü ekle", "Add Noise", [fxp("amount", "Miktar", 0, 100, 20), fxpi("mono", "Tek renk", 0, 1, 0)]) { s, p in noise(s, p["amount"] * 1.28, p.i("mono") == 1, 11) { $0.signed() } },
        fxd("gaussian_noise", 4, "Gauss gürültüsü", "Gaussian Noise", [fxp("sigma", "Sapma", 0, 60, 15), fxpi("mono", "Tek renk", 0, 1, 0)]) { s, p in noise(s, p["sigma"], p.i("mono") == 1, 12) { $0.gauss() } },
        fxd("uniform_noise", 4, "Düzgün gürültü", "Uniform Noise", [fxp("amount", "Miktar", 0, 100, 25)]) { s, p in noise(s, p["amount"] * 1.28, false, 13) { $0.signed() } },
        fxd("salt_pepper", 4, "Tuz-biber gürültüsü", "Salt and Pepper Noise", [fxp("density", "Yoğunluk %", 0, 30, 4)]) { s, p in
            let rng = Rng(14), d = p["density"] / 100
            return FxImage(s.w, s.h, s.px.map { c in let u = rng.unit(); return u < d / 2 ? c & Fx.alphaMask : (u < d ? c | 0xFFFFFF : c) })
        },
        fxd("film_grain", 4, "Film greni", "Film Grain", [fxp("amount", "Miktar", 0, 100, 30), fxp("size", "Tane boyu", 1, 6, 1.5)]) { s, p in
            let sz = p["size"], amt = p["amount"] * 0.9
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = i % s.w, y = i / s.w, n = (Fx.valueNoise(Float(x) / sz, Float(y) / sz, 21) - 0.5) * amt, c = s.px[i]
                return Fx.argbF(Fx.a(c), Float(Fx.r(c)) + n, Float(Fx.g(c)) + n, Float(Fx.b(c)) + n)
            })
        },
        fxd("paper_texture", 4, "Kâğıt dokusu", "Paper Texture", [fxp("amount", "Miktar", 0, 100, 35), fxp("scale", "Ölçek", 1, 20, 4)]) { s, p in
            let sc = p["scale"]; return texture(s, p["amount"] / 100) { x, y in 0.6 + 0.4 * Fx.fbm(Float(x) / sc, Float(y) / sc, 31) }
        },
        fxd("canvas_texture", 4, "Tuval dokusu", "Canvas Texture", [fxp("amount", "Miktar", 0, 100, 35), fxp("scale", "Ölçek", 2, 20, 5)]) { s, p in
            let sc = p["scale"]
            return texture(s, p["amount"] / 100) { x, y in
                let wx = sin(Float(x) / sc * .pi), wy = sin(Float(y) / sc * .pi)
                return 0.65 + 0.35 * (abs(wx) * 0.5 + abs(wy) * 0.5) * (0.8 + 0.2 * Fx.valueNoise(Float(x) / 3, Float(y) / 3, 32))
            }
        },
        fxd("watercolor_paper", 4, "Suluboya kâğıdı dokusu", "Watercolor Paper Texture", [fxp("amount", "Miktar", 0, 100, 40), fxp("scale", "Ölçek", 2, 30, 8)]) { s, p in
            let sc = p["scale"]
            return texture(s, p["amount"] / 100) { x, y in 0.5 + 0.5 * Fx.fbm(Float(x) / sc, Float(y) / sc, 33, 5) * (0.85 + 0.15 * Fx.valueNoise(Float(x) / 1.5, Float(y) / 1.5, 34)) }
        },
        fxd("noise_reduction", 4, "Gürültü azaltma", "Noise Reduction", [fxp("strength", "Güç", 0, 100, 50)]) { s, p in FxBlur.bilateral(s, 2, 10 + p["strength"] * 0.6) },
        fxd("gaussian_nr", 4, "Gauss gürültü azaltma", "Gaussian Noise Reduction", [fxp("radius", "Yarıçap", 0.5, 10, 1.5)]) { s, p in Fx.gauss(s, p["radius"]) },
        fxd("median_denoise", 4, "Medyan gürültü giderme", "Median Denoise", [fxpi("radius", "Yarıçap", 1, 5, 1)]) { s, p in Fx.median(s, p.i("radius")) },
        fxd("wavelet_denoise", 4, "Dalgacık gürültü giderme", "Wavelet Denoise", [fxp("threshold", "Eşik", 0, 40, 8)]) { s, p in
            let t = p["threshold"], l1 = Fx.boxBlur(s, 1), l2 = Fx.boxBlur(l1, 2)
            func soft(_ v: Float) -> Float { abs(v) <= t ? 0 : v - (v > 0 ? 1 : -1) * t }
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let c = s.px[i], a1 = l1.px[i], a2 = l2.px[i]
                func ch(_ sh: UInt32) -> Float { let v0 = Float(Fx.ch(c, sh)), v1 = Float(Fx.ch(a1, sh)), v2 = Float(Fx.ch(a2, sh)); return v2 + soft(v1 - v2) + soft(v0 - v1) }
                return Fx.argbF(Fx.a(c), ch(16), ch(8), ch(0))
            })
        },
        fxd("dust_scratches", 4, "Toz ve çizikler", "Dust and Scratches", [fxpi("radius", "Yarıçap", 1, 5, 2), fxpi("threshold", "Eşik", 0, 128, 30)]) { s, p in
            let m = Fx.median(s, p.i("radius")), t = p.i("threshold")
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in abs(Fx.lum(s.px[i]) - Fx.lum(m.px[i])) > t ? m.px[i] : s.px[i] })
        },
    ]
}
