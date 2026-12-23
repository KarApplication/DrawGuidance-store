package com.karapp.drawguidance.content.library.science

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** v64 K13 (fen planı F3, F5, F8, F9): yeni fizik şekillerinin hesapları ders kitabı değerleriyle. */
class SciPhysicsTest {
    private fun ParamModel.d(s: String, vararg p: Pair<String, Any>) = derivedValues(p.associate { it.first to it.second.toString() })[s]!!
    private fun ParamModel.lab(vararg p: Pair<String, Any>) = label(values(p.associate { it.first to it.second.toString() }))
    private fun ParamModel.note(vararg p: Pair<String, Any>) = notes(values(p.associate { it.first to it.second.toString() }))
    private fun ParamModel.tag(t: String, vararg p: Pair<String, Any>) = paths(p.associate { it.first to it.second.toString() }).filter { it.tag == t }

    @Test
    fun mechanics() {
        // yatay atış: h = 20 m, v = 15 m/s, t = √(2h/g) = 2,02 s, R = 30,3 m
        assertEquals(2.0203, CliffShotModel.d("t"), 1e-3); assertEquals(30.305, CliffShotModel.d("R"), 1e-2)
        assertEquals(19.799, FreeFallModel.d("v"), 1e-3)
        assertEquals(45.0, RiverBoatModel.d("x"), 1e-9)
        assertEquals("sin α = va/vk ile sürüklenme olmaz", 0.0, RiverBoatModel.d("x", "a" to Math.toDegrees(Math.asin(0.75))), 1e-9)
        // esnek çarpışmada momentum ve enerji korunur; tam esnek olmayanda hızlar eşit
        assertEquals(0.0, CollisionModel.d("ΔE"), 1e-9); assertEquals(CollisionModel.d("u₁", "e" to 0), CollisionModel.d("u₂", "e" to 0), 1e-12)
        assertEquals(CollisionModel.d("p"), 2 * CollisionModel.d("u₁") + CollisionModel.d("u₂"), 1e-9); assertEquals(listOf("NO_COLLISION"), CollisionModel.note("v1" to -3))
        assertEquals(0.0, FrictionModel.d("a"), 1e-12); assertEquals((60 - 29.4) / 10, FrictionModel.d("a", "F" to 60), 1e-9)
        assertEquals(1.96, AtwoodModel.d("a"), 1e-9); assertEquals(23.52, AtwoodModel.d("T"), 1e-9)
        assertEquals((3 * 9.8 - 4 * 9.8 * 0.5) / 7, InclinePulleyModel.d("a"), 1e-9); assertEquals(listOf("NO_SLIDE"), InclinePulleyModel.note("mu" to 1))
        assertEquals(30.0, TackleModel.d("F"), 1e-9); assertEquals(5, TackleModel.tag("rope").size)
        assertEquals(200.0 / 3, SpringComboModel.d("k"), 1e-9); assertEquals(300.0, SpringComboModel.d("k", "kind" to "parallel"), 1e-9)
        assertEquals(1.2566, OscEnergyModel.d("T"), 1e-3)
        assertEquals(708.0, ElevatorModel.d("N"), 1e-9); assertEquals(0.0, ElevatorModel.d("N", "a" to -9.8), 1e-9)
        assertEquals(listOf("TOO_LOW"), EnergyRampModel.note("h2" to 25)); assertEquals(100.0, WorkGraphModel.d("W"), 1e-9)
        assertNull("dengede hareket yok", SeesawModel.motionPeriod(SeesawModel.values(null))); assertEquals(30.0, GearsModel.d("n₂"), 1e-9)
        assertTrue(SkaterModel.lab()[1].contains("ω₂ = 7,34"))
        assertTrue("Dünya–Ay 1,98·10²⁰ N", GravityModel.lab()[1].contains("1,98·10²⁰"))
        assertEquals("Mars: 687 gün", 687.0, KeplerModel.d("T", "a" to 1.524), 0.5)
        assertEquals("ISS", 92.4, SatelliteModel.d("T"), 0.2); assertEquals(11.18, SatelliteModel.d("vk"), 0.01)
    }

