package dev.focusdown.app.widget

import dev.focusdown.app.data.settings.PomodoroTileDefaults
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.focusdown.app.MainActivity
import dev.focusdown.app.domain.engine.PomodoroPlan

/** What a tapped home-screen widget asks the app to do once it opens. */
sealed interface WidgetLaunch {

    /** Today / Streak widgets: open the Stats tab. */
    data object OpenStats : WidgetLaunch

    /** Grid widget: open the Stats tab at the consistency grid. */
    data object OpenStatsGrid : WidgetLaunch

    /**
     * Timer widget or Quick Settings tile: start a session of [minutes] with its own options.
     * [categoryId] `null` (a widget set to ask): the app asks for one before it starts.
     */
    data class StartTimer(
        val minutes: Int,
        val overtime: Boolean,
        val dnd: Boolean,
        val noPause: Boolean,
        val categoryId: String? = null,
    ) : WidgetLaunch

    /** Pomodoro widget: start its plan, every round saved under [categoryId] (`null`: ask first). */
    data class StartPomodoro(
        val plan: PomodoroPlan,
        val categoryId: String?,
        val dnd: Boolean,
        val noPause: Boolean,
    ) : WidgetLaunch

    /** The session notification's Give up / End: open the Timer screen asking to confirm it. */
    data object ConfirmEnd : WidgetLaunch

