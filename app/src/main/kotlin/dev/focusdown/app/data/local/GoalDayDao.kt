package dev.focusdown.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDayDao {
    @Query("SELECT * FROM goal_days")
    fun observeAll(): Flow<List<GoalDayEntity>>

    @Query("SELECT * FROM goal_days")
    suspend fun getAll(): List<GoalDayEntity>

    @Query("SELECT MAX(date) FROM goal_days")
    suspend fun lastDate(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(days: List<GoalDayEntity>)

    /** For backups: days already saved here are kept. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(days: List<GoalDayEntity>)
}
