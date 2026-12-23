package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.vector.INK_COLOR
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/*
 * v64 K13 (fen planı F4) önceden sabit olan fizik şekilleri artık parametreli: düz ayna, prizma, çubuk mıknatıs, basit
 * devre, boyuna dalga, termometre, manometre. Kimlikler aynıdır; varsayılan değerler eski çizime denk gelir.
 */

private fun rad(d: Double) = d * PI / 180.0
private fun degOf(r: Double) = r * 180.0 / PI
private fun n(v: Double, d: Int = 2) = ParamModel.num(v, d)

/** Düz ayna: yansıma açısı gelme açısına eşittir. Tutamak: gelen ışının başı. */
internal object PlaneMirrorModel : ParamModel(
    "sci.phys.plane_mirror", "Düz aynada yansıma", 1.4f, 1f,
    tags = listOf("ayna", "yansıma", "gelme açısı", "yansıma açısı", "normal", "optik", "formül"),
) {
    override val defs = listOf(ParamDef("i", "i", "Gelme açısı", ParamKind.ANGLE, 40.0, 0.0, 85.0, 5.0, "°"))
    override val derived = listOf(Derived("r", "Yansıma açısı", "°", "i") { it["i"] })
    override fun label(v: ParamValues) = listOf("r = i", "i = r = ${n(v["i"], 1)}°")
    override val labelSize = 0.055f

    private const val OX = 0.7f
    private const val OY = 0.78f
    private const val L = 0.6f

    private fun source(v: ParamValues) = P(OX - L * sin(rad(v["i"])).toFloat(), OY - L * cos(rad(v["i"])).toFloat())

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val i = v.f("i")
        b.rect(0.12f, OY, 1.16f, 0.035f).fill(Sc.LENS).width(0.8f)
        b.hatch(0.12f, OY + 0.035f, 1.28f, OY + 0.035f, side = 1f, gap = 0.06f, len = 0.05f)
        b.line(0.12f, OY, 1.28f, OY).width(1.8f)
        b.line(OX, OY, OX, 0.14f).dashed().width(0.8f).tag("normal")
        lb.c(OX, 0.1f, "N", 0.07f)
        val s = source(v)
        b.ray(s.x, s.y, OX, OY)
        b.ray(OX, OY, 2 * OX - s.x, s.y)
        b.line(OX, OY, 2 * OX - s.x, s.y).width(0f).tag("reflected")
        if (i > 4) {
            b.angleArc(OX, OY, 0.17f, -90f - i, i)
            b.angleArc(OX, OY, 0.17f, -90f, i)
            val pi = onCircle(OX, OY, 0.24f, -90f - i / 2f)
            val pr = onCircle(OX, OY, 0.24f, -90f + i / 2f)
            lb.c(pi.x, pi.y, "i", 0.075f)
            lb.c(pr.x, pr.y, "r", 0.075f)
        }
    }

    override fun handles(v: ParamValues) = source(v).let { listOf(ParamHandle("ray", it.x, it.y)) }

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? {
        val dx = (OX - x).toDouble(); val dy = (OY - y).toDouble()
        if (key != "ray" || dy <= 0.01) return null
        return mapOf("i" to degOf(atan2(dx, dy)).coerceIn(0.0, 85.0))
    }
}

/**
 * Prizma: iki yüzde Snell kırılması (sin i = n·sin r₁, r₂ = A − r₁, sin e = n·sin r₂), sapma δ = i + e − A. Renklerin
 * kırılma indisi n ± Δn/2 (mor en çok); Δn görülebilsin diye gerçekten büyüktür. Tutamak: gelen ışın.
 */
