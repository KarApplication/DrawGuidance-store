package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.V64CorelFx
import com.karapp.drawguidance.data.model.V64CorelFx.Kind
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlin.math.roundToInt
import com.karapp.drawguidance.i18n.I18n.pct

/** v64 K3 vektör efektinin adı. */
fun corelFxLabel(k: Kind): Int = when (k) {
    Kind.BLEND -> R.string.v64_fx_blend
    Kind.CONTOUR -> R.string.v64_fx_contour
    Kind.PUSH_PULL -> R.string.v64_fx_push_pull
    Kind.ZIPPER -> R.string.v64_fx_zipper
    Kind.TWISTER -> R.string.v64_fx_twister
    Kind.DROP_SHADOW -> R.string.v64_fx_drop_shadow
    Kind.INNER_SHADOW -> R.string.v64_fx_inner_shadow
    Kind.BLOCK_SHADOW -> R.string.v64_fx_block_shadow
    Kind.EXTRUDE -> R.string.v64_fx_extrude
    Kind.BEVEL -> R.string.v64_fx_bevel
    Kind.LENS -> R.string.v64_fx_lens
    Kind.TRANSPARENCY -> R.string.v64_fx_transparency
    Kind.ENVELOPE -> R.string.v64_fx_envelope
    Kind.PERSPECTIVE -> R.string.v64_fx_perspective
    Kind.POWERCLIP -> R.string.v64_fx_powerclip
}

private fun corelFxIcon(k: Kind) = when (k) {
    Kind.BLEND -> Icons.Filled.Gradient
    Kind.CONTOUR -> Icons.Filled.Adjust
    Kind.PUSH_PULL -> Icons.Filled.Star
    Kind.ZIPPER -> Icons.Filled.Timeline
    Kind.TWISTER -> Icons.Filled.Cyclone
    Kind.DROP_SHADOW -> Icons.Filled.Layers
    Kind.INNER_SHADOW -> Icons.Filled.InvertColors
    Kind.BLOCK_SHADOW -> Icons.Filled.ViewInAr
    Kind.EXTRUDE -> Icons.Filled.ViewInAr
    Kind.BEVEL -> Icons.Filled.Crop32
    Kind.LENS -> Icons.Filled.ZoomIn
    Kind.TRANSPARENCY -> Icons.Filled.Opacity
    Kind.ENVELOPE -> Icons.Filled.Mail
    Kind.PERSPECTIVE -> Icons.Filled.Transform
    Kind.POWERCLIP -> Icons.Filled.CropFree
}

private val swatches = listOf("#000000", "#FFFFFF", "#7F7F7F", "#E53935", "#FB8C00", "#FDD835", "#43A047", "#1E88E5", "#8E24AA")

