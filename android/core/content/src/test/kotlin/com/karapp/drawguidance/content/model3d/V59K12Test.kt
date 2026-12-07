package com.karapp.drawguidance.content.model3d

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * v59 K12: ekranda ızgara/izometrik çizgileri ve ufuk (C3); karışım modları, katman grupları, kırpma ve katman maskesi,
 * karışım modlu katmanın gölgesi, 11 ortam, ızgaralı zemin, GLB ışıkları ve TIFF (C4).
 */
class V59K12Test {
    private val white = 0xFFFFFFFF.toInt()
    private val view = View3(Camera3(0f, 0f, 0f, 1f, V3(0f, 0f, 0f)), 200, 100, 40f, 100f, 50f)

    // ------------------------------------------------------------------------------------------ C3 kılavuz çizgileri

    @Test
    fun gridLinesLieOnThePlane() {
        val plane = Plane3(V3(0f, 0f, 0f), V3(1f, 0f, 0f), V3(0f, 1f, 0f))
        assertEquals(0, GuideLines3.lines(plane, Assist3.OFF, 0.25f).size)
        val g = GuideLines3.lines(plane, Assist3.GRID, 0.5f, 2f)
        // İki eksen × (−4..4) = 18 çizgi
        assertEquals(18 * 6, g.size)
        for (i in 0 until g.size / 3) assertEquals(0f, g[3 * i + 2], 1e-5f)
        // Çizgiler aralık kadar ayrık: x = −2, −1.5, … (ilk eksen boyunca giden çizgiler y'de aralıklı)
        val ys = (0 until g.size / 6).map { g[6 * it + 1] }.filter { abs(it - g[1]) > -1f }.toSet()
        assertTrue(ys.any { abs(it - 0.5f) < 1e-4f } && ys.any { abs(it + 2f) < 1e-4f })
        // (1, 1, 1) yönüne bakan düzlemde izometrik: dünyanın üç ekseni
        val isoPlane = Plane3(V3(0f, 0f, 0f), V3(1f, 0f, -1f).normalized(), V3(-1f, 2f, -1f).normalized())
        val iso = GuideLines3.lines(isoPlane, Assist3.ISO, 0.5f, 2f)
        assertEquals(27 * 6, iso.size)
        // Sınır: en çok 400 çizgi
        assertTrue(GuideLines3.lines(plane, Assist3.ISO, 0.01f, 100f).size <= 400 * 6)
    }

    @Test
    fun horizonIsAtEyeHeight() {
        // Perspektif kamera hafif yukarıdan bakıyor: ufuk ekranın üst yarısında ve yatay
        val v = View3(Camera3(0f, 20f, 0.6f, 1f, V3(0f, 0f, 0f)), 400, 300, 80f, 200f, 150f)
        val h = GuideLines3.horizon(v)
        assertNotNull(h)
        assertEquals(h!![1], h[3], 1.5f)
        assertTrue("ufuk merkezin üstünde: ${h[1]}", h[1] < 150f)
        // Göz hizasındaki uzak nokta ufkun üstünde
        val far = v.eye + V3(0f, 0f, -1f) * 5000f
        val p = v.project(far)
        assertEquals(p[1], h[1], 2f)
        // Tepeden bakışta ufuk yok sayılabilir ya da ekran dışında; düz bakışta merkezde
        val level = View3(Camera3(0f, 0f, 0.6f, 1f, V3(0f, 0f, 0f)), 400, 300, 80f, 200f, 150f)
        assertEquals(150f, GuideLines3.horizon(level)!![1], 2f)
    }

    @Test
    fun radialSymmetryAxis() {
        val pt = floatArrayOf(1f, 0f, 0f)
        val y = Symmetry3(Symmetry3.RADIAL, count = 4, axis = 1).copies(pt)
        assertTrue(y.any { abs(it[2] - 1f) < 1e-4f || abs(it[2] + 1f) < 1e-4f })
        val x = Symmetry3(Symmetry3.RADIAL, count = 4, axis = 0).copies(pt)
        assertTrue(x.all { abs(it[0] - 1f) < 1e-4f }) // X ekseni çevresinde dönen nokta yerinde
        val moved = Symmetry3(Symmetry3.RADIAL, center = V3(1f, 0f, 0f), count = 4, axis = 1).copies(floatArrayOf(2f, 0f, 0f))
        assertTrue(moved.any { abs(it[0]) < 1e-4f && abs(it[2]) < 1e-4f })
    }

