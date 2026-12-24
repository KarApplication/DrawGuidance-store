package com.karapp.drawguidance.ui.screens.sketch3d

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.karapp.drawguidance.content.model3d.SceneSettings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.filled._3dRotation
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.ui.semantics.selected
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.model3d.Brush3D
import com.karapp.drawguidance.content.model3d.PlaneSnap
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.components.NeuSwitch
import com.karapp.drawguidance.ui.components.NeuTopBar
import com.karapp.drawguidance.ui.components.isWideLayout
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.model3d.ImageExportSheet
import com.karapp.drawguidance.ui.theme.NeuPillShape
import com.karapp.drawguidance.ui.theme.NeuTheme
import com.karapp.drawguidance.ui.theme.neumorphic
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import com.karapp.drawguidance.i18n.I18n.pct

/** Açık yan panel. */
enum class SketchPanel { LAYERS, PROPS }

/**
 * v56 3B Çizim ekranı (ana sayfadaki 3B Çizimlerim'den açılır): tuval arayüzünün düzeni. Üstte ad, Katmanlar,
 * Özellikler, Kaydet ve menü (yeniden adlandır, farklı kaydet, sığdır, resim olarak kaydet); ortada sahne; altta modun
 * araç satırı ve mod çubuğu (Çiz · Düzlem · Seç · Ekle · Görünüm). Geniş ekranda panel sağda, dar ekranda altta açılır.
 */
@Composable
fun Sketch3DScreen(
    modelId: String?,
    onBack: () -> Unit,
    initialName: String? = null,
    /** v56 aşama 12 tuvalin Diğer menüsünden açıldıysa o tuval ("Tuvale ekle" doğrudan ona döner). */
    sourceCanvas: String? = null,
    /** "Tuvale ekle" ile başka bir tuval seçilince o tuvali açar. */
    onOpenCanvas: (String) -> Unit = {},
    /** v56 aşama 14 ilk açılışta tanıtım (testlerde kapatılabilir). */
    showIntro: Boolean = true,
    vm: Sketch3DViewModel = koinViewModel(key = "sketch3d-$modelId") { parametersOf(modelId ?: "", initialName ?: "") },
) {
    val colors = NeuTheme.colors
    val model by vm.model.collectAsState()
    val mode by vm.mode.collectAsState()
    val dirty by vm.dirty.collectAsState()
    var panel by remember { mutableStateOf<SketchPanel?>(null) }
    var exitAsk by remember { mutableStateOf(false) }
    var exampleAsk by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var savingAs by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var imageExport by remember { mutableStateOf(false) }
    // v59 C5 örnek model paketleri
    var canvasPick by remember { mutableStateOf(false) }
    var videoSheet by remember { mutableStateOf(false) }
    val introPrefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("sketch3d", android.content.Context.MODE_PRIVATE)
    var intro by remember { mutableStateOf(showIntro && !introPrefs.getBoolean(INTRO_KEY, false)) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val videoSavedText = stringResource(R.string.sk3_video_saved)
    val shareTitle = stringResource(R.string.sk3_video_share)
    val modelExportedText = stringResource(R.string.v58_sk_model_exported)
    // v58 B7.1 model içe aktarma: OBJ ile MTL ve dokuları birlikte seçilebilir
    val importScope = rememberCoroutineScope()
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) importScope.launch {
            val files = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                uris.take(24).mapNotNull { uri ->
                    runCatching {
                        val name = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "model"
                        val size = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
                        if (size > MAX_IMPORT_BYTES) null else context.contentResolver.openInputStream(uri)?.use { name to it.readBytes() }
                    }.getOrNull()
                }.toMap()
            }
            vm.importModel(files)
        }
    }
    val importModel: () -> Unit = { runCatching { importLauncher.launch(arrayOf("*/*")) } }
    var message by remember { mutableStateOf<String?>(null) }
    val savedText = stringResource(R.string.model3d_saved)

    LaunchedEffect(vm) {
        vm.events.collectLatest { e ->
            when (e) {
                is SketchEvent.Saved -> message = savedText.format(e.name)
                SketchEvent.Exit -> onBack()
                is SketchEvent.Message -> message = e.text
                is SketchEvent.AddedToCanvas -> if (e.canvasId == sourceCanvas) { if (dirty) vm.save(); onBack() } else { if (dirty) vm.save(); onOpenCanvas(e.canvasId) }
                is SketchEvent.ModelExported -> {
                    message = modelExportedText
                    runCatching {
                        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", e.file)
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType(e.mime)
                            .putExtra(android.content.Intent.EXTRA_STREAM, uri).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(android.content.Intent.createChooser(send, shareTitle).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                // v59 son teslim: video seçilen yere kaydedilir ve Kaydedilenler'de görünür; paylaşım penceresi kendiliğinden
                // açılmaz (pencerede "Paylaş")
                is SketchEvent.VideoSaved -> message = vm.videoSavedAt.value?.let { "$videoSavedText · $it" } ?: videoSavedText
            }
        }
    }
    LaunchedEffect(message) { if (message != null) { delay(2200); message = null } }

    // v59 son teslim: çıkışta otomatik kayıt (sorulmaz); ana sayfada "Bırakıp kapattıkların"da görünür
    val tryBack = { vm.autosave(exit = true) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { vm.autosave() }
    BackHandler { if (panel != null) panel = null else tryBack() }

    // v56 K10 madde 4: sahne bütün ekranı kaplar; üst çubuk, araç satırı ve mod çubuğu sahnenin üstünde yarı saydam yüzen
    // kartlar (koyu temalarda bile kartların dışında siyah şerit kalmaz; arka plan her zaman çizimin arka planı)
    val density = androidx.compose.ui.platform.LocalDensity.current
    var topPx by remember { mutableStateOf(0) }
    var bottomPx by remember { mutableStateOf(0) }
    val topDp = with(density) { topPx.toDp() }
    val bottomDp = with(density) { bottomPx.toDp() }
    val sceneBg = Color(model?.scene?.background?.takeIf { it != 0 } ?: com.karapp.drawguidance.content.model3d.Sketch3Setup.PAPER)
    Box(Modifier.fillMaxSize().background(sceneBg).testTag("sketch3d_screen")) {
        Sketch3DViewport(vm, model)
        // v59 C5 "2B dokuyu göster": açık doku görünümü ve modelin küçük canlı görünümü
        val uvOn by vm.uvView.collectAsState()
        val modeNow by vm.mode.collectAsState()
        val toolNow by vm.tool.collectAsState()
        if (uvOn && toolNow == SketchTool.PAINT) UvTexturePanel(vm, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
        @Suppress("UNUSED_VARIABLE") val unusedMode = modeNow
        FloatingCard(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().onSizeChanged { topPx = it.height }
                .statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
        NeuTopBar(
            title = model?.name ?: "",
            subtitle = stringResource(R.string.sk3_title),
            navigation = { NeuIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tryBack) },
            actions = {
                NeuIconButton(Icons.Filled.Layers, stringResource(R.string.sk3_layers), { panel = if (panel == SketchPanel.LAYERS) null else SketchPanel.LAYERS }, size = 38.dp, selected = panel == SketchPanel.LAYERS, modifier = Modifier.testTag("sketch3d_layers"))
                NeuIconButton(Icons.Filled.Tune, stringResource(R.string.sk3_props), { panel = if (panel == SketchPanel.PROPS) null else SketchPanel.PROPS }, size = 38.dp, selected = panel == SketchPanel.PROPS, modifier = Modifier.testTag("sketch3d_props"))
                NeuIconButton(Icons.Filled.Save, stringResource(R.string.model3d_save), { vm.save() }, size = 38.dp, selected = dirty, modifier = Modifier.testTag("sketch3d_save"))
                Box {
                    NeuIconButton(Icons.Filled.MoreVert, stringResource(R.string.more_options), { menu = true }, size = 38.dp, modifier = Modifier.testTag("sketch3d_more"))
                    DropdownMenu(menu, { menu = false }, modifier = Modifier.background(colors.background)) {
                        // v56 K9 madde 2: menü alt gruplara ayrıldı (Dosya, Dışa aktar, Görünüm, Yardım)
                        MenuHeader(stringResource(R.string.v56_sk_menu_file))
                        DropdownMenuItem(text = { Text(stringResource(R.string.model3d_rename)) }, leadingIcon = { Icon(Icons.Filled.Edit, null) }, onClick = { menu = false; renaming = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.model3d_save_as)) }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) }, onClick = { menu = false; savingAs = true })
                        // v58 B7.1 model içe aktarma (OBJ ve MTL, dokular; GLB)
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.v58_sk_import_model)) }, leadingIcon = { Icon(Icons.Filled.ViewInAr, null) },
                            onClick = { menu = false; importModel() }, modifier = Modifier.testTag("sketch3d_import_model"),
                        )
                        // v59 madde 6: örnek modeller gömülü ve alttaki Ekle menüsünde (burada değil)
                        // v59 C7 örnek çizim yalnız buradan (ve 3B Çizimlerim'den) açılır
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.v59_example_open)) }, leadingIcon = { Icon(Icons.Filled.AutoAwesome, null) },
                            onClick = { menu = false; if (dirty && model?.isEmpty == false) exampleAsk = true else vm.openExample() },
                            modifier = Modifier.testTag("sketch3d_open_example"),
                        )
                        MenuHeader(stringResource(R.string.v56_sk_menu_export))
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.model3d_export_image)) }, leadingIcon = { Icon(Icons.Filled.Image, null) },
                            onClick = { menu = false; imageExport = true }, modifier = Modifier.testTag("sketch3d_export_image"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sk3_video)) }, leadingIcon = { Icon(Icons.Filled.Videocam, null) },
                            onClick = { menu = false; videoSheet = true }, modifier = Modifier.testTag("sketch3d_video"),
                        )
                        // v58 B7.7 dokulu GLB
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.v58_sk_export_glb)) }, leadingIcon = { Icon(Icons.Filled.ViewInAr, null) },
                            onClick = { menu = false; vm.exportGlb(java.io.File(context.cacheDir, "models3d/export")) }, modifier = Modifier.testTag("sketch3d_export_glb"),
                        )
                        // v59 C5 dokulu OBJ ve USDZ
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.v59_sk_export_obj)) }, leadingIcon = { Icon(Icons.Filled.ViewInAr, null) },
                            onClick = { menu = false; vm.exportTextured(false, java.io.File(context.cacheDir, "models3d/export")) }, modifier = Modifier.testTag("sketch3d_export_obj"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.v59_sk_export_usdz)) }, leadingIcon = { Icon(Icons.Filled.ViewInAr, null) },
                            onClick = { menu = false; vm.exportTextured(true, java.io.File(context.cacheDir, "models3d/export")) }, modifier = Modifier.testTag("sketch3d_export_usdz"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sk3_add_to_canvas)) }, leadingIcon = { Icon(Icons.Filled.AddPhotoAlternate, null) },
                            onClick = { menu = false; if (sourceCanvas != null) vm.addToCanvas(sourceCanvas) else canvasPick = true },
                            modifier = Modifier.testTag("sketch3d_add_to_canvas"),
                        )
                        MenuHeader(stringResource(R.string.v56_sk_menu_view))
                        DropdownMenuItem(text = { Text(stringResource(R.string.model3d_fit)) }, leadingIcon = { Icon(Icons.Filled.CenterFocusStrong, null) }, onClick = { menu = false; vm.fitView() })
                        MenuHeader(stringResource(R.string.v56_sk_menu_help))
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sk3_intro_menu)) }, leadingIcon = { Icon(Icons.Filled.Info, null) },
                            onClick = { menu = false; intro = true }, modifier = Modifier.testTag("sketch3d_intro_menu"),
                        )
                    }
                }
            },
        )
        }
        val wide = isWideLayout()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val panelMax = maxHeight * 0.42f
            message?.let { t ->
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = topDp + 6.dp)
                        .clip(NeuPillShape).background(colors.background.copy(alpha = 0.82f)),
                ) { Text(t, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge) }
            }
            PlaneWarning(vm, mode, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomDp + 6.dp))
            if (wide) {
                panel?.let { p ->
                    PanelFrame(p, { panel = null }, Modifier.align(Alignment.TopEnd).padding(top = topDp, bottom = bottomDp, end = 8.dp).width(320.dp).fillMaxHeight()) { PanelBody(vm, p) }
                }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { bottomPx = it.height }
                    .navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!wide) panel?.let { p -> PanelFrame(p, { panel = null }, Modifier.fillMaxWidth().heightIn(max = panelMax)) { PanelBody(vm, p) } }
                FloatingCard(Modifier.fillMaxWidth()) { ToolRow(vm, mode) }
                ModeBar(mode, vm::setMode)
            }
        }
    }

    if (exitAsk) {
        AlertDialog(
            onDismissRequest = { exitAsk = false },
            containerColor = colors.background,
            title = { Text(stringResource(R.string.model3d_exit_title)) },
            text = { Text(stringResource(R.string.model3d_exit_text)) },
            confirmButton = { TextButton(onClick = { exitAsk = false; vm.save(exitAfter = true) }) { Text(stringResource(R.string.model3d_save)) } },
            dismissButton = {
                Row {
                    TextButton(onClick = { exitAsk = false }) { Text(stringResource(R.string.cancel_button)) }
                    TextButton(onClick = { exitAsk = false; onBack() }) { Text(stringResource(R.string.model3d_discard), color = colors.danger) }
                }
            },
        )
    }
    if (exampleAsk) {
        AlertDialog(
            onDismissRequest = { exampleAsk = false },
            containerColor = colors.background,
            title = { Text(stringResource(R.string.v59_example_ask_title)) },
            text = { Text(stringResource(R.string.v59_example_ask_text)) },
            confirmButton = {
                TextButton(onClick = { exampleAsk = false; vm.openExample(saveFirst = true) }, Modifier.testTag("example_save_open")) {
                    Text(stringResource(R.string.v59_example_save_open))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { exampleAsk = false }) { Text(stringResource(R.string.cancel_button)) }
                    TextButton(onClick = { exampleAsk = false; vm.openExample() }, Modifier.testTag("example_discard_open")) {
                        Text(stringResource(R.string.v59_example_discard_open), color = colors.danger)
                    }
                }
            },
        )
    }
    if (renaming) {
        com.karapp.drawguidance.ui.components.TextInputSheet(
            title = stringResource(R.string.model3d_rename), initial = model?.name ?: "", label = stringResource(R.string.model3d_name),
            onConfirm = { vm.rename(it); renaming = false }, onDismiss = { renaming = false },
        )
    }
    if (savingAs) {
        com.karapp.drawguidance.ui.components.TextInputSheet(
            title = stringResource(R.string.model3d_save_as), initial = (model?.name ?: "") + " (2)", label = stringResource(R.string.model3d_name),
            onConfirm = { vm.saveAs(it); savingAs = false }, onDismiss = { savingAs = false },
        )
    }
    if (imageExport) ImageExportSheet(vm) { imageExport = false }
    if (intro) IntroDialog { intro = false; introPrefs.edit().putBoolean(INTRO_KEY, true).apply() }
    if (canvasPick) CanvasPickDialog(onPick = { id -> canvasPick = false; vm.addToCanvas(id) }, onDismiss = { canvasPick = false })
    if (videoSheet) VideoDialog(vm, onStart = { spec, target ->
        vm.exportVideo(spec, java.io.File(context.cacheDir, "models3d/video"), context.applicationContext, target)
    }, onDismiss = { videoSheet = false })
    com.karapp.drawguidance.ui.components.LoadingOverlay(visible = model == null, message = stringResource(R.string.loading_model))
}

