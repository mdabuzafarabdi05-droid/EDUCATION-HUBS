package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmbeddedVideoPlayer
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun VideoWatchScreen(
    videoId: String,
    creatorState: CreatorUiState,
    currentUid: String?,
    onObserveComments: (String) -> Unit,
    onRecordView: (FsCreatorVideo, Long) -> Unit,
    onToggleLike: (FsCreatorVideo) -> Unit,
    onToggleSave: (FsCreatorVideo) -> Unit,
    onToggleSubscribe: (FsChannel) -> Unit,
    onPostComment: (FsCreatorVideo, String, String) -> Unit,
    onModerateComment: (String, Boolean?, Boolean?) -> Unit,
    onAskAi: (FsCreatorVideo, String) -> Unit,
    onQuickAiPack: (FsCreatorVideo, String) -> Unit,
    onReport: (String, String, String, String) -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val video = creatorState.publicVideos.firstOrNull { it.id == videoId }
        ?: creatorState.myVideos.firstOrNull { it.id == videoId }

    LaunchedEffect(videoId) {
        onObserveComments(videoId)
    }

    LaunchedEffect(video?.id) {
        if (video != null) onRecordView(video, 10L)
    }

    if (video == null) {
        EmptyStateView(
            icon = Icons.Filled.VideoLibrary,
            title = "वीडियो नहीं मिला",
            message = "यह वीडियो प्राइवेट हो सकता है या हटा दिया गया है।"
        )
        return
    }

    val channel = creatorState.publicChannels.firstOrNull { it.id == video.channelId }
        ?: creatorState.myChannels.firstOrNull { it.id == video.channelId }
    val liked = video.id in creatorState.likedVideoIds
    val saved = "${if (video.kind == "SHORT") "SHORT" else "VIDEO"}:${video.id}" in creatorState.savedIds
    val subscribed = video.channelId in creatorState.subscribedChannelIds
    val isOwner = currentUid != null && video.ownerUid == currentUid

    val chapters = remember(video.chaptersJson) { CreatorRepository.decodeChapters(video.chaptersJson) }
    val quizItems = remember(video.quizJson) { CreatorRepository.decodeQuiz(video.quizJson) }
    val relatedVideos = remember(creatorState.publicVideos, video.id, video.subject) {
        creatorState.publicVideos.filter { it.id != video.id && (it.subject == video.subject || it.channelId == video.channelId) }.take(5)
    }

    var selectedTab by remember { mutableStateOf(0) } // 0=Notes/Chapters, 1=Quiz, 2=Comments, 3=Ask AI
    var commentDraft by remember { mutableStateOf("") }
    var replyTargetId by remember { mutableStateOf("") }
    var aiQuestion by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = video.title.take(30),
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details -> onReport("VIDEO", video.id, reason, details) }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Video Player Stage
        item {
            EmbeddedVideoPlayer(
                resourceUrl = video.videoUrl,
                title = video.title,
                height = 220.dp,
                onProgressChange = { posSec, _ -> onRecordView(video, posSec.coerceAtLeast(5L)) }
            )
        }

        // Video Title & Metadata
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (video.status == "LIVE_NOW") {
                        StatusChip("● LIVE NOW", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
                    }
                    StatusChip(video.subject, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    StatusChip(video.language, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(video.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    listOfNotNull(
                        video.educationLevel.takeIf { it.isNotBlank() },
                        video.chapter.takeIf { it.isNotBlank() },
                        video.topic.takeIf { it.isNotBlank() },
                        video.durationLabel.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Action Bar: Like, Save, Share, Report
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onToggleLike(video) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("watch_like_btn"),
                    colors = if (liked) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(if (liked) Icons.Filled.ThumbUp else Icons.Filled.ThumbUpOffAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (liked) "Liked" else "Like", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onToggleSave(video) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("watch_save_btn"),
                    colors = if (saved) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary) else ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (saved) "Saved" else "Save", maxLines = 1)
                }
                IconButton(
                    onClick = {
                        try {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${video.title} — Student Hubs / @${video.channelHandle}\n${video.videoUrl}")
                            }
                            context.startActivity(Intent.createChooser(send, "Share Lesson"))
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share lesson")
                }
                IconButton(onClick = { showReportDialog = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Flag, contentDescription = "Report video")
                }
            }
        }

        // Channel Subscribe Bar
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(NavDestination.ChannelPage(video.channelId)) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(creatorBannerBrush(video.thumbnailKey)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(video.channelName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(video.channelName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (channel?.verified == true) {
                                Icon(Icons.Filled.Verified, "Verified educator", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("@${video.channelHandle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!isOwner && channel != null) {
                        Button(
                            onClick = { onToggleSubscribe(channel) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("watch_subscribe_btn"),
                            colors = if (subscribed) ButtonDefaults.outlinedButtonColors() else ButtonDefaults.buttonColors(),
                            border = if (subscribed) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                        ) {
                            Text(if (subscribed) "Subscribed" else "Subscribe")
                        }
                    }
                }
            }
        }

        // Educational Workspace Tabs
        item {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("नोट्स व चैप्टर") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("क्विज़ (${quizItems.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("कमेंट्स (${creatorState.activeVideoComments.size})") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Ask AI ✨") })
            }
        }

        when (selectedTab) {
            0 -> {
                if (video.description.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("पाठ का विवरण", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(video.description, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (video.notesText.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("शिक्षक के संलग्न नोट्स व सूत्र", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(video.notesText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (chapters.isNotEmpty()) {
                    item { Text("अध्याय टाइमस्टैम्प (Chapters)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(chapters) { ch ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusChip(ch.timeLabel, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(ch.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (video.description.isBlank() && video.notesText.isBlank() && chapters.isEmpty()) {
                    item {
                        Text("शिक्षक ने अभी अतिरिक्त नोट्स या टाइमस्टैम्प नहीं जोड़े हैं। आप 'Ask AI' टैब से सारांश बना सकते हैं।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            1 -> {
                if (quizItems.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Filled.Quiz,
                            title = "इस वीडियो से जुड़ा क्विज़ अभी नहीं है",
                            message = "'Ask AI ✨' टैब में जाकर तुरंत अभ्यास प्रश्न (MCQ) तैयार करें!"
                        )
                    }
                } else {
                    items(quizItems) { q -> VideoQuizQuestionCard(q) }
                }
            }

            2 -> {
                if (video.commentsEnabled) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (replyTargetId.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("जवाब (Reply) लिख रहे हैं", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    TextButton(onClick = { replyTargetId = "" }) { Text("रद्द करें") }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    placeholder = { Text("अपना प्रश्न या प्रतिक्रिया लिखें...") },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 3
                                )
                                Button(
                                    onClick = {
                                        if (commentDraft.isNotBlank()) {
                                            onPostComment(video, commentDraft, replyTargetId)
                                            commentDraft = ""
                                            replyTargetId = ""
                                        }
                                    },
                                    modifier = Modifier.height(52.dp).testTag("watch_comment_send_btn")
                                ) {
                                    Text("भेजें")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text("शिक्षक ने इस वीडियो पर कमेंट्स बंद किए हुए हैं।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(creatorState.activeVideoComments, key = { it.id }) { c ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (c.pinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    if (c.pinned) StatusChip("PINNED", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                                    if (c.parentCommentId.isNotBlank()) StatusChip("Reply", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                                if (isOwner) {
                                    Row {
                                        IconButton(onClick = { onModerateComment(c.id, !c.pinned, null) }) {
                                            Icon(Icons.Filled.PushPin, contentDescription = "Pin comment", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onModerateComment(c.id, null, true) }) {
                                            Icon(Icons.Filled.VisibilityOff, contentDescription = "Hide comment", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            Text(c.text, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { replyTargetId = c.id }) { Text("Reply करें") }
                        }
                    }
                }
            }

            3 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                Text("AI शिक्षक सहायता (शिक्षक सामग्री से अलग)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                if (video.transcript.isNotBlank() || video.notesText.isNotBlank())
                                    "यह AI इस वीडियो के वास्तविक शिक्षक ट्रांसक्रिप्ट और नोट्स के आधार पर जवाब देगा।"
                                else
                                    "इस वीडियो का ट्रांसक्रिप्ट नहीं जोड़ा गया है, इसलिए AI सामान्य शैक्षणिक सहायता देगा (यह मूल शिक्षक का कथन नहीं है)।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { onQuickAiPack(video, "SUMMARY") }, label = { Text("सारांश") })
                                AssistChip(onClick = { onQuickAiPack(video, "NOTES") }, label = { Text("रिवीज़न नोट्स") })
                                AssistChip(onClick = { onQuickAiPack(video, "QUIZ") }, label = { Text("4 MCQ") })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = aiQuestion,
                                    onValueChange = { aiQuestion = it },
                                    placeholder = { Text("इस पाठ से जुड़ा अपना प्रश्न पूछें...") },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2
                                )
                                Button(
                                    onClick = { onAskAi(video, aiQuestion); aiQuestion = "" },
                                    enabled = !creatorState.aiVideoLoading,
                                    modifier = Modifier.height(52.dp)
                                ) { Text("पूछें") }
                            }
                            if (creatorState.aiVideoLoading && creatorState.activeAiVideoId == video.id) {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                            if (creatorState.activeAiVideoId == video.id && !creatorState.aiVideoResponse.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusChip("AI-Generated Explanation", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text(creatorState.aiVideoResponse, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Related Videos
        if (relatedVideos.isNotEmpty()) {
            item {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("संबंधित शैक्षणिक वीडियो", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(relatedVideos, key = { "rel_${it.id}" }) { rel ->
                CreatorVideoCard(
                    video = rel,
                    onWatch = { onNavigate(NavDestination.VideoWatch(rel.id)) },
                    onOpenChannel = { onNavigate(NavDestination.ChannelPage(rel.channelId)) }
                )
            }
        }
    }
}

@Composable
private fun VideoQuizQuestionCard(item: VideoQuizItem) {
    var picked by remember { mutableStateOf<Int?>(null) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            item.options.forEachIndexed { idx, opt ->
                val isSelected = picked == idx
                val isCorrect = idx == item.correctIndex
                val bg = when {
                    picked != null && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { picked = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = bg
                ) {
                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
            if (picked != null && item.explanation.isNotBlank()) {
                Text(
                    (if (picked == item.correctIndex) "सही उत्तर! " else "सही विकल्प: ${item.options.getOrNull(item.correctIndex).orEmpty()}. ") + item.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
