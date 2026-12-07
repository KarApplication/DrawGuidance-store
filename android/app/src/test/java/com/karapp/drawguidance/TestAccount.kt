package com.karapp.drawguidance

import android.app.Activity
import com.karapp.drawguidance.data.account.AuthException
import com.karapp.drawguidance.data.account.AuthProvider
import com.karapp.drawguidance.data.account.GoogleAccount
import com.karapp.drawguidance.data.sync.FixedConnectivity

/** v33 testlerde bağlantı ve Google girişi (sahte; her test başında [reset]). */
object TestAccount {
    val connectivity = FixedConnectivity(true)
    val auth = FakeAuth()
    /** v39 testlerde haklar elle verilir: eski testler Premium (her şey açık); null gerçek abonelik hesabı. */
    val entitlements = kotlinx.coroutines.flow.MutableStateFlow<com.karapp.drawguidance.data.billing.Entitlements?>(com.karapp.drawguidance.data.billing.Entitlements.premium())

    /** v43 giriş yapılmış yerel kullanıcı (Ayarlar'daki abonelik satırı yalnız girişte görünür). */
    fun signInLocal() = kotlinx.coroutines.runBlocking {
        auth.signedIn = FakeAuth.DEFAULT
        org.koin.core.context.GlobalContext.get().get<com.karapp.drawguidance.data.local.LocalUserDao>().upsert(
            com.karapp.drawguidance.data.local.LocalUserEntity("u1", FakeAuth.DEFAULT.firebaseUid, "Ahmet Kar", "Ahmet", "Kar", "ahmet@example.com", true, null, null, null, true, 1, 1),
        )
    }

    fun reset() {
        entitlements.value = com.karapp.drawguidance.data.billing.Entitlements.premium()
        connectivity.set(true)
        auth.account = FakeAuth.DEFAULT
        auth.signedIn = null
        auth.token = "fake-token"
        auth.failWith = null
        auth.signIns = 0
        auth.reauths = 0
        auth.deletes = 0
        auth.reauthFailWith = null
        auth.deleteFails = false
        auth.methodOverride = null
        auth.pendingEmail = null
        auth.passwordChanges = 0
        auth.emailAccounts.clear()
        auth.emailAccounts["kayitli@example.com"] = "dogru-sifre-1"
        auth.passwordUser = false
        auth.emailVerified = false
        auth.resetSentTo = null
        auth.passwordReauths = 0
        auth.linked.clear()
        auth.linkFailWith = null
        auth.collisionOn = null
        auth.pending = null
        auth.links = 0
    }
}

/** Sahte Google girişi: [account] ile giriş yapılır; jeton [token]. */
class FakeAuth : AuthProvider {
    companion object {
        val DEFAULT = GoogleAccount(
            firebaseUid = "uid-ahmet", displayName = "Ahmet Kar", givenName = "Ahmet", familyName = "Kar",
            email = "ahmet@example.com", emailVerified = true, photoUrl = null, accountCreatedAt = 1_700_000_000_000L,
        )
    }

    @Volatile var account: GoogleAccount = DEFAULT
    @Volatile var signedIn: GoogleAccount? = null
    @Volatile var token: String? = "fake-token"
    @Volatile var failWith: AuthException.Reason? = null
    @Volatile var signIns = 0

    override val available: Boolean = true

    /** v34 hesap silme: yeniden doğrulama ve Firebase silme sayıları; hata anahtarları. */
    @Volatile var reauths = 0
    @Volatile var deletes = 0
    @Volatile var reauthFailWith: AuthException.Reason? = null
    @Volatile var deleteFails = false

    @Volatile var lastMethod: com.karapp.drawguidance.data.account.SignInMethod? = null
    override val appleAvailable: Boolean = true

    override suspend fun signIn(activity: Activity, method: com.karapp.drawguidance.data.account.SignInMethod): GoogleAccount {
        lastMethod = method
        failWith?.let { throw AuthException(it) }
        // v59 K15 aynı e-posta başka yöntemle kayıtlı: denenen yöntem bekletilir
        if (collisionOn == method) {
            collisionOn = null
            pending = com.karapp.drawguidance.data.account.AccountLinks.PendingLink(method, account.email, System.currentTimeMillis())
            throw AuthException(AuthException.Reason.ACCOUNT_EXISTS, account.email)
        }
        signIns++
        signedIn = account
        return account
    }

    override suspend fun reauthenticate(activity: Activity) {
        reauthFailWith?.let { throw AuthException(it) }
        if (signedIn == null) throw AuthException(AuthException.Reason.FAILED, "Oturum yok")
        reauths++
    }

    override suspend fun deleteUser() {
        if (deleteFails) throw AuthException(AuthException.Reason.NETWORK)
        deletes++
        signedIn = null
    }

    override fun current(): GoogleAccount? = signedIn

    override suspend fun idToken(force: Boolean): String? = if (signedIn != null) token else null

