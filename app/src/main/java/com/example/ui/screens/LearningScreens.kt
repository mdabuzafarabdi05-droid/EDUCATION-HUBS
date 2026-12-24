package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun LiveClassesScreen(
    state: AppUiState,
    user: UserAccount,
    onToggleTeacherLive: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCam: () -> Unit,
    onSelectLive: (String?) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val activeLive = state.visibleLiveClasses.firstOrNull { it.id == state.selectedLiveClassId }
        ?: state.visibleLiveClasses.firstOrNull { it.status == LiveStatus.LIVE_NOW }

    var dvrSlider by remember { mutableFloatStateOf(1f) }
    var isPaused by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoModeBanner("Live Streaming UI Preview • वास्तविक HLS/WebRTC लाइव स्ट्रीम व DVR विंडो Part 6 में जुड़ेंगी।")
        }

        // Teacher / Admin Live Studio Preview
        if (user.role == UserRole.TEACHER || user.role == UserRole.ADMIN) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Teacher Live Studio (Preview)", style = MaterialTheme.typography.titleLarge)
                            StatusChip(
                                label = if (state.teacherLiveActive) "PREVIEW ON" else "OFFLINE",
                                containerColor = if (state.teacherLiveActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (state.teacherLiveActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingDot = state.teacherLiveActive
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.inverseSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (state.teacherCamOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                    contentDescription = "Camera preview",
                                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    if (state.teacherLiveActive) "Live Studio Preview सक्रिय (वास्तविक स्ट्रीम Pending)"
                                    else "कैमरा व माइक प्रीव्यू मोड",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(onClick = onToggleMic, modifier = Modifier.size(48.dp)) {
                                Icon(if (state.teacherMicOn) Icons.Filled.Mic else Icons.Filled.MicOff, "Toggle Mic")
                            }
                            FilledTonalIconButton(onClick = onToggleCam, modifier = Modifier.size(48.dp)) {
                                Icon(if (state.teacherCamOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff, "Toggle Camera")
                            }
                            Button(
                                onClick = onToggleTeacherLive,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("teacher_live_toggle_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.teacherLiveActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(if (state.teacherLiveActive) "End Live Preview" else "Start Live Preview")
                            }
                        }
                    }
                }
            }
        } else if (activeLive != null) {
            // Student Live Player Preview with DVR Controls
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.inverseSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                StatusChip(
                                    label = if (dvrSlider >= 0.98f && !isPaused) "LIVE • Demo Player" else "DVR REWIND",
                                    containerColor = if (dvrSlider >= 0.98f && !isPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White,
                                    leadingDot = true
                                )
                                Text(
                                    activeLive.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.inverseOnSurface
                                )
                                Text(
                                    "${activeLive.teacherName} • DVR सीमा: ${activeLive.dvrWindowMin} मिनट (Demo)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                        // DVR Scrubber
                        Slider(
                            value = dvrSlider,
                            onValueChange = { dvrSlider = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { dvrSlider = (dvrSlider - 0.15f).coerceAtLeast(0f) }) {
                                    Icon(Icons.Filled.Replay10, contentDescription = "Rewind DVR")
                                }
                                IconButton(onClick = { isPaused = !isPaused }) {
                                    Icon(if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause, contentDescription = "Pause or play")
                                }
                            }
                            TextButton(onClick = {
                                dvrSlider = 1f
                                isPaused = false
                                onShowMessage("Live स्थिति पर लौट गए (Demo Player)।", false)
                            }) {
                                Text("● GO LIVE")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "सभी निर्धारित लाइव कक्षाएँ",
                subtitle = "केवल आपके अधिकृत बैच की कक्षाएँ दिख रही हैं"
            )
        }
        items(state.visibleLiveClasses, key = { it.id }) { lc ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelectLive(lc.id) },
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
                        StatusChip(
                            label = if (lc.status == LiveStatus.LIVE_NOW) "LIVE NOW • ${lc.viewersCount} छात्र" else lc.scheduleTime,
                            containerColor = if (lc.status == LiveStatus.LIVE_NOW) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (lc.status == LiveStatus.LIVE_NOW) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            leadingDot = lc.status == LiveStatus.LIVE_NOW
                        )
                        Text(lc.title, style = MaterialTheme.typography.titleMedium)
                        Text("${lc.subject} • ${lc.batchName} • ${lc.teacherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.PlayCircle, contentDescription = "Open class preview", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

@Composable
fun RecordedClassesScreen(
    state: AppUiState,
    onShowMessage: (String, Boolean) -> Unit,
    onSaveWatchProgress: ((contentId: String, title: String, positionSec: Long, watchedPercent: Long) -> Unit)? = null
) {
    var selectedLec by remember { mutableStateOf<RecordedLecture?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "रिकॉर्डेड क्लास लाइब्रेरी",
                subtitle = "छूटी हुई क्लास को कभी भी दोबारा देखें और मुख्य सूत्र समझें"
            )
        }
        items(state.visibleRecordings, key = { it.id }) { rec ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                onClick = { selectedLec = rec },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(
                            label = "${rec.subject} • ${rec.duration}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (rec.resourceUrl.isNotBlank()) {
                            StatusChip(
                                label = "वीडियो तैयार ▶",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                leadingDot = true
                            )
                        } else if (rec.hasAiSummary) {
                            StatusChip(
                                label = "AI Notes",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Text(rec.title, style = MaterialTheme.typography.titleMedium)
                    Text("${rec.chapter} • ${rec.teacherName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { rec.watchedPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${rec.watchedPercent}% पूरा", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(rec.uploadDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    selectedLec?.let { lec ->
        var pct by remember(lec.id) { mutableFloatStateOf(lec.watchedPercent / 100f) }
        AlertDialog(
            onDismissRequest = { selectedLec = null },
            title = { Text(lec.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${lec.subject} • ${lec.chapter} (${lec.duration})", style = MaterialTheme.typography.bodySmall)
                    EmbeddedVideoPlayer(
                        resourceUrl = lec.resourceUrl,
                        title = lec.title,
                        height = 190.dp,
                        onProgressChange = { posSec, percent ->
                            pct = percent / 100f
                            onSaveWatchProgress?.invoke(lec.id, lec.title, posSec, percent)
                        }
                    )
                    FormulaHighlightCard(
                        definition = "मुख्य सीख (Key Takeaway):",
                        formula = lec.keyTakeaway
                    )
                    Text("प्रगति सहेजें (Resume Position): ${(pct * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(value = pct, onValueChange = { pct = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val savedPct = (pct * 100).toLong().coerceIn(0L, 100L)
                    if (onSaveWatchProgress != null) {
                        onSaveWatchProgress(lec.id, lec.title, savedPct * 27L, savedPct)
                    } else {
                        onShowMessage("Resume Position सहेजा गया ($savedPct%)।", false)
                    }
                    selectedLec = null
                }) { Text("प्रगति सहेजें") }
            },
            dismissButton = {
                TextButton(onClick = { selectedLec = null }) { Text("बंद करें") }
            }
        )
    }
}

@Composable
fun StudyMaterialsScreen(
    state: AppUiState,
    onlyPdfs: Boolean,
    onToggleBookmark: (String) -> Unit
) {
    var filterType by remember { mutableStateOf<MaterialType?>(if (onlyPdfs) MaterialType.PDF else null) }
    var readerItem by remember { mutableStateOf<StudyMaterial?>(null) }

    val itemsList = state.visibleMaterials.filter { filterType == null || it.type == filterType }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = if (onlyPdfs) "नोट्स एवं PDF केंद्र" else "अध्ययन सामग्री (Study Material)",
                subtitle = "महत्वपूर्ण परिभाषाएँ, सूत्र शीट व पिछले वर्ष के प्रश्न"
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("सभी") }
                    )
                }
                items(listOf(MaterialType.FORMULA_SHEET, MaterialType.NOTES, MaterialType.PDF, MaterialType.PYQ, MaterialType.AI_SUMMARY)) { type ->
                    FilterChip(
                        selected = filterType == type,
                        onClick = { filterType = type },
                        label = { Text(type.label) }
                    )
                }
            }
        }
        if (itemsList.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.PictureAsPdf,
                    title = "इस श्रेणी में सामग्री नहीं मिली",
                    message = "दूसरा फ़िल्टर चुनें या 'सभी' पर टैप करें।",
                    actionLabel = "सभी दिखाएँ",
                    onAction = { filterType = null }
                )
            }
        } else {
            items(itemsList, key = { it.id }) { mat ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { readerItem = mat },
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
                            StatusChip(
                                label = "${mat.type.label} • ${mat.sizeLabel}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            IconButton(onClick = { onToggleBookmark(mat.id) }) {
                                Icon(
                                    imageVector = if (mat.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Bookmark material",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Text(mat.title, style = MaterialTheme.typography.titleMedium)
                        Text("${mat.subject} • ${mat.chapter} • ${mat.pages} पेज (${mat.version})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FormulaHighlightCard(mat.definitionHighlight, mat.formulaHighlight)
                    }
                }
            }
        }
    }

    readerItem?.let { mat ->
        AlertDialog(
            onDismissRequest = { readerItem = null },
            title = { Text(mat.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${mat.subject} • ${mat.chapter} • ${mat.uploadedBy}", style = MaterialTheme.typography.bodySmall)
                    FormulaHighlightCard(mat.definitionHighlight, mat.formulaHighlight)
                    Text("Demo PDF Reader Preview: वास्तविक A4 PDF डाउनलोड व ज़ूम व्यूअर Part 10 में जुड़ेगा।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { readerItem = null }) { Text("बंद करें") }
            }
        )
    }
}

@Composable
fun SubjectsScreen(state: AppUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "बिहार बोर्ड कक्षा 10 — विषय सूची",
                subtitle = "प्रत्येक विषय के अध्याय और प्रगति देखें"
            )
        }
        items(state.subjects, key = { it.id }) { sub ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${sub.hindiName} (${sub.name})", style = MaterialTheme.typography.titleMedium)
                        Text("${sub.completedChapters}/${sub.chaptersCount}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { sub.completedChapters.toFloat() / sub.chaptersCount.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = "प्रमुख अध्याय: ${sub.keyChapters.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
