import XCTest
@testable import DrawGuidance

/// v64 K15–K20 (Android `V64K15K20Test`): mod sırası, canlı raster efekt modeli ve kaydı.
final class V64K15K20Tests: XCTestCase {
    func testArtModeOrder() {
        XCTAssertEqual(EditMode.toolbar(for: .ART), [.DRAW, .SELECT, .EDIT_PICK, .ADD])
        XCTAssertEqual(EditMode.toolbar(for: .SIMPLE_ART), [.DRAW, .SELECT, .EDIT_PICK, .ADD])
        XCTAssertEqual(EditMode.toolbar(for: .NOTES), EditMode.toolbar)
    }

    func testLiveFxAddReplaceClearAndCodable() throws {
        let base = Stroke(id: "r", points: [StrokePoint(0, 0), StrokePoint(100, 50)], colorHex: "#123456",
                          brushType: .PENCIL, sizePx: 4, opacity: 1, order: 1)
        let a = RasterFxOps.add(base, RasterFx(id: "gaussian_blur", values: ["radius": 6]))
        XCTAssertTrue(RasterFxOps.has(a))
        let b = RasterFxOps.add(a, RasterFx(id: "invert"))
        XCTAssertEqual(b.style2?.rasterFx.map(\.id), ["gaussian_blur", "invert"])
        let c = RasterFxOps.add(b, RasterFx(id: "grayscale"), replaceLast: true)
        XCTAssertEqual(c.style2?.rasterFx.map(\.id), ["gaussian_blur", "grayscale"])
        XCTAssertNil(RasterFxOps.clear(c).style2)
        // Kayıt Android ile aynı alan adlarıyla
        let data = try JSONEncoder().encode(c.style2!)
        let json = String(data: data, encoding: .utf8) ?? ""
        XCTAssertTrue(json.contains("\"rasterFx\""))
        let back = try JSONDecoder().decode(VectorStyle.self, from: data)
        XCTAssertEqual(back.rasterFx, c.style2!.rasterFx)
        // Eski kayıt (alan yok) boş liste
        let old = try JSONDecoder().decode(VectorStyle.self, from: Data("{}".utf8))
        XCTAssertTrue(old.rasterFx.isEmpty)
    }
}
