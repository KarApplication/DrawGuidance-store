package com.karapp.drawguidance.ui.screens.account

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.account.AccountRepository
import com.karapp.drawguidance.data.account.AuthException
import com.karapp.drawguidance.data.account.GoogleAccount
import com.karapp.drawguidance.data.account.SignInMethod
import com.karapp.drawguidance.data.account.SignInResult
import com.karapp.drawguidance.data.catalog.CatalogStore
import com.karapp.drawguidance.data.local.LocalUserEntity
import com.karapp.drawguidance.data.sync.SyncEngine
import com.karapp.drawguidance.data.sync.SyncTypes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** v33 hesap ekranlarının durumu: giriş sürüyor mu, doğum tarihi bekleniyor mu, gösterilecek ileti. */
data class AccountUiState(
    val busy: Boolean = false,
    /** İlk girişte doğum tarihi sorulacak hesap. */
    val pendingBirth: GoogleAccount? = null,
    /** Kullanıcıya gösterilecek ileti (string kaynağı). */
    val message: Int? = null,
    /** v34 hesap siliniyor. */
    val deleting: Boolean = false,
    /** v34 hesap silindi (hesap ayarları kapanır). */
    val deleted: Boolean = false,
    /** v35 hatanın ayrıntısı (ör. Google hata kodu); iletinin altında gösterilir. */
    val detail: String? = null,
    /** v40 giriş denemesinin sonucu (sonuç penceresi; kapatılınca null). */
    val signInOutcome: SignInOutcome? = null,
    /** v59 K15 girişten sonra önerilen bağlantı (girişte çakışan yöntem; onaylanınca hesaba bağlanır). */
    val linkOffer: com.karapp.drawguidance.data.account.AccountLinks.PendingLink? = null,
)

/** v59 K15 hesap ayarlarındaki "Giriş yöntemleri" kartı. */
data class LinksUiState(
    val linked: List<SignInMethod> = emptyList(),
    val available: List<SignInMethod> = emptyList(),
    val busy: SignInMethod? = null,
    /** Şifre ekleme penceresi açık. */
    val passwordOpen: Boolean = false,
    val error: Int? = null,
    val info: Int? = null,
)

/** v57 e-posta ve şifreyle giriş penceresinin durumu. */
data class EmailUiState(
    val open: Boolean = false,
    val busy: Boolean = false,
    /** Hata iletisi (string kaynağı). */
    val error: Int? = null,
    val detail: String? = null,
    /** Bilgi iletisi (ör. sıfırlama e-postası gönderildi; %1$s: e-posta). */
    val info: Int? = null,
    val infoArg: String? = null,
)

/**
 * v33 Ayarlar'daki hesap kartı, hesap ayarları sayfası ve ana sayfadaki profil: Google ile giriş/çıkış, doğum tarihi,
 * ad-soyad, hesabı silme (v34; hesabı değiştir kaldırıldı); sunucu eşitleme durumu (bekleyen işler, katalog).
 */
