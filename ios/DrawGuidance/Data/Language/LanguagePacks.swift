import Foundation

/// İndirememe nedeni (kullanıcıya gösterilen iletiyi seçer).
enum LanguagePackFailure: Error, Equatable {
    case network, storage, unavailable

    var messageKey: String {
        switch self {
        case .network: return "v59_lang_download_failed"
        case .storage: return "v66_lang_failed_storage"
        case .unavailable: return "v66_lang_failed_other"
        }
    }

    static func of(_ error: Error) -> LanguagePackFailure {
        if let f = error as? LanguagePackFailure { return f }
        let e = error as NSError
        if e.domain == NSURLErrorDomain {
            let network = [NSURLErrorNotConnectedToInternet, NSURLErrorTimedOut, NSURLErrorNetworkConnectionLost, NSURLErrorCannotConnectToHost,
                           NSURLErrorCannotFindHost, NSURLErrorDNSLookupFailed, NSURLErrorDataNotAllowed, NSURLErrorInternationalRoamingOff]
            return network.contains(e.code) ? .network : .unavailable
        }
        if e.domain == NSCocoaErrorDomain && e.code == NSFileWriteOutOfSpaceError || e.domain == NSPOSIXErrorDomain && e.code == Int(ENOSPC) { return .storage }
        return .unavailable
    }
}

/// Bir dil paketinin cihazdaki durumu.
enum LanguagePackState: Equatable {
    case installed, notInstalled
    /// İndirilen oran (0…1); boyut henüz bilinmiyorsa nil.
    case downloading(Double?)
    case failed(LanguagePackFailure)
}

/// v66 uygulamanın dili ve dil paketlerinin indirilmesi (Android `LanguageRepository` + `LanguageDownloads`). Tek
/// örnektir: Ayarlar kapansa da indirme sürer, geri gelince yüzde kaldığı yerden görünür.
@MainActor
final class LanguagePacks: ObservableObject {
    typealias Fetch = (_ lang: AppLanguage, _ progress: @escaping @Sendable (Double) -> Void) async throws -> Void

    static let shared = LanguagePacks()

    @Published private(set) var states: [String: LanguagePackState] = [:]
    /// Ekrandaki dil.
    @Published private(set) var active: AppLanguage
    /// Kullanıcının (ya da telefonun) istediği dil; paketi inene kadar `active`ten farklı olabilir.
    @Published private(set) var wanted: AppLanguage

    private let defaults: UserDefaults
    private let fetch: Fetch

    init(preferred: [String] = Locale.preferredLanguages, defaults: UserDefaults = .standard, fetch: @escaping Fetch = LanguagePacks.fetchPack) {
        self.defaults = defaults
        self.fetch = fetch
        let r = AppLanguage.resolve(preferred, available: LanguagePackStore.isInstalled)
        active = r.active
        wanted = r.wanted
        refresh()
    }

    func state(_ lang: AppLanguage) -> LanguagePackState { states[lang.code] ?? .notInstalled }

    /// Dili kullanıcı mı seçti (yoksa telefonun dili).
    var chosen: Bool { defaults.bool(forKey: Self.CHOSEN) }

    /// Kurulu dilleri yeniden okur; süren ve başarısız indirmelere dokunmaz.
    func refresh() {
        for l in AppLanguage.all {
            switch states[l.code] {
            case .downloading, .failed: continue
            default: states[l.code] = LanguagePackStore.isInstalled(l) ? .installed : .notInstalled
            }
        }
    }

    /// İndirmeyi başlatır (sürüyorsa ya da kuruluysa bir şey yapmaz; başarısızsa yeniden dener).
    func download(_ lang: AppLanguage) {
        switch state(lang) {
        case .installed, .downloading: return
        case .notInstalled, .failed: break
        }
        states[lang.code] = .downloading(nil)
        Task {
            do {
                try await fetch(lang) { p in Task { @MainActor [weak self] in self?.progress(lang, p) } }
                LanguagePackStore.forget(lang.pack)
                states[lang.code] = .installed
            } catch {
                states[lang.code] = .failed(LanguagePackFailure.of(error))
            }
        }
    }

