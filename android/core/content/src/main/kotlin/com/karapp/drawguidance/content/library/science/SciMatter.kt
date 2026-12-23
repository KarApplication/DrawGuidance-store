package com.karapp.drawguidance.content.library.science

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// v64 K13 (fen planı F5, F9): iş ve enerji, tork, dönme, kütle çekimi, akışkanlar, ısı ve gazlar.

private fun hill(x: Double, h: Double, h2: Double): Double = pick(x < 0.5, mix(h, 0.0, (1 - cos(2 * PI * x)) / 2), h2 * (1 - cos(2 * PI * (x - 0.5))) / 2)
private fun rampV(v: ParamValues, x: Double): Double = 2 * v["g"] * (v["h"] - hill(x, v["h"], v["h2"])) - 2 * v["g"] * v["h"] * v["q"] / 100 * x
internal object EnergyRampModel : SciModel("sci.phys.energy_ramp", "Enerji korunumu rampası", 1.8, 1.0, "enerji, potansiyel enerji, kinetik enerji, ray, sürtünme, ısı, formül") {
    override val defs = listOf(
        numP("h", "h", "Başlangıç yüksekliği", 20.0, 1.0, 100.0, 1.0, "m"), numP("h2", "h₂", "İkinci tepenin yüksekliği", 12.0, 0.0, 100.0, 1.0, "m"), numP("m", "m", "Kütle", 2.0, 0.1, 1000.0, 0.5, "kg"),
        numP("x", "x", "Yoldaki yer (0 başlangıç, 1 son)", 0.3, 0.0, 1.0, 0.05), numP("q", "q", "Yol boyunca ısıya dönüşen enerji", 0.0, 0.0, 60.0, 5.0, "%"), gravP(),
    )
    override fun label(v: ParamValues) = listOf("m·g·h = m·g·y + m·v²/2 + Q", "E = ${nm(v["m"] * v["g"] * v["h"], 1)} J; v = ${nm(sqrt(max(rampV(v, v["x"]), 0.0)))} m/s")
    override fun notes(v: ParamValues) = if (v["h2"] > v["h"] * (1 - v["q"] / 100)) listOf("TOO_LOW") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val top = max(v["h"], v["h2"]); val k = 0.5 / top; val gy = 0.92; val xy = ArrayList<Double>()
        for (i in span(81)) { val q = i.toDouble() / 80; xy.add(0.06 + 1.15 * q); xy.add(gy - k * hill(q, v["h"], v["h2"])) }
        val area = ArrayList<Double>(); for (z in xy) { area.add(z) }
        area.add(1.21); area.add(gy); area.add(0.06); area.add(gy)
        p.poly(area, true).fill(Sc.GROUND).noStroke(); p.poly(xy).wd(1.8); p.line(0.04, gy, 1.25, gy).wd(1.2)
        // ikinci tepeyi aşamıyorsa top tepeye varmadan durur
        var end = 1.0
        for (i in span(101)) { val q = i.toDouble() / 100; if (end == 1.0 && q > 0.01 && rampV(v, q) < 0) { end = q } }
        val x = min(if (v.time == null) v["x"] else end * (1 - cos(PI * md(tm(v), 6.0) / 6)) / 2, end)
        val y = hill(x, v["h"], v["h2"]); val e = v["g"] * v["h"]; val ep = v["g"] * y / e; val qh = v["q"] / 100 * x; val ek = max(1 - ep - qh, 0.0)
        p.circle(0.06 + 1.15 * x, gy - k * y - 0.035, 0.032).fill(Sc.RED).wd(1.0).tag("ball")
        val b = listOf(ep, ek, qh); val names = listOf("Ep", "Ek", "Q")
        for (i in span(3)) { val bx = 1.35 + 0.14 * i.toDouble(); p.rect(bx, gy - 0.5 * b[i], 0.1, 0.5 * b[i]).fill(listOf(Sc.BLUE, Sc.RED, Sc.ORANGE)[i]).wd(0.8).tag("bar:$i"); p.txt(bx + 0.05, gy + 0.045, names[i], 0.045) }
        p.line(1.33, gy, 1.76, gy).wd(1.2); p.line(1.33, gy - 0.5, 1.76, gy - 0.5).dashed().wd(0.6); p.txt(1.72, gy - 0.54, "E", 0.045)
    }
}

