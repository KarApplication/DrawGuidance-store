import BackgroundAssets
import ExtensionFoundation
import Foundation
import StoreKit

/// v66 Apple'ın barındırdığı dil paketlerini uygulamayla birlikte indiren eklenti. iOS 27'de sistem paket bildirimindeki
/// `language` alanına bakıp yalnız kullanıcının dilini verir. iOS 26 bu alanı bilmez ve bütün dilleri indirirdi: orada seçimi
/// bu eklenti yapar.
@main
struct DownloaderExtension: StoreDownloaderExtension {
    func shouldDownload(_ assetPack: AssetPack) -> Bool {
        if #available(iOS 27.0, *) { return true }
        let wanted = AppLanguage.resolve(Locale.preferredLanguages) { _ in true }.wanted
        return assetPack.id == "lang-" + wanted.pack
    }
}
