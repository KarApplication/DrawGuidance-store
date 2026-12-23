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


// v64 K13 (biyoloji B1, B2, B7): hücre ve mikroorganizma illüstrasyonları; organeller tek tek de kullanılır.

/** İki ucu yuvarlak kapsül: yarı boy [l], yarı en [w]. */
internal fun capsule(x: Double, y: Double, l: Double, w: Double, rot: Double, n: Int): List<Double> { val r = ArrayList<Double>(); for (i in span(n + 1)) { val a = rd(-90 + 180 * i.toDouble() / n.toDouble()); r.add(l - w + w * cos(a)); r.add(w * sin(a)) }; for (i in span(n + 1)) { val a = rd(90 + 180 * i.toDouble() / n.toDouble()); r.add(-l + w + w * cos(a)); r.add(w * sin(a)) }; return put(r, x, y, 1.0, rot) }
/** Mitokondri (kesitli): dış zar, iç zar kıvrımları. */
internal fun mitoArt(a: Art, x: Double, y: Double, l: Double, w: Double, rot: Double) {
    a.body(capsule(x, y, l, w, rot, 9), "#E0692F", w * 0.4, 4, 1.0); a.flat(capsule(x, y, l * 0.86, w * 0.7, rot, 8), "#FBD9A5", 0.6); val n = 6
    for (i in span(n)) { val u = l * 0.72 * (2 * (i.toDouble() + 0.5) / n.toDouble() - 1); val s = pick(i % 2 == 0, 1.0, -1.0); val q = put(listOf(u, -s * w * 0.68, u + l * 0.02, 0.0, u, s * w * 0.36), x, y, 1.0, rot); a.cord(q, w * 0.13, w * 0.1, "#E0692F"); a.cord(q, w * 0.05, w * 0.04, "#F7B27A") }
}
/** Kloroplast: çift zar, tilakoit yığınları. */
internal fun chloroArt(a: Art, x: Double, y: Double, l: Double, w: Double, rot: Double) {
    a.body(ring(x, y, l, w, rot, 26), "#4C9A3B", w * 0.45, 4, 1.0); a.flat(ring(x, y, l * 0.84, w * 0.74, rot, 22), "#A8D77E", 0.0); for (i in span(3)) { val u = l * 0.5 * (i.toDouble() - 1); a.cord(put(listOf(u - l * 0.2, w * 0.1, u + l * 0.3, w * 0.1), x, y, 1.0, rot), w * 0.04, w * 0.04, "#2F7A2B"); for (j in span(4)) { a.flat(put(capsule(u, w * (-0.36 + 0.24 * j.toDouble()), l * 0.17, w * 0.1, 0.0, 3), x, y, 1.0, rot), "#2F7A2B", 0.0); a.flat(put(capsule(u - l * 0.02, w * (-0.39 + 0.24 * j.toDouble()), l * 0.13, w * 0.035, 0.0, 2), x, y, 1.0, rot), "#76BE55", 0.0) } }
}
/** Çekirdek: gözenekli zar, kromatin, çekirdekçik. */
internal fun nucleusArt(a: Art, x: Double, y: Double, r: Double) {
    a.on("bp_nucleus"); a.ball(x, y, r, r, 0.0, "#8F74CE"); a.flat(ring(x, y, r * 0.86, r * 0.86, 0.0, 40), "#B9A3E6", 0.7); for (i in span(3)) { a.flat(ring(x - r * 0.05 * i.toDouble(), y - r * 0.06 * i.toDouble(), r * (0.78 - 0.14 * i.toDouble()), r * (0.78 - 0.14 * i.toDouble()), 0.0, 30), mixC("#B9A3E6", "#FFFFFF", 0.13 * (i.toDouble() + 1)), 0.0) }
    for (i in span(18)) { val t = 2 * PI * i.toDouble() / 18; a.dot(x + r * 0.93 * cos(t), y + r * 0.93 * sin(t), r * 0.045, "#F3E9FF"); a.dot(x + r * 0.93 * cos(t), y + r * 0.93 * sin(t), r * 0.022, "#4B3490") }
    for (i in span(9)) { val t = 2 * PI * noise(i, 1.3); val q = r * (0.3 + 0.38 * noise(i, 2.3)); val u = x + q * cos(t); val v = y + q * sin(t); val l = ArrayList<Double>(); for (j in span(5)) { l.add(u + r * 0.3 * (noise(i * 5 + j, 3.1) - 0.5)); l.add(v + r * 0.3 * (noise(i * 5 + j, 4.1) - 0.5)) }; a.cord(l, r * 0.02, r * 0.014, "#5E3FA8") }
    a.on("bp_nucleolus"); a.ball(x + r * 0.2, y - r * 0.15, r * 0.3, r * 0.28, 0.0, "#5B3AA5")
}
/** Granüllü endoplazmik retikulum: çekirdeği saran kıvrımlı keseler, üstünde ribozomlar. */
private fun roughEr(a: Art, x: Double, y: Double, r: Double, a0: Double, a1: Double, n: Int) {
    for (k in span(n)) { val l = ArrayList<Double>(); val m = 13; val q = r + 0.03 * k.toDouble(); for (i in span(m)) { val t = rd(mix(a0 + 5 * k.toDouble(), a1 - 4 * k.toDouble(), i.toDouble() / (m - 1).toDouble())); val w = q + 0.006 * sin(i.toDouble() * 1.9 + k.toDouble() * 2); l.add(x + w * cos(t)); l.add(y + w * sin(t)) }
        a.on("bp_er"); a.cord(l, 0.0115, 0.0105, "#3E63B0"); a.cord(l, 0.0075, 0.0065, "#8FAEE6"); a.on("bp_ribosome"); val c = cat(l, false, 4); for (i in span(c.size / 2)) { if (i % 3 == k % 3) { val t = atan2(c[2 * i + 1] - y, c[2 * i] - x); a.dot(c[2 * i] + 0.0135 * cos(t), c[2 * i + 1] + 0.0135 * sin(t), 0.0042, "#7A3B22") } } }
}
private fun golgiArt(a: Art, x: Double, y: Double, s: Double, rot: Double) {
    a.on("bp_golgi"); for (i in span(5)) { val w = s * (0.13 - 0.012 * abs(i.toDouble() - 1.5)); val q = s * (-0.05 + 0.028 * i.toDouble()); val l = put(listOf(-w, q + s * 0.026, -w * 0.5, q - s * 0.012, 0.0, q - s * 0.024, w * 0.5, q - s * 0.012, w, q + s * 0.026), x, y, 1.0, rot); a.cord(l, s * 0.0125, s * 0.0125, "#A82C5C"); a.cord(l, s * 0.0085, s * 0.0085, mixC("#F27FA6", "#FFD3E1", 0.18 * i.toDouble())); for (e in span(2)) { a.ball(l[8 * e], l[8 * e + 1], s * 0.017, s * 0.015, 0.0, "#EE6E9A") } }
    for (i in span(6)) { val q = put(listOf(s * (-0.17 + 0.07 * i.toDouble()), s * pick(i % 2 == 0, 0.105, 0.125)), x, y, 1.0, rot); a.ball(q[0], q[1], s * 0.016, s * 0.016, 0.0, "#F48FB1") }
}
/** Sentrozom: birbirine dik iki sentriyol (üçlü mikrotübül demetleri). */
private fun centrioles(a: Art, x: Double, y: Double, s: Double) {
    a.on("bp_centriole"); for (i in span(14)) { val t = 2 * PI * i.toDouble() / 14; a.poly(listOf(x + s * 0.05 * cos(t), y + s * 0.05 * sin(t), x + s * 0.13 * cos(t), y + s * 0.13 * sin(t)), "#C6A25A", 0.6) }
    a.tube(listOf(x - s * 0.055, y - s * 0.02, x + s * 0.03, y - s * 0.035), s * 0.022, s * 0.022, "#E8B33C", false); for (i in span(4)) { val u = s * (-0.014 + 0.0095 * i.toDouble()); a.poly(listOf(x - s * 0.054, y - s * 0.02 + u, x + s * 0.03, y - s * 0.035 + u), "#A87416", 0.6) }
    a.ball(x + s * 0.035, y + s * 0.03, s * 0.026, s * 0.026, 0.0, "#E8B33C"); a.dot(x + s * 0.035, y + s * 0.03, s * 0.0135, "#8A5E10"); for (i in span(9)) { val t = 2 * PI * i.toDouble() / 9; a.dot(x + s * (0.035 + 0.02 * cos(t)), y + s * (0.03 + 0.02 * sin(t)), s * 0.0042, "#FFF1C4") }
}
/** Hayvan hücresi. [t] süre: keseciklerin golgiden zara yolculuğu (durgunken 0). */
internal fun animalCellArt(a: Art, t: Double) {
    val out = cat(listOf(1.2, 0.48, 1.13, 0.77, 0.88, 0.93, 0.52, 0.945, 0.22, 0.86, 0.07, 0.62, 0.085, 0.32, 0.28, 0.1, 0.62, 0.055, 0.96, 0.11, 1.16, 0.27), true, 8)
    a.on("bp_membrane"); a.body(out, "#DD8A63", 0.024, 3, 1.4); a.on("bp_cytoplasm"); val c = inset(out, 0.026, 0.0, 0.0); a.hollow(c, "#FBE3CD", 0.14, 1, 0.8); for (i in span(4)) { val q = inset(c, 0.022 * (i.toDouble() + 1), 0.0, 0.0); a.flat(q, mixC("#EFC5A2", "#FCEBDB", (i.toDouble() + 1) / 4), 0.0) }
    // hücre iskeleti
    for (i in span(9)) { val an = 2 * PI * i.toDouble() / 9 + 0.3; a.line(listOf(0.64 + 0.2 * cos(an), 0.5 + 0.16 * sin(an), 0.64 + 0.36 * cos(an + 0.1), 0.5 + 0.27 * sin(an + 0.1), 0.64 + 0.5 * cos(an + 0.05), 0.5 + 0.37 * sin(an + 0.05)), "#E3B695", 0.7) }
    roughEr(a, 0.55, 0.45, 0.215, -72.0, 88.0, 4); nucleusArt(a, 0.55, 0.45, 0.18)
    // düz endoplazmik retikulum
    a.on("bp_smooth_er"); for (l in listOf(listOf(0.93, 0.56, 0.98, 0.6, 1.03, 0.57, 1.08, 0.61), listOf(0.95, 0.63, 1.0, 0.6, 1.04, 0.65, 1.08, 0.62), listOf(0.93, 0.56, 0.92, 0.62, 0.97, 0.67, 1.03, 0.65))) { a.cord(l, 0.012, 0.012, "#B9791C"); a.cord(l, 0.0075, 0.0075, "#F5CB73") }
    golgiArt(a, 0.36, 0.71, 0.92, -8.0); if (t > 0) { for (i in span(3)) { val q = md(t / 5 + i.toDouble() / 3, 1.0); val z = along(listOf(0.29, 0.62, 0.22, 0.58, 0.12, 0.56), q); a.on("bp_golgi"); a.ball(z[0], z[1], 0.016, 0.016, 0.0, "#F48FB1") } }
    a.on("bp_mito"); mitoArt(a, 0.92, 0.22, 0.095, 0.045, 14.0); mitoArt(a, 0.27, 0.3, 0.09, 0.043, -36.0); mitoArt(a, 0.93, 0.78, 0.092, 0.043, -22.0); mitoArt(a, 0.62, 0.155, 0.072, 0.034, -4.0)
    a.on("bp_lysosome"); for (i in span(3)) { val x = listOf(0.17, 0.77, 0.4)[i]; val y = listOf(0.47, 0.85, 0.16)[i]; a.ball(x, y, 0.033, 0.033, 0.0, "#5FB560"); for (j in span(5)) { a.dot(x + 0.018 * (noise(j, x) - 0.4), y + 0.02 * (noise(j, y) - 0.3), 0.004, "#1F5E27") } }
    a.on("bp_peroxisome"); a.ball(0.72, 0.8, 0.02, 0.02, 0.0, "#2FA39B"); a.ball(1.04, 0.36, 0.021, 0.021, 0.0, "#2FA39B"); a.on("bp_vacuole"); a.ball(1.09, 0.48, 0.045, 0.042, 0.0, "#9AD0EC"); a.ball(0.17, 0.62, 0.026, 0.026, 0.0, "#9AD0EC"); centrioles(a, 0.57, 0.77, 1.0)
    a.on("bp_ribosome"); for (i in span(60)) { val x = 0.12 + 1.04 * noise(i, 11.0); val y = 0.12 + 0.76 * noise(i, 12.0); val e = pw((x - 0.64) / 0.5, 2.0) + pw((y - 0.5) / 0.37, 2.0); if (e < 1 && hypot(x - 0.55, y - 0.45) > 0.34 && hypot(x - 0.36, y - 0.71) > 0.17) { a.dot(x, y, 0.0045, "#8A4A2C") } }
}
/** Bitki hücresi. [t]: kloroplastların koful çevresinde dolaşması (siklozis). */
internal fun plantCellArt(a: Art, t: Double) {
    fun box(d: Double, r: Double): List<Double> { val x0 = 0.04 + d; val x1 = 1.26 - d; val y0 = 0.05 + d; val y1 = 0.95 - d; val q = ArrayList<Double>(); val cs = listOf(x1 - r, y0 + r, -90.0, x1 - r, y1 - r, 0.0, x0 + r, y1 - r, 90.0, x0 + r, y0 + r, 180.0); for (c in span(4)) { for (i in span(7)) { val an = rd(cs[3 * c + 2] + 15 * i.toDouble()); q.add(cs[3 * c] + r * cos(an)); q.add(cs[3 * c + 1] + r * sin(an)) }; val n = (c + 1) % 4; val ax = q[q.size - 2]; val ay = q[q.size - 1]; val an = rd(cs[3 * n + 2]); val bx = cs[3 * n] + r * cos(an); val by = cs[3 * n + 1] + r * sin(an); for (i in span(5)) { val u = (i.toDouble() + 1) / 6; q.add(mix(ax, bx, u)); q.add(mix(ay, by, u)) } }; return q }
    a.on("bp_wall"); a.body(box(0.0, 0.08), "#7DB049", 0.032, 4, 1.6); a.flat(box(0.034, 0.062), "#CFE39A", 1.0); for (i in span(5)) { val x = 0.2 + 0.225 * i.toDouble(); for (y in listOf(0.05, 0.914)) { a.flat(listOf(x, y, x + 0.018, y, x + 0.018, y + 0.036, x, y + 0.036), "#EAF3CF", 0.7) } }
    a.on("bp_membrane"); a.flat(box(0.048, 0.055), "#C58B3A", 0.6); a.on("bp_cytoplasm"); a.flat(box(0.056, 0.05), "#DCEBB4", 0.0); a.flat(box(0.075, 0.05), "#EAF4CC", 0.0)
    a.on("bp_vacuole"); a.blob(listOf(0.5, 0.21, 0.72, 0.18, 0.95, 0.2, 1.1, 0.3, 1.13, 0.5, 1.09, 0.7, 0.96, 0.8, 0.72, 0.81, 0.53, 0.76, 0.45, 0.62, 0.43, 0.42), "#7DBFE6", 0.15); a.glass(cat(listOf(0.56, 0.28, 0.7, 0.235, 0.86, 0.235, 0.84, 0.27, 0.7, 0.285, 0.58, 0.34), true, 6), "#FFFFFF", 0.45)
    roughEr(a, 0.255, 0.33, 0.138, 5.0, 118.0, 2); nucleusArt(a, 0.255, 0.33, 0.115); golgiArt(a, 0.23, 0.77, 0.6, 12.0)
    // koful çevresindeki yol
    val way = listOf(0.43, 0.14, 0.75, 0.125, 1.07, 0.15, 1.17, 0.35, 1.18, 0.65, 1.07, 0.865, 0.75, 0.875, 0.45, 0.85, 0.375, 0.62, 0.41, 0.3, 0.43, 0.14); a.on("bp_chloroplast"); val c = cat(way, false, 5); for (i in span(7)) { val q = place(c, md(0.05 + i.toDouble() / 7 + t * 0.03, 1.0)); chloroArt(a, q[0], q[1], 0.074, 0.036, dg(q[2])) }; chloroArt(a, 0.15, 0.58, 0.07, 0.034, 78.0); chloroArt(a, 0.27, 0.6, 0.066, 0.033, 20.0)
    a.on("bp_mito"); for (i in span(3)) { val q = place(c, md(0.1214 + 2 * i.toDouble() / 7 + t * 0.03, 1.0)); mitoArt(a, q[0], q[1], 0.045, 0.021, dg(q[2]) + 10) }; mitoArt(a, 0.33, 0.7, 0.045, 0.021, -40.0); a.on("bp_ribosome"); for (i in span(26)) { a.dot(0.12 + 0.28 * noise(i, 21.0), 0.48 + 0.4 * noise(i, 22.0), 0.004, "#7A5B2C") }
}

