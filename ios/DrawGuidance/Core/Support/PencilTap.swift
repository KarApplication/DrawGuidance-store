import UIKit

/// v58 B5.7 Apple Pencil çift dokunma (2. nesil ve Pro): kullanıcının sistem ayarında seçtiği eylem.
/// Silgiye geç ve önceki araca dön, silgi ile çizim aracı arasında geçiş yapar; öteki eylemler yok sayılır.
enum PencilTap: Equatable {
    case switchEraser, switchPrevious, showColorPalette, showInkAttributes, ignore

    static var preferred: PencilTap { of(UIPencilInteraction.preferredTapAction) }

    /// v59 C2 Pencil Pro sıkma: sistem ayarındaki eylem (iOS 17.5 öncesinde yok).
    static var preferredSqueeze: PencilTap {
        if #available(iOS 17.5, *) { return of(UIPencilInteraction.preferredSqueezeAction) }
        return .ignore
    }

    static func of(_ action: UIPencilPreferredAction) -> PencilTap {
        switch action {
        case .switchEraser: return .switchEraser
        case .switchPrevious: return .switchPrevious
        case .showColorPalette: return .showColorPalette
        case .ignore: return .ignore
        default: return .showInkAttributes
        }
    }

    /// Silgi ile çizim aracı arasında geçiş yapar mı.
    var toggles: Bool { self == .switchEraser || self == .switchPrevious }
}
