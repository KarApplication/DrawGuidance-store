package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v56 K9 alt panel düğmesi: simge üstte, ad altta. */
data class PanelAction(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

/** v56 K9 alt paneldeki başlıklı (simgeli) düğme grubu. */
data class PanelGroup(val title: String, val icon: ImageVector, val actions: List<PanelAction>)

/** v56 K9 alt panel sekmesi: birden çok alt panel açıkken üst üste binmez, sekme olarak yan yana durur. */
class BottomTab(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val onClose: (() -> Unit)?,
    val content: @Composable () -> Unit,
)

/** Simgeli ve yazılı alt panel düğmesi. */
@Composable
fun PanelTile(action: PanelAction, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    val tint = when {
        !action.enabled -> colors.contentMuted.copy(alpha = 0.45f)
        action.danger -> colors.danger
        action.selected -> colors.accent
        else -> colors.content
    }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .width(76.dp)
            .clip(shape)
            .background(if (action.selected) colors.accent.copy(alpha = 0.14f) else colors.background)
            .border(1.dp, if (action.selected) colors.accent else colors.outline, shape)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .semantics { contentDescription = action.label; selected = action.selected }
            .testTag(action.id)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(action.icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            action.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 2,
            textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Gruplar. v56 K10 madde 2: birden çok grup varsa üstte simgeli grup sekmeleri, altında yalnız seçili grubun düğmeleri tek
 * satırda (yana kayar); panel alçak kalır, tuvali kapatmaz. Tek grupta yalnız düğme satırı.
 */
@Composable
fun PanelGroups(groups: List<PanelGroup>, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    val shown = groups.filter { it.actions.isNotEmpty() }
    if (shown.isEmpty()) return
    var selected by remember(shown.map { it.title }) { mutableStateOf(0) }
    val current = shown[selected.coerceIn(0, shown.lastIndex)]
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (shown.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                shown.forEachIndexed { i, g ->
                    val on = g === current
                    val tint = if (on) colors.accent else colors.contentMuted
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (on) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                            .border(1.dp, if (on) colors.accent else colors.outline, CircleShape)
                            .clickable(role = Role.Tab) { selected = i }
                            .semantics { this.selected = on }
                            .testTag("v56_grp_tab_$i")
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(g.icon, null, tint = tint, modifier = Modifier.size(16.dp))
                        Text(g.title, style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(current.icon, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text(current.title, style = MaterialTheme.typography.labelLarge, color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            current.actions.forEach { PanelTile(it) }
        }
    }
}

/** Alt satır (Sıfırla, İptal, Bitti gibi) düğmeleri: simgeli hap düğmeler. */
@Composable
fun PanelFooter(actions: List<PanelAction>, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        actions.forEach { a ->
            val tint = if (a.danger) colors.danger else if (a.selected) colors.onAccent else colors.content
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(if (a.selected) colors.accent else colors.background)
                    .border(1.dp, if (a.selected) colors.accent else colors.outline, CircleShape)
                    .clickable(enabled = a.enabled, role = Role.Button, onClick = a.onClick)
                    .testTag(a.id)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(a.icon, null, tint = tint, modifier = Modifier.size(18.dp))
                Text(a.label, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
            }
        }
    }
}

/**
 * v56 K9 alt panel yuvası: açık alt paneller (Dönüştür, Sıvılaştır, Nesne kategorileri, mod çubuğu…) tek kartta sekme
 * olarak durur; yeni açılan sekme öne gelir.
 * v56 K10: kart tutamaçtan sürüklenip taşınır (çift dokunuş yerine döndürür), küçültülebilir; içerik ekranın en fazla
 * ~%32'si kadar uzar (tuvalin altında kalır); her sekmenin köşesinde kapatma düğmesi; yüksekliği [onHeight] ile bildirilir
 * (uyarı çipi kartın üstüne çıkar).
 */
@Composable
fun V56BottomPanelHost(tabs: List<BottomTab>, modifier: Modifier = Modifier, onHeight: (Int) -> Unit = {}) {
    if (tabs.isEmpty()) { LaunchedEffect(Unit) { onHeight(0) }; return }
    val colors = NeuTheme.colors
    var selected by remember { mutableStateOf(tabs.last().id) }
    var known by remember { mutableStateOf(tabs.map { it.id }) }
    var drag by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var collapsed by remember { mutableStateOf(false) }
    // Yeni açılan sekme öne gelir; kapanan seçiliyse sonuncuya geçilir
    LaunchedEffect(tabs.map { it.id }) {
        val ids = tabs.map { it.id }
        // mod çubuğu sekmesi sonradan eklenince açık paneli öne almaz
        ids.lastOrNull { it !in known && it != "mode" }?.let { selected = it; collapsed = false }
        if (selected !in ids) selected = ids.last()
        known = ids
    }
    DisposableEffect(Unit) { onDispose { onHeight(0) } }
    val current = tabs.firstOrNull { it.id == selected } ?: tabs.last()
    val screenH = LocalConfiguration.current.screenHeightDp
    val screenW = LocalConfiguration.current.screenWidthDp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxDx = with(density) { (screenW * 0.5f).dp.toPx() }
    val maxDy = with(density) { (screenH * 0.75f).dp.toPx() }
    NeuSurface(
        modifier
            .offset { androidx.compose.ui.unit.IntOffset(drag.x.toInt(), drag.y.toInt()) }
            .fillMaxWidth().widthIn(max = 720.dp)
            .onSizeChanged { onHeight(if (drag.y < 0f) 0 else it.height) }
            .testTag("v56_bottom_panel"),
        elevation = 10.dp, shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tutamaç: sürükle-taşı, çift dokunuş yerine döndürür
                Box(
                    Modifier.size(width = 26.dp, height = 34.dp).clip(RoundedCornerShape(8.dp))
                        .pointerInput(maxDx, maxDy) {
                            detectDragGestures { change, amount ->
                                change.consume()
                                drag = androidx.compose.ui.geometry.Offset(
                                    (drag.x + amount.x).coerceIn(-maxDx, maxDx), (drag.y + amount.y).coerceIn(-maxDy, 0f),
                                )
                            }
                        }
                        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { drag = androidx.compose.ui.geometry.Offset.Zero }) }
                        .semantics { contentDescription = "move" }
                        .testTag("v56_panel_drag"),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.DragIndicator, null, tint = colors.contentMuted, modifier = Modifier.size(20.dp)) }
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEach { t ->
                        val on = t.id == current.id
                        val tint = if (on) colors.onAccent else colors.content
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(if (on) colors.accent else colors.background)
                                .border(1.dp, if (on) colors.accent else colors.outline, CircleShape)
                                .clickable(role = Role.Tab) { selected = t.id; collapsed = false }
                                .semantics { this.selected = on }
                                .testTag("v56_tab_${t.id}")
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(t.icon, null, tint = tint, modifier = Modifier.size(18.dp))
                            Text(t.title, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
                        }
                    }
                }
                Box(
                    Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button) { collapsed = !collapsed }
                        .semantics { contentDescription = "collapse" }.testTag("v56_tab_collapse"),
                    contentAlignment = Alignment.Center,
                ) { Icon(if (collapsed) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = colors.contentMuted) }
                current.onClose?.let { close ->
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = close)
                            .semantics { contentDescription = "close" }.testTag("v56_tab_close"),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Close, stringResource(R.string.close), tint = colors.contentMuted) }
                }
            }
            if (!collapsed) {
                Box(Modifier.heightIn(max = (screenH * 0.32f).dp).verticalScroll(rememberScrollState())) {
                    current.content()
                }
            }
        }
    }
}
