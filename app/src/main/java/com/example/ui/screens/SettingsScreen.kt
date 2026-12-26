package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.TrackChanges
import com.example.domain.model.AppThemePalette
import com.example.ui.theme.AllThemeSpecs
import com.example.ui.theme.ThemeSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettingsData
import com.example.domain.model.ModelState
import com.example.domain.model.ModelStatusInfo
import com.example.domain.model.ThemeMode
import com.example.ui.strings.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsData,
    modelStatus: ModelStatusInfo,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemePalette: (AppThemePalette) -> Unit,
    onSetDailyGoalCards: (Int) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetWrapNav: (Boolean) -> Unit,
    onToggleOcrLang: (String) -> Unit,
    onOpenModelSetup: () -> Unit,
    onClearCache: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSetPowerSaverMode: (Boolean) -> Unit = {},
    onSetRamBudgetPercent: (Int) -> Unit = {},
    onExportEncryptedBackup: (password: String) -> Unit = {},
    onImportEncryptedBackup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var showEncryptDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var encryptPassword by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.displaySmall
                )
            }

            // Language
            item {
                SettingsCard(title = strings.settingsLanguage, icon = Icons.Outlined.Language) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang.nativeName) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Visual Theme Studio (6 full design themes + light/dark mode)
            item {
                SettingsCard(title = "السمات البصرية والهوية", icon = Icons.Outlined.Palette) {
                    Text(
                        text = "كل سمة تغيّر لوحة الألوان، استدارة البطاقات، سماكة الحدود، تدرج الواجهة، وألوان فروع الخرائط الذهنية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to strings.themeSystem,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.DARK to strings.themeDark
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${mode.key}")
                            )
                        }
                    }
                    // 2-column visual swatch grid
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AllThemeSpecs.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { spec ->
                                    ThemeSwatchCard(
                                        spec = spec,
                                        isDarkPreview = isDark,
                                        selected = settings.themePalette == spec.palette,
                                        onClick = { onSetThemePalette(spec.palette) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Daily Goal
            item {
                SettingsCard(title = "هدف المراجعة اليومي", icon = Icons.Outlined.TrackChanges) {
                    Text(
                        text = "اليوم: ${settings.reviewedTodayCount} / ${settings.dailyGoalCards} بطاقة • السلسلة: ${settings.dailyStreakDays} يوم • ${settings.totalXp} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 20, 30, 50).forEach { goal ->
                            FilterChip(
                                selected = settings.dailyGoalCards == goal,
                                onClick = { onSetDailyGoalCards(goal) },
                                label = { Text("$goal بطاقة") },
                                modifier = Modifier.testTag("daily_goal_chip_$goal")
                            )
                        }
                    }
                }
            }

            // Typography scale & accessibility toggles
            item {
                SettingsCard(title = strings.settingsTextSize, icon = Icons.Outlined.TextFields) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "معاينة حجم البطاقة: ما وحدة الطاقة في الخلية؟",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = (15f * settings.textScale).sp,
                                    lineHeight = (22f * settings.textScale).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ATP • Adenosine Triphosphate",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (12.5f * settings.textScale).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("أب", style = MaterialTheme.typography.bodySmall)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${(settings.textScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text("أب", style = MaterialTheme.typography.headlineSmall)
                    }
                    Slider(
                        value = settings.textScale,
                        onValueChange = onSetTextScale,
                        valueRange = 0.85f..1.30f,
                        steps = 8
                    )
                    SettingsToggleRow(
                        title = strings.settingsReduceMotion,
                        subtitle = "تقليل حركة قلب البطاقة لراحة أكبر",
                        checked = settings.reduceMotion,
                        onCheckedChange = onSetReduceMotion
                    )
                    SettingsToggleRow(
                        title = strings.settingsWrapNav,
                        subtitle = "العودة لأول بطاقة تلقائياً بعد الأخيرة",
                        checked = settings.wrapNavigation,
                        onCheckedChange = onSetWrapNav
                    )
                }
            }

            // Local Model shortcut
            item {
                Surface(
                    onClick = onOpenModelSetup,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(strings.settingsModel, style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = settings.selectedModelVariant.parameterLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = when (modelStatus.state) {
                                    ModelState.FILE_READY_NEEDS_NATIVE_RUNTIME -> "${modelStatus.variant.displayName} • ملف سليم"
                                    else -> "المختار: ${settings.selectedModelVariant.displayName} • انقر للإدارة"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                }
            }

            // 12GB RAM & Power Saver Policy
            item {
                SettingsCard(title = "سياسة الذاكرة وتوفير الطاقة", icon = Icons.Outlined.Memory) {
                    SettingsToggleRow(
                        title = "وضع توفير الطاقة والذاكرة",
                        subtitle = "يخفض التوازي إلى مسار واحد ويوصي بالنماذج الخفيفة (0.5B–1.5B)",
                        checked = settings.powerSaverMode,
                        onCheckedChange = onSetPowerSaverMode
                    )
                    Text(
                        text = "حد ذاكرة النماذج: ${settings.ramBudgetPercent}% من إجمالي RAM (افتراضياً 60% محسّن لهواتف 12GB)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = settings.ramBudgetPercent.toFloat(),
                        onValueChange = { onSetRamBudgetPercent(it.toInt()) },
                        valueRange = 35f..70f,
                        steps = 6
                    )
                }
            }

            // OCR languages preference
            item {
                SettingsCard(title = strings.settingsOcr, icon = Icons.Outlined.DocumentScanner) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ara" to "العربية (ara)",
                            "eng" to "English (eng)",
                            "fra" to "Français (fra)"
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = code in settings.ocrLanguages,
                                onClick = { onToggleOcrLang(code) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text(
                        text = "ملاحظة: يتم اكتشاف الصفحات المصوّرة تلقائياً، وبيانات Tesseract OCR غير مضمّنة في حزمة APK الأساسية للحفاظ على الحجم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Backup & Restore + Cache Cleanup
            item {
                SettingsCard(title = strings.settingsBackup, icon = Icons.Outlined.Backup) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_export_backup_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير الكل")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_import_backup_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد JSON")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEncryptDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_export_encrypted_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("نسخة مشفرة")
                        }
                        OutlinedButton(
                            onClick = onImportEncryptedBackup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_import_encrypted_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فك تشفير")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_cache_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تنظيف الملفات المؤقتة")
                    }
                }
            }

            // Privacy pledge
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.settingsPrivacy, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "لا يرسل التطبيق ملفات الدروس أو النصوص أو البطاقات إلى أي خادم خارجي. لا توجد حسابات أو إعلانات أو أدوات تتبع. الاتصال بالإنترنت محصور اختيارياً بتنزيل ملف النموذج عبر HTTPS عند طلبك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showEncryptDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showEncryptDialog = false },
            title = { Text("تصدير نسخة مشفرة (AES-256-GCM)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "تُشفّر بياناتك محلياً بكلمة مرور عبر PBKDF2-SHA256 + AES-256-GCM. احتفظ بكلمة المرور لأن التطبيق لا يخزنها.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = encryptPassword,
                        onValueChange = { encryptPassword = it },
                        label = { Text("كلمة المرور (6 أحرف على الأقل)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_encrypt_password_input")
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showEncryptDialog = false }) {
                    Text("إلغاء")
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        onExportEncryptedBackup(encryptPassword)
                        encryptPassword = ""
                        showEncryptDialog = false
                    },
                    enabled = encryptPassword.length >= 6
                ) { Text("تشفير وتصدير") }
            }
        )
    }
}

@Composable
private fun ThemeSwatchCard(
    spec: ThemeSpec,
    isDarkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = if (isDarkPreview) spec.darkScheme else spec.lightScheme
    val study = if (isDarkPreview) spec.darkStudy else spec.lightStudy
    val cardShape = RoundedCornerShape(spec.previewRadiusDp)

    Surface(
        onClick = onClick,
        shape = cardShape,
        color = scheme.background,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant
        ),
        modifier = modifier.testTag("palette_card_${spec.palette.key}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Mini UI preview card
            Surface(
                shape = RoundedCornerShape((spec.previewRadiusDp - 5.dp).coerceAtLeast(3.dp)),
                color = scheme.surface,
                border = BorderStroke(study.cardBorderWidth, study.cardBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(scheme.tertiary)
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(study.knownContent)
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "محدّد",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.onSurface.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.50f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.primaryContainer)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = spec.palette.titleAr,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.palette.subtitleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
