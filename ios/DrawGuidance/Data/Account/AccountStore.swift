import Foundation
import SwiftUI

/// Cihazdaki kullanıcı kaydı (Android `LocalUserEntity`'nin giriş için gereken kısmı).
struct LocalUser: Codable, Equatable {
    var id: String
    var firebaseUid: String
    var displayName: String?
    var givenName: String?
    var familyName: String?
    var email: String?
    var emailVerified: Bool
    var photoUrl: String?
    var accountCreatedAt: Int64?
    var birthDate: String
    var method: SignInMethod
    var termsAcceptedAt: Int64?
    var termsVersion: String?
    /// Sunucuya yazıldı mı (yazılamadıysa sonraki açılışta yeniden denenir).
    var synced: Bool = false

    var name: String {
        let n = [givenName, familyName].compactMap { $0?.isEmpty == false ? $0 : nil }.joined(separator: " ")
        if !n.isEmpty { return n }
        if let d = displayName, !d.isEmpty { return d }
        return email ?? ""
    }
}

/// Sunucunun kullanıcı uç noktaları (`/api/v1/users/me`, Firebase kimlik jetonuyla). Android `RemoteStore` karşılığı.
struct UserApi {
    static let baseUrl = URL(string: "https://drawapi.ahmetkar.com/")!

    struct RemoteUser: Decodable {
        let id: String
        let firebaseUid: String
        let birthDate: String?
        let termsAcceptedAt: Int64?
        let termsVersion: String?
    }

    struct Body: Encodable {
        let id: String
        let firebaseUid: String
        let displayName: String?
        let givenName: String?
        let familyName: String?
        let email: String?
        let emailVerified: Bool
        let photoUrl: String?
        let accountCreatedAt: Int64?
        let birthDate: String?
        let clientUpdatedAt: Int64
        let termsAcceptedAt: Int64?
        let termsVersion: String?
    }

    enum ApiError: Error { case status(Int), offline }

    var session: URLSession = .shared

    private func request(_ method: String, token: String, body: Data? = nil) -> URLRequest {
        var r = URLRequest(url: Self.baseUrl.appendingPathComponent("api/v1/users/me"), timeoutInterval: 15)
        r.httpMethod = method
        r.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        r.setValue("application/json", forHTTPHeaderField: "Accept")
        if let body { r.httpBody = body; r.setValue("application/json", forHTTPHeaderField: "Content-Type") }
        return r
    }

    private func send(_ r: URLRequest) async throws -> (Data, Int) {
        do {
            let (data, response) = try await session.data(for: r)
            return (data, (response as? HTTPURLResponse)?.statusCode ?? 0)
        } catch {
            throw ApiError.offline
        }
    }

    /// Kayıt yoksa `nil` (404).
    func me(token: String) async throws -> RemoteUser? {
        let (data, code) = try await send(request("GET", token: token))
        if code == 404 { return nil }
        guard (200..<300).contains(code) else { throw ApiError.status(code) }
        return try JSONDecoder().decode(RemoteUser.self, from: data)
    }

    func put(_ u: LocalUser, token: String) async throws -> RemoteUser {
        let body = Body(id: u.id, firebaseUid: u.firebaseUid, displayName: u.displayName, givenName: u.givenName,
                        familyName: u.familyName, email: u.email, emailVerified: u.emailVerified, photoUrl: u.photoUrl,
                        accountCreatedAt: u.accountCreatedAt, birthDate: u.birthDate,
                        clientUpdatedAt: Int64(Date().timeIntervalSince1970 * 1000),
                        termsAcceptedAt: u.termsAcceptedAt, termsVersion: u.termsVersion)
        let (data, code) = try await send(request("PUT", token: token, body: try JSONEncoder().encode(body)))
        guard (200..<300).contains(code) else { throw ApiError.status(code) }
        return try JSONDecoder().decode(RemoteUser.self, from: data)
    }

    func delete(token: String) async throws {
        let (_, code) = try await send(request("DELETE", token: token))
        guard (200..<300).contains(code) || code == 404 else { throw ApiError.status(code) }
    }
}

