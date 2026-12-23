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

// v64 K13 (fen planı F3, F5, F9): mekanik. iOS karşılığı üretilir (ios/tools/sci-port/port.py).

private fun flight(v: ParamValues): Double = (v["v"] * sin(rd(v["a"])) + sqrt(pw(v["v"] * sin(rd(v["a"])), 2.0) + 2 * v["g"] * v["h"])) / v["g"] + 1e-9
private fun reach(v: ParamValues): Double = v["v"] * cos(rd(v["a"])) * flight(v)
private fun topH(v: ParamValues): Double = v["h"] + pw(max(v["v"] * sin(rd(v["a"])), 0.0), 2.0) / (2 * v["g"])
/** Hava dirençli yörünge (b/m = k): x, y çiftleri. */
private fun dragPath(v: ParamValues): List<Double> {
    val out = ArrayList<Double>()
    var x = 0.0; var y = v["h"]; var vx = v["v"] * cos(rd(v["a"])); var vy = v["v"] * sin(rd(v["a"]))
    val dt = flight(v) / 400
    for (i in span(1200)) {
        if (i % 8 == 0) { out.add(x); out.add(y) }
        vx = vx - v["k"] * vx * dt; vy = vy - (v["g"] + v["k"] * vy) * dt
        x = x + vx * dt; y = y + vy * dt
        if (y < 0) { break }
    }
    out.add(x); out.add(0.0)
    return out
}

internal object CliffShotModel : SciModel("sci.phys.cliff_shot", "Yükseklikten atış", 1.6, 1.0, "atış, yatay atış, menzil, hava direnci, mekanik, formül") {
    override val defs = listOf(
        numP("v", "v", "İlk hız", 15.0, 1.0, 60.0, 1.0, "m/s"), angP("a", "θ", "Atış açısı", 0.0, -60.0, 85.0), numP("h", "h", "Atış yüksekliği", 20.0, 0.0, 100.0, 1.0, "m"),
        numP("k", "k", "Hava direnci katsayısı", 0.0, 0.0, 2.0, 0.1, "1/s"), gravP(),
    )
    override val derived = listOf(
        Derived("t", "Uçuş süresi", "s", "h") { flight(it) }, Derived("R", "Menzil", "m", "v") { reach(it) }, Derived("H", "En büyük yükseklik", "m", "h") { topH(it) },
    )
    override fun label(v: ParamValues) = listOf("x = v·cosθ·t;  y = h + v·sinθ·t − g·t²/2", "t = ${nm(flight(v))} s; R = ${nm(reach(v), 1)} m; H = ${nm(topH(v), 1)} m")
    override val labelSize = 0.05f
    override fun motionPeriod(v: ParamValues): Double? = flight(v)
    override fun paint(p: Pen, v: ParamValues) {
        val s = min(1.3 / max(reach(v), 1.0), 0.68 / max(topH(v), 1.0))
        val ox = 0.16; val gy = 0.92; val hy = gy - v["h"] * s
        p.line(0.04, gy, 1.56, gy).wd(1.5)
        if (v["h"] > 0) { p.poly(listOf(0.04, hy, ox, hy, ox, gy, 0.04, gy), true).fill(Sc.GROUND).wd(1.2); p.dim(0.09, hy, 0.09, gy, "") ; p.txt(0.125, (hy + gy) / 2, "h") }
        val tf = flight(v); val c = v["v"] * cos(rd(v["a"])); val u = v["v"] * sin(rd(v["a"]))
        val xy = ArrayList<Double>()
        for (i in span(61)) { val t = tf * i.toDouble() / 60; xy.add(ox + c * t * s); xy.add(hy - (u * t - v["g"] * t * t / 2) * s) }
        p.poly(xy).dashed().stroke(sel(v["k"] > 0, "#90A4AE", Sc.BLUE)).wd(1.2).tag("path")
        if (v["k"] > 0) {
            val d = dragPath(v); val e = ArrayList<Double>()
            for (i in span(d.size / 2)) { e.add(ox + d[i * 2] * s); e.add(gy - d[i * 2 + 1] * s) }
            p.poly(e).stroke(Sc.RED).wd(1.4).tag("drag")
        }
        p.vec(ox, hy, ox + 0.2 * cos(rd(v["a"])), hy - 0.2 * sin(rd(v["a"])), "v", Sc.RED)
        p.dim(ox, 0.96, ox + reach(v) * s, 0.96, "")
        val t = md(tm(v), tf)
        p.circle(ox + c * t * s, hy - (u * t - v["g"] * t * t / 2) * s, 0.028).fill(Sc.RED).wd(1.0).tag("ball")
    }
}

internal object FreeFallModel : SciModel("sci.phys.free_fall", "Serbest düşme", 1.0, 1.0, "serbest düşme, yer çekimi, ivme, hız, mekanik, formül") {
    override val defs = listOf(numP("h", "h", "Yükseklik", 20.0, 0.5, 500.0, 1.0, "m"), gravP())
    override val derived = listOf(Derived("t", "Düşme süresi", "s", "h") { sqrt(2 * it["h"] / it["g"]) }, Derived("v", "Yere çarpma hızı", "m/s", "h") { sqrt(2 * it["g"] * it["h"]) })
    override fun label(v: ParamValues) = listOf("h = g·t²/2", "t = ${nm(sqrt(2 * v["h"] / v["g"]))} s; v = ${nm(sqrt(2 * v["g"] * v["h"]))} m/s")
    override fun steps(v: ParamValues) = st("t = √(2h/g)", v) + st("v = √(2g·h)", v)
    override fun motionPeriod(v: ParamValues): Double? = sqrt(2 * v["h"] / v["g"])
    override fun paint(p: Pen, v: ParamValues) {
        val y0 = 0.22; val y1 = 0.9; val tf = sqrt(2 * v["h"] / v["g"])
        p.hatch(0.1, y1 + 0.03, 0.9, y1 + 0.03)
        p.dim(0.2, y0, 0.2, y1, ""); p.txt(0.13, 0.55, "h")
        for (i in span(5)) {
            val q = i.toDouble() / 4; val y = y0 + (y1 - y0) * q * q
            p.circle(0.45, y, 0.028).fill("#FFCDD2").wd(0.8).tag("strobe")
            p.vec(0.45, y, 0.45, min(y + 0.13 * q, 0.99), "")
            p.txtL(0.54, y, "t = ${nm(tf * q)} s; v = ${nm(v["g"] * tf * q, 1)} m/s", 0.038)
        }
        val q = md(tm(v), tf) / tf
        p.circle(0.33, y0 + (y1 - y0) * q * q, 0.03).fill(Sc.RED).wd(1.0).tag("ball")
    }
}