internal object PrismModel : ParamModel(
    "sci.phys.prism", "Prizmada ışığın ayrışması", 1.6f, 1f,
    tags = listOf("prizma", "tayf", "renkler", "kırılma", "beyaz ışık", "optik", "sapma açısı", "formül"),
) {
    override val defs = listOf(
        ParamDef("A", "A", "Tepe açısı", ParamKind.ANGLE, 60.0, 30.0, 75.0, 5.0, "°"),
        ParamDef("n", "n", "Prizmanın kırılma indisi", default = 1.5, min = 1.0, max = 2.0, step = 0.05),
        ParamDef("i", "i", "Gelme açısı", ParamKind.ANGLE, 50.0, 0.0, 85.0, 5.0, "°"),
        ParamDef("dn", "Δn", "Renklerin ayrılması (abartılı)", default = 0.12, min = 0.0, max = 0.3, step = 0.02),
    )

    /** Birinci yüzdeki kırılma açısı (°). */
    fun r1(v: ParamValues, n: Double = v["n"]) = degOf(asin((sin(rad(v["i"])) / n).coerceIn(-1.0, 1.0)))
    /** Çıkış açısı (°); ikinci yüzde tam yansımada null. */
    fun exit(v: ParamValues, n: Double = v["n"]): Double? { val s = n * sin(rad(v["A"] - r1(v, n))); return if (abs(s) > 1) null else degOf(asin(s)) }

    override val derived = listOf(
        Derived("e", "Çıkış açısı", "°", "i") { exit(it) ?: Double.NaN },
        Derived("δ", "Sapma açısı", "°", "i") { v -> exit(v)?.let { v["i"] + it - v["A"] } ?: Double.NaN },
    )

    override fun label(v: ParamValues): List<String> {
        val e = exit(v) ?: return listOf("δ = i + e − A", "r₂ = ${n(v["A"] - r1(v), 1)}° > θc")
        return listOf("δ = i + e − A", "δ = ${n(v["i"] + e - v["A"], 1)}°")
    }

    override fun steps(v: ParamValues): List<String> {
        val a = r1(v); val r2 = v["A"] - a; val e = exit(v)
        return listOf("sin i = n·sin r₁", "r₁ = ${n(a, 1)}°", "r₂ = A − r₁ = ${n(v["A"])}° − ${n(a, 1)}° = ${n(r2, 1)}°", "sin e = n·sin r₂") +
            if (e == null) emptyList() else listOf("e = ${n(e, 1)}°", "δ = i + e − A = ${n(v["i"])}° + ${n(e, 1)}° − ${n(v["A"])}° = ${n(v["i"] + e - v["A"], 1)}°")
    }

    override fun notes(v: ParamValues) = if (exit(v) == null) listOf("TOTAL_REFLECTION") else emptyList()
    override val labelSize = 0.055f

    private val APEX = P(0.78f, 0.14f)
    private const val HGT = 0.62354f
    private const val SCREEN = 1.5f

    /** Yüz ve ışın yönleri: giriş noktası, sol yüzün içe dönük normali ve tepeye doğru yönü. */
    private class Geo(v: ParamValues) {
        val hw = HGT * tan(rad(v["A"] / 2)).toFloat()
        val left = P(APEX.x - hw, APEX.y + HGT)
        val right = P(APEX.x + hw, APEX.y + HGT)
        private val len = hypot(hw, HGT)
        val pin = lerp(left, APEX, 0.5f)
        val inward = P(HGT / len, hw / len)
        val up = P(hw / len, -HGT / len)
        val out = P(HGT / len, -hw / len)
        val down = P(hw / len, HGT / len)
        fun dir(deg: Double, a: P, t: P) = P((cos(rad(deg)) * a.x + sin(rad(deg)) * t.x).toFloat(), (cos(rad(deg)) * a.y + sin(rad(deg)) * t.y).toFloat())
    }

    private fun source(v: ParamValues, g: Geo): P {
        val d = g.dir(v["i"], g.inward, g.up)
        // sola 0,04'e ya da alt/üst kenara kadar
        val t = min((g.pin.x - 0.04f) / max(d.x, 0.05f), if (d.y < 0) (0.96f - g.pin.y) / -d.y else (g.pin.y - 0.2f) / max(d.y, 0.05f))
        return P(g.pin.x - d.x * t, g.pin.y - d.y * t)
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val g = Geo(v)
        b.rect(SCREEN, 0.3f, 0.045f, 0.6f).fill("#ECEFF1").width(0.9f)
        val s = source(v, g)
        b.ray(s.x, s.y, g.pin.x, g.pin.y, color = null, width = 1.6f)
        val body = listOf(APEX, g.left, g.right)
        b.points(body, closed = true).fill("#E6F3FB").width(1.3f)
        val k = Sc.SPECTRUM.size
        for (c in 0 until k) {
            val col = Sc.SPECTRUM[c]
            val nc = max(1.0, v["n"] + v["dn"] * (c / (k - 1.0) - 0.5))
            val a = r1(v, nc)
            val d = g.dir(a, g.inward, g.up)
            // sağ yüzle (ya da tabanla) kesişme
            val cr = d.x * g.down.y - d.y * g.down.x
            val tr = if (abs(cr) < 1e-6f) 9f else ((APEX.x - g.pin.x) * g.down.y - (APEX.y - g.pin.y) * g.down.x) / cr
            val tb = if (d.y > 1e-6f) (g.left.y - g.pin.y) / d.y else 9f
            val hitsBase = tb < tr || tr <= 0f
            val t = if (hitsBase) tb else tr
            val e = P(g.pin.x + d.x * t, g.pin.y + d.y * t)
            b.line(g.pin.x, g.pin.y, e.x, e.y).stroke(col).width(1.1f).tag("inside:$c")
            val out = (if (hitsBase) null else exit(v, nc)) ?: continue
            val o = g.dir(out, g.out, g.down)
            val tx = if (o.x > 0.02f) (SCREEN - e.x) / o.x else 9f
            val ty = if (o.y > 0) (0.97f - e.y) / o.y else if (o.y < 0) (e.y - 0.03f) / -o.y else 9f
            val q = min(tx, ty)
            val end = P(e.x + o.x * q, e.y + o.y * q)
            b.line(e.x, e.y, end.x, end.y).stroke(col).width(1.4f).tag("out:$c")
            if (tx <= ty && end.y in 0.31f..0.89f) b.rect(SCREEN, end.y - 0.017f, 0.045f, 0.034f).fill(col).noStroke()
        }
        b.points(body, closed = true).width(1.3f)
        lb.c(APEX.x, APEX.y + 0.13f, "A", 0.055f)
    }

    override fun handles(v: ParamValues) = source(v, Geo(v)).let { listOf(ParamHandle("ray", it.x, it.y)) }

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? {
        if (key != "ray") return null
        val g = Geo(v)
        val dx = g.pin.x - x; val dy = g.pin.y - y
        val c = dx * g.inward.x + dy * g.inward.y; val t = dx * g.up.x + dy * g.up.y
        if (c <= 0.01f) return null
        return mapOf("i" to degOf(atan2(t.toDouble(), c.toDouble())).coerceIn(0.0, 85.0))
    }
}

