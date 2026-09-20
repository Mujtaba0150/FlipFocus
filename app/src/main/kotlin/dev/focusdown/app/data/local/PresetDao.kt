package dev.focusdown.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetDao {
    @Query("SELECT minutes FROM presets ORDER BY minutes ASC")
    fun observeAll(): Flow<List<Int>>

    @Query("SELECT minutes FROM presets ORDER BY minutes ASC")
    suspend fun getAll(): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(preset: PresetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(presets: List<PresetEntity>)

    @Query("DELETE FROM presets WHERE minutes = :minutes")
    suspend fun delete(minutes: Int)

    @Query("SELECT COUNT(*) FROM presets")
    suspend fun count(): Int
}
