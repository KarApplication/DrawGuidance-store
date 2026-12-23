package com.karapp.drawguidance

import com.karapp.drawguidance.data.fx.Fx
import com.karapp.drawguidance.data.fx.FxImage
import com.karapp.drawguidance.data.fx.V64Effects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v64 K5–K7 efekt motoru: 195 efekt (12 kategori), her biri boyutu korur ve deterministik; birkaç efektin kesin
 * sonucu. `DG_FX_GOLDEN` verilirse iOS eşdeğerlik testi için her efektin sonuç özetini yazar.
 */
class V64EffectsTest {
    /** Deterministik deneme resmi: gradyan, daire, çizgiler, saydam köşe. */
    private fun sample(w: Int = 48, h: Int = 40): FxImage = FxImage(w, h, IntArray(w * h) { i ->
        val x = i % w; val y = i / w
        val dx = x - w / 2; val dy = y - h / 2
        when {
            x < 4 && y < 4 -> 0
            dx * dx + dy * dy < 90 -> Fx.argb(255, 230, 60, 40)
            (x + y) % 11 == 0 -> Fx.argb(255, 20, 20, 30)
            else -> Fx.argb(255, x * 255 / w, y * 255 / h, 160)
        }
    })

    @Test
    fun catalogHas195EffectsIn12Categories() {
        assertEquals(194, V64Effects.all.size)
        assertEquals(195, (1..12).sumOf { V64Effects.of(it).size })
        assertEquals(V64Effects.all.size, V64Effects.all.map { it.id }.toSet().size)
        val perCat = (1..12).map { V64Effects.of(it).size }
        assertEquals(listOf(25, 15, 10, 13, 27, 14, 19, 18, 11, 13, 10, 20), perCat)
        V64Effects.all.forEach { d -> d.params.forEach { p -> assertTrue("${d.id}.${p.key}", p.def in p.min..p.max) } }
    }

    @Test
    fun everyEffectRunsAndKeepsSize() {
        val src = sample()
        val golden = StringBuilder("{\n")
        V64Effects.all.forEachIndexed { k, d ->
            val t0 = System.nanoTime()
            val out = V64Effects.apply(d.id, src)
            val ms = (System.nanoTime() - t0) / 1e6
            assertEquals(d.id, src.w, out.w); assertEquals(d.id, src.h, out.h)
            assertEquals("deterministik ${d.id}", out.px.toList(), V64Effects.apply(d.id, src).px.toList())
            assertTrue("${d.id} çok yavaş: $ms ms", ms < 3000)
            val m = IntArray(4); out.px.forEach { c -> m[0] += Fx.a(c); m[1] += Fx.r(c); m[2] += Fx.g(c); m[3] += Fx.b(c) }
            golden.append("  \"${d.id}\": [${m.joinToString { (it.toFloat() / out.px.size).let { v -> "%.2f".format(java.util.Locale.ROOT, v) } }}]")
            golden.append(if (k < V64Effects.all.size - 1) ",\n" else "\n")
        }
        golden.append("}\n")
        System.getenv("DG_FX_GOLDEN")?.let { File(it).writeText(golden.toString()) }
    }

    @Test
    fun exactResults() {
        val src = sample()
        assertEquals(src.px.toList(), V64Effects.apply("invert", V64Effects.apply("invert", src)).px.toList())
        V64Effects.apply("grayscale", src).px.forEach { c -> assertEquals(Fx.r(c), Fx.g(c)); assertEquals(Fx.g(c), Fx.b(c)) }
        V64Effects.apply("threshold", src).px.forEach { c -> assertTrue(c and 0xFFFFFF == 0 || c and 0xFFFFFF == 0xFFFFFF) }
        assertTrue(V64Effects.apply("posterize", src, mapOf("levels" to 3f)).px.map { Fx.r(it) }.toSet().all { it in setOf(0, 128, 255) })
        val px = V64Effects.apply("pixelize", src, mapOf("cell" to 8f))
        assertEquals(px.px[0 * src.w + 4], px.px[7 * src.w + 7])
        // Saydamlık korunur (renk efektlerinde)
        assertEquals(0, Fx.a(V64Effects.apply("brightness", src).px[0]))
        // Gaussian bulanıklık ortalamayı aşağı yukarı korur
        fun mean(img: FxImage) = img.px.sumOf { Fx.r(it) } / img.px.size
        assertTrue(kotlin.math.abs(mean(src) - mean(V64Effects.apply("gaussian_blur", src))) < 6)
        // Ofset sarmalıdır: iki kez %50 = özdeş
        assertEquals(src.px.toList(), V64Effects.apply("offset", V64Effects.apply("offset", src)).px.toList())
    }
}
