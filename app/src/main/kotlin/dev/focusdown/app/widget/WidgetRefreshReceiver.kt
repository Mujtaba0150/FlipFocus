package dev.focusdown.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * After the app is updated the launcher puts every widget back to its loading placeholder,
 * and nothing else is guaranteed to redraw them — so redraw them all here. The broadcast is
 * held open (goAsync) until that's done: otherwise the app looks idle the moment this returns,
 * and on a phone short of memory it's killed before the widgets are drawn.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // A broadcast may only be held for about 10 seconds.
                withTimeoutOrNull(8_000) {
                    runCatching { TodayWidget().updateAll(appContext) }
                    runCatching { StreakWidget().updateAll(appContext) }
                    runCatching { GridWidget().updateAll(appContext) }
                    runCatching { TimerWidget().updateAll(appContext) }
                    runCatching { PomodoroWidget().updateAll(appContext) }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
