package dev.focusdown.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import dev.focusdown.app.R
import dev.focusdown.app.domain.stats.Milestone
import dev.focusdown.app.domain.stats.MilestoneKind

/** "10 hours focused", "7-day streak"… */
@Composable
fun milestoneTitle(milestone: Milestone): String = pluralStringResource(
    when (milestone.kind) {
        MilestoneKind.TOTAL_HOURS -> R.plurals.milestone_hours
        MilestoneKind.DAY_STREAK -> R.plurals.milestone_day_streak
        MilestoneKind.SESSIONS -> R.plurals.milestone_sessions
        MilestoneKind.GOAL_STREAK -> R.plurals.milestone_goal_streak
    },
    milestone.target,
    milestone.target,
)
