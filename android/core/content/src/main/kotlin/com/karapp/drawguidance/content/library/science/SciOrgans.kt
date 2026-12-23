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


// v64 K13 (biyoloji B1): 18 organ ve hücre çizimi (etiketler, vurgulama, iç/dış görünüm, canlandırma). Çizimler `SciAnatomy` ve
// `SciCellArt`'ta, ışık ve gölge kalemi `SciArt`'ta.

/** Etiketlenen bölüm: ad kimliği, çizimdeki yeri. Tablolar yukarıdan aşağıya sıralı. */
internal class BioPart(val id: String, val x: Double, val y: Double) {
}

private fun ids(l: List<BioPart>): List<String> { val r = ArrayList<String>(); for (q in l) { r.add(q.id) }; return r }
private fun organDefs(l: List<BioPart>, inner: String): List<ParamDef> {
    val r = ArrayList<ParamDef>()
    r.add(optP("labels", "Etiketler", listOf("lab_none", "lab_all", "lab_pick")))
    for (q in l) { r.add(togP(q.id, "Etiket", q.id)) }
    r.add(numP("size", "%", "Etiket yazı boyu", 100.0, 50.0, 160.0, 10.0)); r.add(optP("lang", "Etiket dili", listOf("lang_app", "lang_tr", "lang_en", "lang_ar", "lang_hi", "lang_ja", "lang_kk", "lang_ko", "lang_ru", "lang_zh")))
    r.add(optP("mark", "Vurgulanan bölüm", listOf("mark_none") + ids(l)))
    if (inner != "") { r.add(togP("outside", "Görünüm", inner)) }
    return r
}
private fun organShown(k: String, v: ParamValues): Boolean { val m = v.text("labels"); return if (k == "size" || k == "lang") m != "lab_none" else if (k == "labels" || k == "mark" || k == "outside") true else m == "lab_pick" }
private fun langCode(s: String): String = if (s == "lang_app") "" else s.replace("lang_", "")

