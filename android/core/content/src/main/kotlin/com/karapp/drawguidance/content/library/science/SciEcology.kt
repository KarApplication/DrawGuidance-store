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


// v64 K13 (biyoloji B4, B5, B7, B8): ekoloji, bitkiler, bağışıklık ve mikrobiyoloji, mikroskopta ölçme.

private fun find(l: List<String>, s: String): Int { for (i in span(l.size)) { if (l[i] == s) { return i } }; return -1 }
/** "çim > çekirge > kurbağa; çim > tavşan": canlılar ve bağlar (yenen, yiyen sıra numaraları). */
internal class Web(val who: List<String>, val a: List<Int>, val b: List<Int>, val level: List<Int>, val cycle: Boolean) {
}
internal fun parseWeb(s: String): Web {
    val names = ArrayList<String>(); val a = ArrayList<Int>(); val b = ArrayList<Int>()
    for (chain in parts(s.replace("→", ">").replace(",", ";"), ";")) { var last = -1; for (w in parts(chain, ">")) { var i = find(names, w); if (i < 0) { names.add(w); i = names.size - 1 }; if (last >= 0 && last != i) { var dup = false; for (e in span(a.size)) { if (a[e] == last && b[e] == i) { dup = true } }; if (!dup) { a.add(last); b.add(i) } }; last = i } }
    // basamak: üreticiden en uzun yol; canlı sayısına ulaşırsa döngü vardır
    val lv = ArrayList<Int>(); for (i in span(names.size)) { lv.add(0) }; var cycle = false
    for (k in span(names.size + 1)) { for (e in span(a.size)) { if (lv[b[e]] < lv[a[e]] + 1 && lv[a[e]] < names.size) { lv[b[e]] = lv[a[e]] + 1 } } }; for (x in lv) { if (x >= names.size) { cycle = true } }
    return Web(names, a, b, lv, cycle)
}
internal object FoodWebModel : SciModel("sci.bio.food_web", "Besin zinciri ve besin ağı", 1.5, 1.0, "besin zinciri, besin ağı, üretici, tüketici, otçul, etçil, ekosistem") {
    override val defs = listOf(txtP("web", "Canlılar (yenen > yiyen; zincirler ; ile ayrılır)", "çim > çekirge > kurbağa > yılan; çim > tavşan > yılan; tavşan > kartal; yılan > kartal"))
    private fun alone(w: Web, i: Int): Boolean { for (e in span(w.a.size)) { if (w.a[e] == i || w.b[e] == i) { return false } }; return true }
    override fun notes(v: ParamValues): List<String> { val w = parseWeb(v.text("web")); val r = ArrayList<String>(); var lone = false; for (i in span(w.who.size)) { if (alone(w, i)) { lone = true } }; if (lone) { r.add("FOOD_ALONE") }; if (w.cycle) { r.add("FOOD_CYCLE") }; if (w.who.size > 14) { r.add("FOOD_MANY") }; return r }
    override fun paint(p: Pen, v: ParamValues) {
        val w = parseWeb(v.text("web")); val n = w.who.size; if (n == 0 || n > 14) { return }; var top = 0; for (i in span(n)) { top = max(top, w.level[i]) }; if (w.cycle) { p.txt(0.75, 0.5, "?", 0.3, Sc.RED); return }
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>(); val gap = pick(top > 0, 0.76 / max(top.toDouble(), 1.0), 0.0)
        for (i in span(n)) { var c = 0; var k = 0; for (j in span(n)) { if (w.level[j] == w.level[i]) { if (j < i) { k = k + 1 }; c = c + 1 } }; xs.add(0.38 + 1.08 * (k.toDouble() + 0.5 + pick(w.level[i] % 2 == 1 && c < 3, 0.12, 0.0)) / c.toDouble()); ys.add(0.89 - gap * w.level[i].toDouble()) }
        val rank = listOf("üretici", "birincil tüketici", "ikincil tüketici", "üçüncül tüketici", "dördüncül tüketici"); for (i in span(min(top + 1, 5))) { p.txtL(0.01, 0.89 - gap * i.toDouble(), rank[i], 0.034, "#546E7A") }
        for (e in span(w.a.size)) { val x1 = xs[w.a[e]]; val y1 = ys[w.a[e]]; val x2 = xs[w.b[e]]; val y2 = ys[w.b[e]]; p.vec(x1, y1 - 0.05, mix(x2, x1, 0.06), y2 + 0.055, "", "#455A64") }
        for (i in span(n)) { val t = w.who[i]; val f = 0.045; val hw = p.tw(t, f) / 2 + 0.03; p.rrect(xs[i] - hw, ys[i] - 0.045, 2 * hw, 0.09, 0.03).fill(if (w.level[i] == 0) "#C8E6C9" else if (w.level[i] == 1) "#FFF9C4" else if (w.level[i] == 2) "#FFE0B2" else "#FFCDD2").stroke(if (alone(w, i)) Sc.RED else "#37474F").wd(1.3).tag("node"); p.txt(xs[i], ys[i], t, f) }
    }
}

/** Basamakların örnek canlıları: çim, çekirge, kurbağa, yılan, kartal. */
private fun creature(a: Art, i: Int, x: Double, y: Double, s: Double) {
    if (i == 0) { grassArt(a, x + s * 0.1, y + s * 0.36, s * 3.4) }
    else if (i == 1) { a.cord(put(listOf(0.02, 0.05, 0.16, -0.22, 0.3, 0.2), x, y, s, 0.0), s * 0.035, s * 0.016, "#4F7F2A"); a.cord(put(listOf(-0.1, 0.08, -0.12, 0.2, -0.17, 0.24), x, y, s, 0.0), s * 0.016, s * 0.01, "#4F7F2A"); a.cord(put(listOf(-0.02, 0.08, -0.01, 0.2, -0.05, 0.25), x, y, s, 0.0), s * 0.016, s * 0.01, "#4F7F2A"); a.body(put(capsule(0.05, 0.02, 0.26, 0.075, -6.0, 7), x, y, s, 0.0), "#7DB049", s * 0.04, 4, 0.9); a.ball(x - s * 0.22, y + s * 0.03, s * 0.085, s * 0.095, 0.0, "#8CC152"); a.dot(x - s * 0.245, y + s * 0.0, s * 0.024, "#1E1410"); a.cord(put(listOf(-0.27, -0.03, -0.36, -0.14, -0.44, -0.16), x, y, s, 0.0), s * 0.008, s * 0.005, "#4F7F2A") }
    else if (i == 2) { a.body(cat(put(listOf(-0.3, 0.02, -0.18, -0.16, 0.02, -0.18, 0.2, -0.05, 0.28, 0.12, 0.2, 0.2, -0.1, 0.2, -0.28, 0.12), x, y, s, 0.0), true, 6), "#5FA84C", s * 0.12, 5, 1.0); a.body(cat(put(listOf(0.02, 0.12, 0.12, 0.0, 0.28, 0.02, 0.32, 0.14, 0.2, 0.22, 0.06, 0.22), x, y, s, 0.0), true, 5), "#4C9140", s * 0.06, 4, 0.9); a.cord(put(listOf(-0.12, 0.12, -0.16, 0.2, -0.24, 0.24), x, y, s, 0.0), s * 0.03, s * 0.018, "#4C9140"); a.cord(put(listOf(0.24, 0.2, 0.12, 0.24, 0.3, 0.25), x, y, s, 0.0), s * 0.024, s * 0.016, "#4C9140"); a.ball(x - s * 0.17, y - s * 0.15, s * 0.06, s * 0.06, 0.0, "#E9D98A"); a.dot(x - s * 0.18, y - s * 0.15, s * 0.026, "#1E1410"); a.line(put(listOf(-0.29, 0.04, -0.2, 0.06, -0.1, 0.02), x, y, s, 0.0), "#2C5A25", 0.9) }
    else if (i == 3) { val l = put(listOf(0.34, 0.2, 0.16, 0.12, -0.02, 0.22, -0.2, 0.14, -0.1, 0.0, 0.1, 0.02, 0.2, -0.1, 0.04, -0.2, -0.16, -0.17), x, y, s, 0.0); a.cord(l, s * 0.03, s * 0.068, "#6B4F2A"); a.cord(l, s * 0.018, s * 0.05, "#C49A52"); for (j in span(9)) { val z = along(l, 0.08 + 0.1 * j.toDouble()); a.ball(z[0], z[1], s * 0.022, s * 0.022, 0.0, "#7A5A2E") }; a.ball(x - s * 0.2, y - s * 0.17, s * 0.085, s * 0.062, 0.0, "#C49A52"); a.dot(x - s * 0.22, y - s * 0.185, s * 0.017, "#1E1410"); a.poly(put(listOf(-0.28, -0.165, -0.35, -0.16, -0.38, -0.18), x, y, s, 0.0), "#D32F2F", 1.0) }
    else { for (d in listOf(-1.0, 1.0)) { a.body(cat(put(listOf(d * 0.05, -0.05, d * 0.2, -0.2, d * 0.44, -0.24, d * 0.5, -0.12, d * 0.4, -0.06, d * 0.42, 0.0, d * 0.3, 0.02, d * 0.28, 0.07, d * 0.08, 0.08), x, y, s, 0.0), true, 4), "#6D4A2C", s * 0.07, 4, 0.9) }; a.flat(put(listOf(-0.05, 0.1, 0.05, 0.1, 0.1, 0.28, 0.0, 0.25, -0.1, 0.28), x, y, s, 0.0), "#F2EDE3", 0.8); a.ball(x, y + s * 0.03, s * 0.09, s * 0.15, 0.0, "#6D4A2C"); a.ball(x, y - s * 0.14, s * 0.07, s * 0.072, 0.0, "#F4EFE6"); a.flat(put(listOf(-0.03, -0.12, 0.03, -0.12, 0.0, -0.05), x, y, s, 0.0), "#F2A71B", 0.6); a.dot(x - s * 0.026, y - s * 0.155, s * 0.011, "#1E1410"); a.dot(x + s * 0.026, y - s * 0.155, s * 0.011, "#1E1410") }
}
internal object EcoPyramidModel : SciModel("sci.bio.eco_pyramid", "Ekolojik piramitler", 1.4, 1.0, "enerji piramidi, biyokütle, sayı piramidi, yüzde on kuralı, besin zinciri") {
    override val defs = listOf(optP("kind", "Piramit", listOf("pyr_energy", "pyr_biomass", "pyr_number")), numP("E", "E₁", "Üreticilerdeki miktar", 10000.0, 1.0, 1000000.0, 100.0), numP("k", "%", "Üst basamağa geçen oran", 10.0, 1.0, 50.0, 1.0), intP("n", "n", "Basamak sayısı", 4.0, 2.0, 5.0), togP("turn", "Üretici", "pyr_inverted"))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key != "turn" || v.text("kind") != "pyr_energy"
    override fun notes(v: ParamValues): List<String> = if (v["k"] < 5 || v["k"] > 20) listOf("NOT_TEN_PERCENT") else emptyList()
    private fun amount(v: ParamValues, i: Int): Double { val inv = v.text("turn") != "" && v.text("kind") != "pyr_energy"; return if (inv && i == 0) pick(v.text("kind") == "pyr_number", 1.0, v["E"] * v["k"] / 100 * 0.3) else v["E"] * pw(v["k"] / 100, i.toDouble()) }
    override fun paint(p: Pen, v: ParamValues) {
        val n = v["n"].toInt(); val u = sel(v.text("kind") == "pyr_energy", " kJ", sel(v.text("kind") == "pyr_biomass", " g/m²", "")); val h = 0.86 / n.toDouble(); val cs = listOf("#7CB85C", "#F2CF55", "#F0A04B", "#DE6B5C", "#A874C9"); val who = listOf("üretici", "birincil tüketici", "ikincil tüketici", "üçüncül tüketici", "dördüncül tüketici"); var lo = 1e18; var hi = 0.0; val a = art(p)
        for (i in span(n)) { lo = min(lo, amount(v, i)); hi = max(hi, amount(v, i)) }
        for (i in span(n)) {
            // üç boyutlu basamak: ön yüz, üst yüz, yan yüz
            val m = amount(v, i); val q = ln(m / lo) / max(ln(hi / lo), 1e-9); val w = 0.2 + 0.62 * q; val y = 0.96 - h * (i.toDouble() + 1); val x0 = 0.45 - w / 2; val x1 = 0.45 + w / 2; val d = 0.045; val c = cs[i]; val dy = d * 0.62
            a.flat(listOf(x0, y + dy, x0 + d, y, x1 + d, y, x1, y + dy), mixC(c, "#FFFFFF", 0.35), 1.1); a.flat(listOf(x1, y + dy, x1 + d, y, x1 + d, y + h - dy, x1, y + h), mixC(c, "#24060F", 0.3), 1.1); a.flat(listOf(x0, y + dy, x1, y + dy, x1, y + h, x0, y + h), c, 1.1); a.glass(listOf(x0, y + dy, x1, y + dy, x1, y + dy + (h - dy) * 0.28, x0, y + dy + (h - dy) * 0.28), "#FFFFFF", 0.18)
            p.txt(0.45, y + (h + dy) / 2, big(m) + u, min(0.05, w * 0.95 / max(p.tw(big(m) + u, 1.0), 1.0))); creature(a, i, 0.97, y + h * 0.5, min(h, 0.2)); p.txtL(1.07, y + h * 0.5, who[i], 0.04); if (i > 0 && v.text("turn") == "") { p.txtL(1.07, y + h * 0.97, "↑ ${nm(v["k"])} %", 0.034, Sc.RED) }
        }
    }
}

