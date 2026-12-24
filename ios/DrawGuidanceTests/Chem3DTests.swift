import XCTest
@testable import DrawGuidance

/// v64 K13 (kimya Madde 4) formülden 3B model ve kristal örgüleri (Android `Chem3DTest`), element adları.
final class Chem3DTests: XCTestCase {
    private func mol(_ s: String) -> Molecule { Chem.tryRead(s).0!.mol.explicitH() }
    private func angle(_ p: [Embed3D.V], _ a: Int, _ c: Int, _ b: Int) -> Double { acos(min(max((p[a] - p[c]).norm().dot((p[b] - p[c]).norm()), -1), 1)) * 180 / .pi }
    private func torsion(_ p: [Embed3D.V], _ a: Int, _ b: Int, _ c: Int, _ d: Int) -> Double {
        let x = p[c] - p[b], u = (p[a] - p[b]).cross(x).norm(), w = (p[d] - p[c]).cross(x).norm()
        return acos(min(max(u.dot(w), -1), 1)) * 180 / .pi
    }

    func testCyclohexane() {
        let m = mol("C1CCCCC1"), r = m.rings()[0], chair = Embed3D.embedFull(m)
        for i in 0..<6 {
            XCTAssertEqual(angle(chair, r[i], r[(i + 1) % 6], r[(i + 2) % 6]), 109.5, accuracy: 3)
            XCTAssertEqual(torsion(chair, r[i], r[(i + 1) % 6], r[(i + 2) % 6], r[(i + 3) % 6]), 55, accuracy: 6)
        }
        let boat = Embed3D.embedFull(m, boat: true)
        let t = (0..<6).map { torsion(boat, r[$0], r[($0 + 1) % 6], r[($0 + 2) % 6], r[($0 + 3) % 6]) }.sorted()
        XCTAssertTrue(t[1] < 12 && t[2] > 40, "\(t)")
    }

    func testItems() {
        for v in Chem3D.views {
            let m = Catalog3D.byId(Catalog3D.PREFIX + Chem3D.molId(v, "H2O"))!.build()
            XCTAssertTrue(m.parts.contains { $0.name == "Oksijen" }); XCTAssertEqual(m.parts.contains { $0.name == "Bağlar" }, v == Chem3D.BALL)
        }
        XCTAssertNil(Catalog3D.byId("mol:ball:Xx9")); XCTAssertNil(Catalog3D.byId("mol:foo:H2O")); XCTAssertNil(Catalog3D.byId("lat:yok:ball:1"))
        for l in Chem3D.lattices { for v in [Chem3D.BALL, Chem3D.FILL] { for n in 1...3 { XCTAssertFalse(Catalog3D.byId(Chem3D.latId(l.kind, v, n))!.build().parts.isEmpty) } } }
    }

    func testElementNames() {
        for (n, z) in [("sodyum", 11), ("Sodium", 11), ("натрий", 11), ("钠", 11), ("ナトリウム", 11), ("나트륨", 11), ("صوديوم", 11), ("सोडियम", 11), ("tungsten", 74), ("oganesson", 118)] { XCTAssertEqual(PeriodicTable.find(n)?.z, z, n) }
        for e in PeriodicTable.all { for l in ["en", "ar", "hi", "ja", "kk", "ko", "ru", "zh"] { XCTAssertEqual(ElementNames.name(e.symbol, l).flatMap { PeriodicTable.find($0)?.z }, e.z, "\(e.symbol) \(l)") } }
    }

    func testDump() throws {
        guard let path = ProcessInfo.processInfo.environment["CHEM3D_DUMP"], let src = try? String(contentsOfFile: "/tmp/pv/chem3d.txt", encoding: .utf8) else { return }
        var ids: [String] = []
        for l in src.split(separator: "\n") { let i = String(l.split(separator: "|")[0]); if ids.last != i { ids.append(i) } }
        var o = ""
        for id in ids { for p in Catalog3D.byId(id)!.build().parts {
            o += "\(id)|\(p.name)|\(String(UInt32(bitPattern: p.material.color), radix: 16))|\(p.mesh.faceCount)|"
            for k in stride(from: 0, to: p.mesh.vertexCount, by: 97) { let v = p.position + p.mesh.vertex(k); o += String(format: "%.3f,%.3f,%.3f ", v.x, v.y, v.z) }
            o += "\n"
        } }
        try o.write(toFile: path, atomically: true, encoding: .utf8)
    }
}
