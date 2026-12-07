package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v59 K10 (C1.1–C1.8) 3B fırça: uç şekli, doku, damga aralığı ve boyuna saçılma, eğimle ikinci renk, ıslak karışım,
 * malzeme, damga fırçaları, düzleme yatık çizgi. Ayarlar, dinamikler, yardımcılar ve yazılım çizicisi.
 */
class V59BrushLookTest {

    private fun line(n: Int) = FloatArray(n) { it.toFloat() }

    @Test
    fun newFieldsEncodeDecodeAndPresets() {
        val s = BrushStyle3.preset(BrushStyle3.PEN).copy(
            hardness = 0.3f, roundness = 0.4f, tipAngle = 45f, grain = Grain3.CANVAS, grainMode = Grain3.SCREEN, grainScale = 2f,
            grainDepth = 0.9f, spacing = 1.5f, jitterLong = 0.4f, tiltColor = 0.7f, secondColor = 0xFF102030.toInt(), wetEdge = 0.5f,
            burntEdge = 0.6f, dilution = 0.2f, load = 0.3f, wetJitter = 0.1f, material = Material3.METAL, gloss = 0.8f, stamp = Stamp3.STAR,
            stampRotation = 0.5f,
        )
        val text = s.encode()
        assertTrue(text, text.contains("c2=FF102030"))
        assertEquals(s, BrushStyle3.decode(text))
        // Ön ayarın kendisi yalnız kimlikle yazılır; bilinmeyen ve bozuk alanlar yok sayılır
        assertEquals("p=watercolor", BrushStyle3.preset(BrushStyle3.WATERCOLOR).encode())
        assertEquals(BrushStyle3.preset(BrushStyle3.INK), BrushStyle3.decode("p=ink;zz=4;c2=xyz;hd=abc"))
        // Ön ayarlar (algoritma belgesi Bölüm 3)
        val marker = BrushStyle3.preset(BrushStyle3.MARKER)
        assertEquals(0.7f, marker.hardness); assertEquals(Grain3.NOISE, marker.grain); assertEquals(Grain3.MOVING, marker.grainMode)
        val wc = BrushStyle3.preset(BrushStyle3.WATERCOLOR)
        assertEquals(Grain3.PAPER, wc.grain); assertEquals(Grain3.PLANE, wc.grainMode); assertTrue(wc.wetEdge > 0f && wc.wetJitter > 0f)
        assertEquals(Grain3.CHARCOAL, BrushStyle3.preset(BrushStyle3.CHARCOAL).grain)
        assertEquals(Grain3.DRYBRUSH, BrushStyle3.preset(BrushStyle3.GOUACHE).grain)
        assertEquals(Stamp3.DOT, BrushStyle3.preset(BrushStyle3.SPRAY).stamp)
        assertEquals(1f, BrushStyle3.preset(BrushStyle3.PEN).hardness)
        // Görünüş
        assertFalse(StrokeLook3.of(BrushStyle3.preset(BrushStyle3.PEN)).advanced)
        assertTrue(StrokeLook3.of(wc).advanced)
        assertTrue(StrokeLook3.of(BrushStyle3.preset(BrushStyle3.SPRAY)).stamped)
        assertTrue(StrokeLook3.of(BrushStyle3.preset(BrushStyle3.WIDE)).accumulate)
        val st = Stroke3("a", floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f), 0, 0.1f, style = text)
        assertEquals(Stamp3.STAR, StrokeLook3.of(st).stampKind)
        assertEquals(StrokeLook3.PLAIN, StrokeLook3.of(Stroke3("b", floatArrayOf(0f, 0f, 0f), 0, 0.1f)))
    }

    @Test
    fun roundnessTiltColorAndWetMix() {
        val s = line(21)
        // Elips uç: çizgi ucun açısı yönünde ilerlerken ince, dik yönde kalın
        val e = BrushStyle3.preset(BrushStyle3.PEN).copy(pressureSize = 0f, taperStart = 0f, taperEnd = 0f, roundness = 0.3f, tipAngle = 0f)
        val along = Dynamics3.apply(e, s, 20f, null, null, null, FloatArray(21) { 0f }, null, 0, 1)
        val across = Dynamics3.apply(e, s, 20f, null, null, null, FloatArray(21) { (Math.PI / 2).toFloat() }, null, 0, 1)
        assertEquals(0.3f, along.widths[10], 1e-3f)
        assertEquals(1f, across.widths[10], 1e-3f)
        // Eğimle ikinci renk: dik kalemde ana renk, yatık kalemde ikinci renk
        val tc = BrushStyle3.preset(BrushStyle3.PEN).copy(tiltColor = 1f, secondColor = 0xFF00FF00.toInt())
        val up = Dynamics3.apply(tc, line(5), 4f, null, FloatArray(5) { 0f }, null, null, null, 0xFFFF0000.toInt(), 7)
        val flat = Dynamics3.apply(tc, line(5), 4f, null, FloatArray(5) { 1f }, null, null, null, 0xFFFF0000.toInt(), 7)
        assertEquals(0xFFFF0000.toInt(), up.colors!![2])
        assertEquals(0xFF00FF00.toInt(), flat.colors!![2])
        // İkinci renk yoksa ana rengin koyusu
        assertEquals(0xFF730000.toInt(), BrushStyle3.preset(BrushStyle3.PEN).secondOf(0xFFFF0000.toInt()))
        // Sulandırma: örtücülük azalır; yük: uzun çizgide boya biter
        val base = BrushStyle3.preset(BrushStyle3.PEN).copy(taperStart = 0f, taperEnd = 0f)
        val dil = Dynamics3.apply(base.copy(dilution = 1f), s, 20f, null, null, null, null, null, 0, 1)
        assertEquals(0.3f, dil.opacities!![10], 1e-4f)
        val load = Dynamics3.apply(base.copy(load = 0f), s, 20f, null, null, null, null, null, 0, 1, baseWidth = 1f)
        assertTrue(load.opacities!![0] > 0.99f && load.opacities!![20] < 0.2f)
        assertNull(Dynamics3.apply(base, s, 20f, null, null, null, null, null, 0, 1, baseWidth = 1f).opacities)
        // Islaklık titreşimi: tohumlu, aralıkta, renk dizisini değiştirmez
        val wj = base.copy(wetJitter = 0.8f, strokeHue = 0.05f)
        val a = Dynamics3.apply(wj, s, 20f, null, null, null, null, null, 0xFF3366CC.toInt(), 99)
        val b = Dynamics3.apply(wj, s, 20f, null, null, null, null, null, 0xFF3366CC.toInt(), 99)
        val c = Dynamics3.apply(wj.copy(wetJitter = 0f), s, 20f, null, null, null, null, null, 0xFF3366CC.toInt(), 99)
        assertTrue(a.opacities!!.contentEquals(b.opacities!!))
        assertTrue(a.opacities!!.all { it in 0.5f..1f } && a.opacities!!.toSet().size > 3)
        assertTrue(a.colors!!.contentEquals(c.colors!!))
        println("WET " + a.opacities!!.joinToString { "%.5f".format(java.util.Locale.ROOT, it) })
        assertEquals(EXPECTED_WET_0, a.opacities!![0], 1e-5f)
        assertEquals(EXPECTED_WET_10, a.opacities!![10], 1e-5f)
    }

    @Test
    fun grainsStampsMaterialAndPlane() {
        // Dokular 0..1; kuru fırça çizgi boyunca (x) daha uzun lifli
        for (g in 1..Grain3.COUNT) {
            val t = Grain3.tile(g)
            assertTrue(t.all { it in 0f..1f })
            println("GRAIN $g " + "%.4f".format(java.util.Locale.ROOT, t.sum()))
        }
        assertEquals(EXPECTED_GRAIN_SUMS[0], Grain3.tile(Grain3.PAPER).sum(), 0.05f)
        assertEquals(EXPECTED_GRAIN_SUMS[1], Grain3.tile(Grain3.DRYBRUSH).sum(), 0.05f)
        fun corr(dx: Int, dy: Int): Float {
            val t = Grain3.tile(Grain3.DRYBRUSH); var s = 0f
            for (y in 0 until 128) for (x in 0 until 128) s += abs(t[y * 128 + x] - t[((y + dy) % 128) * 128 + (x + dx) % 128])
            return s
        }
        assertTrue(corr(4, 0) < corr(0, 4))
        assertEquals(Grain3.value(Grain3.HATCH, 1, 1), Grain3.sample(Grain3.HATCH, 1.5f / 128f, 1.5f / 128f), 1e-4f)
        assertEquals(1f, Grain3.factor(0.2f, 0f)); assertEquals(0.2f, Grain3.factor(0.2f, 1f), 1e-6f)
        // Damga şekilleri
        assertEquals(1f, Stamp3.radial(Stamp3.DOT, 0.6f, 0.8f), 1e-5f)
        assertEquals(1f, Stamp3.radial(Stamp3.LEAF, 1f, 0f), 1e-5f)
        assertTrue(Stamp3.radial(Stamp3.LEAF, 0f, 0.7f) > 1f)
        assertEquals(1f, Stamp3.radial(Stamp3.STAR, 0f, -1f), 1e-4f)
        val inner = (-Math.PI / 2 + Math.PI / 5).toFloat()
        assertEquals(1f / 0.45f, Stamp3.radial(Stamp3.STAR, cos(inner), sin(inner)), 1e-3f)
        // Malzeme: Toon değişmez; Mat ışığa dönükken yayınık; Metal parlaması renkli
        val l = floatArrayOf(0f, 1f, 0f, 1f)
        assertEquals(0xFF808080.toInt(), Material3.shade(Material3.TOON, 0.5f, 0xFF808080.toInt(), 0f, l, 0.3f, 1f))
        assertEquals(0xFF808080.toInt(), Material3.shade(Material3.MATTE, 0.5f, 0xFF808080.toInt(), 0f, l, 0.3f, 1f))
        val metal = Material3.shade(Material3.METAL, 1f, 0xFFFF0000.toInt(), 0f, l, 0.3f, 1f)
        assertTrue((metal shr 16 and 0xFF) > 200 && (metal and 0xFF) == 0)
        val gloss = Material3.shade(Material3.GLOSSY, 1f, 0xFF000000.toInt(), 0f, l, 0.3f, 1f)
        assertTrue((gloss and 0xFF) > 100)
        // Düzlem normali: daire XY düzleminde; düz çizgide hazır düzlemden; bilinmiyorsa yok
        val circle = FloatArray(30) { i -> val a = (i / 3) * 0.6f; when (i % 3) { 0 -> cos(a); 1 -> sin(a); else -> 2f } }
        val n = Stroke3Geom.planeNormal(circle, null)!!
        assertEquals(1f, abs(n.z), 1e-4f)
        assertEquals(V3(0f, 1f, 0f), Stroke3Geom.planeNormal(floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 0f), "top"))
        assertNull(Stroke3Geom.planeNormal(floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 0f), "camera"))
        // Damgalar: aralık kalınlığın katı; boyuna saçılma tohumlu ve çizgide kalır
        val pts = FloatArray(33) { i -> if (i % 3 == 0) (i / 3) * 0.1f else 0f }
        val st = Stroke3("s", pts, 0xFF000000.toInt(), 0.1f, seed = 5)
        val d = Stroke3Geom.stamps(st, StrokeLook3(stamp = Stamp3.DOT, spacing = 1f))
        assertEquals(11, d.count)
        assertEquals(0.5f, d.pos[15], 1e-4f)
        val j1 = Stroke3Geom.stamps(st, StrokeLook3(stamp = Stamp3.LEAF, spacing = 1f, jitterLong = 1f, stampRotation = 1f))
        val j2 = Stroke3Geom.stamps(st, StrokeLook3(stamp = Stamp3.LEAF, spacing = 1f, jitterLong = 1f, stampRotation = 1f))
        assertTrue(j1.pos.contentEquals(j2.pos) && j1.rot.contentEquals(j2.rot))
        assertTrue(j1.pos.filterIndexed { i, _ -> i % 3 == 0 }.all { it in 0f..1f })
        assertTrue(j1.rot.any { abs(it) > 0.2f })
        println("STAMP " + j1.pos.take(9).joinToString { "%.5f".format(java.util.Locale.ROOT, it) } + " / " + j1.rot.take(3).joinToString { "%.5f".format(java.util.Locale.ROOT, it) })
        assertEquals(EXPECTED_STAMP_X1, j1.pos[3], 1e-5f)
        assertEquals(EXPECTED_STAMP_ROT0, j1.rot[0], 1e-5f)
    }

    // ------------------------------------------------------------------------------------------ yazılım çizicisi

    private val view = View3(Camera3(0f, 0f, 0f, 1f, V3(0f, 0f, 0f)), 200, 100, 40f, 100f, 50f)

    private fun render(vararg strokes: Stroke3, v: View3 = view, light: Light = Light()): IntArray {
        val m = Model3D("m", "M", emptyList(), strokes.toList(), scene = SceneSettings(edges = false, ground = false, shadow = false, light = light))
        return Renderer.render(m, v, RenderOptions(supersample = 1, ground = false, shadow = false, background = 0xFFFFFFFF.toInt())).color
    }

    private fun lum(c: Int) = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3

    private fun stroke(style: BrushStyle3, pts: FloatArray = floatArrayOf(-2f, 0f, 0f, 0f, 0f, 0f, 2f, 0f, 0f), width: Float = 1f,
                       color: Int = 0xFF000000.toInt(), facing: Int = Stroke3.FACING_CAMERA, plane: String? = null) =
        Stroke3("s", pts, color, width, style = style.encode(), facing = facing, plane = plane, seed = 3)

    @Test
    fun softEdgeGrainAndWetEdge() {
        val pen = BrushStyle3.preset(BrushStyle3.PEN)
        // Çizgi 1 birim (40 px) kalın; merkezden 16 px uzakta sert çizgi koyu, yumuşak çizgi açık
        val hard = render(stroke(pen)); val soft = render(stroke(pen.copy(hardness = 0f)))
        assertTrue(lum(hard[(50 + 16) * 200 + 100]) < 20)
        assertTrue("yumuşak kenar: ${lum(soft[(50 + 16) * 200 + 100])}", lum(soft[(50 + 16) * 200 + 100]) > 120)
        assertTrue(lum(soft[50 * 200 + 100]) < 30)
        // Doku: çizginin içinde açık ve koyu pikseller
        val gr = render(stroke(pen.copy(grain = Grain3.HATCH, grainMode = Grain3.SCREEN, grainDepth = 1f)))
        val inside = (40..160).map { lum(gr[50 * 200 + it]) }
        assertTrue(inside.max() - inside.min() > 150)
        // Islak kenar: kenara yakın merkezden koyu
        val wet = render(stroke(pen.copy(wetEdge = 1f)))
        assertTrue(lum(wet[50 * 200 + 100]) > lum(wet[(50 + 15) * 200 + 100]) + 40)
        // Yanık kenar renk koyulaşır (kırmızı çizgide)
        val burnt = render(stroke(pen.copy(burntEdge = 1f), color = 0xFFFF0000.toInt()))
        assertTrue((burnt[(50 + 18) * 200 + 100] shr 16 and 0xFF) < (burnt[50 * 200 + 100] shr 16 and 0xFF))
    }

    @Test
    fun planeFacingStampsAndMaterial() {
        val pen = BrushStyle3.preset(BrushStyle3.PEN)
        // Ön düzlemdeki (normal Z) çizgi yandan (80°) bakınca düzleme yatıkken ince, kameraya dönükken kalın
        val side = View3(Camera3(80f, 0f, 0f, 1f, V3(0f, 0f, 0f)), 200, 100, 40f, 100f, 50f)
        val pts = floatArrayOf(0f, -1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        fun covered(px: IntArray) = px.count { lum(it) < 128 }
        val cam = covered(render(stroke(pen, pts), v = side))
        val flat = covered(render(stroke(pen, pts, facing = Stroke3.FACING_PLANE, plane = "front"), v = side))
        assertTrue("düzleme yatık ince: $flat < $cam", flat * 3 < cam)
        // Önden bakınca aynı kalınlık
        val front = covered(render(stroke(pen, pts, facing = Stroke3.FACING_PLANE, plane = "front")))
        val frontCam = covered(render(stroke(pen, pts)))
        assertTrue(abs(front - frontCam) < frontCam / 5)
        // Damga: geniş aralıkta noktalar arasında boşluk; yıldız noktadan az örter
        val dots = render(stroke(pen.copy(stamp = Stamp3.DOT, spacing = 2.5f), width = 0.5f))
        val row = (30..170).map { lum(dots[50 * 200 + it]) }
        assertTrue(row.any { it > 200 } && row.any { it < 50 })
        val dot = covered(render(stroke(pen.copy(stamp = Stamp3.DOT, spacing = 3f), width = 1f)))
        val star = covered(render(stroke(pen.copy(stamp = Stamp3.STAR, spacing = 3f), width = 1f)))
        assertTrue("yıldız $star < nokta $dot", star < dot * 0.8f && star > dot * 0.2f)
        // Malzeme: parlak çizgide ışık parlaması (gri çizginin renginden açık pikseller), Toon'da yok
        val light = Light(yaw = 0f, pitch = 0f)
        val toon = render(stroke(pen, color = 0xFF606060.toInt()), light = light)
        val glossy = render(stroke(pen.copy(material = Material3.GLOSSY, gloss = 1f), color = 0xFF606060.toInt()), light = light)
        assertEquals(0x60, lum(toon[50 * 200 + 100]))
        assertTrue("parlama: ${lum(glossy[50 * 200 + 100])}", lum(glossy[50 * 200 + 100]) > 0x90)
    }

    companion object {
        const val EXPECTED_WET_0 = 0.53955f
        const val EXPECTED_WET_10 = 0.82268f
        val EXPECTED_GRAIN_SUMS = floatArrayOf(10118.46f, 10027.038f)
        const val EXPECTED_STAMP_X1 = 0.13805f
        const val EXPECTED_STAMP_ROT0 = 2.39261f
    }
}
