package dev.focusdown.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.focusdown.app.MainActivity

/** What a tapped home-screen widget asks the app to do once it opens. */
sealed interface WidgetLaunch {

    /** Today / Streak widgets: open the Stats tab. */
    data object OpenStats : WidgetLaunch

    /** Grid widget: open the Stats tab at the consistency grid. */
    data object OpenStatsGrid : WidgetLaunch

    /**
     * Timer widget or Quick Settings tile: start a session of [minutes] with its own options.
     * [categoryId] is set by the tile; a widget session has none and is asked for one at the end.
     */
    data class StartTimer(
        val minutes: Int,
        val overtime: Boolean,
        val dnd: Boolean,
        val noPause: Boolean,
        val categoryId: String? = null,
    ) : WidgetLaunch

    companion object {
        private const val ACTION_OPEN_STATS = "dev.focusdown.app.widget.OPEN_STATS"
        private const val ACTION_OPEN_STATS_GRID = "dev.focusdown.app.widget.OPEN_STATS_GRID"
        private const val ACTION_START_TIMER = "dev.focusdown.app.widget.START_TIMER"
        private const val EXTRA_MINUTES = "minutes"
        private const val EXTRA_OVERTIME = "overtime"
        private const val EXTRA_DND = "dnd"
        private const val EXTRA_NO_PAUSE = "no_pause"
        private const val EXTRA_CATEGORY = "category"

        fun from(intent: Intent): WidgetLaunch? = when (intent.action) {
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
            else -> null
        }

        fun openStatsIntent(context: Context): Intent = appIntent(context).setAction(ACTION_OPEN_STATS)

        fun openStatsGridIntent(context: Context): Intent = appIntent(context).setAction(ACTION_OPEN_STATS_GRID)

        fun startTimerIntent(context: Context, appWidgetId: Int, config: TimerWidgetConfig): Intent =
            appIntent(context)
                .setAction(ACTION_START_TIMER)
                // Unique per widget, so each one's tap carries its own amount and options.
                .setData(Uri.parse("facedown://widget/timer/$appWidgetId"))
                .putExtra(EXTRA_MINUTES, config.minutes)
                .putExtra(EXTRA_OVERTIME, config.overtime)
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
                .setData(Uri.parse("facedown://tile/timer"))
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
