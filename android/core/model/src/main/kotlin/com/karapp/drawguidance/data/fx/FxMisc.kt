package com.karapp.drawguidance.data.fx

import com.karapp.drawguidance.data.fx.Fx.a
import com.karapp.drawguidance.data.fx.Fx.b
import com.karapp.drawguidance.data.fx.Fx.g
import com.karapp.drawguidance.data.fx.Fx.r
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** v64 K7 kategori 10 (piksel ve palet), 11 (morfolojik), 12 (özel görüntü işleme). */
internal object FxMisc {
    private const val AMOUNT = "Miktar"
    private const val RADIUS = "Yarıçap"

    fun pixelate(src: FxImage, cell: Int): FxImage {
        val c = max(1, cell); val out = IntArray(src.px.size)
        var by = 0
        while (by < src.h) {
            var bx = 0
            while (bx < src.w) {
                var sa = 0; var sr = 0; var sg = 0; var sb = 0; var n = 0
                for (y in by until min(src.h, by + c)) for (x in bx until min(src.w, bx + c)) { val p = src.px[y * src.w + x]; sa += a(p); sr += r(p); sg += g(p); sb += b(p); n++ }
                val v = Fx.argb(sa / n, sr / n, sg / n, sb / n)
                for (y in by until min(src.h, by + c)) for (x in bx until min(src.w, bx + c)) out[y * src.w + x] = v
                bx += c
            }
            by += c
        }
        return FxImage(src.w, src.h, out)
    }

