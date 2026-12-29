package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.drawing.DiagramThemes
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.state.PdfExportState
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** v40 ⋮ menüsünün ek seçenekleri: sayfa ayarları (sayfalı tuvaller). v42 CBZ birleşik Kaydet penceresinde. */
@Composable
fun V40MoreMenuItems(kind: CanvasKind, viewModel: CanvasEditViewModel, close: () -> Unit) {
    val colors = NeuTheme.colors
    if (kind.paged) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.v40_page_settings)) },
            leadingIcon = { Icon(Icons.Filled.FormatListNumbered, null, tint = colors.accent) },
            onClick = { close(); viewModel.v40.openPageSettings() },
            modifier = Modifier.testTag("page_settings_menu_item"),
        )
    }
    // v42 CBZ olarak kaydet ⋮ menüsünde değil, birleşik Kaydet penceresinde (CBZ sekmesi)
    // v51 not almada kılavuz çizgisi aracı yok: eski notlarda kalan kılavuz çizgileri buradan kaldırılır
    if (kind.isNotes) {
        val guide = viewModel.canvas.collectAsState().value?.guide
        if (guide != null && guide.kind != com.karapp.drawguidance.data.model.GuideKind.NONE) DropdownMenuItem(
            text = { Text(stringResource(R.string.v51_notes_remove_old_guides)) },
            leadingIcon = { Icon(Icons.Filled.FormatListNumbered, null, tint = colors.accent) },
            onClick = { close(); viewModel.removeGuide() },
            modifier = Modifier.testTag("notes_remove_guides_menu_item"),
        )
    }
}

/**
 * v40 çizim ekranının pencereleri (sayfa ayarları, CBZ) ve bildirimleri (CBZ ve CMYK belge kaydedildi). CanvasEditScreen
 * JVM yöntem sınırına yakın olduğundan ayrı işlevde.
 */
