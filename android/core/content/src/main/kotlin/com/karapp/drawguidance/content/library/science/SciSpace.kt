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

// v64 K13 (fen planı F6): uzayın eskiden sabit olan şekilleri canlanır oldu: Güneş sistemi, gece–gündüz, mevsimler, Ay'ın evreleri,
// tutulmalar, kuyruklu yıldız, gökada, roket, uydu. Kimlikler aynıdır; varsayılan durgun görünüm eski çizime uyar.

private const val SUN_C = "#FDB813"
private const val SEA = "#42A5F5"
private const val LAND = "#66BB6A"
private const val NIGHT = "#1A237E"

/** Kıtaların kaba sınırları (boylam doğu +, enlem kuzey +). */
private val lands: List<List<Double>> = listOf(
    listOf(-17.0, 15.0, -10.0, 30.0, -6.0, 35.0, 10.0, 37.0, 20.0, 32.0, 32.0, 31.0, 37.0, 20.0, 43.0, 12.0, 51.0, 11.0, 40.0, -5.0, 40.0, -16.0, 33.0, -27.0, 26.0, -34.0, 18.0, -34.0, 12.0, -17.0, 12.0, -5.0, 9.0, 4.0, -8.0, 5.0),
    listOf(-9.0, 37.0, -9.0, 43.0, -2.0, 44.0, -4.0, 48.0, 8.0, 54.0, 10.0, 58.0, 20.0, 56.0, 28.0, 60.0, 18.0, 62.0, 22.0, 66.0, 12.0, 60.0, 5.0, 60.0, 18.0, 70.0, 45.0, 67.0, 70.0, 73.0, 105.0, 77.0, 140.0, 73.0, 178.0, 68.0, 163.0, 60.0, 157.0, 52.0, 155.0, 59.0, 140.0, 55.0, 130.0, 42.0, 126.0, 35.0, 121.0, 38.0, 121.0, 29.0, 108.0, 20.0, 107.0, 10.0, 100.0, 13.0, 103.0, 2.0, 97.0, 17.0, 89.0, 22.0, 80.0, 14.0, 77.0, 8.0, 73.0, 20.0, 67.0, 25.0, 57.0, 26.0, 50.0, 30.0, 57.0, 22.0, 45.0, 13.0, 35.0, 29.0, 36.0, 36.0, 27.0, 38.0, 22.0, 37.0, 14.0, 45.0, 16.0, 38.0, 9.0, 44.0, 0.0, 39.0),
    listOf(-165.0, 62.0, -160.0, 70.0, -125.0, 70.0, -95.0, 70.0, -82.0, 66.0, -94.0, 60.0, -80.0, 52.0, -76.0, 62.0, -65.0, 59.0, -56.0, 52.0, -65.0, 45.0, -75.0, 38.0, -81.0, 27.0, -84.0, 30.0, -97.0, 27.0, -96.0, 19.0, -88.0, 21.0, -83.0, 10.0, -95.0, 16.0, -106.0, 23.0, -112.0, 30.0, -124.0, 42.0, -130.0, 54.0, -150.0, 60.0),
    listOf(-80.0, 8.0, -62.0, 10.0, -50.0, 0.0, -35.0, -7.0, -40.0, -22.0, -55.0, -35.0, -65.0, -42.0, -68.0, -54.0, -74.0, -50.0, -71.0, -18.0, -81.0, -5.0),
    listOf(-55.0, 62.0, -45.0, 60.0, -22.0, 70.0, -20.0, 80.0, -50.0, 82.0, -68.0, 77.0, -53.0, 68.0), listOf(114.0, -22.0, 130.0, -12.0, 142.0, -11.0, 153.0, -27.0, 148.0, -38.0, 130.0, -32.0, 116.0, -34.0),
    listOf(0.0, -70.0, 45.0, -67.0, 90.0, -67.0, 135.0, -67.0, 170.0, -76.0, -150.0, -77.0, -100.0, -73.0, -60.0, -65.0, -30.0, -76.0),
)
/** Küre üzerindeki yer: sağa x, yukarı y, bize doğru z ([rot] dönme, [tilt] eksenin sağa yatıklığı; derece). */
private fun onGlobe(lon: Double, lat: Double, rot: Double, tilt: Double): List<Double> { val l = rd(lon + rot); val f = rd(lat); val x = cos(f) * sin(l); val y = sin(f); val c = cos(rd(tilt)); val s = sin(rd(tilt)); return listOf(x * c + y * s, y * c - x * s, cos(f) * cos(l)) }
/** Dünya: dönen kıtalar, istenirse karanlık yarısı ([sun] Güneş'in yönü, derece; 999: yok). */
private fun earth(p: Pen, x: Double, y: Double, r: Double, rot: Double, tilt: Double, sun: Double) {
    p.circle(x, y, r).fill(SEA).wd(1.1).tag("earth")
    for (l in lands) {
        // ön yarıya kesilir; kenardan çıkıp girdiği yer çember boyunca birleşir
        val n = l.size / 2; val q = ArrayList<Double>(); val m = n * 3; var lx = 9.0; var ly = 9.0
        for (i in span(m)) {
            val a = i / 3; val b = (a + 1) % n; val t = (i % 3).toDouble() / 3; var d = l[2 * b] - l[2 * a]; if (d > 180) { d = d - 360 }; if (d < -180) { d = d + 360 }
            val u = onGlobe(l[2 * a] + d * t, mix(l[2 * a + 1], l[2 * b + 1], t), rot, tilt); val t2 = t + 1.0 / 3; val w = onGlobe(l[2 * a] + d * t2, mix(l[2 * a + 1], l[2 * b + 1], t2), rot, tilt)
            if (u[2] >= 0) { q.add(x + r * u[0]); q.add(y - r * u[1]) }
            if ((u[2] >= 0) != (w[2] >= 0)) {
                val k = u[2] / (u[2] - w[2]); val cx = mix(u[0], w[0], k); val cy = mix(u[1], w[1], k); val h = max(hypot(cx, cy), 1e-9); val ex = cx / h; val ey = cy / h
                if (w[2] >= 0 && lx < 5) { q.addAll(rim(x, y, r, atan2(ly, lx), atan2(ey, ex))) }
                q.add(x + r * ex); q.add(y - r * ey); if (w[2] < 0) { lx = ex; ly = ey } else { lx = 9.0 }
            }
        }
        if (lx < 5 && q.size > 4) { val fx = (q[0] - x) / r; val fy = (y - q[1]) / r; q.addAll(rim(x, y, r, atan2(ly, lx), atan2(fy, fx))) }
        if (q.size > 4) { p.poly(q, true).fill(LAND).noStroke() }
    }
    if (sun < 900) { val q = ArrayList<Double>(); for (i in span(25)) { val a = rd(sun + 90 + 180 * i.toDouble() / 24); q.add(x + r * cos(a)); q.add(y + r * sin(a)) }; p.poly(q, true).fill(NIGHT).noStroke().op(0.5).tag("night") }
    p.circle(x, y, r).wd(1.1)
}
/** Kenar çemberinde [a]'dan [b]'ye kısa yoldan ara noktalar. */
private fun rim(x: Double, y: Double, r: Double, a: Double, b: Double): List<Double> { val q = ArrayList<Double>(); var d = b - a; if (d > PI) { d = d - 2 * PI }; if (d < -PI) { d = d + 2 * PI }; for (i in span(7)) { val t = a + d * (i.toDouble() + 1) / 8; q.add(x + r * cos(t)); q.add(y - r * sin(t)) }; return q }
private fun star5(p: Pen, x: Double, y: Double, r: Double, k: Double, n: Int): List<Double> { val q = ArrayList<Double>(); for (i in span(2 * n)) { val a = -PI / 2 + PI * i.toDouble() / n.toDouble(); val s = pick(i % 2 == 0, r, r * k); q.add(x + s * cos(a)); q.add(y + s * sin(a)) }; return q }
private fun sunDisc(p: Pen, x: Double, y: Double, r: Double, rays: Boolean) { if (rays) { p.poly(star5(p, x, y, r * 1.35, 0.756, 14), true).fill("#FFE082").noStroke() }; p.circle(x, y, r).fill(SUN_C).wd(1.1).tag("sun") }

