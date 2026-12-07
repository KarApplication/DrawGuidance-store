package com.karapp.drawguidance

import com.karapp.drawguidance.data.model.BrushPresets2D
import com.karapp.drawguidance.data.model.BrushType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v59 K24 2B fırça ön ayarları: tablo geçerli, kimlikler tekil, iOS kopyası aynı. */
class V59K24PresetsTest {
    @Test
    fun tableIsValid() {
        val all = BrushPresets2D.all
        assertEquals(62, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        val counts = BrushPresets2D.Category.entries.associateWith { BrushPresets2D.of(it).size }
        assertEquals(mapOf(
            BrushPresets2D.Category.PENCILS to 12, BrushPresets2D.Category.INKING to 15, BrushPresets2D.Category.CALLIGRAPHY to 7,
            BrushPresets2D.Category.MARKERS to 9, BrushPresets2D.Category.PAINTING to 19,
        ), counts)
        all.forEach { p ->
            assertTrue(p.id, p.base != BrushType.ERASER && p.base != BrushType.IMAGE)
            assertTrue(p.id, p.size in 1f..200f && p.opacity in 0.05f..1f && p.flow in 0.05f..1f && p.strength in 0.1f..1f)
            assertEquals("v59_bp_${p.id}", p.nameKey)
        }
        assertEquals(BrushType.PENCIL, BrushPresets2D.byId("pencil_2b")?.base)
        assertEquals("builtin:charcoal", BrushPresets2D.byId("pencil_coarse")?.params?.grain?.textureId)
    }

    @Test
    fun iosCopyIsIdentical() {
        val ios = File("../../../ios/DrawGuidance/Resources/brush-presets-2d.json").takeIf { it.exists() }
            ?: File("../../ios/DrawGuidance/Resources/brush-presets-2d.json")
        assertTrue("iOS kopyası yok: ${ios.absolutePath}", ios.exists())
        assertEquals(BrushPresets2D.rawJson(), ios.readText())
    }

    @Test
    fun namesExistInEveryLanguage() {
        val res = File("../../app/src/main/res").takeIf { it.exists() } ?: File("../app/src/main/res")
        for (dir in listOf("values", "values-en", "values-ar", "values-hi", "values-ja", "values-kk", "values-ko", "values-ru", "values-zh")) {
            val text = File(res, "$dir/strings_v59.xml").readText()
            BrushPresets2D.all.forEach { assertTrue("$dir ${it.nameKey}", text.contains("name=\"${it.nameKey}\"")) }
            BrushPresets2D.Category.entries.forEach { assertTrue("$dir ${it.name}", text.contains("name=\"v59_bpc_${it.name}\"")) }
        }
    }
}