/** Döngü oku: ad, kırık çizgi, yazının yeri. */
internal class CycleArrow(val id: String, val xy: List<Double>, val tx: Double, val ty: Double, val c: String) {
}
private val WATER: List<CycleArrow> = listOf(CycleArrow("cy_evaporate", listOf(1.2, 0.74, 1.2, 0.36), 1.37, 0.56, "#1E88E5"), CycleArrow("cy_transpire", listOf(0.68, 0.56, 0.72, 0.36), 0.88, 0.5, "#43A047"), CycleArrow("cy_condense", listOf(1.1, 0.12, 0.75, 0.12), 0.92, 0.06, "#546E7A"), CycleArrow("cy_rain", listOf(0.34, 0.3, 0.24, 0.5), 0.12, 0.38, "#1565C0"), CycleArrow("cy_runoff", listOf(0.36, 0.66, 0.6, 0.76, 0.96, 0.8), 0.82, 0.84, "#1E88E5"), CycleArrow("cy_infiltrate", listOf(0.3, 0.78, 0.32, 0.92, 0.95, 0.94), 0.6, 0.97, "#5D4037"))
private val CARBON: List<CycleArrow> = listOf(CycleArrow("cy_photosynthesis", listOf(0.5, 0.2, 0.62, 0.45), 0.4, 0.33, "#43A047"), CycleArrow("cy_feed", listOf(0.76, 0.6, 0.92, 0.64), 0.86, 0.53, "#FB8C00"), CycleArrow("cy_respire", listOf(1.02, 0.56, 0.92, 0.2), 1.13, 0.42, "#E53935"), CycleArrow("cy_decay", listOf(1.0, 0.72, 0.9, 0.88), 1.13, 0.8, "#6D4C41"), CycleArrow("cy_decomposer", listOf(0.62, 0.9, 0.34, 0.74, 0.3, 0.2), 0.42, 0.68, "#8D6E63"), CycleArrow("cy_burn", listOf(0.13, 0.52, 0.16, 0.2), 0.14, 0.41, "#424242"), CycleArrow("cy_ocean", listOf(1.32, 0.2, 1.32, 0.7), 1.38, 0.28, "#1E88E5"))
private val NITRO: List<CycleArrow> = listOf(CycleArrow("cy_fixation", listOf(0.3, 0.2, 0.42, 0.82), 0.22, 0.46, "#1E88E5"), CycleArrow("cy_nitrify", listOf(0.6, 0.9, 0.84, 0.9), 0.72, 0.955, "#6D4C41"), CycleArrow("cy_uptake", listOf(0.84, 0.86, 0.7, 0.68), 0.93, 0.76, "#43A047"), CycleArrow("cy_feed", listOf(0.76, 0.6, 0.92, 0.64), 0.86, 0.53, "#FB8C00"), CycleArrow("cy_ammonify", listOf(1.04, 0.72, 1.2, 0.9, 0.62, 0.84), 1.27, 0.8, "#8D6E63"), CycleArrow("cy_denitrify", listOf(0.95, 0.86, 1.3, 0.6, 1.16, 0.2), 1.31, 0.45, "#E53935"))
private fun arrowIds(l: List<CycleArrow>): List<String> { val r = ArrayList<String>(); r.add("mark_none"); for (a in l) { r.add(a.id) }; return r }
/** Zemin: üst çizgisi yumuşak, yanları ve altı düz. */
private fun ground(top: List<Double>, x0: Double, x1: Double, y1: Double): List<Double> { val r = ArrayList<Double>(); for (z in cat(top, false, 4)) { r.add(z) }; r.add(x1); r.add(y1); r.add(x0); r.add(y1); return r }
internal object CycleModel : SciModel("sci.bio.matter_cycles", "Madde döngüleri", 1.5, 1.0, "su döngüsü, karbon döngüsü, azot döngüsü, buharlaşma, fotosentez, ayrıştırıcı, nitrifikasyon") {
    override val defs = listOf(optP("kind", "Döngü", listOf("cyc_water", "cyc_carbon", "cyc_nitrogen")), optP("mw", "Su döngüsünde vurgulanan", arrowIds(WATER)), optP("mc", "Karbon döngüsünde vurgulanan", arrowIds(CARBON)), optP("mn", "Azot döngüsünde vurgulanan", arrowIds(NITRO)))
    override fun shown(d: ParamDef, v: ParamValues): Boolean { val k = v.text("kind"); return if (d.key == "mw") k == "cyc_water" else if (d.key == "mc") k == "cyc_carbon" else if (d.key == "mn") k == "cyc_nitrogen" else true }
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val water = k == "cyc_water"; val l = if (water) WATER else if (k == "cyc_carbon") CARBON else NITRO; val m = v.text(if (water) "mw" else if (k == "cyc_carbon") "mc" else "mn")
        val g = art(p); for (i in span(6)) { val y = 0.12 * i.toDouble(); g.flat(listOf(0.0, y, 1.5, y, 1.5, y + 0.1205, 0.0, y + 0.1205), mixC("#8CC9F0", "#EEF8FD", i.toDouble() / 5), 0.0) }
        g.flat(ground(listOf(0.0, 0.62, 0.2, 0.58, 0.45, 0.63, 0.7, 0.59, 0.95, 0.62, 1.2, 0.6, 1.5, 0.63), 0.0, 1.5, 0.78), "#A9CFA0", 0.0); if (water) { mountainArt(g, 0.0, 0.56, 0.7, 0.3) }
        // toprak kesiti: çim, humus, kum, kayaç
        g.flat(listOf(0.0, 0.69, 0.5, 0.71, 1.0, 0.735, 1.08, 1.0, 0.0, 1.0), "#B98D5E", 0.0); g.flat(ground(listOf(0.0, 0.76, 0.3, 0.775, 0.6, 0.77, 1.015, 0.79), 0.0, 1.08, 1.0), "#CBA877", 0.0); g.flat(listOf(0.0, 0.965, 0.4, 0.955, 0.8, 0.965, 1.07, 0.96, 1.08, 1.0, 0.0, 1.0), "#8E8478", 0.0); for (i in span(34)) { g.ball(0.02 + 1.0 * noise(i, 15.0), 0.78 + 0.17 * noise(i, 16.0), 0.004 + 0.007 * noise(i, 17.0), 0.004 + 0.005 * noise(i, 18.0), 0.0, "#9C7A50") }
        g.flat(listOf(0.0, 0.665, 0.5, 0.7, 1.0, 0.725, 1.005, 0.745, 0.5, 0.722, 0.0, 0.7), "#5C9E3F", 0.0); for (i in span(40)) { val x = 0.98 * i.toDouble() / 39; g.poly(listOf(x, 0.69 + 0.04 * x, x + 0.004, 0.672 + 0.04 * x), "#7DB955", 1.0) }
        if (k != "cyc_nitrogen") { for (i in span(5)) { val y = 0.75 + 0.05 * i.toDouble(); g.flat(listOf(1.0 + 0.016 * i.toDouble(), y, 1.5, y, 1.5, 1.0, 1.08, 1.0), mixC("#5DB7E3", "#1F6FA8", i.toDouble() / 4), 0.0) }; for (i in span(4)) { val y = 0.755 + 0.035 * i.toDouble(); val x = 1.03 + 0.012 * i.toDouble(); g.line(listOf(x, y, x + 0.09, y - 0.007, x + 0.18, y, x + 0.27, y - 0.007, x + 0.36, y, 1.49, y - 0.005), "#D6F0FB", 1.1) } }
        if (water) { sunArt(g, 1.41, 0.09, 0.05); cloudArt(g, 0.42, 0.2, 1.0, "#AEBBC5"); cloudArt(g, 1.24, 0.2, 0.95, "#F3F8FB"); for (i in span(9)) { g.cord(listOf(0.3 + 0.03 * i.toDouble(), 0.27 + 0.02 * (i % 3).toDouble(), 0.294 + 0.03 * i.toDouble(), 0.295 + 0.02 * (i % 3).toDouble()), 0.0022, 0.0035, "#3E8FD0") } }
        else { cloudArt(g, 0.4, 0.12, 1.0, "#E4EEF4"); cloudArt(g, 1.2, 0.12, 1.0, "#E4EEF4"); p.rrect(0.55, 0.075, 0.5, 0.085, 0.04).fill("#FFFFFF").op(0.85).wd(0.8); p.txt(0.8, 0.118, sel(k == "cyc_carbon", "atmosferde CO₂", "atmosferde N₂"), 0.045) }
        treeArt(g, 0.68, 0.722, 0.85); if (!water) { cowArt(g, 1.0, 0.65, 0.85) }
        if (k == "cyc_carbon") { factoryArt(g, 0.13, 0.69, 0.95); g.body(cat(listOf(0.55, 0.905, 0.72, 0.885, 0.9, 0.905, 0.91, 0.945, 0.72, 0.965, 0.55, 0.945), true, 5), "#6B4A33", 0.02, 3, 1.0); p.txt(0.73, 0.925, "ölü maddeler", 0.042, "#FFFFFF") }
        if (k == "cyc_nitrogen") { g.body(ring(0.5, 0.88, 0.095, 0.042, 0.0, 26), "#F2C84B", 0.02, 3, 1.0); p.txt(0.5, 0.88, "NH₄⁺", 0.048); g.body(ring(0.95, 0.9, 0.095, 0.042, 0.0, 26), "#9CCB6B", 0.02, 3, 1.0); p.txt(0.95, 0.9, "NO₃⁻", 0.048) }
        for (a in l) {
            val on = m == a.id; val w = pick(on, 3.0, 1.6); val c = if (m == "mark_none" || on) a.c else "#B0BEC5"; val n = a.xy.size
            p.smooth(a.xy).stroke(c).wd(w).tag("arrow:${a.id}"); p.head(a.xy[n - 2], a.xy[n - 1], a.xy[n - 2] - a.xy[n - 4], a.xy[n - 1] - a.xy[n - 3], c); val tx = SciChoices.names[a.id] ?: ""; val fs = pick(on, 0.042, 0.036); val tw = p.tw(tx, fs) + 0.024; p.rrect(sc(a.tx, tw / 2, 1.5 - tw / 2) - tw / 2 - 0.006, a.ty - fs * 0.72, tw, fs * 1.44, fs * 0.5).fill("#FFFFFF").noStroke().op(0.82); p.txt(sc(a.tx, tw / 2, 1.5 - tw / 2), a.ty, tx, fs, mixC(c, "#000000", 0.25))
            if (v.time != null) { for (i in span(3)) { val q = along(a.xy, md(tm(v) / 4 + i.toDouble() / 3, 1.0)); p.circle(q[0], q[1], 0.014).fill(a.c).wd(0.7).tag("flow") } }
        }
    }
}

