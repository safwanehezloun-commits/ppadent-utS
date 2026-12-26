package com.example.pipeline

import com.example.data.local.db.DocumentChunkEntity
import com.example.domain.model.CitationRef
import com.example.domain.model.ExtractedDocument
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.ln

/**
 * Fully local, zero-cloud hybrid lexical + TF-IDF + heading-boost retriever
 * supporting Arabic, French, and English with diacritics/hamza normalization.
 */
object LocalRagEngine {

    private val DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u0640]")
    private val STOP_WORDS = setOf(
        // Arabic
        "في", "من", "على", "الى", "عن", "مع", "هذا", "هذه", "ذلك", "تلك", "التي", "الذي",
        "الذين", "ما", "هو", "هي", "هم", "كان", "كانت", "يكون", "ان", "أن", "إن", "او", "و",
        "ثم", "كما", "لكن", "لا", "لم", "لن", "قد", "كل", "بعض", "بين", "عند", "بعد", "قبل",
        "كيف", "ماذا", "لماذا", "اين", "متى", "هل", "اشرح", "عرف", "قارن", "لخص",
        // English
        "the", "and", "for", "with", "that", "this", "from", "are", "was", "were", "have", "has",
        "what", "how", "why", "who", "when", "where", "which", "explain", "define", "compare", "into",
        // French
        "les", "des", "une", "est", "sont", "dans", "pour", "avec", "sur", "par", "plus", "que", "qui"
    )

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizeForSearch(input: String): String {
        var s = input.lowercase()
        s = DIACRITICS.replace(s, "")
        // Normalize Arabic letter variants
        s = s
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        // Normalize Latin accents
        s = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return s.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun tokenize(input: String): List<String> =
        normalizeForSearch(input)
            .split(" ")
            .filter { it.length >= 2 && it !in STOP_WORDS }

    fun chunkDocument(
        doc: ExtractedDocument,
        targetChars: Int = 650,
        overlapChars: Int = 90
    ): List<DocumentChunkEntity> {
        val now = System.currentTimeMillis()
        val result = mutableListOf<DocumentChunkEntity>()
        var chunkIdx = 0

        for (page in doc.pages) {
            val cleaned = page.rawText.trim()
            if (cleaned.isBlank()) continue
            val paragraphs = cleaned.split(Regex("\n{2,}"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val buffer = StringBuilder()
            for (para in paragraphs) {
                if (buffer.isNotEmpty() && buffer.length + para.length + 1 > targetChars) {
                    val text = buffer.toString().trim()
                    val tokens = tokenize(text)
                    result += DocumentChunkEntity(
                        id = "${doc.id}_c_${chunkIdx}",
                        sourceId = doc.id,
                        chunkIndex = chunkIdx++,
                        pageNumber = page.pageNumber,
                        sectionTitle = page.sectionTitle,
                        text = text,
                        normalizedText = normalizeForSearch(text),
                        tokenCount = tokens.size,
                        createdAt = now
                    )
                    val tail = if (text.length > overlapChars) text.takeLast(overlapChars) else ""
                    buffer.clear()
                    if (tail.isNotBlank()) buffer.append(tail).append(' ')
                }
                if (para.length > targetChars * 2) {
                    var start = 0
                    while (start < para.length) {
                        val end = (start + targetChars).coerceAtMost(para.length)
                        val slice = para.substring(start, end).trim()
                        if (slice.isNotBlank()) {
                            result += DocumentChunkEntity(
                                id = "${doc.id}_c_${chunkIdx}",
                                sourceId = doc.id,
                                chunkIndex = chunkIdx++,
                                pageNumber = page.pageNumber,
                                sectionTitle = page.sectionTitle,
                                text = slice,
                                normalizedText = normalizeForSearch(slice),
                                tokenCount = tokenize(slice).size,
                                createdAt = now
                            )
                        }
                        if (end == para.length) break
                        start = (end - overlapChars).coerceAtLeast(start + 1)
                    }
                } else {
                    if (buffer.isNotEmpty()) buffer.append("\n")
                    buffer.append(para)
                }
            }
            if (buffer.isNotBlank()) {
                val text = buffer.toString().trim()
                val tokens = tokenize(text)
                result += DocumentChunkEntity(
                    id = "${doc.id}_c_${chunkIdx}",
                    sourceId = doc.id,
                    chunkIndex = chunkIdx++,
                    pageNumber = page.pageNumber,
                    sectionTitle = page.sectionTitle,
                    text = text,
                    normalizedText = normalizeForSearch(text),
                    tokenCount = tokens.size,
                    createdAt = now
                )
            }
        }
        return result
    }

    /**
     * Retrieves top-k strictly scoped chunks with TF-IDF + exact phrase + heading boosts.
     */
    fun retrieve(
        query: String,
        chunks: List<DocumentChunkEntity>,
        sourceNamesById: Map<String, String>,
        topK: Int = 5,
        minScore: Float = 0.25f
    ): List<CitationRef> {
        if (chunks.isEmpty() || query.isBlank()) return emptyList()
        val normQuery = normalizeForSearch(query)
        val qTokens = tokenize(query).distinct()
        if (qTokens.isEmpty()) return emptyList()

        val nDocs = chunks.size.toDouble().coerceAtLeast(1.0)
        val docFreq = HashMap<String, Int>()
        for (qt in qTokens) {
            var count = 0
            for (c in chunks) {
                if (c.normalizedText.contains(qt)) count++
            }
            docFreq[qt] = count
        }

        val scored = mutableListOf<Pair<DocumentChunkEntity, Float>>()
        for (chunk in chunks) {
            val hay = chunk.normalizedText
            val heading = normalizeForSearch(chunk.sectionTitle.orEmpty())
            var score = 0.0
            var matchedTokens = 0

            for (qt in qTokens) {
                val df = docFreq[qt] ?: 0
                if (df == 0) continue
                val idf = ln((nDocs + 1.0) / (df + 0.5)) + 1.0
                val tf = Regex("\\b${Regex.escape(qt)}\\b").findAll(hay).count().takeIf { it > 0 }
                    ?: if (hay.contains(qt)) 1 else 0
                if (tf > 0) {
                    matchedTokens++
                    score += (1.0 + ln(tf.toDouble())) * idf
                }
                if (heading.isNotBlank() && heading.contains(qt)) {
                    score += 1.4 * idf
                }
            }

            if (normQuery.length >= 5 && hay.contains(normQuery)) {
                score += 3.5
            }

            // Normalize score relative to query breadth so short irrelevant hits stay below threshold
            val coverage = matchedTokens.toDouble() / qTokens.size.toDouble()
            val finalScore = (score * (0.45 + 0.55 * coverage)).toFloat()
            if (matchedTokens > 0 && finalScore >= minScore) {
                scored += chunk to finalScore
            }
        }

        return scored
            .sortedByDescending { it.second }
            .take(topK)
            .map { (chunk, score) ->
                CitationRef(
                    sourceId = chunk.sourceId,
                    sourceName = sourceNamesById[chunk.sourceId] ?: "مصدر محلي",
                    pageNumber = chunk.pageNumber,
                    sectionTitle = chunk.sectionTitle,
                    excerpt = chunk.text.replace(Regex("\\s+"), " ").take(260),
                    score = score
                )
            }
    }

    fun formatPagesAsDocumentText(pages: List<Pair<Int, String>>): String =
        pages.joinToString("\n\n===PAGE_BREAK===\n\n") { (pageNum, text) ->
            "[[PAGE:$pageNum]]\n$text"
        }

    fun parseStoredPages(extractedText: String, fallbackPageCount: Int = 1): List<Pair<Int, String>> {
        if (extractedText.contains("===PAGE_BREAK===")) {
            val parts = extractedText.split("===PAGE_BREAK===")
            return parts.mapIndexedNotNull { idx, raw ->
                val trimmed = raw.trim()
                if (trimmed.isBlank()) return@mapIndexedNotNull null
                val headerMatch = Regex("^\\[\\[PAGE:(\\d+)\\]\\]\\s*").find(trimmed)
                val pageNum = headerMatch?.groupValues?.get(1)?.toIntOrNull() ?: (idx + 1)
                val body = if (headerMatch != null) trimmed.removePrefix(headerMatch.value).trim() else trimmed
                pageNum to body
            }
        }
        if (extractedText.isBlank()) return emptyList()
        // Soft split when stored without explicit breaks
        if (fallbackPageCount <= 1 || extractedText.length < 1800) {
            return listOf(1 to extractedText.trim())
        }
        val approxChunk = (extractedText.length / fallbackPageCount).coerceAtLeast(600)
        return extractedText.chunked(approxChunk).mapIndexed { idx, txt -> (idx + 1) to txt.trim() }
    }

    fun newSourceId(): String = UUID.randomUUID().toString()
}
