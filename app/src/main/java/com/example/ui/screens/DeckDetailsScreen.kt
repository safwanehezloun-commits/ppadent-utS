package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.domain.model.RecallStatus
import com.example.ui.theme.LocalStudyColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.DeckSummary
import com.example.domain.model.Difficulty
import com.example.ui.components.BidiText
import com.example.ui.components.EditCardDialog
import com.example.ui.components.ExportFormatDialog
import com.example.ui.components.RecallStatusChip
import com.example.ui.strings.LocalAppStrings
import com.example.util.ExportFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailsScreen(
    deck: DeckSummary,
    cards: List<CardWithReview>,
    onBack: () -> Unit,
    onStartReview: () -> Unit,
    onOpenBrowser: () -> Unit,
    onStartQuiz: () -> Unit = onStartReview,
    onOpenMindMap: () -> Unit = onOpenBrowser,
    onStartMatchGame: () -> Unit = onStartReview,
    onToggleFavorite: (cardId: String, currentFav: Boolean) -> Unit,
    onEditCard: (cardId: String, front: String, back: String, type: CardType, diff: Difficulty, page: Int, section: String?) -> Unit,
    onAddCard: (front: String, back: String, type: CardType, diff: Difficulty, page: Int, section: String?) -> Unit,
    onDeleteCard: (String) -> Unit,
    onRenameDeck: (String) -> Unit,
    onDeleteDeck: () -> Unit,
    onExportDeck: (ExportFormat) -> Unit,
    onMergeDuplicateCards: (List<String>) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    var search by remember { mutableStateOf("") }
    var cardFilter by remember { mutableStateOf("all") } // all, favorites, review, known
    var editingCard by remember { mutableStateOf<CardWithReview?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    val duplicateIds = remember(cards) {
        val seen = HashSet<String>()
        cards.filterNot { card ->
            seen.add(com.example.pipeline.LocalRagEngine.normalizeForSearch(card.front))
        }.map { it.id }
    }

    val filteredCards by remember(cards, search, cardFilter) {
        derivedStateOf {
            cards.filter { card ->
                val matchesSearch = search.isBlank() ||
                    card.front.contains(search, ignoreCase = true) ||
                    card.back.contains(search, ignoreCase = true)
                val matchesFilter = when (cardFilter) {
                    "favorites" -> card.isFavorite
                    "review" -> card.recallStatus == RecallStatus.NEEDS_REVIEW
                    "known" -> card.recallStatus == RecallStatus.KNOWN
                    else -> true
                }
                matchesSearch && matchesFilter
            }
        }
    }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("deck_details_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "إعادة تسمية")
                    }
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.testTag("deck_export_button")
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = strings.exportDeck)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("deck_delete_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = strings.deleteDeck,
                            tint = MaterialTheme.colorScheme.error
                        )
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary header card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BidiText(
                                text = "المصدر: ${deck.originalFileName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${deck.cardCount} بطاقة • ${deck.knownCount} متقنة • ${deck.dueCount} للمراجعة",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${(deck.masteryRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { deck.masteryRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            // 2x2 Learning Modes Grid
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DeckModeTile(
                                        title = strings.browseCards,
                                        subtitle = "قلب وتصفح حر",
                                        icon = Icons.Outlined.Style,
                                        enabled = cards.isNotEmpty(),
                                        primaryStyle = true,
                                        onClick = onOpenBrowser,
                                        modifier = Modifier.weight(1f).testTag("open_browser_button")
                                    )
                                    DeckModeTile(
                                        title = "مراجعة ذكية",
                                        subtitle = "${deck.dueCount} مستحقة (SM-2)",
                                        icon = Icons.Outlined.PlayArrow,
                                        enabled = cards.isNotEmpty(),
                                        primaryStyle = false,
                                        onClick = onStartReview,
                                        modifier = Modifier.weight(1f).testTag("start_deck_review_button")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DeckModeTile(
                                        title = "اختبار تفاعلي",
                                        subtitle = "اختيار أو كتابة",
                                        icon = Icons.Rounded.Quiz,
                                        enabled = cards.isNotEmpty(),
                                        primaryStyle = false,
                                        onClick = onStartQuiz,
                                        modifier = Modifier.weight(1f).testTag("start_deck_quiz_button")
                                    )
                                    DeckModeTile(
                                        title = "خريطة ذهنية",
                                        subtitle = "فروع ومخطط هرمي",
                                        icon = Icons.Rounded.AccountTree,
                                        enabled = cards.isNotEmpty(),
                                        primaryStyle = false,
                                        onClick = onOpenMindMap,
                                        modifier = Modifier.weight(1f).testTag("open_deck_mindmap_button")
                                    )
                                }
                                DeckModeTile(
                                    title = "تحدي المطابقة السريع",
                                    subtitle = "طابق الأسئلة بالإجابات مع مؤقت زمني",
                                    icon = Icons.Rounded.SportsEsports,
                                    enabled = cards.size >= 2,
                                    primaryStyle = false,
                                    onClick = onStartMatchGame,
                                    modifier = Modifier.fillMaxWidth().testTag("start_deck_match_button")
                                )
                            }
                        }
                    }
                }

                // Search & Add card controls
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث داخل بطاقات المجموعة…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = cardFilter == "all",
                            onClick = { cardFilter = "all" },
                            label = { Text("الكل (${cards.size})") }
                        )
                        FilterChip(
                            selected = cardFilter == "favorites",
                            onClick = { cardFilter = "favorites" },
                            label = { Text("${strings.favoritesLabel} (${deck.favoriteCount})") }
                        )
                        FilterChip(
                            selected = cardFilter == "review",
                            onClick = { cardFilter = "review" },
                            label = { Text("تحتاج إعادة (${deck.needsReviewCount})") }
                        )
                        FilterChip(
                            selected = cardFilter == "known",
                            onClick = { cardFilter = "known" },
                            label = { Text("متقنة (${deck.knownCount})") }
                        )
                        TextButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("deck_add_card_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addCard)
                        }
                        if (duplicateIds.isNotEmpty()) {
                            TextButton(
                                onClick = { showDuplicateDialog = true },
                                modifier = Modifier.testTag("deck_duplicates_button")
                            ) {
                                Text("دمج المتشابهة (${duplicateIds.size})", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                itemsIndexed(filteredCards, key = { _, c -> c.id }) { idx, card ->
                    Surface(
                        onClick = { editingCard = card },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${card.orderIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    RecallStatusChip(card.recallStatus)
                                }
                                Row {
                                    IconButton(onClick = { onToggleFavorite(card.id, card.isFavorite) }) {
                                        Icon(
                                            if (card.isFavorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = strings.favoritesLabel,
                                            tint = if (card.isFavorite) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCard(card.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = strings.deleteCard,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            BidiText(text = card.front, style = MaterialTheme.typography.titleSmall)
                            BidiText(
                                text = card.back,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.cardTypeLabel(card.type)} • ص ${card.sourcePage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    editingCard?.let { card ->
        EditCardDialog(
            title = strings.editCard,
            initialFront = card.front,
            initialBack = card.back,
            initialType = card.type,
            initialDifficulty = card.difficulty,
            initialPage = card.sourcePage,
            initialSection = card.sourceSection,
            onDismiss = { editingCard = null },
            onSave = { f, b, t, d, p, s ->
                onEditCard(card.id, f, b, t, d, p, s)
                editingCard = null
            }
        )
    }

    if (showAddDialog) {
        EditCardDialog(
            title = strings.addCard,
            initialFront = "",
            initialBack = "",
            initialType = CardType.DIRECT_QA,
            initialDifficulty = Difficulty.MEDIUM,
            initialPage = 1,
            initialSection = null,
            onDismiss = { showAddDialog = false },
            onSave = { f, b, t, d, p, s ->
                onAddCard(f, b, t, d, p, s)
                showAddDialog = false
            }
        )
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(deck.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("إعادة تسمية المجموعة") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameDeck(newName)
                        showRenameDialog = false
                    },
                    enabled = newName.isNotBlank()
                ) { Text(strings.saveChanges) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف المجموعة؟") },
            text = { Text("سيتم حذف «${deck.title}» وجميع بطاقاتها من التطبيق نهائياً. لن يتم حذف ملف الدرس الأصلي من هاتفك.") },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteDeck()
                    }
                ) { Text(strings.confirm) }
            }
        )
    }

    if (showExportDialog) {
        ExportFormatDialog(
            onDismiss = { showExportDialog = false },
            onSelectFormat = onExportDeck
        )
    }

    if (showDuplicateDialog) {
        AlertDialog(
            onDismissRequest = { showDuplicateDialog = false },
            title = { Text("دمج البطاقات المتشابهة") },
            text = {
                Text("تم العثور على ${duplicateIds.size} بطاقات لها نفس نص السؤال بعد التطبيع. هل تريد حذف النسخ المكررة والاحتفاظ بالأصلية؟")
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateDialog = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMergeDuplicateCards(duplicateIds)
                        showDuplicateDialog = false
                    }
                ) { Text("حذف المكرر") }
            }
        )
    }
}

@Composable
private fun DeckModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    primaryStyle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (primaryStyle) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surface
    val contentColor = if (primaryStyle) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    val subColor = if (primaryStyle) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = if (enabled) bgColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (primaryStyle) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primaryStyle) contentColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
