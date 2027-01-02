package com.karapp.drawguidance.content.model3d

import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Plan önizlemesi: 3B şablon sahneleri (prototip, yalnız görüntü üretir). */
class ProtoTemplates3Test {

    private fun rgb(v: Long) = v.toInt()
    private val INK = rgb(0xFF1E1A24)
    private val X = V3(1f, 0f, 0f); private val Y = V3(0f, 1f, 0f); private val Z = V3(0f, 0f, 1f)
    private val TAU = (2.0 * PI).toFloat()
    private fun p(x: Float, y: Float, z: Float) = V3(x, y, z)

    private fun ring(c: V3, u: V3, v: V3, rx: Float, ry: Float = rx, n: Int = 40, a0: Float = 0f, a1: Float = TAU): List<V3> {
        val full = abs(a1 - a0 - TAU) < 1e-4f
        val pts = (0..n).map { i -> val a = a0 + (a1 - a0) * i / n; c + u * (cos(a) * rx) + v * (sin(a) * ry) }
        return if (full) pts.dropLast(1) + pts.first() else pts
    }
    private fun curve(vararg ctrl: V3, seg: Int = 8): List<V3> {
        val pts = ctrl.toList(); if (pts.size < 3) return pts
        val out = ArrayList<V3>()
        for (i in 0 until pts.size - 1) {
            val p0 = pts[max(i - 1, 0)]; val p1 = pts[i]; val p2 = pts[i + 1]; val p3 = pts[min(i + 2, pts.size - 1)]
            for (k in 0 until seg) {
                val t = k / seg.toFloat(); val t2 = t * t; val t3 = t2 * t
                out += (p1 * 2f + (p2 - p0) * t + (p0 * 2f - p1 * 5f + p2 * 4f - p3) * t2 + (p1 * 3f - p0 - p2 * 3f + p3) * t3) * 0.5f
            }
        }
        out += pts.last(); return out
    }
    private fun radial(n: Int, center: V3) = Symmetry3(Symmetry3.RADIAL, center, n, false, 1)
    private fun densify(pts: List<V3>): List<V3> {
        val out = ArrayList<V3>(); out += pts[0]
        for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]; val n = max(1, ((b - a).length / 0.035f).toInt()); for (k in 1..n) out += a + (b - a) * (k / n.toFloat()) }
        return out
    }

    private inner class B(val id: String) {
        val strokes = ArrayList<Stroke3>(); val parts = ArrayList<Part>(); var groups = 0
        fun line(pts: List<V3>, color: Int = INK, width: Float = 0.018f, preset: String = BrushStyle3.PEN, layer: String = "a", plane: String = "front", sym: Symmetry3? = null, opacity: Float = 1f) {
            if (pts.size < 2) return
            val dense = densify(pts); val flat = FloatArray(dense.size * 3)
            dense.forEachIndexed { i, q -> flat[3 * i] = q.x; flat[3 * i + 1] = q.y; flat[3 * i + 2] = q.z }
            val style = BrushStyle3.preset(preset)
            val group = if (sym != null && sym.active) "$id-y${groups++}" else null
            for (copy in sym?.copies(flat) ?: listOf(flat)) {
                val sid = "$id-s${strokes.size}"; val seed = Rng3.seedOf(sid); val arc = Dynamics3.arcLengths(copy)
                val dyn = Dynamics3.apply(style, arc, arc.lastOrNull() ?: 0f, null, null, null, null, null, color, seed)
                val widths = dyn.widths.takeIf { ws -> ws.any { abs(it - 1f) > 1e-3f } }
                strokes += Stroke3(sid, copy, color, width * style.sizeScale, 0L, widths, min(opacity, style.maxOpacity), style.base.ordinal, plane, layer,
                    style = style.encode(), opacities = dyn.opacities, colors = dyn.colors, facing = style.facing, sym = group, seed = seed)
            }
        }
        fun fill(pts: List<V3>, color: Int, layer: String = "a", opacity: Float = 1f, sym: Symmetry3? = null, kind: MaterialKind? = null) {
            val flat = FloatArray(pts.size * 3); pts.forEachIndexed { i, q -> flat[3 * i] = q.x; flat[3 * i + 1] = q.y; flat[3 * i + 2] = q.z }
            for (copy in sym?.copies(flat) ?: listOf(flat)) Sketch3Fill.fromLoop(copy, "$id-f${parts.size}", color, opacity, layer)?.let { f -> parts += if (kind != null) f.copy(material = f.material.copy(kind = kind)) else f }
        }
        fun lathe(name: String, profile: List<Pair<Float, Float>>, at: V3, material: Material, layer: String = "a", capBottom: Boolean = true, capTop: Boolean = true, segments: Int = 40, smooth: Boolean = true) {
            parts += Part("$id-p${parts.size}", name, Primitives.revolve(profile, segments, capBottom, capTop), null, at, V3.ZERO, V3.ONE, material, smooth = smooth, uv = UvMode.CYLINDER, layer = layer)
        }
        fun prim(name: String, kind: PrimitiveKind, at: V3, scale: V3, material: Material, layer: String = "a", rot: V3 = V3.ZERO, spec: PrimitiveSpec = Primitives.defaultSpec(kind)) {
            parts += Part("$id-p${parts.size}", name, Primitives.build(spec), spec, at, rot, scale, material, smooth = kind.smoothByDefault, uv = kind.uvByDefault, layer = layer)
        }
    }

    private fun mat(c: Long, k: MaterialKind = MaterialKind.MATTE, shine: Float = 0.2f, op: Float = 1f) = Material(rgb(c), opacity = op, kind = k, shine = shine)

    /** Yüzen ada tabanı: üstü çimen diski, altı kayalık koni. */
    private fun B.island(r: Float, top: Long, rock: Long, rockDark: Long) {
        lathe("Çimen", listOf(0f to -0.06f, r to -0.06f, r + 0.04f to -0.02f, r to 0f, 0f to 0f), V3.ZERO, mat(top, shine = 0.1f), capBottom = false, capTop = false, segments = 56, smooth = true)
        lathe("Kaya", listOf(0f to -1.0f * r, 0.25f * r to -0.85f * r, 0.6f * r to -0.5f * r, 0.9f * r to -0.2f * r, r to -0.06f), V3.ZERO, mat(rock, shine = 0.1f), capBottom = false, capTop = false, segments = 14, smooth = false)
        for (k in 0 until 9) {
            val a = TAU * k / 9 + 0.2f
            line(curve(p(r * 0.98f * cos(a), -0.08f, r * 0.98f * sin(a)), p(r * 0.7f * cos(a + 0.1f), -0.4f * r, r * 0.7f * sin(a + 0.1f)), p(r * 0.35f * cos(a + 0.05f), -0.75f * r, r * 0.35f * sin(a + 0.05f))), rgb(rockDark), 0.014f, BrushStyle3.CHARCOAL, opacity = 0.8f)
        }
    }

    private fun B.pine(at: V3, h: Float, c1: Long, c2: Long) {
        prim("Gövde", PrimitiveKind.CYLINDER, at + Y * (h * 0.12f), V3(0.06f * h, h * 0.25f, 0.06f * h), mat(0xFF6D4C41))
        for (i in 0 until 3) {
            val y = h * (0.2f + 0.22f * i); val s = h * (0.55f - 0.13f * i)
            prim("Yaprak", PrimitiveKind.CONE, at + Y * (y + s * 0.35f), V3(s, s * 0.75f, s), mat(if (i % 2 == 0) c1 else c2, shine = 0.1f), spec = PrimitiveSpec(PrimitiveKind.CONE, 9, 1, top = 0f))
        }
    }

    // ---------------------------------------------------------------- 1) Kamp gecesi (toon)
    private fun camp(): Model3D {
        val b = B("camp")
        with(b) {
            island(1.45f, 0xFF5E8C4A, 0xFF6B5A4E, 0xFF3E332C)
            // Patika
            fill(curve(p(0.2f, 0.004f, 1.42f), p(0.05f, 0.004f, 0.9f), p(0.15f, 0.004f, 0.45f), p(0.35f, 0.004f, 0.45f), p(0.3f, 0.004f, 0.9f), p(0.5f, 0.004f, 1.38f), seg = 5), rgb(0xFFC9A66B))
            // Çadır (üçgen prizma + kapı)
            run {
                val cx = -0.5f; val cz = -0.35f; val w = 0.42f; val d = 0.42f; val h = 0.62f
                val o = mat(0xFFE8833A, shine = 0.15f)
                fill(listOf(p(cx - w, 0f, cz - d), p(cx - w, 0f, cz + d), p(cx, h, cz + d), p(cx, h, cz - d)), rgb(0xFFD9722E))
                fill(listOf(p(cx + w, 0f, cz - d), p(cx + w, 0f, cz + d), p(cx, h, cz + d), p(cx, h, cz - d)), rgb(0xFFF0954A))
                fill(listOf(p(cx - w, 0f, cz + d), p(cx + w, 0f, cz + d), p(cx, h, cz + d)), rgb(0xFFF2A35E))
                fill(listOf(p(cx - w, 0f, cz - d), p(cx + w, 0f, cz - d), p(cx, h, cz - d)), rgb(0xFFD9722E))
                fill(listOf(p(cx - 0.17f, 0f, cz + d + 0.004f), p(cx + 0.17f, 0f, cz + d + 0.004f), p(cx, 0.4f, cz + d + 0.004f)), rgb(0xFF3B2416))
                line(listOf(p(cx, h, cz + d), p(cx, h + 0.1f, cz + d + 0.05f)), rgb(0xFF5D4037), 0.02f, BrushStyle3.PEN)
                line(listOf(p(cx - w, 0f, cz + d), p(cx, h, cz + d), p(cx + w, 0f, cz + d)), INK, 0.014f, BrushStyle3.INK)
                line(listOf(p(cx, h, cz + d), p(cx, h, cz - d)), INK, 0.014f, BrushStyle3.INK)
                for (k in 0 until 3) line(listOf(p(cx + w * 0.45f, h * 0.55f - 0.12f * k, cz + d - 0.15f - 0.25f * k), p(cx + w * 0.75f, h * 0.25f - 0.12f * k, cz + d - 0.15f - 0.25f * k)), rgb(0xFFFFC58A), 0.012f, BrushStyle3.PEN, opacity = 0.8f)
                o.hashCode()
            }
            // Kamp ateşi
            for (k in 0 until 4) prim("Kütük", PrimitiveKind.CYLINDER, p(0.45f, 0.04f, 0.2f), V3(0.07f, 0.45f, 0.07f), mat(0xFF5D4037), rot = V3(0f, k * 45f, 90f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 10, 1))
            for (k in 0 until 9) { val a = TAU * k / 9; prim("Taş", PrimitiveKind.SPHERE, p(0.45f + 0.3f * cos(a), 0.03f, 0.2f + 0.3f * sin(a)), V3(0.11f, 0.08f, 0.1f), mat(0xFF8D8D8D), spec = PrimitiveSpec(PrimitiveKind.SPHERE, 8, 5)) }
            val fc = p(0.45f, 0f, 0.2f)
            fun flame(h: Float, w: Float, z: Float) = curve(p(0.45f - w, 0.05f, 0.2f + z), p(0.45f - w * 0.7f, 0.05f + h * 0.45f, 0.2f + z), p(0.45f, 0.05f + h, 0.2f + z), p(0.45f + w * 0.7f, 0.05f + h * 0.4f, 0.2f + z), p(0.45f + w, 0.05f, 0.2f + z), seg = 5)
            fill(flame(0.38f, 0.15f, 0f), rgb(0xFFFF6A2B), opacity = 0.95f, sym = radial(3, fc), kind = MaterialKind.GLOW)
            fill(flame(0.24f, 0.08f, 0.003f), rgb(0xFFFFD14A), sym = radial(3, fc), kind = MaterialKind.GLOW)
            for (i in 0 until 7) { val q = p(0.45f + 0.1f * sin(i * 1.7f), 0.65f + 0.12f * i, 0.2f + 0.08f * cos(i * 2.1f)); line(listOf(q, q + p(0.004f, 0.004f, 0f)), rgb(0xFFFFB74D), 0.03f - 0.003f * i, BrushStyle3.GOUACHE) }
            // Duman (suluboya)
            line(curve(p(0.45f, 0.7f, 0.2f), p(0.35f, 1.0f, 0.15f), p(0.52f, 1.3f, 0.1f), p(0.4f, 1.6f, 0.05f)), rgb(0xFF9FA8C9), 0.08f, BrushStyle3.WATERCOLOR, opacity = 0.5f)
            // Çamlar
            pine(p(-0.95f, 0f, 0.55f), 1.0f, 0xFF2E6B3F, 0xFF3C8550)
            pine(p(0.9f, 0f, -0.6f), 1.35f, 0xFF2E6B3F, 0xFF3C8550)
            pine(p(0.15f, 0f, -1.05f), 1.1f, 0xFF3C8550, 0xFF2E6B3F)
            pine(p(-1.1f, 0f, -0.35f), 0.7f, 0xFF3C8550, 0xFF2E6B3F)
            // Kütük oturak, fener
            prim("Oturak", PrimitiveKind.CYLINDER, p(0.95f, 0.09f, 0.55f), V3(0.2f, 0.18f, 0.2f), mat(0xFF8D6E63), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 14, 1))
            line(ring(p(0.95f, 0.182f, 0.55f), X, Z, 0.06f, n = 20), rgb(0xFF5D4037), 0.008f, BrushStyle3.PEN, plane = "top")
            prim("Fener", PrimitiveKind.CAPSULE, p(-0.2f, 0.12f, 0.35f), V3(0.09f, 0.18f, 0.09f), mat(0xFFFFE082, MaterialKind.GLOW))
            prim("Fener kapağı", PrimitiveKind.CONE, p(-0.2f, 0.24f, 0.35f), V3(0.11f, 0.06f, 0.11f), mat(0xFF37474F, MaterialKind.METAL, 0.6f))
            // Çimen tutamları
            for (k in 0 until 26) { val a = k * 2.39f; val r = 0.5f + (k % 7) * 0.13f; val c = p(r * cos(a), 0f, r * sin(a)); if ((c - fc).length > 0.45f) line(curve(c, c + p(0.02f, 0.06f, 0f), c + p(0.05f, 0.1f, 0f)), rgb(0xFF86B85F), 0.012f, BrushStyle3.PEN, sym = radial(3, c)) }
            // Ay ve yıldızlar
            run {
                val mc = p(-1.2f, 2.35f, -1.2f)
                val outer = ring(mc, X, Y, 0.22f, n = 28, a0 = (PI / 2).toFloat(), a1 = (1.5 * PI).toFloat())
                val inner = ring(mc, X, Y, 0.09f, 0.22f, n = 28, a0 = (1.5 * PI).toFloat(), a1 = (PI / 2).toFloat() ).let { it }
                fill(outer + inner.reversed().reversed(), rgb(0xFFFFF4C2), kind = MaterialKind.GLOW)
            }
            for ((c, r) in listOf(p(0.6f, 2.2f, -0.8f) to 0.06f, p(1.2f, 1.8f, -0.2f) to 0.045f, p(-0.3f, 2.6f, -0.6f) to 0.05f, p(0.1f, 2.0f, -0.3f) to 0.035f, p(1.0f, 2.5f, -0.9f) to 0.04f, p(-0.8f, 1.9f, 0.3f) to 0.035f)) {
                line(listOf(c - Y * r, c + Y * r), rgb(0xFFFFF59D), 0.014f, BrushStyle3.GOUACHE); line(listOf(c - X * r * 0.7f, c + X * r * 0.7f), rgb(0xFFFFF59D), 0.014f, BrushStyle3.GOUACHE)
            }
        }
        return Model3D("camp", "Kamp gecesi", b.parts, b.strokes,
            scene = SceneSettings(light = Light(yaw = -40f, pitch = 50f, intensity = 0.75f, ambient = 0.32f, color = rgb(0xFFB9C8FF)), shadow = true, edges = true, edgeColor = INK, background = rgb(0xFF1B2440), ground = false,
                lights = listOf(Light(yaw = 30f, pitch = 10f, intensity = 0.8f, ambient = 0f, color = rgb(0xFFFF9A4A))), exposure = 1.05f),
            camera = Camera3(yaw = 24f, pitch = 20f, persp = 0.35f, zoom = 0.62f, target = p(0f, 0.55f, 0f)), layers = listOf(Layer3("a", "Sahne")))
    }

    // ---------------------------------------------------------------- 2) Sakura bahçesi (yumuşak)
    private fun sakura(): Model3D {
        val b = B("sakura")
        with(b) {
            island(1.45f, 0xFF9CC58A, 0xFFA48F7C, 0xFF6E5C4C)
            // Gölet (cam) ve kıyı taşları
            fill(ring(p(0.45f, 0.006f, 0.45f), X, Z, 0.55f, 0.42f, 40), rgb(0xFF5FB3D9), opacity = 0.9f, kind = MaterialKind.GLASS)
            for (k in 0 until 14) { val a = TAU * k / 14; prim("Taş", PrimitiveKind.SPHERE, p(0.45f + 0.58f * cos(a), 0.02f, 0.45f + 0.45f * sin(a)), V3(0.12f, 0.07f, 0.1f), mat(0xFFB0A89E), spec = PrimitiveSpec(PrimitiveKind.SPHERE, 8, 5)) }
            for (k in 0 until 3) line(ring(p(0.35f + 0.15f * k, 0.01f, 0.4f + 0.05f * k), X, Z, 0.08f + 0.04f * k, 0.05f + 0.03f * k, 24), rgb(0xFFE3F4FF), 0.008f, BrushStyle3.PEN, plane = "top", opacity = 0.8f)
            // Nilüfer
            for ((x, z) in listOf(0.3f to 0.55f, 0.65f to 0.35f)) { fill(ring(p(x, 0.012f, z), X, Z, 0.07f, n = 16, a0 = 0.5f, a1 = TAU - 0.1f) + p(x, 0.012f, z), rgb(0xFF6FAE5B)); prim("Çiçek", PrimitiveKind.STAR, p(x, 0.03f, z), V3(0.06f, 0.03f, 0.06f), mat(0xFFFFB3C7)) }
            // Torii kapısı
            val red = mat(0xFFD93A2B, MaterialKind.PLASTIC, 0.3f); val black = mat(0xFF2B2B2B, shine = 0.3f)
            for (s in listOf(-1f, 1f)) prim("Direk", PrimitiveKind.CYLINDER, p(-0.55f + 0.32f * s, 0.45f, -0.2f), V3(0.08f, 0.9f, 0.08f), red, spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 14, 1))
            prim("Kiriş", PrimitiveKind.CUBE, p(-0.55f, 0.72f, -0.2f), V3(0.78f, 0.06f, 0.07f), red)
            prim("Üst kiriş", PrimitiveKind.CUBE, p(-0.55f, 0.93f, -0.2f), V3(0.98f, 0.07f, 0.1f), red)
            prim("Kasagi", PrimitiveKind.CUBE, p(-0.55f, 0.98f, -0.2f), V3(1.06f, 0.035f, 0.12f), black)
            // Taş fener
            val stone = mat(0xFFBDB6AC, shine = 0.1f)
            lathe("Fener", listOf(0f to 0f, 0.09f to 0f, 0.09f to 0.03f, 0.04f to 0.05f, 0.035f to 0.25f, 0.1f to 0.27f, 0.1f to 0.3f, 0f to 0.3f), p(-1.0f, 0f, 0.35f), stone, segments = 6, smooth = false)
            prim("Işık", PrimitiveKind.CUBE, p(-1.0f, 0.36f, 0.35f), V3(0.13f, 0.12f, 0.13f), mat(0xFFFFE8A3, MaterialKind.GLOW))
            prim("Çatı", PrimitiveKind.PYRAMID, p(-1.0f, 0.47f, 0.35f), V3(0.28f, 0.11f, 0.28f), stone)
            // Sakura ağacı: kıvrık gövde (lathe yok; fırça + silindir) ve pembe küreler
            val trunk = mat(0xFF5A3E36, shine = 0.1f)
            val tc = p(0.55f, 0f, -0.7f)
            line(curve(tc, tc + p(0.05f, 0.35f, 0f), tc + p(-0.08f, 0.7f, 0.05f), tc + p(0.02f, 1.05f, 0f)), rgb(0xFF5A3E36), 0.15f, BrushStyle3.GOUACHE)
            for ((d, l) in listOf(p(-0.45f, 0.25f, 0.1f) to 1f, p(0.4f, 0.3f, 0.15f) to 1f, p(0.05f, 0.35f, -0.35f) to 0.9f, p(0.1f, 0.3f, 0.35f) to 0.8f)) {
                val s = tc + p(0f, 0.85f, 0f); line(curve(s, s + d * 0.5f + p(0f, 0.05f, 0f), s + d * l), rgb(0xFF5A3E36), 0.065f, BrushStyle3.GOUACHE)
            }
            prim("Kök", PrimitiveKind.CONE, tc + Y * 0.08f, V3(0.24f, 0.18f, 0.24f), trunk, spec = PrimitiveSpec(PrimitiveKind.CONE, 10, 1, top = 0.4f))
            val blossoms = listOf(p(-0.45f, 1.15f, 0.1f) to 0.42f, p(0.42f, 1.2f, 0.15f) to 0.44f, p(0.05f, 1.3f, -0.35f) to 0.42f, p(0.1f, 1.22f, 0.35f) to 0.36f, p(0.0f, 1.45f, 0.0f) to 0.46f, p(-0.25f, 1.38f, -0.15f) to 0.32f, p(0.3f, 1.42f, -0.12f) to 0.3f)
            for ((k, pr) in blossoms.withIndex()) { val (c, r) = pr; prim("Çiçek bulutu", PrimitiveKind.SPHERE, tc + c, V3(r * 1.1f, r * 0.85f, r), mat(if (k % 2 == 0) 0xFFF7A8C4 else 0xFFFBC4D6, shine = 0.1f), spec = PrimitiveSpec(PrimitiveKind.SPHERE, 18, 10)) }
            // Çiçek fırçası dokusu ve düşen yapraklar
            for ((c, r) in blossoms) line(ring(tc + c + p(0f, 0f, r * 0.6f), X, Y, r * 0.55f, r * 0.4f, 16, 0.3f, 2.6f), rgb(0xFFFFE1EC), 0.05f, BrushStyle3.LEAVES, opacity = 0.9f)
            for (k in 0 until 16) { val c = p(-0.9f + 0.13f * k, 0.15f + 0.9f * ((k * 37) % 10) / 10f, -0.2f + 0.5f * sin(k * 1.3f)); fill(ring(c, X, Y, 0.025f, 0.014f, 10), rgb(0xFFF48FB1)) }
            for (k in 0 until 20) { val a = k * 2.2f; val r = 0.3f + (k % 5) * 0.2f; val c = tc + p(r * cos(a), 0.008f, r * sin(a)); fill(ring(c, X, Z, 0.025f, 0.015f, 10), rgb(0xFFF8BBD0)) }
            // Taş patika
            for (k in 0 until 5) fill(ring(p(-0.55f + 0.02f * k, 0.007f, 0.2f + 0.24f * k), X, Z, 0.11f, 0.08f, 12), rgb(0xFFD7CFC3))
        }
        return Model3D("sakura", "Sakura bahçesi", b.parts, b.strokes,
            scene = SceneSettings(light = Light(yaw = -35f, pitch = 55f, intensity = 1f, ambient = 0.38f, color = rgb(0xFFFFF1E0)), shadow = true, edges = true, edgeColor = rgb(0xFF4A3B40), background = rgb(0xFFFCEFF3), ground = false,
                lights = listOf(Light(yaw = 160f, pitch = 30f, intensity = 0.35f, ambient = 0f, color = rgb(0xFFB3E5FC))), exposure = 1f),
            camera = Camera3(yaw = 30f, pitch = 22f, persp = 0.35f, zoom = 0.6f, target = p(0f, 0.55f, 0f)), layers = listOf(Layer3("a", "Sahne")))
    }

    // ---------------------------------------------------------------- 3) Sıcak çalışma masası (yumuşak)
    private fun desk(): Model3D {
        val b = B("desk")
        with(b) {
            // Masa tablası (yuvarlatılmış kutu gibi: ince kutu) ve tahta çizgileri
            prim("Masa", PrimitiveKind.CUBE, p(0f, -0.06f, 0f), V3(2.6f, 0.12f, 1.6f), mat(0xFFC8935E, shine = 0.25f))
            for (k in -3..3) line(listOf(p(-1.28f, 0.002f, k * 0.22f), p(1.28f, 0.002f, k * 0.22f)), rgb(0xFFA87445), 0.008f, BrushStyle3.GRAPHITE, plane = "top", opacity = 0.7f)
            // Kupa ve buhar
            lathe("Kupa", listOf(0f to 0f, 0.15f to 0f, 0.16f to 0.02f, 0.16f to 0.3f, 0.145f to 0.3f, 0.145f to 0.04f), p(0.55f, 0f, 0.3f), mat(0xFFF1E4D3, MaterialKind.PLASTIC, 0.5f), capTop = false)
            prim("Kahve", PrimitiveKind.CYLINDER, p(0.55f, 0.27f, 0.3f), V3(0.29f, 0.01f, 0.29f), mat(0xFF5B3A29, shine = 0.6f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 24, 1))
            prim("Kulp", PrimitiveKind.TORUS, p(0.72f, 0.16f, 0.3f), V3(0.13f, 0.13f, 0.13f), mat(0xFFF1E4D3, MaterialKind.PLASTIC, 0.5f), rot = V3(90f, 0f, 0f), spec = PrimitiveSpec(PrimitiveKind.TORUS, 18, 8, thickness = 0.3f))
            line(ring(p(0.55f, 0.18f, 0.3f), X, Z, 0.162f, n = 40, a0 = 0.2f, a1 = 2.9f), rgb(0xFFE07A5F), 0.03f, BrushStyle3.GOUACHE, plane = "top")
            for (s in listOf(-0.05f, 0.05f)) line(curve(p(0.55f + s, 0.34f, 0.3f), p(0.5f + s, 0.5f, 0.3f), p(0.6f + s, 0.66f, 0.3f), p(0.52f + s, 0.82f, 0.3f)), rgb(0xFFFFFFFF), 0.04f, BrushStyle3.WATERCOLOR, opacity = 0.55f)
            // Saksı bitkisi (monstera gibi yapraklar)
            lathe("Saksı", listOf(0f to 0f, 0.14f to 0f, 0.19f to 0.3f, 0f to 0.3f), p(-0.85f, 0f, -0.35f), mat(0xFFE9C46A, MaterialKind.PLASTIC, 0.3f), smooth = true)
            val pc = p(-0.85f, 0.3f, -0.35f)
            val leaf = curve(pc + p(0f, 0f, 0f), pc + p(0.15f, 0.25f, 0.04f), pc + p(0.38f, 0.42f, 0.02f), pc + p(0.2f, 0.45f, -0.02f), pc + p(0.05f, 0.25f, 0f), pc, seg = 5)
            fill(leaf, rgb(0xFF3E8E5E), sym = radial(6, pc))
            line(curve(pc, pc + p(0.18f, 0.3f, 0.02f), pc + p(0.33f, 0.42f, 0.02f)), rgb(0xFF256B45), 0.012f, BrushStyle3.INK, sym = radial(6, pc))
            val leaf2 = curve(pc + p(0f, 0.05f, 0f), pc + p(0.08f, 0.35f, 0.04f), pc + p(0.2f, 0.62f, 0.02f), pc + p(0.02f, 0.5f, -0.02f), pc + p(0f, 0.05f, 0f), seg = 5)
            fill(leaf2, rgb(0xFF57A773), sym = radial(4, pc + p(0f, 0f, 0f)))
            // Kitap yığını
            val books = listOf(0xFF264653 to 0.09f, 0xFFE76F51 to 0.07f, 0xFF2A9D8F to 0.08f)
            var y = 0f
            for ((i, bk) in books.withIndex()) { val (c, h) = bk; prim("Kitap", PrimitiveKind.CUBE, p(-0.2f, y + h / 2, -0.35f), V3(0.6f - i * 0.05f, h, 0.42f - i * 0.03f), mat(c, shine = 0.2f), rot = V3(0f, (i * 9f - 8f), 0f)); line(listOf(p(-0.5f + i * 0.03f, y + h / 2, -0.14f), p(0.08f - i * 0.02f, y + h / 2, -0.12f)), rgb(0xFFF6EEDD), 0.018f, BrushStyle3.PEN); y += h }
            // Defter ve kalem
            prim("Defter", PrimitiveKind.CUBE, p(0.05f, 0.012f, 0.35f), V3(0.55f, 0.024f, 0.4f), mat(0xFFFFFBF2, shine = 0.1f), rot = V3(0f, -12f, 0f))
            for (k in 0 until 5) line(listOf(p(-0.18f + 0.0f, 0.026f, 0.22f + 0.06f * k), p(0.26f, 0.026f, 0.13f + 0.06f * k)), rgb(0xFF9EC5E8), 0.006f, BrushStyle3.PEN, plane = "top")
            line(curve(p(-0.12f, 0.027f, 0.27f), p(-0.02f, 0.027f, 0.22f), p(0.05f, 0.027f, 0.27f), p(0.15f, 0.027f, 0.2f)), rgb(0xFF1E1A24), 0.008f, BrushStyle3.BALLPOINT, plane = "top")
            prim("Kalem", PrimitiveKind.CYLINDER, p(0.2f, 0.04f, 0.55f), V3(0.035f, 0.45f, 0.035f), mat(0xFFF4A261, MaterialKind.PLASTIC, 0.4f), rot = V3(90f, 60f, 0f), spec = PrimitiveSpec(PrimitiveKind.PRISM6.let { PrimitiveKind.CYLINDER }, 6, 1))
            // Masa lambası
            val metal = mat(0xFF2F4858, MaterialKind.METAL, 0.6f)
            prim("Lamba tabanı", PrimitiveKind.CYLINDER, p(0.75f, 0.02f, -0.45f), V3(0.3f, 0.04f, 0.3f), metal, spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 24, 1))
            prim("Kol", PrimitiveKind.CYLINDER, p(0.72f, 0.35f, -0.45f), V3(0.03f, 0.7f, 0.03f), metal, rot = V3(0f, 0f, 8f))
            prim("Kol 2", PrimitiveKind.CYLINDER, p(0.55f, 0.75f, -0.45f), V3(0.03f, 0.45f, 0.03f), metal, rot = V3(0f, 0f, 62f))
            prim("Başlık", PrimitiveKind.CONE, p(0.37f, 0.78f, -0.45f), V3(0.26f, 0.22f, 0.26f), metal, rot = V3(0f, 0f, 150f), spec = PrimitiveSpec(PrimitiveKind.CONE, 20, 1, top = 0.35f))
            prim("Ampul", PrimitiveKind.SPHERE, p(0.33f, 0.7f, -0.45f), V3(0.1f, 0.1f, 0.1f), mat(0xFFFFF3C4, MaterialKind.GLOW))
            fill(ring(p(0.2f, 0.004f, -0.25f), X, Z, 0.5f, 0.35f, 32), rgb(0xFFFFE9A8), opacity = 0.35f, kind = MaterialKind.GLOW)
            // Pencere ışığı süsü: yıldızlı küçük bardak/mum
            prim("Mum", PrimitiveKind.CYLINDER, p(-0.75f, 0.07f, 0.45f), V3(0.16f, 0.14f, 0.16f), mat(0xFF9AD1D4, MaterialKind.GLASS, 0.8f, 0.8f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 20, 1))
            prim("Alev", PrimitiveKind.SPHERE, p(-0.75f, 0.18f, 0.45f), V3(0.035f, 0.07f, 0.035f), mat(0xFFFFC94A, MaterialKind.GLOW))
        }
        return Model3D("desk", "Çalışma masası", b.parts, b.strokes,
            scene = SceneSettings(light = Light(yaw = -30f, pitch = 50f, intensity = 0.95f, ambient = 0.36f, color = rgb(0xFFFFF0DC)), shadow = true, edges = true, edgeColor = rgb(0xFF3A2E28), background = rgb(0xFFF3E6D8), ground = false,
                lights = listOf(Light(yaw = 60f, pitch = 60f, intensity = 0.45f, ambient = 0f, color = rgb(0xFFFFD27A))), exposure = 1f),
            camera = Camera3(yaw = 26f, pitch = 30f, persp = 0.35f, zoom = 0.62f, target = p(0f, 0.3f, 0f)), layers = listOf(Layer3("a", "Sahne")))
    }


    private fun scene(id: String, name: String, b: B, bg: Long, key: Light, extra: List<Light>, cam: Camera3, edge: Long = 0xFF1E1A24, exposure: Float = 1f) =
        Model3D(id, name, b.parts, b.strokes, scene = SceneSettings(light = key, shadow = true, edges = true, edgeColor = rgb(edge), background = rgb(bg), ground = false, lights = extra, exposure = exposure),
            camera = cam, layers = listOf(Layer3("a", "Sahne")))
    private fun L(yaw: Float, pitch: Float, i: Float, amb: Float, c: Long) = Light(yaw = yaw, pitch = pitch, intensity = i, ambient = amb, color = rgb(c))
    private fun cam(t: V3, yaw: Float = 26f, pitch: Float = 22f, zoom: Float = 0.6f) = Camera3(yaw = yaw, pitch = pitch, persp = 0.35f, zoom = zoom, target = t)
    private fun B.star4(c: V3, r: Float, col: Long = 0xFFFFF59D) { line(listOf(c - Y * r, c + Y * r), rgb(col), 0.014f, BrushStyle3.GOUACHE); line(listOf(c - X * r * 0.7f, c + X * r * 0.7f), rgb(col), 0.014f, BrushStyle3.GOUACHE) }
    private fun sp(n: Int = 14) = PrimitiveSpec(PrimitiveKind.SPHERE, n, n / 2 + 1)
    private fun cy(n: Int = 20) = PrimitiveSpec(PrimitiveKind.CYLINDER, n, 1)

    // 4) Deniz feneri adası
    private fun lighthouse(): Model3D { val b = B("lh"); with(b) {
        lathe("Deniz", listOf(0f to -0.05f, 1.55f to -0.05f, 1.55f to 0f, 0f to 0f), V3.ZERO, mat(0xFF2E86AB, shine = 0.5f), segments = 56)
        for (k in 0 until 7) { val r = 0.95f + 0.09f * k; line(ring(p(0f, 0.006f, 0f), X, Z, r, n = 60, a0 = k * 0.7f, a1 = k * 0.7f + 1.2f), rgb(0xFFBFE6F5), 0.012f, BrushStyle3.PEN, plane = "top") }
        lathe("Kaya", listOf(0f to 0f, 0.85f to 0f, 0.8f to 0.12f, 0.62f to 0.22f, 0.3f to 0.27f, 0f to 0.27f), V3.ZERO, mat(0xFF8C7B6B, shine = 0.1f), segments = 11, smooth = false)
        lathe("Çimen", listOf(0f to 0.27f, 0.5f to 0.27f, 0.45f to 0.3f, 0f to 0.3f), V3.ZERO, mat(0xFF7CB342, shine = 0.1f), segments = 24)
        for ((x, z, r) in listOf(Triple(0.95f, 0.3f, 0.16f), Triple(-0.8f, 0.6f, 0.12f), Triple(0.5f, -0.85f, 0.14f))) prim("Kaya", PrimitiveKind.SPHERE, p(x, 0.02f, z), V3(r * 2, r * 1.2f, r * 1.6f), mat(0xFF7A6A5C), spec = sp(8))
        val c = p(-0.1f, 0.3f, -0.05f)
        for (i in 0 until 5) prim("Kule", PrimitiveKind.CYLINDER, c + Y * (0.12f + 0.24f * i), V3(0.34f - 0.03f * i, 0.24f, 0.34f - 0.03f * i), mat(if (i % 2 == 0) 0xFFF4F1EA else 0xFFD64545, MaterialKind.PLASTIC, 0.3f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 24, 1, top = 0.92f))
        prim("Balkon", PrimitiveKind.CYLINDER, c + Y * 1.25f, V3(0.36f, 0.04f, 0.36f), mat(0xFF263238, MaterialKind.METAL, 0.5f), spec = cy(24))
        prim("Fener", PrimitiveKind.CYLINDER, c + Y * 1.37f, V3(0.2f, 0.2f, 0.2f), mat(0xFFFFF3B0, MaterialKind.GLOW), spec = cy(12))
        prim("Çatı", PrimitiveKind.CONE, c + Y * 1.55f, V3(0.28f, 0.18f, 0.28f), mat(0xFFD64545, MaterialKind.PLASTIC, 0.3f), spec = PrimitiveSpec(PrimitiveKind.CONE, 16, 1, top = 0f))
        line(ring(c + Y * 1.3f, X, Z, 0.18f, n = 24), rgb(0xFF263238), 0.01f, BrushStyle3.PEN, plane = "top")
        val lc = c + Y * 1.37f
        for (k in 0 until 4) { line(listOf(lc, lc + p(1.4f, 0.12f - 0.08f * k, 0.5f + 0.04f * k)), rgb(0xFFFFF59D), 0.05f + 0.03f * k, BrushStyle3.WATERCOLOR, opacity = 0.45f - 0.08f * k); line(listOf(lc, lc + p(-1.1f, 0.1f - 0.07f * k, -0.6f)), rgb(0xFFFFF59D), 0.04f + 0.03f * k, BrushStyle3.WATERCOLOR, opacity = 0.35f - 0.07f * k) }
        prim("Ev", PrimitiveKind.CUBE, p(0.3f, 0.42f, 0.2f), V3(0.3f, 0.24f, 0.26f), mat(0xFFF4F1EA, shine = 0.2f))
        fill(listOf(p(0.15f, 0.54f, 0.335f), p(0.45f, 0.54f, 0.335f), p(0.3f, 0.66f, 0.335f)), rgb(0xFF37474F))
        fill(listOf(p(0.15f, 0.54f, 0.065f), p(0.45f, 0.54f, 0.065f), p(0.3f, 0.66f, 0.065f)), rgb(0xFF37474F))
        fill(listOf(p(0.15f, 0.54f, 0.065f), p(0.15f, 0.54f, 0.335f), p(0.3f, 0.66f, 0.335f), p(0.3f, 0.66f, 0.065f)), rgb(0xFF455A64))
        fill(listOf(p(0.45f, 0.54f, 0.065f), p(0.45f, 0.54f, 0.335f), p(0.3f, 0.66f, 0.335f), p(0.3f, 0.66f, 0.065f)), rgb(0xFF546E7A))
        fill(listOf(p(0.36f, 0.4f, 0.332f), p(0.42f, 0.4f, 0.332f), p(0.42f, 0.47f, 0.332f), p(0.36f, 0.47f, 0.332f)), rgb(0xFFFFE082), kind = MaterialKind.GLOW)
        // Tekne ve martılar
        lathe("Tekne", listOf(0f to 0f, 0.1f to 0.02f, 0.12f to 0.06f, 0f to 0.06f), p(0.95f, 0f, 0.95f), mat(0xFFF9A825), segments = 10)
        line(listOf(p(0.95f, 0.06f, 0.95f), p(0.95f, 0.4f, 0.95f)), rgb(0xFF5D4037), 0.012f, BrushStyle3.PEN)
        fill(listOf(p(0.96f, 0.1f, 0.95f), p(0.96f, 0.38f, 0.95f), p(1.15f, 0.12f, 0.95f)), rgb(0xFFFFFFFF))
        for ((x, y, z) in listOf(Triple(0.5f, 1.6f, 0.3f), Triple(0.8f, 1.45f, 0.1f), Triple(-0.7f, 1.7f, 0.2f))) line(curve(p(x - 0.08f, y + 0.02f, z), p(x - 0.04f, y + 0.04f, z), p(x, y, z), p(x + 0.04f, y + 0.04f, z), p(x + 0.08f, y + 0.02f, z), seg = 3), rgb(0xFF37474F), 0.01f, BrushStyle3.INK)
    }; return scene("lh", "Deniz feneri adası", b, 0xFFF9D9B8, L(-40f, 40f, 0.95f, 0.35f, 0xFFFFE0B2), listOf(L(150f, 25f, 0.45f, 0f, 0xFF90CAF9)), cam(p(0f, 0.65f, 0f))) }

    // 5) Kış kulübesi
    private fun cabin(): Model3D { val b = B("cab"); with(b) {
        island(1.4f, 0xFFF1F5FA, 0xFF6F6A72, 0xFF4A454E)
        val cx = -0.15f; val cz = -0.2f; val w = 0.42f; val d = 0.35f; val wh = 0.42f; val rh = 0.75f
        prim("Duvar", PrimitiveKind.CUBE, p(cx, wh / 2, cz), V3(w * 2, wh, d * 2), mat(0xFF8D5A3B, shine = 0.15f))
        for (k in 1..4) line(listOf(p(cx - w, wh * k / 5f, cz + d + 0.003f), p(cx + w, wh * k / 5f, cz + d + 0.003f)), rgb(0xFF5D3A22), 0.01f, BrushStyle3.PEN)
        fill(listOf(p(cx - w, wh, cz + d), p(cx + w, wh, cz + d), p(cx, rh, cz + d)), rgb(0xFF7A4B2E))
        fill(listOf(p(cx - w, wh, cz - d), p(cx + w, wh, cz - d), p(cx, rh, cz - d)), rgb(0xFF7A4B2E))
        val e = 0.08f
        fill(listOf(p(cx - w - e, wh - 0.03f, cz - d - e), p(cx - w - e, wh - 0.03f, cz + d + e), p(cx, rh + 0.02f, cz + d + e), p(cx, rh + 0.02f, cz - d - e)), rgb(0xFFF7FAFF))
        fill(listOf(p(cx + w + e, wh - 0.03f, cz - d - e), p(cx + w + e, wh - 0.03f, cz + d + e), p(cx, rh + 0.02f, cz + d + e), p(cx, rh + 0.02f, cz - d - e)), rgb(0xFFE3ECF7))
        fill(listOf(p(cx - 0.3f, 0.12f, cz + d + 0.004f), p(cx - 0.12f, 0.12f, cz + d + 0.004f), p(cx - 0.12f, 0.3f, cz + d + 0.004f), p(cx - 0.3f, 0.3f, cz + d + 0.004f)), rgb(0xFFFFC857), kind = MaterialKind.GLOW)
        fill(listOf(p(cx + 0.08f, 0f, cz + d + 0.004f), p(cx + 0.28f, 0f, cz + d + 0.004f), p(cx + 0.28f, 0.32f, cz + d + 0.004f), p(cx + 0.08f, 0.32f, cz + d + 0.004f)), rgb(0xFF4E2E1B))
        line(listOf(p(cx - 0.21f, 0.12f, cz + d + 0.006f), p(cx - 0.21f, 0.3f, cz + d + 0.006f)), rgb(0xFF5D3A22), 0.01f); line(listOf(p(cx - 0.3f, 0.21f, cz + d + 0.006f), p(cx - 0.12f, 0.21f, cz + d + 0.006f)), rgb(0xFF5D3A22), 0.01f)
        prim("Baca", PrimitiveKind.CUBE, p(cx + 0.22f, 0.72f, cz - 0.1f), V3(0.11f, 0.3f, 0.11f), mat(0xFF9E9E9E))
        prim("Baca karı", PrimitiveKind.CUBE, p(cx + 0.22f, 0.88f, cz - 0.1f), V3(0.13f, 0.03f, 0.13f), mat(0xFFFFFFFF))
        line(curve(p(cx + 0.22f, 0.92f, cz - 0.1f), p(cx + 0.15f, 1.15f, cz - 0.1f), p(cx + 0.3f, 1.4f, cz - 0.12f), p(cx + 0.18f, 1.7f, cz - 0.15f)), rgb(0xFFCFD8DC), 0.09f, BrushStyle3.WATERCOLOR, opacity = 0.6f)
        for ((q, h) in listOf(p(0.8f, 0f, -0.55f) to 1.2f, p(0.95f, 0f, 0.3f) to 0.8f, p(-0.95f, 0f, 0.35f) to 0.95f, p(-0.85f, 0f, -0.75f) to 0.7f)) pine(q, h, 0xFF2E5E4E, 0xFFEFF5FB)
        prim("Kardan adam", PrimitiveKind.SPHERE, p(0.35f, 0.14f, 0.7f), V3(0.28f, 0.28f, 0.28f), mat(0xFFFFFFFF), spec = sp())
        prim("Kardan adam", PrimitiveKind.SPHERE, p(0.35f, 0.36f, 0.7f), V3(0.2f, 0.2f, 0.2f), mat(0xFFFFFFFF), spec = sp())
        prim("Burun", PrimitiveKind.CONE, p(0.35f, 0.37f, 0.81f), V3(0.03f, 0.08f, 0.03f), mat(0xFFFF7043), rot = V3(90f, 0f, 0f))
        prim("Atkı", PrimitiveKind.TORUS, p(0.35f, 0.27f, 0.7f), V3(0.2f, 0.2f, 0.2f), mat(0xFFD32F2F), spec = PrimitiveSpec(PrimitiveKind.TORUS, 18, 6, thickness = 0.25f))
        for (s in listOf(-1f, 1f)) prim("Göz", PrimitiveKind.SPHERE, p(0.35f + 0.035f * s, 0.4f, 0.79f), V3(0.02f, 0.02f, 0.02f), mat(0xFF212121), spec = sp(6))
        for (k in 0 until 40) { val q = p(-1.3f + (k * 37 % 26) / 10f, 0.2f + (k * 53 % 19) / 10f, -0.9f + (k * 29 % 18) / 10f); line(listOf(q, q + p(0.003f, 0.003f, 0f)), rgb(0xFFFFFFFF), 0.025f, BrushStyle3.GOUACHE) }
        fill(curve(p(cx + 0.18f, 0.005f, cz + d), p(0.2f, 0.005f, 0.5f), p(0.1f, 0.005f, 1.35f), p(0.3f, 0.005f, 1.35f), p(0.35f, 0.005f, 0.5f), p(cx + 0.28f, 0.005f, cz + d), seg = 5), rgb(0xFFD6E0EC))
    }; return scene("cab", "Kış kulübesi", b, 0xFF3B4A63, L(-35f, 45f, 0.85f, 0.38f, 0xFFDDE8FF), listOf(L(25f, 12f, 0.5f, 0f, 0xFFFFB74D)), cam(p(0f, 0.5f, 0f))) }

    // 6) Küçük gezegen
    private fun planet(): Model3D { val b = B("pl"); with(b) {
        prim("Gezegen", PrimitiveKind.SPHERE, p(0f, 0f, 0f), V3(1.6f, 1.6f, 1.6f), mat(0xFF4FC3F7, shine = 0.3f), spec = sp(40))
        for ((a, e, r) in listOf(Triple(0.3f, 0.4f, 0.32f), Triple(2.2f, -0.2f, 0.4f), Triple(4.0f, 0.7f, 0.28f), Triple(5.2f, -0.6f, 0.25f))) {
            val n = V3(cos(e) * cos(a), sin(e), cos(e) * sin(a)); val c = n * 0.8f
            prim("Kıta", PrimitiveKind.SPHERE, c, V3(r * 2f, r * 2f, r * 2f) , mat(0xFF7CB342, shine = 0.1f), spec = sp(16))
        }
        prim("Halka", PrimitiveKind.TORUS, p(0f, 0f, 0f), V3(2.6f, 2.6f, 2.6f), mat(0xFFFFCC80, shine = 0.4f), rot = V3(18f, 0f, -14f), spec = PrimitiveSpec(PrimitiveKind.TORUS, 64, 6, thickness = 0.06f))
        val top = p(0f, 0.8f, 0f)
        prim("Ev", PrimitiveKind.CUBE, top + Y * 0.12f, V3(0.24f, 0.2f, 0.22f), mat(0xFFFFF3E0))
        prim("Çatı", PrimitiveKind.PYRAMID, top + Y * 0.3f, V3(0.3f, 0.16f, 0.28f), mat(0xFFE53935, MaterialKind.PLASTIC, 0.3f))
        fill(listOf(top + p(-0.04f, 0.05f, 0.112f), top + p(0.04f, 0.05f, 0.112f), top + p(0.04f, 0.15f, 0.112f), top + p(-0.04f, 0.15f, 0.112f)), rgb(0xFFFFD54F), kind = MaterialKind.GLOW)
        for (q in listOf(p(0.32f, 0.78f, 0.2f), p(-0.3f, 0.78f, -0.15f))) { prim("Ağaç", PrimitiveKind.CYLINDER, q, V3(0.04f, 0.14f, 0.04f), mat(0xFF6D4C41)); prim("Taç", PrimitiveKind.SPHERE, q + Y * 0.14f, V3(0.16f, 0.16f, 0.16f), mat(0xFF388E3C), spec = sp(10)) }
        val rc = p(1.35f, 1.05f, 0.3f)
        prim("Roket", PrimitiveKind.CAPSULE, rc, V3(0.16f, 0.42f, 0.16f), mat(0xFFECEFF1, MaterialKind.METAL, 0.5f), rot = V3(0f, 0f, -35f))
        val up = V3(sin(Math.toRadians(35.0).toFloat()), cos(Math.toRadians(35.0).toFloat()), 0f)
        prim("Burun", PrimitiveKind.CONE, rc + up * 0.27f, V3(0.16f, 0.14f, 0.16f), mat(0xFFE53935, MaterialKind.PLASTIC, 0.4f), rot = V3(0f, 0f, -35f), spec = PrimitiveSpec(PrimitiveKind.CONE, 16, 1, top = 0f))
        prim("Pencere", PrimitiveKind.SPHERE, rc + up * 0.06f + Z * 0.075f, V3(0.07f, 0.07f, 0.02f), mat(0xFF4FC3F7, MaterialKind.GLASS, 0.8f))
        val tail = rc - up * 0.22f
        fill(listOf(tail + p(-0.06f, 0f, 0f), tail + p(0.06f, 0f, 0f), tail - up * 0.35f), rgb(0xFFFFA726), kind = MaterialKind.GLOW, sym = radial(2, tail))
        fill(listOf(tail + p(-0.03f, 0f, 0.001f), tail + p(0.03f, 0f, 0.001f), tail - up * 0.2f), rgb(0xFFFFEB3B), kind = MaterialKind.GLOW, sym = radial(2, tail))
        line(curve(tail - up * 0.3f, p(0.6f, 0.2f, 0.5f), p(0.2f, -0.6f, 0.9f)), rgb(0xFFFFFFFF), 0.03f, BrushStyle3.WATERCOLOR, opacity = 0.5f)
        prim("Ay", PrimitiveKind.SPHERE, p(-1.5f, 0.9f, -0.6f), V3(0.36f, 0.36f, 0.36f), mat(0xFFBDBDBD), spec = sp(20))
        prim("Krater", PrimitiveKind.SPHERE, p(-1.42f, 0.95f, -0.45f), V3(0.08f, 0.08f, 0.04f), mat(0xFF9E9E9E), spec = sp(8))
        for ((q, r) in listOf(p(1.2f, -0.8f, -0.5f) to 0.07f, p(-1.0f, -0.9f, 0.3f) to 0.06f, p(0.5f, 1.6f, -0.8f) to 0.05f, p(-0.6f, 1.5f, 0.2f) to 0.06f, p(1.6f, 0.2f, -0.8f) to 0.05f, p(-1.7f, -0.2f, 0.1f) to 0.05f)) star4(q, r)
        for (k in 0 until 30) { val q = p(-2f + (k * 37 % 40) / 10f, -1.2f + (k * 53 % 30) / 10f, -1f); line(listOf(q, q + p(0.003f, 0.003f, 0f)), rgb(0xFFE1BEE7), 0.02f, BrushStyle3.GOUACHE) }
    }; return scene("pl", "Küçük gezegen", b, 0xFF2A1B4A, L(-45f, 35f, 1f, 0.3f, 0xFFFFF3E0), listOf(L(150f, 20f, 0.6f, 0f, 0xFFB388FF)), cam(p(0f, 0.15f, 0f), pitch = 15f)) }

    // 7) Mercan resifi (cam fanus)
    private fun reef(): Model3D { val b = B("rf"); with(b) {
        lathe("Kaide", listOf(0f to -0.2f, 1.25f to -0.2f, 1.3f to -0.1f, 1.25f to 0f, 0f to 0f), V3.ZERO, mat(0xFF5D4037, shine = 0.3f), segments = 48)
        prim("Kum", PrimitiveKind.DOME, p(0f, 0.06f, 0f), V3(2.3f, 0.25f, 2.3f), mat(0xFFF3D9A4, shine = 0.1f), spec = PrimitiveSpec(PrimitiveKind.DOME, 40, 8))
        val c = p(0.1f, 0.1f, -0.1f)
        line(curve(c, c + p(0.05f, 0.25f, 0f), c + p(0.2f, 0.45f, 0f), c + p(0.15f, 0.7f, 0f)), rgb(0xFFFF6F91), 0.07f, BrushStyle3.GOUACHE, sym = radial(6, c))
        line(curve(c + p(0.05f, 0.25f, 0f), c + p(-0.1f, 0.4f, 0f), c + p(-0.12f, 0.55f, 0f)), rgb(0xFFFF8FA8), 0.05f, BrushStyle3.GOUACHE, sym = radial(6, c))
        val c2 = p(-0.55f, 0.12f, 0.2f)
        for (k in 0 until 7) { val a = TAU * k / 7; prim("Tüp mercan", PrimitiveKind.CYLINDER, c2 + p(0.12f * cos(a), 0.12f + 0.08f * (k % 3), 0.12f * sin(a)), V3(0.08f, 0.25f + 0.08f * (k % 3), 0.08f), mat(0xFFFFB74D, shine = 0.2f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 10, 1, top = 1.3f)) }
        prim("Beyin mercan", PrimitiveKind.DOME, p(0.6f, 0.17f, 0.35f), V3(0.45f, 0.3f, 0.45f), mat(0xFFBA68C8, shine = 0.2f), spec = PrimitiveSpec(PrimitiveKind.DOME, 20, 8))
        for (k in 0 until 6) line(ring(p(0.6f, 0.13f + 0.03f * k, 0.35f), X, Z, 0.2f - 0.03f * k, n = 30), rgb(0xFF8E24AA), 0.01f, BrushStyle3.PEN, plane = "top")
        for ((q, col) in listOf(p(-0.2f, 0.1f, 0.55f) to 0xFF2E7D32, p(0.75f, 0.1f, -0.4f) to 0xFF43A047, p(-0.8f, 0.1f, -0.4f) to 0xFF66BB6A)) for (j in 0 until 3) line(curve(q + p(0.05f * j, 0f, 0f), q + p(0.1f + 0.05f * j, 0.35f, 0f), q + p(-0.05f + 0.05f * j, 0.7f, 0f), q + p(0.08f + 0.05f * j, 1.0f - 0.1f * j, 0f)), rgb(col), 0.05f, BrushStyle3.GOUACHE)
        fun fish(at: V3, s: Float, body: Long, flip: Float = 1f) {
            fill(ring(at, X, Y, 0.14f * s, 0.08f * s, 24), rgb(body))
            fill(listOf(at + p(-0.12f * s * flip, 0f, 0f), at + p(-0.24f * s * flip, 0.08f * s, 0f), at + p(-0.24f * s * flip, -0.08f * s, 0f)), rgb(body))
            for (k in listOf(-0.04f, 0.04f)) line(listOf(at + p(k * s, 0.075f * s, 0.002f), at + p(k * s, -0.075f * s, 0.002f)), rgb(0xFFFFFFFF), 0.018f * s, BrushStyle3.GOUACHE)
            line(listOf(at + p(0.08f * s * flip, 0.02f * s, 0.003f), at + p(0.082f * s * flip, 0.022f * s, 0.003f)), rgb(0xFF111111), 0.02f * s, BrushStyle3.GOUACHE)
        }
        fish(p(-0.3f, 0.9f, 0.3f), 1.3f, 0xFFFF7A1A); fish(p(0.5f, 1.2f, 0.1f), 1f, 0xFFFF7A1A, -1f); fish(p(0.2f, 0.6f, 0.6f), 0.8f, 0xFFFFD54F)
        for (k in 0 until 8) prim("Kabarcık", PrimitiveKind.SPHERE, p(-0.5f + 0.04f * k, 0.5f + 0.15f * k, 0.1f), V3(0.05f, 0.05f, 0.05f) * (1f - k * 0.06f), mat(0xFFE1F5FE, MaterialKind.GLASS, 0.9f, 0.7f), spec = sp(8))
        prim("Kabuk", PrimitiveKind.CONE, p(0.3f, 0.1f, 0.75f), V3(0.12f, 0.16f, 0.12f), mat(0xFFFFCCBC), rot = V3(70f, 20f, 0f), spec = PrimitiveSpec(PrimitiveKind.CONE, 10, 1, top = 0f))
        prim("Deniz yıldızı", PrimitiveKind.STAR, p(-0.5f, 0.12f, 0.75f), V3(0.2f, 0.04f, 0.2f), mat(0xFFFF5252))
        prim("Fanus", PrimitiveKind.DOME, p(0f, 0.8f, 0f), V3(2.5f, 3.2f, 2.5f), mat(0xFFB3E5FC, MaterialKind.GLASS, 0.9f, 0.18f), spec = PrimitiveSpec(PrimitiveKind.DOME, 48, 16))
        line(curve(p(-0.75f, 1.0f, 0.9f), p(-0.55f, 1.3f, 0.95f), p(-0.25f, 1.42f, 1.0f)), rgb(0xFFFFFFFF), 0.04f, BrushStyle3.GOUACHE, opacity = 0.8f)
    }; return scene("rf", "Mercan resifi", b, 0xFF0F3D4C, L(-30f, 60f, 0.9f, 0.4f, 0xFFE0F7FA), listOf(L(140f, 30f, 0.5f, 0f, 0xFF80DEEA)), cam(p(0f, 0.7f, 0f), pitch = 18f)) }

    // 8) Pastane vitrini
    private fun bakery(): Model3D { val b = B("bk"); with(b) {
        prim("Tezgâh", PrimitiveKind.CUBE, p(0f, -0.06f, 0f), V3(2.6f, 0.12f, 1.4f), mat(0xFFF8E1E7, MaterialKind.PLASTIC, 0.4f))
        for (k in -5..5) line(listOf(p(k * 0.24f, 0.002f, -0.7f), p(k * 0.24f, 0.002f, 0.7f)), rgb(0xFFF1C6D3), 0.01f, BrushStyle3.PEN, plane = "top")
        // Üç katlı pasta standı
        lathe("Stand", listOf(0f to 0f, 0.3f to 0f, 0.3f to 0.03f, 0.05f to 0.04f, 0.05f to 0.12f, 0.55f to 0.12f, 0.55f to 0.15f, 0f to 0.15f), p(-0.35f, 0f, -0.1f), mat(0xFFFFFFFF, MaterialKind.PLASTIC, 0.5f))
        val cc = p(-0.35f, 0.15f, -0.1f)
        val tiers = listOf(Triple(0.45f, 0.22f, 0xFFF8BBD0), Triple(0.33f, 0.2f, 0xFFFFF3E0), Triple(0.22f, 0.18f, 0xFFF8BBD0))
        var y = 0f
        for ((r, h, col) in tiers) {
            prim("Kat", PrimitiveKind.CYLINDER, cc + Y * (y + h / 2), V3(r * 2, h, r * 2), mat(col, shine = 0.2f), spec = cy(36))
            prim("Krema", PrimitiveKind.TORUS, cc + Y * (y + h), V3(r * 2, r * 2, r * 2), mat(0xFFFFFFFF, shine = 0.3f), spec = PrimitiveSpec(PrimitiveKind.TORUS, 36, 8, thickness = 0.08f))
            line(ring(cc + Y * (y + h * 0.5f), X, Z, r + 0.003f, n = 48), rgb(0xFFE91E63), 0.02f, BrushStyle3.GOUACHE, plane = "top")
            y += h
        }
        for (k in 0 until 6) { val a = TAU * k / 6; prim("Kiraz", PrimitiveKind.SPHERE, cc + p(0.15f * cos(a), y + 0.04f, 0.15f * sin(a)), V3(0.07f, 0.07f, 0.07f), mat(0xFFD50000, MaterialKind.PLASTIC, 0.7f), spec = sp(10)) }
        // Cupcake'ler
        for ((x, z, col) in listOf(Triple(0.35f, 0.35f, 0xFFB39DDB), Triple(0.65f, 0.15f, 0xFFA5D6A7), Triple(0.45f, -0.05f, 0xFFFFCC80))) {
            lathe("Kap", listOf(0f to 0f, 0.09f to 0f, 0.12f to 0.14f, 0f to 0.14f), p(x, 0f, z), mat(0xFFE57373, shine = 0.2f), segments = 12, smooth = false)
            prim("Krema", PrimitiveKind.CONE, p(x, 0.22f, z), V3(0.26f, 0.18f, 0.26f), mat(col, shine = 0.3f), spec = PrimitiveSpec(PrimitiveKind.CONE, 20, 1, top = 0.2f))
            prim("Krema taban", PrimitiveKind.SPHERE, p(x, 0.16f, z), V3(0.26f, 0.1f, 0.26f), mat(col, shine = 0.3f), spec = sp(16))
            for (k in 0 until 6) { val q = p(x + 0.06f * cos(k * 1.1f), 0.24f + 0.02f * k % 0.06f, z + 0.06f * sin(k * 1.1f) + 0.09f); line(listOf(q, q + p(0.015f, 0.01f, 0f)), rgb(listOf(0xFFFFEB3BL, 0xFF29B6F6L, 0xFFEF5350L)[k % 3]), 0.012f, BrushStyle3.PEN) }
        }
        // Makaronlar
        val macs = listOf(0xFFF48FB1, 0xFFAED581, 0xFFFFE082, 0xFF90CAF9, 0xFFCE93D8)
        for ((k, col) in macs.withIndex()) { val q = p(0.2f + 0.16f * k, 0.04f, -0.45f); prim("Makaron", PrimitiveKind.SPHERE, q, V3(0.13f, 0.045f, 0.13f), mat(col, shine = 0.2f), spec = sp(14)); prim("Makaron", PrimitiveKind.SPHERE, q + Y * 0.05f, V3(0.13f, 0.045f, 0.13f), mat(col, shine = 0.2f), spec = sp(14)); prim("Dolgu", PrimitiveKind.CYLINDER, q + Y * 0.025f, V3(0.11f, 0.02f, 0.11f), mat(0xFFFFFFFF), spec = cy(14)) }
        // Cam fanus altında kruvasan yerine çörek
        lathe("Tabak", listOf(0f to 0f, 0.22f to 0f, 0.25f to 0.02f, 0f to 0.02f), p(-0.95f, 0f, 0.35f), mat(0xFFFFFFFF, MaterialKind.PLASTIC, 0.5f))
        prim("Çörek", PrimitiveKind.TORUS, p(-0.95f, 0.07f, 0.35f), V3(0.3f, 0.3f, 0.3f), mat(0xFFD7A05A, shine = 0.3f), spec = PrimitiveSpec(PrimitiveKind.TORUS, 24, 10, thickness = 0.35f))
        prim("Sır", PrimitiveKind.TORUS, p(-0.95f, 0.1f, 0.35f), V3(0.29f, 0.2f, 0.29f), mat(0xFF6D4C41, shine = 0.5f), spec = PrimitiveSpec(PrimitiveKind.TORUS, 24, 8, thickness = 0.3f))
        prim("Fanus", PrimitiveKind.DOME, p(-0.95f, 0.27f, 0.35f), V3(0.56f, 1.0f, 0.56f), mat(0xFFE1F5FE, MaterialKind.GLASS, 0.9f, 0.25f), spec = PrimitiveSpec(PrimitiveKind.DOME, 28, 10))
        prim("Tutamak", PrimitiveKind.SPHERE, p(-0.95f, 0.53f, 0.35f), V3(0.06f, 0.06f, 0.06f), mat(0xFFE1F5FE, MaterialKind.GLASS, 0.9f, 0.6f), spec = sp(8))
        // Tabela
        prim("Tabela", PrimitiveKind.CUBE, p(0.95f, 0.22f, -0.35f), V3(0.42f, 0.3f, 0.03f), mat(0xFF4E342E), rot = V3(-12f, -20f, 0f))
        line(curve(p(0.82f, 0.25f, -0.32f), p(0.9f, 0.3f, -0.32f), p(0.98f, 0.22f, -0.35f), p(1.06f, 0.27f, -0.38f)), rgb(0xFFFFFFFF), 0.014f, BrushStyle3.CALLIGRAPHY)
    }; return scene("bk", "Pastane vitrini", b, 0xFFFCE4EC, L(-35f, 55f, 1f, 0.4f, 0xFFFFF8E1), listOf(L(150f, 35f, 0.35f, 0f, 0xFFF8BBD0)), cam(p(-0.1f, 0.3f, 0f), pitch = 28f, zoom = 0.85f), edge = 0xFF5D4037) }

    // 9) Oyuncak odası
    private fun toyroom(): Model3D { val b = B("tr"); with(b) {
        prim("Zemin", PrimitiveKind.CUBE, p(0f, -0.05f, 0f), V3(2.4f, 0.1f, 2.4f), mat(0xFFD7B48A, shine = 0.2f))
        for (k in -5..5) line(listOf(p(-1.2f, 0.002f, k * 0.22f), p(1.2f, 0.002f, k * 0.22f)), rgb(0xFFB08A60), 0.008f, BrushStyle3.PEN, plane = "top")
        prim("Arka duvar", PrimitiveKind.CUBE, p(0f, 0.8f, -1.25f), V3(2.4f, 1.7f, 0.1f), mat(0xFFB3E5FC, shine = 0.1f))
        prim("Sol duvar", PrimitiveKind.CUBE, p(-1.25f, 0.8f, 0f), V3(0.1f, 1.7f, 2.6f), mat(0xFFFFE0B2, shine = 0.1f))
        for (k in 0 until 8) line(listOf(p(-1.19f, 0.1f + 0.2f * k, -1.2f), p(-1.19f, 0.1f + 0.2f * k, 1.25f)), rgb(0xFFFFCC80), 0.01f, BrushStyle3.PEN, plane = "side", opacity = 0.7f)
        fill(listOf(p(0.2f, 0.75f, -1.195f), p(0.85f, 0.75f, -1.195f), p(0.85f, 1.35f, -1.195f), p(0.2f, 1.35f, -1.195f)), rgb(0xFF81D4FA))
        line(listOf(p(0.2f, 0.75f, -1.19f), p(0.85f, 0.75f, -1.19f), p(0.85f, 1.35f, -1.19f), p(0.2f, 1.35f, -1.19f), p(0.2f, 0.75f, -1.19f)), rgb(0xFFFFFFFF), 0.04f, BrushStyle3.GOUACHE)
        line(listOf(p(0.525f, 0.75f, -1.188f), p(0.525f, 1.35f, -1.188f)), rgb(0xFFFFFFFF), 0.03f, BrushStyle3.GOUACHE)
        fill(ring(p(0.7f, 1.2f, -1.19f), X, Y, 0.08f, n = 20), rgb(0xFFFFEE58), kind = MaterialKind.GLOW)
        // Uçurtma duvarda
        val kc = p(-1.19f, 1.1f, -0.3f)
        fill(listOf(kc + p(0f, 0.25f, 0f), kc + p(0f, 0f, 0.18f), kc + p(0f, -0.3f, 0f), kc + p(0f, 0f, -0.18f)), rgb(0xFFEF5350))
        line(listOf(kc + p(0.004f, 0.25f, 0f), kc + p(0.004f, -0.3f, 0f)), rgb(0xFFFFFFFF), 0.012f); line(listOf(kc + p(0.004f, 0f, 0.18f), kc + p(0.004f, 0f, -0.18f)), rgb(0xFFFFFFFF), 0.012f)
        line(curve(kc + p(0.005f, -0.3f, 0f), kc + p(0.005f, -0.45f, 0.1f), kc + p(0.005f, -0.6f, -0.05f), kc + p(0.005f, -0.75f, 0.08f)), rgb(0xFF5C6BC0), 0.012f, BrushStyle3.PEN)
        fill(ring(p(0.1f, 0.005f, 0.2f), X, Z, 0.7f, 0.55f, 40), rgb(0xFF9575CD))
        line(ring(p(0.1f, 0.01f, 0.2f), X, Z, 0.6f, 0.46f, 40), rgb(0xFFFFF59D), 0.02f, BrushStyle3.GOUACHE, plane = "top")
        // Bloklar
        val blocks = listOf(Triple(p(0.5f, 0.1f, 0.5f), 0xFFE53935, 10f), Triple(p(0.72f, 0.1f, 0.45f), 0xFF1E88E5, -8f), Triple(p(0.6f, 0.3f, 0.48f), 0xFFFDD835, 20f), Triple(p(0.3f, 0.1f, 0.75f), 0xFF43A047, 35f))
        for ((q, col, r) in blocks) { prim("Blok", PrimitiveKind.CUBE, q, V3(0.2f, 0.2f, 0.2f), mat(col, MaterialKind.PLASTIC, 0.4f), rot = V3(0f, r, 0f)) }
        // Ayıcık
        val bc = p(-0.45f, 0f, -0.3f); val fur = mat(0xFFA1887F, shine = 0.1f)
        prim("Gövde", PrimitiveKind.SPHERE, bc + Y * 0.22f, V3(0.36f, 0.42f, 0.32f), fur, spec = sp(20))
        prim("Baş", PrimitiveKind.SPHERE, bc + Y * 0.55f, V3(0.32f, 0.3f, 0.3f), fur, spec = sp(20))
        for (s in listOf(-1f, 1f)) { prim("Kulak", PrimitiveKind.SPHERE, bc + p(0.12f * s, 0.7f, 0f), V3(0.11f, 0.11f, 0.08f), fur, spec = sp(10)); prim("Kol", PrimitiveKind.CAPSULE, bc + p(0.2f * s, 0.28f, 0.05f), V3(0.1f, 0.24f, 0.1f), fur, rot = V3(20f, 0f, -30f * s)); prim("Bacak", PrimitiveKind.SPHERE, bc + p(0.12f * s, 0.06f, 0.14f), V3(0.13f, 0.12f, 0.18f), fur, spec = sp(10)); prim("Göz", PrimitiveKind.SPHERE, bc + p(0.06f * s, 0.6f, 0.14f), V3(0.035f, 0.035f, 0.02f), mat(0xFF212121, shine = 0.8f), spec = sp(6)) }
        prim("Burun", PrimitiveKind.SPHERE, bc + p(0f, 0.52f, 0.14f), V3(0.11f, 0.08f, 0.08f), mat(0xFFD7CCC8), spec = sp(10))
        prim("Papyon", PrimitiveKind.PRISM3, bc + p(0f, 0.4f, 0.15f), V3(0.16f, 0.04f, 0.06f), mat(0xFFE53935), rot = V3(90f, 0f, 0f))
        // Top
        prim("Top", PrimitiveKind.SPHERE, p(0.75f, 0.16f, -0.35f), V3(0.32f, 0.32f, 0.32f), mat(0xFFFFFFFF, MaterialKind.PLASTIC, 0.5f), spec = sp(24))
        line(ring(p(0.75f, 0.16f, -0.35f), X, Y, 0.162f, n = 40), rgb(0xFFE53935), 0.04f, BrushStyle3.GOUACHE)
        line(ring(p(0.75f, 0.16f, -0.35f), Z, Y, 0.162f, n = 40), rgb(0xFF1E88E5), 0.04f, BrushStyle3.GOUACHE)
        // Raf ve kitaplar
        prim("Raf", PrimitiveKind.CUBE, p(-1.1f, 0.6f, 0.6f), V3(0.2f, 0.04f, 0.7f), mat(0xFFFFFFFF))
        for (k in 0 until 5) prim("Kitap", PrimitiveKind.CUBE, p(-1.1f, 0.71f, 0.35f + 0.1f * k), V3(0.14f, 0.18f + 0.02f * (k % 2), 0.07f), mat(listOf(0xFFEF5350L, 0xFF42A5F5L, 0xFF66BB6AL, 0xFFFFCA28L, 0xFFAB47BCL)[k]))
    }; return scene("tr", "Oyuncak odası", b, 0xFFFFF8E7, L(-30f, 55f, 0.95f, 0.42f, 0xFFFFF8E1), listOf(L(60f, 30f, 0.4f, 0f, 0xFFB3E5FC)), cam(p(0f, 0.55f, 0f), yaw = 35f, pitch = 26f)) }

    // 10) Çöl vahası
    private fun oasis(): Model3D { val b = B("oa"); with(b) {
        island(1.45f, 0xFFF0C27B, 0xFFB5835A, 0xFF8A5E3C)
        for ((q, s) in listOf(p(-0.7f, -0.05f, -0.6f) to 0.9f, p(0.8f, -0.05f, -0.7f) to 0.7f, p(-0.95f, -0.05f, 0.4f) to 0.5f)) prim("Tepe", PrimitiveKind.SPHERE, q, V3(s * 1.2f, s * 0.7f, s * 0.9f), mat(0xFFE8B06A, shine = 0.1f), spec = sp(24))
        fill(ring(p(0.25f, 0.007f, 0.3f), X, Z, 0.5f, 0.35f, 36), rgb(0xFF26C6DA), opacity = 0.92f, kind = MaterialKind.GLASS)
        line(ring(p(0.25f, 0.01f, 0.3f), X, Z, 0.5f, 0.35f, 36), rgb(0xFFA5D6A7), 0.05f, BrushStyle3.LEAVES)
        fun palm(base: V3, h: Float, lean: Float) {
            val top = base + p(lean, h, 0.05f)
            line(curve(base, base + p(lean * 0.2f, h * 0.4f, 0f), base + p(lean * 0.6f, h * 0.75f, 0.03f), top), rgb(0xFF8D6E63), 0.07f, BrushStyle3.GOUACHE)
            for (k in 0 until 9) { val q = base + p(lean * k / 9f * k / 9f, h * k / 9f, 0f); line(listOf(q + p(-0.035f, 0f, 0.03f), q + p(0.035f, 0.02f, 0.03f)), rgb(0xFF5D4037), 0.01f, BrushStyle3.PEN) }
            val leaf = curve(top, top + p(0.15f, 0.08f, 0.03f), top + p(0.32f, 0.02f, 0.02f), top + p(0.45f, -0.14f, 0f), top + p(0.3f, -0.03f, -0.02f), top + p(0.15f, 0.0f, -0.02f), top, seg = 4)
            fill(leaf, rgb(0xFF43A047), sym = radial(7, top))
            line(curve(top, top + p(0.2f, 0.05f, 0f), top + p(0.42f, -0.12f, 0f)), rgb(0xFF2E7D32), 0.012f, BrushStyle3.INK, sym = radial(7, top))
            for (k in 0 until 3) prim("Hindistancevizi", PrimitiveKind.SPHERE, top + p(0.05f * cos(k * 2.1f), -0.06f, 0.05f * sin(k * 2.1f)), V3(0.07f, 0.07f, 0.07f), mat(0xFF6D4C41), spec = sp(8))
        }
        palm(p(-0.25f, 0f, 0.0f), 1.0f, 0.25f); palm(p(0.75f, 0f, 0.0f), 0.8f, -0.2f); palm(p(-0.1f, 0f, 0.75f), 0.6f, 0.15f)
        for ((q, h) in listOf(p(1.0f, 0f, 0.6f) to 0.4f, p(-0.9f, 0f, 0.9f) to 0.3f)) { prim("Kaktüs", PrimitiveKind.CAPSULE, q + Y * (h / 2), V3(0.12f, h, 0.12f), mat(0xFF66BB6A, shine = 0.2f)); prim("Kol", PrimitiveKind.CAPSULE, q + p(0.08f, h * 0.55f, 0f), V3(0.07f, h * 0.4f, 0.07f), mat(0xFF66BB6A, shine = 0.2f), rot = V3(0f, 0f, -40f)) }
        lathe("Çadır", listOf(0f to 0f, 0.28f to 0f, 0f to 0.35f), p(0.55f, 0f, -0.35f), mat(0xFFF5F5F5, shine = 0.2f), segments = 8, smooth = false)
        line(ring(p(0.55f, 0.08f, -0.35f), X, Z, 0.22f, n = 16), rgb(0xFFE53935), 0.02f, BrushStyle3.GOUACHE, plane = "top")
        fill(ring(p(-0.6f, 1.8f, -1.3f), X, Y, 0.38f, n = 36), rgb(0xFFFFB74D), opacity = 0.95f, kind = MaterialKind.GLOW)
        for ((q, w) in listOf(p(0.4f, 1.9f, -1.2f) to 0.4f, p(-1.0f, 1.5f, -1.1f) to 0.3f)) line(listOf(q, q + p(w, 0f, 0f)), rgb(0xFFFFF3E0), 0.06f, BrushStyle3.WATERCOLOR, opacity = 0.7f)
    }; return scene("oa", "Çöl vahası", b, 0xFFF7A072, L(-60f, 30f, 1f, 0.35f, 0xFFFFCC80), listOf(L(120f, 20f, 0.45f, 0f, 0xFFCE93D8)), cam(p(0f, 0.5f, 0f))) }

    // 11) Ejderha yuvası
    private fun dragon(): Model3D { val b = B("dr"); with(b) {
        lathe("Taban", listOf(0f to -0.3f, 1.2f to -0.3f, 1.4f to -0.15f, 1.35f to 0f, 0f to 0f), V3.ZERO, mat(0xFF4E4A55, shine = 0.1f), segments = 13, smooth = false)
        for ((q, h, r) in listOf(Triple(p(-0.9f, 0f, -0.5f), 1.3f, 0.35f), Triple(p(-0.4f, 0f, -0.95f), 0.9f, 0.3f), Triple(p(0.8f, 0f, -0.7f), 1.1f, 0.3f), Triple(p(1.0f, 0f, 0.1f), 0.6f, 0.22f))) prim("Kaya", PrimitiveKind.CONE, q + Y * (h / 2), V3(r * 2, h, r * 2), mat(0xFF5E5868, shine = 0.1f), spec = PrimitiveSpec(PrimitiveKind.CONE, 7, 1, top = 0.15f))
        prim("Altın yığını", PrimitiveKind.DOME, p(0f, 0.2f, 0f), V3(1.3f, 0.8f, 1.1f), mat(0xFFFFC107, MaterialKind.METAL, 0.8f), spec = PrimitiveSpec(PrimitiveKind.DOME, 32, 8))
        for (k in 0 until 60) { val a = k * 2.4f; val r = 0.1f + (k % 13) * 0.05f; val q = p(r * cos(a), 0.0f, r * sin(a) * 0.85f); val hy = 0.4f * kotlin.math.sqrt((1f - (r / 0.66f) * (r / 0.66f)).coerceAtLeast(0f))
            prim("Sikke", PrimitiveKind.CYLINDER, q + Y * (hy + 0.01f), V3(0.08f, 0.015f, 0.08f), mat(0xFFFFD54F, MaterialKind.METAL, 0.9f), rot = V3((k * 23 % 40) - 20f, 0f, (k * 17 % 40) - 20f), spec = cy(12)) }
        for ((q, col) in listOf(p(0.35f, 0.15f, 0.35f) to 0xFFE91E63, p(-0.35f, 0.14f, 0.3f) to 0xFF00E5FF, p(0.15f, 0.2f, -0.2f) to 0xFF76FF03, p(-0.5f, 0.05f, 0.55f) to 0xFFAA00FF)) prim("Mücevher", PrimitiveKind.PRISM6, q, V3(0.1f, 0.14f, 0.1f), mat(col, MaterialKind.GLASS, 0.9f, 0.85f), rot = V3(20f, 30f, 10f))
        prim("Sandık", PrimitiveKind.CUBE, p(0.65f, 0.12f, 0.55f), V3(0.36f, 0.24f, 0.24f), mat(0xFF6D4C41), rot = V3(0f, -25f, 0f))
        prim("Sandık kapağı", PrimitiveKind.CYLINDER, p(0.65f, 0.25f, 0.55f), V3(0.24f, 0.36f, 0.24f), mat(0xFF5D4037), rot = V3(0f, -25f, 90f), spec = PrimitiveSpec(PrimitiveKind.CYLINDER, 16, 1))
        prim("Yumurta", PrimitiveKind.SPHERE, p(0f, 0.6f, 0.05f), V3(0.3f, 0.42f, 0.3f), mat(0xFF9C27B0, MaterialKind.GLOW, 0.4f), spec = sp(24))
        for (k in 0 until 7) { val a = k * 0.9f; val q = p(0.15f * cos(a), 0.4f + 0.04f * k % 0.25f, 0.05f + 0.15f * sin(a)); if (sin(a) > -0.2f) line(listOf(q, q + p(0.004f, 0.004f, 0f)), rgb(0xFFEA80FC), 0.04f, BrushStyle3.GOUACHE) }
        for (k in 0 until 3) line(ring(p(0f, 0.5f, 0.05f), X, Z, 0.25f + 0.08f * k, n = 40, a0 = k.toFloat(), a1 = k + 4f), rgb(0xFFE1BEE7), 0.02f, BrushStyle3.WATERCOLOR, plane = "top", opacity = 0.6f)
        // Ejderha kuyruğu yığının etrafında
        val tail = (0..40).map { i -> val t = i / 40f; val a = 2.2f + t * 3.6f; val r = 1.0f - 0.15f * t; p(r * cos(a), 0.12f + 0.06f * sin(t * 12f), r * sin(a)) }
        line(tail, rgb(0xFF2E7D32), 0.16f, BrushStyle3.GOUACHE)
        for (i in 4 until 40 step 4) { val q = tail[i]; line(listOf(q + Y * 0.06f, q + Y * 0.16f), rgb(0xFF1B5E20), 0.04f, BrushStyle3.GOUACHE) }
        fill(listOf(tail.last() + p(0f, 0.12f, 0f), tail.last() + p(0.12f, 0.2f, 0.05f), tail.last() + p(0.05f, 0.02f, 0.1f)), rgb(0xFF1B5E20))
        for ((q, h) in listOf(p(-0.7f, 0f, 0.7f) to 0.25f, p(0.95f, 0f, -0.2f) to 0.2f)) { prim("Mum", PrimitiveKind.CYLINDER, q + Y * (h / 2), V3(0.08f, h, 0.08f), mat(0xFFFFF8E1), spec = cy(12)); prim("Alev", PrimitiveKind.SPHERE, q + Y * (h + 0.05f), V3(0.04f, 0.09f, 0.04f), mat(0xFFFFB300, MaterialKind.GLOW), spec = sp(8)) }
        for (k in 0 until 14) { val q = p(-1.2f + (k * 37 % 24) / 10f, 0.8f + (k * 53 % 14) / 10f, -0.8f + (k * 29 % 10) / 10f); line(listOf(q, q + p(0.003f, 0.003f, 0f)), rgb(0xFFFFD54F), 0.025f, BrushStyle3.GOUACHE) }
    }; return scene("dr", "Ejderha yuvası", b, 0xFF1C1626, L(-30f, 50f, 0.75f, 0.28f, 0xFFFFE0B2), listOf(L(20f, 15f, 0.7f, 0f, 0xFFE040FB), L(170f, 30f, 0.5f, 0f, 0xFF4FC3F7)), cam(p(0f, 0.45f, 0f)), exposure = 1.08f) }


    // 12) Şehir caddesi (mavi saat)
    private fun hsh(a: Int, b: Int, c: Int) = ((a * 73856093) xor (b * 19349663) xor (c * 83492791)).let { if (it < 0) -it else it }
    private fun B.box(x0: Float, x1: Float, y0: Float, y1: Float, z: Float, c: Int, kind: MaterialKind? = null, op: Float = 1f) = fill(listOf(p(x0, y0, z), p(x1, y0, z), p(x1, y1, z), p(x0, y1, z)), c, opacity = op, kind = kind)
    private fun B.rect(x0: Float, x1: Float, y0: Float, y1: Float, z: Float, c: Int, w: Float = 0.006f) = line(listOf(p(x0, y0, z), p(x1, y0, z), p(x1, y1, z), p(x0, y1, z), p(x0, y0, z)), c, w, BrushStyle3.INK)
    private fun B.ground(x0: Float, x1: Float, z0: Float, z1: Float, y: Float, c: Int, kind: MaterialKind? = null, op: Float = 1f) = fill(listOf(p(x0, y, z0), p(x0, y, z1), p(x1, y, z1), p(x1, y, z0)), c, opacity = op, kind = kind)

    private fun B.building(i: Int, x: Float, w: Float, h: Float, d: Float, zc: Float, wall: Long, trim: Long, floors: Int, cols: Int, shop: Long, awn: Long, roof: Int, arched: Boolean = false) {
        val zf = zc + d / 2 + 0.004f; val xl = x - w / 2; val xr = x + w / 2
        prim("Bina", PrimitiveKind.CUBE, p(x, h / 2, zc), V3(w, h, d), mat(wall, shine = 0.12f))
        prim("Korniş", PrimitiveKind.CUBE, p(x, h + 0.015f, zc + 0.01f), V3(w + 0.04f, 0.03f, d + 0.04f), mat(trim, shine = 0.2f))
        prim("Kat bandı", PrimitiveKind.CUBE, p(x, 0.255f, zc + 0.008f), V3(w + 0.01f, 0.018f, d + 0.016f), mat(trim, shine = 0.2f))
        // Dükkân cephesi
        box(xl + 0.03f, xr - 0.03f, 0.0f, 0.245f, zf, rgb(0xFF2A2630))
        box(xl + 0.05f, xr - 0.13f, 0.03f, 0.19f, zf + 0.002f, rgb(0xFFFFE2A6), MaterialKind.GLOW, 0.95f)
        for (k in 1 until 3) line(listOf(p(xl + 0.05f + (w - 0.18f) * k / 3f, 0.03f, zf + 0.004f), p(xl + 0.05f + (w - 0.18f) * k / 3f, 0.19f, zf + 0.004f)), rgb(0xFF2A2630), 0.01f, BrushStyle3.PEN)
        box(xr - 0.11f, xr - 0.05f, 0.0f, 0.2f, zf + 0.002f, rgb(0xFF6D4C41))
        line(listOf(p(xr - 0.065f, 0.1f, zf + 0.005f), p(xr - 0.065f, 0.11f, zf + 0.005f)), rgb(0xFFFFD54F), 0.012f, BrushStyle3.PEN)
        // Tabela
        prim("Tabela", PrimitiveKind.CUBE, p(x, 0.222f, zf + 0.012f), V3(w * 0.62f, 0.04f, 0.02f), mat(shop, shine = 0.3f))
        line(listOf(p(x - w * 0.22f, 0.222f, zf + 0.024f), p(x + w * 0.22f, 0.222f, zf + 0.024f)), rgb(0xFFFFF3E0), 0.012f, BrushStyle3.CALLIGRAPHY, opacity = 0.9f)
        // Çizgili tente
        val n = 8; val ay0 = 0.2f; val ay1 = 0.15f; val ad = 0.12f
        for (k in 0 until n) { val a = xl + 0.04f + (w - 0.08f) * k / n; val bx = xl + 0.04f + (w - 0.08f) * (k + 1) / n
            fill(listOf(p(a, ay0, zf + 0.004f), p(bx, ay0, zf + 0.004f), p(bx, ay1, zf + ad), p(a, ay1, zf + ad)), rgb(if (k % 2 == 0) awn else 0xFFF7F1E3))
            fill(listOf(p(a, ay1, zf + ad), p(bx, ay1, zf + ad), p(bx, ay1 - 0.03f, zf + ad), p(a, ay1 - 0.03f, zf + ad)), rgb(if (k % 2 == 0) awn else 0xFFF7F1E3)) }
        line(listOf(p(xl + 0.04f, ay1 - 0.03f, zf + ad), p(xr - 0.04f, ay1 - 0.03f, zf + ad)), INK, 0.006f, BrushStyle3.INK)
        // Pencereler
        val top = h - 0.07f; val bot = 0.3f; val fh = (top - bot) / floors; val cw = (w - 0.08f) / cols
        for (f in 0 until floors) for (c in 0 until cols) {
            val cx = xl + 0.04f + cw * (c + 0.5f); val wy0 = bot + fh * f + fh * 0.2f; val wy1 = wy0 + fh * 0.62f; val ww = cw * 0.52f
            val lit = hsh(i, f, c) % 5 < 2
            val glass = if (lit) rgb(if (hsh(c, i, f) % 2 == 0) 0xFFFFD27A else 0xFFFFE9B0) else rgb(0xFF3C5478)
            box(cx - ww / 2, cx + ww / 2, wy0, wy1, zf, glass, if (lit) MaterialKind.GLOW else MaterialKind.GLASS)
            if (arched) fill(ring(p(cx, wy1, zf), X, Y, ww / 2, n = 10, a0 = 0f, a1 = PI.toFloat()), glass, kind = if (lit) MaterialKind.GLOW else MaterialKind.GLASS)
            line(listOf(p(cx, wy0, zf + 0.002f), p(cx, wy1, zf + 0.002f)), rgb(trim), 0.006f, BrushStyle3.PEN)
            line(listOf(p(cx - ww / 2 - 0.012f, wy0 - 0.008f, zf + 0.004f), p(cx + ww / 2 + 0.012f, wy0 - 0.008f, zf + 0.004f)), rgb(trim), 0.016f, BrushStyle3.PEN)
            if (!arched) rect(cx - ww / 2, cx + ww / 2, wy0, wy1, zf + 0.003f, rgb(0xFF2A2630), 0.005f)
            if (lit && hsh(f, c, i) % 3 == 0) box(cx - ww / 2, cx - ww / 2 + ww * 0.3f, wy0, wy1, zf + 0.002f, rgb(0xFFE57373), op = 0.85f)
            if (f == 0 && c % 2 == 0 && i % 2 == 1) { // balkon saksısı
                prim("Saksı", PrimitiveKind.CUBE, p(cx, wy0 - 0.02f, zf + 0.025f), V3(ww + 0.03f, 0.03f, 0.04f), mat(0xFF8D6E63))
                for (q in 0 until 3) prim("Çiçek", PrimitiveKind.SPHERE, p(cx - ww / 3 + q * ww / 3, wy0, zf + 0.03f), V3(0.035f, 0.03f, 0.03f), mat(if (q == 1) 0xFFEF5350 else 0xFF66BB6A), spec = sp(8))
            }
        }
        // Çatı ögeleri
        when (roof) {
            0 -> { prim("Su deposu", PrimitiveKind.CYLINDER, p(x - w * 0.2f, h + 0.12f, zc - 0.05f), V3(0.14f, 0.16f, 0.14f), mat(0xFF8D6E63), spec = cy(14))
                   prim("Depo çatısı", PrimitiveKind.CONE, p(x - w * 0.2f, h + 0.24f, zc - 0.05f), V3(0.16f, 0.08f, 0.16f), mat(0xFF5D4037), spec = PrimitiveSpec(PrimitiveKind.CONE, 14, 1, top = 0f))
                   for (s in listOf(-1f, 1f)) line(listOf(p(x - w * 0.2f + 0.05f * s, h + 0.03f, zc - 0.05f), p(x - w * 0.2f + 0.05f * s, h + 0.05f, zc - 0.05f)), INK, 0.01f) }
            1 -> { prim("Klima", PrimitiveKind.CUBE, p(x + w * 0.15f, h + 0.06f, zc), V3(0.14f, 0.08f, 0.1f), mat(0xFFB0BEC5, MaterialKind.METAL, 0.4f))
                   line(listOf(p(x - w * 0.25f, h + 0.03f, zc), p(x - w * 0.25f, h + 0.33f, zc)), INK, 0.008f)
                   line(listOf(p(x - w * 0.25f - 0.05f, h + 0.28f, zc), p(x - w * 0.25f + 0.05f, h + 0.28f, zc)), INK, 0.006f) }
            2 -> { lathe("Kubbe", listOf(0f to 0f, 0.13f to 0f, 0.13f to 0.05f, 0.11f to 0.13f, 0.06f to 0.19f, 0f to 0.21f), p(x + w * 0.25f, h + 0.03f, zc + 0.08f), mat(0xFF4DB6AC, MaterialKind.METAL, 0.5f), segments = 20)
                   line(listOf(p(x + w * 0.25f, h + 0.24f, zc + 0.08f), p(x + w * 0.25f, h + 0.32f, zc + 0.08f)), INK, 0.008f) }
            else -> { prim("Baca", PrimitiveKind.CUBE, p(x - w * 0.3f, h + 0.08f, zc - 0.1f), V3(0.06f, 0.12f, 0.06f), mat(0xFFA1665E))
                   line(curve(p(x - w * 0.3f, h + 0.16f, zc - 0.1f), p(x - w * 0.34f, h + 0.3f, zc - 0.1f), p(x - w * 0.26f, h + 0.45f, zc - 0.1f)), rgb(0xFFB0BEC5), 0.04f, BrushStyle3.WATERCOLOR, opacity = 0.45f) }
        }
    }

    private fun B.car(x: Float, z: Float, body: Long, dir: Float, taxi: Boolean = false) {
        val b = mat(body, MaterialKind.PLASTIC, 0.6f)
        prim("Kasa", PrimitiveKind.CUBE, p(x, 0.085f, z), V3(0.5f, 0.09f, 0.22f), b)
        prim("Kabin", PrimitiveKind.CUBE, p(x - 0.02f * dir, 0.165f, z), V3(0.27f, 0.08f, 0.2f), b)
        for (s in listOf(-1f, 1f)) { val zz = z + s * 0.101f
            box(x - 0.02f * dir - 0.12f, x - 0.02f * dir - 0.005f, 0.135f, 0.195f, zz, rgb(0xFF90A4AE), MaterialKind.GLASS)
            box(x - 0.02f * dir + 0.005f, x - 0.02f * dir + 0.12f, 0.135f, 0.195f, zz, rgb(0xFF90A4AE), MaterialKind.GLASS) }
        for (sx in listOf(-1f, 1f)) for (sz in listOf(-1f, 1f)) { prim("Teker", PrimitiveKind.CYLINDER, p(x + 0.15f * sx, 0.045f, z + 0.105f * sz), V3(0.09f, 0.035f, 0.09f), mat(0xFF212121, shine = 0.3f), rot = V3(90f, 0f, 0f), spec = cy(14))
            prim("Jant", PrimitiveKind.CYLINDER, p(x + 0.15f * sx, 0.045f, z + 0.124f * sz), V3(0.04f, 0.005f, 0.04f), mat(0xFFCFD8DC, MaterialKind.METAL, 0.8f), rot = V3(90f, 0f, 0f), spec = cy(10)) }
        for (sz in listOf(-1f, 1f)) { prim("Far", PrimitiveKind.SPHERE, p(x + 0.25f * dir, 0.09f, z + 0.07f * sz), V3(0.03f, 0.025f, 0.03f), mat(0xFFFFF8E1, MaterialKind.GLOW), spec = sp(8))
            prim("Stop", PrimitiveKind.CUBE, p(x - 0.25f * dir, 0.1f, z + 0.08f * sz), V3(0.01f, 0.02f, 0.04f), mat(0xFFFF1744, MaterialKind.GLOW)) }
        if (taxi) { prim("Taksi lambası", PrimitiveKind.CUBE, p(x - 0.02f * dir, 0.215f, z), V3(0.09f, 0.025f, 0.05f), mat(0xFFFFF59D, MaterialKind.GLOW))
            line(listOf(p(x - 0.22f, 0.085f, z + 0.112f), p(x + 0.22f, 0.085f, z + 0.112f)), INK, 0.012f, BrushStyle3.PEN) }
    }

    private fun B.lamp(x: Float, z: Float, toward: Float) {
        val metal = mat(0xFF263238, MaterialKind.METAL, 0.5f)
        prim("Direk", PrimitiveKind.CYLINDER, p(x, 0.34f, z), V3(0.025f, 0.62f, 0.025f), metal, spec = cy(10))
        prim("Kaide", PrimitiveKind.CYLINDER, p(x, 0.06f, z), V3(0.05f, 0.06f, 0.05f), metal, spec = cy(10))
        val head = p(x, 0.63f, z + 0.14f * toward)
        line(curve(p(x, 0.62f, z), p(x, 0.67f, z + 0.05f * toward), head + Y * 0.02f), rgb(0xFF263238), 0.014f, BrushStyle3.PEN)
        prim("Şapka", PrimitiveKind.CONE, head + Y * 0.01f, V3(0.08f, 0.04f, 0.08f), metal, spec = PrimitiveSpec(PrimitiveKind.CONE, 12, 1, top = 0.3f))
        prim("Ampul", PrimitiveKind.SPHERE, head - Y * 0.02f, V3(0.05f, 0.04f, 0.05f), mat(0xFFFFE082, MaterialKind.GLOW), spec = sp(10))
        fill(ring(p(x, 0.047f, z + 0.14f * toward), X, Z, 0.18f, 0.12f, 24), rgb(0xFFFFE6A0), opacity = 0.16f, kind = MaterialKind.GLOW)
        line(curve(head - Y * 0.04f, head - Y * 0.08f), rgb(0xFFFFF3C4), 0.12f, BrushStyle3.WATERCOLOR, opacity = 0.25f)
    }

    private fun B.tree(x: Float, z: Float, s: Float) {
        prim("Saksı", PrimitiveKind.CUBE, p(x, 0.065f, z), V3(0.16f, 0.05f, 0.16f), mat(0xFF9E9E9E))
        prim("Toprak", PrimitiveKind.CUBE, p(x, 0.091f, z), V3(0.13f, 0.004f, 0.13f), mat(0xFF4E342E))
        prim("Gövde", PrimitiveKind.CYLINDER, p(x, 0.09f + 0.16f * s, z), V3(0.03f, 0.32f * s, 0.03f), mat(0xFF5D4037), spec = cy(8))
        for ((q, r, c) in listOf(Triple(p(0f, 0.42f, 0f), 0.19f, 0xFF3F7D3A), Triple(p(0.08f, 0.36f, 0.05f), 0.14f, 0xFF4E9A45), Triple(p(-0.08f, 0.38f, -0.03f), 0.14f, 0xFF356B31), Triple(p(0.02f, 0.5f, 0.02f), 0.12f, 0xFF5BAA4F)))
            prim("Taç", PrimitiveKind.SPHERE, p(x, 0.09f, z) + q * s, V3(r * 2 * s, r * 1.8f * s, r * 2 * s), mat(c, shine = 0.1f), spec = sp(14))
        for (k in 0 until 5) { val a = k * 1.3f; val q = p(x + 0.12f * s * cos(a), 0.09f + 0.45f * s + 0.05f * sin(k * 2f), z + 0.12f * s * sin(a)); line(listOf(q, q + p(0.004f, 0.004f, 0f)), rgb(0xFFFFE082), 0.02f, BrushStyle3.GOUACHE) }
    }

    private fun street(): Model3D { val b = B("st"); with(b) {
        // Diorama tabanı: toprak katmanları
        prim("Taban", PrimitiveKind.CUBE, p(0f, -0.1f, -0.1f), V3(3.3f, 0.2f, 2.26f), mat(0xFF4E3B33, shine = 0.05f))
        prim("Taban şeridi", PrimitiveKind.CUBE, p(0f, -0.04f, -0.1f), V3(3.31f, 0.05f, 2.27f), mat(0xFF7A6A5E, shine = 0.05f))
        for (k in 0 until 14) { val x = -1.6f + k * 0.24f; line(listOf(p(x, -0.08f, 1.036f), p(x + 0.1f, -0.15f, 1.036f)), rgb(0xFF3A2C26), 0.01f, BrushStyle3.CHARCOAL, opacity = 0.7f) }
        // Arka kaldırım, yol, ön kaldırım
        prim("Arka kaldırım", PrimitiveKind.CUBE, p(0f, 0.02f, -0.9f), V3(3.3f, 0.04f, 0.7f), mat(0xFFB8B0A6, shine = 0.1f))
        prim("Ön kaldırım", PrimitiveKind.CUBE, p(0f, 0.02f, 0.805f), V3(3.3f, 0.04f, 0.43f), mat(0xFFB8B0A6, shine = 0.1f))
        ground(-1.65f, 1.65f, -0.55f, 0.59f, 0.001f, rgb(0xFF3E4350))
        for (z in listOf(-0.55f, 0.59f)) line(listOf(p(-1.65f, 0.041f, z), p(1.65f, 0.041f, z)), rgb(0xFFE0DCD4), 0.012f, BrushStyle3.PEN, plane = "top")
        for (k in 0 until 13) { val x = -1.6f + k * 0.27f; if (x < 0.6f || x > 1.25f) ground(x, x + 0.15f, 0.015f, 0.035f, 0.003f, rgb(0xFFF5F0E6)) }
        for (k in 0 until 7) { val z = -0.48f + k * 0.15f; ground(0.68f, 1.18f, z, z + 0.08f, 0.004f, rgb(0xFFF2EEE6)) }
        for (k in 0 until 22) { val x = -1.6f + k * 0.15f; line(listOf(p(x, 0.041f, 0.6f), p(x, 0.041f, 1.01f)), rgb(0xFF9E958B), 0.005f, BrushStyle3.GRAPHITE, plane = "top", opacity = 0.6f); line(listOf(p(x, 0.041f, -0.56f), p(x, 0.041f, -0.58f)), rgb(0xFF9E958B), 0.004f, BrushStyle3.GRAPHITE, plane = "top", opacity = 0.5f) }
        for (k in 0 until 3) { val z = 0.7f + k * 0.12f; line(listOf(p(-1.64f, 0.041f, z), p(1.64f, 0.041f, z)), rgb(0xFF9E958B), 0.005f, BrushStyle3.GRAPHITE, plane = "top", opacity = 0.6f) }
        // Yol su birikintisi yansıması
        fill(ring(p(-0.2f, 0.004f, 0.35f), X, Z, 0.2f, 0.07f, 24), rgb(0xFF7986CB), opacity = 0.6f, kind = MaterialKind.GLASS)
        // Binalar (arka sıra)
        val zc = -0.93f; val d = 0.5f
        building(0, -1.33f, 0.6f, 1.25f, d, zc, 0xFFC96F53, 0xFFF1E3C8, 4, 3, 0xFF2E7D32, 0xFF2E7D32, 0)
        building(1, -0.78f, 0.5f, 0.92f, d, zc, 0xFFE9D5A7, 0xFF8D6E63, 3, 2, 0xFFAD1457, 0xFFD81B60, 3, arched = true)
        building(2, -0.15f, 0.76f, 1.62f, d, zc, 0xFF7E9CB5, 0xFFECEFF1, 6, 4, 0xFF283593, 0xFF3949AB, 1)
        building(3, 0.47f, 0.48f, 1.05f, d, zc, 0xFFD7A86E, 0xFF5D4037, 3, 2, 0xFFE65100, 0xFFF57C00, 2, arched = true)
        building(4, 1.08f, 0.74f, 1.35f, d, zc, 0xFF9C6B8E, 0xFFF3E5F5, 4, 3, 0xFF00695C, 0xFF00897B, 0)
        // Yan cephe pencereleri (sağ uç)
        for (f in 0 until 4) for (c in 0 until 2) { val z0 = zc - 0.15f + c * 0.2f; val y0 = 0.35f + f * 0.25f
            fill(listOf(p(1.451f, y0, z0), p(1.451f, y0, z0 + 0.09f), p(1.451f, y0 + 0.14f, z0 + 0.09f), p(1.451f, y0 + 0.14f, z0)), rgb(if ((f + c) % 3 == 0) 0xFFFFD27A else 0xFF3C5478), kind = if ((f + c) % 3 == 0) MaterialKind.GLOW else MaterialKind.GLASS) }
        // Kafe masaları ve ışık zinciri
        for (x in listOf(-1.45f, -1.2f)) { prim("Masa", PrimitiveKind.CYLINDER, p(x, 0.1f, -0.6f), V3(0.11f, 0.008f, 0.11f), mat(0xFFECEFF1, MaterialKind.METAL, 0.5f), spec = cy(14)); prim("Ayak", PrimitiveKind.CYLINDER, p(x, 0.07f, -0.6f), V3(0.012f, 0.06f, 0.012f), mat(0xFF263238), spec = cy(6))
            for (s in listOf(-1f, 1f)) prim("Sandalye", PrimitiveKind.CUBE, p(x + 0.09f * s, 0.07f, -0.6f), V3(0.05f, 0.05f, 0.05f), mat(0xFF2E7D32)) }
        val chain = curve(p(-1.6f, 0.5f, -0.6f), p(-1.0f, 0.42f, -0.58f), p(-0.4f, 0.5f, -0.6f), p(0.2f, 0.42f, -0.58f), p(0.8f, 0.5f, -0.6f), p(1.6f, 0.44f, -0.58f), seg = 6)
        line(chain, rgb(0xFF37474F), 0.005f, BrushStyle3.PEN)
        for (k in chain.indices step 2) line(listOf(chain[k] - Y * 0.015f, chain[k] - Y * 0.012f), rgb(if (k % 4 == 0) 0xFFFFE082 else 0xFFFFAB91), 0.028f, BrushStyle3.GOUACHE)
        // Bisiklet, çöp kutusu, gazete standı
        run { val c = p(-0.45f, 0.045f, -0.62f); for (s in listOf(-1f, 1f)) line(ring(c + X * (0.08f * s) + Y * 0.045f, X, Y, 0.045f, n = 20), INK, 0.006f, BrushStyle3.PEN)
            line(listOf(c + p(-0.08f, 0.045f, 0f), c + p(-0.02f, 0.1f, 0f), c + p(0.06f, 0.1f, 0f), c + p(0.08f, 0.045f, 0f), c + p(0f, 0.045f, 0f), c + p(-0.02f, 0.1f, 0f)), rgb(0xFFD32F2F), 0.008f, BrushStyle3.PEN)
            line(listOf(c + p(0.06f, 0.1f, 0f), c + p(0.055f, 0.125f, 0f), c + p(0.075f, 0.13f, 0f)), INK, 0.006f, BrushStyle3.PEN) }
        prim("Çöp kutusu", PrimitiveKind.CYLINDER, p(0.2f, 0.1f, -0.6f), V3(0.08f, 0.12f, 0.08f), mat(0xFF2E7D32, MaterialKind.METAL, 0.4f), spec = cy(12))
        prim("Gazete standı", PrimitiveKind.CUBE, p(0.8f, 0.12f, -0.62f), V3(0.12f, 0.16f, 0.1f), mat(0xFF1565C0, MaterialKind.PLASTIC, 0.4f))
        box(0.75f, 0.85f, 0.12f, 0.18f, -0.568f, rgb(0xFFFFF8E1))
        for ((x, c) in listOf(-1.02f to 0xFF66BB6A, 0.13f to 0xFF43A047, 1.32f to 0xFF66BB6A)) { prim("Saksı", PrimitiveKind.CYLINDER, p(x, 0.08f, -0.64f), V3(0.07f, 0.08f, 0.07f), mat(0xFFBF6F4A), spec = cy(12)); prim("Çalı", PrimitiveKind.SPHERE, p(x, 0.15f, -0.64f), V3(0.1f, 0.1f, 0.1f), mat(c), spec = sp(10)) }
        // Ön kaldırım: lambalar, ağaçlar, bank, yangın musluğu, trafik ışığı
        lamp(-1.25f, 0.66f, -1f); lamp(-0.15f, 0.66f, -1f); lamp(1.35f, 0.66f, -1f)
        lamp(-0.55f, -0.62f, 1f)
        tree(-0.7f, 0.84f, 0.85f); tree(0.75f, 0.84f, 0.85f); tree(-1.52f, 0.86f, 0.75f)
        prim("Bank oturak", PrimitiveKind.CUBE, p(0.25f, 0.1f, 0.86f), V3(0.3f, 0.02f, 0.08f), mat(0xFF8D6E63))
        prim("Bank sırt", PrimitiveKind.CUBE, p(0.25f, 0.16f, 0.9f), V3(0.3f, 0.06f, 0.015f), mat(0xFF8D6E63))
        for (s in listOf(-1f, 1f)) line(listOf(p(0.25f + 0.13f * s, 0.04f, 0.86f), p(0.25f + 0.13f * s, 0.1f, 0.86f)), INK, 0.01f, BrushStyle3.PEN)
        prim("Yangın musluğu", PrimitiveKind.CAPSULE, p(-1.0f, 0.09f, 0.7f), V3(0.05f, 0.1f, 0.05f), mat(0xFFD32F2F, MaterialKind.PLASTIC, 0.5f))
        prim("Musluk kapak", PrimitiveKind.CYLINDER, p(-1.0f, 0.09f, 0.7f), V3(0.08f, 0.02f, 0.02f), mat(0xFFB71C1C), rot = V3(90f, 0f, 0f), spec = cy(8))
        run { val x = 1.55f; val z = 0.68f; prim("Trafik direği", PrimitiveKind.CYLINDER, p(x, 0.3f, z), V3(0.025f, 0.54f, 0.025f), mat(0xFF37474F, MaterialKind.METAL, 0.4f), spec = cy(8))
            prim("Trafik kutusu", PrimitiveKind.CUBE, p(x, 0.5f, z - 0.03f), V3(0.07f, 0.18f, 0.05f), mat(0xFF212121, shine = 0.3f))
            for ((k, c) in listOf(0xFF5D1A1A, 0xFF5D4A1A, 0xFF00E676).withIndex()) prim("Işık", PrimitiveKind.SPHERE, p(x, 0.56f - k * 0.055f, z - 0.058f), V3(0.035f, 0.035f, 0.01f), mat(c, if (k == 2) MaterialKind.GLOW else MaterialKind.MATTE), spec = sp(8)) }
        run { val x = 1.1f; val z = 0.74f; prim("Otobüs direği", PrimitiveKind.CYLINDER, p(x, 0.22f, z), V3(0.02f, 0.38f, 0.02f), mat(0xFF607D8B, MaterialKind.METAL, 0.4f), spec = cy(8))
            prim("Durak tabelası", PrimitiveKind.CYLINDER, p(x, 0.42f, z), V3(0.1f, 0.01f, 0.1f), mat(0xFF1E88E5), rot = V3(90f, 0f, 0f), spec = cy(16)) }
        // Arabalar
        car(-0.75f, -0.3f, 0xFFC62828, -1f); car(0.1f, 0.33f, 0xFFFBC02D, 1f, taxi = true); car(1.5f, -0.28f, 0xFF455A64, -1f)
        // Gökyüzü: ay, bulut, kuşlar
        val mc = p(-1.15f, 2.15f, -1.4f)
        fill(ring(mc, X, Y, 0.16f, n = 28, a0 = (PI / 2).toFloat(), a1 = (1.5 * PI).toFloat()) + ring(mc + X * 0.0f, X, Y, 0.07f, 0.16f, n = 28, a0 = (1.5 * PI).toFloat(), a1 = (PI / 2).toFloat()).reversed().reversed(), rgb(0xFFFFF4C2), kind = MaterialKind.GLOW)
        for ((q, w) in listOf(p(0.3f, 2.05f, -1.5f) to 0.7f, p(0.6f, 2.18f, -1.5f) to 0.4f, p(-0.6f, 1.85f, -1.5f) to 0.5f)) line(listOf(q, q + X * w), rgb(0xFFB39DDB), 0.08f, BrushStyle3.WATERCOLOR, opacity = 0.55f)
        for (k in 0 until 4) { val q = p(0.2f + k * 0.17f, 1.9f + (k % 2) * 0.08f, -1.2f); line(curve(q - X * 0.04f, q + Y * 0.02f, q, q + Y * 0.02f + X * 0.001f, q + X * 0.04f, seg = 3), rgb(0xFF1A1A2E), 0.008f, BrushStyle3.PEN) }
        for (k in 0 until 14) { val q = p(-1.5f + (k * 37 % 30) / 10f, 1.75f + (k * 53 % 7) / 10f, -1.45f); line(listOf(q, q + p(0.003f, 0.003f, 0f)), rgb(0xFFFFF9C4), 0.018f + (k % 3) * 0.006f, BrushStyle3.GOUACHE) }
        // Yayalar
        for ((q, c) in listOf(p(-1.05f, 0.04f, -0.6f) to 0xFF5C6BC0, p(0.55f, 0.04f, -0.6f) to 0xFFEF6C00, p(-0.4f, 0.04f, 0.72f) to 0xFF00897B, p(1.25f, 0.04f, 0.9f) to 0xFFAD1457, p(-1.3f, 0.04f, 0.9f) to 0xFF6D4C41)) {
            prim("Bacak", PrimitiveKind.CAPSULE, q + Y * 0.05f, V3(0.055f, 0.1f, 0.045f), mat(0xFF37474F))
            prim("Gövde", PrimitiveKind.CAPSULE, q + Y * 0.13f, V3(0.08f, 0.1f, 0.06f), mat(c, shine = 0.2f))
            prim("Baş", PrimitiveKind.SPHERE, q + Y * 0.205f, V3(0.05f, 0.055f, 0.05f), mat(0xFFE0AC8A), spec = sp(10))
            prim("Saç", PrimitiveKind.DOME, q + Y * 0.225f, V3(0.055f, 0.04f, 0.055f), mat(0xFF3E2723), spec = PrimitiveSpec(PrimitiveKind.DOME, 12, 4)) }
    }; return scene("st", "Şehir caddesi", b, 0xFF3A4A6E, L(-35f, 42f, 0.8f, 0.42f, 0xFFC5CAE9), listOf(L(25f, 18f, 0.55f, 0f, 0xFFFFB74D), L(160f, 30f, 0.35f, 0f, 0xFF9FA8DA)), cam(p(0f, 0.5f, -0.25f), yaw = 24f, pitch = 19f, zoom = 0.62f), edge = 0xFF1A1826, exposure = 1.05f) }

    @Test
    fun renderAll() {
        val out = File(System.getenv("DG_PROTO_OUT") ?: return)
        out.mkdirs()
        for ((name, m, style) in listOf(Triple("3b-kamp-gecesi", camp(), RenderStyle.TOON), Triple("3b-sakura-bahcesi", sakura(), RenderStyle.TOON), Triple("3b-calisma-masasi", desk(), RenderStyle.SOFT), Triple("3b-deniz-feneri", lighthouse(), RenderStyle.TOON), Triple("3b-kis-kulubesi", cabin(), RenderStyle.SOFT), Triple("3b-kucuk-gezegen", planet(), RenderStyle.TOON), Triple("3b-mercan-resifi", reef(), RenderStyle.SOFT), Triple("3b-pastane-vitrini", bakery(), RenderStyle.SOFT), Triple("3b-oyuncak-odasi", toyroom(), RenderStyle.TOON), Triple("3b-col-vahasi", oasis(), RenderStyle.TOON), Triple("3b-ejderha-yuvasi", dragon(), RenderStyle.SOFT), Triple("3b-sehir-caddesi", street(), RenderStyle.SOFT), Triple("3b-sehir-caddesi-toon", street(), RenderStyle.TOON)).filter { System.getenv("DG_ONLY")?.let { o -> it.first in o.split(",") } ?: true }) {
            val w = 1000; val h = 1000
            val f = Renderer.render(m.visibleLayers(), View3.fit(m, m.camera, w, h, 0.06f), RenderOptions(supersample = 2, background = m.scene.background, style = style))
            File(out, "$name.png").writeBytes(PngWriter.encode(f.color, w, h))
        }
    }
}
