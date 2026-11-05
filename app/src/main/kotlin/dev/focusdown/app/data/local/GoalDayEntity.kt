package dev.focusdown.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The daily goal a day had, saved so later goal changes don't re-judge it. [date] is
 * ISO (yyyy-MM-dd); [goalSeconds] is 0 for a day without a goal.
 */
@Entity(tableName = "goal_days")
data class GoalDayEntity(
    @PrimaryKey val date: String,
    val goalSeconds: Long,
)
