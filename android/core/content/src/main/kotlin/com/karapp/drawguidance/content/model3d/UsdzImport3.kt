package com.karapp.drawguidance.content.model3d

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * v59 C5 Android'de USDZ içe aktarma: USDZ (ZIP) açılır; içindeki USDA (metin) sahnesinden ağlar (noktalar, yüzler,
 * `primvars:st`), basit dönüşümler (öteleme, ölçek) ve malzemelerin renk dokusu ya da rengi okunur, OBJ köprüsüyle
 * ([ObjImport.toGlb]) modele çevrilir. İkili USD (USDC, "PXR-USDC") için ayrıştırıcı yok: anlaşılır hata verilir.
 */
object UsdzImport3 {
    const val BINARY = "Bu USDZ ikili USD (usdc) içeriyor; Android'de açılamıyor. Modeli OBJ ya da GLB olarak dışa aktarın"
    const val EMPTY = "USDZ içinde model bulunamadı"
    const val BAD = "Bozuk USDZ dosyası"

    class UsdzException(message: String) : Exception(message)

    /** Sıkıştırmasız ya da sıkıştırılmış ZIP girdileri (ad → bayt). */
    fun unzip(data: ByteArray): LinkedHashMap<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        runCatching {
            java.util.zip.ZipInputStream(data.inputStream()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    if (!e.isDirectory) out[e.name] = z.readBytes()
                }
            }
        }.onFailure { throw UsdzException(BAD) }
        return out
    }

    /** USDZ → GLB (içe aktarma hattı GLB okur). */
    fun toGlb(usdz: ByteArray): ByteArray {
        val files = unzip(usdz)
        val stage = files.entries.firstOrNull { it.key.lowercase().endsWith(".usda") || it.key.lowercase().endsWith(".usd") || it.key.lowercase().endsWith(".usdc") }
            ?: throw UsdzException(EMPTY)
        val bytes = stage.value
        if (bytes.size >= 8 && String(bytes, 0, 8, Charsets.US_ASCII) == "PXR-USDC") throw UsdzException(BINARY)
        val text = bytes.toString(Charsets.UTF_8)
        if (!text.startsWith("#usda")) throw UsdzException(BINARY)
        val base = stage.key.substringBeforeLast('/', "")
        val (obj, mtl, maps) = toObj(text)
        val extra = HashMap<String, ByteArray>()
        extra["model.mtl"] = mtl.toByteArray(Charsets.UTF_8)
        for (m in maps) {
            val full = if (base.isEmpty()) m else "$base/$m"
            (files[full] ?: files[m] ?: files.entries.firstOrNull { it.key.endsWith(m.substringAfterLast('/')) }?.value)?.let { extra[m] = it }
        }
        return ObjImport.toGlb(obj, extra)
    }

    private class Mat(val name: String, var color: FloatArray = floatArrayOf(0.8f, 0.8f, 0.8f), var map: String? = null)

    /** USDA metninden OBJ, MTL ve kullanılan doku adları. */
    fun toObj(text0: String): Triple<String, String, List<String>> {
        val text = stripComments(text0)
        val mats = LinkedHashMap<String, Mat>()
        for ((name, body) in blocks(text, "Material")) {
            val m = Mat(name)
            Regex("color3f\\s+inputs:diffuseColor\\s*=\\s*\\(([^)]*)\\)").find(body)?.let { r ->
                val v = r.groupValues[1].split(',').mapNotNull { it.trim().toFloatOrNull() }
                if (v.size == 3) m.color = v.toFloatArray()
            }
            // Renk dokusu: diffuseColor'a bağlı gölgelendiricinin dosyası; yoksa ilk doku
            val conn = Regex("inputs:diffuseColor\\.connect\\s*=\\s*<([^>]*)>").find(body)?.groupValues?.get(1)?.substringAfterLast('/')?.substringBefore('.')
            val shaders = blocks(body, "Shader")
            val file = (conn?.let { c -> shaders.firstOrNull { it.first == c }?.second } ?: shaders.firstOrNull { it.second.contains("UsdUVTexture") }?.second)
                ?.let { Regex("asset\\s+inputs:file\\s*=\\s*@([^@]*)@").find(it)?.groupValues?.get(1) }
            m.map = file?.removePrefix("./")
            mats[name] = m
        }
        val obj = StringBuilder("mtllib model.mtl\n")
        var vBase = 0; var tBase = 0; var any = false
        for ((name, body) in blocks(text, "Mesh")) {
            val counts = ints(body, "faceVertexCounts") ?: continue
            val idx = ints(body, "faceVertexIndices") ?: continue
            val pts = tuples(body, "points", 3) ?: continue
            if (counts.sum() != idx.size || pts.isEmpty()) continue
            val st = tuples(body, "primvars:st", 2)
            val stIdx = ints(body, "primvars:st:indices")
            val faceVarying = Regex("primvars:st\\s*=\\s*\\[[^\\]]*\\]\\s*\\(\\s*interpolation\\s*=\\s*\"faceVarying\"").containsMatchIn(body)
            val t = vec(body, "xformOp:translate") ?: floatArrayOf(0f, 0f, 0f)
            val s = vec(body, "xformOp:scale") ?: floatArrayOf(1f, 1f, 1f)
            val mat = Regex("rel\\s+material:binding\\s*=\\s*<([^>]*)>").find(body)?.groupValues?.get(1)?.substringAfterLast('/')
            obj.append("o ").append(name).append('\n')
            if (mat != null && mats.containsKey(mat)) obj.append("usemtl ").append(mat).append('\n')
            for (p in pts) obj.append("v ").append(p[0] * s[0] + t[0]).append(' ').append(p[1] * s[1] + t[1]).append(' ').append(p[2] * s[2] + t[2]).append('\n')
            val nst = st?.size ?: 0
            st?.forEach { obj.append("vt ").append(it[0]).append(' ').append(it[1]).append('\n') }
            var c = 0
            for (n in counts) {
                obj.append('f')
                for (k in 0 until n) {
                    val corner = c + k
                    val vi = idx[corner]
                    val ti = when {
                        st == null -> -1
                        stIdx != null -> stIdx.getOrElse(corner) { -1 }
                        faceVarying -> corner
                        else -> vi
                    }
                    obj.append(' ').append(vBase + vi + 1)
                    if (ti in 0 until nst) obj.append('/').append(tBase + ti + 1)
                }
                obj.append('\n')
                c += n
            }
            vBase += pts.size; tBase += nst; any = true
        }
        if (!any) throw UsdzException(EMPTY)
        val mtl = StringBuilder()
        val maps = ArrayList<String>()
        for (m in mats.values) {
            mtl.append("newmtl ").append(m.name).append('\n').append("Kd ").append(m.color.joinToString(" ")).append('\n')
            m.map?.let { mtl.append("map_Kd ").append(it).append('\n'); maps += it }
        }
        return Triple(obj.toString(), mtl.toString(), maps)
    }

    private fun stripComments(s: String): String {
        val sb = StringBuilder(s.length)
        var inStr = false; var inAsset = false; var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (!inAsset && ch == '"') inStr = !inStr
            if (!inStr && ch == '@') inAsset = !inAsset
            if (!inStr && !inAsset && ch == '#') { while (i < s.length && s[i] != '\n') i++; continue }
            sb.append(ch); i++
        }
        return sb.toString()
    }

    /** `def <type> "ad"` bloklarının (ad, gövde) listesi (iç içe süslü parantezler sayılır). */
    private fun blocks(s: String, type: String): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        val re = Regex("def\\s+$type\\s+\"([^\"]*)\"")
        for (m in re.findAll(s)) {
            val open = s.indexOf('{', m.range.last)
            if (open < 0) continue
            var depth = 0; var j = open
            while (j < s.length) {
                if (s[j] == '{') depth++ else if (s[j] == '}') { depth--; if (depth == 0) break }
                j++
            }
            out += m.groupValues[1] to s.substring(open + 1, j.coerceAtMost(s.length))
        }
        return out
    }

    private fun arrayOf(body: String, name: String): String? {
        val m = Regex("\\b${Regex.escape(name)}\\s*=\\s*\\[").find(body) ?: return null
        val start = m.range.last + 1
        val end = body.indexOf(']', start)
        return if (end < 0) null else body.substring(start, end)
    }

    private fun ints(body: String, name: String): IntArray? =
        arrayOf(body, name)?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.toIntArray()

    private fun tuples(body: String, name: String, n: Int): List<FloatArray>? {
        val a = arrayOf(body, name) ?: return null
        return Regex("\\(([^)]*)\\)").findAll(a).mapNotNull { t ->
            val v = t.groupValues[1].split(',').mapNotNull { it.trim().toFloatOrNull() }
            if (v.size >= n) v.take(n).toFloatArray() else null
        }.toList()
    }

    private fun vec(body: String, name: String): FloatArray? =
        Regex("${Regex.escape(name)}\\s*=\\s*\\(([^)]*)\\)").find(body)?.groupValues?.get(1)?.split(',')?.mapNotNull { it.trim().toFloatOrNull() }?.takeIf { it.size == 3 }?.toFloatArray()

    @Suppress("unused") private fun le(b: ByteArray, o: Int) = ByteBuffer.wrap(b, o, 4).order(ByteOrder.LITTLE_ENDIAN).int
}
