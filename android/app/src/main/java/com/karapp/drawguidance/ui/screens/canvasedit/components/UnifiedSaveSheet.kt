package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Polyline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel.SaveTab
import com.karapp.drawguidance.ui.theme.NeuTheme

/**
 * v42 birleşik Kaydet penceresi (başlıktaki tek Kaydet düğmesi): üstte biçim sekmeleri — resim (PNG/JPEG/WebP ya da
 * CMYK JPEG/TIFF), PDF (RGB ya da baskıya hazır CMYK) ve çizgi romanda CBZ — altında seçilen biçimin ayarları.
 * Çizgi roman ve not alma varsayılan olarak CMYK PDF'tir; öteki birleşimler seçilebilir. ⋮ menüsündeki ayrı PDF ve
 * CBZ kaydetme kaldırıldı.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedSaveSheet(viewModel: CanvasEditViewModel, canvas: CanvasUi) {
    val tab by viewModel.saveTab.collectAsState()
    val current = tab ?: return
    val tabs = viewModel.saveTabs()
    val image by viewModel.saveOptions.collectAsState()
    val pdf by viewModel.pdfOptions.collectAsState()
    val cbz by viewModel.v40.cbzOptions.collectAsState()
    val close = viewModel::closeUnifiedSave
    val colors = NeuTheme.colors
    val header: @Composable () -> Unit = {
        Column(Modifier.testTag("unified_save_header"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.v42_save_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.v42_save_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
            if (tabs.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { t ->
                    NeuChip(
                        stringResource(
                            when (t) {
                                SaveTab.IMAGE -> R.string.v42_save_tab_image
                                SaveTab.PDF -> R.string.v42_save_tab_pdf
                                SaveTab.CBZ -> R.string.v42_save_tab_cbz
                                SaveTab.SVG -> R.string.v56_save_tab_svg
                                SaveTab.PSD -> R.string.v56_save_tab_psd
                                SaveTab.DXF -> R.string.v56_save_tab_dxf
                                SaveTab.PAGE_ANIM -> R.string.v64_pa_tab
                                SaveTab.TIMELAPSE -> R.string.v59_tl_tab
                            },
                        ),
                        t == current, { viewModel.selectSaveTab(t) },
                        icon = when (t) {
                            SaveTab.IMAGE -> Icons.Filled.Image
                            SaveTab.PDF -> Icons.Filled.PictureAsPdf
                            SaveTab.CBZ -> Icons.Filled.Archive
                            SaveTab.SVG, SaveTab.DXF -> Icons.Filled.Polyline
                            SaveTab.PSD -> Icons.Filled.Layers
                            SaveTab.PAGE_ANIM -> Icons.Filled.Animation
                            SaveTab.TIMELAPSE -> Icons.Filled.Movie
                        },
                        modifier = Modifier.testTag("save_tab_${t.name.lowercase()}"),
                    )
                }
            }
        }
    }
    NeuSheet(close) {
        when (current) {
            SaveTab.IMAGE -> image?.let { options ->
                com.karapp.drawguidance.ui.components.ImageSaveOptionsDialog(
                    initial = options,
                    pageCount = canvas.pageCount,
                    hasGuides = !canvas.guide.isEmpty,
                    locationLabel = viewModel.imageSaveLocation,
                    outputSize = viewModel::imageOutputSize,
                    onSave = { o -> viewModel.saveAsImage(o); close() },
                    onDismiss = close,
                    preview = viewModel::cmykPreview,
                    documentLocationLabel = viewModel.pdfLocation,
                    inline = true,
                    header = header,
                )
            }
            SaveTab.PDF -> pdf?.let { options ->
                com.karapp.drawguidance.ui.components.PdfOptionsSheet(
                    initial = options,
                    canvasWidth = canvas.width,
                    canvasHeight = canvas.height,
                    pageCount = canvas.pageCount,
                    currentPage = canvas.currentPage,
                    hasGuides = !canvas.guide.isEmpty,
                    locationLabel = viewModel.pdfLocation,
                    onSave = { o -> viewModel.exportPdf(o); close() },
                    onDismiss = close,
                    inline = true,
                    header = header,
                )
            }
            SaveTab.CBZ -> cbz?.let { options ->
                CbzOptionsSheet(
                    options, canvas.pageCount, canvas.currentPage, viewModel.v40.documentLocation,
                    onSave = { o -> viewModel.v40.exportCbz(o); close() },
                    onDismiss = close,
                    inline = true,
                    header = header,
                )
            }
            SaveTab.SVG, SaveTab.PSD, SaveTab.DXF -> V56DocSavePanel(viewModel, current, header, close)
            SaveTab.PAGE_ANIM -> PageAnimPanel(viewModel, canvas, header, close)
            SaveTab.TIMELAPSE -> TimeLapsePanel(viewModel, canvas, header, close)
        }
    }
}

/** v56 aşama 9 SVG / PSD / DXF ayarları: dosya adı, biçimin açıklaması ve Kaydet. */
@Composable
private fun V56DocSavePanel(viewModel: CanvasEditViewModel, tab: SaveTab, header: @Composable () -> Unit, close: () -> Unit) {
    val format = when (tab) {
        SaveTab.SVG -> com.karapp.drawguidance.data.export.DocFormat.SVG
        SaveTab.PSD -> com.karapp.drawguidance.data.export.DocFormat.PSD
        else -> com.karapp.drawguidance.data.export.DocFormat.DXF
    }
    var name by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(viewModel.v40.defaultDocName()) }
    var target by com.karapp.drawguidance.ui.components.rememberSaveTarget()
    Column(Modifier.testTag("v56_doc_save").saveBody(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        header()
        Text(
            stringResource(when (format) {
                com.karapp.drawguidance.data.export.DocFormat.SVG -> R.string.v56_save_svg_hint
                com.karapp.drawguidance.data.export.DocFormat.PSD -> R.string.v56_save_psd_hint
                com.karapp.drawguidance.data.export.DocFormat.DXF -> R.string.v56_save_dxf_hint
            }),
            style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted,
        )
        com.karapp.drawguidance.ui.components.NeuTextField(name, { name = it }, stringResource(R.string.v56_save_file_name), Modifier.testTag("v56_doc_name"))
        // v66 kayıt yeri seçilebilir
        com.karapp.drawguidance.ui.components.SaveLocationSection(
            defaultLabel = viewModel.v40.documentLocation, target = target, onTarget = { target = it },
            saveAsName = "${com.karapp.drawguidance.data.images.ImageExporter.safeName(name)}.${format.extension}", saveAsMime = format.mime,
            onSaveAs = { viewModel.v40.exportDoc(format, name, it); close() },
        )
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.cancel_button), close)
            com.karapp.drawguidance.ui.components.NeuButton(
                stringResource(R.string.v56_save_as, format.extension.uppercase()),
                { viewModel.v40.exportDoc(format, name, target); close() }, Modifier.testTag("v56_doc_save_button"), primary = true,
            )
        }
    }
}