/** Düzlem kameraya 75°'den fazla yatıksa uyarı ve "Kameraya çevir". */
@Composable
private fun PlaneWarning(vm: Sketch3DViewModel, mode: SketchMode, modifier: Modifier) {
    val model by vm.model.collectAsState()
    val plane by vm.plane.collectAsState()
    if (mode != SketchMode.DRAW && mode != SketchMode.PLANE) return
    // model (kamera) ve düzlem değişince yeniden hesaplanır
    val tilted = remember(model?.camera, plane) { vm.planeTilted() }
    if (!tilted) return
    NeuSurface(modifier.testTag("sketch3d_tilt_warning"), shape = NeuPillShape, elevation = 4.dp) {
        Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.sk3_plane_tilted), color = Color(0xFFE65100), style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = vm::planeToCamera) { Text(stringResource(R.string.sk3_plane_to_camera)) }
        }
    }
}

@Composable
private fun PanelFrame(panel: SketchPanel, onClose: () -> Unit, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    FloatingCard(modifier.testTag("sketch3d_panel")) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (panel == SketchPanel.LAYERS) R.string.sk3_layers else R.string.sk3_props), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                NeuIconButton(Icons.Filled.Close, stringResource(R.string.close), onClose, size = 34.dp)
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.verticalScroll(rememberScrollState())) { content() }
        }
    }
}

@Composable
private fun PanelBody(vm: Sketch3DViewModel, panel: SketchPanel) {
    when (panel) {
        SketchPanel.LAYERS -> LayersPanel(vm)
        SketchPanel.PROPS -> PropsPanel(vm)
    }
}

@Composable
private fun LayersPanel(vm: Sketch3DViewModel) {
    val colors = NeuTheme.colors
    val model by vm.model.collectAsState()
    val active by vm.activeLayer.collectAsState()
    val selection by vm.selection.collectAsState()
    val solo by vm.solo.collectAsState()
    var renaming by remember { mutableStateOf<String?>(null) }
    val layers = model?.layers ?: return
    layers.asReversed().forEach { l ->
        val on = l.id == active
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(NeuPillShape)
                .background(if (on) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                // v58 B6.3 uzun basınca yalnız bu katman görünür
                .combinedClickable(onClick = { vm.setActiveLayer(l.id) }, onLongClick = { vm.toggleSolo(l.id) })
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("sketch3d_layer_${l.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // v59 C4 gruptaki katman içeriden; grup, maske ve kırpma simgeleri
            val depth = (model?.layerChain(l.id)?.size ?: 1) - 1
            if (depth > 0) Spacer(Modifier.width((12 * depth).dp))
            if (l.isGroup) Icon(Icons.Filled.Folder, null, tint = colors.contentMuted, modifier = Modifier.size(18.dp).padding(end = 2.dp))
            if (l.isMask) Icon(Icons.Filled.Contrast, null, tint = colors.contentMuted, modifier = Modifier.size(18.dp).padding(end = 2.dp))
            if (l.clip) Icon(Icons.Filled.SubdirectoryArrowRight, null, tint = colors.contentMuted, modifier = Modifier.size(18.dp).padding(end = 2.dp))
            if (solo == l.id) Icon(Icons.Filled.CenterFocusStrong, stringResource(R.string.v58_sk_solo), tint = colors.accent, modifier = Modifier.size(18.dp).padding(end = 2.dp))
            Text(l.name, Modifier.weight(1f), color = if (on) colors.accent else colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            NeuIconButton(if (l.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, stringResource(R.string.sk3_layer_hidden), { vm.toggleLayerVisible(l.id) }, size = 32.dp)
            NeuIconButton(if (l.locked) Icons.Filled.Lock else Icons.Filled.LockOpen, stringResource(R.string.sk3_layer_locked), { vm.toggleLayerLocked(l.id) }, size = 32.dp)
            NeuIconButton(Icons.Filled.ArrowUpward, null, { vm.moveLayer(l.id, 1) }, size = 32.dp)
            NeuIconButton(Icons.Filled.ArrowDownward, null, { vm.moveLayer(l.id, -1) }, size = 32.dp)
            NeuIconButton(Icons.Filled.Edit, stringResource(R.string.sk3_rename_layer), { renaming = l.id }, size = 32.dp)
            if (layers.size > 1) NeuIconButton(Icons.Filled.Delete, stringResource(R.string.sk3_delete_layer), { vm.deleteLayer(l.id) }, size = 32.dp)
        }
        // v58 B6.2 etkin katmanın örtücülüğü ve karışım modu; B6.3 yalnız bu katman
        if (on) LayerSettings(vm, l, solo == l.id)
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(Icons.Filled.Add, stringResource(R.string.sk3_add_layer), vm::addLayer, tag = "sketch3d_add_layer")
        if (selection.isNotEmpty()) Pill(Icons.Filled.Layers, stringResource(R.string.sk3_layer_to), { vm.moveSelectionToLayer(active) })
    }
    renaming?.let { id ->
        com.karapp.drawguidance.ui.components.TextInputSheet(
            title = stringResource(R.string.sk3_rename_layer), initial = layers.firstOrNull { it.id == id }?.name ?: "", label = stringResource(R.string.model3d_name),
            onConfirm = { vm.renameLayer(id, it); renaming = null }, onDismiss = { renaming = null },
        )
    }
}

/** v59 C4 3B katman karışım kodunun 2B karşılığı (adı için). */
private fun blend3To2(b: Int): com.karapp.drawguidance.data.model.LayerBlend =
    // 0–2 aynı; 3B Ekle (3) 2B'de 16; 3B 4–16 → 2B 3–15
    com.karapp.drawguidance.data.model.LayerBlend.of(when { b <= 2 -> b; b == 3 -> 16; else -> b - 1 })

/** v58 B6.2 katman örtücülüğü (%0–100) ve karışım (Normal, Çarp, Ekran, Ekle); B6.3 yalnız bu katman. */
@Composable
private fun LayerSettings(vm: Sketch3DViewModel, l: com.karapp.drawguidance.content.model3d.Layer3, solo: Boolean) {
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, bottom = 6.dp).testTag("sketch3d_layer_settings")) {
        Text(stringResource(R.string.v58_sk_layer_opacity) + " · ${pct((l.opacity * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
        NeuSlider(l.opacity, { vm.setLayerOpacity(l.id, it) }, 0f..1f, modifier = Modifier.testTag("sketch3d_layer_opacity"))
        Text(stringResource(R.string.v58_sk_blend), style = MaterialTheme.typography.labelMedium)
        // v59 C4 2B'deki bütün karışım modları
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (b in 0 until com.karapp.drawguidance.content.model3d.Layer3.BLEND_COUNT) {
                VideoChip(com.karapp.drawguidance.ui.screens.canvasedit.components.layerBlendLabel(blend3To2(b)), { vm.setLayerBlend(l.id, b) }, selected = l.blend == b, tag = "sketch3d_blend_$b")
            }
        }
        // v59 C4 grup, kırpma maskesi, katman maskesi
        val model by vm.model.collectAsState()
        val groups = model?.layers?.filter { it.isGroup && it.id != l.id }.orEmpty()
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!l.isGroup) VideoChip(stringResource(R.string.v59_sk_layer_group), { vm.groupLayer(l.id) }, tag = "sketch3d_layer_group")
            if (!l.isGroup && !l.isMask) VideoChip(stringResource(R.string.v59_sk_layer_clip), { vm.toggleClip(l.id) }, selected = l.clip, tag = "sketch3d_layer_clip")
            if (!l.isGroup && !l.isMask) {
                if (l.mask == null) VideoChip(stringResource(R.string.v59_sk_layer_mask_add), { vm.addMask(l.id) }, tag = "sketch3d_layer_mask_add")
                else VideoChip(stringResource(R.string.v59_sk_layer_mask_remove), { vm.removeMask(l.id) }, tag = "sketch3d_layer_mask_remove")
            }
            if (l.parent != null) VideoChip(stringResource(R.string.v59_sk_layer_ungroup), { vm.setLayerParent(l.id, null) }, tag = "sketch3d_layer_ungroup")
            groups.filter { it.id != l.parent }.forEach { g ->
                VideoChip(stringResource(R.string.v59_sk_layer_into, g.name), { vm.setLayerParent(l.id, g.id) }, tag = "sketch3d_layer_into_${g.id}")
            }
        }
        if (l.isMask) Text(stringResource(R.string.v59_sk_layer_mask_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        if (l.isGroup) Text(stringResource(R.string.v59_sk_layer_group_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.v58_sk_solo), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.v58_sk_solo_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
            }
            NeuSwitch(solo, { vm.toggleSolo(l.id) }, Modifier.testTag("sketch3d_layer_solo"))
        }
    }
}

@Composable
private fun PropsPanel(vm: Sketch3DViewModel) {
    val size by vm.size.collectAsState()
    val opacity by vm.opacity.collectAsState()
    val eraser by vm.eraserSize.collectAsState()
    val finger by vm.fingerDraw.collectAsState()
    val color by vm.color.collectAsState()
    val selection by vm.selection.collectAsState()
    Label(stringResource(R.string.sk3_color))
    ColorRow(color) { c -> vm.setColor(c); if (selection.isNotEmpty()) vm.colorSelected(c) }
    Label(stringResource(R.string.sk3_size) + " · ${size.toInt()}")
    NeuSlider(size, vm::setSize, 1f..80f)
    Label(stringResource(R.string.sk3_opacity) + " · ${pct((opacity * 100).toInt())}")
    NeuSlider(opacity, vm::setOpacity, 0.05f..1f)
    Label(stringResource(R.string.sk3_eraser_size) + " · ${eraser.toInt()}")
    NeuSlider(eraser, vm::setEraserSize, 6f..60f)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.sk3_finger), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.sk3_finger_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        }
        NeuSwitch(finger, vm::setFingerDraw, Modifier.testTag("sketch3d_finger"))
    }
    Text(stringResource(R.string.sk3_hold_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
}

@Composable
private fun Label(t: String) { Text(t, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) }

private val PALETTE = listOf(
    0xFF263238, 0xFF000000, 0xFFFFFFFF, 0xFF9E9E9E, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047,
    0xFF00ACC1, 0xFF1E88E5, 0xFF5E35B1, 0xFFD81B60, 0xFF8D6E63, 0xFFF5F1E8, 0xFFFFCCBC, 0xFFB2DFDB,
).map { it.toInt() }

@Composable
private fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    val colors = NeuTheme.colors
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // v59 madde 4: renk seçiciden istenen renk
        CustomColorButton(selected, PALETTE, onPick, "sketch3d_color_custom")
        PALETTE.forEach { c ->
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Color(c))
                    .border(if (c == selected) 3.dp else 1.dp, if (c == selected) colors.accent else colors.contentMuted.copy(alpha = 0.4f), CircleShape)
                    .clickable { onPick(c) }.testTag("sketch3d_color_${Integer.toHexString(c)}"),
            )
        }
    }
}

/**
 * v59 madde 4: paletin başında renk seçici düğmesi (paletteki bir renk seçili değilse seçili rengi gösterir); dokununca
 * renk seçici penceresi (doygunluk/parlaklık alanı, ton çubuğu, değerler) açılır.
 */
