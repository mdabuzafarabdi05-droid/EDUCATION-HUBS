package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.state.AppUiState
import org.json.JSONArray
import org.json.JSONObject

private data class BuilderQuestion(
    val type: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Composable
fun TeacherTestBuilderScreen(
    state: AppUiState,
    onCreateTest: (
        batchId: String,
        subject: String,
        chapter: String,
        title: String,
        instructions: String,
        durationMin: Int,
        totalMarks: Int,
        negativeMarking: Boolean,
        questionsJson: String,
        status: String
    ) -> Unit
) {
    var selectedBatchId by remember(state.visibleBatches) { mutableStateOf(state.visibleBatches.firstOrNull()?.id.orEmpty()) }
    var subject by remember { mutableStateOf("गणित") }
    var chapter by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("सभी प्रश्न ध्यानपूर्वक पढ़कर उत्तर दें।") }
    var durationText by remember { mutableStateOf("20") }
    var totalMarksText by remember { mutableStateOf("10") }
    var negativeMarking by remember { mutableStateOf(false) }

    // New question form
    var qType by remember { mutableStateOf("MCQ") }
    var qText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }
    val draftQuestions = remember { mutableStateListOf<BuilderQuestion>() }

    fun encodeQuestions(): String {
        val arr = JSONArray()
        draftQuestions.forEach { q ->
            arr.put(JSONObject().apply {
                put("type", q.type)
                put("text", q.text)
                put("options", JSONArray(q.options))
                put("correctIndex", q.correctIndex)
                put("explanation", q.explanation)
                put("tip", "Bihar Board Class 10 अभ्यास प्रश्न")
            })
        }
        return arr.toString()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "ऑनलाइन टेस्ट निर्माता (Test Builder)",
                subtitle = "MCQ, True/False, Short व Long उत्तर वाले प्रश्न बनाकर बैच में प्रकाशित करें"
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("टेस्ट विवरण", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.visibleBatches, key = { it.id }) { b ->
                            FilterChip(selected = selectedBatchId == b.id, onClick = { selectedBatchId = b.id }, label = { Text(b.name) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी", "अंग्रेज़ी")) { s ->
                            FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("टेस्ट शीर्षक") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("test_builder_title"))
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("अध्याय") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("निर्देश (Instructions)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = durationText, onValueChange = { durationText = it.filter(Char::isDigit) }, label = { Text("समय (मिनट)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = totalMarksText, onValueChange = { totalMarksText = it.filter(Char::isDigit) }, label = { Text("कुल अंक") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Negative Marking सक्षम करें", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = negativeMarking, onCheckedChange = { negativeMarking = it })
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("नया प्रश्न जोड़ें (${draftQuestions.size} जुड़े)", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER", "LONG_ANSWER")) { t ->
                            FilterChip(selected = qType == t, onClick = { qType = t; correctIdx = 0 }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("प्रश्न लिखें") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("test_builder_q_text"))
                    if (qType == "MCQ") {
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("विकल्प A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("विकल्प B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("विकल्प C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("विकल्प D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("सही उत्तर:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                                FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text(lbl) })
                            }
                        }
                    } else if (qType == "TRUE_FALSE") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("सत्य (True)") })
                            FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("असत्य (False)") })
                        }
                    }
                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("सरल हिंदी व्याख्या / उत्तर संकेत") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            if (qText.isNotBlank()) {
                                val opts = when (qType) {
                                    "MCQ" -> listOf(optA.ifBlank { "A" }, optB.ifBlank { "B" }, optC.ifBlank { "C" }, optD.ifBlank { "D" })
                                    "TRUE_FALSE" -> listOf("सत्य (True)", "असत्य (False)")
                                    else -> emptyList()
                                }
                                draftQuestions.add(BuilderQuestion(qType, qText.trim(), opts, correctIdx, explanation.trim()))
                                qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correctIdx = 0
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("प्रश्न सूची में जोड़ें")
                    }
                }
            }
        }

        if (draftQuestions.isNotEmpty()) {
            items(draftQuestions.size) { i ->
                val q = draftQuestions[i]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Q${i + 1} [${q.type}]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(q.text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = { draftQuestions.removeAt(i) }) {
                            Icon(Icons.Filled.Delete, "Remove question", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onCreateTest(
                            selectedBatchId, subject, chapter, title, instructions,
                            durationText.toIntOrNull() ?: 20, totalMarksText.toIntOrNull() ?: 10,
                            negativeMarking, encodeQuestions(), "DRAFT"
                        )
                    },
                    enabled = selectedBatchId.isNotBlank() && title.isNotBlank() && draftQuestions.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Draft सेव करें") }
                Button(
                    onClick = {
                        onCreateTest(
                            selectedBatchId, subject, chapter, title, instructions,
                            durationText.toIntOrNull() ?: 20, totalMarksText.toIntOrNull() ?: 10,
                            negativeMarking, encodeQuestions(), "PUBLISHED"
                        )
                        title = ""; chapter = ""; draftQuestions.clear()
                    },
                    enabled = selectedBatchId.isNotBlank() && title.isNotBlank() && draftQuestions.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("publish_custom_test_btn")
                ) { Text("टेस्ट प्रकाशित करें") }
            }
        }

        if (state.liveCustomTests.isNotEmpty()) {
            item {
                SectionHeader(title = "निर्मित टेस्ट (${state.liveCustomTests.size})")
            }
            items(state.liveCustomTests, key = { it.id }) { ct ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ct.title, style = MaterialTheme.typography.titleSmall)
                            Text("${ct.subject} • ${ct.batchName} • ${ct.durationMin} मिनट • ${ct.totalMarks} अंक", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusChip(ct.status, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}
