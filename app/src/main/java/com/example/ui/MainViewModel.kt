package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.DuplicateDetector
import com.example.data.local.db.GenerationJobEntity
import com.example.di.AppContainer
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettingsData
import com.example.domain.model.AppThemePalette
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.DeckSummary
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.GenerationOptions
import com.example.domain.model.GenerationProgress
import com.example.domain.model.GenerationResult
import com.example.domain.model.MindMapData
import com.example.domain.model.ModelStatusInfo
import com.example.domain.model.ModelVariant
import com.example.domain.model.RecallStatus
import com.example.domain.model.ReviewFilter
import com.example.domain.model.Sm2Rating
import com.example.domain.model.ThemeMode
import com.example.pipeline.ExtractionOutcome
import com.example.util.ApkgExporter
import com.example.util.BackupExporter
import com.example.util.ExportFormat
import com.example.util.MindMapPngExporter
import com.example.util.MindMapPngPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.util.UUID
import com.example.ai.GroundedTutorEngine
import com.example.data.local.db.ExamAttemptEntity
import com.example.data.local.db.ReviewLogEntity
import com.example.data.local.db.SourceDocumentEntity
import com.example.domain.model.AnalyticsSnapshot
import com.example.domain.model.ArtifactItem
import com.example.domain.model.ArtifactType
import com.example.domain.model.BenchmarkReport
import com.example.domain.model.ExamAttemptSummary
import com.example.domain.model.ExamQuestionItem
import com.example.domain.model.IndexedSourceSummary
import com.example.domain.model.JobQueueState
import com.example.domain.model.NoteItem
import com.example.domain.model.OrchestratorJob
import com.example.domain.model.ProvenanceBadge
import com.example.domain.model.QuestionKind
import com.example.domain.model.SourceStatus
import com.example.domain.model.StudyTaskItem
import com.example.domain.model.SubjectSummary
import com.example.domain.model.TutorActionMode
import com.example.domain.model.TutorConversationSummary
import com.example.domain.model.TutorMessageItem
import com.example.pipeline.ExamEngine
import com.example.pipeline.LearningStudioGenerator
import com.example.pipeline.LocalRagEngine
import com.example.util.AnalyticsCalculator
import com.example.util.EncryptedBackupManager
import com.example.util.FullV2BackupCodec
import com.example.util.FullV2BackupData
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject

enum class AppRoute {
    HOME,
    LIBRARY,
    REVIEW,
    SETTINGS,
    MODEL_SETUP,
    IMPORT_PREVIEW,
    GENERATION_OPTIONS,
    PROCESSING,
    RESULTS_PREVIEW,
    DECK_DETAILS,
    FLASHCARD_BROWSER,
    REVIEW_SESSION,
    MIND_MAP,
    QUIZ_SESSION,
    MATCH_GAME,
    IMAGE_OCCLUSION,
    TUTOR,
    LEARNING_STUDIO,
    DOCUMENT_READER,
    EXAM_SIMULATOR,
    PLANNER,
    ANALYTICS
}

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

data class PasswordPromptState(
    val uri: Uri,
    val fileName: String,
    val message: String
)

