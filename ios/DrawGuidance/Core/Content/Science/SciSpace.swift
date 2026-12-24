// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciSpace.kt`'den üretilir; elle değiştirmeyin.
import Foundation

// v64 K13 (fen planı F6): uzayın eskiden sabit olan şekilleri canlanır oldu: Güneş sistemi, gece–gündüz, mevsimler, Ay'ın evreleri,
// tutulmalar, kuyruklu yıldız, gökada, roket, uydu. Kimlikler aynıdır; varsayılan durgun görünüm eski çizime uyar.

fileprivate let SUN_C = "#FDB813"
fileprivate let SEA = "#42A5F5"
fileprivate let LAND = "#66BB6A"
fileprivate let NIGHT = "#1A237E"

/// Kıtaların kaba sınırları (boylam doğu +, enlem kuzey +). 
fileprivate let lands: [[Double]] = [
    [-17.0, 15.0, -10.0, 30.0, -6.0, 35.0, 10.0, 37.0, 20.0, 32.0, 32.0, 31.0, 37.0, 20.0, 43.0, 12.0, 51.0, 11.0, 40.0, -5.0, 40.0, -16.0, 33.0, -27.0, 26.0, -34.0, 18.0, -34.0, 12.0, -17.0, 12.0, -5.0, 9.0, 4.0, -8.0, 5.0],
    [-9.0, 37.0, -9.0, 43.0, -2.0, 44.0, -4.0, 48.0, 8.0, 54.0, 10.0, 58.0, 20.0, 56.0, 28.0, 60.0, 18.0, 62.0, 22.0, 66.0, 12.0, 60.0, 5.0, 60.0, 18.0, 70.0, 45.0, 67.0, 70.0, 73.0, 105.0, 77.0, 140.0, 73.0, 178.0, 68.0, 163.0, 60.0, 157.0, 52.0, 155.0, 59.0, 140.0, 55.0, 130.0, 42.0, 126.0, 35.0, 121.0, 38.0, 121.0, 29.0, 108.0, 20.0, 107.0, 10.0, 100.0, 13.0, 103.0, 2.0, 97.0, 17.0, 89.0, 22.0, 80.0, 14.0, 77.0, 8.0, 73.0, 20.0, 67.0, 25.0, 57.0, 26.0, 50.0, 30.0, 57.0, 22.0, 45.0, 13.0, 35.0, 29.0, 36.0, 36.0, 27.0, 38.0, 22.0, 37.0, 14.0, 45.0, 16.0, 38.0, 9.0, 44.0, 0.0, 39.0],
    [-165.0, 62.0, -160.0, 70.0, -125.0, 70.0, -95.0, 70.0, -82.0, 66.0, -94.0, 60.0, -80.0, 52.0, -76.0, 62.0, -65.0, 59.0, -56.0, 52.0, -65.0, 45.0, -75.0, 38.0, -81.0, 27.0, -84.0, 30.0, -97.0, 27.0, -96.0, 19.0, -88.0, 21.0, -83.0, 10.0, -95.0, 16.0, -106.0, 23.0, -112.0, 30.0, -124.0, 42.0, -130.0, 54.0, -150.0, 60.0],
    [-80.0, 8.0, -62.0, 10.0, -50.0, 0.0, -35.0, -7.0, -40.0, -22.0, -55.0, -35.0, -65.0, -42.0, -68.0, -54.0, -74.0, -50.0, -71.0, -18.0, -81.0, -5.0],
    [-55.0, 62.0, -45.0, 60.0, -22.0, 70.0, -20.0, 80.0, -50.0, 82.0, -68.0, 77.0, -53.0, 68.0], [114.0, -22.0, 130.0, -12.0, 142.0, -11.0, 153.0, -27.0, 148.0, -38.0, 130.0, -32.0, 116.0, -34.0],
    [0.0, -70.0, 45.0, -67.0, 90.0, -67.0, 135.0, -67.0, 170.0, -76.0, -150.0, -77.0, -100.0, -73.0, -60.0, -65.0, -30.0, -76.0],
]
/// Küre üzerindeki yer: sağa x, yukarı y, bize doğru z ([rot] dönme, [tilt] eksenin sağa yatıklığı; derece). 
fileprivate func onGlobe(_ lon: Double, _ lat: Double, _ rot: Double, _ tilt: Double) -> [Double] { let l = rd(lon + rot); let f = rd(lat); let x = cos(f) * sin(l); let y = sin(f); let c = cos(rd(tilt)); let s = sin(rd(tilt)); return [x * c + y * s, y * c - x * s, cos(f) * cos(l)] }
/// Dünya: dönen kıtalar, istenirse karanlık yarısı ([sun] Güneş'in yönü, derece; 999: yok). 
fileprivate func earth(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ rot: Double, _ tilt: Double, _ sun: Double) {
    p.circle(x, y, r).fill(SEA).wd(1.1).tag("earth")
    for l in (lands) {
        // ön yarıya kesilir; kenardan çıkıp girdiği yer çember boyunca birleşir
        let n = l.count / 2; var q = [Double](); let m = n * 3; var lx = 9.0; var ly = 9.0
        for i in (span(m)) {
            let a = i / 3; let b = (a + 1) % n; let t = (i % 3).toDouble() / 3; var d = l[2 * b] - l[2 * a]; if (d > 180) { d = d - 360 }; if (d < -180) { d = d + 360 }
            let u = onGlobe(l[2 * a] + d * t, mix(l[2 * a + 1], l[2 * b + 1], t), rot, tilt); let t2 = t + 1.0 / 3; let w = onGlobe(l[2 * a] + d * t2, mix(l[2 * a + 1], l[2 * b + 1], t2), rot, tilt)
            if (u[2] >= 0) { q.add(x + r * u[0]); q.add(y - r * u[1]) }
            if ((u[2] >= 0) != (w[2] >= 0)) {
                let k = u[2] / (u[2] - w[2]); let cx = mix(u[0], w[0], k); let cy = mix(u[1], w[1], k); let h = max(hypot(cx, cy), 1e-9); let ex = cx / h; let ey = cy / h
                if (w[2] >= 0 && lx < 5) { q.addAll(rim(x, y, r, atan2(ly, lx), atan2(ey, ex))) }
                q.add(x + r * ex); q.add(y - r * ey); if (w[2] < 0) { lx = ex; ly = ey } else { lx = 9.0 }
            }
        }
        if (lx < 5 && q.count > 4) { let fx = (q[0] - x) / r; let fy = (y - q[1]) / r; q.addAll(rim(x, y, r, atan2(ly, lx), atan2(fy, fx))) }
        if (q.count > 4) { p.poly(q, true).fill(LAND).noStroke() }
    }
    if (sun < 900) { var q = [Double](); for i in (span(25)) { let a = rd(sun + 90 + 180 * i.toDouble() / 24); q.add(x + r * cos(a)); q.add(y + r * sin(a)) }; p.poly(q, true).fill(NIGHT).noStroke().op(0.5).tag("night") }
    p.circle(x, y, r).wd(1.1)
}
/// Kenar çemberinde [a]'dan [b]'ye kısa yoldan ara noktalar. 
fileprivate func rim(_ x: Double, _ y: Double, _ r: Double, _ a: Double, _ b: Double) -> [Double] { var q = [Double](); var d = b - a; if (d > PI) { d = d - 2 * PI }; if (d < -PI) { d = d + 2 * PI }; for i in (span(7)) { let t = a + d * (i.toDouble() + 1) / 8; q.add(x + r * cos(t)); q.add(y - r * sin(t)) }; return q }
fileprivate func star5(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ k: Double, _ n: Int) -> [Double] { var q = [Double](); for i in (span(2 * n)) { let a = -PI / 2 + PI * i.toDouble() / n.toDouble(); let s = pick(i % 2 == 0, r, r * k); q.add(x + s * cos(a)); q.add(y + s * sin(a)) }; return q }
fileprivate func sunDisc(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ rays: Bool) { if (rays) { p.poly(star5(p, x, y, r * 1.35, 0.756, 14), true).fill("#FFE082").noStroke() }; p.circle(x, y, r).fill(SUN_C).wd(1.1).tag("sun") }

