import XCTest
@testable import DrawGuidance

/// Eski 7 dilin paketleri (`Fixtures/LangPacks`) geçici klasöre kurulur: v66'dan beri bu diller uygulamanın içinde değil.
enum LangFixtures {
    static let packs = ["ar", "ja", "ko", "ru", "zh-Hans", "hi", "kk"]

    static func data(_ pack: String) throws -> Data {
        let url = try XCTUnwrap(Bundle(for: V66LanguagePacksTests.self).url(forResource: pack, withExtension: "dglang", subdirectory: "Fixtures/LangPacks"), pack)
        return try Data(contentsOf: url)
    }

    static func emptyStore() {
        LanguagePackStore.root = FileManager.default.temporaryDirectory.appendingPathComponent("lang-" + UUID().uuidString)
        packs.forEach(LanguagePackStore.forget)
    }

    static func install(_ list: [String] = packs) throws {
        emptyStore()
        for p in list { try LanguagePackStore.install(try data(p), pack: p, sha: nil) }
    }
}

/// v66 dil paketleri: dil seçimi, kurulum ve denetim, indirme durumları (gerçek yüzde, hata, yeniden deneme), ağ.
@MainActor
final class V66LanguagePacksTests: XCTestCase {
    private var defaults: UserDefaults!
    private let suite = "v66-" + UUID().uuidString
    private var strings = "", code = ""

    override func setUp() async throws {
        strings = AndroidStrings.language
        code = I18n.language
        defaults = UserDefaults(suiteName: suite)
        LangFixtures.emptyStore()
    }

    override func tearDown() async throws {
        AndroidStrings.language = strings
        I18n.setLanguage(code)
        StubProtocol.handler = nil
        LangFixtures.emptyStore()
        defaults.removePersistentDomain(forName: suite)
    }

    private func wait(_ what: String, _ ok: () -> Bool) async throws {
        for _ in 0..<200 { if ok() { return }; try await Task.sleep(nanoseconds: 20_000_000) }
        XCTFail(what)
    }

    /// Testin yürüttüğü indirme.
    private final class Manual: @unchecked Sendable {
        var progress: ((Double) -> Void)?
        var finish: CheckedContinuation<Void, Error>?
        var calls = 0
    }

    func testCatalogAndMatching() {
        XCTAssertGreaterThanOrEqual(AppLanguage.all.count, 9)
        XCTAssertEqual(Set(AppLanguage.all.map(\.pack)).count, AppLanguage.all.count)
        XCTAssertEqual(AppLanguage.match("ru-UA")?.code, "ru")
        XCTAssertEqual(AppLanguage.match("zh-Hans-SG")?.code, "zh")
        XCTAssertEqual(AppLanguage.match("zh-Hant-HK")?.code, AppLanguage.by("zh-TW") == nil ? "zh" : "zh-TW")
        XCTAssertNil(AppLanguage.match("qaa"))
        XCTAssertNil(AppLanguage.match(nil))
        // İstenen dilin paketi yoksa tercihlerdeki ilk kurulu dil, o da yoksa İngilizce
        let bundled: (AppLanguage) -> Bool = { ["tr", "en"].contains($0.code) }
        var r = AppLanguage.resolve(["ja-JP", "tr-TR"], available: bundled)
        XCTAssertEqual([r.wanted.code, r.active.code], ["ja", "tr"])
        r = AppLanguage.resolve(["ja-JP"], available: bundled)
        XCTAssertEqual([r.wanted.code, r.active.code], ["ja", "en"])
        r = AppLanguage.resolve(["qaa"], available: bundled)
        XCTAssertEqual([r.wanted.code, r.active.code], ["en", "en"])
    }

    /// Uygulamanın içinde yalnız Türkçe ve İngilizce var; öteki bütün dillerin paketi listede.
    func testOnlyTurkishAndEnglishAreBundled() {
        XCTAssertEqual(Set(AppLanguage.all.filter { LanguagePackStore.isBundled($0.pack) }.map(\.code)), ["tr", "en"])
        let listed = Set(LanguagePackIndex.bundled.packs.keys)
        XCTAssertEqual(listed, Set(AppLanguage.all.map(\.pack)).subtracting(["tr", "en"]))
        XCTAssertEqual(LanguagePackIndex.bundled.v, LanguagePackFile.VERSION)
    }

