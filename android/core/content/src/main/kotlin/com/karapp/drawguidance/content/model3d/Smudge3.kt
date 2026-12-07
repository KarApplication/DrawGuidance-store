package com.karapp.drawguidance.content.model3d

/**
 * v59 C1.12 leke (smudge): 2B leke fırçasıyla aynı mantık. Fırça bir renk taşır; dokunduğu yerde taşıdığı rengi bırakır
 * ve oradaki rengi alır. 3B çizgilerde nokta renklerine, modele boyamada dokuya uygulanır (Swift `Smudge3` ile aynı).
 */
object Smudge3 {
    /** Taşınan rengin dokunulan renkle tazelenme payı (güç 1'de en az). */
    private fun pickup(strength: Float) = 0.15f + 0.6f * (1f - strength.coerceIn(0f, 1f))

    /**
     * Çizgiye leke: [weights] nokta başına etki (0..1, fırça merkezine yakınlık). Noktaların rengi taşınan renge doğru
     * karışır, taşınan renk de noktaların rengini alır. Değişen çizgi (renk dizisiyle) ve yeni taşınan renk.
     */
    fun stroke(s: Stroke3, weights: FloatArray, carried: Int, strength: Float): Pair<Stroke3, Int> {
        var c = carried
        val colors = IntArray(s.count) { s.colorAt(it) }
        var changed = false
        for (i in 0 until s.count) {
            val w = weights.getOrNull(i) ?: 0f
            if (w <= 0f) continue
            val before = colors[i]
            colors[i] = Dynamics3.mix(before, c, strength.coerceIn(0f, 1f) * w)
            c = Dynamics3.mix(c, before, pickup(strength) * w)
            if (colors[i] != before) changed = true
        }
        return (if (changed) s.copy(colors = colors) else s) to c
    }

    /** Dokuda ([u], [v] 0..1) [radius] piksel içindeki ortalama renk (sararak). */
    fun average(t: Texture, u: Float, v: Float, radius: Float): Int {
        val cx = (u - kotlin.math.floor(u)) * t.w; val cy = (v - kotlin.math.floor(v)) * t.h
        val r = radius.coerceAtLeast(0.7f)
        var sr = 0L; var sg = 0L; var sb = 0L; var n = 0L
        for (y in kotlin.math.floor(cy - r).toInt()..kotlin.math.ceil(cy + r).toInt()) for (x in kotlin.math.floor(cx - r).toInt()..kotlin.math.ceil(cx + r).toInt()) {
            val dx = x + 0.5f - cx; val dy = y + 0.5f - cy
            if (dx * dx + dy * dy > r * r) continue
            val p = t.px[Math.floorMod(y, t.h) * t.w + Math.floorMod(x, t.w)]
            sr += p shr 16 and 0xFF; sg += p shr 8 and 0xFF; sb += p and 0xFF; n++
        }
        if (n == 0L) return t.px[0]
        return (0xFF shl 24) or ((sr / n).toInt() shl 16) or ((sg / n).toInt() shl 8) or (sb / n).toInt()
    }

    /**
     * Modelin dokusuna leke: damgalar sırayla; ilk damgada taşınan renk oradaki ortalama renk, her damgada taşınan renk
     * bırakılır ve oranın rengi alınır. Son taşınan renk.
     */
    fun texture(t: Texture, dabs: List<Triple<Float, Float, Float>>, strength: Float, hardness: Float = 0.6f, carried: Int? = null): Int {
        if (dabs.isEmpty()) return carried ?: 0
        var c = carried ?: average(t, dabs[0].first, dabs[0].second, dabs[0].third)
        for ((u, v, r) in dabs) {
            val here = average(t, u, v, r)
            UvPaint.stamp(t, u, v, r, c, strength.coerceIn(0f, 1f), hardness)
            c = Dynamics3.mix(c, here, pickup(strength))
        }
        return c
    }
}
