package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Audience
import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.LibCategory
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Geometri: çember ve üçgen bağıntıları, açınımlar ve cisimler (gizli ayrıtlar kesikli). */
internal object GeometryPlus {

    val category: LibCategory by lazy {
        LibCategory(
            id = "sci_geometry",
            title = "Geometri",
            audience = Audience.NOTES,
            section = "Geometri",
            shapes = listOf(
                TriangleModel.shape, CircleModel.shape, PolygonModel.shape, ParabolaModel.shape,
                circleParts, InscribedAngleModel.shape, incircle, circumcircle, PythagorasModel.shape, similarTriangles,
                thales, triangleLines, trapezoidMidline, ConeNetModel.shape, CylinderNetModel.shape, PyramidNetModel.shape,
                CubeNetModel.shape, SphereModel.shape, CuboidModel.shape, FrustumModel.shape, OctahedronModel.shape, DodecahedronModel.shape,
            ),
        )
    }

    private const val FILL_A = "#E3F2FD"
    private const val FILL_B = "#FFF3E0"
    private const val FILL_C = "#E8F5E9"
    private const val HILITE = "#1E88E5"

    // ------------------------------------------------------------------ Yardımcılar

    /** Köşe adı: köşeden [center]'ın tersi yönünde [d] uzaklıkta. */
    private fun Lb.vertex(v: P, center: P, name: String, d: Float = 0.06f, size: Float = 0.075f) {
        val u = unit(v.x - center.x, v.y - center.y)
        c(v.x + u.x * d, v.y + u.y * d, name, size)
    }

    /** İç açı yayı (V köşesinde P1 ve P2 yönleri arasında); [count] iç içe yay. */
    private fun VectorBuilder.innerArc(v: P, p1: P, p2: P, r: Float, count: Int = 1, color: String? = null) {
        val a1 = angleOf(v.x, v.y, p1.x, p1.y)
        var sw = angleOf(v.x, v.y, p2.x, p2.y) - a1
        while (sw > 180f) sw -= 360f
        while (sw < -180f) sw += 360f
        for (i in 0 until count) arc(v.x, v.y, r + i * 0.018f, r + i * 0.018f, a1, sw).width(0.8f).stroke(color)
    }

    private fun centroid(vararg p: P) = P(p.sumOf { it.x.toDouble() }.toFloat() / p.size, p.sumOf { it.y.toDouble() }.toFloat() / p.size)

    /** P noktasının AB doğrusu üzerindeki dik izdüşümü. */
    private fun foot(p: P, a: P, b: P): P {
        val dx = b.x - a.x; val dy = b.y - a.y
        val t = ((p.x - a.x) * dx + (p.y - a.y) * dy) / (dx * dx + dy * dy)
        return P(a.x + dx * t, a.y + dy * t)
    }

    // --- 3B çok yüzlü (dik izdüşüm, arka yüz ayıklama) ---

    // ------------------------------------------------------------------ Çember

    private val circleParts = sci(
        "sci.geo.circle_parts", "Çemberin elemanları", 1f, 1f, Fit.SQUARE,
        tags = listOf("çember", "merkez", "yarıçap", "kiriş", "teğet", "yay"),
    ) { lb ->
        val o = P(0.5f, 0.48f); val r = 0.34f
        circle(o.x, o.y, r).width(1.4f)
        arc(o.x, o.y, r, r, -122f, 50f).stroke(HILITE).width(2.8f)
        val a = onCircle(o.x, o.y, r, -35f)
        line(o.x, o.y, a.x, a.y).width(1.2f)
        val b = onCircle(o.x, o.y, r, 150f); val c = onCircle(o.x, o.y, r, 222f)
        line(b.x, b.y, c.x, c.y).width(1.2f)
        val t = onCircle(o.x, o.y, r, 62f)
        val d = P(-sin(Math.toRadians(62.0)).toFloat(), cos(Math.toRadians(62.0)).toFloat())
        line(t.x - d.x * 0.3f, t.y - d.y * 0.3f, t.x + d.x * 0.3f, t.y + d.y * 0.3f).width(1.2f)
        line(o.x, o.y, t.x, t.y).dashed().width(0.8f)
        rightMark(t.x, t.y, o.x - t.x, o.y - t.y, d.x, d.y, 0.04f)
        for (p in listOf(o, a, b, c, t)) dot(p.x, p.y, 0.012f)
        lb.c(o.x - 0.04f, o.y + 0.04f, "O")
        val m = lerp(o, a, 0.5f)
        lb.c(m.x + 0.03f, m.y + 0.045f, "r")
        for ((n, ang) in listOf("A" to -35f, "B" to 150f, "C" to 222f, "T" to 62f)) {
            val q = onCircle(o.x, o.y, r + 0.065f, ang)
            lb.c(q.x, q.y, n)
        }
    }

    // ------------------------------------------------------------------ Üçgen

