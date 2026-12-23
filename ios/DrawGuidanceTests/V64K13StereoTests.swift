import XCTest
@testable import DrawGuidance

/// v64 K13 (Android `V64K13StereoTest`): R/S, E/Z, Newman, Fischer, Haworth.
final class V64K13StereoTests: XCTestCase {
    private let m = Molecules.any2d
    private func mol(_ s: String) -> Molecule { Chem.readSmiles(s)!.mol }
    private func texts(_ f: String, _ p: [String: String], _ tag: String) -> [String] {
        m.paths(p.merging(["formula": f]) { a, _ in a }).filter { $0.tag?.hasPrefix(tag) == true }.compactMap(\.label)
    }

    /// Beklenen adlar RDKit 2026.09 (rdCIPLabeler) ile üretildi.
    func testCipNamesMatchRdkit() {
        for row in Self.RDKIT.split(separator: "\n") {
            let p = row.split(separator: " ").map(String.init), x = mol(p[0])
            let names = x.atoms.indices.compactMap { i in Stereo.rs(x, i).map { "\(i)\($0)" } } + x.geo.compactMap { g in Stereo.ez(x, g).map { "\(g.a)\($0)" } }
            XCTAssertEqual(names.joined(separator: ","), p[1], p[0])
        }
    }

    func testCoordinatesFollowTheConfiguration() {
        for row in Self.RDKIT.split(separator: "\n") {
            let x = mol(String(row.split(separator: " ")[0])).explicitH(), p = Embed3D.embed(x)
            for (c, l) in x.chiral { XCTAssertGreaterThan(Stereo.sign(l.map { let d = p[$0] - p[c]; return [d.x, d.y, d.z] }), 0, String(row)) }
        }
    }

    private func side(_ f: String) -> String {
        MolProject.fischer(Chem.tryRead(f).0!.mol)!.rows.map { $0.doubled ? "=" : ["OH", "NH₂"].contains($0.right) ? "R" : ["HO", "H₂N"].contains($0.left) ? "L" : "-" }.joined()
    }

    func testFischer() {
        XCTAssertEqual(side("glikoz"), "RLRR"); XCTAssertEqual(side("fruktoz"), "=LRR"); XCTAssertEqual(side("riboz"), "RRR"); XCTAssertEqual(side("deoksiriboz"), "-RR")
        XCTAssertEqual(side("alanin"), "L"); XCTAssertEqual(side("treonin"), "LR"); XCTAssertEqual(side("O=C[C@H](O)[C@@H](O)[C@@H](O)[C@H](O)CO"), "RLLR")
        XCTAssertNil(MolProject.fischer(Chem.tryRead("benzen").0!.mol))
    }

    func testNewmanHaworthAndChoices() {
        XCTAssertEqual(MolProject.newman(Chem.tryRead("bütan").0!.mol)?.front.first, "CH₃")
        XCTAssertEqual(MolProject.conformation(60, true), "gauche"); XCTAssertEqual(MolProject.conformation(180, true), "anti"); XCTAssertEqual(MolProject.conformation(0, true), "eclipsed")
        XCTAssertEqual(texts("glikoz", ["view": "haworth"], "up:"), ["OH", "H", "OH", "H", "CH₂OH"])
        XCTAssertTrue(texts("glikoz", ["view": "haworth"], "info:").contains("β-D-glikoz"))
        XCTAssertEqual(texts("N[C@@H](C)C(=O)O", ["stereo": "stereo"], "stereo:"), ["(S)"])
        XCTAssertEqual(texts("alanin", ["stereo": "stereo"], "stereo:"), ["*"])
        let d = m.def("view")!
        XCTAssertEqual(m.choicesFor(d, m.values(["formula": "etan"])).filter { MolView.projections.contains($0) }, ["newman"])
        XCTAssertTrue(m.notes(m.values(["formula": "su", "view": "haworth"])).contains("VIEW_NOT_APPLICABLE"))
        XCTAssertEqual(m.sweepable(m.values(["formula": "etan", "view": "newman"])).map(\.key), ["dihedral"])
        XCTAssertTrue(m.sweepable(m.values(["formula": "etan"])).isEmpty)
    }

    private static let RDKIT = #"""
N[C@@H](C)C(=O)O 1S
C[C@H](N)C(=O)O 1S
N[C@@H](CS)C(=O)O 1R
CC[C@H](C)[C@H](N)C(=O)O 2S,4S
C[C@@H](O)[C@H](N)C(=O)O 1R,3S
O=C[C@H](O)[C@@H](O)[C@H](O)[C@H](O)CO 2R,4S,6R,8R
OCC(=O)[C@@H](O)[C@H](O)[C@H](O)CO 4S,6R,8R
O=C[C@H](O)[C@H](O)[C@H](O)CO 2R,4R,6R
O=CC[C@H](O)[C@H](O)CO 3S,5R
C[C@H](O)C(=O)O 1S
C[C@@H](O)C(=O)O 1R
OC[C@H](O)C=O 2S
C[C@](F)(Cl)Br 1S
[C@](F)(Cl)(Br)I 0S
F[C@@](Cl)(Br)C 1S
CC1=CC[C@H](CC1)C(=C)C 4S
CC1=CC[C@@H](CC1)C(=C)C 4R
C[C@@H]1CCCCC1=O 1R
C[C@H]1CCC(=O)C=C1 1S
O[C@H]1CCCC[C@@H]1O 1S,6S
O[C@@H]1CCCC[C@@H]1O 1R,6S
C[C@H]1CN1 1S
OC[C@H]1O[C@@H](O)[C@H](O)[C@@H](O)[C@@H]1O 2R,4R,6R,8S,10S
N[C@@H](CC1=CC=CC=C1)C(=O)O 1S
CC[C@@H](C)O 2R
CC[C@](C)(O)C=C 2S
C[C@H](CC)CCC 1R
OC(=O)[C@H](O)[C@@H](O)C(=O)O 3R,5R
CC(C)[C@H](N)C(=O)O 3S
CN1CCC[C@H]1C1=CN=CC=C1 5S
C[C@@H](C1=CC=C(CC(C)C)C=C1)C(=O)O 1S
C#C[C@H](C)C=C 2R
C[C@H](C#N)C=O 1R
C/C=C/C 1E
C/C=C\C 1Z
F/C(Cl)=C(Br)/I 1Z
F/C(Cl)=C(Br)\I 1E
C/C=C(C)/CC 1E
C/C(=C/C)CC 1Z
OC(=O)/C=C/C(=O)O 3E
OC(=O)/C=C\C(=O)O 3Z
CCCCCCCC/C=C\CCCCCCCC(=O)O 8Z
C/C(Cl)=C(/C)CO 1E
F\C=C\F 1E
C(\F)=C/F 0E
C/C=C/C=C\C 1E,3Z
O=C/C=C/C1=CC=CC=C1 2E
"""#
}
