package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.NavDestination
import com.example.ui.model.UserAccount
import com.example.ui.model.UserRole
import com.example.ui.state.AppUiState
import kotlinx.coroutines.launch

data class DrawerNavEntry(
    val destination: NavDestination,
    val icon: ImageVector,
    val label: String,
    val badgeCount: Int = 0
)

fun sidebarItemsForRole(role: UserRole, unreadNotifs: Int, useHindi: Boolean): List<DrawerNavEntry> {
    fun lbl(d: NavDestination) = if (useHindi) d.titleHi else d.title
    return when (role) {
        UserRole.ADMIN -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Dashboard, lbl(NavDestination.Dashboard)),
            DrawerNavEntry(NavDestination.AiGuru, Icons.Filled.AutoAwesome, if (useHindi) "AI गुरु (कुछ भी पूछें)" else "AI Guru"),
            DrawerNavEntry(NavDestination.Teachers, Icons.Filled.SupervisedUserCircle, lbl(NavDestination.Teachers)),
            DrawerNavEntry(NavDestination.Students, Icons.Filled.School, lbl(NavDestination.Students)),
            DrawerNavEntry(NavDestination.Courses, Icons.Filled.MenuBook, lbl(NavDestination.Courses)),
            DrawerNavEntry(NavDestination.Batches, Icons.Filled.Groups, lbl(NavDestination.Batches)),
            DrawerNavEntry(NavDestination.Subjects, Icons.Filled.Category, lbl(NavDestination.Subjects)),
            DrawerNavEntry(NavDestination.LiveClasses, Icons.Filled.LiveTv, lbl(NavDestination.LiveClasses)),
            DrawerNavEntry(NavDestination.RecordedClasses, Icons.Filled.VideoLibrary, lbl(NavDestination.RecordedClasses)),
            DrawerNavEntry(NavDestination.StudyMaterials, Icons.Filled.FolderCopy, lbl(NavDestination.StudyMaterials)),
            DrawerNavEntry(NavDestination.AiStudyLab, Icons.Filled.AutoAwesome, if (useHindi) "AI अध्ययन लैब" else "AI Study Lab"),
            DrawerNavEntry(NavDestination.NotesPdfs, Icons.Filled.PictureAsPdf, lbl(NavDestination.NotesPdfs)),
            DrawerNavEntry(NavDestination.Tests, Icons.Filled.Quiz, lbl(NavDestination.Tests)),
            DrawerNavEntry(NavDestination.TestBuilder, Icons.Filled.EditNote, lbl(NavDestination.TestBuilder)),
            DrawerNavEntry(NavDestination.Assignments, Icons.Filled.Assignment, lbl(NavDestination.Assignments)),
            DrawerNavEntry(NavDestination.Notices, Icons.Filled.Campaign, lbl(NavDestination.Notices)),
            DrawerNavEntry(NavDestination.Explore, Icons.Filled.Explore, if (useHindi) "खोजें (Explore)" else "Explore"),
            DrawerNavEntry(NavDestination.Shorts, Icons.Filled.Bolt, if (useHindi) "शॉर्ट वीडियो" else "Shorts"),
            DrawerNavEntry(NavDestination.Subscriptions, Icons.Filled.Subscriptions, lbl(NavDestination.Subscriptions)),
            DrawerNavEntry(NavDestination.Library, Icons.Filled.VideoLibrary, lbl(NavDestination.Library)),
            DrawerNavEntry(NavDestination.CreatorStudio, Icons.Filled.VideoCall, if (useHindi) "क्रिएटर स्टूडियो" else "Creator Studio"),
            DrawerNavEntry(NavDestination.CreateChannel(), Icons.Filled.AddCircle, if (useHindi) "मेरा / नया चैनल" else "My Channel"),
            DrawerNavEntry(NavDestination.Notifications, Icons.Filled.Notifications, lbl(NavDestination.Notifications), unreadNotifs),
            DrawerNavEntry(NavDestination.Analytics, Icons.Filled.Analytics, lbl(NavDestination.Analytics)),
            DrawerNavEntry(NavDestination.MediaLibrary, Icons.Filled.PermMedia, lbl(NavDestination.MediaLibrary)),
            DrawerNavEntry(NavDestination.Settings, Icons.Filled.Settings, lbl(NavDestination.Settings))
        )
        UserRole.TEACHER -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Dashboard, lbl(NavDestination.Dashboard)),
            DrawerNavEntry(NavDestination.AiGuru, Icons.Filled.AutoAwesome, if (useHindi) "AI गुरु (कुछ भी पूछें)" else "AI Guru"),
            DrawerNavEntry(NavDestination.Explore, Icons.Filled.Explore, if (useHindi) "खोजें (Explore)" else "Explore"),
            DrawerNavEntry(NavDestination.Shorts, Icons.Filled.Bolt, if (useHindi) "शॉर्ट वीडियो" else "Shorts"),
            DrawerNavEntry(NavDestination.CreatorStudio, Icons.Filled.VideoCall, if (useHindi) "क्रिएटर स्टूडियो" else "Creator Studio"),
            DrawerNavEntry(NavDestination.CreateChannel(), Icons.Filled.AddCircle, if (useHindi) "मेरा टीचिंग चैनल" else "My Channel"),
            DrawerNavEntry(NavDestination.Subscriptions, Icons.Filled.Subscriptions, lbl(NavDestination.Subscriptions)),
            DrawerNavEntry(NavDestination.Library, Icons.Filled.VideoLibrary, lbl(NavDestination.Library)),
            DrawerNavEntry(NavDestination.Courses, Icons.Filled.MenuBook, if (useHindi) "मेरे कोर्स" else "My Courses"),
            DrawerNavEntry(NavDestination.Batches, Icons.Filled.Groups, if (useHindi) "मेरे बैच" else "My Batches"),
            DrawerNavEntry(NavDestination.LiveClasses, Icons.Filled.LiveTv, lbl(NavDestination.LiveClasses)),
            DrawerNavEntry(NavDestination.RecordedClasses, Icons.Filled.VideoLibrary, lbl(NavDestination.RecordedClasses)),
            DrawerNavEntry(NavDestination.UploadContent, Icons.Filled.CloudUpload, lbl(NavDestination.UploadContent)),
            DrawerNavEntry(NavDestination.AiStudyLab, Icons.Filled.AutoAwesome, if (useHindi) "AI अध्ययन लैब" else "AI Study Lab"),
            DrawerNavEntry(NavDestination.StudyMaterials, Icons.Filled.FolderCopy, lbl(NavDestination.StudyMaterials)),
            DrawerNavEntry(NavDestination.NotesPdfs, Icons.Filled.PictureAsPdf, lbl(NavDestination.NotesPdfs)),
            DrawerNavEntry(NavDestination.Tests, Icons.Filled.Quiz, lbl(NavDestination.Tests)),
            DrawerNavEntry(NavDestination.TestBuilder, Icons.Filled.EditNote, lbl(NavDestination.TestBuilder)),
            DrawerNavEntry(NavDestination.Assignments, Icons.Filled.Assignment, lbl(NavDestination.Assignments)),
            DrawerNavEntry(NavDestination.Doubts, Icons.Filled.QuestionAnswer, if (useHindi) "छात्र डाउट्स" else "Student Doubts"),
            DrawerNavEntry(NavDestination.Notices, Icons.Filled.Campaign, lbl(NavDestination.Notices)),
            DrawerNavEntry(NavDestination.Schedule, Icons.Filled.CalendarMonth, lbl(NavDestination.Schedule)),
            DrawerNavEntry(NavDestination.Notifications, Icons.Filled.Notifications, lbl(NavDestination.Notifications), unreadNotifs),
            DrawerNavEntry(NavDestination.Profile, Icons.Filled.Person, lbl(NavDestination.Profile)),
            DrawerNavEntry(NavDestination.Settings, Icons.Filled.Settings, lbl(NavDestination.Settings))
        )
        UserRole.STUDENT -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Dashboard, lbl(NavDestination.Dashboard)),
            DrawerNavEntry(NavDestination.AiGuru, Icons.Filled.AutoAwesome, if (useHindi) "AI गुरु (कुछ भी पूछें)" else "AI Guru"),
            DrawerNavEntry(NavDestination.Explore, Icons.Filled.Explore, if (useHindi) "खोजें (Explore)" else "Explore"),
            DrawerNavEntry(NavDestination.Shorts, Icons.Filled.Bolt, if (useHindi) "शॉर्ट वीडियो" else "Shorts"),
            DrawerNavEntry(NavDestination.Subscriptions, Icons.Filled.Subscriptions, lbl(NavDestination.Subscriptions)),
            DrawerNavEntry(NavDestination.Library, Icons.Filled.VideoLibrary, lbl(NavDestination.Library)),
            DrawerNavEntry(NavDestination.CreateChannel(), Icons.Filled.AddCircle, if (useHindi) "अपना चैनल बनाएँ" else "Create Channel"),
            DrawerNavEntry(NavDestination.CreatorStudio, Icons.Filled.VideoCall, if (useHindi) "क्रिएटर स्टूडियो" else "Creator Studio"),
            DrawerNavEntry(NavDestination.Courses, Icons.Filled.MenuBook, if (useHindi) "मेरे कोर्स" else "My Courses"),
            DrawerNavEntry(NavDestination.Batches, Icons.Filled.Groups, if (useHindi) "मेरे बैच" else "My Batches"),
            DrawerNavEntry(NavDestination.LiveClasses, Icons.Filled.LiveTv, lbl(NavDestination.LiveClasses)),
            DrawerNavEntry(NavDestination.RecordedClasses, Icons.Filled.VideoLibrary, lbl(NavDestination.RecordedClasses)),
            DrawerNavEntry(NavDestination.StudyMaterials, Icons.Filled.FolderCopy, lbl(NavDestination.StudyMaterials)),
            DrawerNavEntry(NavDestination.AiStudyLab, Icons.Filled.AutoAwesome, if (useHindi) "AI अध्ययन पैक" else "AI Study Packs"),
            DrawerNavEntry(NavDestination.NotesPdfs, Icons.Filled.PictureAsPdf, lbl(NavDestination.NotesPdfs)),
            DrawerNavEntry(NavDestination.Practice, Icons.Filled.FitnessCenter, lbl(NavDestination.Practice)),
            DrawerNavEntry(NavDestination.Tests, Icons.Filled.Quiz, lbl(NavDestination.Tests)),
            DrawerNavEntry(NavDestination.Assignments, Icons.Filled.Assignment, lbl(NavDestination.Assignments)),
            DrawerNavEntry(NavDestination.Doubts, Icons.Filled.LiveHelp, if (useHindi) "डाउट पूछें" else "Ask Doubts"),
            DrawerNavEntry(NavDestination.Notices, Icons.Filled.Campaign, lbl(NavDestination.Notices)),
            DrawerNavEntry(NavDestination.Calendar, Icons.Filled.CalendarMonth, lbl(NavDestination.Calendar)),
            DrawerNavEntry(NavDestination.Progress, Icons.Filled.TrendingUp, lbl(NavDestination.Progress)),
            DrawerNavEntry(NavDestination.Notifications, Icons.Filled.Notifications, lbl(NavDestination.Notifications), unreadNotifs),
            DrawerNavEntry(NavDestination.Profile, Icons.Filled.Person, lbl(NavDestination.Profile)),
            DrawerNavEntry(NavDestination.Settings, Icons.Filled.Settings, lbl(NavDestination.Settings))
        )
    }
}

