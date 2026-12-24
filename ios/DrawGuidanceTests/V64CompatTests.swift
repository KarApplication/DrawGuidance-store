import XCTest
@testable import DrawGuidance

/// v64 eski ve bozuk tuvaller (Android `V64CompatTest` ile aynı durumlar): yer tutucu, kurtarma, çökmeme.
final class V64CompatTests: XCTestCase {
    private func el(_ id: String, _ type: BrushType, _ pts: [StrokePoint]? = nil) -> Stroke {
        Stroke(id: id, points: pts ?? [StrokePoint(50, 50), StrokePoint(250, 50), StrokePoint(250, 200), StrokePoint(50, 200)],
               colorHex: "#112233", brushType: type, sizePx: 4, opacity: 1, order: 0)
    }

    private func inked(_ s: Stroke) -> Int {
        let c = CGContext(data: nil, width: 300, height: 300, bitsPerComponent: 8, bytesPerRow: 1200, space: CGColorSpaceCreateDeviceRGB(),
                          bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
        c.translateBy(x: 0, y: 300); c.scaleBy(x: 1, y: -1)
        StrokeRenderer.drawStroke(c, s)
        let p = c.data!.assumingMemoryBound(to: UInt8.self)
        return (0..<90_000).filter { p[$0 * 4 + 3] > 60 }.count
    }

    func testUnreadableShapeKeepsRawDataAndDrawsPlaceholder() throws {
        var s = el("a", .SHAPE); s.lost = "{\"kind\":\"eski.sekil\",\"subpaths\":\"bilinmeyen\"}"
        let back = try ContentCodec.decode(ContentCodec.encode([s, el("b", .PENCIL)]))
        XCTAssertEqual(back.count, 2)
        XCTAssertNil(back[0].shape); XCTAssertEqual(back[0].lost, s.lost); XCTAssertTrue(Compat.isMissing(back[0]))
        XCTAssertEqual(try ContentCodec.decode(ContentCodec.encode(back))[0].lost, s.lost)
        XCTAssertGreaterThan(inked(back[0]), 100)
        XCTAssertEqual(Compat.missingCount([back]), 1)
    }

    func testUnknownDiagramKindAndFontFallBack() throws {
        var d = el("d", .DIAGRAM); d.lost = "{\"kind\":\"KALDIRILAN_TUR\",\"nodes\":[]}"
        XCTAssertEqual(try ContentCodec.decode(ContentCodec.encode([d]))[0].diagram?.kind, .FLOW)
        let t = try JSONDecoder().decode(TextSpec.self, from: Data("{\"content\":\"Merhaba\",\"font\":\"ESKI_YAZI\"}".utf8))
        XCTAssertEqual(t.font, .SANS); XCTAssertEqual(t.content, "Merhaba")
    }

    func testDamagedRecordIsRecovered() {
        let full = ContentCodec.encode((0..<40).map { i in el("s\(i)", .PENCIL, (0..<30).map { StrokePoint(Float($0) * 3 + Float(i), Float($0) * 2.37 + Float(i)) }) })
        for n in stride(from: 0, through: full.count, by: 7) { XCTAssertFalse(ContentCodec.decodeSafe(full.prefix(n)).pages.isEmpty) }
        var seed: UInt64 = 5
        func next(_ n: Int) -> Int { seed = seed &* 6364136223846793005 &+ 1442695040888963407; return Int((seed >> 33) % UInt64(n)) }
        for _ in 0..<400 {
            var b = [UInt8](full)
            for _ in 0..<3 { b[3 + next(b.count - 3)] = UInt8(next(256)) }
            _ = ContentCodec.decodeSafe(Data(b))
        }
        var newer = [UInt8](full); newer[2] = 99
        XCTAssertEqual(ContentCodec.decodeSafe(Data(newer)).health, .newer)
        XCTAssertFalse(DocHealth.newer.opens)
    }

    func testNonFiniteValuesAreCleaned() throws {
        var s = el("n", .PENCIL, [StrokePoint(10, 10), StrokePoint(.nan, 20), StrokePoint(30, .infinity)])
        s.sizePx = .nan; s.opacity = .nan; s.colorHex = "bozuk"
        let c = try ContentCodec.decode(ContentCodec.encode([s]))[0]
        XCTAssertTrue(c.points.allSatisfy { $0.x.isFinite && $0.y.isFinite })
        XCTAssertEqual(c.sizePx, 4); XCTAssertEqual(c.opacity, 1); XCTAssertEqual(c.colorHex, "#000000")
    }

    func testLegacyListSkipsOnlyUnreadableItem() throws {
        let good = String(decoding: try JSONEncoder().encode([el("x", .PENCIL)]), as: UTF8.self)
        XCTAssertEqual(LegacyJson.decodeStrokes(String(good.dropLast()) + ",{\"id\":\"y\"}]").map(\.id), ["x"])
    }

    func testMissingImageDrawsPlaceholder() {
        CanvasImageCache.markMissing("yok")
        var s = el("i", .IMAGE); s.assetId = "yok"
        XCTAssertGreaterThan(inked(s), 100)
    }
}
