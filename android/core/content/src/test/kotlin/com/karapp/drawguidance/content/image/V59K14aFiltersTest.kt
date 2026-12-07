package com.karapp.drawguidance.content.image

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 K14a filtreler (hareket/perspektif bulanıklığı, ışıma, glitch, renk sapması) ve gradyan harita. */
class V59K14aFiltersTest {
    private val w = 40
    private val h = 30

    /** Ortada dikey beyaz çizgi, gerisi siyah. */
    private fun line(): IntArray = IntArray(w * h) { i -> if (i % w == w / 2) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
    private fun r(c: Int) = c shr 16 and 0xFF
    private fun g(c: Int) = c shr 8 and 0xFF
    private fun b(c: Int) = c and 0xFF

    @Test
    fun identityReturnsCopy() {
        val src = line()
        val out = ImageFilters.apply(src, w, h, FilterSpec())
        assertArrayEquals(src, out)
        assertTrue(out !== src)
        assertArrayEquals(src, ImageFilters.apply(src, w, h, FilterSpec(FilterKind.BLOOM, amount = 0f)))
    }

    @Test
    fun motionBlurSpreadsAlongAngleOnly() {
        val src = line()
        // Yatay (0°): çizgi yanlara yayılır
        val hz = ImageFilters.motionBlur(src, w, h, 3, 0f)
        assertTrue(r(hz[10 * w + w / 2 + 2]) > 0)
        assertTrue(r(hz[10 * w + w / 2]) < 255)
        // Dikey (90°): dikey çizgi değişmez
        val vt = ImageFilters.motionBlur(src, w, h, 3, 90f)
        assertArrayEquals(src, vt)
    }

    @Test
    fun perspectiveBlurKeepsCenterSharp() {
        val src = IntArray(w * h) { i -> if ((i % w + i / w) % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        val out = ImageFilters.perspectiveBlur(src, w, h, 1f, 0.5f, 0.5f)
        val cx = ((w - 1) * 0.5f).toInt(); val cy = ((h - 1) * 0.5f).toInt()
        // Merkez yakını değişmez, kenar karışır (gri)
        assertEquals(src[cy * w + cx], out[cy * w + cx])
        val edge = out[0]
        assertTrue(r(edge) in 1..254)
    }

    @Test
    fun bloomBrightensNearBrightAndKeepsAlpha() {
        val src = IntArray(w * h) { i -> if (i % w in 18..21 && i / w in 13..16) 0xFFFFFFFF.toInt() else 0x80202020.toInt() }
        val out = ImageFilters.bloom(src, w, h, 1f)
        val near = 15 * w + 24
        assertTrue(r(out[near]) > r(src[near]))
        assertEquals(src[near] ushr 24, out[near] ushr 24)
        // Uzaktaki karanlık piksel değişmez
        assertEquals(src[0], out[0])
    }

    @Test
    fun glitchIsDeterministicPerSeed() {
        val src = IntArray(w * h) { i -> (0xFF shl 24) or ((i % w) * 6 shl 16) or ((i / w) * 8 shl 8) or 0x40 }
        val a = ImageFilters.glitch(src, w, h, 0.8f, 7)
        val b = ImageFilters.glitch(src, w, h, 0.8f, 7)
        val c = ImageFilters.glitch(src, w, h, 0.8f, 8)
        assertArrayEquals(a, b)
        assertNotEquals(a.toList(), c.toList())
        assertNotEquals(src.toList(), a.toList())
        // Yeşil ve mavi kanallar kaydırılmış özgün piksellerden gelir; saydamlık hep 255
        assertTrue(a.all { it ushr 24 == 0xFF })
    }

    @Test
    fun lcgMatchesKnownSequence() {
        val l = ImageFilters.Lcg(1)
        // (1103515245 * 1 + 12345) & 0x7fffffff
        assertEquals(1103527590, l.next())
        assertEquals(377401575, l.next())
    }

    @Test
    fun chromaticSplitsRedAndBlueAwayFromCenter() {
        // Çizgi merkezden uzakta (sağda): kayma birkaç pikseli bulur
        val src = IntArray(w * h) { i -> if (i % w == w - 5) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        val out = ImageFilters.chromatic(src, w, h, 1f, 0f, 0.5f)
        // Merkez solda: kırmızı içe (sola), mavi dışa (sağa) örneklenir → çizgide kanallar ayrışır
        var split = false
        for (x in 0 until w) {
            val c = out[15 * w + x]
            if (r(c) != b(c)) split = true
            assertEquals(g(src[15 * w + x]), g(c))
        }
        assertTrue(split)
    }

    @Test
    fun gradientMapUsesStopsAndStrength() {
        val map = ImageFilters.preset("noir")!!
        assertEquals(0xFF000000.toInt(), ImageFilters.mapColor(map, 0f))
        assertEquals(0xFFFFFFFF.toInt(), ImageFilters.mapColor(map, 1f))
        val mid = ImageFilters.mapColor(map, 0.5f)
        assertTrue(r(mid) in 126..129)
        val fire = ImageFilters.preset("fire")!!
        val px = intArrayOf(0x00000000, 0xFFFFFFFF.toInt(), 0x80808080.toInt())
        val out = ImageFilters.gradientMap(px, fire)
        assertEquals(0, out[0] ushr 24)
        assertEquals(0xFFFFFF8D.toInt(), out[1])
        assertEquals(0x80, out[2] ushr 24)
        // Güç 0: değişmez; 0,5: yarı yolda
        assertArrayEquals(px, ImageFilters.gradientMap(px, fire.withStrength(0f)))
        val half = ImageFilters.gradientMap(intArrayOf(0xFFFFFFFF.toInt()), fire.withStrength(0.5f))[0]
        assertEquals(0xC6, b(half))
    }

    @Test
    fun presetsAreSortedAndUnique() {
        assertEquals(8, ImageFilters.PRESETS.size)
        assertEquals(ImageFilters.PRESETS.size, ImageFilters.PRESETS.map { it.id }.toSet().size)
        ImageFilters.PRESETS.forEach { p ->
            assertEquals(0f, p.stops.first().first)
            assertEquals(1f, p.stops.last().first)
            assertEquals(p.stops.map { it.first }.sorted(), p.stops.map { it.first })
        }
    }

    @Test
    fun applyAllAndPhotoEditUseSameOrder() {
        val src = line()
        val filter = FilterSpec(FilterKind.MOTION_BLUR, 0.6f, 0f)
        val gm = ImageFilters.preset("ocean")
        val all = ImageFilters.applyAll(src, w, h, ImageLook.NONE, ImageAdjust(contrast = 0.2f), filter, gm)
        val manual = ImageFilters.gradientMap(ImageFilters.apply(ImageEffects.apply(src, w, h, ImageLook.NONE, ImageAdjust(contrast = 0.2f)), w, h, filter), gm!!)
        assertArrayEquals(manual, all)
        val (photo, pw, ph) = PhotoOps.render(src, w, h, PhotoEdit(adjust = ImageAdjust(contrast = 0.2f), filter = filter, gradient = gm))
        assertEquals(w, pw); assertEquals(h, ph)
        assertArrayEquals(all, photo)
        assertTrue(PhotoEdit(filter = FilterSpec(FilterKind.GLITCH)).isIdentity.not())
    }
}
