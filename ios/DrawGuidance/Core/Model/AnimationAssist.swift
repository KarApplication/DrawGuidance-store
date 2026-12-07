import Foundation

/// v59 K14d animasyon yardımcısı (Android `AnimationAssist` ile aynı kural): açık sayfanın katmanları kare olarak
/// kullanılır (alttaki katman 1. kare). Düzenlerken yalnız etkin kare tam görünür; soğan kabuğu açıksa önceki ve sonraki
/// birkaç kare azalan opaklıkla görünür. İstenirse ilk katman arka plan, son katman ön plan olarak her karede kalır.
/// Ayarlar oturumluktur.
enum AnimationAssist {
    enum Loop: String, CaseIterable { case LOOP, PING_PONG, ONE_SHOT }

    struct Settings: Equatable {
        var fps = 8
        /// Soğan kabuğunda her yönde gösterilen kare sayısı (0 kapalı).
        var onionFrames = 2
        /// En yakın soğan karesinin opaklığı.
        var onionOpacity: Float = 0.35
        var loop: Loop = .LOOP
        var background = false
        var foreground = false

        func normalized() -> Settings {
            var s = self
            s.fps = min(max(fps, AnimationAssist.MIN_FPS), AnimationAssist.MAX_FPS)
            s.onionFrames = min(max(onionFrames, 0), AnimationAssist.MAX_ONION)
            s.onionOpacity = min(max(onionOpacity, 0.05), 1)
            return s
        }
    }

    static let MIN_FPS = 1
    static let MAX_FPS = 30
    static let MAX_ONION = 5
    static let VIDEO_MIN_FPS = 24

    /// Kare olan katmanların indeksleri (alttan üste); arka/ön plan katmanı kare değildir.
    static func frameIndices(_ layerCount: Int, _ s: Settings) -> [Int] {
        if layerCount <= 0 { return [] }
        let bg = s.background && layerCount >= 2
        let fg = s.foreground && layerCount - (bg ? 1 : 0) >= 2
        let from = bg ? 1 : 0
        let to = fg ? layerCount - 2 : layerCount - 1
        return to < from ? [] : Array(from...to)
    }

    /// Etkin katmana göre etkin kare (etkin katman kare değilse en yakın kare).
    static func frameOf(_ layers: [Layer], _ activeId: String?, _ s: Settings) -> Int {
        let frames = frameIndices(layers.count, s)
        guard let first = frames.first else { return 0 }
        let i = layers.firstIndex { $0.id == activeId } ?? first
        if let exact = frames.firstIndex(of: i) { return exact }
        return frames.indices.min { abs(frames[$0] - i) < abs(frames[$1] - i) } ?? 0
    }

    /// Ekranda gösterilecek katmanlar (Android `displayLayers`).
    static func displayLayers(_ layers: [Layer], _ frame: Int, _ s: Settings, onion: Bool = true) -> [Layer] {
        let frames = frameIndices(layers.count, s)
        if frames.isEmpty { return layers }
        let n = onion ? min(max(s.onionFrames, 0), MAX_ONION) : 0
        let cur = min(max(frame, 0), frames.count - 1)
        return layers.enumerated().map { i, l in
            guard let f = frames.firstIndex(of: i) else { return l }
            var out = l
            if f == cur { return l }
            let d = abs(f - cur)
            if n > 0 && d <= n {
                let k = min(max(s.onionOpacity, 0.05), 1) * (1 - Float(d - 1) / Float(n))
                out.opacity = l.opacity * k
            } else {
                out.visible = false
            }
            return out
        }
    }

    /// Bir oynatma turundaki kare sırası (ileri-geri: 0..n-1..1).
    static func sequence(_ frameCount: Int, _ loop: Loop) -> [Int] {
        if frameCount <= 0 { return [] }
        let fwd = Array(0..<frameCount)
        if loop == .PING_PONG && frameCount > 2 { return fwd + Array(stride(from: frameCount - 2, through: 1, by: -1)) }
        return fwd
    }

    static func playFrame(_ tick: Int, _ frameCount: Int, _ loop: Loop) -> Int {
        let seq = sequence(frameCount, loop)
        if seq.isEmpty { return 0 }
        if loop == .ONE_SHOT { return seq[min(max(tick, 0), seq.count - 1)] }
        return seq[((tick % seq.count) + seq.count) % seq.count]
    }

    static func finished(_ tick: Int, _ frameCount: Int, _ loop: Loop) -> Bool { loop == .ONE_SHOT && tick >= frameCount - 1 }

    static func videoRepeat(_ fps: Int) -> Int {
        max(1, Int((Double(VIDEO_MIN_FPS) / Double(min(max(fps, MIN_FPS), MAX_FPS))).rounded(.up)))
    }

    static func videoFps(_ fps: Int) -> Int { min(max(fps, MIN_FPS), MAX_FPS) * videoRepeat(fps) }

    static func gifDelayCs(_ fps: Int) -> Int { max(2, Int((100 / Float(min(max(fps, MIN_FPS), MAX_FPS))).rounded(.toNearestOrAwayFromZero))) }

    static func nextFrameName(_ prefix: String, _ layers: [Layer]) -> String {
        var n = layers.count + 1
        while layers.contains(where: { $0.name == "\(prefix) \(n)" }) { n += 1 }
        return "\(prefix) \(n)"
    }
}
