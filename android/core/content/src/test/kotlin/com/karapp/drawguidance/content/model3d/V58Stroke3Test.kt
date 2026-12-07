package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/** v58 B1 altyapısı: D3 v3 çizgi alanları, ortak rastgele sayı üreteci (Swift ile aynı dizi) ve sabitleyici. */
class V58Stroke3Test {

    // --- Rastgele sayı üreteci (Swift V58Stroke3Tests ile aynı beklenen değerler) ---

    @Test
    fun rngGivesFixedSequence() {
        assertEquals(440920331, Rng3.seedOf("abc"))
        assertEquals(-431434746, Rng3.seedOf("çizgi-1"))
        val r = Rng3(Rng3.seedOf("abc"))
        assertEquals(listOf(196718008, -2562721, -1927419866, 859780458), List(4) { r.nextInt() })
        val z = Rng3(0)
        assertEquals(listOf(1359758873, -533834434, 2075758394), List(3) { z.nextInt() })
        val f = Rng3(12345)
        listOf(0.7769387f, 0.3951727f, 0.6557702f).forEach { assertEquals(it, f.nextFloat(), 1e-6f) }
    }

    // --- Sabitleyici ---

    private fun jitterLine(n: Int = 80): FloatArray = FloatArray(n * 2) { i ->
        val k = i / 2
        if (i % 2 == 0) 100f + k * 5f else 200f + 6f * sin(k * 2.7f) * (if (k % 2 == 0) 1f else -1f)
    }

    @Test
    fun zeroStrengthIsIdentity() {
        val xy = jitterLine()
        assertArrayEquals(xy, Stabilizer3().run(xy), 0f)
        val s = Stabilizer3()
        for (i in 0 until xy.size / 2) assertArrayEquals(floatArrayOf(xy[2 * i], xy[2 * i + 1]), s.push(xy[2 * i], xy[2 * i + 1]), 0f)
    }

    private fun wobble(xy: FloatArray): Float {
        var sum = 0f
        for (i in 0 until xy.size / 2) sum += abs(xy[2 * i + 1] - 200f)
        return sum / (xy.size / 2)
    }

    /** Düz çizgi ve arada bir sıçrama (kalem kayması). */
    private fun spikyLine(n: Int = 80): FloatArray = FloatArray(n * 2) { i ->
        val k = i / 2
        if (i % 2 == 0) 100f + k * 5f else 200f + (if (k % 7 == 3) 15f else 0f)
    }

    @Test
    fun eachSettingReducesJitterAndTailCatchesUp() {
        val cases = listOf(
            Stabilizer3(streamline = 0.8f) to jitterLine(), Stabilizer3(stabilization = 0.5f) to jitterLine(), Stabilizer3(motion = 0.9f) to spikyLine(),
        )
        for ((s, xy) in cases) {
            val raw = wobble(xy)
            val out = s.run(xy)
            assertTrue("titreme azalmalı (${s.streamline} ${s.stabilization} ${s.motion}): ${wobble(out)} < $raw", wobble(out) < raw * 0.7f)
            // Kuyruk kalemin son noktasına yetişir
            assertEquals(xy[xy.size - 2], out[out.size - 2], 1e-3f)
            assertEquals(xy[xy.size - 1], out[out.size - 1], 1e-3f)
        }
        // Tam süzgeçte sıçrama doğruya iner; ifade kırpılan sapmanın o kadarını geri getirir
        fun spike(e: Float): Float {
            val s = Stabilizer3(motion = 1f, expression = e)
            for (k in 0 until 10) s.push(k * 5f, 200f)
            return s.push(50f, 215f)[1]
        }
        assertEquals(200f, spike(0f), 1e-3f)
        assertEquals(207.5f, spike(0.5f), 1e-3f)
        assertEquals(215f, spike(1f), 1e-3f)
    }

