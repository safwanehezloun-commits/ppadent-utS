package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GenerationProgress
import com.example.domain.model.GenerationStage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.LocalStudyColors

@Composable
fun ProcessingScreen(
    progress: GenerationProgress,
    onCancelKeepPartial: () -> Unit,
    onCancelDiscard: () -> Unit
) {
    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    var showCancelDialog by remember { mutableStateOf(false) }

    val stages = listOf(
        GenerationStage.READING_FILE,
        GenerationStage.EXTRACTING_TEXT,
        GenerationStage.CLEANING_STRUCTURE,
        GenerationStage.CHUNKING,
        GenerationStage.GENERATING,
        GenerationStage.VALIDATING,
        GenerationStage.DEDUPLICATING
    )

    Scaffold { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(56.dp),
                    strokeWidth = 4.dp,
                    color = MaterialTheme.colorScheme.primary
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.stageLabel(progress.stage),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = buildString {
                        if (progress.totalChunks > 0) {
                            append("مقطع ${progress.completedChunks} من ${progress.totalChunks}")
                        } else {
                            append("الخطوة ${progress.stage.stepNumber} من ${progress.stage.totalSteps}")
                        }
                        append(" • ${progress.acceptedCardsCount} بطاقة مكتملة")
                        append(" • ${progress.elapsedSeconds} ثانية")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (progress.totalChunks > 0) {
                    val ratio = (progress.completedChunks.toFloat() / progress.totalChunks.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        stages.forEach { stage ->
                            val isDone = progress.stage.stepNumber > stage.stepNumber ||
                                progress.stage == GenerationStage.COMPLETED
                            val isCurrent = progress.stage == stage
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when {
                                    isDone -> Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = studyColors.knownContent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    isCurrent -> CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    else -> Icon(
                                        Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = strings.stageLabel(stage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isDone || isCurrent) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                progress.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("cancel_generation_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.StopCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إيقاف المعالجة")
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("إيقاف المعالجة؟") },
            text = {
                Text(
                    if (progress.acceptedCardsCount > 0)
                        "لديك ${progress.acceptedCardsCount} بطاقة مكتملة حتى الآن. هل تريد حفظها للمعاينة أم تجاهلها؟"
                    else
                        "لم تكتمل أي بطاقات بعد. هل تريد إلغاء المهمة والعودة؟"
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        onCancelDiscard()
                    }
                ) { Text("تجاهل والعودة") }
            },
            confirmButton = {
                if (progress.acceptedCardsCount > 0) {
                    Button(
                        onClick = {
                            showCancelDialog = false
                            onCancelKeepPartial()
                        }
                    ) { Text("حفظ المكتمل") }
                } else {
                    TextButton(onClick = { showCancelDialog = false }) { Text("متابعة") }
                }
            }
        )
    }
}