/** Yazılacak etiket: satırları (en çok iki), genişliği. */
internal class OrganTag(val part: BioPart, val lines: List<String>, val w: Double) {
}
/** Etiketler açıkken çizimin yeri: [ox],[oy] sol üst, [k] ölçek; [font] yazı boyu. [mode] 0 iki sütun, 1 sağda tek sütun, 2 üstte ve altta. */
internal class OrganBox(val ox: Double, val oy: Double, val k: Double, val font: Double, val on: List<OrganTag>, val mode: Int, val all: List<BioPart>) {
}
/** Dış görünümde yalnız görünen bölümler etiketlenir. */
private fun seen(l: List<BioPart>, v: ParamValues, ids: List<String>): List<BioPart> { if (v.text("outside") == "") { return l }; val r = ArrayList<BioPart>(); for (q in l) { if (ids.contains(q.id)) { r.add(q) } }; return r }
/** Uzun ad boşluktan ikiye bölünür (satırların uzunu en kısa olacak yerden). */
private fun wrap2(p: Pen, s: String, f: Double): List<String> {
    val c = parts(s, " "); if (c.size < 2 || p.tw(s, f) < f * 6.5) { return listOf(s) }
    var best = 1e9; var r = listOf(s)
    for (i in span(c.size - 1)) { var a = ""; var b = ""; for (j in span(c.size)) { if (j <= i) { a = a + sel(a == "", "", " ") + c[j] } else { b = b + sel(b == "", "", " ") + c[j] } }; val m = max(p.tw(a, f), p.tw(b, f)); if (m < best) { best = m; r = listOf(a, b) } }
    return r
}
private fun organBox(p: Pen, v: ParamValues, w: Double, h: Double, l: List<BioPart>): OrganBox {
    val pick1 = v.text("labels"); val on = ArrayList<OrganTag>(); val lang = langCode(v.text("lang")); val f = (0.012 + 0.02 * min(w, 1.3)) * v["size"] / 100
    for (q in l) { if (pick1 == "lab_all" || (pick1 == "lab_pick" && v.text(q.id) == q.id)) { val z = wrap2(p, SciLang.name(lang, SciChoices.names[q.id] ?: ""), f); var m = 0.0; for (t in z) { m = max(m, p.tw(t, f)) }; on.add(OrganTag(q, z, m)) } }
    val mode = if (w >= 1.55) 2 else if (w >= 1.0) 0 else 1; if (on.size == 0) { return OrganBox(0.0, 0.0, 1.0, f, on, mode, l) }
    if (mode == 2) {
        // sıraya sığmayan yazılar birlikte küçülür
        var a = 0.02; var b = 0.02; for (q in on) { if (q.part.y < h / 2) { a = a + q.w + f } else { b = b + q.w + f } }; val c = min(w / max(a, b), 1.0); val fit = ArrayList<OrganTag>(); for (q in on) { fit.add(OrganTag(q.part, q.lines, q.w * c)) }
        val k = sc(1 - f * c * 6.4 / h, 0.4, 1.0); return OrganBox(w * (1 - k) / 2, h * (1 - k) / 2, k, f * c, fit, mode, l)
    }
    var a = 0.0; var b = 0.0; for (q in on) { if (mode == 0 && q.part.x < w / 2) { a = max(a, q.w) } else { b = max(b, q.w) } }
    val gap = 0.045 * min(w, 1.2); val ml = pick(a > 0, a + gap, 0.0); val mr = pick(b > 0, b + gap, 0.0); val k = sc((w - ml - mr) / w, 0.4, 1.0)
    return OrganBox(min(ml, w * (1 - k)), h * (1 - k) / 2, k, f, on, mode, l)
}
private fun tagText(p: Pen, o: OrganBox, q: OrganTag, x: Double, y: Double) { val n = q.lines.size.toDouble(); for (i in span(q.lines.size)) { p.txtL(x, y + o.font * 1.1 * (i.toDouble() - (n - 1) / 2), q.lines[i] + SciLang.KEEP, o.font).tag("label:${q.part.id}") } }
private fun leader(p: Pen, o: OrganBox, q: OrganTag, x: Double, y: Double) { val ax = o.ox + o.k * q.part.x; val ay = o.oy + o.k * q.part.y; p.line(x, y, ax, ay).stroke("#455A64").wd(0.8).tag("leader"); p.dot(ax, ay, o.font * 0.16, "#455A64").tag("leader") }
/** Etiketler: sütunlarda ya da üst ve alt sırada, üst üste binmeden. */
private fun organLabels(p: Pen, v: ParamValues, w: Double, h: Double, o: OrganBox) {
    for (q in o.all) { if (ringed(q.id) && v.text("mark") == q.id) { p.circle(o.ox + o.k * q.x, o.oy + o.k * q.y, 0.05 * o.k).stroke("#D500F9").wd(2.4).tag("mark") } }
    for (side in span(2)) {
        val c = ArrayList<OrganTag>(); for (q in o.on) { if (o.mode == 2) { if ((q.part.y < h / 2) == (side == 0)) { c.add(q) } } else if ((o.mode == 0 && q.part.x < w / 2) == (side == 0)) { c.add(q) } }
        val n = c.size
        if (o.mode == 2) {
            // soldan sağa sıralanır; yer kalmazsa sola kaydırılır
            for (i in span(n)) { var m = i; for (j in span(n)) { if (j > i && c[j].part.x < c[m].part.x) { m = j } }; val t = c[i]; c[i] = c[m]; c[m] = t }
            val xs = ArrayList<Double>(); var x = 0.01; for (q in c) { x = max(x, o.ox + o.k * q.part.x - q.w / 2); xs.add(x); x = x + q.w + o.font }
            var lim = w - 0.01; for (i in span(n)) { val j = n - 1 - i; xs[j] = min(xs[j], lim - c[j].w); lim = xs[j] - o.font * 0.6 }
            for (i in span(n)) { val q = c[i]; val y = pick(side == 0, o.font * 1.3, h - o.font * 1.3); leader(p, o, q, xs[i] + q.w / 2, y + pick(side == 0, 1.0, -1.0) * o.font * (0.3 + 0.55 * q.lines.size.toDouble())); tagText(p, o, q, xs[i], y) }
        } else {
            var sum = 0.0; for (q in c) { sum = sum + o.font * (0.4 + 1.1 * q.lines.size.toDouble()) }; val sq = min((h - 0.02) / max(sum, 1e-6), 1.0); val ys = ArrayList<Double>(); var y = 0.01
            for (q in c) { val hh = sq * o.font * (0.4 + 1.1 * q.lines.size.toDouble()) / 2; y = max(y + hh, o.oy + o.k * q.part.y); ys.add(y); y = y + hh }
            var lim = h - 0.01; for (i in span(n)) { val j = n - 1 - i; val hh = sq * o.font * (0.4 + 1.1 * c[j].lines.size.toDouble()) / 2; ys[j] = min(ys[j], lim - hh); lim = ys[j] - hh }
            for (i in span(n)) { val q = c[i]; val x = pick(side == 0, 0.01, w - 0.01 - q.w); leader(p, o, q, pick(side == 0, x + q.w + 0.01, x - 0.01), ys[i]); tagText(p, o, q, x, ys[i]) }
        }
    }
}
/** Çizim kalemi; kendi çizgisi olmayan bölümler (boşluk, bölge) halkayla vurgulanır (bkz. [organLabels]). */
private fun ringed(id: String): Boolean = id == "bp_pupil" || id == "bp_groove" || id == "bp_node"
private fun organArt(p: Pen, v: ParamValues, o: OrganBox): Art { val m = v.text("mark"); return Art(p, o.ox, o.oy, o.k, sel(ringed(m), "", m)) }
/** [xy] kırık çizgisinde [q] (0..1) oranındaki nokta: x, y. */
internal fun along(xy: List<Double>, q: Double): List<Double> {
    val n = xy.size / 2; var sum = 0.0; for (i in span(n - 1)) { sum = sum + hypot(xy[2 * i + 2] - xy[2 * i], xy[2 * i + 3] - xy[2 * i + 1]) }
    var left = sc(q, 0.0, 1.0) * sum
    for (i in span(n - 1)) { val d = hypot(xy[2 * i + 2] - xy[2 * i], xy[2 * i + 3] - xy[2 * i + 1]); if (left <= d) { val f = left / max(d, 1e-9); return listOf(mix(xy[2 * i], xy[2 * i + 2], f), mix(xy[2 * i + 1], xy[2 * i + 3], f)) }; left = left - d }
    return listOf(xy[2 * n - 2], xy[2 * n - 1])
}
/** Yol boyunca [n] tanecik (kan, hava, besin). */
private fun flow(p: Pen, o: OrganBox, xy: List<Double>, t: Double, n: Int, r: Double, c: String) {
    for (i in span(n)) { val a = along(xy, md(t + i.toDouble() / n.toDouble(), 1.0)); p.circle(o.ox + o.k * a[0], o.oy + o.k * a[1], r * o.k).fill(c).wd(0.8).tag("flow") }
}

