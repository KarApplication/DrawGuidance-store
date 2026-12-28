package com.karapp.drawguidance.i18n

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import com.google.android.play.core.splitcompat.SplitCompat
import com.google.android.play.core.splitinstall.SplitInstallException
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallRequest
import com.google.android.play.core.splitinstall.SplitInstallSessionState
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener
import com.google.android.play.core.splitinstall.model.SplitInstallErrorCode
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus
import com.karapp.drawguidance.R
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * v59 K22 (C17) dil paketleri. Google Play'den kurulan uygulamada (AAB, dil bölmesi açık) cihazda yalnız sistemin
 * dillerinin metinleri bulunur; uygulama içinde başka bir dil seçilince o dilin paketi Play'den istenir.
 *
 * - [installed]: dilin metinleri cihazda mı. Her dilde değeri dilin kodu olan `v59_lang_marker` metnine bakılır: paket
 *   yoksa Android varsayılan (v66'dan beri İngilizce) metne düşer ve kod tutmaz. Bütün dilleri içeren APK'da (test,
 *   Huawei) hep doğru.
 * - [download]: paket Play'den indirilir (ilerleme bildirilir). Durumu [com.karapp.drawguidance.data.settings.LanguageDownloads]
 *   tutar; ekranlar bunu doğrudan çağırmaz.
 */
object LanguagePacks {
    /** İndirememe nedeni (kullanıcıya gösterilen iletiyi seçer). */
    enum class Failure { NETWORK, STORAGE, UNAVAILABLE }

    sealed interface Result {
        data object Installed : Result
        /** İndirilemedi (ağ yok, yer yok, Play yok ya da Play'den kurulmamış). */
        data class Failed(val reason: Failure) : Result
    }

    fun installed(context: Context, lang: AppLanguage): Boolean {
        if (lang == AppLanguage.EN) return true
        return runCatching {
            val config = Configuration(context.resources.configuration).apply { setLocale(lang.locale) }
            context.createConfigurationContext(config).getString(R.string.v59_lang_marker) == lang.code
        }.getOrDefault(true)
    }

    /** Play hata kodunun kullanıcıya anlatılan nedeni. */
    fun reason(errorCode: Int): Failure = when (errorCode) {
        SplitInstallErrorCode.NETWORK_ERROR, SplitInstallErrorCode.SERVICE_DIED -> Failure.NETWORK
        SplitInstallErrorCode.INSUFFICIENT_STORAGE -> Failure.STORAGE
        else -> Failure.UNAVAILABLE
    }

    /**
     * Dil paketini Play'den indirir. [progress] indirilen baytların oranıdır (0..1); kurulum sürerken 1 kalır. Play onay
     * isterse (ör. mobil veri) onay penceresi [activity] üzerinden açılır, etkinlik yoksa indirme başarısız sayılır.
     */
    suspend fun download(context: Context, lang: AppLanguage, activity: () -> Activity?, progress: (Float) -> Unit = {}): Result {
        val manager = runCatching { SplitInstallManagerFactory.create(context) }.getOrNull() ?: return Result.Failed(Failure.UNAVAILABLE)
        val request = SplitInstallRequest.newBuilder().addLanguage(lang.locale).build()
        return suspendCancellableCoroutine { cont ->
            var session = 0
            lateinit var listener: SplitInstallStateUpdatedListener
            fun done(r: Result) {
                runCatching { manager.unregisterListener(listener) }
                if (r is Result.Installed) runCatching { SplitCompat.install(context) }
                if (cont.isActive) cont.resume(r)
            }
            listener = SplitInstallStateUpdatedListener { state ->
                if (session != 0 && state.sessionId() != session) return@SplitInstallStateUpdatedListener
                when (state.status()) {
                    SplitInstallSessionStatus.DOWNLOADING -> fraction(state.bytesDownloaded(), state.totalBytesToDownload())?.let(progress)
                    SplitInstallSessionStatus.DOWNLOADED, SplitInstallSessionStatus.INSTALLING -> progress(1f)
                    SplitInstallSessionStatus.REQUIRES_USER_CONFIRMATION ->
                        if (!confirm(manager, state, activity())) {
                            manager.cancelInstall(state.sessionId())
                            done(Result.Failed(Failure.UNAVAILABLE))
                        }
                    SplitInstallSessionStatus.INSTALLED -> done(Result.Installed)
                    SplitInstallSessionStatus.FAILED -> done(Result.Failed(reason(state.errorCode())))
                    SplitInstallSessionStatus.CANCELED -> done(Result.Failed(Failure.UNAVAILABLE))
                    else -> Unit
                }
            }
            manager.registerListener(listener)
            manager.startInstall(request)
                .addOnSuccessListener { id ->
                    session = id
                    // Paket zaten kuruluysa Play oturum açmadan 0 döner
                    if (id == 0) done(Result.Installed)
                }
                .addOnFailureListener { e -> done(Result.Failed(reason((e as? SplitInstallException)?.errorCode ?: SplitInstallErrorCode.INTERNAL_ERROR))) }
            cont.invokeOnCancellation { runCatching { manager.unregisterListener(listener) } }
        }
    }

    /** İndirilen oran; Play toplam boyutu henüz bildirmediyse null. */
    fun fraction(done: Long, total: Long): Float? = if (total <= 0) null else (done.toFloat() / total).coerceIn(0f, 1f)

    private fun confirm(manager: SplitInstallManager, state: SplitInstallSessionState, activity: Activity?): Boolean =
        activity != null && runCatching { manager.startConfirmationDialogForResult(state, activity, CONFIRM_REQUEST) }.getOrDefault(false)

    /** İndirilen dil paketinin metinleri bu etkinlikte de kullanılsın. */
    fun activate(activity: Activity) {
        runCatching { SplitCompat.installActivity(activity) }
    }

    private const val CONFIRM_REQUEST = 6601
}
