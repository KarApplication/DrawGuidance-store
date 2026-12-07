package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v58 B6.1 ışık stüdyosu, B6.2 katman örtücülüğü ve karışım modu, B6.3 tek katman (Swift `V58StudioTests` ile aynı). */
class V58StudioTest {
    private fun cubeModel(scene: SceneSettings, layers: List<Layer3> = emptyList(), strokes: List<Stroke3> = emptyList(), partLayer: String? = null): Model3D {
        val cube = ModelEdit.newPart(PrimitiveKind.CUBE, "c", 0).let { it.copy(material = it.material.copy(color = 0xFF808080.toInt(), kind = MaterialKind.MATTE), layer = partLayer) }
        return Model3D("m", "M", listOf(cube), strokes, scene = scene, camera = Camera3(0f, 0f, 0f, 1f, cube.position), layers = layers)
    }

    private fun centerPixel(m: Model3D): Int {
        val view = View3.editor(m.camera, 120, 120)
        val f = Renderer.render(m, view, RenderOptions(supersample = 1, ground = false, shadow = false))
        return f.color[60 * 120 + 60]
    }

    private fun lum(c: Int) = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3

    @Test
    fun capIsSoftAndPresetsAreValid() {
        assertEquals(0.5f, Lighting3.cap(0.5f), 0f)
        assertEquals(Lighting3.KNEE, Lighting3.cap(Lighting3.KNEE), 1e-6f)
        var prev = 0f
        for (i in 0..60) { val v = Lighting3.cap(i * 0.1f); assertTrue(v >= prev); assertTrue(v <= 1f); prev = v }
        assertEquals(listOf("daylight", "sunset", "night", "studio", "overcast", "indoor"), Lighting3.PRESETS.map { it.id }.take(6)) // v59 C4: 11 ortam, ilk 6 aynı
        Lighting3.PRESETS.forEach { assertTrue(it.extras.size <= Lighting3.MAX_EXTRA) }
        val base = SceneSettings(shadow = false, background = 0xFF112233.toInt())
        val s = Lighting3.apply(base, "studio")
        assertEquals(2, s.lights.size)
        assertFalse(s.shadow); assertEquals(0xFF112233.toInt(), s.background)
        assertEquals(base, Lighting3.apply(base, "yok"))
        // Renk tonu ve doygunluk gidiş-dönüş
        val c = Lighting3.color(30f, 0.5f)
        val (h, sat) = Lighting3.hueSat(c)
        assertEquals(30f, h, 1.5f); assertEquals(0.5f, sat, 0.02f)
    }

    @Test
    fun sceneAndLayerFieldsRoundTripAsV3() {
        val plain = cubeModel(SceneSettings())
        assertEquals(2.toByte(), Model3DCodec.versionOf(plain))
        val scene = SceneSettings(lights = listOf(Light(200f, 20f, 0.7f, 0f, 0xFFFF8040.toInt()), Light(10f, 60f, 0.3f, 0f, 0xFF4080FF.toInt())), exposure = 1.3f)
        val layers = listOf(Layer3("a", "A"), Layer3("b", "B", opacity = 0.5f, blend = Layer3.BLEND_MULTIPLY))
        val m = cubeModel(scene, layers)
        assertEquals(3.toByte(), Model3DCodec.versionOf(m))
        val back = Model3DCodec.decode(Model3DCodec.encode(m))
        assertEquals(scene.lights.map { listOf(it.yaw, it.pitch, it.intensity) }, back.scene.lights.map { listOf(it.yaw, it.pitch, it.intensity) })
        assertEquals(scene.lights.map { it.color }, back.scene.lights.map { it.color })
        assertEquals(1.3f, back.scene.exposure, 0f)
        assertEquals(layers, back.layers)
        // Yalnız katman alanı
        val onlyLayers = Model3DCodec.decode(Model3DCodec.encode(cubeModel(SceneSettings(), layers)))
        assertEquals(layers, onlyLayers.layers); assertTrue(onlyLayers.scene.lights.isEmpty())
    }

    @Test
    fun extraLightBrightensAndExposureDarkens() {
        // Ana ışık arkadan: ön yüz yalnız ortam ışığıyla
        val back = SceneSettings(light = Light(180f, 0f, 1f, 0.3f), edges = false, ground = false, shadow = false)
        val dark = lum(centerPixel(cubeModel(back)))
        val lit = lum(centerPixel(cubeModel(back.copy(lights = listOf(Light(0f, 0f, 1f, 0f))))))
        assertTrue("ek ışık ön yüzü aydınlatır: $dark → $lit", lit > dark + 60)
        val warm = centerPixel(cubeModel(back.copy(lights = listOf(Light(0f, 0f, 1f, 0f, 0xFFFF6000.toInt())))))
        assertTrue("renkli ışık", (warm shr 16 and 0xFF) > (warm and 0xFF) + 40)
        val under = lum(centerPixel(cubeModel(back.copy(lights = listOf(Light(0f, 0f, 1f, 0f)), exposure = 0.5f))))
        assertTrue("düşük pozlama koyulaştırır: $lit → $under", under < lit - 30)
        // Stüdyo kullanılmıyorsa v57 ile aynı piksel
        val v57 = SceneSettings(edges = false, ground = false, shadow = false)
        assertFalse(Lighting3.studio(v57))
        assertEquals(centerPixel(cubeModel(v57)), centerPixel(cubeModel(v57.copy(lights = emptyList(), exposure = 1f))))
    }

