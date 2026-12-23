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


// v64 K13 (biyoloji B6): insan sistemleri.

private const val OXY: String = "#E53935"
private const val DEOXY: String = "#1E6FC0"
private fun tag(p: Pen, x: Double, y: Double, s: String, ax: Double, ay: Double) { val t = p.tw(s, 0.04); val side = ax > x + t || ax < x; val lx = pick(ax > x + t, x + t + 0.012, pick(ax < x, x - 0.012, x + t / 2)); p.line(lx, y + pick(side, 0.0, pick(ay > y, 0.03, -0.03)), ax, ay).stroke("#455A64").wd(0.8); p.dot(ax, ay, 0.007, "#455A64"); p.txtL(x, y, s, 0.04) }
private fun run(p: Pen, v: ParamValues, xy: List<Double>, sec: Double, n: Int, r: Double, c: String) { if (v.time != null) { for (i in span(n)) { val a = along(xy, md(tm(v) / sec + i.toDouble() / n.toDouble(), 1.0)); art(p).ball(a[0], a[1], r, r, 0.0, c) } } }

/** Kısa bir evrede (a..b) 0→1→0 tepe. */
private fun bump(u: Double, a: Double, b: Double): Double = pick(u > a && u < b, pw(sin(PI * (u - a) / (b - a)), 0.8), 0.0)
/** Çizim üstünde okunur yazı (beyaz zeminli). */
internal fun halo(p: Pen, x: Double, y: Double, s: String, z: Double) { val w = p.tw(s, z) + z * 0.55; p.rrect(x - w / 2 - z * 0.1, y - z * 0.72, w, z * 1.44, z * 0.45).fill("#FFFFFF").noStroke().op(0.8); p.txt(x, y, s, z) }
private const val SKIN: String = "#F3C6A5"
private const val MEAT: String = "#C4524C"
private const val VBLUE: String = "#4F74C4"
private const val VRED: String = "#D8433F"
/** Damar boyunca renk geçişi: [xy] yolunda [c0]'dan [c1]'e. */
private fun vessel(a: Art, xy: List<Double>, r: Double, c0: String, c1: String) { a.tube(xy, r, r, c0, false); val q = cat(xy, false, 7); val n = q.size / 2; val m = 8; for (i in span(m)) { val u = (i.toDouble() + 1) / m.toDouble(); val s = (n - 1) * (i + 2) / (m + 2); val l = ArrayList<Double>(); for (j in span(n - s)) { l.add(q[2 * (s + j)]); l.add(q[2 * (s + j) + 1]) }; if (l.size >= 6) { a.tubeRaw(l, r, mixC(c0, c1, u)) } } }
/** Kas gövdesi: iki ucu kiriş, lifli; [pts] eksen, [w] en geniş yarıçap. */
internal fun muscleArt(a: Art, pts: List<Double>, w: Double, c: String) {
    val q = cat(pts, false, 8); val n = q.size / 2; val up = ArrayList<Double>(); val dn = ArrayList<Double>(); for (i in span(n)) { val u = i.toDouble() / (n - 1).toDouble(); val b0 = max(i - 1, 0); val e = min(i + 1, n - 1); val dx = q[2 * e] - q[2 * b0]; val dy = q[2 * e + 1] - q[2 * b0 + 1]; val l = max(hypot(dx, dy), 1e-9); val r = w * (0.13 + 0.87 * pw(max(sin(PI * sc((u - 0.08) / 0.84, 0.0, 1.0)), 0.0), 1.25)); up.add(q[2 * i] - dy / l * r); up.add(q[2 * i + 1] + dx / l * r); dn.add(q[2 * i] + dy / l * r); dn.add(q[2 * i + 1] - dx / l * r) }
    val o = ArrayList<Double>(); for (z in up) { o.add(z) }; for (i in span(n)) { o.add(dn[2 * (n - 1 - i)]); o.add(dn[2 * (n - 1 - i) + 1]) }; a.body(o, c, w * 0.75, 6, 1.1)
    for (j in span(7)) { val t = (j.toDouble() + 1) / 8; val l = ArrayList<Double>(); for (i in span(n)) { if (i > n / 7 && i < n - n / 7) { l.add(mix(up[2 * i], dn[2 * i], t)); l.add(mix(up[2 * i + 1], dn[2 * i + 1], t)) } }; a.poly(l, mixC(c, "#3A0A0A", 0.3), 0.7) }
    for (s in span(2)) { val l = ArrayList<Double>(); for (i in span(n / 7 + 2)) { val z = if (s == 0) i else n - 1 - i; l.add(q[2 * z]); l.add(q[2 * z + 1]) }; a.cord(l, w * 0.15, w * 0.24, "#EFE6D2") }
}
internal object CirculationModel : SciModel("sci.bio.circulation", "Büyük ve küçük dolaşım", 1.5, 1.0, "dolaşım, kalp, küçük dolaşım, büyük dolaşım, nabız, tansiyon, atardamar, toplardamar") {
    override val labelRight = true
    override val defs = listOf(numP("HR", "N", "Nabız", 72.0, 30.0, 200.0, 1.0, "atım/dk"), numP("SV", "Va", "Atım hacmi", 70.0, 30.0, 150.0, 5.0, "mL"), numP("sys", "Pb", "Büyük tansiyon", 120.0, 60.0, 220.0, 1.0, "mmHg"), numP("dia", "Pk", "Küçük tansiyon", 80.0, 30.0, 140.0, 1.0, "mmHg"))
    override val derived = listOf(Derived("Q", "Kalbin dakikada pompaladığı kan", "L/dk", "HR") { it["HR"] * it["SV"] / 1000 }, Derived("Po", "Ortalama basınç", "mmHg", "sys") { it["dia"] + (it["sys"] - it["dia"]) / 3 })
    override fun label(v: ParamValues): List<String> = listOf("Q = N·Va = ${nm(v["HR"] * v["SV"] / 1000)} L/dk", "${nm(v["sys"], 0)}/${nm(v["dia"], 0)} mmHg")
    override fun notes(v: ParamValues): List<String> { val s = v["sys"]; val d = v["dia"]; return if (d >= s) listOf("BP_ORDER") else if (s >= 140 || d >= 90) listOf("BP_HIGH") else if (s < 90 || d < 60) listOf("BP_LOW") else emptyList() }
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val bpm = v["HR"]; val on = v.time != null; val u = pick(on, md(tm(v) * min(bpm / 60, 2.0), 1.0), 0.0); val sa = pick(on, bump(u, 0.0, 0.2), 0.0); val sv = pick(on, bump(u, 0.22, 0.6), 0.0); val a = art(p)
        val lungOut = listOf(0.5, 0.42, 0.36, 0.385, 0.3, 0.3, 0.34, 0.2, 0.46, 0.17); val lungIn = listOf(0.74, 0.17, 0.86, 0.2, 0.9, 0.3, 0.84, 0.4, 0.75, 0.475); val bodyOut = listOf(0.67, 0.375, 0.85, 0.47, 0.98, 0.62, 0.95, 0.8, 0.76, 0.87); val bodyIn = listOf(0.44, 0.87, 0.31, 0.86, 0.25, 0.79, 0.3, 0.725, 0.42, 0.735, 0.505, 0.72, 0.519, 0.67)
        vessel(a, lungOut, 0.022, VBLUE, VBLUE); vessel(a, lungIn, 0.022, VRED, VRED); vessel(a, bodyOut, 0.024, VRED, VRED); vessel(a, bodyIn, 0.024, VBLUE, VBLUE)
        lungsArt(artAt(p, 0.6 - 0.55 * 0.27, 0.015, 0.27), pick(on, (1 - cos(2 * PI * tm(v) / 6 * 2)) / 2, 0.0), true)
        // vücut kılcalları: atardamar ucundan toplardamar ucuna renk değiştirir
        a.blob(listOf(0.6, 0.76, 0.74, 0.79, 0.79, 0.87, 0.73, 0.96, 0.6, 0.985, 0.47, 0.96, 0.41, 0.87, 0.46, 0.79), "#F2C5A8", 0.05); for (i in span(7)) { val y = 0.805 + 0.024 * i.toDouble(); val w = 0.02 * sin(i.toDouble() * 2.3); val m = 6; for (j in span(m)) { val x0 = mix(0.765, 0.435, j.toDouble() / m.toDouble()); val x1 = mix(0.765, 0.435, (j.toDouble() + 1.1) / m.toDouble()); val yy = 0.872; val f0 = sin(PI * j.toDouble() / m.toDouble()); val f1 = sin(PI * min((j.toDouble() + 1.1) / m.toDouble(), 1.0)); a.cord(listOf(x0, yy + (y - yy) * f0, (x0 + x1) / 2, yy + (y - yy) * (f0 + f1) / 2 + w * 0.2, x1, yy + (y - yy) * f1), 0.0062, 0.0062, mixC(VRED, VBLUE, j.toDouble() / (m - 1).toDouble())) } }
        val k = 0.33; heartArt(artAt(p, 0.6 - 0.52 * k, 0.33, k), false, sv, sa, 1 - sv, sv)
        run(p, v, lungOut, 6.0, 4, 0.013, "#6E8FD0"); run(p, v, lungIn, 6.0, 4, 0.013, "#F0776E"); run(p, v, bodyOut, 6.0, 5, 0.013, "#F0776E"); run(p, v, bodyIn, 6.0, 5, 0.013, "#6E8FD0")
        halo(p, 0.6, 0.255, "akciğer", 0.042); halo(p, 0.6, 0.94, "vücut", 0.042)
        p.txtL(1.05, 0.2, "küçük dolaşım", 0.045); p.txtL(1.05, 0.78, "büyük dolaşım", 0.045); a.ball(1.065, 0.42, 0.013, 0.013, 0.0, VRED); p.txtL(1.09, 0.42, "oksijence zengin", 0.036, OXY); a.ball(1.065, 0.49, 0.013, 0.013, 0.0, VBLUE); p.txtL(1.09, 0.49, "oksijence fakir", 0.036, DEOXY)
        p.dot(0.665, 0.505, 0.006, "#455A64"); p.line(0.665, 0.505, 1.04, 0.6).stroke("#455A64").wd(0.8); p.txtL(1.05, 0.6, "kulakçık", 0.04); p.dot(0.66, 0.6, 0.006, "#455A64"); p.line(0.66, 0.6, 1.04, 0.67).stroke("#455A64").wd(0.8); p.txtL(1.05, 0.67, "karıncık", 0.04)
    }
}

internal object BreathingModel : SciModel("sci.bio.breathing", "Soluk alıp verme", 1.4, 1.0, "solunum, diyafram, kaburga, soluk alma, soluk verme, akciğer hacmi, basınç") {
    override val labelRight = true
    override val defs = listOf(numP("q", "%", "Soluk alma", 0.0, 0.0, 100.0, 10.0), numP("VT", "Vs", "Soluk hacmi", 0.5, 0.1, 4.0, 0.1, "L"), numP("f", "f", "Dakikadaki soluk", 14.0, 4.0, 60.0, 1.0, "1/dk"))
    override val derived = listOf(Derived("Vd", "Dakikadaki soluk hacmi", "L/dk", "VT") { it["VT"] * it["f"] })
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    private fun into(v: ParamValues): Boolean = if (v.time == null) v["q"] >= 50 else md(tm(v), 4.0) < 2
    override fun label(v: ParamValues): List<String> = listOf("Vd = Vs·f = ${nm(v["VT"] * v["f"], 1)} L/dk")
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else (1 - cos(PI * tm(v) / 2)) / 2; val e = 0.03 * q; val x = 0.45; val a = art(p)
        // gövde: deri, kas, göğüs boşluğu
        val sk = listOf(x - 0.085, 0.0, x - 0.09, 0.1, x - 0.2, 0.17, x - 0.34 - e, 0.23, x - 0.4 - e, 0.36, x - 0.385 - e * 1.4, 0.6, x - 0.36 - e, 0.8, x - 0.355 - e * 0.6, 0.98); val o = ArrayList<Double>(); val l = cat(sk, false, 6); val m = l.size / 2; for (z in l) { o.add(z) }; for (i in span(m)) { o.add(2 * x - l[2 * (m - 1 - i)]); o.add(l[2 * (m - 1 - i) + 1]) }; a.body(o, SKIN, 0.03, 3, 1.4); val inn = inset(o, 0.03, 0.0, 0.0); a.flat(inn, "#C9655C", 0.7); a.flat(inset(o, 0.055, 0.0, 0.0), "#6E2B33", 0.6)
        val dy = 0.75 + 0.075 * q; a.flat(listOf(x - 0.31 - e, 0.86, x + 0.31 + e, 0.86, x + 0.3, 0.945, x - 0.3, 0.945), "#8F3F3A", 0.0)
        a.blob(listOf(x - 0.29, 0.93, x - 0.27, 0.86 + 0.02 * q, x - 0.1, 0.83 + 0.05 * q, x + 0.06, 0.88, x + 0.02, 0.94, x - 0.15, 0.95), "#9A3F33", 0.05); a.blob(listOf(x + 0.06, 0.9, x + 0.13, 0.85 + 0.04 * q, x + 0.27, 0.87 + 0.02 * q, x + 0.27, 0.93, x + 0.12, 0.95), "#E29A84", 0.04)
        a.tube(listOf(x, 0.0, x, 0.08, x, 0.16), 0.0285, 0.0285, "#F0D9CB", false); for (i in span(5)) { a.line(listOf(x - 0.024, 0.012 + 0.024 * i.toDouble(), x, 0.021 + 0.024 * i.toDouble(), x + 0.024, 0.012 + 0.024 * i.toDouble()), "#9FB0BC", 2.0) }; lungsArt(artAt(p, x - 0.55 * 0.68, 0.125, 0.68), q, false)
        val dl = listOf(x - 0.315 - e, 0.88, x - 0.24, mix(dy, 0.86, 0.32), x - 0.13, dy, x, dy + 0.018, x + 0.13, dy, x + 0.24, mix(dy, 0.86, 0.32), x + 0.315 + e, 0.88); a.tube(dl, pick(true, 0.012 + 0.006 * q, 0.0), 0.012 + 0.006 * q, "#B23A34", true)
        // kaburga kesitleri ve aralarındaki kaslar
        for (s in listOf(-1.0, 1.0)) { for (i in span(6)) { val y = 0.29 + 0.093 * i.toDouble() - e * 0.9; val z = x + s * (0.325 + 0.018 * sin(PI * (i.toDouble() + 0.6) / 6) + e * 1.2); if (i < 5) { for (j in span(4)) { a.line(listOf(z - 0.012 + 0.008 * j.toDouble(), y + 0.024, z - 0.008 + 0.008 * j.toDouble(), y + 0.068), "#8E2F2B", 1.1) } }; a.body(ring(z, y, 0.021, 0.027, s * (18 - 14 * q), 22), "#EFE3C6", 0.012, 3, 1.0); a.flat(ring(z, y, 0.0085, 0.012, s * 18, 14), "#D98A72", 0.4) } }
        val into = into(v); p.vec(x + 0.13, pick(into, 0.015, 0.13), x + 0.13, pick(into, 0.13, 0.015), "", Sc.BLUE); p.txtL(0.92, 0.22, sel(into, "Soluk alma", "Soluk verme"), 0.055, Sc.BLUE)
        p.txtL(0.92, 0.35, sel(into, "Diyafram kasılır, düzleşir", "Diyafram gevşer, kubbeleşir"), 0.034); p.txtL(0.92, 0.45, sel(into, "Kaburgalar yükselir", "Kaburgalar alçalır"), 0.034); p.txtL(0.92, 0.55, sel(into, "Akciğer hacmi artar", "Akciğer hacmi azalır"), 0.034); p.txtL(0.92, 0.65, sel(into, "İç basınç düşer, hava girer", "İç basınç artar, hava çıkar"), 0.034)
        tag(p, 0.92, 0.86, "diyafram", x + 0.27, mix(dy, 0.88, 0.55)); p.vec(x, dy + pick(into, 0.03, 0.12), x, dy + pick(into, 0.12, 0.03), "", "#FFEB3B")
    }
}

