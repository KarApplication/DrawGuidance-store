package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.library.science.ParamDef
import com.karapp.drawguidance.content.library.science.ParamError
import com.karapp.drawguidance.content.library.science.ParamModel
import com.karapp.drawguidance.content.library.science.Units
import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.i18n.I18n
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.theme.NeuTheme

/**
 * v64 K9 (fen planı 1.2 ve 1.4) ortak hata kutusu: ne oldu (başlık), nerede (girdinin sorunlu bölümü altı çizili),
 * neden (açılır kısa kural), ne yapabilirim (dokununca uygulanan öneriler). Hatalı girdi uygulanmaz; son geçerli
 * çizim kalır.
 */
object V64Sci {
    /** Öneriye dokununca uygulanacak metin: sembol düzeltmesi sorunlu bölümün yerine yazılır; ad ya da "v = 10" doğrudan. */
    fun applyHint(input: String, e: ParamError, hint: String): String {
        val c = e.chem ?: return hint
        if (c.code == ChemError.Code.UNKNOWN_NAME) return hint
        if (c.pos < 0 || c.pos > input.length) return hint
        val end = (if (c.end > c.pos) c.end else c.pos + c.arg.length.coerceAtLeast(1)).coerceAtMost(input.length)
        return input.replaceRange(c.pos, end, hint)
    }

    /** Sorunlu bölüm (başlangıç, bitiş) ya da null. */
    fun span(input: String, e: ParamError): Pair<Int, Int>? {
        val c = e.chem
        val (p, q) = when {
            c != null && c.pos >= 0 -> c.pos to (if (c.end > c.pos) c.end else c.pos + 1)
            e.math != null && e.math!!.pos >= 0 -> e.math!!.pos to e.math!!.pos + 1
            else -> return null
        }
        if (input.isEmpty() || p >= input.length) return null
        return p to q.coerceIn(p + 1, input.length)
    }

    fun hints(e: ParamError): List<String> = (e.chem?.hint ?: e.hint).split('|').map { it.trim() }.filter { it.isNotEmpty() }

    /** Parametrenin okunur adı: "İlk hız (v)" (ad önce, simge parantezde; çeviri 9 dilde). */
    fun name(d: ParamDef): String {
        val t = I18n.tr(d.title)
        return if (d.symbol.isBlank() || d.symbol == t) t else "$t (${d.symbol})"
    }

    fun unit(d: ParamDef, raw: Map<String, String> = emptyMap()): String = Units.name(raw, d.unit).let { u -> if (u.isEmpty() || u == "°") u else " $u" }
    /** Alan aralığı ve adımı gösterilen birimde. */
    fun step(d: ParamDef, raw: Map<String, String>): String = Units.chosen(raw, d.unit)?.let { Units.num(d.step * it.k) } ?: ParamModel.num(d.step, 2)
}

@Composable
private fun chemTitle(c: ChemError): String = when (c.code) {
    ChemError.Code.EMPTY -> stringResource(R.string.v45_chem_empty)
    ChemError.Code.SYNTAX -> stringResource(R.string.v64_sci_syntax)
    ChemError.Code.UNKNOWN_SYMBOL, ChemError.Code.UNKNOWN_ELEMENT -> stringResource(R.string.v64_sci_unknown_symbol, c.arg)
    ChemError.Code.UNSUPPORTED_ELEMENT -> stringResource(R.string.v64_sci_unsupported_element, c.arg)
    ChemError.Code.VALENCE -> stringResource(R.string.v45_chem_valence, c.arg)
    ChemError.Code.HYDROGEN_COUNT -> stringResource(R.string.v45_chem_hydrogen)
    ChemError.Code.TOO_LARGE -> stringResource(R.string.v64_sci_too_large)
    ChemError.Code.IONIC -> stringResource(R.string.v45_chem_ionic, c.arg)
    ChemError.Code.PARENTHESIS -> stringResource(R.string.v45_chem_parenthesis)
    ChemError.Code.RING -> stringResource(R.string.v45_chem_ring, c.arg)
    ChemError.Code.CHARGE -> stringResource(R.string.v64_sci_charge)
    ChemError.Code.UNKNOWN_NAME -> stringResource(R.string.v64_sci_unknown_name)
    // v64 K11 denklem
    ChemError.Code.NO_ARROW -> stringResource(R.string.v64_eq_no_arrow)
    ChemError.Code.UNBALANCED -> c.detail.split('/').let { p ->
        val el = if (c.arg == "±") stringResource(R.string.v64_eq_charge) else c.arg
        if (p.size == 2) stringResource(R.string.v64_eq_unbalanced, el, p[0], p[1]) else stringResource(R.string.v64_eq_cannot)
    }
    ChemError.Code.CANNOT_BALANCE -> stringResource(R.string.v64_eq_cannot)
}

