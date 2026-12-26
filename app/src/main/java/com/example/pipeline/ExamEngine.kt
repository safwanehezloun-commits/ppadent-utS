package com.example.pipeline

import com.example.data.local.db.ExamQuestionEntity
import com.example.domain.model.CardWithReview
import com.example.domain.model.ExamQuestionItem
import com.example.domain.model.QuestionKind
import org.json.JSONArray
import java.util.UUID

data class ExamGradingResult(
    val total: Int,
    val correct: Int,
    val wrongIds: List<String>,
    val weakPages: List<Int>,
    val perQuestionCorrect: Map<String, Boolean>
)

/**
 * Generates multi-type exam questions (MCQ, TRUE_FALSE, FILL_BLANK, SHORT_ANSWER, ORDERING)
 * from flashcards and grades responses with Arabic/Latin normalization.
 */
object ExamEngine {

    fun generateFromCards(
        cards: List<CardWithReview>,
        deckId: String?,
        subjectId: String?,
        targetCount: Int = 10,
        allowedKinds: Set<QuestionKind> = setOf(
            QuestionKind.MCQ,
            QuestionKind.TRUE_FALSE,
            QuestionKind.FILL_BLANK,
            QuestionKind.SHORT_ANSWER
        )
    ): List<ExamQuestionEntity> {
        if (cards.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val pool = cards.shuffled().take(targetCount.coerceIn(1, cards.size))
        val kinds = allowedKinds.ifEmpty { setOf(QuestionKind.MCQ) }.toList()

        return pool.mapIndexed { idx, card ->
            val kind = kinds[idx % kinds.size]
            val distractors = cards
                .filter { it.id != card.id && it.back.isNotBlank() }
                .shuffled()
                .map { it.back.trim() }
                .distinct()
                .take(3)

            when (kind) {
                QuestionKind.MCQ, QuestionKind.MULTI_SELECT -> {
                    val options = (distractors + card.back.trim()).distinct().shuffled()
                    ExamQuestionEntity(
                        id = UUID.randomUUID().toString(),
                        deckId = deckId,
                        subjectId = subjectId,
                        sourceId = null,
                        kind = QuestionKind.MCQ.key,
                        prompt = card.front.trim(),
                        optionsJson = JSONArray(options).toString(),
                        correctAnswersJson = JSONArray(listOf(card.back.trim())).toString(),
                        explanation = card.evidence.ifBlank { card.back.trim() },
                        sourcePage = card.sourcePage,
                        difficulty = card.difficulty.key,
                        createdAt = now
                    )
                }

                QuestionKind.TRUE_FALSE -> {
                    val makeTrue = idx % 2 == 0 || distractors.isEmpty()
                    val shown = if (makeTrue) card.back.trim() else distractors.first()
                    val answer = if (makeTrue) "صح" else "خطأ"
                    ExamQuestionEntity(
                        id = UUID.randomUUID().toString(),
                        deckId = deckId,
                        subjectId = subjectId,
                        sourceId = null,
                        kind = QuestionKind.TRUE_FALSE.key,
                        prompt = "هل العبارة التالية صحيحة؟\n${card.front.trim()} ← ${shown.take(120)}",
                        optionsJson = JSONArray(listOf("صح", "خطأ")).toString(),
                        correctAnswersJson = JSONArray(listOf(answer)).toString(),
                        explanation = "الصواب: ${card.back.trim()}",
                        sourcePage = card.sourcePage,
                        difficulty = card.difficulty.key,
                        createdAt = now
                    )
                }

                QuestionKind.FILL_BLANK -> {
                    val words = card.back.trim().split(Regex("\\s+")).filter { it.length >= 3 }
                    val targetWord = words.maxByOrNull { it.length } ?: card.back.trim().take(24)
                    val blanked = card.back.trim().replaceFirst(targetWord, "_______")
                    ExamQuestionEntity(
                        id = UUID.randomUUID().toString(),
                        deckId = deckId,
                        subjectId = subjectId,
                        sourceId = null,
                        kind = QuestionKind.FILL_BLANK.key,
                        prompt = "${card.front.trim()}\nأكمل الفراغ: $blanked",
                        optionsJson = "[]",
                        correctAnswersJson = JSONArray(listOf(targetWord)).toString(),
                        explanation = card.back.trim(),
                        sourcePage = card.sourcePage,
                        difficulty = card.difficulty.key,
                        createdAt = now
                    )
                }

                QuestionKind.ORDERING, QuestionKind.SHORT_ANSWER -> {
                    ExamQuestionEntity(
                        id = UUID.randomUUID().toString(),
                        deckId = deckId,
                        subjectId = subjectId,
                        sourceId = null,
                        kind = QuestionKind.SHORT_ANSWER.key,
                        prompt = card.front.trim(),
                        optionsJson = "[]",
                        correctAnswersJson = JSONArray(listOf(card.back.trim())).toString(),
                        explanation = card.evidence.ifBlank { card.back.trim() },
                        sourcePage = card.sourcePage,
                        difficulty = card.difficulty.key,
                        createdAt = now
                    )
                }
            }
        }
    }

    fun evaluateAnswer(question: ExamQuestionItem, rawUserAnswer: String): Boolean {
        val normUser = LocalRagEngine.normalizeForSearch(rawUserAnswer)
        if (normUser.isBlank()) return false
        val expectedList = question.correctAnswers
        if (expectedList.isEmpty()) return false

        return when (question.kind) {
            QuestionKind.MCQ, QuestionKind.TRUE_FALSE -> {
                expectedList.any { LocalRagEngine.normalizeForSearch(it) == normUser }
            }
            QuestionKind.FILL_BLANK -> {
                expectedList.any {
                    val exp = LocalRagEngine.normalizeForSearch(it)
                    exp == normUser || (normUser.length >= 3 && (exp.contains(normUser) || normUser.contains(exp)))
                }
            }
            QuestionKind.SHORT_ANSWER, QuestionKind.ORDERING, QuestionKind.MULTI_SELECT -> {
                val expected = LocalRagEngine.normalizeForSearch(expectedList.first())
                if (expected == normUser) return true
                val expTokens = LocalRagEngine.tokenize(expected).toSet()
                val usrTokens = LocalRagEngine.tokenize(normUser).toSet()
                if (expTokens.isEmpty()) return expected.contains(normUser)
                val overlap = expTokens.intersect(usrTokens).size.toFloat() / expTokens.size.toFloat()
                overlap >= 0.55f
            }
        }
    }

    fun gradeExam(
        questions: List<ExamQuestionItem>,
        answersByQuestionId: Map<String, String>
    ): ExamGradingResult {
        var correct = 0
        val wrongIds = mutableListOf<String>()
        val weakPages = mutableSetOf<Int>()
        val map = mutableMapOf<String, Boolean>()

        for (q in questions) {
            val userAns = answersByQuestionId[q.id].orEmpty()
            val ok = evaluateAnswer(q, userAns)
            map[q.id] = ok
            if (ok) {
                correct++
            } else {
                wrongIds += q.id
                if (q.sourcePage > 0) weakPages += q.sourcePage
            }
        }

        return ExamGradingResult(
            total = questions.size,
            correct = correct,
            wrongIds = wrongIds,
            weakPages = weakPages.sorted(),
            perQuestionCorrect = map
        )
    }
}