internal object AlveolusModel : SciModel("sci.bio.alveolus", "Alveolde gaz değişimi", 1.4, 1.0, "alveol, kılcal damar, gaz değişimi, oksijen, karbondioksit, kısmi basınç, difüzyon") {
    override val defs = listOf(numP("ao", "PaO₂", "Alveolde O₂ basıncı", 100.0, 20.0, 150.0, 5.0, "mmHg"), numP("vo", "PvO₂", "Kirli kanda O₂ basıncı", 40.0, 10.0, 100.0, 5.0, "mmHg"), numP("ac", "PaCO₂", "Alveolde CO₂ basıncı", 40.0, 10.0, 80.0, 1.0, "mmHg"), numP("vc", "PvCO₂", "Kirli kanda CO₂ basıncı", 46.0, 10.0, 90.0, 1.0, "mmHg"))
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun notes(v: ParamValues): List<String> { val r = ArrayList<String>(); if (v["ao"] <= v["vo"]) { r.add("O2_BACK") }; if (v["vc"] <= v["ac"]) { r.add("CO2_BACK") }; return r }
    override fun paint(p: Pen, v: ParamValues) {
        val cx = 0.7; val cy = 0.45; val a = art(p)
        // alveol kesesi: komşu alveoller, tek katlı epitel
        for (s in listOf(-1.0, 1.0)) { a.blob(listOf(cx + s * 0.06, 0.04, cx + s * 0.22, 0.0, cx + s * 0.36, 0.06, cx + s * 0.4, 0.18, cx + s * 0.3, 0.25, cx + s * 0.16, 0.2), "#EFA9A8", 0.05) }
        a.body(ring(cx, cy, 0.29, 0.28, 0.0, 64), "#E9A3A0", 0.02, 3, 1.4); a.tube(listOf(cx, 0.0, cx, 0.1, cx, 0.22), 0.085, 0.075, "#F0C1B8", false); a.flat(ring(cx, cy, 0.262, 0.252, 0.0, 60), "#E9F4FB", 0.8); a.flat(listOf(cx - 0.055, 0.0, cx + 0.055, 0.0, cx + 0.05, 0.23, cx - 0.05, 0.23), "#E9F4FB", 0.0); a.flat(ring(cx - 0.03, cy - 0.03, 0.19, 0.18, 0.0, 44), "#F6FBFE", 0.0); for (i in span(14)) { val t = 2 * PI * i.toDouble() / 14 + 0.12; if (t < 4.2 || t > 5.2) { a.body(ring(cx + 0.276 * cos(t), cy + 0.266 * sin(t), 0.03, 0.0115, dg(t) + 90, 16), "#C9777A", 0.005, 2, 0.6) } }
        // kılcal damar: kirliden temize renk değiştirir
        val w = ArrayList<Double>(); w.add(0.06); w.add(0.2); w.add(0.2); w.add(0.22); for (i in span(13)) { val t = rd(168 - 156 * i.toDouble() / 12); w.add(cx + 0.375 * cos(t)); w.add(cy + 0.37 * sin(t)) }; w.add(1.2); w.add(0.22); w.add(1.34); w.add(0.2); vessel(a, w, 0.062, VBLUE, VRED)
        val o = v["ao"] > v["vo"]; val c = v["vc"] > v["ac"]; val un = v.time ?: 0.0
        for (i in span(7)) { val u = md(un / 4 + (i.toDouble() + 0.5) / 7, 1.0); val z = place(w, u); redCell(a, z[0], z[1], 0.047, pick(i % 3 == 1, 0.3, 0.62), dg(z[2]) + pick(i % 2 == 0, 0.0, 14.0)); if (u < 0.45) { a.glass(ring(z[0], z[1], 0.047, 0.035, dg(z[2]), 20), "#3B3F9A", 0.42) } }
        if (v["ao"] != v["vo"]) { for (i in span(3)) { val t = rd(60 + 14 * i.toDouble()); val r0 = pick(o, 0.2, 0.37); val r1 = pick(o, 0.37, 0.2); p.vec(cx + r0 * cos(t), cy + r0 * sin(t), cx + r1 * cos(t), cy + r1 * sin(t), "", OXY) } }; if (v["vc"] != v["ac"]) { for (i in span(3)) { val t = rd(92 + 14 * i.toDouble()); val r0 = pick(c, 0.37, 0.2); val r1 = pick(c, 0.2, 0.37); p.vec(cx + r0 * cos(t), cy + r0 * sin(t), cx + r1 * cos(t), cy + r1 * sin(t), "", DEOXY) } }; p.txt(cx + 0.11, 0.585, "O₂", 0.05, OXY); p.txt(cx - 0.11, 0.585, "CO₂", 0.05, DEOXY)
        p.txt(cx, 0.32, "O₂: ${nm(v["ao"], 0)} mmHg", 0.04, OXY); p.txt(cx, 0.39, "CO₂: ${nm(v["ac"], 0)} mmHg", 0.04, DEOXY); p.txt(0.15, 0.74, "O₂: ${nm(v["vo"], 0)} mmHg", 0.036, OXY); p.txt(0.15, 0.81, "CO₂: ${nm(v["vc"], 0)} mmHg", 0.036, DEOXY); p.txt(1.25, 0.74, "O₂: ${nm(max(v["ao"], v["vo"]) - pick(o, 5.0, 0.0), 0)} mmHg", 0.036, OXY); p.txt(1.25, 0.81, "CO₂: ${nm(min(v["ac"], v["vc"]), 0)} mmHg", 0.036, DEOXY)
        p.txt(0.15, 0.66, "kirli kan", 0.042); p.txt(1.25, 0.66, "temiz kan", 0.042); p.txt(cx, 0.94, "kılcal damar", 0.042); p.txt(cx, 0.47, "alveol", 0.045)
    }
}

internal object EnzymeModel : SciModel("sci.bio.digestive_enzymes", "Sindirim enzimleri", 1.7, 1.0, "enzim, amilaz, pepsin, lipaz, tripsin, sindirim, karbonhidrat, protein, yağ, safra") {
    override val defs = listOf(optP("kind", "Besin", listOf("nut_all", "nut_carb", "nut_protein", "nut_fat")))
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val place = listOf("ağız", "mide", "pankreas özsuyu", "ince bağırsak", "son ürün"); val head = listOf("karbonhidrat", "protein", "yağ"); val cs = listOf("#FFF3C4", "#FFD6D6", "#E0F2D8"); val ids = listOf("nut_carb", "nut_protein", "nut_fat"); val cell = listOf("amilaz", "–", "–", "–", "pepsin, HCl", "–", "amilaz", "tripsin, kimotripsin", "lipaz", "maltaz, laktaz, sükraz", "peptidaz", "safra (lipaza yardımcı)", "glikoz, fruktoz, galaktoz", "amino asit", "yağ asidi, gliserol")
        val x0 = 0.3; val w = 0.465; val h = 0.165; for (j in span(3)) { p.rect(x0 + w * j.toDouble(), 0.0, w, 0.13).fill(cs[j]).wd(1.2); p.txt(x0 + w * (j.toDouble() + 0.5), 0.065, head[j], 0.052) }
        for (i in span(5)) { val y = 0.13 + h * i.toDouble(); p.rect(0.0, y, x0, h).fill("#ECEFF1").wd(1.0); p.txt(x0 / 2, y + h / 2, place[i], min(0.038, 0.27 / p.tw(place[i], 1.0)))
            for (j in span(3)) { val on = k == "nut_all" || k == ids[j]; val s = cell[i * 3 + j]; p.rect(x0 + w * j.toDouble(), y, w, h).fill(sel(on, sel(i == 4, cs[j], "#FFFFFF"), "#F5F5F5")).wd(1.0).tag("cell"); if (on) { p.txt(x0 + w * (j.toDouble() + 0.5), y + h / 2, s, min(0.042, 0.42 / max(p.tw(s, 1.0), 1.0)), sel(i == 4, "#1B5E20", "#212121")) } } }
    }
}

/** Enzim etkinliği: en uygun sıcaklıkta 1; sıcakta hızla bozulur. */
private fun actT(t: Double, best: Double): Double = pick(t <= best, exp(-pw((t - best) / 18, 2.0)), exp(-pw((t - best) / 8, 2.0)))
private fun actP(h: Double, best: Double): Double = exp(-pw((h - best) / 1.5, 2.0))
private fun bestP(k: String): Double = if (k == "enz_pepsin") 2.0 else if (k == "enz_trypsin") 8.0 else 7.0
internal object EnzymeActivityModel : SciModel("sci.bio.enzyme_activity", "Enzim etkinliği (sıcaklık, pH)", 1.5, 1.0, "enzim, sıcaklık, pH, optimum, etkinlik, denatürasyon, grafik") {
    override val defs = listOf(optP("enz", "Enzim", listOf("enz_amylase", "enz_pepsin", "enz_trypsin")), optP("kind", "Yatay eksen", listOf("ex_temp", "ex_ph")), numP("T", "T", "Sıcaklık", 37.0, 0.0, 80.0, 1.0, "°C"), numP("h", "pH", "pH", 7.0, 0.0, 14.0, 0.5))
    override fun label(v: ParamValues): List<String> { val e = v.text("enz"); return listOf("v = ${nm(100 * actT(v["T"], 37.0) * actP(v["h"], bestP(e)), 1)} %", "37 °C; pH ${nm(bestP(e))}") }
    override fun notes(v: ParamValues): List<String> = if (v["T"] > 55) listOf("DENATURED") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val t = v.text("kind") == "ex_temp"; val b = bestP(v.text("enz")); val m = pick(t, 80.0, 14.0); val x0 = 0.16; val y0 = 0.88; p.axes(x0, y0, 1.26, 0.64, sel(t, "°C", "pH"), "%"); val a = if (t) actP(v["h"], b) else actT(v["T"], 37.0)
        for (i in span(pick(t, 8.0, 7.0).toInt())) { val z = pick(t, 10.0, 2.0) * (i.toDouble() + 1); p.txt(x0 + 1.18 * z / m, y0 + 0.045, nm(z), 0.036) }; p.txt(0.08, y0 - 0.56, "100", 0.036)
        p.graph(x0, y0, 1.18, 0.56, m, 0.0, 1.0, "#B0BEC5") { z -> if (t) actT(z, 37.0) else actP(z, b) }.dashed().wd(1.0); p.graph(x0, y0, 1.18, 0.56, m, 0.0, 1.0, "#8E24AA") { z -> a * (if (t) actT(z, 37.0) else actP(z, b)) }.tag("curve"); val z = if (t) v["T"] else v["h"]; val y = a * (if (t) actT(z, 37.0) else actP(z, b)); p.dot(x0 + 1.18 * z / m, y0 - 0.56 * y, 0.02, Sc.RED).tag("now")
    }
    override fun grips(v: ParamValues): List<Grip> { val t = v.text("kind") == "ex_temp"; return listOf(Grip("x", 0.16 + 1.18 * (if (t) v["T"] / 80 else v["h"] / 14), 0.88)) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> { val q = sc((x - 0.16) / 1.18, 0.0, 1.0); return if (v.text("kind") == "ex_temp") mapOf("T" to rnd(q * 80)) else mapOf("h" to rnd(q * 28) / 2) }
}