/// Gezegen: yatay kuşaklar ve halka. 
fileprivate func planet(_ p: Pen, _ i: Int, _ x: Double, _ y: Double, _ r: Double) {
    let c = ["#9E9E9E", "#E8C27A", SEA, "#D35400", "#D9A066", "#E3C07B", "#8FD3E0", "#3F6FD8"][i]
    if (i == 2) { earth(p, x, y, r, -20.0, 23.0, 999.0) } else if (i == 4) {
        p.circle(x, y, r).fill(c).wd(1.0); for b in ([[-0.5, -0.3], [0.0, 0.15], [0.35, 0.5]]) { p.poly(band(x, y, r, b[0], b[1]), true).fill(sel(b[0] > 0.2, "#E9C79B", "#B97A45")).noStroke() }; p.oval(x + 0.3 * r, y + 0.25 * r, 0.18 * r, 0.1 * r).fill("#C0504D").noStroke(); p.circle(x, y, r).wd(1.0)
    } else if (i == 5) { p.poly(tilted(x, y, r * 2.1, r * 0.55, 180.0)).stroke("#B08D4A").wd(2.2); p.circle(x, y, r).fill(c).wd(1.0); p.poly(tilted(x, y, r * 2.1, r * 0.55, 0.0)).stroke("#B08D4A").wd(2.2) } else { p.circle(x, y, r).fill(c).wd(1.0) }
}
fileprivate func band(_ x: Double, _ y: Double, _ r: Double, _ a: Double, _ b: Double) -> [Double] { var q = [Double](); for i in (span(13)) { let t = mix(a, b, i.toDouble() / 12); q.add(x - r * sqrt(max(1 - t * t, 0.0))); q.add(y + r * t) }; for i in (span(13)) { let t = mix(b, a, i.toDouble() / 12); q.add(x + r * sqrt(max(1 - t * t, 0.0))); q.add(y + r * t) }; return q }
fileprivate func tilted(_ x: Double, _ y: Double, _ rx: Double, _ ry: Double, _ s: Double) -> [Double] { var q = [Double](); let c = cos(rd(-18.0)); let n = sin(rd(-18.0)); for i in (span(25)) { let a = rd(s + 180 * i.toDouble() / 24); let u = rx * cos(a); let w = ry * sin(a); q.add(x + u * c - w * n); q.add(y + u * n + w * c) }; return q }

final class SolarSystemModel: SciModel {
    static let shared = SolarSystemModel()
    private init() { super.init("sci.space.solar_system", "Güneş sistemi", 1.8, 1.0, "gezegenler, yörünge, Güneş, Merkür, Venüs, Dünya, Mars, Jüpiter, Satürn, Uranüs, Neptün") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("view", "Görünüm", ["ss_row", "ss_orbit"]), togP("names", "Etiketler", "ss_names")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 20.0 }
    /// Bir canlandırma turunda atılan tur (gerçek sıraya uygun, uzaktaki yavaş). 
    fileprivate func turns(_ i: Int) -> Double { [10.0, 7.0, 5.0, 4.0, 3.0, 2.0, 1.0, 1.0][i] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let nm8 = ["Merkür", "Venüs", "Dünya", "Mars", "Jüpiter", "Satürn", "Uranüs", "Neptün"]; let t = tm(v) / 20; let on = v.time != nil; let lab = v.text("names") != ""
        if (v.text("view") == "ss_orbit") {
            let a = [0.16, 0.235, 0.32, 0.4, 0.53, 0.66, 0.77, 0.86]; let r = [0.014, 0.02, 0.022, 0.018, 0.05, 0.04, 0.03, 0.03]; let st = [40.0, 160.0, 250.0, 330.0, 200.0, 20.0, 130.0, 300.0]; let k = 0.53
            for x in (a) { p.oval(0.9, 0.5, x, x * k).wd(0.6) }; for i in (span(60)) { let g = 2 * PI * noise(i, 5.0) + 2 * PI * t * 3; let x = 0.462 + 0.03 * noise(i, 6.0); p.circle(0.9 + x * cos(g), 0.5 + x * k * sin(g), 0.003 + 0.003 * noise(i, 7.0)).fill("#8D8D8D").noStroke() }
            // Güneş'in arkasındakiler önce, öndekiler sonra çizilir
            for s in (span(2)) { if (s == 1) { sunDisc(p, 0.9, 0.5, 0.07, true) }; for i in (span(8)) { let g = rd(st[i]) - 2 * PI * turns(i) * t; let x = 0.9 + a[i] * cos(g); let y = 0.5 + a[i] * k * sin(g); if ((sin(g) >= 0) == (s == 1)) { planet(p, i, x, y, r[i]) } } }
            if (lab) { for i in (span(8)) { let g = rd(st[i]) - 2 * PI * turns(i) * t; p.txt(0.9 + a[i] * cos(g), 0.5 + a[i] * k * sin(g) + r[i] + 0.035, nm8[i], 0.045) } }
            return
        }
        let sx = -0.2; let y = 0.5; let sr = 0.36; let px = [0.25, 0.34, 0.44, 0.54, 0.76, 1.09, 1.4, 1.64]; let pr = [0.016, 0.028, 0.03, 0.022, 0.095, 0.075, 0.052, 0.05]
        for x in (px) { let r = x - sx; let a = dg(min(acos((0.02 - sx) / r), asin(min(1.0, 0.46 / r)))); p.arc(sx, y, r, r, -a, 2 * a).wd(0.6) }
        let rb = 0.845; for i in (span(46)) { let ab = asin(0.44 / rb); let f = md(noise(i, 4.0) + t * 3, 1.0); let g = ab * (1 - 2 * f); let r = rb + (noise(i, 5.0) - 0.5) * 0.05; p.circle(sx + r * cos(g), y + r * sin(g), 0.004 + 0.004 * noise(i, 6.0)).fill("#8D8D8D").noStroke() }
        let h = sqrt(sr * sr - sx * sx); let a0 = atan2(-h, 0.2); var q = [Double](); for i in (span(33)) { let g = mix(a0, -a0, i.toDouble() / 32); q.add(sx + sr * cos(g)); q.add(y + sr * sin(g)) }; p.poly(q, true).fill(SUN_C).wd(1.2)
        for i in (span(8)) {
            // görünen yay boyunca ilerler; uçlarda küçülüp kaybolur, öbür uçtan girer
            let r = px[i] - sx; let lim = asin(min(1.0, 0.43 / r)); let w = pick(on, md(0.5 + turns(i) * t, 1.0), 0.5); let g = lim * (1 - 2 * w); let z = sc(min(w, 1 - w) * 9, 0.0, 1.0); let x = sx + r * cos(g); let c = y + r * sin(g)
            if (z > 0.05 && x > pr[i]) { planet(p, i, x, sc(c, pr[i], 1 - pr[i]), pr[i] * z); if (lab && z > 0.9) { p.txt(x, sc(c + pr[i] * pick(i == 5, 1.5, 1.0) + 0.04 + pick(i % 2 == 1 && i < 4, 0.05, 0.0), 0.0, 0.97), nm8[i], 0.045) } }
        }
    }
}

