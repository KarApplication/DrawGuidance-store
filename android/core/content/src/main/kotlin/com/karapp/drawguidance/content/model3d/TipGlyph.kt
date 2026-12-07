package com.karapp.drawguidance.content.model3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v59 madde 3 ve 7: fırça listelerinde fırçanın ucunu temsil eden küçük, saydam zeminli simge. Simge saf geometriden
 * kurulur ([TipGlyphs.primitives]): birim karede (0..1) daireler/elipsler, çokgenler, çizgiler, halkalar ve delikler
 * (gren). Android (Compose) ve iOS (SwiftUI `TipGlyph.swift`) aynı ilkelleri aynı sırayla çizer; rastgelelik sabit
 * tohumlu olduğundan simge iki platformda aynıdır.
 */
enum class TipKind { ROUND, SQUARE, FLAT, CHISEL, NIB, BRISTLE, SPONGE, SPLATTER, SPRAY, CLOUD, STAR, HEART, LEAF, GRID, HATCH, ZIGZAG, LINES, DRIP, SPARK }

/**
 * Simgenin tarifi. [hardness] kenar sertliği (1 keskin, 0 çok yumuşak), [angle] derece, [aspect] uç yüksekliği/genişliği,
 * [grain] gren (0..1; uçta küçük boşluklar), [wetEdge] ıslak kenar (koyu kenar, açık iç), [metallic] parlak metal
 * geçişi, [size] ucun kareye göre boyu (0..1), [alpha] örtücülük.
 */
data class TipGlyph(
    val kind: TipKind,
    val hardness: Float = 1f,
    val angle: Float = 0f,
    val aspect: Float = 1f,
    val grain: Float = 0f,
    val wetEdge: Boolean = false,
    val metallic: Boolean = false,
    val size: Float = 0.85f,
    val alpha: Float = 0.9f,
)

/** Simgenin çizim ilkeleri (birim kare, y aşağı). */
sealed class TipPrim {
    /** Dolu elips; [soft] > 0 ise kenara doğru [soft] payında solar; [shine] metal geçişi. */
    data class Ellipse(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val rotation: Float, val alpha: Float, val soft: Float = 0f, val shine: Boolean = false) : TipPrim()
    /** Dolu çokgen (x0, y0, x1, y1, …); [soft] kenar bulanıklığı (birim karenin oranı). */
    class Polygon(val points: FloatArray, val alpha: Float, val soft: Float = 0f) : TipPrim()
    /** Yuvarlak uçlu çizgi. */
    data class Line(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val width: Float, val alpha: Float) : TipPrim()
    /** Halka (ıslak kenar). */
    data class Ring(val cx: Float, val cy: Float, val r: Float, val width: Float, val alpha: Float) : TipPrim()
    /** Önceki çizimden daire biçiminde boşluk açar (gren). */
    data class Hole(val cx: Float, val cy: Float, val r: Float) : TipPrim()
}

object TipGlyphs {

    /** Sabit tohumlu sayı üreteci (Swift'te aynı: 31 bitlik doğrusal eşlenik). */
    class Rng(seed: Int) {
        private var s: Long = (seed.toLong() and 0x7FFFFFFFL)
        fun next(): Float {
            s = (s * 1103515245L + 12345L) and 0x7FFFFFFFL
            return s.toFloat() / 2147483648f
        }
    }

    private const val C = 0.5f

    private fun rotate(x: Float, y: Float, deg: Float): Pair<Float, Float> {
        val a = deg * PI.toFloat() / 180f
        val c = cos(a); val s = sin(a)
        val dx = x - C; val dy = y - C
        return (C + dx * c - dy * s) to (C + dx * s + dy * c)
    }

    private fun poly(deg: Float, vararg xy: Float): FloatArray {
        val out = FloatArray(xy.size)
        for (i in xy.indices step 2) {
            val (x, y) = rotate(xy[i], xy[i + 1], deg)
            out[i] = x; out[i + 1] = y
        }
        return out
    }