private val ANIMAL: List<BioPart> = listOf(BioPart("bp_mito", 0.96, 0.21), BioPart("bp_nucleolus", 0.59, 0.42), BioPart("bp_vacuole", 1.09, 0.48), BioPart("bp_lysosome", 0.17, 0.47), BioPart("bp_nucleus", 0.47, 0.53), BioPart("bp_er", 0.83, 0.5), BioPart("bp_cytoplasm", 0.4, 0.88), BioPart("bp_smooth_er", 1.03, 0.62), BioPart("bp_golgi", 0.38, 0.69), BioPart("bp_centriole", 0.57, 0.77), BioPart("bp_membrane", 1.09, 0.8), BioPart("bp_peroxisome", 0.72, 0.8), BioPart("bp_ribosome", 0.79, 0.67))
internal object AnimalCellModel : SciModel("sci.bio.animal_cell", "Hayvan hücresi", 1.3, 1.0, "hücre, organel, çekirdek, mitokondri, golgi, endoplazmik retikulum, ribozom, lizozom, sentrozom") {
    override val defs = organDefs(ANIMAL, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 5.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.3, 1.0, ANIMAL); animalCellArt(organArt(p, v, o), tm(v)); organLabels(p, v, 1.3, 1.0, o) }
}

private val PLANT: List<BioPart> = listOf(BioPart("bp_nucleolus", 0.28, 0.31), BioPart("bp_wall", 1.245, 0.25), BioPart("bp_nucleus", 0.2, 0.37), BioPart("bp_er", 0.32, 0.45), BioPart("bp_vacuole", 0.8, 0.5), BioPart("bp_chloroplast", 0.16, 0.57), BioPart("bp_mito", 0.33, 0.7), BioPart("bp_membrane", 1.21, 0.76), BioPart("bp_golgi", 0.21, 0.79), BioPart("bp_cytoplasm", 1.15, 0.86))
internal object PlantCellModel : SciModel("sci.bio.plant_cell", "Bitki hücresi", 1.3, 1.0, "hücre, hücre duvarı, kloroplast, koful, organel, bitki, siklozis") {
    override val defs = organDefs(PLANT, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 33.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.3, 1.0, PLANT); plantCellArt(organArt(p, v, o), tm(v)); organLabels(p, v, 1.3, 1.0, o) }
}

private val MITO: List<BioPart> = listOf(BioPart("bp_outer_membrane", 1.2, 0.12), BioPart("bp_inner_membrane", 0.44, 0.185), BioPart("bp_cristae", 0.68, 0.45), BioPart("bp_matrix", 1.0, 0.24), BioPart("bp_mito_dna", 0.2, 0.55), BioPart("bp_atp_synthase", 0.93, 0.6), BioPart("bp_ribosome", 1.3, 0.62))
internal object MitochondrionModel : SciModel("sci.bio.mitochondrion", "Mitokondri", 1.6, 1.0, "organel, kristalar, matriks, enerji, ATP, hücresel solunum, ATP sentaz") {
    override val defs = organDefs(MITO, "view_outside")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = if (v.text("outside") != "") null else 4.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.6, 1.0, seen(MITO, v, listOf("bp_outer_membrane"))); mitochondrionArt(organArt(p, v, o), v.text("outside") != "", tm(v), v.time != null); organLabels(p, v, 1.6, 1.0, o) }
}