/// Hesap durumu (Android `AccountRepository` + `AccountViewModel`): Google ya da Apple ile giriş, ilk girişte doğum
/// tarihi ve kullanım şartları onayı, sunucuya kayıt, çıkış ve hesap silme.
@MainActor
final class AccountStore: ObservableObject {
    static let shared = AccountStore(auth: FirebaseAuthService.shared)
    /// Android `LegalTexts.VERSION` ile aynı.
    static let TERMS_VERSION = "2026-10-25"
    private static let KEY = "account.user"

    @Published private(set) var user: LocalUser?
    @Published private(set) var busy = false
    /// Son iletinin metin anahtarı ve ayrıntısı.
    @Published var message: String?
    @Published var detail: String?
    /// İlk girişte doğum tarihi bekleyen hesap.
    @Published var pendingBirth: AuthAccount?
    @Published private(set) var lastMethod: SignInMethod = .google

    let auth: AuthProviding
    var api = UserApi()
    private let defaults: UserDefaults

    init(auth: AuthProviding, defaults: UserDefaults = .standard) {
        self.auth = auth
        self.defaults = defaults
        if let data = defaults.data(forKey: Self.KEY), let u = try? JSONDecoder().decode(LocalUser.self, from: data) {
            user = u
        }
    }

    var available: Bool { auth.available }

    private func store(_ u: LocalUser?) {
        user = u
        if let u, let data = try? JSONEncoder().encode(u) { defaults.set(data, forKey: Self.KEY) } else { defaults.removeObject(forKey: Self.KEY) }
        // Giriş/çıkış: abonelik sunucudan yeniden okunur (uid değişmediyse bir şey yapmaz)
        if self === AccountStore.shared {
            Task { await SubscriptionStore.shared.accountChanged() }
            // v58 A2 gelen kutusu: çıkışta cihazın hesapla bağı kaldırılır, girişte hemen bir tur
            InboxCenter.accountChanged(uid: u?.firebaseUid)
        }
    }

    /// Açılışta: Firebase oturumu kapandıysa cihazdaki kayıt da kapanır; sunucuya yazılmamışsa yeniden denenir.
    func restore() async {
        guard let u = user else { return }
        if auth.available, auth.current()?.uid != u.firebaseUid { store(nil); return }
        if !u.synced { await push() }
    }

    func signIn(_ method: SignInMethod) async {
        if busy { return }
        busy = true; message = nil; detail = nil; lastMethod = method
        defer { busy = false }
        do {
            try await finish(try await auth.signIn(method))
        } catch let e as AuthError {
            message = e.messageKey; detail = e.detail
        } catch {
            message = "account_error_failed"; detail = error.localizedDescription
        }
    }

    // MARK: v57 e-posta ve şifre

    /// E-posta penceresinin hatası ve bilgisi (metin anahtarı; bilgi `%1$s` e-postayla).
    @Published var emailError: String?
    @Published var emailInfo: String?
    /// Giriş tamamlandı ya da doğum tarihi bekleniyor: e-posta penceresi kapanır.
    @Published var emailDone = false

    static let MIN_PASSWORD = 8

