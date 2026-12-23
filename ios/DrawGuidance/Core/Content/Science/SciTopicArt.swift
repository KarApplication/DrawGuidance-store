// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciTopicArt.kt`'den üretilir; elle değiştirmeyin.
import Foundation


// v64 K13 (biyoloji B2–B7): konu şekillerinin illüstrasyon parçaları (zar, kromozom, ribozom, manzara, gövde …).

func art(_ p: Pen) -> Art { Art(p, 0.0, 0.0, 1.0, "") }
/// Başka bir çizimi küçültüp yerleştirmek için kalem. 
func artAt(_ p: Pen, _ x: Double, _ y: Double, _ k: Double) -> Art { Art(p, x, y, k, "") }

// ---- zar

/// Fosfolipit çift katmanı; [gx] çevresinde [gw] açıklık. [fy]: her x için dikey kayma (0). 
func bilayerArt(_ a: Art, _ x1: Double, _ x2: Double, _ y: Double, _ gx: Double, _ gw: Double) {
    let s = 0.0335; let n = ((x2 - x1) / s).toInt()
    for i in (span(n)) { let x = x1 + s * (i.toDouble() + 0.5); if (abs(x - gx) > gw) { for d in ([-1.0, 1.0]) { let w = 0.004 * sin(i.toDouble() * 2.1); a.line([x - 0.005, y + d * 0.05, x - 0.007 + w, y + d * 0.03, x - 0.005, y + d * 0.006], "#E2A93B", 1.6); a.line([x + 0.005, y + d * 0.05, x + 0.008 + w, y + d * 0.03, x + 0.006, y + d * 0.006], "#E2A93B", 1.6) } } }
    for i in (span(n)) { let x = x1 + s * (i.toDouble() + 0.5); if (abs(x - gx) > gw) { a.ball(x, y - 0.062, 0.0165, 0.0165, 0.0, "#5D9BE0"); a.ball(x, y + 0.062, 0.0165, 0.0165, 0.0, "#5D9BE0"); if (i % 5 == 3) { a.body(capsule(x + 0.017, y - 0.028, 0.017, 0.0065, 90.0, 4), "#F2D34B", 0.004, 2, 0.6) } } }
}
/// Zar yüzeyindeki şeker zinciri. 
func sugarChain(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { let q = [0.0, 0.0, 0.004, -0.024, -0.004, -0.046, 0.012, -0.064, -0.02, -0.062, 0.018, -0.086, -0.028, -0.084]; a.poly(put([0.0, 0.0, 0.004, -0.024, -0.004, -0.046, 0.012, -0.064, 0.018, -0.086], x, y, s, 0.0), "#5B8A3A", 1.4); a.poly(put([-0.004, -0.046, -0.02, -0.062, -0.028, -0.084], x, y, s, 0.0), "#5B8A3A", 1.4); for i in (span(7)) { let z = put([q[2 * i], q[2 * i + 1]], x, y, s, 0.0); a.flat(ring(z[0], z[1], 0.0095 * s, 0.0095 * s, 0.0, 6), sel(i % 2 == 0, "#8BC34A", "#4CAF82"), 0.7) } }

// ---- kromozom

/// Kromozom: [dup] iki kromatitli; [c] renk, [l] yarı boy, [rot] dönme. 
func chromArt(_ a: Art, _ x: Double, _ y: Double, _ l: Double, _ c: String, _ dup: Bool, _ rot: Double) {
    let dark = mixC(c, "#24060F", 0.45); let lite = mixC(c, "#FFFFFF", 0.4); let r = l * 0.2; let ds = (dup ? [-1.0, 1.0] : [0.0])
    for d in (ds) { let q = (dup ? put([d * l * 0.42, -l, d * l * 0.24, -l * 0.5, d * l * 0.14, 0.0, d * l * 0.27, l * 0.55, d * l * 0.46, l * 1.05], x, y, 1.0, rot) : put([l * 0.16, -l, 0.0, -l * 0.4, 0.0, 0.0, l * 0.04, l * 0.5, l * 0.2, l * 1.05], x, y, 1.0, rot)); a.cord(q, r * 1.18, r * 1.18, dark); a.cord(q, r, r, c); var h = [Double](); for i in (span(q.count / 2)) { h.add(q[2 * i] - r * 0.3); h.add(q[2 * i + 1] - r * 0.3) }; a.cord(h, r * 0.34, r * 0.34, lite); if (l > 0.03) { for i in (span(4)) { let z = along(q, [0.12, 0.3, 0.68, 0.86][i]); a.flat(put(capsule(0.0, 0.0, r * 0.95, r * 0.2, 0.0, 3), z[0], z[1], 1.0, rot), dark, 0.0) } } }
    a.ball(x, y, r * 1.05, r * 0.85, rot, "#8C6FC0")
}
/// İğ iplikleri ve kutuplardaki sentrozomlar. 
func spindleArt(_ a: Art, _ cx: Double, _ cy: Double, _ rx: Double, _ ry: Double, _ n: Int) {
    for s in ([-1.0, 1.0]) { for i in (span(9)) { let t = rd(100 + 160 * i.toDouble() / 8); a.poly([cx + s * rx * 0.86, cy, cx + s * (rx * 0.86 - 0.12 * rx * cos(t)), cy + 0.2 * ry * sin(t)], "#C9A24B", 0.6) } }
    for i in (span(n)) { let y = cy + ry * 0.76 * (2 * (i.toDouble() + 0.5) / n.toDouble() - 1); a.line([cx - rx * 0.85, cy, cx - rx * 0.45, mix(cy, y, 0.78), cx, y, cx + rx * 0.45, mix(cy, y, 0.78), cx + rx * 0.85, cy], "#C9A24B", 0.9) }
    for s in ([-1.0, 1.0]) { let k = min(rx, 0.45); a.tube([cx + s * rx * 0.86 - k * 0.04, cy - k * 0.02, cx + s * rx * 0.86 + k * 0.03, cy - k * 0.03], k * 0.017, k * 0.017, "#E8B33C", false); a.ball(cx + s * rx * 0.86, cy + k * 0.03, k * 0.021, k * 0.021, 0.0, "#E8B33C") }
}
/// Hücre gövdesi (elips); [pinch] ortadan boğumlanma. 
func cellBody(_ a: Art, _ cx: Double, _ cy: Double, _ rx: Double, _ ry: Double, _ pinch: Double) {
    var q = [Double](); for i in (span(110)) { let t = 2 * PI * i.toDouble() / 110; let x = rx * cos(t); let f = 1 - pinch * exp(-pw(x / (rx * 0.3), 2.0)); q.add(cx + x); q.add(cy + ry * sin(t) * f) }
    a.body(q, "#E39A72", min(rx, ry) * 0.06, 3, 1.4); let c = inset(q, min(rx, ry) * 0.07, 0.0, 0.0); a.flat(c, "#F8D9BD", 0.6); for i in (span(3)) { a.flat(inset(q, min(rx, ry) * (0.14 + 0.09 * i.toDouble()), 0.0, 0.0), mixC("#F8D9BD", "#FFFFFF", 0.17 * (i.toDouble() + 1)), 0.0) }
}
/// Çekirdek zarı ([hole] parçalanmış). 
func envelope(_ a: Art, _ x: Double, _ y: Double, _ r: Double, _ hole: Bool) { if (hole) { for i in (span(12)) { let t = 30 * i.toDouble(); var q = [Double](); for j in (span(5)) { let z = rd(t + 4.5 * j.toDouble()); q.add(x + r * cos(z)); q.add(y + r * sin(z)) }; a.cord(q, 0.0055, 0.0055, "#8F74CE") } } else { a.ball(x, y, r, r, 0.0, "#8F74CE"); a.flat(ring(x, y, r * 0.88, r * 0.88, 0.0, 34), "#D3C4F2", 0.6); a.flat(ring(x - r * 0.06, y - r * 0.07, r * 0.68, r * 0.68, 0.0, 26), "#E4DAF8", 0.0) } }

// ---- protein sentezi

func ribosomeArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { a.body(cat(put([-0.14, 0.02, -0.1, -0.02, 0.0, -0.012, 0.1, -0.02, 0.145, 0.02, 0.1, 0.06, 0.0, 0.07, -0.1, 0.06], x, y, s, 0.0), true, 5), "#9C86D6", 0.03 * s, 4, 1.0); a.body(cat(put([-0.17, -0.05, -0.16, -0.14, -0.09, -0.2, -0.02, -0.185, 0.05, -0.215, 0.13, -0.18, 0.175, -0.1, 0.15, -0.04, 0.05, -0.028, -0.08, -0.03], x, y, s, 0.0), true, 5), "#7E68C2", 0.05 * s, 5, 1.0) }
/// tRNA: yonca yaprağı katlanması; dibinde antikodon. 
func trnaArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { let q = put([-0.02, 0.0, -0.028, -0.03, -0.012, -0.05, -0.012, -0.085, -0.045, -0.095, -0.062, -0.115, -0.045, -0.135, -0.014, -0.122, -0.01, -0.19], x, y, s, 0.0); let w = put([0.02, 0.0, 0.028, -0.03, 0.012, -0.05, 0.012, -0.085, 0.045, -0.095, 0.062, -0.115, 0.045, -0.135, 0.014, -0.122, 0.01, -0.165], x, y, s, 0.0); for c in (span(2)) { a.cord(q, pick(c == 0, 0.0085, 0.0055) * s, pick(c == 0, 0.0085, 0.0055) * s, sel(c == 0, "#4B7A2B", "#A5D46A")); a.cord(w, pick(c == 0, 0.0085, 0.0055) * s, pick(c == 0, 0.0085, 0.0055) * s, sel(c == 0, "#4B7A2B", "#A5D46A")) }; for i in (span(3)) { let z = put([-0.012, -0.055 - 0.0125 * i.toDouble(), 0.012, -0.055 - 0.0125 * i.toDouble()], x, y, s, 0.0); a.poly(z, "#4B7A2B", 1.0) } }
/// Enzim: girintili yumru. 
func enzymeArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double, _ rot: Double, _ c: String) { a.body(cat(put([0.09, 0.0, 0.03, -0.012, 0.07, -0.045, 0.02, -0.08, -0.05, -0.075, -0.09, -0.025, -0.085, 0.035, -0.04, 0.08, 0.03, 0.078, 0.075, 0.045, 0.03, 0.012], x, y, s, rot), true, 5), c, 0.035 * s, 5, 1.0) }

