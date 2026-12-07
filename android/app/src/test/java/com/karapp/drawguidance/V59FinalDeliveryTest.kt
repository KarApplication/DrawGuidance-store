package com.karapp.drawguidance

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.VideoSpec
import com.karapp.drawguidance.data.account.AccountRepository
import com.karapp.drawguidance.data.account.SignInResult
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.settings.RecentCanvasStore
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.challenge.ChallengeLevels
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * v59 son teslim 2: fırça penceresinde ayarlar, yeni fırça, farklı fırça olarak kaydetme ve resimden fırça (kişisel fırça
 * olarak); 3B çizimin kendiliğinden kaydı ve ana sayfada "Bırakıp kapattıkların"; dönen videonun Kaydedilenler'e
 * yazılması ve durdurulması; ilk girişte e-posta doğrulama uyarısı; çocuk görevlerinin tamamı ücretsiz.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59FinalDeliveryTest : V33EditorBase() {
    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { koin<CanvasRepository>().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun tap(tag: String) {
        waitFor { exists(tag) }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
    }

    @Test
    fun simpleBrushPickerHasSettingsAndSaveAs() {
        open("Basit fırça", CanvasKind.SIMPLE_ART)
        compose.runOnIdle { vm().setMode(EditMode.DRAW); vm().selectBrush(BrushType.MARKER); vm().openBrushPicker() }
        // Basit çizimde de ayarlar sekmesi
        tap("brush_tab_settings")
        waitFor { exists("brush_picker_settings") && exists("brush_save_as_bar") }
        compose.runOnIdle { vm().updateBrushSize(41f) }
        tap("brush_save_as")
        waitFor { exists("brush_save_as_name") }
        compose.onNodeWithTag("brush_save_as_name").performTextInput("Kalın marker")
        tap("brush_save_as_ok")
        waitFor { vm().personalBrushes.value.size == 1 }
        val b = vm().personalBrushes.value[0]
        assertEquals("Kalın marker", b.name)
        assertEquals(BrushType.MARKER, b.base)
        assertEquals(41f, b.size, 0.01f)
        // Seçimden sonra pencere açık kalır (ayarlar görülebilir)
        assertTrue(exists("brush_picker_settings") || exists("brush_save_as_done"))
    }

    @Test
    fun newBrushResetsTuningAndImageBrushIsSavedInLibrary() {
        open("Yeni fırça", CanvasKind.ART)
        compose.runOnIdle {
            vm().setMode(EditMode.DRAW)
            vm().selectBrush(BrushType.PENCIL)
            vm().updateBrushTuning { it.copy(stampAssetId = "eski") }
            vm().openBrushPicker()
        }
        tap("brush_tab_list")
        tap("brush_personal_new")
        waitFor { vm().brushSettings.value.tuning.stampAssetId == null }
        assertEquals(BrushType.PENCIL, vm().brushSettings.value.brushType)
        assertNull(vm().brushPreset.value)
        // Resimden fırça düğmesi seçim penceresinde
        compose.runOnIdle { vm().openBrushPicker() }
        tap("brush_tab_list")
        waitFor { exists("brush_personal_image") }
        // Resim seçimi (sistem penceresi) yerine doğrudan VM: kişisel fırça olarak kaydedilir ve seçilir
        val png = File(compose.activity.cacheDir, "uc.png")
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) }
            .let { bm -> png.outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        compose.runOnIdle { vm().createImageBrush(Uri.fromFile(png), saveAs = "Yaprak") }
        waitFor(20_000) { vm().personalBrushes.value.any { it.name == "Yaprak" } }
        val saved = vm().personalBrushes.value.first { it.name == "Yaprak" }
        assertNotNull(saved.params?.stampAssetId)
        assertNotNull(vm().brushSettings.value.tuning.stampAssetId)
        // Özellikler panelinde resimden fırça düğmesi yok
        compose.runOnIdle { vm().closeBrushPicker() }
        assertFalse(exists("v56_image_brush"))
    }

    private fun sketchVm(): Sketch3DViewModel {
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get(), recent = k.get())
        waitFor { vm.model.value != null }
        return vm
    }

    @Test
    fun rotatingVideoGoesToSavedAndCanBeStopped() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val vm = sketchVm()
        val out = File(compose.activity.cacheDir, "video").apply { mkdirs() }
        compose.runOnIdle { vm.exportVideo(VideoSpec(gif = true, seconds = 2), out) }
        waitFor(120_000) { vm.videoProgress.value == null }
        assertNotNull(vm.videoSavedAt.value)
        val saved = runBlocking { koin<ImagesRepository>().observeImages().first() }
        assertTrue(saved.any { it.typeLabel == "GIF" && it.canvasLocalId.startsWith("model3d:") })
        // Durdurma: kayıt yarıda kesilir, yeni giriş eklenmez
        val before = saved.size
        compose.runOnIdle { vm.exportVideo(VideoSpec(gif = true, seconds = 10), out); vm.cancelVideo() }
        waitFor(30_000) { vm.videoProgress.value == null }
        assertEquals(before, runBlocking { koin<ImagesRepository>().observeImages().first() }.size)
    }

    @Test
    fun allKidsChallengesFree() {
        assertEquals(50, ChallengeLevels.FREE_LEVELS)
        assertTrue(ChallengeLevels.all.indices.none { ChallengeLevels.isPremium(it) })
    }
}