private fun hexColor(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

/**
 * v64 K3 Nesne › Vektör efektleri: dört grup (Şekil, Bozma, Gölge ve derinlik, Görünüm). Ayarlı efektler önizlenir;
 * Uygula tek geri alma adımı. Zarf, perspektif ve PowerClip dokununca uygulanır.
 */
@Composable
fun V64CorelFxPanel(viewModel: CanvasEditViewModel) {
    var kind by remember { mutableStateOf<Kind?>(null) }
    var p by remember { mutableStateOf(V64CorelFx.Params()) }
    var message by remember { mutableStateOf<String?>(null) }
    val needTwo = stringResource(R.string.v64_fx_need_two)
    val needOne = stringResource(R.string.v64_fx_need_one)
    val clipRelease = viewModel.hasClipMask()
    LaunchedEffect(kind, p) { kind?.let { if (!viewModel.previewCorelFx(it, p)) message = if (it == Kind.BLEND) needTwo else needOne else message = null } }
    DisposableEffect(Unit) { onDispose { viewModel.cancelCorelFx() } }
    fun pick(k: Kind) {
        if (!viewModel.canCorelFx(k)) { message = if (k == Kind.BLEND) needTwo else needOne; kind = null; viewModel.cancelCorelFx(); return }
        message = null
        if (k in V64CorelFx.delegated) { kind = null; viewModel.applyCorelFx(k, p); return }
        kind = if (kind == k) null else k
        if (kind == null) viewModel.cancelCorelFx()
    }
    @Composable fun action(k: Kind) = PanelAction(
        "v64_fx_${k.name.lowercase()}", corelFxIcon(k),
        stringResource(if (k == Kind.POWERCLIP && clipRelease) R.string.v64_fx_powerclip_release else corelFxLabel(k)), kind == k,
    ) { pick(k) }
    Column(Modifier.fillMaxWidth().testTag("v64_corel_fx"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelGroups(listOf(
            PanelGroup(stringResource(R.string.v64_fx_grp_shape), Icons.Filled.Category, listOf(Kind.BLEND, Kind.CONTOUR, Kind.ENVELOPE, Kind.PERSPECTIVE, Kind.POWERCLIP).map { action(it) }),
            PanelGroup(stringResource(R.string.v64_fx_grp_distort), Icons.Filled.Cyclone, listOf(Kind.PUSH_PULL, Kind.ZIPPER, Kind.TWISTER).map { action(it) }),
            PanelGroup(stringResource(R.string.v64_fx_grp_shadow), Icons.Filled.Layers, listOf(Kind.DROP_SHADOW, Kind.INNER_SHADOW, Kind.BLOCK_SHADOW, Kind.EXTRUDE, Kind.BEVEL).map { action(it) }),
            PanelGroup(stringResource(R.string.v64_fx_grp_look), Icons.Filled.Visibility, listOf(Kind.LENS, Kind.TRANSPARENCY).map { action(it) }),
        ))
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger, modifier = Modifier.testTag("v64_fx_msg")) }
        kind?.let { k ->
            V64CorelFxParams(k, p) { p = it }
            PanelFooter(listOf(
                PanelAction("v64_fx_cancel", Icons.Filled.Close, stringResource(R.string.cancel_button)) { kind = null; viewModel.cancelCorelFx() },
                PanelAction("v64_fx_apply", Icons.Filled.Check, stringResource(R.string.v64_fx_apply), selected = true) {
                    if (viewModel.applyCorelFx(k, p)) kind = null
                },
            ))
        }
    }
}