/** Çubuk mıknatıs: tek ya da birbirini çeken/iten iki mıknatıs; kutuplar değiştirilebilir, alan çizgisi sayısı ayarlanır. */
internal object MagnetModel : ParamModel(
    "sci.phys.bar_magnet", "Çubuk mıknatıs ve alan çizgileri", 1.6f, 1f,
    tags = listOf("mıknatıs", "manyetik alan", "kutup", "N", "S", "manyetizma", "itme", "çekme"),
) {
    const val ONE = "mag_one"
    const val ATTRACT = "mag_attract"
    const val REPEL = "mag_repel"
    const val FLIP = "mag_flip"

    override val defs = listOf(
        ParamDef("setup", "", "Düzen", ParamKind.TEXT, defaultText = ONE, choices = listOf(ONE, ATTRACT, REPEL)),
        ParamDef("flip", "", "Kutupları değiştir", ParamKind.TEXT, choices = listOf(FLIP)),
        ParamDef("lines", "N", "Alan çizgisi sayısı", ParamKind.INT, 6.0, 3.0, 10.0, 1.0),
    )

    override fun label(v: ParamValues): List<String> = emptyList()
    // çizgi sayısı fizik büyüklüğü değildir: taranmaz
    override fun sweepable(v: ParamValues): List<ParamDef> = emptyList()

    private const val CY = 0.5f

    /** Kutup: yeri ve işareti (+ N). */
    class Pole(val x: Float, val sign: Int)

    fun poles(v: ParamValues): List<Pole> {
        val f = if (v.text("flip").isEmpty()) 1 else -1
        return when (v.text("setup")) {
            ATTRACT -> listOf(Pole(0.28f, f), Pole(0.6f, -f), Pole(1.0f, f), Pole(1.32f, -f))
            REPEL -> listOf(Pole(0.28f, -f), Pole(0.6f, f), Pole(1.0f, f), Pole(1.32f, -f))
            else -> listOf(Pole(0.56f, f), Pole(1.04f, -f))
        }
    }

    /** Alan çizgileri, N'den S'ye yönlü. */
    fun fieldLines(poles: List<Pole>, m: Int): List<List<P>> {
        fun field(p: P): P {
            var x = 0f; var y = 0f
            for (q in poles) { val dx = p.x - q.x; val dy = p.y - CY; val d3 = (dx * dx + dy * dy).let { it * sqrt(it) }; x += q.sign * dx / d3; y += q.sign * dy / d3 }
            return P(x, y)
        }
        fun trace(from: Pole, angle: Float): Pair<List<P>, Boolean> {
            val pts = ArrayList<P>()
            var p = onCircle(from.x, CY, 0.03f, angle)
            pts += p
            repeat(900) {
                val e = field(p)
                if (hypot(e.x, e.y) < 1e-4f) return pts to false
                val u = unit(e.x * from.sign, e.y * from.sign)
                p = P(p.x + u.x * 0.01f, p.y + u.y * 0.01f)
                if (p.x < 0.02f || p.x > 1.58f || p.y < 0.02f || p.y > 0.98f) return pts to false
                pts += p
                if (poles.any { it.sign != from.sign && hypot(p.x - it.x, p.y - CY) < 0.03f }) return pts to true
            }
            return pts to false
        }
        val out = ArrayList<List<P>>()
        // açılar mıknatısın dışına bakan yönden ölçülür; varsayılan altılı dizi eski çizimdir
        val alphas = if (m == 6) listOf(0f, 26f, 52f, 80f, 112f, 148f) else List(m) { 150f * it / (m - 1) }
        for ((k, q) in poles.withIndex()) {
            val outward = if (k % 2 == 0) 180f else 0f
            for (a in alphas) for (s in if (a == 0f) listOf(1f) else listOf(1f, -1f)) {
                val (pts, closed) = trace(q, outward + s * a)
                // N'den çıkanların hepsi; S'den geriye izlenenlerin yalnız kutudan çıkanları (kapalılar zaten çizildi)
                if (q.sign > 0) out += pts else if (!closed) out += pts.reversed()
            }
        }
        return out
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val ps = poles(v)
        val mid = ps.map { it.x }.average().toFloat()
        val hw = if (ps.size == 2) 0.3f else 0.22f
        for (pts in fieldLines(ps, v["lines"].toInt())) {
            if (pts.size < 6) continue
            b.points(pts).width(0.9f).tag("field")
            // ok ucu: çizginin mıknatısların ortasına en yakın x'inde (kapalı çizgi) ya da ortasında
            val idx = pts.indices.minByOrNull { abs(pts[it].x - mid) + if (abs(pts[it].y - CY) < 0.12f) 5f else 0f } ?: continue
            val i = if (ps.size == 2 && abs(pts[idx].x - mid) < 0.05f) idx else pts.size / 2
            // mıknatısın kenarına düşen ok gövdenin altında yarım kalır: konmaz
            if (i < 1 || (abs(pts[i].y - CY) < 0.09f && ps.indices.step(2).any { abs(pts[i].x - (ps[it].x + ps[it + 1].x) / 2f) < hw + 0.01f })) continue
            val d = pts[i] - pts[i - 1]
            b.arrowHead(pts[i].x, pts[i].y, d.x, d.y, 0.035f, filled = true).fill(INK_COLOR).width(0.6f)
        }
        for (k in ps.indices step 2) {
            val c = (ps[k].x + ps[k + 1].x) / 2f
            for ((q, x) in listOf(ps[k] to c - hw, ps[k + 1] to c)) {
                b.rect(x, CY - 0.07f, hw, 0.14f).fill(if (q.sign > 0) "#E53935" else "#1E88E5").width(1.3f)
                lb.c(x + hw / 2f, CY, if (q.sign > 0) "N" else "S", 0.09f, "#FFFFFF").tag("pole")
            }
        }
    }
}

