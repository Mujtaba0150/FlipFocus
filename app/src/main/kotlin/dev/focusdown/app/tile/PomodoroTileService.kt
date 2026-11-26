package dev.focusdown.app.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.focusdown.app.R
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.ui.components.displayLabel
import dev.focusdown.app.ui.components.resolve
import dev.focusdown.app.widget.WidgetLaunch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The Pomodoro Quick Settings tile, next to [FocusTileService]: a tap opens the app straight
 * into the Pomodoro set in Settings → Quick Settings tile.
 */
class PomodoroTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        // Shows what a tap will start, e.g. "25 min × 4 · Study".
        scope.launch {
            val tile = qsTile ?: return@launch
            val defaults = SettingsRepository(this@PomodoroTileService).settings.first().pomodoroTile
            val category = SessionRepository(AppDatabase.getInstance(this@PomodoroTileService)).categories.first().resolve(defaults.categoryId)
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.pomodoro)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = getString(
                    R.string.pomodoro_tile_subtitle,
                    defaults.plan.focusMinutes,
                    defaults.plan.rounds,
                    category?.displayLabel(this@PomodoroTileService).orEmpty(),
                )
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { startPomodoro() } else startPomodoro()
    }

    private fun startPomodoro() {
        scope.launch {
            val defaults = SettingsRepository(this@PomodoroTileService).settings.first().pomodoroTile
            val intent = WidgetLaunch.startPomodoroTileIntent(this@PomodoroTileService, defaults)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(PendingIntent.getActivity(this@PomodoroTileService, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
