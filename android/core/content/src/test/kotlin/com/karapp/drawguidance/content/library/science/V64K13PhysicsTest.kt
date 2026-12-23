package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.Preview
import com.karapp.drawguidance.content.vector.VPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** v64 K13 (fen planı F4): önceden sabit olan yedi fizik şekli parametreli. iOS eşi `V64K13PhysicsTests`. */
class V64K13PhysicsTest {
    private val all = listOf(PlaneMirrorModel, PrismModel, MagnetModel, CircuitModel, LongitudinalWaveModel, ThermometerModel, ManometerModel)
    private fun List<VPath>.tagged(p: String) = filter { it.tag == p }
    private fun List<VPath>.labels() = mapNotNull { it.label }
    private fun ParamModel.at(vararg p: Pair<String, String>) = values(mapOf(*p))
    private fun ParamModel.out(symbol: String, vararg p: Pair<String, String>) = derivedValues(mapOf(*p))[symbol]!!

    @Test
    fun idsAndSizesAreUnchanged() {
        val old = mapOf("plane_mirror" to 1.4f, "prism" to 1.6f, "bar_magnet" to 1.6f, "circuit" to 1.4f, "longitudinal_wave" to 2.75f, "thermometer" to 0.5f, "manometer" to 1.3f)
        for ((k, a) in old) {
            val s = Physics.category.shapes.single { it.id == "sci.phys.$k" }
            assertNotNull(k, s.param); assertEquals(k, a, s.aspect, 1e-3f)
        }
    }

    @Test
    fun drawingsStayInsideTheBoxForExtremeValues() {
        for (m in all) {
            val cases = ArrayList<Map<String, String>>(); cases += emptyMap<String, String>()
            for (d in m.defs) if (d.kind == ParamKind.TEXT) d.choices.forEach { cases += mapOf(d.key to it) } else { cases += mapOf(d.key to "${d.min}"); cases += mapOf(d.key to "${d.max}") }
            for (c in cases) for (p in m.paths(c)) for (q in p.points) {
                assertTrue("${m.id} $c ${p.tag} $q", q.x.isFinite() && q.y.isFinite())
                assertTrue("${m.id} $c ${p.tag} ${p.label} $q", q.x in -0.03f..1.03f && q.y in -0.03f..1.03f)
            }
            for (c in cases) for (h in m.unitHandles(c)) assertTrue("${m.id} $c ${h.key}", h.x in 0f..1f && h.y in 0f..1f)
        }
    }

    @Test
    fun mirrorReflectsAtTheSameAngle() {
        assertEquals(25.0, PlaneMirrorModel.out("r", "i" to "25"), 1e-9)
        val r = PlaneMirrorModel.paths(mapOf("i" to "30")).tagged("reflected").single().points
        val dx = (r[1].x - r[0].x) * 1.4; val dy = (r[0].y - r[1].y) * 1.0
        assertEquals(30.0, Math.toDegrees(Math.atan2(dx, dy)), 0.1)
        val h = PlaneMirrorModel.unitHandles(null).single()
        assertNull("yerinde sürükleme bir şey değiştirmez", PlaneMirrorModel.dragUnit(mapOf("i" to "40"), "ray", h.x, h.y)?.get("i")?.toDouble()?.takeIf { Math.abs(it - 40) > 0.1 })
        assertEquals(0.0, PlaneMirrorModel.drag(PlaneMirrorModel.at(), "ray", 0.7f, 0.2f)!!["i"]!!, 1e-6)
    }

    @Test
    fun prismFollowsSnellOnBothFaces() {
        // A = 60°, n = 1,5, i = 48,59°: en küçük sapma, ışın simetrik geçer, δ = 37,18°
        val i = Math.toDegrees(Math.asin(1.5 * Math.sin(Math.toRadians(30.0))))
        assertEquals(37.18, PrismModel.out("δ", "i" to "$i"), 0.01)
        assertEquals(i, PrismModel.out("e", "i" to "$i"), 1e-6)
        // n = 1: sapma yok
        assertEquals(0.0, PrismModel.out("δ", "n" to "1", "dn" to "0"), 1e-9)
        // dik gelişte 60°'lik cam prizmada tam yansıma
        assertEquals(listOf("TOTAL_REFLECTION"), PrismModel.notes(PrismModel.at("i" to "0")))
        // mor kırmızıdan çok sapar
        val v = PrismModel.at()
        assertTrue(PrismModel.exit(v, 1.56)!! > PrismModel.exit(v, 1.44)!!)
        assertEquals(7, PrismModel.paths(null).count { it.tag?.startsWith("out:") == true })
    }

