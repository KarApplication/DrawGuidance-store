import XCTest
@testable import DrawGuidance

/// v56 aşama 14 (Android `V56TutorialTest`): yenilik eğitimi grupları, sürüm, "yenilikler" ve 3B tanıtım anahtarı.
@MainActor
final class TutorialV56Tests: XCTestCase {

    func testGroupsPerKind() {
        let art = TutorialV56.forKind(.ART)!
        XCTAssertEqual(art.id, "v56_new_art")
        XCTAssertEqual(art.steps.map(\.anchor), [TutorialV56.QUICK_BRUSH, TutorialV56.LASSO_FILL, TutorialV56.LASSO_SELECT, TutorialAnchor.LAYERS])
        XCTAssertEqual(TutorialV56.forKind(.COMIC)!.steps.count, 3, "çizgi romanda hızlı fırça yok")
        let simple = TutorialV56.forKind(.SIMPLE_ART)!
        XCTAssertEqual(simple.steps.count, 4)
        XCTAssertNil(simple.steps[0].mode)
        for k in [CanvasKind.NOTES, .SIMPLE_NOTES, .KIDS] { XCTAssertNil(TutorialV56.forKind(k)) }
        XCTAssertTrue(TutorialV56.forKind(.ART) === art, "grup önbellekte tek örnek")
    }

    func testScriptsIncludeV56() {
        XCTAssertEqual(TutorialScripts.VERSION, 56)
        for k in [CanvasKind.ART, .COMIC, .SIMPLE_ART] {
            XCTAssertTrue(TutorialScripts.groups(k).contains { $0.id == "v56_new_\(String(describing: k).lowercased())" })
            XCTAssertEqual(TutorialScripts.whatsNew(k)?.id, TutorialV56.forKind(k)?.id)
        }
        for k in [CanvasKind.NOTES, .SIMPLE_NOTES, .KIDS] { XCTAssertNil(TutorialScripts.whatsNew(k)) }
    }

    func testHelpers() {
        let e = TutorialV56.ellipse(P(100, 100), 50, 30, n: 8)
        XCTAssertEqual(e.count, 9)
        XCTAssertEqual(e.first!.x, 150, accuracy: 0.01)
        let lines = TutorialV56.hatch(e, 10, 5)
        XCTAssertEqual(lines.count, 6)
        XCTAssertTrue(lines.allSatisfy { $0.count == 2 })
    }

    func testIntroKey() {
        XCTAssertEqual(Sketch3DView.INTRO_KEY, "sketch3d.intro_seen_v56")
    }
}
