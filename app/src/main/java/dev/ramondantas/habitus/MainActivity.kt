package dev.ramondantas.habitus

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dev.ramondantas.habitus.ui.HabitusApp

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HabitusApplication
        setContent {
            HabitusApp(
                database = app.database,
                habitRepository = app.habitRepository,
                taskRepository = app.taskRepository,
                customViewRepository = app.customViewRepository,
                journalRepository = app.journalRepository,
                settingsRepository = app.settingsRepository,
                reminderScheduler = app.reminderScheduler,
                healthConnectManager = app.healthConnectManager,
                driveSyncManager = app.driveSyncManager
            )
        }
    }
}
