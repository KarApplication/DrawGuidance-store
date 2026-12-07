import XCTest
@testable import DrawGuidance

/// v59 K15 sahte sağlayıcı: bellekte bağlı yöntemler; [collisionOn] yöntemiyle girişte çakışma.
@MainActor
private final class FakeLinkAuth: AuthProviding {
    var available = true
    var appleAvailable = true
    var googleAvailable = true
    var emailAvailable: Bool { true }
    var signedIn: AuthAccount?
    var linkedSet: [SignInMethod] = []
    var collisionOn: SignInMethod?
    var linkFail: AuthError.Reason?
    var pending: AccountLinks.PendingLink?
    var passwords: [String: String] = [:]
    var links = 0
    let base = AuthAccount(uid: "uid-ahmet", displayName: "Ahmet Kar", givenName: "Ahmet", familyName: "Kar", email: "ahmet@example.com",
                           emailVerified: true, photoUrl: nil, accountCreatedAt: 1, method: .google)

    func signIn(_ method: SignInMethod) async throws -> AuthAccount {
        if collisionOn == method {
            collisionOn = nil
            pending = AccountLinks.PendingLink(method: method, email: base.email, createdAt: AccountLinks.nowMs())
            throw AuthError(reason: .accountExists, detail: base.email)
        }
        var a = base; a.method = method
        signedIn = a
        if linkedSet.isEmpty { linkedSet = [method] }
        return a
    }
    func reauthenticate() async throws -> String? { nil }
    func deleteUser(appleAuthCode: String?) async throws { signedIn = nil }
    func current() -> AuthAccount? { signedIn }
    func idToken(force: Bool) async -> String? { nil }
    func signOut() { signedIn = nil; pending = nil }

    func linkedMethods() -> [SignInMethod] { signedIn == nil ? [] : AccountLinks.order.filter { linkedSet.contains($0) } }
    private func add(_ m: SignInMethod) throws {
        guard signedIn != nil else { throw AuthError(reason: .failed) }
        if let f = linkFail { throw AuthError(reason: f) }
        if linkedSet.contains(m) { throw AuthError(reason: .alreadyLinked) }
        linkedSet.append(m); links += 1
    }
    func link(_ method: SignInMethod) async throws { try add(method) }
    func linkPassword(_ password: String) async throws { try add(.email); passwords[signedIn!.email!] = password }
    func unlink(_ method: SignInMethod) async throws {
        guard AccountLinks.canUnlink(linked: linkedMethods(), method) else { throw AuthError(reason: .lastMethod) }
        linkedSet.removeAll { $0 == method }
    }
    func pendingLink() -> AccountLinks.PendingLink? { pending }
    func confirmPendingLink() async throws -> SignInMethod {
        guard let p = pending else { throw AuthError(reason: .failed) }
        pending = nil
        try add(p.method)
        return p.method
    }
    func clearPendingLink() { pending = nil }
}

/// v59 K15 hesap bağlama (Android `V59K15LinksTest` ve `V59K15LinkUiTest` ile aynı denetimler).
@MainActor
final class V59K15Tests: XCTestCase {
    private let birth = Calendar.current.date(from: DateComponents(year: 1990, month: 1, day: 1, hour: 12))!

    private func store(_ auth: FakeLinkAuth) -> AccountStore {
        AccountStore(auth: auth, defaults: UserDefaults(suiteName: "k15-\(UUID().uuidString)")!)
    }

    func testRules() {
        XCTAssertEqual(AccountLinks.linked(["password", "firebase", "google.com"]), [.google, .email])
        for m in AccountLinks.order { XCTAssertEqual(AccountLinks.method(ofProvider: AccountLinks.providerId(m)), m) }
        XCTAssertNil(AccountLinks.method(ofProvider: "phone"))
        XCTAssertEqual(AccountLinks.linkable(linked: [.google], available: [.google, .apple, .email]), [.apple, .email])
        XCTAssertFalse(AccountLinks.canUnlink(linked: [.google], .google))
        XCTAssertFalse(AccountLinks.canUnlink(linked: [.google, .apple], .email))
        XCTAssertTrue(AccountLinks.canUnlink(linked: [.google, .apple], .apple))
        XCTAssertEqual(AccountLinks.alternatives(attempted: .apple, available: [.google, .apple, .email]), [.google, .email])
    }

