package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeckSortOrder
import com.example.domain.model.DeckSummary
import com.example.domain.model.IndexedSourceSummary
import com.example.domain.model.SourceStatus
import com.example.domain.model.SubjectSummary
import com.example.ui.components.BidiText
import com.example.ui.components.EmptyLibraryIllustration
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.LocalStudyColors
import java.util.concurrent.TimeUnit

@Composable
fun LibraryScreen(
    decks: List<DeckSummary>,
    subjects: List<SubjectSummary> = emptyList(),
    sources: List<IndexedSourceSummary> = emptyList(),
    onPickFile: () -> Unit,
    onOpenDeck: (String) -> Unit,
    onOpenBrowser: (String) -> Unit,
    onSaveSubject: (name: String, description: String, examDaysAhead: Int?) -> Unit = { _, _, _ -> },
    onDeleteSubject: (String) -> Unit = {},
    onOpenSourceReader: (String) -> Unit = {},
    onAskTutorWithSource: (String) -> Unit = {},
    onDeleteSource: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 Decks, 1 Subjects, 2 Sources
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") }
    var sortOrder by remember { mutableStateOf(DeckSortOrder.RECENT) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }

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
                .widthIn(max = 700.dp)
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مكتبتي وموادي",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (activeTab == 1) {
                    TextButton(
                        onClick = { showAddSubjectDialog = true },
                        modifier = Modifier.testTag("library_add_subject_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مادة جديدة")
                    }
                } else {
                    TextButton(
                        onClick = onPickFile,
                        modifier = Modifier.testTag("library_import_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استيراد")
                    }
                }
            }

            // Segmented Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("المجموعات (${decks.size})") },
                    modifier = Modifier.testTag("library_tab_decks")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("المواد (${subjects.size})") },
                    modifier = Modifier.testTag("library_tab_subjects")
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("المصادر المفهرسة (${sources.size})") },
                    modifier = Modifier.testTag("library_tab_sources")
                )
            }

            when (activeTab) {
                0 -> {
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
                        Spacer(Modifier.height(8.dp))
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
                                selected = sortOrder == DeckSortOrder.MASTERY,
                                onClick = {
                                    sortOrder = if (sortOrder == DeckSortOrder.MASTERY)
                                        DeckSortOrder.RECENT else DeckSortOrder.MASTERY
                                },
                                label = { Text("الأقل إتقاناً") }
                            )
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredDecks, key = { it.id }) { deck ->
                                DeckSummaryCard(
                                    deck = deck,
                                    onOpenDetails = { onOpenDeck(deck.id) },
                                    onQuickBrowse = { onOpenBrowser(deck.id) }
                                )
                            }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (subjects.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text("نظّم دروسك في مواد دراسية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "أضف موادك (رياضيات، فيزياء، أحياء...) مع تاريخ الامتحان لربط المصادر والمجموعات والمهام.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(onClick = { showAddSubjectDialog = true }) {
                                            Text("إنشاء أول مادة")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(subjects, key = { it.id }) { subj ->
                                val daysLeft = subj.examDateMillis?.let {
                                    val diff = it - System.currentTimeMillis()
                                    TimeUnit.MILLISECONDS.toDays(diff).coerceAtLeast(0L)
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(subj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            if (subj.description.isNotBlank()) {
                                                Text(subj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                            Text(
                                                "${subj.deckCount} مجموعات • ${subj.sourceCount} مصادر • ${subj.openTaskCount} مهام مفتوحة" +
                                                    (if (daysLeft != null) " • الامتحان بعد $daysLeft يوم" else ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSubject(subj.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المادة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (sources.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text("لا توجد مصادر مفهرسة بعد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "كل ملف PDF أو DOCX أو TXT تستورده يُفهرس محلياً تلقائياً ليدعم القارئ والمدرس الذكي واستوديو التعلم.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(onClick = onPickFile) { Text("استيراد ملف الآن") }
                                    }
                                }
                            }
                        } else {
                            items(sources, key = { it.id }) { src ->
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
                                            BidiText(
                                                text = src.fileName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val isIndexed = src.status == SourceStatus.INDEXED || src.chunkCount > 0
                                            StatusPill(
                                                label = src.status.labelAr,
                                                icon = if (isIndexed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                                containerColor = if (isIndexed) studyColors.knownContainer else studyColors.reviewContainer,
                                                contentColor = if (isIndexed) studyColors.knownContent else studyColors.reviewContent
                                            )
                                        }
                                        Text(
                                            "${src.pageCount} صفحة • ${src.chunkCount} مقطع مفهرس • ${src.noteCount} ملاحظات" +
                                                (if (src.lowTextPages.isNotEmpty()) " • تنبيه: ${src.lowTextPages.size} صفحات نص منخفض" else ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { onOpenSourceReader(src.id) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("قراءة", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { onAskTutorWithSource(src.id) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("اسأل المدرس", maxLines = 1)
                                            }
                                            IconButton(onClick = { onDeleteSource(src.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المصدر", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var daysStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("إضافة مادة دراسية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم المادة (مثال: الفيزياء)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("وصف مختصر (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysStr,
                        onValueChange = { daysStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("كم يوماً متبقياً للامتحان؟ (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSubject(name, desc, daysStr.toIntOrNull())
                        showAddSubjectDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("حفظ") }
            }
        )
    }
}
