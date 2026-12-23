import XCTest
@testable import DrawGuidance

/// v64 K11 (Android `V64K11ChemTest`): bilinen molekül tablosu (Madde 7).
final class V64K11Tests: XCTestCase {
    func testEveryKnownMoleculeIsValidAndUnique() {
        XCTAssertGreaterThanOrEqual(KnownMolecules.all.count, 139)
        for k in KnownMolecules.all { XCTAssertNotNil(Chem.tryRead(k.smiles).0, k.name) }
        let groups = Dictionary(grouping: KnownMolecules.all, by: { $0.signature }).filter { $0.value.count > 1 }
        XCTAssertTrue(groups.isEmpty, groups.values.map { $0.map(\.name) }.description)
    }

    func testNamesFindThem() {
        for name in ["lösin", "adenin", "kafein", "aspirin", "paracetamol", "sükroz", "tryptophan"] {
            XCTAssertNotNil(Chem.tryRead(name).0, name)
        }
        XCTAssertEqual(Chem.tryRead("CN1C=NC2=C1C(=O)N(C)C(=O)N2C").0?.known?.name, "kafein")
    }
}
