package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.Preview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** v64 K13 (F2) birim seçimi ve oklar, etiketler, değerler ayrı ayrı gizleme. iOS eşi `V64K13UnitsTests`. */
class V64K13UnitsTest {
    /** Kütüphanedeki bütün parametreli şekiller. */
    private val shapes: List<ParamModel> by lazy { com.karapp.drawguidance.content.library.ShapeLibrary.categories.flatMap { it.shapes }.mapNotNull { it.param }.distinctBy { it.id } }
    private fun model(id: String) = shapes.first { it.id == id }
    private fun u(vararg p: Pair<String, String>) = p.associate { Units.KEY + it.first to it.second }

    @Test
    fun textConversion() {
        assertEquals("L = 200 cm", Units.text(u("m" to "cm"), "L = 2 m")); assertEquals("20 m/s; 200 cm", Units.text(u("m" to "cm"), "20 m/s; 2 m")); assertEquals("v = 72 km/sa", Units.text(u("m/s" to "km/sa"), "v = 20 m/s"))
        assertEquals("310,2 K", Units.text(u("°C" to "K"), "37 °C").replace("310,15", "310,2")); assertEquals("ΔT = 20 K", Units.text(u("°C" to "K"), "ΔT = 20 °C")); assertEquals("98,6 °F", Units.text(u("°C" to "°F"), "37 °C"))
        assertEquals("F = 43,7 kgf", Units.text(u("N" to "kgf"), "F = 429 N")); assertEquals("8,2 N/m", Units.text(u("N" to "kN", "m" to "cm"), "8,2 N/m")); assertEquals("5·10³ m", Units.text(u("m" to "km"), "5·10³ m")); assertEquals("aynı", Units.text(u("m" to "cm"), "aynı"))
        assertEquals("−150 cm", Units.text(u("m" to "cm"), "−1,5 m")); assertEquals("geçersiz birim yok sayılır", "2 m", Units.text(u("m" to "parsek"), "2 m"))
    }

    /** Sarkaç: alan, formül satırı, yazılan değer ve çözüm adımı seçilen birimde; hesap değişmez. */
    @Test
    fun formulaUsesTheChosenUnit() {
        val m = model("sci.phys.pendulum"); val d = m.defs.first { it.unit == "m" }; val raw = m.withUnit(mapOf(d.key to "2"), "m", "cm")
        assertTrue(m.editText(raw), "${d.symbol} = 200" in m.editText(raw)); assertEquals(m.derivedValues(mapOf(d.key to "2")), m.derivedValues(raw))
        val r = m.apply(raw, "${d.symbol} = 150") as ParamApply.Ok; assertEquals("1.5", r.params[d.key]); assertEquals("simge kendi biriminde", "1", (m.apply(raw, "${d.symbol} = ${d.symbol} - 100") as ParamApply.Ok).params[d.key])
        val ms = m.withUnit(raw, "s", "ms"); val t = m.derived.first { it.unit == "s" }; val s = m.steps(m.values(ms)); assertTrue("$s", s.last().endsWith("ms") && s[s.size - 2].endsWith(" s"))
        val back = m.apply(ms, "${t.symbol} = 2000") as ParamApply.Ok; assertEquals(2.0, m.derivedValues(back.params).getValue(t.symbol), 1e-3)
        assertEquals("tabana dönünce kayıt temizlenir", mapOf(d.key to "2"), m.withUnit(raw, "m", "m"))
    }

    @Test
    fun hideArrowsNamesValues() {
        val m = model("sci.phys.free_body"); val all = m.hideableParts(null); assertTrue("${m.id} $all", 'a' in all && 'v' in all)
        val full = m.paths(null); var raw = m.toggleHidden(null, 'a'); assertTrue(m.paths(raw).size < full.size); raw = m.toggleHidden(raw, 'v'); assertEquals("av", raw[ParamValues.HIDE]); assertTrue(m.paths(raw).none { it.tag?.startsWith("formula") == true })
        raw = m.toggleHidden(m.toggleHidden(raw, 'a'), 'v'); assertFalse(ParamValues.HIDE in raw); assertEquals(full.size, m.paths(raw).size)
        assertEquals("molekülde yazılar şeklin kendisi", "", shapes.first { it.def("formula") != null }.hideableParts(null))
    }

    /** Bütün şekiller: her tür gizlenince ve her birimle çizim bozulmaz; seçilmemişken hiçbir şey değişmez. */
    @Test
    fun everyShapeSurvives() {
        val o = StringBuilder(); var units = 0
        for (m in shapes) {
            val base = m.paths(null); val h = m.hideableParts(null); if (h.isNotEmpty()) { val left = m.paths(mapOf(ParamValues.HIDE to h)); assertTrue(m.id, left.size < base.size); assertEquals(m.id, "", h.filter { it in m.hideableParts(mapOf(ParamValues.HIDE to h)) }.filter { it !in h }) }
            for (b in m.unitBases(null)) for (x in Units.options(b)) { units++; val raw = m.withUnit(null, b, x.name); val p = m.paths(raw); assertEquals("${m.id} $b", base.size, p.size); for (q in p) if (q.label != null) o.append("${m.id}|$b|${x.name}|${q.label}|" + String.format(Locale.ROOT, "%.3f,%.3f", q.points[0].x, q.points[0].y) + "\n"); o.append("${m.id}|$h|${m.editText(raw)}\n") }
        }
        assertTrue("$units", units > 200); Preview.dir?.let { java.io.File(it, "units.txt").writeText(o.toString()) }
    }
}
