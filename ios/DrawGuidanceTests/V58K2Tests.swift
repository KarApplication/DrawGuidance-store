import CoreGraphics
import XCTest
@testable import DrawGuidance

/// v58 K2: A1.2 canlı çizgi önizlemesinin seçim alanıyla kırpılması, A1.3 küçük resimlerde katman karışım modu,
/// A1.4 büyük resimde sıvılaştırma (küçültülmüş kaynak, hücre başına kırpılmış parça), A1.5 Metal çizicide gölge.
final class V58K2Tests: XCTestCase {
    private let leftHalf = [StrokePoint(0, 0), StrokePoint(50, 0), StrokePoint(50, 100), StrokePoint(0, 100)]

    private func pixels(_ img: CGImage) -> [UInt32] { HarmonyRenderer.argbPixels(img, img.width, img.height) }
    private func alpha(_ p: UInt32) -> UInt32 { p >> 24 }
    private func rgb(_ p: UInt32) -> (Int, Int, Int) { (Int(p >> 16 & 0xFF), Int(p >> 8 & 0xFF), Int(p & 0xFF)) }

    // MARK: A1.2

    func testLivePreviewMaskShape() {
        XCTAssertNil(LivePreviewMask.mask(nil, canvasWidth: 100, canvasHeight: 100))
        XCTAssertNil(LivePreviewMask.mask(ClipMask(points: leftHalf, source: "x"), canvasWidth: 100, canvasHeight: 100), "kırpma maskesi seçim alanı değil")
        XCTAssertNil(LivePreviewMask.mask(ClipMask(points: Array(leftHalf.prefix(2))), canvasWidth: 100, canvasHeight: 100))
        let m = LivePreviewMask.mask(ClipMask(points: leftHalf), canvasWidth: 100, canvasHeight: 100)!
        XCTAssertFalse(m.evenOdd)
        XCTAssertTrue(m.path.contains(CGPoint(x: 25, y: 50)))
        XCTAssertFalse(m.path.contains(CGPoint(x: 75, y: 50)))
        let inv = LivePreviewMask.mask(ClipMask(points: leftHalf, inverted: true), canvasWidth: 100, canvasHeight: 100)!
        XCTAssertTrue(inv.evenOdd)
        XCTAssertFalse(inv.path.contains(CGPoint(x: 25, y: 50), using: .evenOdd))
        XCTAssertTrue(inv.path.contains(CGPoint(x: 75, y: 50), using: .evenOdd))
    }

    func testLivePreviewIsPaintedOnlyInsideArea() {
        func paint(_ mask: LivePreviewMask.Mask?) -> [UInt32] {
            pixels(Bitmaps.draw(100, 100) { g in
                LivePreviewMask.draw(g, mask) { g.setFillColor(CGColor(red: 1, green: 0, blue: 0, alpha: 1)); g.fill(CGRect(x: 0, y: 0, width: 100, height: 100)) }
            })
        }
        let inside = paint(LivePreviewMask.mask(ClipMask(points: leftHalf), canvasWidth: 100, canvasHeight: 100))
        XCTAssertEqual(alpha(inside[50 * 100 + 25]), 255)
        XCTAssertEqual(alpha(inside[50 * 100 + 75]), 0, "alanın dışı boyanmaz")
        let inverted = paint(LivePreviewMask.mask(ClipMask(points: leftHalf, inverted: true), canvasWidth: 100, canvasHeight: 100))
        XCTAssertEqual(alpha(inverted[50 * 100 + 25]), 0, "ters seçimde içi boyanmaz")
        XCTAssertEqual(alpha(inverted[50 * 100 + 75]), 255)
    }

    // MARK: A1.3

    func testThumbnailUsesLayerBlendMode() {
        func line(_ id: String, _ color: String, _ layer: String?) -> Stroke {
            Stroke(id: id, points: [StrokePoint(20, 50), StrokePoint(100, 50), StrokePoint(180, 50)], colorHex: color,
                   brushType: .INK_PEN, sizePx: 30, opacity: 1, order: 0, layerId: layer)
        }
        func pixel(_ blend: LayerBlend) -> UInt32 {
            let c = CanvasUi(localId: "t", name: "T", width: 200, height: 100, backgroundColorHex: "#FFFFFF", aiEnabled: false,
                             pages: [[line("r", "#FF0000", nil), line("b", "#0000FF", "t")]], createdAt: 0, updatedAt: 0, kind: .ART,
                             layers: [Layer.Default, Layer(id: "t", name: "Üst", blend: blend)])
            let img = ImageExporter().render(c, scale: 1)
            return pixels(img)[50 * img.width + 100]
        }
        let normal = rgb(pixel(.NORMAL))
        XCTAssertGreaterThan(normal.2, 200); XCTAssertLessThan(normal.0, 60)
        let multiply = rgb(pixel(.MULTIPLY))
        XCTAssertLessThan(multiply.0, 60, "çarpmada kırmızı × mavi koyu görünür")
        XCTAssertLessThan(multiply.2, 60)
    }

    // MARK: A1.4

