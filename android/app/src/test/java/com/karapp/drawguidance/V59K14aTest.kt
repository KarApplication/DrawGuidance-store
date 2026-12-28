package com.karapp.drawguidance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.image.FilterKind
import com.karapp.drawguidance.content.image.FilterSpec
import com.karapp.drawguidance.content.image.GradientMap
import com.karapp.drawguidance.content.image.ImageFilters
import com.karapp.drawguidance.data.billing.Entitlements
import com.karapp.drawguidance.data.billing.PremiumFeature
import com.karapp.drawguidance.data.billing.PremiumRules
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.ui.premium.LocalPremium
import com.karapp.drawguidance.ui.premium.PremiumAccess
import com.karapp.drawguidance.ui.screens.canvasedit.components.FilterControls
import com.karapp.drawguidance.ui.screens.canvasedit.components.GradientMapControls
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** v59 K14a filtreler ve gradyan harita: Premium kuralları, metinler ve arayüz. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59K14aTest {
    @get:Rule val compose = createComposeRule()

    @After fun tearDown() = org.koin.core.context.stopKoin()

    @Test
    fun premiumRules() {
        assertFalse(PremiumRules.isAdvancedPhotoFilter(FilterKind.MOTION_BLUR))
        assertFalse(PremiumRules.isAdvancedPhotoFilter(FilterKind.BLOOM))
        assertTrue(PremiumRules.isAdvancedPhotoFilter(FilterKind.GLITCH))
        assertTrue(PremiumRules.isAdvancedPhotoFilter(FilterKind.CHROMATIC))
        assertTrue(PremiumRules.isAdvancedPhotoFilter(FilterKind.PERSPECTIVE_BLUR))
        assertFalse(PremiumRules.isAdvancedGradient("noir"))
        assertFalse(PremiumRules.isAdvancedGradient("sunset"))
        assertEquals(6, ImageFilters.PRESETS.count { PremiumRules.isAdvancedGradient(it.id) })
    }

    @Test
    fun stringsInAllLanguages() {
        val keys = listOf("v59_filters_title", "v59_filter_motion_blur", "v59_filter_glitch", "v59_gm_title", "v59_gm_strength") +
            ImageFilters.PRESETS.map { "v59_gm_${it.id}" }
        listOf("values-tr", "values", "values-ar", "values-hi", "values-ja", "values-kk", "values-ko", "values-ru", "values-zh").forEach { d ->
            val xml = File("src/main/res/$d/strings_v59.xml").readText()
            keys.forEach { k -> assertTrue("$d: $k", "name=\"$k\"" in xml) }
        }
        // iOS metinleri aynı kaynaktan: Türkçe ve İngilizce uygulamanın içinde, öteki diller indirilen paket (packs.json)
        val lang = File("../../ios/DrawGuidance/Resources/Lang")
        listOf("tr", "en").forEach { l -> assertTrue("ios: $l", File(lang, "$l.strings.lzfse").length() > 10_000) }
        val packs = File(lang, "packs.json").readText()
        listOf("ar", "hi", "ja", "kk", "ko", "ru", "zh-Hans").forEach { l -> assertTrue("ios: $l", "\"$l\"" in packs) }
    }

    @Test
    fun filterControlsChangeSpec() {
        var spec by mutableStateOf(FilterSpec())
        compose.setContent { DrawGuidanceTheme(darkTheme = false) { FilterControls(spec, { _, s -> spec = s }) } }
        compose.onNodeWithTag("v59_filter_MOTION_BLUR").performClick()
        compose.waitForIdle()
        assertEquals(FilterKind.MOTION_BLUR, spec.kind)
        assertTrue(compose.onAllNodesWithTag("v59_filter_angle").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("v59_filter_GLITCH").performClick()
        compose.waitForIdle()
        val seed = spec.seed
        compose.onNodeWithTag("v59_filter_reseed").performClick()
        compose.waitForIdle()
        assertTrue(spec.seed != seed)
        compose.onNodeWithTag("v59_filter_CHROMATIC").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithTag("v59_filter_cx").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun freeUserIsBlockedFromPremiumFilterAndGradient() {
        var spec by mutableStateOf(FilterSpec())
        var map by mutableStateOf<GradientMap?>(null)
        var asked: PremiumFeature? = null
        compose.setContent {
            val access = remember { PremiumAccess(Entitlements.FREE, CanvasKind.ART) { asked = it } }
            CompositionLocalProvider(LocalPremium provides access) {
                DrawGuidanceTheme(darkTheme = false) {
                    Column {
                        FilterControls(spec, { _, s -> spec = s })
                        GradientMapControls(map, { _, g -> map = g })
                    }
                }
            }
        }
        compose.onNodeWithTag("v59_filter_GLITCH").performClick()
        compose.waitForIdle()
        assertEquals(FilterKind.NONE, spec.kind)
        assertEquals(PremiumFeature.IMAGE_EFFECTS_ADVANCED, asked)
        compose.onNodeWithTag("v59_filter_BLOOM").performClick()
        compose.waitForIdle()
        assertEquals(FilterKind.BLOOM, spec.kind)
        compose.onNodeWithTag("v59_gm_neon").performClick()
        compose.waitForIdle()
        assertNull(map)
        compose.onNodeWithTag("v59_gm_sunset").performClick()
        compose.waitForIdle()
        assertEquals("sunset", map?.id)
        assertTrue(compose.onAllNodesWithTag("v59_gm_strength").fetchSemanticsNodes().isNotEmpty())
    }
}