/** Lotka–Volterra: [i] adımda av ve avcı (RK4). */
private fun lotka(v: ParamValues, n: Int, dt: Double): List<Double> {
    var x = v["N"]; var y = v["P"]; val a = v["a"]; val b = v["b"]; val c = v["c"]; val d = v["d"]; val r = ArrayList<Double>(); r.add(x); r.add(y)
    for (i in span(n)) {
        val k1 = x * (a - b * y); val l1 = y * (d * x - c); val x2 = x + k1 * dt / 2; val y2 = y + l1 * dt / 2; val k2 = x2 * (a - b * y2); val l2 = y2 * (d * x2 - c); val x3 = x + k2 * dt / 2; val y3 = y + l2 * dt / 2; val k3 = x3 * (a - b * y3); val l3 = y3 * (d * x3 - c); val x4 = x + k3 * dt; val y4 = y + l3 * dt
        x = sc(x + dt / 6 * (k1 + 2 * k2 + 2 * k3 + x4 * (a - b * y4)), 0.0, 1e6); y = sc(y + dt / 6 * (l1 + 2 * l2 + 2 * l3 + y4 * (d * x4 - c)), 0.0, 1e6); r.add(x); r.add(y)
    }
    return r
}
internal object PredatorPreyModel : SciModel("sci.bio.predator_prey", "Av–avcı ilişkisi", 1.5, 1.0, "av, avcı, popülasyon, tavşan, vaşak, Lotka-Volterra, grafik") {
    override val defs = listOf(optP("kind", "Grafik", listOf("lv_time", "lv_phase")), numP("N", "N₀", "Başlangıçta av", 40.0, 1.0, 200.0, 5.0), numP("P", "P₀", "Başlangıçta avcı", 9.0, 1.0, 100.0, 1.0), numP("a", "a", "Avın çoğalma hızı", 0.6, 0.05, 2.0, 0.05, "1/yıl"), numP("b", "b", "Avlanma hızı", 0.03, 0.005, 0.2, 0.005), numP("c", "c", "Avcının ölüm hızı", 0.8, 0.05, 2.0, 0.05, "1/yıl"), numP("d", "d", "Avın avcıya katkısı", 0.026, 0.002, 0.2, 0.002))
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun label(v: ParamValues): List<String> = listOf("dN/dt = aN − bNP;  dP/dt = dNP − cP", "N* = c/d = ${nm(v["c"] / v["d"], 1)};  P* = a/b = ${nm(v["a"] / v["b"], 1)}")
    override fun paint(p: Pen, v: ParamValues) {
        val n = 1600; val r = lotka(v, n, 0.025); var m1 = 1.0; var m2 = 1.0; for (i in span(n + 1)) { m1 = max(m1, r[2 * i]); m2 = max(m2, r[2 * i + 1]) }; val m = max(m1, m2); val q = if (v.time == null) 1.0 else md(tm(v), 8.0) / 8; val last = max((q * n.toDouble()).toInt(), 8)
        val x0 = 0.14; val y0 = 0.9; val t = v.text("kind") == "lv_time"; val a = ArrayList<Double>(); val b = ArrayList<Double>()
        for (i in span(last / 8 + 1)) { val j = i * 8; if (t) { val x = x0 + 1.2 * j.toDouble() / n.toDouble(); a.add(x); a.add(y0 - 0.6 * r[2 * j] / m); b.add(x); b.add(y0 - 0.6 * r[2 * j + 1] / m) } else { a.add(x0 + 1.2 * r[2 * j] / m1); a.add(y0 - 0.6 * r[2 * j + 1] / m2) } }
        if (t) { p.axes(x0, y0, 1.26, 0.66, "yıl", "N, P"); p.poly(a).stroke(Sc.GREEN).wd(1.8).tag("prey"); p.poly(b).stroke(Sc.RED).wd(1.8).tag("predator"); for (i in span(4)) { p.txt(x0 + 0.3 * (i.toDouble() + 1), y0 + 0.045, "${10 * (i + 1)}", 0.036) }; p.txt(x0 - 0.07, y0 - 0.6, nm(m, 0), 0.036); p.txt(1.2, 0.18, "av", 0.05, Sc.GREEN); p.txt(1.38, 0.18, "avcı", 0.05, Sc.RED) }
        else { p.axes(x0, y0, 1.26, 0.66, "av", "avcı"); p.poly(a).stroke(Sc.ORANGE).wd(1.8).tag("phase"); p.dot(x0 + 1.2 * v["c"] / v["d"] / m1, y0 - 0.6 * v["a"] / v["b"] / m2, 0.014, Sc.BLUE).tag("eq"); p.txt(x0 - 0.07, y0 - 0.6, nm(m2, 0), 0.036); p.txt(x0 + 1.2, y0 + 0.045, nm(m1, 0), 0.036) }
        val z = a.size; p.dot(a[z - 2], a[z - 1], 0.018, sel(t, Sc.GREEN, Sc.ORANGE)).tag("now"); if (t) { p.dot(b[z - 2], b[z - 1], 0.018, Sc.RED).tag("now") }
    }
}

private fun fLight(l: Double): Double = 1 - exp(-l / 15)
private fun fCo2(c: Double): Double = 1 - exp(-c / 0.04)
/** Sıcaklık: 30 °C'de en yüksek, 0 ve 45 °C'de sıfır. */
private fun fTemp(t: Double): Double = pick(t <= 0 || t >= 45, 0.0, pick(t < 30, pw(t / 30, 1.3), 1 - pw((t - 30) / 15, 2.0)))
internal object PhotoRateModel : SciModel("sci.bio.photosynthesis_rate", "Fotosentez hızı", 1.5, 1.0, "fotosentez, ışık şiddeti, karbondioksit, sıcaklık, sınırlayıcı etken, hız grafiği") {
    override val defs = listOf(optP("kind", "Yatay eksen", listOf("px_light", "px_co2", "px_temp")), numP("L", "I", "Işık şiddeti", 30.0, 0.0, 100.0, 5.0, "klx"), numP("C", "CO₂", "CO₂ derişimi", 0.04, 0.0, 0.2, 0.01, "%"), numP("T", "T", "Sıcaklık", 25.0, 0.0, 50.0, 1.0, "°C"))
    private fun rate(l: Double, c: Double, t: Double): Double = 100 * min(min(fLight(l), fCo2(c)), fTemp(t))
    override fun label(v: ParamValues): List<String> { val a = fLight(v["L"]); val b = fCo2(v["C"]); val c = fTemp(v["T"]); return listOf("v = ${nm(rate(v["L"], v["C"], v["T"]), 1)} %", if (c <= a && c <= b) "Sınırlayan etken: sıcaklık" else if (a <= b) "Sınırlayan etken: ışık" else "Sınırlayan etken: karbondioksit") }
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val x0 = 0.16; val y0 = 0.88; val l = v["L"]; val c = v["C"]; val t = v["T"]; val m = if (k == "px_light") 100.0 else if (k == "px_co2") 0.2 else 50.0
        p.axes(x0, y0, 1.26, 0.64, if (k == "px_light") "klx" else if (k == "px_co2") "CO₂ %" else "°C", "%"); for (i in span(5)) { val z = m * (i.toDouble() + 1) / 5; p.txt(x0 + 1.18 * (i.toDouble() + 1) / 5, y0 + 0.045, nm(z), 0.036) }; p.txt(0.08, y0 - 0.56, "100", 0.036)
        p.graph(x0, y0, 1.18, 0.56, m, 0.0, 100.0, Sc.GREEN) { z -> if (k == "px_light") rate(z, c, t) else if (k == "px_co2") rate(l, z, t) else rate(l, c, z) }.tag("curve")
        p.graph(x0, y0, 1.18, 0.56, m, 0.0, 100.0, "#B0BEC5") { z -> if (k == "px_light") 100 * fLight(z) else if (k == "px_co2") 100 * fCo2(z) else 100 * fTemp(z) }.dashed().wd(1.0)
        val x = if (k == "px_light") l else if (k == "px_co2") c else t; p.dot(x0 + 1.18 * x / m, y0 - 0.56 * rate(l, c, t) / 100, 0.02, Sc.RED).tag("now")
    }
    override fun grips(v: ParamValues): List<Grip> { val k = v.text("kind"); val m = if (k == "px_light") v["L"] / 100 else if (k == "px_co2") v["C"] / 0.2 else v["T"] / 50; return listOf(Grip("x", 0.16 + 1.18 * m, 0.88 - 0.56 * rate(v["L"], v["C"], v["T"]) / 100)) }
    override fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> { val q = sc((x - 0.16) / 1.18, 0.0, 1.0); val k = v.text("kind"); return if (k == "px_light") mapOf("L" to rnd(q * 100)) else if (k == "px_co2") mapOf("C" to rnd(q * 20) / 100) else mapOf("T" to rnd(q * 50)) }
}

/** Yaprakta net gaz alışverişi: fotosentez (0–10) − solunum (2). */
private fun gross(l: Double): Double = 10 * fLight(l)
internal object PhotoRespModel : SciModel("sci.bio.photosynthesis_respiration", "Fotosentez ve solunum", 1.5, 1.0, "fotosentez, solunum, gündüz, gece, oksijen, karbondioksit, kompanzasyon noktası, kloroplast, mitokondri") {
    override val defs = listOf(numP("L", "I", "Işık şiddeti", 40.0, 0.0, 100.0, 5.0, "klx"))
    override fun motionPeriod(v: ParamValues): Double? = 3.0
    override fun label(v: ParamValues): List<String> { val g = gross(v["L"]); return listOf("6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂", if (abs(g - 2) < 0.3) "Fotosentez hızı solunum hızına eşit" else if (g > 2) "Fotosentez daha hızlı: oksijen verilir" else "Solunum daha hızlı: oksijen alınır") }
    override fun paint(p: Pen, v: ParamValues) {
        val g = gross(v["L"]); val l = v["L"] / 100; val t = tm(v) / 3; if (l > 0.02) { for (i in span(3)) { val y = 0.42 + 0.05 * i.toDouble(); p.vec(0.25, y, 0.25 + 0.12 + 0.12 * l, y + 0.05, "", Sc.ORANGE) } }
        val a = art(p); if (l > 0.02) { sunArt(a, 0.16, 0.36, 0.07) } else { a.ball(0.16, 0.36, 0.08, 0.08, 0.0, "#CFD8DC") }
        a.cord(listOf(0.36, 0.95, 0.45, 0.86, 0.52, 0.78), 0.012, 0.016, "#5C9E3F"); a.body(cat(listOf(0.42, 0.78, 0.47, 0.5, 0.68, 0.31, 0.98, 0.26, 1.3, 0.34, 1.29, 0.62, 1.12, 0.84, 0.82, 0.93, 0.56, 0.9), true, 8), "#74B34A", 0.07, 6, 1.5); val vn = "#B9DE93"; a.cord(listOf(0.46, 0.86, 0.75, 0.68, 1.27, 0.36), 0.009, 0.003, vn); for (i in span(6)) { val z = along(listOf(0.46, 0.86, 0.75, 0.68, 1.27, 0.36), 0.12 + 0.14 * i.toDouble()); a.line(listOf(z[0], z[1], z[0] + 0.03, z[1] - 0.1, z[0] + 0.1, z[1] - 0.18), vn, 0.9); a.line(listOf(z[0], z[1], z[0] + 0.1, z[1] + 0.02, z[0] + 0.17, z[1] + 0.08), vn, 0.9) }
        chloroArt(a, 0.72, 0.57, 0.17, 0.095, 0.0); mitoArt(a, 1.08, 0.59, 0.14, 0.078, 0.0); for (c in span(2)) { p.rrect(pick(c == 0, 0.61, 0.97), 0.685, 0.22, 0.055, 0.02).fill("#FFFFFF").noStroke().op(0.75) }; p.txt(0.72, 0.712, "kloroplast", 0.04); p.txt(1.08, 0.712, "mitokondri", 0.04)
        if (g > 0.05) { p.vec(0.88, 0.545, 0.96, 0.555, "", Sc.BLUE); p.txt(0.93, 0.49, "O₂", 0.042, Sc.BLUE) }; p.vec(0.97, 0.655, 0.89, 0.645, "", "#6D4C41"); p.txt(0.93, 0.7, "CO₂", 0.036, "#6D4C41")
        // yaprağın dışarıyla net alışverişi
        val net = (g - 2) / 8; val af = abs(net); if (af > 0.04) { val out = net > 0; val w = 1 + 3 * af; val e = 0.12 + 0.1 * af; val x1 = 1.24; val x2 = x1 + e; p.line(mix(x1, x2, pick(out, 0.0, 0.25)), pick(out, 0.42, 0.405), mix(x1, x2, pick(out, 0.75, 1.0)), pick(out, 0.375, 0.36)).stroke(Sc.BLUE).wd(w).tag("net"); p.head(pick(out, x2, x1), pick(out, 0.36, 0.42), pick(out, 1.0, -1.0), pick(out, -0.5, 0.5), Sc.BLUE); p.txt(1.42, 0.28, "O₂", 0.055, Sc.BLUE); p.line(mix(x1, x2, pick(out, 0.25, 0.0)), pick(out, 0.775, 0.76), mix(x1, x2, pick(out, 1.0, 0.75)), pick(out, 0.82, 0.805)).stroke("#6D4C41").wd(w).tag("net"); p.head(pick(out, x1, x2), pick(out, 0.76, 0.82), pick(out, -1.0, 1.0), pick(out, -0.5, 0.5), "#6D4C41"); p.txt(1.41, 0.9, "CO₂", 0.055, "#6D4C41")
            if (v.time != null) { for (i in span(3)) { val z = md(t + i.toDouble() / 3, 1.0); val q = pick(out, z, 1 - z); p.dot(mix(x1, x2, q), mix(0.42, 0.36, q), 0.012, Sc.BLUE).tag("flow"); p.dot(mix(x1, x2, 1 - q), mix(0.76, 0.82, 1 - q), 0.012, "#6D4C41").tag("flow") } } }
        else { p.txt(1.4, 0.6, "=", 0.1, Sc.RED) }
    }
}

