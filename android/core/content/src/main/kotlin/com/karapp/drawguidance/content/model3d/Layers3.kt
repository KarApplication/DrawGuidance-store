package com.karapp.drawguidance.content.model3d

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * v59 C4 3B katmanlarının grupları, kırpma ve katman maskeleri ile 2B'deki bütün karışım modları. Swift `Layers3` ile
 * aynı sonuç.
 *
 * Çizim sırası: önce bağımsız katmanlar (maske katmanları renk yazmadan yalnız kapsama bitini yazar; kırpma tabanı olan
 * katman kendi bitini yazar), sonra kırpılan ya da maskelenen katmanlar (yalnız tabanın bitinin olduğu, maskenin bitinin
 * olmadığı piksellere). GPU çizicileri yalnız sabit karışımla yapılabilenleri çizer; [needsSoftware] doğruysa çizim
 * yazılım çiziciyle yapılır.
 */
object Layers3 {
    /** Bir katmanın çizimdeki rolü: yazdığı kapsama biti, gerektirdiği bit, yasakladığı bitler, renk yazmaz mı. */
    data class Role(val track: Int = 0, val need: Int = 0, val forbid: Int = 0, val colorOff: Boolean = false) {
        /** Taban ya da maske çizildikten sonra çizilmeli mi. */
        val dependent: Boolean get() = need != 0 || forbid != 0
    }

    private val NONE = Role()

    /** Katman kimliğinden role (kimliksiz öğe ilk katmandadır). */
    class Plan(private val model: Model3D, private val roles: Map<String, Role>) {
        val active: Boolean get() = roles.isNotEmpty()
        fun of(layer: String?): Role = roles[layer ?: model.layers.firstOrNull()?.id] ?: NONE
    }

    /** Kırpma tabanı, maske ya da maske katmanı var mı (yoksa plan boş; v58 ile aynı çizim). */
    fun plan(model: Model3D): Plan {
        val L = model.layers
        if (L.none { it.clip || it.mask != null || it.isMask }) return Plan(model, emptyMap())
        val bits = HashMap<String, Int>()
        fun bitOf(id: String): Int = bits.getOrPut(id) { if (bits.size >= 30) 0 else 1 shl bits.size }
        val roles = HashMap<String, Role>()
        val content = L.filter { !it.isGroup }
        for ((i, l) in content.withIndex()) {
            var need = 0; var forbid = 0
            if (l.clip && !l.isMask) {
                // Taban: altındaki ilk kırpılmamış, maske olmayan katman
                val base = content.subList(0, i).lastOrNull { !it.clip && !it.isMask }
                if (base != null) need = bitOf(base.id)
            }
            // Katmanın ve üst gruplarının maskeleri
            for (c in model.layerChain(l.id)) {
                val mk = c.mask ?: continue
                if (L.any { it.id == mk && it.isMask }) forbid = forbid or bitOf(mk)
            }
            if (need != 0 || forbid != 0) roles[l.id] = Role(need = need, forbid = forbid)
        }
        for (l in content) {
            val b = bits[l.id] ?: if (l.isMask) 0 else continue
            val r = roles[l.id] ?: NONE
            roles[l.id] = r.copy(track = b, colorOff = l.isMask)
        }
        // Maske katmanı başka katmanı maskelemiyorsa da görünmez
        for (l in content) if (l.isMask && l.id !in roles) roles[l.id] = Role(colorOff = true)
        return Plan(model, roles)
    }

    /** Çizimin GPU yerine yazılım çiziciyle yapılması gerekir mi (gelişmiş karışım, kırpma, maske). */
    fun needsSoftware(model: Model3D): Boolean =
        model.layers.any { l -> !l.isGroup && (l.clip || l.mask != null || l.isMask) } ||
            model.layers.any { l -> !l.isGroup && !Layer3.gpuBlend(model.blendOf(l.id)) } ||
            // v59 C5 boya katmanları ve malzeme dokuları (pürüzlülük, metalik, normal, ortam kapanması) yalnız yazılımda
            model.parts.any { p -> p.visible && (p.paintLayers.isNotEmpty() || p.material.hasMaps || p.faceMaterials.values.any { it.hasMaps }) }

