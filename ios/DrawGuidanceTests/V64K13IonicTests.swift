import XCTest
@testable import DrawGuidance

/// v64 K13 (Android `V64K13IonicTest`): iyonik ve net iyonik denklem, formül + molekül görünümü.
final class V64K13IonicTests: XCTestCase {
    private func side(_ l: [Ionic.Term]) -> String { l.map { ($0.coef == 1 ? "" : "\($0.coef)") + $0.pretty() + ($0.state.map { "(\($0))" } ?? "") }.joined(separator: " + ") }
    private func ion(_ t: String) -> Ionic.Result? { Equation.trySolve(t).0.flatMap { Ionic.of($0) } }

    func testNetIonic() {
        for (t, want) in [
            ("AgNO3(aq) + NaCl(aq) -> AgCl(s) + NaNO3(aq)", "Ag⁺(aq) + Cl⁻(aq) → AgCl(s)"),
            ("AgNO3 + NaCl -> AgCl + NaNO3", "Ag⁺(aq) + Cl⁻(aq) → AgCl(s)"),
            ("HCl + NaOH -> NaCl + H2O", "H⁺(aq) + OH⁻(aq) → H₂O(l)"),
            ("H2SO4 + NaOH -> Na2SO4 + H2O", "H⁺(aq) + OH⁻(aq) → H₂O(l)"),
            ("BaCl2 + Na2SO4 -> BaSO4 + NaCl", "Ba²⁺(aq) + SO₄²⁻(aq) → BaSO₄(s)"),
            ("Pb(NO3)2 + KI -> PbI2 + KNO3", "Pb²⁺(aq) + 2I⁻(aq) → PbI₂(s)"),
            ("Zn + HCl -> ZnCl2 + H2", "Zn(s) + 2H⁺(aq) → Zn²⁺(aq) + H₂(g)"),
            ("Cu + AgNO3 -> Cu(NO3)2 + Ag", "Cu(s) + 2Ag⁺(aq) → Cu²⁺(aq) + 2Ag(s)"),
            ("CaCO3 + HCl -> CaCl2 + H2O + CO2", "CaCO₃(s) + 2H⁺(aq) → Ca²⁺(aq) + H₂O(l) + CO₂(g)"),
            ("NaHCO3 + HCl -> NaCl + H2O + CO2", "HCO₃⁻(aq) + H⁺(aq) → H₂O(l) + CO₂(g)"),
            ("FeCl3 + NaOH -> Fe(OH)3 + NaCl", "Fe³⁺(aq) + 3OH⁻(aq) → Fe(OH)₃(s)"),
            ("(NH4)2CO3 + CaCl2 -> CaCO3 + NH4Cl", "CO₃²⁻(aq) + Ca²⁺(aq) → CaCO₃(s)"),
            ("Na + H2O -> NaOH + H2", "2Na(s) + 2H₂O(l) → 2Na⁺(aq) + 2OH⁻(aq) + H₂(g)"),
            ("CH3COOH + NaOH -> CH3COONa + H2O", "CH₃COOH(aq) + OH⁻(aq) → CH₃COO⁻(aq) + H₂O(l)"),
            ("Ba(OH)2 + H2SO4 -> BaSO4 + H2O", "Ba²⁺(aq) + 2OH⁻(aq) + 2H⁺(aq) + SO₄²⁻(aq) → BaSO₄(s) + 2H₂O(l)"),
        ] {
            let i = ion(t)
            XCTAssertEqual(i.map { side($0.netLeft) + " → " + side($0.netRight) }, want, t)
        }
        XCTAssertEqual(ion("NaCl + KNO3 -> NaNO3 + KCl")?.noReaction, true)
        for t in ["CH4 + O2 -> CO2 + H2O", "Na + Cl2 -> NaCl", "KClO3 -> KCl + O2", "CaCO3 -> CaO + CO2", "N2 + H2 <=> NH3"] { XCTAssertNil(ion(t), t) }
    }

    func testViews() {
        let m = EquationModel.shared
        func raw(_ t: String, _ v: String) -> [String: String] { ["equation": t, "view": v] }
        XCTAssertEqual(m.choicesFor(m.def("view")!, m.values(["equation": "CH4 + O2 -> CO2 + H2O"])), ["eq_formulas", "eq_structures"])
        XCTAssertEqual(m.paths(raw("AgNO3 + NaCl -> AgCl + NaNO3", "eq_net")).filter { $0.tag == "species" }.compactMap(\.label), ["Ag⁺", "Cl⁻", "AgCl"])
        XCTAssertEqual(m.paths(raw("CH4 + O2 -> CO2 + H2O", "eq_structures")).filter { $0.tag?.hasPrefix("atom:") == true }.count, 13)
        XCTAssertEqual(m.notes(m.values(raw("AgNO3 + NaCl -> AgCl + NaNO3", "eq_net"))), ["EQ_STATES_ASSUMED"])
        XCTAssertEqual(m.notes(m.values(raw("CH4 + O2 -> CO2 + H2O", "eq_net"))), ["EQ_NOT_IONIC"])
    }
}
