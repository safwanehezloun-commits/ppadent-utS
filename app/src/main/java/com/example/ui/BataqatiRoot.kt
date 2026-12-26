package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BataqatiDrawerContent
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DeckDetailsScreen
import com.example.ui.screens.DocumentReaderScreen
import com.example.ui.screens.ExamSimulatorScreen
import com.example.ui.screens.FlashcardBrowserScreen
import com.example.ui.screens.GenerationOptionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageOcclusionScreen
import com.example.ui.screens.ImportPreviewScreen
import com.example.ui.screens.LearningStudioScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MatchGameScreen
import com.example.ui.screens.MindMapScreen
import com.example.ui.screens.ModelSetupScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.screens.ResultsPreviewScreen
import com.example.ui.screens.ReviewHubScreen
import com.example.ui.screens.ReviewSessionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TutorScreen
import com.example.ui.strings.LocalAppStrings
import com.example.ui.strings.stringsFor
import com.example.util.ExportFormat
import com.example.util.TtsHelper
import com.example.widget.BataqatiWidgetProvider
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BataqatiRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val indexedSources by viewModel.indexedSources.collectAsStateWithLifecycle()
    val artifacts by viewModel.artifacts.collectAsStateWithLifecycle()
    val studyTasks by viewModel.studyTasks.collectAsStateWithLifecycle()
    val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
    val orchestratorJobs by viewModel.orchestratorJobs.collectAsStateWithLifecycle()
    val benchmarkReport by viewModel.benchmarkReport.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeTutorMessages by viewModel.activeTutorMessages.collectAsStateWithLifecycle()
    val tutorScopedSourceIds by viewModel.tutorScopedSourceIds.collectAsStateWithLifecycle()
    val activeReaderSource by viewModel.activeReaderSource.collectAsStateWithLifecycle()
    val activeReaderPage by viewModel.activeReaderPage.collectAsStateWithLifecycle()
    val activeReaderNotes by viewModel.activeReaderNotes.collectAsStateWithLifecycle()
    val activeExamQuestions by viewModel.activeExamQuestions.collectAsStateWithLifecycle()
    val activeExamTitle by viewModel.activeExamTitle.collectAsStateWithLifecycle()
    val activeExamDurationMinutes by viewModel.activeExamDurationMinutes.collectAsStateWithLifecycle()
    val analyticsSnapshot by viewModel.analyticsSnapshot.collectAsStateWithLifecycle()
    val encryptedImportBytes by viewModel.encryptedImportBytes.collectAsStateWithLifecycle()

    val modelStatus by viewModel.modelStatus.collectAsStateWithLifecycle()
    val incompleteJob by viewModel.incompleteJob.collectAsStateWithLifecycle()
    val isExtracting by viewModel.isExtracting.collectAsStateWithLifecycle()
    val extractedDoc by viewModel.extractedDocument.collectAsStateWithLifecycle()
    val passwordPrompt by viewModel.passwordPrompt.collectAsStateWithLifecycle()
    val generationOptions by viewModel.generationOptions.collectAsStateWithLifecycle()
    val generationProgress by viewModel.generationProgress.collectAsStateWithLifecycle()
    val generationResult by viewModel.generationResult.collectAsStateWithLifecycle()
    val activeDeckId by viewModel.activeDeckId.collectAsStateWithLifecycle()
    val activeDeckCards by viewModel.activeDeckCards.collectAsStateWithLifecycle()
    val reviewSession by viewModel.reviewSession.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { stringsFor(settings.language) }
    val layoutDirection = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var showPasteDialog by remember { mutableStateOf(false) }
    var railExpanded by remember { mutableStateOf(false) }

    val ttsHelper = remember(context) {
        TtsHelper(context) { warning -> viewModel.showMessage(warning) }
    }
    DisposableEffect(ttsHelper) { onDispose { ttsHelper.shutdown() } }

    LaunchedEffect(Unit) {
        launch {
            viewModel.snackbarMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
        }
        launch {
            viewModel.snackbarEvent.collect { event ->
                val result = snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) event.onAction?.invoke()
            }
        }
    }

    val topLevelRoutes = remember {
        setOf(
            AppRoute.HOME, AppRoute.LIBRARY, AppRoute.REVIEW, AppRoute.SETTINGS,
            AppRoute.TUTOR, AppRoute.LEARNING_STUDIO, AppRoute.EXAM_SIMULATOR,
            AppRoute.PLANNER, AppRoute.ANALYTICS
        )
    }
    val hasOwnTopBar = currentRoute in setOf(
        AppRoute.TUTOR, AppRoute.LEARNING_STUDIO, AppRoute.EXAM_SIMULATOR,
        AppRoute.PLANNER, AppRoute.ANALYTICS
    )
    val isTopLevel = currentRoute in topLevelRoutes

    BackHandler(enabled = drawerState.isOpen || currentRoute != AppRoute.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    // SAF Launchers (zero broad storage permissions)
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }
    val multiFilePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importFromMultipleUris(uris)
    }
    val localGgufLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importLocalModelFromUri(uri)
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importBackupFromUri(context, uri)
    }
    val encBackupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.stageEncryptedBackupImport(context, uri)
    }
    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.writePendingExportToUri(context, uri)
    }
    val textExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.writePendingExportToUri(context, uri)
    }
    val apkgExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) viewModel.writePendingExportToUri(context, uri)
    }
    val encExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) viewModel.writePendingExportToUri(context, uri)
    }
    val pngExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) viewModel.writePendingExportToUri(context, uri)
    }

    val supportedLessonMimes = remember {
        arrayOf(
            "application/pdf", "text/plain", "text/markdown", "text/html",
            "text/csv", "text/tab-separated-values",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "image/*", "application/octet-stream"
        )
    }

    fun launchLessonPicker() { filePickerLauncher.launch(supportedLessonMimes) }
    fun launchMultiFilePicker() { multiFilePickerLauncher.launch(supportedLessonMimes) }
    fun importFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.length >= 20) viewModel.importFromPastedText("درس من الحافظة", text)
        else viewModel.showMessage("الحافظة لا تحتوي على نص درس كافٍ (20 حرفاً على الأقل).")
    }

    val totalDue = remember(decks) { decks.sumOf { it.dueCount } }

    LaunchedEffect(totalDue, settings.reviewedTodayCount, settings.dailyGoalCards, settings.dailyStreakDays, settings.totalXp) {
        BataqatiWidgetProvider.updateCacheAndRefresh(
            context = context.applicationContext,
            dueCount = totalDue,
            reviewedToday = settings.reviewedTodayCount,
            dailyGoal = settings.dailyGoalCards,
            streakDays = settings.dailyStreakDays,
            totalXp = settings.totalXp
        )
    }

    val openMenuButton: @Composable () -> Unit = {
        IconButton(
            onClick = { scope.launch { drawerState.open() } },
            modifier = Modifier.testTag("drawer_menu_button")
        ) {
            Icon(Icons.Outlined.Menu, contentDescription = "فتح القائمة الجانبية")
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = isTopLevel,
            drawerContent = {
                BataqatiDrawerContent(
                    currentRoute = currentRoute,
                    themeTitle = settings.themePalette.titleAr,
                    powerSaverMode = settings.powerSaverMode,
                    totalDue = totalDue,
                    onNavigate = { route ->
                        if (route in setOf(AppRoute.MODEL_SETUP, AppRoute.IMAGE_OCCLUSION)) {
                            viewModel.navigateTo(route)
                        } else {
                            viewModel.navigateTopLevel(route)
                        }
                    },
                    onTriggerImport = ::launchLessonPicker,
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useWideRail = maxWidth >= 840.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = if (isTopLevel) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                    topBar = {
                        if (isTopLevel && !hasOwnTopBar) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (useWideRail) {
                                            IconButton(
                                                onClick = { railExpanded = !railExpanded },
                                                modifier = Modifier.testTag("rail_collapse_toggle")
                                            ) {
                                                Icon(
                                                    if (railExpanded) Icons.Outlined.MenuOpen else Icons.Outlined.Menu,
                                                    contentDescription = "طي أو توسيع الشريط الجانبي"
                                                )
                                            }
                                        } else {
                                            openMenuButton()
                                        }
                                        Text(
                                            text = when (currentRoute) {
                                                AppRoute.HOME -> "بطاقاتي"
                                                AppRoute.LIBRARY -> "مكتبتي وموادي"
                                                AppRoute.REVIEW -> "المراجعة المتباعدة"
                                                AppRoute.SETTINGS -> "الإعدادات والخصوصية"
                                                else -> "بطاقاتي"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        onClick = { viewModel.navigateTo(AppRoute.MODEL_SETUP) },
                                        shape = MaterialTheme.shapes.small,
                                        color = if (settings.powerSaverMode) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.padding(end = 6.dp).testTag("topbar_profile_pill")
                                    ) {
                                        Text(
                                            text = if (settings.powerSaverMode) "توفير الطاقة" else "12GB RAM",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isTopLevel && useWideRail) {
                            NavigationRail {
                                val railItems = listOf(
                                    Triple(AppRoute.HOME, "الرئيسية", Icons.Outlined.Home),
                                    Triple(AppRoute.LIBRARY, "المكتبة", Icons.Outlined.LibraryBooks),
                                    Triple(AppRoute.TUTOR, "المدرس", Icons.Outlined.Psychology),
                                    Triple(AppRoute.LEARNING_STUDIO, "الاستوديو", Icons.Outlined.AutoAwesome),
                                    Triple(AppRoute.REVIEW, "المراجعة", Icons.Outlined.School),
                                    Triple(AppRoute.EXAM_SIMULATOR, "الامتحان", Icons.Outlined.Quiz),
                                    Triple(AppRoute.SETTINGS, "الإعدادات", Icons.Outlined.Settings)
                                )
                                railItems.forEach { (route, label, icon) ->
                                    NavigationRailItem(
                                        selected = currentRoute == route,
                                        onClick = { viewModel.navigateTopLevel(route) },
                                        icon = {
                                            if (route == AppRoute.REVIEW && totalDue > 0) {
                                                BadgedBox(badge = { Badge { Text(if (totalDue > 99) "99+" else "$totalDue") } }) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = label)
                                            }
                                        },
                                        label = if (railExpanded) { { Text(label) } } else null
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentRoute) {
                                AppRoute.HOME -> HomeScreen(
                                    decks = decks,
                                    modelStatus = modelStatus,
                                    incompleteJob = incompleteJob,
                                    isExtracting = isExtracting,
                                    dailyStreakDays = settings.dailyStreakDays,
                                    totalXp = settings.totalXp,
                                    onPickFile = ::launchLessonPicker,
                                    onPickMultipleFiles = ::launchMultiFilePicker,
                                    onPasteText = { showPasteDialog = true },
                                    onImportClipboard = ::importFromClipboard,
                                    onOpenModelSetup = { viewModel.navigateTo(AppRoute.MODEL_SETUP) },
                                    onOpenLibrary = { viewModel.navigateTopLevel(AppRoute.LIBRARY) },
                                    onOpenReviewHub = { viewModel.navigateTopLevel(AppRoute.REVIEW) },
                                    onOpenImageOcclusion = viewModel::openImageOcclusion,
                                    onOpenDeck = viewModel::openDeck,
                                    onOpenBrowser = viewModel::openBrowser,
                                    onDismissJob = viewModel::dismissIncompleteJob
                                )

                                AppRoute.LIBRARY -> LibraryScreen(
                                    decks = decks,
                                    subjects = subjects,
                                    sources = indexedSources,
                                    onPickFile = ::launchLessonPicker,
                                    onOpenDeck = viewModel::openDeck,
                                    onOpenBrowser = viewModel::openBrowser,
                                    onSaveSubject = viewModel::saveSubject,
                                    onDeleteSubject = viewModel::deleteSubject,
                                    onOpenSourceReader = { id -> viewModel.openSourceReader(id, 1) },
                                    onAskTutorWithSource = { id -> viewModel.openTutorWithSource(id) },
                                    onDeleteSource = viewModel::deleteSource
                                )

                                AppRoute.TUTOR -> TutorScreen(
                                    conversations = conversations,
                                    activeConversationId = activeConversationId,
                                    messages = activeTutorMessages,
                                    sources = indexedSources,
                                    selectedSourceIds = tutorScopedSourceIds,
                                    onSelectConversation = viewModel::selectTutorConversation,
                                    onNewConversation = viewModel::newTutorConversation,
                                    onDeleteConversation = viewModel::deleteTutorConversation,
                                    onToggleSourceScope = viewModel::toggleTutorSourceScope,
                                    onSendMessage = viewModel::sendTutorMessage,
                                    onSaveToGlossary = viewModel::saveTutorSnippetToGlossary,
                                    onOpenReaderPage = viewModel::openSourceReader,
                                    onImportSource = ::launchLessonPicker,
                                    navigationIcon = openMenuButton
                                )

                                AppRoute.LEARNING_STUDIO -> LearningStudioScreen(
                                    sources = indexedSources,
                                    decks = decks,
                                    artifacts = artifacts,
                                    onGenerateFromSource = viewModel::generateStudioArtifactFromSource,
                                    onGenerateFromDeck = viewModel::generateStudioArtifactFromDeck,
                                    onUpdateArtifactContent = viewModel::updateArtifactContent,
                                    onDeleteArtifact = viewModel::deleteArtifact,
                                    onNotify = viewModel::showMessage,
                                    navigationIcon = openMenuButton
                                )

                                AppRoute.DOCUMENT_READER -> {
                                    val src = activeReaderSource
                                    if (src != null) {
                                        DocumentReaderScreen(
                                            sourceId = src.id,
                                            sourceTitle = src.fileName,
                                            extractedText = src.extractedText,
                                            pageCount = src.pageCount,
                                            initialPage = activeReaderPage,
                                            notes = activeReaderNotes,
                                            onBack = { viewModel.navigateBack() },
                                            onSaveNote = viewModel::saveReaderNote,
                                            onDeleteNote = viewModel::deleteReaderNote,
                                            onAskTutorAboutPage = { sid, p, snippet ->
                                                viewModel.openTutorWithSource(sid, "اشرح لي ما ورد في صفحة $p: $snippet")
                                            },
                                            onCreateCardFromPage = viewModel::createCardFromReaderPage
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.EXAM_SIMULATOR -> ExamSimulatorScreen(
                                    decks = decks,
                                    attempts = examAttempts,
                                    activeQuestions = activeExamQuestions,
                                    activeTitle = activeExamTitle,
                                    activeDurationMinutes = activeExamDurationMinutes,
                                    onGenerateExam = viewModel::startGeneratedExam,
                                    onRetryMistakes = viewModel::retryMistakesExam,
                                    onFinishExam = viewModel::finishExam,
                                    onExitActiveExam = viewModel::exitActiveExam,
                                    navigationIcon = openMenuButton
                                )

                                AppRoute.PLANNER -> PlannerScreen(
                                    tasks = studyTasks,
                                    subjects = subjects,
                                    onAddTask = viewModel::addStudyTask,
                                    onToggleTask = viewModel::toggleStudyTask,
                                    onDeleteTask = viewModel::deleteStudyTask,
                                    onGenerateExamPlan = viewModel::generateAutoStudyPlan,
                                    navigationIcon = openMenuButton
                                )

                                AppRoute.ANALYTICS -> AnalyticsScreen(
                                    analytics = analyticsSnapshot,
                                    onOpenDeckReview = { id -> viewModel.startReviewForDeck(id, onlyDueOrReview = true) },
                                    navigationIcon = openMenuButton
                                )

                                AppRoute.REVIEW -> ReviewHubScreen(
                                    decks = decks,
                                    dailyStreakDays = settings.dailyStreakDays,
                                    totalXp = settings.totalXp,
                                    reviewedTodayCount = settings.reviewedTodayCount,
                                    dailyGoalCards = settings.dailyGoalCards,
                                    onStartReview = { id -> viewModel.startReviewForDeck(id, onlyDueOrReview = true) },
                                    onStartAllDecksReview = viewModel::startAllDecksReview,
                                    onStartQuiz = viewModel::startQuizForDeck,
                                    onOpenMindMap = viewModel::openMindMap,
                                    onStartMatchGame = viewModel::startMatchGameForDeck,
                                    onPickFile = ::launchLessonPicker
                                )

                                AppRoute.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    modelStatus = modelStatus,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetThemePalette = viewModel::setThemePalette,
                                    onSetDailyGoalCards = viewModel::setDailyGoalCards,
                                    onSetTextScale = viewModel::setTextScale,
                                    onSetReduceMotion = viewModel::setReduceMotion,
                                    onSetWrapNav = viewModel::setWrapNavigation,
                                    onToggleOcrLang = viewModel::toggleOcrLanguage,
                                    onOpenModelSetup = { viewModel.navigateTo(AppRoute.MODEL_SETUP) },
                                    onClearCache = viewModel::clearTempCache,
                                    onExportBackup = {
                                        scope.launch {
                                            val suggested = viewModel.prepareFullBackupExport()
                                            jsonExportLauncher.launch(suggested)
                                        }
                                    },
                                    onImportBackup = {
                                        backupImportLauncher.launch(arrayOf("application/json", "text/csv", "text/tab-separated-values", "text/*"))
                                    },
                                    onSetPowerSaverMode = viewModel::setPowerSaverMode,
                                    onSetRamBudgetPercent = viewModel::setRamBudgetPercent,
                                    onExportEncryptedBackup = { pw ->
                                        scope.launch {
                                            val suggested = viewModel.prepareEncryptedBackupExport(pw)
                                            if (suggested != null) encExportLauncher.launch(suggested)
                                        }
                                    },
                                    onImportEncryptedBackup = {
                                        encBackupImportLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    }
                                )

                                AppRoute.MODEL_SETUP -> ModelSetupScreen(
                                    modelStatus = modelStatus,
                                    selectedVariant = settings.selectedModelVariant,
                                    onSelectVariant = viewModel::selectModelVariant,
                                    onStartDownload = viewModel::startOrResumeModelDownload,
                                    onPauseDownload = viewModel::pauseModelDownload,
                                    onDeleteModel = viewModel::deleteModel,
                                    onImportLocalGguf = { localGgufLauncher.launch(arrayOf("*/*")) },
                                    powerSaverMode = settings.powerSaverMode,
                                    ramBudgetPercent = settings.ramBudgetPercent,
                                    onSetPowerSaverMode = viewModel::setPowerSaverMode,
                                    benchmarkReport = benchmarkReport,
                                    onRunBenchmark = viewModel::runDeviceBenchmark,
                                    orchestratorJobs = orchestratorJobs,
                                    onBack = { viewModel.navigateBack() }
                                )

                                AppRoute.IMPORT_PREVIEW -> {
                                    val doc = extractedDoc
                                    if (doc != null) {
                                        ImportPreviewScreen(
                                            document = doc,
                                            options = generationOptions,
                                            onUpdateOptions = viewModel::updateGenerationOptions,
                                            onContinue = { viewModel.navigateTo(AppRoute.GENERATION_OPTIONS) },
                                            onBack = { viewModel.navigateBack() }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.HOME) }
                                    }
                                }

                                AppRoute.GENERATION_OPTIONS -> {
                                    val doc = extractedDoc
                                    if (doc != null) {
                                        GenerationOptionsScreen(
                                            document = doc,
                                            options = generationOptions,
                                            onUpdateOptions = viewModel::updateGenerationOptions,
                                            onStartGeneration = viewModel::startGeneration,
                                            onBack = { viewModel.navigateBack() }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.HOME) }
                                    }
                                }

                                AppRoute.PROCESSING -> ProcessingScreen(
                                    progress = generationProgress,
                                    onCancelKeepPartial = { viewModel.cancelGeneration(keepPartialCards = true) },
                                    onCancelDiscard = { viewModel.cancelGeneration(keepPartialCards = false) }
                                )

                                AppRoute.RESULTS_PREVIEW -> {
                                    val res = generationResult
                                    if (res != null) {
                                        ResultsPreviewScreen(
                                            result = res,
                                            onUpdateTitle = viewModel::updateDraftDeckTitle,
                                            onEditCard = viewModel::updateDraftCard,
                                            onRemoveCard = viewModel::removeDraftCard,
                                            onAddCard = viewModel::addManualDraftCard,
                                            onSaveDeck = viewModel::saveGeneratedDeck,
                                            onBack = { viewModel.navigateTopLevel(AppRoute.HOME) }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.HOME) }
                                    }
                                }

                                AppRoute.DECK_DETAILS -> {
                                    val deck = decks.firstOrNull { it.id == activeDeckId }
                                    if (deck != null) {
                                        DeckDetailsScreen(
                                            deck = deck,
                                            cards = activeDeckCards,
                                            onBack = { viewModel.navigateBack() },
                                            onStartReview = { viewModel.startReviewForDeck(deck.id, onlyDueOrReview = false) },
                                            onOpenBrowser = { viewModel.openBrowser(deck.id) },
                                            onStartQuiz = { viewModel.startQuizForDeck(deck.id) },
                                            onOpenMindMap = { viewModel.openMindMap(deck.id) },
                                            onStartMatchGame = { viewModel.startMatchGameForDeck(deck.id) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onEditCard = viewModel::updateExistingCard,
                                            onAddCard = { f, b, t, d, p, s -> viewModel.addCardToDeck(deck.id, f, b, t, d, p, s) },
                                            onDeleteCard = { cid -> viewModel.deleteCard(deck.id, cid) },
                                            onRenameDeck = { name -> viewModel.renameDeck(deck.id, name) },
                                            onDeleteDeck = { viewModel.deleteDeck(deck.id) },
                                            onExportDeck = { format ->
                                                scope.launch {
                                                    val suggested = viewModel.prepareDeckExport(context, deck.id, format)
                                                    if (suggested != null) {
                                                        when (format) {
                                                            ExportFormat.JSON -> jsonExportLauncher.launch(suggested)
                                                            ExportFormat.APKG -> apkgExportLauncher.launch(suggested)
                                                            ExportFormat.CSV, ExportFormat.TSV -> textExportLauncher.launch(suggested)
                                                        }
                                                    }
                                                }
                                            },
                                            onMergeDuplicateCards = { dupIds -> viewModel.mergeDuplicateCards(deck.id, dupIds) }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.FLASHCARD_BROWSER -> {
                                    val deck = decks.firstOrNull { it.id == activeDeckId }
                                    if (deck != null) {
                                        FlashcardBrowserScreen(
                                            deck = deck,
                                            rawCards = activeDeckCards,
                                            reduceMotion = settings.reduceMotion,
                                            wrapNavigation = settings.wrapNavigation,
                                            onBack = { viewModel.navigateBack() },
                                            onSaveLastIndex = { idx -> viewModel.saveLastOpenedCardIndex(deck.id, idx) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onEditCard = viewModel::updateExistingCard,
                                            onSpeak = ttsHelper::speak
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.REVIEW_SESSION -> ReviewSessionScreen(
                                    state = reviewSession,
                                    reduceMotion = settings.reduceMotion,
                                    onFlip = viewModel::flipReviewCard,
                                    onAnswer = viewModel::answerReviewCard,
                                    onAnswerSm2 = viewModel::answerReviewCardSm2,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onSpeak = ttsHelper::speak,
                                    onFinish = { viewModel.navigateBack() }
                                )

                                AppRoute.MIND_MAP -> {
                                    val deck = decks.firstOrNull { it.id == activeDeckId }
                                    if (deck != null) {
                                        MindMapScreen(
                                            deckId = deck.id,
                                            deckTitle = deck.title,
                                            cards = activeDeckCards,
                                            onBack = { viewModel.navigateBack() },
                                            onJumpToCard = { idx -> viewModel.openBrowserAtCard(deck.id, idx) },
                                            onToggleFavorite = { cardId, newFav -> viewModel.toggleFavorite(cardId, !newFav) },
                                            onSpeak = ttsHelper::speak,
                                            onCopyMessage = viewModel::showMessage,
                                            initialViewport = viewModel.getMindMapViewport(deck.id),
                                            onViewportChanged = { scale, ox, oy ->
                                                viewModel.saveMindMapViewport(deck.id, scale, ox, oy)
                                            },
                                            onExportPng = { mapData, palette, collapsed ->
                                                scope.launch {
                                                    val suggested = viewModel.prepareMindMapPngExport(mapData, palette, collapsed)
                                                    pngExportLauncher.launch(suggested)
                                                }
                                            }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.QUIZ_SESSION -> {
                                    val deck = decks.firstOrNull { it.id == activeDeckId }
                                    if (deck != null) {
                                        QuizSessionScreen(
                                            deckTitle = deck.title,
                                            cards = activeDeckCards,
                                            onBack = { viewModel.navigateBack() },
                                            onRecordCardResult = viewModel::recordQuizCardResult,
                                            onSpeak = ttsHelper::speak
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.MATCH_GAME -> {
                                    val deck = decks.firstOrNull { it.id == activeDeckId }
                                    if (deck != null) {
                                        MatchGameScreen(
                                            deckTitle = deck.title,
                                            cards = activeDeckCards,
                                            onBack = { viewModel.navigateBack() },
                                            onRoundComplete = viewModel::recordBonusXp
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTopLevel(AppRoute.LIBRARY) }
                                    }
                                }

                                AppRoute.IMAGE_OCCLUSION -> ImageOcclusionScreen(
                                    onBack = { viewModel.navigateBack() },
                                    onMessage = viewModel::showMessage
                                )
                            }
                        }
                    }
                }
            }
        }

        // Paste lesson text modal
        if (showPasteDialog) {
            var title by remember { mutableStateOf("") }
            var body by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showPasteDialog = false },
                title = { Text(strings.pasteLessonText) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("عنوان الدرس (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("paste_title_input")
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("الصق نص الدرس هنا (عربي / إنجليزي / فرنسي)") },
                            minLines = 6,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth().testTag("paste_body_input")
                        )
                    }
                },
                dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = {
                            showPasteDialog = false
                            viewModel.importFromPastedText(title, body)
                        },
                        enabled = body.trim().length >= 20,
                        modifier = Modifier.testTag("paste_submit_button")
                    ) { Text(strings.continueAction) }
                }
            )
        }

        // Encrypted Backup Password Prompt
        if (encryptedImportBytes != null) {
            var decryptPw by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = viewModel::dismissEncryptedImportPrompt,
                title = { Text("فك تشفير النسخة الاحتياطية") },
                text = {
                    Column {
                        Text("أدخل كلمة المرور لاستعادة بياناتك المشفرة محلياً:", modifier = Modifier.padding(bottom = 8.dp))
                        OutlinedTextField(
                            value = decryptPw,
                            onValueChange = { decryptPw = it },
                            label = { Text("كلمة المرور") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("decrypt_backup_password_input")
                        )
                    }
                },
                dismissButton = { TextButton(onClick = viewModel::dismissEncryptedImportPrompt) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmEncryptedBackupImport(decryptPw) },
                        enabled = decryptPw.isNotEmpty()
                    ) { Text("استعادة") }
                }
            )
        }

        // Password-protected PDF dialog
        passwordPrompt?.let { prompt ->
            var password by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = viewModel::dismissPasswordPrompt,
                title = { Text("ملف PDF محمي") },
                text = {
                    Column {
                        Text(prompt.message, modifier = Modifier.padding(bottom = 8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة المرور") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                dismissButton = { TextButton(onClick = viewModel::dismissPasswordPrompt) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = { viewModel.importFromUri(prompt.uri, password) },
                        enabled = password.isNotEmpty()
                    ) { Text("فتح الملف") }
                }
            )
        }
    }
}
