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

// v64 K13 (fen planı F6): geometrinin eskiden sabit olan şekilleri parametreli ve canlanır oldu: merkez açı–çevre açı, Pisagor,
// açınımlar (katlanıp açılır), cisimler (döner). Kimlikler aynıdır; varsayılan durgun görünüm eski çizimin aynısıdır.

private const val NET_A = "#E3F2FD"
private const val NET_B = "#FFF3E0"
private const val NET_C = "#E8F5E9"
private const val BLUE_MARK = "#1E88E5"

/** Üç boyutlu parça: [xyz] köşeler (y yukarı). [line] yalnız çizgi; [c] dolgu ya da çizgi rengi, [w] kenar kalınlığı (0: kenarsız). */
internal class Face3(val xyz: List<Double>, val c: String, val w: Double, val line: Boolean) {
}
/** Noktaları önce düşey eksende [yaw], sonra yatay eksende [pitch] derece döndürür (x sağa, y yukarı, z bize doğru). */
internal fun spin(v: List<Double>, yaw: Double, pitch: Double): List<Double> {
    val a = cos(rd(yaw)); val b = sin(rd(yaw)); val c = cos(rd(pitch)); val d = sin(rd(pitch)); val r = ArrayList<Double>()
    for (i in span(v.size / 3)) { val x = v[3 * i] * a + v[3 * i + 2] * b; val z = v[3 * i + 2] * a - v[3 * i] * b; val y = v[3 * i + 1]; r.add(x); r.add(y * c - z * d); r.add(y * d + z * c) }
    return r
}
/** Uzaktan yakına sıra: [z] derinlikler. */
internal fun depthOrder(z: List<Double>): List<Int> {
    val r = ArrayList<Int>()
    for (i in span(z.size)) { var j = r.size; while (j > 0 && z[r[j - 1]] > z[i] + 1e-7) { j = j - 1 }; r.add(i); var k = r.size - 1; while (k > j) { r[k] = r[k - 1]; k = k - 1 }; r[j] = i }
    return r
}
/** Parçaları [yaw], [pitch] bakışıyla ([ox],[oy]) merkezli, [s] ölçekli çizer; bakan yüz açık, yan yüz koyu. */
internal fun faces3(p: Pen, l: List<Face3>, yaw: Double, pitch: Double, ox: Double, oy: Double, s: Double) {
    val q = ArrayList<List<Double>>(); val z = ArrayList<Double>()
    for (f in l) { val v = spin(f.xyz, yaw, pitch); q.add(v); var m = 0.0; val n = v.size / 3; for (i in span(n)) { m = m + v[3 * i + 2] / n.toDouble() }; z.add(m + pick(f.line, 0.05 / s, 0.0)) }
    for (k in depthOrder(z)) {
        val v = q[k]; val f = l[k]; val n = v.size / 3; val xy = ArrayList<Double>(); for (i in span(n)) { xy.add(ox + s * v[3 * i]); xy.add(oy - s * v[3 * i + 1]) }
        if (f.line) { p.poly(xy).stroke(f.c).wd(f.w) } else {
            var nx = 0.0; var ny = 0.0; var nz = 0.0; for (i in span(n)) { val j = (i + 1) % n; nx = nx + v[3 * i + 1] * v[3 * j + 2] - v[3 * i + 2] * v[3 * j + 1]; ny = ny + v[3 * i + 2] * v[3 * j] - v[3 * i] * v[3 * j + 2]; nz = nz + v[3 * i] * v[3 * j + 1] - v[3 * i + 1] * v[3 * j] }
            val m = max(sqrt(nx * nx + ny * ny + nz * nz), 1e-12); val e = if (nz < 0) -1.0 else 1.0; val t = sc(e * (nz * 0.87 + ny * 0.42 - nx * 0.26) / m / 0.87, 0.0, 1.0); val c = mixC(mixC(f.c, "#37474F", 0.38), f.c, t)
            val o = p.poly(xy, true).fill(c); if (f.w > 0) { o.wd(f.w) } else { o.stroke(c).wd(0.6) }
        }
    }
}
/** Dışbükey cisim: köşeler [vs], yüzler [fs]; görünen yüzler tonlu, gizli ayrıtlar kesikli. Köşelerin ekran yerleri döner. */
internal fun solid3(p: Pen, vs: List<Double>, fs: List<List<Int>>, yaw: Double, pitch: Double, w: Double, h: Double, cx: Double, cy: Double): List<Double> {
    // ölçek bütün dönme boyunca aynıdır: en geniş ve en yüksek duruş kutuya sığar
    var rho = 0.0; var hi = -1e9; var lo = 1e9; val a = cos(rd(pitch)); val b = sin(rd(pitch)); val n = vs.size / 3
    for (i in span(n)) { val r = hypot(vs[3 * i], vs[3 * i + 2]); rho = max(rho, r); hi = max(hi, vs[3 * i + 1] * a + r * b); lo = min(lo, vs[3 * i + 1] * a - r * b) }
    val s = min(w / (2 * rho), h / (hi - lo)); val v = spin(vs, yaw, pitch); val xy = ArrayList<Double>(); for (i in span(n)) { xy.add(cx + s * v[3 * i]); xy.add(cy - s * (v[3 * i + 1] - (hi + lo) / 2)) }
    val ea = ArrayList<Int>(); val eb = ArrayList<Int>(); val ev = ArrayList<Boolean>()
    for (f in fs) {
        var nx = 0.0; var ny = 0.0; var nz = 0.0; var mx = 0.0; var my = 0.0; var mz = 0.0; val m = f.size
        for (k in span(m)) { val i = f[k]; val j = f[(k + 1) % m]; nx = nx + v[3 * i + 1] * v[3 * j + 2] - v[3 * i + 2] * v[3 * j + 1]; ny = ny + v[3 * i + 2] * v[3 * j] - v[3 * i] * v[3 * j + 2]; nz = nz + v[3 * i] * v[3 * j + 1] - v[3 * i + 1] * v[3 * j]; mx = mx + v[3 * i]; my = my + v[3 * i + 1]; mz = mz + v[3 * i + 2] }
        val e = pick(nx * mx + ny * my + nz * mz < 0, -1.0, 1.0); val l = e / max(sqrt(nx * nx + ny * ny + nz * nz), 1e-12); val see = nz * l > 1e-6
        if (see) { val t = sc((-0.4 * nx + 0.7 * ny + 0.6 * nz) * l / 1.005, 0.0, 1.0); val q = ArrayList<Double>(); for (i in f) { q.add(xy[2 * i]); q.add(xy[2 * i + 1]) }; p.poly(q, true).fill(mixC("#B3D4EF", "#EAF4FC", t)).noStroke() }
        for (k in span(m)) { val i = min(f[k], f[(k + 1) % m]); val j = max(f[k], f[(k + 1) % m]); var at = -1; for (g in span(ea.size)) { if (ea[g] == i && eb[g] == j) { at = g } }; if (at < 0) { ea.add(i); eb.add(j); ev.add(see) } else if (see) { ev[at] = true } }
    }
    for (g in span(ea.size)) { if (!ev[g]) { p.line(xy[2 * ea[g]], xy[2 * ea[g] + 1], xy[2 * eb[g]], xy[2 * eb[g] + 1]).dashed().wd(0.8) } }
    for (g in span(ea.size)) { if (ev[g]) { p.line(xy[2 * ea[g]], xy[2 * ea[g] + 1], xy[2 * eb[g]], xy[2 * eb[g] + 1]).wd(1.3) } }
    return xy
}
/** Her yöndeki ([ns]) en uç köşelerin oluşturduğu yüzler (çevresel sırada). */
private fun hull(vs: List<Double>, ns: List<Double>): List<List<Int>> {
    val r = ArrayList<List<Int>>(); val n = vs.size / 3
    for (q in span(ns.size / 3)) {
        val a = ns[3 * q]; val b = ns[3 * q + 1]; val c = ns[3 * q + 2]; var m = -1e9; for (i in span(n)) { m = max(m, vs[3 * i] * a + vs[3 * i + 1] * b + vs[3 * i + 2] * c) }
        val f = ArrayList<Int>(); for (i in span(n)) { if (vs[3 * i] * a + vs[3 * i + 1] * b + vs[3 * i + 2] * c > m - 1e-6) { f.add(i) } }
        // yüzün içinde iki dik eksen ve köşelerin açısı
        var x = 0.0; var y = 0.0; var z = 0.0; val k = f.size.toDouble(); for (i in f) { x = x + vs[3 * i] / k; y = y + vs[3 * i + 1] / k; z = z + vs[3 * i + 2] / k }
        val ux = vs[3 * f[0]] - x; val uy = vs[3 * f[0] + 1] - y; val uz = vs[3 * f[0] + 2] - z; val l = sqrt(a * a + b * b + c * c); val wx = (b * uz - c * uy) / l; val wy = (c * ux - a * uz) / l; val wz = (a * uy - b * ux) / l
        val an = ArrayList<Double>(); for (i in f) { val dx = vs[3 * i] - x; val dy = vs[3 * i + 1] - y; val dz = vs[3 * i + 2] - z; an.add(md(atan2(dx * wx + dy * wy + dz * wz, dx * ux + dy * uy + dz * uz) + 1e-9, 2 * PI)) }
        val g = ArrayList<Int>(); for (o in depthOrder(an)) { g.add(f[o]) }; r.add(g)
    }
    return r
}
private fun rotP(): ParamDef = angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0)
private fun turn(v: ParamValues): Double = v["rot"] + 360 * tm(v) / 8
private fun foldP(): ParamDef = numP("fold", "k", "Katlanma", 0.0, 0.0, 100.0, 5.0, "%")
/** Katlanma oranı 0..1; canlandırmada açık durur, katlanır, kapalı durur, açılır. */
private fun fold(v: ParamValues): Double { val t = tm(v); if (v.time == null) { return v["fold"] / 100 }; val q = md(t, 8.0) / 8; val u = sc(pick(q < 0.5, (q - 0.08) / 0.34, (0.92 - q) / 0.34), 0.0, 1.0); return u * u * (3 - 2 * u) }

