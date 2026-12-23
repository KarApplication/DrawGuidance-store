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


// v64 K13 (biyoloji B1): organ illüstrasyonları (kalp, akciğer, göz, DNA …). Her bölüm [Art.on] ile adlandırılır; vurgulama ve
// etiketler bu adları kullanır. Hareket değerleri 0..1 arasında dışarıdan verilir (bkz. SciOrgans).

private fun around(xy: List<Double>, cx: Double, cy: Double, fx: Double, fy: Double): List<Double> { val r = ArrayList<Double>(); for (i in span(xy.size / 2)) { r.add(cx + (xy[2 * i] - cx) * fx); r.add(cy + (xy[2 * i + 1] - cy) * fy) }; return r }
private const val VEIN: String = "#4C74BE"
private const val ARTERY: String = "#D8433F"
private const val VALVE: String = "#F8E6CB"
private const val BONE: String = "#EFE3C6"

/** Yarım ay kapakçık (iki yaprak): [o] açıklık, [rot] damarın yönü. */
private fun cusps(a: Art, x: Double, y: Double, r: Double, rot: Double, o: Double) { for (s in listOf(-1.0, 1.0)) { val tip = s * r * mix(0.05, 0.85, o); a.cord(put(listOf(s * r, 0.0, s * r * 0.8, r * mix(0.5, -0.5, o), tip, -r * mix(0.05, 1.1, o)), x, y, 1.0, rot), r * 0.13, r * 0.07, VALVE) } }
/**
 * Kalp. [out] dış görünüm; [sv] karıncık, [sa] kulakçık kasılması; [av] kulakçık–karıncık, [sl] yarım ay kapakçıkların açıklığı.
 */
internal fun heartArt(a: Art, out: Boolean, sv: Double, sa: Double, av: Double, sl: Double) {
    val z = 1 - 0.03 * sv
    a.on("bp_pulm_vein"); for (l in listOf(listOf(0.72, 0.475, 0.86, 0.46, 0.985, 0.42), listOf(0.72, 0.545, 0.86, 0.56, 0.985, 0.58), listOf(0.3, 0.5, 0.14, 0.485, 0.015, 0.455), listOf(0.3, 0.57, 0.14, 0.585, 0.015, 0.6))) { a.tube(l, 0.03, 0.025, ARTERY, false) }
    a.on("bp_pulm_artery"); a.tube(listOf(0.6, 0.3, 0.42, 0.295, 0.22, 0.31, 0.12, 0.3, 0.015, 0.25), 0.042, 0.026, VEIN, false); a.tube(listOf(0.17, 0.315, 0.1, 0.35, 0.015, 0.37), 0.027, 0.02, VEIN, false)
    a.on("bp_inf_vena"); a.tube(listOf(0.285, 0.78, 0.275, 0.95, 0.275, 1.095), 0.052, 0.05, VEIN, false)
    a.on("bp_aorta"); a.tube(listOf(0.6, 0.15, 0.585, 0.08, 0.56, 0.005), 0.025, 0.019, ARTERY, false); a.tube(listOf(0.675, 0.12, 0.68, 0.06, 0.675, 0.005), 0.02, 0.016, ARTERY, false); a.tube(listOf(0.745, 0.14, 0.77, 0.08, 0.8, 0.01), 0.021, 0.017, ARTERY, false)
    a.tube(listOf(0.565, 0.62, 0.54, 0.48, 0.515, 0.34, 0.54, 0.21, 0.63, 0.135, 0.73, 0.145, 0.8, 0.225, 0.825, 0.34, 0.83, 0.47), 0.066, 0.05, ARTERY, false)
    a.on("bp_sup_vena"); a.tube(listOf(0.28, 0.005, 0.275, 0.2, 0.285, 0.46), 0.052, 0.056, VEIN, false)
    a.on("bp_heart_muscle"); val wall = around(listOf(0.235, 0.405, 0.15, 0.47, 0.11, 0.58, 0.13, 0.7, 0.2, 0.82, 0.32, 0.92, 0.47, 1.0, 0.61, 1.06, 0.72, 1.045, 0.83, 0.94, 0.9, 0.78, 0.915, 0.62, 0.885, 0.49, 0.8, 0.41, 0.67, 0.385, 0.55, 0.4, 0.43, 0.41, 0.33, 0.385), 0.52, 0.45, z, z)
    a.blob(wall, "#BF4A45", 0.075)
    if (out) {
        // dış yüz: kulakçık çıkıntıları, yağ dokusu, koroner damarlar
        a.on("bp_right_atrium"); a.blob(listOf(0.2, 0.44, 0.13, 0.53, 0.14, 0.65, 0.23, 0.7, 0.35, 0.63, 0.43, 0.5, 0.37, 0.43, 0.28, 0.42), "#B5524E", 0.05); a.on("bp_left_atrium"); a.blob(listOf(0.68, 0.41, 0.66, 0.48, 0.74, 0.53, 0.84, 0.54, 0.885, 0.5, 0.82, 0.42), "#B5524E", 0.035)
        a.on("bp_heart_muscle"); for (i in span(26)) { val x = 0.3 + 0.5 * noise(i, 1.0); val y = 0.62 + 0.34 * noise(i, 2.0); if (y < 0.82 + 0.3 * (x - 0.3) && x < 0.8 - 1.1 * max(y - 0.76, 0.0)) { a.line(listOf(x, y, x + 0.03, y + 0.045, x + 0.045, y + 0.1), "#A33B38", 0.8) } }
        for (l in listOf(listOf(0.42, 0.44, 0.37, 0.53, 0.29, 0.66, 0.24, 0.74), listOf(0.54, 0.44, 0.545, 0.6, 0.57, 0.8, 0.61, 0.98), listOf(0.58, 0.47, 0.7, 0.53, 0.86, 0.565))) { a.cord(l, 0.024, 0.01, "#F0CF7A") }
        a.on("bp_coronary"); for (l in listOf(listOf(0.44, 0.44, 0.38, 0.53, 0.3, 0.66, 0.245, 0.75), listOf(0.33, 0.62, 0.36, 0.74, 0.42, 0.86), listOf(0.27, 0.71, 0.3, 0.8, 0.36, 0.88), listOf(0.545, 0.43, 0.555, 0.6, 0.58, 0.8, 0.62, 0.99), listOf(0.56, 0.62, 0.64, 0.72, 0.7, 0.86), listOf(0.57, 0.74, 0.5, 0.82, 0.47, 0.92), listOf(0.58, 0.46, 0.7, 0.525, 0.87, 0.57), listOf(0.72, 0.535, 0.77, 0.66, 0.79, 0.8), listOf(0.6, 0.86, 0.66, 0.92, 0.7, 0.98))) { a.cord(l, 0.0125, 0.004, "#8E1B1B"); a.cord(l, 0.008, 0.002, "#E8453C") }
        for (l in listOf(listOf(0.575, 0.5, 0.59, 0.66, 0.615, 0.82, 0.65, 0.98), listOf(0.6, 0.7, 0.68, 0.78, 0.75, 0.9), listOf(0.62, 0.5, 0.74, 0.565, 0.88, 0.6))) { a.cord(l, 0.008, 0.003, "#3F62A8") }
    } else {
        a.on("bp_heart_muscle"); for (i in span(34)) { val an = rd(-10 + 200 * i.toDouble() / 33); val q = 0.045 + 0.02 * noise(i, 3.0); val x = 0.55 + 0.335 * cos(an); val y = 0.6 + 0.4 * sin(an); if (x > 0.62 || y > 0.9) { a.line(listOf(x, y, x - q * cos(an - 0.5), y - q * sin(an - 0.5)), "#9E3834", 0.8) } }
        for (i in span(9)) { val y = 0.7 + 0.03 * i.toDouble(); a.line(listOf(0.545 + 0.004 * i.toDouble(), y, 0.565 + 0.004 * i.toDouble(), y + 0.02, 0.585 + 0.002 * i.toDouble(), y + 0.015), "#9E3834", 0.8) }
        a.on("bp_coronary"); for (l in listOf(listOf(0.878, 0.545, 0.018), listOf(0.143, 0.62, 0.016), listOf(0.56, 0.985, 0.011))) { a.hollow(ring(l[0], l[1], l[2], l[2], 0.0, 18), "#D8433F", 0.007, 2, 1.2); a.flat(ring(l[0] - l[2] * 0.4, l[1] + l[2] * 2, l[2] * 0.75, l[2] * 0.75, 0.0, 14), "#4F74C4", 1.0) }
        val fa = 1 - 0.16 * sa; val fv = 1 - 0.24 * sv
        a.on("bp_right_atrium"); a.cave(around(listOf(0.215, 0.465, 0.17, 0.555, 0.195, 0.65, 0.28, 0.69, 0.375, 0.665, 0.415, 0.57, 0.39, 0.475, 0.3, 0.435), 0.29, 0.56, fa, fa), "#6E8FD0", 0.045)
        a.on("bp_left_atrium"); a.cave(around(listOf(0.625, 0.455, 0.605, 0.53, 0.645, 0.6, 0.725, 0.63, 0.81, 0.6, 0.845, 0.525, 0.805, 0.455, 0.71, 0.43), 0.725, 0.53, fa, fa), "#E9746C", 0.045)
        a.on("bp_right_ventricle"); a.cave(around(listOf(0.225, 0.71, 0.24, 0.79, 0.32, 0.875, 0.43, 0.94, 0.525, 0.965, 0.535, 0.89, 0.505, 0.78, 0.49, 0.67, 0.49, 0.56, 0.425, 0.555, 0.42, 0.65, 0.385, 0.705, 0.3, 0.715), 0.42, 0.78, fv, fv), "#6E8FD0", 0.045)
        a.on("bp_left_ventricle"); a.cave(around(listOf(0.62, 0.665, 0.6, 0.75, 0.6, 0.87, 0.64, 0.97, 0.695, 0.975, 0.765, 0.89, 0.81, 0.77, 0.815, 0.67, 0.73, 0.64, 0.62, 0.6, 0.6, 0.54, 0.54, 0.56, 0.56, 0.64), 0.69, 0.8, fv, fv), "#E9746C", 0.045)
        for (s in span(2)) { a.on(sel(s == 0, "bp_right_ventricle", "bp_left_ventricle")); a.flat(if (s == 0) listOf(0.248, 0.655, 0.378, 0.65, 0.39, 0.735, 0.24, 0.745) else listOf(0.658, 0.6, 0.795, 0.595, 0.803, 0.685, 0.645, 0.685), sel(s == 0, "#4F5985", "#9A4A46"), 0.0) }
        // et sütunları ve papiller kaslar
        for (i in span(7)) { a.on(sel(i < 4, "bp_right_ventricle", "bp_left_ventricle")); val l = listOf(0.3, 0.85, 0.36, 0.89, 0.42, 0.925, 0.47, 0.94, 0.64, 0.95, 0.7, 0.955, 0.745, 0.9); val x = l[2 * i]; val y = l[2 * i + 1]; a.cord(listOf(x, y, x + 0.012, y - 0.03, x + 0.006, y - 0.055), 0.009, 0.003, "#A8504F") }
        val rx = listOf(0.33, 0.43); val ry = listOf(0.855, 0.89); val lx = listOf(0.655, 0.755); val ly = listOf(0.9, 0.85)
        // üçlü kapakçık ve ikili (mitral) kapakçık: yapraklar, kirişçikler
        for (s in span(2)) {
            a.on(sel(s == 0, "bp_right_ventricle", "bp_left_ventricle")); for (i in span(2)) { val x = pick(s == 0, rx[i], lx[i]); val y = pick(s == 0, ry[i], ly[i]); a.blob(listOf(x - 0.022, y + 0.045, x - 0.012, y, x, y - 0.035 + 0.02 * sv, x + 0.012, y, x + 0.022, y + 0.045), "#C0504C", 0.012) }
            a.on("bp_heart_valve"); val hx = if (s == 0) listOf(0.232, 0.392) else listOf(0.64, 0.808); val hy = if (s == 0) listOf(0.702, 0.695) else listOf(0.648, 0.65); val mx = (hx[0] + hx[1]) / 2; val my = pick(s == 0, 0.738, 0.692)
            for (i in span(2)) { val e = pick(i == 0, -1.0, 1.0); val tx = mx + e * mix(0.004, 0.045, av); val ty = my + 0.055 * av; val px = pick(s == 0, rx[i], lx[i]); val py = pick(s == 0, ry[i], ly[i]) - 0.032 + 0.02 * sv; for (j in span(3)) { a.poly(listOf(mix(hx[i], tx, 0.55 + 0.22 * j.toDouble()), mix(hy[i], ty, 0.55 + 0.22 * j.toDouble()), px + 0.004 * (j.toDouble() - 1), py), "#FFF6E6", 0.8) }; a.cord(listOf(hx[i], hy[i], mix(hx[i], tx, 0.5), mix(hy[i], ty, 0.5) + 0.012, tx, ty), 0.0095, 0.005, VALVE) }
        }
        cusps(a, 0.57, 0.555, 0.045, 8.0, sl)
        a.on("bp_pulm_artery")
    }
    a.on("bp_pulm_artery"); a.tube(listOf(0.455, pick(out, 0.5, 0.575), 0.455, 0.46, 0.5, 0.35, 0.6, 0.295, 0.78, 0.275, 0.985, 0.235), 0.058, 0.03, VEIN, false); a.tube(listOf(0.8, 0.28, 0.9, 0.31, 0.985, 0.345), 0.026, 0.02, VEIN, false)
    if (!out) { a.on("bp_heart_valve"); cusps(a, 0.456, 0.545, 0.045, 0.0, sl); a.on("flow"); if (a.mark == "" || a.mark == "mark_none") { a.arrow(0.29, 0.5, 0.3, 0.62, "#FFFFFF"); a.arrow(0.725, 0.47, 0.725, 0.58, "#FFFFFF"); a.arrow(0.44, 0.82, 0.455, 0.66, "#FFFFFF"); a.arrow(0.68, 0.86, 0.62, 0.7, "#FFFFFF") } }
}

