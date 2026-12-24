package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import com.example.data.*
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun UploadCreatorVideoScreen(
    defaultKind: String,
    creatorState: CreatorUiState,
    onNavigateCreateChannel: () -> Unit,
    onPublish: (
        kind: String, title: String, desc: String, videoUrl: String, subject: String,
        level: String, chapter: String, topic: String, language: String, tagsCsv: String,
        playlistId: String, courseId: String, visibility: String, status: String,
        scheduleLabel: String, durationLabel: String, commentsOn: Boolean,
        transcript: String, notesText: String,
        chapters: List<VideoChapterTimestamp>, quiz: List<VideoQuizItem>
    ) -> Unit
) {
    if (creatorState.myPrimaryChannel == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyStateView(Icons.Filled.AddCircle, "पहले अपना चैनल बनाएँ", "वीडियो, Shorts या Live पब्लिश करने के लिए एक फ्री चैनल आवश्यक है।")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onNavigateCreateChannel, modifier = Modifier.height(48.dp)) { Text("चैनल बनाएँ") }
        }
        return
    }

    var kind by remember(defaultKind) { mutableStateOf(defaultKind) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(creatorState.myPrimaryChannel?.category ?: "Mathematics") }
    var level by remember { mutableStateOf(creatorState.myPrimaryChannel?.educationLevel ?: EDUCATION_LEVELS.first()) }
    var chapter by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var language by remember { mutableStateOf(creatorState.myPrimaryChannel?.language ?: "Hindi") }
    var tagsCsv by remember { mutableStateOf("Bihar Board, Class 10") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var publishStatus by remember { mutableStateOf(if (defaultKind == "LIVE") "SCHEDULED" else "PUBLISHED") }
    var scheduleLabel by remember { mutableStateOf("") }
    var durationLabel by remember { mutableStateOf(if (defaultKind == "SHORT") "0:55" else "12:30") }
    var commentsOn by remember { mutableStateOf(true) }
    var transcript by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var chapterLines by remember { mutableStateOf("") }
    var quizQ by remember { mutableStateOf("") }
    var quizOpts by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf("") }
    var pickedLocalVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker for device video selection (Play Policy compliant)
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pickedLocalVideoUri = uri
    }

    val urlCheck = remember(videoUrl) { VideoUrlHelper.parse(videoUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("कंटेंट प्रकार चुनें", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("VIDEO" to "Video", "SHORT" to "Short", "LIVE" to "Live Class").forEach { (k, lbl) ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(lbl) })
                }
            }
        }

        // Zero-permission local video picker + honest Cloud Storage notice
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("डिवाइस से वीडियो चुनें (Photo Picker)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (pickedLocalVideoUri != null) "चयनित फ़ाइल तैयार: ${pickedLocalVideoUri!!.lastPathSegment.orEmpty()}"
                                else "बिना स्टोरेज अनुमति के सुरक्षित रूप से वीडियो चुनें",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.AttachFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("चुनें")
                        }
                    }
                    if (pickedLocalVideoUri != null) {
                        com.example.ui.components.EmbeddedVideoPlayer(
                            resourceUrl = pickedLocalVideoUri.toString(),
                            title = title.ifBlank { "लोकल वीडियो प्रीव्यू" },
                            height = 175.dp
                        )
                        DemoModeBanner("यह वीडियो अभी केवल आपके फ़ोन पर प्रीव्यू हो रहा है। बाकी सभी छात्रों को चलाने के लिए इसे YouTube (Unlisted/Public) पर अपलोड कर नीचे उसका लिंक पेस्ट करें।")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = videoUrl,
                onValueChange = { videoUrl = it },
                label = { Text("YouTube / Unlisted Live / HTTPS MP4 / HLS (.m3u8) लिंक") },
                isError = videoUrl.isNotBlank() && urlCheck is ParsedVideoSource.Invalid,
                supportingText = {
                    when (urlCheck) {
                        is ParsedVideoSource.YouTube -> Text("मान्य YouTube लिंक — सीधे ऐप में चलेगा ✓", color = MaterialTheme.colorScheme.tertiary)
                        is ParsedVideoSource.DirectStream -> Text("मान्य HTTPS स्ट्रीम लिंक — सीधे ऐप में चलेगा ✓", color = MaterialTheme.colorScheme.tertiary)
                        is ParsedVideoSource.LocalPreview -> Text("अन्य छात्रों के लिए कृपया YouTube या HTTPS लिंक दें।")
                        is ParsedVideoSource.Invalid -> Text(urlCheck.reasonHi)
                        ParsedVideoSource.Empty -> Text("टिप: बिना लिंक के वीडियो केवल ड्राफ़्ट के रूप में सेव होगा; चलाने के लिए YouTube/HTTPS MP4 लिंक डालें।")
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("upload_video_url_input"),
                singleLine = true
            )
            if (urlCheck is ParsedVideoSource.YouTube || urlCheck is ParsedVideoSource.DirectStream) {
                Spacer(Modifier.height(8.dp))
                com.example.ui.components.EmbeddedVideoPlayer(
                    resourceUrl = videoUrl,
                    title = title.ifBlank { "वीडियो प्रीव्यू" },
                    height = 175.dp
                )
            }
        }

        item { OutlinedTextField(title, { title = it }, label = { Text("Video Title (शीर्षक)") }, modifier = Modifier.fillMaxWidth().testTag("upload_video_title_input"), singleLine = true) }
        item { OutlinedTextField(description, { description = it }, label = { Text("विवरण (Description)") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(chapter, { chapter = it }, label = { Text("अध्याय (Chapter)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(topic, { topic = it }, label = { Text("टॉपिक (Topic)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(durationLabel, { durationLabel = it }, label = { Text("अवधि (उदा: 15:20)") }, modifier = Modifier.weight(1f), singleLine = true)
                if (kind == "LIVE" || publishStatus == "SCHEDULED") {
                    OutlinedTextField(scheduleLabel, { scheduleLabel = it }, label = { Text("शेड्यूल समय") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        }
        item {
            Text("विषय (Subject)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CREATOR_CATEGORIES) { cat ->
                    FilterChip(selected = subject == cat, onClick = { subject = cat }, label = { Text(cat) })
                }
            }
        }
        item {
            Text("भाषा और दृश्यता (Visibility)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TEACHING_LANGUAGES) { lang ->
                    FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC", "UNLISTED", "PRIVATE").forEach { vis ->
                    FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis) })
                }
            }
        }
        item {
            Text("प्रकाशन स्थिति", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val opts = if (kind == "LIVE") listOf("LIVE_NOW", "SCHEDULED", "DRAFT") else listOf("PUBLISHED", "SCHEDULED", "DRAFT")
                items(opts) { st ->
                    FilterChip(selected = publishStatus == st, onClick = { publishStatus = st }, label = { Text(st) })
                }
            }
        }

        if (creatorState.myPlaylists.isNotEmpty()) {
            item {
                Text("प्लेलिस्ट में जोड़ें (वैकल्पिक)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(creatorState.myPlaylists) { pl ->
                        FilterChip(selected = selectedPlaylistId == pl.id, onClick = { selectedPlaylistId = if (selectedPlaylistId == pl.id) "" else pl.id }, label = { Text(pl.title) })
                    }
                }
            }
        }

        item { OutlinedTextField(tagsCsv, { tagsCsv = it }, label = { Text("Tags (कॉमा से अलग करें)") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(notesText, { notesText = it }, label = { Text("संलग्न नोट्स व महत्वपूर्ण सूत्र (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item { OutlinedTextField(transcript, { transcript = it }, label = { Text("वीडियो ट्रांसक्रिप्ट (AI शिक्षक Q&A के लिए)") }, modifier = Modifier.fillMaxWidth(), minLines = 3) }
        item { OutlinedTextField(chapterLines, { chapterLines = it }, label = { Text("अध्याय टाइमस्टैम्प (उदा: 00:00 - परिचय)") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            OutlinedTextField(quizQ, { quizQ = it }, label = { Text("वीडियो क्विज़ प्रश्न (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (quizQ.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(quizOpts, { quizOpts = it }, label = { Text("4 विकल्प (कॉमा से, पहला सही मानें)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("छात्र कमेंट्स सक्षम रखें", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = commentsOn, onCheckedChange = { commentsOn = it })
            }
        }
        item {
            Button(
                onClick = {
                    val chapters = chapterLines.lines().mapNotNull { line ->
                        val parts = line.split("-", limit = 2)
                        if (parts.size == 2) VideoChapterTimestamp(parts[0].trim(), parts[1].trim())
                        else null
                    }
                    val quizList = if (quizQ.isNotBlank() && quizOpts.isNotBlank()) {
                        val opts = quizOpts.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        if (opts.size >= 2) listOf(VideoQuizItem(quizQ.trim(), opts, 0, "शिक्षक द्वारा जोड़ा गया प्रश्न।")) else emptyList()
                    } else emptyList()
                    onPublish(
                        kind, title, description, videoUrl, subject, level, chapter, topic, language,
                        tagsCsv, selectedPlaylistId, "", visibility, publishStatus, scheduleLabel,
                        durationLabel, commentsOn, transcript, notesText, chapters, quizList
                    )
                },
                enabled = !creatorState.isSubmitting && !(videoUrl.isNotBlank() && urlCheck is ParsedVideoSource.Invalid),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("upload_publish_btn")
            ) {
                if (creatorState.isSubmitting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text(if (publishStatus == "DRAFT") "ड्राफ़्ट में सहेजें" else "प्रकाशित करें (Publish)")
            }
        }
    }
}

@Composable
fun CreatePlaylistScreen(
    creatorState: CreatorUiState,
    onCreate: (title: String, desc: String, visibility: String, videoIds: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    val selectedIds = remember { mutableStateListOf<String>() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(title, { title = it }, label = { Text("प्लेलिस्ट का नाम") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(desc, { desc = it }, label = { Text("विवरण") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC", "UNLISTED", "PRIVATE").forEach { v ->
                    FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v) })
                }
            }
        }
        item { Text("अपने वीडियो चुनें (${selectedIds.size} चुने गए)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        items(creatorState.myVideos, key = { it.id }) { vid ->
            val checked = vid.id in selectedIds
            Surface(
                modifier = Modifier.fillMaxWidth().clickable {
                    if (checked) selectedIds.remove(vid.id) else selectedIds.add(vid.id)
                },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = { if (it) selectedIds.add(vid.id) else selectedIds.remove(vid.id) })
                    Text(vid.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Button(onClick = { onCreate(title, desc, visibility, selectedIds.toList()) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("प्लेलिस्ट बनाएँ")
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    creatorState: CreatorUiState,
    onNavigate: (NavDestination) -> Unit,
    onToggleSave: (FsCreatorPlaylist) -> Unit
) {
    val pl = creatorState.publicPlaylists.firstOrNull { it.id == playlistId }
        ?: creatorState.myPlaylists.firstOrNull { it.id == playlistId }
    if (pl == null) {
        EmptyStateView(Icons.Filled.PlaylistPlay, "प्लेलिस्ट नहीं मिली", "यह प्राइवेट हो सकती है या हटाई गई है।")
        return
    }
    val allVideos = (creatorState.publicVideos + creatorState.myVideos).distinctBy { it.id }
    val items = pl.videoIds.mapNotNull { id -> allVideos.firstOrNull { it.id == id } }
    val saved = "PLAYLIST:${pl.id}" in creatorState.savedIds

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pl.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${pl.channelName} • @${pl.channelHandle} • ${items.size} लेक्चर", style = MaterialTheme.typography.bodySmall)
                    if (pl.description.isNotBlank()) Text(pl.description, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { onToggleSave(pl) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (saved) "Saved in Library ✓" else "प्लेलिस्ट सहेजें (Save)")
                    }
                }
            }
        }
        if (items.isEmpty()) {
            item { EmptyStateView(Icons.Filled.VideoLibrary, "प्लेलिस्ट में अभी वीडियो नहीं हैं", "शिक्षक जल्द वीडियो जोड़ेंगे।") }
        } else {
            items(items, key = { it.id }) { v ->
                CreatorVideoCard(v, { onNavigate(NavDestination.VideoWatch(v.id)) }, { onNavigate(NavDestination.ChannelPage(v.channelId)) })
            }
        }
    }
}

@Composable
fun CreateCreatorCourseScreen(
    creatorState: CreatorUiState,
    onCreate: (title: String, desc: String, subject: String, level: String, lang: String, duration: String, modules: List<CreatorCourseModule>, status: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(creatorState.myPrimaryChannel?.category ?: "Mathematics") }
    var level by remember { mutableStateOf(EDUCATION_LEVELS.first()) }
    var lang by remember { mutableStateOf("Hindi") }
    var duration by remember { mutableStateOf("4 सप्ताह") }
    var moduleTitle by remember { mutableStateOf("Module 1: बुनियादी समझ") }
    var chapterTitle by remember { mutableStateOf("Chapter 1") }
    var lessonsCsv by remember { mutableStateOf("पाठ 1: परिचय, पाठ 2: मुख्य सूत्र, पाठ 3: अभ्यास") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            DemoModeBanner("निःशुल्क कोर्स तुरंत प्रकाशित होते हैं। पेड कोर्स भुगतान सेवा अभी कानूनी व पेमेंट सेटअप तक निष्क्रिय है।")
        }
        item { OutlinedTextField(title, { title = it }, label = { Text("कोर्स का शीर्षक") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(desc, { desc = it }, label = { Text("कोर्स विवरण") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(duration, { duration = it }, label = { Text("अवधि") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(subject, { subject = it }, label = { Text("विषय") }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
        item { OutlinedTextField(moduleTitle, { moduleTitle = it }, label = { Text("मॉड्यूल नाम") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(chapterTitle, { chapterTitle = it }, label = { Text("अध्याय (Chapter)") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(lessonsCsv, { lessonsCsv = it }, label = { Text("पाठ सूची (कॉमा से अलग)") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
        item {
            Button(
                onClick = {
                    val lessons = lessonsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        .mapIndexed { idx, lTitle -> CreatorCourseLesson("m0_l$idx", lTitle, "", "") }
                    onCreate(title, desc, subject, level, lang, duration, listOf(CreatorCourseModule(moduleTitle, chapterTitle, lessons)), "PUBLISHED")
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("निःशुल्क कोर्स प्रकाशित करें") }
        }
    }
}

@Composable
fun CreatorCourseDetailScreen(
    courseId: String,
    creatorState: CreatorUiState,
    onToggleLesson: (FsCreatorCourse, String, Int) -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val course = creatorState.publicCourses.firstOrNull { it.id == courseId }
        ?: creatorState.myCourses.firstOrNull { it.id == courseId }
    if (course == null) {
        EmptyStateView(Icons.Filled.School, "कोर्स नहीं मिला", "यह कोर्स हटाया या प्राइवेट किया गया है।")
        return
    }
    val modules = remember(course.modulesJson) { CreatorRepository.decodeModules(course.modulesJson) }
    val allLessonIds = modules.flatMap { it.lessons }.map { it.id }
    val enrollment = creatorState.myEnrollments.firstOrNull { it.courseId == course.id }
    val completed = enrollment?.completedLessonIds.orEmpty()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip("निःशुल्क कोर्स • ${course.subject}", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    Text(course.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${course.channelName} • @${course.channelHandle} • ${course.durationLabel}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.clickable { onNavigate(NavDestination.ChannelPage(course.channelId)) })
                    if (course.description.isNotBlank()) Text(course.description, style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { (enrollment?.progressPercent ?: 0L) / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Text("प्रगति: ${enrollment?.progressPercent ?: 0L}% (${completed.size}/${allLessonIds.size} पाठ)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        items(modules) { mod ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${mod.title} • ${mod.chapter}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    mod.lessons.forEach { lesson ->
                        val done = lesson.id in completed
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onToggleLesson(course, lesson.id, allLessonIds.size.coerceAtLeast(1)) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = done, onCheckedChange = { onToggleLesson(course, lesson.id, allLessonIds.size.coerceAtLeast(1)) })
                            Text(lesson.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateCommunityPostScreen(
    onCreate: (postType: String, title: String, body: String, pollOptions: List<String>) -> Unit
) {
    var postType by remember { mutableStateOf("ANNOUNCEMENT") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pollOptionsCsv by remember { mutableStateOf("गणित, विज्ञान, हिंदी, अंग्रेज़ी") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("पोस्ट का प्रकार", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ANNOUNCEMENT", "TEXT", "QUESTION", "POLL")) { t ->
                    FilterChip(selected = postType == t, onClick = { postType = t }, label = { Text(t) })
                }
            }
        }
        item { OutlinedTextField(title, { title = it }, label = { Text("शीर्षक (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(body, { body = it }, label = { Text("अपने सब्सक्राइबर्स के लिए संदेश लिखें") }, modifier = Modifier.fillMaxWidth(), minLines = 3) }
        if (postType == "POLL") {
            item { OutlinedTextField(pollOptionsCsv, { pollOptionsCsv = it }, label = { Text("पोल विकल्प (कॉमा से अलग)") }, modifier = Modifier.fillMaxWidth()) }
        }
        item {
            Button(
                onClick = {
                    val opts = if (postType == "POLL") pollOptionsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } else emptyList()
                    onCreate(postType, title, body, opts)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("पोस्ट प्रकाशित करें") }
        }
    }
}