internal object InscribedAngleModel : SciModel("sci.geo.inscribed_angle", "Merkez açı ve çevre açı", 1.0, 1.0, "çember, merkez açı, çevre açı, yay, açı", true) {
    override val defs = listOf(angP("alpha", "α", "Çevre açı", 60.0, 5.0, 85.0), numP("c", "C", "C noktasının yeri", 50.0, 3.0, 97.0, 5.0, "%"))
    override val derived = listOf(Derived("β", "Merkez açı", "°", "alpha") { 2 * it["alpha"] })
    override fun label(v: ParamValues) = listOf("β = 2·α", "α = ${nm(v["alpha"], 1)}°; β = ${nm(2 * v["alpha"], 1)}°")
    override val labelSize = 0.05f
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    private fun at(v: ParamValues): Double { val a = v["alpha"]; val t = tm(v); val f = if (v.time != null) 0.5 + 0.44 * sin(2 * PI * t / 8) else v["c"] / 100; return mix(90 + a, 450 - a, f) }
    override fun paint(p: Pen, v: ParamValues) {
        val o = 0.5; val r = 0.37; val al = v["alpha"]; p.circle(o, o, r).wd(1.4); p.arc(o, o, r, r, 90 - al, 2 * al).stroke(BLUE_MARK).wd(2.8)
        val ax = o + r * cos(rd(90 - al)); val ay = o + r * sin(rd(90 - al)); val bx = o + r * cos(rd(90 + al)); val by = ay; val g = at(v); val cx = o + r * cos(rd(g)); val cy = o + r * sin(rd(g))
        p.poly(listOf(ax, ay, o, o, bx, by)).wd(1.2); p.poly(listOf(ax, ay, cx, cy, bx, by)).wd(1.2); p.arc(o, o, 0.07, 0.07, 90 - al, 2 * al).wd(0.9)
        val s = dg(atan2(ay - cy, ax - cx)); p.arc(cx, cy, 0.1, 0.1, s, al).wd(0.8)
        p.dot(o, o, 0.012); p.dot(ax, ay, 0.012); p.dot(bx, by, 0.012); p.dot(cx, cy, 0.012)
        val m = rd(s + al / 2); p.txt(o, o + 0.12, "2α", 0.07); p.txt(cx + 0.15 * cos(m), cy + 0.15 * sin(m), "α", 0.07); p.txt(o + 0.055, o - 0.02, "O", 0.08)
        p.txt(o + (r + 0.06) * cos(rd(90 - al)), o + (r + 0.06) * sin(rd(90 - al)), "A", 0.075); p.txt(o + (r + 0.06) * cos(rd(90 + al)), o + (r + 0.06) * sin(rd(90 + al)), "B", 0.075); p.txt(o + (r + 0.06) * cos(rd(g)), o + (r + 0.06) * sin(rd(g)), "C", 0.075)
    }
    override fun grips(v: ParamValues): List<Grip> { val a = rd(90 - v["alpha"]); val g = rd(at(v)); return listOf(Grip("alpha", 0.5 + 0.37 * cos(a), 0.5 + 0.37 * sin(a)), Grip("c", 0.5 + 0.37 * cos(g), 0.5 + 0.37 * sin(g))) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> {
        val g = dg(atan2(y - 0.5, x - 0.5)); if (key == "alpha") { return mapOf("alpha" to sc(90 - g, 5.0, 85.0)) }
        val a = v["alpha"]; val q = md(g - 90 - a, 360.0) / (360 - 2 * a); return mapOf("c" to sc(pick(q > 1.2, 0.0, q) * 100, 3.0, 97.0))
    }
}

/** Çokgenin ([xy]) [y] çizgisinin altında kalan parçası. */
private fun below(xy: List<Double>, y: Double): List<Double> {
    val r = ArrayList<Double>(); val n = xy.size / 2
    for (i in span(n)) { val j = (i + 1) % n; val y1 = xy[2 * i + 1]; val y2 = xy[2 * j + 1]; if (y1 >= y) { r.add(xy[2 * i]); r.add(y1) }; if ((y1 - y) * (y2 - y) < 0) { r.add(xy[2 * i] + (xy[2 * j] - xy[2 * i]) * (y - y1) / (y2 - y1)); r.add(y) } }
    return r
}
private fun areaOf(xy: List<Double>): Double { val n = xy.size / 2; var a = 0.0; for (i in span(n)) { val j = (i + 1) % n; a = a + xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1] }; return abs(a) / 2 }
/** [f] oranında dolu kabın sıvısı. */
private fun filled(xy: List<Double>, f: Double): List<Double> { var a = 1e9; var b = -1e9; for (i in span(xy.size / 2)) { a = min(a, xy[2 * i + 1]); b = max(b, xy[2 * i + 1]) }; val w = areaOf(xy) * f; for (i in span(30)) { val m = (a + b) / 2; if (areaOf(below(xy, m)) > w) { a = m } else { b = m } }; return below(xy, (a + b) / 2) }

