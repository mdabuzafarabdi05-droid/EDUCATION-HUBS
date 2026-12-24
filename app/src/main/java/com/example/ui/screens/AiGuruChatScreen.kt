package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiGuruHelper
import com.example.data.AiGuruMessage
import kotlinx.coroutines.launch
import java.util.UUID

private val GURU_SUBJECTS = listOf(
    "सभी विषय",
    "गणित",
    "विज्ञान",
    "सामाजिक विज्ञान",
    "हिंदी",
    "अंग्रेज़ी",
    "संस्कृत / उर्दू",
    "General / Coding"
)

private val GURU_STARTER_PROMPTS = listOf(
    "द्विघात समीकरण को आसान भाषा में समझाओ",
    "ओम का नियम (V = IR) दैनिक उदाहरण से बताओ",
    "त्रिकोणमिति के सभी मुख्य सूत्र एक जगह दो",
    "प्रकाश का अपवर्तन क्या है? 3 प्रश्न भी दो",
    "बिहार बोर्ड 10वीं की तैयारी की स्मार्ट योजना बताओ",
    "Python या Android App बनाना कैसे सीखें?"
)

@Composable
fun AiGuruChatScreen(
    onShowMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    val helper = remember { AiGuruHelper() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    var selectedSubject by remember { mutableStateOf("सभी विषय") }
    var inputText by remember { mutableStateOf("") }
    var isStreaming by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            AiGuruMessage(
                id = "welcome",
                isUser = false,
                text = "नमस्ते! मैं आपका **AI गुरु** हूँ ✨\n\nआप मुझसे **कुछ भी पूछ सकते हैं** — बिहार बोर्ड कक्षा 10 का कोई भी सवाल, गणित के हल, विज्ञान के सूत्र, निबंध, अंग्रेज़ी ग्रामर, या कोई भी सामान्य प्रश्न!\n\nनीचे कोई सवाल लिखें या किसी सुझाव पर टैप करें।"
            )
        )
    }

    LaunchedEffect(messages.size, streamingText) {
        val lastIdx = messages.size + (if (isStreaming) 1 else 0) - 1
        if (lastIdx >= 0) {
            listState.animateScrollToItem(lastIdx)
        }
    }

    fun sendQuestion(rawQuestion: String) {
        val question = rawQuestion.trim()
        if (question.isEmpty() || isStreaming) return
        val historySnapshot = messages.toList()
        messages.add(AiGuruMessage(id = UUID.randomUUID().toString(), isUser = true, text = question))
        inputText = ""
        isStreaming = true
        streamingText = ""

        scope.launch {
            val result = helper.streamReply(
                history = historySnapshot,
                subjectFocus = selectedSubject,
                userQuestion = question,
                onPartialText = { partial -> streamingText = partial }
            )
            isStreaming = false
            val streamed = streamingText
            streamingText = ""
            result.fold(
                onSuccess = { finalText ->
                    messages.add(
                        AiGuruMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = finalText.ifBlank { streamed }
                        )
                    )
                },
                onFailure = { err ->
                    messages.add(
                        AiGuruMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = err.message ?: "उत्तर प्राप्त नहीं हो सका। कृपया पुनः प्रयास करें।",
                            isError = true
                        )
                    )
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Compact Top Context Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text("AI गुरु • कुछ भी पूछें", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("सरल हिंदी • स्टेप-बाय-स्टेप लाइव उत्तर", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    TextButton(
                        onClick = {
                            if (!isStreaming) {
                                messages.clear()
                                messages.add(
                                    AiGuruMessage(
                                        id = "welcome_new",
                                        isUser = false,
                                        text = "नई बातचीत शुरू हो गई है! 😊 अब आप कोई भी नया सवाल पूछ सकते हैं।"
                                    )
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "New chat", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("नई चैट")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GURU_SUBJECTS) { sub ->
                        FilterChip(
                            selected = selectedSubject == sub,
                            onClick = { selectedSubject = sub },
                            label = { Text(sub, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Messages Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                AiGuruBubble(
                    msg = msg,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.text))
                        onShowMessage("उत्तर कॉपी हो गया! ✓", false)
                    },
                    onRetry = if (msg.isError) {
                        {
                            val lastUserQ = messages.lastOrNull { it.isUser }?.text
                            if (!lastUserQ.isNullOrBlank()) sendQuestion(lastUserQ)
                        }
                    } else null
                )
            }

            if (isStreaming) {
                item(key = "streaming_bubble") {
                    AiGuruBubble(
                        msg = AiGuruMessage(
                            id = "stream",
                            isUser = false,
                            text = streamingText.ifBlank { "AI गुरु सोच रहे हैं..." }
                        ),
                        isTyping = streamingText.isBlank(),
                        onCopy = {},
                        onRetry = null
                    )
                }
            }

            // Starter Suggestions when fresh chat
            if (messages.size <= 1 && !isStreaming) {
                item(key = "starter_prompts") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            "तुरंत पूछें (सुझाव):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GURU_STARTER_PROMPTS.forEach { prompt ->
                            Surface(
                                onClick = { sendQuestion(prompt) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(prompt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Icon(Icons.Filled.NorthWest, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("कोई भी सवाल लिखें...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_guru_input")
                )
                FilledIconButton(
                    onClick = { sendQuestion(inputText) },
                    enabled = inputText.isNotBlank() && !isStreaming,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("ai_guru_send_btn")
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send question")
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGuruBubble(
    msg: AiGuruMessage,
    isTyping: Boolean = false,
    onCopy: () -> Unit,
    onRetry: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (msg.isUser) 18.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 18.dp
            ),
            color = when {
                msg.isUser -> MaterialTheme.colorScheme.primary
                msg.isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            },
            border = if (!msg.isUser && !msg.isError) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isTyping) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(
                        text = msg.text.replace("**", ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            msg.isUser -> MaterialTheme.colorScheme.onPrimary
                            msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                if (!msg.isUser && !isTyping) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!msg.isError) {
                            TextButton(
                                onClick = onCopy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy answer", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("कॉपी", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (onRetry != null) {
                            TextButton(
                                onClick = onRetry,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Retry", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("फिर कोशिश करें", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
