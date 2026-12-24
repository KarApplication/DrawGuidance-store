package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Audience
import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.LibCategory
import com.karapp.drawguidance.content.vector.INK_COLOR
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** Uzay: Güneş sistemi, Dünya ve Ay olayları, gökcisimleri ve uzay araçları. */
internal object Space {

    val category: LibCategory by lazy {
        LibCategory(
            id = "sci_space",
            title = "Uzay",
            audience = Audience.NOTES,
            section = "Fen",
            shapes = listOf(
                SolarSystemModel.shape, ringedPlanet, sunLayers, earthLayers, globe, DayNightModel.shape,
                SeasonsModel.shape, MoonPhasesModel.shape, SolarEclipseModel.shape, LunarEclipseModel.shape,
                CometModel.shape, GalaxyModel.shape, bigDipper, RocketModel.shape, SpaceSatelliteModel.shape, telescope,
            ),
        )
    }

    private const val EARTH = "#42A5F5"
    private const val LAND = "#66BB6A"

    /** Dairenin [y1]..[y2] arasındaki yatay şeridi (gezegen bantları). */
    private fun circleBand(cx: Float, cy: Float, r: Float, y1: Float, y2: Float, n: Int = 16): List<P> {
        val left = ArrayList<P>(); val right = ArrayList<P>()
        for (i in 0..n) {
            val y = y1 + (y2 - y1) * i / n
            val w = sqrt((r * r - (y - cy) * (y - cy)).coerceAtLeast(0f))
            left += P(cx - w, y); right += P(cx + w, y)
        }
        return left + right.reversed()
    }

    // ------------------------------------------------------------------ Güneş sistemi

    private val ringedPlanet = sci(
        "sci.space.ringed_planet", "Halkalı gezegen (Satürn)", 1.6f, 1f,
        tags = listOf("Satürn", "halka", "gezegen", "Güneş sistemi"),
    ) { _ ->
        val cx = 0.8f; val cy = 0.5f; val r = 0.28f; val tilt = -16f
        fun halfBand(front: Boolean) {
            val s = if (front) 0f else 180f
            group(rotate = tilt, px = cx, py = cy) {
                path(closed = true) {
                    arcTo(cx, cy, 0.7f, 0.17f, s, 180f)
                    arcTo(cx, cy, 0.42f, 0.1f, s + 180f, -180f)
                }.fill("#D8C08E").width(1.1f)
                arc(cx, cy, 0.58f, 0.14f, s, 180f).stroke("#9C7F45").width(1.4f)
                arc(cx, cy, 0.5f, 0.12f, s, 180f).stroke("#E9D7AE").width(1.2f)
            }
        }
        halfBand(front = false)
        circle(cx, cy, r).fill("#E6C27A").width(1.3f)
        group(rotate = tilt, px = cx, py = cy) {
            for ((y1, y2, c) in listOf(
                Triple(-0.85f, -0.6f, "#D4A95F"), Triple(-0.35f, -0.18f, "#D4A95F"), Triple(0.1f, 0.3f, "#F0D59A"), Triple(0.55f, 0.8f, "#D4A95F"),
            )) points(circleBand(cx, cy, r, cy + y1 * r, cy + y2 * r), closed = true).fill(c).noStroke()
        }
        circle(cx, cy, r).width(1.3f)
        halfBand(front = true)
    }

    private val sunLayers = sci(
        "sci.space.sun_layers", "Güneş'in katmanları", 1f, 1f, Fit.SQUARE,
        tags = listOf("Güneş", "çekirdek", "ışınım bölgesi", "konveksiyon", "fotosfer", "güneş lekesi", "yıldız"),
    ) { _ ->
        val c = 0.5f; val r = 0.4f
        // püskürme (kenardan yükselen yay)
        path(closed = true) {
            val a0 = onCircle(c, c, r * 0.97f, 128f); moveTo(a0.x, a0.y)
            val o1 = onCircle(c, c, r + 0.2f, 132f); val o2 = onCircle(c, c, r + 0.2f, 168f); val b0 = onCircle(c, c, r * 0.97f, 172f)
            cubicTo(o1.x, o1.y, o2.x, o2.y, b0.x, b0.y)
            val b1 = onCircle(c, c, r * 0.97f, 162f); lineTo(b1.x, b1.y)
            val i2 = onCircle(c, c, r + 0.1f, 160f); val i1 = onCircle(c, c, r + 0.1f, 140f); val a1 = onCircle(c, c, r * 0.97f, 138f)
            cubicTo(i2.x, i2.y, i1.x, i1.y, a1.x, a1.y)
        }.fill("#FF7043").width(0.8f)
        circle(c, c, r).fill("#FFB300").width(1.3f)
        // yüzey granülleri ve lekeler
        val rng = java.util.Random(8)
        repeat(40) {
            val a = rng.nextFloat() * 270f + 90f
            val d = sqrt(rng.nextFloat()) * r * 0.92f
            val p = onCircle(c, c, d, a)
            circle(p.x, p.y, 0.012f).stroke("#F57F17").width(0.4f).alpha(0.5f)
        }
        for ((x, y, rr) in listOf(Triple(0.3f, 0.62f, 0.028f), Triple(0.36f, 0.7f, 0.018f), Triple(0.62f, 0.76f, 0.022f))) {
            circle(x, y, rr * 1.6f).fill("#E65100").noStroke().alpha(0.6f)
            circle(x, y, rr).fill("#4E342E").noStroke()
        }
        // kesit (sağ üst çeyrek)
        arc(c, c, r, r, -90f, 90f, pie = true).fill("#FF8F00").width(1f)
        arc(c, c, r * 0.72f, r * 0.72f, -90f, 90f, pie = true).fill("#FFCC80").width(0.9f)
        arc(c, c, r * 0.28f, r * 0.28f, -90f, 90f, pie = true).fill("#FFF59D").width(0.9f)
        // konveksiyon döngüleri
        for (k in 0..4) {
            val a = -80f + k * 17.5f
            val p = onCircle(c, c, r * 0.86f, a)
            arc(p.x, p.y, 0.035f, 0.035f, a - 150f, 300f).stroke("#BF360C").width(0.7f)
        }
        // ışınım bölgesi: zikzak foton yolu
        val zz = ArrayList<P>()
        for (k in 0..9) zz += onCircle(c, c, r * (0.32f + 0.036f * k), -45f + if (k % 2 == 0) -9f else 9f)
        points(zz).stroke("#E65100").width(0.7f)
    }

