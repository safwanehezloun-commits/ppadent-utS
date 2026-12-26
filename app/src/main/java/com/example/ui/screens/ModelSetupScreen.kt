package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.ai.ModelManager
import com.example.domain.model.ModelState
import com.example.domain.model.ModelStatusInfo
import com.example.domain.model.ModelVariant
import androidx.compose.material3.Switch
import com.example.domain.model.BenchmarkReport
import com.example.domain.model.OrchestratorJob
import com.example.ui.components.BidiText
import com.example.ui.components.StatusPill
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.LocalStudyColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModelSetupScreen(
    modelStatus: ModelStatusInfo,
    selectedVariant: ModelVariant,
    onSelectVariant: (ModelVariant) -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onDeleteModel: () -> Unit,
    onImportLocalGguf: () -> Unit = {},
    powerSaverMode: Boolean = false,
    ramBudgetPercent: Int = 60,
    onSetPowerSaverMode: (Boolean) -> Unit = {},
    benchmarkReport: BenchmarkReport? = null,
    onRunBenchmark: () -> Unit = {},
    orchestratorJobs: List<OrchestratorJob> = emptyList(),
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val studyColors = LocalStudyColors.current
    var activeTier by remember { mutableStateOf("all") }
    val is12GbDevice = modelStatus.totalRamBytes >= 10_000_000_000L
    val filteredModels = remember(activeTier) {
        if (activeTier == "all") ModelVariant.entries
        else ModelVariant.entries.filter { it.ramTier == activeTier }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("النماذج المحلية (GGUF)") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("model_setup_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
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
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Device Hardware Telemetry Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("موارد هاتفك الفعلية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HardwareMetricBox(
                                icon = Icons.Outlined.Memory,
                                label = "الذاكرة RAM",
                                value = if (modelStatus.totalRamBytes > 0L)
                                    ModelManager.formatMb(modelStatus.totalRamBytes) else "—",
                                sub = if (modelStatus.availableRamBytes > 0L)
                                    "متاح الآن ${ModelManager.formatMb(modelStatus.availableRamBytes)}" else "",
                                modifier = Modifier.weight(1f)
                            )
                            HardwareMetricBox(
                                icon = Icons.Outlined.SdStorage,
                                label = "التخزين الحر",
                                value = ModelManager.formatMb(modelStatus.freeStorageBytes),
                                sub = "خاص بالتطبيق",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val effectivePct = if (powerSaverMode) minOf(ramBudgetPercent, 40) else ramBudgetPercent
                        val budgetBytes = (modelStatus.totalRamBytes * effectivePct) / 100L
                        LinearProgressIndicator(
                            progress = { (effectivePct / 100f).coerceIn(0.1f, 0.85f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                        )
                        Text(
                            text = if (modelStatus.totalRamBytes > 0L)
                                "سقف النماذج: ${ModelManager.formatMb(budgetBytes)} ($effectivePct% من الذاكرة) • ${if (powerSaverMode) "وضع توفير الطاقة نشط" else "محسّن لـ 12GB RAM"}"
                            else "سقف النماذج الافتراضي: $effectivePct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("وضع توفير الطاقة والذاكرة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("مسار واحد وسياق مضغوط للحرارة والبطارية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = powerSaverMode,
                                onCheckedChange = onSetPowerSaverMode,
                                modifier = Modifier.testTag("model_power_saver_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onRunBenchmark,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("model_run_benchmark_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("تشغيل اختبار سرعة الفهرسة والاسترجاع على الهاتف")
                        }
                        benchmarkReport?.let { rep ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "نتيجة القياس الفعلي (${rep.profileLabel}): فهرسة ${rep.chunkCountTested} مقطع خلال ${rep.indexingDurationMs}ms • متوسط الاسترجاع ${rep.retrievalDurationMs}ms • التوازي ${rep.concurrencyLimit} • محرك llama.cpp: ${if (rep.nativeRuntimeLinked) "مربوط" else "غير مربوط"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (orchestratorJobs.isNotEmpty()) {
                            Text("مهام منسق الموارد الأخيرة (${orchestratorJobs.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            orchestratorJobs.take(3).forEach { job ->
                                Text(
                                    "• ${job.title} — ${job.state.labelAr} (${job.progressPercent}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Honest Reality Advisory about 50x model size
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (is12GbDevice) "تم اكتشاف ذاكرة 12GB+ — النماذج الفائقة جاهزة!" else "فئة النماذج القوية لهواتف 12GB RAM",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مع 12GB RAM يمكنك تشغيل نماذج 4B (مثل Qwen3-4B وGemma-3-4B) بسرعة ممتازة، أو القفز حتى 7B/8B (14×–16× أكبر من 0.5B) مثل Qwen3-8B وQwen2.5-7B وLlama-3.1-8B. كما يمكنك استيراد أي ملف .gguf محفوظ مسبقاً من هاتفك دون إنترنت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Tier Filter Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "all" to "الكل (${ModelVariant.entries.size})",
                        "flagship_12gb" to "فائق 12GB (4B–8B)",
                        "balanced" to "متوازن (1.5B–3B)",
                        "light" to "خفيف (0.5B)"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = activeTier == key,
                            onClick = { activeTier = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Model Comparison Cards
                Text("اختر نموذجك المحلي:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                filteredModels.forEach { variant ->
                    val selected = variant == selectedVariant
                    val fitsComfortably = modelStatus.totalRamBytes == 0L ||
                        modelStatus.totalRamBytes >= variant.minRamBytes + 1_800_000_000L

                    Surface(
                        onClick = { onSelectVariant(variant) },
                        enabled = modelStatus.state != ModelState.DOWNLOADING,
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("model_card_${variant.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectVariant(variant) },
                                    enabled = modelStatus.state != ModelState.DOWNLOADING
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        BidiText(
                                            text = variant.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = variant.parameterLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${variant.quantLabel}  •  ${variant.speedLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Text(
                                text = variant.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp)
                            )

                            FlowRow(
                                modifier = Modifier.padding(start = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Quality dots
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "العربية ${variant.arabicQualityScore}/5",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }

                                StatusPill(
                                    label = variant.minRamLabel,
                                    icon = if (fitsComfortably) Icons.Rounded.CheckCircle else Icons.Outlined.WarningAmber,
                                    containerColor = if (fitsComfortably) studyColors.knownContainer else studyColors.reviewContainer,
                                    contentColor = if (fitsComfortably) studyColors.knownContent else studyColors.reviewContent
                                )

                                if (variant.isRecommended) {
                                    StatusPill(
                                        label = "موصى به",
                                        icon = Icons.Rounded.AutoAwesome,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                if (variant.isStrongest) {
                                    StatusPill(
                                        label = "الأقوى للهاتف",
                                        icon = Icons.Rounded.Star,
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // Download & Verification Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حالة الملف المحلي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            when (modelStatus.state) {
                                ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME -> StatusPill(
                                    label = "ملف سليم محلياً",
                                    icon = Icons.Rounded.CheckCircle,
                                    containerColor = studyColors.knownContainer,
                                    contentColor = studyColors.knownContent
                                )
                                ModelState.ERROR -> StatusPill(
                                    label = "خطأ في التنزيل",
                                    icon = Icons.Rounded.ErrorOutline,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                                ModelState.DOWNLOADING -> StatusPill(
                                    label = "جاري التنزيل",
                                    icon = Icons.Outlined.Download,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                ModelState.VERIFYING -> StatusPill(
                                    label = "فحص SHA-256",
                                    icon = Icons.Outlined.VerifiedUser,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                else -> StatusPill(
                                    label = if (modelStatus.state == ModelState.PAUSED) "متوقف مؤقتاً" else "غير منزّل",
                                    icon = Icons.Outlined.Info,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (modelStatus.downloadedBytes > 0L || modelStatus.state == ModelState.DOWNLOADING) {
                            val total = modelStatus.totalBytes.coerceAtLeast(1L)
                            val progress = (modelStatus.downloadedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            Text(
                                text = "${ModelManager.formatMb(modelStatus.downloadedBytes)} / ${ModelManager.formatMb(total)} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        modelStatus.sha256Hash?.let { hash ->
                            BidiText(
                                text = "SHA-256: ${hash.take(24)}…${hash.takeLast(10)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = studyColors.knownContent
                            )
                        }

                        modelStatus.errorMessage?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        when (modelStatus.state) {
                            ModelState.DOWNLOADING -> {
                                OutlinedButton(
                                    onClick = onPauseDownload,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("model_pause_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Outlined.Pause, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("إيقاف مؤقت")
                                }
                            }
                            ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME -> {
                                OutlinedButton(
                                    onClick = onDeleteModel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("model_delete_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("حذف ملف النموذج لتحرير المساحة")
                                }
                            }
                            ModelState.VERIFYING -> Unit
                            else -> {
                                Button(
                                    onClick = onStartDownload,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("model_download_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (modelStatus.state == ModelState.PAUSED) "استئناف التنزيل"
                                        else "تنزيل ${selectedVariant.displayName} (${selectedVariant.quantLabel})"
                                    )
                                }
                                OutlinedButton(
                                    onClick = onImportLocalGguf,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("model_import_local_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("استيراد ملف GGUF محفوظ على الهاتف")
                                }
                            }
                        }
                    }
                }

                // Honest technical note regarding native llama.cpp runtime
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "حالة محرك الاستدلال",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (modelStatus.nativeRuntimeLinked) {
                                "مكتبة llama.cpp الأصلية (ARM64) مربوطة بنجاح وجاهزة لتشغيل ملفات GGUF."
                            } else {
                                "تمت ترقية محرك الاستخراج الذكي المحلي إلى الإصدار v2 ويعمل الآن فوراً دون إنترنت. لتشغيل ملف GGUF للاستدلال اللغوي الكامل على المعالج، يلزم ربط ثنائي libllama_android.so (ARM64 NDK)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HardwareMetricBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (sub.isNotBlank()) {
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
