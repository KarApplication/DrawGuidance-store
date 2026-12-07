import SwiftUI

/// v59 C15 hesap ayarları ekranı (Android `AccountSettingsScreen`): profil başlığı ve giriş yöntemi rozeti, giriş
/// yöntemine göre bilgi kartı (Google, Apple, e-posta), düzenlenebilir bilgiler (e-posta hesabında e-posta ve şifre de)
/// tek "Değişiklikleri kaydet" ile toplu; kaydedilmemiş değişiklikle çıkışta uyarı.
struct AccountSettingsView: View {
    @ObservedObject var account: AccountStore = .shared
    @Environment(\.dismiss) private var dismiss
    @State private var original = AccountForm()
    @State private var form = AccountForm()
    @State private var error: String?
    @State private var leaveAsk = false
    @State private var loadedUid: String?

    private var dirty: Bool { AccountEdit.dirty(original, form) }
    private var passwordUser: Bool { account.user?.method == .email }
    private var needsCurrent: Bool {
        form.email.trimmingCharacters(in: .whitespaces).lowercased() != original.email.trimmingCharacters(in: .whitespaces).lowercased()
            || !form.newPassword.isEmpty || !form.confirmPassword.isEmpty
    }

    static func isApplePrivateRelay(_ email: String?) -> Bool {
        (email ?? "").trimmingCharacters(in: .whitespaces).lowercased().hasSuffix("@privaterelay.appleid.com")
    }

    var body: some View {
        Form {
            if let u = account.user {
                header(u)
                if Self.needsVerify(u) { verifySection }
                providerSection(u)
                // v59 K15 bağlı giriş yöntemleri
                AccountLinksSection(account: account)
                personalSection
                if passwordUser { securitySection }
                Section {
                    if let error {
                        Text(L(error)).font(.footnote).foregroundStyle(.red).accessibilityIdentifier("account_form_error")
                    }
                    if let m = account.message {
                        Text(L(m)).font(.footnote).foregroundStyle(.secondary).accessibilityIdentifier("account_message")
                    }
                    Button { save(then: nil) } label: {
                        Text(L("v59_account_save_changes")).frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(!dirty || account.busy)
                    .accessibilityIdentifier("account_save")
                    if dirty {
                        Button(L("v59_account_discard"), role: .destructive) { form = original; error = nil }
                            .frame(maxWidth: .infinity)
                            .accessibilityIdentifier("account_discard")
                    }
                }
            }
        }
        .navigationTitle(L("account_settings"))
        .navigationBarBackButtonHidden(dirty)
        .toolbar {
            if dirty {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button { leaveAsk = true } label: { Label(L("back"), systemImage: "chevron.left") }
                        .accessibilityIdentifier("account_back")
                }
            }
        }
        .interactiveDismissDisabled(dirty)
        .confirmationDialog(L("v59_account_unsaved_title"), isPresented: $leaveAsk, titleVisibility: .visible) {
            Button(L("v59_account_unsaved_save")) { save(then: { dismiss() }) }
            Button(L("v59_account_unsaved_leave"), role: .destructive) { form = original; dismiss() }
            Button(L("v59_account_unsaved_stay"), role: .cancel) {}
        } message: {
            Text(L("v59_account_unsaved_text"))
        }
        .onAppear { load() }
        .onChange(of: account.user) { _ in load() }
        .linkOfferAlert(account)
        .accessibilityIdentifier("account_screen")
    }

    /// Kayıtlı bilgilerden form (kaydedilmemiş değişiklik varken aynı kullanıcıda dokunulmaz).
    private func load() {
        let u = account.user
        let init_ = AccountEdit.initial(given: u?.givenName, family: u?.familyName, birthDate: u?.birthDate, email: u?.email)
        if loadedUid == u?.firebaseUid && dirty { return }
        loadedUid = u?.firebaseUid
        original = init_
        form = init_
    }

    private func save(then done: (() -> Void)?) {
        let f = form, o = original
        Task {
            if let e = await account.saveAll(original: o, form: f) {
                error = e
                return
            }
            error = nil
            var saved = f
            saved.newPassword = ""; saved.confirmPassword = ""; saved.currentPassword = ""
            // E-posta doğrulanana kadar eski adres kalır
            if AccountEdit.plan(original: o, form: f, passwordUser: passwordUser).0?.email != nil { saved.email = o.email }
            original = saved
            form = saved
            done?()
        }
    }

    // MARK: Bölümler

    private func header(_ u: LocalUser) -> some View {
        Section {
            HStack(spacing: 14) {
                AsyncImage(url: u.photoUrl.flatMap { URL(string: $0) }) { img in
                    img.resizable().scaledToFill()
                } placeholder: {
                    Text(String(u.name.prefix(1)).uppercased()).font(.title.bold()).foregroundStyle(.white)
                        .frame(maxWidth: .infinity, maxHeight: .infinity).background(Color.accentColor)
                }
                .frame(width: 60, height: 60).clipShape(Circle())
                .overlay(Circle().stroke(Color.accentColor, lineWidth: 2))
                VStack(alignment: .leading, spacing: 4) {
                    Text(u.name).font(.title3.weight(.semibold)).lineLimit(1)
                    HStack(spacing: 4) {
                        Text(u.email ?? "").font(.footnote).foregroundStyle(.secondary).lineLimit(1)
                        if u.emailVerified { Image(systemName: "checkmark.seal.fill").font(.caption).foregroundStyle(.tint) }
                    }
                    methodBadge(u.method)
                }
            }
            .padding(.vertical, 4)
        }
        .accessibilityIdentifier("account_header")
    }