internal object PythagorasModel : SciModel("sci.geo.pythagoras", "Pisagor bağıntısı", 1.0, 1.0, "pisagor, dik üçgen, hipotenüs, kare, 3-4-5", true) {
    override val defs = listOf(numP("a", "a", "a dik kenarı", 3.0, 0.5, 20.0, 1.0), numP("b", "b", "b dik kenarı", 4.0, 0.5, 20.0, 1.0))
    override val derived = listOf(Derived("c", "Hipotenüs", "", "a") { sqrt(it["a"] * it["a"] + it["b"] * it["b"]) })
    override fun label(v: ParamValues) = listOf("c² = a² + b²", "${nm(pw(v["a"], 2.0) + pw(v["b"], 2.0))} = ${nm(pw(v["a"], 2.0))} + ${nm(pw(v["b"], 2.0))}", "c = ${nm(sqrt(pw(v["a"], 2.0) + pw(v["b"], 2.0)), 3)}")
    override fun steps(v: ParamValues): List<String> = st("c = √(a² + b²)", v)
    override fun motionPeriod(v: ParamValues): Double? = 9.0
    private fun u(v: ParamValues): Double = min(0.84 / (2 * v["a"] + v["b"]), 0.88 / (v["a"] + 2 * v["b"]))
    private fun square(p: Pen, xy: List<Double>, side: Double, c: String, w: String, f: Double) {
        p.poly(xy, true).fill(if (f < 1) mixC(c, "#FFFFFF", 0.75) else c).wd(1.2); if (f < 1 && f > 0.002) { p.poly(filled(xy, f), true).fill(w).noStroke().tag("water") }
        val n = rnd(side).toInt(); if (abs(side - rnd(side)) < 1e-6 && n <= 14) { for (k in 1 until n) { val t = k.toDouble() / n.toDouble(); p.line(mix(xy[0], xy[2], t), mix(xy[1], xy[3], t), mix(xy[6], xy[4], t), mix(xy[7], xy[5], t)).wd(0.4); p.line(mix(xy[0], xy[6], t), mix(xy[1], xy[7], t), mix(xy[2], xy[4], t), mix(xy[3], xy[5], t)).wd(0.4) } }
        p.poly(xy, true).wd(1.2)
    }
    override fun paint(p: Pen, v: ParamValues) {
        val u = u(v); val a = v["a"] * u; val b = v["b"] * u; val x = 0.5 - (2 * a + b) / 2 + a; val y = 0.5 + (a + 2 * b) / 2 - b; val c = hypot(v["a"], v["b"])
        var fa = 1.0; var fb = 1.0; var fc = 1.0
        if (v.time != null) { val t = tm(v); val q = md(t, 9.0); fa = 1 - sc((q - 0.8) / 2.6, 0.0, 1.0); fb = 1 - sc((q - 3.8) / 2.6, 0.0, 1.0); fc = ((1 - fa) * a * a + (1 - fb) * b * b) / (a * a + b * b); if (q > 8.2) { fa = (q - 8.2) / 0.8; fb = fa; fc = 1 - fa } }
        square(p, listOf(x, y, x + b, y, x + b, y + b, x, y + b), v["b"], "#C8E6C9", "#A5D6A7", fb); square(p, listOf(x, y - a, x, y, x - a, y, x - a, y - a), v["a"], "#BBDEFB", "#90CAF9", fa)
        square(p, listOf(x, y - a, x + b, y, x + b + a, y - b, x + a, y - a - b), c, "#FFE0B2", "#FFB74D", fc)
        p.poly(listOf(x + b, y, x, y - a, x, y), true).fill("#FFFFFF").wd(1.5); val m = 0.035; p.poly(listOf(x + m, y, x + m, y - m, x, y - m)).wd(0.8)
        val s = sc(min(a, b) * 0.4, 0.035, 0.09); p.txt(x + b / 2, y + b / 2, "b²", sc(b * 0.4, 0.035, 0.09)); p.txt(x - a / 2, y - a / 2, "a²", sc(a * 0.4, 0.035, 0.09)); p.txt(x + (a + b) / 2, y - (a + b) / 2, "c²", 0.09)
        val k = min(s, 0.06); p.txt(x + b * 0.32, y - k * 0.6, "b", k); val z = k * 0.8 / hypot(a, b); p.txt(x + k * 0.5, y - a / 2, "a", k); p.txt(x + b / 2 - a * z, y - a / 2 + b * z, "c", k)
    }
    override fun grips(v: ParamValues): List<Grip> { val u = u(v); val a = v["a"] * u; val b = v["b"] * u; val x = 0.5 - (2 * a + b) / 2 + a; val y = 0.5 + (a + 2 * b) / 2 - b; return listOf(Grip("a", x, y - a), Grip("b", x + b, y)) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> { val u = u(v); val a = v["a"] * u; val b = v["b"] * u; val ox = 0.5 - (2 * a + b) / 2 + a; val oy = 0.5 + (a + 2 * b) / 2 - b; val n = if (key == "a") (oy - y) / u else (x - ox) / u; return mapOf(key to sc(rnd(n * 2) / 2, 0.5, 20.0)) }
}

internal object ConeNetModel : SciModel("sci.geo.cone_net", "Koni açınımı", 1.6, 1.0, "koni, açınım, ana doğru, yanal alan, daire dilimi") {
    override val defs = listOf(numP("r", "r", "Taban yarıçapı", 2.0, 0.5, 20.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 5.7, 0.5, 40.0, 0.5, "cm"), foldP())
    private fun sl(v: ParamValues): Double = hypot(v["r"], v["h"])
    override val derived = listOf(Derived("l", "Ana doğru", "cm", "h") { hypot(it["r"], it["h"]) }, Derived("α", "Daire diliminin açısı", "°", "r") { 360 * it["r"] / hypot(it["r"], it["h"]) }, Derived("A", "Yüzey alanı", "cm²", "r") { PI * it["r"] * (it["r"] + hypot(it["r"], it["h"])) }, Derived("V", "Hacim", "cm³", "h") { PI * it["r"] * it["r"] * it["h"] / 3 })
    override fun steps(v: ParamValues): List<String> = st("l = √(r² + h²)", v) + st("α = 360·r/l", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val r = v["r"]; val h = v["h"]; val l = sl(v); val k = min(0.24 / r, 0.78 / h); val rx = r * k; val ry = rx * 0.29; val ty = 0.84 - h * k; val x = 0.3
        // cisim
        val q = ArrayList<Double>(); q.add(x); q.add(ty); for (i in span(25)) { val a = PI * i.toDouble() / 24; q.add(x + rx * cos(a)); q.add(0.84 + ry * sin(a)) }; p.poly(q, true).fill(NET_B).noStroke()
        p.arc(x, 0.84, rx, ry, 0.0, 180.0).wd(1.3); p.arc(x, 0.84, rx, ry, 180.0, 180.0).dashed().wd(0.8); p.line(x, ty, x - rx, 0.84).wd(1.3); p.line(x, ty, x + rx, 0.84).wd(1.3); p.line(x, ty, x, 0.84).dashed().wd(0.8); p.line(x, 0.84, x + rx, 0.84).dashed().wd(0.8)
        p.poly(listOf(x, 0.81, x + 0.03, 0.81, x + 0.03, 0.84)).wd(0.8); p.dot(x, 0.84, 0.01); p.txt(x - 0.035, (ty + 0.84) / 2, "h", 0.07); p.txt(x + rx / 2, 0.8, "r", 0.07); p.txt(x + rx / 2 + 0.05, (ty + 0.84) / 2, "l", 0.07)
        // açınım: yarıçapı l, merkez açısı 360·r/l olan daire dilimi ve taban dairesi; katlanırken eğim ile sarılma birlikte değişir (uzunluklar korunur)
        val f = fold(v); val half = 180 * r / l; val up = pick(half > 90, -l * cos(rd(half)), 0.0); val wide = pick(half > 90, l, l * sin(rd(half))); val s = min(0.92 / (up + l + 2 * r), 0.42 / max(wide, r)); val oy = 0.04 + s * up
        val end = dg(asin(r / l)); val sg = rd(mix(90.0, end, f)); val c = min(r / l / sin(sg), 1.0); val g = ArrayList<Face3>(); val n = 40; val ca = cos(sg); val sa = sin(sg); val rim = ArrayList<Double>()
        for (i in span(n + 1)) { val t = PI * c * (2 * i.toDouble() / n.toDouble() - 1); rim.add(l * sa * sin(t)); rim.add(l * (ca * sa - sa * ca * cos(t))); rim.add(l * (ca * ca + sa * sa * cos(t))) }
        for (i in span(n)) { g.add(Face3(listOf(0.0, 0.0, 0.0, rim[3 * i], rim[3 * i + 1], rim[3 * i + 2], rim[3 * i + 3], rim[3 * i + 4], rim[3 * i + 5]), NET_B, 0.0, false)); g.add(Face3(listOf(rim[3 * i], rim[3 * i + 1], rim[3 * i + 2], rim[3 * i + 3], rim[3 * i + 4], rim[3 * i + 5]), "#212121", 1.3, true)) }
        for (i in listOf(0, n)) { for (j in span(6)) { val a = j.toDouble() / 6; val b = a + 1.0 / 6; g.add(Face3(listOf(rim[3 * i] * a, rim[3 * i + 1] * a, rim[3 * i + 2] * a, rim[3 * i] * b, rim[3 * i + 1] * b, rim[3 * i + 2] * b), "#212121", 1.3, true)) } }
        val ph = rd(f * (90 + end)); val disc = ArrayList<Double>(); for (i in span(36)) { val t = 2 * PI * i.toDouble() / 36; val d = r + r * sin(t); disc.add(r * cos(t)); disc.add(d * sin(ph)); disc.add(l + d * cos(ph)) }; g.add(Face3(disc, NET_A, 1.3, false))
        faces3(p, g, 0.0, mix(90.0, 104 + end, f), 1.12, mix(oy, 0.14, f), s * mix(1.0, 1.35, f))
        if (f < 0.02) {
            val by = oy + s * (l + r); p.line(1.12, by, 1.12 + s * r, by).dashed().wd(0.8); p.dot(1.12, by, 0.01); p.txt(1.12 + s * r / 2, by - 0.04, "r", 0.07); val a = rd(90 + half); p.txt(1.12 + s * l / 2 * cos(a) - 0.035, oy + s * l / 2 * sin(a) - 0.03, "l", 0.07)
            p.arc(1.12, oy, 0.06, 0.06, 90 - half, 2 * half).wd(0.8); p.txt(1.12, oy + 0.1, "α", 0.06)
        }
    }
}

internal object CylinderNetModel : SciModel("sci.geo.cylinder_net", "Silindir açınımı", 1.6, 1.0, "silindir, açınım, yanal yüz, taban, dikdörtgen") {
    override val defs = listOf(numP("r", "r", "Taban yarıçapı", 3.0, 0.5, 20.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 11.0, 0.5, 60.0, 0.5, "cm"), foldP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "r") { 2 * PI * it["r"] * (it["r"] + it["h"]) }, Derived("V", "Hacim", "cm³", "h") { PI * it["r"] * it["r"] * it["h"] })
    override fun steps(v: ParamValues): List<String> = st("A = 2π·r·(r + h)", v) + st("V = π·r²·h", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val r = v["r"]; val h = v["h"]; val k = min(0.2 / r, 0.68 / h); val rx = r * k; val ry = rx * 0.3; val x = 0.28; val top = 0.5 - h * k / 2; val bot = 0.5 + h * k / 2
        val q = ArrayList<Double>(); q.add(x + rx); q.add(top); for (i in span(25)) { val a = PI * i.toDouble() / 24; q.add(x + rx * cos(a)); q.add(bot + ry * sin(a)) }; q.add(x - rx); q.add(top); p.poly(q, true).fill(NET_C).noStroke()
        p.oval(x, top, rx, ry).fill(NET_A).wd(1.3); p.line(x - rx, top, x - rx, bot).wd(1.3); p.line(x + rx, top, x + rx, bot).wd(1.3); p.arc(x, bot, rx, ry, 0.0, 180.0).wd(1.3); p.arc(x, bot, rx, ry, 180.0, 180.0).dashed().wd(0.8); p.line(x, top, x + rx, top).dashed().wd(0.8); p.dot(x, top, 0.01)
        p.txt(x + rx / 2, top - 0.035, "r", 0.065); p.txt(x + rx + 0.04, 0.5, "h", 0.07)
        val f = fold(v); val s = min(0.8 / (2 * PI * r), 0.92 / (h + 4 * r)); val g = ArrayList<Face3>(); val n = 40; val m = ArrayList<Double>()
        // yanal yüz, uzunluğu 2πr kalarak yarıçapı r/k olan yaya sarılır
        for (i in span(n + 1)) { val a = PI * r * (2 * i.toDouble() / n.toDouble() - 1); if (f < 0.001) { m.add(a); m.add(0.0) } else { val c = r / f; m.add(c * sin(a / c)); m.add(c * (1 - cos(a / c))) } }
        for (i in span(n)) {
            val x1 = m[2 * i]; val y1 = m[2 * i + 1]; val x2 = m[2 * i + 2]; val y2 = m[2 * i + 3]; g.add(Face3(listOf(x1, y1, -h / 2, x2, y2, -h / 2, x2, y2, h / 2, x1, y1, h / 2), NET_C, 0.0, false))
            for (z in listOf(-h / 2, h / 2)) { g.add(Face3(listOf(x1, y1, z, x2, y2, z), "#212121", 1.3, true)) }
        }
        for (i in listOf(0, n)) { g.add(Face3(listOf(m[2 * i], m[2 * i + 1], -h / 2, m[2 * i], m[2 * i + 1], h / 2), "#212121", 1.3, true)) }
        val ph = rd(90 * f); for (e in listOf(-1.0, 1.0)) { val d1 = ArrayList<Double>(); for (i in span(36)) { val t = 2 * PI * i.toDouble() / 36; val d = r + r * sin(t); d1.add(r * cos(t)); d1.add(d * sin(ph)); d1.add(e * (h / 2 + d * cos(ph))) }; g.add(Face3(d1, NET_A, 1.3, false)) }
        faces3(p, g, 0.0, mix(90.0, 112.0, f), 1.1, 0.5 - s * r * 0.4 * f, s * mix(1.0, 1.2, f))
        if (f < 0.02) {
            val w = PI * r * s; val ty = 0.5 - s * (h / 2 + r); p.line(1.1, ty, 1.1 + s * r, ty).dashed().wd(0.8); p.txt(1.1 + s * r / 2, ty - 0.035, "r", 0.065); p.txt(min(1.1 + w + 0.04, 1.56), 0.5, "h", 0.07); p.txt(1.1 - w * 0.6, 0.5, "2πr", 0.07); val y = 0.5 + min(0.07, s * h * 0.3); p.dim(1.1 - w, y, 1.1 + w, y)
        }
    }
}

