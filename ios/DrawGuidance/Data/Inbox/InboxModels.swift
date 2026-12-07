import Foundation

// v58 A2 iOS gelen kutusu: sunucu uçlarının gövdeleri (Android `data/remote/v1/InboxDtos.kt` ile aynı alanlar).

/// `PUT /api/v1/devices/me` gövdesi: cihaz bilgisi (sunucuda şifreli saklanır) ve kurulu paketler.
struct DeviceRegistration: Codable, Equatable {
    var deviceId: String
    var appVersionCode: Int64
    var appVersionName: String
    var model: String?
    var manufacturer: String?
    var sdkInt: Int?
    var locale: String?
    var packages: [InstalledPackageDto] = []
    /// Cihazın gizli anahtarı: kayıt yalnız bununla başka hesaba geçer (sunucuda özeti saklanır).
    var deviceSecret: String?
}

struct InstalledPackageDto: Codable, Equatable {
    let id: String
    let version: Int
}

/// `GET /api/v1/inbox` yanıtı.
struct InboxResponse: Decodable {
    var items: [InboxItemDto] = []

    init(items: [InboxItemDto] = []) { self.items = items }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        items = try c.decodeIfPresent([InboxItemDto].self, forKey: .items) ?? []
    }

    private enum CodingKeys: String, CodingKey { case items }
}

struct InboxItemDto: Codable, Equatable {
    let deliveryId: String
    let kind: String
    let refId: String
    var version: Int = 1
    var stage: String = ""
    var dataReady: Bool = false

    init(deliveryId: String, kind: String, refId: String, version: Int = 1, stage: String = "", dataReady: Bool = false) {
        self.deliveryId = deliveryId; self.kind = kind; self.refId = refId; self.version = version; self.stage = stage; self.dataReady = dataReady
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        deliveryId = try c.decode(String.self, forKey: .deliveryId)
        kind = try c.decode(String.self, forKey: .kind)
        refId = try c.decode(String.self, forKey: .refId)
        version = try c.decodeIfPresent(Int.self, forKey: .version) ?? 1
        stage = try c.decodeIfPresent(String.self, forKey: .stage) ?? ""
        dataReady = try c.decodeIfPresent(Bool.self, forKey: .dataReady) ?? false
    }
}

struct AckItemDto: Codable, Equatable {
    let deliveryId: String
    let stage: String
    var error: String?
}

struct AckBody: Codable { let items: [AckItemDto] }

struct AckResponse: Decodable {
    var results: [String: String] = [:]

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        results = try c.decodeIfPresent([String: String].self, forKey: .results) ?? [:]
    }

    private enum CodingKeys: String, CodingKey { case results }
}

/// Teslimat verisi (türüne göre alanlar dolu).
struct DeliveryDataDto: Codable, Equatable {
    var kind: String
    var id: String?
    var title: String?
    var body: String?
    var imageUrl: String?
    var name: String?
    var mode: String?
    var version: Int?
    var items: [PackageItemDto] = []
    var versionCode: Int64?
    var versionName: String?
    var message: String?
    var minSupportedVersionCode: Int64?

    init(kind: String, id: String? = nil, title: String? = nil, body: String? = nil, imageUrl: String? = nil, name: String? = nil,
         mode: String? = nil, version: Int? = nil, items: [PackageItemDto] = [], versionCode: Int64? = nil, versionName: String? = nil,
         message: String? = nil, minSupportedVersionCode: Int64? = nil) {
        self.kind = kind; self.id = id; self.title = title; self.body = body; self.imageUrl = imageUrl; self.name = name
        self.mode = mode; self.version = version; self.items = items; self.versionCode = versionCode; self.versionName = versionName
        self.message = message; self.minSupportedVersionCode = minSupportedVersionCode
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        kind = try c.decode(String.self, forKey: .kind)
        id = try c.decodeIfPresent(String.self, forKey: .id)
        title = try c.decodeIfPresent(String.self, forKey: .title)
        body = try c.decodeIfPresent(String.self, forKey: .body)
        imageUrl = try c.decodeIfPresent(String.self, forKey: .imageUrl)
        name = try c.decodeIfPresent(String.self, forKey: .name)
        mode = try c.decodeIfPresent(String.self, forKey: .mode)
        version = try c.decodeIfPresent(Int.self, forKey: .version)
        items = try c.decodeIfPresent([PackageItemDto].self, forKey: .items) ?? []
        versionCode = try c.decodeIfPresent(Int64.self, forKey: .versionCode)
        versionName = try c.decodeIfPresent(String.self, forKey: .versionName)
        message = try c.decodeIfPresent(String.self, forKey: .message)
        minSupportedVersionCode = try c.decodeIfPresent(Int64.self, forKey: .minSupportedVersionCode)
    }
}

