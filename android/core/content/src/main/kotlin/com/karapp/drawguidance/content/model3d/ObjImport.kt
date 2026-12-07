package com.karapp.drawguidance.content.model3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow

/**
 * v58 B7.1 OBJ içe aktarma (Swift `ObjImport` ile aynı): OBJ metni (ve varsa MTL dosyaları ile dokuları) en küçük bir
 * GLB'ye çevrilir, sonra [Gltf3.import] ile alınır; böylece ayrıntı düşürme, ölçekleme, zemine oturtma ve doku
 * küçültme GLB ile aynıdır. Desteklenenler: `v`, `vt`, `f` (çokgen, eksi sıralar), `o`/`g` (parça), `usemtl`, `mtllib`;
 * MTL'de `newmtl`, `Kd`, `d`/`Tr`, `map_Kd`. Normaller yeniden hesaplanır.
 */
object ObjImport {

    /** OBJ okunamadı (anlaşılır iletiyle). */
    class ObjException(message: String) : Exception(message)

    /** En çok bu kadar yüz okunur (çok büyük dosyada anlaşılır hata). */
    const val MAX_FACES = 400_000

    /** Hata iletileri (arayüzde çevrilir). */
    const val BAD = "Bozuk OBJ dosyası"
    const val TOO_BIG = "Model çok büyük"
    const val NO_FACES = "Dosyada yüz bulunamadı"

    private class Mtl(val name: String) {
        var kd = floatArrayOf(0.8f, 0.8f, 0.8f)
        var alpha = 1f
        var map: String? = null
        /** v59 C5 normal ve ortam kapanması dokuları. */
        var normal: String? = null
        var ao: String? = null
    }

    private class Group(val name: String, val material: String?) {
        val pos = ArrayList<Float>()
        val uv = ArrayList<Float>()
        var hasUv = true
        val index = HashMap<Long, Int>()
        val tris = ArrayList<Int>()
    }

    /** Dosya adının uzantısız ve küçük harfli son parçası (MTL ve doku eşleştirmesi için). */
    fun key(path: String): String = path.replace('\\', '/').substringAfterLast('/').lowercase()