// ---- manzara ve canlılar

func cloudArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double, _ c: String) { var q = [Double](); let b = [-0.12, 0.03, 0.045, -0.075, -0.02, 0.055, -0.005, -0.045, 0.07, 0.07, -0.015, 0.05, 0.12, 0.025, 0.04, 0.0, 0.035, 0.07]; for i in (span(6)) { let z = put([b[3 * i], b[3 * i + 1]], x, y, s, 0.0); a.flat(ring(z[0] + 0.006 * s, z[1] + 0.012 * s, b[3 * i + 2] * s * 1.08, b[3 * i + 2] * s, 0.0, 22), mixC(c, "#37474F", 0.24), 0.0) }; for i in (span(6)) { let z = put([b[3 * i], b[3 * i + 1]], x, y, s, 0.0); a.flat(ring(z[0], z[1], b[3 * i + 2] * s, b[3 * i + 2] * s * 0.92, 0.0, 22), c, 0.0); q.add(z[0]) }; for i in (span(6)) { let z = put([b[3 * i], b[3 * i + 1]], x, y, s, 0.0); a.flat(ring(z[0] - 0.012 * s, z[1] - 0.016 * s, b[3 * i + 2] * s * 0.66, b[3 * i + 2] * s * 0.6, 0.0, 18), mixC(c, "#FFFFFF", 0.7), 0.0) } }
func treeArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { a.tube([x, y, x - 0.004 * s, y - 0.09 * s, x + 0.004 * s, y - 0.17 * s], 0.018 * s, 0.01 * s, "#7A5236", false); a.cord([x, y - 0.1 * s, x + 0.04 * s, y - 0.16 * s], 0.007 * s, 0.004 * s, "#6B4630"); a.cord([x, y - 0.11 * s, x - 0.045 * s, y - 0.17 * s], 0.007 * s, 0.004 * s, "#6B4630"); let b = [-0.06, -0.17, 0.05, 0.06, -0.165, 0.05, 0.0, -0.18, 0.055, -0.035, -0.225, 0.05, 0.04, -0.225, 0.048, 0.0, -0.265, 0.042]; for i in (span(6)) { a.ball(x + s * b[3 * i], y + s * b[3 * i + 1], s * b[3 * i + 2], s * b[3 * i + 2] * 0.9, 0.0, sel(i % 2 == 0, "#4E9A3A", "#5FAE46")) } }
func sunArt(_ a: Art, _ x: Double, _ y: Double, _ r: Double) { for i in (span(12)) { let t = PI / 6 * i.toDouble(); a.flat([x + r * 1.18 * cos(t - 0.1), y + r * 1.18 * sin(t - 0.1), x + r * 1.18 * cos(t + 0.1), y + r * 1.18 * sin(t + 0.1), x + r * 1.55 * cos(t), y + r * 1.55 * sin(t)], "#FFC93C", 0.0) }; a.ball(x, y, r, r, 0.0, "#FFC933") }
func mountainArt(_ a: Art, _ x0: Double, _ x1: Double, _ y: Double, _ h: Double) {
    let w = x1 - x0; let l = [0.0, 0.0, 0.14, -0.34, 0.22, -0.44, 0.38, -1.0, 0.47, -0.8, 0.55, -0.72, 0.66, -0.86, 0.8, -0.42, 1.0, 0.0]; var q = [Double](); for i in (span(9)) { q.add(x0 + w * l[2 * i]); q.add(y + h * l[2 * i + 1]) }; a.flat(q, "#8D7B6C", 1.0)
    a.flat([x0 + w * 0.38, y - h, x0 + w * 0.47, y - h * 0.8, x0 + w * 0.42, y - h * 0.5, x0 + w * 0.5, y - h * 0.2, x0 + w * 0.46, y, x0 + w * 0.62, y, x0 + w * 0.6, y - h * 0.4, x0 + w * 0.55, y - h * 0.72, x0 + w * 0.47, y - h * 0.8], "#6E5E52", 0.0); a.flat([x0 + w * 0.66, y - h * 0.86, x0 + w * 0.8, y - h * 0.42, x0 + w, y, x0 + w * 0.76, y, x0 + w * 0.72, y - h * 0.4], "#6E5E52", 0.0)
    a.flat([x0 + w * 0.38, y - h, x0 + w * 0.47, y - h * 0.8, x0 + w * 0.44, y - h * 0.7, x0 + w * 0.41, y - h * 0.78, x0 + w * 0.37, y - h * 0.66, x0 + w * 0.33, y - h * 0.75, x0 + w * 0.3, y - h * 0.72], "#F7FAFC", 0.6); a.flat([x0 + w * 0.66, y - h * 0.86, x0 + w * 0.715, y - h * 0.68, x0 + w * 0.67, y - h * 0.7, x0 + w * 0.63, y - h * 0.64, x0 + w * 0.6, y - h * 0.78], "#F7FAFC", 0.6)
}
func grassArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { for i in (span(13)) { let u = (i.toDouble() - 6) / 6; let h = s * (0.075 + 0.04 * noise(i, 3.3)); a.cord([x + u * s * 0.05, y, x + u * s * 0.065, y - h * 0.55, x + u * s * 0.12, y - h], 0.0052 * s, 0.001 * s, sel(i % 2 == 0, "#4E9A3A", "#86C05A")) } }
/// Otçul (inek): yandan. 
func cowArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) {
    let c = "#B9774A"; for i in (span(4)) { let u = [-0.075, -0.05, 0.045, 0.07][i]; a.cord(put([u, 0.01, u + 0.002, 0.045, u, 0.085], x, y, s, 0.0), 0.0135 * s, 0.0085 * s, sel(i % 2 == 0, "#8E5732", c)); a.flat(put([u - 0.011, 0.08, u + 0.011, 0.08, u + 0.012, 0.092, u - 0.012, 0.092], x, y, s, 0.0), "#3B2A20", 0.0) }
    a.cord(put([-0.105, -0.03, -0.125, 0.0, -0.12, 0.05], x, y, s, 0.0), 0.005 * s, 0.004 * s, "#8E5732"); a.body(cat(put([-0.11, -0.03, -0.08, -0.058, 0.0, -0.05, 0.075, -0.06, 0.105, -0.025, 0.095, 0.025, 0.03, 0.045, -0.06, 0.04, -0.105, 0.02], x, y, s, 0.0), true, 5), c, 0.035 * s, 5, 1.0); a.flat(cat(put([-0.05, -0.045, 0.0, -0.04, 0.01, -0.005, -0.03, 0.01, -0.06, -0.01], x, y, s, 0.0), true, 4), "#F5EBDD", 0.0)
    a.body(cat(put([0.085, -0.055, 0.12, -0.082, 0.155, -0.075, 0.185, -0.04, 0.18, -0.022, 0.15, -0.025, 0.11, 0.0, 0.09, -0.01], x, y, s, 0.0), true, 5), c, 0.02 * s, 4, 1.0); a.body(put(ring(0.18, -0.031, 0.014, 0.012, 20.0, 12), x, y, s, 0.0), "#F0C5B0", 0.006 * s, 2, 0.7); a.cord(put([0.118, -0.08, 0.11, -0.102, 0.122, -0.112], x, y, s, 0.0), 0.0045 * s, 0.002 * s, "#F0E4CC"); a.body(put(capsule(0.1, -0.07, 0.018, 0.007, 20.0, 4), x, y, s, 0.0), "#8E5732", 0.004 * s, 2, 0.6); let e = put([0.143, -0.057], x, y, s, 0.0); a.dot(e[0], e[1], 0.0045 * s, "#1E1410")
}
/// Fabrika ve duman. 
func factoryArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double) { for i in (span(5)) { a.glass(ring(x + s * (0.055 + 0.016 * i.toDouble()), y - s * (0.2 + 0.035 * i.toDouble()), s * (0.014 + 0.007 * i.toDouble()), s * (0.012 + 0.006 * i.toDouble()), 0.0, 16), "#6B7278", 0.55) }; a.flat([x + s * 0.04, y, x + s * 0.046, y - s * 0.18, x + s * 0.066, y - s * 0.18, x + s * 0.072, y], "#B5533C", 1.0); a.flat([x + s * 0.045, y - s * 0.15, x + s * 0.067, y - s * 0.15, x + s * 0.068, y - s * 0.13, x + s * 0.044, y - s * 0.13], "#F3E6DA", 0.0); a.flat([x - s * 0.09, y, x - s * 0.09, y - s * 0.08, x - s * 0.05, y - s * 0.115, x - s * 0.05, y - s * 0.08, x - s * 0.01, y - s * 0.115, x - s * 0.01, y - s * 0.08, x + s * 0.035, y - s * 0.115, x + s * 0.035, y], "#8896A3", 1.1); for i in (span(3)) { a.flat([x - s * (0.078 - 0.038 * i.toDouble()), y - s * 0.055, x - s * (0.056 - 0.038 * i.toDouble()), y - s * 0.055, x - s * (0.056 - 0.038 * i.toDouble()), y - s * 0.03, x - s * (0.078 - 0.038 * i.toDouble()), y - s * 0.03], "#FFE082", 0.7) } }
/// Geniş yaprak: orta damar ve yan damarlar; [rot] yönü. 
func leafArt(_ a: Art, _ x: Double, _ y: Double, _ l: Double, _ w: Double, _ rot: Double, _ c: String) { a.body(cat(put([0.0, 0.0, l * 0.18, -w * 0.62, l * 0.45, -w, l * 0.76, -w * 0.62, l, 0.0, l * 0.76, w * 0.62, l * 0.45, w, l * 0.18, w * 0.62], x, y, 1.0, rot), true, 5), c, w * 0.5, 4, 1.0); let v = mixC(c, "#FFFFFF", 0.55); a.cord(put([0.0, 0.0, l * 0.5, w * 0.05, l * 0.97, 0.0], x, y, 1.0, rot), w * 0.07, w * 0.02, v); for i in (span(5)) { let u = l * (0.16 + 0.15 * i.toDouble()); let h = w * (0.78 - 0.1 * abs(i.toDouble() - 1.6)); for s in ([-1.0, 1.0]) { a.line(put([u, 0.0, u + l * 0.07, s * h * 0.55, u + l * 0.13, s * h * 0.82], x, y, 1.0, rot), v, 0.7) } } }
/// Antikor: on iki küresel bölge (iki ağır, iki hafif zincir). 
func antibodyArt(_ a: Art, _ x: Double, _ y: Double, _ s: Double, _ rot: Double) {
    let hv = [-0.013, 0.105, 0.013, 0.105, -0.013, 0.067, 0.013, 0.067]; for i in (span(4)) { let z = put([hv[2 * i], hv[2 * i + 1]], x, y, s, rot); a.ball(z[0], z[1], 0.0165 * s, 0.021 * s, rot, "#5C7BD6") }
    for d in ([-1.0, 1.0]) { let h = put([d * 0.012, 0.045, d * 0.022, 0.024], x, y, s, rot); a.cord(h, 0.005 * s, 0.005 * s, "#3E57A8"); let q = [d * 0.035, 0.005, d * 0.066, -0.035, d * 0.058, 0.024, d * 0.09, -0.016]; for i in (span(4)) { let z = put([q[2 * i], q[2 * i + 1]], x, y, s, rot); a.ball(z[0], z[1], 0.0215 * s, 0.0165 * s, rot + d * -50, sel(i < 2, "#5C7BD6", "#4DB6A3")) }; let t = put([d * 0.079, -0.056, d * 0.101, -0.036], x, y, s, rot); a.cord(t, 0.0065 * s, 0.0065 * s, "#F6C445") }
}