internal object VillusModel : SciModel("sci.bio.villus", "Villus ve emilim", 1.3, 1.0, "villus, emilim, ince bağırsak, kılcal damar, lenf kılcalı, mikrovillus") {
    override val defs = listOf(optP("mark", "Emilen besin", listOf("vil_all", "vil_blood", "vil_lymph")))
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val m = v.text("mark"); val x = 0.4; val a = art(p)
        // zemin: kas tabakası ve bağ dokusu
        a.flat(listOf(0.0, 0.93, 0.8, 0.93, 0.8, 1.0, 0.0, 1.0), "#C4524C", 0.9); for (i in span(6)) { a.line(listOf(0.02, 0.942 + 0.01 * i.toDouble(), 0.4, 0.946 + 0.01 * i.toDouble(), 0.78, 0.942 + 0.01 * i.toDouble()), "#8E2F2B", 0.6) }; a.flat(listOf(0.0, 0.84, 0.8, 0.84, 0.8, 0.93, 0.0, 0.93), "#F6CDBB", 0.9)
        // villus dış çizgisi ve epitel hücreleri
        val o = cat(listOf(x - 0.24, 0.9, x - 0.235, 0.7, x - 0.225, 0.45, x - 0.19, 0.24, x - 0.1, 0.12, x, 0.09, x + 0.1, 0.12, x + 0.19, 0.24, x + 0.225, 0.45, x + 0.235, 0.7, x + 0.24, 0.9), false, 8); val n = o.size / 2
        a.flat(o, "#F9DCD0", 1.4); val cells = 34
        for (i in span(cells)) { val u0 = i.toDouble() / cells.toDouble(); val u1 = (i.toDouble() + 1) / cells.toDouble(); val p0 = place(o, u0 * 0.998 + 0.001); val p1 = place(o, u1 * 0.998 + 0.001); val g = i % 6 == 3; val d = 0.072; val q = listOf(p0[0], p0[1], p1[0], p1[1], p1[0] - d * sin(p1[2]), p1[1] + d * cos(p1[2]), p0[0] - d * sin(p0[2]), p0[1] + d * cos(p0[2])); a.body(q, sel(g, "#9FD3C7", "#F0B27A"), 0.016, 3, 0.9); val pm = place(o, (u0 + u1) / 2); a.ball(pm[0] - 0.05 * sin(pm[2]), pm[1] + 0.05 * cos(pm[2]), 0.0095, 0.013, dg(pm[2]), "#7E57C2"); if (g) { a.flat(ring(pm[0] - 0.02 * sin(pm[2]), pm[1] + 0.02 * cos(pm[2]), 0.013, 0.014, dg(pm[2]), 14), "#D7F2EC", 0.5) } }
        for (i in span(150)) { val z = place(o, 0.002 + 0.996 * i.toDouble() / 149); a.poly(listOf(z[0], z[1], z[0] + 0.0165 * sin(z[2]), z[1] - 0.0165 * cos(z[2])), "#A8622B", 0.8) }
        // damarlar: atardamar, kılcal ağ, toplardamar, lenf kılcalı
        val top = listOf(x - 0.12, 1.0, x - 0.125, 0.7, x - 0.115, 0.45, x - 0.075, 0.27, x, 0.215); val dn = listOf(x, 0.215, x + 0.075, 0.27, x + 0.115, 0.45, x + 0.125, 0.7, x + 0.12, 1.0); for (i in span(7)) { val y = 0.34 + 0.075 * i.toDouble(); a.tube(listOf(x - 0.12, y, x - 0.04, y + 0.022 * sin(i.toDouble() * 2), x + 0.04, y + 0.03, x + 0.12, y + 0.02), 0.0065, 0.0065, "#8E4A9A", false) }
        a.tube(listOf(x, 0.98, x, 0.7, x, 0.45, x, 0.32), 0.034, 0.026, "#F2C230", true); a.flat(pipe(listOf(x, 0.98, x, 0.7, x, 0.45, x, 0.34), 0.017, 0.012, true, 0.0), "#FBE9A8", 0.0); a.tube(top, 0.0135, 0.0105, VRED, false); a.tube(dn, 0.0105, 0.0145, VBLUE, false)
        if (m != "vil_lymph") { p.vec(0.8, 0.44, 0.64, 0.47, "", "#2E7D32"); p.txtL(0.83, 0.42, "glikoz, amino asit", 0.038, "#2E7D32"); p.txtL(0.83, 0.47, "kana geçer", 0.034, "#2E7D32"); run(p, v, listOf(0.78, 0.44, 0.6, 0.47, 0.52, 0.49, 0.525, 0.7, 0.52, 0.99), 4.0, 5, 0.012, "#43A047") }
        if (m != "vil_blood") { p.vec(0.8, 0.62, 0.65, 0.63, "", "#E65100"); p.txtL(0.83, 0.61, "yağ asidi, gliserol", 0.038, "#E65100"); p.txtL(0.83, 0.66, "lenfe geçer", 0.034, "#E65100"); run(p, v, listOf(0.78, 0.62, 0.6, 0.63, 0.42, 0.64, 0.4, 0.75, 0.4, 0.97), 4.0, 5, 0.012, "#FB8C00") }
        tag(p, 0.83, 0.14, "mikrovillus", 0.505, 0.125); tag(p, 0.83, 0.25, "epitel hücresi", 0.57, 0.27); tag(p, 0.83, 0.78, "lenf kılcalı", 0.41, 0.78); tag(p, 0.83, 0.87, "kan kılcalı", 0.52, 0.86)
    }
}

internal object NephronModel : SciModel("sci.bio.nephron", "Nefron", 1.5, 1.1, "nefron, böbrek, glomerulus, bowman kapsülü, henle kulpu, süzülme, geri emilim, salgılama, idrar") {
    override val labelRight = true
    override val defs = listOf(numP("GFR", "S", "Süzülme hızı", 125.0, 10.0, 200.0, 5.0, "mL/dk"), numP("re", "%", "Suyun geri emilimi", 99.0, 80.0, 99.9, 0.1), optP("mark", "Vurgulanan olay", listOf("mark_none", "nef_filter", "nef_reabsorb", "nef_secrete")))
    override val derived = listOf(Derived("Sg", "Günlük süzüntü", "L", "GFR") { it["GFR"] * 1.44 }, Derived("İ", "Günlük idrar", "L", "re") { it["GFR"] * 1.44 * (1 - it["re"] / 100) })
    override fun label(v: ParamValues): List<String> = listOf("Sg = ${nm(v["GFR"] * 1.44, 1)} L; İ = ${nm(v["GFR"] * 1.44 * (1 - v["re"] / 100), 2)} L")
    override fun notes(v: ParamValues): List<String> = if (v["GFR"] < 60) listOf("GFR_LOW") else emptyList()
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val m = v.text("mark"); val a = art(p); val c = "#E9B96E"
        a.flat(listOf(0.0, 0.0, 1.1, 0.0, 1.1, 0.56, 0.0, 0.56), "#F7DDD3", 0.0); a.flat(listOf(0.0, 0.56, 1.1, 0.56, 1.1, 1.1, 0.0, 1.1), "#EDBFB3", 0.0)
        // tübülü saran kılcallar (arkada)
        for (l in listOf(listOf(0.33, 0.49, 0.42, 0.55, 0.52, 0.45, 0.6, 0.52, 0.7, 0.43), listOf(0.5, 0.2, 0.56, 0.3, 0.66, 0.22, 0.72, 0.3), listOf(0.8, 0.22, 0.86, 0.32, 0.94, 0.23, 0.99, 0.33), listOf(0.6, 0.52, 0.61, 0.7, 0.64, 0.92, 0.73, 1.03, 0.83, 0.92, 0.85, 0.7, 0.86, 0.5))) { a.tube(l, 0.0115, 0.0115, "#8E4A9A", true) }; for (i in span(4)) { val y = 0.62 + 0.09 * i.toDouble(); a.tube(listOf(0.61, y, 0.73, y + 0.04, 0.85, y + 0.01), 0.0065, 0.0065, "#8E4A9A", false) }
        a.tube(listOf(1.03, 0.14, 1.03, 0.5, 1.03, 1.09), 0.036, 0.044, "#F0D08A", false); a.flat(listOf(1.019, 0.14, 1.041, 0.14, 1.047, 1.09, 1.013, 1.09), "#FBF0C4", 0.0)
        // kanallar: yakın kıvrım kalın, Henle ince, uzak kıvrım orta
        val far = listOf(0.79, 0.62, 0.795, 0.45, 0.8, 0.33, 0.86, 0.24, 0.91, 0.33, 0.87, 0.42, 0.93, 0.46, 0.98, 0.37, 1.02, 0.34); val hen = listOf(0.675, 0.55, 0.68, 0.72, 0.685, 0.9, 0.73, 0.97, 0.775, 0.9, 0.785, 0.74, 0.79, 0.6); val near = listOf(0.405, 0.38, 0.46, 0.33, 0.52, 0.25, 0.6, 0.29, 0.56, 0.4, 0.5, 0.47, 0.58, 0.51, 0.64, 0.42, 0.66, 0.32, 0.72, 0.38, 0.69, 0.48, 0.676, 0.58)
        a.tube(hen, 0.0185, 0.0185, "#EFC98C", false); a.tube(far, 0.0235, 0.024, "#E5B06A", true); a.tube(near, 0.036, 0.029, c, true); for (i in span(20)) { val z = place(cat(near, false, 5), 0.05 + 0.045 * i.toDouble()); a.dot(z[0] + 0.016 * sin(z[2]), z[1] - 0.016 * cos(z[2]), 0.0052, "#8A5A22") }
        // atardamarlar ve glomerulus yumağı
        a.tube(listOf(0.0, 0.26, 0.1, 0.27, 0.2, 0.33), 0.029, 0.024, VRED, false); a.tube(listOf(0.2, 0.45, 0.17, 0.53, 0.25, 0.58, 0.33, 0.5), 0.0165, 0.013, "#C24A6A", true); a.body(ring(0.3, 0.38, 0.142, 0.142, 0.0, 44), c, 0.016, 3, 1.4); a.flat(ring(0.305, 0.38, 0.119, 0.121, 0.0, 40), "#FFF4D6", 0.8)
        a.tube(listOf(0.17, 0.32, 0.23, 0.35), 0.021, 0.018, VRED, true); a.tube(listOf(0.23, 0.41, 0.18, 0.45), 0.016, 0.016, "#C24A6A", true); for (i in span(9)) { val t = 2 * PI * i.toDouble() / 9 + 0.35; val r = 0.052; a.tube(listOf(0.29, 0.38, 0.29 + r * 1.2 * cos(t - 0.4), 0.38 + r * 1.2 * sin(t - 0.4), 0.295 + r * 1.72 * cos(t), 0.38 + r * 1.72 * sin(t), 0.29 + r * 1.2 * cos(t + 0.45), 0.38 + r * 1.2 * sin(t + 0.45), 0.29, 0.385), 0.0125, 0.0125, sel(i % 2 == 0, "#D8433F", "#C93A4E"), true) }
        if (m == "mark_none" || m == "nef_filter") { p.vec(0.345, 0.4, 0.47, 0.335, "", Sc.RED) }; if (m == "mark_none" || m == "nef_reabsorb") { p.vec(0.6, 0.3, 0.6, 0.15, "", Sc.GREEN); p.vec(0.67, 0.72, 0.57, 0.72, "", Sc.GREEN) }; if (m == "mark_none" || m == "nef_secrete") { p.vec(0.9, 0.62, 0.925, 0.47, "", "#E65100") }
        p.txtL(1.13, 0.55, "süzülme", 0.042, Sc.RED); p.txtL(1.13, 0.62, "geri emilim", 0.042, Sc.GREEN); p.txtL(1.13, 0.69, "salgılama", 0.042, "#E65100")
        tag(p, 0.02, 0.13, "glomerulus", 0.28, 0.33); tag(p, 0.02, 0.68, "Bowman kapsülü", 0.235, 0.495); tag(p, 1.13, 0.2, "uzak kıvrımlı kanal", 0.89, 0.26); tag(p, 0.3, 0.07, "yakın kıvrımlı kanal", 0.525, 0.25); tag(p, 1.13, 0.85, "toplama kanalı", 1.05, 0.85); tag(p, 0.24, 0.93, "Henle kulpu", 0.69, 0.93); p.txt(1.17, 1.05, "idrar", 0.045)
        val way = ArrayList<Double>(); for (z in near) { way.add(z) }; for (z in hen) { way.add(z) }; for (z in far) { way.add(z) }; for (z in listOf(1.03, 0.45, 1.03, 0.8, 1.03, 1.07)) { way.add(z) }; run(p, v, way, 6.0, 9, 0.0115, "#FFB300")
    }
}

