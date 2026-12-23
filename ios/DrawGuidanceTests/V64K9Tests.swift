import XCTest
@testable import DrawGuidance

/// v64 K9 (Android `V64K9ChemTest`): hatanın nedeni, yeri ve önerisi; 118 element; sınır 120; stereo işaretleri.
final class V64K9Tests: XCTestCase {
    private func err(_ t: String) -> ChemError { Chem.tryRead(t).1 ?? ChemError(code: .EMPTY, arg: "beklenmedik başarı") }
    private func ok(_ t: String) -> ChemResult? { Chem.tryRead(t).0 }

    func testAllElementsKnown() {
        XCTAssertEqual(Elements.symbols.count, 118)
        for s in ["Hg", "Sn", "Pt", "Xe", "Og", "U"] { XCTAssertNotNil(Elements[s], s) }
        XCTAssertTrue(ok("F[Xe]F")?.warnings.contains(.APPROX_ELEMENT) == true)
    }

    func testStereoIgnored() {
        XCTAssertTrue(ok("N[C@@H](C)C(=O)O")?.warnings.contains(.STEREO_IGNORED) == false) // v64 K13: artık çizilir
        XCTAssertTrue(ok("C/C=C/C")?.warnings.contains(.STEREO_IGNORED) == false)
        XCTAssertFalse(ok("CCO")?.warnings.contains(.STEREO_IGNORED) ?? true)
    }

    func testAtomLimit() {
        XCTAssertNotNil(ok(String(repeating: "C", count: 60)))
        let e = err(String(repeating: "C", count: 130))
        XCTAssertEqual(e.code, .TOO_LARGE); XCTAssertEqual(e.detail, "130/120")
    }

    func testErrorsSayWhereAndSuggest() {
        let cl = err("CL4")
        XCTAssertEqual(cl.code, .UNKNOWN_SYMBOL); XCTAssertEqual(cl.hint, "Cl"); XCTAssertEqual(cl.pos, 0); XCTAssertEqual(cl.end, 2)
        let na = err("CCNa")
        XCTAssertEqual(na.code, .UNSUPPORTED_ELEMENT); XCTAssertEqual(na.hint, "[Na]"); XCTAssertEqual(na.pos, 2); XCTAssertEqual(na.end, 4)
        let xx = err("C[Xq]")
        XCTAssertEqual(xx.code, .UNKNOWN_SYMBOL); XCTAssertEqual(xx.arg, "Xq"); XCTAssertEqual(xx.pos, 2)
        let v = err("C(C)(C)(C)(C)C")
        XCTAssertEqual(v.code, .VALENCE); XCTAssertEqual(v.atom, 0); XCTAssertEqual(v.detail, "5/4")
        XCTAssertEqual(err("etanoll").code, .UNKNOWN_NAME)
        XCTAssertEqual(Elements.suggest("co"), ["Co", "CO"])
        XCTAssertEqual(Elements.suggest("CL"), ["Cl"])
        // Öneri girdideki sorunlu bölümün yerine yazılır
        let pe = ParamError(code: .CHEMISTRY, chem: na)
        XCTAssertEqual(V64Sci.applyHint("CCNa", pe, "[Na]"), "CC[Na]")
    }
}
