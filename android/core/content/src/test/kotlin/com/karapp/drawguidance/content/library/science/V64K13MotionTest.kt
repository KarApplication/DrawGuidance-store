package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.Preview
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.vector.VPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** v64 K13 (F6) canlandırmanın geometri, kimya ve uzaya yayılması. iOS eşi `V64K13MotionTests`. */
class V64K13MotionTest {
    private val all: List<ParamModel> by lazy { ShapeLibrary.categories.flatMap { it.shapes }.mapNotNull { it.param }.distinctBy { it.id } }
    private fun model(id: String) = all.first { it.id == id }
    private fun at(m: ParamModel, t: Double, raw: Map<String, String> = emptyMap()) = m.paths(raw + (ParamValues.TIME to ParamModel.store(t)))
    /** İki karenin en büyük nokta farkı (yol ya da nokta sayısı değişmişse sonsuz). */
    private fun gap(a: List<VPath>, b: List<VPath>): Double = if (a.size != b.size) Double.POSITIVE_INFINITY else a.zip(b).maxOf { (p, q) -> if (p.points.size != q.points.size) Double.POSITIVE_INFINITY else p.points.zip(q.points).maxOfOrNull { (x, y) -> hypot((x.x - y.x).toDouble(), (x.y - y.y).toDouble()) } ?: 0.0 }

    @Test
    fun formerlyFixedShapesMove() {
        val ids = "geo.inscribed_angle geo.pythagoras geo.cone_net geo.cylinder_net geo.pyramid_net geo.cube_net geo.sphere geo.cuboid geo.frustum geo.octahedron geo.dodecahedron chem.titration chem.distillation chem.nacl_lattice " +
            "chem.bohr_atom chem.molecule_3d chem.water_molecule chem.methane space.solar_system space.day_night space.seasons space.moon_phases space.solar_eclipse space.lunar_eclipse space.comet space.spiral_galaxy space.rocket space.satellite"
        for (id in ids.split(" ")) { val m = model("sci.$id"); val t = m.motionPeriod(m.values(null)); assertNotNull(id, t); assertTrue("$id durağan", gap(at(m, t!! * 0.13), at(m, t * 0.43)) > 0.01) }
        // pH göstergesi tarama ile yürür
        val ph = model("sci.chem.ph_scale"); assertEquals(listOf("ph"), ph.sweepable().map { it.key }); assertTrue(ph.paths(null).none { it.tag == "pointer" }); assertEquals(1, ph.paths(mapOf("ph" to "3")).count { it.tag == "pointer" })
    }

    /** Döngüde sıçrama olmaz (dışa aktarılan GIF kesintisiz döner): tur başı ile sonu aynı kare. */
    @Test
    fun newMotionsLoopSeamlessly() {
        val bad = ArrayList<String>()
        for (m in all.filter { it in SCI_SOLIDS || it in SCI_LAB || it in SCI_SPACE || it is MoleculeModel || it is BohrAtomModel }) {
            val views = m.def("view")?.takeIf { m !is MoleculeModel }?.choices ?: listOf("")
            for (v in views) { val raw = if (v.isEmpty()) emptyMap() else mapOf("view" to v); val t = m.motionPeriod(m.values(raw)) ?: continue; val a = at(m, 0.0, raw); val b = at(m, t, raw); if (gap(a, b) > 0.02) bad += "${m.id} $v ${gap(a, b)} ${a.size} ${b.size}" }
        }
        assertEquals("", bad.joinToString("\n"))
    }

    @Test
    fun moleculeKeepsItsScaleWhileTurning() {
        val m = model("sci.chem.molecule_3d"); fun r(t: Double) = at(m, t, mapOf("formula" to "C2H5OH")).filter { it.tag?.startsWith("atom:") == true }
        assertEquals(r(0.0).size, r(3.0).size); for (t in listOf(0.0, 1.0, 2.5, 6.0)) for (p in r(t)) for (q in p.points) assertTrue(q.x in -0.01f..1.01f && q.y in -0.01f..1.01f)
        // düzlemsel molekül de dönerken inceldiği görülür
        fun w(t: Double) = at(m, t, mapOf("formula" to "C6H6")).filter { it.tag?.startsWith("atom:") == true }.flatMap { it.points }.let { l -> l.maxOf { it.x } - l.minOf { it.x } }
        assertTrue(abs(w(0.0) - w(2.0)) > 0.1)
    }

    /** Uzunluklar katlanırken korunur; kapalı küpte altı yüz birim küpün yüzleridir. */
    @Test
    fun solidsMath() {
        val c = model("sci.geo.cuboid"); val d = c.derivedValues(mapOf("a" to "3", "b" to "4", "c" to "12")); assertEquals(144.0, d.getValue("V"), 1e-6); assertEquals(13.0, d.getValue("d"), 1e-6); assertEquals(192.0, d.getValue("A"), 1e-6)
        assertEquals(5.0, model("sci.geo.pythagoras").derivedValues(null).getValue("c"), 1e-9)
        val n = model("sci.space.day_night"); assertEquals(12.0, n.derivedValues(mapOf("lat" to "0")).getValue("N"), 1e-6); assertEquals(0.0, n.derivedValues(mapOf("lat" to "80")).getValue("N"), 1e-6); assertEquals(24.0, n.derivedValues(mapOf("lat" to "80", "dec" to "23.5")).getValue("N"), 1e-6)
        fun words(id: String, vararg p: Pair<String, String>) = model(id).paths(mapOf(*p)).mapNotNull { it.label }
        assertTrue("Tam tutulma" in words("sci.space.solar_eclipse", "y" to "2")); assertTrue("Parçalı tutulma" in words("sci.space.solar_eclipse", "y" to "10")); assertTrue("Tutulma yok" in words("sci.space.solar_eclipse", "y" to "60"))
        assertTrue("Tam Ay tutulması" in words("sci.space.lunar_eclipse", "y" to "1")); assertTrue("Dolunay" in words("sci.space.moon_phases", "d" to "14.8")); assertTrue(words("sci.space.seasons", "n" to "180").any { it.startsWith("Kuzeyde yaz") })
        assertTrue("Bazik" in words("sci.chem.titration", "V" to "30")); assertNotEquals(words("sci.chem.titration", "V" to "10"), words("sci.chem.titration", "V" to "30"))
    }

    @Test
    fun dumpFrames() {
        val dir = Preview.dir ?: return; val o = StringBuilder()
        for (m in all.filter { it is MoleculeModel || it is BohrAtomModel }) { val t = m.motionPeriod(m.values(null)) ?: continue; for (k in 0..3) at(m, t * k / 4).forEach { p -> o.append("${m.id}|$k|${p.tag}|${p.points.size}|" + p.points.take(2).joinToString(",") { String.format(java.util.Locale.ROOT, "%.3f,%.3f", it.x, it.y) } + "\n") } }
        java.io.File(dir, "spin.txt").writeText(o.toString())
    }
}
