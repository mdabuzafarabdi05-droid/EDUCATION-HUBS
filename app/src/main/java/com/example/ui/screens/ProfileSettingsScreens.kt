package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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
fun ProfileScreen(
    state: AppUiState,
    user: UserAccount,
    onNavigateSettings: () -> Unit,
    onSwitchDemoRole: (UserRole) -> Unit,
    onLogout: () -> Unit,
    hasCreatorChannel: Boolean = false,
    onNavigateDestination: ((NavDestination) -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.name.take(1),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(user.name, style = MaterialTheme.typography.headlineSmall)
                    StatusChip(
                        label = "${user.role.labelEn} (${user.role.labelHi}) • ${user.id}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text("${user.board} • ${user.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (onNavigateDestination != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("सीखना और क्रिएटर हब (Creator & Learning)", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNavigateDestination(if (hasCreatorChannel) NavDestination.CreatorStudio else NavDestination.CreateChannel()) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (hasCreatorChannel) "Creator Studio" else "चैनल बनाएँ", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onNavigateDestination(NavDestination.Subscriptions) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Subscriptions", maxLines = 1)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onNavigateDestination(NavDestination.Library) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Saved Videos", maxLines = 1) }
                            OutlinedButton(
                                onClick = { onNavigateDestination(NavDestination.Progress) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("My Learning", maxLines = 1) }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("खाता विवरण (Account Info)", style = MaterialTheme.typography.titleMedium)
                    ProfileDetailRow("User ID", user.id)
                    ProfileDetailRow("ईमेल", user.email)
                    ProfileDetailRow("मोबाइल", user.mobile)
                    ProfileDetailRow("भूमिका (Role)", user.role.labelEn)
                    ProfileDetailRow("खाता स्थिति", user.status.label)
                    ProfileDetailRow("शामिल तिथि", user.joinedDate)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("सुरक्षा स्थिति (Server RBAC)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "आपकी भूमिका (${user.role.labelEn}) और बैच अनुमतियाँ सीधे Cloud Firestore सुरक्षा नियमों से सत्यापित हैं। एक ही खाते से आप Student और Creator दोनों अनुभव सुरक्षित रूप से उपयोग कर सकते हैं।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onNavigateSettings,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Settings, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("सेटिंग्स")
                }
                Button(
                    onClick = onLogout,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("profile_logout_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("लॉग आउट")
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SettingsScreen(
    state: AppUiState,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetHindiLabels: (Boolean) -> Unit,
    onUpdateSound: ((SoundPreferences) -> SoundPreferences) -> Unit,
    onToggleNotifLive: (Boolean) -> Unit,
    onToggleNotifMaterial: (Boolean) -> Unit,
    onToggleNotifTest: (Boolean) -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    onOpenAiGuru: (() -> Unit)? = null
) {
    var showSecurityDialog by remember { mutableStateOf(false) }
    var expandSoundDetails by remember { mutableStateOf(false) }
    var expandSystemStatus by remember { mutableStateOf(false) }
    val user = state.currentUser

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Account & Cloud Sync Banner
        if (user != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusChip(
                            label = "सिंक ✓",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            leadingDot = true
                        )
                    }
                }
            }
        }

        // 2. Display & Language (Clean Segmented Pill Selector)
        item {
            SettingsGroup(title = "दिखावट और भाषा") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsRowHeader(
                        icon = if (state.isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        title = "थीम (Theme)",
                        subtitle = if (state.isDarkTheme) "डार्क मोड" else "लाइट मोड"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !state.isDarkTheme,
                            onClick = { onSetDarkTheme(false) },
                            label = { Text("उजला") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = state.isDarkTheme,
                            onClick = { onSetDarkTheme(true) },
                            label = { Text("डार्क") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("settings_dark_mode_switch")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsRowHeader(
                        icon = Icons.Filled.Translate,
                        title = "मेनू भाषा",
                        subtitle = if (state.useHindiLabels) "हिंदी" else "English"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = state.useHindiLabels,
                            onClick = { onSetHindiLabels(true) },
                            label = { Text("हिंदी") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = !state.useHindiLabels,
                            onClick = { onSetHindiLabels(false) },
                            label = { Text("EN") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // 3. Notifications
        item {
            SettingsGroup(title = "सूचनाएँ (Notifications)") {
                CleanToggleRow(
                    icon = Icons.Filled.LiveTv,
                    label = "Live Class अलर्ट",
                    subtitle = "क्लास शुरू होने पर सूचना",
                    checked = state.notifLiveEnabled,
                    onCheckedChange = onToggleNotifLive
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                CleanToggleRow(
                    icon = Icons.Filled.PictureAsPdf,
                    label = "नए Notes व PDF",
                    subtitle = "नई सामग्री अपलोड होने पर",
                    checked = state.notifMaterialEnabled,
                    onCheckedChange = onToggleNotifMaterial
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                CleanToggleRow(
                    icon = Icons.Filled.Quiz,
                    label = "Test व परिणाम",
                    subtitle = "नए टेस्ट व स्कोर अलर्ट",
                    checked = state.notifTestEnabled,
                    onCheckedChange = onToggleNotifTest
                )
            }
        }

        // 4. Sound (Simplified + Collapsible Detail Rows)
        item {
            val sp = state.soundPreferences
            SettingsGroup(title = "ध्वनि (Sound)") {
                CleanToggleRow(
                    icon = if (sp.masterEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    label = "ऐप ध्वनि",
                    subtitle = if (sp.masterEnabled) "वॉल्यूम ${(sp.volume * 100).toInt()}%" else "सभी ध्वनियाँ बंद",
                    checked = sp.masterEnabled
                ) { en ->
                    onUpdateSound { it.copy(masterEnabled = en) }
                }
                if (sp.masterEnabled) {
                    Slider(
                        value = sp.volume,
                        onValueChange = { v -> onUpdateSound { it.copy(volume = v) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = { expandSoundDetails = !expandSoundDetails },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (expandSoundDetails) "ध्वनि विवरण छुपाएँ" else "अलग-अलग टोन चुनें (3)")
                        Icon(
                            if (expandSoundDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null
                        )
                    }
                }
                if (expandSoundDetails) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SoundPreviewToggleRow(
                        label = "Notification टोन",
                        subtitle = "सूचना प्राप्त होने की ध्वनि",
                        checked = sp.notificationSound,
                        enabledPreview = sp.masterEnabled,
                        onPreview = {
                            com.example.data.SoundFeedbackPlayer.playPreview(
                                com.example.data.SoundFeedbackPlayer.SoundEvent.NOTIFICATION,
                                sp.masterEnabled, sp.volume
                            )
                        },
                        onCheckedChange = { en -> onUpdateSound { it.copy(notificationSound = en) } }
                    )
                    SoundPreviewToggleRow(
                        label = "Join Class टोन",
                        subtitle = "लाइव क्लास जॉइन ध्वनि",
                        checked = sp.joinClassSound,
                        enabledPreview = sp.masterEnabled,
                        onPreview = {
                            com.example.data.SoundFeedbackPlayer.playPreview(
                                com.example.data.SoundFeedbackPlayer.SoundEvent.CLASS_START,
                                sp.masterEnabled, sp.volume
                            )
                        },
                        onCheckedChange = { en -> onUpdateSound { it.copy(joinClassSound = en) } }
                    )
                    SoundPreviewToggleRow(
                        label = "Quiz Success टोन",
                        subtitle = "सही उत्तर व टेस्ट पूर्ण ध्वनि",
                        checked = sp.successSound,
                        enabledPreview = sp.masterEnabled,
                        onPreview = {
                            com.example.data.SoundFeedbackPlayer.playPreview(
                                com.example.data.SoundFeedbackPlayer.SoundEvent.SUCCESS,
                                sp.masterEnabled, sp.volume
                            )
                        },
                        onCheckedChange = { en -> onUpdateSound { it.copy(successSound = en) } }
                    )
                }
            }
        }

        // 5. Account Security & Help
        item {
            SettingsGroup(title = "खाता, सुरक्षा और सहायता") {
                Surface(
                    onClick = { showSecurityDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("खाता सुरक्षा और डेटा बैकअप", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("आपका सारा डेटा Cloud में सुरक्षित रहता है", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (onOpenAiGuru != null) {
                    Surface(
                        onClick = onOpenAiGuru,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AI गुरु से मदद लें", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("पढ़ाई या ऐप से जुड़ा कोई भी सवाल पूछें", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 6. Collapsible System Status (Hidden by default so Settings stays ultra-clean!)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    TextButton(
                        onClick = { expandSystemStatus = !expandSystemStatus },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("तकनीकी स्थिति (${state.integrations.size})", style = MaterialTheme.typography.titleSmall)
                            }
                            Icon(
                                if (expandSystemStatus) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }
                    if (expandSystemStatus) {
                        Column(
                            modifier = Modifier.padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.integrations.forEach { intg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(intg.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(intg.purpose, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusChip(
                                        label = intg.modeLabel,
                                        containerColor = if (intg.connected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (intg.connected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
            title = { Text("खाता सुरक्षा और बैकअप") },
            text = {
                Text(
                    "आपका खाता, अपलोड किए गए वीडियो, नोट्स और प्रगति स्थायी रूप से Cloud Firestore में सुरक्षित रहती है।\n\n" +
                        "अपडेट के बाद दोबारा लॉग इन क्यों माँगता है?\n" +
                        "जब प्रीव्यू एमुलेटर रीस्टार्ट/रीइंस्टॉल होता है, तब फ़ोन का लोकल लॉग-इन कैश रीसेट हो सकता है। लेकिन वही Google खाता चुनते ही आपका सारा पुराना डेटा तुरंत वापस आ जाता है।"
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSecurityDialog = false
                    onShowMessage("सभी सेटिंग्स Cloud Firestore में सिंक हैं।", false)
                }) { Text("समझ गया") }
            }
        )
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsRowHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CleanToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    checked: Boolean,
    tag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (tag != null) Modifier.testTag(tag) else Modifier
        )
    }
}

@Composable
private fun SoundPreviewToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    enabledPreview: Boolean,
    onPreview: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
            onClick = onPreview,
            enabled = enabledPreview,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Play preview for $label", tint = MaterialTheme.colorScheme.primary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