internal object PyramidNetModel : SciModel("sci.geo.pyramid_net", "Kare piramit açınımı", 1.0, 1.0, "piramit, açınım, kare dik piramit, yanal yüz, taban", true) {
    override val defs = listOf(numP("a", "a", "Taban ayrıtı", 4.0, 0.5, 40.0, 0.5, "cm"), numP("H", "H", "Cisim yüksekliği", 2.2, 0.5, 40.0, 0.5, "cm"), foldP())
    override val derived = listOf(Derived("h", "Yan yüz yüksekliği", "cm", "H") { hypot(it["H"], it["a"] / 2) }, Derived("A", "Yüzey alanı", "cm²", "a") { it["a"] * it["a"] + 2 * it["a"] * hypot(it["H"], it["a"] / 2) }, Derived("V", "Hacim", "cm³", "H") { it["a"] * it["a"] * it["H"] / 3 })
    override fun steps(v: ParamValues): List<String> = st("h = √(H² + (a/2)²)", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val a = v["a"]; val e = a / 2; val sl = hypot(v["H"], e); val f = fold(v); val ph = f * (PI - atan2(v["H"], e)); val s = 0.8 / (a + 2 * sl); val d = e + sl * cos(ph); val y = sl * sin(ph); val g = ArrayList<Face3>()
        g.add(Face3(listOf(-e, 0.0, -e, e, 0.0, -e, e, 0.0, e, -e, 0.0, e), NET_A, 0.0, false))
        g.add(Face3(listOf(-e, 0.0, -e, e, 0.0, -e, 0.0, y, -d), NET_B, 1.3, false)); g.add(Face3(listOf(e, 0.0, -e, e, 0.0, e, d, y, 0.0), NET_B, 1.3, false)); g.add(Face3(listOf(e, 0.0, e, -e, 0.0, e, 0.0, y, d), NET_B, 1.3, false)); g.add(Face3(listOf(-e, 0.0, e, -e, 0.0, -e, -d, y, 0.0), NET_B, 1.3, false))
        val z = min(mix(1.0, 1.7, f), 0.62 / (s * max(a * 1.35, v["H"]))); faces3(p, g, -28 * f, mix(90.0, 24.0, f), 0.5, 0.5 + s * z * v["H"] * 0.4 * f, s * mix(1.0, z, f))
        if (f < 0.02) { val h = s * e; p.poly(listOf(0.5 - h, 0.5 - h, 0.5 + h, 0.5 - h, 0.5 + h, 0.5 + h, 0.5 - h, 0.5 + h), true).stroke("#FFFFFF").wd(1.6); p.poly(listOf(0.5 - h, 0.5 - h, 0.5 + h, 0.5 - h, 0.5 + h, 0.5 + h, 0.5 - h, 0.5 + h), true).dashed().wd(0.9); p.line(0.5, 0.5 - h, 0.5, 0.1).dotted().wd(0.8); p.txt(0.53, 0.1 + s * sl * 0.6, "h", 0.065); p.txt(0.5, 0.5 + h - 0.045, "a", 0.07) }
    }
}

