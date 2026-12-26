package com.example.util

import com.example.data.local.db.ReviewLogEntity
import com.example.domain.model.AnalyticsSnapshot
import com.example.domain.model.CardWithReview
import com.example.domain.model.DailyActivityPoint
import com.example.domain.model.DeckSummary
import com.example.domain.model.ExamAttemptSummary
import com.example.domain.model.RecallStatus
import com.example.domain.model.SubjectMasteryPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Separates activity (volume of reviews) from real coverage, retention accuracy, and mastery.
 */
object AnalyticsCalculator {

    fun compute(
        decks: List<DeckSummary>,
        cards: List<CardWithReview>,
        reviewLogs: List<ReviewLogEntity>,
        attempts: List<ExamAttemptSummary>,
        nowMillis: Long = System.currentTimeMillis()
    ): AnalyticsSnapshot {
        val totalCards = cards.size
        val reviewedCards = cards.count { it.recallStatus != RecallStatus.NEW }
        val knownCards = cards.count { it.recallStatus == RecallStatus.KNOWN }
        val dueNow = decks.sumOf { it.dueCount }

        val recentCutoff = nowMillis - 14L * 24L * 60L * 60L * 1000L
        val recentLogs = reviewLogs.filter { it.reviewedAt >= recentCutoff }
        val recentAccuracy = if (recentLogs.isEmpty()) {
            if (reviewedCards == 0) 0 else ((knownCards * 100f) / reviewedCards).toInt()
        } else {
            ((recentLogs.count { it.wasCorrect } * 100f) / recentLogs.size).toInt()
        }

        val coveragePct = if (totalCards == 0) 0 else ((reviewedCards * 100f) / totalCards).toInt()
        val masteryPct = if (totalCards == 0) 0 else ((knownCards * 100f) / totalCards).toInt()

        val completedExams = attempts.filter { it.isCompleted }
        val avgExam = if (completedExams.isEmpty()) 0 else {
            completedExams.map { it.scorePercent }.average().toInt()
        }

        val studyMinutesEst = ((reviewLogs.size * 0.45) + (completedExams.sumOf { it.elapsedSeconds } / 60.0)).toInt()

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val formatter = DateTimeFormatter.ofPattern("MM/dd")
        val logsByDate = reviewLogs.groupBy {
            Instant.ofEpochMilli(it.reviewedAt).atZone(zone).toLocalDate()
        }
        val dailyPoints = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val logsForDay = logsByDate[day].orEmpty()
            DailyActivityPoint(
                label = day.format(formatter),
                reviewCount = logsForDay.size,
                correctCount = logsForDay.count { it.wasCorrect }
            )
        }

        val deckMastery = decks.take(6).map { d ->
            val logsForDeck = reviewLogs.filter { it.deckId == d.id }
            val retention = if (logsForDeck.isEmpty()) d.masteryRatio else {
                logsForDeck.count { it.wasCorrect }.toFloat() / logsForDeck.size.toFloat()
            }
            SubjectMasteryPoint(
                label = d.title.take(16),
                cardCount = d.cardCount,
                masteryRatio = d.masteryRatio,
                retentionRatio = retention
            )
        }

        val weakCards = cards
            .filter { it.recallStatus == RecallStatus.NEEDS_REVIEW || (it.reviewCount == 0 && it.recallStatus != RecallStatus.KNOWN) }
            .sortedWith(compareByDescending<CardWithReview> { it.recallStatus == RecallStatus.NEEDS_REVIEW }.thenBy { it.reviewCount })
            .take(8)

        return AnalyticsSnapshot(
            totalCards = totalCards,
            reviewedCardsCount = reviewedCards,
            knownCardsCount = knownCards,
            dueNowCount = dueNow,
            totalReviewsLogged = reviewLogs.size,
            recentAccuracyPercent = recentAccuracy,
            coveragePercent = coveragePct,
            masteryPercent = masteryPct,
            avgExamScorePercent = avgExam,
            completedExamsCount = completedExams.size,
            activeStudyMinutesEstimate = studyMinutesEst,
            dailyActivity = dailyPoints,
            deckMastery = deckMastery,
            weakCards = weakCards
        )
    }
}