private fun boatT(v: ParamValues): Double = v["d"] / max(v["vk"] * cos(rd(v["a"])), 0.01)
private fun boatX(v: ParamValues): Double = (v["va"] - v["vk"] * sin(rd(v["a"]))) * boatT(v)
internal object RiverBoatModel : SciModel("sci.phys.river_boat", "Nehir ve kayık", 1.5, 1.0, "bağıl hareket, nehir, kayık, akıntı, hız, vektör, formül") {
    override val defs = listOf(
        numP("vk", "vk", "Kayığın suya göre hızı", 4.0, 0.5, 20.0, 0.5, "m/s"), numP("va", "va", "Akıntının hızı", 3.0, 0.0, 15.0, 0.5, "m/s"),
        angP("a", "α", "Akıntıya karşı yönelme açısı", 0.0, 0.0, 80.0), numP("d", "d", "Nehrin genişliği", 60.0, 5.0, 500.0, 5.0, "m"),
    )
    override val derived = listOf(
        Derived("t", "Geçiş süresi", "s", "d") { boatT(it) }, Derived("x", "Sürüklenme", "m", "va") { boatX(it) },
        Derived("v", "Kıyıya göre hız", "m/s", "vk") { hypot(it["vk"] * cos(rd(it["a"])), it["va"] - it["vk"] * sin(rd(it["a"]))) },
    )
    override fun label(v: ParamValues) = listOf("t = d/(vk·cosα);  x = (va − vk·sinα)·t", "t = ${nm(boatT(v))} s; x = ${nm(boatX(v), 1)} m")
    override fun motionPeriod(v: ParamValues): Double? = boatT(v)
    override fun paint(p: Pen, v: ParamValues) {
        val y1 = 0.88; val y0 = 0.28
        p.rect(0.0, y0, 1.5, y1 - y0).fill(Sc.LIQUID).noStroke(); p.line(0.0, y0, 1.5, y0).wd(1.6); p.line(0.0, y1, 1.5, y1).wd(1.6)
        for (i in span(3)) { p.vec(0.08, 0.38 + 0.2 * i.toDouble(), 0.08 + 0.02 * min(v["va"], 9.0), 0.38 + 0.2 * i.toDouble(), "", Sc.LIQUID_DARK) }
        val s = min((y1 - y0) / v["d"], 0.6 / max(abs(boatX(v)), 0.1)); val ox = pick(boatX(v) < 0, 1.0, 0.45); val ex = ox + boatX(v) * s
        val k = 0.045 * 4 / max(max(v["vk"], v["va"]), 4.0)
        p.line(ox, y1, ex, y0).dashed().wd(1.0).tag("track")
        p.line(ox, y0, ox, y1).dotted().wd(0.7)
        p.vec(ox, y1, ox - v["vk"] * sin(rd(v["a"])) * k, y1 - v["vk"] * cos(rd(v["a"])) * k, "vk", Sc.BLUE)
        p.vec(ox, y1, ox + v["va"] * k, y1, "va", Sc.GREEN)
        p.dim(1.38, y0, 1.38, y1, "d")
        p.dim(ox, 0.24, ex, 0.24, ""); p.txt((ox + ex) / 2, 0.2, "x", 0.05)
        val q = md(tm(v), boatT(v)) / boatT(v)
        p.poly(listOf(ox + (ex - ox) * q, y1 - (y1 - y0) * q - 0.05, ox + (ex - ox) * q + 0.03, y1 - (y1 - y0) * q + 0.02, ox + (ex - ox) * q - 0.03, y1 - (y1 - y0) * q + 0.02), true).fill(Sc.WOOD).wd(1.1).tag("boat")
    }
}

