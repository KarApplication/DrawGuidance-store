import XCTest
@testable import DrawGuidance

/// v64 K13 (F7) sayfa canlandırması ve küçük dosyalı GIF (Android `V64K13PageAnimTest`).
final class V64K13PageAnimTests: XCTestCase {
    private func item(_ id: String) throws -> PageAnim.Item { try XCTUnwrap(PageAnim.item(id, XCTUnwrap(ParamShapes.model(id)), [:])) }

    func testDurationsAndSettings() throws {
        let pend = try item("sci.phys.pendulum"), ph = try item("sci.chem.ph_scale")
        var cube = try item("sci.geo.cube_net")
        XCTAssertNil(pend.sweep); XCTAssertEqual(ph.sweep, "ph"); XCTAssertEqual(PageAnim.period(cube), 8)
        XCTAssertEqual([0.0, 1, 2, 3].map { PageAnim.raw(ph, $0)["ph"] }, ["0", "7", "14", "7"])
        cube.delay = 2
        XCTAssertEqual(PageAnim.seconds([pend, cube], 0), 10, accuracy: 1e-9)
        cube.delay = 3; cube.loop = false; cube.trace = true
        XCTAssertEqual(PageAnim.raw(cube, 2)[ParamValues.TIME], "0"); XCTAssertEqual(PageAnim.raw(cube, 30)[ParamValues.TIME], "8"); XCTAssertEqual(PageAnim.raw(cube, 1)[ParamValues.TRACE], "1")
        XCTAssertTrue(PageAnim.size(1200, 900, 720) == (720, 540)); XCTAssertTrue(PageAnim.size(100, 50, 720) == (200, 100))
    }

    func testTargetSize() {
        XCTAssertTrue(PageAnim.fit(500_000, 1, 720, 24, PageAnim.GIF_SIDES) == (720, 24)); XCTAssertTrue(PageAnim.fit(900_000_000, 1, 720, 24, PageAnim.GIF_SIDES) == (240, 10))
        let r = PageAnim.fit(3_000_000, 1, 720, 24, PageAnim.GIF_SIDES)
        XCTAssertTrue(r.0 < 720 && r.1 <= 15)
        XCTAssertLessThanOrEqual(PageAnim.bitrate(1920, 1080, 24, .HIGH, motion: 1, seconds: 10, targetMb: 1), 720_000)
    }

    func testSameFramesMerge() {
        let a = [UInt32](repeating: 0xFFFFFFFF, count: 100)
        var b = a; b[55] = 0xFFFF0000
        let g = SmartGif(10, 10, fps: 10); g.sample(a); g.sample(b)
        for f in [a, a, a, b, b, a] { g.add(f) }
        XCTAssertEqual(g.added, 6); XCTAssertEqual(g.written, 3); XCTAssertEqual(g.finish().last, 0x3B)
    }

    /// Android'in yazdığı dosyayla bayt bayt aynı.
    func testParity() throws {
        guard let want = try? Data(contentsOf: URL(fileURLWithPath: "/tmp/pv/parity.gif")) else { return }
        let w = 64, h = 48, g = SmartGif(w, h, fps: 15, colors: 63)
        let fs: [[UInt32]] = (0..<6).map { k in (0..<(w * h)).map { i in
            let x = i % w, y = i / w, dx = x - 10 - 6 * k, dy = y - 24
            let c = dx * dx + dy * dy < 80 ? (x * 4) << 16 | (y * 5) << 8 | (k * 30) : 0xFFFFFF - ((x / 8) << 3)
            return 0xFF000000 | UInt32(c)
        } }
        fs.forEach { g.sample($0) }; fs.forEach { g.add($0) }
        XCTAssertEqual(g.finish(), want)
    }
}