/** Dallanan bronş ağacı. */
private fun airway(a: Art, x: Double, y: Double, ang: Double, len: Double, r: Double, depth: Int, seed: Double) {
    val ex = x + len * cos(rd(ang)); val ey = y + len * sin(rd(ang)); val w = (noise(depth * 7 + 3, seed) - 0.5) * len * 0.35; a.cord(listOf(x, y, (x + ex) / 2 - w * sin(rd(ang)), (y + ey) / 2 + w * cos(rd(ang)), ex, ey), r, r * 0.7, mixC("#F2D5C8", "#B4495A", 0.18 * (4 - depth).toDouble()))
    if (depth > 0) { val s1 = 20 + 18 * noise(depth, seed + 0.3); val s2 = 22 + 20 * noise(depth, seed + 0.7); airway(a, ex, ey, ang - s1, len * 0.72, r * 0.68, depth - 1, seed + 1.31); airway(a, ex, ey, ang + s2, len * 0.68, r * 0.66, depth - 1, seed + 2.17) } else { a.dot(ex, ey, r * 1.5, "#F0A9AE") }
}
/** Akciğerler. [b] soluk alma (0..1): göğüs genişler, diyafram iner. */
internal fun lungsArt(a: Art, b: Double, dia: Boolean) {
    val fx = 1 + 0.07 * b; val fy = 1 + 0.045 * b; val pink = "#E58C92"
    val dy = 0.03 * b; if (dia) { a.on("bp_diaphragm"); a.body(cat(listOf(0.06, 0.99, 0.12, 0.92 + dy * 0.6, 0.27, 0.875 + dy, 0.44, 0.915 + dy, 0.55, 0.935 + dy * 0.6, 0.68, 0.905 + dy, 0.84, 0.885 + dy, 0.98, 0.93 + dy * 0.6, 1.04, 0.99, 0.95, 0.975 + dy * 0.5, 0.83, 0.93 + dy, 0.68, 0.95 + dy, 0.55, 0.975 + dy * 0.5, 0.43, 0.955 + dy, 0.27, 0.92 + dy, 0.13, 0.965 + dy * 0.5), true, 6), "#B5524E", 0.016, 3, 1.0) }
    val r3 = listOf(0.16, 0.6, 0.12, 0.74, 0.1, 0.865, 0.17, 0.885, 0.28, 0.845, 0.39, 0.85, 0.475, 0.885, 0.49, 0.76, 0.485, 0.62, 0.36, 0.56, 0.24, 0.56); val r2 = listOf(0.17, 0.49, 0.145, 0.61, 0.2, 0.68, 0.31, 0.745, 0.4, 0.765, 0.47, 0.7, 0.485, 0.58, 0.48, 0.47, 0.34, 0.45); val r1 = listOf(0.425, 0.115, 0.345, 0.14, 0.265, 0.235, 0.205, 0.37, 0.165, 0.505, 0.27, 0.5, 0.38, 0.475, 0.48, 0.47, 0.49, 0.33, 0.475, 0.2)
    val l2 = listOf(0.945, 0.58, 0.985, 0.74, 1.0, 0.865, 0.93, 0.885, 0.82, 0.85, 0.735, 0.86, 0.7, 0.81, 0.725, 0.73, 0.695, 0.64, 0.66, 0.54, 0.78, 0.45); val l1 = listOf(0.675, 0.115, 0.755, 0.14, 0.835, 0.235, 0.895, 0.37, 0.935, 0.5, 0.95, 0.63, 0.88, 0.615, 0.79, 0.63, 0.73, 0.69, 0.68, 0.665, 0.635, 0.59, 0.612, 0.45, 0.61, 0.3, 0.63, 0.19)
    for (i in span(3)) { a.on(sel(i == 2, "bp_right_lung", "bp_lobe")); a.blob(around(if (i == 0) r3 else if (i == 1) r2 else r1, 0.5, 0.12, fx, fy), mixC(pink, "#C9666F", 0.12 * i.toDouble()), 0.06) }
    a.on("bp_lobe"); a.blob(around(l2, 0.6, 0.12, fx, fy), pink, 0.055); a.on("bp_left_lung"); a.blob(around(l1, 0.6, 0.12, fx, fy), mixC(pink, "#C9666F", 0.1), 0.06)
    // yüzeydeki lopçuk dokusu
    a.on("bp_right_lung"); for (i in span(110)) { val s = i % 2; val t = noise(i, 5.0); val y = 0.22 + 0.6 * noise(i, 6.0); val e = 0.3 * sqrt(max(1 - pw((0.86 - y) / 0.8, 2.0), 0.0)); val x = pick(s == 0, 0.47 - (0.03 + 0.85 * t) * e, 0.66 + (0.1 + 0.8 * t) * e); a.dot(0.55 + (x - 0.55) * fx, 0.12 + (y - 0.12) * fy, 0.0034, "#D27C85") }
    a.on("bp_bronchiole"); val q = listOf(-68.0, -32.0, 8.0, 48.0); for (i in span(4)) { airway(a, 0.55 - 0.15 * fx, 0.47, 180 - q[i], 0.076 * fx, 0.0125, 4, i.toDouble()); airway(a, 0.55 + 0.15 * fx, 0.47, q[i] + pick(i == 3, 8.0, 0.0), 0.076 * fx, 0.0125, 4, 10 + i.toDouble()) }
    a.on("bp_bronchus"); a.tube(listOf(0.545, 0.31, 0.49, 0.375, 0.55 - 0.15 * fx, 0.475), 0.03, 0.021, "#EED3C2", true); a.tube(listOf(0.555, 0.31, 0.62, 0.38, 0.55 + 0.15 * fx, 0.475), 0.027, 0.02, "#EED3C2", true); for (i in span(4)) { for (s in listOf(-1.0, 1.0)) { val u = 0.25 + 0.2 * i.toDouble(); val x = 0.55 + s * 0.15 * fx * u; val y = 0.325 + 0.15 * u; a.line(listOf(x - 0.016, y - s * 0.012 + 0.004, x + 0.002 * s, y + 0.012, x + 0.018, y + s * 0.012), "#C99F88", 1.5) } }
    a.on("bp_trachea"); a.tube(listOf(0.55, 0.01, 0.55, 0.17, 0.55, 0.335), 0.042, 0.04, "#F0D9CB", false); for (i in span(9)) { val y = 0.03 + 0.034 * i.toDouble(); a.body(cat(listOf(0.511, y, 0.53, y + 0.009, 0.55, y + 0.011, 0.57, y + 0.009, 0.589, y, 0.589, y + 0.014, 0.57, y + 0.024, 0.55, y + 0.026, 0.53, y + 0.024, 0.511, y + 0.014), true, 3), "#DDE6EC", 0.006, 2, 0.8) }
}

