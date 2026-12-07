import Foundation

/// v56 K9 madde 5: "3B çizim oluştur" penceresinin ayarları (yeni çizim açılınca bir kez uygulanır): arka plan, başlangıç
/// düzlemi, görünüm biçimi. v59 C7: başlangıç örnekleri kaldırıldı (örnek çizim yalnız 3B Çizim ekranından ve
/// 3B Çizimlerim'den açılır, `Sketch3Example`).
struct Sketch3Setup {
    var background: Int32 = Sketch3Setup.PAPER
    var plane: PlaneSnap.Preset = .FRONT
    var style: Int = RenderStyle.SOFT

    static let PAPER = Int32(bitPattern: 0xFFF7_F6F2)
    static let BACKGROUNDS: [Int32] = [PAPER, Int32(bitPattern: 0xFFFF_FFFF), Int32(bitPattern: 0xFFE8_EEF5), Int32(bitPattern: 0xFFFF_F3E0), Int32(bitPattern: 0xFF2B_2F36)]
    static var pending: Sketch3Setup?
    static func take() -> Sketch3Setup? { defer { pending = nil }; return pending }
}
