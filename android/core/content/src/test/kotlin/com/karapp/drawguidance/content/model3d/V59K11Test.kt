package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 K11: çift fırça (C1.9), fırça kütüphanesi ön ayarları (C1.11), leke (C1.12). */
class V59K11Test {
    @Test
    fun dualBrushTakesGrainAndStampFromTheSecondBrush() {
        val pen = BrushStyle3.preset(BrushStyle3.PEN)
        val dual = pen.copy(dual = BrushStyle3.CHARCOAL)
        assertEquals("p=pen;du=charcoal", dual.encode())
        assertEquals(dual, BrushStyle3.decode("p=pen;du=charcoal"))
        assertNull(BrushStyle3.decode("p=pen;du=bilinmeyen")!!.dual)
        val look = StrokeLook3.of(dual)
        assertEquals(Grain3.CHARCOAL, look.grain); assertEquals(Grain3.PLANE, look.grainMode)
        assertEquals(1f, look.hardness) // uç kalemin
        // İkinci fırça damgalıysa ve bu fırçada damga yoksa damga da ikinciden
        val leaves = StrokeLook3.of(pen.copy(dual = BrushStyle3.LEAVES))
        assertEquals(Stamp3.LEAF, leaves.stampKind)
        // Bu fırçanın kendi damgası korunur
        assertEquals(Stamp3.STAR, StrokeLook3.of(pen.copy(stamp = Stamp3.STAR, dual = BrushStyle3.LEAVES)).stampKind)
    }

    @Test
    fun libraryPresets() {
        val ids = listOf(BrushStyle3.PASTEL, BrushStyle3.FELT, BrushStyle3.OIL, BrushStyle3.BALLPOINT, BrushStyle3.CHROME, BrushStyle3.LEAVES, BrushStyle3.STARS)
        assertEquals(17, BrushStyle3.PRESETS.size)
        assertEquals(BrushStyle3.PRESETS.size, BrushStyle3.PRESETS.map { it.preset }.toSet().size)
        for (id in ids) {
            val p = BrushStyle3.preset(id)
            assertEquals(id, p.preset)
            assertEquals("p=$id", p.encode())
        }
        assertEquals(Material3.METAL, BrushStyle3.preset(BrushStyle3.CHROME).material)
        assertEquals(Stamp3.LEAF, BrushStyle3.preset(BrushStyle3.LEAVES).stamp)
        assertEquals(Stamp3.STAR, BrushStyle3.preset(BrushStyle3.STARS).stamp)
        assertEquals(Material3.SATIN, BrushStyle3.preset(BrushStyle3.OIL).material)
    }

    @Test
    fun smudgeStrokeAndTexture() {
        val pts = FloatArray(15) { if (it % 3 == 0) it / 3f else 0f }
        val s = Stroke3("s", pts, 0xFF0000FF.toInt(), 0.1f)
        val (out, carried) = Smudge3.stroke(s, floatArrayOf(0f, 1f, 0.5f, 0f, 0f), 0xFFFF0000.toInt(), 1f)
        // Güç 1: tam ağırlıklı nokta taşınan renge (kırmızı) döner; ağırlıksız nokta değişmez
        assertEquals(0xFFFF0000.toInt(), out.colors!![1])
        assertEquals(0xFF0000FF.toInt(), out.colors!![0])
        assertNotEquals(0xFF0000FF.toInt(), out.colors!![2])
        // Taşınan renk maviden biraz aldı
        assertTrue((carried and 0xFF) > 0)
        // Etkisiz leke çizgiyi değiştirmez
        assertSame(s, Smudge3.stroke(s, FloatArray(5), 0xFFFF0000.toInt(), 1f).first)
        // Doku: soldaki kırmızı sağa sürüklenir
        val t = Texture(32, 8, IntArray(256) { if (it % 32 < 16) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() })
        Smudge3.texture(t, listOf(Triple(8f / 32f, 0.5f, 3f), Triple(18f / 32f, 0.5f, 3f), Triple(22f / 32f, 0.5f, 3f)), 0.8f)
        val p = t.px[4 * 32 + 20]
        assertTrue("sürüklenen kırmızı: ${Integer.toHexString(p)}", (p shr 16 and 0xFF) > 60)
        assertEquals(0xFFFF0000.toInt(), Smudge3.average(Texture(4, 4, IntArray(16) { 0xFFFF0000.toInt() }), 0.5f, 0.5f, 1.5f))
    }
}