data class ReviewSessionState(
    val deckTitle: String = "",
    val deckOriginalFileName: String = "",
    val cards: List<CardWithReview> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val knownCount: Int = 0,
    val reviewAgainCount: Int = 0,
    val skippedCount: Int = 0,
    val isComplete: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _currentRoute = MutableStateFlow(AppRoute.HOME)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val backStack = ArrayDeque<AppRoute>()

    val settings: StateFlow<AppSettingsData> = container.settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsData())

    val modelStatus: StateFlow<ModelStatusInfo> = container.modelManager.status

    val decks: StateFlow<List<DeckSummary>> = container.deckRepository.observeAllDecks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incompleteJob: StateFlow<GenerationJobEntity?> = container.deckRepository.observeIncompleteJob()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _activeDeckId = MutableStateFlow<String?>(null)
    val activeDeckId: StateFlow<String?> = _activeDeckId.asStateFlow()

    val activeDeckCards: StateFlow<List<CardWithReview>> = _activeDeckId
        .flatMapLatest { deckId ->
            if (deckId == null) flowOf(emptyList())
            else container.deckRepository.observeCardsForDeck(deckId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isExtracting = MutableStateFlow(false)
    val isExtracting: StateFlow<Boolean> = _isExtracting.asStateFlow()

    private val _extractedDocument = MutableStateFlow<ExtractedDocument?>(null)
    val extractedDocument: StateFlow<ExtractedDocument?> = _extractedDocument.asStateFlow()

    private val _passwordPrompt = MutableStateFlow<PasswordPromptState?>(null)
    val passwordPrompt: StateFlow<PasswordPromptState?> = _passwordPrompt.asStateFlow()

    private val _generationOptions = MutableStateFlow(GenerationOptions())
    val generationOptions: StateFlow<GenerationOptions> = _generationOptions.asStateFlow()

    private val _generationProgress = MutableStateFlow(GenerationProgress())
    val generationProgress: StateFlow<GenerationProgress> = _generationProgress.asStateFlow()

    private val _generationResult = MutableStateFlow<GenerationResult?>(null)
    val generationResult: StateFlow<GenerationResult?> = _generationResult.asStateFlow()

    private val _reviewSession = MutableStateFlow(ReviewSessionState())
    val reviewSession: StateFlow<ReviewSessionState> = _reviewSession.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _snackbarEvent = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 2)
    val snackbarEvent: SharedFlow<SnackbarEvent> = _snackbarEvent.asSharedFlow()

    private val mindMapViewports = mutableMapOf<String, Triple<Float, Float, Float>>()

    private var generationJob: Job? = null
    private var modelDownloadJob: Job? = null
    private var pendingExportContent: String? = null
    private var pendingExportBytes: ByteArray? = null

    // --- Wave 1-3 Learning Hub State ---
    val subjects: StateFlow<List<SubjectSummary>> = container.learningHubRepository.observeSubjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val indexedSources: StateFlow<List<IndexedSourceSummary>> = container.learningHubRepository.observeSources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artifacts: StateFlow<List<ArtifactItem>> = container.learningHubRepository.observeArtifacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyTasks: StateFlow<List<StudyTaskItem>> = container.learningHubRepository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptSummary>> = container.learningHubRepository.observeExamAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewLogs: StateFlow<List<ReviewLogEntity>> = container.learningHubRepository.observeReviewLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orchestratorJobs: StateFlow<List<OrchestratorJob>> = container.aiOrchestrator.jobs

    private val _benchmarkReport = MutableStateFlow<BenchmarkReport?>(null)
    val benchmarkReport: StateFlow<BenchmarkReport?> = _benchmarkReport.asStateFlow()

    val conversations: StateFlow<List<TutorConversationSummary>> = container.learningHubRepository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeTutorMessages: StateFlow<List<TutorMessageItem>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else container.learningHubRepository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tutorScopedSourceIds = MutableStateFlow<Set<String>>(emptySet())
    val tutorScopedSourceIds: StateFlow<Set<String>> = _tutorScopedSourceIds.asStateFlow()

    private val _activeReaderSource = MutableStateFlow<SourceDocumentEntity?>(null)
    val activeReaderSource: StateFlow<SourceDocumentEntity?> = _activeReaderSource.asStateFlow()

    private val _activeReaderPage = MutableStateFlow(1)
    val activeReaderPage: StateFlow<Int> = _activeReaderPage.asStateFlow()

    val activeReaderNotes: StateFlow<List<NoteItem>> = _activeReaderSource
        .flatMapLatest { src ->
            if (src == null) flowOf(emptyList()) else container.learningHubRepository.observeNotesForSource(src.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeExamQuestions = MutableStateFlow<List<ExamQuestionItem>>(emptyList())
    val activeExamQuestions: StateFlow<List<ExamQuestionItem>> = _activeExamQuestions.asStateFlow()

    private val _activeExamTitle = MutableStateFlow("")
    val activeExamTitle: StateFlow<String> = _activeExamTitle.asStateFlow()

    private val _activeExamDurationMinutes = MutableStateFlow(10)
    val activeExamDurationMinutes: StateFlow<Int> = _activeExamDurationMinutes.asStateFlow()

    private val _analyticsSnapshot = MutableStateFlow(AnalyticsSnapshot())
    val analyticsSnapshot: StateFlow<AnalyticsSnapshot> = _analyticsSnapshot.asStateFlow()

    private val _encryptedImportBytes = MutableStateFlow<ByteArray?>(null)
    val encryptedImportBytes: StateFlow<ByteArray?> = _encryptedImportBytes.asStateFlow()

    init {
        viewModelScope.launch {
            container.deckRepository.markStaleRunningJobsInterrupted()
            container.modelManager.refreshStatus()
        }
        viewModelScope.launch {
            combine(decks, reviewLogs, examAttempts) { d, logs, attempts ->
                Triple(d, logs, attempts)
            }.collect { (d, logs, attempts) ->
                val allCards = withContext(Dispatchers.IO) {
                    container.deckRepository.getAllCardsWithReviewSnapshot()
                }
                _analyticsSnapshot.value = AnalyticsCalculator.compute(d, allCards, logs, attempts)
            }
        }
    }

    // --- Navigation ---
    fun navigateTo(route: AppRoute, clearStack: Boolean = false) {
        if (clearStack) {
            backStack.clear()
        } else if (_currentRoute.value != route) {
            backStack.addLast(_currentRoute.value)
        }
        _currentRoute.value = route
    }

    fun navigateTopLevel(route: AppRoute) {
        backStack.clear()
        _currentRoute.value = route
    }

    fun navigateBack(): Boolean {
        val prev = backStack.removeLastOrNull()
        return if (prev != null) {
            _currentRoute.value = prev
            true
        } else if (_currentRoute.value != AppRoute.HOME) {
            _currentRoute.value = AppRoute.HOME
            true
        } else {
            false
        }
    }

    // --- Model Management ---
    fun selectModelVariant(variant: ModelVariant) {
        viewModelScope.launch {
            container.modelManager.selectVariant(variant)
        }
    }

    fun startOrResumeModelDownload() {
        if (modelDownloadJob?.isActive == true) return
        val variant = settings.value.selectedModelVariant
        modelDownloadJob = viewModelScope.launch {
            container.modelManager.startOrResumeDownload(variant)
        }
    }

    fun pauseModelDownload() {
        modelDownloadJob?.cancel()
        modelDownloadJob = null
        container.modelManager.pauseDownload()
        viewModelScope.launch {
            container.modelManager.refreshStatus()
        }
    }

    fun deleteModel() {
        viewModelScope.launch {
            container.modelManager.deleteModel(settings.value.selectedModelVariant)
            _snackbarMessage.tryEmit("تم حذف ملف النموذج المحلي وتحرير المساحة.")
        }
    }

    fun importLocalModelFromUri(uri: Uri) {
        viewModelScope.launch {
            val variant = settings.value.selectedModelVariant
            val res = container.modelManager.importLocalModelFromUri(uri, variant)
            if (res.isSuccess) {
                _snackbarMessage.tryEmit("تم استيراد والتحقق من ملف GGUF بنجاح محلياً.")
            } else {
                _snackbarMessage.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "تعذر استيراد ملف GGUF.")
            }
        }
    }

    // --- Document Import ---
    fun importFromUri(uri: Uri, pdfPassword: String? = null) {
        viewModelScope.launch {
            _isExtracting.value = true
            _passwordPrompt.value = null
            when (val outcome = container.documentExtractor.extractFromUri(uri, pdfPassword)) {
                is ExtractionOutcome.Success -> {
                    val doc = outcome.document
                    _extractedDocument.value = doc
                    indexDocumentInBackground(doc)
                    _generationOptions.value = GenerationOptions(
                        deckTitle = doc.fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim(),
                        languageCode = "auto",
                        targetCardCount = settings.value.defaultCardCount.takeIf { it > 0 },
                        difficultyFilter = settings.value.defaultDifficulty,
                        startPage = 1,
                        endPage = doc.pageCount
                    )
                    _currentRoute.value.let { if (it != AppRoute.IMPORT_PREVIEW) navigateTo(AppRoute.IMPORT_PREVIEW) }
                }
                is ExtractionOutcome.PasswordRequired -> {
                    _passwordPrompt.value = PasswordPromptState(uri, outcome.fileName, outcome.message)
                }
                is ExtractionOutcome.Error -> {
                    _snackbarMessage.tryEmit(outcome.message)
                }
            }
            _isExtracting.value = false
        }
    }

    fun importFromMultipleUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isExtracting.value = true
            _passwordPrompt.value = null
            when (val outcome = container.documentExtractor.extractFromMultipleUris(uris)) {
                is ExtractionOutcome.Success -> {
                    val doc = outcome.document
                    _extractedDocument.value = doc
                    _generationOptions.value = GenerationOptions(
                        deckTitle = doc.fileName,
                        languageCode = "auto",
                        targetCardCount = settings.value.defaultCardCount.takeIf { it > 0 },
                        difficultyFilter = settings.value.defaultDifficulty,
                        startPage = 1,
                        endPage = doc.pageCount
                    )
                    if (_currentRoute.value != AppRoute.IMPORT_PREVIEW) {
                        navigateTo(AppRoute.IMPORT_PREVIEW)
                    }
                }
                is ExtractionOutcome.PasswordRequired -> {
                    _snackbarMessage.tryEmit(outcome.message)
                }
                is ExtractionOutcome.Error -> {
                    _snackbarMessage.tryEmit(outcome.message)
                }
            }
            _isExtracting.value = false
        }
    }

    fun dismissPasswordPrompt() {
        _passwordPrompt.value = null
    }

    fun importFromPastedText(title: String, rawText: String) {
        when (val outcome = container.documentExtractor.extractFromPastedText(rawText, title)) {
            is ExtractionOutcome.Success -> {
                val doc = outcome.document
                _extractedDocument.value = doc
                indexDocumentInBackground(doc)
                _generationOptions.value = GenerationOptions(
                    deckTitle = title.trim().ifEmpty { doc.fileName.substringBeforeLast('.') },
                    languageCode = "auto",
                    targetCardCount = settings.value.defaultCardCount.takeIf { it > 0 },
                    difficultyFilter = settings.value.defaultDifficulty,
                    startPage = 1,
                    endPage = doc.pageCount
                )
                navigateTo(AppRoute.IMPORT_PREVIEW)
            }
            is ExtractionOutcome.Error -> {
                _snackbarMessage.tryEmit(outcome.message)
            }
            is ExtractionOutcome.PasswordRequired -> Unit
        }
    }

    fun updateGenerationOptions(transform: (GenerationOptions) -> GenerationOptions) {
        _generationOptions.update(transform)
    }

    // --- Generation ---
    fun startGeneration() {
        val doc = _extractedDocument.value ?: return
        if (generationJob?.isActive == true) return
        val opts = _generationOptions.value
        _generationProgress.value = GenerationProgress(isActive = true)
        navigateTo(AppRoute.PROCESSING)

        generationJob = viewModelScope.launch {
            val result = container.generationPipeline.runGeneration(doc, opts) { progress ->
                _generationProgress.value = progress
            }
            _generationResult.value = result
            if (result.acceptedCards.isNotEmpty()) {
                navigateTo(AppRoute.RESULTS_PREVIEW)
            } else {
                _snackbarMessage.tryEmit(result.warnings.firstOrNull() ?: "لم يتم توليد بطاقات من النص المحدد.")
            }
        }
    }

    fun cancelGeneration(keepPartialCards: Boolean) {
        generationJob?.cancel()
        generationJob = null
        val partial = _generationProgress.value.partialCards
        if (keepPartialCards && partial.isNotEmpty()) {
            val doc = _extractedDocument.value
            val opts = _generationOptions.value
            val dedup = DuplicateDetector.deduplicate(partial)
            _generationResult.value = GenerationResult(
                sourceId = doc?.id.orEmpty(),
                fileName = doc?.fileName.orEmpty(),
                suggestedTitle = opts.deckTitle.ifBlank { doc?.fileName?.substringBeforeLast('.').orEmpty() },
                languageCode = if (opts.languageCode == "auto") doc?.detectedLanguage ?: "ar" else opts.languageCode,
                acceptedCards = dedup.uniqueCards,
                rejectedCount = 0,
                deduplicatedCount = dedup.removedCount,
                warnings = listOf("تم حفظ البطاقات المكتملة قبل الإلغاء بعد إزالة المكررات."),
                usedEngineLabel = container.inferenceEngine.displayLabel,
                wasCancelled = true
            )
            navigateTo(AppRoute.RESULTS_PREVIEW)
        } else {
            navigateBack()
        }
    }

    fun dismissIncompleteJob(jobId: String) {
        viewModelScope.launch {
            container.deckRepository.dismissJob(jobId)
        }
    }

    // --- Results Preview Edits & Save ---
    fun updateDraftDeckTitle(title: String) {
        _generationResult.update { it?.copy(suggestedTitle = title) }
    }

    fun updateDraftCard(
        tempId: String,
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        page: Int,
        section: String?
    ) {
        _generationResult.update { res ->
            res?.copy(
                acceptedCards = res.acceptedCards.map { card ->
                    if (card.tempId == tempId) {
                        card.copy(
                            front = front.trim(),
                            back = back.trim(),
                            type = type,
                            difficulty = difficulty,
                            sourcePage = page,
                            sourceSection = section
                        )
                    } else card
                }
            )
        }
    }

    fun removeDraftCard(tempId: String) {
        _generationResult.update { res ->
            res?.copy(acceptedCards = res.acceptedCards.filterNot { it.tempId == tempId })
        }
    }

    fun addManualDraftCard(
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        page: Int,
        section: String?
    ) {
        _generationResult.update { res ->
            val next = DraftCard(
                tempId = UUID.randomUUID().toString(),
                front = front.trim(),
                back = back.trim(),
                type = type,
                difficulty = difficulty,
                sourcePage = page,
                sourceSection = section,
                evidence = back.trim().take(180),
                evidenceVerified = true
            )
            res?.copy(acceptedCards = res.acceptedCards + next)
        }
    }

    fun saveGeneratedDeck() {
        val result = _generationResult.value ?: return
        if (result.acceptedCards.isEmpty()) {
            _snackbarMessage.tryEmit("لا توجد بطاقات للحفظ.")
            return
        }
        viewModelScope.launch {
            val opts = _generationOptions.value
            val deckId = container.deckRepository.saveGeneratedDeck(
                title = result.suggestedTitle.ifBlank { result.fileName.substringBeforeLast('.') },
                originalFileName = result.fileName,
                language = result.languageCode,
                showSourceReference = opts.showSourceReference,
                settingsSummaryJson = "{\"focus\":\"${opts.focus.key}\",\"answerLength\":\"${opts.answerLength.key}\"}",
                draftCards = result.acceptedCards
            )
            _activeDeckId.value = deckId
            _generationResult.value = null
            _extractedDocument.value = null
            backStack.clear()
            backStack.addLast(AppRoute.LIBRARY)
            _currentRoute.value = AppRoute.DECK_DETAILS
            _snackbarMessage.tryEmit("تم حفظ المجموعة (${result.acceptedCards.size} بطاقة) محلياً.")
        }
    }

    // --- Deck & Card Operations ---
    fun openDeck(deckId: String) {
        _activeDeckId.value = deckId
        navigateTo(AppRoute.DECK_DETAILS)
    }

    fun openBrowser(deckId: String) {
        _activeDeckId.value = deckId
        navigateTo(AppRoute.FLASHCARD_BROWSER)
    }

    fun openBrowserAtCard(deckId: String, cardIndex: Int) {
        _activeDeckId.value = deckId
        saveLastOpenedCardIndex(deckId, cardIndex)
        navigateTo(AppRoute.FLASHCARD_BROWSER)
    }

    fun openMindMap(deckId: String) {
        _activeDeckId.value = deckId
        navigateTo(AppRoute.MIND_MAP)
    }

    fun getMindMapViewport(deckId: String): Triple<Float, Float, Float> =
        mindMapViewports[deckId] ?: Triple(0.92f, 24f, 24f)

    fun saveMindMapViewport(deckId: String, scale: Float, offsetX: Float, offsetY: Float) {
        mindMapViewports[deckId] = Triple(scale, offsetX, offsetY)
    }

    fun startQuizForDeck(deckId: String) {
        _activeDeckId.value = deckId
        navigateTo(AppRoute.QUIZ_SESSION)
    }

    fun startMatchGameForDeck(deckId: String) {
        _activeDeckId.value = deckId
        navigateTo(AppRoute.MATCH_GAME)
    }

    fun openImageOcclusion() {
        navigateTo(AppRoute.IMAGE_OCCLUSION)
    }

    fun recordBonusXp(xpGain: Int) {
        if (xpGain <= 0) return
        viewModelScope.launch {
            container.settingsRepository.recordStudyActivity(xpGain = xpGain, countCard = false)
        }
    }

    fun saveLastOpenedCardIndex(deckId: String, index: Int) {
        viewModelScope.launch {
            container.deckRepository.saveLastOpenedCardIndex(deckId, index)
        }
    }

    fun toggleFavorite(cardId: String, currentFav: Boolean) {
        val nextFav = !currentFav
        viewModelScope.launch {
            container.deckRepository.toggleFavorite(cardId, nextFav)
        }
        // Keep active review session card favorite indicator in sync immediately
        _reviewSession.update { state ->
            state.copy(
                cards = state.cards.map { c ->
                    if (c.id == cardId) c.copy(isFavorite = nextFav) else c
                }
            )
        }
    }

    fun addCardToDeck(
        deckId: String,
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        page: Int,
        section: String?
    ) {
        viewModelScope.launch {
            container.deckRepository.addManualCard(deckId, front, back, type, difficulty, page, section)
            _snackbarMessage.tryEmit("تمت إضافة البطاقة.")
        }
    }

    fun updateExistingCard(
        cardId: String,
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        page: Int,
        section: String?
    ) {
        viewModelScope.launch {
            container.deckRepository.updateCard(cardId, front, back, type, difficulty, page, section)
            _snackbarMessage.tryEmit("تم حفظ تعديل البطاقة.")
        }
    }

    fun deleteCard(deckId: String, cardId: String) {
        viewModelScope.launch {
            val savedCard = container.deckRepository.getCardEntitySnapshot(cardId)
            val savedReview = container.deckRepository.getReviewStateSnapshot(cardId)
            container.deckRepository.deleteCard(deckId, cardId)
            if (savedCard != null) {
                _snackbarEvent.tryEmit(
                    SnackbarEvent(
                        message = "تم حذف البطاقة.",
                        actionLabel = "تراجع",
                        onAction = {
                            viewModelScope.launch {
                                container.deckRepository.restoreDeletedCard(savedCard, savedReview)
                                _snackbarEvent.tryEmit(SnackbarEvent("تمت استعادة البطاقة بنجاح."))
                            }
                        }
                    )
                )
            } else {
                _snackbarEvent.tryEmit(SnackbarEvent("تم حذف البطاقة."))
            }
        }
    }

    fun renameDeck(deckId: String, newTitle: String) {
        viewModelScope.launch {
            container.deckRepository.renameDeck(deckId, newTitle)
        }
    }

    fun deleteDeck(deckId: String) {
        viewModelScope.launch {
            container.deckRepository.deleteDeck(deckId)
            if (_activeDeckId.value == deckId) _activeDeckId.value = null
            _snackbarMessage.tryEmit("تم حذف المجموعة من التطبيق دون المساس بملف الدرس الأصلي.")
            navigateTopLevel(AppRoute.LIBRARY)
        }
    }

    // --- Review Session ---
    fun startReviewForDeck(deckId: String, onlyDueOrReview: Boolean = false) {
        viewModelScope.launch {
            val deck = container.deckRepository.getDeckById(deckId) ?: return@launch
            val allCards = container.deckRepository.getCardsSnapshot(deckId)
            val now = System.currentTimeMillis()
            val selected = if (onlyDueOrReview) {
                allCards.filter {
                    it.recallStatus == RecallStatus.NEW ||
                        it.recallStatus == RecallStatus.NEEDS_REVIEW ||
                        (it.nextReviewAt != null && it.nextReviewAt <= now)
                }.ifEmpty { allCards }
            } else {
                allCards
            }
            if (selected.isEmpty()) {
                _snackbarMessage.tryEmit("لا توجد بطاقات في هذه المجموعة بعد.")
                return@launch
            }
            _reviewSession.value = ReviewSessionState(
                deckTitle = deck.title,
                deckOriginalFileName = deck.originalFileName,
                cards = selected,
                currentIndex = 0
            )
            navigateTo(AppRoute.REVIEW_SESSION)
        }
    }

    fun startAllDecksReview(filter: ReviewFilter) {
        viewModelScope.launch {
            val allCards = container.deckRepository.getAllCardsWithReviewSnapshot()
            val now = System.currentTimeMillis()
            val selected = when (filter) {
                ReviewFilter.DUE -> allCards.filter {
                    it.recallStatus == RecallStatus.NEW ||
                        it.recallStatus == RecallStatus.NEEDS_REVIEW ||
                        (it.recallStatus != RecallStatus.SKIPPED && it.nextReviewAt != null && it.nextReviewAt <= now)
                }
                ReviewFilter.NEEDS_REVIEW -> allCards.filter { it.recallStatus == RecallStatus.NEEDS_REVIEW }
                ReviewFilter.FAVORITES -> allCards.filter { it.isFavorite }
                ReviewFilter.HARD_LEECH -> allCards.filter {
                    it.difficulty == Difficulty.HARD || it.recallStatus == RecallStatus.NEEDS_REVIEW
                }
                ReviewFilter.ALL -> allCards
            }.ifEmpty {
                _snackbarMessage.tryEmit("لا توجد بطاقات مطابقة للفلتر «${filter.labelAr}» حالياً.")
                return@launch
            }
            _reviewSession.value = ReviewSessionState(
                deckTitle = "جلسة شاملة • ${filter.labelAr}",
                deckOriginalFileName = "مجموعات متعددة",
                cards = selected,
                currentIndex = 0
            )
            navigateTo(AppRoute.REVIEW_SESSION)
        }
    }

    fun flipReviewCard() {
        _reviewSession.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun answerReviewCard(status: RecallStatus) {
        val state = _reviewSession.value
        val card = state.cards.getOrNull(state.currentIndex) ?: return
        viewModelScope.launch {
            container.deckRepository.recordReview(card.id, status)
            if (status != RecallStatus.SKIPPED) {
                container.settingsRepository.recordStudyActivity(
                    xpGain = if (status == RecallStatus.KNOWN) 10 else 3,
                    countCard = true
                )
            }
        }
        val nextIdx = state.currentIndex + 1
        _reviewSession.update {
            it.copy(
                currentIndex = nextIdx.coerceAtMost(state.cards.size),
                isFlipped = false,
                knownCount = it.knownCount + if (status == RecallStatus.KNOWN) 1 else 0,
                reviewAgainCount = it.reviewAgainCount + if (status == RecallStatus.NEEDS_REVIEW) 1 else 0,
                skippedCount = it.skippedCount + if (status == RecallStatus.SKIPPED) 1 else 0,
                isComplete = nextIdx >= state.cards.size
            )
        }
    }

    fun answerReviewCardSm2(rating: Sm2Rating) {
        val state = _reviewSession.value
        val card = state.cards.getOrNull(state.currentIndex) ?: return
        viewModelScope.launch {
            container.deckRepository.recordSm2Review(card.id, rating)
            container.settingsRepository.recordStudyActivity(xpGain = rating.xpReward, countCard = true)
        }
        val isKnown = rating == Sm2Rating.GOOD || rating == Sm2Rating.EASY
        val nextIdx = state.currentIndex + 1
        _reviewSession.update {
            it.copy(
                currentIndex = nextIdx.coerceAtMost(state.cards.size),
                isFlipped = false,
                knownCount = it.knownCount + if (isKnown) 1 else 0,
                reviewAgainCount = it.reviewAgainCount + if (!isKnown) 1 else 0,
                isComplete = nextIdx >= state.cards.size
            )
        }
    }

    fun recordQuizCardResult(cardId: String, rating: Sm2Rating) {
        viewModelScope.launch {
            container.deckRepository.recordSm2Review(cardId, rating)
            container.settingsRepository.recordStudyActivity(xpGain = rating.xpReward, countCard = true)
        }
    }

    // --- Export / Import ---
    suspend fun prepareDeckExport(context: Context, deckId: String, format: ExportFormat): String? {
        val deck = container.deckRepository.getDeckById(deckId) ?: return null
        val cards = container.deckRepository.getCardsSnapshot(deckId)
        if (format == ExportFormat.APKG) {
            pendingExportContent = null
            pendingExportBytes = withContext(Dispatchers.IO) {
                ApkgExporter.exportToApkgBytes(context.applicationContext, deck, cards)
            }
        } else {
            pendingExportBytes = null
            pendingExportContent = BackupExporter.exportSingleDeck(deck, cards, format)
        }
        val safeTitle = deck.title.replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "").trim().ifEmpty { "deck" }
        return "$safeTitle.${format.ext}"
    }

    suspend fun prepareMindMapPngExport(
        mapData: MindMapData,
        palette: MindMapPngPalette,
        collapsedBranchIds: Set<String>
    ): String {
        pendingExportContent = null
        pendingExportBytes = withContext(Dispatchers.Default) {
            MindMapPngExporter.renderToPngBytes(mapData, palette, collapsedBranchIds)
        }
        val safeTitle = mapData.rootTitle.replace(Regex("[^\\p{L}\\p{N}_\\- ]"), "").trim().ifEmpty { "mindmap" }
        return "${safeTitle}_mindmap.png"
    }

    suspend fun prepareFullBackupExport(): String {
        val decks = container.deckRepository.getAllDecksSnapshot()
        val cards = container.deckRepository.getAllCardsSnapshot()
        val reviews = container.deckRepository.getAllReviewsSnapshot()
        pendingExportBytes = null
        pendingExportContent = BackupExporter.exportFullBackupJson(decks, cards, reviews)
        return "bataqati_backup.json"
    }

    fun writePendingExportToUri(context: Context, uri: Uri) {
        val bytes = pendingExportBytes
        val content = pendingExportContent
        if (bytes == null && content == null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    if (bytes != null) {
                        out.write(bytes)
                        out.flush()
                    } else if (content != null) {
                        OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                            writer.write(content)
                            writer.flush()
                        }
                    }
                }
                _snackbarEvent.tryEmit(
                    SnackbarEvent(
                        if (bytes != null) "تم تصدير الملف بنجاح."
                        else "تم التصدير بنجاح بترميز UTF-8."
                    )
                )
            } catch (e: Exception) {
                _snackbarEvent.tryEmit(SnackbarEvent("تعذر حفظ الملف المصدّر: ${e.localizedMessage}"))
            } finally {
                pendingExportContent = null
                pendingExportBytes = null
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: throw IllegalStateException("تعذر فتح ملف النسخة الاحتياطية.")
                val trimmed = text.removePrefix("\uFEFF").trimStart()
                val bundles = if (trimmed.startsWith("{")) {
                    BackupExporter.parseBackupJson(text).getOrThrow()
                } else {
                    val sep = if (trimmed.lines().firstOrNull()?.contains('\t') == true) '\t' else ','
                    val fileName = if (sep == '\t') "imported_deck.tsv" else "imported_deck.csv"
                    listOf(BackupExporter.parseCsvOrTsvToDeck(text, fileName, sep).getOrThrow())
                }
                var totalCards = 0
                for (b in bundles) {
                    container.deckRepository.restoreDeckFromBackup(b.deck, b.cards, b.reviews)
                    totalCards += b.cards.size
                }
                _snackbarMessage.tryEmit("تم استيراد ${bundles.size} مجموعة ($totalCards بطاقة).")
            } catch (e: Exception) {
                _snackbarMessage.tryEmit("تعذر الاستيراد: ${e.localizedMessage ?: "صيغة غير صالحة"}")
            }
        }
    }

    // --- Settings ---
    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { container.settingsRepository.setLanguage(lang) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
    }

    fun setThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { container.settingsRepository.setThemePalette(palette) }
    }

    fun setDailyGoalCards(goal: Int) {
        viewModelScope.launch { container.settingsRepository.setDailyGoalCards(goal) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { container.settingsRepository.setTextScale(scale) }
    }

    fun setReduceMotion(reduce: Boolean) {
        viewModelScope.launch { container.settingsRepository.setReduceMotion(reduce) }
    }

    fun setWrapNavigation(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setWrapNavigation(enabled) }
    }

    fun toggleOcrLanguage(code: String) {
        viewModelScope.launch {
            val current = settings.value.ocrLanguages
            val updated = if (code in current && current.size > 1) current - code else current + code
            container.settingsRepository.setOcrLanguages(updated)
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                container.documentExtractor.clearTempCache().also {
                    container.deckRepository.clearAllTempSources()
                }
            }
            _snackbarMessage.tryEmit("تم تنظيف الملفات المؤقتة (${freed / 1024} KB).")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // --- Wave 1-3 Learning Hub Actions ---
    private fun indexDocumentInBackground(doc: ExtractedDocument) {
        viewModelScope.launch(Dispatchers.IO) {
            val policy = container.aiOrchestrator.computePolicy(
                totalRamBytes = modelStatus.value.totalRamBytes,
                ramBudgetPercent = settings.value.ramBudgetPercent,
                powerSaverMode = settings.value.powerSaverMode
            )
            val jobId = container.aiOrchestrator.enqueue("فهرسة ${doc.fileName.take(24)}", "RAG", policy.profile)
            container.aiOrchestrator.updateJob(jobId, JobQueueState.RUNNING, 35, "تقطيع الصفحات وبناء الفهرس المحلي")
            try {
                val formatted = LocalRagEngine.formatPagesAsDocumentText(doc.pages.map { it.pageNumber to it.rawText })
                val hash = LocalRagEngine.sha256Hex(formatted)
                val existing = container.learningHubRepository.findSourceByHash(hash)
                if (existing != null) {
                    container.aiOrchestrator.updateJob(jobId, JobQueueState.COMPLETED, 100, "مصدر مكرر — تم ربط النسخة المفهرسة")
                    _tutorScopedSourceIds.update { it + existing.id }
                    return@launch
                }
                val chunks = LocalRagEngine.chunkDocument(doc, targetChars = policy.chunkTargetChars)
                val entity = SourceDocumentEntity(
                    id = doc.id,
                    fileName = doc.fileName,
                    mimeType = doc.mimeType,
                    pageCount = doc.pageCount,
                    fileSize = doc.fileSizeBytes,
                    extractedText = formatted,
                    temporaryPath = null,
                    createdAt = System.currentTimeMillis(),
                    subjectId = null,
                    sha256Hash = hash,
                    status = SourceStatus.INDEXED.key,
                    language = doc.detectedLanguage,
                    lastOpenedAt = System.currentTimeMillis(),
                    lowTextPagesCsv = doc.lowTextPageNumbers.joinToString(",")
                )
                container.learningHubRepository.saveIndexedSource(entity, chunks)
                _tutorScopedSourceIds.update { it + entity.id }
                container.aiOrchestrator.updateJob(jobId, JobQueueState.COMPLETED, 100, "${chunks.size} مقطع مفهرس")
            } catch (e: Exception) {
                container.aiOrchestrator.updateJob(jobId, JobQueueState.FAILED, 0, e.localizedMessage ?: "تعذرت الفهرسة")
            }
        }
    }

    fun setPowerSaverMode(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setPowerSaverMode(enabled)
            _snackbarMessage.tryEmit(if (enabled) "تم تفعيل وضع توفير الطاقة والذاكرة." else "تم تفعيل وضع الأداء العالي (12GB RAM).")
        }
    }

    fun setRamBudgetPercent(percent: Int) {
        viewModelScope.launch { container.settingsRepository.setRamBudgetPercent(percent) }
    }

    fun runDeviceBenchmark() {
        viewModelScope.launch(Dispatchers.Default) {
            val policy = container.aiOrchestrator.computePolicy(
                totalRamBytes = modelStatus.value.totalRamBytes,
                ramBudgetPercent = settings.value.ramBudgetPercent,
                powerSaverMode = settings.value.powerSaverMode
            )
            _benchmarkReport.value = container.aiOrchestrator.runBenchmark(policy)
        }
    }

    fun saveSubject(name: String, description: String, examDaysAhead: Int?) {
        viewModelScope.launch {
            val examDate = examDaysAhead?.takeIf { it >= 0 }?.let {
                System.currentTimeMillis() + it * 24L * 60L * 60L * 1000L
            }
            container.learningHubRepository.saveSubject(
                name = name,
                description = description,
                examDateMillis = examDate
            )
            _snackbarMessage.tryEmit("تم حفظ المادة الدراسية.")
        }
    }

    fun deleteSubject(id: String) {
        viewModelScope.launch { container.learningHubRepository.deleteSubject(id) }
    }

    fun deleteSource(sourceId: String) {
        viewModelScope.launch {
            container.learningHubRepository.deleteSource(sourceId)
            _tutorScopedSourceIds.update { it - sourceId }
        }
    }

    fun openSourceReader(sourceId: String, page: Int = 1) {
        viewModelScope.launch {
            val doc = container.learningHubRepository.getSourceById(sourceId)
            if (doc != null) {
                container.learningHubRepository.markSourceOpened(sourceId)
                _activeReaderSource.value = doc
                _activeReaderPage.value = page
                navigateTo(AppRoute.DOCUMENT_READER)
            } else {
                _snackbarMessage.tryEmit("تعذر العثور على نص المصدر.")
            }
        }
    }

    fun saveReaderNote(page: Int, highlight: String, note: String, bookmarked: Boolean) {
        val src = _activeReaderSource.value ?: return
        viewModelScope.launch {
            container.learningHubRepository.saveNote(
                sourceId = src.id,
                pageNumber = page,
                highlightText = highlight,
                noteText = note,
                isBookmarked = bookmarked
            )
            _snackbarMessage.tryEmit("تم حفظ الملاحظة محلياً.")
        }
    }

    fun deleteReaderNote(noteId: String) {
        viewModelScope.launch { container.learningHubRepository.deleteNote(noteId) }
    }

    fun createCardFromReaderPage(page: Int, snippet: String) {
        viewModelScope.launch {
            val targetDeckId = _activeDeckId.value ?: decks.value.firstOrNull()?.id
            if (targetDeckId != null) {
                container.deckRepository.addManualCard(
                    deckId = targetDeckId,
                    front = "لخّص الفكرة الأساسية في صفحة $page؟",
                    back = snippet,
                    type = CardType.DIRECT_QA,
                    difficulty = Difficulty.MEDIUM,
                    sourcePage = page,
                    sourceSection = _activeReaderSource.value?.fileName
                )
                _snackbarMessage.tryEmit("تمت إضافة بطاقة جديدة من صفحة $page إلى مجموعتك.")
            } else {
                _snackbarMessage.tryEmit("أنشئ مجموعة بطاقات أولاً لإضافة بطاقة من القارئ.")
            }
        }
    }

    // --- Grounded Tutor ---
    fun openTutorWithSource(sourceId: String, initialPrompt: String? = null) {
        _tutorScopedSourceIds.value = setOf(sourceId)
        navigateTo(AppRoute.TUTOR)
        if (!initialPrompt.isNullOrBlank()) {
            sendTutorMessage(initialPrompt, TutorActionMode.ASK)
        }
    }

    fun toggleTutorSourceScope(sourceId: String) {
        _tutorScopedSourceIds.update { cur -> if (sourceId in cur) cur - sourceId else cur + sourceId }
    }

    fun selectTutorConversation(conversationId: String) {
        _activeConversationId.value = conversationId
    }

    fun newTutorConversation() {
        _activeConversationId.value = null
    }

    fun deleteTutorConversation(id: String) {
        viewModelScope.launch {
            container.learningHubRepository.deleteConversation(id)
            if (_activeConversationId.value == id) _activeConversationId.value = null
        }
    }

    fun sendTutorMessage(query: String, mode: TutorActionMode) {
        viewModelScope.launch {
            val scopedIds = _tutorScopedSourceIds.value.toList()
            val convId = _activeConversationId.value ?: container.learningHubRepository.createConversation(
                title = query.take(36),
                subjectId = null,
                scopedSourceIds = scopedIds
            ).also { _activeConversationId.value = it }

            container.learningHubRepository.addTutorMessage(
                conversationId = convId,
                role = "user",
                mode = mode,
                content = query,
                provenance = ProvenanceBadge.LOCAL_METHODIC
            )

            val reply = withContext(Dispatchers.IO) {
                val chunks = container.learningHubRepository.getChunksForSources(scopedIds)
                val nameMap = indexedSources.value.associate { it.id to it.fileName }
                GroundedTutorEngine.reply(query, mode, chunks, nameMap)
            }

            container.learningHubRepository.addTutorMessage(
                conversationId = convId,
                role = "assistant",
                mode = mode,
                content = reply.content,
                provenance = reply.provenance,
                citations = reply.citations
            )
        }
    }

    fun saveTutorSnippetToGlossary(content: String) {
        viewModelScope.launch {
            container.learningHubRepository.saveNewArtifactVersion(
                subjectId = null,
                sourceId = _tutorScopedSourceIds.value.firstOrNull(),
                deckId = null,
                type = ArtifactType.GLOSSARY,
                title = "مقتطف محفوظ من المدرس",
                contentMarkdown = content,
                citations = emptyList()
            )
            _snackbarMessage.tryEmit("تم الحفظ في استوديو التعلم (قاموس المصطلحات).")
        }
    }

    // --- Learning Studio ---
    fun generateStudioArtifactFromSource(sourceId: String, type: ArtifactType) {
        viewModelScope.launch {
            val source = indexedSources.value.firstOrNull { it.id == sourceId } ?: return@launch
            val chunks = withContext(Dispatchers.IO) { container.learningHubRepository.getChunksForSource(sourceId) }
            val out = withContext(Dispatchers.Default) {
                LearningStudioGenerator.generateFromChunks(type, source.fileName, chunks)
            }
            container.learningHubRepository.saveNewArtifactVersion(
                subjectId = source.subjectId,
                sourceId = source.id,
                deckId = null,
                type = type,
                title = out.title,
                contentMarkdown = out.contentMarkdown,
                citations = out.citations
            )
            _snackbarMessage.tryEmit("تم توليد وحفظ «${type.titleAr}» بإصدار جديد.")
        }
    }

    fun generateStudioArtifactFromDeck(deckId: String, type: ArtifactType) {
        viewModelScope.launch {
            val deck = decks.value.firstOrNull { it.id == deckId } ?: return@launch
            val cards = withContext(Dispatchers.IO) { container.deckRepository.getCardsSnapshot(deckId) }
            val out = withContext(Dispatchers.Default) {
                LearningStudioGenerator.generateFromCards(type, deck.title, cards)
            }
            container.learningHubRepository.saveNewArtifactVersion(
                subjectId = deck.subjectId,
                sourceId = null,
                deckId = deck.id,
                type = type,
                title = out.title,
                contentMarkdown = out.contentMarkdown,
                citations = out.citations
            )
            _snackbarMessage.tryEmit("تم توليد وحفظ «${type.titleAr}» بإصدار جديد.")
        }
    }

    fun updateArtifactContent(id: String, newMarkdown: String) {
        viewModelScope.launch {
            container.learningHubRepository.updateArtifactContent(id, newMarkdown)
            _snackbarMessage.tryEmit("تم حفظ التعديل.")
        }
    }

    fun deleteArtifact(id: String) {
        viewModelScope.launch { container.learningHubRepository.deleteArtifact(id) }
    }

    // --- Exam Simulator ---
    fun startGeneratedExam(deckId: String, count: Int, minutes: Int, kinds: Set<QuestionKind>) {
        viewModelScope.launch {
            val deck = decks.value.firstOrNull { it.id == deckId } ?: return@launch
            val cards = withContext(Dispatchers.IO) { container.deckRepository.getCardsSnapshot(deckId) }
            if (cards.isEmpty()) {
                _snackbarMessage.tryEmit("هذه المجموعة لا تحتوي بطاقات بعد.")
                return@launch
            }
            val entities = ExamEngine.generateFromCards(cards, deckId, deck.subjectId, count, kinds)
            container.learningHubRepository.saveExamQuestions(entities)
            val items = container.learningHubRepository.getQuestionsByIds(entities.map { it.id })
            _activeExamTitle.value = "امتحان ${deck.title}"
            _activeExamDurationMinutes.value = minutes
            _activeExamQuestions.value = items
        }
    }

    fun retryMistakesExam(attempt: ExamAttemptSummary) {
        viewModelScope.launch {
            val items = container.learningHubRepository.getQuestionsByIds(attempt.wrongQuestionIds)
            if (items.isEmpty()) {
                _snackbarMessage.tryEmit("لا توجد أخطاء محفوظة لإعادة التدريب عليها.")
                return@launch
            }
            _activeExamTitle.value = "تدريب من الأخطاء — ${attempt.title.take(18)}"
            _activeExamDurationMinutes.value = 0
            _activeExamQuestions.value = items
        }
    }

    fun finishExam(
        title: String,
        deckId: String?,
        questions: List<ExamQuestionItem>,
        answers: Map<String, String>,
        elapsedSec: Long,
        limitSec: Long
    ) {
        viewModelScope.launch {
            val res = ExamEngine.gradeExam(questions, answers)
            val now = System.currentTimeMillis()
            container.learningHubRepository.upsertExamAttempt(
                ExamAttemptEntity(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    deckId = deckId,
                    subjectId = questions.firstOrNull()?.subjectId,
                    questionIdsJson = JSONArray(questions.map { it.id }).toString(),
                    userAnswersJson = JSONObject(answers).toString(),
                    totalQuestions = res.total,
                    answeredCount = answers.values.count { it.isNotBlank() },
                    correctCount = res.correct,
                    elapsedSeconds = elapsedSec,
                    durationLimitSeconds = limitSec,
                    isCompleted = true,
                    weakPagesCsv = res.weakPages.joinToString(","),
                    wrongQuestionIdsJson = JSONArray(res.wrongIds).toString(),
                    createdAt = now - elapsedSec * 1000L,
                    completedAt = now
                )
            )
            container.settingsRepository.recordStudyActivity(xpGain = res.correct * 8, countCard = false)
        }
    }

    fun exitActiveExam() {
        _activeExamQuestions.value = emptyList()
    }

    // --- Study Planner ---
    fun addStudyTask(title: String, notes: String, subjectId: String?, minutes: Int, priority: Int) {
        viewModelScope.launch {
            container.learningHubRepository.saveTask(
                subjectId = subjectId,
                title = title,
                notes = notes,
                dueDateMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
                estimatedMinutes = minutes,
                priority = priority
            )
        }
    }

    fun toggleStudyTask(id: String, completed: Boolean) {
        viewModelScope.launch { container.learningHubRepository.setTaskCompleted(id, completed) }
    }

    fun deleteStudyTask(id: String) {
        viewModelScope.launch { container.learningHubRepository.deleteTask(id) }
    }

    fun generateAutoStudyPlan() {
        viewModelScope.launch {
            val dueDecks = decks.value.filter { it.dueCount > 0 }.ifEmpty { decks.value.take(3) }
            if (dueDecks.isEmpty()) {
                _snackbarMessage.tryEmit("أضف مجموعة بطاقات أولاً لتوليد خطة مراجعة.")
                return@launch
            }
            val now = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L
            dueDecks.take(5).forEachIndexed { idx, d ->
                container.learningHubRepository.saveTask(
                    subjectId = d.subjectId,
                    deckId = d.id,
                    title = "مراجعة ${d.title} (${d.dueCount.coerceAtLeast(1)} بطاقة)",
                    notes = "مهمة مولّدة تلقائياً حسب البطاقات المستحقة",
                    dueDateMillis = now + (idx + 1) * dayMs,
                    estimatedMinutes = (d.dueCount.coerceIn(5, 40) * 1.2).toInt().coerceAtLeast(15),
                    priority = if (d.dueCount >= 10) 3 else 2
                )
            }
            _snackbarMessage.tryEmit("تم إنشاء ${dueDecks.take(5).size} مهام مراجعة ذكية.")
        }
    }

    // --- Duplicate Card Merge ---
    fun mergeDuplicateCards(deckId: String, duplicateIds: List<String>) {
        viewModelScope.launch {
            duplicateIds.forEach { cid -> container.deckRepository.deleteCard(deckId, cid) }
            _snackbarMessage.tryEmit("تم دمج وحذف ${duplicateIds.size} بطاقات مكررة.")
        }
    }

    // --- Encrypted Full v2 Backup ---
    suspend fun prepareEncryptedBackupExport(password: String): String? {
        return try {
            val payload = withContext(Dispatchers.IO) {
                FullV2BackupData(
                    subjects = container.learningHubRepository.getAllSubjectsSnapshot(),
                    decks = container.deckRepository.getAllDecksSnapshot(),
                    cards = container.deckRepository.getAllCardsSnapshot(),
                    reviews = container.deckRepository.getAllReviewsSnapshot(),
                    sources = container.learningHubRepository.getAllSourcesSnapshot(),
                    chunks = container.learningHubRepository.getAllChunksSnapshot(),
                    artifacts = container.learningHubRepository.getAllArtifactsSnapshot(),
                    notes = container.learningHubRepository.getAllNotesSnapshot(),
                    reviewLogs = container.learningHubRepository.getAllReviewLogsSnapshot(),
                    questions = container.learningHubRepository.getAllQuestionsSnapshot(),
                    attempts = container.learningHubRepository.getAllAttemptsSnapshot(),
                    tasks = container.learningHubRepository.getAllTasksSnapshot(),
                    conversations = container.learningHubRepository.getAllConversationsSnapshot(),
                    messages = container.learningHubRepository.getAllMessagesSnapshot()
                )
            }
            val json = FullV2BackupCodec.encode(payload)
            pendingExportContent = null
            pendingExportBytes = withContext(Dispatchers.Default) {
                EncryptedBackupManager.encrypt(json, password)
            }
            "bataqati_secure_backup.bataqati.enc"
        } catch (e: Exception) {
            _snackbarMessage.tryEmit(e.localizedMessage ?: "تعذر إنشاء النسخة المشفرة.")
            null
        }
    }

    fun stageEncryptedBackupImport(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("تعذر قراءة الملف المشفر.")
                if (!EncryptedBackupManager.isEncryptedBackup(bytes)) {
                    _snackbarMessage.tryEmit("الملف المحدد ليس نسخة احتياطية مشفرة صالحة.")
                    return@launch
                }
                _encryptedImportBytes.value = bytes
            } catch (e: Exception) {
                _snackbarMessage.tryEmit(e.localizedMessage ?: "تعذر فتح الملف.")
            }
        }
    }

    fun dismissEncryptedImportPrompt() {
        _encryptedImportBytes.value = null
    }

    fun confirmEncryptedBackupImport(password: String) {
        val bytes = _encryptedImportBytes.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = EncryptedBackupManager.decrypt(bytes, password)
                val data = FullV2BackupCodec.decode(json)
                val cardsByDeck = data.cards.groupBy { it.deckId }
                val reviewsByCard = data.reviews.associateBy { it.cardId }
                data.decks.forEach { d ->
                    val dCards = cardsByDeck[d.id].orEmpty()
                    val dReviews = dCards.mapNotNull { reviewsByCard[it.id] }
                    container.deckRepository.restoreDeckFromBackup(d, dCards, dReviews)
                }
                container.learningHubRepository.restoreV2Collections(
                    subjects = data.subjects,
                    sources = data.sources,
                    chunks = data.chunks,
                    artifacts = data.artifacts,
                    notes = data.notes,
                    reviewLogs = data.reviewLogs,
                    questions = data.questions,
                    attempts = data.attempts,
                    tasks = data.tasks,
                    conversations = data.conversations,
                    messages = data.messages
                )
                _encryptedImportBytes.value = null
                _snackbarMessage.tryEmit("تم فك التشفير واستعادة ${data.decks.size} مجموعات و${data.sources.size} مصادر بنجاح.")
            } catch (e: Exception) {
                _snackbarMessage.tryEmit("كلمة المرور غير صحيحة أو الملف تالف.")
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
