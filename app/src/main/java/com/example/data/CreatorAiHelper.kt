package com.example.data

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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val CREATOR_AI_TAG = "CreatorAiHelper"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand",
    "resource exhausted", "resource_exhausted", "quota",
    "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Grounded AI Teacher integration for Creator Videos.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class CreatorAiHelper {
    private val systemInstruction = content {
        text(
            """
            You are a warm, encouraging educational tutor inside Student Hubs (aligned with Bihar Board Class 10 & NCERT style when relevant).
            Rules:
            - Always reply in simple, easy-to-understand Hindi with relatable daily-life examples.
            - Prioritize facts from the teacher's video title, notes, and transcript below.
            - If the transcript is missing, clearly tell the student that this explanation is a general AI guide and NOT directly from the teacher's words.
            - Highlight important definitions and formulas clearly in short bullet points for quick revision.
            - Answer follow-up questions freely and accurately.
            - Never help cheat on live exams or active restricted assessments.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemInstruction
        )

    private val primaryModel by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(CREATOR_AI_TAG, "Primary timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(CREATOR_AI_TAG, "Primary transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askAboutVideo(video: FsCreatorVideo, studentQuestion: String): Result<String> {
        val sourceContext = buildContext(video)
        val prompt = """
            $sourceContext

            छात्र का प्रश्न: $studentQuestion

            कृपया आसान हिंदी में चरणबद्ध (step-by-step) उत्तर दें और ज़रूरी सूत्र/परिभाषाएँ हाइलाइट करें।
        """.trimIndent()
        return runPrompt(prompt)
    }

    suspend fun generateQuickPack(video: FsCreatorVideo, mode: String): Result<String> {
        val sourceContext = buildContext(video)
        val task = when (mode) {
            "SUMMARY" -> "इस वीडियो पाठ का 5–6 लाइनों में सरल, रोचक सारांश लिखें।"
            "NOTES" -> "रिवीज़न के लिए महत्वपूर्ण परिभाषाएँ, सूत्र और मुख्य बिंदु तैयार करें।"
            "QUIZ" -> "इस टॉपिक पर 4 बहुविकल्पीय अभ्यास प्रश्न (MCQ) उत्तर और सरल व्याख्या सहित बनाएं।"
            else -> "इस वीडियो के कठिन कॉन्सेप्ट को दैनिक जीवन के उदाहरण से सरल हिंदी में समझाएँ।"
        }
        return runPrompt("$sourceContext\n\nकार्य: $task")
    }

    private fun buildContext(video: FsCreatorVideo): String {
        val hasTranscript = video.transcript.isNotBlank() || video.notesText.isNotBlank()
        return buildString {
            appendLine("वीडियो शीर्षक: ${video.title}")
            appendLine("चैनल: ${video.channelName} (@${video.channelHandle})")
            appendLine("विषय/कक्षा: ${video.subject} | ${video.educationLevel}")
            if (video.chapter.isNotBlank()) appendLine("अध्याय: ${video.chapter}")
            if (video.description.isNotBlank()) appendLine("विवरण: ${video.description}")
            if (video.notesText.isNotBlank()) appendLine("शिक्षक के नोट्स:\n${video.notesText}")
            if (video.transcript.isNotBlank()) appendLine("वीडियो ट्रांसक्रिप्ट:\n${video.transcript}")
            if (!hasTranscript) {
                appendLine("सूचना: इस वीडियो का ट्रांसक्रिप्ट उपलब्ध नहीं है, इसलिए सामान्य शैक्षणिक सहायता दें और यह स्पष्ट बताएं कि यह AI द्वारा जोड़ा गया है।")
            }
        }
    }

    private suspend fun runPrompt(prompt: String): Result<String> = try {
        val text = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().trim()
        }
        if (text.isBlank()) Result.failure(IllegalStateException("AI से खाली उत्तर मिला। कृपया दोबारा प्रयास करें।"))
        else Result.success(text)
    } catch (e: TimeoutCancellationException) {
        Log.e(CREATOR_AI_TAG, "AI request timed out", e)
        Result.failure(Exception("AI उत्तर में अधिक समय लगा। कृपया दोबारा पूछें।"))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(CREATOR_AI_TAG, "AI video query failed", e)
        Result.failure(Exception(e.localizedMessage ?: "AI उत्तर लाने में समस्या आई। कृपया इंटरनेट कनेक्शन जाँचें।"))
    }
}
