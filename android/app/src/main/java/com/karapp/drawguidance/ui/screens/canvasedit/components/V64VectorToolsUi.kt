package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.editor.ViewportState
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorTool
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolsController
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v64 K2 Vektör araçlarının adı ve simgesi. */
private fun vectorToolLabel(t: VectorTool): Int = when (t) {
    VectorTool.WIDTH -> R.string.v64_vt_width
    VectorTool.WARP -> R.string.v64_vt_warp
    VectorTool.TWIRL -> R.string.v64_vt_twirl
    VectorTool.PUCKER -> R.string.v64_vt_pucker
    VectorTool.BLOAT -> R.string.v64_vt_bloat
    VectorTool.SCALLOP -> R.string.v64_vt_scallop
    VectorTool.CRYSTALLIZE -> R.string.v64_vt_crystallize
    VectorTool.WRINKLE -> R.string.v64_vt_wrinkle
    VectorTool.SMOOTH -> R.string.v64_vt_smooth
    VectorTool.PATH_ERASER -> R.string.v64_vt_path_eraser
    VectorTool.PENCIL -> R.string.v64_vt_pencil
    VectorTool.CURVATURE_CIRCLE -> R.string.v64_vt_curvature_circle
    VectorTool.POLY_LASSO -> R.string.v64_vt_poly_lasso
    VectorTool.ENCLOSE_LASSO -> R.string.v64_vt_enclose_lasso
}

private fun vectorToolIcon(t: VectorTool) = when (t) {
    VectorTool.WIDTH -> Icons.Filled.LineWeight
    VectorTool.WARP -> Icons.Filled.PanTool
    VectorTool.TWIRL -> Icons.Filled.Cyclone
    VectorTool.PUCKER -> Icons.Filled.Compress
    VectorTool.BLOAT -> Icons.Filled.Expand
    VectorTool.SCALLOP -> Icons.Filled.FilterVintage
    VectorTool.CRYSTALLIZE -> Icons.Filled.AcUnit
    VectorTool.WRINKLE -> Icons.Filled.Gesture
    VectorTool.SMOOTH -> Icons.Filled.Waves
    VectorTool.PATH_ERASER -> Icons.Filled.CleaningServices
    VectorTool.PENCIL -> Icons.Filled.Create
    VectorTool.CURVATURE_CIRCLE -> Icons.Filled.TripOrigin
    VectorTool.POLY_LASSO -> Icons.Filled.Pentagon
    VectorTool.ENCLOSE_LASSO -> Icons.Filled.HighlightAlt
}

/**
 * v64 K4b vektörel çizimde Düzenle satırının başındaki Şekillendir ve Yol düğmeleri (başka modda boş). Eski tek
 * "Vektör araçları" düğmesi kalktı; Çiz ve Seç araçları kendi menülerinde.
 */
@Composable
fun v64VectorToolsItems(viewModel: CanvasEditViewModel): List<ToolItem> {
    if (!viewModel.v56(com.karapp.drawguidance.data.model.V56Flags.Feature.VECTOR_TOOLS)) return emptyList()
    val open by viewModel.vectorTools.panel.collectAsState()
    val group by viewModel.vectorTools.group.collectAsState()
    return listOf(
        ToolItem(Icons.Filled.Gesture, stringResource(R.string.v64_vt_grp_reshape), { viewModel.openVectorTools(VectorToolGroup.RESHAPE) }, selected = open && group == VectorToolGroup.RESHAPE, tag = "v64_reshape_open"),
        ToolItem(Icons.Filled.Timeline, stringResource(R.string.v64_vt_grp_path), { viewModel.openVectorTools(VectorToolGroup.PATH) }, selected = open && group == VectorToolGroup.PATH, tag = "v64_path_open"),
    )
}

/** v64 K4b Çiz menüsündeki vektör araçları: vektör kalem, elips, daire, eğrilik çemberi (yalnız vektörel çizim). */
@Composable
fun v64VectorDrawItems(viewModel: CanvasEditViewModel): List<ToolItem> {
    if (!viewModel.v56(com.karapp.drawguidance.data.model.V56Flags.Feature.VECTOR_TOOLS)) return emptyList()
    val tool by viewModel.vectorTools.tool.collectAsState()
    return listOf(
        ToolItem(vectorToolIcon(VectorTool.PENCIL), stringResource(R.string.v64_vt_pencil), { viewModel.selectVectorTool(VectorTool.PENCIL) }, selected = tool == VectorTool.PENCIL, tag = "v64_vt_pencil"),
        ToolItem(Icons.Filled.Circle, stringResource(R.string.v64_vt_ellipse), { viewModel.vectorToolShape(ShapeKind.ELLIPSE) }, tag = "v64_vt_ellipse"),
        ToolItem(Icons.Filled.RadioButtonUnchecked, stringResource(R.string.v64_vt_circle), { viewModel.vectorToolShape(ShapeKind.CIRCLE) }, tag = "v64_vt_circle"),
        ToolItem(vectorToolIcon(VectorTool.CURVATURE_CIRCLE), stringResource(R.string.v64_vt_curvature_circle), { viewModel.selectVectorTool(VectorTool.CURVATURE_CIRCLE) }, selected = tool == VectorTool.CURVATURE_CIRCLE, tag = "v64_vt_curvature_circle"),
    )
}

