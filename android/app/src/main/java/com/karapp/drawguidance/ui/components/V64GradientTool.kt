package com.karapp.drawguidance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.ui.common.hexToColor
import com.karapp.drawguidance.ui.drawing.Gradients
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme

/**
 * v64 K4e gradyan aracının kuralları (renk durakları ekle/sil/taşı, ters çevir, açı). Durak sayısı 2..[MAX_STOPS];
 * duraklar eşit aralıklıdır (sıraları taşınarak değişir).
 */
object V64Gradient {
    const val MAX_STOPS = 6
    val DEFAULT = GradientSpec(listOf("#7C3AED", "#EC4899"), 90f)

    /** Seçili duraktan sonra (rengi aynı) yeni durak; sınırdaysa değişmez. Yeni durağın konumu döner. */
    fun addStop(g: GradientSpec, at: Int): Pair<GradientSpec, Int> {
        if (g.colors.size >= MAX_STOPS) return g to at
        val i = at.coerceIn(0, g.colors.size - 1)
        val next = g.colors.toMutableList().apply { add(i + 1, g.colors[i]) }
        return g.copy(colors = next) to i + 1
    }

    fun removeStop(g: GradientSpec, at: Int): Pair<GradientSpec, Int> {
        if (g.colors.size <= 2) return g to at
        val i = at.coerceIn(0, g.colors.size - 1)
        return g.copy(colors = g.colors.filterIndexed { j, _ -> j != i }) to (i - 1).coerceAtLeast(0)
    }

    /** Durağı [dir] (−1 sola, +1 sağa) taşır. */
    fun moveStop(g: GradientSpec, at: Int, dir: Int): Pair<GradientSpec, Int> {
        val j = at + dir
        if (at !in g.colors.indices || j !in g.colors.indices) return g to at
        val next = g.colors.toMutableList().apply { val t = this[at]; this[at] = this[j]; this[j] = t }
        return g.copy(colors = next) to j
    }

    fun setStop(g: GradientSpec, at: Int, hex: String): GradientSpec =
        g.copy(colors = g.colors.mapIndexed { j, c -> if (j == at) hex.uppercase() else c })

    fun reverse(g: GradientSpec): GradientSpec = g.copy(colors = g.colors.reversed())

    fun angle(g: GradientSpec, degrees: Float): GradientSpec = g.copy(angle = ((degrees % 360f) + 360f) % 360f, radial = false)
}

/**
 * v64 K4e özel gradyan aracı (Boya kutusunun gradyanı, Düzenle › Gradyan ve Arka plan penceresi): hazır gradyanlar,
 * renk durakları (2–6; ekle, sil, sola/sağa taşı, seçili durağın rengi HSV/RGB seçiciyle), doğrusal/dairesel, açı
 * kaydırıcısı (0–360°), ters çevir ve büyük önizleme. [allowNone]: "Gradyan yok" kutusu (arka planda kaldırmak için).
 */
@Composable
fun V64GradientTool(
    value: GradientSpec?,
    onChange: (GradientSpec?) -> Unit,
    modifier: Modifier = Modifier,
    allowNone: Boolean = true,
) {
    val colors = NeuTheme.colors
    var editing by remember { mutableIntStateOf(0) }
    Column(modifier.fillMaxWidth().testTag("v64_gradient_tool"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NeuSectionTitle(stringResource(R.string.v64_grad_presets))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (allowNone) Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .border(if (value == null) 3.dp else 1.dp, if (value == null) colors.accent else colors.contentMuted.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable { onChange(null) }.testTag("v64_grad_none")
                    .semantics { contentDescription = "Gradyan yok"; if (value == null) selected = true },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Block, null, tint = colors.contentMuted) }
            Gradients.presets.forEachIndexed { i, g ->
                val chosen = value == g
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(g.brush())
                        .border(if (chosen) 3.dp else 1.dp, if (chosen) colors.accent else colors.contentMuted.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .clickable { onChange(g); editing = 0 }
                        .testTag("v64_grad_preset_$i")
                        .semantics { contentDescription = "Gradyan ${i + 1}"; if (chosen) selected = true },
                )
            }
        }
        if (value == null) {
            NeuButton(stringResource(R.string.v64_grad_custom), { onChange(V64Gradient.DEFAULT); editing = 0 }, Modifier.testTag("v64_grad_custom"))
            return@Column
        }
        val g = value
        val at = editing.coerceIn(0, g.colors.size - 1)
        // Önizleme
        Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(g.brush()).testTag("v64_grad_preview"))
        NeuSectionTitle(stringResource(R.string.v64_grad_stops))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            g.colors.forEachIndexed { i, hex ->
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(hexToColor(hex))
                        .border(if (at == i) 3.dp else 1.dp, if (at == i) colors.accent else colors.contentMuted, CircleShape)
                        .clickable { editing = i }.testTag("v64_grad_stop_$i")
                        .semantics { contentDescription = "Durak ${i + 1}"; if (at == i) selected = true },
                )
            }
            NeuIconButton(Icons.Filled.Add, stringResource(R.string.v64_grad_add), {
                val (n, k) = V64Gradient.addStop(g, at); onChange(n); editing = k
            }, modifier = Modifier.testTag("v64_grad_add"), size = 38.dp, enabled = g.colors.size < V64Gradient.MAX_STOPS)
            NeuIconButton(Icons.Filled.Delete, stringResource(R.string.v64_grad_remove), {
                val (n, k) = V64Gradient.removeStop(g, at); onChange(n); editing = k
            }, modifier = Modifier.testTag("v64_grad_remove"), size = 38.dp, enabled = g.colors.size > 2)
            NeuIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.v64_grad_left), {
                val (n, k) = V64Gradient.moveStop(g, at, -1); onChange(n); editing = k
            }, modifier = Modifier.testTag("v64_grad_left"), size = 38.dp, enabled = at > 0)
            NeuIconButton(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.v64_grad_right), {
                val (n, k) = V64Gradient.moveStop(g, at, 1); onChange(n); editing = k
            }, modifier = Modifier.testTag("v64_grad_right"), size = 38.dp, enabled = at < g.colors.size - 1)
            NeuIconButton(Icons.Filled.SwapHoriz, stringResource(R.string.v64_grad_reverse), {
                onChange(V64Gradient.reverse(g)); editing = g.colors.size - 1 - at
            }, modifier = Modifier.testTag("v64_grad_reverse"), size = 38.dp)
        }
        // Seçili durağın rengi (durak değişince seçici o renkle yeniden kurulur)
        key(at, g.colors.size) {
            com.karapp.drawguidance.ui.screens.canvasedit.components.HsvColorPicker(
                colorHex = g.colors[at], onColorChange = { onChange(V64Gradient.setStop(g, at, it)) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuChip(stringResource(R.string.v64_grad_linear), !g.radial, { onChange(g.copy(radial = false)) }, Modifier.testTag("v64_grad_linear"))
            NeuChip(stringResource(R.string.v64_grad_radial), g.radial, { onChange(g.copy(radial = true)) }, Modifier.testTag("v64_grad_radial"))
        }
        if (!g.radial) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v64_grad_angle), style = MaterialTheme.typography.labelLarge)
            NeuSlider(g.angle, { onChange(V64Gradient.angle(g, it.toInt().toFloat())) }, 0f..359f, Modifier.weight(1f).testTag("v64_grad_angle"))
            Text("${g.angle.toInt()}°", style = MaterialTheme.typography.labelMedium, color = colors.contentMuted, modifier = Modifier.width(44.dp))
        }
    }
}
