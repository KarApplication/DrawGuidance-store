import Foundation

/// v59 C5 modelin boya katmanı (Kotlin `PaintLayer3` ile aynı): renk dokusu (ARGB; saydam yer boyanmamış), pürüzlülük ve
/// metalik dokuları (R kanalı değer, alfa kapsama).
struct PaintLayer3: Hashable {
    var id: String
    var name: String
    var visible = true
    var opacity: Float = 1
    var color: String? = nil
    var rough: String? = nil
    var metal: String? = nil
}

/// v59 C5 boya katmanları ve modele boyamanın yardımcıları (Kotlin `PaintLayers3` ile aynı sonuç).
enum PaintLayers3 {
    static let CHANNEL_COLOR = 0
    static let CHANNEL_ROUGH = 1
    static let CHANNEL_METAL = 2
    static let COMP = "comp:"

    private static let lock = NSLock()
    private static var cache: [String: Texture] = [:]
    private static var order: [String] = []

    static func cached(_ id: String) -> Texture? {
        guard id.hasPrefix(COMP) else { return nil }
        lock.lock(); defer { lock.unlock() }
        return cache[id]
    }

    private static func put(_ id: String, _ t: Texture) {
        cache[id] = t
        order.removeAll { $0 == id }
        order.append(id)
        while order.count > 48 { cache[order.removeFirst()] = nil }
    }

    static func needsFlatten(_ model: Model3D) -> Bool { model.parts.contains { p in p.paintLayers.contains { $0.visible } } }

    static func flattenModel(_ model: Model3D, _ textures: (String) -> Texture?) -> Model3D {
        if !needsFlatten(model) { return model }
        var m = model
        m.parts = model.parts.map { flatten($0, textures) }
        return m
    }

    static func gray(_ v: Float) -> UInt32 { let g = UInt32(Int(min(max(v, 0), 1) * 255 + 0.5)); return 0xFF00_0000 | g << 16 | g << 8 | g }

    static func resample(_ t: Texture, _ w: Int, _ h: Int) -> [UInt32] {
        if t.w == w && t.h == h { return t.px }
        return (0..<(w * h)).map { i in t.px[((i / w) * t.h / h) * t.w + (i % w) * t.w / w] }
    }

    private static func over(_ dst: inout [UInt32], _ src: [UInt32], _ opacity: Float) {
        for i in dst.indices {
            let s = src[i]
            let a = Float(s >> 24) / 255 * opacity
            if a <= 0 { continue }
            let d = dst[i]
            func ch(_ sh: UInt32) -> UInt32 {
                let dv = Float((d >> sh) & 0xFF), sv = Float((s >> sh) & 0xFF)
                return UInt32(min(max(Int(dv + (sv - dv) * a + 0.5), 0), 255))
            }
            dst[i] = 0xFF00_0000 | ch(16) << 16 | ch(8) << 8 | ch(0)
        }
    }

    private static func overGray(_ dst: inout [UInt32], _ src: [UInt32], _ opacity: Float) {
        for i in dst.indices {
            let s = src[i]
            let a = Float(s >> 24) / 255 * opacity
            if a <= 0 { continue }
            let d = Float((dst[i] >> 16) & 0xFF)
            let v = UInt32(min(max(Int(d + (Float((s >> 16) & 0xFF) - d) * a + 0.5), 0), 255))
            dst[i] = 0xFF00_0000 | v << 16 | v << 8 | v
        }
    }

    /// Kotlin `String.hashCode` (UTF-16) ile aynı.
    private static func javaHash(_ s: String) -> Int32 {
        var h: Int32 = 0
        for u in s.utf16 { h = h &* 31 &+ Int32(u) }
        return h
    }

    private static func javaFloat(_ v: Float) -> String { javaFloatString(v) }