    /**
     * [obj] metnini GLB'ye çevirir. [files] öteki seçilen dosyalar (ad → bayt): MTL'ler ve dokular adlarıyla eşleşir.
     */
    fun toGlb(obj: String, files: Map<String, ByteArray> = emptyMap()): ByteArray {
        val byKey = files.mapKeys { key(it.key) }
        val mtls = LinkedHashMap<String, Mtl>()
        val vs = ArrayList<Float>()
        val vts = ArrayList<Float>()
        val groups = LinkedHashMap<String, Group>()
        var objName = "Parça"
        var material: String? = null
        var faces = 0
        fun group(): Group = groups.getOrPut("$objName\u0000${material ?: ""}") { Group(objName, material) }
        fun parseMtl(text: String) {
            var cur: Mtl? = null
            for (raw in text.lineSequence()) {
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) continue
                val t = line.split(Regex("\\s+"))
                when (t[0]) {
                    "newmtl" -> cur = Mtl(line.substringAfter("newmtl").trim()).also { mtls[it.name] = it }
                    "Kd" -> cur?.kd = floatArrayOf(t.getOrNull(1)?.toFloatOrNull() ?: 0.8f, t.getOrNull(2)?.toFloatOrNull() ?: 0.8f, t.getOrNull(3)?.toFloatOrNull() ?: 0.8f)
                    "d" -> cur?.alpha = t.getOrNull(1)?.toFloatOrNull() ?: 1f
                    "Tr" -> cur?.alpha = 1f - (t.getOrNull(1)?.toFloatOrNull() ?: 0f)
                    "map_Kd" -> cur?.map = t.last()
                    // v59 C5 normal (map_Bump/bump/norm; yükseklik seçenekleri atlanır) ve ortam kapanması (map_Ka/map_ao)
                    "map_Bump", "map_bump", "bump", "norm", "map_Norm" -> cur?.normal = t.last()
                    "map_Ka", "map_ao", "map_AO", "map_occlusion" -> cur?.ao = t.last()
                }
            }
        }
        for (raw in obj.lineSequence()) {
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) continue
            val sp = line.indexOf(' ').let { if (it < 0) line.length else it }
            when (line.substring(0, sp)) {
                "v" -> { val t = line.split(Regex("\\s+")); if (t.size < 4) throw ObjException(BAD); for (k in 1..3) vs += t[k].toFloatOrNull() ?: throw ObjException(BAD) }
                "vt" -> { val t = line.split(Regex("\\s+")); vts += t.getOrNull(1)?.toFloatOrNull() ?: 0f; vts += t.getOrNull(2)?.toFloatOrNull() ?: 0f }
                "o", "g" -> objName = line.substring(sp).trim().ifEmpty { "Parça" }.take(40)
                "usemtl" -> material = line.substring(sp).trim()
                "mtllib" -> line.substring(sp).trim().split(Regex("\\s+")).forEach { n -> byKey[key(n)]?.let { parseMtl(it.toString(Charsets.UTF_8)) } }
                "f" -> {
                    val t = line.split(Regex("\\s+")).drop(1)
                    if (t.size < 3) continue
                    if (++faces > MAX_FACES) throw ObjException(TOO_BIG)
                    val g = group()
                    val corner = IntArray(t.size)
                    for ((i, c) in t.withIndex()) {
                        val parts = c.split('/')
                        val vi = parts[0].toIntOrNull() ?: throw ObjException(BAD)
                        val v = if (vi < 0) vs.size / 3 + vi else vi - 1
                        if (v < 0 || v >= vs.size / 3) throw ObjException(BAD)
                        val ti = parts.getOrNull(1)?.toIntOrNull()
                        val vt = ti?.let { if (it < 0) vts.size / 2 + it else it - 1 }?.takeIf { it >= 0 && it < vts.size / 2 }
                        if (vt == null) g.hasUv = false
                        val k = (v.toLong() shl 32) or ((vt ?: -1).toLong() and 0xFFFFFFFFL)
                        corner[i] = g.index.getOrPut(k) {
                            g.pos += vs[3 * v]; g.pos += vs[3 * v + 1]; g.pos += vs[3 * v + 2]
                            // OBJ'de v aşağıdan yukarı; glTF'de yukarıdan aşağı
                            if (vt != null) { g.uv += vts[2 * vt]; g.uv += 1f - vts[2 * vt + 1] } else { g.uv += 0f; g.uv += 0f }
                            g.pos.size / 3 - 1
                        }
                    }
                    for (i in 1 until corner.size - 1) { g.tris += corner[0]; g.tris += corner[i]; g.tris += corner[i + 1] }
                }
            }
        }
        val used = groups.values.filter { it.tris.isNotEmpty() }
        if (used.isEmpty()) throw ObjException(NO_FACES)
        return Glb().apply {
            val matIndex = HashMap<String?, Int>()
            for (g in used) {
                val mi = matIndex.getOrPut(g.material) {
                    val m = g.material?.let { mtls[it] }
                    val image = m?.map?.let { byKey[key(it)] }
                    material(g.material ?: "Malzeme", m?.kd ?: floatArrayOf(0.8f, 0.8f, 0.8f), m?.alpha ?: 1f, image, m?.map,
                        m?.normal?.let { byKey[key(it)] }, m?.ao?.let { byKey[key(it)] })
                }
                mesh(g.name, g.pos.toFloatArray(), if (g.hasUv) g.uv.toFloatArray() else null, g.tris.toIntArray(), mi)
            }
        }.bytes()
    }

    /** En küçük GLB yazıcısı (yalnız içe aktarma köprüsü için; dokular dosyadaki baytlarıyla). */
    private class Glb {
        private val bin = java.io.ByteArrayOutputStream()
        private val views = ArrayList<String>()
        private val accessors = ArrayList<String>()
        private val meshes = ArrayList<String>()
        private val nodes = ArrayList<String>()
        private val materials = ArrayList<String>()
        private val images = ArrayList<String>()
        private val textures = ArrayList<String>()

        private fun view(bytes: ByteArray, target: Int?): Int {
            while (bin.size() % 4 != 0) bin.write(0)
            val off = bin.size()
            bin.write(bytes)
            views += "{\"buffer\":0,\"byteOffset\":$off,\"byteLength\":${bytes.size}" + (target?.let { ",\"target\":$it" } ?: "") + "}"
            return views.size - 1
        }

        private fun floats(a: FloatArray, type: String): Int {
            val b = ByteBuffer.allocate(a.size * 4).order(ByteOrder.LITTLE_ENDIAN); a.forEach { b.putFloat(it) }
            val comps = if (type == "VEC3") 3 else 2
            var extra = ""
            if (type == "VEC3") {
                val lo = FloatArray(3) { Float.POSITIVE_INFINITY }; val hi = FloatArray(3) { Float.NEGATIVE_INFINITY }
                for (i in a.indices) { lo[i % 3] = minOf(lo[i % 3], a[i]); hi[i % 3] = maxOf(hi[i % 3], a[i]) }
                extra = ",\"min\":[${lo.joinToString(",")}],\"max\":[${hi.joinToString(",")}]"
            }
            accessors += "{\"bufferView\":${view(b.array(), 34962)},\"componentType\":5126,\"count\":${a.size / comps},\"type\":\"$type\"$extra}"
            return accessors.size - 1
        }

        private fun ints(a: IntArray): Int {
            val b = ByteBuffer.allocate(a.size * 4).order(ByteOrder.LITTLE_ENDIAN); a.forEach { b.putInt(it) }
            accessors += "{\"bufferView\":${view(b.array(), 34963)},\"componentType\":5125,\"count\":${a.size},\"type\":\"SCALAR\"}"
            return accessors.size - 1
        }

        fun material(name: String, kd: FloatArray, alpha: Float, image: ByteArray?, imageName: String?, normal: ByteArray? = null, ao: ByteArray? = null): Int {
            // MTL renkleri sRGB gibi yazılır; glTF doğrusal ister (içe aktarma geri çevirir)
            fun lin(c0: Float): Float { val c = c0.coerceIn(0f, 1f); return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat() }
            var tex = ""
            if (image != null) {
                val mime = if (image.size > 3 && image[0] == 0xFF.toByte() && image[1] == 0xD8.toByte()) "image/jpeg" else "image/png"
                images += "{\"bufferView\":${view(image, null)},\"mimeType\":\"$mime\",\"name\":${str(imageName ?: name)}}"
                textures += "{\"source\":${images.size - 1}}"
                tex = ",\"baseColorTexture\":{\"index\":${textures.size - 1}}"
            }
            val a = alpha.coerceIn(0f, 1f)
            fun texRef(bytes: ByteArray?, slot: String): String {
                if (bytes == null) return ""
                val mime = if (bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) "image/jpeg" else "image/png"
                images += "{\"bufferView\":${view(bytes, null)},\"mimeType\":\"$mime\",\"name\":${str("$slot $name")}}"
                textures += "{\"source\":${images.size - 1}}"
                return ",\"$slot\":{\"index\":${textures.size - 1}}"
            }
            val extra = texRef(normal, "normalTexture") + texRef(ao, "occlusionTexture")
            materials += "{\"name\":${str(name)},\"pbrMetallicRoughness\":{\"baseColorFactor\":[${if (image != null) "1,1,1" else "${lin(kd[0])},${lin(kd[1])},${lin(kd[2])}"},$a]," +
                "\"metallicFactor\":0,\"roughnessFactor\":0.7$tex}" + extra + (if (a < 0.99f) ",\"alphaMode\":\"BLEND\"" else "") + "}"
            return materials.size - 1
        }

        fun mesh(name: String, pos: FloatArray, uv: FloatArray?, tris: IntArray, material: Int) {
            val attrs = "\"POSITION\":${floats(pos, "VEC3")}" + (uv?.let { ",\"TEXCOORD_0\":${floats(it, "VEC2")}" } ?: "")
            meshes += "{\"name\":${str(name)},\"primitives\":[{\"attributes\":{$attrs},\"indices\":${ints(tris)},\"material\":$material}]}"
            nodes += "{\"mesh\":${meshes.size - 1},\"name\":${str(name)}}"
        }

        private fun str(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").filter { it >= ' ' } + "\""

        fun bytes(): ByteArray {
            while (bin.size() % 4 != 0) bin.write(0)
            val json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"DrawGuidance OBJ\"},\"scene\":0,\"scenes\":[{\"nodes\":[${nodes.indices.joinToString(",")}]}]," +
                "\"nodes\":[${nodes.joinToString(",")}],\"meshes\":[${meshes.joinToString(",")}],\"materials\":[${materials.joinToString(",")}]," +
                (if (images.isNotEmpty()) "\"images\":[${images.joinToString(",")}],\"textures\":[${textures.joinToString(",")}]," else "") +
                "\"accessors\":[${accessors.joinToString(",")}],\"bufferViews\":[${views.joinToString(",")}],\"buffers\":[{\"byteLength\":${bin.size()}}]}"
            var jb = json.toByteArray(Charsets.UTF_8)
            if (jb.size % 4 != 0) jb += ByteArray(4 - jb.size % 4) { ' '.code.toByte() }
            val binBytes = bin.toByteArray()
            val total = 12 + 8 + jb.size + 8 + binBytes.size
            val out = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
            out.putInt(0x46546C67); out.putInt(2); out.putInt(total)
            out.putInt(jb.size); out.putInt(0x4E4F534A); out.put(jb)
            out.putInt(binBytes.size); out.putInt(0x004E4942); out.put(binBytes)
            return out.array()
        }
    }
}

