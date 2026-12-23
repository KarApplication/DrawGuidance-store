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


// v64 K13 (biyoloji): hacimli, gölgeli ders kitabı illüstrasyonu araçları. Işık sol üstten gelir; gölge, içe daraltılmış ve
// ışığa kaydırılmış katmanlarla yapılır (dolgu renkleri düz olduğundan bütün çizicilerde ve dışa aktarmada aynıdır).

/** Catmull-Rom eğrisinin noktaları: [xy] kontrol noktaları, parça başına [n] nokta. */
internal fun cat(xy: List<Double>, closed: Boolean, n: Int): List<Double> {
    val m = xy.size / 2; val r = ArrayList<Double>(); if (m < 3) { return xy }; val seg = if (closed) m else m - 1
    for (i in span(seg)) {
        val a = if (closed) (i + m - 1) % m else max(i - 1, 0); val c = (i + 1) % m; val d = if (closed) (i + 2) % m else min(i + 2, m - 1)
        for (j in span(n)) { val t = j.toDouble() / n.toDouble(); val t2 = t * t; val t3 = t2 * t; val q = -0.5 * t3 + t2 - 0.5 * t; val w = 1.5 * t3 - 2.5 * t2 + 1; val e = -1.5 * t3 + 2 * t2 + 0.5 * t; val f = 0.5 * t3 - 0.5 * t2; r.add(q * xy[2 * a] + w * xy[2 * i] + e * xy[2 * c] + f * xy[2 * d]); r.add(q * xy[2 * a + 1] + w * xy[2 * i + 1] + e * xy[2 * c + 1] + f * xy[2 * d + 1]) }
    }
    if (!closed) { r.add(xy[2 * m - 2]); r.add(xy[2 * m - 1]) }; return r
}
/** Kapalı çokgeni içe [d] kadar daraltıp ([sx],[sy]) kaydırır; içe sığmayan köşeler atılır. */
internal fun inset(xy: List<Double>, d: Double, sx: Double, sy: Double): List<Double> {
    val n = xy.size / 2; val r = ArrayList<Double>(); if (n < 4) { return r }; var area = 0.0
    for (i in span(n)) { val j = (i + 1) % n; area = area + xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1] }
    val o = pick(area > 0, 1.0, -1.0); val lim = d * d * 0.86
    for (i in span(n)) {
        val a = (i + n - 1) % n; val b = (i + 1) % n; val dx = xy[2 * b] - xy[2 * a]; val dy = xy[2 * b + 1] - xy[2 * a + 1]; val l = max(hypot(dx, dy), 1e-9); val x = xy[2 * i] - o * dy / l * d; val y = xy[2 * i + 1] + o * dx / l * d; var ok = true; var j = 0
        while (ok && j < n) { val u = xy[2 * j] - x; val v = xy[2 * j + 1] - y; if (u * u + v * v < lim) { ok = false }; j = j + 1 }
        if (ok) { r.add(x + sx); r.add(y + sy) }
    }
    return r
}
/** Orta çizgi boyunca [r1]'den [r2]'ye değişen kalınlıkta boru; [round] uçları yuvarlak. [side] kaydırma (ışık katmanları). */
internal fun pipe(xy: List<Double>, r1: Double, r2: Double, round: Boolean, side: Double): List<Double> {
    val n = xy.size / 2; val lx = ArrayList<Double>(); val rx = ArrayList<Double>(); if (n < 2) { return lx }
    for (i in span(n)) { val a = max(i - 1, 0); val b = min(i + 1, n - 1); val dx = xy[2 * b] - xy[2 * a]; val dy = xy[2 * b + 1] - xy[2 * a + 1]; val l = max(hypot(dx, dy), 1e-9); val r = mix(r1, r2, i.toDouble() / (n - 1).toDouble()); val e = (dy * 0.3 - dx * 0.36) / l * r * side; val sx = pick(round, -r * side * 0.3, -e * dy / l); val sy = pick(round, -r * side * 0.36, e * dx / l); val x = xy[2 * i] + sx; val y = xy[2 * i + 1] + sy; val k = r * (1 - side); lx.add(x - dy / l * k); lx.add(y + dx / l * k); rx.add(x + dy / l * k); rx.add(y - dx / l * k)
        if (round && i == n - 1) { val an = atan2(dx, -dy); for (j in span(5)) { val t = an - PI * (j.toDouble() + 1) / 6; lx.add(x + k * cos(t)); lx.add(y + k * sin(t)) } } }
    for (i in span(n)) { val j = n - 1 - i; lx.add(rx[2 * j]); lx.add(rx[2 * j + 1]) }
    if (round) { val dx = xy[2] - xy[0]; val dy = xy[3] - xy[1]; val x = xy[0] - r1 * side * 0.3; val y = xy[1] - r1 * side * 0.36; val k = r1 * (1 - side); val an = atan2(-dx, dy); for (j in span(5)) { val t = an - PI * (j.toDouble() + 1) / 6; lx.add(x + k * cos(t)); lx.add(y + k * sin(t)) } }
    return lx
}
/** [xy]'nin [t] oranındaki yeri ve yönü: x, y, açı (radyan). */
internal fun place(xy: List<Double>, t: Double): List<Double> { val a = along(xy, max(t - 0.01, 0.0)); val b = along(xy, min(t + 0.01, 1.0)); val c = along(xy, t); return listOf(c[0], c[1], atan2(b[1] - a[1], b[0] - a[0])) }
/** Yerel noktaları [s] ile ölçekler, [rot] derece döndürür, ([x],[y])'ye taşır. */
internal fun put(l: List<Double>, x: Double, y: Double, s: Double, rot: Double): List<Double> { val c = cos(rd(rot)) * s; val n = sin(rd(rot)) * s; val r = ArrayList<Double>(); for (i in span(l.size / 2)) { r.add(x + l[2 * i] * c - l[2 * i + 1] * n); r.add(y + l[2 * i] * n + l[2 * i + 1] * c) }; return r }
/** Elipsin [n] noktası. */
internal fun ring(x: Double, y: Double, rx: Double, ry: Double, rot: Double, n: Int): List<Double> { val c = cos(rd(rot)); val s = sin(rd(rot)); val r = ArrayList<Double>(); for (i in span(n)) { val a = 2 * PI * i.toDouble() / n.toDouble(); val u = rx * cos(a); val v = ry * sin(a); r.add(x + u * c - v * s); r.add(y + u * s + v * c) }; return r }
/** Belirlenimci 0..1 sayı ([i] sıra, [s] tohum). */
internal fun noise(i: Int, s: Double): Double = md(sin(i.toDouble() * 12.9898 + s * 78.233) * 43758.5453, 1.0)

