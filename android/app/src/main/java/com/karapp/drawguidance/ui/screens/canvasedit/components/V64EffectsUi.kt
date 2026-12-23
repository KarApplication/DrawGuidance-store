package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.fx.FxImage
import com.karapp.drawguidance.data.fx.V64Effects
import com.karapp.drawguidance.i18n.I18n
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSectionTitle
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * v64 K5–K7 efekt seçme penceresi: 12 kategori, kategorinin efektleri, seçili efektin ayarları ve canlı önizleme
 * (küçültülmüş resimde, arka planda); Uygula, Sıfırla, İptal. Hedef: seçili resim ya da elemanlar (resme çevrilir);
 * seçim yoksa etkin katman (sanatsal çizim) ya da sayfa.
 */
@Composable
fun V64EffectsSheet(
    source: suspend (Int) -> android.graphics.Bitmap?,
    onApply: (String, Map<String, Float>) -> Unit,
    onExtractPalette: (Int) -> Unit,
    onDismiss: () -> Unit,
    /** v64 K19 canlı efekti değiştirirken başlangıç efekti ve ayarları. */
    initialId: String? = null,
    initialValues: Map<String, Float> = emptyMap(),
    replacing: Boolean = false,
) {
    val colors = NeuTheme.colors
    val start = initialId?.let { V64Effects.find(it) }
    var category by remember { mutableIntStateOf(start?.category ?: 1) }
    var effectId by remember { mutableStateOf(start?.id ?: V64Effects.of(1).first().id) }
    val values = remember { mutableStateMapOf<String, Float>().apply { if (start != null) putAll(initialValues) } }
    var base by remember { mutableStateOf<FxImage?>(null) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var missing by remember { mutableStateOf(false) }
    val def = V64Effects.find(effectId)
    LaunchedEffect(Unit) {
        val bmp = source(320)
        if (bmp == null) { missing = true; return@LaunchedEffect }
        base = withContext(Dispatchers.Default) {
            val readable = com.karapp.drawguidance.platform.Compat.readable(bmp)
            val px = IntArray(readable.width * readable.height); readable.getPixels(px, 0, readable.width, 0, 0, readable.width, readable.height)
            FxImage(readable.width, readable.height, px)
        }
    }
    // Ayar değişince kısa bekleme sonrası önizleme yeniden hesaplanır
    val key = effectId + values.entries.sortedBy { it.key }.joinToString { "${it.key}=${it.value}" }
    LaunchedEffect(key, base) {
        val src = base ?: return@LaunchedEffect
        delay(120)
        busy = true
        preview = withContext(Dispatchers.Default) {
            val out = V64Effects.apply(effectId, src, values.toMap())
            android.graphics.Bitmap.createBitmap(out.px, out.w, out.h, android.graphics.Bitmap.Config.ARGB_8888)
        }
        busy = false
    }
    NeuSheet(onDismiss, full = true) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 18.dp).testTag("v64_fx_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.v64_fx_title), style = MaterialTheme.typography.headlineSmall)
            Box(
                Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)).background(colors.contentMuted.copy(alpha = 0.12f)).testTag("v64_fx_preview"),
                contentAlignment = Alignment.Center,
            ) {
                preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Fit) }
                if (missing) Text(stringResource(R.string.v64_fx_no_target), color = colors.contentMuted)
                if (busy) CircularProgressIndicator(Modifier.width(28.dp).height(28.dp))
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                V64Effects.categories.forEachIndexed { i, (tr, _) ->
                    NeuChip(I18n.tr(tr), category == i + 1, {
                        category = i + 1; effectId = V64Effects.of(i + 1).first().id; values.clear()
                    }, Modifier.testTag("v64_fx_cat_${i + 1}"))
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                V64Effects.of(category).forEach { d ->
                    NeuChip(I18n.tr(d.tr), effectId == d.id, { effectId = d.id; values.clear() }, Modifier.testTag("v64_fx_${d.id}"))
                }
            }
            if (def != null && def.params.isNotEmpty()) {
                NeuSectionTitle(stringResource(R.string.v64_fx_settings))
                def.params.forEach { p ->
                    val v = values[p.key] ?: p.def
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(I18n.tr(p.label), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(110.dp))
                        NeuSlider(v, { x -> values[p.key] = if (p.integer) Math.round(x).toFloat() else x }, p.min..p.max, Modifier.weight(1f).testTag("v64_fx_param_${p.key}"))
                        Text(if (p.integer) v.toInt().toString() else String.format(java.util.Locale.ROOT, "%.2f", v), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted, modifier = Modifier.width(48.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuButton(stringResource(R.string.v64_fx_reset), { values.clear() }, Modifier.weight(1f).testTag("v64_fx_reset"), icon = Icons.Filled.Restore)
                NeuButton(stringResource(R.string.cancel_button), onDismiss, Modifier.weight(1f).testTag("v64_fx_cancel"), icon = Icons.Filled.Close)
                NeuButton(stringResource(if (replacing) R.string.v64_fx_replace else R.string.v64_fx_apply), {
                    if (effectId == "palette_extraction") onExtractPalette((values["colors"] ?: 6f).toInt())
                    onApply(effectId, values.toMap()); onDismiss()
                }, Modifier.weight(1f).testTag("v64_fx_apply"), primary = true, icon = Icons.Filled.Check, enabled = !missing)
            }
        }
    }
}
