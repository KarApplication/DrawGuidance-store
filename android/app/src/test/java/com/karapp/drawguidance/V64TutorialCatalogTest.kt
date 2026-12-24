package com.karapp.drawguidance

import android.graphics.Bitmap
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.components.ToolDescriptions
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialAnchor
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialGroup
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialScripts
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialTargetKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * v64 amaçlarına göre ayrılmış eğitimler: her türün bütün grupları baştan sona oynar, tanıtılan her araç ekranda
 * bulunur, eğitim tuvali değiştirmez. `DG_DOCS=<klasör>` verilirse aynı oynatma web belgelerinin kaynağı olur: grup
 * listesi (`catalog.json`), adım görüntüleri ve videolar (`DG_DOCS_LANG=en` İngilizce).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "w411dp-h891dp-xhdpi")
class V64TutorialCatalogTest : V32EditorBase() {
    private val docs: File? get() = System.getenv("DG_DOCS")?.let(::File)
    private val lang: String get() = System.getenv("DG_DOCS_LANG") ?: "tr"

    private fun open(kind: CanvasKind) {
        val name = "Eğitim ${kind.name}"
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, 1080, 1440, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitFor { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun grab(): Bitmap {
        val root = compose.activity.window.decorView
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(android.graphics.Canvas(b)) }
        return b
    }

    private fun write(f: File, b: Bitmap) { f.parentFile?.mkdirs(); f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) } }

    private fun target(): String? = compose.onAllNodes(androidx.compose.ui.test.hasTestTag("tutorial_target"), useUnmergedTree = true)
        .fetchSemanticsNodes().firstOrNull()?.config?.getOrElseNullable(TutorialTargetKey) { null }

    private fun play(kind: CanvasKind) {
        val problems = ArrayList<String>()
        open(kind)
        val only = System.getenv("DG_DOCS_GROUP")
        for (group in TutorialScripts.groups(kind)) {
            if (only != null && only !in group.id) continue
            val before = live().strokes.size
            val out = docs?.let { File(it, "tutorials/$lang/${group.id}") }
            val record = out != null && System.getenv("DG_DOCS_VIDEO") != null
            compose.runOnIdle { vm().tutorial.fast = !record; vm().tutorial.start(group) }
            waitFor { calloutShown() }
            var frame = 0
            val marks = ArrayList<String>()
            for ((i, step) in group.steps.withIndex()) {
                runUntil(60_000) { vm().tutorial.ui.value?.index == i }
                // Hedef adım başında (gösterim başlamadan) ya da sonunda görünür: bazı gösterimler modu değiştirir
                advanceMain(250)
                var found = target() == step.anchor
                if (record) {
                    marks += "$i\t$frame"
                    val deadline = System.currentTimeMillis() + 120_000
                    var idle = 0
                    // Adım bitince sonuç bir süre ekranda kalır
                    while (idle < 12 && System.currentTimeMillis() < deadline) {
                        advanceMain(100); write(File(out, "f%05d.jpg".format(frame++)), grab())
                        if (vm().tutorial.ui.value?.running == false) idle++
                    }
                } else {
                    compose.runOnIdle { vm().tutorial.fast = true }
                    awaitDemo(60_000)
                }
                advanceMain(250)
                assertEquals("${i + 1} / ${group.steps.size}", stepText())
                found = found || target() == step.anchor
                if (step.anchor != TutorialAnchor.CANVAS && !found) problems += "${group.id} ${i + 1}: ${compose.activity.getString(step.title)} (${step.anchor}) ekranda yok"
                if (out != null) {
                    // Tuval görüntüsü arka planda hazırlanır: son hali çizilene dek beklenir
                    repeat(4) { Thread.sleep(70); advanceMain(120) }
                    write(File(out, "step-${i + 1}.jpg"), grab())
                }
                next()
            }
            waitFor { !calloutShown() }
            assertEquals("${group.id}: eğitim bitince tuval eski haline döner", before, live().strokes.size)
            assertTrue(group.id in vm().tutorial.completed.value)
            if (record) File(out, "marks.tsv").writeText(marks.joinToString("\n"))
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun artistic() = play(CanvasKind.SIMPLE_ART)
    @Test fun vector() = play(CanvasKind.ART)
    @Test fun comic() = play(CanvasKind.COMIC)
    @Test fun notes() = play(CanvasKind.NOTES)

    /** Gruplar amaca göre: tekrar eden kimlik yok, adında sürüm ya da "yenilik" yok, her aracın açıklaması var. */
    @Test
    fun catalog() {
        val ctx = compose.activity
        val res = ctx.resources
        fun key(id: Int) = res.getResourceEntryName(id)
        val ids = HashSet<String>()
        for (kind in listOf(CanvasKind.SIMPLE_ART, CanvasKind.ART, CanvasKind.COMIC, CanvasKind.NOTES, CanvasKind.KIDS)) {
            val groups = TutorialScripts.groups(kind)
            assertTrue("$kind", groups.size >= if (kind == CanvasKind.KIDS) 3 else 8)
            for (g in groups) {
                assertTrue(g.id, ids.add(g.id))
                for (text in listOf(ctx.getString(g.title), ctx.getString(g.summary))) assertTrue(text, !Regex("(?i)\\bv\\d|yenilik|\\d+\\.\\d+").containsMatchIn(text))
                g.steps.forEach { s -> TutorialAnchor.toolName(s.anchor)?.let { assertEquals(s.title, it); assertEquals(ToolDescriptions.helpOf(it), s.body) } }
            }
        }
        docs?.let { dir ->
            val json = org.json.JSONObject()
            fun one(g: TutorialGroup) = org.json.JSONObject().put("id", g.id).put("title", key(g.title)).put("summary", key(g.summary)).put(
                "steps", org.json.JSONArray(g.steps.map { s -> org.json.JSONObject().put("title", key(s.title)).put("body", key(s.body)).put("tool", ToolDescriptions.helpOf(s.title) == s.body).put("anchor", if (TutorialAnchor.toolName(s.anchor) != null) "tool" else s.anchor).put("mode", s.mode?.name ?: "") }),
            )
            for (kind in CanvasKind.entries) if (kind != CanvasKind.SIMPLE_NOTES) json.put(kind.name, org.json.JSONArray(TutorialScripts.groups(kind).map(::one)))
            dir.mkdirs(); File(dir, "catalog.json").writeText(json.toString(1))
        }
    }
}
