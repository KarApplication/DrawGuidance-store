import CryptoKit
import Foundation

/// v66 bir dilin bütün metinleri: arayüz (Android `R.string`), koddaki metinlerin tablosu ve yalnız iOS'ta olan metinler.
/// Dosyası (`<dil>.dglang`) LZFSE ile sıkıştırılmış JSON'dur; `ios/tools/strings-export/convert.py` üretir.
struct LanguagePackFile: Codable {
    static let VERSION = 1
    let v: Int
    let code: String
    let strings: [String: String]
    let table: String
    let ios: [String: String]
}

/// Uygulamayla gelen paket listesi (`packs.json`): her paketin içeriğinin SHA-256 özeti ve sıkıştırılmış boyutu.
struct LanguagePackIndex: Decodable {
    struct Entry: Decodable { let sha: String; let size: Int }
    let v: Int
    let packs: [String: Entry]

    static let bundled: LanguagePackIndex = {
        guard let url = AndroidStrings.packURL("packs", "json", folder: "Lang"), let d = try? Data(contentsOf: url),
              let i = try? JSONDecoder().decode(LanguagePackIndex.self, from: d) else { return LanguagePackIndex(v: LanguagePackFile.VERSION, packs: [:]) }
        return i
    }()
}

/// v66 indirilen dil paketlerinin cihazdaki yeri: `Application Support/Lang/<dil>.dglang`. Türkçe ve İngilizce uygulamanın
/// içindedir. iOS 26 ve üstünde Apple'ın barındırdığı paket (`AppleLanguagePacks`) da kurulu sayılır.
enum LanguagePackStore {
    /// Testler değiştirir.
    static var root: URL = {
        let support = (try? FileManager.default.url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true))
            ?? FileManager.default.temporaryDirectory
        return support.appendingPathComponent("Lang")
    }()

    private static let lock = NSLock()
    private static var cache: [String: LanguagePackFile] = [:]

    static func url(_ pack: String) -> URL { root.appendingPathComponent(pack + ".dglang") }

    /// Dilin metinleri uygulamanın içinde mi.
    static func isBundled(_ pack: String) -> Bool { AndroidStrings.packURL(pack + ".strings", "lzfse", folder: "Lang") != nil }

    static func isInstalled(_ lang: AppLanguage) -> Bool {
        isBundled(lang.pack) || FileManager.default.fileExists(atPath: url(lang.pack).path) || AppleLanguagePacks.data(lang.pack) != nil
    }

    static func file(_ pack: String) -> LanguagePackFile? {
        lock.lock()
        if let f = cache[pack] { lock.unlock(); return f }
        lock.unlock()
        // Bozuk dosya yokmuş gibi davranılır: silinir ve dil yeniden indirilebilir
        var found: LanguagePackFile?
        if let d = try? Data(contentsOf: url(pack)) {
            found = decode(d)?.file
            if found == nil { try? FileManager.default.removeItem(at: url(pack)) }
        }
        if found == nil, let d = AppleLanguagePacks.data(pack) { found = decode(d)?.file }
        guard let f = found else { return nil }
        lock.lock(); cache[pack] = f; lock.unlock()
        return f
    }

    /// Sıkıştırılmış paketi açar; `sha` açılmış içeriğin özetidir (sıkıştırma sürümü değişse de aynı kalır).
    static func decode(_ data: Data) -> (file: LanguagePackFile, sha: String)? {
        guard let raw = try? (data as NSData).decompressed(using: .lzfse) as Data,
              let f = try? JSONDecoder().decode(LanguagePackFile.self, from: raw), f.v == LanguagePackFile.VERSION, !f.strings.isEmpty else { return nil }
        return (f, SHA256.hash(data: raw).map { String(format: "%02x", $0) }.joined())
    }

    /// İndirilen paketi denetleyip yerine koyar. Özet tutmazsa (bozuk ya da değiştirilmiş dosya) kurulmaz.
    static func install(_ data: Data, pack: String, sha: String?) throws {
        guard let d = decode(data), sha == nil || d.sha == sha else { throw LanguagePackFailure.unavailable }
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        try data.write(to: url(pack), options: .atomic)
        forget(pack)
    }

    static func forget(_ pack: String) {
        lock.lock(); cache[pack] = nil; lock.unlock()
        AndroidStrings.forget(pack)
    }
}
