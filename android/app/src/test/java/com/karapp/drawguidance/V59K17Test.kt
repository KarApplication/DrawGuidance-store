package com.karapp.drawguidance

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.ads.AdsCoordinator
import com.karapp.drawguidance.data.ads.AdsGateway
import com.karapp.drawguidance.data.ads.Mediation
import com.karapp.drawguidance.data.billing.Entitlements
import com.karapp.drawguidance.data.local.LocalUserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * v59 K17 (C12) AdMob mediation ve UMP: derlemede üç Families sertifikalı ağın adaptörü var (AppLovin yok); çocuk
 * kullanıcıda reklam kütüphanesi (dolayısıyla adaptörler) hiç başlatılmıyor; gizlilik seçenekleri düğmesi yalnız UMP
 * gerekli dediğinde ve çocuk olmayan kullanıcıda; form kapanınca onay yeniden okunuyor.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K17Test {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @org.junit.After
    fun tearDown() = org.koin.core.context.stopKoin()

    /** Çağrıları sayan sahte reklam kapısı. */
    private class FakeGateway(var privacyRequired: Boolean = false, var consentAfterForm: Boolean = true) : AdsGateway {
        override val available = true
        var initCalls = 0
        var consentCalls = 0
        var formShown = 0
        override fun gatherConsent(activity: Activity, underAgeOfConsent: Boolean, onDone: (Boolean) -> Unit) { consentCalls++; onDone(true) }
        override fun canRequestAds(context: Context) = true
        override fun setRequestConfiguration(childDirected: Boolean, underAgeOfConsent: Boolean) {}
        override fun initialize(context: Context, onComplete: () -> Unit) { initCalls++; onComplete() }
        override fun loadInterstitial(context: Context, adUnitId: String, onResult: (Boolean) -> Unit) = onResult(false)
        override val interstitialReady = false
        override fun showInterstitial(activity: Activity, onFinished: (Boolean) -> Unit) = onFinished(false)
        override fun privacyOptionsRequired(context: Context) = privacyRequired
        override fun showPrivacyOptions(activity: Activity, onDone: (Boolean) -> Unit) { formShown++; onDone(consentAfterForm) }
        override fun adapterStatus() = mapOf(Mediation.NETWORKS[0].adapterClass to "READY")
    }

    private fun user(birth: String) = LocalUserEntity("u1", "fb1", "A", "A", "K", "a@example.com", true, null, 1L, birth, true, 1, 1)

    private fun coordinator(gw: FakeGateway, u: LocalUserEntity?) = AdsCoordinator(
        context, gw, MutableStateFlow(Entitlements(loaded = true)), MutableStateFlow(u), "unit", rewardedUnitId = "reward",
        scope = kotlinx.coroutines.CoroutineScope(Dispatchers.Main.immediate),
    )

    @Test
    fun mediationAdaptersAreInTheBuild() {
        assertEquals(listOf("Unity Ads", "Liftoff Monetize", "ironSource", "Meta Audience Network"), Mediation.NETWORKS.map { it.name })
        assertEquals(setOf("Unity Ads", "Liftoff Monetize", "ironSource"), Mediation.FAMILIES_CERTIFIED)
        assertEquals(Mediation.NETWORKS, Mediation.installed())
        // AppLovin Families programından çıktı: adaptörü derlemede olmamalı
        assertFalse(runCatching { Class.forName("com.google.ads.mediation.applovin.AppLovinMediationAdapter") }.isSuccess)
    }

    @Test
    fun childNeverInitializesAdsSdk() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val gw = FakeGateway()
        val child = coordinator(gw, user("2020-01-01"))
        child.onAppEntry(activity); child.onAppEntry(activity)
        child.preloadReward()
        var outcome: com.karapp.drawguidance.data.ads.RewardOutcome? = null
        child.requestReward(activity) { outcome = it }
        shadowOf(android.os.Looper.getMainLooper()).idle()
        Thread.sleep(200); shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(0, gw.initCalls)
        assertEquals(0, gw.consentCalls)
        assertEquals(com.karapp.drawguidance.data.ads.RewardOutcome.UNAVAILABLE, outcome)
        // Çocukta gizlilik seçenekleri düğmesi de yok
        gw.privacyRequired = true
        assertFalse(child.privacyOptionsRequired())
    }

    @Test
    fun privacyOptionsOnlyWhenRequiredAndRefreshesConsent() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val gw = FakeGateway(privacyRequired = false)
        val adult = coordinator(gw, user("1990-01-01"))
        assertFalse(adult.privacyOptionsRequired())
        gw.privacyRequired = true
        assertTrue(adult.privacyOptionsRequired())
        var closed = false
        adult.showPrivacyOptions(activity) { closed = true }
        assertTrue(closed)
        assertEquals(1, gw.formShown)
        assertEquals("READY", adult.adapterStatus()[Mediation.NETWORKS[0].adapterClass])
        // Girişsiz kullanıcı da çocuk sayılmaz
        assertTrue(coordinator(gw, null).privacyOptionsRequired())
    }
}
