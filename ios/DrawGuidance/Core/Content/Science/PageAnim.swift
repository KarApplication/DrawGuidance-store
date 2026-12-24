import Foundation

/// v64 K13 (fen planı F7) not sayfasının canlandırmayla dışa aktarılması: şekil başına ayar, süre, kareler ve hedef boyuta
/// sığdırma (Android `PageAnim`). Saf; kareleri uygulama çizer.
enum PageAnim {
    static let MAX_SECONDS = 30
    /// Süre seçenekleri (s); 0: otomatik (en uzun canlandırmanın bir turu).
    static let SECONDS = [0, 5, 10, 20, 30], FPS = [10, 15, 24]
    static let GIF_SIDES = [360, 480, 600, 720], MP4_SIDES = [720, 1080]
    /// Hedef dosya boyutu (MB); 0: yok.
    static let TARGETS = [0, 1, 5, 16]
    static let SPEEDS = [0.5, 1.0, 2.0], DELAYS = [0.0, 1.0, 2.0, 3.0, 5.0]
    /// Taramanın bir gidip gelmesi (s).
    static let SWEEP = 4.0

    enum Quality: String, CaseIterable {
        case SMALL, BALANCED, HIGH
        var colors: Int { switch self { case .SMALL: return 63; case .BALANCED: return 127; case .HIGH: return 255 } }
        var bpp: Double { switch self { case .SMALL: return 0.05; case .BALANCED: return 0.09; case .HIGH: return 0.16 } }
    }

    /// Sayfadaki canlandırılabilir şekil ve dışa aktarma ayarı. `sweep` doluysa o değer aralığında gidip gelir.
    struct Item: Identifiable {
        let id: String, model: ParamModel, raw: [String: String]
        var include = true, delay = 0.0, speed = 1.0, loop = true, trace = false
        var sweep: String?
        init(_ id: String, _ model: ParamModel, _ raw: [String: String], sweep: String? = nil) { self.id = id; self.model = model; self.raw = raw; self.sweep = sweep }
    }

    /// Şeklin varsayılan canlandırması; hareketi ve taranacak değeri yoksa nil.
    static func item(_ id: String, _ model: ParamModel, _ raw: [String: String]) -> Item? {
        let v = model.values(raw)
        if model.motionPeriod(v) != nil { return Item(id, model, raw) }
        guard let d = model.sweepable(v).first else { return nil }
        return Item(id, model, raw, sweep: d.key)
    }

    /// Bir tur (s, 1× hızda).
    static func period(_ i: Item) -> Double { i.sweep != nil ? SWEEP : min(max(i.model.motionPeriod(i.model.values(i.raw)) ?? SWEEP, 0.3), 30) }

    /// `t` saniyedeki değerler.
    static func raw(_ i: Item, _ t: Double) -> [String: String] {
        let p = period(i)
        var q = max(0, t - i.delay) * i.speed, out = i.raw
        if !i.loop { q = min(q, p) }
        if let s = i.sweep, let d = i.model.def(s) {
            let f = q.truncatingRemainder(dividingBy: p) / p, tri = f < 0.5 ? f * 2 : 2 - f * 2
            let (lo, hi) = i.model.sweepRange(d, i.model.values(i.raw))
            out[d.key] = ParamModel.store(lo + (hi - lo) * tri)
            return out
        }
        out[ParamValues.TIME] = ParamModel.store(q)
        if i.trace { out[ParamValues.TRACE] = "1" }
        return out
    }

    /// Kaydın süresi (s): seçilen ya da en uzun canlandırmanın bir turu (gecikmesiyle).
    static func seconds(_ items: [Item], _ chosen: Int) -> Double {
        if chosen > 0 { return Double(min(chosen, MAX_SECONDS)) }
        return min(max(items.filter(\.include).map { $0.delay + period($0) / $0.speed }.max() ?? 1, 1), Double(MAX_SECONDS))
    }

    static func frames(_ seconds: Double, _ fps: Int) -> Int { max(1, Int((seconds * Double(fps) + 0.5).rounded(.down))) }

    /// Kare boyutu: oran korunur, uzun kenar `side`; kenarlar çift (H.264). En çok 2× büyütülür (seçili alan).
    static func size(_ w: Double, _ h: Double, _ side: Int) -> (Int, Int) {
        let k = min(2, Double(side) / max(1, max(w, h)))
        func even(_ v: Double) -> Int { max(2, Int((v / 2 + 0.5).rounded(.down)) * 2) }
        return (even(w * k), even(h * k))
    }

    /// Video bit hızı: hareketli piksel oranına (0...1) göre; hedef verilmişse onu aşmaz.
    static func bitrate(_ w: Int, _ h: Int, _ fps: Int, _ q: Quality, motion: Double, seconds: Double, targetMb: Int) -> Int {
        let b = Double(w) * Double(h) * Double(fps) * q.bpp * (0.35 + 5 * min(max(motion, 0), 0.25))
        let cap = targetMb > 0 ? Double(targetMb) * 1e6 * 8 * 0.9 / max(seconds, 1) : 1e9
        return Int(min(max(min(b, cap), 150_000), 40_000_000))
    }

    /// Hedefe sığacak (kenar, kare hızı); en küçük ayar bile sığmıyorsa o döner (Android ile aynı sıra).
    static func fit(_ bytes: Int, _ targetMb: Int, _ side: Int, _ fps: Int, _ sides: [Int]) -> (Int, Int) {
        if targetMb <= 0 || bytes <= limit(targetMb) { return (side, fps) }
        func guess(_ s: Int, _ f: Int) -> Double { Double(bytes) * pow(Double(s) / Double(side), 1.6) * pow(Double(f) / Double(fps), 0.9) }
        let down = sides.filter { $0 < side }.sorted(by: >) + [240].filter { $0 < side }
        var steps: [(Int, Int)] = []
        let f1 = min(fps, 15)
        if f1 < fps { steps.append((side, f1)) }
        for s in down { steps.append((s, f1)) }
        if f1 > 10 { steps.append((side, 10)); for s in down { steps.append((s, 10)) } }
        steps.sort { let a = guess($0.0, $0.1), b = guess($1.0, $1.1); return a != b ? a > b : $0.0 > $1.0 }
        return steps.first { guess($0.0, $0.1) <= Double(limit(targetMb)) } ?? steps.last ?? (side, fps)
    }

    /// Hedefin güvenli sınırı (bayt).
    static func limit(_ targetMb: Int) -> Int { targetMb * 1_000_000 * 95 / 100 }
}
