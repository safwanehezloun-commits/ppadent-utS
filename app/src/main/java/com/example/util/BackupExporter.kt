package com.example.util

import com.example.data.local.db.DeckEntity
import com.example.data.local.db.FlashcardEntity
import com.example.data.local.db.ReviewStateEntity
import com.example.domain.model.CardWithReview
import com.example.domain.model.RecallStatus
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ExportFormat(val ext: String, val mimeType: String, val label: String) {
    JSON("json", "application/json", "JSON (كامل مع المصادر)"),
    CSV("csv", "text/csv", "CSV (متوافق مع Excel وAnki)"),
    TSV("tsv", "text/tab-separated-values", "TSV (استيراد مباشر إلى Anki)"),
    APKG("apkg", "application/octet-stream", "APKG (حزمة Anki كاملة جاهزة للاستيراد)")
}

object BackupExporter {

    private const val UTF8_BOM = "\uFEFF"

    fun exportSingleDeck(deck: DeckEntity, cards: List<CardWithReview>, format: ExportFormat): String {
        return when (format) {
            ExportFormat.JSON -> exportDeckJson(deck, cards)
            ExportFormat.CSV -> UTF8_BOM + exportDelimited(cards, ",")
            ExportFormat.TSV -> UTF8_BOM + exportDelimited(cards, "\t")
            ExportFormat.APKG -> throw UnsupportedOperationException("Use ApkgExporter.exportToApkgBytes for APKG format.")
        }
    }

