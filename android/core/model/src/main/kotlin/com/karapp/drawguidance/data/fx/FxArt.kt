package com.karapp.drawguidance.data.fx

import com.karapp.drawguidance.data.fx.Fx.a
import com.karapp.drawguidance.data.fx.Fx.b
import com.karapp.drawguidance.data.fx.Fx.g
import com.karapp.drawguidance.data.fx.Fx.r
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** v64 K6 kategori 5 (sanatsal), 6 (kenar ve kontur), 8 (ışık ve gölge). */
internal object FxArt {
    private const val AMOUNT = "Miktar"
    private const val RADIUS = "Yarıçap"

    private fun rad(d: Float) = Math.toRadians(d.toDouble()).toFloat()

    /** Kenar büyüklüğü (Sobel, 0..255 ölçekli). */
    fun edges(src: FxImage): FloatArray {
        val (gx, gy) = Fx.sobel(src)
        return FloatArray(gx.size) { min(255f, sqrt(gx[it] * gx[it] + gy[it] * gy[it]) / 4f) }
    }

    private fun gray(src: FxImage, v: FloatArray): FxImage = FxImage(src.w, src.h, IntArray(v.size) { Fx.gray(a(src.px[it]), Fx.clampF(v[it])) })

    /** Yağlı boya (yoğunluk histogramı, Kuwahara benzeri): pencerede en sık yoğunluk düzeyinin ortalama rengi. */
    fun oil(src: FxImage, radius: Int, levels: Int): FxImage {
        val out = IntArray(src.px.size); val cnt = IntArray(levels); val sr = IntArray(levels); val sg = IntArray(levels); val sb = IntArray(levels)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            cnt.fill(0); sr.fill(0); sg.fill(0); sb.fill(0)
            for (dy in -radius..radius) for (dx in -radius..radius) {
                val c = src[x + dx, y + dy]; val k = Fx.lum(c) * (levels - 1) / 255
                cnt[k]++; sr[k] += r(c); sg[k] += g(c); sb[k] += b(c)
            }
            var best = 0; for (k in 1 until levels) if (cnt[k] > cnt[best]) best = k
            out[y * src.w + x] = Fx.argb(a(src.px[y * src.w + x]), sr[best] / cnt[best], sg[best] / cnt[best], sb[best] / cnt[best])
        }
        return FxImage(src.w, src.h, out)
    }

    /** Karakalem: ters çevrilmiş bulanığın renk açma (dodge) karışımı. */
    fun sketch(src: FxImage, radius: Float): FxImage {
        val l = Fx.luma(src); val g0 = gray(src, l)
        val inv = Fx.gauss(Fx.map(g0) { r, _, _ -> val v = 255 - r; (v shl 16) or (v shl 8) or v }, radius)
        return FxImage(src.w, src.h, IntArray(l.size) { i -> val base = l[i]; val bl = Fx.r(inv.px[i]).toFloat(); val v = if (bl >= 255f) 255f else min(255f, base * 255f / (255f - bl)); Fx.gray(a(src.px[i]), Fx.clampF(v)) })
    }

    private fun posterize(src: FxImage, n: Int): FxImage = Fx.lut(src, Fx.table { Math.round(it / 255f * (n - 1)) * 255f / (n - 1) })

    /** Koyu kenar çizgilerini resmin üstüne bindirir. */
    private fun inkOver(base: FxImage, src: FxImage, threshold: Float, color: Int = 0x111111): FxImage {
        val e = edges(Fx.gauss(src, 1f))
        return FxImage(base.w, base.h, IntArray(e.size) { i -> if (e[i] > threshold) (base.px[i] and 0xFF000000.toInt()) or color else base.px[i] })
    }

    /** Çizgi deseni: açıya göre döndürülmüş koordinatta çizgi mi ([spacing], kalınlık [ink] 0..1). */
    private fun hatch(x: Int, y: Int, angle: Float, spacing: Float, ink: Float): Boolean {
        val u = x * cos(angle) + y * sin(angle)
        val f = ((u / spacing) % 1f + 1f) % 1f
        return f < ink
    }

    private fun halftone(src: FxImage, cell: Float, angle: Float, color: Boolean): FxImage {
        val ca = cos(angle); val sa = sin(angle)
        return FxImage(src.w, src.h, IntArray(src.px.size) { i ->
            val x = i % src.w; val y = i / src.w
            val u = x * ca + y * sa; val v = -x * sa + y * ca
            val cu = (floor(u / cell) + 0.5f) * cell; val cv = (floor(v / cell) + 0.5f) * cell
            val sx = cu * ca - cv * sa; val sy = cu * sa + cv * ca
            val c = Fx.sample(src, sx, sy); val dark = 1f - Fx.lum(c) / 255f
            val d = Fx.dist(u - cu, v - cv) / (cell * 0.5f)
            val on = d < sqrt(dark) * 1.1f
            val ink = if (color) c or 0xFF000000.toInt() else 0xFF000000.toInt()
            if (on) (ink and 0xFFFFFF) or (src.px[i] and 0xFF000000.toInt()) else (src.px[i] and 0xFF000000.toInt()) or 0xFFFFFF
        })
    }

    /** Noktalama: rastgele konumlu noktalar karanlık yerlerde sık. */
    private fun stipple(src: FxImage, density: Float, size: Float, colored: Boolean, seed: Int): FxImage {
        val out = IntArray(src.px.size) { (src.px[it] and 0xFF000000.toInt()) or 0xFFFFFF }
        val rng = Rng(seed); val n = (src.w * src.h * density / (size * size)).toInt().coerceAtMost(400000)
        val rr = max(1, size.toInt())
        repeat(n) {
            val x = (rng.unit() * src.w).toInt().coerceIn(0, src.w - 1); val y = (rng.unit() * src.h).toInt().coerceIn(0, src.h - 1)
            val c = src[x, y]
            if (rng.unit() < 1f - Fx.lum(c) / 255f || colored) {
                val ink = if (colored) c and 0xFFFFFF else 0x111111
                for (dy in -rr..rr) for (dx in -rr..rr) if (dx * dx + dy * dy <= rr * rr) {
                    val xx = x + dx; val yy = y + dy
                    if (xx in 0 until src.w && yy in 0 until src.h) out[yy * src.w + xx] = (out[yy * src.w + xx] and 0xFF000000.toInt()) or ink
                }
            }
        }
        return FxImage(src.w, src.h, out)
    }

    /** Alfa kenarından (dışa) uzaklıkla parıltı/gölge maskesi. */
    private fun alphaBlur(src: FxImage, radius: Float, dx: Int = 0, dy: Int = 0): FloatArray {
        val m = FxImage(src.w, src.h, IntArray(src.px.size) { i -> val x = i % src.w - dx; val y = i / src.w - dy; Fx.gray(255, a(src[x, y])) })
        val bl = Fx.gauss(m, radius)
        return FloatArray(src.px.size) { r(bl.px[it]) / 255f }
    }

    /** Alfa altında kalan yerde [color] gölge/parıltı, üstünde kaynak. */
    private fun under(src: FxImage, mask: FloatArray, color: Int, opacity: Float): FxImage = FxImage(src.w, src.h, IntArray(src.px.size) { i ->
        val c = src.px[i]; val ca = a(c) / 255f; val sa = mask[i] * opacity
        val outA = ca + sa * (1f - ca)
        if (outA <= 0f) 0 else {
            fun ch(s: Int): Float = (((c shr s) and 0xFF) * ca + ((color shr s) and 0xFF) * sa * (1f - ca)) / outA
            Fx.argbF(Fx.clampF(outA * 255f), ch(16), ch(8), ch(0))
        }
    })

    private fun lightBlend(src: FxImage, light: FloatArray, color: Int): FxImage = FxImage(src.w, src.h, IntArray(src.px.size) { i ->
        val c = src.px[i]; val t = light[i].coerceIn(0f, 1f)
        fun ch(s: Int) = 255f * Fx.screen(((c shr s) and 0xFF) / 255f, ((color shr s) and 0xFF) / 255f * t)
        Fx.argbF(a(c), ch(16), ch(8), ch(0))
    })

    private fun blendWith(src: FxImage, color: Int, amount: Float, mode: (Float, Float) -> Float): FxImage = Fx.map(src) { r, g, b ->
        fun ch(v: Int, s: Int) = Fx.clampF(255f * Fx.mix(v / 255f, mode(v / 255f, ((color shr s) and 0xFF) / 255f), amount))
        (ch(r, 16) shl 16) or (ch(g, 8) shl 8) or ch(b, 0)
    }

    fun emboss(src: FxImage, angle: Float, depth: Float, colored: Boolean): FxImage {
        val dx = cos(rad(angle)); val dy = -sin(rad(angle))
        val l = Fx.luma(src)
        return FxImage(src.w, src.h, IntArray(l.size) { i ->
            val x = i % src.w; val y = i / src.w
            fun L(xx: Int, yy: Int) = l[yy.coerceIn(0, src.h - 1) * src.w + xx.coerceIn(0, src.w - 1)]
            val d = (L(x + Math.round(dx), y + Math.round(dy)) - L(x - Math.round(dx), y - Math.round(dy))) * depth
            val c = src.px[i]
            if (colored) Fx.argbF(a(c), r(c) + d, g(c) + d, b(c) + d) else Fx.gray(a(c), Fx.clampF(128f + d))
        })
    }

    val defs: List<FxDef> = listOf(
        // ------------------------------------------------ 5 Sanatsal
        fx("oil_painting", 5, "Yağlı boya", "Oil Painting", pi("radius", "Fırça boyu", 1, 6, 3), pi("levels", "Detay", 4, 30, 16)) { s, p -> oil(s, p.i("radius"), p.i("levels")) },
        fx("watercolor", 5, "Suluboya", "Watercolor", pi("radius", RADIUS, 1, 5, 2), p("edge", "Kenar koyuluğu", 0f, 1f, 0.5f)) { s, p ->
            val m = Fx.gauss(Fx.median(s, p.i("radius")), 1.5f); val e = edges(m); val k = p["edge"]
            FxColor.texture(FxImage(s.w, s.h, IntArray(e.size) { i -> val c = m.px[i]; val d = 1f - k * e[i] / 255f; Fx.argbF(a(c), r(c) * d + 20f, g(c) * d + 20f, b(c) * d + 20f) }), 0.25f) { x, y -> 0.5f + 0.5f * Fx.fbm(x / 6f, y / 6f, 41) }
        },
        fx("gouache", 5, "Guaj", "Gouache", pi("levels", "Düzey", 3, 12, 6), pi("radius", RADIUS, 1, 4, 2)) { s, p -> posterize(Fx.median(s, p.i("radius")), p.i("levels")) },
        fx("acrylic", 5, "Akrilik boya", "Acrylic Painting", pi("radius", "Fırça boyu", 1, 5, 2)) { s, p ->
            val o = oil(s, p.i("radius"), 12); Fx.map(o) { r, g, b -> val h = Fx.toHsl(r, g, b); Fx.fromHsl(h[0], min(1f, h[1] * 1.25f), h[2]) }
        },
        fx("pastel", 5, "Pastel", "Pastel", p("softness", "Yumuşaklık", 1f, 10f, 3f)) { s, p ->
            val bl = Fx.gauss(s, p["softness"])
            FxColor.texture(Fx.map(bl) { r, g, b -> (Fx.clampF(r * 0.75f + 70f) shl 16) or (Fx.clampF(g * 0.75f + 70f) shl 8) or Fx.clampF(b * 0.75f + 70f) }, 0.3f) { x, y -> 0.4f + 0.6f * Fx.valueNoise(x / 2f, y / 7f, 42) }
        },
        fx("colored_pencil", 5, "Kuru boya", "Colored Pencil", p("radius", RADIUS, 1f, 8f, 3f)) { s, p ->
            val sk = sketch(s, p["radius"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val t = r(sk.px[i]) / 255f; val hatchOn = if (hatch(i % s.w, i / s.w, 0.8f, 4f, 0.5f)) 0.85f else 1f
                Fx.argbF(a(c), Fx.mix(r(c).toFloat(), 255f, t) * hatchOn, Fx.mix(g(c).toFloat(), 255f, t) * hatchOn, Fx.mix(b(c).toFloat(), 255f, t) * hatchOn) })
        },
        fx("pencil_sketch", 5, "Karakalem eskiz", "Pencil Sketch", p("radius", RADIUS, 1f, 20f, 6f)) { s, p -> sketch(s, p["radius"]) },
        fx("charcoal", 5, "Kömür kalem", "Charcoal", p("radius", RADIUS, 1f, 20f, 5f)) { s, p ->
            val sk = sketch(s, p["radius"]); val rng = Rng(43)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val v = r(sk.px[i]); val d = (255 - v) * 1.6f + rng.signed() * 18f; Fx.gray(a(s.px[i]), Fx.clampF(255f - d)) })
        },
        fx("ink_drawing", 5, "Mürekkep çizim", "Ink Drawing", p("threshold", "Eşik", 5f, 120f, 35f)) { s, p ->
            val e = edges(Fx.gauss(s, 1f)); FxImage(s.w, s.h, IntArray(e.size) { i -> Fx.gray(a(s.px[i]), if (e[i] > p["threshold"]) 15 else 255) })
        },
        fx("pen_ink", 5, "Kalem ve mürekkep", "Pen and Ink", p("threshold", "Eşik", 5f, 120f, 40f), p("spacing", "Tarama aralığı", 3f, 12f, 5f)) { s, p ->
            val e = edges(Fx.gauss(s, 1f)); val sp = p["spacing"]
            FxImage(s.w, s.h, IntArray(e.size) { i -> val l = Fx.lum(s.px[i]); val x = i % s.w; val y = i / s.w
                val ink = e[i] > p["threshold"] || (l < 110 && hatch(x, y, 0.785f, sp, 0.3f)) || (l < 60 && hatch(x, y, -0.785f, sp, 0.3f))
                Fx.gray(a(s.px[i]), if (ink) 20 else 250) })
        },
        fx("comic_book", 5, "Çizgi roman", "Comic Book", pi("levels", "Düzey", 3, 8, 4)) { s, p -> inkOver(posterize(Fx.gauss(s, 1f), p.i("levels")), s, 45f) },
        fx("manga", 5, "Manga", "Manga", p("cell", "Tram boyu", 3f, 12f, 5f)) { s, p ->
            val g0 = Fx.map(s) { r, g, b -> val l = (r * 299 + g * 587 + b * 114) / 1000; (l shl 16) or (l shl 8) or l }
            inkOver(halftone(g0, p["cell"], rad(45f), false), s, 40f)
        },
        fx("halftone", 5, "Yarım ton (raster nokta)", "Halftone", p("cell", "Nokta aralığı", 3f, 24f, 8f), p("angle", "Açı", 0f, 90f, 45f), pi("color", "Renkli", 0, 1, 1)) { s, p ->
            halftone(s, p["cell"], rad(p["angle"]), p.i("color") == 1)
        },
        fx("crosshatching", 5, "Çapraz tarama", "Crosshatching", p("spacing", "Aralık", 3f, 14f, 6f)) { s, p ->
            val sp = p["spacing"]
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val l = Fx.lum(s.px[i]); val x = i % s.w; val y = i / s.w
                val ink = (l < 200 && hatch(x, y, 0.785f, sp, 0.25f)) || (l < 140 && hatch(x, y, -0.785f, sp, 0.25f)) || (l < 80 && hatch(x, y, 0f, sp, 0.25f)) || (l < 40 && hatch(x, y, 1.571f, sp, 0.25f))
                Fx.gray(a(s.px[i]), if (ink) 25 else 250) })
        },
        fx("stippling", 5, "Noktalama", "Stippling", p("density", "Yoğunluk", 0.1f, 2f, 0.8f)) { s, p -> stipple(s, p["density"], 1f, false, 44) },
        fx("pointillism", 5, "Noktacılık", "Pointillism", p("size", "Nokta boyu", 1f, 6f, 3f)) { s, p -> stipple(s, 1.6f, p["size"], true, 45) },
        fx("line_art", 5, "Çizgi sanatı", "Line Art", p("threshold", "Eşik", 2f, 60f, 12f)) { s, p ->
            val g1 = Fx.gauss(s, 1f); val g2 = Fx.gauss(s, 3f)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> Fx.gray(a(s.px[i]), if (Fx.lum(g2.px[i]) - Fx.lum(g1.px[i]) > p["threshold"]) 0 else 255) })
        },
        fx("cartoon", 5, "Karikatür", "Cartoon", pi("levels", "Renk düzeyi", 3, 10, 6), p("edges", "Kenar eşiği", 10f, 120f, 40f)) { s, p ->
            inkOver(posterize(FxBlur.bilateral(s, 3, 40f), p.i("levels")), s, p["edges"])
        },
        fx("cel_shading", 5, "Cel gölgelendirme", "Cel Shading", pi("levels", "Gölge düzeyi", 2, 6, 3)) { s, p ->
            val n = p.i("levels")
            inkOver(Fx.map(Fx.gauss(s, 1.5f)) { r, g, b -> val h = Fx.toHsl(r, g, b); val l = Math.round(h[2] * (n - 1)) / (n - 1f); Fx.fromHsl(h[0], h[1], 0.15f + 0.75f * l) }, s, 50f)
        },
        fx("pop_art", 5, "Pop art", "Pop Art", pi("palette", "Palet", 0, 2, 0)) { s, p ->
            val pals = arrayOf(intArrayOf(0x1D1D9B, 0xFF2E88, 0xFFE600, 0xFFFFFF), intArrayOf(0x111111, 0xE63946, 0x00B4D8, 0xFFF1A8), intArrayOf(0x3A0CA3, 0x06D6A0, 0xFF9F1C, 0xF7F7F7))
            val pal = pals[p.i("palette").coerceIn(0, 2)]
            Fx.map(s) { r, g, b -> pal[min(3, (r * 299 + g * 587 + b * 114) / 1000 * 4 / 256)] }
        },
        fx("vintage_poster", 5, "Eski afiş", "Vintage Poster", pi("levels", "Düzey", 3, 8, 5)) { s, p ->
            FxColor.texture(Fx.map(posterize(s, p.i("levels"))) { r, g, b -> (Fx.clampF(r * 0.85f + 40f) shl 16) or (Fx.clampF(g * 0.8f + 30f) shl 8) or Fx.clampF(b * 0.65f + 20f) }, 0.2f) { x, y -> 0.5f + 0.5f * Fx.fbm(x / 5f, y / 5f, 46) }
        },
        fx("woodcut", 5, "Ahşap baskı", "Woodcut", pi("threshold", "Eşik", 40, 220, 120), p("grain", "Lif", 0f, 1f, 0.5f)) { s, p ->
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w
                val wood = (sin((y + 6f * Fx.fbm(x / 40f, y / 8f, 47)) * 0.6f) * 30f * p["grain"])
                Fx.gray(a(s.px[i]), if (Fx.lum(s.px[i]) + wood > p["threshold"]) 235 else 30) })
        },
        fx("linocut", 5, "Linol baskı", "Linocut", pi("threshold", "Eşik", 40, 220, 110)) { s, p ->
            val sm = Fx.median(s, 2); val rng = Rng(48)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> Fx.gray(a(s.px[i]), if (Fx.lum(sm.px[i]) + rng.signed() * 10f > p["threshold"]) 240 else 25) })
        },
        fx("engraving", 5, "Gravür", "Engraving", p("spacing", "Çizgi aralığı", 3f, 12f, 5f), p("angle", "Açı", 0f, 180f, 30f)) { s, p ->
            val sp = p["spacing"]; val an = rad(p["angle"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w; val dark = 1f - Fx.lum(s.px[i]) / 255f
                Fx.gray(a(s.px[i]), if (hatch(x, y, an, sp, dark * 0.9f)) 20 else 245) })
        },
        fx("etching", 5, "Asitle oyma (etching)", "Etching", p("spacing", "Çizgi aralığı", 2f, 8f, 3f)) { s, p ->
            val sp = p["spacing"]
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w; val dark = 1f - Fx.lum(s.px[i]) / 255f
                val ink = hatch(x, y, 0.5f, sp, dark * 0.6f) || (dark > 0.55f && hatch(x, y, -0.9f, sp, (dark - 0.55f)))
                Fx.argb(a(s.px[i]), if (ink) 45 else 240, if (ink) 35 else 232, if (ink) 25 else 215) })
        },
        fx("lithography", 5, "Taş baskı", "Lithography", pi("threshold", "Eşik", 40, 220, 128), p("grain", "Gren", 0f, 80f, 40f)) { s, p ->
            val rng = Rng(49)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> Fx.gray(a(s.px[i]), if (Fx.lum(s.px[i]) + rng.signed() * p["grain"] > p["threshold"]) 245 else 30) })
        },
        fx("pixel_art", 5, "Piksel sanatı", "Pixel Art", pi("cell", "Piksel boyu", 2, 32, 6), pi("colors", "Renk sayısı", 2, 32, 12)) { s, p ->
            val px = FxMisc.pixelate(s, p.i("cell")); val pal = Fx.palette(px, p.i("colors"))
            Fx.map(px) { r, g, b -> Fx.nearest(pal, r, g, b) }
        },

        // ------------------------------------------------ 6 Kenar ve kontur
        fx("edge_detection", 6, "Kenar bulma", "Edge Detection") { s, _ ->
            gray(s, FloatArray(s.px.size).also { o -> val l = Fx.luma(s); for (i in o.indices) { val x = i % s.w; val y = i / s.w
                fun L(xx: Int, yy: Int) = l[yy.coerceIn(0, s.h - 1) * s.w + xx.coerceIn(0, s.w - 1)]
                o[i] = min(255f, abs(4 * L(x, y) - L(x - 1, y) - L(x + 1, y) - L(x, y - 1) - L(x, y + 1)) * 2f) } })
        },
        fx("sobel_edge", 6, "Sobel kenarı", "Sobel Edge") { s, _ -> gray(s, edges(s)) },
        fx("canny_edge", 6, "Canny kenarı", "Canny Edge", p("low", "Alt eşik", 5f, 100f, 20f), p("high", "Üst eşik", 10f, 200f, 50f)) { s, p -> FxMisc.canny(s, p["low"], p["high"]) },
        fx("laplacian_edge", 6, "Laplace kenarı", "Laplacian Edge") { s, _ ->
            val c = Fx.conv3(Fx.gauss(s, 1f), floatArrayOf(-1f, -1f, -1f, -1f, 8f, -1f, -1f, -1f, -1f)); Fx.map(c) { r, g, b -> val l = min(255, (r + g + b)); (l shl 16) or (l shl 8) or l }
        },
        fx("prewitt_edge", 6, "Prewitt kenarı", "Prewitt Edge") { s, _ ->
            val l = Fx.luma(s)
            gray(s, FloatArray(l.size) { i -> val x = i % s.w; val y = i / s.w
                fun L(xx: Int, yy: Int) = l[yy.coerceIn(0, s.h - 1) * s.w + xx.coerceIn(0, s.w - 1)]
                val gx = (L(x + 1, y - 1) + L(x + 1, y) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + L(x - 1, y) + L(x - 1, y + 1))
                val gy = (L(x - 1, y + 1) + L(x, y + 1) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + L(x, y - 1) + L(x + 1, y - 1))
                min(255f, sqrt(gx * gx + gy * gy) / 3f) })
        },
        fx("contour_detection", 6, "Kontur bulma", "Contour Detection", pi("levels", "Kontur sayısı", 2, 16, 6)) { s, p ->
            val n = p.i("levels"); val l = Fx.luma(Fx.gauss(s, 1.5f))
            FxImage(s.w, s.h, IntArray(l.size) { i -> val x = i % s.w; val y = i / s.w
                val k = (l[i] * n / 256).toInt(); val kr = (l[y * s.w + min(s.w - 1, x + 1)] * n / 256).toInt(); val kd = (l[min(s.h - 1, y + 1) * s.w + x] * n / 256).toInt()
                Fx.gray(a(s.px[i]), if (k != kr || k != kd) 20 else 255) })
        },
        fx("outline", 6, "Dış çizgi", "Outline", pi("width", "Kalınlık", 1, 10, 3)) { s, p ->
            val w = p.i("width")
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w; val c = s.px[i]
                if (a(c) > 127) c else { var near = false
                    loop@ for (dy in -w..w) for (dx in -w..w) if (dx * dx + dy * dy <= w * w && a(s[x + dx, y + dy]) > 127) { near = true; break@loop }
                    if (near) 0xFF111111.toInt() else c } })
        },
        fx("find_edges", 6, "Kenarları bul", "Find Edges") { s, _ ->
            val (gx, gy) = Fx.sobel(s)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val m = min(1f, sqrt(gx[i] * gx[i] + gy[i] * gy[i]) / 400f)
                Fx.argbF(a(c), 255f - (255 - r(c)) * m - 255f * m * 0.3f, 255f - (255 - g(c)) * m - 255f * m * 0.3f, 255f - (255 - b(c)) * m - 255f * m * 0.3f) })
        },
        fx("edge_glow", 6, "Kenar parıltısı", "Edge Glow", p("radius", RADIUS, 0.5f, 8f, 2f), p("intensity", "Yoğunluk", 0.5f, 4f, 2f)) { s, p ->
            val e = edges(s); val gl = Fx.gauss(FxImage(s.w, s.h, IntArray(e.size) { i -> val c = s.px[i]; val t = e[i] / 255f; Fx.argbF(255, r(c) * t, g(c) * t, b(c) * t) }), p["radius"])
            Fx.map(gl) { r, g, b -> (Fx.clampF(r * p["intensity"]) shl 16) or (Fx.clampF(g * p["intensity"]) shl 8) or Fx.clampF(b * p["intensity"]) }.let { o -> FxImage(s.w, s.h, IntArray(s.px.size) { (o.px[it] and 0xFFFFFF) or (s.px[it] and 0xFF000000.toInt()) }) }
        },
        fx("line_extraction", 6, "Çizgi çıkarma", "Line Extraction", p("threshold", "Eşik", 2f, 60f, 10f), p("radius", RADIUS, 1f, 6f, 2f)) { s, p ->
            val g1 = Fx.gauss(s, 0.8f); val g2 = Fx.gauss(s, p["radius"] + 1f)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val d = Fx.lum(g2.px[i]) - Fx.lum(g1.px[i]); Fx.gray(a(s.px[i]), if (d > p["threshold"]) 0 else 255) })
        },
        fx("sketch_edges", 6, "Eskiz kenarları", "Sketch Edges", p("strength", "Güç", 0.5f, 3f, 1.4f)) { s, p ->
            val e = edges(Fx.gauss(s, 1f)); gray(s, FloatArray(e.size) { 255f - min(255f, e[it] * p["strength"]) })
        },
        fx("emboss", 6, "Kabartma", "Emboss", p("angle", "Işık açısı", 0f, 360f, 135f), p("depth", "Derinlik", 0.5f, 6f, 2f)) { s, p -> emboss(s, p["angle"], p["depth"], false) },
        fx("relief", 6, "Rölyef", "Relief", p("angle", "Işık açısı", 0f, 360f, 135f), p("depth", "Derinlik", 0.2f, 4f, 1.2f)) { s, p -> emboss(s, p["angle"], p["depth"], true) },
        fx("bevel", 6, "Eğim", "Bevel", pi("width", "Genişlik", 1, 20, 6), p("angle", "Işık açısı", 0f, 360f, 135f)) { s, p -> FxGeo.bevel(s, p.i("width"), p["angle"], 1f) },

        // ------------------------------------------------ 8 Işık ve gölge
        fx("drop_shadow", 8, "Gölge", "Drop Shadow", pi("dx", "Kaydırma X", -40, 40, 8), pi("dy", "Kaydırma Y", -40, 40, 8), p("blur", "Yumuşaklık", 0f, 30f, 6f), p("opacity", "Opaklık", 0f, 1f, 0.6f)) { s, p ->
            under(s, alphaBlur(s, p["blur"], p.i("dx"), p.i("dy")), 0x000000, p["opacity"])
        },
        fx("inner_shadow", 8, "İç gölge", "Inner Shadow", pi("dx", "Kaydırma X", -30, 30, 5), pi("dy", "Kaydırma Y", -30, 30, 5), p("blur", "Yumuşaklık", 0f, 20f, 5f), p("opacity", "Opaklık", 0f, 1f, 0.6f)) { s, p ->
            val m = alphaBlur(s, p["blur"], p.i("dx"), p.i("dy"))
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val t = (1f - m[i]) * p["opacity"]; Fx.argbF(a(c), r(c) * (1 - t), g(c) * (1 - t), b(c) * (1 - t)) })
        },
        fx("outer_glow", 8, "Dış parıltı", "Outer Glow", p("radius", RADIUS, 1f, 40f, 10f), p("opacity", "Opaklık", 0f, 1f, 0.8f), pi("hue", "Renk tonu", 0, 360, 50)) { s, p ->
            under(s, alphaBlur(s, p["radius"]), Fx.fromHsl(p["hue"], 1f, 0.6f), p["opacity"])
        },
        fx("inner_glow", 8, "İç parıltı", "Inner Glow", p("radius", RADIUS, 1f, 30f, 8f), p("opacity", "Opaklık", 0f, 1f, 0.7f), pi("hue", "Renk tonu", 0, 360, 50)) { s, p ->
            val m = alphaBlur(s, p["radius"]); lightBlend(s, FloatArray(m.size) { (1f - m[it]) * p["opacity"] * 2f }, Fx.fromHsl(p["hue"], 1f, 0.65f))
        },
        fx("bloom", 8, "Işıma (bloom)", "Bloom", pi("threshold", "Eşik", 100, 250, 180), p("radius", RADIUS, 2f, 40f, 12f), p("intensity", "Yoğunluk", 0f, 2f, 0.8f)) { s, p ->
            val t = p.i("threshold"); val br = Fx.gauss(Fx.map(s) { r, g, b -> if ((r * 299 + g * 587 + b * 114) / 1000 > t) (r shl 16) or (g shl 8) or b else 0 }, p["radius"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val q = br.px[i]; val k = p["intensity"]
                Fx.argbF(a(c), 255f * Fx.screen(r(c) / 255f, min(1f, r(q) / 255f * k)), 255f * Fx.screen(g(c) / 255f, min(1f, g(q) / 255f * k)), 255f * Fx.screen(b(c) / 255f, min(1f, b(q) / 255f * k))) })
        },
        fx("gaussian_glow", 8, "Gauss parıltısı", "Gaussian Glow", p("radius", RADIUS, 2f, 40f, 10f), p("intensity", "Yoğunluk", 0f, 1f, 0.5f)) { s, p ->
            val bl = Fx.gauss(s, p["radius"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val q = bl.px[i]; val k = p["intensity"]
                Fx.argbF(a(c), 255f * Fx.screen(r(c) / 255f, r(q) / 255f * k), 255f * Fx.screen(g(c) / 255f, g(q) / 255f * k), 255f * Fx.screen(b(c) / 255f, b(q) / 255f * k)) })
        },
        fx("light_rays", 8, "Işık hüzmeleri", "Light Rays", p("angle", "Açı", 0f, 360f, 300f), p("length", "Uzunluk", 5f, 120f, 50f), p("intensity", "Yoğunluk", 0f, 2f, 0.8f)) { s, p ->
            val bright = Fx.map(s) { r, g, b -> if ((r * 299 + g * 587 + b * 114) / 1000 > 170) (r shl 16) or (g shl 8) or b else 0 }
            val st = FxBlur.motion(bright, p["angle"], p["length"], true); val k = p["intensity"]
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val q = st.px[i]
                Fx.argbF(a(c), 255f * Fx.screen(r(c) / 255f, min(1f, r(q) / 255f * k)), 255f * Fx.screen(g(c) / 255f, min(1f, g(q) / 255f * k)), 255f * Fx.screen(b(c) / 255f, min(1f, b(q) / 255f * k))) })
        },
        fx("god_rays", 8, "Tanrı ışınları", "God Rays", p("cx", "Işık X", 0f, 1f, 0.5f), p("cy", "Işık Y", 0f, 1f, 0.15f), p("length", "Uzunluk", 0.05f, 0.8f, 0.35f), p("intensity", "Yoğunluk", 0f, 2f, 0.9f)) { s, p ->
            val bright = Fx.map(s) { r, g, b -> if ((r * 299 + g * 587 + b * 114) / 1000 > 160) (r shl 16) or (g shl 8) or b else 0 }
            val st = FxBlur.zoom(bright, p["length"], p["cx"] * s.w, p["cy"] * s.h); val k = p["intensity"]
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val q = st.px[i]
                Fx.argbF(a(c), 255f * Fx.screen(r(c) / 255f, min(1f, r(q) / 255f * k * 1.5f)), 255f * Fx.screen(g(c) / 255f, min(1f, g(q) / 255f * k * 1.5f)), 255f * Fx.screen(b(c) / 255f, min(1f, b(q) / 255f * k * 1.5f))) })
        },
        fx("lens_flare", 8, "Mercek parlaması", "Lens Flare", p("cx", "Işık X", 0f, 1f, 0.75f), p("cy", "Işık Y", 0f, 1f, 0.25f), p("intensity", "Yoğunluk", 0f, 2f, 1f)) { s, p ->
            val lx = p["cx"] * s.w; val ly = p["cy"] * s.h; val ox = s.w - lx; val oy = s.h - ly; val sz = min(s.w, s.h).toFloat()
            val light = FloatArray(s.px.size) { i -> val x = (i % s.w).toFloat(); val y = (i / s.w).toFloat()
                var v = (1f - Fx.dist(x - lx, y - ly) / (sz * 0.25f)).coerceAtLeast(0f).pow(3) * 1.5f
                for (k in 1..4) { val t = k / 5f; val gx = Fx.mix(lx, ox, t * 1.3f); val gy = Fx.mix(ly, oy, t * 1.3f); val rr = sz * (0.02f + 0.03f * k)
                    val d = Fx.dist(x - gx, y - gy); if (d < rr) v += 0.25f * (1f - d / rr) }
                v * p["intensity"] }
            lightBlend(s, light, 0xFFF2D0)
        },
        fx("vignette", 8, "Vinyet", "Vignette", p("amount", AMOUNT, -100f, 100f, 50f), p("size", "Boyut", 0.2f, 1.5f, 0.8f)) { s, p ->
            val cx = s.w / 2f; val cy = s.h / 2f; val m = Fx.dist(cx, cy) * p["size"]; val k = p["amount"] / 100f
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val d = (Fx.dist(i % s.w - cx, i / s.w - cy) / m).coerceIn(0f, 1.5f)
                val f = d * d * k; if (f >= 0) Fx.argbF(a(c), r(c) * (1 - f), g(c) * (1 - f), b(c) * (1 - f)) else Fx.argbF(a(c), r(c) - f * (255 - r(c)), g(c) - f * (255 - g(c)), b(c) - f * (255 - b(c))) })
        },
        fx("ambient_light", 8, "Ortam ışığı", "Ambient Light", p("amount", AMOUNT, 0f, 1f, 0.3f), pi("hue", "Renk tonu", 0, 360, 40)) { s, p ->
            blendWith(s, Fx.fromHsl(p["hue"], 0.8f, 0.6f), p["amount"]) { a0, b0 -> Fx.softLight(a0, b0) }
        },
        fx("rim_light", 8, "Kenar ışığı", "Rim Light", p("width", "Genişlik", 1f, 20f, 5f), p("intensity", "Yoğunluk", 0f, 2f, 1f)) { s, p ->
            val m = alphaBlur(s, p["width"]); lightBlend(s, FloatArray(m.size) { i -> if (a(s.px[i]) > 0) (1f - m[i]) * 2f * p["intensity"] else 0f }, 0xFFFFFF)
        },
        fx("highlight", 8, "Vurgular", "Highlight", p("amount", AMOUNT, -100f, 100f, -30f)) { s, p ->
            val k = p["amount"] / 100f; Fx.lut(s, Fx.table { v -> val t = ((v - 128f) / 127f).coerceIn(0f, 1f); v + k * t * t * 120f })
        },
        fx("shadow_enhance", 8, "Gölge güçlendirme", "Shadow Enhancement", p("amount", AMOUNT, -100f, 100f, 30f)) { s, p ->
            val k = p["amount"] / 100f; Fx.lut(s, Fx.table { v -> val t = ((128f - v) / 128f).coerceIn(0f, 1f); v + k * t * t * 120f })
        },
        fx("dodge", 8, "Açma (dodge)", "Dodge", p("amount", AMOUNT, 0f, 1f, 0.3f)) { s, p ->
            val k = p["amount"]; Fx.lut(s, Fx.table { v -> min(255f, v / (1f - k * 0.7f * (1f - abs(v - 128f) / 128f) + 1e-3f)) })
        },
        fx("burn", 8, "Yakma (burn)", "Burn", p("amount", AMOUNT, 0f, 1f, 0.3f)) { s, p ->
            val k = p["amount"]; Fx.lut(s, Fx.table { v -> 255f - min(255f, (255f - v) / (1f - k * 0.7f * (1f - abs(v - 128f) / 128f) + 1e-3f)) })
        },
        fx("soft_light", 8, "Yumuşak ışık", "Soft Light", pi("hue", "Renk tonu", 0, 360, 30), p("amount", AMOUNT, 0f, 1f, 0.6f)) { s, p ->
            blendWith(s, Fx.fromHsl(p["hue"], 0.7f, 0.55f), p["amount"]) { a0, b0 -> Fx.softLight(a0, b0) }
        },
        fx("hard_light", 8, "Sert ışık", "Hard Light", pi("hue", "Renk tonu", 0, 360, 200), p("amount", AMOUNT, 0f, 1f, 0.5f)) { s, p ->
            blendWith(s, Fx.fromHsl(p["hue"], 0.7f, 0.55f), p["amount"]) { a0, b0 -> Fx.hardLight(a0, b0) }
        },
    )

    @Suppress("unused") private fun angleOf(x: Float, y: Float) = atan2(y, x)
}
