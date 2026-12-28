package com.karapp.drawguidance

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.play.core.splitinstall.model.SplitInstallErrorCode
import com.karapp.drawguidance.data.settings.LanguageDownloads
import com.karapp.drawguidance.data.settings.LanguagePackState
import com.karapp.drawguidance.i18n.AppLanguage
import com.karapp.drawguidance.i18n.LanguagePacks
import com.karapp.drawguidance.ui.screens.settings.LanguagePickerSheet
import com.karapp.drawguidance.ui.screens.settings.matchesLanguage
import com.karapp.drawguidance.ui.screens.settings.orderLanguages
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v66 dil paketlerinin durum akışı: gerçek ilerleme, sıra, hata ve yeniden deneme. */
@OptIn(ExperimentalCoroutinesApi::class)
class V66LanguageDownloadsTest {
    /** Elle yürütülen indirme: test yüzdeyi ve sonucu kendisi verir. */
    private class Fake(installed: Set<AppLanguage>) {
        val onDevice = installed.toMutableSet()
        val calls = mutableListOf<AppLanguage>()
        val progress = HashMap<AppLanguage, (Float) -> Unit>()
        val results = HashMap<AppLanguage, CompletableDeferred<LanguagePacks.Result>>()
        val downloads = LanguageDownloads(TestScope(UnconfinedTestDispatcher()), { it in onDevice }, ::fetch)

        private suspend fun fetch(lang: AppLanguage, activity: () -> Activity?, report: (Float) -> Unit): LanguagePacks.Result {
            calls += lang
            progress[lang] = report
            return CompletableDeferred<LanguagePacks.Result>().also { results[lang] = it }.await()
        }

        fun state(l: AppLanguage) = downloads.states.value[l]
        fun finish(l: AppLanguage, r: LanguagePacks.Result) { results.getValue(l).complete(r) }
    }

    @Test
    fun progressFollowsTheDownloadThenLanguageBecomesReady() {
        val f = Fake(setOf(AppLanguage.EN, AppLanguage.TR))
        f.downloads.refresh()
        assertEquals(LanguagePackState.Installed, f.state(AppLanguage.TR))
        assertEquals(LanguagePackState.NotInstalled, f.state(AppLanguage.JA))
        f.downloads.download(AppLanguage.JA)
        assertEquals("boyut bildirilmeden yüzde uydurulmaz", LanguagePackState.Downloading(null), f.state(AppLanguage.JA))
        for (p in listOf(0f, 0.37f, 1f)) {
            f.progress.getValue(AppLanguage.JA)(p)
            assertEquals(LanguagePackState.Downloading(p), f.state(AppLanguage.JA))
        }
        // %100 inmiş ama kurulum bitmemişse dil hâlâ hazır değil; yenileme de süren indirmeyi bozmaz
        f.downloads.refresh()
        assertEquals(LanguagePackState.Downloading(1f), f.state(AppLanguage.JA))
        f.finish(AppLanguage.JA, LanguagePacks.Result.Installed)
        assertEquals(LanguagePackState.Installed, f.state(AppLanguage.JA))
        assertTrue(f.downloads.downloadedNow(AppLanguage.JA))
        assertFalse(f.downloads.downloadedNow(AppLanguage.TR))
        // Gecikmiş ilerleme bildirimi bitmiş durumu bozmaz; süreç yeniden başlayana dek de kurulu sayılır
        f.progress.getValue(AppLanguage.JA)(0.5f)
        f.downloads.refresh()
        assertEquals(LanguagePackState.Installed, f.state(AppLanguage.JA))
    }

    @Test
    fun failureIsKeptAndRetryDownloadsAgain() {
        val f = Fake(setOf(AppLanguage.EN))
        f.downloads.refresh()
        f.downloads.download(AppLanguage.KO)
        f.progress.getValue(AppLanguage.KO)(0.6f)
        f.finish(AppLanguage.KO, LanguagePacks.Result.Failed(LanguagePacks.Failure.NETWORK))
        assertEquals(LanguagePackState.Failed(LanguagePacks.Failure.NETWORK), f.state(AppLanguage.KO))
        f.downloads.refresh()
        assertEquals("hata Ayarlar yeniden açılınca da görünür", LanguagePackState.Failed(LanguagePacks.Failure.NETWORK), f.state(AppLanguage.KO))
        f.downloads.download(AppLanguage.KO)
        assertEquals("yeniden denemede yüzde baştan başlar", LanguagePackState.Downloading(null), f.state(AppLanguage.KO))
        f.finish(AppLanguage.KO, LanguagePacks.Result.Installed)
        assertEquals(LanguagePackState.Installed, f.state(AppLanguage.KO))
        assertEquals(listOf(AppLanguage.KO, AppLanguage.KO), f.calls)
    }

