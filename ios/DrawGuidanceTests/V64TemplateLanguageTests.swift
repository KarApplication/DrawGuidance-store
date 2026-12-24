import XCTest
@testable import DrawGuidance

/// Hazır şablonların yazıları, şekil ve diyagram etiketleri etkin dilde açılır (Android `V64TemplateLanguageTest`).
final class V64TemplateLanguageTests: XCTestCase {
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
