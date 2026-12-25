package com.example.domain.model

enum class MindMapGrouping(val key: String, val labelAr: String) {
    AUTO_SECTION("section", "حسب المحاور"),
    BY_TYPE("type", "حسب النوع"),
    BY_MASTERY("mastery", "حسب الإتقان")
}

data class MindMapLeaf(
    val cardId: String,
    val label: String,
    val fullQuestion: String,
    val fullAnswer: String,
    val evidence: String,
    val sourcePage: Int,
    val sourceSection: String?,
    val type: CardType,
    val status: RecallStatus,
    val isFavorite: Boolean,
    val cardIndex: Int
)

data class MindMapBranch(
    val id: String,
    val title: String,
    val colorIndex: Int,
    val leaves: List<MindMapLeaf>
) {
    val totalCount: Int get() = leaves.size
    val knownCount: Int get() = leaves.count { it.status == RecallStatus.KNOWN }
    val masteryRatio: Float get() = if (totalCount == 0) 0f else knownCount.toFloat() / totalCount.toFloat()
}

data class MindMapData(
    val deckId: String,
    val rootTitle: String,
    val grouping: MindMapGrouping,
    val branches: List<MindMapBranch>,
    val totalCards: Int,
    val knownCards: Int
) {
    val masteryRatio: Float get() = if (totalCards == 0) 0f else knownCards.toFloat() / totalCards.toFloat()

    fun toMarkdownOutline(): String = buildString {
        appendLine("# $rootTitle")
        appendLine()
        branches.forEach { branch ->
            val pct = (branch.masteryRatio * 100).toInt()
            appendLine("## ${branch.title} (${branch.knownCount}/${branch.totalCount} • $pct%)")
            branch.leaves.forEach { leaf ->
                val mark = when (leaf.status) {
                    RecallStatus.KNOWN -> "[x]"
                    RecallStatus.NEEDS_REVIEW -> "[!]"
                    else -> "[ ]"
                }
                val fav = if (leaf.isFavorite) " ★" else ""
                appendLine("- $mark ${leaf.fullQuestion}$fav (ص ${leaf.sourcePage})")
                appendLine("  - ${leaf.fullAnswer}")
            }
            appendLine()
        }
    }.trim()
}
