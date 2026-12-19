package com.example.data.repository

import android.util.Log
import com.example.data.model.LyricLine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiLyricsRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiLyricsRepository {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "original" to Schema.string(description = "The original lyric line"),
                        "teluguTranslation" to Schema.string(description = "Natural poetic Telugu meaning of the line"),
                        "teluguTransliteration" to Schema.string(description = "Pronunciation of the original line written phonetically in Telugu script")
                    )
                ),
                description = "Line-by-line Telugu translation and Telugu script pronunciation"
            )
        )
    )

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short inviting headline for the mood mix"),
            "teluguNote" to Schema.string(description = "One-line note written in Telugu explaining the vibe"),
            "recommendedTitles" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 song titles chosen strictly from the provided catalog"
            )
        )
    )

    private fun translationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun recommendationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTranslator by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = translationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTranslator by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = translationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryRecommender by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = recommendationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackRecommender by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = recommendationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateLyricsToTelugu(
        language: String,
        rawLines: List<String>,
        baseDurationMs: Long = 52_000L
    ): Result<List<LyricLine>> {
        if (rawLines.isEmpty()) return Result.failure(IllegalArgumentException("No lyrics provided."))
        val prompt = buildString {
            appendLine("You are a master multilingual lyricist and Telugu translator.")
            appendLine("Source Language: $language")
            appendLine("For each lyric line below, provide:")
            appendLine("1. original: exact original line")
            appendLine("2. teluguTranslation: natural poetic meaning written in Telugu script")
            appendLine("3. teluguTransliteration: exact pronunciation of the original line written phonetically in Telugu script")
            appendLine("Lines:")
            rawLines.forEachIndexed { i, line -> appendLine("${i + 1}. $line") }
        }
        return try {
            val jsonText = runWithFallback(primaryTranslator, fallbackTranslator) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) return Result.failure(IllegalStateException("AI returned an empty translation."))
            val json = JSONObject(jsonText)
            val arr = json.getJSONArray("lines")
            val count = arr.length().coerceAtLeast(1)
            val stepMs = (baseDurationMs / count).coerceAtLeast(3000L)
            val parsed = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                LyricLine(
                    timeMs = idx * stepMs,
                    original = obj.optString("original", rawLines.getOrElse(idx) { "" }),
                    teluguTranslation = obj.optString("teluguTranslation", ""),
                    teluguTransliteration = obj.optString("teluguTransliteration", "")
                )
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI translation timed out", e)
            Result.failure(Exception("Translation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI translation failed", e)
            Result.failure(e)
        }
    }

    data class AiRecommendation(
        val headline: String,
        val teluguNote: String,
        val recommendedTitles: List<String>
    )

    suspend fun recommendSongs(
        moodQuery: String,
        preferredLanguage: String,
        catalogTitlesAndLanguages: List<String>
    ): Result<AiRecommendation> {
        val prompt = buildString {
            appendLine("Pick 4 best matching songs from the catalog list below.")
            appendLine("Listener mood/request: $moodQuery")
            appendLine("Preferred language: $preferredLanguage")
            appendLine("Catalog:")
            catalogTitlesAndLanguages.forEach { appendLine("- $it") }
            appendLine("Return exact song titles from the catalog only.")
        }
        return try {
            val jsonText = runWithFallback(primaryRecommender, fallbackRecommender) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) return Result.failure(IllegalStateException("AI returned no recommendations."))
            val json = JSONObject(jsonText)
            val arr = json.getJSONArray("recommendedTitles")
            val titles = (0 until arr.length()).map { arr.getString(it) }
            Result.success(
                AiRecommendation(
                    headline = json.optString("headline", "Curated For You"),
                    teluguNote = json.optString("teluguNote", "మీ మూడ్‌కు సరిపోయే పాటలు"),
                    recommendedTitles = titles
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI recommendation timed out", e)
            Result.failure(Exception("Recommendation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI recommendation failed", e)
            Result.failure(e)
        }
    }
}