/** Basit devre: pil, ampul, anahtar. Kapalıyken I = V/R, P = V·I; ampul güce göre parlar, akım noktaları canlanır. */
internal object CircuitModel : ParamModel(
    "sci.phys.circuit", "Basit elektrik devresi", 1.4f, 1f,
    tags = listOf("devre", "pil", "ampul", "anahtar", "akım", "elektrik", "ohm", "güç", "formül"),
) {
    const val CLOSED = "circuit_closed"

    override val defs = listOf(
        ParamDef("switch", "", "Anahtar", ParamKind.TEXT, choices = listOf(CLOSED)),
        ParamDef("V", "V", "Pilin gerilimi", default = 6.0, min = 0.0, max = 24.0, step = 1.5, unit = "V"),
        ParamDef("R", "R", "Ampulün direnci", default = 3.0, min = 0.5, max = 100.0, step = 0.5, unit = "Ω"),
    )
    override val derived = listOf(
        Derived("I", "Akım", "A", "R") { it["V"] / it["R"] },
        Derived("P", "Güç", "W", "R") { it["V"] * it["V"] / it["R"] },
    )
    private fun closed(v: ParamValues) = v.text("switch").isNotEmpty()

    override fun label(v: ParamValues): List<String> {
        val i = v["V"] / v["R"]
        return if (closed(v)) listOf("I = V/R", "I = ${n(i)} A; P = ${n(v["V"] * i)} W") else listOf("V = ${n(v["V"])} V; R = ${n(v["R"])} Ω", "I = 0")
    }
    override fun steps(v: ParamValues): List<String> = if (closed(v)) stepsFor("I = V/R", v) + stepsFor("P = V²/R", v) else emptyList()
    override val labelSize = 0.055f

    /** Akım noktalarının bir aralık ilerleme süresi: akım büyüdükçe kısalır; açık devrede hareket yok. */
    override fun motionPeriod(v: ParamValues): Double? = if (closed(v) && v["V"] > 0) (2.0 * v["R"] / v["V"]).coerceIn(0.3, 10.0) else null

    private const val L = 0.18f
    private const val R = 1.22f
    private const val T = 0.26f
    private const val B = 0.84f

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val on = closed(v)
        val lampY = 0.55f
        b.poly(0.66f, T, L, T, L, B, 0.56f, B).width(1.3f)
        b.poly(0.74f, T, R, T, R, lampY - 0.09f).width(1.3f)
        b.poly(R, lampY + 0.09f, R, B, 0.84f, B).width(1.3f)
        // pil
        b.line(0.66f, T - 0.11f, 0.66f, T + 0.11f).width(1.4f)
        b.line(0.74f, T - 0.055f, 0.74f, T + 0.055f).width(3f)
        lb.c(0.6f, T + 0.1f, "+", 0.08f)
        lb.c(0.8f, T + 0.1f, "−", 0.08f)
        // ampul: parlaklık güçle artar
        val glow = if (on) (v["V"] * v["V"] / v["R"] / 24.0).coerceIn(0.0, 1.0).toFloat() else 0f
        if (glow > 0.01f) b.circle(R, lampY, 0.09f + 0.07f * glow).fill("#FFD54F").noStroke().alpha(0.25f + 0.5f * glow).tag("glow")
        b.circle(R, lampY, 0.09f).fill(if (glow > 0.01f) "#FFEB3B" else "#FFF6C2").width(1.3f).tag("lamp")
        val d = 0.09f * 0.7071f
        b.line(R - d, lampY - d, R + d, lampY + d).width(1.1f)
        b.line(R - d, lampY + d, R + d, lampY - d).width(1.1f)
        // anahtar
        if (on) b.line(0.56f, B, 0.84f, B).width(1.4f).tag("switch") else b.line(0.56f, B, 0.8f, B - 0.12f).width(1.4f).tag("switch")
        b.circle(0.56f, B, 0.016f).fill("#FFFFFF").width(1f)
        b.circle(0.84f, B, 0.016f).fill("#FFFFFF").width(1f)
        // akım yönü (+ uçtan dış devreye)
        b.arrowHead(L, 0.57f, 0f, 1f, 0.05f, filled = true).fill(INK_COLOR)
        lb.c(L - 0.07f, 0.54f, "I", 0.08f)
    }

    override fun drawMotion(b: VectorBuilder, lb: Lb, v: ParamValues, t: Double) {
        val path = listOf(P(0.66f, T), P(L, T), P(L, B), P(R, B), P(R, T), P(0.74f, T))
        val lens = path.zipWithNext { a, c -> dist(a, c) }
        val total = lens.sum()
        val count = 16
        val step = total / count
        val shift = ((t / motionPeriod(v)!!) % 1.0).toFloat()
        for (k in 0 until count) {
            var s = (k + shift) * step
            var i = 0
            while (i < lens.size - 1 && s > lens[i]) { s -= lens[i]; i++ }
            val p = lerp(path[i], path[i + 1], (s / lens[i]).coerceIn(0f, 1f))
            b.circle(p.x, p.y, 0.014f).fill(Sc.BLUE).noStroke().tag("charge")
        }
    }
}