/** Mitokondri (büyük). [out] dıştan; [t] canlandırma: ATP çıkışı. */
internal fun mitochondrionArt(a: Art, out: Boolean, t: Double, live: Boolean) {
    val shell = cat(listOf(0.05, 0.52, 0.09, 0.3, 0.28, 0.14, 0.6, 0.085, 0.95, 0.08, 1.28, 0.13, 1.48, 0.28, 1.55, 0.5, 1.5, 0.72, 1.3, 0.87, 0.98, 0.92, 0.62, 0.915, 0.3, 0.86, 0.1, 0.74), true, 8)
    a.on("bp_outer_membrane"); a.body(shell, "#E0692F", pick(out, 0.24, 0.04), if (out) 9 else 4, 1.6); if (out) { for (i in span(6)) { val x = 0.3 + 0.2 * i.toDouble(); a.line(listOf(x, 0.2, x + 0.03, 0.5, x, 0.8), "#C9561F", 1.0) }; a.glass(cat(listOf(0.35, 0.2, 0.7, 0.15, 1.1, 0.16, 1.1, 0.2, 0.7, 0.2, 0.38, 0.26), true, 6), "#FFFFFF", 0.35); return }
    a.flat(inset(shell, 0.042, 0.0, 0.0), "#F9C48C", 0.8); a.on("bp_inner_membrane"); val inn = inset(shell, 0.062, 0.0, 0.0); a.body(inn, "#D65A22", 0.022, 2, 1.0); a.on("bp_matrix"); val mat = inset(shell, 0.088, 0.0, 0.0); a.flat(mat, "#FCE7BE", 0.8); a.flat(inset(mat, 0.02, 0.0, 0.0), "#FDF0D3", 0.0)
    // kristalar: üstten ve alttan giren kıvrımlar, uçlarında ATP sentaz
    for (i in span(11)) {
        val x = 0.25 + 0.108 * i.toDouble(); val up = i % 2 == 0; val e = sqrt(max(1 - pw((x - 0.8) / 0.76, 2.0), 0.0)); val y0 = pick(up, 0.5 - 0.345 * e, 0.5 + 0.345 * e); val y1 = pick(up, 0.5 + 0.17 * e, 0.5 - 0.17 * e) + 0.02 * sin(i.toDouble() * 2.3); val b = 0.02 * sin(i.toDouble() * 1.7)
        a.on("bp_cristae"); val l = listOf(x, y0, x + b, mix(y0, y1, 0.5), x - b * 0.6, y1); a.cord(l, 0.031, 0.027, "#A8431A"); a.cord(l, 0.026, 0.022, "#EE8447"); a.cord(l, 0.015, 0.012, "#F9C48C"); a.on("bp_atp_synthase"); for (j in span(6)) { val u = 0.24 + 0.14 * j.toDouble(); val q = along(cat(l, false, 5), u); for (s in listOf(-1.0, 1.0)) { a.ball(q[0] + s * 0.033, q[1], 0.0085, 0.0085, 0.0, "#7A4FB5") } }
    }
    a.on("bp_mito_dna"); for (c in listOf(listOf(0.195, 0.5), listOf(1.405, 0.5))) { val l = ArrayList<Double>(); for (i in span(26)) { val an = 2 * PI * i.toDouble() / 25; val r = 0.034 + 0.005 * sin(3 * an); l.add(c[0] + r * cos(an)); l.add(c[1] + r * 1.35 * sin(an)) }; a.cord(l, 0.006, 0.006, "#2F5FB8") }; a.on("bp_ribosome"); for (i in span(40)) { val x = 0.2 + 1.2 * noise(i, 31.0); val y = 0.3 + 0.42 * noise(i, 32.0); if (md(x - 0.25 + 0.04, 0.108) > 0.075) { a.dot(x, y, 0.005, "#6B4A8E") } }
    if (live) { a.on("flow"); for (i in span(5)) { val q = md(t / 4 + i.toDouble() / 5, 1.0); val x = 0.36 + 0.22 * i.toDouble(); val y = mix(0.42, -0.0, q); if (y > 0.04) { a.ball(x, y, 0.03, 0.022, 0.0, "#FFD23F"); a.p.txt(a.ox + a.k * x, a.oy + a.k * y, "ATP", 0.022 * a.k * 1.0) } } }
}