@Composable
private fun CustomColorButton(selected: Int, palette: List<Int>, onPick: (Int) -> Unit, tag: String) {
    val colors = NeuTheme.colors
    var open by remember { mutableStateOf(false) }
    val custom = selected != 0 && selected !in palette
    val label = stringResource(R.string.model3d_more_colors)
    Box(
        Modifier.size(30.dp).clip(CircleShape)
            .background(
                if (custom) androidx.compose.ui.graphics.SolidColor(Color(selected))
                else androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)),
            )
            .border(if (custom) 3.dp else 1.dp, if (custom) colors.accent else colors.contentMuted.copy(alpha = 0.4f), CircleShape)
            .clickable(role = Role.Button) { open = true }
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { if (!custom) Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
    if (open) CustomColorDialog(if (selected != 0) selected else 0xFF263238.toInt(), { c -> open = false; onPick(c) }) { open = false }
}

/** v59 madde 4: renk seçici penceresi (2B çizimdeki seçiciyle aynı). */
@Composable
internal fun CustomColorDialog(initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var hex by remember { mutableStateOf(String.format("#%06X", 0xFFFFFF and initial)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.pick_color_title)) },
        text = {
            Column(Modifier.testTag("sketch3d_color_picker")) {
                com.karapp.drawguidance.ui.screens.canvasedit.components.HsvColorPicker(hex, { hex = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(android.graphics.Color.parseColor(hex) or (0xFF shl 24)) }, modifier = Modifier.testTag("sketch3d_color_picker_ok")) {
                Text(stringResource(R.string.ok_button))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) } },
    )
}

// --------------------------------------------------------------------------------------------------- araç satırı

/**
 * v56 K10 madde 6: modun alt kategori menüsü. Diğer çizim modlarındaki gibi simge üstte ad altta kayan düğmeler; gruplar
 * ince ayraç ve simgeli başlıkla ayrılır. Çiz modunda Renk ve Kalınlık seçenekleri düğmelerin üstünde açılır.
 */
@Composable
private fun ToolRow(vm: Sketch3DViewModel, mode: SketchMode) {
    val canUndo by vm.canUndo.collectAsState()
    val canRedo by vm.canRedo.collectAsState()
    var option by remember(mode) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).testTag("sketch3d_tools")) {
        if (mode == SketchMode.DRAW && option != null) DrawOptions(vm, option!!) { option = null }
        // v58 B6.1 ışık stüdyosu görünüm modunun düğmelerinin üstünde açılır
        if (mode == SketchMode.VIEW && option == "light") ViewOptions(vm) { option = null }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NeuIconButton(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo), vm::undo, size = 34.dp, enabled = canUndo)
                NeuIconButton(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.redo), vm::redo, size = 34.dp, enabled = canRedo)
            }
            Spacer(Modifier.width(8.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                when (mode) {
                    SketchMode.DRAW -> DrawTools(vm, option) { option = if (option == it) null else it }
                    SketchMode.PLANE -> PlaneTools(vm)
                    SketchMode.SELECT -> SelectTools(vm)
                    SketchMode.ADD -> AddTools(vm)
                    SketchMode.VIEW -> ViewTools(vm, option) { option = if (option == it) null else it }
                }
            }
        }
    }
}

/** v58 B1.13 fırça ön ayarları (kimlik, ad, simge); eski kimlikler (pen, ink, marker, wide) testlerde de kullanılır. */
private val BRUSH_PRESETS: List<Triple<String, Int, ImageVector>> = listOf(
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.PEN, R.string.sk3_pen, Icons.Filled.Create),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.INK, R.string.sk3_ink, Icons.Filled.Edit),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.MARKER, R.string.sk3_marker, Icons.Filled.Brush),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.WIDE, R.string.sk3_wide, Icons.Filled.FormatPaint),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.GRAPHITE, R.string.v58_sk_graphite, Icons.Filled.Create),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.CHARCOAL, R.string.v58_sk_charcoal, Icons.Filled.Brush),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.GOUACHE, R.string.v58_sk_gouache, Icons.Filled.FormatPaint),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.WATERCOLOR, R.string.v58_sk_watercolor, Icons.Filled.FormatColorFill),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.SPRAY, R.string.v58_sk_spray, Icons.Filled.Grain),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.CALLIGRAPHY, R.string.v58_sk_calligraphy, Icons.Filled.Edit),
    // v59 C1.11 fırça kütüphanesi
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.PASTEL, R.string.v59_sk_pastel, Icons.Filled.Brush),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.FELT, R.string.v59_sk_felt, Icons.Filled.Create),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.OIL, R.string.v59_sk_oil, Icons.Filled.FormatPaint),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.BALLPOINT, R.string.v59_sk_ballpoint, Icons.Filled.Create),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.CHROME, R.string.v59_sk_chrome, Icons.Filled.AutoAwesome),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.LEAVES, R.string.v59_sk_leaves, Icons.Filled.Grain),
    Triple(com.karapp.drawguidance.content.model3d.BrushStyle3.STARS, R.string.v59_sk_stars, Icons.Filled.AutoAwesome),
)

/** v59 madde 7: kişisel fırçaların kategori kimliği. */
private const val PERSONAL_CATEGORY = "personal"

private val CATEGORY_LABELS = mapOf(
    "pencil" to R.string.v59b_sk_cat_pencil, "ink" to R.string.v59b_sk_cat_ink, "paint" to R.string.v59b_sk_cat_paint,
    "dry" to R.string.v59b_sk_cat_dry, "effect" to R.string.v59b_sk_cat_effect, PERSONAL_CATEGORY to R.string.v59b_sk_cat_personal,
)

/** Ön ayarın uç simgesi (ön ayarın kendi ayarlarıyla). */
private fun presetGlyph(id: String) = com.karapp.drawguidance.content.model3d.TipGlyphs.forStyle3(com.karapp.drawguidance.content.model3d.BrushStyle3.preset(id))

/** v59 madde 7: fırça kategorisi seçici (araç satırında, fırçaların önünde). */
@Composable
private fun BrushCategoryChips(selected: String, hasPersonal: Boolean, onPick: (String) -> Unit) {
    val ids = com.karapp.drawguidance.content.model3d.BrushCategories3.ALL.map { it.id } + if (hasPersonal) listOf(PERSONAL_CATEGORY) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.testTag("sketch3d_brush_categories")) {
        ids.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { id ->
                    VideoChip(stringResource(CATEGORY_LABELS.getValue(id)), { onPick(id) }, selected = id == selected, tag = "sketch3d_brush_cat_$id")
                }
            }
        }
    }
}

