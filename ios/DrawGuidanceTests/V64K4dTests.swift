import XCTest
@testable import DrawGuidance

/// v64 K4d (Android `V64K4dRulesTest`): kaydırma tutamacının adımı yavaşta ince, hızlıda kaba; yön işareti korunur.
final class V64K4dTests: XCTestCase {
    func testStepGrowsWithSpeed() {
        XCTAssertEqual(V64Scrub.factor(0.05), 0.25)
        XCTAssertEqual(V64Scrub.factor(0.3), 1)
        XCTAssertEqual(V64Scrub.factor(1), 3)
        XCTAssertEqual(V64Scrub.factor(3), 8)
        XCTAssertEqual(V64Scrub.delta(10, 100), 2.5, accuracy: 1e-4)
        XCTAssertEqual(V64Scrub.delta(10, 10), 30, accuracy: 1e-4)
        XCTAssertEqual(V64Scrub.delta(-10, 100), -2.5, accuracy: 1e-4)
        XCTAssertEqual(V64Scrub.round(2.6), 3)
    }
}
