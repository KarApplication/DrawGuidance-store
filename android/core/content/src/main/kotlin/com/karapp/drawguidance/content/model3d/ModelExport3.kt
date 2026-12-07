package com.karapp.drawguidance.content.model3d

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.CRC32

/**
 * v59 C5 dokulu dışa aktarma (Swift `ModelExport3` ile aynı dosyalar): OBJ + MTL + PNG dokular ve USDZ (USDA metni +
 * PNG dokular; UsdPreviewSurface). Boya katmanları önce düz dokulara indirilir. Parça dönüşümleri köşelere uygulanır.
 */
object ModelExport3 {
    /** Dışa aktarılacak parça: dünya köşeleri, yüzler, yüz köşesi başına doku koordinatı ve malzeme. */
    private class Item(val name: String, val pos: FloatArray, val faces: Array<IntArray>, val uv: Array<FloatArray>, val mat: Material)

    private fun items(model: Model3D, textures: (String) -> Texture?): List<Item> {
        val flat = PaintLayers3.flattenModel(model, textures)
        return flat.parts.filter { it.visible && it.mesh.faceCount > 0 }.mapIndexed { i, p ->
            val t = Transform3.of(p)
            val m = p.mesh
            val pos = FloatArray(m.vertexCount * 3)
            for (v in 0 until m.vertexCount) t.apply(m.pos[3 * v], m.pos[3 * v + 1], m.pos[3 * v + 2], pos, 3 * v)
            Item(safe(p.name, "part_$i") + "_$i", pos, m.faces, UvMapper.compute(p), p.material)
        }
    }

    private fun safe(s: String, def: String): String = s.map { if (it.isLetterOrDigit() && it.code < 128) it else '_' }.joinToString("").trim('_').ifEmpty { def }.take(32)