/** v59 madde 7: fırçanın ucunu temsil eden küçük, saydam zeminli simge ve adı. */
@Composable
private fun GlyphPill(glyph: com.karapp.drawguidance.content.model3d.TipGlyph, label: String, onClick: () -> Unit, selected: Boolean = false, tag: String? = null) {
    val colors = NeuTheme.colors
    val tint = if (selected) colors.accent else colors.content
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.width(62.dp).height(TILE_H)
            .clip(shape)
            .background(if (selected) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (selected) colors.accent else colors.outline.copy(alpha = 0.5f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        com.karapp.drawguidance.ui.components.TipGlyphIcon(glyph, tint.copy(alpha = 0.85f), Modifier.size(26.dp).then(if (tag != null) Modifier.testTag(tag + "_glyph") else Modifier))
        Text(label, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * v58 B1.14 fırça ayarları: önce Boyut, Örtücülük ve Sabitleme; "Ayrıntılı ayarlar"da uç incelmesi, basınç, eğim, renk
 * titreşimi, solma, hız ve yön. Ayarlar ön ayar başına hatırlanır; "Sıfırla" ön ayarın değerlerine döner.
 */
@Composable
private fun BrushSettings(vm: Sketch3DViewModel) {
    val size by vm.size.collectAsState()
    val opacity by vm.opacity.collectAsState()
    val st by vm.brushStyle.collectAsState()
    var more by rememberSaveable { mutableStateOf(false) }
    @Composable
    fun row(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, percent: Boolean = true, set: (Float) -> Unit) =
        BrushRow(label, value, range, tag, percent, set)
    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()).testTag("sketch3d_brush_settings")) {
        row(R.string.sk3_size, size, 1f..80f, "size", percent = false, set = vm::setSize)
        row(R.string.sk3_opacity, opacity, 0.05f..1f, "opacity", set = vm::setOpacity)
        row(R.string.v58_sk_streamline, st.streamline, 0f..1f, "streamline") { v -> vm.updateBrushStyle { it.copy(streamline = v) } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(Icons.Filled.Tune, stringResource(R.string.v58_sk_more), { more = !more }, selected = more, tag = "sketch3d_brush_more")
            Pill(Icons.Filled.Refresh, stringResource(R.string.v58_sk_reset), vm::resetBrushStyle, tag = "sketch3d_brush_reset")
        }
        BrushLibrary(vm)
        if (more) {
            row(R.string.v58_sk_taper_start, st.taperStart, 0f..0.5f, "taper_start") { v -> vm.updateBrushStyle { it.copy(taperStart = v) } }
            row(R.string.v58_sk_taper_end, st.taperEnd, 0f..0.5f, "taper_end") { v -> vm.updateBrushStyle { it.copy(taperEnd = v) } }
            row(R.string.v58_sk_pressure_size, st.pressureSize, 0f..1f, "pressure_size") { v -> vm.updateBrushStyle { it.copy(pressureSize = v) } }
            row(R.string.v58_sk_pressure_opacity, st.pressureOpacity, 0f..1f, "pressure_opacity") { v -> vm.updateBrushStyle { it.copy(pressureOpacity = v) } }
            row(R.string.v58_sk_tilt_widen, st.tiltWiden / 2f, 0f..1f, "tilt_widen") { v -> vm.updateBrushStyle { it.copy(tiltWiden = v * 2f) } }
            row(R.string.v58_sk_color_jitter, st.strokeHue * 10f, 0f..1f, "color_jitter") { v -> vm.updateBrushStyle { it.copy(strokeHue = v / 10f) } }
            row(R.string.v58_sk_fall_off, st.fallOff, 0f..1f, "fall_off") { v -> vm.updateBrushStyle { it.copy(fallOff = v) } }
            row(R.string.v58_sk_speed_size, st.speedSize, 0f..1f, "speed_size") { v -> vm.updateBrushStyle { it.copy(speedSize = v) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.v58_sk_facing_plane), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(
                    st.facing == com.karapp.drawguidance.content.model3d.Stroke3.FACING_PLANE,
                    { on -> vm.updateBrushStyle { it.copy(facing = if (on) com.karapp.drawguidance.content.model3d.Stroke3.FACING_PLANE else com.karapp.drawguidance.content.model3d.Stroke3.FACING_CAMERA) } },
                    modifier = Modifier.testTag("sketch3d_brush_facing"),
                )
            }
            BrushLookSettings(vm, st) { l, v, r, t, p, set -> BrushRow(l, v, r, t, p, set) }
        }
    }
}

/**
 * v59 C1.11 fırça kütüphanesi: arama, bütün ön ayarlar ve kişisel fırçalar; geçerli fırçayı kaydetme ve kişisel fırçayı
 * silme. C1.9 çift fırça: ikinci fırçanın dokusu ve damgası.
 */
@Composable
private fun BrushLibrary(vm: Sketch3DViewModel) {
    val st by vm.brushStyle.collectAsState()
    val personal by vm.personal.collectAsState()
    val personalId by vm.personalId.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    val names = BRUSH_PRESETS.map { (id, label, icon) -> Triple(id, stringResource(label), icon) }
    Text(stringResource(R.string.v59_sk_library), style = MaterialTheme.typography.titleSmall)
    androidx.compose.material3.OutlinedTextField(
        query, { query = it }, singleLine = true, placeholder = { Text(stringResource(R.string.v59_sk_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, null) }, modifier = Modifier.fillMaxWidth().testTag("sketch3d_brush_search"),
    )
    val q = query.trim().lowercase()
    val hits = names.filter { q.isEmpty() || it.second.lowercase().contains(q) }
    val ownHits = personal.filter { q.isEmpty() || it.name.lowercase().contains(q) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        hits.forEach { (id, name, _) ->
            GlyphPill(presetGlyph(id), name, { vm.setPreset(id) }, selected = personalId == null && st.preset == id, tag = "sketch3d_lib_$id")
        }
        ownHits.forEach { b ->
            GlyphPill(com.karapp.drawguidance.content.model3d.TipGlyphs.forStyle3(b.style), b.name, { vm.setPersonal(b.id) }, selected = personalId == b.id, tag = "sketch3d_lib_personal_${b.id}")
        }
    }
    val defaultName = stringResource(R.string.v59_sk_personal_name, personal.size + 1)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill(Icons.Filled.Save, stringResource(R.string.v59_sk_save_personal), { vm.savePersonalBrush(query.trim().ifEmpty { defaultName }) },
            tag = "sketch3d_brush_save_personal")
        personalId?.let { id -> Pill(Icons.Filled.Delete, stringResource(R.string.v59_sk_delete), { vm.deletePersonal(id) }, danger = true, tag = "sketch3d_brush_delete_personal") }
    }
    // C1.9 çift fırça
    Text(stringResource(R.string.v59_sk_dual), style = MaterialTheme.typography.labelMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Pill(Icons.Filled.Tune, stringResource(R.string.v59_sk_grain_none), { vm.updateBrushStyle { it.copy(dual = null) } }, selected = st.dual == null,
            tag = "sketch3d_brush_dual_none")
        names.filter { it.first != st.preset }.forEach { (id, name, _) ->
            GlyphPill(presetGlyph(id), name, { vm.updateBrushStyle { it.copy(dual = id) } }, selected = st.dual == id, tag = "sketch3d_brush_dual_$id")
        }
    }
}

/** Fırça ayarının kaydırıcı satırı (ad, değer ve kaydırıcı). */
@Composable
private fun BrushRow(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, percent: Boolean, set: (Float) -> Unit) {
    Text(stringResource(label) + " · " + (if (percent) pct((value * 100).toInt()) else "${value.toInt()}"), style = MaterialTheme.typography.labelMedium)
    NeuSlider(value, set, range, modifier = Modifier.testTag("sketch3d_brush_$tag"))
}

/** v59 K10 seçenek satırı (kayan küçük düğmeler). */
@Composable
private fun <T> ChoiceRow(title: Int, items: List<Pair<T, Int>>, selected: T, tag: String, pick: (T) -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.labelMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { i, (v, label) ->
            Pill(Icons.Filled.Tune, stringResource(label), { pick(v) }, selected = v == selected, tag = "sketch3d_brush_${tag}_$i")
        }
    }
}

/**
 * v59 K10 (C1.1–C1.7) ayrıntılı fırça ayarları: uç (sertlik, yuvarlaklık, açı), doku (tür, davranış, ölçek, derinlik),
 * çizgi yolu ve damga (aralık, boyuna saçılma, şekil, dönme), renk (eğimle ikinci renk), ıslak karışım (ıslak ve yanık
 * kenar, sulandırma, yük, ıslaklık titreşimi) ve malzeme (tür, parlaklık).
 */
@Composable
private fun BrushLookSettings(
    vm: Sketch3DViewModel,
    st: com.karapp.drawguidance.content.model3d.BrushStyle3,
    row: @Composable (Int, Float, ClosedFloatingPointRange<Float>, String, Boolean, (Float) -> Unit) -> Unit,
) {
    val G = com.karapp.drawguidance.content.model3d.Grain3
    val S = com.karapp.drawguidance.content.model3d.Stamp3
    val M = com.karapp.drawguidance.content.model3d.Material3
    fun up(f: (com.karapp.drawguidance.content.model3d.BrushStyle3) -> com.karapp.drawguidance.content.model3d.BrushStyle3) = vm.updateBrushStyle(f)
    Text(stringResource(R.string.v59_sk_sec_tip), style = MaterialTheme.typography.titleSmall)
    row(R.string.v59_sk_hardness, st.hardness, 0f..1f, "hardness", true) { v -> up { it.copy(hardness = v) } }
    row(R.string.v59_sk_roundness, st.roundness, 0.1f..1f, "roundness", true) { v -> up { it.copy(roundness = v) } }
    if (st.roundness < 0.999f) row(R.string.v59_sk_tip_angle, st.tipAngle, 0f..180f, "tip_angle", false) { v -> up { it.copy(tipAngle = v) } }
    Text(stringResource(R.string.v59_sk_sec_grain), style = MaterialTheme.typography.titleSmall)
    ChoiceRow(R.string.v59_sk_sec_grain, listOf(
        G.NONE to R.string.v59_sk_grain_none, G.PAPER to R.string.v59_sk_grain_paper, G.CANVAS to R.string.v59_sk_grain_canvas,
        G.CHARCOAL to R.string.v59_sk_grain_charcoal, G.NOISE to R.string.v59_sk_grain_noise, G.DOTS to R.string.v59_sk_grain_dots,
        G.HATCH to R.string.v59_sk_grain_hatch, G.DRYBRUSH to R.string.v59_sk_grain_drybrush,
    ), st.grain, "grain") { g -> up { it.copy(grain = g) } }
    if (st.grain != G.NONE) {
        ChoiceRow(R.string.v59_sk_grain_moving, listOf(G.MOVING to R.string.v59_sk_grain_moving, G.PLANE to R.string.v59_sk_grain_plane,
            G.SCREEN to R.string.v59_sk_grain_screen), st.grainMode, "grain_mode") { m -> up { it.copy(grainMode = m) } }
        row(R.string.v59_sk_grain_scale, st.grainScale / 4f, 0.025f..1f, "grain_scale", true) { v -> up { it.copy(grainScale = v * 4f) } }
        row(R.string.v59_sk_grain_depth, st.grainDepth, 0f..1f, "grain_depth", true) { v -> up { it.copy(grainDepth = v) } }
    }
    Text(stringResource(R.string.v59_sk_sec_path), style = MaterialTheme.typography.titleSmall)
    ChoiceRow(R.string.v59_sk_stamp, listOf(S.NONE to R.string.v59_sk_grain_none, S.DOT to R.string.v59_sk_stamp_dot, S.LEAF to R.string.v59_sk_stamp_leaf,
        S.STAR to R.string.v59_sk_stamp_star), st.stamp, "stamp") { k -> up { it.copy(stamp = k) } }
    row(R.string.v59_sk_spacing, st.spacing / 3f, 0f..1f, "spacing", true) { v -> up { it.copy(spacing = v * 3f) } }
    if (st.stamp != S.NONE || st.spacing > 0f) {
        row(R.string.v59_sk_jitter_long, st.jitterLong, 0f..1f, "jitter_long", true) { v -> up { it.copy(jitterLong = v) } }
        row(R.string.v59_sk_stamp_rotation, st.stampRotation, 0f..1f, "stamp_rotation", true) { v -> up { it.copy(stampRotation = v) } }
    }
    Text(stringResource(R.string.v59_sk_sec_color), style = MaterialTheme.typography.titleSmall)
    row(R.string.v59_sk_tilt_color, st.tiltColor, 0f..1f, "tilt_color", true) { v -> up { it.copy(tiltColor = v) } }
    if (st.tiltColor > 0f) {
        Text(stringResource(R.string.v59_sk_second_color), style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(Icons.Filled.Tune, stringResource(R.string.v59_sk_second_auto), { up { it.copy(secondColor = 0) } }, selected = st.secondColor == 0,
                tag = "sketch3d_brush_second_auto")
            SECOND_COLORS.forEachIndexed { i, c ->
                Box(Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(c))
                    .border(if (st.secondColor == c) 3.dp else 1.dp, NeuTheme.colors.content, androidx.compose.foundation.shape.CircleShape)
                    .clickable { up { it.copy(secondColor = c) } }.testTag("sketch3d_brush_second_$i"))
            }
        }
    }
    Text(stringResource(R.string.v59_sk_sec_wet), style = MaterialTheme.typography.titleSmall)
    row(R.string.v59_sk_wet_edge, st.wetEdge, 0f..1f, "wet_edge", true) { v -> up { it.copy(wetEdge = v) } }
    row(R.string.v59_sk_burnt_edge, st.burntEdge, 0f..1f, "burnt_edge", true) { v -> up { it.copy(burntEdge = v) } }
    row(R.string.v59_sk_dilution, st.dilution, 0f..1f, "dilution", true) { v -> up { it.copy(dilution = v) } }
    row(R.string.v59_sk_load, st.load, 0f..1f, "load", true) { v -> up { it.copy(load = v) } }
    row(R.string.v59_sk_wet_jitter, st.wetJitter, 0f..1f, "wet_jitter", true) { v -> up { it.copy(wetJitter = v) } }
    ChoiceRow(R.string.v59_sk_sec_material, listOf(M.TOON to R.string.v59_sk_mat_toon, M.MATTE to R.string.v59_sk_mat_matte, M.SATIN to R.string.v59_sk_mat_satin,
        M.GLOSSY to R.string.v59_sk_mat_glossy, M.METAL to R.string.v59_sk_mat_metal), st.material, "material") { k -> up { it.copy(material = k) } }
    if (st.material != M.TOON) row(R.string.v59_sk_gloss, st.gloss, 0f..1f, "gloss", true) { v -> up { it.copy(gloss = v) } }
}

/** v59 C1.4 ikinci renk seçenekleri. */
private val SECOND_COLORS = listOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFE53935.toInt(), 0xFFFB8C00.toInt(), 0xFFFDD835.toInt(),
    0xFF43A047.toInt(), 0xFF1E88E5.toInt(), 0xFF8E24AA.toInt(), 0xFF6D4C41.toInt())

/** v58 B7 model boyama ayarları: parçayı doldur, yalnız seçili parçaya (B7.4), doku boyutu (B7.8). */
@Composable
private fun PaintSettings(vm: Sketch3DViewModel) {
    val fill by vm.paintFill.collectAsState()
    val only by vm.paintSelected.collectAsState()
    val size by vm.paintSize.collectAsState()
    Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.v58_sk_paint_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v58_sk_paint_fill), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            NeuSwitch(fill, vm::setPaintFill, Modifier.testTag("sketch3d_paint_fill"))
        }
        // v59 C1.12 lekeleyerek boya
        val smudge by vm.paintSmudge.collectAsState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v59_sk_paint_smudge), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            NeuSwitch(smudge, vm::setPaintSmudge, Modifier.testTag("sketch3d_paint_smudge"))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v58_sk_paint_selected), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            NeuSwitch(only, vm::setPaintSelected, Modifier.testTag("sketch3d_paint_selected"))
        }
        Text(stringResource(R.string.v58_sk_paint_texture), style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(512, 1024, 2048, 4096).filter { it <= com.karapp.drawguidance.ui.screens.model3d.Budget3D.paintMaxTexture }.forEach { s ->
                VideoChip("$s", { vm.setPaintSize(s) }, selected = size == s, tag = "sketch3d_paint_size_$s")
            }
        }
        PaintLayerSettings(vm)
    }
}

/**
 * v59 C5 boya katmanları ve kanalları: katman listesi (modelin dokusu ya da katman; görünürlük, örtücülük, birleştir,
 * sil), kanal (renk, pürüzlülük, metalik) ve gri değeri; 2B doku görünümü, fotoğraf yansıtma, doku ayarları.
 */
@Composable
private fun PaintLayerSettings(vm: Sketch3DViewModel) {
    val PL = com.karapp.drawguidance.content.model3d.PaintLayers3
    val layers by vm.paintLayers.collectAsState()
    val active by vm.paintLayer.collectAsState()
    val channel by vm.paintChannel.collectAsState()
    val value by vm.paintValue.collectAsState()
    val uv by vm.uvView.collectAsState()
    var photo by remember { mutableStateOf<com.karapp.drawguidance.content.model3d.Texture?>(null) }
    var adjust by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            photo = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { com.karapp.drawguidance.data.library.BitmapCodec.pixels(it) }
                        ?.let { (w, h, px) -> com.karapp.drawguidance.content.model3d.Texture(w, h, px) }
                }.getOrNull()
            }
        }
    }
    Text(stringResource(R.string.v59_sk_paint_layers), style = MaterialTheme.typography.labelMedium)
    Column(Modifier.testTag("sketch3d_paint_layers")) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { vm.setPaintLayer(null) }.padding(vertical = 2.dp).testTag("sketch3d_paint_layer_base")) {
            androidx.compose.material3.RadioButton(active == null, { vm.setPaintLayer(null) })
            Text(stringResource(R.string.v59_sk_paint_base), style = MaterialTheme.typography.bodyMedium)
        }
        layers.asReversed().forEach { l ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { vm.setPaintLayer(l.id) }.padding(vertical = 2.dp).testTag("sketch3d_paint_layer_${l.id}")) {
                androidx.compose.material3.RadioButton(active == l.id, { vm.setPaintLayer(l.id) })
                Text(l.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                NeuIconButton(if (l.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null, { vm.setPaintLayerVisible(l.id, !l.visible) }, size = 30.dp, modifier = Modifier.testTag("sketch3d_paint_layer_eye_${l.id}"))
                NeuIconButton(Icons.Filled.Delete, null, { vm.deletePaintLayer(l.id) }, size = 30.dp, modifier = Modifier.testTag("sketch3d_paint_layer_delete_${l.id}"))
            }
        }
        val cur = layers.firstOrNull { it.id == active }
        if (cur != null) {
            Text(stringResource(R.string.v58_sk_layer_opacity) + " · ${pct((cur.opacity * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
            NeuSlider(cur.opacity, { vm.setPaintLayerOpacity(cur.id, it) }, 0f..1f, modifier = Modifier.testTag("sketch3d_paint_layer_opacity"))
            VideoChip(stringResource(R.string.v59_sk_paint_merge), { vm.mergePaintLayer(cur.id) }, tag = "sketch3d_paint_layer_merge")
        }
        VideoChip("+ " + stringResource(R.string.v59_sk_paint_layer_add), { vm.addPaintLayer() }, tag = "sketch3d_paint_layer_add")
    }
    Text(stringResource(R.string.v59_sk_paint_channel), style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(PL.CHANNEL_COLOR to R.string.v59_sk_channel_color, PL.CHANNEL_ROUGH to R.string.v59_sk_channel_rough, PL.CHANNEL_METAL to R.string.v59_sk_channel_metal).forEach { (c, label) ->
            VideoChip(stringResource(label), { vm.setPaintChannel(c) }, selected = channel == c, tag = "sketch3d_paint_channel_$c")
        }
    }
    if (channel != PL.CHANNEL_COLOR) {
        Text(stringResource(R.string.v59_sk_channel_value) + " · ${pct((value * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
        NeuSlider(value, vm::setPaintValue, 0f..1f, modifier = Modifier.testTag("sketch3d_paint_value"))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.v59_sk_uv_view), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
        NeuSwitch(uv, vm::setUvView, Modifier.testTag("sketch3d_uv_view"))
    }
    // Alt alta: yatay kaydırmalı satırda ikinci düğme dar panelde görünmez kalabiliyordu
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        VideoChip(stringResource(R.string.v59_sk_project_photo), { runCatching { picker.launch("image/*") } }, tag = "sketch3d_project_photo")
        VideoChip(stringResource(R.string.v59_sk_texture_adjust), { adjust = true }, tag = "sketch3d_texture_adjust")
    }
    photo?.let { p -> ProjectPhotoDialog(vm, p) { photo = null } }
    if (adjust) TextureAdjustDialog(vm) { adjust = false }
}

