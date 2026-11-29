package dev.ramondantas.habitus.domain.model

import java.time.DayOfWeek

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppLanguage(val label: String) {
    PT_BR("Português (BR)"),
    EN("English")
}

data class AppSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val startDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    val appLockEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.PT_BR,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