/** Stoma: iki bekçi hücresi (iç çeperi kalın), kloroplastlar. [o] açıklık. */
private fun stomaArt(a: Art, x: Double, y: Double, r: Double, o: Double) { a.flat(ring(x, y, r * (0.12 + 0.6 * o), r * 0.78, 0.0, 30), "#24361B", 0.0); for (s in listOf(-1.0, 1.0)) { val g = r * (0.06 + 0.5 * o); val q = cat(listOf(x, y - r, x + s * (g * 0.8 + r * 0.05), y - r * 0.58, x + s * g, y, x + s * (g * 0.8 + r * 0.05), y + r * 0.58, x, y + r, x + s * (g + r * 0.4), y + r * 0.78, x + s * (g + r * 0.56), y, x + s * (g + r * 0.4), y - r * 0.78), true, 7); a.body(q, "#7FB653", r * 0.13, 5, 1.3); a.line(listOf(x, y - r * 0.93, x + s * (g * 0.8 + r * 0.06), y - r * 0.55, x + s * (g + r * 0.02), y, x + s * (g * 0.8 + r * 0.06), y + r * 0.55, x, y + r * 0.93), "#3F6B25", 2.2); for (i in span(6)) { val t = (i.toDouble() - 2.5) / 3.4; a.ball(x + s * (g * (1 - 0.3 * t * t) + r * 0.3), y + r * 0.8 * t, r * 0.062, r * 0.045, s * 40 * t, "#2F7A2B") }; a.ball(x + s * (g + r * 0.31), y, r * 0.09, r * 0.09, 0.0, "#A58BD6") } }
private fun note(p: Pen, x: Double, y: Double, s: String, ax: Double, ay: Double) { val t = p.tw(s, 0.04); val side = ax > x + t || ax < x; val lx = pick(ax > x + t, x + t + 0.012, pick(ax < x, x - 0.012, x + t / 2)); p.line(lx, y + pick(side, 0.0, pick(ay > y, 0.03, -0.03)), ax, ay).stroke("#455A64").wd(0.8); p.dot(ax, ay, 0.007, "#455A64"); p.txtL(x, y, s, 0.04) }
private fun stomaCells(p: Pen, x: Double, y: Double, r: Double, o: Double) { for (s in listOf(-1.0, 1.0)) { val g = r * (0.1 + 0.55 * o); p.smooth(listOf(x, y - r, x + s * (g * 0.8 + r * 0.05), y - r * 0.55, x + s * g, y, x + s * (g * 0.8 + r * 0.05), y + r * 0.55, x, y + r, x + s * (g + r * 0.42), y + r * 0.7, x + s * (g + r * 0.5), y, x + s * (g + r * 0.42), y - r * 0.7), true).fill("#9CCC65").wd(1.3).tag("guard"); for (i in span(3)) { p.oval(x + s * (g + r * 0.25), y - r * 0.4 + r * 0.4 * i.toDouble(), r * 0.08, r * 0.05).fill("#33691E").noStroke() } } }
internal object LeafModel : SciModel("sci.bio.leaf", "Yaprağın yapısı ve stoma", 1.6, 1.0, "yaprak kesiti, stoma, epidermis, palizat, sünger parankiması, kütikula, terleme, bekçi hücresi") {
    override val defs = listOf(optP("kind", "Görünüm", listOf("lf_section", "lf_stoma")), numP("o", "%", "Stomanın açıklığı", 80.0, 0.0, 100.0, 10.0), togP("hide", "Etiketler", "hide_labels"))
    override fun motionPeriod(v: ParamValues): Double? = 5.0
    override fun paint(p: Pen, v: ParamValues) {
        val o = if (v.time == null) v["o"] / 100 else (1 - cos(2 * PI * tm(v) / 5)) / 2; val lab = v.text("hide") == ""; val a = art(p)
        if (v.text("kind") == "lf_stoma") {
            // yaprak yüzeyi: yapboz gibi kenetlenen epidermis hücreleri
            a.flat(listOf(0.0, 0.0, 1.31, 0.0, 1.31, 1.0, 0.0, 1.0), "#5E8F3E", 0.0); for (i in span(5)) { for (j in span(4)) { val cx = 0.13 + 0.262 * i.toDouble() + 0.02 * sin(j.toDouble() * 2.4); val cy = 0.125 + 0.25 * j.toDouble(); val q = ArrayList<Double>(); for (z in span(20)) { val t = 2 * PI * z.toDouble() / 20; val w = 1 + 0.1 * sin(5 * t + i.toDouble() + 2 * j.toDouble()); q.add(sc(cx + 0.128 * w * pw(abs(cos(t)), 0.62) * pick(cos(t) < 0, -1.0, 1.0), 0.0, 1.31)); q.add(sc(cy + 0.121 * w * pw(abs(sin(t)), 0.62) * pick(sin(t) < 0, -1.0, 1.0), 0.0, 1.0)) }; a.body(cat(q, true, 3), "#A9D27F", 0.03, 3, 0.9) } }
            a.flat(ring(0.665, 0.51, 0.3, 0.315, 0.0, 40), "#8DBD62", 1.0); stomaArt(a, 0.665, 0.51, 0.27, o); stomaArt(a, 0.17, 0.83, 0.1, o); stomaArt(a, 1.16, 0.17, 0.1, o)
            if (o > 0.15) { p.vec(0.665, 0.16, 0.665, 0.44, "", "#6D4C41"); p.txt(0.665, 0.11, "CO₂", 0.05, "#4E342E"); p.vec(0.665, 0.58, 0.665, 0.86, "", Sc.BLUE); p.txt(0.665, 0.91, "H₂O, O₂", 0.05, "#0D47A1") }
            if (lab) { note(p, 1.34, 0.4, "bekçi hücresi", 0.665 + 0.27 * (0.35 + 0.5 * o), 0.45); note(p, 1.34, 0.55, "stoma açıklığı", 0.67, 0.52); note(p, 1.34, 0.72, "epidermis", 1.2, 0.8) }; p.txt(1.46, 0.12, sel(o > 0.5, "turgor yüksek", "turgor düşük"), 0.036, Sc.RED); return
        }
        val w = 1.18; val n = 11; a.flat(listOf(0.0, 0.06, w, 0.06, w, 0.93, 0.0, 0.93), "#EDF6DF", 0.0); a.body(listOf(0.0, 0.045, w * 0.3, 0.041, w * 0.7, 0.047, w, 0.043, w, 0.075, w * 0.5, 0.078, 0.0, 0.076), "#F2D86B", 0.01, 3, 0.9)
        fun cellBox(x0: Double, y0: Double, x1: Double, y1: Double, r: Double): List<Double> { val l = ArrayList<Double>(); val c = listOf(x1 - r, y0 + r, -90.0, x1 - r, y1 - r, 0.0, x0 + r, y1 - r, 90.0, x0 + r, y0 + r, 180.0); for (i in span(4)) { for (j in span(4)) { val t = rd(c[3 * i + 2] + 30 * j.toDouble()); l.add(c[3 * i] + r * cos(t)); l.add(c[3 * i + 1] + r * sin(t)) } }; return l }
        for (i in span(n)) { val x = w * i.toDouble() / n.toDouble(); a.body(cellBox(x + 0.002, 0.078, x + w / n.toDouble() - 0.002, 0.162, 0.02), "#D8EBC0", 0.018, 3, 0.9) }
        for (i in span(15)) { val x = w * i.toDouble() / 15; val c = x + w / 30; val y1 = 0.425 + 0.018 * sin(i.toDouble() * 2.1); a.body(cellBox(x + 0.003, 0.167, x + w / 15 - 0.003, y1, 0.03), "#A6D178", 0.02, 3, 0.9); for (j in span(6)) { val y = 0.2 + 0.037 * j.toDouble(); for (s in listOf(-1.0, 1.0)) { a.ball(c + s * 0.0205, y + 0.012 * (i % 2).toDouble(), 0.0085, 0.014, 0.0, "#2F8A34") } }; a.ball(c, 0.385 + 0.018 * sin(i.toDouble() * 2.1), 0.01, 0.01, 0.0, "#8F74CE") }
        // sünger dokusu ve iletim demeti
        val sp = listOf(0.085, 0.5, 0.21, 0.47, 0.34, 0.51, 0.88, 0.49, 1.0, 0.47, 1.1, 0.52, 0.085, 0.6, 0.17, 0.59, 0.3, 0.64, 0.42, 0.72, 0.9, 0.61, 1.02, 0.6, 1.13, 0.65, 0.09, 0.74, 0.22, 0.72, 0.33, 0.78, 0.81, 0.72, 0.94, 0.73, 1.07, 0.77, 0.14, 0.82, 0.49, 0.8, 0.86, 0.81)
        for (i in span(22)) { val x = sp[2 * i]; val y = sp[2 * i + 1]; val q = ArrayList<Double>(); for (z in span(9)) { val t = 2 * PI * z.toDouble() / 9; val r = 0.85 + 0.3 * noise(i * 9 + z, 19.0); q.add(x + 0.066 * r * cos(t)); q.add(y + 0.05 * r * sin(t)) }; a.body(cat(q, true, 4), "#B9DD92", 0.022, 3, 0.9); for (z in span(5)) { val t = 2 * PI * z.toDouble() / 5 + i.toDouble(); a.ball(x + 0.04 * cos(t), y + 0.028 * sin(t), 0.0105, 0.0075, dg(t) + 90, "#2F8A34") } }
        a.body(ring(0.6, 0.575, 0.145, 0.125, 0.0, 34), "#DCE99A", 0.025, 3, 1.1); for (i in span(9)) { val x = 0.505 + 0.047 * (i % 5).toDouble() + pick(i > 4, 0.024, 0.0); val y = pick(i > 4, 0.557, 0.515); a.hollow(ring(x, y, 0.0205, 0.0205, 0.0, 16), "#E06A5F", 0.01, 2, 1.0) }; for (i in span(11)) { val x = 0.515 + 0.033 * (i % 6).toDouble() + pick(i > 5, 0.016, 0.0); val y = pick(i > 5, 0.655, 0.622); a.body(ring(x, y, 0.0145, 0.013, 0.0, 14), "#6FA8E0", 0.006, 2, 0.8) }
        val gx = 0.62; for (i in span(n)) { val x = w * i.toDouble() / n.toDouble(); if (abs(x + w / 22 - gx) > 0.1) { a.body(cellBox(x + 0.002, 0.853, x + w / n.toDouble() - 0.002, 0.925, 0.018), "#D8EBC0", 0.016, 3, 0.9) } }; val g = 0.01 + 0.03 * o; for (s in listOf(-1.0, 1.0)) { a.body(ring(gx + s * (g + 0.036), 0.888, 0.036, 0.042, 0.0, 22), "#7FB653", 0.018, 4, 1.1); a.ball(gx + s * (g + 0.044), 0.888, 0.01, 0.01, 0.0, "#2F8A34"); a.body(cellBox(min(gx + s * (g + 0.074), gx + s * 0.155), 0.856, max(gx + s * (g + 0.074), gx + s * 0.155), 0.922, 0.012), "#D8EBC0", 0.012, 2, 0.8) }
        if (o > 0.15) { p.vec(gx - 0.012, 0.995, gx - 0.012, 0.79, "", "#6D4C41"); p.vec(gx + 0.014, 0.79, gx + 0.014, 0.995, "", Sc.BLUE); p.txt(gx - 0.14, 0.965, "CO₂", 0.04, "#6D4C41"); p.txt(gx + 0.17, 0.965, "H₂O, O₂", 0.04, Sc.BLUE) }
        if (lab) { note(p, 1.24, 0.05, "kütikula", 1.15, 0.062); note(p, 1.24, 0.13, "üst epidermis", 1.12, 0.12); note(p, 1.24, 0.29, "palizat doku", 1.12, 0.3); note(p, 1.24, 0.45, "ksilem", 0.7, 0.52); note(p, 1.24, 0.57, "floem", 0.69, 0.635); note(p, 1.24, 0.68, "sünger doku", 1.09, 0.76); note(p, 1.24, 0.79, "alt epidermis", 1.12, 0.89); note(p, 1.24, 0.91, "stoma", gx + g + 0.05, 0.9) }
    }
}

