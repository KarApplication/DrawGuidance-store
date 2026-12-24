import XCTest
@testable import DrawGuidance

/// v64 K13 (F6) canlandırmanın geometri, kimya ve uzaya yayılması (Android `V64K13MotionTest`).
final class V64K13MotionTests: XCTestCase {
    private func at(_ m: ParamModel, _ t: Double, _ raw: [String: String] = [:]) -> [VPath] { m.paths(raw.merging([ParamValues.TIME: ParamModel.store(t)]) { $1 }) }
    private func gap(_ a: [VPath], _ b: [VPath]) -> Double {
        if a.count != b.count { return .infinity }
        return zip(a, b).map { p, q in p.points.count != q.points.count ? .infinity : zip(p.points, q.points).map { Double(hypot($0.x - $1.x, $0.y - $1.y)) }.max() ?? 0 }.max() ?? 0
    }

    func testFormerlyFixedShapesMove() throws {
        for id in ["geo.inscribed_angle", "geo.pythagoras", "geo.cone_net", "geo.cube_net", "geo.sphere", "geo.dodecahedron", "chem.titration", "chem.distillation", "chem.nacl_lattice", "chem.bohr_atom", "chem.molecule_3d",
                   "space.solar_system", "space.day_night", "space.seasons", "space.moon_phases", "space.solar_eclipse", "space.lunar_eclipse", "space.comet", "space.spiral_galaxy", "space.rocket", "space.satellite"] {
            let m = try XCTUnwrap(ParamShapes.model("sci." + id), id), t = try XCTUnwrap(m.motionPeriod(m.values(nil)), id)
            XCTAssertGreaterThan(gap(at(m, t * 0.13), at(m, t * 0.43)), 0.01, id)
        }
    }

    func testNewMotionsLoopSeamlessly() {
        for m in SCI_SOLIDS + SCI_LAB + SCI_SPACE + [MoleculeModel](arrayLiteral: Molecules.any3d, Molecules.water) + [BohrAtomModel.shared] {
            for v in m is MoleculeModel ? [""] : m.def("view")?.choices ?? [""] {
                let raw = v.isEmpty ? [:] : ["view": v]
                guard let t = m.motionPeriod(m.values(raw)) else { continue }
                XCTAssertLessThan(gap(at(m, 0, raw), at(m, t, raw)), 0.02, m.id + v)
            }
        }
    }

    func testDump() throws {
        guard let path = ProcessInfo.processInfo.environment["SPIN_DUMP"], let src = try? String(contentsOfFile: "/tmp/pv/spin.txt", encoding: .utf8) else { return }
        var ids: [String] = [], seen = Set<String>(), o = ""
        for l in src.split(separator: "\n") { let i = String(l.split(separator: "|")[0]); if seen.insert(i).inserted { ids.append(i) } }
        for id in ids { let m = ParamShapes.model(id)!, t = m.motionPeriod(m.values(nil))!; for k in 0...3 { for p in at(m, t * Double(k) / 4) { o += "\(id)|\(k)|\(p.tag ?? "null")|\(p.points.count)|" + p.points.prefix(2).map { String(format: "%.3f,%.3f", $0.x, $0.y) }.joined(separator: ",") + "\n" } } }
        try o.write(toFile: path, atomically: true, encoding: .utf8)
    }
}
