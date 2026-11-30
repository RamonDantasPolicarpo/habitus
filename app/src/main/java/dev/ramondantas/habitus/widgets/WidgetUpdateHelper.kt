package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object WidgetUpdateHelper {
    private const val MIDNIGHT_WORK_NAME = "habitus_widget_midnight_refresh"
    private val REFRESH_NONCE_KEY = longPreferencesKey("refresh_nonce")

    fun updateAllWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            updateAllWidgets(appContext)
        }
    }

    fun updateSingleWidgetAsync(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val manager = GlanceAppWidgetManager(appContext)
            val glanceId = runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull() ?: return@launch
            val nonce = System.nanoTime()
            updateAppWidgetState(appContext, glanceId) { prefs ->
                prefs[REFRESH_NONCE_KEY] = nonce
            }
            val providerClass = android.appwidget.AppWidgetManager.getInstance(appContext)
                .getAppWidgetInfo(appWidgetId)?.provider?.className.orEmpty()
            val widget: GlanceAppWidget = when {
                providerClass.endsWith("BarHeatmapHabitWidgetReceiver") -> BarHeatmapHabitWidget()
                providerClass.endsWith("CardHeatmapHabitWidgetReceiver") -> CardHeatmapHabitWidget()
                providerClass.endsWith("HabitListWidgetReceiver") -> HabitListWidget()
                providerClass.endsWith("TaskListWidgetReceiver") -> TaskListWidget()
                providerClass.endsWith("FocusHabitWidgetReceiver") -> FocusHabitWidget()
                else -> CompactHabitWidget()
            }
            runCatching { widget.update(appContext, glanceId) }
        }
    }

    suspend fun updateAllWidgets(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val nonce = System.nanoTime()
        val widgets: List<GlanceAppWidget> = listOf(
            CompactHabitWidget(),
            BarHeatmapHabitWidget(),
            CardHeatmapHabitWidget(),
            HabitListWidget(),
            TaskListWidget(),
            FocusHabitWidget()
        )
        for (widget in widgets) {
            runCatching {
                val ids = manager.getGlanceIds(widget.javaClass)
                for (glanceId in ids) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[REFRESH_NONCE_KEY] = nonce
                    }
                    widget.update(context, glanceId)
                }
            }
        }
    }

    fun scheduleMidnightRefresh(context: Context) {
        val now = LocalDateTime.now()
        val nextMidnight = LocalDate.now().plusDays(1).atTime(0, 0, 5)
        val delayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(60_000L)

        val request = OneTimeWorkRequestBuilder<MidnightWidgetRefreshWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            MIDNIGHT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class MidnightWidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        WidgetUpdateHelper.updateAllWidgets(applicationContext)
        WidgetUpdateHelper.scheduleMidnightRefresh(applicationContext)
        return Result.success()
    }
}
