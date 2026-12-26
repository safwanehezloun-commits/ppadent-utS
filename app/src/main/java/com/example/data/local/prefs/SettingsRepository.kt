package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettingsData
import com.example.domain.model.AppThemePalette
import com.example.domain.model.ModelVariant
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "bataqati_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val DEFAULT_CARD_COUNT = intPreferencesKey("default_card_count")
        val DEFAULT_DIFFICULTY = stringPreferencesKey("default_difficulty")
        val OCR_LANGUAGES = stringSetPreferencesKey("ocr_languages")
        val WRAP_NAVIGATION = booleanPreferencesKey("wrap_navigation")
        val MODEL_VARIANT = stringPreferencesKey("model_variant")
        val MODEL_PATH = stringPreferencesKey("model_path")
        val MODEL_HASH = stringPreferencesKey("model_hash")
        val MODEL_SIZE = longPreferencesKey("model_size_bytes")
        val DAILY_STREAK_DAYS = intPreferencesKey("daily_streak_days")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val REVIEWED_TODAY_COUNT = intPreferencesKey("reviewed_today_count")
        val LAST_STUDY_DATE_KEY = stringPreferencesKey("last_study_date_key")
        val DAILY_GOAL_CARDS = intPreferencesKey("daily_goal_cards")
        val POWER_SAVER_MODE = booleanPreferencesKey("power_saver_mode")
        val RAM_BUDGET_PERCENT = intPreferencesKey("ram_budget_percent")
    }

    val settingsFlow: Flow<AppSettingsData> = context.dataStore.data.map { prefs ->
        val todayKey = LocalDate.now().toString()
        val storedDate = prefs[Keys.LAST_STUDY_DATE_KEY]
        val reviewedToday = if (storedDate == todayKey) prefs[Keys.REVIEWED_TODAY_COUNT] ?: 0 else 0
        val yesterdayKey = LocalDate.now().minusDays(1).toString()
        val rawStreak = prefs[Keys.DAILY_STREAK_DAYS] ?: 0
        val effectiveStreak = if (storedDate == todayKey || storedDate == yesterdayKey) rawStreak else 0

        AppSettingsData(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            themePalette = AppThemePalette.fromKey(prefs[Keys.THEME_PALETTE]),
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            defaultCardCount = prefs[Keys.DEFAULT_CARD_COUNT] ?: 0,
            defaultDifficulty = prefs[Keys.DEFAULT_DIFFICULTY] ?: "mixed",
            ocrLanguages = prefs[Keys.OCR_LANGUAGES] ?: setOf("ara", "eng", "fra"),
            wrapNavigation = prefs[Keys.WRAP_NAVIGATION] ?: false,
            selectedModelVariant = ModelVariant.fromId(prefs[Keys.MODEL_VARIANT]),
            modelPath = prefs[Keys.MODEL_PATH],
            modelHash = prefs[Keys.MODEL_HASH],
            modelSizeBytes = prefs[Keys.MODEL_SIZE] ?: 0L,
            dailyStreakDays = effectiveStreak,
            totalXp = prefs[Keys.TOTAL_XP] ?: 0,
            reviewedTodayCount = reviewedToday,
            lastStudyDateKey = storedDate,
            dailyGoalCards = prefs[Keys.DAILY_GOAL_CARDS] ?: 20,
            powerSaverMode = prefs[Keys.POWER_SAVER_MODE] ?: false,
            ramBudgetPercent = (prefs[Keys.RAM_BUDGET_PERCENT] ?: 60).coerceIn(35, 70)
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.dataStore.edit { it[Keys.THEME_PALETTE] = palette.key }
    }

    suspend fun setDailyGoalCards(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_CARDS] = goal.coerceIn(5, 200) }
    }

    suspend fun setPowerSaverMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.POWER_SAVER_MODE] = enabled }
    }

    suspend fun setRamBudgetPercent(percent: Int) {
        context.dataStore.edit { it[Keys.RAM_BUDGET_PERCENT] = percent.coerceIn(35, 70) }
    }

    suspend fun recordStudyActivity(xpGain: Int, countCard: Boolean = true) {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val yesterdayKey = today.minusDays(1).toString()
        context.dataStore.edit { prefs ->
            val lastDate = prefs[Keys.LAST_STUDY_DATE_KEY]
            val currentStreak = prefs[Keys.DAILY_STREAK_DAYS] ?: 0
            val newStreak = when (lastDate) {
                todayKey -> currentStreak.coerceAtLeast(1)
                yesterdayKey -> currentStreak + 1
                else -> 1
            }
            val currentToday = if (lastDate == todayKey) prefs[Keys.REVIEWED_TODAY_COUNT] ?: 0 else 0
            prefs[Keys.DAILY_STREAK_DAYS] = newStreak
            prefs[Keys.LAST_STUDY_DATE_KEY] = todayKey
            prefs[Keys.REVIEWED_TODAY_COUNT] = if (countCard) currentToday + 1 else currentToday
            prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + xpGain.coerceAtLeast(0)
        }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setReduceMotion(reduce: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = reduce }
    }

    suspend fun setDefaultCardCount(count: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_CARD_COUNT] = count }
    }

    suspend fun setDefaultDifficulty(difficulty: String) {
        context.dataStore.edit { it[Keys.DEFAULT_DIFFICULTY] = difficulty }
    }

    suspend fun setOcrLanguages(languages: Set<String>) {
        context.dataStore.edit { it[Keys.OCR_LANGUAGES] = languages.ifEmpty { setOf("ara") } }
    }

    suspend fun setWrapNavigation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WRAP_NAVIGATION] = enabled }
    }

    suspend fun setSelectedModelVariant(variant: ModelVariant) {
        context.dataStore.edit { it[Keys.MODEL_VARIANT] = variant.id }
    }

    suspend fun saveVerifiedModelMetadata(variant: ModelVariant, path: String, sha256: String, sizeBytes: Long) {
        context.dataStore.edit {
            it[Keys.MODEL_VARIANT] = variant.id
            it[Keys.MODEL_PATH] = path
            it[Keys.MODEL_HASH] = sha256
            it[Keys.MODEL_SIZE] = sizeBytes
        }
    }

    suspend fun clearModelMetadata() {
        context.dataStore.edit {
            it.remove(Keys.MODEL_PATH)
            it.remove(Keys.MODEL_HASH)
            it[Keys.MODEL_SIZE] = 0L
        }
    }
}