    private fun f(v: Float): String = String.format(Locale.ROOT, "%.6f", v).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }

    /** Doku kimliğinden PNG (yoksa null). */
    private class Pngs(val textures: (String) -> Texture?) {
        val files = LinkedHashMap<String, ByteArray>()
        private val names = HashMap<String, String>()
        fun file(id: String?, prefix: String): String? {
            if (id == null) return null
            names[id]?.let { return it }
            val t = (PaintLayers3.cached(id) ?: textures(id)) ?: return null
            val name = "textures/${prefix}_${names.size}.png"
            files[name] = PngWriter.encode(t)
            names[id] = name
            return name
        }
    }

    /**
     * Dokulu OBJ: `model.obj`, `model.mtl` ve `textures/` altında PNG'ler (renk `map_Kd`, normal `norm`/`map_Bump`,
     * ortam kapanması `map_ao`, pürüzlülük `map_Pr`, metaliklik `map_Pm`). Dosya adı → bayt.
     */
    fun obj(model: Model3D, textures: (String) -> Texture?): Map<String, ByteArray> {
        val list = items(model, textures)
        val pngs = Pngs(textures)
        val obj = StringBuilder("# DrawGuidance\nmtllib model.mtl\n")
        val mtl = StringBuilder("# DrawGuidance\n")
        val mats = LinkedHashMap<Material, String>()
        var vBase = 0; var tBase = 0
        for (it in list) {
            val mname = mats.getOrPut(it.mat) {
                val n = "m${mats.size}"
                val c = it.mat.color
                mtl.append("newmtl ").append(n).append('\n')
                mtl.append("Kd ").append(f((c shr 16 and 0xFF) / 255f)).append(' ').append(f((c shr 8 and 0xFF) / 255f)).append(' ').append(f((c and 0xFF) / 255f)).append('\n')
                if (it.mat.opacity < 1f) mtl.append("d ").append(f(it.mat.opacity)).append('\n')
                mtl.append("Pr ").append(f(1f - it.mat.shine)).append('\n')
                mtl.append("Pm ").append(if (it.mat.kind == MaterialKind.METAL) "1" else "0").append('\n')
                pngs.file(it.mat.texture, "color")?.let { p -> mtl.append("map_Kd ").append(p).append('\n') }
                pngs.file(it.mat.normalMap, "normal")?.let { p -> mtl.append("norm ").append(p).append('\n').append("map_Bump ").append(p).append('\n') }
                pngs.file(it.mat.aoMap, "ao")?.let { p -> mtl.append("map_ao ").append(p).append('\n') }
                pngs.file(it.mat.roughnessMap, "roughness")?.let { p -> mtl.append("map_Pr ").append(p).append('\n') }
                pngs.file(it.mat.metallicMap, "metallic")?.let { p -> mtl.append("map_Pm ").append(p).append('\n') }
                n
            }
            obj.append("o ").append(it.name).append('\n').append("usemtl ").append(mname).append('\n')
            for (v in 0 until it.pos.size / 3) obj.append("v ").append(f(it.pos[3 * v])).append(' ').append(f(it.pos[3 * v + 1])).append(' ').append(f(it.pos[3 * v + 2])).append('\n')
            var tc = 0
            for ((fi, face) in it.faces.withIndex()) {
                val uv = it.uv[fi]
                for (k in face.indices) obj.append("vt ").append(f(uv.getOrElse(2 * k) { 0f })).append(' ').append(f(1f - uv.getOrElse(2 * k + 1) { 0f })).append('\n')
            }
            for (face in it.faces) {
                obj.append('f')
                for (k in face.indices) obj.append(' ').append(vBase + face[k] + 1).append('/').append(tBase + tc + k + 1)
                obj.append('\n')
                tc += face.size
            }
            vBase += it.pos.size / 3; tBase += tc
        }
        val out = LinkedHashMap<String, ByteArray>()
        out["model.obj"] = obj.toString().toByteArray(Charsets.UTF_8)
        out["model.mtl"] = mtl.toString().toByteArray(Charsets.UTF_8)
        out.putAll(pngs.files)
        return out
    }

    /** USDA metni ve dokuları (USDZ'nin içi); ilk dosya `model.usda`. */
    fun usdaFiles(model: Model3D, textures: (String) -> Texture?): LinkedHashMap<String, ByteArray> {
        val list = items(model, textures)
        val pngs = Pngs(textures)
        val sb = StringBuilder()
        sb.append("#usda 1.0\n(\n    defaultPrim = \"Root\"\n    metersPerUnit = 1\n    upAxis = \"Y\"\n)\n\ndef Xform \"Root\"\n{\n")
        val mats = LinkedHashMap<Material, String>()
        for (it in list) mats.getOrPut(it.mat) { "m${mats.size}" }
        for (it in list) {
            sb.append("    def Mesh \"").append(it.name).append("\"\n    {\n")
            sb.append("        int[] faceVertexCounts = [").append(it.faces.joinToString(", ") { f -> f.size.toString() }).append("]\n")
            sb.append("        int[] faceVertexIndices = [").append(it.faces.joinToString(", ") { f -> f.joinToString(", ") }).append("]\n")
            sb.append("        point3f[] points = [")
            for (v in 0 until it.pos.size / 3) { if (v > 0) sb.append(", "); sb.append('(').append(f(it.pos[3 * v])).append(", ").append(f(it.pos[3 * v + 1])).append(", ").append(f(it.pos[3 * v + 2])).append(')') }
            sb.append("]\n")
            sb.append("        texCoord2f[] primvars:st = [")
            var first = true
            for ((fi, face) in it.faces.withIndex()) for (k in face.indices) {
                if (!first) sb.append(", "); first = false
                val uv = it.uv[fi]
                sb.append('(').append(f(uv.getOrElse(2 * k) { 0f })).append(", ").append(f(1f - uv.getOrElse(2 * k + 1) { 0f })).append(')')
            }
            sb.append("] (\n            interpolation = \"faceVarying\"\n        )\n")
            sb.append("        uniform token subdivisionScheme = \"none\"\n")
            sb.append("        rel material:binding = </Root/Materials/").append(mats.getValue(it.mat)).append(">\n    }\n\n")
        }
        sb.append("    def Scope \"Materials\"\n    {\n")
        for ((mat, n) in mats) {
            val base = "/Root/Materials/$n"
            val c = mat.color
            sb.append("        def Material \"").append(n).append("\"\n        {\n")
            sb.append("            token outputs:surface.connect = <").append(base).append("/PBR.outputs:surface>\n")
            sb.append("            def Shader \"PBR\"\n            {\n                uniform token info:id = \"UsdPreviewSurface\"\n")
            val color = pngs.file(mat.texture, "color")
            if (color != null) sb.append("                color3f inputs:diffuseColor.connect = <").append(base).append("/color.outputs:rgb>\n")
            else sb.append("                color3f inputs:diffuseColor = (").append(f((c shr 16 and 0xFF) / 255f)).append(", ").append(f((c shr 8 and 0xFF) / 255f)).append(", ").append(f((c and 0xFF) / 255f)).append(")\n")
            val rough = pngs.file(mat.roughnessMap, "roughness")
            if (rough != null) sb.append("                float inputs:roughness.connect = <").append(base).append("/roughness.outputs:r>\n")
            else sb.append("                float inputs:roughness = ").append(f(1f - mat.shine)).append('\n')
            val metal = pngs.file(mat.metallicMap, "metallic")
            if (metal != null) sb.append("                float inputs:metallic.connect = <").append(base).append("/metallic.outputs:r>\n")
            else sb.append("                float inputs:metallic = ").append(if (mat.kind == MaterialKind.METAL) "1" else "0").append('\n')
            val normal = pngs.file(mat.normalMap, "normal")
            if (normal != null) sb.append("                normal3f inputs:normal.connect = <").append(base).append("/normal.outputs:rgb>\n")
            val ao = pngs.file(mat.aoMap, "ao")
            if (ao != null) sb.append("                float inputs:occlusion.connect = <").append(base).append("/ao.outputs:r>\n")
            if (mat.opacity < 1f) sb.append("                float inputs:opacity = ").append(f(mat.opacity)).append('\n')
            sb.append("                token outputs:surface\n            }\n")
            sb.append("            def Shader \"st\"\n            {\n                uniform token info:id = \"UsdPrimvarReader_float2\"\n                token inputs:varname = \"st\"\n                float2 outputs:result\n            }\n")
            fun tex(name: String, file: String?, out: String, normalMap: Boolean = false) {
                if (file == null) return
                sb.append("            def Shader \"").append(name).append("\"\n            {\n                uniform token info:id = \"UsdUVTexture\"\n")
                sb.append("                asset inputs:file = @").append(file).append("@\n")
                sb.append("                float2 inputs:st.connect = <").append(base).append("/st.outputs:result>\n")
                if (normalMap) sb.append("                float4 inputs:scale = (2, 2, 2, 1)\n                float4 inputs:bias = (-1, -1, -1, 0)\n")
                sb.append("                ").append(out).append("\n            }\n")
            }
            tex("color", color, "float3 outputs:rgb")
            tex("roughness", rough, "float outputs:r")
            tex("metallic", metal, "float outputs:r")
            tex("normal", normal, "float3 outputs:rgb", normalMap = true)
            tex("ao", ao, "float outputs:r")
            sb.append("        }\n")
        }
        sb.append("    }\n}\n")
        val out = LinkedHashMap<String, ByteArray>()
        out["model.usda"] = sb.toString().toByteArray(Charsets.UTF_8)
        out.putAll(pngs.files)
        return out
    }

    fun usdz(model: Model3D, textures: (String) -> Texture?): ByteArray = usdzPack(usdaFiles(model, textures))

    /**
     * USDZ paketi: sıkıştırmasız ZIP; her dosyanın verisi 64 bayta hizalı (yerel başlığın ek alanıyla dolgu). Swift
     * `ModelExport3.usdzPack` ile bayt bayt aynı (tarih alanları sıfır).
     */
    fun usdzPack(files: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        class Entry(val name: ByteArray, val crc: Long, val size: Int, val offset: Int, val extra: Int)
        val entries = ArrayList<Entry>()
        fun u16(v: Int) { out.write(v and 0xFF); out.write(v shr 8 and 0xFF) }
        fun u32(v: Long) { for (k in 0 until 4) out.write((v shr (8 * k) and 0xFF).toInt()) }
        for ((name, data) in files) {
            val nb = name.toByteArray(Charsets.UTF_8)
            val crc = CRC32().also { it.update(data) }.value
            val offset = out.size()
            val dataStart0 = offset + 30 + nb.size
            // Ek alan: 4 bayt başlık + dolgu, veri 64'e hizalı
            var pad = (64 - (dataStart0 + 4) % 64) % 64
            val extra = 4 + pad
            u32(0x04034b50); u16(20); u16(0); u16(0); u16(0); u16(0); u32(crc); u32(data.size.toLong()); u32(data.size.toLong())
            u16(nb.size); u16(extra)
            out.write(nb)
            u16(0x1986); u16(pad)
            while (pad-- > 0) out.write(0)
            out.write(data)
            entries += Entry(nb, crc, data.size, offset, extra)
        }
        val cdStart = out.size()
        for (e in entries) {
            u32(0x02014b50); u16(20); u16(20); u16(0); u16(0); u16(0); u16(0); u32(e.crc); u32(e.size.toLong()); u32(e.size.toLong())
            u16(e.name.size); u16(0); u16(0); u16(0); u16(0); u32(0); u32(e.offset.toLong())
            out.write(e.name)
        }
        val cdSize = out.size() - cdStart
        u32(0x06054b50); u16(0); u16(0); u16(entries.size); u16(entries.size); u32(cdSize.toLong()); u32(cdStart.toLong()); u16(0)
        return out.toByteArray()
    }
}
