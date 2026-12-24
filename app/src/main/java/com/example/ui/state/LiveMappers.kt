package com.example.ui.state

import com.example.R
import com.example.data.*
import com.example.ui.model.*
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private fun Timestamp?.formatShortDate(fallback: String = "अभी"): String {
    val date = this?.toDate() ?: return fallback
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(date)
}

fun FsUserProfile.toUiAccount(): UserAccount = UserAccount(
    id = userCode.ifBlank { uid.take(6).uppercase() },
    name = name.ifBlank { email.substringBefore("@") },
    email = email,
    mobile = mobile.ifBlank { "—" },
    role = when (role) {
        "ADMIN" -> UserRole.ADMIN
        "TEACHER" -> UserRole.TEACHER
        else -> UserRole.STUDENT
    },
    status = when (status) {
        "PENDING_APPROVAL" -> AccountStatus.PENDING_APPROVAL
        "SUSPENDED" -> AccountStatus.SUSPENDED
        else -> AccountStatus.ACTIVE
    },
    board = board.ifBlank { "Bihar Board (BSEB)" },
    className = className.ifBlank { "Class 10" },
    specialization = specialization,
    joinedDate = createdAt.formatShortDate("आज"),
    enrolledBatchIds = enrolledBatchIds,
    assignedBatchIds = assignedBatchIds,
    attendancePercent = 92
)

fun FsCourse.toUiCourse(batches: List<FsBatch>): Course {
    val courseBatches = batches.filter { it.courseId == id }
    val teachers = courseBatches.map { it.teacherName }.filter { it.isNotBlank() }.distinct()
    val totalStudents = courseBatches.sumOf { it.studentCount.toInt() }
    val img = when (coverKey.lowercase()) {
        "science" -> R.drawable.img_course_science
        "social" -> R.drawable.img_course_social
        else -> R.drawable.img_course_maths
    }
    return Course(
        id = id,
        name = name,
        subtitle = subtitle.ifBlank { "$boardName • $className" },
        board = boardName,
        className = className,
        stream = streamName,
        imageRes = img,
        subjects = subjects.ifEmpty { listOf("गणित", "विज्ञान", "हिंदी") },
        assignedTeachers = teachers.ifEmpty { listOf("Assign Teacher") },
        totalBatches = courseBatches.size,
        totalStudents = totalStudents,
        status = when (status) {
            "UPCOMING" -> CourseStatus.UPCOMING
            "ARCHIVED" -> CourseStatus.ARCHIVED
            else -> CourseStatus.ACTIVE
        },
        progressPercent = 0,
        medium = medium
    )
}

fun FsBatch.toUiBatch(): Batch = Batch(
    id = id,
    courseId = courseId,
    courseName = courseName,
    name = name,
    timing = timing,
    medium = medium,
    assignedTeacherId = teacherUid,
    assignedTeacherName = teacherName.ifBlank { "Unassigned" },
    totalStudents = studentCount.toInt(),
    status = when (status) {
        "UPCOMING" -> CourseStatus.UPCOMING
        "ARCHIVED" -> CourseStatus.ARCHIVED
        else -> CourseStatus.ACTIVE
    },
    nextClassTitle = nextClassTitle.ifBlank { "कक्षा शीघ्र निर्धारित होगी" },
    nextClassTime = nextClassTime.ifBlank { timing }
)

fun FsContentItem.toUiLiveClass(): LiveClassItem = LiveClassItem(
    id = id,
    courseId = courseId,
    batchId = batchId,
    batchName = batchName.ifBlank { "Batch" },
    subject = subject,
    chapter = chapter.ifBlank { "अध्याय" },
    title = title,
    teacherName = ownerName.ifBlank { "Teacher" },
    scheduleTime = scheduleLabel.ifBlank { createdAt.formatShortDate("निर्धारित") },
    durationMin = 60,
    viewersCount = authorizedUids.size,
    status = if (status == "PUBLISHED") LiveStatus.UPCOMING else LiveStatus.ENDED,
    resourceUrl = resourceUrl
)

