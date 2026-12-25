package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.ConfidenceLevel
import com.example.model.SavedRecording
import com.example.model.TranslationResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "RecordingHistoryStore"
private const val INDEX_FILE_NAME = "recordings_index.json"

class RecordingHistoryStore(private val context: Context) {
    private val indexFile: File by lazy {
        File(context.filesDir, INDEX_FILE_NAME)
    }

    suspend fun loadRecordings(): List<SavedRecording> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        try {
            val raw = indexFile.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val path = obj.optString("audioFilePath", "")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            SavedRecording(
                                id = obj.getString("id"),
                                audioFilePath = path,
                                timestampMillis = obj.optLong("timestampMillis", 0L),
                                durationSeconds = obj.optInt("durationSeconds", 0),
                                result = TranslationResult(
                                    totonacTranscription = obj.optString("totonacTranscription", ""),
                                    spanishTranslation = obj.optString("spanishTranslation", ""),
                                    confidence = ConfidenceLevel.fromRaw(obj.optString("confidence")),
                                    linguisticNotes = obj.optString("linguisticNotes", ""),
                                    speechDetected = obj.optBoolean("speechDetected", true),
                                    modelUsed = obj.optString("modelUsed", ""),
                                ),
                            ),
                        )
                    }
                }
            }.sortedByDescending { it.timestampMillis }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read local recording history", e)
            emptyList()
        }
    }

    suspend fun saveRecording(recording: SavedRecording): List<SavedRecording> =
        withContext(Dispatchers.IO) {
            val updated = (listOf(recording) + loadRecordings().filterNot { it.id == recording.id })
                .sortedByDescending { it.timestampMillis }
            writeAll(updated)
            updated
        }

    suspend fun deleteRecording(id: String): List<SavedRecording> = withContext(Dispatchers.IO) {
        val current = loadRecordings()
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { File(target.audioFilePath).delete() }
        }
        val remaining = current.filterNot { it.id == id }
        writeAll(remaining)
        remaining
    }

    private fun writeAll(recordings: List<SavedRecording>) {
        try {
            val array = JSONArray()
            recordings.forEach { rec ->
                array.put(
                    JSONObject().apply {
                        put("id", rec.id)
                        put("audioFilePath", rec.audioFilePath)
                        put("timestampMillis", rec.timestampMillis)
                        put("durationSeconds", rec.durationSeconds)
                        put("totonacTranscription", rec.result.totonacTranscription)
                        put("spanishTranslation", rec.result.spanishTranslation)
                        put("confidence", rec.result.confidence.rawKey)
                        put("linguisticNotes", rec.result.linguisticNotes)
                        put("speechDetected", rec.result.speechDetected)
                        put("modelUsed", rec.result.modelUsed)
                    },
                )
            }
            indexFile.writeText(array.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist local recording history", e)
        }
    }
}