internal object CubeNetModel : SciModel("sci.geo.cube_net", "Küp açınımı", 1.0, 0.75, "küp, açınım, yüz, ayrıt") {
    override val defs = listOf(numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), foldP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "a") { 6 * it["a"] * it["a"] }, Derived("V", "Hacim", "cm³", "a") { pw(it["a"], 3.0) })
    override fun steps(v: ParamValues): List<String> = st("A = 6·a²", v) + st("V = a³", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val f = fold(v); val ph = f * PI / 2; val c = cos(ph); val n = sin(ph); val e = 0.5; val d = e + c; val g = ArrayList<Face3>()
        g.add(Face3(listOf(-e, 0.0, -e, e, 0.0, -e, e, 0.0, e, -e, 0.0, e), NET_B, 1.2, false)); g.add(Face3(listOf(-e, 0.0, -e, -d, n, -e, -d, n, e, -e, 0.0, e), NET_A, 1.2, false)); g.add(Face3(listOf(e, 0.0, -e, d, n, -e, d, n, e, e, 0.0, e), NET_C, 1.2, false))
        val x = d + cos(2 * ph); val y = n + sin(2 * ph); g.add(Face3(listOf(d, n, -e, x, y, -e, x, y, e, d, n, e), "#F3E5F5", 1.2, false)); g.add(Face3(listOf(-e, 0.0, -e, e, 0.0, -e, e, n, -d, -e, n, -d), "#FFFDE7", 1.2, false)); g.add(Face3(listOf(-e, 0.0, e, e, 0.0, e, e, n, d, -e, n, d), "#FCE4EC", 1.2, false))
        faces3(p, g, -32 * f, mix(90.0, 24.0, f), mix(0.39, 0.5, f), mix(0.375, 0.53, f), mix(0.22, 0.36, f))
        if (f < 0.02) { val s = 0.22; val x0 = 0.06; val y0 = 0.265; for (l in listOf(listOf(x0 + s, y0, x0 + 2 * s, y0), listOf(x0 + s, y0 + s, x0 + 2 * s, y0 + s), listOf(x0 + s, y0, x0 + s, y0 + s), listOf(x0 + 2 * s, y0, x0 + 2 * s, y0 + s), listOf(x0 + 3 * s, y0, x0 + 3 * s, y0 + s))) { p.line(l[0], l[1], l[2], l[3]).stroke("#FFFFFF").wd(1.8); p.line(l[0], l[1], l[2], l[3]).dashed().wd(0.9) } }
    }
}

