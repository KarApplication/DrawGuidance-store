import XCTest
@testable import DrawGuidance

/// v64 K23 ders düzeyleri ve ayarın kaydı (Android `V64K23LevelTest` ve `V64K23Test`).
final class V64K23LevelTests: XCTestCase {
    func testLevels() {
        for id in ["sci.phys.projectile", "sci.chem.periodic_table", "sci.bio.dna", "sci.geo.pythagoras", "sci.space.seasons", "geo.star", "lib:sci.phys.ohm_graph"] { XCTAssertTrue(LessonLevel.basic(id), id) }
        XCTAssertFalse(LessonLevel.basic("sci.phys.carnot")); XCTAssertFalse(LessonLevel.basic("lib:sci.phys.transistor"))
        XCTAssertTrue(LessonLevel.basicFormula("algebra.quadratic_formula")); XCTAssertFalse(LessonLevel.basicFormula("calculus.taylor"))
        XCTAssertFalse(LessonLevel.choice(MolView.NEWMAN, MolView.BALL, true)); XCTAssertTrue(LessonLevel.choice(MolView.NEWMAN, MolView.NEWMAN, true))
        XCTAssertTrue(LessonLevel.choice(MolView.NEWMAN, MolView.BALL, false)); XCTAssertTrue(LessonLevel.choice(MolView.LEWIS, MolView.BALL, true))
    }

    func testOldRecordsAreAdvancedAndSettingIsStored() throws {
        let old = try JSONDecoder().decode(PageSettings.self, from: Data(#"{"pageNumbers":true}"#.utf8))
        XCTAssertFalse(old.basicLessons); XCTAssertTrue(old.pageNumbers)
        var s = PageSettings(); XCTAssertTrue(s.isDefault)
        s.basicLessons = true; XCTAssertTrue(s.isEmpty); XCTAssertFalse(s.isDefault)
        XCTAssertEqual(try JSONDecoder().decode(PageSettings.self, from: JSONEncoder().encode(s)), s)
    }
}
