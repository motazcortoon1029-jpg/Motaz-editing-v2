package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.FontCatalog
import com.example.data.model.SubtitleAlignment
import com.example.data.model.SubtitleLanguageMode
import com.example.data.model.SubtitleStyle
import com.example.data.model.VideoProject
import com.example.media.VideoFilterEngine
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.LocalCustomFonts
import kotlinx.coroutines.delay
import java.io.File

@UnstableApi
@Composable
fun VideoPreviewStage(
    project: VideoProject,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val customFonts = LocalCustomFonts.current

    val videoPlayer = remember(project.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }
    val bgAudioPlayer = remember(project.id) {
        ExoPlayer.Builder(context).build()
    }
    val voicePlayer = remember(project.id) {
        ExoPlayer.Builder(context).build()
    }

    var isPlaying by remember { mutableStateOf(false) }
    var currentPosInTrimMs by remember { mutableLongStateOf(0L) }

    // Update trimmed media item when source or trim points change
    LaunchedEffect(project.sourceVideoUri, project.trimStartMs, project.trimEndMs) {
        val wasPlaying = videoPlayer.isPlaying
        val clippedItem = MediaItem.Builder()
            .setUri(Uri.parse(project.sourceVideoUri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(project.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(project.trimEndMs.coerceAtLeast(project.trimStartMs + 500L))
                    .build()
            )
            .build()
        videoPlayer.setMediaItem(clippedItem)
        videoPlayer.prepare()
        if (wasPlaying) videoPlayer.play()
    }

    // Apply real-time Media3 GL video effects whenever filter parameters change
    LaunchedEffect(
        project.contrast,
        project.saturation,
        project.lightness,
        project.isGrayscale,
        project.isInverted
    ) {
        val effects = VideoFilterEngine.buildVideoEffects(
            context = context,
            project = project,
            includeSubtitles = false
        )
        videoPlayer.setVideoEffects(effects)
    }

    // Mute or unmute original video audio
    LaunchedEffect(project.removeOriginalAudio) {
        videoPlayer.volume = if (project.removeOriginalAudio) 0f else 1f
    }

    // Load background audio track
    LaunchedEffect(project.backgroundAudioUri, project.loopBackgroundAudio) {
        val uriStr = project.backgroundAudioUri
        if (uriStr.isNullOrBlank()) {
            bgAudioPlayer.stop()
            bgAudioPlayer.clearMediaItems()
        } else {
            bgAudioPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)))
            bgAudioPlayer.repeatMode = if (project.loopBackgroundAudio) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            bgAudioPlayer.prepare()
            if (videoPlayer.isPlaying) {
                bgAudioPlayer.seekTo(videoPlayer.currentPosition)
                bgAudioPlayer.play()
            }
        }
    }

    // Load voiceover track
    LaunchedEffect(project.voiceoverPath) {
        val path = project.voiceoverPath
        if (path.isNullOrBlank() || !File(path).exists()) {
            voicePlayer.stop()
            voicePlayer.clearMediaItems()
        } else {
            voicePlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            voicePlayer.prepare()
            if (videoPlayer.isPlaying) {
                voicePlayer.seekTo(videoPlayer.currentPosition)
                voicePlayer.play()
            }
        }
    }

    // Poll playhead position & sync auxiliary audio tracks
    LaunchedEffect(videoPlayer) {
        while (true) {
            isPlaying = videoPlayer.isPlaying
            currentPosInTrimMs = videoPlayer.currentPosition.coerceAtLeast(0L)
            if (isPlaying) {
                if (bgAudioPlayer.mediaItemCount > 0 && !bgAudioPlayer.isPlaying && bgAudioPlayer.playbackState == Player.STATE_READY) {
                    bgAudioPlayer.seekTo(currentPosInTrimMs)
                    bgAudioPlayer.play()
                }
                if (voicePlayer.mediaItemCount > 0 && !voicePlayer.isPlaying && voicePlayer.playbackState == Player.STATE_READY && currentPosInTrimMs < voicePlayer.duration) {
                    voicePlayer.seekTo(currentPosInTrimMs)
                    voicePlayer.play()
                }
            } else {
                if (bgAudioPlayer.isPlaying) bgAudioPlayer.pause()
                if (voicePlayer.isPlaying) voicePlayer.pause()
            }
            delay(80)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            bgAudioPlayer.release()
            voicePlayer.release()
        }
    }

    val trimmedDurationMs = (project.trimEndMs - project.trimStartMs).coerceAtLeast(500L)
    val timelineAbsoluteMs = project.trimStartMs + currentPosInTrimMs
    val activeCue = project.subtitleCues.firstOrNull { cue ->
        timelineAbsoluteMs in cue.startMs..cue.endMs
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .clip(MaterialTheme.shapes.large)
                .background(Color.Black)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = videoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Live Positioned Subtitle Overlay Preview
            if (activeCue != null) {
                val displayText = VideoFilterEngine.formatSubtitleText(
                    activeCue,
                    project.subtitleLanguageMode
                )
                if (displayText.isNotBlank()) {
                    val horizontalBias = when (project.subtitleAlignment) {
                        SubtitleAlignment.LEFT -> -0.85f
                        SubtitleAlignment.CENTER -> 0f
                        SubtitleAlignment.RIGHT_RTL -> 0.85f
                    }
                    val verticalBias = (project.subtitleYFraction * 2f - 1f).coerceIn(-0.88f, 0.88f)
                    val isRtl = project.subtitleLanguageMode != SubtitleLanguageMode.ENGLISH_ONLY

                    val subtitleFontFamily = remember(
                        project.subtitleLanguageMode,
                        project.subtitleArabicFontId,
                        project.subtitleEnglishFontId,
                        customFonts
                    ) {
                        if (project.subtitleLanguageMode == SubtitleLanguageMode.ENGLISH_ONLY) {
                            FontCatalog.resolveComposeFontFamily(
                                project.subtitleEnglishFontId,
                                customFonts,
                                BodyFontFamily
                            )
                        } else {
                            FontCatalog.resolveComposeFontFamily(
                                project.subtitleArabicFontId,
                                customFonts,
                                ArabicFontFamily
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = BiasAlignment(horizontalBias, verticalBias)
                    ) {
                        LiveSubtitleBadge(
                            text = displayText,
                            style = project.subtitleStyle,
                            alignment = project.subtitleAlignment,
                            fontSizeSp = (project.subtitleFontSizeSp * 0.78f).coerceIn(13f, 26f),
                            fontFamily = subtitleFontFamily,
                            isRtl = isRtl
                        )
                    }
                }
            }

            // Status overlay chips (audio strip & active filter)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (project.removeOriginalAudio) {
                    Surface(
                        color = Color(0xBB141820),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = strings.origMutedChip,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                if (project.filterPreset.name != "ORIGINAL") {
                    Surface(
                        color = Color(0xBB141820),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = project.filterPreset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Studio Transport Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (videoPlayer.isPlaying) {
                        videoPlayer.pause()
                        bgAudioPlayer.pause()
                        voicePlayer.pause()
                    } else {
                        val pos = videoPlayer.currentPosition.coerceAtLeast(0L)
                        videoPlayer.play()
                        if (bgAudioPlayer.mediaItemCount > 0) {
                            bgAudioPlayer.seekTo(pos)
                            bgAudioPlayer.play()
                        }
                        if (voicePlayer.mediaItemCount > 0 && pos < voicePlayer.duration) {
                            voicePlayer.seekTo(pos)
                            voicePlayer.play()
                        }
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("play_pause_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Text(
                text = formatTimecode(currentPosInTrimMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Slider(
                value = (currentPosInTrimMs.toFloat() / trimmedDurationMs.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val targetMs = (frac * trimmedDurationMs).toLong()
                    videoPlayer.seekTo(targetMs)
                    if (bgAudioPlayer.mediaItemCount > 0) bgAudioPlayer.seekTo(targetMs)
                    if (voicePlayer.mediaItemCount > 0) voicePlayer.seekTo(targetMs)
                    currentPosInTrimMs = targetMs
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.weight(1f)
            )

            Text(
                text = formatTimecode(trimmedDurationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            IconButton(
                onClick = {
                    videoPlayer.seekTo(0L)
                    if (bgAudioPlayer.mediaItemCount > 0) bgAudioPlayer.seekTo(0L)
                    if (voicePlayer.mediaItemCount > 0) voicePlayer.seekTo(0L)
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Restart clip",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveSubtitleBadge(
    text: String,
    style: SubtitleStyle,
    alignment: SubtitleAlignment,
    fontSizeSp: Float,
    fontFamily: FontFamily,
    isRtl: Boolean
) {
    val textAlign = when (alignment) {
        SubtitleAlignment.LEFT -> TextAlign.Start
        SubtitleAlignment.CENTER -> TextAlign.Center
        SubtitleAlignment.RIGHT_RTL -> TextAlign.End
    }
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        when (style) {
            SubtitleStyle.CINEMA_BOX -> {
                Surface(
                    color = Color(0xBB0B0D11),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = text,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSizeSp.sp,
                        color = Color.White,
                        textAlign = textAlign,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            SubtitleStyle.PILL_BADGE -> {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = text,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSizeSp.sp,
                        color = Color(0xFF0B0D11),
                        textAlign = textAlign,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            SubtitleStyle.BOLD_OUTLINE -> {
                Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSizeSp.sp,
                        color = Color.White,
                        textAlign = textAlign,
                        shadow = Shadow(
                            color = Color.Black,
                            offset = Offset(2f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
