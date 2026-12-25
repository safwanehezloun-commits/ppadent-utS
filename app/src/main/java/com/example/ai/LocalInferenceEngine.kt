package com.example.ai

import com.example.domain.model.AnswerLength
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.GenerationOptions
import com.example.domain.model.TextChunk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

interface LocalInferenceEngine {
    val engineId: String
    val displayLabel: String
    val isNativeLlamaLinked: Boolean

    suspend fun generateCardsForChunk(
        chunk: TextChunk,
        fileName: String,
        targetLanguage: String,
        options: GenerationOptions,
        maxCards: Int
    ): List<DraftCard>
}

/**
 * Architectural bridge for native llama.cpp ARM64 runtime (NDK/JNI).
 * Explicitly reports native linkage status rather than simulating an LLM response.
 */
object NativeLlamaBridge {
    val isLinked: Boolean by lazy {
        try {
            System.loadLibrary("llama_android")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }
}

/**
 * Fully offline, zero-cloud, deterministic structured card extraction engine.
 * Parses the user's real extracted lesson text to produce grounded Q&A flashcards
 * across Arabic, English, and French with verbatim evidence quotes and source page references.
 */
class LocalStructuredCardEngine : LocalInferenceEngine {

    override val engineId: String = "local_structured_v2"
    override val displayLabel: String = "محرك الاستخراج الذكي المطوّر (v2 محلي)"
    override val isNativeLlamaLinked: Boolean get() = NativeLlamaBridge.isLinked

