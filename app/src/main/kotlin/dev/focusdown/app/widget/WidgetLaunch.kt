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

    /** Timer widget: start a session of [minutes] with that widget's own options. */
    data class StartTimer(val minutes: Int, val overtime: Boolean, val dnd: Boolean, val noPause: Boolean) : WidgetLaunch

    companion object {
        private const val ACTION_OPEN_STATS = "dev.focusdown.app.widget.OPEN_STATS"
        private const val ACTION_OPEN_STATS_GRID = "dev.focusdown.app.widget.OPEN_STATS_GRID"
        private const val ACTION_START_TIMER = "dev.focusdown.app.widget.START_TIMER"
        private const val EXTRA_MINUTES = "minutes"
        private const val EXTRA_OVERTIME = "overtime"
        private const val EXTRA_DND = "dnd"
        private const val EXTRA_NO_PAUSE = "no_pause"

        fun from(intent: Intent): WidgetLaunch? = when (intent.action) {
            ACTION_OPEN_STATS -> OpenStats
            ACTION_OPEN_STATS_GRID -> OpenStatsGrid
            ACTION_START_TIMER -> intent.getIntExtra(EXTRA_MINUTES, 0).takeIf { it > 0 }?.let { minutes ->
                StartTimer(
                    minutes = minutes,
                    overtime = intent.getBooleanExtra(EXTRA_OVERTIME, false),
                    dnd = intent.getBooleanExtra(EXTRA_DND, false),
                    noPause = intent.getBooleanExtra(EXTRA_NO_PAUSE, false),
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

        /** Brings the app's existing screen forward (it gets the request in onNewIntent) rather than stacking a new one. */
        private fun appIntent(context: Context) = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