    private func methodBadge(_ m: SignInMethod) -> some View {
        let (key, tag): (String, String) = m == .apple ? ("v59_account_method_apple", "apple")
            : (m == .email ? ("v59_account_method_email", "email") : ("v59_account_method_google", "google"))
        return HStack(spacing: 6) {
            switch m {
            case .apple: Image(systemName: "apple.logo")
            case .email: Image(systemName: "envelope.fill")
            default: GoogleMark().frame(width: 12, height: 12)
            }
            Text(L(key))
        }
        .font(.caption.weight(.medium)).foregroundStyle(.tint)
        .padding(.horizontal, 10).padding(.vertical, 4)
        .background(Color.accentColor.opacity(0.12), in: Capsule())
        .accessibilityIdentifier("account_method_\(tag)")
    }

    /// v59 son teslim: doğrulama kartı ve ilk giriş uyarısı yalnız e-postayla (şifreyle) girişte, e-posta doğrulanmamışsa.
    static func needsVerify(_ u: LocalUser) -> Bool {
        u.method == .email && !u.emailVerified && !(u.email ?? "").trimmingCharacters(in: .whitespaces).isEmpty
    }

    private var verifySection: some View {
        Section {
            Label(L("v57_verify_title"), systemImage: "envelope.badge").font(.subheadline.weight(.semibold))
            Text(L("v57_verify_text")).font(.footnote).foregroundStyle(.secondary)
            HStack {
                Button(L("v57_verify_resend")) { Task { await account.resendVerification() } }.buttonStyle(.bordered)
                Button(L("v57_verify_done")) { Task { await account.checkVerified() } }.buttonStyle(.borderedProminent)
            }
            .disabled(account.busy)
        }
        .accessibilityIdentifier("email_verify_card")
    }

    private func providerSection(_ u: LocalUser) -> some View {
        let created = u.accountCreatedAt.map {
            DateFormatter.localizedString(from: Date(timeIntervalSince1970: TimeInterval($0) / 1000), dateStyle: .medium, timeStyle: .none)
        } ?? "—"
        let titleKey = u.method == .apple ? "v59_account_apple_info" : (u.method == .email ? "v59_account_email_info" : "account_google_info")
        let hintKey = u.method == .apple ? "v59_account_apple_info_hint" : (u.method == .email ? "v59_account_email_info_hint" : "account_google_info_hint")
        return Section {
            LabeledContent(L("account_email")) {
                VStack(alignment: .trailing, spacing: 2) {
                    if u.method == .apple && Self.isApplePrivateRelay(u.email) {
                        Text(L("v59_account_apple_private_email")).font(.caption).foregroundStyle(.secondary)
                    }
                    Text(u.email ?? "—").lineLimit(1).truncationMode(.middle)
                    Text(L(u.emailVerified ? "account_email_verified" : "account_email_unverified"))
                        .font(.caption2).foregroundStyle(u.emailVerified ? Color.green : Color.orange)
                }
            }
            .accessibilityIdentifier("account_info_email")
            if u.method == .google {
                LabeledContent(L("account_photo"), value: L(u.photoUrl?.isEmpty == false ? "account_photo_google" : "account_photo_none"))
                    .accessibilityIdentifier("account_info_photo")
            }
            LabeledContent(L("account_created"), value: created).accessibilityIdentifier("account_info_created")
        } header: {
            HStack(spacing: 8) {
                switch u.method {
                case .apple: Image(systemName: "apple.logo")
                case .email: Image(systemName: "envelope.fill")
                default: GoogleMark().frame(width: 14, height: 14)
                }
                Text(L(titleKey))
            }
        } footer: {
            Text(L(hintKey))
        }
        .accessibilityIdentifier("account_provider_card")
    }

    private var personalSection: some View {
        Section(L("account_personal_title")) {
            TextField(L("account_given_name"), text: $form.given).accessibilityIdentifier("account_given")
            TextField(L("account_family_name"), text: $form.family).accessibilityIdentifier("account_family")
            VStack(alignment: .leading, spacing: 6) {
                Text(L("birth_date_label")).font(.caption).foregroundStyle(.secondary)
                HStack {
                    TextField(L("birth_day"), text: $form.day).keyboardType(.numberPad).accessibilityIdentifier("account_birth_day")
                    TextField(L("birth_month"), text: $form.month).keyboardType(.numberPad).accessibilityIdentifier("account_birth_month")
                    TextField(L("birth_year"), text: $form.year).keyboardType(.numberPad).accessibilityIdentifier("account_birth_year")
                }
                if form.year.count == 4 && AccountEdit.parseBirth(form.day, form.month, form.year) == nil {
                    Text(L("birth_date_invalid")).font(.caption).foregroundStyle(.red)
                }
            }
        }
        .onChange(of: form) { _ in error = nil }
    }

    private var securitySection: some View {
        Section {
            TextField(L("account_email"), text: $form.email)
                .keyboardType(.emailAddress).textInputAutocapitalization(.never).autocorrectionDisabled()
                .accessibilityIdentifier("account_email_field")
            SecureField(L("v59_account_new_password"), text: $form.newPassword).textContentType(.newPassword)
                .accessibilityIdentifier("account_new_password")
            SecureField(L("v59_account_confirm_password"), text: $form.confirmPassword).textContentType(.newPassword)
                .accessibilityIdentifier("account_confirm_password")
            if needsCurrent {
                SecureField(L("v59_account_current_password"), text: $form.currentPassword).textContentType(.password)
                    .accessibilityIdentifier("account_current_password")
            }
        } header: {
            Label(L("v59_account_security"), systemImage: "lock.fill")
        } footer: {
            Text(L("v59_account_password_hint"))
        }
    }
}
