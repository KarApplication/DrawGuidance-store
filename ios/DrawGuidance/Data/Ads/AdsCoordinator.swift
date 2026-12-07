import Foundation
import GoogleMobileAds
import UIKit
import UserMessagingPlatform
#if canImport(FBAudienceNetwork)
import FBAudienceNetwork
#endif

/// v39 geçiş reklamları (Android `AdsCoordinator` + `AdMobGateway`): açılışta UMP onayı alınır, kütüphane başlatılır ve bir
/// reklam önceden yüklenir; tuval kapatılınca [AdsPolicy]'ye göre hazır reklam varsa gösterilir.
/// Şimdilik Google'ın test reklam kimlikleri kullanılır (Info.plist `DGInterstitialUnitId` ile değiştirilir).
@MainActor
final class AdsCoordinator: NSObject, FullScreenContentDelegate {
    static let shared = AdsCoordinator()
    static let TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/4411468910"

    private let policy = AdsPolicy()
    private let defaults = UserDefaults.standard
    private var interstitial: InterstitialAd?
    private var started = false
    private var loading = false
    private(set) var lastDecision: AdDecision?

    private var unitId: String {
        (Bundle.main.object(forInfoDictionaryKey: "DGInterstitialUnitId") as? String).flatMap { $0.isEmpty ? nil : $0 } ?? Self.TEST_INTERSTITIAL
    }
    private var consent: Bool { UMPConsentInformation.sharedInstance.canRequestAds }
    /// v59 C12 çocuk kullanıcı (girişli, doğum tarihine göre 13 yaşından küçük; Android `AdsPolicy.isChild`): reklam
    /// gösterilmez, reklam kütüphanesi ve mediation adaptörleri hiç başlatılmaz, onay penceresi açılmaz.
    private var child: Bool { AdsPolicy.isChild(birthDate: AccountStore.shared.user?.birthDate) }
    /// v59 C12 mediation adaptörlerinin başlatma durumu (sınıf adı → durum).
    private(set) var adapterStatus: [String: String] = [:]
    private var lastShownAt: Int64? { let v = defaults.object(forKey: "ads.last") as? Int64; return v.flatMap { $0 > 0 ? $0 : nil } }
    private static func now() -> Int64 { Int64(Date().timeIntervalSince1970 * 1000) }
    /// UI testlerinde reklam kapalı.
    private var disabled: Bool { ProcessInfo.processInfo.arguments.contains("-uiTesting") }

    /// Uygulamaya giriş (soğuk başlangıç): onay, başlatma, ön yükleme; ilk açılış atlanır.
    func onAppEntry() {
        if disabled || child { return }
        let first = !defaults.bool(forKey: "ads.launched")
        defaults.set(true, forKey: "ads.launched")
        requestConsent { [weak self] in
            guard let self else { return }
            self.start()
            Task { @MainActor in
                let premium = await self.premiumState()
                self.show(.APP_ENTRY, premium: premium, kind: nil, firstLaunch: first)
            }
        }
    }

    /// Tuval kapatıldı.
    func onCanvasClosed(_ kind: CanvasKind?) {
        if disabled || child { return }
        Task { @MainActor in
            let premium = await premiumState()
            show(.CANVAS_CLOSED, premium: premium, kind: kind, firstLaunch: false)
        }
    }

    private func premiumState() async -> Bool? {
        let s = SubscriptionStore.shared
        await s.refresh()
        return !s.showsAds
    }

    private func requestConsent(_ done: @escaping () -> Void) {
        let params = UMPRequestParameters()
        params.tagForUnderAgeOfConsent = false
        UMPConsentInformation.sharedInstance.requestConsentInfoUpdate(with: params) { _ in
            Task { @MainActor in
                if let vc = Self.topController() {
                    UMPConsentForm.loadAndPresentIfRequired(from: vc) { _ in Task { @MainActor in done() } }
                } else { done() }
            }
        }
    }

    private func start() {
        guard !started, consent, !child else { return }
        startSdk()
        preload()
    }

    private func preload() {
        guard started, interstitial == nil, !loading else { return }
        loading = true
        InterstitialAd.load(with: unitId, request: Request()) { [weak self] ad, _ in
            Task { @MainActor in
                guard let self else { return }
                self.loading = false
                self.interstitial = ad
                ad?.fullScreenContentDelegate = self
            }
        }
    }

    private func show(_ trigger: AdTrigger, premium: Bool?, kind: CanvasKind?, firstLaunch: Bool) {
        let d = policy.decide(trigger, premium: premium, child: child, canvasKind: kind, firstLaunch: firstLaunch, consent: consent,
                              lastShownAt: lastShownAt, now: Self.now(), available: started)
        lastDecision = d
        guard d == .SHOW else { if d != .PREMIUM { preload() }; return }
        guard let ad = interstitial, let vc = Self.topController() else { preload(); return }
        interstitial = nil
        defaults.set(Self.now(), forKey: "ads.last")
        ad.present(from: vc)
    }