    @Test
    fun magnetPolesAndLines() {
        fun poles(vararg p: Pair<String, String>) = MagnetModel.paths(mapOf(*p)).tagged("pole").map { it.label }
        assertEquals(listOf("N", "S"), poles())
        assertEquals(listOf("S", "N"), poles("flip" to MagnetModel.FLIP))
        assertEquals("zıt kutuplar karşı karşıya", listOf("N", "S", "N", "S"), poles("setup" to MagnetModel.ATTRACT))
        assertEquals("aynı kutuplar karşı karşıya", listOf("S", "N", "N", "S"), poles("setup" to MagnetModel.REPEL))
        fun lines(n: Int) = MagnetModel.paths(mapOf("lines" to "$n")).tagged("field").size
        assertTrue(lines(3) < lines(6) && lines(6) < lines(10))
        // itmede aradaki orta düzlemi hiçbir çizgi geçmez; çekmede geçer
        fun crosses(s: String) = MagnetModel.paths(mapOf("setup" to s)).tagged("field").any { p -> p.points.any { it.x < 0.47f && it.x > 0.4f } && p.points.any { it.x > 0.53f && it.x < 0.6f } && p.points.all { it.x in 0.35f..0.65f } }
        assertTrue(crosses(MagnetModel.ATTRACT)); assertFalse(crosses(MagnetModel.REPEL))
    }

    @Test
    fun fieldLinesRunFromNorthToSouth() {
        for (s in listOf(MagnetModel.ONE, MagnetModel.ATTRACT, MagnetModel.REPEL)) {
            val ps = MagnetModel.poles(MagnetModel.at("setup" to s))
            for (l in MagnetModel.fieldLines(ps, 6)) {
                fun near(p: com.karapp.drawguidance.content.vector.P, sign: Int) = ps.any { it.sign == sign && Math.hypot((p.x - it.x).toDouble(), p.y - 0.5) < 0.05 }
                assertTrue(s, near(l.first(), 1) || near(l.last(), -1))
            }
        }
    }

    @Test
    fun circuitCurrentAndBrightness() {
        assertEquals(2.0, CircuitModel.out("I", "V" to "6", "R" to "3"), 1e-9)
        assertEquals(12.0, CircuitModel.out("P", "V" to "6", "R" to "3"), 1e-9)
        val on = "switch" to CircuitModel.CLOSED
        assertTrue("açık anahtarda ampul yanmaz", CircuitModel.paths(null).tagged("glow").isEmpty())
        assertNull(CircuitModel.motionPeriod(CircuitModel.at()))
        fun glow(volt: String) = CircuitModel.paths(mapOf(on, "V" to volt)).tagged("glow").single().alpha
        assertTrue(glow("9") > glow("3"))
        assertTrue(CircuitModel.motionPeriod(CircuitModel.at(on, "V" to "12"))!! < CircuitModel.motionPeriod(CircuitModel.at(on, "V" to "6"))!!)
        assertEquals(16, CircuitModel.paths(mapOf(on, ParamValues.TIME to "0.4")).tagged("charge").size)
        assertEquals(listOf("I = V/R", "I = 6/3", "I = 2 A"), CircuitModel.steps(CircuitModel.at(on)).take(3))
        // formül alanından direnç çözülür
        val r = CircuitModel.apply(mapOf(on), "I = 0.5") as ParamApply.Ok
        assertEquals(12.0, r.params["R"]!!.toDouble(), 1e-6)
    }

    @Test
    fun longitudinalWaveMoves() {
        assertEquals(6.0, LongitudinalWaveModel.out("v", "lambda" to "2", "f" to "3"), 1e-9)
        fun x(t: String?) = LongitudinalWaveModel.paths(if (t == null) null else mapOf(ParamValues.TIME to t)).tagged("compression").single().points[0].x
        // çeyrek periyotta sıkışma λ/4 ilerler (pencere 6 m = 1,94 birim)
        assertEquals((1.94f / 6 * 0.5f) / 2.2f, x("0.25") - x(null), 1e-3f)
        assertEquals("tam periyotta başa döner", x(null), x("1"), 1e-3f)
        assertTrue(LongitudinalWaveModel.paths(mapOf("a" to "0")).tagged("compression").isEmpty())
        assertTrue("λ = 6: tek sıkışma, ölçü çizgisi yok", LongitudinalWaveModel.paths(mapOf("lambda" to "6")).tagged("lambda").isEmpty())
    }

