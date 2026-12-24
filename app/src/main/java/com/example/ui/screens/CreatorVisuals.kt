package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.StatusChip
import com.example.ui.model.NavDestination

@Composable
fun creatorBannerBrush(themeKey: String): Brush {
    val cs = MaterialTheme.colorScheme
    return when (themeKey.lowercase()) {
        "emerald" -> Brush.linearGradient(listOf(cs.tertiary, cs.primary.copy(alpha = 0.85f)))
        "amber" -> Brush.linearGradient(listOf(cs.secondary, cs.primary.copy(alpha = 0.9f)))
        "crimson" -> Brush.linearGradient(listOf(cs.error, cs.secondary))
        "teal" -> Brush.linearGradient(listOf(cs.tertiary, cs.secondaryContainer.copy(alpha = 0.9f)))
        "slate" -> Brush.linearGradient(listOf(cs.inverseSurface, cs.primary))
        else -> Brush.linearGradient(listOf(cs.primary, cs.tertiary))
    }
}

@Composable
fun CreatorVideoCard(
    video: FsCreatorVideo,
    onWatch: () -> Unit,
    onOpenChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onWatch)
            .testTag("creator_video_card_${video.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column {
            // Styled Video Thumbnail Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(creatorBannerBrush(video.thumbnailKey))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (video.kind == "LIVE") Icons.Filled.LiveTv else Icons.Filled.PlayArrow,
                        contentDescription = "Play lesson",
                        tint = if (video.status == "LIVE_NOW") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (video.status == "LIVE_NOW") {
                        StatusChip("● LIVE", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
                    } else if (video.kind == "SHORT") {
                        StatusChip("SHORT", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary)
                    } else if (video.status == "SCHEDULED") {
                        StatusChip("आगामी", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    StatusChip(
                        video.language,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = video.durationLabel.ifBlank { "10:00" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenChannel),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(creatorBannerBrush(video.thumbnailKey)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            video.channelName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${video.channelName} • @${video.channelHandle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            listOfNotNull(
                                video.subject.takeIf { it.isNotBlank() },
                                video.chapter.takeIf { it.isNotBlank() },
                                video.educationLevel.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreatorChannelCard(
    channel: FsChannel,
    videoCount: Int,
    isSubscribed: Boolean,
    isOwner: Boolean,
    onOpen: () -> Unit,
    onToggleSubscribe: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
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
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(creatorBannerBrush(channel.avatarTheme)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    channel.channelName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        channel.channelName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel.verified) {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "Verified educator",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    "@${channel.handle} • ${channel.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${channel.language} • $videoCount वीडियो",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            if (!isOwner) {
                Button(
                    onClick = onToggleSubscribe,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = if (isSubscribed) ButtonDefaults.outlinedButtonColors() else ButtonDefaults.buttonColors(),
                    border = if (isSubscribed) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text(if (isSubscribed) "Subscribed" else "Subscribe", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                OutlinedButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("मेरा चैनल")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHubBottomSheet(
    hasChannel: Boolean,
    onDismiss: () -> Unit,
    onSelect: (NavDestination) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (hasChannel) "नया शैक्षणिक कंटेंट बनाएँ" else "अपना टीचिंग चैनल शुरू करें",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (hasChannel) "Student Hubs पर अपने छात्रों को पढ़ाने का तरीका चुनें:"
                else "वीडियो, Shorts, Live या कोर्स पब्लिश करने के लिए पहले 1 मिनट में अपना फ्री चैनल बनाएँ।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!hasChannel) {
                Button(
                    onClick = { onDismiss(); onSelect(NavDestination.CreateChannel()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_sheet_make_channel_btn")
                ) {
                    Icon(Icons.Filled.AddCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Your Teaching Channel")
                }
            }

            CreateOptionRow(Icons.Filled.VideoCall, "Upload Educational Video", "लंबे लेक्चर, नोट्स, चैप्टर और क्विज़ के साथ") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.UploadVideo("VIDEO") else NavDestination.CreateChannel())
            }
            CreateOptionRow(Icons.Filled.Bolt, "Create Short Video", "त्वरित कॉन्सेप्ट व फॉर्मूला रिवीज़न (60 सेकंड)") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.UploadVideo("SHORT") else NavDestination.CreateChannel())
            }
            CreateOptionRow(Icons.Filled.LiveTv, "Go Live", "लाइव क्लास शेड्यूल या शुरू करें") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.UploadVideo("LIVE") else NavDestination.CreateChannel())
            }
            CreateOptionRow(Icons.Filled.PlaylistAdd, "Create Playlist", "वीडियो को क्रम में अध्यायवार सजाएँ") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.CreatePlaylist else NavDestination.CreateChannel())
            }
            CreateOptionRow(Icons.Filled.School, "Create Course", "मॉड्यूल, चैप्टर, नोट्स और क्विज़ वाला कोर्स") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.CreateCourse else NavDestination.CreateChannel())
            }
            CreateOptionRow(Icons.Filled.Campaign, "Create Community Post", "घोषणा, प्रश्न या पोल साझा करें") {
                onDismiss(); onSelect(if (hasChannel) NavDestination.CreatePost else NavDestination.CreateChannel())
            }
        }
    }
}

@Composable
private fun CreateOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ReportContentDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    var selectedReason by remember { mutableStateOf("SPAM") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("सुरक्षा रिपोर्ट: $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("कृपया रिपोर्ट का कारण चुनें। यह केवल Admin टीम को दिखाई देगा।", style = MaterialTheme.typography.bodySmall)
                REPORT_REASONS.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { selectedReason = key },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedReason == key, onClick = { selectedReason = key })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("अतिरिक्त जानकारी (वैकल्पिक)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details); onDismiss() }) {
                Text("रिपोर्ट भेजें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
