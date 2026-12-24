package com.example.ui.screens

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun ExploreDiscoveryScreen(
    creatorState: CreatorUiState,
    currentUid: String?,
    onNavigate: (NavDestination) -> Unit,
    onToggleSubscribe: (FsChannel) -> Unit,
    onOpenCreateChannel: () -> Unit,
    onClearLoadError: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL | VIDEOS | SHORTS | LIVE | COURSES | CHANNELS

    val filteredVideos = remember(creatorState.publicVideos, search, selectedCategory, selectedFilter) {
        val q = search.trim().lowercase()
        creatorState.publicVideos.filter { v ->
            val matchCat = selectedCategory == "All" ||
                v.subject.equals(selectedCategory, true) ||
                v.tags.any { it.equals(selectedCategory, true) }
            val matchFilter = when (selectedFilter) {
                "VIDEOS" -> v.kind == "VIDEO"
                "SHORTS" -> v.kind == "SHORT"
                "LIVE" -> v.kind == "LIVE"
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                v.title.lowercase().contains(q) ||
                v.channelName.lowercase().contains(q) ||
                v.channelHandle.lowercase().contains(q) ||
                v.subject.lowercase().contains(q) ||
                v.chapter.lowercase().contains(q) ||
                v.topic.lowercase().contains(q) ||
                v.language.lowercase().contains(q)
            matchCat && matchFilter && matchQuery
        }
    }

    val filteredChannels = remember(creatorState.publicChannels, search, selectedCategory) {
        val q = search.trim().lowercase()
        creatorState.publicChannels.filter { ch ->
            val matchCat = selectedCategory == "All" || ch.category.equals(selectedCategory, true)
            val matchQuery = q.isEmpty() ||
                ch.channelName.lowercase().contains(q) ||
                ch.handle.lowercase().contains(q) ||
                ch.category.lowercase().contains(q) ||
                ch.specialization.lowercase().contains(q) ||
                ch.language.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero CTA banner to launch a Teaching Channel
        if (creatorState.myPrimaryChannel == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "पढ़ने के साथ-साथ पढ़ाएँ भी!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "एक ही खाते से अपना फ्री टीचिंग चैनल बनाएँ और बिहार बोर्ड व अन्य विषयों के वीडियो साझा करें।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(
                            onClick = onOpenCreateChannel,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("explore_create_channel_btn")
                        ) {
                            Text("चैनल बनाएँ")
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("शिक्षक, @हैंडल, विषय, चैप्टर या भाषा खोजें...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().testTag("explore_search_input")
            )
        }

        // Content Type Chips
        item {
            val types = listOf(
                "ALL" to "सब कुछ",
                "VIDEOS" to "वीडियो",
                "SHORTS" to "Shorts",
                "LIVE" to "Live क्लास",
                "COURSES" to "कोर्स",
                "CHANNELS" to "शिक्षक चैनल"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = {
                            if (key == "SHORTS" && creatorState.publicVideos.any { it.kind == "SHORT" }) {
                                onNavigate(NavDestination.Shorts)
                            } else {
                                selectedFilter = key
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Subject Category Chips
        item {
            val cats = listOf("All") + CREATOR_CATEGORIES
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { cat ->
                    SuggestionChip(
                        onClick = { selectedCategory = cat },
                        label = { Text(if (cat == "All") "सभी विषय" else cat) },
                        colors = if (selectedCategory == cat) {
                            SuggestionChipDefaults.suggestionChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        } else SuggestionChipDefaults.suggestionChipColors()
                    )
                }
            }
        }

        // Honest Error Banner (never hide Firestore failures)
        if (!creatorState.loadError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(creatorState.loadError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearLoadError) { Text("बंद") }
                    }
                }
            }
        }

        // Loading indicator
        if (creatorState.isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        // Always surface the signed-in user's own uploaded videos right at the top (even DRAFT/UNLISTED)
        if (currentUid != null && creatorState.myVideos.isNotEmpty() && selectedFilter in setOf("ALL", "VIDEOS", "SHORTS", "LIVE")) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("मेरे अपलोड किए गए वीडियो (${creatorState.myVideos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { onNavigate(NavDestination.CreatorStudio) }) {
                        Text("Studio में देखें")
                    }
                }
            }
            items(creatorState.myVideos.take(3), key = { "my_top_${it.id}" }) { vid ->
                CreatorVideoCard(
                    video = vid,
                    onWatch = { onNavigate(NavDestination.VideoWatch(vid.id)) },
                    onOpenChannel = { onNavigate(NavDestination.ChannelPage(vid.channelId)) }
                )
            }
        }

        // Live & Upcoming Banner
        val liveNow = filteredVideos.filter { it.kind == "LIVE" && it.status == "LIVE_NOW" }
        if (liveNow.isNotEmpty() && selectedFilter in setOf("ALL", "LIVE")) {
            item {
                Text("● अभी लाइव चल रही कक्षाएँ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            }
            items(liveNow, key = { "live_${it.id}" }) { vid ->
                CreatorVideoCard(
                    video = vid,
                    onWatch = { onNavigate(NavDestination.VideoWatch(vid.id)) },
                    onOpenChannel = { onNavigate(NavDestination.ChannelPage(vid.channelId)) }
                )
            }
        }

        // Channels Section
        if (selectedFilter in setOf("ALL", "CHANNELS")) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("नए व लोकप्रिय शिक्षक चैनल", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${filteredChannels.size} चैनल", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (filteredChannels.isEmpty() && !creatorState.isLoading) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.Groups,
                        title = "अभी कोई सार्वजनिक चैनल नहीं मिला",
                        message = "सबसे पहले अपना टीचिंग चैनल बनाकर छात्रों को पढ़ाना शुरू करें!"
                    )
                }
            } else {
                items(filteredChannels, key = { "ch_${it.id}" }) { ch ->
                    CreatorChannelCard(
                        channel = ch,
                        videoCount = creatorState.videoCountFor(ch.id),
                        isSubscribed = ch.id in creatorState.subscribedChannelIds,
                        isOwner = currentUid != null && ch.ownerUid == currentUid,
                        onOpen = { onNavigate(NavDestination.ChannelPage(ch.id)) },
                        onToggleSubscribe = { onToggleSubscribe(ch) }
                    )
                }
            }
        }

        // Creator Courses Section
        if (selectedFilter in setOf("ALL", "COURSES") && creatorState.publicCourses.isNotEmpty()) {
            item {
                Text("संरचित निःशुल्क कोर्स", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(creatorState.publicCourses, key = { "cc_${it.id}" }) { course ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(NavDestination.CreatorCourseDetail(course.id)) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusChip("निःशुल्क कोर्स • ${course.subject}", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(course.durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(course.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${course.channelName} • @${course.channelHandle} • ${course.language}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (course.description.isNotBlank()) {
                            Text(course.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Educational Videos Feed
        if (selectedFilter in setOf("ALL", "VIDEOS", "SHORTS", "LIVE")) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("हाल ही में अपलोड किए गए लेसन", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (creatorState.publicVideos.any { it.kind == "SHORT" }) {
                        TextButton(onClick = { onNavigate(NavDestination.Shorts) }) {
                            Icon(Icons.Filled.Bolt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Shorts देखें")
                        }
                    }
                }
            }
            if (filteredVideos.isEmpty() && !creatorState.isLoading) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.VideoLibrary,
                        title = "कोई वीडियो नहीं मिला",
                        message = "दूसरा विषय/खोज शब्द आज़माएँ या Create (+) बटन से अपना पहला शैक्षणिक वीडियो साझा करें।"
                    )
                }
            } else {
                items(filteredVideos, key = { "v_${it.id}" }) { vid ->
                    CreatorVideoCard(
                        video = vid,
                        onWatch = { onNavigate(NavDestination.VideoWatch(vid.id)) },
                        onOpenChannel = { onNavigate(NavDestination.ChannelPage(vid.channelId)) }
                    )
                }
            }
        }
    }
}

@Composable
fun SubscriptionsFeedScreen(
    creatorState: CreatorUiState,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onNavigate: (NavDestination) -> Unit,
    onVotePoll: (FsCommunityPost, Int) -> Unit
) {
    if (!isSignedIn) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateView(
                icon = Icons.Filled.Subscriptions,
                title = "अपने पसंदीदा शिक्षकों को फॉलो करें",
                message = "किसी भी चैनल को फ्री Subscribe करने और उनके नए वीडियो व कम्युनिटी पोस्ट देखने के लिए साइन इन करें।"
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSignInClick, modifier = Modifier.height(48.dp)) {
                Text("Google से साइन इन करें")
            }
        }
        return
    }

    val subIds = creatorState.subscribedChannelIds
    val feedVideos = creatorState.publicVideos.filter { it.channelId in subIds }
    val feedPosts = creatorState.publicPosts.filter { it.channelId in subIds }
    val subChannels = creatorState.publicChannels.filter { it.id in subIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (subChannels.isEmpty()) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyStateView(
                        icon = Icons.Filled.Subscriptions,
                        title = "अभी कोई सब्सक्रिप्शन नहीं",
                        message = "Explore पर जाकर शिक्षकों के चैनल फ्री में Subscribe करें!"
                    )
                    Button(onClick = { onNavigate(NavDestination.Explore) }, modifier = Modifier.height(48.dp)) {
                        Text("शिक्षक चैनल खोजें")
                    }
                }
            }
        } else {
            item {
                Text("सब्सक्राइब्ड चैनल (${subChannels.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(subChannels, key = { it.id }) { ch ->
                        AssistChip(
                            onClick = { onNavigate(NavDestination.ChannelPage(ch.id)) },
                            label = { Text(ch.channelName) },
                            leadingIcon = { Icon(Icons.Filled.Person, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
            if (feedVideos.isNotEmpty()) {
                item { Text("नए लेक्चर और लाइव कक्षाएँ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(feedVideos, key = { "sub_v_${it.id}" }) { vid ->
                    CreatorVideoCard(
                        video = vid,
                        onWatch = { onNavigate(NavDestination.VideoWatch(vid.id)) },
                        onOpenChannel = { onNavigate(NavDestination.ChannelPage(vid.channelId)) }
                    )
                }
            }
            if (feedPosts.isNotEmpty()) {
                item { Text("शिक्षकों के कम्युनिटी पोस्ट व पोल", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(feedPosts, key = { "sub_p_${it.id}" }) { post ->
                    CommunityPostCard(
                        post = post,
                        myVoteIndex = creatorState.myPollVotes.firstOrNull { it.postId == post.id }?.optionIndex?.toInt(),
                        onVote = { idx -> onVotePoll(post, idx) },
                        onOpenChannel = { onNavigate(NavDestination.ChannelPage(post.channelId)) }
                    )
                }
            }
        }
    }
}

@Composable
fun CreatorLibraryScreen(
    creatorState: CreatorUiState,
    isSignedIn: Boolean,
    onSignInClick: () -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    if (!isSignedIn) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateView(
                icon = Icons.Filled.VideoLibrary,
                title = "आपकी व्यक्तिगत लाइब्रेरी",
                message = "सहेजे गए वीडियो, प्लेलिस्ट, फॉलो किए गए कोर्स और सीखने की प्रगति देखने के लिए साइन इन करें।"
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSignInClick, modifier = Modifier.height(48.dp)) {
                Text("Google से साइन इन करें")
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Enrolled Free Courses Progress
        item {
            Text("मेरी कोर्स प्रगति (${creatorState.myEnrollments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (creatorState.myEnrollments.isEmpty()) {
            item {
                Text("अभी आपने किसी क्रिएटर कोर्स में पाठ शुरू नहीं किया है।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(creatorState.myEnrollments, key = { it.id }) { enr ->
                val course = creatorState.publicCourses.firstOrNull { it.id == enr.courseId }
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(NavDestination.CreatorCourseDetail(enr.courseId)) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(course?.title ?: "Course", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { (enr.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text("${enr.progressPercent}% पूर्ण • ${enr.completedLessonIds.size} पाठ पूरे", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Saved Videos / Shorts / Playlists
        item {
            Text("सहेजे गए वीडियो व प्लेलिस्ट (${creatorState.mySavedItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (creatorState.mySavedItems.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.BookmarkBorder,
                    title = "लाइब्रेरी खाली है",
                    message = "किसी भी वीडियो या प्लेलिस्ट को 'Save' करें ताकि बाद में जल्दी पढ़ सकें।"
                )
            }
        } else {
            items(creatorState.mySavedItems, key = { it.id }) { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (item.itemType == "PLAYLIST") onNavigate(NavDestination.PlaylistDetail(item.itemId))
                        else onNavigate(NavDestination.VideoWatch(item.itemId))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            if (item.itemType == "PLAYLIST") Icons.Filled.PlaylistPlay else Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(Modifier.weight(1f)) {
                            Text(item.title.ifBlank { item.itemId }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.itemType} • @${item.channelHandle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }
        }

        // Shortcut to existing Student Hubs learning systems
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("क्लासरूम और अभ्यास शॉर्टकट", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onNavigate(NavDestination.RecordedClasses) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("बैच वीडियो")
                }
                OutlinedButton(onClick = { onNavigate(NavDestination.NotesPdfs) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("नोट्स / PDF")
                }
            }
        }
    }
}

@Composable
fun CommunityPostCard(
    post: FsCommunityPost,
    myVoteIndex: Int?,
    onVote: (Int) -> Unit,
    onOpenChannel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onOpenChannel),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${post.channelName} • @${post.channelHandle}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                StatusChip(post.postType, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
            }
            if (post.title.isNotBlank()) {
                Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(post.body, style = MaterialTheme.typography.bodyMedium)
            if (post.postType == "POLL" && post.pollOptions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    post.pollOptions.forEachIndexed { idx, opt ->
                        val selected = myVoteIndex == idx
                        OutlinedButton(
                            onClick = { onVote(idx) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors()
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(opt)
                                if (selected) Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
