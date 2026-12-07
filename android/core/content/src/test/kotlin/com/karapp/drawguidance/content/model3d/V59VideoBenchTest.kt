package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 madde 5: dönen video kareleri paralel çizilir; sonuç sıralı ve tek iş parçacığıyla aynı. */
class V59VideoBenchTest {
    private val model = Sketch3Example.model()

    private fun frames(w: Int, h: Int, n: Int): (Int) -> IntArray {
        val view0 = View3.fit(model, model.camera, w, h, 0.08f)
        val cams = OrbitTrack.path(model.camera, n, 360f, VideoSpec.SPIN, false, 0f)
        val opts = RenderOptions(supersample = 1, background = -1)
        return { i -> Renderer.render(model, View3(cams[i], w, h, view0.scale, view0.centerX, view0.centerY), opts).color }
    }

    @Test
    fun parallelFramesMatchSequentialInOrder() {
        val n = 8
        val f = frames(320, 180, n)
        val seq = List(n) { f(it) }
        val got = arrayOfNulls<IntArray>(n)
        val order = ArrayList<Int>()
        VideoFrames.render(n, 4, f) { i, px -> order += i; got[i] = px }
        assertEquals((0 until n).toList(), order)
        for (i in 0 until n) assertArrayEquals("kare $i", seq[i], got[i])
    }

    @Test
    fun workersFollowDeviceCoresAndMemory() {
        // Düşük bellek: tek iş parçacığı; çok çekirdek ve bol bellek: en çok sınır
        assertEquals(1, VideoFrames.workersFor(1920, 1080, cores = 8, freeBytes = 120L * 1024 * 1024))
        assertEquals(1, VideoFrames.workersFor(1920, 1080, cores = 1, freeBytes = 4L shl 30))
        assertEquals(3, VideoFrames.workersFor(1920, 1080, cores = 4, freeBytes = 4L shl 30))
        assertEquals(VideoFrames.MAX_WORKERS, VideoFrames.workersFor(1280, 720, cores = 16, freeBytes = 16L shl 30))
    }

    @Test
    fun cancelStopsEarly() {
        var seen = 0
        VideoFrames.render(50, 3, { it }, cancelled = { seen >= 5 }) { _, _ -> seen++ }
        assertEquals(5, seen)
    }

    @Test
    fun fastShadowLooksTheSame() {
        val w = 480; val h = 270
        val v = View3.fit(model, model.camera, w, h, 0.08f)
        val full = Renderer.render(model, v, RenderOptions(supersample = 1, shadow = true, background = -1)).color
        val half = Renderer.render(model, v, RenderOptions(supersample = 1, shadow = true, background = -1, fastShadow = true)).color
        var diff = 0.0
        for (i in full.indices) {
            val a = full[i]; val b = half[i]
            diff += kotlin.math.abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) + kotlin.math.abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) + kotlin.math.abs((a and 0xFF) - (b and 0xFF))
        }
        val mean = diff / (full.size * 3)
        println("BENCH gölge farkı ortalama $mean")
        assertTrue("ortalama fark $mean", mean < 2.0)
    }

    @Test
    fun bench() {
        val w = 1280; val h = 720; val n = 16
        val f = frames(w, h, n)
        repeat(2) { f(0) }
        val t0 = System.nanoTime()
        for (i in 0 until n) f(i)
        val seq = (System.nanoTime() - t0) / 1e6
        val k = VideoFrames.workersFor(w, h)
        val t1 = System.nanoTime()
        VideoFrames.render(n, k, f) { _, _ -> }
        val par = (System.nanoTime() - t1) / 1e6
        println("BENCH 720p $n kare: sıralı ${seq.toInt()} ms, paralel ($k iş parçacığı) ${par.toInt()} ms, çekirdek ${Runtime.getRuntime().availableProcessors()}")
        assertTrue(par > 0)
    }
}