internal object MotionGraphsModel : SciModel("sci.phys.motion_graphs", "Hareket grafikleri", 1.8, 1.0, "konum zaman, hız zaman, ivme zaman, grafik, eğim, alan, kinematik, formül") {
    override val defs = listOf(
        numP("x0", "x₀", "İlk konum", 0.0, -20.0, 20.0, 1.0, "m"), numP("v0", "v₀", "İlk hız", 2.0, -20.0, 20.0, 1.0, "m/s"), numP("a", "a", "İvme", 1.0, -10.0, 10.0, 0.5, "m/s²"), numP("t", "t", "Süre", 4.0, 1.0, 20.0, 1.0, "s"),
    )
    override val derived = listOf(
        Derived("x", "Son konum", "m", "x0") { it["x0"] + it["v0"] * it["t"] + it["a"] * it["t"] * it["t"] / 2 }, Derived("v", "Son hız", "m/s", "v0") { it["v0"] + it["a"] * it["t"] },
        Derived("Δx", "Yer değiştirme", "m", "v0") { it["v0"] * it["t"] + it["a"] * it["t"] * it["t"] / 2 },
    )
    override fun label(v: ParamValues) = listOf("x = x₀ + v₀·t + a·t²/2;  v = v₀ + a·t", "x = ${nm(v["x0"] + v["v0"] * v["t"] + v["a"] * v["t"] * v["t"] / 2)} m; v = ${nm(v["v0"] + v["a"] * v["t"])} m/s")
    override fun steps(v: ParamValues) = st("x = x₀ + v₀·t + a·t²/2", v) + st("v = v₀ + a·t", v)
    override fun motionPeriod(v: ParamValues): Double? = v["t"]
    override fun paint(p: Pen, v: ParamValues) {
        val tt = v["t"]; val now = if (v.time == null) tt else md(tm(v), tt)
        for (g in span(3)) {
            val f: (Double) -> Double = { t -> pick(g == 0, v["x0"] + v["v0"] * t + v["a"] * t * t / 2, pick(g == 1, v["v0"] + v["a"] * t, v["a"])) }
            var lo = min(0.0, min(f(0.0), f(tt))); var hi = max(0.0, max(f(0.0), f(tt)))
            if (g == 0 && v["a"] != 0.0) { val tv = sc(-v["v0"] / v["a"], 0.0, tt); lo = min(lo, f(tv)); hi = max(hi, f(tv)) }
            if (hi - lo < 1e-9) { hi = 1.0 }
            val x = 0.1 + 0.58 * g.toDouble(); val w = 0.46; val h = 0.52; val y = 0.88; val z = y - h * (0 - lo) / (hi - lo)
            if (g == 1) {
                val xy = ArrayList<Double>(); xy.add(x); xy.add(z)
                for (i in span(41)) { val t = now * i.toDouble() / 40; xy.add(x + (w - 0.06) * t / tt); xy.add(y - h * (f(t) - lo) / (hi - lo)) }
                xy.add(x + (w - 0.06) * now / tt); xy.add(z)
                p.poly(xy, true).fill("#BBDEFB").noStroke().tag("area")
            }
            p.vec(x, z, x + w, z); p.vec(x, y + 0.02, x, y - h - 0.06)
            p.txt(x + w - 0.02, z + 0.045, "t (s)", 0.04); p.txt(x + 0.07, y - h - 0.1, listOf("x (m)", "v (m/s)", "a (m/s²)")[g], 0.042)
            p.graph(x, y, w - 0.06, h, tt, lo, hi, listOf(Sc.BLUE, Sc.RED, Sc.GREEN)[g], f).tag("g:$g")
            p.dot(x + (w - 0.06) * now / tt, y - h * (f(now) - lo) / (hi - lo), 0.018, Sc.RED)
        }
    }
}

private fun u1(v: ParamValues): Double = (v["m1"] * v["v1"] + v["m2"] * v["v2"] - v["m2"] * v["e"] * (v["v1"] - v["v2"])) / (v["m1"] + v["m2"])
private fun u2(v: ParamValues): Double = (v["m1"] * v["v1"] + v["m2"] * v["v2"] + v["m1"] * v["e"] * (v["v1"] - v["v2"])) / (v["m1"] + v["m2"])
internal object CollisionModel : SciModel("sci.phys.collision", "Çarpışma ve momentum", 1.6, 1.0, "çarpışma, momentum, esnek, esnek olmayan, kinetik enerji, mekanik, formül") {
    override val defs = listOf(
        numP("m1", "m₁", "1. cismin kütlesi", 2.0, 0.1, 50.0, 0.5, "kg"), numP("v1", "v₁", "1. cismin hızı", 4.0, -20.0, 20.0, 0.5, "m/s"),
        numP("m2", "m₂", "2. cismin kütlesi", 1.0, 0.1, 50.0, 0.5, "kg"), numP("v2", "v₂", "2. cismin hızı", -1.0, -20.0, 20.0, 0.5, "m/s"),
        numP("e", "e", "Esneklik katsayısı (1 esnek, 0 tam esnek olmayan)", 1.0, 0.0, 1.0, 0.1),
    )
    override val derived = listOf(
        Derived("u₁", "1. cismin son hızı", "m/s", "v1") { u1(it) }, Derived("u₂", "2. cismin son hızı", "m/s", "v2") { u2(it) }, Derived("p", "Toplam momentum", "kg·m/s", "v1") { it["m1"] * it["v1"] + it["m2"] * it["v2"] },
        Derived("ΔE", "Kaybolan kinetik enerji", "J", "e") { (it["m1"] * (pw(it["v1"], 2.0) - pw(u1(it), 2.0)) + it["m2"] * (pw(it["v2"], 2.0) - pw(u2(it), 2.0))) / 2 },
    )
    override fun label(v: ParamValues) = listOf("m₁·v₁ + m₂·v₂ = m₁·u₁ + m₂·u₂", "u₁ = ${nm(u1(v))} m/s; u₂ = ${nm(u2(v))} m/s; p = ${nm(v["m1"] * v["v1"] + v["m2"] * v["v2"])} kg·m/s")
    override fun notes(v: ParamValues) = if (v["v1"] <= v["v2"]) listOf("NO_COLLISION") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = if (v["v1"] > v["v2"]) 4.0 else null
    override fun paint(p: Pen, v: ParamValues) {
        val r1 = 0.05 + 0.03 * pw(v["m1"], 0.33); val r2 = 0.05 + 0.03 * pw(v["m2"], 0.33); val k = 0.2 / max(max(abs(v["v1"]), abs(v["v2"])), 1.0)
        for (row in span(2)) {
            val y = 0.42 + 0.36 * row.toDouble(); val a = pick(row == 0, v["v1"], u1(v)); val b = pick(row == 0, v["v2"], u2(v))
            p.line(0.05, y + 0.16, 1.55, y + 0.16).wd(1.2)
            p.txtL(0.04, y - 0.12, sel(row == 0, "Önce", "Sonra"), 0.05)
            val gap = pick(row == 0, 0.62, 0.45)
            var x1 = 0.55; var x2 = 0.55 + gap
            if (row == 1 && v["e"] == 0.0) { x2 = x1 + r1 + r2 }
            if (row == 0 && v.time != null && v["v1"] > v["v2"]) {
                val t = md(tm(v), 4.0) - 2; val q = 0.28 / max(max(abs(v["v1"]), abs(v["v2"])), 1.0)
                x1 = 0.75 - r1 + pick(t < 0, v["v1"], u1(v)) * t * q; x2 = 0.75 + r2 + pick(t < 0, v["v2"], u2(v)) * t * q
            }
            if (x1 > 0.04 && x1 < 1.56) { p.circle(x1, y + 0.16 - r1, r1).fill("#90CAF9").wd(1.1).tag("b1"); p.txt(x1, y + 0.16 - r1, "m₁", 0.045) }
            if (x2 > 0.04 && x2 < 1.56) { p.circle(x2, y + 0.16 - r2, r2).fill("#FFCC80").wd(1.1).tag("b2"); p.txt(x2, y + 0.16 - r2, "m₂", 0.045) }
            if (v.time == null || row == 1) {
                p.vec(x1, y - 0.06, x1 + a * k, y - 0.06, sel(row == 0, "v₁", "u₁"), Sc.BLUE); p.vec(x2, y - 0.03, x2 + b * k, y - 0.03, sel(row == 0, "v₂", "u₂"), Sc.ORANGE)
            }
        }
    }
}

