package com.karapp.drawguidance.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.MainActivity
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.settings.LanguageDownloads
import com.karapp.drawguidance.data.settings.LanguagePackState
import com.karapp.drawguidance.data.settings.LanguageRepository
import com.karapp.drawguidance.i18n.AppLanguage
import com.karapp.drawguidance.i18n.LanguagePacks
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuFieldShape
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * v34 Ayarlar → Dil: diller kendi adlarıyla; seçili dil işaretli. İlk açılışta dil sistemin dili ve ülkesine göre
 * kendiliğinden seçilir (kart bunu söyler). Dil değişince uygulama yeniden başlatılır ki bütün ekranlar, hazır
 * içerik adları ve logo yeni dile geçsin. v66: diller aranabilir pencerede ([LanguagePickerSheet]); indirilmemiş dil
 * önce satırında indirilir, sonra seçilir.
 */
@Composable
fun LanguageSettingsCard(repo: LanguageRepository = koinInject(), downloads: LanguageDownloads = koinInject()) {
    val colors = NeuTheme.colors
    val settings by repo.settings.collectAsState(initial = null)
    val active = repo.active
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<AppLanguage?>(null) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(downloads) { downloads.refresh() }
    SettingsCard(Icons.Filled.Translate, stringResource(R.string.language_title), Modifier.testTag("language_card")) {
        val auto = settings?.auto ?: true
        val system = listOfNotNull(settings?.systemLanguage, settings?.systemCountry?.takeIf { it.isNotBlank() }).joinToString("-")
        NeuSurface(
            modifier = Modifier.fillMaxWidth().testTag("language_select"), shape = NeuFieldShape, elevation = 3.dp, inset = true,
            onClick = { open = true },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    active.nativeName, translate = false, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    color = colors.content, modifier = Modifier.weight(1f).testTag("language_current"),
                )
                Icon(Icons.Filled.ArrowDropDown, null, tint = colors.accent)
            }
        }
        Text(
            if (auto) stringResource(R.string.language_auto_hint, system.ifEmpty { "—" }) else stringResource(R.string.language_chosen_hint),
            style = MaterialTheme.typography.bodySmall, color = colors.contentMuted,
        )
    }
    if (open) {
        val states by downloads.states.collectAsState()
        LanguagePickerSheet(
            active = active, states = states, onDismiss = { open = false },
            onDownload = { downloads.download(it, context.findActivity()) },
            // Etkin dilin paketi şimdi indiyse metinlerin gelmesi için o da yeniden başlatılır
            onSelect = { if (it != active || downloads.downloadedNow(it)) { open = false; pending = it } },
        )
    }
    pending?.let { lang ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.language_change_title)) },
            text = { Text(stringResource(R.string.language_change_text, lang.nativeName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pending = null
                        scope.launch {
                            repo.select(lang)
                            context.findActivity()?.let { LanguagePacks.activate(it); AppRestarter.restart(it) }
                        }
                    },
                    modifier = Modifier.testTag("language_confirm"),
                ) { Text(stringResource(R.string.language_change_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel_button)) } },
        )
    }
}

/**
 * v66 seçili dilin paketi cihazda değilse (Play yalnız telefonun dilini indirir: ör. yedekten dönülen yeni telefon ya da
 * telefonu başka dilde kullanan kullanıcı) açılışta indirilir ve uygulama o dille yeniden başlar. İndirme sürerken
 * uygulama İngilizcedir; pencere kapatılırsa indirme sürer ve dil Ayarlar'dan açılır.
 */
@Composable
fun LanguagePackHost(repo: LanguageRepository = koinInject(), downloads: LanguageDownloads = koinInject()) {
    val context = LocalContext.current
    val lang = repo.active
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(lang) {
        if (withContext(Dispatchers.Default) { LanguagePacks.installed(context.applicationContext, lang) } || downloads.downloadedNow(lang)) return@LaunchedEffect
        open = true
        downloads.download(lang, context.findActivity())
    }
    if (!open) return
    val states by downloads.states.collectAsState()
    val state = states[lang] ?: LanguagePackState.Downloading(null)
    LaunchedEffect(state) {
        if (state is LanguagePackState.Installed) context.findActivity()?.let { LanguagePacks.activate(it); AppRestarter.restart(it) }
    }
    AlertDialog(
        onDismissRequest = {},
        containerColor = NeuTheme.colors.background,
        modifier = Modifier.testTag("language_pack_host"),
        icon = { LanguageStateMark(state) },
        title = { Text(lang.nativeName, translate = false) },
        text = {
            Text(
                if (state is LanguagePackState.Failed) languageFailureText(state.reason) else stringResource(R.string.v59_lang_downloading, lang.nativeName),
                modifier = Modifier.testTag("language_pack_text"),
            )
        },
        confirmButton = {
            if (state is LanguagePackState.Failed) TextButton(
                onClick = { downloads.download(lang, context.findActivity()) }, modifier = Modifier.testTag("language_pack_retry"),
            ) { Text(stringResource(R.string.v59_lang_download_retry)) }
        },
        dismissButton = {
            TextButton(onClick = { open = false }, modifier = Modifier.testTag("language_pack_later")) { Text(stringResource(R.string.v66_lang_continue_english)) }
        },
    )
}

internal fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * v34 dil değişince uygulama yeniden başlatılır: kayıt kuyruğu boşaltılır, ana etkinlik görev baştan kurularak açılır
 * (karşılama ekranı gösterilmez) ve süreç kapanır; yeni süreç seçili dille açılır. Robolectric testlerinde yalnız
 * etkinlik yeniden kurulur.
 */
object AppRestarter {
    fun restart(activity: Activity) {
        runCatching { org.koin.core.context.GlobalContext.getOrNull()?.getOrNull<com.karapp.drawguidance.data.repository.CanvasSaveQueue>()?.flushNow() }
        if (android.os.Build.FINGERPRINT == "robolectric") {
            activity.recreate()
            return
        }
        val intent = (activity.packageManager.getLaunchIntentForPackage(activity.packageName) ?: Intent(activity, MainActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra(MainActivity.EXTRA_LANGUAGE_RESTART, true)
        activity.startActivity(intent)
        activity.finishAffinity()
        Handler(Looper.getMainLooper()).postDelayed({ Runtime.getRuntime().exit(0) }, 250)
    }
}
