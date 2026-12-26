package com.example.domain.model

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false),
    FRENCH("fr", "Français", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppThemePalette(
    val key: String,
    val titleAr: String,
    val subtitleAr: String
) {
    ACADEMIC_TEAL("academic_teal", "الورق الأكاديمي", "أخضر بترولي هادئ وحواف متزنة"),
    PARCHMENT_SCHOLAR("parchment_scholar", "المخطوطة الدافئة", "عنبر وورق عتيق بأسلوب الكتب"),
    OCEAN_FOCUS("ocean_focus", "أزرق التركيز", "صفاء بحري عميق وحداثة هندسية"),
    BOTANICAL_SAGE("botanical_sage", "الحديقة الهادئة", "زيتوني ناعم وحواف دائرية مريحة"),
    ROYAL_INDIGO("royal_indigo", "النيل الليلي", "بنفسجي أكاديمي متباين وأنيق"),
    MONO_INK("mono_ink", "الحبر التحريري", "تباين حاد وخطوط تحريرية مستقيمة");

    companion object {
        fun fromKey(key: String?): AppThemePalette =
            entries.firstOrNull { it.key == key } ?: ACADEMIC_TEAL
    }
}

enum class ReviewFilter(val key: String, val labelAr: String) {
    DUE("due", "المستحقة"),
    NEEDS_REVIEW("needs_review", "تحتاج إعادة"),
    FAVORITES("favorites", "المفضلة"),
    HARD_LEECH("hard_leech", "الأصعب"),
    ALL("all", "الكل")
}

enum class Sm2Rating(val key: String, val labelAr: String, val hintAr: String, val xpReward: Int) {
    AGAIN("again", "أعد", "بعد لحظات", 2),
    HARD("hard", "صعب", "12 ساعة", 5),
    GOOD("good", "جيد", "متصاعد", 10),
    EASY("easy", "سهل", "متباعد", 14)
}

enum class CardType(val key: String) {
    DEFINITION("definition"),
    DIRECT_QA("direct_qa"),
    LAW_FORMULA("law_formula"),
    CLOZE("cloze"),
    COMPARISON("comparison"),
    CAUSE_EFFECT("cause_effect"),
    STEPS("steps"),
    EXAMPLE("example");

    companion object {
        fun fromKey(key: String?): CardType =
            entries.firstOrNull { it.key == key } ?: DIRECT_QA
    }
}

enum class Difficulty(val key: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard");

    companion object {
        fun fromKey(key: String?): Difficulty =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

enum class RecallStatus(val key: String) {
    NEW("new"),
    KNOWN("known"),
    NEEDS_REVIEW("needs_review"),
    SKIPPED("skipped");

    companion object {
        fun fromKey(key: String?): RecallStatus =
            entries.firstOrNull { it.key == key } ?: NEW
    }
}

enum class GenerationFocus(val key: String) {
    KEY_IDEAS("key_ideas"),
    COMPREHENSIVE("comprehensive"),
    CORE_CONCEPTS("core_concepts")
}

enum class AnswerLength(val key: String) {
    SHORT("short"),
    MEDIUM("medium")
}

enum class ProcessingTool(
    val key: String,
    val titleAr: String,
    val subtitleAr: String
) {
    SMART_PARALLEL(
        key = "smart_parallel",
        titleAr = "معالجة متوازية سريعة",
        subtitleAr = "تقسيم وتوليد بعدة مسارات متزامنة حسب ذاكرة هاتفك (أسرع خيار)"
    ),
    DEEP_STUDY(
        key = "deep_study",
        titleAr = "تحليل معمّق للامتحان",
        subtitleAr = "مقاطع أدق وتداخل أكبر لاستخلاص الشروط والقوانين والتواريخ"
    ),
    RAPID_SUMMARY(
        key = "rapid_summary",
        titleAr = "ملخص سريع للأساسيات",
        subtitleAr = "مرور خاطف يركز على أهم الأفكار والتعاريف الرئيسية فقط"
    ),
    QA_PAIRS(
        key = "qa_pairs",
        titleAr = "محوّل أزواج (س/ج) وجداول",
        subtitleAr = "يحوّل فوراً خطوط «س: / ج:» و«Q: / A:» وCSV/TSV إلى بطاقات جاهزة"
    )
}

enum class CardSortOrder(val key: String) {
    ORIGINAL("original"),
    SHUFFLE("shuffle"),
    BY_TYPE("by_type"),
    BY_DIFFICULTY("by_difficulty")
}

enum class DeckSortOrder(val key: String) {
    RECENT("recent"),
    TITLE("title"),
    CARD_COUNT("card_count"),
    MASTERY("mastery")
}

enum class GenerationStage(val key: String, val stepNumber: Int, val totalSteps: Int) {
    READING_FILE("reading_file", 1, 7),
    EXTRACTING_TEXT("extracting_text", 2, 7),
    CLEANING_STRUCTURE("cleaning_structure", 3, 7),
    CHUNKING("chunking", 4, 7),
    GENERATING("generating", 5, 7),
    VALIDATING("validating", 6, 7),
    DEDUPLICATING("deduplicating", 7, 7),
    COMPLETED("completed", 7, 7),
    CANCELLED("cancelled", 0, 7),
    FAILED("failed", 0, 7);

    companion object {
        fun fromKey(key: String?): GenerationStage =
            entries.firstOrNull { it.key == key } ?: READING_FILE
    }
}

enum class ModelVariant(
    val id: String,
    val displayName: String,
    val parameterLabel: String,
    val fileName: String,
    val expectedSizeBytes: Long,
    val downloadUrl: String,
    val quantLabel: String,
    val minRamBytes: Long,
    val minRamLabel: String,
    val arabicQualityScore: Int, // 1..5
    val speedLabel: String,
    val descriptionAr: String,
    val isRecommended: Boolean = false,
    val isStrongest: Boolean = false,
    val ramTier: String = "balanced" // "light", "balanced", "flagship_12gb"
) {
    Q4_0(
        id = "q4_0",
        displayName = "Qwen2.5-0.5B-Instruct",
        parameterLabel = "0.5B",
        fileName = "qwen2.5-0.5b-instruct-q4_0.gguf",
        expectedSizeBytes = 429_000_000L,
        downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_0.gguf",
        quantLabel = "Q4_0 • ~429 MB",
        minRamBytes = 1_200_000_000L,
        minRamLabel = "RAM 1.2GB+",
        arabicQualityScore = 2,
        speedLabel = "فائق السرعة",
        descriptionAr = "الأخف والأسرع للبدء الفوري والبطارية.",
        ramTier = "light"
    ),
    Q4_K_M(
        id = "q4_k_m",
        displayName = "Qwen2.5-0.5B-Instruct",
        parameterLabel = "0.5B",
        fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
        expectedSizeBytes = 491_000_000L,
        downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
        quantLabel = "Q4_K_M • ~491 MB",
        minRamBytes = 1_300_000_000L,
        minRamLabel = "RAM 1.3GB+",
        arabicQualityScore = 2,
        speedLabel = "سريع جداً",
        descriptionAr = "نفس حجم 0.5B بدقة تكميم أفضل قليلاً.",
        ramTier = "light"
    ),
    QWEN_1_5B_Q4_K_M(
        id = "qwen_1_5b_q4_k_m",
        displayName = "Qwen2.5-1.5B-Instruct",
        parameterLabel = "1.5B",
        fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
        expectedSizeBytes = 1_120_000_000L,
        downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
        quantLabel = "Q4_K_M • ~1.12 GB",
        minRamBytes = 2_400_000_000L,
        minRamLabel = "RAM 2.4GB+",
        arabicQualityScore = 4,
        speedLabel = "متوازن وسريع",
        descriptionAr = "3 أضعاف حجم 0.5B — ممتاز للسرعة اليومية مع عربية واضحة.",
        ramTier = "balanced"
    ),
    QWEN_3B_Q4_K_M(
        id = "qwen_3b_q4_k_m",
        displayName = "Qwen2.5-3B-Instruct",
        parameterLabel = "3B",
        fileName = "qwen2.5-3b-instruct-q4_k_m.gguf",
        expectedSizeBytes = 2_100_000_000L,
        downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-3B-Instruct-GGUF/resolve/main/qwen2.5-3b-instruct-q4_k_m.gguf",
        quantLabel = "Q4_K_M • ~2.10 GB",
        minRamBytes = 3_800_000_000L,
        minRamLabel = "RAM 3.8GB+",
        arabicQualityScore = 4,
        speedLabel = "سريع على 12GB",
        descriptionAr = "6 أضعاف الحجم — أداء قوي ومستقر جداً على هواتف 8GB و12GB.",
        ramTier = "balanced"
    ),
    LLAMA_3_2_3B_Q4_K_M(
        id = "llama_3_2_3b_q4_k_m",
        displayName = "Llama-3.2-3B-Instruct",
        parameterLabel = "3B",
        fileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
        expectedSizeBytes = 2_020_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~2.02 GB",
        minRamBytes = 3_700_000_000L,
        minRamLabel = "RAM 3.7GB+",
        arabicQualityScore = 4,
        speedLabel = "سريع على 12GB",
        descriptionAr = "نموذج Meta السريع — ممتاز للدروس الإنجليزية والفرنسية.",
        ramTier = "balanced"
    ),
    QWEN3_4B_Q4_K_M(
        id = "qwen3_4b_q4_k_m",
        displayName = "Qwen3-4B",
        parameterLabel = "4B",
        fileName = "Qwen_Qwen3-4B-Q4_K_M.gguf",
        expectedSizeBytes = 2_500_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/Qwen_Qwen3-4B-GGUF/resolve/main/Qwen_Qwen3-4B-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~2.50 GB",
        minRamBytes = 4_400_000_000L,
        minRamLabel = "RAM 4.4GB+",
        arabicQualityScore = 5,
        speedLabel = "مثالي لـ 12GB",
        descriptionAr = "8 أضعاف 0.5B — التوازن الذهبي لهاتف 12GB RAM في العربية والاستدلال السريع.",
        isRecommended = true,
        ramTier = "flagship_12gb"
    ),
    GEMMA_3_4B_Q4_K_M(
        id = "gemma_3_4b_q4_k_m",
        displayName = "Gemma-3-4B-it",
        parameterLabel = "4B",
        fileName = "google_gemma-3-4b-it-Q4_K_M.gguf",
        expectedSizeBytes = 2_490_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/google_gemma-3-4b-it-GGUF/resolve/main/google_gemma-3-4b-it-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~2.49 GB",
        minRamBytes = 4_400_000_000L,
        minRamLabel = "RAM 4.4GB+",
        arabicQualityScore = 5,
        speedLabel = "سريع لـ 12GB",
        descriptionAr = "نموذج جوجل الحديث متعدد اللغات — صياغة موجزة ودقيقة للبطاقات العربية.",
        ramTier = "flagship_12gb"
    ),
    PHI_4_MINI_Q4_K_M(
        id = "phi_4_mini_q4_k_m",
        displayName = "Phi-4-mini-instruct",
        parameterLabel = "3.8B",
        fileName = "microsoft_Phi-4-mini-instruct-Q4_K_M.gguf",
        expectedSizeBytes = 2_490_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/microsoft_Phi-4-mini-instruct-GGUF/resolve/main/microsoft_Phi-4-mini-instruct-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~2.49 GB",
        minRamBytes = 4_400_000_000L,
        minRamLabel = "RAM 4.4GB+",
        arabicQualityScore = 3,
        speedLabel = "سريع لـ 12GB",
        descriptionAr = "متخصص في الرياضيات والعلوم والمنطق والاستدلال الدقيق.",
        ramTier = "flagship_12gb"
    ),
    QWEN_7B_Q4_K_M(
        id = "qwen_7b_q4_k_m",
        displayName = "Qwen2.5-7B-Instruct",
        parameterLabel = "7B",
        fileName = "Qwen2.5-7B-Instruct-Q4_K_M.gguf",
        expectedSizeBytes = 4_680_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/Qwen2.5-7B-Instruct-GGUF/resolve/main/Qwen2.5-7B-Instruct-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~4.68 GB",
        minRamBytes = 7_200_000_000L,
        minRamLabel = "RAM 12GB",
        arabicQualityScore = 5,
        speedLabel = "ثقيل • دقة فائقة",
        descriptionAr = "14 ضعفاً مقارنة بـ 0.5B — استيعاب عميق للمحاضرات العربية الطويلة على هاتف 12GB.",
        ramTier = "flagship_12gb"
    ),
    LLAMA_3_1_8B_Q4_K_M(
        id = "llama_3_1_8b_q4_k_m",
        displayName = "Llama-3.1-8B-Instruct",
        parameterLabel = "8B",
        fileName = "Meta-Llama-3.1-8B-Instruct-Q4_K_M.gguf",
        expectedSizeBytes = 4_920_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/Meta-Llama-3.1-8B-Instruct-GGUF/resolve/main/Meta-Llama-3.1-8B-Instruct-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~4.92 GB",
        minRamBytes = 7_500_000_000L,
        minRamLabel = "RAM 12GB",
        arabicQualityScore = 4,
        speedLabel = "ثقيل • دقة فائقة",
        descriptionAr = "16 ضعفاً — الأقوى من Meta للمراجع الإنجليزية والفرنسية على 12GB RAM.",
        ramTier = "flagship_12gb"
    ),
    QWEN3_8B_Q4_K_M(
        id = "qwen3_8b_q4_k_m",
        displayName = "Qwen3-8B",
        parameterLabel = "8B",
        fileName = "Qwen_Qwen3-8B-Q4_K_M.gguf",
        expectedSizeBytes = 5_030_000_000L,
        downloadUrl = "https://huggingface.co/bartowski/Qwen_Qwen3-8B-GGUF/resolve/main/Qwen_Qwen3-8B-Q4_K_M.gguf",
        quantLabel = "Q4_K_M • ~5.03 GB",
        minRamBytes = 7_800_000_000L,
        minRamLabel = "RAM 12GB",
        arabicQualityScore = 5,
        speedLabel = "الأقوى للهاتف",
        descriptionAr = "16 ضعفاً — أقوى نموذج عملي يعمل محلياً على هاتف 12GB RAM للعربية والعلوم والاستدلال.",
        isStrongest = true,
        ramTier = "flagship_12gb"
    );

    companion object {
        fun fromId(id: String?): ModelVariant =
            entries.firstOrNull { it.id == id } ?: QWEN3_4B_Q4_K_M
    }
}

enum class ModelState {
    NOT_DOWNLOADED,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    FILE_READY_NEEDS_NATIVE_RUNTIME,
    ERROR
}

data class ModelStatusInfo(
    val variant: ModelVariant = ModelVariant.QWEN3_4B_Q4_K_M,
    val state: ModelState = ModelState.NOT_DOWNLOADED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = variant.expectedSizeBytes,
    val sha256Hash: String? = null,
    val freeStorageBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val localPath: String? = null,
    val errorMessage: String? = null,
    val lastUpdatedAt: Long = 0L,
    val nativeRuntimeLinked: Boolean = false
)

data class SourcePage(
    val pageNumber: Int,
    val rawText: String,
    val sectionTitle: String? = null,
    val isLowTextWarning: Boolean = false
)

data class ExtractedDocument(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val formatLabel: String,
    val fileSizeBytes: Long,
    val pages: List<SourcePage>,
    val detectedSections: List<String>,
    val lowTextPageNumbers: List<Int>,
    val detectedLanguage: String,
    val warningMessage: String? = null,
    val isPasswordProtected: Boolean = false,
    val isImageOnly: Boolean = false
) {
    val pageCount: Int get() = pages.size
    val totalCharacters: Int get() = pages.sumOf { it.rawText.length }
    val totalWords: Int get() = pages.sumOf { page ->
        page.rawText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
}

data class TextChunk(
    val index: Int,
    val text: String,
    val pageNumber: Int,
    val sectionTitle: String?,
    val estimatedTokens: Int
)

data class GenerationOptions(
    val deckTitle: String = "",
    val languageCode: String = "auto",
    val targetCardCount: Int? = null,
    val difficultyFilter: String = "mixed",
    val selectedTypes: Set<CardType> = emptySet(),
    val focus: GenerationFocus = GenerationFocus.KEY_IDEAS,
    val answerLength: AnswerLength = AnswerLength.SHORT,
    val showSourceReference: Boolean = true,
    val startPage: Int = 1,
    val endPage: Int = Int.MAX_VALUE,
    val selectedSections: Set<String> = emptySet(),
    val processingTool: ProcessingTool = ProcessingTool.SMART_PARALLEL
)

data class DraftCard(
    val tempId: String,
    val front: String,
    val back: String,
    val type: CardType,
    val difficulty: Difficulty,
    val sourcePage: Int,
    val sourceSection: String?,
    val evidence: String,
    val evidenceVerified: Boolean,
    val qualityWarning: String? = null
)

data class GenerationResult(
    val sourceId: String,
    val fileName: String,
    val suggestedTitle: String,
    val languageCode: String,
    val acceptedCards: List<DraftCard>,
    val rejectedCount: Int,
    val deduplicatedCount: Int,
    val warnings: List<String>,
    val usedEngineLabel: String,
    val wasCancelled: Boolean = false
)

data class GenerationProgress(
    val jobId: String = "",
    val stage: GenerationStage = GenerationStage.READING_FILE,
    val completedChunks: Int = 0,
    val totalChunks: Int = 0,
    val acceptedCardsCount: Int = 0,
    val elapsedSeconds: Long = 0L,
    val partialCards: List<DraftCard> = emptyList(),
    val isActive: Boolean = false,
    val errorMessage: String? = null
)

data class CardWithReview(
    val id: String,
    val deckId: String,
    val front: String,
    val back: String,
    val type: CardType,
    val difficulty: Difficulty,
    val sourcePage: Int,
    val sourceSection: String?,
    val evidence: String,
    val orderIndex: Int,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val recallStatus: RecallStatus,
    val reviewCount: Int,
    val lastReviewedAt: Long?,
    val nextReviewAt: Long?
)

data class DeckSummary(
    val id: String,
    val title: String,
    val originalFileName: String,
    val language: String,
    val cardCount: Int,
    val knownCount: Int,
    val needsReviewCount: Int,
    val dueCount: Int,
    val favoriteCount: Int,
    val lastOpenedCardIndex: Int,
    val showSourceReference: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val subjectId: String? = null
) {
    val masteryRatio: Float
        get() = if (cardCount == 0) 0f else knownCount.toFloat() / cardCount.toFloat()
}

data class AppSettingsData(
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.ACADEMIC_TEAL,
    val textScale: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val defaultCardCount: Int = 0,
    val defaultDifficulty: String = "mixed",
    val ocrLanguages: Set<String> = setOf("ara", "eng", "fra"),
    val wrapNavigation: Boolean = false,
    val selectedModelVariant: ModelVariant = ModelVariant.QWEN3_4B_Q4_K_M,
    val modelPath: String? = null,
    val modelHash: String? = null,
    val modelSizeBytes: Long = 0L,
    val dailyStreakDays: Int = 0,
    val totalXp: Int = 0,
    val reviewedTodayCount: Int = 0,
    val lastStudyDateKey: String? = null,
    val dailyGoalCards: Int = 20,
    val powerSaverMode: Boolean = false,
    val ramBudgetPercent: Int = 60
)
