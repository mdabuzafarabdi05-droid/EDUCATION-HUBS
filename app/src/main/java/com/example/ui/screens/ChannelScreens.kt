package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun CreateEditChannelScreen(
    existingChannel: FsChannel?,
    isSubmitting: Boolean,
    onCreate: (handle: String, name: String, desc: String, lang: String, cat: String, spec: String, level: String, social: String, avatarTheme: String, bannerTheme: String) -> Unit,
    onUpdate: (channelId: String, name: String, desc: String, lang: String, cat: String, spec: String, level: String, social: String, avatarTheme: String, bannerTheme: String, commentsOn: Boolean, isPublic: Boolean) -> Unit
) {
    var channelName by remember(existingChannel) { mutableStateOf(existingChannel?.channelName.orEmpty()) }
    var handle by remember(existingChannel) { mutableStateOf(existingChannel?.handle.orEmpty()) }
    var description by remember(existingChannel) { mutableStateOf(existingChannel?.description.orEmpty()) }
    var language by remember(existingChannel) { mutableStateOf(existingChannel?.language ?: "Hindi") }
    var category by remember(existingChannel) { mutableStateOf(existingChannel?.category ?: "Mathematics") }
    var specialization by remember(existingChannel) { mutableStateOf(existingChannel?.specialization.orEmpty()) }
    var educationLevel by remember(existingChannel) { mutableStateOf(existingChannel?.educationLevel ?: EDUCATION_LEVELS.first()) }
    var socialLink by remember(existingChannel) { mutableStateOf(existingChannel?.socialLink.orEmpty()) }
    var themeKey by remember(existingChannel) { mutableStateOf(existingChannel?.bannerTheme ?: "indigo") }
    var commentsEnabled by remember(existingChannel) { mutableStateOf(existingChannel?.commentsEnabled ?: true) }
    var isPublic by remember(existingChannel) { mutableStateOf(existingChannel?.isPublic ?: true) }

    val previewHandle = sanitizeHandle(handle)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .background(creatorBannerBrush(themeKey))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.BottomStart),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(channelName.take(1).ifBlank { "S" }.uppercase(), color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(channelName.ifBlank { "आपका चैनल नाम" }, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Student Hubs / @${previewHandle.ifBlank { "your_handle" }}", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        if (existingChannel == null) "एक ही खाते से आप Student और Teacher/Creator दोनों भूमिकाएँ साथ चला सकते हैं।"
                        else "अपनी चैनल ब्रांडिंग और जानकारी अपडेट करें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = channelName,
                onValueChange = { channelName = it },
                label = { Text("Channel Name (चैनल का नाम)") },
                modifier = Modifier.fillMaxWidth().testTag("channel_name_input"),
                singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = handle,
                onValueChange = { if (existingChannel == null) handle = it },
                enabled = existingChannel == null,
                label = { Text("Unique Handle (@username)") },
                supportingText = {
                    Text(
                        if (existingChannel == null) "पूर्वावलोकन: @$previewHandle (कम से कम 3 अक्षर, a-z, 0-9, _)"
                        else "सुरक्षा कारणों से चैनल हैंडल स्थायी रहता है।"
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("channel_handle_input"),
                singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Channel Description (आप क्या पढ़ाते हैं?)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }
        item {
            Text("चैनल थीम / बैनर रंग चुनें", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CHANNEL_THEME_OPTIONS) { (k, lbl) ->
                    FilterChip(selected = themeKey == k, onClick = { themeKey = k }, label = { Text(lbl) })
                }
            }
        }
        item {
            Text("मुख्य विषय श्रेणी (Category)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CREATOR_CATEGORIES) { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
        }
        item {
            Text("शिक्षण भाषा (Teaching Language)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TEACHING_LANGUAGES) { lang ->
                    FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                }
            }
        }
        item {
            Text("शिक्षा स्तर (Education Level)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EDUCATION_LEVELS) { lvl ->
                    FilterChip(selected = educationLevel == lvl, onClick = { educationLevel = lvl }, label = { Text(lvl) })
                }
            }
        }
        item {
            OutlinedTextField(
                value = specialization,
                onValueChange = { specialization = it },
                label = { Text("Subject Specialization (उदा: Trigonometry, Organic Chemistry)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = socialLink,
                onValueChange = { socialLink = it },
                label = { Text("Optional Social Link (केवल https://)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        if (existingChannel != null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("वीडियो कमेंट्स सक्षम रखें", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = commentsEnabled, onCheckedChange = { commentsEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("चैनल सार्वजनिक (Public) रखें", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
            }
        }

        item {
            Button(
                onClick = {
                    if (existingChannel == null) {
                        onCreate(handle, channelName, description, language, category, specialization, educationLevel, socialLink, themeKey, themeKey)
                    } else {
                        onUpdate(existingChannel.id, channelName, description, language, category, specialization, educationLevel, socialLink, themeKey, themeKey, commentsEnabled, isPublic)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("channel_save_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(if (existingChannel == null) "अपना टीचिंग चैनल बनाएँ" else "चैनल बदलाव सहेजें")
                }
            }
        }
    }
}

@Composable
fun PublicChannelPageScreen(
    channelId: String,
    creatorState: CreatorUiState,
    currentUid: String?,
    onNavigate: (NavDestination) -> Unit,
    onToggleSubscribe: (FsChannel) -> Unit,
    onVotePoll: (FsCommunityPost, Int) -> Unit,
    onReport: (String, String, String, String) -> Unit
) {
    val channel = creatorState.publicChannels.firstOrNull { it.id == channelId }
        ?: creatorState.myChannels.firstOrNull { it.id == channelId }

    if (channel == null) {
        EmptyStateView(
            icon = Icons.Filled.PersonSearch,
            title = "चैनल नहीं मिला",
            message = "यह चैनल अभी निजी हो सकता है या हटाया गया है।"
        )
        return
    }

    val isOwner = currentUid != null && channel.ownerUid == currentUid
    val isSubscribed = channel.id in creatorState.subscribedChannelIds
    val sourceVideos = if (isOwner) creatorState.myVideos.filter { it.channelId == channel.id }
    else creatorState.publicVideos.filter { it.channelId == channel.id }

    val videos = sourceVideos.filter { it.kind == "VIDEO" }
    val shorts = sourceVideos.filter { it.kind == "SHORT" }
    val lives = sourceVideos.filter { it.kind == "LIVE" }
    val playlists = (if (isOwner) creatorState.myPlaylists else creatorState.publicPlaylists).filter { it.channelId == channel.id }
    val courses = (if (isOwner) creatorState.myCourses else creatorState.publicCourses).filter { it.channelId == channel.id }
    val posts = creatorState.publicPosts.filter { it.channelId == channel.id }

    var selectedTab by remember { mutableStateOf(0) }
    var showReport by remember { mutableStateOf(false) }

    if (showReport) {
        ReportContentDialog(
            targetLabel = "@${channel.handle}",
            onDismiss = { showReport = false },
            onSubmit = { reason, details -> onReport("CHANNEL", channel.id, reason, details) }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner & Header
        item {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(creatorBannerBrush(channel.bannerTheme))
                        .padding(16.dp)
                ) {
                    StatusChip(
                        "Student Hubs / @${channel.handle}",
                        Color.Black.copy(alpha = 0.35f),
                        Color.White,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    if (!isOwner) {
                        IconButton(
                            onClick = { showReport = true },
                            modifier = Modifier.align(Alignment.TopEnd).size(48.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report channel", tint = Color.White)
                        }
                    }
                }
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(creatorBannerBrush(channel.avatarTheme)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(channel.channelName.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(channel.channelName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                if (channel.verified) {
                                    Icon(Icons.Filled.Verified, contentDescription = "Verified educator", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                "@${channel.handle} • ${creatorState.subscriberCountFor(channel.id)} सब्सक्राइबर्स • ${sourceVideos.size} वीडियो",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("${channel.category} • ${channel.language} • ${channel.educationLevel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (isOwner) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onNavigate(NavDestination.CreatorStudio) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text("Creator Studio")
                            }
                            OutlinedButton(onClick = { onNavigate(NavDestination.CreateChannel(channel.id)) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text("ब्रांडिंग बदलें")
                            }
                        }
                    } else {
                        Button(
                            onClick = { onToggleSubscribe(channel) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("channel_subscribe_btn"),
                            colors = if (isSubscribed) ButtonDefaults.outlinedButtonColors() else ButtonDefaults.buttonColors(),
                            border = if (isSubscribed) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                        ) {
                            Text(if (isSubscribed) "Subscribed ✓ (फ्री)" else "Subscribe करें (निःशुल्क)")
                        }
                    }
                }
            }
        }

        // 7 Channel Tabs
        item {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                listOf("Videos (${videos.size})", "Shorts (${shorts.size})", "Playlists (${playlists.size})", "Courses (${courses.size})", "Live (${lives.size})", "Community (${posts.size})", "About")
                    .forEachIndexed { idx, label ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                    }
            }
        }

        when (selectedTab) {
            0 -> {
                if (videos.isEmpty()) item { EmptyStateView(Icons.Filled.VideoLibrary, "अभी कोई वीडियो नहीं", "नए लेक्चर जल्द जुड़ेंगे।") }
                else items(videos, key = { "cv_${it.id}" }) { v ->
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        CreatorVideoCard(v, { onNavigate(NavDestination.VideoWatch(v.id)) }, {})
                    }
                }
            }
            1 -> {
                if (shorts.isEmpty()) item { EmptyStateView(Icons.Filled.Bolt, "अभी कोई Shorts नहीं", "तेज़ रिवीज़न Shorts जल्द जुड़ेंगे।") }
                else items(shorts, key = { "cs_${it.id}" }) { v ->
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        CreatorVideoCard(v, { onNavigate(NavDestination.VideoWatch(v.id)) }, {})
                    }
                }
            }
            2 -> {
                if (playlists.isEmpty()) item { EmptyStateView(Icons.Filled.PlaylistPlay, "अभी कोई प्लेलिस्ट नहीं", "शिक्षक जल्द अध्यायवार प्लेलिस्ट जोड़ेंगे।") }
                else items(playlists, key = { "cp_${it.id}" }) { pl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onNavigate(NavDestination.PlaylistDetail(pl.id)) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(pl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${pl.videoIds.size} वीडियो • ${pl.visibility}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            3 -> {
                if (courses.isEmpty()) item { EmptyStateView(Icons.Filled.School, "अभी कोई कोर्स नहीं", "संरचित निःशुल्क कोर्स जल्द जुड़ेंगे।") }
                else items(courses, key = { "cc_${it.id}" }) { c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onNavigate(NavDestination.CreatorCourseDetail(c.id)) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusChip("निःशुल्क कोर्स • ${c.subject}", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(c.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            4 -> {
                if (lives.isEmpty()) item { EmptyStateView(Icons.Filled.LiveTv, "अभी कोई लाइव क्लास नहीं", "आगामी कक्षाएँ यहाँ दिखेंगी।") }
                else items(lives, key = { "cl_${it.id}" }) { v ->
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        CreatorVideoCard(v, { onNavigate(NavDestination.VideoWatch(v.id)) }, {})
                    }
                }
            }
            5 -> {
                if (posts.isEmpty()) item { EmptyStateView(Icons.Filled.Campaign, "कोई कम्युनिटी पोस्ट नहीं", "घोषणाएँ और पोल यहाँ दिखेंगे।") }
                else items(posts, key = { "cpo_${it.id}" }) { post ->
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        CommunityPostCard(post, creatorState.myPollVotes.firstOrNull { it.postId == post.id }?.optionIndex?.toInt(), { onVotePoll(post, it) }, {})
                    }
                }
            }
            6 -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("चैनल परिचय (About)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(channel.description.ifBlank { "इस शिक्षक ने अभी विवरण नहीं जोड़ा है।" }, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider()
                            Text("विषय: ${channel.category}", style = MaterialTheme.typography.bodySmall)
                            Text("विशेषता: ${channel.specialization.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                            Text("भाषा: ${channel.language}", style = MaterialTheme.typography.bodySmall)
                            Text("स्तर: ${channel.educationLevel}", style = MaterialTheme.typography.bodySmall)
                            if (channel.socialLink.isNotBlank()) Text("लिंक: ${channel.socialLink}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                if (channel.verified) "✓ एडमिन टीम द्वारा सत्यापित शिक्षक चैनल"
                                else "नोट: वेरिफिकेशन बैज केवल पात्रता सत्यापन के बाद Admin द्वारा दिया जाता है।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