fun FsContentItem.toUiRecording(): RecordedLecture = RecordedLecture(
    id = id,
    courseId = courseId,
    batchId = batchId,
    subject = subject,
    chapter = chapter.ifBlank { "अध्याय" },
    title = title,
    teacherName = ownerName.ifBlank { "Teacher" },
    duration = durationLabel.ifBlank { "45 min" },
    watchedPercent = 0,
    uploadDate = createdAt.formatShortDate("आज"),
    hasAiSummary = false,
    keyTakeaway = definitionHighlight.ifBlank { formulaHighlight.ifBlank { description } },
    resourceUrl = resourceUrl
)

fun FsContentItem.toUiStudyMaterial(bookmarked: Boolean): StudyMaterial = StudyMaterial(
    id = id,
    courseId = courseId,
    batchId = batchId,
    subject = subject,
    chapter = chapter.ifBlank { "अध्याय" },
    title = title,
    type = when (contentType) {
        "PDF" -> MaterialType.PDF
        "FORMULA_SHEET" -> MaterialType.FORMULA_SHEET
        "PYQ" -> MaterialType.PYQ
        else -> MaterialType.NOTES
    },
    sizeLabel = status,
    uploadedBy = ownerName.ifBlank { "Teacher" },
    date = createdAt.formatShortDate("आज"),
    version = status,
    pages = 1,
    definitionHighlight = definitionHighlight.ifBlank { description.ifBlank { "सरल हिंदी व्याख्या" } },
    formulaHighlight = formulaHighlight.ifBlank { "Batch: ${batchName.ifBlank { batchId }} • Status: $status" },
    isBookmarked = bookmarked,
    resourceUrl = resourceUrl
)

fun FsNotice.toUiNotice(): NoticeItem = NoticeItem(
    id = id,
    title = title,
    description = description,
    targetAudience = targetLabel.ifBlank { if (targetScope == "PLATFORM") "Entire Platform" else "Batch" },
    batchId = if (targetScope == "PLATFORM") null else batchId.ifBlank { null },
    priority = when (priority) {
        "HIGH" -> NoticePriority.HIGH
        "EXAM" -> NoticePriority.EXAM
        else -> NoticePriority.NORMAL
    },
    date = createdAt.formatShortDate("आज"),
    createdBy = createdByName.ifBlank { "Admin" },
    isRead = true
)

fun FsDoubt.toUiDoubt(): DoubtItem = DoubtItem(
    id = id,
    courseId = courseId,
    batchId = batchId,
    subject = subject,
    chapter = chapter.ifBlank { "अध्याय प्रश्न" },
    studentName = studentName,
    question = question,
    askedAt = createdAt.formatShortDate("अभी"),
    status = when (status) {
        "ANSWERED" -> DoubtStatus.ANSWERED
        "RESOLVED" -> DoubtStatus.RESOLVED
        else -> DoubtStatus.OPEN
    },
    teacherReply = teacherReply.ifBlank { null },
    replyBy = replyBy.ifBlank { null }
)

fun FsAssignment.toUiAssignment(submitted: Boolean): AssignmentItem = AssignmentItem(
    id = id,
    courseId = courseId,
    batchId = batchId,
    subject = subject,
    chapter = chapter.ifBlank { "गृहकार्य" },
    title = title,
    description = description,
    totalMarks = totalMarks.toInt(),
    deadline = deadline,
    status = if (submitted) AssignmentStatus.SUBMITTED else AssignmentStatus.PENDING
)

fun FsNotification.toUiNotification(): AppNotification {
    val dest = when (targetScreen) {
        "Batches" -> NavDestination.Batches
        "NotesPdfs" -> NavDestination.NotesPdfs
        "Notices" -> NavDestination.Notices
        "Doubts" -> NavDestination.Doubts
        "LiveClasses" -> NavDestination.LiveClasses
        "Tests" -> NavDestination.Tests
        "Assignments" -> NavDestination.Assignments
        else -> NavDestination.Notifications
    }
    val cat = when (category) {
        "LIVE" -> NotificationCategory.LIVE
        "MATERIAL" -> NotificationCategory.MATERIAL
        "TEST" -> NotificationCategory.TEST
        "ASSIGNMENT" -> NotificationCategory.ASSIGNMENT
        "DOUBT" -> NotificationCategory.DOUBT
        else -> NotificationCategory.NOTICE
    }
    return AppNotification(
        id = id,
        title = title,
        message = message,
        category = cat,
        timeAgo = createdAt.formatShortDate("अभी"),
        targetDestination = dest,
        isRead = read
    )
}

