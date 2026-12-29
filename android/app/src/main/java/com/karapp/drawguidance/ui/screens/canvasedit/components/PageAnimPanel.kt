package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.content.library.science.ParamModel
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.SaveTarget
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuTextField
import com.karapp.drawguidance.ui.components.SaveLocationSection
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.formatBytes
import com.karapp.drawguidance.ui.screens.canvasedit.state.PageAnimController
import com.karapp.drawguidance.ui.screens.canvasedit.state.PageAnimController.Choice
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(title: String?, content: @Composable () -> Unit) {
    if (title != null) Text(title, style = MaterialTheme.typography.labelMedium, color = NeuTheme.colors.contentMuted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

private fun times(s: Double) = "${ParamModel.num(s, 1)}×"

/**
 * v64 K13 (fen planı F7) sayfayı canlandırmalarıyla GIF/MP4 kaydetme: "Canlandırmalar eklensin mi?" sorusu, şekil başına ayar,
 * süre, kare hızı, boyut, kalite, hedef dosya boyutu, tahmini boyut.
 */
@Composable
fun PageAnimPanel(viewModel: CanvasEditViewModel, canvas: CanvasUi, header: @Composable () -> Unit, close: () -> Unit) {
    val ctl = viewModel.pageAnim
    LaunchedEffect(Unit) { ctl.refresh() }
    val ui by ctl.ui.collectAsState()
    val state by ctl.state.collectAsState()
    val o = ui.options
    val gif = o.format == TimeLapse.Format.GIF
    val muted = NeuTheme.colors.contentMuted
    var name by rememberSaveable { mutableStateOf(viewModel.v40.defaultDocName()) }
    // v66 kayıt yeri: varsayılan, seçilen klasör ya da "Farklı kaydet" (tek dosya)
    var target by com.karapp.drawguidance.ui.components.rememberSaveTarget()
    val single = !ui.allPages || o.joined || canvas.pageCount < 2
    Column(Modifier.testTag("page_anim").saveBody(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        header()
        Text(stringResource(R.string.v64_pa_hint), style = MaterialTheme.typography.bodySmall, color = muted)
        // soru: son seçim hatırlanır; "bir daha sorma" satırı gizler, düğmesiyle geri gelir
        if (ui.ask || ui.choice == Choice.NONE) Chips(stringResource(R.string.v64_pa_question)) {
            NeuChip(stringResource(R.string.v64_pa_yes), ui.choice == Choice.ALL, { ctl.choose(Choice.ALL) }, Modifier.testTag("pa_yes"))
            NeuChip(stringResource(R.string.v64_pa_no), ui.choice == Choice.NONE, { ctl.choose(Choice.NONE) }, Modifier.testTag("pa_no"))
            NeuChip(stringResource(R.string.v64_pa_pick), ui.choice == Choice.PICK, { ctl.choose(Choice.PICK) }, Modifier.testTag("pa_pick"))
            if (ui.ask) NeuChip(stringResource(R.string.v64_pa_dont_ask), false, { ctl.ask(false) }, Modifier.testTag("pa_dont_ask"))
        } else Chips(null) { NeuChip(stringResource(R.string.v64_pa_show_ask), false, { ctl.ask(true) }, Modifier.testTag("pa_show_ask")) }
        if (ui.choice == Choice.PICK) for (i in ui.listed) ItemRow(i) { change -> ctl.item(i.id, change) }
        if (!ui.moves) {
            Text(stringResource(R.string.v64_pa_none), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger, modifier = Modifier.testTag("pa_none"))
            Chips(null) {
                val tabs = viewModel.saveTabs()
                NeuButton(stringResource(R.string.v64_pa_as_image), { viewModel.selectSaveTab(CanvasEditViewModel.SaveTab.IMAGE) }, Modifier.testTag("pa_as_image"))
                if (CanvasEditViewModel.SaveTab.PDF in tabs) NeuButton(stringResource(R.string.v64_pa_as_pdf), { viewModel.selectSaveTab(CanvasEditViewModel.SaveTab.PDF) }, Modifier.testTag("pa_as_pdf"))
            }
        } else {
            Chips(stringResource(R.string.v59_tl_format)) {
                NeuChip(stringResource(R.string.v59_tl_gif), gif, { ctl.format(TimeLapse.Format.GIF) }, Modifier.testTag("pa_gif"))
                NeuChip(stringResource(R.string.v59_tl_mp4), !gif, { ctl.format(TimeLapse.Format.MP4) }, Modifier.testTag("pa_mp4"))
            }
            Chips(stringResource(R.string.v59_tl_duration)) {
                for (s in PageAnim.SECONDS) NeuChip(if (s == 0) stringResource(R.string.v64_pa_auto) else stringResource(R.string.v59_tl_seconds, s), s == o.seconds, { ctl.options { it.copy(seconds = s) } }, Modifier.testTag("pa_seconds_$s"))
            }
            Chips(stringResource(R.string.v59_tl_size)) { for (s in if (gif) PageAnim.GIF_SIDES else PageAnim.MP4_SIDES) NeuChip("$s px", s == o.side, { ctl.options { it.copy(side = s) } }, Modifier.testTag("pa_side_$s")) }
            Chips(stringResource(R.string.v64_pa_fps)) { for (f in PageAnim.FPS) NeuChip(stringResource(R.string.v64_pa_fps_n, f), f == o.fps, { ctl.options { it.copy(fps = f) } }, Modifier.testTag("pa_fps_$f")) }
            Chips(stringResource(R.string.v64_pa_quality)) {
                for (q in PageAnim.Quality.entries) NeuChip(
                    stringResource(when (q) { PageAnim.Quality.SMALL -> R.string.v64_pa_q_small; PageAnim.Quality.BALANCED -> R.string.v64_pa_q_balanced; PageAnim.Quality.HIGH -> R.string.v64_pa_q_high }),
                    q == o.quality, { ctl.options { it.copy(quality = q) } }, Modifier.testTag("pa_quality_${q.name.lowercase()}"),
                )
            }
            Chips(stringResource(R.string.v64_pa_target)) {
                for (t in PageAnim.TARGETS) NeuChip(if (t == 0) stringResource(R.string.v64_pa_target_none) else stringResource(R.string.v64_pa_target_mb, t), t == o.targetMb, { ctl.options { it.copy(targetMb = t) } }, Modifier.testTag("pa_target_$t"))
            }
            if (gif || canvas.pageCount > 1 || ui.hasSelection) Chips(null) {
                if (gif) {
                    NeuChip(stringResource(R.string.v64_pa_loop), o.loop, { ctl.options { it.copy(loop = !it.loop) } }, Modifier.testTag("pa_loop"))
                    NeuChip(stringResource(R.string.v64_pa_clear), o.transparent, { ctl.options { it.copy(transparent = !it.transparent) } }, Modifier.testTag("pa_clear"))
                }
                if (ui.hasSelection) NeuChip(stringResource(R.string.v64_pa_selection), ui.selectionOnly, { ctl.selectionOnly(!ui.selectionOnly) }, Modifier.testTag("pa_selection"))
                if (canvas.pageCount > 1) {
                    NeuChip(stringResource(R.string.v64_pa_all_pages), ui.allPages, { ctl.allPages(!ui.allPages) }, Modifier.testTag("pa_all_pages"))
                    if (ui.allPages) NeuChip(stringResource(R.string.v64_pa_joined), o.joined, { ctl.options { it.copy(joined = !it.joined) } }, Modifier.testTag("pa_joined"))
                }
            }
            val e = ui.estimate
            Text(
                if (e == null) stringResource(R.string.v64_pa_estimating) else stringResource(R.string.v64_pa_estimate, formatBytes(e.bytes), e.width, e.height, ParamModel.num(e.seconds, 1)),
                style = MaterialTheme.typography.labelMedium, color = muted, modifier = Modifier.testTag(if (e == null) "pa_estimating" else "pa_estimate"),
            )
            if (e != null && (e.side != o.side || e.fps != o.fps)) Text(stringResource(R.string.v64_pa_reduced, maxOf(e.width, e.height), e.fps), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.testTag("pa_reduced"))
        }
        NeuTextField(name, { name = it }, stringResource(R.string.v56_save_file_name), Modifier.testTag("pa_name"))
        if (ui.moves) SaveLocationSection(
            defaultLabel = ctl.locationLabel(o.format.mime), target = target, onTarget = { target = it },
            saveAsName = if (single) "${ImageExporter.safeName(name)}.${o.format.extension}" else null, saveAsMime = o.format.mime,
            onSaveAs = { ctl.export(name, it) }, labelTag = "pa_location",
        )
        val exporting = state as? PageAnimController.State.Exporting
        if (state is PageAnimController.State.Failed) Text(stringResource(R.string.v64_pa_failed), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger, modifier = Modifier.testTag("pa_failed"))
        if (exporting != null) {
            LinearProgressIndicator(progress = { exporting.progress.coerceIn(0f, 1f) }, modifier = Modifier.testTag("pa_progress").fillMaxWidth())
            Text(stringResource(R.string.v59_tl_progress, (exporting.progress * 100).toInt().coerceIn(0, 100)), style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (exporting != null) NeuButton(stringResource(R.string.v59_tl_stop), ctl::cancelExport, Modifier.testTag("pa_stop"))
            else {
                NeuButton(stringResource(R.string.cancel_button), close)
                NeuButton(stringResource(R.string.v64_pa_save), { ctl.export(name, target) }, Modifier.testTag("pa_save"), primary = true, enabled = ui.moves)
            }
        }
    }
}

/** Bir şeklin ayarı: dahil et, hız, başlama, neyin oynayacağı, döngü, iz. */
@Composable
private fun ItemRow(i: PageAnim.Item, set: ((PageAnim.Item) -> PageAnim.Item) -> Unit) {
    Column(Modifier.testTag("pa_item_${i.model.id}"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuChip(i.model.title, i.include, { set { it.copy(include = !it.include) } }, Modifier.testTag("pa_include_${i.model.id}"))
        if (!i.include) return@Column
        val v = i.model.values(i.raw)
        Chips(stringResource(R.string.v64_anim_speed)) { for (s in PageAnim.SPEEDS) NeuChip(times(s), i.speed == s, { set { it.copy(speed = s) } }, Modifier.testTag("pa_speed_$s")) }
        Chips(stringResource(R.string.v64_pa_delay)) {
            for (d in PageAnim.DELAYS) NeuChip(if (d == 0.0) stringResource(R.string.v64_pa_now) else stringResource(R.string.v64_pa_delay_s, d.toInt()), i.delay == d, { set { it.copy(delay = d) } }, Modifier.testTag("pa_delay_${d.toInt()}"))
        }
        val motion = i.model.motionPeriod(v) != null; val sweeps = i.model.sweepable(v)
        Chips(null) {
            if (motion && sweeps.isNotEmpty()) NeuChip(stringResource(R.string.v64_anim_motion), i.sweep == null, { set { it.copy(sweep = null) } }, Modifier.testTag("pa_motion"))
            if (motion || sweeps.size > 1) for (d in sweeps) NeuChip(stringResource(R.string.v64_anim_sweep, d.symbol), i.sweep == d.key, { set { it.copy(sweep = d.key) } }, Modifier.testTag("pa_sweep_${d.key}"))
            NeuChip(stringResource(R.string.v64_anim_loop), i.loop, { set { it.copy(loop = !it.loop) } }, Modifier.testTag("pa_item_loop"))
            if (motion && i.sweep == null) NeuChip(stringResource(R.string.v64_anim_trace), i.trace, { set { it.copy(trace = !it.trace) } }, Modifier.testTag("pa_trace"))
        }
    }
}

/** Kayıt bitti (Paylaş), hedefe sığmadı, durduruldu ya da yazılamadı bildirimleri. */
@Composable
fun PageAnimMessages(viewModel: CanvasEditViewModel, snackbar: SnackbarHostState, scope: CoroutineScope) {
    val state by viewModel.pageAnim.state.collectAsState()
    val at = stringResource(R.string.v56_doc_saved); val many = stringResource(R.string.v64_pa_saved_n); val big = stringResource(R.string.v64_pa_too_big)
    val failed = stringResource(R.string.v64_pa_failed); val cancelled = stringResource(R.string.v64_pa_cancelled); val share = stringResource(R.string.v59_tl_share)
    val context = LocalContext.current
    LaunchedEffect(state) {
        val s = state
        val message = when (s) {
            is PageAnimController.State.Done -> {
                val r = s.result; val size = formatBytes(r.bytes)
                if (!r.fits) big.format(viewModel.pageAnim.ui.value.options.targetMb, size)
                else if (r.files.size > 1) many.format(r.files.size, size)
                else at.format(s.saved.first().saved.location, size)
            }
            // pencere açıksa hata pencerede yazar (altındaki bildirim görünmez)
            PageAnimController.State.Failed -> if (viewModel.saveTab.value == CanvasEditViewModel.SaveTab.PAGE_ANIM) return@LaunchedEffect else failed
            PageAnimController.State.Cancelled -> cancelled
            else -> return@LaunchedEffect
        }
        viewModel.pageAnim.dismiss()
        // v66 kaydedildi: pencere kapanır, nereye kaydedildiği yazar
        if (s is PageAnimController.State.Done && viewModel.saveTab.value == CanvasEditViewModel.SaveTab.PAGE_ANIM) viewModel.closeUnifiedSave()
        snackbar.currentSnackbarData?.dismiss()
        val done = s as? PageAnimController.State.Done
        val uri = done?.saved?.firstOrNull()?.saved?.uri
        scope.launch {
            val r = snackbar.showSnackbar(message, actionLabel = if (uri != null) share else null, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed && uri != null) runCatching {
                val send = com.karapp.drawguidance.data.images.ImageSharer.sendIntent(context, uri, null, done.mime)
                context.startActivity(android.content.Intent.createChooser(send, share).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