    // ------------------------------------------------------------------------------------------ C4 karışım modları

    @Test
    fun blendFormulas() {
        val o = FloatArray(3)
        fun b(mode: Int, s: Float, d: Float): Float { Layers3.blend(mode, s, s, s, d, d, d, o); return o[0] }
        assertEquals(0.25f, b(Layer3.BLEND_MULTIPLY, 0.5f, 0.5f), 1e-5f)
        assertEquals(0.75f, b(Layer3.BLEND_SCREEN, 0.5f, 0.5f), 1e-5f)
        assertEquals(1f, b(Layer3.BLEND_ADD, 0.7f, 0.6f), 1e-5f)
        assertEquals(0.32f, b(Layer3.BLEND_OVERLAY, 0.8f, 0.2f), 1e-5f) // d ≤ 0.5: 2·s·d
        assertEquals(0.2f, b(Layer3.BLEND_DARKEN, 0.8f, 0.2f), 1e-5f)
        assertEquals(0.8f, b(Layer3.BLEND_LIGHTEN, 0.8f, 0.2f), 1e-5f)
        assertEquals(0.4f, b(Layer3.BLEND_COLOR_DODGE, 0.5f, 0.2f), 1e-5f)
        assertEquals(0f, b(Layer3.BLEND_COLOR_BURN, 0.5f, 0.2f), 1e-5f)
        assertEquals(0.6f, b(Layer3.BLEND_DIFFERENCE, 0.8f, 0.2f), 1e-5f)
        assertEquals(0.68f, b(Layer3.BLEND_EXCLUSION, 0.8f, 0.2f), 1e-5f)
        assertEquals(0.2f, b(Layer3.BLEND_SOFT_LIGHT, 0.5f, 0.2f), 1e-5f)
        // Renk tonu: kaynağın tonu, alttakinin parlaklığı
        Layers3.blend(Layer3.BLEND_LUMINOSITY, 0.9f, 0.9f, 0.9f, 1f, 0f, 0f, o)
        assertEquals(0.9f, Layers3.lum(o[0], o[1], o[2]), 0.02f)
        Layers3.blend(Layer3.BLEND_COLOR, 0f, 0f, 1f, 0.5f, 0.5f, 0.5f, o)
        assertEquals(0.5f, Layers3.lum(o[0], o[1], o[2]), 0.02f)
        assertTrue(o[2] > o[0])
        Layers3.blend(Layer3.BLEND_SATURATION, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f, o)
        assertEquals(o[0], o[1], 1e-4f) // gri kaynağın doygunluğu 0
        Layers3.blend(Layer3.BLEND_HUE, 0f, 1f, 0f, 1f, 0f, 0f, o)
        assertTrue(o[1] > o[0] && o[1] > o[2])
        // GPU yalnız 0–3
        assertTrue(Layer3.gpuBlend(Layer3.BLEND_ADD))
        assertFalse(Layer3.gpuBlend(Layer3.BLEND_OVERLAY))
    }

    private fun stroke(id: String, x0: Float, x1: Float, layer: String, color: Int = 0xFF000000.toInt(), width: Float = 1f) =
        Stroke3(id, floatArrayOf(x0, 0f, 0f, x1, 0f, 0f), color, width, layer = layer)

    private fun render(m: Model3D): IntArray =
        Renderer.render(m, view, RenderOptions(supersample = 1, ground = false, shadow = false, background = white)).color

    private fun scene() = SceneSettings(edges = false, ground = false, shadow = false)

    @Test
    fun overlayLayerUsesSoftwareAndBlends() {
        val base = Layer3("A", "A"); val top = Layer3("B", "B", blend = Layer3.BLEND_DIFFERENCE)
        val m = Model3D("m", "M", emptyList(), listOf(stroke("s1", -1f, 1f, "A", 0xFF808080.toInt()), stroke("s2", -1f, 1f, "B", white)), scene = scene(), layers = listOf(base, top))
        assertTrue(Layers3.needsSoftware(m))
        assertFalse(Layers3.needsSoftware(m.copy(layers = listOf(base, top.copy(blend = Layer3.BLEND_SCREEN)))))
        val px = render(m)
        val c = px[50 * 200 + 100]
        // |1 − 0.5| ≈ 0.5
        assertTrue("fark ≈ 0.5: ${c shr 16 and 0xFF}", abs((c shr 16 and 0xFF) - 0x7F) <= 3)
    }