/** Resim kalemi: çizimi ([ox],[oy]) + [k]·(x,y)'ye taşır; [mark] bölümü sarıya boyanır, ötekiler soluklaşır. */
internal class Art(val p: Pen, val ox: Double, val oy: Double, val k: Double, val mark: String) {
    var cur: String = "art"
    /** Bundan sonraki çizimlerin bölümü. */
    internal fun on(id: String) { cur = id }
    internal fun tone(c: String): String = if (mark == "" || mark == "mark_none") c else if (cur == mark) mixC(c, "#FFE600", 0.65) else mixC(c, "#FFFFFF", 0.5)
    internal fun edge(c: String): String = tone(mixC(c, "#1A0E12", 0.58))
    private fun name(): String = if (cur == mark) "mark" else cur
    internal fun tr(xy: List<Double>): List<Double> { val r = ArrayList<Double>(); for (i in span(xy.size / 2)) { r.add(ox + k * xy[2 * i]); r.add(oy + k * xy[2 * i + 1]) }; return r }
    /** Düz renkli çokgen; [w] kenar kalınlığı (0: kenarsız). */
    internal fun flat(xy: List<Double>, c: String, w: Double) { if (xy.size < 6) { return }; val q = p.poly(tr(xy), true).fill(tone(c)); if (w > 0) { q.stroke(edge(c)).wd(w * k) } else { q.noStroke() }; q.tag(name()) }
    internal fun glass(xy: List<Double>, c: String, a: Double) { if (xy.size < 6) { return }; p.poly(tr(xy), true).fill(tone(c)).noStroke().op(a).tag(name()) }
    /** Hacimli gövde: kenarı koyu, ışık alan yanı açık; [d] gölgenin derinliği, [n] katman. */
    internal fun body(xy: List<Double>, c: String, d: Double, n: Int, w: Double) {
        val dark = mixC(c, "#24060F", 0.3); flat(xy, dark, w); val light = mixC(c, "#FFFFFF", 0.3)
        for (i in span(n)) { val t = (i.toDouble() + 1) / n.toDouble(); val q = inset(xy, d * t, -d * t * 0.24, -d * t * 0.3); val z = if (t < 0.6) mixC(dark, c, t / 0.6) else mixC(c, light, (t - 0.6) / 0.4); if (q.size > 10) { p.poly(tr(q), true).fill(tone(z)).noStroke().tag(name()) } }
    }
    /** Çukur (kesitte boşluk): ortası koyu. */
    internal fun hollow(xy: List<Double>, c: String, d: Double, n: Int, w: Double) {
        val dark = mixC(c, "#24060F", 0.42); flat(xy, mixC(c, "#FFFFFF", 0.18), w)
        for (i in span(n)) { val t = (i.toDouble() + 1) / n.toDouble(); val q = inset(xy, d * t, d * t * 0.2, d * t * 0.24); if (q.size > 10) { p.poly(tr(q), true).fill(tone(mixC(c, dark, t))).noStroke().tag(name()) } }
    }
    internal fun blob(xy: List<Double>, c: String, d: Double) { body(cat(xy, true, 7), c, d, 7, 1.1) }
    internal fun cave(xy: List<Double>, c: String, d: Double) { hollow(cat(xy, true, 7), c, d, 4, 1.0) }
    /** Küre ya da elipsoit. */
    internal fun ball(x: Double, y: Double, rx: Double, ry: Double, rot: Double, c: String) {
        val m = if (max(rx, ry) < 0.02) 14 else 28; val dark = mixC(c, "#24060F", 0.3); flat(ring(x, y, rx, ry, rot, m), dark, 0.9); val n = if (max(rx, ry) < 0.02) 2 else 4; val light = mixC(c, "#FFFFFF", 0.5)
        for (i in span(n)) { val t = (i.toDouble() + 1) / n.toDouble(); val z = if (t < 0.6) mixC(dark, c, t / 0.6) else mixC(c, light, (t - 0.6) / 0.4); p.poly(tr(ring(x - rx * 0.26 * t, y - ry * 0.3 * t, rx * (1 - 0.68 * t), ry * (1 - 0.68 * t), rot, m)), true).fill(tone(z)).noStroke().tag(name()) }
        if (n == 4) { p.poly(tr(ring(x - rx * 0.34, y - ry * 0.4, rx * 0.16, ry * 0.11, rot, 12)), true).fill("#FFFFFF").noStroke().op(0.7).tag(name()) }
    }
    /** Hacimli boru (damar, bronş, bağırsak). */
    internal fun tube(xy: List<Double>, r1: Double, r2: Double, c: String, round: Boolean) {
        val q = cat(xy, false, 7); val dark = mixC(c, "#24060F", 0.32); flat(pipe(q, r1, r2, round, 0.0), dark, 1.0)
        for (i in span(4)) { val s = 0.24 + 0.2 * i.toDouble(); val z = listOf(mixC(dark, c, 0.6), c, mixC(c, "#FFFFFF", 0.22), mixC(c, "#FFFFFF", 0.45))[i]; p.poly(tr(pipe(q, r1, r2, round, s)), true).fill(tone(z)).noStroke().tag(name()) }
    }
    /** Kenarsız boru katmanı (renk geçişli damar için). */
    internal fun tubeRaw(q: List<Double>, r: Double, c: String) { val dark = mixC(c, "#24060F", 0.32); p.poly(tr(pipe(q, r, r, false, 0.0)), true).fill(tone(dark)).noStroke().tag(name()); for (i in span(4)) { val s = 0.24 + 0.2 * i.toDouble(); val z = listOf(mixC(dark, c, 0.6), c, mixC(c, "#FFFFFF", 0.22), mixC(c, "#FFFFFF", 0.45))[i]; p.poly(tr(pipe(q, r, r, false, s)), true).fill(tone(z)).noStroke().tag(name()) } }
    /** Düz renkli, ölçekle büyüyen çizgi (lif, sinir, iplik). */
    internal fun cord(xy: List<Double>, r1: Double, r2: Double, c: String) { p.poly(tr(pipe(cat(xy, false, 5), r1, r2, true, 0.0)), true).fill(tone(c)).noStroke().tag(name()) }
    /** İnce çizgi. */
    internal fun line(xy: List<Double>, c: String, w: Double) { p.poly(tr(cat(xy, false, 6))).stroke(tone(c)).wd(w * k).tag(name()) }
    internal fun poly(xy: List<Double>, c: String, w: Double) { p.poly(tr(xy)).stroke(tone(c)).wd(w * k).tag(name()) }
    internal fun dot(x: Double, y: Double, r: Double, c: String) { p.poly(tr(ring(x, y, r, r, 0.0, if (r < 0.006) 8 else 16)), true).fill(tone(c)).noStroke().tag(name()) }
    internal fun arrow(x1: Double, y1: Double, x2: Double, y2: Double, c: String) { p.vec(ox + k * x1, oy + k * y1, ox + k * x2, oy + k * y2, "", c) }
}
