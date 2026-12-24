package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Image
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Waves
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.SelectionKind

/** v56 K9 madde 11: seçimi düzenleyen araçlar (gelişmiş çizimde Düzenle satırında, diğerlerinde Seç'te). */
@Composable
fun v56SelectionEditItems(
    viewModel: CanvasEditViewModel,
    hasSelection: Boolean,
    selectedCount: Int,
    objectOpen: Boolean,
    onPattern: () -> Unit,
    onColorAdjust: () -> Unit,
    onObject: () -> Unit,
): List<ToolItem> = listOfNotNull(
    // v56 aşama 6: Dönüştür paneli, yansıma, sıvılaştır
    if (viewModel.v56(V56Flags.Feature.TRANSFORM_PANEL)) ToolItem(Icons.Filled.Transform, stringResource(R.string.v56_transform), { viewModel.openTransform() }, enabled = hasSelection, tag = "v56_open_transform") else null,
    if (viewModel.v56(V56Flags.Feature.REFLECTION_LIQUIFY)) ToolItem(Icons.Filled.Flip, stringResource(R.string.v56_reflection), { viewModel.reflectSelection() }, enabled = hasSelection, tag = "v56_reflection") else null,
    // v64 K1 sıvılaştır piksel aracıdır: yalnız sanatsal çizimde ve çizgi romanda
    if (viewModel.v56(V56Flags.Feature.REFLECTION_LIQUIFY) && viewModel.v56(V56Flags.Feature.RASTER_TOOLS)) ToolItem(Icons.Filled.Waves, stringResource(R.string.v56_liquify), { viewModel.startLiquify() }, tag = "v56_liquify") else null,
    // v56 aşama 8 "Desen yap": seçim tuval boyunca döşenir
    if (viewModel.v56(V56Flags.Feature.SYMMETRY)) ToolItem(Icons.Filled.Apps, stringResource(R.string.v56_pattern), onPattern, enabled = hasSelection, tag = "v56_pattern_open") else null,
    // v56 aşama 7 seçime renk ayarları (HSL, renk dengesi, eğriler)
    if (viewModel.v56(V56Flags.Feature.COLOR_ADJUST)) ToolItem(Icons.Filled.Palette, stringResource(R.string.v56_color_adjust), onColorAdjust, enabled = hasSelection, tag = "v56_color_adjust_open") else null,
    if (viewModel.v56(V56Flags.Feature.ADV_ALIGN) || viewModel.v56(V56Flags.Feature.ADV_EFFECTS) || viewModel.v56(V56Flags.Feature.ADV_REPEAT))
        ToolItem(Icons.Filled.Category, stringResource(R.string.v56_object_menu), onObject, enabled = hasSelection, selected = objectOpen, tag = "v56_object_menu_open") else null,
) + v56ObjectToolItems(viewModel, hasSelection, selectedCount)

/** Düzenle satırında seçili fırça izinin düzenlemeleri (renk, incelt, kalınlaştır, yumuşat); öneriler açıksa düzeltme önerisi (karışık seçimde de). */
@Composable
fun v56InkEditItems(viewModel: CanvasEditViewModel, inRow: Boolean, kind: SelectionKind?, onColor: () -> Unit): List<ToolItem> {
    if (!inRow || (kind != SelectionKind.INK && kind != SelectionKind.MIXED)) return emptyList()
    val on by viewModel.suggestions.collectAsState()
    val canvas by viewModel.canvas.collectAsState()
    val ids by viewModel.selectedIds.collectAsState()
    val correct = remember(on, canvas?.aiEnabled, canvas?.strokes, ids) { on && viewModel.canSuggestForSelection(ids) }
    val many = kind == SelectionKind.MIXED || remember(canvas?.strokes, ids) { viewModel.selectedInkCount(ids) >= 2 }
    return (if (kind == SelectionKind.INK) inkEditItems(viewModel, onColor) else emptyList()) + listOfNotNull(
        if (correct) ToolItem(Icons.Filled.AutoFixHigh, stringResource(if (many) R.string.ink_correct_multi else R.string.ink_correct), viewModel::suggestInkCorrection, tag = "edit_ink_correct") else null,
    )
}