/** Bakteri. [ph]: kamçının dalga fazı. */
internal fun bacteriumArt(a: Art, ph: Double) {
    val cx = 0.68; val cy = 0.5
    a.on("bp_flagellum"); for (i in span(3)) { val s = i.toDouble() - 1; val l = ArrayList<Double>(); for (j in span(15)) { val u = j.toDouble() / 14; l.add(cx + 0.46 + 0.42 * u); l.add(cy + s * 0.05 + s * 0.13 * u + 0.055 * min(u * 3, 1.0) * sin(2 * PI * 1.8 * u - ph + i.toDouble() * 0.7)) }; a.cord(l, 0.0105, 0.0055, "#8A6A2B"); a.cord(l, 0.006, 0.003, "#DDBB68"); a.ball(cx + 0.462, cy + s * 0.05, 0.014, 0.014, 0.0, "#A97B2A") }
    a.on("bp_pilus"); for (i in span(34)) { val an = 2 * PI * (i.toDouble() + 0.5) / 34; val c = cos(an); val s = sin(an); val hl = 0.26; val r = 0.225; val x = cx + sc(c * 0.6, -hl, hl) + r * c; val y = cy + r * s; if (c < 0.93) { val q = 0.075 + 0.03 * noise(i, 41.0); a.cord(listOf(x, y, x + q * 0.5 * c + 0.01 * noise(i, 42.0), y + q * 0.5 * s, x + q * c, y + q * s), 0.0045, 0.002, "#9CB36A") } }
    a.on("bp_capsule"); a.body(capsule(cx, cy, 0.52, 0.262, 0.0, 16), "#CDE6F4", 0.02, 3, 1.0); a.on("bp_wall"); a.body(capsule(cx, cy, 0.488, 0.23, 0.0, 16), "#7CB342", 0.02, 3, 1.3); a.on("bp_membrane"); a.body(capsule(cx, cy, 0.462, 0.204, 0.0, 16), "#E0A93A", 0.012, 2, 1.0); a.on("bp_cytoplasm"); a.flat(capsule(cx, cy, 0.446, 0.188, 0.0, 16), "#EAF0C2", 0.5); for (i in span(3)) { a.flat(capsule(cx - 0.006 * i.toDouble(), cy - 0.008 * i.toDouble(), 0.42 - 0.05 * i.toDouble(), 0.162 - 0.045 * i.toDouble(), 0.0, 12), mixC("#EAF0C2", "#FFFFFF", 0.2 * (i.toDouble() + 1)), 0.0) }
    a.on("bp_ribosome"); for (i in span(90)) { val x = cx + 0.84 * (noise(i, 43.0) - 0.5); val y = cy + 0.33 * (noise(i, 44.0) - 0.5); if (abs(x - cx) + abs(y - cy) * 0.5 < 0.43 && (abs(x - cx + 0.03) > 0.23 || abs(y - cy) > 0.11)) { a.ball(x, y, 0.0085, 0.0075, 0.0, "#B5653A") } }
    a.on("bp_nucleoid"); val l = ArrayList<Double>(); for (i in span(70)) { val u = 2 * PI * i.toDouble() / 69; l.add(cx - 0.03 + 0.2 * cos(u * 3 + 0.6 * sin(5 * u)) * (0.72 + 0.28 * sin(7 * u))); l.add(cy + 0.092 * sin(u * 5 + 0.4 * cos(3 * u)) * (0.8 + 0.2 * cos(4 * u))) }; a.cord(l, 0.0075, 0.0075, "#1F4E9E"); a.cord(l, 0.004, 0.004, "#7FA9EA")
    a.on("bp_plasmid"); for (c in listOf(listOf(cx + 0.29, cy - 0.07, 0.036), listOf(cx + 0.27, cy + 0.085, 0.026), listOf(cx - 0.34, cy + 0.06, 0.03))) { val q = ArrayList<Double>(); for (i in span(17)) { val an = 2 * PI * i.toDouble() / 16; q.add(c[0] + c[2] * cos(an)); q.add(c[1] + c[2] * 0.85 * sin(an)) }; a.cord(q, 0.0065, 0.0065, "#8E2F8A"); a.cord(q, 0.003, 0.003, "#E79AE0") }
}

