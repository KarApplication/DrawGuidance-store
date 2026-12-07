package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/** v58 B4 3B çizim kılavuzları: simetri kopyaları ve ızgara/izometrik yaslama (Swift `V58GuidesTests` ile aynı). */
class V58GuidesTest {
    private val pts = floatArrayOf(1f, 2f, 3f, 0.5f, 0.2f, -0.4f)

    @Test
    fun mirrorsAroundCenterAndTwiceIsIdentity() {
        val c = V3(0.25f, 0.5f, -1f)
        for (k in listOf(Symmetry3.MIRROR_X, Symmetry3.MIRROR_Y, Symmetry3.MIRROR_Z)) {
            val s = Symmetry3(k, c)
            val copies = s.copies(pts)
            assertEquals(2, copies.size)
            assertTrue(copies[0] === pts)
            val twice = s.transform(s.matrices()[1], copies[1])
            for (i in pts.indices) assertEquals(pts[i], twice[i], 1e-5f)
            // Aynalanan eksende merkezden eşit uzaklık, diğerleri aynı
            val axis = k - 1
            for (i in 0 until pts.size / 3) for (a in 0..2) {
                val o = pts[3 * i + a]; val m = copies[1][3 * i + a]
                if (a == axis) assertEquals(o - c.get(a), c.get(a) - m, 1e-5f) else assertEquals(o, m, 1e-6f)
            }
        }
        assertEquals(4, Symmetry3(Symmetry3.QUAD).copies(pts).size)
        assertEquals(1, Symmetry3().copies(pts).size)
        assertTrue(!Symmetry3().active)
    }

    @Test
    fun radialCopiesAreEvenlySpacedAroundTheAxis() {
        val c = V3(0f, 0.5f, 0f)
        val s = Symmetry3(Symmetry3.RADIAL, c, count = 6)
        val copies = s.copies(floatArrayOf(1f, 0.8f, 0f))
        assertEquals(6, copies.size)
        val angles = copies.map { p ->
            assertEquals("yükseklik korunur", 0.8f, p[1], 1e-5f)
            assertEquals("yarıçap korunur", 1f, hypot(p[0] - c.x, p[2] - c.z), 1e-5f)
            atan2(p[2] - c.z, p[0] - c.x).toDouble()
        }
        val steps = angles.map { Math.toDegrees(it).let { d -> (d + 360) % 360 } }.sorted().zipWithNext { a, b -> b - a }
        steps.forEach { assertEquals(60.0, it, 1e-3) }
        // Aynalı: kopya sayısı ikiye katlanır; aynalar da aynı yarıçapta
        val m = Symmetry3(Symmetry3.RADIAL, c, count = 6, mirrored = true).copies(floatArrayOf(1f, 0.8f, 0.3f))
        assertEquals(12, m.size)
        m.forEach { assertEquals(hypot(1f, 0.3f), hypot(it[0], it[2]), 1e-5f) }
        // Kopya sayısı sınırlanır
        assertEquals(2, Symmetry3(Symmetry3.RADIAL, count = 1).matrices().size)
        assertEquals(24, Symmetry3(Symmetry3.RADIAL, count = 99).matrices().size)
    }

    @Test
    fun gridAssistSnapsToTheNearestPlaneAxis() {
        val plane = Plane3(V3(0f, 0f, 0f), V3(1f, 0f, 0f), V3(0f, 1f, 0f))
        // Neredeyse yatay, titrek çizgi → yatay düz çizgi (y sabit)
        val rng = Rng3(3)
        val n = 30
        val wobbly = FloatArray(n * 3) { i -> val k = i / 3; when (i % 3) { 0 -> 0.1f + k * 0.03f; 1 -> 0.4f + k * 0.004f + 0.01f * rng.nextSigned(); else -> 0f } }
        val snapped = Assist3.snapWorld(wobbly, plane, Assist3.GRID)
        for (k in 0 until n) {
            assertEquals(wobbly[1], snapped[3 * k + 1], 1e-5f)
            assertEquals(0f, snapped[3 * k + 2], 1e-6f)
        }
        // Dikeye yakın → dikey
        val vert = floatArrayOf(0f, 0f, 0f, 0.05f, 1f, 0f)
        val sv = Assist3.snapWorld(vert, plane, Assist3.GRID)
        assertEquals(0f, sv[3], 1e-5f); assertEquals(1f, sv[4], 0.01f)
        // Kapalıyken aynen
        assertTrue(Assist3.snapWorld(wobbly, plane, Assist3.OFF) === wobbly)
    }

    @Test
    fun isoAssistUsesProjectedWorldAxesAndStaysOnThePlane() {
        // Normali (1,1,1) olan düzlemde dünya eksenlerinin izleri 120° aralıklı üç yön
        val n = V3(1f, 1f, 1f).normalized()
        val u = V3(-1f, 1f, 0f).normalized()
        val v = (n cross u).normalized()
        val plane = Plane3(V3(0f, 0.5f, 0f), u, v)
        val axes = Assist3.axes(plane, Assist3.ISO)
        assertEquals(3, axes.size)
        for (i in axes.indices) for (j in i + 1 until axes.size) {
            assertEquals(0.5f, abs(axes[i][0] * axes[j][0] + axes[i][1] * axes[j][1]), 1e-3f)
        }
        // Düzlemde X ekseni izine yakın bir çizgi → o eksene yaslanır; noktalar düzlemde kalır
        val ax = axes.maxByOrNull { abs(it[0] * (V3(1f, 0f, 0f) dot u) + it[1] * (V3(1f, 0f, 0f) dot v)) }!!
        val world = FloatArray(10 * 3)
        for (k in 0 until 10) {
            val t = k * 0.1f
            val p = plane.world(ax[0] * t - ax[1] * 0.01f * (k % 2), ax[1] * t + ax[0] * 0.01f * (k % 2))
            world[3 * k] = p.x; world[3 * k + 1] = p.y; world[3 * k + 2] = p.z
        }
        val s = Assist3.snapWorld(world, plane, Assist3.ISO)
        for (k in 0 until 10) {
            val p = V3(s[3 * k], s[3 * k + 1], s[3 * k + 2])
            assertEquals("düzlemde", 0f, (p - plane.origin) dot plane.normal, 1e-4f)
            val (a, b) = plane.local(p)
            val (a0, b0) = plane.local(V3(s[0], s[1], s[2]))
            // eksene dik bileşen yok
            assertEquals(0f, (a - a0) * -ax[1] + (b - b0) * ax[0], 1e-4f)
        }
        // Dik bakan düzlemde Z izi sıfırdır: yalnız iki eksen
        assertEquals(2, Assist3.axes(Plane3(V3(0f, 0f, 0f), V3(1f, 0f, 0f), V3(0f, 1f, 0f)), Assist3.ISO).size)
        assertTrue(sqrt(2f) > 0f)
    }

    @Test
    fun symmetryGroupSurvivesSave() {
        val s = Symmetry3(Symmetry3.MIRROR_X)
        val base = Stroke3("a", floatArrayOf(0.2f, 0.5f, 0f, 0.6f, 0.7f, 0f), 0xFF000000.toInt(), 0.01f, 1L, sym = "g1")
        val copy = base.copy(points = s.copies(base.points)[1], id = "b")
        val m = Model3D("m", "m", emptyList(), strokes = listOf(base, copy))
        val back = Model3DCodec.decode(Model3DCodec.encode(m))
        assertEquals(listOf("g1", "g1"), back.strokes.map { it.sym })
        assertEquals(-0.2f, back.strokes[1].points[0], 1e-6f)
    }
}