fun bottomBarItemsForRole(role: UserRole): List<DrawerNavEntry> {
    return when (role) {
        UserRole.ADMIN -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Dashboard, "Home"),
            DrawerNavEntry(NavDestination.Courses, Icons.Filled.MenuBook, "Courses"),
            DrawerNavEntry(NavDestination.Batches, Icons.Filled.Groups, "Batches"),
            DrawerNavEntry(NavDestination.Teachers, Icons.Filled.SupervisedUserCircle, "Teachers"),
            DrawerNavEntry(NavDestination.Analytics, Icons.Filled.Analytics, "Reports")
        )
        UserRole.TEACHER -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Dashboard, "Home"),
            DrawerNavEntry(NavDestination.Batches, Icons.Filled.Groups, "Batches"),
            DrawerNavEntry(NavDestination.LiveClasses, Icons.Filled.LiveTv, "Live"),
            DrawerNavEntry(NavDestination.UploadContent, Icons.Filled.CloudUpload, "Upload"),
            DrawerNavEntry(NavDestination.Doubts, Icons.Filled.QuestionAnswer, "Doubts")
        )
        UserRole.STUDENT -> listOf(
            DrawerNavEntry(NavDestination.Dashboard, Icons.Filled.Home, "Home"),
            DrawerNavEntry(NavDestination.Explore, Icons.Filled.Explore, "Explore"),
            DrawerNavEntry(NavDestination.UploadVideo("VIDEO"), Icons.Filled.AddCircle, "Create"),
            DrawerNavEntry(NavDestination.Subscriptions, Icons.Filled.Subscriptions, "Subs"),
            DrawerNavEntry(NavDestination.Library, Icons.Filled.VideoLibrary, "Library")
        )
    }
}

