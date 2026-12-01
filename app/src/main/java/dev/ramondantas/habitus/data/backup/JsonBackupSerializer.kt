package dev.ramondantas.habitus.data.backup

import dev.ramondantas.habitus.domain.model.AppLanguage
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import dev.ramondantas.habitus.domain.model.ThemePreference
import dev.ramondantas.habitus.domain.model.TrackingType
import dev.ramondantas.habitus.domain.model.WordCountCalculator
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek

data class HabitusBackupPayload(
    val habits: List<Habit> = emptyList(),
    val entries: List<HabitEntry> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val notes: List<JournalNote> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val schemaVersion: Int = JsonBackupSerializer.CURRENT_SCHEMA_VERSION
)

object JsonBackupSerializer {
    const val CURRENT_SCHEMA_VERSION = 1

    fun serialize(payload: HabitusBackupPayload): String {
        val root = JSONObject().apply {
            put("schemaVersion", payload.schemaVersion)
            put("exportedAtMillis", payload.exportedAtMillis)
            put("habits", JSONArray().apply { payload.habits.forEach { put(habitToJson(it)) } })
            put("entries", JSONArray().apply { payload.entries.forEach { put(entryToJson(it)) } })
            put("tasks", JSONArray().apply { payload.tasks.forEach { put(taskToJson(it)) } })
            put("notes", JSONArray().apply { payload.notes.forEach { put(noteToJson(it)) } })
            put("settings", settingsToJson(payload.settings))
        }
        return root.toString(2)
    }

    fun deserialize(json: String): HabitusBackupPayload {
        val root = JSONObject(json)
        val schemaVersion = root.optInt("schemaVersion", CURRENT_SCHEMA_VERSION)
        require(schemaVersion <= CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: $schemaVersion"
        }

        val habits = root.optJSONArray("habits").mapObjects(::jsonToHabit)
        val entries = root.optJSONArray("entries").mapObjects(::jsonToEntry)
        val tasks = root.optJSONArray("tasks").mapObjects(::jsonToTask)
        val notes = root.optJSONArray("notes").mapObjects(::jsonToNote)
        val settings = root.optJSONObject("settings")?.let(::jsonToSettings) ?: AppSettings()
        val exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis())