    @Test
    fun clippingMaskShowsOnlyOverTheBase() {
        // Taban kısa (x −0.5..0.5), kırpılan uzun (x −2..2, kırmızı)
        val layers = listOf(Layer3("A", "A"), Layer3("B", "B", clip = true))
        val m = Model3D("m", "M", emptyList(), listOf(stroke("s1", -0.5f, 0.5f, "A"), stroke("s2", -2f, 2f, "B", 0xFFFF0000.toInt())), scene = scene(), layers = layers)
        val plan = Layers3.plan(m)
        assertTrue(plan.of("B").dependent)
        assertNotEquals(0, plan.of("A").track)
        val px = render(m)
        assertEquals(0xFFFF0000.toInt(), px[50 * 200 + 100]) // tabanın üstünde kırmızı
        assertEquals(white, px[50 * 200 + 160]) // tabanın dışında görünmez
        // Kırpma kapalıyken her yerde
        val open = render(m.copy(layers = listOf(Layer3("A", "A"), Layer3("B", "B"))))
        assertEquals(0xFFFF0000.toInt(), open[50 * 200 + 160])
    }

    @Test
    fun layerMaskHidesWhereTheMaskDraws() {
        val layers = listOf(Layer3("A", "A", mask = "M"), Layer3("M", "Maske", isMask = true))
        val m = Model3D("m", "M", emptyList(), listOf(stroke("s1", -2f, 2f, "A"), stroke("s2", 0.5f, 2f, "M", 0xFFFF0000.toInt())), scene = scene(), layers = layers)
        val px = render(m)
        assertEquals(0xFF000000.toInt(), px[50 * 200 + 60] or 0xFF000000.toInt()) // maskesiz yerde görünür
        assertTrue((px[50 * 200 + 60] and 0xFFFFFF) < 0x303030)
        assertEquals(white, px[50 * 200 + 160]) // maskenin çizdiği yerde gizli; maske kendisi görünmez
        // Maske katmanı gizlenince maske kalkar
        val off = render(m.copy(layers = listOf(Layer3("A", "A", mask = "M"), Layer3("M", "Maske", isMask = true, visible = false))).visibleLayers())
        assertTrue((off[50 * 200 + 160] and 0xFFFFFF) < 0x303030)
    }

    @Test
    fun groupsPassVisibilityOpacityAndBlend() {
        val g = Layer3("G", "Grup", isGroup = true, opacity = 0.5f, blend = Layer3.BLEND_MULTIPLY)
        val a = Layer3("A", "A", parent = "G", opacity = 0.5f)
        val m = Model3D("m", "M", emptyList(), listOf(stroke("s1", -1f, 1f, "A")), scene = scene(), layers = listOf(a, g))
        assertEquals(0.25f, m.layerOpacity("A"), 1e-6f)
        assertEquals(Layer3.BLEND_MULTIPLY, m.blendOf("A"))
        assertEquals(listOf("A", "G"), m.layerChain("A").map { it.id })
        assertFalse(m.layerHidden("A"))
        val hidden = m.copy(layers = listOf(a, g.copy(visible = false)))
        assertTrue(hidden.layerHidden("A"))
        assertTrue(hidden.visibleLayers().strokes.isEmpty())
        assertTrue(m.copy(layers = listOf(a, g.copy(locked = true))).layerLocked("A"))
        assertEquals(0.25f, m.visibleLayers().strokes.single().opacity, 1e-6f)
        // Döngülü üst bağ sonsuz döngüye girmez
        val loop = m.copy(layers = listOf(a.copy(parent = "G"), g.copy(parent = "A")))
        assertTrue(loop.layerChain("A").size <= 2)
    }

