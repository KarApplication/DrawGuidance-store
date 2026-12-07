import Foundation
import ImageIO

/// Sunucuya giden kimlik (uygulamada `AccountStore`, testlerde sahte).
protocol InboxAuth: AnyObject {
    var inboxSignedIn: Bool { get }
    func inboxIdToken(force: Bool) async -> String?
}

/// Resim indirici (yalnız sunucunun verdiği https adresleri; testlerde sahte).
protocol InboxDownloader: AnyObject {
    /// [url] içeriğini [target] dosyasına yazar; [maxBytes] aşılırsa `InboxContentError`.
    func download(_ url: URL, to target: URL, maxBytes: Int64) async throws
}

/// Bildirim gösterici (uygulamada yerel bildirimler).
protocol InboxNotifier: AnyObject {
    /// Gösterildiyse true (bildirim izni yoksa false).
    func message(_ event: InboxEvent) async -> Bool
    func appUpdate(title: String?, message: String?) async -> Bool
}

/// Cihazın kendisi (kimlik ve sunucuya şifreli giden bilgiler).
struct InboxDeviceInfo {
    var deviceId: String
    var versionCode: Int64
    var versionName: String
    var model: String?
    var manufacturer: String? = "Apple"
    var locale: () -> String? = { Locale.preferredLanguages.first }
    var deviceSecret: String?
}

/// v58 A2 iOS gelen kutusu (Android `InboxRepository` ile aynı akış): sunucudan gelen paket, bildirim, duyuru ve uygulama
/// güncellemesi (Firebase/APNs olmadan).
///
/// Bir tur (`sync`):
/// 1. Giriş yapılmışsa cihaz sunucuya kaydedilir (bilgi ya da kurulu paketler değiştiyse, en geç günde bir).
/// 2. Gelen kutusu yoklanır: değişmediyse sunucu 304 döner. Uygulama açıkken `wait` ile uzun yoklama yapılır.
/// 3. Yeni teslimatlar kaydedilir ve sunucuya toplu "bilgi alındı" onayı gider.
/// 4. Verisi hazır olanlar indirilir: bildirim metni, duyurunun küçük resmi, paketin bütün resimleri. Paket yarım
///    kalırsa geçici klasör silinir.
/// 5. Tamamen alınanlar işlenir: bildirim gösterilir, paket modun klasörüne taşınır (`PackStore`), duyuru ana sayfada,
///    güncelleme bildirilir; sunucuya toplu "teslim edildi" onayı gider.
///
/// Yoklama aralığını sunucu söyler (`X-Poll-After`); cihaz üzerine %0–20 rastgele sapma ekler. Turlar sırayla yapılır.
@MainActor
final class InboxRepository: ObservableObject {
    static let KIND_PACKAGE = "PACKAGE", KIND_NOTIFICATION = "NOTIFICATION", KIND_ANNOUNCEMENT = "ANNOUNCEMENT", KIND_APP_UPDATE = "APP_UPDATE"
    static let DEFAULT_POLL_SEC: Int64 = 15 * 60
    static let REGISTER_EVERY_MS: Int64 = 24 * 3_600_000
    static let ACK_BATCH = 100
    /// Tek resim dosyasının üst sınırı.
    static let MAX_FILE: Int64 = 20 * 1024 * 1024
    static let MAX_EVENTS = 300
    static let KEY_ETAG = "inbox.etag", KEY_NEXT = "inbox.next_poll_at", KEY_LAST = "inbox.last_poll_at"
    static let KEY_REG_AT = "inbox.registered_at", KEY_REG_HASH = "inbox.registered_hash"
    static let KEY_VERSION_NOTIFIED = "inbox.version_notified"
    /// v59 C9 zorunlu güncelleme: sunucunun desteklediği en eski sürüm ve iletisi (Android `NotificationPrefs.minSupported`).
    static let KEY_MIN_SUPPORTED = "inbox.min_supported", KEY_MIN_MESSAGE = "inbox.min_supported_message"

    enum Outcome: Equatable { case DONE, NOT_MODIFIED, SIGNED_OUT, ERROR }

    struct SyncResult: Equatable {
        var outcome: Outcome
        var newItems = 0
        var received = 0
        var pollAfterMs: Int64?
        var error: String?
    }

    /// Kayıtlı teslimatlar (yeniden eskiye).
    @Published private(set) var events: [InboxEvent] = []
    /// v59 C9 sunucunun desteklediği en eski sürüm (0: bilinmiyor) ve sunucunun iletisi.
    @Published private(set) var minSupported: Int64 = 0
    @Published private(set) var minSupportedMessage: String?

