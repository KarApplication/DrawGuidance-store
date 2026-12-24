import Foundation

/// Kaydedilmiş tuvalin bu sürümde ne kadar okunabildiği (Android `DocHealth`).
enum DocHealth: Equatable {
    case ok
    /// Kaydın sonu bozuk: okunabilen elemanlar açılır.
    case partial
    /// Uygulamanın daha yeni sürümüyle yazılmış.
    case newer
    case unreadable

    /// Tuval açılıp düzenlenebilir mi.
    var opens: Bool { self == .ok || self == .partial }
}

/// v64 eski ve bozuk tuvallerle uyum (Android `Compat`): bu sürümde olmayan bir şekil, diyagram türü ya da yazı tipi
/// tuvalin açılmasını engellemez. Bilinmeyen değerler varsayılana döner (`KotlinEnum.fallback`); hiç okunamayan elemanın
/// bilgisi olduğu gibi saklanır (`Stroke.lost`) ve yerine yer tutucu çizilir.
enum Compat {
    /// Alt yol sayıları bozuksa şekil tek yol sayılır.
    static func shape(_ spec: ShapeSpec?, points: Int) -> ShapeSpec? {
        guard var s = spec else { return nil }
        if s.subpaths.contains(where: { $0.count < 0 || $0.count > 100_000_000 }) { s.subpaths = [SubPath(count: points)] }
        return s
    }

    /// Eleman bu sürümde çizilemiyor: yerine yer tutucu gösterilir.
    static func isMissing(_ s: Stroke) -> Bool {
        switch s.brushType {
        case .SHAPE: return s.shape?.subpaths.isEmpty ?? true
        case .DIAGRAM: return s.diagram == nil
        case .TEXT: return s.text == nil
        case .FORMULA: return s.formula == nil
        default: return false
        }
    }

    static func missingCount(_ pages: [[Stroke]]) -> Int { pages.reduce(0) { $0 + $1.filter(isMissing).count } }

    private static let MIN_BOX: Float = 48

    /// Yer tutucunun kutusu (sol, üst, sağ, alt); nokta yoksa nil. Çok ince eleman görülebilecek kadar büyütülür.
    static func box(_ s: Stroke) -> (l: Float, t: Float, r: Float, b: Float)? {
        guard let first = s.points.first else { return nil }
        var l = first.x, t = first.y, r = first.x, b = first.y
        for p in s.points { l = min(l, p.x); t = min(t, p.y); r = max(r, p.x); b = max(b, p.y) }
        if r - l < MIN_BOX { let c = (l + r) / 2; l = c - MIN_BOX / 2; r = c + MIN_BOX / 2 }
        if b - t < MIN_BOX { let c = (t + b) / 2; t = c - MIN_BOX / 2; b = c + MIN_BOX / 2 }
        return (l, t, r, b)
    }

    private static func usable(_ v: Float) -> Bool { v.isFinite && abs(v) <= 1e7 }

    static func validColor(_ hex: String) -> Bool {
        let u = Array(hex.utf8)
        guard u.count == 7 || u.count == 9, u[0] == 0x23 else { return false }
        return u[1...].allSatisfy { (0x30...0x39).contains($0) || (0x41...0x46).contains($0) || (0x61...0x66).contains($0) }
    }

    /// Sayı olmayan ya da sonsuz değerler (bozuk kayıt) çizimi ve sınır hesabını düşürmesin: koordinat önceki geçerli
    /// noktaya, öteki değerler varsayılana çekilir.
    static func clean(_ stroke: Stroke) -> Stroke {
        var s = stroke
        if s.points.contains(where: { !usable($0.x) || !usable($0.y) }) {
            if let first = s.points.first(where: { usable($0.x) && usable($0.y) }) {
                var x = first.x, y = first.y
                for i in s.points.indices {
                    if usable(s.points[i].x), usable(s.points[i].y) { x = s.points[i].x; y = s.points[i].y } else { s.points[i].x = x; s.points[i].y = y }
                }
            } else { s.points = [] }
        }
        if !s.sizePx.isFinite || s.sizePx < 0 || s.sizePx > 1e5 { s.sizePx = 4 }
        if !s.opacity.isFinite { s.opacity = 1 }
        if !s.flow.isFinite { s.flow = 1 }
        if !s.strength.isFinite { s.strength = 1 }
        if s.clip?.contains(where: { !usable($0.x) || !usable($0.y) }) == true { s.clip = nil }
        if !validColor(s.colorHex) { s.colorHex = "#000000" }
        return s
    }
}
