package com.karapp.drawguidance.content.model3d

import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * v56 sürüm 2 (3B Çizim): parça başına kilit, katman, grup ve doku koordinatları; çizgi başına zaman, nokta kalınlıkları (basınç),
 * örtücülük, fırça, düzlem ve katman; malzemede gradyan; sonda katmanlar, son düzlem ve gruplar. Sürüm 1 okunur.
 * Android ve iOS aynı baytları yazar.
 *
 * 3B modelin veritabanında (ve tuvaldeki 3B şeklin verisinde) saklandığı kompakt, kayıpsız ikili biçim: "D3" + sürüm,
 * ardından DEFLATE ile sıkıştırılmış gövde. Ondalıklar ham bitleriyle (kayıpsız), sayılar değişken uzunlukta yazılır.
 */
object Model3DCodec {

    private const val M0: Byte = 'D'.code.toByte()
    private const val M1: Byte = '3'.code.toByte()
    private const val VERSION: Byte = 3

    /** v58 kayıt sürümü: v3 alanı olan çizgi varsa 3, yoksa 2 (eski sürümler v2 kayıtları açmaya devam eder). */
    fun versionOf(model: Model3D): Byte =
        if (model.strokes.any { it.hasV3 } || model.scene.hasV3 || model.layers.any { it.hasV3 } || model.parts.any { hasPaint(it) }) 3 else 2

    private fun hasPaint(p: Part): Boolean = p.material.hasMaps || p.paintLayers.isNotEmpty()

    /** v58 sürüm 3'te çizgi ekinden sonra gelen isteğe bağlı bölümler (etiket baytıyla; okuyucu bilmediğinde durur). */
    private const val SEC_SCENE = 1
    private const val SEC_LAYERS = 2
    /** v59 C4 katman grupları ve maskeleri; zeminde ızgara (eski sürümler bilinmeyen bölümde okumayı bırakır). */
    private const val SEC_LAYERS2 = 3
    private const val SEC_SCENE2 = 4
    /** v59 C5 malzeme dokuları (pürüzlülük, metalik, normal, ortam kapanması) ve boya katmanları (parça sırasıyla). */
    private const val SEC_PAINT = 5

    fun encode(model: Model3D): ByteArray = compress(rawBody(model), versionOf(model))