    /// Yalnız süren indirmenin yüzdesi değişir (bittikten sonra gelen gecikmiş bildirim durumu bozmaz).
    private func progress(_ lang: AppLanguage, _ value: Double) {
        if case .downloading = state(lang) { states[lang.code] = .downloading(min(max(value, 0), 1)) }
    }

    /// Kurulu dile geçer: metinler hemen değişir; seçim iOS'un uygulama diline (`AppleLanguages`) yazılır, böylece sonraki
    /// açılışta ve iOS Ayarlar'ında da aynı dil görünür.
    func select(_ lang: AppLanguage, byUser: Bool = true) {
        guard state(lang) == .installed else { return }
        if byUser {
            defaults.set([lang.tag, "en"], forKey: "AppleLanguages")
            defaults.set(true, forKey: Self.CHOSEN)
        }
        wanted = lang
        apply(lang)
    }

    /// Açılış penceresinde "Şimdilik İngilizce devam et": bu oturumda sorulmaz, indirme sürer.
    func postpone() { wanted = active }

    private func apply(_ lang: AppLanguage) {
        AndroidStrings.language = lang.pack
        I18n.setLanguage(lang.code)
        active = lang
    }

    private static let CHOSEN = "dg_language_chosen"

    // MARK: indirme kaynakları

    /// iOS 27 ve üstünde Apple'ın barındırdığı paket; daha eskilerde (ve Apple'ınki alınamazsa) sunucudaki aynı dosya.
    nonisolated static func fetchPack(_ lang: AppLanguage, _ progress: @escaping @Sendable (Double) -> Void) async throws {
        if AppleLanguagePacks.isConfigured, (try? await AppleLanguagePacks.download(lang.pack, progress: progress)) != nil { return }
        try await ServerLanguagePacks().download(lang.pack, progress: progress)
    }
}

/// v66 sunucudaki dil paketleri: `GET /api/v1/lang/<dil>-<özet>.dglang` (jetonsuz; öteki paketler gibi Cloud Storage'ın süreli
/// imzalı adresine yönlendirir). Adres içeriğin özetini taşıdığından eski sürümler kendi paketlerini almayı sürdürür; içerik
/// uygulamadaki listedeki SHA-256 ile denetlenir.
struct ServerLanguagePacks {
    static var base: URL { SubscriptionApi.baseUrl.appendingPathComponent("api/v1/lang", isDirectory: true) }

    var index = LanguagePackIndex.bundled
    var session: URLSession = .shared

    static func fileName(_ pack: String, _ sha: String) -> String { "\(pack)-\(sha.prefix(12)).dglang" }

    func download(_ pack: String, progress: @escaping @Sendable (Double) -> Void) async throws {
        guard let entry = index.packs[pack] else { throw LanguagePackFailure.unavailable }
        let request = URLRequest(url: Self.base.appendingPathComponent(Self.fileName(pack, entry.sha)), timeoutInterval: 30)
        let data = try await load(request, progress)
        try LanguagePackStore.install(data, pack: pack, sha: entry.sha)
    }

    /// `URLSession.download(for:)` ilerleme bildirmediğinden görev elle kurulur; ilerleme görevin `Progress` nesnesinden.
    private func load(_ request: URLRequest, _ progress: @escaping @Sendable (Double) -> Void) async throws -> Data {
        var watch: NSKeyValueObservation?
        defer { watch?.invalidate() }
        return try await withCheckedThrowingContinuation { cont in
            let task = session.downloadTask(with: request) { url, response, error in
                if let error { return cont.resume(throwing: error) }
                guard (response as? HTTPURLResponse)?.statusCode == 200, let url else { return cont.resume(throwing: LanguagePackFailure.unavailable) }
                cont.resume(with: Result { try Data(contentsOf: url) })
            }
            watch = task.progress.observe(\.fractionCompleted) { p, _ in
                if p.totalUnitCount > 0 { progress(p.fractionCompleted) }
            }
            task.resume()
        }
    }
}
