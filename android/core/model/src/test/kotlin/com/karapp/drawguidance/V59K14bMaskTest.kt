package com.karapp.drawguidance

import com.karapp.drawguidance.data.export.DxfWriter
import com.karapp.drawguidance.data.export.ExportDoc
import com.karapp.drawguidance.data.export.SvgWriter
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.local.V11Flatten
import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.LayerOps
import com.karapp.drawguidance.data.model.Layers
import com.karapp.drawguidance.data.model.ShapeSpec
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 K14b 2B katman maskesi: maske çizgileri, kayıt, eski sürüme indirme, birleştirme ve dışa aktarma. */
class V59K14bMaskTest {
    private val base = Layer.Default
    private val top = Layer("t", "Üst")
    private val layers = listOf(base, top)

    private fun line(id: String, color: String = "#000000", layer: String? = null, mask: Boolean = false, type: BrushType = BrushType.INK_PEN) = Stroke(
        id, listOf(StrokePoint(10f, 10f), StrokePoint(50f, 10f), StrokePoint(90f, 10f)), color, type, 12f, 1f, 0,
        layerId = layer, params = if (mask) BrushParams(layerMask = true) else null,
    )

    @Test
    fun maskHelpersSplitContentAndMask() {
        val strokes = listOf(line("a", layer = "t"), line("m", layer = "t", mask = true), line("b"))
        assertTrue(Layers.isMask(strokes[1]))
        assertEquals(listOf("a", "b"), Layers.content(strokes).map { it.id })
        val plain = listOf(line("a"))
        assertTrue("maske yoksa aynı liste", Layers.content(plain) === plain)
        assertEquals(setOf("t"), Layers.withMask(strokes, layers))
        assertEquals(setOf("t"), Layers.masked(strokes, layers))
        assertEquals("kapalı maske uygulanmaz", emptySet<String>(), Layers.masked(strokes, listOf(base, top.copy(maskOff = true))))
        assertEquals(setOf("t"), Layers.withMask(strokes, listOf(base, top.copy(maskOff = true))))
    }

    @Test
    fun maskValueIsLuminanceAndEraserReveals() {
        assertEquals(0f, Layers.maskValue(line("k", "#000000")), 1e-4f)
        assertEquals(1f, Layers.maskValue(line("w", "#FFFFFF")), 1e-4f)
        assertEquals(0.5f, Layers.maskValue(line("g", "#808080")), 0.01f)
        assertEquals("ARGB onaltılık", 1f, Layers.maskValue(line("w8", "#FFFFFFFF")), 1e-4f)
        assertEquals(1f, Layers.maskValue(line("e", "#000000", type = BrushType.ERASER)), 1e-4f)
        assertEquals("bozuk renk siyah sayılır", 0f, Layers.maskValue(line("x", "zz")), 1e-4f)
        val ink = Layers.maskInk(line("e", layer = "t", mask = true, type = BrushType.ERASER))
        assertFalse(Layers.isMask(ink))
        assertEquals(BrushType.MARKER, ink.brushType)
        assertNull(ink.layerId)
    }

    @Test
    fun markMaskTurnsNewBrushStrokesIntoMaskOfTarget() {
        val before = listOf(line("a", layer = "t"))
        val shape = line("s", type = BrushType.SHAPE).copy(shape = ShapeSpec("rect", emptyList()))
        val after = before + line("n", "#FFFFFF", layer = "t") + line("e", type = BrushType.ERASER, layer = "t") + shape
        val out = Layers.markMask(before, after, "t", layers)
        assertFalse("eski çizim değişmez", Layers.isMask(out[0]))
        assertTrue(Layers.isMask(out[1]) && out[1].layerId == "t")
        assertTrue("silgi maskeyi geri açar", Layers.isMask(out[2]))
        assertFalse("nesne maskeye girmez", Layers.isMask(out[3]))
        assertTrue("hedef yoksa liste aynı", Layers.markMask(before, after, null, layers) === after)
        assertTrue(Layers.markMask(before, after, "yok", layers) === after)
        // İlk katmanın maskesi kimliksiz (ilk katman) tutulur
        val first = Layers.markMask(emptyList(), listOf(line("n")), base.id, layers)
        assertTrue(Layers.isMask(first[0]) && first[0].layerId == null)
    }

