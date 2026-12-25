package com.example.model

enum class AppTab {
    RECORD,
    HISTORY,
    ABOUT,
}

enum class ConfidenceLevel(val labelEs: String, val rawKey: String) {
    HIGH("Alta", "alta"),
    MEDIUM("Media", "media"),
    LOW("Baja", "baja"),
    UNVERIFIABLE("No verificable", "no_verificable");

    companion object {
        fun fromRaw(value: String?): ConfidenceLevel =
            entries.firstOrNull { it.rawKey.equals(value?.trim(), ignoreCase = true) }
                ?: LOW
    }
}

data class TranslationResult(
    val totonacTranscription: String,
    val spanishTranslation: String,
    val confidence: ConfidenceLevel,
    val linguisticNotes: String,
    val speechDetected: Boolean,
    val modelUsed: String,
)

data class SavedRecording(
    val id: String,
    val audioFilePath: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val result: TranslationResult,
)

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Recording : AnalysisUiState
    data class Analyzing(val audioFilePath: String, val durationSeconds: Int) : AnalysisUiState
    data class Success(val recording: SavedRecording) : AnalysisUiState
    data class Error(
        val message: String,
        val retryAudioPath: String? = null,
        val retryDurationSeconds: Int = 0,
    ) : AnalysisUiState
}

data class PlaybackState(
    val playingRecordingId: String? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
)

data class MainUiState(
    val selectedTab: AppTab = AppTab.RECORD,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val recordingDurationSeconds: Int = 0,
    val amplitudeHistory: List<Float> = List(36) { 0.08f },
    val autoStopNotice: Boolean = false,
    val savedRecordings: List<SavedRecording> = emptyList(),
    val playbackState: PlaybackState = PlaybackState(),
    val lastRecordingPath: String? = null,
    val lastRecordingDurationSeconds: Int = 0,
)