/** İletim demeti: içte ksilem (kırmızı, kalın çeperli), dışta floem (mavi); [t] merkezden dışa açı. */
private fun bundle(p: Pen, x: Double, y: Double, r: Double, t: Double) { val a = art(p); val c = cos(t); val s = sin(t); a.body(ring(x, y, r * 1.22, r * 0.82, dg(t), 26), "#C9DDA0", r * 0.2, 3, 0.9); a.flat(ring(x + c * r * 0.62, y + s * r * 0.62, r * 0.42, r * 0.66, dg(t), 20), "#BFD9F2", 0.5); for (i in span(9)) { val u = r * (0.45 + 0.17 * (i / 3).toDouble()); val w = r * 0.36 * ((i % 3).toDouble() - 1); a.body(ring(x + c * u - s * w, y + s * u + c * w, r * 0.13, r * 0.13, 0.0, 10), "#6FA8E0", r * 0.05, 2, 0.6) }; for (i in span(5)) { val u = r * listOf(-0.3, -0.3, -0.62, -0.62, -0.9)[i]; val w = r * listOf(-0.32, 0.32, -0.2, 0.2, 0.0)[i]; val q = r * listOf(0.26, 0.26, 0.19, 0.19, 0.13)[i]; a.hollow(ring(x + c * u - s * w, y + s * u + c * w, q, q, 0.0, 14), "#E06A5F", q * 0.5, 2, 0.9) } }
internal object TransportModel : SciModel("sci.bio.plant_transport", "Bitkide taşıma (kök, gövde)", 1.5, 1.0, "ksilem, floem, odun boruları, soymuk boruları, kök kesiti, gövde kesiti, terleme, iletim demeti") {
    override val defs = listOf(optP("kind", "Görünüm", listOf("tr_flow", "tr_dicot", "tr_monocot", "tr_root")))
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "tr_flow") 4.0 else null
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val cx = 0.5; val cy = 0.5; val a = art(p)
        if (k == "tr_flow") {
            for (i in span(5)) { val y = 0.14 * i.toDouble(); a.flat(listOf(0.0, y, 1.5, y, 1.5, y + 0.1405, 0.0, y + 0.1405), mixC("#A9D8F3", "#F0F9FD", i.toDouble() / 4), 0.0) }; a.flat(listOf(0.0, 0.7, 1.5, 0.7, 1.5, 1.0, 0.0, 1.0), "#A67C4F", 0.0); a.flat(ground(listOf(0.0, 0.78, 0.5, 0.8, 1.0, 0.77, 1.5, 0.79), 0.0, 1.5, 1.0), "#8C6540", 0.0); for (i in span(46)) { a.ball(1.49 * noise(i, 23.0), 0.74 + 0.25 * noise(i, 24.0), 0.004 + 0.008 * noise(i, 25.0), 0.003 + 0.006 * noise(i, 26.0), 0.0, "#B98F63") }; a.flat(listOf(0.0, 0.685, 0.75, 0.69, 1.5, 0.685, 1.5, 0.712, 0.0, 0.712), "#5C9E3F", 0.0)
            val x = 0.725; for (s in listOf(-1.0, 1.0)) { a.tube(listOf(x + s * 0.03, 0.7, x + s * 0.1, 0.78, x + s * 0.22, 0.83, x + s * 0.4, 0.87), 0.026, 0.006, "#D9B98C", true); a.tube(listOf(x + s * 0.02, 0.74, x + s * 0.07, 0.86, x + s * 0.17, 0.95), 0.02, 0.005, "#D9B98C", true); for (i in span(12)) { val z = along(listOf(x + s * 0.1, 0.78, x + s * 0.22, 0.83, x + s * 0.4, 0.87), 0.2 + 0.07 * i.toDouble()); a.line(listOf(z[0], z[1], z[0] + s * 0.006, z[1] + 0.03), "#D9B98C", 0.9); a.line(listOf(z[0], z[1], z[0] + s * 0.012, z[1] - 0.026), "#D9B98C", 0.9) } }; a.tube(listOf(x, 0.7, x + 0.005, 0.85, x - 0.005, 0.98), 0.034, 0.006, "#D9B98C", true)
            leafArt(a, x - 0.07, 0.42, 0.5, 0.1, -154.0, "#5FAE46"); leafArt(a, x + 0.07, 0.42, 0.5, 0.1, -26.0, "#5FAE46"); leafArt(a, x, 0.21, 0.2, 0.045, -122.0, "#7DC45C"); leafArt(a, x, 0.21, 0.2, 0.045, -58.0, "#7DC45C"); a.tube(listOf(x, 0.73, x, 0.45, x, 0.19), 0.088, 0.078, "#8CC46A", false); a.flat(listOf(x - 0.068, 0.73, x - 0.06, 0.2, x + 0.06, 0.2, x + 0.068, 0.73), "#DDEFC4", 0.9)
            a.tube(listOf(x - 0.035, 0.73, x - 0.033, 0.45, x - 0.031, 0.2), 0.026, 0.024, "#E0695E", false); a.tube(listOf(x + 0.035, 0.73, x + 0.033, 0.45, x + 0.031, 0.2), 0.026, 0.024, "#5A96DB", false); for (i in span(12)) { val y = 0.24 + 0.041 * i.toDouble(); a.line(listOf(x - 0.057, y, x - 0.034, y + 0.008, x - 0.011, y), "#A83B32", 0.9); if (i % 3 == 1) { a.line(listOf(x + 0.011, y, x + 0.057, y), "#2C5E9E", 1.4) } }
            p.vec(x - 0.034, 0.66, x - 0.034, 0.26, "", "#FFFFFF"); p.vec(x + 0.034, 0.26, x + 0.034, 0.66, "", "#FFFFFF"); p.vec(0.36, 0.95, 0.5, 0.89, "", "#BBDEFB"); p.vec(0.28, 0.2, 0.2, 0.08, "", "#1565C0"); note(p, 1.05, 0.5, "ksilem: su ve mineral", x - 0.02, 0.55); note(p, 1.05, 0.6, "floem: besin", x + 0.045, 0.6); p.txt(0.2, 0.93, "su ve mineral", 0.04, "#FFFFFF"); p.txt(0.3, 0.05, "terleme", 0.045, "#1565C0"); sunArt(a, 1.38, 0.1, 0.055); p.txt(1.15, 0.12, "fotosentez", 0.042, "#1B5E20")
            if (v.time != null) { for (i in span(7)) { val z = md(tm(v) / 4 + i.toDouble() / 7, 1.0); a.ball(x - 0.034, mix(0.71, 0.21, z), 0.0115, 0.0115, 0.0, "#4FC3F7"); a.ball(x + 0.034, mix(0.21, 0.71, z), 0.0115, 0.0115, 0.0, "#FFD54F") } }; return
        }
        // enine kesit: hücre hücre doku
        val root = k == "tr_root"; a.body(ring(cx, cy, 0.445, 0.445, 0.0, 72), sel(root, "#D9B98C", "#7FB653"), 0.02, 3, 1.6); a.flat(ring(cx, cy, 0.425, 0.425, 0.0, 64), sel(root, "#FBF3E2", "#EEF6DF"), 0.8)
        for (i in span(56)) { val t = 2 * PI * i.toDouble() / 56; a.body(ring(cx + 0.41 * cos(t), cy + 0.41 * sin(t), 0.0165, 0.0215, dg(t) + 90, 10), sel(root, "#EBD3A8", "#A9D27F"), 0.008, 2, 0.7) }; val rows = if (root) 6 else 11; for (j in span(rows)) { val r = 0.375 - 0.034 * j.toDouble(); val m = (2 * PI * r / 0.037).toInt(); if (r > 0.02) { for (i in span(m)) { val t = 2 * PI * (i.toDouble() + 0.5 * (j % 2).toDouble()) / m.toDouble(); a.flat(ring(cx + r * cos(t), cy + r * sin(t), 0.0165, 0.0165, 0.0, 9), sel(root, "#FFF9EC", sel(j < 2, "#CDE6AE", "#F3F9E6")), 0.7) } } }
        if (k == "tr_dicot") { a.flat(ring(cx, cy, 0.0, 0.0, 0.0, 8), "#FFFFFF", 0.0); val cam = ring(cx, cy, 0.285, 0.285, 0.0, 60); p.poly(cam, true).stroke("#8D6E63").wd(1.8).tag("cambium"); for (i in span(8)) { val t = 2 * PI * i.toDouble() / 8; bundle(p, cx + 0.28 * cos(t), cy + 0.28 * sin(t), 0.075, t) }; note(p, 1.0, 0.2, "epidermis", 0.84, 0.235); note(p, 1.0, 0.35, "floem", cx + 0.33, cy); note(p, 1.0, 0.5, "ksilem", cx + 0.245, cy + 0.01); note(p, 1.0, 0.65, "kambiyum", cx + 0.285 * cos(0.4), cy + 0.285 * sin(0.4)); note(p, 1.0, 0.8, "öz", cx + 0.05, cy + 0.08) }
        else if (k == "tr_monocot") { for (i in span(28)) { val r = 0.37 * sqrt((i.toDouble() + 0.6) / 28); val t = i.toDouble() * 2.39996; bundle(p, cx + r * cos(t), cy + r * sin(t), 0.035, t) }; note(p, 1.0, 0.25, "epidermis", 0.86, 0.27); note(p, 1.0, 0.45, "dağınık iletim demetleri", 0.8, 0.5); note(p, 1.0, 0.65, "parankima", 0.86, 0.66) }
        else {
            for (i in span(22)) { val t = 2 * PI * i.toDouble() / 22; a.tube(listOf(cx + 0.425 * cos(t), cy + 0.425 * sin(t), cx + 0.47 * cos(t + 0.02), cy + 0.47 * sin(t + 0.02), cx + 0.495 * cos(t), cy + 0.495 * sin(t)), 0.0085, 0.0055, "#EBD3A8", true) }; for (i in span(26)) { val t = 2 * PI * i.toDouble() / 26; a.body(ring(cx + 0.185 * cos(t), cy + 0.185 * sin(t), 0.0155, 0.0215, dg(t) + 90, 12), "#C98B4B", 0.007, 2, 0.9) }; a.flat(ring(cx, cy, 0.168, 0.168, 0.0, 40), "#F3E3BF", 0.7)
            for (i in span(4)) { val t = PI / 2 * i.toDouble(); for (j in span(4)) { val r = 0.035 + 0.036 * j.toDouble(); a.hollow(ring(cx + r * cos(t), cy + r * sin(t), 0.0235 - 0.0035 * j.toDouble(), 0.0235 - 0.0035 * j.toDouble(), 0.0, 16), "#E06A5F", 0.011, 2, 1.1) }; for (j in span(7)) { val z = t + PI / 4 + 0.16 * ((j % 4).toDouble() - 1.5); val r = pick(j < 4, 0.125, 0.098); a.body(ring(cx + r * cos(z), cy + r * sin(z), 0.0115, 0.0115, 0.0, 12), "#6FA8E0", 0.005, 2, 0.8) } }; a.hollow(ring(cx, cy, 0.026, 0.026, 0.0, 18), "#E06A5F", 0.012, 2, 1.1)
            note(p, 1.0, 0.2, "emici tüy", cx + 0.48 * cos(-0.7), cy + 0.48 * sin(-0.7)); note(p, 1.0, 0.35, "korteks", 0.8, 0.4); note(p, 1.0, 0.5, "ksilem", 0.62, 0.5); note(p, 1.0, 0.65, "floem", 0.59, 0.59); note(p, 1.0, 0.8, "endodermis", cx + 0.185 * cos(0.9), cy + 0.185 * sin(0.9))
        }
    }
}

