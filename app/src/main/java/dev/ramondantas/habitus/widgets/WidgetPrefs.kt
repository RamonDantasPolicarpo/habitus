package dev.ramondantas.habitus.widgets

import android.content.Context

enum class WidgetThemeMode(val label: String) {
    AUTO("Automático (App/Sistema)"),
    DARK("Escuro"),
    LIGHT("Claro"),
    TRANSLUCENT("Translúcido")
}

enum class HabitListSource(val label: String) {
    ALL_TODAY("Todos os hábitos de hoje"),
    CUSTOM_VIEW("Custom View"),
    MANUAL("Seleção manual")
}

enum class TaskListSource(val label: String) {
    TODAY_AND_OVERDUE("Hoje e atrasadas"),
    ALL_PENDING("Todas as pendentes")
}

data class WidgetConfig(
    val appWidgetId: Int,
    val themeMode: WidgetThemeMode = WidgetThemeMode.AUTO,
    val habitId: String? = null,
    val habitListSource: HabitListSource = HabitListSource.ALL_TODAY,
    val customViewId: String? = null,
    val selectedHabitIds: Set<String> = emptySet(),
    val taskListSource: TaskListSource = TaskListSource.TODAY_AND_OVERDUE
)

object WidgetPrefs {
    private const val PREFS_NAME = "habitus_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context, appWidgetId: Int): WidgetConfig {
        val p = prefs(context)
        val prefix = "w_${appWidgetId}_"
        val theme = runCatching {
            WidgetThemeMode.valueOf(p.getString("${prefix}theme", WidgetThemeMode.AUTO.name)!!)
        }.getOrDefault(WidgetThemeMode.AUTO)
        val habitId = p.getString("${prefix}habit_id", null)
        val habitListSource = runCatching {
            HabitListSource.valueOf(p.getString("${prefix}habit_list_source", HabitListSource.ALL_TODAY.name)!!)
        }.getOrDefault(HabitListSource.ALL_TODAY)
        val customViewId = p.getString("${prefix}custom_view_id", null)
        val selectedHabitIds = p.getStringSet("${prefix}selected_habit_ids", emptySet()).orEmpty()
        val taskListSource = runCatching {
            TaskListSource.valueOf(p.getString("${prefix}task_list_source", TaskListSource.TODAY_AND_OVERDUE.name)!!)
        }.getOrDefault(TaskListSource.TODAY_AND_OVERDUE)

        return WidgetConfig(
            appWidgetId = appWidgetId,
            themeMode = theme,
            habitId = habitId,
            habitListSource = habitListSource,
            customViewId = customViewId,
            selectedHabitIds = selectedHabitIds,
            taskListSource = taskListSource
        )
    }

    fun save(context: Context, config: WidgetConfig) {
        val prefix = "w_${config.appWidgetId}_"
        prefs(context).edit()
            .putString("${prefix}theme", config.themeMode.name)
            .putString("${prefix}habit_id", config.habitId)
            .putString("${prefix}habit_list_source", config.habitListSource.name)
            .putString("${prefix}custom_view_id", config.customViewId)
            .putStringSet("${prefix}selected_habit_ids", config.selectedHabitIds)
            .putString("${prefix}task_list_source", config.taskListSource.name)
            .commit()
    }

    fun delete(context: Context, appWidgetId: Int) {
        val prefix = "w_${appWidgetId}_"
        val p = prefs(context)
        val editor = p.edit()
        p.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }
}
