package com.karapp.drawguidance.content.model3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * v59 C7 3B Çizim'in tek örnek çizimi: "Büyü köşesi". Procreate'in 3B boyamasıyla yapılmış profesyonel el boyaması
 * sahneler (yuvarlak taban üstünde kazan, iksir şişeleri, etçil bitki, süpürge) örnek alınarak bizim araçlarımızla
 * özgün olarak çizildi: döndürülmüş profillerden cisimler, düzlem dolguları, v58 fırça ön ayarlarıyla çizgiler, dairesel
 * simetri grupları, ışık stüdyosu (sıcak ana ışık, kazandan yeşil ve arkadan mor ışık).
 *
 * Yalnız 3B Çizim ekranından (⋮ › Örnek çizim) ve 3B Çizimlerim'den açılır; "3B çizim oluştur" penceresinde yoktur.
 * İçerik sabittir: iOS aynı çizimi `sketch3-example.d3` dosyasından okur (Android testi dosyanın güncel olduğunu
 * denetler), böylece iki platformda bayt bayt aynıdır.
 */
object Sketch3Example {

    const val ID = "example-witch-corner"
    const val NAME_KEY = "v59_example_name"
    /** İçerik sürümü (değişince 3B Çizimlerim'deki örnek ve iOS verisi yenilenir). */
    const val VERSION = 1

    /** Katman kimlikleri (adları `v59_ex_layer_<kimlik>`). */
    const val L_BASE = "base"
    const val L_CAULDRON = "cauldron"
    const val L_POTIONS = "potions"
    const val L_PLANTS = "plants"
    const val L_DETAILS = "details"
    val LAYERS = listOf(L_BASE, L_CAULDRON, L_POTIONS, L_PLANTS, L_DETAILS)
    /** Katmanların Türkçe adları (yedek; arayüz çevirisini [model] alır). */
    val LAYER_NAMES = mapOf(L_BASE to "Taban", L_CAULDRON to "Kazan", L_POTIONS to "İksirler", L_PLANTS to "Bitkiler", L_DETAILS to "Ayrıntılar")

    /** Örneğin modeli: [name] çizimin adı, [layerNames] katman kimliğinden arayüz dilindeki ada. */
    fun model(name: String = ID, layerNames: Map<String, String> = emptyMap()): Model3D {
        val m = B().apply { draw() }.build(name)
        return m.copy(layers = m.layers.map { l -> layerNames[l.id]?.let { l.copy(name = it) } ?: l })
    }

    /** iOS'a gömülen veri (D3; katman adları Türkçe, iOS kendi diline çevirir). */
    fun encode(): ByteArray = Model3DCodec.encode(model())

    // ------------------------------------------------------------------------------------------ renkler

    private fun rgb(v: Long) = v.toInt()
    private val INK = rgb(0xFF1E1A24)
    private val WOOD = rgb(0xFF7A4B2E)
    private val WOOD_DARK = rgb(0xFF4A2B19)
    private val RUG = rgb(0xFF5B2A6B)
    private val GOLD = rgb(0xFFE3B451)
    private val IRON = rgb(0xFF2F353B)
    private val IRON_LIGHT = rgb(0xFF46505A)
    private val BREW = rgb(0xFF7CFF4F)
    private val BREW_LIGHT = rgb(0xFFC6FF8F)
    private val LEAF = rgb(0xFF5DA03A)
    private val LEAF_DARK = rgb(0xFF2F6B2A)
    private val MAW = rgb(0xFFD8344A)

    private val X = V3(1f, 0f, 0f)
    private val Y = V3(0f, 1f, 0f)
    private val Z = V3(0f, 0f, 1f)
    private const val TAU = (2.0 * PI).toFloat()

    private fun p(x: Float, y: Float, z: Float) = V3(x, y, z)