internal object SphereModel : SciModel("sci.geo.sphere", "Küre", 1.0, 1.0, "küre, yarıçap, büyük çember, merkez, cisim", true) {
    override val defs = listOf(numP("r", "r", "Yarıçap", 5.0, 0.1, 1000.0, 0.5, "cm"), rotP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "r") { 4 * PI * it["r"] * it["r"] }, Derived("V", "Hacim", "cm³", "r") { 4 * PI * pw(it["r"], 3.0) / 3 })
    override fun steps(v: ParamValues): List<String> = st("A = 4π·r²", v) + st("V = 4π·r³/3", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val c = 0.5; val r = 0.4; p.circle(c, c, r).fill("#EEF6FB").wd(1.4); p.oval(c - r * 0.38, c - r * 0.42, r * 0.22, r * 0.13, -35.0).fill("#FFFFFF").noStroke().op(0.8)
        val a = turn(v); val e = asin(0.26)
        // dönerken görünen meridyen (ön yarısı düz, arka yarısı kesikli)
        if (v.time != null || v["rot"] != 0.0) { for (k in span(3)) { val f = ArrayList<Double>(); val b = ArrayList<Double>(); val m = rd(a + 60 * k.toDouble()); for (i in span(49)) { val t = 2 * PI * i.toDouble() / 48; val y = sin(t); val z = cos(t) * cos(m); val x = c + r * cos(t) * sin(m); val yy = c - r * (y * cos(e) - z * sin(e)); val near = y * sin(e) + z * cos(e) >= 0; if (near) { f.add(x); f.add(yy) } else { b.add(x); b.add(yy) } }; arcs(p, f, false); arcs(p, b, true) } }
        p.arc(c, c, r, r * 0.26, 0.0, 180.0).wd(1.2); p.arc(c, c, r, r * 0.26, 180.0, 180.0).dashed().wd(0.8); val x = c + r * cos(rd(a)); val y = c - r * 0.26 * sin(rd(a)); p.line(c, c, x, y).wd(1.1); p.dot(c, c, 0.012); p.txt(c - 0.04, c + 0.045, "O", 0.075); p.txt((c + x) / 2, (c + y) / 2 - 0.045, "r", 0.075)
    }
    /** Dizideki kopukluklardan (ön/arka geçişi) bölünmüş yaylar. */
    private fun arcs(p: Pen, l: List<Double>, back: Boolean) { var q = ArrayList<Double>(); for (i in span(l.size / 2)) { if (q.size > 0 && hypot(l[2 * i] - q[q.size - 2], l[2 * i + 1] - q[q.size - 1]) > 0.12) { if (q.size > 3) { arc(p, q, back) }; q = ArrayList<Double>() }; q.add(l[2 * i]); q.add(l[2 * i + 1]) }; if (q.size > 3) { arc(p, q, back) } }
    private fun arc(p: Pen, q: List<Double>, back: Boolean) { if (back) { p.poly(q).stroke("#78909C").dashed().wd(0.6) } else { p.poly(q).stroke("#546E7A").wd(0.8) } }
}

