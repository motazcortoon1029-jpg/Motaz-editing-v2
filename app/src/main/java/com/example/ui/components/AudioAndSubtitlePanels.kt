package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.FontCatalog
import com.example.data.model.FontScript
import com.example.data.model.SubtitleAlignment
import com.example.data.model.SubtitleCue
import com.example.data.model.SubtitleLanguageMode
import com.example.data.model.SubtitlePositionPreset
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoProject
import com.example.ui.TranslationUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.LocalCustomFonts
import kotlin.math.roundToInt

@Composable
fun AudioPanel(
    project: VideoProject,
    isRecordingVoiceover: Boolean,
    recordingAmplitude: Float,
    recordingDurationMs: Long,
    onToggleRemoveOriginal: (Boolean) -> Unit,
    onImportBackgroundAudio: (Uri) -> Unit,
    onRemoveBackgroundAudio: () -> Unit,
    onToggleLoopBackgroundAudio: (Boolean) -> Unit,
    onStartVoiceover: () -> Unit,
    onStopVoiceover: () -> Unit,
    onDeleteVoiceover: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var micDeniedMessage by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackgroundAudio(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMessage = false
            onStartVoiceover()
        } else {
            micDeniedMessage = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Strip Original Music / Audio Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                1.dp,
                if (project.removeOriginalAudio) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (project.removeOriginalAudio) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicOff,
                        contentDescription = null,
                        tint = if (project.removeOriginalAudio) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.removeOriginalAudio,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (project.removeOriginalAudio) {
                            strings.origAudioStripped
                        } else {
                            strings.origAudioKeeping
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = project.removeOriginalAudio,
                    onCheckedChange = onToggleRemoveOriginal,
                    colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.testTag("remove_original_audio_switch")
                )
            }
        }

        // 2. Background Audio Track Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.backgroundAudioTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (project.backgroundAudioUri == null) {
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_bg_audio_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.pickBackgroundTrack)
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.backgroundAudioTitle ?: strings.backgroundAudioTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.readyToMix,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) }) {
                                Text(strings.swapTrack)
                            }
                            IconButton(onClick = onRemoveBackgroundAudio) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove audio track")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.loopTrackLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = project.loopBackgroundAudio,
                            onCheckedChange = onToggleLoopBackgroundAudio
                        )
                    }
                }
            }
        }

        // 3. Voiceover Studio Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                1.dp,
                if (isRecordingVoiceover) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = strings.voiceoverBoothTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (isRecordingVoiceover) {
                        Text(
                            text = "REC ${formatTimecode(recordingDurationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                if (isRecordingVoiceover) {
                    val smoothAmp by animateFloatAsState(targetValue = recordingAmplitude, label = "amp")
                    LinearProgressIndicator(
                        progress = { smoothAmp },
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (micDeniedMessage) {
                    Text(
                        text = strings.micPermissionNeeded,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (isRecordingVoiceover) {
                                onStopVoiceover()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    micDeniedMessage = false
                                    onStartVoiceover()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecordingVoiceover) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isRecordingVoiceover) MaterialTheme.colorScheme.onTertiary
                            else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voiceover_record_button")
                    ) {
                        Icon(
                            imageVector = if (isRecordingVoiceover) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isRecordingVoiceover) strings.stopRecording
                            else if (project.voiceoverPath != null) strings.rerecordVoiceover
                            else strings.recordVoiceover
                        )
                    }

                    if (!isRecordingVoiceover && project.voiceoverPath != null) {
                        IconButton(
                            onClick = onDeleteVoiceover,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete voiceover",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                if (!isRecordingVoiceover && project.voiceoverPath != null) {
                    Text(
                        text = strings.voiceoverAttached,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitlesPanel(
    project: VideoProject,
    isPlaceholderTranslation: Boolean,
    translationState: TranslationUiState,
    onSelectPositionPreset: (SubtitlePositionPreset) -> Unit,
    onYFractionChange: (Float) -> Unit,
    onSelectAlignment: (SubtitleAlignment) -> Unit,
    onSelectStyle: (SubtitleStyle) -> Unit,
    onSelectLanguageMode: (SubtitleLanguageMode) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onSelectArabicFont: (String) -> Unit,
    onSelectEnglishFont: (String) -> Unit,
    onImportCustomFont: (Uri, FontScript) -> Unit,
    onAddCue: (Long, Long, String, String) -> Unit,
    onUpdateCue: (String, Long, Long, String, String) -> Unit,
    onDeleteCue: (String) -> Unit,
    onTranslateAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    val customFonts = LocalCustomFonts.current
    var editingCue by remember { mutableStateOf<SubtitleCue?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingFontScript by remember { mutableStateOf(FontScript.ARABIC) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCustomFont(uri, pendingFontScript)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Explicit In-App Notice when Firebase is not enabled
        if (isPlaceholderTranslation) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_ai_notice")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.aiNoticeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.aiNoticeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Subtitle Positioning & Style Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.subtitlePositionTitle,
                    style = MaterialTheme.typography.titleMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubtitlePositionPreset.entries.forEach { preset ->
                        val selected = kotlin.math.abs(project.subtitleYFraction - preset.yFraction) < 0.04f
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPositionPreset(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("subtitle_pos_${preset.name}")
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.verticalPositionLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${(project.subtitleYFraction * 100).roundToInt()}${strings.fromTopSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = project.subtitleYFraction,
                        onValueChange = onYFractionChange,
                        valueRange = 0.08f..0.92f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Text(strings.alignmentLabel, style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleAlignment.entries.forEach { align ->
                        FilterChip(
                            selected = project.subtitleAlignment == align,
                            onClick = { onSelectAlignment(align) },
                            label = { Text(align.label) }
                        )
                    }
                }

                Text(strings.subtitleStyleAndLang, style = MaterialTheme.typography.bodyMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubtitleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = project.subtitleStyle == style,
                            onClick = { onSelectStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleLanguageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = project.subtitleLanguageMode == mode,
                            onClick = { onSelectLanguageMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.fontSizeLabel, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${project.subtitleFontSizeSp.roundToInt()} sp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = project.subtitleFontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 14f..32f
                )
            }
        }

        // Subtitle Fonts Card (All Arabic & English Fonts + Custom .TTF/.OTF)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FontDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.subtitleFontsTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Text(
                    text = strings.arabicFontLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customFonts.filter { it.script == FontScript.ARABIC.name }, key = { it.id }) { custom ->
                        val family = remember(custom.id) {
                            FontCatalog.resolveComposeFontFamily(custom.id, customFonts, ArabicFontFamily)
                        }
                        SubtitleFontChip(
                            name = custom.displayName,
                            sample = "عربي مخصص",
                            fontFamily = family,
                            selected = project.subtitleArabicFontId == custom.id,
                            isRtl = true,
                            onClick = { onSelectArabicFont(custom.id) }
                        )
                    }
                    items(FontCatalog.arabicFonts, key = { it.id }) { opt ->
                        val family = remember(opt.id) {
                            FontCatalog.resolveComposeFontFamily(opt.id, emptyList(), ArabicFontFamily)
                        }
                        SubtitleFontChip(
                            name = opt.displayName,
                            sample = opt.arabicSample,
                            fontFamily = family,
                            selected = project.subtitleArabicFontId == opt.id,
                            isRtl = true,
                            onClick = { onSelectArabicFont(opt.id) }
                        )
                    }
                }

                Text(
                    text = strings.englishFontLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(customFonts.filter { it.script == FontScript.ENGLISH.name }, key = { it.id }) { custom ->
                        val family = remember(custom.id) {
                            FontCatalog.resolveComposeFontFamily(custom.id, customFonts, BodyFontFamily)
                        }
                        SubtitleFontChip(
                            name = custom.displayName,
                            sample = "Custom",
                            fontFamily = family,
                            selected = project.subtitleEnglishFontId == custom.id,
                            isRtl = false,
                            onClick = { onSelectEnglishFont(custom.id) }
                        )
                    }
                    items(FontCatalog.englishFonts, key = { it.id }) { opt ->
                        val family = remember(opt.id) {
                            FontCatalog.resolveComposeFontFamily(opt.id, emptyList(), BodyFontFamily)
                        }
                        SubtitleFontChip(
                            name = opt.displayName,
                            sample = opt.arabicSample,
                            fontFamily = family,
                            selected = project.subtitleEnglishFontId == opt.id,
                            isRtl = false,
                            onClick = { onSelectEnglishFont(opt.id) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingFontScript = FontScript.ARABIC
                            fontPickerLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.importArabicTtf, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingFontScript = FontScript.ENGLISH
                            fontPickerLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.importEnglishTtf, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Subtitle Cues & EN -> AR Translation Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.subtitlesAndTranslationTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${project.subtitleCues.size} ${strings.cuesCountSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_subtitle_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addCue)
                    }

                    Button(
                        onClick = onTranslateAll,
                        enabled = translationState !is TranslationUiState.Translating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("translate_en_ar_button")
                    ) {
                        if (translationState is TranslationUiState.Translating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(strings.translateEnToAr)
                    }
                }

                when (translationState) {
                    is TranslationUiState.Completed -> {
                        Text(
                            text = if (translationState.isPlaceholder) {
                                "Generated ${translationState.translatedCount} sample Arabic translation(s)."
                            } else {
                                "Translated ${translationState.translatedCount} cue(s) to Arabic."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    is TranslationUiState.Error -> {
                        Text(
                            text = translationState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }

                if (project.subtitleCues.isEmpty()) {
                    Text(
                        text = strings.emptySubtitlesHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        project.subtitleCues.forEach { cue ->
                            SubtitleCueRow(
                                cue = cue,
                                arabicFontFamily = FontCatalog.resolveComposeFontFamily(
                                    project.subtitleArabicFontId,
                                    customFonts,
                                    ArabicFontFamily
                                ),
                                onEdit = { editingCue = cue },
                                onDelete = { onDeleteCue(cue.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val suggestedStart = project.subtitleCues.maxOfOrNull { it.endMs }?.coerceAtMost(project.durationMs - 1_000L)
            ?: project.trimStartMs
        val suggestedEnd = (suggestedStart + 3_000L).coerceAtMost(project.durationMs)
        SubtitleCueDialog(
            title = strings.addCueDialogTitle,
            initialStartMs = suggestedStart.coerceAtLeast(0L),
            initialEndMs = suggestedEnd.coerceAtLeast(suggestedStart + 500L),
            initialEnglish = "",
            initialArabic = "",
            maxDurationMs = project.durationMs,
            onDismiss = { showAddDialog = false },
            onSave = { s, e, en, ar ->
                onAddCue(s, e, en, ar)
                showAddDialog = false
            }
        )
    }

    editingCue?.let { cue ->
        SubtitleCueDialog(
            title = strings.editCueDialogTitle,
            initialStartMs = cue.startMs,
            initialEndMs = cue.endMs,
            initialEnglish = cue.englishText,
            initialArabic = cue.arabicText,
            maxDurationMs = project.durationMs,
            onDismiss = { editingCue = null },
            onSave = { s, e, en, ar ->
                onUpdateCue(cue.id, s, e, en, ar)
                editingCue = null
            }
        )
    }
}

@Composable
private fun SubtitleFontChip(
    name: String,
    sample: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    selected: Boolean,
    isRtl: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .width(136.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = sample,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SubtitleCueRow(
    cue: SubtitleCue,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${formatTimecode(cue.startMs)} → ${formatTimecode(cue.endMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (cue.englishText.isNotBlank()) {
                    Text(
                        text = cue.englishText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (cue.arabicText.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = cue.arabicText,
                            fontFamily = arabicFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit subtitle cue")
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete subtitle cue",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SubtitleCueDialog(
    title: String,
    initialStartMs: Long,
    initialEndMs: Long,
    initialEnglish: String,
    initialArabic: String,
    maxDurationMs: Long,
    onDismiss: () -> Unit,
    onSave: (Long, Long, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var startMs by remember { mutableLongStateOf(initialStartMs) }
    var endMs by remember { mutableLongStateOf(initialEndMs) }
    var englishText by remember { mutableStateOf(initialEnglish) }
    var arabicText by remember { mutableStateOf(initialArabic) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.timingPrefix} ${formatTimecode(startMs)} → ${formatTimecode(endMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                RangeSlider(
                    value = (startMs.toFloat() / maxDurationMs.coerceAtLeast(1_000L))..
                        (endMs.toFloat() / maxDurationMs.coerceAtLeast(1_000L)),
                    onValueChange = { range ->
                        startMs = (range.start * maxDurationMs).toLong()
                        endMs = (range.endInclusive * maxDurationMs).toLong()
                    }
                )
                OutlinedTextField(
                    value = englishText,
                    onValueChange = { englishText = it },
                    label = { Text(strings.englishDialogueLabel) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cue_english_input")
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    OutlinedTextField(
                        value = arabicText,
                        onValueChange = { arabicText = it },
                        label = { Text(strings.arabicSubtitleLabel) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cue_arabic_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(startMs, endMs, englishText, arabicText) },
                enabled = englishText.isNotBlank() || arabicText.isNotBlank(),
                modifier = Modifier.testTag("save_cue_button")
            ) {
                Text(strings.saveCue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
