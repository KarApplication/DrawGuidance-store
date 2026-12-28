package com.karapp.drawguidance

import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.account.AccountLinks
import com.karapp.drawguidance.data.account.AccountLinks.PendingLink
import com.karapp.drawguidance.data.account.AccountRepository
import com.karapp.drawguidance.data.account.AuthException
import com.karapp.drawguidance.data.account.SignInMethod
import com.karapp.drawguidance.data.account.SignInMethod.APPLE
import com.karapp.drawguidance.data.account.SignInMethod.EMAIL
import com.karapp.drawguidance.data.account.SignInMethod.GOOGLE
import com.karapp.drawguidance.data.local.LocalUserDao
import com.karapp.drawguidance.ui.screens.account.AccountSettingsScreen
import com.karapp.drawguidance.ui.screens.account.AccountViewModel
import com.karapp.drawguidance.ui.screens.account.SignInOutcome
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config

/** v59 K15 hesap bağlama kuralları (Android ve iOS aynı; Swift `V59K15Tests`). */
class V59K15LinksTest {
    @Test
    fun providerIdsAndLists() {
        assertEquals(listOf(GOOGLE, EMAIL), AccountLinks.linked(listOf("password", "firebase", "google.com")))
        SignInMethod.entries.forEach { assertEquals(it, AccountLinks.methodOf(AccountLinks.providerId(it))) }
        assertNull(AccountLinks.methodOf("phone"))
        assertEquals(listOf(APPLE, EMAIL), AccountLinks.linkable(listOf(GOOGLE), listOf(GOOGLE, APPLE, EMAIL)))
        assertEquals(listOf(EMAIL), AccountLinks.linkable(listOf(GOOGLE), listOf(GOOGLE, EMAIL)))
        assertFalse(AccountLinks.canUnlink(listOf(GOOGLE), GOOGLE))
        assertFalse(AccountLinks.canUnlink(listOf(GOOGLE, APPLE), EMAIL))
        assertTrue(AccountLinks.canUnlink(listOf(GOOGLE, APPLE), APPLE))
        assertEquals(listOf(GOOGLE, EMAIL), AccountLinks.alternatives(APPLE, listOf(GOOGLE, APPLE, EMAIL)))
    }

    @Test
    fun pendingLinkNeedsSameEmailAndExpires() {
        val p = PendingLink(APPLE, "Ali@Example.com ", 1_000L)
        assertTrue(p.applicable("ali@example.com", listOf(GOOGLE), 2_000L))
        assertFalse(p.applicable("veli@example.com", listOf(GOOGLE), 2_000L))
        assertFalse(p.applicable("ali@example.com", listOf(GOOGLE, APPLE), 2_000L))
        assertFalse(p.applicable("ali@example.com", listOf(GOOGLE), 1_000L + AccountLinks.PENDING_TTL_MS + 1))
        assertFalse(p.applicable("ali@example.com", listOf(GOOGLE), 500L))
        assertTrue(PendingLink(GOOGLE, null, 0L).applicable("x@y.z", listOf(APPLE), 10L))
    }

    @Test
    fun outcomes() {
        assertEquals(SignInOutcome.LINK_NEEDED, SignInOutcome.of(AuthException(AuthException.Reason.ACCOUNT_EXISTS), true))
        assertFalse(SignInOutcome.LINK_NEEDED.canRetry)
        assertEquals(SignInOutcome.ACCOUNT_PROBLEM, SignInOutcome.of(AuthException(AuthException.Reason.CREDENTIAL_IN_USE), true))
    }
}