internal object CuboidModel : SciModel("sci.geo.cuboid", "Dikdörtgenler prizması", 1.3, 1.0, "prizma, dikdörtgenler prizması, kutu, ayrıt, hacim, cisim") {
    override val defs = listOf(numP("a", "a", "a ayrıtı", 9.0, 0.5, 100.0, 0.5, "cm"), numP("b", "b", "b ayrıtı", 5.5, 0.5, 100.0, 0.5, "cm"), numP("c", "c", "c ayrıtı", 5.0, 0.5, 100.0, 0.5, "cm"), rotP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "a") { 2 * (it["a"] * it["b"] + it["b"] * it["c"] + it["a"] * it["c"]) }, Derived("V", "Hacim", "cm³", "a") { it["a"] * it["b"] * it["c"] }, Derived("d", "Cisim köşegeni", "cm", "a") { sqrt(pw(it["a"], 2.0) + pw(it["b"], 2.0) + pw(it["c"], 2.0)) })
    override fun steps(v: ParamValues): List<String> = st("A = 2·(a·b + b·c + a·c)", v) + st("V = a·b·c", v) + st("d = √(a² + b² + c²)", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val x = v["a"] / 2; val z = v["b"] / 2; val y = v["c"] / 2; val q = solid3(p, listOf(-x, -y, -z, -x, -y, z, -x, y, -z, -x, y, z, x, -y, -z, x, -y, z, x, y, -z, x, y, z), listOf(listOf(0, 1, 3, 2), listOf(4, 5, 7, 6), listOf(0, 1, 5, 4), listOf(2, 3, 7, 6), listOf(0, 2, 6, 4), listOf(1, 3, 7, 5)), turn(v) - 32, 20.0, 1.06, 0.8, 0.65, 0.5)
        val names = listOf("a", "b", "c"); val e = listOf(5, 1, 5, 4, 1, 3); for (k in span(3)) { val i = e[2 * k]; val j = e[2 * k + 1]; val mx = (q[2 * i] + q[2 * j]) / 2; val my = (q[2 * i + 1] + q[2 * j + 1]) / 2; val l = max(hypot(mx - 0.65, my - 0.5), 1e-6); p.txt(mx + (mx - 0.65) / l * 0.06, my + (my - 0.5) / l * 0.06, names[k], 0.08) }
    }
}