    /**
     * v59 C4 karışım: kaynak [s] ile alt [d] (0..1, RGB) → karışmış renk (W3C Compositing formülleri; 2B tuvaldekiyle
     * aynı modlar). [out] üç bileşen alır.
     */
    fun blend(mode: Int, sr: Float, sg: Float, sb: Float, dr: Float, dg: Float, db: Float, out: FloatArray) {
        when (mode) {
            Layer3.BLEND_HUE, Layer3.BLEND_SATURATION, Layer3.BLEND_COLOR, Layer3.BLEND_LUMINOSITY -> {
                when (mode) {
                    Layer3.BLEND_HUE -> { setSat(sr, sg, sb, sat(dr, dg, db), out); setLum(out[0], out[1], out[2], lum(dr, dg, db), out) }
                    Layer3.BLEND_SATURATION -> { setSat(dr, dg, db, sat(sr, sg, sb), out); setLum(out[0], out[1], out[2], lum(dr, dg, db), out) }
                    Layer3.BLEND_COLOR -> setLum(sr, sg, sb, lum(dr, dg, db), out)
                    else -> setLum(dr, dg, db, lum(sr, sg, sb), out)
                }
            }
            else -> { out[0] = ch(mode, sr, dr); out[1] = ch(mode, sg, dg); out[2] = ch(mode, sb, db) }
        }
    }

    /** Ayrılabilir modların tek kanal formülü. */
    fun ch(mode: Int, s: Float, d: Float): Float = when (mode) {
        Layer3.BLEND_MULTIPLY -> s * d
        Layer3.BLEND_SCREEN -> s + d - s * d
        Layer3.BLEND_ADD -> min(1f, s + d)
        Layer3.BLEND_OVERLAY -> hard(d, s)
        Layer3.BLEND_DARKEN -> min(s, d)
        Layer3.BLEND_LIGHTEN -> max(s, d)
        Layer3.BLEND_COLOR_DODGE -> if (d <= 0f) 0f else if (s >= 1f) 1f else min(1f, d / (1f - s))
        Layer3.BLEND_COLOR_BURN -> if (d >= 1f) 1f else if (s <= 0f) 0f else 1f - min(1f, (1f - d) / s)
        Layer3.BLEND_HARD_LIGHT -> hard(s, d)
        Layer3.BLEND_SOFT_LIGHT -> if (s <= 0.5f) d - (1f - 2f * s) * d * (1f - d) else {
            val dd = if (d <= 0.25f) ((16f * d - 12f) * d + 4f) * d else sqrt(d)
            d + (2f * s - 1f) * (dd - d)
        }
        Layer3.BLEND_DIFFERENCE -> abs(s - d)
        Layer3.BLEND_EXCLUSION -> s + d - 2f * s * d
        else -> s
    }

    private fun hard(s: Float, d: Float): Float = if (s <= 0.5f) d * 2f * s else { val t = 2f * s - 1f; d + t - d * t }

    fun lum(r: Float, g: Float, b: Float): Float = 0.3f * r + 0.59f * g + 0.11f * b
    fun sat(r: Float, g: Float, b: Float): Float = max(r, max(g, b)) - min(r, min(g, b))

    fun setLum(r: Float, g: Float, b: Float, l: Float, out: FloatArray) {
        val d = l - lum(r, g, b)
        var cr = r + d; var cg = g + d; var cb = b + d
        val ll = lum(cr, cg, cb)
        val n = min(cr, min(cg, cb)); val x = max(cr, max(cg, cb))
        if (n < 0f) { val k = ll / (ll - n).coerceAtLeast(1e-6f); cr = ll + (cr - ll) * k; cg = ll + (cg - ll) * k; cb = ll + (cb - ll) * k }
        if (x > 1f) { val k = (1f - ll) / (x - ll).coerceAtLeast(1e-6f); cr = ll + (cr - ll) * k; cg = ll + (cg - ll) * k; cb = ll + (cb - ll) * k }
        out[0] = cr.coerceIn(0f, 1f); out[1] = cg.coerceIn(0f, 1f); out[2] = cb.coerceIn(0f, 1f)
    }

    fun setSat(r: Float, g: Float, b: Float, s: Float, out: FloatArray) {
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
        val range = mx - mn
        fun f(c: Float): Float = if (range <= 1e-6f) 0f else if (c == mx) s else if (c == mn) 0f else (c - mn) * s / range
        // Eşit bileşenlerde ilk en büyük/en küçük kuralı: ortadaki değer orana göre
        out[0] = f(r); out[1] = f(g); out[2] = f(b)
    }

    /**
     * v59 C4 karışım modlu katmanın gölgesi: ışık gibi davranan modlar (Ekran, Ekle, Açılt, Renk Soldur) gölge düşürmez,
     * Çarp ve Normal tam, ötekiler yarım; katman örtücülüğüyle çarpılır.
     */
    fun shadowFactor(mode: Int, opacity: Float): Float {
        val k = when (mode) {
            Layer3.BLEND_NORMAL, Layer3.BLEND_MULTIPLY, Layer3.BLEND_DARKEN, Layer3.BLEND_COLOR_BURN -> 1f
            Layer3.BLEND_SCREEN, Layer3.BLEND_ADD, Layer3.BLEND_LIGHTEN, Layer3.BLEND_COLOR_DODGE -> 0f
            else -> 0.5f
        }
        return k * opacity.coerceIn(0f, 1f)
    }
}