    private val earthLayers = sci(
        "sci.space.earth_layers", "Dünya'nın katmanları", 1f, 1f, Fit.SQUARE,
        tags = listOf("yer kabuğu", "manto", "dış çekirdek", "iç çekirdek", "Dünya", "yer bilimi"),
    ) { _ ->
        val c = 0.5f; val r = 0.44f
        circle(c, c, r).fill(EARTH).width(1.3f)
        for (b in listOf(
            floatArrayOf(0.2f, 0.32f, 0.3f, 0.22f, 0.44f, 0.24f, 0.42f, 0.38f, 0.32f, 0.46f, 0.18f, 0.44f),
            floatArrayOf(0.26f, 0.6f, 0.38f, 0.58f, 0.44f, 0.7f, 0.36f, 0.86f, 0.26f, 0.76f),
            floatArrayOf(0.6f, 0.62f, 0.78f, 0.58f, 0.86f, 0.66f, 0.76f, 0.78f, 0.62f, 0.74f),
        )) smooth(*b, closed = true).fill(LAND).noStroke()
        circle(c, c, r).width(1.3f)
        // kesit: yer kabuğu, manto, dış çekirdek, iç çekirdek
        arc(c, c, r, r, -90f, 90f, pie = true).fill("#8D6E63").width(1f)
        arc(c, c, r * 0.94f, r * 0.94f, -90f, 90f, pie = true).fill("#E8743B").width(0.9f)
        arc(c, c, r * 0.55f, r * 0.55f, -90f, 90f, pie = true).fill("#F5A623").width(0.9f)
        arc(c, c, r * 0.24f, r * 0.24f, -90f, 90f, pie = true).fill("#FFE066").width(0.9f)
    }

    private val globe = sci(
        "sci.space.globe", "Paralel ve meridyenler", 1f, 1f, Fit.SQUARE,
        tags = listOf("paralel", "meridyen", "ekvator", "kutup", "enlem", "boylam", "coğrafya"),
    ) { lb ->
        val c = 0.5f; val r = 0.38f; val tiltView = 0.28f
        circle(c, c, r).fill("#E3F2FD").width(1.3f)
        // paraleller: enlem φ → y = c − r·sinφ·cos(eğim), yarı eksenler r·cosφ ve r·cosφ·sin(eğim)
        for (lat in listOf(-60, -30, 0, 30, 60)) {
            val phi = Math.toRadians(lat.toDouble())
            val yy = c - r * sin(phi).toFloat() * cos(tiltView)
            val rx = r * cos(phi).toFloat(); val ry = rx * sin(tiltView)
            val eq = lat == 0
            arc(c, yy, rx, ry, 0f, 180f).width(if (eq) 1.5f else 0.8f).stroke(if (eq) Sc.RED else null)
            arc(c, yy, rx, ry, 180f, 180f).width(0.6f).dashed().stroke(if (eq) Sc.RED else null)
        }
        // meridyenler: kutuptan kutba, ön yüzdeki yarılar
        for (lon in listOf(-60, -30, 0, 30, 60)) {
            val lam = Math.toRadians(lon.toDouble())
            curve(samples = 60) { t ->
                val phi = Math.toRadians(-90.0 + 180.0 * t)
                P(
                    c + (r * cos(phi) * sin(lam)).toFloat(),
                    c - (r * sin(phi) * cos(tiltView) - r * cos(phi) * cos(lam) * sin(tiltView)).toFloat(),
                )
            }.width(if (lon == 0) 1.2f else 0.8f)
        }
        val py = r * cos(tiltView)
        line(c, c - py - 0.08f, c, c + py + 0.08f).width(1f).dashed()
        dot(c, c - py, 0.012f); dot(c, c + py, 0.012f)
        lb.c(c + 0.05f, c - py - 0.07f, "K", 0.07f)
        lb.c(c + 0.05f, c + py + 0.07f, "G", 0.07f)
    }

