package dev.focusdown.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    // rowid breaks ties, so rows sharing a position keep their creation order.
    @Query("SELECT * FROM categories ORDER BY position ASC, rowid ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY position ASC, rowid ASC")
    suspend fun getAll(): List<CategoryEntity>

    /** The position a newly added category should take, i.e. after every existing one. */
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM categories")
    suspend fun nextPosition(): Int

    @Query("UPDATE categories SET position = :position WHERE id = :id")
    suspend fun setPosition(id: String, position: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET label = :label WHERE id = :id")
    suspend fun rename(id: String, label: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}
