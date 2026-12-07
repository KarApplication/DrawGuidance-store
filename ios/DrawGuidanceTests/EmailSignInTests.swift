import XCTest
@testable import DrawGuidance

/// v57 sahte e-posta girişi: kayıtlı hesaplar bellekte; şifre yanlışsa `wrongPassword`.
@MainActor
private final class FakeEmailAuth: AuthProviding {
    var available = true
    var appleAvailable = false
    var googleAvailable = false
    var emailAvailable: Bool { true }
    var accounts: [String: String] = ["kayitli@example.com": "dogru-sifre"]
    var verified = false
    var signedIn: AuthAccount?
    var resetSentTo: String?
    var reauthPassword: String?

    func signIn(_ method: SignInMethod) async throws -> AuthAccount { throw AuthError(reason: .notConfigured) }
    func reauthenticate() async throws -> String? { nil }
    func deleteUser(appleAuthCode: String?) async throws { signedIn = nil }
    func current() -> AuthAccount? { signedIn.map { var a = $0; a.emailVerified = verified; return a } }
    func idToken(force: Bool) async -> String? { nil }
    func signOut() { signedIn = nil }

    func emailSignIn(email: String, password: String, create: Bool) async throws -> AuthAccount {
        if create {
            if accounts[email] != nil { throw AuthError(reason: .emailInUse) }
            accounts[email] = password
        } else if accounts[email] != password {
            throw AuthError(reason: .wrongPassword)
        }
        let a = AuthAccount(uid: "uid-\(email)", displayName: nil, givenName: nil, familyName: nil, email: email,
                            emailVerified: verified, photoUrl: nil, accountCreatedAt: 1, method: .email)
        signedIn = a
        return a
    }
    func sendPasswordReset(email: String) async throws { resetSentTo = email }
    func sendEmailVerification() async throws {}
    func isPasswordUser() -> Bool { signedIn?.method == .email }
    func reauthenticate(password: String) async throws {
        reauthPassword = password
        if accounts[signedIn?.email ?? ""] != password { throw AuthError(reason: .wrongPassword) }
    }
    func reload() async -> AuthAccount? { current() }
}

@MainActor
final class EmailSignInTests: XCTestCase {
    private func store(_ auth: FakeEmailAuth) -> AccountStore {
        AccountStore(auth: auth, defaults: UserDefaults(suiteName: "email-test-\(UUID().uuidString)")!)
    }

    func testLocalValidation() async {
        let s = store(FakeEmailAuth())
        await s.emailSignIn(email: "gecersiz", password: "12345678", confirm: "12345678", create: true)
        XCTAssertEqual(s.emailError, "v57_email_invalid")
        await s.emailSignIn(email: "a@b.com", password: "kisa", confirm: "kisa", create: true)
        XCTAssertEqual(s.emailError, "v57_password_rule")
        await s.emailSignIn(email: "a@b.com", password: "12345678", confirm: "87654321", create: true)
        XCTAssertEqual(s.emailError, "v57_password_mismatch")
    }

    func testWrongPasswordAndExistingAccount() async {
        let s = store(FakeEmailAuth())
        await s.emailSignIn(email: "kayitli@example.com", password: "yanlis-sifre", confirm: nil, create: false)
        XCTAssertEqual(s.emailError, "v57_err_wrong_password")
        await s.emailSignIn(email: "kayitli@example.com", password: "yeni-sifre-123", confirm: "yeni-sifre-123", create: true)
        XCTAssertEqual(s.emailError, "v57_err_email_in_use")
        XCTAssertNil(s.user)
    }

    func testCreateAsksBirthDateAndResetMail() async {
        let auth = FakeEmailAuth()
        let s = store(auth)
        await s.emailSignIn(email: "yeni@example.com", password: "12345678", confirm: "12345678", create: true)
        XCTAssertNil(s.emailError)
        XCTAssertTrue(s.emailDone)
        XCTAssertEqual(s.pendingBirth?.method, .email)
        await s.completeBirth(Calendar.current.date(from: DateComponents(year: 1990, month: 1, day: 1, hour: 12))!)
        XCTAssertEqual(s.user?.method, .email)
        XCTAssertTrue(s.isPasswordUser)
        // Doğrulanmamış e-posta: satın alma kapalı
        let unverified = await s.subscriptionEmailUnverified()
        XCTAssertTrue(unverified)
        auth.verified = true
        let after = await s.subscriptionEmailUnverified()
        XCTAssertFalse(after)
        await s.sendPasswordReset(email: "yeni@example.com")
        XCTAssertEqual(auth.resetSentTo, "yeni@example.com")
        XCTAssertEqual(s.emailInfo, "v57_reset_sent")
    }

    func testDeleteAsksPassword() async {
        let auth = FakeEmailAuth()
        let s = store(auth)
        await s.emailSignIn(email: "kayitli@example.com", password: "dogru-sifre", confirm: nil, create: false)
        await s.completeBirth(Calendar.current.date(from: DateComponents(year: 1990, month: 1, day: 1, hour: 12))!)
        let noPassword = await s.deleteAccount(password: nil)
        XCTAssertFalse(noPassword)
        XCTAssertEqual(s.message, "account_delete_cancelled")
        let wrong = await s.deleteAccount(password: "yanlis")
        XCTAssertFalse(wrong)
        XCTAssertEqual(auth.reauthPassword, "yanlis")
        XCTAssertNotNil(s.user)
    }
}
