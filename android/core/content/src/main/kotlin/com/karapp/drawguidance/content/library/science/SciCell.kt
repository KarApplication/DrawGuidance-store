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


// v64 K13 (biyoloji B2 ve B3): hücre zarı, osmoz, bölünme, organeller; kalıtım, DNA, protein sentezi ve mutasyon.

private const val CYTO: String = "#FDEBD8"
private const val NUC: String = "#E4DAF5"

/** Zar: çift katlı fosfolipit; [gap] açıklığı (kanal) bırakır. */
private fun bilayer(p: Pen, x1: Double, x2: Double, y: Double, gx: Double, gw: Double) {
    val n = ((x2 - x1) / 0.045).toInt()
    for (i in span(n)) { val x = x1 + 0.0225 + 0.045 * i.toDouble(); if (abs(x - gx) > gw) { for (s in listOf(-1.0, 1.0)) { p.line(x - 0.008, y + s * 0.05, x - 0.008, y + s * 0.008).stroke("#F9A825").wd(0.9); p.line(x + 0.008, y + s * 0.05, x + 0.008, y + s * 0.008).stroke("#F9A825").wd(0.9); p.circle(x, y + s * 0.062, 0.017).fill("#90CAF9").wd(0.7).tag("lipid") } } }
}
internal object MembraneModel : SciModel("sci.bio.membrane", "Hücre zarından madde geçişi", 1.4, 1.0, "hücre zarı, difüzyon, osmoz, aktif taşıma, kolaylaştırılmış difüzyon, endositoz, ekzositoz, ATP") {
    override val defs = listOf(optP("kind", "Geçiş", listOf("mb_diffusion", "mb_facilitated", "mb_active", "mb_endo", "mb_exo")), intP("out", "Cd", "Dışarıdaki tanecik", 14.0, 0.0, 24.0), intP("in", "Ci", "İçerideki tanecik", 4.0, 0.0, 24.0), numP("q", "%", "Geçiş aşaması", 50.0, 0.0, 100.0, 5.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean { val k = v.text("kind"); return if (d.key == "out" || d.key == "in") k != "mb_endo" && k != "mb_exo" else true }
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun notes(v: ParamValues): List<String> { val k = v.text("kind"); return if ((k == "mb_diffusion" || k == "mb_facilitated") && v["out"] == v["in"]) listOf("NO_NET_FLOW") else emptyList() }
    override fun label(v: ParamValues): List<String> { val k = v.text("kind"); return listOf(sel(k == "mb_active", "ATP harcanır", sel(k == "mb_endo" || k == "mb_exo", "ATP harcanır, zar kesecik oluşturur", "ATP harcanmaz"))) }
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val q = if (v.time == null) v["q"] / 100 else md(tm(v), 4.0) / 4; val y = 0.52; val a = art(p)
        a.flat(listOf(0.0, 0.14, 1.4, 0.14, 1.4, y, 0.0, y), "#D9EEF9", 0.0); a.flat(listOf(0.0, y, 1.4, y, 1.4, 1.0, 0.0, 1.0), "#FBE3CD", 0.0); for (i in span(3)) { a.glass(listOf(0.0, 0.14 + 0.1 * i.toDouble(), 1.4, 0.14 + 0.1 * i.toDouble(), 1.4, 0.18 + 0.1 * i.toDouble(), 0.0, 0.18 + 0.1 * i.toDouble()), "#FFFFFF", 0.25) }; p.txt(1.24, 0.2, "hücre dışı", 0.045); p.txt(1.24, 0.94, "hücre içi", 0.045)
        if (k == "mb_endo" || k == "mb_exo") {
            // kesecik: zar içe kıvrılır, kapanır ve ayrılır (ekzositozda tersi)
            val z = pick(k == "mb_endo", q, 1 - q); val r = 0.15; val cy = y - r * 0.35 + z * (0.26 + r * 0.35); val open = z < 0.5; val an = pick(open, 20 + 60 * (1 - z * 2), 0.0); bilayerArt(a, 0.0, 1.4, y, 0.7, pick(open, r * cos(rd(90 - an)) + 0.05, -1.0))
            val m = 26; for (i in span(m + 1)) { val t = rd(-90 + an + (360 - 2 * an) * i.toDouble() / m.toDouble()); for (d in span(2)) { val rr = r + pick(d == 0, -0.045, 0.045); a.line(listOf(0.7 + (r - 0.004) * cos(t), cy + (r - 0.004) * sin(t), 0.7 + mix(r, rr, 0.8) * cos(t + 0.02), cy + mix(r, rr, 0.8) * sin(t + 0.02)), "#E2A93B", 1.5) } }; for (i in span(m + 1)) { val t = rd(-90 + an + (360 - 2 * an) * i.toDouble() / m.toDouble()); if (open || i < m) { for (d in span(2)) { val rr = r + pick(d == 0, -0.045, 0.045); a.ball(0.7 + rr * cos(t), cy + rr * sin(t), 0.0145, 0.0145, 0.0, "#5D9BE0") } } }
            for (i in span(6)) { val b = 2 * PI * i.toDouble() / 6; val w = pick(i == 0, 0.0, 0.052); a.ball(0.7 + w * cos(b), cy + w * sin(b), 0.024, 0.024, 0.0, "#6BBF59") }; for (i in span(4)) { sugarChain(a, listOf(0.1, 0.3, 1.1, 1.3)[i], y - 0.075, 0.9) }
            p.vec(0.4, pick(k == "mb_endo", 0.3, 0.8), 0.4, pick(k == "mb_endo", 0.4, 0.7), "", Sc.RED); return
        }
        val chan = k != "mb_diffusion"; val pump = k == "mb_active"; bilayerArt(a, 0.0, 1.4, y, 0.7, pick(chan, 0.095, -1.0)); val co = v["out"].toInt(); val ci = v["in"].toInt()
        for (i in span(3)) { val x = listOf(0.16, 1.2, 0.98)[i]; if (i < 2) { a.blob(listOf(x - 0.04, y - 0.1, x, y - 0.12, x + 0.045, y - 0.095, x + 0.035, y, x + 0.045, y + 0.09, x, y + 0.115, x - 0.045, y + 0.09, x - 0.035, y), "#B57BD0", 0.03) }; sugarChain(a, x, y - pick(i < 2, 0.115, 0.075), 0.95) }
        if (chan) {
            // kanal ya da pompa: aktif taşımada iki yana sırayla açılır
            val t = pick(pump, cos(PI * q), 0.0); for (d in listOf(-1.0, 1.0)) { a.blob(listOf(0.7 + d * (0.028 + 0.026 * t), y - 0.11, 0.7 + d * (0.075 + 0.012 * t), y - 0.135, 0.7 + d * 0.115, y - 0.09, 0.7 + d * 0.1, y, 0.7 + d * 0.115, y + 0.09, 0.7 + d * (0.075 - 0.012 * t), y + 0.135, 0.7 + d * (0.028 - 0.026 * t), y + 0.11, 0.7 + d * 0.026, y), sel(pump, "#E07A5F", "#9C6ADE"), 0.035) }
        }
        for (i in span(co)) { a.ball(0.08 + 1.24 * md(i.toDouble() * 0.618 + 0.21, 1.0), 0.25 + 0.13 * md(i.toDouble() * 0.7548, 1.0), 0.02, 0.02, 0.0, "#6BBF59") }
        for (i in span(ci)) { a.ball(0.08 + 1.24 * md(i.toDouble() * 0.618 + 0.4, 1.0), 0.69 + 0.2 * md(i.toDouble() * 0.7548, 1.0), 0.02, 0.02, 0.0, "#6BBF59") }
        // net geçiş: difüzyonda çoktan aza, aktif taşımada azdan çoğa
        val down = if (pump) co <= ci else co > ci; if (co == ci && !pump) { return }
        val yy = pick(down, mix(0.36, 0.72, q), mix(0.72, 0.36, q)); val xs = if (chan) listOf(0.7) else listOf(0.35, 0.65, 0.85)
        for (x in xs) { a.ball(x, yy, 0.024, 0.024, 0.0, "#F39C12"); val dx = pick(chan, 0.2, 0.06); p.vec(x + dx, pick(down, 0.38, 0.68), x + dx, pick(down, 0.68, 0.38), "", Sc.RED) }
        if (pump) { a.body(ring(0.46, 0.72, 0.085, 0.05, 0.0, 28), "#FFD23F", 0.025, 4, 1.0); p.txt(0.46, 0.72, "ATP", 0.055); p.vec(0.54, 0.68, 0.6, 0.62, "", Sc.ORANGE) }
    }
}

/** Osmotik denge: hacim oranı, içteki tanecik sabit (C·V = sabit). Bitkide çeper genişlemeyi sınırlar. */
private fun cellVol(ci: Double, co: Double): Double = sc(ci / max(co, 1e-6), 0.35, 2.4)
internal object OsmosisModel : SciModel("sci.bio.osmosis", "Osmoz (plazmoliz, turgor, hemoliz)", 1.4, 1.0, "osmoz, plazmoliz, deplazmoliz, turgor, hemoliz, izotonik, hipertonik, hipotonik") {
    override val defs = listOf(optP("cell", "Hücre", listOf("os_plant", "os_animal")), numP("ci", "Ci", "Hücre içi derişim", 0.3, 0.05, 2.0, 0.05, "M"), numP("co", "Cd", "Ortamın derişimi", 0.8, 0.0, 2.0, 0.05, "M"), numP("q", "%", "Geçen süre", 100.0, 0.0, 100.0, 10.0))
    override fun motionPeriod(v: ParamValues): Double? = 5.0
    override fun label(v: ParamValues): List<String> { val d = v["co"] - v["ci"]; val plant = v.text("cell") == "os_plant"; val burst = !plant && cellVol(v["ci"], v["co"]) > 1.9; return listOf(sel(abs(d) < 1e-6, "İzotonik ortam", sel(d > 0, "Hipertonik ortam", "Hipotonik ortam")), sel(abs(d) < 1e-6, "Net su geçişi yok", sel(d > 0, sel(plant, "Plazmoliz: su çıkar, koful küçülür", "Su çıkar: hücre büzülür"), sel(plant, "Su girer: turgor basıncı artar", sel(burst, "Hemoliz: hücre patlar", "Su girer: hücre şişer"))))) }
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 5.0) / 4, 1.0); val z = mix(1.0, cellVol(v["ci"], v["co"]), q); val co = v["co"]; val cx = 0.7; val cy = 0.6; val a = art(p)
        a.flat(listOf(0.0, 0.2, 1.4, 0.2, 1.4, 1.0, 0.0, 1.0), "#D6EDF9", 0.0); a.glass(listOf(0.0, 0.2, 1.4, 0.2, 1.4, 0.26, 0.0, 0.26), "#FFFFFF", 0.4); val n = (co * 22).toInt(); for (i in span(n)) { val x = 0.04 + 1.32 * md(i.toDouble() * 0.618, 1.0); val y = 0.25 + 0.71 * md(i.toDouble() * 0.7548 + 0.1, 1.0); if (abs(x - cx) > 0.44 || abs(y - cy) > 0.34) { a.ball(x, y, 0.0105, 0.0105, 0.0, "#D64545") } }
        var rx = 0.36
        if (v.text("cell") == "os_plant") {
            fun box(w: Double, h: Double, r: Double): List<Double> { val l = ArrayList<Double>(); val cs = listOf(cx + w - r, cy - h + r, -90.0, cx + w - r, cy + h - r, 0.0, cx - w + r, cy + h - r, 90.0, cx - w + r, cy - h + r, 180.0); for (c in span(4)) { for (i in span(6)) { val t = rd(cs[3 * c + 2] + 18 * i.toDouble()); l.add(cs[3 * c] + r * cos(t)); l.add(cs[3 * c + 1] + r * sin(t)) } }; return l }
            a.body(box(0.42, 0.32, 0.06), "#7DB049", 0.03, 4, 1.6); a.flat(box(0.385, 0.285, 0.045), "#CFE39A", 0.9); a.flat(box(0.37, 0.27, 0.04), sel(z < 0.97, "#D6EDF9", "#DCEBB4"), 0.0)
            // protoplast: su çıkınca çeperden ayrılır, girince çepere yaslanır
            val s = sqrt(min(z, 1.05)); rx = 0.36 * s; val ry = 0.262 * s; val l = ArrayList<Double>(); for (i in span(48)) { val t = 2 * PI * i.toDouble() / 48; val e = pick(z < 0.97, 0.75, 0.28); val c = cos(t); val d = sin(t); val wob = 1 + pick(z < 0.97, 0.035 * sin(5 * t + 1) * (1 - z), 0.0); l.add(cx + rx * pw(abs(c), e) * pick(c < 0, -1.0, 1.0) * wob); l.add(cy + ry * pw(abs(d), e) * pick(d < 0, -1.0, 1.0) * wob) }
            if (z < 0.97) { for (i in span(8)) { val t = 2 * PI * (i.toDouble() + 0.5) / 8; a.line(listOf(cx + rx * 0.96 * cos(t), cy + ry * 0.96 * sin(t), cx + 0.37 * sc(cos(t) * 1.25, -1.0, 1.0), cy + 0.27 * sc(sin(t) * 1.25, -1.0, 1.0)), "#A9C878", 0.8) } }
            a.body(l, "#D9EBA8", 0.03, 3, 1.3); val vz = min(z, 1.06); a.body(ring(cx + rx * 0.2, cy, rx * 0.62 * vz, ry * 0.74 * sqrt(vz), 0.0, 40), "#7DBFE6", 0.09 * sqrt(z), 6, 1.0); nucleusArt(a, cx - rx * 0.64, cy - ry * 0.12, 0.07)
            for (i in span(5)) { val t = listOf(0.55, 0.2, -0.15, -0.5, 0.85)[i]; chloroArt(a, cx + rx * t, cy + ry * pick(i % 2 == 0, 0.83, -0.85), 0.05, 0.024, pick(i % 2 == 0, -4.0, 5.0)) }
        } else {
            val s = sqrt(z); rx = 0.24 * s; val burst = z > 1.9
            if (burst) { val xy = ArrayList<Double>(); for (i in span(46)) { val t = rd(25 + 300 * i.toDouble() / 45); val w = 1 + 0.03 * sin(i.toDouble() * 1.9); xy.add(cx + rx * w * cos(t)); xy.add(cy + rx * 0.8 * w * sin(t)) }; a.cord(xy, 0.013, 0.007, "#8E1B1B"); a.cord(xy, 0.008, 0.004, "#E5736E"); for (i in span(46)) { val t = noise(i, 1.7); val r = 0.08 + 0.42 * t; val w = rd(-40 + 80 * noise(i, 2.7)); a.ball(cx + 0.12 + r * cos(w), cy + r * sin(w) * 0.8, 0.011, 0.011, 0.0, "#D0302B") } }
            else if (z < 0.97) { val l = ArrayList<Double>(); for (i in span(96)) { val t = 2 * PI * i.toDouble() / 96; val w = 1 + 0.3 * (1 - z) * pw(abs(cos(7 * t)), 3.0); l.add(cx + rx * w * cos(t)); l.add(cy + rx * 0.86 * w * sin(t)) }; a.body(l, "#C22A26", rx * 0.3, 5, 1.2); for (i in span(9)) { val t = 2 * PI * i.toDouble() / 9 + 0.3; val r = rx * pick(i % 2 == 0, 0.5, 0.28); a.ball(cx + r * cos(t), cy + r * 0.86 * sin(t), rx * 0.12, rx * 0.12, 0.0, "#D94A44") } }
            else if (z < 1.15) { redCell(a, cx, cy, rx, 0.86, 0.0) } else { a.body(ring(cx, cy, rx, rx * 0.93, 0.0, 48), "#E0554F", rx * 0.5, 8, 1.3); a.glass(ring(cx - rx * 0.4, cy - rx * 0.42, rx * 0.2, rx * 0.11, -35.0, 14), "#FFFFFF", 0.6) }
        }
        val d = co - v["ci"]; if (abs(d) > 1e-6) { val out = d > 0; for (s in listOf(-1.0, 1.0)) { val x1 = cx + s * (rx - 0.04); val x2 = cx + s * (rx + 0.13); p.vec(pick(out, x1, x2), cy + 0.08, pick(out, x2, x1), cy + 0.08, "", Sc.BLUE); p.txt(cx + s * max(rx + 0.15, 0.49), cy + 0.01, "H₂O", 0.045, Sc.BLUE) } }
    }
}
/** Nokta listesini [k] nokta döndürür (açık uç patlama yerinde olsun). */
private fun rot(xy: List<Double>, k: Int): List<Double> { val n = xy.size / 2; val r = ArrayList<Double>(); for (i in span(n)) { val j = (i + min(k, n)) % n; r.add(xy[2 * j]); r.add(xy[2 * j + 1]) }; return r }