internal object ReflexModel : SciModel("sci.bio.reflex_arc", "Refleks yayı", 1.5, 1.0, "refleks, duyu nöronu, ara nöron, motor nöron, omurilik, reseptör, efektör") {
    override val defs = listOf(numP("q", "%", "Uyartının yolu", 0.0, 0.0, 100.0, 5.0))
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 4.0) / 3.2, 1.0); val cx = 1.14; val cy = 0.5; val a = art(p)
        // omurilik kesiti: ak madde, kelebek biçimli boz madde
        val cord = cat(listOf(cx - 0.27, cy, cx - 0.25, cy - 0.15, cx - 0.13, cy - 0.235, cx - 0.01, cy - 0.24, cx, cy - 0.21, cx + 0.01, cy - 0.24, cx + 0.13, cy - 0.235, cx + 0.25, cy - 0.15, cx + 0.27, cy, cx + 0.25, cy + 0.15, cx + 0.14, cy + 0.23, cx + 0.02, cy + 0.235, cx, cy + 0.15, cx - 0.02, cy + 0.235, cx - 0.14, cy + 0.23, cx - 0.25, cy + 0.15), true, 5); a.body(cord, "#F4E3C0", 0.05, 4, 1.5); for (i in span(90)) { val t = 2 * PI * noise(i, 91.0); val r = 0.75 + 0.2 * noise(i, 92.0); a.dot(cx + 0.27 * r * cos(t), cy + 0.225 * r * sin(t), 0.0034, "#D8BD8A") }
        val g = ArrayList<Double>(); val h = listOf(0.0, -0.035, 0.05, -0.06, 0.09, -0.17, 0.13, -0.185, 0.125, -0.11, 0.105, -0.02, 0.15, 0.03, 0.155, 0.1, 0.11, 0.135, 0.06, 0.1, 0.03, 0.035, 0.0, 0.03); for (i in span(12)) { g.add(cx + h[2 * i]); g.add(cy + h[2 * i + 1]) }; for (i in span(10)) { g.add(cx - h[2 * (10 - i)]); g.add(cy + h[2 * (10 - i) + 1]) }; a.body(cat(g, true, 5), "#C9A3A6", 0.03, 4, 1.0); a.hollow(ring(cx, cy, 0.011, 0.014, 0.0, 14), "#8C6A6E", 0.005, 2, 0.8)
        // omur siniri: arka kök düğümü, ön kök
        a.tube(listOf(0.62, 0.49, 0.72, 0.44, 0.82, 0.37, 0.93, 0.33, 1.02, 0.335), 0.031, 0.021, "#EFD9A4", false); a.tube(listOf(0.62, 0.52, 0.72, 0.58, 0.84, 0.66, 0.94, 0.66, 1.02, 0.615), 0.031, 0.021, "#EFD9A4", false); a.blob(listOf(0.72, 0.445, 0.76, 0.37, 0.83, 0.33, 0.87, 0.355, 0.85, 0.41, 0.77, 0.455), "#EBCB88", 0.03); a.tube(listOf(0.36, 0.5, 0.48, 0.505, 0.65, 0.505), 0.036, 0.042, "#EFD9A4", false)
        // deri parçası ve sıcak cisim
        a.flat(listOf(0.0, 0.2, 0.3, 0.2, 0.3, 0.24, 0.0, 0.24), "#E9A98A", 1.0); a.flat(listOf(0.0, 0.24, 0.3, 0.24, 0.3, 0.35, 0.0, 0.35), "#F6D2BF", 1.0); a.flat(listOf(0.0, 0.35, 0.3, 0.35, 0.3, 0.41, 0.0, 0.41), "#FBE9A8", 1.0); for (i in span(7)) { a.ball(0.025 + 0.042 * i.toDouble(), 0.38, 0.018, 0.018, 0.0, "#FFF1B8") }; a.body(cat(listOf(0.15, 0.2, 0.1, 0.15, 0.11, 0.09, 0.14, 0.05, 0.15, 0.0, 0.2, 0.06, 0.21, 0.12, 0.19, 0.17), true, 5), "#FF7A1A", 0.025, 4, 0.9); a.flat(cat(listOf(0.155, 0.19, 0.135, 0.14, 0.16, 0.08, 0.18, 0.14), true, 5), "#FFD93B", 0.0)
        // kas: kiriş ve lif demetleri
        muscleArt(a, listOf(0.02, 0.76, 0.18, 0.75, 0.36, 0.76), 0.062, MEAT)
        val sen = listOf(0.16, 0.3, 0.24, 0.36, 0.34, 0.47, 0.5, 0.49, 0.66, 0.485, 0.78, 0.41, 0.9, 0.34, 1.02, 0.345); val inter = listOf(1.02, 0.345, 1.055, 0.42, 1.045, 0.52, 1.035, 0.58); val mot = listOf(1.035, 0.58, 0.94, 0.66, 0.84, 0.655, 0.7, 0.555, 0.52, 0.52, 0.36, 0.56, 0.24, 0.68, 0.2, 0.735)
        for (z in span(2)) { val r = pick(z == 0, 0.0085, 0.0055); a.cord(sen, r, r, sel(z == 0, "#17417A", "#4F9BE8")); a.cord(inter, r, r, sel(z == 0, "#1B5E20", "#58B95C")); a.cord(mot, r, r, sel(z == 0, "#7F1D1D", "#EF5F57")) }
        for (i in span(3)) { a.cord(listOf(0.16, 0.3, 0.12 + 0.04 * i.toDouble(), 0.265, 0.1 + 0.05 * i.toDouble(), 0.225), 0.005, 0.003, "#2E6FBF") }; for (i in span(4)) { val x = 0.13 + 0.045 * i.toDouble(); a.cord(listOf(0.2, 0.735, x, 0.745, x, 0.765), 0.004, 0.0055, "#B3261E") }
        a.cord(listOf(0.8, 0.375, 0.8, 0.4), 0.007, 0.007, "#17417A"); a.ball(0.8, 0.365, 0.024, 0.021, 0.0, "#5FA6EC"); a.dot(0.8, 0.365, 0.007, "#17417A"); a.ball(1.057, 0.43, 0.021, 0.021, 0.0, "#6CC570"); a.dot(1.057, 0.43, 0.007, "#1B5E20"); a.body(cat(listOf(1.0, 0.585, 1.03, 0.56, 1.075, 0.555, 1.055, 0.59, 1.075, 0.63, 1.03, 0.615), true, 4), "#EF6A62", 0.014, 3, 0.9); a.dot(1.035, 0.588, 0.0085, "#7F1D1D")
        val all = ArrayList<Double>(); for (l in listOf(sen, inter, mot)) { for (x in l) { all.add(x) } }; if (q > 0 || v.time != null) { val z = along(cat(all, false, 5), q); a.glass(ring(z[0], z[1], 0.036, 0.036, 0.0, 22), "#FFEB3B", 0.55); a.ball(z[0], z[1], 0.0185, 0.0185, 0.0, "#FFD600") }
        p.txt(0.18, 0.455, "reseptör (deri)", 0.04); p.txt(0.2, 0.87, "efektör (kas)", 0.04); p.txt(0.55, 0.4, "duyu nöronu", 0.042, "#17417A"); p.txt(0.62, 0.72, "motor nöron", 0.042, "#A32018"); p.txt(1.3, 0.16, "ara nöron", 0.042, "#1B5E20"); p.line(1.27, 0.19, 1.065, 0.42).wd(0.8); p.txt(cx, 0.8, "omurilik", 0.045)
    }
}

internal object SynapseModel : SciModel("sci.bio.synapse", "Sinaps", 1.3, 1.0, "sinaps, nörotransmitter, akson ucu, dendrit, reseptör, kesecik, uyartı iletimi") {
    override val labelRight = true
    override val defs = listOf(numP("q", "%", "İletim aşaması", 60.0, 0.0, 100.0, 5.0))
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun label(v: ParamValues): List<String> { val q = if (v.time == null) v["q"] / 100 else md(tm(v), 4.0) / 4; return listOf(if (q < 0.25) "Uyartı akson ucuna gelir" else if (q < 0.45) "Kesecikler zarla kaynaşır" else if (q < 0.75) "Nörotransmitter boşluğa salınır" else "Reseptöre bağlanır: yeni uyartı başlar") }
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else md(tm(v), 4.0) / 4; val x = 0.45; val a = art(p)
        // komşu glia hücresi ve sinaps sonrası zar
        a.blob(listOf(0.02, 0.86, 0.06, 0.74, 0.16, 0.695, x - 0.12, 0.685, x, 0.688, x + 0.12, 0.685, 0.74, 0.695, 0.84, 0.74, 0.88, 0.86, 0.8, 0.97, x, 0.985, 0.1, 0.97), "#C79BD6", 0.07); a.flat(listOf(x - 0.24, 0.705, x + 0.24, 0.705, x + 0.22, 0.728, x - 0.22, 0.728), "#8E5AA8", 0.0)
        a.blob(listOf(x - 0.055, 0.1, x - 0.062, 0.16, x - 0.09, 0.22, x - 0.22, 0.31, x - 0.275, 0.42, x - 0.25, 0.54, x - 0.14, 0.592, x, 0.598, x + 0.14, 0.592, x + 0.25, 0.54, x + 0.275, 0.42, x + 0.22, 0.31, x + 0.09, 0.22, x + 0.062, 0.16, x + 0.055, 0.1), "#F2CF73", 0.05); for (i in span(3)) { a.line(listOf(x - 0.02 + 0.02 * i.toDouble(), 0.11, x - 0.022 + 0.022 * i.toDouble(), 0.19, x - 0.05 + 0.05 * i.toDouble(), 0.27), "#B58A2C", 1.3) }; a.flat(listOf(x - 0.2, 0.572, x + 0.2, 0.572, x + 0.19, 0.592, x - 0.19, 0.592), "#C48E2A", 0.0)
        mitoArt(a, x - 0.14, 0.335, 0.066, 0.034, -18.0); mitoArt(a, x + 0.14, 0.345, 0.062, 0.032, 20.0)
        val go = sc((q - 0.2) / 0.25, 0.0, 1.0); val rel = sc((q - 0.42) / 0.33, 0.0, 1.0); for (i in span(9)) { val z = listOf(-0.2, 0.42, -0.11, 0.41, 0.0, 0.36, 0.1, 0.42, 0.2, 0.43, -0.04, 0.42, 0.05, 0.465, -0.2, 0.48, 0.18, 0.5); if (i != 7 && i != 8) { a.ball(x + z[2 * i], z[2 * i + 1], 0.021, 0.021, 0.0, "#F7E3A6"); for (j in span(3)) { a.dot(x + z[2 * i] + 0.009 * cos(2.1 * j.toDouble()), z[2 * i + 1] + 0.009 * sin(2.1 * j.toDouble()), 0.0045, "#C62828") } } }
        val xs = listOf(-0.15, -0.05, 0.06, 0.155); for (i in span(4)) {
            // kesecik zara iner, kaynaşıp açılır, taneler boşluğa yayılır
            val c = x + xs[i]; val y = mix(0.475 + 0.02 * (i % 2).toDouble(), 0.562, go); val r = 0.031; if (rel < 0.12) { a.ball(c, y, r, r, 0.0, "#F7E3A6") } else { val op = 90 * min(rel * 1.6, 0.85); val l = ArrayList<Double>(); for (j in span(17)) { val t = rd(90 + op + (360 - 2 * op) * j.toDouble() / 16); l.add(c + r * (1 + 0.5 * rel) * cos(t)); l.add(y + 0.012 * rel + r * (1 - 0.45 * rel) * sin(t)) }; a.cord(l, 0.006, 0.006, "#9A7420"); a.cord(l, 0.0032, 0.0032, "#F7E3A6") }
            for (j in span(7)) { val t = 2 * PI * j.toDouble() / 7 + 0.4; val dx = 0.017 * cos(t) * pick(j == 6, 0.0, 1.0); val dy = 0.017 * sin(t) * pick(j == 6, 0.0, 1.0); a.ball(c + dx * (1 + 1.7 * rel), mix(y + dy, 0.655 + dy * 0.9, rel), 0.0078, 0.0078, 0.0, "#E53935") }
        }
        // reseptörler: iki alt birim, bağlanınca kanal açılır
        val op = sc((q - 0.72) / 0.12, 0.0, 1.0); for (i in span(6)) { val c = x - 0.225 + 0.09 * i.toDouble(); for (s in listOf(-1.0, 1.0)) { a.body(cat(listOf(c + s * (0.004 + 0.006 * op), 0.672, c + s * (0.022 + 0.004 * op), 0.66, c + s * 0.03, 0.685, c + s * 0.024, 0.725, c + s * (0.01 + 0.004 * op), 0.74, c + s * (0.004 + 0.006 * op), 0.71), true, 4), "#4DA6A0", 0.012, 3, 0.8) }; if (op > 0.5) { for (j in span(2)) { a.dot(c, 0.755 + 0.03 * j.toDouble() + 0.02 * op, 0.0062, "#FFF176") } } }
        if (q < 0.25) { val y = mix(0.13, 0.36, q * 4); a.glass(ring(x, y, 0.045, 0.045, 0.0, 22), "#FFEB3B", 0.6); a.ball(x, y, 0.021, 0.021, 0.0, "#FFD600") }; if (q >= 0.8) { val z = mix(x, 0.78, (q - 0.8) * 5); a.glass(ring(z, 0.86, 0.045, 0.045, 0.0, 22), "#FFEB3B", 0.6); a.ball(z, 0.86, 0.021, 0.021, 0.0, "#FFD600") }
        tag(p, 0.92, 0.2, "akson ucu", 0.6, 0.265); tag(p, 0.92, 0.32, "mitokondri", 0.625, 0.35); tag(p, 0.92, 0.44, "sinaptik kesecik", 0.665, 0.435); tag(p, 0.92, 0.63, "sinaptik boşluk", 0.71, 0.645); tag(p, 0.92, 0.73, "reseptör", 0.7, 0.71); tag(p, 0.92, 0.88, "dendrit", 0.83, 0.88)
    }
}

private val GLANDS: List<String> = listOf("gl_pituitary", "gl_thyroid", "gl_parathyroid", "gl_thymus", "gl_adrenal", "gl_pancreas", "gl_ovary", "gl_testis")
private val HORMONES: List<String> = listOf("büyüme hormonu, TSH, ADH", "tiroksin, kalsitonin", "parathormon", "timosin", "adrenalin, kortizol", "insülin, glukagon", "östrojen, progesteron", "testosteron")
private val EFFECT: List<String> = listOf("büyümeyi ve öteki bezleri yönetir", "metabolizma hızını ayarlar", "kandaki kalsiyumu artırır", "T lenfositleri olgunlaştırır", "strese ve tehlikeye hazırlar", "kan şekerini düzenler", "dişi üreme sistemini düzenler", "erkek üreme sistemini düzenler")
internal object EndocrineModel : SciModel("sci.bio.endocrine", "Endokrin bezler ve hormonlar", 1.6, 1.0, "hormon, endokrin, hipofiz, tiroit, pankreas, insülin, adrenalin, böbrek üstü bezi") {
    override val defs = listOf(optP("gland", "Vurgulanan bez", listOf("mark_none") + GLANDS))
    override fun paint(p: Pen, v: ParamValues) {
        val m = v.text("gland"); val x = 0.27; val a = art(p)
        val half = listOf(0.0, 0.015, 0.05, 0.022, 0.072, 0.065, 0.07, 0.13, 0.052, 0.18, 0.034, 0.205, 0.036, 0.25, 0.09, 0.275, 0.17, 0.295, 0.215, 0.35, 0.235, 0.46, 0.25, 0.6, 0.245, 0.68, 0.215, 0.675, 0.2, 0.58, 0.175, 0.46, 0.155, 0.4, 0.145, 0.5, 0.135, 0.6, 0.155, 0.72, 0.16, 0.85, 0.15, 1.0); val l = cat(half, false, 5); val m2 = l.size / 2; val o = ArrayList<Double>(); for (i in span(m2)) { o.add(x + l[2 * i]); o.add(l[2 * i + 1]) }; for (i in span(m2)) { o.add(x - l[2 * (m2 - 1 - i)]); o.add(l[2 * (m2 - 1 - i) + 1]) }; a.body(o, SKIN, 0.03, 5, 1.3)
        // iç organlar soluk: beyin, soluk borusu, akciğer, böbrekler
        a.body(cat(listOf(x - 0.055, 0.09, x - 0.045, 0.045, x, 0.03, x + 0.045, 0.045, x + 0.055, 0.09, x + 0.03, 0.115, x - 0.03, 0.115), true, 5), "#EDB7B4", 0.02, 4, 0.8); for (i in span(4)) { a.line(listOf(x - 0.04 + 0.022 * i.toDouble(), 0.055, x - 0.03 + 0.022 * i.toDouble(), 0.075, x - 0.04 + 0.024 * i.toDouble(), 0.1), "#B97876", 0.7) }; a.tube(listOf(x, 0.2, x, 0.27, x, 0.33), 0.0095, 0.0095, "#E9D3C6", false); for (s in listOf(-1.0, 1.0)) { a.blob(listOf(x + s * 0.02, 0.35, x + s * 0.05, 0.315, x + s * 0.1, 0.38, x + s * 0.115, 0.47, x + s * 0.06, 0.465, x + s * 0.022, 0.43), "#EFB2B0", 0.03); a.blob(listOf(x + s * 0.06, 0.525, x + s * 0.085, 0.55, x + s * 0.08, 0.6, x + s * 0.055, 0.61, x + s * 0.046, 0.585, x + s * 0.052, 0.565, x + s * 0.044, 0.54), "#A8443B", 0.02) }
        val gx = listOf(0.27, 0.27, 0.29, 0.27, 0.21, 0.28, 0.325, 0.24); val gy = listOf(0.122, 0.245, 0.256, 0.335, 0.515, 0.622, 0.76, 0.885); val cs = listOf("#AB47BC", "#EF5350", "#FFCA28", "#26A69A", "#FF7043", "#D4B106", "#EC407A", "#42A5F5")
        a.cord(listOf(x, 0.108, x, 0.118), 0.004, 0.004, "#7B2D8E"); a.ball(x, gy[0] + 0.003, 0.0125, 0.01, 0.0, cs[0]); for (s in listOf(-1.0, 1.0)) { a.blob(listOf(x + s * 0.004, 0.252, x + s * 0.008, 0.238, x + s * 0.02, 0.222, x + s * 0.026, 0.245, x + s * 0.018, 0.268), cs[1], 0.008); a.ball(x + s * 0.02, 0.256, 0.0055, 0.0055, 0.0, cs[2]); a.blob(listOf(x + s * 0.002, 0.315, x + s * 0.014, 0.3, x + s * 0.022, 0.33, x + s * 0.024, 0.365, x + s * 0.01, 0.37, x + s * 0.002, 0.35), cs[3], 0.01); a.blob(listOf(x + s * 0.035, 0.53, x + s * 0.055, 0.503, x + s * 0.083, 0.528, x + s * 0.062, 0.522), cs[4], 0.009) }
        a.blob(listOf(x - 0.055, 0.63, x - 0.04, 0.61, x + 0.0, 0.612, x + 0.05, 0.6, x + 0.068, 0.607, x + 0.045, 0.622, x + 0.0, 0.632, x - 0.03, 0.645), cs[5], 0.01); for (i in span(5)) { a.dot(x - 0.03 + 0.018 * i.toDouble(), 0.624 - 0.003 * i.toDouble(), 0.0028, "#FFF3B0") }
        for (s in listOf(-1.0, 1.0)) { a.tube(listOf(x, 0.785, x + s * 0.025, 0.75, x + s * 0.055, 0.745), 0.0045, 0.0045, "#F0A7BC", true); a.ball(x + s * 0.055, gy[6], 0.0165, 0.0115, s * 15, cs[6]); a.ball(x + s * 0.03, 0.89, 0.0145, 0.02, 0.0, cs[7]) }; a.blob(listOf(x - 0.022, 0.775, x, 0.768, x + 0.022, 0.775, x + 0.01, 0.815, x, 0.825, x - 0.01, 0.815), "#F0A7BC", 0.012)
        for (i in span(8)) { val y = 0.065 + 0.124 * i.toDouble(); val on = m == GLANDS[i]; val dim = m != "mark_none" && !on; if (on) { p.rrect(0.555, y - 0.055, 1.04, 0.112, 0.02).fill("#FFF59D").noStroke().tag("mark"); p.circle(gx[i], gy[i], 0.045).stroke(Sc.RED).wd(1.8).tag("mark") }; p.line(0.565, y, gx[i], gy[i]).stroke(sel(dim, "#CFD8DC", "#607D8B")).wd(0.7); p.dot(0.58, y - 0.018, 0.014, cs[i]); p.txtL(0.605, y - 0.018, SciChoices.names[GLANDS[i]] ?: "", 0.038, sel(dim, "#90A4AE", "#212121")); p.txtL(0.98, y - 0.018, HORMONES[i], 0.035, sel(dim, "#90A4AE", "#6A1B9A")); p.txtL(0.605, y + 0.03, EFFECT[i], 0.031, sel(dim, "#B0BEC5", "#455A64")) }
    }
}

