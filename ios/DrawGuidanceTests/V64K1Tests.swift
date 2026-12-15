import XCTest
@testable import DrawGuidance

/// v64 K1 (Android `V64K1RulesTest` ile aynı beklentiler): gelişmiş çizim yalnız vektörel, raster fırçalar ve animasyon
/// sanatsal çizimde, foto düzenleme yerine sanatsal çizim, vektörel çizimin hazır boyutları, yön ve birim.
final class V64K1Tests: XCTestCase {
    func testVectorDrawingHasNoRasterTools() {
        XCTAssertFalse(V56Flags.enabled(.ANIMATION, .ART))
        XCTAssertFalse(V56Flags.enabled(.RASTER_TOOLS, .ART))
        XCTAssertTrue(V56Flags.enabled(.ANIMATION, .SIMPLE_ART))
        XCTAssertTrue(V56Flags.enabled(.RASTER_TOOLS, .SIMPLE_ART))
        XCTAssertTrue(V56Flags.enabled(.RASTER_TOOLS, .COMIC))
        XCTAssertFalse(V56Flags.enabled(.RASTER_TOOLS, .NOTES))
        XCTAssertTrue(V56Flags.enabled(.ADV_PATHFINDER, .ART))
    }

    func testRasterBrushesOnlyInArtisticDrawing() {
        let vector = pickerBrushTypes(.ART)
        XCTAssertFalse(vector.isEmpty)
        XCTAssertFalse(vector.contains { $0.isRaster }, "vektörel çizimde raster fırça yok")
        let artistic = pickerBrushTypes(.SIMPLE_ART)
        for t in [BrushType.ACRYLIC, .OIL_PAINT, .FX_BLUR, .FX_HEAL] { XCTAssertTrue(artistic.contains(t), "\(t)") }
        XCTAssertTrue(Set(vector).isSubset(of: Set(artistic)))
        XCTAssertTrue(pickerBrushTypes(.COMIC).contains(.ACRYLIC))
    }

    func testVectorPresetsOrientationAndUnits() {
        let keys = CanvasSizing.presets(.ART).map(\.key)
        for k in ["letter_300", "a4_300", "web", "phone", "postcard", "square", "story", "business_card", "youtube_thumbnail"] {
            XCTAssertTrue(keys.contains(k), k)
        }
        XCTAssertEqual(keys.count, Set(keys).count)
        XCTAssertGreaterThanOrEqual(keys.count, 20)
        for p in CanvasSizing.presets(.ART) { XCTAssertNil(CanvasSizing.validate(p.width, p.height, Int64.max), p.key) }
        XCTAssertTrue(CanvasSizing.oriented(2480, 3508, landscape: true) == (3508, 2480))
        XCTAssertTrue(CanvasSizing.oriented(2480, 3508, landscape: false) == (2480, 3508))
        XCTAssertTrue(CanvasSizing.oriented(1080, 1080, landscape: true) == (1080, 1080))
        XCTAssertEqual(CanvasSizing.match(.ART, 3508, 2480), "a4_300")
        XCTAssertEqual(CanvasSizing.units(.ART), [.PX, .MM, .IN])
        XCTAssertEqual(CanvasSizing.units(.NOTES), [.PX, .IN, .CM])
        XCTAssertEqual(CanvasSizing.toPx(210, .MM, 300), 2480)
        // İlk hazır boyut türün öntanımlı boyutu
        XCTAssertEqual(CanvasSizing.presets(.ART)[0].width, CanvasKind.ART.defaultSize.width)
    }

    func testImageEditChoiceHasNoPhotoEditor() {
        XCTAssertNil(ImageEditChoice(rawValue: "PHOTO"))
        XCTAssertNotNil(ImageEditChoice(rawValue: "ARTISTIC"))
    }
}