internal object WorkGraphModel : SciModel("sci.phys.work_graph", "Kuvvet–yol grafiği ve iş", 1.2, 1.0, "iş, kuvvet, yol, alan, güç, verim, grafik, formül") {
    override val defs = listOf(numP("F1", "F₁", "Baştaki kuvvet", 10.0, 0.0, 500.0, 5.0, "N"), numP("F2", "F₂", "Sondaki kuvvet", 30.0, 0.0, 500.0, 5.0, "N"), numP("x", "x", "Yol", 5.0, 0.5, 100.0, 0.5, "m"), numP("t", "t", "Süre", 4.0, 0.1, 600.0, 1.0, "s"), numP("eta", "η", "Verim", 80.0, 1.0, 100.0, 5.0, "%"))
    override val derived = listOf(Derived("W", "İş", "J", "x") { (it["F1"] + it["F2"]) * it["x"] / 2 }, Derived("P", "Güç", "W", "t") { (it["F1"] + it["F2"]) * it["x"] / 2 / it["t"] }, Derived("Eg", "Harcanan enerji", "J", "eta") { (it["F1"] + it["F2"]) * it["x"] / 2 / it["eta"] * 100 })
    override fun label(v: ParamValues) = listOf("W = (F₁ + F₂)·x/2;  P = W/t", "W = ${nm((v["F1"] + v["F2"]) * v["x"] / 2)} J; P = ${nm((v["F1"] + v["F2"]) * v["x"] / 2 / v["t"])} W")
    override fun steps(v: ParamValues) = st("W = (F₁ + F₂)·x/2", v)
    override fun paint(p: Pen, v: ParamValues) {
        val m = max(max(v["F1"], v["F2"]), 1.0); val a = 0.86 - 0.52 * v["F1"] / m; val b = 0.86 - 0.52 * v["F2"] / m
        p.poly(listOf(0.18, 0.86, 0.18, a, 1.0, b, 1.0, 0.86), true).fill("#BBDEFB").noStroke().tag("area"); p.line(0.18, a, 1.0, b).stroke(Sc.BLUE).wd(1.8)
        p.axes(0.18, 0.86, 0.94, 0.6, "x (m)", "F (N)"); p.line(1.0, b, 1.0, 0.86).dashed().wd(0.7)
        p.txt(0.09, a, "F₁", 0.048); p.txt(1.07, b, "F₂", 0.048); p.txt(0.59, 0.72, "W", 0.08, Sc.BLUE); p.txt(1.0, 0.92, nm(v["x"]), 0.045)
    }
    override fun grips(v: ParamValues): List<Grip> { val m = max(max(v["F1"], v["F2"]), 1.0); return listOf(Grip("F1", 0.18, 0.86 - 0.52 * v["F1"] / m), Grip("F2", 1.0, 0.86 - 0.52 * v["F2"] / m)) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> = mapOf(key to max(rnd((0.86 - y) / 0.52 * max(max(v["F1"], v["F2"]), 1.0)), 0.0))
}

private fun swT(v: ParamValues): Double = v["m2"] * v["g"] * v["d2"] - v["m1"] * v["g"] * v["d1"]
internal object SeesawModel : SciModel("sci.phys.seesaw", "Tahterevalli ve tork", 1.6, 0.9, "tahterevalli, tork, moment, denge, kütle merkezi, formül") {
    override val defs = listOf(numP("m1", "m₁", "Soldaki kütle", 30.0, 1.0, 200.0, 1.0, "kg"), numP("d1", "d₁", "Soldaki uzaklık", 2.0, 0.1, 5.0, 0.1, "m"), numP("m2", "m₂", "Sağdaki kütle", 40.0, 1.0, 200.0, 1.0, "kg"), numP("d2", "d₂", "Sağdaki uzaklık", 1.5, 0.1, 5.0, 0.1, "m"), gravP())
    override val derived = listOf(Derived("τ₁", "Soldaki tork", "N·m", "d1") { it["m1"] * it["g"] * it["d1"] }, Derived("τ₂", "Sağdaki tork", "N·m", "d2") { it["m2"] * it["g"] * it["d2"] }, Derived("xm", "Kütle merkezinin desteğe uzaklığı", "m", "d2") { (it["m2"] * it["d2"] - it["m1"] * it["d1"]) / (it["m1"] + it["m2"]) })
    override fun label(v: ParamValues) = listOf("τ = m·g·d;  m₁·d₁ = m₂·d₂", "τ₁ = ${nm(v["m1"] * v["g"] * v["d1"], 1)} N·m; τ₂ = ${nm(v["m2"] * v["g"] * v["d2"], 1)} N·m")
    override fun motionPeriod(v: ParamValues): Double? = if (abs(swT(v)) < 1e-6) null else 2.0
    override fun paint(p: Pen, v: ParamValues) {
        val full = pick(abs(swT(v)) < 1e-6, 0.0, pick(swT(v) > 0, 10.0, -10.0)); val a = rd(full * if (v.time == null) 1.0 else min(pw(md(tm(v), 2.0) / 1.4, 2.0), 1.0))
        val k = 0.62 / max(max(v["d1"], v["d2"]), 0.5); val y = 0.58; val c = cos(a); val s = sin(a)
        p.poly(listOf(0.8, y, 0.88, 0.8, 0.72, 0.8), true).fill(Sc.METAL).wd(1.2); p.hatch(0.68, 0.8, 0.92, 0.8)
        p.line(0.8 - 0.7 * c, y - 0.7 * s, 0.8 + 0.7 * c, y + 0.7 * s).wd(4.0).stroke("#8D6E63").tag("beam")
        for (i in span(2)) {
            val d = pick(i == 0, -v["d1"], v["d2"]) * k; val m = pick(i == 0, v["m1"], v["m2"]); val z = 0.1 + 0.02 * pw(m, 0.33); val x = 0.8 + d * c + s * z / 2; val yy = y + d * s - c * (z / 2 + 0.012)
            p.box(x, yy, z, z, sel(i == 0, "m₁", "m₂"), sel(i == 0, "#90CAF9", "#FFCC80")).tag(sel(i == 0, "m1", "m2"))
        }
        val cm = (v["m2"] * v["d2"] - v["m1"] * v["d1"]) / (v["m1"] + v["m2"]) * k; p.dot(0.8 + cm * c, y + cm * s, 0.016, Sc.RED); p.txt(0.8 + cm, y - 0.07, "KM", 0.045, Sc.RED)
        p.dim(0.8 - v["d1"] * k, 0.86, 0.8, 0.86, ""); p.dim(0.8, 0.86, 0.8 + v["d2"] * k, 0.86, ""); p.txt(0.8 - v["d1"] * k / 2, 0.83, "d₁", 0.042); p.txt(0.8 + v["d2"] * k / 2, 0.83, "d₂", 0.042)
    }
}

internal object GearsModel : SciModel("sci.phys.gears", "Dişli çarklar ve kasnak", 1.6, 1.0, "dişli, kasnak, kayış, dönme hızı, basit makine, oran, formül") {
    override val defs = listOf(optP("kind", "Bağlantı", listOf("gear_teeth", "gear_belt", "gear_cross")), intP("z1", "z₁", "1. çarkın diş sayısı", 12.0, 8.0, 40.0), intP("z2", "z₂", "2. çarkın diş sayısı", 24.0, 8.0, 40.0), numP("n1", "n₁", "1. çarkın dönme hızı", 60.0, 1.0, 600.0, 5.0, "1/min"), numP("M1", "M₁", "1. çarkın torku", 2.0, 0.1, 500.0, 0.5, "N·m"))
    override val derived = listOf(Derived("n₂", "2. çarkın dönme hızı", "1/min", "n1") { it["n1"] * it["z1"] / it["z2"] }, Derived("M₂", "2. çarkın torku", "N·m", "M1") { it["M1"] * it["z2"] / it["z1"] })
    override fun label(v: ParamValues) = listOf("z₁·n₁ = z₂·n₂;  M₂ = M₁·z₂/z₁", "n₂ = ${nm(v["n1"] * v["z1"] / v["z2"], 1)}; M₂ = ${nm(v["M1"] * v["z2"] / v["z1"])} N·m")
    override fun motionPeriod(v: ParamValues): Double? = 60 / v["n1"] * v["z2"]
    private fun wheel(p: Pen, x: Double, y: Double, r: Double, z: Int, rot: Double, teeth: Boolean, color: String) {
        val xy = ArrayList<Double>()
        for (i in span(z * 4)) { val a = rot + 2 * PI * (i.toDouble() - 0.5) / (4 * z).toDouble(); val q = pick(!teeth || i % 4 < 2, r + pick(teeth, 0.02, 0.0), r - 0.02); xy.add(x + q * cos(a)); xy.add(y + q * sin(a)) }
        p.poly(xy, true).fill(color).wd(1.1).tag("wheel"); p.circle(x, y, 0.03).fill("#FFFFFF").wd(1.0)
        p.line(x + 0.03 * cos(rot), y + 0.03 * sin(rot), x + r * 0.75 * cos(rot), y + r * 0.75 * sin(rot)).wd(1.6)
    }
    override fun paint(p: Pen, v: ParamValues) {
        val kind = v.text("kind"); val teeth = kind == "gear_teeth"; val z1 = v["z1"]; val z2 = v["z2"]; val k = min(pick(teeth, 0.62, 0.46) / (z1 + z2), 0.29 / max(z1, z2))
        val r1 = z1 * k; val r2 = z2 * k; val gap = pick(teeth, r1 + r2, r1 + r2 + 0.34); val x1 = 0.8 - (r1 + r2 + gap) / 2 + r1; val x2 = x1 + gap; val y = 0.6
        val a = 2 * PI * v["n1"] / 60 * tm(v); val s = pick(kind == "gear_belt", 1.0, -1.0)
        if (!teeth) {
            val w = asin((r2 - r1 * s) / gap); val c = cos(w); val t = sin(w)
            // üstteki ve alttaki dış (ya da çapraz) teğet
            p.line(x1 - r1 * t * s, y - r1 * c * s, x2 - r2 * t, y - r2 * c).wd(1.6).stroke("#5D4037").tag("belt"); p.line(x1 - r1 * t * s, y + r1 * c * s, x2 - r2 * t, y + r2 * c).wd(1.6).stroke("#5D4037").tag("belt")
        }
        wheel(p, x1, y, r1, z1.toInt(), a, teeth, "#90CAF9")
        wheel(p, x2, y, r2, z2.toInt(), s * a * z1 / z2 + pick(teeth, PI + PI / z2 * pick(z2.toInt() % 2 == 0, 1.0, 1.0), 0.0), teeth, "#FFCC80")
        p.txt(x1, y + r1 + 0.07, "z₁ = ${nm(z1)}", 0.045); p.txt(x2, min(y + r2 + 0.07, 0.96), "z₂ = ${nm(z2)}", 0.045)
        p.vec(x1 - 0.05, y - r1 - 0.045, x1 + 0.06, y - r1 - 0.045, ""); p.vec(x2 - 0.05 * s, y - r2 - 0.045, x2 + 0.06 * s, y - r2 - 0.045, "")
    }
}

internal object WheelAxleModel : SciModel("sci.phys.wheel_axle", "Çıkrık", 1.0, 1.0, "çıkrık, basit makine, silindir, kol, tork, formül") {
    override val defs = listOf(numP("G", "G", "Yük", 100.0, 1.0, 5000.0, 10.0, "N"), numP("r", "r", "Silindirin yarıçapı", 10.0, 1.0, 50.0, 1.0, "cm"), numP("R", "R", "Kolun uzunluğu", 30.0, 1.0, 100.0, 1.0, "cm"), numP("n", "n", "Tur sayısı", 3.0, 1.0, 50.0, 1.0))
    override val derived = listOf(Derived("F", "Kuvvet", "N", "G") { it["G"] * it["r"] / it["R"] }, Derived("h", "Yükün yükselmesi", "m", "n") { 2 * PI * it["r"] * it["n"] / 100 })
    override fun label(v: ParamValues) = listOf("F·R = G·r;  h = 2π·r·n", "F = ${nm(v["G"] * v["r"] / v["R"])} N; h = ${nm(2 * PI * v["r"] * v["n"] / 100)} m")
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val k = 0.3 / max(v["R"], v["r"]); val r = v["r"] * k; val R = v["R"] * k; val x = 0.48; val y = 0.5; val a = -PI / 5 + 2 * PI * md(tm(v), 6.0) / 6 * 2; val up = 0.12 * md(tm(v), 6.0) / 6
        p.circle(x, y, R).dotted().wd(0.7); p.circle(x, y, r).fill(Sc.WOOD).wd(1.3); p.dot(x, y)
        p.line(x, y, x + R * cos(a), y + R * sin(a)).wd(2.6).tag("arm"); p.circle(x + R * cos(a), y + R * sin(a), 0.022).fill(Sc.METAL).wd(1.1)
        p.vec(x + R * cos(a), y + R * sin(a), x + R * cos(a) - 0.16 * sin(a), y + R * sin(a) + 0.16 * cos(a), "F", Sc.RED)
        p.line(x - r, y, x - r, 0.83 - up).wd(1.1); p.box(x - r, 0.9 - up, 0.15, 0.13, "G").tag("load")
        p.txt(x - r / 2, y - 0.045, "r", 0.048); p.txt(x + R * 0.6 * cos(a) + 0.05 * sin(a), y + R * 0.6 * sin(a) - 0.05 * cos(a), "R", 0.048)
    }
}

internal object SkaterModel : SciModel("sci.phys.skater", "Açısal momentumun korunması", 1.3, 1.0, "açısal momentum, eylemsizlik momenti, açısal hız, buz pateni, dönme, formül") {
    override val defs = listOf(numP("M", "M", "Gövdenin eylemsizlik momenti", 1.5, 0.1, 20.0, 0.1, "kg·m²"), numP("m", "m", "Eldeki kütle (her biri)", 2.0, 0.0, 20.0, 0.5, "kg"), numP("r1", "r₁", "Kollar açıkken uzaklık", 0.8, 0.1, 1.5, 0.1, "m"), numP("r2", "r₂", "Kollar kapalıyken uzaklık", 0.2, 0.05, 1.5, 0.05, "m"), numP("w1", "ω₁", "Baştaki açısal hız", 3.0, 0.1, 20.0, 0.5, "rad/s"))
    private fun inert(v: ParamValues, r: Double): Double = v["M"] + 2 * v["m"] * r * r
    override fun label(v: ParamValues) = listOf("I₁·ω₁ = I₂·ω₂;  I = M + 2m·r²", "I₁ = ${nm(inert(v, v["r1"]))}; I₂ = ${nm(inert(v, v["r2"]))} kg·m²; ω₂ = ${nm(v["w1"] * inert(v, v["r1"]) / inert(v, v["r2"]))} rad/s")
    override fun motionPeriod(v: ParamValues): Double? = 2 * PI / v["w1"] * 2
    override fun paint(p: Pen, v: ParamValues) {
        val top = max(v["r1"], v["r2"])
        for (i in span(2)) {
            val r = pick(i == 0, v["r1"], v["r2"]); val w = v["w1"] * inert(v, v["r1"]) / inert(v, r); val x = 0.33 + 0.64 * i.toDouble(); val y = 0.6; val k = 0.24 / top
            val a = w * tm(v); val c = cos(a); val s = sin(a)
            p.oval(x, y, 0.29, 0.29).dotted().wd(0.6); p.oval(x, y, 0.09, 0.09).fill(Sc.BLOCK).wd(1.2)
            p.line(x - r * k * c, y - r * k * s, x + r * k * c, y + r * k * s).wd(2.2).tag("arms"); p.circle(x + r * k * c, y + r * k * s, 0.035).fill(Sc.BLUE).wd(1.0); p.circle(x - r * k * c, y - r * k * s, 0.035).fill(Sc.BLUE).wd(1.0)
            p.arc(x, y, 0.32, 0.32, -100.0, sc(w * 12, 10.0, 170.0)).stroke(Sc.RED).wd(1.4); val e = rd(-100 + sc(w * 12, 10.0, 170.0)); p.head(x + 0.32 * cos(e), y + 0.32 * sin(e), -sin(e), cos(e), Sc.RED)
            p.txt(x, 0.97, sel(i == 0, "ω₁", "ω₂") + " = ${nm(w)} rad/s", 0.045)
        }
    }
}

