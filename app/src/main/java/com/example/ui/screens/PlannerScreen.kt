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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.model.StudyTaskItem
import com.example.domain.model.SubjectSummary
import com.example.ui.theme.LocalStudyColors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    tasks: List<StudyTaskItem>,
    subjects: List<SubjectSummary>,
    onAddTask: (title: String, notes: String, subjectId: String?, minutes: Int, priority: Int) -> Unit,
    onToggleTask: (id: String, completed: Boolean) -> Unit,
    onDeleteTask: (id: String) -> Unit,
    onGenerateExamPlan: () -> Unit,
    navigationIcon: @Composable () -> Unit = {}
) {
    val studyColors = LocalStudyColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    val pendingCount = tasks.count { !it.isCompleted }
    val totalPendingMinutes = tasks.filter { !it.isCompleted }.sumOf { it.estimatedMinutes }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الخطة الدراسية والمهام", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = navigationIcon,
                actions = {
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("planner_add_task_button")) {
                        Icon(Icons.Outlined.Add, contentDescription = "إضافة مهمة")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Banner
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("$pendingCount مهام متبقية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "الوقت المقدر: $totalPendingMinutes دقيقة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onGenerateExamPlan,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("planner_auto_generate_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("توليد خطة مراجعة تلقائية")
                                }
                                OutlinedButton(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("مهمة") }
                            }
                        }
                    }
                }

                // Upcoming Exams Strip
                val examSubjects = subjects.filter { it.examDateMillis != null }
                if (examSubjects.isNotEmpty()) {
                    item {
                        Text("عدّاد الامتحانات القادمة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(examSubjects, key = { "ex_${it.id}" }) { s ->
                        val days = TimeUnit.MILLISECONDS.toDays((s.examDateMillis!! - System.currentTimeMillis()).coerceAtLeast(0L))
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("باقي $days يوم", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                item {
                    Text("قائمة المهام (${tasks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (tasks.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "لا توجد مهام دراسية بعد. اضغط «توليد خطة مراجعة تلقائية» لإنشاء مهام من مجموعاتك المستحقة أو أضف مهمة يدوياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(tasks, key = { it.id }) { task ->
                        val subjName = subjects.firstOrNull { it.id == task.subjectId }?.name
                        val (priorityLabel, priBg, priFg) = when (task.priority) {
                            3 -> Triple("عالية", studyColors.reviewContainer, studyColors.reviewContent)
                            1 -> Triple("خفيفة", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> Triple("عادية", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggleTask(task.id, it) }
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(99.dp), color = priBg) {
                                            Text(priorityLabel, style = MaterialTheme.typography.labelSmall, color = priFg, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                        }
                                        Text("${task.estimatedMinutes} د", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (subjName != null) {
                                            Text("• $subjName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المهمة", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var minutes by remember { mutableIntStateOf(25) }
        var priority by remember { mutableIntStateOf(2) }
        var pickedSubjectId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("مهمة دراسية جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المهمة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظة (اختياري)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 25, 45, 60).forEach { m ->
                            FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text("${m}د") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "خفيفة", 2 to "عادية", 3 to "عالية").forEach { (p, l) ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(l) })
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.take(3).forEach { s ->
                                FilterChip(
                                    selected = pickedSubjectId == s.id,
                                    onClick = { pickedSubjectId = if (pickedSubjectId == s.id) null else s.id },
                                    label = { Text(s.name.take(12)) }
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTask(title, notes, pickedSubjectId, minutes, priority)
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("إضافة") }
            }
        )
    }
}