/** İki yarıçap arasındaki kuşak ([a0]..[a1] derece). */
private fun band(cx: Double, cy: Double, r0: Double, r1: Double, a0: Double, a1: Double, n: Int): List<Double> { val r = ArrayList<Double>(); for (i in span(n + 1)) { val t = rd(mix(a0, a1, i.toDouble() / n.toDouble())); r.add(cx + r1 * cos(t)); r.add(cy + r1 * sin(t)) }; for (i in span(n + 1)) { val t = rd(mix(a1, a0, i.toDouble() / n.toDouble())); r.add(cx + r0 * cos(t)); r.add(cy + r0 * sin(t)) }; return r }
/** Göz kesiti. [pu] göz bebeğinin yarı açıklığı, [acc] merceğin kabarması (yakına uyum). */
internal fun eyeArt(a: Art, pu: Double, acc: Double) {
    val cx = 0.7; val cy = 0.5
    a.on("bp_eye_muscle"); for (s in listOf(-1.0, 1.0)) { val m = listOf(0.52, 0.5 + s * 0.335, 0.7, 0.5 + s * 0.405, 0.95, 0.5 + s * 0.36, 1.27, 0.5 + s * 0.2); a.tube(m, 0.032, 0.026, "#C4544F", false); for (i in span(3)) { val o = 0.012 * (i.toDouble() - 1); a.line(listOf(0.56, 0.5 + s * 0.35 + o, 0.72, 0.5 + s * 0.402 + o, 0.95, 0.5 + s * 0.358 + o, 1.25, 0.5 + s * 0.21 + o), "#9E3834", 0.8) } }
    a.on("bp_optic_nerve"); a.tube(listOf(1.0, 0.575, 1.12, 0.6, 1.285, 0.63), 0.062, 0.058, "#EFD9A0", false); a.cord(listOf(1.02, 0.575, 1.14, 0.598, 1.285, 0.624), 0.036, 0.034, "#F7E9BF"); a.cord(listOf(1.0, 0.566, 1.13, 0.588, 1.285, 0.614), 0.007, 0.007, "#D8433F"); a.cord(listOf(1.0, 0.584, 1.13, 0.608, 1.285, 0.634), 0.007, 0.007, "#4C74BE")
    a.on("bp_cornea"); a.body(ring(0.452, cy, 0.196, 0.196, 0.0, 48), "#CFE6F2", 0.02, 2, 1.2)
    a.on("bp_sclera"); a.body(ring(cx, cy, 0.375, 0.375, 0.0, 72), "#F4EFE6", 0.028, 3, 1.2)
    // ön oda (kornea ile iris arası)
    a.on("bp_cornea"); a.flat(band(0.452, cy, 0.178, 0.196, 118.0, 242.0, 24), "#BFDDEE", 0.8); a.on("bp_aqueous"); val aq = ArrayList<Double>(); for (i in span(25)) { val t = rd(116 + 128 * i.toDouble() / 24); aq.add(0.452 + 0.178 * cos(t)); aq.add(cy + 0.178 * sin(t)) }; aq.add(0.44); aq.add(0.36); aq.add(0.44); aq.add(0.64); a.flat(aq, "#E2F2FA", 0.0); a.glass(ring(0.318, 0.42, 0.012, 0.05, 18.0, 16), "#FFFFFF", 0.8)
    a.on("bp_choroid"); a.flat(band(cx, cy, 0.327, 0.35, -139.0, 139.0, 60), "#8A2F2B", 0.6); a.on("bp_retina"); a.flat(band(cx, cy, 0.303, 0.327, -134.0, 134.0, 60), "#F0A35E", 0.6); a.flat(band(cx, cy, 0.303, 0.309, -134.0, 134.0, 60), "#F8CE93", 0.0)
    a.on("bp_vitreous"); val vi = ArrayList<Double>(); for (i in span(49)) { val t = rd(-134 + 268 * i.toDouble() / 48); vi.add(cx + 0.303 * cos(t)); vi.add(cy + 0.303 * sin(t)) }; vi.add(0.53); vi.add(0.63); vi.add(0.545); vi.add(0.5); vi.add(0.53); vi.add(0.37); a.flat(vi, "#CFE5F0", 0.6); for (i in span(4)) { val q = inset(vi, 0.03 * (i.toDouble() + 1), -0.008 * i.toDouble(), -0.01 * i.toDouble()); if (q.size > 10) { a.flat(q, mixC("#CFE5F0", "#FFFFFF", 0.2 * (i.toDouble() + 1)), 0.0) } }; a.flat(band(0.62, cy, 0.0, 0.0, 0.0, 1.0, 1), "#FFFFFF", 0.0)
    // ağ tabaka damarları ve kör nokta
    a.on("bp_retina"); for (s in listOf(-1.0, 1.0)) { for (j in span(2)) { val l = ArrayList<Double>(); for (i in span(9)) { val t = rd(13 + s * (6 + 13 * i.toDouble()) + 1.5 * j.toDouble()); val r = 0.296 - 0.012 * j.toDouble() - 0.006 * sin(i.toDouble() * 1.7); l.add(cx + r * cos(t)); l.add(cy + r * sin(t)) }; a.cord(l, 0.005, 0.0018, sel(j == 0, "#C8322E", "#4C74BE")) } }; a.on("bp_blind_spot"); a.ball(cx + 0.3 * cos(rd(13.0)), cy + 0.3 * sin(rd(13.0)), 0.012, 0.03, 13.0, "#FBE7BE"); a.on("bp_macula"); a.ball(cx + 0.306 * cos(rd(-6.0)), cy + 0.306 * sin(rd(-6.0)), 0.011, 0.024, -6.0, "#F2C230")
    for (s in listOf(-1.0, 1.0)) {
        a.on("bp_ciliary"); a.body(cat(listOf(0.445, cy + s * 0.285, 0.52, cy + s * 0.262, 0.5, cy + s * 0.215, 0.478, cy + s * 0.19, 0.45, cy + s * 0.185, 0.42, cy + s * 0.21, 0.41, cy + s * 0.25), true, 5), "#9A4B3C", 0.02, 3, 1.0); for (i in span(5)) { val t = i.toDouble() / 4; a.ball(mix(0.446, 0.503, t), cy + s * mix(0.184, 0.22, t), 0.009, 0.012, 0.0, "#B5604E") }
        a.on("bp_zonule"); for (i in span(6)) { val t = i.toDouble() / 5; a.poly(listOf(mix(0.45, 0.503, t), cy + s * mix(0.178, 0.212, t), mix(0.462, 0.505, t), cy + s * mix(0.118, 0.112, t) * (1 - 0.06 * acc)), "#B9C7CF", 0.8) }
        a.on("bp_iris"); val ir = cat(listOf(0.425, cy + s * 0.198, 0.405, cy + s * 0.13, 0.4, cy + s * (pu + 0.012), 0.408, cy + s * pu, 0.42, cy + s * (pu + 0.008), 0.43, cy + s * 0.12, 0.442, cy + s * 0.192), true, 5); a.body(ir, "#3E7CA6", 0.01, 3, 1.0); for (i in span(6)) { val y = cy + s * mix(pu + 0.015, 0.185, i.toDouble() / 5); a.line(listOf(0.404 + 0.002 * i.toDouble(), y, 0.415 + 0.002 * i.toDouble(), y + s * 0.004), "#1F4A68", 0.9) }
    }
    a.on("bp_lens"); val rx = 0.05 + 0.014 * acc; val ry = 0.125 - 0.008 * acc; a.body(ring(0.485, cy, rx, ry, 0.0, 36), "#F3E3A8", 0.04, 4, 1.2); for (i in span(2)) { a.line(ring(0.485, cy, rx * (0.75 - 0.28 * i.toDouble()), ry * (0.78 - 0.26 * i.toDouble()), 0.0, 24), "#D6C27C", 0.7) }; a.glass(ring(0.468, cy - 0.055, 0.008, 0.03, 8.0, 12), "#FFFFFF", 0.85)
}

