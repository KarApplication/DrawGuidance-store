import Foundation

/// v64 K5 kategori 2 (bulanıklaştırma) — Android `FxBlur.kt`.
enum FxBlur {
    private static func streak(_ src: FxImage, _ n: Int, _ at: (Int, Float, Float) -> (Float, Float)) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        let nf = Float(n)
        for y in 0..<src.h { for x in 0..<src.w {
            var sa: Float = 0, sr: Float = 0, sg: Float = 0, sb: Float = 0
            for k in 0..<n { let (sx, sy) = at(k, Float(x), Float(y)); let c = Fx.sample(src, sx, sy); sa += Float(Fx.a(c)); sr += Float(Fx.r(c)); sg += Float(Fx.g(c)); sb += Float(Fx.b(c)) }
            out[y * src.w + x] = Fx.argbF(Fx.ti(sa / nf), sr / nf, sg / nf, sb / nf)
        } }
        return FxImage(src.w, src.h, out)
    }

    static func motion(_ src: FxImage, _ angleDeg: Float, _ dist: Float, _ oneSided: Bool) -> FxImage {
        let n = max(2, min(48, Fx.ti(dist)))
        let dx = cos(Fx.rad(angleDeg)), dy = -sin(Fx.rad(angleDeg))
        return streak(src, n) { k, x, y in
            let t = oneSided ? Float(k) * dist / Float(n - 1) : (Float(k) / Float(n - 1) - 0.5) * dist
            return (x + dx * t, y + dy * t)
        }
    }

    static func spin(_ src: FxImage, _ degrees: Float, _ cx: Float, _ cy: Float) -> FxImage {
        let n = max(3, min(40, Fx.ti(degrees)))
        let total = Fx.rad(degrees)
        return streak(src, n) { k, x, y in
            let ang = (Float(k) / Float(n - 1) - 0.5) * total, dx = x - cx, dy = y - cy
            return (cx + dx * cos(ang) - dy * sin(ang), cy + dx * sin(ang) + dy * cos(ang))
        }
    }

    static func zoom(_ src: FxImage, _ amount: Float, _ cx: Float, _ cy: Float) -> FxImage {
        let n = 24
        return streak(src, n) { k, x, y in let s = 1 - amount * Float(k) / Float(n - 1); return (cx + (x - cx) * s, cy + (y - cy) * s) }
    }

    static func disc(_ src: FxImage, _ rad: Int, boost: Float = 0, blades: Int = 0) -> FxImage {
        if rad <= 0 { return src.copy() }
        var offs: [Int] = []
        for dy in -rad...rad { for dx in -rad...rad {
            let inside: Bool
            if blades < 5 { inside = dx * dx + dy * dy <= rad * rad } else {
                let ang = atan2(Float(dy), Float(dx)), seg = 2 * Float.pi / Float(blades)
                let local = (ang.truncatingRemainder(dividingBy: seg) + seg).truncatingRemainder(dividingBy: seg) - seg / 2
                inside = Float(dx * dx + dy * dy).squareRoot() * cos(local) <= Float(rad) * cos(seg / 2)
            }
            if inside { offs.append(dx); offs.append(dy) }
        } }
        let n = Float(offs.count / 2)
        var out = [UInt32](repeating: 0, count: src.px.count)
        for y in 0..<src.h { for x in 0..<src.w {
            var sa: Float = 0, sr: Float = 0, sg: Float = 0, sb: Float = 0, sw: Float = 0
            var i = 0
            while i < offs.count {
                let c = src[x + offs[i], y + offs[i + 1]]; i += 2
                let l = Float(Fx.lum(c)) / 255
                let w: Float = boost > 0 ? 1 + boost * (l * l * l * l) * 8 : 1
                sa += Float(Fx.a(c)); sr += Float(Fx.r(c)) * w; sg += Float(Fx.g(c)) * w; sb += Float(Fx.b(c)) * w; sw += w
            }
            out[y * src.w + x] = Fx.argbF(Fx.ti(sa / n), sr / sw, sg / sw, sb / sw)
        } }
        return FxImage(src.w, src.h, out)
    }

    static func bilateral(_ src: FxImage, _ rad: Int, _ sigmaColor: Float, threshold: Float = .greatestFiniteMagnitude) -> FxImage {
        var out = [UInt32](repeating: 0, count: src.px.count)
        let sc2 = 2 * sigmaColor * sigmaColor, s1 = max(1, Float(rad) / 1.5), ss2 = 2 * s1 * s1
        for y in 0..<src.h { for x in 0..<src.w {
            let c0 = src.px[y * src.w + x], l0 = Fx.lum(c0)
            var sr: Float = 0, sg: Float = 0, sb: Float = 0, sw: Float = 0
            for dy in -rad...rad { for dx in -rad...rad {
                let c = src[x + dx, y + dy], dl = Float(Fx.lum(c) - l0)
                if abs(dl) > threshold { continue }
                let w = exp(-Float(dx * dx + dy * dy) / ss2) * exp(-dl * dl / sc2)
                sr += Float(Fx.r(c)) * w; sg += Float(Fx.g(c)) * w; sb += Float(Fx.b(c)) * w; sw += w
            } }
            out[y * src.w + x] = Fx.argbF(Fx.a(c0), sr / sw, sg / sw, sb / sw)
        } }
        return FxImage(src.w, src.h, out)
    }

    private static func varying(_ src: FxImage, _ radius: Float, _ amount: (Int, Int) -> Float) -> FxImage {
        let bl = Fx.gauss(src, radius)
        var out = [UInt32](repeating: 0, count: src.px.count)
        for y in 0..<src.h { for x in 0..<src.w {
            let i = y * src.w + x, t = Fx.cl(amount(x, y), 0, 1), p = src.px[i], q = bl.px[i]
            out[i] = Fx.argbF(Fx.clampF(Fx.mix(Float(Fx.a(p)), Float(Fx.a(q)), t)), Fx.mix(Float(Fx.r(p)), Float(Fx.r(q)), t), Fx.mix(Float(Fx.g(p)), Float(Fx.g(q)), t), Fx.mix(Float(Fx.b(p)), Float(Fx.b(q)), t))
        } }
        return FxImage(src.w, src.h, out)
    }

    static let defs: [FxDef] = [
        fxd("box_blur", 2, "Kutu bulanıklığı", "Box Blur", [fxpi("radius", "Yarıçap", 1, 40, 4)]) { s, p in Fx.boxBlur(s, p.i("radius")) },
        fxd("gaussian_blur", 2, "Gauss bulanıklığı", "Gaussian Blur", [fxp("radius", "Yarıçap", 0.5, 60, 6)]) { s, p in Fx.gauss(s, p["radius"]) },
        fxd("motion_blur", 2, "Hareket bulanıklığı", "Motion Blur", [fxp("angle", "Açı", 0, 360, 0), fxp("distance", "Uzaklık", 2, 80, 20)]) { s, p in motion(s, p["angle"], p["distance"], false) },
        fxd("radial_blur", 2, "Dairesel bulanıklık", "Radial Blur", [fxp("amount", "Açı", 1, 60, 12)]) { s, p in spin(s, p["amount"], Float(s.w) / 2, Float(s.h) / 2) },
        fxd("zoom_blur", 2, "Yakınlaştırma bulanıklığı", "Zoom Blur", [fxp("amount", "Miktar", 0, 0.6, 0.15), fxp("cx", "Merkez X", 0, 1, 0.5), fxp("cy", "Merkez Y", 0, 1, 0.5)]) { s, p in
            zoom(s, p["amount"], p["cx"] * Float(s.w), p["cy"] * Float(s.h))
        },
        fxd("lens_blur", 2, "Mercek bulanıklığı", "Lens Blur", [fxpi("radius", "Yarıçap", 1, 20, 5)]) { s, p in disc(s, p.i("radius")) },
        fxd("bokeh_blur", 2, "Bokeh bulanıklığı", "Bokeh Blur", [fxpi("radius", "Yarıçap", 1, 20, 6), fxp("boost", "Işık", 0, 3, 1.5), fxpi("blades", "Diyafram", 0, 8, 6)]) { s, p in
            disc(s, p.i("radius"), boost: p["boost"], blades: p.i("blades"))
        },
        fxd("surface_blur", 2, "Yüzey bulanıklığı", "Surface Blur", [fxpi("radius", "Yarıçap", 1, 8, 3), fxp("threshold", "Eşik", 1, 100, 25)]) { s, p in bilateral(s, p.i("radius"), 1000, threshold: p["threshold"]) },
        fxd("bilateral_blur", 2, "İki taraflı bulanıklık", "Bilateral Blur", [fxpi("radius", "Yarıçap", 1, 8, 3), fxp("sigma", "Renk farkı", 2, 100, 25)]) { s, p in bilateral(s, p.i("radius"), p["sigma"]) },
        fxd("median_blur", 2, "Medyan bulanıklığı", "Median Blur", [fxpi("radius", "Yarıçap", 1, 8, 2)]) { s, p in Fx.median(s, p.i("radius")) },
        fxd("directional_blur", 2, "Yönlü bulanıklık", "Directional Blur", [fxp("angle", "Açı", 0, 360, 45), fxp("distance", "Uzaklık", 2, 80, 25)]) { s, p in motion(s, p["angle"], p["distance"], true) },
        fxd("angular_blur", 2, "Açısal (dönme) bulanıklık", "Angular Blur", [fxp("angle", "Açı", 1, 90, 20), fxp("cx", "Merkez X", 0, 1, 0.5), fxp("cy", "Merkez Y", 0, 1, 0.5)]) { s, p in
            spin(s, p["angle"], p["cx"] * Float(s.w), p["cy"] * Float(s.h))
        },
        fxd("tilt_shift", 2, "Tilt-shift bulanıklığı", "Tilt-Shift Blur", [fxp("position", "Bant konumu", 0, 1, 0.5), fxp("band", "Bant genişliği", 0.02, 0.8, 0.2),
                                                                          fxp("angle", "Açı", -90, 90, 0), fxp("radius", "Yarıçap", 1, 40, 10)]) { s, p in
            let c = cos(Fx.rad(p["angle"])), sn = sin(Fx.rad(p["angle"]))
            let cx = Float(s.w) / 2, cy = p["position"] * Float(s.h), half = p["band"] * Float(s.h) / 2
            return varying(s, p["radius"]) { x, y in let d = abs(-(Float(x) - cx) * sn + (Float(y) - cy) * c); return (d - half) / max(1, half) }
        },
        fxd("depth_of_field", 2, "Alan derinliği bulanıklığı", "Depth of Field Blur", [fxp("focus", "Odak", 0, 1, 0.6), fxp("range", "Derinlik", 0.05, 1, 0.25), fxp("radius", "Yarıçap", 1, 40, 12)]) { s, p in
            let f = p["focus"], rg = p["range"]
            return varying(s, p["radius"]) { _, y in (abs(Float(y) / max(1, Float(s.h) - 1) - f) - rg * 0.3) / rg }
        },
        fxd("smart_blur", 2, "Akıllı bulanıklık", "Smart Blur", [fxpi("radius", "Yarıçap", 1, 8, 3), fxp("threshold", "Eşik", 1, 100, 20)]) { s, p in bilateral(s, p.i("radius"), 30, threshold: p["threshold"]) },
    ]
}
