import UIKit
import XCTest
@testable import DrawGuidance

/// v58 A2 iOS gelen kutusu: sahte sunucuyla bildirim, duyuru, paket, uygulama güncellemesi, kayıt ve çıkış (Android
/// `InboxRepositoryTest` karşılığı).
@MainActor
final class InboxTests: XCTestCase {
    private var dir: URL!
    private var defaults: UserDefaults!
    private var remote: FakeInboxRemote!
    private var auth: FakeInboxAuth!
    private var downloader: FakeDownloader!
    private var notifier: FakeNotifier!
    private var now: Int64 = 1_700_000_000_000

    override func setUp() async throws {
        dir = FileManager.default.temporaryDirectory.appendingPathComponent("inbox-\(UUID().uuidString)")
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let suite = "inbox-tests-\(UUID().uuidString)"
        defaults = UserDefaults(suiteName: suite)
        defaults.removePersistentDomain(forName: suite)
        remote = FakeInboxRemote()
        auth = FakeInboxAuth()
        downloader = FakeDownloader()
        notifier = FakeNotifier()
    }

    override func tearDown() async throws {
        try? FileManager.default.removeItem(at: dir)
    }

    private func makeRepo(versionCode: Int64 = 58) -> InboxRepository {
        InboxRepository(remote: remote, auth: auth, packs: PackStore(root: dir.appendingPathComponent("packs")), downloader: downloader,
                        notifier: notifier, device: InboxDeviceInfo(deviceId: "test-device-0001", versionCode: versionCode, versionName: "1.15.0",
                                                                    model: "iPhone15,2", locale: { "tr" }, deviceSecret: String(repeating: "a", count: 43)),
                        defaults: defaults, directory: dir.appendingPathComponent("inbox"), clock: { [unowned self] in self.now }, jitter: { 0.1 })
    }

    private static func png(_ w: Int = 8, _ h: Int = 6) -> Data {
        let r = UIGraphicsImageRenderer(size: CGSize(width: w, height: h), format: { let f = UIGraphicsImageRendererFormat(); f.scale = 1; return f }())
        return r.pngData { c in UIColor.red.setFill(); c.fill(CGRect(x: 0, y: 0, width: w, height: h)) }
    }

    // MARK: - v59 C9 zorunlu güncelleme

    func testMinSupportedRequiresUpdateAndPersists() async {
        remote.version = RemoteAppVersion(latestVersionCode: 61, minSupportedVersionCode: 60, message: "Lütfen güncelleyin")
        let repo = makeRepo(versionCode: 58)
        XCTAssertFalse(repo.updateRequired)
        _ = await repo.checkAppVersion()
        XCTAssertTrue(repo.updateRequired)
        XCTAssertEqual(repo.minSupportedMessage, "Lütfen güncelleyin")
        // Saklanır: açılışta ağ olmadan da bilinir; desteklenen sürümde pencere yok
        XCTAssertTrue(makeRepo(versionCode: 58).updateRequired)
        XCTAssertFalse(makeRepo(versionCode: 60).updateRequired)
        // Sunucu sınırı kaldırınca pencere kapanır
        remote.version = RemoteAppVersion(latestVersionCode: 61, minSupportedVersionCode: 0)
        _ = await repo.checkAppVersion()
        XCTAssertFalse(repo.updateRequired)
        XCTAssertNil(repo.minSupportedMessage)
    }

    // MARK: - Tur

    func testSignedOutDoesNothing() async {
        auth.signedIn = false
        let r = await makeRepo().sync()
        XCTAssertEqual(r.outcome, .SIGNED_OUT)
        XCTAssertEqual(remote.registers.count, 0)
        XCTAssertEqual(remote.inboxCalls.count, 0)
    }

