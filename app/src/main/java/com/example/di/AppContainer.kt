package com.example.di

import android.content.Context
import com.example.ai.AiOrchestrator
import com.example.ai.LocalInferenceEngine
import com.example.ai.LocalStructuredCardEngine
import com.example.ai.ModelManager
import com.example.data.local.db.AppDatabase
import com.example.data.local.prefs.SettingsRepository
import com.example.data.repository.DeckRepository
import com.example.data.repository.LearningHubRepository
import com.example.pipeline.DocumentExtractor
import com.example.pipeline.GenerationPipeline

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.getInstance(appContext)
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val deckRepository: DeckRepository = DeckRepository(
        deckDao = database.deckDao(),
        flashcardDao = database.flashcardDao(),
        sourceDocumentDao = database.sourceDocumentDao(),
        generationJobDao = database.generationJobDao(),
        reviewLogDao = database.reviewLogDao()
    )
    val learningHubRepository: LearningHubRepository = LearningHubRepository(
        subjectDao = database.subjectDao(),
        sourceDocumentDao = database.sourceDocumentDao(),
        chunkDao = database.documentChunkDao(),
        artifactDao = database.learningArtifactDao(),
        noteDao = database.studyNoteDao(),
        reviewLogDao = database.reviewLogDao(),
        examDao = database.examDao(),
        studyTaskDao = database.studyTaskDao(),
        tutorDao = database.tutorDao()
    )
    val documentExtractor: DocumentExtractor = DocumentExtractor(appContext)
    val modelManager: ModelManager = ModelManager(appContext, settingsRepository)
    val aiOrchestrator: AiOrchestrator = AiOrchestrator()
    val inferenceEngine: LocalInferenceEngine = LocalStructuredCardEngine()
    val generationPipeline: GenerationPipeline = GenerationPipeline(
        engine = inferenceEngine,
        jobDao = database.generationJobDao()
    )
}
