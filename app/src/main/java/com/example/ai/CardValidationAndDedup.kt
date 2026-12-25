package com.example.ai

import com.example.domain.model.AnswerLength
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.GenerationOptions
import com.example.domain.model.TextChunk
import org.json.JSONObject
import java.util.UUID

object PromptBuilder {
    fun buildChunkPrompt(
        chunk: TextChunk,
        fileName: String,
        targetLanguage: String,
        options: GenerationOptions,
        maxCardsForChunk: Int
    ): String {
        val langLabel = when (targetLanguage) {
            "ar" -> "Arabic"
            "fr" -> "French"
            else -> "English"
        }
        val typesList = if (options.selectedTypes.isEmpty()) {
            "definition, direct_qa, law_formula, cloze, comparison, cause_effect, steps, example"
        } else {
            options.selectedTypes.joinToString(", ") { it.key }
        }
        val lengthInstruction = if (options.answerLength == AnswerLength.SHORT) {
            "concise (1-2 short sentences max)"
        } else {
            "clear medium length (2-4 sentences preserving conditions/exceptions)"
        }

        return """
You are an academic flashcard generator. Use ONLY facts inside the provided source text.
Return STRICT JSON ONLY with schema:
{"deck_title":"...","cards":[{"front":"...","back":"...","type":"definition","difficulty":"easy","source":{"file_name":"$fileName","page":${chunk.pageNumber},"section":"${chunk.sectionTitle.orEmpty()}"},"evidence":"exact short quote from text"}]}
Rules:
- Language: $langLabel
- Max cards: $maxCardsForChunk
- Allowed types: $typesList
- Difficulty: ${options.difficultyFilter}
- Answer length: $lengthInstruction
- One idea per card. No hallucinated facts. Every evidence string must be copied verbatim from the source.

SOURCE (page ${chunk.pageNumber}, section "${chunk.sectionTitle.orEmpty()}"):
${chunk.text}
""".trim()
    }

    fun buildJsonRepairPrompt(brokenOutput: String): String {
        return """
Fix the following output into valid strict JSON matching {"deck_title":"...","cards":[{"front":"...","back":"...","type":"...","difficulty":"...","source":{"file_name":"...","page":1,"section":"..."},"evidence":"..."}]}. Output JSON only:
$brokenOutput
""".trim()
    }
}

object JsonCardParser {
    data class ParsedDeckPayload(
        val deckTitle: String?,
        val cards: List<DraftCard>,
        val error: String? = null
    )

    fun parse(rawOutput: String, fallbackPage: Int, fallbackSection: String?): ParsedDeckPayload {
        val cleaned = extractJsonObject(rawOutput)
            ?: return ParsedDeckPayload(null, emptyList(), "تعذر العثور على بنية JSON صالحة.")

        return try {
            val root = JSONObject(cleaned)
            val title = root.optString("deck_title").trim().ifEmpty { null }
            val array = root.optJSONArray("cards")
                ?: return ParsedDeckPayload(title, emptyList(), "حقل cards مفقود في مخرجات JSON.")

            val cards = mutableListOf<DraftCard>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val front = obj.optString("front").trim()
                val back = obj.optString("back").trim()
                val type = CardType.fromKey(obj.optString("type"))
                val diff = Difficulty.fromKey(obj.optString("difficulty"))
                val sourceObj = obj.optJSONObject("source")
                val page = sourceObj?.optInt("page", fallbackPage)?.takeIf { it > 0 } ?: fallbackPage
                val section = sourceObj?.optString("section")?.trim()?.ifEmpty { null } ?: fallbackSection
                val evidence = obj.optString("evidence").trim()

                cards.add(
                    DraftCard(
                        tempId = UUID.randomUUID().toString(),
                        front = front,
                        back = back,
                        type = type,
                        difficulty = diff,
                        sourcePage = page,
                        sourceSection = section,
                        evidence = evidence,
                        evidenceVerified = false
                    )
                )
            }
            ParsedDeckPayload(title, cards)
        } catch (e: Exception) {
            ParsedDeckPayload(null, emptyList(), "فشل تحليل JSON: ${e.localizedMessage}")
        }
    }

    private fun extractJsonObject(raw: String): String? {
        val stripped = raw
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        if (start == -1 || end <= start) return null
        return stripped.substring(start, end + 1)
    }
}