    func testNotificationIsAckedFetchedShownAndDelivered() async {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "d1", kind: "NOTIFICATION", refId: "n1", stage: "QUEUED")], etag: "\"7\"", pollAfterSec: 600)]
        remote.ackAnswer = ["INFO_RECEIVED": "DATA_SENT", "DELIVERED": "DELIVERED"]
        remote.data["d1"] = DeliveryDataDto(kind: "NOTIFICATION", title: "Merhaba", body: "Yeni paket geldi")
        let repo = makeRepo()
        let r = await repo.sync()
        XCTAssertEqual(r.outcome, .DONE)
        XCTAssertEqual(r.newItems, 1)
        XCTAssertEqual(r.received, 1)
        XCTAssertEqual(remote.registers.count, 1)
        XCTAssertEqual(remote.registers.first?.deviceId, "test-device-0001")
        XCTAssertEqual(remote.acks.map { $0.map(\.stage) }, [["INFO_RECEIVED"], ["DELIVERED"]])
        XCTAssertEqual(notifier.messages.map(\.title), ["Merhaba"])
        let e = repo.event("d1")!
        XCTAssertEqual(e.status, InboxEvent.DONE)
        XCTAssertTrue(e.handled)
        XCTAssertTrue(e.deliveredAcked)
        XCTAssertEqual(defaults.string(forKey: InboxRepository.KEY_ETAG), "\"7\"")
    }

    func testNotModifiedSendsEtagAndDoesNotRegisterAgain() async {
        remote.polls = [InboxPoll(items: [], etag: "\"3\"", notModified: false), InboxPoll(items: [], etag: "\"3\"", notModified: true)]
        let repo = makeRepo()
        _ = await repo.sync()
        let r = await repo.sync(wait: 25)
        XCTAssertEqual(r.outcome, .NOT_MODIFIED)
        XCTAssertEqual(remote.inboxCalls.last?.etag, "\"3\"")
        XCTAssertEqual(remote.inboxCalls.last?.wait, 25)
        XCTAssertEqual(remote.registers.count, 1, "kayıt günde bir (bilgi değişmediyse)")
        // Bir gün sonra yeniden kaydolur
        now += InboxRepository.REGISTER_EVERY_MS + 1
        remote.polls = [InboxPoll(items: [], etag: "\"3\"", notModified: true)]
        _ = await repo.sync()
        XCTAssertEqual(remote.registers.count, 2)
    }

    func testUnauthorizedRetriesWithFreshToken() async {
        remote.inboxErrors = [InboxRemoteError(status: 401, code: "unauthorized")]
        remote.polls = [InboxPoll(items: [], etag: "\"1\"")]
        let r = await makeRepo().sync()
        XCTAssertEqual(r.outcome, .DONE)
        XCTAssertEqual(auth.forced, 1)
        XCTAssertEqual(remote.inboxCalls.last?.token, "fresh-token")
    }

    func testMissingRegistrationRegistersAgain() async {
        remote.inboxErrors = [InboxRemoteError(status: 404, code: "device_not_registered")]
        remote.polls = [InboxPoll(items: [], etag: "\"1\"")]
        defaults.set("\"old\"", forKey: InboxRepository.KEY_ETAG)
        _ = await makeRepo().sync(wait: 25)
        XCTAssertEqual(remote.registers.count, 2, "ilk kayıt + sunucuda yok olunca zorla kayıt")
        XCTAssertNil(remote.inboxCalls.last?.etag)
        XCTAssertNil(remote.inboxCalls.last?.wait)
    }

    func testServerErrorReturnsError() async {
        remote.inboxErrors = [InboxRemoteError(status: 503, code: "busy")]
        let r = await makeRepo().sync()
        XCTAssertEqual(r.outcome, .ERROR)
        XCTAssertEqual(r.error, "503 busy")
    }

    func testPollIntervalIsClampedWithJitter() async {
        remote.polls = [InboxPoll(items: [], etag: "\"1\"", pollAfterSec: 10)]
        let r = await makeRepo().sync()
        XCTAssertEqual(r.pollAfterMs, 66_000, "en az 60 sn + %10 sapma")
        remote.polls = [InboxPoll(items: [], etag: "\"1\"", notModified: true)]
        let repo = makeRepo()
        let r2 = await repo.sync()
        XCTAssertEqual(r2.pollAfterMs, 990_000, "önerilmezse 15 dk + %10")
        XCTAssertEqual(repo.nextPollAt, now + 990_000)
    }

    // MARK: - Paket

    func testComicPackageInstallsAndAppearsInCatalog() async throws {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "p1", kind: "PACKAGE", refId: "uzay", version: 2, stage: "DATA_SENT")], etag: "\"2\"")]
        remote.ackAnswer = ["DELIVERED": "DELIVERED"]
        remote.data["p1"] = DeliveryDataDto(kind: "PACKAGE", id: "uzay", name: "Uzay", mode: "comic", version: 2, items: [
            PackageItemDto(id: "roket", window: "objects", title: "Roket", category: nil, url: "https://cdn.test/uzay/roket.png"),
            PackageItemDto(id: "astronot", window: "characters", title: "Astronot", category: "Uzay manga", url: "https://cdn.test/uzay/astronot.png?v=2"),
        ])
        downloader.files["https://cdn.test/uzay/roket.png"] = Self.png(10, 20)
        downloader.files["https://cdn.test/uzay/astronot.png?v=2"] = Self.png(30, 40)
        let repo = makeRepo()
        let r = await repo.sync()
        XCTAssertEqual(r.received, 1)
        let pack = try XCTUnwrap(repo.packs.forMode("COMIC").first)
        XCTAssertEqual(pack.id, "uzay")
        XCTAssertEqual(pack.manifest.version, 2)
        XCTAssertEqual(pack.dir.lastPathComponent, "uzay")
        XCTAssertEqual(pack.items("objects").first?.w, 10)
        XCTAssertEqual(pack.items("characters").first?.file, "characters/astronot.png")
        XCTAssertTrue(FileManager.default.fileExists(atPath: pack.file(pack.items("objects")[0]).path))
        XCTAssertEqual(repo.event("p1")?.status, InboxEvent.DONE)
        XCTAssertTrue(repo.registration().packages.contains(InstalledPackageDto(id: "uzay", version: 2)))
        XCTAssertTrue(repo.registration().packages.contains(InstalledPackageDto(id: "base-comic", version: 1)))

        let extra = ComicPacks.extras(repo.packs.packs)
        XCTAssertEqual(extra.objects.map(\.id), ["pk.uzay.roket"])
        XCTAssertEqual(extra.objectCategories.map(\.id), ["pk_uzay"])
        XCTAssertEqual(extra.characters.first?.style, ComicStyle.MANGA.id)
        XCTAssertTrue(extra.objects[0].file.hasPrefix("/"), "inmiş dosya mutlak yolla açılır")
        // Kurulu paketler değişti: sonraki turda yeniden kayıt
        remote.polls = [InboxPoll(items: [], etag: "\"2\"", notModified: true)]
        _ = await repo.sync()
        XCTAssertEqual(remote.registers.count, 2)
    }

    func testUnsafeContentFailsAndLeavesNoHalfPackage() async throws {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "p2", kind: "PACKAGE", refId: "kotu", stage: "DATA_SENT")], etag: "\"2\"")]
        remote.data["p2"] = DeliveryDataDto(kind: "PACKAGE", id: "kotu", name: "Kötü", mode: "COMIC", version: 1, items: [
            PackageItemDto(id: "iyi", window: "objects", title: "İyi", category: nil, url: "https://cdn.test/iyi.png"),
            PackageItemDto(id: "betik", window: "objects", title: "Betik", category: nil, url: "https://cdn.test/betik.png"),
        ])
        downloader.files["https://cdn.test/iyi.png"] = Self.png()
        downloader.files["https://cdn.test/betik.png"] = Data("<script>alert(1)</script>".utf8)
        let repo = makeRepo()
        _ = await repo.sync()
        XCTAssertTrue(repo.packs.packs.isEmpty)
        XCTAssertEqual(repo.event("p2")?.status, InboxEvent.FAILED)
        XCTAssertEqual(repo.event("p2")?.lastError, "Güvenli resim değil")
        XCTAssertTrue(remote.acks.flatMap { $0 }.contains { $0.deliveryId == "p2" && $0.stage == "FAILED" })
        let staging = dir.appendingPathComponent("packs/.staging/p2")
        XCTAssertFalse(FileManager.default.fileExists(atPath: staging.path))
    }

    func testOnlyHttpsIsDownloaded() async {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "p3", kind: "PACKAGE", refId: "x", stage: "DATA_SENT")], etag: "\"1\"")]
        remote.data["p3"] = DeliveryDataDto(kind: "PACKAGE", id: "x", name: "X", mode: "COMIC", version: 1,
                                            items: [PackageItemDto(id: "a", window: "objects", title: "A", category: nil, url: "http://cdn.test/a.png")])
        let repo = makeRepo()
        _ = await repo.sync()
        XCTAssertEqual(repo.event("p3")?.status, InboxEvent.FAILED)
        XCTAssertEqual(downloader.requested, [])
    }

    func testDataNotReadyIsRetriedLater() async {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "d9", kind: "NOTIFICATION", refId: "n9", stage: "DATA_SENT")], etag: "\"1\"")]
        remote.dataErrors["d9"] = InboxRemoteError(status: 409, code: "not_ready")
        let repo = makeRepo()
        _ = await repo.sync()
        XCTAssertEqual(repo.event("d9")?.status, InboxEvent.PENDING)
        XCTAssertFalse(repo.event("d9")!.dataReceived)
        remote.dataErrors["d9"] = nil
        remote.data["d9"] = DeliveryDataDto(kind: "NOTIFICATION", title: "Sonra", body: "geldi")
        remote.polls = [InboxPoll(items: [], etag: "\"1\"", notModified: true)]
        _ = await repo.sync()
        XCTAssertTrue(repo.event("d9")!.dataReceived)
        XCTAssertEqual(notifier.messages.map(\.title), ["Sonra"])
    }

    // MARK: - Duyuru ve güncelleme

    func testAnnouncementIsShownOnHomeUntilDismissed() async throws {
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "a1", kind: "ANNOUNCEMENT", refId: "kis", stage: "DATA_SENT")], etag: "\"1\"")]
        remote.data["a1"] = DeliveryDataDto(kind: "ANNOUNCEMENT", title: "Kış paketi", body: "Yeni karakterler", imageUrl: "https://cdn.test/kis.webp")
        downloader.files["https://cdn.test/kis.webp"] = Self.png()
        let repo = makeRepo()
        _ = await repo.sync()
        let a = try XCTUnwrap(repo.announcements.first)
        XCTAssertEqual(a.title, "Kış paketi")
        let path = try XCTUnwrap(a.localPath)
        XCTAssertTrue(FileManager.default.fileExists(atPath: path))
        XCTAssertTrue(notifier.messages.isEmpty, "duyuru bildirim olarak gösterilmez")
        repo.announcementShown("a1")
        XCTAssertTrue(repo.event("a1")!.handled)
        XCTAssertEqual(repo.announcements.count, 1)
        repo.dismiss("a1")
        XCTAssertTrue(repo.announcements.isEmpty)
        // Yeniden açılışta da kapalı
        XCTAssertTrue(makeRepo().announcements.isEmpty)
        XCTAssertEqual(makeRepo().events.count, 1, "kayıtlar diskte kalır")
    }

    func testAppUpdateIsNotifiedOnlyForNewerVersionOnce() async {
        remote.polls = [InboxPoll(items: [
            InboxItemDto(deliveryId: "u1", kind: "APP_UPDATE", refId: "v59", stage: "DATA_SENT"),
            InboxItemDto(deliveryId: "u0", kind: "APP_UPDATE", refId: "v57", stage: "DATA_SENT"),
        ], etag: "\"1\"")]
        remote.data["u1"] = DeliveryDataDto(kind: "APP_UPDATE", versionCode: 59, versionName: "1.16.0", message: "Yeni fırçalar")
        remote.data["u0"] = DeliveryDataDto(kind: "APP_UPDATE", versionCode: 57, versionName: "1.14.0", message: "Eski")
        let repo = makeRepo(versionCode: 58)
        _ = await repo.sync()
        XCTAssertEqual(notifier.updates.map { $0.message }, ["Yeni fırçalar"])
        // Aynı sürüm sunucunun sürüm ucundan da gelirse yeniden bildirilmez
        remote.version = RemoteAppVersion(latestVersionCode: 59, minSupportedVersionCode: 40, message: "x")
        let newer = await repo.checkAppVersion()
        XCTAssertEqual(newer, true)
        XCTAssertEqual(notifier.updates.count, 1)
        remote.version = RemoteAppVersion(latestVersionCode: 60, minSupportedVersionCode: 40, message: "Daha yeni")
        await repo.checkAppVersion()
        XCTAssertEqual(notifier.updates.map { $0.message }, ["Yeni fırçalar", "Daha yeni"])
    }

    func testNotificationWithoutPermissionIsMarked() async {
        notifier.allowed = false
        remote.polls = [InboxPoll(items: [InboxItemDto(deliveryId: "d2", kind: "NOTIFICATION", refId: "n2", stage: "DATA_SENT")], etag: "\"1\"")]
        remote.data["d2"] = DeliveryDataDto(kind: "NOTIFICATION", title: "T", body: "B")
        let repo = makeRepo()
        _ = await repo.sync()
        XCTAssertTrue(repo.event("d2")!.handled)
        XCTAssertEqual(repo.event("d2")?.lastError, "bildirim izni yok")
    }

    // MARK: - Çıkış

    func testSignOutUnregistersAndResetsPolling() async {
        remote.polls = [InboxPoll(items: [], etag: "\"5\"")]
        let repo = makeRepo()
        _ = await repo.sync()
        XCTAssertNotNil(defaults.string(forKey: InboxRepository.KEY_ETAG))
        await repo.onSignedOut(tokenBeforeSignOut: "old-token")
        XCTAssertEqual(remote.unregisters.map { $0.token }, ["old-token"])
        XCTAssertEqual(remote.unregisters.map { $0.deviceId }, ["test-device-0001"])
        XCTAssertNil(defaults.string(forKey: InboxRepository.KEY_ETAG))
        XCTAssertNil(defaults.string(forKey: InboxRepository.KEY_REG_HASH))
    }

    // MARK: - Yardımcılar

    func testHelpers() {
        XCTAssertEqual(InboxRepository.fileExtension("https://x/a/b.WEBP?sig=1"), "webp")
        XCTAssertEqual(InboxRepository.fileExtension("https://x/a/b"), "img")
        XCTAssertEqual(InboxRepository.fileExtension("https://x/a/b.exe"), "img")
        XCTAssertEqual(PackStore.safe("../uzay paketi/ç"), "_uzay_paketi__")
        XCTAssertEqual(ComicPacks.slug("Uzay Maceraları!"), "uzay_maceralari")
        XCTAssertEqual(BasePacks.itemId("Astronot Kaan.poz_01"), "astronot-kaan-poz_01")
        let d = Data("{\"a\":1}".utf8)
        XCTAssertEqual(InboxRepository.stableHash(d), InboxRepository.stableHash(Data("{\"a\":1}".utf8)))
        XCTAssertNotEqual(InboxRepository.stableHash(d), InboxRepository.stableHash(Data("{\"a\":2}".utf8)))
    }

    func testDeviceIdentityMatchesServerRules() {
        let id = DeviceIdentity.deviceId
        XCTAssertEqual(id, DeviceIdentity.deviceId, "kalıcı")
        XCTAssertNotNil(id.range(of: "^[A-Za-z0-9_\\-]{16,64}$", options: .regularExpression))
        XCTAssertNotNil(DeviceIdentity.deviceSecret.range(of: "^[A-Za-z0-9_\\-]{32,128}$", options: .regularExpression))
        XCTAssertFalse(DeviceIdentity.model.isEmpty)
    }

    func testRequireImageRejectsHugeAndBroken() throws {
        let f = dir.appendingPathComponent("x.png")
        try Self.png(4, 3).write(to: f)
        let (w, h) = try InboxRepository.requireImage(f)
        XCTAssertEqual(w, 4); XCTAssertEqual(h, 3)
        try Data([0x89, 0x50, 0x4E, 0x47, 1, 2, 3]).write(to: f)
        XCTAssertThrowsError(try InboxRepository.requireImage(f))
        XCTAssertFalse(FileManager.default.fileExists(atPath: f.path), "bozuk dosya silinir")
    }

    // MARK: - Gerçek istemci (URLProtocol ile)

    func testInboxApiReadsHeadersAndNotModified() async throws {
        let config = URLSessionConfiguration.ephemeral
        config.protocolClasses = [InboxStubProtocol.self]
        let api = InboxApi(base: URL(string: "https://api.test")!, session: URLSession(configuration: config))
        InboxStubProtocol.handler = { req in
            XCTAssertEqual(req.value(forHTTPHeaderField: "Authorization"), "Bearer t")
            XCTAssertEqual(req.value(forHTTPHeaderField: "X-Device-Id"), "dev-0000000000001")
            if req.value(forHTTPHeaderField: "If-None-Match") == "\"4\"" {
                return (304, ["ETag": "\"4\"", "X-Poll-After": "900"], Data())
            }
            XCTAssertEqual(req.url?.absoluteString, "https://api.test/api/v1/inbox?wait=25")
            let body = #"{"items":[{"deliveryId":"d1","kind":"PACKAGE","refId":"uzay","version":3,"stage":"DATA_SENT","dataReady":true}]}"#
            return (200, ["ETag": "\"4\"", "X-Poll-After": "600"], Data(body.utf8))
        }
        let p = try await api.inbox(token: "t", deviceId: "dev-0000000000001", etag: nil, wait: 25)
        XCTAssertFalse(p.notModified)
        XCTAssertEqual(p.items, [InboxItemDto(deliveryId: "d1", kind: "PACKAGE", refId: "uzay", version: 3, stage: "DATA_SENT", dataReady: true)])
        XCTAssertEqual(p.etag, "\"4\"")
        XCTAssertEqual(p.pollAfterSec, 600)
        let p2 = try await api.inbox(token: "t", deviceId: "dev-0000000000001", etag: "\"4\"", wait: nil)
        XCTAssertTrue(p2.notModified)
        XCTAssertEqual(p2.pollAfterSec, 900)

        InboxStubProtocol.handler = { _ in (404, [:], Data(#"{"error":"device_not_registered","message":"x"}"#.utf8)) }
        do {
            _ = try await api.inbox(token: "t", deviceId: "dev-0000000000001", etag: nil, wait: nil)
            XCTFail("hata beklenirdi")
        } catch let e as InboxRemoteError {
            XCTAssertTrue(e.isNotFound)
            XCTAssertEqual(e.code, "device_not_registered")
        }

        InboxStubProtocol.handler = { req in
            XCTAssertEqual(req.httpMethod, "POST")
            return (200, [:], Data(#"{"results":{"d1":"DELIVERED"}}"#.utf8))
        }
        let acks = try await api.ack(token: "t", deviceId: "dev-0000000000001", [AckItemDto(deliveryId: "d1", stage: "DELIVERED")])
        XCTAssertEqual(acks, ["d1": "DELIVERED"])
    }
}

// MARK: - Sahteler

final class FakeInboxRemote: InboxRemote {
    var polls: [InboxPoll] = []
    var inboxErrors: [InboxRemoteError] = []
    var data: [String: DeliveryDataDto] = [:]
    var dataErrors: [String: InboxRemoteError] = [:]
    /// Gönderilen aşama → sunucunun döndürdüğü aşama (yoksa aynı aşama).
    var ackAnswer: [String: String] = [:]
    var version = RemoteAppVersion(latestVersionCode: 0, minSupportedVersionCode: 0)
    private(set) var registers: [DeviceRegistration] = []
    private(set) var unregisters: [(token: String, deviceId: String)] = []
    private(set) var inboxCalls: [(token: String, etag: String?, wait: Int?)] = []
    private(set) var acks: [[AckItemDto]] = []

    func registerDevice(token: String, _ body: DeviceRegistration) async throws { registers.append(body) }
    func unregisterDevice(token: String, deviceId: String) async throws { unregisters.append((token, deviceId)) }

    func inbox(token: String, deviceId: String, etag: String?, wait: Int?) async throws -> InboxPoll {
        inboxCalls.append((token, etag, wait))
        if !inboxErrors.isEmpty { throw inboxErrors.removeFirst() }
        return polls.isEmpty ? InboxPoll(items: [], etag: etag, notModified: true) : polls.removeFirst()
    }

    func ack(token: String, deviceId: String, _ items: [AckItemDto]) async throws -> [String: String] {
        acks.append(items)
        return Dictionary(uniqueKeysWithValues: items.map { ($0.deliveryId, ackAnswer[$0.stage] ?? $0.stage) })
    }

    func data(token: String, deviceId: String, deliveryId: String) async throws -> DeliveryDataDto {
        if let e = dataErrors[deliveryId] { throw e }
        guard let d = data[deliveryId] else { throw InboxRemoteError(status: 404, code: "not_found") }
        return d
    }

    func appVersion() async throws -> RemoteAppVersion { version }
}

final class FakeInboxAuth: InboxAuth {
    var signedIn = true
    private(set) var forced = 0
    var inboxSignedIn: Bool { signedIn }
    func inboxIdToken(force: Bool) async -> String? {
        guard signedIn else { return nil }
        if force { forced += 1; return "fresh-token" }
        return "token"
    }
}

final class FakeDownloader: InboxDownloader {
    var files: [String: Data] = [:]
    private(set) var requested: [String] = []
    func download(_ url: URL, to target: URL, maxBytes: Int64) async throws {
        requested.append(url.absoluteString)
        guard let d = files[url.absoluteString] else { throw InboxRemoteError(status: 404, code: "missing") }
        if Int64(d.count) > maxBytes { throw InboxContentError("Dosya çok büyük") }
        try d.write(to: target)
    }
}

final class FakeNotifier: InboxNotifier {
    var allowed = true
    private(set) var messages: [InboxEvent] = []
    private(set) var updates: [(title: String?, message: String?)] = []
    func message(_ event: InboxEvent) async -> Bool { messages.append(event); return allowed }
    func appUpdate(title: String?, message: String?) async -> Bool { updates.append((title, message)); return allowed }
}

final class InboxStubProtocol: URLProtocol {
    nonisolated(unsafe) static var handler: ((URLRequest) -> (Int, [String: String], Data))?

    override class func canInit(with request: URLRequest) -> Bool { true }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

    override func startLoading() {
        guard let h = Self.handler, let url = request.url else { return }
        let (status, headers, body) = h(request)
        let response = HTTPURLResponse(url: url, statusCode: status, httpVersion: "HTTP/1.1", headerFields: headers)!
        client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: body)
        client?.urlProtocolDidFinishLoading(self)
    }

    override func stopLoading() {}
}
