import Foundation

/// v64 K6 kategori 7 (deformasyon ve geometrik), K7 kategori 9 (kabartma ve yüzey) — Android `FxGeo.kt`.
enum FxGeo {
    private static func radial(_ src: FxImage, _ radiusFrac: Float, _ f: @escaping (Float, Float) -> (Float, Float)) -> FxImage {
        let cx = Float(src.w) / 2, cy = Float(src.h) / 2, rr = max(1, min(cx, cy) * radiusFrac)
        return Fx.remap(src) { x, y in
            let dx = x - cx, dy = y - cy, d = (dx * dx + dy * dy).squareRoot()
            if d >= rr { return (x, y) }
            let (nd, na) = f(d / rr, atan2(dy, dx))
            return (cx + cos(na) * nd * rr, cy + sin(na) * nd * rr)
        }
    }

    static func shade(_ src: FxImage, _ height: [Float], _ depth: Float, _ angle: Float, _ elevation: Float, _ shine: Float, _ spec: Float, _ diffuseMix: Float) -> FxImage {
        let lx = cos(Fx.rad(angle)) * cos(Fx.rad(elevation)), ly = -sin(Fx.rad(angle)) * cos(Fx.rad(elevation)), lz = sin(Fx.rad(elevation))
        let hx = lx, hy = ly, hz = lz + 1, hl = (hx * hx + hy * hy + hz * hz).squareRoot()
        return FxImage(src.w, src.h, (0..<src.px.count).map { i in
            let x = i % src.w, y = i / src.w
            func H(_ xx: Int, _ yy: Int) -> Float { height[Fx.cli(yy, 0, src.h - 1) * src.w + Fx.cli(xx, 0, src.w - 1)] }
            let nx = -(H(x + 1, y) - H(x - 1, y)) * depth / 255, ny = -(H(x, y + 1) - H(x, y - 1)) * depth / 255
            let nl = (nx * nx + ny * ny + 1).squareRoot()
            let dot = Fx.cl((nx * lx + ny * ly + lz) / nl, 0, 1)
            let sp = pow(Fx.cl((nx * hx + ny * hy + hz) / (nl * hl), 0, 1), shine) * spec
            let c = src.px[i], dif = Fx.mix(1, dot * 1.25, diffuseMix)
            return Fx.argbF(Fx.a(c), Float(Fx.r(c)) * dif + 255 * sp, Float(Fx.g(c)) * dif + 255 * sp, Float(Fx.b(c)) * dif + 255 * sp)
        })
    }

    static func bevel(_ src: FxImage, _ width: Int, _ angle: Float, _ depth: Float) -> FxImage {
        let al = FxImage(src.w, src.h, src.px.map { Fx.gray(255, Fx.a($0)) })
        let h0 = Fx.gauss(al, Float(width))
        let opaque = src.px.allSatisfy { Fx.a($0) == 255 }
        let lumSrc = opaque ? Fx.gauss(src, Float(width) / 2) : nil
        let height: [Float] = (0..<src.px.count).map { lumSrc != nil ? Float(Fx.lum(lumSrc!.px[$0])) : Float(Fx.r(h0.px[$0])) }
        return shade(src, height, depth * 6, angle, 40, 20, 0.3, 1)
    }

    static let defs: [FxDef] = geoDefs + surfaceDefs