/** DNA çift sarmalı: [ph] dönme (radyan). Şeritler derinliğe göre ışıklanır; bazlar iki renkli çubuk. */
internal fun dnaArt(a: Art, ph: Double) {
    val cx = 0.31; val amp = 0.19; val y0 = 0.035; val y1 = 0.965; val per = 0.465; val n = 92; val cs = listOf("#E4572E", "#F3B61F", "#3BAA5C", "#3A86D8")
    for (pass in span(3)) {
        if (pass == 1) {
            for (i in span(26)) {
                val y = 0.055 + 0.0355 * i.toDouble(); val f = 2 * PI * (y - y0) / per + ph; val x1 = cx + amp * sin(f); val x2 = cx - amp * sin(f); val z = abs(cos(f)); if (abs(x1 - x2) > 0.03) {
                    val kind = (i * 7 + i / 3) % 4; val c1 = cs[kind]; val c2 = cs[(kind / 2) * 2 + 1 - kind % 2]; val m = (x1 + x2) / 2; val g = 0.006 * pick(x1 > x2, 1.0, -1.0); val r = 0.0098; a.on("bp_base_pair")
                    for (s in span(2)) { val xa = pick(s == 0, x1, x2); val xb = m + pick(s == 0, g, -g); val c = sel(s == 0, c1, c2); a.flat(pipe(listOf(xa, y, xb, y), r, r, true, 0.0), mixC(c, "#24060F", 0.28 + 0.1 * z), 0.0); a.flat(pipe(listOf(xa, y, xb, y), r, r, true, 0.34), c, 0.0); a.flat(pipe(listOf(xa, y - 0.003, xb, y - 0.003), r * 0.3, r * 0.3, true, 0.0), mixC(c, "#FFFFFF", 0.5), 0.0) }
                    a.on("bp_h_bond"); for (j in span(if (kind < 2) 2 else 3)) { a.dot(m, y + 0.0055 * (j.toDouble() - pick(kind < 2, 0.5, 1.0)), 0.0018, "#37474F") }
                } }
        } else {
            for (s in listOf(1.0, -1.0)) {
                a.on("bp_backbone"); for (i in span(n)) {
                    val ya = y0 + (y1 - y0) * i.toDouble() / n.toDouble(); val yb = y0 + (y1 - y0) * (i.toDouble() + 1.25) / n.toDouble(); val fa = 2 * PI * (ya - y0) / per + ph; val fb = 2 * PI * (yb - y0) / per + ph; val d = s * cos(fa)
                    if ((d > 0) == (pass == 2)) {
                        val xa = cx + s * amp * sin(fa); val xb = cx + s * amp * sin(fb); val c = sel(s > 0, "#5566C9", "#8E5BC0"); val w = 0.021 + 0.004 * d; val base = mixC(c, "#1A1030", sc(0.34 - 0.34 * d, 0.0, 0.62)); a.flat(listOf(xa, ya - w, xb, yb - w, xb, yb + w, xa, ya + w), base, 0.0); a.flat(listOf(xa, ya - w, xb, yb - w, xb, yb - w * 0.35, xa, ya - w * 0.35), mixC(base, "#FFFFFF", 0.34), 0.0); a.flat(listOf(xa, ya + w * 0.62, xb, yb + w * 0.62, xb, yb + w, xa, ya + w), mixC(base, "#000000", 0.3), 0.0)
                    } }
                for (i in span(26)) { val y = 0.055 + 0.0355 * i.toDouble(); val f = 2 * PI * (y - y0) / per + ph; if ((s * cos(f) > 0) == (pass == 2)) { a.on("bp_phosphate"); a.ball(cx + s * amp * sin(f), y, 0.0125, 0.0125, 0.0, sel(pass == 2, "#F6C445", "#B08A3A")) } }
            }
        }
    }
}

/** Uzun kemik: iki ucu boğumlu; [w] gövde yarı kalınlığı, [h] uç yarı kalınlığı. */
internal fun boneArt(a: Art, x1: Double, y1: Double, x2: Double, y2: Double, w: Double, h: Double) {
    val l = max(hypot(x2 - x1, y2 - y1), 1e-6); val rot = dg(atan2(y2 - y1, x2 - x1)); val q = listOf(0.0, -h * 0.25, h * 0.15, -h * 0.95, h * 0.95, -h, h * 1.9, -w * 1.35, l * 0.35, -w, l * 0.65, -w, l - h * 1.9, -w * 1.35, l - h * 0.95, -h, l - h * 0.15, -h * 0.95, l, -h * 0.25, l, h * 0.25, l - h * 0.15, h * 0.95, l - h * 0.95, h, l - h * 1.9, w * 1.35, l * 0.65, w, l * 0.35, w, h * 1.9, w * 1.35, h * 0.95, h, h * 0.15, h * 0.95, 0.0, h * 0.25)
    a.body(cat(put(q, x1, y1, 1.0, rot), true, 3), BONE, w * 0.9, 3, 0.9)
}
/** Boğumlu boru (kalın bağırsak). */
private fun bumpy(xy: List<Double>, r: Double, amp: Double, bumps: Double): List<Double> { val n = xy.size / 2; val up = ArrayList<Double>(); val dn = ArrayList<Double>(); for (i in span(n)) { val b = max(i - 1, 0); val e = min(i + 1, n - 1); val dx = xy[2 * e] - xy[2 * b]; val dy = xy[2 * e + 1] - xy[2 * b + 1]; val l = max(hypot(dx, dy), 1e-9); val q = r + amp * abs(sin(PI * bumps * i.toDouble() / (n - 1).toDouble())); up.add(xy[2 * i] - dy / l * q); up.add(xy[2 * i + 1] + dx / l * q); dn.add(xy[2 * i] + dy / l * q); dn.add(xy[2 * i + 1] - dx / l * q) }; for (i in span(n)) { val j = n - 1 - i; up.add(dn[2 * j]); up.add(dn[2 * j + 1]) }; return up }

internal fun toothArt(a: Art) {
    a.on("bp_jaw_bone"); a.flat(listOf(0.0, 0.56, 0.75, 0.56, 0.75, 1.09, 0.0, 1.09), "#E6D2A8", 1.0); for (i in span(64)) { val x = 0.02 + 0.71 * noise(i, 71.0); val y = 0.62 + 0.45 * noise(i, 72.0); val e = 0.17 - 0.09 * max(y - 0.75, 0.0); if (abs(x - 0.375) > e + 0.05) { a.hollow(ring(x, y, 0.013 + 0.013 * noise(i, 73.0), 0.009 + 0.009 * noise(i, 74.0), 180 * noise(i, 75.0), 10), "#C9A871", 0.006, 1, 0.5) } }
    a.on("bp_gum"); for (s in listOf(0.0, 1.0)) { val q = listOf(-0.02, 0.5, 0.05, 0.445, 0.12, 0.42, 0.175, 0.405, 0.195, 0.45, 0.2, 0.56, 0.195, 0.66, 0.12, 0.64, -0.02, 0.63); val r = ArrayList<Double>(); for (i in span(9)) { r.add(sc(pick(s == 0.0, q[2 * i], 0.75 - q[2 * i]), 0.0, 0.75)); r.add(q[2 * i + 1]) }; a.body(cat(r, true, 6), "#E2707F", 0.045, 5, 1.0) }
    a.on("bp_ligament"); val root = cat(listOf(0.175, 0.44, 0.17, 0.6, 0.185, 0.78, 0.215, 0.93, 0.25, 1.01, 0.285, 0.99, 0.31, 0.88, 0.335, 0.74, 0.375, 0.655, 0.415, 0.74, 0.44, 0.88, 0.465, 0.99, 0.5, 1.01, 0.535, 0.93, 0.565, 0.78, 0.58, 0.6, 0.575, 0.44, 0.375, 0.4), true, 6); a.flat(root, "#C9687A", 0.8); a.on("bp_cementum"); a.flat(inset(root, 0.011, 0.0, 0.0), "#C8A25E", 0.6)
    a.on("bp_dentin"); a.body(inset(root, 0.019, 0.0, 0.0), "#F0D28E", 0.05, 4, 0.0); val crown = listOf(0.165, 0.46, 0.115, 0.36, 0.1, 0.22, 0.13, 0.115, 0.21, 0.07, 0.3, 0.115, 0.375, 0.135, 0.45, 0.115, 0.54, 0.07, 0.62, 0.115, 0.65, 0.22, 0.635, 0.36, 0.585, 0.46, 0.375, 0.5)
    a.on("bp_enamel"); a.body(cat(crown, true, 7), "#E9EEF2", 0.03, 4, 1.4); for (i in span(22)) { val t = rd(168 + 204 * i.toDouble() / 21); val x = 0.375 + 0.255 * cos(t); val y = 0.33 + 0.225 * sin(t); if (abs(x - 0.375) > 0.12 && y < 0.4) { a.line(listOf(x, y, 0.375 + 0.225 * cos(t), 0.33 + 0.2 * sin(t)), "#C8D3DB", 0.6) } }
    a.on("bp_dentin"); a.body(cat(listOf(0.18, 0.465, 0.165, 0.36, 0.168, 0.25, 0.215, 0.165, 0.29, 0.19, 0.375, 0.215, 0.46, 0.19, 0.535, 0.165, 0.582, 0.25, 0.585, 0.36, 0.57, 0.465, 0.375, 0.52), true, 7), "#F0D28E", 0.04, 4, 0.9); for (i in span(26)) { val t = rd(175 + 190 * i.toDouble() / 25); a.line(listOf(0.375 + 0.2 * cos(t), 0.37 + 0.18 * sin(t), 0.375 + 0.165 * cos(t + 0.05), 0.38 + 0.14 * sin(t + 0.05), 0.375 + 0.13 * cos(t), 0.39 + 0.105 * sin(t)), "#D3AC5F", 0.6) }
    a.on("bp_pulp"); a.body(cat(listOf(0.265, 0.3, 0.31, 0.345, 0.375, 0.335, 0.44, 0.345, 0.485, 0.3, 0.505, 0.4, 0.5, 0.55, 0.505, 0.75, 0.5, 0.965, 0.487, 0.965, 0.475, 0.78, 0.455, 0.6, 0.375, 0.51, 0.295, 0.6, 0.275, 0.78, 0.263, 0.965, 0.25, 0.965, 0.245, 0.75, 0.25, 0.55, 0.245, 0.4), true, 6), "#D9596A", 0.03, 4, 1.0)
    a.on("bp_nerve_vessel"); for (s in listOf(-1.0, 1.0)) { val c = listOf("#B3141C", "#2C57B0", "#F4C430"); for (i in span(3)) { val d = 0.006 * (i.toDouble() - 1); a.cord(listOf(0.375 + s * 0.119 + d, 1.075, 0.375 + s * 0.118 + d, 0.9, 0.375 + s * 0.112 + d * 1.4, 0.72, 0.375 + s * 0.095 + d * 2, 0.56, 0.375 + s * 0.06 + d * 3, 0.45, 0.375 + s * 0.07 + d * 4, 0.36), 0.0042, 0.002, c[i]) } }
}