    /** [c] merkezli, [u]–[v] düzleminde elips yayı. */
    private fun ring(c: V3, u: V3, v: V3, rx: Float, ry: Float = rx, n: Int = 40, a0: Float = 0f, a1: Float = TAU): List<V3> {
        val full = abs(a1 - a0 - TAU) < 1e-4f
        val pts = (0..n).map { i -> val a = a0 + (a1 - a0) * i / n; c + u * (cos(a) * rx) + v * (sin(a) * ry) }
        return if (full) pts.dropLast(1) + pts.first() else pts
    }

    /** Yumuşak eğri: [ctrl] noktalarından geçen Catmull-Rom. */
    private fun curve(vararg ctrl: V3, seg: Int = 8): List<V3> {
        val pts = ctrl.toList()
        if (pts.size < 3) return pts
        val out = ArrayList<V3>()
        for (i in 0 until pts.size - 1) {
            val p0 = pts[max(i - 1, 0)]; val p1 = pts[i]; val p2 = pts[i + 1]; val p3 = pts[min(i + 2, pts.size - 1)]
            for (k in 0 until seg) {
                val t = k / seg.toFloat(); val t2 = t * t; val t3 = t2 * t
                out += (p1 * 2f + (p2 - p0) * t + (p0 * 2f - p1 * 5f + p2 * 4f - p3) * t2 + (p1 * 3f - p0 - p2 * 3f + p3) * t3) * 0.5f
            }
        }
        out += pts.last()
        return out
    }

    private fun radial(n: Int, center: V3, mirrored: Boolean = false) = Symmetry3(Symmetry3.RADIAL, center, n, mirrored, 1)

    private class B {
        val strokes = ArrayList<Stroke3>()
        val parts = ArrayList<Part>()
        private var groups = 0

        fun line(
            pts: List<V3>, color: Int = INK, width: Float = 0.018f, preset: String = BrushStyle3.PEN, layer: String,
            plane: String = "front", sym: Symmetry3? = null, opacity: Float = 1f,
        ) {
            if (pts.size < 2) return
            val dense = densify(pts)
            val flat = FloatArray(dense.size * 3)
            dense.forEachIndexed { i, q -> flat[3 * i] = q.x; flat[3 * i + 1] = q.y; flat[3 * i + 2] = q.z }
            val style = BrushStyle3.preset(preset)
            val group = if (sym != null && sym.active) "$ID-y${groups++}" else null
            for (copy in sym?.copies(flat) ?: listOf(flat)) {
                val sid = "$ID-s${strokes.size}"
                val seed = Rng3.seedOf(sid)
                val arc = Dynamics3.arcLengths(copy)
                val dyn = Dynamics3.apply(style, arc, arc.lastOrNull() ?: 0f, null, null, null, null, null, color, seed)
                val widths = dyn.widths.takeIf { ws -> ws.any { abs(it - 1f) > 1e-3f } }
                strokes += Stroke3(
                    sid, copy, color, width * style.sizeScale, 0L, widths, min(opacity, style.maxOpacity), style.base.ordinal, plane, layer,
                    style = style.encode(), opacities = dyn.opacities, colors = dyn.colors, facing = style.facing, sym = group, seed = seed,
                )
            }
        }

        /** Düzlemsel kapalı dolgu ([kind] verilirse malzemesi; [sym] verilirse kopyaları da). */
        fun fill(pts: List<V3>, color: Int, layer: String, opacity: Float = 1f, sym: Symmetry3? = null, kind: MaterialKind? = null) {
            val flat = FloatArray(pts.size * 3)
            pts.forEachIndexed { i, q -> flat[3 * i] = q.x; flat[3 * i + 1] = q.y; flat[3 * i + 2] = q.z }
            for (copy in sym?.copies(flat) ?: listOf(flat)) {
                Sketch3Fill.fromLoop(copy, "$ID-f${parts.size}", color, opacity, layer)?.let { f ->
                    parts += if (kind != null) f.copy(material = f.material.copy(kind = kind)) else f
                }
            }
        }

