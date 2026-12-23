package com.karapp.drawguidance.data.fx

import com.karapp.drawguidance.data.fx.Fx.a
import com.karapp.drawguidance.data.fx.Fx.b
import com.karapp.drawguidance.data.fx.Fx.g
import com.karapp.drawguidance.data.fx.Fx.r
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** v64 K6 kategori 7 (deformasyon ve geometrik), K7 kategori 9 (kabartma ve yüzey). */
internal object FxGeo {
    private const val AMOUNT = "Miktar"
    private const val RADIUS = "Yarıçap"

    private fun rad(d: Float) = Math.toRadians(d.toDouble()).toFloat()

    /** Merkeze göre kutupsal bozma: [f] (uzaklık oranı 0..1, açı) → (yeni oran, yeni açı). */
    private inline fun radial(src: FxImage, radiusFrac: Float, f: (Float, Float) -> Pair<Float, Float>): FxImage {
        val cx = src.w / 2f; val cy = src.h / 2f; val rr = max(1f, min(cx, cy) * radiusFrac)
        return Fx.remap(src) { x, y ->
            val dx = x - cx; val dy = y - cy; val d = sqrt(dx * dx + dy * dy)
            if (d >= rr) x to y else { val (nd, na) = f(d / rr, atan2(dy, dx)); (cx + cos(na) * nd * rr) to (cy + sin(na) * nd * rr) }
        }
    }

    /** Yükseklik haritasından yüzey normali ve ışıklandırma (Phong). [height] 0..255. */
    fun shade(src: FxImage, height: FloatArray, depth: Float, angle: Float, elevation: Float, shine: Float, spec: Float, diffuseMix: Float): FxImage {
        val lx = cos(rad(angle)) * cos(rad(elevation)); val ly = -sin(rad(angle)) * cos(rad(elevation)); val lz = sin(rad(elevation))
        return FxImage(src.w, src.h, IntArray(src.px.size) { i ->
            val x = i % src.w; val y = i / src.w
            fun H(xx: Int, yy: Int) = height[yy.coerceIn(0, src.h - 1) * src.w + xx.coerceIn(0, src.w - 1)]
            val nx = -(H(x + 1, y) - H(x - 1, y)) * depth / 255f; val ny = -(H(x, y + 1) - H(x, y - 1)) * depth / 255f
            val nl = sqrt(nx * nx + ny * ny + 1f)
            val dot = ((nx * lx + ny * ly + lz) / nl).coerceIn(0f, 1f)
            // Yansıma (gözlemci +z): h = l + v
            val hx = lx; val hy = ly; val hz = lz + 1f; val hl = sqrt(hx * hx + hy * hy + hz * hz)
            val sp = ((nx * hx + ny * hy + hz) / (nl * hl)).coerceIn(0f, 1f).pow(shine) * spec
            val c = src.px[i]; val dif = Fx.mix(1f, dot * 1.25f, diffuseMix)
            Fx.argbF(a(c), r(c) * dif + 255f * sp, g(c) * dif + 255f * sp, b(c) * dif + 255f * sp)
        })
    }

    /** Alfa kenarından içe doğru eğim (ışıklı/gölgeli kenar bandı). */
    fun bevel(src: FxImage, width: Int, angle: Float, depth: Float): FxImage {
        val al = FxImage(src.w, src.h, IntArray(src.px.size) { Fx.gray(255, a(src.px[it])) })
        val h0 = Fx.gauss(al, width.toFloat())
        // Saydamlık yoksa parlaklığı yükseklik say
        val opaque = src.px.all { a(it) == 255 }
        val lumSrc = if (opaque) Fx.gauss(src, width / 2f) else null
        val height = FloatArray(src.px.size) { if (lumSrc != null) Fx.lum(lumSrc.px[it]).toFloat() else r(h0.px[it]).toFloat() }
        return shade(src, height, depth * 6f, angle, 40f, 20f, 0.3f, 1f)
    }