private val BACT: List<BioPart> = listOf(BioPart("bp_pilus", 0.45, 0.215), BioPart("bp_capsule", 0.6, 0.253), BioPart("bp_wall", 0.78, 0.28), BioPart("bp_plasmid", 0.97, 0.4), BioPart("bp_flagellum", 1.35, 0.55), BioPart("bp_nucleoid", 0.6, 0.54), BioPart("bp_ribosome", 0.78, 0.65), BioPart("bp_membrane", 0.45, 0.694), BioPart("bp_cytoplasm", 0.28, 0.6))
internal object BacteriumModel : SciModel("sci.bio.bacterium", "Bakteri", 1.6, 1.0, "prokaryot, kamçı, kapsül, hücre duvarı, plazmit, mikroorganizma, pilus") {
    override val defs = organDefs(BACT, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 1.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.6, 1.0, BACT); bacteriumArt(organArt(p, v, o), 2 * PI * tm(v)); organLabels(p, v, 1.6, 1.0, o) }
}

private val VIRUS: List<BioPart> = listOf(BioPart("bp_capsid", 0.42, 0.09), BioPart("bp_viral_dna", 0.38, 0.2), BioPart("bp_collar", 0.4, 0.362), BioPart("bp_tail_sheath", 0.38, 0.52), BioPart("bp_base_plate", 0.42, 0.72), BioPart("bp_needle", 0.35, 0.76), BioPart("bp_tail_fiber", 0.62, 0.8))
internal object VirusModel : SciModel("sci.bio.virus", "Virüs (bakteriyofaj)", 0.7, 1.0, "virüs, bakteriyofaj, kapsid, DNA, kuyruk, kın, yirmi yüzlü") {
    override val defs = organDefs(VIRUS, "") + listOf(numP("q", "%", "Kının kasılması", 0.0, 0.0, 100.0, 10.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "q" || organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.7, 1.0, VIRUS); val t = md(tm(v), 4.0); phageArt(organArt(p, v, o), if (v.time == null) v["q"] / 100 else sc((t - 0.8) / 1.2, 0.0, 1.0)); organLabels(p, v, 0.7, 1.0, o) }
}

private val BLOOD: List<BioPart> = listOf(BioPart("bp_erythrocyte", 0.14, 0.2), BioPart("bp_leukocyte", 0.92, 0.33), BioPart("bp_eosinophil", 1.17, 0.5), BioPart("bp_platelet", 0.4, 0.42), BioPart("bp_lymphocyte", 0.14, 0.8))
internal object BloodCellsModel : SciModel("sci.bio.blood_cells", "Kan hücreleri", 1.4, 1.0, "alyuvar, akyuvar, kan pulcuğu, trombosit, kan, lökosit, eritrosit, nötrofil, lenfosit, eozinofil") {
    override val defs = organDefs(BLOOD, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.4, 1.0, BLOOD); bloodArt(organArt(p, v, o), tm(v)); organLabels(p, v, 1.4, 1.0, o) }
}