    @Test
    fun thermometerUnitsAndRange() {
        assertEquals(212.0, ThermometerModel.out("F", "T" to "100"), 1e-9)
        assertEquals(273.15, ThermometerModel.out("K", "T" to "0"), 1e-9)
        fun reading(vararg p: Pair<String, String>) = ThermometerModel.paths(mapOf(*p)).tagged("reading").single().label
        assertEquals("37 °C", reading("T" to "37"))
        assertEquals("98,6 °F", reading("T" to "37", "unit" to ThermometerModel.F))
        assertEquals(listOf("32", "68", "104", "140", "176", "212"), ThermometerModel.paths(mapOf("unit" to ThermometerModel.F)).tagged("scale").map { it.label })
        assertEquals(listOf("OUT_OF_SCALE"), ThermometerModel.notes(ThermometerModel.at("T" to "120")))
        assertEquals(35.0 to 42.0, ThermometerModel.sweepRange(ThermometerModel.def("T")!!, ThermometerModel.at("range" to "range_body")))
        assertEquals(50.0, ThermometerModel.drag(ThermometerModel.at(), "T", 0.2f, 0.44f)!!["T"]!!, 1e-9)
        assertEquals("−30 … 50 °C", ThermometerModel.choiceText("range_room")); assertNull(ThermometerModel.choiceText("mag_one"))
    }

    @Test
    fun manometerPressure() {
        // 10 cm su: 0,98 kPa; 10 cm cıva: 13,328 kPa
        assertEquals(0.98, ManometerModel.out("ΔP", "h" to "10"), 1e-9)
        assertEquals(13.328, ManometerModel.out("ΔP", "h" to "10", "rho" to "13600"), 1e-9)
        assertEquals(101.3 - 0.98, ManometerModel.out("P", "h" to "-10"), 1e-9)
        fun gas(h: String) = ManometerModel.paths(mapOf("h" to h, "rho" to "3000")).tagged("gas").size
        assertTrue(gas("-10") < gas("20"))
        assertEquals(20.0, ManometerModel.drag(ManometerModel.at(), "h", 0.9f, 0.3f)!!["h"]!!, 1e-6)
    }

    @Test
    fun everyTitleIsTranslated() {
        val dir = File("../../app/src/main/resources/i18n")
        val titles = all.flatMap { m -> m.defs.map { it.title } + m.derived.map { it.title } + m.title } + listOf("sıkışma", "genleşme", "Gaz")
        for (l in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) {
            val keys = File(dir, "$l.tsv").readLines().map { it.substringBefore('\t') }.toSet()
            for (t in titles) assertTrue("$l: $t", t in keys)
        }
    }

    @Test
    fun preview() {
        val dir = Preview.dir ?: return
        val on = "switch" to CircuitModel.CLOSED
        val rows = listOf(
            listOf(PlaneMirrorModel to emptyMap(), PlaneMirrorModel to mapOf("i" to "70"), PrismModel to emptyMap(), PrismModel to mapOf("A" to "45", "i" to "30"), PrismModel to mapOf("i" to "20")),
            listOf(MagnetModel to emptyMap(), MagnetModel to mapOf("setup" to MagnetModel.ATTRACT), MagnetModel to mapOf("setup" to MagnetModel.REPEL), CircuitModel to emptyMap(), CircuitModel to mapOf(on, "V" to "9", ParamValues.TIME to "0.2")),
            listOf(LongitudinalWaveModel to emptyMap(), LongitudinalWaveModel to mapOf("lambda" to "3", ParamValues.TIME to "0.4"), ThermometerModel to emptyMap(), ThermometerModel to mapOf("unit" to "temp_f", "range" to "range_body", "T" to "38.5"), ManometerModel to emptyMap(), ManometerModel to mapOf("h" to "-8", "rho" to "13600")),
        )
        val img = BufferedImage(1960, 960, BufferedImage.TYPE_INT_RGB); val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, 1960, 960)
        rows.forEachIndexed { r, list ->
            var x = 10f
            for ((m, p) in list) { val h = 290f * (if (m === LongitudinalWaveModel) 0.7f else 1f); val w = h * m.w / m.h * (if (m === LongitudinalWaveModel) 0.9f else 1f); Preview.draw(g, m.paths(p), x, 15f + r * 315f, w, h); x += w + 15f }
        }
        g.dispose(); ImageIO.write(img, "png", File(dir, "f4.png"))
    }
}
