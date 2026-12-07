import Foundation

/// v59 K15 hesap bağlama kuralları (Android `AccountLinks` ile aynı). Aynı Firebase kullanıcısına birden çok giriş yöntemi
/// bağlanır: hangi yolla girilirse girilsin aynı uid, aynı çizimler, aynı Premium. Girişte çakışan yöntem bir süre
/// bekletilir; kullanıcı eski yöntemiyle girince, aynı e-postaysa ve onaylarsa hesaba bağlanır (onay şart).
enum AccountLinks {
    static let pendingTTLms: Int64 = 10 * 60 * 1000
    static let order: [SignInMethod] = [.google, .apple, .email]

    static func providerId(_ m: SignInMethod) -> String {
        switch m {
        case .google: return "google.com"
        case .apple: return "apple.com"
        case .email: return "password"
        }
    }

    static func method(ofProvider id: String) -> SignInMethod? {
        switch id {
        case "google.com": return .google
        case "apple.com": return .apple
        case "password": return .email
        default: return nil
        }
    }

    static func linked(_ providerIds: [String]) -> [SignInMethod] { order.filter { providerIds.contains(providerId($0)) } }

    static func linkable(linked: [SignInMethod], available: [SignInMethod]) -> [SignInMethod] {
        order.filter { available.contains($0) && !linked.contains($0) }
    }

    static func canUnlink(linked: [SignInMethod], _ m: SignInMethod) -> Bool { linked.contains(m) && linked.count > 1 }

    static func alternatives(attempted: SignInMethod, available: [SignInMethod]) -> [SignInMethod] {
        order.filter { $0 != attempted && available.contains($0) }
    }

    struct PendingLink: Equatable {
        let method: SignInMethod
        let email: String?
        let createdAt: Int64

        func expired(now: Int64) -> Bool { now - createdAt > AccountLinks.pendingTTLms || now < createdAt }

        func applicable(currentEmail: String?, linked: [SignInMethod], now: Int64) -> Bool {
            guard !expired(now: now), !linked.contains(method) else { return false }
            guard let e = email, let c = currentEmail else { return true }
            return e.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() == c.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        }
    }

    static func nowMs() -> Int64 { Int64(Date().timeIntervalSince1970 * 1000) }
}
