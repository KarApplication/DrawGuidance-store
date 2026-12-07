package com.karapp.drawguidance.content.model3d

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * v59 C5 modelin boya katmanı: renk dokusu (ARGB; saydam yer boyanmamış), pürüzlülük ve metalik dokuları (R kanalı
 * değer, alfa kapsama). Dokular kimlikle saklanır (yaz-kopyala, geri alma model geçmişiyle).
 */
data class PaintLayer3(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val color: String? = null,
    val rough: String? = null,
    val metal: String? = null,
)

/**
 * v59 C5 boya katmanları ve modele boyamanın yardımcıları (Swift `PaintLayers3` ile aynı sonuç): katmanları düz dokulara
 * indirme, kanal başına damgalama, dikişte kesintisiz boyama (3B yarıçapta komşu yüzlere taşıma ve kenar taşırma),
 * fotoğraf yansıtma ve doku ayarları.
 */
object PaintLayers3 {
    const val CHANNEL_COLOR = 0
    const val CHANNEL_ROUGH = 1
    const val CHANNEL_METAL = 2
    /** Birleştirilmiş dokuların kimlik öneki (önbellekte; kaydedilmez). */
    const val COMP = "comp:"

    private val cache = object : LinkedHashMap<String, Texture>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Texture>?): Boolean = size > 48
    }

    /** Birleştirilmiş doku (çizicinin doku aramasında önce buna bakılır). */
    fun cached(id: String): Texture? = if (id.startsWith(COMP)) synchronized(cache) { cache[id] } else null

    /** Model bu çizimde düzleştirilecek mi (boya katmanı var). */
    fun needsFlatten(model: Model3D): Boolean = model.parts.any { p -> p.paintLayers.any { it.visible } }

    /** Bütün parçaların boya katmanları düzleştirilmiş kopya (katmansız parça aynen). */
    fun flattenModel(model: Model3D, textures: (String) -> Texture?): Model3D =
        if (!needsFlatten(model)) model else model.copy(parts = model.parts.map { flatten(it, textures) })

    /**
     * Parçanın boya katmanlarını malzemeye indirir: renk (taban doku ya da malzeme rengi üstüne katmanlar), pürüzlülük ve
     * metalik (katmanlardan biri o kanalı boyadıysa doku). Sonuç önbellekte; anahtar doku kimliklerinden.
     */
    fun flatten(part: Part, textures: (String) -> Texture?): Part {
        val layers = part.paintLayers.filter { it.visible && it.opacity > 0f }
        if (layers.isEmpty()) return if (part.paintLayers.isEmpty()) part else part.copy(paintLayers = emptyList())
        val mat = part.material
        val base = mat.texture?.let { textures(it) }
        val first = layers.firstNotNullOfOrNull { l -> listOfNotNull(l.color, l.rough, l.metal).firstNotNullOfOrNull { textures(it) } }
        val w = base?.w ?: first?.w ?: UvPaint.DEFAULT_SIZE
        val h = base?.h ?: first?.h ?: UvPaint.DEFAULT_SIZE
        val sig = buildString {
            append(mat.texture).append('|').append(mat.color).append('|').append(mat.roughnessMap).append('|').append(mat.metallicMap)
            append('|').append(mat.shine).append('|').append(mat.kind).append('|').append(w).append('x').append(h)
            for (l in layers) append('|').append(l.color).append(',').append(l.rough).append(',').append(l.metal).append(',').append(l.opacity)
        }
        val key = sig.hashCode().toUInt().toString(16) + sig.length.toString(16)
        val cId = "${COMP}c.$key"; val rId = "${COMP}r.$key"; val mId = "${COMP}m.$key"
        val anyRough = layers.any { it.rough != null }; val anyMetal = layers.any { it.metal != null }
        synchronized(cache) {
            if (cache[cId] == null) {
                // Renk
                val c = if (base != null) resample(base, w, h) else IntArray(w * h) { mat.color or (0xFF shl 24) }
                for (l in layers) l.color?.let { textures(it) }?.let { t -> over(c, resample(t, w, h), l.opacity) }
                cache[cId] = Texture(w, h, c)
                // Pürüzlülük ve metalik (taban: malzemenin dokusu ya da sabit değeri)
                if (anyRough) {
                    val r = mat.roughnessMap?.let { textures(it) }?.let { resample(it, w, h) } ?: IntArray(w * h) { gray(1f - mat.shine) }
                    for (l in layers) l.rough?.let { textures(it) }?.let { t -> overGray(r, resample(t, w, h), l.opacity) }
                    cache[rId] = Texture(w, h, r)
                }
                if (anyMetal) {
                    val m = mat.metallicMap?.let { textures(it) }?.let { resample(it, w, h) } ?: IntArray(w * h) { gray(if (mat.kind == MaterialKind.METAL) 1f else 0f) }
                    for (l in layers) l.metal?.let { textures(it) }?.let { t -> overGray(m, resample(t, w, h), l.opacity) }
                    cache[mId] = Texture(w, h, m)
                }
            }
        }
        return part.copy(
            paintLayers = emptyList(),
            material = mat.copy(
                texture = cId, textureScale = 1f,
                roughnessMap = if (anyRough) rId else mat.roughnessMap,
                metallicMap = if (anyMetal) mId else mat.metallicMap,
            ),
        )
    }

    fun gray(v: Float): Int { val g = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt(); return (0xFF shl 24) or (g shl 16) or (g shl 8) or g }

    /** En yakın komşuyla yeniden boyutlandırma (aynı boyutta kopyasız). */
    fun resample(t: Texture, w: Int, h: Int): IntArray {
        if (t.w == w && t.h == h) return t.px.copyOf()
        return IntArray(w * h) { i -> val x = (i % w) * t.w / w; val y = (i / w) * t.h / h; t.px[y * t.w + x] }
    }

    /** [dst] üstüne [src] (önçarpımsız ARGB) katman örtücülüğüyle; sonuç opak kalır. */
    private fun over(dst: IntArray, src: IntArray, opacity: Float) {
        for (i in dst.indices) {
            val s = src[i]
            val a = (s ushr 24) / 255f * opacity
            if (a <= 0f) continue
            val d = dst[i]
            fun ch(sh: Int): Int = ((d shr sh and 0xFF) + ((s shr sh and 0xFF) - (d shr sh and 0xFF)) * a + 0.5f).toInt().coerceIn(0, 255)
            dst[i] = (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }

    /** Gri kanal (R) bindirme. */
    private fun overGray(dst: IntArray, src: IntArray, opacity: Float) {
        for (i in dst.indices) {
            val s = src[i]
            val a = (s ushr 24) / 255f * opacity
            if (a <= 0f) continue
            val d = dst[i] shr 16 and 0xFF
            val v = (d + ((s shr 16 and 0xFF) - d) * a + 0.5f).toInt().coerceIn(0, 255)
            dst[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
    }

    /**
     * Kanal damgası: renk kanalında renk, pürüzlülük/metalik kanalında gri değer ([value] 0..1) boyanır; katman dokusu
     * saydam başlar, damga alfayı artırır (kapsama).
     */
    fun stampLayer(t: Texture, u: Float, v: Float, radius: Float, color: Int, opacity: Float, hardness: Float = 0.6f, clip: BooleanArray? = null) {
        val cx = u * t.w; val cy = v * t.h
        val r = max(radius, 0.5f)
        val x0 = max(0, floor(cx - r).toInt()); val x1 = min(t.w - 1, floor(cx + r).toInt())
        val y0 = max(0, floor(cy - r).toInt()); val y1 = min(t.h - 1, floor(cy + r).toInt())
        val inner = r * hardness.coerceIn(0f, 0.99f)
        for (y in y0..y1) for (x in x0..x1) {
            val i = y * t.w + x
            if (clip != null && !clip[i]) continue
            val d = sqrt((x + 0.5f - cx) * (x + 0.5f - cx) + (y + 0.5f - cy) * (y + 0.5f - cy))
            if (d > r) continue
            val k = if (d <= inner) 1f else 1f - (d - inner) / (r - inner)
            val a = (k * opacity).coerceIn(0f, 1f)
            if (a <= 0f) continue
            val dst = t.px[i]
            val da = (dst ushr 24) / 255f
            val oa = a + da * (1f - a)
            fun ch(sh: Int): Int = if (oa <= 1e-6f) 0 else (((color shr sh and 0xFF) * a + (dst shr sh and 0xFF) * da * (1f - a)) / oa + 0.5f).toInt().coerceIn(0, 255)
            t.px[i] = ((oa * 255f + 0.5f).toInt().coerceIn(0, 255) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }

    // ------------------------------------------------------------------------------------------ dikişte kesintisiz boyama

    /** Yüzün doku üçgenlerinin kapladığı dokular (her yüzün kendi adası). */
    fun faceMask(mesh: Mesh, face: Int, w: Int, h: Int): BooleanArray {
        val out = BooleanArray(w * h)
        val uv = mesh.uvs?.getOrNull(face) ?: return out
        val tris = mesh.triangles[face]
        var k = 0
        while (k + 2 < tris.size) {
            fillUvTri(out, w, h, uv, tris[k], tris[k + 1], tris[k + 2], 1.5f)
            k += 3
        }
        return out
    }

    /** Bütün yüzlerin doku kapsaması (taşırma için). */
    fun coverage(mesh: Mesh, w: Int, h: Int): BooleanArray {
        val out = BooleanArray(w * h)
        val uvs = mesh.uvs ?: return out
        for (f in 0 until mesh.faceCount) {
            val tris = mesh.triangles[f]
            var k = 0
            while (k + 2 < tris.size) { fillUvTri(out, w, h, uvs[f], tris[k], tris[k + 1], tris[k + 2], 0f); k += 3 }
        }
        return out
    }

    /** Doku üçgenini maskeye doldurur; [grow] piksel kadar genişletilmiş (kenardaki yarım pikseller için). */
    private fun fillUvTri(out: BooleanArray, w: Int, h: Int, uv: FloatArray, a: Int, b: Int, c: Int, grow: Float) {
        val x0 = uv[2 * a] * w; val y0 = uv[2 * a + 1] * h
        val x1 = uv[2 * b] * w; val y1 = uv[2 * b + 1] * h
        val x2 = uv[2 * c] * w; val y2 = uv[2 * c + 1] * h
        val area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if (abs(area) < 1e-9f) return
        val sign = if (area < 0f) -1f else 1f
        val minX = max(0, floor(min(x0, min(x1, x2)) - grow).toInt()); val maxX = min(w - 1, floor(max(x0, max(x1, x2)) + grow).toInt())
        val minY = max(0, floor(min(y0, min(y1, y2)) - grow).toInt()); val maxY = min(h - 1, floor(max(y0, max(y1, y2)) + grow).toInt())
        fun edge(ax: Float, ay: Float, bx: Float, by: Float, px: Float, py: Float): Float {
            val len = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).coerceAtLeast(1e-6f)
            return ((bx - ax) * (py - ay) - (by - ay) * (px - ax)) * sign / len
        }
        for (y in minY..maxY) for (x in minX..maxX) {
            val px = x + 0.5f; val py = y + 0.5f
            if (edge(x0, y0, x1, y1, px, py) >= -grow && edge(x1, y1, x2, y2, px, py) >= -grow && edge(x2, y2, x0, y0, px, py) >= -grow) out[y * w + x] = true
        }
    }

    /**
     * Kenar taşırma: kapsanmayan dokular [px] adımda komşu kapsanan dokuların ortalamasıyla doldurulur (doku süzgecinde
     * dikiş çizgisi görünmez).
     */
    fun dilate(t: Texture, covered: BooleanArray, px: Int = 3) {
        val w = t.w; val h = t.h
        val cov = covered.copyOf()
        repeat(px) {
            val add = ArrayList<Pair<Int, Int>>()
            for (y in 0 until h) for (x in 0 until w) {
                val i = y * w + x
                if (cov[i]) continue
                var r = 0; var g = 0; var b = 0; var a = 0; var n = 0
                for (dy in -1..1) for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val xx = x + dx; val yy = y + dy
                    if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue
                    val j = yy * w + xx
                    if (!cov[j]) continue
                    val c = t.px[j]
                    a += c ushr 24; r += c shr 16 and 0xFF; g += c shr 8 and 0xFF; b += c and 0xFF; n++
                }
                if (n > 0) add += i to (((a / n) shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n))
            }
            if (add.isEmpty()) return
            for ((i, c) in add) { t.px[i] = c; cov[i] = true }
        }
    }

    /**
     * 3B yarıçapta boyama: dünya noktası [p] çevresinde [worldRadius] içindeki her yüze, yüzün kendi doku koordinatıyla
     * damga (yüzün adasıyla kırpılır). Kenara yakın fırça komşu yüze kesintisiz geçer. Damgalanan yüz sayısı.
     */
    fun stampWorld(part: Part, tex: Texture, p: V3, worldRadius: Float, color: Int, opacity: Float, hardness: Float, masks: HashMap<Int, BooleanArray>): Int {
        val mesh = part.mesh
        if (mesh.uvs == null) return 0
        val t = Transform3.of(part)
        // Köşeler dünya uzayında (ağırlıklar afin dönüşümde değişmez; doku koordinatı aynı)
        val world = Array(mesh.vertexCount) { t.apply(mesh.vertex(it)) }
        var n = 0
        for (f in 0 until mesh.faceCount) {
            val face = mesh.faces[f]
            if (face.size < 3) continue
            val a = world[face[0]]; val b = world[face[1]]; val c = world[face[2]]
            val cr = (b - a) cross (c - a)
            if (cr.length < 1e-12f) continue
            val nrm = cr.normalized()
            val dist = (p - a) dot nrm
            if (abs(dist) > worldRadius) continue
            val q = p - nrm * dist
            var near = Float.MAX_VALUE
            for (k in face.indices) near = min(near, segDist(q, world[face[k]], world[face[(k + 1) % face.size]]))
            if (!pointInFace(world, face, q, nrm) && near > worldRadius) continue
            val uv = uvOnPlane(mesh, f, q) { world[it] } ?: continue
            val k = UvPaint.texelsPerUnit(part, f, tex.w, tex.h)
            val rr = sqrt(max(0f, worldRadius * worldRadius - dist * dist)) * k
            if (rr < 0.3f) continue
            val mask = masks.getOrPut(f) { faceMask(mesh, f, tex.w, tex.h) }
            stampLayer(tex, uv[0], uv[1], rr, color, opacity, hardness, mask)
            n++
        }
        return n
    }

    private fun segDist(p: V3, a: V3, b: V3): Float {
        val ab = b - a
        val t = (((p - a) dot ab) / (ab dot ab).coerceAtLeast(1e-12f)).coerceIn(0f, 1f)
        return (p - (a + ab * t)).length
    }

    private fun pointInFace(world: Array<V3>, face: IntArray, q: V3, nrm: V3): Boolean {
        for (k in face.indices) {
            val a = world[face[k]]; val b = world[face[(k + 1) % face.size]]
            if ((((b - a) cross (q - a)) dot nrm) < -1e-6f) return false
        }
        return true
    }

    /** Yüz düzlemindeki noktanın doku koordinatı (içeren üçgenden; dışarıda ilk üçgenden doğrusal uzanır). */
    fun uvOnPlane(mesh: Mesh, f: Int, q: V3, vertex: (Int) -> V3 = { mesh.vertex(it) }): FloatArray? {
        val uv = mesh.uvs?.getOrNull(f) ?: return null
        val face = mesh.faces[f]
        val tris = mesh.triangles[f]
        var best = 0
        var k = 0
        while (k + 2 < tris.size) {
            val w = UvPaint.barycentric(q, vertex(face[tris[k]]), vertex(face[tris[k + 1]]), vertex(face[tris[k + 2]]))
            if (w[0] >= -1e-4f && w[1] >= -1e-4f && w[2] >= -1e-4f) { best = k; break }
            k += 3
        }
        val ia = tris[best]; val ib = tris[best + 1]; val ic = tris[best + 2]
        val w = UvPaint.barycentric(q, vertex(face[ia]), vertex(face[ib]), vertex(face[ic]))
        return floatArrayOf(
            w[0] * uv[2 * ia] + w[1] * uv[2 * ib] + w[2] * uv[2 * ic],
            w[0] * uv[2 * ia + 1] + w[1] * uv[2 * ib + 1] + w[2] * uv[2 * ic + 1],
        )
    }

    // ------------------------------------------------------------------------------------------ fotoğraf yansıtma

    /**
     * Fotoğrafın ekrandaki yerleşimi: merkez (ekran oranı 0..1), ölçek (ekran genişliğine göre), döndürme (derece),
     * eğme (yatay, −1..1), örtücülük.
     */
    data class Placement(val cx: Float = 0.5f, val cy: Float = 0.5f, val scale: Float = 0.6f, val rotation: Float = 0f, val skew: Float = 0f, val opacity: Float = 1f)

    /**
     * Fotoğrafı kameradan parçanın dokusuna yansıtır: dokunun her pikseli dünyaya, oradan ekrana çevrilir; o ekran
     * noktasında görünen yüz bu parçanın bu yüzüyse (derinlik çerçevesi) fotoğraftan örnek alınır. Boyanan doku sayısı.
     */
    fun project(model: Model3D, view: View3, frame: Frame, partIndex: Int, tex: Texture, photo: Texture, place: Placement): Int {
        val part = model.parts[partIndex]
        val mesh = part.mesh
        val uvs = mesh.uvs ?: return 0
        val t = Transform3.of(part)
        val w = tex.w; val h = tex.h
        val sw = view.width.toFloat(); val sh = view.height.toFloat()
        // Ekran → fotoğraf: ters (ötele, döndür, eğ, ölçekle)
        val pw = place.scale * sw; val ph = pw * photo.h / photo.w
        val rad = Math.toRadians(place.rotation.toDouble())
        val cs = kotlin.math.cos(rad).toFloat(); val sn = kotlin.math.sin(rad).toFloat()
        val s = FloatArray(4)
        var n = 0
        val out = FloatArray(3)
        for (f in 0 until mesh.faceCount) {
            val face = mesh.faces[f]
            val uv = uvs[f]
            val tris = mesh.triangles[f]
            var k = 0
            while (k + 2 < tris.size) {
                val ia = tris[k]; val ib = tris[k + 1]; val ic = tris[k + 2]
                k += 3
                val ax = uv[2 * ia] * w; val ay = uv[2 * ia + 1] * h
                val bx = uv[2 * ib] * w; val by = uv[2 * ib + 1] * h
                val cx = uv[2 * ic] * w; val cy = uv[2 * ic + 1] * h
                val area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
                if (abs(area) < 1e-9f) continue
                val pa = mesh.vertex(face[ia]); val pb = mesh.vertex(face[ib]); val pc = mesh.vertex(face[ic])
                val x0 = max(0, floor(min(ax, min(bx, cx))).toInt()); val x1 = min(w - 1, floor(max(ax, max(bx, cx))).toInt())
                val y0 = max(0, floor(min(ay, min(by, cy))).toInt()); val y1 = min(h - 1, floor(max(ay, max(by, cy))).toInt())
                for (y in y0..y1) for (x in x0..x1) {
                    val px = x + 0.5f; val py = y + 0.5f
                    val w0 = ((bx - px) * (cy - py) - (cx - px) * (by - py)) / area
                    val w1 = ((cx - px) * (ay - py) - (ax - px) * (cy - py)) / area
                    val w2 = 1f - w0 - w1
                    if (w0 < -1e-4f || w1 < -1e-4f || w2 < -1e-4f) continue
                    val lx = pa.x * w0 + pb.x * w1 + pc.x * w2; val ly = pa.y * w0 + pb.y * w1 + pc.y * w2; val lz = pa.z * w0 + pb.z * w1 + pc.z * w2
                    t.apply(lx, ly, lz, out, 0)
                    view.project(out[0], out[1], out[2], s)
                    if (s[3] <= 0f) continue
                    val sx = s[0]; val sy = s[1]
                    if (!frameShows(frame, view, sx, sy, partIndex + 1, f)) continue
                    // Fotoğraf koordinatı
                    val dx = sx - place.cx * sw; val dy = sy - place.cy * sh
                    val rx = dx * cs + dy * sn; val ry = -dx * sn + dy * cs
                    val ux = (rx - place.skew * ry) / pw + 0.5f; val uy = ry / ph + 0.5f
                    if (ux < 0f || uy < 0f || ux >= 1f || uy >= 1f) continue
                    val c = photo.px[(uy * photo.h).toInt().coerceIn(0, photo.h - 1) * photo.w + (ux * photo.w).toInt().coerceIn(0, photo.w - 1)]
                    val a = (c ushr 24) / 255f * place.opacity
                    if (a <= 0f) continue
                    val i = y * w + x
                    val d = tex.px[i]
                    fun ch(sh2: Int): Int = ((d shr sh2 and 0xFF) + ((c shr sh2 and 0xFF) - (d shr sh2 and 0xFF)) * a + 0.5f).toInt().coerceIn(0, 255)
                    tex.px[i] = (max(d ushr 24, (a * 255f).toInt()) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
                    n++
                }
            }
        }
        return n
    }

    /** Çerçevede ([frame], [view] boyutunda) o noktada görünen parça ve yüz bu mu (komşu piksellerden biri yeter). */
    private fun frameShows(frame: Frame, view: View3, sx: Float, sy: Float, pid: Int, fid: Int): Boolean {
        val kx = frame.width / view.width.toFloat(); val ky = frame.height / view.height.toFloat()
        val x = (sx * kx).toInt(); val y = (sy * ky).toInt()
        for (dy in -1..1) for (dx in -1..1) {
            val xx = x + dx; val yy = y + dy
            if (xx < 0 || yy < 0 || xx >= frame.width || yy >= frame.height) continue
            val i = yy * frame.width + xx
            if (frame.part[i] == pid && frame.face[i] == fid) return true
        }
        return false
    }

    // ------------------------------------------------------------------------------------------ doku ayarları

    /**
     * v59 C5 doku ayarları: ton (−180..180°), doygunluk ve açıklık (−1..1), renk dengesi (gölge, orta, parlak tonlarda
     * R/G/B kayması, −1..1) ve eğri (siyah, orta, beyaz noktaları 0..1). Alfa korunur.
     */
    data class Adjust(
        val hue: Float = 0f,
        val saturation: Float = 0f,
        val lightness: Float = 0f,
        val shadows: FloatArray = FloatArray(3),
        val midtones: FloatArray = FloatArray(3),
        val highlights: FloatArray = FloatArray(3),
        val curveBlack: Float = 0f,
        val curveMid: Float = 0.5f,
        val curveWhite: Float = 1f,
    ) {
        val isIdentity: Boolean
            get() = hue == 0f && saturation == 0f && lightness == 0f && shadows.all { it == 0f } && midtones.all { it == 0f } &&
                highlights.all { it == 0f } && curveBlack == 0f && curveMid == 0.5f && curveWhite == 1f

        override fun equals(other: Any?): Boolean = other is Adjust && hue == other.hue && saturation == other.saturation &&
            lightness == other.lightness && shadows.contentEquals(other.shadows) && midtones.contentEquals(other.midtones) &&
            highlights.contentEquals(other.highlights) && curveBlack == other.curveBlack && curveMid == other.curveMid && curveWhite == other.curveWhite

        override fun hashCode(): Int = listOf(hue, saturation, lightness, shadows.toList(), midtones.toList(), highlights.toList(), curveBlack, curveMid, curveWhite).hashCode()
    }

    /** Eğri: siyah/beyaz noktalarıyla aralık, orta noktayla gama (orta 0,5 → doğrusal). */
    fun curveLut(a: Adjust): FloatArray {
        val b = a.curveBlack.coerceIn(0f, 0.95f); val wh = a.curveWhite.coerceIn(b + 0.05f, 1f)
        val mid = a.curveMid.coerceIn(0.05f, 0.95f)
        val gamma = (kotlin.math.ln(0.5) / kotlin.math.ln(mid.toDouble())).toFloat()
        return FloatArray(256) { i -> (((i / 255f - b) / (wh - b)).coerceIn(0f, 1f)).toDouble().pow(gamma.toDouble()).toFloat() }
    }

    private fun Double.pow(e: Double) = Math.pow(this, e)

    fun adjust(src: Texture, a: Adjust): Texture {
        if (a.isIdentity) return Texture(src.w, src.h, src.px.copyOf())
        val lut = curveLut(a)
        val hsv = FloatArray(3)
        val out = IntArray(src.px.size) { i ->
            val c = src.px[i]
            var r = (c shr 16 and 0xFF) / 255f; var g = (c shr 8 and 0xFF) / 255f; var b = (c and 0xFF) / 255f
            // Ton, doygunluk, açıklık (HSV'de; Dynamics3 ile aynı dönüşüm)
            if (a.hue != 0f || a.saturation != 0f || a.lightness != 0f) {
                val v0 = Dynamics3.rgbToHsv(c)
                hsv[0] = ((v0[0] + a.hue / 360f) % 1f + 1f) % 1f
                hsv[1] = (v0[1] * (1f + a.saturation)).coerceIn(0f, 1f)
                hsv[2] = (v0[2] + a.lightness * (if (a.lightness > 0) 1f - v0[2] else v0[2])).coerceIn(0f, 1f)
                val rgb = Dynamics3.hsvToRgb(hsv[0], hsv[1], hsv[2], 0xFF)
                r = (rgb shr 16 and 0xFF) / 255f; g = (rgb shr 8 and 0xFF) / 255f; b = (rgb and 0xFF) / 255f
            }
            // Renk dengesi: parlaklığa göre ağırlıklı gölge/orta/parlak kayması
            val l = 0.3f * r + 0.59f * g + 0.11f * b
            val ws = (1f - l * 2f).coerceIn(0f, 1f); val wh = (l * 2f - 1f).coerceIn(0f, 1f); val wm = 1f - ws - wh
            r += 0.25f * (a.shadows[0] * ws + a.midtones[0] * wm + a.highlights[0] * wh)
            g += 0.25f * (a.shadows[1] * ws + a.midtones[1] * wm + a.highlights[1] * wh)
            b += 0.25f * (a.shadows[2] * ws + a.midtones[2] * wm + a.highlights[2] * wh)
            fun q(v: Float): Int = (lut[(v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()] * 255f + 0.5f).toInt().coerceIn(0, 255)
            (c and 0xFF000000.toInt()) or (q(r) shl 16) or (q(g) shl 8) or q(b)
        }
        return Texture(src.w, src.h, out)
    }
}