internal object JointModel : SciModel("sci.bio.joints", "Eklem türleri", 1.3, 1.0, "eklem, oynar, yarı oynar, oynamaz, menteşe, omurga, kafatası, kıkırdak, eklem sıvısı") {
    override val defs = listOf(optP("kind", "Eklem", listOf("jt_movable", "jt_semi", "jt_fixed")), angP("a", "α", "Bükülme açısı", 40.0, 0.0, 90.0, 5.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "kind" || v.text("kind") != "jt_fixed"
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "jt_fixed") null else 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val q = if (v.time == null) v["a"] else 45 * (1 - cos(PI * tm(v) / 2)); val x = 0.45; val y = 0.45; val a = art(p); val bone = "#EFE3C6"
        if (k == "jt_fixed") {
            // kafatası yandan
            a.body(cat(listOf(0.8, 0.5, 0.81, 0.36, 0.76, 0.2, 0.62, 0.095, 0.44, 0.075, 0.26, 0.13, 0.14, 0.27, 0.11, 0.44, 0.17, 0.57, 0.26, 0.62, 0.38, 0.62, 0.46, 0.655, 0.6, 0.68, 0.7, 0.72, 0.78, 0.7, 0.82, 0.64, 0.79, 0.59), true, 7), bone, 0.1, 7, 1.5); a.body(cat(listOf(0.42, 0.62, 0.46, 0.76, 0.5, 0.86, 0.64, 0.9, 0.76, 0.905, 0.79, 0.85, 0.77, 0.79, 0.62, 0.79, 0.54, 0.72, 0.51, 0.6, 0.47, 0.6), true, 6), bone, 0.035, 5, 1.3)
            for (i in span(7)) { a.body(cat(listOf(0.6 + 0.026 * i.toDouble(), 0.72, 0.622 + 0.026 * i.toDouble(), 0.72, 0.62 + 0.026 * i.toDouble(), 0.755, 0.602 + 0.026 * i.toDouble(), 0.755), true, 3), "#F8F5EA", 0.005, 2, 0.7); a.body(cat(listOf(0.6 + 0.024 * i.toDouble(), 0.765, 0.621 + 0.024 * i.toDouble(), 0.765, 0.622 + 0.024 * i.toDouble(), 0.8, 0.6 + 0.024 * i.toDouble(), 0.8), true, 3), "#F8F5EA", 0.005, 2, 0.7) }
            a.cave(listOf(0.67, 0.46, 0.74, 0.44, 0.8, 0.48, 0.79, 0.555, 0.72, 0.58, 0.665, 0.54), "#8A6A4A", 0.03); a.cave(listOf(0.8, 0.58, 0.83, 0.64, 0.79, 0.66, 0.775, 0.62), "#8A6A4A", 0.012); a.cord(listOf(0.42, 0.6, 0.54, 0.585, 0.66, 0.575), 0.012, 0.016, "#D9C79E"); a.hollow(ring(0.415, 0.625, 0.015, 0.018, 0.0, 16), "#8A6A4A", 0.008, 2, 0.9)
            for (l in listOf(listOf(0.53, 0.085, 0.52, 0.2, 0.55, 0.33, 0.57, 0.46), listOf(0.16, 0.245, 0.23, 0.35, 0.24, 0.46, 0.28, 0.56), listOf(0.28, 0.53, 0.33, 0.42, 0.45, 0.39, 0.55, 0.45, 0.59, 0.55))) { val c = cat(l, false, 12); val z = ArrayList<Double>(); val m = 34; for (i in span(m + 1)) { val e = place(c, i.toDouble() / m.toDouble()); val d = 0.0105 * pick(i % 2 == 0, 1.0, -1.0) * (0.6 + 0.8 * noise(i, 111.0)); z.add(e[0] - d * sin(e[2])); z.add(e[1] + d * cos(e[2])) }; a.poly(z, "#6B4A28", 1.5) }
            tag(p, 0.94, 0.24, "dikiş yeri", 0.525, 0.24); tag(p, 0.94, 0.4, "kemik", 0.68, 0.33); p.txt(1.1, 0.8, "hareket etmez", 0.045, Sc.RED); return
        }
        if (k == "jt_semi") {
            for (i in span(5)) { val e = (i.toDouble() - 2) * q * 0.14; val yy = 0.12 + 0.18 * i.toDouble(); val xx = x - 0.0006 * q * pw(i.toDouble() - 2, 2.0) + 0.1
                if (i < 4) { val dq = put(listOf(-0.115, 0.066, 0.0, 0.074, 0.115, 0.066, 0.128, 0.09, 0.115, 0.114, 0.0, 0.106, -0.115, 0.114, -0.128, 0.09), xx, yy, 1.0, e + q * 0.03); a.body(cat(dq, true, 5), "#7DB7DE", 0.022, 4, 1.0); a.ball(xx - 0.09 * sin(rd(e)), yy + 0.09, 0.05, 0.012, e, "#C9E5F5") }
                a.body(put(cat(listOf(-0.1, -0.035, -0.16, -0.05, -0.27, 0.0, -0.31, 0.05, -0.26, 0.055, -0.2, 0.03, -0.1, 0.03), true, 5), xx, yy, 1.0, e), bone, 0.022, 4, 1.0); a.body(put(cat(listOf(-0.12, -0.066, 0.0, -0.058, 0.12, -0.066, 0.128, -0.05, 0.105, 0.0, 0.128, 0.05, 0.12, 0.066, 0.0, 0.058, -0.12, 0.066, -0.128, 0.05, -0.105, 0.0, -0.128, -0.05), true, 4), xx, yy, 1.0, e), bone, 0.04, 6, 1.2); for (j in span(7)) { val z = put(listOf(-0.08 + 0.026 * j.toDouble(), -0.01 + 0.025 * (j % 3).toDouble()), xx, yy, 1.0, e); a.dot(z[0], z[1], 0.0042, "#BFA878") } }
            tag(p, 0.86, 0.33, "omur", 0.64, 0.3); tag(p, 0.86, 0.5, "kıkırdak disk", 0.65, 0.39); p.txt(1.06, 0.8, "az hareket eder", 0.045, Sc.ORANGE); return
        }
        // oynar eklem kesiti: süngerimsi kemik, kıkırdak, sıvı, kapsül
        val bx = x; val by = y - 0.03; val lo = listOf(-0.125, 0.105, -0.06, 0.128, 0.0, 0.118, 0.06, 0.128, 0.125, 0.105, 0.13, 0.17, 0.085, 0.24, 0.075, 0.33, 0.07, 0.455, -0.07, 0.455, -0.075, 0.33, -0.085, 0.24, -0.13, 0.17)
        fun sponge(l: List<Double>, y0: Double, y1: Double, w: Double, rot: Double) { a.body(put(cat(l, true, 6), bx, by, 1.0, rot), bone, 0.02, 3, 1.4); for (i in span(46)) { val u = 2 * noise(i, 121.0 + y0) - 1; val yy = mix(y0, y1, noise(i, 122.0 + y0)); val z = put(listOf(u * w, yy), bx, by, 1.0, rot); a.hollow(ring(z[0], z[1], 0.0075 + 0.007 * noise(i, 123.0), 0.006 + 0.005 * noise(i, 124.0), 180 * noise(i, 125.0), 9), "#D9A98A", 0.005, 1, 0.4) }; val t = put(listOf(0.0, pick(y0 < 0, -0.39, 0.445), 0.0, pick(y0 < 0, -0.3, 0.36), 0.0, pick(y0 < 0, -0.2, 0.28)), bx, by, 1.0, rot); a.tube(t, 0.04, 0.026, "#F2C94C", true) }
        for (s in listOf(-1.0, 1.0)) { val z = put(listOf(s * 0.135, 0.19), bx, by, 1.0, q); val c = listOf(x + s * 0.12, 0.27, x + s * (0.19 + 0.02 * s * q / 90), 0.36, (x + s * 0.19 + z[0]) / 2 + s * 0.03, (0.45 + z[1]) / 2, z[0], z[1]); a.tube(c, 0.018, 0.018, "#C98A6A", true) }; a.blob(listOf(x - 0.15, 0.42, x - 0.1, 0.36, x + 0.1, 0.36, x + 0.15, 0.42, x + 0.13 - 0.05 * sin(rd(q)), 0.53, x - 0.05 * sin(rd(q)), 0.56, x - 0.13 - 0.05 * sin(rd(q)), 0.53), "#FBE38A", 0.03)
        sponge(listOf(-0.075, -0.4, 0.075, -0.4, 0.075, -0.2, 0.09, -0.12, 0.13, -0.03, 0.115, 0.045, 0.06, 0.08, 0.0, 0.066, -0.06, 0.08, -0.115, 0.045, -0.13, -0.03, -0.09, -0.12, -0.075, -0.2), -0.13, 0.05, 0.085, 0.0); a.cord(listOf(x - 0.122, by + 0.005, x - 0.108, by + 0.052, x - 0.06, by + 0.082, x, by + 0.069, x + 0.06, by + 0.082, x + 0.108, by + 0.052, x + 0.122, by + 0.005), 0.0125, 0.0125, "#4F93C4"); a.cord(listOf(x - 0.12, by + 0.005, x - 0.106, by + 0.05, x - 0.06, by + 0.079, x, by + 0.066, x + 0.06, by + 0.079, x + 0.106, by + 0.05, x + 0.12, by + 0.005), 0.0075, 0.0075, "#A9D8F2")
        sponge(lo, 0.15, 0.25, 0.085, q); a.cord(put(listOf(-0.122, 0.11, -0.06, 0.131, 0.0, 0.121, 0.06, 0.131, 0.122, 0.11), bx, by, 1.0, q), 0.0125, 0.0125, "#4F93C4"); a.cord(put(listOf(-0.12, 0.108, -0.06, 0.129, 0.0, 0.119, 0.06, 0.129, 0.12, 0.108), bx, by, 1.0, q), 0.0075, 0.0075, "#A9D8F2")
        tag(p, 0.86, 0.2, "kemik", 0.51, 0.24); tag(p, 0.86, 0.36, "eklem sıvısı", 0.585, 0.43); tag(p, 0.86, 0.5, "eklem kıkırdağı", 0.555, 0.475); p.txt(1.08, 0.8, "çok hareket eder", 0.045, Sc.GREEN)
    }
}