@Composable
private fun inkEditItems(viewModel: CanvasEditViewModel, onColor: () -> Unit): List<ToolItem> = listOf(
    ToolItem(Icons.Filled.Palette, stringResource(R.string.ink_color), onColor, tag = "edit_ink_color"),
    ToolItem(Icons.Filled.Remove, stringResource(R.string.ink_thinner), { viewModel.scaleSelectedInkWidth(0.8f) }, tag = "edit_ink_thin"),
    ToolItem(Icons.Filled.Add, stringResource(R.string.ink_thicker), { viewModel.scaleSelectedInkWidth(1.25f) }, tag = "edit_ink_thick"),
    ToolItem(Icons.Filled.Waves, stringResource(R.string.ink_smooth), viewModel::smoothSelectedInk, tag = "edit_ink_smooth"),
)

/** v56 K9 alt panel sekmeleri: Nesne seçici, Nesne kategorileri, Dönüştür, Sıvılaştır. */
@Composable
fun rememberV56PanelTabs(
    viewModel: CanvasEditViewModel,
    hasSelection: Boolean,
    mode: EditMode,
    objectMenuOpen: Boolean,
    setObjectMenu: (Boolean) -> Unit,
    objectTabs: List<V56ObjectCategory>,
    setObjectTabs: (List<V56ObjectCategory>) -> Unit,
): List<BottomTab> {
    val transformOn = viewModel.transform.state.collectAsState().value != null
    val wandOn = mode == EditMode.SELECT && viewModel.canvasPick.collectAsState().value == CanvasPick.MAGIC_WAND
    val wandTitle = stringResource(R.string.v56_magic_wand)
    val liquifyOn = viewModel.liquify.target.collectAsState().value != null
    // Seçim kalkınca ya da Seç/Düzenle dışına çıkılınca Nesne sekmeleri kapanır
    LaunchedEffect(hasSelection, mode) {
        if (!hasSelection || (mode != EditMode.SELECT && mode != EditMode.EDIT_PICK)) { setObjectMenu(false); setObjectTabs(emptyList()) }
    }
    val objectTitle = stringResource(R.string.v56_object_menu)
    val transformTitle = stringResource(R.string.v56_transform)
    val liquifyTitle = stringResource(R.string.v56_liquify)
    val vectorOn = viewModel.vectorTools.panel.collectAsState().value
    // v64 K4b sekme adı açılan menünün grubu (Şekillendir, Çiz, Seç, Yol)
    val vectorTitle = stringResource(when (viewModel.vectorTools.group.collectAsState().value) {
        com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.RESHAPE -> R.string.v64_vt_grp_reshape
        com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.DRAW -> R.string.v64_vt_grp_draw
        com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.SELECT -> R.string.v64_vt_grp_select
        com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.PATH -> R.string.v64_vt_grp_path
    })
    // v64 Canlandır: kendi sekmesi; şekil seçiliyken ve Seç/Düzenle'de açık kalır, başka yere geçince kapanır
    val animId = viewModel.paramShapes.panel.collectAsState().value
    val selectedNow = viewModel.selectedIds.collectAsState().value
    val animTitle = stringResource(R.string.v64_anim_open)
    LaunchedEffect(animId, selectedNow, mode) {
        if (animId != null && (animId !in selectedNow || (mode != EditMode.SELECT && mode != EditMode.EDIT_PICK))) viewModel.paramShapes.closePanel()
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { viewModel.paramShapes.closePanel() } }
    val catTitles = objectTabs.associateWith { stringResource(it.title) }
    return buildList {
        if (objectMenuOpen) add(BottomTab("object", Icons.Filled.Category, objectTitle, { setObjectMenu(false) }) {
            V56ObjectChooser(viewModel) { c -> setObjectTabs(objectTabs - c + c) }
        })
        objectTabs.forEach { c ->
            add(BottomTab("obj_${c.id}", c.icon, catTitles.getValue(c), { setObjectTabs(objectTabs - c) }) {
                V56ObjectCategoryPanel(viewModel, c) { setObjectTabs(objectTabs - c) }
            })
        }
        if (transformOn) add(BottomTab("transform", Icons.Filled.Transform, transformTitle, { viewModel.transform.cancel() }) {
            V56TransformPanel(
                viewModel.transform, advanced = viewModel.v56(V56Flags.Feature.ADV_TRANSFORM),
                onDuplicate = { viewModel.transform.doneDuplicate { java.util.UUID.randomUUID().toString() } },
            )
        })
        // v56 K10 madde 2.1: sihirli değnek ayarları da alt panel sekmesi (uyarı çipiyle çakışmaz)
        if (wandOn) add(BottomTab("wand", Icons.Filled.AutoFixNormal, wandTitle, { viewModel.toggleCanvasPick(CanvasPick.MAGIC_WAND) }) {
            V56WandPanel(viewModel)
        })
        if (vectorOn) add(BottomTab("vector_tools", Icons.Filled.Gesture, vectorTitle, { viewModel.vectorTools.closePanel() }) {
            V64VectorToolsPanel(viewModel)
        })
        if (animId != null) add(BottomTab("anim", Icons.Filled.Animation, animTitle, { viewModel.paramShapes.closePanel() }) { ParamAnimPanel(viewModel, animId) })
        if (liquifyOn) add(BottomTab("liquify", Icons.Filled.Waves, liquifyTitle, { viewModel.liquify.cancel() }) {
            V56LiquifyBar(viewModel.liquify)
        })
    }
}