    @Test
    fun codecKeepsGroupsMasksAndFloor() {
        val layers = listOf(
            Layer3("A", "A", parent = "G", mask = "M", blend = Layer3.BLEND_LUMINOSITY), Layer3("M", "Mk", isMask = true),
            Layer3("B", "B", clip = true), Layer3("G", "G", isGroup = true),
        )
        val m = Model3D("m", "M", emptyList(), listOf(stroke("s1", -1f, 1f, "A")), scene = SceneSettings(floorGrid = true), layers = layers)
        val back = Model3DCodec.decode(Model3DCodec.encode(m))
        assertEquals(layers, back.layers)
        assertTrue(back.scene.floorGrid)
        // Eski alanlar yokken bölüm yazılmaz
        val plain = m.copy(layers = listOf(Layer3("A", "A")), scene = SceneSettings())
        assertEquals(plain.layers, Model3DCodec.decode(Model3DCodec.encode(plain)).layers)
        assertFalse(Model3DCodec.decode(Model3DCodec.encode(plain)).scene.floorGrid)
    }

    // ------------------------------------------------------------------------------------------ gölge, ortamlar, zemin

    private fun cube(layer: String) = Part("c", "Küp", Primitives.cube(), null, V3(0f, 0.5f, 0f), V3.ZERO, V3(1f, 1f, 1f), Material(color = 0xFF3080FF.toInt()), layer = layer)

    @Test
    fun screenLayerCastsNoShadow() {
        val cam = Camera3(30f, 35f, 0f, 1f, V3(0f, 0.5f, 0f))
        val v = View3.fit(Model3D("m", "M", listOf(cube("A"))), cam, 200, 200, 0.2f)
        fun shadowPixels(blend: Int): Int {
            val m = Model3D("m", "M", listOf(cube("A")), scene = SceneSettings(edges = false, ground = false, shadow = true, light = Light(35f, 55f)), layers = listOf(Layer3("A", "A", blend = blend)))
            val px = Renderer.render(m, v, RenderOptions(supersample = 1, ground = false, shadow = true, background = white)).color
            return px.count { c -> c != white && (c and 0xFF) == (c shr 16 and 0xFF) && (c and 0xFF) < 250 }
        }
        assertEquals(1f, Layers3.shadowFactor(Layer3.BLEND_MULTIPLY, 1f), 0f)
        assertEquals(0f, Layers3.shadowFactor(Layer3.BLEND_SCREEN, 1f), 0f)
        assertEquals(0.25f, Layers3.shadowFactor(Layer3.BLEND_OVERLAY, 0.5f), 1e-6f)
        val normal = shadowPixels(Layer3.BLEND_NORMAL)
        assertTrue("gölge var: $normal", normal > 50)
        assertEquals(0, shadowPixels(Layer3.BLEND_SCREEN))
    }

    @Test
    fun elevenEnvironmentsAndFloor() {
        assertEquals(11, Lighting3.PRESETS.size)
        assertEquals(11, Lighting3.PRESETS.map { it.id }.toSet().size)
        for (id in listOf("golden", "moonlight", "neon", "rim", "candle")) assertNotNull(Lighting3.preset(id))
        val cam = Camera3(30f, 25f, 0f, 1f, V3(0f, 0.5f, 0f))
        val m = Model3D("m", "M", listOf(cube("A")), scene = SceneSettings(edges = false, ground = true, shadow = false, floorGrid = true), layers = listOf(Layer3("A", "A")))
        val v = View3.fit(m, cam, 200, 200, 0.3f)
        val px = Renderer.render(m, v, RenderOptions(supersample = 1, shadow = false, background = white)).color
        val floor = Renderer.floorColor(m, v)
        // Zeminin bir kısmı (küpün altında, ızgara çizgileri arasında) zemin rengi
        val n = px.count { it == floor }
        assertTrue("zemin pikselleri: $n", n > 500)
        val noFloor = Renderer.render(m.copy(scene = m.scene.copy(floorGrid = false)), v, RenderOptions(supersample = 1, shadow = false, background = white)).color
        assertEquals(0, noFloor.count { it == floor })
    }

    // ------------------------------------------------------------------------------------------ GLB ışıkları ve TIFF

