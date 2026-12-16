import Foundation

/// v64 K3 vektörel çizimin CorelDRAW tarzı vektör efektleri (Android `V64CorelFx.kt` ile aynı): karışım, kontur, bozma
/// (it-çek, fermuar, burgu; canlı), gölge, iç gölge, blok gölge, ekstrüzyon, eğim, mercek, saydamlık. Zarf, perspektif ve
/// PowerClip uygulamadaki zarf bozma, Dönüştür › Bozma ve kırpma maskesidir.
enum V64CorelFx {
    typealias P = V56Bool.P

    enum Kind: String, CaseIterable {
        case BLEND, CONTOUR, PUSH_PULL, ZIPPER, TWISTER, DROP_SHADOW, INNER_SHADOW, BLOCK_SHADOW, EXTRUDE, BEVEL, LENS, TRANSPARENCY
        case ENVELOPE, PERSPECTIVE, POWERCLIP
    }

    enum Lens: String, CaseIterable { case TINT, BRIGHTEN, INVERT, MAGNIFY, TRANSPARENT }
    enum Fade: String, CaseIterable { case UNIFORM, LINEAR, RADIAL }

    struct Params: Equatable {
        var steps = 8
        var distance: Float = 12
        var dx: Float = 14
        var dy: Float = 14
        var colorHex = "#000000"
        var opacity: Float = 0.45
        var feather: Float = 0
        var inward = false
        var light: Float = -45
        var amount: Float = 0.4
        var detail: Float = 8
        var lens: Lens = .TINT
        var magnify: Float = 2
        var fade: Fade = .LINEAR
        var angle: Float = 0
    }

    static let delegated: Set<Kind> = [.ENVELOPE, .PERSPECTIVE, .POWERCLIP]

    private static func usable(_ s: Stroke) -> Bool { (V56PathOps.operable(s) && s.brushType != .LASSO_FILL) || (s.brushType == .LASSO_FILL && s.points.count >= 3) }

    static func canApply(_ kind: Kind, _ sel: [Stroke]) -> Bool {
        let ops = sel.filter(usable)
        switch kind {
        case .BLEND: return ops.count == 2
        case .ENVELOPE, .POWERCLIP: return sel.count >= 2
        case .PERSPECTIVE: return !sel.isEmpty
        default: return !ops.isEmpty
        }
    }

    static func apply(_ strokes: [Stroke], _ ids: Set<String>, _ kind: Kind, _ p: Params, newId: () -> String) -> [Stroke]? {
        let sel = strokes.filter { ids.contains($0.id) && !$0.hidden && usable($0) }
        if sel.isEmpty || delegated.contains(kind) { return nil }
        var out: [Stroke]?
        switch kind {
        case .BLEND: out = sel.count == 2 ? blend(strokes, sel[0], sel[1], p, newId) : nil
        case .PUSH_PULL, .ZIPPER, .TWISTER: out = distort(strokes, sel, kind, p)
        case .LENS: out = lens(strokes, sel[sel.count - 1], p, newId)
        case .TRANSPARENCY: out = transparency(strokes, sel, p, newId)
        default:
            var cur = strokes
            var changed = false
            for s in sel {
                guard let src = cur.first(where: { $0.id == s.id }) else { continue }
                var below: [Stroke] = [], above: [Stroke] = []
                switch kind {
                case .CONTOUR: (below, above) = contour(src, p, newId)
                case .DROP_SHADOW: below = dropShadow(src, p, newId)
                case .INNER_SHADOW: above = innerShadow(src, p, newId)
                case .BLOCK_SHADOW: below = blockShadow(src, p, newId)
                case .EXTRUDE: below = extrude(src, p, newId)
                case .BEVEL: above = bevel(src, p, newId)
                default: break
                }
                if below.isEmpty && above.isEmpty { continue }
                cur = insert(cur, src, below, above, newId)
                changed = true
            }
            out = changed ? cur : nil
        }
        return out.map { list in list.enumerated().map { i, s in var o = s; o.order = i; return o } }
    }

    // MARK: Yardımcılar

