package com.karapp.drawguidance

import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.account.AccountEdit
import com.karapp.drawguidance.data.account.AccountForm
import com.karapp.drawguidance.data.account.AccountRepository
import com.karapp.drawguidance.data.account.SignInMethod
import com.karapp.drawguidance.data.local.LocalUserDao
import com.karapp.drawguidance.data.local.LocalUserEntity
import com.karapp.drawguidance.ui.screens.account.AccountSettingsScreen
import com.karapp.drawguidance.ui.screens.account.AccountViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * v59 K20 (C15) hesap ayarları: form kuralları (Android ve iOS aynı), toplu kaydetme (şifre, e-posta, profil; Firebase'te
 * mevcut şifreyle yeniden doğrulama), yanlış şifrede hiçbir şey değişmiyor, giriş yöntemine göre bilgi kartı,
 * kaydetmeden çıkışta uyarı.
 */
class V59K20RulesTest {
    private val today = LocalDate.of(2026, 12, 5)
    private val orig = AccountForm("Ali", "Kaya", "1", "2", "1990", "ali@example.com")

    @Test
    fun planAndValidation() {
        assertTrue(AccountEdit.plan(orig, orig, true, today).first!!.empty)
        assertFalse(AccountEdit.dirty(orig, orig.copy(currentPassword = "x")))
        assertTrue(AccountEdit.dirty(orig, orig.copy(given = "Veli")))
        // Profil
        val p = AccountEdit.plan(orig, orig.copy(given = "Veli", year = "1991"), true, today).first!!
        assertTrue(p.profile && !p.needsReauth); assertEquals(LocalDate.of(1991, 2, 1), p.birth)
        assertEquals(AccountEdit.Error.BIRTH_INVALID, AccountEdit.plan(orig, orig.copy(year = "2999"), true, today).second)
        // E-posta ve şifre yalnız e-posta hesabında; mevcut şifre şart
        assertEquals(AccountEdit.Error.CURRENT_PASSWORD_REQUIRED, AccountEdit.plan(orig, orig.copy(email = "yeni@example.com"), true, today).second)
        assertEquals(AccountEdit.Error.EMAIL_INVALID, AccountEdit.plan(orig, orig.copy(email = "bozuk", currentPassword = "x"), true, today).second)
        assertEquals(AccountEdit.Error.PASSWORD_SHORT, AccountEdit.plan(orig, orig.copy(newPassword = "kisa", confirmPassword = "kisa", currentPassword = "x"), true, today).second)
        assertEquals(AccountEdit.Error.PASSWORD_MISMATCH, AccountEdit.plan(orig, orig.copy(newPassword = "uzunsifre1", confirmPassword = "uzunsifre2", currentPassword = "x"), true, today).second)
        val e = AccountEdit.plan(orig, orig.copy(email = " Yeni@Example.com ", newPassword = "uzunsifre1", confirmPassword = "uzunsifre1", currentPassword = "x"), true, today).first!!
        assertEquals("Yeni@Example.com", e.email); assertEquals("uzunsifre1", e.password); assertTrue(e.needsReauth); assertFalse(e.profile)
        // Büyük/küçük harf farkı e-posta değişikliği sayılmaz
        assertNull(AccountEdit.plan(orig, orig.copy(email = "ALI@example.com"), true, today).first!!.email)
        // Google/Apple hesabında e-posta ve şifre alanları yok sayılır
        assertTrue(AccountEdit.plan(orig, orig.copy(email = "yeni@example.com", newPassword = "a"), false, today).first!!.empty)
        // Başlangıç
        assertEquals(orig, AccountEdit.initial("Ali", "Kaya", "1990-02-01", "ali@example.com"))
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V59K20UiTest : V23EditorBase() {
    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    private fun emailUser(): AccountViewModel {
        val auth = TestAccount.auth
        auth.emailAccounts["ali@example.com"] = "eskisifre1"
        auth.passwordUser = true
        val a = com.karapp.drawguidance.data.account.GoogleAccount("uid-ali", "Ali Kaya", "Ali", "Kaya", "ali@example.com", true, null, 1L)
        auth.signedIn = a; auth.account = a
        runBlocking { koin<LocalUserDao>().upsert(LocalUserEntity("u2", "uid-ali", "Ali Kaya", "Ali", "Kaya", "ali@example.com", true, null, 1L, "1990-02-01", true, 1, 1)) }
        return koin()
    }

    private fun user() = runBlocking { koin<LocalUserDao>().get() }

    @Test
    fun batchSaveWithFirebaseReauth() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val vm = emailUser()
        assertEquals(SignInMethod.EMAIL, koin<AccountRepository>().method())
        vm.syncForm(user())
        // Yanlış mevcut şifre: hiçbir şey değişmez, form korunur
        vm.updateForm { it.copy(given = "Veli", newPassword = "yenisifre1", confirmPassword = "yenisifre1", email = "veli@example.com", currentPassword = "yanlis") }
        var ok: Boolean? = null
        compose.runOnUiThread { vm.saveAll { ok = it } }
        waitFor { ok != null }
        assertFalse(ok!!)
        assertEquals(R.string.v57_err_wrong_password, vm.formError.value)
        assertEquals("Ali", user()!!.givenName)
        assertEquals("eskisifre1", TestAccount.auth.emailAccounts["ali@example.com"])
        assertNull(TestAccount.auth.pendingEmail)
        assertTrue(vm.isDirty())
        // Doğru şifre: şifre, e-posta (doğrulama bağlantısı) ve profil birlikte
        ok = null
        vm.updateForm { it.copy(currentPassword = "eskisifre1") }
        compose.runOnUiThread { vm.saveAll { ok = it } }
        waitFor { ok != null }
        assertTrue(ok!!)
        assertEquals("yenisifre1", TestAccount.auth.emailAccounts["ali@example.com"])
        assertEquals("veli@example.com", TestAccount.auth.pendingEmail)
        waitFor { user()!!.givenName == "Veli" }
        // E-posta doğrulanana kadar eski adres kalır; form temiz
        assertEquals("ali@example.com", user()!!.email)
        assertFalse(vm.isDirty())
        assertEquals("", vm.form.value.currentPassword)
        assertEquals(R.string.v59_account_saved_email_pending, vm.state.value.message)
    }

    @Test
    fun unsavedChangesWarnOnLeaveAndProviderCards() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val vm = emailUser()
        var backs = 0
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { AccountSettingsScreen(onBack = { backs++ }, vm = vm) } } }
        waitFor { exists("account_screen") && exists("account_method_email") && exists("account_email_field") }
        assertFalse(exists("account_save_bar"))
        compose.onNodeWithTag("account_given").performScrollTo().performTextReplacement("Can")
        waitFor { exists("account_save_bar") }
        // Mevcut şifre alanı yalnız e-posta ya da şifre değişince
        assertFalse(exists("account_current_password"))
        compose.onNodeWithTag("account_new_password").performScrollTo().performTextReplacement("yenisifre1")
        waitFor { exists("account_current_password") }
        settleFor(300)
        shot("v59-account-email-form")
        // Geri: uyarı → düzenlemeye devam → yine uyarı → kaydetmeden çık
        compose.activity.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { exists("account_unsaved_dialog") }
        shot("v59-account-unsaved")
        compose.onNodeWithTag("account_unsaved_stay").performClick()
        waitFor { !exists("account_unsaved_dialog") }
        assertEquals(0, backs)
        compose.activity.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { exists("account_unsaved_dialog") }
        compose.onNodeWithTag("account_unsaved_leave").performClick()
        waitFor { backs == 1 }
        assertFalse(vm.isDirty())
        assertEquals("Ali", user()!!.givenName)
        // Google hesabı: Google bilgi kartı, e-posta/şifre alanı yok
        TestAccount.auth.passwordUser = false
        TestAccount.auth.methodOverride = SignInMethod.GOOGLE
        val vm2 = koin<AccountViewModel>()
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { AccountSettingsScreen(onBack = {}, vm = vm2) } } }
        waitFor { exists("account_method_google") && exists("account_refresh") }
        assertFalse(exists("account_email_field"))
        // Apple hesabı: Apple bilgi kartı, Google'dan yenile yok
        TestAccount.auth.methodOverride = SignInMethod.APPLE
        val vm3 = koin<AccountViewModel>()
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { AccountSettingsScreen(onBack = {}, vm = vm3) } } }
        waitFor { exists("account_method_apple") && exists("account_provider_card") }
        assertFalse(exists("account_refresh") || exists("account_email_field"))
        settleFor(300)
        shot("v59-account-apple")
    }
}
