import Foundation

/// v64 K2 vektörel çizimin Düzenle › Vektör araçları (Android `V64VectorTools.kt` ile aynı formüller): fırça gibi
/// sürüklenen şekillendirme araçları, yolları birleştir, eğrilik çemberi, vektör kalemin sadeleştirmesi, içine alan kement.
enum V64VectorTools {
    enum Reshape: String, CaseIterable { case WIDTH, WARP, TWIRL, PUCKER, BLOAT, SCALLOP, CRYSTALLIZE, WRINKLE, SMOOTH, PATH_ERASER }

    static let WIDTH_MAX: Float = 2.5
    private static let WIDTH_EXP: Float = 0.7
    static let MAX_SEGMENT: Float = 6

    static func canReshape(_ s: Stroke, _ tool: Reshape? = nil) -> Bool {
        if s.hidden || !V56Arrange.canEffect(s) || s.text != nil || s.diagram != nil || s.formula != nil { return false }
        if s.brushType.isRaster { return false }
        switch tool {
        case .WIDTH?, .PATH_ERASER?: return s.shape == nil
        default: return s.shape?.graph == nil
        }
    }

    static func targets(_ strokes: [Stroke], _ selected: Set<String>, _ tool: Reshape, skip: Set<String> = []) -> Set<String> {
        Set(strokes.filter { (selected.isEmpty || selected.contains($0.id)) && !skip.contains($0.id) && canReshape($0, tool) }.map(\.id))
    }

    // MARK: Sıklaştırma

    private static func densifyRun(_ points: [StrokePoint], _ closed: Bool, _ maxSeg: Float) -> [StrokePoint] {
        if points.count < 2 { return points }
        var out: [StrokePoint] = []
        out.reserveCapacity(points.count * 2)
        let n = points.count
        let segs = closed ? n : n - 1
        for i in 0..<segs {
            let a = points[i], b = points[(i + 1) % n]
            let k = max(1, Int(ceil(hypot(b.x - a.x, b.y - a.y) / maxSeg)))
            for j in 0..<k {
                let f = Float(j) / Float(k)
                var p = a
                p.x = a.x + (b.x - a.x) * f; p.y = a.y + (b.y - a.y) * f; p.pressure = a.pressure + (b.pressure - a.pressure) * f
                out.append(p)
            }
        }
        if !closed { out.append(points[n - 1]) }
        return out
    }

    static func densify(_ s: Stroke, _ maxSeg: Float = MAX_SEGMENT) -> Stroke {
        if let shape = s.shape {
            guard !shape.subpaths.isEmpty, shape.subpaths.reduce(0, { $0 + $1.count }) == s.points.count else { return s }
            var at = 0
            var pts: [StrokePoint] = []
            var subs = shape.subpaths
            for i in subs.indices {
                let part = Array(s.points[at..<(at + subs[i].count)]); at += subs[i].count
                let d = densifyRun(part, subs[i].closed, maxSeg)
                pts += d
                subs[i].count = d.count
            }
            if pts.count == s.points.count { return s }
            var o = s; o.points = pts; o.shape?.subpaths = subs
            return o
        }
        let d = densifyRun(s.points, false, maxSeg)
        if d.count == s.points.count { return s }
        var o = s; o.points = d
        return o
    }

    static func prepare(_ strokes: [Stroke], _ ids: Set<String>, _ maxSeg: Float = MAX_SEGMENT) -> [Stroke] {
        strokes.map { ids.contains($0.id) ? densify($0, maxSeg) : $0 }
    }

    // MARK: Genişlik profili

    static func hasWidthProfile(_ s: Stroke) -> Bool { s.params?.pen?.pressure == 1 && s.params?.tip?.maxSize == WIDTH_MAX }

    static func widthAt(_ s: Stroke, _ i: Int) -> Float {
        let p = i >= 0 && i < s.points.count ? s.points[i].pressure : 1
        return hasWidthProfile(s) ? pow(p.coerceIn(0, 1), WIDTH_EXP) * WIDTH_MAX : 1
    }

    private static func pressureFor(_ width: Float) -> Float { pow(width.coerceIn(0.05, WIDTH_MAX) / WIDTH_MAX, 1 / WIDTH_EXP) }

