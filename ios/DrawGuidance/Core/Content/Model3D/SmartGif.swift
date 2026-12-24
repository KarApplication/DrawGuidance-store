import Foundation

/// v64 K13 (fen planı F7) küçük dosyalı GIF yazıcısı (Android `SmartGif`): sayfaya özel palet, yalnız değişen bölgeyi yazan
/// kareler (değişmeyen pikseller saydam), aynı karelerin birleştirilmesi (süre uzar), titreme yok.
final class SmartGif {
    let width: Int, height: Int
    private let fps: Int, colors: Int, loop: Bool, transparent: Bool
    private var out = [UInt8]()
    private var counts: [UInt32: Int] = [:]
    private var palette: [UInt32] = []
    private var bits = 8
    private var clearIndex: UInt8 = 255
    private var started = false
    /// Eklenen ve dosyaya ayrı kare olarak yazılan kare sayısı.
    private(set) var added = 0, written = 0
    /// Son eklenen karenin sıkıştırılmış boyu (boyut tahmini için).
    private(set) var lastBytes = 0

    private var shown: [UInt8] = []
    private var before: [UInt32]?
    private var pending: [UInt8]?
    private var pendingFrom = 0
    private let lzw = GifLzw()

    init(_ width: Int, _ height: Int, fps: Int, colors: Int = 255, loop: Bool = true, transparent: Bool = false) {
        precondition((1...4096).contains(width) && (1...4096).contains(height) && (2...255).contains(colors) && (1...50).contains(fps))
        self.width = width; self.height = height; self.fps = fps; self.colors = colors; self.loop = loop; self.transparent = transparent
    }

    /// Paletin çıkarılacağı örnek kare.
    func sample(_ argb: [UInt32]) {
        precondition(!started)
        for c in argb {
            if transparent && c >> 24 < 128 { continue }
            let k = SmartGif.flat(c)
            if let n = counts[k] { counts[k] = n + 1 } else if counts.count < 60000 { counts[k] = 1 } else { counts[k & 0xF8F8F8, default: 0] += 1 }
        }
    }

    private func start() {
        started = true
        palette = GifPalette.build(counts, colors); counts = [:]
        clearIndex = UInt8(palette.count)
        bits = 2; while (1 << bits) < palette.count + 1 { bits += 1 }
        out += Array("GIF89a".utf8); short(width); short(height)
        out += [UInt8(0x80 | 0x70 | (bits - 1)), 0, 0]
        for i in 0..<(1 << bits) { let c = i < palette.count ? palette[i] : 0; out += [UInt8(c >> 16 & 255), UInt8(c >> 8 & 255), UInt8(c & 255)] }
        if loop { out += [0x21, 0xFF, 11] + Array("NETSCAPE2.0".utf8) + [3, 1, 0, 0, 0] }
        shown = [UInt8](repeating: 0, count: width * height)
    }

    /// Sıradaki kare.
    func add(_ argb: [UInt32]) {
        precondition(argb.count == width * height)
        if !started { sample(argb); start() }
        lastBytes = 0
        let old = before
        var x0 = width, x1 = -1, y0 = height, y1 = -1
        var next = shown
        for y in 0..<height {
            var i = y * width
            for x in 0..<width {
                let c = argb[i]
                let v = old != nil && old![i] == c ? shown[i] : transparent && c >> 24 < 128 ? clearIndex : UInt8(nearest(SmartGif.flat(c)))
                next[i] = v
                if transparent ? v != clearIndex : old == nil || v != shown[i] { if x < x0 { x0 = x }; if x > x1 { x1 = x }; if y < y0 { y0 = y }; if y > y1 { y1 = y } }
                i += 1
            }
        }
        if old == nil || next != shown {
            if x1 < 0 { x0 = 0; x1 = 0; y0 = 0; y1 = 0 } // saydam GIF'te boş kare
            let w = x1 - x0 + 1, h = y1 - y0 + 1
            var data = [UInt8](repeating: 0, count: w * h)
            for y in 0..<h { for x in 0..<w { let i = (y0 + y) * width + x0 + x; data[y * w + x] = !transparent && old != nil && next[i] == shown[i] ? clearIndex : next[i] } }
            flush()
            var f: [UInt8] = [0x2C]
            for v in [x0, y0, w, h] { f += [UInt8(v & 255), UInt8(v >> 8 & 255)] }
            f += [0, UInt8(bits)]
            lzw.write(&f, data, bits)
            pending = f; pendingFrom = added; lastBytes = f.count + 8; written += 1
            shown = next
        }
        before = argb; added += 1
    }

    /// Bekleyen kareyi bir sonraki değişikliğe kadarki süresiyle yazar.
    private func flush() {
        guard let f = pending else { return }
        func at(_ n: Int) -> Int { Int((Float(n) * 100 / Float(fps) + 0.5).rounded(.down)) }
        let delay = min(max(at(added) - at(pendingFrom), 2), 65535)
        out += [0x21, 0xF9, 4, transparent ? 0x09 : 0x05]; short(delay); out += [clearIndex, 0]
        out += f; pending = nil
    }

    func finish() -> Data { flush(); out.append(0x3B); return Data(out) }

    private func short(_ v: Int) { out += [UInt8(v & 255), UInt8(v >> 8 & 255)] }

