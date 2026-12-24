package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val AI_GURU_TAG = "AiGuruHelper"
private const val GURU_PRIMARY_TIMEOUT_MS = 25_000L
private const val GURU_FALLBACK_TIMEOUT_MS = 35_000L

private val GURU_TRANSIENT_HTTP = Regex("\\b(?:429|503|504)\\b")
private val GURU_NON_TRANSIENT_HTTP = Regex("\\b(?:400|401|403)\\b")
private val GURU_TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand",
    "resource exhausted", "resource_exhausted", "quota",
    "rate limit", "too many requests", "deadline exceeded"
)

data class AiGuruMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

/**
 * Full-featured, open-ended multi-turn AI tutor ("AI गुरु") powered by Firebase AI Logic.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 * Answers ANY question — Bihar Board Class 10 subjects, homework, formulas, coding, GK, or life doubts.
 */
class AiGuruHelper {
    private val systemPrompt = content {
        text(
            """
            You are "AI गुरु", a brilliant, friendly, encouraging personal teacher inside the Life Education / Student Hubs app.
            You can answer ANY question the student asks — Bihar Board (BSEB) Class 10 syllabus (Maths, Science, Physics, Chemistry, Biology, Social Science, History, Geography, Civics, Economics, Hindi, English, Sanskrit, Urdu), NCERT concepts, competitive exams, coding, general knowledge, writing help, career guidance, or everyday questions.

            Guidelines:
            - Default language: simple, clear, friendly Hindi (or Hinglish/English if the student writes in English).
            - Break complex ideas into short, easy step-by-step points.
            - Use relatable daily-life examples to make tough concepts fun and memorable.
            - Highlight important definitions, rules, and formulas clearly so students can revise quickly.
            - Keep math/science symbols clean and accurate (e.g., ax² + bx + c = 0, sin²θ + cos²θ = 1, V = IR, pH, H₂O).
            - Be warm, supportive, and motivating — never robotic or discouraging.
            - Answer directly and thoroughly without refusing harmless everyday or academic questions.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || GURU_NON_TRANSIENT_HTTP.containsMatchIn(msg)) return false
            return GURU_TRANSIENT_HTTP.containsMatchIn(msg) || GURU_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun streamReply(
        history: List<AiGuruMessage>,
        subjectFocus: String,
        userQuestion: String,
        onPartialText: (String) -> Unit
    ): Result<String> {
        val sdkHistory: List<Content> = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") { text(msg.text) }
            }

        val promptWithContext = if (subjectFocus == "सभी विषय") {
            userQuestion.trim()
        } else {
            "[विषय संदर्भ: $subjectFocus] ${userQuestion.trim()}"
        }

        suspend fun executeOn(model: GenerativeModel): String {
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            return buffer.toString().trim()
        }

        return try {
            val finalReply = try {
                withTimeout(GURU_PRIMARY_TIMEOUT_MS) { executeOn(primaryModel) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_GURU_TAG, "Primary model timed out; switching to fallback", e)
                withTimeout(GURU_FALLBACK_TIMEOUT_MS) { executeOn(fallbackModel) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransient(e)) throw e
                Log.w(AI_GURU_TAG, "Primary model transient error; switching to fallback", e)
                withTimeout(GURU_FALLBACK_TIMEOUT_MS) { executeOn(fallbackModel) }
            }

            if (finalReply.isBlank()) {
                Result.failure(IllegalStateException("AI गुरु से खाली उत्तर मिला। कृपया दोबारा पूछें।"))
            } else {
                Result.success(finalReply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_GURU_TAG, "AI Guru timed out after fallback", e)
            Result.failure(Exception("उत्तर आने में अधिक समय लगा। कृपया अपना इंटरनेट जाँचें और दोबारा कोशिश करें।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_GURU_TAG, "AI Guru failed", e)
            Result.failure(Exception(friendlyAiError(e)))
        }
    }

    private fun friendlyAiError(e: Exception): String {
        val raw = e.message.orEmpty()
        return when {
            raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                "AI सुरक्षा सत्यापन (App Check) अभी तैयार नहीं हो पाया। कृपया ऐप को फिर से खोलें या कुछ देर बाद प्रयास करें।"
            raw.contains("quota", ignoreCase = true) || raw.contains("429") ->
                "अभी बहुत सारे प्रश्न आ रहे हैं। कृपया कुछ सेकंड रुककर फिर से पूछें।"
            raw.contains("network", ignoreCase = true) || raw.contains("Unable to resolve host", ignoreCase = true) ->
                "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जाँचें।"
            else -> raw.ifBlank { "AI गुरु से संपर्क नहीं हो पाया। कृपया दोबारा प्रयास करें।" }
        }
    }
}
