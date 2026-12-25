package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Timer
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeckSummary
import com.example.domain.model.RecallStatus
import com.example.domain.model.ReviewFilter
import com.example.domain.model.Sm2Rating
import com.example.ui.ReviewSessionState
import com.example.ui.components.BidiText
import com.example.ui.components.EmptyLibraryIllustration
import com.example.ui.components.FlipFlashcard
import com.example.ui.components.SourceEvidenceBottomSheet
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.LocalStudyColors
import kotlinx.coroutines.delay

@Composable
fun ReviewHubScreen(
    decks: List<DeckSummary>,
    dailyStreakDays: Int = 0,
    totalXp: Int = 0,
    reviewedTodayCount: Int = 0,
    dailyGoalCards: Int = 20,
    onStartReview: (String) -> Unit,
    onStartAllDecksReview: (ReviewFilter) -> Unit = { _ -> decks.firstOrNull()?.let { onStartReview(it.id) } },
    onStartQuiz: (String) -> Unit = { onStartReview(it) },
    onOpenMindMap: (String) -> Unit = { onStartReview(it) },
    onStartMatchGame: (String) -> Unit = { onStartReview(it) },
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val dueDecks = remember(decks) { decks.sortedByDescending { it.dueCount } }
    val totalDue = remember(decks) { decks.sumOf { it.dueCount } }
    val totalCards = remember(decks) { decks.sumOf { it.cardCount } }
    var selectedFilter by remember { mutableStateOf(ReviewFilter.DUE) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.navReview,
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = "مركز المراجعة المتباعدة (SM-2) والتركيز اليومي",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Goal + Streak + XP Card
            item {
                val goalProgress = (reviewedTodayCount.toFloat() / dailyGoalCards.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { goalProgress },
                                strokeWidth = 6.dp,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "هدف اليوم: $reviewedTodayCount / $dailyGoalCards بطاقة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "$dailyStreakDays يوم",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                Text(
                                    text = "$totalXp XP",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Built-in Pomodoro Focus Timer
            item {
                PomodoroFocusCard()
            }

            if (dueDecks.isEmpty()) {
                item {
                    EmptyLibraryIllustration(
                        title = strings.reviewEmptyTitle,
                        subtitle = strings.reviewEmptySubtitle,
                        actionLabel = strings.pickLessonFile,
                        onAction = onPickFile
                    )
                }
            } else {
                // Cross-deck Review Filter & Smart Start CTA
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReviewFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(filter.labelAr) },
                                    modifier = Modifier.testTag("review_filter_${filter.key}")
                                )
                            }
                        }
                        Button(
                            onClick = { onStartAllDecksReview(selectedFilter) },
                            enabled = totalCards > 0,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("review_all_decks_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (selectedFilter) {
                                    ReviewFilter.DUE -> "مراجعة كل المستحقات ($totalDue)"
                                    else -> "جلسة شاملة • ${selectedFilter.labelAr}"
                                }
                            )
                        }
                    }
                }

                items(dueDecks, key = { it.id }) { deck ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BidiText(
                                        text = deck.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${deck.dueCount} مستحقة • ${deck.needsReviewCount} إعادة • إتقان ${(deck.masteryRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onStartReview(deck.id) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.testTag("review_deck_button_${deck.id}")
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.startReview)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onStartQuiz(deck.id) },
                                    enabled = deck.cardCount > 0,
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اختبار", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onStartMatchGame(deck.id) },
                                    enabled = deck.cardCount >= 2,
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("مطابقة", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenMindMap(deck.id) },
                                    enabled = deck.cardCount > 0,
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خريطة", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PomodoroFocusCard() {
    val haptic = LocalHapticFeedback.current
    val studyColors = LocalStudyColors.current
    var presetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            isCompleted = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                delay(550L)
                tone.release()
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeText = "%02d:%02d".format(mins, secs)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isCompleted) studyColors.knownContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) studyColors.knownContent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isCompleted) studyColors.knownContent.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isCompleted) Icons.Rounded.NotificationsActive else Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = if (isCompleted) studyColors.knownContent
                            else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isCompleted) "انتهت جلسة التركيز!" else "مؤقت التركيز (Pomodoro)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isCompleted) studyColors.knownContent else MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(25, 15, 5).forEach { m ->
                            Surface(
                                onClick = {
                                    presetMinutes = m
                                    remainingSeconds = m * 60
                                    isRunning = false
                                    isCompleted = false
                                },
                                shape = MaterialTheme.shapes.small,
                                color = if (presetMinutes == m) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("pomodoro_preset_${m}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "${m}د",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (presetMinutes == m) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isCompleted) studyColors.knownContent else MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = {
                        if (isCompleted || remainingSeconds == 0) {
                            remainingSeconds = presetMinutes * 60
                            isCompleted = false
                            isRunning = true
                        } else {
                            isRunning = !isRunning
                        }
                    },
                    modifier = Modifier.testTag("pomodoro_toggle_button")
                ) {
                    Icon(
                        if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isRunning) "إيقاف مؤقت" else "بدء المؤقت"
                    )
                }
                IconButton(
                    onClick = {
                        isRunning = false
                        isCompleted = false
                        remainingSeconds = presetMinutes * 60
                    },
                    modifier = Modifier.testTag("pomodoro_reset_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "إعادة ضبط المؤقت")
                }
            }
            AnimatedVisibility(visible = isCompleted) {
                Text(
                    text = "أحسنت! خذ استراحة قصيرة لمدة 5 دقائق قبل بدء جلسة البطاقات التالية.",
                    style = MaterialTheme.typography.labelMedium,
                    color = studyColors.knownContent,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSessionScreen(
    state: ReviewSessionState,
    reduceMotion: Boolean,
    onFlip: () -> Unit,
    onAnswer: (RecallStatus) -> Unit,
    onAnswerSm2: (Sm2Rating) -> Unit = { rating ->
        onAnswer(
            when (rating) {
                Sm2Rating.AGAIN -> RecallStatus.NEEDS_REVIEW
                Sm2Rating.HARD -> RecallStatus.NEEDS_REVIEW
                Sm2Rating.GOOD -> RecallStatus.KNOWN
                Sm2Rating.EASY -> RecallStatus.KNOWN
            }
        )
    },
    onToggleFavorite: ((String, Boolean) -> Unit)? = null,
    onSpeak: ((String) -> Unit)? = null,
    onFinish: () -> Unit
) {
    BackHandler { onFinish() }

    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    val haptic = LocalHapticFeedback.current
    var showSourceSheet by remember { mutableStateOf(false) }

    val card = state.cards.getOrNull(state.currentIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    BidiText(
                        text = state.deckTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onFinish) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            if (state.isComplete || card == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = studyColors.knownContent,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = strings.sessionCompleteTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.sessionCompleteSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            SessionStat("${state.knownCount}", "متقنة", studyColors.knownContent)
                            SessionStat("${state.reviewAgainCount}", "للمراجعة", studyColors.reviewContent)
                            SessionStat("${state.skippedCount}", strings.skip, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = onFinish,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("العودة")
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${state.currentIndex + 1} من ${state.cards.size}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "متقنة: ${state.knownCount} • إعادة: ${state.reviewAgainCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ((state.currentIndex + 1).toFloat() / state.cards.size.coerceAtLeast(1).toFloat()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        FlipFlashcard(
                            front = card.front,
                            back = card.back,
                            type = card.type,
                            difficulty = card.difficulty,
                            sourcePage = card.sourcePage,
                            sourceSection = card.sourceSection,
                            isFlipped = state.isFlipped,
                            isFavorite = card.isFavorite,
                            reduceMotion = reduceMotion,
                            showSourceBadge = true,
                            onFlip = onFlip,
                            onToggleFavorite = onToggleFavorite?.let { fn -> { fn(card.id, card.isFavorite) } },
                            onSpeak = onSpeak?.let { speak ->
                                { speak(if (state.isFlipped) card.back else card.front) }
                            },
                            onOpenSource = { showSourceSheet = true }
                        )
                    }

                    if (!state.isFlipped) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFlip()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("review_show_answer_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.showAnswer)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "قيّم استرجاعك للمعلومة (جدولة SM-2):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Sm2Button(
                                    rating = Sm2Rating.AGAIN,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAnswerSm2(Sm2Rating.AGAIN)
                                    },
                                    modifier = Modifier.weight(1f).testTag("review_again_button")
                                )
                                Sm2Button(
                                    rating = Sm2Rating.HARD,
                                    containerColor = studyColors.reviewContainer,
                                    contentColor = studyColors.reviewContent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAnswerSm2(Sm2Rating.HARD)
                                    },
                                    modifier = Modifier.weight(1f).testTag("review_hard_button")
                                )
                                Sm2Button(
                                    rating = Sm2Rating.GOOD,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAnswerSm2(Sm2Rating.GOOD)
                                    },
                                    modifier = Modifier.weight(1f).testTag("review_know_button")
                                )
                                Sm2Button(
                                    rating = Sm2Rating.EASY,
                                    containerColor = studyColors.knownContainer,
                                    contentColor = studyColors.knownContent,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAnswerSm2(Sm2Rating.EASY)
                                    },
                                    modifier = Modifier.weight(1f).testTag("review_easy_button")
                                )
                            }
                            OutlinedButton(
                                onClick = { onAnswer(RecallStatus.SKIPPED) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("review_skip_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.skip)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSourceSheet && card != null) {
        SourceEvidenceBottomSheet(
            fileName = state.deckOriginalFileName.ifBlank { state.deckTitle },
            page = card.sourcePage,
            section = card.sourceSection,
            evidence = card.evidence,
            onDismiss = { showSourceSheet = false }
        )
    }
}

@Composable
private fun Sm2Button(
    rating: Sm2Rating,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        modifier = modifier.height(60.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = rating.labelAr,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = rating.hintAr,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SessionStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
