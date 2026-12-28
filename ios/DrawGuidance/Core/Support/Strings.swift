import Foundation

/// v59 K22 (C17) Android metin kaynakları (`R.string.<ad>`). Her dilin tablosu uygulamanın içinde sıkıştırılmış durur
/// (`Lang/<dil>.strings.lzfse`, LZFSE) ve ilk kullanımda açılır; `.lproj` klasörlerinde yalnız sistemin istediği küçük
/// dosyalar kalır. v66: uygulamanın içinde yalnız Türkçe ve İngilizce var; öteki diller indirilen paketten
/// (`LanguagePackStore`). Dilde olmayan anahtar İngilizceye düşer.
enum AndroidStrings {
    private static let lock = NSLock()
    private static var cache: [String: [String: String]] = [:]
    private static var activeCode: String?
    private static var active: [String: String] = [:]

    /// Etkin dilin paket adı (`tr`, `en`, `zh-Hans` …): telefonun (ya da uygulamaya özel seçilen) dili, paketi cihazda yoksa
    /// İngilizce. `LanguagePacks.select` değiştirir.
    static var language: String {
        get {
            lock.lock(); defer { lock.unlock() }
            if let l = _language { return l }
            let l = AppLanguage.resolve(Locale.preferredLanguages, available: LanguagePackStore.isInstalled).active.pack
            _language = l
            return l
        }
        set { lock.lock(); _language = newValue; lock.unlock() }
    }
    private static var _language: String?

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
        } else if let f = LanguagePackStore.file(loc) {
            t = f.strings
        }
        // İndirilmemiş dilin boş tablosu saklanmaz: paket inince okunabilsin
        if !t.isEmpty { lock.lock(); cache[loc] = t; lock.unlock() }
        return t
    }

    /// Paketi değişen (inen, güncellenen) dilin tablosu yeniden okunur.
    static func forget(_ loc: String) {
        lock.lock(); cache[loc] = nil; if activeCode == loc { activeCode = nil }; lock.unlock()
    }

    /// Metinleri cihazda olan diller.
    static func languages() -> [String] { AppLanguage.all.filter(LanguagePackStore.isInstalled).map(\.pack) }

    static func string(_ key: String) -> String {
        let code = language
        lock.lock()
        if activeCode != code {
            lock.unlock()
            let t = table(for: code)
            lock.lock()
            activeCode = code
            active = t
        }
        let v = active[key]
        lock.unlock()
        return v ?? table(for: "en")[key] ?? key
    }

    /// Yalnız iOS'ta olan metinler (`Localizable.strings`): uygulamadaki `.lproj`, yoksa inen paket, yoksa İngilizce.
    static func iosString(_ key: String) -> String {
        let code = language
        if let v = lproj(code, key) ?? LanguagePackStore.file(code)?.ios[key] { return v }
        return lproj("en", key) ?? key
    }

    private static func lproj(_ loc: String, _ key: String) -> String? {
        guard let path = Bundle.main.path(forResource: loc, ofType: "lproj"), let b = Bundle(path: path) else { return nil }
        let v = b.localizedString(forKey: key, value: "\u{0}", table: nil)
        return v == "\u{0}" ? nil : v
    }
}

/// Yalnız iOS'ta olan metin, uygulamanın dilinde.
func LS(_ key: String) -> String { AndroidStrings.iosString(key) }

/// Android metin kaynağı (`R.string.<ad>`), uygulamanın dilinde.
func L(_ key: String) -> String { AndroidStrings.string(key) }

/// Biçimli Android metni (`stringResource(id, args)`).
func L(_ key: String, _ args: CVarArg...) -> String {
    String(format: L(key), locale: Locale.current, arguments: args)
}
