package dev.ramondantas.habitus.domain.model

import java.time.DayOfWeek

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class AppSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val startDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    val appLockEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
