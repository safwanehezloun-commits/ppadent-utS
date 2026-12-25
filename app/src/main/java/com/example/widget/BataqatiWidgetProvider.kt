package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Lightweight zero-dependency Home Screen Widget showing daily study goal,
 * due cards badge, streak days, and total XP using cached SharedPreferences.
 */
class BataqatiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildRemoteViews(context)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        private const val PREFS_NAME = "bataqati_widget_cache"
        private const val KEY_DUE_COUNT = "due_count"
        private const val KEY_REVIEWED_TODAY = "reviewed_today"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_TOTAL_XP = "total_xp"

        fun updateCacheAndRefresh(
            context: Context,
            dueCount: Int,
            reviewedToday: Int,
            dailyGoal: Int,
            streakDays: Int,
            totalXp: Int
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_DUE_COUNT, dueCount.coerceAtLeast(0))
                .putInt(KEY_REVIEWED_TODAY, reviewedToday.coerceAtLeast(0))
                .putInt(KEY_DAILY_GOAL, dailyGoal.coerceAtLeast(1))
                .putInt(KEY_STREAK_DAYS, streakDays.coerceAtLeast(0))
                .putInt(KEY_TOTAL_XP, totalXp.coerceAtLeast(0))
                .apply()

            refreshAllWidgets(context)
        }

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, BataqatiWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = buildRemoteViews(context)
                manager.updateAppWidget(ids, views)
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val due = prefs.getInt(KEY_DUE_COUNT, 0)
            val reviewed = prefs.getInt(KEY_REVIEWED_TODAY, 0)
            val goal = prefs.getInt(KEY_DAILY_GOAL, 20).coerceAtLeast(1)
            val streak = prefs.getInt(KEY_STREAK_DAYS, 0)
            val xp = prefs.getInt(KEY_TOTAL_XP, 0)
            val pct = ((reviewed.toFloat() / goal.toFloat()) * 100f).toInt().coerceIn(0, 100)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return RemoteViews(context.packageName, R.layout.widget_bataqati).apply {
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                setTextViewText(R.id.widget_due_badge, "$due مستحقة")
                setTextViewText(R.id.widget_progress_label, "هدف اليوم: $reviewed / $goal بطاقة ($pct%)")
                setProgressBar(R.id.widget_progress_bar, 100, pct, false)
                setTextViewText(R.id.widget_stats_row, "سلسلة: $streak يوم  •  $xp XP")
            }
        }
    }
}
