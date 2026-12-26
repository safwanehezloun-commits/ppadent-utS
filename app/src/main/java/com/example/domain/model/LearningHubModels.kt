package com.example.domain.model

enum class ResourceProfile(
    val key: String,
    val labelAr: String,
    val subtitleAr: String
) {
    PERFORMANCE_12GB(
        key = "performance_12gb",
        labelAr = "أداء عالٍ (12GB RAM)",
        subtitleAr = "مسارات متوازية وسياق أكبر لتحسين استغلال ذاكرة الهاتف"
    ),
    POWER_SAVER(
        key = "power_saver",
        labelAr = "توفير الطاقة والذاكرة",
        subtitleAr = "مسار واحد هادئ، سياق مضغوط، وتوصية بالنماذج الخفيفة"
    )
}

enum class SourceStatus(val key: String, val labelAr: String) {
    PENDING("pending", "قيد الانتظار"),
    EXTRACTING("extracting", "جاري الاستخراج"),
    INDEXED("indexed", "مفهرس وجاهز"),
    READY("ready", "جاهز"),
    LOW_TEXT("low_text", "نص منخفض"),
    ERROR("error", "خطأ");

    companion object {
        fun fromKey(key: String?): SourceStatus =
            entries.firstOrNull { it.key == key } ?: READY
    }
}

enum class ArtifactType(
    val key: String,
    val titleAr: String,
    val subtitleAr: String,
    val shortBadgeAr: String
) {
    SUMMARY("summary", "ملخص منظم", "أهم الأفكار مقسمة بنقاط متسلسلة", "ملخص"),
    ORGANIZED_NOTES("organized_notes", "ملاحظات مرتبة", "هيكل دراسي جاهز للمراجعة والتعديل", "ملاحظات"),
    GLOSSARY("glossary", "قاموس المصطلحات", "التعريفات والمصطلحات الأساسية", "قاموس"),
    FORMULA_SHEET("formula_sheet", "ورقة القوانين", "المعادلات والصيغ والعلاقات العلمية", "قوانين"),
    COMPARISON_TABLE("comparison_table", "جدول مقارنة", "مقارنة الفروق والمميزات بين المفاهيم", "مقارنة"),
    REVISION_SHEET("revision_sheet", "ورقة ليلة الامتحان", "مكثفة في صفحة مركزة للحفظ السريع", "مراجعة"),
    CORE_QUESTIONS("core_questions", "الأسئلة المحورية", "أسئلة متوقعة وإجاباتها المرجعية", "أسئلة"),
    STUDY_PLAN("study_plan", "خطة دراسة للمادة", "تقسيم زمني ذكي للمحاور والمراجعة", "خطة");

    companion object {
        fun fromKey(key: String?): ArtifactType =
            entries.firstOrNull { it.key == key } ?: SUMMARY
    }
}

enum class TutorActionMode(
    val key: String,
    val labelAr: String,
    val hintAr: String
) {
    ASK("ask", "اسأل المصدر", "إجابة مسنودة بمقتطفات صفحاتك"),
    SIMPLE_EXPLAIN("simple_explain", "اشرح ببساطة", "تبسيط الفكرة مع مثال توضيحي"),
    SOCRATIC("socratic", "المدرس السقراطي", "سؤال توجيهي يقودك للاستنتاج بنفسك"),
    COMPARE("compare", "قارن بين مفهومين", "إبراز أوجه الشبه والاختلاف"),
    DEFINE_TERM("define_term", "عرّف المصطلح", "تعريف دقيق مع المرجع"),
    MATH_SOLVE("math_solve", "حل مسألة خطوة بخطوة", "رياضيات وفيزياء مع تبرير كل خطوة");

    companion object {
        fun fromKey(key: String?): TutorActionMode =
            entries.firstOrNull { it.key == key } ?: ASK
    }
}

enum class ProvenanceBadge(
    val key: String,
    val labelAr: String
) {
    GROUNDED_SOURCE("grounded_source", "مسنود بالمصدر"),
    INSUFFICIENT_EVIDENCE("insufficient_evidence", "نقص دليل في المصدر"),
    LOCAL_METHODIC("local_methodic", "تحليل منهجي محلي");

    companion object {
        fun fromKey(key: String?): ProvenanceBadge =
            entries.firstOrNull { it.key == key } ?: LOCAL_METHODIC
    }
}

enum class QuestionKind(
    val key: String,
    val labelAr: String
) {
    MCQ("mcq", "اختيار من متعدد"),
    MULTI_SELECT("multi_select", "اختيار متعدد"),
    TRUE_FALSE("true_false", "صح أو خطأ"),
    FILL_BLANK("fill_blank", "أكمل الفراغ"),
    SHORT_ANSWER("short_answer", "إجابة قصيرة"),
    ORDERING("ordering", "ترتيب خطوات");

    companion object {
        fun fromKey(key: String?): QuestionKind =
            entries.firstOrNull { it.key == key } ?: MCQ
    }
}