/**
 * v58 B7.3 modelin üzerine boyama (Swift `UvPaint` ile aynı): fırça izi ışınla parçaya indirilir, yüzün doku
 * koordinatına çevrilir ve parçanın boya dokusuna damgalanır. Doku koordinatı olmayan parçaya önce otomatik doku
 * yerleşimi ([atlas]) verilir. Boyanan doku her izde yeni kimlikle (yaz-kopyala) saklanır: geri alma modelin geçmişiyle
 * çalışır.
 */
object UvPaint {
    /** Boya dokularının kimlik öneki. */
    const val PREFIX = "paint."
    /** Varsayılan doku boyutu; B7.8 en büyük boyut cihaza göre. */
    const val DEFAULT_SIZE = 512

    /**
     * Otomatik doku yerleşimi: her yüz kendi düzlemine izdüşürülüp ızgaradaki bir hücreye (oranı korunarak, kenar
     * boşluğuyla) yerleştirilir. Sonuç yüz köşesi başına (u, v), 0..1.
     */
    fun atlas(mesh: Mesh): Array<FloatArray> {
        val n = mesh.faceCount
        val cols = kotlin.math.ceil(kotlin.math.sqrt(n.toDouble())).toInt().coerceAtLeast(1)
        val rows = (n + cols - 1) / cols
        val cell = 1f / maxOf(cols, rows)
        val pad = cell * 0.08f
        val fn = mesh.faceNormals
        return Array(n) { f ->
            val face = mesh.faces[f]
            val nrm = V3(fn[3 * f], fn[3 * f + 1], fn[3 * f + 2]).let { if (it.length < 1e-6f) V3(0f, 0f, 1f) else it.normalized() }
            val ref = if (kotlin.math.abs(nrm.y) < 0.9f) V3(0f, 1f, 0f) else V3(1f, 0f, 0f)
            val u = (ref cross nrm).normalized(); val v = (nrm cross u).normalized()
            val pu = FloatArray(face.size); val pv = FloatArray(face.size)
            for ((k, vi) in face.withIndex()) { val p = mesh.vertex(vi); pu[k] = p dot u; pv[k] = p dot v }
            val u0 = pu.min(); val v0 = pv.min()
            val span = maxOf(pu.max() - u0, pv.max() - v0).coerceAtLeast(1e-6f)
            val s = (cell - 2 * pad) / span
            val cx = (f % cols) * cell + pad; val cy = (f / cols) * cell + pad
            FloatArray(face.size * 2) { j -> if (j % 2 == 0) cx + (pu[j / 2] - u0) * s else cy + (pv[j / 2] - v0) * s }
        }
    }

