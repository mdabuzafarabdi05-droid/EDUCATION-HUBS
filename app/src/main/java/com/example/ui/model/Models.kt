package com.example.ui.model

import androidx.annotation.DrawableRes

enum class UserRole(val labelEn: String, val labelHi: String, val prefix: String) {
    ADMIN("Admin", "एडमिन", "ADM"),
    TEACHER("Teacher", "शिक्षक", "TCH"),
    STUDENT("Student", "विद्यार्थी", "STD")
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    PENDING_APPROVAL("Pending Approval"),
    SUSPENDED("Suspended")
}

data class UserAccount(
    val id: String,
    val name: String,
    val email: String,
    val mobile: String,
    val role: UserRole,
    val status: AccountStatus,
    val board: String = "Bihar Board (BSEB)",
    val className: String = "Class 10",
    val specialization: String = "",
    val joinedDate: String = "Apr 2026",
    val enrolledBatchIds: List<String> = emptyList(),
    val assignedBatchIds: List<String> = emptyList(),
    val attendancePercent: Int = 92
)

enum class CourseStatus(val label: String) {
    ACTIVE("Active"),
    UPCOMING("Upcoming"),
    ARCHIVED("Archived")
}

data class Course(
    val id: String,
    val name: String,
    val subtitle: String,
    val board: String,
    val className: String,
    val stream: String = "General",
    @DrawableRes val imageRes: Int,
    val subjects: List<String>,
    val assignedTeachers: List<String>,
    val totalBatches: Int,
    val totalStudents: Int,
    val status: CourseStatus,
    val progressPercent: Int,
    val medium: String = "Hindi Medium"
)

data class Batch(
    val id: String,
    val courseId: String,
    val courseName: String,
    val name: String,
    val timing: String,
    val medium: String,
    val assignedTeacherId: String,
    val assignedTeacherName: String,
    val totalStudents: Int,
    val status: CourseStatus,
    val nextClassTitle: String,
    val nextClassTime: String
)

data class SubjectItem(
    val id: String,
    val name: String,
    val hindiName: String,
    val board: String,
    val className: String,
    val chaptersCount: Int,
    val completedChapters: Int,
    val keyChapters: List<String>
)

enum class LiveStatus(val label: String) {
    LIVE_NOW("LIVE NOW"),
    UPCOMING("Upcoming"),
    ENDED("Ended")
}

data class LiveClassItem(
    val id: String,
    val courseId: String,
    val batchId: String,
    val batchName: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val teacherName: String,
    val scheduleTime: String,
    val durationMin: Int,
    val viewersCount: Int,
    val status: LiveStatus,
    val dvrWindowMin: Int = 30,
    val resourceUrl: String = ""
)

data class RecordedLecture(
    val id: String,
    val courseId: String,
    val batchId: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val teacherName: String,
    val duration: String,
    val watchedPercent: Int,
    val uploadDate: String,
    val language: String = "Hindi",
    val hasAiSummary: Boolean = true,
    val keyTakeaway: String,
    val resourceUrl: String = ""
)

enum class MaterialType(val label: String) {
    NOTES("Notes"),
    PDF("PDF"),
    FORMULA_SHEET("Formula Sheet"),
    AI_SUMMARY("AI Summary (Demo)"),
    MODEL_PAPER("Model Paper"),
    PYQ("PYQ")
}

data class StudyMaterial(
    val id: String,
    val courseId: String,
    val batchId: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val type: MaterialType,
    val sizeLabel: String,
    val uploadedBy: String,
    val date: String,
    val version: String = "v1.0",
    val pages: Int,
    val definitionHighlight: String,
    val formulaHighlight: String,
    val isBookmarked: Boolean = false,
    val resourceUrl: String = ""
)

data class McqQuestion(
    val id: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val formulaOrTip: String
)

enum class TestStatus(val label: String) {
    AVAILABLE("Start Now"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

data class TestQuiz(
    val id: String,
    val courseId: String,
    val batchId: String,
    val title: String,
    val category: String,
    val subject: String,
    val chapter: String,
    val durationMin: Int,
    val totalMarks: Int,
    val negativeMarking: Boolean,
    val status: TestStatus,
    val lastScore: Int? = null,
    val questions: List<McqQuestion>
)

enum class AssignmentStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("Submitted"),
    EVALUATED("Evaluated"),
    OVERDUE("Overdue")
}

data class AssignmentItem(
    val id: String,
    val courseId: String,
    val batchId: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val description: String,
    val totalMarks: Int,
    val deadline: String,
    val status: AssignmentStatus,
    val submittedNote: String = "",
    val feedback: String = "",
    val marksObtained: Int? = null
)

enum class DoubtStatus(val label: String) {
    OPEN("Open"),
    ANSWERED("Answered"),
    RESOLVED("Resolved")
}

data class DoubtItem(
    val id: String,
    val courseId: String,
    val batchId: String,
    val subject: String,
    val chapter: String,
    val studentName: String,
    val question: String,
    val askedAt: String,
    val status: DoubtStatus,
    val teacherReply: String? = null,
    val replyBy: String? = null
)

enum class NoticePriority(val label: String) {
    HIGH("Urgent"),
    NORMAL("Info"),
    EXAM("Exam Alert")
}

data class NoticeItem(
    val id: String,
    val title: String,
    val description: String,
    val targetAudience: String,
    val batchId: String? = null, // null = entire platform
    val priority: NoticePriority,
    val date: String,
    val createdBy: String,
    val isRead: Boolean = false
)

enum class NotificationCategory(val label: String) {
    LIVE("Live Class"),
    MATERIAL("Study Material"),
    TEST("Tests"),
    ASSIGNMENT("Assignments"),
    NOTICE("Notices"),
    DOUBT("Doubts")
}

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory,
    val timeAgo: String,
    val targetDestination: NavDestination,
    val batchId: String? = null,
    val isRead: Boolean = false
)