/** v56 K9 madde 10: fırça seçicinin yan sekmesi: seçilen fırçanın bütün ayarları (Özellikler panelindekiyle aynı). */
@Composable
fun V56BrushSettingsContent(viewModel: CanvasEditViewModel, kids: Boolean, notes: Boolean, onPickImageBrush: () -> Unit) {
    val brush = viewModel.brushSettings.collectAsState().value
    val saved = viewModel.savedColors.collectAsState().value
    BrushPanelContent(
        settings = brush,
        savedColors = saved,
        onOpenBrushPicker = {},
        onSizeChange = viewModel::updateBrushSize,
        onOpacityChange = viewModel::updateBrushOpacity,
        onFlowChange = viewModel::updateBrushFlow,
        onStrengthChange = viewModel::updateBrushStrength,
        onColorChange = viewModel::updateBrushColor,
        onSaveColor = viewModel::saveCurrentColor,
        onRemoveColor = viewModel::removeSavedColor,
        onTuning = viewModel::updateBrushTuning,
        onResetTuning = viewModel::resetBrushTuning,
        cloneSourcePicking = viewModel.cloneSourcePicking.collectAsState().value,
        cloneSourcePending = viewModel.cloneSource.collectAsState().value != null,
        onPickCloneSource = { viewModel.closeBrushPicker(); viewModel.pickCloneSource() },
        onEyedropper = if (notes) null else ({
            viewModel.closeBrushPicker()
            viewModel.toggleCanvasPick(CanvasPick.EYEDROPPER)
        }),
        kids = kids,
        grain = if (viewModel.v56(V56Flags.Feature.GRAIN)) GrainActions(
            viewModel::setGrainTexture, viewModel::setGrain, onPickImageBrush, viewModel::removeImageBrush,
        ) else null,
    )
}

/** v56 K9 madde 7: şekli gelişmiş çizimde düzenlemeye geçmeden önce sorulur. */
@Composable
fun V56ShapeRedirectDialog(viewModel: CanvasEditViewModel) {
    val pending = viewModel.shapeRedirect.collectAsState().value ?: return
    androidx.compose.material3.AlertDialog(
        onDismissRequest = viewModel::dismissShapeRedirect,
        containerColor = com.karapp.drawguidance.ui.theme.NeuTheme.colors.background,
        title = { com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_redirect_title)) },
        text = { com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_redirect_body)) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = viewModel::confirmShapeRedirect, modifier = androidx.compose.ui.Modifier.testTag("shape_redirect_go")) {
                com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_redirect_go))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = viewModel::dismissShapeRedirect) { com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.cancel_button)) }
        },
    )
    check(pending.isNotEmpty())
}