/** Boyuna dalga: v = λ·f; sıkışma ve genleşmeler canlandırmada ilerler. Pencere 6 m'dir. */
internal object LongitudinalWaveModel : ParamModel(
    "sci.phys.longitudinal_wave", "Boyuna dalga", 2.2f, 0.8f,
    tags = listOf("dalga", "yay", "sıkışma", "genleşme", "ses", "dalga boyu", "frekans", "formül"),
) {
    override val defs = listOf(
        ParamDef("lambda", "λ", "Dalga boyu", default = 2.0, min = 1.0, max = 6.0, step = 0.5, unit = "m"),
        ParamDef("f", "f", "Frekans", default = 1.0, min = 0.1, max = 20000.0, step = 0.5, unit = "Hz"),
        ParamDef("a", "a", "Sıkışma miktarı", default = 0.66, min = 0.0, max = 0.9, step = 0.05),
    )
    override val derived = listOf(
        Derived("v", "Dalganın hızı", "m/s", "f") { it["lambda"] * it["f"] },
        Derived("T", "Periyot", "s", "f") { 1 / it["f"] },
    )
    override fun label(v: ParamValues) = listOf("v = λ·f", "v = ${n(v["lambda"] * v["f"])} m/s")
    override fun steps(v: ParamValues): List<String> = stepsFor("v = λ·f", v) + stepsFor("T = 1/f", v)
    override val labelSize = 0.055f
    override fun motionPeriod(v: ParamValues): Double = 1 / v["f"]

    private const val X0 = 0.12f
    private const val X1 = 2.12f
    private const val LEAD = 0.03f
    private const val WINDOW = 6.0

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val y = 0.4f
        val k = WINDOW / v["lambda"]
        val a = v["a"]
        val phase = v.time?.let { (it * v["f"]) % 1.0 } ?: 0.0
        b.hatch(X0, 0.62f, X0, 0.18f, side = -1f, gap = 0.05f, len = 0.04f)
        // uçlar sabit kalsın diye yer değiştirme iki uçta sıfıra iner
        b.coil(X0, y, X1, y, turns = 30, r = 0.13f, lead = LEAD, tilt = 0.12f) { s ->
            val edge = min(1.0, min(s, 1 - s) * 20.0)
            (s + edge * a / (2 * PI * k) * sin(2 * PI * (k * s - phase))).toFloat()
        }
        val lc = X1 - X0 - 2 * LEAD
        fun xs(s: Double) = X0 + LEAD + s.toFloat() * lc
        // sıkışma merkezleri: s = (j + ½ + faz)/k; genleşmeler yarım dalga boyu sonra
        val first = (0.5 + phase) / k
        val c1 = xs(first)
        if (a > 0.02) {
            if (first + 1 / k <= 1.0) {
                val c2 = xs(first + 1 / k)
                b.line(c1, 0.09f, c1, 0.25f).dashed().width(0.6f)
                b.line(c2, 0.09f, c2, 0.25f).dashed().width(0.6f)
                b.dim(c1, 0.13f, c2, 0.13f)
                lb.c((c1 + c2) / 2f, 0.07f, "λ", 0.08f).tag("lambda")
            }
            if (first <= 1.0) {
                b.line(c1, 0.56f, c1, 0.61f).width(0.7f).tag("compression")
                lb.c(max(c1, 0.2f), 0.66f, "sıkışma", 0.07f)
            }
            // genleşme yazısı sıkışmaya en az 0,4 uzak olana konur
            val rare = generateSequence(first + 0.5 / k) { it + 1 / k }.takeWhile { it <= 0.97 }.firstOrNull { abs(xs(it) - c1) > 0.4f }
            if (rare != null) {
                val r2 = xs(rare)
                b.line(r2, 0.56f, r2, 0.61f).width(0.7f).tag("rarefaction")
                lb.c(min(r2, 2.0f), 0.66f, "genleşme", 0.07f)
            }
        }
        b.vec(1.72f, 0.755f, 2.06f, 0.755f, 0.04f, width = 1f)
        lb.c(1.66f, 0.75f, "v", 0.06f)
    }
}

