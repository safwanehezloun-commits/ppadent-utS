package com.example.pipeline

import com.example.domain.model.CardType
import com.example.domain.model.CardWithReview
import com.example.domain.model.MindMapBranch
import com.example.domain.model.MindMapData
import com.example.domain.model.MindMapGrouping
import com.example.domain.model.MindMapLeaf
import com.example.domain.model.RecallStatus

object MindMapGenerator {

    fun build(
        deckId: String,
        deckTitle: String,
        cards: List<CardWithReview>,
        grouping: MindMapGrouping = MindMapGrouping.AUTO_SECTION
    ): MindMapData {
        if (cards.isEmpty()) {
            return MindMapData(
                deckId = deckId,
                rootTitle = deckTitle,
                grouping = grouping,
                branches = emptyList(),
                totalCards = 0,
                knownCards = 0
            )
        }

        val effectiveGrouping = if (grouping == MindMapGrouping.AUTO_SECTION) {
            val distinctSections = cards.mapNotNull { it.sourceSection?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .distinct()
            if (distinctSections.size >= 2) MindMapGrouping.AUTO_SECTION else MindMapGrouping.BY_TYPE
        } else grouping

        val grouped: LinkedHashMap<String, MutableList<Pair<Int, CardWithReview>>> = LinkedHashMap()
        cards.forEachIndexed { index, card ->
            val key = when (effectiveGrouping) {
                MindMapGrouping.AUTO_SECTION -> {
                    val sec = card.sourceSection?.trim().orEmpty()
                    if (sec.isNotEmpty()) sec else "صفحة ${card.sourcePage}"
                }
                MindMapGrouping.BY_TYPE -> typeLabelAr(card.type)
                MindMapGrouping.BY_MASTERY -> when (card.recallStatus) {
                    RecallStatus.NEEDS_REVIEW -> "تحتاج إعادة"
                    RecallStatus.NEW -> "جديدة لم تُدرس"
                    RecallStatus.KNOWN -> "متقنة"
                    RecallStatus.SKIPPED -> "مؤجلة / متخطاة"
                }
            }
            grouped.getOrPut(key) { mutableListOf() }.add(index to card)
        }

        // Keep mind map crisp: cap at 12 visible branches by folding tiny trailing sections if needed
        val branchesList = grouped.entries.mapIndexed { branchIdx, (title, items) ->
            MindMapBranch(
                id = "branch_${effectiveGrouping.key}_$branchIdx",
                title = shortenLabel(title, 34),
                colorIndex = branchIdx,
                leaves = items.map { (idx, card) ->
                    MindMapLeaf(
                        cardId = card.id,
                        label = buildConciseNodeLabel(card),
                        fullQuestion = card.front,
                        fullAnswer = card.back,
                        evidence = card.evidence,
                        sourcePage = card.sourcePage,
                        sourceSection = card.sourceSection,
                        type = card.type,
                        status = card.recallStatus,
                        isFavorite = card.isFavorite,
                        cardIndex = idx
                    )
                }
            )
        }

        return MindMapData(
            deckId = deckId,
            rootTitle = deckTitle,
            grouping = effectiveGrouping,
            branches = branchesList,
            totalCards = cards.size,
            knownCards = cards.count { it.recallStatus == RecallStatus.KNOWN }
        )
    }

    private fun buildConciseNodeLabel(card: CardWithReview): String {
        val cleaned = card.front
            .replace(Regex("^(ما هو|ما هي|عرّف|وضح|اذكر|اشرح|كيف|لماذا|متى|ما الفرق بين)\\s+"), "")
            .replace(Regex("[؟?]+$"), "")
            .trim()
            .ifEmpty { card.front.trim() }
        return shortenLabel(cleaned, 30)
    }

    private fun shortenLabel(text: String, maxChars: Int): String {
        val singleLine = text.replace(Regex("\\s+"), " ").trim()
        return if (singleLine.length <= maxChars) singleLine
        else singleLine.take(maxChars - 1).trimEnd() + "…"
    }

    fun typeLabelAr(type: CardType): String = when (type) {
        CardType.DEFINITION -> "التعاريف والمفاهيم"
        CardType.LAW_FORMULA -> "القوانين والمعادلات"
        CardType.DIRECT_QA -> "أسئلة مباشرة"
        CardType.CLOZE -> "إكمال الفراغات"
        CardType.COMPARISON -> "المقارنات والفروق"
        CardType.CAUSE_EFFECT -> "الأسباب والنتائج"
        CardType.STEPS -> "الخطوات والمراحل"
        CardType.EXAMPLE -> "الأمثلة والتطبيقات"
    }
}
