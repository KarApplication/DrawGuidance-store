import Foundation

/// v59 C5 dokulu dışa aktarma (Kotlin `ModelExport3` ile aynı dosyalar): OBJ + MTL + PNG dokular ve USDZ (USDA + PNG;
/// UsdPreviewSurface). Boya katmanları önce düz dokulara indirilir; parça dönüşümleri köşelere uygulanır.
enum ModelExport3 {
    private struct Item { let name: String; let pos: [Float]; let faces: [[Int]]; let uv: [[Float]]; let mat: Material }

    private static func items(_ model: Model3D, _ textures: (String) -> Texture?) -> [Item] {
        let flat = PaintLayers3.flattenModel(model, textures)
        return flat.parts.filter { $0.visible && !$0.mesh.faces.isEmpty }.enumerated().map { i, p in
            let t = Transform3.of(p)
            var pos = [Float](repeating: 0, count: p.mesh.vertexCount * 3)
            for v in 0..<p.mesh.vertexCount { t.apply(p.mesh.pos[3 * v], p.mesh.pos[3 * v + 1], p.mesh.pos[3 * v + 2], &pos, 3 * v) }
            return Item(name: safe(p.name, "part_\(i)") + "_\(i)", pos: pos, faces: p.mesh.faces, uv: UvMapper.compute(p), mat: p.material)
        }
    }

    private static func safe(_ s: String, _ def: String) -> String {
        let mapped = String(s.map { $0.isASCII && ($0.isLetter || $0.isNumber) ? $0 : "_" })
        let trimmed = mapped.trimmingCharacters(in: CharacterSet(charactersIn: "_"))
        return String((trimmed.isEmpty ? def : trimmed).prefix(32))
    }

    /// Kotlin `String.format(Locale.ROOT, "%.6f")` ve sondaki sıfırları atma ile aynı.
    static func f(_ v: Float) -> String {
        var s = String(format: "%.6f", locale: Locale(identifier: "en_US_POSIX"), Double(v))
        while s.hasSuffix("0") { s.removeLast() }
        if s.hasSuffix(".") { s.removeLast() }
        return s == "-0" ? "0" : s
    }

    private final class Pngs {
        let textures: (String) -> Texture?
        var files: [(String, [UInt8])] = []
        private var names: [String: String] = [:]
        init(_ t: @escaping (String) -> Texture?) { textures = t }
        func file(_ id: String?, _ prefix: String) -> String? {
            guard let id else { return nil }
            if let n = names[id] { return n }
            guard let t = PaintLayers3.cached(id) ?? textures(id) else { return nil }
            let name = "textures/\(prefix)_\(names.count).png"
            files.append((name, [UInt8](PngWriter.encode(t))))
            names[id] = name
            return name
        }
    }

    private static func ch(_ c: Int32, _ sh: Int32) -> Float { Float((c >> sh) & 0xFF) / 255 }

    /// Dokulu OBJ: `model.obj`, `model.mtl` ve `textures/` altında PNG'ler. Sıralı (ad, bayt) listesi.
    static func obj(_ model: Model3D, _ textures: @escaping (String) -> Texture?) -> [(String, [UInt8])] {
        let list = items(model, textures)
        let pngs = Pngs(textures)
        var obj = "# DrawGuidance\nmtllib model.mtl\n"
        var mtl = "# DrawGuidance\n"
        var mats: [(Material, String)] = []
        var vBase = 0, tBase = 0
        for it in list {
            let mname: String
            if let e = mats.first(where: { $0.0 == it.mat }) { mname = e.1 } else {
                mname = "m\(mats.count)"
                mats.append((it.mat, mname))
                let c = it.mat.color
                mtl += "newmtl \(mname)\nKd \(f(ch(c, 16))) \(f(ch(c, 8))) \(f(ch(c, 0)))\n"
                if it.mat.opacity < 1 { mtl += "d \(f(it.mat.opacity))\n" }
                mtl += "Pr \(f(1 - it.mat.shine))\nPm \(it.mat.kind == .METAL ? "1" : "0")\n"
                if let p = pngs.file(it.mat.texture, "color") { mtl += "map_Kd \(p)\n" }
                if let p = pngs.file(it.mat.normalMap, "normal") { mtl += "norm \(p)\nmap_Bump \(p)\n" }
                if let p = pngs.file(it.mat.aoMap, "ao") { mtl += "map_ao \(p)\n" }
                if let p = pngs.file(it.mat.roughnessMap, "roughness") { mtl += "map_Pr \(p)\n" }
                if let p = pngs.file(it.mat.metallicMap, "metallic") { mtl += "map_Pm \(p)\n" }
            }
            obj += "o \(it.name)\nusemtl \(mname)\n"
            for v in 0..<(it.pos.count / 3) { obj += "v \(f(it.pos[3 * v])) \(f(it.pos[3 * v + 1])) \(f(it.pos[3 * v + 2]))\n" }
            for (fi, face) in it.faces.enumerated() {
                let uv = fi < it.uv.count ? it.uv[fi] : []
                for k in face.indices {
                    let u: Float = 2 * k < uv.count ? uv[2 * k] : 0
                    let v: Float = 2 * k + 1 < uv.count ? uv[2 * k + 1] : 0
                    obj += "vt \(f(u)) \(f(1 - v))\n"
                }
            }
            var tc = 0
            for face in it.faces {
                obj += "f"
                for k in face.indices { obj += " \(vBase + face[k] + 1)/\(tBase + tc + k + 1)" }
                obj += "\n"
                tc += face.count
            }
            vBase += it.pos.count / 3; tBase += tc
        }
        return [("model.obj", Array(obj.utf8)), ("model.mtl", Array(mtl.utf8))] + pngs.files
    }

