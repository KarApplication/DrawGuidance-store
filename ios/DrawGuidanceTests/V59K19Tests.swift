import XCTest
@testable import DrawGuidance

/// v59 K19 (C14) çizgi romanda Premium nesne, karakter ve odak çizgilerinin 1/3'ü Free (Android `V59K19Test`).
@MainActor
final class V59K19Tests: XCTestCase {
    func testObjectsPerCategory() {
        let objects = ComicAssets.bundled.objects
        let premium = objects.filter { !ComicPremiumRules.FREE_OBJECT_CATEGORIES.contains($0.category) && !ComicPremiumRules.FREE_OBJECTS.contains($0.id) }
        let free = ComicPremiumRules.freeThirdObjects(objects)
        for (cat, list) in Dictionary(grouping: premium, by: \.category) {
            XCTAssertEqual(list.filter { free.contains($0.id) }.count, (list.count + 2) / 3, cat)
        }
        XCTAssertGreaterThanOrEqual(free.count * 3, premium.count)
    }

    func testCharactersAndLines() {
        XCTAssertEqual(ComicPremiumRules.FREE_THIRD_CHARACTERS.count, 9)
        XCTAssertTrue(ComicPremiumRules.FREE_THIRD_CHARACTERS.isSubset(of: ComicPremiumRules.PREMIUM_CHARACTERS))
        for c in ComicAssets.bundled.characters where ComicPremiumRules.FREE_THIRD_CHARACTERS.contains(c.id) {
            XCTAssertNil(ComicPremiumRules.characterFeature(c), c.id)
        }
        XCTAssertEqual(ComicLinesKind.allCases.filter { ComicPremiumRules.isAdvancedLines($0) }.count, 16)
        XCTAssertFalse(ComicPremiumRules.isAdvancedLines(.SPEED_DIAG))
        XCTAssertTrue(ComicPremiumRules.isAdvancedLines(.MOTION_CURVE))
    }
}
