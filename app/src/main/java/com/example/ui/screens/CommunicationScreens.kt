package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun NoticesScreen(
    state: AppUiState,
    user: UserAccount,
    onPublishNotice: (String, String, NoticePriority, String?) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("सूचना पट्ट (Notices)", style = MaterialTheme.typography.titleLarge)
                    Text("लक्षित बैच व प्लेटफ़ॉर्म घोषणाएँ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (user.role == UserRole.ADMIN || user.role == UserRole.TEACHER) {
                    Button(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("नई सूचना")
                    }
                }
            }
        }
        items(state.visibleNotices, key = { it.id }) { notice ->
            val colors = when (notice.priority) {
                NoticePriority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                NoticePriority.EXAM -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                NoticePriority.NORMAL -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(notice.priority.label, colors.first, colors.second)
                        Text(notice.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(notice.title, style = MaterialTheme.typography.titleMedium)
                    Text(notice.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("लक्षित: ${notice.targetAudience} • ${notice.createdBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var batchId by remember { mutableStateOf<String?>(if (user.role == UserRole.TEACHER) state.visibleBatches.firstOrNull()?.id else null) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("नई सूचना प्रकाशित करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("शीर्षक") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("विवरण") }, modifier = Modifier.fillMaxWidth())
                    Text("किसे भेजें:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (user.role == UserRole.ADMIN) {
                            item {
                                FilterChip(selected = batchId == null, onClick = { batchId = null }, label = { Text("Entire Platform") })
                            }
                        }
                        items(state.visibleBatches, key = { it.id }) { b ->
                            FilterChip(selected = batchId == b.id, onClick = { batchId = b.id }, label = { Text(b.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPublishNotice(title, desc, NoticePriority.NORMAL, batchId)
                    showCreateDialog = false
                }) { Text("प्रकाशित करें") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("रद्द करें") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    state: AppUiState,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    var selectedCat by remember { mutableStateOf<NotificationCategory?>(null) }
    val list = state.visibleNotifications.filter { selectedCat == null || it.category == selectedCat }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("नोटिफिकेशन केंद्र", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onMarkAllRead) { Text("सभी पढ़ें") }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("सभी") })
                }
                items(NotificationCategory.entries) { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.label) })
                }
            }
        }
        items(list, key = { it.id }) { notif ->
            NotificationCompactCard(notif) {
                onMarkRead(notif.id)
                onNavigate(notif.targetDestination)
            }
        }
        if (list.isEmpty()) {
            item {
                EmptyStateView(Icons.Filled.NotificationsNone, "कोई नोटिफिकेशन नहीं", "इस श्रेणी में अभी कोई नया संदेश नहीं है।")
            }
        }
    }
}

@Composable
fun CalendarScreen(state: AppUiState) {
    var mode by remember { mutableStateOf("सप्ताह (Week)") }
    val combinedEvents = remember(state.liveClasses, state.assignments, state.calendarEvents, mode) {
        val fromLive = state.visibleLiveClasses.map {
            CalendarEvent(
                id = "cal_live_${it.id}",
                dayLabel = "Live",
                title = it.title,
                subtitle = "${it.subject} • ${it.batchName}",
                time = it.scheduleTime,
                type = NotificationCategory.LIVE
            )
        }
        val fromAsg = state.visibleAssignments.map {
            CalendarEvent(
                id = "cal_asg_${it.id}",
                dayLabel = "Due",
                title = it.title,
                subtitle = "${it.subject} • ${it.totalMarks} अंक",
                time = it.deadline,
                type = NotificationCategory.ASSIGNMENT
            )
        }
        val all = fromLive + fromAsg + state.calendarEvents
        when (mode) {
            "दिन (Day)" -> all.take(4)
            "माह (Month)" -> all
            else -> all.take(8)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "अध्ययन कैलेंडर एवं समय-सारणी",
                subtitle = "आगामी लाइव क्लास, असाइनमेंट और टेस्ट तिथियाँ"
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("दिन (Day)", "सप्ताह (Week)", "माह (Month)")) { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m) }
                    )
                }
            }
        }
        items(combinedEvents, key = { it.id }) { ev ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = ev.dayLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${ev.time} • ${ev.type.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultsScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val q = state.searchQuery.trim().lowercase()
    val matchedCourses = state.visibleCourses.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    val matchedBatches = state.visibleBatches.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.courseName.lowercase().contains(q) }
    val matchedNotes = state.visibleMaterials.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.subject.lowercase().contains(q) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                label = { Text("कोर्स, बैच, नोट्स या विषय खोजें...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Filled.Close, "Clear search") }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
            Text(
                text = "सुरक्षा: खोज परिणाम केवल आपके अधिकृत बैचों से दिखाए जाते हैं।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (matchedCourses.isNotEmpty()) {
            item { SectionHeader(title = "कोर्स (${matchedCourses.size})") }
            items(matchedCourses, key = { it.id }) { c ->
                CourseCard(course = c, onClick = { onNavigate(NavDestination.CourseDetail(c.id)) })
            }
        }
        if (matchedBatches.isNotEmpty()) {
            item { SectionHeader(title = "बैच (${matchedBatches.size})") }
            items(matchedBatches, key = { it.id }) { b ->
                BatchCard(batch = b, onClick = { onNavigate(NavDestination.BatchDetail(b.id)) })
            }
        }
        if (matchedNotes.isNotEmpty()) {
            item { SectionHeader(title = "नोट्स एवं PDF (${matchedNotes.size})") }
            items(matchedNotes, key = { it.id }) { n ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(NavDestination.NotesPdfs) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text("${n.subject} • ${n.type.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (matchedCourses.isEmpty() && matchedBatches.isEmpty() && matchedNotes.isEmpty()) {
            item {
                EmptyStateView(Icons.Filled.SearchOff, "कोई परिणाम नहीं मिला", "'${state.searchQuery}' के लिए कोई अधिकृत सामग्री नहीं मिली।")
            }
        }
    }
}