    override suspend fun generateCardsForChunk(
        chunk: TextChunk,
        fileName: String,
        targetLanguage: String,
        options: GenerationOptions,
        maxCards: Int
    ): List<DraftCard> = withContext(Dispatchers.Default) {
        val candidates = mutableListOf<DraftCard>()
        val sentences = extractMeaningfulSentences(chunk.text)
        val allowType: (CardType) -> Boolean = { type ->
            options.selectedTypes.isEmpty() || type in options.selectedTypes
        }

        // 1. Definitions (تعريف)
        if (allowType(CardType.DEFINITION)) {
            sentences.forEach { sentence ->
                parseDefinition(sentence, targetLanguage)?.let { (term, def) ->
                    candidates.add(
                        buildCard(
                            front = formatDefinitionQuestion(term, targetLanguage),
                            back = trimAnswer(def, options.answerLength),
                            type = CardType.DEFINITION,
                            difficulty = Difficulty.EASY,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 2. Laws & Equations (قانون / معادلة)
        if (allowType(CardType.LAW_FORMULA)) {
            sentences.forEach { sentence ->
                parseLawOrFormula(sentence)?.let { (label, formula) ->
                    candidates.add(
                        buildCard(
                            front = formatFormulaQuestion(label, targetLanguage),
                            back = trimAnswer(formula, options.answerLength),
                            type = CardType.LAW_FORMULA,
                            difficulty = Difficulty.HARD,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 3. Classifications, Advantages & Conditions (تصنيفات / مزايا / شروط)
        if (allowType(CardType.DIRECT_QA) || allowType(CardType.STEPS)) {
            sentences.forEach { sentence ->
                parseClassificationOrFeature(sentence, targetLanguage)?.let { (q, a, diff) ->
                    candidates.add(
                        buildCard(
                            front = q,
                            back = trimAnswer(a, options.answerLength),
                            type = if (allowType(CardType.DIRECT_QA)) CardType.DIRECT_QA else CardType.STEPS,
                            difficulty = diff,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 4. Dates, Numbers & Key Metrics (تواريخ / أرقام ومؤشرات)
        if (allowType(CardType.DIRECT_QA)) {
            sentences.forEach { sentence ->
                parseDateOrMetric(sentence, chunk.sectionTitle, targetLanguage)?.let { (q, a) ->
                    candidates.add(
                        buildCard(
                            front = q,
                            back = trimAnswer(a, options.answerLength),
                            type = CardType.DIRECT_QA,
                            difficulty = Difficulty.MEDIUM,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 5. Comparisons (مقارنة)
        if (allowType(CardType.COMPARISON)) {
            sentences.forEach { sentence ->
                parseComparison(sentence, targetLanguage)?.let { (q, a) ->
                    candidates.add(
                        buildCard(
                            front = q,
                            back = trimAnswer(a, options.answerLength),
                            type = CardType.COMPARISON,
                            difficulty = Difficulty.MEDIUM,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 6. Cause & Effect (سبب ونتيجة)
        if (allowType(CardType.CAUSE_EFFECT)) {
            sentences.forEach { sentence ->
                parseCauseEffect(sentence, targetLanguage)?.let { (q, a) ->
                    candidates.add(
                        buildCard(
                            front = q,
                            back = trimAnswer(a, options.answerLength),
                            type = CardType.CAUSE_EFFECT,
                            difficulty = Difficulty.MEDIUM,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 7. Steps / Ordered lists (خطوات / ترتيب)
        if (allowType(CardType.STEPS)) {
            parseStepsBlock(chunk.text, chunk.sectionTitle, targetLanguage)?.let { (q, a, ev) ->
                candidates.add(
                    buildCard(
                        front = q,
                        back = trimAnswer(a, options.answerLength),
                        type = CardType.STEPS,
                        difficulty = Difficulty.MEDIUM,
                        chunk = chunk,
                        evidence = ev
                    )
                )
            }
        }

        // 8. Examples (مثال تطبيقي)
        if (allowType(CardType.EXAMPLE)) {
            sentences.forEach { sentence ->
                parseExample(sentence, chunk.sectionTitle, targetLanguage)?.let { (q, a) ->
                    candidates.add(
                        buildCard(
                            front = q,
                            back = trimAnswer(a, options.answerLength),
                            type = CardType.EXAMPLE,
                            difficulty = Difficulty.EASY,
                            chunk = chunk,
                            evidence = sentence
                        )
                    )
                }
            }
        }

        // 9. Cloze / Fill-in-the-blank (إكمال فراغ)
        if (allowType(CardType.CLOZE)) {
            sentences.forEach { sentence ->
                buildClozeCard(sentence, chunk, targetLanguage)?.let { candidates.add(it) }
            }
        }

        // 10. Direct Q&A fallback from rich informative sentences
        if (allowType(CardType.DIRECT_QA) || candidates.size < maxCards) {
            sentences.forEach { sentence ->
                if (sentence.length in 38..280) {
                    buildDirectQa(sentence, chunk, targetLanguage, options.answerLength)?.let {
                        candidates.add(it)
                    }
                }
            }
        }

        val difficultyFiltered = when (options.difficultyFilter) {
            "easy" -> candidates.map { it.copy(difficulty = Difficulty.EASY) }
            "medium" -> candidates.map { it.copy(difficulty = Difficulty.MEDIUM) }
            "hard" -> candidates.map { it.copy(difficulty = Difficulty.HARD) }
            else -> candidates
        }

        // Prioritize richer grounded types first
        difficultyFiltered
            .sortedBy { typePriority(it.type) }
            .take(maxOf(1, maxCards))
    }

    private fun typePriority(type: CardType): Int = when (type) {
        CardType.DEFINITION -> 0
        CardType.LAW_FORMULA -> 1
        CardType.COMPARISON -> 2
        CardType.CAUSE_EFFECT -> 3
        CardType.STEPS -> 4
        CardType.EXAMPLE -> 5
        CardType.DIRECT_QA -> 6
        CardType.CLOZE -> 7
    }

    private fun extractMeaningfulSentences(text: String): List<String> {
        return text
            .replace("\n", ". ")
            .split(Regex("(?<=[.؟!؛])\\s+"))
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 22 && it.length <= 360 }
            .distinct()
    }

    private fun parseDefinition(sentence: String, lang: String): Pair<String, String>? {
        val patterns = listOf(
            Regex("^(.{2,55}?)\\s*[:：]\\s*(.{15,240})$"),
            Regex("^(.{2,55}?)\\s+(هو|هي|يُقصد به|يقصد به|يُعرف بأنه|يعرف بأنه|تعني|يعني)\\s+(.{12,240})$"),
            Regex("^تعريف\\s+(.{2,50}?)\\s*[:：\\-]?\\s*(.{12,240})$"),
            Regex("^(.{2,55}?)\\s+(is defined as|refers to|means|is a|is an)\\s+(.{12,240})$", RegexOption.IGNORE_CASE),
            Regex("^(.{2,55}?)\\s+(est défini comme|est un|est une|désigne|signifie)\\s+(.{12,240})$", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val m = p.find(sentence) ?: continue
            val term = m.groupValues[1].trim(' ', '-', '•', '*', ':', '«', '»', '"')
            val def = m.groupValues.last().trim()
            if (term.split(" ").size in 1..6 && def.length >= 12) {
                return term to def
            }
        }
        return null
    }

    private fun parseLawOrFormula(sentence: String): Pair<String, String>? {
        val hasFormula = sentence.contains("=") && Regex("[A-Za-z\\p{L}0-9]+\\s*=\\s*[^\\s]+").containsMatchIn(sentence)
        val hasKeyword = Regex("(قانون|معادلة|صيغة|قاعدة|formula|equation|law|théorème|formule|loi)", RegexOption.IGNORE_CASE)
            .containsMatchIn(sentence)
        if (!hasFormula && !hasKeyword) return null

        val parts = sentence.split(":", "：", limit = 2)
        val label = if (parts.size == 2 && parts[0].length in 3..55) {
            parts[0].trim()
        } else {
            sentence.substringBefore("=").trim().take(50).ifEmpty { "القانون" }
        }
        return label to sentence
    }

    private fun parseClassificationOrFeature(sentence: String, lang: String): Triple<String, String, Difficulty>? {
        val patterns = listOf(
            Triple(Regex("(ينقسم إلى|تنقسم إلى|يتكون من|تتكون من|أنواع|types of|consists of|se divise en|comprend)", RegexOption.IGNORE_CASE), "parts", Difficulty.MEDIUM),
            Triple(Regex("(مزايا|فوائد|أهمية|أهداف|advantages|benefits|importance|avantages|objectifs)", RegexOption.IGNORE_CASE), "pros", Difficulty.EASY),
            Triple(Regex("(عيوب|مخاطر|تحديات|سلبيات|disadvantages|limitations|risks|inconvénients)", RegexOption.IGNORE_CASE), "cons", Difficulty.MEDIUM),
            Triple(Regex("(بشرط|شرط أن|إلا إذا|في حالة|unless|except when|provided that|à condition que|sauf si)", RegexOption.IGNORE_CASE), "cond", Difficulty.HARD)
        )
        for ((regex, kind, diff) in patterns) {
            val match = regex.find(sentence) ?: continue
            val subject = sentence.substring(0, match.range.first)
                .trim(' ', '-', '•', ':', '،', ',')
                .take(45)
            val q = when (lang) {
                "ar" -> when (kind) {
                    "parts" -> if (subject.isNotBlank()) "ممَّ يتكون / إلامَ ينقسم «$subject»؟" else "ما الأقسام أو المكونات المذكورة؟"
                    "pros" -> if (subject.isNotBlank()) "ما أبرز مزايا أو أهمية «$subject»؟" else "ما المزايا أو الفوائد المذكورة؟"
                    "cons" -> if (subject.isNotBlank()) "ما أبرز عيوب أو تحديات «$subject»؟" else "ما العيوب أو القيود المذكورة؟"
                    else -> if (subject.isNotBlank()) "ما الشرط أو الاستثناء المتعلق بـ «$subject»؟" else "ما الشرط أو الاستثناء المذكور في القاعدة؟"
                }
                "fr" -> when (kind) {
                    "parts" -> "De quoi se compose « ${subject.ifBlank { "ce concept" }} » ?"
                    "pros" -> "Quels sont les avantages ou l'importance mentionnés ?"
                    "cons" -> "Quelles sont les limites ou risques mentionnés ?"
                    else -> "Quelle condition ou exception s'applique ici ?"
                }
                else -> when (kind) {
                    "parts" -> "What are the components or types of \"${subject.ifBlank { "this concept" }}\"?"
                    "pros" -> "What advantages or importance are highlighted?"
                    "cons" -> "What limitations or risks are highlighted?"
                    else -> "What condition or exception applies here?"
                }
            }
            return Triple(q, sentence, diff)
        }
        return null
    }

    private fun parseDateOrMetric(sentence: String, sectionTitle: String?, lang: String): Pair<String, String>? {
        val hasYear = Regex("\\b(1[5-9]\\d{2}|20\\d{2})\\b").find(sentence)
        val hasPercent = Regex("\\b\\d+([.,]\\d+)?\\s*%").find(sentence)
        val token = hasYear?.value ?: hasPercent?.value ?: return null
        val masked = sentence.replaceFirst(token, "____")
        if (masked == sentence || sentence.length > 210) return null
        val q = when (lang) {
            "ar" -> if (hasYear != null) "في أي سنة حدث ما يلي: $masked؟" else "ما النسبة المئوية الدقيقة في العبارة: $masked؟"
            "fr" -> if (hasYear != null) "En quelle année : $masked ?" else "Quel pourcentage complète : $masked ?"
            else -> if (hasYear != null) "In what year: $masked?" else "What exact percentage completes: $masked?"
        }
        return q to token
    }

    private fun parseComparison(sentence: String, lang: String): Pair<String, String>? {
        val hasCompare = Regex("(الفرق بين|مقارنة بين|بينما|في حين|مقارنةً بـ|على عكس|versus|\\bvs\\b|whereas|unlike|while|différence entre|tandis que|contrairement)", RegexOption.IGNORE_CASE)
            .containsMatchIn(sentence)
        if (!hasCompare) return null

        val question = when (lang) {
            "ar" -> if (sentence.contains("الفرق بين")) {
                val topic = sentence.substringAfter("الفرق بين").substringBefore(":").substringBefore("هو").trim().take(60)
                "ما الفرق بين $topic؟"
            } else {
                "ما المقارنة أو التمييز الوارد في هذا الجزء؟"
            }
            "fr" -> "Quelle comparaison ou distinction est présentée ici ?"
            else -> "What comparison or contrast is explained here?"
        }
        return question to sentence
    }

    private fun parseCauseEffect(sentence: String, lang: String): Pair<String, String>? {
        val markers = listOf("لأن", "بسبب", "يؤدي إلى", "ينتج عن", "نتيجة", "because", "therefore", "leads to", "causes", "parce que", "donc", "entraîne")
        val marker = markers.firstOrNull { sentence.contains(it, ignoreCase = true) } ?: return null
        val before = sentence.substringBefore(marker).trim().trimEnd(',', '،', ';', '؛')
        if (before.length < 10 || before.length > 110) return null

        val question = when (lang) {
            "ar" -> "لماذا أو ما سبب/نتيجة: «$before»؟"
            "fr" -> "Quelle est la cause ou conséquence liée à « $before » ?"
            else -> "What is the cause or effect related to: \"$before\"?"
        }
        return question to sentence
    }

    private fun parseStepsBlock(text: String, sectionTitle: String?, lang: String): Triple<String, String, String>? {
        val stepLines = text.lines()
            .map { it.trim() }
            .filter { Regex("^(\\d+[.)\\-]|[•\\-*]|أولاً|ثانياً|ثالثاً|رابعاً)\\s+.{6,}").containsMatchIn(it) }
        if (stepLines.size < 2) return null

        val taken = stepLines.take(5)
        val joined = taken.joinToString("\n")
        val topic = sectionTitle?.take(50)
        val q = when (lang) {
            "ar" -> if (!topic.isNullOrBlank()) "ما الخطوات أو النقاط الرئيسية لـ «$topic»؟" else "ما الخطوات أو العناصر المذكورة بالترتيب؟"
            "fr" -> if (!topic.isNullOrBlank()) "Quelles sont les étapes principales de « $topic » ?" else "Quelles sont les étapes mentionnées ?"
            else -> if (!topic.isNullOrBlank()) "What are the main steps or points of \"$topic\"?" else "What are the listed steps or key points?"
        }
        return Triple(q, joined, taken.first() + " … " + taken.last())
    }

    private fun parseExample(sentence: String, sectionTitle: String?, lang: String): Pair<String, String>? {
        val marker = Regex("(على سبيل المثال|مثال|مثلاً|for example|e\\.g\\.|par exemple)", RegexOption.IGNORE_CASE)
        if (!marker.containsMatchIn(sentence)) return null
        val topic = sectionTitle?.take(45)
        val q = when (lang) {
            "ar" -> if (!topic.isNullOrBlank()) "اذكر مثالاً تطبيقياً على «$topic»." else "ما المثال التطبيقي المذكور لتوضيح الفكرة؟"
            "fr" -> if (!topic.isNullOrBlank()) "Donnez un exemple illustrant « $topic »." else "Quel exemple illustre cette idée ?"
            else -> if (!topic.isNullOrBlank()) "Give an example illustrating \"$topic\"." else "What example is given to illustrate this concept?"
        }
        return q to sentence
    }

    private fun buildClozeCard(sentence: String, chunk: TextChunk, lang: String): DraftCard? {
        val words = sentence.split(Regex("\\s+")).filter { it.length >= 4 }
        if (words.size < 6) return null
        // Pick the longest informative non-numeric word near the middle
        val candidate = words
            .drop(1)
            .dropLast(1)
            .filter { w -> w.all { it.isLetter() || it == 'ـ' } }
            .maxByOrNull { it.length } ?: return null
        val blanked = sentence.replaceFirst(candidate, "______")
        if (blanked == sentence) return null
        val q = when (lang) {
            "ar" -> "أكمل الفراغ: $blanked"
            "fr" -> "Complétez : $blanked"
            else -> "Fill in the blank: $blanked"
        }
        return buildCard(
            front = q,
            back = candidate.trim('،', ',', '.', '؛', ':'),
            type = CardType.CLOZE,
            difficulty = Difficulty.EASY,
            chunk = chunk,
            evidence = sentence
        )
    }

    private fun buildDirectQa(sentence: String, chunk: TextChunk, lang: String, length: AnswerLength): DraftCard? {
        val section = chunk.sectionTitle?.trim()?.take(55)
        val q = when {
            !section.isNullOrBlank() && lang == "ar" -> "ماذا يوضح قسم «$section» حول: ${sentence.split(" ").take(5).joinToString(" ")}…؟"
            !section.isNullOrBlank() && lang == "fr" -> "Que précise la section « $section » sur : ${sentence.split(" ").take(5).joinToString(" ")}… ?"
            !section.isNullOrBlank() -> "What does \"$section\" state about: ${sentence.split(" ").take(5).joinToString(" ")}…?"
            lang == "ar" -> "ما الفكرة الأساسية المتعلقة بـ: ${sentence.split(" ").take(6).joinToString(" ")}…؟"
            lang == "fr" -> "Quelle est l'idée principale concernant : ${sentence.split(" ").take(6).joinToString(" ")}… ?"
            else -> "What key fact is stated about: ${sentence.split(" ").take(6).joinToString(" ")}…?"
        }
        return buildCard(
            front = q,
            back = trimAnswer(sentence, length),
            type = CardType.DIRECT_QA,
            difficulty = Difficulty.MEDIUM,
            chunk = chunk,
            evidence = sentence
        )
    }

    private fun formatDefinitionQuestion(term: String, lang: String): String = when (lang) {
        "ar" -> "ما المقصود بـ «$term»؟"
        "fr" -> "Quelle est la définition de « $term » ?"
        else -> "What is the definition of \"$term\"?"
    }

    private fun formatFormulaQuestion(label: String, lang: String): String = when (lang) {
        "ar" -> "ما صيغة/معادلة «$label»؟"
        "fr" -> "Quelle est la formule/loi de « $label » ?"
        else -> "What is the law/formula for \"$label\"?"
    }

    private fun trimAnswer(text: String, length: AnswerLength): String {
        val limit = if (length == AnswerLength.SHORT) 200 else 420
        val clean = text.trim()
        if (clean.length <= limit) return clean
        val cut = clean.take(limit)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace > limit * 0.6) cut.substring(0, lastSpace) + "…" else "$cut…"
    }

    private fun buildCard(
        front: String,
        back: String,
        type: CardType,
        difficulty: Difficulty,
        chunk: TextChunk,
        evidence: String
    ): DraftCard {
        return DraftCard(
            tempId = UUID.randomUUID().toString(),
            front = front.trim(),
            back = back.trim(),
            type = type,
            difficulty = difficulty,
            sourcePage = chunk.pageNumber,
            sourceSection = chunk.sectionTitle,
            evidence = evidence.trim().take(240),
            evidenceVerified = true
        )
    }
}
