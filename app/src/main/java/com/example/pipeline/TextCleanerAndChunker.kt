package com.example.pipeline

import com.example.domain.model.SourcePage
import com.example.domain.model.TextChunk
import kotlin.math.ceil

object TextCleanerAndChunker {

    private const val DEFAULT_TARGET_TOKENS = 620
    private const val DEFAULT_OVERLAP_CHARS = 180

    fun normalizeRawPage(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u00A0', ' ')
            .lines()
            .map { line ->
                line.replace(Regex("[ \\t]{2,}"), " ").trim()
            }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Removes repeated top/bottom lines (headers/footers/page numbers) that appear across
     * at least 60% of pages when document has >= 3 pages.
     */
    fun removeRepeatedHeadersFooters(pages: List<SourcePage>): List<SourcePage> {
        if (pages.size < 3) return pages
        fun isProtectedContentLine(line: String): Boolean {
            if (line.any { it in charArrayOf('=', '∑', '∫', '±', '√', '≤', '≥') }) return true
            if (Regex("^(1[0-9]{3}|20[0-9]{2})$").matches(line)) return true
            return false
        }

        val lineFrequency = mutableMapOf<String, Int>()
        pages.forEach { page ->
            val lines = page.rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val edgeLines = (lines.take(2) + lines.takeLast(2)).distinct()
            edgeLines.forEach { line ->
                if (!isProtectedContentLine(line)) {
                    val normalized = line.replace(Regex("\\d+"), "#")
                    if (normalized.length in 2..90) {
                        lineFrequency[normalized] = (lineFrequency[normalized] ?: 0) + 1
                    }
                }
            }
        }
        val threshold = ceil(pages.size * 0.6).toInt()
        val repeated = lineFrequency.filterValues { it >= threshold }.keys
        if (repeated.isEmpty()) return pages

        return pages.map { page ->
            val lines = page.rawText.lines().filter { line ->
                val trimmed = line.trim()
                if (isProtectedContentLine(trimmed)) true
                else trimmed.replace(Regex("\\d+"), "#") !in repeated
            }
            val cleaned = lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
            page.copy(rawText = cleaned)
        }
    }

    fun splitIntoLogicalPages(text: String, maxCharsPerPage: Int = 1800): List<String> {
        val paragraphs = text.split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.isEmpty()) return listOf(text.trim())

        val pages = mutableListOf<String>()
        val current = StringBuilder()
        for (p in paragraphs) {
            val isMajorHeading = isHeadingLine(p.lines().firstOrNull().orEmpty()) && current.length > 450
            if ((current.length + p.length > maxCharsPerPage && current.isNotEmpty()) || isMajorHeading) {
                pages.add(current.toString().trim())
                current.clear()
            }
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(p)
        }
        if (current.isNotEmpty()) pages.add(current.toString().trim())
        return pages
    }

    fun detectFirstHeading(text: String): String? {
        val firstLines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        return firstLines.firstOrNull { isHeadingLine(it) }?.take(80)
    }

