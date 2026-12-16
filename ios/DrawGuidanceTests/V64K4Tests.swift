import XCTest
@testable import DrawGuidance

/// v64 K4 (Android `V64K4RulesTest` ile aynı): şekil kütüphaneleri, sanatsal çizimin menü düzeni ve araç bayrağı.
final class V64K4Tests: XCTestCase {
    func testArtisticCategories() {
        let cats = ShapePicker.categories(.SIMPLE_ART)
        XCTAssertEqual(cats.map(\.id), [ShapePicker.DRAWING_AIDS, ShapePicker.ART_NATURE, ShapePicker.ART_OBJECTS])
        let items = cats.flatMap(\.items)
        XCTAssertEqual(items.count, Set(items).count)
        XCTAssertTrue(items.contains("SUN") && items.contains("HOUSE"))
    }

    func testVectorCategories() {
        let ids = ShapePicker.categories(.ART).map(\.id)
        XCTAssertTrue(ids.contains(ShapePicker.LOGO) && ids.contains(ShapePicker.TYPOGRAPHY))
        XCTAssertFalse(ids.contains(ShapePicker.DRAWING_AIDS))
        XCTAssertFalse(ids.contains(ShapePicker.FEATURED_ID))
        let logo = ShapeLibrary.shared.categories.first { $0.id == ShapePicker.LOGO }
        XCTAssertGreaterThanOrEqual(logo?.shapes.count ?? 0, 12)
    }

    func testFlagsAndChrome() {
        XCTAssertTrue(V56Flags.enabled(.ARTISTIC_TOOLS, .SIMPLE_ART))
        XCTAssertFalse(V56Flags.enabled(.ARTISTIC_TOOLS, .ART))
        XCTAssertFalse(CanvasKind.SIMPLE_ART.simpleChrome)
        XCTAssertTrue(CanvasKind.SIMPLE_NOTES.simpleChrome)
    }
}