final class DayNightModel: SciModel {
    static let shared = DayNightModel()
    private init() { super.init("sci.space.day_night", "Gece ve gündüz", 1.6, 1.0, "Dünya'nın dönmesi, eksen, gündüz, gece, Güneş ışınları") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [angP("rot", "φ", "Dünya'nın dönmesi", 0.0, 0.0, 360.0, 15.0), numP("lat", "E", "Enlem", 40.0, -90.0, 90.0, 5.0, "°"), numP("dec", "δ", "Güneş'in dik geldiği enlem", -23.5, -23.5, 23.5, 0.5, "°"), togP("place", "Etiketler", "dn_place")]
    fileprivate func day(_ v: ParamValues) -> Double { 24 / PI * acos(sc(-tan(rd(v["lat"])) * tan(rd(v["dec"])), -1.0, 1.0)) }
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("N", "Gündüz süresi", unit: "h", solveFor: "lat") { 24 / PI * acos(sc(-tan(rd($0["lat"])) * tan(rd($0["dec"])), -1.0, 1.0)) }]
    override var labelSize: Float { 0.05 }
    override func label(_ v: ParamValues) -> [String] { (v.text("place") == "" ? [""] : ["N = 24/π·arccos(−tanE·tanδ)", "N = \(nm(day(v))) h"]) }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        for i in (span(5)) { let y = 0.2 + i.toDouble() * 0.15; p.vec(0.04, y, 0.5, y, "", "#F9A825") }
        let x = 1.0; let y = 0.52; let r = 0.34; let k = -v["dec"]; let rot = v["rot"] + md(45 * tm(v), 360.0) - 20; earth(p, x, y, r, rot, k, 180.0)
        let c = cos(rd(k)); let s = sin(rd(k)); var q = [Double](); for i in (span(25)) { let a = PI * i.toDouble() / 24; let u = r * cos(a); let w = r * 0.25 * sin(a); q.add(x + u * c - w * s); q.add(y + u * s + w * c) }; p.poly(q).stroke(Sc.RED).wd(0.9)
        p.line(x + (r + 0.12) * s, y - (r + 0.12) * c, x - (r + 0.1) * s, y + (r + 0.1) * c).wd(1.2)
        // eksendeki dönme oku
        var o = [Double](); for i in (span(25)) { let a = rd(20 + 300 * i.toDouble() / 24); let u = 0.08 * cos(a); let w = -(r + 0.05) + 0.025 * sin(a); o.add(x + u * c - w * s); o.add(y + u * s + w * c) }; p.poly(o).wd(1.0); let hx = 0.075; let hy = -(r + 0.041); let dx = 0.75; let dy = -0.66; p.head(x + hx * c - hy * s, y + hx * s + hy * c, dx * c - dy * s, dx * s + dy * c)
        p.txt(x + (r + 0.16) * s + 0.04, y - (r + 0.16) * c, "K", 0.07); p.txt(0.6, 0.92, "gündüz", 0.065); p.txt(1.38, 0.92, "gece", 0.065)
        if (v.text("place") != "") {
            // seçilen enlemdeki yer: aydınlıktaysa sarı, karanlıktaysa koyu; arkadaysa içi boş
            var ring = [Double](); for i in (span(61)) { let g = onGlobe(-180 + 6 * i.toDouble(), v["lat"], 0.0, k); if (g[2] >= 0) { ring.add(x + r * g[0]); ring.add(y - r * g[1]) } }; if (ring.count > 3) { p.poly(ring).stroke("#6A1B9A").wd(0.9) }
            let g = onGlobe(30.0, v["lat"], rot, k); let m = p.circle(x + r * g[0], y - r * g[1], 0.02).wd(1.1).tag("place"); if (g[2] >= 0) { m.fill(sel(g[0] < 0, "#FFEB3B", "#5C6BC0")) }
            let h = md(12 + (30 + rot + 90) / 15, 24.0); let mi = floor(md(h, 1.0) * 60 + 1e-6); p.txt(1.42, 0.12, "\(floor(h).toInt()):\(sel(mi < 10, "0", ""))\(mi.toInt())", 0.075); p.txt(1.42, 0.2, sel(g[0] < 0, "gündüz", "gece"), 0.055)
        }
    }
}