    private let remote: InboxRemote?
    private weak var auth: InboxAuth?
    let packs: PackStore
    private let downloader: InboxDownloader
    private let notifier: InboxNotifier
    private let device: InboxDeviceInfo
    private let defaults: UserDefaults
    private let dir: URL
    private let clock: () -> Int64
    private let jitter: () -> Double
    private var tail: Task<Void, Never>?

    init(remote: InboxRemote?, auth: InboxAuth?, packs: PackStore, downloader: InboxDownloader, notifier: InboxNotifier,
         device: InboxDeviceInfo, defaults: UserDefaults, directory: URL,
         clock: @escaping () -> Int64 = { Int64(Date().timeIntervalSince1970 * 1000) },
         jitter: @escaping () -> Double = { Double.random(in: 0..<0.2) }) {
        self.remote = remote; self.auth = auth; self.packs = packs; self.downloader = downloader; self.notifier = notifier
        self.device = device; self.defaults = defaults; self.dir = directory; self.clock = clock; self.jitter = jitter
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        events = Self.load(directory)
        minSupported = Int64(defaults.double(forKey: Self.KEY_MIN_SUPPORTED))
        minSupportedMessage = defaults.string(forKey: Self.KEY_MIN_MESSAGE)
        // Önceki oturumdan kalan yarım indirmeler
        packs.discardAll()
    }

    /// Ana sayfadaki duyurular: verisi inmiş, kapatılmamış (yeniden eskiye).
    var announcements: [InboxEvent] {
        events.filter { $0.kind == Self.KIND_ANNOUNCEMENT && $0.dataReceived && !$0.dismissed && $0.status != InboxEvent.FAILED }
    }

    /// Bir sonraki arka plan yoklamasının zamanı (ms; sunucunun önerisi + sapma).
    var nextPollAt: Int64 { Int64(defaults.double(forKey: Self.KEY_NEXT)) }

    func event(_ deliveryId: String) -> InboxEvent? { events.first { $0.deliveryId == deliveryId } }

    // MARK: - Tur

    /// Turlar sırayla yapılır (bir tur sürerken gelen istek ondan sonra başlar).
    func sync(wait: Int? = nil) async -> SyncResult {
        let prev = tail
        let t = Task { () -> SyncResult in
            await prev?.value
            return await self.syncNow(wait: wait)
        }
        tail = Task { _ = await t.value }
        return await t.value
    }

    private func syncNow(wait: Int?) async -> SyncResult {
        guard let r = remote, let a = auth, a.inboxSignedIn else { return SyncResult(outcome: .SIGNED_OUT) }
        do {
            guard var token = await a.inboxIdToken(force: false) else { return SyncResult(outcome: .SIGNED_OUT) }
            try await ensureRegistered(r, token, force: false)
            let poll: InboxPoll
            do {
                poll = try await r.inbox(token: token, deviceId: device.deviceId, etag: defaults.string(forKey: Self.KEY_ETAG), wait: wait)
            } catch let e as InboxRemoteError where e.isUnauthorized {
                guard let fresh = await a.inboxIdToken(force: true) else { return SyncResult(outcome: .SIGNED_OUT) }
                token = fresh
                poll = try await r.inbox(token: token, deviceId: device.deviceId, etag: defaults.string(forKey: Self.KEY_ETAG), wait: wait)
            } catch let e as InboxRemoteError where e.isNotFound {
                // Sunucuda kayıt yok (veritabanı sıfırlanmış, başka sunucu): yeniden kaydol
                try await ensureRegistered(r, token, force: true)
                poll = try await r.inbox(token: token, deviceId: device.deviceId, etag: nil, wait: nil)
            }
            let pollAfter = schedule(poll.pollAfterSec)
            var newItems = 0
            if !poll.notModified {
                newItems = record(poll.items)
                if let etag = poll.etag { defaults.set(etag, forKey: Self.KEY_ETAG) }
            }
            try await ackInfo(r, token)
            let received = try await fetchData(r, token)
            try await ackDelivered(r, token)
            await runLocalActions()
            trim()
            let outcome: Outcome = poll.notModified && newItems == 0 && received == 0 ? .NOT_MODIFIED : .DONE
            return SyncResult(outcome: outcome, newItems: newItems, received: received, pollAfterMs: pollAfter)
        } catch let e as InboxRemoteError {
            return SyncResult(outcome: .ERROR, error: "\(e.status) \(e.code ?? "")")
        } catch {
            return SyncResult(outcome: .ERROR, error: String(describing: error))
        }
    }