/** v56 aşama 9 resim kaydetme penceresinin başlığı: başlık + SVG / PSD / DXF'e geçiş (özellik kapalıysa null). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun v56ImageSaveHeader(viewModel: CanvasEditViewModel): (@Composable () -> Unit)? {
    val docs = viewModel.saveTabs().filter { it == SaveTab.SVG || it == SaveTab.PSD || it == SaveTab.DXF || it == SaveTab.PAGE_ANIM || it == SaveTab.TIMELAPSE }
    if (docs.isEmpty()) return null
    return {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.save_options_title), style = MaterialTheme.typography.headlineSmall)
            FlowRow(Modifier.testTag("v56_doc_formats"), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.v56_save_other_formats), style = MaterialTheme.typography.labelMedium, color = NeuTheme.colors.contentMuted)
                docs.forEach { t ->
                    NeuChip(
                        stringResource(when (t) { SaveTab.SVG -> R.string.v56_save_tab_svg; SaveTab.PSD -> R.string.v56_save_tab_psd; SaveTab.PAGE_ANIM -> R.string.v64_pa_tab; SaveTab.TIMELAPSE -> R.string.v59_tl_tab; else -> R.string.v56_save_tab_dxf }),
                        false, { viewModel.openDocTab(t) }, modifier = Modifier.testTag("save_doc_${t.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

/**
 * v59 K14c zaman atlamalı kayıt ayarları: süre (5/10/20/30 sn), biçim (MP4/GIF), boyut (720/1080; GIF en çok 480),
 * dosya adı; kaydederken ilerleme ve Durdur. Kaydetme sürerken pencere kapatılabilir (iş arka planda sürer).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeLapsePanel(viewModel: CanvasEditViewModel, canvas: CanvasUi, header: @Composable () -> Unit, close: () -> Unit) {
    val state by viewModel.v40.timeLapse.collectAsState()
    var seconds by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(10) }
    var gif by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var side by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(1080) }
    var name by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(viewModel.v40.defaultDocName()) }
    val options = com.karapp.drawguidance.data.model.TimeLapse.Options(
        seconds, if (gif) com.karapp.drawguidance.data.model.TimeLapse.Format.GIF else com.karapp.drawguidance.data.model.TimeLapse.Format.MP4, side,
    )
    var target by com.karapp.drawguidance.ui.components.rememberSaveTarget()
    val (w, h) = com.karapp.drawguidance.data.model.TimeLapse.size(canvas.width, canvas.height, options)
    val muted = NeuTheme.colors.contentMuted
    val hasContent = androidx.compose.runtime.remember(canvas.strokes, canvas.layers) { viewModel.v40.hasTimeLapseContent() }
    Column(Modifier.testTag("v59_timelapse").saveBody(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        header()
        Text(stringResource(R.string.v59_tl_hint), style = MaterialTheme.typography.bodySmall, color = muted)
        Text(stringResource(R.string.v59_tl_duration), style = MaterialTheme.typography.labelMedium, color = muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            com.karapp.drawguidance.data.model.TimeLapse.SECONDS.forEach { s ->
                NeuChip(stringResource(R.string.v59_tl_seconds, s), s == seconds, { seconds = s }, modifier = Modifier.testTag("tl_seconds_$s"))
            }
        }
        Text(stringResource(R.string.v59_tl_format), style = MaterialTheme.typography.labelMedium, color = muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuChip(stringResource(R.string.v59_tl_mp4), !gif, { gif = false }, modifier = Modifier.testTag("tl_mp4"))
            NeuChip(stringResource(R.string.v59_tl_gif), gif, { gif = true }, modifier = Modifier.testTag("tl_gif"))
        }
        if (!gif) {
            Text(stringResource(R.string.v59_tl_size), style = MaterialTheme.typography.labelMedium, color = muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.karapp.drawguidance.data.model.TimeLapse.SIDES.forEach { s ->
                    NeuChip("${s}p", s == side, { side = s }, modifier = Modifier.testTag("tl_side_$s"))
                }
            }
        }
        Text(stringResource(R.string.v59_tl_px, w, h), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.testTag("tl_size"))
        com.karapp.drawguidance.ui.components.NeuTextField(name, { name = it }, stringResource(R.string.v56_save_file_name), Modifier.testTag("tl_name"))
        com.karapp.drawguidance.ui.components.SaveLocationSection(
            defaultLabel = viewModel.v40.mediaLocation(options.format.mime), target = target, onTarget = { target = it },
            saveAsName = "${com.karapp.drawguidance.data.images.ImageExporter.safeName(name)}.${options.format.extension}", saveAsMime = options.format.mime,
            onSaveAs = { if (hasContent) viewModel.v40.exportTimeLapse(options, name, it) }, labelTag = "tl_location",
        )
        if (state is com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Failed) Text(stringResource(R.string.v59_tl_failed), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger, modifier = Modifier.testTag("tl_failed"))
        val exporting = state as? com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Exporting
        if (exporting != null) {
            androidx.compose.material3.LinearProgressIndicator(
                progress = { exporting.progress.coerceIn(0f, 1f) },
                modifier = Modifier.testTag("tl_progress").fillMaxWidth(),
            )
            Text(stringResource(R.string.v59_tl_progress, (exporting.progress * 100).toInt().coerceIn(0, 100)), style = MaterialTheme.typography.bodySmall, color = muted)
        }
        if (!hasContent) Text(stringResource(R.string.v59_tl_empty), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger)
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (exporting != null) {
                com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v59_tl_stop), viewModel.v40::cancelTimeLapse, Modifier.testTag("tl_stop"))
            } else {
                com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.cancel_button), close)
                com.karapp.drawguidance.ui.components.NeuButton(
                    stringResource(R.string.v59_tl_save), { viewModel.v40.exportTimeLapse(options, name, target) },
                    Modifier.testTag("tl_save"), primary = true, enabled = hasContent,
                )
            }
        }
    }
}

/** v66 sekme gövdesi: telefonda ekrandan uzun olduğu için kaydırılır (Kaydet düğmesi ekranın dışında kalıyordu). */
@Composable
internal fun Modifier.saveBody(): Modifier = fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 24.dp)