data class CalendarEvent(
    val id: String,
    val dayLabel: String,
    val title: String,
    val subtitle: String,
    val time: String,
    val type: NotificationCategory,
    val roleScope: UserRole? = null // null = all roles
)

data class MediaAsset(
    val id: String,
    val fileName: String,
    val fileType: String,
    val sizeLabel: String,
    val courseName: String,
    val batchName: String,
    val uploadedBy: String,
    val status: String,
    val date: String
)

data class SoundPreferences(
    val masterEnabled: Boolean = true,
    val volume: Float = 0.7f,
    val notificationSound: Boolean = true,
    val successSound: Boolean = true,
    val joinClassSound: Boolean = true,
    val uiClickSound: Boolean = false,
    val backgroundMusic: Boolean = false // Always OFF by default per spec
)

data class IntegrationStatus(
    val name: String,
    val purpose: String,
    val connected: Boolean,
    val modeLabel: String
)

sealed class NavDestination(val title: String, val titleHi: String) {
    data object Dashboard : NavDestination("Dashboard", "डैशबोर्ड")
    data object Teachers : NavDestination("Teachers", "शिक्षक")
    data object Students : NavDestination("Students", "विद्यार्थी")
    data object Courses : NavDestination("Courses", "कोर्स")
    data class CourseDetail(val courseId: String) : NavDestination("Course Workspace", "कोर्स विवरण")
    data object Batches : NavDestination("Batches", "बैच")
    data class BatchDetail(val batchId: String) : NavDestination("Batch Workspace", "बैच विवरण")
    data object Subjects : NavDestination("Subjects", "विषय")
    data object LiveClasses : NavDestination("Live Classes", "लाइव क्लास")
    data object RecordedClasses : NavDestination("Recorded Classes", "रिकॉर्डेड क्लास")
    data object UploadContent : NavDestination("Upload Content", "सामग्री अपलोड")
    data object AiStudyLab : NavDestination("AI Study Lab", "AI अध्ययन लैब")
    data object TestBuilder : NavDestination("Test Builder", "टेस्ट निर्माता")
    data object StudyMaterials : NavDestination("Study Materials", "अध्ययन सामग्री")
    data object NotesPdfs : NavDestination("Notes & PDFs", "नोट्स एवं PDF")
    data object Practice : NavDestination("Practice", "अभ्यास")
    data object Tests : NavDestination("Tests", "टेस्ट सीरीज़")
    data object Assignments : NavDestination("Assignments", "असाइनमेंट")
    data object Doubts : NavDestination("Doubts", "डाउट्स")
    data object Notices : NavDestination("Notices", "सूचनाएँ")
    data object Schedule : NavDestination("Schedule", "समय-सारणी")
    data object Calendar : NavDestination("Calendar", "कैलेंडर")
    data object Progress : NavDestination("Progress", "मेरी प्रगति")
    data object Analytics : NavDestination("Analytics", "विश्लेषण")
    data object MediaLibrary : NavDestination("Media Library", "मीडिया लाइब्रेरी")
    data object Notifications : NavDestination("Notifications", "नोटिफिकेशन")
    data object Search : NavDestination("Search", "खोजें")
    data object Profile : NavDestination("Profile", "प्रोफ़ाइल")
    data object Settings : NavDestination("Settings", "सेटिंग्स")
    // Creator Platform Upgrade Destinations
    data object Explore : NavDestination("Explore", "खोजें व एक्सप्लोर")
    data object Shorts : NavDestination("Shorts", "शॉर्ट वीडियो")
    data object Subscriptions : NavDestination("Subscriptions", "सब्सक्रिप्शन")
    data object Library : NavDestination("Library", "लाइब्रेरी")
    data class CreateChannel(val editChannelId: String? = null) : NavDestination("Your Channel", "अपना चैनल बनाएँ")
    data class ChannelPage(val channelId: String) : NavDestination("Channel", "चैनल")
    data object CreatorStudio : NavDestination("Creator Studio", "क्रिएटर स्टूडियो")
    data class UploadVideo(val defaultKind: String = "VIDEO") : NavDestination("Publish Lesson", "वीडियो अपलोड करें")
    data object CreatePlaylist : NavDestination("Create Playlist", "प्लेलिस्ट बनाएँ")
    data object CreateCourse : NavDestination("Create Course", "कोर्स बनाएँ")
    data object CreatePost : NavDestination("Community Post", "कम्युनिटी पोस्ट")
    data class VideoWatch(val videoId: String) : NavDestination("Watch Lesson", "लेक्चर देखें")
    data class PlaylistDetail(val playlistId: String) : NavDestination("Playlist", "प्लेलिस्ट")
    data class CreatorCourseDetail(val courseId: String) : NavDestination("Course", "कोर्स")
    data object AiGuru : NavDestination("AI Guru", "AI गुरु (कुछ भी पूछें)")
}