    fun exportFullBackupJson(
        decks: List<DeckEntity>,
        cards: List<FlashcardEntity>,
        reviews: List<ReviewStateEntity>
    ): String {
        val root = JSONObject()
        root.put("schema_version", 1)
        root.put("app", "bataqati_local_flashcards")
        root.put("exported_at", System.currentTimeMillis())

        val decksArr = JSONArray()
        decks.forEach { d ->
            decksArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("originalFileName", d.originalFileName)
                    put("createdAt", d.createdAt)
                    put("updatedAt", d.updatedAt)
                    put("language", d.language)
                    put("cardCount", d.cardCount)
                    put("generationSettingsJson", d.generationSettingsJson)
                    put("lastOpenedCardIndex", d.lastOpenedCardIndex)
                    put("showSourceReference", d.showSourceReference)
                }
            )
        }
        root.put("decks", decksArr)

        val cardsArr = JSONArray()
        cards.forEach { c ->
            cardsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("deckId", c.deckId)
                    put("front", c.front)
                    put("back", c.back)
                    put("type", c.type)
                    put("difficulty", c.difficulty)
                    put("sourcePage", c.sourcePage)
                    put("sourceSection", c.sourceSection ?: JSONObject.NULL)
                    put("evidence", c.evidence)
                    put("orderIndex", c.orderIndex)
                    put("isFavorite", c.isFavorite)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                }
            )
        }
        root.put("flashcards", cardsArr)

        val reviewsArr = JSONArray()
        reviews.forEach { r ->
            reviewsArr.put(
                JSONObject().apply {
                    put("cardId", r.cardId)
                    put("lastReviewedAt", r.lastReviewedAt ?: JSONObject.NULL)
                    put("status", r.status)
                    put("reviewCount", r.reviewCount)
                    put("nextReviewAt", r.nextReviewAt ?: JSONObject.NULL)
                }
            )
        }
        root.put("review_states", reviewsArr)

        return root.toString(2)
    }

    data class ImportedDeckBundle(
        val deck: DeckEntity,
        val cards: List<FlashcardEntity>,
        val reviews: List<ReviewStateEntity>
    )

    fun parseBackupJson(jsonText: String): Result<List<ImportedDeckBundle>> = runCatching {
        val clean = jsonText.removePrefix(UTF8_BOM).trim()
        val root = JSONObject(clean)

        if (root.has("decks") && root.has("flashcards")) {
            // Full backup format
            val decksArr = root.getJSONArray("decks")
            val cardsArr = root.getJSONArray("flashcards")
            val reviewsArr = root.optJSONArray("review_states") ?: JSONArray()

            val reviewsByCard = mutableMapOf<String, ReviewStateEntity>()
            for (i in 0 until reviewsArr.length()) {
                val r = reviewsArr.getJSONObject(i)
                val cid = r.getString("cardId")
                reviewsByCard[cid] = ReviewStateEntity(
                    cardId = cid,
                    lastReviewedAt = if (r.isNull("lastReviewedAt")) null else r.optLong("lastReviewedAt"),
                    status = r.optString("status", RecallStatus.NEW.key),
                    reviewCount = r.optInt("reviewCount", 0),
                    nextReviewAt = if (r.isNull("nextReviewAt")) null else r.optLong("nextReviewAt")
                )
            }

            val cardsByDeck = mutableMapOf<String, MutableList<FlashcardEntity>>()
            for (i in 0 until cardsArr.length()) {
                val c = cardsArr.getJSONObject(i)
                val deckId = c.getString("deckId")
                val card = FlashcardEntity(
                    id = c.getString("id"),
                    deckId = deckId,
                    front = c.getString("front"),
                    back = c.getString("back"),
                    type = c.optString("type", "direct_qa"),
                    difficulty = c.optString("difficulty", "medium"),
                    sourcePage = c.optInt("sourcePage", 1).coerceAtLeast(1),
                    sourceSection = if (c.isNull("sourceSection")) null else c.optString("sourceSection"),
                    evidence = c.optString("evidence", ""),
                    orderIndex = c.optInt("orderIndex", i),
                    isFavorite = c.optBoolean("isFavorite", false),
                    createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = c.optLong("updatedAt", System.currentTimeMillis())
                )
                cardsByDeck.getOrPut(deckId) { mutableListOf() }.add(card)
            }

            val bundles = mutableListOf<ImportedDeckBundle>()
            for (i in 0 until decksArr.length()) {
                val d = decksArr.getJSONObject(i)
                val oldId = d.getString("id")
                val newDeckId = UUID.randomUUID().toString()
                val oldCards = cardsByDeck[oldId].orEmpty()
                val newCards = mutableListOf<FlashcardEntity>()
                val newReviews = mutableListOf<ReviewStateEntity>()
                for (oc in oldCards) {
                    val newCardId = UUID.randomUUID().toString()
                    newCards.add(oc.copy(id = newCardId, deckId = newDeckId))
                    val rev = reviewsByCard[oc.id]
                    newReviews.add(rev?.copy(cardId = newCardId) ?: ReviewStateEntity(cardId = newCardId))
                }
                val deck = DeckEntity(
                    id = newDeckId,
                    title = d.optString("title", "مجموعة مستوردة"),
                    originalFileName = d.optString("originalFileName", "imported.json"),
                    createdAt = d.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = System.currentTimeMillis(),
                    language = d.optString("language", "ar"),
                    cardCount = newCards.size,
                    generationSettingsJson = d.optString("generationSettingsJson", "{}"),
                    lastOpenedCardIndex = 0,
                    showSourceReference = d.optBoolean("showSourceReference", true)
                )
                bundles.add(ImportedDeckBundle(deck, newCards, newReviews))
            }
            bundles
        } else if (root.has("cards")) {
            // Single deck format (PRD section 8 schema)
            val now = System.currentTimeMillis()
            val newDeckId = UUID.randomUUID().toString()
            val arr = root.getJSONArray("cards")
            val newCards = mutableListOf<FlashcardEntity>()
            val newReviews = mutableListOf<ReviewStateEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val front = obj.optString("front").trim()
                val back = obj.optString("back").trim()
                if (front.isEmpty() || back.isEmpty()) continue
                val src = obj.optJSONObject("source")
                val cid = UUID.randomUUID().toString()
                newCards.add(
                    FlashcardEntity(
                        id = cid,
                        deckId = newDeckId,
                        front = front,
                        back = back,
                        type = obj.optString("type", "direct_qa"),
                        difficulty = obj.optString("difficulty", "medium"),
                        sourcePage = (src?.optInt("page", 1) ?: obj.optInt("page", 1)).coerceAtLeast(1),
                        sourceSection = src?.optString("section")?.ifEmpty { null },
                        evidence = obj.optString("evidence", ""),
                        orderIndex = i,
                        isFavorite = obj.optBoolean("is_favorite", false),
                        createdAt = now,
                        updatedAt = now
                    )
                )
                newReviews.add(ReviewStateEntity(cardId = cid))
            }
            val deck = DeckEntity(
                id = newDeckId,
                title = root.optString("deck_title", "مجموعة مستوردة"),
                originalFileName = root.optString("source_file", "imported.json"),
                createdAt = now,
                updatedAt = now,
                language = root.optString("language", "ar"),
                cardCount = newCards.size,
                generationSettingsJson = "{}",
                lastOpenedCardIndex = 0,
                showSourceReference = true
            )
            listOf(ImportedDeckBundle(deck, newCards, newReviews))
        } else {
            throw IllegalArgumentException("بنية ملف JSON غير متوافقة.")
        }
    }

    private fun exportDeckJson(deck: DeckEntity, cards: List<CardWithReview>): String {
        val root = JSONObject()
        root.put("deck_title", deck.title)
        root.put("source_file", deck.originalFileName)
        root.put("language", deck.language)
        root.put("exported_at", System.currentTimeMillis())

        val arr = JSONArray()
        cards.forEach { card ->
            arr.put(
                JSONObject().apply {
                    put("front", card.front)
                    put("back", card.back)
                    put("type", card.type.key)
                    put("difficulty", card.difficulty.key)
                    put(
                        "source",
                        JSONObject().apply {
                            put("file_name", deck.originalFileName)
                            put("page", card.sourcePage)
                            put("section", card.sourceSection.orEmpty())
                        }
                    )
                    put("evidence", card.evidence)
                    put("is_favorite", card.isFavorite)
                }
            )
        }
        root.put("cards", arr)
        return root.toString(2)
    }

    fun parseCsvOrTsvToDeck(
        rawText: String,
        fileName: String,
        sep: Char
    ): Result<ImportedDeckBundle> = runCatching {
        val clean = rawText.removePrefix(UTF8_BOM)
        val rows = parseDelimitedRecords(clean, sep).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) throw IllegalArgumentException("ملف الجدول فارغ.")
        val headerCandidate = rows.first().map { it.trim().lowercase() }
        val hasHeader = headerCandidate.firstOrNull() in setOf("front", "question", "السؤال", "term")
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val now = System.currentTimeMillis()
        val deckId = UUID.randomUUID().toString()
        val cards = mutableListOf<FlashcardEntity>()
        val reviews = mutableListOf<ReviewStateEntity>()

        dataRows.forEachIndexed { idx, cols ->
            val front = cols.getOrNull(0)?.trim().orEmpty()
            val back = cols.getOrNull(1)?.trim().orEmpty()
            if (front.isEmpty() || back.isEmpty()) return@forEachIndexed
            val cardId = UUID.randomUUID().toString()
            val type = cols.getOrNull(2)?.trim()?.ifEmpty { "direct_qa" } ?: "direct_qa"
            val difficulty = cols.getOrNull(3)?.trim()?.ifEmpty { "medium" } ?: "medium"
            val page = cols.getOrNull(4)?.trim()?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val section = cols.getOrNull(5)?.trim()?.ifEmpty { null }
            val evidence = cols.getOrNull(6)?.trim().orEmpty()
            val isFavorite = cols.getOrNull(7)?.trim()?.lowercase() in setOf("true", "1", "yes", "نعم")
            val status = RecallStatus.fromKey(cols.getOrNull(8)?.trim()).key
            val reviewCount = cols.getOrNull(9)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            cards.add(
                FlashcardEntity(
                    id = cardId,
                    deckId = deckId,
                    front = front,
                    back = back,
                    type = type,
                    difficulty = difficulty,
                    sourcePage = page,
                    sourceSection = section,
                    evidence = evidence,
                    orderIndex = idx,
                    isFavorite = isFavorite,
                    createdAt = now,
                    updatedAt = now
                )
            )
            reviews.add(
                ReviewStateEntity(
                    cardId = cardId,
                    status = status,
                    reviewCount = reviewCount
                )
            )
        }
        if (cards.isEmpty()) throw IllegalArgumentException("لم يُعثر على بطاقات صالحة داخل الملف.")
        val deck = DeckEntity(
            id = deckId,
            title = fileName.substringBeforeLast('.').ifBlank { "مجموعة مستوردة" },
            originalFileName = fileName,
            createdAt = now,
            updatedAt = now,
            language = "ar",
            cardCount = cards.size,
            generationSettingsJson = "{\"imported\":\"delimited\"}",
            lastOpenedCardIndex = 0,
            showSourceReference = true
        )
        ImportedDeckBundle(deck, cards, reviews)
    }

    fun parseDelimitedRecords(input: String, sep: Char): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < input.length && input[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' && field.isEmpty() -> inQuotes = true
                ch == sep -> {
                    currentRow.add(field.toString())
                    field.clear()
                }
                ch == '\r' -> Unit
                ch == '\n' -> {
                    currentRow.add(field.toString())
                    field.clear()
                    records.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            records.add(currentRow.toList())
        }
        return records
    }

    private fun exportDelimited(cards: List<CardWithReview>, sep: String): String {
        val sb = StringBuilder()
        sb.append(
            listOf(
                "Front", "Back", "Type", "Difficulty", "Page",
                "Section", "Evidence", "Favorite", "Status", "ReviewCount"
            ).joinToString(sep)
        )
        sb.append('\n')
        cards.forEach { c ->
            val fields = listOf(
                c.front,
                c.back,
                c.type.key,
                c.difficulty.key,
                c.sourcePage.toString(),
                c.sourceSection.orEmpty(),
                c.evidence,
                c.isFavorite.toString(),
                c.recallStatus.key,
                c.reviewCount.toString()
            ).map { escapeField(it, sep) }
            sb.append(fields.joinToString(sep)).append('\n')
        }
        return sb.toString()
    }

    private fun escapeField(value: String, sep: String): String {
        val cleaned = value.replace("\r\n", " ").replace('\n', ' ')
        return if (sep == ",") {
            "\"" + cleaned.replace("\"", "\"\"") + "\""
        } else {
            cleaned.replace("\t", " ")
        }
    }
}