object CardValidator {
    data class ValidationReport(
        val accepted: List<DraftCard>,
        val rejectedCount: Int,
        val warningCount: Int
    )

    fun validate(
        cards: List<DraftCard>,
        sourceText: String,
        answerLength: AnswerLength
    ): ValidationReport {
        val normalizedSource = normalizeForMatch(sourceText)
        val maxBackLength = if (answerLength == AnswerLength.SHORT) 320 else 650
        val accepted = mutableListOf<DraftCard>()
        var rejected = 0
        var warnings = 0

        for (card in cards) {
            val front = card.front.trim()
            val back = card.back.trim()
            if (front.length < 3 || back.length < 2 || front.length > 320 || back.length > maxBackLength + 120) {
                rejected++
                continue
            }

            val normEvidence = normalizeForMatch(card.evidence)
            val evidenceMatches = normEvidence.length >= 8 && (
                normalizedSource.contains(normEvidence) ||
                    tokenOverlapRatio(normEvidence, normalizedSource) >= 0.68
                )

            val warning = when {
                !evidenceMatches -> "يُنصح بمراجعة الدليل مع الصفحة المصدرية"
                back.length > maxBackLength -> "الإجابة أطول قليلاً من الطول المختار"
                else -> null
            }
            if (warning != null) warnings++

            accepted.add(
                card.copy(
                    front = front,
                    back = back,
                    evidenceVerified = evidenceMatches,
                    qualityWarning = warning
                )
            )
        }
        return ValidationReport(accepted, rejected, warnings)
    }

    fun normalizeForMatch(input: String): String {
        return input
            .lowercase()
            // Remove Arabic tashkeel/diacritics & tatweel for fair matching
            .replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
            .replace(Regex("[إأآا]"), "ا")
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokenOverlapRatio(needle: String, haystack: String): Double {
        val needleTokens = needle.split(" ").filter { it.length >= 2 }.toSet()
        if (needleTokens.isEmpty()) return 0.0
        val hayTokens = haystack.split(" ").filter { it.length >= 2 }.toSet()
        val matches = needleTokens.count { it in hayTokens }
        return matches.toDouble() / needleTokens.size.toDouble()
    }
}

object DuplicateDetector {
    data class DeduplicationResult(
        val uniqueCards: List<DraftCard>,
        val removedCount: Int
    )

    fun deduplicate(cards: List<DraftCard>, similarityThreshold: Double = 0.72): DeduplicationResult {
        val kept = mutableListOf<DraftCard>()
        val keptFingerprints = mutableListOf<Set<String>>()
        val keptFrontFingerprints = mutableListOf<Set<String>>()
        var removed = 0

        for (card in cards) {
            val fp = tokenSet(CardValidator.normalizeForMatch(card.front + " " + card.back.take(60)))
            val frontFp = tokenSet(CardValidator.normalizeForMatch(card.front))

            var isDup = false
            for (i in kept.indices) {
                val frontSim = jaccard(frontFp, keptFrontFingerprints[i])
                val fullSim = jaccard(fp, keptFingerprints[i])
                if (frontSim >= 0.78 || fullSim >= similarityThreshold) {
                    isDup = true
                    if (!kept[i].evidenceVerified && card.evidenceVerified) {
                        kept[i] = card
                        keptFingerprints[i] = fp
                        keptFrontFingerprints[i] = frontFp
                    }
                    break
                }
            }
            if (isDup) {
                removed++
            } else {
                kept.add(card)
                keptFingerprints.add(fp)
                keptFrontFingerprints.add(frontFp)
            }
        }
        return DeduplicationResult(kept, removed)
    }

    private fun tokenSet(normalized: String): Set<String> {
        val stopWords = setOf(
            "ما", "هو", "هي", "من", "في", "على", "عن", "مع", "الي", "الذي", "التي", "تعريف", "المقصود",
            "what", "is", "are", "the", "of", "in", "to", "a", "an", "define",
            "quest", "ce", "que", "le", "la", "les", "de", "du", "des", "un", "une"
        )
        return normalized.split(" ")
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val intersection = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return intersection / union
    }
}
