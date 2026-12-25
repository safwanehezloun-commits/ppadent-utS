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
    IMAGE_OCCLUSION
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

    init {
        viewModelScope.launch {
            container.deckRepository.markStaleRunningJobsInterrupted()
            container.modelManager.refreshStatus()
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

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
