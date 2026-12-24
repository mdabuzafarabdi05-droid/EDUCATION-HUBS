package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun CoursesListScreen(
    state: AppUiState,
    onOpenCourse: (String) -> Unit
) {
    val courses = state.visibleCourses
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "कोर्स सूची (Courses)",
                subtitle = "कोर्स मुख्य शिक्षण कार्यक्रम है — हर कोर्स में अलग-अलग बैच होते हैं"
            )
        }
        if (courses.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.MenuBook,
                    title = "कोई कोर्स उपलब्ध नहीं",
                    message = "अभी आपको किसी कोर्स में नामांकित (Enroll) नहीं किया गया है।"
                )
            }
        } else {
            items(courses, key = { it.id }) { course ->
                CourseCard(course = course, onClick = { onOpenCourse(course.id) })
            }
        }
    }
}

@Composable
fun CourseDetailWorkspace(
    state: AppUiState,
    courseId: String,
    onOpenBatch: (String) -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val course = state.courses.firstOrNull { it.id == courseId }
    if (course == null) {
        EmptyStateView(Icons.Filled.ErrorOutline, "कोर्स नहीं मिला", "कृपया वापस जाकर दूसरा कोर्स चुनें।")
        return
    }
    // Strictly show only allowed batches inside this course
    val batchesInCourse = state.visibleBatches.filter { it.courseId == course.id }
    val tabs = listOf("Overview", "Batches", "Subjects", "Teachers")
    var activeTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = course.imageRes),
                        contentDescription = course.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(
                            label = "${course.board} • ${course.className} • ${course.status.label}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(course.name, style = MaterialTheme.typography.headlineSmall)
                        Text(course.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) }
                    )
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Batches", batchesInCourse.size.toString(), "Isolated workspaces", Icons.Filled.Groups, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        StatCard("Students", course.totalStudents.toString(), "Total enrolled", Icons.Filled.School, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                    }
                }
                item {
                    SectionHeader(title = "त्वरित लिंक")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionChip("Live Classes", Icons.Filled.LiveTv, { onNavigate(NavDestination.LiveClasses) }, Modifier.weight(1f))
                        QuickActionChip("Notes & PDF", Icons.Filled.PictureAsPdf, { onNavigate(NavDestination.NotesPdfs) }, Modifier.weight(1f))
                    }
                }
                item {
                    FormulaHighlightCard(
                        definition = "Hierarchy: Bihar Board → Class 10 → ${course.name} → Batches।",
                        formula = "Course और Batch अलग-अलग हैं ताकि हर Batch का डेटा सुरक्षित व अलग रहे।"
                    )
                }
            }
            1 -> {
                if (batchesInCourse.isEmpty()) {
                    item {
                        EmptyStateView(Icons.Filled.Groups, "इस कोर्स में कोई बैच नहीं", "आपके खाते के लिए अभी कोई बैच निर्धारित नहीं है।")
                    }
                } else {
                    items(batchesInCourse, key = { it.id }) { b ->
                        BatchCard(batch = b, onClick = { onOpenBatch(b.id) })
                    }
                }
            }
            2 -> {
                items(course.subjects) { subject ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(subject, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            3 -> {
                items(course.assignedTeachers) { teacherName ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(teacherName, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatchesListScreen(
    state: AppUiState,
    onOpenBatch: (String) -> Unit
) {
    val batches = state.visibleBatches
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "बैच सूची (Batches)",
                subtitle = "हर बैच की अपनी अलग Live Class, Notes, Tests, Doubts व Notices होती हैं"
            )
        }
        if (batches.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.Groups,
                    title = "कोई बैच नहीं मिला",
                    message = "आपको अभी किसी बैच में जोड़ा नहीं गया है।"
                )
            }
        } else {
            items(batches, key = { it.id }) { batch ->
                BatchCard(batch = batch, onClick = { onOpenBatch(batch.id) })
            }
        }
    }
}

@Composable
fun BatchDetailWorkspace(
    state: AppUiState,
    batchId: String,
    onNavigate: (NavDestination) -> Unit
) {
    val batch = state.visibleBatches.firstOrNull { it.id == batchId }
    if (batch == null) {
        EmptyStateView(
            icon = Icons.Filled.Lock,
            title = "पहुँच प्रतिबंधित (Isolated Batch)",
            message = "आप केवल अपने Assigned/Enrolled बैच का Workspace देख सकते हैं।"
        )
        return
    }

    // STRICT BATCH ISOLATION: filter every module strictly to batch.id
    val batchLive = state.liveClasses.filter { it.batchId == batch.id }
    val batchRec = state.recordedClasses.filter { it.batchId == batch.id }
    val batchNotes = state.studyMaterials.filter { it.batchId == batch.id }
    val batchTests = state.tests.filter { it.batchId == batch.id }
    val batchDoubts = state.doubts.filter { it.batchId == batch.id }

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Classes (${batchLive.size + batchRec.size})", "Notes (${batchNotes.size})", "Tests (${batchTests.size})", "Doubts (${batchDoubts.size})")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(
                        label = "ISOLATED BATCH WORKSPACE",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(batch.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("${batch.courseName} • ${batch.timing}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    Text("शिक्षक: ${batch.assignedTeacherName} • ${batch.totalStudents} विद्यार्थी", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        item {
            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 0.dp) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = activeTab == i, onClick = { activeTab = i }, text = { Text(title) })
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    DemoModeBanner("Data Isolation सत्यापन: यहाँ केवल '${batch.name}' की ही सामग्री दिख रही है। किसी अन्य बैच का डेटा यहाँ शामिल नहीं है।")
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Live & Rec", "${batchLive.size + batchRec.size}", "Batch lectures", Icons.Filled.VideoLibrary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        StatCard("Notes & PDF", "${batchNotes.size}", "Batch files", Icons.Filled.PictureAsPdf, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("अगली निर्धारित क्लास", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(batch.nextClassTitle, style = MaterialTheme.typography.titleMedium)
                            Text(batch.nextClassTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            1 -> {
                items(batchLive, key = { it.id }) { lc ->
                    SimpleBatchItemRow(lc.title, "LIVE • ${lc.subject} • ${lc.scheduleTime}", Icons.Filled.LiveTv) {
                        onNavigate(NavDestination.LiveClasses)
                    }
                }
                items(batchRec, key = { it.id }) { rec ->
                    SimpleBatchItemRow(rec.title, "Recorded • ${rec.duration} • ${rec.subject}", Icons.Filled.PlayCircle) {
                        onNavigate(NavDestination.RecordedClasses)
                    }
                }
                if (batchLive.isEmpty() && batchRec.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.VideoLibrary, "कोई क्लास नहीं", "इस बैच में अभी कोई लाइव या रिकॉर्डेड क्लास नहीं है।") }
                }
            }
            2 -> {
                items(batchNotes, key = { it.id }) { note ->
                    SimpleBatchItemRow(note.title, "${note.type.label} • ${note.sizeLabel}", Icons.Filled.PictureAsPdf) {
                        onNavigate(NavDestination.NotesPdfs)
                    }
                }
                if (batchNotes.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.PictureAsPdf, "कोई नोट्स नहीं", "इस बैच के नोट्स अपलोड होते ही यहाँ दिखेंगे।") }
                }
            }
            3 -> {
                items(batchTests, key = { it.id }) { test ->
                    SimpleBatchItemRow(test.title, "${test.durationMin} मिनट • ${test.totalMarks} अंक", Icons.Filled.Quiz) {
                        onNavigate(NavDestination.Tests)
                    }
                }
                if (batchTests.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.Quiz, "कोई टेस्ट नहीं", "इस बैच के लिए अभी कोई टेस्ट सक्रिय नहीं है।") }
                }
            }
            4 -> {
                items(batchDoubts, key = { it.id }) { dbt ->
                    SimpleBatchItemRow(dbt.question, "${dbt.studentName} • ${dbt.status.label}", Icons.Filled.QuestionAnswer) {
                        onNavigate(NavDestination.Doubts)
                    }
                }
                if (batchDoubts.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.QuestionAnswer, "कोई डाउट नहीं", "इस बैच में अभी कोई प्रश्न नहीं पूछा गया है।") }
                }
            }
        }
    }
}

@Composable
private fun SimpleBatchItemRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
