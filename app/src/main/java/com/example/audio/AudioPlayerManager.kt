package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.model.PlaybackState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "AudioPlayerManager"

class AudioPlayerManager(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    fun togglePlayPause(recordingId: String, filePath: String) {
        val current = _playbackState.value
        val activePlayer = mediaPlayer

        if (current.playingRecordingId == recordingId && activePlayer != null) {
            if (current.isPlaying) {
                runCatching { activePlayer.pause() }
                progressJob?.cancel()
                _playbackState.value = current.copy(isPlaying = false)
            } else {
                runCatching { activePlayer.start() }
                _playbackState.value = current.copy(isPlaying = true)
                startProgressPolling(recordingId)
            }
            return
        }

        val file = File(filePath)
        if (!file.exists()) {
            Log.w(TAG, "Audio file does not exist: $filePath")
            stop()
            return
        }

        stop()

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    progressJob?.cancel()
                    _playbackState.value = PlaybackState()
                    releasePlayerOnly()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
                    stop()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playbackState.value = PlaybackState(
                playingRecordingId = recordingId,
                isPlaying = true,
                progress = 0f,
                currentPositionMs = 0,
                durationMs = player.duration.coerceAtLeast(1),
            )
            startProgressPolling(recordingId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start audio playback", e)
            stop()
        }
    }

    private fun startProgressPolling(recordingId: String) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { player.currentPosition }.getOrDefault(0)
                val dur = runCatching { player.duration }.getOrDefault(1).coerceAtLeast(1)
                _playbackState.value = PlaybackState(
                    playingRecordingId = recordingId,
                    isPlaying = true,
                    progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    currentPositionMs = pos,
                    durationMs = dur,
                )
                delay(120L)
            }
        }
    }

    private fun releasePlayerOnly() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        releasePlayerOnly()
        _playbackState.value = PlaybackState()
    }
}