    val defs: List<FxDef> = listOf(
        // ------------------------------------------------ 7 Deformasyon ve geometrik
        fx("wave", 7, "Dalga", "Wave", p("amplitude", "Genlik", 0f, 50f, 10f), p("wavelength", "Dalga boyu", 5f, 300f, 60f), pi("direction", "Yön", 0, 1, 0)) { s, p ->
            val am = p["amplitude"]; val wl = p["wavelength"]; val h = p.i("direction") == 0
            Fx.remap(s) { x, y -> if (h) x to y + am * sin(2 * Math.PI.toFloat() * x / wl) else x + am * sin(2 * Math.PI.toFloat() * y / wl) to y }
        },
        fx("ripple", 7, "Dalgacık", "Ripple", p("amplitude", "Genlik", 0f, 30f, 6f), p("wavelength", "Dalga boyu", 4f, 120f, 24f)) { s, p ->
            val cx = s.w / 2f; val cy = s.h / 2f; val am = p["amplitude"]; val wl = p["wavelength"]
            Fx.remap(s) { x, y -> val dx = x - cx; val dy = y - cy; val d = max(1e-3f, sqrt(dx * dx + dy * dy)); val o = am * sin(2 * Math.PI.toFloat() * d / wl); (x + dx / d * o) to (y + dy / d * o) }
        },
        fx("twirl", 7, "Burgu", "Twirl", p("angle", "Açı", -720f, 720f, 180f), p("radius", RADIUS, 0.1f, 1f, 0.8f)) { s, p ->
            val ang = rad(p["angle"]); radial(s, p["radius"]) { t, a0 -> t to a0 + ang * (1f - t) }
        },
        fx("swirl", 7, "Girdap", "Swirl", p("strength", "Güç", -10f, 10f, 3f), p("radius", RADIUS, 0.1f, 1f, 0.9f)) { s, p ->
            val k = p["strength"]; radial(s, p["radius"]) { t, a0 -> t to a0 + k * (1f - t) * (1f - t) }
        },
        fx("pinch", 7, "Sıkıştır", "Pinch", p("amount", AMOUNT, 0f, 1f, 0.5f), p("radius", RADIUS, 0.1f, 1f, 0.8f)) { s, p ->
            val k = p["amount"]; radial(s, p["radius"]) { t, a0 -> t.pow(1f - k * 0.7f) to a0 }
        },
        fx("bulge", 7, "Şişir", "Bulge", p("amount", AMOUNT, 0f, 1f, 0.5f), p("radius", RADIUS, 0.1f, 1f, 0.8f)) { s, p ->
            val k = p["amount"]; radial(s, p["radius"]) { t, a0 -> t.pow(1f + k * 1.5f) to a0 }
        },
        fx("spherize", 7, "Küreselleştir", "Spherize", p("amount", AMOUNT, -1f, 1f, 0.7f)) { s, p ->
            val k = p["amount"]; radial(s, 1f) { t, a0 -> val sph = kotlin.math.asin(t.coerceIn(0f, 1f)) / (Math.PI.toFloat() / 2f); Fx.mix(t, sph, k) to a0 }
        },
        fx("distort", 7, "Bozma", "Distort", p("amount", AMOUNT, 0f, 40f, 12f), p("scale", "Ölçek", 10f, 200f, 60f)) { s, p ->
            val am = p["amount"]; val sc = p["scale"]
            Fx.remap(s) { x, y -> (x + (Fx.fbm(x / sc, y / sc, 51) - 0.5f) * 2f * am) to (y + (Fx.fbm(x / sc, y / sc, 52) - 0.5f) * 2f * am) }
        },
        fx("displacement_map", 7, "Yer değiştirme haritası", "Displacement Map", p("amount", AMOUNT, 0f, 40f, 10f)) { s, p ->
            // Harita: resmin kendi parlaklığı (yükseklik); eğime göre kaydırma
            val l = Fx.luma(Fx.gauss(s, 2f)); val am = p["amount"] / 255f
            Fx.remap(s) { x, y -> val i = y.toInt() * s.w + x.toInt(); val v = l[i] - 128f; (x + v * am) to (y + v * am) }
        },
        fx("perspective", 7, "Perspektif dönüşüm", "Perspective Transform", p("tilt_x", "Yatay eğim", -0.8f, 0.8f, 0.3f), p("tilt_y", "Dikey eğim", -0.8f, 0.8f, 0f)) { s, p ->
            val tx = p["tilt_x"]; val ty = p["tilt_y"]; val cx = s.w / 2f; val cy = s.h / 2f
            Fx.remap(s) { x, y -> val u = (x - cx) / cx; val v = (y - cy) / cy; val z = 1f + tx * v + ty * u
                (cx + u / z * cx) to (cy + v / z * cy) }
        },
        fx("lens_distortion", 7, "Mercek bozulması", "Lens Distortion", p("k", "Fıçı / yastık", -0.5f, 0.5f, 0.2f)) { s, p ->
            val k = p["k"]; val cx = s.w / 2f; val cy = s.h / 2f; val m = sqrt(cx * cx + cy * cy)
            Fx.remap(s) { x, y -> val dx = (x - cx) / m; val dy = (y - cy) / m; val r2 = dx * dx + dy * dy; val f = 1f + k * r2; (cx + dx * f * m) to (cy + dy * f * m) }
        },
        fx("fisheye", 7, "Balık gözü", "Fisheye", p("strength", "Güç", 0f, 1f, 0.6f)) { s, p ->
            val k = p["strength"]; radial(s, 1f) { t, a0 -> Fx.mix(t, t * t, k) to a0 }
        },
        fx("polar", 7, "Kutupsal koordinatlar", "Polar Coordinates", pi("mode", "Yön", 0, 1, 0)) { s, p ->
            val cx = s.w / 2f; val cy = s.h / 2f; val rmax = min(cx, cy)
            if (p.i("mode") == 0) Fx.remap(s) { x, y -> val dx = x - cx; val dy = y - cy; val ang = (atan2(dy, dx) + Math.PI.toFloat()) / (2 * Math.PI.toFloat()); (ang * (s.w - 1)) to (sqrt(dx * dx + dy * dy) / rmax * (s.h - 1)) }
            else Fx.remap(s) { x, y -> val ang = x / (s.w - 1) * 2 * Math.PI.toFloat() - Math.PI.toFloat(); val rr = y / (s.h - 1) * rmax; (cx + cos(ang) * rr) to (cy + sin(ang) * rr) }
        },
        fx("kaleidoscope", 7, "Kaleydoskop", "Kaleidoscope", pi("segments", "Dilim", 2, 16, 6), p("angle", "Açı", 0f, 360f, 0f)) { s, p ->
            val n = p.i("segments"); val seg = 2 * Math.PI.toFloat() / n; val off = rad(p["angle"]); val cx = s.w / 2f; val cy = s.h / 2f
            Fx.remap(s) { x, y -> val dx = x - cx; val dy = y - cy; val d = sqrt(dx * dx + dy * dy)
                var an = ((atan2(dy, dx) - off) % seg + seg) % seg; if (an > seg / 2f) an = seg - an
                (cx + cos(an + off) * d) to (cy + sin(an + off) * d) }
        },
        fx("mirror", 7, "Ayna", "Mirror", pi("mode", "Yön", 0, 3, 0)) { s, p ->
            val m = p.i("mode")
            Fx.remap(s) { x, y -> when (m) { 0 -> min(x, s.w - 1f - x) to y; 1 -> max(x, s.w - 1f - x) to y; 2 -> x to min(y, s.h - 1f - y); else -> x to max(y, s.h - 1f - y) } }
        },
        fx("tile", 7, "Döşe", "Tile", pi("count", "Adet", 2, 8, 3)) { s, p ->
            val n = p.i("count"); Fx.remap(s) { x, y -> ((x * n) % s.w) to ((y * n) % s.h) }
        },
        fx("seamless_tile", 7, "Dikişsiz döşeme", "Seamless Tile", p("overlap", "Örtüşme", 0.05f, 0.5f, 0.2f)) { s, p ->
            // Yarım kaydırılmış kopyayla kenarlara doğru karışım: sağ-sol, üst-alt kenar birleşir
            val sh = Fx.remap(s) { x, y -> ((x + s.w / 2f) % s.w) to ((y + s.h / 2f) % s.h) }; val ov = p["overlap"]
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w
                val ex = min(x, s.w - 1 - x) / (s.w * ov); val ey = min(y, s.h - 1 - y) / (s.h * ov); val t = min(ex, ey).coerceIn(0f, 1f)
                val c = s.px[i]; val q = sh.px[i]
                Fx.argbF(Fx.clampF(Fx.mix(a(q).toFloat(), a(c).toFloat(), t)), Fx.mix(r(q).toFloat(), r(c).toFloat(), t), Fx.mix(g(q).toFloat(), g(c).toFloat(), t), Fx.mix(b(q).toFloat(), b(c).toFloat(), t)) })
        },
        fx("offset", 7, "Kaydır (sarmalı)", "Offset", p("dx", "Yatay %", -100f, 100f, 50f), p("dy", "Dikey %", -100f, 100f, 0f)) { s, p ->
            val ox = p["dx"] / 100f * s.w; val oy = p["dy"] / 100f * s.h
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w
                val sx = Math.floorMod(x - Math.round(ox), s.w); val sy = Math.floorMod(y - Math.round(oy), s.h); s.px[sy * s.w + sx] })
        },
        fx("shear", 7, "Eğ", "Shear", p("x", "Yatay", -1f, 1f, 0.3f), p("y", "Dikey", -1f, 1f, 0f)) { s, p ->
            val kx = p["x"]; val ky = p["y"]; val cx = s.w / 2f; val cy = s.h / 2f
            Fx.remap(s) { x, y -> (x - kx * (y - cy)) to (y - ky * (x - cx)) }
        },

        // ------------------------------------------------ 9 Kabartma ve yüzey (Kabartma 6. kategoride tanımlı, burada da görünür)
        fx("bump_map", 9, "Tümsek haritası", "Bump Map", p("depth", "Derinlik", 0.5f, 10f, 3f), p("angle", "Işık açısı", 0f, 360f, 135f)) { s, p ->
            shade(s, Fx.luma(Fx.gauss(s, 1f)), p["depth"], p["angle"], 45f, 1f, 0f, 1f)
        },
        fx("normal_map", 9, "Normal haritası", "Normal Map", p("strength", "Güç", 0.5f, 10f, 2f)) { s, p ->
            val l = Fx.luma(Fx.gauss(s, 1f)); val k = p["strength"]
            FxImage(s.w, s.h, IntArray(l.size) { i -> val x = i % s.w; val y = i / s.w
                fun H(xx: Int, yy: Int) = l[yy.coerceIn(0, s.h - 1) * s.w + xx.coerceIn(0, s.w - 1)]
                val nx = -(H(x + 1, y) - H(x - 1, y)) * k / 255f; val ny = -(H(x, y + 1) - H(x, y - 1)) * k / 255f; val nl = sqrt(nx * nx + ny * ny + 1f)
                Fx.argbF(a(s.px[i]), (nx / nl * 0.5f + 0.5f) * 255f, (-ny / nl * 0.5f + 0.5f) * 255f, (1f / nl * 0.5f + 0.5f) * 255f) })
        },
        fx("height_map", 9, "Yükseklik haritası", "Height Map", p("smooth", "Yumuşatma", 0f, 10f, 2f)) { s, p ->
            val l = Fx.luma(Fx.gauss(s, p["smooth"])); FxImage(s.w, s.h, IntArray(l.size) { Fx.gray(a(s.px[it]), Fx.clampF(l[it])) })
        },
        fx("phong_bump", 9, "Phong tümsek haritası", "Phong Bumpmap", p("depth", "Derinlik", 0.5f, 10f, 3f), p("angle", "Işık açısı", 0f, 360f, 135f), p("shine", "Parlaklık", 2f, 80f, 20f)) { s, p ->
            shade(s, Fx.luma(Fx.gauss(s, 1f)), p["depth"], p["angle"], 40f, p["shine"], 0.5f, 1f)
        },
        fx("metallic", 9, "Metal efekti", "Metallic Effect", p("depth", "Derinlik", 0.5f, 8f, 3f)) { s, p ->
            val gr = Fx.map(s) { r, g, b -> val l = (r * 299 + g * 587 + b * 114) / 1000; val v = Fx.clamp(80 + l * 2 / 3); (v shl 16) or (v shl 8) or Fx.clamp(v + 10) }
            shade(gr, Fx.luma(Fx.gauss(s, 1.5f)), p["depth"], 135f, 35f, 30f, 0.7f, 1f)
        },
        fx("chrome", 9, "Krom efekti", "Chrome Effect", p("bands", "Bant", 1f, 6f, 2.5f)) { s, p ->
            val l = Fx.luma(Fx.gauss(s, 2f)); val k = p["bands"]
            FxImage(s.w, s.h, IntArray(l.size) { i -> val v = 128f + 127f * sin(l[i] / 255f * Math.PI.toFloat() * k); Fx.argbF(a(s.px[i]), v, v, min(255f, v + 12f)) })
        },
        fx("glass", 9, "Cam efekti", "Glass Effect", p("amount", AMOUNT, 0f, 20f, 6f), p("scale", "Ölçek", 4f, 60f, 16f)) { s, p ->
            val am = p["amount"]; val sc = p["scale"]
            val ref = Fx.remap(s) { x, y -> val nx = Fx.valueNoise(x / sc, y / sc, 61) - 0.5f; val ny = Fx.valueNoise(x / sc, y / sc, 62) - 0.5f; (x + nx * 2f * am) to (y + ny * 2f * am) }
            Fx.map(ref) { r, g, b -> (Fx.clamp(r + 12) shl 16) or (Fx.clamp(g + 14) shl 8) or Fx.clamp(b + 18) }
        },
        fx("plastic", 9, "Plastik efekti", "Plastic Effect", p("smooth", "Yumuşaklık", 1f, 10f, 4f)) { s, p ->
            val sm = FxBlur.bilateral(s, 2, 30f); shade(sm, Fx.luma(Fx.gauss(s, p["smooth"])), 4f, 135f, 45f, 40f, 0.9f, 0.6f)
        },
        fx("bevel_emboss", 9, "Eğim ve kabartma", "Bevel and Emboss", pi("width", "Genişlik", 1, 20, 6), p("depth", "Derinlik", 0.5f, 5f, 2f), p("angle", "Işık açısı", 0f, 360f, 135f)) { s, p ->
            bevel(s, p.i("width"), p["angle"], p["depth"])
        },
        fx("surface_relief", 9, "Yüzey rölyefi", "Surface Relief", p("depth", "Derinlik", 0.2f, 4f, 1.5f), p("amount", AMOUNT, 0f, 1f, 0.6f)) { s, p ->
            Fx.blend(s, FxArt.emboss(s, 135f, p["depth"], true), p["amount"])
        },
    )

    @Suppress("unused") private fun fl(x: Float) = floor(x)
    @Suppress("unused") private fun ab(x: Float) = abs(x)
}
