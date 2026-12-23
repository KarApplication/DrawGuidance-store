import XCTest
@testable import DrawGuidance

/// v64 K13 (Android `V64K13ViewsTest`): Lewis, kama-kesikli, dolu küre, tel kafes ve bilgi katmanları.
final class V64K13ViewsTests: XCTestCase {
    override func tearDown() { MoleculeNames.language = "tr" }

    private func paths(_ f: String, _ view: String, _ on: [String] = []) -> [VPath] {
        var raw = ["formula": f, "view": view]
        for k in on { raw[k] = k }
        return Molecules.any2d.paths(raw)
    }
    private func count(_ p: [VPath], _ t: String) -> Int { p.filter { $0.tag?.hasPrefix(t) == true }.count }

    func testLonePairs() {
        for (f, n) in [("H2O", 2), ("NH3", 1), ("CO2", 4), ("HCl", 3), ("CH4", 0), ("N2", 2)] { XCTAssertEqual(count(paths(f, MolView.LEWIS), "lone:"), 2 * n, f) }
    }

    func testWedgeCpkWire() {
        XCTAssertGreaterThan(count(paths("CH4", MolView.WEDGE), "wedge"), 0)
        XCTAssertGreaterThan(count(paths("CH4", MolView.WEDGE), "dash"), 0)
        XCTAssertEqual(count(paths("C6H6", MolView.WEDGE), "wedge"), 0)
        XCTAssertEqual(count(paths("CH4", MolView.CPK), "bond"), 0)
        XCTAssertEqual(count(paths("CO2", MolView.WIRE), "wire"), 8)
    }

    func testGroups() {
        for (f, g) in [("etanol", ["hydroxyl"]), ("etil asetat", ["ester"]), ("nitrobenzen", ["aromatic", "nitro"]), ("naftalin", ["aromatic", "aromatic"]),
                       ("aspirin", ["aromatic", "carboxyl", "ester"]), ("sistein", ["amine", "carboxyl", "thiol"]), ("CO2", []), ("siklohekzan", [])] {
            XCTAssertEqual(MoleculeInfo.groups(Chem.tryRead(f).0!.mol).map(\.key).sorted(), g, f)
        }
    }

    func testGeometryAndComposition() {
        for (f, key, ang) in [("H2O", "bent", 104.5), ("NH3", "pyramid", 107.0), ("CH4", "tetrahedral", 109.5), ("CO2", "linear", 180.0), ("PCl5", "bipyramid", 90.0)] {
            let x = Chem.tryRead(f).0!.mol.explicitH()
            let g = MoleculeInfo.geometries(x, Embed3D.embed(x))
            XCTAssertEqual(g.count, 1); XCTAssertEqual(g[0].key, key); XCTAssertEqual(g[0].angle, ang, accuracy: 0.6)
        }
        XCTAssertEqual(MoleculeInfo.composition(Chem.tryRead("C2H6O").0!.mol).map(\.0), ["C", "H", "O"])
        let info = paths("C2H6O", MolView.STRUCTURAL, MolView.layers).filter { $0.tag?.hasPrefix("info:") == true }.compactMap(\.label)
        XCTAssertTrue(info.contains("● hidroksil") && info.contains("C %52,1"), "\(info)")
    }

    func testEveryMoleculeDrawsInsideTheBox() {
        for k in KnownMolecules.all { for view in MolView.all { for on in [[], MolView.layers] {
            for p in paths(k.name, view, on) { for q in p.points {
                XCTAssertTrue(q.x > -0.06 && q.x < 1.06 && q.y > -0.06 && q.y < 1.06, "\(k.name) \(view) \(p.tag ?? "")")
            } }
        } } }
    }
}
