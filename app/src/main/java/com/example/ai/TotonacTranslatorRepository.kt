package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.model.ConfidenceLevel
import com.example.model.TranslationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TotonacTranslatorRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_AUDIO_BYTES = 18_000_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_INSTRUCTION_TEXT = """
Eres un lingüista asistente especializado en lenguas de la familia totonaco-tepehua, específicamente orientado al totonaco (tutunakú) variante de Amixtlán, en la Sierra Norte de Puebla, México.

Recibirás un archivo de audio grabado por una persona. Tu tarea es:
1. Determinar honestamente si el audio contiene voz inteligible.
2. Intentar transcribir el habla escuchada usando ortografía práctica del totonaco serrano (por ejemplo: 'lh' para la fricativa lateral sorda, 'x' para /ʃ/, 'k', 'q' para consonante uvular, apóstrofo '\'' para oclusiva glotal, y vocales largas cuando sean perceptibles). Si el hablante usa préstamos en español, respétalos e indícalo.
3. Ofrecer la mejor traducción posible al español natural de México.
4. Evaluar con absoluta honestidad tu nivel de confianza ('alta', 'media', 'baja' o 'no_verificable').

REGLAS DE HONESTIDAD CRÍTICAS:
- Nunca inventes frases fluidas si el audio no se entiende o si no estás seguro del significado en totonaco de Amixtlán.
- Reconoce explícitamente que el totonaco de Amixtlán es una lengua de bajos recursos digitales y que tu interpretación puede ser aproximada o mezclar rasgos de otras variantes serranas (como Huehuetla, Zacatlán o Papantla).
- Si no detectas voz clara o solo hay ruido/silencio, establece speechDetected = false y confidence = 'no_verificable'.
- Si el audio parece estar en español y no en totonaco, transcríbelo fielmente y explícalo en linguisticNotes.
- Responde siempre en español en spanishTranslation y linguisticNotes.
"""

class OfflineException : IOException("Sin conexión a internet")

class TotonacTranslatorRepository(private val context: Context) {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "speechDetected" to Schema.boolean(
                description = "True si se escucha voz humana inteligible en el audio, false si es silencio o puro ruido.",
            ),
            "totonacTranscription" to Schema.string(
                description = "Transcripción aproximada del audio en totonaco (variante de Amixtlán) con ortografía práctica, o cadena vacía si no fue posible transcribir.",
            ),
            "spanishTranslation" to Schema.string(
                description = "Mejor traducción aproximada al español natural de México, o aviso claro en español si no se pudo traducir.",
            ),
            "confidence" to Schema.enumeration(
                values = listOf("alta", "media", "baja", "no_verificable"),
                description = "Nivel de confianza realista de la transcripción y traducción.",
            ),
            "linguisticNotes" to Schema.string(
                description = "Notas breves y honestas en español sobre sonidos ambiguos, préstamos del español, posibles diferencias entre variantes del totonaco o razones de baja confianza.",
            ),
        ),
    )

    private val sharedSystemInstruction = content {
        text(SYSTEM_INSTRUCTION_TEXT.trimIndent())
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@TotonacTranslatorRepository.responseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH thinking and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private fun hasActiveInternet(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun transcribeAndTranslate(audioFile: File): TranslationResult {
        if (!hasActiveInternet()) {
            throw OfflineException()
        }
        if (!audioFile.exists() || audioFile.length() == 0L) {
            throw IOException("No se encontró el archivo de audio grabado.")
        }
        if (audioFile.length() > MAX_AUDIO_BYTES) {
            throw IOException("El audio supera el tamaño máximo permitido (18 MB). Graba un fragmento más corto.")
        }

        val audioBytes = withContext(Dispatchers.IO) { audioFile.readBytes() }
        val prompt = content {
            inlineData(audioBytes, "audio/mp4")
            text(
                "Escucha con atención este audio en totonaco (variante de Amixtlán, Puebla). " +
                    "Transcribe en totonaco de forma aproximada si es posible, tradúcelo al español y " +
                    "señala honestamente tu nivel de confianza y cualquier duda o préstamo lingüístico.",
            )
        }

        val (rawJson, usedModel) = runWithFallback { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to modelName
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("EMPTY_RESPONSE")
        }

        val json = JSONObject(rawJson)
        return TranslationResult(
            speechDetected = json.optBoolean("speechDetected", true),
            totonacTranscription = json.optString("totonacTranscription", "").trim(),
            spanishTranslation = json.optString("spanishTranslation", "").trim(),
            confidence = ConfidenceLevel.fromRaw(json.optString("confidence")),
            linguisticNotes = json.optString("linguisticNotes", "").trim(),
            modelUsed = usedModel,
        )
    }
}
