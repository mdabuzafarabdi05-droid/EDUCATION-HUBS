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
import com.example.data.FsLiveChatMessage
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.model.*
import com.example.ui.state.AppUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveClassroomScreen(
    state: AppUiState,
    user: UserAccount,
    onToggleTeacherLive: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCam: () -> Unit,
    onSelectLive: (String?) -> Unit,
    onSendChat: (classId: String, batchId: String, message: String) -> Unit,
    onModerateChat: (messageId: String, pinned: Boolean?, deleted: Boolean?) -> Unit,
    onUpdateUserModeration: (batchId: String, targetUid: String, mute: Boolean?, block: Boolean?) -> Unit,
    onMarkAttendance: (classId: String, classTitle: String, batchId: String, studentUid: String, studentName: String, status: String, dateLabel: String) -> Unit,
    onNavigateAiLab: () -> Unit,
    onNavigateNotes: () -> Unit,
    onUpdateResourceUrl: ((contentId: String, resourceUrl: String) -> Unit)? = null,
    onShowMessage: (String, Boolean) -> Unit
) {
    val activeLive = state.visibleLiveClasses.firstOrNull { it.id == state.selectedLiveClassId }
        ?: state.visibleLiveClasses.firstOrNull()
    val fallbackBatch = state.visibleBatches.firstOrNull()
    val activeBatchId = activeLive?.batchId ?: fallbackBatch?.id.orEmpty()
    val activeClassId = activeLive?.id ?: "batch_room_$activeBatchId"
    val activeClassTitle = activeLive?.title ?: (fallbackBatch?.name ?: "लाइव कक्षा")
    val isTeacherOrAdmin = user.role == UserRole.TEACHER || user.role == UserRole.ADMIN

    var speakerOn by remember { mutableStateOf(true) }
    var screenSharePreview by remember { mutableStateOf(false) }
    var showEndLiveConfirm by remember { mutableStateOf(false) }
    var dvrSlider by remember { mutableFloatStateOf(1f) }
    var isPaused by remember { mutableStateOf(false) }
    var volumeSlider by remember { mutableFloatStateOf(0.8f) }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Attendance
    var showLiveLinkDialog by remember { mutableStateOf(false) }

    val batchMod = state.liveBatchModeration[activeBatchId]
    val myUid = state.liveProfile?.uid.orEmpty()
    val amMuted = !isTeacherOrAdmin && batchMod != null && (myUid in batchMod.mutedUids || myUid in batchMod.blockedUids)

    val roomMessages = remember(state.liveChatMessages, activeBatchId, activeClassId) {
        state.liveChatMessages.filter {
            !it.deleted && (it.classId == activeClassId || (activeBatchId.isNotBlank() && it.batchId == activeBatchId))
        }
    }
    val pinnedMessage = roomMessages.lastOrNull { it.pinned }
    val todayLabel = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date()) }

    val batchStudents = remember(state.liveUsers, state.liveBatches, activeBatchId) {
        val batch = state.liveBatches.firstOrNull { it.id == activeBatchId }
        if (batch == null) emptyList()
        else {
            val fromAdminList = state.liveUsers.filter { it.role == "STUDENT" && it.uid in batch.authorizedUids }
            if (fromAdminList.isNotEmpty()) fromAdminList
            else batch.authorizedUids.filter { it != batch.teacherUid }.map { uid ->
                com.example.data.FsUserProfile(uid = uid, name = "छात्र (${uid.take(6)})", role = "STUDENT")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DemoModeBanner("LIVE: YouTube Live/Unlisted या HTTPS HLS (.m3u8) लिंक से असली लाइव वीडियो, बैच चैट, मॉडरेशन और हाजिरी सक्रिय हैं। (इन-ऐप कैमरा WebRTC सर्वर अभी बाहरी विकल्प है।)")
        }

        // Studio or Student Player Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isTeacherOrAdmin) "Teacher Live Studio" else "Student Live Classroom",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(
                                label = "नेटवर्क: स्थिर",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            StatusChip(
                                label = when {
                                    isTeacherOrAdmin && state.teacherLiveActive -> "LIVE PREVIEW"
                                    !isTeacherOrAdmin && dvrSlider >= 0.98f && !isPaused -> "LIVE ROOM"
                                    else -> "PREVIEW"
                                },
                                containerColor = if ((isTeacherOrAdmin && state.teacherLiveActive) || (!isTeacherOrAdmin && dvrSlider >= 0.98f && !isPaused)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if ((isTeacherOrAdmin && state.teacherLiveActive) || (!isTeacherOrAdmin && dvrSlider >= 0.98f && !isPaused)) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingDot = true
                            )
                        }
                    }

                    // Video Stage: Real YouTube Live / HLS / MP4 player when linked, else preview stage
                    val activeUrl = activeLive?.resourceUrl.orEmpty()
                    if (activeUrl.isNotBlank()) {
                        com.example.ui.components.EmbeddedVideoPlayer(
                            resourceUrl = activeUrl,
                            title = activeClassTitle,
                            height = if (isFullscreen) 280.dp else 210.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isFullscreen) 260.dp else 176.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.inverseSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isTeacherOrAdmin && screenSharePreview -> Icons.Filled.ScreenShare
                                        isTeacherOrAdmin && !state.teacherCamOn -> Icons.Filled.VideocamOff
                                        else -> Icons.Filled.LiveTv
                                    },
                                    contentDescription = "Live classroom preview stage",
                                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    activeClassTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (isTeacherOrAdmin) {
                                        "YouTube Live / Unlisted या .m3u8 लिंक जोड़कर तुरंत असली लाइव क्लास शुरू करें"
                                    } else {
                                        "लाइव स्ट्रीम लिंक जुड़ने पर वीडियो यहाँ अपने आप चलेगा • प्रतिभागी: ${(activeLive?.viewersCount ?: batchStudents.size + 1)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    if (isTeacherOrAdmin) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(onClick = onToggleMic, modifier = Modifier.size(48.dp)) {
                                Icon(if (state.teacherMicOn) Icons.Filled.Mic else Icons.Filled.MicOff, "Toggle Mic")
                            }
                            FilledTonalIconButton(onClick = onToggleCam, modifier = Modifier.size(48.dp)) {
                                Icon(if (state.teacherCamOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff, "Toggle Camera")
                            }
                            FilledTonalIconButton(onClick = { speakerOn = !speakerOn }, modifier = Modifier.size(48.dp)) {
                                Icon(if (speakerOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, "Toggle Speaker")
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    screenSharePreview = !screenSharePreview
                                    onShowMessage("Screen Share UI टॉगल हुआ (वास्तविक स्ट्रीम Pending External)।", false)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(if (screenSharePreview) Icons.Filled.StopScreenShare else Icons.Filled.ScreenShare, "Screen Share")
                            }
                            Button(
                                onClick = {
                                    if (state.teacherLiveActive) showEndLiveConfirm = true
                                    else onToggleTeacherLive()
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("teacher_live_toggle_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.teacherLiveActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(if (state.teacherLiveActive) "End Live" else "Start Live", maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeLive != null && onUpdateResourceUrl != null) {
                                OutlinedButton(onClick = { showLiveLinkDialog = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Link, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (activeLive.resourceUrl.isBlank()) "Live लिंक जोड़ें" else "लिंक बदलें", maxLines = 1)
                                }
                            } else {
                                OutlinedButton(onClick = onNavigateNotes, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Notes / PDF साझा", maxLines = 1)
                                }
                            }
                            OutlinedButton(onClick = onNavigateAiLab, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI नोट्स बनाएँ", maxLines = 1)
                            }
                        }
                    } else {
                        // Student DVR & Player Controls
                        Slider(value = dvrSlider, onValueChange = { dvrSlider = it }, modifier = Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { dvrSlider = (dvrSlider - 0.15f).coerceAtLeast(0f) }) {
                                    Icon(Icons.Filled.Replay10, "Rewind DVR")
                                }
                                IconButton(onClick = { isPaused = !isPaused }) {
                                    Icon(if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause, "Pause or Play")
                                }
                                IconButton(onClick = { isMuted = !isMuted }) {
                                    Icon(if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, "Mute")
                                }
                                IconButton(onClick = { isFullscreen = !isFullscreen }) {
                                    Icon(if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen, "Toggle Fullscreen")
                                }
                            }
                            TextButton(onClick = {
                                dvrSlider = 1f
                                isPaused = false
                                onShowMessage("Live स्थिति पर लौट गए (DVR Preview)।", false)
                            }) { Text("● GO LIVE") }
                        }
                        if (!isMuted) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.VolumeDown, null, Modifier.size(16.dp))
                                Slider(value = volumeSlider, onValueChange = { volumeSlider = it }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Teacher Tabs: Live Chat | Attendance
        if (isTeacherOrAdmin && activeBatchId.isNotBlank()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("लाइव चैट (${roomMessages.size})") },
                        leadingIcon = { Icon(Icons.Filled.Chat, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("हाजिरी (Attendance)") },
                        leadingIcon = { Icon(Icons.Filled.HowToReg, null, Modifier.size(16.dp)) }
                    )
                }
            }
        }

        if (selectedTab == 0 || !isTeacherOrAdmin) {
            // Live Firestore Chat Panel
            if (pinnedMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PushPin, "Pinned", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("पिन संदेश • ${pinnedMessage.senderName}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(pinnedMessage.message, style = MaterialTheme.typography.bodySmall)
                            }
                            if (isTeacherOrAdmin) {
                                IconButton(onClick = { onModerateChat(pinnedMessage.id, false, null) }) {
                                    Icon(Icons.Filled.Close, "Unpin message")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        enabled = activeBatchId.isNotBlank() && !amMuted,
                        placeholder = {
                            Text(
                                when {
                                    activeBatchId.isBlank() -> "पहले कोई बैच चुनें"
                                    amMuted -> "आपकी चैट अभी म्यूट/ब्लॉक है"
                                    else -> "लाइव प्रश्न या संदेश लिखें..."
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("live_chat_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val txt = chatDraft.trim()
                            if (txt.isNotEmpty()) {
                                onSendChat(activeClassId, activeBatchId, txt)
                                chatDraft = ""
                            }
                        },
                        enabled = activeBatchId.isNotBlank() && !amMuted && chatDraft.isNotBlank(),
                        modifier = Modifier.size(48.dp).testTag("live_chat_send_btn")
                    ) {
                        Icon(Icons.Filled.Send, "Send chat message")
                    }
                }
            }

            items(roomMessages, key = { it.id }) { msg ->
                LiveChatBubble(
                    msg = msg,
                    canModerate = isTeacherOrAdmin,
                    isMuted = batchMod?.mutedUids?.contains(msg.senderUid) == true,
                    isBlocked = batchMod?.blockedUids?.contains(msg.senderUid) == true,
                    onPin = { onModerateChat(msg.id, !msg.pinned, null) },
                    onDelete = { onModerateChat(msg.id, null, true) },
                    onToggleMute = {
                        val currentlyMuted = batchMod?.mutedUids?.contains(msg.senderUid) == true
                        onUpdateUserModeration(activeBatchId, msg.senderUid, !currentlyMuted, null)
                    },
                    onToggleBlock = {
                        val currentlyBlocked = batchMod?.blockedUids?.contains(msg.senderUid) == true
                        onUpdateUserModeration(activeBatchId, msg.senderUid, null, !currentlyBlocked)
                    }
                )
            }
        } else {
            // Attendance Tab (Teacher/Admin)
            item {
                SectionHeader(
                    title = "उपस्थिति दर्ज करें ($todayLabel)",
                    subtitle = activeClassTitle
                )
            }
            if (batchStudents.isEmpty()) {
                item {
                    Text(
                        "इस बैच में अभी कोई नामांकित छात्र नहीं मिला। Admin से छात्र को बैच में Enroll करवाएँ।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(batchStudents, key = { it.uid }) { st ->
                    val existingRec = state.liveAttendance.firstOrNull {
                        it.classId == activeClassId && it.studentUid == st.uid
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(st.name, style = MaterialTheme.typography.titleSmall)
                                StatusChip(
                                    label = existingRec?.status ?: "PENDING",
                                    containerColor = when (existingRec?.status) {
                                        "PRESENT" -> MaterialTheme.colorScheme.tertiaryContainer
                                        "ABSENT" -> MaterialTheme.colorScheme.errorContainer
                                        "LATE" -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = when (existingRec?.status) {
                                        "PRESENT" -> MaterialTheme.colorScheme.onTertiaryContainer
                                        "ABSENT" -> MaterialTheme.colorScheme.error
                                        "LATE" -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("PRESENT", "LATE", "ABSENT").forEach { code ->
                                    val selected = existingRec?.status == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onMarkAttendance(activeClassId, activeClassTitle, activeBatchId, st.uid, st.name, code, todayLabel)
                                        },
                                        label = { Text(code) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Live Classes Selector
        if (state.visibleLiveClasses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "सभी निर्धारित लाइव कक्षाएँ",
                    subtitle = "क्लास चुनते ही उसका चैट रूम और उपस्थिति खुल जाएगी"
                )
            }
            items(state.visibleLiveClasses, key = { it.id }) { lc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelectLive(lc.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (lc.id == activeLive?.id) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lc.title, style = MaterialTheme.typography.titleSmall)
                            Text("${lc.subject} • ${lc.batchName} • ${lc.scheduleTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.PlayCircle, "Open class room", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showEndLiveConfirm) {
        AlertDialog(
            onDismissRequest = { showEndLiveConfirm = false },
            title = { Text("लाइव क्लास समाप्त करें?") },
            text = { Text("क्या आप वाकई इस Live Studio सत्र को बंद करना चाहते हैं? चैट और उपस्थिति सुरक्षित सहेजी रहेगी।") },
            confirmButton = {
                Button(
                    onClick = {
                        showEndLiveConfirm = false
                        onToggleTeacherLive()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("हाँ, समाप्त करें") }
            },
            dismissButton = {
                TextButton(onClick = { showEndLiveConfirm = false }) { Text("जारी रखें") }
            }
        )
    }

    if (showLiveLinkDialog && activeLive != null && onUpdateResourceUrl != null) {
        var liveUrlDraft by remember(activeLive.id) { mutableStateOf(activeLive.resourceUrl) }
        val liveParsed = remember(liveUrlDraft) { com.example.data.VideoUrlHelper.parse(liveUrlDraft) }
        AlertDialog(
            onDismissRequest = { showLiveLinkDialog = false },
            title = { Text("YouTube Live / HLS लिंक सेट करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YouTube Studio से Unlisted Live का लिंक या सीधा HTTPS .m3u8 / .mp4 लिंक पेस्ट करें।", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = liveUrlDraft,
                        onValueChange = { liveUrlDraft = it },
                        label = { Text("Live Stream URL (HTTPS)") },
                        singleLine = true,
                        isError = liveParsed is com.example.data.ParsedVideoSource.Invalid,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (liveParsed is com.example.data.ParsedVideoSource.Invalid) {
                        Text(liveParsed.reasonHi, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = liveParsed !is com.example.data.ParsedVideoSource.Invalid,
                    onClick = {
                        onUpdateResourceUrl(activeLive.id, liveUrlDraft.trim())
                        showLiveLinkDialog = false
                    }
                ) { Text("लाइव लिंक सेव करें") }
            },
            dismissButton = {
                TextButton(onClick = { showLiveLinkDialog = false }) { Text("रद्द करें") }
            }
        )
    }
}

@Composable
private fun LiveChatBubble(
    msg: FsLiveChatMessage,
    canModerate: Boolean,
    isMuted: Boolean,
    isBlocked: Boolean,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBlock: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (msg.senderRole != "STUDENT") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${msg.senderName} (${msg.senderRole})${if (msg.pinned) " • 📌" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (canModerate) {
                    Row {
                        IconButton(onClick = onPin, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.PushPin, "Pin message", Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Delete, "Delete message", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Text(msg.message, style = MaterialTheme.typography.bodySmall)
            if (canModerate && msg.senderRole == "STUDENT") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onToggleMute) {
                        Text(if (isMuted) "Unmute" else "Mute", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onToggleBlock) {
                        Text(if (isBlocked) "Unblock" else "Block", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
