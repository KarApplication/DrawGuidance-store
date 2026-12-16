import XCTest
@testable import DrawGuidance

/// v64 K2 (Android `V64K2RulesTest` ile aynı beklentiler): Düzenle › Vektör araçları.
final class V64K2Tests: XCTestCase {
    private func line(_ id: String, y: Float = 100, n: Int = 11) -> Stroke {
        Stroke(id: id, points: (0..<n).map { StrokePoint(Float($0) * 20, y) }, colorHex: "#000000", brushType: .FINELINER, sizePx: 4, opacity: 1, order: 0)
    }

    func testFlagOnlyInVectorDrawing() {
        XCTAssertTrue(V56Flags.enabled(.VECTOR_TOOLS, .ART))
        XCTAssertFalse(V56Flags.enabled(.VECTOR_TOOLS, .SIMPLE_ART))
        XCTAssertFalse(V56Flags.enabled(.VECTOR_TOOLS, .NOTES))
    }

    func testBrushesMoveOnlyPointsInsideRadius() {
        let s = [line("a")]
        let ids = V64VectorTools.targets(s, [], .WARP)
        XCTAssertEqual(ids, ["a"])
        let prep = V64VectorTools.prepare(s, ids)
        XCTAssertGreaterThan(prep[0].points.count, s[0].points.count)
        let warped = V64VectorTools.brush(prep, ids, .WARP, 100, 100, 0, 30, radius: 40, strength: 1)[0]
        XCTAssertTrue(warped.points.contains { $0.y > 110 })
        XCTAssertTrue(warped.points.filter { abs($0.x - 100) >= 40 }.allSatisfy { $0.y == 100 })
        for r in [V64VectorTools.Reshape.TWIRL, .PUCKER, .BLOAT, .SCALLOP, .CRYSTALLIZE, .WRINKLE] {
            let out = V64VectorTools.brush(prep, ids, r, 100, 110, 0, 0, radius: 40, strength: 1)[0]
            XCTAssertNotEqual(out.points, prep[0].points, r.rawValue)
            XCTAssertEqual(out.points, V64VectorTools.brush(prep, ids, r, 100, 110, 0, 0, radius: 40, strength: 1)[0].points)
        }
        XCTAssertEqual(V64VectorTools.targets([line("a"), line("b", y: 300)], ["b"], .WARP), ["b"])
    }

    func testWidthProfileGrowsAndThins() {
        let s = V64VectorTools.prepare([line("a")], ["a"])
        let wide = V64VectorTools.brush(s, ["a"], .WIDTH, 100, 100, 0, 0, radius: 30, strength: 1)[0]
        XCTAssertTrue(V64VectorTools.hasWidthProfile(wide))
        let mid = wide.points.indices.min { abs(wide.points[$0].x - 100) < abs(wide.points[$1].x - 100) }!
        XCTAssertGreaterThan(V64VectorTools.widthAt(wide, mid), 1.05)
        XCTAssertEqual(V64VectorTools.widthAt(wide, 0), 1, accuracy: 0.01)
        let thin = V64VectorTools.brush([wide], ["a"], .WIDTH, 100, 100, 0, 0, radius: 30, strength: 1, invert: true)[0]
        XCTAssertLessThan(V64VectorTools.widthAt(thin, mid), V64VectorTools.widthAt(wide, mid))
    }

    func testPathEraserSplitsAndJoinReconnects() {
        let prep = V64VectorTools.prepare([line("a")], ["a"])
        var n = 0
        let cut = V64VectorTools.brush(prep, ["a"], .PATH_ERASER, 100, 100, 0, 0, radius: 15, strength: 1) { n += 1; return "p\(n)" }
        XCTAssertEqual(cut.count, 2)
        let joined = V64VectorTools.join(cut, Set(cut.map(\.id)))!
        XCTAssertEqual(joined.count, 1)
        XCTAssertEqual(joined[0].points.first!.x, 0, accuracy: 0.01)
        XCTAssertEqual(joined[0].points.last!.x, 200, accuracy: 0.01)
        let closed = V64VectorTools.join([line("a")], ["a"])![0]
        XCTAssertEqual(closed.points.first, closed.points.last)
        XCTAssertNil(V64VectorTools.join([], []))
    }

    func testCircleThroughThreePointsAndLassos() {
        let c = V64VectorTools.circleThrough(0, 0, 100, 0, 50, 50)!
        XCTAssertEqual(c[0], 50, accuracy: 0.01); XCTAssertEqual(c[1], 0, accuracy: 0.01); XCTAssertEqual(c[2], 50, accuracy: 0.01)
        XCTAssertNil(V64VectorTools.circleThrough(0, 0, 10, 10, 20, 20))
        let poly = [StrokePoint(0, 0), StrokePoint(100, 0), StrokePoint(100, 100), StrokePoint(0, 100)]
        XCTAssertTrue(V64VectorTools.encloses(poly, 10, 10, 90, 90))
        XCTAssertFalse(V64VectorTools.encloses(poly, 10, 10, 120, 90))
        XCTAssertTrue(V64VectorTools.closesPolygon(poly, 3, 2, 8))
    }

    func testPencilSimplifiesShakyPath() {
        let shaky = (0...200).map { StrokePoint(Float($0), $0 % 2 == 0 ? 0.6 : -0.6) }
        let p = V64VectorTools.pencilPath(shaky, 1.2)
        XCTAssertLessThan(p.count, shaky.count / 3)
        XCTAssertTrue(p.allSatisfy { abs($0.y) < 1 })
    }

    /// Android ile aynı tohum (buruştur iki platformda aynı sonucu verir).
    func testJavaHashMatchesAndroid() {
        XCTAssertEqual(V64VectorTools.javaHash("abc"), 96354)
        XCTAssertEqual(V64VectorTools.javaHash(""), 0)
    }
}
