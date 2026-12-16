package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.V56Arrange
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlin.math.roundToInt

/**
 * v64 K3 Özellikler (madde 5.1, 5.3): seçimin konumu ve boyutu sayıyla (X, Y, genişlik, yükseklik; oranı koru),
 * döndürme (−90°, −15°, +15°, +90°) ve hızlı hizalama (tek nesne kâğıda, birden çok nesne seçime göre). Dolgu ve kontur
 * aynı panelde şeklin biçim bölümünde.
 */
@Composable
fun V64TransformSection(viewModel: CanvasEditViewModel) {
    val canvas by viewModel.canvas.collectAsState()
    val selected by viewModel.selectedIds.collectAsState()
    val box = remember(canvas?.strokes, selected) { viewModel.selectionBox() } ?: return
    var keep by remember { mutableStateOf(true) }
    val muted = NeuTheme.colors.contentMuted
    Column(Modifier.fillMaxWidth().testTag("v64_props_transform"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.v64_tf_title), style = MaterialTheme.typography.labelLarge, color = NeuTheme.colors.accent)
        val x = box[0]; val y = box[1]; val w = box[2] - box[0]; val h = box[3] - box[1]
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField(stringResource(R.string.v64_tf_x), x, "v64_tf_x", Modifier.weight(1f)) { viewModel.setSelectionBox(it, y, w, h) }
            NumberField(stringResource(R.string.v64_tf_y), y, "v64_tf_y", Modifier.weight(1f)) { viewModel.setSelectionBox(x, it, w, h) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberField(stringResource(R.string.v64_tf_w), w, "v64_tf_w", Modifier.weight(1f)) { nw ->
                val nh = if (keep && w > 0.01f) h * nw / w else h
                viewModel.setSelectionBox(x, y, nw, nh)
            }
            NumberField(stringResource(R.string.v64_tf_h), h, "v64_tf_h", Modifier.weight(1f)) { nh ->
                val nw = if (keep && h > 0.01f) w * nh / h else w
                viewModel.setSelectionBox(x, y, nw, nh)
            }
        }
        NeuChip(stringResource(R.string.v64_tf_keep_ratio), keep, { keep = !keep }, Modifier.testTag("v64_tf_keep"))
        PanelGroups(listOf(
            PanelGroup(stringResource(R.string.v64_tf_rotate), Icons.AutoMirrored.Filled.RotateRight, listOf(
                PanelAction("v64_tf_rot_m90", Icons.AutoMirrored.Filled.RotateLeft, "−90°") { viewModel.rotateSelectionBy(-90f) },
                PanelAction("v64_tf_rot_m15", Icons.AutoMirrored.Filled.RotateLeft, "−15°") { viewModel.rotateSelectionBy(-15f) },
                PanelAction("v64_tf_rot_p15", Icons.AutoMirrored.Filled.RotateRight, "+15°") { viewModel.rotateSelectionBy(15f) },
                PanelAction("v64_tf_rot_p90", Icons.AutoMirrored.Filled.RotateRight, "+90°") { viewModel.rotateSelectionBy(90f) },
            )),
            PanelGroup(stringResource(R.string.v56_align_title), Icons.Filled.AlignHorizontalCenter, listOf(
                PanelAction("v64_tf_align_left", Icons.Filled.AlignHorizontalLeft, stringResource(R.string.v56_align_left)) { viewModel.alignQuick(V56Arrange.Align.LEFT) },
                PanelAction("v64_tf_align_hcenter", Icons.Filled.AlignHorizontalCenter, stringResource(R.string.v56_align_hcenter)) { viewModel.alignQuick(V56Arrange.Align.HCENTER) },
                PanelAction("v64_tf_align_right", Icons.Filled.AlignHorizontalRight, stringResource(R.string.v56_align_right)) { viewModel.alignQuick(V56Arrange.Align.RIGHT) },
                PanelAction("v64_tf_align_top", Icons.Filled.AlignVerticalTop, stringResource(R.string.v56_align_top)) { viewModel.alignQuick(V56Arrange.Align.TOP) },
                PanelAction("v64_tf_align_vcenter", Icons.Filled.AlignVerticalCenter, stringResource(R.string.v56_align_vcenter)) { viewModel.alignQuick(V56Arrange.Align.VCENTER) },
                PanelAction("v64_tf_align_bottom", Icons.Filled.AlignVerticalBottom, stringResource(R.string.v56_align_bottom)) { viewModel.alignQuick(V56Arrange.Align.BOTTOM) },
            )),
        ))
        Text(stringResource(R.string.v64_tf_align_hint), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/** Sayı alanı: Bitti'ye basınca ya da odak çıkınca değer uygulanır. */
@Composable
private fun NumberField(label: String, value: Float, tag: String, modifier: Modifier, onDone: (Float) -> Unit) {
    var text by remember(value) { mutableStateOf(value.roundToInt().toString()) }
    LaunchedEffect(value) { text = value.roundToInt().toString() }
    var focused by remember { mutableStateOf(false) }
    fun commit() { text.replace(',', '.').toFloatOrNull()?.let { if ((it - value) != 0f) onDone(it) } }
    OutlinedTextField(
        value = text, onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '-' } },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        modifier = modifier.testTag(tag).onFocusChanged { st -> if (focused && !st.isFocused) commit(); focused = st.isFocused },
    )
}