    /// Parçanın boya katmanlarını malzemeye indirir (renk, pürüzlülük, metalik); sonuç önbellekte.
    static func flatten(_ part: Part, _ textures: (String) -> Texture?) -> Part {
        let layers = part.paintLayers.filter { $0.visible && $0.opacity > 0 }
        if layers.isEmpty { var p = part; p.paintLayers = []; return p }
        let mat = part.material
        let base = mat.texture.flatMap { textures($0) }
        // (lazy kapanışları kaçan sayılıyordu: textures kaçmayan parametre) — ilk bulunan doku döngüyle
        var first: Texture? = nil
        search: for l in layers {
            for id in [l.color, l.rough, l.metal].compactMap({ $0 }) { if let t = textures(id) { first = t; break search } }
        }
        let w = base?.w ?? first?.w ?? UvPaint.DEFAULT_SIZE
        let h = base?.h ?? first?.h ?? UvPaint.DEFAULT_SIZE
        var sig = "\(mat.texture ?? "null")|\(mat.color)|\(mat.roughnessMap ?? "null")|\(mat.metallicMap ?? "null")|\(javaFloat(mat.shine))|\(mat.kind)|\(w)x\(h)"
        for l in layers { sig += "|\(l.color ?? "null"),\(l.rough ?? "null"),\(l.metal ?? "null"),\(javaFloat(l.opacity))" }
        let key = String(UInt32(bitPattern: javaHash(sig)), radix: 16) + String(sig.utf16.count, radix: 16)
        let cId = "\(COMP)c.\(key)", rId = "\(COMP)r.\(key)", mId = "\(COMP)m.\(key)"
        let anyRough = layers.contains { $0.rough != nil }, anyMetal = layers.contains { $0.metal != nil }
        lock.lock()
        if cache[cId] == nil {
            var c = base.map { resample($0, w, h) } ?? [UInt32](repeating: UInt32(bitPattern: mat.color) | 0xFF00_0000, count: w * h)
            for l in layers { if let t = l.color.flatMap({ textures($0) }) { over(&c, resample(t, w, h), l.opacity) } }
            put(cId, Texture(w, h, c))
            if anyRough {
                var r = mat.roughnessMap.flatMap { textures($0) }.map { resample($0, w, h) } ?? [UInt32](repeating: gray(1 - mat.shine), count: w * h)
                for l in layers { if let t = l.rough.flatMap({ textures($0) }) { overGray(&r, resample(t, w, h), l.opacity) } }
                put(rId, Texture(w, h, r))
            }
            if anyMetal {
                var m = mat.metallicMap.flatMap { textures($0) }.map { resample($0, w, h) } ?? [UInt32](repeating: gray(mat.kind == .METAL ? 1 : 0), count: w * h)
                for l in layers { if let t = l.metal.flatMap({ textures($0) }) { overGray(&m, resample(t, w, h), l.opacity) } }
                put(mId, Texture(w, h, m))
            }
        }
        lock.unlock()
        var p = part
        p.paintLayers = []
        p.material.texture = cId
        p.material.textureScale = 1
        if anyRough { p.material.roughnessMap = rId }
        if anyMetal { p.material.metallicMap = mId }
        return p
    }

    /// Kanal damgası: katman dokusu saydam başlar, damga alfayı artırır (kapsama). `clip` verilirse yalnız oraya.
    static func stampLayer(_ px: inout [UInt32], _ w: Int, _ h: Int, _ u: Float, _ v: Float, _ radius: Float, _ color: UInt32, _ opacity: Float,
                           hardness: Float = 0.6, clip: [Bool]? = nil) {
        let cx = u * Float(w), cy = v * Float(h)
        let r = max(radius, 0.5)
        let x0 = max(0, Int((cx - r).rounded(.down))), x1 = min(w - 1, Int((cx + r).rounded(.down)))
        let y0 = max(0, Int((cy - r).rounded(.down))), y1 = min(h - 1, Int((cy + r).rounded(.down)))
        if x0 > x1 || y0 > y1 { return }
        let inner = r * min(max(hardness, 0), 0.99)
        for y in y0...y1 { for x in x0...x1 {
            let i = y * w + x
            if let clip, !clip[i] { continue }
            let dx = Float(x) + 0.5 - cx, dy = Float(y) + 0.5 - cy
            let d = (dx * dx + dy * dy).squareRoot()
            if d > r { continue }
            let k: Float = d <= inner ? 1 : 1 - (d - inner) / (r - inner)
            let a = min(max(k * opacity, 0), 1)
            if a <= 0 { continue }
            let dst = px[i]
            let da = Float(dst >> 24) / 255
            let oa = a + da * (1 - a)
            func ch(_ sh: UInt32) -> UInt32 {
                if oa <= 1e-6 { return 0 }
                let v = (Float((color >> sh) & 0xFF) * a + Float((dst >> sh) & 0xFF) * da * (1 - a)) / oa + 0.5
                return UInt32(min(max(Int(v), 0), 255))
            }
            px[i] = UInt32(min(max(Int(oa * 255 + 0.5), 0), 255)) << 24 | ch(16) << 16 | ch(8) << 8 | ch(0)
        } }
    }

