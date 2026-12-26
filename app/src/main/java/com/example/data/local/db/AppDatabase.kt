package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubjectEntity::class,
        DeckEntity::class,
        FlashcardEntity::class,
        ReviewStateEntity::class,
        SourceDocumentEntity::class,
        DocumentChunkEntity::class,
        LearningArtifactEntity::class,
        StudyNoteEntity::class,
        ReviewLogEntity::class,
        ExamQuestionEntity::class,
        ExamAttemptEntity::class,
        StudyTaskEntity::class,
        TutorConversationEntity::class,
        TutorMessageEntity::class,
        GenerationJobEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun deckDao(): DeckDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun sourceDocumentDao(): SourceDocumentDao
    abstract fun documentChunkDao(): DocumentChunkDao
    abstract fun learningArtifactDao(): LearningArtifactDao
    abstract fun studyNoteDao(): StudyNoteDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun examDao(): ExamDao
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun tutorDao(): TutorDao
    abstract fun generationJobDao(): GenerationJobDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add new columns to existing v1 tables (safe non-destructive upgrades)
                db.execSQL("ALTER TABLE decks ADD COLUMN subjectId TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_decks_subjectId ON decks(subjectId)")

                db.execSQL("ALTER TABLE flashcards ADD COLUMN isUserEdited INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE source_documents ADD COLUMN subjectId TEXT")
                db.execSQL("ALTER TABLE source_documents ADD COLUMN sha256Hash TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE source_documents ADD COLUMN status TEXT NOT NULL DEFAULT 'ready'")
                db.execSQL("ALTER TABLE source_documents ADD COLUMN language TEXT NOT NULL DEFAULT 'ar'")
                db.execSQL("ALTER TABLE source_documents ADD COLUMN lastOpenedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE source_documents ADD COLUMN lowTextPagesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_source_documents_subjectId ON source_documents(subjectId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_source_documents_sha256Hash ON source_documents(sha256Hash)")

                // 2. Create new v2 tables
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subjects (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        colorKey TEXT NOT NULL DEFAULT 'teal',
                        iconKey TEXT NOT NULL DEFAULT 'menu_book',
                        examDateMillis INTEGER,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS document_chunks (
                        id TEXT NOT NULL PRIMARY KEY,
                        sourceId TEXT NOT NULL,
                        chunkIndex INTEGER NOT NULL,
                        pageNumber INTEGER NOT NULL,
                        sectionTitle TEXT,
                        text TEXT NOT NULL,
                        normalizedText TEXT NOT NULL,
                        tokenCount INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(sourceId) REFERENCES source_documents(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_document_chunks_sourceId ON document_chunks(sourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_document_chunks_sourceId_pageNumber ON document_chunks(sourceId, pageNumber)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS learning_artifacts (
                        id TEXT NOT NULL PRIMARY KEY,
                        subjectId TEXT,
                        sourceId TEXT,
                        deckId TEXT,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        contentMarkdown TEXT NOT NULL,
                        versionNumber INTEGER NOT NULL DEFAULT 1,
                        parentGroupKey TEXT NOT NULL,
                        citationsJson TEXT NOT NULL DEFAULT '[]',
                        isUserEdited INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_artifacts_sourceId ON learning_artifacts(sourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_artifacts_deckId ON learning_artifacts(deckId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_artifacts_parentGroupKey ON learning_artifacts(parentGroupKey)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        sourceId TEXT NOT NULL,
                        pageNumber INTEGER NOT NULL,
                        highlightText TEXT NOT NULL DEFAULT '',
                        noteText TEXT NOT NULL,
                        isBookmarked INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(sourceId) REFERENCES source_documents(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_notes_sourceId ON study_notes(sourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_notes_sourceId_pageNumber ON study_notes(sourceId, pageNumber)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS review_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        cardId TEXT NOT NULL,
                        deckId TEXT NOT NULL,
                        rating TEXT NOT NULL,
                        wasCorrect INTEGER NOT NULL,
                        reviewedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_cardId ON review_logs(cardId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_deckId ON review_logs(deckId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_review_logs_reviewedAt ON review_logs(reviewedAt)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_questions (
                        id TEXT NOT NULL PRIMARY KEY,
                        deckId TEXT,
                        subjectId TEXT,
                        sourceId TEXT,
                        kind TEXT NOT NULL,
                        prompt TEXT NOT NULL,
                        optionsJson TEXT NOT NULL DEFAULT '[]',
                        correctAnswersJson TEXT NOT NULL DEFAULT '[]',
                        explanation TEXT NOT NULL DEFAULT '',
                        sourcePage INTEGER NOT NULL DEFAULT 1,
                        difficulty TEXT NOT NULL DEFAULT 'medium',
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_deckId ON exam_questions(deckId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_subjectId ON exam_questions(subjectId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_questions_sourceId ON exam_questions(sourceId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_attempts (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        deckId TEXT,
                        subjectId TEXT,
                        questionIdsJson TEXT NOT NULL DEFAULT '[]',
                        userAnswersJson TEXT NOT NULL DEFAULT '{}',
                        totalQuestions INTEGER NOT NULL,
                        answeredCount INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        elapsedSeconds INTEGER NOT NULL DEFAULT 0,
                        durationLimitSeconds INTEGER NOT NULL DEFAULT 0,
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        weakPagesCsv TEXT NOT NULL DEFAULT '',
                        wrongQuestionIdsJson TEXT NOT NULL DEFAULT '[]',
                        createdAt INTEGER NOT NULL,
                        completedAt INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_attempts_deckId ON exam_attempts(deckId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_attempts_subjectId ON exam_attempts(subjectId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        subjectId TEXT,
                        deckId TEXT,
                        title TEXT NOT NULL,
                        notes TEXT NOT NULL DEFAULT '',
                        dueDateMillis INTEGER,
                        estimatedMinutes INTEGER NOT NULL DEFAULT 25,
                        priority INTEGER NOT NULL DEFAULT 2,
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_tasks_subjectId ON study_tasks(subjectId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_tasks_dueDateMillis ON study_tasks(dueDateMillis)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tutor_conversations (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        subjectId TEXT,
                        scopedSourceIdsJson TEXT NOT NULL DEFAULT '[]',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tutor_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        conversationId TEXT NOT NULL,
                        role TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        content TEXT NOT NULL,
                        provenance TEXT NOT NULL,
                        citationsJson TEXT NOT NULL DEFAULT '[]',
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(conversationId) REFERENCES tutor_conversations(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tutor_messages_conversationId ON tutor_messages(conversationId)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bataqati_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
