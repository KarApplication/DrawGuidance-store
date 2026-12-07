import Foundation
import os

/// v59 madde 5: dönen videonun kareleri cihazın bütün çekirdeklerinde aynı anda çizilir, kodlayıcıya sırayla verilir
/// (Android `VideoFrames`). Kareler bağımsızdır (kamera yolu önceden hesaplanır, yazılımla çizici durumsuzdur).
enum VideoFrames {
    static let MAX_WORKERS = 8
    /// Bir karenin çiziminde piksel başına yaklaşık bellek (bayt).
    static let BYTES_PER_PIXEL = 40

    /// Cihaza göre iş parçacığı sayısı: çekirdeklerin biri arayüze bırakılır; uygulamanın kullanabileceği belleğin yarısına
    /// sığacak kadar kare aynı anda çizilir.
    static func workersFor(_ width: Int, _ height: Int, cores: Int = ProcessInfo.processInfo.activeProcessorCount,
                           freeBytes: Int = VideoFrames.freeMemory()) -> Int {
        let perFrame = width * height * BYTES_PER_PIXEL
        let byMemory = perFrame <= 0 ? 1 : (freeBytes / 2) / perFrame
        let byCores = max(cores - 1, 1)
        return max(1, min(byMemory - 1, byCores, MAX_WORKERS))
    }

    /// Uygulamanın daha kullanabileceği bellek (iOS: işletim sisteminin bildirdiği; bilinmiyorsa 1 GB).
    static func freeMemory() -> Int {
        #if os(iOS)
        let v = os_proc_available_memory()
        if v > 0 { return Int(v) }
        #endif
        return 1 << 30
    }

    /// Sırayla istenen kareleri önden, `workers` kadarını aynı anda çizen ara bellek. `get(i)` artan sırayla çağrılır.
    final class Prefetcher<T> {
        private let count: Int, workers: Int
        private let frame: (Int) -> T
        private var cache: [Int: T] = [:]

        init(count: Int, workers: Int, frame: @escaping (Int) -> T) {
            self.count = count; self.workers = max(1, min(workers, VideoFrames.MAX_WORKERS)); self.frame = frame
        }

        func get(_ i: Int) -> T {
            if let v = cache.removeValue(forKey: i) { return v }
            if workers == 1 { return frame(i) }
            let n = min(workers, count - i)
            var out = [T?](repeating: nil, count: n)
            let f = frame
            out.withUnsafeMutableBufferPointer { buf in
                let base = buf
                DispatchQueue.concurrentPerform(iterations: n) { j in base[j] = f(i + j) }
            }
            if n > 1 { for j in 1..<n { cache[i + j] = out[j]! } }
            return out[0]!
        }
    }
}
