package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class SubjectWithCountsRow(
    val id: String,
    val name: String,
    val description: String,
    val colorKey: String,
    val iconKey: String,
    val examDateMillis: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val sourceCount: Int,
    val deckCount: Int,
    val openTaskCount: Int
)

data class SourceWithCountsRow(
    val id: String,
    val subjectId: String?,
    val fileName: String,
    val mimeType: String,
    val pageCount: Int,
    val fileSize: Long,
    val sha256Hash: String,
    val status: String,
    val language: String,
    val lowTextPagesCsv: String,
    val lastOpenedAt: Long,
    val createdAt: Long,
    val chunkCount: Int,
    val noteCount: Int
)

data class ConversationWithCountRow(
    val id: String,
    val title: String,
    val subjectId: String?,
    val scopedSourceIdsJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messageCount: Int
)

@Dao
interface SubjectDao {
    @Query(
        """
        SELECT 
            s.id, s.name, s.description, s.colorKey, s.iconKey, s.examDateMillis, s.createdAt, s.updatedAt,
            (SELECT COUNT(*) FROM source_documents src WHERE src.subjectId = s.id) AS sourceCount,
            (SELECT COUNT(*) FROM decks d WHERE d.subjectId = s.id) AS deckCount,
            (SELECT COUNT(*) FROM study_tasks t WHERE t.subjectId = s.id AND t.isCompleted = 0) AS openTaskCount
        FROM subjects s
        ORDER BY s.updatedAt DESC
        """
    )
    fun observeSubjectsWithCounts(): Flow<List<SubjectWithCountsRow>>

    @Query("SELECT * FROM subjects ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DocumentChunkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<DocumentChunkEntity>)

    @Query("SELECT * FROM document_chunks WHERE sourceId = :sourceId ORDER BY chunkIndex ASC")
    suspend fun getChunksForSource(sourceId: String): List<DocumentChunkEntity>

    @Query("SELECT * FROM document_chunks WHERE sourceId IN (:sourceIds) ORDER BY sourceId, chunkIndex ASC")
    suspend fun getChunksForSources(sourceIds: List<String>): List<DocumentChunkEntity>

    @Query("SELECT * FROM document_chunks ORDER BY sourceId, chunkIndex ASC")
    suspend fun getAllChunksSnapshot(): List<DocumentChunkEntity>

    @Query("DELETE FROM document_chunks WHERE sourceId = :sourceId")
    suspend fun deleteChunksForSource(sourceId: String)
}

@Dao
interface LearningArtifactDao {
    @Query("SELECT * FROM learning_artifacts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LearningArtifactEntity>>

    @Query("SELECT * FROM learning_artifacts WHERE parentGroupKey = :groupKey ORDER BY versionNumber DESC")
    suspend fun getVersionsForGroup(groupKey: String): List<LearningArtifactEntity>

    @Query("SELECT COALESCE(MAX(versionNumber), 0) FROM learning_artifacts WHERE parentGroupKey = :groupKey")
    suspend fun getMaxVersion(groupKey: String): Int

    @Query("SELECT * FROM learning_artifacts ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<LearningArtifactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(artifact: LearningArtifactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(artifacts: List<LearningArtifactEntity>)

    @Query("UPDATE learning_artifacts SET contentMarkdown = :content, isUserEdited = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: String, content: String, updatedAt: Long)

    @Query("DELETE FROM learning_artifacts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface StudyNoteDao {
    @Query("SELECT * FROM study_notes WHERE sourceId = :sourceId ORDER BY pageNumber ASC, createdAt DESC")
    fun observeForSource(sourceId: String): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<StudyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: StudyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<StudyNoteEntity>)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ReviewLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ReviewLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ReviewLogEntity>)

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC")
    fun observeAll(): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC")
    suspend fun getAllSnapshot(): List<ReviewLogEntity>

    @Query("SELECT * FROM review_logs WHERE reviewedAt >= :sinceMillis ORDER BY reviewedAt ASC")
    suspend fun getSince(sinceMillis: Long): List<ReviewLogEntity>
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exam_questions ORDER BY createdAt DESC")
    fun observeQuestions(): Flow<List<ExamQuestionEntity>>

    @Query("SELECT * FROM exam_questions WHERE deckId = :deckId ORDER BY createdAt ASC")
    suspend fun getQuestionsForDeck(deckId: String): List<ExamQuestionEntity>

    @Query("SELECT * FROM exam_questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<ExamQuestionEntity>

    @Query("SELECT * FROM exam_questions")
    suspend fun getAllQuestionsSnapshot(): List<ExamQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<ExamQuestionEntity>)

    @Query("SELECT * FROM exam_attempts ORDER BY createdAt DESC")
    fun observeAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE isCompleted = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestIncompleteAttempt(): ExamAttemptEntity?

    @Query("SELECT * FROM exam_attempts ORDER BY createdAt DESC")
    suspend fun getAllAttemptsSnapshot(): List<ExamAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: ExamAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempts(attempts: List<ExamAttemptEntity>)

    @Query("DELETE FROM exam_attempts WHERE id = :id")
    suspend fun deleteAttempt(id: String)
}

@Dao
interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks ORDER BY isCompleted ASC, priority DESC, COALESCE(dueDateMillis, 9999999999999) ASC")
    fun observeAll(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<StudyTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: StudyTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<StudyTaskEntity>)

    @Update
    suspend fun update(task: StudyTaskEntity)

    @Query("UPDATE study_tasks SET isCompleted = :completed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCompleted(id: String, completed: Boolean, updatedAt: Long)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TutorDao {
    @Query(
        """
        SELECT 
            c.id, c.title, c.subjectId, c.scopedSourceIdsJson, c.createdAt, c.updatedAt,
            (SELECT COUNT(*) FROM tutor_messages m WHERE m.conversationId = c.id) AS messageCount
        FROM tutor_conversations c
        ORDER BY c.updatedAt DESC
        """
    )
    fun observeConversations(): Flow<List<ConversationWithCountRow>>

    @Query("SELECT * FROM tutor_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<TutorMessageEntity>>

    @Query("SELECT * FROM tutor_conversations ORDER BY updatedAt DESC")
    suspend fun getAllConversationsSnapshot(): List<TutorConversationEntity>

    @Query("SELECT * FROM tutor_messages ORDER BY createdAt ASC")
    suspend fun getAllMessagesSnapshot(): List<TutorMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: TutorConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(conversations: List<TutorConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: TutorMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<TutorMessageEntity>)

    @Query("UPDATE tutor_conversations SET scopedSourceIdsJson = :scopedJson, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateScopedSources(id: String, scopedJson: String, updatedAt: Long)

    @Query("DELETE FROM tutor_conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)
}