    nonisolated func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) { Task { @MainActor in self.preload() } }
    nonisolated func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        Task { @MainActor in self.preload() }
    }

    // MARK: - v51 ödüllü reklam (kilitli alıştırmayı açmak için; Android `AdsCoordinator.requestReward`)

    static let TEST_REWARDED = "ca-app-pub-3940256099942544/1712485313"
    private var rewardedUnitId: String {
        (Bundle.main.object(forInfoDictionaryKey: "DGRewardedUnitId") as? String).flatMap { $0.isEmpty ? nil : $0 } ?? Self.TEST_REWARDED
    }

    /// Ödüllü reklam: Premium'da reklamsız [RewardOutcome.FREE]; onay yoksa önce alınır.
    /// v56: sonuç bir kez bildirilir; 25 sn'lik süre sınırı abonelik sorgusu ve başlatma dahil her adımı kapsar (eskiden
    /// yalnız yüklemeyi kapsıyordu, StoreKit sorgusu takılınca dönen simge kalıyordu). Ağda reklam yoksa bir kez yeniden
    /// denenir, yine yoksa [RewardOutcome.NO_FILL] (alıştırma açılır). Reklam, kilit penceresi kapanma animasyonu
    /// bitince gösterilir (kapanan pencerenin üstüne sunulamıyordu).
    func requestReward(_ done: @escaping (RewardOutcome) -> Void) {
        var finished = false
        let finish: (RewardOutcome) -> Void = { o in
            guard !finished else { return }
            finished = true
            AppLog.i("Ads", "ödüllü reklam sonucu: \(o)")
            done(o)
        }
        let watchdog = Task { @MainActor in
            try? await Task.sleep(nanoseconds: 25_000_000_000)
            if !finished { AppLog.w("Ads", "ödüllü reklam 25 sn'de hazır olmadı"); finish(.NO_FILL) }
        }
        let end: (RewardOutcome) -> Void = { o in watchdog.cancel(); finish(o) }
        Task { @MainActor in
            if await premiumState() == true { end(.FREE); return }
            if disabled { end(.UNAVAILABLE); return }
            if child { AppLog.i("Ads", "ödüllü reklam: çocuk kullanıcı"); end(.UNAVAILABLE); return }
            let go = { [weak self] in
                guard let self else { return }
                guard self.consent else { AppLog.w("Ads", "ödüllü reklam: reklam onayı yok"); end(.UNAVAILABLE); return }
                if !self.started { self.startSdk() }
                self.loadAndShowReward(attempt: 1, isDone: { finished }, end: end)
            }
            if consent { go() } else { requestConsent(go) }
        }
    }

    private func loadAndShowReward(attempt: Int, isDone: @escaping () -> Bool, end: @escaping (RewardOutcome) -> Void) {
        let present: (RewardedAd) -> Void = { [weak self] ad in
            guard let self else { return }
            Task { @MainActor in
                // Kilit penceresi (alert) kapanırken sunum başarısız olur: en çok 2 sn kapanmanın bitmesi beklenir
                for _ in 0..<20 {
                    if let vc = Self.topController(), !vc.isBeingDismissed, !vc.isBeingPresented { break }
                    try? await Task.sleep(nanoseconds: 100_000_000)
                }
                guard !isDone() else { return }
                guard let vc = Self.topController() else { end(.UNAVAILABLE); return }
                let relay = RewardRelay(end)
                self.rewardRelay = relay
                ad.fullScreenContentDelegate = relay
                ad.present(from: vc) { relay.earned = true }
            }
        }
        if let ad = preloadedReward { preloadedReward = nil; present(ad); return }
        RewardedAd.load(with: rewardedUnitId, request: Request()) { [weak self] ad, error in
            Task { @MainActor in
                guard let self, !isDone() else { return }
                if let ad { present(ad); return }
                // v52 neden kaydı (kod 1 = envanter yok / yeni birim, 2 = ağ, 8 = uygulama kimliği hatalı)
                let code = (error as NSError?)?.code ?? -1
                AppLog.w("Ads", "ödüllü reklam yüklenemedi: kod=\(code) \(error?.localizedDescription ?? "")")
                // 2 = ağ hatası (GADErrorNetworkError)
                if code == 2 { end(.UNAVAILABLE); return }
                if attempt < 2 {
                    try? await Task.sleep(nanoseconds: 1_500_000_000)
                    self.loadAndShowReward(attempt: attempt + 1, isDone: isDone, end: end)
                } else { end(.NO_FILL) }
            }
        }
    }

    /// v56 önceden yüklenmiş ödüllü reklam (alıştırma listesi açılınca).
    private var preloadedReward: RewardedAd?
    private var rewardPreloading = false

    /// v56 ödüllü reklamı önceden yükler (Android `preloadReward`): basınca reklam hazır olur.
    func preloadReward() {
        guard !disabled, !child, preloadedReward == nil, !rewardPreloading else { return }
        Task { @MainActor in
            if await premiumState() == true { return }
            guard consent else { return }
            if !started { startSdk() }
            rewardPreloading = true
            RewardedAd.load(with: rewardedUnitId, request: Request()) { [weak self] ad, _ in
                Task { @MainActor in self?.rewardPreloading = false; if let ad { self?.preloadedReward = ad } }
            }
        }
    }

    private var rewardRelay: RewardRelay?

    /// v59 C12 reklam kütüphanesini (ve mediation adaptörlerini) bir kez başlatır; içerik derecesi yetişkinde PG
    /// (çocukta buraya hiç gelinmez). Adaptörlerin durumu günlüğe yazılır.
    private func startSdk() {
        guard !started, !child else { return }
        started = true
        MobileAds.shared.requestConfiguration.maxAdContentRating = .parentalGuidance
        // v59 Meta Audience Network: uygulamada çocuk modu olduğundan karışık kitle
        // (Audience Network 6.x bu ayarı kaldırdı; sürümü olan SDK'da çalışma anında çağrılır)
        #if canImport(FBAudienceNetwork)
        let mixed = NSSelectorFromString("setMixedAudience:")
        if (FBAdSettings.self as AnyObject).responds(to: mixed) { _ = (FBAdSettings.self as AnyObject).perform(mixed, with: NSNumber(value: true)) }
        #endif
        MobileAds.shared.start { [weak self] status in
            let map = status.adapterStatusesByClassName.mapValues { a in
                "\(a.state == .ready ? "READY" : "NOT_READY") \(a.description)".trimmingCharacters(in: .whitespaces)
            }
            Task { @MainActor in
                self?.adapterStatus = map
                for (k, v) in map { AppLog.i("Ads", "adaptör \(k): \(v)") }
            }
        }
    }

    /// v59 C12 ayarlardaki "Gizlilik seçenekleri" düğmesi görünür mü: çocuk değil ve UMP gerekli diyor.
    var privacyOptionsRequired: Bool {
        !disabled && !child && UMPConsentInformation.sharedInstance.privacyOptionsRequirementStatus == .required
    }

    /// v59 C12 UMP gizlilik seçenekleri penceresi.
    func showPrivacyOptions(_ done: @escaping () -> Void = {}) {
        guard let vc = Self.topController() else { done(); return }
        UMPConsentForm.presentPrivacyOptionsForm(from: vc) { _ in
            Task { @MainActor in AppLog.i("Ads", "gizlilik seçenekleri kapandı"); done() }
        }
    }

    private static func topController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first { $0.activationState == .foregroundActive }
            ?? UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var vc = scene?.windows.first { $0.isKeyWindow }?.rootViewController ?? scene?.windows.first?.rootViewController
        while let p = vc?.presentedViewController { vc = p }
        return vc
    }
}