private fun frMax(v: ParamValues): Double = v["ms"] * v["m"] * v["g"]
private fun frNow(v: ParamValues): Double = pick(v["F"] <= frMax(v), v["F"], min(v["mk"], v["ms"]) * v["m"] * v["g"])
internal object FrictionModel : SciModel("sci.phys.friction", "Sürtünme kuvveti", 1.7, 1.0, "sürtünme, statik, kinetik, kuvvet, ivme, mekanik, formül") {
    override val defs = listOf(
        numP("F", "F", "Uygulanan kuvvet", 30.0, 0.0, 200.0, 5.0, "N"), numP("m", "m", "Kütle", 10.0, 0.5, 50.0, 0.5, "kg"), numP("ms", "μs", "Statik sürtünme katsayısı", 0.5, 0.0, 1.5, 0.05), numP("mk", "μk", "Kinetik sürtünme katsayısı", 0.3, 0.0, 1.5, 0.05),
        gravP(),
    )
    override val derived = listOf(Derived("fs", "En büyük statik sürtünme", "N", "ms") { frMax(it) }, Derived("f", "Sürtünme kuvveti", "N", "mk") { frNow(it) }, Derived("a", "İvme", "m/s²", "F") { (it["F"] - frNow(it)) / it["m"] })
    override fun label(v: ParamValues) = listOf("fs = μs·m·g;  f = μk·m·g", "fs = ${nm(frMax(v), 1)} N; f = ${nm(frNow(v), 1)} N; a = ${nm((v["F"] - frNow(v)) / v["m"])} m/s²")
    override fun notes(v: ParamValues) = if (v["F"] <= frMax(v)) listOf("NO_SLIDE") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = if (v["F"] > frMax(v)) sqrt(2 * 2 / ((v["F"] - frNow(v)) / v["m"])) else null
    override fun paint(p: Pen, v: ParamValues) {
        val per = motionPeriod(v) ?: 1.0; val q = pw(md(tm(v), per) / per, 2.0) * 0.22; val x = 0.34 + q; val y = 0.66; val k = 0.22 / max(max(v["F"], frMax(v)), 1.0)
        p.hatch(0.03, 0.79, 0.86, 0.79)
        p.box(x, y, 0.22, 0.24, "m").tag("block")
        p.vec(x + 0.11, y, x + 0.11 + v["F"] * k, y, "F", Sc.RED); p.vec(x - 0.11, y + 0.09, x - 0.11 - frNow(v) * k, y + 0.09, "f", Sc.BLUE)
        p.vec(x, y - 0.12, x, y - 0.3, "N"); p.vec(x, y + 0.12, x, y + 0.27, ""); p.txt(x + 0.06, y + 0.25, "mg", 0.045)
        // sürtünme–kuvvet grafiği
        val fm = max(frMax(v) * 1.8, max(v["F"] * 1.1, 10.0)); val gx = 1.05; val gy = 0.85; val top = max(frMax(v) * 1.25, 1.0)
        p.axes(gx, gy, 0.58, 0.55, "F", "f")
        p.graph(gx, gy, 0.52, 0.5, fm, 0.0, top, Sc.BLUE) { f -> pick(f <= frMax(v), f, min(v["mk"], v["ms"]) * v["m"] * v["g"]) }.tag("curve")
        p.dot(gx + 0.52 * v["F"] / fm, gy - 0.5 * frNow(v) / top, 0.018, Sc.RED)
    }
}

