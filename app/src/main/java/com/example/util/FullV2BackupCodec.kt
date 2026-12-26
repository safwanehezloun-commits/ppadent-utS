package com.example.util

import com.example.data.local.db.DeckEntity
import com.example.data.local.db.DocumentChunkEntity
import com.example.data.local.db.ExamAttemptEntity
import com.example.data.local.db.ExamQuestionEntity
import com.example.data.local.db.FlashcardEntity
import com.example.data.local.db.LearningArtifactEntity
import com.example.data.local.db.ReviewLogEntity
import com.example.data.local.db.ReviewStateEntity
import com.example.data.local.db.SourceDocumentEntity
import com.example.data.local.db.StudyNoteEntity
import com.example.data.local.db.StudyTaskEntity
import com.example.data.local.db.SubjectEntity
import com.example.data.local.db.TutorConversationEntity
import com.example.data.local.db.TutorMessageEntity
import org.json.JSONArray
import org.json.JSONObject

data class FullV2BackupData(
    val version: Int = 2,
    val subjects: List<SubjectEntity> = emptyList(),
    val decks: List<DeckEntity> = emptyList(),
    val cards: List<FlashcardEntity> = emptyList(),
    val reviews: List<ReviewStateEntity> = emptyList(),
    val sources: List<SourceDocumentEntity> = emptyList(),
    val chunks: List<DocumentChunkEntity> = emptyList(),
    val artifacts: List<LearningArtifactEntity> = emptyList(),
    val notes: List<StudyNoteEntity> = emptyList(),
    val reviewLogs: List<ReviewLogEntity> = emptyList(),
    val questions: List<ExamQuestionEntity> = emptyList(),
    val attempts: List<ExamAttemptEntity> = emptyList(),
    val tasks: List<StudyTaskEntity> = emptyList(),
    val conversations: List<TutorConversationEntity> = emptyList(),
    val messages: List<TutorMessageEntity> = emptyList()
)