/** v59 C5 fotoğraf yansıtma: yerleşim (yer, ölçek, döndürme, eğme, örtücülük) ve uygula. */
@Composable
internal fun ProjectPhotoDialog(vm: Sketch3DViewModel, photo: com.karapp.drawguidance.content.model3d.Texture, onDismiss: () -> Unit) {
    var place by remember { mutableStateOf(com.karapp.drawguidance.content.model3d.PaintLayers3.Placement()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.v59_sk_project_photo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("sketch3d_project_sheet")) {
                Text(stringResource(R.string.v59_sk_project_hint), style = MaterialTheme.typography.bodySmall)
                Label(stringResource(R.string.v59_sk_project_x))
                NeuSlider(place.cx, { place = place.copy(cx = it) }, 0f..1f)
                Label(stringResource(R.string.v59_sk_project_y))
                NeuSlider(place.cy, { place = place.copy(cy = it) }, 0f..1f)
                Label(stringResource(R.string.v59_sk_project_scale) + " · ${pct((place.scale * 100).toInt())}")
                NeuSlider(place.scale, { place = place.copy(scale = it) }, 0.1f..2f, modifier = Modifier.testTag("sketch3d_project_scale"))
                Label(stringResource(R.string.v59_sk_project_rotation) + " · ${place.rotation.toInt()}°")
                NeuSlider(place.rotation, { place = place.copy(rotation = it) }, -180f..180f)
                Label(stringResource(R.string.v59_sk_project_skew) + " · ${pct((place.skew * 100).toInt())}")
                NeuSlider(place.skew, { place = place.copy(skew = it) }, -1f..1f)
                Label(stringResource(R.string.v58_sk_layer_opacity) + " · ${pct((place.opacity * 100).toInt())}")
                NeuSlider(place.opacity, { place = place.copy(opacity = it) }, 0.05f..1f)
            }
        },
        confirmButton = { TextButton(onClick = { vm.projectPhoto(photo, place); onDismiss() }, modifier = Modifier.testTag("sketch3d_project_apply")) { Text(stringResource(R.string.v59_sk_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) } },
    )
}

/** v59 C5 doku ayarları: ton, doygunluk, açıklık; renk dengesi (orta tonlar); eğri (siyah, orta, beyaz). */
@Composable
internal fun TextureAdjustDialog(vm: Sketch3DViewModel, onDismiss: () -> Unit) {
    var a by remember { mutableStateOf(com.karapp.drawguidance.content.model3d.PaintLayers3.Adjust()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.v59_sk_texture_adjust)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()).testTag("sketch3d_adjust_sheet")) {
                Label(stringResource(R.string.v59_sk_adj_hue) + " · ${a.hue.toInt()}°")
                NeuSlider(a.hue, { a = a.copy(hue = it) }, -180f..180f, modifier = Modifier.testTag("sketch3d_adj_hue"))
                Label(stringResource(R.string.v59_sk_adj_saturation) + " · ${pct((a.saturation * 100).toInt())}")
                NeuSlider(a.saturation, { a = a.copy(saturation = it) }, -1f..1f)
                Label(stringResource(R.string.v59_sk_adj_lightness) + " · ${pct((a.lightness * 100).toInt())}")
                NeuSlider(a.lightness, { a = a.copy(lightness = it) }, -1f..1f)
                Label(stringResource(R.string.v59_sk_adj_balance))
                listOf(0 to "R", 1 to "G", 2 to "B").forEach { (ch, name) ->
                    Label("$name · ${pct((a.midtones[ch] * 100).toInt())}")
                    NeuSlider(a.midtones[ch], { v -> a = a.copy(midtones = a.midtones.copyOf().also { it[ch] = v }) }, -1f..1f)
                }
                Label(stringResource(R.string.v59_sk_adj_curve))
                Label(stringResource(R.string.v59_sk_adj_black) + " · ${pct((a.curveBlack * 100).toInt())}")
                NeuSlider(a.curveBlack, { a = a.copy(curveBlack = it) }, 0f..0.9f)
                Label(stringResource(R.string.v59_sk_adj_mid) + " · ${pct((a.curveMid * 100).toInt())}")
                NeuSlider(a.curveMid, { a = a.copy(curveMid = it) }, 0.1f..0.9f)
                Label(stringResource(R.string.v59_sk_adj_white) + " · ${pct((a.curveWhite * 100).toInt())}")
                NeuSlider(a.curveWhite, { a = a.copy(curveWhite = it) }, 0.1f..1f)
            }
        },
        confirmButton = { TextButton(onClick = { vm.adjustTexture(a); onDismiss() }, modifier = Modifier.testTag("sketch3d_adjust_apply")) { Text(stringResource(R.string.v59_sk_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) } },
    )
}

/**
 * v59 madde 6: uygulamaya gömülü örnek modeller (Ekle menüsünden): kategori çipleri ve modeller; dokununca model etkin
 * katmana eklenir.
 */
@Composable
internal fun SampleModelsDialog(vm: Sketch3DViewModel, onDismiss: () -> Unit) {
    val groups = remember { com.karapp.drawguidance.content.model3d.SampleModels3.categories() }
    var cat by rememberSaveable { mutableStateOf(groups.first().first) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.v59_sk_pack_models)) },
        text = {
            Column(Modifier.testTag("sketch3d_samples_sheet"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    groups.forEach { (c, _) ->
                        VideoChip(com.karapp.drawguidance.i18n.I18n.tr(c), { cat = c }, selected = c == cat, tag = "sketch3d_sample_cat_${groups.indexOfFirst { it.first == c }}")
                    }
                }
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    // v64 K13 formülden molekül ve kristal örgüsü
                    if (cat == com.karapp.drawguidance.content.model3d.Catalog3D.CHEMISTRY) com.karapp.drawguidance.ui.screens.model3d.Chem3DPanel(null, { vm.importCatalogModel(it.id); onDismiss() })
                    groups.firstOrNull { it.first == cat }?.second.orEmpty().forEach { item ->
                        TextButton(
                            onClick = { vm.importCatalogModel(item.id); onDismiss() },
                            modifier = Modifier.fillMaxWidth().testTag("sketch3d_sample_${item.id}"),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(com.karapp.drawguidance.i18n.I18n.tr(item.name), style = MaterialTheme.typography.bodyLarge)
                                Text(com.karapp.drawguidance.i18n.I18n.tr(item.description), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/**
 * v59 C5 2B doku görünümü: boyanan kanalın dokusu, yüzlerin doku koordinatı çizgileri ve modelin küçük canlı görünümü.
 * Doku üstünde sürükleme doğrudan dokuya boyar.
 */
@Composable
private fun UvTexturePanel(vm: Sketch3DViewModel, modifier: Modifier) {
    val tick by vm.renderTick.collectAsState()
    val model by vm.model.collectAsState()
    val channel by vm.paintChannel.collectAsState()
    val brushSize by vm.size.collectAsState()
    val preview = remember(model, tick, channel) { vm.uvPreview() }
    val image = remember(preview?.first) {
        preview?.first?.let { t -> android.graphics.Bitmap.createBitmap(t.px, t.w, t.h, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap() }
    }
    val mini = remember(model, tick) { vm.miniPreview(160)?.let { android.graphics.Bitmap.createBitmap(it, 160, 160, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap() } }
    FloatingCard(modifier.width(260.dp).testTag("sketch3d_uv_panel")) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.v59_sk_uv_view), style = MaterialTheme.typography.labelMedium)
            val stroke = remember { androidx.compose.runtime.mutableStateListOf<Float>() }
            androidx.compose.foundation.Canvas(
                Modifier.size(240.dp).background(Color(0xFFEFEFEF)).testTag("sketch3d_uv_canvas")
                    .pointerInput(vm) {
                        detectDragGestures(
                            onDragStart = { o -> stroke.clear(); stroke += o.x / size.width; stroke += o.y / size.height },
                            onDrag = { c, _ -> stroke += c.position.x / size.width; stroke += c.position.y / size.height },
                            onDragEnd = {
                                val t = vm.uvPreview()?.first
                                val k = (t?.w ?: 512) / 240f
                                vm.paintUv(stroke.toFloatArray(), (vm.size.value * k / 2f).coerceAtLeast(1f))
                                stroke.clear()
                            },
                        )
                    }
                    .pointerInput(vm) { detectTapGestures { o -> val t = vm.uvPreview()?.first; vm.paintUv(floatArrayOf(o.x / size.width, o.y / size.height), (vm.size.value * ((t?.w ?: 512) / 240f) / 2f).coerceAtLeast(1f)) } },
            ) {
                image?.let { drawImage(it, dstSize = androidx.compose.ui.unit.IntSize(this.size.width.toInt(), this.size.height.toInt()), filterQuality = androidx.compose.ui.graphics.FilterQuality.Low) }
                // Doku koordinatı çizgileri
                val part = preview?.second
                val uvs = part?.mesh?.uvs
                if (part != null && uvs != null) {
                    for ((f, face) in part.mesh.faces.withIndex()) {
                        val uv = uvs.getOrNull(f) ?: continue
                        for (k in face.indices) {
                            val a = k; val b = (k + 1) % face.size
                            drawLine(Color(0x99263238), Offset(uv[2 * a] * this.size.width, uv[2 * a + 1] * this.size.height), Offset(uv[2 * b] * this.size.width, uv[2 * b + 1] * this.size.height), 1f)
                        }
                    }
                }
                if (stroke.size >= 4) for (i in 1 until stroke.size / 2) drawLine(Color.Red.copy(alpha = 0.5f), Offset(stroke[2 * i - 2] * this.size.width, stroke[2 * i - 1] * this.size.height), Offset(stroke[2 * i] * this.size.width, stroke[2 * i + 1] * this.size.height), brushSize / 2f)
            }
            mini?.let { androidx.compose.foundation.Image(it, null, Modifier.size(120.dp).testTag("sketch3d_uv_mini")) }
        }
    }
}

/** v58 B4 kılavuzlar: simetri (kapalı, X/Y/Z, dörtlü, dairesel N, aynalı) ve etkin katmanın yaslaması (ızgara, izometrik). */
@Composable
private fun GuideSettings(vm: Sketch3DViewModel) {
    val sym by vm.symmetry.collectAsState()
    val assist by vm.assist.collectAsState()
    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()).testTag("sketch3d_guide_settings"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.v58_sk_symmetry), style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val S = com.karapp.drawguidance.content.model3d.Symmetry3
            listOf(
                S.NONE to stringResource(R.string.v58_sk_off), S.MIRROR_X to "X", S.MIRROR_Y to "Y", S.MIRROR_Z to "Z",
                S.QUAD to stringResource(R.string.v58_sk_sym_quad), S.RADIAL to stringResource(R.string.v58_sk_sym_radial),
            ).forEach { (k, label) ->
                Pill(Icons.Filled.Flip, label, { vm.setSymmetry(k) }, selected = sym.kind == k, tag = "sketch3d_sym_$k")
            }
        }
        if (sym.kind == com.karapp.drawguidance.content.model3d.Symmetry3.RADIAL) {
            Text(stringResource(R.string.v58_sk_sym_count) + " · ${sym.count}", style = MaterialTheme.typography.labelMedium)
            NeuSlider(sym.count.toFloat(), { vm.setSymmetry(sym.kind, count = it.toInt()) }, 2f..12f, modifier = Modifier.testTag("sketch3d_sym_count"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.v58_sk_sym_mirrored), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(sym.mirrored, { vm.setSymmetry(sym.kind, mirrored = it) }, modifier = Modifier.testTag("sketch3d_sym_mirrored"))
            }
            // v59 C3 dairesel simetrinin ekseni
            Text(stringResource(R.string.v59_sk_sym_axis), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "X", 1 to "Y", 2 to "Z").forEach { (a, label) ->
                    VideoChip(label, { vm.setSymmetryAxis(a) }, selected = sym.axis == a, tag = "sketch3d_sym_axis_$a")
                }
            }
        }
        if (sym.active) {
            // v59 C3 simetri merkezini taşıma
            val picking by vm.pickingCenter.collectAsState()
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VideoChip(stringResource(R.string.v59_sk_sym_center_pick), { vm.setPickingCenter(!picking) }, selected = picking, tag = "sketch3d_sym_center_pick")
                VideoChip(stringResource(R.string.v59_sk_sym_center_reset), { vm.resetSymmetryCenter() }, tag = "sketch3d_sym_center_reset")
            }
        }
        Text(stringResource(R.string.v58_sk_assist), style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val A = com.karapp.drawguidance.content.model3d.Assist3
            listOf(A.OFF to R.string.v58_sk_off, A.GRID to R.string.v58_sk_assist_grid, A.ISO to R.string.v58_sk_assist_iso).forEach { (k, label) ->
                Pill(Icons.Filled.GridOn, stringResource(label), { vm.setAssist(k) }, selected = assist == k, tag = "sketch3d_assist_$k")
            }
        }
        Text(stringResource(R.string.v58_sk_assist_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        if (assist != com.karapp.drawguidance.content.model3d.Assist3.OFF) GridLookSettings(vm)
        // v59 C3 ufuk çizgisi
        val horizon by vm.horizon.collectAsState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v59_sk_horizon), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(horizon, { vm.setHorizon(it) }, modifier = Modifier.testTag("sketch3d_horizon"))
        }
        // v58 B6.4 yüzeye çiz (her fırça cisimlerin eğri yüzeyine)
        val surface by vm.surfaceDraw.collectAsState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v58_sk_surface_draw), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(surface, { vm.setSurfaceDraw(it) }, modifier = Modifier.testTag("sketch3d_surface_draw"))
        }
    }
}

