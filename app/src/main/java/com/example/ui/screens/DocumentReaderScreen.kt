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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.NoteItem
import com.example.pipeline.LocalRagEngine
import com.example.ui.components.BidiText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentReaderScreen(
    sourceId: String,
    sourceTitle: String,
    extractedText: String,
    pageCount: Int,
    initialPage: Int,
    notes: List<NoteItem>,
    onBack: () -> Unit,
    onSaveNote: (page: Int, highlight: String, note: String, bookmarked: Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onAskTutorAboutPage: (sourceId: String, page: Int, snippet: String) -> Unit,
    onCreateCardFromPage: (page: Int, snippet: String) -> Unit
) {
    val pages = remember(extractedText, pageCount) {
        LocalRagEngine.parseStoredPages(extractedText, pageCount)
    }
    var pageIdx by remember(pages, initialPage) {
        val found = pages.indexOfFirst { it.first == initialPage }
        mutableIntStateOf(if (found >= 0) found else 0)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialPage, pages) {
        val idx = pages.indexOfFirst { it.first == initialPage }
        if (idx >= 0) pageIdx = idx
    }

    val currentPage = pages.getOrNull(pageIdx)
    val currentPageNum = currentPage?.first ?: 1
    val currentPageText = currentPage?.second ?: ""
    val pageNotes = notes.filter { it.pageNumber == currentPageNum }
    val matchingPages = remember(pages, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else pages.mapIndexedNotNull { idx, p ->
            if (p.second.contains(searchQuery, ignoreCase = true)) idx to p.first else null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        BidiText(
                            text = sourceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "صفحة $currentPageNum من ${pages.size.coerceAtLeast(1)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    val hasBookmark = pageNotes.any { it.isBookmarked }
                    IconButton(
                        onClick = {
                            onSaveNote(
                                currentPageNum,
                                currentPageText.take(120),
                                if (hasBookmark) "إشارة مرجعية" else "صفحة مهمة للمراجعة",
                                true
                            )
                        },
                        modifier = Modifier.testTag("reader_bookmark_button")
                    ) {
                        Icon(
                            if (hasBookmark) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "إشارة مرجعية",
                            tint = if (hasBookmark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showNoteDialog = true },
                        modifier = Modifier.testTag("reader_add_note_button")
                    ) {
                        Icon(Icons.Outlined.NoteAdd, contentDescription = "إضافة ملاحظة")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Search inside document
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث داخل المصدر…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("reader_search_input")
                )

                if (matchingPages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${matchingPages.size} نتائج:", style = MaterialTheme.typography.labelSmall)
                        matchingPages.take(5).forEach { (idx, pNum) ->
                            TextButton(onClick = { pageIdx = idx }) { Text("ص $pNum") }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BidiText(
                                    text = currentPageText.ifBlank { "لا يوجد نص مستخرج لهذه الصفحة." },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }

                    // Quick contextual learning actions
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onAskTutorAboutPage(sourceId, currentPageNum, currentPageText.take(240))
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reader_ask_tutor_button")
                            ) {
                                Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اسأل المدرس", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onCreateCardFromPage(currentPageNum, currentPageText.take(260))
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("reader_make_card_button")
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("بطاقة من الصفحة", maxLines = 1)
                            }
                        }
                    }

                    if (pageNotes.isNotEmpty()) {
                        item {
                            Text("ملاحظات صفحة $currentPageNum", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        items(pageNotes, key = { it.id }) { n ->
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (n.highlightText.isNotBlank()) {
                                            BidiText(
                                                "«${n.highlightText}»",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        BidiText(n.noteText, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteNote(n.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الملاحظة", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Page Turn Controls
                Surface(
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { if (pageIdx > 0) pageIdx-- },
                            enabled = pageIdx > 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                            Text("السابقة")
                        }
                        Text("$currentPageNum / ${pages.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge)
                        TextButton(
                            onClick = { if (pageIdx < pages.lastIndex) pageIdx++ },
                            enabled = pageIdx < pages.lastIndex
                        ) {
                            Text("التالية")
                            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        var noteText by remember { mutableStateOf("") }
        var highlight by remember { mutableStateOf(currentPageText.take(80)) }
        var bookmark by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("إضافة ملاحظة — صفحة $currentPageNum") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = highlight,
                        onValueChange = { highlight = it },
                        label = { Text("مقتطف مظلل (اختياري)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("ملاحظتك") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = bookmark, onCheckedChange = { bookmark = it })
                        Text("تثبيت كإشارة مرجعية")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            onSaveNote(currentPageNum, highlight, noteText, bookmark)
                            showNoteDialog = false
                        }
                    },
                    enabled = noteText.isNotBlank()
                ) { Text("حفظ") }
            }
        )
    }
}