private val NEURON: List<BioPart> = listOf(BioPart("bp_dendrite", 0.27, 0.25), BioPart("bp_schwann", 0.92, 0.4), BioPart("bp_axon_end", 1.92, 0.32), BioPart("bp_soma", 0.43, 0.4), BioPart("bp_node", 1.03, 0.474), BioPart("bp_nucleus", 0.35, 0.46), BioPart("bp_axon", 1.69, 0.43), BioPart("bp_myelin", 1.36, 0.47))
internal object NeuronModel : SciModel("sci.bio.neuron", "Nöron (sinir hücresi)", 2.0, 0.9, "sinir hücresi, akson, dendrit, miyelin kılıf, sinaps, sinir sistemi, Schwann hücresi") {
    override val defs = organDefs(NEURON, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 3.0
    override fun paint(p: Pen, v: ParamValues) {
        val o = organBox(p, v, 2.0, 0.9, NEURON); neuronArt(organArt(p, v, o))
        if (v.time != null) {
            // uyartı: dendrit → gövde → düğümden düğüme atlayarak → akson uçları
            val q = md(tm(v), 3.0) / 3; val stops = listOf(0.58, 0.806, 1.031, 1.256, 1.481, 1.706, 1.74)
            if (q < 0.2) { for (s in listOf(-1.0, 0.0, 1.0)) { flow(p, o, listOf(0.12 + 0.05 * abs(s), 0.45 + 0.24 * s, 0.36, 0.45), q * 5, 1, 0.02, Sc.YELLOW) } }
            else if (q < 0.85) { val z = (q - 0.2) / 0.65 * 6; val i = min(floor(z).toInt(), 5); val f = z - i.toDouble(); val x = mix(stops[i], stops[i + 1], f); p.circle(o.ox + o.k * x, o.oy + o.k * (axonY(x) - 0.11 * sin(PI * f)), 0.026 * o.k).fill(Sc.YELLOW).stroke(Sc.RED).wd(1.4).tag("flow") }
            else { val e = listOf(1.88, 0.2, 1.93, 0.32, 1.96, 0.45, 1.93, 0.58, 1.86, 0.7, 1.77, 0.76); for (i in span(6)) { flow(p, o, listOf(1.74, axonY(1.74), mix(1.74, e[2 * i], 0.5), mix(axonY(1.74), e[2 * i + 1], 0.35), e[2 * i], e[2 * i + 1]), (q - 0.85) / 0.15 * 0.999, 1, 0.018, Sc.YELLOW) } }
        }
        organLabels(p, v, 2.0, 0.9, o)
    }
}

private val DNAP: List<BioPart> = listOf(BioPart("bp_backbone", 0.49, 0.16), BioPart("bp_phosphate", 0.5, 0.268), BioPart("bp_base_pair", 0.4, 0.4), BioPart("bp_h_bond", 0.31, 0.62), BioPart("bp_groove", 0.45, 0.79))
internal object DnaModel : SciModel("sci.bio.dna", "DNA çift sarmalı", 0.62, 1.0, "DNA, kalıtım, gen, nükleotit, baz eşleşmesi, sarmal, fosfat, şeker") {
    override val defs = organDefs(DNAP, "") + listOf(angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "rot" || organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.62, 1.0, DNAP); dnaArt(organArt(p, v, o), rd(v["rot"]) + 2 * PI * tm(v) / 6); organLabels(p, v, 0.62, 1.0, o) }
}

private val HEART: List<BioPart> = listOf(BioPart("bp_sup_vena", 0.28, 0.12), BioPart("bp_aorta", 0.54, 0.22), BioPart("bp_pulm_artery", 0.9, 0.26), BioPart("bp_pulm_vein", 0.93, 0.44), BioPart("bp_right_atrium", 0.24, 0.55), BioPart("bp_left_atrium", 0.79, 0.53), BioPart("bp_heart_valve", 0.27, 0.735), BioPart("bp_left_ventricle", 0.76, 0.74), BioPart("bp_right_ventricle", 0.38, 0.8), BioPart("bp_heart_muscle", 0.87, 0.72), BioPart("bp_coronary", 0.875, 0.545), BioPart("bp_inf_vena", 0.275, 1.03))
private val HEART_OUT: List<BioPart> = listOf(BioPart("bp_sup_vena", 0.28, 0.12), BioPart("bp_aorta", 0.54, 0.22), BioPart("bp_pulm_artery", 0.9, 0.26), BioPart("bp_pulm_vein", 0.93, 0.44), BioPart("bp_left_atrium", 0.78, 0.49), BioPart("bp_right_atrium", 0.2, 0.55), BioPart("bp_coronary", 0.57, 0.74), BioPart("bp_heart_muscle", 0.83, 0.75), BioPart("bp_inf_vena", 0.275, 1.03))
internal object HeartModel : SciModel("sci.bio.heart", "Kalp (kesit)", 1.0, 1.1, "kalp, kulakçık, karıncık, aort, dolaşım sistemi, anatomi, damar, kapakçık, koroner") {
    override val defs = organDefs(HEART, "view_outside")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        // bir atım 1 s: kulakçık kasılması 0–0,15; karıncık kasılması 0,18–0,5; sonra gevşeme
        val out = v.text("outside") != ""; val o = organBox(p, v, 1.0, 1.1, if (out) HEART_OUT else HEART); val live = v.time != null; val t = md(tm(v), 1.0); val sa = pick(live && t < 0.16, sin(PI * t / 0.16), 0.0); val sv = pick(live && t > 0.18 && t < 0.52, sin(PI * (t - 0.18) / 0.34), 0.0); val sys = live && t > 0.18 && t < 0.5
        val a = organArt(p, v, o); heartArt(a, out, sv, sa, pick(sys, 0.0, pick(live, 1.0, 0.75)), pick(sys, 1.0, 0.0))
        if (live && !out) { flow(p, o, listOf(0.28, 0.02, 0.28, 0.5, 0.31, 0.72, 0.37, 0.86, 0.46, 0.84, 0.455, 0.5, 0.52, 0.34, 0.7, 0.285, 0.97, 0.24), tm(v) / 4, 9, 0.013, "#23479A"); flow(p, o, listOf(0.98, 0.42, 0.75, 0.5, 0.72, 0.7, 0.68, 0.88, 0.62, 0.74, 0.57, 0.58, 0.53, 0.42, 0.525, 0.25, 0.63, 0.135, 0.74, 0.15, 0.81, 0.26, 0.825, 0.42), tm(v) / 4, 10, 0.013, "#A3141B") }
        organLabels(p, v, 1.0, 1.1, o)
    }
}

