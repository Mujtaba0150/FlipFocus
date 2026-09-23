package dev.focusdown.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val label: String,
    /** Display order, lowest first. Set by drag-to-reorder in Settings → Categories. */
    @ColumnInfo(defaultValue = "0") val position: Int = 0,
)