    @Test
    fun downloadsWaitInLineAndNeverStartTwice() {
        val f = Fake(setOf(AppLanguage.EN))
        f.downloads.refresh()
        f.downloads.download(AppLanguage.JA)
        f.downloads.download(AppLanguage.JA)
        f.downloads.download(AppLanguage.RU)
        f.downloads.download(AppLanguage.EN)
        assertEquals("Play tek oturuma izin verir: ikinci dil sırada", listOf(AppLanguage.JA), f.calls)
        assertEquals(LanguagePackState.Downloading(null), f.state(AppLanguage.RU))
        f.finish(AppLanguage.JA, LanguagePacks.Result.Failed(LanguagePacks.Failure.STORAGE))
        assertEquals("öndeki başarısız olsa da sıradaki başlar", listOf(AppLanguage.JA, AppLanguage.RU), f.calls)
        f.finish(AppLanguage.RU, LanguagePacks.Result.Installed)
        assertEquals(LanguagePackState.Installed, f.state(AppLanguage.RU))
    }

    @Test
    fun playNumbersAndErrorsAreMapped() {
        assertEquals(null, LanguagePacks.fraction(0, 0))
        assertEquals(0.25f, LanguagePacks.fraction(50, 200)!!, 0f)
        assertEquals(1f, LanguagePacks.fraction(300, 200)!!, 0f)
        assertEquals(LanguagePacks.Failure.NETWORK, LanguagePacks.reason(SplitInstallErrorCode.NETWORK_ERROR))
        assertEquals(LanguagePacks.Failure.STORAGE, LanguagePacks.reason(SplitInstallErrorCode.INSUFFICIENT_STORAGE))
        assertEquals(LanguagePacks.Failure.UNAVAILABLE, LanguagePacks.reason(SplitInstallErrorCode.PLAY_STORE_NOT_FOUND))
    }

    @Test
    fun orderAndSearch() {
        val order = orderLanguages(AppLanguage.TR) { it == AppLanguage.TR || it == AppLanguage.EN }
        assertEquals(listOf(AppLanguage.TR, AppLanguage.EN), order.take(2))
        assertEquals(AppLanguage.entries.size, order.toSet().size)
        assertTrue(matchesLanguage(AppLanguage.JA, AppLanguage.TR, "japonca"))
        assertTrue(matchesLanguage(AppLanguage.JA, AppLanguage.TR, "JAPANESE"))
        assertTrue(matchesLanguage(AppLanguage.TR, AppLanguage.EN, "turkce"))
        assertTrue(matchesLanguage(AppLanguage.RU, AppLanguage.TR, "русс"))
        assertFalse(matchesLanguage(AppLanguage.RU, AppLanguage.TR, "japonca"))
    }
}