    /** Voronoi hücreleri (rastgele merkezler, ızgara başına bir); [f] hücre rengini ve kenar mesafesini kullanır. */
    private fun cells(src: FxImage, cell: Int, seed: Int): Pair<IntArray, FloatArray> {
        val c = max(2, cell); val gw = (src.w + c - 1) / c; val gh = (src.h + c - 1) / c
        val rng = Rng(seed)
        val cx = FloatArray(gw * gh); val cy = FloatArray(gw * gh)
        for (j in 0 until gh) for (i in 0 until gw) { cx[j * gw + i] = (i + rng.unit()) * c; cy[j * gw + i] = (j + rng.unit()) * c }
        val owner = IntArray(src.px.size); val edge = FloatArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            val gi = x / c; val gj = y / c; var best = -1; var bd = Float.MAX_VALUE; var second = Float.MAX_VALUE
            for (j in gj - 1..gj + 1) for (i in gi - 1..gi + 1) {
                if (i < 0 || j < 0 || i >= gw || j >= gh) continue
                val k = j * gw + i; val d = (cx[k] - x) * (cx[k] - x) + (cy[k] - y) * (cy[k] - y)
                if (d < bd) { second = bd; bd = d; best = k } else if (d < second) second = d
            }
            owner[y * src.w + x] = best; edge[y * src.w + x] = sqrt(second) - sqrt(bd)
        }
        val sums = Array(gw * gh) { IntArray(5) }
        for (i in owner.indices) { val s = sums[owner[i]]; val p = src.px[i]; s[0] += a(p); s[1] += r(p); s[2] += g(p); s[3] += b(p); s[4]++ }
        val col = IntArray(gw * gh) { k -> val s = sums[k]; if (s[4] == 0) 0 else Fx.argb(s[0] / s[4], s[1] / s[4], s[2] / s[4], s[3] / s[4]) }
        return IntArray(owner.size) { col[owner[it]] } to edge
    }

    private fun bayer(n: Int): Array<IntArray> {
        var m = arrayOf(intArrayOf(0, 2), intArrayOf(3, 1))
        while (m.size < n) {
            val s = m.size; val nm = Array(s * 2) { IntArray(s * 2) }
            for (y in 0 until s) for (x in 0 until s) { val v = m[y][x] * 4; nm[y][x] = v; nm[y][x + s] = v + 2; nm[y + s][x] = v + 3; nm[y + s][x + s] = v + 1 }
            m = nm
        }
        return m
    }

    private fun ordered(src: FxImage, levels: Int, size: Int): FxImage {
        val m = bayer(size); val n = m.size; val q = levels - 1
        return FxImage(src.w, src.h, IntArray(src.px.size) { i -> val x = i % src.w; val y = i / src.w; val t = (m[y % n][x % n] + 0.5f) / (n * n) - 0.5f; val c = src.px[i]
            fun ch(v: Int) = Fx.clamp(Math.round(((v / 255f) * q + t).coerceIn(0f, q.toFloat()) ) * 255 / q)
            Fx.argb(a(c), ch(r(c)), ch(g(c)), ch(b(c))) })
    }

    /** Floyd–Steinberg hata dağıtımı; [pal] verilirse palete, yoksa [levels] düzeye. */
    private fun floyd(src: FxImage, levels: Int, pal: IntArray? = null): FxImage {
        val w = src.w; val h = src.h; val er = FloatArray(w * h); val eg = FloatArray(w * h); val eb = FloatArray(w * h)
        for (i in src.px.indices) { er[i] = r(src.px[i]).toFloat(); eg[i] = g(src.px[i]).toFloat(); eb[i] = b(src.px[i]).toFloat() }
        val out = IntArray(w * h); val q = max(1, levels - 1)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x; val ro = er[i].coerceIn(0f, 255f); val go = eg[i].coerceIn(0f, 255f); val bo = eb[i].coerceIn(0f, 255f)
            val nc = if (pal != null) Fx.nearest(pal, ro.toInt(), go.toInt(), bo.toInt()) else
                (Fx.clamp(Math.round(ro / 255f * q) * 255 / q) shl 16) or (Fx.clamp(Math.round(go / 255f * q) * 255 / q) shl 8) or Fx.clamp(Math.round(bo / 255f * q) * 255 / q)
            out[i] = (nc and 0xFFFFFF) or (src.px[i] and 0xFF000000.toInt())
            val dr = ro - r(nc); val dg = go - g(nc); val db = bo - b(nc)
            fun spread(xx: Int, yy: Int, f: Float) { if (xx in 0 until w && yy < h) { val j = yy * w + xx; er[j] += dr * f; eg[j] += dg * f; eb[j] += db * f } }
            spread(x + 1, y, 7f / 16f); spread(x - 1, y + 1, 3f / 16f); spread(x, y + 1, 5f / 16f); spread(x + 1, y + 1, 1f / 16f)
        }
        return FxImage(w, h, out)
    }

    /** Hazır paletler (paletle). */
    val palettes: List<IntArray> = listOf(
        intArrayOf(0x000000, 0x1D2B53, 0x7E2553, 0x008751, 0xAB5236, 0x5F574F, 0xC2C3C7, 0xFFF1E8, 0xFF004D, 0xFFA300, 0xFFEC27, 0x00E436, 0x29ADFF, 0x83769C, 0xFF77A8, 0xFFCCAA),
        intArrayOf(0x0F380F, 0x306230, 0x8BAC0F, 0x9BBC0F),
        intArrayOf(0x000000, 0xFFFFFF, 0x880000, 0xAAFFEE, 0xCC44CC, 0x00CC55, 0x0000AA, 0xEEEE77, 0xDD8855, 0x664400, 0xFF7777, 0x333333, 0x777777, 0xAAFF66, 0x0088FF, 0xBBBBBB),
        intArrayOf(0x2E3440, 0x4C566A, 0xD8DEE9, 0xECEFF4, 0x88C0D0, 0x5E81AC, 0xBF616A, 0xD08770, 0xEBCB8B, 0xA3BE8C, 0xB48EAD),
    )

    private val webSafe: IntArray = IntArray(216) { k -> ((k / 36) * 51 shl 16) or ((k / 6 % 6) * 51 shl 8) or (k % 6 * 51) }

    /** Canny: Sobel, yön bastırma, iki eşikli histerezis. */
    fun canny(src: FxImage, low: Float, high: Float): FxImage {
        val w = src.w; val h = src.h; val (gx, gy) = Fx.sobel(Fx.gauss(src, 1.4f))
        val mag = FloatArray(w * h) { sqrt(gx[it] * gx[it] + gy[it] * gy[it]) / 4f }
        val nms = FloatArray(w * h)
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x; val ang = ((Math.toDegrees(atan2(gy[i], gx[i]).toDouble()) + 180.0) % 180.0)
            val (a1, a2) = when { ang < 22.5 || ang >= 157.5 -> mag[i - 1] to mag[i + 1]; ang < 67.5 -> mag[i - w + 1] to mag[i + w - 1]; ang < 112.5 -> mag[i - w] to mag[i + w]; else -> mag[i - w - 1] to mag[i + w + 1] }
            nms[i] = if (mag[i] >= a1 && mag[i] >= a2) mag[i] else 0f
        }
        val edge = BooleanArray(w * h); val stack = ArrayDeque<Int>()
        for (i in nms.indices) if (nms[i] >= high) { edge[i] = true; stack.addLast(i) }
        while (stack.isNotEmpty()) {
            val i = stack.removeLast(); val x = i % w; val y = i / w
            for (dy in -1..1) for (dx in -1..1) { val xx = x + dx; val yy = y + dy; if (xx !in 0 until w || yy !in 0 until h) continue
                val j = yy * w + xx; if (!edge[j] && nms[j] >= low) { edge[j] = true; stack.addLast(j) } }
        }
        return FxImage(w, h, IntArray(w * h) { Fx.gray(a(src.px[it]), if (edge[it]) 255 else 0) })
    }

    /** Zhang–Suen inceltme (koyu pikseller ön plan). */
    private fun skeleton(m: BooleanArray, w: Int, h: Int): BooleanArray {
        val img = m.copyOf(); var changed = true; var it = 0
        while (changed && it < 60) {
            changed = false; it++
            for (step in 0..1) {
                val del = ArrayList<Int>()
                for (y in 1 until h - 1) for (x in 1 until w - 1) {
                    val i = y * w + x; if (!img[i]) continue
                    val n = booleanArrayOf(img[i - w], img[i - w + 1], img[i + 1], img[i + w + 1], img[i + w], img[i + w - 1], img[i - 1], img[i - w - 1])
                    val bn = n.count { it }; if (bn < 2 || bn > 6) continue
                    var an = 0; for (k in 0 until 8) if (!n[k] && n[(k + 1) % 8]) an++
                    if (an != 1) continue
                    if (step == 0 && (n[0] && n[2] && n[4] || n[2] && n[4] && n[6])) continue
                    if (step == 1 && (n[0] && n[2] && n[6] || n[0] && n[4] && n[6])) continue
                    del += i
                }
                if (del.isNotEmpty()) { changed = true; del.forEach { img[it] = false } }
            }
        }
        return img
    }

    /** İki geçişli yaklaşık Öklid uzaklık dönüşümü (koyu piksellere uzaklık). */
    private fun distance(m: BooleanArray, w: Int, h: Int): FloatArray {
        val inf = 1e9f; val d = FloatArray(w * h) { if (m[it]) 0f else inf }
        val s2 = 1.4142f
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x; var v = d[i]
            if (x > 0) v = min(v, d[i - 1] + 1); if (y > 0) v = min(v, d[i - w] + 1); if (x > 0 && y > 0) v = min(v, d[i - w - 1] + s2); if (x < w - 1 && y > 0) v = min(v, d[i - w + 1] + s2); d[i] = v }
        for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) { val i = y * w + x; var v = d[i]
            if (x < w - 1) v = min(v, d[i + 1] + 1); if (y < h - 1) v = min(v, d[i + w] + 1); if (x < w - 1 && y < h - 1) v = min(v, d[i + w + 1] + s2); if (x > 0 && y < h - 1) v = min(v, d[i + w - 1] + s2); d[i] = v }
        return d
    }

    /** Kenar (çerçeve) piksellerinin ortalama rengi: arka plan tahmini. */
    private fun borderColor(src: FxImage): Int {
        var sr = 0L; var sg = 0L; var sb = 0L; var n = 0
        for (x in 0 until src.w) for (y in intArrayOf(0, src.h - 1)) { val c = src[x, y]; sr += r(c); sg += g(c); sb += b(c); n++ }
        for (y in 0 until src.h) for (x in intArrayOf(0, src.w - 1)) { val c = src[x, y]; sr += r(c); sg += g(c); sb += b(c); n++ }
        return ((sr / n).toInt() shl 16) or ((sg / n).toInt() shl 8) or (sb / n).toInt()
    }

    /** Arka plan olasılığı (0..1): kenar rengine yakınlık, yumuşatılmış. */
    private fun bgMask(src: FxImage, tolerance: Float): FloatArray {
        val bc = borderColor(src); val tol = max(1f, tolerance * 4.41f)
        val raw = FxImage(src.w, src.h, IntArray(src.px.size) { i -> val c = src.px[i]
            val d = sqrt(((r(c) - r(bc)) * (r(c) - r(bc)) + (g(c) - g(bc)) * (g(c) - g(bc)) + (b(c) - b(bc)) * (b(c) - b(bc))).toFloat())
            Fx.gray(255, if (d < tol) 255 else 0) })
        val sm = Fx.gauss(raw, 2f)
        return FloatArray(src.px.size) { r(sm.px[it]) / 255f }
    }

    val defs: List<FxDef> = listOf(
        // ------------------------------------------------ 10 Piksel ve renk paleti
        fx("pixelize", 10, "Pikselleştir", "Pixelize", pi("cell", "Hücre boyu", 2, 64, 8)) { s, p -> pixelate(s, p.i("cell")) },
        fx("mosaic", 10, "Mozaik", "Mosaic", pi("cell", "Hücre boyu", 4, 64, 12), pi("grout", "Derz", 0, 4, 1)) { s, p ->
            val c = p.i("cell"); val gr = p.i("grout"); val px = pixelate(s, c)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w; if (x % c < gr || y % c < gr) (s.px[i] and 0xFF000000.toInt()) or 0x3A3A3A else px.px[i] })
        },
        fx("crystallize", 10, "Kristalleştir", "Crystallize", pi("cell", "Hücre boyu", 4, 80, 16)) { s, p -> FxImage(s.w, s.h, cells(s, p.i("cell"), 71).first) },
        fx("pointillize", 10, "Noktala", "Pointillize", pi("cell", "Nokta boyu", 3, 40, 10)) { s, p ->
            val (col, edge) = cells(s, p.i("cell"), 72); val rr = p.i("cell") * 0.35f
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> if (edge[i] > rr * 0.6f) col[i] else (s.px[i] and 0xFF000000.toInt()) or 0xFFFFFF })
        },
        fx("color_quantization", 10, "Renk nicemleme", "Color Quantization", pi("colors", "Renk sayısı", 2, 64, 16)) { s, p ->
            val pal = Fx.palette(s, p.i("colors")); Fx.map(s) { r, g, b -> Fx.nearest(pal, r, g, b) }
        },
        fx("palettize", 10, "Paletle", "Palettize", pi("palette", "Palet", 0, 3, 0), pi("dither", "Titreşim", 0, 1, 0)) { s, p ->
            val pal = palettes[p.i("palette").coerceIn(0, palettes.size - 1)]
            if (p.i("dither") == 1) floyd(s, 2, pal) else Fx.map(s) { r, g, b -> Fx.nearest(pal, r, g, b) }
        },
        fx("index_color", 10, "Dizinli renk", "Index Color", pi("dither", "Titreşim", 0, 1, 1)) { s, p ->
            if (p.i("dither") == 1) floyd(s, 2, webSafe) else Fx.map(s) { r, g, b -> Fx.nearest(webSafe, r, g, b) }
        },
        fx("dithering", 10, "Titreşim (dithering)", "Dithering", pi("levels", "Düzey", 2, 8, 2)) { s, p ->
            val rng = Rng(73); val q = p.i("levels") - 1
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val t = rng.unit() - 0.5f
                fun ch(v: Int) = Fx.clamp(Math.round(((v / 255f) * q + t).coerceIn(0f, q.toFloat())) * 255 / q)
                Fx.argb(a(c), ch(r(c)), ch(g(c)), ch(b(c))) })
        },
        fx("ordered_dithering", 10, "Sıralı titreşim", "Ordered Dithering", pi("levels", "Düzey", 2, 8, 2)) { s, p -> ordered(s, p.i("levels"), 4) },
        fx("floyd_steinberg", 10, "Floyd-Steinberg titreşimi", "Floyd-Steinberg Dithering", pi("levels", "Düzey", 2, 8, 2)) { s, p -> floyd(s, p.i("levels")) },
        fx("bayer_dithering", 10, "Bayer titreşimi", "Bayer Dithering", pi("size", "Matris", 2, 8, 8), pi("levels", "Düzey", 2, 8, 2)) { s, p ->
            val sz = p.i("size").let { if (it <= 2) 2 else if (it <= 4) 4 else 8 }; ordered(s, p.i("levels"), sz)
        },
        fx("color_reduction", 10, "Renk azaltma", "Color Reduction", pi("bits", "Kanal biti", 1, 7, 3)) { s, p ->
            val sh = 8 - p.i("bits"); val mask = (0xFF shl sh) and 0xFF
            Fx.lut(s, IntArray(256) { v -> Fx.clamp((v and mask) + (1 shl sh) / 2) })
        },
        fx("palette_extraction", 10, "Palet çıkarma", "Palette Extraction", pi("colors", "Renk sayısı", 2, 16, 6)) { s, p ->
            // Resim, çıkarılan paletin renklerine indirgenir; palet ayrıca `V64Effects.paletteOf` ile alınır
            val pal = Fx.palette(s, p.i("colors")); Fx.map(s) { r, g, b -> Fx.nearest(pal, r, g, b) }
        },

        // ------------------------------------------------ 11 Morfolojik ve şekil işleme
        fx("erosion", 11, "Aşındırma", "Erosion", pi("radius", RADIUS, 1, 10, 2)) { s, p -> Fx.minMax(s, p.i("radius"), true) },
        fx("dilation", 11, "Genişletme", "Dilation", pi("radius", RADIUS, 1, 10, 2)) { s, p -> Fx.minMax(s, p.i("radius"), false) },
        fx("opening", 11, "Açma", "Opening", pi("radius", RADIUS, 1, 10, 2)) { s, p -> Fx.minMax(Fx.minMax(s, p.i("radius"), true), p.i("radius"), false) },
        fx("closing", 11, "Kapama", "Closing", pi("radius", RADIUS, 1, 10, 2)) { s, p -> Fx.minMax(Fx.minMax(s, p.i("radius"), false), p.i("radius"), true) },
        fx("skeletonization", 11, "İskeletleştirme", "Skeletonization", pi("threshold", "Eşik", 20, 240, 128)) { s, p ->
            Fx.fromMask(s, skeleton(Fx.mask(s, p.i("threshold")), s.w, s.h))
        },
        fx("morph_gradient", 11, "Morfolojik gradyan", "Morphological Gradient", pi("radius", RADIUS, 1, 6, 1)) { s, p ->
            val d = Fx.minMax(s, p.i("radius"), false); val e = Fx.minMax(s, p.i("radius"), true)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> Fx.gray(a(s.px[i]), abs(Fx.lum(d.px[i]) - Fx.lum(e.px[i]))) })
        },
        fx("distance_transform", 11, "Uzaklık dönüşümü", "Distance Transform", pi("threshold", "Eşik", 20, 240, 128), p("scale", "Ölçek", 0.5f, 10f, 3f)) { s, p ->
            val d = distance(Fx.mask(s, p.i("threshold")), s.w, s.h); FxImage(s.w, s.h, IntArray(d.size) { Fx.gray(255, Fx.clampF(min(255f, d[it] * p["scale"]))) })
        },
        fx("contour_extraction", 11, "Kontur çıkarma", "Contour Extraction", pi("threshold", "Eşik", 20, 240, 128)) { s, p ->
            val m = Fx.mask(s, p.i("threshold")); val w = s.w
            FxImage(s.w, s.h, IntArray(m.size) { i -> val x = i % w; val y = i / w
                val edge = m[i] && (x == 0 || y == 0 || x == w - 1 || y == s.h - 1 || !m[i - 1] || !m[i + 1] || !m[i - w] || !m[i + w])
                if (edge) 0xFF000000.toInt() else -1 })
        },
        fx("shape_smoothing", 11, "Şekil yumuşatma", "Shape Smoothing", p("radius", RADIUS, 1f, 10f, 3f), pi("threshold", "Eşik", 20, 240, 128)) { s, p ->
            val m = Fx.fromMask(s, Fx.mask(s, p.i("threshold"))); val bl = Fx.gauss(m, p["radius"])
            FxImage(s.w, s.h, IntArray(m.px.size) { i -> val v = r(bl.px[i]); if (v < 128) 0xFF000000.toInt() else -1 })
        },
        fx("corner_rounding", 11, "Köşe yuvarlatma", "Corner Rounding", pi("radius", RADIUS, 1, 12, 4)) { s, p ->
            val rr = p.i("radius"); val opened = Fx.minMax(Fx.minMax(s, rr, true), rr, false); Fx.minMax(Fx.minMax(opened, rr, false), rr, true)
        },

        // ------------------------------------------------ 12 Özel görüntü işleme
        fx("auto_color", 12, "Otomatik renk", "Auto Color", p("clip", "Kırpma %", 0f, 5f, 0.5f)) { s, p -> FxColor.stretch(s, p["clip"], true) },
        fx("auto_white_balance", 12, "Otomatik beyaz dengesi", "Auto White Balance") { s, _ ->
            var sr = 0L; var sg = 0L; var sb = 0L; var n = 0
            for (c in s.px) if (a(c) > 0) { sr += r(c); sg += g(c); sb += b(c); n++ }
            if (n == 0) s.copy() else { val mr = max(1f, sr.toFloat() / n); val mg = max(1f, sg.toFloat() / n); val mb = max(1f, sb.toFloat() / n); val m = (mr + mg + mb) / 3f
                Fx.lut(s, Fx.table { it * m / mr }, Fx.table { it * m / mg }, Fx.table { it * m / mb }) }
        },
        fx("color_replacement", 12, "Renk değiştirme", "Color Replacement", p("from", "Kaynak ton", 0f, 360f, 0f), p("to", "Hedef ton", 0f, 360f, 200f), p("range", "Aralık", 5f, 90f, 30f)) { s, p ->
            Fx.map(s) { r, g, b -> val h = Fx.toHsl(r, g, b); val d = abs(((h[0] - p["from"] + 540f) % 360f) - 180f)
                if (d > p["range"] || h[1] < 0.08f) (r shl 16) or (g shl 8) or b else { val t = 1f - d / p["range"]; Fx.fromHsl(h[0] + ((p["to"] - p["from"] + 540f) % 360f - 180f) * t, h[1], h[2]) } }
        },
        fx("selective_blur", 12, "Seçici bulanıklık", "Selective Blur", pi("radius", RADIUS, 1, 8, 3), p("threshold", "Eşik", 2f, 60f, 15f)) { s, p ->
            FxBlur.bilateral(s, p.i("radius"), 50f, p["threshold"])
        },
        fx("background_blur", 12, "Arka plan bulanıklığı", "Background Blur", p("radius", RADIUS, 2f, 40f, 12f), p("tolerance", "Tolerans", 5f, 80f, 25f)) { s, p ->
            val m = bgMask(s, p["tolerance"]); val bl = Fx.gauss(s, p["radius"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val q = bl.px[i]; val t = m[i]
                Fx.argbF(a(c), Fx.mix(r(c).toFloat(), r(q).toFloat(), t), Fx.mix(g(c).toFloat(), g(q).toFloat(), t), Fx.mix(b(c).toFloat(), b(q).toFloat(), t)) })
        },
        fx("background_removal", 12, "Arka plan kaldırma", "Background Removal", p("tolerance", "Tolerans", 5f, 80f, 25f)) { s, p ->
            val m = bgMask(s, p["tolerance"]); FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; (Fx.clampF(a(c) * (1f - m[i])) shl 24) or (c and 0xFFFFFF) })
        },
        fx("foreground_extraction", 12, "Ön plan çıkarma", "Foreground Extraction", p("tolerance", "Tolerans", 5f, 80f, 25f), pi("feather", "Yumuşatma", 0, 8, 2)) { s, p ->
            val m = bgMask(s, p["tolerance"]); val fm = Fx.gauss(FxImage(s.w, s.h, IntArray(m.size) { Fx.gray(255, Fx.clampF((1f - m[it]) * 255f)) }), p["feather"].toFloat())
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val k = r(fm.px[i]) / 255f; (Fx.clampF(a(c) * (if (k > 0.5f) 1f else k * 2f)) shl 24) or (c and 0xFFFFFF) })
        },
        fx("alpha_mask", 12, "Saydamlık maskesi", "Alpha Mask", pi("invert", "Ters", 0, 1, 0)) { s, p ->
            val inv = p.i("invert") == 1
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val l = Fx.lum(c); val al = if (inv) 255 - l else l; (Fx.clamp(a(c) * al / 255) shl 24) or (c and 0xFFFFFF) })
        },
        fx("transparency", 12, "Saydamlık ayarı", "Transparency Adjustment", p("opacity", "Opaklık", 0f, 1f, 0.6f)) { s, p ->
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; (Fx.clampF(a(c) * p["opacity"]) shl 24) or (c and 0xFFFFFF) })
        },
        fx("channel_isolation", 12, "Kanal ayırma", "Channel Isolation", pi("channel", "Kanal", 0, 2, 0), pi("gray", "Gri", 0, 1, 0)) { s, p ->
            val ch = p.i("channel"); val gr = p.i("gray") == 1
            Fx.map(s) { r, g, b -> val v = when (ch) { 0 -> r; 1 -> g; else -> b }; if (gr) (v shl 16) or (v shl 8) or v else when (ch) { 0 -> r shl 16; 1 -> g shl 8; else -> b } }
        },
        fx("channel_maximize", 12, "Kanal en büyük", "Channel Maximize") { s, _ ->
            Fx.map(s) { r, g, b -> val m = max(r, max(g, b)); ((if (r == m) r else 0) shl 16) or ((if (g == m) g else 0) shl 8) or (if (b == m) b else 0) }
        },
        fx("channel_minimize", 12, "Kanal en küçük", "Channel Minimize") { s, _ ->
            Fx.map(s) { r, g, b -> val m = min(r, min(g, b)); ((if (r == m) r else 255) shl 16) or ((if (g == m) g else 255) shl 8) or (if (b == m) b else 255) }
        },
        fx("normalize", 12, "Normalleştir", "Normalize") { s, _ -> FxColor.stretch(s, 0f, false) },
        fx("wavelet_decompose", 12, "Dalgacık ayrıştırma", "Wavelet Decompose", pi("level", "Düzey", 1, 5, 2)) { s, p ->
            // Seçilen düzeyin ayrıntı katmanı (128 gri tabanlı); Uygula pencerede katmanlara ayırma seçeneğini de sunar
            val lv = p.i("level"); var cur = s; var prev = s
            for (k in 1..lv) { prev = cur; cur = Fx.boxBlur(cur, 1 shl (k - 1)) }
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = prev.px[i]; val d = cur.px[i]; Fx.argb(a(s.px[i]), r(c) - r(d) + 128, g(c) - g(d) + 128, b(c) - b(d) + 128) })
        },
        fx("frequency_separation", 12, "Frekans ayırma", "Frequency Separation", p("radius", RADIUS, 1f, 30f, 6f), pi("part", "Katman", 0, 1, 0)) { s, p ->
            val low = Fx.gauss(s, p["radius"])
            if (p.i("part") == 0) low else FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val d = low.px[i]; Fx.argb(a(c), r(c) - r(d) + 128, g(c) - g(d) + 128, b(c) - b(d) + 128) })
        },
        fx("texture_synthesis", 12, "Doku sentezi", "Texture Synthesis", pi("patch", "Parça boyu", 8, 128, 32)) { s, p ->
            // Kaynaktan rastgele parçalar dikişleri yumuşatılarak döşenir
            val ps = min(p.i("patch"), min(s.w, s.h)); val rng = Rng(81); val out = IntArray(s.px.size)
            var by = 0
            while (by < s.h) { var bx = 0
                while (bx < s.w) { val sx = (rng.unit() * max(1, s.w - ps)).toInt(); val sy = (rng.unit() * max(1, s.h - ps)).toInt()
                    for (y in by until min(s.h, by + ps)) for (x in bx until min(s.w, bx + ps)) out[y * s.w + x] = s[sx + x - bx, sy + y - by]
                    bx += ps }
                by += ps }
            Fx.blend(FxImage(s.w, s.h, out), Fx.boxBlur(FxImage(s.w, s.h, out), 2), 0.25f)
        },
        fx("pattern_generation", 12, "Desen üretme", "Pattern Generation", pi("type", "Desen", 0, 3, 0), p("scale", "Ölçek", 4f, 80f, 20f), p("amount", AMOUNT, 0f, 1f, 0.5f)) { s, p ->
            val t = p.i("type"); val sc = p["scale"]
            FxColor.texture(s, p["amount"]) { x, y -> when (t) {
                0 -> if (((x + y) / sc).toInt() % 2 == 0) 1f else 0.4f
                1 -> if (((x / sc).toInt() + (y / sc).toInt()) % 2 == 0) 1f else 0.4f
                2 -> { val fx = x % sc - sc / 2f; val fy = y % sc - sc / 2f; if (sqrt(fx * fx + fy * fy) < sc * 0.3f) 0.4f else 1f }
                else -> 0.7f + 0.3f * kotlin.math.sin(x / sc * 6.283f + kotlin.math.sin(y / sc * 3.14f) * 2f) } }
        },
        fx("fractal_generation", 12, "Fraktal üretme", "Fractal Generation", pi("type", "Tür", 0, 1, 0), p("zoom", "Yakınlık", 0.5f, 6f, 1f), p("amount", AMOUNT, 0f, 1f, 0.6f)) { s, p ->
            val jul = p.i("type") == 1; val z = p["zoom"]; val sc = 3f / (min(s.w, s.h) * z)
            val fr = FxImage(s.w, s.h, IntArray(s.px.size) { i ->
                val x0 = (i % s.w - s.w / 2f) * sc - (if (jul) 0f else 0.5f); val y0 = (i / s.w - s.h / 2f) * sc
                var zx = if (jul) x0 else 0f; var zy = if (jul) y0 else 0f; val cx = if (jul) -0.8f else x0; val cy = if (jul) 0.156f else y0
                var it = 0; while (it < 64 && zx * zx + zy * zy < 4f) { val t = zx * zx - zy * zy + cx; zy = 2 * zx * zy + cy; zx = t; it++ }
                if (it >= 64) 0xFF000000.toInt() else 0xFF000000.toInt() or Fx.fromHsl(200f + it * 9f, 0.8f, 0.5f) })
            Fx.blend(s, FxImage(s.w, s.h, IntArray(s.px.size) { (fr.px[it] and 0xFFFFFF) or (s.px[it] and 0xFF000000.toInt()) }), p["amount"])
        },
        fx("raindrops", 12, "Yağmur damlaları", "Raindrops", pi("count", "Damla sayısı", 10, 400, 80), p("size", "Boyut", 2f, 40f, 12f)) { s, p ->
            val rng = Rng(82); val n = p.i("count"); val drops = Array(n) { floatArrayOf(rng.unit() * s.w, rng.unit() * s.h, p["size"] * (0.4f + rng.unit())) }
            val out = s.px.copyOf()
            for (d in drops) { val rr = d[2]; val x0 = floor(d[0] - rr).toInt(); val y0 = floor(d[1] - rr).toInt()
                for (y in y0..y0 + (2 * rr).toInt()) for (x in x0..x0 + (2 * rr).toInt()) {
                    if (x !in 0 until s.w || y !in 0 until s.h) continue
                    val dx = (x - d[0]) / rr; val dy = (y - d[1]) / rr; val q = dx * dx + dy * dy; if (q > 1f) continue
                    val k = 1f - sqrt(1f - q); val c = Fx.sample(s, d[0] + dx * rr * (1f - k) * 0.5f, d[1] + dy * rr * (1f - k) * 0.5f)
                    val light = if (dx < -0.2f && dy < -0.2f) 40f * (1f - q) else 0f
                    out[y * s.w + x] = Fx.argbF(a(s.px[y * s.w + x]), r(c) * 0.9f + light, g(c) * 0.9f + light, b(c) * 0.95f + light) } }
            FxImage(s.w, s.h, out)
        },
        fx("small_tiles", 12, "Küçük karolar", "Small Tiles", pi("size", "Karo boyu", 4, 60, 14), pi("gap", "Aralık", 0, 6, 2)) { s, p ->
            val c = p.i("size"); val gp = p.i("gap"); val px = pixelate(s, c)
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val x = i % s.w; val y = i / s.w; val lx = x % c; val ly = y % c
                if (lx < gp || ly < gp) (s.px[i] and 0xFF000000.toInt()) or 0xF2F2F2 else { val q = px.px[i]; val sh = if (lx == gp || ly == gp) 30f else if (lx == c - 1 || ly == c - 1) -30f else 0f
                    Fx.argbF(a(q), r(q) + sh, g(q) + sh, b(q) + sh) } })
        },
    )
}
