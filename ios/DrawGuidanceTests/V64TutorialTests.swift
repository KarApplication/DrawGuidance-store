import XCTest
@testable import DrawGuidance

/// v64 amaçlarına göre ayrılmış eğitimler (Android `V64TutorialCatalogTest`): gruplar, metinler ve araç açıklamaları.
@MainActor
final class V64TutorialTests: XCTestCase {
    func testGroupsByPurpose() {
        XCTAssertEqual(TutorialScripts.VERSION, 64)
        var ids = Set<String>()
        for (k, n) in [(CanvasKind.SIMPLE_ART, 11), (.ART, 11), (.COMIC, 12), (.NOTES, 8), (.KIDS, 3)] {
            let groups = TutorialScripts.groups(k)
            XCTAssertEqual(groups.count, n, "\(k)")
            for g in groups {
                XCTAssertTrue(ids.insert(g.id).inserted, g.id)
                XCTAssertFalse(g.steps.isEmpty, g.id)
                for key in [g.title, g.summary] + g.steps.flatMap({ [$0.title, $0.body] }) { XCTAssertNotEqual(L(key), key, "metin yok: \(key)") }
                XCTAssertNil(L(g.title).range(of: "[vV][0-9]|[Yy]enilik", options: .regularExpression), L(g.title))
            }
        }
        XCTAssertEqual(ids.count, 45)
    }

    func testToolStepsUseToolTexts() {
        let steps = TutorialScripts.groups(.SIMPLE_ART).flatMap(\.steps) + TutorialScripts.groups(.ART).flatMap(\.steps)
        for s in steps where s.anchor.hasPrefix("tool:") && s.title != "edit_nodes" && s.title != "edit_lines" {
            XCTAssertEqual(s.anchor, TutorialAnchor.tool(s.title)); XCTAssertEqual(s.body, TutorialTools.HELP[s.title])
        }
        XCTAssertEqual(TutorialAnchor.resolved(TutorialAnchor.tool("mode_move")), "label:" + L("mode_move"))
        XCTAssertEqual(TutorialAnchor.resolved("brush"), "brush")
    }

    func testHelpers() {
        let e = TutorialV56.ellipse(P(100, 100), 50, 30, n: 8)
        XCTAssertEqual(e.count, 9)
        XCTAssertEqual(TutorialV56.hatch(e, 10, 5).count, 6)
        XCTAssertEqual(Sketch3DView.INTRO_KEY, "sketch3d.intro_seen_v56")
    }

    /// Seçim etiketinde ("Şekil 4") ham metin anahtarı görünmemeli: her eleman türünün adı çevrilmiş olmalı.
    func testEveryElementTypeHasAName() {
        for t in BrushType.allCases { XCTAssertNotEqual(L(t.titleKey), t.titleKey, t.rawValue) }
    }
}
