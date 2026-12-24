package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CreatorUiState(
    val isLoading: Boolean = true,
    val publicChannels: List<FsChannel> = emptyList(),
    val publicVideos: List<FsCreatorVideo> = emptyList(),
    val publicPlaylists: List<FsCreatorPlaylist> = emptyList(),
    val publicCourses: List<FsCreatorCourse> = emptyList(),
    val publicPosts: List<FsCommunityPost> = emptyList(),
    // Signed-in creator/student scoped collections
    val myChannels: List<FsChannel> = emptyList(),
    val myVideos: List<FsCreatorVideo> = emptyList(),
    val myPlaylists: List<FsCreatorPlaylist> = emptyList(),
    val myCourses: List<FsCreatorCourse> = emptyList(),
    val mySubscriptions: List<FsChannelSubscriber> = emptyList(),
    val myChannelSubscribers: List<FsChannelSubscriber> = emptyList(),
    val myLikes: List<FsVideoLike> = emptyList(),
    val myChannelLikes: List<FsVideoLike> = emptyList(),
    val myChannelComments: List<FsVideoComment> = emptyList(),
    val mySavedItems: List<FsSavedItem> = emptyList(),
    val myEnrollments: List<FsCreatorEnrollment> = emptyList(),
    val myPollVotes: List<FsPollVote> = emptyList(),
    val myViewEvents: List<FsVideoViewEvent> = emptyList(),
    val adminReports: List<FsContentReport> = emptyList(),
    // Active video watch comments & AI assistant state
    val activeVideoComments: List<FsVideoComment> = emptyList(),
    val aiVideoResponse: String? = null,
    val aiVideoLoading: Boolean = false,
    val activeAiVideoId: String? = null,
    // Action feedback
    val isSubmitting: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val loadError: String? = null,
    val requireAuthPrompt: String? = null
) {
    val myPrimaryChannel: FsChannel? get() = myChannels.firstOrNull()
    val subscribedChannelIds: Set<String> get() = mySubscriptions.map { it.channelId }.toSet()
    val likedVideoIds: Set<String> get() = myLikes.map { it.videoId }.toSet()
    val savedIds: Set<String> get() = mySavedItems.map { "${it.itemType}:${it.itemId}" }.toSet()

    fun subscriberCountFor(channelId: String): Int =
        myChannelSubscribers.count { it.channelId == channelId }
            .takeIf { it > 0 }
            ?: mySubscriptions.count { it.channelId == channelId }

    fun videoCountFor(channelId: String): Int =
        publicVideos.count { it.channelId == channelId && it.kind != "SHORT" }

    fun totalViewsForMyChannel(): Int = myViewEvents.size
    fun totalWatchMinutesForMyChannel(): Int = (myViewEvents.sumOf { it.watchSec } / 60L).toInt()
}

