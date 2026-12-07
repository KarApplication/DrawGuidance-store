import SwiftUI

/// v59 C9 zorunlu güncelleme (Android `ForceUpdateHost`): yüklü sürüm sunucunun desteklediği en eski sürümden küçükse
/// uygulamanın üstünde kapatılamayan pencere; "Güncelle" App Store sayfasını açar. Sunucunun iletisi varsa o gösterilir.
struct ForceUpdateHost: ViewModifier {
    @ObservedObject var inbox: InboxRepository

    func body(content: Content) -> some View {
        content.overlay {
            if inbox.updateRequired { ForceUpdateView(message: inbox.minSupportedMessage) }
        }
    }
}

struct ForceUpdateView: View {
    var message: String?
    @Environment(\.openURL) private var openURL

    /// App Store sayfası (uygulamanın Apple kimliği).
    static let storeURL = URL(string: "itms-apps://apps.apple.com/app/id6834536997")!

    var body: some View {
        ZStack {
            Color.black.opacity(0.45).ignoresSafeArea()
            VStack(spacing: 16) {
                Image(systemName: "arrow.down.app.fill").font(.system(size: 44)).foregroundStyle(Color.accentColor)
                Text(L("v40_update_required_title")).font(.title3.weight(.semibold)).multilineTextAlignment(.center)
                Text(message ?? NSLocalizedString("ios.inbox.update_required_text", comment: ""))
                    .font(.body).foregroundStyle(.secondary).multilineTextAlignment(.center)
                Button {
                    openURL(Self.storeURL)
                } label: {
                    Text(L("v40_update_now")).frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("force_update_open")
            }
            .padding(24)
            .frame(maxWidth: 380)
            .background(RoundedRectangle(cornerRadius: 22).fill(Color(uiColor: .systemBackground)))
            .padding(24)
        }
        .accessibilityIdentifier("force_update")
        .accessibilityAddTraits(.isModal)
    }
}