/** Gezegen: yatay kuşaklar ve halka. */
private fun planet(p: Pen, i: Int, x: Double, y: Double, r: Double) {
    val c = listOf("#9E9E9E", "#E8C27A", SEA, "#D35400", "#D9A066", "#E3C07B", "#8FD3E0", "#3F6FD8")[i]
    if (i == 2) { earth(p, x, y, r, -20.0, 23.0, 999.0) } else if (i == 4) {
        p.circle(x, y, r).fill(c).wd(1.0); for (b in listOf(listOf(-0.5, -0.3), listOf(0.0, 0.15), listOf(0.35, 0.5))) { p.poly(band(x, y, r, b[0], b[1]), true).fill(sel(b[0] > 0.2, "#E9C79B", "#B97A45")).noStroke() }; p.oval(x + 0.3 * r, y + 0.25 * r, 0.18 * r, 0.1 * r).fill("#C0504D").noStroke(); p.circle(x, y, r).wd(1.0)
    } else if (i == 5) { p.poly(tilted(x, y, r * 2.1, r * 0.55, 180.0)).stroke("#B08D4A").wd(2.2); p.circle(x, y, r).fill(c).wd(1.0); p.poly(tilted(x, y, r * 2.1, r * 0.55, 0.0)).stroke("#B08D4A").wd(2.2) } else { p.circle(x, y, r).fill(c).wd(1.0) }
}
private fun band(x: Double, y: Double, r: Double, a: Double, b: Double): List<Double> { val q = ArrayList<Double>(); for (i in span(13)) { val t = mix(a, b, i.toDouble() / 12); q.add(x - r * sqrt(max(1 - t * t, 0.0))); q.add(y + r * t) }; for (i in span(13)) { val t = mix(b, a, i.toDouble() / 12); q.add(x + r * sqrt(max(1 - t * t, 0.0))); q.add(y + r * t) }; return q }
private fun tilted(x: Double, y: Double, rx: Double, ry: Double, s: Double): List<Double> { val q = ArrayList<Double>(); val c = cos(rd(-18.0)); val n = sin(rd(-18.0)); for (i in span(25)) { val a = rd(s + 180 * i.toDouble() / 24); val u = rx * cos(a); val w = ry * sin(a); q.add(x + u * c - w * n); q.add(y + u * n + w * c) }; return q }

internal object SolarSystemModel : SciModel("sci.space.solar_system", "Güneş sistemi", 1.8, 1.0, "gezegenler, yörünge, Güneş, Merkür, Venüs, Dünya, Mars, Jüpiter, Satürn, Uranüs, Neptün") {
    override val defs = listOf(optP("view", "Görünüm", listOf("ss_row", "ss_orbit")), togP("names", "Etiketler", "ss_names"))
    override fun motionPeriod(v: ParamValues): Double? = 20.0
    /** Bir canlandırma turunda atılan tur (gerçek sıraya uygun, uzaktaki yavaş). */
    private fun turns(i: Int): Double = listOf(10.0, 7.0, 5.0, 4.0, 3.0, 2.0, 1.0, 1.0)[i]
    override fun paint(p: Pen, v: ParamValues) {
        val nm8 = listOf("Merkür", "Venüs", "Dünya", "Mars", "Jüpiter", "Satürn", "Uranüs", "Neptün"); val t = tm(v) / 20; val on = v.time != null; val lab = v.text("names") != ""
        if (v.text("view") == "ss_orbit") {
            val a = listOf(0.16, 0.235, 0.32, 0.4, 0.53, 0.66, 0.77, 0.86); val r = listOf(0.014, 0.02, 0.022, 0.018, 0.05, 0.04, 0.03, 0.03); val st = listOf(40.0, 160.0, 250.0, 330.0, 200.0, 20.0, 130.0, 300.0); val k = 0.53
            for (x in a) { p.oval(0.9, 0.5, x, x * k).wd(0.6) }; for (i in span(60)) { val g = 2 * PI * noise(i, 5.0) + 2 * PI * t * 3; val x = 0.462 + 0.03 * noise(i, 6.0); p.circle(0.9 + x * cos(g), 0.5 + x * k * sin(g), 0.003 + 0.003 * noise(i, 7.0)).fill("#8D8D8D").noStroke() }
            // Güneş'in arkasındakiler önce, öndekiler sonra çizilir
            for (s in span(2)) { if (s == 1) { sunDisc(p, 0.9, 0.5, 0.07, true) }; for (i in span(8)) { val g = rd(st[i]) - 2 * PI * turns(i) * t; val x = 0.9 + a[i] * cos(g); val y = 0.5 + a[i] * k * sin(g); if ((sin(g) >= 0) == (s == 1)) { planet(p, i, x, y, r[i]) } } }
            if (lab) { for (i in span(8)) { val g = rd(st[i]) - 2 * PI * turns(i) * t; p.txt(0.9 + a[i] * cos(g), 0.5 + a[i] * k * sin(g) + r[i] + 0.035, nm8[i], 0.045) } }
            return
        }
        val sx = -0.2; val y = 0.5; val sr = 0.36; val px = listOf(0.25, 0.34, 0.44, 0.54, 0.76, 1.09, 1.4, 1.64); val pr = listOf(0.016, 0.028, 0.03, 0.022, 0.095, 0.075, 0.052, 0.05)
        for (x in px) { val r = x - sx; val a = dg(min(acos((0.02 - sx) / r), asin(min(1.0, 0.46 / r)))); p.arc(sx, y, r, r, -a, 2 * a).wd(0.6) }
        val rb = 0.845; for (i in span(46)) { val ab = asin(0.44 / rb); val f = md(noise(i, 4.0) + t * 3, 1.0); val g = ab * (1 - 2 * f); val r = rb + (noise(i, 5.0) - 0.5) * 0.05; p.circle(sx + r * cos(g), y + r * sin(g), 0.004 + 0.004 * noise(i, 6.0)).fill("#8D8D8D").noStroke() }
        val h = sqrt(sr * sr - sx * sx); val a0 = atan2(-h, 0.2); val q = ArrayList<Double>(); for (i in span(33)) { val g = mix(a0, -a0, i.toDouble() / 32); q.add(sx + sr * cos(g)); q.add(y + sr * sin(g)) }; p.poly(q, true).fill(SUN_C).wd(1.2)
        for (i in span(8)) {
            // görünen yay boyunca ilerler; uçlarda küçülüp kaybolur, öbür uçtan girer
            val r = px[i] - sx; val lim = asin(min(1.0, 0.43 / r)); val w = pick(on, md(0.5 + turns(i) * t, 1.0), 0.5); val g = lim * (1 - 2 * w); val z = sc(min(w, 1 - w) * 9, 0.0, 1.0); val x = sx + r * cos(g); val c = y + r * sin(g)
            if (z > 0.05 && x > pr[i]) { planet(p, i, x, sc(c, pr[i], 1 - pr[i]), pr[i] * z); if (lab && z > 0.9) { p.txt(x, sc(c + pr[i] * pick(i == 5, 1.5, 1.0) + 0.04 + pick(i % 2 == 1 && i < 4, 0.05, 0.0), 0.0, 0.97), nm8[i], 0.045) } }
        }
    }
}