private val MITOSIS: List<String> = listOf("ph_inter", "ph_pro", "ph_meta", "ph_ana", "ph_telo", "ph_two")
private val MEIOSIS: List<String> = listOf("ph_inter", "ph_pro1", "ph_meta1", "ph_ana1", "ph_telo1", "ph_meta2", "ph_ana2", "ph_four")
private fun idx(l: List<String>, s: String): Int { var r = 0; for (i in span(l.size)) { if (l[i] == s) { r = i } }; return r }
/** Kromozom: homolog çiftin sırası, rengi, eşlenmiş mi. */
internal class Kar(val pair: Int, val c: String, val dup: Boolean) {
}
/** Tek hücre: [st] 0 ara evre, 1 profaz, 2 metafaz, 3 anafaz, 4 çekirdekli yavru. */
private fun cellDraw(p: Pen, cx: Double, cy: Double, rx: Double, ry: Double, st: Int, l: List<Kar>, u: Double, tetrad: Boolean) {
    val a = art(p); val n = l.size; val k = min(rx / 0.42, ry / 0.3); cellBody(a, cx, cy, rx * pick(st == 3, 1 + 0.06 * u, 1.0), ry, pick(st == 3, 0.12 * u, 0.0))
    if (st == 0 || st == 4) { val r = pick(st == 0, 0.18, 0.155) * k; envelope(a, cx, cy, r, false); if (st == 0) { for (i in span(n)) { val an = 2 * PI * i.toDouble() / n.toDouble(); val x = cx + r * 0.45 * cos(an); val y = cy + r * 0.45 * sin(an); val q = ArrayList<Double>(); for (j in span(9)) { q.add(x + r * 0.62 * (noise(i * 9 + j, 5.5) - 0.5)); q.add(y + r * 0.62 * (noise(i * 9 + j, 6.5) - 0.5)) }; a.cord(q, 0.0048 * k, 0.0034 * k, l[i].c) }; a.ball(cx + r * 0.3, cy - r * 0.32, r * 0.17, r * 0.16, 0.0, "#5B3AA5") } else { for (i in span(n)) { val an = 2 * PI * i.toDouble() / max(n.toDouble(), 1.0) + 0.5; val m = pick(n == 1, 0.0, r * 0.52); chromArt(a, cx + m * cos(an), cy + m * sin(an), (0.05 - 0.01 * l[i].pair.toDouble()) * k, l[i].c, l[i].dup, 20.0) } }; return }
    if (st == 1) { envelope(a, cx, cy, 0.21 * k, true); for (i in span(n)) { val h = (0.062 - 0.01 * l[i].pair.toDouble()) * k; if (tetrad) { val an = 2 * PI * l[i].pair.toDouble() / max(n.toDouble() / 2, 1.0); val m = pick(n <= 2, 0.0, 0.112 * k); chromArt(a, cx + m * cos(an) + pick(i % 2 == 0, -0.03, 0.03) * k, cy + m * sin(an), h, l[i].c, true, pick(i % 2 == 0, 8.0, -8.0)) } else { val an = 2 * PI * i.toDouble() / n.toDouble(); chromArt(a, cx + 0.12 * k * cos(an), cy + 0.12 * k * sin(an), h, l[i].c, l[i].dup, 25 * i.toDouble()) } }; return }
    spindleArt(a, cx, cy, rx, ry, max(n, 4))
    if (st == 2) { for (i in span(n)) { val h = (0.05 - 0.007 * l[i].pair.toDouble()) * k; val m = pick(tetrad, n.toDouble() / 2, n.toDouble()); val j = pick(tetrad, (i / 2).toDouble(), i.toDouble()); chromArt(a, cx + pick(tetrad, pick(i % 2 == 0, -0.042, 0.042) * k, 0.0), cy + ry * 0.76 * (2 * (j + 0.5) / m - 1), min(h, ry * 0.76 / m * 0.86), l[i].c, true, 0.0) }; return }
    // anafaz: [tetrad] homologlar (iki kromatitli) ayrılır, değilse kardeş kromatitler
    val d = rx * mix(0.12, 0.62, u)
    for (i in span(n)) { val m = pick(tetrad, n.toDouble() / 2, n.toDouble()); val h = min((0.05 - 0.007 * l[i].pair.toDouble()) * k, ry * 0.6 / m * 0.86); val j = pick(tetrad, (i / 2).toDouble(), i.toDouble()); val y = cy + ry * mix(0.76, 0.5, u) * (2 * (j + 0.5) / m - 1); if (tetrad) { chromArt(a, cx + pick(i % 2 == 0, -d, d), y, h, l[i].c, true, 0.0) } else { chromArt(a, cx - d, y, h, l[i].c, false, 28.0); chromArt(a, cx + d, y, h, l[i].c, false, -28.0) } }
}
/** [n] çift homolog; [side] 0: hepsi, 1: bir yarı, 2: öbür yarı (homologlardan biri). */
private fun karSet(n: Int, side: Int, dup: Boolean): List<Kar> { val r = ArrayList<Kar>(); for (i in span(n)) { if (side != 2) { r.add(Kar(i, if (side == 1 && i % 2 == 1) "#3A6FC4" else "#D8433F", dup)) }; if (side != 1) { r.add(Kar(i, if (side == 2 && i % 2 == 1) "#D8433F" else "#3A6FC4", dup)) } }; return r }
internal object CellDivisionModel : SciModel("sci.bio.cell_division", "Mitoz ve mayoz", 1.4, 1.0, "mitoz, mayoz, hücre bölünmesi, kromozom, profaz, metafaz, anafaz, telofaz, krossing over") {
    override val defs = listOf(optP("kind", "Bölünme", listOf("div_mitosis", "div_meiosis")), optP("m1", "Mitozun evresi", MITOSIS), optP("m2", "Mayozun evresi", MEIOSIS), optP("pairs", "Kromozom sayısı", listOf("kr_4", "kr_2", "kr_6")), numP("u", "%", "Ayrılma", 60.0, 0.0, 100.0, 10.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean { val m = v.text("kind") == "div_mitosis"; return if (d.key == "m1") m else if (d.key == "m2") !m else if (d.key == "u") (if (m) v.text("m1") == "ph_ana" else has(v.text("m2"), "ph_ana")) else true }
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("kind") == "div_mitosis") 9.0 else 12.0
    private fun phase(v: ParamValues): Int { val m = v.text("kind") == "div_mitosis"; return if (v.time == null) (if (m) idx(MITOSIS, v.text("m1")) else idx(MEIOSIS, v.text("m2"))) else min((md(tm(v), pick(m, 9.0, 12.0)) / 1.5).toInt(), if (m) 5 else 7) }
    private fun pairs(v: ParamValues): Int { val s = v.text("pairs"); return if (s == "kr_2") 1 else if (s == "kr_6") 3 else 2 }
    override fun label(v: ParamValues): List<String> { val m = v.text("kind") == "div_mitosis"; val i = phase(v); val n = pairs(v); val hap = !m && i >= 4; return listOf(SciChoices.names[if (m) MITOSIS[i] else MEIOSIS[i]] ?: "", if (hap) "n = $n" else "2n = ${2 * n}") }
    override fun paint(p: Pen, v: ParamValues) {
        val m = v.text("kind") == "div_mitosis"; val i = phase(v); val n = pairs(v); val u = if (v.time == null) v["u"] / 100 else sc(md(tm(v), 1.5) / 1.3, 0.0, 1.0); val y = 0.57
        if (i <= 3) { cellDraw(p, 0.7, y, 0.48, 0.34, i, karSet(n, 0, i > 0), u, !m); if (!m && i == 1) { p.txt(0.7, 0.96, "krossing over", 0.045) }; return }
        if (m) {
            if (i == 4) { val a = art(p); cellBody(a, 0.7, y, 0.6, 0.29, 0.62); for (x in listOf(0.38, 1.02)) { envelope(a, x, y, 0.16, false); val l = karSet(n, 0, false); for (j in span(l.size)) { val an = 2 * PI * j.toDouble() / l.size.toDouble() + 0.5; chromArt(a, x + 0.085 * cos(an), y + 0.085 * sin(an), 0.045 - 0.008 * l[j].pair.toDouble(), l[j].c, false, 20.0) } } }
            else { for (x in listOf(0.37, 1.03)) { cellDraw(p, x, y, 0.3, 0.27, 4, karSet(n, 0, false), 0.0, false) } }
            return
        }
        if (i == 4) { for (s in span(2)) { cellDraw(p, pick(s == 0, 0.37, 1.03), y, 0.3, 0.27, 4, karSet(n, s + 1, true), 0.0, false) } }
        else if (i < 7) { for (s in span(2)) { cellDraw(p, pick(s == 0, 0.36, 1.04), y, 0.31, 0.27, i - 3, karSet(n, s + 1, true), u, false) } }
        else { for (s in span(4)) { cellDraw(p, 0.19 + 0.34 * s.toDouble(), y, 0.155, 0.19, 4, karSet(n, s / 2 + 1, false), 0.0, false) } }
    }
}

private val ORGS: List<String> = listOf("bp_nucleus", "bp_mito", "bp_ribosome", "bp_er", "bp_golgi", "bp_lysosome", "bp_chloroplast", "bp_vacuole", "bp_centriole", "bp_wall")
private val DUTY: List<String> = listOf("yönetir, kalıtım bilgisini taşır", "oksijenli solunumla ATP üretir", "protein sentezler", "madde taşır, protein ve yağ üretir", "salgıları paketler", "hücre içi sindirim yapar", "fotosentezle besin üretir", "su ve madde depolar", "iğ ipliklerini oluşturur", "bitki hücresini korur, destekler")
private fun organIcon(p: Pen, i: Int, x: Double, y: Double) {
    val a = art(p)
    if (i == 0) { nucleusArt(a, x, y, 0.042) } else if (i == 1) { mitoArt(a, x, y, 0.055, 0.03, 0.0) } else if (i == 2) { ribosomeArt(a, x, y + 0.02, 0.26) }
    else if (i == 3) { for (j in span(3)) { val z = y - 0.024 + 0.024 * j.toDouble(); a.cord(listOf(x - 0.05, z, x - 0.018, z - 0.009, x + 0.018, z + 0.009, x + 0.05, z), 0.0085, 0.0085, "#3E63B0"); a.cord(listOf(x - 0.05, z, x - 0.018, z - 0.009, x + 0.018, z + 0.009, x + 0.05, z), 0.0052, 0.0052, "#8FAEE6"); for (e in span(5)) { a.dot(x - 0.044 + 0.022 * e.toDouble(), z - 0.0105, 0.0036, "#7A3B22") } } }
    else if (i == 4) { for (j in span(4)) { val w = 0.05 - 0.006 * j.toDouble(); val z = y - 0.024 + 0.015 * j.toDouble(); val l = listOf(x - w, z + 0.011, x, z - 0.006, x + w, z + 0.011); a.cord(l, 0.0062, 0.0062, "#A82C5C"); a.cord(l, 0.004, 0.004, "#F48FB1") }; a.ball(x + 0.05, y + 0.03, 0.007, 0.007, 0.0, "#F48FB1"); a.ball(x - 0.035, y + 0.036, 0.007, 0.007, 0.0, "#F48FB1") }
    else if (i == 5) { a.ball(x, y, 0.036, 0.036, 0.0, "#5FB560"); for (j in span(5)) { a.dot(x + 0.03 * (noise(j, 1.0) - 0.4), y + 0.03 * (noise(j, 2.0) - 0.3), 0.004, "#1F5E27") } } else if (i == 6) { chloroArt(a, x, y, 0.055, 0.032, 0.0) } else if (i == 7) { a.ball(x, y, 0.046, 0.038, 0.0, "#7DBFE6") }
    else if (i == 8) { a.tube(listOf(x - 0.042, y - 0.012, x + 0.014, y - 0.022), 0.014, 0.014, "#E8B33C", false); a.ball(x + 0.03, y + 0.018, 0.018, 0.018, 0.0, "#E8B33C"); a.dot(x + 0.03, y + 0.018, 0.009, "#8A5E10") }
    else { a.body(listOf(x - 0.052, y - 0.036, x, y - 0.036, x + 0.052, y - 0.036, x + 0.052, y, x + 0.052, y + 0.036, x, y + 0.036, x - 0.052, y + 0.036, x - 0.052, y), "#7DB049", 0.012, 3, 1.0); a.flat(listOf(x - 0.037, y - 0.022, x + 0.037, y - 0.022, x + 0.037, y + 0.022, x - 0.037, y + 0.022), "#EAF4CC", 0.7) }
}
internal object OrganelleModel : SciModel("sci.bio.organelles", "Organeller ve görevleri", 1.6, 1.0, "organel, görev, eşleştirme, tablo, çekirdek, mitokondri, ribozom, golgi, lizozom") {
    override val defs = listOf(optP("kind", "Düzen", listOf("org_table", "org_match")), togP("answer", "Yanıtlar", "show_answers"), intP("row", "№", "Vurgulanan satır (0 hiçbiri)", 0.0, 0.0, 10.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = if (d.key == "answer") v.text("kind") == "org_match" else true
    override fun paint(p: Pen, v: ParamValues) {
        val m = v.text("kind") == "org_match"; val row = v["row"].toInt(); val order = listOf(3, 7, 0, 5, 9, 1, 8, 2, 6, 4)
        for (i in span(10)) {
            val y = 0.055 + 0.099 * i.toDouble(); if (!m) { p.rect(0.01, y - 0.0495, 1.58, 0.099).fill(sel(row == i + 1, "#FFF59D", sel(i % 2 == 0, "#F5F5F5", "#FFFFFF"))).wd(0.6).tag("row") }
            organIcon(p, i, 0.075, y); p.txtL(0.145, y, SciChoices.names[ORGS[i]] ?: "", 0.042); val j = if (m) order[i] else i; p.txtL(pick(m, 0.86, 0.62), y, DUTY[j], 0.04)
            if (m) { p.dot(0.62, y, 0.011); p.dot(0.83, y, 0.011) }
        }
        if (m) { for (i in span(10)) { val j = order[i]; if (v.text("answer") != "" || row == j + 1) { p.line(0.62, 0.055 + 0.099 * j.toDouble(), 0.83, 0.055 + 0.099 * i.toDouble()).stroke(sel(row == j + 1, Sc.RED, Sc.BLUE)).wd(1.3).tag("answer") } } }
        else { p.line(0.13, 0.0055, 0.13, 0.9955).wd(0.6); p.line(0.6, 0.0055, 0.6, 0.9955).wd(0.6) }
    }
}

/** Genotip yazımı: "Aa", "AaBb"; hatalıysa boş liste. Eşeye bağlıda "XAXa" ve "XAY" de yazılabilir. */
private fun geno(s: String, sex: Boolean, male: Boolean): List<String> {
    val c = chars(s.replace(" ", "").replace("X", "").replace("x", "").replace("Y", "").replace("y", ""))
    for (z in c) { if (upr(z) == lwr(z)) { return emptyList() } }
    if (sex) { return if (c.size == (if (male) 1 else 2) && upr(c[0]) == upr(c[c.size - 1])) c else emptyList() }
    if (c.size != 2 && c.size != 4) { return emptyList() }
    if (upr(c[0]) != upr(c[1])) { return emptyList() }
    if (c.size == 4) { if (upr(c[2]) != upr(c[3]) || upr(c[0]) == upr(c[2])) { return emptyList() } }
    return c
}
private fun dom(s: String): Boolean = upr(s) == s
private fun pairUp(a: String, b: String): String = if (dom(b) && !dom(a)) b + a else a + b
private fun gametes(g: List<String>): List<String> = if (g.size == 2) listOf(g[0], g[1]) else listOf(g[0] + g[2], g[0] + g[3], g[1] + g[2], g[1] + g[3])
/** Sayım: "AA : Aa : aa" ve "1 : 2 : 1". */
private fun tally(l: List<String>): List<String> {
    val k = ArrayList<String>(); val n = ArrayList<Int>()
    for (s in l) { var f = -1; for (i in span(k.size)) { if (k[i] == s) { f = i } }; if (f < 0) { k.add(s); n.add(1) } else { n[f] = n[f] + 1 } }
    var g = n[0]; for (x in n) { g = gcd(g, x) }
    val t = ArrayList<String>(); for (x in n) { t.add("${x / g}") }; return listOf(joined(k, " : "), joined(t, " : "))
}
private fun gcd(a: Int, b: Int): Int { var x = a; var y = b; for (i in span(64)) { if (y != 0) { val z = x % y; x = y; y = z } }; return x }
internal object PunnettModel : SciModel("sci.bio.punnett", "Punnett karesi", 1.4, 1.0, "punnett, kalıtım, genotip, fenotip, çaprazlama, eş baskınlık, eşeye bağlı kalıtım, Mendel, dihibrit") {
    override val defs = listOf(optP("kind", "Kalıtım", listOf("inh_complete", "inh_incomplete", "inh_codominant", "inh_sex")), txtP("mother", "Anne genotipi", "Aa"), txtP("father", "Baba genotipi", "Aa"))
    private fun sex(v: ParamValues): Boolean = v.text("kind") == "inh_sex"
    private fun fa(v: ParamValues): List<String> { val s = v.text("father"); val g = geno(s, sex(v), true); return if (sex(v) && g.size == 0 && s == "Aa") listOf("A") else g }
    private fun ok(v: ParamValues): Boolean { val a = geno(v.text("mother"), sex(v), false); val b = fa(v); if (a.size == 0 || b.size == 0) { return false }; if (sex(v)) { return upr(a[0]) == upr(b[0]) }; if (a.size != b.size) { return false }; for (i in span(a.size)) { if (upr(a[i]) != upr(b[i])) { return false } }; return true }
    override fun notes(v: ParamValues): List<String> { val a = geno(v.text("mother"), sex(v), false); val b = fa(v); return if (a.size == 0 || b.size == 0) listOf(sel(sex(v), "GENO_SEX", "GENO_SYNTAX")) else if (!ok(v)) listOf("GENO_MISMATCH") else emptyList() }
    /** Yavru genotipi ve fenotip anahtarı. */
    private fun child(a: String, b: String, v: ParamValues): List<String> {
        val k = v.text("kind"); if (k == "inh_sex") { val boy = b == "Y"; return listOf(if (boy) "X${a}Y" else "X${sel(dom(a) || !dom(b), a, b)}X${sel(dom(a) || !dom(b), b, a)}", sel(boy, "♂", "♀") + sel(dom(a) || (!boy && dom(b)), upr(a), a)) }
        val x = chars(a); val y = chars(b); var g = ""; var f = ""
        for (i in span(x.size)) { val q = pairUp(x[i], y[i]); g = g + q; f = f + (if (k == "inh_complete") sel(dom(x[i]) || dom(y[i]), upr(x[i]) + "–", q) else q) }
        return listOf(g, f)
    }
    override fun paint(p: Pen, v: ParamValues) {
        val good = ok(v); val s = sex(v); val a = geno(v.text("mother"), s, false); val b = fa(v)
        p.txt(0.66, 0.045, "Anne", 0.048, Sc.RED); p.txt(0.09, 0.56, "Baba", 0.048, Sc.BLUE); p.txt(0.85, 0.045, v.text("mother"), 0.055, if (a.size > 0) "#212121" else Sc.RED); p.txt(0.09, 0.64, if (b.size > 0) (if (s) "X${b[0]}Y" else v.text("father")) else v.text("father"), 0.055, if (b.size > 0) "#212121" else Sc.RED)
        if (!good) { for (i in span(2)) { for (j in span(2)) { p.rect(0.3 + 0.35 * j.toDouble(), 0.2 + 0.35 * i.toDouble(), 0.35, 0.35).wd(1.2); p.txt(0.475 + 0.35 * j.toDouble(), 0.375 + 0.35 * i.toDouble(), "?", 0.1, Sc.RED) } }; return }
        val ga = if (s) listOf(a[0], a[1]) else gametes(a); val gb = if (s) listOf(b[0], "Y") else gametes(b); val n = ga.size; val w = 0.76 / n.toDouble(); val fs = pick(n == 2, 0.07, 0.042); val gs = ArrayList<String>(); val fe = ArrayList<String>(); val seen = ArrayList<String>()
        val cs = listOf("#FFCDD2", "#FFF9C4", "#C8E6C9", "#BBDEFB", "#E1BEE7", "#FFE0B2", "#B2EBF2", "#D7CCC8", "#F0F4C3")
        for (i in span(n)) { p.txt(0.26 + w * (i.toDouble() + 0.5), 0.13, if (s) "X${ga[i]}" else ga[i], fs * 0.95, Sc.RED); p.txt(0.2, 0.19 + w * (i.toDouble() + 0.5), if (s && gb[i] != "Y") "X${gb[i]}" else gb[i], fs * 0.95, Sc.BLUE) }
        for (i in span(n)) { for (j in span(n)) {
            val c = child(ga[j], gb[i], v); gs.add(c[0]); fe.add(c[1]); var f = -1; for (z in span(seen.size)) { if (seen[z] == c[1]) { f = z } }; if (f < 0) { seen.add(c[1]); f = seen.size - 1 }
            val x = 0.26 + w * j.toDouble(); val y = 0.19 + w * i.toDouble(); val mixed = v.text("kind") == "inh_codominant" && n == 2 && dom(chars(c[0])[0]) != dom(chars(c[0])[1])
            p.rect(x, y, w, w).fill(sel(mixed, "#FFCDD2", cs[f % 9])).wd(1.2).tag("cell"); if (mixed) { p.poly(listOf(x, y + w, x + w, y, x + w, y + w), true).fill("#FFFFFF").wd(0.8) }; p.txt(x + w / 2, y + w / 2, c[0], fs).tag("child")
        } }
        val g = tally(gs); val h = tally(fe); val sm = pick(n == 2, 0.042, 0.03); p.txt(1.22, 0.24, "Genotip oranı", 0.042); if (n == 2) { p.txt(1.22, 0.31, g[0], min(sm, 0.35 / p.tw(g[0], 1.0))); p.txt(1.22, 0.37, g[1], sm) } else { val k = parts(g[0], ":"); val m = parts(g[1], ":"); for (i in span(k.size)) { p.txt(1.22, 0.3 + 0.038 * i.toDouble(), "${m[i]} ${k[i]}", 0.032) } }
        val y0 = pick(n == 2, 0.52, 0.7); p.txt(1.22, y0, "Fenotip oranı", 0.042); if (n == 2 || seen.size < 5) { p.txt(1.22, y0 + 0.07, h[0], min(sm, 0.27 / max(p.tw(h[0], 1.0), 1.0))); p.txt(1.22, y0 + 0.13, h[1], 0.045) } else { p.txt(1.22, y0 + 0.07, h[1], 0.27 / max(p.tw(h[1], 1.0), 1.0)) }
    }
}

/** Çocuk listesi: "E- K+": E/M erkek, K/F kız; + hasta. Okunamayan yazı boş liste. */
private fun kids(s: String): List<String> { val r = ArrayList<String>(); for (w in parts(s.replace(",", " "), " ")) { val c = chars(upr(w)); if (c.size != 2) { return emptyList() }; if (!has("EMKF", c[0]) || !has("+-−", c[1]) || r.size > 6) { return emptyList() }; r.add(sel(has("EM", c[0]), "m", "f") + sel(c[1] == "+", "+", "-")) }; return r }
private fun alleles(s: String): List<Int> = if (s == "gen_dd") listOf(1, 1) else if (s == "gen_dr") listOf(1, 0) else listOf(0, 0)
/** Hasta çocuk olasılığı. [boy] yalnız X'e bağlıda fark eder. */
private fun pSick(kind: String, m: String, f: String, boy: Boolean): Double {
    val a = alleles(m); val b = alleles(f); var n = 0.0
    if (kind == "ped_xrec") { for (x in a) { if (boy) { n = n + pick(x == 0, 2.0, 0.0) } else { n = n + pick(x == 0 && b[1] == 0 && b[0] == 0, 2.0, 0.0) } }; return n / 4 }
    for (x in a) { for (y in b) { n = n + (if (kind == "ped_dom") pick(x + y > 0, 1.0, 0.0) else pick(x + y == 0, 1.0, 0.0)) } }; return n / 4
}
private val GENOS: List<String> = listOf("gen_dr", "gen_dd", "gen_rr")
internal object PedigreeModel : SciModel("sci.bio.pedigree", "Soyağacı", 1.4, 1.0, "soyağacı, kalıtım, taşıyıcı, çekinik, baskın, X'e bağlı, hastalık, olasılık") {
    override val defs = listOf(optP("kind", "Kalıtım", listOf("ped_rec", "ped_dom", "ped_xrec")), optP("mother", "Anne genotipi", GENOS), optP("father", "Baba genotipi", GENOS), txtP("kids", "Çocuklar (E erkek, K kız, + hasta)", "E- K+ K- E-"), togP("carrier", "Taşıyıcılar", "hide_carriers"))
    private fun bad(v: ParamValues, k: String): Boolean { val q = pSick(v.text("kind"), v.text("mother"), v.text("father"), has(k, "m")); return if (has(k, "+")) q == 0.0 else q == 1.0 }
    override fun notes(v: ParamValues): List<String> { val l = kids(v.text("kids")); val r = ArrayList<String>(); if (l.size == 0) { r.add("PED_SYNTAX") }; var b = false; for (k in l) { if (bad(v, k)) { b = true } }; if (b) { r.add("PED_IMPOSSIBLE") }; return r }
    override fun label(v: ParamValues): List<String> { val k = v.text("kind"); val m = v.text("mother"); val f = v.text("father"); return if (k == "ped_xrec") listOf("P(♂) = ${nm(pSick(k, m, f, true) * 100)} %;  P(♀) = ${nm(pSick(k, m, f, false) * 100)} %") else listOf("P = ${nm(pSick(k, m, f, true) * 100)} %") }
    private fun person(p: Pen, x: Double, y: Double, boy: Boolean, sick: Boolean, carrier: Boolean, tag: String) { val r = 0.062; val c = sel(sick, "#546E7A", "#FFFFFF"); if (boy) { p.rect(x - r, y - r, 2 * r, 2 * r).fill(c).wd(1.5).tag(tag) } else { p.circle(x, y, r * 1.05).fill(c).wd(1.5).tag(tag) }; if (carrier) { p.dot(x, y, 0.018, "#546E7A").tag("carrier") } }
    override fun paint(p: Pen, v: ParamValues) {
        val k = v.text("kind"); val m = v.text("mother"); val f = v.text("father"); val x = k == "ped_xrec"; val show = v.text("carrier") == ""; val ms = if (k == "ped_dom") m != "gen_rr" else m == "gen_rr"; val fs = if (k == "ped_dom") f != "gen_rr" else f == "gen_rr"; val y1 = 0.3; val y2 = 0.68
        p.line(0.5, y1, 0.9, y1).wd(1.3); person(p, 0.5, y1, true, fs, show && k == "ped_rec" && f == "gen_dr", "father"); person(p, 0.9, y1, false, ms, show && k != "ped_dom" && m == "gen_dr", "mother")
        val nmF = if (x) (if (f == "gen_rr") "XᵃY" else "XᴬY") else if (f == "gen_dd") "AA" else if (f == "gen_dr") "Aa" else "aa"; val nmM = if (x) (if (m == "gen_dd") "XᴬXᴬ" else if (m == "gen_dr") "XᴬXᵃ" else "XᵃXᵃ") else if (m == "gen_dd") "AA" else if (m == "gen_dr") "Aa" else "aa"; p.txt(0.36, y1, nmF, 0.055); p.txt(1.06, y1, nmM, 0.055); p.txt(0.08, y1, "I", 0.06); p.txt(0.08, y2, "II", 0.06)
        val l = kids(v.text("kids")); val n = l.size; if (n == 0) { p.txt(0.7, y2, v.text("kids"), 0.055, Sc.RED) } else { val w = min(0.24, 1.1 / n.toDouble()); val x0 = 0.7 - w * (n.toDouble() - 1) / 2; p.line(0.7, y1, 0.7, 0.5).wd(1.3); if (n > 1) { p.line(x0, 0.5, x0 + w * (n.toDouble() - 1), 0.5).wd(1.3) }
            for (i in span(n)) { val cx = x0 + w * i.toDouble(); p.line(cx, 0.5, cx, y2 - 0.062).wd(1.3); val sick = has(l[i], "+"); val boy = has(l[i], "m"); val sure = !sick && ((k == "ped_rec" && (m == "gen_rr" || f == "gen_rr")) || (x && !boy && (m == "gen_rr" || f == "gen_rr"))); person(p, cx, y2, boy, sick, show && sure, "kid"); p.txt(cx, y2 + 0.11, "${i + 1}", 0.045); if (bad(v, l[i])) { p.circle(cx, y2, 0.095).stroke(Sc.RED).wd(1.8).tag("bad"); p.txt(cx + 0.1, y2 - 0.09, "!", 0.07, Sc.RED) } } }
        // açıklama
        val g = listOf("sağlıklı", "hasta", "taşıyıcı"); for (i in span(if (show && k != "ped_dom") 3 else 2)) { val gx = 0.12 + 0.44 * i.toDouble(); person(p, gx, 0.925, false, i == 1, i == 2, "key"); p.txtL(gx + 0.085, 0.925, g[i], 0.045) }
    }
}

internal object ChromosomeModel : SciModel("sci.bio.chromosome", "Kromozom, gen ve alel", 1.3, 1.0, "kromozom, gen, alel, lokus, sentromer, homolog, kromatit, genotip") {
    override val defs = listOf(txtP("genes", "Gen çiftleri", "Aa BB cc"), togP("dup", "Kromozom", "chr_dup"), optP("mark", "Vurgulanan bölüm", listOf("mark_none", "chr_gene", "chr_allele", "chr_centromere")))
    private fun genes(v: ParamValues): List<String> { val r = ArrayList<String>(); for (w in parts(v.text("genes"), " ")) { val g = geno(w, false, false); if (g.size == 2 && r.size < 5) { r.add(w) } else { return emptyList() } }; return r }
    override fun notes(v: ParamValues): List<String> = if (genes(v).size == 0) listOf("GENO_SYNTAX") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val g = genes(v); val n = g.size; val dup = v.text("dup") != ""; val m = v.text("mark"); val cs = listOf("#FDD835", "#4CAF50", "#8E44AD", "#FF7043", "#26C6DA"); val y0 = 0.12; val y1 = 0.92; val yc = 0.42; val a = art(p)
        for (s in span(2)) {
            val x = pick(s == 0, 0.46, 0.8); val c = sel(s == 0, "#E5736E", "#5C8FDB"); val ds = if (dup) listOf(-1.0, 1.0) else listOf(0.0); val r = 0.036
            for (d in ds) {
                val up = listOf(x + d * 0.06, y0 + r, x + d * 0.052, 0.28, x + d * 0.036, yc); val dn = listOf(x + d * 0.036, yc, x + d * 0.052, 0.6, x + d * 0.062, y1 - r); a.tube(up, r, r, c, true); a.tube(dn, r, r, c, true)
                for (i in span(14)) { val top = i < 5; val q = along(if (top) up else dn, pick(top, 0.1 + 0.2 * i.toDouble(), 0.1 + 0.1 * (i.toDouble() - 5))); a.glass(put(capsule(0.0, 0.0, r * 0.97, 0.004 + 0.006 * noise(i, 7.0), 0.0, 3), q[0], q[1], 1.0, 3 * d), "#2A1020", 0.2 + 0.16 * noise(i, 8.0)) }
                for (i in span(n)) { val y = pick(i == 0, 0.24, 0.42 + 0.44 * i.toDouble() / n.toDouble()); val q = along(if (i == 0) up else dn, if (i == 0) (y - y0 - r) / (yc - y0 - r) else (y - yc) / (y1 - r - yc)); a.body(put(capsule(0.0, 0.0, r * 1.02, 0.021, 0.0, 4), q[0], q[1], 1.0, 0.0), cs[i], 0.012, 3, 1.0) }
            }
            a.ball(x, yc, pick(dup, 0.062, 0.032), 0.03, 0.0, sel(m == "chr_centromere", "#FFEB3B", "#7E68C2"))
            for (i in span(n)) { val y = pick(i == 0, 0.24, 0.42 + 0.44 * i.toDouble() / n.toDouble()); val al = chars(g[i])[s]; p.txt(x + pick(s == 0, -0.17, 0.17), y, al, 0.062, sel(m == "chr_allele", Sc.RED, "#212121")); if (m == "chr_gene") { p.rect(x - pick(dup, 0.105, 0.048), y - 0.032, pick(dup, 0.21, 0.096), 0.064).stroke(Sc.RED).wd(1.4).tag("mark") } }
        }
        if (n == 0) { p.txt(0.63, 0.05, v.text("genes"), 0.055, Sc.RED) } else { p.txt(0.46, 0.05, "anneden", 0.045); p.txt(0.8, 0.05, "babadan", 0.045) }
        p.line(0.24, yc, pick(dup, 0.39, 0.42), yc).wd(0.8); p.txt(0.12, yc, "sentromer", 0.042); p.txt(0.63, 0.97, "homolog kromozomlar", 0.042); if (n > 0) { p.line(1.0, 0.23, 1.07, 0.2).wd(0.8); p.txt(1.18, 0.18, "alel", 0.045) }
    }
}

/** DNA/RNA harfleri; geçersiz harfler atılmaz, denetim [badBase]'dedir. */
private fun bases(s: String): List<String> = chars(upr(s.replace(" ", "").replace("-", "")))
private fun badBase(l: List<String>, ok: String): Boolean { for (c in l) { if (!has(ok, c)) { return true } }; return l.size == 0 || l.size > 30 }
private fun comp(c: String): String = if (c == "A") "T" else if (c == "T" || c == "U") "A" else if (c == "G") "C" else if (c == "C") "G" else "?"
private fun toRna(c: String): String = if (c == "T") "U" else c
private fun baseColor(c: String): String = if (c == "A") "#EF9A9A" else if (c == "T") "#FFE082" else if (c == "U") "#FFCC80" else if (c == "G") "#A5D6A7" else if (c == "C") "#90CAF9" else "#FF1744"
private fun nt(p: Pen, x: Double, y: Double, w: Double, c: String) { val b = baseColor(c); p.rrect(x - w * 0.43, y - w * 0.5, w * 0.86, w, w * 0.18).fill(mixC(b, "#1A0E12", 0.28)).stroke(mixC(b, "#1A0E12", 0.62)).wd(0.9).tag("base"); p.rrect(x - w * 0.41, y - w * 0.48, w * 0.78, w * 0.88, w * 0.16).fill(b).noStroke(); p.rrect(x - w * 0.33, y - w * 0.42, w * 0.6, w * 0.16, w * 0.08).fill("#FFFFFF").noStroke().op(0.55); p.txt(x, y + w * 0.03, c, min(w * 0.8, 0.05)) }
/** Şeker–fosfat omurgası. */
private fun spine(a: Art, x1: Double, x2: Double, y: Double, w: Double, c: String) { val n = max(((x2 - x1) / w + 0.5).toInt(), 1); a.cord(listOf(x1, y, x2, y), w * 0.09, w * 0.09, c); for (i in span(n)) { a.ball(x1 + w * (i.toDouble() + 0.5), y, w * 0.15, w * 0.15, 0.0, "#F0B93A") } }
private const val AMINO: String = "FFLLSSSSYY**CC*WLLLLPPPPHHQQRRRRIIIMTTTTNNKKSSRRVVVVAAAADDEEGGGG"
private val AA1: List<String> = listOf("A", "R", "N", "D", "C", "Q", "E", "G", "H", "I", "L", "K", "M", "F", "P", "S", "T", "W", "Y", "V", "*")
private val AA3: List<String> = listOf("Ala", "Arg", "Asn", "Asp", "Cys", "Gln", "Glu", "Gly", "His", "Ile", "Leu", "Lys", "Met", "Phe", "Pro", "Ser", "Thr", "Trp", "Tyr", "Val", "■")
private fun rnaIdx(c: String): Int = if (c == "U") 0 else if (c == "C") 1 else if (c == "A") 2 else if (c == "G") 3 else -1
/** Kodonun amino asidi (üç harfli ad; bitir "■", okunamazsa "?"). */
internal fun aminoOf(a: String, b: String, c: String): String { val i = rnaIdx(a); val j = rnaIdx(b); val k = rnaIdx(c); if (i < 0 || j < 0 || k < 0) { return "?" }; val z = chars(AMINO)[i * 16 + j * 4 + k]; for (q in span(21)) { if (AA1[q] == z) { return AA3[q] } }; return "?" }
/** AUG'den başlayıp bitir kodonuna kadar okunan zincir. */
internal fun protein(m: List<String>): List<String> {
    val r = ArrayList<String>(); var on = false; var i = 0
    while (i + 2 < m.size) { val a = aminoOf(m[i], m[i + 1], m[i + 2]); if (!on && a == "Met") { on = true }; if (on) { r.add(a); if (a == "■") { return r }; i = i + 3 } else { i = i + 1 } }
    return r
}

internal object ReplicationModel : SciModel("sci.bio.replication", "DNA eşlenmesi", 1.6, 1.0, "DNA eşlenmesi, replikasyon, helikaz, polimeraz, okazaki, yarı korunumlu") {
    override val defs = listOf(txtP("dna", "DNA dizisi", "ATGCCTAGGCATTC"), numP("q", "%", "Açılan bölüm", 60.0, 0.0, 100.0, 5.0))
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun notes(v: ParamValues): List<String> = if (badBase(bases(v.text("dna")), "ATGC")) listOf("DNA_LETTER") else emptyList()
    override fun paint(p: Pen, v: ParamValues) {
        val d = bases(v.text("dna")); val n = min(d.size, 30); if (n == 0) { return }; val a = art(p)
        val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 6.0) / 5, 1.0); val w = min(1.4 / n.toDouble(), 0.1); val x0 = 0.8 - w * n.toDouble() / 2; val fork = q * n.toDouble(); val h = min(w, 0.085); val g = h * 0.52; val top = ArrayList<Double>(); val bot = ArrayList<Double>()
        for (i in span(n)) { val open = sc(fork - i.toDouble(), 0.0, 2.5) / 2.5; val e = open * open * (3 - 2 * open); val x = x0 + w * (i.toDouble() + 0.5); top.add(x); top.add(0.52 - 0.2 * e - g - h * 0.72); bot.add(x); bot.add(0.52 + 0.2 * e + g + h * 0.72) }
        if (n > 2) { a.tube(top, h * 0.13, h * 0.13, "#5566C9", true); a.tube(bot, h * 0.13, h * 0.13, "#5566C9", true) }
        for (i in span(n)) {
            val c = d[i]; val x = top[2 * i]; val yt = top[2 * i + 1] + g + h * 0.72; val yb = bot[2 * i + 1] - g - h * 0.72; nt(p, x, yt - g, h, c); nt(p, x, yb + g, h, comp(c))
            if (fork - i.toDouble() >= 2.5) { nt(p, x, yt + g, h, comp(c)); if (fork - i.toDouble() > 3.4 || q >= 1) { nt(p, x, yb - g, h, c) } }
        }
        val fx = x0 + w * min(fork, n.toDouble()); val m = max((fork - 2.5 + 1e-9).toInt() + 1, 0); val m2 = max((fork - 3.4 + 1e-9).toInt() + 1, 0); val dn = min(m, n); val dm = pick(q >= 1, n.toDouble(), min(m2, n).toDouble())
        if (fork > 2.5) { spine(a, x0, x0 + w * dn.toDouble(), 0.32 + g + h * 0.72, w, "#C0392B") }; if (dm > 0) { val pc = ((dm + 3.99) / 4).toInt(); for (j in span(pc)) { val e = min(4 * (j.toDouble() + 1), dm); spine(a, x0 + w * (4 * j.toDouble() + 0.12), x0 + w * (e - 0.12), 0.72 - g - h * 0.72, w, "#2E7D32") } }
        if (q > 0 && q < 1) { enzymeArt(a, min(fx + 0.02, 1.52), 0.52, 0.95, 180.0, "#B06AC9"); p.txt(min(fx + 0.1, 1.46), 0.36, "helikaz", 0.042); if (dn > 2) { enzymeArt(a, x0 + w * dn.toDouble(), 0.32 + g, 0.8, 0.0, "#4DA6A0"); p.txt(x0 + w * dn.toDouble() - 0.06, 0.12, "DNA polimeraz", 0.04) } }
        if (fork > 4) { p.vec(x0 + w, 0.32 + 2 * g + h * 1.1, x0 + w * max(dn.toDouble() - 1.4, 1.6), 0.32 + 2 * g + h * 1.1, "", Sc.RED); val z = (dm / 4).toInt(); for (j in span(z)) { p.vec(x0 + w * (4 * j.toDouble() + 3.7), 0.72 - 2 * g - h * 1.1, x0 + w * (4 * j.toDouble() + 0.4), 0.72 - 2 * g - h * 1.1, "", Sc.GREEN) } }
        p.txt(0.3, 0.06, "kesintisiz zincir", 0.042, Sc.RED); p.txt(0.3, 0.95, "Okazaki parçaları", 0.042, Sc.GREEN); p.txt(1.18, 0.95, "Her DNA'da bir eski, bir yeni zincir", 0.036)
    }
}

