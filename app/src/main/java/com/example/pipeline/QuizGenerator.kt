package com.example.pipeline

import com.example.domain.model.CardWithReview
import kotlin.random.Random

enum class QuizMode(val key: String, val labelAr: String) {
    MCQ("mcq", "اختيار متعدد"),
    TYPING("typing", "كتابة الإجابة")
}

data class QuizQuestion(
    val card: CardWithReview,
    val prompt: String,
    val correctAnswer: String,
    val options: List<String>
)

data class TypingEvaluation(
    val isCorrect: Boolean,
    val isClose: Boolean,
    val similarity: Float
)

object QuizGenerator {

    fun buildQuestions(
        cards: List<CardWithReview>,
        shuffle: Boolean = true,
        random: Random = Random.Default
    ): List<QuizQuestion> {
        if (cards.isEmpty()) return emptyList()
        val ordered = if (shuffle) cards.shuffled(random) else cards
        return ordered.map { card ->
            val distractors = pickDistractors(card, cards, count = 3, random = random)
            val allOptions = (listOf(card.back.trim()) + distractors).distinct().shuffled(random)
            QuizQuestion(
                card = card,
                prompt = card.front.trim(),
                correctAnswer = card.back.trim(),
                options = allOptions
            )
        }
    }

    private fun pickDistractors(
        target: CardWithReview,
        pool: List<CardWithReview>,
        count: Int,
        random: Random
    ): List<String> {
        val targetNorm = normalizeText(target.back)
        val candidates = pool
            .filter { it.id != target.id }
            .filter { it.back.isNotBlank() && normalizeText(it.back) != targetNorm }
            .distinctBy { normalizeText(it.back) }

        val sameSectionAndType = candidates.filter {
            !target.sourceSection.isNullOrBlank() && it.sourceSection == target.sourceSection && it.type == target.type
        }.shuffled(random)
        val sameType = candidates.filter { it.type == target.type && it !in sameSectionAndType }.shuffled(random)
        val sameSection = candidates.filter {
            !target.sourceSection.isNullOrBlank() && it.sourceSection == target.sourceSection &&
                it !in sameSectionAndType && it !in sameType
        }.shuffled(random)
        val rest = candidates.filter {
            it !in sameSectionAndType && it !in sameType && it !in sameSection
        }.shuffled(random)

        return (sameSectionAndType + sameType + sameSection + rest)
            .take(count)
            .map { it.back.trim() }
    }

    fun evaluateTypedAnswer(userInput: String, expected: String): TypingEvaluation {
        val u = normalizeText(userInput)
        val e = normalizeText(expected)
        if (u.isEmpty() || e.isEmpty()) {
            return TypingEvaluation(isCorrect = false, isClose = false, similarity = 0f)
        }
        if (u == e) {
            return TypingEvaluation(isCorrect = true, isClose = false, similarity = 1f)
        }
        val expectedTokens = e.split(" ").filter { it.length >= 2 }.toSet()
        val userTokens = u.split(" ").filter { it.length >= 2 }.toSet()
        val tokenRecall = if (expectedTokens.isNotEmpty() && userTokens.isNotEmpty()) {
            expectedTokens.intersect(userTokens).size.toFloat() / expectedTokens.size.toFloat()
        } else 0f

        val editSim = 1f - (levenshtein(u.take(120), e.take(120)).toFloat() /
            maxOf(u.take(120).length, e.take(120).length).coerceAtLeast(1))
        val similarity = maxOf(editSim, tokenRecall * 0.96f).coerceIn(0f, 1f)

        val substringMatch = (u.length >= 4 && e.contains(u) && u.length.toFloat() / e.length >= 0.6f)
        val isCorrect = similarity >= 0.78f || substringMatch
        val isClose = !isCorrect && similarity >= 0.52f
        return TypingEvaluation(isCorrect = isCorrect, isClose = isClose, similarity = similarity)
    }

    fun normalizeText(input: String): String {
        val withoutTashkeel = input.replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
        return withoutTashkeel
            .lowercase()
            .replace(Regex("[أإآٱ]"), "ا")
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
