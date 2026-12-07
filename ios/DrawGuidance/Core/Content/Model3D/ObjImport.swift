import Foundation

/// v58 B7.1 OBJ içe aktarma (Android `ObjImport` ile aynı): OBJ metni (ve varsa MTL dosyaları ile dokuları) en küçük bir
/// GLB'ye çevrilir, sonra `Gltf3.importModel` ile alınır; ayrıntı düşürme, ölçekleme ve doku küçültme GLB ile aynıdır.
/// Desteklenenler: `v`, `vt`, `f` (çokgen, eksi sıralar), `o`/`g`, `usemtl`, `mtllib`; MTL'de `newmtl`, `Kd`, `d`/`Tr`,
/// `map_Kd`.
enum ObjImport {
    struct ObjError: Error, CustomStringConvertible { let description: String }

    static let MAX_FACES = 400_000
    /// Hata iletileri (arayüzde çevrilir).
    static let BAD = "Bozuk OBJ dosyası"
    static let TOO_BIG = "Model çok büyük"
    static let NO_FACES = "Dosyada yüz bulunamadı"

    private final class Mtl {
        let name: String
        var kd: [Float] = [0.8, 0.8, 0.8]
        var alpha: Float = 1
        var map: String?
        /// v59 C5 normal ve ortam kapanması dokuları.
        var normal: String?
        var ao: String?
        init(_ name: String) { self.name = name }
    }

    private final class Group {
        let name: String, material: String?
        var pos: [Float] = [], uv: [Float] = [], tris: [UInt32] = []
        var hasUv = true
        var index: [Int64: Int] = [:]
        init(_ name: String, _ material: String?) { self.name = name; self.material = material }
    }

    /// Dosya adının son parçası, küçük harfle (MTL ve doku eşleştirmesi için).
    static func key(_ path: String) -> String {
        String(path.replacingOccurrences(of: "\\", with: "/").split(separator: "/").last ?? "").lowercased()
    }

    private static func words(_ s: Substring) -> [Substring] { s.split(whereSeparator: { $0 == " " || $0 == "\t" }) }

