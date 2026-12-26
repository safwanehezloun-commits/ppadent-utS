package com.example

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiOrchestrator
import com.example.ai.GroundedTutorEngine
import com.example.ai.MathStepSolver
import com.example.data.local.db.AppDatabase
import com.example.data.local.db.DocumentChunkEntity
import com.example.data.local.db.ReviewLogEntity
import com.example.domain.model.ArtifactType
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.DeckSummary
import com.example.domain.model.Difficulty
import com.example.domain.model.ExamAttemptSummary
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.ProvenanceBadge
import com.example.domain.model.QuestionKind
import com.example.domain.model.RecallStatus
import com.example.domain.model.ResourceProfile
import com.example.domain.model.SourcePage
import com.example.domain.model.TutorActionMode
import com.example.pipeline.ExamEngine
import com.example.pipeline.LearningStudioGenerator
import com.example.pipeline.LocalRagEngine
import com.example.util.AnalyticsCalculator
import com.example.util.EncryptedBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LearningHubV2Test {

    @Test
    fun migration1To2_preservesLegacyDataAndCreatesV2Tables() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create legacy v1 schema manually
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE decks (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, originalFileName TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, language TEXT NOT NULL, cardCount INTEGER NOT NULL, generationSettingsJson TEXT NOT NULL, lastOpenedCardIndex INTEGER NOT NULL DEFAULT 0, showSourceReference INTEGER NOT NULL DEFAULT 1)")
                    db.execSQL("CREATE TABLE flashcards (id TEXT NOT NULL PRIMARY KEY, deckId TEXT NOT NULL, front TEXT NOT NULL, back TEXT NOT NULL, type TEXT NOT NULL, difficulty TEXT NOT NULL, sourcePage INTEGER NOT NULL, sourceSection TEXT, evidence TEXT NOT NULL, orderIndex INTEGER NOT NULL, isFavorite INTEGER NOT NULL DEFAULT 0, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE review_states (cardId TEXT NOT NULL PRIMARY KEY, lastReviewedAt INTEGER, status TEXT NOT NULL DEFAULT 'new', reviewCount INTEGER NOT NULL DEFAULT 0, nextReviewAt INTEGER)")
                    db.execSQL("CREATE TABLE source_documents (id TEXT NOT NULL PRIMARY KEY, fileName TEXT NOT NULL, mimeType TEXT NOT NULL, pageCount INTEGER NOT NULL, fileSize INTEGER NOT NULL, extractedText TEXT NOT NULL, temporaryPath TEXT, createdAt INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE generation_jobs (id TEXT NOT NULL PRIMARY KEY, sourceId TEXT NOT NULL, fileName TEXT NOT NULL, status TEXT NOT NULL, currentStage TEXT NOT NULL, progressPercent INTEGER NOT NULL, completedChunks INTEGER NOT NULL, totalChunks INTEGER NOT NULL, cancellationState TEXT NOT NULL, errorCode TEXT, checkpointJson TEXT, optionsJson TEXT, updatedAt INTEGER NOT NULL)")

                    db.execSQL("INSERT INTO decks VALUES ('d1','الفيزياء','phy.pdf',100,200,'ar',1,'{}',0,1)")
                    db.execSQL("INSERT INTO flashcards VALUES ('c1','d1','ما هو قانون نيوتن؟','F=m*a','law_formula','medium',1,'القوى','F=m*a',0,1,100,200)")
                    db.execSQL("INSERT INTO review_states VALUES ('c1',150,'known',2,500)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        AppDatabase.MIGRATION_1_2.migrate(db)

        // Verify legacy row preserved with default new column values
        val deckCursor = db.query("SELECT id, title, subjectId FROM decks WHERE id = 'd1'")
        assertTrue(deckCursor.moveToFirst())
        assertEquals("الفيزياء", deckCursor.getString(1))
        assertTrue(deckCursor.isNull(2))
        deckCursor.close()

        val cardCursor = db.query("SELECT id, front, isUserEdited FROM flashcards WHERE id = 'c1'")
        assertTrue(cardCursor.moveToFirst())
        assertEquals(0, cardCursor.getInt(2))
        cardCursor.close()

        // Verify all new v2 tables exist and are queryable
        val expectedTables = listOf(
            "subjects", "document_chunks", "learning_artifacts", "study_notes",
            "review_logs", "exam_questions", "exam_attempts", "study_tasks",
            "tutor_conversations", "tutor_messages"
        )
        for (tbl in expectedTables) {
            val c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$tbl'")
            assertTrue("Missing table $tbl after MIGRATION_1_2", c.moveToFirst())
            c.close()
        }

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun ragEngine_normalizesArabicAndRetrievesRelevantCitations() {
        val norm1 = LocalRagEngine.normalizeForSearch("الأهمّيةُ الكبرى للذاكرةِ")
        val norm2 = LocalRagEngine.normalizeForSearch("الاهميه الكبري للذاكره")
        assertEquals(norm1, norm2)

        val h1 = LocalRagEngine.sha256Hex("hello bataqati")
        val h2 = LocalRagEngine.sha256Hex("hello bataqati")
        val h3 = LocalRagEngine.sha256Hex("different content")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)

        val doc = ExtractedDocument(
            id = "src1",
            fileName = "bio.pdf",
            mimeType = "application/pdf",
            formatLabel = "PDF",
            fileSizeBytes = 2000L,
            pages = listOf(
                SourcePage(1, "الميتوكوندريا هي مصنع الطاقة في الخلية وتنتج جزيئات ATP اللازمة للعمليات الحيوية.", "تركيب الخلية"),
                SourcePage(2, "الحمض النووي DNA يحمل الصفات الوراثية داخل نواة الخلية.", "الوراثة")
            ),
            detectedSections = listOf("تركيب الخلية", "الوراثة"),
            lowTextPageNumbers = emptyList(),
            detectedLanguage = "ar"
        )
        val chunks = LocalRagEngine.chunkDocument(doc)
        assertTrue(chunks.isNotEmpty())
        val hits = LocalRagEngine.retrieve("ما وظيفة الميتوكوندريا؟", chunks, mapOf("src1" to "bio.pdf"))
        assertTrue(hits.isNotEmpty())
        assertEquals(1, hits.first().pageNumber)
    }

    @Test
    fun encryptedBackup_roundtripWorksAndRejectsWrongPasswordOrTampering() {
        val secret = """{"title":"مجموعة سرية","cards":42}"""
        val encrypted = EncryptedBackupManager.encrypt(secret, "StrongPass#2026")
        assertTrue(EncryptedBackupManager.isEncryptedBackup(encrypted))

        val decrypted = EncryptedBackupManager.decrypt(encrypted, "StrongPass#2026")
        assertEquals(secret, decrypted)

        // Wrong password must fail
        var wrongFailed = false
        try {
            EncryptedBackupManager.decrypt(encrypted, "WrongPass#1234")
        } catch (_: Exception) {
            wrongFailed = true
        }
        assertTrue(wrongFailed)

        // Tampered ciphertext must fail GCM authentication
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        var tamperFailed = false
        try {
            EncryptedBackupManager.decrypt(tampered, "StrongPass#2026")
        } catch (_: Exception) {
            tamperFailed = true
        }
        assertTrue(tamperFailed)
    }

    @Test
    fun mathStepSolver_solvesLinearQuadraticArithmeticAndPhysics() {
        val linear = MathStepSolver.trySolve("2x + 6 = 14")
        assertNotNull(linear)
        assertEquals("x = 4", linear!!.finalAnswer)

        val quad = MathStepSolver.trySolve("x^2 - 5x + 6 = 0")
        assertNotNull(quad)
        assertTrue(quad!!.finalAnswer.contains("3") && quad.finalAnswer.contains("2"))

        val arith = MathStepSolver.trySolve("(12 + 8) * 3")
        assertNotNull(arith)
        assertEquals("60", arith!!.finalAnswer)

        val physics = MathStepSolver.trySolve("m=5 a=10")
        assertNotNull(physics)
        assertEquals("F = 50 N", physics!!.finalAnswer)
    }

    @Test
    fun groundedTutor_strictlyIsolatesSourcesAndFlagsInsufficientEvidence() {
        val bioChunk = DocumentChunkEntity(
            id = "c1", sourceId = "bio", chunkIndex = 0, pageNumber = 3,
            sectionTitle = "التنفس الخلوي",
            text = "التنفس الخلوي يحدث في الميتوكوندريا لإنتاج الطاقة ATP.",
            normalizedText = LocalRagEngine.normalizeForSearch("التنفس الخلوي يحدث في الميتوكوندريا لإنتاج الطاقة ATP."),
            tokenCount = 8, createdAt = 1L
        )
        val grounded = GroundedTutorEngine.reply(
            userQuery = "أين يحدث التنفس الخلوي؟",
            mode = TutorActionMode.ASK,
            scopedChunks = listOf(bioChunk),
            sourceNamesById = mapOf("bio" to "الأحياء.pdf")
        )
        assertEquals(ProvenanceBadge.GROUNDED_SOURCE, grounded.provenance)
        assertTrue(grounded.citations.isNotEmpty())

        val missing = GroundedTutorEngine.reply(
            userQuery = "متى وقعت معركة واترلو في التاريخ؟",
            mode = TutorActionMode.ASK,
            scopedChunks = listOf(bioChunk),
            sourceNamesById = mapOf("bio" to "الأحياء.pdf")
        )
        assertEquals(ProvenanceBadge.INSUFFICIENT_EVIDENCE, missing.provenance)
        assertTrue(missing.citations.isEmpty())
    }

    @Test
    fun learningStudio_generatesAllEightArtifactTypes() {
        val chunk = DocumentChunkEntity(
            id = "c1", sourceId = "phy", chunkIndex = 0, pageNumber = 1,
            sectionTitle = "الحركة والقوة",
            text = "القوة: هي مؤثر يغير حالة الجسم الحركية. F = m * a هو القانون الثاني لنيوتن.",
            normalizedText = LocalRagEngine.normalizeForSearch("القوة هي مؤثر يغير حالة الجسم الحركية F = m * a هو القانون الثاني لنيوتن"),
            tokenCount = 12, createdAt = 1L
        )
        for (type in ArtifactType.entries) {
            val out = LearningStudioGenerator.generateFromChunks(type, "الفيزياء.pdf", listOf(chunk))
            assertTrue("Empty artifact for $type", out.contentMarkdown.isNotBlank())
        }
    }

    @Test
    fun examEngine_scoresAndIsolatesMistakesForRetry() {
        val cards = listOf(
            sampleCard("1", "ما وحدة القوة؟", "نيوتن"),
            sampleCard("2", "ما وحدة الطاقة؟", "جول"),
            sampleCard("3", "ما وحدة القدرة؟", "واط"),
            sampleCard("4", "ما وحدة الجهد؟", "فولت")
        )
        val entities = ExamEngine.generateFromCards(
            cards = cards, deckId = "d1", subjectId = null, targetCount = 4,
            allowedKinds = setOf(QuestionKind.MCQ, QuestionKind.TRUE_FALSE, QuestionKind.SHORT_ANSWER)
        )
        assertEquals(4, entities.size)

        val items = entities.map { e ->
            com.example.domain.model.ExamQuestionItem(
                id = e.id, deckId = e.deckId, subjectId = e.subjectId, sourceId = null,
                kind = QuestionKind.fromKey(e.kind), prompt = e.prompt,
                options = com.example.data.repository.LearningHubRepository.decodeStringList(e.optionsJson),
                correctAnswers = com.example.data.repository.LearningHubRepository.decodeStringList(e.correctAnswersJson),
                explanation = e.explanation, sourcePage = e.sourcePage,
                difficulty = Difficulty.MEDIUM, createdAt = e.createdAt
            )
        }
        val answers = items.mapIndexed { idx, q ->
            q.id to if (idx == 0) q.correctAnswers.first() else "إجابة خاطئة تماماً"
        }.toMap()
        val graded = ExamEngine.gradeExam(items, answers)
        assertEquals(1, graded.correct)
        assertEquals(3, graded.wrongIds.size)
        assertTrue(graded.weakPages.isNotEmpty())
    }

    @Test
    fun orchestratorAndAnalytics_reflect12GbEcoAndSeparateMastery() {
        val orch = AiOrchestrator()
        val perf = orch.computePolicy(12_000_000_000L, 60, powerSaverMode = false)
        val eco = orch.computePolicy(12_000_000_000L, 60, powerSaverMode = true)
        assertEquals(ResourceProfile.PERFORMANCE_12GB, perf.profile)
        assertEquals(ResourceProfile.POWER_SAVER, eco.profile)
        assertTrue(perf.maxConcurrency > eco.maxConcurrency)
        assertTrue(perf.budgetRamBytes > eco.budgetRamBytes)

        val now = System.currentTimeMillis()
        val decks = listOf(DeckSummary("d1", "علوم", "s.pdf", "ar", 4, 1, 2, 3, 0, 0, true, now, now))
        val cards = listOf(
            sampleCard("1", "س1", "ج1", RecallStatus.KNOWN),
            sampleCard("2", "س2", "ج2", RecallStatus.NEEDS_REVIEW),
            sampleCard("3", "س3", "ج3", RecallStatus.NEEDS_REVIEW),
            sampleCard("4", "س4", "ج4", RecallStatus.NEW)
        )
        val logs = listOf(
            ReviewLogEntity("l1", "1", "d1", "good", true, now),
            ReviewLogEntity("l2", "2", "d1", "again", false, now),
            ReviewLogEntity("l3", "3", "d1", "again", false, now),
            ReviewLogEntity("l4", "2", "d1", "again", false, now)
        )
        val snap = AnalyticsCalculator.compute(
            decks = decks, cards = cards, reviewLogs = logs,
            attempts = listOf(ExamAttemptSummary("a1", "امتحان", "d1", null, 4, 4, 2, 60, 0, true, listOf(1), listOf("x"), now, now)),
            nowMillis = now
        )
        assertEquals(4, snap.totalReviewsLogged) // activity count
        assertEquals(25, snap.masteryPercent) // 1 of 4 known
        assertEquals(75, snap.coveragePercent) // 3 of 4 reviewed
        assertEquals(25, snap.recentAccuracyPercent) // 1 of 4 logs correct
        assertEquals(50, snap.avgExamScorePercent)
        assertFalse(snap.dailyActivity.isEmpty())
    }

    private fun sampleCard(
        id: String,
        front: String,
        back: String,
        status: RecallStatus = RecallStatus.NEW
    ) = CardWithReview(
        id = id, deckId = "d1", front = front, back = back,
        type = CardType.DIRECT_QA, difficulty = Difficulty.MEDIUM,
        sourcePage = 1, sourceSection = "فصل 1", evidence = back,
        orderIndex = 0, isFavorite = false, createdAt = 1L, updatedAt = 1L,
        recallStatus = status, reviewCount = if (status == RecallStatus.NEW) 0 else 1,
        lastReviewedAt = null, nextReviewAt = null
    )
}