/** İlk AUG'nin yeri (yoksa -1) ve [q] ilerlemesinde okunan kodon sayısı. */
private fun st0(m: List<String>): Int { for (i in span(max(m.size - 2, 0))) { if (m[i] == "A" && m[i + 1] == "U" && m[i + 2] == "G") { return i } }; return -1 }
private fun done0(v: ParamValues, m: List<String>, n: Int, st: Int, q: Double): Int { if (st < 0) { return 0 }; val cnt = min(protein(m).size, (n - st) / 3); return min((q * cnt.toDouble() + 0.001).toInt(), cnt) }
internal object ProteinModel : SciModel("sci.bio.protein_synthesis", "Protein sentezi", 1.7, 1.0, "protein sentezi, transkripsiyon, translasyon, mRNA, tRNA, ribozom, kodon, antikodon, amino asit") {
    override val defs = listOf(txtP("dna", "DNA dizisi", "TACAAACCGATT"), optP("strand", "Yazılan zincir", listOf("str_template", "str_coding")), optP("view", "Aşama", listOf("ps_all", "ps_transcription", "ps_translation")), numP("q", "%", "İlerleme", 100.0, 0.0, 100.0, 5.0))
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    private fun mrna(v: ParamValues): List<String> { val r = ArrayList<String>(); for (c in bases(v.text("dna"))) { r.add(if (v.text("strand") == "str_template") toRna(comp(c)) else toRna(c)) }; return r }
    override fun notes(v: ParamValues): List<String> { val d = bases(v.text("dna")); if (badBase(d, "ATGC")) { return listOf("DNA_LETTER") }; val r = ArrayList<String>(); if (d.size % 3 != 0) { r.add("NOT_TRIPLE") }; val a = protein(mrna(v)); if (a.size == 0) { r.add("NO_START") } else if (a[a.size - 1] != "■") { r.add("NO_STOP") }; return r }
    override fun paint(p: Pen, v: ParamValues) {
        val d = bases(v.text("dna")); val m = mrna(v); val n = min(d.size, 30); if (n == 0) { return }; val q = if (v.time == null) v["q"] / 100 else min(md(tm(v), 8.0) / 7, 1.0); val kind = v.text("view"); val w = min(1.3 / n.toDouble(), 0.1); val x0 = 0.92 - w * n.toDouble() / 2; val h = min(w, 0.075); val ts = kind != "ps_translation"; val tl = kind != "ps_transcription"
        val y1 = pick(tl, 0.12, 0.35); val ym = pick(ts, pick(tl, 0.37, 0.7), 0.62); val made = if (kind == "ps_all") n else (if (ts) (q * n.toDouble() + 0.001).toInt() else n)
        if (ts) { p.txtL(0.02, y1 + h * 0.5, "DNA", 0.05); p.txtL(0.02, ym, "mRNA", 0.05, Sc.RED); for (i in span(n)) { val x = x0 + w * (i.toDouble() + 0.5); val t = v.text("strand") == "str_template"; nt(p, x, y1, h, if (t) comp(d[i]) else d[i]); nt(p, x, y1 + h * 1.04, h, if (t) d[i] else comp(d[i])); if (has("ATGC", d[i])) { } else { p.circle(x, y1 + h * 0.5, h * 1.2).stroke(Sc.RED).wd(1.6).tag("bad") } }; p.vec(0.3, y1 + h * 1.9, 0.3, ym - h * 0.8, "", "#455A64"); p.txtL(0.33, (y1 + ym) / 2 + h * 0.5, "transkripsiyon", 0.038) } else { p.txtL(0.02, ym, "mRNA", 0.05, Sc.RED) }
        if (!ts && done0(v, m, n, st0(m), q) > 0) { val x = x0 + w * (st0(m).toDouble() + 3 * (done0(v, m, n, st0(m), q).toDouble() - 1) + 1.5); ribosomeArt(art(p), x, ym + h * 0.55, max(w * 13, 1.1)) }
        if (made > 1) { val c = art(p); c.tube(listOf(x0, ym + h * 0.62, x0 + w * made.toDouble() / 2, ym + h * 0.62, x0 + w * made.toDouble(), ym + h * 0.62), h * 0.1, h * 0.1, "#D8433F", true) }; for (i in span(made)) { nt(p, x0 + w * (i.toDouble() + 0.5), ym, h, m[i]) }
        if (kind == "ps_transcription") { if (made < n) { enzymeArt(art(p), min(x0 + w * made.toDouble() + 0.04, 1.6), y1 + 0.17, 1.25, 180.0, "#B06AC9"); p.txt(x0 + w * made.toDouble(), y1 - 0.13, "RNA polimeraz", 0.042) }; return }
        // çeviri: AUG'den başlayarak kodon kodon
        var st = -1; for (i in span(max(m.size - 2, 0))) { if (st < 0 && m[i] == "A" && m[i + 1] == "U" && m[i + 2] == "G") { st = i } }
        val a = protein(m); if (a.size == 0 || st < 0) { return }
        val cnt = min(a.size, ((n - st) / 3)); val done = min((q * cnt.toDouble() + 0.001).toInt(), cnt); val ya = pick(ts, 0.8, 0.2)
        for (i in span(cnt)) { val x = x0 + w * (st.toDouble() + 3 * i.toDouble() + 1.5); p.line(x - w * 1.35, ym + h * 0.75, x + w * 1.35, ym + h * 0.75).wd(1.2)
            if (i < done) { val s = a[i]; val yy = pick(ts, ya, ya + 0.08); if (i > 0) { p.line(x - w * 3, yy, x, yy).wd(2.0) } } }
        for (i in span(done)) { val x = x0 + w * (st.toDouble() + 3 * i.toDouble() + 1.5); val yy = pick(ts, ya, ya + 0.08); val stop = a[i] == "■"; art(p).ball(x, yy, min(0.062, w * 1.3), min(0.062, w * 1.3), 0.0, sel(stop, "#CFD8DC", sel(a[i] == "Met", "#7CC47F", "#F5B35C"))); if (stop) { p.box(x, yy, 0.03, 0.03, "", Sc.RED) } else { p.txt(x, yy, a[i], min(0.045, w * 0.75)) } }
        if (done > 0 && (done < cnt || !ts)) { val x = x0 + w * (st.toDouble() + 3 * (done.toDouble() - 1) + 1.5); if (ts) { p.oval(x, ym, w * 2.6, 0.075).fill("#9C86D6").op(0.3).wd(1.0).tag("ribosome") }; if (!ts) { trnaArt(art(p), x, ym - h * 0.62, 1.25); val b = 3 * (done - 1) + st; for (j in span(3)) { p.txt(x + w * (j.toDouble() - 1) * 0.72, ym - h * 0.6 - 0.035, toRna(comp(m[b + j])), min(0.036, w * 0.6)) }; p.txt(x + 0.27, ym - 0.3, "tRNA", 0.042) } }
        if (ts) { p.vec(0.3, ym + h * 1.1, 0.3, ya - 0.08, "", "#455A64"); p.txtL(0.33, (ym + ya) / 2, "translasyon", 0.038); p.txtL(0.02, ya, "protein", 0.045) } else { p.txt(x0 + w * (st.toDouble() + 1.5) - 0.2, ya + 0.08, "protein", 0.045); p.txt(1.5, ym + 0.14, "ribozom", 0.045) }
    }
}