    /** Simgenin ilkeleri; sıra çizim sırasıdır. */
    fun primitives(g: TipGlyph): List<TipPrim> {
        val out = ArrayList<TipPrim>()
        val r = 0.42f * g.size.coerceIn(0.2f, 1f)
        val a = g.alpha.coerceIn(0.1f, 1f)
        val soft = (1f - g.hardness).coerceIn(0f, 1f)
        val rng = Rng(17 + g.kind.ordinal * 31)
        val inner = if (g.wetEdge) a * 0.45f else a
        when (g.kind) {
            TipKind.ROUND -> out += TipPrim.Ellipse(C, C, r, r * g.aspect.coerceIn(0.1f, 1f), g.angle, inner, soft, g.metallic)
            TipKind.SQUARE -> {
                val h = r * 0.86f
                out += TipPrim.Polygon(poly(g.angle, C - h, C - h * g.aspect, C + h, C - h * g.aspect, C + h, C + h * g.aspect, C - h, C + h * g.aspect), inner, soft * 0.08f)
            }
            TipKind.FLAT -> {
                val w = r; val h = r * 0.32f
                out += TipPrim.Polygon(poly(g.angle, C - w, C - h, C + w, C - h, C + w, C + h, C - w, C + h), inner, soft * 0.06f)
            }
            TipKind.CHISEL -> {
                val w = r; val h = r * 0.55f * g.aspect.coerceIn(0.3f, 1f)
                out += TipPrim.Polygon(poly(g.angle, C - w * 0.55f, C - h, C + w, C - h, C + w * 0.55f, C + h, C - w, C + h), inner, soft * 0.06f)
            }
            TipKind.NIB -> out += TipPrim.Ellipse(C, C, r, r * 0.2f, g.angle.takeIf { it != 0f } ?: 35f, inner, soft * 0.5f)
            TipKind.BRISTLE -> {
                for (i in 0 until 7) {
                    val t = -0.75f + i * 0.25f
                    val (x, y) = rotate(C + t * r, C + (rng.next() - 0.5f) * r * 0.25f, g.angle)
                    out += TipPrim.Ellipse(x, y, r * 0.075f, r * (0.55f + rng.next() * 0.25f), g.angle, inner * (0.75f + rng.next() * 0.25f), soft * 0.4f)
                }
            }
            TipKind.SPONGE -> {
                for (i in 0 until 9) {
                    val ang = rng.next() * 2f * PI.toFloat(); val d = sqrt(rng.next()) * r * 0.62f
                    out += TipPrim.Ellipse(C + cos(ang) * d, C + sin(ang) * d, r * (0.22f + rng.next() * 0.16f), r * (0.2f + rng.next() * 0.16f), rng.next() * 180f, inner * 0.85f, soft * 0.5f)
                }
                for (i in 0 until 7) {
                    val ang = rng.next() * 2f * PI.toFloat(); val d = sqrt(rng.next()) * r * 0.75f
                    out += TipPrim.Hole(C + cos(ang) * d, C + sin(ang) * d, r * (0.05f + rng.next() * 0.06f))
                }
            }
            TipKind.SPLATTER -> {
                out += TipPrim.Ellipse(C, C, r * 0.42f, r * 0.38f, 20f, inner, 0f)
                for (i in 0 until 12) {
                    val ang = rng.next() * 2f * PI.toFloat(); val d = r * (0.55f + rng.next() * 0.5f)
                    out += TipPrim.Ellipse(C + cos(ang) * d, C + sin(ang) * d, r * (0.04f + rng.next() * 0.1f), r * (0.04f + rng.next() * 0.1f), 0f, inner, 0f)
                }
            }
            TipKind.SPRAY -> {
                for (i in 0 until 26) {
                    val ang = rng.next() * 2f * PI.toFloat(); val d = rng.next() * rng.next() * r * 1.05f
                    val dr = r * (0.035f + rng.next() * 0.05f)
                    out += TipPrim.Ellipse(C + cos(ang) * d, C + sin(ang) * d, dr, dr, 0f, inner * (0.6f + rng.next() * 0.4f), 0f)
                }
            }
            TipKind.CLOUD -> {
                val pts = floatArrayOf(-0.38f, 0.1f, 0.62f, 0.32f, 0.16f, 0.66f, 0f, -0.3f, 0.6f, 0.05f, 0.05f, 0.5f)
                for (i in pts.indices step 3) out += TipPrim.Ellipse(C + pts[i] * r, C + pts[i + 1] * r, r * pts[i + 2], r * pts[i + 2], 0f, inner * 0.55f, 0.8f)
            }
            TipKind.STAR, TipKind.SPARK -> {
                val n = if (g.kind == TipKind.STAR) 5 else 4
                val ri = if (g.kind == TipKind.STAR) 0.45f else 0.28f
                val p = FloatArray(n * 4)
                for (i in 0 until n * 2) {
                    val ang = -PI.toFloat() / 2f + i * PI.toFloat() / n + g.angle * PI.toFloat() / 180f
                    val rr = if (i % 2 == 0) r else r * ri
                    p[2 * i] = C + cos(ang) * rr; p[2 * i + 1] = C + sin(ang) * rr
                }
                out += TipPrim.Polygon(p, inner, soft * 0.05f)
            }
            TipKind.HEART -> {
                val n = 40
                val p = FloatArray(n * 2)
                for (i in 0 until n) {
                    val t = i * 2f * PI.toFloat() / n
                    val x = 16f * sin(t) * sin(t) * sin(t)
                    val y = 13f * cos(t) - 5f * cos(2 * t) - 2f * cos(3 * t) - cos(4 * t)
                    p[2 * i] = C + x / 17f * r; p[2 * i + 1] = C - y / 17f * r + r * 0.08f
                }
                out += TipPrim.Polygon(p, inner, soft * 0.05f)
            }
            TipKind.LEAF -> {
                val n = 32
                val p = FloatArray(n * 2)
                for (i in 0 until n) {
                    val t = i.toFloat() / n
                    // Üst ve alt yay: uçlar sivri
                    val (x, y) = if (t < 0.5f) {
                        val u = t * 2f; (C - r + 2f * r * u) to (C - sin(u * PI.toFloat()) * r * 0.45f)
                    } else {
                        val u = (t - 0.5f) * 2f; (C + r - 2f * r * u) to (C + sin(u * PI.toFloat()) * r * 0.45f)
                    }
                    val (rx, ry) = rotate(x, y, g.angle.takeIf { it != 0f } ?: -35f)
                    p[2 * i] = rx; p[2 * i + 1] = ry
                }
                out += TipPrim.Polygon(p, inner, 0f)
                val (x0, y0) = rotate(C - r * 0.85f, C, g.angle.takeIf { it != 0f } ?: -35f)
                val (x1, y1) = rotate(C + r * 0.85f, C, g.angle.takeIf { it != 0f } ?: -35f)
                out += TipPrim.Line(x0, y0, x1, y1, 0.025f, 0f)
            }
            TipKind.GRID -> {
                for (iy in -2..2) for (ix in -2..2) {
                    val x = C + ix * r * 0.42f; val y = C + iy * r * 0.42f
                    val d = sqrt(((x - C) * (x - C) + (y - C) * (y - C)).toDouble()).toFloat()
                    if (d > r * 1.02f) continue
                    val dr = r * 0.13f * (1f - d / (r * 1.6f))
                    out += TipPrim.Ellipse(x, y, dr, dr, 0f, inner, 0f)
                }
            }
            TipKind.HATCH -> {
                for (k in -3..3) {
                    val o = k * r * 0.32f
                    val half = sqrt((r * r - o * o / 2f).coerceAtLeast(0f))
                    val (x0, y0) = rotate(C + o - half * 0.7f, C - half * 0.7f, 0f)
                    out += TipPrim.Line(x0, y0, C + o + half * 0.7f, C + half * 0.7f, 0.04f * g.size, inner)
                }
            }
            TipKind.ZIGZAG -> {
                val n = 6
                var px = C - r; var py = C + r * 0.3f
                for (i in 1..n) {
                    val x = C - r + 2f * r * i / n; val y = if (i % 2 == 1) C - r * 0.3f else C + r * 0.3f
                    out += TipPrim.Line(px, py, x, y, 0.06f * g.size.coerceAtLeast(0.6f), inner)
                    px = x; py = y
                }
            }
            TipKind.LINES -> {
                for (k in -2..2) {
                    val y = C + k * r * 0.4f
                    val half = sqrt((r * r - (y - C) * (y - C)).coerceAtLeast(0f))
                    val (x0, y0) = rotate(C - half, y, g.angle)
                    val (x1, y1) = rotate(C + half, y, g.angle)
                    out += TipPrim.Line(x0, y0, x1, y1, 0.07f * g.size.coerceAtLeast(0.6f) * (1f - abs(k) * 0.18f), inner)
                }
            }
            TipKind.DRIP -> {
                out += TipPrim.Ellipse(C, C - r * 0.25f, r * 0.62f, r * 0.55f, 0f, inner, soft * 0.4f)
                out += TipPrim.Polygon(floatArrayOf(C - r * 0.16f, C, C + r * 0.16f, C, C + r * 0.1f, C + r * 0.75f, C - r * 0.1f, C + r * 0.75f), inner, 0f)
                out += TipPrim.Ellipse(C, C + r * 0.8f, r * 0.16f, r * 0.18f, 0f, inner, 0f)
            }
        }
        if (g.wetEdge) out += TipPrim.Ring(C, C, r * 0.96f, r * 0.16f, a)
        if (g.grain > 0.01f) {
            val n = (8 + g.grain * 30f).toInt()
            for (i in 0 until n) {
                val ang = rng.next() * 2f * PI.toFloat(); val d = sqrt(rng.next()) * r
                out += TipPrim.Hole(C + cos(ang) * d, C + sin(ang) * d, r * (0.025f + rng.next() * 0.05f * g.grain))
            }
        }
        return out
    }