    /// Sunucunun önerdiği aralık (yoksa 15 dk; 1 dk – 1 gün) + %0–20 sapma; ms.
    private func schedule(_ pollAfterSec: Int64?) -> Int64 {
        let base = min(max(pollAfterSec ?? Self.DEFAULT_POLL_SEC, 60), 24 * 3600) * 1000
        let extra = Int64(Double(base) * jitter())
        defaults.set(Double(clock() + base + extra), forKey: Self.KEY_NEXT)
        defaults.set(Double(clock()), forKey: Self.KEY_LAST)
        return base + extra
    }

    // MARK: - Kayıt

    func registration() -> DeviceRegistration {
        DeviceRegistration(deviceId: device.deviceId, appVersionCode: device.versionCode, appVersionName: device.versionName,
                           model: device.model, manufacturer: device.manufacturer, sdkInt: nil, locale: device.locale(),
                           packages: packs.installed(), deviceSecret: device.deviceSecret)
    }

    private func ensureRegistered(_ r: InboxRemote, _ token: String, force: Bool) async throws {
        let body = registration()
        let hash = Self.stableHash(try JSONEncoder.sorted.encode(body))
        let fresh = clock() - Int64(defaults.double(forKey: Self.KEY_REG_AT)) < Self.REGISTER_EVERY_MS && defaults.string(forKey: Self.KEY_REG_HASH) == hash
        if fresh && !force { return }
        try await r.registerDevice(token: token, body)
        defaults.set(Double(clock()), forKey: Self.KEY_REG_AT)
        defaults.set(hash, forKey: Self.KEY_REG_HASH)
    }

    /// Çıkışta: cihazın hesapla bağı sunucuda kaldırılır (en iyi çaba), yerel yoklama durumu sıfırlanır.
    func onSignedOut(tokenBeforeSignOut: String?) async {
        let prev = tail
        let t = Task { () -> Void in
            await prev?.value
            if let token = tokenBeforeSignOut { try? await self.remote?.unregisterDevice(token: token, deviceId: self.device.deviceId) }
            for k in [Self.KEY_ETAG, Self.KEY_REG_AT, Self.KEY_REG_HASH] { self.defaults.removeObject(forKey: k) }
        }
        tail = t
        await t.value
    }

    // MARK: - Bilgi

    /// Yeni teslimatları kaydeder; yeni sayısı.
    private func record(_ items: [InboxItemDto]) -> Int {
        var added = 0
        let now = clock()
        for i in items {
            if let idx = events.firstIndex(where: { $0.deliveryId == i.deliveryId }) {
                if events[idx].stage != i.stage && !events[idx].deliveredAcked { events[idx].stage = i.stage; events[idx].updatedAt = now }
            } else {
                // Sunucu zaten bilgi alındı aşamasını geçmişse (ör. veri yeniden) onay gerekmez
                let e = InboxEvent(deliveryId: i.deliveryId, kind: i.kind, refId: i.refId, refVersion: i.version, stage: i.stage,
                                   infoAcked: i.stage == "INFO_RECEIVED" || i.stage == "DATA_SENT", createdAt: now, updatedAt: now)
                events.insert(e, at: 0)
                added += 1
            }
        }
        save()
        return added
    }

    private func ackInfo(_ r: InboxRemote, _ token: String) async throws {
        let pending = events.filter { $0.open && !$0.infoAcked }
        for chunk in pending.chunked(Self.ACK_BATCH) {
            let results = try await r.ack(token: token, deviceId: device.deviceId, chunk.map { AckItemDto(deliveryId: $0.deliveryId, stage: "INFO_RECEIVED") })
            let now = clock()
            for e in chunk {
                guard let stage = results[e.deliveryId] else { continue }
                update(e.deliveryId) { x in
                    switch stage {
                    case "NOT_FOUND": x.status = InboxEvent.FAILED; x.lastError = "sunucuda yok"
                    case "CANCELLED", "FAILED": x.status = InboxEvent.DONE; x.infoAcked = true; x.stage = stage
                    default: x.infoAcked = true; x.stage = stage
                    }
                    x.updatedAt = now
                }
            }
        }
    }

    // MARK: - Veri