/**
 * v56 K9 madde 7: başka tuvalden şekil/resim düzenlemeye gelinen geçici tuvalde sol altta "Geri dön"; değişiklik
 * kaydedilmediyse sorulur (Kaydet ve dön / Kaydetmeden dön). Sistem geri tuşu da aynı soruyu sorar.
 */
@Composable
fun V56TempBackButton(viewModel: CanvasEditViewModel, modifier: androidx.compose.ui.Modifier) {
    if (!viewModel.isTempImageEdit) return
    val changed = viewModel.canUndo.collectAsState().value
    var ask by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val back = { if (changed) ask = true else viewModel.closeTempImage() }
    androidx.activity.compose.BackHandler(enabled = changed) { ask = true }
    val label = stringResource(R.string.v56_back_to_source)
    com.karapp.drawguidance.ui.components.NeuSurface(
        modifier = modifier.testTag("temp_back"), shape = androidx.compose.foundation.shape.CircleShape, elevation = 8.dp,
        onClick = back, helpLabel = label,
    ) {
        androidx.compose.foundation.layout.Row(
            androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = com.karapp.drawguidance.ui.theme.NeuTheme.colors.accent)
            com.karapp.drawguidance.ui.i18n.Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        }
    }
    if (ask) androidx.compose.material3.AlertDialog(
        onDismissRequest = { ask = false },
        containerColor = com.karapp.drawguidance.ui.theme.NeuTheme.colors.background,
        title = { com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_back_unsaved_title)) },
        text = {
            androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_back_unsaved_body))
                androidx.compose.material3.TextButton(onClick = { ask = false; viewModel.saveNow() }, modifier = androidx.compose.ui.Modifier.testTag("temp_back_save")) {
                    com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_save_and_back))
                }
                androidx.compose.material3.TextButton(onClick = { ask = false; viewModel.closeTempImage() }, modifier = androidx.compose.ui.Modifier.testTag("temp_back_discard")) {
                    com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v56_discard_and_back), color = com.karapp.drawguidance.ui.theme.NeuTheme.colors.danger)
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { ask = false }) { com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.cancel_button)) }
        },
    )
}

/**
 * v56 K10 madde 3: seçimin sağ üst köşesinde küçük çarpı; dokununca seçim kalkar. [box] ekran koordinatında seçim kutusu.
 */
@Composable
fun V56SelectionCancel(box: androidx.compose.ui.geometry.Rect?, onCancel: () -> Unit) {
    box ?: return
    val colors = com.karapp.drawguidance.ui.theme.NeuTheme.colors
    val density = androidx.compose.ui.platform.LocalDensity.current
    val size = with(density) { 26.dp.toPx() }
    val gap = with(density) { 4.dp.toPx() }
    val shape = androidx.compose.foundation.shape.CircleShape
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier
            .offset { androidx.compose.ui.unit.IntOffset((box.right + gap).toInt(), (box.top - gap - size).coerceAtLeast(0f).toInt()) }
            .size(26.dp)
            .shadow(3.dp, shape)
            .background(colors.background, shape)
            .border(1.dp, colors.outline, shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onCancel)
            .testTag("selection_cancel"),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.material3.Icon(Icons.Filled.Close, stringResource(R.string.clear_selection), tint = colors.content, modifier = androidx.compose.ui.Modifier.size(16.dp))
    }
}

