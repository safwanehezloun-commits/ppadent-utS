package com.example.ui.strings

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.AppLanguage
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.GenerationStage
import com.example.domain.model.RecallStatus

data class AppStrings(
    val appName: String,
    val appTagline: String,
    val navHome: String,
    val navLibrary: String,
    val navReview: String,
    val navSettings: String,
    val pickLessonFile: String,
    val pasteLessonText: String,
    val recentDecks: String,
    val viewAll: String,
    val modelReadyTitle: String,
    val modelNotDownloadedTitle: String,
    val modelManageAction: String,
    val localOfflineBadge: String,
    val privacyShort: String,
    val emptyLibraryTitle: String,
    val emptyLibrarySubtitle: String,
    val searchDecksHint: String,
    val allDecks: String,
    val needsReviewLabel: String,
    val favoritesLabel: String,
    val knownLabel: String,
    val skippedLabel: String,
    val newCardLabel: String,
    val startReview: String,
    val browseCards: String,
    val showAnswer: String,
    val hideAnswer: String,
    val tapToFlipHint: String,
    val previous: String,
    val next: String,
    val allCards: String,
    val sourceEvidence: String,
    val editCard: String,
    val deleteCard: String,
    val addCard: String,
    val saveDeck: String,
    val saveChanges: String,
    val cancel: String,
    val confirm: String,
    val exportDeck: String,
    val deleteDeck: String,
    val knowIt: String,
    val reviewAgain: String,
    val skip: String,
    val reviewEmptyTitle: String,
    val reviewEmptySubtitle: String,
    val sessionCompleteTitle: String,
    val sessionCompleteSubtitle: String,
    val continueAction: String,
    val back: String,
    val settingsTitle: String,
    val settingsLanguage: String,
    val settingsTheme: String,
    val settingsTextSize: String,
    val settingsReduceMotion: String,
    val settingsWrapNav: String,
    val settingsModel: String,
    val settingsOcr: String,
    val settingsStorage: String,
    val settingsPrivacy: String,
    val settingsBackup: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val language: AppLanguage
) {
    fun cardTypeLabel(type: CardType): String = when (language) {
        AppLanguage.ARABIC -> when (type) {
            CardType.DEFINITION -> "تعريف"
            CardType.DIRECT_QA -> "سؤال مباشر"
            CardType.LAW_FORMULA -> "قانون/معادلة"
            CardType.CLOZE -> "إكمال فراغ"
            CardType.COMPARISON -> "مقارنة"
            CardType.CAUSE_EFFECT -> "سبب ونتيجة"
            CardType.STEPS -> "خطوات"
            CardType.EXAMPLE -> "مثال"
        }
        AppLanguage.FRENCH -> when (type) {
            CardType.DEFINITION -> "Définition"
            CardType.DIRECT_QA -> "Question directe"
            CardType.LAW_FORMULA -> "Loi / Formule"
            CardType.CLOZE -> "Texte à trous"
            CardType.COMPARISON -> "Comparaison"
            CardType.CAUSE_EFFECT -> "Cause / Effet"
            CardType.STEPS -> "Étapes"
            CardType.EXAMPLE -> "Exemple"
        }
        AppLanguage.ENGLISH -> when (type) {
            CardType.DEFINITION -> "Definition"
            CardType.DIRECT_QA -> "Direct Q&A"
            CardType.LAW_FORMULA -> "Law / Formula"
            CardType.CLOZE -> "Fill Blank"
            CardType.COMPARISON -> "Comparison"
            CardType.CAUSE_EFFECT -> "Cause & Effect"
            CardType.STEPS -> "Steps"
            CardType.EXAMPLE -> "Example"
        }
    }

    fun difficultyLabel(difficulty: Difficulty): String = when (language) {
        AppLanguage.ARABIC -> when (difficulty) {
            Difficulty.EASY -> "سهل"
            Difficulty.MEDIUM -> "متوسط"
            Difficulty.HARD -> "صعب"
        }
        AppLanguage.FRENCH -> when (difficulty) {
            Difficulty.EASY -> "Facile"
            Difficulty.MEDIUM -> "Moyen"
            Difficulty.HARD -> "Difficile"
        }
        AppLanguage.ENGLISH -> when (difficulty) {
            Difficulty.EASY -> "Easy"
            Difficulty.MEDIUM -> "Medium"
            Difficulty.HARD -> "Hard"
        }
    }

    fun recallLabel(status: RecallStatus): String = when (status) {
        RecallStatus.NEW -> newCardLabel
        RecallStatus.KNOWN -> knownLabel
        RecallStatus.NEEDS_REVIEW -> needsReviewLabel
        RecallStatus.SKIPPED -> skippedLabel
    }

    fun stageLabel(stage: GenerationStage): String = when (language) {
        AppLanguage.ARABIC -> when (stage) {
            GenerationStage.READING_FILE -> "قراءة بيانات الملف"
            GenerationStage.EXTRACTING_TEXT -> "استخراج وتصفية النصوص"
            GenerationStage.CLEANING_STRUCTURE -> "تنظيف الهوامش واكتشاف العناوين"
            GenerationStage.CHUNKING -> "تقسيم الدرس إلى مقاطع ذكية"
            GenerationStage.GENERATING -> "توليد البطاقات التعليمية"
            GenerationStage.VALIDATING -> "التحقق من الدليل وجودة البطاقات"
            GenerationStage.DEDUPLICATING -> "دمج وإزالة البطاقات المكررة"
            GenerationStage.COMPLETED -> "اكتملت المعالجة بنجاح"
            GenerationStage.CANCELLED -> "تم إيقاف المعالجة"
            GenerationStage.FAILED -> "تعذرت المعالجة"
        }
        AppLanguage.FRENCH -> when (stage) {
            GenerationStage.READING_FILE -> "Lecture du fichier"
            GenerationStage.EXTRACTING_TEXT -> "Extraction du texte"
            GenerationStage.CLEANING_STRUCTURE -> "Nettoyage et structure"
            GenerationStage.CHUNKING -> "Découpage en segments"
            GenerationStage.GENERATING -> "Génération des cartes"
            GenerationStage.VALIDATING -> "Validation des preuves"
            GenerationStage.DEDUPLICATING -> "Suppression des doublons"
            GenerationStage.COMPLETED -> "Terminé"
            GenerationStage.CANCELLED -> "Annulé"
            GenerationStage.FAILED -> "Échec"
        }
        AppLanguage.ENGLISH -> when (stage) {
            GenerationStage.READING_FILE -> "Reading file details"
            GenerationStage.EXTRACTING_TEXT -> "Extracting and filtering text"
            GenerationStage.CLEANING_STRUCTURE -> "Cleaning headers & structure"
            GenerationStage.CHUNKING -> "Chunking lesson safely"
            GenerationStage.GENERATING -> "Generating flashcards"
            GenerationStage.VALIDATING -> "Validating source evidence"
            GenerationStage.DEDUPLICATING -> "Deduplicating cards"
            GenerationStage.COMPLETED -> "Generation complete"
            GenerationStage.CANCELLED -> "Processing cancelled"
            GenerationStage.FAILED -> "Processing failed"
        }
    }
}

