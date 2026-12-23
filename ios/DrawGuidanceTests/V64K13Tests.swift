import XCTest
@testable import DrawGuidance

/// v64 K13 (Android `V64K13IsomerTest`): 9 dilde molekül adları ve "Başka yapı" (izomerler).
final class V64K13Tests: XCTestCase {
    override func tearDown() { MoleculeNames.language = "tr" }

    private func list(_ f: String) -> [Isomers.Entry] { Isomers.of(Chem.tryRead(f).0!.mol) }

    func testSmilesRoundTrip() {
        for k in KnownMolecules.all { XCTAssertEqual(Chem.readSmiles(SmilesWriter.write(k.molecule()))?.mol.signature(), k.signature, k.name) }
    }

    func testIsomerCounts() {
        for (f, n) in [("C3H8", 1), ("C4H10", 2), ("C5H12", 3), ("C6H14", 5), ("C7H16", 9), ("C8H18", 18), ("C4H10O", 7), ("C2H6O", 2)] {
            XCTAssertEqual(list(f).count, n, f)
        }
        // Android ile aynı sıra ve yazım
        XCTAssertEqual(list("C4H10O").map(\.smiles), ["CCCCO", "CCOCC", "CC(C)CO", "CC(CC)O", "COCCC", "CC(OC)C", "CC(C)(C)O"])
        XCTAssertEqual(list("C5H10").prefix(5).map(\.smiles), ["CCCC=C", "CC(C)C=C", "CC(CC)=C", "CC=CCC", "C1CCCC1"])
        XCTAssertTrue(list("NaCl").isEmpty)
    }

    func testChosenStructure() {
        let m = Molecules.any2d
        let raw = ["formula": "C4H10O"]
        let v = m.variants(raw)!
        let ether = m.withText(raw, v.key, v.items[1].text)
        XCTAssertEqual(m.variants(ether)?.current, 1)
        XCTAssertTrue(m.label(m.values(ether))[1].hasPrefix("dietil eter"))
        if case .ok(let next) = m.apply(ether, "C2H6O") { XCTAssertNil(next[v.key]) } else { XCTFail() }
        XCTAssertNil(m.variants(["formula": "etanol"]))
    }

    func testNamesInNineLanguages() {
        for k in KnownMolecules.all { for n in MoleculeNames.all(k) { XCTAssertEqual(KnownMolecules.byName(n)?.name, k.name, n) } }
        for (n, tr) in [("水", "su"), ("вода", "su"), ("에탄올", "etanol"), ("エタノール", "etanol"), ("إيثانول", "etanol"), ("एथेनॉल", "etanol"), ("сірке қышқылы", "asetik asit")] {
            XCTAssertEqual(Chem.tryRead(n).0?.known?.name, tr, n)
        }
        MoleculeNames.language = "ru"
        XCTAssertTrue(Molecules.any2d.label(Molecules.any2d.values(["formula": "C2H6O"]))[1].hasPrefix("этанол"))
        XCTAssertEqual(Chem.tryRead("этанал").1?.code, .UNKNOWN_NAME)
        MoleculeNames.language = "ja"
        XCTAssertEqual(Chem.tryRead("エタノル").1?.code, .UNKNOWN_NAME)
    }
}
