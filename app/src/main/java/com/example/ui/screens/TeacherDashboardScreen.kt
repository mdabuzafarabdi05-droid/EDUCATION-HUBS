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
fun TeacherDashboardScreen(
    state: AppUiState,
    user: UserAccount,
    onNavigate: (NavDestination) -> Unit
) {
    val openDoubts = state.visibleDoubts.count { it.status == DoubtStatus.OPEN }
    val pendingAsg = state.visibleAssignments.count { it.status == AssignmentStatus.SUBMITTED || it.status == AssignmentStatus.PENDING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DemoModeBanner(
                if (state.isLiveBackend)
                    "Teacher Live Panel • सर्वर द्वारा आपको केवल आपके Assigned बैच (${state.visibleBatches.size}) की अनुमति प्राप्त है।"
                else
                    "Teacher Demo Panel • आपको केवल आपके Assigned बैच (${state.visibleBatches.size}) दिखाई दे रहे हैं।"
            )
        }

        // Welcome Hero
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
                            label = "TEACHER • ${user.id}",
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "प्रणाम, ${user.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "आज ${state.visibleLiveClasses.size} निर्धारित क्लासेज़ और $openDoubts नए डाउट्स हैं।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onNavigate(NavDestination.LiveClasses) },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Filled.LiveTv, contentDescription = "Open Live Studio")
                    }
                }
            }
        }

        // Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Assigned Courses",
                        value = state.visibleCourses.size.toString(),
                        subtitle = "${state.visibleBatches.size} Active batches",
                        icon = Icons.Filled.MenuBook,
                        tint = MaterialTheme.colorScheme.primary,
                        containerTint = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.Courses) }
                    )
                    StatCard(
                        title = "Scheduled Classes",
                        value = state.visibleLiveClasses.size.toString(),
                        subtitle = "Live & upcoming",
                        icon = Icons.Filled.LiveTv,
                        tint = MaterialTheme.colorScheme.error,
                        containerTint = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.LiveClasses) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Student Doubts",
                        value = openDoubts.toString(),
                        subtitle = "Waiting reply",
                        icon = Icons.Filled.QuestionAnswer,
                        tint = MaterialTheme.colorScheme.secondary,
                        containerTint = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.Doubts) }
                    )
                    StatCard(
                        title = "Content Items",
                        value = if (state.isLiveBackend) state.liveContents.size.toString() else state.visibleRecordings.size.toString(),
                        subtitle = "$pendingAsg assignments",
                        icon = Icons.Filled.VideoLibrary,
                        tint = MaterialTheme.colorScheme.tertiary,
                        containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavDestination.UploadContent) }
                    )
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(title = "शिक्षक उपकरण (Quick Actions)")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { QuickActionChip("Manage Content", Icons.Filled.CloudUpload, { onNavigate(NavDestination.UploadContent) }) }
                item { QuickActionChip("Live Studio", Icons.Filled.Podcasts, { onNavigate(NavDestination.LiveClasses) }) }
                item { QuickActionChip("Reply Doubts", Icons.Filled.QuestionAnswer, { onNavigate(NavDestination.Doubts) }) }
                item { QuickActionChip("Publish Notice", Icons.Filled.Campaign, { onNavigate(NavDestination.Notices) }) }
                item { QuickActionChip("Schedule", Icons.Filled.CalendarMonth, { onNavigate(NavDestination.Schedule) }) }
            }
        }

        // Assigned Batches
        item {
            SectionHeader(
                title = "मेरे Assigned बैच",
                actionLabel = "सभी बैच",
                onAction = { onNavigate(NavDestination.Batches) }
            )
        }
        if (state.visibleBatches.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.Groups,
                    title = "अभी कोई बैच आवंटित नहीं है",
                    message = "Admin द्वारा आपको बैच आवंटित होते ही यहाँ दिखाई देगा।"
                )
            }
        } else {
            items(state.visibleBatches, key = { it.id }) { batch ->
                BatchCard(batch = batch, onClick = { onNavigate(NavDestination.BatchDetail(batch.id)) })
            }
        }
    }
}