/**
 * v59 K15 arayüz: giriş yöntemleri kartı (bağla, şifre ekle, kaldır, son yöntem kaldırılamaz, başka kullanıcıya bağlı
 * hesap), girişte çakışma → eski yöntemle giriş → onaylı bağlantı; kullanıcı kimliği (uid) ve çizimler aynı kalır.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V59K15LinkUiTest : V23EditorBase() {
    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    @org.junit.Before fun resetAuth() = TestAccount.reset()
    @org.junit.After fun clearAuth() = TestAccount.reset()

    /** Google ile açılmış, doğum tarihi kayıtlı hesap. */
    private fun signedInWithBirth() {
        TestAccount.auth.signedIn = TestAccount.auth.account
        runBlocking {
            koin<LocalUserDao>().upsert(
                com.karapp.drawguidance.data.local.LocalUserEntity("u1", "uid-ahmet", "Ahmet Kar", "Ahmet", "Kar", "ahmet@example.com", true, null, 1L, "1990-02-01", true, 1, 1),
            )
        }
    }

    private fun screen(vm: AccountViewModel) {
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { AccountSettingsScreen(onBack = {}, vm = vm) } } }
        waitFor { exists("account_links_card") }
    }

    @Test
    fun linkCardConnectsAddsPasswordAndRemoves() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        signedInWithBirth()
        val vm = koin<AccountViewModel>()
        screen(vm)
        waitFor { exists("account_link_state_google") && exists("account_link_apple") && exists("account_link_email") }
        // Tek yöntem kaldırılamaz
        assertFalse(exists("account_unlink_google"))
        // Apple bağla
        compose.onNodeWithTag("account_link_apple").performScrollTo().performClick()
        waitFor { vm.links.value.linked == listOf(GOOGLE, APPLE) && exists("account_links_info") }
        assertTrue(exists("account_unlink_google") && exists("account_unlink_apple"))
        // Şifre ekle: kısa şifre reddedilir, doğru şifre bağlanır
        compose.onNodeWithTag("account_link_email").performScrollTo().performClick()
        waitFor { exists("account_add_password") }
        compose.onNodeWithTag("account_add_password_1").performScrollTo().performTextInput("kisa")
        compose.onNodeWithTag("account_add_password_2").performScrollTo().performTextInput("kisa")
        compose.onNodeWithTag("account_add_password_ok").performScrollTo().performClick()
        waitFor { vm.links.value.error == R.string.v57_password_rule }
        vm.linkPassword("uzunsifre1", "uzunsifre1")
        waitFor { EMAIL in vm.links.value.linked && !exists("account_add_password") }
        assertEquals("uzunsifre1", TestAccount.auth.emailAccounts["ahmet@example.com"])
        shot("v59-k15-links")
        // Apple'ı kaldır (onaylı)
        compose.onNodeWithTag("account_unlink_apple").performScrollTo().performClick()
        waitFor { exists("account_unlink_dialog") }
        compose.onNodeWithTag("account_unlink_confirm").performClick()
        waitFor { vm.links.value.linked == listOf(GOOGLE, EMAIL) }
        // Başka kullanıcıya bağlı hesap: anlaşılır ileti
        TestAccount.auth.linkFailWith = AuthException.Reason.CREDENTIAL_IN_USE
        compose.onNodeWithTag("account_link_apple").performScrollTo().performClick()
        waitFor { vm.links.value.error == R.string.v59_link_err_in_use && exists("account_links_error") }
        assertEquals(listOf(GOOGLE, EMAIL), vm.links.value.linked)
        // Kullanıcı aynı: uid ve yerel hesap değişmedi
        assertEquals("uid-ahmet", runBlocking { koin<LocalUserDao>().get() }!!.firebaseUid)
    }

    @Test
    fun collisionThenSignInWithOldMethodOffersLink() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val repo = koin<AccountRepository>()
        // Önce Google ile hesap açılmış (yerel kullanıcı, doğum tarihi var), sonra çıkış
        signedInWithBirth()
        runBlocking { repo.signOut() }
        val vm = koin<AccountViewModel>()
        // Apple ile giriş: bu e-posta Google ile kayıtlı → bağlantı gerekli
        TestAccount.auth.collisionOn = APPLE
        compose.runOnUiThread { vm.signIn(compose.activity, APPLE) }
        waitFor { vm.state.value.signInOutcome == SignInOutcome.LINK_NEEDED }
        assertNotNull(TestAccount.auth.pending)
        compose.runOnUiThread { vm.consumeSignInOutcome() }
        // Google ile giriş: aynı uid; Apple bağlansın mı diye sorulur (onaysız bağlanmaz)
        compose.runOnUiThread { vm.signIn(compose.activity, GOOGLE) }
        waitFor { vm.state.value.signInOutcome == SignInOutcome.SUCCESS }
        assertEquals(APPLE, vm.state.value.linkOffer?.method)
        assertEquals(0, TestAccount.auth.links)
        compose.runOnUiThread { vm.consumeSignInOutcome() }
        screen(vm)
        waitFor { exists("account_link_offer") }
        shot("v59-k15-link-offer")
        compose.onNodeWithTag("account_link_offer_ok").performClick()
        waitFor { vm.links.value.linked == listOf(GOOGLE, APPLE) && vm.state.value.message == R.string.v59_link_done }
        assertEquals("uid-ahmet", repo.user.value?.firebaseUid)
        // Reddedilen öneri bağlanmaz
        runBlocking { repo.signOut() }
        TestAccount.auth.collisionOn = EMAIL
        compose.runOnUiThread { vm.signIn(compose.activity, EMAIL) }
        waitFor { vm.state.value.signInOutcome == SignInOutcome.LINK_NEEDED }
        compose.runOnUiThread { vm.consumeSignInOutcome(); vm.signIn(compose.activity, GOOGLE) }
        waitFor { vm.state.value.linkOffer?.method == EMAIL }
        compose.runOnUiThread { vm.consumeSignInOutcome() }
        waitFor { exists("account_link_offer_no") }
        compose.onNodeWithTag("account_link_offer_no").performClick()
        waitFor { vm.state.value.linkOffer == null }
        assertNull(TestAccount.auth.pending)
        assertFalse(EMAIL in TestAccount.auth.linked)
    }
}