internal object GerminationModel : SciModel("sci.bio.germination", "Tohum ve çimlenme", 1.5, 1.0, "tohum, çimlenme, embriyo, çenek, radikula, fasulye, mısır, su, oksijen, sıcaklık") {
    override val defs = listOf(optP("kind", "Görünüm", listOf("sd_grow", "sd_bean", "sd_corn")), numP("q", "%", "Gelişme", 100.0, 0.0, 100.0, 5.0), optP("env", "Ortam", listOf("env_ok", "env_dry", "env_no_o2", "env_cold", "env_dark")))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "kind" || v.text("kind") == "sd_grow"
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "sd_grow") 8.0 else null
    override fun notes(v: ParamValues): List<String> { val e = v.text("env"); return if (v.text("kind") == "sd_grow" && (e == "env_dry" || e == "env_no_o2" || e == "env_cold")) listOf("NO_GERMINATION") else emptyList() }
    private fun bean(p: Pen, x: Double, y: Double, r: Double) { art(p).blob(listOf(x - r, y, x - r * 0.7, y - r * 0.62, x, y - r * 0.72, x + r * 0.75, y - r * 0.6, x + r, y, x + r * 0.7, y + r * 0.55, x + r * 0.15, y + r * 0.42, x - r * 0.3, y + r * 0.45, x - r * 0.75, y + r * 0.5), "#B9743F", r * 0.35); art(p).ball(x + r * 0.05, y + r * 0.36, r * 0.12, r * 0.05, 0.0, "#F3E3C4") }
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind")
        val a = art(p); if (k == "sd_bean") { a.blob(listOf(0.1, 0.5, 0.22, 0.2, 0.55, 0.12, 0.88, 0.22, 0.98, 0.5, 0.85, 0.8, 0.6, 0.72, 0.4, 0.74, 0.2, 0.82), "#A1562F", 0.03); a.blob(listOf(0.15, 0.5, 0.26, 0.25, 0.55, 0.17, 0.84, 0.27, 0.93, 0.5, 0.82, 0.73, 0.6, 0.66, 0.4, 0.68, 0.23, 0.75), "#F6E3B4", 0.13); for (i in span(5)) { a.line(listOf(0.62 + 0.05 * i.toDouble(), 0.26 + 0.02 * i.toDouble(), 0.66 + 0.05 * i.toDouble(), 0.44, 0.64 + 0.04 * i.toDouble(), 0.6), "#E3C684", 0.8) }
            a.tube(listOf(0.475, 0.45, 0.46, 0.52, 0.5, 0.6, 0.57, 0.655), 0.045, 0.016, "#EFE6A6", true); leafArt(a, 0.49, 0.47, 0.26, 0.065, -128.0, "#8CC152"); leafArt(a, 0.49, 0.47, 0.22, 0.05, -100.0, "#A5D66B"); note(p, 1.05, 0.22, "tohum kabuğu", 0.955, 0.4); note(p, 1.05, 0.42, "çenek (besin deposu)", 0.75, 0.42); note(p, 1.05, 0.58, "embriyonik gövde", 0.42, 0.37); note(p, 1.05, 0.74, "embriyonik kök", 0.53, 0.6); return }
        if (k == "sd_corn") { a.blob(listOf(0.5, 0.08, 0.78, 0.2, 0.84, 0.5, 0.68, 0.82, 0.5, 0.95, 0.32, 0.82, 0.16, 0.5, 0.22, 0.2), "#E8A31F", 0.03); a.blob(listOf(0.5, 0.14, 0.73, 0.24, 0.78, 0.5, 0.64, 0.76, 0.5, 0.86, 0.36, 0.76, 0.22, 0.5, 0.27, 0.24), "#F8DF8E", 0.1); for (i in span(60)) { val t = 2 * PI * noise(i, 27.0); val r = sqrt(noise(i, 28.0)); val x = 0.5 + 0.23 * r * cos(t); val y = 0.4 + 0.22 * r * sin(t); if (y < 0.42 || abs(x - 0.5) > 0.14) { a.ball(x, y, 0.0085, 0.0085, 0.0, "#FBEFC2") } }
            a.blob(listOf(0.5, 0.4, 0.6, 0.55, 0.6, 0.75, 0.5, 0.88, 0.4, 0.75, 0.4, 0.55), "#DCE59A", 0.04); leafArt(a, 0.5, 0.65, 0.19, 0.036, -90.0, "#8CC152"); a.tube(listOf(0.5, 0.65, 0.5, 0.74, 0.5, 0.82), 0.03, 0.022, "#D3B58C", true); note(p, 1.0, 0.18, "tohum kabuğu", 0.755, 0.2); note(p, 1.0, 0.33, "besin doku (endosperm)", 0.66, 0.35); note(p, 1.0, 0.5, "embriyonik gövde", 0.51, 0.54); note(p, 1.0, 0.65, "tek çenek", 0.58, 0.65); note(p, 1.0, 0.8, "embriyonik kök", 0.51, 0.75); return }
        val e = v.text("env"); val stop = e == "env_dry" || e == "env_no_o2" || e == "env_cold"; val q = min(if (v.time == null) v["q"] / 100 else md(tm(v), 8.0) / 7, if (stop) 0.08 else 1.0); val dark = e == "env_dark"; val gy = 0.6; val x = 0.75; for (i in span(5)) { val y = gy * i.toDouble() / 5; a.flat(listOf(0.0, y, 1.5, y, 1.5, y + gy / 5 + 0.0005, 0.0, y + gy / 5 + 0.0005), if (dark) mixC("#5B6670", "#8A959E", i.toDouble() / 4) else mixC("#A9D8F3", "#F0F9FD", i.toDouble() / 4), 0.0) }; a.flat(listOf(0.0, gy, 1.5, gy, 1.5, 1.0, 0.0, 1.0), sel(e == "env_dry", "#C9A877", "#7A5232"), 0.0); a.flat(ground(listOf(0.0, gy + 0.1, 0.5, gy + 0.12, 1.0, gy + 0.09, 1.5, gy + 0.11), 0.0, 1.5, 1.0), sel(e == "env_dry", "#B9925E", "#694427"), 0.0); for (i in span(60)) { a.ball(1.49 * noise(i, 33.0), gy + 0.02 + 0.37 * noise(i, 34.0), 0.004 + 0.009 * noise(i, 35.0), 0.003 + 0.007 * noise(i, 36.0), 0.0, sel(e == "env_dry", "#D9BE93", "#94693F")) }; if (!dark && !stop) { sunArt(a, 1.36, 0.13, 0.055) }
        val root = sc((q - 0.1) / 0.5, 0.0, 1.0); val shoot = sc((q - 0.3) / 0.7, 0.0, 1.0); val leaf = sc((q - 0.7) / 0.3, 0.0, 1.0); val sy = gy + 0.12; val up = 0.44 * shoot; val c = sel(dark, "#E9E3A6", "#7DB955")
        if (root > 0.02) { val r = listOf(x, sy + 0.02, x + 0.015, sy + 0.03 + 0.1 * root, x - 0.005, sy + 0.03 + 0.22 * root); for (i in span(5)) { val z = 0.25 + 0.14 * i.toDouble(); if (root > z + 0.1) { for (s in listOf(-1.0, 1.0)) { val l = 0.17 * (root - z); a.tube(listOf(x, sy + 0.03 + 0.2 * z, x + s * l * 0.6, sy + 0.045 + 0.21 * z, x + s * l, sy + 0.07 + 0.23 * z), 0.0062, 0.002, "#F0E2C4", true) } } }; a.tube(r, 0.0155, 0.004, "#F0E2C4", true) }
        if (shoot > 0.02) { val hook = pick(shoot < 0.35, 1.0, 0.0); a.tube(listOf(x, sy, x + 0.012, sy - up * 0.5, x + 0.03 * hook, sy - up, x + 0.0, sy - up + 0.02 * hook), 0.017, 0.013, c, true) }
        if (shoot < 0.35) { bean(p, x, sy, 0.085) } else { val y = sy - up * 0.8; for (s in listOf(-1.0, 1.0)) { a.body(cat(put(listOf(0.0, 0.0, s * 0.05, -0.035, s * 0.11, -0.03, s * 0.13, 0.0, s * 0.09, 0.025, s * 0.03, 0.02), x, y, 1.0, 0.0), true, 5), "#C9B25A", 0.025, 4, 1.0) } }
        if (leaf > 0.05) { val z = pick(dark, 0.4, 1.0); leafArt(a, x, sy - up, 0.27 * leaf * z, 0.075 * leaf * z, -150.0, sel(dark, "#EFEBAE", "#5FAE46")); leafArt(a, x, sy - up, 0.27 * leaf * z, 0.075 * leaf * z, -30.0, sel(dark, "#EFEBAE", "#5FAE46")); leafArt(a, x, sy - up, 0.13 * leaf * z, 0.035 * leaf * z, -100.0, sel(dark, "#F4F1C4", "#8CC97A")) }
        p.txtL(0.02, 0.07, if (stop) "" else if (q < 0.1) "Su alıp şişer" else if (q < 0.3) "Kök çıkar" else if (q < 0.7 || dark) "Gövde uzar" else "Yapraklar açılır: fotosentez başlar", 0.045); if (dark && leaf > 0.05) { p.txt(1.2, 0.14, "ışıksızda klorofil oluşmaz", 0.036, Sc.RED) }
    }
}

internal object PollinationModel : SciModel("sci.bio.pollination", "Tozlaşma ve döllenme", 1.3, 1.0, "tozlaşma, döllenme, polen, polen tüpü, dişicik tepesi, yumurta, endosperm, çift döllenme") {
    override val defs = listOf(numP("q", "%", "Gelişme", 60.0, 0.0, 100.0, 5.0))
    override fun motionPeriod(v: ParamValues): Double? = 7.0
    override fun label(v: ParamValues): List<String> { val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 7.0) / 6, 1.0); return listOf(if (q < 0.2) "Tozlaşma: polen dişicik tepesine konar" else if (q < 0.85) "Polen tüpü yumurtalığa uzar" else "Çift döllenme") }
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 7.0) / 6, 1.0); val x = 0.5; val a = art(p)
        a.blob(listOf(0.44, 0.6, 0.31, 0.7, 0.28, 0.84, 0.4, 0.96, 0.6, 0.96, 0.72, 0.84, 0.69, 0.7, 0.56, 0.6), "#7DB548", 0.05); a.cave(listOf(0.5, 0.66, 0.38, 0.71, 0.33, 0.82, 0.41, 0.92, 0.59, 0.92, 0.67, 0.82, 0.62, 0.71), "#D9EDAE", 0.03); a.tube(listOf(x, 0.64, x, 0.42, x, 0.25), 0.052, 0.044, "#A7CF6B", false); a.flat(listOf(x - 0.02, 0.69, x - 0.018, 0.25, x + 0.018, 0.25, x + 0.02, 0.69), "#E4F1C4", 0.0); a.body(cat(listOf(0.37, 0.235, 0.42, 0.205, 0.5, 0.215, 0.58, 0.205, 0.63, 0.235, 0.58, 0.27, 0.5, 0.275, 0.42, 0.27), true, 6), "#C8DE6E", 0.025, 4, 1.2); for (i in span(13)) { a.ball(0.39 + 0.018 * i.toDouble(), 0.212 + 0.004 * (i % 2).toDouble(), 0.008, 0.01, 0.0, "#DCEB8E") }
        // tohum taslağı ve embriyo kesesi
        a.tube(listOf(x + 0.1, 0.9, x + 0.12, 0.86, x + 0.09, 0.82), 0.012, 0.012, "#A7CF6B", true); a.blob(listOf(x, 0.715, x + 0.075, 0.74, x + 0.115, 0.81, x + 0.08, 0.89, x, 0.91, x - 0.08, 0.89, x - 0.115, 0.81, x - 0.075, 0.74), "#F2E3A0", 0.03); a.blob(listOf(x, 0.735, x + 0.055, 0.765, x + 0.08, 0.82, x + 0.05, 0.875, x, 0.885, x - 0.05, 0.875, x - 0.08, 0.82, x - 0.055, 0.765), "#FFF9DE", 0.03); for (s in listOf(-1.0, 1.0)) { a.ball(x + s * 0.026, 0.768, 0.011, 0.014, 0.0, "#F6B7C6"); a.ball(x + s * 0.015, 0.82, 0.0145, 0.0145, 0.0, "#B57BD0") }; for (i in span(3)) { a.ball(x - 0.022 + 0.022 * i.toDouble(), 0.87, 0.0095, 0.0095, 0.0, "#CFE0A0") }; a.ball(x, 0.764, 0.0175, 0.0195, 0.0, "#EE7FA6")
        val land = min(q / 0.15, 1.0); val px = mix(0.95, 0.47, land); val py = mix(0.1, 0.178, land); val t = sc((q - 0.2) / 0.65, 0.0, 1.0)
        if (t > 0) { val e = mix(0.21, 0.742, t); a.tube(listOf(px, 0.2, 0.488, mix(0.21, e, 0.5), x, e), 0.0125, 0.0125, "#F5B83D", true); if (q < 0.85) { a.ball(mix(px, x, t), max(e - 0.022, 0.19), 0.008, 0.0095, 0.0, "#8E44AD"); for (i in span(2)) { a.ball(mix(px, x, t), max(e - 0.05 - 0.03 * i.toDouble(), 0.19), 0.0095, 0.0115, 0.0, "#3A6FC4") } } }
        for (i in span(12)) { val an = PI / 6 * i.toDouble() + 3 * (1 - land); a.flat(listOf(px + 0.036 * cos(an - 0.16), py + 0.036 * sin(an - 0.16), px + 0.036 * cos(an + 0.16), py + 0.036 * sin(an + 0.16), px + 0.052 * cos(an), py + 0.052 * sin(an)), "#D9930F", 0.5) }; a.ball(px, py, 0.039, 0.039, 0.0, "#F5B021"); a.ball(0.585, 0.19, 0.026, 0.026, 0.0, "#F5B021")
        if (q >= 0.85) { a.ball(x, 0.764, 0.0095, 0.011, 0.0, "#3A6FC4"); a.ball(x, 0.82, 0.0095, 0.011, 0.0, "#3A6FC4") }
        note(p, 0.86, 0.24, "dişicik tepesi", 0.61, 0.24); note(p, 0.86, 0.42, "dişicik borusu", 0.54, 0.42); note(p, 0.86, 0.7, "yumurta hücresi", 0.515, 0.76); note(p, 0.86, 0.8, "polar çekirdekler", 0.525, 0.82); note(p, 0.86, 0.9, "yumurtalık", 0.67, 0.88); note(p, 0.03, 0.42, "polen tüpü", 0.485, 0.42)
        if (q >= 0.85) { p.txtL(0.02, 0.74, "zigot", 0.042, Sc.RED); p.txtL(0.02, 0.81, "endosperm", 0.042, Sc.RED) }
    }
}

