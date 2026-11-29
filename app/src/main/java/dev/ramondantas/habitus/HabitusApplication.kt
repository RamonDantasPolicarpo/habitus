package dev.ramondantas.habitus

import android.app.Application
import androidx.room.Room
import dev.ramondantas.habitus.data.local.HabitusDatabase
import dev.ramondantas.habitus.data.repository.CustomViewRepository
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.data.repository.TaskRepository

class HabitusApplication : Application() {
    val database: HabitusDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            HabitusDatabase::class.java,
            "habitus.db"
        ).fallbackToDestructiveMigration().build()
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
}