        /** Dönel cisim: profil (yarıçap, y) çiftleri, [at] tabanın konumu. */
        fun lathe(
            name: String, profile: List<Pair<Float, Float>>, at: V3, material: Material, layer: String,
            capBottom: Boolean = true, capTop: Boolean = true, segments: Int = 40, smooth: Boolean = true,
        ) {
            val mesh = Primitives.revolve(profile, segments, capBottom, capTop)
            parts += Part("$ID-p${parts.size}", name, mesh, null, at, V3.ZERO, V3.ONE, material, smooth = smooth, uv = UvMode.CYLINDER, layer = layer)
        }

        /** Hazır cisim (birim kutuda): konum, döndürme (derece), ölçek. */
        fun prim(
            name: String, kind: PrimitiveKind, at: V3, scale: V3, material: Material, layer: String,
            rot: V3 = V3.ZERO, spec: PrimitiveSpec = Primitives.defaultSpec(kind),
        ) {
            parts += Part("$ID-p${parts.size}", name, Primitives.build(spec), spec, at, rot, scale, material, smooth = kind.smoothByDefault, uv = kind.uvByDefault, layer = layer)
        }

        fun draw() {
            base(); cauldron(); fire(); potions(); plant(); broom(); candles(); books(); sparkles()
        }

        // ---------------------------------------------------------------------------------- taban

        private fun base() {
            // Yuvarlak tahta taban: üstü y = 0, yumuşak pahlı kenar
            lathe(
                "Taban", listOf(0f to -0.2f, 1.36f to -0.2f, 1.42f to -0.15f, 1.42f to -0.05f, 1.38f to 0f, 0f to 0f),
                V3.ZERO, Material(WOOD, kind = MaterialKind.MATTE, shine = 0.15f), L_BASE, capBottom = false, capTop = false, segments = 56, smooth = false,
            )
            // Tahta aralıkları ve budaklar (kalem, koyu ahşap)
            for (k in -4..4) {
                val z = k * 0.3f
                val half = kotlin.math.sqrt(max(0f, 1.36f * 1.36f - z * z)) - 0.04f
                if (half > 0.1f) line(listOf(p(-half, 0.004f, z), p(half, 0.004f, z)), WOOD_DARK, 0.012f, BrushStyle3.GRAPHITE, L_BASE, "top")
            }
            for ((x, z) in listOf(-0.95f to 0.15f, 0.35f to -1.05f, 1.0f to 0.42f)) {
                line(ring(p(x, 0.005f, z), X, Z, 0.05f, 0.025f, 18), WOOD_DARK, 0.01f, BrushStyle3.GRAPHITE, L_BASE, "top")
            }
            // Kazanın altındaki mor halı: altın kenar ve dairesel desen
            fill(ring(p(0f, 0.008f, 0f), X, Z, 0.78f, n = 48), RUG, L_BASE)
            line(ring(p(0f, 0.012f, 0f), X, Z, 0.7f, n = 64), GOLD, 0.022f, BrushStyle3.GOUACHE, L_BASE, "top")
            line(ring(p(0f, 0.012f, 0f), X, Z, 0.78f, n = 64), GOLD, 0.012f, BrushStyle3.PEN, L_BASE, "top")
            val c = p(0f, 0.012f, 0f)
            line(curve(p(0.62f, 0.012f, 0f), p(0.66f, 0.012f, 0.08f), p(0.6f, 0.012f, 0.12f), p(0.55f, 0.012f, 0.05f)), GOLD, 0.014f, BrushStyle3.PEN, L_BASE, "top", radial(12, c))
        }

        // ---------------------------------------------------------------------------------- kazan

