package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnswerLength
import com.example.domain.model.CardType
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.GenerationFocus
import com.example.domain.model.GenerationOptions
import com.example.domain.model.ProcessingTool
import com.example.ui.strings.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GenerationOptionsScreen(
    document: ExtractedDocument,
    options: GenerationOptions,
    onUpdateOptions: ((GenerationOptions) -> GenerationOptions) -> Unit,
    onStartGeneration: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعداد البطاقات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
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
                        onClick = onStartGeneration,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(54.dp)
                            .testTag("start_generation_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("توليد البطاقات محلياً")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Deck title
                OutlinedTextField(
                    value = options.deckTitle,
                    onValueChange = { txt -> onUpdateOptions { it.copy(deckTitle = txt) } },
                    label = { Text("عنوان المجموعة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_title_input")
                )

                // Fast local processing tool selector
                OptionSectionCard(title = "أداة المعالجة المحلية السريعة") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProcessingTool.entries.forEach { tool ->
                            val selected = options.processingTool == tool
                            Surface(
                                onClick = { onUpdateOptions { it.copy(processingTool = tool) } },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("processing_tool_${tool.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onUpdateOptions { it.copy(processingTool = tool) } }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tool.titleAr,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = tool.subtitleAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Language & Count section
                OptionSectionCard(title = "لغة البطاقات وعددها") {
                    Text("اللغة:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "auto" to "تلقائي من الملف",
                            "ar" to "العربية",
                            "fr" to "Français",
                            "en" to "English"
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = options.languageCode == code,
                                onClick = { onUpdateOptions { it.copy(languageCode = code) } },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("العدد المستهدف:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf<Pair<Int?, String>>(
                            null to "تلقائي",
                            10 to "10",
                            20 to "20",
                            30 to "30",
                            50 to "50"
                        ).forEach { (count, label) ->
                            FilterChip(
                                selected = options.targetCardCount == count,
                                onClick = { onUpdateOptions { it.copy(targetCardCount = count) } },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = options.targetCardCount?.toString().orEmpty(),
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(3)
                            val parsed = digits.toIntOrNull()?.coerceIn(1, 250)
                            onUpdateOptions { it.copy(targetCardCount = parsed) }
                        },
                        label = { Text("عدد مخصص (اختياري، 1 إلى 250)") },
                        placeholder = { Text("اتركه فارغاً للاختيار التلقائي") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_card_count_input")
                    )
                    if (options.targetCardCount != null && document.totalWords < options.targetCardCount * 15) {
                        Text(
                            text = "ملاحظة: نص الدرس قصير نسبياً (${document.totalWords} كلمة)؛ سنولّد فقط البطاقات الموثقة دون اختلاق معلومات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                // Difficulty & Focus
                OptionSectionCard(title = "الصعوبة وتركيز المراجعة") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "mixed" to "مختلط",
                            "easy" to "سهل",
                            "medium" to "متوسط",
                            "hard" to "صعب"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = options.difficultyFilter == key,
                                onClick = { onUpdateOptions { it.copy(difficultyFilter = key) } },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            GenerationFocus.KEY_IDEAS to "أهم الأفكار",
                            GenerationFocus.COMPREHENSIVE to "تغطية شاملة",
                            GenerationFocus.CORE_CONCEPTS to "مفاهيم أساسية"
                        ).forEach { (focus, label) ->
                            FilterChip(
                                selected = options.focus == focus,
                                onClick = { onUpdateOptions { it.copy(focus = focus) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Question types
                OptionSectionCard(title = "أنماط الأسئلة (اتركها غير محددة لوضع مختلط)") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CardType.entries.forEach { type ->
                            val selected = type in options.selectedTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateOptions { current ->
                                        val next = if (selected) current.selectedTypes - type
                                        else current.selectedTypes + type
                                        current.copy(selectedTypes = next)
                                    }
                                },
                                label = { Text(strings.cardTypeLabel(type)) }
                            )
                        }
                    }
                }

                // Answer length & Source reference toggle
                OptionSectionCard(title = "طول الإجابة والمصدر") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = options.answerLength == AnswerLength.SHORT,
                            onClick = { onUpdateOptions { it.copy(answerLength = AnswerLength.SHORT) } },
                            label = { Text("قصيرة (موصى به)") }
                        )
                        FilterChip(
                            selected = options.answerLength == AnswerLength.MEDIUM,
                            onClick = { onUpdateOptions { it.copy(answerLength = AnswerLength.MEDIUM) } },
                            label = { Text("متوسطة") }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إظهار مرجع المصدر", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "عرض رقم الصفحة/الشريحة والمقتطف الداعم لكل بطاقة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = options.showSourceReference,
                            onCheckedChange = { checked ->
                                onUpdateOptions { it.copy(showSourceReference = checked) }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun OptionSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}