    // MARK: dikişte kesintisiz boyama

    static func faceMask(_ mesh: Mesh, _ face: Int, _ w: Int, _ h: Int) -> [Bool] {
        var out = [Bool](repeating: false, count: w * h)
        guard let uvs = mesh.uvs, face < uvs.count else { return out }
        let tris = mesh.triangles[face]
        var k = 0
        while k + 2 < tris.count { fillUvTri(&out, w, h, uvs[face], tris[k], tris[k + 1], tris[k + 2], 1.5); k += 3 }
        return out
    }

    static func coverage(_ mesh: Mesh, _ w: Int, _ h: Int) -> [Bool] {
        var out = [Bool](repeating: false, count: w * h)
        guard let uvs = mesh.uvs else { return out }
        let all = mesh.triangles
        for f in 0..<min(mesh.faces.count, uvs.count) {
            let tris = all[f]
            var k = 0
            while k + 2 < tris.count { fillUvTri(&out, w, h, uvs[f], tris[k], tris[k + 1], tris[k + 2], 0); k += 3 }
        }
        return out
    }

    private static func fillUvTri(_ out: inout [Bool], _ w: Int, _ h: Int, _ uv: [Float], _ a: Int, _ b: Int, _ c: Int, _ grow: Float) {
        let x0 = uv[2 * a] * Float(w), y0 = uv[2 * a + 1] * Float(h)
        let x1 = uv[2 * b] * Float(w), y1 = uv[2 * b + 1] * Float(h)
        let x2 = uv[2 * c] * Float(w), y2 = uv[2 * c + 1] * Float(h)
        let area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if abs(area) < 1e-9 { return }
        let sign: Float = area < 0 ? -1 : 1
        let minX = max(0, Int((min(x0, min(x1, x2)) - grow).rounded(.down))), maxX = min(w - 1, Int((max(x0, max(x1, x2)) + grow).rounded(.down)))
        let minY = max(0, Int((min(y0, min(y1, y2)) - grow).rounded(.down))), maxY = min(h - 1, Int((max(y0, max(y1, y2)) + grow).rounded(.down)))
        if minX > maxX || minY > maxY { return }
        func edge(_ ax: Float, _ ay: Float, _ bx: Float, _ by: Float, _ px: Float, _ py: Float) -> Float {
            let len = max(((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).squareRoot(), 1e-6)
            return ((bx - ax) * (py - ay) - (by - ay) * (px - ax)) * sign / len
        }
        for y in minY...maxY { for x in minX...maxX {
            let px = Float(x) + 0.5, py = Float(y) + 0.5
            if edge(x0, y0, x1, y1, px, py) >= -grow && edge(x1, y1, x2, y2, px, py) >= -grow && edge(x2, y2, x0, y0, px, py) >= -grow {
                out[y * w + x] = true
            }
        } }
    }

    /// Kenar taşırma: kapsanmayan dokular `n` adımda komşu kapsanan dokuların ortalamasıyla doldurulur.
    static func dilate(_ px: inout [UInt32], _ w: Int, _ h: Int, _ covered: [Bool], _ n: Int = 3) {
        var cov = covered
        for _ in 0..<n {
            var add: [(Int, UInt32)] = []
            for y in 0..<h { for x in 0..<w {
                let i = y * w + x
                if cov[i] { continue }
                var r = 0, g = 0, b = 0, a = 0, c = 0
                for dy in -1...1 { for dx in -1...1 {
                    if dx == 0 && dy == 0 { continue }
                    let xx = x + dx, yy = y + dy
                    if xx < 0 || yy < 0 || xx >= w || yy >= h { continue }
                    let j = yy * w + xx
                    if !cov[j] { continue }
                    let v = px[j]
                    a += Int(v >> 24); r += Int((v >> 16) & 0xFF); g += Int((v >> 8) & 0xFF); b += Int(v & 0xFF); c += 1
                } }
                if c > 0 { add.append((i, UInt32(a / c) << 24 | UInt32(r / c) << 16 | UInt32(g / c) << 8 | UInt32(b / c))) }
            } }
            if add.isEmpty { return }
            for (i, v) in add { px[i] = v; cov[i] = true }
        }
    }

    /// 3B yarıçapta boyama: `p` çevresinde `worldRadius` içindeki her yüze kendi doku koordinatıyla damga (adayla kırpılır).
    @discardableResult
    static func stampWorld(_ part: Part, _ px: inout [UInt32], _ w: Int, _ h: Int, _ p: V3, _ worldRadius: Float, _ color: UInt32,
                           _ opacity: Float, _ hardness: Float, _ masks: inout [Int: [Bool]]) -> Int {
        let mesh = part.mesh
        if mesh.uvs == nil { return 0 }
        let t = Transform3.of(part)
        let world = (0..<mesh.vertexCount).map { t.apply(mesh.vertex($0)) }
        var n = 0
        for f in 0..<mesh.faces.count {
            let face = mesh.faces[f]
            if face.count < 3 { continue }
            let a = world[face[0]], b = world[face[1]], c = world[face[2]]
            let cr = (b - a).cross(c - a)
            if cr.length < 1e-12 { continue }
            let nrm = cr.normalized()
            let dist = (p - a).dot(nrm)
            if abs(dist) > worldRadius { continue }
            let q = p - nrm * dist
            var near = Float.greatestFiniteMagnitude
            for k in face.indices { near = min(near, segDist(q, world[face[k]], world[face[(k + 1) % face.count]])) }
            if !pointInFace(world, face, q, nrm) && near > worldRadius { continue }
            guard let uv = uvOnPlane(mesh, f, q, { world[$0] }) else { continue }
            let k = UvPaint.texelsPerUnit(part, f, w, h)
            let rr = max(0, worldRadius * worldRadius - dist * dist).squareRoot() * k
            if rr < 0.3 { continue }
            if masks[f] == nil { masks[f] = faceMask(mesh, f, w, h) }
            stampLayer(&px, w, h, uv.0, uv.1, rr, color, opacity, hardness: hardness, clip: masks[f])
            n += 1
        }
        return n
    }

    private static func segDist(_ p: V3, _ a: V3, _ b: V3) -> Float {
        let ab = b - a
        let t = min(max((p - a).dot(ab) / max(ab.dot(ab), 1e-12), 0), 1)
        return (p - (a + ab * t)).length
    }

    private static func pointInFace(_ world: [V3], _ face: [Int], _ q: V3, _ nrm: V3) -> Bool {
        for k in face.indices {
            let a = world[face[k]], b = world[face[(k + 1) % face.count]]
            if (b - a).cross(q - a).dot(nrm) < -1e-6 { return false }
        }
        return true
    }

    static func uvOnPlane(_ mesh: Mesh, _ f: Int, _ q: V3, _ vertex: (Int) -> V3) -> (Float, Float)? {
        guard let uvs = mesh.uvs, f < uvs.count else { return nil }
        let uv = uvs[f], face = mesh.faces[f], tris = mesh.triangles[f]
        var best = 0, k = 0
        while k + 2 < tris.count {
            let w = UvPaint.barycentric(q, vertex(face[tris[k]]), vertex(face[tris[k + 1]]), vertex(face[tris[k + 2]]))
            if w.0 >= -1e-4 && w.1 >= -1e-4 && w.2 >= -1e-4 { best = k; break }
            k += 3
        }
        let ia = tris[best], ib = tris[best + 1], ic = tris[best + 2]
        let w = UvPaint.barycentric(q, vertex(face[ia]), vertex(face[ib]), vertex(face[ic]))
        let u: Float = w.0 * uv[2 * ia] + w.1 * uv[2 * ib] + w.2 * uv[2 * ic]
        let v: Float = w.0 * uv[2 * ia + 1] + w.1 * uv[2 * ib + 1] + w.2 * uv[2 * ic + 1]
        return (u, v)
    }

    // MARK: fotoğraf yansıtma

    struct Placement: Equatable {
        var cx: Float = 0.5
        var cy: Float = 0.5
        var scale: Float = 0.6
        var rotation: Float = 0
        var skew: Float = 0
        var opacity: Float = 1
    }

    /// Fotoğrafı kameradan parçanın dokusuna yansıtır (yalnız çerçevede görünen yüzler). Boyanan doku sayısı.
    @discardableResult
    static func project(_ model: Model3D, _ view: View3, _ frame: Frame3, _ partIndex: Int, _ px: inout [UInt32], _ w: Int, _ h: Int,
                        _ photo: Texture, _ place: Placement) -> Int {
        let part = model.parts[partIndex]
        let mesh = part.mesh
        guard let uvs = mesh.uvs else { return 0 }
        let t = Transform3.of(part)
        let sw = Float(view.width), sh = Float(view.height)
        let pw = place.scale * sw, ph = pw * Float(photo.h) / Float(photo.w)
        let rad = Double(place.rotation) * .pi / 180
        let cs = Float(cos(rad)), sn = Float(sin(rad))
        var s = [Float](repeating: 0, count: 4)
        var out = [Float](repeating: 0, count: 3)
        var n = 0
        let all = mesh.triangles
        for f in 0..<min(mesh.faces.count, uvs.count) {
            let face = mesh.faces[f], uv = uvs[f], tris = all[f]
            var k = 0
            while k + 2 < tris.count {
                let ia = tris[k], ib = tris[k + 1], ic = tris[k + 2]
                k += 3
                let ax = uv[2 * ia] * Float(w), ay = uv[2 * ia + 1] * Float(h)
                let bx = uv[2 * ib] * Float(w), by = uv[2 * ib + 1] * Float(h)
                let cx = uv[2 * ic] * Float(w), cy = uv[2 * ic + 1] * Float(h)
                let area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
                if abs(area) < 1e-9 { continue }
                let pa = mesh.vertex(face[ia]), pb = mesh.vertex(face[ib]), pc = mesh.vertex(face[ic])
                let x0 = max(0, Int(min(ax, min(bx, cx)).rounded(.down))), x1 = min(w - 1, Int(max(ax, max(bx, cx)).rounded(.down)))
                let y0 = max(0, Int(min(ay, min(by, cy)).rounded(.down))), y1 = min(h - 1, Int(max(ay, max(by, cy)).rounded(.down)))
                if x0 > x1 || y0 > y1 { continue }
                for y in y0...y1 { for x in x0...x1 {
                    let fx = Float(x) + 0.5, fy = Float(y) + 0.5
                    let w0: Float = ((bx - fx) * (cy - fy) - (cx - fx) * (by - fy)) / area
                    let w1: Float = ((cx - fx) * (ay - fy) - (ax - fx) * (cy - fy)) / area
                    let w2: Float = 1 - w0 - w1
                    if w0 < -1e-4 || w1 < -1e-4 || w2 < -1e-4 { continue }
                    let lx: Float = pa.x * w0 + pb.x * w1 + pc.x * w2
                    let ly: Float = pa.y * w0 + pb.y * w1 + pc.y * w2
                    let lz: Float = pa.z * w0 + pb.z * w1 + pc.z * w2
                    t.apply(lx, ly, lz, &out, 0)
                    view.project(out[0], out[1], out[2], &s)
                    if s[3] <= 0 { continue }
                    if !frameShows(frame, view, s[0], s[1], Int32(partIndex + 1), Int32(f)) { continue }
                    let dx = s[0] - place.cx * sw, dy = s[1] - place.cy * sh
                    let rx = dx * cs + dy * sn, ry = -dx * sn + dy * cs
                    let ux = (rx - place.skew * ry) / pw + 0.5, uy = ry / ph + 0.5
                    if ux < 0 || uy < 0 || ux >= 1 || uy >= 1 { continue }
                    let c = photo.px[min(max(Int(uy * Float(photo.h)), 0), photo.h - 1) * photo.w + min(max(Int(ux * Float(photo.w)), 0), photo.w - 1)]
                    let a = Float(c >> 24) / 255 * place.opacity
                    if a <= 0 { continue }
                    let i = y * w + x
                    let d = px[i]
                    func ch(_ sh2: UInt32) -> UInt32 {
                        let dv = Float((d >> sh2) & 0xFF), sv = Float((c >> sh2) & 0xFF)
                        return UInt32(min(max(Int(dv + (sv - dv) * a + 0.5), 0), 255))
                    }
                    px[i] = max(d >> 24, UInt32(Int(a * 255))) << 24 | ch(16) << 16 | ch(8) << 8 | ch(0)
                    n += 1
                } }
            }
        }
        return n
    }

    private static func frameShows(_ frame: Frame3, _ view: View3, _ sx: Float, _ sy: Float, _ pid: Int32, _ fid: Int32) -> Bool {
        let kx = Float(frame.width) / Float(view.width), ky = Float(frame.height) / Float(view.height)
        let x = Int(sx * kx), y = Int(sy * ky)
        for dy in -1...1 { for dx in -1...1 {
            let xx = x + dx, yy = y + dy
            if xx < 0 || yy < 0 || xx >= frame.width || yy >= frame.height { continue }
            let i = yy * frame.width + xx
            if frame.part[i] == pid && frame.face[i] == fid { return true }
        } }
        return false
    }

    // MARK: doku ayarları

    struct Adjust: Equatable {
        var hue: Float = 0
        var saturation: Float = 0
        var lightness: Float = 0
        var shadows: [Float] = [0, 0, 0]
        var midtones: [Float] = [0, 0, 0]
        var highlights: [Float] = [0, 0, 0]
        var curveBlack: Float = 0
        var curveMid: Float = 0.5
        var curveWhite: Float = 1

        var isIdentity: Bool {
            hue == 0 && saturation == 0 && lightness == 0 && shadows.allSatisfy { $0 == 0 } && midtones.allSatisfy { $0 == 0 } &&
                highlights.allSatisfy { $0 == 0 } && curveBlack == 0 && curveMid == 0.5 && curveWhite == 1
        }
    }

    static func curveLut(_ a: Adjust) -> [Float] {
        let b = min(max(a.curveBlack, 0), 0.95), wh = min(max(a.curveWhite, b + 0.05), 1)
        let mid = min(max(a.curveMid, 0.05), 0.95)
        let gamma = log(0.5) / log(Double(mid))
        return (0..<256).map { i in Float(pow(Double(min(max((Float(i) / 255 - b) / (wh - b), 0), 1)), gamma)) }
    }

    static func adjust(_ src: Texture, _ a: Adjust) -> Texture {
        if a.isIdentity { return Texture(src.w, src.h, src.px) }
        let lut = curveLut(a)
        let out: [UInt32] = src.px.map { c in
            var r = Float((c >> 16) & 0xFF) / 255, g = Float((c >> 8) & 0xFF) / 255, b = Float(c & 0xFF) / 255
            if a.hue != 0 || a.saturation != 0 || a.lightness != 0 {
                let v0 = Dynamics3.rgbToHsv(Int32(bitPattern: c))
                let hh = ((v0.0 + a.hue / 360).truncatingRemainder(dividingBy: 1) + 1).truncatingRemainder(dividingBy: 1)
                let ss = min(max(v0.1 * (1 + a.saturation), 0), 1)
                let vv = min(max(v0.2 + a.lightness * (a.lightness > 0 ? 1 - v0.2 : v0.2), 0), 1)
                let rgb = UInt32(bitPattern: Dynamics3.hsvToRgb(hh, ss, vv, 0xFF))
                r = Float((rgb >> 16) & 0xFF) / 255; g = Float((rgb >> 8) & 0xFF) / 255; b = Float(rgb & 0xFF) / 255
            }
            let l: Float = 0.3 * r + 0.59 * g + 0.11 * b
            let ws = min(max(1 - l * 2, 0), 1), whh = min(max(l * 2 - 1, 0), 1)
            let wm: Float = 1 - ws - whh
            r += 0.25 * (a.shadows[0] * ws + a.midtones[0] * wm + a.highlights[0] * whh)
            g += 0.25 * (a.shadows[1] * ws + a.midtones[1] * wm + a.highlights[1] * whh)
            b += 0.25 * (a.shadows[2] * ws + a.midtones[2] * wm + a.highlights[2] * whh)
            func q(_ v: Float) -> UInt32 { UInt32(min(max(Int(lut[Int(min(max(v, 0), 1) * 255 + 0.5)] * 255 + 0.5), 0), 255)) }
            return (c & 0xFF00_0000) | q(r) << 16 | q(g) << 8 | q(b)
        }
        return Texture(src.w, src.h, out)
    }
}
