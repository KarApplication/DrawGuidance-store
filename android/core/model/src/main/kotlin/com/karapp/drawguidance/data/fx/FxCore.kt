package com.karapp.drawguidance.data.fx

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * v64 K5–K7 efekt motorunun temel parçaları (Android ve iOS aynı algoritma; iOS `FxCore.swift`). Pikseller ARGB
 * (düz alfa) [IntArray]. Bütün yardımcılar saf ve deterministik: rastgelelik [Rng] (xorshift32, tohumlu).
 */
class FxImage(val w: Int, val h: Int, val px: IntArray) {
    init { require(px.size == w * h) }
    fun copy(): FxImage = FxImage(w, h, px.copyOf())
    fun blank(): FxImage = FxImage(w, h, IntArray(w * h))
    operator fun get(x: Int, y: Int): Int = px[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]
}

/** Deterministik rastgele (xorshift32): iki platformda aynı dizi. */
class Rng(seed: Int) {
    private var s: Int = if (seed == 0) 0x2545F491 else seed
    fun next(): Int { var x = s; x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5); s = x; return x }
    /** 0..1 */
    fun unit(): Float = (next() ushr 8) / 16777216f
    /** −1..1 */
    fun signed(): Float = unit() * 2f - 1f
    /** Yaklaşık normal (12 tekdüzenin toplamı). */
    fun gauss(): Float { var t = 0f; repeat(12) { t += unit() }; return t - 6f }
}

object Fx {
    fun a(c: Int) = (c ushr 24) and 0xFF
    fun r(c: Int) = (c shr 16) and 0xFF
    fun g(c: Int) = (c shr 8) and 0xFF
    fun b(c: Int) = c and 0xFF
    fun clamp(v: Int) = if (v < 0) 0 else if (v > 255) 255 else v
    fun clampF(v: Float): Int = clamp(v.roundToInt())
    fun argb(a: Int, r: Int, g: Int, b: Int) = (clamp(a) shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)
    fun argbF(a: Int, r: Float, g: Float, b: Float) = argb(a, r.roundToInt(), g.roundToInt(), b.roundToInt())
    fun lum(c: Int): Int = (r(c) * 299 + g(c) * 587 + b(c) * 114 + 500) / 1000
    fun lumF(r: Float, g: Float, b: Float) = 0.299f * r + 0.587f * g + 0.114f * b
    fun gray(a: Int, v: Int) = argb(a, v, v, v)
    fun parse(hex: String): Int = (hex.removePrefix("#").toLongOrNull(16) ?: 0L).toInt() or (0xFF shl 24)
    fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** Her pikselin rengini [f] ile değiştirir (alfa korunur). */
    inline fun map(src: FxImage, f: (Int, Int, Int) -> Int): FxImage {
        val out = IntArray(src.px.size)
        for (i in out.indices) { val c = src.px[i]; out[i] = (f(r(c), g(c), b(c)) and 0xFFFFFF) or (c and 0xFF000000.toInt()) }
        return FxImage(src.w, src.h, out)
    }

    /** 0..255 değer tablosuyla kanalları eşler. */
    fun lut(src: FxImage, rl: IntArray, gl: IntArray = rl, bl: IntArray = rl): FxImage = map(src) { r, g, b -> (rl[r] shl 16) or (gl[g] shl 8) or bl[b] }

    fun table(f: (Int) -> Float): IntArray = IntArray(256) { clampF(f(it)) }

    // ---------------------------------------------------------------- HSL / HSV

    /** RGB (0..255) → HSL (h 0..360, s 0..1, l 0..1). */
    fun toHsl(r: Int, g: Int, b: Int): FloatArray {
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val mx = max(rf, max(gf, bf)); val mn = min(rf, min(gf, bf))
        val l = (mx + mn) / 2f
        if (mx == mn) return floatArrayOf(0f, 0f, l)
        val d = mx - mn
        val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
        var h = when (mx) { rf -> (gf - bf) / d + (if (gf < bf) 6f else 0f); gf -> (bf - rf) / d + 2f; else -> (rf - gf) / d + 4f }
        h *= 60f
        return floatArrayOf(h, s, l)
    }

    private fun hue2rgb(p: Float, q: Float, t0: Float): Float {
        var t = t0; if (t < 0f) t += 1f; if (t > 1f) t -= 1f
        return when { t < 1f / 6f -> p + (q - p) * 6f * t; t < 0.5f -> q; t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f; else -> p }
    }

