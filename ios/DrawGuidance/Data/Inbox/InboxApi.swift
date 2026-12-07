import Foundation

/// v58 A2 gelen kutusu uçları (Android `RemoteStore`'un gelen kutusu kısmı). Sunucu değişmedi:
///
/// - `PUT api/v1/devices/me`: cihaz kaydı. `DELETE api/v1/devices/me` (+ `X-Device-Id`): çıkışta bağ kaldırılır.
/// - `GET api/v1/inbox[?wait=25]` (+ `If-None-Match`): değişmediyse 304; `ETag` ve `X-Poll-After` başlıkları.
/// - `POST api/v1/inbox/ack`: toplu aşama onayı. `GET api/v1/inbox/{id}/data`: teslimat verisi (hazır değilse 409).
/// - `GET api/v1/app/version`: en yeni ve desteklenen en eski sürüm.
final class InboxApi: InboxRemote {
    static let deviceHeader = "X-Device-Id"

    private let base: URL
    private let session: URLSession

    init(base: URL = SubscriptionApi.baseUrl, session: URLSession = .shared) {
        // Göreli yollar için sonda "/" gerekir
        self.base = base.absoluteString.hasSuffix("/") ? base : (URL(string: base.absoluteString + "/") ?? base)
        self.session = session
    }

    func registerDevice(token: String, _ body: DeviceRegistration) async throws {
        var r = request("api/v1/devices/me", method: "PUT", token: token, deviceId: nil)
        r.httpBody = try JSONEncoder().encode(body)
        _ = try await send(r)
    }

    func unregisterDevice(token: String, deviceId: String) async throws {
        _ = try await send(request("api/v1/devices/me", method: "DELETE", token: token, deviceId: deviceId))
    }

    func inbox(token: String, deviceId: String, etag: String?, wait: Int?) async throws -> InboxPoll {
        var path = "api/v1/inbox"
        if let wait, wait > 0 { path += "?wait=\(wait)" }
        // Uzun yoklamada sunucu en çok `wait` saniye bekletir
        var r = request(path, method: "GET", token: token, deviceId: deviceId, timeout: TimeInterval((wait ?? 0) + 20))
        if let etag { r.setValue(etag, forHTTPHeaderField: "If-None-Match") }
        let (data, http) = try await send(r, allowNotModified: true)
        let pollAfter = (http.value(forHTTPHeaderField: "X-Poll-After")).flatMap { Int64($0.trimmingCharacters(in: .whitespaces)) }
        let tag = http.value(forHTTPHeaderField: "ETag") ?? etag
        if http.statusCode == 304 { return InboxPoll(items: [], etag: tag, notModified: true, pollAfterSec: pollAfter) }
        let items = (try? JSONDecoder().decode(InboxResponse.self, from: data).items) ?? []
        return InboxPoll(items: items, etag: tag, notModified: false, pollAfterSec: pollAfter)
    }

    func ack(token: String, deviceId: String, _ items: [AckItemDto]) async throws -> [String: String] {
        var r = request("api/v1/inbox/ack", method: "POST", token: token, deviceId: deviceId)
        r.httpBody = try JSONEncoder().encode(AckBody(items: items))
        let (data, _) = try await send(r)
        return (try? JSONDecoder().decode(AckResponse.self, from: data).results) ?? [:]
    }

    func data(token: String, deviceId: String, deliveryId: String) async throws -> DeliveryDataDto {
        let id = deliveryId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed.subtracting(CharacterSet(charactersIn: "/"))) ?? deliveryId
        let (data, _) = try await send(request("api/v1/inbox/\(id)/data", method: "GET", token: token, deviceId: deviceId))
        return try JSONDecoder().decode(DeliveryDataDto.self, from: data)
    }

    func appVersion() async throws -> RemoteAppVersion {
        let (data, _) = try await send(request("api/v1/app/version", method: "GET", token: nil, deviceId: nil))
        return try JSONDecoder().decode(RemoteAppVersion.self, from: data)
    }

    // MARK: İç

    private func request(_ path: String, method: String, token: String?, deviceId: String?, timeout: TimeInterval = 30) -> URLRequest {
        let url = URL(string: path, relativeTo: base)?.absoluteURL ?? base.appendingPathComponent(path)
        var r = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: timeout)
        r.httpMethod = method
        if let token { r.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }
        if let deviceId { r.setValue(deviceId, forHTTPHeaderField: Self.deviceHeader) }
        r.setValue("application/json", forHTTPHeaderField: "Accept")
        if method == "PUT" || method == "POST" { r.setValue("application/json", forHTTPHeaderField: "Content-Type") }
        return r
    }

    private func send(_ r: URLRequest, allowNotModified: Bool = false) async throws -> (Data, HTTPURLResponse) {
        let (data, response) = try await session.data(for: r)
        guard let http = response as? HTTPURLResponse else { throw InboxRemoteError(status: 0, code: "no_response") }
        if (200..<300).contains(http.statusCode) || (allowNotModified && http.statusCode == 304) { return (data, http) }
        let err = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
        throw InboxRemoteError(status: http.statusCode, code: (err?["error"] as? String) ?? (err?["code"] as? String))
    }
}