    @Test
    fun stabilizerMatchesSwiftValues() {
        val s = Stabilizer3(streamline = 0.5f, stabilization = 0.2f, motion = 0.3f, expression = 0.25f)
        val pts = listOf(0f to 0f, 10f to 4f, 20f to -3f, 30f to 5f, 40f to 0f)
        val out = pts.map { (x, y) -> s.push(x, y) }
        println("STAB " + out.joinToString { "${it[0]}f to ${it[1]}f" })
        // Swift V58Stroke3Tests.testStabilizerMatchesAndroid aynı değerleri bekler
        val expected = listOf(0f to 0f, 2.7f to 1.08f, 6.228f to 0.5112f, 10.248659f to 0.986364f, 14.571506f to 1.0109819f)
        out.zip(expected).forEach { (o, e) -> assertEquals(e.first, o[0], 2e-3f); assertEquals(e.second, o[1], 2e-3f) }
        println("STAB " + out.joinToString { "${it[0]}f to ${it[1]}f" })
    }

    // --- D3 v3 ---

    private fun model(v3: Boolean): Model3D {
        val pts = floatArrayOf(0f, 0f, 0f, 1f, 0.5f, 0f, 2f, 0f, 0.25f)
        val base = Stroke3("s1", pts, 0xFF123456.toInt(), 0.05f, 1_700_000_000_123L, floatArrayOf(0.5f, 1f, 0.75f), 0.9f, 1, "plane-a", "L1")
        val st = if (!v3) base else base.copy(
            style = "{\"preset\":\"watercolor\"}", opacities = floatArrayOf(0.2f, 0.8f, 0.4f),
            colors = intArrayOf(0xFF102030.toInt(), 0xFF405060.toInt(), 0xFF708090.toInt()), facing = Stroke3.FACING_PLANE, sym = "g1",
            seed = Rng3.seedOf("s1"),
        )
        val plain = Stroke3("s2", floatArrayOf(0f, 1f, 0f, 1f, 1f, 0f), 0xFF000000.toInt(), 0.02f)
        return Model3D("m", "M", emptyList(), listOf(st, plain), layers = listOf(Layer3("L1", "Katman 1")))
    }

    private fun sha(b: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @Test
    fun v3FieldsRoundTripAndOldModelsStayV2() {
        val old = model(v3 = false)
        assertEquals(2.toByte(), Model3DCodec.versionOf(old))
        assertEquals(2.toByte(), Model3DCodec.encode(old)[2])
        assertEquals(old.strokes, Model3DCodec.decode(Model3DCodec.encode(old)).strokes)

        val m = model(v3 = true)
        val bytes = Model3DCodec.encode(m)
        assertEquals(3.toByte(), bytes[2])
        val back = Model3DCodec.decode(bytes).strokes
        assertEquals(m.strokes, back)
        val s = back[0]
        assertEquals("{\"preset\":\"watercolor\"}", s.style)
        assertEquals(Stroke3.FACING_PLANE, s.facing)
        assertEquals("g1", s.sym)
        assertEquals(0.9f * 0.8f, s.opacityAt(1), 1e-6f)
        assertEquals(0xFF405060.toInt(), s.colorAt(1))
        assertNull(back[1].style)
        assertEquals(0xFF000000.toInt(), back[1].colorAt(0))
        // Swift aynı ham gövdeyi yazar
        println("D3V3 " + sha(Model3DCodec.rawBody(m)))
        assertEquals(D3V3_SHA, sha(Model3DCodec.rawBody(m)))
    }

    @Test
    fun copyKeepsV3Fields() {
        val s = model(true).strokes[0]
        val moved = s.copy(points = s.points.map { it + 1f }.toFloatArray())
        assertEquals(s.style, moved.style); assertEquals(s.sym, moved.sym); assertEquals(s.seed, moved.seed)
        assertTrue(moved.hasV3)
        assertTrue(hypot(1f, 1f) > 0f)
    }

    companion object {
        const val D3V3_SHA = "bc6450e66ba87f5388dce38e037ccb4314a4c344577b36b71f19f9d0a206e2ba"
    }
}