    /// USDA metni ve dokuları (USDZ'nin içi); ilk dosya `model.usda`.
    static func usdaFiles(_ model: Model3D, _ textures: @escaping (String) -> Texture?) -> [(String, [UInt8])] {
        let list = items(model, textures)
        let pngs = Pngs(textures)
        var sb = "#usda 1.0\n(\n    defaultPrim = \"Root\"\n    metersPerUnit = 1\n    upAxis = \"Y\"\n)\n\ndef Xform \"Root\"\n{\n"
        var mats: [(Material, String)] = []
        for it in list where !mats.contains(where: { $0.0 == it.mat }) { mats.append((it.mat, "m\(mats.count)")) }
        func matName(_ m: Material) -> String { mats.first { $0.0 == m }!.1 }
        for it in list {
            sb += "    def Mesh \"\(it.name)\"\n    {\n"
            sb += "        int[] faceVertexCounts = [" + it.faces.map { "\($0.count)" }.joined(separator: ", ") + "]\n"
            sb += "        int[] faceVertexIndices = [" + it.faces.map { $0.map { "\($0)" }.joined(separator: ", ") }.joined(separator: ", ") + "]\n"
            sb += "        point3f[] points = ["
            for v in 0..<(it.pos.count / 3) {
                if v > 0 { sb += ", " }
                sb += "(\(f(it.pos[3 * v])), \(f(it.pos[3 * v + 1])), \(f(it.pos[3 * v + 2])))"
            }
            sb += "]\n        texCoord2f[] primvars:st = ["
            var first = true
            for (fi, face) in it.faces.enumerated() {
                let uv = fi < it.uv.count ? it.uv[fi] : []
                for k in face.indices {
                    if !first { sb += ", " }
                    first = false
                    let u: Float = 2 * k < uv.count ? uv[2 * k] : 0
                    let v: Float = 2 * k + 1 < uv.count ? uv[2 * k + 1] : 0
                    sb += "(\(f(u)), \(f(1 - v)))"
                }
            }
            sb += "] (\n            interpolation = \"faceVarying\"\n        )\n"
            sb += "        uniform token subdivisionScheme = \"none\"\n"
            sb += "        rel material:binding = </Root/Materials/\(matName(it.mat))>\n    }\n\n"
        }
        sb += "    def Scope \"Materials\"\n    {\n"
        for (mat, n) in mats {
            let base = "/Root/Materials/\(n)"
            let c = mat.color
            sb += "        def Material \"\(n)\"\n        {\n"
            sb += "            token outputs:surface.connect = <\(base)/PBR.outputs:surface>\n"
            sb += "            def Shader \"PBR\"\n            {\n                uniform token info:id = \"UsdPreviewSurface\"\n"
            let color = pngs.file(mat.texture, "color")
            if color != nil { sb += "                color3f inputs:diffuseColor.connect = <\(base)/color.outputs:rgb>\n" }
            else { sb += "                color3f inputs:diffuseColor = (\(f(ch(c, 16))), \(f(ch(c, 8))), \(f(ch(c, 0))))\n" }
            let rough = pngs.file(mat.roughnessMap, "roughness")
            if rough != nil { sb += "                float inputs:roughness.connect = <\(base)/roughness.outputs:r>\n" }
            else { sb += "                float inputs:roughness = \(f(1 - mat.shine))\n" }
            let metal = pngs.file(mat.metallicMap, "metallic")
            if metal != nil { sb += "                float inputs:metallic.connect = <\(base)/metallic.outputs:r>\n" }
            else { sb += "                float inputs:metallic = \(mat.kind == .METAL ? "1" : "0")\n" }
            let normal = pngs.file(mat.normalMap, "normal")
            if normal != nil { sb += "                normal3f inputs:normal.connect = <\(base)/normal.outputs:rgb>\n" }
            let ao = pngs.file(mat.aoMap, "ao")
            if ao != nil { sb += "                float inputs:occlusion.connect = <\(base)/ao.outputs:r>\n" }
            if mat.opacity < 1 { sb += "                float inputs:opacity = \(f(mat.opacity))\n" }
            sb += "                token outputs:surface\n            }\n"
            sb += "            def Shader \"st\"\n            {\n                uniform token info:id = \"UsdPrimvarReader_float2\"\n                token inputs:varname = \"st\"\n                float2 outputs:result\n            }\n"
            func tex(_ name: String, _ file: String?, _ out: String, _ normalMap: Bool = false) {
                guard let file else { return }
                sb += "            def Shader \"\(name)\"\n            {\n                uniform token info:id = \"UsdUVTexture\"\n"
                sb += "                asset inputs:file = @\(file)@\n"
                sb += "                float2 inputs:st.connect = <\(base)/st.outputs:result>\n"
                if normalMap { sb += "                float4 inputs:scale = (2, 2, 2, 1)\n                float4 inputs:bias = (-1, -1, -1, 0)\n" }
                sb += "                \(out)\n            }\n"
            }
            tex("color", color, "float3 outputs:rgb")
            tex("roughness", rough, "float outputs:r")
            tex("metallic", metal, "float outputs:r")
            tex("normal", normal, "float3 outputs:rgb", true)
            tex("ao", ao, "float outputs:r")
            sb += "        }\n"
        }
        sb += "    }\n}\n"
        return [("model.usda", Array(sb.utf8))] + pngs.files
    }

