package com.example.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardSortOrder
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.DeckSummary
import com.example.domain.model.Difficulty
import com.example.ui.components.BidiText
import com.example.ui.components.EditCardDialog
import com.example.ui.components.FlipFlashcard
import com.example.ui.components.JumpToCardSheet
import com.example.ui.components.RecallStatusChip
import com.example.ui.components.SourceEvidenceBottomSheet
import com.example.ui.strings.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardBrowserScreen(
    deck: DeckSummary,
    rawCards: List<CardWithReview>,
    reduceMotion: Boolean,
    wrapNavigation: Boolean,
    onBack: () -> Unit,
    onSaveLastIndex: (Int) -> Unit,
    onToggleFavorite: (cardId: String, currentFav: Boolean) -> Unit,
    onEditCard: (cardId: String, front: String, back: String, type: CardType, diff: Difficulty, page: Int, section: String?) -> Unit,
    onSpeak: ((String) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current

    var sortOrder by remember { mutableStateOf(CardSortOrder.ORIGINAL) }
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showJumpSheet by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    val displayedCards = remember(rawCards, sortOrder, shuffleSeed) {
        when (sortOrder) {
            CardSortOrder.ORIGINAL -> rawCards.sortedBy { it.orderIndex }
            CardSortOrder.BY_TYPE -> rawCards.sortedBy { it.type.ordinal }
            CardSortOrder.BY_DIFFICULTY -> rawCards.sortedBy { it.difficulty.ordinal }
            CardSortOrder.SHUFFLE -> rawCards.shuffled(kotlin.random.Random(shuffleSeed))
        }
    }

    var currentIndex by remember(deck.id) {
        mutableIntStateOf(deck.lastOpenedCardIndex.coerceIn(0, (rawCards.size - 1).coerceAtLeast(0)))
    }
    var isFlipped by remember(currentIndex) { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(displayedCards.size) {
        if (displayedCards.isNotEmpty() && currentIndex >= displayedCards.size) {
            currentIndex = displayedCards.size - 1
        }
    }

    fun goTo(newIdx: Int) {
        if (displayedCards.isEmpty()) return
        val target = when {
            wrapNavigation && newIdx < 0 -> displayedCards.size - 1
            wrapNavigation && newIdx >= displayedCards.size -> 0
            else -> newIdx.coerceIn(0, displayedCards.size - 1)
        }
        if (target != currentIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentIndex = target
            isFlipped = false
            onSaveLastIndex(target)
        }
    }

    val currentCard = displayedCards.getOrNull(currentIndex)
    val canGoPrev = wrapNavigation || currentIndex > 0
    val canGoNext = wrapNavigation || currentIndex < displayedCards.size - 1

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    BidiText(
                        text = deck.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("browser_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("browser_sort_button")
                        ) {
                            Icon(Icons.Outlined.Sort, contentDescription = "إعادة الترتيب")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("الترتيب الأصلي") },
                                onClick = {
                                    sortOrder = CardSortOrder.ORIGINAL
                                    currentIndex = 0
                                    isFlipped = false
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("عشوائي") },
                                onClick = {
                                    shuffleSeed += 1
                                    sortOrder = CardSortOrder.SHUFFLE
                                    currentIndex = 0
                                    isFlipped = false
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حسب النوع") },
                                onClick = {
                                    sortOrder = CardSortOrder.BY_TYPE
                                    currentIndex = 0
                                    isFlipped = false
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("حسب الصعوبة") },
                                onClick = {
                                    sortOrder = CardSortOrder.BY_DIFFICULTY
                                    currentIndex = 0
                                    isFlipped = false
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                    TextButton(
                        onClick = { showJumpSheet = true },
                        modifier = Modifier.testTag("browser_all_cards_button")
                    ) {
                        Icon(Icons.Outlined.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.allCards)
                    }
                }
            )
        },
        bottomBar = {
            if (currentCard != null) {
                Surface(
                    tonalElevation = 2.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Flip Answer CTA
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isFlipped = !isFlipped
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .height(50.dp)
                                .testTag("browser_flip_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                if (isFlipped) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isFlipped) strings.hideAnswer else strings.showAnswer)
                        }

                        // Fixed bottom Previous / Next controls (never gesture-only!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { goTo(currentIndex - 1) },
                                enabled = canGoPrev,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("browser_prev_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.previous)
                            }
                            OutlinedButton(
                                onClick = { goTo(currentIndex + 1) },
                                enabled = canGoNext,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("browser_next_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.next)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (currentCard == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لا توجد بطاقات لعرضها.")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Progress header
                    val progressFraction = (currentIndex + 1).toFloat() / displayedCards.size.coerceAtLeast(1).toFloat()
                    val progressPct = (progressFraction * 100f).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${currentIndex + 1} من ${displayedCards.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$progressPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        RecallStatusChip(currentCard.recallStatus)
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )

                    Spacer(Modifier.height(4.dp))

                    // Interactive 3D flip card with optional horizontal swipe
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(currentIndex, displayedCards.size, isRtl) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumulator = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccumulator += dragAmount
                                    },
                                    onDragEnd = {
                                        val threshold = 110f
                                        val goNext = if (isRtl) dragAccumulator > threshold else dragAccumulator < -threshold
                                        val goPrev = if (isRtl) dragAccumulator < -threshold else dragAccumulator > threshold
                                        if (goNext) goTo(currentIndex + 1)
                                        else if (goPrev) goTo(currentIndex - 1)
                                        dragAccumulator = 0f
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FlipFlashcard(
                            front = currentCard.front,
                            back = currentCard.back,
                            type = currentCard.type,
                            difficulty = currentCard.difficulty,
                            sourcePage = currentCard.sourcePage,
                            sourceSection = currentCard.sourceSection,
                            isFlipped = isFlipped,
                            isFavorite = currentCard.isFavorite,
                            reduceMotion = reduceMotion,
                            showSourceBadge = deck.showSourceReference,
                            onFlip = { isFlipped = !isFlipped },
                            onToggleFavorite = { onToggleFavorite(currentCard.id, currentCard.isFavorite) },
                            onEdit = { showEditDialog = true },
                            onSpeak = onSpeak?.let { speak ->
                                { speak(if (isFlipped) currentCard.back else currentCard.front) }
                            },
                            onOpenSource = { showSourceSheet = true }
                        )
                    }
                }
            }
        }
    }

    if (showJumpSheet) {
        JumpToCardSheet(
            cards = displayedCards,
            currentIndex = currentIndex,
            onSelectIndex = { goTo(it) },
            onDismiss = { showJumpSheet = false }
        )
    }

    if (showSourceSheet && currentCard != null) {
        SourceEvidenceBottomSheet(
            fileName = deck.originalFileName,
            page = currentCard.sourcePage,
            section = currentCard.sourceSection,
            evidence = currentCard.evidence,
            onDismiss = { showSourceSheet = false }
        )
    }

    if (showEditDialog && currentCard != null) {
        EditCardDialog(
            title = strings.editCard,
            initialFront = currentCard.front,
            initialBack = currentCard.back,
            initialType = currentCard.type,
            initialDifficulty = currentCard.difficulty,
            initialPage = currentCard.sourcePage,
            initialSection = currentCard.sourceSection,
            onDismiss = { showEditDialog = false },
            onSave = { f, b, t, d, p, s ->
                onEditCard(currentCard.id, f, b, t, d, p, s)
                showEditDialog = false
            }
        )
    }
}
