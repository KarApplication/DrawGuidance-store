import SwiftUI

/// v59 K15 hesap ayarlarındaki "Giriş yöntemleri" bölümü (Android `LinkedMethodsCard`): bağlı yöntemler (son yöntem
/// hariç kaldırılabilir) ve eklenebilecekler (Google, Apple bağla; şifre ekle).
struct AccountLinksSection: View {
    @ObservedObject var account: AccountStore
    @State private var passwordOpen = false
    @State private var pw = ""
    @State private var pw2 = ""
    @State private var confirmUnlink: SignInMethod?

    static func label(_ m: SignInMethod) -> String {
        switch m {
        case .google: return L("v59_account_method_google")
        case .apple: return L("v59_account_method_apple")
        case .email: return L("v59_account_method_email")
        }
    }

    @ViewBuilder static func mark(_ m: SignInMethod) -> some View {
        switch m {
        case .google: GoogleMark().frame(width: 18, height: 18)
        case .apple: Image(systemName: "apple.logo").frame(width: 18)
        case .email: Image(systemName: "envelope.fill").foregroundStyle(.tint).frame(width: 18)
        }
    }

    var body: some View {
        Section {
            ForEach(AccountLinks.order.filter { account.linked.contains($0) || account.availableMethods.contains($0) }, id: \.self) { m in
                row(m)
            }
            if let e = account.linkError {
                Text(L(e)).font(.footnote).foregroundStyle(.red).accessibilityIdentifier("account_links_error")
            }
            if let i = account.linkInfo {
                Text(L(i)).font(.footnote).foregroundStyle(.tint).accessibilityIdentifier("account_links_info")
            }
        } header: {
            Text(L("v59_links_title"))
        } footer: {
            Text(L("v59_links_hint"))
        }
        .onAppear { account.refreshLinks() }
        .accessibilityIdentifier("account_links_card")
        .sheet(isPresented: $passwordOpen) { passwordSheet }
        .alert(confirmUnlink.map { String(format: L("v59_unlink_title"), Self.label($0)) } ?? "", isPresented: Binding(get: { confirmUnlink != nil }, set: { if !$0 { confirmUnlink = nil } })) {
            Button(L("v59_links_remove"), role: .destructive) {
                if let m = confirmUnlink { Task { await account.unlink(m) } }
                confirmUnlink = nil
            }
            Button(L("cancel_button"), role: .cancel) { confirmUnlink = nil }
        } message: {
            Text(L("v59_unlink_text"))
        }
    }

    private func row(_ m: SignInMethod) -> some View {
        let linked = account.linked.contains(m)
        let tag = m.rawValue
        return HStack(spacing: 12) {
            Self.mark(m)
            VStack(alignment: .leading, spacing: 2) {
                Text(Self.label(m))
                Text(L(linked ? "v59_links_linked" : "v59_links_not_linked")).font(.caption)
                    .foregroundStyle(linked ? Color.accentColor : .secondary)
                    .accessibilityIdentifier("account_link_state_\(tag)")
            }
            Spacer()
            if account.linkBusy == m {
                ProgressView()
            } else if linked {
                if AccountLinks.canUnlink(linked: account.linked, m) {
                    Button(L("v59_links_remove"), role: .destructive) { confirmUnlink = m }
                        .buttonStyle(.borderless)
                        .disabled(account.linkBusy != nil)
                        .accessibilityIdentifier("account_unlink_\(tag)")
                }
            } else {
                Button(L(m == .email ? "v59_links_add_password" : "v59_links_connect")) {
                    if m == .email { pw = ""; pw2 = ""; account.linkError = nil; passwordOpen = true } else { Task { await account.link(m) } }
                }
                .buttonStyle(.bordered)
                .disabled(account.linkBusy != nil)
                .accessibilityIdentifier("account_link_\(tag)")
            }
        }
        .accessibilityIdentifier("account_link_row_\(tag)")
    }

    private var passwordSheet: some View {
        NavigationStack {
            Form {
                Section {
                    SecureField(L("v57_password_label"), text: $pw).textContentType(.newPassword).accessibilityIdentifier("account_add_password_1")
                    SecureField(L("v57_password_confirm"), text: $pw2).textContentType(.newPassword).accessibilityIdentifier("account_add_password_2")
                } footer: {
                    Text(String(format: L("v59_add_password_hint"), account.user?.email ?? ""))
                }
                if let e = account.linkError {
                    Text(L(e)).font(.footnote).foregroundStyle(.red)
                }
            }
            .navigationTitle(L("v59_links_add_password"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { passwordOpen = false } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("v59_links_add_password")) {
                        Task { if await account.linkPassword(pw, confirm: pw2) { passwordOpen = false } }
                    }
                    .disabled(account.linkBusy != nil)
                    .accessibilityIdentifier("account_add_password_ok")
                }
            }
        }
        .presentationDetents([.medium])
        .accessibilityIdentifier("account_add_password")
    }
}

/// v59 K15 girişte çakışan yöntemi hesaba bağlama önerisi (onay şart).
struct LinkOfferAlert: ViewModifier {
    @ObservedObject var account: AccountStore

    func body(content: Content) -> some View {
        content.alert(
            account.linkOffer.map { String(format: L("v59_link_offer_title"), AccountLinksSection.label($0.method)) } ?? "",
            isPresented: Binding(get: { account.linkOffer != nil }, set: { if !$0, account.linkOffer != nil { account.declineLinkOffer() } })
        ) {
            Button(L("v59_links_connect")) { Task { await account.confirmLinkOffer() } }
                .accessibilityIdentifier("account_link_offer_ok")
            Button(L("v59_link_offer_no"), role: .cancel) { account.declineLinkOffer() }
                .accessibilityIdentifier("account_link_offer_no")
        } message: {
            Text(account.linkOffer.map { String(format: L("v59_link_offer_text"), AccountLinksSection.label($0.method), AccountLinksSection.label($0.method)) } ?? "")
        }
    }
}

extension View {
    func linkOfferAlert(_ account: AccountStore) -> some View { modifier(LinkOfferAlert(account: account)) }
}