/**
 * v56 K10 madde 10: Özellikler panelinde seçili elemanın özellikleri: şekil/diyagram/yazı biçimi ([styleSection]),
 * çizgilerde renk ve kalınlık, resimde düzenleme düğmeleri ve pencerede açılan araçların (renk ayarları, desen,
 * Nesne, Dönüştür) kısayolları.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun V56SelectionProperties(
    viewModel: CanvasEditViewModel,
    count: Int,
    styleSection: (@Composable () -> Unit)?,
    onColorAdjust: () -> Unit,
    onPattern: () -> Unit,
    onObject: () -> Unit,
) {
    val colors = com.karapp.drawguidance.ui.theme.NeuTheme.colors
    val kind = viewModel.selectionKind()
    val image = viewModel.selectedImage.collectAsState().value
    val tools = buildList {
        if (viewModel.v56(V56Flags.Feature.TRANSFORM_PANEL)) add(PanelAction("props_transform", Icons.Filled.Transform, stringResource(R.string.v56_transform)) { viewModel.openTransform() })
        if (viewModel.v56(V56Flags.Feature.COLOR_ADJUST)) add(PanelAction("props_color_adjust", Icons.Filled.Palette, stringResource(R.string.v56_color_adjust), onClick = onColorAdjust))
        if (viewModel.v56(V56Flags.Feature.SYMMETRY)) add(PanelAction("props_pattern", Icons.Filled.Apps, stringResource(R.string.v56_pattern), onClick = onPattern))
        if (viewModel.v56(V56Flags.Feature.ADV_ALIGN) || viewModel.v56(V56Flags.Feature.ADV_EFFECTS) || viewModel.v56(V56Flags.Feature.ADV_REPEAT))
            add(PanelAction("props_object", Icons.Filled.Category, stringResource(R.string.v56_object_menu), onClick = onObject))
    }
    // v64 K4d küçük ekranda bütün seçenekler kaydırılarak erişilir (konum/boyut bölümü kesilmez)
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(8.dp).testTag("properties_selection"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v53_selected_props), style = androidx.compose.material3.MaterialTheme.typography.titleSmall, color = colors.accent)
        com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.v53_selected_count, count), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = colors.contentMuted)
        if (kind == com.karapp.drawguidance.ui.screens.canvasedit.SelectionKind.INK) {
            com.karapp.drawguidance.ui.i18n.Text(stringResource(R.string.ink_color), style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                listOf("#1E1E1E", "#FFFFFF", "#E53935", "#FB8C00", "#FDD835", "#43A047", "#1E88E5", "#8E24AA", "#6D4C41").forEach { hex ->
                    val on = viewModel.selectedInkColor().equals(hex, ignoreCase = true)
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier.size(30.dp)
                            .background(com.karapp.drawguidance.ui.common.hexToColor(hex), androidx.compose.foundation.shape.CircleShape)
                            .border(if (on) 3.dp else 1.dp, if (on) colors.accent else colors.outline, androidx.compose.foundation.shape.CircleShape)
                            .clickable { viewModel.recolorSelectedInk(hex) }
                            .testTag("props_ink_$hex"),
                    )
                }
            }
            PanelGroups(listOf(PanelGroup(stringResource(R.string.ink_color), Icons.Filled.Palette, listOf(
                PanelAction("props_ink_thin", Icons.Filled.Remove, stringResource(R.string.ink_thinner)) { viewModel.scaleSelectedInkWidth(0.8f) },
                PanelAction("props_ink_thick", Icons.Filled.Add, stringResource(R.string.ink_thicker)) { viewModel.scaleSelectedInkWidth(1.25f) },
                PanelAction("props_ink_smooth", Icons.Filled.Waves, stringResource(R.string.ink_smooth)) { viewModel.smoothSelectedInk() },
            ))))
        }
        if (image != null) {
            PanelGroups(listOf(PanelGroup(stringResource(R.string.image_edit_open), Icons.Filled.Image, listOf(
                PanelAction("props_image_edit", Icons.Filled.Image, stringResource(R.string.image_edit_open)) { viewModel.editSelectedImage() },
                PanelAction("props_image_crop", Icons.Filled.Crop, stringResource(R.string.image_crop)) { viewModel.cropSelectedImage() },
            ))))
        }
        // v64 K3 vektörel çizimde konum, boyut, döndürme ve hizalama
        if (viewModel.v56(V56Flags.Feature.VECTOR_TOOLS)) V64TransformSection(viewModel)
        styleSection?.invoke()
        if (tools.isNotEmpty()) PanelGroups(listOf(PanelGroup(stringResource(R.string.v56_object_menu), Icons.Filled.Category, tools)))
    }
}
