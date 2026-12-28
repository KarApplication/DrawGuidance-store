package com.karapp.drawguidance

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.modeToolbar
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * v64 K21 web dokümantasyonunun kaynağı: uygulamanın kendi ekranlarından araç listesi ve ekran görüntüleri. Yalnız
 * `DG_DOCS=<klasör>` ortam değişkeniyle çalışır (`DG_DOCS_LANG=en` İngilizce ekranlar).
 */
abstract class V64DocsBase : V33EditorBase() {
    protected val out: File get() = File(System.getenv("DG_DOCS") ?: ".")
    protected val lang: String get() = System.getenv("DG_DOCS_LANG") ?: "tr"

    protected fun settle(times: Int = 4) = repeat(times) { Thread.sleep(60); compose.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }

    /** Açık pencereler (alt sayfa, menü) dahil bütün ekran. */
    protected fun grab(): Bitmap {
        settle()
        val root = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val views = (global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<View>).toList()
            val canvas = Canvas(bitmap)
            views.filter { it.width > 0 && it.isShown }.forEach { v ->
                val at = IntArray(2); v.getLocationOnScreen(at)
                canvas.save(); canvas.translate(at[0].toFloat(), at[1].toFloat()); v.draw(canvas); canvas.restore()
            }
        }
        return bitmap
    }

    protected fun save(name: String, bitmap: Bitmap = grab()) {
        val f = File(out, "$name.png"); f.parentFile?.mkdirs(); f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    protected fun open(kind: CanvasKind, name: String, width: Int, height: Int, pages: Int = 1) {
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val made = runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, width, height, "#FFFFFF", aiEnabled = false, kind = kind, pageCount = pages) }
        waitFor { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") }
        waitFor { vm().canvas.value?.localId == made.localId }
        settle()
    }

    protected fun label(n: SemanticsNode): String? = (n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
        ?: n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text })?.trim()?.ifEmpty { null }

    protected fun clickable(n: SemanticsNode, into: MutableList<SemanticsNode>) {
        if (n.config.contains(SemanticsActions.OnClick) && label(n) != null) into += n
        n.children.forEach { clickable(it, into) }
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DocsApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64DocsCapture : V64DocsBase() {
    private fun inventory(kind: CanvasKind) {
        assumeTrue(System.getenv("DG_DOCS") != null)
        open(kind, if (lang == "en") "My drawing" else "Çizimim", 1080, 1440)
        val lines = ArrayList<String>()
        for (mode in modeToolbar(kind)) {
            compose.runOnIdle { vm().chooseMode(mode) }; settle(6)
            save("${kind.name}/$lang/${mode.name}")
            listOf("tool_row_draw", "tool_row_context").forEach { row ->
                compose.onAllNodes(hasTestTag(row)).fetchSemanticsNodes().forEach { root ->
                    val nodes = ArrayList<SemanticsNode>(); clickable(root, nodes)
                    nodes.forEach { n -> val b = n.boundsInRoot; lines += listOf(mode.name, label(n), b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt(), n.config.getOrNull(SemanticsProperties.TestTag) ?: "").joinToString("\t") }
                }
            }
        }
        // Panel düğmeleri (Elemanlar, Katmanlar, Özellikler …)
        val panels = ArrayList<SemanticsNode>(); compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().forEach { clickable(it, panels) }
        panels.forEach { n -> lines += listOf("ALL", label(n), n.boundsInRoot.left.toInt(), n.boundsInRoot.top.toInt(), n.boundsInRoot.right.toInt(), n.boundsInRoot.bottom.toInt(), n.config.getOrNull(SemanticsProperties.TestTag) ?: "").joinToString("\t") }
        File(out, "${kind.name}/$lang/tools.tsv").writeText(lines.joinToString("\n"))
    }

    @Test fun artistic() = inventory(CanvasKind.SIMPLE_ART)
    @Test fun vector() = inventory(CanvasKind.ART)
    @Test fun comic() = inventory(CanvasKind.COMIC)
    @Test fun notes() = inventory(CanvasKind.NOTES)
}

/** 3B çizim ekranının araç listesi ve görüntüleri: her mod, yüzeye boyama ve üst menü. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DocsApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64Docs3DCapture : V64DocsBase() {
    private val lines = ArrayList<String>()

    private fun collect(mode: String) {
        save("SKETCH3D/$lang/$mode")
        val nodes = ArrayList<SemanticsNode>()
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().forEach { clickable(it, nodes) }
        nodes.forEach { n ->
            // Ekran dışındaki düğme de listelenir; yeri kaydırmadan bağımsız konumundan alınır
            val p = n.positionInRoot
            lines += listOf(mode, label(n), p.x.toInt(), p.y.toInt(), p.x.toInt() + n.size.width, p.y.toInt() + n.size.height, n.config.getOrNull(SemanticsProperties.TestTag) ?: "").joinToString("\t")
        }
    }

    @Test
    fun sketch3d() {
        assumeTrue(System.getenv("DG_DOCS") != null)
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val k = GlobalContext.get()
        val vm = com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread {
            compose.activity.setContent {
                com.karapp.drawguidance.ui.theme.DrawGuidanceTheme(darkTheme = false) { com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) }
            }
        }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.runOnIdle { vm.addPrimitive(com.karapp.drawguidance.content.model3d.PrimitiveKind.CYLINDER) }; settle(6)
        compose.runOnIdle { vm.addPrimitive(com.karapp.drawguidance.content.model3d.PrimitiveKind.SPHERE) }; settle(6)
        for (m in com.karapp.drawguidance.ui.screens.sketch3d.SketchMode.entries) {
            compose.runOnIdle { if (m.name == "SELECT") vm.selectAll(); vm.setMode(m) }; settle(10)
            collect(m.name)
        }
        compose.runOnIdle { vm.setTool(com.karapp.drawguidance.ui.screens.sketch3d.SketchTool.PAINT) }; settle(10)
        collect("PAINT")
        compose.onAllNodes(hasTestTag("sketch3d_more"))[0].performClick(); settle(10)
        collect("MENU")
        // Bölümün kapağı: hazır örnek çizim
        compose.onAllNodes(hasTestTag("sketch3d_open_example"))[0].performClick(); settle(10)
        compose.onAllNodes(hasText(compose.activity.getString(R.string.v59_example_discard_open))).let { if (it.fetchSemanticsNodes().isNotEmpty()) it[0].performClick() }
        compose.runOnIdle { vm.setMode(com.karapp.drawguidance.ui.screens.sketch3d.SketchMode.VIEW) }
        settle(40)
        save("SKETCH3D/$lang/EXAMPLE")
        File(out, "SKETCH3D/$lang/tools.tsv").writeText(lines.joinToString("\n"))
    }
}
