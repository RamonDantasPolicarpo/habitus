package dev.ramondantas.habitus.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.MainActivity
import dev.ramondantas.habitus.R
import dev.ramondantas.habitus.domain.model.ReminderSchedule
import dev.ramondantas.habitus.domain.model.ReminderScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Habit & Task Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled time-block reminders for habits and tasks"
        }
        val timerChannel = NotificationChannel(
            CHANNEL_TIMER_ID,
            "Timer",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a focus or countdown timer finishes"
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)
        notificationManager.createNotificationChannel(timerChannel)
    }

    fun showTimerCompletionNotification(habitName: String?) {
        ensureNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val openAppIntent = PendingIntent.getActivity(
            context,
            TIMER_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val contentText = if (!habitName.isNullOrBlank()) {
            "Sessão concluída · $habitName"
        } else {
            "Sessão do cronômetro concluída"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_TIMER_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Habitus Timer")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        notificationManager.notify(TIMER_NOTIFICATION_ID, notification)
    }

    fun schedule(schedule: ReminderSchedule, nowMillis: Long = System.currentTimeMillis()) {
        if (!schedule.enabled) {
            cancel(schedule.id)
            return
        }
        val triggerAtMillis = ReminderScheduleCalculator.nextTriggerAtMillis(schedule, nowMillis)
            ?: return

        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_TARGET_ID, schedule.targetId)
            putExtra(EXTRA_IS_HABIT, schedule.isHabit)
            putExtra(EXTRA_TITLE, schedule.title)
            putExtra(EXTRA_COLOR_ARGB, schedule.colorArgb)
            putExtra(EXTRA_HOUR, schedule.hour)
            putExtra(EXTRA_MINUTE, schedule.minute)
            putExtra(EXTRA_DURATION_MINUTES, schedule.durationMinutes)
            putExtra(
                EXTRA_DAYS_CSV,
                schedule.daysOfWeek.sortedBy { it.value }.joinToString(",") { it.name }
            )
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            schedule.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactOrFallback(triggerAtMillis, pendingIntent)
    }

    fun scheduleSnooze(
        scheduleId: String,
        targetId: String,
        isHabit: Boolean,
        title: String,
        delayMinutes: Long
    ) {
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_TARGET_ID, targetId)
            putExtra(EXTRA_IS_HABIT, isHabit)
            putExtra(EXTRA_TITLE, title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (scheduleId + "_snooze").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(triggerAtMillis, pendingIntent)
    }

    fun cancel(scheduleId: String) {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_FIRE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun showReminderNotification(
        scheduleId: String,
        targetId: String,
        isHabit: Boolean,
        title: String
    ) {
        ensureNotificationChannel()
        val notificationId = scheduleId.hashCode()

        val completeIntent = actionPendingIntent(
            action = ACTION_COMPLETE,
            requestCode = (scheduleId + ACTION_COMPLETE).hashCode(),
            scheduleId = scheduleId,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            notificationId = notificationId
        )
        val logEntryIntent = actionPendingIntent(
            action = ACTION_LOG_ENTRY,
            requestCode = (scheduleId + ACTION_LOG_ENTRY).hashCode(),
            scheduleId = scheduleId,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            notificationId = notificationId
        )
        val snooze15Intent = actionPendingIntent(
            action = ACTION_SNOOZE_15,
            requestCode = (scheduleId + ACTION_SNOOZE_15).hashCode(),
            scheduleId = scheduleId,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            notificationId = notificationId
        )
        val snooze60Intent = actionPendingIntent(
            action = ACTION_SNOOZE_60,
            requestCode = (scheduleId + ACTION_SNOOZE_60).hashCode(),
            scheduleId = scheduleId,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            notificationId = notificationId
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(if (isHabit) "Scheduled habit reminder" else "Scheduled task reminder")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, "Complete", completeIntent)
            .apply {
                if (isHabit) {
                    addAction(0, "Log Entry", logEntryIntent)
                }
            }
            .addAction(0, "Snooze 15 min", snooze15Intent)
            .addAction(0, "Snooze 1 hr", snooze60Intent)

        try {
            notificationManager.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on API 33+.
        }
    }

    private fun actionPendingIntent(
        action: String,
        requestCode: Int,
        scheduleId: String,
        targetId: String,
        isHabit: Boolean,
        title: String,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_TARGET_ID, targetId)
            putExtra(EXTRA_IS_HABIT, isHabit)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm.
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    companion object {
        const val CHANNEL_ID = "habitus_reminders"
        const val CHANNEL_TIMER_ID = "habitus_timer"
        private const val TIMER_NOTIFICATION_ID = 9001

        const val ACTION_FIRE = "dev.ramondantas.habitus.action.REMINDER_FIRE"
        const val ACTION_COMPLETE = "dev.ramondantas.habitus.action.REMINDER_COMPLETE"
        const val ACTION_LOG_ENTRY = "dev.ramondantas.habitus.action.REMINDER_LOG_ENTRY"
        const val ACTION_SNOOZE_15 = "dev.ramondantas.habitus.action.REMINDER_SNOOZE_15"
        const val ACTION_SNOOZE_60 = "dev.ramondantas.habitus.action.REMINDER_SNOOZE_60"

        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_TARGET_ID = "extra_target_id"
        const val EXTRA_IS_HABIT = "extra_is_habit"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_COLOR_ARGB = "extra_color_argb"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_DAYS_CSV = "extra_days_csv"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val scheduler = ReminderScheduler(context)

        when (action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                scheduler.ensureNotificationChannel()
            }

            ReminderScheduler.ACTION_FIRE -> {
                val scheduleId = intent.getStringExtra(ReminderScheduler.EXTRA_SCHEDULE_ID) ?: return
                val targetId = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ID) ?: return
                val isHabit = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_HABIT, true)
                val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"

                scheduler.showReminderNotification(
                    scheduleId = scheduleId,
                    targetId = targetId,
                    isHabit = isHabit,
                    title = title
                )

                val daysCsv = intent.getStringExtra(ReminderScheduler.EXTRA_DAYS_CSV)
                if (!daysCsv.isNullOrBlank()) {
                    val days = daysCsv.split(",")
                        .mapNotNull { runCatching { DayOfWeek.valueOf(it.trim()) }.getOrNull() }
                        .toSet()
                    if (days.isNotEmpty()) {
                        val recurring = ReminderSchedule(
                            id = scheduleId,
                            targetId = targetId,
                            isHabit = isHabit,
                            title = title,
                            colorArgb = intent.getLongExtra(ReminderScheduler.EXTRA_COLOR_ARGB, 0xFF38BDF8),
                            hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 9),
                            minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0),
                            durationMinutes = intent.getIntExtra(ReminderScheduler.EXTRA_DURATION_MINUTES, 30),
                            daysOfWeek = days,
                            enabled = true
                        )
                        scheduler.schedule(recurring, System.currentTimeMillis() + 60_000L)
                    }
                }
            }

            ReminderScheduler.ACTION_COMPLETE,
            ReminderScheduler.ACTION_LOG_ENTRY -> {
                val targetId = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ID) ?: return
                val isHabit = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_HABIT, true)
                dismissNotification(context, intent)

                val app = context.applicationContext as? HabitusApplication ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (isHabit) {
                            val habit = app.habitRepository.getHabitById(targetId)
                            app.habitRepository.logEntry(
                                habitId = targetId,
                                amount = habit?.incrementStep?.coerceAtLeast(1) ?: 1
                            )
                        } else {
                            val task = app.taskRepository.observeAllTasks().first()
                                .find { it.id == targetId }
                            if (task != null && !task.isCompleted) {
                                app.taskRepository.toggleTaskCompletion(task)
                            }
                        }
                        app.driveSyncManager.triggerDebouncedSync()
                        dev.ramondantas.habitus.widgets.WidgetUpdateHelper.updateAllWidgets(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ReminderScheduler.ACTION_SNOOZE_15 -> {
                handleSnooze(context, intent, scheduler, delayMinutes = 15L)
            }

            ReminderScheduler.ACTION_SNOOZE_60 -> {
                handleSnooze(context, intent, scheduler, delayMinutes = 60L)
            }
        }
    }

    private fun handleSnooze(
        context: Context,
        intent: Intent,
        scheduler: ReminderScheduler,
        delayMinutes: Long
    ) {
        val scheduleId = intent.getStringExtra(ReminderScheduler.EXTRA_SCHEDULE_ID) ?: return
        val targetId = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_ID) ?: return
        val isHabit = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_HABIT, true)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
        dismissNotification(context, intent)
        scheduler.scheduleSnooze(
            scheduleId = scheduleId,
            targetId = targetId,
            isHabit = isHabit,
            title = title,
            delayMinutes = delayMinutes
        )
    }

    private fun dismissNotification(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notificationId)
        }
    }
}