private val ArabicStrings = AppStrings(
    appName = "بطاقاتي",
    appTagline = "حوّل ملفات دروسك إلى بطاقات تعليمية محلياً دون إرسال بياناتك إلى أي خادم.",
    navHome = "الرئيسية",
    navLibrary = "مجموعاتي",
    navReview = "المراجعة",
    navSettings = "الإعدادات",
    pickLessonFile = "اختيار ملف الدرس",
    pasteLessonText = "لصق نص درس",
    recentDecks = "آخر المجموعات",
    viewAll = "عرض الكل",
    modelReadyTitle = "النموذج المحلي جاهز",
    modelNotDownloadedTitle = "تشغيل محلي مستقل",
    modelManageAction = "إدارة النموذج",
    localOfflineBadge = "معالجة محلية 100%",
    privacyShort = "ملفاتك وبطاقاتك تبقى على جهازك فقط دون سحابة أو إعلانات.",
    emptyLibraryTitle = "مكتبتك فارغة بعد",
    emptyLibrarySubtitle = "اختر ملف PDF أو TXT أو DOCX أو PPTX أو الصق نص درس لإنشاء أول مجموعة بطاقات.",
    searchDecksHint = "ابحث في المجموعات…",
    allDecks = "الكل",
    needsReviewLabel = "تحتاج مراجعة",
    favoritesLabel = "المفضلة",
    knownLabel = "متقنة",
    skippedLabel = "متخطاة",
    newCardLabel = "جديدة",
    startReview = "بدء المراجعة",
    browseCards = "تصفح البطاقات",
    showAnswer = "إظهار الإجابة",
    hideAnswer = "إخفاء الإجابة",
    tapToFlipHint = "انقر على البطاقة للقلب",
    previous = "السابق",
    next = "التالي",
    allCards = "كل البطاقات",
    sourceEvidence = "مصدر البطاقة",
    editCard = "تعديل البطاقة",
    deleteCard = "حذف البطاقة",
    addCard = "إضافة بطاقة",
    saveDeck = "حفظ المجموعة",
    saveChanges = "حفظ التعديلات",
    cancel = "إلغاء",
    confirm = "تأكيد",
    exportDeck = "تصدير",
    deleteDeck = "حذف المجموعة",
    knowIt = "أعرفها",
    reviewAgain = "أحتاج مراجعة",
    skip = "تخطي",
    reviewEmptyTitle = "لا توجد بطاقات مستحقة الآن",
    reviewEmptySubtitle = "أنشئ مجموعة جديدة أو افتح أي مجموعة من مكتبتك للمراجعة الحرة.",
    sessionCompleteTitle = "أحسنت! اكتملت الجلسة",
    sessionCompleteSubtitle = "تم تحديث جدول التذكر المحلي لكل البطاقات.",
    continueAction = "متابعة",
    back = "رجوع",
    settingsTitle = "الإعدادات",
    settingsLanguage = "لغة الواجهة",
    settingsTheme = "المظهر",
    settingsTextSize = "حجم الخط",
    settingsReduceMotion = "تقليل الحركة",
    settingsWrapNav = "انتقال دائري بين البطاقات",
    settingsModel = "النموذج المحلي",
    settingsOcr = "لغات OCR للمستندات المصوّرة",
    settingsStorage = "التخزين والملفات المؤقتة",
    settingsPrivacy = "الخصوصية والأمان",
    settingsBackup = "النسخ الاحتياطي والاستيراد",
    themeSystem = "تلقائي",
    themeLight = "فاتح",
    themeDark = "داكن",
    language = AppLanguage.ARABIC
)