    /// Verisi hazır olanları indirir; tamamen alınan sayısı.
    private func fetchData(_ r: InboxRemote, _ token: String) async throws -> Int {
        var received = 0
        let ready = events.filter { $0.open && $0.infoAcked && !$0.dataReceived && ($0.stage == "DATA_SENT" || $0.stage == "DELIVERED") }
        for e in ready {
            do {
                let data = try await r.data(token: token, deviceId: device.deviceId, deliveryId: e.deliveryId)
                var u = e
                switch e.kind {
                case Self.KIND_NOTIFICATION:
                    u.title = data.title; u.body = data.body
                case Self.KIND_ANNOUNCEMENT:
                    u.title = data.title; u.body = data.body
                    if let url = data.imageUrl { u.localPath = try await downloadAnnouncementImage(e, url) }
                case Self.KIND_PACKAGE:
                    u = try await installPackage(e, data)
                case Self.KIND_APP_UPDATE:
                    u.title = data.versionName; u.body = data.message; u.refVersion = Int(data.versionCode ?? 0)
                default:
                    break
                }
                u.dataReceived = true; u.updatedAt = clock(); u.lastError = nil
                let done = u
                update(e.deliveryId) { $0 = done }
                received += 1
            } catch let x as InboxRemoteError {
                if x.status == 409 { continue } // veri henüz hazır değil
                if x.isNotFound {
                    update(e.deliveryId) { $0.status = InboxEvent.FAILED; $0.lastError = "sunucuda yok"; $0.updatedAt = self.clock() }
                    continue
                }
                throw x
            } catch let x as InboxContentError {
                // Bozuk içerik (ör. resim çözülemedi): sunucuya bildirilir, yeniden denenmez
                let msg = String(x.message.prefix(300))
                update(e.deliveryId) { $0.status = InboxEvent.FAILED; $0.lastError = msg; $0.updatedAt = self.clock() }
                _ = try? await r.ack(token: token, deviceId: device.deviceId, [AckItemDto(deliveryId: e.deliveryId, stage: "FAILED", error: msg)])
            }
        }
        return received
    }

    private func downloadAnnouncementImage(_ e: InboxEvent, _ url: String) async throws -> String {
        let folder = dir.appendingPathComponent("announcements")
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let name = PackStore.safe(e.refId.isEmpty ? e.deliveryId : e.refId)
        let tmp = folder.appendingPathComponent(name + ".part")
        let target = folder.appendingPathComponent(name + ".img")
        defer { try? FileManager.default.removeItem(at: tmp) }
        try await download(url, tmp)
        _ = try Self.requireImage(tmp)
        try? FileManager.default.removeItem(at: target)
        try FileManager.default.moveItem(at: tmp, to: target)
        return target.path
    }

    /// Paketin bütün öğelerini geçici klasöre indirir, tamamsa modun klasörüne taşır (yarım kalırsa siler).
    private func installPackage(_ e: InboxEvent, _ data: DeliveryDataDto) async throws -> InboxEvent {
        guard let id = data.id ?? (e.refId.isEmpty ? nil : e.refId) else { throw InboxContentError("Paket kimliği yok") }
        guard let mode = data.mode else { throw InboxContentError("Paketin modu yok") }
        let key = e.deliveryId
        let staging = packs.staging(key)
        do {
            var items: [PackStore.Item] = []
            for item in data.items {
                // v59 C5 3B çizimin örnek modelleri penceresi: GLB ya da USDZ (resim değil)
                let model = PackStore.safe(item.window) == Self.MODEL_WINDOW
                let ext = model ? Self.modelExtension(item.url) : Self.fileExtension(item.url)
                let rel = "\(PackStore.safe(item.window))/\(PackStore.safe(item.id)).\(ext)"
                let f = staging.appendingPathComponent(rel)
                try FileManager.default.createDirectory(at: f.deletingLastPathComponent(), withIntermediateDirectories: true)
                try await download(item.url, f)
                let (w, h) = model ? try Self.requireModel(f) : try Self.requireImage(f)
                items.append(PackStore.Item(id: item.id, window: item.window, title: item.title, category: item.category, file: rel, w: w, h: h))
            }
            let pack = try packs.install(staging, PackStore.Manifest(id: id, name: data.name ?? id, mode: mode.uppercased(),
                                                                     version: data.version ?? e.refVersion, items: items))
            // Kurulu paketler değişti: sunucuya bir sonraki turda bildirilir
            defaults.removeObject(forKey: Self.KEY_REG_AT)
            var u = e
            u.title = data.name; u.localPath = pack.dir.path; u.handled = true; u.isNew = false
            return u
        } catch {
            packs.discard(key)
            throw error
        }
    }

