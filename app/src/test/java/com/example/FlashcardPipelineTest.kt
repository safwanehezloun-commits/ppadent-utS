package com.example

import com.example.ai.CardValidator
import com.example.ai.DuplicateDetector
import com.example.ai.JsonCardParser
import com.example.ai.LocalStructuredCardEngine
import com.example.domain.model.AnswerLength
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.GenerationOptions
import com.example.domain.model.SourcePage
import com.example.domain.model.TextChunk
import com.example.pipeline.TextCleanerAndChunker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FlashcardPipelineTest {

    @Test
    fun `language detection distinguishes Arabic English and French`() {
        val ar = "الخلية هي الوحدة الأساسية لبناء الكائنات الحية وتقوم بجميع الوظائف الحيوية."
        val en = "The cell is the basic structural and functional unit of all living organisms."
        val fr = "La cellule est une unité fondamentale dans les organismes vivants avec des fonctions."
        assertEquals("ar", TextCleanerAndChunker.detectLanguage(ar))
        assertEquals("en", TextCleanerAndChunker.detectLanguage(en))
        assertEquals("fr", TextCleanerAndChunker.detectLanguage(fr))
    }

    @Test
    fun `chunker preserves source page and splits large documents`() {
        val longParagraph = buildString {
            repeat(20) {
                append("قانون نيوتن الثاني: القوة تساوي الكتلة مضروبة في التسارع F = m * a. ")
            }
        }
        val pages = listOf(
            SourcePage(pageNumber = 1, rawText = "الفصل الأول: الميكانيكا\n\n$longParagraph", sectionTitle = "الفصل الأول: الميكانيكا"),
            SourcePage(pageNumber = 2, rawText = "السرعة هي المسافة المقطوعة خلال وحدة الزمن.", sectionTitle = null)
        )
        val chunks = TextCleanerAndChunker.chunkPages(pages)
        assertTrue(chunks.size >= 2)
        assertEquals(1, chunks.first().pageNumber)
        assertEquals(2, chunks.last().pageNumber)
    }

    @Test
    fun `json card parser extracts fenced JSON payload cleanly`() {
        val raw = """
            ```json
            {
              "deck_title": "درس الفيزياء",
              "cards": [
                {
                  "front": "ما هو قانون أوم؟",
                  "back": "V = I * R",
                  "type": "law_formula",
                  "difficulty": "easy",
                  "source": {"file_name": "physics.pdf", "page": 3, "section": "الكهرباء"},
                  "evidence": "قانون أوم ينص على أن V = I * R"
                }
              ]
            }
            ```
        """.trimIndent()
        val parsed = JsonCardParser.parse(raw, fallbackPage = 1, fallbackSection = null)
        assertEquals("درس الفيزياء", parsed.deckTitle)
        assertEquals(1, parsed.cards.size)
        assertEquals(CardType.LAW_FORMULA, parsed.cards.first().type)
        assertEquals(3, parsed.cards.first().sourcePage)
    }

    @Test
    fun `validator verifies evidence and duplicate detector merges duplicates`() {
        val source = "التمثيل الضوئي هو عملية تحويل الطاقة الضوئية إلى طاقة كيميائية داخل النباتات."
        val c1 = DraftCard(
            tempId = "1",
            front = "ما المقصود بالتمثيل الضوئي؟",
            back = "عملية تحويل الطاقة الضوئية إلى طاقة كيميائية.",
            type = CardType.DEFINITION,
            difficulty = Difficulty.EASY,
            sourcePage = 1,
            sourceSection = null,
            evidence = "التمثيل الضوئي هو عملية تحويل الطاقة الضوئية إلى طاقة كيميائية",
            evidenceVerified = false
        )
        val c2 = c1.copy(tempId = "2", evidence = "نص غير موجود نهائيا في الصفحة المصدرية")

        val report = CardValidator.validate(listOf(c1, c2), source, AnswerLength.SHORT)
        assertEquals(2, report.accepted.size)
        assertTrue(report.accepted[0].evidenceVerified)
        assertTrue(!report.accepted[1].evidenceVerified)

        val dedup = DuplicateDetector.deduplicate(report.accepted)
        assertEquals(1, dedup.uniqueCards.size)
        assertEquals(1, dedup.removedCount)
    }

    @Test
    fun `local structured engine generates grounded Arabic flashcards`() = runTest {
        val engine = LocalStructuredCardEngine()
        val chunk = TextChunk(
            index = 0,
            text = """
                الإنزيم: هو بروتين حيوي يعمل كمحفز لتسريع التفاعلات الكيميائية داخل الخلية.
                قانون السرعة: v = d / t حيث تمثل d المسافة و t الزمن.
                الفرق بين الانقسام المتساوي والمنصف: المتساوي ينتج خليتين متطابقتين بينما المنصف ينتج أربع خلايا مختلفة.
                أولاً: استخلاص الفكرة الرئيسية من النص.
                ثانياً: التحقق من المقتطف الداعم في الصفحة.
            """.trimIndent(),
            pageNumber = 4,
            sectionTitle = "الأحياء الخلوية",
            estimatedTokens = 180
        )
        val cards = engine.generateCardsForChunk(
            chunk = chunk,
            fileName = "bio.pdf",
            targetLanguage = "ar",
            options = GenerationOptions(),
            maxCards = 6
        )
        assertTrue(cards.isNotEmpty())
        assertTrue(cards.all { it.sourcePage == 4 })
        assertNotNull(cards.firstOrNull { it.type == CardType.DEFINITION })
    }

    @Test
    fun `local structured engine v2 extracts classifications and date metrics`() = runTest {
        val engine = LocalStructuredCardEngine()
        val chunk = TextChunk(
            index = 0,
            text = """
                مميزات الطاقة الشمسية: أنها نظيفة ومتجددة وتقلل من انبعاثات الكربون بشكل كبير.
                في عام 1969 نجح الإنسان في الهبوط على سطح القمر خلال مهمة أبولو الفضائية.
                يشكّل الماء نحو 71% من مساحة سطح كوكب الأرض وتحتاج الكائنات الحية إليه.
            """.trimIndent(),
            pageNumber = 2,
            sectionTitle = "الطاقة والبيئة",
            estimatedTokens = 160
        )
        val cards = engine.generateCardsForChunk(
            chunk = chunk,
            fileName = "science.pdf",
            targetLanguage = "ar",
            options = GenerationOptions(),
            maxCards = 8
        )
        assertTrue(cards.isNotEmpty())
        assertTrue(cards.any { it.front.contains("مميزات") || it.type == CardType.DIRECT_QA })
        assertTrue(cards.any { it.type == CardType.CLOZE || it.back.contains("1969") || it.back.contains("71%") })
    }
}