private val LUNGS: List<BioPart> = listOf(BioPart("bp_trachea", 0.57, 0.12), BioPart("bp_right_lung", 0.3, 0.27), BioPart("bp_left_lung", 0.82, 0.3), BioPart("bp_bronchus", 0.64, 0.4), BioPart("bp_bronchiole", 0.33, 0.52), BioPart("bp_lobe", 0.93, 0.78), BioPart("bp_diaphragm", 0.3, 0.9))
internal object LungsModel : SciModel("sci.bio.lungs", "Akciğerler ve soluk borusu", 1.1, 1.0, "akciğer, soluk borusu, bronş, bronşçuk, solunum sistemi, anatomi, diyafram, lob") {
    override val defs = organDefs(LUNGS, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) {
        val o = organBox(p, v, 1.1, 1.0, LUNGS); val t = tm(v); val b = pick(v.time == null, 0.5, (1 - cos(PI * t / 2)) / 2); lungsArt(organArt(p, v, o), b, true)
        if (v.time != null) { val into = md(t, 4.0) < 2; val q = md(t, 2.0) / 2; for (s in listOf(-1.0, 1.0)) { flow(p, o, listOf(0.55 + s * 0.012, 0.0, 0.55 + s * 0.012, 0.31, 0.55 + s * 0.07, 0.385, 0.55 + s * 0.16, 0.48, 0.55 + s * 0.26, 0.62), pick(into, q, 1 - q), 6, 0.01, sel(into, "#42A5F5", "#90A4AE")) } }
        organLabels(p, v, 1.1, 1.0, o)
    }
}

private val EYE: List<BioPart> = listOf(BioPart("bp_eye_muscle", 0.9, 0.12), BioPart("bp_sclera", 0.93, 0.21), BioPart("bp_choroid", 0.955, 0.275), BioPart("bp_ciliary", 0.47, 0.27), BioPart("bp_retina", 0.985, 0.37), BioPart("bp_iris", 0.412, 0.38), BioPart("bp_macula", 1.004, 0.468), BioPart("bp_cornea", 0.265, 0.47), BioPart("bp_pupil", 0.4, 0.5), BioPart("bp_blind_spot", 0.992, 0.567), BioPart("bp_lens", 0.49, 0.55), BioPart("bp_optic_nerve", 1.2, 0.62), BioPart("bp_aqueous", 0.34, 0.6), BioPart("bp_vitreous", 0.74, 0.68))
internal object EyeSectionModel : SciModel("sci.bio.eye", "Göz (kesit)", 1.3, 1.0, "göz, retina, mercek, kornea, iris, görme siniri, duyu organı, göz bebeği, kör nokta") {
    override val defs = organDefs(EYE, "") + listOf(togP("rays", "Işık", "show_rays"), numP("pu", "%", "Göz bebeğinin açıklığı", 45.0, 10.0, 100.0, 5.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "rays" || d.key == "pu" || organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) {
        // canlandırma: ışık artınca göz bebeği daralır, sonra genişler
        val o = organBox(p, v, 1.3, 1.0, EYE); val live = v.time != null; val w = (1 - cos(PI * tm(v) / 3)) / 2; val pu = 0.02 + 0.09 * (if (live) mix(0.85, 0.2, w) else v["pu"] / 100); eyeArt(organArt(p, v, o), pu, pick(live, w, 0.0))
        if (v.text("rays") != "" || live) {
            // uzaktaki ok: tepesinden ve dibinden gelen ışınlar retinada ters görüntü verir
            val sx = o.ox; val sy = o.oy; val k = o.k; p.vec(sx + k * 0.05, sy + k * 0.64, sx + k * 0.05, sy + k * 0.36, "", Sc.GREEN)
            for (s in listOf(-1.0, 1.0)) { for (d in listOf(-0.8, 0.0, 0.8)) { val path = listOf(0.05, 0.5 + s * 0.13, 0.272, 0.5 + s * 0.035 + d * pu, 0.485, 0.5 + s * 0.004 + d * pu * 0.9, 1.0, 0.468 - s * 0.05); val xy = ArrayList<Double>(); for (i in span(4)) { xy.add(sx + k * path[2 * i]); xy.add(sy + k * path[2 * i + 1]) }; p.poly(xy).stroke(sel(s < 0, Sc.RED, Sc.ORANGE)).wd(1.0).tag("ray"); if (live) { flow(p, o, path, tm(v) / 3, 3, 0.008, Sc.YELLOW) } } }
            p.vec(sx + k * 0.997, sy + k * 0.418, sx + k * 0.997, sy + k * 0.518, "", Sc.GREEN)
        }
        organLabels(p, v, 1.3, 1.0, o)
    }
}

private val TOOTH: List<BioPart> = listOf(BioPart("bp_enamel", 0.6, 0.17), BioPart("bp_dentin", 0.55, 0.27), BioPart("bp_pulp", 0.4, 0.4), BioPart("bp_gum", 0.66, 0.5), BioPart("bp_nerve_vessel", 0.494, 0.62), BioPart("bp_cementum", 0.568, 0.68), BioPart("bp_ligament", 0.565, 0.78), BioPart("bp_jaw_bone", 0.68, 0.95))
internal object ToothModel : SciModel("sci.bio.tooth", "Diş (kesit)", 0.75, 1.1, "diş, mine, dentin, pulpa, diş eti, kök, sindirim, sement") {
    override val defs = organDefs(TOOTH, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.75, 1.1, TOOTH); toothArt(organArt(p, v, o)); organLabels(p, v, 0.75, 1.1, o) }
}