class AccountViewModel(
    private val account: AccountRepository,
    private val engine: SyncEngine,
    private val catalog: com.karapp.drawguidance.data.catalog.CatalogSyncer,
    private val store: CatalogStore,
) : ViewModel() {
    val user: StateFlow<LocalUserEntity?> get() = account.user
    /** Giriş yapılmış ve internet var. */
    val active: StateFlow<LocalUserEntity?> get() = account.active
    val online: StateFlow<Boolean> get() = account.online
    val available: Boolean get() = account.available
    val appleAvailable: Boolean get() = account.appleAvailable
    /** v57 Google düğmesi (Google Play hizmetleri olmayan cihazda gizli). */
    val googleAvailable: Boolean get() = account.googleAvailable
    /** v57 e-posta ile giriş düğmesi. */
    val emailAvailable: Boolean get() = account.emailAvailable

    /** v57 açık oturum e-posta/şifre hesabı mı. */
    fun isPasswordUser(): Boolean = account.isPasswordUser()

    private val _email = MutableStateFlow(EmailUiState())
    val email: StateFlow<EmailUiState> = _email.asStateFlow()

    fun openEmail() { _email.value = EmailUiState(open = true) }
    fun closeEmail() { if (!_email.value.busy) _email.value = EmailUiState() }

    /**
     * v57 e-posta ve şifreyle giriş ya da hesap oluşturma. Yerel denetimler: geçerli e-posta, en az 8 karakterli şifre,
     * hesap oluştururken iki şifre aynı. İlk girişte doğum tarihi sorulur (Google ile aynı).
     */
    fun emailSubmit(email: String, password: String, confirm: String?, create: Boolean) {
        if (_email.value.busy) return
        val error = when {
            !isValidEmail(email) -> R.string.v57_email_invalid
            create && password.length < MIN_PASSWORD -> R.string.v57_password_rule
            !create && password.isEmpty() -> R.string.v57_password_rule
            create && confirm != password -> R.string.v57_password_mismatch
            else -> null
        }
        if (error != null) { _email.value = _email.value.copy(error = error, detail = null, info = null); return }
        lastMethod = SignInMethod.EMAIL
        _email.value = _email.value.copy(busy = true, error = null, detail = null, info = null)
        viewModelScope.launch {
            try {
                val r = account.emailSignIn(email, password, create)
                _email.value = EmailUiState()
                _state.value = when (r) {
                    is SignInResult.Done -> AccountUiState(message = R.string.account_signed_in, signInOutcome = SignInOutcome.SUCCESS, linkOffer = account.pendingLinkOffer())
                    is SignInResult.NeedsBirthDate -> AccountUiState(pendingBirth = r.account)
                }
            } catch (e: AuthException) {
                com.karapp.drawguidance.diagnostics.AppLog.w(TAG, "e-posta girişi: ${e.reason}")
                _email.value = _email.value.copy(
                    busy = false, error = emailMessageOf(e.reason), detail = e.message?.takeIf { it != e.reason.name },
                    // v59 K15 bu e-posta Google/Apple ile kayıtlı olabilir: o yöntemle girince şifre hesaba eklenebilir
                    info = if (create && e.reason == AuthException.Reason.EMAIL_IN_USE) R.string.v59_link_email_hint else null,
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _email.value = _email.value.copy(busy = false, error = R.string.account_error_failed, detail = e.message)
            }
        }
    }

    /** v57 "Şifremi unuttum": Firebase sıfırlama e-postası. */
    fun sendPasswordReset(email: String) {
        if (_email.value.busy) return
        if (!isValidEmail(email)) { _email.value = _email.value.copy(error = R.string.v57_email_invalid, info = null); return }
        _email.value = _email.value.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            _email.value = try {
                account.sendPasswordReset(email)
                _email.value.copy(busy = false, info = R.string.v57_reset_sent, infoArg = email.trim())
            } catch (e: AuthException) {
                // Hesap yoksa da "gönderildi" denir (e-posta adresinin kayıtlı olup olmadığı açığa çıkmasın)
                if (e.reason == AuthException.Reason.WRONG_PASSWORD) _email.value.copy(busy = false, info = R.string.v57_reset_sent, infoArg = email.trim())
                else _email.value.copy(busy = false, error = emailMessageOf(e.reason))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _email.value.copy(busy = false, error = R.string.account_error_failed)
            }
        }
    }

    /** v57 doğrulama e-postasını yeniden gönderir. */
    fun resendVerification() {
        viewModelScope.launch {
            _state.value = runCatching { account.sendEmailVerification() }
                .fold({ AccountUiState(message = R.string.v57_verify_sent) }, { e ->
                    AccountUiState(message = (e as? AuthException)?.let { emailMessageOf(it.reason) } ?: R.string.account_error_failed)
                })
        }
    }

    /** v57 "Doğruladım": Firebase'ten güncel durum alınır. */
    fun checkVerified() {
        viewModelScope.launch {
            _state.value = AccountUiState(busy = true)
            runCatching { account.refreshFromGoogle() }
            val ok = account.user.value?.emailVerified == true
            _state.value = AccountUiState(message = if (ok) R.string.v57_verify_ok else R.string.v57_verify_still)
        }
    }
    /** Son denenen giriş yöntemi ("yeniden dene" aynı yöntemle açılır). */
    var lastMethod: SignInMethod = SignInMethod.GOOGLE
        private set
    /** Bekleyen iş sayısı (ekranda tek akış; her çizimde yeni akış açılmasın). */
    val pendingCount: StateFlow<Int> = engine.pendingCount.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), 0)

    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    /** Kataloğun sürümü ve son denetim zamanı. */
    val catalogVersion: Long get() = store.appliedVersion
    val catalogLastCheck: Long get() = store.lastCheck
    /** v39 son eşitleme (bu açılışta yapıldıysa; yoksa katalog denetim zamanı gösterilir). */
    val lastSync: StateFlow<Long?> get() = engine.lastRun

    fun signIn(activity: Activity, method: SignInMethod = SignInMethod.GOOGLE) {
        if (_state.value.busy) return
        lastMethod = method
        _state.value = AccountUiState(busy = true)
        viewModelScope.launch {
            _state.value = try {
                when (val r = account.signIn(activity, method)) {
                    is SignInResult.Done -> AccountUiState(message = R.string.account_signed_in, signInOutcome = SignInOutcome.SUCCESS, linkOffer = account.pendingLinkOffer())
                    is SignInResult.NeedsBirthDate -> AccountUiState(pendingBirth = r.account)
                }
            } catch (e: AuthException) {
                com.karapp.drawguidance.diagnostics.AppLog.w(TAG, "giriş: ${e.reason} ${e.message}", e)
                AccountUiState(message = messageOf(e.reason), detail = e.message?.takeIf { it != e.reason.name }, signInOutcome = SignInOutcome.of(e, online.value))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                com.karapp.drawguidance.diagnostics.AppLog.w(TAG, "giriş başarısız", e)
                AccountUiState(message = R.string.account_error_failed, detail = e.message, signInOutcome = SignInOutcome.of(e, online.value))
            }
        }
    }

    /** İlk girişte sorulan doğum tarihi. */
    /** İlk girişte doğum tarihi; v36 hesap açılırken kullanım şartları ve KVKK metni onaylanmış olmalı ([termsVersion]). */
    fun completeBirth(date: LocalDate, termsVersion: String? = null) {
        val pending = _state.value.pendingBirth ?: return
        viewModelScope.launch {
            _state.value = runCatching { account.complete(pending, date, termsVersion) }
                .fold({ AccountUiState(message = R.string.account_signed_in, signInOutcome = SignInOutcome.SUCCESS, linkOffer = account.pendingLinkOffer()) }, { AccountUiState(pendingBirth = pending, message = R.string.birth_date_invalid) })
        }
    }

    /** Doğum tarihi verilmezse giriş tamamlanmaz (oturum kapatılır). */
    fun cancelBirth() {
        _state.value = AccountUiState()
        viewModelScope.launch { account.signOut() }
    }

    // ---------------------------------------------------------------- v59 C15 hesap ayarları formu

    /** Giriş yöntemi (bilgi kartı: Google, Apple ya da e-posta). */
    fun method(): com.karapp.drawguidance.data.account.SignInMethod? = account.method()

    private val _formOriginal = MutableStateFlow(com.karapp.drawguidance.data.account.AccountForm())
    private val _form = MutableStateFlow(com.karapp.drawguidance.data.account.AccountForm())
    /** Düzenlenen form; [formOriginal] kayıtlı bilgiler. */
    val form: StateFlow<com.karapp.drawguidance.data.account.AccountForm> = _form.asStateFlow()
    val formOriginal: StateFlow<com.karapp.drawguidance.data.account.AccountForm> = _formOriginal.asStateFlow()
    /** Son kaydetme hatası (form altında gösterilir). */
    private val _formError = MutableStateFlow<Int?>(null)
    val formError: StateFlow<Int?> = _formError.asStateFlow()
    @Volatile private var formUid: String? = null

    /** Kayıtlı kullanıcıdan form (kaydedilmemiş değişiklik varken ve aynı kullanıcıysa dokunulmaz). */
    fun syncForm(u: LocalUserEntity?) {
        val init = com.karapp.drawguidance.data.account.AccountEdit.initial(u?.givenName, u?.familyName, u?.birthDate, u?.email)
        if (formUid == u?.id && isDirty()) return
        formUid = u?.id
        _formOriginal.value = init
        _form.value = init
    }

    fun updateForm(change: (com.karapp.drawguidance.data.account.AccountForm) -> com.karapp.drawguidance.data.account.AccountForm) {
        _form.value = change(_form.value)
        _formError.value = null
    }

    fun isDirty(): Boolean = com.karapp.drawguidance.data.account.AccountEdit.dirty(_formOriginal.value, _form.value)

    /** "Vazgeç": form kayıtlı bilgilere döner. */
    fun resetForm() { _form.value = _formOriginal.value; _formError.value = null }

    /**
     * "Değişiklikleri kaydet": formdaki bütün değişiklikler birlikte uygulanır. Sıra: e-posta, şifre (ikisi de mevcut
     * şifreyle yeniden doğrulamadan sonra; Firebase), profil (ad, soyad, doğum tarihi). Firebase adımı başarısız olursa
     * form korunur. [onDone] başarılıysa true ile çağrılır.
     */
    fun saveAll(onDone: (Boolean) -> Unit = {}) {
        if (_state.value.busy) return
        val (plan, error) = com.karapp.drawguidance.data.account.AccountEdit.plan(_formOriginal.value, _form.value, account.isPasswordUser())
        if (error != null) { _formError.value = formErrorOf(error); onDone(false); return }
        if (plan == null || plan.empty) { onDone(true); return }
        _state.value = AccountUiState(busy = true)
        viewModelScope.launch {
            val f = _form.value
            try {
                // Önce e-posta (doğrulanana kadar adres değişmez; mevcut şifre geçerli kalır), sonra şifre: şifre önce
                // değişseydi e-posta adımının yeniden doğrulaması eski şifreyle başarısız olurdu
                if (plan.email != null) account.changeEmail(f.currentPassword, plan.email)
                if (plan.password != null) account.changePassword(f.currentPassword, plan.password)
                if (plan.profile) account.updateProfile(f.given, f.family, plan.birth ?: com.karapp.drawguidance.data.account.AccountEdit.parseBirth(f.day, f.month, f.year))
                // Kaydedilenler yeni başlangıç olur; e-posta doğrulanana kadar eski e-posta kalır
                val saved = f.copy(newPassword = "", confirmPassword = "", currentPassword = "", email = if (plan.email != null) _formOriginal.value.email else f.email)
                _formOriginal.value = saved
                _form.value = saved
                _formError.value = null
                _state.value = AccountUiState(
                    message = if (plan.email != null) R.string.v59_account_saved_email_pending else R.string.account_saved,
                    detail = plan.email,
                )
                onDone(true)
            } catch (e: AuthException) {
                android.util.Log.w(TAG, "hesap kaydedilemedi: ${e.reason}", e)
                _formError.value = emailMessageOf(e.reason)
                _state.value = AccountUiState()
                onDone(false)
            } catch (e: Exception) {
                android.util.Log.w(TAG, "hesap kaydedilemedi", e)
                _formError.value = R.string.account_error_failed
                _state.value = AccountUiState()
                onDone(false)
            }
        }
    }

    private fun formErrorOf(e: com.karapp.drawguidance.data.account.AccountEdit.Error): Int = when (e) {
        com.karapp.drawguidance.data.account.AccountEdit.Error.BIRTH_INVALID -> R.string.birth_date_invalid
        com.karapp.drawguidance.data.account.AccountEdit.Error.EMAIL_INVALID -> R.string.v57_email_invalid
        com.karapp.drawguidance.data.account.AccountEdit.Error.PASSWORD_SHORT -> R.string.v57_password_rule
        com.karapp.drawguidance.data.account.AccountEdit.Error.PASSWORD_MISMATCH -> R.string.v57_password_mismatch
        com.karapp.drawguidance.data.account.AccountEdit.Error.CURRENT_PASSWORD_REQUIRED -> R.string.v59_account_current_password_required
    }

    fun saveProfile(givenName: String, familyName: String, birthDate: LocalDate?) {
        viewModelScope.launch {
            _state.value = runCatching { account.updateProfile(givenName, familyName, birthDate) }
                .fold({ AccountUiState(message = R.string.account_saved) }, { AccountUiState(message = R.string.birth_date_invalid) })
        }
    }

    fun refreshFromGoogle() {
        viewModelScope.launch {
            _state.value = AccountUiState(busy = true)
            runCatching { account.refreshFromGoogle() }
            _state.value = AccountUiState(message = R.string.account_refreshed)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            account.signOut()
            _state.value = AccountUiState(message = R.string.account_signed_out)
        }
    }

    /**
     * v34 hesabı siler (sunucu, Firebase, cihaz; bekleyen sunucu işi). Kimlik yeniden doğrulanır; sunucuya
     * ulaşılamazsa hiçbir şey silinmez.
     */
    fun deleteAccount(activity: Activity, password: String? = null) {
        if (_state.value.busy) return
        _state.value = AccountUiState(busy = true, deleting = true)
        viewModelScope.launch {
            _state.value = try {
                when (account.deleteAccount(activity, password)) {
                    com.karapp.drawguidance.data.account.DeleteResult.DONE -> AccountUiState(message = R.string.account_deleted, deleted = true)
                    com.karapp.drawguidance.data.account.DeleteResult.FIREBASE_FAILED -> AccountUiState(message = R.string.account_delete_partial, deleted = true)
                }
            } catch (e: AuthException) {
                android.util.Log.w(TAG, "hesap silme: kimlik doğrulanamadı ${e.reason}", e)
                AccountUiState(message = if (e.reason == AuthException.Reason.CANCELLED) R.string.account_delete_cancelled else emailMessageOf(e.reason))
            } catch (e: Exception) {
                android.util.Log.w(TAG, "hesap silinemedi", e)
                AccountUiState(message = R.string.account_delete_server_failed)
            }
        }
    }

    /** Katalog ve bekleyen işler hemen denenir. */
    fun syncNow() {
        viewModelScope.launch {
            engine.enqueue(SyncTypes.CATALOG_SYNC)
            // v39 çizim görevi ilerlemesi de eşitlenir
            engine.enqueue(com.karapp.drawguidance.data.challenge.ChallengeProgressRepository.SYNC_TYPE)
            engine.process()
        }
    }

    fun consumeMessage() { _state.value = _state.value.copy(message = null) }

    // ---------------------------------------------------------------- v59 K15 hesap bağlama

    private val _links = MutableStateFlow(LinksUiState())
    val links: StateFlow<LinksUiState> = _links.asStateFlow()

    /** Kartın durumu Firebase'ten yenilenir (hesap ayarları açılınca ve her işlemden sonra). */
    fun refreshLinks() {
        _links.value = _links.value.copy(linked = account.linkedMethods(), available = account.availableMethods())
    }

    fun link(activity: Activity, method: SignInMethod) {
        if (_links.value.busy != null) return
        _links.value = _links.value.copy(busy = method, error = null, info = null)
        viewModelScope.launch {
            val r = runCatching { account.link(activity, method) }
            _links.value = _links.value.copy(
                busy = null, linked = account.linkedMethods(),
                error = r.exceptionOrNull()?.let { linkMessageOf(it) }, info = if (r.isSuccess) R.string.v59_link_done else null,
            )
        }
    }

    fun openPassword() { _links.value = _links.value.copy(passwordOpen = true, error = null, info = null) }
    fun closePassword() { if (_links.value.busy == null) _links.value = _links.value.copy(passwordOpen = false, error = null) }

    /** Şifre ekleme: en az 8 karakter, iki alan aynı. */
    fun linkPassword(password: String, confirm: String) {
        if (_links.value.busy != null) return
        val local = when {
            password.length < MIN_PASSWORD -> R.string.v57_password_rule
            password != confirm -> R.string.v57_password_mismatch
            else -> null
        }
        if (local != null) { _links.value = _links.value.copy(error = local); return }
        _links.value = _links.value.copy(busy = SignInMethod.EMAIL, error = null, info = null)
        viewModelScope.launch {
            val r = runCatching { account.linkPassword(password) }
            _links.value = _links.value.copy(
                busy = null, linked = account.linkedMethods(), passwordOpen = r.isFailure,
                error = r.exceptionOrNull()?.let { linkMessageOf(it) }, info = if (r.isSuccess) R.string.v59_link_done else null,
            )
        }
    }

    fun unlink(method: SignInMethod) {
        if (_links.value.busy != null) return
        _links.value = _links.value.copy(busy = method, error = null, info = null)
        viewModelScope.launch {
            val r = runCatching { account.unlink(method) }
            _links.value = _links.value.copy(
                busy = null, linked = account.linkedMethods(),
                error = r.exceptionOrNull()?.let { linkMessageOf(it) }, info = if (r.isSuccess) R.string.v59_unlink_done else null,
            )
        }
    }

    /** Girişten sonra önerilen bağlantı onaylandı. */
    fun confirmLinkOffer() {
        _state.value.linkOffer ?: return
        _state.value = _state.value.copy(linkOffer = null)
        viewModelScope.launch {
            val r = runCatching { account.confirmPendingLink() }
            refreshLinks()
            _state.value = _state.value.copy(message = if (r.isSuccess) R.string.v59_link_done else r.exceptionOrNull()?.let { linkMessageOf(it) } ?: R.string.account_error_failed)
        }
    }

    fun declineLinkOffer() {
        account.clearPendingLink()
        _state.value = _state.value.copy(linkOffer = null)
    }

    private fun linkMessageOf(e: Throwable): Int = when ((e as? AuthException)?.reason) {
        AuthException.Reason.CREDENTIAL_IN_USE -> R.string.v59_link_err_in_use
        AuthException.Reason.ALREADY_LINKED -> R.string.v59_link_err_already
        AuthException.Reason.LAST_METHOD -> R.string.v59_link_err_last
        AuthException.Reason.CANCELLED -> R.string.account_error_cancelled
        null -> R.string.account_error_failed
        else -> emailMessageOf(e.reason)
    }

    /** v40 giriş sonucu penceresi kapandı. */
    fun consumeSignInOutcome() { _state.value = _state.value.copy(signInOutcome = null) }

    /** v34 silme sonrası hesap ayarları kapandı. */
    fun consumeDeleted() { _state.value = _state.value.copy(deleted = false) }

    private fun messageOf(reason: AuthException.Reason): Int = when (reason) {
        AuthException.Reason.CANCELLED -> R.string.account_error_cancelled
        AuthException.Reason.NO_ACCOUNT -> R.string.account_error_no_account
        AuthException.Reason.NOT_CONFIGURED -> R.string.account_error_not_configured
        AuthException.Reason.NETWORK -> R.string.account_error_network
        AuthException.Reason.FAILED -> R.string.account_error_failed
        else -> emailMessageOf(reason)
    }

    /** v57 e-posta girişi hatalarının iletisi (diğerleri [messageOf]). */
    private fun emailMessageOf(reason: AuthException.Reason): Int = when (reason) {
        AuthException.Reason.WRONG_PASSWORD -> R.string.v57_err_wrong_password
        AuthException.Reason.EMAIL_IN_USE -> R.string.v57_err_email_in_use
        AuthException.Reason.WEAK_PASSWORD -> R.string.v57_password_rule
        AuthException.Reason.INVALID_EMAIL -> R.string.v57_email_invalid
        AuthException.Reason.TOO_MANY_REQUESTS -> R.string.v57_err_too_many
        AuthException.Reason.NOT_CONFIGURED -> R.string.v57_err_email_disabled
        AuthException.Reason.ACCOUNT_EXISTS -> R.string.v59_link_needed_text
        AuthException.Reason.CREDENTIAL_IN_USE -> R.string.v59_link_err_in_use
        AuthException.Reason.ALREADY_LINKED -> R.string.v59_link_err_already
        AuthException.Reason.LAST_METHOD -> R.string.v59_link_err_last
        else -> messageOf(reason)
    }

    /** Ana sayfa / ayarlar için gösterilen ad. */
    companion object {
        private const val TAG = "Account"
        const val MIN_PASSWORD = 8

        /** v57 e-posta biçimi (yerel ön denetim; asıl denetim Firebase'te). */
        fun isValidEmail(s: String): Boolean = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$").matches(s.trim())

        fun nameOf(u: LocalUserEntity): String =
            listOfNotNull(u.givenName, u.familyName).joinToString(" ").ifBlank { u.displayName ?: u.email ?: "" }
    }
}
