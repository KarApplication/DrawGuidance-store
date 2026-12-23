import XCTest
@testable import DrawGuidance

/// v64 K10 (Android `V64K10MotionTest`): zamana bağlı hareket ve parametre tarama altyapısı.
final class V64K10Tests: XCTestCase {
    private func at(_ t: Double, _ extra: [String: String] = [:]) -> [String: String] {
        var m = extra; m[ParamValues.TIME] = ParamModel.store(t); return m
    }
    private func part(_ m: ParamModel, _ raw: [String: String], _ tag: String) -> [P] { m.paths(raw).first { $0.tag == tag }?.points ?? [] }

    func testPeriodsFollowPhysics() {
        let pen = PendulumModel.shared.values(nil)
        XCTAssertEqual(PendulumModel.shared.motionPeriod(pen)!, 2 * .pi * (pen["L"] / pen["g"]).squareRoot(), accuracy: 1e-9)
        let sp = SpringModel.shared.values(nil)
        XCTAssertEqual(SpringModel.shared.motionPeriod(sp)!, 2 * .pi / sp["k"].squareRoot(), accuracy: 1e-9)
        XCTAssertNotNil(ProjectileModel.shared.motionPeriod(ProjectileModel.shared.values(nil)))
        XCTAssertNil(InclineModel.shared.motionPeriod(InclineModel.shared.values(["mu": "1", "theta": "20"])))
        XCTAssertNotNil(InclineModel.shared.motionPeriod(InclineModel.shared.values(nil)))
    }

    func testMovingPartChangesWithTime() {
        XCTAssertNotEqual(part(ProjectileModel.shared, at(0.3), "ball"), part(ProjectileModel.shared, at(1.2), "ball"))
        XCTAssertNotEqual(part(PendulumModel.shared, at(0), "bob"), part(PendulumModel.shared, at(0.7), "bob"))
        XCTAssertNotEqual(part(SpringModel.shared, at(0), "mass"), part(SpringModel.shared, at(0.3), "mass"))
        XCTAssertNotEqual(part(WaveModel.shared, at(0), "wave"), part(WaveModel.shared, at(0.5), "wave"))
        XCTAssertTrue(ProjectileModel.shared.paths(nil).allSatisfy { $0.tag != "ball" })
    }

    func testTraceIsOptional() {
        XCTAssertTrue(ProjectileModel.shared.paths(at(1)).allSatisfy { $0.tag != "trace" })
        XCTAssertTrue(ProjectileModel.shared.paths(at(1, [ParamValues.TRACE: "1"])).contains { $0.tag == "trace" })
    }

    func testEveryModelCanSweep() {
        let models: [ParamModel] = [ProjectileModel.shared, WaveModel.shared, SpringModel.shared, PendulumModel.shared, InclineModel.shared, OhmModel.shared]
        for m in models { XCTAssertFalse(m.sweepable().isEmpty, m.id) }
    }

    func testSolutionSteps() {
        let pen = PendulumModel.shared.steps(PendulumModel.shared.values(["L": "2", "g": "9.8"]))
        XCTAssertEqual(Array(pen.prefix(2)), ["T = 2π·√(L/g)", "T = 2π·√(2/9,8)"])
        let inc = InclineModel.shared.steps(InclineModel.shared.values(["theta": "30", "mu": "0"]))
        XCTAssertEqual(inc[1], "a = 9,8·(sin30° − 0·cos30°)")
        XCTAssertTrue(ProjectileModel.shared.steps(ProjectileModel.shared.values(nil)).contains { $0.hasPrefix("t = 2·20·sin55°/9,8") })
        XCTAssertTrue(WaveModel.shared.steps(WaveModel.shared.values(nil)).isEmpty)
    }
}
