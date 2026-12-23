// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciArt.kt`'den üretilir; elle değiştirmeyin.
import Foundation


// v64 K13 (biyoloji): hacimli, gölgeli ders kitabı illüstrasyonu araçları. Işık sol üstten gelir; gölge, içe daraltılmış ve
// ışığa kaydırılmış katmanlarla yapılır (dolgu renkleri düz olduğundan bütün çizicilerde ve dışa aktarmada aynıdır).

/// Catmull-Rom eğrisinin noktaları: [xy] kontrol noktaları, parça başına [n] nokta. 
func cat(_ xy: [Double], _ closed: Bool, _ n: Int) -> [Double] {
    let m = xy.count / 2; var r = [Double](); if (m < 3) { return xy }; let seg = (closed ? m : m - 1)
    for i in (span(seg)) {
        let a = (closed ? (i + m - 1) % m : max(i - 1, 0)); let c = (i + 1) % m; let d = (closed ? (i + 2) % m : min(i + 2, m - 1))
        for j in (span(n)) { let t = j.toDouble() / n.toDouble(); let t2 = t * t; let t3 = t2 * t; let q = -0.5 * t3 + t2 - 0.5 * t; let w = 1.5 * t3 - 2.5 * t2 + 1; let e = -1.5 * t3 + 2 * t2 + 0.5 * t; let f = 0.5 * t3 - 0.5 * t2; r.add(q * xy[2 * a] + w * xy[2 * i] + e * xy[2 * c] + f * xy[2 * d]); r.add(q * xy[2 * a + 1] + w * xy[2 * i + 1] + e * xy[2 * c + 1] + f * xy[2 * d + 1]) }
    }
    if (!closed) { r.add(xy[2 * m - 2]); r.add(xy[2 * m - 1]) }; return r
}
/// Kapalı çokgeni içe [d] kadar daraltıp ([sx],[sy]) kaydırır; içe sığmayan köşeler atılır. 
func inset(_ xy: [Double], _ d: Double, _ sx: Double, _ sy: Double) -> [Double] {
    let n = xy.count / 2; var r = [Double](); if (n < 4) { return r }; var area = 0.0
    for i in (span(n)) { let j = (i + 1) % n; area = area + xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1] }
    let o = pick(area > 0, 1.0, -1.0); let lim = d * d * 0.86
    for i in (span(n)) {
        let a = (i + n - 1) % n; let b = (i + 1) % n; let dx = xy[2 * b] - xy[2 * a]; let dy = xy[2 * b + 1] - xy[2 * a + 1]; let l = max(hypot(dx, dy), 1e-9); let x = xy[2 * i] - o * dy / l * d; let y = xy[2 * i + 1] + o * dx / l * d; var ok = true; var j = 0
        while (ok && j < n) { let u = xy[2 * j] - x; let v = xy[2 * j + 1] - y; if (u * u + v * v < lim) { ok = false }; j = j + 1 }
        if (ok) { r.add(x + sx); r.add(y + sy) }
    }
    return r
}
/// Orta çizgi boyunca [r1]'den [r2]'ye değişen kalınlıkta boru; [round] uçları yuvarlak. [side] kaydırma (ışık katmanları). 
func pipe(_ xy: [Double], _ r1: Double, _ r2: Double, _ round: Bool, _ side: Double) -> [Double] {
    let n = xy.count / 2; var lx = [Double](); var rx = [Double](); if (n < 2) { return lx }
    for i in (span(n)) { let a = max(i - 1, 0); let b = min(i + 1, n - 1); let dx = xy[2 * b] - xy[2 * a]; let dy = xy[2 * b + 1] - xy[2 * a + 1]; let l = max(hypot(dx, dy), 1e-9); let r = mix(r1, r2, i.toDouble() / (n - 1).toDouble()); let e = (dy * 0.3 - dx * 0.36) / l * r * side; let sx = pick(round, -r * side * 0.3, -e * dy / l); let sy = pick(round, -r * side * 0.36, e * dx / l); let x = xy[2 * i] + sx; let y = xy[2 * i + 1] + sy; let k = r * (1 - side); lx.add(x - dy / l * k); lx.add(y + dx / l * k); rx.add(x + dy / l * k); rx.add(y - dx / l * k)
        if (round && i == n - 1) { let an = atan2(dx, -dy); for j in (span(5)) { let t = an - PI * (j.toDouble() + 1) / 6; lx.add(x + k * cos(t)); lx.add(y + k * sin(t)) } } }
    for i in (span(n)) { let j = n - 1 - i; lx.add(rx[2 * j]); lx.add(rx[2 * j + 1]) }
    if (round) { let dx = xy[2] - xy[0]; let dy = xy[3] - xy[1]; let x = xy[0] - r1 * side * 0.3; let y = xy[1] - r1 * side * 0.36; let k = r1 * (1 - side); let an = atan2(-dx, dy); for j in (span(5)) { let t = an - PI * (j.toDouble() + 1) / 6; lx.add(x + k * cos(t)); lx.add(y + k * sin(t)) } }
    return lx
}
/// [xy]'nin [t] oranındaki yeri ve yönü: x, y, açı (radyan). 
func place(_ xy: [Double], _ t: Double) -> [Double] { let a = along(xy, max(t - 0.01, 0.0)); let b = along(xy, min(t + 0.01, 1.0)); let c = along(xy, t); return [c[0], c[1], atan2(b[1] - a[1], b[0] - a[0])] }
/// Yerel noktaları [s] ile ölçekler, [rot] derece döndürür, ([x],[y])'ye taşır. 
func put(_ l: [Double], _ x: Double, _ y: Double, _ s: Double, _ rot: Double) -> [Double] { let c = cos(rd(rot)) * s; let n = sin(rd(rot)) * s; var r = [Double](); for i in (span(l.count / 2)) { r.add(x + l[2 * i] * c - l[2 * i + 1] * n); r.add(y + l[2 * i] * n + l[2 * i + 1] * c) }; return r }
/// Elipsin [n] noktası. 
func ring(_ x: Double, _ y: Double, _ rx: Double, _ ry: Double, _ rot: Double, _ n: Int) -> [Double] { let c = cos(rd(rot)); let s = sin(rd(rot)); var r = [Double](); for i in (span(n)) { let a = 2 * PI * i.toDouble() / n.toDouble(); let u = rx * cos(a); let v = ry * sin(a); r.add(x + u * c - v * s); r.add(y + u * s + v * c) }; return r }
/// Belirlenimci 0..1 sayı ([i] sıra, [s] tohum). 
func noise(_ i: Int, _ s: Double) -> Double { md(sin(i.toDouble() * 12.9898 + s * 78.233) * 43758.5453, 1.0) }

