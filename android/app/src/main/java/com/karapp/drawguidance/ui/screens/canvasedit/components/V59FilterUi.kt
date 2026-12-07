package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.image.FilterKind
import com.karapp.drawguidance.content.image.FilterSpec
import com.karapp.drawguidance.content.image.GradientMap
import com.karapp.drawguidance.content.image.ImageFilters
import com.karapp.drawguidance.data.billing.PremiumFeature
import com.karapp.drawguidance.data.billing.PremiumRules
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuSlider
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v59 C6 filtre adı. */
@Composable
fun filterLabel(kind: FilterKind): String = stringResource(
    when (kind) {
        FilterKind.NONE -> R.string.v52_photo_none
        FilterKind.MOTION_BLUR -> R.string.v59_filter_motion_blur
        FilterKind.PERSPECTIVE_BLUR -> R.string.v59_filter_perspective_blur
        FilterKind.BLOOM -> R.string.v59_filter_bloom
        FilterKind.GLITCH -> R.string.v59_filter_glitch
        FilterKind.CHROMATIC -> R.string.v59_filter_chromatic
    },
)

/** v59 C6 hazır gradyan haritanın adı. */
@Composable
fun gradientLabel(id: String): String = stringResource(
    when (id) {
        "noir" -> R.string.v59_gm_noir
        "sunset" -> R.string.v59_gm_sunset
        "ocean" -> R.string.v59_gm_ocean
        "neon" -> R.string.v59_gm_neon
        "forest" -> R.string.v59_gm_forest
        "fire" -> R.string.v59_gm_fire
        "lavender" -> R.string.v59_gm_lavender
        else -> R.string.v59_gm_sepia
    },
)

@Composable
private fun V59Slider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, suffix: String = "", onEnd: () -> Unit, onChange: (Float) -> Unit) {
    Column(Modifier.testTag(tag)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                if (suffix.isNotEmpty()) "${value.toInt()}$suffix" else "%d".format((value * 100).toInt()),
                style = MaterialTheme.typography.labelMedium, color = NeuTheme.colors.contentMuted,
            )
        }
        NeuSlider(value, onChange, range, onValueChangeFinished = onEnd)
    }
}

/**
 * v59 C6 filtreler (Procreate'teki gibi): hareket bulanıklığı (yön), perspektif bulanıklığı (merkez), ışıma, glitch
 * (yeni rastgelelik) ve renk sapması. Free kullanıcıda Premium filtreler kilitli gösterilir.
 */
@Composable
fun FilterControls(spec: FilterSpec, onChange: (key: String, FilterSpec) -> Unit, onEnd: () -> Unit = {}) {
    val premium = com.karapp.drawguidance.ui.premium.LocalPremium.current
    val advLocked = premium.locked(PremiumFeature.IMAGE_EFFECTS_ADVANCED)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("v59_filters")) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterKind.entries.forEach { k ->
                val locked = advLocked && PremiumRules.isAdvancedPhotoFilter(k)
                NeuChip(
                    filterLabel(k), spec.kind == k,
                    { if (!locked || premium.request(PremiumFeature.IMAGE_EFFECTS_ADVANCED)) onChange("filter_kind", spec.copy(kind = k)) },
                    Modifier.testTag("v59_filter_${k.name}"),
                )
            }
        }
        if (spec.kind == FilterKind.NONE) {
            Text(stringResource(R.string.v59_filter_hint), style = MaterialTheme.typography.labelSmall, color = NeuTheme.colors.contentMuted)
            return@Column
        }
        V59Slider(stringResource(R.string.v59_filter_amount), spec.amount, 0f..1f, "v59_filter_amount", onEnd = onEnd) { onChange("filter_amount", spec.copy(amount = it)) }
        when (spec.kind) {
            FilterKind.MOTION_BLUR ->
                V59Slider(stringResource(R.string.v59_filter_angle), spec.angle, 0f..180f, "v59_filter_angle", "°", onEnd) { onChange("filter_angle", spec.copy(angle = it)) }
            FilterKind.PERSPECTIVE_BLUR, FilterKind.CHROMATIC -> {
                V59Slider(stringResource(R.string.v59_filter_center_x), spec.cx, 0f..1f, "v59_filter_cx", onEnd = onEnd) { onChange("filter_cx", spec.copy(cx = it)) }
                V59Slider(stringResource(R.string.v59_filter_center_y), spec.cy, 0f..1f, "v59_filter_cy", onEnd = onEnd) { onChange("filter_cy", spec.copy(cy = it)) }
            }
            FilterKind.GLITCH ->
                NeuButton(stringResource(R.string.v59_filter_reseed), { onChange("filter_seed", spec.copy(seed = spec.seed % 9973 + 1)) }, Modifier.testTag("v59_filter_reseed"))
            else -> Unit
        }
    }
}

/** v59 C6 gradyan harita: hazır haritalar (renk şeridiyle) ve güç. */
@Composable
fun GradientMapControls(map: GradientMap?, onChange: (key: String, GradientMap?) -> Unit, onEnd: () -> Unit = {}) {
    val colors = NeuTheme.colors
    val premium = com.karapp.drawguidance.ui.premium.LocalPremium.current
    val advLocked = premium.locked(PremiumFeature.IMAGE_EFFECTS_ADVANCED)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("v59_gradient_maps")) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuChip(stringResource(R.string.v52_photo_none), map == null, { onChange("gm", null) }, Modifier.testTag("v59_gm_none"))
            ImageFilters.PRESETS.forEach { p ->
                val sel = map?.id == p.id
                val locked = advLocked && PremiumRules.isAdvancedGradient(p.id)
                Column(
                    Modifier.width(76.dp).clip(RoundedCornerShape(10.dp))
                        .border(if (sel) 2.dp else 1.dp, if (sel) colors.accent else colors.contentMuted.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) {
                            if (!locked || premium.request(PremiumFeature.IMAGE_EFFECTS_ADVANCED)) onChange("gm", p.withStrength(map?.strength ?: 1f))
                        }
                        .padding(6.dp).testTag("v59_gm_${p.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(*p.stops.map { (t, c) -> t to Color(c) }.toTypedArray())),
                    ) { if (locked) com.karapp.drawguidance.ui.premium.PremiumLockBadge(Modifier.align(Alignment.CenterEnd)) }
                    Text(gradientLabel(p.id), style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center,
                        color = if (sel) colors.accent else colors.content, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (map != null) {
            V59Slider(stringResource(R.string.v59_gm_strength), map.strength, 0f..1f, "v59_gm_strength", onEnd = onEnd) { onChange("gm_strength", map.withStrength(it)) }
        } else {
            Text(stringResource(R.string.v59_gm_hint), style = MaterialTheme.typography.labelSmall, color = colors.contentMuted)
        }
    }
}
