package com.karapp.drawguidance.data.fx

import com.karapp.drawguidance.data.fx.Fx.a
import com.karapp.drawguidance.data.fx.Fx.b
import com.karapp.drawguidance.data.fx.Fx.g
import com.karapp.drawguidance.data.fx.Fx.r
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** v64 K5 kategori 2 (bulanıklaştırma). */
internal object FxBlur {
    private const val RADIUS = "Yarıçap"

    /** Yönlü örnek ortalaması: her piksel için [n] örnek konumu [at] (k, x, y → kaynak). */
    private inline fun streak(src: FxImage, n: Int, at: (Int, Float, Float) -> Pair<Float, Float>): FxImage {
        val out = IntArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            var sa = 0f; var sr = 0f; var sg = 0f; var sb = 0f
            for (k in 0 until n) { val (sx, sy) = at(k, x.toFloat(), y.toFloat()); val c = Fx.sample(src, sx, sy); sa += a(c); sr += r(c); sg += g(c); sb += b(c) }
            out[y * src.w + x] = Fx.argbF((sa / n).toInt(), sr / n, sg / n, sb / n)
        }
        return FxImage(src.w, src.h, out)
    }

    fun motion(src: FxImage, angleDeg: Float, dist: Float, oneSided: Boolean): FxImage {
        val n = max(2, min(48, dist.toInt()))
        val dx = cos(Math.toRadians(angleDeg.toDouble())).toFloat(); val dy = -sin(Math.toRadians(angleDeg.toDouble())).toFloat()
        return streak(src, n) { k, x, y -> val t = if (oneSided) k * dist / (n - 1) else (k / (n - 1f) - 0.5f) * dist; (x + dx * t) to (y + dy * t) }
    }

    /** Merkez çevresinde döndürerek (açısal) bulanıklık. */
    fun spin(src: FxImage, degrees: Float, cx: Float, cy: Float): FxImage {
        val n = max(3, min(40, degrees.toInt()))
        val total = Math.toRadians(degrees.toDouble()).toFloat()
        return streak(src, n) { k, x, y ->
            val ang = (k / (n - 1f) - 0.5f) * total; val dx = x - cx; val dy = y - cy
            (cx + dx * cos(ang) - dy * sin(ang)) to (cy + dx * sin(ang) + dy * cos(ang))
        }
    }

    fun zoom(src: FxImage, amount: Float, cx: Float, cy: Float): FxImage {
        val n = 24
        return streak(src, n) { k, x, y -> val s = 1f - amount * k / (n - 1f); (cx + (x - cx) * s) to (cy + (y - cy) * s) }
    }

    /** Disk (mercek) çekirdeği; [boost] parlak noktaları güçlendirir (bokeh); [blades] 0 daire, ≥5 çokgen diyafram. */
    fun disc(src: FxImage, rad: Int, boost: Float = 0f, blades: Int = 0): FxImage {
        if (rad <= 0) return src.copy()
        val offs = ArrayList<Int>()
        for (dy in -rad..rad) for (dx in -rad..rad) {
            val inside = if (blades < 5) dx * dx + dy * dy <= rad * rad else {
                val ang = atan2(dy.toFloat(), dx.toFloat()); val seg = (2 * Math.PI / blades).toFloat()
                val local = ((ang % seg) + seg) % seg - seg / 2f
                sqrt((dx * dx + dy * dy).toFloat()) * cos(local) <= rad * cos(seg / 2f)
            }
            if (inside) { offs += dx; offs += dy }
        }
        val n = offs.size / 2
        val out = IntArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            var sa = 0f; var sr = 0f; var sg = 0f; var sb = 0f; var sw = 0f
            var i = 0
            while (i < offs.size) {
                val c = src[x + offs[i], y + offs[i + 1]]; i += 2
                val w = if (boost > 0f) 1f + boost * (Fx.lum(c) / 255f).let { it * it * it * it } * 8f else 1f
                sa += a(c); sr += r(c) * w; sg += g(c) * w; sb += b(c) * w; sw += w
            }
            out[y * src.w + x] = Fx.argbF((sa / n).toInt(), sr / sw, sg / sw, sb / sw)
        }
        return FxImage(src.w, src.h, out)
    }

    /** İki taraflı süzgeç: uzaklık ve renk farkına göre ağırlık. */
    fun bilateral(src: FxImage, rad: Int, sigmaColor: Float, threshold: Float = Float.MAX_VALUE): FxImage {
        val out = IntArray(src.px.size)
        val sc2 = 2f * sigmaColor * sigmaColor; val ss2 = 2f * max(1f, rad / 1.5f).let { it * it }
        for (y in 0 until src.h) for (x in 0 until src.w) {
            val c0 = src.px[y * src.w + x]; val l0 = Fx.lum(c0)
            var sr = 0f; var sg = 0f; var sb = 0f; var sw = 0f
            for (dy in -rad..rad) for (dx in -rad..rad) {
                val c = src[x + dx, y + dy]; val dl = (Fx.lum(c) - l0).toFloat()
                if (abs(dl) > threshold) continue
                val w = exp(-(dx * dx + dy * dy) / ss2) * exp(-dl * dl / sc2)
                sr += r(c) * w; sg += g(c) * w; sb += b(c) * w; sw += w
            }
            out[y * src.w + x] = Fx.argbF(a(c0), sr / sw, sg / sw, sb / sw)
        }
        return FxImage(src.w, src.h, out)
    }

    /** Konuma göre değişen bulanıklık: [amount] (0..1) iki resim (keskin, bulanık) arasında. */
    private inline fun varying(src: FxImage, radius: Float, amount: (Int, Int) -> Float): FxImage {
        val bl = Fx.gauss(src, radius)
        val out = IntArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            val i = y * src.w + x; val t = amount(x, y).coerceIn(0f, 1f); val p = src.px[i]; val q = bl.px[i]
            out[i] = Fx.argbF(Fx.clampF(Fx.mix(a(p).toFloat(), a(q).toFloat(), t)), Fx.mix(r(p).toFloat(), r(q).toFloat(), t), Fx.mix(g(p).toFloat(), g(q).toFloat(), t), Fx.mix(b(p).toFloat(), b(q).toFloat(), t))
        }
        return FxImage(src.w, src.h, out)
    }

    val defs: List<FxDef> = listOf(
        fx("box_blur", 2, "Kutu bulanıklığı", "Box Blur", pi("radius", RADIUS, 1, 40, 4)) { s, p -> Fx.boxBlur(s, p.i("radius")) },
        fx("gaussian_blur", 2, "Gauss bulanıklığı", "Gaussian Blur", p("radius", RADIUS, 0.5f, 60f, 6f)) { s, p -> Fx.gauss(s, p["radius"]) },
        fx("motion_blur", 2, "Hareket bulanıklığı", "Motion Blur", p("angle", "Açı", 0f, 360f, 0f), p("distance", "Uzaklık", 2f, 80f, 20f)) { s, p -> motion(s, p["angle"], p["distance"], false) },
        fx("radial_blur", 2, "Dairesel bulanıklık", "Radial Blur", p("amount", "Açı", 1f, 60f, 12f)) { s, p -> spin(s, p["amount"], s.w / 2f, s.h / 2f) },
        fx("zoom_blur", 2, "Yakınlaştırma bulanıklığı", "Zoom Blur", p("amount", "Miktar", 0f, 0.6f, 0.15f), p("cx", "Merkez X", 0f, 1f, 0.5f), p("cy", "Merkez Y", 0f, 1f, 0.5f)) { s, p ->
            zoom(s, p["amount"], p["cx"] * s.w, p["cy"] * s.h)
        },
        fx("lens_blur", 2, "Mercek bulanıklığı", "Lens Blur", pi("radius", RADIUS, 1, 20, 5)) { s, p -> disc(s, p.i("radius")) },
        fx("bokeh_blur", 2, "Bokeh bulanıklığı", "Bokeh Blur", pi("radius", RADIUS, 1, 20, 6), p("boost", "Işık", 0f, 3f, 1.5f), pi("blades", "Diyafram", 0, 8, 6)) { s, p ->
            disc(s, p.i("radius"), p["boost"], p.i("blades"))
        },
        fx("surface_blur", 2, "Yüzey bulanıklığı", "Surface Blur", pi("radius", RADIUS, 1, 8, 3), p("threshold", "Eşik", 1f, 100f, 25f)) { s, p ->
            bilateral(s, p.i("radius"), 1000f, p["threshold"])
        },
        fx("bilateral_blur", 2, "İki taraflı bulanıklık", "Bilateral Blur", pi("radius", RADIUS, 1, 8, 3), p("sigma", "Renk farkı", 2f, 100f, 25f)) { s, p -> bilateral(s, p.i("radius"), p["sigma"]) },
        fx("median_blur", 2, "Medyan bulanıklığı", "Median Blur", pi("radius", RADIUS, 1, 8, 2)) { s, p -> Fx.median(s, p.i("radius")) },
        fx("directional_blur", 2, "Yönlü bulanıklık", "Directional Blur", p("angle", "Açı", 0f, 360f, 45f), p("distance", "Uzaklık", 2f, 80f, 25f)) { s, p -> motion(s, p["angle"], p["distance"], true) },
        fx("angular_blur", 2, "Açısal (dönme) bulanıklık", "Angular Blur", p("angle", "Açı", 1f, 90f, 20f), p("cx", "Merkez X", 0f, 1f, 0.5f), p("cy", "Merkez Y", 0f, 1f, 0.5f)) { s, p ->
            spin(s, p["angle"], p["cx"] * s.w, p["cy"] * s.h)
        },
        fx("tilt_shift", 2, "Tilt-shift bulanıklığı", "Tilt-Shift Blur", p("position", "Bant konumu", 0f, 1f, 0.5f), p("band", "Bant genişliği", 0.02f, 0.8f, 0.2f),
            p("angle", "Açı", -90f, 90f, 0f), p("radius", RADIUS, 1f, 40f, 10f)) { s, p ->
            val c = cos(Math.toRadians(p["angle"].toDouble())).toFloat(); val sn = sin(Math.toRadians(p["angle"].toDouble())).toFloat()
            val cx = s.w / 2f; val cy = p["position"] * s.h; val half = p["band"] * s.h / 2f
            varying(s, p["radius"]) { x, y -> val d = abs(-(x - cx) * sn + (y - cy) * c); (d - half) / max(1f, half) }
        },
        fx("depth_of_field", 2, "Alan derinliği bulanıklığı", "Depth of Field Blur", p("focus", "Odak", 0f, 1f, 0.6f), p("range", "Derinlik", 0.05f, 1f, 0.25f), p("radius", RADIUS, 1f, 40f, 12f)) { s, p ->
            val f = p["focus"]; val rg = p["range"]
            varying(s, p["radius"]) { _, y -> (abs(y / max(1f, s.h - 1f) - f) - rg * 0.3f) / rg }
        },
        fx("smart_blur", 2, "Akıllı bulanıklık", "Smart Blur", pi("radius", RADIUS, 1, 8, 3), p("threshold", "Eşik", 1f, 100f, 20f)) { s, p ->
            bilateral(s, p.i("radius"), 30f, p["threshold"])
        },
    )
}