@Composable
private fun chemWhy(c: ChemError): String? = when (c.code) {
    ChemError.Code.SYNTAX -> stringResource(R.string.v64_sci_why_syntax)
    ChemError.Code.UNKNOWN_SYMBOL, ChemError.Code.UNKNOWN_ELEMENT -> stringResource(R.string.v64_sci_why_symbol)
    ChemError.Code.UNSUPPORTED_ELEMENT -> stringResource(R.string.v64_sci_why_bracket)
    ChemError.Code.VALENCE -> c.detail.split('/').let { p -> if (p.size == 2) stringResource(R.string.v64_sci_why_valence, c.arg, p[0], p[1]) else null }
    ChemError.Code.HYDROGEN_COUNT -> stringResource(R.string.v64_sci_why_hydrogen)
    ChemError.Code.TOO_LARGE -> c.detail.split('/').let { p -> if (p.size == 2) stringResource(R.string.v64_sci_why_large, p[0], p[1]) else null }
    ChemError.Code.IONIC -> stringResource(R.string.v64_sci_why_ionic)
    ChemError.Code.PARENTHESIS, ChemError.Code.RING -> stringResource(R.string.v64_sci_why_pair)
    ChemError.Code.UNKNOWN_NAME -> stringResource(R.string.v64_sci_why_name)
    ChemError.Code.NO_ARROW -> stringResource(R.string.v64_eq_why_no_arrow)
    ChemError.Code.UNBALANCED -> stringResource(R.string.v64_eq_why_unbalanced)
    ChemError.Code.CANNOT_BALANCE -> stringResource(R.string.v64_eq_why_cannot)
    else -> null
}

/** Hata kutusu (kırmızı): başlık, altı çizili girdi, "Neden?" ve öneriler. */
@Composable
fun SciErrorBox(error: ParamError, input: String, model: ParamModel?, onApply: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    var why by remember(error) { mutableStateOf(false) }
    val c = error.chem
    val title = if (c != null) chemTitle(c) else paramErrorText(error)
    val explain: String? = when {
        c != null -> chemWhy(c)
        error.code == ParamError.Code.OUT_OF_RANGE -> model?.defs?.firstOrNull { it.key == error.key || it.symbol == error.detail }?.let { d ->
            stringResource(R.string.v64_param_help_range, V64Sci.name(d), ParamModel.num(d.min, 2), ParamModel.num(d.max, 2), V64Sci.unit(d).trim())
        }
        else -> null
    }
    Column(
        modifier.fillMaxWidth().background(colors.danger.copy(alpha = 0.08f), RoundedCornerShape(12.dp)).padding(10.dp).testTag("param_error"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, color = colors.danger, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("param_error_title"))
        V64Sci.span(input, error)?.let { (p, q) ->
            Text(
                buildAnnotatedString {
                    append(input.substring(0, p))
                    withStyle(SpanStyle(color = colors.danger, textDecoration = TextDecoration.Underline, background = colors.danger.copy(alpha = 0.15f))) { append(input.substring(p, q)) }
                    append(input.substring(q))
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), color = colors.content,
                modifier = Modifier.testTag("param_error_where"),
            )
        }
        if (explain != null) {
            TextButton(onClick = { why = !why }, modifier = Modifier.testTag("param_error_why")) {
                Text(stringResource(R.string.v64_sci_why), style = MaterialTheme.typography.labelMedium, color = colors.accent)
            }
            if (why) Text(explain, style = MaterialTheme.typography.bodySmall, color = colors.contentMuted, modifier = Modifier.testTag("param_error_explain"))
        }
        val hints = V64Sci.hints(error)
        if (hints.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.v64_sci_try), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted)
                hints.forEachIndexed { i, h ->
                    NeuChip(h, false, { onApply(V64Sci.applyHint(input, error, h)) }, Modifier.testTag("param_error_hint_$i"), icon = Icons.Filled.AutoFixHigh)
                }
            }
        }
    }
}