fun FsCustomTest.toUiTestQuiz(attemptScore: Int?): TestQuiz {
    val parsedMcqs = mutableListOf<McqQuestion>()
    try {
        val arr = org.json.JSONArray(questionsJson)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val qType = obj.optString("type", "MCQ")
            val qText = obj.optString("text")
            if (qText.isBlank()) continue
            val optsArr = obj.optJSONArray("options")
            val opts = when {
                qType == "TRUE_FALSE" -> listOf("सत्य (True)", "असत्य (False)")
                optsArr != null && optsArr.length() > 0 -> (0 until optsArr.length()).map { optsArr.optString(it) }
                else -> listOf("स्व-मूल्यांकन उत्तर लिखा गया", "शिक्षक मूल्यांकन लंबित")
            }
            parsedMcqs.add(
                McqQuestion(
                    id = "${id}_q$i",
                    text = "[$qType] $qText",
                    options = opts,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = obj.optString("explanation", "शिक्षक द्वारा निर्धारित प्रश्न।"),
                    formulaOrTip = obj.optString("tip", "सही विकल्प चुनें और आत्मविश्वास से हल करें।")
                )
            )
        }
    } catch (_: Exception) {}
    return TestQuiz(
        id = id,
        courseId = courseId,
        batchId = batchId,
        title = title,
        category = if (status == "PUBLISHED") "Teacher Test" else "Draft ($status)",
        subject = subject.ifBlank { "विषय" },
        chapter = chapter.ifBlank { "अध्याय" },
        durationMin = durationMin.toInt().coerceAtLeast(1),
        totalMarks = totalMarks.toInt().coerceAtLeast(1),
        negativeMarking = negativeMarking,
        status = if (attemptScore != null) TestStatus.COMPLETED else TestStatus.AVAILABLE,
        lastScore = attemptScore,
        questions = parsedMcqs
    )
}

fun liveIntegrationStatuses(): List<IntegrationStatus> = listOf(
    IntegrationStatus("Google Sign-In + Firebase Auth", "वास्तविक प्रमाणीकरण व सुरक्षित सत्र", true, "LIVE"),
    IntegrationStatus("Cloud Firestore + RBAC Rules", "Zero-trust भूमिका और बैच डेटा सुरक्षा", true, "LIVE"),
    IntegrationStatus("Gemini AI Study Analyzer", "Firebase AI Logic (व्याख्यान विश्लेषण व MCQ)", true, "LIVE"),
    IntegrationStatus("On-Device A4 PDF Generator", "अध्ययन पैक से वास्तविक PDF निर्माण व शेयर", true, "LIVE"),
    IntegrationStatus("Live Chat, Moderation & Attendance", "बैच-सुरक्षित चैट, पिन, म्यूट/ब्लॉक व हाजिरी", true, "LIVE"),
    IntegrationStatus("Video & Live Player (YouTube/MP4/HLS)", "सुरक्षित HTTPS लिंक से लाइव और रिकॉर्डेड प्लेबैक", true, "LIVE"),
    IntegrationStatus("Email/Password & OTP Login", "Firebase Console में अलग से सक्रिय करें", false, "Pending Console"),
    IntegrationStatus("Direct Camera Broadcast (WebRTC)", "कस्टम इन-ऐप कैमरा स्ट्रीमिंग सर्वर", false, "Pending External"),
    IntegrationStatus("Binary File Uploads (Cloud Storage)", "फ़ोन से सीधे MP4/PDF अपलोड बकेट", false, "Pending External"),
    IntegrationStatus("FCM Push Notifications", "बैकग्राउंड मोबाइल पुश अलर्ट", false, "Pending External")
)