/** v59 C3 ekrandaki ızgara çizgileri: göster, aralık, renk, örtücülük, kalınlık. */
@Composable
private fun GridLookSettings(vm: Sketch3DViewModel) {
    val st by vm.guideStyle.collectAsState()
    val visible by vm.guideVisible.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.v59_sk_grid_show), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(visible, { vm.setGuideVisible(it) }, modifier = Modifier.testTag("sketch3d_grid_show"))
    }
    if (!visible) return
    Text(stringResource(R.string.v59_sk_grid_spacing) + " · " + "%.2f".format(st.spacing), style = MaterialTheme.typography.labelMedium)
    NeuSlider(st.spacing, { vm.setGuideStyle(st.copy(spacing = it)) }, 0.05f..1f, modifier = Modifier.testTag("sketch3d_grid_spacing"))
    Text(stringResource(R.string.v59_sk_grid_opacity) + " · ${pct((st.opacity * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
    NeuSlider(st.opacity, { vm.setGuideStyle(st.copy(opacity = it)) }, 0.05f..1f, modifier = Modifier.testTag("sketch3d_grid_opacity"))
    Text(stringResource(R.string.v59_sk_grid_width) + " · " + "%.1f".format(st.width), style = MaterialTheme.typography.labelMedium)
    NeuSlider(st.width, { vm.setGuideStyle(st.copy(width = it)) }, 0.5f..4f, modifier = Modifier.testTag("sketch3d_grid_width"))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GRID_COLORS.forEachIndexed { i, c ->
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                    .border(if (st.color == c) 3.dp else 1.dp, if (st.color == c) NeuTheme.colors.accent else Color.Gray, CircleShape)
                    .clickable { vm.setGuideStyle(st.copy(color = c)) }.testTag("sketch3d_grid_color_$i"),
            )
        }
    }
}

private val GRID_COLORS = intArrayOf(0xFF4A90E2.toInt(), 0xFF757575.toInt(), 0xFF000000.toInt(), 0xFFE53935.toInt(), 0xFF43A047.toInt(), 0xFFFFFFFF.toInt())

/** Çiz modunun seçenek satırı: renk paleti ya da kalınlık/saydamlık kaydırıcıları; köşede kapatma. */
@Composable
private fun DrawOptions(vm: Sketch3DViewModel, option: String, onClose: () -> Unit) {
    val color by vm.color.collectAsState()
    val size by vm.size.collectAsState()
    val opacity by vm.opacity.collectAsState()
    val selection by vm.selection.collectAsState()
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).testTag("sketch3d_draw_option_$option"), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (option == "color") {
                ColorRow(color) { c -> vm.setColor(c); if (selection.isNotEmpty()) vm.colorSelected(c) }
            } else if (option == "brush") {
                BrushSettings(vm)
            } else if (option == "guide") {
                GuideSettings(vm)
            } else if (option == "paint") {
                PaintSettings(vm)
            } else {
                Text(stringResource(R.string.sk3_size) + " · ${size.toInt()}", style = MaterialTheme.typography.labelMedium)
                NeuSlider(size, vm::setSize, 1f..80f)
                Text(stringResource(R.string.sk3_opacity) + " · ${pct((opacity * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
                NeuSlider(opacity, vm::setOpacity, 0.05f..1f)
            }
        }
        NeuIconButton(Icons.Filled.Close, stringResource(R.string.close), onClose, size = 30.dp, modifier = Modifier.testTag("sketch3d_draw_option_close"))
    }
}

@Composable
private fun DrawTools(vm: Sketch3DViewModel, option: String?, onOption: (String) -> Unit) {
    val tool by vm.tool.collectAsState()
    val brush by vm.brush.collectAsState()
    val color by vm.color.collectAsState()
    val pen = tool == SketchTool.PEN
    val style by vm.brushStyle.collectAsState()
    GroupLabel(Icons.Filled.Brush, stringResource(R.string.v56_sk_grp_brush))
    // v59 madde 7: fırçalar kategorilere ayrıldı (Kalemler, Mürekkep, Boya, Kuru boya, Efekt; kişisel fırçalar ayrı);
    // her fırça ucunu temsil eden küçük, saydam zeminli simgeyle
    val personalId by vm.personalId.collectAsState()
    val personal by vm.personal.collectAsState()
    var category by rememberSaveable { mutableStateOf(if (personalId != null) PERSONAL_CATEGORY else com.karapp.drawguidance.content.model3d.BrushCategories3.of(style.preset).id) }
    BrushCategoryChips(category, personal.isNotEmpty()) { category = it }
    if (category == PERSONAL_CATEGORY) {
        personal.forEach { b ->
            GlyphPill(com.karapp.drawguidance.content.model3d.TipGlyphs.forStyle3(b.style), b.name, { vm.setPersonal(b.id) },
                selected = pen && personalId == b.id, tag = "sketch3d_brush_personal_${b.id}")
        }
    } else {
        val ids = com.karapp.drawguidance.content.model3d.BrushCategories3.ALL.firstOrNull { it.id == category }?.presets.orEmpty()
        BRUSH_PRESETS.filter { it.first in ids }.sortedBy { ids.indexOf(it.first) }.forEach { (id, label, _) ->
            GlyphPill(presetGlyph(id), stringResource(label), { vm.setPreset(id) }, selected = pen && personalId == null && style.preset == id, tag = "sketch3d_brush_$id")
        }
    }
    Pill(Icons.Filled.Tune, stringResource(R.string.v58_sk_brush_settings), { onOption("brush") }, selected = option == "brush", tag = "sketch3d_opt_brush")
    // v58 B4 çizim kılavuzları: simetri ve yaslama
    val sym by vm.symmetry.collectAsState()
    val assist by vm.assist.collectAsState()
    Pill(Icons.Filled.GridOn, stringResource(R.string.v58_sk_guides), { onOption("guide") }, selected = option == "guide" || sym.active || assist != 0, tag = "sketch3d_opt_guide")
    GroupLabel(Icons.Filled.FormatColorFill, stringResource(R.string.v56_sk_grp_paint))
    Pill(Icons.Filled.FormatColorFill, stringResource(R.string.sk3_fill), { vm.setTool(SketchTool.FILL) }, selected = tool == SketchTool.FILL, tag = "sketch3d_fill")
    Pill(Icons.Filled.AutoFixNormal, stringResource(R.string.sk3_eraser), { vm.setTool(SketchTool.ERASER) }, selected = tool == SketchTool.ERASER, tag = "sketch3d_eraser")
    // v59 C1.12 leke
    Pill(Icons.Filled.Gesture, stringResource(R.string.v59_sk_smudge), { vm.setTool(SketchTool.SMUDGE) }, selected = tool == SketchTool.SMUDGE, tag = "sketch3d_smudge")
    // v58 B7.3 modelin yüzeyine boyama ve ayarları
    Pill(Icons.Filled.FormatPaint, stringResource(R.string.v58_sk_paint_model), { vm.setTool(SketchTool.PAINT) }, selected = tool == SketchTool.PAINT, tag = "sketch3d_paint")
    Pill(Icons.Filled.Tune, stringResource(R.string.v58_sk_paint_settings), { onOption("paint") }, selected = option == "paint", tag = "sketch3d_opt_paint")
    Pill(Icons.Filled.Delete, stringResource(R.string.sk3_clear), vm::clearDrawings, danger = true)
    GroupLabel(Icons.Filled.Tune, stringResource(R.string.sk3_props))
    Pill(Icons.Filled.Circle, stringResource(R.string.sk3_color), { onOption("color") }, selected = option == "color", tag = "sketch3d_opt_color", iconTint = Color(color))
    Pill(Icons.Filled.LineWeight, stringResource(R.string.sk3_size), { onOption("size") }, selected = option == "size", tag = "sketch3d_opt_size")
}

@Composable
private fun PlaneTools(vm: Sketch3DViewModel) {
    val plane by vm.plane.collectAsState()
    GroupLabel(Icons.Filled.ViewInAr, stringResource(R.string.v56_sk_grp_plane_preset))
    Pill(Icons.Filled.ViewInAr, stringResource(R.string.sk3_plane_front), { vm.setPlanePreset(PlaneSnap.Preset.FRONT) }, selected = plane.id == "front", tag = "sketch3d_plane_front")
    Pill(Icons.Filled.ViewInAr, stringResource(R.string.sk3_plane_side), { vm.setPlanePreset(PlaneSnap.Preset.SIDE) }, selected = plane.id == "side", tag = "sketch3d_plane_side")
    Pill(Icons.Filled.ViewInAr, stringResource(R.string.sk3_plane_top), { vm.setPlanePreset(PlaneSnap.Preset.TOP) }, selected = plane.id == "top", tag = "sketch3d_plane_top")
    Pill(Icons.Filled.CenterFocusStrong, stringResource(R.string.sk3_plane_camera), { vm.setPlanePreset(PlaneSnap.Preset.CAMERA) }, selected = plane.id == "camera", tag = "sketch3d_plane_camera")
    GroupLabel(Icons.Filled._3dRotation, stringResource(R.string.v56_sk_grp_plane_rotate))
    Pill(Icons.Filled._3dRotation, stringResource(R.string.sk3_tilt_fwd), { vm.rotatePlane(0, PlaneSnap.STEP_DEG) }, tag = "sketch3d_plane_tilt")
    Pill(Icons.Filled._3dRotation, stringResource(R.string.sk3_turn_side), { vm.rotatePlane(1, PlaneSnap.STEP_DEG) }, tag = "sketch3d_plane_turn")
    Pill(Icons.Filled.RotateRight, stringResource(R.string.sk3_spin), { vm.rotatePlane(2, PlaneSnap.STEP_DEG) }, tag = "sketch3d_plane_spin")
}

@Composable
private fun SelectTools(vm: Sketch3DViewModel) {
    val xf by vm.xform.collectAsState()
    val axis by vm.axis.collectAsState()
    val sel by vm.selection.collectAsState()
    GroupLabel(Icons.Filled.OpenWith, stringResource(R.string.v56_sk_grp_transform))
    Pill(Icons.Filled.OpenWith, stringResource(R.string.sk3_xf_move), { vm.setXform(SketchXform.MOVE) }, selected = xf == SketchXform.MOVE, tag = "sketch3d_xf_move")
    Pill(Icons.Filled.RotateRight, stringResource(R.string.sk3_xf_rotate), { vm.setXform(SketchXform.ROTATE) }, selected = xf == SketchXform.ROTATE, tag = "sketch3d_xf_rotate")
    Pill(Icons.Filled.ZoomOutMap, stringResource(R.string.sk3_xf_scale), { vm.setXform(SketchXform.SCALE) }, selected = xf == SketchXform.SCALE, tag = "sketch3d_xf_scale")
    if (xf == SketchXform.ROTATE) {
        listOf("X", "Y", "Z").forEachIndexed { i, n -> Pill(Icons.Filled._3dRotation, n, { vm.setAxis(i) }, selected = axis == i) }
        Pill(Icons.Filled.RotateRight, stringResource(R.string.sk3_snap), { vm.rotateSelected(PlaneSnap.STEP_DEG) }, enabled = sel.isNotEmpty(), tag = "sketch3d_rotate_step")
    }
    GroupLabel(Icons.Filled.Edit, stringResource(R.string.v56_sk_grp_edit))
    Pill(Icons.Filled.SelectAll, stringResource(R.string.sk3_select_all), vm::selectAll)
    Pill(Icons.Filled.ContentCopy, stringResource(R.string.sk3_duplicate), vm::duplicateSelected, enabled = sel.isNotEmpty(), tag = "sketch3d_duplicate")
    Pill(Icons.Filled.Flip, stringResource(R.string.sk3_flip), vm::flipSelected, enabled = sel.isNotEmpty())
    Pill(Icons.Filled.Delete, stringResource(R.string.sk3_delete), vm::deleteSelected, enabled = sel.isNotEmpty(), danger = true, tag = "sketch3d_delete")
    GroupLabel(Icons.Filled.AutoAwesome, stringResource(R.string.v56_sk_grp_material))
    val model by vm.model.collectAsState()
    val selParts = model?.parts?.filter { it.id in sel }.orEmpty()
    val glowing = selParts.isNotEmpty() && selParts.all { it.material.kind == com.karapp.drawguidance.content.model3d.MaterialKind.GLOW }
    Pill(
        Icons.Filled.AutoAwesome, stringResource(R.string.sk3_glow),
        { vm.materialSelected(if (glowing) com.karapp.drawguidance.content.model3d.MaterialKind.PLASTIC else com.karapp.drawguidance.content.model3d.MaterialKind.GLOW) },
        enabled = selParts.isNotEmpty(), selected = glowing, tag = "sketch3d_glow",
    )
    Pill(Icons.Filled.VerticalAlignBottom, stringResource(R.string.sk3_ground), vm::dropSelectedToGround, enabled = sel.isNotEmpty())
}

