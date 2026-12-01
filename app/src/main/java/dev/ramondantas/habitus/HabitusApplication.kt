package dev.ramondantas.habitus

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.ramondantas.habitus.data.health.HealthConnectManager
import dev.ramondantas.habitus.data.local.HabitusDatabase
import dev.ramondantas.habitus.data.repository.CustomViewRepository
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.data.repository.SettingsRepository
import dev.ramondantas.habitus.data.repository.TaskRepository
import dev.ramondantas.habitus.data.sync.DriveSyncManager
import dev.ramondantas.habitus.notifications.ReminderScheduler
import dev.ramondantas.habitus.widgets.WidgetUpdateHelper

class HabitusApplication : Application() {
    val database: HabitusDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            HabitusDatabase::class.java,
            "habitus.db"
        )
            .addMigrations(MIGRATION_5_6)
            .fallbackToDestructiveMigration()
            .build()
    }

    val habitRepository: HabitRepository by lazy {
        HabitRepository(
            habitDao = database.habitDao(),
            habitEntryDao = database.habitEntryDao(),
            overrideDao = database.habitPeriodOverrideDao()
        )
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepository(taskDao = database.taskDao())
    }

    val customViewRepository: CustomViewRepository by lazy {
        CustomViewRepository(customViewDao = database.customViewDao())
    }

    val journalRepository: JournalRepository by lazy {
        JournalRepository(
            journalDao = database.journalDao(),
            habitRepository = habitRepository
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(
            prefs = applicationContext.getSharedPreferences("habitus_settings", MODE_PRIVATE)
        )
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(context = applicationContext)
    }

    val healthConnectManager: HealthConnectManager by lazy {
        HealthConnectManager(context = applicationContext)
    }

    val driveSyncManager: DriveSyncManager by lazy {
        DriveSyncManager(
            context = applicationContext,
            habitDao = database.habitDao(),
            habitEntryDao = database.habitEntryDao(),
            taskDao = database.taskDao(),
            journalDao = database.journalDao(),
            settingsRepository = settingsRepository
        )
    }

    override fun onCreate() {
        super.onCreate()
        driveSyncManager.schedulePeriodicSync()
        WidgetUpdateHelper.scheduleMidnightRefresh(this)
    }

    companion object {
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatDaysCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatDayOfMonth INTEGER")
            }
        }
    }
}
