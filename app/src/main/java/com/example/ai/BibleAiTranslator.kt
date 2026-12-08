package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TAG = "BibleAiTranslator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

enum class TranslateTargetLang(val code: String, val labelTa: String, val labelEn: String) {
    TAMIL("ta", "தமிழ் (Tamil)", "Tamil"),
    ENGLISH("en", "ஆங்கிலம் (English)", "English"),
    KANNADA("kn", "கன்னடம் (Kannada)", "Kannada")
}

sealed interface AiTranslateUiState {
    data object Idle : AiTranslateUiState
    data object Loading : AiTranslateUiState
    data class Streaming(val text: String) : AiTranslateUiState
    data class Success(val text: String) : AiTranslateUiState
    data class Error(val message: String) : AiTranslateUiState
}

sealed interface GoogleTranslateUiState {
    data object Idle : GoogleTranslateUiState
    data object Loading : GoogleTranslateUiState
    data class Success(val translatedText: String, val targetLang: TranslateTargetLang) : GoogleTranslateUiState
    data class Error(val message: String) : GoogleTranslateUiState
}

class BibleAiTranslator {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are a scholarly Biblical translator and linguist fluent in Tamil, English, Kannada, Hebrew, and Koine Greek. " +
                        "Provide clear, faithful scripture translation with concise key-word notes in the requested target language(s)."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamAiBibleTranslation(
        reference: String,
        sourceText: String,
        targetLanguage: TranslateTargetLang,
        includeStudyInsight: Boolean
    ): Flow<AiTranslateUiState> = flow {
        emit(AiTranslateUiState.Loading)
        val prompt = buildString {
            append("Scripture Reference: $reference\n")
            append("Source Text:\n$sourceText\n\n")
            append("Task:\n")
            append("1. Translate faithfully into ${targetLanguage.labelEn} (${targetLanguage.code}).\n")
            append("2. Provide a clean, natural side-by-side rendering in Tamil, English, and Kannada.\n")
            if (includeStudyInsight) {
                append("3. Explain 2–3 key theological/original-language words briefly in ${targetLanguage.labelEn}.")
            }
        }
        try {
            val buffer = StringBuilder()
            runWithFallback { model ->
                buffer.setLength(0)
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(AiTranslateUiState.Streaming(buffer.toString()))
                    }
                }
            }
            val finalStr = buffer.toString()
            if (finalStr.isNotBlank()) {
                emit(AiTranslateUiState.Success(finalStr))
            } else {
                emit(AiTranslateUiState.Error("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI translation timed out", e)
            emit(AiTranslateUiState.Error("AI translation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI translation failed", e)
            emit(AiTranslateUiState.Error(e.localizedMessage ?: "AI translation failed."))
        }
    }

    suspend fun googleTranslate(
        text: String,
        targetLang: TranslateTargetLang
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty text"))
        runCatching {
            val encoded = URLEncoder.encode(text, "UTF-8")
            val endpoint = "https://translate.googleapis.com/translate_a/single" +
                "?client=gtx&sl=auto&tl=${targetLang.code}&dt=t&q=$encoded"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                throw IllegalStateException("Google Translate HTTP $code")
            }
            val root = JSONArray(body)
            val sentences = root.getJSONArray(0)
            buildString {
                for (i in 0 until sentences.length()) {
                    val seg = sentences.getJSONArray(i)
                    append(seg.optString(0, ""))
                }
            }.trim()
        }
    }
}
