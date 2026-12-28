import XCTest
@testable import DrawGuidance

/// v59 K22 (C17) iOS dil paketleri: her dilin tablosu sıkıştırılmış (LZFSE) pakette, bütün anahtarlar ve yer tutucular
/// tam; koddaki metinlerin tabloları da sıkıştırılmış; `.lproj` klasörlerinde düz Android tablosu kalmadı.
final class V59K22Tests: XCTestCase {
    /// v66: Türkçe ve İngilizce uygulamada, öteki diller inen pakette.
    override func setUpWithError() throws { try LangFixtures.install() }
    override func tearDown() { LangFixtures.emptyStore() }

    private let langs = ["tr", "en", "ar", "ja", "ko", "ru", "zh-Hans", "hi", "kk"]

    private func placeholders(_ s: String) -> [String] {
        let re = try! NSRegularExpression(pattern: #"%(?:\d+\$)?[sdf@]|%%|\{\d+\}"#)
        return re.matches(in: s, range: NSRange(s.startIndex..., in: s)).map { String(s[Range($0.range, in: s)!]) }.sorted()
    }

    func testEveryLanguagePackIsCompleteAndCompressed() throws {
        let base = AndroidStrings.table(for: "tr")
        let en = AndroidStrings.table(for: "en")
        XCTAssertGreaterThan(base.count, 4000)
        for lang in langs {
            let url = AndroidStrings.packURL(lang + ".strings", "lzfse", folder: "Lang") ?? LanguagePackStore.url(lang)
            let size = try XCTUnwrap(try url.resourceValues(forKeys: [.fileSizeKey]).fileSize)
            let t = AndroidStrings.table(for: lang)
            XCTAssertEqual(Set(t.keys).intersection(base.keys).count, base.count, lang)
            // Sıkıştırma: dosya açılmış halinden en az 2 kat küçük
            let table = LanguagePackStore.file(lang)?.table.utf8.count ?? 0
            let raw = table + t.reduce(0) { $0 + $1.key.utf8.count + $1.value.utf8.count }
            XCTAssertLessThan(size * 2, raw, lang)
            let marker = lang == "zh-Hans" ? "zh" : lang
            XCTAssertEqual(t["v59_lang_marker"], marker)
            for (k, v) in base where k != "v59_lang_marker" {
                let ref = lang == "tr" || lang == "en" ? v : (en[k] ?? v)
                XCTAssertEqual(placeholders(t[k] ?? ""), placeholders(ref), "\(lang) \(k)")
            }
            // Düz tablo .lproj'ta kalmadı
            XCTAssertNil(Bundle.main.path(forResource: "Android", ofType: "strings", inDirectory: nil, forLocalization: lang), lang)
        }
    }

    func testCodeTextTablesAndLookup() {
        for code in ["en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"] {
            XCTAssertGreaterThan(I18n.load(code).count, 3000, code)
        }
        XCTAssertNotEqual(L("language_title"), "language_title")
        XCTAssertEqual(L("olmayan_anahtar_k22"), "olmayan_anahtar_k22")
        XCTAssertTrue(Set(AndroidStrings.languages()).isSuperset(of: Set(langs)))
    }
}
