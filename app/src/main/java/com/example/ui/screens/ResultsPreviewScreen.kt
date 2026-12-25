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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.GenerationResult
import com.example.ui.components.BidiText
import com.example.ui.components.EditCardDialog
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.LocalStudyColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsPreviewScreen(
    result: GenerationResult,
    onUpdateTitle: (String) -> Unit,
    onEditCard: (tempId: String, front: String, back: String, type: CardType, diff: Difficulty, page: Int, section: String?) -> Unit,
    onRemoveCard: (String) -> Unit,
    onAddCard: (front: String, back: String, type: CardType, diff: Difficulty, page: Int, section: String?) -> Unit,
    onSaveDeck: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    var editingCard by remember { mutableStateOf<DraftCard?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("معاينة النتائج (${result.acceptedCards.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("results_add_card_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addCard)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onSaveDeck,
                        enabled = result.acceptedCards.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(54.dp)
                            .testTag("save_deck_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.saveDeck} (${result.acceptedCards.size})")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = result.suggestedTitle,
                        onValueChange = onUpdateTitle,
                        label = { Text("اسم المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Summary stats badges
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    label = "مقبولة: ${result.acceptedCards.size}",
                                    icon = Icons.Rounded.CheckCircle,
                                    containerColor = studyColors.knownContainer,
                                    contentColor = studyColors.knownContent
                                )
                                StatusPill(
                                    label = "مستبعدة: ${result.rejectedCount}",
                                    icon = Icons.Outlined.DeleteOutline,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (result.deduplicatedCount > 0) {
                                    StatusPill(
                                        label = "مكررة أزيلت: ${result.deduplicatedCount}",
                                        icon = Icons.Outlined.WarningAmber,
                                        containerColor = studyColors.reviewContainer,
                                        contentColor = studyColors.reviewContent
                                    )
                                }
                            }
                            Text(
                                text = "المحرك: ${result.usedEngineLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Warnings
                itemsIndexed(result.warnings) { _, warn ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = studyColors.reviewContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = studyColors.reviewContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(warn, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Generated card list
                itemsIndexed(result.acceptedCards, key = { _, c -> c.tempId }) { idx, card ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1} • ${strings.cardTypeLabel(card.type)} • ${strings.difficultyLabel(card.difficulty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(onClick = { editingCard = card }) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = strings.editCard,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onRemoveCard(card.tempId) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = strings.deleteCard,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            BidiText(
                                text = card.front,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BidiText(
                                    text = card.back,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "ص ${card.sourcePage}" + (card.sourceSection?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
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
                onEditCard(card.tempId, f, b, t, d, p, s)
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
}