class CreatorViewModel(
    private val repo: CreatorRepository,
    private val aiHelper: CreatorAiHelper = CreatorAiHelper()
) : ViewModel() {

    private val _state = MutableStateFlow(CreatorUiState())
    val state: StateFlow<CreatorUiState> = _state.asStateFlow()

    private var userJobs: Job? = null
    private var activeCommentJob: Job? = null
    private var currentUid: String? = null
    private var currentRole: String = "STUDENT"
    private var currentName: String = "Student"

    init {
        startPublicObservers()
    }

    private fun startPublicObservers() {
        viewModelScope.launch {
            repo.observePublicChannels()
                .catch { e -> handleQuietError(e) }
                .collect { list -> _state.update { it.copy(isLoading = false, publicChannels = list) } }
        }
        viewModelScope.launch {
            repo.observePublicVideos()
                .catch { e -> handleQuietError(e) }
                .collect { list -> _state.update { it.copy(isLoading = false, publicVideos = list) } }
        }
        viewModelScope.launch {
            repo.observePublicPlaylists()
                .catch { e -> handleQuietError(e) }
                .collect { list -> _state.update { it.copy(publicPlaylists = list) } }
        }
        viewModelScope.launch {
            repo.observePublicCourses()
                .catch { e -> handleQuietError(e) }
                .collect { list -> _state.update { it.copy(publicCourses = list) } }
        }
        viewModelScope.launch {
            repo.observePublicCommunityPosts()
                .catch { e -> handleQuietError(e) }
                .collect { list -> _state.update { it.copy(publicPosts = list) } }
        }
    }

    fun bindUserSession(uid: String?, role: String = "STUDENT", displayName: String = "Student") {
        currentRole = role
        currentName = displayName.ifBlank { "Student" }
        if (uid == currentUid) return
        currentUid = uid
        userJobs?.cancel()
        if (uid.isNullOrBlank()) {
            _state.update {
                it.copy(
                    myChannels = emptyList(),
                    myVideos = emptyList(),
                    myPlaylists = emptyList(),
                    myCourses = emptyList(),
                    mySubscriptions = emptyList(),
                    myChannelSubscribers = emptyList(),
                    myLikes = emptyList(),
                    myChannelLikes = emptyList(),
                    myChannelComments = emptyList(),
                    mySavedItems = emptyList(),
                    myEnrollments = emptyList(),
                    myPollVotes = emptyList(),
                    myViewEvents = emptyList(),
                    adminReports = emptyList()
                )
            }
            return
        }
        userJobs = viewModelScope.launch {
            launch { repo.observeMyChannels(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myChannels = l) } } }
            launch { repo.observeMyVideos(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myVideos = l) } } }
            launch { repo.observeMyPlaylists(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myPlaylists = l) } } }
            launch { repo.observeMyCourses(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myCourses = l) } } }
            launch { repo.observeMySubscriptions(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(mySubscriptions = l) } } }
            launch { repo.observeMyChannelSubscribers(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myChannelSubscribers = l) } } }
            launch { repo.observeMyLikes(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myLikes = l) } } }
            launch { repo.observeLikesForMyChannel(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myChannelLikes = l) } } }
            launch { repo.observeCommentsForMyChannel(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myChannelComments = l) } } }
            launch { repo.observeMySavedItems(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(mySavedItems = l) } } }
            launch { repo.observeMyEnrollments(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myEnrollments = l) } } }
            launch { repo.observeMyPollVotes(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myPollVotes = l) } } }
            launch { repo.observeMyViewEvents(uid).catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(myViewEvents = l) } } }
            if (role == "ADMIN") {
                launch { repo.observeAllReportsForAdmin().catch { handleQuietError(it) }.collect { l -> _state.update { it.copy(adminReports = l) } } }
            }
        }
    }

    fun observeCommentsForVideo(videoId: String) {
        activeCommentJob?.cancel()
        activeCommentJob = viewModelScope.launch {
            repo.observeVisibleComments(videoId)
                .catch { handleQuietError(it) }
                .collect { list -> _state.update { it.copy(activeVideoComments = list) } }
        }
    }

    private fun handleQuietError(e: Throwable) {
        if (e is CancellationException) throw e
        android.util.Log.e("CreatorViewModel", "Firestore observer failed", e)
        val msg = e.unwrapFirestoreMessage("क्रिएटर डेटा लोड करने में समस्या आई। कृपया इंटरनेट जाँचें।")
        _state.update { it.copy(isLoading = false, loadError = msg) }
    }

    private fun notify(msg: String, isError: Boolean = false) {
        _state.update { it.copy(message = msg, messageIsError = isError) }
    }

    fun clearMessage() = _state.update { it.copy(message = null, messageIsError = false) }
    fun clearLoadError() = _state.update { it.copy(loadError = null) }
    fun clearAuthPrompt() = _state.update { it.copy(requireAuthPrompt = null) }

    private fun ensureSignedIn(actionLabel: String): Boolean {
        if (currentUid.isNullOrBlank()) {
            _state.update { it.copy(requireAuthPrompt = "$actionLabel के लिए कृपया अपने Google खाते से साइन इन करें।") }
            return false
        }
        return true
    }

    // --- CHANNEL ---
    fun createChannel(
        handle: String,
        channelName: String,
        description: String,
        language: String,
        category: String,
        specialization: String,
        educationLevel: String,
        socialLink: String,
        avatarTheme: String,
        bannerTheme: String,
        onCreated: (FsChannel) -> Unit = {}
    ) {
        if (!ensureSignedIn("अपना टीचिंग चैनल बनाने")) return
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.createChannel(handle, channelName, description, language, category, specialization, educationLevel, socialLink, avatarTheme, bannerTheme)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { ch ->
                    notify("बधाई हो! आपका चैनल Student Hubs / @${ch.handle} लाइव हो गया!")
                    onCreated(ch)
                },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateChannel(
        channelId: String,
        channelName: String,
        description: String,
        language: String,
        category: String,
        specialization: String,
        educationLevel: String,
        socialLink: String,
        avatarTheme: String,
        bannerTheme: String,
        commentsEnabled: Boolean,
        isPublic: Boolean
    ) {
        if (!ensureSignedIn("चैनल अपडेट करने")) return
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.updateChannel(channelId, channelName, description, language, category, specialization, educationLevel, socialLink, avatarTheme, bannerTheme, commentsEnabled, isPublic)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { notify("चैनल ब्रांडिंग और जानकारी सफलतापूर्वक अपडेट हो गई!") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun toggleSubscribe(channel: FsChannel) {
        if (!ensureSignedIn("चैनल Subscribe करने")) return
        val currently = channel.id in _state.value.subscribedChannelIds
        viewModelScope.launch {
            repo.toggleSubscribe(channel, currently).fold(
                onSuccess = { sub ->
                    notify(if (sub) "@${channel.handle} को Subscribe किया गया! (निःशुल्क)" else "@${channel.handle} को Unsubscribe किया गया।")
                },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- VIDEOS / SHORTS / LIVE ---
    fun publishVideo(
        kind: String,
        title: String,
        description: String,
        videoUrl: String,
        subject: String,
        educationLevel: String,
        chapter: String,
        topic: String,
        language: String,
        tagsCsv: String,
        playlistId: String,
        courseId: String,
        visibility: String,
        status: String,
        scheduleLabel: String,
        durationLabel: String,
        commentsEnabled: Boolean,
        transcript: String,
        notesText: String,
        chapters: List<VideoChapterTimestamp>,
        quizItems: List<VideoQuizItem>,
        onSuccess: (String) -> Unit = {}
    ) {
        if (!ensureSignedIn("वीडियो पब्लिश करने")) return
        val ch = _state.value.myPrimaryChannel
        if (ch == null) {
            notify("वीडियो अपलोड करने से पहले कृपया अपना टीचिंग चैनल बनाएँ।", true)
            return
        }
        val tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.publishCreatorVideo(
                channel = ch, kind = kind, title = title, description = description,
                videoUrl = videoUrl, subject = subject, educationLevel = educationLevel,
                chapter = chapter, topic = topic, language = language, tags = tags,
                playlistId = playlistId, courseId = courseId, visibility = visibility,
                status = status, scheduleLabel = scheduleLabel, durationLabel = durationLabel,
                commentsEnabled = commentsEnabled, transcript = transcript, notesText = notesText,
                chaptersJson = CreatorRepository.encodeChapters(chapters),
                quizJson = CreatorRepository.encodeQuiz(quizItems)
            )
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { id ->
                    notify("शानदार! '$title' ($status) आपके चैनल पर सहेजा गया!")
                    onSuccess(id)
                },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateVideoStatus(videoId: String, newStatus: String, newVisibility: String? = null) {
        if (!ensureSignedIn("वीडियो स्थिति बदलने")) return
        viewModelScope.launch {
            repo.updateVideoStatus(videoId, newStatus, newVisibility).fold(
                onSuccess = { notify("वीडियो स्थिति अब '$newStatus' है।") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun updateVideoDetails(
        videoId: String,
        title: String,
        videoUrl: String,
        visibility: String,
        status: String,
        onDone: () -> Unit = {}
    ) {
        if (!ensureSignedIn("वीडियो अपडेट करने")) return
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.updateCreatorVideoDetails(videoId, title, videoUrl, visibility, status)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = {
                    notify("वीडियो लिंक और जानकारी अपडेट हो गई! ✓")
                    onDone()
                },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun deleteVideo(videoId: String) {
        if (!ensureSignedIn("वीडियो हटाने")) return
        viewModelScope.launch {
            repo.deleteCreatorVideo(videoId).fold(
                onSuccess = { notify("वीडियो हटा दिया गया।") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- ENGAGEMENT ---
    fun toggleLike(video: FsCreatorVideo) {
        if (!ensureSignedIn("वीडियो लाइक करने")) return
        val currently = video.id in _state.value.likedVideoIds
        viewModelScope.launch {
            repo.toggleLike(video, currently).onFailure { e -> notify(e.unwrapFirestoreMessage(), true) }
        }
    }

    fun postComment(video: FsCreatorVideo, text: String, parentCommentId: String = "") {
        if (!ensureSignedIn("कमेंट करने")) return
        viewModelScope.launch {
            repo.postComment(video, currentName, currentRole, text, parentCommentId).fold(
                onSuccess = { notify("आपका कमेंट जुड़ गया!") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun moderateComment(commentId: String, pinned: Boolean? = null, hidden: Boolean? = null) {
        if (!ensureSignedIn("कमेंट मॉडरेट करने")) return
        viewModelScope.launch {
            repo.moderateComment(commentId, pinned, hidden).fold(
                onSuccess = { notify(if (hidden == true) "कमेंट छुपाया गया।" else if (pinned == true) "कमेंट पिन किया गया!" else "कमेंट अपडेट हुआ।") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun toggleSaveItem(itemType: String, itemId: String, title: String, channelHandle: String) {
        if (!ensureSignedIn("लाइब्रेरी में सहेजने")) return
        val currently = "${itemType}:${itemId}" in _state.value.savedIds
        viewModelScope.launch {
            repo.toggleSaveItem(itemType, itemId, title, channelHandle, currently).fold(
                onSuccess = { saved -> notify(if (saved) "आपकी लाइब्रेरी में सहेजा गया!" else "लाइब्रेरी से हटाया गया।") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun recordView(video: FsCreatorVideo, watchSec: Long = 15L) {
        if (currentUid.isNullOrBlank()) return
        viewModelScope.launch { repo.recordViewEvent(video, watchSec) }
    }

    // --- PLAYLISTS & COURSES ---
    fun createPlaylist(title: String, description: String, visibility: String, videoIds: List<String>, onDone: () -> Unit = {}) {
        if (!ensureSignedIn("प्लेलिस्ट बनाने")) return
        val ch = _state.value.myPrimaryChannel ?: run { notify("पहले अपना चैनल बनाएँ।", true); return }
        if (title.isBlank()) { notify("प्लेलिस्ट का नाम लिखें।", true); return }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.createPlaylist(ch, title, description, visibility, videoIds)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { notify("प्लेलिस्ट '$title' बन गई!"); onDone() },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun createCourse(
        title: String,
        description: String,
        subject: String,
        educationLevel: String,
        language: String,
        durationLabel: String,
        modules: List<CreatorCourseModule>,
        status: String,
        onDone: () -> Unit = {}
    ) {
        if (!ensureSignedIn("कोर्स बनाने")) return
        val ch = _state.value.myPrimaryChannel ?: run { notify("पहले अपना चैनल बनाएँ।", true); return }
        if (title.isBlank()) { notify("कोर्स का शीर्षक लिखें।", true); return }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.createCreatorCourse(ch, title, description, subject, educationLevel, language, durationLabel, modules, status)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { notify("निःशुल्क कोर्स '$title' प्रकाशित हुआ!"); onDone() },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun toggleLessonComplete(course: FsCreatorCourse, lessonId: String, totalLessons: Int) {
        if (!ensureSignedIn("कोर्स प्रगति सेव करने")) return
        val existing = _state.value.myEnrollments.firstOrNull { it.courseId == course.id }?.completedLessonIds ?: emptyList()
        viewModelScope.launch {
            repo.toggleCourseLessonComplete(course, lessonId, existing, totalLessons).fold(
                onSuccess = { notify("आपकी सीखने की प्रगति सेव हुई!") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- COMMUNITY & POLLS ---
    fun createCommunityPost(postType: String, title: String, body: String, pollOptions: List<String>, onDone: () -> Unit = {}) {
        if (!ensureSignedIn("पोस्ट करने")) return
        val ch = _state.value.myPrimaryChannel ?: run { notify("पहले अपना चैनल बनाएँ।", true); return }
        if (body.isBlank()) { notify("कृपया पोस्ट का संदेश लिखें।", true); return }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val res = repo.createCommunityPost(ch, postType, title, body, pollOptions)
            _state.update { it.copy(isSubmitting = false) }
            res.fold(
                onSuccess = { notify("कम्युनिटी पोस्ट आपके सब्सक्राइबर्स को दिखाई दे रही है!"); onDone() },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    fun votePoll(post: FsCommunityPost, optionIndex: Int) {
        if (!ensureSignedIn("पोल में वोट करने")) return
        viewModelScope.launch {
            repo.votePoll(post, optionIndex).fold(
                onSuccess = { notify("आपका वोट दर्ज हो गया!") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- REPORTS ---
    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        if (!ensureSignedIn("रिपोर्ट भेजने")) return
        viewModelScope.launch {
            repo.submitReport(targetType, targetId, reason, details).fold(
                onSuccess = { notify("सुरक्षा रिपोर्ट एडमिन समीक्षा के लिए भेज दी गई है।") },
                onFailure = { e -> notify(e.unwrapFirestoreMessage(), true) }
            )
        }
    }

    // --- AI TEACHER FOR VIDEO (Available to Guests & Signed-In Users via Firebase AI Logic) ---
    fun askAiAboutVideo(video: FsCreatorVideo, question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(aiVideoLoading = true, activeAiVideoId = video.id, aiVideoResponse = null) }
            aiHelper.askAboutVideo(video, question).fold(
                onSuccess = { text -> _state.update { it.copy(aiVideoLoading = false, aiVideoResponse = text) } },
                onFailure = { e -> _state.update { it.copy(aiVideoLoading = false, message = e.message, messageIsError = true) } }
            )
        }
    }

    fun runAiQuickPack(video: FsCreatorVideo, mode: String) {
        viewModelScope.launch {
            _state.update { it.copy(aiVideoLoading = true, activeAiVideoId = video.id, aiVideoResponse = null) }
            aiHelper.generateQuickPack(video, mode).fold(
                onSuccess = { text -> _state.update { it.copy(aiVideoLoading = false, aiVideoResponse = text) } },
                onFailure = { e -> _state.update { it.copy(aiVideoLoading = false, message = e.message, messageIsError = true) } }
            )
        }
    }
}
