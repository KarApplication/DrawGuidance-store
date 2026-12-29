package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.roundToInt
import androidx.compose.runtime.remember
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.screens.canvasedit.state.AnimationController
import com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController
import com.karapp.drawguidance.ui.theme.NeuTheme

private enum class AnimSection { NONE, SETTINGS, EXPORT }

/**
 * v59 K14d animasyon çubuğu (tuvalin üstünde): oynat/durdur, önceki/sonraki kare, kare listesi, kare ekle/çoğalt;
 * ayarlar (hız, soğan kabuğu, döngü, arka/ön plan) ve dışa aktarma (GIF/MP4) çubuğun altında açılır alan olarak açılır.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimationBar(
    controller: AnimationController,
    layers: List<Layer>,
    activeLayer: String,
    playing: Int?,
    settings: AnimationAssist.Settings,
    defaultName: String,
    modifier: Modifier = Modifier,
) {
    val colors = NeuTheme.colors
    var section by rememberSaveable { mutableStateOf(AnimSection.NONE) }
    val frames = AnimationAssist.frameIndices(layers.size, settings)
    val current = playing ?: AnimationAssist.frameOf(layers, activeLayer, settings)
    val framePrefix = stringResource(R.string.v59_anim_frame)
    // v64 K1 çubuk tutamaktan sürüklenerek taşınır
    var drag by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    NeuSurface(
        modifier = modifier.offset { androidx.compose.ui.unit.IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) }
            .widthIn(max = 560.dp).padding(horizontal = 8.dp).testTag("v59_anim_bar"),
        shape = RoundedCornerShape(18.dp), elevation = 4.dp,
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    Icons.Filled.DragIndicator, stringResource(R.string.v64_panel_move), tint = colors.contentMuted,
                    modifier = Modifier.size(28.dp).pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); drag += d } }.testTag("v59_anim_move"),
                )
                NeuIconButton(
                    if (playing != null) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (playing != null) R.string.v59_anim_pause else R.string.v59_anim_play),
                    controller::togglePlay, size = 36.dp, enabled = frames.size >= 2, modifier = Modifier.testTag("v59_anim_play"),
                )
                NeuIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.v59_anim_prev), { controller.step(-1) }, size = 32.dp, enabled = playing == null, modifier = Modifier.testTag("v59_anim_prev"))
                Text(
                    stringResource(R.string.v59_anim_counter, (current + 1).coerceAtMost(frames.size.coerceAtLeast(1)), frames.size),
                    style = MaterialTheme.typography.labelLarge, color = colors.content, modifier = Modifier.testTag("v59_anim_counter"),
                )
                NeuIconButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.v59_anim_next), { controller.step(1) }, size = 32.dp, enabled = playing == null, modifier = Modifier.testTag("v59_anim_next"))
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                NeuIconButton(Icons.Filled.Tune, stringResource(R.string.v59_anim_settings), { section = if (section == AnimSection.SETTINGS) AnimSection.NONE else AnimSection.SETTINGS }, size = 32.dp, selected = section == AnimSection.SETTINGS, modifier = Modifier.testTag("v59_anim_settings"))
                NeuIconButton(Icons.Filled.SaveAlt, stringResource(R.string.v59_anim_export), { section = if (section == AnimSection.EXPORT) AnimSection.NONE else AnimSection.EXPORT }, size = 32.dp, selected = section == AnimSection.EXPORT, modifier = Modifier.testTag("v59_anim_export"))
                NeuIconButton(Icons.Filled.Close, stringResource(R.string.close), { controller.setEnabled(false) }, size = 32.dp, modifier = Modifier.testTag("v59_anim_close"))
            }
            // Kare ekle/çoğalt ve kare listesi (dokunulan kare etkin katman olur)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                NeuIconButton(Icons.Filled.Add, stringResource(R.string.v59_anim_add), { controller.stop(); controller.addFrame(framePrefix) }, size = 32.dp, modifier = Modifier.testTag("v59_anim_add"))
                NeuIconButton(Icons.Filled.ContentCopy, stringResource(R.string.v59_anim_duplicate), { controller.stop(); controller.duplicateFrame() }, size = 32.dp, modifier = Modifier.testTag("v59_anim_duplicate"))
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    frames.forEachIndexed { i, _ ->
                        NeuChip("${i + 1}", i == current, { controller.stop(); controller.select(i) }, modifier = Modifier.testTag("v59_anim_frame_$i"))
                    }
                }
            }
            when (section) {
                AnimSection.SETTINGS -> AnimationSettingsSection(settings, controller::update)
                AnimSection.EXPORT -> AnimationExportSection(controller, defaultName, frames.isNotEmpty())
                AnimSection.NONE -> Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimationSettingsSection(s: AnimationAssist.Settings, update: (AnimationAssist.Settings) -> Unit) {
    val muted = NeuTheme.colors.contentMuted
    Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()).testTag("v59_anim_settings_panel"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.v59_anim_fps, s.fps), style = MaterialTheme.typography.labelMedium, color = muted)
        Slider(
            s.fps.toFloat(), { update(s.copy(fps = it.toInt())) },
            valueRange = AnimationAssist.MIN_FPS.toFloat()..AnimationAssist.MAX_FPS.toFloat(),
            steps = AnimationAssist.MAX_FPS - AnimationAssist.MIN_FPS - 1, modifier = Modifier.testTag("v59_anim_fps"),
        )
        Text(stringResource(R.string.v59_anim_onion, s.onionFrames), style = MaterialTheme.typography.labelMedium, color = muted)
        Slider(
            s.onionFrames.toFloat(), { update(s.copy(onionFrames = it.toInt())) },
            valueRange = 0f..AnimationAssist.MAX_ONION.toFloat(), steps = AnimationAssist.MAX_ONION - 1, modifier = Modifier.testTag("v59_anim_onion"),
        )
        Text(stringResource(R.string.v59_anim_onion_opacity, (s.onionOpacity * 100).toInt()), style = MaterialTheme.typography.labelMedium, color = muted)
        Slider(s.onionOpacity, { update(s.copy(onionOpacity = it)) }, valueRange = 0.05f..1f, modifier = Modifier.testTag("v59_anim_onion_opacity"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NeuChip(stringResource(R.string.v59_anim_loop), s.loop == AnimationAssist.Loop.LOOP, { update(s.copy(loop = AnimationAssist.Loop.LOOP)) }, modifier = Modifier.testTag("v59_anim_loop_LOOP"))
            NeuChip(stringResource(R.string.v59_anim_pingpong), s.loop == AnimationAssist.Loop.PING_PONG, { update(s.copy(loop = AnimationAssist.Loop.PING_PONG)) }, modifier = Modifier.testTag("v59_anim_loop_PING_PONG"))
            NeuChip(stringResource(R.string.v59_anim_oneshot), s.loop == AnimationAssist.Loop.ONE_SHOT, { update(s.copy(loop = AnimationAssist.Loop.ONE_SHOT)) }, modifier = Modifier.testTag("v59_anim_loop_ONE_SHOT"))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v59_anim_background), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(s.background, { update(s.copy(background = it)) }, Modifier.testTag("v59_anim_bg"))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v59_anim_foreground), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(s.foreground, { update(s.copy(foreground = it)) }, Modifier.testTag("v59_anim_fg"))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimationExportSection(controller: AnimationController, defaultName: String, hasFrames: Boolean) {
    val muted = NeuTheme.colors.contentMuted
    val state by controller.export.collectAsState()
    var gif by rememberSaveable { mutableStateOf(true) }
    var side by rememberSaveable { mutableStateOf(1080) }
    var name by rememberSaveable { mutableStateOf(defaultName) }
    // v66 kayıt yeri
    var target by com.karapp.drawguidance.ui.components.rememberSaveTarget()
    val format = if (gif) TimeLapse.Format.GIF else TimeLapse.Format.MP4
    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).testTag("v59_anim_export_panel"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NeuChip(stringResource(R.string.v59_tl_gif), gif, { gif = true }, modifier = Modifier.testTag("v59_anim_gif"))
            NeuChip(stringResource(R.string.v59_tl_mp4), !gif, { gif = false }, modifier = Modifier.testTag("v59_anim_mp4"))
            if (!gif) TimeLapse.SIDES.forEach { s -> NeuChip("${s}p", s == side, { side = s }, modifier = Modifier.testTag("v59_anim_side_$s")) }
        }
        com.karapp.drawguidance.ui.components.NeuTextField(name, { name = it }, stringResource(R.string.v56_save_file_name), Modifier.testTag("v59_anim_name"))
        com.karapp.drawguidance.ui.components.SaveLocationSection(
            defaultLabel = controller.locationLabel(format.mime), target = target, onTarget = { target = it },
            saveAsName = "${com.karapp.drawguidance.data.images.ImageExporter.safeName(name)}.${format.extension}", saveAsMime = format.mime,
            onSaveAs = { if (hasFrames) controller.export(format, side, name, it) }, labelTag = "v59_anim_location",
        )
        val exporting = state as? V40ExportController.TimeLapseState.Exporting
        if (exporting != null) {
            androidx.compose.material3.LinearProgressIndicator(
                progress = { exporting.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().testTag("v59_anim_progress"),
            )
            Text(stringResource(R.string.v59_tl_progress, (exporting.progress * 100).toInt().coerceIn(0, 100)), style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (exporting != null) NeuButton(stringResource(R.string.v59_tl_stop), controller::cancelExport, Modifier.testTag("v59_anim_stop"))
            else NeuButton(
                stringResource(R.string.v59_tl_save),
                { controller.export(format, side, name, target) },
                Modifier.testTag("v59_anim_save"), primary = true, enabled = hasFrames,
            )
        }
    }
}