/** v64 K4b Seç menüsündeki vektör kementleri (kement ve sihirli değnek Seç satırında zaten var). */
@Composable
fun v64VectorSelectItems(viewModel: CanvasEditViewModel): List<ToolItem> {
    if (!viewModel.v56(com.karapp.drawguidance.data.model.V56Flags.Feature.VECTOR_TOOLS)) return emptyList()
    val tool by viewModel.vectorTools.tool.collectAsState()
    return listOf(
        ToolItem(vectorToolIcon(VectorTool.POLY_LASSO), stringResource(R.string.v64_vt_poly_lasso), { viewModel.selectVectorTool(VectorTool.POLY_LASSO) }, selected = tool == VectorTool.POLY_LASSO, tag = "v64_vt_poly_lasso"),
        ToolItem(vectorToolIcon(VectorTool.ENCLOSE_LASSO), stringResource(R.string.v64_vt_enclose_lasso), { viewModel.selectVectorTool(VectorTool.ENCLOSE_LASSO) }, selected = tool == VectorTool.ENCLOSE_LASSO, tag = "v64_vt_enclose_lasso"),
    )
}

/**
 * v64 K2/K4b vektör araçlarının alt paneli. Yalnız açılan menünün grubu gösterilir: Şekillendir (fırçalar, boyut ve
 * güç), Yol (birleştir); Çiz ve Seç araçlarında (menüden seçilir) yalnız ipucu ve aracın seçenekleri.
 */
@Composable
fun V64VectorToolsPanel(viewModel: CanvasEditViewModel) {
    val vt = viewModel.vectorTools
    val tool by vt.tool.collectAsState()
    val radius by vt.radius.collectAsState()
    val strength by vt.strength.collectAsState()
    val invert by vt.invert.collectAsState()
    val points by vt.points.collectAsState()
    val group by vt.group.collectAsState()
    @Composable fun item(t: VectorTool) = PanelAction("v64_vt_${t.name.lowercase()}", vectorToolIcon(t), stringResource(vectorToolLabel(t)), tool == t) { vt.select(t) }
    val reshape = VectorTool.entries.filter { it.isBrush }.map { item(it) }
    val joinNeed = stringResource(R.string.v64_vt_join_need)
    var joinMessage by remember { mutableStateOf<String?>(null) }
    val path = listOf(
        PanelAction("v64_vt_join", Icons.Filled.Link, stringResource(R.string.v64_vt_join)) { joinMessage = if (viewModel.joinPaths()) null else joinNeed },
    )
    Column(Modifier.fillMaxWidth().testTag("v64_vector_tools"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (group) {
            VectorToolGroup.RESHAPE -> PanelGroups(listOf(PanelGroup(stringResource(R.string.v64_vt_grp_reshape), Icons.Filled.Gesture, reshape)))
            VectorToolGroup.PATH -> PanelGroups(listOf(PanelGroup(stringResource(R.string.v64_vt_grp_path), Icons.Filled.Timeline, path)))
            // Çiz ve Seç araçları kendi menülerinde; panelde yalnız seçili aracın adı
            else -> tool?.let { Text(stringResource(vectorToolLabel(it)), style = MaterialTheme.typography.titleSmall, modifier = Modifier.testTag("v64_vt_active")) }
        }
        val hint = when {
            tool?.isBrush == true -> R.string.v64_vt_hint_brush
            tool == VectorTool.PENCIL -> R.string.v64_vt_hint_pencil
            tool == VectorTool.CURVATURE_CIRCLE -> R.string.v64_vt_hint_circle
            tool == VectorTool.POLY_LASSO -> R.string.v64_vt_hint_poly
            tool == VectorTool.ENCLOSE_LASSO -> R.string.v64_vt_hint_enclose
            else -> null
        }
        hint?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.contentMuted) }
        joinMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.danger, modifier = Modifier.testTag("v64_vt_join_msg")) }
        if (tool?.isBrush == true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.v64_vt_size), style = MaterialTheme.typography.labelMedium)
                NeuSlider(radius, vt::setRadius, 5f..400f, Modifier.weight(1f).testTag("v64_vt_size"))
                Text(stringResource(R.string.v64_vt_strength), style = MaterialTheme.typography.labelMedium)
                NeuSlider(strength, vt::setStrength, 0.05f..1f, Modifier.weight(1f).testTag("v64_vt_strength"))
            }
            if (tool == VectorTool.WIDTH || tool == VectorTool.TWIRL) {
                NeuChip(stringResource(if (tool == VectorTool.WIDTH) R.string.v64_vt_invert_width else R.string.v64_vt_invert_twirl), invert, { vt.setInvert(!invert) }, Modifier.testTag("v64_vt_invert"))
            }
        }
        val footer = buildList {
            if ((tool == VectorTool.POLY_LASSO || tool == VectorTool.CURVATURE_CIRCLE) && points.isNotEmpty()) {
                add(PanelAction("v64_vt_undo_point", Icons.Filled.Undo, stringResource(R.string.v64_vt_undo_point)) { vt.undoPoint() })
            }
            if (tool == VectorTool.POLY_LASSO && points.size >= 3) {
                add(PanelAction("v64_vt_close_polygon", Icons.Filled.Check, stringResource(R.string.v64_vt_close_polygon), selected = true) { vt.closePolygon() })
            }
            if (tool != null) add(PanelAction("v64_vt_stop", Icons.Filled.Close, stringResource(R.string.v64_vt_stop)) { vt.stopTool() })
        }
        if (footer.isNotEmpty()) PanelFooter(footer)
    }
}

