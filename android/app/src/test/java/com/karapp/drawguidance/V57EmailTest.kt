package com.karapp.drawguidance

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.account.AccountRepository
import com.karapp.drawguidance.data.account.AuthException
import com.karapp.drawguidance.data.account.DeleteResult
import com.karapp.drawguidance.data.account.SignInResult
import com.karapp.drawguidance.data.billing.BillingMessage
import com.karapp.drawguidance.data.billing.StoreBilling
import com.karapp.drawguidance.data.settings.ServerConfig
import com.karapp.drawguidance.ui.screens.account.AccountViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** v57 e-posta ve şifreyle giriş (sahte Firebase), doğrulanmamış hesapta satın alma engeli, Huawei derlemesi. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V57EmailTest {
    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()
    private lateinit var server: FakeUserServer
    private val activity by lazy { Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get() }

    @Before fun setUp() {
        TestAccount.reset()
        server = FakeUserServer().start()
        koin<ServerConfig>().update(server.url())
    }

    @After fun tearDown() { server.stop(); TestAccount.reset(); org.koin.core.context.stopKoin() }

    private fun repo() = koin<AccountRepository>()

    @Test fun emailFormat() {
        assertTrue(AccountViewModel.isValidEmail("ahmet@example.com"))
        assertTrue(AccountViewModel.isValidEmail("  a.b+c@alt.example.co  "))
        assertFalse(AccountViewModel.isValidEmail("ahmet"))
        assertFalse(AccountViewModel.isValidEmail("ahmet@example"))
        assertFalse(AccountViewModel.isValidEmail("a b@example.com"))
        assertEquals(8, AccountViewModel.MIN_PASSWORD)
    }

    @Test fun wrongPasswordAndExistingAccount() = runBlocking {
        val wrong = runCatching { repo().emailSignIn("kayitli@example.com", "yanlis", create = false) }.exceptionOrNull()
        assertEquals(AuthException.Reason.WRONG_PASSWORD, (wrong as AuthException).reason)
        val exists = runCatching { repo().emailSignIn("kayitli@example.com", "yeni-sifre-12", create = true) }.exceptionOrNull()
        assertEquals(AuthException.Reason.EMAIL_IN_USE, (exists as AuthException).reason)
    }

    @Test fun createAsksBirthDateThenUnverifiedCannotBuy() = runBlocking {
        val r = repo().emailSignIn("yeni@example.com", "12345678", create = true)
        val acc = (r as SignInResult.NeedsBirthDate).account
        repo().complete(acc, LocalDate.of(1990, 5, 17))
        assertTrue(repo().isPasswordUser())
        assertTrue(repo().needsEmailVerification())
        // Gerçek abonelik hesabı: doğrulanmamış e-postayla satın alma açılmaz
        TestAccount.entitlements.value = null
        val sub = koin<com.karapp.drawguidance.data.billing.SubscriptionRepository>()
        val m = sub.purchase(activity)
        assertTrue("$m", m == BillingMessage.EMAIL_NOT_VERIFIED || m == BillingMessage.STORE_UNAVAILABLE)
        TestAccount.auth.emailVerified = true
        TestAccount.auth.account = TestAccount.auth.account.copy(emailVerified = true)
        TestAccount.auth.signedIn = TestAccount.auth.account
        assertFalse(repo().needsEmailVerification())
        repo().sendPasswordReset("yeni@example.com")
        assertEquals("yeni@example.com", TestAccount.auth.resetSentTo)
    }

    @Test fun deleteAsksPassword() = runBlocking {
        val r = repo().emailSignIn("kayitli@example.com", "dogru-sifre-1", create = false)
        repo().complete((r as SignInResult.NeedsBirthDate).account, LocalDate.of(1990, 5, 17))
        val cancelled = runCatching { repo().deleteAccount(activity, null) }.exceptionOrNull()
        assertEquals(AuthException.Reason.CANCELLED, (cancelled as AuthException).reason)
        val wrong = runCatching { repo().deleteAccount(activity, "yanlis") }.exceptionOrNull()
        assertEquals(AuthException.Reason.WRONG_PASSWORD, (wrong as AuthException).reason)
        assertEquals(DeleteResult.DONE, repo().deleteAccount(activity, "dogru-sifre-1"))
        assertEquals(1, TestAccount.auth.passwordReauths)
        assertEquals(0, TestAccount.auth.reauths)
    }

    @Test fun storeSplitAndStrings() {
        assertEquals("play", StoreBilling.STORE)
        assertEquals("play", BuildConfig.STORE)
        assertTrue(File("src/huawei/java/com/karapp/drawguidance/data/billing/StoreBilling.kt").readText().contains("UnavailableBillingGateway()"))
        assertFalse(File("src/main/java/com/karapp/drawguidance/data/billing/PlayBillingGateway.kt").exists())
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("if (dgStore == \"play\") implementation(libs.billing.ktx)"))
        // v57 metinleri 9 dilde
        for (dir in listOf("values", "values-en", "values-zh", "values-ja", "values-ru", "values-ko", "values-hi", "values-ar", "values-kk")) {
            assertNotNull(dir, File("src/main/res/$dir/strings_v57.xml").takeIf { it.exists() })
        }
        assertTrue(File("src/main/java/com/karapp/drawguidance/security/TalsecGuard.kt").readText().contains("com.huawei.appmarket"))
    }
}
