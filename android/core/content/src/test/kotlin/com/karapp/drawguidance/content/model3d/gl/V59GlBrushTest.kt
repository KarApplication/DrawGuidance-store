package com.karapp.drawguidance.content.model3d.gl

import com.karapp.drawguidance.content.model3d.BrushStyle3
import com.karapp.drawguidance.content.model3d.Camera3
import com.karapp.drawguidance.content.model3d.Grain3
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.content.model3d.RenderOptions
import com.karapp.drawguidance.content.model3d.Renderer
import com.karapp.drawguidance.content.model3d.SceneSettings
import com.karapp.drawguidance.content.model3d.Stamp3
import com.karapp.drawguidance.content.model3d.Stroke3
import com.karapp.drawguidance.content.model3d.V3
import com.karapp.drawguidance.content.model3d.View3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.abs

/**
 * v59 K10 3B fırça gerçek GLES'te (Mesa): yumuşak kenar, doku, damga, düzleme yatık şerit, nokta başına renk (C1.4) ve
 * sır çizgisinin kendi üstüne binince koyulaşmaması (şablon, C1.5). Yazılım çizicisiyle aynı yere çizilir.
 */
class V59GlBrushTest {
    private val w = 200
    private val h = 100
    private val view = View3(Camera3(0f, 0f, 0f, 1f, V3(0f, 0f, 0f)), w, h, 40f, 100f, 50f)

    private fun model(vararg s: Stroke3) =
        Model3D("m", "M", emptyList(), s.toList(), scene = SceneSettings(edges = false, ground = false, shadow = false, background = 0xFFFFFFFF.toInt()))

    private class Out(val px: IntArray, val stencil: Boolean)

    private fun gl(m: Model3D, v: View3 = view): Out? {
        if (!LwjglGl.ensureContext()) return null
        val gl = LwjglGl()
        val r = GlRenderer3(gl)
        assertTrue("Derleme: ${r.lastError}", r.init())
        val target = OffscreenTarget(gl, v.width, v.height)
        r.render(m, v, GlOptions(ground = false, shadow = false, edges = false), target.fbo)
        assertEquals("GL hatası", GL.NO_ERROR, gl.getError())
        val out = Out(target.read(), target.hasStencil)
        target.release(); r.release()
        return out
    }

    private fun soft(m: Model3D, v: View3 = view) =
        Renderer.render(m, v, RenderOptions(supersample = 1, ground = false, shadow = false, background = 0xFFFFFFFF.toInt())).color

    private fun lum(c: Int) = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3

    private fun stroke(style: BrushStyle3, pts: FloatArray = floatArrayOf(-2f, 0f, 0f, 0f, 0f, 0f, 2f, 0f, 0f), width: Float = 1f,
                       color: Int = 0xFF000000.toInt(), opacity: Float = 1f, facing: Int = Stroke3.FACING_CAMERA, plane: String? = null,
                       colors: IntArray? = null) =
        Stroke3("s", pts, color, width, opacity = opacity, style = style.encode(), facing = facing, plane = plane, seed = 3, colors = colors)

    private fun iou(a: IntArray, b: IntArray): Double {
        var i = 0; var u = 0
        for (k in a.indices) { val x = lum(a[k]) < 128; val y = lum(b[k]) < 128; if (x && y) i++; if (x || y) u++ }
        return if (u == 0) 1.0 else i.toDouble() / u
    }

    private val pen = BrushStyle3.preset(BrushStyle3.PEN)

