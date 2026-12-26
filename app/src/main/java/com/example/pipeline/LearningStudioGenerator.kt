package com.example.pipeline

import com.example.data.local.db.DocumentChunkEntity
import com.example.domain.model.ArtifactType
import com.example.domain.model.CardWithReview
import com.example.domain.model.CitationRef

data class GeneratedArtifactOutput(
    val title: String,
    val contentMarkdown: String,
    val citations: List<CitationRef>
)

/**
 * Generates all 8 structured, editable, versioned artifacts in Learning Studio
 * strictly from indexed source chunks or saved deck flashcards.
 */
object LearningStudioGenerator {

    fun generateFromChunks(
        type: ArtifactType,
        sourceName: String,
        chunks: List<DocumentChunkEntity>,
        fallbackCards: List<CardWithReview> = emptyList()
    ): GeneratedArtifactOutput {
        val safeName = sourceName.ifBlank { "الدرس المحدد" }
        if (chunks.isEmpty() && fallbackCards.isNotEmpty()) {
            return generateFromCards(type, safeName, fallbackCards)
        }
        val citations = chunks.take(6).map {
            CitationRef(
                sourceId = it.sourceId,
                sourceName = safeName,
                pageNumber = it.pageNumber,
                sectionTitle = it.sectionTitle,
                excerpt = it.text.take(180),
                score = 1f
            )
        }
        val sentences = extractSentences(chunks)
        val sections = chunks.groupBy { it.sectionTitle?.ifBlank { null } ?: "صفحة ${it.pageNumber}" }

        val markdown = when (type) {
            ArtifactType.SUMMARY -> buildString {
                append("# ملخص منظم: $safeName\n\n")
                sections.entries.take(8).forEach { (sec, items) ->
                    append("## $sec\n")
                    extractSentences(items).take(3).forEach { s -> append("- $s\n") }
                    append("\n")
                }
            }

            ArtifactType.ORGANIZED_NOTES -> buildString {
                append("# ملاحظات دراسية مرتبة: $safeName\n\n")
                chunks.take(10).forEachIndexed { idx, c ->
                    append("### ${idx + 1}. ${c.sectionTitle ?: "نقطة رئيسية"} (ص ${c.pageNumber})\n")
                    append(c.text.take(420)).append("\n\n")
                }
            }

            ArtifactType.GLOSSARY -> buildString {
                append("# قاموس المصطلحات: $safeName\n\n")
                val defs = sentences.filter {
                    it.contains("هو ") || it.contains("هي ") || it.contains("يعرف") ||
                        it.contains("يقصد") || it.contains(":") || it.contains(" is ")
                }.take(12)
                if (defs.isEmpty()) {
                    sentences.take(8).forEachIndexed { i, s -> append("- **مصطلح ${i + 1}:** $s\n") }
                } else {
                    defs.forEach { d ->
                        val parts = d.split(Regex("[:—]|هو |هي "), limit = 2)
                        if (parts.size == 2 && parts[0].length in 2..50) {
                            append("- **${parts[0].trim()}:** ${parts[1].trim()}\n")
                        } else {
                            append("- $d\n")
                        }
                    }
                }
            }

            ArtifactType.FORMULA_SHEET -> buildString {
                append("# ورقة القوانين والمعادلات: $safeName\n\n")
                val formulas = chunks.flatMap { c ->
                    c.text.lines()
                        .map { it.trim() }
                        .filter { line ->
                            line.length in 5..140 && (line.contains("=") || line.contains("²") || line.contains("قانون"))
                        }
                        .map { "- `$it` *(ص ${c.pageNumber})*" }
                }.distinct().take(20)
                if (formulas.isEmpty()) {
                    append("لم يُرصد نص صريح لمعادلات رياضية في هذا المصدر. يمكنك إضافة قوانينك يدوياً أدناه:\n")
                    append("- مثال: `F = m × a`\n")
                } else {
                    formulas.forEach { append(it).append('\n') }
                }
            }

            ArtifactType.COMPARISON_TABLE -> buildString {
                append("# جدول مقارنة: $safeName\n\n")
                append("| المحور / المفهوم | الصفحة | الفكرة الرئيسية |\n")
                append("| --- | :---: | --- |\n")
                sections.entries.take(8).forEach { (sec, items) ->
                    val page = items.first().pageNumber
                    val gist = extractSentences(items).firstOrNull()?.take(110) ?: items.first().text.take(100)
                    append("| ${sec.replace("|", " ")} | $page | ${gist.replace("|", " ").replace("\n", " ")} |\n")
                }
            }

            ArtifactType.REVISION_SHEET -> buildString {
                append("# ورقة مراجعة ليلة الامتحان: $safeName\n\n")
                append("## أهم 5 حقائق للتركيز\n")
                sentences.take(5).forEachIndexed { idx, s -> append("${idx + 1}. $s\n") }
                append("\n## نقاط سريعة للحفظ\n")
                sentences.drop(5).take(7).forEach { append("- $it\n") }
            }

            ArtifactType.CORE_QUESTIONS -> buildString {
                append("# الأسئلة المحورية المتوقعة: $safeName\n\n")
                sentences.take(8).forEachIndexed { idx, s ->
                    append("**س${idx + 1}:** اشرح أو وضح الفكرة المرتبطة بما يلي (ص ${chunks.getOrNull(idx % chunks.size)?.pageNumber ?: 1})؟\n")
                    append("*الإجابة المرجعية:* $s\n\n")
                }
            }

            ArtifactType.STUDY_PLAN -> buildString {
                append("# خطة دراسة مقترحة: $safeName\n\n")
                val keys = sections.keys.toList()
                val days = listOf("اليوم 1", "اليوم 2", "اليوم 3", "اليوم 4")
                val perDay = ((keys.size + days.size - 1) / days.size).coerceAtLeast(1)
                days.forEachIndexed { dIdx, dayLabel ->
                    val slice = keys.drop(dIdx * perDay).take(perDay)
                    if (slice.isNotEmpty()) {
                        append("## $dayLabel\n")
                        slice.forEach { append("- قراءة وتلخيص: **$it** (25 دقيقة)\n") }
                        append("- مراجعة البطاقات النشطة وحل اختبار قصير (15 دقيقة)\n\n")
                    }
                }
            }
        }

        return GeneratedArtifactOutput(
            title = "${type.titleAr} — $safeName",
            contentMarkdown = markdown.trim(),
            citations = citations
        )
    }

