package com.karapp.drawguidance.perf

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.TestDrawGuidanceApp
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import com.karapp.drawguidance.ui.drawing.V64LiveFx
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.min

/**
 * v68 JVM ölçümü (`-PdgBench=<çıktı.tsv>`): gerçek Skia'yla (Robolectric NATIVE) sahnelerin baştan çizim süreleri. Mutlak
 * süreler cihazla aynı değildir; aynı makinede önce/sonra karşılaştırması içindir. Öykünücü ölçümü: `PerfDeviceTest`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class PerfBench {
    @After fun tearDown() = stopKoin()

    private val rows = ArrayList<String>()
    private inline fun ms(block: () -> Unit): Double { val t = System.nanoTime(); block(); return (System.nanoTime() - t) / 1e6 }
    private fun row(scene: String, what: String, v: Double, unit: String = "ms") { val s = "$scene\t$what\t%.1f\t$unit".format(java.util.Locale.ROOT, v); rows += s; println("OLCUM $s") }

    /** 720×1520 ekranda tuvali sığdıran görünüm (en zayıf hedef cihaz). */
    private fun frame(s: PerfScenes.Scene, strokes: List<Stroke> = s.strokes, zoom: Float = 1f) {
        val k = min(720f / s.width, 1520f / s.height) * zoom
        StrokeRenderer.renderViewportCache(strokes, 720, 1520, k, Offset.Zero, Rect(0f, 0f, 720f, 1520f), layers = s.layers)
    }

    private fun scene(s: PerfScenes.Scene, repeat: Int = 3) {
        row(s.name, "ilk çizim", ms { frame(s) })
        row(s.name, "baştan çizim", (1..repeat).minOf { ms { frame(s) } })
        val moved = s.strokes.drop(s.strokes.size / 2).first().id
        row(s.name, "bir eleman seçilince", (1..repeat).minOf { ms { frame(s, s.strokes.filterNot { it.id == moved }) } })
        row(s.name, "yakınlaştırma 4×", (1..repeat).minOf { ms { frame(s, zoom = 4f) } })
    }

    @Test fun bench() {
        val out = System.getProperty("dgBench"); assumeTrue(out != null)
        background { measure(out!!) }
    }

    private fun measure(out: String) {
        frame(PerfScenes.compose()) // ısınma
        scene(PerfScenes.compose())
        scene(PerfScenes.s1())
        val s2 = PerfScenes.s2()
        scene(s2, 1)
        row("S2", "efekt anahtarı ×50", (1..5).minOf { ms { s2.strokes.forEach { V64LiveFx.key(it) } } })
        scene(PerfScenes.s3(1))
        scene(PerfScenes.s4())
        scene(PerfScenes.s8())
        scene(PerfScenes.s9(200), 1)
        scene(PerfScenes.s10())
        scene(PerfScenes.raster())
        val s5 = PerfScenes.s5()
        var bytes = ByteArray(0)
        row("S5", "kayıt (kodlama)", (1..3).minOf { ms { bytes = ContentCodec.encodePages(s5.pages) } })
        row("S5", "kayıt boyutu", bytes.size / 1024.0, "KB")
        row("S5", "açma (çözme)", (1..3).minOf { ms { ContentCodec.decodeDocument(bytes) } })
        val cache = ContentCodec.EncodeCache(); ContentCodec.encodePages(s5.pages, cache)
        row("S5", "önbellekli kayıt", (1..3).minOf { ms { ContentCodec.encodePages(s5.pages, cache) } })
        File(out).writeText(rows.joinToString("\n", postfix = "\n"))
    }
}
