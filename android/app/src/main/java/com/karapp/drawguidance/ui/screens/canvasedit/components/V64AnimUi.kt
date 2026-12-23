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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.library.science.ParamModel
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.screens.canvasedit.state.ParamShapeController

/** v64 K10 (F1) hız seçenekleri. */
private val SPEEDS = listOf(0.25f, 0.5f, 1f, 2f)

/**
 * v64 K10 (F1) canlandırma çubuğu: hareketi olan şekilde (atış, sarkaç, yay, dalga) zaman; her şekilde
 * bir parametreyi en küçükten en büyüğe tarama. Oynat/duraklat, hız, zaman çubuğu, döngü, iz, "Bu kareyi sabitle".
 */
@Composable
fun ParamAnimBar(ctl: ParamShapeController, selected: Stroke?, model: ParamModel) {
    val anim by ctl.anim.collectAsState()
    // seçim değişince ya da panel kapanınca canlandırma biter, şekil eski haline döner
    DisposableEffect(selected?.id) { onDispose { ctl.stopAnim() } }
    if (selected == null || !ctl.canAnimate(selected)) return
    val a = anim?.takeIf { it.strokeId == selected.id }
    val values = model.values(selected.shape?.params)
    val hasMotion = model.motionPeriod(values) != null
    Column(Modifier.fillMaxWidth().testTag("param_anim"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (a == null) {
                NeuChip(stringResource(R.string.v64_anim_open), false, { ctl.startAnim() }, Modifier.testTag("param_anim_open"), icon = Icons.Filled.Animation)
                return@Row
            }
            NeuChip(
                stringResource(if (a.playing) R.string.v64_anim_pause else R.string.v64_anim_play), a.playing, { ctl.togglePlay() },
                Modifier.testTag("param_anim_play"), icon = if (a.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            )
            NeuChip(stringResource(R.string.v64_anim_stop), false, { ctl.stopAnim() }, Modifier.testTag("param_anim_stop"), icon = Icons.Filled.Stop)
            NeuChip(stringResource(R.string.v64_anim_freeze), false, { ctl.freezeFrame() }, Modifier.testTag("param_anim_freeze"), icon = Icons.Filled.PushPin)
            // hız: tek seçim
            for (s in SPEEDS) NeuChip("${if (s < 1f) s.toString().removePrefix("0") else s.toInt().toString()}×", a.speed == s, { ctl.setSpeed(s) }, Modifier.testTag("param_anim_speed_$s"))
            NeuChip(stringResource(R.string.v64_anim_loop), a.loop, { ctl.toggleLoop() }, Modifier.testTag("param_anim_loop"), icon = Icons.Filled.Repeat)
            if (hasMotion && a.sweep == null) NeuChip(stringResource(R.string.v64_anim_trace), a.trace, { ctl.toggleTrace() }, Modifier.testTag("param_anim_trace"), icon = Icons.Filled.Timeline)
            // ne canlandırılıyor: hareket ya da taranan parametre (tek seçim)
            if (hasMotion) NeuChip(stringResource(R.string.v64_anim_motion), a.sweep == null, { ctl.setSweep(null) }, Modifier.testTag("param_anim_motion"))
            for (d in model.sweepable()) NeuChip(
                stringResource(R.string.v64_anim_sweep, d.symbol), a.sweep == d.key, { ctl.setSweep(d.key) }, Modifier.testTag("param_anim_sweep_${d.key}"),
            )
        }
        if (a != null) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.v64_anim_time), style = MaterialTheme.typography.labelMedium)
            Slider(
                value = ((a.t % a.period) / a.period).toFloat().coerceIn(0f, 1f), onValueChange = { ctl.seek(it) },
                modifier = Modifier.weight(1f).testTag("param_anim_scrub"),
            )
            Text("${ParamModel.num(a.t % a.period, 1)} s", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
        }
    }
}

/** v64 K10 (F2) yer çekimi seçimi (g değeri olan şekillerde): Dünya, Ay, Mars, Jüpiter; tek seçim. */
@Composable
fun ParamPlanetRow(ctl: ParamShapeController, model: ParamModel, g: Double) {
    if (model.def("g") == null) return
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("param_planets"),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${stringResource(R.string.v64_planet)}:", style = MaterialTheme.typography.labelMedium)
        for ((key, value) in ParamModel.PLANETS) {
            val name = when (key) {
                "earth" -> R.string.v64_planet_earth; "moon" -> R.string.v64_planet_moon
                "mars" -> R.string.v64_planet_mars; else -> R.string.v64_planet_jupiter
            }
            NeuChip("${stringResource(name)} ${ParamModel.num(value)}", kotlin.math.abs(g - value) < 1e-6, { ctl.setValue("g", value) }, Modifier.testTag("param_planet_$key"))
        }
    }
}

/** v64 K10 (F2) "Çözüm adımları": formül → değerler yerine konmuş → sonuç. */
@Composable
fun ParamStepsBox(steps: List<String>) {
    if (steps.isEmpty()) return
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        NeuChip(stringResource(R.string.v64_steps), open, { open = !open }, Modifier.testTag("param_steps_toggle"), icon = Icons.Filled.Timeline)
        if (open) Column(Modifier.padding(start = 8.dp, top = 2.dp).testTag("param_steps")) {
            for (line in steps) Text(line, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