internal object ArmModel : SciModel("sci.bio.arm_muscles", "Kolun kasları ve kaldıraç", 1.4, 1.2, "kas, biseps, triseps, antagonist, kaldıraç, dirsek, kuvvet, kasılma") {
    override val labelRight = true
    override val defs = listOf(angP("a", "α", "Dirsek açısı", 90.0, 40.0, 170.0, 5.0), numP("m", "m", "Eldeki kütle", 5.0, 0.0, 50.0, 0.5, "kg"), numP("L", "L", "Yük kolu", 35.0, 20.0, 45.0, 1.0, "cm"), numP("d", "d", "Kuvvet kolu", 4.0, 2.0, 8.0, 0.5, "cm"), gravP())
    override val derived = listOf(Derived("F", "Biseps kuvveti", "N", "m") { it["m"] * it["g"] * it["L"] / it["d"] })
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun label(v: ParamValues): List<String> { val f = v["m"] * v["g"] * v["L"] / v["d"]; return listOf("F = m·g·L/d", "F = ${nm(f, 0)} N") }
    override fun steps(v: ParamValues): List<String> = st("F = m·g·L/d", v)
    override fun paint(p: Pen, v: ParamValues) {
        val al = if (v.time == null) v["a"] else 95 + 55 * cos(PI * tm(v) / 2); val ex = 0.42; val ey = 0.62; val t = rd(al - 90); val hx = ex + 0.4 * cos(t); val hy = ey + 0.4 * sin(t); val sy = 0.2; val bend = sc((170 - al) / 130, 0.0, 1.0); val ix = ex + 0.1 * cos(t); val iy = ey + 0.1 * sin(t); val a = art(p)
        fun fa(u: Double, w: Double): List<Double> = put(listOf(u, w), ex, ey, 1.0, al - 90)
        // omuz ve kürek kemiği
        a.blob(listOf(0.3, 0.14, 0.36, 0.08, 0.44, 0.1, 0.4, 0.16, 0.36, 0.24, 0.3, 0.36, 0.24, 0.3, 0.25, 0.2), "#E6D6B2", 0.04); a.tube(listOf(0.24, 0.09, 0.34, 0.07, 0.45, 0.095), 0.014, 0.018, "#E6D6B2", true)
        // yumuşak doku çizgisi (kolun dış hattı)
        val skin = ArrayList<Double>(); for (z in listOf(ex - 0.13, 0.12, ex - 0.145, 0.36, ex - 0.1, 0.56)) { skin.add(z) }; for (l in listOf(listOf(-0.03, 0.085), listOf(0.12, 0.075), listOf(0.3, 0.05), listOf(0.4, 0.045), listOf(0.4, -0.045), listOf(0.28, -0.055), listOf(0.13, -0.08))) { for (z in fa(l[0], l[1])) { skin.add(z) } }; for (z in listOf(ex + 0.1 + 0.035 * bend, mix(0.53, 0.48, bend), ex + 0.13 + 0.045 * bend, 0.36, ex + 0.12, 0.14)) { skin.add(z) }; a.glass(cat(skin, true, 7), SKIN, 0.55)
        // triseps (arkada), üst kol kemiği, dön kemiği ve dirsek kemiği
        val tr = fa(-0.045, 0.012); muscleArt(a, listOf(ex - 0.025, sy - 0.04, ex - 0.075, 0.34, ex - 0.07, 0.48, tr[0], tr[1]), 0.05 + 0.03 * (1 - bend), "#C9605A")
        val r1 = fa(0.02, -0.016); val r2 = fa(0.375, -0.014); val u1 = fa(-0.05, 0.012); val u2 = fa(0.375, 0.017); boneArt(a, u1[0], u1[1], u2[0], u2[1], 0.0125, 0.024); boneArt(a, ex, 0.13, ex, ey + 0.008, 0.02, 0.042); a.ball(ex - 0.005, 0.145, 0.045, 0.042, 0.0, "#EFE3C6"); boneArt(a, r1[0], r1[1], r2[0], r2[1], 0.0115, 0.02); a.ball(ex, ey, 0.018, 0.018, 0.0, "#A9D8F2")
        // ön kol kasları ve biseps
        val f1 = fa(0.02, -0.03); val f2 = fa(0.14, -0.045); val f3 = fa(0.36, -0.018); muscleArt(a, listOf(f1[0], f1[1], f2[0], f2[1], f3[0], f3[1]), 0.026, "#CE6B64"); muscleArt(a, listOf(ex + 0.02, sy - 0.05, ex + 0.07 + 0.02 * bend, mix(sy, iy, 0.3), ex + 0.075 + 0.035 * bend, mix(sy, iy, 0.55), mix(ex + 0.07, ix, 0.6), mix(sy, iy, 0.82), ix, iy - 0.005), 0.05 + 0.034 * bend, MEAT)
        // el
        a.blob(listOf(hx - 0.03 * cos(t), hy - 0.03 * sin(t) - 0.03, hx + 0.03, hy - 0.045, hx + 0.06, hy - 0.01, hx + 0.045, hy + 0.035, hx, hy + 0.04, hx - 0.04, hy + 0.025), SKIN, 0.03); for (i in span(4)) { a.line(listOf(hx - 0.005 + 0.014 * i.toDouble(), hy + 0.036, hx + 0.0 + 0.014 * i.toDouble(), hy + 0.012), "#A8704E", 0.9) }
        if (v["m"] > 0) { a.cord(listOf(hx - 0.02, hy + 0.07, hx - 0.015, hy + 0.028, hx + 0.03, hy + 0.028, hx + 0.035, hy + 0.07), 0.0065, 0.0065, "#455A64"); a.body(cat(listOf(hx - 0.045, hy + 0.07, hx + 0.06, hy + 0.07, hx + 0.08, hy + 0.15, hx + 0.07, hy + 0.165, hx - 0.055, hy + 0.165, hx - 0.065, hy + 0.15), true, 2), "#7B8C97", 0.03, 5, 1.2); p.txt(hx + 0.008, hy + 0.12, "m", 0.045, "#FFFFFF"); p.vec(hx + 0.008, min(hy + 0.17, 1.13), hx + 0.008, min(hy + 0.24, 1.19), "", Sc.GREEN) }; p.vec(ix, iy, mix(ix, ex + 0.05, 0.3), iy - 0.16, "F", "#FFEB3B")
        val up = bend > 0.45; p.txtL(0.98, 0.2, sel(up, "Biseps kasılır, kısalır", "Biseps gevşer, uzar"), 0.036, "#C62828"); p.txtL(0.98, 0.27, sel(up, "Triseps gevşer, uzar", "Triseps kasılır, kısalır"), 0.036, "#AD6A6A"); p.txt(0.13, 0.46, "triseps", 0.042); p.txt(0.68, 0.32, "biseps", 0.042); p.txt(0.22, 0.7, "dirsek", 0.042); p.line(0.29, 0.69, ex - 0.02, ey + 0.01).stroke("#455A64").wd(0.8); p.line(0.2, 0.455, ex - 0.09, 0.42).stroke("#455A64").wd(0.8); p.line(0.62, 0.32, ex + 0.1, 0.36).stroke("#455A64").wd(0.8)
    }
    override fun grips(v: ParamValues): List<Grip> { val b = rd(v["a"] - 90); return listOf(Grip("a", 0.42 + 0.4 * cos(b), 0.62 + 0.4 * sin(b))) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> = mapOf("a" to sc(rnd(dg(atan2(y - 0.62, x - 0.42)) + 90), 40.0, 170.0))
}

internal object SarcomereModel : SciModel("sci.bio.sarcomere", "Kasın kasılması (sarkomer)", 1.5, 0.9, "sarkomer, aktin, miyozin, kasılma, kayan iplikler, I bandı, A bandı, H bölgesi") {
    override val defs = listOf(numP("q", "%", "Kasılma", 0.0, 0.0, 100.0, 10.0))
    override fun motionPeriod(v: ParamValues): Double? = 3.0
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else (1 - cos(2 * PI * tm(v) / 3)) / 2; val cx = 0.75; val half = 0.62 - 0.2 * q; val al = 0.44; val my = 0.36; val a = art(p)
        a.flat(listOf(cx - half - 0.06, 0.17, cx + half + 0.06, 0.17, cx + half + 0.06, 0.63, cx - half - 0.06, 0.63), "#FBEDE8", 0.0); a.flat(listOf(cx - my, 0.17, cx + my, 0.17, cx + my, 0.63, cx - my, 0.63), "#F3D6CF", 0.0)
        // titin: miyozini Z çizgisine bağlayan yay
        for (i in span(3)) { val y = 0.2935 + 0.107 * i.toDouble(); for (s in listOf(-1.0, 1.0)) { val l = ArrayList<Double>(); for (j in span(17)) { l.add(mix(cx + s * half, cx + s * my, j.toDouble() / 16)); l.add(y + 0.009 * pick(j % 2 == 0, 1.0, -1.0) * pick(j == 0 || j == 16, 0.0, 1.0)) }; a.poly(l, "#7CB342", 1.1) } }
        // aktin: iki sarmal boncuk dizisi
        for (s in listOf(-1.0, 1.0)) { val z = cx + s * half; for (i in span(4)) { val y = 0.24 + 0.107 * i.toDouble(); val n = 26; for (j in span(n)) { val u = (j.toDouble() + 0.5) / n.toDouble(); val w = 0.0075 * sin(6 * PI * u); val x = z - s * al * u; a.ball(x, y - w, 0.0098, 0.0098, 0.0, "#F08A80"); a.ball(x, y + w, 0.0098, 0.0098, 0.0, "#D8433F") } } }
        // miyozin: kalın demet ve başlar
        for (i in span(3)) { val y = 0.2935 + 0.107 * i.toDouble(); val k = md(q * 4 + pick(v.time == null, 0.0, 0.0), 1.0); for (j in span(7)) { for (s in listOf(-1.0, 1.0)) { val x = cx + s * (0.09 + 0.042 * j.toDouble()); for (u in listOf(-1.0, 1.0)) { val tip = x + s * (0.016 - 0.03 * k); a.cord(listOf(x - s * 0.012, y + u * 0.008, x, y + u * 0.018, tip, y + u * 0.031), 0.0042, 0.0042, "#2F5E9E"); a.ball(tip, y + u * 0.0335, 0.0088, 0.0068, u * s * 30, "#6FA3E0") } } }; a.tube(listOf(cx - my, y, cx, y, cx + my, y), 0.0125, 0.0125, "#3F74BD", true); for (j in span(12)) { a.line(listOf(cx - my + 0.06 * j.toDouble(), y + 0.008, cx - my + 0.03 + 0.06 * j.toDouble(), y - 0.008), "#244D82", 0.7) } }
        a.cord(listOf(cx, 0.24, cx, 0.4, cx, 0.56), 0.004, 0.004, "#5D4037"); for (s in listOf(-1.0, 1.0)) { val z = cx + s * half; val xy = ArrayList<Double>(); for (i in span(17)) { xy.add(z + 0.012 * pick(i % 2 == 0, 1.0, -1.0)); xy.add(0.19 + 0.42 * i.toDouble() / 16) }; a.poly(xy, "#4A2C1A", 4.2); a.poly(xy, "#A1714A", 2.2) }
        val h = max(half - al, 0.0); p.dim(cx - half, 0.12, cx + half, 0.12, ""); p.txt(cx, 0.07, "sarkomer", 0.042); p.dim(cx - my, 0.69, cx + my, 0.69, ""); p.txt(cx, 0.735, "A bandı (değişmez)", 0.038); if (h > 0.03) { p.dim(cx - h, 0.81, cx + h, 0.81, ""); p.txt(cx, 0.855, "H bölgesi", 0.036) }
        p.txt(0.14, 0.74, "aktin", 0.045, "#B3261E"); p.txt(0.14, 0.81, "miyozin", 0.045, "#2F5E9E"); p.txt(1.35, 0.74, "Z çizgisi", 0.042); p.txt(1.33, 0.81, sel(q > 0.5, "Kasılmış", "Gevşemiş"), 0.042, Sc.GREEN)
    }
}