/** Ana sayfayla açılan uygulama (karşılama ekranı yok). */
class HomeStartTestApp : TestDrawGuidanceApp() {
    override val startOnHome: Boolean = true
}

/** v59 son teslim 2: ana sayfada 3B çizimler ("Bırakıp kapattıkların") ve ilk girişte e-posta doğrulama uyarısı. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = HomeStartTestApp::class)
class V59FinalDeliveryHomeTest : V33EditorBase() {
    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    private fun tap(tag: String) {
        waitFor { exists(tag) }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
    }

    private fun sketchVm(): Sketch3DViewModel {
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get(), recent = k.get())
        waitFor { vm.model.value != null }
        return vm
    }

    @Test
    fun sketchAutosavesAndAppearsOnHome() {
        waitFor { exists("home_screen") }
        val vm = sketchVm()
        compose.runOnIdle { vm.openExample() }
        waitFor { vm.model.value?.strokes?.isNotEmpty() == true }
        val id = vm.model.value!!.id
        compose.runOnIdle { vm.autosave(exit = true) }
        val recent = koin<RecentCanvasStore>()
        waitFor(20_000) { recent.entries.value.any { it.canvasId == Sketch3DViewModel.recentKey(id) && it.closedAt > 0 } }
        // Devam kartı listenin üst kısmında; küçük ekranda görünür alana kaydırılır
        waitFor(20_000) { runCatching { compose.onNodeWithTag("home_screen").performScrollToKey("hero") }; exists("home_resume_sketch") }
        // Boş çizim kaydedilmez, listeden çıkar
        val empty = sketchVm()
        val emptyKey = Sketch3DViewModel.recentKey(empty.model.value!!.id)
        compose.runOnIdle { empty.autosave() }
        waitFor { recent.entries.value.none { it.canvasId == emptyKey } }
    }

    @Test
    fun firstSignInWithUnverifiedEmailAsksToVerify() {
        TestAccount.reset()
        waitFor { exists("home_screen") }
        runBlocking {
            val repo = koin<AccountRepository>()
            val r = repo.emailSignIn("yeni@example.com", "12345678", create = true)
            repo.complete((r as SignInResult.NeedsBirthDate).account, LocalDate.of(1990, 5, 17))
        }
        waitFor(20_000) { exists("verify_prompt") }
        tap("verify_prompt_open")
        waitFor(20_000) { exists("email_verify_card") }
        TestAccount.reset()
    }


    @Test
    fun googleSignInWithUnverifiedEmailIsNotAsked() {
        // Doğrulama yalnız e-postayla (şifreyle) girişte: Google hesabında uyarı ve kart yok
        TestAccount.reset()
        TestAccount.auth.account = TestAccount.auth.account.copy(emailVerified = false)
        waitFor { exists("home_screen") }
        runBlocking {
            val repo = koin<AccountRepository>()
            val r = repo.signIn(compose.activity, com.karapp.drawguidance.data.account.SignInMethod.GOOGLE)
            if (r is SignInResult.NeedsBirthDate) repo.complete(r.account, LocalDate.of(1990, 5, 17))
        }
        waitFor(20_000) { koin<AccountRepository>().user.value != null }
        repeat(20) { compose.mainClock.advanceTimeBy(100) }
        compose.waitForIdle()
        assertFalse(exists("verify_prompt"))
        assertFalse(koin<AccountRepository>().isPasswordUser())
        TestAccount.reset()
    }
}