    private static func insert(_ strokes: [Stroke], _ src: Stroke, _ below: [Stroke], _ above: [Stroke], _ newId: () -> String) -> [Stroke] {
        let gid = src.groupId ?? newId()
        var out: [Stroke] = []
        for s in strokes {
            if s.id == src.id {
                for b in below { var o = b; o.groupId = gid; o.layerId = src.layerId; out.append(o) }
                var me = s; if src.groupId == nil { me.groupId = gid }; out.append(me)
                for a in above { var o = a; o.groupId = gid; o.layerId = src.layerId; out.append(o) }
            } else { out.append(s) }
        }
        return out
    }

    private static func parse(_ hex: String) -> [Int] {
        let h = hex.hasPrefix("#") ? String(hex.dropFirst()) : hex
        let v = UInt64(h, radix: 16) ?? 0
        if h.count == 8 { return [Int((v >> 24) & 0xFF), Int((v >> 16) & 0xFF), Int((v >> 8) & 0xFF), Int(v & 0xFF)] }
        return [255, Int((v >> 16) & 0xFF), Int((v >> 8) & 0xFF), Int(v & 0xFF)]
    }

    static func mix(_ a: String, _ b: String, _ t: Float) -> String {
        let x = parse(a), y = parse(b)
        let c = (0..<4).map { i in min(255, max(0, Int((Float(x[i]) + Float(y[i] - x[i]) * t).rounded()))) }
        return c[0] == 255 ? String(format: "#%02X%02X%02X", c[1], c[2], c[3]) : String(format: "#%02X%02X%02X%02X", c[0], c[1], c[2], c[3])
    }

    private static func lerp(_ a: Float, _ b: Float, _ t: Float) -> Float { a + (b - a) * t }

    private static func styleOf(_ s: Stroke) -> ShapeStyle { s.shape?.style ?? ShapeStyle(strokeColorHex: s.colorHex, strokeWidth: 0, fillColorHex: s.colorHex) }

    private static func filled(_ rings: [[P]], _ like: Stroke, _ id: String, _ fill: String, _ opacity: Float? = nil) -> Stroke? {
        guard var o = V56PathOps.shapeOf(rings, like, id, fill) else { return nil }
        o.opacity = opacity ?? like.opacity; o.clip = nil; o.mask = nil; o.style2 = nil
        return o
    }

    private static func translate(_ rings: [[P]], _ dx: Double, _ dy: Double) -> [[P]] { rings.map { $0.map { P($0.x + dx, $0.y + dy) } } }

    private static func ringArea(_ rings: [[P]]) -> Double { rings.reduce(0) { $0 + V56Bool.area($1) } }

    private static func grow(_ r: [P], _ h: Double) -> [P] {
        let outward: Double = V56Bool.area(r) > 0 ? -1 : 1
        return V56PathOps.offsetLine(r, true, h * outward, .MITER)
    }

    static func resampleRing(_ r: [P], _ n: Int, closed: Bool = true) -> [P] {
        if r.count < 2 || n < 2 { return r }
        let src = closed ? r + [r[0]] : r
        var acc = [Double](repeating: 0, count: src.count)
        for i in 1..<src.count { acc[i] = acc[i - 1] + hypot(src[i].x - src[i - 1].x, src[i].y - src[i - 1].y) }
        let total = acc[acc.count - 1]
        if total <= 1e-9 { return Array(repeating: r[0], count: n) }
        let count = closed ? n : n - 1
        var out: [P] = []
        var j = 1
        for k in 0..<n {
            let d = total * Double(k) / Double(count)
            while j < src.count - 1 && acc[j] < d { j += 1 }
            let seg = max(acc[j] - acc[j - 1], 1e-12)
            let t = min(max((d - acc[j - 1]) / seg, 0), 1)
            out.append(P(src[j - 1].x + (src[j].x - src[j - 1].x) * t, src[j - 1].y + (src[j].y - src[j - 1].y) * t))
        }
        return out
    }

    private static func mainRing(_ s: Stroke) -> [P]? { V56PathOps.rings(s).max { abs(V56Bool.area($0)) < abs(V56Bool.area($1)) } }

    // MARK: Karışım