private val KIDNEY: List<BioPart> = listOf(BioPart("bp_cortex", 0.62, 0.1), BioPart("bp_medulla", 0.62, 0.3), BioPart("bp_renal_artery", 0.1, 0.475), BioPart("bp_renal_pelvis", 0.45, 0.53), BioPart("bp_renal_vein", 0.12, 0.592), BioPart("bp_renal_vessels", 0.71, 0.66), BioPart("bp_ureter", 0.262, 0.95))
internal object KidneyModel : SciModel("sci.bio.kidney", "Böbrek (kesit)", 0.9, 1.1, "böbrek, boşaltım sistemi, üreter, nefron, anatomi, piramit, havuzcuk") {
    override val defs = organDefs(KIDNEY, "view_outside")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 4.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.9, 1.1, seen(KIDNEY, v, listOf("bp_cortex", "bp_renal_artery", "bp_renal_vein", "bp_ureter"))); kidneyArt(organArt(p, v, o), v.text("outside") != ""); if (v.time != null) { flow(p, o, listOf(0.01, 0.475, 0.2, 0.475, 0.36, 0.5), tm(v) / 4, 5, 0.012, "#8E1010"); flow(p, o, listOf(0.36, 0.56, 0.2, 0.585, 0.01, 0.6), tm(v) / 4, 5, 0.012, "#1C3F86"); flow(p, o, listOf(0.42, 0.55, 0.325, 0.63, 0.285, 0.73, 0.262, 0.9, 0.255, 1.08), tm(v) / 4, 6, 0.009, "#FFF59D") }; organLabels(p, v, 0.9, 1.1, o) }
}

private val BRAIN: List<BioPart> = listOf(BioPart("bp_parietal", 0.76, 0.2), BioPart("bp_frontal", 0.33, 0.3), BioPart("bp_occipital", 1.0, 0.42), BioPart("bp_temporal", 0.55, 0.65), BioPart("bp_cerebellum", 1.0, 0.76), BioPart("bp_brainstem", 0.69, 0.92))
internal object BrainModel : SciModel("sci.bio.brain", "Beyin (loblar)", 1.2, 1.0, "beyin, lob, beyincik, omurilik soğanı, sinir sistemi, anatomi") {
    override val defs = organDefs(BRAIN, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.2, 1.0, BRAIN); brainArt(organArt(p, v, o)); organLabels(p, v, 1.2, 1.0, o) }
}

private val DIGEST: List<BioPart> = listOf(BioPart("bp_esophagus", 0.42, 0.12), BioPart("bp_liver", 0.25, 0.32), BioPart("bp_stomach", 0.67, 0.38), BioPart("bp_gallbladder", 0.285, 0.46), BioPart("bp_pancreas", 0.66, 0.5), BioPart("bp_duodenum", 0.34, 0.56), BioPart("bp_small_intestine", 0.5, 0.73), BioPart("bp_large_intestine", 0.75, 0.8), BioPart("bp_appendix", 0.28, 0.997), BioPart("bp_rectum", 0.465, 1.05))
internal object DigestiveModel : SciModel("sci.bio.digestive", "Sindirim sistemi", 0.85, 1.1, "mide, bağırsak, karaciğer, yemek borusu, pankreas, sindirim, safra kesesi, apandis") {
    override val defs = organDefs(DIGEST, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 10.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.85, 1.1, DIGEST); digestiveArt(organArt(p, v, o), pick(v.time == null, -1.0, md(tm(v), 10.0) / 10)); organLabels(p, v, 0.85, 1.1, o) }
}

