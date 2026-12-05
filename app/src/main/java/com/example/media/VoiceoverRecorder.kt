package com.example.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class VoiceoverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var meterJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitudeNormalized = MutableStateFlow(0f)
    val amplitudeNormalized: StateFlow<Float> = _amplitudeNormalized.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    fun startRecording(projectId: String, scope: CoroutineScope): Result<String> {
        return runCatching {
            stopRecordingInternal()
            val voiceDir = File(context.filesDir, "voiceovers").apply { mkdirs() }
            val outFile = File(voiceDir, "voice_${projectId}_${System.currentTimeMillis()}.m4a")

            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }

            recorder = mediaRecorder
            currentFile = outFile
            _isRecording.value = true
            val startMs = System.currentTimeMillis()
            _recordingDurationMs.value = 0L

            meterJob = scope.launch {
                while (isActive && _isRecording.value) {
                    val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    _amplitudeNormalized.value = (amp / 24_000f).coerceIn(0.05f, 1f)
                    _recordingDurationMs.value = System.currentTimeMillis() - startMs
                    delay(80)
                }
            }

            outFile.absolutePath
        }
    }

    fun stopRecording(): String? {
        val path = currentFile?.absolutePath
        stopRecordingInternal()
        return path
    }

    private fun stopRecordingInternal() {
        meterJob?.cancel()
        meterJob = null
        _isRecording.value = false
        _amplitudeNormalized.value = 0f

        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        recorder = null
    }

    fun release() {
        stopRecordingInternal()
    }
}