object FullV2BackupCodec {
    fun encode(data: FullV2BackupData): String {
        val root = JSONObject()
        root.put("format", "bataqati_full_backup")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("subjects", JSONArray().apply {
            data.subjects.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("description", s.description)
                    put("colorKey", s.colorKey); put("iconKey", s.iconKey)
                    if (s.examDateMillis != null) put("examDateMillis", s.examDateMillis)
                    put("createdAt", s.createdAt); put("updatedAt", s.updatedAt)
                })
            }
        })
        root.put("decks", JSONArray().apply {
            data.decks.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("title", d.title); put("originalFileName", d.originalFileName)
                    put("createdAt", d.createdAt); put("updatedAt", d.updatedAt)
                    put("language", d.language); put("cardCount", d.cardCount)
                    put("generationSettingsJson", d.generationSettingsJson)
                    put("lastOpenedCardIndex", d.lastOpenedCardIndex)
                    put("showSourceReference", d.showSourceReference)
                    if (d.subjectId != null) put("subjectId", d.subjectId)
                })
            }
        })
        root.put("cards", JSONArray().apply {
            data.cards.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("deckId", c.deckId); put("front", c.front); put("back", c.back)
                    put("type", c.type); put("difficulty", c.difficulty); put("sourcePage", c.sourcePage)
                    put("sourceSection", c.sourceSection ?: ""); put("evidence", c.evidence)
                    put("orderIndex", c.orderIndex); put("isFavorite", c.isFavorite)
                    put("isUserEdited", c.isUserEdited); put("createdAt", c.createdAt); put("updatedAt", c.updatedAt)
                })
            }
        })
        root.put("reviews", JSONArray().apply {
            data.reviews.forEach { r ->
                put(JSONObject().apply {
                    put("cardId", r.cardId); put("status", r.status); put("reviewCount", r.reviewCount)
                    if (r.lastReviewedAt != null) put("lastReviewedAt", r.lastReviewedAt)
                    if (r.nextReviewAt != null) put("nextReviewAt", r.nextReviewAt)
                })
            }
        })
        root.put("sources", JSONArray().apply {
            data.sources.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("fileName", s.fileName); put("mimeType", s.mimeType)
                    put("pageCount", s.pageCount); put("fileSize", s.fileSize)
                    put("extractedText", s.extractedText); put("temporaryPath", s.temporaryPath ?: "")
                    put("createdAt", s.createdAt); if (s.subjectId != null) put("subjectId", s.subjectId)
                    put("sha256Hash", s.sha256Hash); put("status", s.status); put("language", s.language)
                    put("lastOpenedAt", s.lastOpenedAt); put("lowTextPagesCsv", s.lowTextPagesCsv)
                })
            }
        })
        root.put("chunks", JSONArray().apply {
            data.chunks.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("sourceId", c.sourceId); put("chunkIndex", c.chunkIndex)
                    put("pageNumber", c.pageNumber); put("sectionTitle", c.sectionTitle ?: "")
                    put("text", c.text); put("normalizedText", c.normalizedText)
                    put("tokenCount", c.tokenCount); put("createdAt", c.createdAt)
                })
            }
        })
        root.put("artifacts", JSONArray().apply {
            data.artifacts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); if (a.subjectId != null) put("subjectId", a.subjectId)
                    if (a.sourceId != null) put("sourceId", a.sourceId)
                    if (a.deckId != null) put("deckId", a.deckId)
                    put("type", a.type); put("title", a.title); put("contentMarkdown", a.contentMarkdown)
                    put("versionNumber", a.versionNumber); put("parentGroupKey", a.parentGroupKey)
                    put("citationsJson", a.citationsJson); put("isUserEdited", a.isUserEdited)
                    put("createdAt", a.createdAt); put("updatedAt", a.updatedAt)
                })
            }
        })
        root.put("notes", JSONArray().apply {
            data.notes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id); put("sourceId", n.sourceId); put("pageNumber", n.pageNumber)
                    put("highlightText", n.highlightText); put("noteText", n.noteText)
                    put("isBookmarked", n.isBookmarked); put("createdAt", n.createdAt); put("updatedAt", n.updatedAt)
                })
            }
        })
        root.put("reviewLogs", JSONArray().apply {
            data.reviewLogs.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("cardId", l.cardId); put("deckId", l.deckId)
                    put("rating", l.rating); put("wasCorrect", l.wasCorrect); put("reviewedAt", l.reviewedAt)
                })
            }
        })
        root.put("questions", JSONArray().apply {
            data.questions.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id); if (q.deckId != null) put("deckId", q.deckId)
                    if (q.subjectId != null) put("subjectId", q.subjectId)
                    if (q.sourceId != null) put("sourceId", q.sourceId)
                    put("kind", q.kind); put("prompt", q.prompt); put("optionsJson", q.optionsJson)
                    put("correctAnswersJson", q.correctAnswersJson); put("explanation", q.explanation)
                    put("sourcePage", q.sourcePage); put("difficulty", q.difficulty); put("createdAt", q.createdAt)
                })
            }
        })
        root.put("attempts", JSONArray().apply {
            data.attempts.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("title", a.title)
                    if (a.deckId != null) put("deckId", a.deckId)
                    if (a.subjectId != null) put("subjectId", a.subjectId)
                    put("questionIdsJson", a.questionIdsJson); put("userAnswersJson", a.userAnswersJson)
                    put("totalQuestions", a.totalQuestions); put("answeredCount", a.answeredCount)
                    put("correctCount", a.correctCount); put("elapsedSeconds", a.elapsedSeconds)
                    put("durationLimitSeconds", a.durationLimitSeconds); put("isCompleted", a.isCompleted)
                    put("weakPagesCsv", a.weakPagesCsv); put("wrongQuestionIdsJson", a.wrongQuestionIdsJson)
                    put("createdAt", a.createdAt); if (a.completedAt != null) put("completedAt", a.completedAt)
                })
            }
        })
        root.put("tasks", JSONArray().apply {
            data.tasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); if (t.subjectId != null) put("subjectId", t.subjectId)
                    if (t.deckId != null) put("deckId", t.deckId)
                    put("title", t.title); put("notes", t.notes)
                    if (t.dueDateMillis != null) put("dueDateMillis", t.dueDateMillis)
                    put("estimatedMinutes", t.estimatedMinutes); put("priority", t.priority)
                    put("isCompleted", t.isCompleted); put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                })
            }
        })
        root.put("conversations", JSONArray().apply {
            data.conversations.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("title", c.title)
                    if (c.subjectId != null) put("subjectId", c.subjectId)
                    put("scopedSourceIdsJson", c.scopedSourceIdsJson)
                    put("createdAt", c.createdAt); put("updatedAt", c.updatedAt)
                })
            }
        })
        root.put("messages", JSONArray().apply {
            data.messages.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("conversationId", m.conversationId); put("role", m.role)
                    put("mode", m.mode); put("content", m.content); put("provenance", m.provenance)
                    put("citationsJson", m.citationsJson); put("createdAt", m.createdAt)
                })
            }
        })
        return root.toString()
    }

    fun decode(json: String): FullV2BackupData {
        val root = JSONObject(json)
        fun <T> readArr(key: String, mapper: (JSONObject) -> T): List<T> {
            val arr = root.optJSONArray(key) ?: return emptyList()
            return List(arr.length()) { i -> mapper(arr.getJSONObject(i)) }
        }
        return FullV2BackupData(
            version = root.optInt("version", 2),
            subjects = readArr("subjects") { o ->
                SubjectEntity(
                    id = o.getString("id"), name = o.optString("name"),
                    description = o.optString("description"), colorKey = o.optString("colorKey", "teal"),
                    iconKey = o.optString("iconKey", "menu_book"),
                    examDateMillis = if (o.has("examDateMillis")) o.optLong("examDateMillis") else null,
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            decks = readArr("decks") { o ->
                DeckEntity(
                    id = o.getString("id"), title = o.optString("title"),
                    originalFileName = o.optString("originalFileName"), createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt"), language = o.optString("language", "ar"),
                    cardCount = o.optInt("cardCount"), generationSettingsJson = o.optString("generationSettingsJson"),
                    lastOpenedCardIndex = o.optInt("lastOpenedCardIndex"),
                    showSourceReference = o.optBoolean("showSourceReference", true),
                    subjectId = o.optString("subjectId").ifBlank { null }
                )
            },
            cards = readArr("cards") { o ->
                FlashcardEntity(
                    id = o.getString("id"), deckId = o.getString("deckId"),
                    front = o.optString("front"), back = o.optString("back"),
                    type = o.optString("type", "direct_qa"), difficulty = o.optString("difficulty", "medium"),
                    sourcePage = o.optInt("sourcePage", 1),
                    sourceSection = o.optString("sourceSection").ifBlank { null },
                    evidence = o.optString("evidence"), orderIndex = o.optInt("orderIndex"),
                    isFavorite = o.optBoolean("isFavorite"), isUserEdited = o.optBoolean("isUserEdited"),
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            reviews = readArr("reviews") { o ->
                ReviewStateEntity(
                    cardId = o.getString("cardId"),
                    lastReviewedAt = if (o.has("lastReviewedAt")) o.optLong("lastReviewedAt") else null,
                    status = o.optString("status", "new"),
                    reviewCount = o.optInt("reviewCount"),
                    nextReviewAt = if (o.has("nextReviewAt")) o.optLong("nextReviewAt") else null
                )
            },
            sources = readArr("sources") { o ->
                SourceDocumentEntity(
                    id = o.getString("id"), fileName = o.optString("fileName"),
                    mimeType = o.optString("mimeType"), pageCount = o.optInt("pageCount", 1),
                    fileSize = o.optLong("fileSize"), extractedText = o.optString("extractedText"),
                    temporaryPath = o.optString("temporaryPath").ifBlank { null },
                    createdAt = o.optLong("createdAt"),
                    subjectId = o.optString("subjectId").ifBlank { null },
                    sha256Hash = o.optString("sha256Hash"), status = o.optString("status", "indexed"),
                    language = o.optString("language", "ar"), lastOpenedAt = o.optLong("lastOpenedAt"),
                    lowTextPagesCsv = o.optString("lowTextPagesCsv")
                )
            },
            chunks = readArr("chunks") { o ->
                DocumentChunkEntity(
                    id = o.getString("id"), sourceId = o.getString("sourceId"),
                    chunkIndex = o.optInt("chunkIndex"), pageNumber = o.optInt("pageNumber", 1),
                    sectionTitle = o.optString("sectionTitle").ifBlank { null },
                    text = o.optString("text"), normalizedText = o.optString("normalizedText"),
                    tokenCount = o.optInt("tokenCount"), createdAt = o.optLong("createdAt")
                )
            },
            artifacts = readArr("artifacts") { o ->
                LearningArtifactEntity(
                    id = o.getString("id"),
                    subjectId = o.optString("subjectId").ifBlank { null },
                    sourceId = o.optString("sourceId").ifBlank { null },
                    deckId = o.optString("deckId").ifBlank { null },
                    type = o.optString("type", "summary"), title = o.optString("title"),
                    contentMarkdown = o.optString("contentMarkdown"),
                    versionNumber = o.optInt("versionNumber", 1),
                    parentGroupKey = o.optString("parentGroupKey"),
                    citationsJson = o.optString("citationsJson", "[]"),
                    isUserEdited = o.optBoolean("isUserEdited"),
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            notes = readArr("notes") { o ->
                StudyNoteEntity(
                    id = o.getString("id"), sourceId = o.getString("sourceId"),
                    pageNumber = o.optInt("pageNumber", 1),
                    highlightText = o.optString("highlightText"), noteText = o.optString("noteText"),
                    isBookmarked = o.optBoolean("isBookmarked"),
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            reviewLogs = readArr("reviewLogs") { o ->
                ReviewLogEntity(
                    id = o.getString("id"), cardId = o.getString("cardId"),
                    deckId = o.optString("deckId"), rating = o.optString("rating"),
                    wasCorrect = o.optBoolean("wasCorrect"), reviewedAt = o.optLong("reviewedAt")
                )
            },
            questions = readArr("questions") { o ->
                ExamQuestionEntity(
                    id = o.getString("id"),
                    deckId = o.optString("deckId").ifBlank { null },
                    subjectId = o.optString("subjectId").ifBlank { null },
                    sourceId = o.optString("sourceId").ifBlank { null },
                    kind = o.optString("kind", "mcq"), prompt = o.optString("prompt"),
                    optionsJson = o.optString("optionsJson", "[]"),
                    correctAnswersJson = o.optString("correctAnswersJson", "[]"),
                    explanation = o.optString("explanation"), sourcePage = o.optInt("sourcePage", 1),
                    difficulty = o.optString("difficulty", "medium"), createdAt = o.optLong("createdAt")
                )
            },
            attempts = readArr("attempts") { o ->
                ExamAttemptEntity(
                    id = o.getString("id"), title = o.optString("title"),
                    deckId = o.optString("deckId").ifBlank { null },
                    subjectId = o.optString("subjectId").ifBlank { null },
                    questionIdsJson = o.optString("questionIdsJson", "[]"),
                    userAnswersJson = o.optString("userAnswersJson", "{}"),
                    totalQuestions = o.optInt("totalQuestions"),
                    answeredCount = o.optInt("answeredCount"),
                    correctCount = o.optInt("correctCount"),
                    elapsedSeconds = o.optLong("elapsedSeconds"),
                    durationLimitSeconds = o.optLong("durationLimitSeconds"),
                    isCompleted = o.optBoolean("isCompleted"),
                    weakPagesCsv = o.optString("weakPagesCsv"),
                    wrongQuestionIdsJson = o.optString("wrongQuestionIdsJson", "[]"),
                    createdAt = o.optLong("createdAt"),
                    completedAt = if (o.has("completedAt")) o.optLong("completedAt") else null
                )
            },
            tasks = readArr("tasks") { o ->
                StudyTaskEntity(
                    id = o.getString("id"),
                    subjectId = o.optString("subjectId").ifBlank { null },
                    deckId = o.optString("deckId").ifBlank { null },
                    title = o.optString("title"), notes = o.optString("notes"),
                    dueDateMillis = if (o.has("dueDateMillis")) o.optLong("dueDateMillis") else null,
                    estimatedMinutes = o.optInt("estimatedMinutes", 25),
                    priority = o.optInt("priority", 2),
                    isCompleted = o.optBoolean("isCompleted"),
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            conversations = readArr("conversations") { o ->
                TutorConversationEntity(
                    id = o.getString("id"), title = o.optString("title"),
                    subjectId = o.optString("subjectId").ifBlank { null },
                    scopedSourceIdsJson = o.optString("scopedSourceIdsJson", "[]"),
                    createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                )
            },
            messages = readArr("messages") { o ->
                TutorMessageEntity(
                    id = o.getString("id"), conversationId = o.getString("conversationId"),
                    role = o.optString("role"), mode = o.optString("mode", "ask"),
                    content = o.optString("content"), provenance = o.optString("provenance", "local_methodic"),
                    citationsJson = o.optString("citationsJson", "[]"), createdAt = o.optLong("createdAt")
                )
            }
        )
    }
}