/** Bakteriyofaj. [c] kın kasılması: iğne aşağı iner, DNA akar. */
internal fun phageArt(a: Art, c: Double) {
    val cx = 0.35; val drop = 0.13 * c; val hy = 0.185 + drop; val r = 0.158; val base = 0.72
    a.on("bp_tail_fiber"); for (i in span(3)) { for (s in listOf(-1.0, 1.0)) { val w = listOf(0.3, 0.21, 0.1)[i]; val ky = listOf(0.6, 0.655, 0.8)[i]; val fy = listOf(0.93, 0.965, 0.985)[i]; val l = listOf(cx + s * 0.05, base - 0.005, cx + s * w * 0.8, ky, cx + s * w, fy); a.poly(listOf(l[0], l[1], l[2], l[3], l[4], l[5]), "#3E2F6B", 4.2); a.poly(listOf(l[0], l[1], l[2], l[3], l[4], l[5]), "#A593DA", 2.0); a.ball(l[2], l[3], 0.013, 0.013, 0.0, "#7E68C2"); a.ball(l[4], l[5], 0.012, 0.009, 0.0, "#7E68C2") } }
    a.on("bp_needle"); a.tube(listOf(cx, 0.36 + drop, cx, 0.735 + 0.1 * c), 0.014, 0.012, "#C9C3DD", false)
    a.on("bp_tail_sheath"); val y0 = 0.385 + drop; val n = 13; for (i in span(n)) { val y = mix(y0, base - 0.02, (i.toDouble() + 0.5) / n.toDouble()); val h = (base - 0.02 - y0) / n.toDouble() * 0.56; a.body(ring(cx, y, 0.05 + 0.014 * c, h + 0.004, 0.0, 22), "#8D74CF", 0.012, 3, 0.8) }
    a.on("bp_collar"); a.body(ring(cx, 0.362 + drop, 0.062, 0.016, 0.0, 22), "#5E49A6", 0.008, 2, 0.9); a.on("bp_base_plate"); a.body(cat(listOf(cx - 0.1, base, cx - 0.07, base - 0.024, cx + 0.07, base - 0.024, cx + 0.1, base, cx + 0.07, base + 0.024, cx - 0.07, base + 0.024), true, 3), "#5E49A6", 0.014, 3, 1.1); for (i in span(4)) { val x = cx - 0.06 + 0.04 * i.toDouble(); a.flat(listOf(x - 0.008, base + 0.02, x + 0.008, base + 0.02, x, base + 0.05), "#8D74CF", 0.8) }
    // yirmi yüzlü baş: yüzeyler ışığa göre açık/koyu
    a.on("bp_capsid"); val v = ArrayList<Double>(); for (i in span(6)) { val t = rd(-90 + 60 * i.toDouble()); v.add(cx + r * cos(t)); v.add(hy + r * 1.06 * sin(t)) }; val q = ArrayList<Double>(); for (i in span(3)) { val t = rd(90 + 120 * i.toDouble()); q.add(cx + r * 0.56 * cos(t)); q.add(hy + r * 0.56 * sin(t)) }
    val f = listOf(0, 7, 8, 0, 8, 1, 1, 8, 2, 2, 8, 6, 2, 6, 3, 3, 6, 4, 4, 6, 7, 4, 7, 5, 5, 7, 0, 6, 8, 7); val lum = listOf(0.62, 0.34, 0.2, 0.08, -0.12, -0.3, -0.1, 0.22, 0.5, 0.36)
    for (i in span(10)) { val t = ArrayList<Double>(); for (j in span(3)) { val e = f[3 * i + j]; if (e < 6) { t.add(v[2 * e]); t.add(v[2 * e + 1]) } else { t.add(q[2 * (e - 6)]); t.add(q[2 * (e - 6) + 1]) } }; a.flat(t, if (lum[i] >= 0) mixC("#9C84DC", "#FFFFFF", lum[i]) else mixC("#9C84DC", "#24104A", -lum[i]), 1.0) }
    a.on("bp_viral_dna"); val d = ArrayList<Double>(); for (i in span(40)) { val u = i.toDouble() / 39; val w = 0.085 * sin(PI * (0.12 + 0.76 * u)); d.add(cx + w * sin(u * 34)); d.add(hy - 0.085 + 0.17 * u) }; if (c < 0.95) { a.cord(d, 0.0055 * (1 - 0.6 * c), 0.0055 * (1 - 0.6 * c), "#D8324A") }; if (c > 0.4) { val l = ArrayList<Double>(); val m = (c - 0.4) / 0.6; for (i in span(9)) { val u = i.toDouble() / 8; l.add(cx + 0.03 * sin(u * 9) * u); l.add(0.835 + 0.14 * u * m) }; a.cord(l, 0.006, 0.005, "#D8324A") }
}

