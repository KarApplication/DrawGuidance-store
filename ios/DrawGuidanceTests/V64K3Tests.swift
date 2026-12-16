import XCTest
@testable import DrawGuidance

/// v64 K3 (Android `V64K3RulesTest` ile aynı beklentiler): CorelDRAW tarzı vektör efektleri.
final class V64K3Tests: XCTestCase {
    private var n = 0
    private func newId() -> String { n += 1; return "n\(n)" }

    private func rect(_ id: String, _ l: Float, _ t: Float, _ r: Float, _ b: Float, fill: String = "#FF0000", order: Int = 0) -> Stroke {
        Stroke(id: id, points: [StrokePoint(l, t), StrokePoint(r, t), StrokePoint(r, b), StrokePoint(l, b)], colorHex: fill, brushType: .SHAPE, sizePx: 4,
               opacity: 1, order: order, shape: ShapeSpec(kind: "RECTANGLE", subpaths: [SubPath(count: 4, closed: true)],
                                                         style: ShapeStyle(strokeColorHex: "#000000", strokeWidth: 2, fillColorHex: fill)))
    }

    private func area(_ s: Stroke) -> Double { abs(V56PathOps.rings(s).reduce(0) { $0 + V56Bool.area($1) }) }

    func testBlend() {
        let a = rect("a", 0, 0, 100, 100, fill: "#FF0000"), b = rect("b", 300, 0, 340, 40, fill: "#0000FF", order: 1)
        let out = V64CorelFx.apply([a, b], ["a", "b"], .BLEND, V64CorelFx.Params(steps: 3), newId: newId)!
        XCTAssertEqual(out.count, 5)
        XCTAssertEqual(out[2].shape?.style.fillColorHex, "#800080")
        XCTAssertTrue(area(out[2]) < area(a) && area(out[2]) > area(b))
        XCTAssertEqual(out.map(\.order), Array(0..<5))
    }

    func testContourAndShadows() {
        let a = rect("a", 0, 0, 100, 100)
        let c = V64CorelFx.apply([a], ["a"], .CONTOUR, V64CorelFx.Params(steps: 3, distance: 10), newId: newId)!
        XCTAssertEqual(c.count, 4); XCTAssertEqual(c.last?.id, "a")
        XCTAssertTrue(area(c[0]) > area(c[1]))
        let s = V64CorelFx.apply([a], ["a"], .DROP_SHADOW, V64CorelFx.Params(dx: 10, dy: 10), newId: newId)!
        XCTAssertEqual(s.count, 2)
        XCTAssertEqual(V56Vector.pointBounds([s[0]])![2], 110, accuracy: 0.5)
        let inner = V64CorelFx.apply([a], ["a"], .INNER_SHADOW, V64CorelFx.Params(dx: 10, dy: 10), newId: newId)!
        XCTAssertEqual(area(inner[1]), 1900, accuracy: 2)
        let block = V64CorelFx.apply([a], ["a"], .BLOCK_SHADOW, V64CorelFx.Params(dx: 30, dy: 30), newId: newId)!
        XCTAssertEqual(V56Vector.pointBounds([block[0]])![2], 130, accuracy: 0.5)
        XCTAssertGreaterThanOrEqual(V64CorelFx.apply([a], ["a"], .EXTRUDE, V64CorelFx.Params(dx: 20, dy: 20), newId: newId)!.count, 3)
        XCTAssertGreaterThanOrEqual(V64CorelFx.apply([a], ["a"], .BEVEL, V64CorelFx.Params(distance: 8), newId: newId)!.count, 2)
    }

    func testLiveDistortions() {
        let a = rect("a", 0, 0, 100, 100)
        for (k, e) in [(V64CorelFx.Kind.PUSH_PULL, EffectKind.PUSH_PULL), (.TWISTER, .TWISTER), (.ZIPPER, .ZIGZAG)] {
            let out = V64CorelFx.apply([a], ["a"], k, V64CorelFx.Params(amount: 0.5), newId: newId)!
            XCTAssertEqual(out[0].style2?.effects.first?.kind, e)
            XCTAssertEqual(V56PathOps.withEffects(out[0], []).points, a.points)
        }
    }

    func testLensAndTransparency() {
        let bg = rect("bg", 0, 0, 200, 200, fill: "#00FF00"), lens = rect("l", 50, 50, 150, 150, fill: "#FFFFFF", order: 1)
        let tint = V64CorelFx.apply([bg, lens], ["l"], .LENS, V64CorelFx.Params(colorHex: "#FF0000", lens: .TINT), newId: newId)!
        XCTAssertEqual(tint[1].style2?.blend, .MULTIPLY)
        let mag = V64CorelFx.apply([bg, lens], ["l"], .LENS, V64CorelFx.Params(lens: .MAGNIFY, magnify: 2), newId: newId)!
        XCTAssertEqual(mag.count, 3)
        XCTAssertNotNil(mag[2].mask)
        let uni = V64CorelFx.apply([bg], ["bg"], .TRANSPARENCY, V64CorelFx.Params(opacity: 0.4, fade: .UNIFORM), newId: newId)!
        XCTAssertEqual(uni[0].opacity, 0.6, accuracy: 0.001)
        let lin = V64CorelFx.apply([bg], ["bg"], .TRANSPARENCY, V64CorelFx.Params(opacity: 1, fade: .LINEAR), newId: newId)!
        XCTAssertEqual(lin[0].style2?.opacityMask?.first?.shape?.style.fillGradient?.colors, ["#FFFFFF", "#000000"])
        XCTAssertEqual(V64CorelFx.mix("#000000", "#FFFFFF", 0.5), "#808080")
    }
}
