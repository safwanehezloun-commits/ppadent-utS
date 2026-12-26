package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DeckWithStatsRow(
    val id: String,
    val title: String,
    val originalFileName: String,
    val language: String,
    val cardCount: Int,
    val lastOpenedCardIndex: Int,
    val showSourceReference: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val knownCount: Int,
    val needsReviewCount: Int,
    val dueCount: Int,
    val favoriteCount: Int,
    val subjectId: String?
)

data class CardWithReviewRow(
    val id: String,
    val deckId: String,
    val front: String,
    val back: String,
    val type: String,
    val difficulty: String,
    val sourcePage: Int,
    val sourceSection: String?,
    val evidence: String,
    val orderIndex: Int,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val status: String?,
    val reviewCount: Int?,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?
)

@Dao
interface DeckDao {
    @Query(
        """
        SELECT 
            d.id, d.title, d.originalFileName, d.language, d.cardCount,
            d.lastOpenedCardIndex, d.showSourceReference, d.createdAt, d.updatedAt,
            COUNT(CASE WHEN r.status = 'known' THEN 1 END) AS knownCount,
            COUNT(CASE WHEN r.status = 'needs_review' THEN 1 END) AS needsReviewCount,
            COUNT(CASE WHEN r.status IS NULL OR r.status = 'new' OR r.status = 'needs_review' OR (r.status != 'skipped' AND r.nextReviewAt IS NOT NULL AND r.nextReviewAt <= :now) THEN 1 END) AS dueCount,
            COUNT(CASE WHEN c.isFavorite = 1 THEN 1 END) AS favoriteCount,
            d.subjectId AS subjectId
        FROM decks d
        LEFT JOIN flashcards c ON c.deckId = d.id
        LEFT JOIN review_states r ON r.cardId = c.id
        GROUP BY d.id
        ORDER BY d.updatedAt DESC
        """
    )
    fun observeAllDecksWithStats(now: Long): Flow<List<DeckWithStatsRow>>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getDeckById(deckId: String): DeckEntity?

    @Query("SELECT * FROM decks")
    suspend fun getAllDecksSnapshot(): List<DeckEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: DeckEntity)

    @Update
    suspend fun updateDeck(deck: DeckEntity)

    @Query("UPDATE decks SET lastOpenedCardIndex = :index, updatedAt = :updatedAt WHERE id = :deckId")
    suspend fun updateLastOpenedIndex(deckId: String, index: Int, updatedAt: Long)

    @Query("UPDATE decks SET title = :title, updatedAt = :updatedAt WHERE id = :deckId")
    suspend fun renameDeck(deckId: String, title: String, updatedAt: Long)

    @Query("UPDATE decks SET subjectId = :subjectId, updatedAt = :updatedAt WHERE id = :deckId")
    suspend fun updateDeckSubject(deckId: String, subjectId: String?, updatedAt: Long)

    @Query("UPDATE decks SET cardCount = (SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId), updatedAt = :updatedAt WHERE id = :deckId")
    suspend fun refreshCardCount(deckId: String, updatedAt: Long)

    @Query("DELETE FROM decks WHERE id = :deckId")
    suspend fun deleteDeckById(deckId: String)

    @Transaction
    suspend fun saveDeckWithCardsAndReviews(
        deck: DeckEntity,
        cards: List<FlashcardEntity>,
        reviews: List<ReviewStateEntity>
    ) {
        insertDeck(deck)
        insertCards(cards)
        insertReviewStates(reviews)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewStates(reviews: List<ReviewStateEntity>)
}

@Dao
interface FlashcardDao {
    @Query(
        """
        SELECT 
            c.id, c.deckId, c.front, c.back, c.type, c.difficulty,
            c.sourcePage, c.sourceSection, c.evidence, c.orderIndex,
            c.isFavorite, c.createdAt, c.updatedAt,
            r.status, r.reviewCount, r.lastReviewedAt, r.nextReviewAt
        FROM flashcards c
        LEFT JOIN review_states r ON r.cardId = c.id
        WHERE c.deckId = :deckId
        ORDER BY c.orderIndex ASC
        """
    )
    fun observeCardsForDeck(deckId: String): Flow<List<CardWithReviewRow>>

    @Query(
        """
        SELECT 
            c.id, c.deckId, c.front, c.back, c.type, c.difficulty,
            c.sourcePage, c.sourceSection, c.evidence, c.orderIndex,
            c.isFavorite, c.createdAt, c.updatedAt,
            r.status, r.reviewCount, r.lastReviewedAt, r.nextReviewAt
        FROM flashcards c
        LEFT JOIN review_states r ON r.cardId = c.id
        WHERE c.deckId = :deckId
        ORDER BY c.orderIndex ASC
        """
    )
    suspend fun getCardsForDeckSnapshot(deckId: String): List<CardWithReviewRow>

