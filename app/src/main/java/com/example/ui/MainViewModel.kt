package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.OfflineException
import com.example.ai.TotonacTranslatorRepository
import com.example.audio.AudioPlayerManager
import com.example.audio.AudioRecorderManager
import com.example.data.RecordingHistoryStore
import com.example.model.AnalysisUiState
import com.example.model.AppTab
import com.example.model.MainUiState
import com.example.model.SavedRecording
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val MAX_RECORDING_SECONDS = 120
private const val AMPLITUDE_POLL_MS = 85L
private const val WAVEFORM_BAR_COUNT = 36

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val recorder = AudioRecorderManager(appContext)
    private val player = AudioPlayerManager(viewModelScope)
    private val historyStore = RecordingHistoryStore(appContext)
    private val translator = TotonacTranslatorRepository(appContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var meteringJob: Job? = null
    private var analysisJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = historyStore.loadRecordings()
            _uiState.update { it.copy(savedRecordings = saved) }
        }
        viewModelScope.launch {
            player.playbackState.collect { playback ->
                _uiState.update { it.copy(playbackState = playback) }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun startRecording() {
        if (_uiState.value.analysisState is AnalysisUiState.Recording ||
            _uiState.value.analysisState is AnalysisUiState.Analyzing
        ) {
            return
        }

        player.stop()

        try {
            recorder.startRecording()
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Recording,
                    recordingDurationSeconds = 0,
                    amplitudeHistory = List(WAVEFORM_BAR_COUNT) { 0.08f },
                    autoStopNotice = false,
                )
            }
            startMeteringLoop()
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start recording", e)
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        message = e.localizedMessage
                            ?: "No se pudo iniciar el micrófono. Verifica que no esté en uso por otra app.",
                    ),
                )
            }
        }
    }

    private fun startMeteringLoop() {
        meteringJob?.cancel()
        meteringJob = viewModelScope.launch {
            while (isActive) {
                val amp = recorder.readNormalizedAmplitude()
                val elapsed = recorder.elapsedSeconds()
                _uiState.update { state ->
                    val nextHistory = (state.amplitudeHistory.drop(1) + amp)
                        .takeLast(WAVEFORM_BAR_COUNT)
                    state.copy(
                        recordingDurationSeconds = elapsed,
                        amplitudeHistory = nextHistory,
                    )
                }
                if (elapsed >= MAX_RECORDING_SECONDS) {
                    stopRecordingAndTranslate(autoStopped = true)
                    break
                }
                delay(AMPLITUDE_POLL_MS)
            }
        }
    }

    fun stopRecordingAndTranslate(autoStopped: Boolean = false) {
        meteringJob?.cancel()
        meteringJob = null

        val recorded = recorder.stopRecording()
        if (recorded == null) {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        message = appContext.getString(R.string.error_audio_too_short),
                    ),
                    recordingDurationSeconds = 0,
                    amplitudeHistory = List(WAVEFORM_BAR_COUNT) { 0.08f },
                    autoStopNotice = false,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                lastRecordingPath = recorded.file.absolutePath,
                lastRecordingDurationSeconds = recorded.durationSeconds,
                autoStopNotice = autoStopped,
            )
        }
        analyzeAudioFile(recorded.file, recorded.durationSeconds)
    }

    fun cancelRecording() {
        meteringJob?.cancel()
        meteringJob = null
        recorder.cancelRecording()
        _uiState.update {
            it.copy(
                analysisState = AnalysisUiState.Idle,
                recordingDurationSeconds = 0,
                amplitudeHistory = List(WAVEFORM_BAR_COUNT) { 0.08f },
                autoStopNotice = false,
            )
        }
    }

    fun resetToReady() {
        player.stop()
        _uiState.update {
            it.copy(
                analysisState = AnalysisUiState.Idle,
                recordingDurationSeconds = 0,
                amplitudeHistory = List(WAVEFORM_BAR_COUNT) { 0.08f },
                autoStopNotice = false,
            )
        }
    }

    fun retryLastTranslation() {
        val errorState = _uiState.value.analysisState as? AnalysisUiState.Error
        val path = errorState?.retryAudioPath ?: _uiState.value.lastRecordingPath ?: return
        val duration = if (errorState != null && errorState.retryDurationSeconds > 0) {
            errorState.retryDurationSeconds
        } else {
            _uiState.value.lastRecordingDurationSeconds
        }
        val file = File(path)
        if (!file.exists()) {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        message = "El archivo de audio ya no está disponible. Graba uno nuevo.",
                    ),
                )
            }
            return
        }
        analyzeAudioFile(file, duration)
    }

    private fun analyzeAudioFile(file: File, durationSeconds: Int) {
        analysisJob?.cancel()
        _uiState.update {
            it.copy(
                analysisState = AnalysisUiState.Analyzing(
                    audioFilePath = file.absolutePath,
                    durationSeconds = durationSeconds,
                ),
            )
        }

        analysisJob = viewModelScope.launch {
            try {
                val result = translator.transcribeAndTranslate(file)
                val recording = SavedRecording(
                    id = UUID.randomUUID().toString(),
                    audioFilePath = file.absolutePath,
                    timestampMillis = System.currentTimeMillis(),
                    durationSeconds = durationSeconds,
                    result = result,
                )
                val updatedHistory = historyStore.saveRecording(recording)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Success(recording),
                        savedRecordings = updatedHistory,
                        autoStopNotice = false,
                    )
                }
            } catch (e: OfflineException) {
                Log.w(TAG, "No internet connection during translation", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            message = appContext.getString(R.string.error_no_internet),
                            retryAudioPath = file.absolutePath,
                            retryDurationSeconds = durationSeconds,
                        ),
                        autoStopNotice = false,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            message = appContext.getString(R.string.error_timeout),
                            retryAudioPath = file.absolutePath,
                            retryDurationSeconds = durationSeconds,
                        ),
                        autoStopNotice = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Model returned empty or invalid response", e)
                val msg = if (e.message == "EMPTY_RESPONSE") {
                    appContext.getString(R.string.error_empty_response)
                } else {
                    e.localizedMessage ?: "Respuesta inesperada del servicio."
                }
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            message = msg,
                            retryAudioPath = file.absolutePath,
                            retryDurationSeconds = durationSeconds,
                        ),
                        autoStopNotice = false,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            message = e.localizedMessage
                                ?: "Error al conectar con el servicio de traducción.",
                            retryAudioPath = file.absolutePath,
                            retryDurationSeconds = durationSeconds,
                        ),
                        autoStopNotice = false,
                    )
                }
            }
        }
    }

    fun togglePlayback(recordingId: String, filePath: String) {
        player.togglePlayPause(recordingId, filePath)
    }

    fun deleteRecording(id: String) {
        if (_uiState.value.playbackState.playingRecordingId == id) {
            player.stop()
        }
        viewModelScope.launch {
            val remaining = historyStore.deleteRecording(id)
            _uiState.update { state ->
                val clearedAnalysis = if (
                    state.analysisState is AnalysisUiState.Success &&
                    state.analysisState.recording.id == id
                ) {
                    AnalysisUiState.Idle
                } else {
                    state.analysisState
                }
                state.copy(
                    savedRecordings = remaining,
                    analysisState = clearedAnalysis,
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        meteringJob?.cancel()
        analysisJob?.cancel()
        recorder.releaseRecorderSafely()
        player.stop()
    }
}
