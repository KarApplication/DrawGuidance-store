import XCTest
@testable import DrawGuidance

/// v59 K14b 2B katman maskesi (Android `V59K14bMaskTest` ve `V59K14bLayerMaskTest` ile aynı beklentiler).
final class V59K14bTests: XCTestCase {
    private let base = Layer.Default
    private let top = Layer(id: "t", name: "Üst")
    private var layers: [Layer] { [base, top] }
    private var topOff: Layer { Layer(id: "t", name: "Üst", maskOff: true) }

    private func hline(_ id: String, _ x0: Float, _ x1: Float, color: String = "#FF0000", layer: String? = "t", mask: Bool = false,
                       width: Float = 20, type: BrushType = .INK_PEN) -> Stroke {
        Stroke(id: id, points: [StrokePoint(x0, 50), StrokePoint((x0 + x1) / 2, 50), StrokePoint(x1, 50)], colorHex: color,
               brushType: type, sizePx: width, opacity: 1, order: 0, layerId: layer,
               params: mask ? BrushParams(layerMask: true) : nil)
    }

    private func alphaAt(_ strokes: [Stroke], _ layers: [Layer], _ x: Int, _ y: Int = 50) -> Int {
        let img = StrokeRenderer.render(strokes, canvasWidth: 200, canvasHeight: 100, scale: 1, layers: layers)
        let px = HarmonyRenderer.argbPixels(img, 200, 100)
        return Int((px[y * 200 + x] >> 24) & 0xFF)
    }

    // MARK: Model

    func testHelpersSplitContentAndMask() {
        let strokes = [hline("a", 0, 10), hline("m", 0, 10, mask: true), hline("b", 0, 10, layer: nil)]
        XCTAssertTrue(Layers.isMask(strokes[1]))
        XCTAssertEqual(Layers.content(strokes).map(\.id), ["a", "b"])
        XCTAssertEqual(Layers.withMask(strokes, layers), ["t"])
        XCTAssertEqual(Layers.masked(strokes, layers), ["t"])
        XCTAssertEqual(Layers.masked(strokes, [base, topOff]), [], "kapalı maske uygulanmaz")
    }

    func testMaskValueAndInk() {
        XCTAssertEqual(Layers.maskValue(hline("k", 0, 1, color: "#000000")), 0, accuracy: 1e-4)
        XCTAssertEqual(Layers.maskValue(hline("w", 0, 1, color: "#FFFFFF")), 1, accuracy: 1e-4)
        XCTAssertEqual(Layers.maskValue(hline("g", 0, 1, color: "#808080")), 0.5, accuracy: 0.01)
        XCTAssertEqual(Layers.maskValue(hline("w8", 0, 1, color: "#FFFFFFFF")), 1, accuracy: 1e-4)
        XCTAssertEqual(Layers.maskValue(hline("e", 0, 1, color: "#000000", type: .ERASER)), 1, accuracy: 1e-4)
        XCTAssertEqual(Layers.maskValue(hline("x", 0, 1, color: "zz")), 0, accuracy: 1e-4)
        let ink = Layers.maskInk(hline("e", 0, 1, mask: true, type: .ERASER))
        XCTAssertFalse(Layers.isMask(ink))
        XCTAssertEqual(ink.brushType, .MARKER)
        XCTAssertNil(ink.layerId)
    }

    func testMarkMask() {
        let before = [hline("a", 0, 1)]
        var shape = hline("s", 0, 1, type: .SHAPE)
        shape.shape = ShapeSpec(kind: "rect", subpaths: [])
        let after = before + [hline("n", 0, 1, color: "#FFFFFF"), hline("e", 0, 1, type: .ERASER), shape]
        let out = Layers.markMask(before, after, "t", layers)
        XCTAssertFalse(Layers.isMask(out[0]))
        XCTAssertTrue(Layers.isMask(out[1]) && out[1].layerId == "t")
        XCTAssertTrue(Layers.isMask(out[2]), "silgi maskeyi geri açar")
        XCTAssertFalse(Layers.isMask(out[3]), "nesne maskeye girmez")
        XCTAssertEqual(Layers.markMask(before, after, nil, layers).map(\.id), after.map(\.id))
        XCTAssertFalse(Layers.markMask(before, after, "yok", layers).contains(where: Layers.isMask))
        let first = Layers.markMask([], [hline("n", 0, 1, layer: nil)], base.id, layers)
        XCTAssertTrue(Layers.isMask(first[0]) && first[0].layerId == nil)
    }

    func testDropMask() {
        let pages = [[hline("a", 0, 1), hline("m", 0, 1, mask: true), hline("m0", 0, 1, layer: nil, mask: true)], [hline("m2", 0, 1, mask: true)]]
        let out = Layers.dropMask(pages, "t", layers)
        XCTAssertEqual(out[0].map(\.id), ["a", "m0"])
        XCTAssertTrue(out[1].isEmpty)
    }

    func testCodecKeepsMaskAndMaskOff() throws {
        let pages = [[hline("a", 0, 1), hline("m", 0, 1, color: "#808080", mask: true)]]
        let doc = try ContentCodec.decodeDocument(ContentCodec.encodePages(pages, layers: [base, topOff]))
        XCTAssertTrue(doc.layers[1].maskOff)
        XCTAssertFalse(doc.layers[0].maskOff)
        let m = try XCTUnwrap(doc.pages[0].first { $0.id == "m" })
        XCTAssertTrue(Layers.isMask(m))
        XCTAssertEqual(m.layerId, "t")
        XCTAssertTrue(ContentCodec.requiresV11(doc))
    }