@Composable
fun AppAdaptiveShell(
    state: AppUiState,
    user: UserAccount,
    onNavigate: (NavDestination, Boolean) -> Unit,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLogout: () -> Unit,
    onDismissToast: () -> Unit,
    onCreateClick: () -> Unit = { onNavigate(NavDestination.UploadVideo("VIDEO"), false) },
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val sidebarItems = remember(user.role, state.unreadNotificationCount, state.useHindiLabels) {
        sidebarItemsForRole(user.role, state.unreadNotificationCount, state.useHindiLabels)
    }
    val bottomItems = remember(user.role) { bottomBarItemsForRole(user.role) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        modifier = Modifier.width(268.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DrawerSheetContent(
                            user = user,
                            currentDestination = state.currentDestination,
                            items = sidebarItems,
                            onSelect = { onNavigate(it, true) },
                            onProfileClick = { onNavigate(NavDestination.Profile, false) },
                            onLogout = onLogout
                        )
                    }
                }
            ) {
                MainScaffoldFrame(
                    state = state,
                    user = user,
                    showMenuButton = false,
                    showBottomBar = false,
                    bottomItems = bottomItems,
                    onMenuClick = {},
                    onBack = onBack,
                    onNavigate = onNavigate,
                    onToggleTheme = onToggleTheme,
                    onSearchQueryChange = onSearchQueryChange,
                    onDismissToast = onDismissToast,
                    onCreateClick = onCreateClick,
                    content = content
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(290.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DrawerSheetContent(
                            user = user,
                            currentDestination = state.currentDestination,
                            items = sidebarItems,
                            onSelect = {
                                scope.launch { drawerState.close() }
                                onNavigate(it, true)
                            },
                            onProfileClick = {
                                scope.launch { drawerState.close() }
                                onNavigate(NavDestination.Profile, false)
                            },
                            onLogout = {
                                scope.launch { drawerState.close() }
                                onLogout()
                            }
                        )
                    }
                }
            ) {
                MainScaffoldFrame(
                    state = state,
                    user = user,
                    showMenuButton = true,
                    showBottomBar = true,
                    bottomItems = bottomItems,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onBack = onBack,
                    onNavigate = onNavigate,
                    onToggleTheme = onToggleTheme,
                    onSearchQueryChange = onSearchQueryChange,
                    onDismissToast = onDismissToast,
                    onCreateClick = onCreateClick,
                    content = content
                )
            }
        }
    }
}