private fun atA(v: ParamValues): Double = (v["m2"] - v["m1"]) * v["g"] / (v["m1"] + v["m2"])
internal object AtwoodModel : SciModel("sci.phys.atwood", "Atwood makinesi", 0.9, 1.0, "atwood, makara, ip gerilmesi, ivme, dinamik, formül") {
    override val defs = listOf(numP("m1", "m₁", "1. cismin kütlesi", 2.0, 0.1, 50.0, 0.5, "kg"), numP("m2", "m₂", "2. cismin kütlesi", 3.0, 0.1, 50.0, 0.5, "kg"), gravP())
    override val derived = listOf(Derived("a", "İvme", "m/s²", "m2") { atA(it) }, Derived("T", "İp gerilmesi", "N", "m1") { 2 * it["m1"] * it["m2"] * it["g"] / (it["m1"] + it["m2"]) })
    override fun label(v: ParamValues) = listOf("a = (m₂ − m₁)·g/(m₁ + m₂)", "a = ${nm(atA(v))} m/s²; T = ${nm(2 * v["m1"] * v["m2"] * v["g"] / (v["m1"] + v["m2"]))} N")
    override fun steps(v: ParamValues) = st("a = (m₂ − m₁)·g/(m₁ + m₂)", v) + st("T = 2m₁·m₂·g/(m₁ + m₂)", v)
    override fun motionPeriod(v: ParamValues): Double? = if (abs(atA(v)) < 0.01) null else 2 * sqrt(1 / abs(atA(v)))
    override fun paint(p: Pen, v: ParamValues) {
        val per = motionPeriod(v) ?: 1.0; val d = pick(atA(v) >= 0, 1.0, -1.0) * pw(md(tm(v), per) / per, 2.0) * 0.16
        val y1 = 0.7 - d; val y2 = 0.7 + d
        p.hatch(0.25, 0.2, 0.65, 0.2, -1.0); p.line(0.45, 0.2, 0.45, 0.32).wd(1.4)
        p.circle(0.45, 0.32, 0.11).fill(Sc.METAL).wd(1.3); p.dot(0.45, 0.32)
        p.line(0.34, 0.32, 0.34, y1); p.line(0.56, 0.32, 0.56, y2)
        val a1 = 0.1 + 0.03 * pw(v["m1"], 0.33); val a2 = 0.1 + 0.03 * pw(v["m2"], 0.33)
        p.box(0.34 - a1 * 0.2, y1 + a1 / 2, a1, a1, "m₁", "#90CAF9").tag("m1"); p.box(0.56 + a2 * 0.2, y2 + a2 / 2, a2, a2, "m₂", "#FFCC80").tag("m2")
        p.vec(0.26, y1 - 0.02, 0.26, y1 - 0.15, "T", Sc.BLUE); p.vec(0.66, y2 - 0.02, 0.66, y2 - 0.15, "T", Sc.BLUE)
        if (abs(atA(v)) > 0.01) { p.vec(0.82, 0.62, 0.82, 0.62 + pick(atA(v) > 0, 0.15, -0.15), "a", Sc.RED) }
    }
}

private fun ipF(v: ParamValues): Double = v["m2"] * v["g"] - v["m1"] * v["g"] * sin(rd(v["a"]))
private fun ipA(v: ParamValues): Double {
    val f = v["mu"] * v["m1"] * v["g"] * cos(rd(v["a"])); val d = ipF(v)
    return pick(abs(d) <= f, 0.0, (d - pick(d > 0, f, -f)) / (v["m1"] + v["m2"]))
}
internal object InclinePulleyModel : SciModel("sci.phys.incline_pulley", "Eğik düzlem ve makara", 1.6, 1.0, "eğik düzlem, makara, bağlı cisimler, ip gerilmesi, sürtünme, dinamik, formül") {
    override val defs = listOf(
        numP("m1", "m₁", "Eğik düzlemdeki kütle", 4.0, 0.1, 50.0, 0.5, "kg"), numP("m2", "m₂", "Asılı kütle", 3.0, 0.1, 50.0, 0.5, "kg"), angP("a", "θ", "Eğim açısı", 30.0, 5.0, 60.0), numP("mu", "μ", "Sürtünme katsayısı", 0.0, 0.0, 1.0, 0.05),
        gravP(),
    )
    override val derived = listOf(Derived("a", "İvme", "m/s²", "m2") { ipA(it) }, Derived("T", "İp gerilmesi", "N", "m2") { it["m2"] * (it["g"] - ipA(it)) })
    override fun label(v: ParamValues) = listOf("a = (m₂·g − m₁·g·sinθ ∓ μ·m₁·g·cosθ)/(m₁ + m₂)", "a = ${nm(ipA(v))} m/s²; T = ${nm(v["m2"] * (v["g"] - ipA(v)))} N")
    override fun notes(v: ParamValues) = if (ipA(v) == 0.0) listOf("NO_SLIDE") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = if (abs(ipA(v)) < 0.01) null else 2 * sqrt(1 / abs(ipA(v)))
    override fun paint(p: Pen, v: ParamValues) {
        val t = rd(v["a"]); val L = min(1.0 / cos(t), 0.62 / sin(t)); val bx = 0.1; val by = 0.92; val tx = bx + L * cos(t); val ty = by - L * sin(t)
        p.poly(listOf(bx, by, tx, by, tx, ty), true).fill(Sc.GROUND).wd(1.3)
        p.arc(bx, by, 0.16, 0.16, -v["a"], v["a"]).wd(0.8); p.txt(bx + 0.21 * cos(t / 2), by - 0.21 * sin(t / 2), "θ")
        val per = motionPeriod(v) ?: 1.0; val d = pick(ipA(v) >= 0, 1.0, -1.0) * pw(md(tm(v), per) / per, 2.0) * 0.14
        val s = L * 0.45 + d; val cx = bx + s * cos(t) - 0.075 * sin(t); val cy = by - s * sin(t) - 0.075 * cos(t)
        val c = 0.09 * cos(t); val e = 0.09 * sin(t); val f = 0.07 * sin(t); val h = 0.07 * cos(t)
        p.line(cx, cy, tx + 0.02 - 0.05 * sin(t), ty - 0.03 - 0.05 * cos(t)).wd(1.0)
        p.poly(listOf(cx - c + f, cy + e + h, cx + c + f, cy - e + h, cx + c - f, cy - e - h, cx - c - f, cy + e - h), true).fill("#90CAF9").wd(1.1).tag("m1"); p.txt(cx, cy, "m₁", 0.048)
        p.circle(tx + 0.02, ty - 0.03, 0.05).fill(Sc.METAL).wd(1.2)
        val y2 = min(ty + 0.22 + d, 0.86)
        p.line(tx + 0.07, ty - 0.03, tx + 0.07, y2 - 0.07); p.box(tx + 0.07, y2, 0.13, 0.13, "m₂", "#FFCC80").tag("m2")
        p.vec(tx + 0.21, y2 - 0.05, tx + 0.21, y2 + 0.1, "", Sc.RED); p.txt(tx + 0.28, y2 + 0.05, "m₂g", 0.042, Sc.RED)
    }
}

