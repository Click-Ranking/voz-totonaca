package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

private const val TAG = "AudioRecorderManager"
private const val AUDIO_SAMPLE_RATE = 16_000
private const val AUDIO_BIT_RATE = 48_000
private const val MAX_AMPLITUDE_REFERENCE = 32_767f

data class RecordedAudioFile(
    val file: File,
    val durationSeconds: Int,
)

class AudioRecorderManager(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var startTimeMillis: Long = 0L

    val recordingsDir: File by lazy {
        File(context.filesDir, "recordings").apply { mkdirs() }
    }

    fun startRecording(): File {
        releaseRecorderSafely()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outputFile = File(recordingsDir, "totonaco_$timestamp.m4a")

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(AUDIO_SAMPLE_RATE)
                setAudioEncodingBitRate(AUDIO_BIT_RATE)
                setAudioChannels(1)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            activeFile = outputFile
            startTimeMillis = System.currentTimeMillis()
            return outputFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaRecorder", e)
            runCatching { recorder.release() }
            runCatching { outputFile.delete() }
            mediaRecorder = null
            activeFile = null
            throw e
        }
    }

    fun readNormalizedAmplitude(): Float {
        val recorder = mediaRecorder ?: return 0.08f
        return try {
            val raw = recorder.maxAmplitude.coerceAtLeast(0).toFloat()
            // Square-root compression keeps soft speech visible while capping loud peaks.
            val normalized = sqrt((raw / MAX_AMPLITUDE_REFERENCE).coerceIn(0f, 1f))
            normalized.coerceIn(0.08f, 1f)
        } catch (e: Exception) {
            0.08f
        }
    }

    fun elapsedSeconds(): Int {
        if (startTimeMillis == 0L) return 0
        return ((System.currentTimeMillis() - startTimeMillis) / 1000L).toInt().coerceAtLeast(0)
    }

    fun stopRecording(): RecordedAudioFile? {
        val recorder = mediaRecorder ?: return null
        val file = activeFile
        val elapsedMs = (System.currentTimeMillis() - startTimeMillis).coerceAtLeast(0L)
        val durationSec = (elapsedMs / 1000L).toInt().coerceAtLeast(1)

        mediaRecorder = null
        activeFile = null
        startTimeMillis = 0L

        return try {
            recorder.stop()
            recorder.release()
            if (file != null && file.exists() && file.length() > 0L && elapsedMs >= 900L) {
                RecordedAudioFile(file = file, durationSeconds = durationSec)
            } else {
                runCatching { file?.delete() }
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop MediaRecorder cleanly", e)
            runCatching { recorder.release() }
            runCatching { file?.delete() }
            null
        }
    }

    fun cancelRecording() {
        val fileToDelete = activeFile
        releaseRecorderSafely()
        runCatching { fileToDelete?.delete() }
    }

    fun releaseRecorderSafely() {
        val recorder = mediaRecorder
        mediaRecorder = null
        activeFile = null
        startTimeMillis = 0L
        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }
}