    private static func blend(_ strokes: [Stroke], _ a0: Stroke, _ b0: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke]? {
        let ia = strokes.firstIndex { $0.id == a0.id } ?? 0, ib = strokes.firstIndex { $0.id == b0.id } ?? 0
        let (a, b) = ia <= ib ? (a0, b0) : (b0, a0)
        let steps = min(max(p.steps, 1), 60)
        let openA = a.shape == nil && a.brushType != .LASSO_FILL, openB = b.shape == nil && b.brushType != .LASSO_FILL
        var mids: [Stroke] = []
        if openA && openB {
            let n = min(max(max(a.points.count, b.points.count), 16), 256)
            let pa = resampleRing(a.points.map(V56PathOps.pt), n, closed: false)
            var pb = resampleRing(b.points.map(V56PathOps.pt), n, closed: false)
            if hypot(pa[0].x - pb[n - 1].x, pa[0].y - pb[n - 1].y) < hypot(pa[0].x - pb[0].x, pa[0].y - pb[0].y) { pb = pb.reversed() }
            for k in 1...steps {
                let t = Float(k) / Float(steps + 1)
                var o = a
                o.id = newId()
                o.points = pa.indices.map { i in StrokePoint(lerp(Float(pa[i].x), Float(pb[i].x), t), lerp(Float(pa[i].y), Float(pb[i].y), t)) }
                o.colorHex = mix(a.colorHex, b.colorHex, t); o.sizePx = lerp(a.sizePx, b.sizePx, t); o.opacity = lerp(a.opacity, b.opacity, t)
                o.style2 = nil; o.mask = nil; o.clip = nil; o.cloneOf = nil
                mids.append(o)
            }
        } else {
            guard let ra = mainRing(a), var rb = mainRing(b) else { return nil }
            let n = 96
            let sa = resampleRing(ra, n)
            if (V56Bool.area(ra) > 0) != (V56Bool.area(rb) > 0) { rb = rb.reversed() }
            let sb0 = resampleRing(rb, n)
            var best = 0
            var bestD = Double.greatestFiniteMagnitude
            for o in stride(from: 0, to: n, by: 2) {
                var d = 0.0
                for i in stride(from: 0, to: n, by: 4) { let q = sb0[(i + o) % n]; d += hypot(sa[i].x - q.x, sa[i].y - q.y) }
                if d < bestD { bestD = d; best = o }
            }
            let sb = (0..<n).map { sb0[($0 + best) % n] }
            let stA = styleOf(a), stB = styleOf(b)
            let fillA = V56PathOps.fillOf(a), fillB = V56PathOps.fillOf(b)
            for k in 1...steps {
                let t = Float(k) / Float(steps + 1)
                let td = Double(t)
                let ring = sa.indices.map { i in P(sa[i].x + (sb[i].x - sa[i].x) * td, sa[i].y + (sb[i].y - sa[i].y) * td) }
                let style = ShapeStyle(strokeColorHex: mix(stA.strokeColorHex, stB.strokeColorHex, t), strokeWidth: lerp(stA.strokeWidth, stB.strokeWidth, t),
                                       fillColorHex: mix(stA.fillColorHex ?? fillA, stB.fillColorHex ?? fillB, t), fillOpacity: lerp(stA.fillOpacity, stB.fillOpacity, t))
                if var o = V56PathOps.shapeOf([ring], a, newId(), style.fillColorHex!, style) {
                    o.opacity = lerp(a.opacity, b.opacity, t); o.clip = nil; o.mask = nil; o.style2 = nil
                    mids.append(o)
                }
            }
        }
        if mids.isEmpty { return nil }
        let gid = a.groupId ?? b.groupId ?? newId()
        var out: [Stroke] = []
        for s in strokes {
            if s.id == a.id {
                var me = s; me.groupId = gid; out.append(me)
                for m in mids { var o = m; o.groupId = gid; o.layerId = a.layerId; out.append(o) }
            } else if s.id == b.id { var me = s; me.groupId = gid; out.append(me) } else { out.append(s) }
        }
        return out
    }

    // MARK: Kontur

