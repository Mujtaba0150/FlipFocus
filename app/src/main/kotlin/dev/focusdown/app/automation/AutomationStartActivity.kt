package dev.focusdown.app.automation

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.ui.components.displayLabel
import dev.focusdown.app.widget.WidgetLaunch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * How other apps (Tasker, KWGT, MacroDroid, shortcuts) start a session: a short buzz, then
 * the app opens into the session, waiting for the flip, as a Quick Settings tile tap does.
 * Anything the request leaves out comes from the tile's default session. Does nothing when
 * turned off in Settings → Timer options. See docs/automation.md.
 */
class AutomationStartActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = AutomationRequest.from(intent)
        lifecycleScope.launch {
            val settings = SettingsRepository(this@AutomationStartActivity).settings.first()
            if (settings.automationEnabled) {
                val defaults = settings.tile
                val categories = SessionRepository(AppDatabase.getInstance(this@AutomationStartActivity)).categories.first()
                // By id, stored name or the name as shown (built-in categories are translated).
                val categoryId = request.category?.let { name ->
                    categories.firstOrNull {
                        it.id == name || it.label.equals(name, ignoreCase = true) ||
                            it.displayLabel(this@AutomationStartActivity).equals(name, ignoreCase = true)
                    }?.id
                } ?: defaults.categoryId
                vibrateBriefly()
                startActivity(
                    WidgetLaunch.startTileIntent(
                        this@AutomationStartActivity,
                        minutes = request.minutes ?: defaults.minutes,
                        categoryId = categoryId,
                        overtime = request.overtime ?: defaults.overtime,
                        dnd = request.dnd ?: defaults.dnd,
                        noPause = request.noPause ?: defaults.noPause,
                    ),
                )
            }
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    /** "A session's waiting for you": shorter than the timer-finished buzz. */
    private fun vibrateBriefly() {
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 120, 100, 120), -1))
    }
}