@Composable
fun V40EditorSheets(viewModel: CanvasEditViewModel, snackbar: SnackbarHostState, scope: CoroutineScope) {
    val canvas by viewModel.canvas.collectAsState()
    val current = canvas ?: return
    val pageSettingsOpen by viewModel.v40.pageSettingsOpen.collectAsState()
    if (pageSettingsOpen) {
        // v45 kapaklı çizgi romanda toplam sayfa kapaksız sayılır ("1 / n")
        PageSettingsSheet(
            current.pageSettings, com.karapp.drawguidance.data.model.PageNumbering.count(current.pageCount, current.hasCover),
            viewModel.v40::setPageSettings, viewModel.v40::closePageSettings, lessons = current.kind.isNotes,
        )
    }
    // v45 not alma panelleri penceresi
    V45EditorSheets(viewModel)
    val cbzOptions by viewModel.v40.cbzOptions.collectAsState()
    val unifiedTab by viewModel.saveTab.collectAsState()
    if (unifiedTab == null) cbzOptions?.let { options ->
        CbzOptionsSheet(options, current.pageCount, current.currentPage, viewModel.v40.documentLocation, viewModel.v40::exportCbz, viewModel.v40::closeCbz)
    }
    val cbz by viewModel.v40.cbz.collectAsState()
    val cbzSaved = stringResource(R.string.v40_cbz_saved)
    val cbzFailed = stringResource(R.string.v40_cbz_failed)
    LaunchedEffect(cbz) {
        val message = when (val s = cbz) {
            is PdfExportState.Done -> cbzSaved.format(s.file.location, com.karapp.drawguidance.ui.screens.canvasedit.formatBytes(s.file.sizeBytes))
            PdfExportState.Failed -> cbzFailed
            else -> null
        } ?: return@LaunchedEffect
        viewModel.v40.dismissCbz()
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(message) }
    }
    // v56 aşama 9 SVG / PSD / DXF kaydedildi
    val doc by viewModel.v40.doc.collectAsState()
    val docSaved = stringResource(R.string.v56_doc_saved)
    val docSkipped = stringResource(R.string.v56_doc_dxf_skipped)
    val docFailed = stringResource(R.string.v56_doc_failed)
    LaunchedEffect(doc) {
        val message = when (val s = doc) {
            is com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.DocState.Done ->
                docSaved.format(s.file.location, com.karapp.drawguidance.ui.screens.canvasedit.formatBytes(s.file.sizeBytes)) +
                    (if (s.skipped > 0) "\n" + docSkipped.format(s.skipped) else "")
            com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.DocState.Failed -> docFailed
            else -> null
        } ?: return@LaunchedEffect
        viewModel.v40.dismissDoc()
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(message) }
    }
    // v59 K14c zaman atlamalı kayıt bitti: Galeri'ye kaydedildi (Paylaş), durduruldu ya da yazılamadı
    val tl by viewModel.v40.timeLapse.collectAsState()
    val tlFailed = stringResource(R.string.v59_tl_failed)
    val tlCancelled = stringResource(R.string.v59_tl_cancelled)
    val tlShare = stringResource(R.string.v59_tl_share)
    val tlContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(tl) {
        val s = tl
        val message = when (s) {
            is com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Done ->
                docSaved.format(s.location, com.karapp.drawguidance.ui.screens.canvasedit.formatBytes(s.file.length()))
            // pencere açıksa hata pencerede yazar (altındaki bildirim görünmez)
            com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Failed -> if (viewModel.saveTab.value == CanvasEditViewModel.SaveTab.TIMELAPSE) null else tlFailed
            com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Cancelled -> tlCancelled
            else -> null
        } ?: return@LaunchedEffect
        viewModel.v40.dismissTimeLapse()
        // v66 kaydedildi: pencere kapanır, nereye kaydedildiği yazar
        if (s is com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Done && viewModel.saveTab.value == CanvasEditViewModel.SaveTab.TIMELAPSE) viewModel.closeUnifiedSave()
        snackbar.currentSnackbarData?.dismiss()
        val done = s as? com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Done
        scope.launch {
            val r = snackbar.showSnackbar(message, actionLabel = if (done?.uri != null) tlShare else null, duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed && done?.uri != null) runCatching {
                val send = com.karapp.drawguidance.data.images.ImageSharer.sendIntent(tlContext, done.uri, null, done.mime)
                tlContext.startActivity(android.content.Intent.createChooser(send, tlShare).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
    PageAnimMessages(viewModel, snackbar, scope)
    // v59 K14d animasyon kaydedildi (Paylaş), durduruldu ya da yazılamadı
    val anim by viewModel.animation.export.collectAsState()
    LaunchedEffect(anim) {
        val s = anim
        val message = when (s) {
            is com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Done ->
                docSaved.format(s.location, com.karapp.drawguidance.ui.screens.canvasedit.formatBytes(s.file.length()))
            com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Failed -> tlFailed
            com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Cancelled -> tlCancelled
            else -> null
        } ?: return@LaunchedEffect
        viewModel.animation.dismissExport()
        snackbar.currentSnackbarData?.dismiss()
        val done = s as? com.karapp.drawguidance.ui.screens.canvasedit.state.V40ExportController.TimeLapseState.Done
        scope.launch {
            val r = snackbar.showSnackbar(message, actionLabel = if (done?.uri != null) tlShare else null, duration = androidx.compose.material3.SnackbarDuration.Long)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed && done?.uri != null) runCatching {
                val send = com.karapp.drawguidance.data.images.ImageSharer.sendIntent(tlContext, done.uri, null, done.mime)
                tlContext.startActivity(android.content.Intent.createChooser(send, tlShare).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
    // CMYK TIFF/PDF (resim kaydetme penceresinden) kaydedildi
    val pdf by viewModel.pdfExport.collectAsState()
    val printSaved = stringResource(R.string.v40_cmyk_saved)
    LaunchedEffect(pdf) {
        val s = pdf as? PdfExportState.PrintDone ?: return@LaunchedEffect
        viewModel.dismissPdf()
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(printSaved.format(s.file.location, com.karapp.drawguidance.ui.screens.canvasedit.formatBytes(s.file.sizeBytes))) }
    }
}

/** v40 diyagram ekleme: zeminli ya da zeminsiz (saydam) seçimi; tema kimliğinde saklanır. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagramBackgroundRow(theme: String, onTheme: (String) -> Unit) {
    val colors = NeuTheme.colors
    val filled = DiagramThemes.hasBackground(theme)
    Text(stringResource(R.string.v40_diagram_bg), style = MaterialTheme.typography.titleSmall, color = colors.contentMuted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuChip(stringResource(R.string.v40_diagram_bg_filled), filled, { onTheme(DiagramThemes.withBackground(theme, true)) }, modifier = Modifier.testTag("diagram_bg_filled"))
        NeuChip(stringResource(R.string.v40_diagram_bg_clear), !filled, { onTheme(DiagramThemes.withBackground(theme, false)) }, modifier = Modifier.testTag("diagram_bg_clear"))
    }
}
