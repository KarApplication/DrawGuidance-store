import Foundation
import os

/// v64 K14 açılış ölçümü ve ilk kare işareti (Android `platform/Startup.kt`). Süreler süreç başlangıcından itibarendir;
/// Instruments'ta "acilis" işaretleriyle görünür, ilk ekran gelince tek satır günlüğe yazılır.
enum Startup {
    private static let lock = NSLock()
    private static let log = OSLog(subsystem: "com.karapp.drawguidance", category: .pointsOfInterest)
    private static var marks: [(String, Int)] = []
    private static var shown = false

    static func mark(_ name: String) {
        lock.lock(); defer { lock.unlock() }
        if marks.contains(where: { $0.0 == name }) { return }
        marks.append((name, sinceProcessStart()))
        os_signpost(.event, log: log, name: "acilis", "%{public}s", name)
    }

    static func summary() -> String {
        lock.lock(); defer { lock.unlock() }
        return marks.map { "\($0.0) \($0.1) ms" }.joined(separator: ", ")
    }

    /// İlk ekran göründü (bir kez).
    static func firstFrame() {
        lock.lock(); let again = shown; shown = true; lock.unlock()
        if again { return }
        mark("ilk kare")
        AppLog.i("DrawGuidance", "açılış: " + summary())
    }

    /// Ekran oturduktan sonra yapılacak ağır hazırlıklar arasındaki bekleme (Android `IDLE_DELAY_MS`).
    static let IDLE_DELAY_NS: UInt64 = 2_500_000_000
    /// Tuval açıldıktan sonra kütüphanenin kurulması (Android `LIBRARY_WARMUP_MS`).
    static let LIBRARY_WARMUP_NS: UInt64 = 800_000_000

    private static func sinceProcessStart() -> Int {
        var info = kinfo_proc(); var size = MemoryLayout<kinfo_proc>.stride
        var mib: [Int32] = [CTL_KERN, KERN_PROC, KERN_PROC_PID, getpid()]
        guard sysctl(&mib, 4, &info, &size, nil, 0) == 0 else { return 0 }
        let t = info.kp_proc.p_starttime
        let start = Double(t.tv_sec) + Double(t.tv_usec) / 1_000_000
        return max(Int((Date().timeIntervalSince1970 - start) * 1000), 0)
    }
}
