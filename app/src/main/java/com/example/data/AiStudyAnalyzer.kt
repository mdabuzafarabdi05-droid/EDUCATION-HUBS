package com.example.data

import android.util.Log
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStudyAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand",
    "resource exhausted", "resource_exhausted", "quota",
    "rate limit", "too many requests", "deadline exceeded"
)

data class AiMcqDraft(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val formulaOrTip: String = "",
    val approved: Boolean = true
)

data class AiStudyPack(
    val detectedLanguage: String = "Hindi",
    val shortSummary: String = "",
    val detailedSummary: String = "",
    val chapterNotes: String = "",
    val importantPoints: List<String> = emptyList(),
    val definitions: List<String> = emptyList(),
    val formulas: List<String> = emptyList(),
    val solvedExamples: List<String> = emptyList(),
    val revisionTips: List<String> = emptyList(),
    val mcqs: List<AiMcqDraft> = emptyList()
)

class AiStudyAnalyzer {

    private val mcqSchema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Question in simple Hindi aligned to Bihar Board Class 10"),
            "options" to Schema.array(items = Schema.string(), description = "Exactly 4 short answer options"),
            "correctIndex" to Schema.integer(description = "0-based index of the correct option (0 to 3)"),
            "explanation" to Schema.string(description = "Simple Hindi explanation grounded strictly in the provided lecture text"),
            "formulaOrTip" to Schema.string(description = "Key formula or quick memory tip")
        )
    )

    private val studyPackSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.string(description = "Detected primary language of the lecture transcript"),
            "shortSummary" to Schema.string(description = "3-4 line engaging summary in simple Hindi"),
            "detailedSummary" to Schema.string(description = "Clear step-by-step detailed summary in simple Hindi"),
            "chapterNotes" to Schema.string(description = "Structured revision notes grounded strictly in the source text"),
            "importantPoints" to Schema.array(items = Schema.string(), description = "5-7 key takeaways"),
            "definitions" to Schema.array(items = Schema.string(), description = "Important definitions from the lecture"),
            "formulas" to Schema.array(items = Schema.string(), description = "Important formulas explicitly mentioned or directly applicable"),
            "solvedExamples" to Schema.array(items = Schema.string(), description = "1-2 step-by-step solved examples based on the lecture"),
            "revisionTips" to Schema.array(items = Schema.string(), description = "2-3 quick revision tips for Bihar Board Class 10 exams"),
            "mcqs" to Schema.array(items = mcqSchema, description = "4 to 5 MCQs strictly derived from the source lecture")
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are an encouraging Bihar Board (BSEB) Class 10 educator creating study material strictly from the lecture source provided by the Teacher.
            Rules:
            - Write in simple, easy-to-understand, supportive Hindi (keep standard mathematical/scientific symbols like ax² + bx + c = 0, pH, H₂O intact).
            - Ground ALL facts, definitions, formulas, examples, and MCQs ONLY in the provided lecture transcript/notes. Never invent unverified formulas or out-of-syllabus facts.
            - Break difficult ideas into clear, digestible steps with relatable daily-life examples where helpful.
            - Return valid raw JSON matching the exact schema.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studyPackSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; trying fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeLectureSource(
        subject: String,
        chapter: String,
        topic: String,
        sourceTranscript: String,
        onProgress: (String) -> Unit = {}
    ): Result<AiStudyPack> {
        if (sourceTranscript.trim().length < 25) {
            return Result.failure(IllegalArgumentException("कृपया कम से कम 25 अक्षरों का व्याख्यान ट्रांसक्रिप्ट या मुख्य बिंदु दर्ज करें।"))
        }
        val prompt = """
            विषय: $subject
            अध्याय: $chapter
            टॉपिक: $topic
            स्रोत व्याख्यान / ट्रांसक्रिप्ट (Teacher द्वारा दिया गया):
            $sourceTranscript
            
            कृपया केवल उपरोक्त स्रोत पर आधारित Bihar Board Class 10 स्तर का पूरा अध्ययन पैक JSON में तैयार करें।
        """.trimIndent()

        return try {
            val rawJson = runWithFallback { model ->
                onProgress("Gemini AI अध्ययन सामग्री तैयार कर रहा है...")
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        buffer.append(piece)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI मॉडल से खाली उत्तर प्राप्त हुआ। कृपया पुनः प्रयास करें।"))
            }
            val parsed = parseStudyPack(rawJson)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI analysis timed out", e)
            Result.failure(Exception("AI विश्लेषण में अधिक समय लगा। कृपया ट्रांसक्रिप्ट छोटा करें या पुनः प्रयास करें।"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI analysis failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI विश्लेषण विफल रहा। कृपया App Check व नेटवर्क जाँचें।"))
        }
    }

    private fun parseStudyPack(jsonString: String): AiStudyPack {
        val json = JSONObject(jsonString)
        fun readList(key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).takeIf { it.isNotBlank() }
            }
        }
        val mcqArr = json.optJSONArray("mcqs")
        val mcqs = if (mcqArr != null) {
            (0 until mcqArr.length()).mapNotNull { idx ->
                val obj = mcqArr.optJSONObject(idx) ?: return@mapNotNull null
                val optsArr = obj.optJSONArray("options")
                val opts = if (optsArr != null) (0 until optsArr.length()).map { optsArr.optString(it) } else emptyList()
                AiMcqDraft(
                    question = obj.optString("question"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = obj.optString("explanation"),
                    formulaOrTip = obj.optString("formulaOrTip"),
                    approved = true
                )
            }
        } else emptyList()

        return AiStudyPack(
            detectedLanguage = json.optString("detectedLanguage", "Hindi"),
            shortSummary = json.optString("shortSummary"),
            detailedSummary = json.optString("detailedSummary"),
            chapterNotes = json.optString("chapterNotes"),
            importantPoints = readList("importantPoints"),
            definitions = readList("definitions"),
            formulas = readList("formulas"),
            solvedExamples = readList("solvedExamples"),
            revisionTips = readList("revisionTips"),
            mcqs = mcqs
        )
    }
}
