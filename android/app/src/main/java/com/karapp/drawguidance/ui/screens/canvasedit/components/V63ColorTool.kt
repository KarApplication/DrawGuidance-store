package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.common.hexToColor
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v63 Renk düğmesinin hedefi: çizim rengi (fırça ve şekil) ya da arka plan (kâğıt) rengi. */
enum class ColorTarget { DRAW, BACKGROUND }

/**
 * v63 Çiz menüsündeki (basit modlarda orta menüdeki) Renk penceresi: iki sekme. "Çizim rengi" fırçanın ve yeni şekillerin
 * rengi ([onDrawColor]); "Arka plan rengi" kâğıdın rengi ([onBackgroundColor]). Hızlı renkler ve HSV seçici; seçilen renk
 * hemen uygulanır.
 */
@Composable
fun V63ColorSheet(
    drawHex: String,
    backgroundHex: String,
    onDrawColor: (String) -> Unit,
    onBackgroundColor: (String) -> Unit,
    onDismiss: () -> Unit,
    onEyedropper: (() -> Unit)? = null,
    /** v64 K4e yalnız fırça rengi: arka plan sekmesi yok, başlık "Fırça rengi". */
    brushOnly: Boolean = false,
) {
    val colors = NeuTheme.colors
    var target by rememberSaveable { mutableStateOf(ColorTarget.DRAW) }
    if (brushOnly) target = ColorTarget.DRAW
    var drawNow by remember { mutableStateOf(drawHex.uppercase()) }
    var bgNow by remember { mutableStateOf(backgroundHex.uppercase()) }
    val current = if (target == ColorTarget.DRAW) drawNow else bgNow
    fun apply(hex: String) {
        val h = hex.uppercase()
        if (target == ColorTarget.DRAW) { drawNow = h; onDrawColor(h) } else { bgNow = h; onBackgroundColor(h) }
    }
    NeuSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().testTag("v63_color_sheet").verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (brushOnly) R.string.v64_brush_color else R.string.v63_color_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (onEyedropper != null && target == ColorTarget.DRAW) NeuIconButton(
                    Icons.Filled.Colorize, stringResource(R.string.v43_eyedropper), onEyedropper, modifier = Modifier.testTag("v63_color_eyedropper"),
                )
            }
            if (!brushOnly) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorTargetChip(stringResource(R.string.v63_color_draw), drawNow, target == ColorTarget.DRAW, { target = ColorTarget.DRAW }, "v63_color_tab_draw")
                ColorTargetChip(stringResource(R.string.v63_color_bg), bgNow, target == ColorTarget.BACKGROUND, { target = ColorTarget.BACKGROUND }, "v63_color_tab_bg")
            }
            Text(
                stringResource(if (target == ColorTarget.DRAW) R.string.v63_color_draw_hint else R.string.v63_color_bg_hint),
                style = MaterialTheme.typography.bodySmall, color = colors.contentMuted,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuickColors.forEach { hex ->
                    Box(
                        Modifier.weight(1f).size(26.dp).clip(CircleShape).background(hexToColor(hex))
                            .border(if (hex.equals(current, true)) 3.dp else 1.dp, if (hex.equals(current, true)) colors.accent else colors.contentMuted.copy(alpha = 0.4f), CircleShape)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { apply(hex) }
                            .testTag("v63_quick_${hex.removePrefix("#")}"),
                    )
                }
            }
            // Sekme değişince seçici o sekmenin rengiyle yeniden kurulur
            key(target) { HsvColorPicker(colorHex = current, onColorChange = { apply(it) }) }
        }
    }
}

@Composable
private fun ColorTargetChip(label: String, hex: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        NeuChip(label, selected, onClick, Modifier.testTag(tag))
        Box(Modifier.size(18.dp).clip(CircleShape).background(hexToColor(hex)).border(1.dp, NeuTheme.colors.contentMuted.copy(alpha = 0.5f), CircleShape))
    }
}
