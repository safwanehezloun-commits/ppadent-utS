package com.example

import com.example.data.local.db.DeckEntity
import com.example.domain.model.AppThemePalette
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.Difficulty
import com.example.domain.model.MindMapGrouping
import com.example.domain.model.RecallStatus
import com.example.domain.model.SourcePage
import com.example.pipeline.MindMapGenerator
import com.example.pipeline.QuizGenerator
import com.example.pipeline.TextCleanerAndChunker
import com.example.pipeline.stripHtmlToText
import com.example.ui.theme.AllThemeSpecs
import com.example.util.BackupExporter
import com.example.util.ExportFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LearningHubTest {

    private fun sampleCards(): List<CardWithReview> = listOf(
        CardWithReview(
            id = "c1", deckId = "d1",
            front = "ما هي الخلية؟",
            back = "الوحدة الأساسية للبناء والوظيفة في الكائنات الحية",
            type = CardType.DEFINITION, difficulty = Difficulty.EASY,
            sourcePage = 1, sourceSection = "مقدمة الأحياء", evidence = "الخلية هي الوحدة الأساسية",
            orderIndex = 0, isFavorite = true, createdAt = 1L, updatedAt = 1L,
            recallStatus = RecallStatus.KNOWN, reviewCount = 2, lastReviewedAt = 1L, nextReviewAt = 9999999999999L
        ),
        CardWithReview(
            id = "c2", deckId = "d1",
            front = "ما هي الميتوكوندريا؟",
            back = "عضية خلوية مسؤولة عن إنتاج الطاقة ATP",
            type = CardType.DEFINITION, difficulty = Difficulty.MEDIUM,
            sourcePage = 2, sourceSection = "مقدمة الأحياء", evidence = "تنتج الميتوكوندريا الطاقة",
            orderIndex = 1, isFavorite = false, createdAt = 1L, updatedAt = 1L,
            recallStatus = RecallStatus.NEEDS_REVIEW, reviewCount = 0, lastReviewedAt = 1L, nextReviewAt = 1L
        ),
        CardWithReview(
            id = "c3", deckId = "d1",
            front = "ما قانون أوم؟",
            back = "الجهد يساوي التيار مضروباً في المقاومة V = I × R",
            type = CardType.LAW_FORMULA, difficulty = Difficulty.MEDIUM,
            sourcePage = 3, sourceSection = "الكهرباء", evidence = "V = I × R",
            orderIndex = 2, isFavorite = false, createdAt = 1L, updatedAt = 1L,
            recallStatus = RecallStatus.NEW, reviewCount = 0, lastReviewedAt = null, nextReviewAt = null
        ),
        CardWithReview(
            id = "c4", deckId = "d1",
            front = "ما وحدة قياس المقاومة الكهربائية؟",
            back = "الأوم ويرمز لها بالرمز Ω",
            type = CardType.DIRECT_QA, difficulty = Difficulty.EASY,
            sourcePage = 4, sourceSection = "الكهرباء", evidence = "تقاس المقاومة بالأوم",
            orderIndex = 3, isFavorite = false, createdAt = 1L, updatedAt = 1L,
            recallStatus = RecallStatus.KNOWN, reviewCount = 1, lastReviewedAt = 1L, nextReviewAt = 9999999999999L
        )
    )

    @Test
    fun mindMapGroupsBySectionsAndExportsMarkdown() {
        val cards = sampleCards()
        val map = MindMapGenerator.build("d1", "علوم عامة", cards, MindMapGrouping.AUTO_SECTION)
        assertEquals(2, map.branches.size)
        assertEquals(4, map.totalCards)
        assertEquals(2, map.knownCards)
        val md = map.toMarkdownOutline()
        assertTrue(md.contains("# علوم عامة"))
        assertTrue(md.contains("## مقدمة الأحياء"))
        assertTrue(md.contains("[x] ما هي الخلية؟ ★"))
    }

    @Test
    fun quizGeneratorBuildsDistinctMcqAndGradesArabicFuzzyTyping() {
        val cards = sampleCards()
        val questions = QuizGenerator.buildQuestions(cards, shuffle = false, random = Random(42))
        assertEquals(4, questions.size)
        questions.forEach { q ->
            assertTrue(q.options.contains(q.correctAnswer))
            assertEquals(q.options.size, q.options.distinct().size)
            assertTrue(q.options.size >= 3)
        }

        // Ignore tashkeel, hamza variants, taa marbuta
        val exactish = QuizGenerator.evaluateTypedAnswer(
            userInput = "الوحده الاساسيه للبناء والوظيفه في الكائنات الحيه",
            expected = "الوحدة الأساسية للبناء والوظيفة في الكائنات الحية"
        )
        assertTrue(exactish.isCorrect)

        val wrong = QuizGenerator.evaluateTypedAnswer("إجابة بعيدة تماماً", "الأوم ويرمز لها بالرمز Ω")
        assertFalse(wrong.isCorrect)
    }

    @Test
    fun backupCsvRoundtripPreservesQuotedCommasAndMetadata() {
        val deck = DeckEntity(
            id = "d1", title = "تجربة", originalFileName = "test.pdf",
            createdAt = 1L, updatedAt = 1L, language = "ar",
            cardCount = 1, generationSettingsJson = "{}", lastOpenedCardIndex = 0, showSourceReference = true
        )
        val card = sampleCards().first().copy(
            front = "ما هي الخلية, وكيف تعمل؟",
            back = "هي وحدة \"بناء\" الكائن الحي, الأساسية"
        )
        val csv = BackupExporter.exportSingleDeck(deck, listOf(card), ExportFormat.CSV)
        assertTrue(csv.contains("Favorite,Status,ReviewCount"))

        val imported = BackupExporter.parseCsvOrTsvToDeck(csv, "exported.csv", ',').getOrThrow()
        assertEquals(1, imported.cards.size)
        assertEquals("ما هي الخلية, وكيف تعمل؟", imported.cards[0].front)
        assertEquals("هي وحدة \"بناء\" الكائن الحي, الأساسية", imported.cards[0].back)
        assertTrue(imported.cards[0].isFavorite)
        assertEquals("known", imported.reviews[0].status)
        assertEquals(2, imported.reviews[0].reviewCount)
    }

    @Test
    fun htmlEntityDecodingAndEquationProtectionWork() {
        val html = "<h1>الفصل&#160;الأول</h1><p>مفهوم&#x0020;الطاقة&#39;s</p><script>bad()</script>"
        val text = stripHtmlToText(html)
        assertTrue(text.contains("الفصل الأول"))
        assertFalse(text.contains("bad()"))

        val pages = listOf(
            SourcePage(1, "E = mc^2\nمحتوى الصفحة الأولى\n2024\nتذييل متكرر 1"),
            SourcePage(2, "E = mc^2\nمحتوى الصفحة الثانية\n2024\nتذييل متكرر 2"),
            SourcePage(3, "E = mc^2\nمحتوى الصفحة الثالثة\n2024\nتذييل متكرر 3")
        )
        val cleaned = TextCleanerAndChunker.removeRepeatedHeadersFooters(pages)
        assertTrue(cleaned.first().rawText.contains("E = mc^2"))
        assertTrue(cleaned.first().rawText.contains("2024"))
        assertFalse(cleaned.first().rawText.contains("تذييل متكرر"))
    }

    @Test
    fun allSixThemesHaveDistinctPrimaryColorsAndRadii() {
        assertEquals(AppThemePalette.entries.size, AllThemeSpecs.size)
        assertEquals(6, AllThemeSpecs.size)
        val distinctPrimaries = AllThemeSpecs.map { it.lightScheme.primary }.distinct()
        assertEquals(6, distinctPrimaries.size)
        val distinctRadii = AllThemeSpecs.map { it.previewRadiusDp }.distinct()
        assertEquals(6, distinctRadii.size)
    }
}