    companion object {
        private const val ACTION_CONFIRM_END = "dev.focusdown.app.CONFIRM_END"
        private const val ACTION_START_POMODORO = "dev.focusdown.app.widget.START_POMODORO"
        private const val EXTRA_FOCUS = "focus_minutes"
        private const val EXTRA_SHORT_BREAK = "short_break_minutes"
        private const val EXTRA_LONG_BREAK = "long_break_minutes"
        private const val EXTRA_LONG_EVERY = "long_break_every"
        private const val EXTRA_ROUNDS = "rounds"
        private const val ACTION_OPEN_STATS = "dev.focusdown.app.widget.OPEN_STATS"
        private const val ACTION_OPEN_STATS_GRID = "dev.focusdown.app.widget.OPEN_STATS_GRID"
        private const val ACTION_START_TIMER = "dev.focusdown.app.widget.START_TIMER"
        private const val EXTRA_MINUTES = "minutes"
        private const val EXTRA_OVERTIME = "overtime"
        private const val EXTRA_DND = "dnd"
        private const val EXTRA_NO_PAUSE = "no_pause"
        private const val EXTRA_CATEGORY = "category"

        fun from(intent: Intent): WidgetLaunch? = when (intent.action) {
            ACTION_CONFIRM_END -> ConfirmEnd
            ACTION_OPEN_STATS -> OpenStats
            ACTION_OPEN_STATS_GRID -> OpenStatsGrid
            ACTION_START_TIMER -> intent.getIntExtra(EXTRA_MINUTES, 0).takeIf { it > 0 }?.let { minutes ->
                StartTimer(
                    minutes = minutes,
                    overtime = intent.getBooleanExtra(EXTRA_OVERTIME, false),
                    dnd = intent.getBooleanExtra(EXTRA_DND, false),
                    noPause = intent.getBooleanExtra(EXTRA_NO_PAUSE, false),
                    categoryId = intent.getStringExtra(EXTRA_CATEGORY),
                )
            }
            ACTION_START_POMODORO -> {
                val defaults = PomodoroPlan()
                fun int(key: String, default: Int, max: Int) = intent.getIntExtra(key, default).coerceIn(1, max)
                StartPomodoro(
                    plan = PomodoroPlan(
                        focusMinutes = int(EXTRA_FOCUS, defaults.focusMinutes, 999),
                        shortBreakMinutes = int(EXTRA_SHORT_BREAK, defaults.shortBreakMinutes, 999),
                        longBreakMinutes = int(EXTRA_LONG_BREAK, defaults.longBreakMinutes, 999),
                        longBreakEvery = int(EXTRA_LONG_EVERY, defaults.longBreakEvery, PomodoroPlan.MAX_ROUNDS),
                        rounds = int(EXTRA_ROUNDS, defaults.rounds, PomodoroPlan.MAX_ROUNDS),
                    ),
                    categoryId = intent.getStringExtra(EXTRA_CATEGORY),
                    dnd = intent.getBooleanExtra(EXTRA_DND, false),
                    noPause = intent.getBooleanExtra(EXTRA_NO_PAUSE, false),
                )
            }
            else -> null
        }

        /** The Pomodoro Quick Settings tile: as the Pomodoro widget, with the tile's own setup. */
        fun startPomodoroTileIntent(context: Context, tile: PomodoroTileDefaults): Intent =
            appIntent(context)
                .setAction(ACTION_START_POMODORO)
                .setData(Uri.parse("flipfocus://tile/pomodoro"))
                .putExtra(EXTRA_FOCUS, tile.plan.focusMinutes)
                .putExtra(EXTRA_SHORT_BREAK, tile.plan.shortBreakMinutes)
                .putExtra(EXTRA_LONG_BREAK, tile.plan.longBreakMinutes)
                .putExtra(EXTRA_LONG_EVERY, tile.plan.longBreakEvery)
                .putExtra(EXTRA_ROUNDS, tile.plan.rounds)
                .putExtra(EXTRA_CATEGORY, tile.categoryId)
                .putExtra(EXTRA_DND, tile.dnd)
                .putExtra(EXTRA_NO_PAUSE, tile.noPause)

        fun confirmEndIntent(context: Context): Intent = appIntent(context).setAction(ACTION_CONFIRM_END)

        fun openStatsIntent(context: Context): Intent = appIntent(context).setAction(ACTION_OPEN_STATS)

        fun openStatsGridIntent(context: Context): Intent = appIntent(context).setAction(ACTION_OPEN_STATS_GRID)

        fun startTimerIntent(context: Context, appWidgetId: Int, config: TimerWidgetConfig): Intent =
            appIntent(context)
                .setAction(ACTION_START_TIMER)
                // Unique per widget, so each one's tap carries its own amount and options.
                .setData(Uri.parse("flipfocus://widget/timer/$appWidgetId"))
                .putExtra(EXTRA_MINUTES, config.minutes)
                .apply { config.categoryId?.let { putExtra(EXTRA_CATEGORY, it) } }
                .putExtra(EXTRA_OVERTIME, config.overtime)
                .putExtra(EXTRA_DND, config.dnd)
                .putExtra(EXTRA_NO_PAUSE, config.noPause)

        fun startPomodoroIntent(context: Context, appWidgetId: Int, config: PomodoroWidgetConfig): Intent =
            appIntent(context)
                .setAction(ACTION_START_POMODORO)
                // Unique per widget, so each one's tap carries its own plan and options.
                .setData(Uri.parse("flipfocus://widget/pomodoro/$appWidgetId"))
                .putExtra(EXTRA_FOCUS, config.plan.focusMinutes)
                .putExtra(EXTRA_SHORT_BREAK, config.plan.shortBreakMinutes)
                .putExtra(EXTRA_LONG_BREAK, config.plan.longBreakMinutes)
                .putExtra(EXTRA_LONG_EVERY, config.plan.longBreakEvery)
                .putExtra(EXTRA_ROUNDS, config.plan.rounds)
                .apply { config.categoryId?.let { putExtra(EXTRA_CATEGORY, it) } }
                .putExtra(EXTRA_DND, config.dnd)
                .putExtra(EXTRA_NO_PAUSE, config.noPause)

        /** The Quick Settings tile (tap, or Start in its sheet): a session with a category. */
        fun startTileIntent(
            context: Context,
            minutes: Int,
            categoryId: String,
            overtime: Boolean,
            dnd: Boolean,
            noPause: Boolean,
        ): Intent =
            appIntent(context)
                .setAction(ACTION_START_TIMER)
                .setData(Uri.parse("flipfocus://tile/timer"))
                .putExtra(EXTRA_MINUTES, minutes)
                .putExtra(EXTRA_CATEGORY, categoryId)
                .putExtra(EXTRA_OVERTIME, overtime)
                .putExtra(EXTRA_DND, dnd)
                .putExtra(EXTRA_NO_PAUSE, noPause)

        /** Brings the app's existing screen forward (it gets the request in onNewIntent) rather than stacking a new one. */
        private fun appIntent(context: Context) = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