@Composable
private fun DrawerSheetContent(
    user: UserAccount,
    currentDestination: NavDestination,
    items: List<DrawerNavEntry>,
    onSelect: (NavDestination) -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            BrandLogo(size = 38.dp, compact = true)
        }
        Spacer(Modifier.height(6.dp))
        // Role & Profile Summary inside Sidebar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onProfileClick),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.take(1),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${user.role.labelEn} • ${user.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEach { entry ->
                val selected = currentDestination == entry.destination
                NavigationDrawerItem(
                    label = {
                        Text(
                            entry.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = { Icon(entry.icon, contentDescription = entry.label, modifier = Modifier.size(20.dp)) },
                    badge = if (entry.badgeCount > 0) {
                        {
                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                Text(entry.badgeCount.toString())
                            }
                        }
                    } else null,
                    selected = selected,
                    onClick = { onSelect(entry.destination) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(
            label = { Text("लॉग आउट (Logout)") },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout") },
            selected = false,
            onClick = onLogout
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffoldFrame(
    state: AppUiState,
    user: UserAccount,
    showMenuButton: Boolean,
    showBottomBar: Boolean,
    bottomItems: List<DrawerNavEntry>,
    onMenuClick: () -> Unit,
    onBack: () -> Unit,
    onNavigate: (NavDestination, Boolean) -> Unit,
    onToggleTheme: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDismissToast: () -> Unit,
    onCreateClick: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    if (state.canNavigateBack || state.activeTestId != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("top_back_btn")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Navigate back"
                            )
                        }
                    } else if (showMenuButton) {
                        IconButton(onClick = onMenuClick, modifier = Modifier.testTag("drawer_menu_btn")) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (state.useHindiLabels) state.currentDestination.titleHi else state.currentDestination.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.isLiveBackend) "${user.role.labelEn} Panel • Live Cloud" else "${user.role.labelEn} Panel • Demo Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isLiveBackend) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    if (!showMenuButton) {
                        // Wide screen inline Search button/box
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .height(40.dp)
                                .clickable { onNavigate(NavDestination.Search, false) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (state.searchQuery.isBlank()) "खोजें..." else state.searchQuery,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = { onNavigate(NavDestination.Search, false) },
                            modifier = Modifier.testTag("header_search_btn")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search")
                        }
                    }
                    IconButton(
                        onClick = { onNavigate(NavDestination.AiGuru, false) },
                        modifier = Modifier.testTag("header_ai_guru_btn")
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "Ask AI Guru",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onCreateClick,
                        modifier = Modifier.testTag("header_create_btn")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = "Create content")
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("header_theme_btn")
                    ) {
                        Icon(
                            imageVector = if (state.isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Toggle Light or Dark mode"
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(NavDestination.Notifications, false) },
                        modifier = Modifier.testTag("header_notif_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text(state.unreadNotificationCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomItems.forEach { item ->
                        val isCreateItem = item.label == "Create"
                        val selected = !isCreateItem && state.currentDestination == item.destination
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (isCreateItem) onCreateClick()
                                else onNavigate(item.destination, true)
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("bottom_nav_${item.label.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ToastBanner(
                message = state.toastMessage,
                isError = state.toastIsError,
                onDismiss = onDismissToast
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
        }
    }
}
