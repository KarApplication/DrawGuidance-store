package com.karapp.drawguidance

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialScripts
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialAnchor
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialV56

/**
 * v56 aşama 14 yenilik eğitimi: hızlı fırça (resim ve basit resim), kement dolgu, seçimle boyama ve katman modları baştan sona oynar;
 * katman adımı karışım modlu yeni katman açar; eğitim bitince tuval ve katmanlar eski haline döner. Not alma ve çocukta grup yok.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "w411dp-h891dp-xxhdpi")
class V56TutorialTest : V32EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun play(kind: CanvasKind, shotPrefix: String) {
        val id = "v56_new_${kind.name.lowercase()}"
        open("Eğitim $id", kind)
        val group = TutorialScripts.groups(kind).firstOrNull { it.id == id }
        assertNotNull("$kind: $id", group)
        assertEquals(id, TutorialScripts.whatsNew(kind)?.id)
        val before = live().strokes.size
        val layersBefore = vm().layers.value.size
        compose.runOnIdle { vm().tutorial.fast = true; vm().tutorial.start(group!!) }
        waitFor { calloutShown() }
        val count = group!!.steps.size
        for (i in 1..count) {
            runUntil(60_000) { vm().tutorial.ui.value?.index == i - 1 }
            awaitDemo(60_000)
            advanceMain(200)
            assertEquals(group.steps[i - 1].anchor, vm().tutorial.ui.value?.step?.anchor)
            assertEquals("$i / $count", stepText())
            if (group.steps[i - 1].anchor == TutorialAnchor.LAYERS) {
                assertTrue("katman modları adımı yeni katman açar", (vm().layers.value.size) > layersBefore)
            }
            shot("$shotPrefix-$i")
            next()
        }
        waitFor { !calloutShown() }
        assertEquals("eğitim bitince tuval eski haline döner", before, live().strokes.size)
        assertEquals("katmanlar eski haline döner", layersBefore, vm().layers.value.size)
        assertTrue(id in vm().tutorial.completed.value)
    }

    @Test fun artNew() = play(CanvasKind.ART, "v56-tut-art")
    @Test fun simpleArtNew() = play(CanvasKind.SIMPLE_ART, "v56-tut-simple-art")
    @Test fun comicNew() = play(CanvasKind.COMIC, "v56-tut-comic")

    @Test fun groupsPerKind() {
        assertEquals(56, TutorialScripts.VERSION)
        assertEquals(listOf(TutorialV56.QUICK_BRUSH, TutorialV56.LASSO_FILL, TutorialV56.LASSO_SELECT, TutorialAnchor.LAYERS),
            TutorialV56.forKind(CanvasKind.ART)!!.steps.map { it.anchor })
        assertEquals(3, TutorialV56.forKind(CanvasKind.COMIC)!!.steps.size)
        for (k in listOf(CanvasKind.NOTES, CanvasKind.SIMPLE_NOTES, CanvasKind.KIDS)) assertNull(TutorialV56.forKind(k))
    }
}