/** Böbrek; [out] dış görünüm, [t] süzüntünün akışı. */
internal fun kidneyArt(a: Art, out: Boolean) {
    a.on("bp_ureter"); a.tube(listOf(0.36, 0.585, 0.29, 0.68, 0.265, 0.85, 0.255, 1.09), 0.034, 0.022, "#EFCB7C", false); if (!out) { a.on("bp_renal_vein"); a.tube(listOf(0.01, 0.6, 0.2, 0.585, 0.37, 0.555), 0.042, 0.036, VEIN, false); a.on("bp_renal_artery"); a.tube(listOf(0.01, 0.475, 0.2, 0.475, 0.37, 0.5), 0.03, 0.026, ARTERY, false) }
    val o = cat(listOf(0.5, 0.055, 0.68, 0.085, 0.81, 0.23, 0.87, 0.44, 0.86, 0.66, 0.77, 0.86, 0.62, 0.985, 0.46, 0.985, 0.34, 0.91, 0.3, 0.78, 0.355, 0.67, 0.385, 0.55, 0.36, 0.44, 0.285, 0.345, 0.285, 0.2, 0.37, 0.095), true, 8)
    a.on("bp_cortex"); a.body(o, "#A8443B", if (out) 0.17 else 0.03, if (out) 9 else 3, 1.5); if (out) { a.glass(cat(listOf(0.42, 0.14, 0.56, 0.12, 0.7, 0.2, 0.69, 0.24, 0.56, 0.17, 0.44, 0.19), true, 6), "#FFFFFF", 0.3); a.on("bp_renal_vein"); a.tube(listOf(0.01, 0.6, 0.2, 0.585, 0.33, 0.56, 0.41, 0.53), 0.042, 0.03, VEIN, false); a.on("bp_renal_artery"); a.tube(listOf(0.01, 0.475, 0.2, 0.475, 0.33, 0.49, 0.41, 0.5), 0.03, 0.02, ARTERY, false); return }
    val c = inset(o, 0.03, 0.0, 0.0); a.flat(c, "#D7806F", 0.8); a.flat(inset(o, 0.05, 0.0, 0.0), "#DD8C7A", 0.0); for (i in span(110)) { val t = rd(-118 + 236 * noise(i, 81.0)); val r = 0.905 + 0.07 * noise(i, 82.0); val e = place(o, md((dg(t) + 90) / 360 * 0.98 + 0.02, 1.0)); a.dot(mix(0.45, e[0], r), mix(0.52, e[1], r), 0.0042, "#A6322B") }
    // piramitler (öz bölgesi) ve kaliksler
    val an = listOf(-104.0, -68.0, -36.0, -5.0, 26.0, 60.0, 98.0); val hx = 0.45; val hy = 0.53
    for (i in span(7)) {
        val t = an[i]; val e = listOf(0.4, 0.4, 0.385, 0.37, 0.385, 0.4, 0.4)[i]; val q = listOf(0.15, -0.012, 0.21, -0.045, 0.3, -0.086, e - 0.02, -0.088, e, -0.045, e + 0.006, 0.0, e, 0.045, e - 0.02, 0.088, 0.3, 0.086, 0.21, 0.045, 0.15, 0.012); a.on("bp_medulla"); a.body(cat(put(q, hx, hy, 0.93, t), true, 5), "#9C3A3C", 0.03, 4, 1.0); for (j in span(7)) { val s = (j.toDouble() - 3) / 3; a.line(put(listOf(0.18, s * 0.012, 0.28, s * 0.05, e - 0.012, s * 0.075), hx, hy, 0.93, t), "#6F1F28", 0.7) }
        a.on("bp_renal_vessels"); if (i < 6) { val m = (t + an[i + 1]) / 2; a.cord(put(listOf(0.09, 0.0, 0.22, 0.008, 0.37, 0.0), hx, hy, 0.93, m), 0.0085, 0.004, "#C62828"); a.cord(put(listOf(0.09, 0.016, 0.22, 0.026, 0.36, 0.016), hx, hy, 0.93, m), 0.007, 0.0035, "#3A62B0"); for (s in listOf(-1.0, 1.0)) { a.cord(put(listOf(0.365, 0.0, 0.385, s * 0.03, 0.38, s * 0.07), hx, hy, 0.93, m), 0.004, 0.002, "#C62828") } }
        a.on("bp_renal_pelvis"); a.tube(put(listOf(0.03, 0.0, 0.1, 0.0, 0.155, 0.0), hx, hy, 0.93, t), 0.024, 0.03, "#F0D08A", true)
    }
    a.on("bp_renal_pelvis"); a.blob(listOf(0.4, 0.42, 0.47, 0.41, 0.52, 0.48, 0.52, 0.57, 0.47, 0.64, 0.4, 0.64, 0.35, 0.62, 0.33, 0.585, 0.36, 0.52), "#F0D08A", 0.045); a.on("bp_ureter"); a.tube(listOf(0.385, 0.575, 0.325, 0.63, 0.285, 0.73, 0.265, 0.85), 0.036, 0.029, "#EFCB7C", true)
}

internal fun brainArt(a: Art) {
    a.on("bp_brainstem"); a.tube(listOf(0.66, 0.6, 0.69, 0.72, 0.7, 0.85, 0.69, 0.99), 0.055, 0.036, "#E2C9A6", false); a.blob(listOf(0.62, 0.7, 0.655, 0.665, 0.72, 0.68, 0.755, 0.74, 0.74, 0.81, 0.68, 0.83, 0.625, 0.79), "#E8D2B0", 0.05); for (i in span(4)) { a.line(listOf(0.635, 0.72 + 0.022 * i.toDouble(), 0.68, 0.73 + 0.022 * i.toDouble(), 0.735, 0.72 + 0.022 * i.toDouble()), "#C7A77C", 0.7) }
    a.on("bp_cerebellum"); a.blob(listOf(0.75, 0.7, 0.86, 0.655, 1.0, 0.665, 1.085, 0.73, 1.08, 0.83, 0.98, 0.9, 0.86, 0.905, 0.77, 0.85, 0.735, 0.77), "#C48BB4", 0.07); for (i in span(9)) { val u = i.toDouble() / 8; val y = mix(0.695, 0.885, u); val w = 0.155 * sqrt(max(1 - pw(2 * u - 1, 2.0) * 0.86, 0.0)); val x = 0.91 + 0.02 * sin(3 * u); a.line(listOf(x - w, y + 0.018, x - w * 0.4, y - 0.004, x + w * 0.4, y - 0.004, x + w, y + 0.016), "#8C4F7E", 1.1) }
    // loblar: ayrı renkte, kabarık yüzey
    val temporal = listOf(0.31, 0.6, 0.4, 0.545, 0.53, 0.5, 0.68, 0.475, 0.83, 0.47, 0.91, 0.52, 0.9, 0.61, 0.8, 0.675, 0.64, 0.71, 0.46, 0.725, 0.34, 0.69); val occ = listOf(0.98, 0.27, 1.07, 0.37, 1.1, 0.49, 1.06, 0.6, 0.97, 0.655, 0.88, 0.63, 0.88, 0.53, 0.895, 0.41); val par = listOf(0.6, 0.075, 0.74, 0.075, 0.88, 0.14, 0.995, 0.26, 0.95, 0.38, 0.9, 0.49, 0.8, 0.49, 0.66, 0.485, 0.52, 0.5, 0.52, 0.38, 0.565, 0.22); val fro = listOf(0.61, 0.07, 0.44, 0.065, 0.28, 0.13, 0.15, 0.27, 0.095, 0.42, 0.13, 0.54, 0.24, 0.6, 0.34, 0.6, 0.45, 0.54, 0.525, 0.48, 0.535, 0.35, 0.58, 0.2)
    a.on("bp_occipital"); a.blob(occ, "#E58F86", 0.06); a.on("bp_parietal"); a.blob(par, "#EDC06A", 0.07); a.on("bp_frontal"); a.blob(fro, "#7FB2DE", 0.08); a.on("bp_temporal"); a.blob(temporal, "#8CC48A", 0.055)
    // girus ve sulkuslar: koyu oluk, yanında ışık
    val g = listOf(
        listOf(0.16, 0.34, 0.24, 0.32, 0.29, 0.38, 0.37, 0.36, 0.43, 0.41), listOf(0.2, 0.24, 0.28, 0.25, 0.33, 0.2, 0.41, 0.23, 0.46, 0.18), listOf(0.13, 0.44, 0.2, 0.42, 0.26, 0.47, 0.34, 0.45), listOf(0.17, 0.53, 0.25, 0.52, 0.31, 0.55), listOf(0.33, 0.13, 0.38, 0.17, 0.46, 0.12, 0.53, 0.14), listOf(0.45, 0.29, 0.5, 0.33, 0.48, 0.41, 0.51, 0.46), listOf(0.36, 0.29, 0.4, 0.3), listOf(0.36, 0.5, 0.41, 0.47, 0.46, 0.5), listOf(0.24, 0.17, 0.27, 0.2), listOf(0.51, 0.2, 0.53, 0.25, 0.5, 0.28),
        listOf(0.66, 0.1, 0.65, 0.2, 0.61, 0.29, 0.59, 0.42), listOf(0.73, 0.12, 0.74, 0.2, 0.81, 0.21, 0.83, 0.28), listOf(0.67, 0.28, 0.75, 0.3, 0.79, 0.36, 0.88, 0.35), listOf(0.66, 0.38, 0.72, 0.41, 0.78, 0.44, 0.85, 0.42), listOf(0.87, 0.19, 0.89, 0.26, 0.95, 0.29), listOf(0.69, 0.22, 0.69, 0.25),
        listOf(0.97, 0.36, 1.02, 0.4, 1.06, 0.38), listOf(0.93, 0.44, 0.99, 0.47, 1.07, 0.47), listOf(0.92, 0.53, 0.98, 0.55, 1.05, 0.54), listOf(0.93, 0.6, 0.98, 0.62),
        listOf(0.4, 0.6, 0.5, 0.575, 0.6, 0.555, 0.72, 0.55, 0.85, 0.54), listOf(0.42, 0.67, 0.53, 0.645, 0.64, 0.64, 0.75, 0.615, 0.84, 0.61), listOf(0.5, 0.61, 0.53, 0.63), listOf(0.67, 0.58, 0.69, 0.61), listOf(0.36, 0.63, 0.42, 0.62, 0.45, 0.6), listOf(0.56, 0.68, 0.66, 0.675, 0.74, 0.655))
    val own = listOf("bp_frontal", "bp_parietal", "bp_occipital", "bp_temporal"); val col = listOf("#2B5680", "#8A5C12", "#873630", "#336B35"); val lit = listOf("#C4DDF3", "#FAE3B4", "#F7C9C3", "#CDE8CB")
    for (i in span(g.size)) { val k = if (i < 10) 0 else if (i < 16) 1 else if (i < 20) 2 else 3; a.on(own[k]); val l = g[i]; val w = ArrayList<Double>(); for (j in span(l.size / 2)) { w.add(l[2 * j] + 0.006); w.add(l[2 * j + 1] + 0.008) }; a.cord(w, 0.006, 0.003, lit[k]); a.cord(l, 0.0055, 0.0022, col[k]) }
    a.on("art"); a.cord(listOf(0.605, 0.075, 0.6, 0.18, 0.555, 0.3, 0.545, 0.4, 0.525, 0.485), 0.0095, 0.006, "#4A2A2A"); a.cord(listOf(0.3, 0.6, 0.4, 0.55, 0.525, 0.495, 0.68, 0.48, 0.84, 0.475), 0.0105, 0.006, "#4A2A2A")
}

