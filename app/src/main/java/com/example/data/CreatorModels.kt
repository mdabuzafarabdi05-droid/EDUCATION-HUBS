package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ============================================================================
// CREATOR PLATFORM CONSTANTS & TAXONOMY
// ============================================================================

val CREATOR_CATEGORIES = listOf(
    "Mathematics",
    "Science",
    "Physics",
    "Chemistry",
    "Biology",
    "Social Science",
    "History",
    "Geography",
    "English",
    "Hindi",
    "Urdu",
    "Computer Science",
    "Competitive Exam Preparation",
    "General Knowledge",
    "Other Educational Topics"
)

val TEACHING_LANGUAGES = listOf(
    "Hindi",
    "Hinglish",
    "English",
    "Urdu",
    "Bhojpuri / Maithili",
    "Bengali",
    "Other"
)

val EDUCATION_LEVELS = listOf(
    "Class 10 (BSEB / NCERT)",
    "Class 9",
    "Class 11–12 (Intermediate)",
    "Class 6–8 (Middle)",
    "Competitive Exams",
    "College / General"
)

val REPORT_REASONS = listOf(
    "IMPERSONATION" to "नक़ल / फर्जी चैनल (Impersonation)",
    "COPYRIGHT" to "कॉपीराइट उल्लंघन (Copyright)",
    "SPAM" to "स्पैम / भ्रामक सामग्री (Spam)",
    "INAPPROPRIATE" to "अनुचित सामग्री (Inappropriate)",
    "OTHER" to "अन्य सुरक्षा कारण (Other)"
)

val CHANNEL_THEME_OPTIONS = listOf(
    "indigo" to "Indigo Scholars",
    "emerald" to "Emerald Science",
    "amber" to "Saffron Hindi",
    "crimson" to "Ruby Live",
    "teal" to "Teal Maths",
    "slate" to "Midnight Slate"
)

fun sanitizeHandle(raw: String): String =
    raw.trim().lowercase().removePrefix("@")
        .replace(Regex("[^a-z0-9_]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
        .take(28)

// ============================================================================
// FIRESTORE ENTITIES (Zero-Trust, Default Values, @Keep)
// ============================================================================

@Keep
@IgnoreExtraProperties
data class FsChannel(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val handle: String = "",
    val channelName: String = "",
    val description: String = "",
    val language: String = "Hindi",
    val category: String = "Mathematics",
    val specialization: String = "",
    val educationLevel: String = "Class 10 (BSEB / NCERT)",
    val socialLink: String = "",
    val avatarTheme: String = "indigo",
    val bannerTheme: String = "indigo",
    val verified: Boolean = false,
    val commentsEnabled: Boolean = true,
    val isPublic: Boolean = true,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsChannelSubscriber(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelHandle: String = "",
    val channelName: String = "",
    val ownerUid: String = "",
    val subscriberUid: String = "",
    val notifEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCreatorVideo(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelHandle: String = "",
    val channelName: String = "",
    val ownerUid: String = "",
    val kind: String = "VIDEO", // VIDEO | SHORT | LIVE
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val thumbnailKey: String = "indigo",
    val subject: String = "Mathematics",
    val educationLevel: String = "Class 10 (BSEB / NCERT)",
    val chapter: String = "",
    val topic: String = "",
    val language: String = "Hindi",
    val tags: List<String> = emptyList(),
    val playlistId: String = "",
    val courseId: String = "",
    val visibility: String = "PUBLIC", // PUBLIC | UNLISTED | PRIVATE
    val status: String = "PUBLISHED", // DRAFT | SCHEDULED | PUBLISHED | LIVE_NOW | ENDED | ARCHIVED
    val scheduleLabel: String = "",
    val durationLabel: String = "10:00",
    val commentsEnabled: Boolean = true,
    val transcript: String = "",
    val notesText: String = "",
    val chaptersJson: String = "[]",
    val quizJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsVideoLike(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val ownerUid: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsVideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val channelId: String = "",
    val channelOwnerUid: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val parentCommentId: String = "",
    val text: String = "",
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCreatorPlaylist(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelHandle: String = "",
    val channelName: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val description: String = "",
    val visibility: String = "PUBLIC",
    val videoIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCreatorCourse(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelHandle: String = "",
    val channelName: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "Mathematics",
    val educationLevel: String = "Class 10 (BSEB / NCERT)",
    val language: String = "Hindi",
    val durationLabel: String = "4 सप्ताह",
    val modulesJson: String = "[]",
    val pricingMode: String = "FREE",
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCreatorEnrollment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val channelId: String = "",
    val userId: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val progressPercent: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCommunityPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelHandle: String = "",
    val channelName: String = "",
    val ownerUid: String = "",
    val postType: String = "ANNOUNCEMENT", // ANNOUNCEMENT | TEXT | QUESTION | POLL
    val title: String = "",
    val body: String = "",
    val pollOptions: List<String> = emptyList(),
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPollVote(
    @DocumentId val id: String = "",
    val postId: String = "",
    val channelId: String = "",
    val userId: String = "",
    val optionIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSavedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "VIDEO", // VIDEO | SHORT | PLAYLIST
    val itemId: String = "",
    val title: String = "",
    val channelHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "VIDEO", // CHANNEL | VIDEO | COMMENT | POST
    val targetId: String = "",
    val reason: String = "SPAM",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsVideoViewEvent(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val channelId: String = "",
    val channelOwnerUid: String = "",
    val viewerUid: String = "",
    val watchSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// ============================================================================
// STRUCTURED SUB-ITEMS (Chapters, Quizzes, Course Modules)
// ============================================================================

data class VideoChapterTimestamp(
    val timeLabel: String = "00:00",
    val title: String = ""
)

data class VideoQuizItem(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = ""
)

data class CreatorCourseLesson(
    val id: String = "",
    val title: String = "",
    val videoId: String = "",
    val notes: String = ""
)

data class CreatorCourseModule(
    val title: String = "",
    val chapter: String = "",
    val lessons: List<CreatorCourseLesson> = emptyList()
)
