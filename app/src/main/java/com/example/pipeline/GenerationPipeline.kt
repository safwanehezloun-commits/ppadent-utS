package com.example.pipeline

import com.example.ai.CardValidator
import com.example.ai.DuplicateDetector
import com.example.ai.LocalInferenceEngine
import com.example.data.local.db.GenerationJobDao
import com.example.data.local.db.GenerationJobEntity
import com.example.domain.model.CardType
import com.example.domain.model.Difficulty
import com.example.domain.model.DraftCard
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.GenerationFocus
import com.example.domain.model.GenerationOptions
import com.example.domain.model.GenerationProgress
import com.example.domain.model.GenerationResult
import com.example.domain.model.GenerationStage
import com.example.domain.model.ProcessingTool
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.ceil

class GenerationPipeline(
    private val engine: LocalInferenceEngine,
    private val jobDao: GenerationJobDao
) {
    suspend fun runGeneration(
        document: ExtractedDocument,
        options: GenerationOptions,
        onProgress: (GenerationProgress) -> Unit
    ): GenerationResult = withContext(Dispatchers.Default) {
        val jobId = UUID.randomUUID().toString()
        val startTimeMs = System.currentTimeMillis()
        val collectedCards = java.util.Collections.synchronizedList(mutableListOf<DraftCard>())
        val totalRejected = AtomicInteger(0)
        val warnings = mutableListOf<String>()

        fun emitStage(
            stage: GenerationStage,
            completedChunks: Int = 0,
            totalChunks: Int = 0,
            cardsCount: Int = collectedCards.size,
            isActive: Boolean = true,
            error: String? = null
        ) {
            val elapsed = (System.currentTimeMillis() - startTimeMs) / 1000L
            onProgress(
                GenerationProgress(
                    jobId = jobId,
                    stage = stage,
                    completedChunks = completedChunks,
                    totalChunks = totalChunks,
                    acceptedCardsCount = cardsCount,
                    elapsedSeconds = elapsed,
                    partialCards = synchronized(collectedCards) { collectedCards.toList() },
                    isActive = isActive,
                    errorMessage = error
                )
            )
        }

        suspend fun saveCheckpoint(stage: GenerationStage, completed: Int, total: Int, status: String) {
            val pct = if (total > 0) ((completed * 100) / total).coerceIn(0, 100) else stage.stepNumber * 12
            jobDao.upsertJob(
                GenerationJobEntity(
                    id = jobId,
                    sourceId = document.id,
                    fileName = document.fileName,
                    status = status,
                    currentStage = stage.key,
                    progressPercent = pct,
                    completedChunks = completed,
                    totalChunks = total,
                    cancellationState = if (status == "cancelled") "user_cancelled" else "none",
                    errorCode = null,
                    checkpointJson = "{\"completed\":$completed,\"total\":$total,\"cards\":${collectedCards.size}}",
                    optionsJson = "{\"tool\":\"${options.processingTool.key}\"}",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        try {
            // Stage 1: Reading file metadata
            emitStage(GenerationStage.READING_FILE)
            saveCheckpoint(GenerationStage.READING_FILE, 0, 0, "running")

            // Stage 2: Selecting pages & sections
            emitStage(GenerationStage.EXTRACTING_TEXT)
            val filteredPages = document.pages.filter { page ->
                val inPageRange = page.pageNumber in options.startPage..options.endPage
                val inSection = options.selectedSections.isEmpty() ||
                    page.sectionTitle == null ||
                    page.sectionTitle in options.selectedSections
                inPageRange && inSection && page.rawText.isNotBlank()
            }

            if (filteredPages.isEmpty()) {
                val msg = "لا يوجد نص قابل للمعالجة ضمن النطاق المختار. جرّب توسيع نطاق الصفحات أو التأكد من أن الملف يحتوي نصاً."
                saveCheckpoint(GenerationStage.FAILED, 0, 0, "failed")
                emitStage(GenerationStage.FAILED, isActive = false, error = msg)
                return@withContext GenerationResult(
                    sourceId = document.id,
                    fileName = document.fileName,
                    suggestedTitle = options.deckTitle.ifBlank { document.fileName.substringBeforeLast('.') },
                    languageCode = if (options.languageCode == "auto") document.detectedLanguage else options.languageCode,
                    acceptedCards = emptyList(),
                    rejectedCount = 0,
                    deduplicatedCount = 0,
                    warnings = listOf(msg),
                    usedEngineLabel = "${engine.displayLabel} • ${options.processingTool.titleAr}"
                )
            }

            // Stage 3: Cleaning & structure detection
            emitStage(GenerationStage.CLEANING_STRUCTURE)
            val cleanedPages = TextCleanerAndChunker.removeRepeatedHeadersFooters(filteredPages)

            val targetLang = if (options.languageCode == "auto") document.detectedLanguage else options.languageCode

            // Fast Tool Branch: Direct Q&A pair / CSV / Glossary parser
            if (options.processingTool == ProcessingTool.QA_PAIRS) {
                emitStage(GenerationStage.CHUNKING)
                val qaCards = parseDirectQaPairs(cleanedPages)
                if (qaCards.isNotEmpty()) {
                    collectedCards.addAll(qaCards)
                    emitStage(GenerationStage.VALIDATING, 1, 1)
                    val dedup = DuplicateDetector.deduplicate(collectedCards)
                    val finalCards = if (options.targetCardCount != null) dedup.uniqueCards.take(options.targetCardCount) else dedup.uniqueCards
                    jobDao.deleteJob(jobId)
                    emitStage(GenerationStage.COMPLETED, 1, 1, finalCards.size, isActive = false)
                    return@withContext GenerationResult(
                        sourceId = document.id,
                        fileName = document.fileName,
                        suggestedTitle = options.deckTitle.trim().ifEmpty {
                            document.fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                        },
                        languageCode = targetLang,
                        acceptedCards = finalCards,
                        rejectedCount = 0,
                        deduplicatedCount = dedup.removedCount,
                        warnings = warnings,
                        usedEngineLabel = "${options.processingTool.titleAr} (فوري محلي)"
                    )
                } else {
                    warnings.add("لم يُعثر على صيغ «س:/ج:» واضحة؛ تم التحويل تلقائياً إلى المعالجة المتوازية.")
                }
            }

            // Stage 4: Chunking tuned to selected ProcessingTool
            emitStage(GenerationStage.CHUNKING)
            val (chunkTokens, overlapChars, concurrency) = when (options.processingTool) {
                ProcessingTool.DEEP_STUDY -> Triple(440, 220, 4)
                ProcessingTool.RAPID_SUMMARY -> Triple(900, 100, 6)
                ProcessingTool.SMART_PARALLEL, ProcessingTool.QA_PAIRS -> Triple(620, 160, 6)
            }
            val chunks = TextCleanerAndChunker.chunkPages(cleanedPages, chunkTokens, overlapChars)
            if (chunks.isEmpty()) {
                val msg = "النص المستخرج قصير جداً لتقسيمه إلى مقاطع تعليمية."
                saveCheckpoint(GenerationStage.FAILED, 0, 0, "failed")
                emitStage(GenerationStage.FAILED, isActive = false, error = msg)
                return@withContext GenerationResult(
                    sourceId = document.id,
                    fileName = document.fileName,
                    suggestedTitle = options.deckTitle.ifBlank { document.fileName.substringBeforeLast('.') },
                    languageCode = targetLang,
                    acceptedCards = emptyList(),
                    rejectedCount = 0,
                    deduplicatedCount = 0,
                    warnings = listOf(msg),
                    usedEngineLabel = engine.displayLabel
                )
            }

            val requestedTotal = options.targetCardCount ?: when {
                options.processingTool == ProcessingTool.RAPID_SUMMARY -> minOf(14, maxOf(4, chunks.size * 2))
                options.processingTool == ProcessingTool.DEEP_STUDY -> minOf(48, maxOf(10, chunks.size * 6))
                options.focus == GenerationFocus.CORE_CONCEPTS -> minOf(12, maxOf(4, chunks.size * 2))
                options.focus == GenerationFocus.COMPREHENSIVE -> minOf(36, maxOf(8, chunks.size * 5))
                else -> minOf(24, maxOf(6, chunks.size * 3))
            }
            val perChunkCap = maxOf(2, ceil(requestedTotal.toDouble() / chunks.size.toDouble()).toInt() + 1)

            // Stage 5: Bounded parallel chunk processing for blazing speed
            saveCheckpoint(GenerationStage.GENERATING, 0, chunks.size, "running")
            val semaphore = Semaphore(concurrency)
            val completedCounter = AtomicInteger(0)

            val orderedBatches = coroutineScope {
                chunks.map { chunk ->
                    async(Dispatchers.Default) {
                        semaphore.withPermit {
                            if (!currentCoroutineContext().isActive) {
                                throw CancellationException("Cancelled by user")
                            }
                            val chunkCards = engine.generateCardsForChunk(
                                chunk = chunk,
                                fileName = document.fileName,
                                targetLanguage = targetLang,
                                options = options,
                                maxCards = perChunkCap
                            )
                            val validation = CardValidator.validate(
                                cards = chunkCards,
                                sourceText = chunk.text,
                                answerLength = options.answerLength
                            )
                            totalRejected.addAndGet(validation.rejectedCount)
                            collectedCards.addAll(validation.accepted)
                            val done = completedCounter.incrementAndGet()
                            emitStage(
                                stage = GenerationStage.GENERATING,
                                completedChunks = done,
                                totalChunks = chunks.size
                            )
                            chunk.index to validation.accepted
                        }
                    }
                }.awaitAll()
            }

            // Stage 6: Final validation
            emitStage(GenerationStage.VALIDATING, chunks.size, chunks.size)

            // Stage 7: Fast Deduplication in deterministic chunk order
            emitStage(GenerationStage.DEDUPLICATING, chunks.size, chunks.size)
            val orderedCards = orderedBatches.sortedBy { it.first }.flatMap { it.second }
            val dedup = DuplicateDetector.deduplicate(orderedCards)
            var finalCards = dedup.uniqueCards
            if (options.targetCardCount != null && finalCards.size > options.targetCardCount) {
                finalCards = finalCards.take(options.targetCardCount)
            } else if (options.targetCardCount != null && finalCards.size < options.targetCardCount) {
                warnings.add("حجم الدرس يدعم ${finalCards.size} بطاقة موثقة من أصل ${options.targetCardCount} مطلوبة دون اختلاق معلومات.")
            }
            if (document.lowTextPageNumbers.isNotEmpty()) {
                warnings.add("توجد ${document.lowTextPageNumbers.size} صفحة منخفضة النص (قد تكون مصوّرة) لم تُضمّن بالكامل.")
            }

            jobDao.deleteJob(jobId)
            emitStage(
                stage = GenerationStage.COMPLETED,
                completedChunks = chunks.size,
                totalChunks = chunks.size,
                cardsCount = finalCards.size,
                isActive = false
            )

            GenerationResult(
                sourceId = document.id,
                fileName = document.fileName,
                suggestedTitle = options.deckTitle.trim().ifEmpty {
                    document.fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                },
                languageCode = targetLang,
                acceptedCards = finalCards,
                rejectedCount = totalRejected.get(),
                deduplicatedCount = dedup.removedCount,
                warnings = warnings,
                usedEngineLabel = "${engine.displayLabel} • ${options.processingTool.titleAr}"
            )
        } catch (_: CancellationException) {
            saveCheckpoint(GenerationStage.CANCELLED, 0, 0, "cancelled")
            val dedup = DuplicateDetector.deduplicate(synchronized(collectedCards) { collectedCards.toList() })
            emitStage(
                stage = GenerationStage.CANCELLED,
                cardsCount = dedup.uniqueCards.size,
                isActive = false
            )
            GenerationResult(
                sourceId = document.id,
                fileName = document.fileName,
                suggestedTitle = options.deckTitle.trim().ifEmpty {
                    document.fileName.substringBeforeLast('.')
                },
                languageCode = if (options.languageCode == "auto") document.detectedLanguage else options.languageCode,
                acceptedCards = dedup.uniqueCards,
                rejectedCount = totalRejected.get(),
                deduplicatedCount = dedup.removedCount,
                warnings = listOf("تم إيقاف المعالجة بناءً على طلبك. يمكنك حفظ البطاقات المكتملة أو تجاهلها."),
                usedEngineLabel = engine.displayLabel,
                wasCancelled = true
            )
        }
    }

    private fun parseDirectQaPairs(pages: List<com.example.domain.model.SourcePage>): List<DraftCard> {
        val result = mutableListOf<DraftCard>()
        val qPrefix = Regex("^(?:س|السؤال|سؤال|Q|Question)\\s*[:\\-–]\\s*(.+)$", RegexOption.IGNORE_CASE)
        val aPrefix = Regex("^(?:ج|الجواب|إجابة|الإجابة|A|Answer|R|Réponse)\\s*[:\\-–]\\s*(.+)$", RegexOption.IGNORE_CASE)

        for (page in pages) {
            val lines = page.rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            var pendingQuestion: String? = null
            for (line in lines) {
                val qMatch = qPrefix.matchEntire(line)
                val aMatch = aPrefix.matchEntire(line)
                when {
                    qMatch != null -> {
                        pendingQuestion = qMatch.groupValues[1].trim()
                    }
                    aMatch != null && pendingQuestion != null -> {
                        val ans = aMatch.groupValues[1].trim()
                        if (pendingQuestion.length >= 3 && ans.length >= 2) {
                            result.add(
                                DraftCard(
                                    tempId = UUID.randomUUID().toString(),
                                    front = pendingQuestion,
                                    back = ans,
                                    type = CardType.DIRECT_QA,
                                    difficulty = Difficulty.MEDIUM,
                                    sourcePage = page.pageNumber,
                                    sourceSection = page.sectionTitle,
                                    evidence = "$pendingQuestion — $ans".take(200),
                                    evidenceVerified = true
                                )
                            )
                        }
                        pendingQuestion = null
                    }
                }
            }
        }
        return result
    }
}