    // Renk → palet sırası, doğrudan eşlenen önbellekle
    private var keys = [UInt32](repeating: .max, count: 1 << 16)
    private var values = [Int](repeating: 0, count: 1 << 16)
    private func nearest(_ c: UInt32) -> Int {
        let h = Int((c &* 2654435761) >> 16)
        if keys[h] == c { return values[h] }
        let r = Int(c >> 16 & 255), g = Int(c >> 8 & 255), b = Int(c & 255)
        var best = 0, d = Int.max
        for (i, p) in palette.enumerated() {
            let dr = r - Int(p >> 16 & 255), dg = g - Int(p >> 8 & 255), db = b - Int(p & 255)
            let q = 3 * dr * dr + 6 * dg * dg + db * db
            if q < d { d = q; best = i; if q == 0 { break } }
        }
        keys[h] = c; values[h] = best
        return best
    }

    /// Yarı saydam renk beyaza karışır.
    static func flat(_ c: UInt32) -> UInt32 {
        let a = c >> 24
        if a == 255 { return c & 0xFFFFFF }
        func m(_ s: UInt32) -> UInt32 { ((c >> s & 255) * a + 255 * (255 - a)) / 255 }
        return m(16) << 16 | m(8) << 8 | m(0)
    }
}

/// Renk sayımından palet: en sık renkler olduğu gibi, kalanı ortanca bölme (median cut) ile.
enum GifPalette {
    static func build(_ counts: [UInt32: Int], _ colors: Int) -> [UInt32] {
        let all = counts.map { ($0.key, $0.value) }.sorted { $0.1 != $1.1 ? $0.1 > $1.1 : $0.0 < $1.0 }
        if all.isEmpty { return [0xFFFFFF, 0] }
        if all.count <= colors { return all.map { $0.0 } }
        let exact = colors / 4
        var out = all.prefix(exact).map { $0.0 }
        var boxes: [[(UInt32, Int)]] = [Array(all.dropFirst(exact))]
        while boxes.count < colors - exact {
            var at = -1, score = 0.0, shift: UInt32 = 0
            for (i, b) in boxes.enumerated() where b.count >= 2 {
                let n = b.reduce(0.0) { $0 + Double($1.1) }
                for s: UInt32 in [16, 8, 0] {
                    var lo = 255, hi = 0
                    for e in b { let q = Int(e.0 >> s & 255); lo = min(lo, q); hi = max(hi, q) }
                    let v = Double(hi - lo) * (s == 8 ? 1.4 : s == 16 ? 1.0 : 0.7) * n.squareRoot()
                    if v > score { score = v; at = i; shift = s }
                }
            }
            if at < 0 { break }
            let b = boxes[at].sorted { let p = $0.0 >> shift & 255, q = $1.0 >> shift & 255; return p != q ? p < q : $0.0 < $1.0 }
            let half = b.reduce(0) { $0 + $1.1 } / 2
            var sum = 0, cut = 0
            while cut < b.count - 1 { sum += b[cut].1; cut += 1; if sum >= half { break } }
            boxes.replaceSubrange(at...at, with: [Array(b[..<cut]), Array(b[cut...])])
        }
        for b in boxes {
            let n = b.reduce(0) { $0 + $1.1 }
            func m(_ s: UInt32) -> UInt32 { UInt32((b.reduce(0) { $0 + Int($1.0 >> s & 255) * $1.1 } + n / 2) / n) }
            out.append(m(16) << 16 | m(8) << 8 | m(0))
        }
        return out
    }
}

/// GIF'in LZW sıkıştırması (`bits` en küçük kod uzunluğu).
final class GifLzw {
    // sözlük: (önek, renk) → kod; `round` ile silinmeden sıfırlanır
    private var dict = [UInt32](repeating: 0, count: 4096 << 8)
    private var round: UInt32 = 0

    func write(_ out: inout [UInt8], _ data: [UInt8], _ bits: Int) {
        round += 1
        if round >= 0x7FFFF { for i in dict.indices { dict[i] = 0 }; round = 1 }
        let clear = 1 << bits, eoi = clear + 1
        var buf = 0, have = 0, size = bits + 1
        var sub = [UInt8](); sub.reserveCapacity(255)
        var res = [UInt8]()
        func byte(_ b: Int) { sub.append(UInt8(b)); if sub.count == 255 { res.append(255); res += sub; sub.removeAll(keepingCapacity: true) } }
        func emit(_ code: Int) { buf |= code << have; have += size; while have >= 8 { byte(buf & 255); buf >>= 8; have -= 8 } }
        var next = eoi + 1
        emit(clear)
        var prefix = Int(data[0])
        for i in 1..<max(data.count, 1) where i < data.count {
            let k = Int(data[i]), key = prefix << 8 | k, found = dict[key]
            if found >> 12 == round { prefix = Int(found & 4095); continue }
            emit(prefix)
            if next < 4096 { dict[key] = round << 12 | UInt32(next); next += 1; if next > 1 << size && size < 12 { size += 1 } } else { emit(clear); round += 1; next = eoi + 1; size = bits + 1 }
            prefix = k
        }
        emit(prefix); emit(eoi)
        if have > 0 { byte(buf & 255) }
        if !sub.isEmpty { res.append(UInt8(sub.count)); res += sub }
        res.append(0)
        out += res
    }
}
