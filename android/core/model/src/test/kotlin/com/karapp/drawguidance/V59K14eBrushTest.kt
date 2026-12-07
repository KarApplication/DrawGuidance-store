package com.karapp.drawguidance

import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.DualBrush
import com.karapp.drawguidance.data.model.PersonalBrushes2D
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TipShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** v59 K14e 2B çift fırça damgaları ve kişisel fırça kütüphanesi (iOS `V59K14eTests` aynı değerleri bekler). */
class V59K14eBrushTest {
    private val line = List(11) { StrokePoint(it * 10f, 0f) }

    @Test
    fun dualStampsAreDeterministicAndFollowThePath() {
        val spec = DualBrush(shape = TipShape.ROUND, size = 0.5f, spacing = 0.5f, scatter = 0f, count = 1, sizeJitter = 0f)
        val a = DualBrush.stamps(line, 20f, spec, DualBrush.seedOf("s1"))
        // Çap 10, aralık 5: 100 px'de 21 damga; saçılma yok: hepsi çizginin üstünde, yarıçap 5
        assertEquals(21, a.size)
        assertTrue(a.all { abs(it.y) < 1e-4f && abs(it.r - 5f) < 1e-4f })
        assertTrue(a.zipWithNext().all { (p, q) -> q.x > p.x - 2f })
        // Aynı tohum aynı dizi; farklı tohum farklı açılar
        assertEquals(a, DualBrush.stamps(line, 20f, spec, DualBrush.seedOf("s1")))
        val b = DualBrush.stamps(line, 20f, spec, DualBrush.seedOf("s2"))
        assertTrue(a.map { it.angle } != b.map { it.angle })
        // Saçılma: çizgiden en çok scatter·boyut/2 uzak
        val sc = DualBrush.stamps(line, 20f, spec.copy(scatter = 1f, count = 3), 7)
        assertEquals(63, sc.size)
        assertTrue(sc.all { abs(it.y) <= 10f + 1e-3f })
        assertTrue(sc.any { abs(it.y) > 2f })
        // Uzun çizgide damga sınırı
        val long = List(2001) { StrokePoint(it * 10f, 0f) }
        assertTrue(DualBrush.stamps(long, 4f, spec.copy(count = 4), 1).size <= DualBrush.MAX_STAMPS + 4)
        assertEquals(1, DualBrush.stamps(listOf(StrokePoint(3f, 4f)), 20f, spec, 1).size)
        assertTrue(DualBrush.stamps(emptyList(), 20f, spec, 1).isEmpty())
    }

    @Test
    fun dualKnownSequenceMatchesIos() {
        // iOS testiyle aynı sabit değerler (tohum 12345)
        val s = DualBrush.stamps(line, 20f, DualBrush(), 12345)
        assertEquals(34, s.size)
        val f = s.first()
        assertEquals(listOf(16, 222, 402, 16391), listOf(f.x, f.y, f.r, f.angle).map { Math.round(it * 100) })
        val c = DualBrush.circles(DualBrush.Stamp(0f, 0f, 10f, 90f), TipShape.CLOUD)
        assertEquals(3, c.size)
        assertEquals(-1f, c[0][0], 1e-4f); assertEquals(-4f, c[0][1], 1e-4f); assertEquals(5.5f, c[0][2], 1e-4f)
        assertEquals(DualBrush(size = 2f, spacing = 0.05f, scatter = 1.5f, count = 4, sizeJitter = 1f), DualBrush(size = 9f, spacing = 0f, scatter = 9f, count = 9, sizeJitter = 9f).normalized())
        assertEquals(6, DualBrush.SHAPES.size)
    }

    @Test
    fun personalLibrary() {
        val a = PersonalBrushes2D.Brush("a", "Gölge kalemi", BrushType.PENCIL, 12f, params = BrushParams(dual = DualBrush()))
        val b = PersonalBrushes2D.Brush("b", "Islak mürekkep", BrushType.INK_PEN, 6f)
        var list = PersonalBrushes2D.add(emptyList(), a)
        list = PersonalBrushes2D.add(list, b)
        assertEquals(listOf("b", "a"), list.map { it.id })
        // Aynı adla kaydedilen eskisinin yerine geçer
        list = PersonalBrushes2D.add(list, a.copy(id = "c", name = "gölge KALEMİ"))
        assertEquals(listOf("c", "b"), list.map { it.id })
        val round = PersonalBrushes2D.decode(PersonalBrushes2D.encode(list))
        assertEquals(list, round)
        assertEquals(DualBrush(), PersonalBrushes2D.decode(PersonalBrushes2D.encode(listOf(a)))[0].params?.dual)
        assertEquals(listOf("b"), PersonalBrushes2D.remove(list, "c").map { it.id })
        assertEquals("Yeni", PersonalBrushes2D.rename(list, "b", "  Yeni ")[1].name)
        assertEquals("Fırça", PersonalBrushes2D.cleanName("   ", "Fırça"))
        assertEquals(PersonalBrushes2D.MAX_NAME, PersonalBrushes2D.cleanName("x".repeat(99), "").length)
        assertTrue(PersonalBrushes2D.decode("bozuk").isEmpty())
        assertTrue(PersonalBrushes2D.matches("Islak Mürekkep", "murek"))
        assertTrue(PersonalBrushes2D.matches("Kaba kalem", "KABA"))
        assertTrue(PersonalBrushes2D.matches("Işık", "isik"))
        assertTrue(PersonalBrushes2D.matches("İnce uç", "ince"))
        assertFalse(PersonalBrushes2D.matches("Marker", "kalem"))
        assertTrue(PersonalBrushes2D.matches("Marker", "  "))
        var many = emptyList<PersonalBrushes2D.Brush>()
        repeat(70) { many = PersonalBrushes2D.add(many, b.copy(id = "$it", name = "F$it")) }
        assertEquals(PersonalBrushes2D.MAX, many.size)
        assertEquals("69", many.first().id)
        assertEquals(10f, hypot(6f, 8f), 1e-6f)
    }
}
