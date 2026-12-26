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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ArtifactItem
import com.example.domain.model.ArtifactType
import com.example.domain.model.DeckSummary
import com.example.domain.model.IndexedSourceSummary
import com.example.ui.components.BidiText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LearningStudioScreen(
    sources: List<IndexedSourceSummary>,
    decks: List<DeckSummary>,
    artifacts: List<ArtifactItem>,
    onGenerateFromSource: (sourceId: String, type: ArtifactType) -> Unit,
    onGenerateFromDeck: (deckId: String, type: ArtifactType) -> Unit,
    onUpdateArtifactContent: (id: String, newMarkdown: String) -> Unit,
    onDeleteArtifact: (id: String) -> Unit,
    onNotify: (String) -> Unit,
    navigationIcon: @Composable () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var targetKind by remember { mutableStateOf(if (sources.isNotEmpty()) "source" else "deck") }
    var selectedSourceId by remember(sources) { mutableStateOf(sources.firstOrNull()?.id) }
    var selectedDeckId by remember(decks) { mutableStateOf(decks.firstOrNull()?.id) }
    var viewingArtifact by remember { mutableStateOf<ArtifactItem?>(null) }
    var editingArtifact by remember { mutableStateOf<ArtifactItem?>(null) }

    val groupedVersions = remember(artifacts) {
        artifacts.groupBy { it.parentGroupKey }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("استوديو التعلم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = navigationIcon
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
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Input selector card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("1. اختر مادة الإنتاج المحلي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = targetKind == "source",
                                    onClick = { targetKind = "source" },
                                    label = { Text("مصادر مفهرسة (${sources.size})") }
                                )
                                FilterChip(
                                    selected = targetKind == "deck",
                                    onClick = { targetKind = "deck" },
                                    label = { Text("مجموعات بطاقات (${decks.size})") }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (targetKind == "source") {
                                    if (sources.isEmpty()) {
                                        Text(
                                            "لا توجد مصادر مفهرسة بعد. استورد درساً أو بدّل إلى مجموعات البطاقات.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        sources.forEach { src ->
                                            FilterChip(
                                                selected = selectedSourceId == src.id,
                                                onClick = { selectedSourceId = src.id },
                                                label = { Text(src.fileName.take(24), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            )
                                        }
                                    }
                                } else {
                                    if (decks.isEmpty()) {
                                        Text(
                                            "لا توجد مجموعات بطاقات بعد.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        decks.forEach { deck ->
                                            FilterChip(
                                                selected = selectedDeckId == deck.id,
                                                onClick = { selectedDeckId = deck.id },
                                                label = { Text(deck.title.take(24), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 8 Artifact Generator Cards
                item {
                    Text("2. ولّد مخرجاً تعليمياً جديداً (مع حفظ الإصدارات)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                item {
                    val canGenerate = (targetKind == "source" && selectedSourceId != null) ||
                        (targetKind == "deck" && selectedDeckId != null)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArtifactType.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { type ->
                                    Surface(
                                        onClick = {
                                            if (targetKind == "source") {
                                                selectedSourceId?.let { onGenerateFromSource(it, type) }
                                            } else {
                                                selectedDeckId?.let { onGenerateFromDeck(it, type) }
                                            }
                                        },
                                        enabled = canGenerate,
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (canGenerate) 0.35f else 0.15f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_gen_${type.key}")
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
                                                Icon(
                                                    Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = type.shortBadgeAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(type.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                type.subtitleAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Saved Versioned Artifacts
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("المخرجات المحفوظة (${artifacts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (artifacts.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "اختر مصدراً أو مجموعة ثم اضغط أي بطاقة أعلاه لإنشاء أول ملخص أو ورقة قوانين أو جدول مقارنة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(artifacts, key = { it.id }) { art ->
                        val versionsCount = groupedVersions[art.parentGroupKey]?.size ?: 1
                        Surface(
                            onClick = { viewingArtifact = art },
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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                "v${art.versionNumber}${if (versionsCount > 1) "/$versionsCount" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (art.isUserEdited) {
                                            Text("معدّل يدوياً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(art.contentMarkdown))
                                            onNotify("تم نسخ المحتوى (Markdown)")
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { editingArtifact = art }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteArtifact(art.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(art.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                BidiText(
                                    text = art.contentMarkdown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    viewingArtifact?.let { art ->
        val siblings = groupedVersions[art.parentGroupKey].orEmpty().sortedByDescending { it.versionNumber }
        AlertDialog(
            onDismissRequest = { viewingArtifact = null },
            title = { Text(art.title, maxLines = 2) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (siblings.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            siblings.forEach { ver ->
                                FilterChip(
                                    selected = ver.id == art.id,
                                    onClick = { viewingArtifact = ver },
                                    label = { Text("الإصدار ${ver.versionNumber}") }
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyColumn(modifier = Modifier.padding(12.dp).height(260.dp)) {
                            item {
                                BidiText(text = art.contentMarkdown, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (art.citations.isNotEmpty()) {
                        Text(
                            text = "مراجع مسنودة: ${art.citations.joinToString(" • ") { "ص ${it.pageNumber}" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    editingArtifact = art
                    viewingArtifact = null
                }) { Text("تعديل") }
            },
            confirmButton = {
                Button(onClick = { viewingArtifact = null }) { Text("إغلاق") }
            }
        )
    }

    editingArtifact?.let { art ->
        var text by remember(art.id) { mutableStateOf(art.contentMarkdown) }
        AlertDialog(
            onDismissRequest = { editingArtifact = null },
            title = { Text("تعديل ${art.type.titleAr}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { editingArtifact = null }) { Text("إلغاء") }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateArtifactContent(art.id, text)
                    editingArtifact = null
                }) { Text("حفظ") }
            }
        )
    }
}
