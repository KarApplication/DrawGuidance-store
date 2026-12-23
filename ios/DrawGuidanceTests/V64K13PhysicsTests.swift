import XCTest
@testable import DrawGuidance

/// v64 K13 (fen planı F4) parametreli yedi fizik şekli (Android `V64K13PhysicsTest`).
final class V64K13PhysicsTests: XCTestCase {
    private let all: [ParamModel] = [PlaneMirrorModel.shared, PrismModel.shared, MagnetModel.shared, CircuitModel.shared, LongitudinalWaveModel.shared, ThermometerModel.shared, ManometerModel.shared]
    private func tagged(_ m: ParamModel, _ raw: [String: String]?, _ t: String) -> [VPath] { m.paths(raw).filter { $0.tag == t } }
    private func out(_ m: ParamModel, _ s: String, _ raw: [String: String]) -> Double { m.derivedValues(raw)[s]! }

    func testRegisteredWithSameIdsAndSizes() {
        let old: [String: Float] = ["plane_mirror": 1.4, "prism": 1.6, "bar_magnet": 1.6, "circuit": 1.4, "longitudinal_wave": 2.75, "thermometer": 0.5, "manometer": 1.3]
        for (k, a) in old {
            let m = ParamShapes.model("sci.phys.\(k)")
            XCTAssertNotNil(m, k); XCTAssertEqual(m!.w / m!.h, a, accuracy: 1e-3, k)
        }
    }

    func testDrawingsStayInsideTheBoxForExtremeValues() {
        for m in all {
            var cases: [[String: String]] = [[:]]
            for d in m.defs { if d.kind == .TEXT { cases += d.choices.map { [d.key: $0] } } else { cases += [[d.key: "\(d.min)"], [d.key: "\(d.max)"]] } }
            for c in cases {
                for p in m.paths(c) { for q in p.points { XCTAssert(q.x >= -0.03 && q.x <= 1.03 && q.y >= -0.03 && q.y <= 1.03, "\(m.id) \(c) \(p.tag ?? "") \(q)") } }
                for h in m.unitHandles(c) { XCTAssert(h.x >= 0 && h.x <= 1 && h.y >= 0 && h.y <= 1, "\(m.id) \(c)") }
            }
        }
    }

    func testMirrorAndPrism() {
        XCTAssertEqual(out(PlaneMirrorModel.shared, "r", ["i": "25"]), 25, accuracy: 1e-9)
        let i = asin(1.5 * sin(30 * Double.pi / 180)) * 180 / .pi
        XCTAssertEqual(out(PrismModel.shared, "δ", ["i": "\(i)"]), 37.18, accuracy: 0.01)
        XCTAssertEqual(out(PrismModel.shared, "δ", ["n": "1", "dn": "0"]), 0, accuracy: 1e-9)
        XCTAssertEqual(PrismModel.shared.notes(PrismModel.shared.values(["i": "0"])), ["TOTAL_REFLECTION"])
        XCTAssertEqual(PrismModel.shared.paths(nil).filter { $0.tag?.hasPrefix("out:") == true }.count, 7)
    }

    func testMagnet() {
        let m = MagnetModel.shared
        func poles(_ r: [String: String]) -> [String] { tagged(m, r, "pole").map { $0.label ?? "" } }
        XCTAssertEqual(poles([:]), ["N", "S"])
        XCTAssertEqual(poles(["flip": MagnetModel.FLIP]), ["S", "N"])
        XCTAssertEqual(poles(["setup": MagnetModel.ATTRACT]), ["N", "S", "N", "S"])
        XCTAssertEqual(poles(["setup": MagnetModel.REPEL]), ["S", "N", "N", "S"])
        XCTAssertLessThan(tagged(m, ["lines": "3"], "field").count, tagged(m, ["lines": "10"], "field").count)
        XCTAssert(m.sweepable().isEmpty)
    }

    func testCircuit() {
        let m = CircuitModel.shared, on = ["switch": CircuitModel.CLOSED]
        XCTAssertEqual(out(m, "I", ["V": "6", "R": "3"]), 2, accuracy: 1e-9)
        XCTAssert(tagged(m, nil, "glow").isEmpty)
        XCTAssertNil(m.motionPeriod(m.values(nil)))
        XCTAssertEqual(tagged(m, on.merging([ParamValues.TIME: "0.4"]) { $1 }, "charge").count, 16)
        XCTAssertEqual(Array(m.steps(m.values(on)).prefix(3)), ["I = V/R", "I = 6/3", "I = 2 A"])
        guard case .ok(let r) = m.apply(on, "I = 0.5") else { return XCTFail() }
        XCTAssertEqual(Double(r["R"]!)!, 12, accuracy: 1e-6)
    }

    func testWave() {
        let m = LongitudinalWaveModel.shared
        func x(_ t: String?) -> Float { tagged(m, t.map { [ParamValues.TIME: $0] }, "compression")[0].points[0].x }
        XCTAssertEqual(x("0.25") - x(nil), 1.94 / 12 / 2.2, accuracy: 1e-3)
        XCTAssertEqual(x("1"), x(nil), accuracy: 1e-3)
        XCTAssert(tagged(m, ["lambda": "6"], "lambda").isEmpty)
    }

    func testThermometer() {
        let m = ThermometerModel.shared
        XCTAssertEqual(tagged(m, ["T": "37", "unit": ThermometerModel.F], "reading")[0].label, "98,6 °F")
        XCTAssertEqual(tagged(m, ["unit": ThermometerModel.F], "scale").map(\.label), ["32", "68", "104", "140", "176", "212"])
        XCTAssertEqual(m.notes(m.values(["T": "120"])), ["OUT_OF_SCALE"])
        let r = m.sweepRange(m.def("T")!, m.values(["range": "range_body"]))
        XCTAssertEqual(r.0, 35); XCTAssertEqual(r.1, 42)
        XCTAssertEqual(ThermometerModel.choiceText("range_room"), "−30 … 50 °C")
        XCTAssertNil(ThermometerModel.choiceText("mag_one"))
    }

    func testManometer() {
        let m = ManometerModel.shared
        XCTAssertEqual(out(m, "ΔP", ["h": "10", "rho": "13600"]), 13.328, accuracy: 1e-9)
        XCTAssertEqual(out(m, "P", ["h": "-10"]), 101.3 - 0.98, accuracy: 1e-9)
        XCTAssertEqual(m.drag(m.values(nil), "h", 0.9, 0.3)!["h"]!, 20, accuracy: 1e-6)
    }
}