    /// `obj` metnini GLB'ye çevirir; `files` öteki seçilen dosyalar (ad → bayt).
    static func toGlb(_ obj: String, files: [String: [UInt8]] = [:]) throws -> [UInt8] {
        var byKey: [String: [UInt8]] = [:]
        for (k, v) in files { byKey[key(k)] = v }
        var mtls: [String: Mtl] = [:]
        var vs: [Float] = [], vts: [Float] = []
        var groups: [String: Group] = [:], order: [String] = []
        var objName = "Parça"
        var material: String?
        var faces = 0
        func group() -> Group {
            let k = objName + "\u{0}" + (material ?? "")
            if let g = groups[k] { return g }
            let g = Group(objName, material); groups[k] = g; order.append(k)
            return g
        }
        func parseMtl(_ text: String) {
            var cur: Mtl?
            for raw in text.split(omittingEmptySubsequences: true, whereSeparator: { $0 == "\n" || $0 == "\r" }) {
                let line = (raw.split(separator: "#", maxSplits: 1, omittingEmptySubsequences: false).first ?? "").trimmingCharacters(in: .whitespaces)
                if line.isEmpty { continue }
                let t = words(Substring(line))
                switch t[0] {
                case "newmtl":
                    let m = Mtl(String(line.dropFirst(6)).trimmingCharacters(in: .whitespaces)); mtls[m.name] = m; cur = m
                case "Kd": cur?.kd = [1, 2, 3].map { i in i < t.count ? Float(t[i]) ?? 0.8 : 0.8 }
                case "d": cur?.alpha = t.count > 1 ? Float(t[1]) ?? 1 : 1
                case "Tr": cur?.alpha = 1 - (t.count > 1 ? Float(t[1]) ?? 0 : 0)
                case "map_Kd": cur?.map = String(t.last!)
                // v59 C5 normal (map_Bump/bump/norm) ve ortam kapanması (map_Ka/map_ao)
                case "map_Bump", "map_bump", "bump", "norm", "map_Norm": cur?.normal = String(t.last!)
                case "map_Ka", "map_ao", "map_AO", "map_occlusion": cur?.ao = String(t.last!)
                default: break
                }
            }
        }
        for raw in obj.split(omittingEmptySubsequences: true, whereSeparator: { $0 == "\n" || $0 == "\r" }) {
            let line = (raw.split(separator: "#", maxSplits: 1, omittingEmptySubsequences: false).first ?? "").trimmingCharacters(in: .whitespaces)
            if line.isEmpty { continue }
            let t = words(Substring(line))
            let rest = t.count > 1 ? String(line.dropFirst(t[0].count)).trimmingCharacters(in: .whitespaces) : ""
            switch t[0] {
            case "v":
                if t.count < 4 { throw ObjError(description: BAD) }
                for k in 1...3 { guard let f = Float(t[k]) else { throw ObjError(description: BAD) }; vs.append(f) }
            case "vt":
                vts.append(t.count > 1 ? Float(t[1]) ?? 0 : 0); vts.append(t.count > 2 ? Float(t[2]) ?? 0 : 0)
            case "o", "g":
                objName = rest.isEmpty ? "Parça" : String(rest.prefix(40))
            case "usemtl":
                material = rest
            case "mtllib":
                for n in words(Substring(rest)) { if let b = byKey[key(String(n))] { parseMtl(String(decoding: b, as: UTF8.self)) } }
            case "f":
                let c = t.dropFirst()
                if c.count < 3 { continue }
                faces += 1
                if faces > MAX_FACES { throw ObjError(description: TOO_BIG) }
                let g = group()
                var corner: [Int] = []
                for item in c {
                    let parts = item.split(separator: "/", omittingEmptySubsequences: false)
                    guard let vi = Int(parts[0]) else { throw ObjError(description: BAD) }
                    let v = vi < 0 ? vs.count / 3 + vi : vi - 1
                    if v < 0 || v >= vs.count / 3 { throw ObjError(description: BAD) }
                    var vt: Int?
                    if parts.count > 1, let ti = Int(parts[1]) {
                        let x = ti < 0 ? vts.count / 2 + ti : ti - 1
                        if x >= 0 && x < vts.count / 2 { vt = x }
                    }
                    if vt == nil { g.hasUv = false }
                    let k = Int64(v) << 32 | Int64(UInt32(truncatingIfNeeded: vt ?? -1))
                    if let i = g.index[k] { corner.append(i); continue }
                    g.pos += [vs[3 * v], vs[3 * v + 1], vs[3 * v + 2]]
                    // OBJ'de v aşağıdan yukarı; glTF'de yukarıdan aşağı
                    if let vt { g.uv += [vts[2 * vt], 1 - vts[2 * vt + 1]] } else { g.uv += [0, 0] }
                    let i = g.pos.count / 3 - 1
                    g.index[k] = i
                    corner.append(i)
                }
                for i in 1..<(corner.count - 1) { g.tris += [UInt32(corner[0]), UInt32(corner[i]), UInt32(corner[i + 1])] }
            default: break
            }
        }
        let used = order.compactMap { groups[$0] }.filter { !$0.tris.isEmpty }
        if used.isEmpty { throw ObjError(description: NO_FACES) }
        let glb = Glb()
        var matIndex: [String: Int] = [:]
        for g in used {
            let mk = g.material ?? "\u{0}"
            let mi: Int
            if let i = matIndex[mk] { mi = i } else {
                let m = g.material.flatMap { mtls[$0] }
                let image = m?.map.flatMap { byKey[key($0)] }
                mi = glb.material(g.material ?? "Malzeme", m?.kd ?? [0.8, 0.8, 0.8], m?.alpha ?? 1, image, m?.map,
                                  normal: m?.normal.flatMap { byKey[key($0)] }, ao: m?.ao.flatMap { byKey[key($0)] })
                matIndex[mk] = mi
            }
            glb.mesh(g.name, g.pos, g.hasUv ? g.uv : nil, g.tris, mi)
        }
        return glb.bytes()
    }

    /// En küçük GLB yazıcısı (yalnız içe aktarma köprüsü için).
    private final class Glb {
        private var bin: [UInt8] = []
        private var views: [String] = [], accessors: [String] = [], meshes: [String] = [], nodes: [String] = []
        private var materials: [String] = [], images: [String] = [], textures: [String] = []