    static func isValidEmail(_ s: String) -> Bool {
        s.trimmingCharacters(in: .whitespacesAndNewlines).range(of: #"^[^@\s]+@[^@\s]+\.[^@\s]{2,}$"#, options: .regularExpression) != nil
    }

    var emailAvailable: Bool { auth.emailAvailable }
    var isPasswordUser: Bool { auth.isPasswordUser() }

    /// E-posta ve şifreyle giriş ya da hesap oluşturma (yerel denetimler: e-posta biçimi, en az 8 karakter, şifre tekrarı).
    func emailSignIn(email: String, password: String, confirm: String?, create: Bool) async {
        if busy { return }
        emailError = nil; emailInfo = nil; emailDone = false
        if !Self.isValidEmail(email) { emailError = "v57_email_invalid"; return }
        if create && password.count < Self.MIN_PASSWORD || password.isEmpty { emailError = "v57_password_rule"; return }
        if create && confirm != password { emailError = "v57_password_mismatch"; return }
        busy = true; message = nil; detail = nil; lastMethod = .email
        defer { busy = false }
        do {
            try await finish(try await auth.emailSignIn(email: email, password: password, create: create))
            // Doğum tarihi penceresi e-posta penceresi kapandıktan sonra açılır (iki pencere aynı anda açılamaz)
            let birth = pendingBirth
            pendingBirth = nil
            emailDone = true
            if let birth {
                try? await Task.sleep(nanoseconds: 700_000_000)
                pendingBirth = birth
            }
        } catch let e as AuthError {
            emailError = e.messageKey; detail = e.detail
            // v59 K15 bu e-posta Google/Apple ile kayıtlı olabilir: o yöntemle girince şifre hesaba eklenebilir
            if create && e.reason == .emailInUse { emailInfo = "v59_link_email_hint" }
        } catch {
            emailError = "account_error_failed"
        }
    }

    /// "Şifremi unuttum" (hesap yoksa da "gönderildi" denir; adresin kayıtlı olup olmadığı açığa çıkmaz).
    func sendPasswordReset(email: String) async {
        emailError = nil; emailInfo = nil
        guard Self.isValidEmail(email) else { emailError = "v57_email_invalid"; return }
        busy = true
        defer { busy = false }
        do {
            try await auth.sendPasswordReset(email: email)
            emailInfo = "v57_reset_sent"
        } catch let e as AuthError where e.reason == .wrongPassword {
            emailInfo = "v57_reset_sent"
        } catch let e as AuthError {
            emailError = e.messageKey
        } catch {
            emailError = "account_error_failed"
        }
    }

    func resendVerification() async {
        do { try await auth.sendEmailVerification(); message = "v57_verify_sent" } catch let e as AuthError { message = e.messageKey } catch { message = "account_error_failed" }
    }

    /// "Doğruladım": Firebase'ten güncel durum alınır ve cihazdaki kayda yazılır.
    func checkVerified() async {
        busy = true
        defer { busy = false }
        let a = await auth.reload()
        if var u = user, let a, a.uid == u.firebaseUid {
            u.emailVerified = a.emailVerified
            u.synced = false
            store(u)
            await push()
        }
        message = (a?.emailVerified ?? false) ? "v57_verify_ok" : "v57_verify_still"
    }

    /// Girişin ortak sonu: sunucuda ya da cihazda doğum tarihi varsa giriş biter, yoksa doğum tarihi sorulur.
    private func finish(_ account: AuthAccount) async throws {
        do {
            let remote = await fetchRemote()
            let previous = user?.firebaseUid == account.uid ? user : nil
            if let birth = previous?.birthDate ?? remote?.birthDate {
                save(account, birth: birth, id: remote?.id ?? previous?.id, terms: nil, remote: remote)
                message = "account_signed_in"
                offerPendingLink()
                await push()
            } else {
                pendingBirth = account
            }
        }
    }

    /// İlk girişte doğum tarihi ve kullanım şartları onayıyla girişi tamamlar.
    func completeBirth(_ date: Date) async {
        guard let account = pendingBirth else { return }
        guard date <= Date() else { message = "birth_date_invalid"; return }
        pendingBirth = nil
        save(account, birth: Self.isoDate(date), id: nil, terms: Self.TERMS_VERSION, remote: nil)
        message = "account_signed_in"
        offerPendingLink()
        await push()
    }

    /// Doğum tarihi verilmezse giriş tamamlanmaz (oturum kapatılır).
    func cancelBirth() {
        pendingBirth = nil
        auth.signOut()
    }

    // MARK: v59 K15 hesap bağlama

    @Published private(set) var linked: [SignInMethod] = []
    @Published private(set) var linkBusy: SignInMethod?
    @Published var linkError: String?
    @Published var linkInfo: String?
    /// Girişten sonra önerilen bağlantı (onaylanınca hesaba bağlanır).
    @Published var linkOffer: AccountLinks.PendingLink?

    var availableMethods: [SignInMethod] {
        AccountLinks.order.filter { m in
            switch m {
            case .google: return auth.googleAvailable
            case .apple: return auth.appleAvailable
            case .email: return auth.emailAvailable
            }
        }
    }

    func refreshLinks() { linked = auth.linkedMethods() }

    private func offerPendingLink() {
        guard let p = auth.pendingLink(), let a = auth.current() else { linkOffer = nil; return }
        linkOffer = p.applicable(currentEmail: a.email, linked: auth.linkedMethods(), now: AccountLinks.nowMs()) ? p : nil
    }

    private func runLink(_ m: SignInMethod, done: String, _ op: () async throws -> Void) async -> Bool {
        guard linkBusy == nil else { return false }
        linkBusy = m; linkError = nil; linkInfo = nil
        defer { linkBusy = nil; refreshLinks() }
        do {
            try await op()
            linkInfo = done
            await checkVerifiedQuietly()
            return true
        } catch let e as AuthError {
            linkError = e.reason == .cancelled ? "account_error_cancelled" : e.messageKey
        } catch {
            linkError = "account_error_failed"
        }
        return false
    }

    func link(_ m: SignInMethod) async { _ = await runLink(m, done: "v59_link_done") { try await auth.link(m) } }

    /// Şifre ekleme (en az 8 karakter, iki alan aynı). Başarıda true.
    func linkPassword(_ password: String, confirm: String) async -> Bool {
        if password.count < Self.MIN_PASSWORD { linkError = "v57_password_rule"; return false }
        if password != confirm { linkError = "v57_password_mismatch"; return false }
        return await runLink(.email, done: "v59_link_done") { try await auth.linkPassword(password) }
    }

    func unlink(_ m: SignInMethod) async { _ = await runLink(m, done: "v59_unlink_done") { try await auth.unlink(m) } }

    func confirmLinkOffer() async {
        guard let offer = linkOffer else { return }
        linkOffer = nil
        _ = await runLink(offer.method, done: "v59_link_done") { _ = try await auth.confirmPendingLink() }
        message = linkError ?? "v59_link_done"
    }

    func declineLinkOffer() {
        auth.clearPendingLink()
        linkOffer = nil
    }

    /// Bağlamadan sonra Firebase'teki güncel e-posta doğrulaması cihazdaki kayda yazılır.
    private func checkVerifiedQuietly() async {
        guard let a = await auth.reload(), var u = user, a.uid == u.firebaseUid, u.emailVerified != a.emailVerified else { return }
        u.emailVerified = a.emailVerified
        u.synced = false
        store(u)
    }

    func signOut() {
        linkOffer = nil
        auth.signOut()
        store(nil)
        message = "account_signed_out"; detail = nil
    }

    /// Hesap silme: kimlik yeniden doğrulanır, sunucudaki kayıt silinir, Firebase kullanıcısı (Apple'da Apple jetonları
    /// geri alınarak) silinir, cihazdaki kayıt kalkar. Sunucuya ulaşılamazsa hiçbir şey silinmez.
    func deleteAccount(password: String? = nil) async -> Bool {
        guard user != nil, !busy else { return false }
        busy = true; message = nil; detail = nil
        defer { busy = false }
        let appleCode: String?
        do {
            // v57 e-posta hesabında şifre yeniden sorulur
            if auth.isPasswordUser() {
                guard let password, !password.isEmpty else { throw AuthError(reason: .cancelled) }
                try await auth.reauthenticate(password: password)
                appleCode = nil
            } else {
                appleCode = try await auth.reauthenticate()
            }
        } catch let e as AuthError {
            message = e.reason == .cancelled ? "account_delete_cancelled" : e.messageKey; detail = e.detail
            return false
        } catch {
            message = "account_delete_cancelled"; return false
        }
        guard let token = await auth.idToken(force: true) else { message = "account_delete_server_failed"; return false }
        do {
            try await api.delete(token: token)
        } catch {
            message = "account_delete_server_failed"; return false
        }
        do {
            try await auth.deleteUser(appleAuthCode: appleCode)
            message = "account_deleted"
        } catch {
            auth.signOut()
            message = "account_delete_partial"
        }
        store(nil)
        return true
    }

    // MARK: İç

    private func fetchRemote() async -> UserApi.RemoteUser? {
        guard let token = await auth.idToken(force: false) else { return nil }
        return try? await api.me(token: token)
    }

    private func save(_ a: AuthAccount, birth: String, id: String?, terms: String?, remote: UserApi.RemoteUser?) {
        let previous = user?.firebaseUid == a.uid ? user : nil
        let now = Int64(Date().timeIntervalSince1970 * 1000)
        store(LocalUser(
            id: id ?? UUID().uuidString.lowercased(), firebaseUid: a.uid,
            displayName: a.displayName ?? previous?.displayName,
            givenName: a.givenName ?? previous?.givenName, familyName: a.familyName ?? previous?.familyName,
            email: a.email, emailVerified: a.emailVerified, photoUrl: a.photoUrl, accountCreatedAt: a.accountCreatedAt,
            birthDate: birth, method: a.method,
            termsAcceptedAt: terms != nil ? now : (previous?.termsAcceptedAt ?? remote?.termsAcceptedAt),
            termsVersion: terms ?? previous?.termsVersion ?? remote?.termsVersion,
            synced: false
        ))
    }

    /// Cihazdaki kaydı sunucuya yazar (başarısızsa sonraki açılışta yeniden denenir).
    func push() async {
        guard var u = user, let token = await auth.idToken(force: false) else { return }
        guard let remote = try? await api.put(u, token: token) else { return }
        u.id = remote.id
        u.synced = true
        if user?.firebaseUid == u.firebaseUid { store(u) }
    }

    // MARK: v59 C15 hesap ayarları

    /// Ad, soyad ve doğum tarihi (cihazda hemen, sunucuya `push`).
    func updateProfile(given: String, family: String, birth: Date?) async {
        guard var u = user else { return }
        let g = given.trimmingCharacters(in: .whitespaces), f = family.trimmingCharacters(in: .whitespaces)
        u.givenName = g.isEmpty ? nil : g
        u.familyName = f.isEmpty ? nil : f
        let display = [u.givenName, u.familyName].compactMap { $0 }.joined(separator: " ")
        if !display.isEmpty { u.displayName = display }
        if let birth { u.birthDate = Self.isoDate(birth) }
        u.synced = false
        store(u)
        await push()
    }

    /// Formdaki bütün değişiklikler birlikte (Android `AccountViewModel.saveAll`): e-posta, şifre (mevcut şifreyle
    /// yeniden doğrulamadan sonra; Firebase), profil. Firebase adımı başarısızsa hiçbir şey kaydedilmez. Hata anahtarı
    /// ya da nil döner; e-posta değiştiyse [message] doğrulama bağlantısının gönderildiğini söyler.
    func saveAll(original: AccountForm, form: AccountForm) async -> String? {
        let (plan, error) = AccountEdit.plan(original: original, form: form, passwordUser: user?.method == .email)
        if let error { return error.messageKey }
        guard let plan, !plan.empty else { return nil }
        if busy { return nil }
        busy = true; message = nil; detail = nil
        defer { busy = false }
        do {
            // Önce e-posta (adres doğrulanana kadar değişmez), sonra şifre (önce şifre değişirse e-postanın yeniden
            // doğrulaması eski şifreyle başarısız olur)
            if let e = plan.email { try await auth.changeEmail(current: form.currentPassword, newEmail: e) }
            if let p = plan.password { try await auth.changePassword(current: form.currentPassword, new: p) }
            if plan.profile {
                await updateProfile(given: form.given, family: form.family,
                                    birth: plan.birth ?? AccountEdit.parseBirth(form.day, form.month, form.year))
            }
            message = plan.email != nil ? "v59_account_saved_email_pending" : "account_saved"
            return nil
        } catch let e as AuthError {
            return e.messageKey
        } catch {
            return "account_error_failed"
        }
    }

    static func isoDate(_ d: Date) -> String {
        let f = DateFormatter()
        f.calendar = Calendar(identifier: .gregorian)
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f.string(from: d)
    }
}

/// Abonelik sunucu doğrulaması için hesap (Firebase uid ve kimlik jetonu).
extension AccountStore: SubscriptionAccount {
    var subscriptionUid: String? { user?.firebaseUid }
    func subscriptionIdToken(force: Bool) async -> String? { await auth.idToken(force: force) }
    func subscriptionEmailUnverified() async -> Bool {
        guard auth.isPasswordUser() else { return false }
        if auth.current()?.emailVerified == true { return false }
        return !((await auth.reload())?.emailVerified ?? false)
    }
}
