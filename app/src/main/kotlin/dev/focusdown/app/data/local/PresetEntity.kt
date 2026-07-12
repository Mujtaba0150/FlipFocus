package dev.focusdown.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A saved quick-pick duration, in minutes. The value itself is the key — no duplicates. */
@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey val minutes: Int,
)