internal object CodonTableModel : SciModel("sci.bio.codon_table", "Kodon tablosu", 1.4, 1.0, "kodon, amino asit, genetik şifre, mRNA, tablo") {
    override val defs = listOf(txtP("codon", "Vurgulanan kodon", "AUG"))
    override fun notes(v: ParamValues): List<String> { val b = bases(v.text("codon")); return if (b.size != 3 || badBase(b, "AUTGC")) listOf("CODON_SYNTAX") else emptyList() }
    override fun paint(p: Pen, v: ParamValues) {
        val b = bases(v.text("codon")); val on = b.size == 3; val r = listOf("U", "C", "A", "G"); val x0 = 0.09; val y0 = 0.09; val w = 0.31; val h = 0.225
        for (j in span(4)) { p.txt(x0 + w * (j.toDouble() + 0.5), 0.045, r[j], 0.055, Sc.BLUE); p.txt(0.045, y0 + h * (j.toDouble() + 0.5), r[j], 0.055, Sc.RED) }
        for (i in span(4)) { for (j in span(4)) { p.rect(x0 + w * j.toDouble(), y0 + h * i.toDouble(), w, h).fill(sel((i + j) % 2 == 0, "#FAFAFA", "#FFFFFF")).wd(1.0)
            for (k in span(4)) { val a = aminoOf(r[i], r[j], r[k]); val y = y0 + h * i.toDouble() + h * (k.toDouble() + 0.5) / 4; val x = x0 + w * j.toDouble(); val hit = on && toRna(b[0]) == r[i] && toRna(b[1]) == r[j] && toRna(b[2]) == r[k]
                if (hit) { p.rect(x + 0.008, y - h / 8, w - 0.016, h / 4).fill("#FFEB3B").stroke(Sc.RED).wd(1.4).tag("mark") } else if (a == "■" || a == "Met") { p.rect(x + 0.008, y - h / 8, w - 0.016, h / 4).fill(sel(a == "Met", "#C8E6C9", "#FFCDD2")).noStroke() }
                p.txtL(x + 0.03, y, r[i] + r[j] + r[k], 0.04); p.txtL(x + 0.18, y, sel(a == "■", "dur", a), 0.04) } } }
        for (i in span(4)) { for (k in span(4)) { p.txt(1.37, y0 + h * i.toDouble() + h * (k.toDouble() + 0.5) / 4, r[k], 0.036, Sc.GREEN) } }
    }
}

