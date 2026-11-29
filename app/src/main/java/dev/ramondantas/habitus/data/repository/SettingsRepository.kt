package dev.ramondantas.habitus.data.repository

import android.content.Context
import android.content.SharedPreferences
import dev.ramondantas.habitus.domain.model.AppLanguage
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek

class SettingsRepository(
    private val prefs: SharedPreferences
) {
    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setTheme(theme: ThemePreference) {
        persist(_settings.value.copy(theme = theme, updatedAtMillis = System.currentTimeMillis()))
    }

    fun setStartDayOfWeek(dayOfWeek: DayOfWeek) {
        persist(
            _settings.value.copy(
                startDayOfWeek = dayOfWeek,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun setAppLockEnabled(enabled: Boolean) {
        persist(
            _settings.value.copy(
                appLockEnabled = enabled,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun setHapticEnabled(enabled: Boolean) {
        persist(
            _settings.value.copy(
                hapticEnabled = enabled,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun setLanguage(language: AppLanguage) {
        persist(
            _settings.value.copy(
                language = language,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun updateSettings(newSettings: AppSettings) {
        persist(newSettings)
    }

    private fun loadSettings(): AppSettings {
        val theme = prefs.getString(KEY_THEME, null)
            ?.let { raw -> runCatching { ThemePreference.valueOf(raw) }.getOrNull() }
            ?: ThemePreference.SYSTEM
        val startDay = prefs.getString(KEY_START_DAY_OF_WEEK, null)
            ?.let { raw -> runCatching { DayOfWeek.valueOf(raw) }.getOrNull() }
            ?: DayOfWeek.SUNDAY
        val appLockEnabled = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
        val hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
        val language = prefs.getString(KEY_LANGUAGE, null)
            ?.let { raw -> runCatching { AppLanguage.valueOf(raw) }.getOrNull() }
            ?: AppLanguage.PT_BR
        val updatedAtMillis = if (prefs.contains(KEY_UPDATED_AT_MILLIS)) {
            prefs.getLong(KEY_UPDATED_AT_MILLIS, 0L)
        } else {
            System.currentTimeMillis()
        }
        return AppSettings(
            theme = theme,
            startDayOfWeek = startDay,
            appLockEnabled = appLockEnabled,
            hapticEnabled = hapticEnabled,
            language = language,
            updatedAtMillis = updatedAtMillis
        )
    }

    private fun persist(updated: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, updated.theme.name)
            .putString(KEY_START_DAY_OF_WEEK, updated.startDayOfWeek.name)
            .putBoolean(KEY_APP_LOCK_ENABLED, updated.appLockEnabled)
            .putBoolean(KEY_HAPTIC_ENABLED, updated.hapticEnabled)
            .putString(KEY_LANGUAGE, updated.language.name)
            .putLong(KEY_UPDATED_AT_MILLIS, updated.updatedAtMillis)
            .apply()
        _settings.value = updated
    }

    companion object {
        private const val PREFS_NAME = "habitus_settings"
        private const val KEY_THEME = "theme"
        private const val KEY_START_DAY_OF_WEEK = "start_day_of_week"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_UPDATED_AT_MILLIS = "updated_at_millis"

        fun create(context: Context): SettingsRepository {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return SettingsRepository(prefs)
        }
    }
}