        private func pad() { while bin.count % 4 != 0 { bin.append(0) } }

        private func view(_ bytes: [UInt8], _ target: Int?) -> Int {
            pad()
            let off = bin.count
            bin += bytes
            views.append("{\"buffer\":0,\"byteOffset\":\(off),\"byteLength\":\(bytes.count)" + (target.map { ",\"target\":\($0)" } ?? "") + "}")
            return views.count - 1
        }

        private static func le32(_ v: UInt32) -> [UInt8] { [UInt8(v & 0xFF), UInt8(v >> 8 & 0xFF), UInt8(v >> 16 & 0xFF), UInt8(v >> 24 & 0xFF)] }

        private func floats(_ a: [Float], _ type: String) -> Int {
            var b: [UInt8] = []; b.reserveCapacity(a.count * 4)
            for f in a { b += Glb.le32(f.bitPattern) }
            let comps = type == "VEC3" ? 3 : 2
            var extra = ""
            if type == "VEC3" {
                var lo: [Float] = [.infinity, .infinity, .infinity], hi: [Float] = [-.infinity, -.infinity, -.infinity]
                for (i, f) in a.enumerated() { lo[i % 3] = min(lo[i % 3], f); hi[i % 3] = max(hi[i % 3], f) }
                extra = ",\"min\":[\(lo.map { "\($0)" }.joined(separator: ","))],\"max\":[\(hi.map { "\($0)" }.joined(separator: ","))]"
            }
            accessors.append("{\"bufferView\":\(view(b, 34962)),\"componentType\":5126,\"count\":\(a.count / comps),\"type\":\"\(type)\"\(extra)}")
            return accessors.count - 1
        }

        private func ints(_ a: [UInt32]) -> Int {
            var b: [UInt8] = []; b.reserveCapacity(a.count * 4)
            for v in a { b += Glb.le32(v) }
            accessors.append("{\"bufferView\":\(view(b, 34963)),\"componentType\":5125,\"count\":\(a.count),\"type\":\"SCALAR\"}")
            return accessors.count - 1
        }

        private func str(_ s: String) -> String {
            "\"" + s.replacingOccurrences(of: "\\", with: "\\\\").replacingOccurrences(of: "\"", with: "\\\"").filter { $0 >= " " } + "\""
        }

        func material(_ name: String, _ kd: [Float], _ alpha: Float, _ image: [UInt8]?, _ imageName: String?, normal: [UInt8]? = nil, ao: [UInt8]? = nil) -> Int {
            // MTL renkleri sRGB gibi yazılır; glTF doğrusal ister (içe aktarma geri çevirir)
            func lin(_ c0: Float) -> Float { let c = min(max(c0, 0), 1); return c <= 0.04045 ? c / 12.92 : Float(pow(Double((c + 0.055) / 1.055), 2.4)) }
            var tex = ""
            if let image {
                let mime = image.count > 3 && image[0] == 0xFF && image[1] == 0xD8 ? "image/jpeg" : "image/png"
                images.append("{\"bufferView\":\(view(image, nil)),\"mimeType\":\"\(mime)\",\"name\":\(str(imageName ?? name))}")
                textures.append("{\"source\":\(images.count - 1)}")
                tex = ",\"baseColorTexture\":{\"index\":\(textures.count - 1)}"
            }
            let a = min(max(alpha, 0), 1)
            let base = image != nil ? "1,1,1" : "\(lin(kd[0])),\(lin(kd[1])),\(lin(kd[2]))"
            func texRef(_ bytes: [UInt8]?, _ slot: String) -> String {
                guard let bytes else { return "" }
                let mime = bytes.count > 3 && bytes[0] == 0xFF && bytes[1] == 0xD8 ? "image/jpeg" : "image/png"
                images.append("{\"bufferView\":\(view(bytes, nil)),\"mimeType\":\"\(mime)\",\"name\":\(str("\(slot) \(name)"))}")
                textures.append("{\"source\":\(images.count - 1)}")
                return ",\"\(slot)\":{\"index\":\(textures.count - 1)}"
            }
            let extra = texRef(normal, "normalTexture") + texRef(ao, "occlusionTexture")
            materials.append("{\"name\":\(str(name)),\"pbrMetallicRoughness\":{\"baseColorFactor\":[\(base),\(a)],\"metallicFactor\":0,\"roughnessFactor\":0.7\(tex)}"
                             + extra + (a < 0.99 ? ",\"alphaMode\":\"BLEND\"" : "") + "}")
            return materials.count - 1
        }