    @Test
    fun fluidsAndHeat() {
        assertEquals(1.2, BuoyancyModel.d("Vb"), 1e-9); assertEquals(BuoyancyModel.d("G"), BuoyancyModel.d("Fk"), 1e-9); assertTrue(BuoyancyModel.d("G", "rc" to 2000) > BuoyancyModel.d("Fk", "rc" to 2000))
        assertEquals(19600.0, LiquidPressureModel.d("P"), 1e-9); assertEquals(500.0, HydraulicModel.d("F₂"), 1e-9); assertEquals(76.0, BarometerModel.d("h"), 0.05); assertEquals(1500.0, BernoulliModel.d("ΔP"), 1e-9)
        assertEquals(80.0, TankOutflowModel.d("x"), 1e-9); assertEquals(16.0, VesselsModel.d("h₂"), 1e-9); assertEquals(44.0, CalorimetryModel.d("td"), 1e-9)
        assertEquals(1.0, GasPistonModel.d("P"), 0.002); assertEquals(33.4, HeatingCurveModel.d("Qe"), 1e-9); assertTrue(CarnotModel.lab()[1].startsWith("η = 40 %"))
        // izotermal iş: P₁V₁ ln(V₂/V₁) = 400 J · 0,916
        assertTrue(PvDiagramModel.lab()[1].startsWith("W = 366,5 J")); assertTrue(PvDiagramModel.lab("kind" to "pv_isochoric")[1].startsWith("W = 0 J"))
    }

    @Test
    fun circuits() {
        fun r(s: String) = ResistorNetModel.d("R", "net" to s)
        assertEquals(8.0, r("4 + (6 // 12)"), 1e-9); assertEquals(3.0, r("6 // 6"), 1e-9); assertEquals(2.0, r("(1+2) // 6"), 1e-9); assertEquals(10.5, r("10 + 1 // 1"), 1e-9); assertEquals(12.5, r("2,5 + 10Ω"), 1e-9)
        for (bad in listOf("", "4 +", "(4", "4)", "4 5", "a", "0", "+4", "1+1+1+1+1+1+1+1+1+1")) assertEquals(bad, if (bad.isEmpty()) emptyList<String>() else listOf("NET_SYNTAX"), ResistorNetModel.note("net" to bad))
        assertEquals(3, ResistorNetModel.tag("resistor").size)
        // Kirchhoff: düğümde ΣI = 0, halkalarda ΣV = 0
        val i1 = KirchhoffModel.d("I₁"); val i2 = KirchhoffModel.d("I₂"); val i3 = KirchhoffModel.d("I₃")
        assertEquals(i3, i1 + i2, 1e-12); assertEquals(12.0, 2 * i1 + 6 * i3, 1e-9); assertEquals(6.0, 3 * i2 + 6 * i3, 1e-9)
        assertEquals(1.0, CellsModel.d("I"), 1e-9); assertTrue(WheatstoneModel.lab()[1].startsWith("Uab = 0 V")); assertEquals(3.0, CapacitorsModel.d("C"), 1e-9); assertEquals(44.27, PlatesModel.d("C"), 0.01)
        assertEquals(1.0, RcModel.d("τ"), 1e-9); assertEquals(71.2, RlcModel.d("f₀"), 0.1); assertEquals("rezonansta Z = R", 20.0, RlcModel.d("Z", "f" to RlcModel.d("f₀")), 1e-6)
        assertEquals(219.9, AcModel.d("Ve"), 0.1); assertEquals(44.0, TransformerModel.d("V₂"), 1e-9); assertEquals(5.0, InductionModel.d("ε"), 1e-9); assertEquals(0.3995, CoulombModel.d("F"), 1e-3); assertEquals(listOf("FUSE_BLOWN"), HomeEnergyModel.note("P1" to 4000))
    }

    @Test
    fun logicGateTruthTables() {
        val want = mapOf("gate_and" to "0001", "gate_or" to "0111", "gate_nand" to "1110", "gate_nor" to "1000", "gate_xor" to "0110", "gate_not" to "1100")
        for ((g, t) in want) { val s = StringBuilder(); for (a in 0..1) for (b in 0..1) s.append(if (LogicGateModel.tag("out", "kind" to g, "a" to if (a == 1) "bit_a" else "", "b" to if (b == 1) "bit_b" else "").single().stroke == Sc.RED) 1 else 0); assertEquals(g, t, s.toString()) }
    }

