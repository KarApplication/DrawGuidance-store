package com.karapp.drawguidance.data.ads

import android.app.Activity
import android.content.Context

/**
 * v39 reklamların uygulamadaki arayüzü (Google Mobile Ads ve UMP biçiminde). Gerçek uygulama [AdMobGateway];
 * testlerde ve reklamsız derlemede [NoOpAdsGateway] (Koin'de tek satırla değişir: bkz. di/AppModule.kt).
 * Geçiş reklamı (interstitial) açılışta ve tuval kapatıldıktan sonra; v51 ödüllü reklam (rewarded) yalnız kullanıcı
 * isteyince (kilitli alıştırmayı açmak için).
 */
interface AdsGateway {
    /** Bu derlemede reklam kütüphanesi var mı. */
    val available: Boolean

    /**
     * UMP: onay bilgisi güncellenir, gerekiyorsa onay penceresi gösterilir ([underAgeOfConsent]: çocuk hesabı).
     * [onDone] reklam istenebilir mi (ConsentInformation.canRequestAds) bilgisiyle çağrılır.
     */
    fun gatherConsent(activity: Activity, underAgeOfConsent: Boolean, onDone: (canRequestAds: Boolean) -> Unit)

    /** ConsentInformation.canRequestAds (daha önce alınan onay). */
    fun canRequestAds(context: Context): Boolean

    /** MobileAds.setRequestConfiguration: çocuklara yönelik işleme (COPPA) ve onay yaşının altı (GDPR) etiketleri. */
    fun setRequestConfiguration(childDirected: Boolean, underAgeOfConsent: Boolean)

    /** MobileAds.initialize (bir kez). */
    fun initialize(context: Context, onComplete: () -> Unit)

    /** InterstitialAd.load: [onResult] yüklendi mi. */
    fun loadInterstitial(context: Context, adUnitId: String, onResult: (loaded: Boolean) -> Unit)

    /** Yüklenmiş ve gösterilmemiş geçiş reklamı var mı. */
    val interstitialReady: Boolean

    /** InterstitialAd.show: [onFinished] reklam gösterildiyse true (kapatılınca), gösterilemediyse false. */
    fun showInterstitial(activity: Activity, onFinished: (shown: Boolean) -> Unit)

    /** v51 RewardedAd.load (ödüllü reklam: bazı alıştırmaları açar). [onResult] yüklendi mi. */
    fun loadRewarded(context: Context, adUnitId: String, onResult: (loaded: Boolean) -> Unit) = onResult(false)

    /** v51 RewardedAd.show: [onFinished] ödül kazanıldıysa true (reklam kapatılınca). */
    fun showRewarded(activity: Activity, onFinished: (earned: Boolean) -> Unit) = onFinished(false)

    /** v56 son ödüllü reklam yükleme hatasının kodu (LoadAdError.code: 0 iç, 1 geçersiz, 2 ağ, 3 envanter yok); yoksa null. */
    val lastRewardErrorCode: Int? get() = null

    /**
     * v59 C12 UMP gizlilik seçenekleri gerekli mi (ConsentInformation.privacyOptionsRequirementStatus == REQUIRED; ör.
     * AB'de onay verilmişse kullanıcı onu ayarlardan değiştirebilmeli).
     */
    fun privacyOptionsRequired(context: Context): Boolean = false

    /** v59 C12 UMP gizlilik seçenekleri penceresi; [onDone] kapanınca, reklam istenebilir mi bilgisiyle. */
    fun showPrivacyOptions(activity: Activity, onDone: (canRequestAds: Boolean) -> Unit) = onDone(false)

    /** v59 C12 mediation adaptörlerinin başlatma durumu (sınıf adı → "READY"/"NOT_READY" ve açıklama); başlamadıysa boş. */
    fun adapterStatus(): Map<String, String> = emptyMap()
}

/**
 * v59 C12 AdMob mediation ağları. Hepsi Google Play Families Self-Certified Ads SDK listesinde (uygulamada çocuk modu
 * var; çocuk kullanıcıya zaten reklam gösterilmez ve reklam kütüphanesi başlatılmaz). Hangi ağın hangi reklamı
 * vereceği AdMob'daki mediation gruplarıyla seçilir; uygulamada yalnız adaptörler bulunur.
 */
object Mediation {
    data class Network(val name: String, val adapterClass: String)

    val NETWORKS: List<Network> = listOf(
        Network("Unity Ads", "com.google.ads.mediation.unity.UnityMediationAdapter"),
        Network("Liftoff Monetize", "com.google.ads.mediation.vungle.VungleMediationAdapter"),
        Network("ironSource", "com.google.ads.mediation.ironsource.IronSourceMediationAdapter"),
        // v59 Ahmet'in isteğiyle (2026-12-05). Families Self-Certified listesinde değil: karışık kitle ayarı açık
        Network("Meta Audience Network", "com.google.ads.mediation.facebook.FacebookMediationAdapter"),
    )

    /** Families Self-Certified listesindeki ağlar (Meta değil). */
    val FAMILIES_CERTIFIED: Set<String> = setOf("Unity Ads", "Liftoff Monetize", "ironSource")

    /** Derlemede bulunan adaptörler (tanılama ve test). */
    fun installed(): List<Network> = NETWORKS.filter { n -> runCatching { Class.forName(n.adapterClass) }.isSuccess }
}

/** v39 reklamsız uygulama (testler, kütüphanesiz derleme): hiçbir reklam yüklenmez ya da gösterilmez. */
class NoOpAdsGateway : AdsGateway {
    override val available: Boolean = false
    override fun gatherConsent(activity: Activity, underAgeOfConsent: Boolean, onDone: (Boolean) -> Unit) = onDone(false)
    override fun canRequestAds(context: Context): Boolean = false
    override fun setRequestConfiguration(childDirected: Boolean, underAgeOfConsent: Boolean) {}
    override fun initialize(context: Context, onComplete: () -> Unit) = onComplete()
    override fun loadInterstitial(context: Context, adUnitId: String, onResult: (Boolean) -> Unit) = onResult(false)
    override val interstitialReady: Boolean = false
    override fun showInterstitial(activity: Activity, onFinished: (Boolean) -> Unit) = onFinished(false)
}