        func mesh(_ name: String, _ pos: [Float], _ uv: [Float]?, _ tris: [UInt32], _ material: Int) {
            var attrs = "\"POSITION\":\(floats(pos, "VEC3"))"
            if let uv { attrs += ",\"TEXCOORD_0\":\(floats(uv, "VEC2"))" }
            meshes.append("{\"name\":\(str(name)),\"primitives\":[{\"attributes\":{\(attrs)},\"indices\":\(ints(tris)),\"material\":\(material)}]}")
            nodes.append("{\"mesh\":\(meshes.count - 1),\"name\":\(str(name))}")
        }

        func bytes() -> [UInt8] {
            pad()
            var json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"DrawGuidance OBJ\"},\"scene\":0,\"scenes\":[{\"nodes\":[\(nodes.indices.map { "\($0)" }.joined(separator: ","))]}],"
            json += "\"nodes\":[\(nodes.joined(separator: ","))],\"meshes\":[\(meshes.joined(separator: ","))],\"materials\":[\(materials.joined(separator: ","))],"
            if !images.isEmpty { json += "\"images\":[\(images.joined(separator: ","))],\"textures\":[\(textures.joined(separator: ","))]," }
            json += "\"accessors\":[\(accessors.joined(separator: ","))],\"bufferViews\":[\(views.joined(separator: ","))],\"buffers\":[{\"byteLength\":\(bin.count)}]}"
            var jb = Array(json.utf8)
            while jb.count % 4 != 0 { jb.append(0x20) }
            let total = 12 + 8 + jb.count + 8 + bin.count
            var out: [UInt8] = []
            out.reserveCapacity(total)
            out += Glb.le32(0x4654_6C67); out += Glb.le32(2); out += Glb.le32(UInt32(total))
            out += Glb.le32(UInt32(jb.count)); out += Glb.le32(0x4E4F_534A); out += jb
            out += Glb.le32(UInt32(bin.count)); out += Glb.le32(0x004E_4942); out += bin
            return out
        }
    }
}

/// v58 B7.3 modelin üzerine boyama (Android `UvPaint` ile aynı): fırça izi ışınla parçaya indirilir, yüzün doku
/// koordinatına çevrilir ve parçanın boya dokusuna damgalanır. Doku koordinatı olmayan parçaya otomatik yerleşim.
enum UvPaint {
    static let PREFIX = "paint."
    static let DEFAULT_SIZE = 512

    /// Otomatik doku yerleşimi: her yüz kendi düzlemine izdüşürülüp ızgaradaki bir hücreye yerleştirilir (0..1).
    static func atlas(_ mesh: Mesh) -> [[Float]] {
        let n = mesh.faceCount
        let cols = max(1, Int(Double(n).squareRoot().rounded(.up)))
        let rows = (n + cols - 1) / cols
        let cell = 1 / Float(max(cols, rows))
        let pad = cell * 0.08
        let fn = mesh.faceNormals
        return (0..<n).map { f -> [Float] in
            let face = mesh.faces[f]
            var nrm = V3(fn[3 * f], fn[3 * f + 1], fn[3 * f + 2])
            nrm = nrm.length < 1e-6 ? V3(0, 0, 1) : nrm.normalized()
            let ref = abs(nrm.y) < 0.9 ? V3(0, 1, 0) : V3(1, 0, 0)
            let u = ref.cross(nrm).normalized(), v = nrm.cross(u).normalized()
            let pu = face.map { mesh.vertex($0).dot(u) }, pv = face.map { mesh.vertex($0).dot(v) }
            let u0 = pu.min() ?? 0, v0 = pv.min() ?? 0
            let span = max(max((pu.max() ?? 0) - u0, (pv.max() ?? 0) - v0), 1e-6)
            let s = (cell - 2 * pad) / span
            let cx = Float(f % cols) * cell + pad, cy = Float(f / cols) * cell + pad
            var out = [Float](repeating: 0, count: face.count * 2)
            for k in face.indices { out[2 * k] = cx + (pu[k] - u0) * s; out[2 * k + 1] = cy + (pv[k] - v0) * s }
            return out
        }
    }