    private func download(_ url: String, _ target: URL) async throws {
        guard url.hasPrefix("https://"), let u = URL(string: url) else { throw InboxContentError("Yalnız https adresleri indirilir") }
        try await downloader.download(u, to: target, maxBytes: Self.MAX_FILE)
    }

    /// Resim mi; boyutları. Dosya imzası (PNG, JPEG, WEBP) ve yapı denetimi: içinde kod ya da başka bir dosya olan resim
    /// kurulmaz (Android ile aynı kurallar).
    static func requireImage(_ f: URL) throws -> (Int, Int) {
        let bytes = (try? Data(contentsOf: f)) ?? Data()
        guard let mime = ImageImportValidator.sniffMime(bytes), ImageSecurity.inspect(bytes, mime: mime) == .CLEAN else {
            try? FileManager.default.removeItem(at: f)
            throw InboxContentError("Güvenli resim değil")
        }
        guard let src = CGImageSourceCreateWithData(bytes as CFData, nil),
              let props = CGImageSourceCopyPropertiesAtIndex(src, 0, nil) as? [CFString: Any],
              let w = (props[kCGImagePropertyPixelWidth] as? NSNumber)?.intValue, let h = (props[kCGImagePropertyPixelHeight] as? NSNumber)?.intValue,
              w > 0, h > 0 else {
            try? FileManager.default.removeItem(at: f)
            throw InboxContentError("Resim çözülemedi")
        }
        if w > 8192 || h > 8192 {
            try? FileManager.default.removeItem(at: f)
            throw InboxContentError("Resim çok büyük")
        }
        return (w, h)
    }

    static let MODEL_MODE = "SKETCH3D"
    static let MODEL_WINDOW = "models"

    /// v59 C5 GLB (sürüm 2, uzunluk tutarlı) ya da USDZ (ZIP) imzası (Android `isModel` ile aynı).
    static func isModel(_ b: [UInt8]) -> Bool {
        if b.count >= 20 && b[0] == 0x67 && b[1] == 0x6C && b[2] == 0x54 && b[3] == 0x46 {
            func u32(_ o: Int) -> Int { Int(b[o]) | Int(b[o + 1]) << 8 | Int(b[o + 2]) << 16 | Int(b[o + 3]) << 24 }
            return u32(4) == 2 && u32(8) == b.count
        }
        return b.count >= 30 && b[0] == 0x50 && b[1] == 0x4B && b[2] == 3 && b[3] == 4
    }

    static func requireModel(_ f: URL) throws -> (Int, Int) {
        let bytes = [UInt8]((try? Data(contentsOf: f)) ?? Data())
        guard isModel(bytes) else { try? FileManager.default.removeItem(at: f); throw InboxContentError("Geçerli 3B model değil") }
        return (0, 0)
    }

    static func modelExtension(_ url: String) -> String {
        let path = (url.split(separator: "?", maxSplits: 1).first.map(String.init) ?? url).lowercased()
        return path.hasSuffix(".usdz") ? "usdz" : "glb"
    }

    static func fileExtension(_ url: String) -> String {
        let path = url.split(separator: "?", maxSplits: 1).first.map(String.init) ?? url
        let last = path.split(separator: "/").last.map(String.init) ?? ""
        guard let dot = last.lastIndex(of: ".") else { return "img" }
        let ext = last[last.index(after: dot)...].lowercased()
        return ["webp", "png", "jpg", "jpeg"].contains(ext) ? ext : "img"
    }

    private func ackDelivered(_ r: InboxRemote, _ token: String) async throws {
        let done = events.filter { $0.open && $0.dataReceived && !$0.deliveredAcked }
        for chunk in done.chunked(Self.ACK_BATCH) {
            let results = try await r.ack(token: token, deviceId: device.deviceId, chunk.map { AckItemDto(deliveryId: $0.deliveryId, stage: "DELIVERED") })
            let now = clock()
            for e in chunk {
                guard let stage = results[e.deliveryId], stage == "DELIVERED" || stage == "NOT_FOUND" else { continue }
                update(e.deliveryId) { $0.deliveredAcked = true; $0.status = InboxEvent.DONE; $0.stage = stage; $0.updatedAt = now }
            }
        }
    }

    // MARK: - Yerel işler

