import XCTest
@testable import DrawGuidance

/// v59 K18 (C13) çizim yardımcıları ve "Öne çıkanlar" (Android `V59K18Test` ile aynı denetimler).
@MainActor
final class V59K18Tests: XCTestCase {
    func testDrawingAidsInBundle() throws {
        let cat = try XCTUnwrap(ShapeLibrary.shared.categories.first { $0.id == ShapePicker.DRAWING_AIDS })
        XCTAssertEqual(cat.shapes.count, 13)
        XCTAssertEqual(ShapePicker.newIds.count, 13)
    }

    func testFeaturedFirstOnArtCanvases() {
        for k in [CanvasKind.ART, .SIMPLE_ART] {
            let cats = ShapePicker.categories(k)
            XCTAssertEqual(cats.first?.id, ShapePicker.FEATURED_ID)
            XCTAssertEqual(cats.first?.items, ShapePicker.FEATURED.map { ShapeLibrary.PREFIX + $0 })
            XCTAssertTrue(cats.contains { $0.id == ShapePicker.DRAWING_AIDS })
        }
        for k in [CanvasKind.NOTES, .KIDS, .COMIC] {
            XCTAssertFalse(ShapePicker.categories(k).contains { $0.id == ShapePicker.FEATURED_ID })
        }
        for id in ShapePicker.FEATURED { XCTAssertNotNil(ShapeLibrary.shared.find(ShapeLibrary.PREFIX + id), id) }
        XCTAssertTrue(ShapePicker.isNew("lib.gen.thirds_grid"))
        XCTAssertFalse(ShapePicker.isNew("lib.gen.cloud"))
    }

    func testFeaturedThumbnailsRender() {
        for id in ShapePicker.FEATURED.prefix(13) { XCTAssertNotNil(ShapePicker.thumbnail(ShapeLibrary.PREFIX + id), id) }
    }
}
