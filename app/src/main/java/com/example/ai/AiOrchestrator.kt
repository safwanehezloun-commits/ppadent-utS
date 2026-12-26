package com.example.ai

import com.example.data.local.db.DocumentChunkEntity
import com.example.domain.model.BenchmarkReport
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.JobQueueState
import com.example.domain.model.ModelVariant
import com.example.domain.model.OrchestratorJob
import com.example.domain.model.ResourceProfile
import com.example.domain.model.SourcePage
import com.example.pipeline.LocalRagEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ResourcePolicy(
    val profile: ResourceProfile,
    val totalRamBytes: Long,
    val budgetRamBytes: Long,
    val maxConcurrency: Int,
    val chunkTargetChars: Int,
    val contextTokensBudget: Int,
    val recommendedVariant: ModelVariant
)

/**
 * Coordinates heavy local tasks sequentially with RAM-aware budgets:
 * - Default: Tuned for 12GB RAM devices (e.g. RMX3844), ~60% RAM ceiling
 * - Eco / Power Saver: Single-worker mode, compact context, lightweight model recommendation
 */
class AiOrchestrator {

    private val _jobs = MutableStateFlow<List<OrchestratorJob>>(emptyList())
    val jobs: StateFlow<List<OrchestratorJob>> = _jobs.asStateFlow()

    fun computePolicy(
        totalRamBytes: Long,
        ramBudgetPercent: Int,
        powerSaverMode: Boolean
    ): ResourcePolicy {
        val safeTotal = if (totalRamBytes > 0L) totalRamBytes else 8_000_000_000L
        val effectivePct = if (powerSaverMode) minOf(ramBudgetPercent, 40) else ramBudgetPercent.coerceIn(35, 70)
        val budgetBytes = (safeTotal * effectivePct) / 100L
        val gb12 = safeTotal >= 10_000_000_000L

        val profile = if (powerSaverMode) ResourceProfile.POWER_SAVER else ResourceProfile.PERFORMANCE_12GB
        val concurrency = when {
            powerSaverMode -> 1
            gb12 -> 3
            safeTotal >= 7_000_000_000L -> 2
            else -> 1
        }
        val chunkChars = if (powerSaverMode) 480 else if (gb12) 720 else 580
        val contextTokens = when {
            powerSaverMode -> 2048
            gb12 -> 8192
            else -> 4096
        }
        val recommended = when {
            powerSaverMode -> ModelVariant.QWEN_1_5B_Q4_K_M
            budgetBytes >= 6_800_000_000L -> ModelVariant.QWEN3_8B_Q4_K_M
            budgetBytes >= 4_000_000_000L -> ModelVariant.QWEN3_4B_Q4_K_M
            budgetBytes >= 2_200_000_000L -> ModelVariant.QWEN_1_5B_Q4_K_M
            else -> ModelVariant.Q4_K_M
        }
        return ResourcePolicy(
            profile = profile,
            totalRamBytes = safeTotal,
            budgetRamBytes = budgetBytes,
            maxConcurrency = concurrency,
            chunkTargetChars = chunkChars,
            contextTokensBudget = contextTokens,
            recommendedVariant = recommended
        )
    }

    fun enqueue(title: String, kindLabel: String, profile: ResourceProfile): String {
        val id = UUID.randomUUID().toString()
        val job = OrchestratorJob(
            id = id,
            title = title,
            kindLabel = kindLabel,
            state = JobQueueState.QUEUED,
            progressPercent = 0,
            profileUsed = profile,
            updatedAt = System.currentTimeMillis()
        )
        _jobs.update { current -> (listOf(job) + current).take(12) }
        return id
    }

    fun updateJob(id: String, state: JobQueueState, progressPercent: Int, detail: String = "") {
        _jobs.update { list ->
            list.map { j ->
                if (j.id == id) j.copy(
                    state = state,
                    progressPercent = progressPercent.coerceIn(0, 100),
                    detail = detail,
                    updatedAt = System.currentTimeMillis()
                ) else j
            }
        }
    }

    fun clearCompleted() {
        _jobs.update { list ->
            list.filterNot {
                it.state == JobQueueState.COMPLETED || it.state == JobQueueState.CANCELLED
            }
        }
    }

    /**
     * Runs a real, deterministic on-device benchmark measuring chunking + retrieval latencies.
     */
    fun runBenchmark(policy: ResourcePolicy): BenchmarkReport {
        val samplePages = (1..12).map { p ->
            SourcePage(
                pageNumber = p,
                sectionTitle = "الفصل $p: مبادئ الطاقة والتعلم",
                rawText = """
                    الطاقة الحركية تساوي نصف الكتلة مضروبة في مربع السرعة KE = 0.5 * m * v^2.
                    في الصفحة $p ندرس أيضاً التكرار المتباعد الذي يعزز الذاكرة طويلة المدى ويقلل النسيان.
                    القانون الثاني لنيوتن ينص على أن القوة تساوي الكتلة مضروبة في التسارع F = m * a.
                    Spaced repetition optimizes retention across review intervals and strengthens active recall.
                """.trimIndent().repeat(3)
            )
        }
        val doc = ExtractedDocument(
            id = "bench_doc",
            fileName = "benchmark.txt",
            mimeType = "text/plain",
            formatLabel = "TXT",
            fileSizeBytes = 12_000L,
            pages = samplePages,
            detectedSections = samplePages.mapNotNull { it.sectionTitle },
            lowTextPageNumbers = emptyList(),
            detectedLanguage = "ar"
        )

        val t0 = System.nanoTime()
        val chunks: List<DocumentChunkEntity> = LocalRagEngine.chunkDocument(doc, targetChars = policy.chunkTargetChars)
        val t1 = System.nanoTime()

        val nameMap = mapOf("bench_doc" to "benchmark.txt")
        repeat(5) {
            LocalRagEngine.retrieve("ما هو قانون الطاقة الحركية ونيوتن؟", chunks, nameMap, topK = 5)
        }
        val t2 = System.nanoTime()

        return BenchmarkReport(
            profileLabel = policy.profile.labelAr,
            totalRamMb = policy.totalRamBytes / (1024L * 1024L),
            budgetRamMb = policy.budgetRamBytes / (1024L * 1024L),
            concurrencyLimit = policy.maxConcurrency,
            indexingDurationMs = ((t1 - t0) / 1_000_000L).coerceAtLeast(1L),
            retrievalDurationMs = (((t2 - t1) / 5L) / 1_000_000L).coerceAtLeast(1L),
            chunkCountTested = chunks.size,
            nativeRuntimeLinked = NativeLlamaBridge.isLinked
        )
    }
}
