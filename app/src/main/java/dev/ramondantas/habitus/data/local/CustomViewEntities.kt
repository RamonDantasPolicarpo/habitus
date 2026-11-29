package dev.ramondantas.habitus.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_views")
data class CustomViewEntity(
    @PrimaryKey val id: String,
    val name: String,
    val filterTagsCsv: String,
    val completionMode: String,
    val sortOrder: Int,
    val isDefault: Boolean
)

@Dao
interface CustomViewDao {
    @Query("SELECT * FROM custom_views ORDER BY sortOrder ASC, name ASC")
    fun observeViews(): Flow<List<CustomViewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertView(view: CustomViewEntity)

    @Query("DELETE FROM custom_views WHERE id = :viewId")
    suspend fun deleteView(viewId: String)

    @Query("UPDATE custom_views SET isDefault = 0")
    suspend fun clearDefaultFlags()
}
