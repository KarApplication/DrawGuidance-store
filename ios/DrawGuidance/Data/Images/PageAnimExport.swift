import CoreGraphics
import Foundation

/// v64 K13 (fen planı F7) not sayfasının GIF/MP4 yazıcısı (Android `PageAnimExport`): canlandırılan bütün şekiller aynı anda, her
/// biri kendi ayarıyla oynar; gerisi sabittir. `SmartGif` (sayfaya özel palet, kare farkı), MP4'te harekete göre bit hızı;
/// hedef boyut verilirse kenar ve kare hızı iner.
enum PageAnimExport {
    struct Options {
        var format: TimeLapse.Format = .GIF
        var side = 480, fps = 15
        /// 0: otomatik (en uzun canlandırmanın bir turu).
        var seconds = 0
        var loop = true
        /// Yalnız GIF.
        var transparent = false
        var quality: PageAnim.Quality = .BALANCED
        var targetMb = 0
        /// Yalnız bu bölge (tuval biriminde); nil: bütün sayfa.
        var crop: FRect?
        var pages = [0]
        /// Birden çok sayfa tek dosyada art arda; false: her sayfa ayrı dosya.
        var joined = true
        /// Canlandırılan şekiller (sayfa sırası → ayarlar).
        var items: [Int: [PageAnim.Item]] = [:]
        var fileName = ""
    }

    struct Estimate: Equatable { let bytes: Int, width: Int, height: Int, seconds: Double, side: Int, fps: Int }

    /// `before`: aynı kareler küçültmesiz yazılsaydı yaklaşık boyut. `fits` false: en küçük ayar bile hedefe sığmadı.
    struct Result: Equatable { let files: [URL], bytes: Int, before: Int, side: Int, fps: Int, fits: Bool, width: Int, height: Int }

    /// Bir dosyaya girecek sayfaların karelerini çizer.
    private final class Source {
        let exporter: ImageExporter, canvas: CanvasUi, o: Options, pages: [Int], fps: Int
        let box: FRect, cw: Float, ch: Float, w: Int, h: Int
        private let counts: [Int]
        let frames: Int, seconds: Double
        private var lastPage = -1, lastRaws: [String: [String: String]] = [:], last: [UInt32]?

        init(_ exporter: ImageExporter, _ canvas: CanvasUi, _ o: Options, _ pages: [Int], _ side: Int, _ fps: Int) {
            self.exporter = exporter; self.canvas = canvas; self.o = o; self.pages = pages; self.fps = fps
            box = o.crop ?? FRect(0, 0, Float(canvas.width), Float(canvas.height))
            cw = max(box.right - box.left, 1); ch = max(box.bottom - box.top, 1)
            (w, h) = PageAnim.size(Double(cw), Double(ch), side)
            let secs = pages.map { PageAnim.seconds(o.items[$0] ?? [], o.seconds) }
            counts = secs.map { PageAnim.frames($0, fps) }
            frames = counts.reduce(0, +); seconds = secs.reduce(0, +)
        }

        func pixels(_ index: Int) -> [UInt32] {
            var i = index, p = 0
            while p < counts.count - 1 && i >= counts[p] { i -= counts[p]; p += 1 }
            let page = pages[p], t = Double(i) / Double(fps)
            var raws: [String: [String: String]] = [:]
            for it in o.items[page] ?? [] where it.include { raws[it.id] = PageAnim.raw(it, t) }
            if let last, page == lastPage, raws == lastRaws { return last } // değişmeyen kare yeniden çizilmez
            let source = page < canvas.pages.count ? canvas.pages[page] : canvas.strokes
            let strokes = source.map { s -> Stroke in
                guard let raw = raws[s.id], let spec = s.shape else { return s }
                return ShapeFactory.rebuild(s, style: spec.style, graph: spec.graph, params: raw) ?? s
            }
            let px = render(page, strokes)
            last = px; lastPage = page; lastRaws = raws
            return px
        }

