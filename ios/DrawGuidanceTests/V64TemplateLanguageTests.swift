import XCTest
@testable import DrawGuidance

/// Hazır şablonların yazıları, şekil ve diyagram etiketleri etkin dilde açılır (Android `V64TemplateLanguageTest`).
final class V64TemplateLanguageTests: XCTestCase {
    override func setUpWithError() throws { try LangFixtures.install() }
    override func tearDown() { LangFixtures.emptyStore() }

    /// Belgede Türkçe saklanan ilk katmanın adı her dilde çevrilerek gösterilir.
    func testDefaultLayerNameFollowsTheLanguage() {
        let old = I18n.language
        defer { I18n.setLanguage(old) }
        for lang in ["en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"] {
            I18n.setLanguage(lang)
            let shown = I18n.tr(Layer.Default.name)
            XCTAssertTrue(!shown.contains("Katman") && shown.contains("1"), "\(lang): \(shown)")
        }
    }

    /// Pencerelerde Türkçe saklanan liste adları (şablon, efekt, formül, yazı tipi, renk) her dilde çevrilir.
    func testCatalogTitlesFollowTheLanguage() {
        let old = I18n.language
        defer { I18n.setLanguage(old) }
        var titles = TemplateGroup.allCases.map(\.title) + ComicTemplates.all.map(\.title) + ComicEffects.all.map(\.title)
        titles += FormulaCatalog.categories.flatMap { [$0.title] + $0.templates.map(\.title) }
        titles += TextFont.allCases.map(\.title) + KidsColors.all.map(\.1) + ["Grafikler", "Grafik eğrileri"]
        let turkish = CharacterSet(charactersIn: "çğışöüÇĞİŞÖÜ")
        for lang in ["en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"] {
            I18n.setLanguage(lang)
            let open = titles.filter { $0.rangeOfCharacter(from: turkish) != nil && I18n.tr($0) == $0 }
            XCTAssertEqual(open, [], lang)
        }
        for key in ["v45_kids_eraser", "v46_tut_kids_brush", "v45_kids_brush_size"] { XCTAssertNotEqual(L(key), key) }
    }

    func testTemplatesFollowTheLanguage() throws {
        let old = I18n.language
        defer { I18n.setLanguage(old) }
        I18n.setLanguage("en")
        func page(_ id: String) throws -> [Stroke] { try XCTUnwrap(CanvasTemplates.prepare(id, canvasName: "x"), id).pages.flatMap { $0 } }
        let shop = try page("simple_shopping").compactMap { $0.text?.content }
        XCTAssertTrue(shop.contains("Shopping List"), "\(shop)")
        let chem = try page("notes_chemistry").flatMap { $0.shape?.subpaths ?? [] }.compactMap(\.label)
        XCTAssertTrue(chem.contains("acidic") && chem.contains("glucose · M = 180.16 g/mol") && !chem.contains("asidik"), "\(chem)")
        XCTAssertTrue(try page("notes_mindmap").contains { $0.diagram?.nodes.contains { $0.text == "Photosynthesis" } ?? false })
        XCTAssertTrue(try page("notes_physics").contains { $0.shape?.subpaths.contains { $0.label == "R = 40.8 m; h = 10.2 m" } ?? false })
    }
}