internal object ForceSumModel : SciModel("sci.phys.force_sum", "Bileşke kuvvet", 1.2, 1.0, "kuvvet, bileşke, serbest cisim, denge, vektör, formül") {
    override val defs = listOf(
        numP("F1", "F₁", "1. kuvvet", 10.0, 0.0, 100.0, 1.0, "N"), angP("a1", "α₁", "1. kuvvetin açısı", 0.0, -180.0, 180.0, 15.0), numP("F2", "F₂", "2. kuvvet", 8.0, 0.0, 100.0, 1.0, "N"), angP("a2", "α₂", "2. kuvvetin açısı", 120.0, -180.0, 180.0, 15.0),
        numP("F3", "F₃", "3. kuvvet", 6.0, 0.0, 100.0, 1.0, "N"), angP("a3", "α₃", "3. kuvvetin açısı", -90.0, -180.0, 180.0, 15.0),
    )
    private fun fx(v: ParamValues): Double = v["F1"] * cos(rd(v["a1"])) + v["F2"] * cos(rd(v["a2"])) + v["F3"] * cos(rd(v["a3"]))
    private fun fy(v: ParamValues): Double = v["F1"] * sin(rd(v["a1"])) + v["F2"] * sin(rd(v["a2"])) + v["F3"] * sin(rd(v["a3"]))
    override fun label(v: ParamValues) = listOf("R = F₁ + F₂ + F₃", "Rx = ${nm(fx(v))} N; Ry = ${nm(fy(v))} N", "R = ${nm(hypot(fx(v), fy(v)))} N; ${nm(dg(atan2(fy(v), fx(v))), 1)}°")
    override fun paint(p: Pen, v: ParamValues) {
        val m = max(max(v["F1"], v["F2"]), max(v["F3"], hypot(fx(v), fy(v)))); val k = 0.3 / max(m, 1.0); val x = 0.6; val y = 0.6
        p.line(0.15, y, 1.05, y).dotted().wd(0.6); p.line(x, 0.22, x, 0.98).dotted().wd(0.6)
        for (i in span(3)) {
            val f = v["F${i + 1}"]; val a = rd(v["a${i + 1}"])
            p.vec(x, y, x + f * k * cos(a), y - f * k * sin(a), listOf("F₁", "F₂", "F₃")[i], listOf(Sc.BLUE, Sc.GREEN, Sc.ORANGE)[i])
        }
        p.vec(x, y, x + fx(v) * k, y - fy(v) * k, "R", Sc.RED)
        p.circle(x, y, 0.035).fill(Sc.BLOCK).wd(1.1)
    }
    override fun grips(v: ParamValues): List<Grip> {
        val m = max(max(v["F1"], v["F2"]), max(v["F3"], hypot(fx(v), fy(v)))); val k = 0.3 / max(m, 1.0)
        return listOf(Grip("1", 0.6 + v["F1"] * k * cos(rd(v["a1"])), 0.6 - v["F1"] * k * sin(rd(v["a1"]))), Grip("2", 0.6 + v["F2"] * k * cos(rd(v["a2"])), 0.6 - v["F2"] * k * sin(rd(v["a2"]))), Grip("3", 0.6 + v["F3"] * k * cos(rd(v["a3"])), 0.6 - v["F3"] * k * sin(rd(v["a3"]))))
    }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> {
        if (hypot(x - 0.6, 0.6 - y) < 0.03) { return emptyMap() }
        return mapOf("a$key" to rnd(dg(atan2(0.6 - y, x - 0.6))))
    }
}

