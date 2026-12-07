import CoreGraphics
import Foundation

/// v59 K14d animasyonun iOS yazıcısı (Android `AnimationExport`): her kare açık sayfanın yalnız o kare katmanıyla (ve
/// arka/ön plan katmanıyla; soğan kabuğu olmadan) çizilir. GIF sonsuz döner; MP4 bir tur yazılır.
enum AnimationExport {
    static func encode(_ exporter: ImageExporter, _ canvas: CanvasUi, _ settings: AnimationAssist.Settings,
                       _ format: TimeLapse.Format, _ maxSide: Int, _ fileName: String,
                       progress: (Float) -> Void = { _ in }, cancelled: () -> Bool = { false }) -> URL? {
        let s = settings.normalized()
        let page = canvas.currentPage
        let strokes = page < canvas.pages.count ? canvas.pages[page] : canvas.strokes
        let frames = AnimationAssist.frameIndices(canvas.layers.count, s)
        if frames.isEmpty { return nil }
        let seq = AnimationAssist.sequence(frames.count, s.loop)
        var o = TimeLapse.Options(); o.format = format; o.maxSide = maxSide
        let (w, h) = TimeLapse.size(canvas.width, canvas.height, o)
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("animation", isDirectory: true)
        try? FileManager.default.removeItem(at: dir)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let base = ImageExporter.safeName(fileName.isBlank ? ImageExporter.defaultFileName(canvas.name) : fileName)
        let url = dir.appendingPathComponent(base + "." + format.ext)
        var cache: [Int: [UInt32]] = [:]
        var stopped = false
        func pixels(_ f: Int) -> [UInt32] {
            if let px = cache[f] { return px }
            var doc = canvas
            doc.layers = AnimationAssist.displayLayers(canvas.layers, f, s, onion: false)
            let px = TimeLapseExport.frame(exporter, doc, page, strokes, w, h)
            cache[f] = px
            return px
        }
        var ok = true
        switch format {
        case .GIF:
            let g = GifWriter(w, h, delayCs: AnimationAssist.gifDelayCs(s.fps))
            for (i, f) in seq.enumerated() {
                if cancelled() { stopped = true; break }
                progress(Float(i) / Float(seq.count))
                g.addFrame(pixels(f))
            }
            if !stopped { ok = (try? g.finish().write(to: url)) != nil }
        case .MP4:
            let rep = AnimationAssist.videoRepeat(s.fps)
            let total = seq.count * rep
            ok = OrbitVideo.writeMp4(url, w, h, AnimationAssist.videoFps(s.fps), total) { i in
                progress(Float(i) / Float(total))
                if cancelled() { stopped = true }
                return pixels(seq[min(max(i / rep, 0), seq.count - 1)])
            }
        }
        progress(1)
        if stopped || !ok { try? FileManager.default.removeItem(at: url); return nil }
        return url
    }
}

extension ImagesRepository {
    /// v59 K14d animasyonu yazar (Fotoğraflar'a eklemeyi çağıran yapar). Vazgeçilirse ya da yazılamazsa nil.
    // v59: arka plan görevinden çağrılır (yalnız değişmez `assets` ve `exporter` kullanılır)
    nonisolated func exportAnimation(_ canvas: CanvasUi, _ settings: AnimationAssist.Settings, _ format: TimeLapse.Format, _ maxSide: Int,
                         _ fileName: String, progress: (Float) -> Void, cancelled: () -> Bool) -> URL? {
        assets.ensureLoaded(canvas)
        return AnimationExport.encode(exporter, canvas, settings, format, maxSide, fileName, progress: progress, cancelled: cancelled)
    }
}
