import XCTest
@testable import DrawGuidance

/// Şifre ve e-posta değişikliğini kaydeden sahte Firebase.
private final class FakeChangeAuth: AuthProviding {
    var available = true
    var appleAvailable = false
    var googleAvailable = false
    var emailAvailable: Bool { true }
    var accounts: [String: String] = ["ali@example.com": "eskisifre1"]
    var signedIn: AuthAccount?
    var pendingEmail: String?

    func signIn(_ method: SignInMethod) async throws -> AuthAccount { throw AuthError(reason: .notConfigured) }
    func reauthenticate() async throws -> String? { nil }
    func deleteUser(appleAuthCode: String?) async throws { signedIn = nil }
    func current() -> AuthAccount? { signedIn }
    func idToken(force: Bool) async -> String? { nil }
    func signOut() { signedIn = nil }
    func emailSignIn(email: String, password: String, create: Bool) async throws -> AuthAccount {
        guard accounts[email] == password else { throw AuthError(reason: .wrongPassword) }
        let a = AuthAccount(uid: "uid-ali", displayName: "Ali Kaya", givenName: "Ali", familyName: "Kaya", email: email,
                            emailVerified: true, photoUrl: nil, accountCreatedAt: 1, method: .email)
        signedIn = a
        return a
    }
    func isPasswordUser() -> Bool { signedIn?.method == .email }
    func reauthenticate(password: String) async throws {
        if accounts[signedIn?.email ?? ""] != password { throw AuthError(reason: .wrongPassword) }
    }
    func changePassword(current: String, new: String) async throws {
        try await reauthenticate(password: current)
        accounts[signedIn!.email!] = new
    }
    func changeEmail(current: String, newEmail: String) async throws {
        try await reauthenticate(password: current)
        pendingEmail = newEmail
    }
}

/// v59 K20 (C15) hesap ayarları (Android `V59K20RulesTest` ve `V59K20UiTest` ile aynı denetimler).
@MainActor
final class V59K20Tests: XCTestCase {
    private let orig = AccountForm(given: "Ali", family: "Kaya", day: "1", month: "2", year: "1990", email: "ali@example.com")
    private var today: Date { Calendar(identifier: .gregorian).date(from: DateComponents(year: 2026, month: 12, day: 5))! }

    func testPlanAndValidation() {
        XCTAssertTrue(AccountEdit.plan(original: orig, form: orig, passwordUser: true, today: today).0!.empty)
        var f = orig; f.currentPassword = "x"
        XCTAssertFalse(AccountEdit.dirty(orig, f))
        f = orig; f.given = "Veli"; f.year = "1991"
        let p = AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).0!
        XCTAssertTrue(p.profile && !p.needsReauth)
        f = orig; f.year = "2999"
        XCTAssertEqual(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).1, .birthInvalid)
        f = orig; f.email = "yeni@example.com"
        XCTAssertEqual(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).1, .currentPasswordRequired)
        f.currentPassword = "x"; f.email = "bozuk"
        XCTAssertEqual(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).1, .emailInvalid)
        f = orig; f.newPassword = "kisa"; f.confirmPassword = "kisa"; f.currentPassword = "x"
        XCTAssertEqual(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).1, .passwordShort)
        f.newPassword = "uzunsifre1"; f.confirmPassword = "uzunsifre2"
        XCTAssertEqual(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).1, .passwordMismatch)
        f = orig; f.email = "ALI@example.com"
        XCTAssertNil(AccountEdit.plan(original: orig, form: f, passwordUser: true, today: today).0!.email)
        f = orig; f.email = "yeni@example.com"; f.newPassword = "a"
        XCTAssertTrue(AccountEdit.plan(original: orig, form: f, passwordUser: false, today: today).0!.empty)
        XCTAssertEqual(AccountEdit.initial(given: "Ali", family: "Kaya", birthDate: "1990-02-01", email: "ali@example.com"), orig)
        XCTAssertTrue(AccountSettingsView.isApplePrivateRelay("abc@privaterelay.appleid.com"))
        XCTAssertFalse(AccountSettingsView.isApplePrivateRelay("ali@icloud.com"))
    }

    func testBatchSaveWithReauth() async {
        let auth = FakeChangeAuth()
        let s = AccountStore(auth: auth, defaults: UserDefaults(suiteName: "k20-\(UUID().uuidString)")!)
        await s.emailSignIn(email: "ali@example.com", password: "eskisifre1", confirm: nil, create: false)
        await s.completeBirth(Calendar(identifier: .gregorian).date(from: DateComponents(year: 1990, month: 2, day: 1, hour: 12))!)
        let o = AccountEdit.initial(given: s.user?.givenName, family: s.user?.familyName, birthDate: s.user?.birthDate, email: s.user?.email)
        var f = o
        f.given = "Veli"; f.email = "veli@example.com"; f.newPassword = "yenisifre1"; f.confirmPassword = "yenisifre1"; f.currentPassword = "yanlis"
        // Yanlış şifre: hiçbir şey değişmez
        let wrong = await s.saveAll(original: o, form: f)
        XCTAssertEqual(wrong, "v57_err_wrong_password")
        XCTAssertEqual(s.user?.givenName, "Ali")
        XCTAssertEqual(auth.accounts["ali@example.com"], "eskisifre1")
        XCTAssertNil(auth.pendingEmail)
        // Doğru şifre: hepsi birlikte
        f.currentPassword = "eskisifre1"
        let ok = await s.saveAll(original: o, form: f)
        XCTAssertNil(ok)
        XCTAssertEqual(auth.accounts["ali@example.com"], "yenisifre1")
        XCTAssertEqual(auth.pendingEmail, "veli@example.com")
        XCTAssertEqual(s.user?.givenName, "Veli")
        XCTAssertEqual(s.user?.email, "ali@example.com", "e-posta doğrulanana kadar eski adres")
        XCTAssertEqual(s.message, "v59_account_saved_email_pending")
    }
}
