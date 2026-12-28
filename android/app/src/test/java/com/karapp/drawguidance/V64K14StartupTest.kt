package com.karapp.drawguidance

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.platform.Startup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v64 K14 açılış ölçümü: ikincil işler ilk kareyi bekler; işaretler süreç başlangıcından sayılır. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K14StartupTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @org.junit.After fun tearDown() = org.koin.core.context.stopKoin()

    @Test
    fun marksAndGate() {
        Startup.begin(processStart = 1_000, now = 1_100)
        Startup.mark("uygulama", now = 1_180); Startup.mark("uygulama", now = 1_900); Startup.mark("etkinlik", now = 1_260)
        assertEquals("uygulama 180 ms, etkinlik 260 ms", Startup.summary())
        assertFalse("ilk kare gelmeden süre dolar", Startup.awaitFirstFrame(20))
        val t = Thread { Thread.sleep(50); Startup.firstFrame() }.apply { start() }
        assertTrue("ilk kare beklemeyi bitirir", Startup.awaitFirstFrame(5_000)); t.join()
        assertTrue("ilk kare" in Startup.summary()); assertTrue(Startup.awaitFirstFrame(0))
        // başlangıç okunamazsa (Android 6) uygulama sınıfından sayılır
        Startup.begin(processStart = 0, now = 500); Startup.mark("a", now = 520); assertEquals("a 20 ms", Startup.summary())
    }

    @Test
    fun activityReportsItsFirstFrame() {
        compose.waitForIdle()
        Startup.begin(); compose.runOnUiThread { Startup.watch(compose.activity); compose.activity.window.decorView.invalidate() }
        val end = System.currentTimeMillis() + 5_000
        while (!Startup.awaitFirstFrame(10) && System.currentTimeMillis() < end) { compose.runOnUiThread { compose.activity.window.decorView.viewTreeObserver.dispatchOnDraw() }; compose.waitForIdle() }
        assertTrue(Startup.summary(), "ilk kare" in Startup.summary())
    }

    /** Açılış profili: kurallar geçerli biçimde ve adı geçen sınıflar projede var (yeniden adlandırılınca güncellensin). */
    @Test
    fun baselineProfileNamesExist() {
        val rules = File("src/main/baseline-prof.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue(rules.size > 300)
        val form = Regex("""(HSP)?L[\w/]+(\$\*\*)?;(->\*\*\(\*\*\)\*\*)?""")
        val bad = rules.filterNot { form.matches(it) }; assertEquals(emptyList<String>(), bad)
        val missing = rules.map { it.removePrefix("HSP").removePrefix("L").substringBefore(';').removeSuffix("\$**").replace('/', '.') }.distinct().filter { n -> runCatching { Class.forName(n, false, javaClass.classLoader) }.isFailure }
        assertEquals("src/main/baseline-prof.txt içinde olmayan sınıflar", emptyList<String>(), missing)
    }
}
