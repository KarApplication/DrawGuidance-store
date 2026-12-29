package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.PageAnimExport
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.state.PageAnimController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun shape(id: String, kind: String, x: Float, y: Float, w: Float, h: Float): Stroke = ShapeFactory.build(
    ShapeLibrary.PREFIX + kind, Offset(x, y), Offset(x + w, y + h), ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = id, order = 0,
)!!

/** v64 K13 (F7) sayfanın GIF olarak yazılması: bütün şekiller birlikte, seçili alan, sayfalar, hedef boyut, durdurma. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V64K13PageAnimExportTest {
    @After fun tearDown() = stopKoin()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val exporter = ImageExporter(context, useGallery = false)
    private val a = shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f)
    private val b = shape("b", "sci.geo.cube_net", 420f, 60f, 340f, 255f)
    private val c = shape("c", "sci.chem.ph_scale", 60f, 100f, 600f, 190f)
    private val canvas = CanvasUi("c", "Not", 800, 400, "#FFFFFF", false, listOf(listOf(a, b), listOf(c)), 0, 0)
    private fun item(s: Stroke) = PageAnim.item(s.id, ShapeRegistry.paramModel(s.shape!!.kind)!!, s.shape!!.params.orEmpty())!!
    private val base = PageAnimExport.Options(side = 360, fps = 10, seconds = 2, items = mapOf(0 to listOf(item(a), item(b)), 1 to listOf(item(c))), fileName = "deneme")
    private fun run(o: PageAnimExport.Options, cancelled: () -> Boolean = { false }) = PageAnimExport.encode(context, exporter, canvas, o, cancelled = cancelled)

    private class Gif(b: ByteArray) {
        val w = u(b, 6) or (u(b, 7) shl 8); val h = u(b, 8) or (u(b, 9) shl 8)
        var frames = 0; var delay = 0; val loops = String(b, Charsets.ISO_8859_1).contains("NETSCAPE2.0")
        init {
            var i = 13 + 3 * (1 shl ((u(b, 10) and 7) + 1)); fun skip(s: Int): Int { var j = s; while (u(b, j) != 0) j += u(b, j) + 1; return j + 1 }
            while (u(b, i) != 0x3B) if (u(b, i) == 0x21) { if (u(b, i + 1) == 0xF9) delay += u(b, i + 4) or (u(b, i + 5) shl 8); i = skip(i + 2) } else { frames++; i = skip(i + 11) }
        }
        private fun u(b: ByteArray, i: Int) = b[i].toInt() and 255
    }

    @Test
    fun wholePageEveryShapeMoves() {
        val r = run(base)!!; val g = Gif(r.files.single().readBytes())
        assertEquals("deneme.gif", r.files[0].name); assertEquals(360, g.w); assertEquals(180, g.h); assertEquals(200, g.delay); assertTrue(g.loops); assertTrue("${g.frames}", g.frames in 15..20)
        assertTrue("${r.bytes} < ${r.before}", r.bytes < r.before); assertTrue(r.fits)
        val e = PageAnimExport.estimate(exporter, canvas, base); assertTrue("tahmin ${e.bytes} gerçek ${r.bytes}", e.bytes in r.bytes / 3..r.bytes * 3); assertEquals(2.0, e.seconds, 1e-9)
        // hiçbiri dahil değilse tek kare
        val still = run(base.copy(items = base.items.mapValues { (_, l) -> l.map { it.copy(include = false) } }))!!; assertEquals(1, Gif(still.files[0].readBytes()).frames)
        // yalnız biri: dosya küçülür; bir kez oynayan
        val one = run(base.copy(items = mapOf(0 to listOf(item(a), item(b).copy(include = false))), loop = false))!!; assertTrue(one.bytes < r.bytes); assertFalse(Gif(one.files[0].readBytes()).loops)
    }

    @Test
    fun pagesSelectionTransparencyTargetAndCancel() {
        val joined = run(base.copy(pages = listOf(0, 1)))!!; assertEquals(1, joined.files.size); assertEquals(400, Gif(joined.files[0].readBytes()).delay)
        val apart = run(base.copy(pages = listOf(0, 1), joined = false))!!; assertEquals(listOf("deneme-1.gif", "deneme-2.gif"), apart.files.map { it.name }); assertTrue(apart.files.all { Gif(it.readBytes()).delay == 200 })
        val crop = run(base.copy(crop = listOf(420f, 60f, 760f, 315f)))!!; val g = Gif(crop.files[0].readBytes()); assertEquals(360, g.w); assertEquals(270, g.h)
        assertTrue(run(base.copy(transparent = true, seconds = 1))!!.files[0].length() > 0)
        val auto = PageAnimExport.estimate(exporter, canvas, base.copy(seconds = 0)); assertEquals("küp açınımı 8 sn", 8.0, auto.seconds, 0.01)
        var n = 0; assertNull(run(base) { ++n > 3 })
        // sınır: 720 px, 24 kare, 30 sn 1 MB'a iner
        val o = base.copy(side = 720, fps = 24, seconds = 5, quality = PageAnim.Quality.HIGH, targetMb = 1); val big = run(o)!!; assertTrue("${big.bytes} ${big.side} ${big.fps}", big.fits && big.bytes <= 1_000_000)
    }
}

/** v64 K13 (F7) Kaydet penceresinin Canlandırma sekmesi. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K13PageAnimUiTest : V33EditorBase() {
    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun click(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)

    private fun open(vararg s: Stroke) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { val repo = GlobalContext.get().get<CanvasRepository>(); val c = repo.createCanvas("Ders", 800, 400, "#FFFFFF", false, kind = CanvasKind.NOTES); repo.saveStrokes(c.localId, listOf(s.toList())) }
        waitForText("Ders"); compose.onNodeWithText("Ders").performClick()
        waitFor { compose.onAllNodesWithTag("drawing_canvas").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun questionItemsAndExport() {
        open(shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f), shape("b", "sci.geo.cube_net", 420f, 60f, 340f, 255f))
        compose.runOnIdle { assertTrue(CanvasEditViewModel.SaveTab.PAGE_ANIM in vm().saveTabs()); vm().openUnifiedSave(); vm().selectSaveTab(CanvasEditViewModel.SaveTab.PAGE_ANIM) }
        waitFor { has("page_anim") && has("pa_yes") }; waitFor { has("pa_estimate") }
        val ctl = { vm().pageAnim }
        // Hayır: hareket yok, resim/PDF önerilir, kaydet kapalı
        click("pa_no"); waitFor { has("pa_none") && has("pa_as_image") }; assertFalse(ctl().ui.value.moves)
        // Seç: şekil başına ayar
        click("pa_pick"); waitFor { has("pa_item_sci.geo.cube_net") && has("pa_item_sci.phys.pendulum") }
        click("pa_include_sci.geo.cube_net"); waitFor { ctl().ui.value.listed.first { it.id == "b" }.include.not() }
        waitFor { compose.onAllNodesWithTag("pa_speed_2.0", useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        click("pa_speed_2.0"); waitFor { ctl().ui.value.listed.first { it.id == "a" }.speed == 2.0 }
        click("pa_dont_ask"); waitFor { has("pa_show_ask") && !has("pa_dont_ask") }
        click("pa_side_360"); click("pa_fps_10"); click("pa_target_1"); waitFor { ctl().ui.value.options.let { it.side == 360 && it.fps == 10 && it.targetMb == 1 } }
        waitFor { has("pa_estimate") }
        click("pa_save"); var seen = false; waitFor(90_000) { val st = ctl().state.value; if (st !is PageAnimController.State.Idle) seen = true; seen && st is PageAnimController.State.Idle }
        assertTrue(java.io.File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "pageanim").listFiles()!!.single().length() > 0)
        // v66 kayıt Kaydedilenler'e girer ve pencere kapanır
        val saved = runBlocking { GlobalContext.get().get<com.karapp.drawguidance.data.images.SavedImageDao>().observeAll().first() }
        assertEquals(listOf("GIF"), saved.map { it.typeLabel }); assertTrue(saved[0].sizeBytes > 0)
        waitFor { !has("page_anim") }
        val o = ctl().request()!!; assertNotNull(o.items[0]); assertEquals(listOf(true, false), o.items[0]!!.map { it.include })
    }

    /** Canlandırılacak şekil yoksa sekme görünmez. */
    @Test
    fun hiddenWithoutAnimatableShapes() {
        open(shape("a", "sci.geo.incircle", 40f, 40f, 300f, 300f))
        compose.runOnIdle { assertFalse(CanvasEditViewModel.SaveTab.PAGE_ANIM in vm().saveTabs()) }
    }
}