    // ------------------------------------------------------------------ Ay

    // ------------------------------------------------------------------ Gökcisimleri

    private val bigDipper = sci(
        "sci.space.big_dipper", "Büyükayı takımyıldızı", 1.2f, 1f,
        tags = listOf("takımyıldız", "Büyükayı", "Kutup Yıldızı", "yön bulma", "yıldız"),
    ) { lb ->
        // yaklaşık gökyüzü konumları (derece): Dubhe, Merak, Phecda, Megrez, Alioth, Mizar, Alkaid
        val raw = listOf(P(11.5f, -6.75f), P(11.7f, -1.4f), P(4.3f, 1.3f), P(1.2f, -2.0f), P(-4.3f, -0.96f), P(-8.6f, 0.1f), P(-12f, 5.7f))
        val dir = unit(raw[0].x - raw[1].x, raw[0].y - raw[1].y)
        val pol = P(raw[0].x + dir.x * 12f, raw[0].y + dir.y * 12f)
        val ang = Math.toRadians(0.0)
        fun rot(p: P) = P((p.x * cos(ang) - p.y * sin(ang)).toFloat(), (p.x * sin(ang) + p.y * cos(ang)).toFloat())
        val all = (raw + pol).map(::rot)
        val minX = all.minOf { it.x }; val maxX = all.maxOf { it.x }; val minY = all.minOf { it.y }; val maxY = all.maxOf { it.y }
        val sc = minOf(1.04f / (maxX - minX), 0.84f / (maxY - minY))
        val ox = (1.2f - (maxX - minX) * sc) / 2f; val oy = (1f - (maxY - minY) * sc) / 2f
        val p = all.map { P(ox + (it.x - minX) * sc, oy + (it.y - minY) * sc) }
        val order = listOf(6, 5, 4, 3, 0, 1, 2, 3)
        poly(*order.flatMap { listOf(p[it].x, p[it].y) }.toFloatArray()).width(1f)
        line(p[1].x, p[1].y, p[7].x, p[7].y).dashed().width(0.7f)
        val sizes = listOf(0.042f, 0.038f, 0.036f, 0.028f, 0.042f, 0.038f, 0.038f)
        for (i in 0..6) star(p[i].x, p[i].y, sizes[i], sizes[i] * 0.42f, 5).fill("#FDD835").width(0.8f)
        star(p[7].x, p[7].y, 0.055f, 0.022f, 5).fill("#FFF176").width(1f)
        lb.r(p[7].x - 0.07f, p[7].y, "Kutup Yıldızı", 0.065f)
    }

    // ------------------------------------------------------------------ Uzay araçları

    private val telescope = sci(
        "sci.space.telescope", "Teleskop", 1.2f, 1f,
        tags = listOf("teleskop", "mercekli teleskop", "gözlem", "gökyüzü", "optik"),
    ) { _ ->
        val m = P(0.6f, 0.47f)
        // üç ayak ve kafa
        for (x in listOf(0.34f, 0.6f, 0.86f)) line(m.x, m.y + 0.04f, x, 0.97f).width(1.6f)
        line(0.44f, 0.76f, 0.76f, 0.76f).width(1f)
        roundRect(m.x - 0.05f, m.y - 0.03f, 0.1f, 0.08f, 0.015f).fill("#607D8B").width(1.1f)
        // ana tüp
        val a = P(0.2f, 0.6f); val b = P(1.08f, 0.2f)
        bar(a.x, a.y, b.x, b.y, 0.055f).fill("#ECEFF1").width(1.2f)
        val u = unit(b.x - a.x, b.y - a.y)
        val n = P(u.y, -u.x)
        val o1 = P(b.x - u.x * 0.12f, b.y - u.y * 0.12f)
        bar(o1.x, o1.y, b.x + u.x * 0.02f, b.y + u.y * 0.02f, 0.07f).fill("#90A4AE").width(1.1f)
        // oküler ve arayıcı dürbün
        val e1 = P(a.x + u.x * 0.03f, a.y + u.y * 0.03f)
        bar(e1.x, e1.y, e1.x - u.x * 0.1f, e1.y - u.y * 0.1f, 0.025f).fill("#607D8B").width(1f)
        val f0 = lerp(a, b, 0.42f)
        val f1 = P(f0.x + n.x * 0.085f, f0.y + n.y * 0.085f)
        line(f0.x + n.x * 0.05f, f0.y + n.y * 0.05f, f1.x, f1.y).width(1f)
        bar(f1.x - u.x * 0.06f, f1.y - u.y * 0.06f, f1.x + u.x * 0.2f, f1.y + u.y * 0.2f, 0.018f).fill("#CFD8DC").width(0.9f)
    }
}