    @Test
    fun compositeModes() {
        val dst = 0xFF4080C0.toInt()
        assertEquals(dst, Renderer.composite(dst, 0xFFFFFF, 1f, Layer3.BLEND_MULTIPLY) or (0xFF shl 24))
        assertEquals(0xFF000000.toInt(), Renderer.composite(dst, 0x000000, 1f, Layer3.BLEND_MULTIPLY))
        assertEquals(dst, Renderer.composite(dst, 0x000000, 1f, Layer3.BLEND_SCREEN))
        assertEquals(0xFFFFFFFF.toInt(), Renderer.composite(dst, 0xFFFFFF, 1f, Layer3.BLEND_SCREEN))
        assertEquals(0xFF80C0FF.toInt(), Renderer.composite(dst, 0x404040, 1f, Layer3.BLEND_ADD))
        // Alt saydamsa kaynak aynen; yarı örtücülükte yarı yol
        assertEquals(0xFF102030.toInt(), Renderer.composite(0, 0x102030, 1f, Layer3.BLEND_MULTIPLY))
        val half = Renderer.composite(dst, 0x000000, 0.5f, Layer3.BLEND_MULTIPLY)
        assertEquals(0x20, half shr 16 and 0xFF)
        assertEquals(Renderer.over(dst, 0x123456, 0.4f), Renderer.composite(dst, 0x123456, 0.4f, Layer3.BLEND_NORMAL))
    }

    @Test
    fun layerOpacityBlendAndSolo() {
        val layers = listOf(Layer3("a", "A"), Layer3("b", "B", opacity = 0.4f))
        val st = Stroke3("s", floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f), 0xFF000000.toInt(), 0.1f, layer = "b")
        val m = cubeModel(SceneSettings(), layers, listOf(st), partLayer = "b")
        val shown = m.visibleLayers()
        assertEquals(0.4f, shown.strokes.single().opacity, 1e-6f)
        assertEquals(0.4f, shown.parts.single().material.opacity, 1e-6f)
        assertTrue(shown.parts.single().material.transparent)
        // Tek katman: öteki katmanlar gizlenir
        val solo = m.visibleLayers("a")
        assertTrue(solo.strokes.isEmpty()); assertFalse(solo.parts.single().visible)
        assertTrue(m.visibleLayers("b").parts.single().visible)
        // Bilinmeyen tek katman yok sayılır; hepsi normalse aynı nesne
        val normal = cubeModel(SceneSettings(), listOf(Layer3("a", "A")))
        assertTrue(normal.visibleLayers("zzz") === normal)
        assertEquals(Layer3.BLEND_NORMAL, normal.blendOf(null))
        assertEquals(Layer3.BLEND_SCREEN, cubeModel(SceneSettings(), listOf(Layer3("a", "A", blend = Layer3.BLEND_SCREEN))).blendOf(null))
    }

    @Test
    fun multiplyLayerStrokeDarkensTheSurfaceBelow() {
        val scene = SceneSettings(light = Light(0f, 0f, 1f, 0.38f), edges = false, ground = false, shadow = false)
        val layers = listOf(Layer3("base", "Base"), Layer3("ink", "Ink", blend = Layer3.BLEND_MULTIPLY))
        val box = ModelEdit.worldBounds(cubeModel(scene).parts.single())
        val y = box.center.y; val z = box.max.z + 0.05f
        val st = Stroke3("s", floatArrayOf(box.min.x - 1f, y, z, box.max.x + 1f, y, z), 0xFFFF0000.toInt(), 0.4f, layer = "ink")
        val under = centerPixel(cubeModel(scene, layers, partLayer = "base"))
        val px = centerPixel(cubeModel(scene, layers, listOf(st), partLayer = "base"))
        // Kırmızıyla çarpma: kırmızı kanal aynı, yeşil ve mavi sıfır
        assertEquals((under shr 16 and 0xFF).toFloat(), (px shr 16 and 0xFF).toFloat(), 2f)
        assertEquals(0, px shr 8 and 0xFF)
        assertNotEquals(under, px)
    }
}