internal object DayNightModel : SciModel("sci.space.day_night", "Gece ve gündüz", 1.6, 1.0, "Dünya'nın dönmesi, eksen, gündüz, gece, Güneş ışınları") {
    override val defs = listOf(angP("rot", "φ", "Dünya'nın dönmesi", 0.0, 0.0, 360.0, 15.0), numP("lat", "E", "Enlem", 40.0, -90.0, 90.0, 5.0, "°"), numP("dec", "δ", "Güneş'in dik geldiği enlem", -23.5, -23.5, 23.5, 0.5, "°"), togP("place", "Etiketler", "dn_place"))
    private fun day(v: ParamValues): Double = 24 / PI * acos(sc(-tan(rd(v["lat"])) * tan(rd(v["dec"])), -1.0, 1.0))
    override val derived = listOf(Derived("N", "Gündüz süresi", "h", "lat") { 24 / PI * acos(sc(-tan(rd(it["lat"])) * tan(rd(it["dec"])), -1.0, 1.0)) })
    override val labelSize = 0.05f
    override fun label(v: ParamValues): List<String> = if (v.text("place") == "") listOf("") else listOf("N = 24/π·arccos(−tanE·tanδ)", "N = ${nm(day(v))} h")
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        for (i in span(5)) { val y = 0.2 + i.toDouble() * 0.15; p.vec(0.04, y, 0.5, y, "", "#F9A825") }
        val x = 1.0; val y = 0.52; val r = 0.34; val k = -v["dec"]; val rot = v["rot"] + md(45 * tm(v), 360.0) - 20; earth(p, x, y, r, rot, k, 180.0)
        val c = cos(rd(k)); val s = sin(rd(k)); val q = ArrayList<Double>(); for (i in span(25)) { val a = PI * i.toDouble() / 24; val u = r * cos(a); val w = r * 0.25 * sin(a); q.add(x + u * c - w * s); q.add(y + u * s + w * c) }; p.poly(q).stroke(Sc.RED).wd(0.9)
        p.line(x + (r + 0.12) * s, y - (r + 0.12) * c, x - (r + 0.1) * s, y + (r + 0.1) * c).wd(1.2)
        // eksendeki dönme oku
        val o = ArrayList<Double>(); for (i in span(25)) { val a = rd(20 + 300 * i.toDouble() / 24); val u = 0.08 * cos(a); val w = -(r + 0.05) + 0.025 * sin(a); o.add(x + u * c - w * s); o.add(y + u * s + w * c) }; p.poly(o).wd(1.0); val hx = 0.075; val hy = -(r + 0.041); val dx = 0.75; val dy = -0.66; p.head(x + hx * c - hy * s, y + hx * s + hy * c, dx * c - dy * s, dx * s + dy * c)
        p.txt(x + (r + 0.16) * s + 0.04, y - (r + 0.16) * c, "K", 0.07); p.txt(0.6, 0.92, "gündüz", 0.065); p.txt(1.38, 0.92, "gece", 0.065)
        if (v.text("place") != "") {
            // seçilen enlemdeki yer: aydınlıktaysa sarı, karanlıktaysa koyu; arkadaysa içi boş
            val ring = ArrayList<Double>(); for (i in span(61)) { val g = onGlobe(-180 + 6 * i.toDouble(), v["lat"], 0.0, k); if (g[2] >= 0) { ring.add(x + r * g[0]); ring.add(y - r * g[1]) } }; if (ring.size > 3) { p.poly(ring).stroke("#6A1B9A").wd(0.9) }
            val g = onGlobe(30.0, v["lat"], rot, k); val m = p.circle(x + r * g[0], y - r * g[1], 0.02).wd(1.1).tag("place"); if (g[2] >= 0) { m.fill(sel(g[0] < 0, "#FFEB3B", "#5C6BC0")) }
            val h = md(12 + (30 + rot + 90) / 15, 24.0); val mi = floor(md(h, 1.0) * 60 + 1e-6); p.txt(1.42, 0.12, "${floor(h).toInt()}:${sel(mi < 10, "0", "")}${mi.toInt()}", 0.075); p.txt(1.42, 0.2, sel(g[0] < 0, "gündüz", "gece"), 0.055)
        }
    }
}