    @Query(
        """
        SELECT 
            c.id, c.deckId, c.front, c.back, c.type, c.difficulty,
            c.sourcePage, c.sourceSection, c.evidence, c.orderIndex,
            c.isFavorite, c.createdAt, c.updatedAt,
            r.status, r.reviewCount, r.lastReviewedAt, r.nextReviewAt
        FROM flashcards c
        LEFT JOIN review_states r ON r.cardId = c.id
        ORDER BY c.updatedAt DESC
        """
    )
    suspend fun getAllCardsWithReviewSnapshot(): List<CardWithReviewRow>

    @Query("SELECT * FROM flashcards")
    suspend fun getAllCardsSnapshot(): List<FlashcardEntity>

    @Query("SELECT * FROM review_states")
    suspend fun getAllReviewsSnapshot(): List<ReviewStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: FlashcardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewState(reviewState: ReviewStateEntity)

    @Query("UPDATE flashcards SET front = :front, back = :back, type = :type, difficulty = :difficulty, sourcePage = :sourcePage, sourceSection = :sourceSection, isUserEdited = 1, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun updateCardContent(
        cardId: String,
        front: String,
        back: String,
        type: String,
        difficulty: String,
        sourcePage: Int,
        sourceSection: String?,
        updatedAt: Long
    )

    @Query("UPDATE flashcards SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun updateFavorite(cardId: String, isFavorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM flashcards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: String)

    @Query("SELECT * FROM flashcards WHERE id = :cardId LIMIT 1")
    suspend fun getCardEntityById(cardId: String): FlashcardEntity?

    @Query("SELECT * FROM review_states WHERE cardId = :cardId LIMIT 1")
    suspend fun getReviewState(cardId: String): ReviewStateEntity?

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM flashcards WHERE deckId = :deckId")
    suspend fun getMaxOrderIndex(deckId: String): Int
}

@Dao
interface SourceDocumentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(doc: SourceDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSources(docs: List<SourceDocumentEntity>)

    @Query("SELECT * FROM source_documents WHERE id = :id LIMIT 1")
    suspend fun getSourceById(id: String): SourceDocumentEntity?

    @Query("SELECT * FROM source_documents WHERE sha256Hash = :hash AND sha256Hash != '' LIMIT 1")
    suspend fun findByHash(hash: String): SourceDocumentEntity?

    @Query("SELECT * FROM source_documents ORDER BY createdAt DESC")
    suspend fun getAllSourcesSnapshot(): List<SourceDocumentEntity>

    @Query(
        """
        SELECT 
            s.id, s.subjectId, s.fileName, s.mimeType, s.pageCount, s.fileSize,
            s.sha256Hash, s.status, s.language, s.lowTextPagesCsv, s.lastOpenedAt, s.createdAt,
            (SELECT COUNT(*) FROM document_chunks c WHERE c.sourceId = s.id) AS chunkCount,
            (SELECT COUNT(*) FROM study_notes n WHERE n.sourceId = s.id) AS noteCount
        FROM source_documents s
        ORDER BY s.createdAt DESC
        """
    )
    fun observeSourcesWithCounts(): Flow<List<SourceWithCountsRow>>

    @Query("UPDATE source_documents SET subjectId = :subjectId WHERE id = :id")
    suspend fun updateSubject(id: String, subjectId: String?)

    @Query("UPDATE source_documents SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE source_documents SET lastOpenedAt = :lastOpenedAt WHERE id = :id")
    suspend fun markOpened(id: String, lastOpenedAt: Long)

    @Query("DELETE FROM source_documents WHERE id = :id")
    suspend fun deleteSourceById(id: String)

    @Query("DELETE FROM source_documents")
    suspend fun deleteAllSources()
}

@Dao
interface GenerationJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: GenerationJobEntity)

    @Query("SELECT * FROM generation_jobs WHERE status IN ('running', 'paused', 'interrupted') ORDER BY updatedAt DESC LIMIT 1")
    fun observeIncompleteJob(): Flow<GenerationJobEntity?>

    @Query("SELECT * FROM generation_jobs WHERE id = :id LIMIT 1")
    suspend fun getJobById(id: String): GenerationJobEntity?

    @Query("UPDATE generation_jobs SET status = :status, cancellationState = :cancellationState, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateJobStatus(id: String, status: String, cancellationState: String, updatedAt: Long)

    @Query("DELETE FROM generation_jobs WHERE id = :id")
    suspend fun deleteJob(id: String)

    @Query("UPDATE generation_jobs SET status = 'interrupted' WHERE status = 'running'")
    suspend fun markStaleRunningJobsInterrupted()
}