/// Resim kalemi: çizimi ([ox],[oy]) + [k]·(x,y)'ye taşır; [mark] bölümü sarıya boyanır, ötekiler soluklaşır. 
final class Art {
    let p: Pen; let ox: Double; let oy: Double; let k: Double; let mark: String
    init(_ p: Pen, _ ox: Double, _ oy: Double, _ k: Double, _ mark: String) { self.p = p; self.ox = ox; self.oy = oy; self.k = k; self.mark = mark }
    var cur: String = "art"
    /// Bundan sonraki çizimlerin bölümü. 
    func on(_ id: String) { cur = id }
    func tone(_ c: String) -> String { (mark == "" || mark == "mark_none" ? c : (cur == mark ? mixC(c, "#FFE600", 0.65) : mixC(c, "#FFFFFF", 0.5))) }
    func edge(_ c: String) -> String { tone(mixC(c, "#1A0E12", 0.58)) }
    fileprivate func name() -> String { (cur == mark ? "mark" : cur) }
    func tr(_ xy: [Double]) -> [Double] { var r = [Double](); for i in (span(xy.count / 2)) { r.add(ox + k * xy[2 * i]); r.add(oy + k * xy[2 * i + 1]) }; return r }
    /// Düz renkli çokgen; [w] kenar kalınlığı (0: kenarsız). 
    func flat(_ xy: [Double], _ c: String, _ w: Double) { if (xy.count < 6) { return }; let q = p.poly(tr(xy), true).fill(tone(c)); if (w > 0) { q.stroke(edge(c)).wd(w * k) } else { q.noStroke() }; q.tag(name()) }
    func glass(_ xy: [Double], _ c: String, _ a: Double) { if (xy.count < 6) { return }; p.poly(tr(xy), true).fill(tone(c)).noStroke().op(a).tag(name()) }
    /// Hacimli gövde: kenarı koyu, ışık alan yanı açık; [d] gölgenin derinliği, [n] katman. 
    func body(_ xy: [Double], _ c: String, _ d: Double, _ n: Int, _ w: Double) {
        let dark = mixC(c, "#24060F", 0.3); flat(xy, dark, w); let light = mixC(c, "#FFFFFF", 0.3)
        for i in (span(n)) { let t = (i.toDouble() + 1) / n.toDouble(); let q = inset(xy, d * t, -d * t * 0.24, -d * t * 0.3); let z = (t < 0.6 ? mixC(dark, c, t / 0.6) : mixC(c, light, (t - 0.6) / 0.4)); if (q.count > 10) { p.poly(tr(q), true).fill(tone(z)).noStroke().tag(name()) } }
    }
    /// Çukur (kesitte boşluk): ortası koyu. 
    func hollow(_ xy: [Double], _ c: String, _ d: Double, _ n: Int, _ w: Double) {
        let dark = mixC(c, "#24060F", 0.42); flat(xy, mixC(c, "#FFFFFF", 0.18), w)
        for i in (span(n)) { let t = (i.toDouble() + 1) / n.toDouble(); let q = inset(xy, d * t, d * t * 0.2, d * t * 0.24); if (q.count > 10) { p.poly(tr(q), true).fill(tone(mixC(c, dark, t))).noStroke().tag(name()) } }
    }
    func blob(_ xy: [Double], _ c: String, _ d: Double) { body(cat(xy, true, 7), c, d, 7, 1.1) }
    func cave(_ xy: [Double], _ c: String, _ d: Double) { hollow(cat(xy, true, 7), c, d, 4, 1.0) }
    /// Küre ya da elipsoit. 
    func ball(_ x: Double, _ y: Double, _ rx: Double, _ ry: Double, _ rot: Double, _ c: String) {
        let m = (max(rx, ry) < 0.02 ? 14 : 28); let dark = mixC(c, "#24060F", 0.3); flat(ring(x, y, rx, ry, rot, m), dark, 0.9); let n = (max(rx, ry) < 0.02 ? 2 : 4); let light = mixC(c, "#FFFFFF", 0.5)
        for i in (span(n)) { let t = (i.toDouble() + 1) / n.toDouble(); let z = (t < 0.6 ? mixC(dark, c, t / 0.6) : mixC(c, light, (t - 0.6) / 0.4)); p.poly(tr(ring(x - rx * 0.26 * t, y - ry * 0.3 * t, rx * (1 - 0.68 * t), ry * (1 - 0.68 * t), rot, m)), true).fill(tone(z)).noStroke().tag(name()) }
        if (n == 4) { p.poly(tr(ring(x - rx * 0.34, y - ry * 0.4, rx * 0.16, ry * 0.11, rot, 12)), true).fill("#FFFFFF").noStroke().op(0.7).tag(name()) }
    }
    /// Hacimli boru (damar, bronş, bağırsak). 
    func tube(_ xy: [Double], _ r1: Double, _ r2: Double, _ c: String, _ round: Bool) {
        let q = cat(xy, false, 7); let dark = mixC(c, "#24060F", 0.32); flat(pipe(q, r1, r2, round, 0.0), dark, 1.0)
        for i in (span(4)) { let s = 0.24 + 0.2 * i.toDouble(); let z = [mixC(dark, c, 0.6), c, mixC(c, "#FFFFFF", 0.22), mixC(c, "#FFFFFF", 0.45)][i]; p.poly(tr(pipe(q, r1, r2, round, s)), true).fill(tone(z)).noStroke().tag(name()) }
    }
    /// Kenarsız boru katmanı (renk geçişli damar için). 
    func tubeRaw(_ q: [Double], _ r: Double, _ c: String) { let dark = mixC(c, "#24060F", 0.32); p.poly(tr(pipe(q, r, r, false, 0.0)), true).fill(tone(dark)).noStroke().tag(name()); for i in (span(4)) { let s = 0.24 + 0.2 * i.toDouble(); let z = [mixC(dark, c, 0.6), c, mixC(c, "#FFFFFF", 0.22), mixC(c, "#FFFFFF", 0.45)][i]; p.poly(tr(pipe(q, r, r, false, s)), true).fill(tone(z)).noStroke().tag(name()) } }
    /// Düz renkli, ölçekle büyüyen çizgi (lif, sinir, iplik). 
    func cord(_ xy: [Double], _ r1: Double, _ r2: Double, _ c: String) { p.poly(tr(pipe(cat(xy, false, 5), r1, r2, true, 0.0)), true).fill(tone(c)).noStroke().tag(name()) }
    /// İnce çizgi. 
    func line(_ xy: [Double], _ c: String, _ w: Double) { p.poly(tr(cat(xy, false, 6))).stroke(tone(c)).wd(w * k).tag(name()) }
    func poly(_ xy: [Double], _ c: String, _ w: Double) { p.poly(tr(xy)).stroke(tone(c)).wd(w * k).tag(name()) }
    func dot(_ x: Double, _ y: Double, _ r: Double, _ c: String) { p.poly(tr(ring(x, y, r, r, 0.0, (r < 0.006 ? 8 : 16))), true).fill(tone(c)).noStroke().tag(name()) }
    func arrow(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ c: String) { p.vec(ox + k * x1, oy + k * y1, ox + k * x2, oy + k * y2, "", c) }
}
