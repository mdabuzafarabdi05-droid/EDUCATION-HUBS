package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun StudentDashboardScreen(
    state: AppUiState,
    user: UserAccount,
    onNavigate: (NavDestination) -> Unit,
    onStartTest: (String) -> Unit
) {
    val liveNow = state.visibleLiveClasses.firstOrNull { it.status == LiveStatus.LIVE_NOW }
    val continueLec = state.visibleRecordings.firstOrNull()
    val pendingAsg = state.visibleAssignments.count { it.status == AssignmentStatus.PENDING }
    val upcomingTests = state.visibleTests.filter { it.status != TestStatus.COMPLETED }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encouraging Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(
                            label = "BSEB CLASS 10 • ${user.id}",
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        StatusChip(
                            label = if (state.isLiveBackend) "Live Cloud" else "Demo Mode",
                            containerColor = if (state.isLiveBackend) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (state.isLiveBackend) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            leadingDot = state.isLiveBackend
                        )
                    }
                    Text(
                        text = "शाबाश ${user.name}! आज कुछ नया सीखें ✨",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "किताब वही • समझ आसान • अभ्यास मजबूत • Test स्मार्ट",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { 0.68f },
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = "68% पूरा",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        // LIVE NOW Alert Card
        if (liveNow != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_live_now_card")
                        .clickable { onNavigate(NavDestination.LiveClasses) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.LiveTv, contentDescription = "Live class", tint = MaterialTheme.colorScheme.onError)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            StatusChip(
                                label = "LIVE NOW • ${liveNow.viewersCount} छात्र",
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                leadingDot = true
                            )
                            Text(liveNow.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text("${liveNow.subject} • ${liveNow.teacherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f))
                        }
                        Button(
                            onClick = { onNavigate(NavDestination.LiveClasses) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Join")
                        }
                    }
                }
            }
        }

        // Quick Student Stats
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    title = "Enrolled Batches",
                    value = state.visibleBatches.size.toString(),
                    subtitle = "${state.visibleCourses.size} Courses",
                    icon = Icons.Filled.Groups,
                    tint = MaterialTheme.colorScheme.primary,
                    containerTint = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(NavDestination.Batches) }
                )
                StatCard(
                    title = "Attendance",
                    value = "${user.attendancePercent}%",
                    subtitle = "$pendingAsg pending homework",
                    icon = Icons.Filled.EventAvailable,
                    tint = MaterialTheme.colorScheme.tertiary,
                    containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(NavDestination.Progress) }
                )
            }
        }

        // Quick Access Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { QuickActionChip("Notes & PDF", Icons.Filled.PictureAsPdf, { onNavigate(NavDestination.NotesPdfs) }) }
                item { QuickActionChip("Practice MCQ", Icons.Filled.Quiz, { onNavigate(NavDestination.Tests) }) }
                item { QuickActionChip("Ask Doubt", Icons.Filled.LiveHelp, { onNavigate(NavDestination.Doubts) }) }
                item { QuickActionChip("Assignments", Icons.Filled.Assignment, { onNavigate(NavDestination.Assignments) }) }
                item { QuickActionChip("Calendar", Icons.Filled.CalendarMonth, { onNavigate(NavDestination.Calendar) }) }
            }
        }

        // Continue Learning Card
        if (continueLec != null) {
            item {
                SectionHeader(
                    title = "पढ़ाई जारी रखें (Continue Learning)",
                    actionLabel = "सभी वीडियो",
                    onAction = { onNavigate(NavDestination.RecordedClasses) }
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(NavDestination.RecordedClasses) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_course_maths),
                            contentDescription = continueLec.title,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(continueLec.subject, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(continueLec.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { continueLec.watchedPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text("${continueLec.watchedPercent}% देखा गया • ${continueLec.duration}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // My Courses
        item {
            SectionHeader(
                title = "मेरे कोर्स (My Courses)",
                subtitle = "केवल आपके Enrolled बैच से जुड़े कोर्स",
                actionLabel = "सभी देखें",
                onAction = { onNavigate(NavDestination.Courses) }
            )
        }
        items(state.visibleCourses, key = { it.id }) { course ->
            CourseCard(course = course, onClick = { onNavigate(NavDestination.CourseDetail(course.id)) })
        }

        // Upcoming Tests
        if (upcomingTests.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "आगामी एवं उपलब्ध टेस्ट",
                    actionLabel = "सभी टेस्ट",
                    onAction = { onNavigate(NavDestination.Tests) }
                )
            }
            items(upcomingTests.take(2), key = { it.id }) { test ->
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
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            StatusChip(
                                label = "${test.category} • ${test.subject}",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(test.title, style = MaterialTheme.typography.titleSmall)
                            Text("${test.durationMin} मिनट • ${test.totalMarks} अंक", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = {
                            onNavigate(NavDestination.Tests)
                            if (test.questions.isNotEmpty()) onStartTest(test.id)
                        }) {
                            Text("शुरू करें")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentProgressScreen(state: AppUiState, user: UserAccount) {
    val attendancePct = if (state.liveAttendance.isNotEmpty()) {
        val presentCount = state.liveAttendance.count { it.status == "PRESENT" || it.status == "LATE" }
        (presentCount * 100) / state.liveAttendance.size
    } else user.attendancePercent
    val watchedCount = state.liveWatchHistory.count { it.watchedPercent >= 10L }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "मेरी प्रगति रिपोर्ट",
                subtitle = "बिहार बोर्ड कक्षा 10 • लगातार अभ्यास से 90%+ संभव है!"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Attendance", "$attendancePct%", "${state.liveAttendance.size} दर्ज सत्र", Icons.Filled.EventAvailable, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                StatCard("Tests & Videos", state.visibleTests.count { it.status == TestStatus.COMPLETED }.toString(), "$watchedCount वीडियो देखे", Icons.Filled.Quiz, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("विषयवार प्रगति (Syllabus)", style = MaterialTheme.typography.titleMedium)
                    state.subjects.forEach { sub ->
                        val ratio = sub.completedChapters.toFloat() / sub.chaptersCount.toFloat()
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${sub.hindiName} (${sub.name})", style = MaterialTheme.typography.bodyMedium)
                                Text("${sub.completedChapters}/${sub.chaptersCount}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }
        item {
            FormulaHighlightCard(
                definition = "त्वरित रिवीजन टिप: हर दिन कम से कम 10 वस्तुनिष्ठ (MCQ) प्रश्न हल करें और कमजोर अध्यायों के सूत्र कॉपी में लिखें।",
                formula = "दैनिक लक्ष्य: 1 Live Class + 1 Formula Sheet + 10 MCQ"
            )
        }
    }
}

@Composable
fun StudentPracticeScreen(
    state: AppUiState,
    onNavigate: (NavDestination) -> Unit,
    onStartTest: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "दैनिक अभ्यास केंद्र (Practice)",
                subtitle = "बिहार बोर्ड कक्षा 10 के महत्वपूर्ण प्रश्न एवं सूत्र"
            )
        }
        item {
            FormulaHighlightCard(
                definition = "अभ्यास का मंत्र: प्रश्न को पहले दो बार ध्यान से पढ़ें, फिर सही सूत्र चुनें और अंत में उत्तर की जाँच करें।",
                formula = "D = b² - 4ac  |  1/f = 1/v + 1/u  |  sin²θ + cos²θ = 1"
            )
        }
        items(state.visibleTests.filter { it.questions.isNotEmpty() }, key = { it.id }) { quiz ->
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(quiz.title, style = MaterialTheme.typography.titleMedium)
                        Text("${quiz.questions.size} प्रश्न • ${quiz.durationMin} मिनट", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = {
                        onNavigate(NavDestination.Tests)
                        onStartTest(quiz.id)
                    }) {
                        Text("अभ्यास करें")
                    }
                }
            }
        }
    }
}
