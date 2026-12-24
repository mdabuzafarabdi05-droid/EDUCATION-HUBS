package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.ui.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LiveAppViewModel(
    private val repo: StudentHubsRepository,
    val currentUserId: String,
    private val classroomRepo: ClassroomRepository,
    private val aiAnalyzer: AiStudyAnalyzer = AiStudyAnalyzer()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppUiState(
            isLiveBackend = true,
            isProfileLoading = true,
            currentUser = null,
            users = emptyList(),
            courses = emptyList(),
            batches = emptyList(),
            liveClasses = emptyList(),
            recordedClasses = emptyList(),
            studyMaterials = emptyList(),
            assignments = emptyList(),
            doubts = emptyList(),
            notices = emptyList(),
            notifications = emptyList(),
            mediaAssets = emptyList(),
            tests = DemoRepository.tests,
            subjects = DemoRepository.subjects,
            integrations = liveIntegrationStatuses()
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var roleObserversJob: Job? = null
    private var moderationJobs: MutableMap<String, Job> = mutableMapOf()
    private var activeRoleKey: String? = null

    private fun rebuildTests(
        attempts: List<FsTestAttempt>,
        customTests: List<FsCustomTest>
    ): List<TestQuiz> {
        val latestByTest = attempts.groupBy { it.testId }
            .mapValues { (_, items) -> items.maxByOrNull { it.createdAt?.seconds ?: 0L } }
        val baseMerged = DemoRepository.tests.map { base ->
            val att = latestByTest[base.id]
            if (att != null) base.copy(status = TestStatus.COMPLETED, lastScore = att.score.toInt())
            else base
        }
        val customMerged = customTests.map { ct ->
            val att = latestByTest[ct.id]
            ct.toUiTestQuiz(att?.score?.toInt())
        }
        return customMerged + baseMerged
    }

    private fun rebuildRecordings(
        contents: List<FsContentItem>,
        history: List<FsWatchHistory>
    ): List<RecordedLecture> {
        val byId = history.associateBy { it.contentId }
        return contents.filter { it.contentType == "RECORDED" }.map { item ->
            val base = item.toUiRecording()
            val h = byId[item.id]
            if (h != null) base.copy(watchedPercent = h.watchedPercent.toInt()) else base
        }
    }

    init {
        startCoreObservers()
    }

    private fun startCoreObservers() {
        viewModelScope.launch {
            repo.observeMyProfile(currentUserId)
                .catch { e -> handleFlowError(e, "प्रोफ़ाइल लोड नहीं हो सकी।") { msg ->
                    _uiState.update { it.copy(isProfileLoading = false, profileError = msg) }
                }}
                .collect { profile ->
                    _uiState.update { s ->
                        s.copy(
                            isProfileLoading = false,
                            profileError = null,
                            liveProfile = profile,
                            currentUser = profile?.toUiAccount()
                        )
                    }
                    val nextKey = if (profile != null && profile.status == "ACTIVE") {
                        "${profile.role}_${profile.status}"
                    } else null
                    if (nextKey != activeRoleKey) {
                        activeRoleKey = nextKey
                        roleObserversJob?.cancel()
                        if (nextKey != null && profile != null) {
                            startRoleScopedObservers(profile.role)
                        }
                    }
                }
        }

        viewModelScope.launch {
            repo.observeMySettings(currentUserId)
                .catch { e -> handleFlowError(e, null) {} }
                .collect { fs ->
                    _uiState.update {
                        it.copy(
                            isDarkTheme = fs.darkTheme,
                            useHindiLabels = fs.useHindiLabels,
                            notifLiveEnabled = fs.notifLive,
                            notifMaterialEnabled = fs.notifMaterial,
                            notifTestEnabled = fs.notifTest,
                            soundPreferences = SoundPreferences(
                                masterEnabled = fs.soundMaster,
                                volume = fs.soundVolume.toFloat().coerceIn(0f, 1f),
                                notificationSound = fs.soundNotif,
                                joinClassSound = fs.soundJoin,
                                backgroundMusic = fs.soundBgMusic
                            )
                        )
                    }
                }
        }

        viewModelScope.launch {
            repo.observeMyNotifications(currentUserId)
                .catch { e -> handleFlowError(e, null) {} }
                .collect { list ->
                    _uiState.update { it.copy(notifications = list.map { n -> n.toUiNotification() }) }
                }
        }

        viewModelScope.launch {
            repo.observeMyTestAttempts(currentUserId)
                .catch { e -> handleFlowError(e, null) {} }
                .collect { attempts ->
                    _uiState.update { s ->
                        s.copy(
                            liveTestAttempts = attempts,
                            tests = rebuildTests(attempts, s.liveCustomTests)
                        )
                    }
                }
        }
    }

    private fun startRoleScopedObservers(role: String) {
        roleObserversJob = viewModelScope.launch {
            launch {
                repo.observeBoards(currentUserId)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { boards -> _uiState.update { it.copy(liveBoards = boards) } }
            }
            launch {
                repo.observeClasses(currentUserId)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { cls -> _uiState.update { it.copy(liveAcademicClasses = cls) } }
            }
            launch {
                combine(
                    repo.observeCourses(currentUserId),
                    repo.observeBatchesForRole(currentUserId, role)
                ) { courses, batches -> courses to batches }
                    .catch { e -> handleFlowError(e, "कोर्स व बैच डेटा लोड नहीं हो सका।") { msg -> showMessage(msg, true) } }
                    .collect { (courses, batches) ->
                        _uiState.update { s ->
                            s.copy(
                                liveCourses = courses,
                                liveBatches = batches,
                                courses = courses.map { c -> c.toUiCourse(batches) },
                                batches = batches.map { b -> b.toUiBatch() }
                            )
                        }
                        batches.forEach { batch ->
                            if (batch.id !in moderationJobs) {
                                moderationJobs[batch.id] = launch {
                                    classroomRepo.observeBatchModeration(currentUserId, batch.id)
                                        .catch { e -> handleFlowError(e, null) {} }
                                        .collect { mod ->
                                            if (mod != null) {
                                                _uiState.update { st ->
                                                    st.copy(liveBatchModeration = st.liveBatchModeration + (batch.id to mod))
                                                }
                                            }
                                        }
                                }
                            }
                        }
                    }
            }
            launch {
                repo.observeContentsForRole(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { contents ->
                        _uiState.update { s ->
                            val lives = contents.filter { it.contentType == "LIVE" }.map { it.toUiLiveClass() }
                            val recs = rebuildRecordings(contents, s.liveWatchHistory)
                            val mats = contents.filter { it.contentType !in setOf("LIVE", "RECORDED") }
                                .map { it.toUiStudyMaterial(it.id in s.bookmarkedMaterialIds) }
                            val media = contents.map {
                                MediaAsset(
                                    id = it.id,
                                    fileName = it.title,
                                    fileType = it.contentType,
                                    sizeLabel = it.status,
                                    courseName = it.subject,
                                    batchName = it.batchName.ifBlank { it.batchId },
                                    uploadedBy = it.ownerName,
                                    status = it.status,
                                    date = it.topic.ifBlank { "Live Metadata" }
                                )
                            }
                            s.copy(
                                liveContents = contents,
                                liveClasses = lives,
                                recordedClasses = recs,
                                studyMaterials = mats,
                                mediaAssets = media
                            )
                        }
                    }
            }
            launch {
                repo.observeNoticesForRole(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list ->
                        _uiState.update { it.copy(liveNotices = list, notices = list.map { n -> n.toUiNotice() }) }
                    }
            }
            launch {
                repo.observeDoubtsForRole(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list ->
                        _uiState.update { it.copy(liveDoubts = list, doubts = list.map { d -> d.toUiDoubt() }) }
                    }
            }
            launch {
                repo.observeAssignmentsForRole(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list ->
                        _uiState.update { s ->
                            s.copy(
                                liveAssignments = list,
                                assignments = list.map { a -> a.toUiAssignment(a.id in s.submittedAssignmentIds) }
                            )
                        }
                    }
            }
            if (role == "ADMIN") {
                launch {
                    repo.observeAllUsers(currentUserId)
                        .catch { e -> handleFlowError(e, "उपयोगकर्ता सूची लोड नहीं हो सकी।") { msg -> showMessage(msg, true) } }
                        .collect { list ->
                            _uiState.update { it.copy(liveUsers = list, users = list.map { u -> u.toUiAccount() }) }
                        }
                }
                launch {
                    repo.observeAuditLogs(currentUserId)
                        .catch { e -> handleFlowError(e, null) {} }
                        .collect { logs -> _uiState.update { it.copy(liveAuditLogs = logs) } }
                }
            }
            // Part 3 Real-time Classroom Observers
            launch {
                classroomRepo.observeLiveChat(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { msgs -> _uiState.update { it.copy(liveChatMessages = msgs) } }
            }
            launch {
                classroomRepo.observeAttendance(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list -> _uiState.update { it.copy(liveAttendance = list) } }
            }
            launch {
                classroomRepo.observeAiAnalyses(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list -> _uiState.update { it.copy(liveAiAnalyses = list) } }
            }
            launch {
                classroomRepo.observeCustomTests(currentUserId, role)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { list ->
                        _uiState.update { s ->
                            s.copy(
                                liveCustomTests = list,
                                tests = rebuildTests(s.liveTestAttempts, list)
                            )
                        }
                    }
            }
            launch {
                classroomRepo.observeWatchHistory(currentUserId)
                    .catch { e -> handleFlowError(e, null) {} }
                    .collect { history ->
                        _uiState.update { s ->
                            s.copy(
                                liveWatchHistory = history,
                                recordedClasses = rebuildRecordings(s.liveContents, history)
                            )
                        }
                    }
            }
        }
    }

    private fun handleFlowError(error: Throwable, userPrefix: String?, onUiError: (String) -> Unit) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val msg = fsError?.unwrapFirestoreMessage() ?: error.unwrapFirestoreMessage(userPrefix ?: "डेटा सिंक त्रुटि।")
        if (userPrefix != null) onUiError(msg)
    }

    // --- ONBOARDING ---
    fun completeOnboarding(name: String, mobile: String, requestedRole: String, specialization: String) {
        if (name.isBlank()) {
            showMessage("कृपया अपना पूरा नाम लिखें।", true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = repo.registerOrCreateProfile(name, mobile, requestedRole, specialization)
            _uiState.update { it.copy(isSubmitting = false) }
            result.fold(
                onSuccess = { p ->
                    showMessage(
                        when {
                            p.role == "ADMIN" -> "स्वागत है Admin ${p.name}! पूरा प्लेटफ़ॉर्म कंट्रोल सक्रिय है।"
                            p.status == "PENDING_APPROVAL" -> "Teacher पंजीकरण जमा हुआ। Admin Approval के बाद पढ़ाने का एक्सेस मिलेगा।"
                            else -> "बधाई हो ${p.name}! आपका Student खाता तैयार है (${p.userCode})।"
                        }
                    )
                },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- NAVIGATION & UI ---
    fun showMessage(msg: String, isError: Boolean = false) {
        _uiState.update { it.copy(toastMessage = msg, toastIsError = isError) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(toastMessage = null, toastIsError = false) }
    }

    fun navigateTo(destination: NavDestination, clearBackStack: Boolean = false) {
        _uiState.update { state ->
            val updated = if (clearBackStack) listOf(destination)
            else if (state.currentDestination == destination) state.backStack
            else state.backStack + destination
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

    // --- SYNCED SETTINGS ---
    private fun persistSettings(transform: (AppUiState) -> AppUiState) {
        _uiState.update(transform)
        val s = _uiState.value
        val fs = FsUserSettings(
            darkTheme = s.isDarkTheme,
            useHindiLabels = s.useHindiLabels,
            notifLive = s.notifLiveEnabled,
            notifMaterial = s.notifMaterialEnabled,
            notifTest = s.notifTestEnabled,
            soundMaster = s.soundPreferences.masterEnabled,
            soundVolume = s.soundPreferences.volume.toDouble(),
            soundNotif = s.soundPreferences.notificationSound,
            soundJoin = s.soundPreferences.joinClassSound,
            soundBgMusic = s.soundPreferences.backgroundMusic
        )
        viewModelScope.launch {
            repo.saveUserSettings(fs).onFailure { e -> showMessage(e.unwrapFirestoreMessage(), true) }
        }
    }

    fun toggleTheme() = persistSettings { it.copy(isDarkTheme = !it.isDarkTheme) }
    fun setDarkTheme(dark: Boolean) = persistSettings { it.copy(isDarkTheme = dark) }
    fun setHindiLabels(hindi: Boolean) = persistSettings { it.copy(useHindiLabels = hindi) }
    fun updateSoundPrefs(transform: (SoundPreferences) -> SoundPreferences) =
        persistSettings { it.copy(soundPreferences = transform(it.soundPreferences)) }
    fun toggleNotifLive(en: Boolean) = persistSettings { it.copy(notifLiveEnabled = en) }
    fun toggleNotifMaterial(en: Boolean) = persistSettings { it.copy(notifMaterialEnabled = en) }
    fun toggleNotifTest(en: Boolean) = persistSettings { it.copy(notifTestEnabled = en) }

    // --- ADMIN ACTIONS ---
    fun seedStarterData() {
        val admin = _uiState.value.liveProfile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val res = repo.seedStarterAcademicData(admin)
            _uiState.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { showMessage("बिहार बोर्ड कक्षा 10 का स्टार्टर डेटा सफलतापूर्वक जुड़ गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun approveTeacher(userCodeOrUid: String) {
        val target = resolveUser(userCodeOrUid) ?: return
        val actorRole = _uiState.value.liveProfile?.role ?: "ADMIN"
        viewModelScope.launch {
            repo.updateUserStatus(target.uid, "ACTIVE", actorRole).fold(
                onSuccess = { showMessage("${target.name} को शिक्षक के रूप में स्वीकृत कर दिया गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun rejectTeacher(userCodeOrUid: String) {
        val target = resolveUser(userCodeOrUid) ?: return
        val actorRole = _uiState.value.liveProfile?.role ?: "ADMIN"
        viewModelScope.launch {
            repo.updateUserStatus(target.uid, "SUSPENDED", actorRole).fold(
                onSuccess = { showMessage("${target.name} का आवेदन अस्वीकृत/निलंबित किया गया।") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun toggleUserSuspension(userCodeOrUid: String) {
        val target = resolveUser(userCodeOrUid) ?: return
        val next = if (target.status == "SUSPENDED") "ACTIVE" else "SUSPENDED"
        val actorRole = _uiState.value.liveProfile?.role ?: "ADMIN"
        viewModelScope.launch {
            repo.updateUserStatus(target.uid, next, actorRole).fold(
                onSuccess = { showMessage("${target.name} की स्थिति अब '$next' है।") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    private fun resolveUser(idOrCode: String): FsUserProfile? =
        _uiState.value.liveUsers.firstOrNull { it.uid == idOrCode || it.userCode == idOrCode || it.id == idOrCode }

    fun createBoard(name: String, code: String) {
        if (name.isBlank() || code.isBlank()) {
            showMessage("कृपया बोर्ड का नाम और कोड लिखें।", true); return
        }
        viewModelScope.launch {
            repo.createBoard(name, code).fold(
                onSuccess = { showMessage("नया बोर्ड '$name' जुड़ गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun createAcademicClass(boardId: String, name: String, stream: String) {
        if (boardId.isBlank() || name.isBlank()) {
            showMessage("कृपया बोर्ड चुनें और कक्षा का नाम लिखें।", true); return
        }
        viewModelScope.launch {
            repo.createAcademicClass(boardId, name, stream).fold(
                onSuccess = { showMessage("कक्षा '$name' जुड़ गई!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun createCourse(name: String, subtitle: String, boardName: String, className: String, subjectsCsv: String) {
        if (name.isBlank()) {
            showMessage("कृपया कोर्स का नाम लिखें।", true); return
        }
        val subjects = subjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOf("गणित", "विज्ञान", "हिंदी") }
        viewModelScope.launch {
            repo.createCourse(
                boardName = boardName.ifBlank { "Bihar Board (BSEB)" },
                className = className.ifBlank { "Class 10" },
                streamName = "All Subjects",
                name = name,
                subtitle = subtitle.ifBlank { "बिहार बोर्ड कक्षा 10 • हिंदी माध्यम" },
                medium = "Hindi Medium",
                subjects = subjects
            ).fold(
                onSuccess = { showMessage("कोर्स '$name' Firestore में सेव हो गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun createBatchAndAssignTeacher(courseId: String, name: String, timing: String, teacherUid: String) {
        val course = _uiState.value.liveCourses.firstOrNull { it.id == courseId }
        val teacher = _uiState.value.liveUsers.firstOrNull { it.uid == teacherUid }
        if (course == null || teacher == null || name.isBlank()) {
            showMessage("कृपया कोर्स, शिक्षक और बैच का नाम चुनें।", true); return
        }
        viewModelScope.launch {
            repo.createBatch(course, name, timing.ifBlank { "06:30 AM – 08:30 AM" }, "Hindi Medium", teacher).fold(
                onSuccess = { showMessage("बैच '$name' बनाया गया और ${teacher.name} को आवंटित हुआ!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun enrollStudentInBatch(studentUid: String, batchId: String) {
        val student = _uiState.value.liveUsers.firstOrNull { it.uid == studentUid }
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (student == null || batch == null) {
            showMessage("कृपया विद्यार्थी और बैच चुनें।", true); return
        }
        viewModelScope.launch {
            repo.enrollStudentInBatch(student, batch).fold(
                onSuccess = { showMessage("${student.name} को '${batch.name}' में नामांकित कर दिया गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- TEACHER CONTENT MANAGEMENT ---
    fun createContent(
        batchId: String,
        subject: String,
        chapter: String,
        topic: String,
        title: String,
        description: String,
        definitionHighlight: String,
        formulaHighlight: String,
        contentType: String,
        status: String,
        resourceUrl: String = ""
    ) {
        val owner = _uiState.value.liveProfile ?: return
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null || title.isBlank()) {
            showMessage("कृपया बैच चुनें और शीर्षक लिखें।", true); return
        }
        val cleanUrl = resourceUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val check = VideoUrlHelper.parse(cleanUrl)
            if (check is ParsedVideoSource.Invalid) {
                showMessage(check.reasonHi, true); return
            }
            if (check is ParsedVideoSource.LocalPreview) {
                showMessage("सभी छात्रों के लिए कृपया YouTube या HTTPS MP4/HLS लिंक डालें।", true); return
            }
        }
        viewModelScope.launch {
            repo.createContentItem(
                batch = batch,
                owner = owner,
                subject = subject.ifBlank { "गणित" },
                chapter = chapter,
                topic = topic,
                contentType = contentType,
                title = title,
                description = description,
                definitionHighlight = definitionHighlight,
                formulaHighlight = formulaHighlight,
                resourceUrl = cleanUrl,
                status = status
            ).fold(
                onSuccess = { showMessage("सामग्री '$title' ($status) सुरक्षित रूप से सेव हुई!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateContentResourceUrl(contentId: String, resourceUrl: String) {
        val cleanUrl = resourceUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            val check = VideoUrlHelper.parse(cleanUrl)
            if (check is ParsedVideoSource.Invalid) {
                showMessage(check.reasonHi, true); return
            }
            if (check is ParsedVideoSource.LocalPreview) {
                showMessage("सभी छात्रों के लिए कृपया YouTube या HTTPS MP4/HLS लिंक डालें।", true); return
            }
        }
        val role = _uiState.value.liveProfile?.role ?: "TEACHER"
        viewModelScope.launch {
            repo.updateContentResourceUrl(contentId, cleanUrl, role).fold(
                onSuccess = { showMessage("वीडियो / लाइव लिंक सफलतापूर्वक अपडेट हो गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateContentStatus(contentId: String, newStatus: String) {
        val role = _uiState.value.liveProfile?.role ?: "TEACHER"
        viewModelScope.launch {
            repo.updateContentStatus(contentId, newStatus, role).fold(
                onSuccess = { showMessage("सामग्री की स्थिति अब '$newStatus' है।") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- COMMUNICATION, ASSIGNMENTS, TESTS ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repo.markNotificationRead(id).onFailure { e -> showMessage(e.unwrapFirestoreMessage(), true) }
        }
    }

    fun markAllNotificationsRead() {
        val unread = _uiState.value.notifications.filter { !it.isRead }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            unread.forEach { repo.markNotificationRead(it.id) }
            showMessage("सभी नोटिफिकेशन पढ़े गए के रूप में सहेजे गए।")
        }
    }

    fun toggleBookmarkMaterial(id: String) {
        _uiState.update { s ->
            val next = if (id in s.bookmarkedMaterialIds) s.bookmarkedMaterialIds - id else s.bookmarkedMaterialIds + id
            s.copy(
                bookmarkedMaterialIds = next,
                studyMaterials = s.studyMaterials.map { m -> m.copy(isBookmarked = m.id in next) }
            )
        }
    }

    fun publishNotice(title: String, desc: String, priority: NoticePriority, batchId: String?) {
        val owner = _uiState.value.liveProfile ?: return
        if (title.isBlank() || desc.isBlank()) {
            showMessage("कृपया शीर्षक और विवरण दोनों लिखें।", true); return
        }
        val batch = if (batchId != null) _uiState.value.liveBatches.firstOrNull { it.id == batchId } else null
        val allUids = _uiState.value.liveUsers.map { it.uid }
        viewModelScope.launch {
            repo.publishNotice(owner, title, desc, priority.name, "", batch, allUids).fold(
                onSuccess = { showMessage("सूचना सफलतापूर्वक प्रकाशित हुई!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun submitDoubt(subject: String, chapter: String, question: String, batchId: String) {
        val student = _uiState.value.liveProfile ?: return
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null) {
            showMessage("डाउट पूछने के लिए पहले किसी बैच में नामांकित होना आवश्यक है।", true); return
        }
        if (question.isBlank()) {
            showMessage("कृपया अपना प्रश्न लिखें।", true); return
        }
        viewModelScope.launch {
            repo.askDoubt(student, batch, subject, chapter, question).fold(
                onSuccess = { showMessage("आपका डाउट '${batch.name}' में भेज दिया गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun replyToDoubt(doubtId: String, replyText: String) {
        val replier = _uiState.value.liveProfile ?: return
        val doubt = _uiState.value.liveDoubts.firstOrNull { it.id == doubtId } ?: return
        if (replyText.isBlank()) return
        viewModelScope.launch {
            repo.replyDoubt(doubt, replier, replyText).fold(
                onSuccess = { showMessage("डाउट का उत्तर सुरक्षित सहेजा गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun createAssignment(batchId: String, subject: String, chapter: String, title: String, desc: String, totalMarks: Int, deadline: String) {
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null || title.isBlank()) {
            showMessage("कृपया बैच चुनें और शीर्षक लिखें।", true); return
        }
        viewModelScope.launch {
            repo.createAssignment(batch, subject, chapter, title, desc, totalMarks, deadline.ifBlank { "आगामी सोमवार" }).fold(
                onSuccess = { showMessage("असाइनमेंट '$title' जोड़ दिया गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun submitAssignment(assignmentId: String, note: String) {
        val student = _uiState.value.liveProfile ?: return
        val asg = _uiState.value.liveAssignments.firstOrNull { it.id == assignmentId } ?: return
        viewModelScope.launch {
            repo.submitAssignment(asg, student, note).fold(
                onSuccess = {
                    _uiState.update { s ->
                        val next = s.submittedAssignmentIds + assignmentId
                        s.copy(
                            submittedAssignmentIds = next,
                            assignments = s.assignments.map { a -> if (a.id == assignmentId) a.copy(status = AssignmentStatus.SUBMITTED) else a }
                        )
                    }
                    showMessage("असाइनमेंट Firestore में सफलतापूर्वक जमा हो गया!")
                },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun startTest(testId: String) {
        _uiState.update { it.copy(activeTestId = testId) }
    }

    fun completeTest(testId: String, score: Int) {
        val test = _uiState.value.tests.firstOrNull { it.id == testId }
        val title = test?.title ?: testId
        val total = test?.questions?.size ?: 5
        viewModelScope.launch {
            repo.saveTestAttempt(testId, title, score, total).fold(
                onSuccess = {
                    _uiState.update { it.copy(activeTestId = null) }
                    showMessage("शाबाश! स्कोर ($score/$total) आपके खाते में सहेजा गया!")
                },
                onFailure = { e ->
                    _uiState.update { it.copy(activeTestId = null) }
                    showMessage(e.unwrapFirestoreMessage(), true)
                }
            )
        }
    }

    fun toggleTeacherLive() {
        _uiState.update {
            val next = !it.teacherLiveActive
            it.copy(
                teacherLiveActive = next,
                toastMessage = if (next) "Live Studio Preview शुरू (वास्तविक HLS/WebRTC वीडियो स्ट्रीम Pending External Integration)।"
                else "Live Studio Preview सुरक्षित रूप से बंद किया गया।"
            )
        }
    }

    fun toggleTeacherMic() { _uiState.update { it.copy(teacherMicOn = !it.teacherMicOn) } }
    fun toggleTeacherCam() { _uiState.update { it.copy(teacherCamOn = !it.teacherCamOn) } }
    fun selectLiveClass(id: String?) { _uiState.update { it.copy(selectedLiveClassId = id) } }

    // --- PART 3: LIVE CHAT, MODERATION & ATTENDANCE ---
    fun sendLiveChatMessage(classId: String, batchId: String, message: String) {
        val sender = _uiState.value.liveProfile ?: return
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null) {
            showMessage("चैट भेजने के लिए कृपया किसी लाइव क्लास या बैच को चुनें।", true); return
        }
        val mod = _uiState.value.liveBatchModeration[batchId]
        if (mod != null && (sender.uid in mod.mutedUids || sender.uid in mod.blockedUids) && sender.role == "STUDENT") {
            showMessage("शिक्षक द्वारा आपकी चैट को अस्थायी रूप से म्यूट या ब्लॉक किया गया है।", true); return
        }
        viewModelScope.launch {
            classroomRepo.sendLiveChatMessage(classId, batch, sender, message).fold(
                onSuccess = { /* live listener updates UI */ },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun moderateChatMessage(messageId: String, pinned: Boolean? = null, deleted: Boolean? = null) {
        viewModelScope.launch {
            classroomRepo.moderateChatMessage(messageId, pinned, deleted).fold(
                onSuccess = {
                    val label = when {
                        deleted == true -> "संदेश हटाया गया।"
                        pinned == true -> "संदेश सबसे ऊपर पिन किया गया।"
                        pinned == false -> "संदेश अनपिन किया गया।"
                        else -> "मॉडरेशन अपडेट हुआ।"
                    }
                    showMessage(label)
                },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateUserChatModeration(batchId: String, targetUid: String, mute: Boolean? = null, block: Boolean? = null) {
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId } ?: return
        viewModelScope.launch {
            classroomRepo.updateBatchModeration(batch, targetUid, mute, block).fold(
                onSuccess = { showMessage("छात्र की चैट अनुमति अपडेट हो गई!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun markStudentAttendance(
        classId: String,
        classTitle: String,
        batchId: String,
        studentUid: String,
        studentName: String,
        status: String,
        dateLabel: String
    ) {
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId } ?: return
        viewModelScope.launch {
            classroomRepo.markAttendance(classId, classTitle, batch, studentUid, studentName, status, dateLabel).fold(
                onSuccess = { showMessage("$studentName की उपस्थिति '$status' दर्ज की गई।") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- PART 3: GEMINI AI STUDY ANALYZER & TEACHER REVIEW ---
    fun runAiLectureAnalysis(
        batchId: String,
        subject: String,
        chapter: String,
        topic: String,
        title: String,
        sourceTranscript: String
    ) {
        val teacher = _uiState.value.liveProfile ?: return
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null) {
            showMessage("कृपया पहले एक सक्रिय बैच चुनें।", true); return
        }
        if (title.isBlank()) {
            showMessage("कृपया अध्ययन पैक का शीर्षक लिखें।", true); return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(aiAnalyzing = true, aiStatusMessage = "Gemini AI से व्याख्यान विश्लेषण शुरू...") }
            val aiRes = aiAnalyzer.analyzeLectureSource(
                subject = subject,
                chapter = chapter.ifBlank { "अध्याय" },
                topic = topic.ifBlank { title },
                sourceTranscript = sourceTranscript,
                onProgress = { msg -> _uiState.update { it.copy(aiStatusMessage = msg) } }
            )
            aiRes.fold(
                onSuccess = { pack ->
                    _uiState.update { it.copy(aiStatusMessage = "अध्ययन पैक ड्राफ़्ट के रूप में सहेजा जा रहा है...") }
                    classroomRepo.saveAiAnalysisDraft(
                        batch = batch,
                        teacher = teacher,
                        subject = subject,
                        chapter = chapter.ifBlank { "अध्याय" },
                        topic = topic.ifBlank { title },
                        title = title,
                        sourceTranscript = sourceTranscript,
                        pack = pack
                    ).fold(
                        onSuccess = {
                            _uiState.update { it.copy(aiAnalyzing = false, aiStatusMessage = null) }
                            showMessage("शानदार! Gemini AI पैक तैयार है — कृपया समीक्षा कर प्रकाशित करें (NEEDS_REVIEW)।")
                        },
                        onFailure = { e ->
                            _uiState.update { it.copy(aiAnalyzing = false, aiStatusMessage = null) }
                            showMessage(e.unwrapFirestoreMessage(), true)
                        }
                    )
                },
                onFailure = { e ->
                    _uiState.update { it.copy(aiAnalyzing = false, aiStatusMessage = null) }
                    showMessage(e.message ?: "AI विश्लेषण विफल रहा।", true)
                }
            )
        }
    }

    fun updateAiAnalysisReview(
        analysisId: String,
        shortSummary: String,
        chapterNotes: String,
        definitions: List<String>,
        formulas: List<String>,
        mcqs: List<AiMcqDraft>,
        newStatus: String,
        bumpPdfVersion: Boolean = false
    ) {
        viewModelScope.launch {
            classroomRepo.updateAiAnalysisReview(
                analysisId = analysisId,
                shortSummary = shortSummary,
                chapterNotes = chapterNotes,
                definitions = definitions,
                formulas = formulas,
                mcqs = mcqs,
                newStatus = newStatus,
                bumpPdfVersion = bumpPdfVersion
            ).fold(
                onSuccess = {
                    val msg = when (newStatus) {
                        "PUBLISHED" -> "बधाई! AI अध्ययन पैक छात्रों के लिए प्रकाशित हो गया!"
                        "APPROVED" -> "अध्ययन पैक स्वीकृत किया गया। अब इसे प्रकाशित करें।"
                        else -> "समीक्षा बदलाव सुरक्षित रूप से सहेजे गए।"
                    }
                    showMessage(msg)
                },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- PART 3: CUSTOM TEST BUILDER ---
    fun createCustomTest(
        batchId: String,
        subject: String,
        chapter: String,
        title: String,
        instructions: String,
        durationMin: Int,
        totalMarks: Int,
        negativeMarking: Boolean,
        questionsJson: String,
        status: String
    ) {
        val teacher = _uiState.value.liveProfile ?: return
        val batch = _uiState.value.liveBatches.firstOrNull { it.id == batchId }
        if (batch == null || title.isBlank()) {
            showMessage("कृपया बैच चुनें और टेस्ट का शीर्षक लिखें।", true); return
        }
        viewModelScope.launch {
            classroomRepo.createCustomTest(
                batch = batch,
                teacher = teacher,
                subject = subject,
                chapter = chapter,
                title = title,
                instructions = instructions,
                durationMin = durationMin,
                totalMarks = totalMarks,
                negativeMarking = negativeMarking,
                questionsJson = questionsJson,
                status = status
            ).fold(
                onSuccess = { showMessage("टेस्ट '$title' ($status) सफलतापूर्वक सेव हो गया!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- PART 3: VIDEO WATCH HISTORY ---
    fun saveWatchProgress(contentId: String, title: String, positionSec: Long, watchedPercent: Long) {
        viewModelScope.launch {
            classroomRepo.saveWatchProgress(contentId, title, positionSec, watchedPercent).fold(
                onSuccess = { showMessage("आपकी प्रगति ($watchedPercent%) सहेजी गई!") },
                onFailure = { e -> showMessage(e.unwrapFirestoreMessage(), true) }
            )
        }
    }
}
