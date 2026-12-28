package com.karapp.drawguidance.data.settings

import android.app.Activity
import com.karapp.drawguidance.i18n.AppLanguage
import com.karapp.drawguidance.i18n.LanguagePacks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.lang.ref.WeakReference

/** v66 bir dil paketinin cihazdaki durumu. */
sealed interface LanguagePackState {
    data object Installed : LanguagePackState
    data object NotInstalled : LanguagePackState
    /** [progress] indirilen oran (0..1); null: sırada ya da Play henüz boyutu bildirmedi. */
    data class Downloading(val progress: Float?) : LanguagePackState
    data class Failed(val reason: LanguagePacks.Failure) : LanguagePackState
}

/**
 * v66 dil paketlerinin durumu ve indirilmesi. Uygulama ömrü boyunca tektir: Ayarlar kapansa da indirme sürer, geri
 * gelince yüzde kaldığı yerden görünür. Play aynı anda tek indirme oturumuna izin verdiğinden istekler sıraya girer.
 *
 * @param isInstalled dilin metinleri cihazda mı ([LanguagePacks.installed])
 * @param fetch paketi indirir, ilerlemeyi bildirir ([LanguagePacks.download])
 */
class LanguageDownloads(
    private val scope: CoroutineScope,
    private val isInstalled: (AppLanguage) -> Boolean,
    private val fetch: suspend (AppLanguage, activity: () -> Activity?, progress: (Float) -> Unit) -> LanguagePacks.Result,
) {
    private val _states = MutableStateFlow<Map<AppLanguage, LanguagePackState>>(emptyMap())
    val states: StateFlow<Map<AppLanguage, LanguagePackState>> = _states.asStateFlow()

    /** Bu oturumda inen diller: süreç yeniden başlayınca her yerde kullanılır, o zamana dek de kurulu sayılır. */
    private val downloaded = java.util.concurrent.ConcurrentHashMap.newKeySet<AppLanguage>()
    private val queue = Mutex()

    /** Bu oturumda mı indi (etkin dilse metinlerin gelmesi için yeniden başlatmak gerekir). */
    fun downloadedNow(lang: AppLanguage): Boolean = lang in downloaded

    /** Kurulu dilleri yeniden okur; süren ve başarısız indirmelere dokunmaz. */
    fun refresh() {
        scope.launch {
            val now = AppLanguage.entries.associateWith { installed(it) }
            _states.update { old ->
                now.mapValues { (lang, ok) ->
                    val s = old[lang]
                    if (s is LanguagePackState.Downloading || (s is LanguagePackState.Failed && !ok)) s
                    else if (ok) LanguagePackState.Installed else LanguagePackState.NotInstalled
                }
            }
        }
    }

    /** İndirmeyi başlatır (sürüyorsa ya da kuruluysa bir şey yapmaz; başarısızsa yeniden dener). */
    fun download(lang: AppLanguage, activity: Activity? = null) {
        val before = _states.getAndUpdate { if (it[lang].startable) it + (lang to LanguagePackState.Downloading(null)) else it }
        if (!before[lang].startable) return
        val owner = WeakReference(activity)
        scope.launch {
            val end = queue.withLock {
                val result = if (installed(lang)) LanguagePacks.Result.Installed
                else runCatching { fetch(lang, { owner.get() }) { p -> progress(lang, p) } }
                    .getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it else LanguagePacks.Result.Failed(LanguagePacks.Failure.UNAVAILABLE) }
                when (result) {
                    is LanguagePacks.Result.Installed -> { downloaded += lang; LanguagePackState.Installed }
                    is LanguagePacks.Result.Failed -> LanguagePackState.Failed(result.reason)
                }
            }
            _states.update { it + (lang to end) }
            // Aynı dil bölmesindeki öteki diller de inmiş olabilir (ör. Portekizcenin iki biçimi)
            if (end is LanguagePackState.Installed) refresh()
        }
    }

    /** Yalnız süren indirmenin yüzdesi değişir (bittikten sonra gelen gecikmiş bildirim durumu bozmaz). */
    private fun progress(lang: AppLanguage, value: Float) = _states.update {
        if (it[lang] is LanguagePackState.Downloading) it + (lang to LanguagePackState.Downloading(value.coerceIn(0f, 1f))) else it
    }

    private fun installed(lang: AppLanguage) = lang in downloaded || isInstalled(lang)

    private val LanguagePackState?.startable: Boolean
        get() = this == null || this is LanguagePackState.NotInstalled || this is LanguagePackState.Failed
}
