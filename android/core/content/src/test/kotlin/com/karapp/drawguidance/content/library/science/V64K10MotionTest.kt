package com.karapp.drawguidance.content.library.science

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

/** v64 K10 (fen planı F1): zamana bağlı hareket ve parametre tarama altyapısı. */
class V64K10MotionTest {
    private fun at(t: Double, extra: Map<String, String> = emptyMap()) = mapOf(ParamValues.TIME to ParamModel.store(t)) + extra

    @Test
    fun periodsFollowPhysics() {
        val p = ProjectileModel.values(null)
        assertEquals(2 * p["v"] * kotlin.math.sin(p["theta"] * PI / 180) / p["g"], ProjectileModel.motionPeriod(p)!!, 1e-9)
        val pen = PendulumModel.values(null)
        assertEquals(2 * PI * sqrt(pen["L"] / pen["g"]), PendulumModel.motionPeriod(pen)!!, 1e-9)
        val sp = SpringModel.values(null)
        assertEquals(2 * PI / sqrt(sp["k"]), SpringModel.motionPeriod(sp)!!, 1e-9)
        assertNotNull(WaveModel.motionPeriod(WaveModel.values(null)))
        assertNotNull(OhmModel.motionPeriod(OhmModel.values(null)))
        // μ yeterince büyükse blok kaymaz: zamana bağlı hareket yok (yalnız tarama)
        assertNull(InclineModel.motionPeriod(InclineModel.values(mapOf("mu" to "1", "theta" to "20"))))
        assertNotNull(InclineModel.motionPeriod(InclineModel.values(null)))
    }

    @Test
    fun movingPartChangesWithTime() {
        fun tagged(m: ParamModel, raw: Map<String, String>, tag: String) = m.paths(raw).first { it.tag == tag }.points
        assertNotEquals(tagged(ProjectileModel, at(0.3), "ball"), tagged(ProjectileModel, at(1.2), "ball"))
        assertNotEquals(tagged(PendulumModel, at(0.0), "bob"), tagged(PendulumModel, at(0.7), "bob"))
        assertNotEquals(tagged(SpringModel, at(0.0), "mass"), tagged(SpringModel, at(0.3), "mass"))
        assertNotEquals(tagged(WaveModel, at(0.0), "wave"), tagged(WaveModel, at(0.5), "wave"))
        assertNotEquals(tagged(InclineModel, at(0.0), "block"), tagged(InclineModel, at(0.5), "block"))
        // zaman yoksa hareketli parça çizilmez (kayıtlı şekil eskisi gibi)
        assertTrue(ProjectileModel.paths(null).none { it.tag == "ball" })
    }

    @Test
    fun traceIsOptional() {
        assertTrue(ProjectileModel.paths(at(1.0)).none { it.tag == "trace" })
        assertTrue(ProjectileModel.paths(at(1.0, mapOf(ParamValues.TRACE to "1"))).any { it.tag == "trace" })
    }

    @Test
    fun everyModelCanSweepSomething() {
        for (m in listOf(ProjectileModel, WaveModel, SpringModel, PendulumModel, InclineModel, OhmModel, LeverModel, FixedPulleyModel, MovablePulleyModel)) {
            assertTrue(m.id, m.sweepable().isNotEmpty())
        }
    }

    @Test
    fun solutionStepsSubstituteValues() {
        val pen = PendulumModel.steps(PendulumModel.values(mapOf("L" to "2", "g" to "9.8")))
        assertEquals(listOf("T = 2π·√(L/g)", "T = 2π·√(2/9,8)"), pen.take(2))
        assertTrue(pen[2], pen[2].startsWith("T = 2,8") && pen[2].endsWith(" s"))
        val inc = InclineModel.steps(InclineModel.values(mapOf("theta" to "30", "mu" to "0")))
        assertEquals("a = 9,8·(sin30° − 0·cos30°)", inc[1])
        val proj = ProjectileModel.steps(ProjectileModel.values(null))
        assertTrue(proj.toString(), proj.any { it.startsWith("R = 20²·sin(2·55°)/9,8") })
        assertTrue(proj.any { it.startsWith("t = 2·20·sin55°/9,8") })
        // sol yanı hesaplanan değer olmayan formülde adım yok
        assertTrue(WaveModel.steps(WaveModel.values(null)).isEmpty())
        assertEquals(listOf("earth", "moon", "mars", "jupiter"), ParamModel.PLANETS.map { it.first })
    }
}
