package dev.ramondantas.habitus.widgets

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.MainActivity
import dev.ramondantas.habitus.ui.theme.performSubtleLogFeedback
import kotlinx.coroutines.flow.first
import java.time.LocalDate

object WidgetActionParams {
    val HabitId = ActionParameters.Key<String>("habit_id")
    val IncrementStep = ActionParameters.Key<Int>("increment_step")
    val TaskId = ActionParameters.Key<String>("task_id")

    const val EXTRA_WIDGET_HABIT_ID = "extra_widget_habit_id"
    const val EXTRA_WIDGET_OPEN_NEW_TASK = "extra_widget_open_new_task"
    const val EXTRA_WIDGET_TAB = "extra_widget_tab"
}

class LogHabitWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[WidgetActionParams.HabitId] ?: return
        val step = (parameters[WidgetActionParams.IncrementStep] ?: 1).coerceAtLeast(1)
        val app = context.applicationContext as HabitusApplication
        val settings = app.settingsRepository.settings.first()

        app.habitRepository.logEntry(
            habitId = habitId,
            date = LocalDate.now(),
            amount = step
        )
        performSubtleLogFeedback(context, settings.hapticEnabled)
        app.driveSyncManager.triggerDebouncedSync()
        WidgetUpdateHelper.updateAllWidgets(context)
    }
}

class ToggleTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetActionParams.TaskId] ?: return
        val app = context.applicationContext as HabitusApplication
        val settings = app.settingsRepository.settings.first()
        val task = app.taskRepository.observeAllTasks().first().find { it.id == taskId } ?: return

        app.taskRepository.toggleTaskCompletion(task, LocalDate.now())
        performSubtleLogFeedback(context, settings.hapticEnabled)
        app.driveSyncManager.triggerDebouncedSync()
        WidgetUpdateHelper.updateAllWidgets(context)
    }
}

object WidgetLaunchIntents {
    fun openHabit(context: Context, habitId: String? = null): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (habitId != null) {
                putExtra(WidgetActionParams.EXTRA_WIDGET_HABIT_ID, habitId)
            }
        }
    }

    fun openTasks(context: Context, openNewTask: Boolean = false): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(WidgetActionParams.EXTRA_WIDGET_TAB, "Tracker")
            putExtra(WidgetActionParams.EXTRA_WIDGET_OPEN_NEW_TASK, openNewTask)
        }
    }
}
