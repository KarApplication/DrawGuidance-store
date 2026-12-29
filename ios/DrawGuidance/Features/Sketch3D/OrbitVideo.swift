import AVFoundation
import CoreGraphics
import Foundation
import Photos

/// v56 aşama 13 dönen videonun MP4 yazıcısı (Android `OrbitMp4`): AVAssetWriter + piksel arabelleği bağdaştırıcısı,
/// H.264. [save] dosyayı Fotoğraflar'a ekler (izin istenir).
enum OrbitVideo {

    /// H.264/HEVC kodlayıcının güvenle açtığı en küçük kenar.
    static let MIN_SIDE = 144

    /// v59 C4 PNG dizisi: kareler sıra numaralı PNG olarak ZIP'e (saydamlık korunur).
    static func writePngSequence(_ url: URL, _ w: Int, _ h: Int, _ frames: Int, cancelled: () -> Bool = { false },
                                 _ frame: (Int) -> [UInt32]) -> Bool {
        var zip = ZipWriter()
        for i in 0..<frames {
            if cancelled() { return false }
            zip.add(String(format: "frame_%04d.png", i + 1), PngWriter.encode(frame(i), w, h))
        }
        return (try? zip.finish().write(to: url)) != nil
    }

    /// [frame] i. karenin ARGB pikselleri (boyu w·h). Başarılıysa true. v59 C4 `hevc` true ise H.265.
    static func writeMp4(_ url: URL, _ w: Int, _ h: Int, _ fps: Int, _ frames: Int, hevc: Bool = false, cancelled: () -> Bool = { false }, bitrate: Int? = nil,
                         _ frame: (Int) -> [UInt32]) -> Bool {
        // v66 çok küçük ya da tek sayılı boyutu (dar seçim) H.264 kodlayıcısı açmıyor: kare en az MIN_SIDE'a tamamlanır
        let ew = max((w + 1) / 2 * 2, MIN_SIDE), eh = max((h + 1) / 2 * 2, MIN_SIDE), ox = (ew - w) / 2, oy = (eh - h) / 2
        try? FileManager.default.removeItem(at: url)
        guard let writer = try? AVAssetWriter(outputURL: url, fileType: .mp4) else { return false }
        let settings: [String: Any] = [
            AVVideoCodecKey: hevc ? AVVideoCodecType.hevc : AVVideoCodecType.h264, AVVideoWidthKey: ew, AVVideoHeightKey: eh,
            AVVideoCompressionPropertiesKey: [AVVideoAverageBitRateKey: bitrate ?? w * h * 4],
        ]
        let input = AVAssetWriterInput(mediaType: .video, outputSettings: settings)
        input.expectsMediaDataInRealTime = false
        let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: input, sourcePixelBufferAttributes: [
            kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA, kCVPixelBufferWidthKey as String: ew, kCVPixelBufferHeightKey as String: eh,
        ])
        guard writer.canAdd(input) else { return false }
        writer.add(input)
        guard writer.startWriting() else { return false }
        writer.startSession(atSourceTime: .zero)
        for i in 0..<frames {
            // v59 son teslim: durdurulursa yazım iptal edilir, yarım dosya silinir
            if cancelled() { writer.cancelWriting(); try? FileManager.default.removeItem(at: url); return false }
            while !input.isReadyForMoreMediaData {
                if writer.status == .failed { return false }
                Thread.sleep(forTimeInterval: 0.005)
            }
            guard let pool = adaptor.pixelBufferPool else { return false }
            var pb: CVPixelBuffer?
            CVPixelBufferPoolCreatePixelBuffer(nil, pool, &pb)
            guard let buf = pb else { return false }
            let px = frame(i)
            CVPixelBufferLockBaseAddress(buf, [])
            if let base = CVPixelBufferGetBaseAddress(buf) {
                let row = CVPixelBufferGetBytesPerRow(buf)
                let dst = base.assumingMemoryBound(to: UInt8.self)
                // ARGB (UInt32) → BGRA bayt sırası
                for y in 0..<eh {
                    let o = y * row, line = min(max(y - oy, 0), h - 1) * w
                    for x in 0..<ew {
                        let c = px[line + min(max(x - ox, 0), w - 1)]
                        let d = o + x * 4
                        dst[d] = UInt8(c & 0xFF); dst[d + 1] = UInt8(c >> 8 & 0xFF); dst[d + 2] = UInt8(c >> 16 & 0xFF); dst[d + 3] = 0xFF
                    }
                }
            }
            CVPixelBufferUnlockBaseAddress(buf, [])
            if !adaptor.append(buf, withPresentationTime: CMTime(value: CMTimeValue(i), timescale: CMTimeScale(fps))) { return false }
        }
        input.markAsFinished()
        let done = DispatchSemaphore(value: 0)
        writer.finishWriting { done.signal() }
        done.wait()
        return writer.status == .completed
    }

    /// Videoyu ya da GIF'i Fotoğraflar'a ekler.
    static func save(_ url: URL, completion: @escaping (Bool) -> Void) {
        PHPhotoLibrary.requestAuthorization(for: .addOnly) { status in
            guard status == .authorized || status == .limited else { completion(false); return }
            PHPhotoLibrary.shared().performChanges({
                let req = PHAssetCreationRequest.forAsset()
                req.addResource(with: url.pathExtension == "gif" ? .photo : .video, fileURL: url, options: nil)
            }) { ok, _ in completion(ok) }
        }
    }
}