    private val incircle = sci(
        "sci.geo.incircle", "Üçgenin iç teğet çemberi", 1f, 1f, Fit.SQUARE,
        tags = listOf("üçgen", "iç teğet çember", "açıortay", "iç merkez"),
    ) { lb ->
        val a = P(0.08f, 0.86f); val b = P(0.92f, 0.86f); val c = P(0.34f, 0.1f)
        val la = dist(b, c); val lbb = dist(c, a); val lc = dist(a, b)
        val per = la + lbb + lc
        val i = P((la * a.x + lbb * b.x + lc * c.x) / per, (la * a.y + lbb * b.y + lc * c.y) / per)
        val area = abs((b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y)) / 2f
        val r = area / (per / 2f)
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).fill("#FAFCFF").width(1.4f)
        circle(i.x, i.y, r).fill(FILL_A).stroke(HILITE).width(1.3f)
        for (v in listOf(a, b, c)) line(v.x, v.y, i.x, i.y).dashed().width(0.8f)
        for ((p, q) in listOf(a to b, b to c, c to a)) {
            val f = foot(i, p, q)
            line(i.x, i.y, f.x, f.y).width(0.8f)
            rightMark(f.x, f.y, i.x - f.x, i.y - f.y, q.x - p.x, q.y - p.y, 0.028f)
            dot(f.x, f.y, 0.01f)
        }
        dot(i.x, i.y, 0.012f)
        lb.c(i.x + 0.045f, i.y + 0.05f, "I", 0.07f)
        val f0 = foot(i, a, b)
        lb.c(i.x - 0.03f, (i.y + f0.y) / 2f, "r", 0.07f)
        val g = centroid(a, b, c)
        lb.vertex(a, g, "A"); lb.vertex(b, g, "B"); lb.vertex(c, g, "C")
    }

    private val circumcircle = sci(
        "sci.geo.circumcircle", "Üçgenin çevrel çemberi", 1f, 1f, Fit.SQUARE,
        tags = listOf("üçgen", "çevrel çember", "kenar orta dikme", "çevrel merkez"),
    ) { lb ->
        val o = P(0.5f, 0.5f); val r = 0.4f
        val a = onCircle(o.x, o.y, r, 150f); val b = onCircle(o.x, o.y, r, 30f); val c = onCircle(o.x, o.y, r, -100f)
        circle(o.x, o.y, r).stroke(HILITE).width(1.3f)
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).fill("#FAFCFF").width(1.4f)
        var n = 1
        for ((p, q) in listOf(a to b, b to c, c to a)) {
            val m = lerp(p, q, 0.5f)
            val u = unit(o.x - m.x, o.y - m.y)
            val len = dist(m, o) + 0.07f
            line(m.x, m.y, m.x + u.x * len, m.y + u.y * len).dashed().width(0.8f)
            rightMark(m.x, m.y, u.x, u.y, q.x - p.x, q.y - p.y, 0.028f)
            ticks(p.x, p.y, m.x, m.y, n, 0.018f, 0.014f)
            ticks(m.x, m.y, q.x, q.y, n, 0.018f, 0.014f)
            n++
        }
        line(o.x, o.y, a.x, a.y).stroke(HILITE).width(1f)
        dot(o.x, o.y, 0.012f)
        lb.c(o.x + 0.045f, o.y + 0.035f, "O", 0.07f)
        val mr = lerp(o, a, 0.55f)
        lb.c(mr.x, mr.y - 0.05f, "R", 0.07f, HILITE)
        lb.vertex(a, o, "A"); lb.vertex(b, o, "B"); lb.vertex(c, o, "C")
    }

    private val similarTriangles = sci(
        "sci.geo.similar_triangles", "Benzer üçgenler", 1.6f, 1f,
        tags = listOf("benzerlik", "üçgen", "oran", "açı-açı", "benzerlik oranı"),
    ) { lb ->
        val a = P(0.08f, 0.82f); val b = P(0.54f, 0.82f); val c = P(0.2f, 0.44f)
        val k = 1.55f; val d = P(0.7f, 0.92f)
        fun big(p: P) = P(d.x + k * (p.x - a.x), d.y + k * (p.y - a.y))
        val e = big(b); val f = big(c)
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).fill(FILL_A).width(1.4f)
        poly(d.x, d.y, e.x, e.y, f.x, f.y, closed = true).fill(FILL_B).width(1.4f)
        innerArc(a, b, c, 0.06f, 1); innerArc(d, e, f, 0.08f, 1)
        innerArc(b, c, a, 0.06f, 2); innerArc(e, f, d, 0.08f, 2)
        innerArc(c, a, b, 0.05f, 3); innerArc(f, d, e, 0.07f, 3)
        val g1 = centroid(a, b, c); val g2 = centroid(d, e, f)
        lb.vertex(a, g1, "A"); lb.vertex(b, g1, "B"); lb.vertex(c, g1, "C")
        lb.vertex(d, g2, "D"); lb.vertex(e, g2, "E"); lb.vertex(f, g2, "F")
    }

    private val thales = sci(
        "sci.geo.thales", "Temel orantı teoremi (Tales)", 1f, 1f, Fit.SQUARE,
        tags = listOf("tales", "paralel", "orantı", "benzerlik", "üçgen"),
    ) { lb ->
        val a = P(0.44f, 0.08f); val b = P(0.08f, 0.9f); val c = P(0.92f, 0.9f)
        val d = lerp(a, b, 0.45f); val e = lerp(a, c, 0.45f)
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).fill("#FAFCFF").width(1.4f)
        poly(a.x, a.y, d.x, d.y, e.x, e.y, closed = true).fill(FILL_A).noStroke()
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).width(1.4f)
        line(d.x, d.y, e.x, e.y).stroke(HILITE).width(1.6f)
        // paralellik işaretleri
        for ((p, q) in listOf(d to e, b to c)) {
            val m = lerp(p, q, 0.5f)
            arrowHead(m.x + 0.02f, m.y, 1f, 0f, 0.035f).width(1f)
            arrowHead(m.x + 0.045f, m.y, 1f, 0f, 0.035f).width(1f)
        }
        for (p in listOf(d, e)) dot(p.x, p.y, 0.011f)
        val g = centroid(a, b, c)
        lb.vertex(a, g, "A"); lb.vertex(b, g, "B"); lb.vertex(c, g, "C")
        lb.c(d.x - 0.05f, d.y, "D"); lb.c(e.x + 0.05f, e.y, "E")
    }

    private val triangleLines = sci(
        "sci.geo.triangle_lines", "Üçgende yükseklik, kenarortay, açıortay", 1.4f, 1f,
        tags = listOf("üçgen", "yükseklik", "kenarortay", "açıortay", "yardımcı elemanlar"),
    ) { lb ->
        val a = P(0.42f, 0.1f); val b = P(0.08f, 0.86f); val c = P(1.32f, 0.86f)
        poly(a.x, a.y, b.x, b.y, c.x, c.y, closed = true).fill("#FAFCFF").width(1.4f)
        val h = foot(a, b, c)
        val m = lerp(b, c, 0.5f)
        val ab = dist(a, b); val ac = dist(a, c)
        val n = lerp(b, c, ab / (ab + ac))
        val cH = "#1E88E5"; val cV = "#43A047"; val cN = "#E53935"
        line(a.x, a.y, h.x, h.y).stroke(cH).width(1.3f)
        line(a.x, a.y, m.x, m.y).stroke(cV).width(1.3f)
        line(a.x, a.y, n.x, n.y).stroke(cN).width(1.3f)
        rightMark(h.x, h.y, 0f, -1f, -1f, 0f, 0.035f)
        ticks(b.x, b.y, m.x, m.y, 1); ticks(m.x, m.y, c.x, c.y, 1)
        innerArc(a, b, n, 0.1f, 1, cN); innerArc(a, n, c, 0.12f, 1, cN)
        for (p in listOf(h, m, n)) dot(p.x, p.y, 0.011f)
        lb.c(h.x - 0.02f, h.y + 0.06f, "H", 0.065f, cH)
        lb.c(n.x + 0.005f, n.y + 0.06f, "N", 0.065f, cN)
        lb.c(m.x + 0.02f, m.y + 0.06f, "D", 0.065f, cV)
        val g = centroid(a, b, c)
        lb.vertex(a, g, "A"); lb.vertex(b, g, "B"); lb.vertex(c, g, "C")
    }

    private val trapezoidMidline = sci(
        "sci.geo.trapezoid_midline", "Yamuk ve orta taban", 1.5f, 1f,
        tags = listOf("yamuk", "orta taban", "dörtgen", "taban"),
    ) { lb ->
        val a = P(0.1f, 0.84f); val b = P(1.4f, 0.84f); val c = P(1.08f, 0.2f); val d = P(0.38f, 0.2f)
        points(listOf(a, b, c, d), closed = true).fill(FILL_C).width(1.4f)
        val e = lerp(a, d, 0.5f); val f = lerp(b, c, 0.5f)
        line(e.x, e.y, f.x, f.y).stroke(HILITE).width(1.6f)
        ticks(a.x, a.y, e.x, e.y, 1); ticks(e.x, e.y, d.x, d.y, 1)
        ticks(b.x, b.y, f.x, f.y, 2); ticks(f.x, f.y, c.x, c.y, 2)
        dot(e.x, e.y, 0.011f); dot(f.x, f.y, 0.011f)
        val g = centroid(a, b, c, d)
        lb.vertex(a, g, "A"); lb.vertex(b, g, "B"); lb.vertex(c, g, "C"); lb.vertex(d, g, "D")
        lb.c(e.x - 0.06f, e.y, "E"); lb.c(f.x + 0.06f, f.y, "F")
        lb.c((a.x + b.x) / 2f, a.y + 0.06f, "a", 0.075f)
        lb.c((c.x + d.x) / 2f, c.y - 0.06f, "c", 0.075f)
        lb.c((e.x + f.x) / 2f, e.y - 0.06f, "(a + c) / 2", 0.07f, HILITE)
    }

    // ------------------------------------------------------------------ Açınımlar

    // ------------------------------------------------------------------ Cisimler

}
