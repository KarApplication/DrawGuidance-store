import XCTest
@testable import DrawGuidance

/// v59 K17 (C12) AdMob mediation ve UMP: derlemede üç Families sertifikalı ağın adaptörü var (AppLovin yok); çocuk
/// yaşı Android ile aynı kuralla hesaplanıyor. Android `V59K17Test` ile aynı denetimler.
@MainActor
final class V59K17Tests: XCTestCase {
    func testThreeFamiliesCertifiedAdaptersAreLinked() {
        XCTAssertEqual(Mediation.networks.map(\.name), ["Unity Ads", "Liftoff Monetize", "ironSource", "Meta Audience Network"])
        XCTAssertFalse(Mediation.familiesCertified.contains("Meta Audience Network"))
        XCTAssertEqual(Mediation.installed(), Mediation.networks)
        XCTAssertNil(NSClassFromString("GADMediationAdapterAppLovin"), "AppLovin Families programından çıktı")
    }

    func testChildAgeRule() {
        var c = DateComponents(); c.year = 2026; c.month = 12; c.day = 5
        let today = Calendar(identifier: .gregorian).date(from: c)!
        XCTAssertTrue(AdsPolicy.isChild(birthDate: "2020-01-01", today: today))
        XCTAssertTrue(AdsPolicy.isChild(birthDate: "2013-12-06", today: today), "13. doğum günü yarın")
        XCTAssertFalse(AdsPolicy.isChild(birthDate: "2013-12-05", today: today), "bugün 13 yaşında")
        XCTAssertFalse(AdsPolicy.isChild(birthDate: "1990-01-01", today: today))
        XCTAssertFalse(AdsPolicy.isChild(birthDate: nil, today: today))
        XCTAssertFalse(AdsPolicy.isChild(birthDate: "", today: today))
        XCTAssertFalse(AdsPolicy.isChild(birthDate: "bozuk", today: today))
    }

    func testChildNeverGetsAds() {
        let d = AdsPolicy().decide(.CANVAS_CLOSED, premium: false, child: true, canvasKind: nil, firstLaunch: false, consent: true,
                                   lastShownAt: nil, now: 0)
        XCTAssertEqual(d, .CHILD_USER)
    }
}