    func testInstallVerifiesContent() throws {
        let data = try LangFixtures.data("ja")
        let sha = try XCTUnwrap(LanguagePackStore.decode(data)).sha
        XCTAssertEqual(sha, LanguagePackIndex.bundled.packs["ja"]?.sha, "deneme paketi listeyle aynı içerikte olmalı")
        XCTAssertThrowsError(try LanguagePackStore.install(data, pack: "ja", sha: String(repeating: "0", count: 64)))
        XCTAssertThrowsError(try LanguagePackStore.install(Data("bozuk".utf8), pack: "ja", sha: nil))
        XCTAssertFalse(LanguagePackStore.isInstalled(AppLanguage.by("ja")!))
        XCTAssertTrue(AndroidStrings.table(for: "ja").isEmpty)
        try LanguagePackStore.install(data, pack: "ja", sha: sha)
        XCTAssertTrue(LanguagePackStore.isInstalled(AppLanguage.by("ja")!))
        XCTAssertEqual(AndroidStrings.table(for: "ja")["v59_lang_marker"], "ja")
        XCTAssertGreaterThan(I18n.load("ja").count, 3000)
        // Diskte bozulan paket yok sayılır ve yeniden indirilebilir
        try Data("bozuk".utf8).write(to: LanguagePackStore.url("ja"))
        LanguagePackStore.forget("ja")
        XCTAssertNil(LanguagePackStore.file("ja"))
        XCTAssertFalse(LanguagePackStore.isInstalled(AppLanguage.by("ja")!))
    }

    func testStatesFollowTheDownload() async throws {
        let m = Manual(), ja = AppLanguage.by("ja")!
        let packs = LanguagePacks(preferred: ["tr"], defaults: defaults) { lang, p in
            m.calls += 1
            m.progress = p
            try await withCheckedThrowingContinuation { (c: CheckedContinuation<Void, Error>) in m.finish = c }
            try LanguagePackStore.install(try LangFixtures.data(lang.pack), pack: lang.pack, sha: nil)
        }
        XCTAssertEqual(packs.state(.english), .installed)
        XCTAssertEqual(packs.state(ja), .notInstalled)
        // Kurulmamış dil seçilemez
        packs.select(ja)
        XCTAssertEqual(packs.active.code, "tr")
        packs.download(ja)
        packs.download(ja)
        XCTAssertEqual(packs.state(ja), .downloading(nil), "boyut bildirilmeden yüzde uydurulmaz")
        try await wait("başladı") { m.finish != nil }
        m.progress?(0.4)
        try await wait("yüzde") { packs.state(ja) == .downloading(0.4) }
        packs.select(ja)
        XCTAssertEqual(packs.active.code, "tr", "inerken seçilemez")
        packs.refresh()
        XCTAssertEqual(packs.state(ja), .downloading(0.4))
        // Hata görünür kalır, yeniden denenince baştan başlar
        m.finish?.resume(throwing: URLError(.notConnectedToInternet)); m.finish = nil
        try await wait("hata") { packs.state(ja) == .failed(.network) }
        packs.refresh()
        XCTAssertEqual(packs.state(ja), .failed(.network))
        packs.download(ja)
        XCTAssertEqual(packs.state(ja), .downloading(nil))
        try await wait("yeniden") { m.finish != nil }
        m.finish?.resume(); m.finish = nil
        try await wait("kuruldu") { packs.state(ja) == .installed }
        XCTAssertEqual(m.calls, 2)
        // Seçilince metinler hemen değişir, seçim iOS'un uygulama diline yazılır
        packs.select(ja)
        XCTAssertEqual(packs.active.code, "ja")
        XCTAssertTrue(packs.chosen)
        // Koşucu dili -AppleLanguages ile verir ve o her okumada öne geçer: yazılan değere doğrudan bakılır
        XCTAssertEqual((defaults.persistentDomain(forName: suite)?["AppleLanguages"] as? [String])?.first, "ja-JP")
        XCTAssertEqual(L("v59_lang_marker"), "ja")
        XCTAssertEqual(I18n.language, "ja")
        XCTAssertNotEqual(LS("ios.version"), "ios.version")
    }