internal object GravityModel : SciModel("sci.phys.gravity", "Kütle çekim yasası", 1.6, 0.9, "kütle çekimi, newton, gezegen, ağırlık, formül") {
    override val defs = listOf(numP("m1", "m₁", "1. kütle", 5.97, 0.01, 2000.0, 1.0, "·10²⁴ kg"), numP("m2", "m₂", "2. kütle", 0.0735, 0.001, 2000.0, 0.1, "·10²⁴ kg"), numP("r", "r", "Merkezler arası uzaklık", 384.4, 5.0, 10000.0, 10.0, "·10⁶ m"))
    private fun force(v: ParamValues): Double = 6.674e-11 * v["m1"] * v["m2"] * 1e48 / pw(v["r"] * 1e6, 2.0)
    override fun label(v: ParamValues) = listOf("F = G·m₁·m₂/r²", "F = ${big(force(v))} N")
    override fun steps(v: ParamValues) = listOf("F = G·m₁·m₂/r²", "F = 6,67·10⁻¹¹·${nm(v["m1"])}·10²⁴·${nm(v["m2"], 4)}·10²⁴/(${nm(v["r"], 1)}·10⁶)²", "F = ${big(force(v))} N")
    override fun paint(p: Pen, v: ParamValues) {
        val a = sc(0.1 + 0.05 * ln(v["m1"] + 1) / 2.3, 0.05, 0.2); val b = sc(0.1 + 0.05 * ln(v["m2"] + 1) / 2.3, 0.05, 0.2); val y = 0.52
        p.circle(0.26, y, a).fill("#64B5F6").wd(1.2); p.circle(1.34, y, b).fill("#CFD8DC").wd(1.2); p.txt(0.26, y, "m₁"); p.txt(1.34, y, "m₂")
        p.vec(0.26 + a, y, 0.26 + a + 0.22, y, "F", Sc.RED); p.vec(1.34 - b, y, 1.34 - b - 0.22, y, "F", Sc.RED); p.dim(0.26, 0.82, 1.34, 0.82, ""); p.txt(0.8, 0.77, "r")
    }
}

/** Eliptik yörüngede [m] ortalama anomalisinden (radyan) dış merkezli anomali. */
private fun ecc(m: Double, e: Double): Double { var u = m; for (i in span(30)) { u = u - (u - e * sin(u) - m) / (1 - e * cos(u)) }; return u }
internal object KeplerModel : SciModel("sci.phys.kepler", "Kepler yasaları", 1.6, 1.0, "kepler, yörünge, elips, eşit alanlar, gezegen, periyot, formül") {
    override val defs = listOf(numP("a", "a", "Yarı büyük eksen", 1.0, 0.1, 50.0, 0.1, "au"), numP("e", "e", "Dış merkezlik", 0.5, 0.0, 0.85, 0.05), numP("M", "M", "Yıldızın kütlesi", 1.0, 0.1, 50.0, 0.1, "M☉"))
    override val derived = listOf(Derived("T", "Dolanma süresi", "d", "a") { 365.25 * sqrt(pw(it["a"], 3.0) / it["M"]) }, Derived("rmin", "En yakın uzaklık", "au", "e") { it["a"] * (1 - it["e"]) }, Derived("rmax", "En uzak uzaklık", "au", "e") { it["a"] * (1 + it["e"]) })
    override fun label(v: ParamValues) = listOf("T² = a³/M", "T = ${nm(365.25 * sqrt(pw(v["a"], 3.0) / v["M"]))} d")
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val e = v["e"]; val a = 0.62; val b = min(a * sqrt(1 - e * e), 0.38); val k = b / (a * sqrt(1 - e * e)); val ax = a * k; val cx = 0.8; val cy = 0.6; val fx = cx + ax * e
        p.oval(cx, cy, ax, b).wd(1.3).stroke(Sc.BLUE); p.line(cx - ax, cy, cx + ax, cy).dotted().wd(0.7)
        // eşit sürelerde taranan eşit alanlar: periyodun 1/12'si
        for (s in span(2)) {
            val m0 = pick(s == 0, -PI / 12, PI - PI / 12); val xy = ArrayList<Double>(); xy.add(fx); xy.add(cy)
            for (i in span(21)) { val u = ecc(m0 + PI / 6 * i.toDouble() / 20, e); xy.add(cx + ax * cos(u)); xy.add(cy - b * sin(u)) }
            p.poly(xy, true).fill(sel(s == 0, "#FFE082", "#A5D6A7")).wd(0.8).tag("area:$s")
        }
        p.circle(fx, cy, 0.05).fill("#FDD835").wd(1.0); val u = ecc(PI / 3 + 2 * PI * md(tm(v), 8.0) / 8, e)
        p.line(fx, cy, cx + ax * cos(u), cy - b * sin(u)).wd(0.7); p.circle(cx + ax * cos(u), cy - b * sin(u), 0.028).fill("#64B5F6").wd(1.0).tag("planet")
        p.txt(cx - ax / 2, cy + 0.05, "a")
    }
}

private fun orbR(v: ParamValues): Double = (v["R"] + v["h"]) * 1000
private const val GE: Double = 6.674e13
internal object SatelliteModel : SciModel("sci.phys.satellite", "Uydu yörüngesi ve kaçış hızı", 1.1, 1.0, "uydu, yörünge, kaçış hızı, dünya, periyot, formül") {
    override val defs = listOf(numP("M", "M", "Gezegenin kütlesi", 5.97, 0.01, 2000.0, 0.5, "·10²⁴ kg"), numP("R", "R", "Gezegenin yarıçapı", 6371.0, 500.0, 80000.0, 100.0, "km"), numP("h", "h", "Yükseklik", 400.0, 100.0, 100000.0, 100.0, "km"))
    override val derived = listOf(Derived("v", "Yörünge hızı", "km/s", "h") { sqrt(GE * it["M"] / orbR(it)) / 1000 }, Derived("T", "Dolanma süresi", "min", "h") { 2 * PI * sqrt(pw(orbR(it), 3.0) / (GE * it["M"])) / 60 }, Derived("vk", "Kaçış hızı", "km/s", "M") { sqrt(2 * GE * it["M"] / (it["R"] * 1000)) / 1000 })
    override fun label(v: ParamValues) = listOf("v = √(G·M/(R + h))", "v = ${nm(sqrt(GE * v["M"] / orbR(v)) / 1000)} km/s; T = ${nm(2 * PI * sqrt(pw(orbR(v), 3.0) / (GE * v["M"])) / 60, 1)} min")
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val r = 0.36; val g = sc(r * v["R"] / (v["R"] + v["h"]), 0.03, 0.345); val x = 0.55; val y = 0.59; val a = -PI / 4 - 2 * PI * md(tm(v), 6.0) / 6
        p.circle(x, y, r).dashed().wd(0.9); p.circle(x, y, g).fill("#64B5F6").wd(1.3); p.txt(x, y, "M", 0.07); p.line(x, y + 0.05, x, y + g).wd(0.7)
        val sx = x + r * cos(a); val sy = y + r * sin(a)
        p.vec(sx, sy, sx + 0.17 * sin(a), sy - 0.17 * cos(a), "v", Sc.RED); p.vec(sx, sy, sx - 0.12 * cos(a), sy - 0.12 * sin(a), "", Sc.GREEN); p.box(sx, sy, 0.06, 0.04, "", Sc.METAL).tag("sat")
    }
}

internal object BuoyancyModel : SciModel("sci.phys.buoyancy", "Yüzme, batma ve kaldırma kuvveti", 1.1, 1.0, "kaldırma kuvveti, arşimet, yoğunluk, yüzme, batma, askıda kalma, akışkan, formül") {
    override val defs = listOf(numP("rc", "ρc", "Cismin yoğunluğu", 600.0, 10.0, 12000.0, 50.0, "kg/m³"), numP("rs", "ρs", "Sıvının yoğunluğu", 1000.0, 100.0, 13600.0, 50.0, "kg/m³"), numP("V", "V", "Cismin hacmi", 2.0, 0.1, 100.0, 0.5, "dm³"), gravP())
    private fun sub(v: ParamValues): Double = min(v["rc"] / v["rs"], 1.0)
    override val derived = listOf(Derived("Vb", "Batan hacim", "dm³", "V") { it["V"] * min(it["rc"] / it["rs"], 1.0) }, Derived("Fk", "Kaldırma kuvveti", "N", "V") { it["rs"] * it["g"] * it["V"] / 1000 * min(it["rc"] / it["rs"], 1.0) }, Derived("G", "Ağırlık", "N", "V") { it["rc"] * it["g"] * it["V"] / 1000 })
    override fun label(v: ParamValues) = listOf("Fk = ρs·g·Vb", "Fk = ${nm(v["rs"] * v["g"] * v["V"] / 1000 * sub(v))} N; G = ${nm(v["rc"] * v["g"] * v["V"] / 1000)} N; Vb/V = ${nm(sub(v), 3)}", sel(v["rc"] < v["rs"], "Yüzer", sel(v["rc"] == v["rs"], "Askıda kalır", "Batar")))
    override fun paint(p: Pen, v: ParamValues) {
        val lv = 0.45; val s = 0.24; val sink = v["rc"] > v["rs"]; val top = pick(sink, 0.92 - s, pick(v["rc"] == v["rs"], 0.58, lv + s * sub(v) - s))
        p.rect(0.15, lv, 0.8, 0.47).fill(sel(v["rs"] > 10000, "#B0BEC5", Sc.LIQUID)).noStroke(); p.poly(listOf(0.15, 0.3, 0.15, 0.92, 0.95, 0.92, 0.95, 0.3)).wd(1.6); p.line(0.15, lv, 0.95, lv).stroke(Sc.LIQUID_DARK).wd(1.2)
        p.box(0.5, top + s / 2, s, s, "").op(0.92).tag("body")
        val f = min(1.0, v["rs"] / v["rc"]); val y = top + s / 2
        p.vec(0.45, y, 0.45, y - 0.2 * f, "Fk", Sc.BLUE); p.vec(0.55, y, 0.55, min(y + 0.2, 0.97), "G", Sc.RED)
        p.txt(0.82, 0.86, "ρs", 0.05); p.txt(0.56, top + s * 0.25, "ρc", 0.045)
    }
}