    private static func contour(_ s: Stroke, _ p: Params, _ newId: () -> String) -> ([Stroke], [Stroke]) {
        let rings = V56PathOps.rings(s).filter { $0.count >= 3 }
        if rings.isEmpty { return ([], []) }
        let fill = V56PathOps.fillOf(s)
        let steps = min(max(p.steps, 1), 40)
        var made: [Stroke] = []
        let baseArea = abs(ringArea(rings))
        for k in 1...steps {
            let h = Double(p.distance) * Double(k) * (p.inward ? -1 : 1)
            let rs = rings.map { grow($0, h) }
            let area = abs(ringArea(rs))
            if p.inward && (area < 4 || area >= baseArea || rs.contains { V56Bool.area($0) * V56Bool.area(rings[0]) < 0 }) { break }
            let t = Float(k) / Float(steps)
            if let o = filled(rs, s, newId(), mix(fill, p.colorHex, t)) { made.append(o) }
        }
        return p.inward ? ([], made) : (made.reversed(), [])
    }

    // MARK: Gölgeler

    private static func dropShadow(_ s: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke] {
        let rings = translate(V56PathOps.rings(s), Double(p.dx), Double(p.dy))
        if rings.isEmpty { return [] }
        let a = min(max(p.opacity, 0.02), 1)
        if p.feather <= 0.5 { return [filled(rings, s, newId(), p.colorHex, a)].compactMap { $0 } }
        let layers = 5
        return (0..<layers).reversed().compactMap { j in
            let h = Double(p.feather) * (Double(j) / Double(layers - 1) - 0.5)
            return filled(rings.map { grow($0, h) }, s, newId(), p.colorHex, a / Float(layers) * 1.6)
        }
    }

    private static func innerShadow(_ s: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke] {
        let rings = V56PathOps.rings(s)
        if rings.isEmpty { return [] }
        let region = V56Bool.op(rings, translate(rings, Double(p.dx), Double(p.dy)), .SUBTRACT)
        return [filled(region, s, newId(), p.colorHex, min(max(p.opacity, 0.02), 1))].compactMap { $0 }
    }

    private static func sideQuads(_ rings: [[P]], _ dx: Double, _ dy: Double) -> [([P], (Double, Double))] {
        var out: [([P], (Double, Double))] = []
        for r0 in rings {
            let r = r0.count > 160 ? resampleRing(r0, 160) : r0
            let ccw = V56Bool.area(r) > 0
            for i in r.indices {
                let a = r[i], b = r[(i + 1) % r.count]
                let ex = b.x - a.x, ey = b.y - a.y
                let len = hypot(ex, ey)
                if len < 1e-6 { continue }
                let nx = ccw ? ey / len : -ey / len, ny = ccw ? -ex / len : ex / len
                var q = [a, b, P(b.x + dx, b.y + dy), P(a.x + dx, a.y + dy)]
                if V56Bool.area(q) < 0 { q.reverse() }
                out.append((q, (nx, ny)))
            }
        }
        return out
    }

    private static func blockShadow(_ s: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke] {
        let rings = V56PathOps.rings(s).filter { $0.count >= 3 }
        if rings.isEmpty { return [] }
        let dx = Double(p.dx), dy = Double(p.dy)
        let parts = translate(rings, dx, dy).map { V56Bool.area($0) < 0 ? $0.reversed() : $0 } + sideQuads(rings, dx, dy).map(\.0)
        return [filled(parts, s, newId(), p.colorHex, min(max(p.opacity, 0.05), 1))].compactMap { $0 }
    }

    private static func extrude(_ s: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke] {
        let rings = V56PathOps.rings(s).filter { $0.count >= 3 }
        if rings.isEmpty { return [] }
        let dx = Double(p.dx), dy = Double(p.dy)
        let base = V56PathOps.fillOf(s)
        let dark = mix(base, "#000000", 0.55)
        let la = Double(p.light) / 180 * Double.pi
        let lx = cos(la), ly = sin(la)
        var out: [Stroke] = []
        if let back = filled(translate(rings, dx, dy), s, newId(), dark) { out.append(back) }
        var buckets: [Int: [[P]]] = [:]
        for (q, n) in sideQuads(rings, dx, dy) {
            if n.0 * dx + n.1 * dy <= 0 { continue }
            let lit = min(max((n.0 * lx + n.1 * ly + 1) / 2, 0), 1)
            buckets[Int((lit * 5).rounded()), default: []].append(q)
        }
        for k in buckets.keys.sorted() {
            if let o = filled(buckets[k]!, s, newId(), mix(dark, mix(base, "#FFFFFF", 0.25), Float(k) / 5)) { out.append(o) }
        }
        return out
    }