internal object TackleModel : SciModel("sci.phys.tackle", "Palanga", 0.9, 1.1, "palanga, makara, basit makine, kuvvet kazancı, verim, formül") {
    override val defs = listOf(numP("G", "G", "Yük", 120.0, 1.0, 5000.0, 10.0, "N"), intP("n", "n", "Makara sayısı", 4.0, 1.0, 6.0), numP("eta", "η", "Verim", 100.0, 10.0, 100.0, 5.0, "%"), numP("h", "h", "Yükün yükselmesi", 1.0, 0.1, 20.0, 0.5, "m"))
    override val derived = listOf(Derived("F", "Çekme kuvveti", "N", "G") { it["G"] / (it["n"] * it["eta"] / 100) }, Derived("s", "Çekilen ip", "m", "h") { it["n"] * it["h"] })
    override fun label(v: ParamValues) = listOf("F = G/(n·η);  s = n·h", "F = ${nm(v["G"] / (v["n"] * v["eta"] / 100))} N; s = ${nm(v["n"] * v["h"])} m")
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val n = v["n"].toInt(); val up = 0.12 * (1 - cos(2 * PI * md(tm(v), 4.0) / 4)) / 2
        val w = 0.115; val r = w / 2; val yt = 0.36; val yb = 0.74 - up; val x0 = 0.45 - w * n.toDouble() / 2; val pull = 0.68 + up * 1.4
        p.hatch(0.06, 0.22, 0.84, 0.22, -1.0)
        // ip kolları: n tanesi yükü taşır, sonuncusu çekilir; komşu kollar sırayla üst ve alt makaradan geçer
        for (i in span(n + 1)) { p.line(x0 + w * i.toDouble(), pick(i == 0 && n % 2 == 0, 0.22, yt), x0 + w * i.toDouble(), pick(i == n, pull, pick(i == 0 && n % 2 == 1, yb + 0.08, yb))).wd(1.0).tag("rope") }
        for (i in span(n)) {
            val x = x0 + w * i.toDouble() + r; val up1 = (n - 1 - i) % 2 == 0; val y = pick(up1, yt, yb)
            p.line(x, pick(up1, 0.22, yb), x, pick(up1, yt, yb + 0.08)).wd(1.0); p.circle(x, y, r).fill(Sc.METAL).wd(1.2).tag("pulley"); p.dot(x, y)
        }
        p.vec(x0 + w * n.toDouble(), pull, x0 + w * n.toDouble(), pull + 0.13, "F", Sc.RED)
        val xl = x0 + w * (n - 1).toDouble() / 2
        p.line(x0 - 0.02, yb + 0.08, x0 + w * (n - 1).toDouble() + 0.02, yb + 0.08).wd(1.8)
        p.box(xl, yb + 0.16, 0.2, 0.14, "G").tag("load")
    }
}

internal object LeverClassModel : SciModel("sci.phys.lever_class", "Kaldıraç türleri", 1.6, 0.9, "kaldıraç, basit makine, destek, yük, kuvvet, tork, formül") {
    override val defs = listOf(
        optP("kind", "Kaldıraç türü", listOf("lever_1", "lever_2", "lever_3")), numP("G", "G", "Yük", 60.0, 1.0, 2000.0, 5.0, "N"), numP("dG", "dG", "Yük kolu", 0.5, 0.1, 3.0, 0.1, "m"), numP("dF", "dF", "Kuvvet kolu", 1.5, 0.1, 3.0, 0.1, "m"),
    )
    override val derived = listOf(Derived("F", "Kuvvet", "N", "G") { it["G"] * it["dG"] / it["dF"] }, Derived("k", "Kuvvet kazancı", "", "dF") { it["dF"] / it["dG"] })
    override fun label(v: ParamValues) = listOf("F·dF = G·dG", "F = ${nm(v["G"] * v["dG"] / v["dF"])} N; k = ${nm(v["dF"] / v["dG"])}")
    override fun notes(v: ParamValues) = if ((v.text("kind") == "lever_2" && v["dF"] <= v["dG"]) || (v.text("kind") == "lever_3" && v["dF"] >= v["dG"])) listOf("LEVER_ARMS") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val one = v.text("kind") == "lever_1"; val s = 1.2 / pick(one, v["dG"] + v["dF"], max(v["dG"], v["dF"])); val fx = pick(one, 0.2 + v["dG"] * s, 0.2); val y = 0.55
        val gx = pick(one, 0.2, 0.2 + v["dG"] * s); val kx = fx + v["dF"] * s
        p.rect(min(fx, gx) - 0.04, y, max(max(gx, kx), fx) - min(fx, gx) + 0.08, 0.035).fill(Sc.WOOD).wd(1.2)
        p.poly(listOf(fx, y + 0.035, fx + 0.06, y + 0.16, fx - 0.06, y + 0.16), true).fill(Sc.METAL).wd(1.2)
        p.box(gx, y - 0.065, 0.13, 0.13, "G").tag("load")
        p.vec(kx, y + pick(one, -0.2, 0.0), kx, y + pick(one, 0.0, -0.2), "", Sc.RED); p.txt(kx + 0.05, y - 0.17, "F", 0.055, Sc.RED)
        p.dim(fx, 0.79, gx, 0.79, ""); p.txt((fx + gx) / 2, 0.75, "dG", 0.045); p.dim(fx, 0.86, kx, 0.86, ""); p.txt((fx + kx) / 2, 0.82, "dF", 0.045)
    }
}

