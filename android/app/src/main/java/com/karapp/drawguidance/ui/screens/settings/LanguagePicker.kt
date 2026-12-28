package com.karapp.drawguidance.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.settings.LanguagePackState
import com.karapp.drawguidance.i18n.AppLanguage
import com.karapp.drawguidance.i18n.I18n
import com.karapp.drawguidance.i18n.LanguagePacks
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.components.NeuTextField
import com.karapp.drawguidance.ui.components.sheetBodyHeight
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme
import java.text.Normalizer
import java.util.Locale

/**
 * v66 dil seçme penceresi: arama kutusu ve diller. Her satırda seçim kutucuğu, dilin kendi adı, uygulamanın dilindeki
 * adı ve paketin durumu bulunur:
 *
 * - İndirilmiş: koyu yazı, vurgu renginde kutucuk; dokununca seçilir.
 * - İndirilmemiş: soluk yazı ve kutucuk, indirme simgesi; dokununca indirilir.
 * - İniyor: yüzdeyi gösteren halka; satır bitene kadar dokunulamaz.
 * - İndirilemedi: neden yazar, dokununca yeniden denenir.
 *
 * Kurulu diller pencere açıldığı andaki durumla en üsttedir; indirme bitince satır yer değiştirmez.
 */
@Composable
fun LanguagePickerSheet(
    active: AppLanguage,
    states: Map<AppLanguage, LanguagePackState>,
    onDismiss: () -> Unit,
    onDownload: (AppLanguage) -> Unit,
    onSelect: (AppLanguage) -> Unit,
) {
    val colors = NeuTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val order = remember { orderLanguages(active) { states[it] is LanguagePackState.Installed } }
    val shown = remember(query, order) { order.filter { matchesLanguage(it, active, query) } }
    NeuSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().sheetBodyHeight().navigationBarsPadding().padding(horizontal = 20.dp).testTag("language_menu"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleLarge, color = colors.content)
            NeuTextField(
                query, { query = it }, stringResource(R.string.v66_lang_search), fieldModifier = Modifier.testTag("language_search"),
            )
            if (shown.isEmpty()) Text(
                stringResource(R.string.v66_lang_none), style = MaterialTheme.typography.bodyMedium, color = colors.contentMuted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp).testTag("language_none"),
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).testTag("language_list")) {
                items(shown, key = { it.code }) { lang ->
                    LanguageRow(
                        lang, active, selected = lang == active, state = states[lang] ?: LanguagePackState.NotInstalled,
                        onDownload = { onDownload(lang) }, onSelect = { onSelect(lang) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    lang: AppLanguage, active: AppLanguage, selected: Boolean, state: LanguagePackState, onDownload: () -> Unit, onSelect: () -> Unit,
) {
    val colors = NeuTheme.colors
    val ready = state is LanguagePackState.Installed
    val status = languageStateText(state)
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp)
            .selectable(selected = selected, enabled = state !is LanguagePackState.Downloading, role = Role.RadioButton) { if (ready) onSelect() else onDownload() }
            .semantics { stateDescription = status }
            .testTag("language_${lang.code}").padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, modifier = Modifier.size(24.dp),
            tint = languageBoxColor(ready),
        )
        Column(Modifier.weight(1f)) {
            Text(
                lang.nativeName, translate = false, style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = languageTextColor(ready, selected),
            )
            val name = displayName(lang, active)
            Text(
                if (name.equals(lang.nativeName, ignoreCase = true)) status else "$name · $status",
                translate = false, style = MaterialTheme.typography.bodySmall,
                color = if (state is LanguagePackState.Failed) colors.danger else colors.contentMuted,
                modifier = Modifier.testTag("language_state_${lang.code}"),
            )
        }
        LanguageStateMark(state, Modifier.testTag("language_mark_${lang.code}"))
    }
}

