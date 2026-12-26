package com.example.data.repository

import com.example.data.local.db.CardWithReviewRow
import com.example.data.local.db.DeckDao
import com.example.data.local.db.DeckEntity
import com.example.data.local.db.DeckWithStatsRow
import com.example.data.local.db.FlashcardDao
import com.example.data.local.db.FlashcardEntity
import com.example.data.local.db.GenerationJobDao
import com.example.data.local.db.GenerationJobEntity
import com.example.data.local.db.ReviewLogDao
import com.example.data.local.db.ReviewLogEntity
import com.example.data.local.db.ReviewStateEntity
import com.example.data.local.db.SourceDocumentDao
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.DeckSummary
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.RecallStatus
import com.example.domain.model.Sm2Rating
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class DeckRepository(
    private val deckDao: DeckDao,
    private val flashcardDao: FlashcardDao,
    private val sourceDocumentDao: SourceDocumentDao,
    private val generationJobDao: GenerationJobDao,
    private val reviewLogDao: ReviewLogDao? = null
) {
    private val minuteTicker: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAllDecks(): Flow<List<DeckSummary>> {
        return minuteTicker.flatMapLatest { now ->
            deckDao.observeAllDecksWithStats(now).map { rows ->
                rows.map { it.toDomain() }
            }
        }
    }

    fun observeCardsForDeck(deckId: String): Flow<List<CardWithReview>> {
        return flashcardDao.observeCardsForDeck(deckId).map { rows ->
            rows.map { it.toDomain() }
        }
    }

    fun observeIncompleteJob(): Flow<GenerationJobEntity?> = generationJobDao.observeIncompleteJob()

    suspend fun markStaleRunningJobsInterrupted() = generationJobDao.markStaleRunningJobsInterrupted()

    suspend fun dismissJob(jobId: String) = generationJobDao.deleteJob(jobId)

    suspend fun getCardsSnapshot(deckId: String): List<CardWithReview> =
        flashcardDao.getCardsForDeckSnapshot(deckId).map { it.toDomain() }

    suspend fun getAllCardsWithReviewSnapshot(): List<CardWithReview> =
        flashcardDao.getAllCardsWithReviewSnapshot().map { it.toDomain() }

    suspend fun getDeckById(deckId: String): DeckEntity? = deckDao.getDeckById(deckId)

    suspend fun getAllDecksSnapshot(): List<DeckEntity> = deckDao.getAllDecksSnapshot()

    suspend fun getAllCardsSnapshot(): List<FlashcardEntity> = flashcardDao.getAllCardsSnapshot()

    suspend fun getAllReviewsSnapshot(): List<ReviewStateEntity> = flashcardDao.getAllReviewsSnapshot()

    suspend fun saveGeneratedDeck(
        title: String,
        originalFileName: String,
        language: String,
        showSourceReference: Boolean,
        settingsSummaryJson: String,
        draftCards: List<DraftCard>
    ): String {
        val now = System.currentTimeMillis()
        val deckId = UUID.randomUUID().toString()
        val deck = DeckEntity(
            id = deckId,
            title = title.trim().ifEmpty { "مجموعة جديدة" },
            originalFileName = originalFileName,
            createdAt = now,
            updatedAt = now,
            language = language,
            cardCount = draftCards.size,
            generationSettingsJson = settingsSummaryJson,
            lastOpenedCardIndex = 0,
            showSourceReference = showSourceReference
        )
        val entities = draftCards.mapIndexed { idx, draft ->
            FlashcardEntity(
                id = UUID.randomUUID().toString(),
                deckId = deckId,
                front = draft.front.trim(),
                back = draft.back.trim(),
                type = draft.type.key,
                difficulty = draft.difficulty.key,
                sourcePage = draft.sourcePage,
                sourceSection = draft.sourceSection,
                evidence = draft.evidence,
                orderIndex = idx,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )
        }
        val reviews = entities.map { card ->
            ReviewStateEntity(
                cardId = card.id,
                lastReviewedAt = null,
                status = RecallStatus.NEW.key,
                reviewCount = 0,
                nextReviewAt = null
            )
        }
        deckDao.saveDeckWithCardsAndReviews(deck, entities, reviews)
        return deckId
    }

    suspend fun restoreDeckFromBackup(
        deck: DeckEntity,
        cards: List<FlashcardEntity>,
        reviews: List<ReviewStateEntity>
    ) {
        deckDao.saveDeckWithCardsAndReviews(deck, cards, reviews)
    }

    suspend fun addManualCard(
        deckId: String,
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        sourcePage: Int,
        sourceSection: String?
    ) {
        val now = System.currentTimeMillis()
        val nextIndex = flashcardDao.getMaxOrderIndex(deckId) + 1
        val cardId = UUID.randomUUID().toString()
        flashcardDao.insertCard(
            FlashcardEntity(
                id = cardId,
                deckId = deckId,
                front = front.trim(),
                back = back.trim(),
                type = type.key,
                difficulty = difficulty.key,
                sourcePage = sourcePage.coerceAtLeast(1),
                sourceSection = sourceSection?.trim()?.ifEmpty { null },
                evidence = back.trim().take(180),
                orderIndex = nextIndex,
                isFavorite = false,
                createdAt = now,
                updatedAt = now
            )
        )
        flashcardDao.upsertReviewState(
            ReviewStateEntity(
                cardId = cardId,
                status = RecallStatus.NEW.key,
                reviewCount = 0
            )
        )
        deckDao.refreshCardCount(deckId, now)
    }

    suspend fun updateCard(
        cardId: String,
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        sourcePage: Int,
        sourceSection: String?
    ) {
        flashcardDao.updateCardContent(
            cardId = cardId,
            front = front.trim(),
            back = back.trim(),
            type = type.key,
            difficulty = difficulty.key,
            sourcePage = sourcePage.coerceAtLeast(1),
            sourceSection = sourceSection?.trim()?.ifEmpty { null },
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun getCardEntitySnapshot(cardId: String): FlashcardEntity? =
        flashcardDao.getCardEntityById(cardId)

    suspend fun getReviewStateSnapshot(cardId: String): ReviewStateEntity? =
        flashcardDao.getReviewState(cardId)

    suspend fun deleteCard(deckId: String, cardId: String) {
        flashcardDao.deleteCardById(cardId)
        deckDao.refreshCardCount(deckId, System.currentTimeMillis())
    }

    suspend fun restoreDeletedCard(card: FlashcardEntity, review: ReviewStateEntity?) {
        flashcardDao.insertCard(card)
        if (review != null) {
            flashcardDao.upsertReviewState(review)
        } else {
            flashcardDao.upsertReviewState(
                ReviewStateEntity(
                    cardId = card.id,
                    status = RecallStatus.NEW.key,
                    reviewCount = 0
                )
            )
        }
        deckDao.refreshCardCount(card.deckId, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(cardId: String, isFavorite: Boolean) {
        flashcardDao.updateFavorite(cardId, isFavorite, System.currentTimeMillis())
    }

    suspend fun saveLastOpenedCardIndex(deckId: String, index: Int) {
        deckDao.updateLastOpenedIndex(deckId, index.coerceAtLeast(0), System.currentTimeMillis())
    }

    suspend fun renameDeck(deckId: String, newTitle: String) {
        if (newTitle.isNotBlank()) {
            deckDao.renameDeck(deckId, newTitle.trim(), System.currentTimeMillis())
        }
    }

    suspend fun assignDeckSubject(deckId: String, subjectId: String?) {
        deckDao.updateDeckSubject(deckId, subjectId, System.currentTimeMillis())
    }

    suspend fun deleteDeck(deckId: String) {
        deckDao.deleteDeckById(deckId)
    }

    suspend fun recordReview(cardId: String, status: RecallStatus) {
        val now = System.currentTimeMillis()
        val existing = flashcardDao.getReviewState(cardId)
        val prevStatus = RecallStatus.fromKey(existing?.status)
        val count = when (status) {
            RecallStatus.KNOWN -> if (prevStatus == RecallStatus.NEEDS_REVIEW) 1 else (existing?.reviewCount ?: 0) + 1
            RecallStatus.NEEDS_REVIEW -> 0
            RecallStatus.SKIPPED -> existing?.reviewCount ?: 0
            RecallStatus.NEW -> 0
        }
        val nextReviewAt = when (status) {
            RecallStatus.KNOWN -> {
                val intervalDays = when (count) {
                    1 -> 1L
                    2 -> 3L
                    3 -> 7L
                    4 -> 14L
                    else -> 30L
                }
                now + intervalDays * 24L * 60L * 60L * 1000L
            }
            RecallStatus.NEEDS_REVIEW -> now + 10L * 60L * 1000L // 10 minutes
            RecallStatus.SKIPPED -> existing?.nextReviewAt ?: now
            RecallStatus.NEW -> null
        }
        flashcardDao.upsertReviewState(
            ReviewStateEntity(
                cardId = cardId,
                lastReviewedAt = now,
                status = status.key,
                reviewCount = count,
                nextReviewAt = nextReviewAt
            )
        )
        if (status == RecallStatus.KNOWN || status == RecallStatus.NEEDS_REVIEW) {
            val deckId = flashcardDao.getCardEntityById(cardId)?.deckId.orEmpty()
            reviewLogDao?.insert(
                ReviewLogEntity(
                    id = UUID.randomUUID().toString(),
                    cardId = cardId,
                    deckId = deckId,
                    rating = status.key,
                    wasCorrect = status == RecallStatus.KNOWN,
                    reviewedAt = now
                )
            )
        }
    }

    suspend fun recordSm2Review(cardId: String, rating: Sm2Rating) {
        val now = System.currentTimeMillis()
        val existing = flashcardDao.getReviewState(cardId)
        val prevCount = existing?.reviewCount ?: 0
        val hourMs = 60L * 60L * 1000L
        val dayMs = 24L * hourMs

        val (nextStatus, nextCount, intervalMs) = when (rating) {
            Sm2Rating.AGAIN -> Triple(RecallStatus.NEEDS_REVIEW, 0, 10L * 60L * 1000L)
            Sm2Rating.HARD -> Triple(RecallStatus.NEEDS_REVIEW, maxOf(1, prevCount), 12L * hourMs)
            Sm2Rating.GOOD -> {
                val c = prevCount + 1
                val days = when (c) {
                    1 -> 1L
                    2 -> 3L
                    3 -> 7L
                    4 -> 14L
                    else -> 30L
                }
                Triple(RecallStatus.KNOWN, c, days * dayMs)
            }
            Sm2Rating.EASY -> {
                val c = prevCount + 2
                val days = when (c) {
                    in 0..2 -> 4L
                    in 3..4 -> 9L
                    in 5..6 -> 21L
                    else -> 45L
                }
                Triple(RecallStatus.KNOWN, c, days * dayMs)
            }
        }
        flashcardDao.upsertReviewState(
            ReviewStateEntity(
                cardId = cardId,
                lastReviewedAt = now,
                status = nextStatus.key,
                reviewCount = nextCount,
                nextReviewAt = now + intervalMs
            )
        )
        val deckId = flashcardDao.getCardEntityById(cardId)?.deckId.orEmpty()
        reviewLogDao?.insert(
            ReviewLogEntity(
                id = UUID.randomUUID().toString(),
                cardId = cardId,
                deckId = deckId,
                rating = rating.key,
                wasCorrect = rating == Sm2Rating.GOOD || rating == Sm2Rating.EASY,
                reviewedAt = now
            )
        )
    }

    suspend fun clearAllTempSources() = sourceDocumentDao.deleteAllSources()

    private fun DeckWithStatsRow.toDomain(): DeckSummary = DeckSummary(
        id = id,
        title = title,
        originalFileName = originalFileName,
        language = language,
        cardCount = cardCount,
        knownCount = knownCount,
        needsReviewCount = needsReviewCount,
        dueCount = dueCount,
        favoriteCount = favoriteCount,
        lastOpenedCardIndex = lastOpenedCardIndex,
        showSourceReference = showSourceReference,
        createdAt = createdAt,
        updatedAt = updatedAt,
        subjectId = subjectId
    )

    private fun CardWithReviewRow.toDomain(): CardWithReview = CardWithReview(
        id = id,
        deckId = deckId,
        front = front,
        back = back,
        type = CardType.fromKey(type),
        difficulty = Difficulty.fromKey(difficulty),
        sourcePage = sourcePage,
        sourceSection = sourceSection,
        evidence = evidence,
        orderIndex = orderIndex,
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt,
        recallStatus = RecallStatus.fromKey(status),
        reviewCount = reviewCount ?: 0,
        lastReviewedAt = lastReviewedAt,
        nextReviewAt = nextReviewAt
    )
}