/// v51 ödüllü reklamın sonucu (Android `RewardOutcome`).
enum RewardOutcome { case EARNED, FREE, CANCELLED, UNAVAILABLE, NO_FILL }

/// Ödüllü reklam kapanınca sonucu bildirir.
private final class RewardRelay: NSObject, FullScreenContentDelegate {
    private let done: (RewardOutcome) -> Void
    var earned = false
    init(_ done: @escaping (RewardOutcome) -> Void) { self.done = done }
    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        let e = earned
        Task { @MainActor in self.done(e ? .EARNED : .CANCELLED) }
    }
    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        Task { @MainActor in self.done(.UNAVAILABLE) }
    }
}

/// v59 C12 AdMob mediation ağları (Android `Mediation`). Hepsi Google Play Families Self-Certified listesinde; AppLovin
/// yok. Hangi ağın reklam vereceği AdMob'daki mediation gruplarıyla seçilir; uygulamada yalnız adaptörler bulunur.
enum Mediation {
    struct Network: Equatable { let name: String; let adapterClass: String }

    static let networks: [Network] = [
        Network(name: "Unity Ads", adapterClass: "GADMediationAdapterUnity"),
        Network(name: "Liftoff Monetize", adapterClass: "GADMediationAdapterVungle"),
        Network(name: "ironSource", adapterClass: "GADMediationAdapterIronSource"),
        // v59 Ahmet'in isteğiyle; Families Self-Certified listesinde değil (karışık kitle ayarı açık)
        Network(name: "Meta Audience Network", adapterClass: "GADMediationAdapterFacebook"),
    ]
    static let familiesCertified: Set<String> = ["Unity Ads", "Liftoff Monetize", "ironSource"]

    /// Derlemede bulunan adaptörler (tanılama ve test).
    static func installed() -> [Network] { networks.filter { NSClassFromString($0.adapterClass) != nil } }
}
