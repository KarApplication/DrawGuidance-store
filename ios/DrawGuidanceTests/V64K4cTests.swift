import XCTest
@testable import DrawGuidance

/// v64 K4c (Android `V64K4cRulesTest`): şekil boya katmanında fırçaya dönüşür, elips/ölçü/manyetik/bitişik kuralları,
/// vektör katmanı ve katman ağacı kayıtta korunur.
final class V64K4cTests: XCTestCase {
    private func rect(_ fill: String? = nil) throws -> Stroke {
        try XCTUnwrap(ShapeFactory.build("RECTANGLE", P(0, 0), P(100, 50),
                                         style: ShapeStyle(strokeColorHex: "#123456", strokeWidth: 4, fillColorHex: fill), id: "r", order: 3))
    }

    func testRasterize() throws {
        let out = V64Krita.rasterize(try rect(), brush: .CHARCOAL, sizePx: 9, opacity: 0.8)
        XCTAssertEqual(out.count, 1)
        XCTAssertNil(out[0].shape)
        XCTAssertEqual(out[0].brushType, .CHARCOAL)
        XCTAssertEqual(out[0].colorHex, "#123456")
        XCTAssertGreaterThan(out[0].points.count, 40)
        let filled = V64Krita.rasterize(try rect("#FF0000"), brush: .PENCIL, sizePx: 4, opacity: 1)
        XCTAssertEqual(filled.count, 2)
        XCTAssertEqual(filled[0].groupId, filled[1].groupId)
        XCTAssertEqual(V64Krita.rasterize(try rect(), brush: .ERASER, sizePx: 4, opacity: 1)[0].brushType, .PENCIL)
    }

    func testGeometry() {
        XCTAssertTrue(V64Krita.insideEllipse(P(0, 0), P(100, 50), P(50, 25)))
        XCTAssertFalse(V64Krita.insideEllipse(P(0, 0), P(100, 50), P(2, 2)))
        let (len, ang) = V64Krita.measure(P(0, 0), P(30, -40))
        XCTAssertEqual(len, 50, accuracy: 0.01); XCTAssertEqual(ang, 53.13, accuracy: 0.05)
        let ink = Stroke(id: "a", points: [StrokePoint(10, 10), StrokePoint(50, 10)], colorHex: "#000000", brushType: .PENCIL, sizePx: 4, opacity: 1, order: 0)
        let snapped = V64Krita.magnetic([P(12, 14), P(200, 200)], [ink], radius: 10)
        XCTAssertEqual(snapped[0].x, 10); XCTAssertEqual(snapped[1].x, 200)
        func line(_ id: String, _ x: Float, _ c: String) -> Stroke {
            Stroke(id: id, points: [StrokePoint(x, 0), StrokePoint(x + 20, 0)], colorHex: c, brushType: .PENCIL, sizePx: 4, opacity: 1, order: 0)
        }
        let strokes = [line("1", 0, "#FF0000"), line("2", 18, "#FE0101"), line("3", 36, "#FF0000"), line("4", 200, "#FF0000"), line("5", 54, "#00FF00")]
        XCTAssertEqual(V64Krita.contiguous(strokes, "1", gap: 2, tolerance: 0.1), ["1", "2", "3"])
    }

    func testLayerMetaRoundTrip() throws {
        let layers = [Layer.Default, Layer(id: "g", name: "Grup", group: true), Layer(id: "v", name: "Vektör 1", parentId: "g", vector: true)]
        let data = ContentCodec.encodePages([[]], layers: layers)
        let doc = try ContentCodec.decodeDocument(data)
        XCTAssertEqual(doc.layers, layers)
        XCTAssertTrue(doc.extras.isEmpty)
    }
}