final class SeasonsModel: SciModel {
    static let shared = SeasonsModel()
    private init() { super.init("sci.space.seasons", "Mevsimlerin oluşumu", 2.0, 1.0, "mevsim, eksen eğikliği, yörünge, gündönümü, ekinoks, Dünya, Güneş") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [intP("n", "n", "Yılın günü (0: gösterme)", 0.0, 0.0, 365.0)]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("δ", "Güneş'in dik geldiği enlem", unit: "°", solveFor: nil) { -23.44 * cos(2 * PI * ($0["n"] + 10) / 365) }]
    override var labelSize: Float { 0.05 }
    override func motionPeriod(_ v: ParamValues) -> Double? { 12.0 }
    fileprivate func day(_ v: ParamValues) -> Double { (v.time == nil ? v["n"] : md(80 + 365 * tm(v) / 12, 365.0)) }
    override func label(_ v: ParamValues) -> [String] { let n = day(v); if (n == 0.0) { return [""] }; let q = md(n - 80, 365.0); let dec = -23.44 * cos(2 * PI * (n + 10) / 365); let late = sel(q < 276, "Kuzeyde sonbahar, güneyde ilkbahar", "Kuzeyde kış, güneyde yaz"); let mid = sel(q < 186.5, "Kuzeyde yaz, güneyde kış", late); return ["δ = \(nm(dec, 1))°", sel(q < 92.5, "Kuzeyde ilkbahar, güneyde sonbahar", mid)] }
    fileprivate func globe(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ rot: Double) { let c = cos(rd(23.5)); let s = sin(rd(23.5)); earth(p, x, y, r, rot, 23.5, dg(atan2(0.5 - y, 1 - x))); p.line(x + (r + 0.035) * s, y - (r + 0.035) * c, x - (r + 0.035) * s, y + (r + 0.035) * c).wd(1.1); p.line(x - r * c, y - r * s, x + r * c, y + r * s).stroke(Sc.RED).wd(0.6) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let ox = 0.76; let oy = 0.3; let r = 0.085; p.oval(1.0, 0.5, ox, oy).dashed().wd(0.8); p.head(1 - ox * 0.707, 0.5 + oy * 0.707, 0.55, 0.21); sunDisc(p, 1.0, 0.5, 0.1, true); let n = day(v)
        let d = [172.0, 266.0, 355.0, 80.0]; let names = ["21 Haziran", "23 Eylül", "21 Aralık", "21 Mart"]; let ly = [0.69, 0.96, 0.69, 0.04]
        for i in (span(4)) { let a = PI / 2 * (2 - i.toDouble()); let x = 1 + ox * cos(a); let y = 0.5 + oy * sin(a); let gap = abs(md(d[i] - n + 182.5, 365.0) - 182.5); if (n == 0.0 || gap > 13) { globe(p, x, y, pick(n == 0.0, r, r * 0.8), -20.0) }; p.txt(x, ly[i], names[i], 0.065) }
        // yörüngede ilerleyen Dünya (ekseni hep aynı yöne eğik)
        if (n != 0.0) { let a = -PI / 2 - 2 * PI * (n - 80) / 365; let x = 1 + ox * cos(a); let y = 0.5 + oy * sin(a); globe(p, x, y, r, md(n, 5.0) * 72 - 20); p.circle(x, y, r + 0.016).stroke(Sc.RED).wd(1.6).tag("now") }
    }
}

/// Ay evresi simgesi: [g] 0 yeni ay, 180 dolunay (Kuzey yarımküreden). 
fileprivate func phase(_ p: Pen, _ x: Double, _ y: Double, _ r: Double, _ g: Double) {
    p.circle(x, y, r).fill("#546E7A").wd(0.9); let w = g <= 180; let k = cos(rd(pick(w, g, 360 - g))); let s = pick(w, 1.0, -1.0); var q = [Double]()
    for i in (span(25)) { let a = rd(-90 + 180 * i.toDouble() / 24); q.add(x + s * r * cos(a)); q.add(y + r * sin(a)) }; for i in (span(25)) { let a = rd(90 - 180 * i.toDouble() / 24); q.add(x + s * k * r * cos(a)); q.add(y + r * sin(a)) }
    p.poly(q, true).fill("#FFF59D").noStroke(); p.circle(x, y, r).wd(0.9)
}
fileprivate func halfLit(_ p: Pen, _ x: Double, _ y: Double, _ r: Double) { p.circle(x, y, r).fill("#546E7A").wd(0.8); var q = [Double](); for i in (span(17)) { let a = rd(90 + 180 * i.toDouble() / 16); q.add(x + r * cos(a)); q.add(y + r * sin(a)) }; p.poly(q, true).fill("#FFF59D").noStroke(); p.circle(x, y, r).wd(0.8) }

final class MoonPhasesModel: SciModel {
    static let shared = MoonPhasesModel()
    private init() { super.init("sci.space.moon_phases", "Ay'ın evreleri", 1.25, 1.0, "Ay, evre, yeni ay, ilk dördün, dolunay, son dördün, hilal") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("d", "d", "Ay'ın yaşı (0: gösterme)", 0.0, 0.0, 29.5, 0.5, "gün")]
    override var derived: [Derived] { Self.DV }
    private static let DV: [Derived] = [Derived("P", "Aydınlık bölüm", unit: "%", solveFor: nil) { 50 * (1 - cos(2 * PI * $0["d"] / 29.53)) }]
    override func motionPeriod(_ v: ParamValues) -> Double? { 12.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.72; let y = 0.5; let r = 0.22; let ro = 0.4; let on = v.time != nil || v["d"] > 0; let g = (v.time != nil ? md(30 * tm(v), 360.0) : 360 * v["d"] / 29.53)
        for i in (span(5)) { let q = 0.14 + i.toDouble() * 0.18; p.vec(0.02, q, 0.2, q, "", "#F9A825") }
        p.circle(x, y, r).dashed().wd(0.7); p.head(x + r * cos(rd(157.5)), y + r * sin(rd(157.5)), 0.38, 0.92); earth(p, x, y, 0.065, -20.0 + 12 * g, 0.0, 180.0)
        for k in (span(8)) {
            let f = 45 * k.toDouble(); let a = rd(180 - f); let gap = abs(md(f - g + 180, 360.0) - 180); if (!on || gap > 22) { halfLit(p, x + r * cos(a), y + r * sin(a), pick(on, 0.028, 0.04)) }
            if (!on || gap > 13) { phase(p, x + ro * cos(a), y + ro * sin(a), pick(on, 0.036, 0.045), f) }; p.line(x + (r + 0.05) * cos(a), y + (r + 0.05) * sin(a), x + (ro - 0.055) * cos(a), y + (ro - 0.055) * sin(a)).dotted().wd(0.7)
        }
        if (on) {
            let a = rd(180 - g); halfLit(p, x + r * cos(a), y + r * sin(a), 0.045); p.circle(x + r * cos(a), y + r * sin(a), 0.056).stroke(Sc.RED).wd(1.4).tag("now"); phase(p, x + ro * cos(a), y + ro * sin(a), 0.052, g); p.circle(x + ro * cos(a), y + ro * sin(a), 0.063).stroke(Sc.RED).wd(1.4)
            let n = md(floor((g + 22.5) / 45), 8.0).toInt(); p.txtL(0.02, 0.04, ["Yeni ay", "Hilal", "İlk dördün", "Şişkin ay", "Dolunay", "Şişkin ay", "Son dördün", "Hilal"][n], 0.055); p.txtL(0.02, 0.965, "P = \(nm(50 * (1 - cos(rd(g))), 0)) %", 0.055)
        }
    }
}