    static func usdz(_ model: Model3D, _ textures: @escaping (String) -> Texture?) -> [UInt8] { usdzPack(usdaFiles(model, textures)) }

    /// USDZ paketi: sıkıştırmasız ZIP; her verinin başı 64 bayta hizalı (Kotlin `usdzPack` ile bayt bayt aynı).
    static func usdzPack(_ files: [(String, [UInt8])]) -> [UInt8] {
        var out: [UInt8] = []
        func u16(_ v: Int) { out.append(UInt8(v & 0xFF)); out.append(UInt8((v >> 8) & 0xFF)) }
        func u32(_ v: UInt32) { for k in 0..<4 { out.append(UInt8((v >> (8 * UInt32(k))) & 0xFF)) } }
        var entries: [([UInt8], UInt32, Int, Int)] = []
        for (name, data) in files {
            let nb = Array(name.utf8)
            var crc = Crc32(); crc.update(data)
            let offset = out.count
            let dataStart0 = offset + 30 + nb.count
            let pad = (64 - (dataStart0 + 4) % 64) % 64
            u32(0x04034b50); u16(20); u16(0); u16(0); u16(0); u16(0); u32(crc.value); u32(UInt32(data.count)); u32(UInt32(data.count))
            u16(nb.count); u16(4 + pad)
            out += nb
            u16(0x1986); u16(pad)
            out += [UInt8](repeating: 0, count: pad)
            out += data
            entries.append((nb, crc.value, data.count, offset))
        }
        let cdStart = out.count
        for (nb, crc, size, offset) in entries {
            u32(0x02014b50); u16(20); u16(20); u16(0); u16(0); u16(0); u16(0); u32(crc); u32(UInt32(size)); u32(UInt32(size))
            u16(nb.count); u16(0); u16(0); u16(0); u16(0); u32(0); u32(UInt32(offset))
            out += nb
        }
        let cdSize = out.count - cdStart
        u32(0x06054b50); u16(0); u16(0); u16(entries.count); u16(entries.count); u32(UInt32(cdSize)); u32(UInt32(cdStart)); u16(0)
        return out
    }
}
