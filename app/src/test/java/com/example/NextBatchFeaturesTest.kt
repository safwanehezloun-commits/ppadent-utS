package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.DeckEntity
import com.example.data.repository.ImageOcclusionRepository
import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.Difficulty
import com.example.domain.model.OcclusionBox
import com.example.domain.model.OcclusionDeck
import com.example.domain.model.RecallStatus
import com.example.pipeline.MindMapGenerator
import com.example.ui.screens.MatchGameHelper
import com.example.util.ApkgExporter
import com.example.util.MindMapPngExporter
import com.example.util.MindMapPngPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextBatchFeaturesTest {

    private fun sampleDeck() = DeckEntity(
        id = "deck-1",
        title = "علم الأحياء",
        originalFileName = "biology.pdf",
        createdAt = 1000L,
        updatedAt = 2000L,
        language = "ar",
        cardCount = 3,
        generationSettingsJson = "{}",
        lastOpenedCardIndex = 0,
        showSourceReference = true
    )

    private fun sampleCards(): List<CardWithReview> = listOf(
        CardWithReview(
            id = "c1", deckId = "deck-1", front = "ما وظيفة الميتوكوندريا؟", back = "توليد الطاقة (ATP) للخلية.",
            type = CardType.DEFINITION, difficulty = Difficulty.EASY, sourcePage = 2, sourceSection = "الخلية",
            evidence = "الميتوكوندريا تولد ATP.", orderIndex = 0, isFavorite = true,
            createdAt = 1000L, updatedAt = 1000L, recallStatus = RecallStatus.KNOWN, reviewCount = 2,
            lastReviewedAt = 1500L, nextReviewAt = 5000L
        ),
        CardWithReview(
            id = "c2", deckId = "deck-1", front = "ما هو البناء الضوئي؟", back = "تحويل الطاقة الضوئية إلى غذاء.",
            type = CardType.DIRECT_QA, difficulty = Difficulty.MEDIUM, sourcePage = 4, sourceSection = "النبات",
            evidence = "البناء الضوئي يحول الضوء إلى غذاء.", orderIndex = 1, isFavorite = false,
            createdAt = 1000L, updatedAt = 1000L, recallStatus = RecallStatus.NEEDS_REVIEW, reviewCount = 1,
            lastReviewedAt = 1500L, nextReviewAt = 2000L
        ),
        CardWithReview(
            id = "c3", deckId = "deck-1", front = "أين يوجد الحمض النووي DNA؟", back = "داخل نواة الخلية.",
            type = CardType.DIRECT_QA, difficulty = Difficulty.EASY, sourcePage = 3, sourceSection = "الخلية",
            evidence = "يوجد DNA داخل النواة.", orderIndex = 2, isFavorite = false,
            createdAt = 1000L, updatedAt = 1000L, recallStatus = RecallStatus.NEW, reviewCount = 0,
            lastReviewedAt = null, nextReviewAt = null
        )
    )

    @Test
    fun apkgExporterProducesValidZipWithAnki2SqliteTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytes = ApkgExporter.exportToApkgBytes(context, sampleDeck(), sampleCards())
        assertTrue("APKG bytes should not be empty", bytes.isNotEmpty())

        var dbBytes: ByteArray? = null
        var mediaJson: String? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "collection.anki2" -> dbBytes = zis.readBytes()
                    "media" -> mediaJson = zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }

        assertNotNull("Missing collection.anki2 entry", dbBytes)
        assertEquals("{}", mediaJson)

        val checkFile = File(context.cacheDir, "verify_anki.sqlite")
        try {
            checkFile.writeBytes(dbBytes!!)
            val db = SQLiteDatabase.openDatabase(checkFile.path, null, SQLiteDatabase.OPEN_READONLY)
            db.use {
                it.rawQuery("SELECT COUNT(*) FROM notes", null).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(3, c.getInt(0))
                }
                it.rawQuery("SELECT COUNT(*) FROM cards", null).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(3, c.getInt(0))
                }
                it.rawQuery("SELECT flds FROM notes LIMIT 1", null).use { c ->
                    assertTrue(c.moveToFirst())
                    val flds = c.getString(0)
                    assertTrue(flds.contains("\u001F"))
                }
            }
        } finally {
            checkFile.delete()
        }
    }

    @Test
    fun mindMapPngExporterProducesValidPngSignature() {
        val mapData = MindMapGenerator.build("deck-1", "علم الأحياء", sampleCards())
        val palette = MindMapPngPalette(
            background = 0xFFF6FAF9.toInt(),
            surface = 0xFFFFFFFF.toInt(),
            primary = 0xFF0F766E.toInt(),
            onPrimary = 0xFFFFFFFF.toInt(),
            onSurface = 0xFF102A27.toInt(),
            onSurfaceVariant = 0xFF4B6360.toInt(),
            outline = 0xFFCBD5D1.toInt(),
            knownDot = 0xFF15803D.toInt(),
            reviewDot = 0xFFB45309.toInt(),
            branchColors = listOf(0xFF0F766E.toInt(), 0xFF2563EB.toInt())
        )
        val pngBytes = MindMapPngExporter.renderToPngBytes(mapData, palette)
        assertTrue("PNG bytes should be substantial", pngBytes.size > 500)
        // PNG magic header: 0x89 0x50 0x4E 0x47
        assertEquals(0x89.toByte(), pngBytes[0])
        assertEquals(0x50.toByte(), pngBytes[1])
        assertEquals(0x4E.toByte(), pngBytes[2])
        assertEquals(0x47.toByte(), pngBytes[3])
    }

    @Test
    fun imageOcclusionJsonRoundtripPreservesNormalizedBoxes() {
        val decks = listOf(
            OcclusionDeck(
                id = "occ-1",
                title = "تشريح القلب",
                imagePath = "/data/user/0/com.example/files/occlusion/heart.jpg",
                createdAt = 123456L,
                boxes = listOf(
                    OcclusionBox("b1", 0.1f, 0.2f, 0.4f, 0.5f, "الأذين الأيمن"),
                    OcclusionBox("b2", 0.55f, 0.35f, 0.85f, 0.75f, "البطين الأيسر")
                )
            )
        )
        val encoded = ImageOcclusionRepository.encodeDecksJson(decks)
        val decoded = ImageOcclusionRepository.decodeDecksJson(encoded)
        assertEquals(1, decoded.size)
        assertEquals("تشريح القلب", decoded[0].title)
        assertEquals(2, decoded[0].boxes.size)
        assertEquals("الأذين الأيمن", decoded[0].boxes[0].label)
        assertEquals(0.1f, decoded[0].boxes[0].left, 0.001f)
        assertEquals(0.75f, decoded[0].boxes[1].bottom, 0.001f)
    }

    @Test
    fun matchGameHelperBuildsUniqueMatchingPromptAndAnswerSets() {
        val cards = sampleCards()
        val (prompts, answers) = MatchGameHelper.buildRound(cards, maxPairs = 6)
        assertEquals(3, prompts.size)
        assertEquals(3, answers.size)
        assertEquals(prompts.map { it.cardId }.toSet(), answers.map { it.cardId }.toSet())
        assertTrue(prompts.all { it.isPrompt })
        assertTrue(answers.all { !it.isPrompt })
    }
}