internal object SpringComboModel : SciModel("sci.phys.spring_combo", "Seri ve paralel yaylar", 1.0, 1.0, "yay, seri, paralel, esneklik, hooke, formül") {
    override val defs = listOf(optP("kind", "Bağlama", listOf("series", "parallel")), numP("k1", "k₁", "1. yayın sabiti", 100.0, 1.0, 2000.0, 10.0, "N/m"), numP("k2", "k₂", "2. yayın sabiti", 200.0, 1.0, 2000.0, 10.0, "N/m"), numP("m", "m", "Kütle", 2.0, 0.1, 50.0, 0.5, "kg"), gravP())
    override val derived = listOf(Derived("k", "Eşdeğer yay sabiti", "N/m", "k1") { kEq(it) }, Derived("x", "Uzama", "m", "m") { it["m"] * it["g"] / kEq(it) }, Derived("T", "Periyot", "s", "m") { 2 * PI * sqrt(it["m"] / kEq(it)) })
    override fun label(v: ParamValues) = listOf(sel(v.text("kind") == "parallel", "k = k₁ + k₂", "1/k = 1/k₁ + 1/k₂"), "k = ${nm(kEq(v), 1)} N/m; x = ${nm(100 * v["m"] * v["g"] / kEq(v), 1)} cm; T = ${nm(2 * PI * sqrt(v["m"] / kEq(v)))} s")
    override fun motionPeriod(v: ParamValues): Double? = 2 * PI * sqrt(v["m"] / kEq(v))
    override fun paint(p: Pen, v: ParamValues) {
        val x = sc(v["m"] * v["g"] / kEq(v), 0.0, 1.0); val per = motionPeriod(v) ?: 1.0; val ext = 0.2 * x * (1 + pick(v.time == null, 0.0, 0.6 * cos(2 * PI * tm(v) / per)))
        p.hatch(0.2, 0.2, 0.8, 0.2, -1.0)
        if (v.text("kind") == "parallel") {
            val y = 0.52 + ext
            p.coil(0.38, 0.2, 0.38, y, 9, 0.045); p.coil(0.62, 0.2, 0.62, y, 9, 0.045); p.line(0.33, y, 0.67, y).wd(1.8)
            p.txt(0.27, 0.38, "k₁"); p.txt(0.73, 0.38, "k₂"); p.line(0.5, y, 0.5, y + 0.05); p.box(0.5, y + 0.12, 0.2, 0.14, "m").tag("mass")
        } else {
            val a = ext * (1 / v["k1"]) / (1 / v["k1"] + 1 / v["k2"]); val y1 = 0.42 + a; val y2 = 0.62 + ext
            p.coil(0.5, 0.2, 0.5, y1, 7, 0.045); p.coil(0.5, y1, 0.5, y2, 7, 0.045); p.dot(0.5, y1, 0.012)
            p.txt(0.38, (0.2 + y1) / 2, "k₁"); p.txt(0.38, (y1 + y2) / 2, "k₂"); p.box(0.5, y2 + 0.07, 0.2, 0.14, "m").tag("mass")
        }
    }
}
private fun kEq(v: ParamValues): Double = pick(v.text("kind") == "parallel", v["k1"] + v["k2"], v["k1"] * v["k2"] / (v["k1"] + v["k2"]))

internal object OscEnergyModel : SciModel("sci.phys.osc_energy", "Basit harmonik hareketin enerjisi", 1.7, 1.0, "basit harmonik hareket, kinetik enerji, potansiyel enerji, yay, grafik, formül") {
    override val defs = listOf(numP("k", "k", "Yay sabiti", 50.0, 1.0, 1000.0, 5.0, "N/m"), numP("m", "m", "Kütle", 2.0, 0.1, 50.0, 0.5, "kg"), numP("A", "A", "Genlik", 0.2, 0.01, 1.0, 0.05, "m"), numP("q", "x/A", "Konumun genliğe oranı", 0.5, -1.0, 1.0, 0.1))
    override val derived = listOf(Derived("T", "Periyot", "s", "m") { 2 * PI * sqrt(it["m"] / it["k"]) }, Derived("E", "Toplam enerji", "J", "A") { it["k"] * it["A"] * it["A"] / 2 }, Derived("vm", "En büyük hız", "m/s", "A") { it["A"] * sqrt(it["k"] / it["m"]) })
    override fun label(v: ParamValues) = listOf("E = k·A²/2 = m·v²/2 + k·x²/2", "T = ${nm(2 * PI * sqrt(v["m"] / v["k"]))} s; E = ${nm(v["k"] * v["A"] * v["A"] / 2, 3)} J")
    override fun steps(v: ParamValues) = st("T = 2π·√(m/k)", v) + st("E = k·A²/2", v)
    override fun motionPeriod(v: ParamValues): Double? = 2 * PI * sqrt(v["m"] / v["k"])
    override fun paint(p: Pen, v: ParamValues) {
        val per = motionPeriod(v) ?: 1.0; val q = if (v.time == null) v["q"] else cos(2 * PI * tm(v) / per)
        p.hatch(0.08, 0.6, 0.9, 0.6); p.hatch(0.08, 0.6, 0.08, 0.36, -1.0)
        val x = 0.5 + 0.2 * q; p.coil(0.08, 0.52, x - 0.07, 0.52, 10, 0.04); p.box(x, 0.52, 0.14, 0.16, "m").tag("mass")
        p.line(0.5, 0.36, 0.5, 0.66).dashed().wd(0.7); p.txt(0.5, 0.71, "x = 0", 0.042); p.txt(0.3, 0.71, "−A", 0.042); p.txt(0.7, 0.71, "A", 0.042)
        val e = listOf(1 - q * q, q * q, 1.0)
        for (i in span(3)) { p.rect(0.18 + 0.22 * i.toDouble(), 0.96 - 0.19 * e[i], 0.12, 0.19 * e[i]).fill(listOf(Sc.RED, Sc.BLUE, Sc.GREEN)[i]).wd(0.8).tag("bar:$i"); p.txtL(0.31 + 0.22 * i.toDouble(), 0.93, listOf("Ek", "Ep", "E")[i], 0.045) }
        p.axes(1.0, 0.9, 0.64, 0.6, "x", "E")
        p.graph(1.03, 0.9, 0.54, 0.5, 2.0, 0.0, 1.0, Sc.RED) { t -> 1 - (t - 1) * (t - 1) }; p.graph(1.03, 0.9, 0.54, 0.5, 2.0, 0.0, 1.0, Sc.BLUE) { t -> (t - 1) * (t - 1) }
        p.line(1.03, 0.4, 1.57, 0.4).stroke(Sc.GREEN).wd(1.5); p.line(1.3 + 0.27 * q, 0.4, 1.3 + 0.27 * q, 0.9).dashed().wd(0.7)
    }
}

internal val SCI_MECHANICS: List<ParamModel> = listOf(
    CliffShotModel, FreeFallModel, RiverBoatModel, MotionGraphsModel, CollisionModel, FrictionModel, AtwoodModel, InclinePulleyModel, ForceSumModel, TackleModel, LeverClassModel, SpringComboModel, OscEnergyModel,
)
