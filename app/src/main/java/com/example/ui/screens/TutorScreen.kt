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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CitationRef
import com.example.domain.model.IndexedSourceSummary
import com.example.domain.model.ProvenanceBadge
import com.example.domain.model.TutorActionMode
import com.example.domain.model.TutorConversationSummary
import com.example.domain.model.TutorMessageItem
import com.example.ui.components.BidiText
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalStudyColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TutorScreen(
    conversations: List<TutorConversationSummary>,
    activeConversationId: String?,
    messages: List<TutorMessageItem>,
    sources: List<IndexedSourceSummary>,
    selectedSourceIds: Set<String>,
    onSelectConversation: (String) -> Unit,
    onNewConversation: () -> Unit,
    onDeleteConversation: (String) -> Unit,
    onToggleSourceScope: (String) -> Unit,
    onSendMessage: (query: String, mode: TutorActionMode) -> Unit,
    onSaveToGlossary: (text: String) -> Unit,
    onOpenReaderPage: (sourceId: String, page: Int) -> Unit,
    onImportSource: () -> Unit,
    navigationIcon: @Composable () -> Unit = {}
) {
    val studyColors = LocalStudyColors.current
    var inputText by remember { mutableStateOf("") }
    var activeMode by remember { mutableStateOf(TutorActionMode.ASK) }
    var inspectedCitation by remember { mutableStateOf<CitationRef?>(null) }
    var showConversationsDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("المدرس الذكي المحلي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (selectedSourceIds.isEmpty()) "بدون مصدر محدد • يعمل أيضاً كحلال رياضيات"
                            else "نطاق الإجابة: ${selectedSourceIds.size} مصدر مفهرس",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = navigationIcon,
                actions = {
                    IconButton(
                        onClick = { showConversationsDialog = true },
                        modifier = Modifier.testTag("tutor_history_button")
                    ) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = "سجل المحادثات")
                    }
                    IconButton(
                        onClick = onNewConversation,
                        modifier = Modifier.testTag("tutor_new_chat_button")
                    ) {
                        Icon(Icons.Outlined.AddComment, contentDescription = "محادثة جديدة")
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
                // Scoped Source Picker Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (sources.isEmpty()) {
                        OutlinedButton(
                            onClick = onImportSource,
                            modifier = Modifier.testTag("tutor_import_source_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أضف درساً مفهرساً للإسناد")
                        }
                    } else {
                        sources.forEach { src ->
                            val selected = src.id in selectedSourceIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleSourceScope(src.id) },
                                label = {
                                    Text(
                                        src.fileName.take(22),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("tutor_scope_chip_${src.id.take(6)}")
                            )
                        }
                    }
                }

                // Mode Action Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TutorActionMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            TutorActionMode.MATH_SOLVE -> Icons.Outlined.Calculate
                            TutorActionMode.SOCRATIC -> Icons.Outlined.Psychology
                            else -> Icons.Rounded.AutoAwesome
                        }
                        FilterChip(
                            selected = activeMode == mode,
                            onClick = { activeMode = mode },
                            label = { Text(mode.labelAr) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("tutor_mode_${mode.key}")
                        )
                    }
                }

                // Messages Feed
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "مدرسك المحلي المحصور في مصادرك",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "كل إجابة هنا تُبنى محلياً دون إنترنت ومن الملفات المحددة بالأعلى فقط، مع إظهار شارة التوثيق ومقتطفات الصفحات. جرّب أحد الاقتراحات:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val prompts = listOf(
                                            "اشرح الفكرة الرئيسية ببساطة" to TutorActionMode.SIMPLE_EXPLAIN,
                                            "اختبر فهمي بأسلوب سقراطي" to TutorActionMode.SOCRATIC,
                                            "حل: x^2 - 5x + 6 = 0" to TutorActionMode.MATH_SOLVE,
                                            "احسب: m=5 a=9.8" to TutorActionMode.MATH_SOLVE
                                        )
                                        prompts.forEach { (prompt, mode) ->
                                            OutlinedButton(
                                                onClick = {
                                                    activeMode = mode
                                                    onSendMessage(prompt, mode)
                                                }
                                            ) {
                                                Text(prompt, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isUser = msg.role == "user"
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isUser) Alignment.Start else Alignment.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isUser) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface,
                                    border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.widthIn(max = 520.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!isUser) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                when (msg.provenance) {
                                                    ProvenanceBadge.GROUNDED_SOURCE -> StatusPill(
                                                        label = msg.provenance.labelAr,
                                                        icon = Icons.Rounded.CheckCircle,
                                                        containerColor = studyColors.knownContainer,
                                                        contentColor = studyColors.knownContent
                                                    )
                                                    ProvenanceBadge.INSUFFICIENT_EVIDENCE -> StatusPill(
                                                        label = msg.provenance.labelAr,
                                                        icon = Icons.Rounded.WarningAmber,
                                                        containerColor = studyColors.reviewContainer,
                                                        contentColor = studyColors.reviewContent
                                                    )
                                                    ProvenanceBadge.LOCAL_METHODIC -> StatusPill(
                                                        label = msg.provenance.labelAr,
                                                        icon = Icons.Outlined.Calculate,
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onSaveToGlossary(msg.content) },
                                                    modifier = Modifier.testTag("tutor_save_glossary_${msg.id.take(6)}")
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.BookmarkAdd,
                                                        contentDescription = "حفظ في قاموس المصطلحات",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        BidiText(
                                            text = msg.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isUser) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (msg.citations.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                msg.citations.forEachIndexed { idx, ref ->
                                                    Surface(
                                                        onClick = { inspectedCitation = ref },
                                                        shape = RoundedCornerShape(99.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                        modifier = Modifier.testTag("tutor_citation_${idx}")
                                                    ) {
                                                        Text(
                                                            text = "مرجع ${idx + 1} • ص ${ref.pageNumber}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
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

                // Composer Bar
                Surface(
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text(activeMode.hintAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            maxLines = 3,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tutor_input_field")
                        )
                        Button(
                            onClick = {
                                val text = inputText.trim()
                                if (text.isNotEmpty()) {
                                    onSendMessage(text, activeMode)
                                    inputText = ""
                                }
                            },
                            enabled = inputText.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("tutor_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال")
                        }
                    }
                }
            }
        }
    }

    inspectedCitation?.let { ref ->
        AlertDialog(
            onDismissRequest = { inspectedCitation = null },
            title = { Text("مرجع من صفحة ${ref.pageNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ref.sourceName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (!ref.sectionTitle.isNullOrBlank()) {
                        Text(ref.sectionTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        BidiText(
                            text = ref.excerpt,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedCitation = null }) { Text("إغلاق") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onOpenReaderPage(ref.sourceId, ref.pageNumber)
                        inspectedCitation = null
                    }
                ) { Text("فتح الصفحة") }
            }
        )
    }

    if (showConversationsDialog) {
        AlertDialog(
            onDismissRequest = { showConversationsDialog = false },
            title = { Text("جلسات المدرس المحفوظة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (conversations.isEmpty()) {
                        Text("لا توجد محادثات سابقة بعد.")
                    } else {
                        conversations.forEach { conv ->
                            Surface(
                                onClick = {
                                    onSelectConversation(conv.id)
                                    showConversationsDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (conv.id == activeConversationId) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(conv.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text("${conv.messageCount} رسائل", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المحادثة")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showConversationsDialog = false }) { Text("إغلاق") }
            }
        )
    }
}