    /** Parça boyanabilir mi (ağın kendi doku koordinatları var). */
    fun hasUv(part: Part): Boolean = part.uv == UvMode.MESH && part.mesh.uvs != null

    /** Parçayı boyamaya hazırlar: doku koordinatı yoksa otomatik yerleşim; doku ölçeği 1. */
    fun prepare(part: Part): Part {
        if (hasUv(part)) return if (part.material.textureScale == 1f) part else part.copy(material = part.material.copy(textureScale = 1f))
        val mesh = Mesh(part.mesh.pos, part.mesh.faces, atlas(part.mesh))
        return part.copy(mesh = mesh, uv = UvMode.MESH, primitive = null, material = part.material.copy(textureScale = 1f, texture = null))
    }

    /** Boyamanın başlangıç dokusu: varsa parçanın kendi dokusu (aynı boyutta kopya), yoksa malzeme renginde düz doku. */
    fun baseTexture(part: Part, existing: Texture?, size: Int): Texture {
        if (existing != null) return Texture(existing.w, existing.h, existing.px.copyOf())
        val c = part.material.color or (0xFF shl 24)
        return Texture(size, size, IntArray(size * size) { c })
    }

    /** Dünya noktasının ([point]) parçanın [face] yüzündeki doku koordinatı; yüzde değilse en yakın üçgenden. */
    fun uvAt(part: Part, face: Int, point: V3): FloatArray? {
        val uvs = part.mesh.uvs ?: return null
        val inv = Inverse3.of(Transform3.of(part)) ?: return null
        val p = inv.point(point)
        val m = part.mesh
        val f = m.faces.getOrNull(face) ?: return null
        val tris = m.triangles[face]
        val fu = uvs[face]
        var best: FloatArray? = null; var bestErr = Float.POSITIVE_INFINITY
        var k = 0
        while (k + 2 < tris.size) {
            val ia = tris[k]; val ib = tris[k + 1]; val ic = tris[k + 2]
            val a = m.vertex(f[ia]); val b = m.vertex(f[ib]); val c = m.vertex(f[ic])
            val bc = barycentric(p, a, b, c)
            val err = maxOf(0f, -bc[0]) + maxOf(0f, -bc[1]) + maxOf(0f, -bc[2])
            if (err < bestErr) {
                bestErr = err
                val w0 = bc[0].coerceIn(0f, 1f); val w1 = bc[1].coerceIn(0f, 1f); val w2 = bc[2].coerceIn(0f, 1f)
                val sum = (w0 + w1 + w2).coerceAtLeast(1e-6f)
                best = floatArrayOf(
                    (fu[2 * ia] * w0 + fu[2 * ib] * w1 + fu[2 * ic] * w2) / sum,
                    (fu[2 * ia + 1] * w0 + fu[2 * ib + 1] * w1 + fu[2 * ic + 1] * w2) / sum,
                )
            }
            k += 3
        }
        return best
    }