internal object SeasonsModel : SciModel("sci.space.seasons", "Mevsimlerin oluşumu", 2.0, 1.0, "mevsim, eksen eğikliği, yörünge, gündönümü, ekinoks, Dünya, Güneş") {
    override val defs = listOf(intP("n", "n", "Yılın günü (0: gösterme)", 0.0, 0.0, 365.0))
    override val derived = listOf(Derived("δ", "Güneş'in dik geldiği enlem", "°", null) { -23.44 * cos(2 * PI * (it["n"] + 10) / 365) })
    override val labelSize = 0.05f
    override fun motionPeriod(v: ParamValues): Double? = 12.0
    private fun day(v: ParamValues): Double = if (v.time == null) v["n"] else md(80 + 365 * tm(v) / 12, 365.0)
    override fun label(v: ParamValues): List<String> { val n = day(v); if (n == 0.0) { return listOf("") }; val q = md(n - 80, 365.0); val dec = -23.44 * cos(2 * PI * (n + 10) / 365); val late = sel(q < 276, "Kuzeyde sonbahar, güneyde ilkbahar", "Kuzeyde kış, güneyde yaz"); val mid = sel(q < 186.5, "Kuzeyde yaz, güneyde kış", late); return listOf("δ = ${nm(dec, 1)}°", sel(q < 92.5, "Kuzeyde ilkbahar, güneyde sonbahar", mid)) }
    private fun globe(p: Pen, x: Double, y: Double, r: Double, rot: Double) { val c = cos(rd(23.5)); val s = sin(rd(23.5)); earth(p, x, y, r, rot, 23.5, dg(atan2(0.5 - y, 1 - x))); p.line(x + (r + 0.035) * s, y - (r + 0.035) * c, x - (r + 0.035) * s, y + (r + 0.035) * c).wd(1.1); p.line(x - r * c, y - r * s, x + r * c, y + r * s).stroke(Sc.RED).wd(0.6) }
    override fun paint(p: Pen, v: ParamValues) {
        val ox = 0.76; val oy = 0.3; val r = 0.085; p.oval(1.0, 0.5, ox, oy).dashed().wd(0.8); p.head(1 - ox * 0.707, 0.5 + oy * 0.707, 0.55, 0.21); sunDisc(p, 1.0, 0.5, 0.1, true); val n = day(v)
        val d = listOf(172.0, 266.0, 355.0, 80.0); val names = listOf("21 Haziran", "23 Eylül", "21 Aralık", "21 Mart"); val ly = listOf(0.69, 0.96, 0.69, 0.04)
        for (i in span(4)) { val a = PI / 2 * (2 - i.toDouble()); val x = 1 + ox * cos(a); val y = 0.5 + oy * sin(a); val gap = abs(md(d[i] - n + 182.5, 365.0) - 182.5); if (n == 0.0 || gap > 13) { globe(p, x, y, pick(n == 0.0, r, r * 0.8), -20.0) }; p.txt(x, ly[i], names[i], 0.065) }
        // yörüngede ilerleyen Dünya (ekseni hep aynı yöne eğik)
        if (n != 0.0) { val a = -PI / 2 - 2 * PI * (n - 80) / 365; val x = 1 + ox * cos(a); val y = 0.5 + oy * sin(a); globe(p, x, y, r, md(n, 5.0) * 72 - 20); p.circle(x, y, r + 0.016).stroke(Sc.RED).wd(1.6).tag("now") }
    }
}

/** Ay evresi simgesi: [g] 0 yeni ay, 180 dolunay (Kuzey yarımküreden). */
private fun phase(p: Pen, x: Double, y: Double, r: Double, g: Double) {
    p.circle(x, y, r).fill("#546E7A").wd(0.9); val w = g <= 180; val k = cos(rd(pick(w, g, 360 - g))); val s = pick(w, 1.0, -1.0); val q = ArrayList<Double>()
    for (i in span(25)) { val a = rd(-90 + 180 * i.toDouble() / 24); q.add(x + s * r * cos(a)); q.add(y + r * sin(a)) }; for (i in span(25)) { val a = rd(90 - 180 * i.toDouble() / 24); q.add(x + s * k * r * cos(a)); q.add(y + r * sin(a)) }
    p.poly(q, true).fill("#FFF59D").noStroke(); p.circle(x, y, r).wd(0.9)
}
private fun halfLit(p: Pen, x: Double, y: Double, r: Double) { p.circle(x, y, r).fill("#546E7A").wd(0.8); val q = ArrayList<Double>(); for (i in span(17)) { val a = rd(90 + 180 * i.toDouble() / 16); q.add(x + r * cos(a)); q.add(y + r * sin(a)) }; p.poly(q, true).fill("#FFF59D").noStroke(); p.circle(x, y, r).wd(0.8) }

internal object MoonPhasesModel : SciModel("sci.space.moon_phases", "Ay'ın evreleri", 1.25, 1.0, "Ay, evre, yeni ay, ilk dördün, dolunay, son dördün, hilal") {
    override val defs = listOf(numP("d", "d", "Ay'ın yaşı (0: gösterme)", 0.0, 0.0, 29.5, 0.5, "gün"))
    override val derived = listOf(Derived("P", "Aydınlık bölüm", "%", null) { 50 * (1 - cos(2 * PI * it["d"] / 29.53)) })
    override fun motionPeriod(v: ParamValues): Double? = 12.0
    override fun paint(p: Pen, v: ParamValues) {
        val x = 0.72; val y = 0.5; val r = 0.22; val ro = 0.4; val on = v.time != null || v["d"] > 0; val g = if (v.time != null) md(30 * tm(v), 360.0) else 360 * v["d"] / 29.53
        for (i in span(5)) { val q = 0.14 + i.toDouble() * 0.18; p.vec(0.02, q, 0.2, q, "", "#F9A825") }
        p.circle(x, y, r).dashed().wd(0.7); p.head(x + r * cos(rd(157.5)), y + r * sin(rd(157.5)), 0.38, 0.92); earth(p, x, y, 0.065, -20.0 + 12 * g, 0.0, 180.0)
        for (k in span(8)) {
            val f = 45 * k.toDouble(); val a = rd(180 - f); val gap = abs(md(f - g + 180, 360.0) - 180); if (!on || gap > 22) { halfLit(p, x + r * cos(a), y + r * sin(a), pick(on, 0.028, 0.04)) }
            if (!on || gap > 13) { phase(p, x + ro * cos(a), y + ro * sin(a), pick(on, 0.036, 0.045), f) }; p.line(x + (r + 0.05) * cos(a), y + (r + 0.05) * sin(a), x + (ro - 0.055) * cos(a), y + (ro - 0.055) * sin(a)).dotted().wd(0.7)
        }
        if (on) {
            val a = rd(180 - g); halfLit(p, x + r * cos(a), y + r * sin(a), 0.045); p.circle(x + r * cos(a), y + r * sin(a), 0.056).stroke(Sc.RED).wd(1.4).tag("now"); phase(p, x + ro * cos(a), y + ro * sin(a), 0.052, g); p.circle(x + ro * cos(a), y + ro * sin(a), 0.063).stroke(Sc.RED).wd(1.4)
            val n = md(floor((g + 22.5) / 45), 8.0).toInt(); p.txtL(0.02, 0.04, listOf("Yeni ay", "Hilal", "İlk dördün", "Şişkin ay", "Dolunay", "Şişkin ay", "Son dördün", "Hilal")[n], 0.055); p.txtL(0.02, 0.965, "P = ${nm(50 * (1 - cos(rd(g))), 0)} %", 0.055)
        }
    }
}

