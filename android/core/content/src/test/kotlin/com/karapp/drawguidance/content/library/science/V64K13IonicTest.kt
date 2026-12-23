package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Equation
import com.karapp.drawguidance.content.library.science.chem.Ionic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K13 (fen planı Madde 6 kalanı): iyonik ve net iyonik denklem, formül + molekül görünümü. iOS eşi `V64K13IonicTests`. */
class V64K13IonicTest {
    private fun side(l: List<Ionic.Term>) = l.joinToString(" + ") { (if (it.coef == 1) "" else "${it.coef}") + it.pretty() + (it.state?.let { s -> "($s)" } ?: "") }
    private fun ion(t: String) = Ionic.of(Equation.solve(t))
    private fun net(t: String) = ion(t)!!.let { side(it.netLeft) + " → " + side(it.netRight) }

    @Test
    fun netIonicEquationsMatchTextbooks() {
        for ((t, want) in listOf(
            "AgNO3(aq) + NaCl(aq) -> AgCl(s) + NaNO3(aq)" to "Ag⁺(aq) + Cl⁻(aq) → AgCl(s)",
            "AgNO3 + NaCl -> AgCl + NaNO3" to "Ag⁺(aq) + Cl⁻(aq) → AgCl(s)",
            "HCl + NaOH -> NaCl + H2O" to "H⁺(aq) + OH⁻(aq) → H₂O(l)",
            "H2SO4 + NaOH -> Na2SO4 + H2O" to "H⁺(aq) + OH⁻(aq) → H₂O(l)",
            "BaCl2 + Na2SO4 -> BaSO4 + NaCl" to "Ba²⁺(aq) + SO₄²⁻(aq) → BaSO₄(s)",
            "Pb(NO3)2 + KI -> PbI2 + KNO3" to "Pb²⁺(aq) + 2I⁻(aq) → PbI₂(s)",
            "Zn + HCl -> ZnCl2 + H2" to "Zn(s) + 2H⁺(aq) → Zn²⁺(aq) + H₂(g)",
            "Cu + AgNO3 -> Cu(NO3)2 + Ag" to "Cu(s) + 2Ag⁺(aq) → Cu²⁺(aq) + 2Ag(s)",
            "CaCO3 + HCl -> CaCl2 + H2O + CO2" to "CaCO₃(s) + 2H⁺(aq) → Ca²⁺(aq) + H₂O(l) + CO₂(g)",
            "NaHCO3 + HCl -> NaCl + H2O + CO2" to "HCO₃⁻(aq) + H⁺(aq) → H₂O(l) + CO₂(g)",
            "FeCl3 + NaOH -> Fe(OH)3 + NaCl" to "Fe³⁺(aq) + 3OH⁻(aq) → Fe(OH)₃(s)",
            "(NH4)2CO3 + CaCl2 -> CaCO3 + NH4Cl" to "CO₃²⁻(aq) + Ca²⁺(aq) → CaCO₃(s)",
            "Na + H2O -> NaOH + H2" to "2Na(s) + 2H₂O(l) → 2Na⁺(aq) + 2OH⁻(aq) + H₂(g)",
            // zayıf asit molekül olarak kalır
            "CH3COOH + NaOH -> CH3COONa + H2O" to "CH₃COOH(aq) + OH⁻(aq) → CH₃COO⁻(aq) + H₂O(l)",
            "Ba(OH)2 + H2SO4 -> BaSO4 + H2O" to "Ba²⁺(aq) + 2OH⁻(aq) + 2H⁺(aq) + SO₄²⁻(aq) → BaSO₄(s) + 2H₂O(l)",
        )) assertEquals(t, want, net(t))
    }

    @Test
    fun chargeAndMassAreConserved() {
        for (t in listOf("Al + CuSO4 -> Al2(SO4)3 + Cu", "Na3PO4 + CaCl2 -> Ca3(PO4)2 + NaCl", "K2CrO4 + Pb(NO3)2 -> PbCrO4 + KNO3", "Mg + HCl -> MgCl2 + H2", "Fe2(SO4)3 + KOH -> Fe(OH)3 + K2SO4")) {
            val i = ion(t)!!
            for ((a, b) in listOf(i.left to i.right, i.netLeft to i.netRight)) {
                assertEquals("$t yük", a.sumOf { it.coef * it.charge }, b.sumOf { it.coef * it.charge })
                fun atoms(l: List<Ionic.Term>): Map<String, Int> { val m = sortedMapOf<String, Int>(); for (x in l) for ((e, n) in Equation.countAtoms(x.formula)) m[e] = (m[e] ?: 0) + n * x.coef; return m }
                assertEquals("$t kütle", atoms(a), atoms(b))
            }
        }
    }

