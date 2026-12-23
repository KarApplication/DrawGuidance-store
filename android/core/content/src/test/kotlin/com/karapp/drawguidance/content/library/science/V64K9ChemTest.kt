package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.content.library.science.chem.ChemResult
import com.karapp.drawguidance.content.library.science.chem.Elements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K9 (fen planı Madde 1 ve Madde 2'nin ilk adımı): hatanın asıl nedeni, yeri ve önerisi; 118 element; sınır 120. */
class V64K9ChemTest {
    private fun err(t: String): ChemError = Chem.tryRead(t).second ?: error("hata bekleniyordu: $t")
    private fun ok(t: String): ChemResult = Chem.tryRead(t).first ?: error("okunmalıydı: $t → ${Chem.tryRead(t).second}")

    @Test
    fun allElementsKnown() {
        assertEquals(118, Elements.symbols.size)
        for (s in listOf("Hg", "Sn", "Pt", "Xe", "Og", "U")) assertNotNull(s, Elements[s])
        // Ksenon diflorür (Xe değerlik 2) çizilir; türetilmiş element uyarısı
        val xe = ok("F[Xe]F")
        assertTrue(ChemResult.Warning.APPROX_ELEMENT in xe.warnings)
    }

    @Test
    fun stereoMarksAreReadAndIgnored() {
        val r = ok("N[C@@H](C)C(=O)O")
        assertTrue("v64 K13: artık çizilir", ChemResult.Warning.STEREO_IGNORED !in r.warnings)
        assertTrue(ChemResult.Warning.STEREO_IGNORED !in ok("C/C=C/C").warnings)
        assertTrue(ChemResult.Warning.STEREO_IGNORED !in ok("CCO").warnings)
    }

    @Test
    fun atomLimitIs120() {
        ok("C".repeat(60))
        val e = err("C".repeat(130))
        assertEquals(ChemError.Code.TOO_LARGE, e.code)
        assertEquals("130/120", e.detail)
        assertTrue(ChemResult.Warning.LARGE in ok("C".repeat(70)).warnings)
    }

    @Test
    fun errorsSayWhereAndSuggest() {
        // Büyük yazılmış klor: "Cl" önerilir, yer CL
        val cl = err("CL4")
        assertEquals(ChemError.Code.UNKNOWN_SYMBOL, cl.code)
        assertEquals("Cl", cl.hint)
        assertEquals(0, cl.pos); assertEquals(2, cl.end)
        // Köşeli parantezsiz sodyum: "[Na]" önerilir
        val na = err("CCNa")
        assertEquals(ChemError.Code.UNSUPPORTED_ELEMENT, na.code)
        assertEquals("[Na]", na.hint); assertEquals(2, na.pos); assertEquals(4, na.end)
        // Köşeli parantezde element olmayan
        val xx = err("C[Xq]")
        assertEquals(ChemError.Code.UNKNOWN_SYMBOL, xx.code); assertEquals("Xq", xx.arg); assertEquals(2, xx.pos)
        // Değerlik: hangi atom, kaç bağ, izin verilen
        val v = err("C(C)(C)(C)(C)C")
        assertEquals(ChemError.Code.VALENCE, v.code); assertEquals(0, v.atom); assertEquals("5/4", v.detail)
        // Ad gibi yazılmış, tanınmayan: benzer adlar önerilir
        val n = err("etanoll")
        assertEquals(ChemError.Code.UNKNOWN_NAME, n.code)
        assertTrue(n.hint, n.hint.split('|').any { it.equals("Etanol", ignoreCase = true) })
        // Öneriler
        assertEquals(listOf("Co", "CO"), Elements.suggest("co"))
        assertEquals(listOf("Cl"), Elements.suggest("CL"))
    }

    @Test
    fun paramErrorCarriesChemDetail() {
        val model = Molecules.water
        val r = model.apply(null, "CCNa")
        assertTrue(r is ParamApply.Failed)
        val e = (r as ParamApply.Failed).error
        assertEquals(ParamError.Code.CHEMISTRY, e.code)
        assertEquals(ChemError.Code.UNSUPPORTED_ELEMENT, e.chem?.code)
        assertNull(Chem.tryRead("CCO").second)
    }
}
