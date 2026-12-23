package com.karapp.drawguidance.content.library.science

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

/** v64 K12 (fen planı F5): Snell kırılması ve tam yansıma, dairesel hareket, vektör toplama; eğik düzlemde kaymama uyarısı. */
class V64K12PhysicsTest {
    @Test
    fun snellRefractionAndTotalReflection() {
        val v = SnellModel.values(mapOf("n1" to "1", "n2" to "1.5", "theta1" to "30"))
        assertEquals(19.47, SnellModel.refracted(v)!!, 0.01)
        assertTrue(SnellModel.paths(mapOf("n1" to "1", "n2" to "1.5", "theta1" to "30")).any { it.tag == "refracted" })
        // camdan havaya, kritik açının üstü: tam yansıma
        val tir = mapOf("n1" to "1.5", "n2" to "1", "theta1" to "50")
        assertNull(SnellModel.refracted(SnellModel.values(tir)))
        assertEquals(41.81, SnellModel.critical(SnellModel.values(tir))!!, 0.01)
        assertEquals(listOf("TOTAL_REFLECTION"), SnellModel.notes(SnellModel.values(tir)))
        assertTrue(SnellModel.paths(tir).none { it.tag == "refracted" })
        // tutamak: gelen ışın 60°
        val d = SnellModel.dragUnit(null, "ray", (0.62f - 0.42f * 0.866f) / 1.4f, (0.55f - 0.42f * 0.5f))
        assertEquals("60", kotlin.math.round(d!!["theta1"]!!.toDouble()).toInt().toString())
    }

    @Test
    fun circularMotionAnimatesAndSolves() {
        val v = CircularMotionModel.values(null)
        assertEquals(2 * PI * 2 / 4, CircularMotionModel.motionPeriod(v), 1e-9)
        val steps = CircularMotionModel.steps(v)
        assertTrue(steps.toString(), steps.contains("F = 1·4²/2") && steps.contains("F = 8 N"))
        fun body(t: Double) = CircularMotionModel.paths(mapOf(ParamValues.TIME to ParamModel.store(t))).first { it.tag == "body" }.points
        assertNotEquals(body(0.0), body(0.5))
    }

    @Test
    fun vectorAdditionResultant() {
        val v = VectorAddModel.values(null)
        val r = VectorAddModel.derived.first { it.symbol == "R" }.value(v)
        assertEquals(5.0, r, 1e-9)
        assertEquals(53.13, VectorAddModel.derived.first { it.symbol == "θ" }.value(v), 0.01)
        assertTrue(VectorAddModel.paths(null).map { it.tag }.containsAll(listOf("A", "B", "R")))
        assertEquals(2, VectorAddModel.unitHandles(null).size)
        assertTrue(VectorAddModel.steps(v).last(), VectorAddModel.steps(v).last() == "R = 5")
    }

    @Test
    fun inclineWarnsWhenBlockDoesNotSlide() {
        assertEquals(listOf("NO_SLIDE"), InclineModel.notes(InclineModel.values(mapOf("theta" to "20", "mu" to "0.5"))))
        assertTrue(InclineModel.notes(InclineModel.values(null)).isEmpty())
    }
}