        private fun cauldron() {
            val iron = Material(IRON, kind = MaterialKind.METAL, shine = 0.65f)
            // Göbekli gövde (ağzı açık), kenar halkası, iksir yüzeyi
            lathe(
                "Kazan", listOf(0f to 0.24f, 0.22f to 0.25f, 0.38f to 0.31f, 0.49f to 0.43f, 0.54f to 0.57f, 0.52f to 0.71f, 0.45f to 0.82f, 0.42f to 0.88f),
                V3.ZERO, iron, L_CAULDRON, capTop = false,
            )
            prim("Kazan ağzı", PrimitiveKind.TORUS, p(0f, 0.895f, 0f), V3(0.94f, 0.7f, 0.94f), Material(IRON_LIGHT, kind = MaterialKind.METAL, shine = 0.7f), L_CAULDRON,
                spec = PrimitiveSpec(PrimitiveKind.TORUS, 40, 10, thickness = 0.12f))
            prim("İksir", PrimitiveKind.CYLINDER, p(0f, 0.86f, 0f), V3(0.84f, 0.02f, 0.84f), Material(BREW, kind = MaterialKind.GLOW, shine = 0.3f), L_CAULDRON,
                spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 40, 1))
            // Kulplar ve ayaklar
            for (s in listOf(-1f, 1f)) {
                prim("Kulp", PrimitiveKind.TORUS, p(0.56f * s, 0.7f, 0f), V3(0.18f, 0.18f, 0.18f), iron, L_CAULDRON, rot = V3(0f, 0f, 90f),
                    spec = PrimitiveSpec(PrimitiveKind.TORUS, 24, 8, thickness = 0.35f))
            }
            for (k in 0 until 3) {
                val a = TAU * k / 3 + 0.5f
                prim("Ayak", PrimitiveKind.CONE, p(0.3f * cos(a), 0.13f, 0.3f * sin(a)), V3(0.09f, 0.26f, 0.09f), iron, L_CAULDRON, rot = V3(180f, 0f, 0f),
                    spec = PrimitiveSpec(PrimitiveKind.CONE, 16, 1, top = 0.45f))
            }
            // Kaynayan kabarcıklar
            val bubbles = listOf(
                Triple(p(0.12f, 0.9f, 0.08f), 0.07f, 1f), Triple(p(-0.18f, 0.9f, -0.05f), 0.05f, 1f), Triple(p(0.02f, 0.9f, -0.2f), 0.06f, 1f),
                Triple(p(-0.06f, 1.02f, 0.14f), 0.045f, 0.9f), Triple(p(0.2f, 1.12f, -0.1f), 0.035f, 0.85f), Triple(p(-0.14f, 1.25f, 0.02f), 0.03f, 0.75f),
                Triple(p(0.08f, 1.4f, 0.12f), 0.025f, 0.65f),
            )
            for ((c, r, o) in bubbles) prim("Kabarcık", PrimitiveKind.SPHERE, c, V3(r * 2, r * 2, r * 2), Material(BREW_LIGHT, opacity = o, kind = MaterialKind.GLOW), L_CAULDRON,
                spec = PrimitiveSpec(PrimitiveKind.SPHERE, 16, 8))
            // Gövdeye boyanmış yansıma ve çatlak çizgileri (yüzeyin hemen önünde)
            line(curve(p(-0.3f, 0.62f, 0.45f), p(-0.36f, 0.5f, 0.38f), p(-0.33f, 0.38f, 0.3f)), rgb(0xFF8FA1AE), 0.03f, BrushStyle3.GOUACHE, L_CAULDRON, opacity = 0.8f)
            line(curve(p(-0.38f, 0.68f, 0.39f), p(-0.27f, 0.74f, 0.42f)), rgb(0xFFB9C6CF), 0.02f, BrushStyle3.GOUACHE, L_CAULDRON, opacity = 0.9f)
            line(curve(p(0.3f, 0.36f, 0.33f), p(0.38f, 0.33f, 0.24f), p(0.42f, 0.36f, 0.12f)), rgb(0xFF1A1E22), 0.012f, BrushStyle3.INK, L_CAULDRON)
            // Kazandan yükselen iki büyü sarmalı (suluboya)
            for ((phase, color) in listOf(0f to rgb(0xFFB2FF59), PI.toFloat() to rgb(0xFFD59CFF))) {
                val pts = (0..60).map { i ->
                    val t = i / 60f
                    val a = phase + t * TAU * 1.6f
                    val r = 0.08f + 0.3f * t
                    p(r * cos(a), 0.95f + 0.95f * t, r * sin(a))
                }
                line(pts, color, 0.05f, BrushStyle3.WATERCOLOR, L_CAULDRON, opacity = 0.85f)
            }
        }

