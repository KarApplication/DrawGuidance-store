package com.karapp.drawguidance

import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.repository.decodeBackground
import com.karapp.drawguidance.data.repository.decodePageBackgrounds
import com.karapp.drawguidance.data.share.SharePackage
import com.karapp.drawguidance.data.share.ShareWire
import com.karapp.drawguidance.data.templates.CanvasTemplates
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * v64 mağaza görselleri (yalnız DG_SHOTS verilince; dil DG_LANG): vektörel ve sanatsal çizimde hazır çalışmalar
 * (DG_PACKAGES klasöründeki `.dgpack` dosyaları, [V64ShowcaseTest] üretir), çizgi roman ve ders şablonu, 3B çizim.
 * Çerçeve ve yazılar tools/store-shots ile eklenir.
 */
abstract class V64StoreShotsBase(private val device: String) : V32EditorBase() {
    private val lang: String get() = System.getenv("DG_LANG")?.takeIf { it.isNotBlank() } ?: "tr"
    private val repo by lazy { GlobalContext.get().get<CanvasRepository>() }
    private fun name(key: String) = File(System.getenv("DG_PACKAGES")!!, "names.txt").readLines().map { it.split('|') }.let { r -> r.first { it[0] == key }[r[0].indexOf(lang)] }

    private fun enter(name: String) {
        waitFor { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
        settleFor(3500)
    }

    private fun openPackage(id: String) {
        waitFor { compose.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val p = SharePackage.decode(ShareWire.decode(File(System.getenv("DG_PACKAGES")!!, "$id.dgpack").readBytes()))
        val name = name(id)
        runBlocking {
            val doc = ContentCodec.decodeDocument(p.content)
            val c = repo.createCanvas(name, p.header.width, p.header.height, p.header.backgroundColorHex, aiEnabled = false, kind = CanvasKind.parse(p.header.canvasKind))
            repo.saveDocument(c.localId, doc.pages, c.width, c.height, true, p.header.backgroundColorHex, 0, doc.layers)
            repo.saveBackgroundSpec(c.localId, decodeBackground(p.header.background), decodePageBackgrounds(p.header.background, doc.pages.size))
        }
        enter(name)
    }

    private fun openTemplate(id: String) {
        waitFor { compose.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val e = CanvasTemplates.find(id)!!
        val name = CanvasTemplates.name(e)
        runBlocking { repo.createFromTemplate(name, e.canvasKind!!, false, CanvasTemplates.prepare(id, name)!!) }
        enter(name)
    }

    private fun take(scene: String) { settleFor(1500); shot("$lang-$device-$scene") }
    private fun wanted(scene: String) = assumeTrue(System.getenv("DG_SHOTS") != null && (System.getenv("DG_ONLY") ?: "vektor-1,vektor-2,sanat-1,sanat-2,cizgi-roman,not,cocuk,3b").split(',').contains(scene))

    @Test fun vector1() { wanted("vektor-1"); openPackage("vector-city"); compose.runOnIdle { vm().chooseMode(EditMode.ADD) }; take("vektor-1") }

    @Test
    fun vector2() {
        wanted("vektor-2"); openPackage("vector-isometric")
        compose.runOnIdle { vm().chooseMode(EditMode.EDIT_PICK) }
        take("vektor-2")
    }

    @Test fun art1() { wanted("sanat-1"); openPackage("art-lighthouse"); compose.runOnIdle { vm().chooseMode(EditMode.DRAW) }; take("sanat-1") }

    @Test
    fun art2() {
        wanted("sanat-2"); openPackage("art-sunflowers")
        compose.runOnIdle { vm().chooseMode(EditMode.DRAW); vm().quickBrush.setOpen(true) }
        take("sanat-2")
    }

    @Test fun comic() { wanted("cizgi-roman"); openTemplate("comic_story_chase"); take("cizgi-roman") }
    @Test fun notes() { wanted("not"); openTemplate("notes_physics"); take("not") }
    // Çevrilen öteki şablonların yerleşim denetimi (mağazada kullanılmaz)
    @Test fun chemistry() { wanted("kimya"); openTemplate("notes_chemistry"); take("kimya") }
    @Test fun shopping() { wanted("alisveris"); openTemplate("simple_shopping"); take("alisveris") }
    @Test fun exam() { wanted("sinav"); openTemplate("simple_exam"); take("sinav") }
    @Test fun kids() { wanted("cocuk"); openPackage("kids-ocean"); take("cocuk") }

    @Test
    fun sketch3d() {
        wanted("3b")
        waitFor { compose.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val k = GlobalContext.get()
        val vm = com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread {
            compose.activity.setContent {
                com.karapp.drawguidance.ui.theme.DrawGuidanceTheme(darkTheme = false) { com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) }
            }
        }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.runOnIdle { vm.openExample() }
        settleFor(4000)
        take("3b")
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = StoreShotsApp::class, qualifiers = "tr-w393dp-h852dp-xxhdpi")
class V64StorePhoneShotsTest : V64StoreShotsBase("phone")

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = StoreShotsApp::class, qualifiers = "tr-w834dp-h1194dp-xhdpi")
class V64StoreTabletShotsTest : V64StoreShotsBase("tablet")
