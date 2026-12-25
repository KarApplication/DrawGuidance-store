import XCTest
@testable import DrawGuidance

/// v59 son teslim (Android `V59TipGlyphTest`, `V59VideoBenchTest`, `V59FinalUiTest` ile aynı beklentiler).
final class V59FinalTests: XCTestCase {

    func testEveryPresetInExactlyOneCategory() {
        let all = Set(BrushStyle3.PRESETS.map { $0.preset })
        let cats = BrushCategories3.ALL.flatMap { $0.presets }
        XCTAssertEqual(all, Set(cats))
        XCTAssertEqual(cats.count, Set(cats).count)
        XCTAssertEqual(BrushCategories3.of(BrushStyle3.GRAPHITE).id, "pencil")
        XCTAssertEqual(BrushCategories3.of(BrushStyle3.STARS).id, "effect")
    }

    func testRngMatchesKotlin() {
        var r = TipGlyphs.Rng(17)
        XCTAssertEqual(r.next(), 0.7356993, accuracy: 1e-6)
        XCTAssertEqual(r.next(), 0.5051374, accuracy: 1e-6)
        XCTAssertEqual(r.next(), 0.3700466, accuracy: 1e-6)
    }

    func testEveryKindDrawsInsideUnitSquare() {
        for k in TipKind.allCases {
            let prims = TipGlyphs.primitives(TipGlyph(kind: k, hardness: 0.5, grain: 0.5, wetEdge: true))
            XCTAssertTrue(prims.contains { if case .hole = $0 { return false }; return true }, "\(k)")
            for p in prims {
                let pts: [Float]
                switch p {
                case let .ellipse(cx, cy, _, _, _, _, _, _): pts = [cx, cy]
                case let .polygon(points, _, _): pts = points
                case let .line(x0, y0, x1, y1, _, _): pts = [x0, y0, x1, y1]
                case let .ring(cx, cy, _, _, _): pts = [cx, cy]
                case let .hole(cx, cy, _): pts = [cx, cy]
                }
                XCTAssertTrue(pts.allSatisfy { $0 >= -0.05 && $0 <= 1.05 }, "\(k)")
            }
        }
    }

    func testPresetGlyphsDistinguishTips() {
        func g(_ id: String) -> TipGlyph { TipGlyphs.forStyle3(BrushStyle3.preset(id)) }
        XCTAssertEqual(g(BrushStyle3.CALLIGRAPHY).kind, .NIB)
        XCTAssertEqual(g(BrushStyle3.SPRAY).kind, .SPRAY)
        XCTAssertEqual(g(BrushStyle3.LEAVES).kind, .LEAF)
        XCTAssertEqual(g(BrushStyle3.STARS).kind, .STAR)
        XCTAssertEqual(g(BrushStyle3.GOUACHE).kind, .BRISTLE)
        XCTAssertEqual(g(BrushStyle3.WIDE).kind, .FLAT)
        XCTAssertTrue(g(BrushStyle3.CHROME).metallic)
        XCTAssertTrue(g(BrushStyle3.WATERCOLOR).wetEdge)
        XCTAssertGreaterThan(g(BrushStyle3.CHARCOAL).grain, 0.5)
        // 2B fırçalar: her biri bir uç simgesi
        for t in BrushType.allCases { XCTAssertFalse(TipGlyphs.primitives(BrushTipGlyphs.of(t)).isEmpty, t.rawValue) }
        XCTAssertNotEqual(BrushTipGlyphs.of(.CALLIGRAPHY).kind, BrushTipGlyphs.of(.SOFT_ROUND).kind)
    }

