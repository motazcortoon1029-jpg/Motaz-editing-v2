package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ImportedMediaInfo(
    val uriString: String,
    val displayName: String,
    val durationMs: Long
)

object MediaAssetHelper {

    suspend fun importPickedMedia(
        context: Context,
        sourceUri: Uri,
        subdir: String,
        defaultName: String
    ): Result<ImportedMediaInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedName = queryDisplayName(context, sourceUri) ?: defaultName

            val persisted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    sourceUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            }.getOrDefault(false)

            val finalUri = if (persisted) {
                sourceUri
            } else {
                val targetDir = File(context.filesDir, subdir).apply { mkdirs() }
                val ext = resolvedName.substringAfterLast('.', "").takeIf { it.length in 2..5 } ?: "mp4"
                val destFile = File(targetDir, "${subdir}_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to read selected file.")
                Uri.fromFile(destFile)
            }

            val durationMs = readDurationMs(context, finalUri).coerceAtLeast(1_000L)
            ImportedMediaInfo(
                uriString = finalUri.toString(),
                displayName = resolvedName.substringBeforeLast('.').ifBlank { defaultName },
                durationMs = durationMs
            )
        }
    }

    suspend fun extractThumbnail(context: Context, uriString: String, timeMs: Long = 500L): Bitmap? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                retriever.getFrameAtTime(timeMs * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    private fun readDurationMs(context: Context, uri: Uri): Long {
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

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
