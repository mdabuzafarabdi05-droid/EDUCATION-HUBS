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
import com.example.ui.components.*
import com.example.ui.model.*
import com.example.ui.state.AppUiState

@Composable
fun TestsScreen(
    state: AppUiState,
    onStartTest: (String) -> Unit,
    onCompleteTest: (String, Int) -> Unit,
    onExitTest: () -> Unit
) {
    val activeTest = state.tests.firstOrNull { it.id == state.activeTestId }
    if (activeTest != null && activeTest.questions.isNotEmpty()) {
        InteractiveTestRunner(
            test = activeTest,
            onFinish = { score -> onCompleteTest(activeTest.id, score) },
            onExit = onExitTest
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "टेस्ट सीरीज़ (Tests)",
                subtitle = "तुरंत उत्तर व्याख्या और महत्वपूर्ण सूत्रों के साथ अभ्यास करें"
            )
        }
        items(state.visibleTests, key = { it.id }) { test ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                            label = "${test.category} • ${test.subject}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatusChip(
                            label = if (test.lastScore != null) "स्कोर: ${test.lastScore}/${test.totalMarks}" else test.status.label,
                            containerColor = if (test.status == TestStatus.COMPLETED) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (test.status == TestStatus.COMPLETED) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(test.title, style = MaterialTheme.typography.titleMedium)
                    Text("${test.chapter} • ${test.durationMin} मिनट • ${test.totalMarks} अंक", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (test.questions.isNotEmpty()) {
                        Button(
                            onClick = { onStartTest(test.id) },
                            modifier = Modifier.testTag("start_test_${test.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (test.lastScore != null) "फिर से अभ्यास करें" else "टेस्ट शुरू करें")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTestRunner(
    test: TestQuiz,
    onFinish: (Int) -> Unit,
    onExit: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var showResult by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var remainingSec by remember(test.id) { mutableIntStateOf((test.durationMin * 60).coerceAtLeast(60)) }

    LaunchedEffect(test.id, showResult) {
        if (!showResult) {
            while (remainingSec > 0) {
                kotlinx.coroutines.delay(1000L)
                remainingSec--
            }
            if (remainingSec == 0) showResult = true
        }
    }

    if (showResult) {
        val score = test.questions.indices.count { answers[it] == test.questions[it].correctIndex }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(44.dp))
                        Text("टेस्ट परिणाम", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text("$score / ${test.questions.size}", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.tertiary)
                        Text(
                            if (score == test.questions.size) "अद्भुत! शत-प्रतिशत सही उत्तर!" else "बहुत अच्छा प्रयास! नीचे की व्याख्या पढ़ें।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
            items(test.questions.size) { i ->
                val q = test.questions[i]
                val chosen = answers[i]
                val correct = chosen == q.correctIndex
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (correct) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("प्रश्न ${i + 1}: ${q.text}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "सही उत्तर: ${q.options[q.correctIndex]}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text("व्याख्या: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FormulaHighlightCard("याद रखें:", q.formulaOrTip)
                    }
                }
            }
            item {
                Button(
                    onClick = { onFinish(score) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("स्कोर सेव करें और बाहर जाएँ")
                }
            }
        }
        return
    }

    val q = test.questions[currentIndex]
    val selectedOption = answers[currentIndex]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("प्रश्न ${currentIndex + 1} / ${test.questions.size}", style = MaterialTheme.typography.titleMedium)
                StatusChip(
                    label = String.format(java.util.Locale.ENGLISH, "⏱ %02d:%02d", remainingSec / 60, remainingSec % 60),
                    containerColor = if (remainingSec < 60) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (remainingSec < 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onExit) { Text("बाहर जाएँ") }
            }
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / test.questions.size.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(q.text, style = MaterialTheme.typography.titleMedium)
                    q.options.forEachIndexed { idx, opt ->
                        val isPicked = selectedOption == idx
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { answers[currentIndex] = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (isPicked) 2.dp else 1.dp,
                                color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(selected = isPicked, onClick = { answers[currentIndex] = idx })
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { if (currentIndex > 0) currentIndex-- },
                    enabled = currentIndex > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("पिछला") }
                if (currentIndex < test.questions.lastIndex) {
                    Button(
                        onClick = { currentIndex++ },
                        modifier = Modifier.weight(1f)
                    ) { Text("अगला प्रश्न") }
                } else {
                    Button(
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("submit_test_btn")
                    ) { Text("सबमिट करें") }
                }
            }
        }
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("टेस्ट जमा करें?") },
            text = { Text("आपने ${test.questions.size} में से ${answers.size} प्रश्नों का उत्तर दिया है। क्या आप परिणाम देखना चाहते हैं?") },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    showResult = true
                }) { Text("हाँ, जमा करें") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("जाँच जारी रखें") }
            }
        )
    }
}