    /** Sıkıştırılmamış gövde (Android ve iOS'un aynı baytları yazdığını sınamak için). */
    fun rawBody(model: Model3D): ByteArray {
        val w = W()
        w.str(model.id); w.str(model.name)
        val s = model.scene
        w.f(s.light.yaw); w.f(s.light.pitch); w.f(s.light.intensity); w.f(s.light.ambient); w.i(s.light.color)
        w.b(if (s.shadow) 1 else 0); w.b(if (s.edges) 1 else 0); w.i(s.edgeColor); w.i(s.background); w.b(if (s.ground) 1 else 0)
        val c = model.camera
        w.f(c.yaw); w.f(c.pitch); w.f(c.persp); w.f(c.zoom); w.v3(c.target)
        w.u(model.parts.size)
        for (p in model.parts) {
            w.str(p.id); w.str(p.name)
            val prim = p.primitive
            if (prim == null) w.b(0) else {
                w.b(1); w.b(prim.kind.ordinal); w.u(prim.segments); w.u(prim.rings); w.f(prim.top); w.f(prim.thickness)
            }
            w.v3(p.position); w.v3(p.rotation); w.v3(p.scale)
            material(w, p.material)
            w.u(p.faceMaterials.size)
            p.faceMaterials.entries.sortedBy { it.key }.forEach { (f, m) -> w.u(f); material(w, m) }
            w.b((if (p.smooth) 1 else 0) or (if (p.visible) 2 else 0) or (if (p.locked) 4 else 0))
            w.b(p.uv.ordinal)
            w.str(p.layer ?: ""); w.str(p.group ?: "")
            w.u(p.mesh.vertexCount)
            p.mesh.pos.forEach { w.f(it) }
            w.u(p.mesh.faceCount)
            p.mesh.faces.forEach { face -> w.u(face.size); face.forEach { w.u(it) } }
            val uvs = p.mesh.uvs
            if (uvs == null) w.b(0) else { w.b(1); uvs.forEach { uv -> w.u(uv.size); uv.forEach { w.f(it) } } }
        }
        w.u(model.strokes.size)
        for (st in model.strokes) {
            w.str(st.id); w.i(st.color); w.f(st.width); w.u(st.count)
            st.points.forEach { w.f(it) }
            w.i((st.time ushr 32).toInt()); w.i(st.time.toInt())
            w.f(st.opacity); w.b(st.brush); w.str(st.plane ?: ""); w.str(st.layer ?: "")
            val ws = st.widths?.takeIf { it.size == st.count }
            if (ws == null) w.b(0) else { w.b(1); ws.forEach { w.f(it) } }
        }
        w.u(model.layers.size)
        model.layers.forEach { l -> w.str(l.id); w.str(l.name); w.b((if (l.visible) 1 else 0) or (if (l.locked) 2 else 0)) }
        val pl = model.plane
        if (pl == null) w.b(0) else { w.b(1); w.v3(pl.origin); w.v3(pl.u); w.v3(pl.v); w.str(pl.id) }
        w.u(model.groups.size)
        model.groups.forEach { g -> w.str(g.id); w.str(g.name) }
        // v58 sürüm 3: yalnız v3 alanı olan çizgiler (sıra numarasıyla): ön ayar, yön, simetri, tohum, nokta örtücülük ve renkleri
        if (versionOf(model) >= 3) {
            val ext = model.strokes.withIndex().filter { it.value.hasV3 }
            w.u(ext.size)
            for ((i, st) in ext) {
                w.u(i); w.str(st.style ?: ""); w.b(st.facing); w.str(st.sym ?: ""); w.i(st.seed)
                val ops = st.opacities?.takeIf { it.size == st.count }
                val cols = st.colors?.takeIf { it.size == st.count }
                w.b((if (ops != null) 1 else 0) or (if (cols != null) 2 else 0))
                ops?.forEach { w.f(it) }
                cols?.forEach { w.i(it) }
            }
            // v58 B6.1 ek ışıklar ve pozlama
            if (model.scene.hasV3) {
                w.b(SEC_SCENE); w.u(model.scene.lights.size)
                model.scene.lights.forEach { l -> w.f(l.yaw); w.f(l.pitch); w.f(l.intensity); w.i(l.color) }
                w.f(model.scene.exposure)
            }
            // v58 B6.2 katman örtücülüğü ve karışım modu (katman sırasıyla)
            if (model.layers.any { it.hasV3 }) {
                w.b(SEC_LAYERS); w.u(model.layers.size)
                model.layers.forEach { l -> w.f(l.opacity); w.b(l.blend) }
            }
            if (model.layers.any { it.hasV4 }) {
                w.b(SEC_LAYERS2); w.u(model.layers.size)
                model.layers.forEach { l ->
                    w.str(l.parent ?: ""); w.str(l.mask ?: "")
                    w.b((if (l.isGroup) 1 else 0) or (if (l.clip) 2 else 0) or (if (l.isMask) 4 else 0))
                }
            }
            if (model.scene.floorGrid) { w.b(SEC_SCENE2); w.b(1) }
            val painted = model.parts.withIndex().filter { hasPaint(it.value) }
            if (painted.isNotEmpty()) {
                w.b(SEC_PAINT); w.u(painted.size)
                for ((i, p) in painted) {
                    w.u(i)
                    val m = p.material
                    w.str(m.roughnessMap ?: ""); w.str(m.metallicMap ?: ""); w.str(m.normalMap ?: ""); w.str(m.aoMap ?: "")
                    w.u(p.paintLayers.size)
                    for (l in p.paintLayers) {
                        w.str(l.id); w.str(l.name); w.b(if (l.visible) 1 else 0); w.f(l.opacity)
                        w.str(l.color ?: ""); w.str(l.rough ?: ""); w.str(l.metal ?: "")
                    }
                }
            }
        }
        return w.bytes()
    }