@Composable
private fun AddTools(vm: Sketch3DViewModel) {
    // v59 madde 6: gömülü örnek modeller Ekle menüsünde
    var samples by rememberSaveable { mutableStateOf(false) }
    Pill(Icons.Filled.ViewInAr, stringResource(R.string.v59_sk_pack_models), { samples = true }, tag = "sketch3d_add_samples")
    if (samples) SampleModelsDialog(vm) { samples = false }
    listOf(
        PrimitiveKind.CUBE to R.string.sk3_cube, PrimitiveKind.CYLINDER to R.string.sk3_cylinder, PrimitiveKind.SPHERE to R.string.sk3_sphere,
        PrimitiveKind.CONE to R.string.sk3_cone, PrimitiveKind.TORUS to R.string.shape_annulus, PrimitiveKind.PLANE to R.string.sk3_slab,
    ).forEach { (k, label) -> Pill(Icons.Filled.AddBox, stringResource(label), { vm.addPrimitive(k) }, tag = "sketch3d_add_${k.name.lowercase()}") }
}

@Composable
private fun ViewTools(vm: Sketch3DViewModel, option: String?, onOption: (String) -> Unit) {
    val model by vm.model.collectAsState()
    val scene = model?.scene ?: return
    val cam = model?.camera ?: return
    val style by vm.style.collectAsState()
    GroupLabel(Icons.Filled.AutoAwesome, stringResource(R.string.v56_sk_grp_style))
    listOf(
        com.karapp.drawguidance.content.model3d.RenderStyle.SOFT to R.string.sk3_style_soft,
        com.karapp.drawguidance.content.model3d.RenderStyle.TOON to R.string.sk3_style_toon,
        com.karapp.drawguidance.content.model3d.RenderStyle.LINES to R.string.sk3_style_lines,
    ).forEach { (st, label) ->
        val ic = when (st) { com.karapp.drawguidance.content.model3d.RenderStyle.SOFT -> Icons.Filled.BlurOn; com.karapp.drawguidance.content.model3d.RenderStyle.TOON -> Icons.Filled.Contrast; else -> Icons.Filled.Gesture }
        Pill(ic, stringResource(label), { vm.setStyle(st) }, selected = style == st, tag = "sketch3d_style_$st")
    }
    GroupLabel(Icons.Filled.WbSunny, stringResource(R.string.v56_sk_grp_light))
    Pill(Icons.Filled.WbSunny, stringResource(R.string.v58_sk_light_studio), { onOption("light") }, selected = option == "light", tag = "sketch3d_light")
    Pill(Icons.Filled.Tonality, stringResource(R.string.sk3_shadow), { vm.setScene(scene.copy(shadow = !scene.shadow)) }, selected = scene.shadow, tag = "sketch3d_shadow")
    Pill(Icons.Filled.LightMode, stringResource(R.string.sk3_ambient), { vm.setScene(scene.copy(light = scene.light.copy(ambient = if (scene.light.ambient > 0.3f) 0.15f else 0.38f))) }, selected = scene.light.ambient > 0.3f)
    Pill(Icons.Filled.GridOn, stringResource(R.string.sk3_grid), { vm.setScene(scene.copy(ground = !scene.ground)) }, selected = scene.ground)
    GroupLabel(Icons.Filled.CenterFocusStrong, stringResource(R.string.v56_sk_grp_camera))
    Pill(Icons.Filled.ViewInAr, stringResource(R.string.sk3_iso), { vm.presetView(0) })
    Pill(Icons.Filled.CropPortrait, stringResource(R.string.sk3_plane_front), { vm.presetView(1) })
    Pill(Icons.Filled.ViewSidebar, stringResource(R.string.sk3_plane_side), { vm.presetView(2) })
    Pill(Icons.Filled.Visibility, stringResource(R.string.sk3_plane_top), { vm.presetView(3) })
    Pill(Icons.Filled.Architecture, stringResource(R.string.sk3_perspective), { vm.setPerspective(if (cam.persp > 0.05f) 0f else 0.35f) }, selected = cam.persp > 0.05f)
    GroupLabel(Icons.Filled.GridOn, stringResource(R.string.v56_sk_grp_background))
    // v59 madde 4: arka plan için de renk seçici
    CustomColorButton(scene.background, com.karapp.drawguidance.content.model3d.Sketch3Setup.BACKGROUNDS, { c -> vm.setScene(scene.copy(background = c)) }, "sketch3d_bg_custom")
    com.karapp.drawguidance.content.model3d.Sketch3Setup.BACKGROUNDS.forEach { bg ->
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(Color(bg))
                .border(if (scene.background == bg) 3.dp else 1.dp, if (scene.background == bg) NeuTheme.colors.accent else NeuTheme.colors.contentMuted.copy(alpha = 0.4f), CircleShape)
                .clickable { vm.setScene(scene.copy(background = bg)) }
                .semantics { contentDescription = "bg" },
        )
    }
}

/** v58 B6.1 görünüm modunun seçenek alanı (ışık stüdyosu); köşede kapatma. */
@Composable
private fun ViewOptions(vm: Sketch3DViewModel, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).testTag("sketch3d_light_studio"), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) { LightStudio(vm) }
        NeuIconButton(Icons.Filled.Close, stringResource(R.string.close), onClose, size = 30.dp)
    }
}

/** v58 B6.1 hazır ortamların kimlikleri ve adları. */
private val LIGHT_PRESETS = listOf(
    "daylight" to R.string.v58_sk_preset_daylight, "sunset" to R.string.v58_sk_preset_sunset, "night" to R.string.v58_sk_preset_night,
    "studio" to R.string.v58_sk_preset_studio, "overcast" to R.string.v58_sk_preset_overcast, "indoor" to R.string.v58_sk_preset_indoor,
    // v59 C4 beş yeni ortam
    "golden" to R.string.v59_sk_preset_golden, "moonlight" to R.string.v59_sk_preset_moonlight, "neon" to R.string.v59_sk_preset_neon,
    "rim" to R.string.v59_sk_preset_rim, "candle" to R.string.v59_sk_preset_candle,
)

/**
 * v58 B6.1 ışık stüdyosu: hazır ortamlar; ana ışık ve en çok üç ek ışık (seç, ekle, sil); ışık yerleştirme alanı
 * (sürükleyerek yön ve yükseklik); yön, yükseklik, şiddet, renk tonu, doygunluk; ana ışıkta ortam ışığı; pozlama.
 */
@Composable
private fun LightStudio(vm: Sketch3DViewModel) {
    val model by vm.model.collectAsState()
    val scene = model?.scene ?: return
    var sel by remember { mutableStateOf(0) }
    val count = 1 + scene.lights.size
    if (sel >= count) sel = 0
    val light = (if (sel == 0) scene.light else scene.lights[sel - 1])
    val (hue, sat) = com.karapp.drawguidance.content.model3d.Lighting3.hueSat(light.color)
    Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.v58_sk_light_presets), style = MaterialTheme.typography.labelMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LIGHT_PRESETS.forEach { (id, label) -> VideoChip(stringResource(label), { vm.applyLightPreset(id) }, tag = "sketch3d_light_preset_$id") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until count) {
                VideoChip(if (i == 0) stringResource(R.string.v58_sk_light_key) else stringResource(R.string.v58_sk_light_n, i + 1), { sel = i }, selected = sel == i, tag = "sketch3d_light_$i")
            }
            if (count <= com.karapp.drawguidance.content.model3d.Lighting3.MAX_EXTRA) {
                VideoChip("+ " + stringResource(R.string.v58_sk_light_add), { val i = vm.addLight(); if (i > 0) sel = i }, tag = "sketch3d_light_add")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            LightPad(scene, sel, Modifier.size(116.dp)) { yaw, pitch -> vm.updateLight(sel) { it.copy(yaw = yaw, pitch = pitch) } }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sk3_light_dir) + " · ${light.yaw.toInt()}°", style = MaterialTheme.typography.labelMedium)
                NeuSlider(light.yaw, { v -> vm.updateLight(sel) { it.copy(yaw = v) } }, 0f..360f, modifier = Modifier.testTag("sketch3d_light_yaw"))
                Text(stringResource(R.string.sk3_light_height) + " · ${light.pitch.toInt()}°", style = MaterialTheme.typography.labelMedium)
                NeuSlider(light.pitch, { v -> vm.updateLight(sel) { it.copy(pitch = v) } }, 5f..89f)
            }
        }
        Text(stringResource(R.string.v58_sk_light_pad_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
        Text(stringResource(R.string.v58_sk_light_intensity) + " · ${pct((light.intensity * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
        NeuSlider(light.intensity, { v -> vm.updateLight(sel) { it.copy(intensity = v) } }, 0f..2f, modifier = Modifier.testTag("sketch3d_light_intensity"))
        Text(stringResource(R.string.v58_sk_light_hue) + " · ${hue.toInt()}°", style = MaterialTheme.typography.labelMedium)
        NeuSlider(hue, { v -> vm.updateLight(sel) { it.copy(color = com.karapp.drawguidance.content.model3d.Lighting3.color(v, sat)) } }, 0f..359f)
        Text(stringResource(R.string.v58_sk_light_sat) + " · ${pct((sat * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
        NeuSlider(sat, { v -> vm.updateLight(sel) { it.copy(color = com.karapp.drawguidance.content.model3d.Lighting3.color(hue, v)) } }, 0f..1f, modifier = Modifier.testTag("sketch3d_light_sat"))
        if (sel == 0) {
            Text(stringResource(R.string.sk3_ambient) + " · ${pct((light.ambient * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
            NeuSlider(light.ambient, { v -> vm.updateLight(0) { it.copy(ambient = v) } }, 0f..0.9f)
        } else {
            VideoChip(stringResource(R.string.v58_sk_light_remove), { vm.removeLight(sel); sel = 0 }, tag = "sketch3d_light_remove")
        }
        Text(stringResource(R.string.v58_sk_exposure) + " · ${pct((scene.exposure * 100).toInt())}", style = MaterialTheme.typography.labelMedium)
        NeuSlider(scene.exposure, vm::setExposure, 0.3f..2f, modifier = Modifier.testTag("sketch3d_exposure"))
        // v59 C4 model ızgaralı zeminde
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.v59_sk_floor_grid), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            NeuSwitch(scene.floorGrid, vm::setFloorGrid, Modifier.testTag("sketch3d_floor_grid"))
        }
    }
}

/**
 * v58 B6.1 ışık yerleştirme alanı: yukarıdan bakış; ortası tepe (90°), kenarı ufuk. Işıklar renkli noktalar; seçili
 * ışık sürüklenince yönü (açı) ve yüksekliği (merkeze uzaklık) değişir.
 */
@Composable
private fun LightPad(scene: SceneSettings, selected: Int, modifier: Modifier, onMove: (Float, Float) -> Unit) {
    val colors = NeuTheme.colors
    val lights = listOf(scene.light) + scene.lights
    fun place(o: Offset, size: androidx.compose.ui.unit.IntSize) {
        val r = minOf(size.width, size.height) / 2f
        val dx = o.x - size.width / 2f; val dy = o.y - size.height / 2f
        val d = (kotlin.math.hypot(dx, dy) / r).coerceIn(0f, 1f)
        val yaw = ((Math.toDegrees(kotlin.math.atan2(dx, dy).toDouble()).toFloat() % 360f) + 360f) % 360f
        onMove(yaw, (90f - d * 85f).coerceIn(5f, 89f))
    }
    androidx.compose.foundation.Canvas(
        modifier.testTag("sketch3d_light_pad")
            .pointerInput(selected) { detectTapGestures { place(it, size) } }
            .pointerInput(selected) { detectDragGestures { change, _ -> place(change.position, size) } },
    ) {
        val r = size.minDimension / 2f
        val c = center
        drawCircle(colors.contentMuted.copy(alpha = 0.12f), r, c)
        drawCircle(colors.contentMuted.copy(alpha = 0.35f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
        drawCircle(colors.contentMuted.copy(alpha = 0.25f), r / 2f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
        lights.forEachIndexed { i, l ->
            val d = (90f - l.pitch) / 85f * r
            val a = Math.toRadians(l.yaw.toDouble())
            val p = Offset(c.x + (kotlin.math.sin(a) * d).toFloat(), c.y + (kotlin.math.cos(a) * d).toFloat())
            val dot = if (i == selected) 8.dp.toPx() else 5.dp.toPx()
            drawCircle(Color(l.color or (0xFF shl 24)), dot, p)
            drawCircle(if (i == selected) colors.accent else colors.content.copy(alpha = 0.6f), dot, p,
                style = androidx.compose.ui.graphics.drawscope.Stroke(if (i == selected) 2.5.dp.toPx() else 1.dp.toPx()))
        }
    }
}

// --------------------------------------------------------------------------------------------------- tuvale ekle / video

/** v56 aşama 12 "Tuvale ekle": hedef tuval seçimi (çocuk tuvalleri hariç, en son değişen önce). */
@Composable
private fun CanvasPickDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val repo = org.koin.compose.koinInject<com.karapp.drawguidance.data.repository.CanvasRepository>()
    val canvases by remember(repo) { repo.observeCanvases() }.collectAsState(initial = null)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.sk3_pick_canvas)) },
        text = {
            val list = canvases?.filter { it.kind != com.karapp.drawguidance.data.model.CanvasKind.KIDS }?.sortedByDescending { it.updatedAt }
            when {
                list == null -> Text(stringResource(R.string.loading_model))
                list.isEmpty() -> Text(stringResource(R.string.sk3_no_canvas))
                else -> Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()).testTag("sketch3d_canvas_list")) {
                    list.forEach { c ->
                        Text(
                            c.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clip(NeuPillShape).clickable { onPick(c.localId) }.padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("sketch3d_canvas_${c.localId}"),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) } },
    )
}

