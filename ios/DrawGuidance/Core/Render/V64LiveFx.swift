import CoreGraphics
import Foundation

/// v64 K19 canlı raster efektleri (Android `V64LiveFx`): eleman efektsiz çizilip resme dönüştürülür, efektler sırayla
/// uygulanır, sonuç `CanvasImageCache`'te ("fx:" anahtarıyla) tutulur. Ana iş parçacığında hesaplanmaz: sonuç gelene kadar
/// eleman efektsiz görünür; arka plan çizimlerinde (dışa aktarma) hemen hesaplanır.
enum V64LiveFx {
    private static let pad: CGFloat = 32
    static let maxSide: CGFloat = 1600
    private static let lock = NSLock()
    private static var rects: [String: CGRect] = [:]
    private static var pending = Set<String>()
    private static let queue = DispatchQueue(label: "dg.livefx", qos: .utility)

    static func key(_ s: Stroke) -> String {
        var p = RasterFxOps.plain(s); p.id = ""; p.order = 0; p.layerId = nil
        var h = Hasher(); h.combine(String(describing: p)); h.combine(s.style2?.rasterFx ?? [])
        return "fx:\(h.finalize())"
    }

    static func cached(_ s: Stroke) -> (CGImage, CGRect)? {
        let k = key(s)
        lock.lock(); let r = rects[k]; lock.unlock()
        guard let r, CanvasImageCache.contains(k), let img = CanvasImageCache.get(k) else { return nil }
        return (img, r)
    }

    static func request(_ s: Stroke) {
        let k = key(s)
        lock.lock(); let fresh = pending.insert(k).inserted; lock.unlock()
        guard fresh else { return }
        queue.async {
            _ = compute(s, k)
            lock.lock(); pending.remove(k); lock.unlock()
        }
    }

    static func now(_ s: Stroke) -> (CGImage, CGRect)? { cached(s) ?? compute(s, key(s)) }

    @discardableResult
    private static func compute(_ s: Stroke, _ k: String) -> (CGImage, CGRect)? {
        let fx = s.style2?.rasterFx ?? []
        guard !fx.isEmpty else { return nil }
        let plain = RasterFxOps.plain(s)
        guard let b = StrokeRenderer.paintBounds(plain) else { return nil }
        let p = pad + 0.15 * max(b.width, b.height)
        let r = b.insetBy(dx: -p, dy: -p)
        let scale = min(1, maxSide / max(r.width, r.height))
        let w = max(1, Int((r.width * scale).rounded(.up))), h = max(1, Int((r.height * scale).rounded(.up)))
        let img = Bitmaps.draw(w, h) { g in
            g.scaleBy(x: scale, y: scale)
            g.translateBy(x: -r.minX, y: -r.minY)
            StrokeRenderer.drawStroke(g, plain)
        }
        var cur = FxImage(w, h, HarmonyRenderer.argbPixels(img, w, h))
        for f in fx where V64Effects.find(f.id) != nil { cur = V64Effects.apply(f.id, cur, f.values) }
        let out = Bitmaps.image(argb: cur.px, cur.w, cur.h)
        lock.lock(); rects[k] = r; lock.unlock()
        CanvasImageCache.put(k, out)
        return (out, r)
    }
}