/** Doğrunun ((x1,y1)-(x2,y2)) çembere ilk değdiği yer; değmezse x = [far] çizgisindeki yeri. */
private fun hit(x1: Double, y1: Double, x2: Double, y2: Double, cx: Double, cy: Double, r: Double, far: Double): List<Double> {
    val l = hypot(x2 - x1, y2 - y1); val dx = (x2 - x1) / l; val dy = (y2 - y1) / l; val b = (x1 - cx) * dx + (y1 - cy) * dy; val c = (x1 - cx) * (x1 - cx) + (y1 - cy) * (y1 - cy) - r * r; val d = b * b - c
    if (d < 0) { val m = min((far - x1) / dx, pick(dy > 0, 0.98 - y1, y1 - 0.02) / max(abs(dy), 1e-9)); return listOf(x1 + dx * m, y1 + dy * m, 0.0) }; val t = -b - sqrt(d); return listOf(x1 + dx * t, y1 + dy * t, 1.0)
}

internal object SolarEclipseModel : SciModel("sci.space.solar_eclipse", "Güneş tutulması", 2.0, 1.0, "tutulma, tam gölge, yarı gölge, Ay, Güneş, Dünya") {
    override val defs = listOf(numP("y", "y", "Ay'ın yeri", 0.0, -100.0, 100.0, 5.0, "%"))
    override fun motionPeriod(v: ParamValues): Double? = 10.0
    private fun at(v: ParamValues): Double = if (v.time == null) v["y"] / 100 else -cos(2 * PI * tm(v) / 10)
    override fun paint(p: Pen, v: ParamValues) {
        val q = at(v); val s = 0.17; val mx = 1.25; val my = 0.5 - 0.36 * q; val m = 0.05; val ex = 1.72; val er = 0.21; val on = v.time != null || v["y"] != 0.0; val far = 1.98
        p.line(mx, 0.08, mx, 0.92).dashed().wd(pick(on, 0.6, 0.0)); earth(p, ex, 0.5, er, 60.0, 12.0, 999.0)
        // iç teğetler yarı gölgeyi, dış teğetler tam gölgeyi sınırlar; Dünya'ya değmeyen kenar uzayda sürer
        val pt = hit(0.2, 0.5 + s, mx, my - m, ex, 0.5, er, far); val pb = hit(0.2, 0.5 - s, mx, my + m, ex, 0.5, er, far); val ut = hit(0.2, 0.5 - s, mx, my - m, ex, 0.5, er, far); val ub = hit(0.2, 0.5 + s, mx, my + m, ex, 0.5, er, far)
        shade(p, mx, my, m, pt, pb, ex, er, "#90A4AE", 0.45); shade(p, mx, my, m, ut, ub, ex, er, "#263238", 0.85)
        p.line(0.2, 0.5 - s, pb[0], pb[1]).dashed().wd(0.6); p.line(0.2, 0.5 + s, pt[0], pt[1]).dashed().wd(0.6); p.line(0.2, 0.5 - s, ut[0], ut[1]).wd(0.7); p.line(0.2, 0.5 + s, ub[0], ub[1]).wd(0.7)
        sunDisc(p, 0.2, 0.5, s, false); p.circle(mx, my, m).fill("#B0BEC5").wd(1.0).tag("moon"); p.txt(0.2, 0.8, "Güneş", 0.07); p.txt(pick(on, mx - 0.11, mx), pick(on, my, my + 0.13), "Ay", 0.07); p.txt(ex, 0.84, "Dünya", 0.07)
        if (on) {
            // Dünya'da Güneş'e bakan noktadan (kırmızı) görünüş: Ay diski Güneş'in önünden geçer
            val x = 0.5; val y = 0.155; val r = 0.14; p.circle(ex - er, 0.5, 0.016).fill(Sc.RED).wd(0.7).tag("eye"); p.circle(x, y, r).fill(mixC("#90CAF9", "#0D1B3E", sc(1.2 - abs(q) * 5.2, 0.0, 1.0))).wd(0.9).tag("sky"); p.circle(x, y, 0.072).fill(SUN_C).noStroke(); val g = ring(x, y - 0.767 * q, 0.098, 0.098, 0.0, 40); val k = ArrayList<Double>()
            if (abs(q) < 0.31) { for (i in span(40)) { val dx = g[2 * i] - x; val dy = g[2 * i + 1] - y; val d = max(hypot(dx, dy), 1e-9); val z = min(1.0, (r - 0.002) / d); k.add(x + dx * z); k.add(y + dy * z) }; p.poly(k, true).fill("#263238").noStroke() }
            val full = abs(q) < 0.034; if (full) { p.circle(x, y, 0.106).stroke("#FFF8E1").wd(2.4).op(0.85) }; p.txtL(0.67, 0.155, sel(full, "Tam tutulma", sel(abs(q) < 0.22, "Parçalı tutulma", "Tutulma yok")), 0.055)
        }
    }
    /** Ay'ın iki kenarından [a] ve [b] noktalarına uzanan gölge; ikisi de Dünya'daysa yüzeyi izler. */
    private fun shade(p: Pen, mx: Double, my: Double, m: Double, a: List<Double>, b: List<Double>, ex: Double, er: Double, c: String, op: Double) {
        val q = ArrayList<Double>(); q.add(mx); q.add(my - m); q.add(a[0]); q.add(a[1]); val a1 = atan2(a[1] - 0.5, a[0] - ex); val b1 = atan2(b[1] - 0.5, b[0] - ex)
        if (a[2] > 0 || b[2] > 0) { val s = pick(a[2] > 0, md(a1, 2 * PI), 1.5 * PI); val e = pick(b[2] > 0, md(b1, 2 * PI), PI / 2); for (i in span(9)) { val g = mix(s, e, i.toDouble() / 8); q.add(ex + er * cos(g)); q.add(0.5 + er * sin(g)) } }
        q.add(b[0]); q.add(b[1]); q.add(mx); q.add(my + m); p.poly(q, true).fill(c).noStroke().op(op)
    }
}