    @Test
    fun glbCarriesPunctualLights() {
        val m = Model3D("m", "M", listOf(cube("A")), scene = SceneSettings(light = Light(90f, 0f, 1f), lights = listOf(Light(0f, 90f, 0.5f, 0f, 0xFFFF0000.toInt()))))
        val glb = Gltf3.write(m)
        val bb = ByteBuffer.wrap(glb).order(ByteOrder.LITTLE_ENDIAN)
        val jsonLen = bb.getInt(12)
        val root = Json.parseToJsonElement(String(glb, 20, jsonLen, Charsets.UTF_8)).jsonObject
        assertTrue(root["extensionsUsed"]!!.jsonArray.any { it.jsonPrimitive.content == "KHR_lights_punctual" })
        val lights = (root["extensions"] as JsonObject)["KHR_lights_punctual"]!!.jsonObject["lights"]!!.jsonArray
        assertEquals(2, lights.size)
        assertEquals("directional", lights[0].jsonObject["type"]!!.jsonPrimitive.content)
        val lightNodes = root["nodes"]!!.jsonArray.filter { it.jsonObject["extensions"] != null }
        assertEquals(2, lightNodes.size)
        // Ana ışık +X'ten geliyor: düğümün +Z ekseni (1, 0, 0)'a döner
        val q = Gltf3.rotationZTo(Light(90f, 0f).direction)
        val z = rotate(q, floatArrayOf(0f, 0f, 1f))
        assertArrayEquals(floatArrayOf(1f, 0f, 0f), z, 1e-4f)
        val up = rotate(Gltf3.rotationZTo(V3(0f, 1f, 0f)), floatArrayOf(0f, 0f, 1f))
        assertArrayEquals(floatArrayOf(0f, 1f, 0f), up, 1e-4f)
        // İçe aktarma ışık düğümlerini yok sayar
        assertEquals(1, Gltf3.read(glb)!!.parts.size)
    }

    private fun rotate(q: List<Float>, v: FloatArray): FloatArray {
        val (x, y, z, w) = q
        val tx = 2f * (y * v[2] - z * v[1]); val ty = 2f * (z * v[0] - x * v[2]); val tz = 2f * (x * v[1] - y * v[0])
        return floatArrayOf(v[0] + w * tx + (y * tz - z * ty), v[1] + w * ty + (z * tx - x * tz), v[2] + w * tz + (x * ty - y * tx))
    }

    @Test
    fun tiffLayout() {
        val px = intArrayOf(0x80FF0000.toInt(), 0xFF00FF00.toInt(), 0x000000FF, white, 0xFF123456.toInt(), 0x7F654321)
        val t = TiffWriter.encode(px, 3, 2)
        val b = ByteBuffer.wrap(t).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals('I'.code.toByte(), t[0]); assertEquals(42, b.getShort(2).toInt()); assertEquals(8, b.getInt(4))
        assertEquals(12, b.getShort(8).toInt())
        fun tag(id: Int): Int {
            for (i in 0 until 12) {
                val o = 10 + i * 12
                if (b.getShort(o).toInt() == id) return if (b.getShort(o + 2).toInt() == 3 && b.getInt(o + 4) == 1) b.getShort(o + 8).toInt() else b.getInt(o + 8)
            }
            error("etiket yok: $id")
        }
        assertEquals(3, tag(256)); assertEquals(2, tag(257)); assertEquals(4, tag(277)); assertEquals(2, tag(338))
        val off = tag(273)
        assertEquals(3 * 2 * 4, tag(279))
        assertEquals(t.size, off + 24)
        // İlk piksel R G B A
        assertArrayEquals(byteArrayOf(0xFF.toByte(), 0, 0, 0x80.toByte()), t.copyOfRange(off, off + 4))
        assertArrayEquals(byteArrayOf(0x12, 0x34, 0x56, 0xFF.toByte()), t.copyOfRange(off + 16, off + 20))
    }

    @Test
    fun videoFormats() {
        val h = VideoSpec(format = VideoSpec.FORMAT_HEVC)
        assertTrue(h.hevc); assertEquals("mp4", h.extension); assertFalse(h.transparentBackground)
        val p = VideoSpec(format = VideoSpec.FORMAT_PNGS, transparent = true)
        assertTrue(p.pngSequence); assertEquals("zip", p.extension); assertEquals("application/zip", p.mime); assertTrue(p.transparentBackground)
        assertNull(null)
        // GIF seçiliyken biçim yok sayılır
        assertFalse(VideoSpec(gif = true, format = VideoSpec.FORMAT_PNGS).pngSequence)
    }
}
