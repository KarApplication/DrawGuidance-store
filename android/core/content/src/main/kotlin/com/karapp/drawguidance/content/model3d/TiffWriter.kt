package com.karapp.drawguidance.content.model3d

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * v59 C4 TIFF resim: sıkıştırmasız, 8 bit RGBA (önçarpımsız alfa, ExtraSamples = 2), küçük-sonlu. Swift `TiffWriter`
 * ile bayt bayt aynı.
 */
object TiffWriter {
    /** [argb] w·h ARGB pikseller (satır satır, üstten). */
    fun encode(argb: IntArray, w: Int, h: Int): ByteArray {
        require(w > 0 && h > 0 && argb.size >= w * h)
        val entries = 12
        val ifdOffset = 8
        val ifdSize = 2 + entries * 12 + 4
        val bpsOffset = ifdOffset + ifdSize              // BitsPerSample (4 × short)
        val resOffset = bpsOffset + 8                    // XResolution, YResolution (2 × rational)
        val dataOffset = resOffset + 16
        val dataSize = w * h * 4
        val b = ByteBuffer.allocate(dataOffset + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        b.put('I'.code.toByte()); b.put('I'.code.toByte()); b.putShort(42); b.putInt(ifdOffset)
        b.putShort(entries.toShort())
        fun tag(id: Int, type: Int, count: Int, value: Int) {
            b.putShort(id.toShort()); b.putShort(type.toShort()); b.putInt(count)
            if (type == 3 && count == 1) { b.putShort(value.toShort()); b.putShort(0) } else b.putInt(value)
        }
        tag(256, 4, 1, w)                  // ImageWidth
        tag(257, 4, 1, h)                  // ImageLength
        tag(258, 3, 4, bpsOffset)          // BitsPerSample
        tag(259, 3, 1, 1)                  // Compression: yok
        tag(262, 3, 1, 2)                  // Photometric: RGB
        tag(273, 4, 1, dataOffset)         // StripOffsets
        tag(277, 3, 1, 4)                  // SamplesPerPixel
        tag(278, 4, 1, h)                  // RowsPerStrip
        tag(279, 4, 1, dataSize)           // StripByteCounts
        tag(282, 5, 1, resOffset)          // XResolution
        tag(283, 5, 1, resOffset + 8)      // YResolution
        tag(338, 3, 1, 2)                  // ExtraSamples: önçarpımsız alfa
        b.putInt(0)                        // sonraki IFD yok
        repeat(4) { b.putShort(8) }
        b.putInt(72); b.putInt(1); b.putInt(72); b.putInt(1)
        for (i in 0 until w * h) {
            val c = argb[i]
            b.put((c shr 16).toByte()); b.put((c shr 8).toByte()); b.put(c.toByte()); b.put((c ushr 24).toByte())
        }
        return b.array()
    }
}