    fun generateFromCards(
        type: ArtifactType,
        deckTitle: String,
        cards: List<CardWithReview>
    ): GeneratedArtifactOutput {
        val citations = cards.take(5).map {
            CitationRef(
                sourceId = it.deckId,
                sourceName = deckTitle,
                pageNumber = it.sourcePage,
                sectionTitle = it.sourceSection,
                excerpt = it.back.take(150),
                score = 1f
            )
        }
        val markdown = when (type) {
            ArtifactType.COMPARISON_TABLE -> buildString {
                append("# جدول مقارنة: $deckTitle\n\n")
                append("| السؤال / المفهوم | الإجابة | الصفحة |\n| --- | --- | :---: |\n")
                cards.take(18).forEach {
                    append("| ${it.front.replace("|", " ")} | ${it.back.replace("|", " ").take(120)} | ${it.sourcePage} |\n")
                }
            }
            ArtifactType.FORMULA_SHEET -> buildString {
                append("# ورقة القوانين والبطاقات العلمية: $deckTitle\n\n")
                val sci = cards.filter { it.type.key == "law_formula" || it.back.contains("=") }
                    .ifEmpty { cards.take(10) }
                sci.forEach { append("- **${it.front}:** `${it.back}` *(ص ${it.sourcePage})*\n") }
            }
            ArtifactType.GLOSSARY -> buildString {
                append("# قاموس المصطلحات: $deckTitle\n\n")
                cards.take(25).forEach { append("- **${it.front}:** ${it.back}\n") }
            }
            ArtifactType.CORE_QUESTIONS -> buildString {
                append("# الأسئلة المحورية: $deckTitle\n\n")
                cards.take(15).forEachIndexed { i, c ->
                    append("**س${i + 1}:** ${c.front}\n*ج:* ${c.back}\n\n")
                }
            }
            ArtifactType.STUDY_PLAN -> buildString {
                append("# خطة دراسة المجموعة: $deckTitle\n\n")
                val total = cards.size
                append("- إجمالي البطاقات: **$total**\n")
                append("- الجلسة 1: حفظ ${(total / 3).coerceAtLeast(1)} بطاقات جديدة (20 دقيقة)\n")
                append("- الجلسة 2: استدعاء نشط واختبار قصير (20 دقيقة)\n")
                append("- الجلسة 3: مراجعة البطاقات الصعبة والمؤجلة قبل الامتحان (15 دقيقة)\n")
            }
            else -> buildString {
                append("# ${type.titleAr}: $deckTitle\n\n")
                cards.take(20).forEachIndexed { i, c ->
                    append("### ${i + 1}. ${c.front}\n${c.back}\n\n")
                }
            }
        }
        return GeneratedArtifactOutput(
            title = "${type.titleAr} — $deckTitle",
            contentMarkdown = markdown.trim(),
            citations = citations
        )
    }

    private fun extractSentences(chunks: List<DocumentChunkEntity>): List<String> {
        val seen = HashSet<String>()
        return chunks.flatMap { c ->
            c.text.split(Regex("[.؟!؛\n]+"))
                .map { it.trim() }
                .filter { it.length in 22..240 }
        }.filter { s ->
            seen.add(LocalRagEngine.normalizeForSearch(s).take(45))
        }
    }
}