    /** 3B Çizim fırçasının uç simgesi (ön ayarın ve kullanıcı ayarlarının uç şekli, dokusu, damgası, malzemesi). */
    fun forStyle3(s: BrushStyle3): TipGlyph {
        val size = (0.42f + s.sizeScale.coerceIn(0.3f, 3f) * 0.2f).coerceIn(0.38f, 1f)
        val alpha = (0.5f + 0.45f * s.maxOpacity.coerceIn(0f, 1f)).coerceIn(0.4f, 0.95f)
        val grain = when (s.grain) {
            Grain3.NONE -> 0f
            Grain3.CHARCOAL -> 0.85f
            Grain3.PAPER -> 0.55f
            Grain3.CANVAS -> 0.45f
            else -> (s.grainDepth * 0.8f).coerceIn(0f, 0.8f)
        }
        val base = TipGlyph(TipKind.ROUND, hardness = s.hardness, size = size, alpha = alpha, grain = grain, wetEdge = s.wetEdge > 0.2f,
            aspect = s.roundness.coerceIn(0.1f, 1f), angle = s.tipAngle)
        return when {
            s.stamp == Stamp3.DOT -> base.copy(kind = TipKind.SPRAY, grain = 0f, size = 0.9f)
            s.stamp == Stamp3.LEAF -> base.copy(kind = TipKind.LEAF, grain = 0f, size = 0.9f, angle = 0f)
            s.stamp == Stamp3.STAR -> base.copy(kind = TipKind.STAR, grain = 0f, size = 0.9f, angle = 0f)
            s.material == Material3.METAL -> base.copy(metallic = true, hardness = 1f, grain = 0f, alpha = 0.95f)
            s.nibAngle >= 0f -> base.copy(kind = TipKind.NIB, angle = s.nibAngle)
            s.grain == Grain3.DRYBRUSH -> base.copy(kind = TipKind.BRISTLE, grain = 0f)
            s.base == Brush3D.WIDE -> base.copy(kind = TipKind.FLAT)
            s.base == Brush3D.MARKER && s.grain == Grain3.NONE -> base.copy(kind = TipKind.CHISEL, angle = 25f)
            s.material == Material3.SATIN && s.grain == Grain3.CANVAS -> base.copy(kind = TipKind.BRISTLE, grain = 0.2f)
            else -> base
        }
    }
}

/** v59 madde 7: 3B Çizim fırçalarının kategorileri (Swift `BrushCategories3` aynı). */
object BrushCategories3 {
    data class Category(val id: String, val presets: List<String>)

    val ALL: List<Category> = listOf(
        Category("pencil", listOf(BrushStyle3.PEN, BrushStyle3.GRAPHITE, BrushStyle3.BALLPOINT)),
        Category("ink", listOf(BrushStyle3.INK, BrushStyle3.CALLIGRAPHY, BrushStyle3.FELT, BrushStyle3.MARKER)),
        Category("paint", listOf(BrushStyle3.WIDE, BrushStyle3.GOUACHE, BrushStyle3.OIL, BrushStyle3.WATERCOLOR)),
        Category("dry", listOf(BrushStyle3.CHARCOAL, BrushStyle3.PASTEL)),
        Category("effect", listOf(BrushStyle3.SPRAY, BrushStyle3.CHROME, BrushStyle3.LEAVES, BrushStyle3.STARS)),
    )

    /** Ön ayarın kategorisi (bilinmeyen: ilk kategori). */
    fun of(preset: String): Category = ALL.firstOrNull { preset in it.presets } ?: ALL[0]
}
