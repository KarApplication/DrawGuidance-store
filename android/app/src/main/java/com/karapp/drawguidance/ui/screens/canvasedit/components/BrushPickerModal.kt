package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.material.icons.filled.Clear
import com.karapp.drawguidance.ui.components.portraitFill
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.karapp.drawguidance.ui.i18n.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.ui.common.hexToColor
import com.karapp.drawguidance.ui.components.BrushIcons
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.brushCategoryLabel
import com.karapp.drawguidance.ui.components.brushLabel
import com.karapp.drawguidance.ui.drawing.BrushCategory
import com.karapp.drawguidance.ui.theme.NeuCardShape
import com.karapp.drawguidance.ui.theme.NeuTheme
import com.karapp.drawguidance.ui.theme.neumorphic
import kotlinx.coroutines.launch

/**
 * Kategorili fırça seçici: üstte kategori çipleri (dokununca o bölüme kayar), altında her
 * kategori için fırçanın gerçek çizim motoruyla çizilmiş örnek izleri. Sütun sayısı ekran
 * genişliğine göre (telefon 2, yatay/tablet 3–4) ayarlanır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrushPickerModal(
    selected: BrushType,
    colorHex: String,
    onDismiss: () -> Unit,
    onSelect: (BrushType) -> Unit,
    kind: com.karapp.drawguidance.data.model.CanvasKind = com.karapp.drawguidance.data.model.CanvasKind.ART,
    /** v56 K9 madde 10: fırça seçilince yan sekmede o fırçanın bütün ayarları (null: sekme yok, seçince kapanır). */
    settingsContent: (@Composable () -> Unit)? = null,
    /** v59 K24 2B fırça ön ayarları (kurşun kalem, mürekkep, kaligrafi, marker, boyama); null: gösterilmez. */
    presets: BrushPresetActions? = null,
) {
    var settingsTab by remember { androidx.compose.runtime.mutableStateOf(false) }
    val categories = BrushCategory.forKind(kind)
    val colors = NeuTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sectionOffsets = remember { mutableStateMapOf<BrushCategory, Int>() }
    val presetOffsets = remember { mutableStateMapOf<com.karapp.drawguidance.data.model.BrushPresets2D.Category, Int>() }
    // v22: açılınca seçili (son kullanılan) fırçanın bölümüne kayılır
    val selectedCategory = BrushCategory.of(selected)
    val autoScrolled = remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(selectedCategory?.let { sectionOffsets[it] }) {
        val y = selectedCategory?.let { sectionOffsets[it] } ?: return@LaunchedEffect
        if (!autoScrolled.value) {
            autoScrolled.value = true
            if (y > 0) scroll.scrollTo(y)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        contentColor = colors.content,
    ) {
        // İçerik tek GPU katmanında: sayfa açılış animasyonu ve kaydırma sırasında kartlar yeniden çizilmez
        Column(Modifier.fillMaxWidth().portraitFill().navigationBarsPadding().graphicsLayer()) {
            Text(
                stringResource(R.string.brush_picker_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (settingsContent != null) Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NeuChip(stringResource(R.string.v56_tab_brushes), !settingsTab, { settingsTab = false }, Modifier.testTag("brush_tab_list"))
                NeuChip(stringResource(R.string.v56_tab_brush_settings) + " · " + brushLabel(selected), settingsTab, { settingsTab = true }, Modifier.testTag("brush_tab_settings"))
            }
            if (settingsContent != null && settingsTab) {
                val h = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                // v59 son teslim: ayarları değişen fırça farklı (kişisel) fırça olarak kaydedilir
                presets?.onSavePersonal?.let { save -> SaveAsBrushBar(save) }
                Box(Modifier.fillMaxWidth().height((h * 0.66f).dp).padding(horizontal = 12.dp).testTag("brush_picker_settings")) { settingsContent() }
                return@Column
            }
            // v59 K14e fırça kütüphanesinde arama (fırça, ön ayar ve kişisel fırça adlarında)
            var query by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
            com.karapp.drawguidance.ui.components.NeuTextField(
                query, { query = it }, stringResource(R.string.v59_brush_search),
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                fieldModifier = Modifier.testTag("brush_search"),
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (presets != null) com.karapp.drawguidance.data.model.BrushPresets2D.Category.entries.forEach { pc ->
                    NeuChip(
                        text = presetCategoryLabel(pc),
                        selected = com.karapp.drawguidance.data.model.BrushPresets2D.byId(presets.selectedId)?.cat == pc,
                        onClick = { scope.launch { scroll.animateScrollTo(presetOffsets[pc] ?: 0) } },
                        modifier = Modifier.testTag("brush_preset_chip_${pc.name}"),
                    )
                }
                categories.forEach { category ->
                    NeuChip(
                        text = brushCategoryLabel(category),
                        selected = presets?.selectedId == null && BrushCategory.of(selected) == category,
                        onClick = { scope.launch { scroll.animateScrollTo(sectionOffsets[category] ?: 0) } },
                    )
                }
            }
            val ink = hexToColor(colorHex)
            val paper = if (colors.isDark) Color(0xFFF4F1EA) else Color.White
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = (maxWidth / 170.dp).toInt().coerceIn(2, 4)
                Column(
                    Modifier.fillMaxWidth().verticalScroll(scroll).graphicsLayer().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (query.isNotBlank()) {
                        BrushSearchResults(query, categories, presets, selected, ink, paper, columns, onSelect = { t ->
                            onSelect(t); if (settingsContent != null) settingsTab = true
                        }, afterPreset = { if (settingsContent != null) settingsTab = true })
                        return@Column
                    }
                    // v59 K14e kişisel fırçalar (kaydet, seç, sil)
                    if (presets != null && (presets.onSavePersonal != null || presets.personal.isNotEmpty())) {
                        PersonalBrushesSection(presets, ink, paper, columns) { if (settingsContent != null) settingsTab = true }
                    }
                    // v59 K24 ön ayar bölümleri (fırça listesinin üstünde)
                    if (presets != null) com.karapp.drawguidance.data.model.BrushPresets2D.Category.entries.forEach { pc ->
                        Text(
                            presetCategoryLabel(pc), style = MaterialTheme.typography.titleSmall, color = colors.contentMuted,
                            modifier = Modifier.padding(top = 6.dp).onGloballyPositioned { presetOffsets[pc] = it.positionInParent().y.toInt() }
                                .testTag("brush_preset_section_${pc.name}"),
                        )
                        com.karapp.drawguidance.data.model.BrushPresets2D.of(pc).chunked(columns).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { p ->
                                    PresetCard(p, p.id == presets.selectedId, ink, paper, { presets.onSelect(p.id); if (settingsContent != null) settingsTab = true }, Modifier.weight(1f))
                                }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    categories.forEach { category ->
                        Text(
                            brushCategoryLabel(category),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.contentMuted,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .onGloballyPositioned { sectionOffsets[category] = it.positionInParent().y.toInt() },
                        )
                        category.brushes.chunked(columns).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                row.forEach { type ->
                                    BrushCard(type, presets?.selectedId == null && type == selected, ink, paper, { onSelect(type); if (settingsContent != null) settingsTab = true }, Modifier.weight(1f))
                                }
                                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrushCard(type: BrushType, isSelected: Boolean, ink: Color, paper: Color, onClick: () -> Unit, modifier: Modifier) {
    val colors = NeuTheme.colors
    Column(
        modifier = modifier
            .neumorphic(colors, NeuCardShape, elevation = if (isSelected) 3.dp else 6.dp, selected = isSelected)
            .clip(NeuCardShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrushPreview(
            brushType = type,
            color = ink,
            paper = paper,
            modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(10.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                BrushIcons.of(type),
                contentDescription = null,
                tint = if (isSelected) colors.accent else colors.content,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                brushLabel(type),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) colors.accent else colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** v59 K24 fırça ön ayarları: seçili ön ayar ve seçim. */
class BrushPresetActions(
    val selectedId: String?,
    val onSelect: (String) -> Unit,
    /** v59 K14e kişisel fırçalar (2B kütüphane). */
    val personal: List<com.karapp.drawguidance.data.model.PersonalBrushes2D.Brush> = emptyList(),
    val onSelectPersonal: (String) -> Unit = {},
    val onSavePersonal: ((String) -> Unit)? = null,
    val onDeletePersonal: (String) -> Unit = {},
    /** v59 son teslim: yeni fırça (null: düğme yok). */
    val onNewBrush: (() -> Unit)? = null,
    /** v59 son teslim: resimden fırça; verilen adla kişisel fırça olarak kaydedilir (null: düğme yok). */
    val onImageBrush: ((String) -> Unit)? = null,
)

/** v59 K24 ön ayar kategorisinin adı. */
@Composable
fun presetCategoryLabel(c: com.karapp.drawguidance.data.model.BrushPresets2D.Category): String = stringByName("v59_bpc_" + c.name, c.name)

/** v59 K24 ön ayarın dile göre adı. */
@Composable
fun presetLabel(p: com.karapp.drawguidance.data.model.BrushPresets2D.Preset): String = stringByName(p.nameKey, p.id)

@Composable
private fun stringByName(key: String, fallback: String): String {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val id = remember(key) { ctx.resources.getIdentifier(key, "string", ctx.packageName) }
    return if (id != 0) stringResource(id) else fallback
}

/** v59 K24 ön ayar kartı: ön ayarın ayarlarıyla gerçek iz örneği, temel fırçanın simgesi ve dile göre adı. */
@Composable
private fun PresetCard(p: com.karapp.drawguidance.data.model.BrushPresets2D.Preset, isSelected: Boolean, ink: Color, paper: Color, onClick: () -> Unit, modifier: Modifier) {
    val colors = NeuTheme.colors
    Column(
        modifier = modifier
            .neumorphic(colors, NeuCardShape, elevation = if (isSelected) 3.dp else 6.dp, selected = isSelected)
            .clip(NeuCardShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp)
            .testTag("brush_preset_${p.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrushPreview(
            brushType = p.base, color = ink, paper = paper, opacity = p.opacity, flow = p.flow, strength = p.strength, params = p.params,
            modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(10.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(BrushIcons.of(p.base), contentDescription = null, tint = if (isSelected) colors.accent else colors.content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                presetLabel(p), style = MaterialTheme.typography.labelLarge, color = if (isSelected) colors.accent else colors.content,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}


/** v59 son teslim: ayarlar sekmesinin üstünde "Farklı fırça olarak kaydet" (ad girilir; kişisel fırçalara eklenir). */
@Composable
private fun SaveAsBrushBar(onSave: (String) -> Unit) {
    var naming by remember { androidx.compose.runtime.mutableStateOf(false) }
    var name by remember { androidx.compose.runtime.mutableStateOf("") }
    var saved by remember { androidx.compose.runtime.mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).testTag("brush_save_as_bar"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (naming) {
            com.karapp.drawguidance.ui.components.NeuTextField(name, { name = it }, stringResource(R.string.v59_brush_personal_name), Modifier.weight(1f), fieldModifier = Modifier.testTag("brush_save_as_name"))
            com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v59_tl_save), { onSave(name); naming = false; saved = true }, Modifier.testTag("brush_save_as_ok"), primary = true)
        } else {
            if (saved) Text(stringResource(R.string.v59b_brush_saved), style = MaterialTheme.typography.bodySmall, color = NeuTheme.colors.accent, modifier = Modifier.weight(1f).testTag("brush_save_as_done"))
            else Spacer(Modifier.weight(1f))
            com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v59b_brush_save_as), { naming = true; name = ""; saved = false }, Modifier.testTag("brush_save_as"))
        }
    }
}

/** v59 K14e kişisel fırçalar bölümü: başlık, "Bu fırçayı kaydet" (ad girilir), kartlar (dokun: seç, ×: sil). */
@Composable
private fun PersonalBrushesSection(presets: BrushPresetActions, ink: Color, paper: Color, columns: Int, afterSelect: () -> Unit) {
    val colors = NeuTheme.colors
    var naming by remember { androidx.compose.runtime.mutableStateOf(false) }
    var name by remember { androidx.compose.runtime.mutableStateOf("") }
    Column(Modifier.fillMaxWidth().testTag("brush_personal_section"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // v59 son teslim: kaydetme, yeni fırça ve resimden fırça; ad bir kez sorulur
        var imageNaming by remember { androidx.compose.runtime.mutableStateOf(false) }
        Text(stringResource(R.string.v59_brush_personal), style = MaterialTheme.typography.titleSmall, color = colors.contentMuted, modifier = Modifier.padding(top = 6.dp))
        if (!naming && !imageNaming) @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class) androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.onNewBrush?.let { onNew ->
                com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v59b_brush_new), { onNew(); afterSelect() }, Modifier.testTag("brush_personal_new"), primary = true)
            }
            if (presets.onSavePersonal != null) {
                com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v59b_brush_save_as), { naming = true; name = "" }, Modifier.testTag("brush_personal_save"))
            }
            if (presets.onImageBrush != null) {
                com.karapp.drawguidance.ui.components.NeuButton(stringResource(R.string.v56_image_brush), { imageNaming = true; name = "" }, Modifier.testTag("brush_personal_image"))
            }
        }
        if (naming || imageNaming) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.karapp.drawguidance.ui.components.NeuTextField(name, { name = it }, stringResource(R.string.v59_brush_personal_name), Modifier.weight(1f), fieldModifier = Modifier.testTag("brush_personal_name"))
            com.karapp.drawguidance.ui.components.NeuButton(
                stringResource(if (imageNaming) R.string.v59b_brush_pick_image else R.string.v59_tl_save),
                {
                    if (imageNaming) presets.onImageBrush?.invoke(name) else presets.onSavePersonal?.invoke(name)
                    naming = false; imageNaming = false
                },
                Modifier.testTag("brush_personal_save_ok"), primary = true,
            )
        }
        if (presets.personal.isEmpty()) {
            Text(stringResource(R.string.v59_brush_personal_empty), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
        }
        presets.personal.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { b ->
                    PersonalCard(b, presets.selectedId == "personal:" + b.id, ink, paper, { presets.onSelectPersonal(b.id); afterSelect() }, { presets.onDeletePersonal(b.id) }, Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PersonalCard(
    b: com.karapp.drawguidance.data.model.PersonalBrushes2D.Brush, isSelected: Boolean, ink: Color, paper: Color,
    onClick: () -> Unit, onDelete: () -> Unit, modifier: Modifier,
) {
    val colors = NeuTheme.colors
    Column(
        modifier = modifier
            .neumorphic(colors, NeuCardShape, elevation = if (isSelected) 3.dp else 6.dp, selected = isSelected)
            .clip(NeuCardShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp)
            .testTag("brush_personal_${b.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrushPreview(
            brushType = b.base, color = ink, paper = paper, opacity = b.opacity, flow = b.flow, strength = b.strength, params = b.params,
            modifier = Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(10.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(BrushIcons.of(b.base), contentDescription = null, tint = if (isSelected) colors.accent else colors.content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(b.name, style = MaterialTheme.typography.labelLarge, color = if (isSelected) colors.accent else colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            com.karapp.drawguidance.ui.components.NeuIconButton(
                androidx.compose.material.icons.Icons.Filled.Clear, stringResource(R.string.v59_brush_personal_delete), onDelete,
                size = 26.dp, modifier = Modifier.testTag("brush_personal_delete_${b.id}"),
            )
        }
    }
}

/** v59 K14e arama sonuçları: kişisel fırçalar, ön ayarlar ve fırçalar (adı sorguyu içerenler). */
@Composable
private fun BrushSearchResults(
    query: String, categories: List<BrushCategory>, presets: BrushPresetActions?, selected: BrushType, ink: Color, paper: Color,
    columns: Int, onSelect: (BrushType) -> Unit, afterPreset: () -> Unit,
) {
    val colors = NeuTheme.colors
    val m = com.karapp.drawguidance.data.model.PersonalBrushes2D
    val personal = presets?.personal?.filter { m.matches(it.name, query) }.orEmpty()
    val found = if (presets == null) emptyList() else com.karapp.drawguidance.data.model.BrushPresets2D.all.filter { m.matches(presetLabel(it), query) || m.matches(it.id.replace('_', ' '), query) }
    val types = categories.flatMap { it.brushes }.distinct().filter { m.matches(brushLabel(it), query) }
    Column(Modifier.fillMaxWidth().testTag("brush_search_results"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (personal.isEmpty() && found.isEmpty() && types.isEmpty()) {
            Text(stringResource(R.string.v59_brush_search_none), style = MaterialTheme.typography.bodyMedium, color = colors.contentMuted, modifier = Modifier.testTag("brush_search_none"))
        }
        personal.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { b -> PersonalCard(b, presets?.selectedId == "personal:" + b.id, ink, paper, { presets?.onSelectPersonal?.invoke(b.id); afterPreset() }, { presets?.onDeletePersonal?.invoke(b.id) }, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        found.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { p -> PresetCard(p, p.id == presets?.selectedId, ink, paper, { presets?.onSelect?.invoke(p.id); afterPreset() }, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        types.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { t -> BrushCard(t, presets?.selectedId == null && t == selected, ink, paper, { onSelect(t) }, Modifier.weight(1f).testTag("brush_search_type_${t.name}")) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