internal object LiquidPressureModel : SciModel("sci.phys.liquid_pressure", "Sıvı basıncı", 1.3, 1.0, "sıvı basıncı, derinlik, kap şekli, akışkan, formül") {
    override val defs = listOf(optP("kind", "Kabın şekli", listOf("vessel_straight", "vessel_wide", "vessel_narrow")), numP("h", "h", "Derinlik", 2.0, 0.1, 100.0, 0.1, "m"), numP("rho", "ρ", "Sıvının yoğunluğu", 1000.0, 500.0, 13600.0, 100.0, "kg/m³"), numP("S", "S", "Taban alanı", 0.5, 0.01, 20.0, 0.1, "m²"), gravP())
    override val derived = listOf(Derived("P", "Sıvı basıncı", "Pa", "h") { it["rho"] * it["g"] * it["h"] }, Derived("F", "Tabana etki eden kuvvet", "N", "S") { it["rho"] * it["g"] * it["h"] * it["S"] })
    override fun label(v: ParamValues) = listOf("P = h·ρ·g;  F = P·S", "P = ${nm(v["rho"] * v["g"] * v["h"], 0)} Pa; F = ${nm(v["rho"] * v["g"] * v["h"] * v["S"], 0)} N")
    override fun steps(v: ParamValues) = st("P = h·ρ·g", v) + st("F = h·ρ·g·S", v)
    override fun paint(p: Pen, v: ParamValues) {
        val d = pick(v.text("kind") == "vessel_wide", 0.16, pick(v.text("kind") == "vessel_narrow", -0.13, 0.0)); val y1 = 0.88; val y0 = 0.32; val l = 0.4; val r = 0.8; val t = 0.06 / (y1 - y0 + 0.06)
        p.poly(listOf(l, y1, l - d * (1 - t), y0, r + d * (1 - t), y0, r, y1), true).fill(Sc.LIQUID).noStroke()
        p.poly(listOf(l - d, y0 - 0.06, l, y1, r, y1, r + d, y0 - 0.06)).wd(1.8); p.line(l - d * (1 - t), y0, r + d * (1 - t), y0).stroke(Sc.LIQUID_DARK).wd(1.2)
        for (i in span(4)) { val q = (i.toDouble() + 0.6) / 4; val y = y0 + (y1 - y0) * q; val x = r + d * (1 - q) * (1 - t); p.vec(x, y, x + 0.18 * q, y, "", Sc.RED) }
        for (i in span(4)) { p.vec(l + 0.05 + 0.1 * i.toDouble(), y1 - 0.13, l + 0.05 + 0.1 * i.toDouble(), y1, "", Sc.RED) }
        p.dim(0.2, y0, 0.2, y1, ""); p.txt(0.14, 0.6, "h"); p.txt(0.6, 0.94, "S", 0.05)
    }
}

internal object SolidPressureModel : SciModel("sci.phys.solid_pressure", "Katı basıncı", 1.3, 0.9, "katı basıncı, ağırlık, yüzey alanı, formül") {
    override val defs = listOf(optP("kind", "Duruş", listOf("brick_flat", "brick_side")), numP("m", "m", "Kütle", 12.0, 0.1, 1000.0, 1.0, "kg"), numP("a", "a", "Uzunluk", 40.0, 1.0, 200.0, 5.0, "cm"), numP("b", "b", "Genişlik", 20.0, 1.0, 200.0, 5.0, "cm"), numP("c", "c", "Yükseklik", 10.0, 1.0, 200.0, 5.0, "cm"), gravP())
    private fun area(v: ParamValues): Double = pick(v.text("kind") == "brick_side", v["b"] * v["c"], v["a"] * v["b"]) / 10000
    override fun label(v: ParamValues) = listOf("P = F/S = m·g/S", "S = ${nm(area(v), 4)} m²; P = ${nm(v["m"] * v["g"] / area(v), 0)} Pa")
    override fun paint(p: Pen, v: ParamValues) {
        val side = v.text("kind") == "brick_side"; val w = pick(side, v["c"], v["a"]); val h = pick(side, v["a"], v["c"]); val k = min(0.62 / max(w + v["b"] * 0.4, 1.0), 0.42 / max(h + v["b"] * 0.25, 1.0)); val x = 0.65 - (w + v["b"] * 0.4) * k / 2; val y = 0.76
        val W = w * k; val H = h * k; val dx = v["b"] * k * 0.4; val dy = v["b"] * k * 0.25
        p.hatch(0.15, y, 1.15, y); p.rect(x, y - H, W, H).fill(Sc.BLOCK).wd(1.3).tag("front"); p.poly(listOf(x, y - H, x + dx, y - H - dy, x + W + dx, y - H - dy, x + W, y - H), true).fill("#FFE9BF").wd(1.2); p.poly(listOf(x + W, y - H, x + W + dx, y - H - dy, x + W + dx, y - dy, x + W, y), true).fill("#E0BC74").wd(1.2)
        p.vec(x + W / 2, y - H / 2, x + W / 2, 0.87, "", Sc.RED); p.txt(x + W / 2 + 0.06, 0.85, "mg", 0.045, Sc.RED)
    }
}

internal object HydraulicModel : SciModel("sci.phys.hydraulic", "Hidrolik kaldıraç (Pascal ilkesi)", 1.4, 1.0, "pascal, hidrolik, basınç, piston, akışkan, formül") {
    override val defs = listOf(numP("F1", "F₁", "Küçük pistona uygulanan kuvvet", 50.0, 1.0, 5000.0, 5.0, "N"), numP("S1", "S₁", "Küçük pistonun alanı", 10.0, 1.0, 500.0, 5.0, "cm²"), numP("S2", "S₂", "Büyük pistonun alanı", 100.0, 1.0, 5000.0, 10.0, "cm²"), numP("h1", "h₁", "Küçük pistonun inmesi", 20.0, 0.0, 100.0, 5.0, "cm"))
    override val derived = listOf(Derived("F₂", "Büyük pistondaki kuvvet", "N", "F1") { it["F1"] * it["S2"] / it["S1"] }, Derived("h₂", "Büyük pistonun yükselmesi", "cm", "h1") { it["h1"] * it["S1"] / it["S2"] })
    override fun label(v: ParamValues) = listOf("F₁/S₁ = F₂/S₂;  h₁·S₁ = h₂·S₂", "F₂ = ${nm(v["F1"] * v["S2"] / v["S1"])} N; h₂ = ${nm(v["h1"] * v["S1"] / v["S2"])} cm")
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val t = sqrt(v["S1"]) + sqrt(v["S2"]); val w1 = max(0.7 * sqrt(v["S1"]) / t, 0.08); val w2 = max(0.7 * sqrt(v["S2"]) / t, 0.08); val q = (1 - cos(2 * PI * md(tm(v), 4.0) / 4)) / 2 * 0.13
        val big1 = max(w1, w2); val d1 = pick(w1 <= w2, q, q * pw(w2 / w1, 2.0)); val d2 = pick(w1 <= w2, q * pw(w1 / big1, 2.0), q)
        val x1 = 0.15; val x2 = 1.25 - w2; val y1 = 0.5 + d1; val y2 = 0.5 - d2; val b = 0.92
        p.poly(listOf(x1, y1, x1, b, x2 + w2, b, x2 + w2, y2, x2, y2, x2, 0.8, x1 + w1, 0.8, x1 + w1, y1), true).fill(Sc.LIQUID).noStroke().tag("fluid")
        p.poly(listOf(x1, 0.34, x1, b, x2 + w2, b, x2 + w2, 0.34)).wd(1.6); p.poly(listOf(x1 + w1, 0.34, x1 + w1, 0.8, x2, 0.8, x2, 0.34)).wd(1.6)
        p.rect(x1, y1 - 0.05, w1, 0.05).fill(Sc.METAL).wd(1.1).tag("p1"); p.rect(x2, y2 - 0.05, w2, 0.05).fill(Sc.METAL).wd(1.1).tag("p2")
        p.vec(x1 + w1 / 2, y1 - 0.2, x1 + w1 / 2, y1 - 0.05, "", Sc.RED); p.txt(x1 + w1 / 2 + 0.06, y1 - 0.16, "F₁", 0.05, Sc.RED); p.vec(x2 + w2 / 2, y2 - 0.05, x2 + w2 / 2, y2 - 0.22, "", Sc.BLUE); p.txt(x2 + w2 / 2 + 0.06, y2 - 0.18, "F₂", 0.05, Sc.BLUE)
        p.txt(x1 + w1 / 2, 0.86, "S₁", 0.045); p.txt(x2 + w2 / 2, 0.86, "S₂", 0.045)
    }
}

