import XCTest
@testable import DrawGuidance

/// v59 K14e 2B çift fırça ve kişisel fırça kütüphanesi (Android `V59K14eBrushTest` ile aynı beklentiler).
final class V59K14eTests: XCTestCase {
    private let line = (0..<11).map { StrokePoint(Float($0) * 10, 0) }

    func testDualStamps() {
        let spec = DualBrush(shape: .ROUND, size: 0.5, spacing: 0.5, scatter: 0, count: 1, sizeJitter: 0)
        let a = DualBrush.stamps(line, 20, spec, DualBrush.seedOf("s1"))
        XCTAssertEqual(a.count, 21)
        XCTAssertTrue(a.allSatisfy { abs($0.y) < 1e-4 && abs($0.r - 5) < 1e-4 })
        XCTAssertEqual(a, DualBrush.stamps(line, 20, spec, DualBrush.seedOf("s1")))
        XCTAssertNotEqual(a.map(\.angle), DualBrush.stamps(line, 20, spec, DualBrush.seedOf("s2")).map(\.angle))
        var sc = spec; sc.scatter = 1; sc.count = 3
        let s = DualBrush.stamps(line, 20, sc, 7)
        XCTAssertEqual(s.count, 63)
        XCTAssertTrue(s.allSatisfy { abs($0.y) <= 10.001 })
        XCTAssertEqual(DualBrush.stamps([StrokePoint(3, 4)], 20, spec, 1).count, 1)
        XCTAssertTrue(DualBrush.stamps([], 20, spec, 1).isEmpty)
    }

    func testKnownSequenceMatchesAndroid() {
        let s = DualBrush.stamps(line, 20, DualBrush(), 12345)
        XCTAssertEqual(s.count, 34)
        let f = s[0]
        XCTAssertEqual([f.x, f.y, f.r, f.angle].map { Int(($0 * 100).rounded()) }, [16, 222, 402, 16391])
        let c = DualBrush.circles(DualBrush.Stamp(x: 0, y: 0, r: 10, angle: 90), .CLOUD)
        XCTAssertEqual(c.count, 3)
        XCTAssertEqual(c[0][0], -1, accuracy: 1e-4); XCTAssertEqual(c[0][1], -4, accuracy: 1e-4); XCTAssertEqual(c[0][2], 5.5, accuracy: 1e-4)
        XCTAssertEqual(DualBrush(size: 9, spacing: 0, scatter: 9, count: 9, sizeJitter: 9).normalized(),
                       DualBrush(size: 2, spacing: 0.05, scatter: 1.5, count: 4, sizeJitter: 1))
        // Kayıt biçimi: Kotlin ile aynı anahtarlar, varsayılanlar yazılmaz
        let p = BrushParams(dual: DualBrush(scatter: 1))
        let json = String(data: try! JSONEncoder().encode(p), encoding: .utf8)!
        XCTAssertTrue(json.contains("\"dual\":{\"scatter\":1}"), json)
        XCTAssertEqual(try! JSONDecoder().decode(BrushParams.self, from: json.data(using: .utf8)!).dual?.scatter, 1)
    }

    func testTuningCarriesDual() {
        var t = BrushTuning(); t.dual = DualBrush(size: 9)
        XCTAssertEqual(t.params(.MARKER)?.dual?.size, 2)
        XCTAssertNil(t.params(.ERASER)?.dual)
        XCTAssertNil(BrushTuning().params(.MARKER))
    }

    func testPersonalLibrary() {
        let a = PersonalBrushes2D.Brush(id: "a", name: "Gölge kalemi", base: .PENCIL, size: 12, params: BrushParams(dual: DualBrush()))
        let b = PersonalBrushes2D.Brush(id: "b", name: "Islak mürekkep", base: .INK_PEN, size: 6)
        var list = PersonalBrushes2D.add([], a)
        list = PersonalBrushes2D.add(list, b)
        XCTAssertEqual(list.map(\.id), ["b", "a"])
        var c = a; c.id = "c"; c.name = "gölge KALEMİ"
        list = PersonalBrushes2D.add(list, c)
        XCTAssertEqual(list.map(\.id), ["c", "b"])
        XCTAssertEqual(PersonalBrushes2D.decode(PersonalBrushes2D.encode(list)), list)
        // Varsayılan fırçadan türeyen kayıt da okunur (önceden bütün kütüphane boş geliyordu)
        let f = [PersonalBrushes2D.Brush(id: "f", name: "Düz", base: .fallback, size: 3)]
        XCTAssertEqual(PersonalBrushes2D.decode(PersonalBrushes2D.encode(f)), f)
        XCTAssertEqual(PersonalBrushes2D.decode(#"[{"id":"f","name":"Düz","size":3}]"#), f)
        XCTAssertEqual(PersonalBrushes2D.remove(list, "c").map(\.id), ["b"])
        XCTAssertEqual(PersonalBrushes2D.rename(list, "b", "  Yeni ")[1].name, "Yeni")
        XCTAssertEqual(PersonalBrushes2D.cleanName("   ", "Fırça"), "Fırça")
        XCTAssertTrue(PersonalBrushes2D.decode("bozuk").isEmpty)
        XCTAssertTrue(PersonalBrushes2D.matches("Islak Mürekkep", "murek"))
        XCTAssertTrue(PersonalBrushes2D.matches("Işık", "isik"))
        XCTAssertTrue(PersonalBrushes2D.matches("İnce uç", "ince"))
        XCTAssertFalse(PersonalBrushes2D.matches("Marker", "kalem"))
        // Android'in yazdığı kayıt okunur
        let kotlin = #"[{"id":"x","name":"K","base":"MARKER","size":20.0,"params":{"dual":{"shape":"CLOUD"}}}]"#
        let k = PersonalBrushes2D.decode(kotlin)
        XCTAssertEqual(k.first?.base, .MARKER)
        XCTAssertEqual(k.first?.params?.dual?.shape, .CLOUD)
    }
}
