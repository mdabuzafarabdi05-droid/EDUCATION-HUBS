package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ClassroomRepository
import com.example.data.CreatorRepository
import com.example.data.StudentHubsRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOutFromFirebase
import com.example.ui.components.AppAdaptiveShell
import com.example.ui.components.BrandLogo
import com.example.ui.components.ToastBanner
import com.example.ui.model.NavDestination
import com.example.ui.model.UserRole
import com.example.ui.screens.*
import com.example.ui.state.AppUiState
import com.example.ui.state.CreatorUiState
import com.example.ui.state.CreatorViewModel
import com.example.ui.state.LiveAppViewModel
import com.example.ui.theme.LifeEducationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val authUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val dbId = remember(context) { context.getString(R.string.firestore_database_id) }

            // Shared Creator Platform ViewModel works for both Guest Public Browse and signed-in sessions
            val creatorVm: CreatorViewModel = viewModel(
                key = "creator_$dbId",
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(dbId)
                        CreatorViewModel(repo = CreatorRepository(db))
                    }
                }
            )
            val creatorState by creatorVm.state.collectAsStateWithLifecycle()

            var authChecking by remember { mutableStateOf(authUser == null) }
            var guestBrowsing by remember { mutableStateOf(false) }
            var authMessage by remember { mutableStateOf<String?>(null) }
            var authIsError by remember { mutableStateOf(false) }
            var localDarkTheme by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { authChecking = false },
                        onUnauthenticated = { authChecking = false },
                        scope = scope
                    )
                } else {
                    authChecking = false
                }
            }

            // Ensure signed-out state clears user-scoped creator listeners
            LaunchedEffect(authUser?.uid) {
                if (authUser == null) {
                    creatorVm.bindUserSession(uid = null)
                } else {
                    guestBrowsing = false
                }
            }

            if (authUser == null) {
                LifeEducationTheme(darkTheme = localDarkTheme) {
                    if (authChecking) {
                        AuthLoadingScreen("आपका सत्र जाँचा जा रहा है...")
                    } else if (guestBrowsing) {
                        GuestPublicBrowseRoot(
                            creatorVm = creatorVm,
                            creatorState = creatorState,
                            isDarkTheme = localDarkTheme,
                            onToggleTheme = { localDarkTheme = !localDarkTheme },
                            onRequestSignIn = {
                                creatorVm.clearAuthPrompt()
                                guestBrowsing = false
                            }
                        )
                    } else {
                        LiveAuthScreen(
                            isDarkTheme = localDarkTheme,
                            authMessage = authMessage,
                            authIsError = authIsError,
                            onToggleTheme = { localDarkTheme = !localDarkTheme },
                            onAuthSuccess = {
                                authMessage = null
                                authIsError = false
                            },
                            onAuthError = { msg ->
                                authMessage = msg
                                authIsError = true
                            },
                            onDismissMessage = { authMessage = null },
                            onBrowsePublic = { guestBrowsing = true }
                        )
                    }
                }
            } else {
                val signedInUser = authUser!!
                key(signedInUser.uid) {
                    AuthenticatedAppRoot(
                        authUser = signedInUser,
                        creatorVm = creatorVm,
                        creatorState = creatorState,
                        onLogout = {
                            creatorVm.bindUserSession(uid = null)
                            signOutFromFirebase(credentialManager, scope) {
                                authMessage = "आप सफलतापूर्वक लॉग आउट हो गए हैं।"
                                authIsError = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestPublicBrowseRoot(
    creatorVm: CreatorViewModel,
    creatorState: CreatorUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val backStack = remember { mutableStateListOf<NavDestination>(NavDestination.Explore) }
    val currentDest = backStack.lastOrNull() ?: NavDestination.Explore
    var guestToast by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    fun pushGuestDest(dest: NavDestination) {
        when (dest) {
            is NavDestination.Explore,
            is NavDestination.Shorts,
            is NavDestination.AiGuru,
            is NavDestination.ChannelPage,
            is NavDestination.VideoWatch,
            is NavDestination.PlaylistDetail,
            is NavDestination.CreatorCourseDetail,
            is NavDestination.Subscriptions,
            is NavDestination.Library -> {
                if (backStack.lastOrNull() != dest) {
                    backStack.add(dest)
                }
            }
            else -> onRequestSignIn()
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        backStack.removeAt(backStack.lastIndex)
    }

    if (creatorState.requireAuthPrompt != null) {
        AlertDialog(
            onDismissRequest = creatorVm::clearAuthPrompt,
            icon = { Icon(Icons.Filled.Login, contentDescription = null) },
            title = { Text("साइन इन आवश्यक है") },
            text = { Text(creatorState.requireAuthPrompt) },
            confirmButton = {
                Button(onClick = onRequestSignIn, modifier = Modifier.testTag("guest_prompt_signin_btn")) {
                    Text("लॉग इन करें")
                }
            },
            dismissButton = {
                TextButton(onClick = creatorVm::clearAuthPrompt) {
                    Text("अभी देखें")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    if (backStack.size <= 1) {
                        BrandLogo(size = 34.dp)
                    } else {
                        Text(currentDest.titleHi, fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    if (backStack.size > 1) {
                        IconButton(onClick = { backStack.removeAt(backStack.lastIndex) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "पीछे जाएँ")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { pushGuestDest(NavDestination.AiGuru) }) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Ask AI Guru", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "थीम बदलें"
                        )
                    }
                    FilledTonalButton(
                        onClick = onRequestSignIn,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .heightIn(min = 48.dp)
                            .testTag("guest_topbar_signin_btn")
                    ) {
                        Text("लॉग इन करें")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentDest == NavDestination.Explore,
                    onClick = {
                        backStack.clear()
                        backStack.add(NavDestination.Explore)
                    },
                    icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                    label = { Text("Explore") }
                )
                NavigationBarItem(
                    selected = currentDest == NavDestination.Shorts,
                    onClick = { pushGuestDest(NavDestination.Shorts) },
                    icon = { Icon(Icons.Filled.Bolt, contentDescription = null) },
                    label = { Text("Shorts") }
                )
                NavigationBarItem(
                    selected = currentDest == NavDestination.Subscriptions,
                    onClick = { pushGuestDest(NavDestination.Subscriptions) },
                    icon = { Icon(Icons.Filled.Subscriptions, contentDescription = null) },
                    label = { Text("Subs") }
                )
                NavigationBarItem(
                    selected = currentDest == NavDestination.Library,
                    onClick = { pushGuestDest(NavDestination.Library) },
                    icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null) },
                    label = { Text("Library") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val dest = currentDest) {
                NavDestination.Explore -> ExploreDiscoveryScreen(
                    creatorState = creatorState,
                    currentUid = null,
                    onNavigate = { pushGuestDest(it) },
                    onToggleSubscribe = creatorVm::toggleSubscribe,
                    onOpenCreateChannel = onRequestSignIn,
                    onClearLoadError = creatorVm::clearLoadError
                )
                NavDestination.AiGuru -> AiGuruChatScreen(
                    onShowMessage = { msg, isErr -> guestToast = msg to isErr }
                )
                NavDestination.Shorts -> ShortsFeedScreen(
                    creatorState = creatorState,
                    onNavigate = { pushGuestDest(it) },
                    onToggleLike = creatorVm::toggleLike,
                    onToggleSave = { v ->
                        creatorVm.toggleSaveItem("SHORT", v.id, v.title, v.channelHandle)
                    },
                    onToggleSubscribe = creatorVm::toggleSubscribe
                )
                NavDestination.Subscriptions -> SubscriptionsFeedScreen(
                    creatorState = creatorState,
                    isSignedIn = false,
                    onSignInClick = onRequestSignIn,
                    onNavigate = { pushGuestDest(it) },
                    onVotePoll = creatorVm::votePoll
                )
                NavDestination.Library -> CreatorLibraryScreen(
                    creatorState = creatorState,
                    isSignedIn = false,
                    onSignInClick = onRequestSignIn,
                    onNavigate = { pushGuestDest(it) }
                )
                is NavDestination.ChannelPage -> PublicChannelPageScreen(
                    channelId = dest.channelId,
                    creatorState = creatorState,
                    currentUid = null,
                    onNavigate = { pushGuestDest(it) },
                    onToggleSubscribe = creatorVm::toggleSubscribe,
                    onVotePoll = creatorVm::votePoll,
                    onReport = creatorVm::submitReport
                )
                is NavDestination.VideoWatch -> VideoWatchScreen(
                    videoId = dest.videoId,
                    creatorState = creatorState,
                    currentUid = null,
                    onObserveComments = creatorVm::observeCommentsForVideo,
                    onRecordView = { _, _ -> },
                    onToggleLike = creatorVm::toggleLike,
                    onToggleSave = { v ->
                        val t = if (v.kind == "SHORT") "SHORT" else "VIDEO"
                        creatorVm.toggleSaveItem(t, v.id, v.title, v.channelHandle)
                    },
                    onToggleSubscribe = creatorVm::toggleSubscribe,
                    onPostComment = creatorVm::postComment,
                    onModerateComment = creatorVm::moderateComment,
                    onAskAi = creatorVm::askAiAboutVideo,
                    onQuickAiPack = creatorVm::runAiQuickPack,
                    onReport = creatorVm::submitReport,
                    onNavigate = { pushGuestDest(it) }
                )
                is NavDestination.PlaylistDetail -> PlaylistDetailScreen(
                    playlistId = dest.playlistId,
                    creatorState = creatorState,
                    onNavigate = { pushGuestDest(it) },
                    onToggleSave = { pl ->
                        creatorVm.toggleSaveItem("PLAYLIST", pl.id, pl.title, pl.channelHandle)
                    }
                )
                is NavDestination.CreatorCourseDetail -> CreatorCourseDetailScreen(
                    courseId = dest.courseId,
                    creatorState = creatorState,
                    onToggleLesson = creatorVm::toggleLessonComplete,
                    onNavigate = { pushGuestDest(it) }
                )
                else -> ExploreDiscoveryScreen(
                    creatorState = creatorState,
                    currentUid = null,
                    onNavigate = { pushGuestDest(it) },
                    onToggleSubscribe = creatorVm::toggleSubscribe,
                    onOpenCreateChannel = onRequestSignIn
                )
            }

            val bannerMsg = guestToast?.first ?: creatorState.message
            val bannerErr = guestToast?.second ?: creatorState.messageIsError
            if (bannerMsg != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    ToastBanner(
                        message = bannerMsg,
                        isError = bannerErr,
                        onDismiss = {
                            if (guestToast != null) guestToast = null
                            else creatorVm.clearMessage()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppRoot(
    authUser: FirebaseUser,
    creatorVm: CreatorViewModel,
    creatorState: CreatorUiState,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val dbId = remember(context) { context.getString(R.string.firestore_database_id) }
    val vm: LiveAppViewModel = viewModel(
        key = authUser.uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(dbId)
                LiveAppViewModel(
                    repo = StudentHubsRepository(db),
                    currentUserId = authUser.uid,
                    classroomRepo = ClassroomRepository(db)
                )
            }
        }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(authUser.uid, state.liveProfile?.role, state.liveProfile?.name) {
        val profile = state.liveProfile
        if (profile != null) {
            creatorVm.bindUserSession(
                uid = authUser.uid,
                role = profile.role,
                displayName = profile.name
            )
        }
    }

    LaunchedEffect(creatorState.message) {
        val msg = creatorState.message
        if (!msg.isNullOrBlank()) {
            vm.showMessage(msg, creatorState.messageIsError)
            creatorVm.clearMessage()
        }
    }

    LifeEducationTheme(darkTheme = state.isDarkTheme) {
        when {
            state.isProfileLoading -> {
                AuthLoadingScreen("प्रोफ़ाइल और अनुमतियाँ सत्यापित की जा रही हैं...")
            }
            state.liveProfile == null -> {
                OnboardingProfileScreen(
                    email = authUser.email.orEmpty(),
                    defaultName = authUser.displayName.orEmpty(),
                    isEmailVerified = authUser.isEmailVerified,
                    isSubmitting = state.isSubmitting,
                    errorMessage = state.profileError ?: state.toastMessage,
                    onDismissError = vm::clearMessage,
                    onSubmit = vm::completeOnboarding,
                    onLogout = onLogout
                )
            }
            state.liveProfile!!.status == "PENDING_APPROVAL" || state.liveProfile!!.status == "SUSPENDED" -> {
                AccountStatusGateScreen(
                    name = state.liveProfile!!.name,
                    email = state.liveProfile!!.email,
                    status = state.liveProfile!!.status,
                    onLogout = onLogout
                )
            }
            else -> {
                val user = state.currentUser ?: return@LifeEducationTheme
                BackHandler(enabled = state.canNavigateBack || state.activeTestId != null) {
                    vm.navigateBack()
                }
                if (showCreateSheet) {
                    CreateHubBottomSheet(
                        hasChannel = creatorState.myPrimaryChannel != null,
                        onDismiss = { showCreateSheet = false },
                        onSelect = { dest ->
                            showCreateSheet = false
                            vm.navigateTo(dest)
                        }
                    )
                }
                AppAdaptiveShell(
                    state = state,
                    user = user,
                    onNavigate = vm::navigateTo,
                    onBack = { vm.navigateBack() },
                    onToggleTheme = vm::toggleTheme,
                    onSearchQueryChange = vm::updateSearchQuery,
                    onLogout = onLogout,
                    onDismissToast = vm::clearMessage,
                    onCreateClick = { showCreateSheet = true }
                ) {
                    LiveScreenRouter(
                        vm = vm,
                        state = state,
                        creatorVm = creatorVm,
                        creatorState = creatorState,
                        currentUid = authUser.uid,
                        role = user.role,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveScreenRouter(
    vm: LiveAppViewModel,
    state: AppUiState,
    creatorVm: CreatorViewModel,
    creatorState: CreatorUiState,
    currentUid: String,
    role: UserRole,
    onLogout: () -> Unit
) {
    val user = state.currentUser ?: return
    when (val dest = state.currentDestination) {
        NavDestination.Dashboard -> when (role) {
            UserRole.ADMIN -> AdminDashboardScreen(
                state = state,
                user = user,
                onNavigate = { vm.navigateTo(it) },
                onApproveTeacher = vm::approveTeacher,
                onSeedStarterData = vm::seedStarterData,
                onCreateCourse = vm::createCourse,
                onCreateBatch = vm::createBatchAndAssignTeacher,
                onEnrollStudent = vm::enrollStudentInBatch
            )
            UserRole.TEACHER -> TeacherDashboardScreen(
                state = state,
                user = user,
                onNavigate = { vm.navigateTo(it) }
            )
            UserRole.STUDENT -> StudentDashboardScreen(
                state = state,
                user = user,
                onNavigate = { vm.navigateTo(it) },
                onStartTest = vm::startTest
            )
        }
        // --- Educational Creator Platform Screens ---
        NavDestination.AiGuru -> AiGuruChatScreen(
            onShowMessage = vm::showMessage
        )
        NavDestination.Explore -> ExploreDiscoveryScreen(
            creatorState = creatorState,
            currentUid = currentUid,
            onNavigate = { vm.navigateTo(it) },
            onToggleSubscribe = creatorVm::toggleSubscribe,
            onOpenCreateChannel = { vm.navigateTo(NavDestination.CreateChannel()) },
            onClearLoadError = creatorVm::clearLoadError
        )
        NavDestination.Shorts -> ShortsFeedScreen(
            creatorState = creatorState,
            onNavigate = { vm.navigateTo(it) },
            onToggleLike = creatorVm::toggleLike,
            onToggleSave = { v ->
                creatorVm.toggleSaveItem("SHORT", v.id, v.title, v.channelHandle)
            },
            onToggleSubscribe = creatorVm::toggleSubscribe
        )
        NavDestination.Subscriptions -> SubscriptionsFeedScreen(
            creatorState = creatorState,
            isSignedIn = true,
            onSignInClick = {},
            onNavigate = { vm.navigateTo(it) },
            onVotePoll = creatorVm::votePoll
        )
        NavDestination.Library -> CreatorLibraryScreen(
            creatorState = creatorState,
            isSignedIn = true,
            onSignInClick = {},
            onNavigate = { vm.navigateTo(it) }
        )
        is NavDestination.CreateChannel -> {
            val existing = if (dest.editChannelId != null) {
                creatorState.myChannels.firstOrNull { it.id == dest.editChannelId }
            } else {
                creatorState.myPrimaryChannel
            }
            CreateEditChannelScreen(
                existingChannel = existing,
                isSubmitting = creatorState.isSubmitting,
                onCreate = { handle, name, desc, lang, cat, spec, level, social, avatarTheme, bannerTheme ->
                    creatorVm.createChannel(
                        handle = handle,
                        channelName = name,
                        description = desc,
                        language = lang,
                        category = cat,
                        specialization = spec,
                        educationLevel = level,
                        socialLink = social,
                        avatarTheme = avatarTheme,
                        bannerTheme = bannerTheme,
                        onCreated = { ch -> vm.navigateTo(NavDestination.ChannelPage(ch.id)) }
                    )
                },
                onUpdate = { channelId, name, desc, lang, cat, spec, level, social, avatarTheme, bannerTheme, commentsOn, isPublic ->
                    creatorVm.updateChannel(
                        channelId = channelId,
                        channelName = name,
                        description = desc,
                        language = lang,
                        category = cat,
                        specialization = spec,
                        educationLevel = level,
                        socialLink = social,
                        avatarTheme = avatarTheme,
                        bannerTheme = bannerTheme,
                        commentsEnabled = commentsOn,
                        isPublic = isPublic
                    )
                    vm.navigateBack()
                }
            )
        }
        is NavDestination.ChannelPage -> PublicChannelPageScreen(
            channelId = dest.channelId,
            creatorState = creatorState,
            currentUid = currentUid,
            onNavigate = { vm.navigateTo(it) },
            onToggleSubscribe = creatorVm::toggleSubscribe,
            onVotePoll = creatorVm::votePoll,
            onReport = creatorVm::submitReport
        )
        NavDestination.CreatorStudio -> CreatorStudioScreen(
            creatorState = creatorState,
            onNavigate = { vm.navigateTo(it) },
            onUpdateVideoStatus = creatorVm::updateVideoStatus,
            onDeleteVideo = creatorVm::deleteVideo,
            onModerateComment = creatorVm::moderateComment,
            onUpdateVideoDetails = { id, title, url, vis, status ->
                creatorVm.updateVideoDetails(id, title, url, vis, status)
            }
        )
        is NavDestination.UploadVideo -> UploadCreatorVideoScreen(
            defaultKind = dest.defaultKind,
            creatorState = creatorState,
            onNavigateCreateChannel = { vm.navigateTo(NavDestination.CreateChannel()) },
            onPublish = { kind, title, desc, videoUrl, subject, level, chapter, topic, language, tagsCsv, playlistId, courseId, visibility, status, scheduleLabel, durationLabel, commentsOn, transcript, notesText, chapters, quiz ->
                creatorVm.publishVideo(
                    kind = kind,
                    title = title,
                    description = desc,
                    videoUrl = videoUrl,
                    subject = subject,
                    educationLevel = level,
                    chapter = chapter,
                    topic = topic,
                    language = language,
                    tagsCsv = tagsCsv,
                    playlistId = playlistId,
                    courseId = courseId,
                    visibility = visibility,
                    status = status,
                    scheduleLabel = scheduleLabel,
                    durationLabel = durationLabel,
                    commentsEnabled = commentsOn,
                    transcript = transcript,
                    notesText = notesText,
                    chapters = chapters,
                    quizItems = quiz,
                    onSuccess = { id -> vm.navigateTo(NavDestination.VideoWatch(id)) }
                )
            }
        )
        NavDestination.CreatePlaylist -> CreatePlaylistScreen(
            creatorState = creatorState,
            onCreate = { title, desc, visibility, videoIds ->
                creatorVm.createPlaylist(
                    title = title,
                    description = desc,
                    visibility = visibility,
                    videoIds = videoIds,
                    onDone = { vm.navigateBack() }
                )
            }
        )
        is NavDestination.PlaylistDetail -> PlaylistDetailScreen(
            playlistId = dest.playlistId,
            creatorState = creatorState,
            onNavigate = { vm.navigateTo(it) },
            onToggleSave = { pl ->
                creatorVm.toggleSaveItem("PLAYLIST", pl.id, pl.title, pl.channelHandle)
            }
        )
        NavDestination.CreateCourse -> CreateCreatorCourseScreen(
            creatorState = creatorState,
            onCreate = { title, desc, subject, level, lang, duration, modules, status ->
                creatorVm.createCourse(
                    title = title,
                    description = desc,
                    subject = subject,
                    educationLevel = level,
                    language = lang,
                    durationLabel = duration,
                    modules = modules,
                    status = status,
                    onDone = { vm.navigateBack() }
                )
            }
        )
        is NavDestination.CreatorCourseDetail -> CreatorCourseDetailScreen(
            courseId = dest.courseId,
            creatorState = creatorState,
            onToggleLesson = creatorVm::toggleLessonComplete,
            onNavigate = { vm.navigateTo(it) }
        )
        NavDestination.CreatePost -> CreateCommunityPostScreen(
            onCreate = { postType, title, body, pollOptions ->
                creatorVm.createCommunityPost(
                    postType = postType,
                    title = title,
                    body = body,
                    pollOptions = pollOptions,
                    onDone = { vm.navigateBack() }
                )
            }
        )
        is NavDestination.VideoWatch -> VideoWatchScreen(
            videoId = dest.videoId,
            creatorState = creatorState,
            currentUid = currentUid,
            onObserveComments = creatorVm::observeCommentsForVideo,
            onRecordView = creatorVm::recordView,
            onToggleLike = creatorVm::toggleLike,
            onToggleSave = { v ->
                val t = if (v.kind == "SHORT") "SHORT" else "VIDEO"
                creatorVm.toggleSaveItem(t, v.id, v.title, v.channelHandle)
            },
            onToggleSubscribe = creatorVm::toggleSubscribe,
            onPostComment = creatorVm::postComment,
            onModerateComment = creatorVm::moderateComment,
            onAskAi = creatorVm::askAiAboutVideo,
            onQuickAiPack = creatorVm::runAiQuickPack,
            onReport = creatorVm::submitReport,
            onNavigate = { vm.navigateTo(it) }
        )
        // --- Existing Student Hubs Core Screens ---
        NavDestination.Teachers -> if (role == UserRole.ADMIN) {
            AdminTeachersScreen(
                state = state,
                onApproveTeacher = vm::approveTeacher,
                onRejectTeacher = vm::rejectTeacher,
                onToggleSuspend = vm::toggleUserSuspension
            )
        } else {
            AccessDeniedView()
        }
        NavDestination.Students -> if (role == UserRole.ADMIN) {
            AdminStudentsScreen(
                state = state,
                onToggleSuspend = vm::toggleUserSuspension
            )
        } else {
            AccessDeniedView()
        }
        NavDestination.Courses -> CoursesListScreen(
            state = state,
            onOpenCourse = { id -> vm.navigateTo(NavDestination.CourseDetail(id)) }
        )
        is NavDestination.CourseDetail -> CourseDetailWorkspace(
            state = state,
            courseId = dest.courseId,
            onOpenBatch = { id -> vm.navigateTo(NavDestination.BatchDetail(id)) },
            onNavigate = { vm.navigateTo(it) }
        )
        NavDestination.Batches -> BatchesListScreen(
            state = state,
            onOpenBatch = { id -> vm.navigateTo(NavDestination.BatchDetail(id)) }
        )
        is NavDestination.BatchDetail -> BatchDetailWorkspace(
            state = state,
            batchId = dest.batchId,
            onNavigate = { vm.navigateTo(it) }
        )
        NavDestination.Subjects -> SubjectsScreen(state = state)
        NavDestination.LiveClasses -> LiveClassroomScreen(
            state = state,
            user = user,
            onToggleTeacherLive = vm::toggleTeacherLive,
            onToggleMic = vm::toggleTeacherMic,
            onToggleCam = vm::toggleTeacherCam,
            onSelectLive = vm::selectLiveClass,
            onSendChat = vm::sendLiveChatMessage,
            onModerateChat = vm::moderateChatMessage,
            onUpdateUserModeration = vm::updateUserChatModeration,
            onMarkAttendance = vm::markStudentAttendance,
            onNavigateAiLab = { vm.navigateTo(NavDestination.AiStudyLab) },
            onNavigateNotes = { vm.navigateTo(NavDestination.NotesPdfs) },
            onUpdateResourceUrl = vm::updateContentResourceUrl,
            onShowMessage = vm::showMessage
        )
        NavDestination.RecordedClasses -> RecordedClassesScreen(
            state = state,
            onShowMessage = vm::showMessage,
            onSaveWatchProgress = vm::saveWatchProgress
        )
        NavDestination.UploadContent -> if (role == UserRole.ADMIN || role == UserRole.TEACHER) {
            TeacherUploadScreen(
                state = state,
                onCreateContent = vm::createContent,
                onUpdateStatus = vm::updateContentStatus,
                onUpdateResourceUrl = vm::updateContentResourceUrl
            )
        } else {
            AccessDeniedView()
        }
        NavDestination.AiStudyLab -> AiStudioReviewScreen(
            state = state,
            user = user,
            onRunAnalysis = vm::runAiLectureAnalysis,
            onUpdateReview = vm::updateAiAnalysisReview,
            onShowMessage = vm::showMessage
        )
        NavDestination.TestBuilder -> if (role == UserRole.ADMIN || role == UserRole.TEACHER) {
            TeacherTestBuilderScreen(
                state = state,
                onCreateTest = vm::createCustomTest
            )
        } else {
            AccessDeniedView()
        }
        NavDestination.StudyMaterials -> StudyMaterialsScreen(
            state = state,
            onlyPdfs = false,
            onToggleBookmark = vm::toggleBookmarkMaterial
        )
        NavDestination.NotesPdfs -> StudyMaterialsScreen(
            state = state,
            onlyPdfs = true,
            onToggleBookmark = vm::toggleBookmarkMaterial
        )
        NavDestination.Practice -> StudentPracticeScreen(
            state = state,
            onNavigate = { vm.navigateTo(it) },
            onStartTest = vm::startTest
        )
        NavDestination.Tests -> TestsScreen(
            state = state,
            onStartTest = vm::startTest,
            onCompleteTest = vm::completeTest,
            onExitTest = { vm.navigateBack() }
        )
        NavDestination.Assignments -> AssignmentsScreen(
            state = state,
            user = user,
            onSubmitAssignment = vm::submitAssignment,
            onCreateAssignment = vm::createAssignment
        )
        NavDestination.Doubts -> DoubtsScreen(
            state = state,
            user = user,
            onSubmitDoubt = vm::submitDoubt,
            onReplyDoubt = vm::replyToDoubt
        )
        NavDestination.Notices -> NoticesScreen(
            state = state,
            user = user,
            onPublishNotice = vm::publishNotice
        )
        NavDestination.Schedule -> TeacherScheduleScreen(state = state)
        NavDestination.Calendar -> CalendarScreen(state = state)
        NavDestination.Progress -> StudentProgressScreen(state = state, user = user)
        NavDestination.Analytics -> if (role == UserRole.ADMIN) AdminAnalyticsScreen(state = state) else AccessDeniedView()
        NavDestination.MediaLibrary -> if (role == UserRole.ADMIN) AdminMediaLibraryScreen(state = state) else AccessDeniedView()
        NavDestination.Notifications -> NotificationsScreen(
            state = state,
            onMarkRead = vm::markNotificationRead,
            onMarkAllRead = vm::markAllNotificationsRead,
            onNavigate = { vm.navigateTo(it) }
        )
        NavDestination.Search -> SearchResultsScreen(
            state = state,
            onQueryChange = vm::updateSearchQuery,
            onNavigate = { vm.navigateTo(it) }
        )
        NavDestination.Profile -> ProfileScreen(
            state = state,
            user = user,
            onNavigateSettings = { vm.navigateTo(NavDestination.Settings) },
            onSwitchDemoRole = {},
            onLogout = onLogout,
            hasCreatorChannel = creatorState.myPrimaryChannel != null,
            onNavigateDestination = { vm.navigateTo(it) }
        )
        NavDestination.Settings -> SettingsScreen(
            state = state,
            onSetDarkTheme = vm::setDarkTheme,
            onSetHindiLabels = vm::setHindiLabels,
            onUpdateSound = vm::updateSoundPrefs,
            onToggleNotifLive = vm::toggleNotifLive,
            onToggleNotifMaterial = vm::toggleNotifMaterial,
            onToggleNotifTest = vm::toggleNotifTest,
            onShowMessage = vm::showMessage,
            onOpenAiGuru = { vm.navigateTo(NavDestination.AiGuru) }
        )
    }
}

@Composable
private fun AccessDeniedView() {
    com.example.ui.components.EmptyStateView(
        icon = Icons.Filled.Lock,
        title = "अनुमति नहीं (Access Denied)",
        message = "इस अनुभाग को केवल अधिकृत भूमिका (Role) वाले उपयोगकर्ता ही खोल सकते हैं।"
    )
}