    private static func insetSame(_ r: [P], _ h: Double) -> [P] {
        let n = r.count
        let inward: Double = V56Bool.area(r) > 0 ? 1 : -1
        func nrm(_ x: Double, _ y: Double) -> (Double, Double) { let l = max(hypot(x, y), 1e-9); return (x / l, y / l) }
        return (0..<n).map { i in
            let a = r[(i - 1 + n) % n], p = r[i], b = r[(i + 1) % n]
            let (e1x, e1y) = nrm(p.x - a.x, p.y - a.y), (e2x, e2y) = nrm(b.x - p.x, b.y - p.y)
            let (mx, my) = nrm(-(e1y + e2y), e1x + e2x)
            let cosHalf = max(abs(mx * -e2y + my * e2x), 0.25)
            return P(p.x + mx * h * inward / cosHalf, p.y + my * h * inward / cosHalf)
        }
    }

    private static func bevel(_ s: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke] {
        let rings = V56PathOps.rings(s).filter { $0.count >= 3 }
        if rings.isEmpty { return [] }
        let w = max(Double(p.distance), 1)
        let la = Double(p.light) / 180 * Double.pi
        let lx = cos(la), ly = sin(la)
        var light: [Int: [[P]]] = [:], shade: [Int: [[P]]] = [:]
        for r0 in rings {
            let r = r0.count > 160 ? resampleRing(r0, 160) : r0
            let inner = insetSame(r, w)
            let ccw = V56Bool.area(r) > 0
            for i in r.indices {
                let j = (i + 1) % r.count
                let ex = r[j].x - r[i].x, ey = r[j].y - r[i].y
                let len = hypot(ex, ey)
                if len <= 1e-6 { continue }
                let nx = ccw ? ey / len : -ey / len, ny = ccw ? -ex / len : ex / len
                let d = -(nx * lx + ny * ly)
                var q = [r[i], r[j], inner[j], inner[i]]
                if V56Bool.area(q) < 0 { q.reverse() }
                let k = min(max(Int((abs(d) * 3).rounded()), 0), 3)
                if k == 0 { continue }
                if d > 0 { light[k, default: []].append(q) } else { shade[k, default: []].append(q) }
            }
        }
        var out: [Stroke] = []
        for k in light.keys.sorted() { if let o = filled(light[k]!, s, newId(), "#FFFFFF", 0.18 * Float(k)) { out.append(o) } }
        for k in shade.keys.sorted() { if let o = filled(shade[k]!, s, newId(), "#000000", 0.16 * Float(k)) { out.append(o) } }
        return out
    }

    // MARK: Bozma (canlı)

    private static func distort(_ strokes: [Stroke], _ sel: [Stroke], _ kind: Kind, _ p: Params) -> [Stroke]? {
        let ids = Set(sel.filter(V56PathOps.effectable).map(\.id))
        if ids.isEmpty { return nil }
        let amt = min(max(p.amount, -1), 1)
        let e: VectorEffect
        switch kind {
        case .PUSH_PULL: e = VectorEffect(.PUSH_PULL, amount: amt, detail: p.detail)
        case .TWISTER: e = VectorEffect(.TWISTER, amount: amt)
        default: e = VectorEffect(.ZIGZAG, size: abs(p.amount) * 20 + 2, detail: p.detail)
        }
        return strokes.map { ids.contains($0.id) ? V56PathOps.withEffects($0, ($0.style2?.effects ?? []) + [e]) : $0 }
    }

    // MARK: Mercek

    private static func lens(_ strokes: [Stroke], _ lensStroke: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke]? {
        let st = lensStroke.style2 ?? VectorStyle()
        func withFill(_ hex: String, _ blend: LayerBlend, _ opacity: Float) -> Stroke {
            var base = lensStroke.shape != nil ? lensStroke : (filled(V56PathOps.rings(lensStroke), lensStroke, lensStroke.id, hex) ?? lensStroke)
            base.shape?.style.fillColorHex = hex
            base.shape?.style.fillOpacity = opacity
            var s2 = st; s2.blend = blend
            base.style2 = s2
            return base
        }
        let changed: Stroke
        switch p.lens {
        case .TINT: changed = withFill(p.colorHex, .MULTIPLY, 1)
        case .BRIGHTEN: changed = withFill(p.colorHex == "#000000" ? "#FFFFFF" : p.colorHex, .SCREEN, min(max(p.opacity, 0.05), 1))
        case .INVERT: changed = withFill("#FFFFFF", .DIFFERENCE, 1)
        case .TRANSPARENT: changed = withFill(styleOf(lensStroke).fillColorHex ?? V56PathOps.fillOf(lensStroke), .NORMAL, min(max(p.opacity, 0.05), 1))
        case .MAGNIFY: return magnify(strokes, lensStroke, p, newId)
        }
        return strokes.map { $0.id == changed.id ? changed : $0 }
    }

