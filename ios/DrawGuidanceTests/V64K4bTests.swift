import XCTest
@testable import DrawGuidance

/// v64 K4b (Android `V64K2UiTest.vectorToolsAreSplitIntoMenus`): vektör araçları menülere dağıtıldı. Şekillendir ve Yol
/// Düzenle'de, kalem ve eğrilik çemberi Çiz'de, kementler Seç'te; alt panel yalnız açılan menünün grubunu gösterir.
@MainActor
final class V64K4bTests: XCTestCase {
    private func controller() -> VectorToolsController {
        let store = EditorStore(saveQueue: nil, canvasLocalId: "k4b")
        return VectorToolsController(store, inkColor: { "#000000" }, brushSize: { 4 }, brushType: { .INK_PEN },
                                     shapeStyle: { ShapeStyle() }, selectInPolygon: { _ in }, selectEnclosed: { _ in })
    }

    func testToolGroups() {
        for t in VectorTool.allCases where t.isBrush { XCTAssertEqual(t.group, .RESHAPE, t.rawValue) }
        XCTAssertEqual(VectorTool.PENCIL.group, .DRAW)
        XCTAssertEqual(VectorTool.CURVATURE_CIRCLE.group, .DRAW)
        XCTAssertEqual(VectorTool.POLY_LASSO.group, .SELECT)
        XCTAssertEqual(VectorTool.ENCLOSE_LASSO.group, .SELECT)
    }

    func testPanelFollowsMenu() {
        let vt = controller()
        vt.openPanel(.PATH)
        XCTAssertTrue(vt.panel); XCTAssertEqual(vt.group, .PATH); XCTAssertNil(vt.tool)
        vt.select(.PENCIL)
        XCTAssertEqual(vt.tool, .PENCIL); XCTAssertEqual(vt.group, .DRAW)
        // Başka menü açılınca o menüye ait olmayan araç bırakılır
        vt.openPanel(.RESHAPE)
        XCTAssertNil(vt.tool); XCTAssertEqual(vt.group, .RESHAPE)
        vt.select(.TWIRL)
        vt.openPanel(.RESHAPE)
        XCTAssertEqual(vt.tool, .TWIRL)
        vt.select(.ENCLOSE_LASSO)
        XCTAssertEqual(vt.group, .SELECT)
    }
}