    fun decode(data: ByteArray): Model3D {
        require(data.size >= 3 && data[0] == M0 && data[1] == M1) { "3B model verisi değil" }
        val version = data[2].toInt()
        require(version in 1..VERSION) { "Desteklenmeyen 3B model sürümü: ${data[2]}" }
        val v2 = version >= 2
        val r = R(inflate(data, 3))
        val id = r.str(); val name = r.str()
        val light = Light(r.f(), r.f(), r.f(), r.f(), r.i())
        val shadow = r.b() == 1; val edges = r.b() == 1; val edgeColor = r.i(); val bg = r.i(); val ground = r.b() == 1
        val camera = Camera3(r.f(), r.f(), r.f(), r.f(), r.v3())
        var parts = List(r.u()) {
            val pid = r.str(); val pname = r.str()
            val prim = if (r.b() == 1) {
                PrimitiveSpec(PrimitiveKind.entries.getOrElse(r.b()) { PrimitiveKind.CUBE }, r.u(), r.u(), r.f(), r.f())
            } else null
            val pos = r.v3(); val rot = r.v3(); val scale = r.v3()
            val mat = material(r, v2)
            val faceMats = HashMap<Int, Material>()
            repeat(r.u()) { faceMats[r.u()] = material(r, v2) }
            val flags = r.b()
            val uv = UvMode.entries.getOrElse(r.b()) { UvMode.BOX }
            val layer = if (v2) r.str().ifEmpty { null } else null
            val group = if (v2) r.str().ifEmpty { null } else null
            val nv = r.u()
            val p = FloatArray(nv * 3) { r.f() }
            val faces = Array(r.u()) { IntArray(r.u()) { r.u() } }
            val uvs = if (v2 && r.b() == 1) Array(faces.size) { FloatArray(r.u()) { r.f() } } else null
            Part(pid, pname, Mesh(p, faces, uvs), prim, pos, rot, scale, mat, faceMats, smooth = flags and 1 != 0, uv = uv, visible = flags and 2 != 0,
                group = group, locked = flags and 4 != 0, layer = layer)
        }
        val strokes = MutableList(r.u()) {
            val sid = r.str(); val color = r.i(); val width = r.f(); val n = r.u()
            val pts = FloatArray(n * 3) { r.f() }
            if (!v2) Stroke3(sid, pts, color, width) else {
                val time = (r.i().toLong() shl 32) or (r.i().toLong() and 0xFFFFFFFFL)
                val opacity = r.f(); val brush = r.b(); val plane = r.str().ifEmpty { null }; val layer = r.str().ifEmpty { null }
                val widths = if (r.b() == 1) FloatArray(n) { r.f() } else null
                Stroke3(sid, pts, color, width, time, widths, opacity, brush, plane, layer)
            }
        }
        var layers = emptyList<Layer3>(); var plane: Plane3? = null; var groups = emptyList<Group3>()
        if (v2) {
            layers = List(r.u()) { val lid = r.str(); val ln = r.str(); val f = r.b(); Layer3(lid, ln, f and 1 != 0, f and 2 != 0) }
            if (r.b() == 1) plane = Plane3(r.v3(), r.v3(), r.v3(), r.str())
            groups = List(r.u()) { Group3(r.str(), r.str()) }
        }
        if (version >= 3) {
            repeat(r.u()) {
                val i = r.u()
                val style = r.str().ifEmpty { null }; val facing = r.b(); val sym = r.str().ifEmpty { null }; val seed = r.i()
                val flags = r.b()
                val n = strokes.getOrNull(i)?.count ?: throw IllegalArgumentException("Geçersiz çizgi sırası: $i")
                val ops = if (flags and 1 != 0) FloatArray(n) { r.f() } else null
                val cols = if (flags and 2 != 0) IntArray(n) { r.i() } else null
                strokes[i] = strokes[i].copy(style = style, opacities = ops, colors = cols, facing = facing, sym = sym, seed = seed)
            }
        }
        var extra = emptyList<Light>(); var exposure = 1f; var floorGrid = false
        if (version >= 3) {
            loop@ while (r.hasMore) {
                when (r.b()) {
                    SEC_SCENE -> {
                        extra = List(r.u()) { Light(r.f(), r.f(), r.f(), 0f, r.i()) }
                        exposure = r.f()
                    }
                    SEC_LAYERS -> {
                        val n = r.u()
                        val ext = List(n) { r.f() to r.b() }
                        layers = layers.mapIndexed { i, l -> ext.getOrNull(i)?.let { (o, b) -> l.copy(opacity = o, blend = b) } ?: l }
                    }
                    SEC_LAYERS2 -> {
                        val n = r.u()
                        val ext = List(n) { Triple(r.str().ifEmpty { null }, r.str().ifEmpty { null }, r.b()) }
                        layers = layers.mapIndexed { i, l ->
                            ext.getOrNull(i)?.let { (pa, mk, f) -> l.copy(parent = pa, mask = mk, isGroup = f and 1 != 0, clip = f and 2 != 0, isMask = f and 4 != 0) } ?: l
                        }
                    }
                    SEC_SCENE2 -> floorGrid = r.b() and 1 != 0
                    SEC_PAINT -> {
                        val list = parts.toMutableList()
                        repeat(r.u()) {
                            val i = r.u()
                            fun s() = r.str().ifEmpty { null }
                            val rm = s(); val mm = s(); val nm = s(); val am = s()
                            val layers = List(r.u()) {
                                val id = r.str(); val name = r.str(); val vis = r.b() == 1; val op = r.f()
                                PaintLayer3(id, name, vis, op, s(), s(), s())
                            }
                            if (i in list.indices) {
                                val p = list[i]
                                list[i] = p.copy(material = p.material.copy(roughnessMap = rm, metallicMap = mm, normalMap = nm, aoMap = am), paintLayers = layers)
                            }
                        }
                        parts = list
                    }
                    else -> break@loop
                }
            }
        }
        return Model3D(id, name, parts, strokes, SceneSettings(light, shadow, edges, edgeColor, bg, ground, extra, exposure, floorGrid), camera, groups, layers, plane)
    }