    /// Verisi gelmiş bildirimleri gösterir, güncellemeyi bildirir (ağ gerekmez).
    func runLocalActions() async {
        for e in events.prefix(200) where e.dataReceived && !e.handled {
            switch e.kind {
            case Self.KIND_NOTIFICATION:
                let shown = await notifier.message(e)
                update(e.deliveryId) { $0.handled = true; $0.isNew = false; if !shown { $0.lastError = "bildirim izni yok" } }
            case Self.KIND_APP_UPDATE:
                if Int64(e.refVersion) > device.versionCode, Int64(e.refVersion) > notifiedVersion {
                    if await notifier.appUpdate(title: e.title, message: e.body) { notifiedVersion = Int64(e.refVersion) }
                }
                update(e.deliveryId) { $0.handled = true; $0.isNew = false }
            default:
                break
            }
        }
    }

    /// Ana sayfada gösterilen duyuru: gösterildi olarak işaretlenir.
    func announcementShown(_ deliveryId: String) {
        guard let e = event(deliveryId), !e.handled else { return }
        update(deliveryId) { $0.handled = true; $0.isNew = false }
    }

    func dismiss(_ deliveryId: String) { update(deliveryId) { $0.dismissed = true; $0.handled = true; $0.isNew = false } }

    // MARK: - Sürüm denetimi

    private var notifiedVersion: Int64 {
        get { Int64(defaults.double(forKey: Self.KEY_VERSION_NOTIFIED)) }
        set { defaults.set(Double(newValue), forKey: Self.KEY_VERSION_NOTIFIED) }
    }

    /// v59 C9 yüklü sürüm desteklenmiyor mu: açılışta kapatılamayan güncelleme penceresi (Android `ForceUpdateHost`).
    var updateRequired: Bool { minSupported > 0 && device.versionCode < minSupported }

    /// `api/v1/app/version`: en yeni sürüm yüklüden yeniyse ve bu sürüm için bildirilmediyse bildirim (giriş gerekmez).
    /// v59 C9: desteklenen en eski sürüm saklanır (zorunlu güncelleme penceresi). Sonuç: yeni sürüm var mı (ağ hatasında nil).
    @discardableResult
    func checkAppVersion() async -> Bool? {
        guard let r = remote, let v = try? await r.appVersion() else { return nil }
        minSupported = max(0, v.minSupportedVersionCode)
        minSupportedMessage = v.message?.isEmpty == false ? v.message : nil
        defaults.set(Double(minSupported), forKey: Self.KEY_MIN_SUPPORTED)
        defaults.set(minSupportedMessage, forKey: Self.KEY_MIN_MESSAGE)
        let newer = v.latestVersionCode > device.versionCode
        if newer && v.latestVersionCode > notifiedVersion {
            if await notifier.appUpdate(title: nil, message: v.message) { notifiedVersion = v.latestVersionCode }
        }
        return newer
    }

    // MARK: - Saklama

    private func update(_ deliveryId: String, _ change: (inout InboxEvent) -> Void) {
        guard let i = events.firstIndex(where: { $0.deliveryId == deliveryId }) else { return }
        var e = events[i]
        change(&e)
        events[i] = e
        save()
    }

    /// Eski ve bitmiş kayıtlar silinir (en çok `MAX_EVENTS`).
    private func trim() {
        guard events.count > Self.MAX_EVENTS else { return }
        var keep = events
        while keep.count > Self.MAX_EVENTS, let i = keep.lastIndex(where: { !$0.open }) { keep.remove(at: i) }
        events = keep
        save()
    }

    private var file: URL { dir.appendingPathComponent("events.json") }

    private func save() {
        if let d = try? JSONEncoder().encode(events) { try? d.write(to: file, options: .atomic) }
    }

    private static func load(_ dir: URL) -> [InboxEvent] {
        guard let d = try? Data(contentsOf: dir.appendingPathComponent("events.json")) else { return [] }
        return (try? JSONDecoder().decode([InboxEvent].self, from: d)) ?? []
    }

    /// Süreçler arasında aynı kalan özet (Swift `hashValue` her açılışta değişir).
    static func stableHash(_ data: Data) -> String {
        var h: UInt64 = 0xcbf29ce484222325
        for b in data { h ^= UInt64(b); h = h &* 0x100000001b3 }
        return String(h, radix: 16)
    }
}

private extension JSONEncoder {
    static var sorted: JSONEncoder {
        let e = JSONEncoder()
        e.outputFormatting = [.sortedKeys]
        return e
    }
}

fileprivate extension Array {
    func chunked(_ size: Int) -> [[Element]] {
        guard size > 0, !isEmpty else { return isEmpty ? [] : [self] }
        return stride(from: 0, to: count, by: size).map { Array(self[$0..<Swift.min($0 + size, count)]) }
    }
}
