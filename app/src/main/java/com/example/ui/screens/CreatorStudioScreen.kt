package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatCard
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun CreatorStudioScreen(
    creatorState: CreatorUiState,
    onNavigate: (NavDestination) -> Unit,
    onUpdateVideoStatus: (videoId: String, newStatus: String, newVisibility: String?) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onModerateComment: (String, Boolean?, Boolean?) -> Unit,
    onUpdateVideoDetails: ((videoId: String, title: String, videoUrl: String, visibility: String, status: String) -> Unit)? = null
) {
    val channel = creatorState.myPrimaryChannel
    if (channel == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateView(
                icon = Icons.Filled.VideoCall,
                title = "आपका Creator Studio तैयार है!",
                message = "वीडियो, Shorts, Live क्लास और कोर्स मैनेज करने के लिए पहले अपना फ्री टीचिंग चैनल बनाएँ।"
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onNavigate(NavDestination.CreateChannel()) },
                modifier = Modifier.height(50.dp).testTag("studio_create_channel_btn")
            ) {
                Icon(Icons.Filled.AddCircle, null)
                Spacer(Modifier.width(8.dp))
                Text("Create Your Teaching Channel")
            }
        }
        return
    }

    var tab by remember { mutableStateOf(0) } // 0=Overview, 1=Content, 2=Analytics, 3=Community, 4=Settings
    var editingVideo by remember { mutableStateOf<FsCreatorVideo?>(null) }

    editingVideo?.let { target ->
        EditCreatorVideoDialog(
            video = target,
            onDismiss = { editingVideo = null },
            onSave = { newTitle, newUrl, newVis, newStatus ->
                if (onUpdateVideoDetails != null) {
                    onUpdateVideoDetails(target.id, newTitle, newUrl, newVis, newStatus)
                } else {
                    onUpdateVideoStatus(target.id, newStatus, newVis)
                }
                editingVideo = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header bar
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(channel.channelName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (channel.verified) Icon(Icons.Filled.Verified, "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Text("Student Hubs / @${channel.handle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    FilledTonalButton(
                        onClick = { onNavigate(NavDestination.UploadVideo("VIDEO")) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("अपलोड")
                    }
                }
            }
        }

        // Studio Tabs
        item {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
                listOf("Overview", "Content (${creatorState.myVideos.size})", "Analytics", "Community (${creatorState.myChannelComments.size})", "Settings")
                    .forEachIndexed { i, title ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                    }
            }
        }

        when (tab) {
            0 -> {
                val totalViews = creatorState.totalViewsForMyChannel()
                val totalSubs = creatorState.myChannelSubscribers.size
                val totalWatchMin = creatorState.totalWatchMinutesForMyChannel()
                val publishedCount = creatorState.myVideos.count { it.status in setOf("PUBLISHED", "LIVE_NOW", "ENDED") }

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("कुल व्यूज़", "$totalViews", "वास्तविक व्यू इवेंट", Icons.Filled.Visibility, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        StatCard("सब्सक्राइबर्स", "$totalSubs", "निःशुल्क फॉलोअर्स", Icons.Filled.People, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("वॉच टाइम", "${totalWatchMin}m", "वास्तविक मिनट", Icons.Filled.Schedule, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))
                        StatCard("प्रकाशित वीडियो", "$publishedCount", "कुल: ${creatorState.myVideos.size}", Icons.Filled.VideoLibrary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                    }
                }
                item {
                    Text("त्वरित क्रिएटर कार्य", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onNavigate(NavDestination.UploadVideo("SHORT")) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Short") }
                        OutlinedButton(onClick = { onNavigate(NavDestination.UploadVideo("LIVE")) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Live") }
                        OutlinedButton(onClick = { onNavigate(NavDestination.CreatePost) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ Post") }
                    }
                }
                if (creatorState.myVideos.isNotEmpty()) {
                    item { Text("नवीनतम अपलोड", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(creatorState.myVideos.take(4), key = { "ov_${it.id}" }) { vid ->
                        CreatorVideoCard(vid, { onNavigate(NavDestination.VideoWatch(vid.id)) }, { onNavigate(NavDestination.ChannelPage(channel.id)) })
                    }
                }
            }

            1 -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate(NavDestination.UploadVideo("VIDEO")) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("नया वीडियो") }
                        OutlinedButton(onClick = { onNavigate(NavDestination.CreatePlaylist) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ प्लेलिस्ट") }
                        OutlinedButton(onClick = { onNavigate(NavDestination.CreateCourse) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("+ कोर्स") }
                    }
                }
                if (creatorState.myVideos.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.VideoLibrary, "अभी कोई वीडियो अपलोड नहीं हुआ", "ऊपर 'नया वीडियो' दबाकर अपनी पहली क्लास प्रकाशित करें।") }
                } else {
                    items(creatorState.myVideos, key = { "cm_${it.id}" }) { vid ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(vid.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${vid.kind} • ${vid.visibility} • ${vid.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusChip(
                                        label = if (vid.videoUrl.isBlank()) "⚠ लिंक जोड़ें" else vid.language,
                                        containerColor = if (vid.videoUrl.isBlank()) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (vid.videoUrl.isBlank()) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onNavigate(NavDestination.VideoWatch(vid.id)) }) { Text("देखें") }
                                    TextButton(onClick = { editingVideo = vid }) { Text("लिंक/एडिट") }
                                    if (vid.status == "DRAFT" || vid.status == "SCHEDULED") {
                                        TextButton(onClick = { onUpdateVideoStatus(vid.id, "PUBLISHED", "PUBLIC") }) { Text("Publish") }
                                    }
                                    if (vid.kind == "LIVE" && vid.status != "LIVE_NOW") {
                                        TextButton(onClick = { onUpdateVideoStatus(vid.id, "LIVE_NOW", "PUBLIC") }) { Text("LIVE") }
                                    }
                                    if (vid.kind == "LIVE" && vid.status == "LIVE_NOW") {
                                        TextButton(onClick = { onUpdateVideoStatus(vid.id, "ENDED", null) }) { Text("बंद") }
                                    }
                                    TextButton(
                                        onClick = { onDeleteVideo(vid.id) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text("हटाएँ") }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val events = creatorState.myViewEvents
                val grouped = events.groupBy { it.videoId }
                val avgSec = if (events.isEmpty()) 0 else events.sumOf { it.watchSec } / events.size
                item {
                    DemoModeBanner("सभी आँकड़े सीधे वास्तविक Firestore इवेंट्स से हैं — कोई काल्पनिक संख्या नहीं दिखाई जाती।")
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("वास्तविक व्यूज़", "${events.size}", "ऑल-टाइम", Icons.Filled.BarChart, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        StatCard("औसत अवधि", "${avgSec}s", "प्रति व्यू", Icons.Filled.Timer, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                    }
                }
                item {
                    StatCard("कुल लाइक्स", "${creatorState.myChannelLikes.size}", "सभी वीडियो पर", Icons.Filled.ThumbUp, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Modifier.fillMaxWidth())
                }
                if (grouped.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Filled.Analytics,
                            title = "अभी व्यू डेटा एकत्र नहीं हुआ",
                            message = "जैसे ही छात्र आपके वीडियो देखना शुरू करेंगे, प्रत्येक लेसन का वास्तविक प्रदर्शन यहाँ दिखेगा।"
                        )
                    }
                } else {
                    item { Text("वीडियो प्रदर्शन तुलना", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    val maxViews = grouped.values.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                    items(grouped.entries.sortedByDescending { it.value.size }) { (vidId, vEvents) ->
                        val title = creatorState.myVideos.firstOrNull { it.id == vidId }?.title ?: vidId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("${vEvents.size} व्यूज़", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { vEvents.size.toFloat() / maxViews.toFloat() },
                                    modifier = Modifier.fillMaxWidth().height(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    Button(onClick = { onNavigate(NavDestination.CreatePost) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.Campaign, null)
                        Spacer(Modifier.width(8.dp))
                        Text("नई कम्युनिटी पोस्ट / पोल बनाएँ")
                    }
                }
                if (creatorState.myChannelComments.isEmpty()) {
                    item { EmptyStateView(Icons.Filled.Comment, "अभी कोई छात्र कमेंट नहीं", "वीडियो पर आने वाले सभी प्रश्न व टिप्पणियाँ आप यहाँ से मॉडरेट कर सकते हैं।") }
                } else {
                    items(creatorState.myChannelComments, key = { "cc_${it.id}" }) { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    if (c.hidden) StatusChip("Hidden", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Text(c.text, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onModerateComment(c.id, !c.pinned, null) }) { Text(if (c.pinned) "Unpin" else "Pin करें") }
                                    TextButton(onClick = { onModerateComment(c.id, null, !c.hidden) }) { Text(if (c.hidden) "दिखाएँ" else "छुपाएँ") }
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("चैनल व सुरक्षा सेटिंग्स", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Button(onClick = { onNavigate(NavDestination.CreateChannel(channel.id)) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("चैनल जानकारी व ब्रांडिंग संपादित करें")
                            }
                            HorizontalDivider()
                            Text("वेरिफिकेशन बैज स्थिति: ${if (channel.verified) "Verified ✓" else "मानक चैनल (Admin समीक्षा के अधीन)"}", style = MaterialTheme.typography.bodySmall)
                            Text("सुरक्षा नीति: नाबालिग छात्रों की सुरक्षा हेतु व्यक्तिगत डायरेक्ट मैसेजिंग प्रतिबंधित है और सभी कमेंट्स मॉडरेशन के अधीन हैं।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider()
                            Text("Monetization (भविष्य के लिए तैयार)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            DemoModeBanner("पेड कोर्स, मेंबरशिप और भुगतान सेवाएँ अभी कानूनी, टैक्स व पेमेंट गेटवे सेटअप पूरा होने तक निष्क्रिय रखी गई हैं। वर्तमान में सभी कोर्स व सब्सक्रिप्शन 100% निःशुल्क हैं।")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditCreatorVideoDialog(
    video: FsCreatorVideo,
    onDismiss: () -> Unit,
    onSave: (title: String, videoUrl: String, visibility: String, status: String) -> Unit
) {
    var title by remember(video.id) { mutableStateOf(video.title) }
    var url by remember(video.id) { mutableStateOf(video.videoUrl) }
    var visibility by remember(video.id) { mutableStateOf(video.visibility) }
    var status by remember(video.id) { mutableStateOf(video.status) }
    val check = remember(url) { VideoUrlHelper.parse(url) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("वीडियो लिंक और सेटिंग बदलें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("शीर्षक (Title)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("YouTube / HTTPS MP4 / HLS लिंक") },
                    isError = url.isNotBlank() && (check is ParsedVideoSource.Invalid || check is ParsedVideoSource.LocalPreview),
                    supportingText = {
                        when (check) {
                            is ParsedVideoSource.YouTube -> Text("✓ मान्य YouTube लिंक", color = MaterialTheme.colorScheme.tertiary)
                            is ParsedVideoSource.DirectStream -> Text("✓ मान्य HTTPS वीडियो लिंक", color = MaterialTheme.colorScheme.tertiary)
                            is ParsedVideoSource.LocalPreview -> Text("सार्वजनिक प्लेबैक के लिए YouTube/HTTPS लिंक डालें।")
                            is ParsedVideoSource.Invalid -> Text(check.reasonHi)
                            ParsedVideoSource.Empty -> Text("वीडियो चलाने के लिए लिंक जोड़ें।")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLIC", "UNLISTED", "PRIVATE").forEach { v ->
                        FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val statuses = if (video.kind == "LIVE") listOf("LIVE_NOW", "PUBLISHED", "SCHEDULED", "DRAFT") else listOf("PUBLISHED", "DRAFT")
                    statuses.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, url, visibility, status) },
                enabled = title.trim().length >= 2 && !(url.isNotBlank() && (check is ParsedVideoSource.Invalid || check is ParsedVideoSource.LocalPreview))
            ) { Text("सेव करें") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}

