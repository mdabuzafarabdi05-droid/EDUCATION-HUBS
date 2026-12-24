package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun AdminDashboardScreen(
    state: AppUiState,
    user: UserAccount,
    onNavigate: (NavDestination) -> Unit,
    onApproveTeacher: (String) -> Unit,
    onSeedStarterData: () -> Unit = {},
    onCreateCourse: (name: String, subtitle: String, board: String, className: String, subjectsCsv: String) -> Unit = { _, _, _, _, _ -> },
    onCreateBatch: (courseId: String, name: String, timing: String, teacherUid: String) -> Unit = { _, _, _, _ -> },
    onEnrollStudent: (studentUid: String, batchId: String) -> Unit = { _, _ -> }
) {
    val pendingTeachers = state.users.filter { it.role == UserRole.TEACHER && it.status == AccountStatus.PENDING_APPROVAL }
    val activeLive = state.liveClasses.count { it.status == LiveStatus.LIVE_NOW }
    val totalStudents = if (state.isLiveBackend) state.users.count { it.role == UserRole.STUDENT }.toString() else "2,335"

    var showCreateCourse by remember { mutableStateOf(false) }
    var showCreateBatch by remember { mutableStateOf(false) }
    var showEnrollStudent by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DemoModeBanner(
                text = if (state.isLiveBackend)
                    "Admin Live Panel • सभी आंकड़े, कोर्स, बैच, स्वीकृतियाँ और ऑडिट लॉग सीधे Cloud Firestore से सिंक हैं।"
                else
                    "Admin Demo Panel • सभी आंकड़े और स्वीकृतियाँ अभी स्थानीय Demo Data पर काम करती हैं।"
            )
        }

        // Welcome Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip(
                            label = "ADMIN • ${user.id}",
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "नमस्ते, ${user.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Life Education प्लेटफ़ॉर्म के सभी कोर्स, बैच, शिक्षक और छात्र यहाँ से नियंत्रित करें।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.AdminPanelSettings,
                            contentDescription = "Admin control",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Statistics Grid (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Total Students",
                        value = totalStudents,
                        subtitle = "Registered accounts",
                        icon = Icons.Filled.School,
                        tint = MaterialTheme.colorScheme.primary,
                        containerTint = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.Students) }
                    )
                    StatCard(
                        title = "Total Teachers",
                        value = state.users.count { it.role == UserRole.TEACHER }.toString(),
                        subtitle = "${pendingTeachers.size} Pending approval",
                        icon = Icons.Filled.SupervisedUserCircle,
                        tint = MaterialTheme.colorScheme.secondary,
                        containerTint = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.Teachers) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Total Courses",
                        value = state.courses.size.toString(),
                        subtitle = "${state.batches.size} Isolated Batches",
                        icon = Icons.Filled.MenuBook,
                        tint = MaterialTheme.colorScheme.tertiary,
                        containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.Courses) }
                    )
                    StatCard(
                        title = "Content Items",
                        value = if (state.isLiveBackend) state.liveContents.size.toString() else activeLive.toString(),
                        subtitle = if (state.isLiveBackend) "${state.liveAuditLogs.size} Audit logs" else "${state.liveClasses.size} Total scheduled",
                        icon = Icons.Filled.LiveTv,
                        tint = MaterialTheme.colorScheme.error,
                        containerTint = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(if (state.isLiveBackend) NavDestination.Analytics else NavDestination.LiveClasses) }
                    )
                }
            }
        }

        // Quick Actions (includes real Admin Firestore CRUD triggers!)
        item {
            SectionHeader(title = "त्वरित प्रबंधन (Quick Actions)")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.isLiveBackend) {
                    item { QuickActionChip("New Course", Icons.Filled.AddBox, { showCreateCourse = true }) }
                    item { QuickActionChip("New Batch", Icons.Filled.GroupAdd, { showCreateBatch = true }) }
                    item { QuickActionChip("Enroll Student", Icons.Filled.HowToReg, { showEnrollStudent = true }) }
                    if (state.liveCourses.isEmpty()) {
                        item { QuickActionChip("Seed Class 10", Icons.Filled.AutoFixHigh, onSeedStarterData) }
                    }
                }
                item { QuickActionChip("Teachers", Icons.Filled.PersonAdd, { onNavigate(NavDestination.Teachers) }) }
                item { QuickActionChip("Notices", Icons.Filled.Campaign, { onNavigate(NavDestination.Notices) }) }
                item { QuickActionChip("Audit Logs", Icons.Filled.History, { onNavigate(NavDestination.Analytics) }) }
            }
        }

        // Pending Teacher Approval Alert
        if (pendingTeachers.isNotEmpty()) {
            item {
                SectionHeader(title = "शिक्षक स्वीकृति अनुरोध", subtitle = "Approve करने के बाद ही पढ़ाने का अधिकार मिलेगा")
            }
            items(pendingTeachers, key = { it.id }) { teacher ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.HourglassTop, null, tint = MaterialTheme.colorScheme.secondary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(teacher.name, style = MaterialTheme.typography.titleMedium)
                            Text("${teacher.id} • ${teacher.specialization.ifBlank { teacher.email }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onApproveTeacher(teacher.id) },
                            modifier = Modifier.testTag("approve_teacher_${teacher.id}")
                        ) {
                            Text("Approve")
                        }
                    }
                }
            }
        }

        // Starter hint when database is fresh
        if (state.isLiveBackend && state.liveCourses.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("प्रारंभिक डेटासेट तैयार करें", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Firestore में बिहार बोर्ड कक्षा 10 के कोर्स, सुबह/शाम के बैच और सूत्र शीट एक टैप में जोड़ें।",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onSeedStarterData,
                            enabled = !state.isSubmitting,
                            modifier = Modifier.testTag("seed_starter_btn")
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Class 10 Starter Data जोड़ें")
                        }
                    }
                }
            }
        }

        // Recent Notifications
        item {
            SectionHeader(
                title = "ताज़ा गतिविधियाँ व नोटिफिकेशन",
                actionLabel = "सभी देखें",
                onAction = { onNavigate(NavDestination.Notifications) }
            )
        }
        items(state.notifications.take(3), key = { it.id }) { notif ->
            NotificationCompactCard(notif) { onNavigate(notif.targetDestination) }
        }
    }

    if (showCreateCourse) {
        var name by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var board by remember { mutableStateOf("Bihar Board (BSEB)") }
        var className by remember { mutableStateOf("Class 10") }
        var subjects by remember { mutableStateOf("गणित, विज्ञान, सामाजिक विज्ञान, हिंदी") }
        AlertDialog(
            onDismissRequest = { showCreateCourse = false },
            title = { Text("नया कोर्स बनाएँ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("कोर्स का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("विवरण") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("बोर्ड") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("कक्षा") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text("विषय (कॉमा से अलग)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateCourse(name, subtitle, board, className, subjects)
                    showCreateCourse = false
                }) { Text("कोर्स सेव करें") }
            },
            dismissButton = { TextButton(onClick = { showCreateCourse = false }) { Text("रद्द करें") } }
        )
    }

    if (showCreateBatch) {
        val courses = state.liveCourses
        val eligibleTeachers = state.liveUsers.filter { it.status == "ACTIVE" && (it.role == "TEACHER" || it.role == "ADMIN") }
        var selectedCourseId by remember { mutableStateOf(courses.firstOrNull()?.id ?: "") }
        var selectedTeacherUid by remember { mutableStateOf(eligibleTeachers.firstOrNull()?.uid ?: "") }
        var batchName by remember { mutableStateOf("") }
        var timing by remember { mutableStateOf("06:30 AM – 08:30 AM") }
        AlertDialog(
            onDismissRequest = { showCreateBatch = false },
            title = { Text("नया बैच व शिक्षक आवंटन") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (courses.isEmpty()) {
                        Text("कृपया पहले कम से कम एक कोर्स बनाएँ।", color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("कोर्स चुनें:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(courses, key = { it.id }) { c ->
                                FilterChip(selected = selectedCourseId == c.id, onClick = { selectedCourseId = c.id }, label = { Text(c.name, maxLines = 1) })
                            }
                        }
                        OutlinedTextField(value = batchName, onValueChange = { batchName = it }, label = { Text("बैच का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text("समय (Timing)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("शिक्षक आवंटित करें:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(eligibleTeachers, key = { it.uid }) { t ->
                                FilterChip(selected = selectedTeacherUid == t.uid, onClick = { selectedTeacherUid = t.uid }, label = { Text("${t.name} (${t.role})") })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = courses.isNotEmpty() && eligibleTeachers.isNotEmpty(),
                    onClick = {
                        onCreateBatch(selectedCourseId, batchName, timing, selectedTeacherUid)
                        showCreateBatch = false
                    }
                ) { Text("बैच बनाएँ") }
            },
            dismissButton = { TextButton(onClick = { showCreateBatch = false }) { Text("रद्द करें") } }
        )
    }

    if (showEnrollStudent) {
        val students = state.liveUsers.filter { it.role == "STUDENT" && it.status == "ACTIVE" }
        val batches = state.liveBatches
        var selectedStudentUid by remember { mutableStateOf(students.firstOrNull()?.uid ?: "") }
        var selectedBatchId by remember { mutableStateOf(batches.firstOrNull()?.id ?: "") }
        AlertDialog(
            onDismissRequest = { showEnrollStudent = false },
            title = { Text("विद्यार्थी को बैच में जोड़ें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (students.isEmpty() || batches.isEmpty()) {
                        Text("नामांकन के लिए कम से कम एक सक्रिय Student और एक Batch होना आवश्यक है।", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("विद्यार्थी चुनें:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(students, key = { it.uid }) { s ->
                                FilterChip(selected = selectedStudentUid == s.uid, onClick = { selectedStudentUid = s.uid }, label = { Text(s.name) })
                            }
                        }
                        Text("बैच चुनें:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(batches, key = { it.id }) { b ->
                                FilterChip(selected = selectedBatchId == b.id, onClick = { selectedBatchId = b.id }, label = { Text(b.name) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = students.isNotEmpty() && batches.isNotEmpty(),
                    onClick = {
                        onEnrollStudent(selectedStudentUid, selectedBatchId)
                        showEnrollStudent = false
                    }
                ) { Text("नामांकित करें") }
            },
            dismissButton = { TextButton(onClick = { showEnrollStudent = false }) { Text("रद्द करें") } }
        )
    }
}

@Composable
fun AdminTeachersScreen(
    state: AppUiState,
    onApproveTeacher: (String) -> Unit,
    onRejectTeacher: (String) -> Unit = {},
    onToggleSuspend: (String) -> Unit
) {
    val teachers = state.users.filter { it.role == UserRole.TEACHER }
    var confirmTarget by remember { mutableStateOf<UserAccount?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "शिक्षक प्रबंधन (Teachers)",
                subtitle = if (state.isLiveBackend) "कुल ${teachers.size} शिक्षक • Server RBAC सक्रिय" else "कुल ${teachers.size} शिक्षक"
            )
        }
        if (teachers.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.SupervisedUserCircle,
                    title = "कोई शिक्षक खाता नहीं मिला",
                    message = "नए शिक्षक Google से पंजीकरण करने के बाद यहाँ Pending Approval में दिखेंगे।"
                )
            }
        }
        items(teachers, key = { it.id }) { t ->
            val statusColors = when (t.status) {
                AccountStatus.ACTIVE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                AccountStatus.PENDING_APPROVAL -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                AccountStatus.SUSPENDED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium)
                            Text("${t.id} • ${t.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusChip(t.status.label, statusColors.first, statusColors.second, leadingDot = true)
                    }
                    Text(
                        text = "विषय: ${t.specialization.ifBlank { "General" }} • Assigned Batches: ${t.assignedBatchIds.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (t.status == AccountStatus.PENDING_APPROVAL) {
                            Button(onClick = { onApproveTeacher(t.id) }) { Text("स्वीकृत करें (Approve)") }
                            OutlinedButton(onClick = { onRejectTeacher(t.id) }) { Text("अस्वीकृत") }
                        } else {
                            OutlinedButton(onClick = { confirmTarget = t }) {
                                Text(if (t.status == AccountStatus.SUSPENDED) "पुनः सक्रिय करें" else "निलंबित करें")
                            }
                        }
                    }
                }
            }
        }
    }

    confirmTarget?.let { target ->
        ConfirmationDialog(
            title = "खाता स्थिति बदलें?",
            message = "${target.name} (${target.id}) की खाता स्थिति सर्वर डेटाबेस में बदली जाएगी।",
            onConfirm = {
                onToggleSuspend(target.id)
                confirmTarget = null
            },
            onDismiss = { confirmTarget = null }
        )
    }
}

