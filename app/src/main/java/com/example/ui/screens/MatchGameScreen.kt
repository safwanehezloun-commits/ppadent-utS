package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardWithReview
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors
import kotlinx.coroutines.delay

data class MatchTileItem(
    val cardId: String,
    val text: String,
    val isPrompt: Boolean
)

object MatchGameHelper {
    fun buildRound(cards: List<CardWithReview>, maxPairs: Int = 6): Pair<List<MatchTileItem>, List<MatchTileItem>> {
        val selected = cards
            .filter { it.front.isNotBlank() && it.back.isNotBlank() }
            .distinctBy { it.id }
            .shuffled()
            .take(maxPairs.coerceAtLeast(2))
        val prompts = selected.map { MatchTileItem(it.id, it.front, isPrompt = true) }.shuffled()
        val answers = selected.map { MatchTileItem(it.id, it.back, isPrompt = false) }.shuffled()
        return prompts to answers
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchGameScreen(
    deckTitle: String,
    cards: List<CardWithReview>,
    onBack: () -> Unit,
    onRoundComplete: (xpReward: Int) -> Unit = {}
) {
    BackHandler { onBack() }

    val haptic = LocalHapticFeedback.current
    val studyColors = LocalStudyColors.current

    var roundKey by remember { mutableIntStateOf(0) }
    val (prompts, answers) = remember(cards, roundKey) {
        MatchGameHelper.buildRound(cards, maxPairs = 6)
    }

    var selectedPromptId by remember(roundKey) { mutableStateOf<String?>(null) }
    var selectedAnswerId by remember(roundKey) { mutableStateOf<String?>(null) }
    var matchedIds by remember(roundKey) { mutableStateOf<Set<String>>(emptySet()) }
    var mismatchPair by remember(roundKey) { mutableStateOf<Pair<String, String>?>(null) }
    var mistakes by remember(roundKey) { mutableIntStateOf(0) }
    var elapsedSeconds by remember(roundKey) { mutableIntStateOf(0) }
    var bestSeconds by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var rewardGiven by remember(roundKey) { mutableStateOf(false) }

    val totalPairs = prompts.size
    val isFinished = totalPairs > 0 && matchedIds.size == totalPairs

    LaunchedEffect(roundKey, isFinished, totalPairs) {
        while (!isFinished && totalPairs > 0) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(isFinished) {
        if (isFinished && !rewardGiven) {
            rewardGiven = true
            if (elapsedSeconds < bestSeconds) bestSeconds = elapsedSeconds
            val xp = (totalPairs * 6 - mistakes * 2).coerceAtLeast(10)
            onRoundComplete(xp)
        }
    }

    LaunchedEffect(mismatchPair) {
        if (mismatchPair != null) {
            delay(520L)
            mismatchPair = null
            selectedPromptId = null
            selectedAnswerId = null
        }
    }

    fun evaluatePair(promptId: String?, answerId: String?) {
        if (promptId == null || answerId == null) return
        if (promptId == answerId) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            matchedIds = matchedIds + promptId
            selectedPromptId = null
            selectedAnswerId = null
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            mistakes += 1
            mismatchPair = promptId to answerId
        }
    }

    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val timerLabel = "%02d:%02d".format(mins, secs)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        BidiText(
                            text = "تحدي المطابقة • $deckTitle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "${matchedIds.size} / $totalPairs أزواج • أخطاء: $mistakes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("match_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = timerLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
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
            if (totalPairs < 2) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "أضف بطاقتين على الأقل في هذه المجموعة لتشغيل تحدي المطابقة.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (isFinished) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(Modifier.height(24.dp))
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = studyColors.knownContent,
                        modifier = Modifier.size(72.dp)
                    )
                    Text(
                        text = "أنهيت الجولة بنجاح!",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(timerLabel, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                Text("الزمن", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$mistakes", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = if (mistakes == 0) studyColors.knownContent else studyColors.reviewContent)
                                Text("الأخطاء", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (bestSeconds < Int.MAX_VALUE) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("%02d:%02d".format(bestSeconds / 60, bestSeconds % 60), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = studyColors.knownContent)
                                    Text("الأفضل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { roundKey += 1 },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("match_replay_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("جولة جديدة")
                    }
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("العودة للمجموعة")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LinearProgressIndicator(
                            progress = { matchedIds.size.toFloat() / totalPairs.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "اختر سؤالاً من العمود الأول ثم الإجابة المطابقة له من العمود الثاني",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "الأسئلة",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                prompts.forEachIndexed { idx, item ->
                                    val isMatched = item.cardId in matchedIds
                                    val isSelected = selectedPromptId == item.cardId
                                    val isWrong = mismatchPair?.first == item.cardId
                                    MatchTileCard(
                                        text = item.text,
                                        isMatched = isMatched,
                                        isSelected = isSelected,
                                        isWrong = isWrong,
                                        onClick = {
                                            if (!isMatched && mismatchPair == null) {
                                                selectedPromptId = if (isSelected) null else item.cardId
                                                evaluatePair(selectedPromptId, selectedAnswerId)
                                            }
                                        },
                                        modifier = Modifier.testTag("match_prompt_$idx")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "الإجابات",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                answers.forEachIndexed { idx, item ->
                                    val isMatched = item.cardId in matchedIds
                                    val isSelected = selectedAnswerId == item.cardId
                                    val isWrong = mismatchPair?.second == item.cardId
                                    MatchTileCard(
                                        text = item.text,
                                        isMatched = isMatched,
                                        isSelected = isSelected,
                                        isWrong = isWrong,
                                        onClick = {
                                            if (!isMatched && mismatchPair == null) {
                                                selectedAnswerId = if (isSelected) null else item.cardId
                                                evaluatePair(selectedPromptId, selectedAnswerId)
                                            }
                                        },
                                        modifier = Modifier.testTag("match_answer_$idx")
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun MatchTileCard(
    text: String,
    isMatched: Boolean,
    isSelected: Boolean,
    isWrong: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studyColors = LocalStudyColors.current
    val targetBg = when {
        isMatched -> studyColors.knownContainer.copy(alpha = 0.55f)
        isWrong -> MaterialTheme.colorScheme.errorContainer
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val targetBorder = when {
        isMatched -> studyColors.knownContent.copy(alpha = 0.45f)
        isWrong -> MaterialTheme.colorScheme.error
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val bg by animateColorAsState(targetBg, tween(180), label = "tile_bg")
    val borderColor by animateColorAsState(targetBorder, tween(180), label = "tile_border")

    Surface(
        onClick = onClick,
        enabled = !isMatched,
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(if (isSelected || isWrong) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .alpha(if (isMatched) 0.45f else 1f)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BidiText(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                ),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
