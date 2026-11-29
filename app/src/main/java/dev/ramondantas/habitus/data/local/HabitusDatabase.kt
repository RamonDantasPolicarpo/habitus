package dev.ramondantas.habitus.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorArgb: Long,
    val trackingType: String,
    val targetAmount: Int,
    val incrementStep: Int,
    val durationPeriod: String,
    val goalType: String,
    val unit: String,
    val customUnitLabel: String,
    val repeatDaysCsv: String,
    val timesPerPeriod: Int?,
    val tagsCsv: String = "",
    val healthMetricType: String? = null,
    val milestoneMillis: Long?,
    val lastResetAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long?
)

@Entity(
    tableName = "habit_entries",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index("epochDay")]
)
data class HabitEntryEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val epochDay: Long,
    val amount: Int,
    val isReset: Boolean,
    val timestampMillis: Long,
    val deletedAtMillis: Long?
)

@Entity(
    tableName = "habit_period_overrides",
    primaryKeys = ["habitId", "periodKey"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId")]
)
data class HabitPeriodOverrideEntity(
    val habitId: String,
    val periodKey: String,
    val state: String,
    val updatedAtMillis: Long
)

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAtMillis ASC")
    fun observeAllHabitsIncludingDeleted(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: HabitEntity)
}

@Dao
interface HabitEntryDao {
    @Query("SELECT * FROM habit_entries WHERE deletedAtMillis IS NULL")
    fun observeAllActiveEntries(): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habit_entries")
    fun observeAllEntriesIncludingDeleted(): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND deletedAtMillis IS NULL ORDER BY epochDay DESC, timestampMillis DESC")
    fun observeEntriesForHabit(habitId: String): Flow<List<HabitEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HabitEntryEntity)

    @Query("UPDATE habit_entries SET deletedAtMillis = :deletedAtMillis WHERE id = :entryId")
    suspend fun softDelete(entryId: String, deletedAtMillis: Long)
}

@Dao
interface HabitPeriodOverrideDao {
    @Query("SELECT * FROM habit_period_overrides")
    fun observeAll(): Flow<List<HabitPeriodOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: HabitPeriodOverrideEntity)

    @Query("DELETE FROM habit_period_overrides WHERE habitId = :habitId AND periodKey = :periodKey")
    suspend fun delete(habitId: String, periodKey: String)
}

@Database(
    entities = [
        HabitEntity::class,
        HabitEntryEntity::class,
        HabitPeriodOverrideEntity::class,
        TaskEntity::class,
        TaskCompletionRecordEntity::class,
        CustomViewEntity::class,
        JournalNoteEntity::class,
        ReminderScheduleEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class HabitusDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitEntryDao(): HabitEntryDao
    abstract fun habitPeriodOverrideDao(): HabitPeriodOverrideDao
    abstract fun taskDao(): TaskDao
    abstract fun customViewDao(): CustomViewDao
    abstract fun journalDao(): JournalDao
    abstract fun reminderDao(): ReminderDao
}