        private fun fire() {
            // Çapraz kütükler ve çapraz düzlemlerde alevler (dairesel simetri)
            for (k in 0 until 3) {
                prim("Kütük", PrimitiveKind.CYLINDER, p(0f, 0.045f, 0f), V3(0.09f, 0.62f, 0.09f), Material(rgb(0xFF5D4037), kind = MaterialKind.MATTE, shine = 0.1f), L_CAULDRON,
                    rot = V3(0f, k * 60f, 90f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 12, 1))
            }
            val c = p(0f, 0f, 0f)
            fun flame(h: Float, w: Float, z: Float) = curve(p(-w, 0.06f, z), p(-w * 0.8f, 0.06f + h * 0.4f, z), p(-w * 0.15f, 0.06f + h * 0.75f, z), p(0f, 0.06f + h, z), p(w * 0.2f, 0.06f + h * 0.7f, z), p(w * 0.85f, 0.06f + h * 0.35f, z), p(w, 0.06f, z), seg = 5)
            fill(flame(0.36f, 0.3f, 0f), rgb(0xFFFF6F3C), L_CAULDRON, 0.95f, radial(3, c), MaterialKind.GLOW)
            fill(flame(0.24f, 0.17f, 0.004f), rgb(0xFFFFC94A), L_CAULDRON, 1f, radial(3, c), MaterialKind.GLOW)
        }

        // ---------------------------------------------------------------------------------- iksirler