/** Alyuvar: iki yüzü çukur disk; [tilt] eğiklik (1 tam karşıdan). */
internal fun redCell(a: Art, x: Double, y: Double, r: Double, tilt: Double, rot: Double) {
    if (tilt < 0.4) { a.body(put(cat(listOf(-1.0, 0.0, -0.82, -0.3, -0.45, -0.27, 0.0, -0.13, 0.45, -0.27, 0.82, -0.3, 1.0, 0.0, 0.82, 0.3, 0.45, 0.27, 0.0, 0.13, -0.45, 0.27, -0.82, 0.3), true, 5), x, y, r, rot), "#D0302B", r * 0.24, 5, 1.1); return }
    a.body(ring(x, y, r, r * tilt, rot, 40), "#D0302B", r * 0.28, 5, 1.1); for (i in span(4)) { val u = 0.62 - 0.13 * i.toDouble(); a.flat(ring(x + r * 0.03 * i.toDouble(), y + r * tilt * 0.03 * i.toDouble(), r * u, r * tilt * u, rot, 28), mixC("#C22A26", "#7E1212", 0.16 * (i.toDouble() + 1)), 0.0) }; a.glass(ring(x - r * 0.52, y - r * tilt * 0.56, r * 0.2, r * 0.07, rot - 38, 12), "#FFFFFF", 0.55)
}
/** Akyuvar gövdesi: pütürlü küre. */
private fun whiteCell(a: Art, x: Double, y: Double, r: Double, c: String) { val l = ArrayList<Double>(); for (i in span(36)) { val t = 2 * PI * i.toDouble() / 36; val q = r * (1 + 0.035 * sin(i.toDouble() * 2.7) + 0.02 * noise(i, x)); l.add(x + q * cos(t)); l.add(y + q * sin(t)) }; a.body(cat(l, true, 3), c, r * 0.34, 6, 1.1) }
/** Kan hücreleri; [t] damarda hafif sürüklenme. */
internal fun bloodArt(a: Art, t: Double) {
    val f = listOf(0.2, 0.22, 0.13, 0.95, 0.0, 0.5, 0.75, 0.135, 0.8, 20.0, 1.22, 0.24, 0.125, 0.9, 0.0, 1.18, 0.77, 0.13, 0.6, -25.0, 0.84, 0.88, 0.135, 0.2, 8.0, 0.47, 0.13, 0.105, 0.55, 30.0, 1.33, 0.53, 0.1, 0.25, 70.0, 0.1, 0.5, 0.095, 0.3, -65.0)
    a.on("bp_erythrocyte"); for (i in span(8)) { val w = 0.012 * sin(2 * PI * t / 6 + i.toDouble() * 1.3); redCell(a, f[5 * i] + w, f[5 * i + 1] + 0.01 * cos(2 * PI * t / 6 + i.toDouble()), f[5 * i + 2], f[5 * i + 3], f[5 * i + 4] + 8 * sin(2 * PI * t / 6 + i.toDouble())) }
    val w = 0.008 * sin(2 * PI * t / 6)
    a.on("bp_leukocyte"); whiteCell(a, 0.8 + w, 0.4, 0.2, "#E3DAF2"); for (i in span(60)) { val an = 2 * PI * noise(i, 51.0); val r = 0.17 * sqrt(noise(i, 52.0)); a.dot(0.8 + w + r * cos(an), 0.4 + r * sin(an), 0.0042, "#B79AD6") }; val n = listOf(0.715, 0.43, 0.75, 0.33, 0.845, 0.32, 0.88, 0.42); a.cord(listOf(0.715 + w, 0.43, 0.75 + w, 0.33, 0.845 + w, 0.32, 0.88 + w, 0.42), 0.014, 0.014, "#56358F"); for (i in span(4)) { a.ball(n[2 * i] + w, n[2 * i + 1], 0.048, 0.044, 20 * i.toDouble(), "#6B45A8") }
    a.on("bp_lymphocyte"); whiteCell(a, 0.19 - w, 0.77, 0.122, "#CFE0F5"); a.ball(0.196 - w, 0.772, 0.094, 0.092, 0.0, "#533A9B"); a.on("bp_eosinophil"); whiteCell(a, 1.1 + w, 0.53, 0.105, "#F6DAD2"); for (i in span(46)) { val an = 2 * PI * noise(i, 53.0); val r = 0.09 * sqrt(noise(i, 54.0)); a.dot(1.1 + w + r * cos(an), 0.53 + r * sin(an), 0.0066, "#E8663C") }; a.cord(listOf(1.07 + w, 0.5, 1.1 + w, 0.535, 1.135 + w, 0.55), 0.01, 0.01, "#56358F"); a.ball(1.065 + w, 0.495, 0.036, 0.033, 0.0, "#6B45A8"); a.ball(1.14 + w, 0.555, 0.036, 0.032, 0.0, "#6B45A8")
    a.on("bp_platelet"); val q = listOf(0.4, 0.42, 0.46, 0.5, 1.02, 0.1, 0.67, 0.68, 1.03, 0.72, 0.34, 0.6, 0.66, 0.1, 1.3, 0.92); for (i in span(8)) { val l = ArrayList<Double>(); for (j in span(9)) { val an = 2 * PI * j.toDouble() / 9; val r = 0.026 * (0.75 + 0.55 * noise(i * 9 + j, 55.0)); l.add(q[2 * i] + w * 1.5 + r * cos(an)); l.add(q[2 * i + 1] + r * 0.75 * sin(an)) }; a.body(cat(l, true, 4), "#D9A3D8", 0.012, 3, 0.9); a.dot(q[2 * i] + w * 1.5, q[2 * i + 1], 0.006, "#9B4F9A") }
}

