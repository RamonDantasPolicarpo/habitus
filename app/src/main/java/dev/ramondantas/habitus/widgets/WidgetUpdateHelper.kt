package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll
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

    fun updateAllWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            updateAllWidgets(appContext)
        }
    }

    suspend fun updateAllWidgets(context: Context) {
        runCatching { CompactHabitWidget().updateAll(context) }
        runCatching { BarHeatmapHabitWidget().updateAll(context) }
        runCatching { CardHeatmapHabitWidget().updateAll(context) }
        runCatching { HabitListWidget().updateAll(context) }
        runCatching { TaskListWidget().updateAll(context) }
        runCatching { FocusHabitWidget().updateAll(context) }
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