enum class JobQueueState(val key: String, val labelAr: String) {
    QUEUED("queued", "في الانتظار"),
    PREPARING("preparing", "جاري التحضير"),
    RUNNING("running", "قيد التنفيذ"),
    VALIDATING("validating", "التحقق من الجودة"),
    COMPLETED("completed", "مكتمل"),
    PAUSED("paused", "متوقف مؤقتاً"),
    FAILED("failed", "فشل"),
    CANCELLED("cancelled", "ملغى")
}

data class OrchestratorJob(
    val id: String,
    val title: String,
    val kindLabel: String,
    val state: JobQueueState,
    val progressPercent: Int = 0,
    val detail: String = "",
    val profileUsed: ResourceProfile = ResourceProfile.PERFORMANCE_12GB,
    val updatedAt: Long = System.currentTimeMillis()
)

data class CitationRef(
    val sourceId: String,
    val sourceName: String,
    val pageNumber: Int,
    val sectionTitle: String? = null,
    val excerpt: String,
    val score: Float = 0f
)

data class SubjectSummary(
    val id: String,
    val name: String,
    val description: String = "",
    val colorKey: String = "teal",
    val iconKey: String = "menu_book",
    val examDateMillis: Long? = null,
    val sourceCount: Int = 0,
    val deckCount: Int = 0,
    val openTaskCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class IndexedSourceSummary(
    val id: String,
    val subjectId: String?,
    val fileName: String,
    val mimeType: String,
    val pageCount: Int,
    val fileSize: Long,
    val sha256Hash: String,
    val status: SourceStatus,
    val language: String,
    val chunkCount: Int,
    val noteCount: Int,
    val lowTextPages: List<Int>,
    val lastOpenedAt: Long,
    val createdAt: Long
)

data class ArtifactItem(
    val id: String,
    val subjectId: String?,
    val sourceId: String?,
    val deckId: String?,
    val type: ArtifactType,
    val title: String,
    val contentMarkdown: String,
    val versionNumber: Int,
    val parentGroupKey: String,
    val citations: List<CitationRef>,
    val isUserEdited: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class NoteItem(
    val id: String,
    val sourceId: String,
    val pageNumber: Int,
    val highlightText: String,
    val noteText: String,
    val isBookmarked: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class ExamQuestionItem(
    val id: String,
    val deckId: String?,
    val subjectId: String?,
    val sourceId: String?,
    val kind: QuestionKind,
    val prompt: String,
    val options: List<String>,
    val correctAnswers: List<String>,
    val explanation: String,
    val sourcePage: Int,
    val difficulty: Difficulty,
    val createdAt: Long
)

data class ExamAttemptSummary(
    val id: String,
    val title: String,
    val deckId: String?,
    val subjectId: String?,
    val totalQuestions: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val elapsedSeconds: Long,
    val durationLimitSeconds: Long,
    val isCompleted: Boolean,
    val weakPages: List<Int>,
    val wrongQuestionIds: List<String>,
    val createdAt: Long,
    val completedAt: Long?
) {
    val scorePercent: Int
        get() = if (totalQuestions == 0) 0 else ((correctCount * 100f) / totalQuestions).toInt()
}

data class StudyTaskItem(
    val id: String,
    val subjectId: String?,
    val deckId: String?,
    val title: String,
    val notes: String,
    val dueDateMillis: Long?,
    val estimatedMinutes: Int,
    val priority: Int, // 1 low, 2 normal, 3 high
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class TutorConversationSummary(
    val id: String,
    val title: String,
    val subjectId: String?,
    val scopedSourceIds: List<String>,
    val messageCount: Int,
    val createdAt: Long,
    val updatedAt: Long
)

data class TutorMessageItem(
    val id: String,
    val conversationId: String,
    val role: String, // "user" or "assistant"
    val mode: TutorActionMode,
    val content: String,
    val provenance: ProvenanceBadge,
    val citations: List<CitationRef>,
    val createdAt: Long
)

data class DailyActivityPoint(
    val label: String,
    val reviewCount: Int,
    val correctCount: Int
)

data class SubjectMasteryPoint(
    val label: String,
    val cardCount: Int,
    val masteryRatio: Float,
    val retentionRatio: Float
)

data class AnalyticsSnapshot(
    val totalCards: Int = 0,
    val reviewedCardsCount: Int = 0,
    val knownCardsCount: Int = 0,
    val dueNowCount: Int = 0,
    val totalReviewsLogged: Int = 0,
    val recentAccuracyPercent: Int = 0,
    val coveragePercent: Int = 0,
    val masteryPercent: Int = 0,
    val avgExamScorePercent: Int = 0,
    val completedExamsCount: Int = 0,
    val activeStudyMinutesEstimate: Int = 0,
    val dailyActivity: List<DailyActivityPoint> = emptyList(),
    val deckMastery: List<SubjectMasteryPoint> = emptyList(),
    val weakCards: List<CardWithReview> = emptyList()
)

data class BenchmarkReport(
    val profileLabel: String,
    val totalRamMb: Long,
    val budgetRamMb: Long,
    val concurrencyLimit: Int,
    val indexingDurationMs: Long,
    val retrievalDurationMs: Long,
    val chunkCountTested: Int,
    val nativeRuntimeLinked: Boolean,
    val measuredAt: Long = System.currentTimeMillis()
)
