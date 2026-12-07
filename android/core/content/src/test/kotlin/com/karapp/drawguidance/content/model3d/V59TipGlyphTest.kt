package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 madde 6 ve 7: fırça kategorileri, uç simgeleri ve gömülü örnek modeller. */
class V59TipGlyphTest {

    @Test
    fun everyPresetInExactlyOneCategory() {
        val all = BrushStyle3.PRESETS.map { it.preset }
        val cats = BrushCategories3.ALL.flatMap { it.presets }
        assertEquals(all.toSet(), cats.toSet())
        assertEquals(cats.size, cats.toSet().size)
        assertEquals("pencil", BrushCategories3.of(BrushStyle3.GRAPHITE).id)
        assertEquals("effect", BrushCategories3.of(BrushStyle3.STARS).id)
        assertEquals("pencil", BrushCategories3.of("yok").id)
    }

    @Test
    fun rngMatchesSwift() {
        // Swift TipGlyphs.Rng aynı diziyi üretir (iki platformda aynı simge)
        val r = TipGlyphs.Rng(17)
        assertEquals(0.7356993f, r.next(), 1e-6f)
        assertEquals(0.5051374f, r.next(), 1e-6f)
        assertEquals(0.3700466f, r.next(), 1e-6f)
    }

    @Test
    fun everyKindDrawsInsideUnitSquare() {
        for (k in TipKind.entries) {
            val prims = TipGlyphs.primitives(TipGlyph(k, hardness = 0.5f, grain = 0.5f, wetEdge = true))
            assertTrue(k.name, prims.any { it !is TipPrim.Hole })
            for (p in prims) {
                val pts = when (p) {
                    is TipPrim.Ellipse -> listOf(p.cx, p.cy)
                    is TipPrim.Polygon -> p.points.toList()
                    is TipPrim.Line -> listOf(p.x0, p.y0, p.x1, p.y1)
                    is TipPrim.Ring -> listOf(p.cx, p.cy)
                    is TipPrim.Hole -> listOf(p.cx, p.cy)
                }
                assertTrue("$k $p", pts.all { it in -0.05f..1.05f })
            }
        }
    }

    @Test
    fun presetGlyphsDistinguishTips() {
        fun g(id: String) = TipGlyphs.forStyle3(BrushStyle3.preset(id))
        assertEquals(TipKind.NIB, g(BrushStyle3.CALLIGRAPHY).kind)
        assertEquals(TipKind.SPRAY, g(BrushStyle3.SPRAY).kind)
        assertEquals(TipKind.LEAF, g(BrushStyle3.LEAVES).kind)
        assertEquals(TipKind.STAR, g(BrushStyle3.STARS).kind)
        assertEquals(TipKind.BRISTLE, g(BrushStyle3.GOUACHE).kind)
        assertEquals(TipKind.FLAT, g(BrushStyle3.WIDE).kind)
        assertTrue(g(BrushStyle3.CHROME).metallic)
        assertTrue(g(BrushStyle3.WATERCOLOR).wetEdge)
        assertTrue(g(BrushStyle3.CHARCOAL).grain > 0.5f)
        assertTrue(g(BrushStyle3.PEN).grain == 0f && g(BrushStyle3.PEN).hardness == 1f)
    }

    @Test
    fun sampleModelsAreEmbeddedAndPlacedOnGround() {
        val cats = SampleModels3.categories()
        assertEquals(Catalog3D.categories, cats.map { it.first })
        assertTrue(cats.all { it.second.isNotEmpty() })
        var n = 0
        val placed = SampleModels3.place(Catalog3D.byId("draw.chair")!!.build().parts, V3(2f, 5f, -1f), { "p${n++}" }, "L2")
        assertTrue(placed.isNotEmpty())
        var box: Box3? = null
        placed.forEach { val b = ModelEdit.worldBounds(it); box = box?.union(b) ?: b }
        assertEquals(0f, box!!.min.y, 1e-3f)
        assertEquals(2f, box!!.center.x, 1e-3f)
        assertEquals(-1f, box!!.center.z, 1e-3f)
        assertTrue(placed.all { it.layer == "L2" && it.group == null && it.id.startsWith("p") })
    }
}
