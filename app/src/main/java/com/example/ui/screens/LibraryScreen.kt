package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeckSortOrder
import com.example.domain.model.DeckSummary
import com.example.ui.components.EmptyLibraryIllustration
import com.example.ui.strings.LocalAppStrings

@Composable
fun LibraryScreen(
    decks: List<DeckSummary>,
    onPickFile: () -> Unit,
    onOpenDeck: (String) -> Unit,
    onOpenBrowser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // all, needs_review, favorites
    var sortOrder by remember { mutableStateOf(DeckSortOrder.RECENT) }

    val filteredDecks by remember(decks, searchQuery, filterMode, sortOrder) {
        derivedStateOf {
            decks.filter { deck ->
                val matchesSearch = searchQuery.isBlank() ||
                    deck.title.contains(searchQuery, ignoreCase = true) ||
                    deck.originalFileName.contains(searchQuery, ignoreCase = true)
                val matchesFilter = when (filterMode) {
                    "needs_review" -> deck.dueCount > 0 || deck.needsReviewCount > 0
                    "favorites" -> deck.favoriteCount > 0
                    else -> true
                }
                matchesSearch && matchesFilter
            }.let { list ->
                when (sortOrder) {
                    DeckSortOrder.RECENT -> list.sortedByDescending { it.updatedAt }
                    DeckSortOrder.TITLE -> list.sortedBy { it.title }
                    DeckSortOrder.CARD_COUNT -> list.sortedByDescending { it.cardCount }
                    DeckSortOrder.MASTERY -> list.sortedBy { it.masteryRatio }
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(top = 16.dp)
        ) {
            Text(
                text = strings.navLibrary,
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(12.dp))

            if (decks.isEmpty()) {
                EmptyLibraryIllustration(
                    title = strings.emptyLibraryTitle,
                    subtitle = strings.emptyLibrarySubtitle,
                    actionLabel = strings.pickLessonFile,
                    onAction = onPickFile
                )
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchDecksHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("library_search_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterMode == "all",
                        onClick = { filterMode = "all" },
                        label = { Text("${strings.allDecks} (${decks.size})") }
                    )
                    FilterChip(
                        selected = filterMode == "needs_review",
                        onClick = { filterMode = "needs_review" },
                        label = { Text(strings.needsReviewLabel) }
                    )
                    FilterChip(
                        selected = filterMode == "favorites",
                        onClick = { filterMode = "favorites" },
                        label = { Text(strings.favoritesLabel) }
                    )
                    FilterChip(
                        selected = sortOrder == DeckSortOrder.CARD_COUNT,
                        onClick = {
                            sortOrder = if (sortOrder == DeckSortOrder.CARD_COUNT)
                                DeckSortOrder.RECENT else DeckSortOrder.CARD_COUNT
                        },
                        label = { Text("الأكثر بطاقات") }
                    )
                    FilterChip(
                        selected = sortOrder == DeckSortOrder.MASTERY,
                        onClick = {
                            sortOrder = if (sortOrder == DeckSortOrder.MASTERY)
                                DeckSortOrder.RECENT else DeckSortOrder.MASTERY
                        },
                        label = { Text("الأقل إتقاناً") }
                    )
                }

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filteredDecks.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد مجموعات مطابقة للبحث.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 32.dp)
                            )
                        }
                    } else {
                        items(filteredDecks, key = { it.id }) { deck ->
                            DeckSummaryCard(
                                deck = deck,
                                onOpenDetails = { onOpenDeck(deck.id) },
                                onQuickBrowse = { onOpenBrowser(deck.id) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}