/// Doğrunun ((x1,y1)-(x2,y2)) çembere ilk değdiği yer; değmezse x = [far] çizgisindeki yeri. 
fileprivate func hit(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ cx: Double, _ cy: Double, _ r: Double, _ far: Double) -> [Double] {
    let l = hypot(x2 - x1, y2 - y1); let dx = (x2 - x1) / l; let dy = (y2 - y1) / l; let b = (x1 - cx) * dx + (y1 - cy) * dy; let c = (x1 - cx) * (x1 - cx) + (y1 - cy) * (y1 - cy) - r * r; let d = b * b - c
    if (d < 0) { let m = min((far - x1) / dx, pick(dy > 0, 0.98 - y1, y1 - 0.02) / max(abs(dy), 1e-9)); return [x1 + dx * m, y1 + dy * m, 0.0] }; let t = -b - sqrt(d); return [x1 + dx * t, y1 + dy * t, 1.0]
}

final class SolarEclipseModel: SciModel {
    static let shared = SolarEclipseModel()
    private init() { super.init("sci.space.solar_eclipse", "Güneş tutulması", 2.0, 1.0, "tutulma, tam gölge, yarı gölge, Ay, Güneş, Dünya") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("y", "y", "Ay'ın yeri", 0.0, -100.0, 100.0, 5.0, "%")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    fileprivate func at(_ v: ParamValues) -> Double { (v.time == nil ? v["y"] / 100 : -cos(2 * PI * tm(v) / 10)) }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let q = at(v); let s = 0.17; let mx = 1.25; let my = 0.5 - 0.36 * q; let m = 0.05; let ex = 1.72; let er = 0.21; let on = v.time != nil || v["y"] != 0.0; let far = 1.98
        p.line(mx, 0.08, mx, 0.92).dashed().wd(pick(on, 0.6, 0.0)); earth(p, ex, 0.5, er, 60.0, 12.0, 999.0)
        // iç teğetler yarı gölgeyi, dış teğetler tam gölgeyi sınırlar; Dünya'ya değmeyen kenar uzayda sürer
        let pt = hit(0.2, 0.5 + s, mx, my - m, ex, 0.5, er, far); let pb = hit(0.2, 0.5 - s, mx, my + m, ex, 0.5, er, far); let ut = hit(0.2, 0.5 - s, mx, my - m, ex, 0.5, er, far); let ub = hit(0.2, 0.5 + s, mx, my + m, ex, 0.5, er, far)
        shade(p, mx, my, m, pt, pb, ex, er, "#90A4AE", 0.45); shade(p, mx, my, m, ut, ub, ex, er, "#263238", 0.85)
        p.line(0.2, 0.5 - s, pb[0], pb[1]).dashed().wd(0.6); p.line(0.2, 0.5 + s, pt[0], pt[1]).dashed().wd(0.6); p.line(0.2, 0.5 - s, ut[0], ut[1]).wd(0.7); p.line(0.2, 0.5 + s, ub[0], ub[1]).wd(0.7)
        sunDisc(p, 0.2, 0.5, s, false); p.circle(mx, my, m).fill("#B0BEC5").wd(1.0).tag("moon"); p.txt(0.2, 0.8, "Güneş", 0.07); p.txt(pick(on, mx - 0.11, mx), pick(on, my, my + 0.13), "Ay", 0.07); p.txt(ex, 0.84, "Dünya", 0.07)
        if (on) {
            // Dünya'da Güneş'e bakan noktadan (kırmızı) görünüş: Ay diski Güneş'in önünden geçer
            let x = 0.5; let y = 0.155; let r = 0.14; p.circle(ex - er, 0.5, 0.016).fill(Sc.RED).wd(0.7).tag("eye"); p.circle(x, y, r).fill(mixC("#90CAF9", "#0D1B3E", sc(1.2 - abs(q) * 5.2, 0.0, 1.0))).wd(0.9).tag("sky"); p.circle(x, y, 0.072).fill(SUN_C).noStroke(); let g = ring(x, y - 0.767 * q, 0.098, 0.098, 0.0, 40); var k = [Double]()
            if (abs(q) < 0.31) { for i in (span(40)) { let dx = g[2 * i] - x; let dy = g[2 * i + 1] - y; let d = max(hypot(dx, dy), 1e-9); let z = min(1.0, (r - 0.002) / d); k.add(x + dx * z); k.add(y + dy * z) }; p.poly(k, true).fill("#263238").noStroke() }
            let full = abs(q) < 0.034; if (full) { p.circle(x, y, 0.106).stroke("#FFF8E1").wd(2.4).op(0.85) }; p.txtL(0.67, 0.155, sel(full, "Tam tutulma", sel(abs(q) < 0.22, "Parçalı tutulma", "Tutulma yok")), 0.055)
        }
    }
    /// Ay'ın iki kenarından [a] ve [b] noktalarına uzanan gölge; ikisi de Dünya'daysa yüzeyi izler. 
    fileprivate func shade(_ p: Pen, _ mx: Double, _ my: Double, _ m: Double, _ a: [Double], _ b: [Double], _ ex: Double, _ er: Double, _ c: String, _ op: Double) {
        var q = [Double](); q.add(mx); q.add(my - m); q.add(a[0]); q.add(a[1]); let a1 = atan2(a[1] - 0.5, a[0] - ex); let b1 = atan2(b[1] - 0.5, b[0] - ex)
        if (a[2] > 0 || b[2] > 0) { let s = pick(a[2] > 0, md(a1, 2 * PI), 1.5 * PI); let e = pick(b[2] > 0, md(b1, 2 * PI), PI / 2); for i in (span(9)) { let g = mix(s, e, i.toDouble() / 8); q.add(ex + er * cos(g)); q.add(0.5 + er * sin(g)) } }
        q.add(b[0]); q.add(b[1]); q.add(mx); q.add(my + m); p.poly(q, true).fill(c).noStroke().op(op)
    }
}