internal object EarModel : SciModel("sci.bio.ear", "Kulak", 1.5, 1.0, "kulak, işitme, kulak zarı, çekiç, örs, üzengi, salyangoz, yarım daire kanalları, östaki borusu, denge") {
    override val defs = listOf(togP("hide", "Etiketler", "hide_labels"))
    override fun motionPeriod(v: ParamValues): Double? = 1.0
    override fun paint(p: Pen, v: ParamValues) {
        val d = if (v.time == null) 0.0 else 0.008 * sin(2 * PI * 3 * tm(v)); val a = art(p); val un = v.time ?: 0.0
        // şakak kemiği
        a.body(cat(listOf(0.36, 0.2, 0.55, 0.17, 0.8, 0.15, 1.05, 0.13, 1.3, 0.2, 1.38, 0.4, 1.34, 0.62, 1.2, 0.74, 1.04, 0.79, 0.88, 0.72, 0.6, 0.7, 0.36, 0.68), true, 7), "#E6D2A8", 0.03, 3, 1.2); for (i in span(70)) { val x = 0.38 + 0.94 * noise(i, 131.0); val y = 0.2 + 0.5 * noise(i, 132.0); if (y < 0.33 + 0.02 * sin(x * 9) || y > 0.62) { a.hollow(ring(x, y, 0.011 + 0.01 * noise(i, 133.0), 0.009 + 0.007 * noise(i, 134.0), 180 * noise(i, 135.0), 10), "#C9A871", 0.006, 1, 0.5) } }
        // kulak kepçesi
        a.blob(listOf(0.33, 0.62, 0.35, 0.4, 0.33, 0.2, 0.24, 0.07, 0.13, 0.05, 0.05, 0.14, 0.03, 0.3, 0.06, 0.46, 0.1, 0.6, 0.14, 0.75, 0.21, 0.83, 0.28, 0.78, 0.29, 0.68), SKIN, 0.05); a.cord(listOf(0.27, 0.17, 0.2, 0.11, 0.13, 0.12, 0.09, 0.2, 0.09, 0.32, 0.12, 0.46, 0.15, 0.58), 0.011, 0.007, "#C98F6C"); a.cord(listOf(0.24, 0.25, 0.18, 0.2, 0.15, 0.28, 0.17, 0.42, 0.19, 0.54, 0.24, 0.62), 0.008, 0.008, "#C98F6C"); a.cave(listOf(0.27, 0.36, 0.21, 0.36, 0.19, 0.46, 0.22, 0.56, 0.28, 0.58, 0.31, 0.48), "#C07A58", 0.03)
        // kulak yolu
        a.body(cat(listOf(0.25, 0.385, 0.38, 0.4, 0.5, 0.385, 0.64, 0.4, 0.64, 0.58, 0.5, 0.575, 0.38, 0.59, 0.25, 0.58), true, 5), "#EBB08E", 0.012, 2, 1.0); a.flat(cat(listOf(0.24, 0.415, 0.38, 0.428, 0.5, 0.413, 0.632, 0.425, 0.632, 0.555, 0.5, 0.547, 0.38, 0.56, 0.24, 0.55), true, 5), "#7A3F30", 0.8); a.flat(cat(listOf(0.24, 0.45, 0.4, 0.46, 0.62, 0.45, 0.62, 0.53, 0.4, 0.53, 0.24, 0.52), true, 5), "#95543F", 0.0); for (i in span(7)) { a.line(listOf(0.3 + 0.03 * i.toDouble(), 0.422, 0.31 + 0.03 * i.toDouble(), 0.445), "#3B1E14", 0.8) }
        // orta kulak boşluğu ve östaki borusu
        a.tube(listOf(0.76, 0.58, 0.85, 0.72, 0.99, 0.86, 1.08, 0.93), 0.04, 0.05, "#E8A08E", false); a.flat(pipe(cat(listOf(0.76, 0.56, 0.85, 0.72, 0.99, 0.86, 1.08, 0.93), false, 6), 0.02, 0.028, false, 0.0), "#8A4638", 0.0); a.cave(listOf(0.65, 0.4, 0.7, 0.31, 0.79, 0.29, 0.87, 0.35, 0.89, 0.47, 0.84, 0.59, 0.75, 0.63, 0.67, 0.58), "#C97B6A", 0.045)
        a.body(cat(listOf(0.636, 0.4, 0.65 + d, 0.44, 0.665 + d, 0.49, 0.65 + d, 0.54, 0.636, 0.585, 0.63, 0.54, 0.644 + d, 0.49, 0.63, 0.44), true, 6), "#E9C3B0", 0.006, 2, 1.0)
        // kemikçikler
        a.tube(listOf(0.662 + d, 0.5, 0.685 + d, 0.43, 0.705 + d, 0.375), 0.0085, 0.013, "#EFE3C6", true); a.ball(0.712 + d, 0.36, 0.027, 0.024, 0.0, "#EFE3C6"); a.ball(0.745 + d, 0.375, 0.022, 0.02, 0.0, "#E3D2A6"); a.tube(listOf(0.75 + d, 0.385, 0.768 + d, 0.43, 0.783 + d, 0.475), 0.012, 0.0075, "#E3D2A6", true); a.cord(listOf(0.785 + d, 0.473, 0.815 + d, 0.448, 0.855 + d, 0.445), 0.0095, 0.0075, "#7A6038"); a.cord(listOf(0.785 + d, 0.475, 0.815 + d, 0.505, 0.855 + d, 0.51), 0.0095, 0.0075, "#7A6038"); a.cord(listOf(0.785 + d, 0.473, 0.815 + d, 0.448, 0.855 + d, 0.445), 0.0065, 0.0052, "#F3E9CF"); a.cord(listOf(0.785 + d, 0.475, 0.815 + d, 0.505, 0.855 + d, 0.51), 0.0065, 0.0052, "#F3E9CF"); a.body(capsule(0.861 + d, 0.478, 0.042, 0.0095, 90.0, 6), "#EFE3C6", 0.006, 2, 0.9)
        // iç kulak: yarım daire kanalları, dehliz, salyangoz
        val pur = "#9B86CF"; a.tube(listOf(0.95, 0.42, 0.93, 0.28, 0.99, 0.2, 1.05, 0.27, 1.01, 0.41), 0.0175, 0.0175, pur, true); a.tube(listOf(0.93, 0.45, 0.89, 0.34, 0.9, 0.24, 0.95, 0.27, 0.96, 0.42), 0.0165, 0.0165, "#B3A2DE", true); a.tube(listOf(0.95, 0.42, 1.02, 0.34, 1.1, 0.34, 1.09, 0.4, 1.0, 0.44), 0.0165, 0.0165, "#8871BF", true); a.blob(listOf(0.89, 0.44, 0.94, 0.39, 1.02, 0.41, 1.05, 0.48, 1.0, 0.55, 0.92, 0.55, 0.88, 0.5), pur, 0.035)
        val sp = ArrayList<Double>(); for (i in span(46)) { val u = i.toDouble() / 45; val t = PI * 1.05 + 2 * PI * 2.6 * u; val r = 0.135 * (1 - 0.84 * u); sp.add(1.13 + r * cos(t)); sp.add(0.55 + r * 0.92 * sin(t)) }; a.tube(listOf(0.98, 0.52, 1.0, 0.58, 1.02, 0.6), 0.036, 0.036, pur, true); a.tube(sp, 0.037, 0.014, pur, true); a.line(sp, "#5E4A96", 1.0)
        a.tube(listOf(1.15, 0.53, 1.24, 0.45, 1.33, 0.42, 1.46, 0.42), 0.019, 0.03, "#F2C94C", false); a.tube(listOf(1.03, 0.41, 1.12, 0.4, 1.22, 0.41, 1.34, 0.4), 0.011, 0.016, "#F2C94C", false); for (i in span(3)) { a.line(listOf(1.26, 0.436 + 0.009 * i.toDouble(), 1.36, 0.412 + 0.01 * i.toDouble(), 1.45, 0.41 + 0.01 * i.toDouble()), "#B5851B", 0.8) }
        if (v.time != null) { for (i in span(4)) { val x = 0.02 + 0.6 * md(un + i.toDouble() / 4, 1.0); p.arc(x - 0.05, 0.485, 0.05, 0.055, -50.0, 100.0).stroke("#29B6F6").wd(1.8).tag("wave") }; for (i in span(3)) { val z = along(sp, md(un + i.toDouble() / 3, 1.0)); a.glass(ring(z[0], z[1], 0.02, 0.02, 0.0, 16), "#FFF176", 0.75) } }
        if (v.text("hide") == "") { tag(p, 0.02, 0.95, "kulak kepçesi", 0.13, 0.66); tag(p, 0.36, 0.78, "kulak yolu", 0.44, 0.5); tag(p, 0.36, 0.88, "kulak zarı", 0.645, 0.555); tag(p, 0.44, 0.07, "çekiç", 0.705, 0.355); tag(p, 0.6, 0.07, "örs", 0.748, 0.37); tag(p, 0.72, 0.07, "üzengi", 0.82, 0.45); tag(p, 0.9, 0.07, "yarım daire kanalları", 1.0, 0.21); tag(p, 1.23, 0.8, "salyangoz", 1.15, 0.66); tag(p, 1.17, 0.9, "östaki borusu", 1.03, 0.885); tag(p, 1.27, 0.145, "işitme siniri", 1.42, 0.41) }
    }
}

/** Üst kenarı [y0], altı yumuşak çizgi olan tabaka. */
private fun ground2(low: List<Double>, y0: Double): List<Double> { val q = cat(low, false, 5); val r = ArrayList<Double>(); for (z in q) { r.add(z) }; r.add(low[low.size - 2]); r.add(y0); r.add(low[0]); r.add(y0); return r }
internal object SkinModel : SciModel("sci.bio.skin", "Deri (kesit)", 1.4, 1.0, "deri, epidermis, dermis, ter bezi, yağ bezi, kıl, reseptör, dokunma, duyu organı") {
    override val labelRight = true
    override val defs = listOf(optP("state", "Ortam sıcaklığı", listOf("sk_normal", "sk_hot", "sk_cold")), togP("hide", "Etiketler", "hide_labels"))
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("state") == "sk_hot") 3.0 else null
    override fun label(v: ParamValues): List<String> = listOf(if (v.text("state") == "sk_hot") "Damarlar genişler, terleme artar" else if (v.text("state") == "sk_cold") "Damarlar daralır, kıllar dikleşir" else "")
    override fun paint(p: Pen, v: ParamValues) {
        val s = v.text("state"); val hot = s == "sk_hot"; val cold = s == "sk_cold"; val w = 0.95; val a = art(p); val un = v.time ?: 0.0
        // tabakalar: yağ dokusu, dermis, epidermis
        a.flat(listOf(0.0, 0.74, w, 0.74, w, 0.98, 0.0, 0.98), "#F5D76E", 1.0); for (i in span(44)) { val x = 0.035 + 0.083 * (i % 11).toDouble() + pick((i / 11) % 2 == 0, 0.0, 0.04); val y = 0.775 + 0.057 * (i / 11).toDouble(); if (x < w - 0.03) { a.body(cat(ring(x, y, 0.041, 0.031, 20 * noise(i, 141.0), 7), true, 3), "#FBE58F", 0.02, 3, 0.7) } }
        a.flat(ground2(listOf(0.0, 0.75, 0.2, 0.735, 0.45, 0.755, 0.7, 0.735, w, 0.75), 0.27), "#F0AE9B", 1.0); for (i in span(60)) { val x = 0.03 + 0.86 * noise(i, 142.0); val y = 0.36 + 0.36 * noise(i, 143.0); val r = 0.05 * (noise(i, 144.0) - 0.5); a.line(listOf(x, y, x + 0.03, y + r, x + 0.06, y + r * 0.4), sel(i % 2 == 0, "#DB8D7C", "#F9CDBF"), 1.0) }
        val top = ArrayList<Double>(); for (i in span(49)) { val x = w * i.toDouble() / 48; top.add(x); top.add(0.19 + 0.006 * sin(i.toDouble() * 1.1) + 0.02 * exp(-pw((x - pick(cold, 0.33, 0.3)) / 0.02, 2.0)) - pick(cold, 0.03 * exp(-pw((x - 0.36) / 0.05, 2.0)), 0.0)) }; val bot = ArrayList<Double>(); for (i in span(97)) { val x = w * i.toDouble() / 96; bot.add(x); bot.add(0.335 + 0.026 * sin(x * 62)) }
        val ep = ArrayList<Double>(); for (z in top) { ep.add(z) }; for (i in span(97)) { ep.add(bot[2 * (96 - i)]); ep.add(bot[2 * (96 - i) + 1]) }; a.flat(ep, "#D98368", 1.2); for (j in span(4)) { val l = ArrayList<Double>(); val f = 0.82 - 0.2 * j.toDouble(); for (z in top) { l.add(z) }; for (i in span(97)) { val x = bot[2 * (96 - i)]; val c = min(i / 2, 48); val ty = top[2 * (48 - c) + 1]; l.add(x); l.add(mix(ty, bot[2 * (96 - i) + 1], f)) }; a.flat(l, listOf("#E79A7D", "#F0B396", "#F7CBB0", "#F3DCC5")[j], 0.0) }
        for (i in span(56)) { val x = 0.012 + w * i.toDouble() / 57; a.ball(x, 0.322 + 0.026 * sin(x * 62), 0.0062, 0.0085, 0.0, "#8E4A78") }; for (i in span(60)) { val x = 0.015 + 0.0155 * i.toDouble(); a.dot(x, 0.268 + 0.014 * (i % 3).toDouble(), 0.0036, "#A8645A") }; for (i in span(14)) { a.line(listOf(0.02 + 0.066 * i.toDouble(), 0.206, 0.05 + 0.066 * i.toDouble(), 0.203, 0.075 + 0.066 * i.toDouble(), 0.207), "#C9A284", 0.8) }
        // damarlar: sıcakta genişler, soğukta daralır
        val r = pick(hot, 0.0215, pick(cold, 0.0075, 0.0135)); for (i in span(5)) { val x = 0.07 + 0.2 * i.toDouble(); a.tube(listOf(x, 0.665, x + 0.012, 0.5, x + 0.02, 0.4, x + 0.035, 0.375), r * 0.42, r * 0.36, VRED, true); a.tube(listOf(x + 0.035, 0.375, x + 0.05, 0.4, x + 0.055, 0.5, x + 0.06, 0.71), r * 0.36, r * 0.42, VBLUE, true) }; a.tube(listOf(0.0, 0.67, 0.2, 0.655, 0.4, 0.675, 0.6, 0.655, 0.8, 0.675, w, 0.665), r, r, VRED, false); a.tube(listOf(0.0, 0.715, 0.2, 0.705, 0.4, 0.725, 0.6, 0.705, 0.8, 0.725, w, 0.715), r * 1.05, r * 1.05, VBLUE, false)
        // kıl: soğan, kılıf, yağ bezi, kıl kası
        val hx = pick(cold, 0.33, 0.2); val hair = listOf(0.36, 0.665, 0.345, 0.45, mix(0.33, hx, 0.35), 0.22, hx, 0.02); a.tube(listOf(0.362, 0.67, 0.347, 0.45, mix(0.332, hx, 0.3), 0.235), 0.0265, 0.017, "#D98368", true); a.blob(listOf(0.325, 0.69, 0.335, 0.63, 0.362, 0.61, 0.39, 0.63, 0.4, 0.69, 0.362, 0.715), "#C9705C", 0.025); a.tube(hair, 0.0115, 0.0055, "#5D3A24", true); a.ball(0.362, 0.69, 0.011, 0.014, 0.0, "#E9807A")
        a.tube(listOf(0.41, 0.47, 0.38, 0.41, 0.355, 0.385), 0.011, 0.009, "#F2DB84", true); for (i in span(5)) { val z = listOf(0.405, 0.455, 0.44, 0.47, 0.41, 0.495, 0.445, 0.505, 0.425, 0.48); a.ball(z[2 * i], z[2 * i + 1], 0.0245, 0.021, 0.0, "#F2DB84") }; muscleArt(a, listOf(0.375, 0.6, 0.44, 0.52, 0.5, pick(cold, 0.345, 0.36)), pick(cold, 0.019, 0.013), "#C4524C")
        // ter bezi
        val g = ArrayList<Double>(); for (i in span(44)) { val t = i.toDouble() * 0.62; val u = i.toDouble() / 43; g.add(0.7 + 0.05 * cos(t) * (0.55 + 0.45 * sin(t * 0.31))); g.add(0.585 + 0.04 * sin(t) - 0.02 * u) }; a.tube(g, 0.0088, 0.0088, "#7DB7DE", true); val duct = ArrayList<Double>(); duct.add(g[86]); duct.add(g[87]); for (i in span(13)) { val u = i.toDouble() / 12; duct.add(0.7 + 0.009 * sin(i.toDouble() * 1.9)); duct.add(mix(0.5, 0.195, u)) }; a.tube(duct, 0.0068, 0.0068, "#9CCBEA", true); if (hot) { for (i in span(4)) { val u = md(un / 3 + i.toDouble() / 4, 1.0); val x = 0.7 + 0.035 * (i.toDouble() - 1.5); val y = 0.175 - pick(v.time == null, 0.02 * (i % 2).toDouble(), 0.07 * u); a.body(cat(listOf(x, y - 0.024, x + 0.0125, y, x + 0.009, y + 0.012, x, y + 0.016, x - 0.009, y + 0.012, x - 0.0125, y), true, 4), "#6EC1F0", 0.008, 3, 0.7) } }
        // reseptörler: dokunma (üstte), basınç (derinde, soğan gibi katmanlı)
        a.tube(listOf(0.86, 0.43, 0.875, 0.55, 0.9, 0.62, w, 0.63), 0.0068, 0.0095, "#F2C94C", false); a.ball(0.86, 0.395, 0.021, 0.034, 0.0, "#C79BD6"); for (i in span(4)) { a.line(listOf(0.843, 0.378 + 0.013 * i.toDouble(), 0.86, 0.384 + 0.013 * i.toDouble(), 0.877, 0.377 + 0.013 * i.toDouble()), "#6A3D7E", 0.9) }; a.tube(listOf(0.16, 0.62, 0.22, 0.63, 0.3, 0.605), 0.006, 0.006, "#F2C94C", true); for (i in span(5)) { a.flat(ring(0.135, 0.605, 0.05 - 0.0088 * i.toDouble(), 0.036 - 0.0064 * i.toDouble(), 15.0, 26), sel(i % 2 == 0, "#D9B7E2", "#F1E0F5"), 0.8) }; a.cord(listOf(0.12, 0.601, 0.17, 0.615), 0.0045, 0.0045, "#F2A900")
        if (v.text("hide") == "") { tag(p, 1.02, 0.12, "kıl", mix(0.33, hx, 0.75), 0.105); tag(p, 1.02, 0.22, "epidermis", 0.93, 0.25); tag(p, 1.02, 0.32, "yağ bezi", 0.445, 0.47); tag(p, 1.02, 0.42, "dokunma reseptörü", 0.87, 0.4); tag(p, 1.02, 0.52, "dermis", 0.93, 0.51); tag(p, 1.02, 0.61, "ter bezi", 0.74, 0.58); tag(p, 1.02, 0.7, "kan damarları", 0.9, 0.675); tag(p, 1.02, 0.79, "yağ dokusu", 0.92, 0.82); tag(p, 1.02, 0.88, "basınç reseptörü", 0.15, 0.62) }
    }
}