internal object BarometerModel : SciModel("sci.phys.barometer", "Torricelli deneyi", 0.9, 1.0, "açık hava basıncı, torricelli, cıva, barometre, formül") {
    override val defs = listOf(numP("P0", "P₀", "Açık hava basıncı", 101.3, 0.0, 120.0, 1.0, "kPa"), numP("rho", "ρ", "Sıvının yoğunluğu", 13600.0, 800.0, 13600.0, 100.0, "kg/m³"), angP("a", "α", "Borunun eğimi", 0.0, 0.0, 40.0), gravP())
    override val derived = listOf(Derived("h", "Sıvı sütununun yüksekliği", "cm", "P0") { it["P0"] * 100000 / (it["rho"] * it["g"]) })
    override fun label(v: ParamValues) = listOf("P₀ = h·ρ·g", "h = ${nm(v["P0"] * 100000 / (v["rho"] * v["g"]), 1)} cm")
    override fun paint(p: Pen, v: ParamValues) {
        // ölçek: cıva için 100 cm = 0,6; başka sıvıda sütun ölçeklenir
        val cm = v["P0"] * 100000 / (v["rho"] * v["g"]); val k = 0.58 / max(cm * 1.25, 95.0); val h = cm * k; val a = rd(v["a"]); val y = 0.82; val x = 0.38; val L = 0.6; val hs = min(h / cos(a), L); val w = 0.028; val c = cos(a); val s = sin(a); val col = sel(v["rho"] > 10000, "#90A4AE", Sc.LIQUID_DARK)
        p.poly(listOf(0.14, y, 0.14, 0.95, 0.76, 0.95, 0.76, y), true).fill(col).noStroke(); p.poly(listOf(0.14, 0.74, 0.14, 0.95, 0.76, 0.95, 0.76, 0.74)).wd(1.6)
        p.poly(listOf(x - w, y + 0.06, x - w + L * s, y - L * c, x + w + L * s, y - L * c, x + w, y + 0.06), true).fill("#F5FBFF").wd(1.3)
        p.poly(listOf(x - w, y + 0.06, x - w + hs * s, y - hs * c, x + w + hs * s, y - hs * c, x + w, y + 0.06), true).fill(col).noStroke().tag("column")
        p.vec(0.22, 0.6, 0.22, y, "", Sc.RED); p.txt(0.15, 0.64, "P₀", 0.05, Sc.RED); p.line(x + hs * s, y - hs * c, 0.84, y - hs * c).dashed().wd(0.6); p.dim(0.84, y - hs * c, 0.84, y, ""); p.txt(0.79, y - hs * c / 2, "h")
    }
}

private fun bv2(v: ParamValues): Double = v["v1"] * v["S1"] / v["S2"]
internal object BernoulliModel : SciModel("sci.phys.bernoulli", "Bernoulli ilkesi (daralan boru)", 1.6, 1.0, "bernoulli, süreklilik, akışkan, hız, basınç, boru, formül") {
    override val defs = listOf(numP("S1", "S₁", "Geniş kesit", 40.0, 5.0, 100.0, 5.0, "cm²"), numP("S2", "S₂", "Dar kesit", 20.0, 5.0, 100.0, 5.0, "cm²"), numP("v1", "v₁", "Geniş kesitteki hız", 1.0, 0.1, 10.0, 0.1, "m/s"), numP("rho", "ρ", "Akışkanın yoğunluğu", 1000.0, 1.0, 2000.0, 50.0, "kg/m³"))
    override val derived = listOf(Derived("v₂", "Dar kesitteki hız", "m/s", "v1") { bv2(it) }, Derived("ΔP", "Basınç farkı", "Pa", "rho") { it["rho"] * (pw(bv2(it), 2.0) - pw(it["v1"], 2.0)) / 2 })
    override fun label(v: ParamValues) = listOf("S₁·v₁ = S₂·v₂;  P₁ + ρ·v₁²/2 = P₂ + ρ·v₂²/2", "v₂ = ${nm(bv2(v))} m/s; P₁ − P₂ = ${nm(v["rho"] * (pw(bv2(v), 2.0) - pw(v["v1"], 2.0)) / 2, 0)} Pa")
    override fun motionPeriod(v: ParamValues): Double? = 3.0
    override fun paint(p: Pen, v: ParamValues) {
        val m = max(sqrt(v["S1"]), sqrt(v["S2"])); val a = 0.17 * sqrt(v["S1"]) / m; val b = 0.17 * sqrt(v["S2"]) / m; val y = 0.7
        val up = listOf(0.05, y - a, 0.55, y - a, 0.75, y - b, 1.55, y - b); p.poly(up + listOf(1.55, y + b, 0.75, y + b, 0.55, y + a, 0.05, y + a), true).fill(Sc.LIQUID).noStroke(); p.poly(up).wd(1.6); p.poly(listOf(0.05, y + a, 0.55, y + a, 0.75, y + b, 1.55, y + b)).wd(1.6)
        // basınç boruları: dar kesitte basınç düşük (gösterim ölçeksizdir)
        val r = pw(a / b, 4.0); val h1 = 0.26 * min(r, 1.0); val h2 = 0.26 * min(1 / r, 1.0)
        for (i in span(2)) { val x = pick(i == 0, 0.32, 1.12); val t = y - pick(i == 0, a, b); val h = pick(i == 0, h1, h2); p.rect(x - 0.025, t - h, 0.05, h).fill(Sc.LIQUID).noStroke().tag("tube:$i"); p.line(x - 0.025, t, x - 0.025, 0.22).wd(1.2); p.line(x + 0.025, t, x + 0.025, 0.22).wd(1.2); p.txt(x + 0.07, t - h / 2, sel(i == 0, "P₁", "P₂"), 0.045) }
        val vmax = max(v["v1"], bv2(v)); p.vec(0.14, y, 0.14 + 0.3 * v["v1"] / vmax, y, "v₁", Sc.RED); p.vec(0.95, y, 0.95 + 0.3 * bv2(v) / vmax, y, "v₂", Sc.RED)
        // akışkan tanecikleri: iki kesitte hızları S ile ters orantılı
        val t1 = 0.65 / (b * b); val t2 = 0.85 / (a * a); val f = t1 / (t1 + t2) // geniş kesitte geçen sürenin payı ∝ S₁
        val fa = 0.65 * a * a / (0.65 * a * a + 0.85 * b * b) + 0 * f
        for (i in span(10)) { val q = md(i.toDouble() / 10 + md(tm(v), 3.0) / 3, 1.0); val x = pick(q < fa, 0.05 + 0.65 * q / fa, 0.7 + 0.85 * (q - fa) / (1 - fa)); p.dot(x, y + pick(i % 2 == 0, 0.5, -0.5) * min(a, b), 0.011, Sc.BLUE).tag("drop") }
    }
}

internal object TankOutflowModel : SciModel("sci.phys.tank_outflow", "Kaptan fışkıran su", 1.5, 1.0, "torricelli, fışkırma, akışkan, menzil, formül") {
    override val defs = listOf(numP("H", "H", "Su yüksekliği", 80.0, 5.0, 500.0, 5.0, "cm"), numP("h", "h", "Deliğin yüzeyden derinliği", 40.0, 1.0, 500.0, 5.0, "cm"), gravP())
    private fun dep(v: ParamValues): Double = min(v["h"], v["H"] * 0.98)
    override val derived = listOf(Derived("v", "Fışkırma hızı", "m/s", "h") { sqrt(2 * it["g"] * min(it["h"], it["H"] * 0.98) / 100) }, Derived("x", "Suyun düştüğü uzaklık", "cm", "h") { 2 * sqrt(min(it["h"], it["H"] * 0.98) * (it["H"] - min(it["h"], it["H"] * 0.98))) })
    override fun label(v: ParamValues) = listOf("v = √(2g·h);  x = 2√(h·(H − h))", "v = ${nm(sqrt(2 * v["g"] * dep(v) / 100))} m/s; x = ${nm(2 * sqrt(dep(v) * (v["H"] - dep(v))), 1)} cm")
    override fun paint(p: Pen, v: ParamValues) {
        val k = 0.62 / v["H"]; val y1 = 0.9; val y0 = y1 - 0.62; val yh = y0 + dep(v) * k; val x = 0.45; val H = y1 - yh; val r = 2 * sqrt(dep(v) * k * H)
        p.rect(0.12, y0, x - 0.12, 0.62).fill(Sc.LIQUID).noStroke(); p.poly(listOf(0.12, y0 - 0.07, 0.12, y1, x, y1, x, yh + 0.015)).wd(1.6); p.line(x, yh - 0.015, x, y0 - 0.07).wd(1.6); p.line(0.05, y1, 1.45, y1).wd(1.2)
        val xy = ArrayList<Double>(); for (i in span(31)) { val q = i.toDouble() / 30; xy.add(x + r * q); xy.add(yh + H * q * q) }
        p.poly(xy).stroke(Sc.LIQUID_DARK).wd(3.0).tag("jet"); p.vec(x, yh, x + 0.2, yh, "v", Sc.RED)
        p.dim(0.3, y0, 0.3, yh, ""); p.txt(0.35, (y0 + yh) / 2, "h"); p.dim(0.19, y0, 0.19, y1, ""); p.txt(0.235, 0.72, "H"); p.dim(x, 0.95, x + r, 0.95, "")
    }
}

internal object VesselsModel : SciModel("sci.phys.vessels", "Bileşik kaplar", 1.4, 1.0, "bileşik kaplar, sıvı, denge, yoğunluk, formül") {
    override val defs = listOf(numP("h1", "h₁", "Soldaki üst sıvının yüksekliği", 20.0, 0.0, 50.0, 1.0, "cm"), numP("r1", "ρ₁", "Üst sıvının yoğunluğu", 800.0, 100.0, 13000.0, 50.0, "kg/m³"), numP("r2", "ρ₂", "Alt sıvının yoğunluğu", 1000.0, 100.0, 13600.0, 50.0, "kg/m³"))
    override val derived = listOf(Derived("h₂", "Alt sıvının yükselmesi", "cm", "h1") { it["h1"] * it["r1"] / it["r2"] })
    override fun label(v: ParamValues) = listOf("h₁·ρ₁ = h₂·ρ₂", "h₂ = ${nm(v["h1"] * v["r1"] / v["r2"], 1)} cm")
    override fun notes(v: ParamValues) = if (v["r1"] >= v["r2"]) listOf("HEAVY_ON_TOP") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val h2 = v["h1"] * v["r1"] / v["r2"]; val k = min(0.42 / max(max(v["h1"], h2), 20.0), 0.02); val base = 0.68; val b = base; val a = b - h2 * k; val t = b - v["h1"] * k; val xs = listOf(0.28, 0.62, 1.0); val ws = listOf(0.09, 0.05, 0.13)
        p.rect(0.19, 0.82, 0.94, 0.1).fill(Sc.LIQUID).noStroke()
        for (i in span(3)) { val y = pick(i == 0, b, a); p.rect(xs[i] - ws[i], y, ws[i] * 2, 0.83 - y).fill(Sc.LIQUID).noStroke().tag("low:$i"); if (i == 0 && v["h1"] > 0) { p.rect(xs[0] - ws[0], t, ws[0] * 2, b - t).fill("#FFE082").noStroke().tag("top") } }
        p.poly(listOf(0.19, 0.22, 0.19, 0.92, 1.13, 0.92, 1.13, 0.22)).wd(1.5); p.poly(listOf(0.37, 0.22, 0.37, 0.82, 0.57, 0.82, 0.57, 0.22)).wd(1.5); p.poly(listOf(0.67, 0.22, 0.67, 0.82, 0.87, 0.82, 0.87, 0.22)).wd(1.5)
        p.line(0.12, b, 1.3, b).dashed().wd(0.7); p.dim(0.12, t, 0.12, b, ""); p.txt(0.07, (t + b) / 2, "h₁", 0.05); p.dim(1.22, a, 1.22, b, ""); p.txt(1.28, (a + b) / 2, "h₂", 0.05); p.txt(0.28, 0.87, "ρ₂", 0.045); p.txt(0.28, (t + b) / 2, "ρ₁", 0.045)
    }
}

