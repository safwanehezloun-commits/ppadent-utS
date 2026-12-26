package com.example.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val colorKey: String = "teal",
    val iconKey: String = "menu_book",
    val examDateMillis: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "decks",
    indices = [Index(value = ["subjectId"])]
)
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
    val showSourceReference: Boolean = true,
    val subjectId: String? = null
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
    val isUserEdited: Boolean = false,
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

@Entity(
    tableName = "source_documents",
    indices = [Index(value = ["subjectId"]), Index(value = ["sha256Hash"])]
)
data class SourceDocumentEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mimeType: String,
    val pageCount: Int,
    val fileSize: Long,
    val extractedText: String,
    val temporaryPath: String?,
    val createdAt: Long,
    val subjectId: String? = null,
    val sha256Hash: String = "",
    val status: String = "ready",
    val language: String = "ar",
    val lastOpenedAt: Long = 0L,
    val lowTextPagesCsv: String = ""
)

@Entity(
    tableName = "document_chunks",
    foreignKeys = [
        ForeignKey(
            entity = SourceDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sourceId"]), Index(value = ["sourceId", "pageNumber"])]
)
data class DocumentChunkEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val chunkIndex: Int,
    val pageNumber: Int,
    val sectionTitle: String?,
    val text: String,
    val normalizedText: String,
    val tokenCount: Int,
    val createdAt: Long
)

@Entity(
    tableName = "learning_artifacts",
    indices = [Index(value = ["sourceId"]), Index(value = ["deckId"]), Index(value = ["parentGroupKey"])]
)
data class LearningArtifactEntity(
    @PrimaryKey val id: String,
    val subjectId: String? = null,
    val sourceId: String? = null,
    val deckId: String? = null,
    val type: String,
    val title: String,
    val contentMarkdown: String,
    val versionNumber: Int = 1,
    val parentGroupKey: String,
    val citationsJson: String = "[]",
    val isUserEdited: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "study_notes",
    foreignKeys = [
        ForeignKey(
            entity = SourceDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sourceId"]), Index(value = ["sourceId", "pageNumber"])]
)
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val pageNumber: Int,
    val highlightText: String = "",
    val noteText: String,
    val isBookmarked: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "review_logs",
    indices = [Index(value = ["cardId"]), Index(value = ["deckId"]), Index(value = ["reviewedAt"])]
)
data class ReviewLogEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val deckId: String,
    val rating: String,
    val wasCorrect: Boolean,
    val reviewedAt: Long
)

@Entity(
    tableName = "exam_questions",
    indices = [Index(value = ["deckId"]), Index(value = ["subjectId"]), Index(value = ["sourceId"])]
)
data class ExamQuestionEntity(
    @PrimaryKey val id: String,
    val deckId: String? = null,
    val subjectId: String? = null,
    val sourceId: String? = null,
    val kind: String,
    val prompt: String,
    val optionsJson: String = "[]",
    val correctAnswersJson: String = "[]",
    val explanation: String = "",
    val sourcePage: Int = 1,
    val difficulty: String = "medium",
    val createdAt: Long
)

@Entity(
    tableName = "exam_attempts",
    indices = [Index(value = ["deckId"]), Index(value = ["subjectId"])]
)
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val title: String,
    val deckId: String? = null,
    val subjectId: String? = null,
    val questionIdsJson: String = "[]",
    val userAnswersJson: String = "{}",
    val totalQuestions: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val elapsedSeconds: Long = 0L,
    val durationLimitSeconds: Long = 0L,
    val isCompleted: Boolean = false,
    val weakPagesCsv: String = "",
    val wrongQuestionIdsJson: String = "[]",
    val createdAt: Long,
    val completedAt: Long? = null
)

@Entity(
    tableName = "study_tasks",
    indices = [Index(value = ["subjectId"]), Index(value = ["dueDateMillis"])]
)
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val subjectId: String? = null,
    val deckId: String? = null,
    val title: String,
    val notes: String = "",
    val dueDateMillis: Long? = null,
    val estimatedMinutes: Int = 25,
    val priority: Int = 2,
    val isCompleted: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "tutor_conversations")
data class TutorConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subjectId: String? = null,
    val scopedSourceIdsJson: String = "[]",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "tutor_messages",
    foreignKeys = [
        ForeignKey(
            entity = TutorConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["conversationId"])]
)
data class TutorMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val mode: String,
    val content: String,
    val provenance: String,
    val citationsJson: String = "[]",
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
