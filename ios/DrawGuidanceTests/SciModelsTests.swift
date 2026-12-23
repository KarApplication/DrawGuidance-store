import XCTest
@testable import DrawGuidance

/// v64 K13 yeni parametreli fen şekilleri (Android `SciModelsTest`). SCI_DUMP verilirse karşılaştırma dökümü yazılır.
final class SciModelsTests: XCTestCase {
    /// `d` varsayılan değerlerde gizliyse onu gösteren seçenek.
    private func reveal(_ m: ParamModel, _ d: ParamDef) -> [String: String] {
        if m.shown(d, m.values(nil)) { return [:] }
        for e in m.defs where e.key != d.key { for c in e.choices where m.shown(d, m.values([e.key: c])) { return [e.key: c] } }
        return [:]
    }

    private func cases(_ m: ParamModel) -> [[String: String]] {
        var out: [[String: String]] = [[:]]
        for d in m.defs { let r = reveal(m, d); if d.kind == .TEXT { out += d.choices.map { c in r.merging([d.key: c]) { $1 } } } else { out += [d.min, d.min + (d.max - d.min) * 0.37, d.max].map { x in r.merging([d.key: "\(x)"]) { $1 } } } }
        let opts = Set(m.defs.filter { !$0.choices.isEmpty }.map(\.key))
        for c in out where c.keys.allSatisfy({ opts.contains($0) }) { if let p = m.motionPeriod(m.values(c)) { for q in [0.13, 0.62] { out.append(c.merging([ParamValues.TIME: "\(p * q)"]) { $1 }) } } }
        return out
    }

    func testRegisteredAndNamed() {
        XCTAssertEqual(Set(SCI_MODELS.map(\.id)).count, SCI_MODELS.count)
        for m in SCI_MODELS { XCTAssertNotNil(ParamShapes.model(m.id)); for d in m.defs { for c in d.choices { XCTAssertNotNil(SciChoices.names[c], c) } } }
    }

    func testDrawingsAreFiniteAndInsideTheBox() {
        for m in SCI_MODELS { for c in cases(m) { for p in m.paths(c) { for q in p.points where !(q.x >= -0.04 && q.x <= 1.04 && q.y >= -0.04 && q.y <= 1.04) { XCTFail("\(m.id) \(c) \(p.tag ?? p.label ?? "") \(q)"); break } } } }
    }

    func testDump() throws {
        guard let path = ProcessInfo.processInfo.environment["SCI_DUMP"] else { return }
        FileManager.default.createFile(atPath: path, contents: nil); let out = try FileHandle(forWritingTo: URL(fileURLWithPath: path)); defer { try? out.close() }
        for m in SCI_MODELS { var o = ""; for (i, c) in cases(m).enumerated() {
            let v = m.values(c), dv = m.derivedValues(c)
            o += "\(m.id)|\(i)|[\(m.steps(v).joined(separator: ", "))]|[\(m.notes(v).joined(separator: ", "))]|[\(m.derived.map { ParamModel.num(dv[$0.symbol]!, 3) }.joined(separator: ", "))]\n"
            for p in m.paths(c) { o += "\(m.id)|\(i)|\(p.tag ?? "")|\(p.label ?? "")|\(p.fill ?? "")|" + p.points.enumerated().filter { p.points.count < 25 || $0.offset % 4 == 0 }.map { String(format: "%.3f,%.3f", $0.element.x, $0.element.y) }.joined(separator: " ") + "\n" }
        }; out.write(Data(o.utf8)) }
    }
}