    @Test
    fun softEdgeGrainStampsAndColors() {
        assumeTrue("EGL/GLES yok", LwjglGl.ensureContext())
        val hard = gl(model(stroke(pen)))!!.px
        val sft = gl(model(stroke(pen.copy(hardness = 0f))))!!.px
        assertTrue("sert ${lum(hard[(50 + 16) * w + 100])}", lum(hard[(50 + 16) * w + 100]) < 20)
        assertTrue("yumuşak kenar: ${lum(sft[(50 + 16) * w + 100])}", lum(sft[(50 + 16) * w + 100]) > 120)
        // Yazılım çizicisiyle aynı yer
        val i1 = iou(hard, soft(model(stroke(pen)))); assertTrue("iou $i1", i1 > 0.9)
        // Doku
        val gr = gl(model(stroke(pen.copy(grain = Grain3.HATCH, grainMode = Grain3.SCREEN, grainDepth = 1f))))!!.px
        val inside = (40..160).map { lum(gr[50 * w + it]) }
        assertTrue("doku $inside", inside.max() - inside.min() > 150)
        // Damga: geniş aralıkta boşluk
        val dots = gl(model(stroke(pen.copy(stamp = Stamp3.DOT, spacing = 2.5f), width = 0.5f)))!!.px
        val row = (30..170).map { lum(dots[50 * w + it]) }
        assertTrue("noktalar $row", row.any { it > 200 } && row.any { it < 50 })
        val star = gl(model(stroke(pen.copy(stamp = Stamp3.STAR, spacing = 3f))))!!.px
        val i2 = iou(star, soft(model(stroke(pen.copy(stamp = Stamp3.STAR, spacing = 3f))))); assertTrue("yıldız iou $i2", i2 > 0.75)
        // C1.4 nokta başına renk: solda kırmızı, sağda mavi
        val col = gl(model(stroke(pen, colors = intArrayOf(0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFF0000FF.toInt()))))!!.px
        val l = col[50 * w + 30]; val r = col[50 * w + 170]
        assertTrue("sol ${Integer.toHexString(l)}", (l shr 16 and 0xFF) > 200 && (l and 0xFF) < 60)
        assertTrue("sağ ${Integer.toHexString(r)}", (r and 0xFF) > 150 && (r shr 16 and 0xFF) < 100)
    }

    @Test
    fun planeFacingIsThinFromTheSide() {
        assumeTrue("EGL/GLES yok", LwjglGl.ensureContext())
        val side = View3(Camera3(80f, 0f, 0f, 1f, V3(0f, 0f, 0f)), w, h, 40f, 100f, 50f)
        val pts = floatArrayOf(0f, -1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        fun covered(px: IntArray) = px.count { lum(it) < 128 }
        val cam = covered(gl(model(stroke(pen, pts)), side)!!.px)
        val flat = covered(gl(model(stroke(pen, pts, facing = Stroke3.FACING_PLANE, plane = "front")), side)!!.px)
        assertTrue("düzleme yatık ince: $flat < $cam", flat * 3 < cam)
    }

    @Test
    fun glazeDoesNotDarkenAtSelfCrossing() {
        assumeTrue("EGL/GLES yok", LwjglGl.ensureContext())
        // (−2,−1) → (2,1) → (2,−1) → (−2,1): birinci ve üçüncü parça (0,0)'da kesişir
        val pts = floatArrayOf(-2f, -1f, 0f, 2f, 1f, 0f, 2f, -1f, 0f, -2f, 1f, 0f)
        val glaze = gl(model(stroke(pen, pts, width = 0.3f, opacity = 0.5f)))!!
        assumeTrue("şablon tamponu yok", glaze.stencil)
        val once = lum(glaze.px[70 * w + 60]); val cross = lum(glaze.px[50 * w + 100])
        assertTrue("sır: tek $once, kesişim $cross", abs(once - cross) < 14 && once in 100..160)
        // Karışım (Blend) işlemede kesişim koyulaşır
        val blend = gl(model(stroke(pen.copy(render = BrushStyle3.RENDER_BLEND), pts, width = 0.3f, opacity = 0.5f)))!!
        assertTrue("karışım: ${lum(blend.px[50 * w + 100])} < ${lum(blend.px[70 * w + 60])}", lum(blend.px[50 * w + 100]) < lum(blend.px[70 * w + 60]) - 30)
        // Yazılım çizicisinde de kesişim koyulaşmaz
        val sw = soft(model(stroke(pen, pts, width = 0.3f, opacity = 0.5f)))
        assertTrue(abs(lum(sw[70 * w + 60]) - lum(sw[50 * w + 100])) < 14)
    }
}
