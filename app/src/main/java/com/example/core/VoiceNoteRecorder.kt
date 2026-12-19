package com.example.core

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android MediaRecorder wrapper for short voice notes shared to WhatsApp (.m4a / audio/mp4).
 * Files are written inside cacheDir/exports/ so they are served via our existing FileProvider.
 */
class VoiceNoteRecorder(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var currentFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private val _amplitudeLevel = MutableStateFlow(0f)
    val amplitudeLevel: StateFlow<Float> = _amplitudeLevel.asStateFlow()

    private val _recordedFile = MutableStateFlow<File?>(null)
    val recordedFile: StateFlow<File?> = _recordedFile.asStateFlow()

    fun startRecording(): Result<File> {
        return runCatching {
            stopRecording(keepFile = false)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outputFile = File(exportDir, "jarvis_voicenote_$stamp.m4a")

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outputFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            currentFile = outputFile
            _recordedFile.value = null
            _elapsedSeconds.value = 0
            _amplitudeLevel.value = 0.08f
            _isRecording.value = true

            startPolling()
            outputFile
        }.onFailure {
            cleanupRecorderOnly()
            _isRecording.value = false
            _amplitudeLevel.value = 0f
        }
    }

    private fun startPolling() {
        timerJob?.cancel()
        val startedAt = System.currentTimeMillis()
        timerJob = scope.launch {
            while (_isRecording.value) {
                val secs = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
                _elapsedSeconds.value = secs
                val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp / 22_000f).coerceIn(0.08f, 1f)
                _amplitudeLevel.value = normalized
                delay(120L)
            }
        }
    }

    fun stopRecording(keepFile: Boolean = true): File? {
        timerJob?.cancel()
        timerJob = null
        val wasRecording = _isRecording.value
        _isRecording.value = false
        _amplitudeLevel.value = 0f

        val file = currentFile
        runCatching {
            if (wasRecording) recorder?.stop()
        }
        cleanupRecorderOnly()

        return if (keepFile && file != null && file.exists() && file.length() > 0L) {
            _recordedFile.value = file
            file
        } else {
            file?.let { runCatching { it.delete() } }
            currentFile = null
            _recordedFile.value = null
            null
        }
    }

    fun discard() {
        stopRecording(keepFile = false)
        _recordedFile.value?.let { runCatching { it.delete() } }
        _recordedFile.value = null
        _elapsedSeconds.value = 0
    }

    private fun cleanupRecorderOnly() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }

    fun release() {
        timerJob?.cancel()
        cleanupRecorderOnly()
        _isRecording.value = false
        scope.cancel()
    }
}
