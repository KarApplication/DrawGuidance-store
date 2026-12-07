package com.karapp.drawguidance

import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TimeLapse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 K14c zaman atlamalı kayıt planı (Swift `V59K14cTests` ile aynı beklentiler). */
class V59K14cTimeLapseTest {
    private fun line(id: String, n: Int, type: BrushType = BrushType.INK_PEN) = Stroke(
        id, List(n) { StrokePoint(it.toFloat(), 0f) }, "#000000", type, 4f, 1f, 0,
    )

    @Test
    fun sizeKeepsRatioEvenAndNotLargerThanCanvas() {
        assertEquals(1080 to 608, TimeLapse.size(1920, 1080, TimeLapse.Options(maxSide = 1080)))
        assertEquals(720 to 404, TimeLapse.size(1920, 1081, TimeLapse.Options(maxSide = 720)))
        assertEquals("küçük tuval büyütülmez", 400 to 300, TimeLapse.size(400, 300, TimeLapse.Options()))
        assertEquals("tek kenar çift", 400 to 300, TimeLapse.size(401, 301, TimeLapse.Options()))
        assertEquals("GIF en çok 480", 480 to 270, TimeLapse.size(1920, 1080, TimeLapse.Options(format = TimeLapse.Format.GIF)))
        assertEquals(2 to 2, TimeLapse.size(0, 0, TimeLapse.Options()))
    }

    @Test
    fun frameCountIncludesHold() {
        val o = TimeLapse.Options(seconds = 10)
        assertEquals(300, TimeLapse.buildFrames(o))
        assertEquals(60, TimeLapse.holdFrames(o))
        assertEquals(360, TimeLapse.frameCount(o))
        val g = TimeLapse.Options(seconds = 5, format = TimeLapse.Format.GIF)
        assertEquals(12, g.fps)
        assertEquals(60 + 24, TimeLapse.frameCount(g))
    }

    @Test
    fun strokesGrowInOrderAndObjectsAppearWhole() {
        val strokes = listOf(line("a", 100), line("s", 2, BrushType.SHAPE), line("b", 100))
        assertTrue(TimeLapse.at(strokes, 0f).isEmpty())
        assertTrue("t=1 aynı liste", TimeLapse.at(strokes, 1f) === strokes)
        // Toplam pay 100 + 12 + 100 = 212; %60 (127): a ve şekil bitti, b'nin baştan 15 noktası
        val part = TimeLapse.at(strokes, 0.6f)
        assertEquals(listOf("a", "s", "b"), part.map { it.id })
        assertEquals(100, part[0].points.size)
        assertEquals(15, part[2].points.size)
        val early = TimeLapse.at(strokes, 0.25f)
        assertEquals(listOf("a"), early.map { it.id })
        assertEquals(53, early[0].points.size)
        // Şekil sırası gelince bütün olarak belirir (yarım şekil yok)
        val atShape = TimeLapse.at(strokes, 105f / 212f)
        assertEquals(listOf("a"), atShape.map { it.id })
        // İlerledikçe çizim hiç geri gitmez
        var last = 0
        for (i in 0..50) {
            val n = TimeLapse.at(strokes, i / 50f).sumOf { it.points.size }
            assertTrue(n >= last); last = n
        }
    }

    @Test
    fun longStrokeWeightIsCappedAndLastFrameIsComplete() {
        assertEquals(240, TimeLapse.weight(line("long", 5000)))
        assertEquals(12, TimeLapse.weight(line("img", 4, BrushType.IMAGE)))
        assertEquals("iki noktalık çizgi bütün belirir", 12, TimeLapse.weight(line("dot", 2)))
        val strokes = listOf(line("a", 30), line("b", 30))
        val o = TimeLapse.Options(seconds = 1)
        assertTrue(TimeLapse.frame(strokes, TimeLapse.buildFrames(o) - 1, o) === strokes)
        assertTrue("bekleme kareleri bitmiş resim", TimeLapse.frame(strokes, TimeLapse.frameCount(o) - 1, o) === strokes)
        assertTrue(TimeLapse.frame(strokes, 0, o).sumOf { it.points.size } < 60)
    }
}