    func testPendingLink() {
        let p = AccountLinks.PendingLink(method: .apple, email: "Ali@Example.com ", createdAt: 1_000)
        XCTAssertTrue(p.applicable(currentEmail: "ali@example.com", linked: [.google], now: 2_000))
        XCTAssertFalse(p.applicable(currentEmail: "veli@example.com", linked: [.google], now: 2_000))
        XCTAssertFalse(p.applicable(currentEmail: "ali@example.com", linked: [.google, .apple], now: 2_000))
        XCTAssertFalse(p.applicable(currentEmail: "ali@example.com", linked: [.google], now: 1_000 + AccountLinks.pendingTTLms + 1))
        XCTAssertFalse(p.applicable(currentEmail: "ali@example.com", linked: [.google], now: 500))
        XCTAssertTrue(AccountLinks.PendingLink(method: .google, email: nil, createdAt: 0).applicable(currentEmail: "x@y.z", linked: [.apple], now: 10))
    }

    func testLinkAddPasswordUnlink() async {
        let auth = FakeLinkAuth()
        let s = store(auth)
        await s.signIn(.google)
        await s.completeBirth(birth)
        s.refreshLinks()
        XCTAssertEqual(s.linked, [.google])
        await s.unlink(.google)
        XCTAssertEqual(s.linkError, "v59_link_err_last")
        await s.link(.apple)
        XCTAssertEqual(s.linked, [.google, .apple])
        XCTAssertEqual(s.linkInfo, "v59_link_done")
        let short = await s.linkPassword("kisa", confirm: "kisa")
        XCTAssertFalse(short)
        XCTAssertEqual(s.linkError, "v57_password_rule")
        let ok = await s.linkPassword("uzunsifre1", confirm: "uzunsifre1")
        XCTAssertTrue(ok)
        XCTAssertEqual(auth.passwords["ahmet@example.com"], "uzunsifre1")
        await s.unlink(.apple)
        XCTAssertEqual(s.linked, [.google, .email])
        auth.linkFail = .credentialInUse
        await s.link(.apple)
        XCTAssertEqual(s.linkError, "v59_link_err_in_use")
        XCTAssertEqual(s.user?.firebaseUid, "uid-ahmet")
    }

    func testCollisionOffersLinkAfterOldMethod() async {
        let auth = FakeLinkAuth()
        let s = store(auth)
        auth.collisionOn = .apple
        await s.signIn(.apple)
        XCTAssertEqual(s.message, "v59_link_needed_text")
        XCTAssertNil(s.user)
        XCTAssertNotNil(auth.pending)
        await s.signIn(.google)
        await s.completeBirth(birth)
        XCTAssertEqual(s.linkOffer?.method, .apple)
        XCTAssertEqual(auth.links, 0) // onaysız bağlanmaz
        await s.confirmLinkOffer()
        XCTAssertNil(s.linkOffer)
        XCTAssertEqual(s.linked, [.google, .apple])
        XCTAssertEqual(s.message, "v59_link_done")
        XCTAssertEqual(s.user?.firebaseUid, "uid-ahmet")
        // Reddedilen öneri bağlanmaz
        s.signOut()
        auth.collisionOn = .email
        await s.signIn(.email)
        await s.signIn(.google)
        await s.completeBirth(birth)
        XCTAssertEqual(s.linkOffer?.method, .email)
        s.declineLinkOffer()
        XCTAssertNil(s.linkOffer)
        XCTAssertNil(auth.pending)
        XCTAssertFalse(auth.linkedSet.contains(.email))
    }
}