final class LunarEclipseModel: SciModel {
    static let shared = LunarEclipseModel()
    private init() { super.init("sci.space.lunar_eclipse", "Ay tutulması", 2.0, 1.0, "tutulma, tam gölge, yarı gölge, Ay, Güneş, Dünya, kanlı ay") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("y", "y", "Ay'ın yeri", 0.0, -100.0, 100.0, 5.0, "%")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let q = (v.time == nil ? v["y"] / 100 : -cos(2 * PI * tm(v) / 10)); let s = 0.17; let e = 0.11; let mx = 1.72; let my = 0.5 - 0.42 * q; let m = 0.045; let f = 1.96; let on = v.time != nil || v["y"] != 0.0
        let pu = 0.5 + s + (-e - s) * (f - 0.2) / 0.8; let pd = 1 - pu; let uu = 0.5 - s + (s - e) * (f - 0.2) / 0.8; let ud = 1 - uu
        p.poly([1.0, 0.5 - e, f, pu, f, pd, 1.0, 0.5 + e], true).fill("#CFD8DC").noStroke().op(0.6); p.poly([1.0, 0.5 - e, f, uu, f, ud, 1.0, 0.5 + e], true).fill("#546E7A").noStroke().op(0.55)
        p.line(0.2, 0.5 - s, f, uu).wd(0.7); p.line(0.2, 0.5 + s, f, ud).wd(0.7); p.line(0.2, 0.5 + s, f, pu).dashed().wd(0.6); p.line(0.2, 0.5 - s, f, pd).dashed().wd(0.6)
        sunDisc(p, 0.2, 0.5, s, false); earth(p, 1.0, 0.5, e, 60.0, 12.0, 180.0)
        // Ay'ın bulunduğu uzaklıkta gölgelerin yarı yüksekliği
        let hu = 0.5 - (0.5 - s + (s - e) * (mx - 0.2) / 0.8); let hp = 0.5 - (0.5 + s + (-e - s) * (mx - 0.2) / 0.8); let d = abs(my - 0.5); let full = d + m <= hu; let some = d - m < hu; let pen = d - m < hp
        if (on) { p.line(mx, 0.05, mx, 0.95).dashed().wd(0.6) }; p.circle(mx, my, m).fill( (full ? "#B5553C" : (pen ? mixC("#F5F5DC", "#B0BEC5", sc((hp - d + m) / 0.12, 0.0, 1.0)) : "#FFFDE7"))).wd(1.0).tag("moon")
        if (some && !full) { var k = [Double](); let edge = pick(my < 0.5, 0.5 - hu, 0.5 + hu); for i in (span(33)) { let a = 2 * PI * i.toDouble() / 32; let yy = my + m * sin(a); k.add(mx + m * cos(a)); k.add(pick(my < 0.5, max(yy, edge), min(yy, edge))) }; p.poly(k, true).fill("#8D4A38").noStroke(); p.circle(mx, my, m).wd(1.0) }
        p.txt(0.2, 0.8, "Güneş", 0.07); p.txt(1.0, 0.7, "Dünya", 0.07); p.txt(pick(on, mx + 0.1, mx), pick(on, my, 0.62), "Ay", 0.07); if (on) { p.txt(1.36, 0.95, sel(full, "Tam Ay tutulması", sel(some, "Parçalı Ay tutulması", sel(pen, "Yarı gölge tutulması", "Tutulma yok"))), 0.055) }
    }
}

final class CometModel: SciModel {
    static let shared = CometModel()
    private init() { super.init("sci.space.comet", "Kuyruklu yıldız", 1.8, 1.0, "kuyrukluyıldız, koma, çekirdek, kuyruk, gökcismi") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("view", "Görünüm", ["cm_near", "cm_orbit"]), angP("pos", "φ", "Yörüngedeki yeri", 60.0, 0.0, 360.0, 15.0)]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "pos" || v.text("view") == "cm_orbit" }
    override func motionPeriod(_ v: ParamValues) -> Double? { 10.0 }
    fileprivate func twinkle(_ p: Pen, _ t: Double) { let l = [1.2, 0.18, 0.02, 0.6, 0.75, 0.018, 1.55, 0.35, 0.015, 0.25, 0.55, 0.016, 0.95, 0.88, 0.014]; for i in (span(5)) { p.poly(star5(p, l[3 * i], l[3 * i + 1], l[3 * i + 2] * (1 + 0.25 * sin(2 * PI * t / 2.5 + i.toDouble())), 0.4, 4), true).fill("#FDD835").wd(0.6) } }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = tm(v); twinkle(p, t)
        if (v.text("view") == "cm_orbit") {
            // basık elips yörünge: Güneş odakta; yakınken hızlı (eşit alanlar) ve kuyruğu uzun, kuyruk hep Güneş'in tersine
            let a = 0.76; let e = 0.88; let b = a * sqrt(1 - e * e); let cx = 0.9; let fx = cx + a * e; let m = rd(v["pos"]) + 2 * PI * t / 10; var q = m; for i in (span(30)) { q = q - (q - e * sin(q) - m) / (1 - e * cos(q)) }
            p.oval(cx, 0.5, a, b).dashed().wd(0.8); sunDisc(p, fx, 0.5, 0.065, true); let x = cx + a * cos(q); let y = 0.5 - b * sin(q); let r = hypot(x - fx, y - 0.5); let ux = (x - fx) / r; let uy = (y - 0.5) / r; let rx = pick(ux > 0, 1.77 - x, x - 0.03) / max(abs(ux), 0.01); let ry = pick(uy > 0, 0.97 - y, y - 0.03) / max(abs(uy), 0.01); let l = min(sc(0.085 / r, 0.05, 0.42), min(rx, ry) / 1.25)
            tail(p, x, y, ux, uy, l * 1.15, 0.018, "#B3D9F7", 0.0); tail(p, x, y, ux, uy, l, 0.03, "#FFE9A8", l * 0.28); p.circle(x, y, 0.028).fill("#E3F2FD").wd(0.7).tag("comet"); p.circle(x, y, 0.01).fill("#90A4AE").wd(0.8); return
        }
        let x = 1.36; let y = 0.64; sunDisc(p, 1.7, 0.9, 0.07, true)
        let up = cat([x + 0.02, y - 0.07, 1.14, 0.41, 0.72, 0.24, 0.05, 0.14], false, 8); let dn = cat([0.04, 0.36, 0.55, 0.45, 1.0, 0.59, x - 0.03, y + 0.08], false, 8); p.poly(up + dn, true).fill("#FFE9A8").wd(0.8).op(0.9)
        for k in (span(4)) { let c = k.toDouble(); let l = cat([x - 0.1, y - 0.01 + c * 0.02, 0.8, 0.36 + c * 0.04, 0.4, 0.22 + c * 0.045, 0.1, 0.19 + c * 0.045], false, 8); p.poly(l).stroke("#F9A825").wd(0.5).op(0.7); if (v.time != nil) { for j in (span(5)) { let u = md(t * 0.3 + j.toDouble() / 5 + noise(k, 2.0), 1.0); let g = place(l, u); p.circle(g[0], g[1], 0.008 * (1 - 0.6 * u)).fill("#F57F17").noStroke().op(1 - 0.8 * u).tag("grain") } } }
        p.poly([x - 0.01, y - 0.05, 0.56, 0.02, 0.7, 0.02, x + 0.03, y - 0.02], true).fill("#B3D9F7").wd(0.7).op(0.9); for k in (span(3)) { let ex = 0.6 + k.toDouble() * 0.04; p.line(x - 0.05, y - 0.05, ex, 0.04).stroke("#64B5F6").wd(0.5); if (v.time != nil) { for j in (span(4)) { let u = md(t * 0.6 + j.toDouble() / 4 + noise(k, 3.0), 1.0); p.circle(mix(x - 0.05, ex, u), mix(y - 0.05, 0.04, u), 0.006).fill("#1E88E5").noStroke().op(1 - 0.8 * u).tag("grain") } } }
        p.circle(x, y, 0.095 + 0.006 * sin(2 * PI * t / 2)).fill("#E3F2FD").noStroke().op(0.7); p.circle(x, y, 0.06).fill("#F5FAFF").wd(0.7); p.circle(x, y, 0.022).fill("#90A4AE").wd(1.0)
    }
    /// Kuyruk: uçtan [l] uzunlukta genişleyen, [bend] kadar kıvrık şerit. 
    fileprivate func tail(_ p: Pen, _ x: Double, _ y: Double, _ ux: Double, _ uy: Double, _ l: Double, _ w: Double, _ c: String, _ bend: Double) { var q = [Double](); for i in (span(13)) { let s = i.toDouble() / 12; q.add(x + ux * l * s - uy * bend * s * s); q.add(y + uy * l * s + ux * bend * s * s) }; p.poly(pipe(q, w * 0.6, w * (0.8 + l * 2), false, 0.0), true).fill(c).wd(0.6).op(0.9) }
}