    /** Artı yük, sayfaya giren alanda saat yönünün tersine; eksi yük saat yönünde döner. */
    @Test
    fun lorentzTurnsTheRightWay() {
        fun ang(q: String, t: Double): Double { val c = LorentzModel.tag("q", "q" to q, "__t" to t).single().points; val x = c.map { it.x }.average() * 1.2 - 0.6; val y = 0.62 - c.map { it.y }.average(); return Math.atan2(y, x) }
        fun turn(q: String): Double { val d = ang(q, 0.2) - ang(q, 0.1); return Math.atan2(Math.sin(d), Math.cos(d)) }
        assertTrue(turn("1.6") > 0); assertTrue(turn("-1.6") < 0)
    }

    @Test
    fun wavesOpticsModern() {
        assertTrue(HarmonicsModel.lab()[1].endsWith("f = 510 Hz")); assertTrue(HarmonicsModel.lab("kind" to "pipe_closed", "n" to 1)[1].endsWith("f = 85 Hz")); assertEquals(4, HarmonicsModel.tag("node").size)
        assertTrue(DopplerModel.lab()[1].startsWith("f′ = 708,3")); assertEquals(listOf("SHOCK_WAVE"), DopplerModel.note("vs" to 400))
        assertEquals("Δx = λL/d = 24 mm", "Δx = 24 mm", SlitModel.lab()[1]); assertEquals(37.5, PolarizerModel.d("I"), 1e-9)
        assertEquals(50.0 / 3, CurvedMirrorModel.d("di"), 1e-9); assertEquals(-50.0 / 7, CurvedMirrorModel.d("di", "kind" to "mir_convex"), 1e-9); assertEquals(listOf("IMAGE_INFINITE"), CurvedMirrorModel.note("d" to 10))
        assertEquals(listOf("Sanal, düz, büyük"), CurvedMirrorModel.lab("d" to 5).drop(2)); assertEquals(5.0, TelescopeModel.d("m"), 1e-9); assertEquals(320.0, MicroscopeModel.d("m"), 1e-9)
        assertEquals(emptyList<String>(), FiberModel.note()); assertEquals(listOf("FIBER_LEAK"), FiberModel.note("a" to 60)); assertEquals(5.56, PhotoelectricModel.d("f₀"), 0.01); assertEquals(listOf("BELOW_THRESHOLD"), PhotoelectricModel.note("f" to 5))
        assertTrue("H-alfa", EnergyLevelsModel.lab()[1].contains("656,4 nm") || EnergyLevelsModel.lab()[1].contains("656,3 nm")); assertEquals(25.0, HalfLifeModel.d("N"), 1e-9); assertEquals(25, HalfLifeModel.tag("nucleus").count { it.fill == Sc.RED }); assertTrue(RelativityModel.lab()[1].startsWith("γ = 1,667"))
    }

    @Test
    fun instrumentsReadCorrectly() {
        assertEquals("x = 12 + 4·0,1 = 12,4 mm", VernierModel.lab()[0]); assertEquals("x = 7 + 38·0,01 = 7,38 mm", MicrometerModel.lab()[0]); assertEquals("x = 7,5 + 21·0,01 = 7,71 mm", MicrometerModel.lab("x" to 7.71)[0]); assertEquals("x = ?", VernierModel.lab("hide" to "hide_reading")[0])
        // verniyede çakışan çizgi ana ölçekteki bir çizginin üstünde
        val k = 0.026 / 1.8; for (x in listOf(0.0, 3.7, 12.4, 28.9)) { val red = VernierModel.tag("vernier", "x" to x).single { it.stroke == Sc.RED }.points[0].x; val n = (red - 0.24 / 1.8) / k; assertEquals("$x", 0.0, n - Math.rint(n), 1e-3) }
        assertTrue(BalanceModel.lab().last() == "Dengede"); assertEquals(listOf("OUT_OF_RANGE_TOOL"), MeterReadModel.note("x" to 12))
    }

    /** Yüzey boyunca alan çizgisi izlenir: eş potansiyel eğriler kapanır. */
    @Test
    fun equipotentialsCloseAroundCharges() {
        val e = CoulombModel.tag("equi", "eq" to "show_equi"); assertEquals(6, e.size)
        for (c in e) { val a = c.points.first(); val b = c.points.last(); assertTrue(hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()) < 0.02) }
        assertTrue(abs(CoulombModel.d("F", "q1" to 0)) < 1e-12)
    }
}
