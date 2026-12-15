import XCTest
@testable import DrawGuidance

/// v59 K14d animasyon yardımcısı (Android `V59K14dAnimationTest` ile aynı beklentiler).
final class V59K14dTests: XCTestCase {
    private func layers(_ n: Int) -> [Layer] { (0..<n).map { Layer(id: "L\($0)", name: "Kare \($0 + 1)") } }

    func testFrames() {
        let s = AnimationAssist.Settings()
        XCTAssertEqual(AnimationAssist.frameIndices(4, s), [0, 1, 2, 3])
        var bg = s; bg.background = true
        XCTAssertEqual(AnimationAssist.frameIndices(4, bg), [1, 2, 3])
        var both = bg; both.foreground = true
        XCTAssertEqual(AnimationAssist.frameIndices(4, both), [1, 2])
        XCTAssertEqual(AnimationAssist.frameIndices(1, bg), [0])
        XCTAssertEqual(AnimationAssist.frameIndices(2, both), [1])
        XCTAssertEqual(AnimationAssist.frameIndices(0, s), [])
    }

    func testOnionSkin() {
        let ls = layers(6)
        var s = AnimationAssist.Settings(); s.onionFrames = 2; s.onionOpacity = 0.4
        let d = AnimationAssist.displayLayers(ls, 3, s)
        XCTAssertEqual(d[3].opacity, 1, accuracy: 1e-6)
        XCTAssertEqual(d[2].opacity, 0.4, accuracy: 1e-6)
        XCTAssertEqual(d[4].opacity, 0.4, accuracy: 1e-6)
        XCTAssertEqual(d[1].opacity, 0.2, accuracy: 1e-6)
        XCTAssertEqual(d[5].opacity, 0.2, accuracy: 1e-6)
        XCTAssertFalse(d[0].visible)
        XCTAssertEqual(AnimationAssist.displayLayers(ls, 3, s, onion: false).map(\.visible), [false, false, false, true, false, false])
        var bg = s; bg.background = true
        let b = AnimationAssist.displayLayers(ls, 0, bg, onion: false)
        XCTAssertTrue(b[0].visible && b[1].visible && !b[2].visible)
        var custom = ls; custom[2].opacity = 0.5
        XCTAssertEqual(AnimationAssist.displayLayers(custom, 3, s)[2].opacity, 0.2, accuracy: 1e-6)
    }

    func testPlayback() {
        XCTAssertEqual(AnimationAssist.sequence(4, .LOOP), [0, 1, 2, 3])
        XCTAssertEqual(AnimationAssist.sequence(4, .PING_PONG), [0, 1, 2, 3, 2, 1])
        XCTAssertEqual(AnimationAssist.sequence(2, .PING_PONG), [0, 1])
        XCTAssertEqual((0..<6).map { AnimationAssist.playFrame($0, 4, .LOOP) }, [0, 1, 2, 3, 0, 1])
        XCTAssertEqual((0..<6).map { AnimationAssist.playFrame($0, 3, .PING_PONG) }, [0, 1, 2, 1, 0, 1])
        XCTAssertEqual((0..<5).map { AnimationAssist.playFrame($0, 3, .ONE_SHOT) }, [0, 1, 2, 2, 2])
        XCTAssertTrue(AnimationAssist.finished(2, 3, .ONE_SHOT))
        XCTAssertFalse(AnimationAssist.finished(2, 3, .LOOP))
    }

    func testActiveFrameTimingNames() {
        let ls = layers(5)
        var s = AnimationAssist.Settings(); s.background = true
        XCTAssertEqual(AnimationAssist.frameOf(ls, "L3", s), 2)
        XCTAssertEqual(AnimationAssist.frameOf(ls, "L0", s), 0)
        XCTAssertEqual(AnimationAssist.frameOf(ls, "yok", s), 0)
        XCTAssertEqual(AnimationAssist.videoRepeat(8), 3)
        XCTAssertEqual(AnimationAssist.videoFps(8), 24)
        XCTAssertEqual(AnimationAssist.videoRepeat(30), 1)
        XCTAssertEqual(AnimationAssist.gifDelayCs(8), 13)
        XCTAssertEqual(AnimationAssist.gifDelayCs(30), 3)
        XCTAssertEqual(AnimationAssist.gifDelayCs(1), 100)
        XCTAssertEqual(AnimationAssist.nextFrameName("Kare", ls), "Kare 6")
        XCTAssertEqual(AnimationAssist.nextFrameName("Kare", ls + [Layer(id: "x", name: "Kare 7")]), "Kare 8")
        var n = AnimationAssist.Settings(); n.fps = 99; n.onionFrames = 9; n.onionOpacity = 0
        n = n.normalized()
        XCTAssertEqual(n.fps, 30); XCTAssertEqual(n.onionFrames, 5); XCTAssertEqual(n.onionOpacity, 0.05, accuracy: 1e-6)
        XCTAssertTrue(V56Flags.enabled(.ANIMATION, .SIMPLE_ART))
        XCTAssertFalse(V56Flags.enabled(.ANIMATION, .ART)) // v64 K1 yalnız sanatsal çizimde
        XCTAssertFalse(V56Flags.enabled(.ANIMATION, .KIDS))
    }
}