internal object SensesModel : SciModel("sci.bio.tongue_nose", "Dil ve burun", 1.4, 1.0, "dil, burun, tat, koku, tat tomurcuğu, koku reseptörü, koku soğancığı, duyu organı") {
    override val defs = listOf(optP("kind", "Organ", listOf("sn_tongue", "sn_bud", "sn_nose")))
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "sn_nose") 3.0 else null
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val a = art(p)
        if (k == "sn_tongue") {
            // dil sırtı: V dizili çanaksı, yanda yapraksı, uçta mantarsı papillalar
            a.blob(listOf(0.17, 0.2, 0.22, 0.09, 0.33, 0.05, 0.45, 0.07, 0.57, 0.05, 0.68, 0.09, 0.73, 0.2, 0.62, 0.23, 0.45, 0.28, 0.28, 0.23), "#C9606E", 0.05); a.blob(listOf(0.18, 0.26, 0.28, 0.16, 0.45, 0.2, 0.62, 0.16, 0.72, 0.26, 0.755, 0.46, 0.71, 0.7, 0.59, 0.88, 0.45, 0.94, 0.31, 0.88, 0.19, 0.7, 0.145, 0.46), "#E9808C", 0.09); for (i in span(18)) { a.ball(0.25 + 0.4 * noise(i, 151.0), 0.09 + 0.09 * noise(i, 152.0), 0.017, 0.014, 0.0, "#D9707E") }
            a.cord(listOf(0.45, 0.34, 0.452, 0.55, 0.45, 0.72, 0.45, 0.86), 0.008, 0.003, "#B8505F"); for (i in span(300)) { val x = 0.18 + 0.54 * md(i.toDouble() * 0.618, 1.0); val y = 0.34 + 0.56 * md(i.toDouble() * 0.7548, 1.0); if (pw((x - 0.45) / 0.265, 2.0) + pw((y - 0.55) / 0.35, 2.0) < 1 && abs(x - 0.45) > 0.012) { a.line(listOf(x, y, x + 0.002, y - 0.012), sel(i % 2 == 0, "#F9B9C0", "#CF6573"), 1.1) } }
            for (i in span(26)) { val x = 0.24 + 0.42 * md(i.toDouble() * 0.618 + 0.13, 1.0); val y = 0.46 + 0.42 * md(i.toDouble() * 0.7548 + 0.07, 1.0); if (pw((x - 0.45) / 0.235, 2.0) + pw((y - 0.55) / 0.32, 2.0) < 1 && abs(x - 0.45) > 0.03) { a.ball(x, y, 0.0105, 0.0105, 0.0, "#E0404F") } }; for (i in span(9)) { val u = (i.toDouble() - 4) / 4; val x = 0.45 + 0.205 * u; val y = 0.335 - 0.085 * abs(u); a.flat(ring(x, y, 0.0225, 0.019, 0.0, 20), "#8E3341", 0.9); a.ball(x, y, 0.0155, 0.013, 0.0, "#F09AA3") }; for (s in listOf(-1.0, 1.0)) { for (i in span(7)) { a.cord(listOf(0.45 + s * 0.29, 0.38 + 0.022 * i.toDouble(), 0.45 + s * 0.255, 0.383 + 0.022 * i.toDouble()), 0.0065, 0.0045, "#B8505F") } }
            tag(p, 0.86, 0.22, "çanaksı papilla", 0.61, 0.275); tag(p, 0.86, 0.42, "yapraksı papilla", 0.725, 0.43); tag(p, 0.86, 0.6, "mantarsı papilla", 0.585, 0.62); p.txtL(0.86, 0.78, "tatlı, ekşi, tuzlu, acı, umami", 0.034); p.txtL(0.86, 0.84, "her bölgede algılanır", 0.034); return
        }
        if (k == "sn_bud") {
            // çevre epitel hücreleri, soğan biçimli tomurcuk, mikrovilluslar, sinir lifleri
            a.flat(listOf(0.0, 0.2, 0.9, 0.2, 0.9, 0.86, 0.0, 0.86), "#F3BFC4", 1.0); for (i in span(66)) { val x = 0.04 + 0.082 * (i % 11).toDouble() + pick((i / 11) % 2 == 0, 0.0, 0.04); val y = 0.25 + 0.106 * (i / 11).toDouble(); val e = 0.25 * sqrt(max(1 - pw((y - 0.54) / 0.4, 2.0), 0.0)); if (abs(x - 0.45) > e + 0.02 && x < 0.87) { a.body(cat(ring(x, y, 0.044, 0.049, 30 * noise(i, 155.0), 7), true, 3), "#F4B4BC", 0.015, 3, 0.7); a.ball(x, y, 0.0115, 0.0135, 0.0, "#A8567E") } }
            a.flat(listOf(0.0, 0.86, 0.9, 0.86, 0.9, 1.0, 0.0, 1.0), "#F7D9C4", 0.9); a.blob(listOf(0.415, 0.2, 0.3, 0.31, 0.215, 0.5, 0.235, 0.69, 0.34, 0.82, 0.45, 0.845, 0.56, 0.82, 0.665, 0.69, 0.685, 0.5, 0.6, 0.31, 0.485, 0.2), "#F6DDB8", 0.03); a.cave(listOf(0.412, 0.17, 0.42, 0.24, 0.45, 0.262, 0.48, 0.24, 0.488, 0.17), "#B9707A", 0.015)
            val od = listOf(0, 8, 1, 7, 2, 6, 3, 5, 4); for (z in od) { val i = z; val u = (i.toDouble() - 4) / 4; val l = listOf(0.45 + 0.022 * u, 0.25, 0.45 + 0.12 * u, 0.36, 0.45 + 0.19 * u, 0.52, 0.45 + 0.16 * u, 0.68, 0.45 + 0.07 * u, 0.8); val c = sel(i % 2 == 0, "#9A6BC4", "#EE9FB4"); val q = cat(l, false, 6); val n = q.size / 2; val m = ArrayList<Double>(); for (j in span(n)) { m.add(0.008 + 0.024 * pw(sin(PI * (j.toDouble() + 0.5) / n.toDouble()), 0.8)) }; val o = ArrayList<Double>(); for (j in span(n)) { o.add(q[2 * j] - m[j]); o.add(q[2 * j + 1]) }; for (j in span(n)) { o.add(q[2 * (n - 1 - j)] + m[n - 1 - j]); o.add(q[2 * (n - 1 - j) + 1]) }; a.body(o, c, 0.02, 4, 0.9); a.ball(0.45 + 0.187 * u, 0.57, 0.0135, 0.021, 0.0, sel(i % 2 == 0, "#4A2A78", "#B5406A")); if (i % 2 == 0) { for (j in span(3)) { a.cord(listOf(0.45 + 0.022 * u, 0.25, 0.45 + 0.02 * u + 0.004 * (j.toDouble() - 1), 0.2, 0.45 + 0.016 * u + 0.006 * (j.toDouble() - 1), 0.155), 0.0022, 0.0014, "#5E3A8C") }; a.cord(listOf(0.45 + 0.07 * u, 0.79, 0.45 + 0.06 * u, 0.86, 0.45 + 0.02 * u, 0.92, 0.45, 1.0), 0.0065, 0.0085, "#E0A81E") } }
            tag(p, 0.98, 0.18, "tat gözeneği", 0.48, 0.19); tag(p, 0.98, 0.4, "tat hücresi", 0.54, 0.44); tag(p, 0.98, 0.62, "destek hücresi", 0.6, 0.55); tag(p, 0.98, 0.94, "tat siniri", 0.455, 0.95); return
        }
        // burun kesiti: yüz hattı, kemik, konkalar, damak, koku soğancığı
        val face = cat(listOf(0.42, 0.0, 0.4, 0.1, 0.35, 0.18, 0.26, 0.31, 0.15, 0.47, 0.075, 0.585, 0.085, 0.665, 0.16, 0.69, 0.23, 0.715, 0.215, 0.78, 0.17, 0.83, 0.19, 0.88), false, 7); val o = ArrayList<Double>(); for (z in face) { o.add(z) }; for (z in listOf(0.96, 0.88, 0.96, 0.0)) { o.add(z) }; a.body(o, SKIN, 0.03, 3, 1.4); a.flat(cat(listOf(0.45, 0.02, 0.44, 0.13, 0.5, 0.2, 0.62, 0.225, 0.78, 0.22, 0.9, 0.2, 0.91, 0.03), true, 5), "#EDB7B4", 0.9); for (i in span(5)) { a.line(listOf(0.5 + 0.09 * i.toDouble(), 0.05, 0.53 + 0.09 * i.toDouble(), 0.1, 0.5 + 0.09 * i.toDouble(), 0.14), "#B97876", 1.0) }
        a.cave(listOf(0.13, 0.655, 0.17, 0.56, 0.28, 0.41, 0.4, 0.28, 0.54, 0.265, 0.72, 0.27, 0.83, 0.34, 0.88, 0.5, 0.9, 0.7, 0.9, 0.86, 0.82, 0.86, 0.8, 0.72, 0.62, 0.68, 0.42, 0.68, 0.26, 0.69), "#C9655C", 0.035); a.flat(cat(listOf(0.125, 0.64, 0.2, 0.6, 0.245, 0.66, 0.215, 0.715, 0.13, 0.69), true, 5), "#7A3530", 0.0); a.flat(cat(listOf(0.24, 0.7, 0.45, 0.705, 0.62, 0.7, 0.78, 0.735, 0.79, 0.79, 0.62, 0.75, 0.44, 0.75, 0.25, 0.755), true, 5), "#E6A08E", 0.9); a.flat(cat(listOf(0.3, 0.715, 0.5, 0.717, 0.64, 0.722, 0.64, 0.738, 0.5, 0.736, 0.3, 0.74), true, 4), "#EFE3C6", 0.7)
        for (i in span(3)) { val y = 0.36 + 0.105 * i.toDouble(); val x0 = 0.43 - 0.06 * i.toDouble(); a.blob(listOf(x0, y + 0.02, x0 + 0.09, y - 0.012, 0.63, y, 0.76, y + 0.03, 0.78, y + 0.06, 0.66, y + 0.058, x0 + 0.13, y + 0.05), "#EE9A98", 0.03) }
        // koku epiteli, elek kemiği, soğancık
        for (i in span(9)) { val x = 0.475 + 0.028 * i.toDouble(); a.body(capsule(x, 0.288, 0.018, 0.0085, 90.0, 5), sel(i % 2 == 0, "#B07AD0", "#E9C7F0"), 0.006, 2, 0.6); if (i % 2 == 0) { a.cord(listOf(x, 0.275, x + 0.002, 0.25, mix(x, 0.6, 0.15), 0.205), 0.003, 0.004, "#E0A81E"); for (j in span(3)) { a.line(listOf(x, 0.305, x + 0.007 * (j.toDouble() - 1), 0.325), "#7E4AA0", 0.8) } } }; for (i in span(9)) { a.body(capsule(0.461 + 0.028 * i.toDouble(), 0.252, 0.0105, 0.0095, 0.0, 4), "#EFE3C6", 0.005, 2, 0.7) }; a.tube(listOf(0.68, 0.19, 0.8, 0.165, 0.94, 0.17), 0.0145, 0.013, "#F2C94C", false); a.ball(0.6, 0.193, 0.115, 0.026, 0.0, "#F2C94C")
        val path = listOf(0.08, 0.86, 0.13, 0.72, 0.2, 0.57, 0.33, 0.41, 0.48, 0.335, 0.7, 0.325); p.smooth(path).dashed().stroke("#1B5E20").wd(1.5); run(p, v, path, 3.0, 5, 0.012, "#43A047"); if (v.time == null) { for (i in span(5)) { val z = along(path, 0.06 + 0.2 * i.toDouble()); a.ball(z[0], z[1], 0.011, 0.011, 0.0, "#43A047") } }
        tag(p, 1.02, 0.12, "koku soğancığı", 0.62, 0.185); tag(p, 1.02, 0.28, "koku reseptörleri", 0.7, 0.29); tag(p, 1.02, 0.46, "burun boşluğu", 0.85, 0.55); p.txt(0.2, 0.95, "koku tanecikleri", 0.042, "#1B5E20")
    }
}

internal val SCI_BODY: List<ParamModel> = listOf(
    CirculationModel, BreathingModel, AlveolusModel, EnzymeModel, EnzymeActivityModel, VillusModel, NephronModel, ReflexModel, SynapseModel, EndocrineModel, JointModel, ArmModel, SarcomereModel, EarModel, SkinModel, SensesModel,
)
