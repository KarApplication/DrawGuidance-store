package com.karapp.drawguidance

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.PanelTab
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.sin

/** Masaüstü prototipi için başvuru: Ana sayfadan başlayan uygulama. */
class DesktopRefApp : TestDrawGuidanceApp() {
    override val startOnHome: Boolean = true
}

/**
 * Masaüstü (Windows) prototipinin örnek aldığı mobil yatay ekranlar (DG_SHOTS klasörüne PNG):
 * ana sayfa, sol menü sekmeleri ve her tuval türünün düzenleyicisi ile alt panelleri.
 */
abstract class DesktopRefBase : V47MenuBase() {
    private fun dgRepo() = GlobalContext.get().get<CanvasRepository>()

    private fun wave(id: String, color: String, y: Float, order: Int, type: BrushType = BrushType.INK_PEN, size: Float = 8f) =
        Stroke(id, (0..40).map { i -> StrokePoint(80f + i * 21f, y + sin(i / 40f * 6.28f) * 60f) }, color, type, size, 1f, order)

    private fun seed(name: String, kind: CanvasKind) = runBlocking {
        val c = dgRepo().createCanvas(name, 1000, 1414, "#FFFFFF", aiEnabled = true, kind = kind)
        dgRepo().saveStrokes(
            c.localId,
            listOf(listOf(wave("a", "#5A5BD8", 300f, 0), wave("b", "#E0457B", 600f, 1), wave("c", "#10B981", 900f, 2))),
        )
        c
    }

    private fun click(text: String): Boolean {
        val nodes = compose.onAllNodes(hasText(text))
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        nodes[0].performClick()
        settle()
        return true
    }

    private fun clickTag(tag: String): Boolean {
        val nodes = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true)
        if (nodes.fetchSemanticsNodes().isEmpty()) return false
        runCatching { nodes[0].performSemanticsAction(SemanticsActions.OnClick) }.onFailure { nodes[0].performClick() }
        settle()
        return true
    }

    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
    }

    private fun safeShot(name: String) = runCatching { settle(); shot(name) }

    @Test
    fun mainScreens() {
        seed("Gün batımı", CanvasKind.ART)
        seed("Fen notu", CanvasKind.NOTES)
        seed("Kahraman", CanvasKind.COMIC)
        waitForText("Yeni oluştur")
        safeShot("01-ana-sayfa")
        if (clickTag("home_new_simple")) safeShot("02-ana-sayfa-basit-liste")
        if (clickTag("home_new_advanced")) safeShot("03-ana-sayfa-gelismis-liste")
        clickTag("home_new_advanced")
        for ((tab, file) in listOf(
            "Tuvallerim" to "04-tuvallerim", "Kaydedilenler" to "05-kaydedilenler",
            "3B Çizim" to "06-3b-cizim-liste", "Ayarlar" to "07-ayarlar",
        )) {
            if (click(tab)) safeShot(file)
        }
    }

    @Test
    fun editors() {
        val kinds = listOf(
            "Vektörel" to CanvasKind.ART, "Çizim" to CanvasKind.SIMPLE_ART, "Not" to CanvasKind.NOTES,
            "Çizgi roman" to CanvasKind.COMIC, "Çocuk" to CanvasKind.KIDS,
        )
        waitForText("Yeni oluştur")
        click("Tuvallerim")
        for ((i, pair) in kinds.withIndex()) {
            val (label, kind) = pair
            val name = "$label tuvali"
            runCatching {
                seed(name, kind)
                waitForText(name)
                compose.onAllNodes(hasText(name))[0].performClick()
                waitFor { exists("drawing_canvas") }
                settle()
                val p = "1${i}-${kind.name.lowercase()}"
                safeShot("$p-0-duzenleyici")
                for (tab in PanelTab.entries) {
                    if (clickTag("panel_btn_${tab.name}")) safeShot("$p-panel-${tab.name.lowercase()}")
                    compose.runOnIdle { vm().closePanel() }
                }
                runCatching { mode("Ekle"); safeShot("$p-ekle") }
                runCatching { mode("Düzenle"); safeShot("$p-duzenle") }
                runCatching { mode("Seç"); safeShot("$p-sec") }
                closeCanvas()
            }.onFailure { println("düzenleyici $label: $it") }
        }
    }

    @Test
    fun sketch3d() {
        waitForText("Yeni oluştur")
        clickTag("home_new_advanced")
        if (clickTag("new_kind_3D")) {
            safeShot("20-3b-ad")
            click("Oluştur")
            settle()
            Thread.sleep(500)
            safeShot("21-3b-duzenleyici")
        }
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DesktopRefApp::class, qualifiers = "w1280dp-h800dp-land-mdpi")
class DesktopRefTabletTest : DesktopRefBase()

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DesktopRefApp::class, qualifiers = "w891dp-h411dp-land-xhdpi")
class DesktopRefPhoneTest : DesktopRefBase()