    private static let geoDefs: [FxDef] = [
        fxd("wave", 7, "Dalga", "Wave", [fxp("amplitude", "Genlik", 0, 50, 10), fxp("wavelength", "Dalga boyu", 5, 300, 60), fxpi("direction", "Yön", 0, 1, 0)]) { s, p in
            let am = p["amplitude"], wl = p["wavelength"], h = p.i("direction") == 0
            return Fx.remap(s) { x, y in h ? (x, y + am * sin(2 * .pi * x / wl)) : (x + am * sin(2 * .pi * y / wl), y) }
        },
        fxd("ripple", 7, "Dalgacık", "Ripple", [fxp("amplitude", "Genlik", 0, 30, 6), fxp("wavelength", "Dalga boyu", 4, 120, 24)]) { s, p in
            let cx = Float(s.w) / 2, cy = Float(s.h) / 2, am = p["amplitude"], wl = p["wavelength"]
            return Fx.remap(s) { x, y in let dx = x - cx, dy = y - cy, d = max(1e-3, (dx * dx + dy * dy).squareRoot()), o = am * sin(2 * .pi * d / wl); return (x + dx / d * o, y + dy / d * o) }
        },
        fxd("twirl", 7, "Burgu", "Twirl", [fxp("angle", "Açı", -720, 720, 180), fxp("radius", "Yarıçap", 0.1, 1, 0.8)]) { s, p in
            let ang = Fx.rad(p["angle"]); return radial(s, p["radius"]) { t, a0 in (t, a0 + ang * (1 - t)) }
        },
        fxd("swirl", 7, "Girdap", "Swirl", [fxp("strength", "Güç", -10, 10, 3), fxp("radius", "Yarıçap", 0.1, 1, 0.9)]) { s, p in
            let k = p["strength"]; return radial(s, p["radius"]) { t, a0 in (t, a0 + k * (1 - t) * (1 - t)) }
        },
        fxd("pinch", 7, "Sıkıştır", "Pinch", [fxp("amount", "Miktar", 0, 1, 0.5), fxp("radius", "Yarıçap", 0.1, 1, 0.8)]) { s, p in
            let k = p["amount"]; return radial(s, p["radius"]) { t, a0 in (pow(t, 1 - k * 0.7), a0) }
        },
        fxd("bulge", 7, "Şişir", "Bulge", [fxp("amount", "Miktar", 0, 1, 0.5), fxp("radius", "Yarıçap", 0.1, 1, 0.8)]) { s, p in
            let k = p["amount"]; return radial(s, p["radius"]) { t, a0 in (pow(t, 1 + k * 1.5), a0) }
        },
        fxd("spherize", 7, "Küreselleştir", "Spherize", [fxp("amount", "Miktar", -1, 1, 0.7)]) { s, p in
            let k = p["amount"]; return radial(s, 1) { t, a0 in let sph = asin(Fx.cl(t, 0, 1)) / (.pi / 2); return (Fx.mix(t, sph, k), a0) }
        },
        fxd("distort", 7, "Bozma", "Distort", [fxp("amount", "Miktar", 0, 40, 12), fxp("scale", "Ölçek", 10, 200, 60)]) { s, p in
            let am = p["amount"], sc = p["scale"]
            return Fx.remap(s) { x, y in (x + (Fx.fbm(x / sc, y / sc, 51) - 0.5) * 2 * am, y + (Fx.fbm(x / sc, y / sc, 52) - 0.5) * 2 * am) }
        },
        fxd("displacement_map", 7, "Yer değiştirme haritası", "Displacement Map", [fxp("amount", "Miktar", 0, 40, 10)]) { s, p in
            let l = Fx.luma(Fx.gauss(s, 2)), am = p["amount"] / 255
            return Fx.remap(s) { x, y in let v = l[Fx.ti(y) * s.w + Fx.ti(x)] - 128; return (x + v * am, y + v * am) }
        },
        fxd("perspective", 7, "Perspektif dönüşüm", "Perspective Transform", [fxp("tilt_x", "Yatay eğim", -0.8, 0.8, 0.3), fxp("tilt_y", "Dikey eğim", -0.8, 0.8, 0)]) { s, p in
            let tx = p["tilt_x"], ty = p["tilt_y"], cx = Float(s.w) / 2, cy = Float(s.h) / 2
            return Fx.remap(s) { x, y in let u = (x - cx) / cx, v = (y - cy) / cy, z = 1 + tx * v + ty * u; return (cx + u / z * cx, cy + v / z * cy) }
        },
        fxd("lens_distortion", 7, "Mercek bozulması", "Lens Distortion", [fxp("k", "Fıçı / yastık", -0.5, 0.5, 0.2)]) { s, p in
            let k = p["k"], cx = Float(s.w) / 2, cy = Float(s.h) / 2, m = (cx * cx + cy * cy).squareRoot()
            return Fx.remap(s) { x, y in let dx = (x - cx) / m, dy = (y - cy) / m, f = 1 + k * (dx * dx + dy * dy); return (cx + dx * f * m, cy + dy * f * m) }
        },
        fxd("fisheye", 7, "Balık gözü", "Fisheye", [fxp("strength", "Güç", 0, 1, 0.6)]) { s, p in
            let k = p["strength"]; return radial(s, 1) { t, a0 in (Fx.mix(t, t * t, k), a0) }
        },
        fxd("polar", 7, "Kutupsal koordinatlar", "Polar Coordinates", [fxpi("mode", "Yön", 0, 1, 0)]) { s, p in
            let cx = Float(s.w) / 2, cy = Float(s.h) / 2, rmax = min(cx, cy)
            if p.i("mode") == 0 {
                return Fx.remap(s) { x, y in let dx = x - cx, dy = y - cy, ang = (atan2(dy, dx) + .pi) / (2 * .pi); return (ang * Float(s.w - 1), (dx * dx + dy * dy).squareRoot() / rmax * Float(s.h - 1)) }
            }
            return Fx.remap(s) { x, y in let ang = x / Float(s.w - 1) * 2 * .pi - .pi, rr = y / Float(s.h - 1) * rmax; return (cx + cos(ang) * rr, cy + sin(ang) * rr) }
        },
        fxd("kaleidoscope", 7, "Kaleydoskop", "Kaleidoscope", [fxpi("segments", "Dilim", 2, 16, 6), fxp("angle", "Açı", 0, 360, 0)]) { s, p in
            let n = Float(p.i("segments")), seg = 2 * Float.pi / n, off = Fx.rad(p["angle"]), cx = Float(s.w) / 2, cy = Float(s.h) / 2
            return Fx.remap(s) { x, y in
                let dx = x - cx, dy = y - cy, d = (dx * dx + dy * dy).squareRoot()
                var an = ((atan2(dy, dx) - off).truncatingRemainder(dividingBy: seg) + seg).truncatingRemainder(dividingBy: seg)
                if an > seg / 2 { an = seg - an }
                return (cx + cos(an + off) * d, cy + sin(an + off) * d)
            }
        },
        fxd("mirror", 7, "Ayna", "Mirror", [fxpi("mode", "Yön", 0, 3, 0)]) { s, p in
            let m = p.i("mode"), w1 = Float(s.w - 1), h1 = Float(s.h - 1)
            return Fx.remap(s) { x, y in
                switch m { case 0: return (min(x, w1 - x), y); case 1: return (max(x, w1 - x), y); case 2: return (x, min(y, h1 - y)); default: return (x, max(y, h1 - y)) }
            }
        },
        fxd("tile", 7, "Döşe", "Tile", [fxpi("count", "Adet", 2, 8, 3)]) { s, p in
            let n = Float(p.i("count")); return Fx.remap(s) { x, y in ((x * n).truncatingRemainder(dividingBy: Float(s.w)), (y * n).truncatingRemainder(dividingBy: Float(s.h))) }
        },
        fxd("seamless_tile", 7, "Dikişsiz döşeme", "Seamless Tile", [fxp("overlap", "Örtüşme", 0.05, 0.5, 0.2)]) { s, p in
            let sh = Fx.remap(s) { x, y in ((x + Float(s.w) / 2).truncatingRemainder(dividingBy: Float(s.w)), (y + Float(s.h) / 2).truncatingRemainder(dividingBy: Float(s.h))) }
            let ov = p["overlap"]
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in
                let x = i % s.w, y = i / s.w
                let ex = Float(min(x, s.w - 1 - x)) / (Float(s.w) * ov), ey = Float(min(y, s.h - 1 - y)) / (Float(s.h) * ov), t = Fx.cl(min(ex, ey), 0, 1)
                let c = s.px[i], q = sh.px[i]
                return Fx.argbF(Fx.clampF(Fx.mix(Float(Fx.a(q)), Float(Fx.a(c)), t)), Fx.mix(Float(Fx.r(q)), Float(Fx.r(c)), t), Fx.mix(Float(Fx.g(q)), Float(Fx.g(c)), t), Fx.mix(Float(Fx.b(q)), Float(Fx.b(c)), t))
            })
        },
        fxd("offset", 7, "Kaydır (sarmalı)", "Offset", [fxp("dx", "Yatay %", -100, 100, 50), fxp("dy", "Dikey %", -100, 100, 0)]) { s, p in
            let ox = Fx.round(p["dx"] / 100 * Float(s.w)), oy = Fx.round(p["dy"] / 100 * Float(s.h))
            func fm(_ a: Int, _ m: Int) -> Int { ((a % m) + m) % m }
            return FxImage(s.w, s.h, (0..<s.px.count).map { i in let x = i % s.w, y = i / s.w; return s.px[fm(y - oy, s.h) * s.w + fm(x - ox, s.w)] })
        },
        fxd("shear", 7, "Eğ", "Shear", [fxp("x", "Yatay", -1, 1, 0.3), fxp("y", "Dikey", -1, 1, 0)]) { s, p in
            let kx = p["x"], ky = p["y"], cx = Float(s.w) / 2, cy = Float(s.h) / 2
            return Fx.remap(s) { x, y in (x - kx * (y - cy), y - ky * (x - cx)) }
        },
    ]

    private static let surfaceDefs: [FxDef] = [
        fxd("bump_map", 9, "Tümsek haritası", "Bump Map", [fxp("depth", "Derinlik", 0.5, 10, 3), fxp("angle", "Işık açısı", 0, 360, 135)]) { s, p in
            shade(s, Fx.luma(Fx.gauss(s, 1)), p["depth"], p["angle"], 45, 1, 0, 1)
        },
        fxd("normal_map", 9, "Normal haritası", "Normal Map", [fxp("strength", "Güç", 0.5, 10, 2)]) { s, p in
            let l = Fx.luma(Fx.gauss(s, 1)), k = p["strength"]
            func H(_ x: Int, _ y: Int) -> Float { l[Fx.cli(y, 0, s.h - 1) * s.w + Fx.cli(x, 0, s.w - 1)] }
            return FxImage(s.w, s.h, (0..<l.count).map { i in
                let x = i % s.w, y = i / s.w
                let nx = -(H(x + 1, y) - H(x - 1, y)) * k / 255, ny = -(H(x, y + 1) - H(x, y - 1)) * k / 255, nl = (nx * nx + ny * ny + 1).squareRoot()
                return Fx.argbF(Fx.a(s.px[i]), (nx / nl * 0.5 + 0.5) * 255, (-ny / nl * 0.5 + 0.5) * 255, (1 / nl * 0.5 + 0.5) * 255)
            })
        },
        fxd("height_map", 9, "Yükseklik haritası", "Height Map", [fxp("smooth", "Yumuşatma", 0, 10, 2)]) { s, p in
            let l = Fx.luma(Fx.gauss(s, p["smooth"])); return FxImage(s.w, s.h, (0..<l.count).map { Fx.gray(Fx.a(s.px[$0]), Fx.clampF(l[$0])) })
        },
        fxd("phong_bump", 9, "Phong tümsek haritası", "Phong Bumpmap", [fxp("depth", "Derinlik", 0.5, 10, 3), fxp("angle", "Işık açısı", 0, 360, 135), fxp("shine", "Parlaklık", 2, 80, 20)]) { s, p in
            shade(s, Fx.luma(Fx.gauss(s, 1)), p["depth"], p["angle"], 40, p["shine"], 0.5, 1)
        },
        fxd("metallic", 9, "Metal efekti", "Metallic Effect", [fxp("depth", "Derinlik", 0.5, 8, 3)]) { s, p in
            let gr = Fx.map(s) { r, g, b in let l = (r * 299 + g * 587 + b * 114) / 1000; let v = Fx.clamp(80 + l * 2 / 3); return Fx.rgb(v, v, Fx.clamp(v + 10)) }
            return shade(gr, Fx.luma(Fx.gauss(s, 1.5)), p["depth"], 135, 35, 30, 0.7, 1)
        },
        fxd("chrome", 9, "Krom efekti", "Chrome Effect", [fxp("bands", "Bant", 1, 6, 2.5)]) { s, p in
            let l = Fx.luma(Fx.gauss(s, 2)), k = p["bands"]
            return FxImage(s.w, s.h, (0..<l.count).map { i in let v = 128 + 127 * sin(l[i] / 255 * .pi * k); return Fx.argbF(Fx.a(s.px[i]), v, v, min(255, v + 12)) })
        },
        fxd("glass", 9, "Cam efekti", "Glass Effect", [fxp("amount", "Miktar", 0, 20, 6), fxp("scale", "Ölçek", 4, 60, 16)]) { s, p in
            let am = p["amount"], sc = p["scale"]
            let ref = Fx.remap(s) { x, y in let nx = Fx.valueNoise(x / sc, y / sc, 61) - 0.5, ny = Fx.valueNoise(x / sc, y / sc, 62) - 0.5; return (x + nx * 2 * am, y + ny * 2 * am) }
            return Fx.map(ref) { r, g, b in Fx.rgb(Fx.clamp(r + 12), Fx.clamp(g + 14), Fx.clamp(b + 18)) }
        },
        fxd("plastic", 9, "Plastik efekti", "Plastic Effect", [fxp("smooth", "Yumuşaklık", 1, 10, 4)]) { s, p in
            shade(FxBlur.bilateral(s, 2, 30), Fx.luma(Fx.gauss(s, p["smooth"])), 4, 135, 45, 40, 0.9, 0.6)
        },
        fxd("bevel_emboss", 9, "Eğim ve kabartma", "Bevel and Emboss", [fxpi("width", "Genişlik", 1, 20, 6), fxp("depth", "Derinlik", 0.5, 5, 2), fxp("angle", "Işık açısı", 0, 360, 135)]) { s, p in
            bevel(s, p.i("width"), p["angle"], p["depth"])
        },
        fxd("surface_relief", 9, "Yüzey rölyefi", "Surface Relief", [fxp("depth", "Derinlik", 0.2, 4, 1.5), fxp("amount", "Miktar", 0, 1, 0.6)]) { s, p in
            Fx.blend(s, FxArt.emboss(s, 135, p["depth"], true), p["amount"])
        },
    ]
}
