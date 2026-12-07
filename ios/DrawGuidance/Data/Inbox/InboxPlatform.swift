import BackgroundTasks
import Foundation
import Security
import UIKit
import UserNotifications

/// v58 A2 cihaz kimliği (Android `DeviceIdentity`): kalıcı rastgele kimlik ve gizli anahtar Anahtar Zinciri'nde (uygulama
/// silinip yüklense de aynı kalır, başka cihaza taşınmaz).
enum DeviceIdentity {
    private static let service = "drawguidance.inbox.device"

    static var deviceId: String { value("id") { UUID().uuidString } }

    /// Sunucunun beklediği biçim: 32–128 karakter (harf, rakam, _ -).
    static var deviceSecret: String {
        value("secret") {
            var bytes = [UInt8](repeating: 0, count: 32)
            _ = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
            return Data(bytes).base64EncodedString().replacingOccurrences(of: "+", with: "-").replacingOccurrences(of: "/", with: "_")
                .replacingOccurrences(of: "=", with: "")
        }
    }

    /// Cihaz modeli (ör. "iPhone15,2"); simülatörde benzetilen model.
    static var model: String {
        if let sim = ProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] { return sim }
        var info = utsname()
        uname(&info)
        return withUnsafeBytes(of: &info.machine) { raw in
            String(decoding: raw.prefix { $0 != 0 }, as: UTF8.self)
        }
    }

    static func info() -> InboxDeviceInfo {
        let b = Bundle.main
        let code = Int64((b.object(forInfoDictionaryKey: "CFBundleVersion") as? String) ?? "") ?? 0
        let name = (b.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String) ?? ""
        return InboxDeviceInfo(deviceId: deviceId, versionCode: code, versionName: name, model: model, manufacturer: "Apple",
                               locale: { I18n.language }, deviceSecret: deviceSecret)
    }

    private static func value(_ account: String, create: () -> String) -> String {
        let q: [CFString: Any] = [kSecClass: kSecClassGenericPassword, kSecAttrService: service, kSecAttrAccount: account,
                                  kSecReturnData: true, kSecMatchLimit: kSecMatchLimitOne]
        var out: CFTypeRef?
        if SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess, let d = out as? Data, let s = String(data: d, encoding: .utf8), !s.isEmpty {
            return s
        }
        // Anahtar Zinciri kullanılamazsa (imzasız test derlemesi) uygulama ayarlarında saklanır
        let fallbackKey = "\(service).\(account)"
        if let s = UserDefaults.standard.string(forKey: fallbackKey), !s.isEmpty { return s }
        let s = create()
        let add: [CFString: Any] = [kSecClass: kSecClassGenericPassword, kSecAttrService: service, kSecAttrAccount: account,
                                    kSecValueData: Data(s.utf8), kSecAttrAccessible: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]
        SecItemDelete([kSecClass: kSecClassGenericPassword, kSecAttrService: service, kSecAttrAccount: account] as CFDictionary)
        if SecItemAdd(add as CFDictionary, nil) != errSecSuccess { UserDefaults.standard.set(s, forKey: fallbackKey) }
        return s
    }
}

/// URLSession ile indirme (geçici dosyaya; boyut sınırı aşılırsa hata).
final class URLSessionInboxDownloader: InboxDownloader {
    private let session: URLSession

    init(session: URLSession = .shared) { self.session = session }

    func download(_ url: URL, to target: URL, maxBytes: Int64) async throws {
        var r = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 60)
        r.httpMethod = "GET"
        let (tmp, response) = try await session.download(for: r)
        defer { try? FileManager.default.removeItem(at: tmp) }
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw InboxRemoteError(status: (response as? HTTPURLResponse)?.statusCode ?? 0, code: "download_failed")
        }
        let size = Int64((try? tmp.resourceValues(forKeys: [.fileSizeKey]))?.fileSize ?? 0)
        if size > maxBytes { throw InboxContentError("Dosya çok büyük") }
        try? FileManager.default.removeItem(at: target)
        try FileManager.default.moveItem(at: tmp, to: target)
    }
}

/// Yerel bildirimler (Android `AppNotifications`): sunucudan gelen bildirim ve uygulama güncellemesi. Uygulama açıkken de
/// gösterilir. İzin ilk bildirimde sorulur.
final class LocalInboxNotifier: NSObject, InboxNotifier, UNUserNotificationCenterDelegate {
    static let shared = LocalInboxNotifier()
    static let UPDATE_ID = "dg.update"

    private var center: UNUserNotificationCenter { UNUserNotificationCenter.current() }

    func install() { center.delegate = self }

    func message(_ event: InboxEvent) async -> Bool {
        await post(id: "dg.inbox." + event.deliveryId, title: event.title ?? "", body: event.body ?? "")
    }

    func appUpdate(title: String?, message: String?) async -> Bool {
        let t = title.map { "\(L("v40_notif_update_title")) (\($0))" } ?? L("v40_notif_update_title")
        return await post(id: Self.UPDATE_ID, title: t, body: message?.isEmpty == false ? message! : NSLocalizedString("ios.inbox.update_text", comment: ""))
    }

