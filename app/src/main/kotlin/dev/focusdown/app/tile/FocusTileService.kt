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
 * The Quick Settings tile. A tap opens the app straight into the session set in Settings →
 * Quick Settings tile; a long-press opens [TileSheetActivity] to pick a different one first.
 */
class FocusTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        // Shows what a tap will start, e.g. "25 min · Study".
        scope.launch {
            val tile = qsTile ?: return@launch
            val defaults = SettingsRepository(this@FocusTileService).settings.first().tile
            val category = SessionRepository(AppDatabase.getInstance(this@FocusTileService)).categories.first().resolve(defaults.categoryId)
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = getString(R.string.tile_subtitle, defaults.minutes, category?.displayLabel(this@FocusTileService).orEmpty())
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { startDefaultSession() } else startDefaultSession()
    }

    private fun startDefaultSession() {
        scope.launch {
            val tile = SettingsRepository(this@FocusTileService).settings.first().tile
            val intent = WidgetLaunch.startTileIntent(this@FocusTileService, tile.minutes, tile.categoryId, tile.overtime, tile.dnd, tile.noPause)
            openAndCollapse(intent)
        }
    }

    private fun openAndCollapse(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