        private fun bottle(name: String, at: V3, body: List<Pair<Float, Float>>, color: Int, cork: Float) {
            lathe(name, body, at, Material(color, opacity = 0.82f, kind = MaterialKind.GLASS, shine = 0.85f), L_POTIONS, capTop = false)
            val top = body.last()
            prim("Mantar", PrimitiveKind.CYLINDER, at + Y * (top.second + 0.03f), V3(top.first * 2.2f, 0.07f, top.first * 2.2f),
                Material(rgb(0xFFB98552), kind = MaterialKind.MATTE, shine = 0.1f), L_POTIONS, spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 16, 1, top = 1.15f))
            // Cama boyanmış parlama
            val r = body.maxOf { it.first }
            val hy = body.first { it.first == r }.second
            line(curve(at + p(-r * 0.55f, hy + 0.06f, r * 0.85f), at + p(-r * 0.75f, hy, r * 0.7f), at + p(-r * 0.6f, hy - 0.06f, r * 0.8f)), rgb(0xFFFFFFFF), 0.018f, BrushStyle3.GOUACHE, L_POTIONS, opacity = 0.9f)
            line(listOf(at + p(-r * 0.2f, hy + cork, r * 1.01f), at + p(-r * 0.1f, hy + cork + 0.01f, r * 1.01f)), rgb(0xFFFFFFFF), 0.012f, BrushStyle3.GOUACHE, L_POTIONS)
        }

        private fun potions() {
            bottle("Mor iksir", p(0.82f, 0f, 0.52f), listOf(0f to 0f, 0.1f to 0.005f, 0.16f to 0.06f, 0.18f to 0.15f, 0.15f to 0.24f, 0.07f to 0.3f, 0.055f to 0.42f), rgb(0xFF9C3DF2), 0.02f)
            bottle("Turkuaz iksir", p(1.08f, 0f, 0.12f), listOf(0f to 0f, 0.11f to 0.005f, 0.12f to 0.04f, 0.12f to 0.34f, 0.09f to 0.4f, 0.045f to 0.44f, 0.045f to 0.54f), rgb(0xFF1DD3B0), 0.05f)
            bottle("Kırmızı iksir", p(0.52f, 0f, 0.86f), listOf(0f to 0f, 0.07f to 0.005f, 0.11f to 0.05f, 0.115f to 0.11f, 0.09f to 0.17f, 0.04f to 0.2f, 0.035f to 0.27f), rgb(0xFFFF3D63), 0.01f)
            // Turkuaz şişenin etiketi ve üstündeki yazı çizgileri
            val e = 0.124f
            val lc = p(1.08f, 0.2f, 0.12f)
            fill(listOf(lc + p(-0.07f, -0.06f, e), lc + p(0.07f, -0.06f, e), lc + p(0.07f, 0.06f, e), lc + p(-0.07f, 0.06f, e)), rgb(0xFFF3E2B3), L_POTIONS)
            line(listOf(lc + p(-0.045f, 0.02f, e + 0.003f), lc + p(0.045f, 0.02f, e + 0.003f)), INK, 0.008f, BrushStyle3.INK, L_POTIONS)
            line(listOf(lc + p(-0.04f, -0.015f, e + 0.003f), lc + p(0.03f, -0.015f, e + 0.003f)), INK, 0.008f, BrushStyle3.INK, L_POTIONS)
        }

        // ---------------------------------------------------------------------------------- etçil bitki

        private fun plant() {
            val at = p(-0.78f, 0f, -0.48f)
            lathe("Saksı", listOf(0f to 0f, 0.15f to 0f, 0.2f to 0.22f, 0.24f to 0.25f, 0.24f to 0.3f, 0.21f to 0.3f), at,
                Material(rgb(0xFFC4673F), kind = MaterialKind.MATTE, shine = 0.2f), L_PLANTS, capTop = false, smooth = true)
            prim("Toprak", PrimitiveKind.CYLINDER, at + Y * 0.27f, V3(0.42f, 0.02f, 0.42f), Material(rgb(0xFF4E342E), kind = MaterialKind.MATTE, shine = 0f), L_PLANTS,
                spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 24, 1))
            line(ring(at + Y * 0.255f, X, Z, 0.235f, n = 48), rgb(0xFFF0B27A), 0.014f, BrushStyle3.GOUACHE, L_PLANTS, "top")
            val c = at + Y * 0.28f
            // Beş sap (dairesel), uçlarında çeneli başlar
            val stem = curve(c + p(0.02f, 0f, 0f), c + p(0.1f, 0.25f, 0f), c + p(0.28f, 0.48f, 0f), c + p(0.36f, 0.62f, 0f))
            line(stem, LEAF_DARK, 0.032f, BrushStyle3.GOUACHE, L_PLANTS, sym = radial(5, c))
            val head = c + p(0.36f, 0.66f, 0f)
            val jawTop = curve(head + p(-0.05f, 0f, 0f), head + p(0.04f, 0.1f, 0f), head + p(0.2f, 0.09f, 0f), head + p(0.25f, 0.02f, 0f), seg = 6)
            val jawBottom = curve(head + p(0.25f, 0.0f, 0f), head + p(0.18f, -0.07f, 0f), head + p(0.03f, -0.07f, 0f), head + p(-0.05f, 0f, 0f), seg = 6)
            fill(jawTop + (head + p(-0.05f, 0f, 0f)), LEAF, L_PLANTS, sym = radial(5, c))
            fill(jawBottom + (head + p(0.25f, 0f, 0f)), LEAF, L_PLANTS, sym = radial(5, c))
            fill(curve(head + p(0f, 0.005f, 0.002f), head + p(0.12f, 0.04f, 0.002f), head + p(0.22f, 0.01f, 0.002f), head + p(0.12f, -0.03f, 0.002f), head + p(0f, 0.005f, 0.002f), seg = 5), MAW, L_PLANTS, sym = radial(5, c))
            line(jawTop, LEAF_DARK, 0.012f, BrushStyle3.INK, L_PLANTS, sym = radial(5, c))
            line(jawBottom, LEAF_DARK, 0.012f, BrushStyle3.INK, L_PLANTS, sym = radial(5, c))
            for (k in 0 until 5) {
                val t = 0.15f + 0.16f * k
                val q = head + p(-0.05f + 0.3f * t, 0.085f - 0.02f * k * k * 0.1f, 0.003f)
                line(listOf(q, q + p(0.01f, 0.04f, 0f)), rgb(0xFFF6F1DA), 0.01f, BrushStyle3.PEN, L_PLANTS, sym = radial(5, c))
            }
            // Dipte yere sarkan yapraklar
            val leaf = curve(c + p(0.05f, 0f, 0f), c + p(0.2f, 0.06f, 0.05f), c + p(0.34f, -0.02f, 0.02f), c + p(0.2f, -0.01f, -0.04f), c + p(0.05f, 0f, 0f), seg = 5)
            fill(leaf, LEAF, L_PLANTS, sym = radial(6, c))
        }

        // ---------------------------------------------------------------------------------- ayrıntılar

        private fun broom() {
            // Arkaya yaslanmış süpürge: sap (eğik silindir), bağ, saman çalılar (kömür fırçası)
            val bottom = p(0.62f, 0.32f, -0.72f)
            val tilt = 16f
            val len = 1.55f
            val dir = V3(-sin(Math.toRadians(tilt.toDouble()).toFloat()), cos(Math.toRadians(tilt.toDouble()).toFloat()), 0f)
            prim("Süpürge sapı", PrimitiveKind.CYLINDER, bottom + dir * (len / 2), V3(0.06f, len, 0.06f), Material(rgb(0xFF8D6E63), kind = MaterialKind.MATTE, shine = 0.25f), L_DETAILS,
                rot = V3(0f, 0f, tilt), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 12, 1))
            prim("Bağ", PrimitiveKind.TORUS, bottom + dir * 0.04f, V3(0.13f, 0.13f, 0.13f), Material(rgb(0xFFB23A48), kind = MaterialKind.MATTE, shine = 0.2f), L_DETAILS,
                rot = V3(0f, 0f, tilt), spec = PrimitiveSpec(PrimitiveKind.TORUS, 20, 8, thickness = 0.45f))
            for (i in 0 until 22) {
                val a = TAU * i / 22
                val r0 = 0.045f; val r1 = 0.2f + 0.04f * sin(a * 3f)
                val top = bottom + p(r0 * cos(a), 0.02f, r0 * sin(a))
                val end = p(bottom.x + 0.06f + r1 * cos(a), 0.01f, bottom.z + r1 * sin(a) * 0.8f)
                val mid = (top + end) * 0.5f + p(0f, 0.02f, 0f)
                line(curve(top, mid, end, seg = 4), if (i % 3 == 0) rgb(0xFFB7862F) else rgb(0xFFD9AE55), 0.022f, BrushStyle3.CHARCOAL, L_DETAILS)
            }
        }

        private fun candles() {
            val wax = Material(rgb(0xFFF4E6C6), kind = MaterialKind.MATTE, shine = 0.3f)
            for ((at, h) in listOf(p(-0.92f, 0f, 0.5f) to 0.3f, p(-0.7f, 0f, 0.74f) to 0.2f)) {
                prim("Mum", PrimitiveKind.CYLINDER, at + Y * (h / 2), V3(0.1f, h, 0.1f), wax, L_DETAILS, spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 16, 1))
                // Damlayan mum (gövdeye boyanmış) ve fitil
                line(curve(at + p(0.02f, h, 0.05f), at + p(0.03f, h - 0.05f, 0.052f), at + p(0.025f, h - 0.09f, 0.051f)), rgb(0xFFFFF8E7), 0.016f, BrushStyle3.GOUACHE, L_DETAILS)
                line(listOf(at + Y * h, at + Y * (h + 0.035f)), INK, 0.008f, BrushStyle3.INK, L_DETAILS)
                val fl = at + Y * (h + 0.035f)
                val flame = curve(fl + p(-0.03f, 0f, 0f), fl + p(-0.025f, 0.05f, 0f), fl + p(0f, 0.1f, 0f), fl + p(0.025f, 0.05f, 0f), fl + p(0.03f, 0f, 0f), seg = 5)
                fill(flame, rgb(0xFFFFD54F), L_DETAILS, sym = radial(2, fl), kind = MaterialKind.GLOW)
            }
        }

        private fun books() {
            val at = p(-0.35f, 0f, 0.95f)
            prim("Kitap", PrimitiveKind.CUBE, at + Y * 0.04f, V3(0.42f, 0.08f, 0.3f), Material(rgb(0xFF6A1B9A), kind = MaterialKind.MATTE, shine = 0.25f), L_DETAILS, rot = V3(0f, 8f, 0f))
            prim("Kitap", PrimitiveKind.CUBE, at + Y * 0.115f, V3(0.36f, 0.07f, 0.26f), Material(rgb(0xFF1E5AA8), kind = MaterialKind.MATTE, shine = 0.25f), L_DETAILS, rot = V3(0f, -14f, 0f))
            // Sayfa kenarları ve kapak süsü
            val e = at + p(0f, 0.04f, 0.155f)
            line(listOf(e + p(-0.18f, -0.02f, 0f), e + p(0.16f, -0.02f, 0.03f)), rgb(0xFFF3E7C9), 0.012f, BrushStyle3.PEN, L_DETAILS)
            line(listOf(e + p(-0.18f, 0.005f, 0f), e + p(0.16f, 0.005f, 0.03f)), rgb(0xFFF3E7C9), 0.012f, BrushStyle3.PEN, L_DETAILS)
            line(ring(at + p(0f, 0.151f, 0f), X, Z, 0.06f, 0.05f, 24), GOLD, 0.012f, BrushStyle3.PEN, L_DETAILS, "top")
        }

        private fun sparkles() {
            // Havada dört kollu yıldızcıklar ve noktalar
            val stars = listOf(
                p(-0.55f, 1.35f, 0.2f) to 0.07f, p(0.6f, 1.55f, 0.1f) to 0.06f, p(-0.25f, 1.8f, -0.2f) to 0.05f,
                p(0.35f, 1.95f, 0.25f) to 0.045f, p(-0.8f, 1.05f, 0.45f) to 0.04f, p(0.85f, 1.2f, -0.3f) to 0.05f,
            )
            for ((c, r) in stars) {
                line(listOf(c - Y * r, c + Y * r), rgb(0xFFFFF59D), 0.016f, BrushStyle3.GOUACHE, L_DETAILS)
                line(listOf(c - X * r * 0.7f, c + X * r * 0.7f), rgb(0xFFFFF59D), 0.016f, BrushStyle3.GOUACHE, L_DETAILS)
            }
            for (c in listOf(p(-0.4f, 1.55f, 0.3f), p(0.15f, 1.7f, -0.35f), p(0.7f, 1.85f, 0.05f), p(-0.65f, 1.7f, -0.1f))) {
                line(listOf(c, c + p(0.004f, 0.004f, 0f)), rgb(0xFFE1BEE7), 0.03f, BrushStyle3.GOUACHE, L_DETAILS)
            }
        }

        fun build(name: String): Model3D = Model3D(
            ID, name, parts, strokes,
            scene = SceneSettings(
                light = Light(yaw = -30f, pitch = 48f, intensity = 1f, ambient = 0.3f, color = rgb(0xFFFFE4C4)),
                shadow = true, edges = true, edgeColor = INK, background = rgb(0xFF2A2238), ground = false,
                lights = listOf(
                    Light(yaw = 20f, pitch = 8f, intensity = 0.55f, ambient = 0f, color = rgb(0xFF9CFF7A)),
                    Light(yaw = 165f, pitch = 35f, intensity = 0.7f, ambient = 0f, color = rgb(0xFFB98CFF)),
                ),
                exposure = 1.05f,
            ),
            camera = Camera3(yaw = 28f, pitch = 22f, persp = 0.35f, zoom = 0.62f, target = p(0f, 0.72f, 0f)),
            layers = LAYERS.map { Layer3(it, LAYER_NAMES[it] ?: it) },
        )
    }

    /** Uzun parçalar en çok bu boyda bölünür (incelme ve dinamikler düzgün dağılsın). */
    private const val STEP = 0.035f

    private fun densify(pts: List<V3>): List<V3> {
        val out = ArrayList<V3>(pts.size * 2)
        out += pts[0]
        for (i in 1 until pts.size) {
            val a = pts[i - 1]; val b = pts[i]
            val n = max(1, ((b - a).length / STEP).toInt())
            for (k in 1..n) out += a + (b - a) * (k / n.toFloat())
        }
        return out
    }
}
