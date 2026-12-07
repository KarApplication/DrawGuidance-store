package com.karapp.drawguidance.i18n

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import com.google.android.play.core.splitcompat.SplitCompat
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallRequest
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus
import com.karapp.drawguidance.R
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * v59 K22 (C17) dil paketleri. Google Play'den kurulan uygulamada (AAB, dil bölmesi açık) cihazda yalnız sistemin
 * dillerinin metinleri bulunur; uygulama içinde başka bir dil seçilince o dilin paketi Play'den istenir.
 *
 * - [installed]: dilin metinleri cihazda mı. Her dilde değeri dilin kodu olan `v59_lang_marker` metnine bakılır: paket
 *   yoksa Android varsayılan (Türkçe) metne düşer ve kod tutmaz. Bütün dilleri içeren APK'da (test, Huawei) hep doğru.
 * - [download]: paket Play'den indirilir (ilerleme bildirilir); sonra etkinliğe [SplitCompat] uygulanır.
 */
object LanguagePacks {
    sealed interface Result {
        data object Installed : Result
        /** İndirilemedi (ağ yok, Play yok ya da Play'den kurulmamış). */
        data class Failed(val code: Int) : Result
    }

    fun installed(context: Context, lang: AppLanguage): Boolean {
        if (lang == AppLanguage.TR) return true
        return runCatching {
            val config = Configuration(context.resources.configuration).apply { setLocale(lang.locale) }
            context.createConfigurationContext(config).getString(R.string.v59_lang_marker) == lang.code
        }.getOrDefault(true)
    }

    /** Dil paketini Play'den indirir ([progress] 0..1). Etkinlik yeniden başlatılmadan önce [activate] çağrılır. */
    suspend fun download(context: Context, lang: AppLanguage, progress: (Float) -> Unit = {}): Result {
        val manager = runCatching { SplitInstallManagerFactory.create(context) }.getOrNull() ?: return Result.Failed(-100)
        val request = SplitInstallRequest.newBuilder().addLanguage(lang.locale).build()
        return suspendCancellableCoroutine { cont ->
            var session = 0
            lateinit var listener: SplitInstallStateUpdatedListener
            fun done(r: Result) {
                runCatching { manager.unregisterListener(listener) }
                if (cont.isActive) cont.resume(r)
            }
            listener = SplitInstallStateUpdatedListener { state ->
                if (session != 0 && state.sessionId() != session) return@SplitInstallStateUpdatedListener
                when (state.status()) {
                    SplitInstallSessionStatus.DOWNLOADING -> {
                        val total = state.totalBytesToDownload().coerceAtLeast(1)
                        progress((state.bytesDownloaded().toFloat() / total).coerceIn(0f, 1f))
                    }
                    SplitInstallSessionStatus.INSTALLED -> done(Result.Installed)
                    SplitInstallSessionStatus.FAILED -> done(Result.Failed(state.errorCode()))
                    SplitInstallSessionStatus.CANCELED -> done(Result.Failed(-1))
                    else -> Unit
                }
            }
            manager.registerListener(listener)
            manager.startInstall(request)
                .addOnSuccessListener { id ->
                    session = id
                    // Paket zaten kuruluysa Play oturum açmadan 0 döner
                    if (id == 0 || manager.installedLanguages.contains(lang.locale.language)) done(Result.Installed)
                }
                .addOnFailureListener { e -> done(Result.Failed((e as? com.google.android.play.core.splitinstall.SplitInstallException)?.errorCode ?: -2)) }
            cont.invokeOnCancellation { runCatching { manager.unregisterListener(listener) } }
        }
    }

    /** İndirilen dil paketinin metinleri bu etkinlikte de kullanılsın. */
    fun activate(activity: Activity) {
        runCatching { SplitCompat.installActivity(activity) }
    }
}