/** Termometre: °C, °F, K; laboratuvar, oda ve vücut ölçekleri. Tutamak: sıvının üst yüzeyi. */
object ThermometerModel : ParamModel(
    "sci.phys.thermometer", "Termometre", 0.5f, 1f,
    tags = listOf("sıcaklık", "derece", "ısı", "ölçüm", "celsius", "fahrenheit", "kelvin", "formül"),
) {
    const val C = "temp_c"
    const val F = "temp_f"
    const val K = "temp_k"
    private val RANGES = mapOf("range_lab" to (0.0 to 100.0), "range_room" to (-30.0 to 50.0), "range_body" to (35.0 to 42.0))

    override val defs = listOf(
        ParamDef("T", "T", "Sıcaklık", default = 63.0, min = -273.15, max = 1000.0, step = 1.0, unit = "°C"),
        ParamDef("unit", "", "Birim", ParamKind.TEXT, defaultText = C, choices = listOf(C, F, K)),
        ParamDef("range", "", "Ölçek", ParamKind.TEXT, defaultText = "range_lab", choices = RANGES.keys.toList()),
    )
    override val derived = listOf(
        Derived("F", "Fahrenheit", "°F", "T") { it["T"] * 1.8 + 32 },
        Derived("K", "Kelvin", "K", "T") { it["T"] + 273.15 },
    )
    override fun label(v: ParamValues): List<String> = emptyList()
    override fun steps(v: ParamValues): List<String> = when (v.text("unit")) {
        F -> listOf("F = 1,8·T + 32", "F = 1,8·${n(v["T"])} + 32", "F = ${n(v["T"] * 1.8 + 32)} °F")
        K -> listOf("K = T + 273,15", "K = ${n(v["T"])} + 273,15", "K = ${n(v["T"] + 273.15)} K")
        else -> emptyList()
    }
    /** Seçenek düğmesinin yazısı (birim ve aralık her dilde aynıdır); başka seçeneklerde null. */
    fun choiceText(c: String): String? = when (c) {
        C, F, K -> unitText(c)
        else -> RANGES[c]?.let { (a, b) -> "${n(a)} … ${n(b)} °C" }
    }

    override fun sweepRange(d: ParamDef, v: ParamValues): Pair<Double, Double> = range(v)
    private fun range(v: ParamValues) = RANGES[v.text("range")] ?: (0.0 to 100.0)
    override fun notes(v: ParamValues): List<String> { val (a, b) = range(v); return if (v["T"] < a || v["T"] > b) listOf("OUT_OF_SCALE") else emptyList() }

    private fun shownValue(t: Double, unit: String) = when (unit) { F -> t * 1.8 + 32; K -> t + 273.15; else -> t }
    private fun unitText(unit: String) = when (unit) { F -> "°F"; K -> "K"; else -> "°C" }

    private const val CX = 0.21f
    private const val LOW = 0.74f
    private const val HIGH = 0.14f

    private fun level(v: ParamValues): Float { val (a, b) = range(v); return (LOW - (LOW - HIGH) * ((v["T"] - a) / (b - a))).toFloat().coerceIn(HIGH - 0.03f, LOW + 0.04f) }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val unit = v.text("unit")
        val (lo, hi) = range(v)
        b.roundRect(CX - 0.07f, 0.04f, 0.14f, 0.8f, 0.07f).fill("#F7FBFE").width(1.2f)
        b.line(CX - 0.015f, 0.1f, CX - 0.015f, 0.8f).stroke("#B0BEC5").width(0.5f)
        b.line(CX + 0.015f, 0.1f, CX + 0.015f, 0.8f).stroke("#B0BEC5").width(0.5f)
        val y0 = level(v)
        b.rect(CX - 0.015f, y0, 0.03f, 0.84f - y0).fill(Sc.RED).noStroke().tag("fluid")
        b.circle(CX, 0.88f, 0.085f).fill(Sc.RED).width(1.2f)
        b.shine(CX, 0.88f, 0.085f)
        for (i in 0..20) {
            val y = LOW - i * 0.03f
            val major = i % 2 == 0
            b.line(CX + 0.03f, y, CX + if (major) 0.07f else 0.052f, y).width(if (major) 0.8f else 0.5f)
            if (i % 4 == 0) lb.t(CX + 0.09f, y - 0.018f, n(shownValue(lo + (hi - lo) * i / 20.0, unit), 1), 0.04f).tag("scale")
        }
        lb.t(CX + 0.09f, 0.025f, unitText(unit), 0.05f)
        val text = "${n(shownValue(v["T"], unit), 1)} ${unitText(unit)}"
        lb.t(CX + 0.1f, 0.87f, text, min(0.045f, 0.18f / Lb.wide(text, 1f)), Sc.RED).tag("reading")
    }

    override fun handles(v: ParamValues) = listOf(ParamHandle("T", CX, level(v)))

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? {
        if (key != "T") return null
        val (a, b) = range(v)
        val t = a + (b - a) * ((LOW - y) / (LOW - HIGH)).toDouble().coerceIn(0.0, 1.0)
        // küçük ölçekte 0,1, diğerlerinde 1 derecelik adım
        val step = if (b - a < 20) 10.0 else 1.0
        return mapOf("T" to Math.round(t * step) / step)
    }
}