/** v66 dil penceresi: dört durumun görünüşü, inerken seçilememe, hatada yeniden deneme. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V66LanguagePickerUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val states = mutableStateOf<Map<AppLanguage, LanguagePackState>>(
        AppLanguage.entries.associateWith { LanguagePackState.NotInstalled } + mapOf(
            AppLanguage.TR to LanguagePackState.Installed, AppLanguage.EN to LanguagePackState.Installed,
            AppLanguage.JA to LanguagePackState.Downloading(0.45f), AppLanguage.KO to LanguagePackState.Failed(LanguagePacks.Failure.NETWORK),
            AppLanguage.RU to LanguagePackState.Downloading(null),
        ),
    )
    private val downloaded = mutableListOf<AppLanguage>()
    private val selected = mutableListOf<AppLanguage>()

    private fun open(dark: Boolean = false) = compose.setContent {
        DrawGuidanceTheme(darkTheme = dark) { LanguagePickerSheet(AppLanguage.TR, states.value, {}, { downloaded += it }, { selected += it }) }
    }

    @org.junit.After fun tearDown() = org.koin.core.context.stopKoin()

    /** DG_SHOTS klasörüne ekran görüntüsü (alt pencere ayrı penceredir: bütün pencereler sırayla çizilir). */
    private fun shot(name: String) {
        val dir = System.getenv("DG_SHOTS")?.takeIf { it.isNotBlank() } ?: return
        compose.waitForIdle()
        val root = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(root.width, root.height, android.graphics.Bitmap.Config.ARGB_8888)
        compose.runOnUiThread {
            val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val views = (global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<android.view.View>).toList()
            val canvas = android.graphics.Canvas(bitmap)
            views.filter { it.width > 0 && it.isShown }.forEach { v ->
                val at = IntArray(2).also(v::getLocationOnScreen)
                canvas.save(); canvas.translate(at[0].toFloat(), at[1].toFloat()); v.draw(canvas); canvas.restore()
            }
        }
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Dil sayısı ekrana sığmaz: satır önce görünür alana getirilir. */
    private fun row(l: AppLanguage) = compose.run {
        onNodeWithTag("language_list").performScrollToNode(hasTestTag("language_${l.code}"))
        onNodeWithTag("language_${l.code}")
    }

    private fun state(l: AppLanguage) = row(l).let { compose.onNodeWithTag("language_state_${l.code}", useUnmergedTree = true) }
        .fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)!!.joinToString("") { it.text }

    private fun ring(l: AppLanguage) = row(l).let { compose }.onAllNodes(
        hasAnyAncestor(hasTestTag("language_mark_${l.code}")) and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
        useUnmergedTree = true,
    ).fetchSemanticsNodes().firstOrNull()?.config?.getOrNull(SemanticsProperties.ProgressBarRangeInfo)

    @Test
    fun rowsShowStateAndOnlyReadyLanguagesCanBeSelected() {
        open()
        shot("v66-language-picker")
        assertTrue(state(AppLanguage.EN), state(AppLanguage.EN).endsWith("İndirildi"))
        assertTrue(state(AppLanguage.ZH), state(AppLanguage.ZH).contains("İndirilmedi"))
        assertTrue(state(AppLanguage.JA), state(AppLanguage.JA).endsWith("İndiriliyor %45"))
        assertTrue(state(AppLanguage.KO), state(AppLanguage.KO).contains("indirilemedi"))
        // Halka yalnız inen dilde ve gerçek yüzdeyle; boyut bilinmiyorken belirsiz
        assertEquals(ProgressBarRangeInfo(0.45f, 0f..1f), ring(AppLanguage.JA))
        assertEquals(ProgressBarRangeInfo.Indeterminate, ring(AppLanguage.RU))
        assertEquals(null, ring(AppLanguage.EN))
        assertEquals(null, ring(AppLanguage.ZH))
        // İnen dil seçilemez
        row(AppLanguage.JA).assertIsNotEnabled().performClick()
        assertTrue(selected.isEmpty() && downloaded.isEmpty())
        // Kurulu dil seçilir, kurulu olmayan indirilir, başarısız yeniden denenir
        row(AppLanguage.EN).assertIsEnabled().performClick()
        assertEquals(listOf(AppLanguage.EN), selected)
        row(AppLanguage.ZH).performClick()
        row(AppLanguage.KO).performClick()
        assertEquals(listOf(AppLanguage.ZH, AppLanguage.KO), downloaded)
        assertEquals(listOf(AppLanguage.EN), selected)
        // İndirme ilerler, biter: halka kalkar, satır etkinleşir ve seçilir
        states.value = states.value + (AppLanguage.JA to LanguagePackState.Downloading(0.9f))
        compose.waitForIdle()
        assertEquals(0.9f, ring(AppLanguage.JA)!!.current, 0f)
        states.value = states.value + (AppLanguage.JA to LanguagePackState.Installed)
        compose.waitForIdle()
        assertEquals(null, ring(AppLanguage.JA))
        row(AppLanguage.JA).assertIsEnabled().performClick()
        assertEquals(listOf(AppLanguage.EN, AppLanguage.JA), selected)
    }

    @Test
    fun searchFiltersAndDarkThemeRenders() {
        open(dark = true)
        shot("v66-language-picker-dark")
        compose.onNodeWithTag("language_search").performTextInput("kore")
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithTag("language_ko").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithTag("language_ja").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("language_search").performTextClearance()
        compose.onNodeWithTag("language_search").performTextInput("zzz")
        compose.waitForIdle()
        assertNotEquals(0, compose.onAllNodesWithTag("language_none").fetchSemanticsNodes().size)
    }
}
