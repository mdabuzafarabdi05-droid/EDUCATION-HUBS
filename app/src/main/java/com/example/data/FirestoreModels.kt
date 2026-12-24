package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val userCode: String = "",
    val name: String = "",
    val email: String = "",
    val mobile: String = "",
    val role: String = "STUDENT",
    val status: String = "ACTIVE",
    val board: String = "Bihar Board (BSEB)",
    val className: String = "Class 10",
    val specialization: String = "",
    val enrolledBatchIds: List<String> = emptyList(),
    val assignedBatchIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsUserSettings(
    val darkTheme: Boolean = false,
    val useHindiLabels: Boolean = true,
    val notifLive: Boolean = true,
    val notifMaterial: Boolean = true,
    val notifTest: Boolean = true,
    val soundMaster: Boolean = true,
    val soundVolume: Double = 0.7,
    val soundNotif: Boolean = true,
    val soundJoin: Boolean = true,
    val soundBgMusic: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "NOTICE",
    val targetScreen: String = "Notifications",
    val targetEntityId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsBoard(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAcademicClass(
    @DocumentId val id: String = "",
    val boardId: String = "",
    val name: String = "",
    val stream: String = "General",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCourse(
    @DocumentId val id: String = "",
    val boardName: String = "Bihar Board (BSEB)",
    val className: String = "Class 10",
    val streamName: String = "All Subjects",
    val name: String = "",
    val subtitle: String = "",
    val medium: String = "Hindi Medium",
    val subjects: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val coverKey: String = "maths",
    val ownerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsBatch(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val name: String = "",
    val timing: String = "",
    val medium: String = "Hindi Medium",
    val teacherUid: String = "",
    val teacherName: String = "",
    val authorizedUids: List<String> = emptyList(),
    val studentCount: Long = 0L,
    val nextClassTitle: String = "",
    val nextClassTime: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsContentItem(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val subject: String = "",
    val chapter: String = "",
    val topic: String = "",
    val contentType: String = "NOTES",
    val title: String = "",
    val description: String = "",
    val definitionHighlight: String = "",
    val formulaHighlight: String = "",
    val resourceUrl: String = "",
    val scheduleLabel: String = "",
    val durationLabel: String = "",
    val status: String = "DRAFT",
    val ownerUid: String = "",
    val ownerName: String = "",
    val teacherUid: String = "",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val targetScope: String = "PLATFORM",
    val batchId: String = "",
    val targetLabel: String = "Entire Platform",
    val priority: String = "NORMAL",
    val expiryLabel: String = "",
    val archived: Boolean = false,
    val ownerUid: String = "",
    val createdByName: String = "",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDoubt(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val batchId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val teacherUid: String = "",
    val question: String = "",
    val teacherReply: String = "",
    val replyBy: String = "",
    val status: String = "OPEN",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAssignment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val batchId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val title: String = "",
    val description: String = "",
    val totalMarks: Long = 10L,
    val deadline: String = "",
    val teacherUid: String = "",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsTestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val score: Long = 0L,
    val totalMarks: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- PART 3: DIGITAL CLASSROOM, AI ANALYSIS, ATTENDANCE, CUSTOM TESTS, WATCH HISTORY ---

@Keep
@IgnoreExtraProperties
data class FsLiveChatMessage(
    @DocumentId val id: String = "",
    val classId: String = "",
    val batchId: String = "",
    val teacherUid: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "STUDENT",
    val message: String = "",
    val pinned: Boolean = false,
    val deleted: Boolean = false,
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsBatchModeration(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val teacherUid: String = "",
    val mutedUids: List<String> = emptyList(),
    val blockedUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAttendanceRecord(
    @DocumentId val id: String = "",
    val classId: String = "",
    val classTitle: String = "",
    val batchId: String = "",
    val teacherUid: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val status: String = "PRESENT",
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAiAnalysis(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val chapter: String = "",
    val topic: String = "",
    val title: String = "",
    val sourceTranscript: String = "",
    val detectedLanguage: String = "Hindi",
    val shortSummary: String = "",
    val detailedSummary: String = "",
    val chapterNotes: String = "",
    val importantPoints: List<String> = emptyList(),
    val definitions: List<String> = emptyList(),
    val formulas: List<String> = emptyList(),
    val solvedExamples: List<String> = emptyList(),
    val revisionTips: List<String> = emptyList(),
    val mcqsJson: String = "[]",
    val status: String = "NEEDS_REVIEW",
    val pdfVersion: Long = 1L,
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCustomTest(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val chapter: String = "",
    val title: String = "",
    val instructions: String = "",
    val durationMin: Long = 20L,
    val totalMarks: Long = 10L,
    val negativeMarking: Boolean = false,
    val questionsJson: String = "[]",
    val status: String = "DRAFT",
    val authorizedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsWatchHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val title: String = "",
    val positionSec: Long = 0L,
    val watchedPercent: Long = 0L,
    val bookmarked: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val BOOTSTRAP_ADMIN_EMAIL = "mdabuzafarabdi05@gmail.com"
