package com.example.ui.state

import androidx.lifecycle.ViewModel
import com.example.ui.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AuthScreenMode { LOGIN, REGISTER }

data class AppUiState(
    val isDarkTheme: Boolean = false,
    val useHindiLabels: Boolean = true,
    val authMode: AuthScreenMode = AuthScreenMode.LOGIN,
    val currentUser: UserAccount? = null,
    val backStack: List<NavDestination> = listOf(NavDestination.Dashboard),
    val searchQuery: String = "",
    val toastMessage: String? = null,
    val toastIsError: Boolean = false,
    // Reactive collections supporting real in-app Part 1 interactions
    val users: List<UserAccount> = DemoRepository.users,
    val courses: List<Course> = DemoRepository.courses,
    val batches: List<Batch> = DemoRepository.batches,
    val subjects: List<SubjectItem> = DemoRepository.subjects,
    val liveClasses: List<LiveClassItem> = DemoRepository.liveClasses,
    val recordedClasses: List<RecordedLecture> = DemoRepository.recordedClasses,
    val studyMaterials: List<StudyMaterial> = DemoRepository.studyMaterials,
    val tests: List<TestQuiz> = DemoRepository.tests,
    val assignments: List<AssignmentItem> = DemoRepository.assignments,
    val doubts: List<DoubtItem> = DemoRepository.doubts,
    val notices: List<NoticeItem> = DemoRepository.notices,
    val notifications: List<AppNotification> = DemoRepository.notifications,
    val calendarEvents: List<CalendarEvent> = DemoRepository.calendarEvents,
    val mediaAssets: List<MediaAsset> = DemoRepository.mediaAssets,
    val integrations: List<IntegrationStatus> = DemoRepository.integrations,
    val soundPreferences: SoundPreferences = SoundPreferences(),
    val notifLiveEnabled: Boolean = true,
    val notifMaterialEnabled: Boolean = true,
    val notifTestEnabled: Boolean = true,
    // Active test runner state
    val activeTestId: String? = null,
    val selectedLiveClassId: String? = null,
    val teacherLiveActive: Boolean = false,
    val teacherMicOn: Boolean = true,
    val teacherCamOn: Boolean = true,
    // Live Firebase Part 2 fields
    val isLiveBackend: Boolean = false,
    val isProfileLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val profileError: String? = null,
    val liveProfile: com.example.data.FsUserProfile? = null,
    val liveUsers: List<com.example.data.FsUserProfile> = emptyList(),
    val liveBoards: List<com.example.data.FsBoard> = emptyList(),
    val liveAcademicClasses: List<com.example.data.FsAcademicClass> = emptyList(),
    val liveCourses: List<com.example.data.FsCourse> = emptyList(),
    val liveBatches: List<com.example.data.FsBatch> = emptyList(),
    val liveContents: List<com.example.data.FsContentItem> = emptyList(),
    val liveNotices: List<com.example.data.FsNotice> = emptyList(),
    val liveDoubts: List<com.example.data.FsDoubt> = emptyList(),
    val liveAssignments: List<com.example.data.FsAssignment> = emptyList(),
    val liveAuditLogs: List<com.example.data.FsAuditLog> = emptyList(),
    val liveTestAttempts: List<com.example.data.FsTestAttempt> = emptyList(),
    val bookmarkedMaterialIds: Set<String> = emptySet(),
    val submittedAssignmentIds: Set<String> = emptySet(),
    // Part 3: Live Classroom, AI Study Lab, Attendance, Custom Tests, Watch History
    val liveChatMessages: List<com.example.data.FsLiveChatMessage> = emptyList(),
    val liveBatchModeration: Map<String, com.example.data.FsBatchModeration> = emptyMap(),
    val liveAttendance: List<com.example.data.FsAttendanceRecord> = emptyList(),
    val liveAiAnalyses: List<com.example.data.FsAiAnalysis> = emptyList(),
    val liveCustomTests: List<com.example.data.FsCustomTest> = emptyList(),
    val liveWatchHistory: List<com.example.data.FsWatchHistory> = emptyList(),
    val aiAnalyzing: Boolean = false,
    val aiStatusMessage: String? = null
) {
    val currentDestination: NavDestination
        get() = backStack.lastOrNull() ?: NavDestination.Dashboard

    val canNavigateBack: Boolean
        get() = backStack.size > 1

    val unreadNotificationCount: Int
        get() = visibleNotifications.count { !it.isRead }

    // Strict role + batch isolation helpers (enforced server-side by firestore.rules in live mode)
    val visibleBatches: List<Batch>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return batches
            return when (user.role) {
                UserRole.ADMIN -> batches
                UserRole.TEACHER -> batches.filter { it.id in user.assignedBatchIds }
                UserRole.STUDENT -> batches.filter { it.id in user.enrolledBatchIds }
            }
        }

    val visibleCourses: List<Course>
        get() {
            val user = currentUser ?: return emptyList()
            return when (user.role) {
                UserRole.ADMIN -> courses
                UserRole.TEACHER, UserRole.STUDENT -> {
                    val allowedCourseIds = visibleBatches.map { it.courseId }.toSet()
                    if (isLiveBackend && allowedCourseIds.isEmpty()) emptyList()
                    else courses.filter { it.id in allowedCourseIds }
                }
            }
        }

    val visibleLiveClasses: List<LiveClassItem>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return liveClasses
            return when (user.role) {
                UserRole.ADMIN -> liveClasses
                UserRole.TEACHER -> liveClasses.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> liveClasses.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleRecordings: List<RecordedLecture>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return recordedClasses
            return when (user.role) {
                UserRole.ADMIN -> recordedClasses
                UserRole.TEACHER -> recordedClasses.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> recordedClasses.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleMaterials: List<StudyMaterial>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return studyMaterials
            return when (user.role) {
                UserRole.ADMIN -> studyMaterials
                UserRole.TEACHER -> studyMaterials.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> studyMaterials.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleTests: List<TestQuiz>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return tests
            return when (user.role) {
                UserRole.ADMIN -> tests
                UserRole.TEACHER -> tests.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> tests.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleAssignments: List<AssignmentItem>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return assignments
            return when (user.role) {
                UserRole.ADMIN -> assignments
                UserRole.TEACHER -> assignments.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> assignments.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleDoubts: List<DoubtItem>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return doubts
            return when (user.role) {
                UserRole.ADMIN -> doubts
                UserRole.TEACHER -> doubts.filter { it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> doubts.filter { it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleNotices: List<NoticeItem>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return notices
            return when (user.role) {
                UserRole.ADMIN -> notices
                UserRole.TEACHER -> notices.filter { it.batchId == null || it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> notices.filter { it.batchId == null || it.batchId in user.enrolledBatchIds }
            }
        }

    val visibleNotifications: List<AppNotification>
        get() {
            val user = currentUser ?: return emptyList()
            if (isLiveBackend) return notifications
            return when (user.role) {
                UserRole.ADMIN -> notifications
                UserRole.TEACHER -> notifications.filter { it.batchId == null || it.batchId in user.assignedBatchIds }
                UserRole.STUDENT -> notifications.filter { it.batchId == null || it.batchId in user.enrolledBatchIds }
            }
        }
}

class AppViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun setDarkTheme(dark: Boolean) {
        _uiState.update { it.copy(isDarkTheme = dark) }
    }

    fun setHindiLabels(hindi: Boolean) {
        _uiState.update { it.copy(useHindiLabels = hindi) }
    }

    fun setAuthMode(mode: AuthScreenMode) {
        _uiState.update { it.copy(authMode = mode) }
    }

    fun showMessage(msg: String, isError: Boolean = false) {
        _uiState.update { it.copy(toastMessage = msg, toastIsError = isError) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(toastMessage = null, toastIsError = false) }
    }

    fun loginWithDemoAccount(role: UserRole) {
        val target = _uiState.value.users.firstOrNull { it.role == role && it.status == AccountStatus.ACTIVE }
        if (target != null) {
            _uiState.update {
                it.copy(
                    currentUser = target,
                    backStack = listOf(NavDestination.Dashboard),
                    toastMessage = "Demo Mode: ${target.role.labelEn} पैनल खुला (${target.id}) — वास्तविक प्रमाणीकरण Part 2 में Backend पर होगा।"
                )
            }
        }
    }

    fun loginWithCredentials(identifier: String, password: String) {
        val trimmed = identifier.trim().lowercase()
        if (trimmed.isEmpty() || password.length < 4) {
            showMessage("कृपया सही मोबाइल नंबर/ईमेल और कम से कम 4 अक्षर का पासवर्ड डालें।", isError = true)
            return
        }
        val matched = _uiState.value.users.firstOrNull {
            it.email.lowercase() == trimmed || it.mobile == trimmed || it.id.lowercase() == trimmed
        }
        val user = matched ?: _uiState.value.users.first { it.role == UserRole.STUDENT }
        if (user.status == AccountStatus.PENDING_APPROVAL) {
            showMessage("आपका Teacher खाता अभी Admin Approval के लिए लंबित है।", isError = true)
            return
        }
        if (user.status == AccountStatus.SUSPENDED) {
            showMessage("यह खाता अस्थायी रूप से निलंबित है। Admin से संपर्क करें।", isError = true)
            return
        }
        _uiState.update {
            it.copy(
                currentUser = user,
                backStack = listOf(NavDestination.Dashboard),
                toastMessage = if (matched != null) {
                    "स्वागत है, ${user.name}! (Demo Session)"
                } else {
                    "Demo Preview: Student पैनल (${user.id}) के रूप में लॉग इन किया गया।"
                }
            )
        }
    }

    fun registerAccount(name: String, email: String, mobile: String, role: UserRole) {
        if (name.isBlank() || email.isBlank() || mobile.length < 10) {
            showMessage("कृपया नाम, ईमेल और 10 अंकों का मोबाइल नंबर भरें।", isError = true)
            return
        }
        val nextNum = _uiState.value.users.count { it.role == role } + 1
        val newId = "${role.prefix}${nextNum.toString().padStart(3, '0')}"
        val newUser = UserAccount(
            id = newId,
            name = name.trim(),
            email = email.trim(),
            mobile = mobile.trim(),
            role = role,
            status = if (role == UserRole.TEACHER) AccountStatus.PENDING_APPROVAL else AccountStatus.ACTIVE,
            enrolledBatchIds = if (role == UserRole.STUDENT) listOf("batch_main_morning") else emptyList(),
            joinedDate = "Dec 2026"
        )
        _uiState.update {
            if (role == UserRole.TEACHER) {
                it.copy(
                    users = it.users + newUser,
                    authMode = AuthScreenMode.LOGIN,
                    toastMessage = "Demo पंजीकरण प्राप्त ($newId)। Teacher खाते के लिए Admin Approval आवश्यक होगा।"
                )
            } else {
                it.copy(
                    users = it.users + newUser,
                    currentUser = newUser,
                    backStack = listOf(NavDestination.Dashboard),
                    toastMessage = "बधाई हो ${newUser.name}! Student खाता ($newId) तैयार है (Demo Mode)।"
                )
            }
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                currentUser = null,
                backStack = listOf(NavDestination.Dashboard),
                searchQuery = "",
                activeTestId = null,
                selectedLiveClassId = null,
                teacherLiveActive = false,
                toastMessage = "आप सफलतापूर्वक लॉग आउट हो गए हैं।"
            )
        }
    }

    fun navigateTo(destination: NavDestination, clearBackStack: Boolean = false) {
        _uiState.update { state ->
            val updated = if (clearBackStack) {
                listOf(destination)
            } else if (state.currentDestination == destination) {
                state.backStack
            } else {
                state.backStack + destination
            }
            state.copy(backStack = updated, activeTestId = null)
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.activeTestId != null) {
            _uiState.update { it.copy(activeTestId = null) }
            return true
        }
        if (state.backStack.size > 1) {
            _uiState.update { it.copy(backStack = it.backStack.dropLast(1)) }
            return true
        }
        return false
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun markNotificationRead(id: String) {
        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { if (it.id == id) it.copy(isRead = true) else it }
            )
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
        }
        showMessage("सभी नोटिफिकेशन पढ़े गए के रूप में चिह्नित किए गए।")
    }

    fun toggleBookmarkMaterial(id: String) {
        _uiState.update { state ->
            state.copy(
                studyMaterials = state.studyMaterials.map {
                    if (it.id == id) it.copy(isBookmarked = !it.isBookmarked) else it
                }
            )
        }
    }

    fun approveTeacher(userId: String) {
        _uiState.update { state ->
            state.copy(
                users = state.users.map {
                    if (it.id == userId) it.copy(status = AccountStatus.ACTIVE, assignedBatchIds = listOf("batch_main_weekend")) else it
                },
                toastMessage = "शिक्षक खाता स्वीकृत किया गया (Demo State)।"
            )
        }
    }

    fun toggleUserSuspension(userId: String) {
        _uiState.update { state ->
            state.copy(
                users = state.users.map {
                    if (it.id == userId) {
                        val next = if (it.status == AccountStatus.SUSPENDED) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
                        it.copy(status = next)
                    } else it
                },
                toastMessage = "खाता स्थिति अपडेट हो गई (Demo State)।"
            )
        }
    }

    fun submitDoubt(subject: String, chapter: String, question: String, batchId: String) {
        val user = _uiState.value.currentUser ?: return
        val batch = _uiState.value.batches.firstOrNull { it.id == batchId } ?: return
        if (question.isBlank()) {
            showMessage("कृपया अपना प्रश्न लिखें।", isError = true)
            return
        }
        val newDoubt = DoubtItem(
            id = "dbt_${System.currentTimeMillis()}",
            courseId = batch.courseId,
            batchId = batch.id,
            subject = subject,
            chapter = chapter,
            studentName = user.name,
            question = question.trim(),
            askedAt = "अभी",
            status = DoubtStatus.OPEN
        )
        _uiState.update {
            it.copy(
                doubts = listOf(newDoubt) + it.doubts,
                toastMessage = "आपका डाउट ${batch.name} में भेज दिया गया!"
            )
        }
    }

    fun replyToDoubt(doubtId: String, replyText: String) {
        val user = _uiState.value.currentUser ?: return
        if (replyText.isBlank()) return
        _uiState.update { state ->
            state.copy(
                doubts = state.doubts.map {
                    if (it.id == doubtId) it.copy(
                        teacherReply = replyText.trim(),
                        replyBy = user.name,
                        status = DoubtStatus.ANSWERED
                    ) else it
                },
                toastMessage = "उत्तर सफलतापूर्वक जोड़ दिया गया!"
            )
        }
    }

    fun submitAssignment(assignmentId: String, note: String) {
        _uiState.update { state ->
            state.copy(
                assignments = state.assignments.map {
                    if (it.id == assignmentId) it.copy(
                        status = AssignmentStatus.SUBMITTED,
                        submittedNote = note.ifBlank { "उत्तर कॉपी (Demo Submission) संलग्न है।" }
                    ) else it
                },
                toastMessage = "असाइनमेंट जमा हो गया (Demo Mode)!"
            )
        }
    }

    fun startTest(testId: String) {
        _uiState.update { it.copy(activeTestId = testId) }
    }

    fun completeTest(testId: String, score: Int) {
        _uiState.update { state ->
            state.copy(
                tests = state.tests.map {
                    if (it.id == testId) it.copy(status = TestStatus.COMPLETED, lastScore = score) else it
                },
                activeTestId = null,
                toastMessage = "शाबाश! आपने $score अंक प्राप्त किए!"
            )
        }
    }

    fun publishNotice(title: String, desc: String, priority: NoticePriority, batchId: String?) {
        val user = _uiState.value.currentUser ?: return
        if (title.isBlank() || desc.isBlank()) {
            showMessage("कृपया शीर्षक और विवरण दोनों लिखें।", isError = true)
            return
        }
        val audienceLabel = if (batchId == null) "Entire Platform" else {
            _uiState.value.batches.firstOrNull { it.id == batchId }?.name ?: "Selected Batch"
        }
        val notice = NoticeItem(
            id = "ntc_${System.currentTimeMillis()}",
            title = title.trim(),
            description = desc.trim(),
            targetAudience = audienceLabel,
            batchId = batchId,
            priority = priority,
            date = "आज",
            createdBy = "${user.name} (${user.id})",
            isRead = false
        )
        _uiState.update {
            it.copy(
                notices = listOf(notice) + it.notices,
                toastMessage = "सूचना '$audienceLabel' के लिए प्रकाशित की गई (Demo)।"
            )
        }
    }

    fun uploadDemoContent(batchId: String, subject: String, chapter: String, title: String, type: MaterialType) {
        val user = _uiState.value.currentUser ?: return
        val batch = _uiState.value.batches.firstOrNull { it.id == batchId } ?: return
        if (title.isBlank()) {
            showMessage("कृपया सामग्री का शीर्षक लिखें।", isError = true)
            return
        }
        val newMaterial = StudyMaterial(
            id = "mat_${System.currentTimeMillis()}",
            courseId = batch.courseId,
            batchId = batch.id,
            subject = subject,
            chapter = chapter.ifBlank { "अध्याय 1" },
            title = title.trim(),
            type = type,
            sizeLabel = "Demo File (1.2 MB)",
            uploadedBy = user.name,
            date = "आज",
            pages = 5,
            definitionHighlight = "Demo Preview: वास्तविक PDF अपलोड और Object Storage Part 2 में जुड़ेगा।",
            formulaHighlight = "सही बैच: ${batch.name} (अन्य बैचों से सुरक्षित अलग)"
        )
        _uiState.update {
            it.copy(
                studyMaterials = listOf(newMaterial) + it.studyMaterials,
                toastMessage = "सामग्री '${batch.name}' में जोड़ी गई (Demo Mode)।"
            )
        }
    }

    fun updateSoundPrefs(transform: (SoundPreferences) -> SoundPreferences) {
        _uiState.update { it.copy(soundPreferences = transform(it.soundPreferences)) }
    }

    fun toggleNotifLive(enabled: Boolean) { _uiState.update { it.copy(notifLiveEnabled = enabled) } }
    fun toggleNotifMaterial(enabled: Boolean) { _uiState.update { it.copy(notifMaterialEnabled = enabled) } }
    fun toggleNotifTest(enabled: Boolean) { _uiState.update { it.copy(notifTestEnabled = enabled) } }

    fun toggleTeacherLive() {
        _uiState.update {
            val next = !it.teacherLiveActive
            it.copy(
                teacherLiveActive = next,
                toastMessage = if (next) "Live Studio Preview शुरू (वास्तविक HLS स्ट्रीमिंग Pending)।" else "Live Studio Preview बंद किया गया।"
            )
        }
    }

    fun toggleTeacherMic() { _uiState.update { it.copy(teacherMicOn = !it.teacherMicOn) } }
    fun toggleTeacherCam() { _uiState.update { it.copy(teacherCamOn = !it.teacherCamOn) } }
    fun selectLiveClass(id: String?) { _uiState.update { it.copy(selectedLiveClassId = id) } }
}
