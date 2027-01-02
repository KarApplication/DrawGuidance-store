import CoreGraphics
import UIKit
import XCTest
@testable import DrawGuidance

/// v68 performans planı (O14, U11): Android'in ürettiği ortak sahneler (`Fixtures/perf/*.bin`, `SceneExportTest`) iOS'ta
/// çizilir ve performans işlerinden önceki görüntülerle (`Fixtures/golden/*.png`) karşılaştırılır. Görüntü yoksa test
/// yeni görüntüyü sonuca ekler ("golden-<ad>.png") ve geçer: taban böyle alınır.
final class PerfGoldenTests: XCTestCase {
    struct Scene { let name: String; let width: CGFloat; let height: CGFloat; let pages: [[Stroke]]; let layers: [Layer] }

    static func scene(_ name: String) throws -> Scene {
        let bundle = Bundle(for: PerfGoldenTests.self)
        let index = try XCTUnwrap(bundle.url(forResource: "index", withExtension: "tsv", subdirectory: "Fixtures/perf"))
        let row = try XCTUnwrap(String(contentsOf: index, encoding: .utf8).split(separator: "\n").map { $0.split(separator: "\t") }.first { $0[0] == name })
        let bin = try XCTUnwrap(bundle.url(forResource: name, withExtension: "bin", subdirectory: "Fixtures/perf"))
        let doc = try ContentCodec.decodeDocument(Data(contentsOf: bin))
        return Scene(name: name, width: CGFloat(Int(row[1])!), height: CGFloat(Int(row[2])!), pages: doc.pages, layers: doc.layers)
    }

    /// Android `renderViewportCache` gibi: saydam zemine, kaydırma ve ölçekle.
    static func render(_ strokes: [Stroke], _ w: Int, _ h: Int, scale: CGFloat, layers: [Layer], offset: CGPoint = .zero) -> CGImage {
        Bitmaps.draw(w, h) { g in
            g.clip(to: CGRect(x: 0, y: 0, width: w, height: h))
            g.translateBy(x: offset.x, y: offset.y)
            g.scaleBy(x: scale, y: scale)
            g.beginTransparencyLayer(auxiliaryInfo: nil)
            StrokeRenderer.drawStrokeList(g, strokes, layers: layers)
            g.endTransparencyLayer()
        }
    }

    private func pixels(_ img: CGImage) -> [UInt8] {
        var px = [UInt8](repeating: 0, count: img.width * img.height * 4)
        px.withUnsafeMutableBytes { p in
            let c = CGContext(data: p.baseAddress, width: img.width, height: img.height, bitsPerComponent: 8, bytesPerRow: img.width * 4,
                              space: Bitmaps.space, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
            c.setBlendMode(.copy)
            c.draw(img, in: CGRect(x: 0, y: 0, width: img.width, height: img.height))
        }
        return px
    }

    private func attach(_ name: String, _ img: CGImage) {
        let a = XCTAttachment(data: UIImage(cgImage: img).pngData()!, uniformTypeIdentifier: "public.png")
        a.name = name; a.lifetime = .keepAlways
        add(a)
    }

    private func check(_ name: String, _ img: CGImage, mean maxMean: Double = 0.35, outliers maxOut: Double = 0.004) throws {
        guard let url = Bundle(for: Self.self).url(forResource: name, withExtension: "png", subdirectory: "Fixtures/golden"),
              let expected = UIImage(contentsOfFile: url.path)?.cgImage else {
            attach("golden-\(name).png", img)
            print("DGPERF ALTIN \(name) yok: yeni görüntü eklendi")
            return
        }
        XCTAssertEqual(expected.width, img.width); XCTAssertEqual(expected.height, img.height)
        guard expected.width == img.width, expected.height == img.height else { return }
        let a = pixels(expected), b = pixels(img)
        var sum = 0, out = 0
        for i in 0..<(a.count / 4) {
            var worst = 0
            for k in 0..<4 { let d = abs(Int(a[i * 4 + k]) - Int(b[i * 4 + k])); sum += d; worst = max(worst, d) }
            if worst > 12 { out += 1 }
        }
        let mean = Double(sum) / Double(a.count), ratio = Double(out) / Double(a.count / 4)
        print("DGPERF ALTIN \(name) ortalama=\(mean) aykırı=\(ratio)")
        if mean > maxMean || ratio > maxOut { attach("fark-\(name).png", img) }
        XCTAssertLessThanOrEqual(mean, maxMean, name)
        XCTAssertLessThanOrEqual(ratio, maxOut, name)
    }

    private func fit(_ name: String, side: CGFloat, page: Int = 0) throws -> CGImage {
        let s = try Self.scene(name)
        let k = side / max(s.width, s.height)
        return Self.render(s.pages[page], Int(s.width * k), Int(s.height * k), scale: k, layers: s.layers)
    }

    func testCompose() throws {
        try check("compose-1x", fit("compose", side: 800))
        try check("compose-025x", fit("compose", side: 200))
        let s = try Self.scene("compose")
        try check("compose-3x", Self.render(s.pages[0], 600, 600, scale: 3, layers: s.layers, offset: CGPoint(x: -1250, y: -1700)))
        try check("compose-mask-3x", Self.render(s.pages[0], 600, 600, scale: 3, layers: s.layers, offset: CGPoint(x: -180, y: -300)))
    }

    func testScenes() throws {
        try check("s1", fit("S1", side: 700))
        try check("s4", fit("S4", side: 700))
        try check("s8", fit("S8", side: 700))
        try check("s10", fit("S10", side: 500))
        try check("raster", fit("R", side: 600))
    }

    func testComic() throws {
        try check("s3-p1", fit("S3", side: 800, page: 0))
        try check("s3-p2", fit("S3", side: 800, page: 1))
    }

    /// Canlı efektler arka planda (ana iş parçacığı dışında) hemen hesaplanır.
    func testEffects() async throws {
        let s2 = try await Task.detached { try self.fit("S2", side: 700) }.value
        try check("s2", s2)
        let s9 = try await Task.detached { try self.fit("S9", side: 700) }.value
        try check("s9", s9)
    }

    /// Ölçüm (iPhone 8 ekranı, 2×): CI günlüğünde "DGPERF OLCUM" satırları. Aynı makinede önce/sonra karşılaştırması içindir.
    func testBench() async throws {
        for name in ["compose", "S1", "S3", "S4", "S8", "S10", "R", "S2", "S9"] {
            let s = try Self.scene(name)
            let k = min(750 / s.width, 1334 / s.height)
            func run(_ strokes: [Stroke], _ zoom: CGFloat = 1) async -> Double {
                await Task.detached {
                    let t = CFAbsoluteTimeGetCurrent()
                    _ = Self.render(strokes, 750, 1334, scale: k * zoom, layers: s.layers)
                    return (CFAbsoluteTimeGetCurrent() - t) * 1000
                }.value
            }
            let first = await run(s.pages[0])
            let again = min(await run(s.pages[0]), await run(s.pages[0]))
            let zoom = await run(s.pages[0], 4)
            print(String(format: "DGPERF OLCUM\t%@\tilk %.1f\tbaştan %.1f\tyakın %.1f", name, first, again, zoom))
        }
        let fx = try Self.scene("S2").pages[0]
        let t = CFAbsoluteTimeGetCurrent()
        for s in fx { _ = V64LiveFx.key(s) }
        print(String(format: "DGPERF OLCUM\tS2\tefekt anahtarı ×%d %.2f", fx.count, (CFAbsoluteTimeGetCurrent() - t) * 1000))
    }
}
