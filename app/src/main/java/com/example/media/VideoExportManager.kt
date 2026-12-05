package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.ExportCodec
import com.example.data.model.ExportResolution
import com.example.data.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ExportState {
    data object Idle : ExportState
    data class Rendering(val progressPercent: Int) : ExportState
    data class Completed(
        val filePath: String,
        val fileSizeBytes: Long,
        val durationMs: Long,
        val savedToGalleryUri: String? = null
    ) : ExportState
    data class Failed(val message: String) : ExportState
}

@UnstableApi
class VideoExportManager(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    fun startExport(
        project: VideoProject,
        resolution: ExportResolution,
        codec: ExportCodec,
        customFonts: List<com.example.data.model.CustomFontEntry> = emptyList(),
        onStateChanged: (ExportState) -> Unit
    ) {
        cancelExport()

        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = project.title
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(24)
            .ifEmpty { "motaz_edit" }
        val outputFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val videoEffects = VideoFilterEngine.buildVideoEffects(
            context = context,
            project = project,
            includeSubtitles = true,
            customFonts = customFonts,
            targetHeight = resolution.targetHeight
        )

        val trimmedDurationMs = (project.trimEndMs - project.trimStartMs).coerceAtLeast(500L)

        val videoMediaItem = MediaItem.Builder()
            .setUri(Uri.parse(project.sourceVideoUri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(project.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(project.trimEndMs.coerceAtLeast(project.trimStartMs + 500L))
                    .build()
            )
            .build()

        val editedVideo = EditedMediaItem.Builder(videoMediaItem)
            .setRemoveAudio(project.removeOriginalAudio)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        val sequences = mutableListOf<EditedMediaItemSequence>()
        val videoSequence = if (project.removeOriginalAudio) {
            EditedMediaItemSequence.withVideoFrom(listOf(editedVideo))
        } else {
            EditedMediaItemSequence.withAudioAndVideoFrom(listOf(editedVideo))
        }
        sequences.add(videoSequence)

        project.backgroundAudioUri?.let { audioUriStr ->
            val audioDuration = readDurationMs(Uri.parse(audioUriStr))
            val clipEnd = if (audioDuration > 0L) minOf(audioDuration, trimmedDurationMs) else trimmedDurationMs
            val bgMediaItem = MediaItem.Builder()
                .setUri(Uri.parse(audioUriStr))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(clipEnd.coerceAtLeast(500L))
                        .build()
                )
                .build()
            val bgEdited = EditedMediaItem.Builder(bgMediaItem).build()
            val bgSequence = EditedMediaItemSequence.withAudioFrom(listOf(bgEdited))
                .buildUpon()
                .setIsLooping(project.loopBackgroundAudio && audioDuration in 1L until trimmedDurationMs)
                .build()
            sequences.add(bgSequence)
        }

        project.voiceoverPath?.let { voicePath ->
            val voiceFile = File(voicePath)
            if (voiceFile.exists()) {
                val voiceUri = Uri.fromFile(voiceFile)
                val voiceDuration = readDurationMs(voiceUri)
                val clipEnd = if (voiceDuration > 0L) minOf(voiceDuration, trimmedDurationMs) else trimmedDurationMs
                val voiceMediaItem = MediaItem.Builder()
                    .setUri(voiceUri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(clipEnd.coerceAtLeast(500L))
                            .build()
                    )
                    .build()
                val voiceEdited = EditedMediaItem.Builder(voiceMediaItem).build()
                sequences.add(EditedMediaItemSequence.withAudioFrom(listOf(voiceEdited)))
            }
        }

        val composition = Composition.Builder(sequences).build()
        val mimeType = when (codec) {
            ExportCodec.H264 -> MimeTypes.VIDEO_H264
            ExportCodec.HEVC -> MimeTypes.VIDEO_H265
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(mimeType)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopPolling()
                    activeTransformer = null
                    val sizeBytes = outputFile.length()
                    onStateChanged(
                        ExportState.Completed(
                            filePath = outputFile.absolutePath,
                            fileSizeBytes = sizeBytes,
                            durationMs = trimmedDurationMs
                        )
                    )
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopPolling()
                    activeTransformer = null
                    onStateChanged(
                        ExportState.Failed(
                            exportException.localizedMessage ?: "Export failed during video rendering."
                        )
                    )
                }
            })
            .build()

        activeTransformer = transformer
        onStateChanged(ExportState.Rendering(0))
        transformer.start(composition, outputFile.absolutePath)

        val progressHolder = ProgressHolder()
        val poller = object : Runnable {
            override fun run() {
                val current = activeTransformer ?: return
                val state = current.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onStateChanged(ExportState.Rendering(progressHolder.progress.coerceIn(0, 99)))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = poller
        mainHandler.postDelayed(poller, 250L)
    }

    fun cancelExport() {
        stopPolling()
        activeTransformer?.cancel()
        activeTransformer = null
    }

    private fun stopPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun readDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun saveToGallery(filePath: String, displayName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(filePath)
            require(source.exists()) { "Exported video file not found." }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/MotazEditing")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry.")

            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            } ?: error("Could not open gallery output stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            uri.toString()
        }
    }

    fun buildShareIntent(filePath: String, targetPackage: String? = null): Intent {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Edited with Motaz Editing")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (targetPackage != null) {
            val targeted = Intent(baseIntent).setPackage(targetPackage)
            if (targeted.resolveActivity(context.packageManager) != null) {
                return targeted
            }
        }
        return Intent.createChooser(baseIntent, "Share Video")
    }
}
