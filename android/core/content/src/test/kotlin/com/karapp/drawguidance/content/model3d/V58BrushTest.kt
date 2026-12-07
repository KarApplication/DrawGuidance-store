package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v58 B1 fırça ayarları, ön ayarlar, dinamikler ve yazılım çizicide nokta başına örtücülük/renk (Swift ile aynı değerler). */
class V58BrushTest {
    @Test
    fun presetsAndEncoding() {
        assertEquals(
            listOf("pen", "ink", "marker", "wide", "graphite", "charcoal", "gouache", "watercolor", "spray", "calligraphy"),
            // v59 K11 kütüphaneye 7 ön ayar eklendi (ilk 10 aynı sırada)
            BrushStyle3.PRESETS.map { it.preset }.take(10),
        )
        assertEquals("p=watercolor", BrushStyle3.preset(BrushStyle3.WATERCOLOR).encode())
        val changed = BrushStyle3.preset(BrushStyle3.WATERCOLOR).copy(streamline = 0.45f, taperEnd = 0.1f, render = BrushStyle3.RENDER_BLEND)
        val text = changed.encode()
        assertEquals("p=watercolor;sl=0.45;te=0.1;rm=2", text)
        assertEquals(changed, BrushStyle3.decode(text))
        assertNull(BrushStyle3.decode(null))
        assertEquals("bilinmeyen alan yok sayılır", BrushStyle3.preset(BrushStyle3.INK), BrushStyle3.decode("p=ink;zz=3"))
        assertEquals(BrushStyle3.MARKER, BrushStyle3.forBrush(Brush3D.MARKER).preset)
        // Eski 4 fırçanın temeli korunur
        assertEquals(Brush3D.WIDE, BrushStyle3.preset(BrushStyle3.WIDE).base)
        assertEquals(Stroke3.FACING_PLANE, BrushStyle3.preset(BrushStyle3.WATERCOLOR).facing)
    }

    private fun line(n: Int) = FloatArray(n) { it.toFloat() }

    @Test
    fun taperPressureTiltAndFade() {
        val s = line(21) // 0..20, eşit aralık
        val ink = BrushStyle3.preset(BrushStyle3.INK)
        val r = Dynamics3.apply(ink, s, 20f, null, null, null, null, null, 0xFF000000.toInt(), 1)
        assertEquals("uçta en ince uç", ink.minTip, r.widths[0], 1e-4f)
        assertEquals(ink.minTip, r.widths[20], 1e-4f)
        assertEquals("ortada tam kalınlık", 1f, r.widths[10], 1e-4f)
        assertNull("örtücülük dinamiği yok", r.opacities)
        // Basınç → kalınlık
        val pr = FloatArray(21) { 0.2f + it * 0.04f }
        val pressed = Dynamics3.apply(BrushStyle3.preset(BrushStyle3.PEN), s, 20f, pr, null, null, null, null, 0, 1)
        assertTrue(pressed.widths[14] > pressed.widths[6])
        // Kara kalem: eşikten sonraki eğim genişletir ve açar
        val g = BrushStyle3.preset(BrushStyle3.GRAPHITE)
        val flat = Dynamics3.apply(g, s, 20f, null, FloatArray(21) { 0.2f }, null, null, null, 0, 1)
        val tilted = Dynamics3.apply(g, s, 20f, null, FloatArray(21) { 0.9f }, null, null, null, 0, 1)
        assertTrue(tilted.widths[10] > flat.widths[10] * 1.5f)
        assertTrue(tilted.opacities!![10] < 0.75f)
        assertNull("eşiğin altında açılma yok", flat.opacities)
        // Sprey: sona doğru solma
        val sp = Dynamics3.apply(BrushStyle3.preset(BrushStyle3.SPRAY), s, 20f, null, null, null, null, null, 0, 1)
        assertEquals(1f, sp.opacities!![0], 1e-4f)
        assertEquals(0.4f, sp.opacities!![20], 1e-4f)
        // Hat kalemi: yön yassı uca paralelken ince, dikken kalın
        val c = BrushStyle3.preset(BrushStyle3.CALLIGRAPHY)
        val along = Dynamics3.apply(c, s, 20f, null, null, null, FloatArray(21) { Math.toRadians(30.0).toFloat() }, null, 0, 1)
        val across = Dynamics3.apply(c, s, 20f, null, null, null, FloatArray(21) { Math.toRadians(120.0).toFloat() }, null, 0, 1)
        assertEquals(c.nibMin, along.widths[10], 1e-3f)
        assertEquals(1f, across.widths[10], 1e-3f)
        // Hız → incelme
        val fast = Dynamics3.apply(BrushStyle3.preset(BrushStyle3.PEN).copy(speedSize = 0.5f), s, 20f, null, null, FloatArray(21) { 1f }, null, null, 0, 1)
        assertEquals(0.5f, fast.widths[10], 1e-4f)
    }

    @Test
    fun colorDynamicsAreSeededAndMatchSwift() {
        val wc = BrushStyle3.preset(BrushStyle3.WATERCOLOR)
        val s = line(5)
        val a = Dynamics3.apply(wc, s, 4f, null, null, null, null, null, 0xFF3366CC.toInt(), Rng3.seedOf("stroke-1"))
        val b = Dynamics3.apply(wc, s, 4f, null, null, null, null, null, 0xFF3366CC.toInt(), Rng3.seedOf("stroke-1"))
        assertNotNull(a.colors)
        assertTrue(a.colors!!.contentEquals(b.colors!!))
        // Suluboyada yalnız çizgi başına titreşim: bütün noktalar aynı renk
        assertEquals(1, a.colors!!.toSet().size)
        println("COLORS " + a.colors!!.joinToString { "0x" + Integer.toHexString(it) })
        assertEquals(EXPECTED_COLOR, a.colors!![0])
        // HSV gidiş-dönüş
        val hsv = Dynamics3.rgbToHsv(0xFF3366CC.toInt())
        assertEquals(0xFF3366CC.toInt(), Dynamics3.hsvToRgb(hsv[0], hsv[1], hsv[2], 0xFF))
    }

    @Test
    fun softwareRendererUsesPointOpacityAndColor() {
        val view = View3(Camera3(0f, 0f, 0f, 1f, V3(0f, 0f, 0f)), 200, 100, 40f, 100f, 50f)
        // Soldan sağa: örtücülük 1 → 0.2; renk kırmızı → mavi; beyaz zemin
        val pts = floatArrayOf(-2f, 0f, 0f, 0f, 0f, 0f, 2f, 0f, 0f)
        val st = Stroke3("s", pts, 0xFF000000.toInt(), 0.5f, opacities = floatArrayOf(1f, 0.6f, 0.2f),
            colors = intArrayOf(0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFF0000FF.toInt()))
        val m = Model3D("m", "M", emptyList(), listOf(st), scene = SceneSettings(edges = false, ground = false, shadow = false))
        val f = Renderer.render(m, view, RenderOptions(supersample = 1, ground = false, shadow = false, background = 0xFFFFFFFF.toInt()))
        fun px(x: Int) = f.color[50 * 200 + x]
        val left = px(30); val right = px(170)
        assertTrue("solda tam kırmızı: ${Integer.toHexString(left)}", (left shr 16 and 0xFF) > 230 && (left and 0xFF) < 30)
        // Sağda yarı saydam mavi: beyazla karışmış açık mavi
        assertTrue("sağda açık mavi: ${Integer.toHexString(right)}", (right and 0xFF) > 230 && (right shr 16 and 0xFF) > 150)
    }

    companion object {
        const val EXPECTED_COLOR = 0xFF3F78CC.toInt()
    }
}