@Composable
fun AdminStudentsScreen(
    state: AppUiState,
    onToggleSuspend: (String) -> Unit
) {
    val students = state.users.filter { it.role == UserRole.STUDENT }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "विद्यार्थी प्रबंधन (Students)",
                subtitle = "प्रत्येक विद्यार्थी केवल अपने Enrolled बैच देख सकता है"
            )
        }
        if (students.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.School,
                    title = "कोई विद्यार्थी खाता नहीं",
                    message = "छात्र पंजीकरण के बाद यहाँ सूची में दिखेंगे।"
                )
            }
        }
        items(students, key = { it.id }) { s ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(s.name.take(1), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${s.name} (${s.id})", style = MaterialTheme.typography.titleSmall)
                        Text("${s.enrolledBatchIds.size} Batch • ${s.status.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(s.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onToggleSuspend(s.id) }) {
                        Text(if (s.status == AccountStatus.SUSPENDED) "Activate" else "Suspend")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAnalyticsScreen(state: AppUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoModeBanner(
                if (state.isLiveBackend)
                    "Live Database रिपोर्ट और एडमिन ऑडिट लॉग (Append-only Security Logs)।"
                else
                    "Analytics Preview • वास्तविक Database रिपोर्ट Part 2 के बाद स्वतः सिंक होंगी।"
            )
        }
        item {
            SectionHeader(title = "लाइव प्लेटफ़ॉर्म गणना")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Courses", state.courses.size.toString(), "${state.batches.size} Batches", Icons.Filled.MenuBook, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                StatCard("Contents", state.studyMaterials.size.toString(), "${state.doubts.size} Doubts", Icons.Filled.PictureAsPdf, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
            }
        }
        if (state.isLiveBackend) {
            item {
                SectionHeader(title = "ऑडिट लॉग (Audit Logs)", subtitle = "सभी महत्वपूर्ण Admin/Teacher कार्रवाइयों का सुरक्षित रिकॉर्ड")
            }
            if (state.liveAuditLogs.isEmpty()) {
                item {
                    EmptyStateView(Icons.Filled.History, "कोई ऑडिट लॉग नहीं", "Admin कार्य करते ही यहाँ रिकॉर्ड दिखेंगे।")
                }
            } else {
                items(state.liveAuditLogs, key = { it.id }) { log ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusChip(log.action, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(log.actorRole, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text("Target: ${log.targetType} • ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMediaLibraryScreen(state: AppUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoModeBanner("Media Metadata Library • बड़ी वीडियो/PDF फ़ाइलों का Binary Upload Firebase Storage इंटीग्रेशन (Pending) के बाद जुड़ेगा।")
        }
        if (state.mediaAssets.isEmpty()) {
            item {
                EmptyStateView(Icons.Filled.PermMedia, "कोई मीडिया आइटम नहीं", "शिक्षक सामग्री जोड़ते ही मेटाडेटा यहाँ दिखेगा।")
            }
        }
        items(state.mediaAssets, key = { it.id }) { asset ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (asset.fileType == "RECORDED" || asset.fileType == "LIVE") Icons.Filled.VideoFile else Icons.Filled.PictureAsPdf,
                            contentDescription = asset.fileType,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(asset.fileName, style = MaterialTheme.typography.titleSmall)
                        Text("${asset.batchName} • ${asset.courseName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${asset.uploadedBy} • ${asset.date}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusChip(
                        label = asset.status,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationCompactCard(
    notif: AppNotification,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (!notif.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (notif.category) {
                    NotificationCategory.LIVE -> Icons.Filled.LiveTv
                    NotificationCategory.MATERIAL -> Icons.Filled.PictureAsPdf
                    NotificationCategory.TEST -> Icons.Filled.Quiz
                    NotificationCategory.ASSIGNMENT -> Icons.Filled.Assignment
                    NotificationCategory.NOTICE -> Icons.Filled.Campaign
                    NotificationCategory.DOUBT -> Icons.Filled.QuestionAnswer
                },
                contentDescription = notif.category.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.Medium)
                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${notif.category.label} • ${notif.timeAgo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (!notif.isRead) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
            }
        }
    }
}
