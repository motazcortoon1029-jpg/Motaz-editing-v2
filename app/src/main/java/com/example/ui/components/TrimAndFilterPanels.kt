package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FilterPreset
import com.example.data.model.VideoProject
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.roundToInt

@Composable
fun TrimPanel(
    project: VideoProject,
    onTrimChanged: (Long, Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val totalMs = project.durationMs.coerceAtLeast(1_000L)
    val startFraction = (project.trimStartMs.toFloat() / totalMs).coerceIn(0f, 1f)
    val endFraction = (project.trimEndMs.toFloat() / totalMs).coerceIn(startFraction, 1f)
    val selectedDuration = (project.trimEndMs - project.trimStartMs).coerceAtLeast(500L)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.clipTrimmingTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                TextButton(
                    onClick = { onTrimChanged(0L, totalMs) },
                    modifier = Modifier.testTag("reset_trim_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.reset)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TimeBadge(label = strings.trimIn, timecode = formatTimecode(project.trimStartMs))
                TimeBadge(
                    label = strings.trimOutput,
                    timecode = formatTimecode(selectedDuration),
                    accentColor = MaterialTheme.colorScheme.secondary
                )
                TimeBadge(label = strings.trimOut, timecode = formatTimecode(project.trimEndMs))
            }

            RangeSlider(
                value = startFraction..endFraction,
                onValueChange = { range ->
                    val newStart = (range.start * totalMs).toLong()
                    val newEnd = (range.endInclusive * totalMs).toLong()
                    onTrimChanged(newStart, newEnd)
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.testTag("trim_range_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onTrimChanged(project.trimStartMs + 500L, project.trimEndMs) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+0.5s ${strings.trimIn}", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onTrimChanged(project.trimStartMs, project.trimEndMs - 500L) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("-0.5s ${strings.trimOut}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TimeBadge(
    label: String,
    timecode: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = timecode,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FiltersPanel(
    project: VideoProject,
    onSelectPreset: (FilterPreset) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onLightnessChange: (Float) -> Unit,
    onToggleGrayscale: (Boolean) -> Unit,
    onToggleInverted: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.stylizePresetsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(FilterPreset.entries) { preset ->
                        val selected = project.filterPreset == preset
                        FilterPresetChip(
                            preset = preset,
                            selected = selected,
                            onClick = { onSelectPreset(preset) }
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.fineGradingTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                GradeSlider(
                    label = strings.contrastLabel,
                    valueText = "${(project.contrast * 100).roundToInt()}%",
                    value = project.contrast,
                    valueRange = -0.8f..0.9f,
                    onValueChange = onContrastChange
                )

                GradeSlider(
                    label = strings.saturationLabel,
                    valueText = "${project.saturation.roundToInt()}",
                    value = project.saturation,
                    valueRange = -100f..100f,
                    onValueChange = onSaturationChange
                )

                GradeSlider(
                    label = strings.exposureLabel,
                    valueText = "${project.lightness.roundToInt()}",
                    value = project.lightness,
                    valueRange = -50f..50f,
                    onValueChange = onLightnessChange
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.monochromeLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = project.isGrayscale,
                        onCheckedChange = onToggleGrayscale,
                        colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.xrayLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = project.isInverted,
                        onCheckedChange = onToggleInverted,
                        colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPresetChip(
    preset: FilterPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatchBrush = when (preset) {
        FilterPreset.ORIGINAL -> Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF64748B)))
        FilterPreset.STARK_MONO -> Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFFFFFFFF)))
        FilterPreset.CRISP_HD -> Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFFF59E0B)))
        FilterPreset.CINEMA_NOIR -> Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFFA1A1AA)))
        FilterPreset.VIBRANT_SOCIAL -> Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF2CE6C8)))
        FilterPreset.RETRO_INVERTED -> Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFFEF4444)))
    }

    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .width(126.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("filter_preset_${preset.name}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(swatchBrush)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
            )
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GradeSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}
