package dev.ramondantas.habitus.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val colorArgb: Long,
    val dueEpochDay: Long?,
    val dueTimeMinutes: Int?,
    val repeatType: String,
    val repeatDaysCsv: String = "",
    val repeatDayOfMonth: Int? = null,
    val isCompleted: Boolean,
    val completedAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long?
)

@Entity(
    tableName = "task_completions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId"), Index("completedEpochDay")]
)
data class TaskCompletionRecordEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val completedEpochDay: Long,
    val completedAtMillis: Long
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAtMillis IS NULL ORDER BY isCompleted ASC, dueEpochDay ASC, createdAtMillis ASC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAtMillis ASC")
    fun observeAllTasksIncludingDeleted(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_completions ORDER BY completedAtMillis DESC")
    fun observeCompletions(): Flow<List<TaskCompletionRecordEntity>>

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(record: TaskCompletionRecordEntity)

    @Query("DELETE FROM task_completions WHERE taskId = :taskId AND completedEpochDay = :completedEpochDay")
    suspend fun deleteCompletionForDay(taskId: String, completedEpochDay: Long)
}