    private fun material(w: W, m: Material) {
        w.i(m.color); w.str(m.texture ?: ""); w.f(m.textureScale); w.f(m.opacity); w.b(m.kind.ordinal); w.f(m.shine)
        val g = m.gradient
        if (g == null) w.b(0) else { w.b(1); w.i(g); w.b(m.gradientAxis) }
    }

    private fun material(r: R, v2: Boolean): Material {
        val color = r.i(); val tex = r.str().ifEmpty { null }; val scale = r.f(); val opacity = r.f()
        val kind = MaterialKind.entries.getOrElse(r.b()) { MaterialKind.PLASTIC }
        val shine = r.f()
        var gradient: Int? = null; var axis = 1
        if (v2 && r.b() == 1) { gradient = r.i(); axis = r.b() }
        return Material(color, tex, scale, opacity, kind, shine, gradient, axis)
    }

    private fun compress(body: ByteArray, version: Byte): ByteArray {
        val d = Deflater(Deflater.BEST_COMPRESSION, true)
        try {
            d.setInput(body); d.finish()
            val out = ByteArrayOutputStream(body.size / 2 + 16)
            out.write(byteArrayOf(M0, M1, version))
            val buf = ByteArray(8192)
            while (!d.finished()) out.write(buf, 0, d.deflate(buf))
            return out.toByteArray()
        } finally { d.end() }
    }

    private fun inflate(data: ByteArray, offset: Int): ByteArray {
        val inf = Inflater(true)
        try {
            inf.setInput(data, offset, data.size - offset)
            val out = ByteArrayOutputStream(data.size * 4)
            val buf = ByteArray(8192)
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        } finally { inf.end() }
    }

    private class W {
        private val o = ByteArrayOutputStream()
        fun b(v: Int) = o.write(v and 0xFF)
        fun i(v: Int) { b(v shr 24); b(v shr 16); b(v shr 8); b(v) }
        fun f(v: Float) = i(v.toRawBits())
        fun v3(v: V3) { f(v.x); f(v.y); f(v.z) }
        fun u(value: Int) {
            var v = value.toLong() and 0xFFFFFFFFL
            while (v and 0x7FL.inv() != 0L) { b(((v and 0x7F) or 0x80).toInt()); v = v ushr 7 }
            b(v.toInt())
        }
        fun str(s: String) { val bytes = s.toByteArray(Charsets.UTF_8); u(bytes.size); o.write(bytes) }
        fun bytes(): ByteArray = o.toByteArray()
    }

    private class R(private val d: ByteArray) {
        private var p = 0
        val hasMore: Boolean get() = p < d.size
        fun b(): Int = d[p++].toInt() and 0xFF
        fun i(): Int = (b() shl 24) or (b() shl 16) or (b() shl 8) or b()
        fun f(): Float = Float.fromBits(i())
        fun v3() = V3(f(), f(), f())
        fun u(): Int {
            var shift = 0; var result = 0L
            while (true) {
                val x = b()
                result = result or ((x and 0x7F).toLong() shl shift)
                if (x and 0x80 == 0) return result.toInt()
                shift += 7
            }
        }
        fun str(): String { val n = u(); val s = String(d, p, n, Charsets.UTF_8); p += n; return s }
    }
}
