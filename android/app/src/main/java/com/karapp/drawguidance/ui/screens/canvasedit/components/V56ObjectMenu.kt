package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.V56Arrange
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlin.math.roundToInt
import com.karapp.drawguidance.i18n.I18n.pct

/** v56 K9 Nesne kategorileri: her biri kendi düğmesiyle ayrı alt panel sekmesinde açılır. */
enum class V56ObjectCategory(val id: String, val icon: ImageVector, val title: Int) {
    ALIGN("align", Icons.Filled.AlignHorizontalCenter, R.string.v56_align_title),
    EFFECTS("effects", Icons.Filled.AutoAwesome, R.string.v56_effects_title),
    PATHFINDER("pathfinder", Icons.Filled.JoinInner, R.string.v56_pathfinder),
    PATH_EDIT("path_edit", Icons.Filled.Timeline, R.string.v56_path_edit),
    REPEAT("repeat", Icons.Filled.Repeat, R.string.v56_repeat_title),
    /** v64 K3 CorelDRAW vektör efektleri (yalnız vektörel çizim). */
    VECTOR_FX("vector_fx", Icons.Filled.AutoFixHigh, R.string.v64_fx_title),
}

/** Bu çizimde açık olan Nesne kategorileri. */
fun v56ObjectCategories(viewModel: CanvasEditViewModel): List<V56ObjectCategory> = V56ObjectCategory.entries.filter {
    when (it) {
        V56ObjectCategory.ALIGN -> viewModel.v56(V56Flags.Feature.ADV_ALIGN)
        V56ObjectCategory.EFFECTS -> viewModel.v56(V56Flags.Feature.ADV_EFFECTS)
        V56ObjectCategory.PATHFINDER -> viewModel.v56(V56Flags.Feature.ADV_PATHFINDER)
        V56ObjectCategory.PATH_EDIT -> viewModel.v56(V56Flags.Feature.ADV_NODES)
        V56ObjectCategory.REPEAT -> viewModel.v56(V56Flags.Feature.ADV_TRANSFORM) || viewModel.v56(V56Flags.Feature.ADV_REPEAT)
        // v64 K19 sanatsal çizimde de (vektör katmanındaki şekiller için)
        V56ObjectCategory.VECTOR_FX -> viewModel.v56(V56Flags.Feature.VECTOR_TOOLS) ||
            viewModel.canvas.value?.kind == com.karapp.drawguidance.data.model.CanvasKind.SIMPLE_ART
    }
}

/** Nesne seçicisi: her kategori simgeli bir düğme; dokununca kategori kendi sekmesinde açılır. */
@Composable
fun V56ObjectChooser(viewModel: CanvasEditViewModel, onOpen: (V56ObjectCategory) -> Unit) {
    val cats = v56ObjectCategories(viewModel)
    PanelGroups(
        listOf(PanelGroup(stringResource(R.string.v56_object_menu), Icons.Filled.Category, cats.map { c ->
            PanelAction("v56_objcat_${c.id}", c.icon, stringResource(c.title), onClick = { onOpen(c) })
        })),
        Modifier.testTag("v56_object_menu"),
    )
}

