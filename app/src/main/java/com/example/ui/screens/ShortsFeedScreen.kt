package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FsChannel
import com.example.data.FsCreatorVideo
import com.example.ui.components.EmbeddedVideoPlayer
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination
import com.example.ui.state.CreatorUiState

@Composable
fun ShortsFeedScreen(
    creatorState: CreatorUiState,
    onNavigate: (NavDestination) -> Unit,
    onToggleLike: (FsCreatorVideo) -> Unit,
    onToggleSave: (FsCreatorVideo) -> Unit,
    onToggleSubscribe: (FsChannel) -> Unit
) {
    val shorts = remember(creatorState.publicVideos) {
        creatorState.publicVideos.filter { it.kind == "SHORT" }
    }
    if (shorts.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateView(
                icon = Icons.Filled.Bolt,
                title = "अभी कोई शैक्षणिक Short उपलब्ध नहीं है",
                message = "60 सेकंड के सूत्र, परिभाषा या ट्रिक्स वाला अपना पहला Short वीडियो बनाएँ!"
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onNavigate(NavDestination.UploadVideo("SHORT")) }, modifier = Modifier.height(48.dp)) {
                Text("पहला Short बनाएँ")
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { shorts.size })
    val context = LocalContext.current

    VerticalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { page ->
        val short = shorts[page]
        val liked = short.id in creatorState.likedVideoIds
        val saved = "SHORT:${short.id}" in creatorState.savedIds
        val channel = creatorState.publicChannels.firstOrNull { it.id == short.channelId }
        val subscribed = short.channelId in creatorState.subscribedChannelIds

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(creatorBannerBrush(short.thumbnailKey))
        ) {
            // Centered Embedded Player for current active Short
            if (pagerState.currentPage == page && short.videoUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .align(Alignment.Center)
                ) {
                    EmbeddedVideoPlayer(
                        resourceUrl = short.videoUrl,
                        title = short.title,
                        height = 360.dp
                    )
                }
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                    Text(short.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Minimal right-hand action column (48dp touch targets)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortActionIcon(
                    icon = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = "Like",
                    tint = if (liked) MaterialTheme.colorScheme.error else Color.White
                ) { onToggleLike(short) }
                ShortActionIcon(
                    icon = Icons.Filled.Comment,
                    label = "Comments"
                ) { onNavigate(NavDestination.VideoWatch(short.id)) }
                ShortActionIcon(
                    icon = if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    label = "Save"
                ) { onToggleSave(short) }
                ShortActionIcon(
                    icon = Icons.Filled.Share,
                    label = "Share"
                ) {
                    try {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${short.title} — Student Hubs / @${short.channelHandle}\n${short.videoUrl}")
                        }
                        context.startActivity(Intent.createChooser(send, "Share Short"))
                    } catch (_: Exception) {}
                }
            }

            // Bottom left creator info & description
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.78f)
                    .padding(start = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable { onNavigate(NavDestination.ChannelPage(short.channelId)) }
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(short.channelName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text("@${short.channelHandle}", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (channel != null) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clickable { onToggleSubscribe(channel) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (subscribed) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                if (subscribed) "Subscribed" else "Subscribe",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Text(short.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (short.description.isNotBlank()) {
                    Text(short.description, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                StatusChip("${short.subject} • ${short.language}", Color.Black.copy(alpha = 0.45f), Color.White)
            }
        }
    }
}

@Composable
private fun ShortActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
        ) {
            Icon(icon, contentDescription = label, tint = tint)
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}
