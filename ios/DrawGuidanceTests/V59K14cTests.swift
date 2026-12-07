import XCTest
@testable import DrawGuidance

/// v59 K14c zaman atlamalı kayıt (Android `V59K14cTimeLapseTest` ve `V59K14cTimeLapseExportTest` ile aynı beklentiler).
final class V59K14cTests: XCTestCase {
    private func line(_ id: String, _ n: Int, _ type: BrushType = .INK_PEN) -> Stroke {
        Stroke(id: id, points: (0..<n).map { StrokePoint(Float($0), 0) }, colorHex: "#000000", brushType: type, sizePx: 4, opacity: 1, order: 0)
    }

    func testSize() {
        XCTAssertTrue(TimeLapse.size(1920, 1080, TimeLapse.Options(maxSide: 1080)) == (1080, 608))
        XCTAssertTrue(TimeLapse.size(1920, 1081, TimeLapse.Options(maxSide: 720)) == (720, 404))
        XCTAssertTrue(TimeLapse.size(400, 300, TimeLapse.Options()) == (400, 300))
        XCTAssertTrue(TimeLapse.size(401, 301, TimeLapse.Options()) == (400, 300))
        XCTAssertTrue(TimeLapse.size(1920, 1080, TimeLapse.Options(format: .GIF)) == (480, 270))
        XCTAssertTrue(TimeLapse.size(0, 0, TimeLapse.Options()) == (2, 2))
    }

    func testFrameCount() {
        let o = TimeLapse.Options(seconds: 10)
        XCTAssertEqual(TimeLapse.buildFrames(o), 300)
        XCTAssertEqual(TimeLapse.holdFrames(o), 60)
        XCTAssertEqual(TimeLapse.frameCount(o), 360)
        let g = TimeLapse.Options(seconds: 5, format: .GIF)
        XCTAssertEqual(g.fps, 12)
        XCTAssertEqual(TimeLapse.frameCount(g), 84)
    }

    func testGrowth() {
        let strokes = [line("a", 100), line("s", 2, .SHAPE), line("b", 100)]
        XCTAssertTrue(TimeLapse.at(strokes, 0).isEmpty)
        XCTAssertEqual(TimeLapse.at(strokes, 1).map(\.id), ["a", "s", "b"])
        let part = TimeLapse.at(strokes, 0.6)
        XCTAssertEqual(part.map(\.id), ["a", "s", "b"])
        XCTAssertEqual(part[0].points.count, 100)
        XCTAssertEqual(part[2].points.count, 15)
        let early = TimeLapse.at(strokes, 0.25)
        XCTAssertEqual(early.map(\.id), ["a"])
        XCTAssertEqual(early[0].points.count, 53)
        XCTAssertEqual(TimeLapse.at(strokes, 105.0 / 212.0).map(\.id), ["a"], "yarım şekil yok")
        var last = 0
        for i in 0...50 {
            let n = TimeLapse.at(strokes, Float(i) / 50).reduce(0) { $0 + $1.points.count }
            XCTAssertGreaterThanOrEqual(n, last); last = n
        }
    }

    func testWeightsAndLastFrame() {
        XCTAssertEqual(TimeLapse.weight(line("long", 5000)), 240)
        XCTAssertEqual(TimeLapse.weight(line("img", 4, .IMAGE)), 12)
        XCTAssertEqual(TimeLapse.weight(line("dot", 2)), 12)
        let strokes = [line("a", 30), line("b", 30)]
        let o = TimeLapse.Options(seconds: 1)
        XCTAssertEqual(TimeLapse.frame(strokes, TimeLapse.buildFrames(o) - 1, o).map(\.points.count), [30, 30])
        XCTAssertEqual(TimeLapse.frame(strokes, TimeLapse.frameCount(o) - 1, o).map(\.points.count), [30, 30])
        XCTAssertLessThan(TimeLapse.frame(strokes, 0, o).reduce(0) { $0 + $1.points.count }, 60)
    }

    func testFramesAndGif() {
        let red = Stroke(id: "a", points: (0..<40).map { StrokePoint(10 + Float($0) * 4.5, 50) }, colorHex: "#FF0000",
                         brushType: .INK_PEN, sizePx: 20, opacity: 1, order: 0)
        var canvas = CanvasUi(localId: "c", name: "Zaman", width: 200, height: 100, backgroundColorHex: "#FFFFFF", aiEnabled: false,
                              pages: [[red]], createdAt: 0, updatedAt: 0)
        canvas.currentPage = 0
        let exporter = ImageExporter()
        let o = TimeLapse.Options(seconds: 1, format: .GIF, holdSeconds: 0.5)
        func isRed(_ p: UInt32) -> Bool { (p >> 16 & 0xFF) > 200 && (p >> 8 & 0xFF) < 80 }
        let mid = TimeLapseExport.frame(exporter, canvas, 0, TimeLapse.frame([red], TimeLapse.buildFrames(o) / 2, o), 200, 100)
        XCTAssertTrue(isRed(mid[50 * 200 + 20]))
        XCTAssertFalse(isRed(mid[50 * 200 + 180]))
        var progress: Float = 0
        let url = TimeLapseExport.encode(exporter, canvas, o, "deneme", progress: { progress = $0 })
        XCTAssertNotNil(url)
        let data = try? Data(contentsOf: url!)
        XCTAssertEqual(data.map { String(decoding: $0.prefix(6), as: UTF8.self) }, "GIF89a")
        XCTAssertEqual(progress, 1)
        XCTAssertNil(TimeLapseExport.encode(exporter, canvas, o, "iptal", cancelled: { true }))
    }
}