        private func render(_ page: Int, _ strokes: [Stroke]) -> [UInt32] {
            var doc = canvas
            if page < doc.pages.count { doc.pages[page] = strokes } else { doc.pages.append(strokes) }
            doc.currentPage = page
            let clear = o.transparent && o.format == .GIF
            var img = exporter.render(doc, scale: Float(w) / cw, includeGuides: false, page: page, background: clear ? 0 : nil, decor: !clear)
            if o.crop != nil {
                let k = CGFloat(img.width) / CGFloat(max(canvas.width, 1))
                let r = CGRect(x: CGFloat(box.left) * k, y: CGFloat(box.top) * k, width: CGFloat(cw) * k, height: CGFloat(ch) * k).integral
                img = img.cropping(to: r.intersection(CGRect(x: 0, y: 0, width: img.width, height: img.height))) ?? img
            }
            return HarmonyRenderer.argbPixels(img, w, h)
        }
    }

    private static func gif(_ s: Source) -> SmartGif { SmartGif(s.w, s.h, fps: s.fps, colors: s.o.quality.colors, loop: s.o.loop, transparent: s.o.transparent) }
    private static func spots(_ n: Int, _ k: Int) -> [Int] { Array(Set((0..<k).map { (n - 1) * $0 / max(k - 1, 1) })).sorted() }

    /// Birkaç kare çiftinden boyut, küçültmesiz boyut ve hareketli piksel oranı.
    private static func measure(_ s: Source) -> (bytes: Int, before: Int, motion: Double) {
        let pairs = spots(s.frames, 4).map { (s.pixels($0), s.pixels(min($0 + 1, s.frames - 1))) }
        var motion = 0.0
        for (a, b) in pairs { var n = 0; for i in a.indices where a[i] != b[i] { n += 1 }; motion += Double(n) / Double(a.count) / Double(pairs.count) }
        if s.o.format == .MP4 {
            let rate = PageAnim.bitrate(s.w, s.h, s.fps, s.o.quality, motion: motion, seconds: s.seconds, targetMb: s.o.targetMb)
            return (Int(Double(rate) / 8 * s.seconds), Int(Double(s.w * s.h) * 4 / 8 * s.seconds), motion)
        }
        let g = gif(s)
        for (a, b) in pairs { g.sample(a); g.sample(b) }
        var first = 0, moving = 0
        for (i, (a, b)) in pairs.enumerated() { g.add(a); if i == 0 { first = g.lastBytes }; g.add(b); moving += g.lastBytes }
        let old = GifWriter(s.w, s.h)
        old.addFrame(pairs[0].0)
        return (first + 800 + moving / pairs.count * (s.frames - 1), old.finish().count * s.frames, motion)
    }

    private static func groups(_ o: Options) -> [[Int]] { o.joined || o.pages.count < 2 ? [o.pages] : o.pages.map { [$0] } }
    private static func sides(_ o: Options) -> [Int] { o.format == .GIF ? PageAnim.GIF_SIDES : PageAnim.MP4_SIDES + [480] }

    static func estimate(_ exporter: ImageExporter, _ canvas: CanvasUi, _ o: Options, cancelled: () -> Bool = { false }) -> Estimate? {
        var side = o.side, fps = o.fps, total = 0, secs = 0.0, size = (0, 0)
        for _ in 0..<3 {
            total = 0; secs = 0
            for g in groups(o) {
                if cancelled() { return nil }
                let s = Source(exporter, canvas, o, g, side, fps)
                total = max(total, measure(s).bytes); secs += s.seconds; size = (s.w, s.h)
            }
            let n = PageAnim.fit(total, o.targetMb, side, fps, sides(o))
            if n == (side, fps) { break }
            (side, fps) = n
        }
        return Estimate(bytes: total, width: size.0, height: size.1, seconds: secs, side: side, fps: fps)
    }