    private func post(id: String, title: String, body: String) async -> Bool {
        guard await authorized() else { return false }
        let c = UNMutableNotificationContent()
        c.title = title
        c.body = body
        c.sound = .default
        do {
            try await center.add(UNNotificationRequest(identifier: id, content: c, trigger: nil))
            return true
        } catch {
            return false
        }
    }

    private func authorized() async -> Bool {
        let s = await center.notificationSettings()
        switch s.authorizationStatus {
        case .authorized, .provisional, .ephemeral: return true
        case .notDetermined: return (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
        default: return false
        }
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }
}

extension AccountStore: InboxAuth {
    var inboxSignedIn: Bool { user != nil }
    func inboxIdToken(force: Bool) async -> String? { await auth.idToken(force: force) }
}

/// Arka plan yenilemesinin kimliği (Info.plist `BGTaskSchedulerPermittedIdentifiers` ile aynı).
enum InboxTasks {
    static let refresh = "com.karapp.drawguidance.inbox"
    /// Birim ve arayüz testlerinde gelen kutusu çalışmaz (ağ isteği ve bildirim izni penceresi olmasın).
    static var disabled: Bool {
        ProcessInfo.processInfo.environment["XCTestConfigurationFilePath"] != nil || ProcessInfo.processInfo.arguments.contains("-uiTesting")
    }
}

/// v58 A2 uygulamadaki gelen kutusu: tek depo, açıkken uzun yoklama, kapalıyken arka plan yenilemesi.
@MainActor
enum InboxCenter {
    static let WAIT_SECONDS = 25

    static let shared: InboxRepository = {
        let support = (try? FileManager.default.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true))
            ?? FileManager.default.temporaryDirectory
        let packs = PackStore(root: support.appendingPathComponent("packs"))
        // İnmiş çizgi roman paketleri hazır pencerelere eklenir
        packs.onChange = { list in ComicAssets.extras = ComicPacks.extras(list, known: BasePacks.comicKnown(ComicAssets.bundled)) }
        packs.onChange?(packs.packs)
        LocalInboxNotifier.shared.install()
        return InboxRepository(remote: InboxApi(), auth: AccountStore.shared, packs: packs, downloader: URLSessionInboxDownloader(),
                               notifier: LocalInboxNotifier.shared, device: DeviceIdentity.info(), defaults: .standard,
                               directory: support.appendingPathComponent("inbox"))
    }()

    private static var loop: Task<Void, Never>?
    private static var lastUid: String?
    private static var lastToken: String?
    private static var versionCheckedAt: Date?

    /// Uygulama öne gelince: sürüm denetimi ve uzun yoklama döngüsü.
    static func foreground() {
        guard !InboxTasks.disabled else { return }
        let repo = shared
        if lastUid == nil { lastUid = AccountStore.shared.subscriptionUid }
        // Sürüm denetimi en çok saatte bir
        if versionCheckedAt.map({ Date().timeIntervalSince($0) > 3600 }) ?? true {
            versionCheckedAt = Date()
            Task { await repo.checkAppVersion() }
        }
        guard loop == nil else { return }
        loop = Task {
            var backoff: UInt64 = 5
            while !Task.isCancelled {
                let t0 = Date()
                lastToken = await AccountStore.shared.inboxIdToken(force: false)
                let r = await repo.sync(wait: WAIT_SECONDS)
                let took = Date().timeIntervalSince(t0)
                let pause: UInt64
                switch r.outcome {
                case .ERROR: pause = backoff; backoff = min(backoff * 2, 300)
                case .SIGNED_OUT: pause = 60
                // Sunucu bekletmeden döndüyse (yoğun): biraz ara ver
                case .NOT_MODIFIED: pause = took < 2 ? 60 : 0
                case .DONE: pause = 0
                }
                if r.outcome != .ERROR { backoff = 5 }
                if pause > 0 { try? await Task.sleep(nanoseconds: pause * 1_000_000_000) }
            }
        }
    }

    /// Arka plana geçince: döngü durur, bir sonraki arka plan yenilemesi planlanır.
    static func background() {
        loop?.cancel()
        loop = nil
        scheduleRefresh()
    }

    static func scheduleRefresh() {
        guard !InboxTasks.disabled else { return }
        let r = BGAppRefreshTaskRequest(identifier: InboxTasks.refresh)
        let next = shared.nextPollAt
        r.earliestBeginDate = next > 0 ? Date(timeIntervalSince1970: TimeInterval(next) / 1000) : Date(timeIntervalSinceNow: 15 * 60)
        try? BGTaskScheduler.shared.submit(r)
    }

    /// Arka plan yenilemesi (sistem uygun gördüğünde): tek tur, bekleme yok.
    static func backgroundRefresh() async {
        guard !InboxTasks.disabled else { return }
        _ = await shared.sync(wait: nil)
        scheduleRefresh()
    }

    /// Giriş/çıkış: çıkışta cihazın hesapla bağı kaldırılır (çıkıştan önceki jetonla), girişte hemen bir tur.
    static func accountChanged(uid: String?) {
        guard !InboxTasks.disabled, uid != lastUid else { return }
        let previous = lastUid
        lastUid = uid
        let repo = shared
        if uid == nil, previous != nil {
            let token = lastToken
            Task { await repo.onSignedOut(tokenBeforeSignOut: token) }
        } else if uid != nil {
            Task { _ = await repo.sync(wait: nil) }
        }
    }
}