private val EnglishStrings = AppStrings(
    appName = "Bataqati",
    appTagline = "Turn lesson files into grounded study flashcards locally without any cloud server.",
    navHome = "Home",
    navLibrary = "Library",
    navReview = "Review",
    navSettings = "Settings",
    pickLessonFile = "Choose Lesson File",
    pasteLessonText = "Paste Lesson Text",
    recentDecks = "Recent Decks",
    viewAll = "View All",
    modelReadyTitle = "Local Model Ready",
    modelNotDownloadedTitle = "Offline Local Engine",
    modelManageAction = "Manage Model",
    localOfflineBadge = "100% On-Device",
    privacyShort = "Your files and cards stay strictly on your device — no cloud, no ads.",
    emptyLibraryTitle = "Your library is empty",
    emptyLibrarySubtitle = "Choose a PDF, TXT, DOCX, or PPTX lesson file or paste notes to build your first deck.",
    searchDecksHint = "Search decks…",
    allDecks = "All",
    needsReviewLabel = "Needs Review",
    favoritesLabel = "Favorites",
    knownLabel = "Mastered",
    skippedLabel = "Skipped",
    newCardLabel = "New",
    startReview = "Start Review",
    browseCards = "Browse Cards",
    showAnswer = "Show Answer",
    hideAnswer = "Hide Answer",
    tapToFlipHint = "Tap card to flip",
    previous = "Previous",
    next = "Next",
    allCards = "All Cards",
    sourceEvidence = "Source Evidence",
    editCard = "Edit Card",
    deleteCard = "Delete Card",
    addCard = "Add Card",
    saveDeck = "Save Deck",
    saveChanges = "Save Changes",
    cancel = "Cancel",
    confirm = "Confirm",
    exportDeck = "Export",
    deleteDeck = "Delete Deck",
    knowIt = "I Know It",
    reviewAgain = "Review Again",
    skip = "Skip",
    reviewEmptyTitle = "No cards due right now",
    reviewEmptySubtitle = "Create a deck or open any saved deck from your library to study freely.",
    sessionCompleteTitle = "Session complete!",
    sessionCompleteSubtitle = "Your local recall schedule has been updated.",
    continueAction = "Continue",
    back = "Back",
    settingsTitle = "Settings",
    settingsLanguage = "Language",
    settingsTheme = "Appearance",
    settingsTextSize = "Text Size",
    settingsReduceMotion = "Reduce Motion",
    settingsWrapNav = "Wrap-around card navigation",
    settingsModel = "Local Model",
    settingsOcr = "OCR Languages (scanned docs)",
    settingsStorage = "Storage & Temp Cache",
    settingsPrivacy = "Privacy & Security",
    settingsBackup = "Backup & Restore",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    language = AppLanguage.ENGLISH
)

