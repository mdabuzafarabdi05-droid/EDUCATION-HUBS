package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.A4PdfGenerator
import com.example.data.AiMcqDraft
import com.example.data.ClassroomRepository
import com.example.data.FsAiAnalysis
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FormulaHighlightCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.model.UserAccount
import com.example.ui.model.UserRole
import com.example.ui.state.AppUiState

@Composable
fun AiStudioReviewScreen(
    state: AppUiState,
    user: UserAccount,
    onRunAnalysis: (batchId: String, subject: String, chapter: String, topic: String, title: String, transcript: String) -> Unit,
    onUpdateReview: (
        analysisId: String,
        shortSummary: String,
        chapterNotes: String,
        definitions: List<String>,
        formulas: List<String>,
        mcqs: List<AiMcqDraft>,
        newStatus: String,
        bumpPdfVersion: Boolean
    ) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val canAuthor = user.role == UserRole.TEACHER || user.role == UserRole.ADMIN
    var selectedBatchId by remember(state.visibleBatches) {
        mutableStateOf(state.visibleBatches.firstOrNull()?.id.orEmpty())
    }
    var subject by remember { mutableStateOf("गणित") }
    var chapter by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf("") }
    var reviewTarget by remember { mutableStateOf<FsAiAnalysis?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (canAuthor) "Gemini AI अध्ययन लैब (Teacher Review)" else "शिक्षक-सत्यापित AI अध्ययन पैक",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            if (canAuthor) "व्याख्यान ट्रांसक्रिप्ट से सरल हिंदी सारांश, सूत्र, नोट्स व MCQ तैयार करें। बिना समीक्षा के कुछ भी छात्र को नहीं दिखेगा।"
                            else "केवल आपके शिक्षक द्वारा जाँचे और प्रकाशित (PUBLISHED) किए गए नोट्स व A4 PDF यहाँ दिखते हैं।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        if (canAuthor) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("नया AI व्याख्यान विश्लेषण", style = MaterialTheme.typography.titleMedium)

                        if (state.visibleBatches.isEmpty()) {
                            Text(
                                "पहले Admin द्वारा किसी कोर्स/बैच का आवंटन आवश्यक है।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text("बैच चुनें:", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.visibleBatches, key = { it.id }) { b ->
                                    FilterChip(
                                        selected = selectedBatchId == b.id,
                                        onClick = { selectedBatchId = b.id },
                                        label = { Text(b.name) }
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी", "अंग्रेज़ी", "संस्कृत")) { s ->
                                FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                            }
                        }

                        if (state.visibleRecordings.isNotEmpty()) {
                            Text("रिकॉर्डेड लेक्चर विवरण से भरें (वैकल्पिक):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.visibleRecordings.take(5), key = { it.id }) { rec ->
                                    AssistChip(
                                        onClick = {
                                            subject = rec.subject
                                            chapter = rec.chapter
                                            title = rec.title
                                            topic = rec.chapter
                                            if (rec.keyTakeaway.length >= 25) transcript = rec.keyTakeaway
                                        },
                                        label = { Text(rec.title.take(24)) },
                                        leadingIcon = { Icon(Icons.Filled.VideoLibrary, null, Modifier.size(16.dp)) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("अध्ययन पैक शीर्षक (उदा: द्विघात समीकरण रिवीजन)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ai_title_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = chapter,
                                onValueChange = { chapter = it },
                                label = { Text("अध्याय") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("टॉपिक") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = transcript,
                            onValueChange = { transcript = it },
                            label = { Text("लेक्चर ट्रांसक्रिप्ट या मुख्य शिक्षण बिंदु (कम से कम 25 अक्षर)") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth().testTag("ai_transcript_input")
                        )

                        if (state.aiAnalyzing) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(
                                        state.aiStatusMessage ?: "Gemini AI कार्य कर रहा है...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onRunAnalysis(selectedBatchId, subject, chapter, topic, title, transcript)
                            },
                            enabled = !state.aiAnalyzing && selectedBatchId.isNotBlank() && title.isNotBlank() && transcript.trim().length >= 25,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_ai_analysis_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.aiAnalyzing) "विश्लेषण जारी है..." else "Gemini AI से नोट्स व MCQ बनाएँ")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = if (canAuthor) "समीक्षा कतार एवं प्रकाशित पैक (${state.liveAiAnalyses.size})" else "उपलब्ध AI अध्ययन पैक (${state.liveAiAnalyses.size})",
                subtitle = "प्रत्येक पैक से सीधे A4 PDF तैयार कर डाउनलोड/शेयर करें"
            )
        }

        if (state.liveAiAnalyses.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.AutoAwesome,
                    title = if (canAuthor) "अभी कोई AI अध्ययन पैक नहीं बना है" else "अभी कोई प्रकाशित AI पैक उपलब्ध नहीं",
                    message = if (canAuthor) "ऊपर लेक्चर ट्रांसक्रिप्ट डालकर पहला Gemini AI पैक तैयार करें।"
                    else "जैसे ही आपके शिक्षक किसी अध्याय को सत्यापित और प्रकाशित करेंगे, वह यहाँ दिखाई देगा।"
                )
            }
        } else {
            items(state.liveAiAnalyses, key = { it.id }) { item ->
                val mcqs = remember(item.mcqsJson) { ClassroomRepository.decodeMcqs(item.mcqsJson) }
                val badgeColors = when (item.status) {
                    "PUBLISHED" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                    "APPROVED" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    "FAILED" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { reviewTarget = item },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusChip(
                                label = "${item.subject} • v${item.pdfVersion}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatusChip(item.status, badgeColors.first, badgeColors.second)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${item.chapter} • ${item.batchName} • ${mcqs.count { it.approved }}/${mcqs.size} MCQ स्वीकृत",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.shortSummary.isNotBlank()) {
                            Text(
                                item.shortSummary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val res = A4PdfGenerator.generateStudyPdf(
                                        context = context,
                                        title = item.title,
                                        subject = item.subject,
                                        chapter = item.chapter,
                                        topic = item.topic,
                                        shortSummary = item.shortSummary,
                                        chapterNotes = item.chapterNotes,
                                        definitions = item.definitions,
                                        formulas = item.formulas,
                                        importantPoints = item.importantPoints,
                                        mcqs = mcqs
                                    )
                                    res.fold(
                                        onSuccess = { file ->
                                            val openRes = A4PdfGenerator.shareOrOpenPdf(context, file, item.title)
                                            if (openRes.isSuccess) {
                                                onShowMessage("A4 PDF तैयार है: ${file.name}", false)
                                            } else {
                                                onShowMessage("PDF बन गया (${file.name}), पर कोई PDF व्यूअर नहीं मिला।", true)
                                            }
                                        },
                                        onFailure = { e -> onShowMessage("PDF त्रुटि: ${e.message}", true) }
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("A4 PDF खोलें")
                            }
                            Button(
                                onClick = { reviewTarget = item },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (canAuthor) "समीक्षा / संपादित करें" else "पूरा पैक पढ़ें")
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { analysis ->
        AiAnalysisDetailDialog(
            analysis = analysis,
            canAuthor = canAuthor,
            onDismiss = { reviewTarget = null },
            onSave = { summary, notes, defs, forms, mcqs, newStatus, bumpPdf ->
                onUpdateReview(analysis.id, summary, notes, defs, forms, mcqs, newStatus, bumpPdf)
                reviewTarget = null
            },
            onExportPdf = { summary, notes, defs, forms, mcqs ->
                A4PdfGenerator.generateStudyPdf(
                    context = context,
                    title = analysis.title,
                    subject = analysis.subject,
                    chapter = analysis.chapter,
                    topic = analysis.topic,
                    shortSummary = summary,
                    chapterNotes = notes,
                    definitions = defs,
                    formulas = forms,
                    importantPoints = analysis.importantPoints,
                    mcqs = mcqs
                ).fold(
                    onSuccess = { file ->
                        A4PdfGenerator.shareOrOpenPdf(context, file, analysis.title)
                        onShowMessage("A4 PDF तैयार हो गया: ${file.name}", false)
                    },
                    onFailure = { e -> onShowMessage("PDF बनाने में त्रुटि: ${e.message}", true) }
                )
            }
        )
    }
}

@Composable
private fun AiAnalysisDetailDialog(
    analysis: FsAiAnalysis,
    canAuthor: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>, List<String>, List<AiMcqDraft>, String, Boolean) -> Unit,
    onExportPdf: (String, String, List<String>, List<String>, List<AiMcqDraft>) -> Unit
) {
    var summary by remember(analysis.id) { mutableStateOf(analysis.shortSummary) }
    var notes by remember(analysis.id) { mutableStateOf(analysis.chapterNotes) }
    val mcqStates = remember(analysis.id) {
        mutableStateListOf<AiMcqDraft>().apply {
            addAll(ClassroomRepository.decodeMcqs(analysis.mcqsJson))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(analysis.title, style = MaterialTheme.typography.titleLarge)
                Text("${analysis.subject} • ${analysis.chapter} • ${analysis.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canAuthor) {
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("संक्षिप्त सारांश (संपादन योग्य)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("अध्याय नोट्स (संपादन योग्य)") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("सारांश:", style = MaterialTheme.typography.titleSmall)
                    Text(summary, style = MaterialTheme.typography.bodySmall)
                }

                if (analysis.definitions.isNotEmpty() || analysis.formulas.isNotEmpty()) {
                    FormulaHighlightCard(
                        definition = analysis.definitions.joinToString("\n• ", prefix = "• "),
                        formula = analysis.formulas.joinToString("\n⇒ ", prefix = "⇒ ")
                    )
                }

                if (analysis.importantPoints.isNotEmpty()) {
                    Text("मुख्य बिंदु:", style = MaterialTheme.typography.titleSmall)
                    analysis.importantPoints.forEachIndexed { idx, pt ->
                        Text("${idx + 1}. $pt", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (!canAuthor && notes.isNotBlank()) {
                    Text("विस्तृत नोट्स:", style = MaterialTheme.typography.titleSmall)
                    Text(notes, style = MaterialTheme.typography.bodySmall)
                }

                if (mcqStates.isNotEmpty()) {
                    Text("अभ्यास प्रश्न (MCQs):", style = MaterialTheme.typography.titleSmall)
                    mcqStates.forEachIndexed { idx, m ->
                        if (canAuthor || m.approved) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Q${idx + 1}. ${m.question}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        if (canAuthor) {
                                            Checkbox(
                                                checked = m.approved,
                                                onCheckedChange = { checked ->
                                                    mcqStates[idx] = m.copy(approved = checked)
                                                }
                                            )
                                        }
                                    }
                                    m.options.forEachIndexed { oIdx, opt ->
                                        val isCorrect = oIdx == m.correctIndex
                                        Text(
                                            "${'A' + oIdx}) $opt ${if (isCorrect) "✓" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCorrect) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (m.explanation.isNotBlank()) {
                                        Text("व्याख्या: ${m.explanation}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onExportPdf(summary, notes, analysis.definitions, analysis.formulas, mcqStates.toList()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("A4 PDF जेनरेट और शेयर करें")
                }
            }
        },
        confirmButton = {
            if (canAuthor) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onSave(summary, notes, analysis.definitions, analysis.formulas, mcqStates.toList(), "APPROVED", false)
                    }) { Text("Approve") }
                    Button(onClick = {
                        onSave(summary, notes, analysis.definitions, analysis.formulas, mcqStates.toList(), "PUBLISHED", true)
                    }) { Text("Publish") }
                }
            } else {
                Button(onClick = onDismiss) { Text("बंद करें") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