/**
 * v64 K2 Vektör aracı açıkken tuvalin üstündeki katman: fırçada sürükleme ve fırça dairesi; kalem, kement ve eğrilik
 * çemberinde noktalar ve önizleme. Tuvalin kendi hareketleri bu sırada çalışmaz.
 */
@Composable
fun V64VectorToolOverlay(controller: VectorToolsController, viewport: ViewportState) {
    val tool by controller.tool.collectAsState()
    val radius by controller.radius.collectAsState()
    val points by controller.points.collectAsState()
    val circle by controller.circlePreview.collectAsState()
    val t = tool ?: return
    var cursor by remember { mutableStateOf<Offset?>(null) }
    val accent = NeuTheme.colors.accent
    Canvas(
        Modifier.fillMaxSize().testTag("v64_vt_overlay")
            .pointerInput(t) {
                detectTapGestures { p ->
                    val c = viewport.toCanvas(p)
                    controller.tap(c.x, c.y, 14f / viewport.scale)
                }
            }
            .pointerInput(t) {
                detectDragGestures(
                    onDragStart = { p ->
                        cursor = p
                        val c = viewport.toCanvas(p)
                        controller.begin(c.x, c.y)
                    },
                    onDragEnd = { cursor = null; controller.end() },
                    onDragCancel = { cursor = null; controller.cancelGesture() },
                    onDrag = { change, drag ->
                        change.consume()
                        cursor = change.position
                        val c = viewport.toCanvas(change.position)
                        controller.drag(c.x, c.y, drag.x / viewport.scale, drag.y / viewport.scale)
                    },
                )
            },
    ) {
        if (t.isBrush) cursor?.let { drawCircle(accent, radius * viewport.scale, it, style = Stroke(2f)) }
        if (points.isNotEmpty()) {
            val screen = points.map { viewport.toScreen(Offset(it.x, it.y)) }
            if (t != VectorTool.CURVATURE_CIRCLE && screen.size >= 2) {
                val path = Path().apply {
                    moveTo(screen[0].x, screen[0].y)
                    screen.drop(1).forEach { lineTo(it.x, it.y) }
                    if (t == VectorTool.ENCLOSE_LASSO) close()
                }
                drawPath(path, accent, style = Stroke(2f, pathEffect = if (t == VectorTool.PENCIL) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            }
            if (t == VectorTool.POLY_LASSO || t == VectorTool.CURVATURE_CIRCLE) screen.forEachIndexed { i, p ->
                drawCircle(accent, if (i == 0 && t == VectorTool.POLY_LASSO) 9f else 6f, p, style = Stroke(2f))
            }
        }
        circle?.let { c -> drawCircle(accent, c[2] * viewport.scale, viewport.toScreen(Offset(c[0], c[1])), style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))) }
    }
}
