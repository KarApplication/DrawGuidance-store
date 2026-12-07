package com.karapp.drawguidance.content.model3d.gl

import com.karapp.drawguidance.content.model3d.Camera3
import com.karapp.drawguidance.content.model3d.Layer3
import com.karapp.drawguidance.content.model3d.Light
import com.karapp.drawguidance.content.model3d.Material
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.content.model3d.Part
import com.karapp.drawguidance.content.model3d.Primitives
import com.karapp.drawguidance.content.model3d.Renderer
import com.karapp.drawguidance.content.model3d.SceneSettings
import com.karapp.drawguidance.content.model3d.V3
import com.karapp.drawguidance.content.model3d.View3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.abs

/** v59 K12 gerçek GLES'te (Mesa): ızgaralı dolu zemin (yazılım çizicisiyle aynı renk) ve Ekran modlu katmanın gölgesizliği. */
class V59GlK12Test {
    private val white = 0xFFFFFFFF.toInt()

    private fun cube(layer: String) = Part("c", "Küp", Primitives.cube(), null, V3(0f, 0.5f, 0f), V3.ZERO, V3(1f, 1f, 1f), Material(color = 0xFF3080FF.toInt()), layer = layer)

    private fun gl(m: Model3D, v: View3, ground: Boolean, shadow: Boolean): IntArray? {
        if (!LwjglGl.ensureContext()) return null
        val gl = LwjglGl()
        val r = GlRenderer3(gl)
        assertTrue("Derleme: ${r.lastError}", r.init())
        val target = OffscreenTarget(gl, v.width, v.height)
        r.render(m, v, GlOptions(ground = ground, shadow = shadow, edges = false), target.fbo)
        assertEquals("GL hatası", GL.NO_ERROR, gl.getError())
        val px = target.read()
        target.release(); r.release()
        return px
    }

    private fun close(a: Int, b: Int, tol: Int = 4): Boolean =
        listOf(16, 8, 0).all { sh -> abs((a shr sh and 0xFF) - (b shr sh and 0xFF)) <= tol }

    @Test
    fun floorGridMatchesSoftwareColor() {
        val m = Model3D("m", "M", listOf(cube("A")), scene = SceneSettings(edges = false, ground = true, shadow = false, background = white, floorGrid = true), layers = listOf(Layer3("A", "A")))
        val v = View3.fit(m, Camera3(30f, 25f, 0f, 1f, V3(0f, 0.5f, 0f)), 160, 160, 0.3f)
        val px = gl(m, v, ground = true, shadow = false)
        assumeTrue("GL bağlamı yok", px != null)
        val floor = Renderer.floorColor(m, v)
        val n = px!!.count { close(it, floor) }
        assertTrue("GL zemin pikselleri: $n", n > 400)
        val noFloor = gl(m.copy(scene = m.scene.copy(floorGrid = false)), v, ground = true, shadow = false)!!
        assertTrue(noFloor.count { close(it, floor, 2) } < 40)
    }

    @Test
    fun screenLayerCastsNoShadowOnGpu() {
        fun dark(blend: Int): Int {
            val m = Model3D("m", "M", listOf(cube("A")), scene = SceneSettings(edges = false, ground = false, shadow = true, background = white, light = Light(35f, 55f)), layers = listOf(Layer3("A", "A", blend = blend)))
            val v = View3.fit(m, Camera3(30f, 35f, 0f, 1f, V3(0f, 0.5f, 0f)), 160, 160, 0.2f)
            val px = gl(m, v, ground = false, shadow = true) ?: return -1
            return px.count { c -> (c and 0xFF) == (c shr 16 and 0xFF) && (c and 0xFF) in 1..240 }
        }
        val normal = dark(Layer3.BLEND_NORMAL)
        assumeTrue("GL bağlamı yok", normal >= 0)
        assertTrue("gölge: $normal", normal > 50)
        assertTrue(dark(Layer3.BLEND_SCREEN) < normal / 10)
    }
}