    /// Dosyalar geçici klasörde oluşur. Vazgeçilirse nil. Hedefe sığmazsa daha küçük ayarla (en çok 4 kez) yeniden yazılır.
    static func encode(_ exporter: ImageExporter, _ canvas: CanvasUi, _ o: Options, progress: (Float) -> Void = { _ in }, cancelled: () -> Bool = { false }) -> Result? {
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("pageanim", isDirectory: true)
        try? FileManager.default.removeItem(at: dir)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let base = ImageExporter.safeName(o.fileName.isBlank ? ImageExporter.defaultFileName(canvas.name) : o.fileName)
        let list = groups(o)
        var files: [URL] = [], bytes = 0, before = 0, side = o.side, fps = o.fps, fits = true
        for (gi, g) in list.enumerated() {
            let out = dir.appendingPathComponent(base + (list.count > 1 ? "-\(g[0] + 1)" : "") + "." + o.format.ext)
            var tries = 0
            while true {
                let s = Source(exporter, canvas, o, g, side, fps), m = measure(s)
                if cancelled() { return nil }
                // tahmin bile sığmıyorsa boşuna yazılmaz
                let pre = PageAnim.fit(m.bytes, o.targetMb, side, fps, sides(o))
                if tries < 3 && pre != (side, fps) { (side, fps) = pre; tries += 1; continue }
                guard write(out, s, m.motion, { progress((Float(gi) + $0) / Float(list.count)) }, cancelled) else {
                    try? FileManager.default.removeItem(at: dir)
                    return nil
                }
                let next = PageAnim.fit(length(out), o.targetMb, side, fps, sides(o))
                tries += 1
                if next == (side, fps) || tries > 4 { before += m.before; break }
                (side, fps) = next
            }
            if o.targetMb > 0 && length(out) > o.targetMb * 1_000_000 { fits = false }
            files.append(out); bytes += length(out)
        }
        progress(1)
        let size = Source(exporter, canvas, o, list[list.count - 1], side, fps)
        return Result(files: files, bytes: bytes, before: before, side: side, fps: fps, fits: fits, width: size.w, height: size.h)
    }

    static func length(_ url: URL) -> Int { (try? FileManager.default.attributesOfItem(atPath: url.path)[.size] as? Int) ?? 0 }

    private static func write(_ out: URL, _ s: Source, _ motion: Double, _ progress: (Float) -> Void, _ cancelled: () -> Bool) -> Bool {
        if s.o.format == .GIF {
            let g = gif(s)
            for i in spots(s.frames, 9) { g.sample(s.pixels(i)) }
            for i in 0..<s.frames { if cancelled() { return false }; g.add(s.pixels(i)); progress((Float(i) + 1) / Float(s.frames)) }
            return (try? g.finish().write(to: out)) != nil
        }
        let rate = PageAnim.bitrate(s.w, s.h, s.fps, s.o.quality, motion: motion, seconds: s.seconds, targetMb: s.o.targetMb)
        return OrbitVideo.writeMp4(out, s.w, s.h, s.fps, s.frames, cancelled: cancelled, bitrate: rate) { i in progress(Float(i) / Float(s.frames)); return s.pixels(i) }
    }
}

extension ImagesRepository {
    /// v64 F7 tahmini boyut (arka plan görevinden).
    nonisolated func estimatePageAnim(_ canvas: CanvasUi, _ o: PageAnimExport.Options, cancelled: () -> Bool) -> PageAnimExport.Estimate? {
        assets.ensureLoaded(canvas)
        return PageAnimExport.estimate(exporter, canvas, o, cancelled: cancelled)
    }

    /// v64 F7 sayfa(lar)ı canlandırmalarıyla yazar (kayıt yerine koymayı çağıran yapar).
    nonisolated func exportPageAnim(_ canvas: CanvasUi, _ o: PageAnimExport.Options, progress: (Float) -> Void, cancelled: () -> Bool) -> PageAnimExport.Result? {
        assets.ensureLoaded(canvas)
        return PageAnimExport.encode(exporter, canvas, o, progress: progress, cancelled: cancelled)
    }
}