internal object AntibodyModel : SciModel("sci.bio.antibody", "Antikor ve antijen", 1.4, 1.1, "antikor, antijen, bağışıklık, bağlanma, özgüllük, B lenfosit, nötrleştirme") {
    override val defs = listOf(optP("kind", "Görünüm", listOf("ab_bind", "ab_structure")), optP("ag", "Antijen", listOf("ag_match", "ag_other")), numP("q", "%", "Yaklaşma", 100.0, 0.0, 100.0, 10.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "kind" || v.text("kind") == "ab_bind"
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "ab_bind") 4.0 else null
    override fun label(v: ParamValues): List<String> = if (v.text("kind") == "ab_structure") emptyList() else listOf(sel(v.text("ag") == "ag_match", "Antikor yalnız kendi antijenine bağlanır", "Biçimi uymayan antijene bağlanamaz"))
    override fun paint(p: Pen, v: ParamValues) {
        val a = art(p)
        if (v.text("kind") == "ab_structure") {
            // on iki küresel bölge: ağır zincirler mavi, hafif zincirler yeşil, değişken uçlar sarı
            val x = 0.45; for (s in listOf(-1.0, 1.0)) { a.cord(listOf(x + s * 0.045, 0.87, x + s * 0.042, 0.6, x + s * 0.05, 0.5, x + s * 0.13, 0.4, x + s * 0.225, 0.27), 0.012, 0.012, "#3E57A8"); a.cord(listOf(x + s * 0.21, 0.455, x + s * 0.305, 0.325), 0.011, 0.011, "#2E8B7A"); a.ball(x + s * 0.052, 0.87, 0.06, 0.066, 0.0, "#5C7BD6"); a.ball(x + s * 0.052, 0.72, 0.058, 0.066, 0.0, "#5C7BD6"); a.ball(x + s * 0.135, 0.395, 0.062, 0.052, s * -52, "#5C7BD6"); a.ball(x + s * 0.21, 0.455, 0.058, 0.049, s * -52, "#4DB6A3"); a.ball(x + s * 0.225, 0.27, 0.06, 0.05, s * -52, "#F2C230"); a.ball(x + s * 0.305, 0.325, 0.057, 0.048, s * -52, "#F2C230") }
            a.poly(listOf(x - 0.04, 0.58, x + 0.04, 0.58), "#D32F2F", 2.4); a.poly(listOf(x - 0.04, 0.62, x + 0.04, 0.62), "#D32F2F", 2.4); a.poly(listOf(x - 0.16, 0.47, x - 0.12, 0.44), "#D32F2F", 2.4); a.poly(listOf(x + 0.16, 0.47, x + 0.12, 0.44), "#D32F2F", 2.4); note(p, 0.95, 0.2, "antijen bağlanma yeri", 0.77, 0.27); note(p, 0.95, 0.4, "hafif zincir", 0.69, 0.44); note(p, 0.95, 0.6, "disülfit bağı", 0.48, 0.6); note(p, 0.95, 0.8, "ağır zincir", 0.53, 0.8); return
        }
        val ok = v.text("ag") == "ag_match"; val q = (if (v.time == null) v["q"] / 100 else min(md(tm(v), 4.0) / 2.5, 1.0)) * pick(ok, 1.0, 0.5); val cx = 0.7; val cy = 0.6
        for (i in span(12)) { val t = 30 * i.toDouble(); val c = cos(rd(t)); val s = sin(rd(t)); a.cord(listOf(cx + 0.14 * c, cy + 0.14 * s, cx + 0.182 * c, cy + 0.182 * s), 0.008, 0.007, sel(ok, "#B3414A", "#3E7F45")); if (ok) { a.ball(cx + 0.19 * c, cy + 0.19 * s, 0.018, 0.014, t + 90, "#E5555F") } else { a.flat(put(listOf(-0.004, -0.02, 0.026, 0.0, -0.004, 0.02), cx + 0.182 * c, cy + 0.182 * s, 1.0, t), "#5FB56A", 1.0) } }; a.ball(cx, cy, 0.152, 0.152, 0.0, sel(ok, "#E08A7A", "#A9C98A")); for (i in span(26)) { val t = 2 * PI * noise(i, 37.0); val r = 0.13 * sqrt(noise(i, 38.0)); a.dot(cx + r * cos(t), cy + r * sin(t), 0.0065, sel(ok, "#B85F50", "#6F9A52")) }
        for (i in span(6)) { val t = 60 * i.toDouble(); val h = t + 90 + 51; val f = 1.35; val z = put(listOf(0.09, -0.046), 0.0, 0.0, f, h); val r = mix(0.27, 0.205, q); antibodyArt(a, cx + r * cos(rd(t)) - z[0], cy + r * sin(rd(t)) - z[1], f, h) }
    }
}

/** Antikor miktarı (göreli): maruz kalmadan [t] gün sonra yükselme ve sönme. */
private fun titer(t: Double, lag: Double, rise: Double, top: Double, fall: Double): Double = pick(t <= lag, 0.0, top * (1 - exp(-(t - lag) / rise)) * exp(-max(t - lag - 3 * rise, 0.0) / fall))
internal object ImmuneResponseModel : SciModel("sci.bio.immune_response", "Bağışıklık yanıtı ve aşı", 1.5, 1.0, "aşı, birincil yanıt, ikincil yanıt, bellek hücresi, antikor, bağışıklık, grafik") {
    override val defs = listOf(optP("first", "İlk karşılaşma", listOf("im_vaccine", "im_disease")), numP("t2", "t₂", "İkinci karşılaşma", 40.0, 20.0, 80.0, 5.0, "gün"), togP("only", "Karşılaştırma", "im_single"))
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        val x0 = 0.15; val y0 = 0.86; val t2 = v["t2"]; val m = 100.0; val one = v.text("only") != ""; val q = if (v.time == null) 1.0 else md(tm(v), 6.0) / 6
        p.axes(x0, y0, 1.28, 0.72, "gün", "antikor"); for (i in span(5)) { p.txt(x0 + 1.2 * (i.toDouble() + 1) / 5, y0 + 0.045, "${20 * (i + 1)}", 0.036) }
        val xy = ArrayList<Double>(); for (i in span(201)) { val t = m * i.toDouble() / 200; if (t <= m * q + 0.6) { val a = titer(t, 5.0, 4.0, 0.22, 25.0); val b = if (one) 0.0 else titer(t - t2, 1.5, 2.5, 0.95, 90.0); xy.add(x0 + 1.2 * t / m); xy.add(y0 - 0.62 * min(a + b, 1.0)) } }; p.poly(xy).stroke("#5C6BC0").wd(2.2).tag("curve")
        p.vec(x0 + 0.012, y0 - 0.32, x0 + 0.012, y0 - 0.02, "", Sc.GREEN); p.txtL(x0 + 0.03, y0 - 0.34, sel(v.text("first") == "im_vaccine", "aşı", "ilk hastalık"), 0.045, Sc.GREEN); p.txt(x0 + 0.27, y0 - 0.25, "birincil yanıt", 0.042)
        if (!one) { val x = x0 + 1.2 * t2 / m; p.vec(x, y0 - 0.2, x, y0 - 0.02, "", Sc.RED); p.txt(x, y0 - 0.23, "mikrop", 0.045, Sc.RED); p.txt(min(x + 0.12, 1.25), y0 - 0.67, "ikincil yanıt: hızlı ve güçlü", 0.042); p.txt(min(x + 0.32, 1.24), y0 - 0.28, "bellek hücreleri", 0.04, "#5C6BC0") }
    }
}

/** log10 sayı: uyum, üreme (ikiye katlanma), durağan, ölüm. */
private fun lgCount(v: ParamValues, t: Double): Double { val a = ln(v["N0"]) / ln(10.0); val k = max(ln(v["K"]) / ln(10.0), a); val r = ln(2.0) / ln(10.0) / v["g"] * 60; val t1 = v["lag"]; val t2 = t1 + (k - a) / r; val t3 = t2 + v["st"]; return if (t <= t1) a else if (t <= t2) a + r * (t - t1) else if (t <= t3) k else max(k - r * 0.45 * (t - t3), 0.0) }
internal object BacterialGrowthModel : SciModel("sci.bio.bacterial_growth", "Bakteri büyüme eğrisi", 1.5, 1.0, "bakteri, üreme, ikiye katlanma, büyüme eğrisi, uyum evresi, logaritmik evre, durağan evre, ölüm evresi") {
    override val defs = listOf(numP("N0", "N₀", "Başlangıçtaki bakteri", 100.0, 1.0, 1000000.0, 10.0), numP("g", "g", "İkiye katlanma süresi", 20.0, 5.0, 240.0, 5.0, "dk"), numP("lag", "t₁", "Uyum süresi", 2.0, 0.0, 10.0, 0.5, "sa"), numP("K", "K", "En yüksek sayı", 1e9, 1000.0, 1e12, 1e6), numP("st", "t₃", "Durağan evrenin süresi", 5.0, 0.0, 24.0, 1.0, "sa"), numP("t", "t", "Süre", 6.0, 0.0, 48.0, 0.5, "sa"))
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    private fun end(v: ParamValues): Double { val a = ln(v["N0"]); val r = ln(2.0) / v["g"] * 60; val t2 = v["lag"] + max(ln(v["K"]) - a, 0.0) / r; return max(t2 + v["st"] + max(t2 - v["lag"], 2.0) * 0.8, max(v["t"], 1.0)) }
    override fun label(v: ParamValues): List<String> { val e = end(v); val t = if (v.time == null) v["t"] else e * md(tm(v), 6.0) / 6; return listOf("N = N₀·2^(t/g)", "t = ${nm(t, 1)} sa; N = ${big(pw(10.0, lgCount(v, t)))}") }
    override val labelRight = true
    override fun paint(p: Pen, v: ParamValues) {
        val x0 = 0.17; val y0 = 0.88; val e = end(v); val top = max(ln(v["K"]) / ln(10.0), ln(v["N0"]) / ln(10.0)) + 0.5; p.axes(x0, y0, 1.26, 0.64, "sa", "log N"); p.graph(x0, y0, 1.18, 0.58, e, 0.0, top, Sc.GREEN) { t -> lgCount(v, t) }.wd(2.0).tag("curve")
        val a = ln(v["N0"]); val r = ln(2.0) / v["g"] * 60; val t1 = v["lag"]; val t2 = t1 + max(ln(v["K"]) - a, 0.0) / r; val t3 = t2 + v["st"]; val ts = listOf(0.0, t1, t2, t3, e); val ns = listOf("uyum", "üreme", "durağan", "ölüm"); for (i in span(4)) { val u = x0 + 1.18 * ts[i] / e; val w = x0 + 1.18 * ts[i + 1] / e; if (i > 0) { p.line(u, y0, u, y0 - 0.6).dashed().stroke("#90A4AE").wd(0.8) }; if (w - u > 0.02) { p.txt((u + w) / 2, y0 + 0.05, ns[i], min(0.042, (w - u) * 1.6 / max(p.tw(ns[i], 1.0), 1.0))) } }
        val t = if (v.time == null) v["t"] else e * md(tm(v), 6.0) / 6; p.dot(x0 + 1.18 * t / e, y0 - 0.58 * min(lgCount(v, t) / top, 1.0), 0.02, Sc.RED).tag("now")
    }
}