    static func withWidthProfile(_ s: Stroke) -> Stroke {
        if hasWidthProfile(s) { return s }
        let p0 = pressureFor(1)
        var o = s
        o.points = s.points.map { var p = $0; p.pressure = p0; return p }
        var params = s.params ?? BrushParams()
        var tip = params.tip ?? TipParams()
        tip.minSize = 0; tip.maxSize = WIDTH_MAX
        var pen = params.pen ?? PenDynamics()
        pen.pressure = 1
        params.tip = tip; params.pen = pen
        o.params = params
        return o
    }

    // MARK: Fırça adımı

    /// Java `String.hashCode` (Android ile aynı tohum).
    static func javaHash(_ s: String) -> Int32 {
        var h: Int32 = 0
        for u in s.utf16 { h = h &* 31 &+ Int32(u) }
        return h
    }

    private static func hash(_ i: Int, _ seed: Int32) -> Float {
        var h = Int32(truncatingIfNeeded: i) &* 374761393 &+ seed &* 668265263
        h = (h ^ Int32(bitPattern: UInt32(bitPattern: h) >> 13)) &* 1274126177
        h = h ^ Int32(bitPattern: UInt32(bitPattern: h) >> 16)
        return Float(h & 0xFFFF) / 65535 * 2 - 1
    }

    private static func at(_ p: StrokePoint, _ x: Float, _ y: Float) -> StrokePoint { var o = p; o.x = x; o.y = y; return o }

    static func brush(_ strokes: [Stroke], _ ids: Set<String>, _ tool: Reshape, _ cx: Float, _ cy: Float, _ dx: Float, _ dy: Float,
                      radius: Float, strength: Float, invert: Bool = false, newId: () -> String = { UUID().uuidString }) -> [Stroke] {
        let r = max(1, radius)
        let k = strength.coerceIn(0, 1)
        if tool == .PATH_ERASER { return erase(strokes, ids, cx, cy, r, newId) }
        return strokes.map { s in
            guard ids.contains(s.id), let bb = TransformOps.pointsBounds([s]) else { return s }
            if cx + r < bb[0] || cx - r > bb[2] || cy + r < bb[1] || cy - r > bb[3] { return s }
            if tool == .WIDTH { return width(s, cx, cy, r, k, invert) }
            if tool == .SMOOTH { return smooth(s, cx, cy, r, k) }
            let seed = javaHash(s.id)
            var changed = false
            var pts = s.points
            for i in pts.indices {
                let p = pts[i]
                let ox = p.x - cx, oy = p.y - cy
                let d = hypot(ox, oy)
                if d >= r { continue }
                let f = (1 - d / r) * (1 - d / r) * k
                changed = true
                switch tool {
                case .WARP: pts[i] = at(p, p.x + dx * f, p.y + dy * f)
                case .TWIRL:
                    let a = (invert ? -0.3 : 0.3) * f
                    pts[i] = at(p, cx + ox * cos(a) - oy * sin(a), cy + ox * sin(a) + oy * cos(a))
                case .PUCKER: pts[i] = at(p, p.x - ox * 0.12 * f, p.y - oy * 0.12 * f)
                case .BLOAT: pts[i] = at(p, p.x + ox * 0.12 * f, p.y + oy * 0.12 * f)
                case .SCALLOP:
                    let w = 0.5 + 0.5 * sin(Float(i) * 0.9)
                    pts[i] = at(p, p.x - ox * 0.14 * f * w, p.y - oy * 0.14 * f * w)
                case .CRYSTALLIZE:
                    let w: Float = i % 3 == 0 ? 0.22 : -0.05
                    pts[i] = at(p, p.x + ox * w * f, p.y + oy * w * f)
                case .WRINKLE:
                    let a = r * 0.06 * f
                    pts[i] = at(p, p.x + hash(i, seed) * a, p.y + hash(i + 7919, seed) * a)
                default: break
                }
            }
            if !changed { return s }
            var o = s; o.points = pts
            return o
        }
    }