    func testDowngradeDropsMask() {
        let doc = ContentCodec.Document(pages: [[hline("a", 0, 1), hline("m", 0, 1, mask: true)]], layers: [base, topOff])
        let old = V11Flatten.downgrade(doc)
        XCTAssertEqual(old.pages[0].map(\.id), ["a"])
        XCTAssertFalse(old.layers[1].maskOff)
    }

    func testMergeAndExport() {
        let pages = [[hline("a", 0, 1, layer: nil), hline("b", 0, 1), hline("m", 0, 1, mask: true)]]
        XCTAssertTrue(LayerOps.needsRaster(layers, [base.id, "t"], pages))
        XCTAssertFalse(LayerOps.needsRaster([base, topOff], [base.id, "t"], pages))
        XCTAssertEqual(LayerOps.mergeVector([base, topOff], pages, [base.id, "t"]).1[0].map(\.id), ["a", "b"])
        let strokes = [hline("a", 10, 90), hline("m", 10, 90, mask: true)]
        let dxf = DxfWriter.write(ExportDoc(width: 100, height: 50, paperHex: "#FFFFFF", layers: layers, strokes: strokes))
        let dxfPlain = DxfWriter.write(ExportDoc(width: 100, height: 50, paperHex: "#FFFFFF", layers: layers, strokes: [strokes[0]]))
        XCTAssertEqual(dxf.text.count, dxfPlain.text.count, "DXF maske çizgisini yazmaz")
        var run: [Stroke]? = nil
        _ = SvgWriter.write(ExportDoc(width: 100, height: 50, paperHex: "#FFFFFF", layers: layers, strokes: strokes)) { r in run = r; return Data([1]) }
        XCTAssertEqual(run?.map(\.id), ["a", "m"], "maskeli katman maskesiyle tek resim")
        run = nil
        _ = SvgWriter.write(ExportDoc(width: 100, height: 50, paperHex: "#FFFFFF", layers: [base, topOff], strokes: strokes)) { r in run = r; return Data([1]) }
        XCTAssertNil(run, "kapalı maske atılır, çizgi vektör kalır")
    }

    // MARK: Çizim

    func testBlackMaskHidesOnlyWherePainted() {
        let strokes = [hline("a", 10, 190), hline("m", 120, 190, color: "#000000", mask: true, width: 40)]
        XCTAssertGreaterThan(alphaAt(strokes, layers, 50), 200)
        XCTAssertEqual(alphaAt(strokes, layers, 160), 0, "siyah maske gizler")
        XCTAssertGreaterThan(alphaAt(strokes, [base, topOff], 160), 200, "kapalı maske etkisiz")
    }

    func testGreyHalfAndWhiteOrEraserReveal() {
        let ink = hline("a", 10, 190)
        let g = alphaAt([ink, hline("m", 10, 190, color: "#808080", mask: true, width: 40)], layers, 100)
        XCTAssertTrue((90...170).contains(g), "gri yarı saydam: \(g)")
        let restored = [ink, hline("k", 10, 190, color: "#000000", mask: true, width: 40),
                        hline("w", 10, 60, color: "#FFFFFF", mask: true, width: 40),
                        hline("e", 140, 190, color: "#000000", mask: true, width: 40, type: .ERASER)]
        XCTAssertGreaterThan(alphaAt(restored, layers, 35), 200, "beyaz geri açar")
        XCTAssertGreaterThan(alphaAt(restored, layers, 165), 200, "silgi geri açar")
        XCTAssertEqual(alphaAt(restored, layers, 100), 0, "arada gizli kalır")
    }

    func testMaskOnlyAffectsItsLayerAndIsNeverInk() {
        let strokes = [hline("b", 10, 190, layer: nil), hline("m", 10, 190, color: "#000000", mask: true, width: 40)]
        XCTAssertGreaterThan(alphaAt(strokes, layers, 100), 200)
        let onlyMask = [hline("m", 10, 190, color: "#000000", layer: nil, mask: true)]
        XCTAssertEqual(alphaAt(onlyMask, [], 100), 0)
        XCTAssertEqual(alphaAt(onlyMask, [base], 100), 0)
    }

    func testClippedLayerFollowsMaskedBase() {
        let clip = Layer(id: "c", name: "Gölge", clipToBelow: true)
        let strokes = [hline("a", 10, 190), hline("m", 120, 190, color: "#000000", mask: true, width: 40), hline("c1", 10, 190, color: "#0000FF", layer: "c")]
        XCTAssertGreaterThan(alphaAt(strokes, [base, top, clip], 50), 200)
        XCTAssertEqual(alphaAt(strokes, [base, top, clip], 160), 0)
    }

    func testAppendRule() {
        let all = [hline("a", 0, 10), hline("m", 0, 10, mask: true)]
        XCTAssertFalse(LayerCompositor.appendSafe([hline("m2", 0, 10, mask: true)], layers, all: all))
        XCTAssertFalse(LayerCompositor.appendSafe([hline("n", 0, 10)], layers, all: all), "maskeli katmana ekleme")
        XCTAssertTrue(LayerCompositor.appendSafe([hline("n", 0, 10, layer: nil)], layers, all: all))
        XCTAssertTrue(LayerCompositor.needed(layers, all))
        XCTAssertFalse(LayerCompositor.needed(layers, [all[0]]))
    }
}
