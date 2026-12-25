package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.DeckDetailsScreen
import com.example.ui.screens.FlashcardBrowserScreen
import com.example.ui.screens.GenerationOptionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageOcclusionScreen
import com.example.ui.screens.ImportPreviewScreen
import com.example.ui.screens.LibraryScreen
import androidx.compose.runtime.DisposableEffect
import com.example.ui.screens.MatchGameScreen
import com.example.ui.screens.MindMapScreen
import com.example.ui.screens.ModelSetupScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.QuizSessionScreen
import com.example.ui.screens.ResultsPreviewScreen
import com.example.ui.screens.ReviewHubScreen
import com.example.ui.screens.ReviewSessionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.strings.LocalAppStrings
import com.example.ui.strings.stringsFor
import com.example.util.ExportFormat
import com.example.util.TtsHelper
import com.example.widget.BataqatiWidgetProvider
import kotlinx.coroutines.launch

private data class NavDestination(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun BataqatiRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentRoute by viewModel.currentRoute.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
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

    val ttsHelper = remember(context) {
        TtsHelper(context) { warning -> viewModel.showMessage(warning) }
    }
    DisposableEffect(ttsHelper) {
        onDispose { ttsHelper.shutdown() }
    }

    // Snackbars (plain messages + actionable Undo events)
    LaunchedEffect(Unit) {
        launch {
            viewModel.snackbarMessage.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }
        launch {
            viewModel.snackbarEvent.collect { event ->
                val result = snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    event.onAction?.invoke()
                }
            }
        }
    }

    // Back handling for all secondary screens
    val isTopLevel = currentRoute in setOf(
        AppRoute.HOME,
        AppRoute.LIBRARY,
        AppRoute.REVIEW,
        AppRoute.SETTINGS
    )
    BackHandler(enabled = currentRoute != AppRoute.HOME) {
        viewModel.navigateBack()
    }

    // SAF OpenDocument picker (zero broad storage permissions!)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(uri)
        }
    }

    val multiFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importFromMultipleUris(uris)
        }
    }

    val localGgufLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalModelFromUri(uri)
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri)
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.writePendingExportToUri(context, uri)
        }
    }

    val textExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.writePendingExportToUri(context, uri)
        }
    }

    val apkgExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.writePendingExportToUri(context, uri)
        }
    }

    val pngExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            viewModel.writePendingExportToUri(context, uri)
        }
    }

    val supportedLessonMimes = remember {
        arrayOf(
            "application/pdf",
            "text/plain",
            "text/markdown",
            "text/html",
            "text/csv",
            "text/tab-separated-values",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "image/*",
            "application/octet-stream"
        )
    }

    fun launchLessonPicker() {
        filePickerLauncher.launch(supportedLessonMimes)
    }

    fun launchMultiFilePicker() {
        multiFilePickerLauncher.launch(supportedLessonMimes)
    }

    fun importFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.length >= 20) {
            viewModel.importFromPastedText("درس من الحافظة", text)
        } else {
            viewModel.showMessage("الحافظة لا تحتوي على نص درس كافٍ (20 حرفاً على الأقل).")
        }
    }

    val totalDue = remember(decks) { decks.sumOf { it.dueCount } }

    // Keep Home Screen Widget synchronized with latest stats
    LaunchedEffect(
        totalDue,
        settings.reviewedTodayCount,
        settings.dailyGoalCards,
        settings.dailyStreakDays,
        settings.totalXp
    ) {
        BataqatiWidgetProvider.updateCacheAndRefresh(
            context = context.applicationContext,
            dueCount = totalDue,
            reviewedToday = settings.reviewedTodayCount,
            dailyGoal = settings.dailyGoalCards,
            streakDays = settings.dailyStreakDays,
            totalXp = settings.totalXp
        )
    }

    val navItems = remember(strings) {
        listOf(
            NavDestination(AppRoute.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavDestination(AppRoute.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryBooks, Icons.Outlined.LibraryBooks, "nav_library"),
            NavDestination(AppRoute.REVIEW, strings.navReview, Icons.Rounded.School, Icons.Outlined.School, "nav_review"),
            NavDestination(AppRoute.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (isTopLevel) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTopLevel(item.route) },
                                    icon = {
                                        val iconContent: @Composable () -> Unit = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
                                        if (item.route == AppRoute.REVIEW && totalDue > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text(if (totalDue > 99) "99+" else "$totalDue") }
                                                }
                                            ) {
                                                iconContent()
                                            }
                                        } else {
                                            iconContent()
                                        }
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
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
                    if (isTopLevel && useRail) {
                        NavigationRail {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTopLevel(item.route) },
                                    icon = {
                                        val iconContent: @Composable () -> Unit = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
                                        if (item.route == AppRoute.REVIEW && totalDue > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text(if (totalDue > 99) "99+" else "$totalDue") }
                                                }
                                            ) {
                                                iconContent()
                                            }
                                        } else {
                                            iconContent()
                                        }
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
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
                                onPickFile = ::launchLessonPicker,
                                onOpenDeck = viewModel::openDeck,
                                onOpenBrowser = viewModel::openBrowser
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
                                        onAddCard = { f, b, t, d, p, s ->
                                            viewModel.addCardToDeck(deck.id, f, b, t, d, p, s)
                                        },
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
                                        }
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("paste_title_input")
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("الصق نص الدرس هنا (عربي / إنجليزي / فرنسي)") },
                            minLines = 6,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paste_body_input")
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasteDialog = false }) { Text(strings.cancel) }
                },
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
                dismissButton = {
                    TextButton(onClick = viewModel::dismissPasswordPrompt) { Text(strings.cancel) }
                },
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
