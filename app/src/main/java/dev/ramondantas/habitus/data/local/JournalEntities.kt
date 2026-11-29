package dev.ramondantas.habitus.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "journal_notes",
    indices = [Index("linkedHabitId"), Index("createdAtMillis")]
)
data class JournalNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val labelsCsv: String,
    val entryType: String,
    val linkedHabitId: String?,
    val moodPercent: Int?,
    val wordCount: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long?
)

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_notes WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis DESC")
    fun observeActiveNotes(): Flow<List<JournalNoteEntity>>

    @Query("SELECT * FROM journal_notes ORDER BY createdAtMillis DESC")
    fun observeAllNotesIncludingDeleted(): Flow<List<JournalNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: JournalNoteEntity)

    @Query("UPDATE journal_notes SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE id = :id")
    suspend fun softDelete(id: String, deletedAtMillis: Long)
}