internal object ExpansionModel : SciModel("sci.phys.expansion", "Isıl genleşme", 1.5, 0.9, "genleşme, ısı, sıcaklık, metal çubuk, sıvı, formül") {
    override val defs = listOf(optP("kind", "Genleşme türü", listOf("exp_length", "exp_area", "exp_volume")), numP("L", "L₀", "İlk boy, alan ya da hacim", 100.0, 1.0, 10000.0, 10.0), numP("a", "α", "Boyca genleşme katsayısı", 24.0, 0.5, 400.0, 1.0, "·10⁻⁶ 1/°C"), numP("dT", "Δt", "Sıcaklık değişimi", 100.0, -200.0, 1000.0, 10.0, "°C"))
    private fun mul(v: ParamValues): Double = pick(v.text("kind") == "exp_volume", 3.0, pick(v.text("kind") == "exp_area", 2.0, 1.0))
    private fun dl(v: ParamValues): Double = v["L"] * mul(v) * v["a"] * 1e-6 * v["dT"]
    override fun label(v: ParamValues) = listOf(sel(mul(v) == 1.0, "ΔL = L₀·α·Δt", sel(mul(v) == 2.0, "ΔS = S₀·2α·Δt", "ΔV = V₀·3α·Δt")), "Δ = ${nm(dl(v), 4)}; ${nm(v["L"] + dl(v), 3)}")
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val q = sc(v["dT"] / 600, -0.33, 1.0) * if (v.time == null) 1.0 else (1 - cos(2 * PI * md(tm(v), 4.0) / 4)) / 2; val hot = sel(q > 0.02, "#FFAB91", sel(q < -0.02, "#B3E5FC", Sc.METAL))
        if (mul(v) == 1.0) { val w = 0.95 + 0.3 * q; p.hatch(0.12, 0.72, 0.12, 0.38, -1.0); p.rect(0.12, 0.42, 0.95, 0.12).dashed().wd(0.8); p.rect(0.12, 0.56, w, 0.12).fill(hot).wd(1.3).tag("hot"); p.dim(0.12, 0.78, 1.07, 0.78, ""); p.txt(0.6, 0.83, "L₀"); p.txt(1.07 + 0.15 * q + 0.08, 0.48, "ΔL", 0.05, Sc.RED) }
        else if (mul(v) == 2.0) { val r = 0.22 + 0.07 * q; p.circle(0.42, 0.55, 0.22).dashed().wd(0.8); p.circle(1.05, 0.55, r).fill(hot).wd(1.3).tag("hot"); p.circle(1.05, 0.55, r * 0.5).fill("#FFFFFF").wd(1.2); p.circle(0.42, 0.55, 0.11).dashed().wd(0.8); p.vec(0.68, 0.55, 0.79, 0.55, "") }
        else { val y = 0.5 - 0.2 * q; p.rect(0.6, y, 0.3, 0.82 - y).fill(sel(q > 0.02, "#FFCDD2", Sc.LIQUID)).noStroke().tag("hot"); p.poly(listOf(0.6, 0.24, 0.6, 0.82, 0.9, 0.82, 0.9, 0.24)).wd(1.5); p.line(0.55, 0.5, 0.95, 0.5).dashed().wd(0.8); p.txt(1.02, 0.5, "V₀"); p.txt(1.02, 0.5 - pick(q >= 0, 0.09, -0.09), "ΔV", 0.05, Sc.RED) }
    }
}

internal object HeatTransferModel : SciModel("sci.phys.heat_transfer", "Isının yayılması", 1.4, 1.0, "ısı, iletim, konveksiyon, ışıma, ısı iletimi") {
    override val defs = listOf(optP("kind", "Yayılma yolu", listOf("heat_conduction", "heat_convection", "heat_radiation")), numP("k", "k", "Isı iletkenliği", 400.0, 0.02, 500.0, 10.0, "W/(m·K)"), numP("S", "S", "Kesit alanı", 10.0, 0.1, 1000.0, 5.0, "cm²"), numP("L", "L", "Uzunluk", 50.0, 1.0, 500.0, 5.0, "cm"), numP("dT", "ΔT", "Sıcaklık farkı", 80.0, 1.0, 1000.0, 10.0, "°C"))
    override fun shown(d: ParamDef, v: ParamValues) = d.key == "kind" || v.text("kind") == "heat_conduction"
    override fun label(v: ParamValues) = if (v.text("kind") == "heat_conduction") listOf("Q/t = k·S·ΔT/L", "Q/t = ${nm(v["k"] * v["S"] * 0.0001 * v["dT"] / (v["L"] / 100))} W") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    private fun flame(p: Pen, x: Double, y: Double) { p.smooth(listOf(x, y - 0.16, x + 0.06, y - 0.05, x + 0.04, y, x - 0.04, y, x - 0.06, y - 0.05), true).fill(Sc.FLAME_OUT).wd(0.9); p.smooth(listOf(x, y - 0.09, x + 0.03, y - 0.03, x, y - 0.005, x - 0.03, y - 0.03), true).fill(Sc.FLAME_IN).noStroke() }
    override fun paint(p: Pen, v: ParamValues) {
        val t = md(tm(v), 4.0) / 4; val kind = v.text("kind")
        if (kind == "heat_conduction") {
            for (i in span(12)) { val q = i.toDouble() / 12; p.rect(0.2 + 0.09 * i.toDouble(), 0.5, 0.09, 0.13).fill(listOf("#E53935", "#EF5350", "#F4744E", "#F78B55", "#FAA45F", "#FBBB70", "#FCCF86", "#FDDC9E", "#FEE7B8", "#FEEFCF", "#FFF5E1", "#FFFAF0")[i]).noStroke().op(1 - q * 0.05).tag("cell") }
            p.rect(0.2, 0.5, 1.08, 0.13).wd(1.3); flame(p, 0.26, 0.82); for (i in span(3)) { val x = 0.35 + 0.3 * md(i.toDouble() / 3 + t, 1.0) * 3; p.vec(x - 0.06, 0.44, x + 0.04, 0.44, "", Sc.RED) }
            p.dim(0.4, 0.7, 1.28, 0.7, ""); p.txt(0.84, 0.75, "L")
        } else if (kind == "heat_convection") {
            p.rect(0.4, 0.36, 0.6, 0.42).fill(Sc.LIQUID).noStroke(); p.poly(listOf(0.4, 0.28, 0.4, 0.78, 1.0, 0.78, 1.0, 0.28)).wd(1.6); flame(p, 0.7, 0.96)
            for (s in listOf(-1.0, 1.0)) { p.oval(0.7 + 0.145 * s, 0.57, 0.12, 0.16).dashed().wd(0.7); for (i in span(3)) { val a = 2 * PI * (i.toDouble() / 3 + t); val cx = 0.7 + 0.145 * s; p.head(cx - s * 0.12 * cos(a), 0.57 - 0.16 * sin(a), s * 0.12 * sin(a), -0.16 * cos(a), sel(cos(a) > 0, Sc.RED, Sc.BLUE)) } }
        } else {
            p.circle(0.3, 0.56, 0.14).fill("#FDD835").wd(1.2); p.rect(1.1, 0.3, 0.06, 0.52).fill("#546E7A").wd(1.2)
            for (i in span(5)) { val a = rd(-24 + 12 * i.toDouble()); val xy = ArrayList<Double>(); for (j in span(41)) { val q = 0.18 + 0.56 * j.toDouble() / 40; val w = 0.018 * sin(2 * PI * (q * 9 - t * 4)); xy.add(0.3 + q * cos(a) - w * sin(a)); xy.add(0.56 + q * sin(a) + w * cos(a)) }; p.poly(xy).stroke(Sc.RED).wd(1.1).tag("wave") }
        }
    }
}

