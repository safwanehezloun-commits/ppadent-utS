package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardWithReview
import com.example.domain.model.Sm2Rating
import com.example.pipeline.QuizGenerator
import com.example.pipeline.QuizMode
import com.example.pipeline.QuizQuestion
import com.example.pipeline.TypingEvaluation
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSessionScreen(
    deckTitle: String,
    cards: List<CardWithReview>,
    initialMode: QuizMode = QuizMode.MCQ,
    onBack: () -> Unit,
    onRecordCardResult: (cardId: String, rating: Sm2Rating) -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val haptics = LocalHapticFeedback.current
    val studyColors = LocalStudyColors.current

    var mode by remember { mutableStateOf(initialMode) }
    var sessionSeed by remember { mutableIntStateOf(0) }
    var activeCards by remember(cards, sessionSeed) { mutableStateOf(cards) }
    val questions = remember(activeCards, sessionSeed) {
        QuizGenerator.buildQuestions(activeCards, shuffle = true)
    }

    var currentIndex by remember(sessionSeed, mode) { mutableIntStateOf(0) }
    var selectedOption by remember(currentIndex, sessionSeed, mode) { mutableStateOf<String?>(null) }
    var typedInput by remember(currentIndex, sessionSeed, mode) { mutableStateOf("") }
    var typingEval by remember(currentIndex, sessionSeed, mode) { mutableStateOf<TypingEvaluation?>(null) }
    var showHint by remember(currentIndex, sessionSeed, mode) { mutableStateOf(false) }
    var correctCount by remember(sessionSeed, mode) { mutableIntStateOf(0) }
    var missedCards by remember(sessionSeed, mode) { mutableStateOf<List<CardWithReview>>(emptyList()) }
    var isFinished by remember(sessionSeed, mode) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    BidiText(
                        text = "اختبار • $deckTitle",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        text = if (isFinished) "نتيجة الاختبار"
                        else "السؤال ${(currentIndex + 1).coerceAtMost(questions.size)} من ${questions.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                }
            }
        )

        if (questions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("لا توجد بطاقات كافية لبدء الاختبار.")
            }
            return@Column
        }

        if (!isFinished) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizMode.entries.forEach { qMode ->
                    FilterChip(
                        selected = mode == qMode,
                        onClick = { mode = qMode },
                        label = { Text(qMode.labelAr) },
                        modifier = Modifier.testTag("quiz_mode_${qMode.key}")
                    )
                }
            }
            LinearProgressIndicator(
                progress = { ((currentIndex + 1).toFloat() / questions.size.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }

        if (isFinished) {
            QuizSummaryView(
                total = questions.size,
                correct = correctCount,
                missedCount = missedCards.size,
                onRetryMissed = {
                    activeCards = missedCards
                    sessionSeed++
                },
                onRestartAll = {
                    activeCards = cards
                    sessionSeed++
                },
                onDone = onBack,
                modifier = Modifier.weight(1f)
            )
        } else {
            val question = questions[currentIndex.coerceIn(0, questions.lastIndex)]
            val hasAnswered = if (mode == QuizMode.MCQ) selectedOption != null else typingEval != null
            val wasCorrect = if (mode == QuizMode.MCQ) {
                selectedOption == question.correctAnswer
            } else {
                typingEval?.isCorrect == true
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Prompt Card
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(studyColors.cardBorderWidth, studyColors.cardBorder),
                            shadowElevation = studyColors.cardElevation,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "ص ${question.card.sourcePage} • ${question.card.sourceSection ?: "سؤال"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        if (mode == QuizMode.TYPING) {
                                            IconButton(onClick = { showHint = !showHint }) {
                                                Icon(Icons.Outlined.Lightbulb, contentDescription = "تلميح")
                                            }
                                        }
                                        IconButton(onClick = { onSpeak(question.prompt) }) {
                                            Icon(Icons.Outlined.VolumeUp, contentDescription = "نطق السؤال")
                                        }
                                    }
                                }
                                BidiText(
                                    text = question.prompt,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                AnimatedVisibility(visible = showHint && mode == QuizMode.TYPING) {
                                    val firstWords = question.correctAnswer.split(" ").take(2).joinToString(" ")
                                    Text(
                                        text = "تلميح: تبدأ الإجابة بـ «$firstWords…» (${question.correctAnswer.length} حرفاً)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // MCQ options OR Typing input
                    if (mode == QuizMode.MCQ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                question.options.forEachIndexed { idx, option ->
                                    val isSelected = selectedOption == option
                                    val isRight = option == question.correctAnswer
                                    val bgColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.surface
                                        isRight -> studyColors.knownContainer
                                        isSelected && !isRight -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    }
                                    val borderColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                                        isRight -> studyColors.knownContent
                                        isSelected && !isRight -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    Surface(
                                        onClick = {
                                            if (hasAnswered) return@Surface
                                            selectedOption = option
                                            val right = option == question.correctAnswer
                                            if (right) {
                                                correctCount++
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRecordCardResult(question.card.id, Sm2Rating.GOOD)
                                            } else {
                                                missedCards = missedCards + question.card
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRecordCardResult(question.card.id, Sm2Rating.AGAIN)
                                            }
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        color = bgColor,
                                        border = BorderStroke(if (hasAnswered && (isRight || isSelected)) 2.dp else 1.dp, borderColor),
                                        modifier = Modifier.fillMaxWidth().testTag("quiz_option_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            BidiText(
                                                text = option,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (hasAnswered && isRight) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = "صحيح",
                                                    tint = studyColors.knownContent
                                                )
                                            } else if (hasAnswered && isSelected && !isRight) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "خطأ",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = typedInput,
                                    onValueChange = { if (!hasAnswered) typedInput = it },
                                    label = { Text("اكتب إجابتك هنا") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().testTag("quiz_typing_input")
                                )
                                if (!hasAnswered) {
                                    Button(
                                        onClick = {
                                            val result = QuizGenerator.evaluateTypedAnswer(typedInput, question.correctAnswer)
                                            typingEval = result
                                            if (result.isCorrect) {
                                                correctCount++
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRecordCardResult(question.card.id, Sm2Rating.EASY)
                                            } else if (result.isClose) {
                                                missedCards = missedCards + question.card
                                                onRecordCardResult(question.card.id, Sm2Rating.HARD)
                                            } else {
                                                missedCards = missedCards + question.card
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRecordCardResult(question.card.id, Sm2Rating.AGAIN)
                                            }
                                        },
                                        enabled = typedInput.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("quiz_check_button")
                                    ) {
                                        Text("تحقق من الإجابة")
                                    }
                                }
                            }
                        }
                    }

                    // Instant Feedback Card
                    if (hasAnswered) {
                        item {
                            val pct = typingEval?.let { (it.similarity * 100).toInt() }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = if (wasCorrect) studyColors.knownContainer else studyColors.reviewContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            wasCorrect && pct != null -> "إجابة ممتازة! (تطابق $pct%)"
                                            wasCorrect -> "إجابة صحيحة!"
                                            typingEval?.isClose == true -> "قريب جداً! (تطابق ${pct ?: 0}%) — راجع الصياغة الدقيقة:"
                                            else -> "تحتاج مراجعة — الإجابة النموذجية:"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (wasCorrect) studyColors.knownContent else studyColors.reviewContent
                                    )
                                    BidiText(
                                        text = question.correctAnswer,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    if (question.card.evidence.isNotBlank()) {
                                        BidiText(
                                            text = "الدليل (ص ${question.card.sourcePage}): «${question.card.evidence}»",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    if (currentIndex + 1 >= questions.size) isFinished = true
                                    else currentIndex++
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quiz_next_button")
                            ) {
                                Text(if (currentIndex + 1 >= questions.size) "عرض النتيجة" else "السؤال التالي")
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun QuizSummaryView(
    total: Int,
    correct: Int,
    missedCount: Int,
    onRetryMissed: () -> Unit,
    onRestartAll: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio = if (total == 0) 0f else correct.toFloat() / total.toFloat()
    val pct = (ratio * 100).toInt()
    val studyColors = LocalStudyColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
            CircularProgressIndicator(
                progress = { ratio },
                strokeWidth = 10.dp,
                color = if (pct >= 70) studyColors.knownContent else studyColors.reviewContent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = when {
                pct >= 85 -> "أداء رائع واستيعاب متين!"
                pct >= 60 -> "تقدّم ممتاز — ركّز على الأخطاء المتبقية."
                else -> "بداية جيدة — إعادة الأخطاء تثبّت المعلومة."
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "أجبت بشكل صحيح على $correct من أصل $total سؤالاً.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        if (missedCount > 0) {
            Button(
                onClick = onRetryMissed,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(52.dp).testTag("quiz_retry_missed_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("أعد مراجعة الأخطاء فقط ($missedCount)")
            }
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(
            onClick = onRestartAll,
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(48.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("إعادة الاختبار كاملاً")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(48.dp)
        ) {
            Text("العودة للمجموعة")
        }
    }
}