    func testSampleModelsEmbeddedAndPlacedOnGround() throws {
        let cats = SampleModels3.categories()
        XCTAssertEqual(cats.map { $0.0 }, Catalog3D.categories)
        XCTAssertTrue(cats.allSatisfy { !$0.1.isEmpty })
        var n = 0
        let chair = try XCTUnwrap(Catalog3D.byId("draw.chair"))
        let placed = SampleModels3.place(chair.build().parts, at: V3(2, 5, -1), newId: { n += 1; return "p\(n)" }, layer: "L2")
        XCTAssertFalse(placed.isEmpty)
        var box: Box3? = nil
        for p in placed { let b = ModelEdit.worldBounds(p); box = box.map { $0.union(b) } ?? b }
        XCTAssertEqual(box!.min.y, 0, accuracy: 1e-3)
        XCTAssertEqual(box!.center.x, 2, accuracy: 1e-3)
        XCTAssertEqual(box!.center.z, -1, accuracy: 1e-3)
        XCTAssertTrue(placed.allSatisfy { $0.layer == "L2" && $0.group == nil })
    }

    /// Dönen video: paralel çizilen kareler tek iş parçacığıyla aynı ve sıralı; iş parçacığı sayısı cihaza göre.
    func testParallelFramesMatchSequential() throws {
        let m = try XCTUnwrap(Sketch3Example.model())
        let w = 320, h = 180, n = 6
        let v0 = View3.fit(m, m.camera, w, h, 0.08)
        let cams = OrbitTrack.path(m.camera, n, degrees: 360, motion: VideoSpec.SPIN, ease: false, zoom: 0)
        let opts = RenderOptions(supersample: 1, background: 0xFFFF_FFFF)
        func frame(_ i: Int) -> [UInt32] { Renderer3D.render(m, View3(cams[i], w, h, v0.scale, v0.centerX, v0.centerY), opts).color }
        let seq = (0..<n).map(frame)
        let pre = VideoFrames.Prefetcher(count: n, workers: 4) { frame($0) }
        for i in 0..<n { XCTAssertEqual(pre.get(i), seq[i], "kare \(i)") }
        XCTAssertEqual(VideoFrames.workersFor(1920, 1080, cores: 8, freeBytes: 120 << 20), 1)
        XCTAssertEqual(VideoFrames.workersFor(1920, 1080, cores: 4, freeBytes: 4 << 30), 3)
        XCTAssertEqual(VideoFrames.workersFor(1280, 720, cores: 16, freeBytes: 16 << 30), VideoFrames.MAX_WORKERS)
    }

    /// Yarı çözünürlüklü gölge görünüşte aynı: ortalama fark çok küçük.
    func testFastShadowLooksTheSame() throws {
        let m = try XCTUnwrap(Sketch3Example.model())
        let w = 480, h = 270
        let v = View3.fit(m, m.camera, w, h, 0.08)
        var fast = RenderOptions(supersample: 1, shadow: true, background: 0xFFFF_FFFF)
        let full = Renderer3D.render(m, v, RenderOptions(supersample: 1, shadow: true, background: 0xFFFF_FFFF)).color
        fast.fastShadow = true
        let half = Renderer3D.render(m, v, fast).color
        var diff = 0.0
        for i in 0..<full.count {
            let a = full[i], b = half[i]
            for shift: UInt32 in [16, 8, 0] {
                let x = Int(a >> shift & 0xFF), y = Int(b >> shift & 0xFF)
                diff += Double(abs(x - y))
            }
        }
        XCTAssertLessThan(diff / Double(full.count * 3), 2.0)
    }

    /// Bırakılan ağın adresi yeni ağa verilince önbellek eski ağın doku koordinatlarını döndürmemeli (çizimde çöküyordu).
    func testUvCacheFollowsTheMeshNotItsAddress() {
        for i in 0..<400 {
            autoreleasepool {
                // Yüzleri 3 ve 4 köşeli ağlar sırayla yaratılıp hemen bırakılır: adresler yeniden kullanılır
                let quad = i % 2 == 0
                let pos: [Float] = quad ? [0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0] : [0, 0, 0, 1, 0, 0, 0, 1, 0]
                let part = Part("p", "p", Mesh(pos, [quad ? [0, 1, 2, 3] : [0, 1, 2]]), nil)
                XCTAssertEqual(UvMapper.cached(part).map(\.count), [quad ? 8 : 6], "ağ \(i)")
            }
        }
    }
}