@Composable
fun AssignmentsScreen(
    state: AppUiState,
    user: UserAccount,
    onSubmitAssignment: (String, String) -> Unit,
    onCreateAssignment: ((batchId: String, subject: String, chapter: String, title: String, desc: String, totalMarks: Int, deadline: String) -> Unit)? = null
) {
    var submitTarget by remember { mutableStateOf<AssignmentItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("असाइनमेंट एवं गृहकार्य", style = MaterialTheme.typography.titleLarge)
                    Text("समय सीमा से पहले अपना कार्य जमा करें", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if ((user.role == UserRole.TEACHER || user.role == UserRole.ADMIN) && onCreateAssignment != null) {
                    Button(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("नया कार्य")
                    }
                }
            }
        }
        items(state.visibleAssignments, key = { it.id }) { asg ->
            val badgeColors = when (asg.status) {
                AssignmentStatus.EVALUATED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                AssignmentStatus.SUBMITTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                AssignmentStatus.OVERDUE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                AssignmentStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${asg.subject} • ${asg.totalMarks} अंक", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        StatusChip(asg.status.label, badgeColors.first, badgeColors.second)
                    }
                    Text(asg.title, style = MaterialTheme.typography.titleMedium)
                    Text(asg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("अंतिम तिथि: ${asg.deadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    if (asg.feedback.isNotBlank()) {
                        FormulaHighlightCard("शिक्षक टिप्पणी (${asg.marksObtained}/${asg.totalMarks} अंक):", asg.feedback)
                    }
                    if (user.role == UserRole.STUDENT && asg.status == AssignmentStatus.PENDING) {
                        Button(onClick = { submitTarget = asg }) {
                            Text("कार्य जमा करें")
                        }
                    }
                }
            }
        }
    }

    submitTarget?.let { target ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { submitTarget = null },
            title = { Text("असाइनमेंट सबमिशन") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.title, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("अपना उत्तर या टिप्पणी लिखें") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitAssignment(target.id, note)
                    submitTarget = null
                }) { Text("जमा करें") }
            },
            dismissButton = { TextButton(onClick = { submitTarget = null }) { Text("रद्द करें") } }
        )
    }

    if (showCreateDialog && onCreateAssignment != null) {
        var batchId by remember(state.visibleBatches) { mutableStateOf(state.visibleBatches.firstOrNull()?.id.orEmpty()) }
        var subject by remember { mutableStateOf("गणित") }
        var chapter by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var marks by remember { mutableStateOf("10") }
        var deadline by remember { mutableStateOf("आगामी सोमवार") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("नया असाइनमेंट बनाएँ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.visibleBatches, key = { it.id }) { b ->
                            FilterChip(selected = batchId == b.id, onClick = { batchId = b.id }, label = { Text(b.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("शीर्षक") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("विषय") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("अध्याय") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("प्रश्न / निर्देश") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = marks, onValueChange = { marks = it.filter(Char::isDigit) }, label = { Text("अंक") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("अंतिम तिथि") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateAssignment(batchId, subject, chapter, title, desc, marks.toIntOrNull() ?: 10, deadline)
                    showCreateDialog = false
                }) { Text("प्रकाशित करें") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("रद्द करें") } }
        )
    }
}

@Composable
fun DoubtsScreen(
    state: AppUiState,
    user: UserAccount,
    onSubmitDoubt: (String, String, String, String) -> Unit,
    onReplyDoubt: (String, String) -> Unit
) {
    var subject by remember { mutableStateOf("गणित") }
    var question by remember { mutableStateOf("") }
    var selectedBatchId by remember { mutableStateOf(state.visibleBatches.firstOrNull()?.id ?: "") }
    var replyTarget by remember { mutableStateOf<DoubtItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (user.role == UserRole.STUDENT) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("अपना डाउट पूछें (Ask Doubt)", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("गणित", "विज्ञान", "सामाजिक विज्ञान", "हिंदी")) { s ->
                                FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                            }
                        }
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it },
                            label = { Text("अपना सवाल सरल शब्दों में लिखें") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("doubt_input")
                        )
                        Button(
                            onClick = {
                                onSubmitDoubt(subject, "अध्याय प्रश्न", question, selectedBatchId)
                                if (question.isNotBlank()) question = ""
                            },
                            modifier = Modifier.testTag("submit_doubt_btn")
                        ) {
                            Icon(Icons.Filled.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("सवाल भेजें")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "बैच डाउट चर्चा",
                subtitle = "एक बैच का सवाल दूसरे बैच के छात्रों को नहीं दिखता"
            )
        }
        items(state.visibleDoubts, key = { it.id }) { dbt ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(
                            label = "${dbt.subject} • ${dbt.status.label}",
                            containerColor = if (dbt.status == DoubtStatus.OPEN) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (dbt.status == DoubtStatus.OPEN) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(dbt.askedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${dbt.studentName}: ${dbt.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (dbt.teacherReply != null) {
                        FormulaHighlightCard("उत्तर (${dbt.replyBy ?: "Teacher"}):", dbt.teacherReply)
                    } else if (user.role == UserRole.TEACHER || user.role == UserRole.ADMIN) {
                        OutlinedButton(onClick = { replyTarget = dbt }) { Text("उत्तर लिखें") }
                    }
                }
            }
        }
    }

    replyTarget?.let { target ->
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("छात्र डाउट का उत्तर") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.question, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("सरल हिंदी में समाधान लिखें") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReplyDoubt(target.id, replyText)
                    replyTarget = null
                }) { Text("उत्तर भेजें") }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("रद्द करें") } }
        )
    }
}