    private static func width(_ s: Stroke, _ cx: Float, _ cy: Float, _ r: Float, _ k: Float, _ thinner: Bool) -> Stroke {
        if !s.points.contains(where: { hypot($0.x - cx, $0.y - cy) < r }) { return s }
        var w = withWidthProfile(s)
        for i in w.points.indices {
            let d = hypot(w.points[i].x - cx, w.points[i].y - cy)
            if d >= r { continue }
            let f = (1 - d / r) * (1 - d / r) * k
            w.points[i].pressure = pressureFor(widthAt(w, i) * (1 + (thinner ? -0.08 : 0.08) * f))
        }
        return w
    }

    private static func smooth(_ s: Stroke, _ cx: Float, _ cy: Float, _ r: Float, _ k: Float) -> Stroke {
        var runs: [(Int, Int, Bool)] = []
        if let shape = s.shape, shape.subpaths.reduce(0, { $0 + $1.count }) == s.points.count {
            var at = 0
            for sp in shape.subpaths { runs.append((at, sp.count, sp.closed)); at += sp.count }
        } else { runs = [(0, s.points.count, false)] }
        let src = s.points
        var out = src
        var changed = false
        for (start, count, closed) in runs where count >= 3 {
            for j in 0..<count {
                if !closed && (j == 0 || j == count - 1) { continue }
                let p = src[start + j]
                let d = hypot(p.x - cx, p.y - cy)
                if d >= r { continue }
                let f = (1 - d / r) * (1 - d / r) * k * 0.6
                let a = src[start + (j - 1 + count) % count], b = src[start + (j + 1) % count]
                out[start + j] = at(p, p.x + ((a.x + b.x) / 2 - p.x) * f, p.y + ((a.y + b.y) / 2 - p.y) * f)
                changed = true
            }
        }
        if !changed { return s }
        var o = s; o.points = out
        return o
    }

    private static func erase(_ strokes: [Stroke], _ ids: Set<String>, _ cx: Float, _ cy: Float, _ r: Float, _ newId: () -> String) -> [Stroke] {
        var out: [Stroke] = []
        for s in strokes {
            if !ids.contains(s.id) || s.shape != nil || !s.points.contains(where: { hypot($0.x - cx, $0.y - cy) < r }) { out.append(s); continue }
            var parts: [[StrokePoint]] = []
            var cur: [StrokePoint] = []
            for p in s.points {
                if hypot(p.x - cx, p.y - cy) < r { if cur.count >= 2 { parts.append(cur) }; cur = [] } else { cur.append(p) }
            }
            if cur.count >= 2 { parts.append(cur) }
            for (i, pts) in parts.enumerated() { var o = s; o.id = i == 0 ? s.id : newId(); o.points = pts; out.append(o) }
        }
        return out
    }

    // MARK: Birleştir

    static func join(_ strokes: [Stroke], _ ids: Set<String>) -> [Stroke]? {
        let open = strokes.filter { ids.contains($0.id) && canReshape($0, .PATH_ERASER) && $0.points.count >= 2 }
        guard let first = open.first else { return nil }
        if open.count == 1 {
            if first.points.first == first.points.last { return nil }
            var closed = first; closed.points.append(first.points[0])
            return strokes.map { $0.id == first.id ? closed : $0 }
        }
        var rest = Array(open.dropFirst())
        var path = first.points
        while !rest.isEmpty {
            var best = 0, mode = 0
            var bestD = Float.greatestFiniteMagnitude
            for (i, o) in rest.enumerated() {
                let a = path[0], b = path[path.count - 1], c = o.points[0], d = o.points[o.points.count - 1]
                let ds = [hypot(b.x - c.x, b.y - c.y), hypot(b.x - d.x, b.y - d.y), hypot(a.x - d.x, a.y - d.y), hypot(a.x - c.x, a.y - c.y)]
                for (m, dist) in ds.enumerated() where dist < bestD { bestD = dist; best = i; mode = m }
            }
            let o = rest.remove(at: best).points
            switch mode {
            case 0: path = path + o
            case 1: path = path + o.reversed()
            case 2: path = o + path
            default: path = Array(o.reversed()) + path
            }
        }
        var clean: [StrokePoint] = []
        for (i, p) in path.enumerated() where i == 0 || hypot(p.x - path[i - 1].x, p.y - path[i - 1].y) > 0.01 { clean.append(p) }
        var keep = first; keep.points = clean
        let drop = Set(open.dropFirst().map(\.id))
        return strokes.filter { !drop.contains($0.id) }.map { $0.id == keep.id ? keep : $0 }
    }

