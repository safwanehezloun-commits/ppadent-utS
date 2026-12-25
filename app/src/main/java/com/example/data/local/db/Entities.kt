package com.example.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey val id: String,
    val title: String,
    val originalFileName: String,
    val createdAt: Long,
    val updatedAt: Long,
    val language: String,
    val cardCount: Int,
    val generationSettingsJson: String,
    val lastOpenedCardIndex: Int = 0,
    val showSourceReference: Boolean = true
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["deckId"])]
)
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val front: String,
    val back: String,
    val type: String,
    val difficulty: String,
    val sourcePage: Int,
    val sourceSection: String?,
    val evidence: String,
    val orderIndex: Int,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "review_states",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReviewStateEntity(
    @PrimaryKey val cardId: String,
    val lastReviewedAt: Long? = null,
    val status: String = "new",
    val reviewCount: Int = 0,
    val nextReviewAt: Long? = null
)

@Entity(tableName = "source_documents")
data class SourceDocumentEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mimeType: String,
    val pageCount: Int,
    val fileSize: Long,
    val extractedText: String,
    val temporaryPath: String?,
    val createdAt: Long
)

@Entity(tableName = "generation_jobs")
data class GenerationJobEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val fileName: String,
    val status: String,
    val currentStage: String,
    val progressPercent: Int,
    val completedChunks: Int,
    val totalChunks: Int,
    val cancellationState: String,
    val errorCode: String?,
    val checkpointJson: String?,
    val optionsJson: String?,
    val updatedAt: Long
)
