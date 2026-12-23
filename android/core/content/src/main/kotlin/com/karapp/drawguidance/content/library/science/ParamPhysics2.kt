package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * v64 K12 (fen planı F5) yeni parametreli fizik şekilleri: Snell kırılması ve tam yansıma, dairesel hareket
 * (canlanır), vektör toplama (uç uca ve paralelkenar).
 */

private fun rad(d: Double) = d * PI / 180.0
private fun degOf(r: Double) = r * 180.0 / PI
private fun n(v: Double, d: Int = 2) = ParamModel.num(v, d)

/** Snell yasası: n₁·sinθ₁ = n₂·sinθ₂; n₁ > n₂ ve θ₁ > θc ise tam yansıma. Tutamak: gelen ışının başı (θ₁). */
internal object SnellModel : ParamModel(
    "sci.phys.snell", "Kırılma (Snell yasası)", 1.4f, 1f,
    tags = listOf("kırılma", "snell", "kırılma indisi", "tam yansıma", "kritik açı", "optik", "ışık", "formül"),
) {
    override val defs = listOf(
        ParamDef("n1", "n₁", "1. ortamın kırılma indisi", default = 1.0, min = 1.0, max = 2.5, step = 0.05),
        ParamDef("n2", "n₂", "2. ortamın kırılma indisi", default = 1.33, min = 1.0, max = 2.5, step = 0.05),
        ParamDef("theta1", "θ₁", "Gelme açısı", ParamKind.ANGLE, default = 40.0, min = 0.0, max = 89.0, step = 5.0, unit = "°"),
    )

    /** Kırılma açısı (°); tam yansımada null. */
    fun refracted(v: ParamValues): Double? {
        val s = v["n1"] * sin(rad(v["theta1"])) / v["n2"]
        return if (s > 1.0) null else degOf(asin(s))
    }

    /** Kritik açı (°); n₁ ≤ n₂ ise yok. */
    fun critical(v: ParamValues): Double? = if (v["n1"] > v["n2"]) degOf(asin(v["n2"] / v["n1"])) else null

    override val derived = listOf(
        Derived("θ₂", "Kırılma açısı", "°", "theta1") { refracted(it) ?: Double.NaN },
        Derived("θc", "Kritik açı", "°", "n1") { critical(it) ?: Double.NaN },
    )

    override fun label(v: ParamValues): List<String> {
        val t2 = refracted(v)
        val c = critical(v)
        return listOfNotNull(
            "n₁·sinθ₁ = n₂·sinθ₂",
            if (t2 != null) "θ₂ = ${n(t2, 1)}°" else "θ₁ > θc = ${n(c ?: 90.0, 1)}°",
            c?.takeIf { t2 != null }?.let { "θc = ${n(it, 1)}°" },
        )
    }

    override fun notes(v: ParamValues): List<String> = if (refracted(v) == null) listOf("TOTAL_REFLECTION") else emptyList()

    override val labelSize = 0.055f
    override val labelRight = true

    private const val X0 = 0.62f
    private const val Y0 = 0.55f
    private const val R = 0.42f

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val t1 = v["theta1"]; val t2 = refracted(v)
        // ortamlar: üst açık, alt (n₂) daha yoğunsa koyu
        b.rect(0.04f, Y0, 1.32f, 0.42f).fill(if (v["n2"] >= v["n1"]) Sc.LIQUID else Sc.GLASS).noStroke()
        b.line(0.04f, Y0, 1.36f, Y0).width(1.2f)
        b.line(X0, Y0 - R - 0.04f, X0, Y0 + R + 0.02f).dashed().width(0.7f).tag("normal")
        lb.c(0.12f, Y0 - 0.06f, "n₁", 0.065f)
        lb.c(0.12f, Y0 + 0.07f, "n₂", 0.065f)
        // gelen ışın (sol üstten)
        val inc = P(X0 - R * sin(rad(t1)).toFloat(), Y0 - R * cos(rad(t1)).toFloat())
        b.ray(inc.x, inc.y, X0, Y0)
        // yansıyan ışın: tam yansımada asıl ışın, değilse soluk
        val refl = P(X0 + R * sin(rad(t1)).toFloat(), Y0 - R * cos(rad(t1)).toFloat())
        if (t2 == null) {
            b.ray(X0, Y0, refl.x, refl.y)
            b.line(X0, Y0, refl.x, refl.y).width(0f).tag("reflected")
        } else {
            b.line(X0, Y0, refl.x, refl.y).dotted().width(0.8f).stroke(Sc.RAY).tag("reflected")
        }
        // kırılan ışın
        if (t2 != null) {
            val out = P(X0 + R * sin(rad(t2)).toFloat(), Y0 + R * cos(rad(t2)).toFloat())
            b.ray(X0, Y0, out.x, out.y)
            b.line(X0, Y0, out.x, out.y).width(0f).tag("refracted")
            if (t2 > 2) {
                b.angleArc(X0, Y0, 0.12f, 90f - t2.toFloat(), t2.toFloat())
                val pt = onCircle(X0, Y0, 0.18f, 90f - t2.toFloat() / 2f)
                lb.c(pt.x, pt.y, "θ₂", 0.055f)
            }
        }
        if (t1 > 2) {
            b.angleArc(X0, Y0, 0.12f, -90f - t1.toFloat(), t1.toFloat())
            val pt = onCircle(X0, Y0, 0.18f, -90f - t1.toFloat() / 2f)
            lb.c(pt.x, pt.y, "θ₁", 0.055f)
        }
    }

    override fun handles(v: ParamValues): List<ParamHandle> {
        val t1 = rad(v["theta1"])
        return listOf(ParamHandle("ray", X0 - R * sin(t1).toFloat(), Y0 - R * cos(t1).toFloat()))
    }

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? {
        if (key != "ray") return null
        val dx = (X0 - x).toDouble(); val dy = (Y0 - y).toDouble()
        if (dy <= 0.01) return null
        return mapOf("theta1" to degOf(atan2(dx, dy)).coerceIn(0.0, 89.0))
    }
}

