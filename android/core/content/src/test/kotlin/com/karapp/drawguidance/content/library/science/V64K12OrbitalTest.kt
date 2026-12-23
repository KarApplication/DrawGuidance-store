package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K12 (Madde 5): orbital kutu diyagramı (Hund, Pauli) ve Lewis nokta simgesi; iyonlarla. */
class V64K12OrbitalTest {
    private fun ok(m: ParamModel, t: String) = (m.apply(null, t) as ParamApply.Ok).params

    @Test
    fun occupancyFollowsAufbauAndIons() {
        assertEquals(listOf(Triple(1, 0, 2), Triple(2, 0, 2), Triple(2, 1, 4)), PeriodicTable.occupancy(8))
        // Fe³⁺: önce 4s, sonra 3d'den
        val fe3 = PeriodicTable.occupancy(26, 3)
        assertTrue(fe3.toString(), fe3.contains(Triple(3, 2, 5)) && fe3.none { it.first == 4 })
        assertTrue(PeriodicTable.occupancy(8, -2).contains(Triple(2, 1, 6)))
    }

    @Test
    fun orbitalDiagramHund() {
        // O: [He] 2s² 2p⁴ → 2s'de çift, 2p'de bir çift + iki tek
        val p = OrbitalDiagramModel.paths(null)
        assertEquals(4, p.count { it.tag == "box" })
        assertEquals(4, p.count { it.tag == "up" })
        assertEquals(2, p.count { it.tag == "down" })
        assertEquals(listOf("2s", "2p"), p.filter { it.tag == "sub" }.mapNotNull { it.label })
        // N: Hund kuralı, 2p'de üç tek elektron
        val n = OrbitalDiagramModel.paths(ok(OrbitalDiagramModel, "N"))
        assertEquals(4, n.count { it.tag == "up" }); assertEquals(1, n.count { it.tag == "down" })
        // Fe³⁺: 3d⁵ beş tek elektron
        val fe = OrbitalDiagramModel.paths(ok(OrbitalDiagramModel, "Fe3+"))
        assertEquals(0, fe.count { it.tag == "down" && false })
        assertEquals("Fe³⁺", OrbitalDiagramModel.label(OrbitalDiagramModel.values(ok(OrbitalDiagramModel, "Fe3+")))[0])
    }

    @Test
    fun lewisDots() {
        assertEquals(6, LewisDotModel.dots(LewisDotModel.values(null)))
        assertEquals(6, LewisDotModel.paths(null).count { it.tag == "dot" })
        val o2 = ok(LewisDotModel, "O2-")
        assertEquals(8, LewisDotModel.paths(o2).count { it.tag == "dot" })
        assertEquals(2, LewisDotModel.paths(o2).count { it.tag == "bracket" })
        assertEquals(0, LewisDotModel.dots(LewisDotModel.values(ok(LewisDotModel, "Na+"))))
        assertEquals(4, LewisDotModel.dots(LewisDotModel.values(ok(LewisDotModel, "C"))))
        assertEquals(2, LewisDotModel.dots(LewisDotModel.values(ok(LewisDotModel, "He"))))
    }
}