private val SKELETON: List<BioPart> = listOf(BioPart("bp_skull", 0.25, 0.03), BioPart("bp_mandible", 0.27, 0.168), BioPart("bp_clavicle", 0.33, 0.24), BioPart("bp_scapula", 0.355, 0.285), BioPart("bp_sternum", 0.25, 0.33), BioPart("bp_humerus", 0.393, 0.34), BioPart("bp_rib", 0.345, 0.39), BioPart("bp_spine", 0.25, 0.5), BioPart("bp_radius", 0.427, 0.51), BioPart("bp_ulna", 0.409, 0.53), BioPart("bp_pelvis_bone", 0.35, 0.56), BioPart("bp_hand", 0.435, 0.63), BioPart("bp_femur", 0.338, 0.75), BioPart("bp_patella", 0.323, 0.866), BioPart("bp_tibia", 0.32, 0.98), BioPart("bp_fibula", 0.34, 1.02), BioPart("bp_foot_bone", 0.34, 1.15))
internal object SkeletonModel : SciModel("sci.bio.skeleton", "İnsan iskeleti", 0.5, 1.2, "iskelet, kemik, kafatası, omurga, kaburga, destek ve hareket") {
    override val defs = organDefs(SKELETON, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.5, 1.2, SKELETON); skeletonArt(organArt(p, v, o)); organLabels(p, v, 0.5, 1.2, o) }
}

private val SCOPE: List<BioPart> = listOf(BioPart("bp_ocular", 0.29, 0.09), BioPart("bp_tube", 0.29, 0.28), BioPart("bp_nosepiece", 0.33, 0.4), BioPart("bp_arm", 0.65, 0.42), BioPart("bp_objective", 0.29, 0.48), BioPart("bp_coarse", 0.665, 0.5), BioPart("bp_fine", 0.625, 0.525), BioPart("bp_slide", 0.39, 0.557), BioPart("bp_stage", 0.53, 0.585), BioPart("bp_condenser", 0.31, 0.63), BioPart("bp_light", 0.34, 0.87), BioPart("bp_foot", 0.62, 0.94))
internal object MicroscopePartsModel : SciModel("sci.bio.microscope", "Işık mikroskobu", 0.8, 1.0, "mikroskop, oküler, objektif, lam, büyütme, laboratuvar") {
    override val defs = organDefs(SCOPE, "")
    override fun shown(d: ParamDef, v: ParamValues): Boolean = organShown(d.key, v)
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 0.8, 1.0, SCOPE); microscopeArt(organArt(p, v, o)); organLabels(p, v, 0.8, 1.0, o) }
}

private val FLOWER: List<BioPart> = listOf(BioPart("bp_petal", 0.8, 0.3), BioPart("bp_stigma", 0.52, 0.3), BioPart("bp_anther", 0.31, 0.38), BioPart("bp_style", 0.5, 0.45), BioPart("bp_filament", 0.4, 0.52), BioPart("bp_ovary", 0.565, 0.66), BioPart("bp_ovule", 0.47, 0.637), BioPart("bp_sepal", 0.67, 0.62), BioPart("bp_leaf", 0.8, 0.9), BioPart("bp_stalk", 0.5, 1.05))
internal object FlowerModel : SciModel("sci.bio.flower", "Çiçeğin yapısı", 1.0, 1.1, "çiçek, taç yaprak, çanak yaprak, başçık, dişicik, yumurtalık, tozlaşma, bitki") {
    override val defs = organDefs(FLOWER, "") + listOf(numP("open", "%", "Çiçeğin açıklığı", 100.0, 0.0, 100.0, 10.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key == "open" || organShown(d.key, v)
    override fun motionPeriod(v: ParamValues): Double? = 6.0
    override fun paint(p: Pen, v: ParamValues) { val o = organBox(p, v, 1.0, 1.1, FLOWER); flowerArt(organArt(p, v, o), if (v.time == null) v["open"] / 100 else (1 - cos(PI * tm(v) / 3)) / 2); organLabels(p, v, 1.0, 1.1, o) }
}

internal val SCI_ORGANS: List<ParamModel> = listOf(
    AnimalCellModel, PlantCellModel, MitochondrionModel, BacteriumModel, VirusModel, BloodCellsModel, NeuronModel, DnaModel, HeartModel, LungsModel, EyeSectionModel, ToothModel,
    KidneyModel, BrainModel, DigestiveModel, SkeletonModel, MicroscopePartsModel, FlowerModel,
)