internal object LunarEclipseModel : SciModel("sci.space.lunar_eclipse", "Ay tutulması", 2.0, 1.0, "tutulma, tam gölge, yarı gölge, Ay, Güneş, Dünya, kanlı ay") {
    override val defs = listOf(numP("y", "y", "Ay'ın yeri", 0.0, -100.0, 100.0, 5.0, "%"))
    override fun motionPeriod(v: ParamValues): Double? = 10.0
    override fun paint(p: Pen, v: ParamValues) {
        val q = if (v.time == null) v["y"] / 100 else -cos(2 * PI * tm(v) / 10); val s = 0.17; val e = 0.11; val mx = 1.72; val my = 0.5 - 0.42 * q; val m = 0.045; val f = 1.96; val on = v.time != null || v["y"] != 0.0
        val pu = 0.5 + s + (-e - s) * (f - 0.2) / 0.8; val pd = 1 - pu; val uu = 0.5 - s + (s - e) * (f - 0.2) / 0.8; val ud = 1 - uu
        p.poly(listOf(1.0, 0.5 - e, f, pu, f, pd, 1.0, 0.5 + e), true).fill("#CFD8DC").noStroke().op(0.6); p.poly(listOf(1.0, 0.5 - e, f, uu, f, ud, 1.0, 0.5 + e), true).fill("#546E7A").noStroke().op(0.55)
        p.line(0.2, 0.5 - s, f, uu).wd(0.7); p.line(0.2, 0.5 + s, f, ud).wd(0.7); p.line(0.2, 0.5 + s, f, pu).dashed().wd(0.6); p.line(0.2, 0.5 - s, f, pd).dashed().wd(0.6)
        sunDisc(p, 0.2, 0.5, s, false); earth(p, 1.0, 0.5, e, 60.0, 12.0, 180.0)
        // Ay'ın bulunduğu uzaklıkta gölgelerin yarı yüksekliği
        val hu = 0.5 - (0.5 - s + (s - e) * (mx - 0.2) / 0.8); val hp = 0.5 - (0.5 + s + (-e - s) * (mx - 0.2) / 0.8); val d = abs(my - 0.5); val full = d + m <= hu; val some = d - m < hu; val pen = d - m < hp
        if (on) { p.line(mx, 0.05, mx, 0.95).dashed().wd(0.6) }; p.circle(mx, my, m).fill(if (full) "#B5553C" else if (pen) mixC("#F5F5DC", "#B0BEC5", sc((hp - d + m) / 0.12, 0.0, 1.0)) else "#FFFDE7").wd(1.0).tag("moon")
        if (some && !full) { val k = ArrayList<Double>(); val edge = pick(my < 0.5, 0.5 - hu, 0.5 + hu); for (i in span(33)) { val a = 2 * PI * i.toDouble() / 32; val yy = my + m * sin(a); k.add(mx + m * cos(a)); k.add(pick(my < 0.5, max(yy, edge), min(yy, edge))) }; p.poly(k, true).fill("#8D4A38").noStroke(); p.circle(mx, my, m).wd(1.0) }
        p.txt(0.2, 0.8, "Güneş", 0.07); p.txt(1.0, 0.7, "Dünya", 0.07); p.txt(pick(on, mx + 0.1, mx), pick(on, my, 0.62), "Ay", 0.07); if (on) { p.txt(1.36, 0.95, sel(full, "Tam Ay tutulması", sel(some, "Parçalı Ay tutulması", sel(pen, "Yarı gölge tutulması", "Tutulma yok"))), 0.055) }
    }
}

