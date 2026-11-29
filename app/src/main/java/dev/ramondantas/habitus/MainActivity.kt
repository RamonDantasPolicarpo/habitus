package dev.ramondantas.habitus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.ramondantas.habitus.ui.HabitusApp
import dev.ramondantas.habitus.ui.theme.HabitusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HabitusApplication
        setContent {
            HabitusTheme {
                HabitusApp(
                    database = app.database,
                    habitRepository = app.habitRepository,
                    taskRepository = app.taskRepository,
                    customViewRepository = app.customViewRepository,
                    journalRepository = app.journalRepository
                )
            }
        }
    }
}