    fun isHeadingLine(line: String): Boolean {
        val trimmed = line.trim()
        if (trimmed.length < 3 || trimmed.length > 78) return false
        if (trimmed.endsWith(".") && !trimmed.startsWith("#")) return false
        return when {
            trimmed.startsWith("#") -> true
            Regex("^(الفصل|الوحدة|الدرس|المبحث|المحور|أولاً|ثانياً|ثالثاً|Chapter|Unit|Section|Lesson|Chapitre)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(trimmed) -> true
            Regex("^\\d+(\\.\\d+)*[\\s\\-:.]+\\S+").matches(trimmed) -> true
            trimmed.endsWith(":") && trimmed.split(" ").size <= 7 -> true
            else -> false
        }
    }

    fun detectLanguage(text: String): String {
        val sample = text.take(4000)
        var arabicCount = 0
        var latinCount = 0
        sample.forEach { ch ->
            when {
                ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' -> arabicCount++
                ch in 'A'..'Z' || ch in 'a'..'z' || ch in 'À'..'ÿ' -> latinCount++
            }
        }
        if (arabicCount >= latinCount * 0.85 && arabicCount > 10) return "ar"
        val lower = sample.lowercase()
        val frenchMarkers = listOf(" le ", " la ", " les ", " des ", " une ", " est ", " dans ", " pour ", " avec ", " définition ")
        val frenchScore = frenchMarkers.count { lower.contains(it) }
        val englishMarkers = listOf(" the ", " and ", " is ", " are ", " of ", " in ", " to ", " definition ", " example ")
        val englishScore = englishMarkers.count { lower.contains(it) }
        return if (frenchScore > englishScore) "fr" else "en"
    }

    fun estimateTokens(text: String): Int {
        // Arabic/Latin safe conservative estimate (~3.5 chars per token)
        return maxOf(1, (text.length / 3.5).toInt())
    }

    /**
     * Chunks pages into 500-800 token segments with overlap while preserving paragraph,
     * equation, and definition boundaries.
     */
    fun chunkPages(
        pages: List<SourcePage>,
        targetTokens: Int = DEFAULT_TARGET_TOKENS,
        overlapChars: Int = DEFAULT_OVERLAP_CHARS
    ): List<TextChunk> {
        val maxChars = (targetTokens * 3.5).toInt().coerceIn(900, 2900)
        val chunks = mutableListOf<TextChunk>()
        var chunkIndex = 0

        for (page in pages) {
            val content = page.rawText.trim()
            if (content.length < 25) continue

            val blocks = splitIntoAtomicBlocks(content)
            val buffer = StringBuilder()
            var activeSection = page.sectionTitle

            for (block in blocks) {
                val firstLine = block.lines().firstOrNull().orEmpty()
                if (isHeadingLine(firstLine)) {
                    activeSection = firstLine.removePrefix("#").trim().take(80)
                }

                if (buffer.isNotEmpty() && buffer.length + block.length > maxChars) {
                    val text = buffer.toString().trim()
                    if (text.isNotEmpty()) {
                        chunks.add(
                            TextChunk(
                                index = chunkIndex++,
                                text = text,
                                pageNumber = page.pageNumber,
                                sectionTitle = activeSection,
                                estimatedTokens = estimateTokens(text)
                            )
                        )
                    }
                    // Retain small safe tail overlap at sentence boundary
                    val overlap = extractOverlapTail(text, overlapChars)
                    buffer.clear()
                    if (overlap.isNotEmpty()) buffer.append(overlap).append("\n\n")
                }

                if (buffer.isNotEmpty()) buffer.append("\n\n")
                buffer.append(block)
            }

            val remaining = buffer.toString().trim()
            if (remaining.length >= 25) {
                chunks.add(
                    TextChunk(
                        index = chunkIndex++,
                        text = remaining,
                        pageNumber = page.pageNumber,
                        sectionTitle = activeSection,
                        estimatedTokens = estimateTokens(remaining)
                    )
                )
            }
        }
        return chunks
    }

    private fun splitIntoAtomicBlocks(text: String): List<String> {
        // Keep paragraphs/equations/tables together
        val rawBlocks = text.split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        for (block in rawBlocks) {
            if (block.length <= 2400) {
                result.add(block)
            } else {
                // Split overly long block on single line breaks without breaking equations
                val lines = block.lines().filter { it.isNotBlank() }
                val sub = StringBuilder()
                for (line in lines) {
                    val isProtectedFormulaOrTable = line.contains("=") ||
                        line.contains("\\frac") ||
                        line.contains("∑") ||
                        line.contains("∫") ||
                        line.startsWith("|")
                    if (sub.length + line.length > 1400 && sub.isNotEmpty() && !isProtectedFormulaOrTable) {
                        result.add(sub.toString().trim())
                        sub.clear()
                    }
                    if (sub.isNotEmpty()) sub.append('\n')
                    sub.append(line)
                }
                if (sub.isNotEmpty()) result.add(sub.toString().trim())
            }
        }
        return result
    }

    private fun extractOverlapTail(text: String, overlapChars: Int): String {
        if (text.length <= overlapChars) return ""
        val tail = text.takeLast(overlapChars)
        val dotIdx = tail.indexOfAny(charArrayOf('.', '؟', '!', '\n'))
        return if (dotIdx in 0 until tail.length - 15) {
            tail.substring(dotIdx + 1).trim()
        } else {
            ""
        }
    }
}