    func testWarpSourceIsDownsampledOnlyWhenLarger() {
        let big = Bitmaps.draw(4000, 1000) { g in g.setFillColor(CGColor(gray: 0.5, alpha: 1)); g.fill(CGRect(x: 0, y: 0, width: 4000, height: 1000)) }
        let small = WarpRenderer.source(big, maxSide: 1000, key: "t-big")
        XCTAssertEqual(small.width, 1000)
        XCTAssertEqual(small.height, 250)
        XCTAssertTrue(WarpRenderer.source(small, maxSide: 2000, key: "t-small") === small, "küçük resim olduğu gibi kullanılır")
        XCTAssertEqual(WarpRenderer.outputScale(imageW: 4000, imageH: 3000, boundsW: 400, boundsH: 300, interactive: false), 2048 / 400, accuracy: 1e-4)
        XCTAssertEqual(WarpRenderer.outputScale(imageW: 4000, imageH: 3000, boundsW: 400, boundsH: 300, interactive: true), 1024 / 400, accuracy: 1e-4)
        XCTAssertEqual(WarpRenderer.outputScale(imageW: 200, imageH: 100, boundsW: 400, boundsH: 200, interactive: false), 0.5, accuracy: 1e-4)
        let r = WarpRenderer.cellRect(0, 0, 250, 62.5, fx: 0.25, fy: 0.25, srcW: 1000, srcH: 250)
        XCTAssertEqual(r, CGRect(x: 0, y: 0, width: 65, height: 18), "kenar payı resmin dışına taşmaz")
    }

    /// Hücre başına kırpılmış parçalarla bükülen büyük resim, ağ düzken aslıyla aynı yerde aynı renkleri gösterir
    /// (yukarı/aşağı ve sağ/sol karışmaz).
    func testWarpedLargeImageKeepsQuadrants() throws {
        let src = Bitmaps.draw(3000, 2000) { g in
            g.setFillColor(CGColor(red: 1, green: 0, blue: 0, alpha: 1)); g.fill(CGRect(x: 0, y: 0, width: 1500, height: 1000))
            g.setFillColor(CGColor(red: 0, green: 1, blue: 0, alpha: 1)); g.fill(CGRect(x: 1500, y: 0, width: 1500, height: 1000))
            g.setFillColor(CGColor(red: 0, green: 0, blue: 1, alpha: 1)); g.fill(CGRect(x: 0, y: 1000, width: 1500, height: 1000))
            g.setFillColor(CGColor(red: 1, green: 1, blue: 0, alpha: 1)); g.fill(CGRect(x: 1500, y: 1000, width: 1500, height: 1000))
        }
        let n = WarpRenderer.SUB
        var verts: [CGPoint] = []
        for j in 0...n { for i in 0...n { verts.append(CGPoint(x: 300 * CGFloat(i) / CGFloat(n), y: 200 * CGFloat(j) / CGFloat(n))) } }
        for interactive in [false, true] {
            let out = try XCTUnwrap(WarpRenderer.warped(src, verts: verts, filter: 1, key: "t-quad-\(interactive)", interactive: interactive))
            XCTAssertEqual(out.rect, CGRect(x: 0, y: 0, width: 300, height: 200))
            XCTAssertLessThanOrEqual(max(out.image.width, out.image.height), interactive ? 1025 : 2049)
            let px = pixels(out.image)
            let w = out.image.width, h = out.image.height
            func at(_ fx: Double, _ fy: Double) -> (Int, Int, Int) { rgb(px[Int(Double(h) * fy) * w + Int(Double(w) * fx)]) }
            let tl = at(0.25, 0.25), tr = at(0.75, 0.25), bl = at(0.25, 0.75), br = at(0.75, 0.75)
            XCTAssertTrue(tl.0 > 200 && tl.1 < 60 && tl.2 < 60, "sol üst kırmızı \(tl)")
            XCTAssertTrue(tr.1 > 200 && tr.0 < 60, "sağ üst yeşil \(tr)")
            XCTAssertTrue(bl.2 > 200 && bl.0 < 60, "sol alt mavi \(bl)")
            XCTAssertTrue(br.0 > 200 && br.1 > 200 && br.2 < 60, "sağ alt sarı \(br)")
        }
    }

    // MARK: A1.5

    func testMetalSceneHasSoftGroundShadow() {
        var m = Model3D("m", "M", [ModelEdit.newPart(.CUBE, "c", 0)])
        m.scene.shadow = true
        let view = View3.editor(m.camera, 300, 300)
        XCTAssertNotNil(Renderer3D.shadowMask(m, view))
        let sc = MetalRenderer3.build(m, view)
        XCTAssertFalse(sc.shadow.isEmpty, "gölge üçgenleri var")
        let f = MetalRenderer3.FLOATS_PER_VERTEX
        XCTAssertEqual(sc.shadow.count % (3 * f), 0)
        var maxA: Float = 0
        var soft = false
        for i in stride(from: 0, to: sc.shadow.count, by: f) {
            XCTAssertEqual(sc.shadow[i + 2], 0.9999, "gölge en arkada")
            XCTAssertEqual(sc.shadow[i + 3], 0); XCTAssertEqual(sc.shadow[i + 4], 0); XCTAssertEqual(sc.shadow[i + 5], 0)
            let a = sc.shadow[i + 6]
            XCTAssertLessThanOrEqual(a, 0.6)
            maxA = max(maxA, a)
            if a > 0.01 && a < maxA * 0.9 { soft = true }
        }
        XCTAssertGreaterThan(maxA, 0.1)
        XCTAssertTrue(soft, "kenarlar yumuşak (ara örtücülükler)")
        XCTAssertTrue(MetalRenderer3.build(m, view, shadow: false).shadow.isEmpty)
        m.scene.shadow = false
        XCTAssertTrue(MetalRenderer3.build(m, view).shadow.isEmpty, "sahne ayarında gölge kapalı")
    }
}