/** Satırın sağındaki durum işareti: indirme simgesi, yüzde halkası ya da yeniden dene. Kurulu dilde boş kalır. */
@Composable
internal fun LanguageStateMark(state: LanguagePackState, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    Box(modifier.size(28.dp), contentAlignment = Alignment.Center) {
        when (state) {
            is LanguagePackState.Installed -> Unit
            is LanguagePackState.NotInstalled -> Icon(Icons.Outlined.CloudDownload, null, tint = colors.contentMuted, modifier = Modifier.size(22.dp))
            is LanguagePackState.Failed -> Icon(Icons.Filled.Refresh, null, tint = colors.danger, modifier = Modifier.size(22.dp))
            is LanguagePackState.Downloading -> {
                val p = state.progress
                if (p == null) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp, color = colors.accent)
                else CircularProgressIndicator(
                    progress = { p }, modifier = Modifier.size(24.dp), strokeWidth = 3.dp, color = colors.accent,
                    trackColor = colors.accent.copy(alpha = 0.2f),
                )
            }
        }
    }
}

/** Durumun yazısı (satırda ve ekran okuyucuda). */
@Composable
internal fun languageStateText(state: LanguagePackState): String = when (state) {
    is LanguagePackState.Installed -> stringResource(R.string.v66_lang_ready)
    is LanguagePackState.NotInstalled -> stringResource(R.string.v66_lang_missing)
    is LanguagePackState.Downloading ->
        state.progress?.let { stringResource(R.string.v66_lang_progress, I18n.pct((it * 100).toInt())) } ?: stringResource(R.string.v66_lang_queued)
    is LanguagePackState.Failed -> languageFailureText(state.reason)
}

@Composable
internal fun languageFailureText(reason: LanguagePacks.Failure): String = stringResource(
    when (reason) {
        LanguagePacks.Failure.NETWORK -> R.string.v59_lang_download_failed
        LanguagePacks.Failure.STORAGE -> R.string.v66_lang_failed_storage
        LanguagePacks.Failure.UNAVAILABLE -> R.string.v66_lang_failed_other
    },
)

@Composable
internal fun languageTextColor(ready: Boolean, selected: Boolean): Color =
    NeuTheme.colors.let { if (!ready) it.contentMuted else if (selected) it.accent else it.content }

@Composable
internal fun languageBoxColor(ready: Boolean): Color = NeuTheme.colors.let { if (ready) it.accent else it.contentMuted.copy(alpha = 0.6f) }

/** Dilin uygulamanın dilindeki adı; sistem bilmiyorsa İngilizcesi. */
internal fun displayName(lang: AppLanguage, active: AppLanguage): String {
    // Bölgesi ya da yazısı ayrı olan dillerde (pt-PT, zh-TW) o da yazılır
    val name = if ('-' in lang.code) lang.locale.getDisplayName(active.locale) else lang.locale.getDisplayLanguage(active.locale)
    val head = name.substringBefore(' ')
    val known = head.isNotBlank() && !head.equals(lang.locale.language, ignoreCase = true) && !head.equals(lang.code.substringBefore('-'), ignoreCase = true)
    return if (known) name.replaceFirstChar { it.titlecase(active.locale) } else lang.english
}

/** Seçili dil, kurulu diller, ötekiler; her grup kendi adına göre. */
internal fun orderLanguages(active: AppLanguage, installed: (AppLanguage) -> Boolean): List<AppLanguage> {
    val collator = java.text.Collator.getInstance(active.locale)
    return AppLanguage.entries.sortedWith(
        compareBy<AppLanguage> { it != active }.thenBy { !installed(it) }.thenComparator { a, b -> collator.compare(displayName(a, active), displayName(b, active)) },
    )
}

/** Arama: dilin kendi adı, uygulamanın dilindeki adı, İngilizce adı ya da kodu (büyük/küçük harf ve imler önemsiz). */
internal fun matchesLanguage(lang: AppLanguage, active: AppLanguage, query: String): Boolean {
    val q = fold(query.trim())
    return q.isEmpty() || fold(lang.code) == q || listOf(lang.nativeName, lang.english, displayName(lang, active)).any { fold(it).contains(q) }
}

private val MARKS = Regex("\\p{Mn}+")
private fun fold(s: String): String =
    Normalizer.normalize(s.replace('ı', 'i').replace('İ', 'i'), Normalizer.Form.NFD).replace(MARKS, "").lowercase(Locale.ROOT)