struct PackageItemDto: Codable, Equatable {
    let id: String
    let window: String
    let title: String
    var category: String?
    let url: String
}

/// `GET /api/v1/app/version` (herkese açık).
struct RemoteAppVersion: Codable, Equatable {
    var latestVersionCode: Int64 = 0
    var minSupportedVersionCode: Int64 = 0
    var message: String?

    init(latestVersionCode: Int64, minSupportedVersionCode: Int64, message: String? = nil) {
        self.latestVersionCode = latestVersionCode; self.minSupportedVersionCode = minSupportedVersionCode; self.message = message
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        latestVersionCode = try c.decodeIfPresent(Int64.self, forKey: .latestVersionCode) ?? 0
        minSupportedVersionCode = try c.decodeIfPresent(Int64.self, forKey: .minSupportedVersionCode) ?? 0
        message = try c.decodeIfPresent(String.self, forKey: .message)
    }
}

/// Gelen kutusu yoklamasının sonucu.
struct InboxPoll: Equatable {
    var items: [InboxItemDto] = []
    var etag: String?
    var notModified = false
    /// Sunucunun önerdiği bir sonraki yoklama (saniye, `X-Poll-After`).
    var pollAfterSec: Int64?
}

/// Sunucu hatası (`{"error": "kod", "message": "..."}`).
struct InboxRemoteError: Error, Equatable {
    let status: Int
    let code: String?
    var isUnauthorized: Bool { status == 401 }
    var isNotFound: Bool { status == 404 }
}

/// Gelen kutusu uçları (uygulamada `InboxApi`, testlerde sahte sunucu).
protocol InboxRemote: AnyObject {
    func registerDevice(token: String, _ body: DeviceRegistration) async throws
    func unregisterDevice(token: String, deviceId: String) async throws
    func inbox(token: String, deviceId: String, etag: String?, wait: Int?) async throws -> InboxPoll
    func ack(token: String, deviceId: String, _ items: [AckItemDto]) async throws -> [String: String]
    func data(token: String, deviceId: String, deliveryId: String) async throws -> DeliveryDataDto
    func appVersion() async throws -> RemoteAppVersion
}

/// Cihazdaki teslimat kaydı (Android `SyncEventEntity`'nin gelen kutusu alanları).
struct InboxEvent: Codable, Equatable, Identifiable {
    static let PENDING = "PENDING", DONE = "DONE", FAILED = "FAILED"

    var id: String { deliveryId }
    let deliveryId: String
    var kind: String
    var refId: String
    var refVersion: Int
    /// Sunucudaki aşama (INFO_RECEIVED, DATA_SENT, DELIVERED, FAILED, CANCELLED, NOT_FOUND).
    var stage: String
    var status: String = InboxEvent.PENDING
    var isNew = true
    var infoAcked = false
    var dataReceived = false
    var deliveredAcked = false
    /// Bildirim gösterildi, paket kuruldu, duyuru ana sayfada gösterildi.
    var handled = false
    /// Duyuru kapatıldı (bir daha gösterilmez).
    var dismissed = false
    var title: String?
    var body: String?
    var localPath: String?
    var lastError: String?
    var createdAt: Int64
    var updatedAt: Int64

    var open: Bool { status == Self.PENDING }
}