private val FrenchStrings = AppStrings(
    appName = "Bataqati",
    appTagline = "Transformez vos cours en cartes mémoire localement, sans envoyer vos fichiers au cloud.",
    navHome = "Accueil",
    navLibrary = "Bibliothèque",
    navReview = "Révision",
    navSettings = "Réglages",
    pickLessonFile = "Choisir un cours",
    pasteLessonText = "Coller du texte",
    recentDecks = "Paquets récents",
    viewAll = "Tout voir",
    modelReadyTitle = "Modèle local prêt",
    modelNotDownloadedTitle = "Moteur local hors ligne",
    modelManageAction = "Gérer le modèle",
    localOfflineBadge = "100 % local",
    privacyShort = "Vos fichiers et cartes restent uniquement sur votre appareil.",
    emptyLibraryTitle = "Votre bibliothèque est vide",
    emptyLibrarySubtitle = "Importez un PDF, TXT, DOCX ou PPTX ou collez vos notes pour commencer.",
    searchDecksHint = "Rechercher un paquet…",
    allDecks = "Tous",
    needsReviewLabel = "À revoir",
    favoritesLabel = "Favoris",
    knownLabel = "Maîtrisées",
    skippedLabel = "Ignorées",
    newCardLabel = "Nouvelle",
    startReview = "Réviser",
    browseCards = "Parcourir",
    showAnswer = "Voir la réponse",
    hideAnswer = "Masquer",
    tapToFlipHint = "Touchez pour retourner",
    previous = "Précédent",
    next = "Suivant",
    allCards = "Toutes",
    sourceEvidence = "Source",
    editCard = "Modifier",
    deleteCard = "Supprimer",
    addCard = "Ajouter une carte",
    saveDeck = "Enregistrer",
    saveChanges = "Enregistrer",
    cancel = "Annuler",
    confirm = "Confirmer",
    exportDeck = "Exporter",
    deleteDeck = "Supprimer le paquet",
    knowIt = "Je sais",
    reviewAgain = "À revoir",
    skip = "Passer",
    reviewEmptyTitle = "Aucune carte à réviser",
    reviewEmptySubtitle = "Créez un paquet ou ouvrez-en un depuis votre bibliothèque.",
    sessionCompleteTitle = "Session terminée !",
    sessionCompleteSubtitle = "Votre calendrier de mémorisation local est à jour.",
    continueAction = "Continuer",
    back = "Retour",
    settingsTitle = "Réglages",
    settingsLanguage = "Langue",
    settingsTheme = "Thème",
    settingsTextSize = "Taille du texte",
    settingsReduceMotion = "Réduire les animations",
    settingsWrapNav = "Navigation circulaire",
    settingsModel = "Modèle local",
    settingsOcr = "Langues OCR",
    settingsStorage = "Stockage et cache",
    settingsPrivacy = "Confidentialité",
    settingsBackup = "Sauvegarde",
    themeSystem = "Système",
    themeLight = "Clair",
    themeDark = "Sombre",
    language = AppLanguage.FRENCH
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ARABIC -> ArabicStrings
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.FRENCH -> FrenchStrings
}

val LocalAppStrings = staticCompositionLocalOf { ArabicStrings }