final class GalaxyModel: SciModel {
    static let shared = GalaxyModel()
    private init() { super.init("sci.space.spiral_galaxy", "Sarmal gökada", 1.0, 1.0, "gökada, galaksi, Samanyolu, sarmal kol, yıldız", true) }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [angP("rot", "φ", "Dönme açısı", 0.0, 0.0, 360.0, 15.0)]
    override func motionPeriod(_ v: ParamValues) -> Double? { 16.0 }
    fileprivate func at(_ g: Double, _ r: Double) -> [Double] { let x = r * cos(g); let y = r * sin(g) * 0.7; let c = cos(rd(-20.0)); let s = sin(rd(-20.0)); return [0.5 + x * c - y * s, 0.5 + x * s + y * c] }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let o = rd(v["rot"]) + 2 * PI * md(tm(v), 16.0) / 16
        for k in (span(2)) { var q = [Double](); for i in (span(60)) { let g = 2.7 * PI * i.toDouble() / 59; q.addAll(at(g + o + PI * k.toDouble(), 0.045 * exp(0.235 * g))) }; p.poly(pipe(q, 0.03, 0.05, false, 0.0), true).fill("#B39DDB").noStroke().op(0.6); p.poly(pipe(q, 0.012, 0.022, false, 0.0), true).fill("#7E57C2").noStroke().op(0.5); p.poly(q).stroke("#5E35B1").wd(1.0) }
        p.oval(0.5, 0.5, 0.13, 0.091, -20.0).fill("#FFE082").noStroke().op(0.55); p.oval(0.5, 0.5, 0.075, 0.0525, -20.0).fill("#FFF59D").wd(0.6)
        for i in (span(35)) { let g = noise(i, 1.0) * 2.7 * PI; let r = 0.045 * exp(0.235 * g) + (noise(i, 2.0) - 0.5) * 0.07; for k in (span(2)) { let z = at(g + o + PI * k.toDouble(), r); p.dot(z[0], z[1], 0.004 + 0.005 * noise(i, 3.0), "#5E35B1") } }
    }
}

final class RocketModel: SciModel {
    static let shared = RocketModel()
    private init() { super.init("sci.space.rocket", "Roket", 0.55, 1.0, "roket, uzay aracı, fırlatma, uzay") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [numP("p", "p", "Motor gücü", 50.0, 0.0, 100.0, 10.0, "%")]
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let x = 0.275; let on = v.time != nil; let t = tm(v); let pw1 = v["p"] / 100
        if (on) {
            // kamera roketi izler: bulutlar geride kalır, gökyüzü kararır, yıldızlar çıkar
            let q = md(t, 8.0) / 8; let h = sc(pick(q < 0.93, q / 0.93, (1 - q) / 0.07), 0.0, 1.0); p.rrect(0.0, 0.0, 0.55, 1.0, 0.03).fill(mixC("#BBDEFB", "#0D1B3E", sc(h * 1.25 - 0.1, 0.0, 1.0))).noStroke().tag("sky")
            for i in (span(7)) { let s = sc(1.1 - h * 1.9, 0.0, 1.0); let y = md(noise(i, 1.0) + t * 0.5, 1.0) * 1.0; if (s > 0.02) { let cx = 0.06 + 0.43 * noise(i, 2.0); p.oval(cx, sc(y, 0.03, 0.97), 0.05, 0.02).fill("#FFFFFF").noStroke().op(0.85 * s); p.oval(cx + 0.02, sc(y - 0.012, 0.03, 0.97), 0.028, 0.02).fill("#FFFFFF").noStroke().op(0.85 * s) } }
            for i in (span(26)) { let s = sc(h * 2.4 - 1.1, 0.0, 1.0); if (s > 0.02) { p.circle(0.015 + 0.52 * noise(i, 3.0), 0.01 + 0.98 * md(noise(i, 4.0) + t * 0.125, 1.0), 0.002 + 0.003 * noise(i, 5.0)).fill("#FFFFFF").noStroke().op(s) } }
        }
        let f = min(pick(on, 0.85 + 0.15 * sin(t * 6 * PI) + 0.08 * sin(t * 9.5 * PI), 1.0) * (0.5 + pw1), 1.05)
        if (pw1 > 0) { p.smooth([x - 0.045, 0.82, x - 0.052, 0.85, x - 0.03, 0.83 + 0.09 * f, x, 0.83 + 0.15 * f, x + 0.03, 0.83 + 0.09 * f, x + 0.052, 0.85, x + 0.045, 0.82], true).fill(Sc.FLAME_OUT).wd(0.8).tag("flame"); p.smooth([x - 0.025, 0.82, x - 0.022, 0.83 + 0.05 * f, x, 0.83 + 0.09 * f, x + 0.022, 0.83 + 0.05 * f, x + 0.025, 0.82], true).fill(Sc.FLAME_IN).noStroke() }
        for s in ([-1.0, 1.0]) { p.poly([x + s * 0.1, 0.56, x + s * 0.22, 0.74, x + s * 0.22, 0.84, x + s * 0.1, 0.76], true).fill(Sc.RED).wd(1.1) }
        p.poly([x - 0.06, 0.76, x + 0.06, 0.76, x + 0.08, 0.83, x - 0.08, 0.83], true).fill("#607D8B").wd(1.0)
        let nose = cat([x - 0.1, 0.3, x - 0.083, 0.2, x - 0.045, 0.09, x, 0.02], false, 6); var b = [Double](); b.add(x - 0.1); b.add(0.77); b.addAll(nose); for i in (span(nose.count / 2)) { let j = nose.count / 2 - 1 - i; b.add(2 * x - nose[2 * j]); b.add(nose[2 * j + 1]) }; b.add(x + 0.1); b.add(0.77); p.poly(b, true).fill("#ECEFF1").wd(1.3)
        var c = [Double](); for i in (span(nose.count / 2)) { if (nose[2 * i + 1] <= 0.2) { c.add(nose[2 * i]); c.add(nose[2 * i + 1]) } }; let k = c.count / 2; for i in (span(k)) { let j = k - 1 - i; c.add(2 * x - c[2 * j]); c.add(c[2 * j + 1]) }; p.poly(c, true).fill(Sc.RED).wd(1.1)
        p.rect(x - 0.1, 0.62, 0.2, 0.035).fill(Sc.RED).wd(0.9); p.rect(x - 0.012, 0.66, 0.024, 0.17).fill("#C62828").wd(0.9); p.circle(x, 0.38, 0.058).fill("#B0BEC5").wd(1.1); p.circle(x, 0.38, 0.042).fill("#81D4FA").wd(0.9); p.oval(x - 0.0147, 0.3632, 0.0118, 0.0076, -35.0).fill("#FFFFFF").noStroke().op(0.6)
    }
}