internal object CometModel : SciModel("sci.space.comet", "Kuyruklu yıldız", 1.8, 1.0, "kuyrukluyıldız, koma, çekirdek, kuyruk, gökcismi") {
    override val defs = listOf(optP("view", "Görünüm", listOf("cm_near", "cm_orbit")), angP("pos", "φ", "Yörüngedeki yeri", 60.0, 0.0, 360.0, 15.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key != "pos" || v.text("view") == "cm_orbit"
    override fun motionPeriod(v: ParamValues): Double? = 10.0
    private fun twinkle(p: Pen, t: Double) { val l = listOf(1.2, 0.18, 0.02, 0.6, 0.75, 0.018, 1.55, 0.35, 0.015, 0.25, 0.55, 0.016, 0.95, 0.88, 0.014); for (i in span(5)) { p.poly(star5(p, l[3 * i], l[3 * i + 1], l[3 * i + 2] * (1 + 0.25 * sin(2 * PI * t / 2.5 + i.toDouble())), 0.4, 4), true).fill("#FDD835").wd(0.6) } }
    override fun paint(p: Pen, v: ParamValues) {
        val t = tm(v); twinkle(p, t)
        if (v.text("view") == "cm_orbit") {
            // basık elips yörünge: Güneş odakta; yakınken hızlı (eşit alanlar) ve kuyruğu uzun, kuyruk hep Güneş'in tersine
            val a = 0.76; val e = 0.88; val b = a * sqrt(1 - e * e); val cx = 0.9; val fx = cx + a * e; val m = rd(v["pos"]) + 2 * PI * t / 10; var q = m; for (i in span(30)) { q = q - (q - e * sin(q) - m) / (1 - e * cos(q)) }
            p.oval(cx, 0.5, a, b).dashed().wd(0.8); sunDisc(p, fx, 0.5, 0.065, true); val x = cx + a * cos(q); val y = 0.5 - b * sin(q); val r = hypot(x - fx, y - 0.5); val ux = (x - fx) / r; val uy = (y - 0.5) / r; val rx = pick(ux > 0, 1.77 - x, x - 0.03) / max(abs(ux), 0.01); val ry = pick(uy > 0, 0.97 - y, y - 0.03) / max(abs(uy), 0.01); val l = min(sc(0.085 / r, 0.05, 0.42), min(rx, ry) / 1.25)
            tail(p, x, y, ux, uy, l * 1.15, 0.018, "#B3D9F7", 0.0); tail(p, x, y, ux, uy, l, 0.03, "#FFE9A8", l * 0.28); p.circle(x, y, 0.028).fill("#E3F2FD").wd(0.7).tag("comet"); p.circle(x, y, 0.01).fill("#90A4AE").wd(0.8); return
        }
        val x = 1.36; val y = 0.64; sunDisc(p, 1.7, 0.9, 0.07, true)
        val up = cat(listOf(x + 0.02, y - 0.07, 1.14, 0.41, 0.72, 0.24, 0.05, 0.14), false, 8); val dn = cat(listOf(0.04, 0.36, 0.55, 0.45, 1.0, 0.59, x - 0.03, y + 0.08), false, 8); p.poly(up + dn, true).fill("#FFE9A8").wd(0.8).op(0.9)
        for (k in span(4)) { val c = k.toDouble(); val l = cat(listOf(x - 0.1, y - 0.01 + c * 0.02, 0.8, 0.36 + c * 0.04, 0.4, 0.22 + c * 0.045, 0.1, 0.19 + c * 0.045), false, 8); p.poly(l).stroke("#F9A825").wd(0.5).op(0.7); if (v.time != null) { for (j in span(5)) { val u = md(t * 0.3 + j.toDouble() / 5 + noise(k, 2.0), 1.0); val g = place(l, u); p.circle(g[0], g[1], 0.008 * (1 - 0.6 * u)).fill("#F57F17").noStroke().op(1 - 0.8 * u).tag("grain") } } }
        p.poly(listOf(x - 0.01, y - 0.05, 0.56, 0.02, 0.7, 0.02, x + 0.03, y - 0.02), true).fill("#B3D9F7").wd(0.7).op(0.9); for (k in span(3)) { val ex = 0.6 + k.toDouble() * 0.04; p.line(x - 0.05, y - 0.05, ex, 0.04).stroke("#64B5F6").wd(0.5); if (v.time != null) { for (j in span(4)) { val u = md(t * 0.6 + j.toDouble() / 4 + noise(k, 3.0), 1.0); p.circle(mix(x - 0.05, ex, u), mix(y - 0.05, 0.04, u), 0.006).fill("#1E88E5").noStroke().op(1 - 0.8 * u).tag("grain") } } }
        p.circle(x, y, 0.095 + 0.006 * sin(2 * PI * t / 2)).fill("#E3F2FD").noStroke().op(0.7); p.circle(x, y, 0.06).fill("#F5FAFF").wd(0.7); p.circle(x, y, 0.022).fill("#90A4AE").wd(1.0)
    }
    /** Kuyruk: uçtan [l] uzunlukta genişleyen, [bend] kadar kıvrık şerit. */
    private fun tail(p: Pen, x: Double, y: Double, ux: Double, uy: Double, l: Double, w: Double, c: String, bend: Double) { val q = ArrayList<Double>(); for (i in span(13)) { val s = i.toDouble() / 12; q.add(x + ux * l * s - uy * bend * s * s); q.add(y + uy * l * s + ux * bend * s * s) }; p.poly(pipe(q, w * 0.6, w * (0.8 + l * 2), false, 0.0), true).fill(c).wd(0.6).op(0.9) }
}

internal object GalaxyModel : SciModel("sci.space.spiral_galaxy", "Sarmal gökada", 1.0, 1.0, "gökada, galaksi, Samanyolu, sarmal kol, yıldız", true) {
    override val defs = listOf(angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0))
    override fun motionPeriod(v: ParamValues): Double? = 16.0
    private fun at(g: Double, r: Double): List<Double> { val x = r * cos(g); val y = r * sin(g) * 0.7; val c = cos(rd(-20.0)); val s = sin(rd(-20.0)); return listOf(0.5 + x * c - y * s, 0.5 + x * s + y * c) }
    override fun paint(p: Pen, v: ParamValues) {
        val o = rd(v["rot"]) + 2 * PI * md(tm(v), 16.0) / 16
        for (k in span(2)) { val q = ArrayList<Double>(); for (i in span(60)) { val g = 2.7 * PI * i.toDouble() / 59; q.addAll(at(g + o + PI * k.toDouble(), 0.045 * exp(0.235 * g))) }; p.poly(pipe(q, 0.03, 0.05, false, 0.0), true).fill("#B39DDB").noStroke().op(0.6); p.poly(pipe(q, 0.012, 0.022, false, 0.0), true).fill("#7E57C2").noStroke().op(0.5); p.poly(q).stroke("#5E35B1").wd(1.0) }
        p.oval(0.5, 0.5, 0.13, 0.091, -20.0).fill("#FFE082").noStroke().op(0.55); p.oval(0.5, 0.5, 0.075, 0.0525, -20.0).fill("#FFF59D").wd(0.6)
        for (i in span(35)) { val g = noise(i, 1.0) * 2.7 * PI; val r = 0.045 * exp(0.235 * g) + (noise(i, 2.0) - 0.5) * 0.07; for (k in span(2)) { val z = at(g + o + PI * k.toDouble(), r); p.dot(z[0], z[1], 0.004 + 0.005 * noise(i, 3.0), "#5E35B1") } }
    }
}

internal object RocketModel : SciModel("sci.space.rocket", "Roket", 0.55, 1.0, "roket, uzay aracı, fırlatma, uzay") {
    override val defs = listOf(numP("p", "p", "Motor gücü", 50.0, 0.0, 100.0, 10.0, "%"))
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    override fun paint(p: Pen, v: ParamValues) {
        val x = 0.275; val on = v.time != null; val t = tm(v); val pw1 = v["p"] / 100
        if (on) {
            // kamera roketi izler: bulutlar geride kalır, gökyüzü kararır, yıldızlar çıkar
            val q = md(t, 8.0) / 8; val h = sc(pick(q < 0.93, q / 0.93, (1 - q) / 0.07), 0.0, 1.0); p.rrect(0.0, 0.0, 0.55, 1.0, 0.03).fill(mixC("#BBDEFB", "#0D1B3E", sc(h * 1.25 - 0.1, 0.0, 1.0))).noStroke().tag("sky")
            for (i in span(7)) { val s = sc(1.1 - h * 1.9, 0.0, 1.0); val y = md(noise(i, 1.0) + t * 0.5, 1.0) * 1.0; if (s > 0.02) { val cx = 0.06 + 0.43 * noise(i, 2.0); p.oval(cx, sc(y, 0.03, 0.97), 0.05, 0.02).fill("#FFFFFF").noStroke().op(0.85 * s); p.oval(cx + 0.02, sc(y - 0.012, 0.03, 0.97), 0.028, 0.02).fill("#FFFFFF").noStroke().op(0.85 * s) } }
            for (i in span(26)) { val s = sc(h * 2.4 - 1.1, 0.0, 1.0); if (s > 0.02) { p.circle(0.015 + 0.52 * noise(i, 3.0), 0.01 + 0.98 * md(noise(i, 4.0) + t * 0.125, 1.0), 0.002 + 0.003 * noise(i, 5.0)).fill("#FFFFFF").noStroke().op(s) } }
        }
        val f = min(pick(on, 0.85 + 0.15 * sin(t * 6 * PI) + 0.08 * sin(t * 9.5 * PI), 1.0) * (0.5 + pw1), 1.05)
        if (pw1 > 0) { p.smooth(listOf(x - 0.045, 0.82, x - 0.052, 0.85, x - 0.03, 0.83 + 0.09 * f, x, 0.83 + 0.15 * f, x + 0.03, 0.83 + 0.09 * f, x + 0.052, 0.85, x + 0.045, 0.82), true).fill(Sc.FLAME_OUT).wd(0.8).tag("flame"); p.smooth(listOf(x - 0.025, 0.82, x - 0.022, 0.83 + 0.05 * f, x, 0.83 + 0.09 * f, x + 0.022, 0.83 + 0.05 * f, x + 0.025, 0.82), true).fill(Sc.FLAME_IN).noStroke() }
        for (s in listOf(-1.0, 1.0)) { p.poly(listOf(x + s * 0.1, 0.56, x + s * 0.22, 0.74, x + s * 0.22, 0.84, x + s * 0.1, 0.76), true).fill(Sc.RED).wd(1.1) }
        p.poly(listOf(x - 0.06, 0.76, x + 0.06, 0.76, x + 0.08, 0.83, x - 0.08, 0.83), true).fill("#607D8B").wd(1.0)
        val nose = cat(listOf(x - 0.1, 0.3, x - 0.083, 0.2, x - 0.045, 0.09, x, 0.02), false, 6); val b = ArrayList<Double>(); b.add(x - 0.1); b.add(0.77); b.addAll(nose); for (i in span(nose.size / 2)) { val j = nose.size / 2 - 1 - i; b.add(2 * x - nose[2 * j]); b.add(nose[2 * j + 1]) }; b.add(x + 0.1); b.add(0.77); p.poly(b, true).fill("#ECEFF1").wd(1.3)
        val c = ArrayList<Double>(); for (i in span(nose.size / 2)) { if (nose[2 * i + 1] <= 0.2) { c.add(nose[2 * i]); c.add(nose[2 * i + 1]) } }; val k = c.size / 2; for (i in span(k)) { val j = k - 1 - i; c.add(2 * x - c[2 * j]); c.add(c[2 * j + 1]) }; p.poly(c, true).fill(Sc.RED).wd(1.1)
        p.rect(x - 0.1, 0.62, 0.2, 0.035).fill(Sc.RED).wd(0.9); p.rect(x - 0.012, 0.66, 0.024, 0.17).fill("#C62828").wd(0.9); p.circle(x, 0.38, 0.058).fill("#B0BEC5").wd(1.1); p.circle(x, 0.38, 0.042).fill("#81D4FA").wd(0.9); p.oval(x - 0.0147, 0.3632, 0.0118, 0.0076, -35.0).fill("#FFFFFF").noStroke().op(0.6)
    }
}

internal object SpaceSatelliteModel : SciModel("sci.space.satellite", "Yapay uydu", 1.6, 1.0, "uydu, güneş paneli, anten, iletişim, uzay") {
    override val defs = listOf(optP("view", "Görünüm", listOf("cm_near", "st_orbit")), angP("pos", "φ", "Yörüngedeki yeri", 60.0, 0.0, 360.0, 15.0))
    override fun shown(d: ParamDef, v: ParamValues): Boolean = d.key != "pos" || v.text("view") == "st_orbit"
    override fun motionPeriod(v: ParamValues): Double? = 8.0
    /** Uydu: merkezi ([x],[y]), ölçeği [k]. */
    private fun craft(p: Pen, x: Double, y: Double, k: Double) {
        p.line(x - 0.3 * k, y, x + 0.3 * k, y).wd(1.6); for (s in listOf(-0.74, 0.28)) { p.rect(x + s * k, y - 0.12 * k, 0.46 * k, 0.24 * k).fill("#1E4E9A").wd(1.2); for (i in span(4)) { val q = x + (s + 0.092 * (i.toDouble() + 1)) * k; p.line(q, y - 0.12 * k, q, y + 0.12 * k).stroke("#90CAF9").wd(0.7) }; p.line(x + s * k, y, x + (s + 0.46) * k, y).stroke("#90CAF9").wd(0.7) }
        val l = put(listOf(-0.14, -0.15, -0.1, -0.2, 0.18, -0.2, 0.14, -0.15), x, y, k, 0.0); p.poly(l, true).fill("#F7D774").wd(1.0); p.poly(put(listOf(0.14, -0.15, 0.18, -0.2, 0.18, 0.11, 0.14, 0.16), x, y, k, 0.0), true).fill("#D9A520").wd(1.0); p.rect(x - 0.14 * k, y - 0.15 * k, 0.28 * k, 0.31 * k).fill("#F4B942").wd(1.2)
        for (i in span(2)) { val q = y + (-0.047 + 0.103 * i.toDouble()) * k; p.line(x - 0.14 * k, q, x + 0.14 * k, q).stroke("#C98F1C").wd(0.6) }
        p.line(x, y - 0.2 * k, x + 0.04 * k, y - 0.3 * k).wd(1.2); val d = ArrayList<Double>(); for (i in span(13)) { val u = -0.1 + 0.2 * i.toDouble() / 12; d.add(u); d.add(0.05 - 5 * u * u) }; p.poly(put(d, x + 0.06 * k, y - 0.35 * k, k, -30.0), true).fill("#ECEFF1").wd(1.1); val a = put(listOf(0.0, 0.05, 0.0, -0.08), x + 0.06 * k, y - 0.35 * k, k, -30.0); p.line(a[0], a[1], a[2], a[3]).wd(0.9); p.dot(a[2], a[3], 0.012 * k)
        p.line(x - 0.06 * k, y + 0.16 * k, x - 0.08 * k, y + 0.29 * k).wd(1.0); p.dot(x - 0.08 * k, y + 0.29 * k, 0.01 * k)
    }
    /** Yayılan dalga halkaları ([dir] yönüne ±35°). */
    private fun waves(p: Pen, x: Double, y: Double, dir: Double, r: Double, t: Double, c: String) { for (i in span(3)) { val u = md(t + i.toDouble() / 3, 1.0); val s = 0.03 + r * u; p.arc(x, y, s, s, dir - 35, 70.0).stroke(c).wd(1.4).op(1 - 0.85 * u).tag("wave") } }
    override fun paint(p: Pen, v: ParamValues) {
        val t = tm(v)
        if (v.text("view") != "st_orbit") { craft(p, 0.8, 0.55, 1.0); if (v.time != null) { waves(p, 0.82, 0.13, -120.0, 0.13, t, "#E53935"); waves(p, 0.72, 0.84, 95.0, 0.1, t + 0.5, "#1E88E5") }; return }
        // yörünge: önden geçer, Dünya'nın arkasında kaybolur; yer istasyonunu görünce sinyal gider
        val x = 0.8; val y = 0.52; val r = 0.24; val a = rd(v["pos"]) + 2 * PI * t / 8; val sx = x + 0.6 * cos(a); val sy = y + 0.2 * sin(a); val back = sin(a) < 0
        if (back) { p.oval(x, y, 0.6, 0.2).dashed().wd(0.9); craft(p, sx, sy, 0.22) }; earth(p, x, y, r, -20.0, 15.0, 999.0); if (!back) { p.arc(x, y, 0.6, 0.2, 0.0, 180.0).dashed().wd(0.9); craft(p, sx, sy, 0.22) }
        val gx = x + 0.02; val gy = y + 0.05; p.poly(listOf(gx - 0.02, gy + 0.035, gx, gy, gx + 0.02, gy + 0.035)).wd(1.2); p.dot(gx, gy, 0.01, Sc.RED); if (!back && sin(a) > 0.35) { p.line(gx, gy, sx, sy).stroke(Sc.RED).dashed().wd(1.0).tag("link"); if (v.time != null) { val u = md(t * 1.5, 1.0); p.dot(mix(sx, gx, u), mix(sy, gy, u), 0.011, Sc.RED) } }
    }
}

internal val SCI_SPACE: List<ParamModel> = listOf(SolarSystemModel, DayNightModel, SeasonsModel, MoonPhasesModel, SolarEclipseModel, LunarEclipseModel, CometModel, GalaxyModel, RocketModel, SpaceSatelliteModel)