    /** HSL → RGB (renk tamsayısı, alfa yok). */
    fun fromHsl(h0: Float, s: Float, l: Float): Int {
        val h = (((h0 % 360f) + 360f) % 360f) / 360f
        if (s <= 0f) { val v = clampF(l * 255f); return (v shl 16) or (v shl 8) or v }
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        return (clampF(hue2rgb(p, q, h + 1f / 3f) * 255f) shl 16) or (clampF(hue2rgb(p, q, h) * 255f) shl 8) or clampF(hue2rgb(p, q, h - 1f / 3f) * 255f)
    }

    // ---------------------------------------------------------------- bulanıklık ve evrişim

    /** Ayrılabilir kutu bulanıklığı (yarıçap [rad]; dört kanal, kenarlar uzatılır). Tamsayı, deterministik. */
    fun boxBlur(src: FxImage, rad: Int): FxImage {
        if (rad <= 0) return src.copy()
        val w = src.w; val h = src.h
        val tmp = IntArray(w * h); val out = IntArray(w * h)
        val win = rad * 2 + 1
        for (y in 0 until h) {
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -rad..rad) { val c = src.px[y * w + k.coerceIn(0, w - 1)]; sa += a(c); sr += r(c); sg += g(c); sb += b(c) }
            for (x in 0 until w) {
                tmp[y * w + x] = argb(sa / win, sr / win, sg / win, sb / win)
                val o = src.px[y * w + (x - rad).coerceIn(0, w - 1)]; val n = src.px[y * w + (x + rad + 1).coerceIn(0, w - 1)]
                sa += a(n) - a(o); sr += r(n) - r(o); sg += g(n) - g(o); sb += b(n) - b(o)
            }
        }
        for (x in 0 until w) {
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -rad..rad) { val c = tmp[k.coerceIn(0, h - 1) * w + x]; sa += a(c); sr += r(c); sg += g(c); sb += b(c) }
            for (y in 0 until h) {
                out[y * w + x] = argb(sa / win, sr / win, sg / win, sb / win)
                val o = tmp[(y - rad).coerceIn(0, h - 1) * w + x]; val n = tmp[(y + rad + 1).coerceIn(0, h - 1) * w + x]
                sa += a(n) - a(o); sr += r(n) - r(o); sg += g(n) - g(o); sb += b(n) - b(o)
            }
        }
        return FxImage(w, h, out)
    }

    /** Gauss yaklaşığı: üç kutu bulanıklığı (σ ≈ [radius] / 2). */
    fun gauss(src: FxImage, radius: Float): FxImage {
        val r = radius.coerceAtLeast(0f)
        if (r < 0.5f) return src.copy()
        val b = max(1, (r / 2f).roundToInt())
        return boxBlur(boxBlur(boxBlur(src, b), b), b)
    }

    /** 3×3 evrişim çekirdeği ([k] 9 öğe), [div] ve [bias]; alfa korunur. */
    fun conv3(src: FxImage, k: FloatArray, div: Float = 1f, bias: Float = 0f): FxImage {
        val w = src.w; val h = src.h; val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var sr = 0f; var sg = 0f; var sb = 0f; var i = 0
            for (dy in -1..1) for (dx in -1..1) { val c = src[x + dx, y + dy]; val kk = k[i++]; sr += r(c) * kk; sg += g(c) * kk; sb += b(c) * kk }
            out[y * w + x] = argbF(a(src.px[y * w + x]), sr / div + bias, sg / div + bias, sb / div + bias)
        }
        return FxImage(w, h, out)
    }

    /** Parlaklık kanalı (0..255 Float dizisi). */
    fun luma(src: FxImage): FloatArray = FloatArray(src.px.size) { lum(src.px[it]).toFloat() }

    /** Sobel gradyanı (gx, gy) parlaklık üzerinde. */
    fun sobel(src: FxImage): Pair<FloatArray, FloatArray> {
        val w = src.w; val h = src.h; val l = luma(src)
        fun L(x: Int, y: Int) = l[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]
        val gx = FloatArray(w * h); val gy = FloatArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            gx[y * w + x] = (L(x + 1, y - 1) + 2 * L(x + 1, y) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + 2 * L(x - 1, y) + L(x - 1, y + 1))
            gy[y * w + x] = (L(x - 1, y + 1) + 2 * L(x, y + 1) + L(x + 1, y + 1)) - (L(x - 1, y - 1) + 2 * L(x, y - 1) + L(x + 1, y - 1))
        }
        return gx to gy
    }

    /** Kanal başına medyan ([rad] yarıçaplı kare pencere; histogramla). */
    fun median(src: FxImage, rad: Int): FxImage {
        if (rad <= 0) return src.copy()
        val w = src.w; val h = src.h; val out = IntArray(w * h)
        val hr = IntArray(256); val hg = IntArray(256); val hb = IntArray(256)
        val n = (2 * rad + 1) * (2 * rad + 1); val half = n / 2
        for (y in 0 until h) {
            hr.fill(0); hg.fill(0); hb.fill(0)
            for (dy in -rad..rad) for (dx in -rad..rad) { val c = src[dx, y + dy]; hr[r(c)]++; hg[g(c)]++; hb[b(c)]++ }
            for (x in 0 until w) {
                fun med(hh: IntArray): Int { var s = 0; for (v in 0..255) { s += hh[v]; if (s > half) return v }; return 255 }
                out[y * w + x] = argb(a(src.px[y * w + x]), med(hr), med(hg), med(hb))
                for (dy in -rad..rad) {
                    val o = src[x - rad, y + dy]; val nn = src[x + rad + 1, y + dy]
                    hr[r(o)]--; hg[g(o)]--; hb[b(o)]--; hr[r(nn)]++; hg[g(nn)]++; hb[b(nn)]++
                }
            }
        }
        return FxImage(w, h, out)
    }

    /** Alfa ya da parlaklık üzerinde en küçük/en büyük (morfoloji) — kare pencere, ayrılabilir. */
    fun minMax(src: FxImage, rad: Int, takeMax: Boolean): FxImage {
        if (rad <= 0) return src.copy()
        val w = src.w; val h = src.h
        fun pick(p: Int, q: Int): Int = if ((lum(q) > lum(p)) == takeMax && lum(q) != lum(p)) q else p
        val tmp = IntArray(w * h); val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) { var best = src[x, y]; for (k in -rad..rad) best = pick(best, src[x + k, y]); tmp[y * w + x] = best }
        val t = FxImage(w, h, tmp)
        for (y in 0 until h) for (x in 0 until w) { var best = t[x, y]; for (k in -rad..rad) best = pick(best, t[x, y + k]); out[y * w + x] = (best and 0xFFFFFF) or (src.px[y * w + x] and 0xFF000000.toInt()) }
        return FxImage(w, h, out)
    }

    /** Çift doğrusal örnekleme (kenarlar uzatılır). */
    fun sample(src: FxImage, fx: Float, fy: Float): Int {
        val x0 = floor(fx).toInt(); val y0 = floor(fy).toInt()
        val tx = fx - x0; val ty = fy - y0
        val c00 = src[x0, y0]; val c10 = src[x0 + 1, y0]; val c01 = src[x0, y0 + 1]; val c11 = src[x0 + 1, y0 + 1]
        fun ch(s: Int): Float {
            val v00 = ((c00 ushr s) and 0xFF).toFloat(); val v10 = ((c10 ushr s) and 0xFF).toFloat()
            val v01 = ((c01 ushr s) and 0xFF).toFloat(); val v11 = ((c11 ushr s) and 0xFF).toFloat()
            return (v00 * (1 - tx) + v10 * tx) * (1 - ty) + (v01 * (1 - tx) + v11 * tx) * ty
        }
        return argb(ch(24).roundToInt(), ch(16).roundToInt(), ch(8).roundToInt(), ch(0).roundToInt())
    }

    /** Ters eşleme: her hedef pikselin kaynak konumu [f] (x, y → kaynak x, y). */
    inline fun remap(src: FxImage, f: (Float, Float) -> Pair<Float, Float>): FxImage {
        val out = IntArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) { val (sx, sy) = f(x.toFloat(), y.toFloat()); out[y * src.w + x] = sample(src, sx, sy) }
        return FxImage(src.w, src.h, out)
    }

    /** İki resmi [t] oranında karıştırır. */
    fun blend(a0: FxImage, b0: FxImage, t: Float): FxImage {
        val out = IntArray(a0.px.size)
        for (i in out.indices) {
            val p = a0.px[i]; val q = b0.px[i]
            out[i] = argbF(a(p), mix(r(p).toFloat(), r(q).toFloat(), t), mix(g(p).toFloat(), g(q).toFloat(), t), mix(b(p).toFloat(), b(q).toFloat(), t))
        }
        return FxImage(a0.w, a0.h, out)
    }

    /** Karışım modları (0..1 değerlerinde): ekran, çarpma, yumuşak ve sert ışık, bindirme. */
    fun screen(a: Float, b: Float) = 1f - (1f - a) * (1f - b)
    fun overlay(a: Float, b: Float) = if (a < 0.5f) 2f * a * b else 1f - 2f * (1f - a) * (1f - b)
    fun softLight(a: Float, b: Float) = if (b < 0.5f) a - (1f - 2f * b) * a * (1f - a) else a + (2f * b - 1f) * ((if (a < 0.25f) ((16f * a - 12f) * a + 4f) * a else sqrt(a)) - a)
    fun hardLight(a: Float, b: Float) = overlay(b, a)

    /** Değer gürültüsü (ızgara rastgele değerleri arası yumuşak geçiş, 0..1). */
    fun valueNoise(x: Float, y: Float, seed: Int): Float {
        val xi = floor(x).toInt(); val yi = floor(y).toInt(); val tx = x - xi; val ty = y - yi
        fun hsh(i: Int, j: Int): Float { var v = i * 374761393 + j * 668265263 + seed * 144269; v = (v xor (v ushr 13)) * 1274126177; v = v xor (v ushr 16); return (v and 0xFFFF) / 65535f }
        val sx = tx * tx * (3 - 2 * tx); val sy = ty * ty * (3 - 2 * ty)
        return mix(mix(hsh(xi, yi), hsh(xi + 1, yi), sx), mix(hsh(xi, yi + 1), hsh(xi + 1, yi + 1), sx), sy)
    }

    /** Birkaç oktav değer gürültüsü (0..1). */
    fun fbm(x: Float, y: Float, seed: Int, oct: Int = 4): Float {
        var s = 0f; var amp = 0.5f; var f = 1f; var n = 0f
        repeat(oct) { s += amp * valueNoise(x * f, y * f, seed + it); n += amp; amp *= 0.5f; f *= 2f }
        return s / n
    }

    /** Medyan kesim ile en çok [n] renklik palet. */
    fun palette(src: FxImage, n: Int): IntArray {
        val step = max(1, src.px.size / 20000)
        val cols = ArrayList<Int>()
        var i = 0
        while (i < src.px.size) { if (a(src.px[i]) > 0) cols += src.px[i] and 0xFFFFFF; i += step }
        if (cols.isEmpty()) return intArrayOf(0)
        var boxes: MutableList<MutableList<Int>> = mutableListOf(cols)
        while (boxes.size < n) {
            val (idx, ch) = boxes.withIndex().map { (k, bx) ->
                val rs = bx.maxOf { r(it) } - bx.minOf { r(it) }; val gs = bx.maxOf { g(it) } - bx.minOf { g(it) }; val bs = bx.maxOf { b(it) } - bx.minOf { b(it) }
                Triple(k, if (rs >= gs && rs >= bs) 16 else if (gs >= bs) 8 else 0, max(rs, max(gs, bs)))
            }.filter { boxes[it.first].size > 1 }.maxByOrNull { it.third }?.let { it.first to it.second } ?: break
            val box = boxes[idx].sortedBy { (it shr ch) and 0xFF }
            boxes.removeAt(idx)
            boxes.add(box.subList(0, box.size / 2).toMutableList()); boxes.add(box.subList(box.size / 2, box.size).toMutableList())
            boxes = boxes.filter { it.isNotEmpty() }.toMutableList()
        }
        return boxes.map { bx -> val s = bx.size; (bx.sumOf { r(it) } / s shl 16) or (bx.sumOf { g(it) } / s shl 8) or (bx.sumOf { b(it) } / s) }.toIntArray()
    }

    fun nearest(pal: IntArray, r: Int, g: Int, b: Int): Int {
        var best = pal[0]; var bd = Int.MAX_VALUE
        for (c in pal) { val dr = r - Fx.r(c); val dg = g - Fx.g(c); val db = b - Fx.b(c); val d = dr * dr + dg * dg + db * db; if (d < bd) { bd = d; best = c } }
        return best
    }

    /** Parlaklık eşiğiyle ikili maske (true: koyu/dolu). Saydam pikseller boş sayılır. */
    fun mask(src: FxImage, threshold: Int): BooleanArray = BooleanArray(src.px.size) { a(src.px[it]) > 127 && lum(src.px[it]) < threshold }

    fun fromMask(src: FxImage, m: BooleanArray, on: Int = 0xFF000000.toInt(), off: Int = -1): FxImage = FxImage(src.w, src.h, IntArray(m.size) { if (m[it]) on else off })

    fun dist(x: Float, y: Float) = sqrt(x * x + y * y)
    fun absf(v: Float) = abs(v)
}
