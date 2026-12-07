import XCTest
@testable import DrawGuidance

/// v59 K14a filtreler ve gradyan harita (Android `V59K14aFiltersTest` ile aynı beklentiler).
final class V59K14aTests: XCTestCase {
    private let w = 40, h = 30
    private func line(_ col: Int? = nil) -> [UInt32] {
        let c = col ?? w / 2
        return (0..<(w * h)).map { $0 % w == c ? 0xFFFF_FFFF : 0xFF00_0000 }
    }
    private func r(_ c: UInt32) -> UInt32 { c >> 16 & 0xFF }
    private func b(_ c: UInt32) -> UInt32 { c & 0xFF }

    func testIdentity() {
        let src = line()
        XCTAssertEqual(ImageFilters.apply(src, w, h, FilterSpec()), src)
        XCTAssertEqual(ImageFilters.apply(src, w, h, FilterSpec(kind: .BLOOM, amount: 0)), src)
    }

    func testMotionBlurAlongAngle() {
        let src = line()
        let hz = ImageFilters.motionBlur(src, w, h, 3, 0)
        XCTAssertGreaterThan(r(hz[10 * w + w / 2 + 2]), 0)
        XCTAssertEqual(ImageFilters.motionBlur(src, w, h, 3, 90), src)
    }

    func testBloomKeepsAlpha() {
        let src: [UInt32] = (0..<(w * h)).map { i in (18...21).contains(i % w) && (13...16).contains(i / w) ? 0xFFFF_FFFF : 0x8020_2020 }
        let out = ImageFilters.bloom(src, w, h, 1)
        let near = 15 * w + 24
        XCTAssertGreaterThan(r(out[near]), r(src[near]))
        XCTAssertEqual(out[near] >> 24, src[near] >> 24)
        XCTAssertEqual(out[0], src[0])
    }

    func testLcgMatchesAndroid() {
        var l = ImageFilters.Lcg(1)
        XCTAssertEqual(l.next(), 1_103_527_590)
        XCTAssertEqual(l.next(), 377_401_575)
    }

    func testGlitchDeterministic() {
        let src: [UInt32] = (0..<(w * h)).map { i in 0xFF00_0000 | UInt32((i % w) * 6) << 16 | UInt32((i / w) * 8) << 8 | 0x40 }
        XCTAssertEqual(ImageFilters.glitch(src, w, h, 0.8, 7), ImageFilters.glitch(src, w, h, 0.8, 7))
        XCTAssertNotEqual(ImageFilters.glitch(src, w, h, 0.8, 7), ImageFilters.glitch(src, w, h, 0.8, 8))
    }

    func testChromaticSplits() {
        let out = ImageFilters.chromatic(line(w - 5), w, h, 1, 0, 0.5)
        XCTAssertTrue((0..<w).contains { r(out[15 * w + $0]) != b(out[15 * w + $0]) })
    }

    func testGradientMap() {
        let fire = ImageFilters.preset("fire")!
        let out = ImageFilters.gradientMap([0x0000_0000, 0xFFFF_FFFF, 0x8080_8080], fire)
        XCTAssertEqual(out[0] >> 24, 0)
        XCTAssertEqual(out[1], 0xFFFF_FF8D)
        XCTAssertEqual(out[2] >> 24, 0x80)
        XCTAssertEqual(b(ImageFilters.gradientMap([0xFFFF_FFFF], fire.withStrength(0.5))[0]), 0xC6)
        XCTAssertEqual(ImageFilters.PRESETS.count, 8)
    }

    func testPhotoEditUsesSameOrder() {
        let src = line()
        let filter = FilterSpec(kind: .MOTION_BLUR, amount: 0.6, angle: 0)
        let gm = ImageFilters.preset("ocean")
        var adj = ImageAdjust(); adj.contrast = 0.2
        let all = ImageFilters.applyAll(src, w, h, look: .NONE, adjust: adj, filter: filter, gradient: gm)
        var e = PhotoEdit(); e.adjust = adj; e.filter = filter; e.gradient = gm
        XCTAssertEqual(PhotoOps.render(src, w, h, e).0, all)
    }

    func testPremiumRules() {
        XCTAssertFalse(PhotoPremium.advancedPhotoFilter(.BLOOM))
        XCTAssertTrue(PhotoPremium.advancedPhotoFilter(.GLITCH))
        XCTAssertFalse(PhotoPremium.advancedGradient("sunset"))
        XCTAssertTrue(PhotoPremium.advancedGradient("neon"))
        XCTAssertNotEqual(L("v59_gm_title"), "v59_gm_title")
    }
}
