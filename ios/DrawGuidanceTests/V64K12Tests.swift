import XCTest
@testable import DrawGuidance

/// v64 K12 (Android `V64K12PhysicsTest`, `V64K12PeriodicTest`): Snell, dairesel hareket, vektör toplama, periyodik tablo.
final class V64K12Tests: XCTestCase {
    func testSnell() {
        XCTAssertEqual(SnellModel.refracted(SnellModel.shared.values(["n1": "1", "n2": "1.5", "theta1": "30"]))!, 19.47, accuracy: 0.01)
        let tir = SnellModel.shared.values(["n1": "1.5", "n2": "1", "theta1": "50"])
        XCTAssertNil(SnellModel.refracted(tir))
        XCTAssertEqual(SnellModel.shared.notes(tir), ["TOTAL_REFLECTION"])
    }

    func testCircularAndVector() {
        XCTAssertEqual(CircularMotionModel.shared.motionPeriod(CircularMotionModel.shared.values(nil))!, .pi, accuracy: 1e-9)
        XCTAssertTrue(CircularMotionModel.shared.steps(CircularMotionModel.shared.values(nil)).contains("F = 8 N"))
        let r = VectorAddModel.shared.derived.first { $0.symbol == "R" }!.value(VectorAddModel.shared.values(nil))
        XCTAssertEqual(r, 5, accuracy: 1e-9)
    }

    func testPeriodicTable() {
        XCTAssertEqual(PeriodicTable.configuration(26), "[Ar] 3d⁶ 4s²")
        XCTAssertEqual(PeriodicTable.configuration(29), "[Ar] 3d¹⁰ 4s¹")
        XCTAssertEqual(PeriodicTable.configuration(57), "[Xe] 5d¹ 6s²")
        XCTAssertTrue(PeriodicTable.position(72) == (4, 6))
        let lit = PeriodicTableModel.shared.paths(["highlight": "grup 2"]).filter { ($0.tag ?? "").hasPrefix("cell:") && $0.alpha == 1 }
        XCTAssertEqual(lit.count, 6)
        XCTAssertEqual(PeriodicTableModel.shared.paths(["color": "en"]).first { $0.tag == "cell:9" }?.fill, "#C62828")
    }
}

/// v64 K12 iyon ve izotop (Android `V64K12IonTest`).
final class V64K12IonTests: XCTestCase {
    private func ok(_ t: String) -> [String: String] {
        if case .ok(let raw) = BohrAtomModel.shared.apply(nil, t) { return raw }
        XCTFail(t); return [:]
    }
    func testIons() {
        XCTAssertEqual(BohrAtomModel.shared.ionShells(BohrAtomModel.shared.values(ok("Na+"))), [2, 8])
        XCTAssertEqual(BohrAtomModel.shared.ionShells(BohrAtomModel.shared.values(ok("Fe3+"))), [2, 8, 13])
        XCTAssertEqual(BohrAtomModel.shared.label(BohrAtomModel.shared.values(ok("C-14"))).first, "¹⁴C: 2, 4")
        XCTAssertEqual(BohrAtomModel.shared.editText(ok("C-14")), "C-14")
    }
}

/// v64 K12 orbital kutu diyagramı ve Lewis nokta simgesi (Android `V64K12OrbitalTest`).
final class V64K12OrbitalTests: XCTestCase {
    func testOrbitalAndLewis() {
        let p = OrbitalDiagramModel.shared.paths(nil)
        XCTAssertEqual(p.filter { $0.tag == "box" }.count, 4)
        XCTAssertEqual(p.filter { $0.tag == "up" }.count, 4)
        XCTAssertEqual(p.filter { $0.tag == "down" }.count, 2)
        XCTAssertEqual(LewisDotModel.shared.paths(nil).filter { $0.tag == "dot" }.count, 6)
        if case .ok(let raw) = LewisDotModel.shared.apply(nil, "O2-") {
            XCTAssertEqual(LewisDotModel.shared.paths(raw).filter { $0.tag == "dot" }.count, 8)
        } else { XCTFail() }
    }
}