/** U borulu manometre: gaz basıncı farkı ΔP = ρ·g·h, P = P₀ + ΔP. Tutamak: açık koldaki sıvı düzeyi. */
internal object ManometerModel : ParamModel(
    "sci.phys.manometer", "U borulu manometre", 1.3f, 1f,
    tags = listOf("basınç", "gaz basıncı", "u borusu", "sıvı", "ölçüm", "açık hava basıncı", "formül"),
) {
    override val defs = listOf(
        ParamDef("h", "h", "Sıvı düzeyleri arasındaki fark", default = 12.0, min = -10.0, max = 25.0, step = 1.0, unit = "cm"),
        ParamDef("rho", "ρ", "Sıvının yoğunluğu", default = 1000.0, min = 500.0, max = 13600.0, step = 100.0, unit = "kg/m³"),
        ParamDef("P0", "P₀", "Açık hava basıncı", default = 101.3, min = 0.0, max = 200.0, step = 1.0, unit = "kPa"),
        ParamDef("g", "g", "Yer çekimi ivmesi", default = 9.8, min = 0.1, max = 30.0, step = 0.1, unit = "m/s²", advanced = true),
    )
    /** Basınç farkı (kPa). */
    fun diff(v: ParamValues) = v["rho"] * v["g"] * v["h"] / 100.0 / 1000.0
    override val derived = listOf(
        Derived("ΔP", "Basınç farkı", "kPa", "h") { diff(it) },
        Derived("P", "Gazın basıncı", "kPa", "h") { it["P0"] + diff(it) },
    )
    override fun label(v: ParamValues) = listOf("P = P₀ + ρ·g·h", "ΔP = ${n(diff(v))} kPa; P = ${n(v["P0"] + diff(v))} kPa")
    override fun steps(v: ParamValues): List<String> = listOf(
        "ΔP = ρ·g·h", "ΔP = ${n(v["rho"])}·${n(v["g"])}·${n(v["h"] / 100, 4)} = ${n(diff(v) * 1000)} Pa", "P = P₀ + ΔP = ${n(v["P0"])} + ${n(diff(v))} = ${n(v["P0"] + diff(v))} kPa",
    )
    override val labelSize = 0.05f

    private const val CX = 0.8f
    private const val CY = 0.78f
    private const val RO = 0.2f
    private const val RI = 0.12f

    private fun left(v: ParamValues) = 0.5f + v.f("h") * 0.01f
    private fun right(v: ParamValues) = 0.5f - v.f("h") * 0.01f

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val lvlL = left(v); val lvlR = right(v)
        val fluid = if (v["rho"] >= 10000) "#B0BEC5" else Sc.LIQUID
        b.path(closed = true) {
            moveTo(CX - RO, lvlL); lineTo(CX - RO, CY)
            arcTo(CX, CY, RO, RO, 180f, -180f)
            lineTo(CX + RO, lvlR); lineTo(CX + RI, lvlR); lineTo(CX + RI, CY)
            arcTo(CX, CY, RI, RI, 0f, 180f)
            lineTo(CX - RI, lvlL)
        }.fill(fluid).noStroke().tag("fluid")
        val gas = "#FFF3E0"
        b.circle(0.27f, 0.36f, 0.18f).fill(gas).width(1.2f)
        b.rect(0.43f, 0.32f, CX - RI - 0.43f, 0.08f).fill(gas).noStroke()
        b.rect(CX - RO, 0.32f, RO - RI, lvlL - 0.32f).fill(gas).noStroke()
        // gaz tanecikleri: basınç arttıkça çoğalır (en çok 14)
        val spots = listOf(0.19f to 0.26f, 0.33f to 0.24f, 0.18f to 0.46f, 0.36f to 0.45f, 0.4f to 0.33f, 0.13f to 0.36f, 0.27f to 0.22f, 0.27f to 0.5f, 0.14f to 0.29f, 0.41f to 0.4f, 0.22f to 0.29f, 0.32f to 0.3f, 0.14f to 0.42f, 0.23f to 0.43f)
        val count = (6 + diff(v) * 1.2).toInt().coerceIn(2, spots.size)
        for ((x, y) in spots.take(count)) b.dot(x, y, 0.01f).tag("gas")
        b.path {
            moveTo(0.44f, 0.32f); lineTo(CX - RI, 0.32f); lineTo(CX - RI, CY)
            arcTo(CX, CY, RI, RI, 180f, -180f); lineTo(CX + RI, 0.2f)
        }.width(1.3f)
        b.path {
            moveTo(0.44f, 0.4f); lineTo(CX - RO, 0.4f); lineTo(CX - RO, CY)
            arcTo(CX, CY, RO, RO, 180f, -180f); lineTo(CX + RO, 0.2f)
        }.width(1.3f)
        b.line(CX - RO, lvlL, CX - RI, lvlL).width(0.8f)
        b.line(CX + RI, lvlR, CX + RO, lvlR).width(0.8f)
        if (abs(lvlL - lvlR) > 0.015f) {
            b.line(CX - RI, lvlL, 1.18f, lvlL).dashed().width(0.6f)
            b.line(CX + RO, lvlR, 1.18f, lvlR).dashed().width(0.6f)
            if (abs(lvlL - lvlR) > 0.08f) b.dim(1.13f, min(lvlR, lvlL), 1.13f, max(lvlL, lvlR))
            lb.c(1.21f, (lvlL + lvlR) / 2f, "h", 0.08f)
        }
        lb.c(0.27f, 0.36f, "Gaz", 0.07f)
        lb.c(CX + (RO + RI) / 2f, 0.16f, "P₀", 0.055f)
    }

    override fun handles(v: ParamValues) = listOf(ParamHandle("h", CX + (RO + RI) / 2f, right(v)))

    override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? =
        if (key != "h") null else mapOf("h" to Math.round(((0.5f - y) / 0.01f).toDouble()).toDouble().coerceIn(-10.0, 25.0))
}