/** Dallanan dendrit; uçlara doğru incelir, dikenli. */
private fun dendrite(a: Art, x: Double, y: Double, ang: Double, len: Double, r: Double, depth: Int, seed: Double) {
    val ex = x + len * cos(rd(ang)); val ey = y + len * sin(rd(ang)); val w = (noise(depth * 5 + 1, seed) - 0.5) * len * 0.5; val l = listOf(x, y, (x + ex) / 2 - w * sin(rd(ang)), (y + ey) / 2 + w * cos(rd(ang)), ex, ey); a.cord(l, r * 1.22, r * 0.78, "#8E4560"); a.cord(l, r, r * 0.6, "#E9A3B8")
    for (i in span(3)) { val q = along(l, 0.3 + 0.25 * i.toDouble()); val s = pick(i % 2 == 0, 1.0, -1.0); a.dot(q[0] - s * (r + 0.004) * sin(rd(ang)), q[1] + s * (r + 0.004) * cos(rd(ang)), 0.0036, "#C96F8D") }
    if (depth > 0) { dendrite(a, ex, ey, ang - 24 - 16 * noise(depth, seed + 0.2), len * 0.74, r * 0.64, depth - 1, seed + 1.7); dendrite(a, ex, ey, ang + 22 + 18 * noise(depth, seed + 0.6), len * 0.7, r * 0.6, depth - 1, seed + 2.9) }
}
internal fun axonY(x: Double): Double = 0.45 + 0.025 * sin(3.4 * (x - 0.5))
/** Nöron: gövde, dendritler, miyelinli akson, uçlar. */
internal fun neuronArt(a: Art) {
    a.on("bp_dendrite"); val d = listOf(-140.0, -95.0, -52.0, 178.0, 140.0, 98.0, 55.0); for (i in span(7)) { val an = d[i]; dendrite(a, 0.36 + 0.075 * cos(rd(an)), 0.45 + 0.08 * sin(rd(an)), an, 0.115 - 0.018 * (i % 3).toDouble(), 0.017, 3, i.toDouble() * 0.77) }
    a.on("bp_axon"); val ax = ArrayList<Double>(); for (i in span(17)) { val x = 0.42 + 1.32 * i.toDouble() / 16; ax.add(x); ax.add(axonY(x)) }; a.tube(ax, 0.03, 0.013, "#E9A3B8", true)
    a.on("bp_axon_end"); val e = listOf(1.88, 0.2, 1.93, 0.32, 1.96, 0.45, 1.93, 0.58, 1.86, 0.7, 1.77, 0.76); val yy = axonY(1.74); for (i in span(6)) { val x = e[2 * i]; val y = e[2 * i + 1]; val l = listOf(1.73, yy, mix(1.74, x, 0.5), mix(yy, y, 0.35), x, y); a.cord(l, 0.0115, 0.0065, "#8E4560"); a.cord(l, 0.0085, 0.0045, "#E9A3B8"); a.ball(x, y, 0.024, 0.024, 0.0, "#DD7F9B") }
    a.on("bp_myelin"); for (i in span(5)) { val x0 = 0.6 + 0.225 * i.toDouble(); val x1 = x0 + 0.188; val l = ArrayList<Double>(); for (j in span(7)) { val x = mix(x0, x1, j.toDouble() / 6); l.add(x); l.add(axonY(x)) }; val top = ArrayList<Double>(); val bot = ArrayList<Double>(); for (j in span(13)) { val u = j.toDouble() / 12; val x = mix(x0, x1, u); val r = 0.05 * pw(max(sin(PI * mix(0.09, 0.91, u)), 0.0), 0.35); top.add(x); top.add(axonY(x) - r); bot.add(x); bot.add(axonY(x) + r) }; for (j in span(13)) { top.add(bot[2 * (12 - j)]); top.add(bot[2 * (12 - j) + 1]) }; a.body(top, "#F1D27C", 0.036, 5, 1.1); for (j in span(2)) { val s = 0.02 + 0.013 * j.toDouble(); a.line(listOf(x0 + 0.02, axonY(x0) + s, (x0 + x1) / 2, axonY((x0 + x1) / 2) + s + 0.004, x1 - 0.02, axonY(x1) + s), "#C99A33", 0.8) }; a.on("bp_schwann"); a.ball((x0 + x1) / 2, axonY((x0 + x1) / 2) - 0.046, 0.026, 0.012, 0.0, "#8E6CC9"); a.on("bp_myelin") }
    a.on("bp_soma"); a.blob(listOf(0.5, 0.45, 0.45, 0.515, 0.42, 0.575, 0.355, 0.575, 0.29, 0.56, 0.265, 0.5, 0.235, 0.445, 0.27, 0.39, 0.295, 0.335, 0.36, 0.325, 0.43, 0.33, 0.45, 0.39), "#E48FA8", 0.07); for (i in span(34)) { val an = 2 * PI * noise(i, 61.0); val r = 0.065 + 0.035 * noise(i, 62.0); a.dot(0.36 + r * cos(an), 0.45 + r * 0.95 * sin(an), 0.0055, "#A85C9B") }; a.on("bp_nucleus"); a.ball(0.36, 0.45, 0.052, 0.052, 0.0, "#8265C4"); a.dot(0.366, 0.446, 0.016, "#3E2A7E")
}