private const val INTRO_KEY = "intro_seen_v56"

/** v56 aşama 14 3B Çizim tanıtımı: dört sayfa (Çiz, Düzlem, Seç ve Ekle, Görünüm); bir kez gösterilir, menüden açılır. */
@Composable
private fun IntroDialog(onDone: () -> Unit) {
    val pages = listOf(
        Icons.Filled.Create to R.string.sk3_intro_draw, Icons.Filled.GridOn to R.string.sk3_intro_plane,
        Icons.Filled.AddBox to R.string.sk3_intro_shape, Icons.Filled.WbSunny to R.string.sk3_intro_view,
    )
    var page by remember { mutableStateOf(0) }
    val last = page == pages.lastIndex
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = NeuTheme.colors.background,
        icon = { Icon(pages[page].first, null, tint = NeuTheme.colors.accent) },
        title = { Text(stringResource(R.string.sk3_intro_title)) },
        text = {
            Column(Modifier.testTag("sketch3d_intro")) {
                Text(stringResource(pages[page].second), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    pages.indices.forEach { i ->
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (i == page) NeuTheme.colors.accent else NeuTheme.colors.contentMuted.copy(alpha = 0.35f)))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (last) onDone() else page++ }, modifier = Modifier.testTag("sketch3d_intro_next")) {
                Text(stringResource(if (last) R.string.sk3_intro_done else R.string.sk3_intro_next))
            }
        },
        dismissButton = { if (!last) TextButton(onClick = onDone) { Text(stringResource(R.string.close)) } },
    )
}

/** v56 aşama 13 dönen video: biçim (MP4 1080p / GIF), hız ve ilerleme. */
@Composable
private fun VideoDialog(
    vm: Sketch3DViewModel,
    onStart: (com.karapp.drawguidance.content.model3d.VideoSpec, com.karapp.drawguidance.data.images.SaveTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val progress by vm.videoProgress.collectAsState()
    val savedAt by vm.videoSavedAt.collectAsState()
    // v59 son teslim: kaydedileceği yer (varsayılan Filmler/DrawGuidance, seçilen klasör ya da tek dosya)
    var target by remember { mutableStateOf<com.karapp.drawguidance.data.images.SaveTarget>(com.karapp.drawguidance.data.images.SaveTarget.Default) }
    var gif by remember { mutableStateOf(false) }
    var degrees by remember { mutableStateOf(360) }
    var seconds by remember { mutableStateOf(4) }
    // v58 B6.5 hareket, yumuşak hızlanma, yakınlaşma, boyut, saydam arka plan
    val VS = com.karapp.drawguidance.content.model3d.VideoSpec
    var motion by remember { mutableStateOf(VS.SPIN) }
    var ease by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(0f) }
    var size by remember { mutableStateOf(VS.SIZE_1080) }
    var transparent by remember { mutableStateOf(false) }
    var vformat by remember { mutableStateOf(VS.FORMAT_H264) }
    val hevcOk = remember { OrbitMp4.hevcAvailable() }
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        containerColor = NeuTheme.colors.background,
        title = { Text(stringResource(R.string.sk3_video)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()).testTag("sketch3d_video_sheet")) {
                // v59 son teslim: kayıt sürerken ilerleme en üstte (yüzde ve durdur)
                progress?.let { p ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).testTag("sketch3d_video_progress_box"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.v59b_sk_video_saving, (p * 100).toInt()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.testTag("sketch3d_video_percent"))
                        androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().testTag("sketch3d_video_progress"))
                        TextButton(onClick = { vm.cancelVideo() }, modifier = Modifier.testTag("sketch3d_video_cancel")) { Text(stringResource(R.string.v59b_sk_video_stop), color = NeuTheme.colors.danger) }
                    }
                }
                if (progress == null && savedAt != null) {
                    Text(stringResource(R.string.v59b_sk_video_saved_at, savedAt!!), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.accent, modifier = Modifier.padding(bottom = 8.dp).testTag("sketch3d_video_saved_at"))
                }
                Text(stringResource(R.string.sk3_video_hint), style = MaterialTheme.typography.bodyMedium)
                Label(stringResource(R.string.sk3_video_format))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VideoChip("MP4", { gif = false; vformat = VS.FORMAT_H264 }, selected = !gif && vformat == VS.FORMAT_H264, enabled = progress == null, tag = "sketch3d_video_mp4")
                    // v59 C4 HEVC (kodlayıcısı olan cihazlarda) ve PNG dizisi
                    VideoChip("HEVC", { gif = false; vformat = VS.FORMAT_HEVC }, selected = !gif && vformat == VS.FORMAT_HEVC, enabled = progress == null && hevcOk, tag = "sketch3d_video_hevc")
                    VideoChip("GIF", { gif = true }, selected = gif, enabled = progress == null, tag = "sketch3d_video_gif")
                    VideoChip("PNG", { gif = false; vformat = VS.FORMAT_PNGS }, selected = !gif && vformat == VS.FORMAT_PNGS, enabled = progress == null, tag = "sketch3d_video_pngs")
                }
                if (!gif && vformat == VS.FORMAT_PNGS) Text(stringResource(R.string.v59_sk_video_pngs_hint), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted)
                Label(stringResource(R.string.v58_sk_video_size))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VS.SIZES.forEach { sz ->
                        val label = when (sz) { VS.SIZE_720 -> "720p"; VS.SIZE_4K -> "4K"; VS.SIZE_SQUARE -> stringResource(R.string.v58_sk_size_square); else -> "1080p" }
                        // GIF 480 px; yalnız kare ya da yatay seçilir
                        VideoChip(label, { size = sz }, selected = size == sz, enabled = progress == null && (!gif || sz == VS.SIZE_SQUARE || sz == VS.SIZE_1080), tag = "sketch3d_video_size_$sz")
                    }
                }
                Label(stringResource(R.string.v58_sk_video_motion))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VideoChip(stringResource(R.string.v58_sk_motion_spin), { motion = VS.SPIN }, selected = motion == VS.SPIN, enabled = progress == null, tag = "sketch3d_video_spin")
                    VideoChip(stringResource(R.string.v58_sk_motion_swing), { motion = VS.SWING }, selected = motion == VS.SWING, enabled = progress == null, tag = "sketch3d_video_swing")
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.v58_sk_video_ease), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    NeuSwitch(ease, { ease = it }, Modifier.testTag("sketch3d_video_ease"))
                }
                Label(stringResource(R.string.v58_sk_video_zoom) + " · ${pct((zoom * 100).toInt())}")
                NeuSlider(zoom, { zoom = it }, 0f..0.5f, modifier = Modifier.testTag("sketch3d_video_zoom"))
                if (gif || vformat == VS.FORMAT_PNGS) Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.v58_sk_video_transparent), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    NeuSwitch(transparent, { transparent = it }, Modifier.testTag("sketch3d_video_transparent"))
                }
                // v56 K9 madde 6: kameranın dönüş açısı ve video süresi (en çok 10 sn) kayıtta seçilir
                Label(stringResource(R.string.v56_video_degrees))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.karapp.drawguidance.content.model3d.OrbitTrack.DEGREE_CHOICES.forEach { d -> VideoChip("$d°", { degrees = d }, selected = degrees == d, enabled = progress == null, tag = "sketch3d_video_deg_$d") }
                }
                Label(stringResource(R.string.v56_video_seconds, com.karapp.drawguidance.content.model3d.OrbitTrack.MAX_SECONDS))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.karapp.drawguidance.content.model3d.OrbitTrack.SECOND_CHOICES.forEach { sec -> VideoChip(stringResource(R.string.v56_video_sec_short, sec), { seconds = sec }, selected = seconds == sec, enabled = progress == null, tag = "sketch3d_video_sec_$sec") }
                }
                Spacer(Modifier.height(10.dp))
                val spec = com.karapp.drawguidance.content.model3d.VideoSpec(gif, degrees, seconds, motion, ease, zoom, transparent, size, vformat)
                com.karapp.drawguidance.ui.components.SaveLocationSection(
                    defaultLabel = if (gif) "Pictures/DrawGuidance" else if (vformat == VS.FORMAT_PNGS) "Download/DrawGuidance" else "Movies/DrawGuidance",
                    target = target, onTarget = { target = it },
                    saveAsName = "3d-video.${spec.extension}", saveAsMime = spec.mime,
                    onSaveAs = { doc -> target = doc; onStart(spec, doc) },
                    labelTag = "sketch3d_video_location",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(com.karapp.drawguidance.content.model3d.VideoSpec(gif, degrees, seconds, motion, ease, zoom, transparent, size, vformat), target) }, enabled = progress == null, modifier = Modifier.testTag("sketch3d_video_start")) { Text(stringResource(R.string.sk3_video_start)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = progress == null) { Text(stringResource(R.string.cancel_button)) } },
    )
}

/** v56 K10 madde 6: araç satırında düğme: simge üstte, kısa ad altta (diğer çizim modlarındaki alt panel düğmeleri gibi). */
@Composable
private fun Pill(
    icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true, danger: Boolean = false, selected: Boolean = false,
    tag: String? = null, iconTint: Color? = null,
) {
    val colors = NeuTheme.colors
    val tint = when {
        !enabled -> colors.contentMuted.copy(alpha = 0.45f)
        danger -> colors.danger
        selected -> colors.accent
        else -> colors.content
    }
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.width(68.dp).height(TILE_H)
            .clip(shape)
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.background.copy(alpha = 0.6f))
            .border(1.dp, if (selected) colors.accent else colors.outline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, tint = if (enabled && iconTint != null) iconTint else tint, modifier = Modifier.size(22.dp))
        Text(
            label, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Video penceresinde hap biçimli seçenek. */
@Composable
private fun VideoChip(label: String, onClick: () -> Unit, enabled: Boolean = true, selected: Boolean = false, tag: String? = null) {
    val colors = NeuTheme.colors
    val tint = when {
        !enabled -> colors.contentMuted.copy(alpha = 0.45f)
        selected -> colors.accent
        else -> colors.content
    }
    Row(
        Modifier.height(40.dp)
            .neumorphic(colors, NeuPillShape, elevation = if (selected) 3.dp else 4.dp, selected = selected)
            .clip(NeuPillShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) { Text(label, color = tint, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
}

/** v56 K10 madde 4: sahnenin üstünde yüzen yarı saydam kart. */
@Composable
private fun FloatingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = NeuTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.clip(shape).background(colors.background.copy(alpha = 0.88f)).border(1.dp, colors.outline.copy(alpha = 0.6f), shape),
        content = content,
    )
}

private class ModeItem(val mode: SketchMode, val icon: ImageVector, val label: Int)

private val ModeItems = listOf(
    ModeItem(SketchMode.DRAW, Icons.Filled.Create, R.string.sk3_mode_draw),
    ModeItem(SketchMode.PLANE, Icons.Filled.GridOn, R.string.sk3_mode_plane),
    ModeItem(SketchMode.SELECT, Icons.Filled.OpenWith, R.string.sk3_mode_select),
    ModeItem(SketchMode.ADD, Icons.Filled.AddBox, R.string.sk3_mode_add),
    ModeItem(SketchMode.VIEW, Icons.Filled.WbSunny, R.string.sk3_mode_view),
)

@Composable
private fun ModeBar(mode: SketchMode, onMode: (SketchMode) -> Unit) {
    val colors = NeuTheme.colors
    NeuSurface(
        modifier = Modifier.fillMaxWidth().testTag("sketch3d_modes"),
        shape = NeuPillShape, elevation = 4.dp, inset = true,
    ) {
        Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            ModeItems.forEach { item ->
                val on = item.mode == mode
                val label = stringResource(item.label)
                Box(
                    Modifier.weight(if (on) 2.2f else 1f).height(44.dp)
                        .then(if (on) Modifier.neumorphic(colors, NeuPillShape, elevation = 4.dp) else Modifier)
                        .clip(NeuPillShape)
                        .selectable(selected = on, role = Role.Tab, onClick = { onMode(item.mode) })
                        .semantics { contentDescription = label }
                        .testTag("sketch3d_mode_${item.mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(item.icon, null, tint = if (on) colors.accent else colors.contentMuted, modifier = Modifier.size(20.dp))
                        if (on) Text(label, style = MaterialTheme.typography.labelMedium, color = colors.accent, maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
                    }
                }
            }
        }
    }
}

private val TILE_H = 60.dp

/** v56 K10 madde 6: araç satırında alt grup başlığı (ince ayraç, simge ve ad alt alta). */
@Composable
private fun GroupLabel(icon: ImageVector, text: String) {
    val colors = NeuTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp)) {
        Box(Modifier.width(1.dp).height(TILE_H - 12.dp).background(colors.contentMuted.copy(alpha = 0.35f)))
        Column(Modifier.width(52.dp).padding(start = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = colors.accent, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MenuHeader(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, color = NeuTheme.colors.accent,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
    )
}

/** v58 B7.8 içe aktarılan tek dosyanın en büyük boyutu. */
private const val MAX_IMPORT_BYTES = 96L shl 20