    static func hasUv(_ part: Part) -> Bool { part.uv == .MESH && part.mesh.uvs != nil }

    /// Parçayı boyamaya hazırlar: doku koordinatı yoksa otomatik yerleşim; doku ölçeği 1.
    static func prepare(_ part: Part) -> Part {
        var p = part
        if hasUv(part) { p.material.textureScale = 1; return p }
        p.mesh = Mesh(part.mesh.pos, part.mesh.faces, atlas(part.mesh))
        p.uv = .MESH
        p.primitive = nil
        p.material.textureScale = 1
        p.material.texture = nil
        return p
    }

    /// Boyamanın başlangıç pikselleri: varsa parçanın kendi dokusu, yoksa malzeme renginde düz doku.
    static func basePixels(_ part: Part, _ existing: Texture?, _ size: Int) -> (Int, Int, [UInt32]) {
        if let e = existing { return (e.w, e.h, e.px) }
        let c = UInt32(bitPattern: part.material.color) | 0xFF00_0000
        return (size, size, [UInt32](repeating: c, count: size * size))
    }

    static func barycentric(_ p: V3, _ a: V3, _ b: V3, _ c: V3) -> (Float, Float, Float) {
        let v0 = b - a, v1 = c - a, v2 = p - a
        let d00 = v0.dot(v0), d01 = v0.dot(v1), d11 = v1.dot(v1), d20 = v2.dot(v0), d21 = v2.dot(v1)
        let den = d00 * d11 - d01 * d01
        if abs(den) < 1e-12 { return (1, 0, 0) }
        let v = (d11 * d20 - d01 * d21) / den, w = (d00 * d21 - d01 * d20) / den
        return (1 - v - w, v, w)
    }

    /// Dünya noktasının parçanın `face` yüzündeki doku koordinatı.
    static func uvAt(_ part: Part, _ face: Int, _ point: V3) -> (Float, Float)? {
        guard let uvs = part.mesh.uvs, let inv = Inverse3.of(Transform3.of(part)), face < part.mesh.faceCount else { return nil }
        let p = inv.point(point)
        let m = part.mesh, f = m.faces[face], tris = m.triangles[face], fu = uvs[face]
        var best: (Float, Float)?, bestErr = Float.infinity
        var k = 0
        while k + 2 < tris.count {
            let ia = tris[k], ib = tris[k + 1], ic = tris[k + 2]
            let bc = barycentric(p, m.vertex(f[ia]), m.vertex(f[ib]), m.vertex(f[ic]))
            let err = max(0, -bc.0) + max(0, -bc.1) + max(0, -bc.2)
            if err < bestErr {
                bestErr = err
                let w0 = min(max(bc.0, 0), 1), w1 = min(max(bc.1, 0), 1), w2 = min(max(bc.2, 0), 1)
                let sum = max(w0 + w1 + w2, 1e-6)
                best = ((fu[2 * ia] * w0 + fu[2 * ib] * w1 + fu[2 * ic] * w2) / sum, (fu[2 * ia + 1] * w0 + fu[2 * ib + 1] * w1 + fu[2 * ic + 1] * w2) / sum)
            }
            k += 3
        }
        return best
    }

    /// Yüzün dünya birimi başına doku pikseli.
    static func texelsPerUnit(_ part: Part, _ face: Int, _ texW: Int, _ texH: Int) -> Float {
        guard let uvs = part.mesh.uvs else { return Float(texW) }
        let m = part.mesh, f = m.faces[face], fu = uvs[face], tris = m.triangles[face]
        let t = Transform3.of(part)
        var world: Float = 0, tex: Float = 0
        var k = 0
        while k + 2 < tris.count {
            let ia = tris[k], ib = tris[k + 1], ic = tris[k + 2]
            let a = t.apply(m.vertex(f[ia])), b = t.apply(m.vertex(f[ib])), c = t.apply(m.vertex(f[ic]))
            world += (b - a).cross(c - a).length * 0.5
            let ux = (fu[2 * ib] - fu[2 * ia]) * Float(texW), uy = (fu[2 * ib + 1] - fu[2 * ia + 1]) * Float(texH)
            let vx = (fu[2 * ic] - fu[2 * ia]) * Float(texW), vy = (fu[2 * ic + 1] - fu[2 * ia + 1]) * Float(texH)
            tex += abs(ux * vy - uy * vx) * 0.5
            k += 3
        }
        return world < 1e-9 ? Float(texW) : (tex / world).squareRoot()
    }

