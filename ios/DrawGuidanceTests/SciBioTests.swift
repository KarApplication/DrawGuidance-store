import XCTest
@testable import DrawGuidance

/// v64 K13 biyoloji şekillerinin hesapları (Android `SciBioTest`).
final class SciBioTests: XCTestCase {
    private func texts(_ m: ParamModel, _ p: [String: String] = [:]) -> [String] { m.paths(p).compactMap(\.label) }
    private func notes(_ m: ParamModel, _ p: [String: String] = [:]) -> [String] { m.notes(m.values(p)) }
    private func label(_ m: ParamModel, _ p: [String: String] = [:]) -> [String] { m.label(m.values(p)) }

    func testGenetics() {
        XCTAssertTrue(texts(PunnettModel.shared, ["mother": "AaBb", "father": "AaBb"]).contains("9 : 3 : 3 : 1"))
        XCTAssertTrue(texts(PunnettModel.shared, ["kind": "inh_sex", "mother": "XAXa", "father": "XAY"]).contains("XAXa"))
        XCTAssertEqual(notes(PunnettModel.shared, ["mother": "Aab"]), ["GENO_SYNTAX"])
        XCTAssertEqual(notes(PedigreeModel.shared, ["kind": "ped_xrec"]), ["PED_IMPOSSIBLE"])
        XCTAssertEqual(protein("AUGUUUGGCUAA".map { String($0) }), ["Met", "Phe", "Gly", "■"])
        XCTAssertEqual(notes(ProteinModel.shared, ["dna": "TACAAACC"]), ["NOT_TRIPLE", "NO_STOP"])
        XCTAssertTrue(label(MutationModel.shared, ["kind": "mut_del"])[0].hasPrefix("Çerçeve"))
    }

    func testEcologyAndBody() {
        XCTAssertEqual(parseWeb("çim > çekirge > kurbağa; çim > tavşan; ayı").level, [0, 1, 2, 1, 0])
        XCTAssertTrue(parseWeb("a > b > c > a").cycle)
        XCTAssertEqual(label(NephronModel.shared)[0], "Sg = 180 L; İ = 1,8 L")
        XCTAssertEqual(label(ArmModel.shared)[1], "F = 429 N")
        XCTAssertEqual(label(MagnificationModel.shared)[0], "M = Mok·Mob = 400×")
    }
}
