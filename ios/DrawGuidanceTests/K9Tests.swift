import XCTest
@testable import DrawGuidance

/// v56 K9 (Android `V56Sketch3DK6Test`): 3B Çizim kurulumu ve kısa video. (v59 C7: eski örnekler kaldırıldı.)
@MainActor
final class K9Tests: XCTestCase {

    func testSetupPendingTakenOnce() {
        Sketch3Setup.pending = Sketch3Setup(background: Sketch3Setup.BACKGROUNDS[1], plane: .TOP, style: RenderStyle.TOON)
        XCTAssertEqual(Sketch3Setup.take()?.plane, .TOP)
        XCTAssertNil(Sketch3Setup.take())
        XCTAssertEqual(Sketch3Setup.BACKGROUNDS.first, Sketch3Setup.PAPER)
    }

    func testVideoLengthCappedAndPartialOrbit() {
        XCTAssertEqual(OrbitTrack.framesFor(12, 4), 48)
        XCTAssertEqual(OrbitTrack.framesFor(12, 60), 12 * OrbitTrack.MAX_SECONDS)
        let cams = OrbitTrack.camerasFor(Camera3(yaw: 0), 5, degrees: 90)
        XCTAssertEqual(cams.first?.yaw, 0)
        XCTAssertEqual(cams.last?.yaw ?? 0, 90, accuracy: 0.001)
        let full = OrbitTrack.camerasFor(Camera3(yaw: 0), 4, degrees: 360)
        XCTAssertEqual(full.map(\.yaw), [0, 90, 180, 270])
    }
}
