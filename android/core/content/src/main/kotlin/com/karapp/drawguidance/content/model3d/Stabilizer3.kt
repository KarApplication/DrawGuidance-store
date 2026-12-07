package com.karapp.drawguidance.content.model3d

import kotlin.math.sqrt

/**
 * v58 B1.3 fırça sabitleme (ekran koordinatında, 3B'ye izdüşümden önce; Swift `Stabilizer3` ile aynı hesap):
 *
 * - **StreamLine** (0..1): üstel izleme; güç arttıkça çizgi kalemin biraz gerisinden gelir, titreme kaybolur.
 * - **Stabilization** (0..1): son `1 + 20 × güç` noktanın ortalaması.
 * - **Motion filtering** (0..1) ve **ifade** (0..1): önceki 8 noktanın en iyi doğrusundan (asal eksen) uzak sapma
 *   kırpılır; kırpılanın ifade kadarı geri eklenir.
 *
 * Bütün güçler 0'ken çıktı girdiyle aynıdır. Kalem kalkınca [finish] kuyruğu kalemin son noktasına yetiştirir.
 */
class Stabilizer3(
    val streamline: Float = 0f,
    val stabilization: Float = 0f,
    val motion: Float = 0f,
    val expression: Float = 0f,
) {
    private var sx = 0f
    private var sy = 0f
    private var started = false
    private val wx = FloatArray(WINDOW)
    private val wy = FloatArray(WINDOW)
    private var count = 0
    private var lastX = 0f
    private var lastY = 0f

    val passthrough: Boolean get() = streamline <= 0f && stabilization <= 0f && motion <= 0f

    /** Yeni kalem noktası → sabitlenmiş nokta. */
    fun push(x: Float, y: Float): FloatArray {
        if (!started) { sx = x; sy = y; started = true } else {
            val k = 1f - 0.92f * streamline.coerceIn(0f, 1f)
            sx += (x - sx) * k; sy += (y - sy) * k
        }
        wx[count % WINDOW] = sx; wy[count % WINDOW] = sy; count++
        val n = minOf(count, 1 + (stabilization.coerceIn(0f, 1f) * 20f).toInt())
        var px = 0f; var py = 0f
        for (j in 0 until n) { val k = (count - 1 - j) % WINDOW; px += wx[k]; py += wy[k] }
        px /= n; py /= n
        if (motion > 0f && count >= 3) {
            // Önceki (en çok 8) noktanın en iyi doğrusu (asal eksen; trigonometri yok: iki platformda aynı sonuç)
            val m = minOf(count - 1, 8)
            var mx = 0f; var my = 0f
            for (j in 1..m) { val k = (count - 1 - j) % WINDOW; mx += wx[k]; my += wy[k] }
            mx /= m; my /= m
            var sxx = 0f; var sxy = 0f; var syy = 0f
            for (j in 1..m) {
                val k = (count - 1 - j) % WINDOW
                val dx = wx[k] - mx; val dy = wy[k] - my
                sxx += dx * dx; sxy += dx * dy; syy += dy * dy
            }
            val half = (sxx - syy) / 2f
            val lambda = (sxx + syy) / 2f + sqrt(half * half + sxy * sxy)
            var ux = sxy; var uy = lambda - sxx
            if (ux * ux + uy * uy < (lambda - syy) * (lambda - syy) + sxy * sxy) { ux = lambda - syy; uy = sxy }
            val len = sqrt(ux * ux + uy * uy)
            if (len > 1e-6f) {
                ux /= len; uy /= len
                val t = (px - mx) * ux + (py - my) * uy
                val cx = mx + ux * t; val cy = my + uy * t
                val ox = px - cx; val oy = py - cy
                val off = sqrt(ox * ox + oy * oy)
                val limit = (1f - motion.coerceIn(0f, 1f)) * MOTION_PX
                val keep = if (off > limit && off > 0f) limit / off else 1f
                val e = expression.coerceIn(0f, 1f)
                px = cx + ox * keep + ox * (1f - keep) * e
                py = cy + oy * keep + oy * (1f - keep) * e
            }
        }
        lastX = px; lastY = py
        return floatArrayOf(px, py)
    }

    /** Kalem kalkınca: son çıktıdan kalemin son noktasına (en çok 4 px adımla, en çok 32 adım) ara noktalar. */
    fun finish(x: Float, y: Float): List<FloatArray> {
        if (!started || passthrough) return emptyList()
        val dx = x - lastX; val dy = y - lastY
        val d = sqrt(dx * dx + dy * dy)
        if (d < 0.5f) return emptyList()
        val steps = minOf(32, maxOf(1, (d / 4f).toInt()))
        return List(steps) { i -> val t = (i + 1f) / steps; floatArrayOf(lastX + dx * t, lastY + dy * t) }
    }

    /** Bütün noktaları sırayla sabitler ve sona kalemin son noktasına yetişen kuyruğu ekler. */
    fun run(xy: FloatArray): FloatArray {
        if (passthrough || xy.size < 4) return xy
        val out = ArrayList<Float>(xy.size + 16)
        for (i in 0 until xy.size / 2) { val p = push(xy[2 * i], xy[2 * i + 1]); out += p[0]; out += p[1] }
        finish(xy[xy.size - 2], xy[xy.size - 1]).forEach { out += it[0]; out += it[1] }
        return out.toFloatArray()
    }

    companion object {
        const val WINDOW = 64
        /** Hareket süzgecinin en büyük sapması (güç 0'da; px). */
        const val MOTION_PX = 24f
    }
}

/**
 * v58 iki platformda aynı diziyi veren küçük rastgele sayı üreteci (xorshift32). Tohum çizgi kimliğinden ([seedOf]);
 * renk ve saçılma dinamikleri aynı çizimde her açılışta ve Android/iOS'ta aynı görünür.
 */
class Rng3(seed: Int) {
    private var x: Int = if (seed == 0) 0x9E3779B9.toInt() else seed

    fun nextInt(): Int {
        var v = x
        v = v xor (v shl 13)
        v = v xor (v ushr 17)
        v = v xor (v shl 5)
        x = v
        return v
    }

    /** 0..1 (1 hariç). */
    fun nextFloat(): Float = (nextInt() ushr 8) / 16777216f

    /** -1..1. */
    fun nextSigned(): Float = nextFloat() * 2f - 1f

    companion object {
        /** Kimlikten tohum (FNV-1a 32, UTF-8 baytları). */
        fun seedOf(id: String): Int {
            var h = 0x811C9DC5.toInt()
            for (b in id.toByteArray(Charsets.UTF_8)) { h = h xor (b.toInt() and 0xFF); h *= 0x01000193 }
            return h
        }
    }
}