    override suspend fun reload(): GoogleAccount? = signedIn?.let { account.also { a -> signedIn = a } }

    override suspend fun signOut() { signedIn = null; passwordUser = false; linked.clear(); pending = null }

    // v57 e-posta ve şifre (bellekte hesaplar)
    val emailAccounts = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile var passwordUser = false
    @Volatile var emailVerified = false
    @Volatile var resetSentTo: String? = null
    @Volatile var passwordReauths = 0

    override val emailAvailable: Boolean = true

    override suspend fun emailSignIn(email: String, password: String, create: Boolean): GoogleAccount {
        if (create) {
            if (emailAccounts.containsKey(email)) throw AuthException(AuthException.Reason.EMAIL_IN_USE)
            emailAccounts[email] = password
        } else if (emailAccounts[email] != password) throw AuthException(AuthException.Reason.WRONG_PASSWORD)
        val a = GoogleAccount("uid-$email", null, null, null, email, emailVerified, null, 1L)
        signedIn = a; account = a; passwordUser = true
        return a
    }

    override suspend fun sendPasswordReset(email: String) { resetSentTo = email }
    override suspend fun sendEmailVerification() {}
    override fun isPasswordUser(): Boolean = passwordUser && signedIn != null
    override suspend fun reauthenticateWithPassword(password: String) {
        if (emailAccounts[signedIn?.email] != password) throw AuthException(AuthException.Reason.WRONG_PASSWORD)
        passwordReauths++
    }

    // v59 C15 giriş yöntemi, e-posta ve şifre değiştirme
    @Volatile var methodOverride: com.karapp.drawguidance.data.account.SignInMethod? = null
    @Volatile var pendingEmail: String? = null
    @Volatile var passwordChanges = 0

    override fun method(): com.karapp.drawguidance.data.account.SignInMethod? = when {
        signedIn == null -> null
        methodOverride != null -> methodOverride
        passwordUser -> com.karapp.drawguidance.data.account.SignInMethod.EMAIL
        else -> lastMethod ?: com.karapp.drawguidance.data.account.SignInMethod.GOOGLE
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String) {
        reauthenticateWithPassword(currentPassword)
        if (newPassword.length < 6) throw AuthException(AuthException.Reason.WEAK_PASSWORD)
        emailAccounts[signedIn!!.email!!] = newPassword
        passwordChanges++
    }

    override suspend fun changeEmail(currentPassword: String, newEmail: String) {
        reauthenticateWithPassword(currentPassword)
        if (emailAccounts.containsKey(newEmail)) throw AuthException(AuthException.Reason.EMAIL_IN_USE)
        pendingEmail = newEmail
    }

    // v59 K15 hesap bağlama (bellekte)
    val linked = java.util.Collections.synchronizedSet(mutableSetOf<com.karapp.drawguidance.data.account.SignInMethod>())
    @Volatile var linkFailWith: AuthException.Reason? = null
    @Volatile var collisionOn: com.karapp.drawguidance.data.account.SignInMethod? = null
    @Volatile var pending: com.karapp.drawguidance.data.account.AccountLinks.PendingLink? = null
    @Volatile var links = 0

    override fun linkedMethods(): List<com.karapp.drawguidance.data.account.SignInMethod> {
        if (signedIn == null) return emptyList()
        if (linked.isEmpty()) method()?.let { linked += it }
        return com.karapp.drawguidance.data.account.SignInMethod.entries.filter { it in linked }
    }

    private fun addLink(m: com.karapp.drawguidance.data.account.SignInMethod) {
        signedIn ?: throw AuthException(AuthException.Reason.FAILED, "Oturum yok")
        linkFailWith?.let { throw AuthException(it) }
        if (m in linkedMethods()) throw AuthException(AuthException.Reason.ALREADY_LINKED)
        linked += m; links++
    }

    override suspend fun link(activity: Activity, method: com.karapp.drawguidance.data.account.SignInMethod): GoogleAccount {
        addLink(method); return signedIn!!
    }

    override suspend fun linkPassword(password: String): GoogleAccount {
        addLink(com.karapp.drawguidance.data.account.SignInMethod.EMAIL)
        emailAccounts[signedIn!!.email!!] = password
        return signedIn!!
    }

    override suspend fun unlink(method: com.karapp.drawguidance.data.account.SignInMethod) {
        if (!com.karapp.drawguidance.data.account.AccountLinks.canUnlink(linkedMethods(), method)) throw AuthException(AuthException.Reason.LAST_METHOD)
        linked -= method
    }

    override fun pendingLink() = pending?.takeUnless { it.expired(System.currentTimeMillis()) }

    override suspend fun confirmPendingLink(): com.karapp.drawguidance.data.account.SignInMethod {
        val p = pending ?: throw AuthException(AuthException.Reason.FAILED)
        pending = null
        addLink(p.method)
        return p.method
    }

    override fun clearPendingLink() { pending = null }
}