@Composable
private fun V64CorelFxParams(k: Kind, p: V64CorelFx.Params, set: (V64CorelFx.Params) -> Unit) {
    val muted = NeuTheme.colors.contentMuted
    @Composable fun slider(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, shown: String = value.roundToInt().toString(), onChange: (Float) -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(label) + " · " + shown, style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(0.42f))
            NeuSlider(value, onChange, range, Modifier.weight(0.58f).testTag(tag))
        }
    }
    @Composable fun colors() {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v64_fx_color), style = MaterialTheme.typography.labelSmall, color = muted)
            swatches.forEach { hex ->
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(hexColor(hex))
                        .border(if (p.colorHex == hex) 3.dp else 1.dp, if (p.colorHex == hex) NeuTheme.colors.accent else muted, CircleShape)
                        .clickable { set(p.copy(colorHex = hex)) }.testTag("v64_fx_color_$hex"),
                )
            }
        }
    }
    @Composable fun offsets() {
        slider(R.string.v64_fx_dx, p.dx, -80f..80f, "v64_fx_dx") { set(p.copy(dx = it.roundToInt().toFloat())) }
        slider(R.string.v64_fx_dy, p.dy, -80f..80f, "v64_fx_dy") { set(p.copy(dy = it.roundToInt().toFloat())) }
    }
    @Composable fun opacity() = slider(R.string.v64_fx_opacity, p.opacity, 0.05f..1f, "v64_fx_opacity", pct((p.opacity * 100).roundToInt())) { set(p.copy(opacity = it)) }
    @Composable fun light() = slider(R.string.v64_fx_light, p.light, -180f..180f, "v64_fx_light", "${p.light.roundToInt()}°") { set(p.copy(light = it.roundToInt().toFloat())) }
    Column(Modifier.testTag("v64_fx_params"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (k) {
            Kind.BLEND -> slider(R.string.v64_fx_steps, p.steps.toFloat(), 1f..40f, "v64_fx_steps") { set(p.copy(steps = it.roundToInt())) }
            Kind.CONTOUR -> {
                slider(R.string.v64_fx_steps, p.steps.toFloat(), 1f..20f, "v64_fx_steps") { set(p.copy(steps = it.roundToInt())) }
                slider(R.string.v64_fx_distance, p.distance, 2f..60f, "v64_fx_distance") { set(p.copy(distance = it.roundToInt().toFloat())) }
                NeuChip(stringResource(R.string.v64_fx_inward), p.inward, { set(p.copy(inward = !p.inward)) }, Modifier.testTag("v64_fx_inward"))
                colors()
            }
            Kind.PUSH_PULL, Kind.ZIPPER, Kind.TWISTER -> {
                slider(R.string.v64_fx_amount, p.amount, if (k == Kind.ZIPPER) 0f..1f else -1f..1f, "v64_fx_amount", pct((p.amount * 100).roundToInt())) { set(p.copy(amount = it)) }
                if (k != Kind.TWISTER) slider(R.string.v64_fx_detail, p.detail, 2f..30f, "v64_fx_detail") { set(p.copy(detail = it.roundToInt().toFloat())) }
                Text(stringResource(R.string.v64_fx_live_hint), style = MaterialTheme.typography.bodySmall, color = muted)
            }
            Kind.DROP_SHADOW -> {
                offsets(); opacity()
                slider(R.string.v64_fx_feather, p.feather, 0f..40f, "v64_fx_feather") { set(p.copy(feather = it.roundToInt().toFloat())) }
                colors()
            }
            Kind.INNER_SHADOW, Kind.BLOCK_SHADOW -> { offsets(); opacity(); colors() }
            Kind.EXTRUDE -> { offsets(); light() }
            Kind.BEVEL -> {
                slider(R.string.v64_fx_distance, p.distance, 1f..40f, "v64_fx_distance") { set(p.copy(distance = it.roundToInt().toFloat())) }
                light()
            }
            Kind.LENS -> {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    V64CorelFx.Lens.entries.forEach { l ->
                        val label = when (l) {
                            V64CorelFx.Lens.TINT -> R.string.v64_fx_lens_tint
                            V64CorelFx.Lens.BRIGHTEN -> R.string.v64_fx_lens_brighten
                            V64CorelFx.Lens.INVERT -> R.string.v64_fx_lens_invert
                            V64CorelFx.Lens.MAGNIFY -> R.string.v64_fx_lens_magnify
                            V64CorelFx.Lens.TRANSPARENT -> R.string.v64_fx_lens_transparent
                        }
                        NeuChip(stringResource(label), p.lens == l, { set(p.copy(lens = l)) }, Modifier.testTag("v64_fx_lens_${l.name.lowercase()}"))
                    }
                }
                when (p.lens) {
                    V64CorelFx.Lens.TINT -> colors()
                    V64CorelFx.Lens.BRIGHTEN, V64CorelFx.Lens.TRANSPARENT -> opacity()
                    V64CorelFx.Lens.MAGNIFY -> slider(R.string.v64_fx_magnify, p.magnify, 1.1f..6f, "v64_fx_magnify", "×" + "%.1f".format(p.magnify)) { set(p.copy(magnify = it)) }
                    V64CorelFx.Lens.INVERT -> {}
                }
            }
            Kind.TRANSPARENCY -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    V64CorelFx.Fade.entries.forEach { f ->
                        val label = when (f) {
                            V64CorelFx.Fade.UNIFORM -> R.string.v64_fx_fade_uniform
                            V64CorelFx.Fade.LINEAR -> R.string.v64_fx_fade_linear
                            V64CorelFx.Fade.RADIAL -> R.string.v64_fx_fade_radial
                        }
                        NeuChip(stringResource(label), p.fade == f, { set(p.copy(fade = f)) }, Modifier.testTag("v64_fx_fade_${f.name.lowercase()}"))
                    }
                }
                opacity()
                if (p.fade == V64CorelFx.Fade.LINEAR) slider(R.string.v64_fx_angle, p.angle, 0f..360f, "v64_fx_angle", "${p.angle.roundToInt()}°") { set(p.copy(angle = it.roundToInt().toFloat())) }
            }
            else -> {}
        }
    }
}