/** Sindirim yolu (lokma bu yolu izler). */
internal val GUT: List<Double> = listOf(0.4, 0.0, 0.41, 0.14, 0.45, 0.27, 0.56, 0.31, 0.63, 0.37, 0.61, 0.47, 0.52, 0.51, 0.42, 0.49, 0.35, 0.51, 0.335, 0.58, 0.4, 0.62, 0.5, 0.605)
private val ILEUM: List<Double> = listOf(0.5, 0.605, 0.57, 0.62, 0.62, 0.655, 0.57, 0.69, 0.46, 0.665, 0.36, 0.67, 0.31, 0.7, 0.35, 0.735, 0.46, 0.725, 0.57, 0.74, 0.635, 0.775, 0.57, 0.81, 0.46, 0.79, 0.36, 0.795, 0.32, 0.83, 0.37, 0.865, 0.47, 0.85, 0.57, 0.87, 0.55, 0.91, 0.42, 0.905, 0.32, 0.89, 0.25, 0.87)
private val COLON: List<Double> = listOf(0.215, 0.935, 0.2, 0.85, 0.195, 0.72, 0.205, 0.61, 0.27, 0.575, 0.4, 0.6, 0.55, 0.585, 0.68, 0.545, 0.74, 0.6, 0.745, 0.75, 0.735, 0.87, 0.66, 0.945, 0.56, 0.96, 0.49, 0.985, 0.47, 1.02)
/** Bütün yol (ağızdan rektuma). */
internal fun gutWay(): List<Double> { val r = ArrayList<Double>(); for (x in GUT) { r.add(x) }; for (x in ILEUM) { r.add(x) }; for (x in COLON) { r.add(x) }; r.add(0.465); r.add(1.09); return cat(r, false, 4) }
/** Sindirim sistemi; [q] lokmanın yeri (eksi: yok): boru o noktada kabarır. */
internal fun digestiveArt(a: Art, q: Double) {
    a.on("bp_esophagus"); a.tube(listOf(0.4, 0.0, 0.41, 0.14, 0.45, 0.27, 0.53, 0.31), 0.024, 0.026, "#E39A97", false); for (i in span(7)) { val z = along(listOf(0.4, 0.0, 0.41, 0.14, 0.45, 0.27), 0.08 + 0.13 * i.toDouble()); a.line(listOf(z[0] - 0.02, z[1] + 0.004, z[0], z[1] + 0.01, z[0] + 0.02, z[1] + 0.001), "#B8615F", 0.8) }
    a.on("bp_small_intestine"); a.tube(ILEUM, 0.0215, 0.02, "#E9A893", true); val il = cat(ILEUM, false, 6); for (i in span(44)) { val z = place(il, 0.015 + 0.022 * i.toDouble()); val c = cos(z[2] + PI / 2) * 0.017; val s = sin(z[2] + PI / 2) * 0.017; a.line(listOf(z[0] - c, z[1] - s, z[0] + 0.002, z[1] + 0.002, z[0] + c * 0.4, z[1] + s * 0.4), "#C97B66", 0.7) }
    a.on("bp_appendix"); a.tube(listOf(0.215, 0.93, 0.235, 0.985, 0.285, 0.995, 0.31, 1.035), 0.0145, 0.009, "#D98B72", true); a.on("bp_large_intestine"); val co = cat(COLON, false, 8); a.body(bumpy(co, 0.034, 0.016, 21.0), "#D08A6B", 0.026, 5, 1.2); a.cord(COLON, 0.0055, 0.0045, "#A85F45"); a.on("bp_rectum"); a.tube(listOf(0.47, 1.0, 0.463, 1.05, 0.465, 1.095), 0.034, 0.024, "#C47A62", false)
    a.on("bp_pancreas"); val pc = ArrayList<Double>(); for (i in span(24)) { val u = i.toDouble() / 23; val r = 0.028 * (1.25 - 0.7 * u) + 0.007 * abs(sin(9 * PI * u)); pc.add(mix(0.38, 0.7, u)); pc.add(0.572 - 0.075 * u + 0.012 * sin(PI * u) - r) }; for (i in span(24)) { val u = 1 - i.toDouble() / 23; val r = 0.028 * (1.25 - 0.7 * u) + 0.007 * abs(sin(9 * PI * u + 0.7)); pc.add(mix(0.38, 0.7, u)); pc.add(0.572 - 0.075 * u + 0.012 * sin(PI * u) + r) }; a.body(pc, "#EBC06E", 0.02, 4, 1.0); for (i in span(16)) { a.line(listOf(0.4 + 0.018 * i.toDouble(), 0.562 - 0.0042 * i.toDouble(), 0.408 + 0.018 * i.toDouble(), 0.573 - 0.0042 * i.toDouble()), "#B98A35", 0.7) }
    a.on("bp_duodenum"); a.tube(listOf(0.43, 0.49, 0.37, 0.5, 0.335, 0.55, 0.36, 0.605, 0.44, 0.62, 0.51, 0.607), 0.026, 0.023, "#E5A08C", true)
    // mide: ön duvarın altında mukoza kıvrımları
    a.on("bp_stomach"); a.blob(listOf(0.5, 0.29, 0.545, 0.225, 0.63, 0.215, 0.7, 0.27, 0.735, 0.37, 0.7, 0.47, 0.61, 0.54, 0.5, 0.55, 0.42, 0.52, 0.42, 0.475, 0.49, 0.475, 0.55, 0.45, 0.575, 0.4, 0.555, 0.345), "#DD7F7E", 0.06); for (l in listOf(listOf(0.6, 0.26, 0.655, 0.32, 0.67, 0.4, 0.62, 0.48, 0.53, 0.515), listOf(0.565, 0.28, 0.625, 0.33, 0.64, 0.4, 0.595, 0.465, 0.51, 0.5), listOf(0.645, 0.25, 0.695, 0.33, 0.7, 0.41, 0.65, 0.49, 0.56, 0.53))) { a.line(l, "#B35556", 1.2) }; a.glass(cat(listOf(0.58, 0.245, 0.63, 0.24, 0.66, 0.27, 0.62, 0.265, 0.585, 0.275), true, 5), "#FFFFFF", 0.35)
    a.on("bp_gallbladder"); a.body(cat(listOf(0.275, 0.4, 0.3, 0.405, 0.315, 0.44, 0.31, 0.49, 0.28, 0.505, 0.255, 0.48, 0.257, 0.43), true, 6), "#6E9E3A", 0.024, 4, 1.0); a.cord(listOf(0.29, 0.41, 0.33, 0.44, 0.35, 0.51), 0.006, 0.006, "#7FA84A"); a.on("bp_liver"); a.blob(listOf(0.1, 0.36, 0.115, 0.27, 0.2, 0.215, 0.33, 0.2, 0.47, 0.22, 0.575, 0.25, 0.55, 0.3, 0.46, 0.335, 0.4, 0.38, 0.3, 0.415, 0.2, 0.46, 0.13, 0.46, 0.095, 0.42), "#93402F", 0.075); a.line(listOf(0.42, 0.215, 0.4, 0.29, 0.37, 0.385), "#6B2A1E", 1.4); a.glass(cat(listOf(0.17, 0.265, 0.26, 0.23, 0.36, 0.225, 0.3, 0.255, 0.2, 0.3), true, 6), "#FFFFFF", 0.25)
    if (q >= 0) { a.on("flow"); val w = gutWay(); val z = place(w, q); val c = if (q < 0.17) "#7CB342" else if (q < 0.3) "#A9B53A" else if (q < 0.62) "#C0923A" else "#7A4B27"; a.ball(z[0], z[1], 0.026, 0.019, dg(z[2]), c); for (i in span(4)) { val u = q - 0.012 * (i.toDouble() + 1.6); if (u > 0) { val y = along(w, u); a.dot(y[0] + 0.006 * sin(i.toDouble() * 3), y[1], 0.006, c) } } }
}

