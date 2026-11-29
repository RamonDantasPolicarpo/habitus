package dev.ramondantas.habitus.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import dev.ramondantas.habitus.domain.model.ReminderSchedule
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

@Entity(tableName = "reminder_schedules")
data class ReminderScheduleEntity(
    @PrimaryKey val id: String,
    val targetId: String,
    val isHabit: Boolean,
    val title: String,
    val colorArgb: Long,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int,
    val daysOfWeekCsv: String,
    val enabled: Boolean
)

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder_schedules ORDER BY hour ASC, minute ASC, title ASC")
    fun observeAll(): Flow<List<ReminderScheduleEntity>>

    @Query("SELECT * FROM reminder_schedules WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getAllEnabled(): List<ReminderScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReminderScheduleEntity)

    @Query("DELETE FROM reminder_schedules WHERE id = :id")
    suspend fun deleteById(id: String)
}

fun ReminderScheduleEntity.toDomain(): ReminderSchedule {
    val days = daysOfWeekCsv
        .split(",")
        .mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) null else runCatching { DayOfWeek.valueOf(trimmed) }.getOrNull()
        }
        .toSet()

    return ReminderSchedule(
        id = id,
        targetId = targetId,
        isHabit = isHabit,
        title = title,
        colorArgb = colorArgb,
        hour = hour,
        minute = minute,
        durationMinutes = durationMinutes,
        daysOfWeek = days,
        enabled = enabled
    )
}

fun ReminderSchedule.toEntity(): ReminderScheduleEntity {
    return ReminderScheduleEntity(
        id = id,
        targetId = targetId,
        isHabit = isHabit,
        title = title,
        colorArgb = colorArgb,
        hour = hour,
        minute = minute,
        durationMinutes = durationMinutes,
        daysOfWeekCsv = daysOfWeek.sortedBy { it.value }.joinToString(",") { it.name },
        enabled = enabled
    )
}