@Composable
fun TeacherUploadScreen(
    state: AppUiState,
    onCreateContent: (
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
        resourceUrl: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateStatus: (contentId: String, newStatus: String) -> Unit = { _, _ -> },
    onUpdateResourceUrl: (contentId: String, resourceUrl: String) -> Unit = { _, _ -> }
) {
    val allowedBatches = state.visibleBatches
    var selectedBatchId by remember(allowedBatches) { mutableStateOf(allowedBatches.firstOrNull()?.id ?: "") }
    var subject by remember { mutableStateOf("गणित") }
    var chapter by remember { mutableStateOf("अध्याय 4: द्विघात समीकरण") }
    var topic by remember { mutableStateOf("मूलों की प्रकृति") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var definitionText by remember { mutableStateOf("") }
    var formulaText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("NOTES") }
    var selectedStatus by remember { mutableStateOf("DRAFT") }
    var resourceUrl by remember { mutableStateOf("") }
    var linkEditTarget by remember { mutableStateOf<com.example.data.FsContentItem?>(null) }
    val parsedUrl = remember(resourceUrl) { com.example.data.VideoUrlHelper.parse(resourceUrl) }

    val types = listOf("LIVE" to "Live Class", "RECORDED" to "Recorded Video", "NOTES" to "Notes", "PDF" to "PDF", "FORMULA_SHEET" to "Formula Sheet", "PYQ" to "PYQ")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DemoModeBanner("यहाँ से अपलोड की गई सामग्री आपके बैच (Recorded Classes / Notes) में जाती है। सार्वजनिक चैनल पर वीडियो/Shorts डालने के लिए ऊपर (+) बटन या Creator Studio का उपयोग करें। YouTube या HTTPS MP4/HLS लिंक डालकर वीडियो तुरंत चलाएँ!")
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("नई अध्ययन सामग्री जोड़ें", style = MaterialTheme.typography.titleLarge)

                    if (allowedBatches.isEmpty()) {
                        Text("सामग्री जोड़ने के लिए पहले Admin द्वारा आपको एक बैच आवंटित होना आवश्यक है।", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("1. बैच चुनें (Server Isolation लागू):", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allowedBatches, key = { it.id }) { b ->
                                FilterChip(
                                    selected = selectedBatchId == b.id,
                                    onClick = { selectedBatchId = b.id },
                                    label = { Text(b.name, maxLines = 1) }
                                )
                            }
                        }

                        Text("2. सामग्री का प्रकार:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(types) { (code, lbl) ->
                                FilterChip(
                                    selected = selectedType == code,
                                    onClick = { selectedType = code },
                                    label = { Text(lbl) }
                                )
                            }
                        }

                        Text("3. स्थिति (Visibility):", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedStatus == "DRAFT", onClick = { selectedStatus = "DRAFT" }, label = { Text("Draft (केवल शिक्षक)") })
                            FilterChip(selected = selectedStatus == "PUBLISHED", onClick = { selectedStatus = "PUBLISHED" }, label = { Text("Published (छात्र देखें)") })
                        }

                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("विषय (Subject)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("अध्याय (Chapter)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("टॉपिक (Topic)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("शीर्षक (Title)") },
                            placeholder = { Text("जैसे: त्रिकोणमिति महत्वपूर्ण सूत्र शीट") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("upload_title_input")
                        )
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("संक्षिप्त विवरण") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = definitionText, onValueChange = { definitionText = it }, label = { Text("मुख्य परिभाषा (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = formulaText, onValueChange = { formulaText = it }, label = { Text("महत्वपूर्ण सूत्र (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth())

                        if (selectedType == "LIVE" || selectedType == "RECORDED") {
                            OutlinedTextField(
                                value = resourceUrl,
                                onValueChange = { resourceUrl = it },
                                label = {
                                    Text(
                                        if (selectedType == "LIVE") "YouTube Live / Unlisted Live या .m3u8 लिंक"
                                        else "YouTube Video या सीधा HTTPS .mp4 लिंक"
                                    )
                                },
                                placeholder = { Text("https://youtu.be/... या https://.../video.mp4") },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                singleLine = true,
                                isError = parsedUrl is com.example.data.ParsedVideoSource.Invalid,
                                modifier = Modifier.fillMaxWidth().testTag("upload_video_url_input")
                            )
                            when (val p = parsedUrl) {
                                is com.example.data.ParsedVideoSource.YouTube -> Text(
                                    "✓ YouTube वीडियो / लाइव लिंक मान्य है (ID: ${p.videoId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                is com.example.data.ParsedVideoSource.DirectStream -> Text(
                                    if (p.isHls) "✓ HTTPS HLS (.m3u8) लाइव स्ट्रीम लिंक मान्य है" else "✓ HTTPS MP4 वीडियो लिंक मान्य है",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                is com.example.data.ParsedVideoSource.LocalPreview -> Text(
                                    "⚠ यह केवल लोकल फ़ाइल है। सभी छात्रों को चलाने के लिए YouTube या HTTPS लिंक दें।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                is com.example.data.ParsedVideoSource.Invalid -> Text(
                                    p.reasonHi,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                com.example.data.ParsedVideoSource.Empty -> Text(
                                    "टिप: YouTube Studio से Unlisted Live या Video का Share लिंक कॉपी कर यहाँ पेस्ट करें।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onCreateContent(
                                    selectedBatchId, subject, chapter, topic,
                                    title, description, definitionText, formulaText,
                                    selectedType, selectedStatus, resourceUrl.trim()
                                )
                                if (title.isNotBlank() && parsedUrl !is com.example.data.ParsedVideoSource.Invalid) {
                                    title = ""; description = ""; definitionText = ""; formulaText = ""; resourceUrl = ""
                                }
                            },
                            enabled = parsedUrl !is com.example.data.ParsedVideoSource.Invalid,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("upload_submit_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (selectedStatus == "PUBLISHED") "बैच में प्रकाशित करें" else "Draft के रूप में सहेजें")
                        }
                    }
                }
            }
        }

        // Manage existing uploaded contents (Draft / Published / Unpublished / Archived)
        if (state.isLiveBackend && state.liveContents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "मेरी अपलोड सामग्री (${state.liveContents.size})",
                    subtitle = "छात्रों को केवल PUBLISHED आइटम दिखते हैं"
                )
            }
            items(state.liveContents, key = { it.id }) { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(
                                label = "${item.contentType} • ${item.status}",
                                containerColor = when (item.status) {
                                    "PUBLISHED" -> MaterialTheme.colorScheme.tertiaryContainer
                                    "ARCHIVED" -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = when (item.status) {
                                    "PUBLISHED" -> MaterialTheme.colorScheme.onTertiaryContainer
                                    "ARCHIVED" -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                            Text(item.subject, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text("${item.batchName} • ${item.chapter}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.resourceUrl.isNotBlank()) {
                            Text(
                                "लिंक जुड़ा है: ${item.resourceUrl.take(56)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.contentType == "LIVE" || item.contentType == "RECORDED") {
                                item {
                                    OutlinedButton(onClick = { linkEditTarget = item }) {
                                        Icon(Icons.Filled.Link, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (item.resourceUrl.isBlank()) "लिंक जोड़ें" else "लिंक बदलें")
                                    }
                                }
                            }
                            if (item.status != "PUBLISHED") {
                                item { Button(onClick = { onUpdateStatus(item.id, "PUBLISHED") }) { Text("Publish") } }
                            }
                            if (item.status == "PUBLISHED") {
                                item { OutlinedButton(onClick = { onUpdateStatus(item.id, "UNPUBLISHED") }) { Text("Unpublish") } }
                            }
                            if (item.status != "ARCHIVED") {
                                item { TextButton(onClick = { onUpdateStatus(item.id, "ARCHIVED") }) { Text("Archive") } }
                            }
                        }
                    }
                }
            }
        }
    }

    linkEditTarget?.let { target ->
        var editUrl by remember(target.id) { mutableStateOf(target.resourceUrl) }
        val editParsed = remember(editUrl) { com.example.data.VideoUrlHelper.parse(editUrl) }
        AlertDialog(
            onDismissRequest = { linkEditTarget = null },
            title = { Text("वीडियो / लाइव लिंक जोड़ें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.title, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = editUrl,
                        onValueChange = { editUrl = it },
                        label = { Text("HTTPS YouTube / MP4 / HLS लिंक") },
                        singleLine = true,
                        isError = editParsed is com.example.data.ParsedVideoSource.Invalid,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editParsed is com.example.data.ParsedVideoSource.Invalid) {
                        Text(editParsed.reasonHi, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = editParsed !is com.example.data.ParsedVideoSource.Invalid,
                    onClick = {
                        onUpdateResourceUrl(target.id, editUrl.trim())
                        linkEditTarget = null
                    }
                ) { Text("लिंक सेव करें") }
            },
            dismissButton = {
                TextButton(onClick = { linkEditTarget = null }) { Text("रद्द करें") }
            }
        )
    }
}

@Composable
fun TeacherScheduleScreen(state: AppUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "शिक्षण समय-सारणी",
                subtitle = "आपके Assigned बैच की लाइव व आगामी कक्षाएँ"
            )
        }
        if (state.visibleLiveClasses.isEmpty()) {
            item {
                EmptyStateView(Icons.Filled.Schedule, "कोई क्लास निर्धारित नहीं", "Upload Content से 'Live Class' जोड़कर समय-सारणी बनाएँ।")
            }
        }
        items(state.visibleLiveClasses, key = { it.id }) { item ->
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
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (item.status == LiveStatus.LIVE_NOW) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = item.status.label,
                            tint = if (item.status == LiveStatus.LIVE_NOW) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${item.subject} • ${item.batchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${item.scheduleTime} (${item.durationMin} मिनट)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
