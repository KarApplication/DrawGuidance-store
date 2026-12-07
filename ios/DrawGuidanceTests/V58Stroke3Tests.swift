import CryptoKit
import XCTest
@testable import DrawGuidance

/// v58 B1 altyapısı (Android `V58Stroke3Test` ile aynı beklenen değerler): D3 v3 çizgi alanları ve aynı ham gövde,
/// ortak rastgele sayı üreteci, sabitleyici.
final class V58Stroke3Tests: XCTestCase {
    func testRngGivesFixedSequence() {
        XCTAssertEqual(Rng3.seedOf("abc"), 440_920_331)
        XCTAssertEqual(Rng3.seedOf("çizgi-1"), -431_434_746)
        var r = Rng3(Rng3.seedOf("abc"))
        XCTAssertEqual((0..<4).map { _ in r.nextInt() }, [196_718_008, -2_562_721, -1_927_419_866, 859_780_458])
        var z = Rng3(0)
        XCTAssertEqual((0..<3).map { _ in z.nextInt() }, [1_359_758_873, -533_834_434, 2_075_758_394])
        var f = Rng3(12345)
        for e: Float in [0.7769387, 0.3951727, 0.6557702] { XCTAssertEqual(f.nextFloat(), e, accuracy: 1e-6) }
    }

    private func jitterLine(_ n: Int = 80) -> [Float] {
        var out = [Float](repeating: 0, count: n * 2)
        for i in 0..<(n * 2) {
            let k = i / 2
            let fk = Float(k)
            if i % 2 == 0 {
                out[i] = 100 + fk * 5
            } else {
                let sign: Float = k % 2 == 0 ? 1 : -1
                out[i] = 200 + 6 * sin(fk * 2.7) * sign
            }
        }
        return out
    }

    private func spikyLine(_ n: Int = 80) -> [Float] {
        var out = [Float](repeating: 0, count: n * 2)
        for i in 0..<(n * 2) {
            let k = i / 2
            let bump: Float = k % 7 == 3 ? 15 : 0
            out[i] = i % 2 == 0 ? 100 + Float(k) * 5 : 200 + bump
        }
        return out
    }

    private func wobble(_ xy: [Float]) -> Float {
        var sum: Float = 0
        for i in 0..<(xy.count / 2) { sum += abs(xy[2 * i + 1] - 200) }
        return sum / Float(xy.count / 2)
    }

    func testZeroStrengthIsIdentity() {
        let xy = jitterLine()
        XCTAssertEqual(Stabilizer3().run(xy), xy)
    }

    func testEachSettingReducesJitterAndTailCatchesUp() {
        let cases: [(Stabilizer3, [Float])] = [(Stabilizer3(streamline: 0.8), jitterLine()), (Stabilizer3(stabilization: 0.5), jitterLine()),
                                              (Stabilizer3(motion: 0.9), spikyLine())]
        for (s, xy) in cases {
            let out = s.run(xy)
            XCTAssertLessThan(wobble(out), wobble(xy) * 0.7)
            XCTAssertEqual(out[out.count - 2], xy[xy.count - 2], accuracy: 1e-3)
            XCTAssertEqual(out[out.count - 1], xy[xy.count - 1], accuracy: 1e-3)
        }
        func spike(_ e: Float) -> Float {
            let s = Stabilizer3(motion: 1, expression: e)
            for k in 0..<10 { _ = s.push(Float(k) * 5, 200) }
            return s.push(50, 215).1
        }
        XCTAssertEqual(spike(0), 200, accuracy: 1e-3)
        XCTAssertEqual(spike(0.5), 207.5, accuracy: 1e-3)
        XCTAssertEqual(spike(1), 215, accuracy: 1e-3)
    }

    func testStabilizerMatchesAndroid() {
        let s = Stabilizer3(streamline: 0.5, stabilization: 0.2, motion: 0.3, expression: 0.25)
        let pts: [(Float, Float)] = [(0, 0), (10, 4), (20, -3), (30, 5), (40, 0)]
        let out = pts.map { s.push($0.0, $0.1) }
        let expected: [(Float, Float)] = [(0, 0), (2.7, 1.08), (6.228, 0.5112), (10.248659, 0.986364), (14.571506, 1.0109819)]
        for (o, e) in zip(out, expected) { XCTAssertEqual(o.0, e.0, accuracy: 2e-3); XCTAssertEqual(o.1, e.1, accuracy: 2e-3) }
    }

    private func model(v3: Bool) -> Model3D {
        let pts: [Float] = [0, 0, 0, 1, 0.5, 0, 2, 0, 0.25]
        var st = Stroke3("s1", pts, Int32(bitPattern: 0xFF12_3456), 0.05, time: 1_700_000_000_123, widths: [0.5, 1, 0.75], opacity: 0.9,
                         brush: 1, plane: "plane-a", layer: "L1")
        if v3 {
            st.style = "{\"preset\":\"watercolor\"}"
            st.opacities = [0.2, 0.8, 0.4]
            st.colors = [Int32(bitPattern: 0xFF10_2030), Int32(bitPattern: 0xFF40_5060), Int32(bitPattern: 0xFF70_8090)]
            st.facing = Stroke3.FACING_PLANE
            st.sym = "g1"
            st.seed = Rng3.seedOf("s1")
        }
        let plain = Stroke3("s2", [0, 1, 0, 1, 1, 0], Int32(bitPattern: 0xFF00_0000), 0.02)
        return Model3D("m", "M", [], strokes: [st, plain], layers: [Layer3("L1", "Katman 1")])
    }

    private func sha(_ d: Data) -> String { SHA256.hash(data: d).map { String(format: "%02x", $0) }.joined() }

    func testV3FieldsRoundTripAndOldModelsStayV2() throws {
        let old = model(v3: false)
        XCTAssertEqual(Model3DCodec.versionOf(old), 2)
        XCTAssertEqual(Model3DCodec.encode(old)[2], 2)
        XCTAssertEqual(try Model3DCodec.decode(Model3DCodec.encode(old)).strokes, old.strokes)

        let m = model(v3: true)
        let bytes = Model3DCodec.encode(m)
        XCTAssertEqual(bytes[2], 3)
        let back = try Model3DCodec.decode(bytes).strokes
        XCTAssertEqual(back, m.strokes)
        XCTAssertEqual(back[0].style, "{\"preset\":\"watercolor\"}")
        XCTAssertEqual(back[0].facing, Stroke3.FACING_PLANE)
        XCTAssertEqual(back[0].opacityAt(1), 0.9 * 0.8, accuracy: 1e-6)
        XCTAssertEqual(back[0].colorAt(1), Int32(bitPattern: 0xFF40_5060))
        XCTAssertNil(back[1].style)
        // Android aynı ham gövdeyi yazar
        XCTAssertEqual(sha(Model3DCodec.rawBody(m)), "bc6450e66ba87f5388dce38e037ccb4314a4c344577b36b71f19f9d0a206e2ba")
    }

    func testCopyKeepsV3Fields() {
        let s = model(v3: true).strokes[0]
        let moved = s.copy(points: s.points.map { $0 + 1 })
        XCTAssertEqual(moved.style, s.style); XCTAssertEqual(moved.sym, s.sym); XCTAssertEqual(moved.seed, s.seed)
        XCTAssertTrue(moved.hasV3)
    }
}