    /** Üçgen düzlemine izdüşürülmüş noktanın ağırlık merkezi koordinatları. */
    fun barycentric(p: V3, a: V3, b: V3, c: V3): FloatArray {
        val v0 = b - a; val v1 = c - a; val v2 = p - a
        val d00 = v0 dot v0; val d01 = v0 dot v1; val d11 = v1 dot v1; val d20 = v2 dot v0; val d21 = v2 dot v1
        val den = d00 * d11 - d01 * d01
        if (kotlin.math.abs(den) < 1e-12f) return floatArrayOf(1f, 0f, 0f)
        val v = (d11 * d20 - d01 * d21) / den; val w = (d00 * d21 - d01 * d20) / den
        return floatArrayOf(1f - v - w, v, w)
    }

    /** Yüzün doku pikseli başına dünya birimi oranı (fırça yarıçapını dokuya çevirmek için). */
    fun texelsPerUnit(part: Part, face: Int, texW: Int, texH: Int): Float {
        val uvs = part.mesh.uvs ?: return texW.toFloat()
        val m = part.mesh
        val f = m.faces[face]; val fu = uvs[face]; val tris = m.triangles[face]
        val t = Transform3.of(part)
        var world = 0f; var tex = 0f
        var k = 0
        while (k + 2 < tris.size) {
            val ia = tris[k]; val ib = tris[k + 1]; val ic = tris[k + 2]
            val a = t.apply(m.vertex(f[ia])); val b = t.apply(m.vertex(f[ib])); val c = t.apply(m.vertex(f[ic]))
            world += ((b - a) cross (c - a)).length * 0.5f
            val ux = (fu[2 * ib] - fu[2 * ia]) * texW; val uy = (fu[2 * ib + 1] - fu[2 * ia + 1]) * texH
            val vx = (fu[2 * ic] - fu[2 * ia]) * texW; val vy = (fu[2 * ic + 1] - fu[2 * ia + 1]) * texH
            tex += kotlin.math.abs(ux * vy - uy * vx) * 0.5f
            k += 3
        }
        return if (world < 1e-9f) texW.toFloat() else kotlin.math.sqrt(tex / world)
    }