internal object FrustumModel : SciModel("sci.geo.frustum", "Kesik piramit", 1.0, 1.0, "kesik piramit, piramit, cisim, gizli ayrıt", true) {
    override val defs = listOf(numP("a", "a", "Alt taban ayrıtı", 4.0, 0.5, 100.0, 0.5, "cm"), numP("b", "b", "Üst taban ayrıtı", 2.0, 0.1, 100.0, 0.5, "cm"), numP("h", "h", "Yükseklik", 3.0, 0.5, 100.0, 0.5, "cm"), rotP())
    override val derived = listOf(Derived("V", "Hacim", "cm³", "h") { it["h"] * (it["a"] * it["a"] + it["a"] * it["b"] + it["b"] * it["b"]) / 3 })
    override fun steps(v: ParamValues): List<String> = st("V = h·(a² + a·b + b²)/3", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) { val a = v["a"] / 2; val b = v["b"] / 2; val h = v["h"] / 2; solid3(p, listOf(-a, -h, -a, a, -h, -a, a, -h, a, -a, -h, a, -b, h, -b, b, h, -b, b, h, b, -b, h, b), listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, 7), listOf(0, 1, 5, 4), listOf(1, 2, 6, 5), listOf(2, 3, 7, 6), listOf(3, 0, 4, 7)), turn(v) - 28, 20.0, 0.84, 0.8, 0.5, 0.5) }
}

internal object OctahedronModel : SciModel("sci.geo.octahedron", "Düzgün sekizyüzlü", 1.0, 1.0, "sekizyüzlü, oktahedron, düzgün çokyüzlü, platon cismi, cisim", true) {
    override val defs = listOf(numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), rotP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "a") { 2 * sqrt(3.0) * it["a"] * it["a"] }, Derived("V", "Hacim", "cm³", "a") { sqrt(2.0) * pw(it["a"], 3.0) / 3 })
    override fun steps(v: ParamValues): List<String> = st("A = 2·√3·a²", v) + st("V = √2·a³/3", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) { solid3(p, listOf(1.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, -1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, -1.0), listOf(listOf(0, 2, 4), listOf(4, 2, 1), listOf(1, 2, 5), listOf(5, 2, 0), listOf(0, 3, 4), listOf(4, 3, 1), listOf(1, 3, 5), listOf(5, 3, 0)), turn(v) + 22, 16.0, 0.8, 0.88, 0.5, 0.5) }
}

internal object DodecahedronModel : SciModel("sci.geo.dodecahedron", "Düzgün onikiyüzlü", 1.0, 1.0, "onikiyüzlü, dodekahedron, düzgün çokyüzlü, platon cismi, beşgen, cisim", true) {
    override val defs = listOf(numP("a", "a", "Ayrıt uzunluğu", 5.0, 0.5, 100.0, 0.5, "cm"), rotP())
    override val derived = listOf(Derived("A", "Yüzey alanı", "cm²", "a") { 3 * sqrt(25 + 10 * sqrt(5.0)) * it["a"] * it["a"] }, Derived("V", "Hacim", "cm³", "a") { (15 + 7 * sqrt(5.0)) * pw(it["a"], 3.0) / 4 })
    override fun steps(v: ParamValues): List<String> = st("A = 3·√(25 + 10·√5)·a²", v) + st("V = (15 + 7·√5)·a³/4", v)
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val f = (1 + sqrt(5.0)) / 2; val g = 1 / f; val vs = ArrayList<Double>(); val ns = ArrayList<Double>(); val u = listOf(-1.0, 1.0)
        for (x in u) { for (y in u) { for (z in u) { vs.addAll(listOf(x, y, z)) } } }
        for (a in u) { for (b in u) { vs.addAll(listOf(0.0, a * g, b * f)); vs.addAll(listOf(a * g, b * f, 0.0)); vs.addAll(listOf(a * f, 0.0, b * g)); ns.addAll(listOf(0.0, a * f, b)); ns.addAll(listOf(a, 0.0, b * f)); ns.addAll(listOf(a * f, b, 0.0)) } }
        solid3(p, vs, hull(vs, ns), turn(v) + 14, 48.0, 0.84, 0.84, 0.5, 0.5)
    }
}

internal val SCI_SOLIDS: List<ParamModel> = listOf(InscribedAngleModel, PythagorasModel, ConeNetModel, CylinderNetModel, PyramidNetModel, CubeNetModel, SphereModel, CuboidModel, FrustumModel, OctahedronModel, DodecahedronModel)