/** Uyarılar (sarı): çizim yapılır ama not düşülür. */
@Composable
fun SciNotes(codes: List<String>) {
    if (codes.none { it in setOf("EXAMPLE_ISOMER", "STEREO_IGNORED", "LARGE", "APPROX_ELEMENT", "TOTAL_REFLECTION", "NO_SLIDE", "VIEW_NOT_APPLICABLE", "EQ_NOT_IONIC", "EQ_STATES_ASSUMED", "EQ_NO_NET", "OUT_OF_SCALE") || it in com.karapp.drawguidance.content.library.science.SciChoices.notes }) return
    Column(Modifier.fillMaxWidth().background(Color(0x33FFC107), RoundedCornerShape(10.dp)).padding(8.dp).testTag("param_notes"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (c in codes) {
            // v64 K13 yeni şekillerin uyarıları içerik modülündedir
            com.karapp.drawguidance.content.library.science.SciChoices.notes[c]?.let { Text(I18n.tr(it), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.content) }
            val res = when (c) {
                "EXAMPLE_ISOMER" -> R.string.v64_sci_note_isomer
                "STEREO_IGNORED" -> R.string.v64_sci_note_stereo
                "LARGE" -> R.string.v64_sci_note_large
                "APPROX_ELEMENT" -> R.string.v64_sci_note_approx
                "TOTAL_REFLECTION" -> R.string.v64_note_total_reflection
                "EQ_NOT_IONIC" -> R.string.v64_eq_note_not_ionic
                "EQ_STATES_ASSUMED" -> R.string.v64_eq_note_states
                "EQ_NO_NET" -> R.string.v64_eq_note_no_net
                "VIEW_NOT_APPLICABLE" -> R.string.v64_sci_note_view
                "NO_SLIDE" -> R.string.v64_note_no_slide
                "OUT_OF_SCALE" -> R.string.v64_note_out_of_scale
                else -> null
            } ?: continue
            Text(stringResource(res), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.content)
        }
    }
}

/** "Neler destekleniyor?" penceresi (molekül şekli). */
@Composable
fun SciSupportDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.v64_sci_support_title)) },
        text = { Text(stringResource(R.string.v64_sci_support_body), modifier = Modifier.testTag("param_support_body")) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.v64_sci_close)) } },
        modifier = Modifier.testTag("param_support"),
    )
}

/** Parametre yardımı ("?"): tam ad, geçerli aralık ve adım. */
@Composable
fun ParamHelpDialog(d: ParamDef, raw: Map<String, String> = emptyMap(), onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(V64Sci.name(d)) },
        text = {
            Text(
                stringResource(R.string.v64_param_help_range, V64Sci.name(d), Units.shown(raw, d.unit, d.min), Units.shown(raw, d.unit, d.max), V64Sci.unit(d, raw).trim()) + "\n" +
                    stringResource(R.string.v64_param_help_step, V64Sci.step(d, raw) + V64Sci.unit(d, raw)),
                modifier = Modifier.testTag("param_help_body"),
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.v64_sci_close)) } },
        modifier = Modifier.testTag("param_help"),
    )
}

/** v64 K13 (F2) hangi okların, etiketlerin ve değerlerin görüneceği; altında birim seçimi. */
@Composable
fun ParamShowRow(ctl: com.karapp.drawguidance.ui.screens.canvasedit.state.ParamShapeController, model: ParamModel, raw: Map<String, String>) {
    val parts = remember(model, raw) { model.hideableParts(raw) }
    val hidden = raw[com.karapp.drawguidance.content.library.science.ParamValues.HIDE].orEmpty()
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("param_show_row"), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        for (p in parts) NeuChip(
            stringResource(when (p) { 'a' -> R.string.v64_show_arrows; 'n' -> R.string.v64_show_names; else -> R.string.v64_show_values }),
            p !in hidden, { ctl.toggleHidden(p) }, Modifier.testTag("param_show_$p"),
        )
        for (base in model.unitBases(raw)) {
            val cur = Units.name(raw, base)
            Text("|", color = NeuTheme.colors.contentMuted)
            for (u in listOf(base) + Units.options(base).map { it.name }) NeuChip(u, u == cur, { ctl.setUnit(base, u) }, Modifier.testTag("param_unit_${base}_$u"))
        }
    }
}

/** "?" düğmesi. */
@Composable
fun ParamHelpButton(d: ParamDef, raw: Map<String, String> = emptyMap()) {
    var open by remember { mutableStateOf(false) }
    com.karapp.drawguidance.ui.components.NeuIconButton(Icons.Filled.HelpOutline, stringResource(R.string.v64_param_help, V64Sci.name(d)), { open = true }, size = 32.dp,
        modifier = Modifier.testTag("param_help_${d.key}"))
    if (open) ParamHelpDialog(d, raw) { open = false }
}

/**
 * v64 K13 (fen planı Madde 7) kapalı formülün başka yapıları: "Başka yapı (2/7)" sıradakine geçer; adı bilinen yapılar
 * ayrı düğme. İzomerler arka planda hesaplanır, hazır olunca görünür.
 */
@Composable
fun ParamVariantChips(ctl: com.karapp.drawguidance.ui.screens.canvasedit.state.ParamShapeController, selected: com.karapp.drawguidance.data.model.Stroke?, model: ParamModel) {
    val raw = selected?.shape?.params.orEmpty()
    val state by androidx.compose.runtime.produceState<com.karapp.drawguidance.content.library.science.ParamVariants?>(null, model, raw) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { model.variants(raw) }
    }
    val v = state ?: return
    NeuChip(
        stringResource(R.string.v64_iso_next, v.current + 1, v.items.size), false,
        { ctl.setText(v.key, v.items[(v.current + 1) % v.items.size].first) },
        Modifier.testTag("param_variant_next"), icon = Icons.Filled.AutoFixHigh,
    )
    v.items.forEachIndexed { i, (text, name) ->
        if (name.isNotEmpty()) NeuChip(name, i == v.current, { ctl.setText(v.key, text) }, Modifier.testTag("param_variant_$i"))
    }
}
