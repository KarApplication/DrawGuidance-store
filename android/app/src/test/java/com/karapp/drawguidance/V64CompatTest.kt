package com.karapp.drawguidance

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.model.*
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 eski ve bozuk tuvaller: bilinmeyen şekil/diyagram/yazı tipi yer tutucuyla açılır, hiçbir kayıt çökertmez. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class V64CompatTest {
    private fun box(l: Float, t: Float, r: Float, b: Float) = listOf(StrokePoint(l, t), StrokePoint(r, t), StrokePoint(r, b), StrokePoint(l, b))
    private fun el(id: String, type: BrushType, pts: List<StrokePoint> = box(50f, 50f, 250f, 200f)) = Stroke(id, pts, "#112233", type, 4f, 1f, 0)

    private fun render(vararg s: Stroke): Bitmap {
        val bmp = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp.asImageBitmap()), androidx.compose.ui.geometry.Size(300f, 300f)) {
            with(StrokeRenderer) { drawStrokeList(s.toList()) }
        }
        return bmp
    }
    private fun inked(b: Bitmap): Int { var n = 0; for (y in 0 until 300) for (x in 0 until 300) if (b.getPixel(x, y) ushr 24 > 60) n++; return n }

    @Test fun okunamayanSekilHamVerisiyleSaklanirVeYerTutucuCizilir() {
        val raw = "{\"kind\":\"eski.sekil\",\"subpaths\":\"bilinmeyen biçim\"}"
        val s = el("a", BrushType.SHAPE).copy(lost = raw)
        val back = ContentCodec.decode(ContentCodec.encode(listOf(s, el("b", BrushType.PENCIL))))
        assertEquals(2, back.size)
        assertNull(back[0].shape); assertEquals(raw, back[0].lost); assertTrue(Compat.isMissing(back[0]))
        // Yeniden kaydedilince özgün bilgi değişmez
        assertEquals(raw, ContentCodec.decode(ContentCodec.encode(back))[0].lost)
        assertTrue(inked(render(back[0])) > 100)
        assertEquals(1, Compat.missingCount(listOf(back)))
    }

    @Test fun bilinmeyenDiyagramTuruVeYaziTipiVarsayilanaDoner() {
        val raw = "{\"kind\":\"KALDIRILAN_TUR\",\"nodes\":[]}"
        val back = ContentCodec.decode(ContentCodec.encode(listOf(el("d", BrushType.DIAGRAM).copy(lost = raw))))[0]
        assertEquals(DiagramKind.FLOW, back.diagram?.kind)
        val t = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; coerceInputValues = true }
            .decodeFromString(TextSpec.serializer(), "{\"content\":\"Merhaba\",\"font\":\"ESKI_YAZI\"}")
        assertEquals(TextFont.SANS, t.font); assertEquals("Merhaba", t.content)
    }

    @Test fun geometrisiKayitliBilinmeyenSekilAynenCizilir() {
        val s = el("k", BrushType.SHAPE).copy(shape = ShapeSpec("artik.yok", listOf(SubPath(4, closed = true)), params = mapOf("x" to "1")))
        val back = ContentCodec.decode(ContentCodec.encode(listOf(s)))[0]
        assertFalse(Compat.isMissing(back)); assertEquals("artik.yok", back.shape!!.kind)
        assertTrue(inked(render(back)) > 100)
    }

    @Test fun bozukKayitKurtarilir() {
        val full = ContentCodec.encode((0 until 40).map { el("s$it", BrushType.PENCIL, List(30) { k -> StrokePoint(k * 3f + it, it * 2.37f) }) })
        // Her kesme noktasında: istisna yok, okunabilen kısım döner
        for (n in 0..full.size step 7) { val d = ContentCodec.decodeSafe(full.copyOf(n)); assertTrue(d.pages.isNotEmpty()) }
        val rnd = java.util.Random(5)
        repeat(400) { val b = full.clone(); repeat(3) { b[3 + rnd.nextInt(b.size - 3)] = rnd.nextInt(256).toByte() }; ContentCodec.decodeSafe(b) }
        val half = ContentCodec.decodeSafe(full.copyOf(full.size * 2 / 3))
        assertEquals(DocHealth.PARTIAL, half.health); assertTrue(half.pages[0].size in 1..39)
        val newer = full.clone().also { it[2] = 99 }
        assertEquals(DocHealth.NEWER, ContentCodec.decodeSafe(newer).health); assertFalse(DocHealth.NEWER.opens)
    }

    @Test fun sayiOlmayanDegerlerTemizlenir() {
        val s = el("n", BrushType.PENCIL, listOf(StrokePoint(10f, 10f), StrokePoint(Float.NaN, 20f), StrokePoint(30f, Float.POSITIVE_INFINITY))).copy(sizePx = Float.NaN, opacity = Float.NaN, colorHex = "bozuk")
        val c = ContentCodec.decode(ContentCodec.encode(listOf(s)))[0]
        assertTrue(c.points.all { it.x.isFinite() && it.y.isFinite() }); assertEquals(4f, c.sizePx); assertEquals(1f, c.opacity); assertEquals("#000000", c.colorHex)
        val ok = el("o", BrushType.PENCIL); assertSame(ok, Compat.clean(ok))
    }

    @Test fun eskiJsonListesindeOkunamayanTekCizimAtlanir() {
        val good = com.karapp.drawguidance.data.repository.encodeStrokes(listOf(el("x", BrushType.PENCIL)))
        val mixed = good.dropLast(1) + ",{\"id\":\"y\",\"brushType\":\"KALKAN_FIRCA\"}]"
        assertEquals(listOf("x"), com.karapp.drawguidance.data.repository.decodeStrokes(mixed).map { it.id })
    }

    @Test fun kaydiOlmayanResimdeYerTutucu() {
        com.karapp.drawguidance.data.images.CanvasImageCache.markMissing("yok")
        assertTrue(inked(render(el("i", BrushType.IMAGE).copy(assetId = "yok"))) > 100)
    }

    @Test fun cizimHatasiOtekiElemanlariEtkilemez() {
        // Kökte bozuk formül bilgisi olan ve olmayan elemanlar birlikte çizilir
        val bad = el("f", BrushType.FORMULA); val good = el("p", BrushType.PENCIL, listOf(StrokePoint(5f, 280f), StrokePoint(290f, 280f)))
        assertTrue(Compat.isMissing(bad))
        val b = render(bad, good)
        assertTrue((0 until 300).any { b.getPixel(150, it) ushr 24 > 60 && it > 270 })
    }
}
