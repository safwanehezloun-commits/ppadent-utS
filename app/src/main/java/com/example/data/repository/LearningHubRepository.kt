package com.example.data.repository

import com.example.data.local.db.ConversationWithCountRow
import com.example.data.local.db.DocumentChunkDao
import com.example.data.local.db.DocumentChunkEntity
import com.example.data.local.db.ExamAttemptEntity
import com.example.data.local.db.ExamDao
import com.example.data.local.db.ExamQuestionEntity
import com.example.data.local.db.LearningArtifactDao
import com.example.data.local.db.LearningArtifactEntity
import com.example.data.local.db.ReviewLogDao
import com.example.data.local.db.ReviewLogEntity
import com.example.data.local.db.SourceDocumentDao
import com.example.data.local.db.SourceDocumentEntity
import com.example.data.local.db.SourceWithCountsRow
import com.example.data.local.db.StudyNoteDao
import com.example.data.local.db.StudyNoteEntity
import com.example.data.local.db.StudyTaskDao
import com.example.data.local.db.StudyTaskEntity
import com.example.data.local.db.SubjectDao
import com.example.data.local.db.SubjectEntity
import com.example.data.local.db.SubjectWithCountsRow
import com.example.data.local.db.TutorConversationEntity
import com.example.data.local.db.TutorDao
import com.example.data.local.db.TutorMessageEntity
import com.example.domain.model.ArtifactItem
import com.example.domain.model.ArtifactType
import com.example.domain.model.CitationRef
import com.example.domain.model.Difficulty
import com.example.domain.model.ExamAttemptSummary
import com.example.domain.model.ExamQuestionItem
import com.example.domain.model.IndexedSourceSummary
import com.example.domain.model.NoteItem
import com.example.domain.model.ProvenanceBadge
import com.example.domain.model.QuestionKind
import com.example.domain.model.SourceStatus
import com.example.domain.model.StudyTaskItem
import com.example.domain.model.SubjectSummary
import com.example.domain.model.TutorActionMode
import com.example.domain.model.TutorConversationSummary
import com.example.domain.model.TutorMessageItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LearningHubRepository(
    private val subjectDao: SubjectDao,
    private val sourceDocumentDao: SourceDocumentDao,
    private val chunkDao: DocumentChunkDao,
    private val artifactDao: LearningArtifactDao,
    private val noteDao: StudyNoteDao,
    private val reviewLogDao: ReviewLogDao,
    private val examDao: ExamDao,
    private val studyTaskDao: StudyTaskDao,
    private val tutorDao: TutorDao
) {
    // ---- Subjects ----
    fun observeSubjects(): Flow<List<SubjectSummary>> =
        subjectDao.observeSubjectsWithCounts().map { rows -> rows.map { it.toDomain() } }

    suspend fun getAllSubjectsSnapshot(): List<SubjectEntity> = subjectDao.getAllSnapshot()

    suspend fun saveSubject(
        id: String? = null,
        name: String,
        description: String = "",
        colorKey: String = "teal",
        iconKey: String = "menu_book",
        examDateMillis: Long? = null
    ): String {
        val now = System.currentTimeMillis()
        val finalId = id ?: UUID.randomUUID().toString()
        val existing = subjectDao.getAllSnapshot().firstOrNull { it.id == finalId }
        subjectDao.upsert(
            SubjectEntity(
                id = finalId,
                name = name.trim(),
                description = description.trim(),
                colorKey = colorKey,
                iconKey = iconKey,
                examDateMillis = examDateMillis,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        return finalId
    }

    suspend fun deleteSubject(id: String) = subjectDao.deleteById(id)

    // ---- Indexed Sources & Chunks ----
    fun observeSources(): Flow<List<IndexedSourceSummary>> =
        sourceDocumentDao.observeSourcesWithCounts().map { rows -> rows.map { it.toDomain() } }

    suspend fun findSourceByHash(hash: String): SourceDocumentEntity? =
        if (hash.isBlank()) null else sourceDocumentDao.findByHash(hash)

    suspend fun getSourceById(id: String): SourceDocumentEntity? =
        sourceDocumentDao.getSourceById(id)

    suspend fun getAllSourcesSnapshot(): List<SourceDocumentEntity> =
        sourceDocumentDao.getAllSourcesSnapshot()

    suspend fun getAllChunksSnapshot(): List<DocumentChunkEntity> =
        chunkDao.getAllChunksSnapshot()

    suspend fun getChunksForSource(sourceId: String): List<DocumentChunkEntity> =
        chunkDao.getChunksForSource(sourceId)

    suspend fun getChunksForSources(sourceIds: List<String>): List<DocumentChunkEntity> =
        if (sourceIds.isEmpty()) emptyList() else chunkDao.getChunksForSources(sourceIds)

    suspend fun saveIndexedSource(
        doc: SourceDocumentEntity,
        chunks: List<DocumentChunkEntity>
    ) {
        sourceDocumentDao.insertSource(doc)
        chunkDao.deleteChunksForSource(doc.id)
        if (chunks.isNotEmpty()) chunkDao.insertChunks(chunks)
        sourceDocumentDao.updateStatus(
            doc.id,
            if (doc.lowTextPagesCsv.isNotBlank() && chunks.isEmpty()) SourceStatus.LOW_TEXT.key else SourceStatus.INDEXED.key
        )
    }

    suspend fun assignSourceSubject(sourceId: String, subjectId: String?) =
        sourceDocumentDao.updateSubject(sourceId, subjectId)

    suspend fun markSourceOpened(sourceId: String) =
        sourceDocumentDao.markOpened(sourceId, System.currentTimeMillis())

    suspend fun deleteSource(sourceId: String) =
        sourceDocumentDao.deleteSourceById(sourceId)

    // ---- Notes & Highlights ----
    fun observeNotesForSource(sourceId: String): Flow<List<NoteItem>> =
        noteDao.observeForSource(sourceId).map { list -> list.map { it.toDomain() } }

    suspend fun getAllNotesSnapshot(): List<StudyNoteEntity> = noteDao.getAllSnapshot()

    suspend fun saveNote(
        id: String? = null,
        sourceId: String,
        pageNumber: Int,
        highlightText: String = "",
        noteText: String,
        isBookmarked: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val finalId = id ?: UUID.randomUUID().toString()
        noteDao.upsert(
            StudyNoteEntity(
                id = finalId,
                sourceId = sourceId,
                pageNumber = pageNumber.coerceAtLeast(1),
                highlightText = highlightText.trim(),
                noteText = noteText.trim(),
                isBookmarked = isBookmarked,
                createdAt = now,
                updatedAt = now
            )
        )
        return finalId
    }

    suspend fun deleteNote(id: String) = noteDao.deleteById(id)

    // ---- Learning Artifacts (Versioned) ----
    fun observeArtifacts(): Flow<List<ArtifactItem>> =
        artifactDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun getAllArtifactsSnapshot(): List<LearningArtifactEntity> = artifactDao.getAllSnapshot()

    suspend fun saveNewArtifactVersion(
        subjectId: String?,
        sourceId: String?,
        deckId: String?,
        type: ArtifactType,
        title: String,
        contentMarkdown: String,
        citations: List<CitationRef>
    ): String {
        val now = System.currentTimeMillis()
        val groupKey = "${type.key}:${sourceId ?: deckId ?: subjectId ?: "global"}"
        val nextVersion = artifactDao.getMaxVersion(groupKey) + 1
        val id = UUID.randomUUID().toString()
        artifactDao.upsert(
            LearningArtifactEntity(
                id = id,
                subjectId = subjectId,
                sourceId = sourceId,
                deckId = deckId,
                type = type.key,
                title = title.trim().ifEmpty { type.titleAr },
                contentMarkdown = contentMarkdown,
                versionNumber = nextVersion,
                parentGroupKey = groupKey,
                citationsJson = encodeCitations(citations),
                isUserEdited = false,
                createdAt = now,
                updatedAt = now
            )
        )
        return id
    }

    suspend fun updateArtifactContent(id: String, newContent: String) {
        artifactDao.updateContent(id, newContent, System.currentTimeMillis())
    }

    suspend fun deleteArtifact(id: String) = artifactDao.deleteById(id)

    // ---- Review Logs ----
    fun observeReviewLogs(): Flow<List<ReviewLogEntity>> = reviewLogDao.observeAll()
    suspend fun getAllReviewLogsSnapshot(): List<ReviewLogEntity> = reviewLogDao.getAllSnapshot()

    // ---- Exams & Question Bank ----
    fun observeExamQuestions(): Flow<List<ExamQuestionItem>> =
        examDao.observeQuestions().map { rows -> rows.map { it.toDomain() } }

    fun observeExamAttempts(): Flow<List<ExamAttemptSummary>> =
        examDao.observeAttempts().map { rows -> rows.map { it.toDomain() } }

    suspend fun getAllQuestionsSnapshot(): List<ExamQuestionEntity> = examDao.getAllQuestionsSnapshot()
    suspend fun getAllAttemptsSnapshot(): List<ExamAttemptEntity> = examDao.getAllAttemptsSnapshot()

    suspend fun saveExamQuestions(questions: List<ExamQuestionEntity>) {
        if (questions.isNotEmpty()) examDao.insertQuestions(questions)
    }

    suspend fun getQuestionsByIds(ids: List<String>): List<ExamQuestionItem> {
        if (ids.isEmpty()) return emptyList()
        val byId = examDao.getQuestionsByIds(ids).associateBy { it.id }
        return ids.mapNotNull { byId[it]?.toDomain() }
    }

    suspend fun upsertExamAttempt(attempt: ExamAttemptEntity) = examDao.upsertAttempt(attempt)
    suspend fun getLatestIncompleteAttempt(): ExamAttemptEntity? = examDao.getLatestIncompleteAttempt()
    suspend fun deleteExamAttempt(id: String) = examDao.deleteAttempt(id)

    // ---- Study Planner Tasks ----
    fun observeTasks(): Flow<List<StudyTaskItem>> =
        studyTaskDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun getAllTasksSnapshot(): List<StudyTaskEntity> = studyTaskDao.getAllSnapshot()

    suspend fun saveTask(
        id: String? = null,
        subjectId: String?,
        deckId: String? = null,
        title: String,
        notes: String = "",
        dueDateMillis: Long? = null,
        estimatedMinutes: Int = 25,
        priority: Int = 2,
        isCompleted: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val finalId = id ?: UUID.randomUUID().toString()
        studyTaskDao.upsert(
            StudyTaskEntity(
                id = finalId,
                subjectId = subjectId,
                deckId = deckId,
                title = title.trim(),
                notes = notes.trim(),
                dueDateMillis = dueDateMillis,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 360),
                priority = priority.coerceIn(1, 3),
                isCompleted = isCompleted,
                createdAt = now,
                updatedAt = now
            )
        )
        return finalId
    }

    suspend fun setTaskCompleted(id: String, completed: Boolean) =
        studyTaskDao.setCompleted(id, completed, System.currentTimeMillis())

    suspend fun deleteTask(id: String) = studyTaskDao.deleteById(id)

    // ---- Grounded Tutor Conversations ----
    fun observeConversations(): Flow<List<TutorConversationSummary>> =
        tutorDao.observeConversations().map { rows -> rows.map { it.toDomain() } }

    fun observeMessages(conversationId: String): Flow<List<TutorMessageItem>> =
        tutorDao.observeMessages(conversationId).map { rows -> rows.map { it.toDomain() } }

    suspend fun getAllConversationsSnapshot(): List<TutorConversationEntity> = tutorDao.getAllConversationsSnapshot()
    suspend fun getAllMessagesSnapshot(): List<TutorMessageEntity> = tutorDao.getAllMessagesSnapshot()

    suspend fun createConversation(
        title: String,
        subjectId: String?,
        scopedSourceIds: List<String>
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        tutorDao.upsertConversation(
            TutorConversationEntity(
                id = id,
                title = title.trim().ifEmpty { "جلسة مذاكرة" },
                subjectId = subjectId,
                scopedSourceIdsJson = JSONArray(scopedSourceIds).toString(),
                createdAt = now,
                updatedAt = now
            )
        )
        return id
    }

    suspend fun updateConversationSources(conversationId: String, sourceIds: List<String>) {
        tutorDao.updateScopedSources(
            conversationId,
            JSONArray(sourceIds).toString(),
            System.currentTimeMillis()
        )
    }

    suspend fun addTutorMessage(
        conversationId: String,
        role: String,
        mode: TutorActionMode,
        content: String,
        provenance: ProvenanceBadge,
        citations: List<CitationRef> = emptyList()
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        tutorDao.insertMessage(
            TutorMessageEntity(
                id = id,
                conversationId = conversationId,
                role = role,
                mode = mode.key,
                content = content,
                provenance = provenance.key,
                citationsJson = encodeCitations(citations),
                createdAt = now
            )
        )
        return id
    }

    suspend fun deleteConversation(id: String) = tutorDao.deleteConversation(id)

    // ---- Restore Helpers for Full v2 Backup ----
    suspend fun restoreV2Collections(
        subjects: List<SubjectEntity>,
        sources: List<SourceDocumentEntity>,
        chunks: List<DocumentChunkEntity>,
        artifacts: List<LearningArtifactEntity>,
        notes: List<StudyNoteEntity>,
        reviewLogs: List<ReviewLogEntity>,
        questions: List<ExamQuestionEntity>,
        attempts: List<ExamAttemptEntity>,
        tasks: List<StudyTaskEntity>,
        conversations: List<TutorConversationEntity>,
        messages: List<TutorMessageEntity>
    ) {
        if (subjects.isNotEmpty()) subjectDao.insertAll(subjects)
        if (sources.isNotEmpty()) sourceDocumentDao.insertSources(sources)
        if (chunks.isNotEmpty()) chunkDao.insertChunks(chunks)
        if (artifacts.isNotEmpty()) artifactDao.insertAll(artifacts)
        if (notes.isNotEmpty()) noteDao.insertAll(notes)
        if (reviewLogs.isNotEmpty()) reviewLogDao.insertAll(reviewLogs)
        if (questions.isNotEmpty()) examDao.insertQuestions(questions)
        if (attempts.isNotEmpty()) examDao.insertAttempts(attempts)
        if (tasks.isNotEmpty()) studyTaskDao.insertAll(tasks)
        if (conversations.isNotEmpty()) tutorDao.insertConversations(conversations)
        if (messages.isNotEmpty()) tutorDao.insertMessages(messages)
    }

    // ---- Mappers & JSON Codecs ----
    private fun SubjectWithCountsRow.toDomain() = SubjectSummary(
        id = id,
        name = name,
        description = description,
        colorKey = colorKey,
        iconKey = iconKey,
        examDateMillis = examDateMillis,
        sourceCount = sourceCount,
        deckCount = deckCount,
        openTaskCount = openTaskCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun SourceWithCountsRow.toDomain() = IndexedSourceSummary(
        id = id,
        subjectId = subjectId,
        fileName = fileName,
        mimeType = mimeType,
        pageCount = pageCount,
        fileSize = fileSize,
        sha256Hash = sha256Hash,
        status = SourceStatus.fromKey(status),
        language = language,
        chunkCount = chunkCount,
        noteCount = noteCount,
        lowTextPages = lowTextPagesCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
        lastOpenedAt = lastOpenedAt,
        createdAt = createdAt
    )

    private fun LearningArtifactEntity.toDomain() = ArtifactItem(
        id = id,
        subjectId = subjectId,
        sourceId = sourceId,
        deckId = deckId,
        type = ArtifactType.fromKey(type),
        title = title,
        contentMarkdown = contentMarkdown,
        versionNumber = versionNumber,
        parentGroupKey = parentGroupKey,
        citations = decodeCitations(citationsJson),
        isUserEdited = isUserEdited,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun StudyNoteEntity.toDomain() = NoteItem(
        id = id,
        sourceId = sourceId,
        pageNumber = pageNumber,
        highlightText = highlightText,
        noteText = noteText,
        isBookmarked = isBookmarked,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ExamQuestionEntity.toDomain() = ExamQuestionItem(
        id = id,
        deckId = deckId,
        subjectId = subjectId,
        sourceId = sourceId,
        kind = QuestionKind.fromKey(kind),
        prompt = prompt,
        options = decodeStringList(optionsJson),
        correctAnswers = decodeStringList(correctAnswersJson),
        explanation = explanation,
        sourcePage = sourcePage,
        difficulty = Difficulty.fromKey(difficulty),
        createdAt = createdAt
    )

    private fun ExamAttemptEntity.toDomain() = ExamAttemptSummary(
        id = id,
        title = title,
        deckId = deckId,
        subjectId = subjectId,
        totalQuestions = totalQuestions,
        answeredCount = answeredCount,
        correctCount = correctCount,
        elapsedSeconds = elapsedSeconds,
        durationLimitSeconds = durationLimitSeconds,
        isCompleted = isCompleted,
        weakPages = weakPagesCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
        wrongQuestionIds = decodeStringList(wrongQuestionIdsJson),
        createdAt = createdAt,
        completedAt = completedAt
    )

    private fun StudyTaskEntity.toDomain() = StudyTaskItem(
        id = id,
        subjectId = subjectId,
        deckId = deckId,
        title = title,
        notes = notes,
        dueDateMillis = dueDateMillis,
        estimatedMinutes = estimatedMinutes,
        priority = priority,
        isCompleted = isCompleted,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ConversationWithCountRow.toDomain() = TutorConversationSummary(
        id = id,
        title = title,
        subjectId = subjectId,
        scopedSourceIds = decodeStringList(scopedSourceIdsJson),
        messageCount = messageCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun TutorMessageEntity.toDomain() = TutorMessageItem(
        id = id,
        conversationId = conversationId,
        role = role,
        mode = TutorActionMode.fromKey(mode),
        content = content,
        provenance = ProvenanceBadge.fromKey(provenance),
        citations = decodeCitations(citationsJson),
        createdAt = createdAt
    )

    companion object {
        fun encodeCitations(citations: List<CitationRef>): String {
            val arr = JSONArray()
            for (c in citations) {
                arr.put(
                    JSONObject()
                        .put("sourceId", c.sourceId)
                        .put("sourceName", c.sourceName)
                        .put("pageNumber", c.pageNumber)
                        .put("sectionTitle", c.sectionTitle ?: "")
                        .put("excerpt", c.excerpt)
                        .put("score", c.score.toDouble())
                )
            }
            return arr.toString()
        }

        fun decodeCitations(json: String): List<CitationRef> = runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CitationRef(
                            sourceId = obj.optString("sourceId"),
                            sourceName = obj.optString("sourceName"),
                            pageNumber = obj.optInt("pageNumber", 1),
                            sectionTitle = obj.optString("sectionTitle").ifBlank { null },
                            excerpt = obj.optString("excerpt"),
                            score = obj.optDouble("score", 0.0).toFloat()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        fun decodeStringList(json: String): List<String> = runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx -> arr.optString(idx) }
        }.getOrDefault(emptyList())
    }
}