/** Bir Nesne kategorisinin alt paneli. [onDone] işlem tamamlanınca sekmeyi kapatır. */
@Composable
fun V56ObjectCategoryPanel(viewModel: CanvasEditViewModel, category: V56ObjectCategory, onDone: () -> Unit) {
    var effect by remember { mutableStateOf<V56Arrange.Effect?>(null) }
    Column(Modifier.testTag("v56_objpanel_${category.id}"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (category) {
            V56ObjectCategory.ALIGN -> AlignPanel(viewModel)
            V56ObjectCategory.EFFECTS -> {
                PanelGroups(listOf(PanelGroup(stringResource(R.string.v56_effects_title), Icons.Filled.AutoAwesome, listOfNotNull(
                    PanelAction("v56_fx_twirl", Icons.Filled.Cyclone, stringResource(R.string.v56_fx_twirl), onClick = { if (viewModel.canEffect()) effect = V56Arrange.Effect.TWIRL }),
                    PanelAction("v56_fx_pucker", Icons.Filled.Compress, stringResource(R.string.v56_fx_pucker), onClick = { if (viewModel.canEffect()) effect = V56Arrange.Effect.PUCKER }),
                    PanelAction("v56_fx_bloat", Icons.Filled.Expand, stringResource(R.string.v56_fx_bloat), onClick = { if (viewModel.canEffect()) effect = V56Arrange.Effect.BLOAT }),
                    if (viewModel.v56(V56Flags.Feature.REFLECTION_LIQUIFY)) PanelAction("v56_fx_reflection", Icons.Filled.Flip, stringResource(R.string.v56_reflection), onClick = { viewModel.reflectSelection(); onDone() }) else null,
                ))))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { V56EffectChips(viewModel, onDone) }
            }
            V56ObjectCategory.PATHFINDER -> V56PathfinderSection(viewModel, onDone)
            V56ObjectCategory.PATH_EDIT -> V56PathEditSection(viewModel, onDone)
            V56ObjectCategory.REPEAT -> {
                if (viewModel.v56(V56Flags.Feature.ADV_TRANSFORM)) PanelGroups(listOf(PanelGroup(stringResource(R.string.v56_repeat_title), Icons.Filled.Repeat, listOf(
                    PanelAction("v56_obj_repeat", Icons.Filled.Repeat, stringResource(R.string.v56_tf_repeat), onClick = { viewModel.repeatTransform(false) }),
                    PanelAction("v56_obj_duplicate", Icons.Filled.ContentCopy, stringResource(R.string.v56_tf_duplicate), onClick = { viewModel.repeatTransform(true) }),
                ))))
                // v56 aşama 8A canlı tekrar: doğrusal, ızgara, dairesel, aynalı, adımla çoğalt
                V56RepeatSection(viewModel)
            }
            V56ObjectCategory.VECTOR_FX -> V64CorelFxPanel(viewModel)
        }
    }
    effect?.let { e -> V56EffectDialog(viewModel, e) { effect = null } }
}

@Composable
private fun AlignPanel(viewModel: CanvasEditViewModel) {
    var ref by remember { mutableStateOf(V56Arrange.Ref.SELECTION) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(V56Arrange.Ref.PAPER to R.string.v56_align_ref_paper, V56Arrange.Ref.SELECTION to R.string.v56_align_ref_selection, V56Arrange.Ref.KEY to R.string.v56_align_ref_key)
            .forEach { (r, label) -> NeuChip(stringResource(label), ref == r, { ref = r }, Modifier.testTag("v56_align_ref_${r.name.lowercase()}")) }
    }
    if (ref == V56Arrange.Ref.KEY) Text(stringResource(R.string.v56_align_key_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
    fun a(al: V56Arrange.Align, icon: ImageVector, label: Int) = al to (icon to label)
    val aligns = listOf(
        a(V56Arrange.Align.LEFT, Icons.Filled.AlignHorizontalLeft, R.string.v56_align_left),
        a(V56Arrange.Align.HCENTER, Icons.Filled.AlignHorizontalCenter, R.string.v56_align_hcenter),
        a(V56Arrange.Align.RIGHT, Icons.Filled.AlignHorizontalRight, R.string.v56_align_right),
        a(V56Arrange.Align.TOP, Icons.Filled.AlignVerticalTop, R.string.v56_align_top),
        a(V56Arrange.Align.VCENTER, Icons.Filled.AlignVerticalCenter, R.string.v56_align_vcenter),
        a(V56Arrange.Align.BOTTOM, Icons.Filled.AlignVerticalBottom, R.string.v56_align_bottom),
    )
    val dists = listOf(
        Triple(V56Arrange.Distribute.HORIZONTAL, Icons.Filled.HorizontalDistribute, R.string.v56_distribute_h),
        Triple(V56Arrange.Distribute.VERTICAL, Icons.Filled.VerticalDistribute, R.string.v56_distribute_v),
        Triple(V56Arrange.Distribute.SPACE_H, Icons.Filled.SpaceBar, R.string.v56_space_h),
        Triple(V56Arrange.Distribute.SPACE_V, Icons.Filled.Height, R.string.v56_space_v),
    )
    PanelGroups(listOf(
        PanelGroup(stringResource(R.string.v56_align_title), Icons.Filled.AlignHorizontalCenter, aligns.map { (al, p) ->
            PanelAction("v56_align_${al.name.lowercase()}", p.first, stringResource(p.second), onClick = { viewModel.alignObjects(al, ref) })
        }),
        PanelGroup(stringResource(R.string.v56_grp_distribute), Icons.Filled.HorizontalDistribute, dists.map { (d, icon, label) ->
            PanelAction("v56_distribute_${d.name.lowercase()}", icon, stringResource(label), onClick = { viewModel.distributeObjects(d) })
        }),
    ))
}

/** Efekt miktarı (önizlemeli): Uygula tek geri alma adımı, İptal belgeyi değiştirmez. */
@Composable
private fun V56EffectDialog(viewModel: CanvasEditViewModel, effect: V56Arrange.Effect, onClose: () -> Unit) {
    var amount by remember(effect) { mutableFloatStateOf(V56Arrange.default(effect)) }
    LaunchedEffect(effect, amount) { viewModel.previewEffect(effect, amount) }
    // Sekme kapatılırsa da önizleme biter (uygulandıysa etkisiz)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { viewModel.cancelEffect() } }
    val label = stringResource(when (effect) { V56Arrange.Effect.TWIRL -> R.string.v56_fx_twirl; V56Arrange.Effect.PUCKER -> R.string.v56_fx_pucker; V56Arrange.Effect.BLOAT -> R.string.v56_fx_bloat })
    InlineDialog(
        onDismissRequest = { viewModel.cancelEffect(); onClose() }, containerColor = NeuTheme.colors.background,
        title = { Text(label) },
        text = {
            Column(Modifier.testTag("v56_fx_dialog"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.v56_fx_amount) + " · " + if (effect == V56Arrange.Effect.TWIRL) "${amount.roundToInt()}°" else pct((amount * 100).roundToInt()))
                NeuSlider(amount, { amount = it }, V56Arrange.range(effect), Modifier.widthIn(min = 220.dp).testTag("v56_fx_amount"))
            }
        },
        confirmButton = { TextButton(onClick = { viewModel.applyEffect(effect, amount); onClose() }, modifier = Modifier.testTag("v56_fx_apply")) { Text(stringResource(R.string.ok_button)) } },
        dismissButton = { TextButton(onClick = { viewModel.cancelEffect(); onClose() }) { Text(stringResource(R.string.cancel_button)) } },
    )
}