/** Dairesel hareket: a = v²/r, F = m·v²/r, T = 2π·r/v; canlandırmada cisim çember üzerinde döner. */
internal object CircularMotionModel : ParamModel(
    "sci.phys.circular_motion", "Dairesel hareket", 1.2f, 1f,
    tags = listOf("dairesel hareket", "merkezcil kuvvet", "merkezcil ivme", "periyot", "mekanik", "formül"),
) {
    override val defs = listOf(
        ParamDef("r", "r", "Yarıçap", default = 2.0, min = 0.2, max = 10.0, step = 0.1, unit = "m"),
        ParamDef("v", "v", "Hız", default = 4.0, min = 0.1, max = 50.0, step = 0.5, unit = "m/s"),
        ParamDef("m", "m", "Kütle", default = 1.0, min = 0.1, max = 100.0, step = 0.5, unit = "kg"),
    )
    override val derived = listOf(
        Derived("a", "Merkezcil ivme", "m/s²", "v") { it["v"] * it["v"] / it["r"] },
        Derived("F", "Merkezcil kuvvet", "N", "v") { it["m"] * it["v"] * it["v"] / it["r"] },
        Derived("T", "Periyot", "s", "r") { 2 * PI * it["r"] / it["v"] },
    )
    override fun label(v: ParamValues) = listOf(
        "F = m·v²/r",
        "a = ${n(v["v"] * v["v"] / v["r"])} m/s²; F = ${n(v["m"] * v["v"] * v["v"] / v["r"])} N",
        "T = ${n(2 * PI * v["r"] / v["v"])} s",
    )
    override val labelRight = true
    override val labelSize = 0.055f

    override fun steps(v: ParamValues): List<String> =
        stepsFor("F = m·v²/r", v) + stepsFor("a = v²/r", v) + stepsFor("T = 2π·r/v", v)

    override fun motionPeriod(v: ParamValues): Double = 2 * PI * v["r"] / v["v"]

    private const val CX = 0.5f
    private const val CY = 0.58f
    private const val RR = 0.3f
    private const val START = 30.0

    private fun body(b: VectorBuilder, lb: Lb, v: ParamValues, phiDeg: Double, tag: String?) {
        val p = onCircle(CX, CY, RR, (-phiDeg).toFloat())
        val ux = (CX - p.x) / RR; val uy = (CY - p.y) / RR
        // hız teğet (saat yönünün tersi), kuvvet merkeze
        val tx = -uy; val ty = ux
        val vl = (0.08f + 0.006f * v.f("v")).coerceAtMost(0.3f)
        b.vec(p.x, p.y, p.x + tx * vl, p.y + ty * vl, 0.035f, width = 1.1f)
        lb.c(p.x + tx * (vl + 0.05f), p.y + ty * (vl + 0.05f), "v", 0.06f)
        b.vec(p.x, p.y, p.x + ux * 0.17f, p.y + uy * 0.17f, 0.035f, color = Sc.RED, width = 1f)
        lb.c(p.x + ux * 0.24f, p.y + uy * 0.24f, "F", 0.06f, Sc.RED)
        val part = b.circle(p.x, p.y, 0.04f).fill(Sc.BLOCK).width(1.1f)
        if (tag != null) part.tag(tag)
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        b.circle(CX, CY, RR).dashed().width(0.9f)
        b.dot(CX, CY, 0.014f)
        val e = onCircle(CX, CY, RR, 180f)
        b.line(CX, CY, e.x, e.y).width(0.8f)
        lb.c((CX + e.x) / 2f, CY - 0.04f, "r", 0.06f)
        if (v.time == null) body(b, lb, v, START, "body")
    }

    override fun drawMotion(b: VectorBuilder, lb: Lb, v: ParamValues, t: Double) {
        body(b, lb, v, START + 360.0 * t / motionPeriod(v), "body")
    }
}