internal object MutationModel : SciModel("sci.bio.mutation", "Mutasyon türleri", 1.7, 1.0, "mutasyon, nokta mutasyonu, ekleme, silinme, çerçeve kayması, sessiz, anlamsız") {
    override val defs = listOf(txtP("dna", "DNA dizisi", "ATGTTTGGCAAATAA"), optP("kind", "Mutasyon", listOf("mut_sub", "mut_ins", "mut_del")), intP("pos", "№", "Bazın yeri", 6.0, 1.0, 30.0), optP("base", "Yeni baz", listOf("nb_a", "nb_t", "nb_g", "nb_c")))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key != "base" || v.text("kind") != "mut_del"
    private fun rna(l: List<String>): List<String> { val r = ArrayList<String>(); for (c in l) { r.add(toRna(c)) }; return r }
    private fun mutated(v: ParamValues): List<String> { val d = bases(v.text("dna")); val k = v.text("kind"); val i = v["pos"].toInt() - 1; val b = upr(v.text("base").replace("nb_", "")); val r = ArrayList<String>(); for (j in span(d.size)) { if (j == i) { if (k == "mut_sub") { r.add(b) } else if (k == "mut_ins") { r.add(b); r.add(d[j]) } } else { r.add(d[j]) } }; return r }
    private fun effect(v: ParamValues): String {
        val d = bases(v.text("dna")); if (badBase(d, "ATGC") || v["pos"].toInt() > d.size) { return "" }
        val a = protein(rna(d)); val b = protein(rna(mutated(v))); val k = v.text("kind"); if (joined(a, "-") == joined(b, "-")) { return "Sessiz: protein değişmez" }
        if (b.size == 0) { return "Başlangıç kodonu bozulur: protein üretilmez" }
        if (b[b.size - 1] == "■" && b.size < a.size) { return "Anlamsız: erken bitir kodonu" }
        return sel(k == "mut_sub", "Yanlış anlamlı: bir amino asit değişir", "Çerçeve kayması: sonraki bütün kodonlar değişir")
    }
    override fun notes(v: ParamValues): List<String> { val d = bases(v.text("dna")); return if (badBase(d, "ATGC")) listOf("DNA_LETTER") else if (v["pos"].toInt() > d.size) listOf("POS_RANGE") else emptyList() }
    override fun label(v: ParamValues): List<String> = listOf(effect(v))
    private fun row(p: Pen, l: List<String>, y: Double, w: Double, mark: Int) {
        val h = min(w, 0.085); val x0 = 0.32; for (i in span(l.size)) { nt(p, x0 + w * (i.toDouble() + 0.5), y, h, l[i]); if (i == mark) { p.rect(x0 + w * i.toDouble(), y - h * 0.62, w, h * 1.24).stroke(Sc.RED).wd(2.0).tag("mark") } }
        val m = rna(l); var st = -1; for (i in span(max(m.size - 2, 0))) { if (st < 0 && m[i] == "A" && m[i + 1] == "U" && m[i + 2] == "G") { st = i } }; val a = protein(m); if (st >= 0) { for (i in span(a.size)) { val x = x0 + w * (st.toDouble() + 3 * i.toDouble() + 1.5); p.line(x - w * 1.35, y + h * 0.72, x + w * 1.35, y + h * 0.72).wd(1.0); val stop = a[i] == "■"; art(p).ball(x, y + 0.14, min(0.055, w * 1.3), min(0.055, w * 1.3), 0.0, sel(stop, "#CFD8DC", "#F5B35C")); if (stop) { p.box(x, y + 0.14, 0.026, 0.026, "", Sc.RED) } else { p.txt(x, y + 0.14, a[i], min(0.042, w * 0.75)) } } }
    }
    override fun paint(p: Pen, v: ParamValues) { val d = bases(v.text("dna")); if (d.size == 0 || d.size > 30) { return }; val w = min(1.34 / (d.size.toDouble() + 1), 0.095); val i = v["pos"].toInt() - 1; p.txtL(0.02, 0.3, "Normal", 0.048); p.txtL(0.02, 0.7, "Mutant", 0.048, Sc.RED); row(p, d, 0.3, w, i); row(p, mutated(v), 0.7, w, if (v.text("kind") == "mut_del") -1 else i) }
}

internal val SCI_CELL: List<ParamModel> = listOf(
    MembraneModel, OsmosisModel, CellDivisionModel, OrganelleModel, PunnettModel, PedigreeModel, ChromosomeModel, ReplicationModel, ProteinModel, CodonTableModel, MutationModel,
)
