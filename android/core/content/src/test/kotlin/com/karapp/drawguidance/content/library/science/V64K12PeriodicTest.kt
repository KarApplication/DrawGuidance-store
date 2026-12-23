package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K12 (fen planı Madde 5): tam periyodik tablo, vurgu, ısı haritası, elektron dizilimi. */
class V64K12PeriodicTest {
    @Test
    fun positionsBlocksAndConfigurations() {
        assertEquals(1 to 1, PeriodicTable.position(1)); assertEquals(18 to 1, PeriodicTable.position(2))
        assertEquals(13 to 2, PeriodicTable.position(5)); assertEquals(8 to 4, PeriodicTable.position(26))
        assertEquals(4 to 6, PeriodicTable.position(72)); assertEquals(0 to 6, PeriodicTable.position(57))
        assertEquals(18 to 7, PeriodicTable.position(118))
        assertEquals('s', PeriodicTable.block(2)); assertEquals('d', PeriodicTable.block(26)); assertEquals('f', PeriodicTable.block(92))
        assertEquals("1s¹", PeriodicTable.configuration(1))
        assertEquals("[Ne] 3s¹", PeriodicTable.configuration(11))
        assertEquals("[Ar] 3d⁶ 4s²", PeriodicTable.configuration(26))
        assertEquals("[Ar] 3d⁵ 4s¹", PeriodicTable.configuration(24))
        assertEquals("[Ar] 3d¹⁰ 4s¹", PeriodicTable.configuration(29))
        assertEquals("[Kr] 4d¹⁰", PeriodicTable.configuration(46))
        assertEquals("[Xe] 5d¹ 6s²", PeriodicTable.configuration(57))
        assertEquals("[Xe] 4f¹⁴ 5d¹⁰ 6s² 6p²", PeriodicTable.configuration(82))
        assertEquals(3.98, PeriodicTable.electronegativity(9), 1e-9)
        // 118 hücre üst üste binmez
        val cells = (1..118).map { PeriodicTableModel.cellAt(it) }
        assertEquals(118, cells.toSet().size)
    }

    @Test
    fun highlightAndLabel() {
        val all = PeriodicTableModel.paths(null).filter { it.tag?.startsWith("cell:") == true }
        assertEquals(118, all.size)
        assertTrue(all.all { it.alpha == 1f })
        val g2 = PeriodicTableModel.paths(mapOf("highlight" to "grup 2")).filter { it.tag?.startsWith("cell:") == true && it.alpha == 1f }
        assertEquals(listOf(4, 12, 20, 38, 56, 88), g2.map { it.tag!!.removePrefix("cell:").toInt() })
        assertEquals(30, PeriodicTableModel.paths(mapOf("highlight" to "f")).count { it.tag?.startsWith("cell:") == true && it.alpha == 1f })
        val fe = (PeriodicTableModel.apply(null, "demir") as ParamApply.Ok).params
        val label = PeriodicTableModel.paths(fe).filter { it.tag?.startsWith("formula") == true }.mapNotNull { it.label }
        assertTrue(label.toString(), label.any { it.startsWith("Fe") } && label.any { it.contains("[Ar] 3d⁶ 4s²") })
        assertTrue(PeriodicTableModel.apply(null, "grup 40") is ParamApply.Failed)
        // ısı haritası: flor en koyu kırmızı
        val f = PeriodicTableModel.paths(mapOf("color" to "en")).first { it.tag == "cell:9" }.fill
        assertEquals("#C62828", f)
    }
}

/** v64 K12 (Madde 5) iyon ve izotop girdisi: Bohr modelinde elektron ve nötron sayısı değişir. */
class V64K12IonTest {
    private fun ok(t: String) = (BohrAtomModel.apply(null, t) as ParamApply.Ok).params

    @Test
    fun ionsAndIsotopes() {
        val na = BohrAtomModel.values(ok("Na+"))
        assertEquals(listOf(2, 8), BohrAtomModel.ionShells(na))
        assertEquals("Na⁺: 2, 8", BohrAtomModel.label(na)[0])
        assertEquals(listOf(2, 8), BohrAtomModel.ionShells(BohrAtomModel.values(ok("O2-"))))
        assertEquals(listOf(2, 8, 13), BohrAtomModel.ionShells(BohrAtomModel.values(ok("Fe3+"))))
        val c14 = BohrAtomModel.values(ok("C-14"))
        assertEquals(14, BohrAtomModel.massNumber(c14))
        assertEquals("¹⁴C: 2, 4", BohrAtomModel.label(c14)[0])
        assertTrue(BohrAtomModel.paths(ok("C-14")).any { it.label == "8n" })
        assertEquals(235, BohrAtomModel.massNumber(BohrAtomModel.values(ok("²³⁵U"))))
        assertEquals("C-14", BohrAtomModel.editText(ok("C-14")))
        assertEquals("Fe3+", BohrAtomModel.editText(ok("Fe3+")))
        // sade element: yük ve izotop sıfırlanır
        assertEquals("Na: 2, 8, 1", BohrAtomModel.label(BohrAtomModel.values(ok("Na+") .let { (BohrAtomModel.apply(it, "Na") as ParamApply.Ok).params }))[0])
        assertTrue(BohrAtomModel.apply(null, "H2+") is ParamApply.Failed)
    }
}