    private static func magnify(_ strokes: [Stroke], _ lensStroke: Stroke, _ p: Params, _ newId: () -> String) -> [Stroke]? {
        guard let ring = mainRing(lensStroke), let idx = strokes.firstIndex(where: { $0.id == lensStroke.id }) else { return nil }
        let l = Float(ring.map(\.x).min()!), r = Float(ring.map(\.x).max()!), t = Float(ring.map(\.y).min()!), b = Float(ring.map(\.y).max()!)
        let cx = (l + r) / 2, cy = (t + b) / 2
        let k = min(max(p.magnify, 1.1), 8)
        let clip = ClipMask(points: ring.map(V56PathOps.sp))
        let below = strokes[..<idx].filter { s in
            guard !s.hidden, s.layerId == lensStroke.layerId, let bb = V56Vector.pointBounds([s]) else { return false }
            return bb[2] >= l && bb[0] <= r && bb[3] >= t && bb[1] <= b
        }
        if below.isEmpty { return nil }
        let m = CloneLink(source: "", a: k, b: 0, c: 0, d: k, tx: cx - cx * k, ty: cy - cy * k)
        let copies = below.map { s -> Stroke in
            var o = V56Vector.apply(s, m)
            o.id = newId(); o.mask = clip; o.clip = nil; o.cloneOf = nil; o.groupId = nil; o.sizePx = s.sizePx * k
            return o
        }
        let gid = lensStroke.groupId ?? newId()
        var out: [Stroke] = []
        for s in strokes {
            if s.id == lensStroke.id {
                var me = s; me.groupId = gid; out.append(me)
                for c in copies { var o = c; o.groupId = gid; o.layerId = lensStroke.layerId; out.append(o) }
            } else { out.append(s) }
        }
        return out
    }

    // MARK: Saydamlık

    private static func transparency(_ strokes: [Stroke], _ sel: [Stroke], _ p: Params, _ newId: () -> String) -> [Stroke]? {
        let a = min(max(p.opacity, 0), 1)
        if p.fade == .UNIFORM {
            let ids = Set(sel.map(\.id))
            return strokes.map { s in guard ids.contains(s.id) else { return s }; var o = s; o.opacity = min(max(1 - a, 0.02), 1); return o }
        }
        var cur = strokes
        var changed = false
        for s in sel {
            guard let bb = V56Vector.pointBounds([s]), let i = cur.firstIndex(where: { $0.id == s.id }) else { continue }
            let pad: Float = 2
            let rect = [StrokePoint(bb[0] - pad, bb[1] - pad), StrokePoint(bb[2] + pad, bb[1] - pad), StrokePoint(bb[2] + pad, bb[3] + pad), StrokePoint(bb[0] - pad, bb[3] + pad)]
            let end = mix("#FFFFFF", "#000000", a)
            let style = ShapeStyle(strokeColorHex: "#FFFFFF", strokeWidth: 0, fillColorHex: "#FFFFFF",
                                   fillGradient: GradientSpec(colors: ["#FFFFFF", end], angle: p.angle, radial: p.fade == .RADIAL))
            let mask = Stroke(id: newId(), points: rect, colorHex: "#FFFFFF", brushType: .SHAPE, sizePx: 0, opacity: 1, order: 0,
                              shape: ShapeSpec(kind: "RECTANGLE", subpaths: [SubPath(count: 4, closed: true)], style: style), layerId: s.layerId)
            var withMask = cur
            withMask.insert(mask, at: i + 1)
            cur = V56Vector.makeOpacityMask(withMask, [s.id, mask.id])
            changed = true
        }
        return changed ? cur : nil
    }
}