    /// Telefonun dili uygulamada yoksa açılış penceresi gerekir (`wanted` ≠ `active`); paket inince o dile geçilir.
    func testFirstLaunchInAnotherLanguage() async throws {
        let packs = LanguagePacks(preferred: ["ru-RU"], defaults: defaults) { lang, _ in
            try LanguagePackStore.install(try LangFixtures.data(lang.pack), pack: lang.pack, sha: nil)
        }
        XCTAssertEqual([packs.wanted.code, packs.active.code], ["ru", "en"])
        packs.download(packs.wanted)
        try await wait("kuruldu") { packs.state(packs.wanted) == .installed }
        packs.select(packs.wanted, byUser: false)
        XCTAssertEqual(packs.active.code, "ru")
        XCTAssertFalse(packs.chosen)
        XCTAssertFalse(packs.chosen)
    }

    func testServerDownloadReportsProgressAndErrors() async throws {
        let data = try LangFixtures.data("ko")
        let sha = try XCTUnwrap(LanguagePackStore.decode(data)).sha
        let config = URLSessionConfiguration.ephemeral
        config.protocolClasses = [StubProtocol.self]
        let server = ServerLanguagePacks(index: LanguagePackIndex(v: 1, packs: ["ko": .init(sha: sha)]), session: URLSession(configuration: config))
        var asked: URL?
        StubProtocol.handler = { r in asked = r.url; return (200, data) }
        let seen = Seen()
        try await server.download("ko") { seen.add($0) }
        XCTAssertEqual(asked?.absoluteString, "https://drawapi.ahmetkar.com/api/v1/lang/ko-\(sha.prefix(12)).dglang")
        XCTAssertTrue(LanguagePackStore.isInstalled(AppLanguage.by("ko")!))
        XCTAssertEqual(seen.values, seen.values.sorted())
        // Yayımlanmamış paket, bozuk içerik, listede olmayan dil
        StubProtocol.handler = { _ in (404, Data()) }
        await assertFails(server, "ko", .unavailable)
        StubProtocol.handler = { _ in (200, Data("bozuk".utf8)) }
        await assertFails(server, "ko", .unavailable)
        await assertFails(server, "ja", .unavailable)
        XCTAssertEqual(LanguagePackFailure.of(URLError(.timedOut)), .network)
        XCTAssertEqual(LanguagePackFailure.of(CocoaError(.fileWriteOutOfSpace)), .storage)
    }

    private func assertFails(_ server: ServerLanguagePacks, _ pack: String, _ expected: LanguagePackFailure) async {
        do { try await server.download(pack) { _ in }; XCTFail(pack) } catch { XCTAssertEqual(LanguagePackFailure.of(error), expected) }
    }

    func testNamesOrderSearchAndStatus() {
        let tr = AppLanguage.turkish, ja = AppLanguage.by("ja")!
        XCTAssertEqual(LanguageNames.display(ja, tr), "Japonca")
        let order = LanguageNames.order(tr) { ["tr", "en"].contains($0.code) }
        XCTAssertEqual(order.prefix(2).map(\.code), ["tr", "en"])
        XCTAssertEqual(order.count, AppLanguage.all.count)
        XCTAssertTrue(LanguageNames.matches(ja, tr, "japonca") && LanguageNames.matches(ja, tr, "JAPANESE") && LanguageNames.matches(tr, .english, "turkce"))
        XCTAssertFalse(LanguageNames.matches(ja, tr, "korece"))
        AndroidStrings.language = "tr"
        I18n.setLanguage("tr")
        XCTAssertEqual(LanguageNames.status(.downloading(0.45)), "İndiriliyor %45")
        XCTAssertEqual(LanguageNames.status(.failed(.network)), L("v59_lang_download_failed"))
    }

    private final class Seen: @unchecked Sendable {
        private let lock = NSLock()
        private var list: [Double] = []
        func add(_ v: Double) { lock.lock(); list.append(v); lock.unlock() }
        var values: [Double] { lock.lock(); defer { lock.unlock() }; return list }
    }
}

/// Ağ isteklerini testte yanıtlayan protokol.
final class StubProtocol: URLProtocol {
    static var handler: ((URLRequest) -> (Int, Data))?
    override class func canInit(with request: URLRequest) -> Bool { handler != nil }
    override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }
    override func startLoading() {
        guard let h = Self.handler else { return }
        let (status, data) = h(request)
        let r = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: ["Content-Length": "\(data.count)"])!
        client?.urlProtocol(self, didReceive: r, cacheStoragePolicy: .notAllowed)
        client?.urlProtocol(self, didLoad: data)
        client?.urlProtocolDidFinishLoading(self)
    }
    override func stopLoading() {}
}
