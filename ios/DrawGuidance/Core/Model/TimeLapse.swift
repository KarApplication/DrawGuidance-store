import Foundation

/// v59 K14c zaman atlamalı kayıt (Android `TimeLapse` ile aynı kural): açık sayfanın çizimi, listedeki sırayla baştan
/// sona yeniden oluşturulur. Fırça izleri noktaları ilerledikçe uzar; nesneler (şekil, yazı, resim, formül, kement dolgu)
/// sıraları gelince bütün olarak belirir. Süre çizgilere nokta sayılarıyla (üst sınırlı) dağıtılır. Sonda bitmiş resim durur.
enum TimeLapse {
    enum Format: String, CaseIterable {
        case MP4, GIF
        var ext: String { self == .MP4 ? "mp4" : "gif" }
        var mime: String { self == .MP4 ? "video/mp4" : "image/gif" }
    }

    struct Options: Equatable {
        /// Çizimin oluşma süresi (saniye; bitmiş resmin beklemesi hariç).
        var seconds = 10
        var format: Format = .MP4
        /// Uzun kenar (piksel). GIF en çok `GIF_MAX_SIDE`.
        var maxSide = 1080
        /// Sonda bitmiş resmin bekleme süresi (saniye).
        var holdSeconds: Float = 2
        var fps: Int { format == .GIF ? TimeLapse.GIF_FPS : TimeLapse.VIDEO_FPS }
    }

    static let VIDEO_FPS = 30
    static let GIF_FPS = 12
    static let GIF_MAX_SIDE = 480
    static let SECONDS = [5, 10, 20, 30]
    static let SIDES = [720, 1080]
    private static let MAX_WEIGHT = 240
    private static let OBJECT_WEIGHT = 12

    /// Çizim noktalarıyla ilerler mi (değilse bütün olarak belirir).
    static func grows(_ s: Stroke) -> Bool { !s.brushType.isObject && s.brushType != .LASSO_FILL && s.points.count > 2 }

    static func weight(_ s: Stroke) -> Int { grows(s) ? min(MAX_WEIGHT, max(1, s.points.count)) : OBJECT_WEIGHT }

    /// Video boyutu: tuval oranı korunur, uzun kenar `maxSide` (tuvalden büyük değil), kenarlar çift.
    static func size(_ canvasW: Int, _ canvasH: Int, _ options: Options) -> (Int, Int) {
        let side = options.format == .GIF ? min(options.maxSide, GIF_MAX_SIDE) : options.maxSide
        let long = max(1, max(canvasW, canvasH))
        let k = min(Float(1), Float(side) / Float(long))
        func even(_ v: Float) -> Int { max(2, (Int(v.rounded(.toNearestOrAwayFromZero)) / 2) * 2) }
        return (even(Float(canvasW) * k), even(Float(canvasH) * k))
    }

    static func buildFrames(_ o: Options) -> Int { max(1, min(max(o.seconds, 1), 120) * o.fps) }
    static func holdFrames(_ o: Options) -> Int { Int((min(max(o.holdSeconds, 0), 10) * Float(o.fps)).rounded(.toNearestOrAwayFromZero)) }
    static func frameCount(_ o: Options) -> Int { buildFrames(o) + holdFrames(o) }

    /// Çizimin `t` (0...1) anındaki hali: tamamlanmış çizimler ve sıradaki çizimin noktalarının baştaki kısmı (en az iki).
    static func at(_ strokes: [Stroke], _ t: Float) -> [Stroke] {
        if strokes.isEmpty || t >= 1 { return strokes }
        if t <= 0 { return [] }
        let total = max(1, strokes.reduce(0) { $0 + weight($1) })
        var budget = Double(t) * Double(total)
        for (i, s) in strokes.enumerated() {
            let w = weight(s)
            if budget >= Double(w) { budget -= Double(w); continue }
            let done = Array(strokes[0..<i])
            if !grows(s) { return done }
            let n = Int(Double(s.points.count) * (budget / Double(w)))
            if n < 2 { return done }
            var part = s
            part.points = Array(s.points[0..<n])
            return done + [part]
        }
        return strokes
    }

    /// `frame`. karenin çizimleri (bekleme karelerinde bütün çizim).
    static func frame(_ strokes: [Stroke], _ frame: Int, _ o: Options) -> [Stroke] {
        let build = buildFrames(o)
        if frame >= build - 1 { return strokes }
        return at(strokes, Float(frame + 1) / Float(build))
    }
}
