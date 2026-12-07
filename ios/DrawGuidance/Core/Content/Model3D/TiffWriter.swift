import Foundation

/// v59 C4 TIFF resim: sıkıştırmasız, 8 bit RGBA (önçarpımsız alfa), küçük-sonlu. Kotlin `TiffWriter` ile bayt bayt aynı.
enum TiffWriter {
    /// `argb` w·h ARGB pikseller (satır satır, üstten).
    static func encode(_ argb: [UInt32], _ w: Int, _ h: Int) -> [UInt8] {
        precondition(w > 0 && h > 0 && argb.count >= w * h)
        let entries = 12
        let ifdOffset = 8
        let ifdSize = 2 + entries * 12 + 4
        let bpsOffset = ifdOffset + ifdSize
        let resOffset = bpsOffset + 8
        let dataOffset = resOffset + 16
        let dataSize = w * h * 4
        var b: [UInt8] = []
        b.reserveCapacity(dataOffset + dataSize)
        func u16(_ v: Int) { b.append(UInt8(v & 0xFF)); b.append(UInt8((v >> 8) & 0xFF)) }
        func u32(_ v: Int) { for k in 0..<4 { b.append(UInt8((v >> (8 * k)) & 0xFF)) } }
        b.append(0x49); b.append(0x49); u16(42); u32(ifdOffset)
        u16(entries)
        func tag(_ id: Int, _ type: Int, _ count: Int, _ value: Int) {
            u16(id); u16(type); u32(count)
            if type == 3 && count == 1 { u16(value); u16(0) } else { u32(value) }
        }
        tag(256, 4, 1, w); tag(257, 4, 1, h); tag(258, 3, 4, bpsOffset); tag(259, 3, 1, 1); tag(262, 3, 1, 2)
        tag(273, 4, 1, dataOffset); tag(277, 3, 1, 4); tag(278, 4, 1, h); tag(279, 4, 1, dataSize)
        tag(282, 5, 1, resOffset); tag(283, 5, 1, resOffset + 8); tag(338, 3, 1, 2)
        u32(0)
        for _ in 0..<4 { u16(8) }
        u32(72); u32(1); u32(72); u32(1)
        for i in 0..<(w * h) {
            let c = argb[i]
            b.append(UInt8((c >> 16) & 0xFF)); b.append(UInt8((c >> 8) & 0xFF)); b.append(UInt8(c & 0xFF)); b.append(UInt8(c >> 24))
        }
        return b
    }
}
