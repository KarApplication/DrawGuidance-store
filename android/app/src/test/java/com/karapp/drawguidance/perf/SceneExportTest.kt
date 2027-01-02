package com.karapp.drawguidance.perf

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.TestDrawGuidanceApp
import com.karapp.drawguidance.data.local.ContentCodec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v68 performans sahnelerini iOS testlerinin okuduğu dosyalara yazar (`-PsceneOut=../../ios/DrawGuidanceTests/Fixtures/perf`). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class SceneExportTest {
    @After fun tearDown() = stopKoin()

    private fun scenes() = listOf(
        PerfScenes.compose(), PerfScenes.s1(), PerfScenes.s2(), PerfScenes.s3(2), PerfScenes.s4(), PerfScenes.s8(2000), PerfScenes.s9(100), PerfScenes.s10(), PerfScenes.raster(),
    )

    @Test fun scenesSurviveEncoding() {
        val out = System.getProperty("sceneOut")?.let { File(it).apply { mkdirs() } }
        val index = StringBuilder()
        for (s in scenes()) {
            val bytes = ContentCodec.encodePages(s.pages, layers = s.layers)
            val doc = ContentCodec.decodeDocument(bytes)
            assertEquals(s.name, s.pages.map { it.size }, doc.pages.map { it.size })
            assertEquals(s.name, s.layers.size, doc.layers.size)
            out?.let { File(it, "${s.name}.bin").writeBytes(bytes) }
            index.append("${s.name}\t${s.width}\t${s.height}\t${s.pages.size}\t${s.title}\n")
        }
        out?.let { File(it, "index.tsv").writeText(index.toString()) }
    }
}