    // MARK: Eğrilik çemberi

    static func circleThrough(_ ax: Float, _ ay: Float, _ bx: Float, _ by: Float, _ cx: Float, _ cy: Float) -> [Float]? {
        let d = 2 * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by))
        if abs(d) < 1e-3 { return nil }
        let a2 = ax * ax + ay * ay, b2 = bx * bx + by * by, c2 = cx * cx + cy * cy
        let ux = (a2 * (by - cy) + b2 * (cy - ay) + c2 * (ay - by)) / d
        let uy = (a2 * (cx - bx) + b2 * (ax - cx) + c2 * (bx - ax)) / d
        let r = hypot(ax - ux, ay - uy)
        return r.isFinite && r > 0.5 ? [ux, uy, r] : nil
    }

    // MARK: Vektör kalem

    static func simplify(_ points: [StrokePoint], _ tolerance: Float) -> [StrokePoint] {
        if points.count < 3 { return points }
        var keep = [Bool](repeating: false, count: points.count)
        keep[0] = true; keep[points.count - 1] = true
        var stack = [(0, points.count - 1)]
        while let (a, b) = stack.popLast() {
            if b - a < 2 { continue }
            let pa = points[a], pb = points[b]
            let lx = pb.x - pa.x, ly = pb.y - pa.y
            let len = max(1e-6, hypot(lx, ly))
            var far = -1
            var farD = tolerance
            for i in (a + 1)..<b {
                let p = points[i]
                let d = abs(lx * (pa.y - p.y) - (pa.x - p.x) * ly) / len
                if d > farD { farD = d; far = i }
            }
            if far >= 0 { keep[far] = true; stack.append((a, far)); stack.append((far, b)) }
        }
        return points.enumerated().filter { keep[$0.offset] }.map(\.element)
    }

    static func pencilPath(_ raw: [StrokePoint], _ tolerance: Float, passes: Int = 2) -> [StrokePoint] {
        if raw.count < 3 { return raw }
        var pts = raw
        for _ in 0..<passes {
            let src = pts
            for i in 1..<(src.count - 1) {
                let a = src[i - 1], p = src[i], b = src[i + 1]
                pts[i] = at(p, (a.x + 2 * p.x + b.x) / 4, (a.y + 2 * p.y + b.y) / 4)
            }
        }
        return densifyRun(simplify(pts, tolerance), false, MAX_SEGMENT * 1.5)
    }

    static func continueFrom(_ strokes: [Stroke], _ x: Float, _ y: Float, _ tolerance: Float, candidates: Set<String>? = nil) -> (String, Bool)? {
        var best: (String, Bool)?
        var bestD = tolerance
        for s in strokes {
            if let c = candidates, !c.contains(s.id) { continue }
            if !canReshape(s, .PATH_ERASER) || s.points.count < 2 { continue }
            let a = s.points[0], b = s.points[s.points.count - 1]
            let da = hypot(a.x - x, a.y - y), db = hypot(b.x - x, b.y - y)
            if db <= bestD { bestD = db; best = (s.id, true) }
            if da < bestD { bestD = da; best = (s.id, false) }
        }
        return best
    }

    // MARK: İçine alan kement

    static func inside(_ poly: [StrokePoint], _ x: Float, _ y: Float) -> Bool {
        if poly.count < 3 { return false }
        var inside = false
        var j = poly.count - 1
        for i in poly.indices {
            let a = poly[i], b = poly[j]
            if (a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x { inside.toggle() }
            j = i
        }
        return inside
    }

    static func encloses(_ poly: [StrokePoint], _ l: Float, _ t: Float, _ r: Float, _ b: Float) -> Bool {
        inside(poly, l, t) && inside(poly, r, t) && inside(poly, r, b) && inside(poly, l, b) && inside(poly, (l + r) / 2, (t + b) / 2)
    }

    static func closesPolygon(_ poly: [StrokePoint], _ x: Float, _ y: Float, _ tolerance: Float) -> Bool {
        poly.count >= 3 && hypot(poly[0].x - x, poly[0].y - y) <= tolerance
    }
}