    /// Piksellere yumuşak kenarlı daire damgalar (`u`, `v` 0..1, sararak).
    static func stamp(_ px: inout [UInt32], _ w: Int, _ h: Int, _ u: Float, _ v: Float, _ radius: Float, _ color: Int32, _ opacity: Float, hardness: Float = 0.6) {
        let cx = (u - u.rounded(.down)) * Float(w), cy = (v - v.rounded(.down)) * Float(h)
        let r = max(radius, 0.7), r0 = r * min(max(hardness, 0), 1)
        let c = UInt32(bitPattern: color)
        let sr = Float(c >> 16 & 0xFF), sg = Float(c >> 8 & 0xFF), sb = Float(c & 0xFF)
        let x0 = Int((cx - r).rounded(.down)), x1 = Int((cx + r).rounded(.up))
        let y0 = Int((cy - r).rounded(.down)), y1 = Int((cy + r).rounded(.up))
        for y in y0...y1 { for x in x0...x1 {
            let dx = Float(x) + 0.5 - cx, dy = Float(y) + 0.5 - cy
            let d = (dx * dx + dy * dy).squareRoot()
            if d > r { continue }
            let a = opacity * (d <= r0 || r <= r0 ? 1 : 1 - (d - r0) / (r - r0))
            if a <= 0 { continue }
            let i = ((y % h) + h) % h * w + ((x % w) + w) % w
            let dst = px[i]
            func mix(_ s: Float, _ sh: UInt32) -> UInt32 {
                let dv = Float(dst >> sh & 0xFF)
                return UInt32(min(max(Int(dv + (s - dv) * a + 0.5), 0), 255))
            }
            px[i] = (dst & 0xFF00_0000) | mix(sr, 16) << 16 | mix(sg, 8) << 8 | mix(sb, 0)
        } }
    }

    struct Dab { let part: Int, u: Float, v: Float, radius: Float; var point: V3? = nil; var worldRadius: Float = 0 }

    /// Ekran izini boyama dokunuşlarına çevirir (`radiusPx`'in üçte biri aralıkla); `only` verilirse yalnız o parça.
    static func dabs(_ model: Model3D, _ view: View3, _ xy: [Float], _ radiusPx: Float, _ sizeOf: (Int) -> (Int, Int), only: Int? = nil) -> [Dab] {
        var out: [Dab] = []
        let step = max(radiusPx / 3, 1)
        func at(_ x: Float, _ y: Float) {
            let (o, d) = view.ray(x, y)
            var found: Hit3?
            if let only {
                if only < model.parts.count, model.parts[only].visible, let r = Pick3.rayPart(model.parts[only], o, d) {
                    found = Hit3(part: only, face: r.0, t: r.1, point: o + d * r.1)
                }
            } else { found = Pick3.ray(model, o, d) }
            guard let hit = found else { return }
            let part = model.parts[hit.part]
            guard let uv = uvAt(part, hit.face, hit.point) else { return }
            let (w, h) = sizeOf(hit.part)
            let s = view.project(hit.point)
            let worldR = radiusPx / (view.scale * (s[3] > 0 ? s[3] : 1))
            out.append(Dab(part: hit.part, u: uv.0, v: uv.1, radius: worldR * texelsPerUnit(part, hit.face, w, h), point: hit.point, worldRadius: worldR))
        }
        if xy.count < 2 { return out }
        at(xy[0], xy[1])
        var carry: Float = 0
        var i = 1
        while i < xy.count / 2 {
            let ax = xy[2 * i - 2], ay = xy[2 * i - 1], bx = xy[2 * i], by = xy[2 * i + 1]
            let len = ((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).squareRoot()
            var d = step - carry
            var last = -carry
            while d <= len { let t = d / len; at(ax + (bx - ax) * t, ay + (by - ay) * t); last = d; d += step }
            carry = len - last
            i += 1
        }
        return out
    }
}