    @Test
    fun dropMaskRemovesOnlyThatLayersMask() {
        val pages = listOf(listOf(line("a", layer = "t"), line("m", layer = "t", mask = true), line("m0", mask = true)), listOf(line("m2", layer = "t", mask = true)))
        val out = Layers.dropMask(pages, "t", layers)
        assertEquals(listOf("a", "m0"), out[0].map { it.id })
        assertTrue(out[1].isEmpty())
    }

    @Test
    fun codecKeepsMaskStrokesAndMaskOff() {
        val pages = listOf(listOf(line("a", layer = "t"), line("m", "#808080", layer = "t", mask = true)))
        val doc = ContentCodec.decodeDocument(ContentCodec.encodePages(pages, layers = listOf(base, top.copy(maskOff = true))))
        assertTrue(doc.layers[1].maskOff)
        assertFalse(doc.layers[0].maskOff)
        val m = doc.pages[0].first { it.id == "m" }
        assertTrue(Layers.isMask(m))
        assertEquals("t", m.layerId)
        assertTrue("maske V11 gerektirir", ContentCodec.requiresV11(doc))
        // Maskesiz belge maskOff=false okunur
        val plain = ContentCodec.decodeDocument(ContentCodec.encodePages(listOf(listOf(line("a"))), layers = layers))
        assertFalse(plain.layers.any { it.maskOff })
    }

    @Test
    fun downgradeDropsMaskStrokes() {
        val doc = ContentCodec.Document(listOf(listOf(line("a", layer = "t"), line("m", layer = "t", mask = true))), listOf(base, top.copy(maskOff = true)))
        val old = V11Flatten.downgrade(doc)
        assertEquals(listOf("a"), old.pages[0].map { it.id })
        assertFalse(old.layers[1].maskOff)
    }

    @Test
    fun mergeNeedsRasterForActiveMaskAndVectorDropsMasks() {
        val pages = listOf(listOf(line("a"), line("b", layer = "t"), line("m", layer = "t", mask = true)))
        assertTrue(LayerOps.needsRaster(layers, setOf(base.id, "t"), pages))
        assertFalse("kapalı maske resim gerektirmez", LayerOps.needsRaster(listOf(base, top.copy(maskOff = true)), setOf(base.id, "t"), pages))
        val (_, out) = LayerOps.mergeVector(listOf(base, top.copy(maskOff = true)), pages, setOf(base.id, "t"))
        assertEquals(listOf("a", "b"), out[0].map { it.id })
    }

    @Test
    fun exportersSkipOrRasterizeMasks() {
        val strokes = listOf(line("a", layer = "t"), line("m", layer = "t", mask = true))
        val dxf = DxfWriter.write(ExportDoc(100, 50, "#FFFFFF", layers, strokes))
        val dxfPlain = DxfWriter.write(ExportDoc(100, 50, "#FFFFFF", layers, strokes.take(1)))
        assertEquals("DXF maske çizgisini yazmaz", dxfPlain.text.length, dxf.text.length)
        var rasterized: List<Stroke>? = null
        SvgWriter.write(ExportDoc(100, 50, "#FFFFFF", layers, strokes)) { run -> rasterized = run; byteArrayOf(1) }
        assertEquals("maskeli katman maskesiyle tek resim", listOf("a", "m"), rasterized?.map { it.id })
        rasterized = null
        val svg = SvgWriter.write(ExportDoc(100, 50, "#FFFFFF", listOf(base, top.copy(maskOff = true)), strokes)) { run -> rasterized = run; byteArrayOf(1) }
        assertNull("kapalı maske atılır, çizgi vektör kalır", rasterized)
        assertTrue(svg.contains("<path") || svg.contains("<polyline"))
    }
}