    /**
     * Dokuya yumuşak kenarlı daire damgalar ([u], [v] 0..1, sararak). [radius] piksel; [opacity] 0..1; [hardness]
     * kenarın sertliği (1 keskin).
     */
    fun stamp(t: Texture, u: Float, v: Float, radius: Float, color: Int, opacity: Float, hardness: Float = 0.6f) {
        val cx = (u - kotlin.math.floor(u)) * t.w; val cy = (v - kotlin.math.floor(v)) * t.h
        val r = radius.coerceAtLeast(0.7f)
        val r0 = r * hardness.coerceIn(0f, 1f)
        val x0 = kotlin.math.floor(cx - r).toInt(); val x1 = kotlin.math.ceil(cx + r).toInt()
        val y0 = kotlin.math.floor(cy - r).toInt(); val y1 = kotlin.math.ceil(cy + r).toInt()
        val sr = (color shr 16 and 0xFF); val sg = (color shr 8 and 0xFF); val sb = (color and 0xFF)
        for (y in y0..y1) for (x in x0..x1) {
            val dx = x + 0.5f - cx; val dy = y + 0.5f - cy
            val d = kotlin.math.sqrt(dx * dx + dy * dy)
            if (d > r) continue
            val a = opacity * (if (d <= r0 || r <= r0) 1f else 1f - (d - r0) / (r - r0))
            if (a <= 0f) continue
            val i = Math.floorMod(y, t.h) * t.w + Math.floorMod(x, t.w)
            val dst = t.px[i]
            fun mix(s: Int, sh: Int) = ((dst shr sh and 0xFF) + (s - (dst shr sh and 0xFF)) * a + 0.5f).toInt().coerceIn(0, 255)
            t.px[i] = (dst and (0xFF shl 24)) or (mix(sr, 16) shl 16) or (mix(sg, 8) shl 8) or mix(sb, 0)
        }
    }

    /** Bir boyama dokunuşu: parça ve yüz, doku koordinatı, doku pikseli olarak yarıçap. */
    class Dab(val part: Int, val u: Float, val v: Float, val radius: Float, val point: V3? = null, val worldRadius: Float = 0f)

    /**
     * Ekran izini ([xy]) boyama dokunuşlarına çevirir: iz [radiusPx]'in üçte biri aralıkla örneklenir, her örnek ışınla
     * modele indirilir ([only] verilirse yalnız o parça; B7.4 "parçanın içinden boya" için öndekiler yok sayılır).
     * [sizeOf] parçanın doku boyutu.
     */
    fun dabs(model: Model3D, view: View3, xy: FloatArray, radiusPx: Float, sizeOf: (Int) -> Pair<Int, Int>, only: Int? = null): List<Dab> {
        val out = ArrayList<Dab>()
        val step = (radiusPx / 3f).coerceAtLeast(1f)
        fun at(x: Float, y: Float) {
            val (o, d) = view.ray(x, y)
            val hit = if (only != null) model.parts.getOrNull(only)?.takeIf { it.visible }?.let { p -> Pick3.rayPart(p, o, d)?.let { (f, t) -> Hit3(only, f, t, o + d * t) } }
                else Pick3.ray(model, o, d)
            hit ?: return
            val part = model.parts[hit.part]
            val uv = uvAt(part, hit.face, hit.point) ?: return
            val (w, h) = sizeOf(hit.part)
            // Ekran yarıçapı → dünya → doku pikseli
            val s = view.project(hit.point)
            val worldR = radiusPx / (view.scale * (if (s[3] > 0f) s[3] else 1f))
            out += Dab(hit.part, uv[0], uv[1], worldR * texelsPerUnit(part, hit.face, w, h), hit.point, worldR)
        }
        if (xy.size < 2) return out
        at(xy[0], xy[1])
        var carry = 0f
        for (i in 1 until xy.size / 2) {
            val ax = xy[2 * i - 2]; val ay = xy[2 * i - 1]; val bx = xy[2 * i]; val by = xy[2 * i + 1]
            val len = kotlin.math.hypot(bx - ax, by - ay)
            var d = step - carry
            var last = -carry
            while (d <= len) { val t = d / len; at(ax + (bx - ax) * t, ay + (by - ay) * t); last = d; d += step }
            carry = len - last
        }
        return out
    }
}