/** Vektör toplama: R = A + B (uç uca ve paralelkenar); bileşke boyu ve açısı. Tutamaklar: A ve B'nin uçları. */
internal object VectorAddModel : ParamModel(
    "sci.phys.vector_add", "Vektör toplama", 1.4f, 1f,
    tags = listOf("vektör", "bileşke", "paralelkenar", "uç uca", "kuvvet", "mekanik", "formül"),
) {
    override val defs = listOf(
        ParamDef("a", "A", "A vektörünün boyu", default = 3.0, min = 0.0, max = 10.0, step = 0.5),
        ParamDef("alpha", "α", "A vektörünün açısı", ParamKind.ANGLE, default = 0.0, min = -180.0, max = 180.0, step = 15.0, unit = "°"),
        ParamDef("b", "B", "B vektörünün boyu", default = 4.0, min = 0.0, max = 10.0, step = 0.5),
        ParamDef("beta", "β", "B vektörünün açısı", ParamKind.ANGLE, default = 90.0, min = -180.0, max = 180.0, step = 15.0, unit = "°"),
    )
    private fun comps(v: ParamValues): Pair<Double, Double> =
        v["a"] * cos(rad(v["alpha"])) + v["b"] * cos(rad(v["beta"])) to v["a"] * sin(rad(v["alpha"])) + v["b"] * sin(rad(v["beta"]))

    override val derived = listOf(
        Derived("R", "Bileşke", "", "a") { comps(it).let { (x, y) -> hypot(x, y) } },
        Derived("θ", "Bileşkenin açısı", "°", "beta") { comps(it).let { (x, y) -> degOf(atan2(y, x)) } },
    )
    override fun label(v: ParamValues): List<String> {
        val (x, y) = comps(v)
        return listOf("R = A + B", "R = ${n(hypot(x, y))}; θ = ${n(degOf(atan2(y, x)), 1)}°")
    }
    override fun steps(v: ParamValues): List<String> = stepsFor("R = √(A² + B² + 2A·B·cos(β − α))", v)
    override val labelRight = true
    override val labelSize = 0.055f

    private const val OX = 0.45f
    private const val OY = 0.62f

    private fun scale(v: ParamValues): Float = (0.36 / max(1.0, max(v["a"] + v["b"], 1.0) / 1.6)).toFloat().let { min(it, 0.09f) }

    private fun tipA(v: ParamValues, s: Float) = P(OX + s * (v["a"] * cos(rad(v["alpha"]))).toFloat(), OY - s * (v["a"] * sin(rad(v["alpha"]))).toFloat())
    private fun tipB(v: ParamValues, s: Float, from: P) = P(from.x + s * (v["b"] * cos(rad(v["beta"]))).toFloat(), from.y - s * (v["b"] * sin(rad(v["beta"]))).toFloat())

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val s = scale(v)
        val o = P(OX, OY)
        val a = tipA(v, s)
        val bOnly = tipB(v, s, o)
        val end = tipB(v, s, a)
        // paralelkenar: B başlangıçtan (kesik), A, B'nin ucundan (kesik)
        b.line(o.x, o.y, bOnly.x, bOnly.y).dashed().width(0.7f)
        b.line(bOnly.x, bOnly.y, end.x, end.y).dashed().width(0.7f)
        if (v["a"] > 0) b.vec(o.x, o.y, a.x, a.y, 0.04f, color = Sc.BLUE, width = 1.3f).tag("A")
        if (v["b"] > 0) b.vec(a.x, a.y, end.x, end.y, 0.04f, color = "#43A047", width = 1.3f).tag("B")
        if (hypot(end.x - o.x, end.y - o.y) > 0.02f) b.vec(o.x, o.y, end.x, end.y, 0.045f, color = Sc.RED, width = 1.6f).tag("R")
        b.dot(o.x, o.y, 0.014f)
        lb.c((o.x + a.x) / 2f, (o.y + a.y) / 2f - 0.05f, "A", 0.065f, Sc.BLUE)
        lb.c((a.x + end.x) / 2f + 0.05f, (a.y + end.y) / 2f, "B", 0.065f, "#43A047")
        lb.c((o.x + end.x) / 2f - 0.05f, (o.y + end.y) / 2f + 0.03f, "R", 0.065f, Sc.RED)
    }

    override fun handles(v: ParamValues): List<ParamHandle> {
        val s = scale(v)
        val a = tipA(v, s)
        val e = tipB(v, s, a)
        return listOf(ParamHandle("a", a.x, a.y), ParamHandle("b", e.x, e.y))
    }

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? {
        val s = scale(v).toDouble()
        return when (key) {
            "a" -> {
                val dx = (x - OX) / s; val dy = (OY - y) / s
                mapOf("a" to hypot(dx, dy), "alpha" to degOf(atan2(dy, dx)))
            }
            "b" -> {
                val a = tipA(v, s.toFloat())
                val dx = (x - a.x) / s; val dy = (a.y - y) / s
                mapOf("b" to hypot(dx, dy), "beta" to degOf(atan2(dy, dx)))
            }
            else -> null
        }
    }
}