internal fun skeletonArt(a: Art) {
    val c = 0.25
    // omurga ve kaburgalar (arkadan öne)
    a.on("bp_spine"); for (i in span(24)) { val y = 0.176 + 0.0157 * i.toDouble(); val w = 0.0125 + 0.0004 * i.toDouble(); a.cord(listOf(c - w - 0.01, y + 0.005, c + w + 0.01, y + 0.005), 0.0028, 0.0028, "#CDBB92"); a.body(cat(listOf(c - w, y - 0.001, c, y - 0.003, c + w, y - 0.001, c + w * 0.86, y + 0.005, c + w, y + 0.0115, c, y + 0.013, c - w, y + 0.0115, c - w * 0.86, y + 0.005), true, 3), BONE, 0.004, 2, 0.8) }
    a.on("bp_scapula"); for (s in listOf(-1.0, 1.0)) { a.body(cat(listOf(c + s * 0.105, 0.245, c + s * 0.128, 0.255, c + s * 0.118, 0.3, c + s * 0.1, 0.36, c + s * 0.088, 0.35, c + s * 0.066, 0.27, c + s * 0.07, 0.25), true, 4), "#DCCBA0", 0.012, 3, 0.8) }
    a.on("bp_rib"); for (i in span(10)) { val j = i.toDouble(); val y = 0.262 + 0.0195 * j; val w = 0.052 + 0.0105 * min(j, 5.0) - 0.004 * max(j - 6, 0.0); val end = 0.016 + 0.005 * max(j - 6, 0.0) * 1.6; for (s in listOf(-1.0, 1.0)) { val l = listOf(c + s * 0.014, y, c + s * w * 0.65, y - 0.004, c + s * w, y + 0.022, c + s * w * 0.9, y + 0.05, c + s * w * 0.55, y + 0.06, c + s * end, y + 0.046 - 0.004 * j); a.cord(l, 0.0052, 0.0048, "#8F7D55"); a.cord(l, 0.004, 0.0036, BONE) } }
    a.on("bp_sternum"); a.body(cat(listOf(c - 0.018, 0.25, c + 0.018, 0.25, c + 0.014, 0.28, c + 0.011, 0.34, c + 0.012, 0.395, c, 0.425, c - 0.012, 0.395, c - 0.011, 0.34, c - 0.014, 0.28), true, 4), BONE, 0.008, 3, 0.9); a.on("bp_clavicle"); for (s in listOf(-1.0, 1.0)) { a.tube(listOf(c + s * 0.017, 0.25, c + s * 0.055, 0.238, c + s * 0.09, 0.242, c + s * 0.12, 0.236), 0.0062, 0.0056, BONE, true) }
    for (s in listOf(-1.0, 1.0)) {
        a.on("bp_humerus"); boneArt(a, c + s * 0.128, 0.25, c + s * 0.158, 0.425, 0.0078, 0.0135); a.ball(c + s * 0.122, 0.254, 0.013, 0.0135, 0.0, BONE); a.on("bp_ulna"); boneArt(a, c + s * 0.15, 0.43, c + s * 0.168, 0.578, 0.0045, 0.0072); a.on("bp_radius"); boneArt(a, c + s * 0.166, 0.436, c + s * 0.188, 0.582, 0.0048, 0.0078)
        a.on("bp_hand"); for (i in span(6)) { a.ball(c + s * (0.169 + 0.0085 * (i % 3).toDouble()), 0.591 + 0.0085 * (i / 3).toDouble(), 0.005, 0.0044, 0.0, BONE) }; for (i in span(5)) { val u = i.toDouble(); val bx = c + s * (0.166 + 0.0062 * u); val dx = s * (-0.006 + 0.0036 * u); val h = listOf(0.036, 0.046, 0.05, 0.047, 0.04)[i]; for (j in span(3)) { val y0 = 0.606 + h * j.toDouble() / 2.4; a.cord(listOf(bx + dx * j.toDouble(), y0, bx + dx * (j.toDouble() + 0.85), y0 + h / 2.75), 0.0033, 0.0025, "#8F7D55"); a.cord(listOf(bx + dx * j.toDouble(), y0, bx + dx * (j.toDouble() + 0.85), y0 + h / 2.75), 0.0025, 0.0018, BONE) } }
    }
    // leğen
    a.on("bp_pelvis_bone"); for (s in listOf(-1.0, 1.0)) { a.body(cat(listOf(c + s * 0.012, 0.565, c + s * 0.045, 0.535, c + s * 0.09, 0.528, c + s * 0.118, 0.552, c + s * 0.11, 0.59, c + s * 0.085, 0.62, c + s * 0.08, 0.65, c + s * 0.055, 0.685, c + s * 0.036, 0.685, c + s * 0.012, 0.655, c + s * 0.004, 0.642, c + s * 0.03, 0.628, c + s * 0.036, 0.6), true, 5), BONE, 0.022, 4, 1.0); a.hollow(ring(c + s * 0.043, 0.658, 0.0105, 0.0135, s * 20, 14), "#A08D62", 0.004, 1, 0.7); a.hollow(ring(c + s * 0.083, 0.613, 0.014, 0.014, 0.0, 14), "#C7B68C", 0.006, 2, 0.7) }; a.body(cat(listOf(c - 0.03, 0.548, c, 0.542, c + 0.03, 0.548, c + 0.018, 0.59, c + 0.004, 0.632, c - 0.004, 0.632, c - 0.018, 0.59), true, 4), "#E4D5AE", 0.012, 3, 0.9); for (i in span(3)) { for (s in listOf(-1.0, 1.0)) { a.dot(c + s * (0.011 - 0.002 * i.toDouble()), 0.567 + 0.017 * i.toDouble(), 0.0024, "#7A683F") } }
    for (s in listOf(-1.0, 1.0)) {
        a.on("bp_femur"); a.tube(listOf(c + s * 0.083, 0.613, c + s * 0.105, 0.632, c + s * 0.102, 0.66), 0.0085, 0.0105, BONE, true); a.ball(c + s * 0.083, 0.613, 0.0125, 0.0125, 0.0, BONE); boneArt(a, c + s * 0.103, 0.64, c + s * 0.074, 0.862, 0.0095, 0.0165); a.on("bp_patella"); a.ball(c + s * 0.073, 0.866, 0.0115, 0.0125, 0.0, BONE)
        a.on("bp_fibula"); boneArt(a, c + s * 0.092, 0.888, c + s * 0.088, 1.085, 0.0035, 0.0065); a.on("bp_tibia"); boneArt(a, c + s * 0.071, 0.878, c + s * 0.069, 1.088, 0.0078, 0.0148)
        a.on("bp_foot_bone"); a.body(cat(listOf(c + s * 0.055, 1.095, c + s * 0.092, 1.095, c + s * 0.1, 1.11, c + s * 0.09, 1.122, c + s * 0.06, 1.12), true, 4), BONE, 0.008, 3, 0.8); for (i in span(5)) { val u = i.toDouble(); val x0 = c + s * (0.06 + 0.0085 * u); val x1 = c + s * (0.055 + 0.0142 * u); val y1 = 1.172 - 0.0045 * u; a.cord(listOf(x0, 1.12, x1, y1), 0.0046, 0.0034, "#8F7D55"); a.cord(listOf(x0, 1.12, x1, y1), 0.0036, 0.0025, BONE); a.ball(x1, y1 + 0.006, 0.004, 0.0052, 0.0, BONE) }
    }
    // kafatası
    a.on("bp_mandible"); a.body(cat(listOf(c - 0.045, 0.11, c - 0.043, 0.145, c - 0.022, 0.172, c, 0.176, c + 0.022, 0.172, c + 0.043, 0.145, c + 0.045, 0.11, c + 0.03, 0.135, c, 0.142, c - 0.03, 0.135), true, 5), "#E4D5AE", 0.012, 3, 0.9)
    a.on("bp_skull"); a.body(cat(listOf(c, 0.008, c + 0.04, 0.016, c + 0.066, 0.045, c + 0.066, 0.08, c + 0.052, 0.1, c + 0.046, 0.122, c + 0.027, 0.13, c + 0.024, 0.142, c - 0.024, 0.142, c - 0.027, 0.13, c - 0.046, 0.122, c - 0.052, 0.1, c - 0.066, 0.08, c - 0.066, 0.045, c - 0.04, 0.016), true, 5), BONE, 0.04, 6, 1.1)
    for (s in listOf(-1.0, 1.0)) { a.hollow(cat(listOf(c + s * 0.011, 0.083, c + s * 0.024, 0.074, c + s * 0.042, 0.078, c + s * 0.043, 0.094, c + s * 0.028, 0.104, c + s * 0.014, 0.099), true, 4), "#5C4A34", 0.01, 3, 0.8); a.line(listOf(c + s * 0.03, 0.111, c + s * 0.046, 0.108, c + s * 0.056, 0.1), "#A08D62", 0.9) }; a.hollow(cat(listOf(c, 0.099, c + 0.009, 0.118, c, 0.121, c - 0.009, 0.118), true, 4), "#5C4A34", 0.005, 2, 0.7); for (i in span(9)) { val x = c - 0.02 + 0.005 * i.toDouble(); a.flat(listOf(x - 0.0021, 0.139, x + 0.0021, 0.139, x + 0.0018, 0.1475, x - 0.0018, 0.1475), "#FFFDF4", 0.4); a.flat(listOf(x - 0.0019, 0.1485, x + 0.0019, 0.1485, x + 0.0019, 0.156, x - 0.0019, 0.156), "#F6F0DF", 0.4) }; a.line(listOf(c - 0.056, 0.06, c - 0.03, 0.045, c, 0.05, c + 0.03, 0.045, c + 0.056, 0.06), "#C9B88E", 0.7)
}

