package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.content.library.science.chem.Equation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K11 (fen planı Madde 6): kimyasal denklem okuma, denkleştirme, denetim ve şekil. */
class V64K11EquationTest {
    private fun bal(t: String): String = Equation.trySolve(t).let { (r, e) -> r?.text() ?: error("$t → $e") }
    private fun err(t: String): ChemError = Equation.trySolve(t).second ?: error("hata bekleniyordu: $t")

    @Test
    fun balancesTextbookEquations() {
        assertEquals("CH4 + 2O2 -> CO2 + 2H2O", bal("CH4 + O2 -> CO2 + H2O"))
        assertEquals("2H2 + O2 -> 2H2O", bal("H2 + O2 -> H2O"))
        assertEquals("4Fe + 3O2 -> 2Fe2O3", bal("Fe + O2 → Fe2O3"))
        assertEquals("C3H8 + 5O2 -> 3CO2 + 4H2O", bal("C3H8+O2->CO2+H2O"))
        assertEquals("2KMnO4 + 16HCl -> 2KCl + 2MnCl2 + 5Cl2 + 8H2O", bal("KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O"))
        assertEquals("3Ca(OH)2 + 2H3PO4 -> Ca3(PO4)2 + 6H2O", bal("Ca(OH)2 + H3PO4 -> Ca3(PO4)2 + H2O"))
        assertEquals("N2 + 3H2 <=> 2NH3", bal("N2 + H2 <=> NH3"))
        assertEquals("CaCO3 ->[ısı] CaO + CO2", bal("CaCO3 ->[ısı] CaO + CO2"))
        // iyonlar ve yük korunumu
        assertEquals("Cu + 2Ag+ -> Cu^2+ + 2Ag", bal("Cu + Ag+ -> Cu^2+ + Ag"))
        assertEquals("Fe^3+ + e- -> Fe^2+", bal("Fe3+ + e- -> Fe2+"))
        // kristal suyu ve hal işaretleri
        assertEquals("CuSO4*5H2O(s) -> CuSO4(s) + 5H2O(g)".replace("*", "·"), bal("CuSO4·5H2O(s) -> CuSO4(s) + H2O(g)"))
    }

    @Test
    fun checksGivenCoefficients() {
        val ok = Equation.trySolve("2H2 + O2 -> 2H2O").first
        assertNotNull(ok); assertTrue(ok!!.userGiven)
        val e = err("H2 + O2 -> 2H2O")
        assertEquals(ChemError.Code.UNBALANCED, e.code)
        assertEquals("H", e.arg); assertEquals("2/4", e.detail)
        assertEquals("2H2 + O2 -> 2H2O", e.hint)
    }

    @Test
    fun explainsErrors() {
        assertEquals(ChemError.Code.NO_ARROW, err("H2 + O2").code)
        assertEquals(ChemError.Code.CANNOT_BALANCE, err("H2 -> O2").code)
        val x = err("Xq + O2 -> XqO")
        assertEquals(ChemError.Code.UNKNOWN_SYMBOL, x.code); assertEquals(0, x.pos)
        assertEquals(ChemError.Code.PARENTHESIS, err("Ca(OH2 -> CaO + H2O").code)
    }

    @Test
    fun shapeDrawsBalancedEquation() {
        val raw = (EquationModel.apply(null, "H2 + O2 -> H2O") as ParamApply.Ok).params
        val species = EquationModel.paths(raw).filter { it.tag == "species" }.mapNotNull { it.label }
        assertEquals(listOf("2H₂", "O₂", "2H₂O"), species)
        assertTrue(EquationModel.paths(raw).any { it.tag == "arrow" })
        val atoms = EquationModel.paths(raw).first { it.tag == "atoms" }.label!!
        assertTrue(atoms, atoms.contains("H: 4 = 4") && atoms.contains("O: 2 = 2"))
        val bad = EquationModel.apply(raw, "H2 + O2 -> 2H2O")
        assertTrue(bad is ParamApply.Failed)
        assertEquals(ChemError.Code.UNBALANCED, (bad as ParamApply.Failed).error.chem?.code)
        assertNull(EquationModel.paths(raw).firstOrNull { it.tag == "condition" })
    }
}
