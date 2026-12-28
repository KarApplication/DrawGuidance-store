import BackgroundAssets
import Foundation
import System

/// v66 Apple'ın barındırdığı dil paketleri (Background Assets). iOS 27'de sistem yalnız kullanıcının diline ait paketi
/// uygulamayla birlikte indirir (paket bildirimindeki `language`); iOS 26'da seçimi indirme eklentisi (`LangPackDownloader`)
/// yapar. Ayarlar'dan istenen öteki diller de buradan iner. Olmadığında (iOS 16–25, App Store dışı kurulum, paket
/// yayımlanmamış) `LanguagePacks` web sitesine geçer.
///
/// Yalnız indirme eklentisiyle derlenmiş uygulamada çalışır (`ios/apple-packs.yml`, Info.plist `BAHasManagedAssetPacks`):
/// eklenti yokken `AssetPackManager` kullanmak programlama hatasıdır.
enum AppleLanguagePacks {
    static let isConfigured = Bundle.main.object(forInfoDictionaryKey: "BAHasManagedAssetPacks") as? Bool == true

    static func id(_ pack: String) -> String { "lang-" + pack }

    /// Paketteki dosya (yalnız cihazdaysa).
    static func data(_ pack: String) -> Data? {
        guard isConfigured, #available(iOS 26.0, *) else { return nil }
        return try? AssetPackManager.shared.contents(at: FilePath("lang/" + pack + ".dglang"))
    }

    /// Paketi Apple'dan indirir; ilerleme 0…1.
    static func download(_ pack: String, progress: @escaping @Sendable (Double) -> Void) async throws {
        guard isConfigured, #available(iOS 26.0, *) else { throw LanguagePackFailure.unavailable }
        let manager = AssetPackManager.shared
        let updates = Task {
            for await u in manager.statusUpdates(forAssetPackWithID: id(pack)) {
                if case .downloading(_, let p) = u { progress(p.fractionCompleted) }
            }
        }
        defer { updates.cancel() }
        try await manager.ensureLocalAvailability(of: try await manager.assetPack(withID: id(pack)))
        guard data(pack) != nil else { throw LanguagePackFailure.unavailable }
    }
}