final class SpaceSatelliteModel: SciModel {
    static let shared = SpaceSatelliteModel()
    private init() { super.init("sci.space.satellite", "Yapay uydu", 1.6, 1.0, "uydu, güneş paneli, anten, iletişim, uzay") }
    override var defs: [ParamDef] { Self.D }
    private static let D: [ParamDef] = [optP("view", "Görünüm", ["cm_near", "st_orbit"]), angP("pos", "φ", "Yörüngedeki yeri", 60.0, 0.0, 360.0, 15.0)]
    override func shown(_ d: ParamDef, _ v: ParamValues) -> Bool { d.key != "pos" || v.text("view") == "st_orbit" }
    override func motionPeriod(_ v: ParamValues) -> Double? { 8.0 }
    /// Uydu: merkezi ([x],[y]), ölçeği [k]. 
    fileprivate func craft(_ p: Pen, _ x: Double, _ y: Double, _ k: Double) {
        p.line(x - 0.3 * k, y, x + 0.3 * k, y).wd(1.6); for s in ([-0.74, 0.28]) { p.rect(x + s * k, y - 0.12 * k, 0.46 * k, 0.24 * k).fill("#1E4E9A").wd(1.2); for i in (span(4)) { let q = x + (s + 0.092 * (i.toDouble() + 1)) * k; p.line(q, y - 0.12 * k, q, y + 0.12 * k).stroke("#90CAF9").wd(0.7) }; p.line(x + s * k, y, x + (s + 0.46) * k, y).stroke("#90CAF9").wd(0.7) }
        let l = put([-0.14, -0.15, -0.1, -0.2, 0.18, -0.2, 0.14, -0.15], x, y, k, 0.0); p.poly(l, true).fill("#F7D774").wd(1.0); p.poly(put([0.14, -0.15, 0.18, -0.2, 0.18, 0.11, 0.14, 0.16], x, y, k, 0.0), true).fill("#D9A520").wd(1.0); p.rect(x - 0.14 * k, y - 0.15 * k, 0.28 * k, 0.31 * k).fill("#F4B942").wd(1.2)
        for i in (span(2)) { let q = y + (-0.047 + 0.103 * i.toDouble()) * k; p.line(x - 0.14 * k, q, x + 0.14 * k, q).stroke("#C98F1C").wd(0.6) }
        p.line(x, y - 0.2 * k, x + 0.04 * k, y - 0.3 * k).wd(1.2); var d = [Double](); for i in (span(13)) { let u = -0.1 + 0.2 * i.toDouble() / 12; d.add(u); d.add(0.05 - 5 * u * u) }; p.poly(put(d, x + 0.06 * k, y - 0.35 * k, k, -30.0), true).fill("#ECEFF1").wd(1.1); let a = put([0.0, 0.05, 0.0, -0.08], x + 0.06 * k, y - 0.35 * k, k, -30.0); p.line(a[0], a[1], a[2], a[3]).wd(0.9); p.dot(a[2], a[3], 0.012 * k)
        p.line(x - 0.06 * k, y + 0.16 * k, x - 0.08 * k, y + 0.29 * k).wd(1.0); p.dot(x - 0.08 * k, y + 0.29 * k, 0.01 * k)
    }
    /// Yayılan dalga halkaları ([dir] yönüne ±35°). 
    fileprivate func waves(_ p: Pen, _ x: Double, _ y: Double, _ dir: Double, _ r: Double, _ t: Double, _ c: String) { for i in (span(3)) { let u = md(t + i.toDouble() / 3, 1.0); let s = 0.03 + r * u; p.arc(x, y, s, s, dir - 35, 70.0).stroke(c).wd(1.4).op(1 - 0.85 * u).tag("wave") } }
    override func paint(_ p: Pen, _ v: ParamValues) {
        let t = tm(v)
        if (v.text("view") != "st_orbit") { craft(p, 0.8, 0.55, 1.0); if (v.time != nil) { waves(p, 0.82, 0.13, -120.0, 0.13, t, "#E53935"); waves(p, 0.72, 0.84, 95.0, 0.1, t + 0.5, "#1E88E5") }; return }
        // yörünge: önden geçer, Dünya'nın arkasında kaybolur; yer istasyonunu görünce sinyal gider
        let x = 0.8; let y = 0.52; let r = 0.24; let a = rd(v["pos"]) + 2 * PI * t / 8; let sx = x + 0.6 * cos(a); let sy = y + 0.2 * sin(a); let back = sin(a) < 0
        if (back) { p.oval(x, y, 0.6, 0.2).dashed().wd(0.9); craft(p, sx, sy, 0.22) }; earth(p, x, y, r, -20.0, 15.0, 999.0); if (!back) { p.arc(x, y, 0.6, 0.2, 0.0, 180.0).dashed().wd(0.9); craft(p, sx, sy, 0.22) }
        let gx = x + 0.02; let gy = y + 0.05; p.poly([gx - 0.02, gy + 0.035, gx, gy, gx + 0.02, gy + 0.035]).wd(1.2); p.dot(gx, gy, 0.01, Sc.RED); if (!back && sin(a) > 0.35) { p.line(gx, gy, sx, sy).stroke(Sc.RED).dashed().wd(1.0).tag("link"); if (v.time != nil) { let u = md(t * 1.5, 1.0); p.dot(mix(sx, gx, u), mix(sy, gy, u), 0.011, Sc.RED) } }
    }
}

let SCI_SPACE: [ParamModel] = [SolarSystemModel.shared, DayNightModel.shared, SeasonsModel.shared, MoonPhasesModel.shared, SolarEclipseModel.shared, LunarEclipseModel.shared, CometModel.shared, GalaxyModel.shared, RocketModel.shared, SpaceSatelliteModel.shared]
