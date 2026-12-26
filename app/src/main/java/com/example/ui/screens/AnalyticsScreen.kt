package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalyticsSnapshot
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSnapshot,
    onOpenDeckReview: (deckId: String) -> Unit,
    navigationIcon: @Composable () -> Unit = {}
) {
    val studyColors = LocalStudyColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = studyColors.knownContent
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تحليلات الإتقان والتقدم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = navigationIcon
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Separate Activity vs Retention/Mastery honestly
                item {
                    Text("النشاط مقابل الإتقان الحقيقي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard("نسبة الإتقان", "${analytics.masteryPercent}%", "${analytics.knownCardsCount} / ${analytics.totalCards}", Modifier.weight(1f))
                        KpiMetricCard("دقة التذكر (14 يوم)", "${analytics.recentAccuracyPercent}%", "من ${analytics.totalReviewsLogged} مراجعة", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard("نسبة التغطية", "${analytics.coveragePercent}%", "${analytics.reviewedCardsCount} بطاقة دُرست", Modifier.weight(1f))
                        KpiMetricCard("متوسط الامتحانات", if (analytics.completedExamsCount == 0) "—" else "${analytics.avgExamScorePercent}%", "${analytics.completedExamsCount} امتحان • ${analytics.activeStudyMinutesEstimate} د", Modifier.weight(1f))
                    }
                }

                // 7-Day Activity Bar Chart (Canvas)
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("نشاط المراجعة — آخر 7 أيام", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val maxCount = (analytics.dailyActivity.maxOfOrNull { it.reviewCount } ?: 1).coerceAtLeast(1)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            ) {
                                val count = analytics.dailyActivity.size.coerceAtLeast(1)
                                val slotW = size.width / count
                                val barW = slotW * 0.56f
                                analytics.dailyActivity.forEachIndexed { idx, pt ->
                                    val x = idx * slotW + (slotW - barW) / 2f
                                    // Background track
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, size.height),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                    val totalH = (pt.reviewCount.toFloat() / maxCount) * size.height
                                    if (totalH > 0f) {
                                        drawRoundRect(
                                            color = primaryColor.copy(alpha = 0.4f),
                                            topLeft = Offset(x, size.height - totalH),
                                            size = Size(barW, totalH),
                                            cornerRadius = CornerRadius(12f, 12f)
                                        )
                                    }
                                    val okH = (pt.correctCount.toFloat() / maxCount) * size.height
                                    if (okH > 0f) {
                                        drawRoundRect(
                                            color = secondaryBarColor,
                                            topLeft = Offset(x, size.height - okH),
                                            size = Size(barW, okH),
                                            cornerRadius = CornerRadius(12f, 12f)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                analytics.dailyActivity.forEach { pt ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${pt.reviewCount}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Mastery by Deck
                if (analytics.deckMastery.isNotEmpty()) {
                    item {
                        Text("إتقان المجموعات مقابل دقة الاحتفاظ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(analytics.deckMastery) { dm ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(dm.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("إتقان ${(dm.masteryRatio * 100).toInt()}% • احتفاظ ${(dm.retentionRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { dm.masteryRatio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                    }
                }

                // Weak Cards Quick Review
                if (analytics.weakCards.isNotEmpty()) {
                    item {
                        Text("بطاقات تحتاج تركيزاً فورياً (${analytics.weakCards.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(analytics.weakCards, key = { it.id }) { card ->
                        Surface(
                            onClick = { onOpenDeckReview(card.deckId) },
                            shape = MaterialTheme.shapes.large,
                            color = studyColors.reviewContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BidiText(card.front, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("صفحة ${card.sourcePage} • انقر لمراجعة المجموعة", style = MaterialTheme.typography.labelSmall, color = studyColors.reviewContent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