private fun calT(v: ParamValues): Double = (v["m1"] * v["c1"] * v["t1"] + v["m2"] * v["c2"] * v["t2"]) / (v["m1"] * v["c1"] + v["m2"] * v["c2"])
internal object CalorimetryModel : SciModel("sci.phys.calorimetry", "Isı alışverişi ve denge sıcaklığı", 1.5, 1.0, "ısı, öz ısı, denge sıcaklığı, kalorimetre, karışım, formül") {
    override val defs = listOf(numP("m1", "m₁", "1. maddenin kütlesi", 200.0, 1.0, 10000.0, 10.0, "g"), numP("c1", "c₁", "1. maddenin öz ısısı", 4.18, 0.1, 10.0, 0.1, "J/(g·°C)"), numP("t1", "t₁", "1. maddenin sıcaklığı", 80.0, -50.0, 1000.0, 5.0, "°C"), numP("m2", "m₂", "2. maddenin kütlesi", 300.0, 1.0, 10000.0, 10.0, "g"), numP("c2", "c₂", "2. maddenin öz ısısı", 4.18, 0.1, 10.0, 0.1, "J/(g·°C)"), numP("t2", "t₂", "2. maddenin sıcaklığı", 20.0, -50.0, 1000.0, 5.0, "°C"))
    override val derived = listOf(Derived("td", "Denge sıcaklığı", "°C", "t1") { calT(it) }, Derived("Q", "Alınıp verilen ısı", "J", "m2") { abs(it["m2"] * it["c2"] * (calT(it) - it["t2"])) })
    override fun label(v: ParamValues) = listOf("m₁·c₁·(t₁ − td) = m₂·c₂·(td − t₂)", "td = ${nm(calT(v), 1)} °C; Q = ${nm(abs(v["m2"] * v["c2"] * (calT(v) - v["t2"])), 0)} J")
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val lo = min(v["t1"], v["t2"]) - 5; val hi = max(v["t1"], v["t2"]) + 5; val td = calT(v); val now = if (v.time == null) 6.0 else md(tm(v), 6.0)
        p.axes(0.62, 0.86, 0.82, 0.6, "t", "°C")
        p.graph(0.62, 0.86, 0.76, 0.54, 6.0, lo, hi, Sc.RED) { t -> td + (v["t1"] - td) * exp(-min(t, now) * 0.9) }.tag("c1"); p.graph(0.62, 0.86, 0.76, 0.54, 6.0, lo, hi, Sc.BLUE) { t -> td + (v["t2"] - td) * exp(-min(t, now) * 0.9) }.tag("c2")
        val yd = 0.86 - 0.54 * (td - lo) / (hi - lo); p.line(0.62, yd, 1.38, yd).dashed().wd(0.7); p.txt(0.55, yd, "td", 0.045)
        p.rect(0.12, 0.52, 0.3, 0.36).fill(Sc.LIQUID).noStroke(); p.poly(listOf(0.12, 0.4, 0.12, 0.88, 0.42, 0.88, 0.42, 0.4)).wd(1.8); p.poly(listOf(0.07, 0.4, 0.07, 0.93, 0.47, 0.93, 0.47, 0.4)).wd(1.2); p.box(0.27, 0.78, 0.13, 0.13, "", "#FFAB91"); p.line(0.33, 0.3, 0.33, 0.62).stroke(Sc.RED).wd(2.0)
    }
}

private const val HEAT_PTS: Int = 6
/** Isıtma eğrisinin köşeleri (toplam ısı kJ, sıcaklık): buz, erime, su, kaynama, buhar. */
private fun heatPts(v: ParamValues): List<Double> {
    val m = v["m"] / 1000; val q1 = m * 2.1 * (0 - v["t0"]); val q2 = q1 + m * 334; val q3 = q2 + m * 4.18 * 100; val q4 = q3 + m * 2260; val q5 = q4 + m * 2.0 * 20
    return listOf(0.0, v["t0"], q1, 0.0, q2, 0.0, q3, 100.0, q4, 100.0, q5, 120.0)
}
private fun heatT(v: ParamValues, q: Double): Double { val a = heatPts(v); for (i in span(HEAT_PTS - 1)) { if (q <= a[i * 2 + 2]) { return a[i * 2 + 1] + (a[i * 2 + 3] - a[i * 2 + 1]) * (q - a[i * 2]) / max(a[i * 2 + 2] - a[i * 2], 1e-9) } }; return 120.0 }
internal object HeatingCurveModel : SciModel("sci.phys.heating_curve", "Isı ve hâl değişimi grafiği", 1.6, 1.0, "hâl değişimi, erime, kaynama, ısıtma eğrisi, buz, buhar, sıcaklık, formül") {
    override val defs = listOf(numP("m", "m", "Buzun kütlesi", 100.0, 1.0, 5000.0, 10.0, "g"), numP("t0", "t₀", "Başlangıç sıcaklığı", -20.0, -50.0, -1.0, 1.0, "°C"), numP("P", "P", "Isıtıcının gücü", 500.0, 10.0, 5000.0, 50.0, "W"))
    override val derived = listOf(Derived("Qe", "Erime ısısı", "kJ", "m") { it["m"] * 0.334 }, Derived("Qk", "Kaynama ısısı", "kJ", "m") { it["m"] * 2.26 }, Derived("t", "Toplam süre", "s", "P") { heatPts(it)[10] * 1000 / it["P"] })
    override fun label(v: ParamValues) = listOf("Q = m·c·Δt;  Q = m·L", "Q = ${nm(heatPts(v)[10], 1)} kJ; t = ${nm(heatPts(v)[10] * 1000 / v["P"], 0)} s")
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val a = heatPts(v); val lo = -50.0; val hi = 130.0; val x0 = 0.2; val y0 = 0.9; val w = 1.3; val h = 0.56
        // yatay eksen: bölümler okunsun diye karekök ölçekli genişlikler
        val ws = ArrayList<Double>(); var sum = 0.0; for (i in span(5)) { val z = sqrt(max(a[i * 2 + 2] - a[i * 2], 0.0)); ws.add(z); sum = sum + z }
        val xy = ArrayList<Double>(); var x = x0; for (i in span(HEAT_PTS)) { xy.add(x); xy.add(y0 - h * (a[i * 2 + 1] - lo) / (hi - lo)); if (i < 5) { x = x + w * ws[i] / sum } }
        p.axes(x0, y0, 1.36, 0.6, "Q", "t (°C)")
        for (t in listOf(0.0, 100.0)) { val y = y0 - h * (t - lo) / (hi - lo); p.line(x0, y, x0 + w, y).dotted().wd(0.6); p.txt(x0 - 0.07, y, nm(t), 0.042) }
        p.poly(xy).stroke(Sc.RED).wd(1.8).tag("curve")
        for (i in span(5)) { p.txt((xy[i * 2] + xy[i * 2 + 2]) / 2 + pick(i % 2 == 0, 0.05, 0.0), (xy[i * 2 + 1] + xy[i * 2 + 3]) / 2 + 0.055, listOf("katı", "erime", "sıvı", "kaynama", "gaz")[i], 0.04) }
        val q = if (v.time == null) 0.3 else md(tm(v), 8.0) / 8; var s = q * sum; var i = 0; while (i < 4 && s > ws[i]) { s = s - ws[i]; i = i + 1 }
        val r = s / max(ws[i], 1e-9); p.dot(mix(xy[i * 2], xy[i * 2 + 2], r), mix(xy[i * 2 + 1], xy[i * 2 + 3], r), 0.02, Sc.BLUE).tag("now")
    }
}

internal object GasPistonModel : SciModel("sci.phys.gas_piston", "İdeal gaz ve piston", 1.2, 1.0, "ideal gaz, basınç, hacim, sıcaklık, mol, boyle, charles, gay lussac, piston, formül") {
    override val defs = listOf(numP("n", "n", "Mol sayısı", 1.0, 0.1, 10.0, 0.1, "mol"), numP("T", "T", "Sıcaklık", 300.0, 50.0, 1500.0, 10.0, "K"), numP("V", "V", "Hacim", 24.6, 1.0, 100.0, 1.0, "L"))
    override val derived = listOf(Derived("P", "Basınç", "atm", "V") { it["n"] * 0.08206 * it["T"] / it["V"] })
    override fun label(v: ParamValues) = listOf("P·V = n·R·T", "P = ${nm(v["n"] * 0.08206 * v["T"] / v["V"])} atm")
    override fun steps(v: ParamValues) = listOf("P = n·R·T/V", "P = ${nm(v["n"])}·0,082·${nm(v["T"])}/${nm(v["V"])}", "P = ${nm(v["n"] * 0.08206 * v["T"] / v["V"])} atm")
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val h = 0.08 + 0.5 * v["V"] / 100; val b = 0.92; val x0 = 0.3; val x1 = 0.8; val t = tm(v) * sqrt(v["T"] / 300); val n = sc(rnd(v["n"] * 12), 4.0, 60.0).toInt()
        p.rect(x0, b - h, x1 - x0, h).fill(sel(v["T"] > 400, "#FFE0D6", "#E3F2FD")).noStroke(); p.poly(listOf(x0, 0.24, x0, b, x1, b, x1, 0.24)).wd(1.8)
        for (i in span(n)) { val k = i.toDouble(); val a = md(k * 0.618, 1.0); val c = md(k * 0.7548, 1.0); val vx = 0.35 * cos(k * 2.4); val vy = 0.35 * sin(k * 2.4); val X = 1 - abs(1 - md(a * 2 + vx * t, 2.0)); val Y = 1 - abs(1 - md(c * 2 + vy * t, 2.0)); p.dot(x0 + 0.02 + (x1 - x0 - 0.04) * X, b - 0.02 - (h - 0.04) * Y, 0.011, Sc.BLUE).tag("mol") }
        p.rect(x0 + 0.004, b - h - 0.05, x1 - x0 - 0.008, 0.05).fill(Sc.METAL).wd(1.2).tag("piston"); p.line(0.55, b - h - 0.05, 0.55, b - h - 0.14).wd(2.4)
        p.dim(0.22, b - h, 0.22, b, ""); p.txt(0.16, b - h / 2, "V"); p.txt(0.95, 0.52, "P", 0.06); p.arc(0.95, 0.68, 0.1, 0.1, 150.0, 240.0).wd(1.2); val a = rd(150 + 240 * sc(v["n"] * 0.08206 * v["T"] / v["V"] / 5, 0.0, 1.0)); p.vec(0.95, 0.68, 0.95 + 0.085 * cos(a), 0.68 + 0.085 * sin(a), "", Sc.RED)
    }
}

