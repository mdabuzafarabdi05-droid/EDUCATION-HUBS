package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ClassroomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("कृपया पहले Google से साइन इन करें।")

    private fun <T> Flow<T>.logAndRethrow(path: String, op: OperationType, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- 1. LIVE CHAT & MODERATION ---
    fun observeLiveChat(uid: String, role: String): Flow<List<FsLiveChatMessage>> = flow {
        val q = when (role) {
            "ADMIN" -> db.collection("liveChats")
            "TEACHER" -> db.collection("liveChats").whereEqualTo("teacherUid", uid)
            else -> db.collection("liveChats").whereArrayContains("authorizedUids", uid)
        }
        emitAll(
            q.snapshots()
                .map { snap ->
                    snap.toObjects(FsLiveChatMessage::class.java, est)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow("liveChats", OperationType.LIST, uid)
        )
    }

    fun observeBatchModeration(uid: String, batchId: String): Flow<FsBatchModeration?> = flow {
        val path = "batchModeration/$batchId"
        emitAll(
            db.collection("batchModeration").document(batchId).snapshots()
                .map { if (it.exists()) it.toObject(FsBatchModeration::class.java, est) else null }
                .logAndRethrow(path, OperationType.GET, uid)
        )
    }

    suspend fun sendLiveChatMessage(
        classId: String,
        batch: FsBatch,
        sender: FsUserProfile,
        message: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val clean = message.trim()
        if (clean.length < 1 || clean.length > 500) {
            return Result.failure(IllegalArgumentException("संदेश 1 से 500 अक्षरों के बीच होना चाहिए।"))
        }
        val ref = db.collection("liveChats").document()
        return try {
            ref.set(
                mapOf(
                    "classId" to classId,
                    "batchId" to batch.id,
                    "teacherUid" to batch.teacherUid,
                    "senderUid" to uid,
                    "senderName" to sender.name.take(100),
                    "senderRole" to sender.role,
                    "message" to clean,
                    "pinned" to false,
                    "deleted" to false,
                    "authorizedUids" to (batch.authorizedUids + uid).distinct(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun moderateChatMessage(messageId: String, pinned: Boolean? = null, deleted: Boolean? = null): Result<Unit> {
        val ref = db.collection("liveChats").document(messageId)
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (pinned != null) updates["pinned"] = pinned
        if (deleted != null) updates["deleted"] = deleted
        return try {
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateBatchModeration(batch: FsBatch, targetUid: String, mute: Boolean?, block: Boolean?): Result<Unit> {
        val ref = db.collection("batchModeration").document(batch.id)
        return try {
            val snap = ref.get().await()
            val muted = (snap.get("mutedUids") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() ?: mutableSetOf()
            val blocked = (snap.get("blockedUids") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() ?: mutableSetOf()
            if (mute == true) muted.add(targetUid) else if (mute == false) muted.remove(targetUid)
            if (block == true) blocked.add(targetUid) else if (block == false) blocked.remove(targetUid)
            ref.set(
                mapOf(
                    "batchId" to batch.id,
                    "teacherUid" to batch.teacherUid,
                    "mutedUids" to muted.toList(),
                    "blockedUids" to blocked.toList(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 2. ATTENDANCE ---
    fun observeAttendance(uid: String, role: String): Flow<List<FsAttendanceRecord>> = flow {
        val q = when (role) {
            "ADMIN" -> db.collection("attendance")
            "TEACHER" -> db.collection("attendance").whereEqualTo("teacherUid", uid)
            else -> db.collection("attendance").whereEqualTo("studentUid", uid)
        }
        emitAll(
            q.snapshots()
                .map { snap ->
                    snap.toObjects(FsAttendanceRecord::class.java, est)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow("attendance", OperationType.LIST, uid)
        )
    }

    suspend fun markAttendance(
        classId: String,
        classTitle: String,
        batch: FsBatch,
        studentUid: String,
        studentName: String,
        status: String,
        dateLabel: String
    ): Result<Unit> {
        val docId = "${classId}_${studentUid}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("attendance").document(docId)
        return try {
            ref.set(
                mapOf(
                    "classId" to classId,
                    "classTitle" to classTitle.take(140),
                    "batchId" to batch.id,
                    "teacherUid" to batch.teacherUid,
                    "studentUid" to studentUid,
                    "studentName" to studentName.take(100),
                    "status" to status,
                    "dateLabel" to dateLabel.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 3. AI STUDY ANALYSES + TEACHER REVIEW WORKFLOW ---
    fun observeAiAnalyses(uid: String, role: String): Flow<List<FsAiAnalysis>> = flow {
        val q = when (role) {
            "ADMIN" -> db.collection("aiAnalyses")
            "TEACHER" -> db.collection("aiAnalyses").whereEqualTo("teacherUid", uid)
            else -> db.collection("aiAnalyses")
                .whereArrayContains("authorizedUids", uid)
                .whereEqualTo("status", "PUBLISHED")
        }
        emitAll(
            q.snapshots()
                .map { snap ->
                    snap.toObjects(FsAiAnalysis::class.java, est)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow("aiAnalyses", OperationType.LIST, uid)
        )
    }

    suspend fun saveAiAnalysisDraft(
        batch: FsBatch,
        teacher: FsUserProfile,
        subject: String,
        chapter: String,
        topic: String,
        title: String,
        sourceTranscript: String,
        pack: AiStudyPack
    ): Result<String> {
        val ref = db.collection("aiAnalyses").document()
        return try {
            ref.set(
                mapOf(
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "batchName" to batch.name,
                    "teacherUid" to batch.teacherUid,
                    "teacherName" to teacher.name,
                    "subject" to subject.take(80),
                    "chapter" to chapter.take(120),
                    "topic" to topic.take(120),
                    "title" to title.take(160),
                    "sourceTranscript" to sourceTranscript.take(6000),
                    "detectedLanguage" to pack.detectedLanguage.take(40),
                    "shortSummary" to pack.shortSummary.take(1500),
                    "detailedSummary" to pack.detailedSummary.take(4000),
                    "chapterNotes" to pack.chapterNotes.take(6000),
                    "importantPoints" to pack.importantPoints.take(20),
                    "definitions" to pack.definitions.take(20),
                    "formulas" to pack.formulas.take(20),
                    "solvedExamples" to pack.solvedExamples.take(10),
                    "revisionTips" to pack.revisionTips.take(10),
                    "mcqsJson" to encodeMcqs(pack.mcqs),
                    "status" to "NEEDS_REVIEW",
                    "pdfVersion" to 1L,
                    "authorizedUids" to (batch.authorizedUids + teacher.uid).distinct(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateAiAnalysisReview(
        analysisId: String,
        shortSummary: String,
        chapterNotes: String,
        definitions: List<String>,
        formulas: List<String>,
        mcqs: List<AiMcqDraft>,
        newStatus: String,
        bumpPdfVersion: Boolean = false
    ): Result<Unit> {
        val ref = db.collection("aiAnalyses").document(analysisId)
        val updates = mutableMapOf<String, Any>(
            "shortSummary" to shortSummary.take(1500),
            "chapterNotes" to chapterNotes.take(6000),
            "definitions" to definitions.take(20),
            "formulas" to formulas.take(20),
            "mcqsJson" to encodeMcqs(mcqs),
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (bumpPdfVersion) updates["pdfVersion"] = FieldValue.increment(1L)
        return try {
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 4. CUSTOM TESTS ---
    fun observeCustomTests(uid: String, role: String): Flow<List<FsCustomTest>> = flow {
        val q = when (role) {
            "ADMIN" -> db.collection("customTests")
            "TEACHER" -> db.collection("customTests").whereEqualTo("teacherUid", uid)
            else -> db.collection("customTests")
                .whereArrayContains("authorizedUids", uid)
                .whereEqualTo("status", "PUBLISHED")
        }
        emitAll(
            q.snapshots()
                .map { snap -> snap.toObjects(FsCustomTest::class.java, est) }
                .logAndRethrow("customTests", OperationType.LIST, uid)
        )
    }

    suspend fun createCustomTest(
        batch: FsBatch,
        teacher: FsUserProfile,
        subject: String,
        chapter: String,
        title: String,
        instructions: String,
        durationMin: Int,
        totalMarks: Int,
        negativeMarking: Boolean,
        questionsJson: String,
        status: String
    ): Result<Unit> {
        val ref = db.collection("customTests").document()
        return try {
            ref.set(
                mapOf(
                    "courseId" to batch.courseId,
                    "batchId" to batch.id,
                    "batchName" to batch.name,
                    "teacherUid" to batch.teacherUid,
                    "teacherName" to teacher.name,
                    "subject" to subject.take(80),
                    "chapter" to chapter.take(120),
                    "title" to title.take(160),
                    "instructions" to instructions.take(800),
                    "durationMin" to durationMin.coerceIn(1, 240).toLong(),
                    "totalMarks" to totalMarks.coerceIn(1, 500).toLong(),
                    "negativeMarking" to negativeMarking,
                    "questionsJson" to questionsJson,
                    "status" to status,
                    "authorizedUids" to (batch.authorizedUids + teacher.uid).distinct(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 5. VIDEO WATCH HISTORY ---
    fun observeWatchHistory(uid: String): Flow<List<FsWatchHistory>> = flow {
        emitAll(
            db.collection("watchHistory")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { it.toObjects(FsWatchHistory::class.java, est) }
                .logAndRethrow("watchHistory", OperationType.LIST, uid)
        )
    }

    suspend fun saveWatchProgress(contentId: String, title: String, positionSec: Long, watchedPercent: Long): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docId = "${uid}_${contentId}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("watchHistory").document(docId)
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "contentId" to contentId,
                    "title" to title.take(160),
                    "positionSec" to positionSec.coerceAtLeast(0L),
                    "watchedPercent" to watchedPercent.coerceIn(0L, 100L),
                    "bookmarked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    companion object {
        fun encodeMcqs(mcqs: List<AiMcqDraft>): String {
            val arr = JSONArray()
            mcqs.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("question", m.question)
                        put("options", JSONArray(m.options))
                        put("correctIndex", m.correctIndex)
                        put("explanation", m.explanation)
                        put("formulaOrTip", m.formulaOrTip)
                        put("approved", m.approved)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeMcqs(json: String): List<AiMcqDraft> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val optsArr = obj.optJSONArray("options")
                val opts = if (optsArr != null) (0 until optsArr.length()).map { optsArr.optString(it) } else emptyList()
                AiMcqDraft(
                    question = obj.optString("question"),
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0),
                    explanation = obj.optString("explanation"),
                    formulaOrTip = obj.optString("formulaOrTip"),
                    approved = obj.optBoolean("approved", true)
                )
            }
        } catch (_: Exception) { emptyList() }
    }
}
