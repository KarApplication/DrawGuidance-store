import Foundation

/// v59 K22 (C17) Android metin kaynakları (`R.string.<ad>`). Her dilin tablosu uygulamanın içinde sıkıştırılmış durur
/// (`Lang/<dil>.strings.lzfse`, LZFSE) ve ilk kullanımda açılır; `.lproj` klasörlerinde yalnız sistemin istediği küçük
/// dosyalar kalır. Dil, uygulamanın yerelleştirmesidir (iOS Ayarlar'da uygulamaya özel seçilen dil dahil).
enum AndroidStrings {
    private static let lock = NSLock()
    private static var cache: [String: [String: String]] = [:]
    private static var activeCode: String?
    private static var active: [String: String] = [:]

    /// Uygulamanın etkin yerelleştirmesi (`tr`, `en`, `zh-Hans` …).
    static var language: String { Bundle.main.preferredLocalizations.first ?? "tr" }

    /// Paketteki sıkıştırılmış dosyanın adresi (kaynaklar düzleştirilmiş ya da klasörde olabilir).
    static func packURL(_ name: String, _ ext: String, folder: String, bundle: Bundle = .main) -> URL? {
        bundle.url(forResource: name, withExtension: ext) ?? bundle.url(forResource: name, withExtension: ext, subdirectory: folder)
    }

    /// LZFSE ile sıkıştırılmış dosyanın açılmış hali.
    static func inflate(_ url: URL) -> Data? {
        guard let data = try? Data(contentsOf: url) else { return nil }
        return try? (data as NSData).decompressed(using: .lzfse) as Data
    }

    /// Bir dilin bütün tablosu (testler ve "her dildeki adı" arayan kod için).
    static func table(for loc: String, bundle: Bundle = .main) -> [String: String] {
        lock.lock()
        if let t = cache[loc] { lock.unlock(); return t }
        lock.unlock()
        var t: [String: String] = [:]
        if let url = packURL(loc + ".strings", "lzfse", folder: "Lang", bundle: bundle), let data = inflate(url),
           let dict = try? PropertyListSerialization.propertyList(from: data, format: nil) as? [String: String] {
            t = dict
        } else if let path = bundle.path(forResource: "Android", ofType: "strings", inDirectory: nil, forLocalization: loc),
                  let dict = NSDictionary(contentsOfFile: path) as? [String: String] {
            // K22 öncesi düz tablo (eski paket)
            t = dict
        }
        lock.lock(); cache[loc] = t; lock.unlock()
        return t
    }

    /// Paketteki dillerin listesi.
    static func languages(bundle: Bundle = .main) -> [String] {
        bundle.localizations.filter { $0 != "Base" && packURL($0 + ".strings", "lzfse", folder: "Lang", bundle: bundle) != nil }
    }

    static func string(_ key: String) -> String {
        let code = language
        lock.lock()
        if activeCode != code {
            lock.unlock()
            let t = table(for: code)
            lock.lock()
            activeCode = code
            active = t.isEmpty ? table(for: "tr") : t
        }
        let v = active[key]
        lock.unlock()
        return v ?? key
    }
}

/// Android metin kaynağı (`R.string.<ad>`), uygulamanın dilinde.
func L(_ key: String) -> String { AndroidStrings.string(key) }

/// Biçimli Android metni (`stringResource(id, args)`).
func L(_ key: String, _ args: CVarArg...) -> String {
    String(format: L(key), locale: Locale.current, arguments: args)
}
