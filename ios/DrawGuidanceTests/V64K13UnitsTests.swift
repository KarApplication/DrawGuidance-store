import XCTest
@testable import DrawGuidance

/// v64 K13 (F2) birim seçimi ve oklar, etiketler, değerler ayrı ayrı gizleme (Android `V64K13UnitsTest`).
final class V64K13UnitsTests: XCTestCase {
    private func u(_ p: [String: String]) -> [String: String] { Dictionary(uniqueKeysWithValues: p.map { (Units.KEY + $0.key, $0.value) }) }

    func testText() {
        XCTAssertEqual(Units.text(u(["m": "cm"]), "20 m/s; 2 m"), "20 m/s; 200 cm"); XCTAssertEqual(Units.text(u(["m/s": "km/sa"]), "v = 20 m/s"), "v = 72 km/sa")
        XCTAssertEqual(Units.text(u(["°C": "K"]), "ΔT = 20 °C"), "ΔT = 20 K"); XCTAssertEqual(Units.text(u(["°C": "°F"]), "37 °C"), "98,6 °F"); XCTAssertEqual(Units.text(u(["N": "kgf"]), "F = 429 N"), "F = 43,7 kgf")
        XCTAssertEqual(Units.text(u(["m": "cm"]), "−1,5 m"), "−150 cm"); XCTAssertEqual(Units.text(u(["m": "km"]), "5·10³ m"), "5·10³ m")
    }

    func testFormula() throws {
        let m = try XCTUnwrap(ParamShapes.model("sci.phys.pendulum")), raw = m.withUnit(["L": "2"], "m", "cm")
        XCTAssertTrue(m.editText(raw).contains("L = 200"))
        guard case .ok(let r) = m.apply(raw, "L = 150") else { return XCTFail() }
        XCTAssertEqual(r["L"], "1.5")
        let ms = m.withUnit(raw, "s", "ms")
        XCTAssertTrue(m.steps(m.values(ms)).last!.hasSuffix("ms"))
        guard case .ok(let t) = m.apply(ms, "T = 2000") else { return XCTFail() }
        XCTAssertEqual(m.derivedValues(t)["T"]!, 2, accuracy: 1e-3)
        XCTAssertEqual(m.withUnit(raw, "m", "m"), ["L": "2"])
    }

    func testHide() throws {
        let m = try XCTUnwrap(ParamShapes.model("sci.phys.free_body")), full = m.paths(nil).count
        var raw = m.toggleHidden(nil, "a"); XCTAssertLessThan(m.paths(raw).count, full)
        raw = m.toggleHidden(raw, "v"); XCTAssertEqual(raw[ParamValues.HIDE], "av")
        raw = m.toggleHidden(m.toggleHidden(raw, "a"), "v"); XCTAssertNil(raw[ParamValues.HIDE]); XCTAssertEqual(m.paths(raw).count, full)
    }

    func testDump() throws {
        guard let path = ProcessInfo.processInfo.environment["UNITS_DUMP"], let src = try? String(contentsOfFile: "/tmp/pv/units.txt", encoding: .utf8) else { return }
        var ids: [String] = [], seen = Set<String>()
        for l in src.split(separator: "\n") { let i = String(l.split(separator: "|")[0]); if seen.insert(i).inserted { ids.append(i) } }
        var o = ""
        for id in ids {
            let m = ParamShapes.model(id)!, h = m.hideableParts(nil)
            for b in m.unitBases(nil) { for x in Units.options(b) {
                let raw = m.withUnit(nil, b, x.name)
                for q in m.paths(raw) { if let l = q.label { o += "\(id)|\(b)|\(x.name)|\(l)|" + String(format: "%.3f,%.3f", q.points[0].x, q.points[0].y) + "\n" } }
                o += "\(id)|\(h)|\(m.editText(raw))\n"
            } }
        }
        try o.write(toFile: path, atomically: true, encoding: .utf8)
    }
}