    @Test
    fun spectatorsStatesAndNoReaction() {
        val i = ion("AgNO3 + NaCl -> AgCl + NaNO3")!!
        assertEquals(setOf("NO₃⁻", "Na⁺"), i.spectators.map { it.pretty() }.toSet()); assertTrue(i.assumed)
        assertFalse(ion("AgNO3(aq) + NaCl(aq) -> AgCl(s) + NaNO3(aq)")!!.assumed)
        assertTrue(ion("NaCl + KNO3 -> NaNO3 + KCl")!!.noReaction)
        // suda iyonlaşan madde yoksa iyonik gösterim yoktur
        for (t in listOf("CH4 + O2 -> CO2 + H2O", "Na + Cl2 -> NaCl", "KClO3 -> KCl + O2", "CaCO3 -> CaO + CO2", "N2 + H2 <=> NH3")) assertNull(t, ion(t))
    }

    private val m = EquationModel
    private fun raw(t: String, view: String) = (m.apply(mapOf("view" to view), t) as ParamApply.Ok).params

    @Test
    fun viewsAndNotes() {
        fun ch(t: String) = m.choicesFor(m.def("view")!!, m.values(mapOf("equation" to t)))
        assertEquals(listOf("eq_formulas", "eq_structures"), ch("CH4 + O2 -> CO2 + H2O"))
        assertEquals(4, ch("AgNO3 + NaCl -> AgCl + NaNO3").size)
        val net = m.paths(raw("AgNO3 + NaCl -> AgCl + NaNO3", "eq_net"))
        assertEquals(listOf("Ag⁺", "Cl⁻", "AgCl"), net.filter { it.tag == "species" }.map { it.label })
        assertTrue(net.first { it.tag == "atoms" }.label!!.startsWith("seyirci iyonlar: "))
        val full = m.paths(raw("AgNO3 + NaCl -> AgCl + NaNO3", "eq_ionic")).filter { it.tag == "species" }
        assertEquals(7, full.size); assertEquals("seyirci iyonlar gri", 4, full.count { it.stroke == "#9E9E9E" })
        fun notes(t: String, v: String) = m.notes(m.values(raw(t, v)))
        assertEquals(listOf("EQ_STATES_ASSUMED"), notes("AgNO3 + NaCl -> AgCl + NaNO3", "eq_net"))
        assertEquals(listOf("EQ_NOT_IONIC"), notes("CH4 + O2 -> CO2 + H2O", "eq_net"))
        assertEquals(emptyList<String>(), notes("CH4 + O2 -> CO2 + H2O", "eq_formulas"))
        // molekül görünümü: CH4 5, O2 2, CO2 3, H2O 3 atom
        assertEquals(13, m.paths(raw("CH4 + O2 -> CO2 + H2O", "eq_structures")).count { it.tag?.startsWith("atom:") == true })
    }

    @Test
    fun drawsInsideTheBoxAndPreview() {
        val eq = listOf("CH4 + O2 -> CO2 + H2O", "AgNO3 + NaCl -> AgCl + NaNO3", "CaCO3 + HCl -> CaCl2 + H2O + CO2", "KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O", "C6H12O6 + O2 -> CO2 + H2O", "N2 + H2 <=> NH3", "NaCl + KNO3 -> NaNO3 + KCl", "Fe + O2 -> Fe2O3")
        val views = listOf("eq_formulas", "eq_structures", "eq_ionic", "eq_net")
        for (t in eq) for (v in views) for (p in m.paths(raw(t, v))) for (q in p.points) assertTrue("$t $v ${p.tag} ${q.x},${q.y}", q.x in -0.02f..1.02f && q.y in -0.02f..1.02f)
        val P = com.karapp.drawguidance.content.Preview
        if (P.dir == null) return
        java.io.File(P.dir, "eq-android.txt").bufferedWriter().use { o -> for (t in eq) for (v in views) for (p in m.paths(raw(t, v)))
            o.write("$t|$v|${p.tag ?: ""}|${p.label ?: ""}|" + p.points.joinToString(" ") { "%.3f,%.3f".format(java.util.Locale.ROOT, it.x, it.y) } + "\n") }
        val cw = 720; val ch = 240
        val img = java.awt.image.BufferedImage(cw * 4, ch * eq.size, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, img.width, img.height)
        eq.forEachIndexed { r, t -> views.forEachIndexed { c, v -> P.draw(g, m.paths(raw(t, v)), c * cw + 5f, r * ch + 5f, cw - 10f, ch - 10f) } }
        P.write(img, "v64-denklem")
    }
}