internal object PvDiagramModel : SciModel("sci.phys.pv_diagram", "Basınç–hacim diyagramı", 1.3, 1.0, "termodinamik, izotermal, izobar, izokor, adyabatik, iş, basınç hacim, formül") {
    override val defs = listOf(optP("kind", "Süreç", listOf("pv_isothermal", "pv_isobaric", "pv_isochoric", "pv_adiabatic")), numP("P1", "P₁", "İlk basınç", 200.0, 10.0, 2000.0, 10.0, "kPa"), numP("V1", "V₁", "İlk hacim", 2.0, 0.1, 100.0, 0.5, "L"), numP("V2", "V₂", "Son hacim", 5.0, 0.1, 100.0, 0.5, "L"), numP("P2", "P₂", "Son basınç", 80.0, 10.0, 2000.0, 10.0, "kPa"))
    override fun shown(d: ParamDef, v: ParamValues) = if (v.text("kind") == "pv_isochoric") d.key != "V2" else d.key != "P2"
    private fun pr(v: ParamValues, x: Double): Double { val k = v.text("kind"); return pick(k == "pv_isothermal", v["P1"] * v["V1"] / x, pick(k == "pv_adiabatic", v["P1"] * pw(v["V1"] / x, 1.4), v["P1"])) }
    private fun work(v: ParamValues): Double { val k = v.text("kind"); return pick(k == "pv_isochoric", 0.0, pick(k == "pv_isobaric", v["P1"] * (v["V2"] - v["V1"]), pick(k == "pv_isothermal", v["P1"] * v["V1"] * ln(v["V2"] / v["V1"]), (v["P1"] * v["V1"] - pr(v, v["V2"]) * v["V2"]) / 0.4))) }
    override fun label(v: ParamValues): List<String> { val k = v.text("kind"); return listOf(sel(k == "pv_isothermal", "W = P₁·V₁·ln(V₂/V₁)", sel(k == "pv_isobaric", "W = P·ΔV", sel(k == "pv_isochoric", "W = 0", "P₁·V₁^γ = P₂·V₂^γ;  γ = 1,4"))), "W = ${nm(work(v), 1)} J; P₂ = ${nm(pick(k == "pv_isochoric", v["P2"], pr(v, v["V2"])), 1)} kPa") }
    override fun paint(p: Pen, v: ParamValues) {
        val iso = v.text("kind") == "pv_isochoric"; val v2 = pick(iso, v["V1"], v["V2"]); val p2 = pick(iso, v["P2"], pr(v, v2)); val vm = max(v["V1"], v2) * 1.15; val pm = max(v["P1"], p2) * 1.15; val x0 = 0.18; val y0 = 0.88; val w = 1.0; val h = 0.62
        val xy = ArrayList<Double>(); for (i in span(61)) { val q = i.toDouble() / 60; val x = mix(v["V1"], v2, q); xy.add(x0 + w * x / vm); xy.add(y0 - h * pick(iso, mix(v["P1"], p2, q), pr(v, x)) / pm) }
        if (!iso) { p.poly(xy + listOf(x0 + w * v2 / vm, y0, x0 + w * v["V1"] / vm, y0), true).fill("#FFE0B2").noStroke().tag("work") }
        p.axes(x0, y0, w + 0.06, h + 0.04, "V", "P"); p.poly(xy).stroke(Sc.RED).wd(1.8).tag("path"); p.dot(xy[0], xy[1], 0.018); p.dot(xy[120], xy[121], 0.018); p.txt(xy[0] + 0.05, xy[1] - 0.04, "1", 0.05); p.txt(xy[120] + 0.05, xy[121] - 0.04, "2", 0.05)
        if (abs(xy[120] - xy[0]) + abs(xy[121] - xy[1]) > 0.1) { p.head(xy[60], xy[61], xy[62] - xy[58], xy[63] - xy[59], Sc.RED) }
    }
}

internal object CarnotModel : SciModel("sci.phys.carnot", "Carnot çevrimi", 1.5, 1.0, "carnot, ısı makinesi, verim, termodinamik, çevrim, formül") {
    override val defs = listOf(numP("Th", "Th", "Sıcak kaynağın sıcaklığı", 500.0, 100.0, 3000.0, 10.0, "K"), numP("Tc", "Tc", "Soğuk kaynağın sıcaklığı", 300.0, 1.0, 2900.0, 10.0, "K"), numP("Qh", "Qh", "Alınan ısı", 1000.0, 1.0, 100000.0, 50.0, "J"))
    private fun eff(v: ParamValues): Double = max(1 - v["Tc"] / v["Th"], 0.0)
    override fun label(v: ParamValues) = listOf("η = 1 − Tc/Th", "η = ${nm(eff(v) * 100, 1)} %; W = ${nm(v["Qh"] * eff(v), 1)} J; Qc = ${nm(v["Qh"] * (1 - eff(v)), 1)} J")
    override fun notes(v: ParamValues) = if (v["Tc"] >= v["Th"]) listOf("COLD_HOTTER") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val x0 = 0.14; val y0 = 0.88; val a = 0.2 + 0.0 * eff(v); val g = 1.4
        // gösterim oranı: T oranı 0,45–0,95 arasına sıkıştırılır (çok geniş çevrim çizilemez)
        val r = sc(v["Tc"] / v["Th"], 0.62, 0.96); val va = a; val vb = 0.36; val vc = vb * pw(1 / r, 1 / (g - 1)); val vd = va * pw(1 / r, 1 / (g - 1)); val c = 0.6 * va; val xm = vc * 1.08
        val xy = ArrayList<Double>()
        for (i in span(80)) { val k = i / 20; val q = md(i.toDouble(), 20.0) / 20; val x = pick(k == 0, mix(va, vb, q), pick(k == 1, mix(vb, vc, q), pick(k == 2, mix(vc, vd, q), mix(vd, va, q)))); val pr = pick(k == 0, c / x, pick(k == 1, c / vb * pw(vb / x, g), pick(k == 2, c * r / x, c / va * pw(va / x, g)))); xy.add(x0 + 0.78 * x / xm); xy.add(y0 - pr) }
        p.poly(xy, true).fill("#FFF3E0").stroke(Sc.RED).wd(1.7).tag("cycle"); p.axes(x0, y0, 0.86, 0.66, "V", "P")
        for (i in span(4)) { p.dot(xy[i * 40], xy[i * 40 + 1], 0.014); p.txt(xy[i * 40] + 0.03, xy[i * 40 + 1] - 0.045, "${i + 1}", 0.045) }
        val j = (md(tm(v), 6.0) / 6 * 80).toInt(); p.dot(xy[min(j, 79) * 2], xy[min(j, 79) * 2 + 1], 0.02, Sc.BLUE)
        p.box(1.28, 0.3, 0.32, 0.1, "Th", "#FFAB91"); p.box(1.28, 0.9, 0.32, 0.1, "Tc", "#B3E5FC"); p.circle(1.24, 0.6, 0.075).fill("#ECEFF1").wd(1.2); p.vec(1.24, 0.35, 1.24, 0.525, "", Sc.RED); p.txt(1.18, 0.43, "Qh", 0.04); p.vec(1.24, 0.675, 1.24, 0.85, "", Sc.BLUE); p.txt(1.18, 0.76, "Qc", 0.04); p.vec(1.315, 0.6, 1.42, 0.6, "W")
    }
}

internal object ElevatorModel : SciModel("sci.phys.elevator", "Asansörde görünür ağırlık", 1.0, 1.0, "asansör, görünür ağırlık, ivme, newton, dinamik, formül") {
    override val defs = listOf(numP("m", "m", "Kütle", 60.0, 1.0, 500.0, 5.0, "kg"), numP("a", "a", "Asansörün ivmesi (yukarı artı)", 2.0, -9.8, 10.0, 0.5, "m/s²"), gravP())
    override val derived = listOf(Derived("N", "Tartının gösterdiği kuvvet", "N", "a") { max(it["m"] * (it["g"] + it["a"]), 0.0) })
    override fun label(v: ParamValues) = listOf("N = m·(g + a)", "N = ${nm(max(v["m"] * (v["g"] + v["a"]), 0.0), 1)} N; m·g = ${nm(v["m"] * v["g"], 1)} N")
    override fun steps(v: ParamValues) = st("N = m·(g + a)", v)
    override fun motionPeriod(v: ParamValues): Double? = if (v["a"] == 0.0) null else 3.0
    override fun paint(p: Pen, v: ParamValues) {
        val q = pw(md(tm(v), 3.0) / 3, 2.0) * 0.08 * pick(v["a"] > 0, -1.0, 1.0); val y = 0.6 + q
        p.line(0.45, 0.2, 0.45, y - 0.28).wd(1.4); p.rect(0.22, y - 0.28, 0.46, 0.56).fill("#ECEFF1").wd(1.6).tag("cabin"); p.rect(0.32, y + 0.23, 0.26, 0.035).fill(Sc.METAL).wd(1.1)
        p.circle(0.45, y - 0.13, 0.05).fill("#FFE0B2").wd(1.1); p.line(0.45, y - 0.08, 0.45, y + 0.09).wd(1.6); p.line(0.45, y - 0.03, 0.38, y + 0.05).wd(1.3); p.line(0.45, y - 0.03, 0.52, y + 0.05).wd(1.3); p.line(0.45, y + 0.09, 0.4, y + 0.23).wd(1.5); p.line(0.45, y + 0.09, 0.5, y + 0.23).wd(1.5)
        val k = 0.18 / (v["m"] * (v["g"] + 10)); p.vec(0.34, y + 0.2, 0.34, y + 0.2 - v["m"] * (v["g"] + v["a"]) * k * 1.4, "N", Sc.BLUE); p.vec(0.58, y - 0.05, 0.58, y - 0.05 + v["m"] * v["g"] * k * 1.4, "", Sc.RED); p.txt(0.63, y + 0.1, "mg", 0.045, Sc.RED)
        if (v["a"] != 0.0) { p.vec(0.82, 0.6, 0.82, 0.6 - 0.02 * v["a"] - pick(v["a"] > 0, 0.03, -0.03), "a", Sc.GREEN) }
    }
}

internal val SCI_MATTER: List<ParamModel> = listOf(
    ElevatorModel, EnergyRampModel, WorkGraphModel, SeesawModel, GearsModel, WheelAxleModel, SkaterModel, GravityModel, KeplerModel, SatelliteModel,
    BuoyancyModel, SolidPressureModel, LiquidPressureModel, HydraulicModel, BarometerModel, BernoulliModel, TankOutflowModel, VesselsModel,
    ExpansionModel, HeatTransferModel, CalorimetryModel, HeatingCurveModel, GasPistonModel, PvDiagramModel, CarnotModel,
)
