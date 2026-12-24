package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.library.science.ParamModel
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.state.ParamShapeController
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v64 K10 (F1) hız seçenekleri. */
private val SPEEDS = listOf(0.25f, 0.5f, 1f, 2f)

/**
 * v64 Canlandır sekmesinin içeriği (alt panel): yalnız canlandırma denetimleri, şekil düzenleme yok. Üstte oynat, durdur ve
 * zaman çubuğu; altta hız, döngü, iz ve "Bu kareyi sabitle"; birden çok seçenek varsa neyin canlandırılacağı (hareket ya da
 * taranan değer). Satırlar yana kayar, panel uzamaz.
 */
@Composable
fun ParamAnimPanel(viewModel: CanvasEditViewModel, strokeId: String) {
    val ctl = viewModel.paramShapes
    val live by ctl.anim.collectAsState()
    val canvas by viewModel.canvas.collectAsState()
    val stroke = canvas?.strokes?.firstOrNull { it.id == strokeId } ?: return
    val model = ctl.model(stroke) ?: return
    val a = live?.takeIf { it.strokeId == strokeId } ?: ctl.shown(stroke) ?: return
    val values = model.values(stroke.shape?.params)
    val hasMotion = model.motionPeriod(values) != null
    val sweeps = model.sweepable(values)
    Column(Modifier.fillMaxWidth().testTag("param_anim"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuIconButton(
                if (a.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (a.playing) R.string.v64_anim_pause else R.string.v64_anim_play),
                { ctl.togglePlay() }, Modifier.testTag("param_anim_play"), size = 44.dp, tint = NeuTheme.colors.accent,
            )
            NeuIconButton(Icons.Filled.Stop, stringResource(R.string.v64_anim_stop), { ctl.resetAnim() }, Modifier.testTag("param_anim_stop"), size = 44.dp)
            val timeText = stringResource(R.string.v64_anim_time)
            Slider(
                value = ((a.t % a.period) / a.period).toFloat().coerceIn(0f, 1f), onValueChange = { ctl.seek(it) },
                modifier = Modifier.weight(1f).semantics { contentDescription = timeText }.testTag("param_anim_scrub"),
            )
            Text("${ParamModel.num(a.t % a.period, 1)} s", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(44.dp))
        }
        AnimRow(stringResource(R.string.v64_anim_speed), Modifier.testTag("param_anim_settings")) {
            for (s in SPEEDS) NeuChip("${if (s < 1f) s.toString().removePrefix("0") else s.toInt().toString()}×", a.speed == s, { ctl.setSpeed(s) }, Modifier.testTag("param_anim_speed_$s"))
            NeuChip(stringResource(R.string.v64_anim_loop), a.loop, { ctl.toggleLoop() }, Modifier.testTag("param_anim_loop"), icon = Icons.Filled.Repeat)
            if (hasMotion && a.sweep == null) NeuChip(stringResource(R.string.v64_anim_trace), a.trace, { ctl.toggleTrace() }, Modifier.testTag("param_anim_trace"), icon = Icons.Filled.Timeline)
            NeuChip(stringResource(R.string.v64_anim_freeze), false, { ctl.freezeFrame() }, Modifier.testTag("param_anim_freeze"), icon = Icons.Filled.PushPin)
        }
        // ne canlandırılıyor: hareket ya da taranan değer (tek seçim)
        if (sweeps.size + (if (hasMotion) 1 else 0) > 1) AnimRow(null) {
            if (hasMotion) NeuChip(stringResource(R.string.v64_anim_motion), a.sweep == null, { ctl.setSweep(null) }, Modifier.testTag("param_anim_motion"))
            for (d in sweeps) NeuChip(
                stringResource(R.string.v64_anim_sweep, d.symbol), a.sweep == d.key, { ctl.setSweep(d.key) }, Modifier.testTag("param_anim_sweep_${d.key}"),
            )
        }
    }
}

@Composable
private fun AnimRow(label: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        label?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = NeuTheme.colors.contentMuted) }
        content()
    }
}

/**
 * v64 K10 ek düğmeler, değer satırının sonunda (panel yüksekliği artmasın): "Canlandır", "Çözüm adımları" ve
 * g değeri olan şekillerde gezegen seçimi (tek seçim).
 */
@Composable
fun ParamExtraChips(ctl: ParamShapeController, selected: Stroke?, model: ParamModel, g: Double, hasSteps: Boolean, stepsOpen: Boolean, onAnimate: (() -> Unit)?, onSteps: () -> Unit) {
    // Canlandır: şekil düzenlemeden çıkılır, alt panelde kendi sekmesi açılır
    if (onAnimate != null) {
        NeuChip(stringResource(R.string.v64_anim_open), false, onAnimate, Modifier.testTag("param_anim_open"), icon = Icons.Filled.Animation)
    }
    if (hasSteps) NeuChip(stringResource(R.string.v64_steps), stepsOpen, onSteps, Modifier.testTag("param_steps_toggle"), icon = Icons.Filled.Timeline)
    if (model.def("g") != null) for ((key, value) in ParamModel.PLANETS) {
        val name = when (key) {
            "earth" -> R.string.v64_planet_earth; "moon" -> R.string.v64_planet_moon
            "mars" -> R.string.v64_planet_mars; else -> R.string.v64_planet_jupiter
        }
        NeuChip("${stringResource(name)} (g = ${ParamModel.num(value)})", kotlin.math.abs(g - value) < 1e-6, { ctl.setValue("g", value) }, Modifier.testTag("param_planet_$key"))
    }
}

/** v64 K10 (F2) çözüm adımlarının metni: formül → değerler yerine konmuş → sonuç. */
@Composable
fun ParamStepsBox(steps: List<String>) {
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp).testTag("param_steps"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (line in steps) Text(line, style = MaterialTheme.typography.bodyMedium)
    }
}