        return HabitusBackupPayload(
            habits = habits,
            entries = entries,
            tasks = tasks,
            notes = notes,
            settings = settings,
            exportedAtMillis = exportedAtMillis,
            schemaVersion = schemaVersion
        )
    }

    private fun habitToJson(habit: Habit): JSONObject = JSONObject().apply {
        put("id", habit.id)
        put("name", habit.name)
        put("colorArgb", habit.colorArgb)
        put("trackingType", habit.trackingType.name)
        put("targetAmount", habit.targetAmount)
        put("incrementStep", habit.incrementStep)
        put("durationPeriod", habit.durationPeriod.name)
        put("goalType", habit.goalType.name)
        put("unit", habit.unit.name)
        put("customUnitLabel", habit.customUnitLabel)
        put(
            "repeatSchedule",
            JSONObject().apply {
                put(
                    "daysOfWeek",
                    JSONArray().apply {
                        habit.repeatSchedule.daysOfWeek.forEach { put(it.name) }
                    }
                )
                putNullable("timesPerPeriod", habit.repeatSchedule.timesPerPeriod)
            }
        )
        put("tags", JSONArray().apply { habit.tags.forEach { put(it) } })
        putNullable("milestoneMillis", habit.milestoneMillis)
        putNullable("lastResetAtMillis", habit.lastResetAtMillis)
        put("createdAtMillis", habit.createdAtMillis)
        put("updatedAtMillis", habit.updatedAtMillis)
        putNullable("deletedAtMillis", habit.deletedAtMillis)
    }

    private fun jsonToHabit(obj: JSONObject): Habit {
        val scheduleObj = obj.optJSONObject("repeatSchedule")
        val daysOfWeek = scheduleObj?.optJSONArray("daysOfWeek")
            ?.toStringList()
            ?.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: emptySet()
        val timesPerPeriod = scheduleObj?.optNullableInt("timesPerPeriod")

        return Habit(
            id = obj.getString("id"),
            name = obj.getString("name"),
            colorArgb = obj.getLong("colorArgb"),
            trackingType = enumOrDefault(obj.optNullableString("trackingType"), TrackingType.COUNT),
            targetAmount = obj.optInt("targetAmount", 1),
            incrementStep = obj.optInt("incrementStep", 1),
            durationPeriod = enumOrDefault(obj.optNullableString("durationPeriod"), DurationPeriod.DAILY),
            goalType = enumOrDefault(obj.optNullableString("goalType"), GoalType.AT_LEAST),
            unit = enumOrDefault(obj.optNullableString("unit"), HabitUnit.TIME),
            customUnitLabel = obj.optString("customUnitLabel", ""),
            repeatSchedule = RepeatSchedule(
                daysOfWeek = daysOfWeek,
                timesPerPeriod = timesPerPeriod
            ),
            tags = obj.optJSONArray("tags")?.toStringList()?.toSet() ?: emptySet(),
            milestoneMillis = obj.optNullableLong("milestoneMillis"),
            lastResetAtMillis = obj.optNullableLong("lastResetAtMillis"),
            createdAtMillis = obj.getLong("createdAtMillis"),
            updatedAtMillis = obj.optLong("updatedAtMillis"),
            deletedAtMillis = obj.optNullableLong("deletedAtMillis")
        )
    }

    private fun entryToJson(entry: HabitEntry): JSONObject = JSONObject().apply {
        put("id", entry.id)
        put("habitId", entry.habitId)
        put("epochDay", entry.epochDay)
        put("amount", entry.amount)
        put("isReset", entry.isReset)
        put("timestampMillis", entry.timestampMillis)
        putNullable("deletedAtMillis", entry.deletedAtMillis)
    }

    private fun jsonToEntry(obj: JSONObject): HabitEntry = HabitEntry(
        id = obj.getString("id"),
        habitId = obj.getString("habitId"),
        epochDay = obj.getLong("epochDay"),
        amount = obj.optInt("amount", 1),
        isReset = obj.optBoolean("isReset", false),
        timestampMillis = obj.getLong("timestampMillis"),
        deletedAtMillis = obj.optNullableLong("deletedAtMillis")
    )

    private fun taskToJson(task: TaskItem): JSONObject = JSONObject().apply {
        put("id", task.id)
        put("title", task.title)
        put("colorArgb", task.colorArgb)
        putNullable("dueEpochDay", task.dueEpochDay)
        putNullable("dueTimeMinutes", task.dueTimeMinutes)
        put("repeatType", task.repeatType.name)
        put("repeatDaysOfWeek", JSONArray().apply {
            task.repeatDaysOfWeek.sortedBy { it.value }.forEach { put(it.name) }
        })
        putNullable("repeatDayOfMonth", task.repeatDayOfMonth)
        put("isCompleted", task.isCompleted)
        putNullable("completedAtMillis", task.completedAtMillis)
        put("createdAtMillis", task.createdAtMillis)
        put("updatedAtMillis", task.updatedAtMillis)
        putNullable("deletedAtMillis", task.deletedAtMillis)
    }

    private fun jsonToTask(obj: JSONObject): TaskItem = TaskItem(
        id = obj.getString("id"),
        title = obj.getString("title"),
        colorArgb = obj.getLong("colorArgb"),
        dueEpochDay = obj.optNullableLong("dueEpochDay"),
        dueTimeMinutes = obj.optNullableInt("dueTimeMinutes"),
        repeatType = enumOrDefault(obj.optNullableString("repeatType"), TaskRepeatType.NONE),
        repeatDaysOfWeek = obj.optJSONArray("repeatDaysOfWeek")?.let { arr ->
            (0 until arr.length())
                .mapNotNull { idx -> runCatching { java.time.DayOfWeek.valueOf(arr.getString(idx)) }.getOrNull() }
                .toSet()
        } ?: emptySet(),
        repeatDayOfMonth = obj.optNullableInt("repeatDayOfMonth"),
        isCompleted = obj.optBoolean("isCompleted", false),
        completedAtMillis = obj.optNullableLong("completedAtMillis"),
        createdAtMillis = obj.getLong("createdAtMillis"),
        updatedAtMillis = obj.optLong("updatedAtMillis"),
        deletedAtMillis = obj.optNullableLong("deletedAtMillis")
    )

    private fun noteToJson(note: JournalNote): JSONObject = JSONObject().apply {
        put("id", note.id)
        put("title", note.title)
        put("body", note.body)
        put("labels", JSONArray().apply { note.labels.forEach { put(it) } })
        put("entryType", note.entryType.name)
        putNullable("linkedHabitId", note.linkedHabitId)
        putNullable("moodPercent", note.moodPercent)
        put("wordCount", note.wordCount)
        put("createdAtMillis", note.createdAtMillis)
        put("updatedAtMillis", note.updatedAtMillis)
        putNullable("deletedAtMillis", note.deletedAtMillis)
    }

    private fun jsonToNote(obj: JSONObject): JournalNote {
        val body = obj.getString("body")
        return JournalNote(
            id = obj.getString("id"),
            title = obj.optString("title", ""),
            body = body,
            labels = obj.optJSONArray("labels")?.toStringList()?.toSet() ?: emptySet(),
            entryType = enumOrDefault(obj.optNullableString("entryType"), JournalEntryType.NOTE),
            linkedHabitId = obj.optNullableString("linkedHabitId"),
            moodPercent = obj.optNullableInt("moodPercent"),
            wordCount = obj.optNullableInt("wordCount") ?: WordCountCalculator.countWords(body),
            createdAtMillis = obj.getLong("createdAtMillis"),
            updatedAtMillis = obj.getLong("updatedAtMillis"),
            deletedAtMillis = obj.optNullableLong("deletedAtMillis")
        )
    }

    private fun settingsToJson(settings: AppSettings): JSONObject = JSONObject().apply {
        put("theme", settings.theme.name)
        put("startDayOfWeek", settings.startDayOfWeek.name)
        put("appLockEnabled", settings.appLockEnabled)
        put("hapticEnabled", settings.hapticEnabled)
        put("language", settings.language.name)
        put("updatedAtMillis", settings.updatedAtMillis)
    }

    private fun jsonToSettings(obj: JSONObject): AppSettings = AppSettings(
        theme = enumOrDefault(obj.optNullableString("theme"), ThemePreference.SYSTEM),
        startDayOfWeek = enumOrDefault(obj.optNullableString("startDayOfWeek"), DayOfWeek.SUNDAY),
        appLockEnabled = obj.optBoolean("appLockEnabled", false),
        hapticEnabled = obj.optBoolean("hapticEnabled", true),
        language = enumOrDefault(obj.optNullableString("language"), AppLanguage.PT_BR),
        updatedAtMillis = obj.optNullableLong("updatedAtMillis") ?: System.currentTimeMillis()
    )

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (isNull(key)) null else optInt(key)

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key)

    private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (index in 0 until length()) {
                add(transform(getJSONObject(index)))
            }
        }
    }

    private fun JSONArray.toStringList(): List<String> = buildList(length()) {
        for (index in 0 until length()) {
            add(getString(index))
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