/** Köşeli gövde (metal parça): dört köşe, [r] pah. */
private fun plate(x: Double, y: Double, w: Double, h: Double, r: Double): List<Double> { val q = ArrayList<Double>(); val cs = listOf(x + w - r, y + r, -90.0, x + w - r, y + h - r, 0.0, x + r, y + h - r, 90.0, x + r, y + r, 180.0); for (c in span(4)) { for (i in span(5)) { val t = rd(cs[3 * c + 2] + 22.5 * i.toDouble()); q.add(cs[3 * c] + r * cos(t)); q.add(cs[3 * c + 1] + r * sin(t)) } }; return q }
private fun rodArt(a: Art, x1: Double, y1: Double, x2: Double, y2: Double, r: Double, c: String) { a.flat(pipe(listOf(x1, y1, x2, y2), r, r, false, 0.0), mixC(c, "#000000", 0.35), 1.1); val z = listOf(0.12, 0.3, 0.55, 0.8); for (i in span(4)) { a.flat(pipe(listOf(x1, y1, x2, y2), r, r, false, z[i]), mixC(c, "#FFFFFF", 0.12 + 0.2 * i.toDouble()), 0.0) } }
internal fun microscopeArt(a: Art) {
    val dark = "#3E4A56"; val steel = "#AEB9C2"; a.on("bp_foot"); a.body(cat(listOf(0.09, 0.965, 0.1, 0.925, 0.2, 0.905, 0.45, 0.9, 0.62, 0.9, 0.72, 0.925, 0.73, 0.965, 0.6, 0.98, 0.2, 0.98), true, 5), dark, 0.03, 4, 1.4)
    a.on("bp_arm"); a.blob(listOf(0.5, 0.9, 0.505, 0.8, 0.565, 0.7, 0.585, 0.56, 0.56, 0.42, 0.49, 0.33, 0.4, 0.3, 0.385, 0.24, 0.45, 0.215, 0.56, 0.25, 0.65, 0.36, 0.69, 0.53, 0.685, 0.7, 0.655, 0.82, 0.665, 0.905), "#55636F", 0.05)
    a.on("bp_light"); a.body(plate(0.2, 0.82, 0.17, 0.09, 0.02), dark, 0.02, 3, 1.1); a.body(ring(0.285, 0.818, 0.062, 0.018, 0.0, 24), "#FFE57A", 0.012, 3, 1.0); a.glass(listOf(0.25, 0.8, 0.32, 0.8, 0.305, 0.665, 0.265, 0.665), "#FFF3A8", 0.55); a.on("bp_condenser"); rodArt(a, 0.285, 0.605, 0.285, 0.665, 0.045, steel); a.body(plate(0.225, 0.655, 0.12, 0.02, 0.006), dark, 0.006, 2, 0.9)
    a.on("bp_stage"); a.body(plate(0.1, 0.565, 0.49, 0.04, 0.012), "#2F3942", 0.012, 3, 1.2); a.on("bp_slide"); a.flat(plate(0.17, 0.552, 0.24, 0.013, 0.003), "#D5ECF7", 0.8); a.flat(plate(0.265, 0.548, 0.05, 0.005, 0.002), "#E57399", 0.5); a.on("bp_clip"); a.cord(listOf(0.14, 0.558, 0.17, 0.546, 0.215, 0.55), 0.005, 0.004, "#C9D2D9"); a.cord(listOf(0.44, 0.558, 0.41, 0.546, 0.365, 0.55), 0.005, 0.004, "#C9D2D9")
    a.on("bp_tube"); rodArt(a, 0.285, 0.14, 0.285, 0.37, 0.054, "#DDE4EA"); a.body(plate(0.222, 0.2, 0.126, 0.022, 0.006), dark, 0.008, 2, 0.9); a.on("bp_arm"); a.body(plate(0.335, 0.225, 0.12, 0.075, 0.02), "#55636F", 0.02, 3, 1.1)
    a.on("bp_ocular"); rodArt(a, 0.285, 0.05, 0.285, 0.14, 0.04, "#7D8A95"); a.body(plate(0.237, 0.025, 0.096, 0.03, 0.01), "#20272E", 0.01, 3, 1.0); a.body(ring(0.285, 0.026, 0.036, 0.008, 0.0, 20), "#9CC9E0", 0.005, 2, 0.7)
    a.on("bp_objective"); val q = listOf(0.235, 0.41, 0.2, 0.5, 0.019, 0.335, 0.41, 0.375, 0.49, 0.017, 0.285, 0.41, 0.285, 0.538, 0.022); val c = listOf("#E53935", "#FBC02D", "#1E88E5"); for (i in span(3)) { val x1 = q[5 * i]; val y1 = q[5 * i + 1]; val x2 = q[5 * i + 2]; val y2 = q[5 * i + 3]; val r = q[5 * i + 4]; rodArt(a, x1, y1, mix(x1, x2, 0.8), mix(y1, y2, 0.8), r, steel); rodArt(a, mix(x1, x2, 0.8), mix(y1, y2, 0.8), x2, y2, r * 0.62, "#7D8A95"); a.flat(pipe(listOf(mix(x1, x2, 0.5), mix(y1, y2, 0.5), mix(x1, x2, 0.58), mix(y1, y2, 0.58)), r * 1.02, r * 1.02, false, 0.0), c[i], 0.5) }
    a.on("bp_nosepiece"); a.body(cat(listOf(0.215, 0.375, 0.285, 0.362, 0.355, 0.375, 0.365, 0.4, 0.33, 0.428, 0.285, 0.436, 0.24, 0.428, 0.205, 0.4), true, 5), "#6B7883", 0.024, 4, 1.1)
    a.on("bp_coarse"); a.ball(0.625, 0.52, 0.058, 0.058, 0.0, "#3E4A56"); for (i in span(20)) { val t = 2 * PI * i.toDouble() / 20; a.poly(listOf(0.625 + 0.049 * cos(t), 0.52 + 0.049 * sin(t), 0.625 + 0.057 * cos(t), 0.52 + 0.057 * sin(t)), "#1B232A", 1.0) }; a.on("bp_fine"); a.ball(0.625, 0.52, 0.031, 0.031, 0.0, "#8996A1")
}

/** Çiçek; [b] açılma (0 tomurcuk, 1 tam açık). */
internal fun flowerArt(a: Art, b: Double) {
    val cx = 0.5; val cy = 0.68; a.on("bp_stalk"); a.tube(listOf(0.49, 1.095, 0.505, 0.95, 0.5, 0.7), 0.02, 0.028, "#6FA83C", false); a.on("bp_leaf"); val lf = listOf(0.5, 0.985, 0.57, 0.9, 0.7, 0.855, 0.85, 0.86, 0.94, 0.89, 0.85, 0.945, 0.71, 0.985, 0.58, 1.0); a.blob(lf, "#6FA83C", 0.045); a.cord(listOf(0.51, 0.985, 0.66, 0.92, 0.92, 0.89), 0.006, 0.002, "#C5DE93"); for (i in span(6)) { val x = 0.58 + 0.052 * i.toDouble(); val y = 0.955 - 0.012 * i.toDouble(); val z = 1 - 0.13 * i.toDouble(); a.line(listOf(x, y, x + 0.026 * z, y - 0.028 * z, x + 0.055 * z, y - 0.042 * z), "#A9CC73", 0.8); a.line(listOf(x, y, x + 0.04 * z, y + 0.012 * z, x + 0.07 * z, y + 0.017 * z), "#A9CC73", 0.8) }
    // taç yapraklar: arkadan öne; açılmayla dışa döner
    val petal = listOf(0.0, 0.0, 0.06, -0.1, 0.115, -0.25, 0.125, -0.38, 0.075, -0.49, 0.015, -0.52, -0.05, -0.5, -0.115, -0.4, -0.115, -0.26, -0.055, -0.1); val ang = listOf(-26.0, 26.0, 0.0, -58.0, 58.0); val sz = listOf(1.08, 1.08, 1.12, 1.0, 1.0)
    a.on("bp_petal"); for (i in span(5)) { val r = ang[i] * mix(0.25, 1.0, b); val q = put(petal, cx, cy - 0.02, sz[i] * mix(0.85, 1.0, b), r); a.blob(q, if (i < 2) "#DB5C92" else if (i == 2) "#E46D9F" else "#EC7FAE", 0.075); for (j in span(5)) { val s = (j.toDouble() - 2) / 2; a.line(put(listOf(s * 0.02, -0.08, s * 0.065, -0.25, s * 0.08, -0.41 + 0.03 * abs(s)), cx, cy - 0.02, sz[i] * mix(0.85, 1.0, b), r), "#B93A72", 0.8) } }
    a.on("bp_sepal"); for (s in listOf(-1.0, 1.0)) { a.blob(put(listOf(0.0, 0.03, s * 0.08, 0.0, s * 0.17, -0.06, s * 0.235, -0.13, s * 0.15, -0.115, s * 0.06, -0.07, 0.0, -0.03), cx, cy + 0.03, 1.0, 0.0), "#7DB548", 0.025) }
    // erkek organlar
    for (i in span(6)) { val s = listOf(-1.0, 1.0, -0.62, 0.62, -0.3, 0.3)[i]; val tx = cx + s * mix(0.09, 0.2, b); val ty = cy - 0.3 - 0.06 * (1 - abs(s)); a.on("bp_filament"); a.cord(listOf(cx + s * 0.035, cy - 0.02, cx + s * mix(0.06, 0.11, b), cy - 0.16, tx, ty + 0.02), 0.0075, 0.005, "#7C9A4A"); a.cord(listOf(cx + s * 0.035, cy - 0.02, cx + s * mix(0.06, 0.11, b), cy - 0.16, tx, ty + 0.02), 0.0055, 0.0035, "#EAF2C8"); a.on("bp_anther"); a.ball(tx - 0.009, ty, 0.0125, 0.034, s * 22, "#F0A91F"); a.ball(tx + 0.009, ty, 0.0125, 0.034, s * 22, "#F0A91F"); for (j in span(4)) { a.dot(tx + 0.05 * (noise(i * 4 + j, 91.0) - 0.5), ty - 0.03 - 0.025 * noise(i * 4 + j, 92.0), 0.0045, "#F7CC46") } }
    // dişi organ (yumurtalık kesiti)
    a.on("bp_ovary"); a.blob(listOf(0.5, 0.53, 0.55, 0.57, 0.585, 0.635, 0.57, 0.705, 0.5, 0.735, 0.43, 0.705, 0.415, 0.635, 0.45, 0.57), "#8FBF55", 0.022); a.cave(listOf(0.5, 0.56, 0.54, 0.595, 0.558, 0.64, 0.545, 0.69, 0.5, 0.708, 0.455, 0.69, 0.442, 0.64, 0.46, 0.595), "#D9EDAE", 0.02); a.cord(listOf(0.5, 0.565, 0.5, 0.64, 0.5, 0.705), 0.006, 0.006, "#A7CF6B"); a.on("bp_ovule"); for (i in span(6)) { val s = pick(i % 2 == 0, -1.0, 1.0); a.ball(0.5 + s * 0.03, 0.6 + 0.036 * (i / 2).toDouble(), 0.0165, 0.0125, s * 20, "#F6F1D2") }
    a.on("bp_style"); a.tube(listOf(0.5, 0.55, 0.5, 0.42, 0.5, 0.31), 0.0145, 0.0115, "#A7CF6B", false); a.on("bp_stigma"); a.body(cat(listOf(0.452, 0.302, 0.47, 0.283, 0.5, 0.29, 0.53, 0.283, 0.548, 0.302, 0.53, 0.32, 0.5, 0.323, 0.47, 0.32), true, 5), "#C8DE6E", 0.014, 3, 1.0); for (i in span(7)) { a.dot(0.462 + 0.0125 * i.toDouble(), 0.29 + 0.004 * (i % 2).toDouble(), 0.004, "#F7CC46") }
}
