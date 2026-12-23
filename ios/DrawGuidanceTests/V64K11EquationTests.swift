import XCTest
@testable import DrawGuidance

/// v64 K11 (Android `V64K11EquationTest`): denklem okuma, denkleştirme, denetim.
final class V64K11EquationTests: XCTestCase {
    private func bal(_ t: String) -> String { Equation.trySolve(t).0?.text() ?? "HATA \(String(describing: Equation.trySolve(t).1))" }

    func testBalances() {
        XCTAssertEqual(bal("CH4 + O2 -> CO2 + H2O"), "CH4 + 2O2 -> CO2 + 2H2O")
        XCTAssertEqual(bal("Fe + O2 → Fe2O3"), "4Fe + 3O2 -> 2Fe2O3")
        XCTAssertEqual(bal("KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O"), "2KMnO4 + 16HCl -> 2KCl + 2MnCl2 + 5Cl2 + 8H2O")
        XCTAssertEqual(bal("N2 + H2 <=> NH3"), "N2 + 3H2 <=> 2NH3")
        XCTAssertEqual(bal("Cu + Ag+ -> Cu^2+ + Ag"), "Cu + 2Ag+ -> Cu^2+ + 2Ag")
        XCTAssertEqual(bal("Fe3+ + e- -> Fe2+"), "Fe^3+ + e- -> Fe^2+")
    }

    func testChecksAndErrors() {
        let e = Equation.trySolve("H2 + O2 -> 2H2O").1
        XCTAssertEqual(e?.code, .UNBALANCED); XCTAssertEqual(e?.arg, "H"); XCTAssertEqual(e?.detail, "2/4"); XCTAssertEqual(e?.hint, "2H2 + O2 -> 2H2O")
        XCTAssertEqual(Equation.trySolve("H2 + O2").1?.code, .NO_ARROW)
        XCTAssertEqual(Equation.trySolve("H2 -> O2").1?.code, .CANNOT_BALANCE)
    }

    func testShape() {
        guard case .ok(let raw) = EquationModel.shared.apply(nil, "H2 + O2 -> H2O") else { return XCTFail() }
        let sp = EquationModel.shared.paths(raw).filter { $0.tag == "species" }.compactMap { $0.label }
        XCTAssertEqual(sp, ["2H₂", "O₂", "2H₂O"])
    }
}