private fun phage(p: Pen, x: Double, y: Double, s: Double, full: Boolean) { phageArt(artAt(p, x - 0.35 * 0.2 * s, y - 0.74 * 0.2 * s, 0.2 * s), pick(full, 0.0, 1.0)) }
private val LYTIC: List<String> = listOf("lyt_attach", "lyt_inject", "lyt_copy", "lyt_assemble", "lyt_burst")
private val LYSO: List<String> = listOf("lyt_attach", "lyt_inject", "lys_integrate", "lys_divide", "lys_induce")
internal object PhageCycleModel : SciModel("sci.bio.phage_cycle", "Virüsün çoğalması (litik ve lizojenik)", 1.5, 1.0, "virüs, bakteriyofaj, litik döngü, lizojenik döngü, profaj, bakteri, çoğalma") {
    override val defs = listOf(optP("kind", "Döngü", listOf("ph_lytic", "ph_lysogenic")), optP("s1", "Litik döngünün evresi", LYTIC), optP("s2", "Lizojenik döngünün evresi", LYSO))
    override fun shown(d: ParamDef, v: ParamValues): Boolean { val l = v.text("kind") == "ph_lytic"; return if (d.key == "s1") l else if (d.key == "s2") !l else true }
    override fun motionPeriod(v: ParamValues): Double? = 10.0
    private fun stage(v: ParamValues): Int { val l = v.text("kind") == "ph_lytic"; return if (v.time == null) find(if (l) LYTIC else LYSO, v.text(if (l) "s1" else "s2")) else min((md(tm(v), 10.0) / 2).toInt(), 4) }
    override fun label(v: ParamValues): List<String> { val l = v.text("kind") == "ph_lytic"; val i = max(stage(v), 0); return listOf(SciChoices.names[if (l) LYTIC[i] else LYSO[i]] ?: "") }
    private fun cell(p: Pen, x: Double, y: Double, w: Double, h: Double, own: Boolean) {
        val a = art(p); val l = w / 2; val r = h / 2; for (i in span(26)) { val t = 2 * PI * (i.toDouble() + 0.5) / 26; val c = cos(t); val s = sin(t); val px = x + sc(c * l, -(l - r), l - r) + r * c; val py = y + r * s; a.cord(listOf(px, py, px + 0.035 * c, py + 0.035 * s), 0.0035, 0.0018, "#9CB36A") }
        a.body(capsule(x, y, l, r, 0.0, 14), "#7CB342", 0.018, 3, 1.4); a.body(capsule(x, y, l - 0.022, r - 0.022, 0.0, 14), "#E0A93A", 0.01, 2, 0.9); a.flat(capsule(x, y, l - 0.034, r - 0.034, 0.0, 14), "#EAF0C2", 0.5); a.flat(capsule(x - 0.008, y - 0.01, l - 0.07, max(r - 0.075, 0.02), 0.0, 12), "#F5F8DF", 0.0); for (i in span(34)) { val u = (l - 0.07) * (2 * noise(i, 45.0) - 1); val w2 = (r - 0.055) * (2 * noise(i, 46.0) - 1); if (abs(u) < l - r || hypot(abs(u) - (l - r), w2) < r - 0.05) { a.ball(x + u, y + w2, 0.0065, 0.006, 0.0, "#B5653A") } }
        if (own) { val q = ArrayList<Double>(); for (i in span(56)) { val u = 2 * PI * i.toDouble() / 55; q.add(x + l * 0.4 * cos(u * 3 + 0.5 * sin(5 * u)) * (0.75 + 0.25 * sin(7 * u))); q.add(y + r * 0.08 + r * 0.42 * sin(u * 4 + 0.4 * cos(3 * u))) }; a.cord(q, 0.0062, 0.0062, "#1F4E9E"); a.cord(q, 0.003, 0.003, "#7FA9EA") }
    }
    override fun paint(p: Pen, v: ParamValues) {
        val l = v.text("kind") == "ph_lytic"; val i = max(stage(v), 0); val cx = 0.75; val cy = 0.6
        val a = art(p); if (l && i == 4) { for (q in listOf(listOf(0.35, 0.42, 0.28, 0.5, 0.27, 0.65, 0.36, 0.77, 0.55, 0.8), listOf(0.95, 0.8, 1.14, 0.77, 1.23, 0.65, 1.22, 0.5, 1.15, 0.42), listOf(0.6, 0.4, 0.75, 0.38, 0.9, 0.4))) { a.cord(q, 0.016, 0.012, "#4F7F2A"); a.cord(q, 0.011, 0.008, "#8CC152") }; for (j in span(40)) { a.ball(0.2 + 1.1 * noise(j, 47.0), 0.36 + 0.5 * noise(j, 48.0), 0.0065, 0.006, 0.0, "#B5653A") }; for (j in span(9)) { val t = 2 * PI * j.toDouble() / 9; phage(p, cx + 0.5 * cos(t), cy + 0.05 + 0.27 * sin(t), 0.85, true) }; return }
        if (!l && i == 3) { for (s in listOf(-1.0, 1.0)) { cell(p, cx + s * 0.34, cy, 0.56, 0.36, true); a.cord(listOf(cx + s * 0.34 + 0.05, cy - 0.035, cx + s * 0.34 + 0.1, cy, cx + s * 0.34 + 0.06, cy + 0.045), 0.0085, 0.0085, "#D32F2F") }; return }
        cell(p, cx, cy, 1.0, 0.48, !(l && i >= 2)); if (i == 0) { phage(p, cx, cy - 0.27, 1.2, true); phage(p, 0.22, 0.2, 0.9, true); return }
        if (i == 1) { phage(p, cx, cy - 0.27, 1.2, false); a.cord(listOf(cx, cy - 0.21, cx + 0.02, cy - 0.17, cx - 0.02, cy - 0.13, cx + 0.04, cy - 0.09, cx + 0.08, cy - 0.11), 0.0065, 0.0065, "#D32F2F"); return }
        if (l) { if (i == 2) { for (j in span(7)) { val x = 0.4 + 0.115 * j.toDouble(); val y = cy - 0.09 + 0.17 * (j % 2).toDouble(); a.cord(listOf(x, y, x + 0.03, y - 0.03, x + 0.05, y + 0.01, x + 0.02, y + 0.03, x + 0.045, y + 0.045), 0.0055, 0.0055, "#D32F2F") }; for (j in span(5)) { a.flat(ring(0.46 + 0.14 * j.toDouble(), cy + 0.005, 0.021, 0.021, 30.0, 6), "#9C84DC", 1.0) } } else { for (j in span(6)) { phage(p, 0.42 + 0.33 * (j % 3).toDouble(), cy - 0.01 + 0.165 * (j / 3).toDouble(), 0.85, true) } }; return }
        if (i == 2) { a.cord(listOf(cx + 0.1, cy - 0.08, cx + 0.19, cy - 0.03, cx + 0.17, cy + 0.06, cx + 0.08, cy + 0.1), 0.0085, 0.0085, "#D32F2F"); p.txt(cx + 0.3, cy + 0.02, "profaj", 0.045, Sc.RED) } else { a.cord(listOf(cx + 0.25, cy - 0.02, cx + 0.29, cy - 0.09, cx + 0.35, cy - 0.02, cx + 0.29, cy + 0.05, cx + 0.25, cy - 0.02), 0.0085, 0.0085, "#D32F2F"); p.vec(cx + 0.14, cy - 0.04, cx + 0.23, cy - 0.04, "", "#455A64"); p.txt(cx, cy + 0.33, "Litik döngü başlar", 0.05, Sc.RED) }
    }
}

/** Soğan zarı hücresi. */
private fun oneCell(a: Art, x: Double, y: Double, w: Double, h: Double, mid: Boolean) { val l = ArrayList<Double>(); val c = listOf(-0.5, 0.0, -0.42, -0.5, 0.0, -0.47, 0.42, -0.5, 0.5, 0.0, 0.42, 0.5, 0.0, 0.47, -0.42, 0.5); for (i in span(8)) { l.add(x + w * c[2 * i]); l.add(y + h * c[2 * i + 1]) }; a.body(l, sel(mid, "#C7DE8B", "#EBD9E6"), h * 0.16, 3, 0.9) }
internal object MagnificationModel : SciModel("sci.bio.magnification", "Mikroskopta büyütme ve ölçme", 1.5, 1.0, "mikroskop, büyütme, oküler, objektif, görüş alanı, hücre boyu, ölçek") {
    override val defs = listOf(numP("ok", "Mok", "Oküler büyütmesi", 10.0, 1.0, 25.0, 1.0, "×"), numP("ob", "Mob", "Objektif büyütmesi", 40.0, 1.0, 100.0, 1.0, "×"), numP("FN", "FN", "Oküler alan sayısı", 18.0, 5.0, 30.0, 1.0, "mm"), intP("n", "n", "Çap boyunca sığan hücre", 9.0, 1.0, 40.0))
    override val derived = listOf(Derived("M", "Toplam büyütme", "×", "ob") { it["ok"] * it["ob"] }, Derived("D", "Görüş alanının çapı", "µm", "FN") { it["FN"] / it["ob"] * 1000 }, Derived("d", "Hücrenin boyu", "µm", "FN") { it["FN"] / it["ob"] * 1000 / it["n"] })
    override fun label(v: ParamValues): List<String> { val d = v["FN"] / v["ob"] * 1000; return listOf("M = Mok·Mob = ${nm(v["ok"] * v["ob"])}×", "D = FN/Mob = ${nm(d, 1)} µm; d = D/n = ${nm(d / v["n"], 1)} µm") }
    override fun steps(v: ParamValues): List<String> = st("M = ok·ob".replace("ok", "Mok").replace("ob", "Mob"), v)
    override fun notes(v: ParamValues): List<String> = if (v["ok"] * v["ob"] > 1500) listOf("EMPTY_MAGNIFICATION") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val cx = 0.75; val cy = 0.6; val r = 0.36; val n = v["n"].toInt(); val w = 2 * r / n.toDouble(); p.circle(cx, cy, r).fill("#F1F8E9").wd(2.6).tag("field"); val rows = min(n, 41); val h = w * 0.62
        val up = (r / h).toInt(); for (j in span(2 * up + 1)) { val y = cy + h * (j.toDouble() - up.toDouble()); val off = pick(j % 2 == 0, 0.0, 0.5); val mid = j == up; for (i in span(rows + 1)) { val x = cx - r + w * (i.toDouble() + 0.5 - (if (mid) 0.0 else off)); val far = hypot(abs(x - cx) + w / 2, abs(y - cy) + h / 2); if (n <= 24 && (far <= r || (mid && i < n))) { val a = art(p); oneCell(a, x, y, w, h, mid); if (n < 16) { a.ball(x - w * (0.1 + 0.18 * noise(i + 40 * j, 49.0)), y + h * 0.2 * (noise(i + 40 * j, 50.0) - 0.5), h * 0.13, h * 0.12, 0.0, "#A77BC9") } } } }
        if (n > 24) { for (i in span(n + 1)) { p.line(cx - r + w * i.toDouble(), cy - 0.02, cx - r + w * i.toDouble(), cy + 0.02).wd(0.7) } }
        p.dim(cx - r, cy, cx + r, cy, ""); p.txt(cx, cy + r + 0.0 - 0.33 + 0.05, "D", 0.06, Sc.RED); p.txt(0.2, 0.5, "FN = ${nm(v["FN"])} mm", 0.045)
    }
}

internal val SCI_ECOLOGY: List<ParamModel> = listOf(
    FoodWebModel, EcoPyramidModel, CycleModel, PredatorPreyModel, PhotoRespModel, PhotoRateModel, LeafModel, TransportModel, GerminationModel, PollinationModel, AntibodyModel, ImmuneResponseModel, BacterialGrowthModel, PhageCycleModel, MagnificationModel,
)
