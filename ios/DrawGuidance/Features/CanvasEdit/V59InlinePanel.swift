import SwiftUI

/// v59 K24 alt menüden açılan işlem ayarları ayrı pencere (sheet) yerine alt menüde açılır alan olarak gösterilir
/// (Android `InlineDialog` / `InlineDock`). İçerideki görünüm kapatmak için `inlineClose`'u çağırır (yoksa `dismiss`).
private struct InlineCloseKey: EnvironmentKey { static let defaultValue: (() -> Void)? = nil }

extension EnvironmentValues {
    var inlineClose: (() -> Void)? {
        get { self[InlineCloseKey.self] }
        set { self[InlineCloseKey.self] = newValue }
    }
}

/// Açılır alan kartı: sabit yükseklikte, köşeleri yuvarlak; içerikteki gezinme çubuğu başlık ve düğmeleri taşır.
struct InlinePanelHost<Content: View>: View {
    var height: CGFloat = 320
    let close: () -> Void
    @ViewBuilder var content: () -> Content

    var body: some View {
        content()
            .environment(\.inlineClose, close)
            .frame(maxWidth: 560)
            .frame(height: height)
            .clipShape(RoundedRectangle(cornerRadius: 18))
            .background(RoundedRectangle(cornerRadius: 18).fill(Color(uiColor: .systemBackground)).shadow(color: .black.opacity(0.18), radius: 8, y: 3))
            .padding(.horizontal, 8)
            .padding(.vertical, 6)
            .transition(.move(edge: .bottom).combined(with: .opacity))
            .accessibilityIdentifier("v59_inline_panel")
    }
}

extension View {
    /// Ekranın altında (alt menünün üstünde) açılır alan: `isPresented` doğruyken `content` görünür, tuval kullanılabilir kalır.
    func inlineDock<Content: View>(isPresented: Binding<Bool>, bottomPadding: CGFloat = 88, height: CGFloat = 320,
                                    @ViewBuilder content: @escaping () -> Content) -> some View {
        overlay(alignment: .bottom) {
            if isPresented.wrappedValue {
                InlinePanelHost(height: height, close: { isPresented.wrappedValue = false }, content: content)
                    .padding(.bottom, bottomPadding)
                    .accessibilityIdentifier("v59_inline_dock")
            }
        }
    }
}
