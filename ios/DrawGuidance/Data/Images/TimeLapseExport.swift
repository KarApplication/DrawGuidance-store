import CoreGraphics
import Foundation

/// v59 K14c zaman atlamalı kaydın iOS yazıcısı (Android `TimeLapseExport`): her kare açık sayfanın o anki hali olarak
/// (kağıt, arka plan, katmanlar ve maskelerle; kılavuz çizgileri olmadan) çizilir ve H.264 MP4'e ya da GIF'e yazılır.
/// Dosya geçici klasörde oluşur; Fotoğraflar'a `OrbitVideo.save` ile eklenir.
enum TimeLapseExport {
    /// Kodlanmış dosya. `progress` 0...1; `cancelled` true dönerse durur ve nil döner.
    static func encode(_ exporter: ImageExporter, _ canvas: CanvasUi, _ options: TimeLapse.Options, _ fileName: String,
                       progress: (Float) -> Void = { _ in }, cancelled: () -> Bool = { false }) -> URL? {
        let page = canvas.currentPage
        let source = page < canvas.pages.count ? canvas.pages[page] : canvas.strokes
        let strokes = Layers.visible(source, canvas.layers)
        let (w, h) = TimeLapse.size(canvas.width, canvas.height, options)
        let frames = TimeLapse.frameCount(options)
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("timelapse", isDirectory: true)
        try? FileManager.default.removeItem(at: dir)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let base = ImageExporter.safeName(fileName.isBlank ? ImageExporter.defaultFileName(canvas.name) : fileName)
        let url = dir.appendingPathComponent(base + "." + options.format.ext)
        var stopped = false
        var last: [UInt32]? = nil
        var lastCount = -1, lastPoints = -1
        func pixels(_ i: Int) -> [UInt32] {
            progress(Float(i) / Float(frames))
            if cancelled() { stopped = true }
            let shown = TimeLapse.frame(strokes, i, options)
            let points = shown.last?.points.count ?? 0
            // Bekleme karelerinde ve değişmeyen karelerde aynı resim yeniden çizilmez
            if let prev = last, stopped || (shown.count == lastCount && points == lastPoints) { return prev }
            let px = frame(exporter, canvas, page, shown, w, h)
            last = px; lastCount = shown.count; lastPoints = points
            return px
        }
        var ok = true
        switch options.format {
        case .MP4:
            ok = OrbitVideo.writeMp4(url, w, h, options.fps, frames) { pixels($0) }
        case .GIF:
            let g = GifWriter(w, h, delayCs: 100 / options.fps)
            for i in 0..<frames { g.addFrame(pixels(i)); if stopped { break } }
            if !stopped { ok = (try? g.finish().write(to: url)) != nil }
        }
        progress(1)
        if stopped || !ok { try? FileManager.default.removeItem(at: url); return nil }
        return url
    }

    /// Bir karenin ARGB pikselleri (w·h).
    static func frame(_ exporter: ImageExporter, _ canvas: CanvasUi, _ page: Int, _ shown: [Stroke], _ w: Int, _ h: Int) -> [UInt32] {
        var doc = canvas
        if page < doc.pages.count { doc.pages[page] = shown } else { doc.pages.append(shown) }
        doc.currentPage = page
        let img = exporter.render(doc, scale: Float(w) / Float(max(canvas.width, 1)), includeGuides: false, page: page)
        return HarmonyRenderer.argbPixels(img, w, h)
    }
}

extension ImagesRepository {
    /// v59 K14c zaman atlamalı kayıt (Fotoğraflar'a eklemeyi çağıran yapar). Vazgeçilirse ya da yazılamazsa nil.
    // v59: arka plan görevinden çağrılır (yalnız değişmez `assets` ve `exporter` kullanılır)
    nonisolated func exportTimeLapse(_ canvas: CanvasUi, _ options: TimeLapse.Options, _ fileName: String,
                         progress: (Float) -> Void, cancelled: () -> Bool) -> URL? {
        assets.ensureLoaded(canvas)
        return TimeLapseExport.encode(exporter, canvas, options, fileName, progress: progress, cancelled: cancelled)
    }
}
