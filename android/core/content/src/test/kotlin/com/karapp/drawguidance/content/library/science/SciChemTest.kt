package com.karapp.drawguidance.content.library.science

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K13 (kimya Madde 5 ve 8): yeni kimya şekillerinin hesapları ders kitabı değerleriyle. */
class SciChemTest {
    private fun ParamModel.d(s: String, vararg p: Pair<String, Any>) = derivedValues(p.associate { it.first to it.second.toString() })[s]!!
    private fun ParamModel.lab(vararg p: Pair<String, Any>) = label(values(p.associate { it.first to it.second.toString() }))
    private fun ParamModel.note(vararg p: Pair<String, Any>) = notes(values(p.associate { it.first to it.second.toString() }))

    @Test
    fun phases() {
        assertEquals(listOf("Katı", "Sıvı", "Gaz"), listOf(-20, 25, 150).map { StatesModel.lab("T" to it)[0] })
        // su: 1 atm'de 100 °C, üçlü noktanın altında süblimleşme
        for ((t, p, w) in listOf(Triple(99.0, 1.0, "Sıvı"), Triple(101.0, 1.0, "Gaz"), Triple(-5.0, 1.0, "Katı"), Triple(-20.0, 0.0002, "Gaz"), Triple(400.0, 300.0, "Süperkritik akışkan"), Triple(120.0, 1.5, "Gaz"), Triple(120.0, 2.5, "Sıvı"))) assertEquals("$t $p", w, PhaseDiagramModel.lab("T" to t, "P" to p)[0])
        assertEquals("S = 63,9 g/100 g", SolubilityModel.lab()[0]); assertEquals("Doymamış çözelti", SolubilityModel.lab("m" to 50)[1])
    }

    @Test
    fun amounts() {
        assertEquals(1.001, SolutionModel.d("C₁"), 1e-3); assertEquals(SolutionModel.d("C₁") / 2, SolutionModel.d("C₂"), 1e-9); assertEquals(44.8, MoleModel.d("V"), 1e-9)
        assertEquals(listOf("1A + 3B → 2C", "nC = 4 mol; A: 1 mol; B: 0 mol", "Sınırlayıcı: B"), LimitingModel.lab()); assertEquals("Artan madde yok", LimitingModel.lab("nB" to 9)[2])
        assertTrue(SubshellModel.lab()[0].trim() == "1s² 2s² 2p⁶ 3s² 3p⁶ 3d⁶ 4s²"); assertTrue("Cr", SubshellModel.lab("Z" to 24)[0].contains("3d⁵ 4s¹")); assertTrue("Cu", SubshellModel.lab("Z" to 29)[0].contains("3d¹⁰ 4s¹"))
    }

    @Test
    fun ratesAndEquilibrium() {
        assertTrue(RateModel.lab()[1].contains("t½ = 6,93")); assertTrue("10 K'de iki kat kuralı", RateModel.lab("kind" to "rate_temp")[1].endsWith("1,93"))
        assertTrue(EnergyDiagramModel.lab()[1].contains("Ea′ = 130")); assertEquals(listOf("EA_BELOW_DH"), EnergyDiagramModel.note("dH" to 100)); assertTrue(MaxwellModel.lab()[0].startsWith("E > Ea: 4,56 %"))
        val shift = mapOf("eq_add_n2" to "→", "eq_add_nh3" to "←", "eq_heat" to "←", "eq_cool" to "→", "eq_compress" to "→", "eq_expand" to "←", "eq_catalyst" to "kaymaz")
        for ((k, s) in shift) assertTrue(k, EquilibriumModel.lab("kind" to k)[2].endsWith(s))
        assertTrue(CollisionTheoryModel.lab()[0].startsWith("Etkin")); assertTrue(CollisionTheoryModel.lab("E" to 30)[0].startsWith("Enerji yetersiz"))
    }

    @Test
    fun acidsAndBases() {
        assertEquals("Ve = 25 mL; pH = 1,95; pH(Ve) = 7", TitrationCurveModel.lab()[1])
        // zayıf asit: yarı eşdeğerlikte pH = pKa; eşdeğerlikte bazik (8,73)
        assertTrue(TitrationCurveModel.lab("kind" to "acid_weak", "Vb" to 12.5)[1].contains("pH = 4,76")); assertTrue(TitrationCurveModel.lab("kind" to "acid_weak")[1].endsWith("8,73"))
        assertEquals("Asidik", PhModel.lab()[2]); assertEquals(11.0, PhModel.d("pOH"), 1e-9); assertEquals("pH = 4,76", BufferModel.lab()[1]); assertEquals(listOf("BUFFER_EXCEEDED"), BufferModel.note("x" to 0.2))
    }

    @Test
    fun electrochemistryAndGases() {
        assertEquals("E = 1,1 V", GalvanicModel.lab()[1]); assertEquals("Zn → Zn²⁺ + 2e⁻;  Cu²⁺ + 2e⁻ → Cu", GalvanicModel.lab()[2]); assertTrue("gümüş solda katot", GalvanicModel.lab("a" to "metal_ag")[2].startsWith("Cu → Cu²⁺")); assertEquals(listOf("SAME_ELECTRODE"), GalvanicModel.note("b" to "metal_zn"))
        assertTrue("0,0592 V / 2 · log(10⁻²)", GalvanicModel.lab("cb" to 0.01)[1].contains("1,041"))
        assertTrue(ElectrolysisModel.lab()[2].startsWith("H₂: 0,418 L;  O₂: 0,209 L")); assertTrue(ActivityModel.lab()[1].startsWith("Tepkime olur")); assertTrue(ActivityModel.lab("a" to "metal_ag")[1].startsWith("Tepkime olmaz"))
        assertEquals("P₂ = 2 atm", GasLawsModel.lab()[1]); assertEquals("V₂ = 15 L", GasLawsModel.lab("kind" to "gas_charles")[1]); assertTrue("NH₃/HCl halkası", GasMixModel.lab("kind" to "mix_graham")[1].endsWith("1,465"))
    }

    @Test
    fun vesselsAreFilledByVolumeNotHeight() {
        fun top(kind: String, v: Int) = LabVesselModel.paths(mapOf("kind" to kind, "V" to "$v")).single { it.tag == "liquid" }.points.minOf { it.y }
        // silindirde yarı hacim yarı yükseklik; erlende dip geniş olduğundan daha alçakta
        val c = (0.9 / 1.1 - top("vs_cylinder", 50)) / (0.9 / 1.1 - top("vs_cylinder", 100)); val e = (0.9 / 1.1 - top("vs_flask", 50)) / (0.9 / 1.1 - top("vs_flask", 100))
        assertEquals(0.5, c, 0.01); assertTrue("$e", e < 0.35)
    }
}
