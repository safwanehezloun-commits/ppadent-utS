package com.example.ai

import com.example.data.local.db.DocumentChunkEntity
import com.example.domain.model.CitationRef
import com.example.domain.model.ProvenanceBadge
import com.example.domain.model.TutorActionMode
import com.example.pipeline.LocalRagEngine

data class TutorReply(
    val content: String,
    val provenance: ProvenanceBadge,
    val citations: List<CitationRef>
)

/**
 * Strictly source-scoped local Tutor engine. Never pulls chunks outside the provided sourceIds.
 * Clearly marks provenance: GROUNDED_SOURCE, INSUFFICIENT_EVIDENCE, or LOCAL_METHODIC.
 */
object GroundedTutorEngine {

    fun reply(
        userQuery: String,
        mode: TutorActionMode,
        scopedChunks: List<DocumentChunkEntity>,
        sourceNamesById: Map<String, String>
    ): TutorReply {
        // 1. Math & Physics deterministic solver works cleanly in MATH_SOLVE mode or when formula detected
        if (mode == TutorActionMode.MATH_SOLVE) {
            val math = MathStepSolver.trySolve(userQuery)
            if (math != null && math.isSolved) {
                val body = buildString {
                    append("**${math.title}**\n\n")
                    math.steps.forEach { append(it).append('\n') }
                    append("\n**النتيجة النهائية:** ").append(math.finalAnswer)
                }
                val refs = LocalRagEngine.retrieve(userQuery, scopedChunks, sourceNamesById, topK = 2, minScore = 0.6f)
                return TutorReply(body, ProvenanceBadge.LOCAL_METHODIC, refs)
            }
            return TutorReply(
                content = "أدخل معادلة واضحة مثل:\n• 2x + 6 = 14\n• x^2 - 5x + 6 = 0\n• (12 + 8) * 3\n• 15% من 200\n• m=4 a=9.8",
                provenance = ProvenanceBadge.LOCAL_METHODIC,
                citations = emptyList()
            )
        }

        // Also intercept obvious math questions in ASK mode
        if (mode == TutorActionMode.ASK && looksLikePureMath(userQuery)) {
            MathStepSolver.trySolve(userQuery)?.let { math ->
                val body = buildString {
                    append("**${math.title}**\n\n")
                    math.steps.forEach { append(it).append('\n') }
                    append("\n**النتيجة:** ").append(math.finalAnswer)
                }
                return TutorReply(body, ProvenanceBadge.LOCAL_METHODIC, emptyList())
            }
        }

        if (scopedChunks.isEmpty()) {
            return TutorReply(
                content = "لم يتم اختيار مصدر مفهرس بعد. اختر ملفاً أو أكثر من الأعلى أولاً، أو استخدم وضع «حل مسألة خطوة بخطوة» للمعادلات الرياضية والفيزيائية.",
                provenance = ProvenanceBadge.INSUFFICIENT_EVIDENCE,
                citations = emptyList()
            )
        }

        val hits = LocalRagEngine.retrieve(
            query = userQuery,
            chunks = scopedChunks,
            sourceNamesById = sourceNamesById,
            topK = 4,
            minScore = 0.35f
        )

        if (hits.isEmpty()) {
            return TutorReply(
                content = "لم أعثر على دليل مباشر وموثوق داخل المصادر المحددة للإجابة عن «${userQuery.trim()}».\n\nجرّب:\n• صياغة السؤال بكلمات مفتاحية أقرب لنص الدرس.\n• تحديد مصدر إضافي من شريط المصادر.\n• التحقق من أن الملف لا يحتوي صفحات نصها منخفض.",
                provenance = ProvenanceBadge.INSUFFICIENT_EVIDENCE,
                citations = emptyList()
            )
        }

        val lead = hits.first()
        val supportingPoints = extractKeySentences(hits, maxSentences = 4)

        val content = when (mode) {
            TutorActionMode.SOCRATIC -> buildString {
                val hintTopic = lead.sectionTitle ?: "هذه الفقرة في صفحة ${lead.pageNumber}"
                append("لنصل للإجابة معاً بخطوة تفكير هادئة:\n\n")
                append("1. **تلميح من مصدرك ($hintTopic):** لاحظ أن النص يشير إلى:\n> «${supportingPoints.firstOrNull() ?: lead.excerpt.take(150)}»\n\n")
                append("2. **سؤال توجيهي لك:** بناءً على هذا المقتطف، كيف تفسّر العلاقة الأساسية أو السبب الذي يربط هذه الفكرة بسؤالك؟ اكتب محاولتك وسأصححها معك فوراً.")
            }

            TutorActionMode.SIMPLE_EXPLAIN -> buildString {
                append("**شرح مبسط اعتماداً على مصادرك:**\n\n")
                append("الفكرة الأساسية في صفحة ${lead.pageNumber}")
                if (!lead.sectionTitle.isNullOrBlank()) append(" (${lead.sectionTitle})")
                append(" هي:\n")
                supportingPoints.forEach { append("• ").append(it).append('\n') }
                append("\n**خلاصة سريعة:** ركّز على ربط المصطلح بالمثال أو الشرط المذكور في نفس الصفحة لتثبيت الفهم.")
            }

            TutorActionMode.COMPARE -> buildString {
                append("**نقاط المقارنة المستخرجة من المصادر المحددة:**\n\n")
                hits.take(3).forEachIndexed { i, ref ->
                    append("${i + 1}. **${ref.sectionTitle ?: "محور ${i + 1}"}** (ص ${ref.pageNumber}):\n")
                    append("   ${ref.excerpt}\n\n")
                }
                append("انظر إلى الفروق في التعريف أو الشروط أو الاستخدام بين النقاط أعلاه.")
            }

            TutorActionMode.DEFINE_TERM -> buildString {
                append("**تعريف موثق من المصدر:**\n\n")
                append("${supportingPoints.firstOrNull() ?: lead.excerpt}\n")
                if (supportingPoints.size > 1) {
                    append("\n**تفصيل إضافي:**\n")
                    supportingPoints.drop(1).take(2).forEach { append("• ").append(it).append('\n') }
                }
                append("\n*المرجع:* ${lead.sourceName} — صفحة ${lead.pageNumber}")
            }

            else -> buildString {
                append("بناءً على المصادر المحددة:\n\n")
                supportingPoints.forEach { append("• ").append(it).append('\n') }
                append("\nتم إسناد هذه الإجابة إلى ${hits.size} مقتطف من صفحاتك.")
            }
        }

        return TutorReply(
            content = content,
            provenance = ProvenanceBadge.GROUNDED_SOURCE,
            citations = hits
        )
    }

    private fun looksLikePureMath(query: String): Boolean {
        val q = query.trim()
        return Regex("[0-9]+\\s*[+\\-*/^=]\\s*[0-9xX]").containsMatchIn(q) ||
            q.contains("x^2", ignoreCase = true) ||
            q.contains("% من")
    }

    private fun extractKeySentences(hits: List<CitationRef>, maxSentences: Int): List<String> {
        val seen = HashSet<String>()
        val result = mutableListOf<String>()
        for (hit in hits) {
            val parts = hit.excerpt
                .split(Regex("[.؟!؛\n]+"))
                .map { it.trim() }
                .filter { it.length >= 20 }
            for (p in parts) {
                val key = LocalRagEngine.normalizeForSearch(p).take(40)
                if (seen.add(key)) {
                    result += p
                    if (result.size >= maxSentences) return result
                }
            }
            if (parts.isEmpty() && hit.excerpt.isNotBlank() && result.size < maxSentences) {
                result += hit.excerpt
            }
        }
        return result
    }
}
