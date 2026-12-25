package com.example.di

import android.content.Context
import com.example.ai.LocalInferenceEngine
import com.example.ai.LocalStructuredCardEngine
import com.example.ai.ModelManager
import com.example.data.local.db.AppDatabase
import com.example.data.local.prefs.SettingsRepository
import com.example.data.repository.DeckRepository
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
        generationJobDao = database.generationJobDao()
    )
    val documentExtractor: DocumentExtractor = DocumentExtractor(appContext)
    val modelManager: ModelManager = ModelManager(appContext, settingsRepository)
    val inferenceEngine: LocalInferenceEngine = LocalStructuredCardEngine()
    val generationPipeline: GenerationPipeline = GenerationPipeline(
        engine = inferenceEngine,
        jobDao = database.generationJobDao()
    )
}
