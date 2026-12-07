package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v59 C7 tek örnek çizim ("Büyü köşesi"): katmanlar, simetri grupları, ışık stüdyosu, kayıt ve iOS verisi.
 * iOS verisini yeniden üretmek: `DG_EXPORT_EXAMPLE=1 ./gradlew :core:content:test --tests '*V59ExampleTest*'`.
 * Görüntüsünü bakmak için: `DG_RENDER_EXAMPLE=/tmp/ornek.png` ile aynı komut.
 */
class V59ExampleTest {

    private val iosFile: File
        get() {
            var dir: File? = File("").absoluteFile
            while (dir != null && !File(dir, "ios").isDirectory) dir = dir.parentFile
            return File(dir, "ios/DrawGuidance/Resources/Content/sketch3-example.d3")
        }

    @Test
    fun layersPartsAndStrokesAreConsistent() {
        val m = Sketch3Example.model("Örnek", mapOf(Sketch3Example.L_BASE to "Base"))
        assertEquals(Sketch3Example.LAYERS, m.layers.map { it.id })
        assertEquals("Base", m.layers.first().name)
        assertEquals("Örnek", m.name)
        assertEquals(Sketch3Example.ID, m.id)
        val ids = m.layers.map { it.id }.toSet()
        assertTrue(m.parts.size >= 40)
        assertTrue(m.strokes.size >= 80)
        assertTrue(m.parts.all { it.layer in ids } && m.strokes.all { it.layer in ids })
        // Her katmanda en az bir öğe
        for (l in ids) assertTrue(l, m.parts.any { it.layer == l } || m.strokes.any { it.layer == l })
        // Dairesel simetri grupları (bitki başları, alevler gibi) kopyalarıyla birlikte
        val groups = m.strokes.mapNotNull { it.sym }.groupingBy { it }.eachCount()
        assertTrue(groups.values.any { it == 5 } && groups.values.any { it == 12 })
        // Işık stüdyosu: iki ek ışık, pozlama, koyu arka plan; parlayan iksir ve cam şişeler
        assertEquals(2, m.scene.lights.size)
        assertTrue(Lighting3.studio(m.scene))
        assertTrue(m.parts.any { it.material.kind == MaterialKind.GLOW } && m.parts.count { it.material.kind == MaterialKind.GLASS } == 3)
        // v58 fırça ön ayarları kullanılıyor
        val presets = m.strokes.mapNotNull { s -> BrushStyle3.decode(s.style)?.preset }.toSet()
        assertTrue(presets.containsAll(listOf(BrushStyle3.GOUACHE, BrushStyle3.WATERCOLOR, BrushStyle3.CHARCOAL, BrushStyle3.GRAPHITE)))
    }

    @Test
    fun deterministicAndRoundTrips() {
        val a = Sketch3Example.encode()
        assertArrayEquals(a, Sketch3Example.encode())
        val back = Model3DCodec.decode(a)
        assertEquals(Sketch3Example.model().parts.size, back.parts.size)
        assertEquals(Sketch3Example.model().strokes.size, back.strokes.size)
        assertEquals(Sketch3Example.LAYERS, back.layers.map { it.id })
        assertEquals(2, back.scene.lights.size)
    }

    @Test
    fun rendersWithContentEverywhere() {
        val m = Sketch3Example.model()
        val w = 480; val h = 480
        val frame = Renderer.render(m.visibleLayers(), View3.fit(m, m.camera, w, h, 0.05f), RenderOptions(supersample = 1, background = m.scene.background))
        val bg = m.scene.background
        val drawn = frame.color.count { it != bg }
        assertTrue("çizili alan çok az: $drawn", drawn > w * h / 4)
        System.getenv("DG_RENDER_EXAMPLE")?.takeIf { it.isNotBlank() }?.let { out ->
            val only = System.getenv("DG_RENDER_LAYER")
            val shown = if (only.isNullOrBlank()) m else m.copy(layers = m.layers.map { it.copy(visible = it.id == only) })
            val big = Renderer.render(shown.visibleLayers(), View3.fit(m, m.camera.copy(yaw = (System.getenv("DG_RENDER_YAW") ?: "28").toFloat()), 900, 900, 0.05f), RenderOptions(supersample = 2, background = bg))
            File(out).writeBytes(PngWriter.encode(big.color, 900, 900))
        }
    }

    @Test
    fun iosBundleIsUpToDate() {
        val data = Sketch3Example.encode()
        if (System.getenv("DG_EXPORT_EXAMPLE") == "1") { iosFile.parentFile.mkdirs(); iosFile.writeBytes(data) }
        assertTrue("iOS örnek verisi yok: ${iosFile.path}", iosFile.isFile)
        assertArrayEquals("iOS örnek verisi eski; DG_EXPORT_EXAMPLE=1 ile yeniden üretin", data, iosFile.readBytes())
    }
}
