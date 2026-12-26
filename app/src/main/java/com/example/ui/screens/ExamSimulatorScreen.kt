package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeckSummary
import com.example.domain.model.ExamAttemptSummary
import com.example.domain.model.ExamQuestionItem
import com.example.domain.model.QuestionKind
import com.example.pipeline.ExamEngine
import com.example.pipeline.ExamGradingResult
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExamSimulatorScreen(
    decks: List<DeckSummary>,
    attempts: List<ExamAttemptSummary>,
    activeQuestions: List<ExamQuestionItem>,
    activeTitle: String,
    activeDurationMinutes: Int,
    onGenerateExam: (deckId: String, count: Int, minutes: Int, kinds: Set<QuestionKind>) -> Unit,
    onRetryMistakes: (attempt: ExamAttemptSummary) -> Unit,
    onFinishExam: (title: String, deckId: String?, questions: List<ExamQuestionItem>, answers: Map<String, String>, elapsedSec: Long, limitSec: Long) -> Unit,
    onExitActiveExam: () -> Unit,
    navigationIcon: @Composable () -> Unit = {}
) {
    val studyColors = LocalStudyColors.current
    var selectedDeckId by remember(decks) { mutableStateOf(decks.firstOrNull()?.id) }
    var targetCount by remember { mutableIntStateOf(10) }
    var timerMinutes by remember { mutableIntStateOf(10) }
    var selectedKinds by remember {
        mutableStateOf(
            setOf(QuestionKind.MCQ, QuestionKind.TRUE_FALSE, QuestionKind.FILL_BLANK, QuestionKind.SHORT_ANSWER)
        )
    }

    // Active session state
    var currentIdx by remember(activeQuestions) { mutableIntStateOf(0) }
    val answers = remember(activeQuestions) { mutableStateMapOf<String, String>() }
    var elapsedSec by remember(activeQuestions) { mutableLongStateOf(0L) }
    var localResult by remember(activeQuestions) { mutableStateOf<ExamGradingResult?>(null) }

    val limitSec = activeDurationMinutes * 60L
    LaunchedEffect(activeQuestions, localResult) {
        if (activeQuestions.isNotEmpty() && localResult == null) {
            while (true) {
                delay(1000L)
                elapsedSec++
                if (limitSec > 0L && elapsedSec >= limitSec) {
                    val res = ExamEngine.gradeExam(activeQuestions, answers.toMap())
                    localResult = res
                    onFinishExam(
                        activeTitle,
                        activeQuestions.firstOrNull()?.deckId,
                        activeQuestions,
                        answers.toMap(),
                        elapsedSec,
                        limitSec
                    )
                    break
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (activeQuestions.isNotEmpty()) activeTitle else "محاكي الامتحان وبنك الأسئلة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = navigationIcon,
                actions = {
                    if (activeQuestions.isNotEmpty() && localResult == null && limitSec > 0L) {
                        val remain = (limitSec - elapsedSec).coerceAtLeast(0L)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (remain < 60L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("%02d:%02d".format(remain / 60, remain % 60), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (activeQuestions.isEmpty()) {
                // Builder + History
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("إعداد امتحان محلي جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("اختر المجموعة:", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (decks.isEmpty()) {
                                        Text("أضف مجموعة بطاقات أولاً لإنشاء امتحان.", style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        decks.forEach { d ->
                                            FilterChip(
                                                selected = selectedDeckId == d.id,
                                                onClick = { selectedDeckId = d.id },
                                                label = { Text("${d.title.take(20)} (${d.cardCount})") }
                                            )
                                        }
                                    }
                                }

                                Text("عدد الأسئلة:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5, 10, 15, 20).forEach { n ->
                                        FilterChip(selected = targetCount == n, onClick = { targetCount = n }, label = { Text("$n سؤال") })
                                    }
                                }

                                Text("المؤقت الزمني:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "بدون مؤقت", 5 to "5 د", 10 to "10 د", 20 to "20 د").forEach { (m, label) ->
                                        FilterChip(selected = timerMinutes == m, onClick = { timerMinutes = m }, label = { Text(label) })
                                    }
                                }

                                Text("أنواع الأسئلة:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        QuestionKind.MCQ,
                                        QuestionKind.TRUE_FALSE,
                                        QuestionKind.FILL_BLANK,
                                        QuestionKind.SHORT_ANSWER
                                    ).forEach { k ->
                                        val active = k in selectedKinds
                                        FilterChip(
                                            selected = active,
                                            onClick = {
                                                selectedKinds = if (active && selectedKinds.size > 1) selectedKinds - k else selectedKinds + k
                                            },
                                            label = { Text(k.labelAr) }
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        selectedDeckId?.let { onGenerateExam(it, targetCount, timerMinutes, selectedKinds) }
                                    },
                                    enabled = selectedDeckId != null,
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("exam_start_button")
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("بدء المحاكاة الآن")
                                }
                            }
                        }
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("سجل المحاولات (${attempts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    items(attempts, key = { it.id }) { att ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(att.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${att.scorePercent}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (att.scorePercent >= 70) studyColors.knownContent else studyColors.reviewContent
                                    )
                                }
                                Text(
                                    "${att.correctCount} / ${att.totalQuestions} صحيحة" +
                                        (if (att.weakPages.isNotEmpty()) " • صفحات تحتاج مراجعة: ${att.weakPages.joinToString("، ")}" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (att.wrongQuestionIds.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onRetryMistakes(att) },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exam_retry_mistakes_button")
                                    ) {
                                        Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تدريب جديد من أخطائي فقط (${att.wrongQuestionIds.size})")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (localResult != null) {
                // Results view
                val res = localResult!!
                val pct = if (res.total == 0) 0 else (res.correct * 100) / res.total
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("نتيجة الامتحان", style = MaterialTheme.typography.titleMedium)
                                Text("$pct%", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${res.correct} إجابة صحيحة من أصل ${res.total}", style = MaterialTheme.typography.bodyMedium)
                                if (res.weakPages.isNotEmpty()) {
                                    Text(
                                        "نقاط الضعف في الصفحات: ${res.weakPages.joinToString("، ")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = studyColors.reviewContent
                                    )
                                }
                                Button(onClick = onExitActiveExam, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                    Text("العودة إلى بنك الامتحانات")
                                }
                            }
                        }
                    }
                    items(activeQuestions, key = { it.id }) { q ->
                        val ok = res.perQuestionCorrect[q.id] == true
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (ok) studyColors.knownContainer.copy(alpha = 0.45f) else studyColors.reviewContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (ok) studyColors.knownContent else studyColors.reviewContent
                                    )
                                    Text(q.kind.labelAr + " • ص ${q.sourcePage}", style = MaterialTheme.typography.labelSmall)
                                }
                                BidiText(q.prompt, style = MaterialTheme.typography.titleSmall)
                                Text("إجابتك: ${answers[q.id].orEmpty().ifBlank { "بدون إجابة" }}", style = MaterialTheme.typography.bodySmall)
                                if (!ok) {
                                    Text("الإجابة الصحيحة: ${q.correctAnswers.firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Live Question Runner
                val q = activeQuestions[currentIdx]
                val progress = (currentIdx + 1).toFloat() / activeQuestions.size.toFloat()
                Column(
                    modifier = Modifier.fillMaxSize().widthIn(max = 700.dp).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("سؤال ${currentIdx + 1} من ${activeQuestions.size}", style = MaterialTheme.typography.labelLarge)
                        Text(q.kind.labelAr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                    )
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            BidiText(q.prompt, style = MaterialTheme.typography.titleMedium)
                            if (q.options.isNotEmpty()) {
                                q.options.forEach { opt ->
                                    val selected = answers[q.id] == opt
                                    Surface(
                                        onClick = { answers[q.id] = opt },
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        BidiText(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = answers[q.id].orEmpty(),
                                    onValueChange = { answers[q.id] = it },
                                    label = { Text("اكتب إجابتك هنا") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth().testTag("exam_answer_input")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (currentIdx > 0) currentIdx-- },
                            enabled = currentIdx > 0,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("السابق") }
                        if (currentIdx < activeQuestions.lastIndex) {
                            Button(
                                onClick = { currentIdx++ },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("exam_next_button")
                            ) { Text("التالي") }
                        } else {
                            Button(
                                onClick = {
                                    val res = ExamEngine.gradeExam(activeQuestions, answers.toMap())
                                    localResult = res
                                    onFinishExam(
                                        activeTitle,
                                        activeQuestions.firstOrNull()?.deckId,
                                        activeQuestions,
                                        answers.toMap(),
                                        elapsedSec,
                                        limitSec
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("exam_submit_button")
                            ) { Text("تسليم وتصحيح") }
                        }
                    }
                }
            }
        }
    }
}
