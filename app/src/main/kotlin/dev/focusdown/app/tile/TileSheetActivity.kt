package dev.focusdown.app.tile

import android.content.ComponentName
import android.content.Intent
import androidx.core.content.IntentCompat
import dev.focusdown.app.MainActivity
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.focusdown.app.data.dnd.DoNotDisturbController
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.model.DefaultCategories
import dev.focusdown.app.ui.components.resolve
import dev.focusdown.app.ui.home.SetupContent
import dev.focusdown.app.ui.theme.FaceDownOssTheme
import dev.focusdown.app.widget.WidgetLaunch

/**
 * Long-press on the Quick Settings tile: the Timer screen's setup in a sheet over whatever was
 * on screen, starting from the tile's defaults. Start opens the app into the session; the
 * choice isn't saved as the new default.
 */
class TileSheetActivity : AppCompatActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android sends a long-press on any of the app's tiles here. The sheet is the Countdown
        // tile's; the Pomodoro tile's opens the app instead.
        val tile = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)
        if (tile?.className == PomodoroTileService::class.java.name) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
            return
        }
        enableEdgeToEdge()

        val settingsRepository = SettingsRepository(this)
        val repository = SessionRepository(AppDatabase.getInstance(this))
        val dndController = DoNotDisturbController(this)

        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = null)
            val presetsOrNull by repository.presetMinutes.collectAsState(initial = null)
            val categoriesOrNull by repository.categories.collectAsState(initial = null)
            val loaded = settings ?: return@setContent
            val defaults = loaded.tile

            var categoryId by remember { mutableStateOf(defaults.categoryId) }
            var overtime by remember { mutableStateOf(defaults.overtime) }
            var dnd by remember { mutableStateOf(defaults.dnd && dndController.hasAccess()) }
            var noPause by remember { mutableStateOf(defaults.noPause) }
            // Wait for the stored presets and categories rather than flashing an empty sheet.
            val presets = presetsOrNull ?: return@setContent
            val categories = categoriesOrNull ?: return@setContent

            FaceDownOssTheme(settings = loaded) {
                // The Timer screen's setup, in a sheet that's closed by swiping it down.
                ModalBottomSheet(
                    onDismissRequest = { finish() },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    Box(modifier = Modifier.navigationBarsPadding()) {
                        SetupContent(
                            overtimeEnabled = overtime,
                            dndEnabled = dnd,
                            noPauseEnabled = noPause,
                            selectedCategory = categories.resolve(categoryId) ?: DefaultCategories.FOCUS,
                            categories = categories,
                            presetMinutes = presets,
                            onCategorySelected = { categoryId = it.id },
                            onOvertimeToggled = { overtime = it },
                            onDndToggled = { dnd = it },
                            onNoPauseToggled = { noPause = it },
                            hasDndAccess = dndController::hasAccess,
                            dndAccessSettingsIntent = dndController::accessSettingsIntent,
                            onPresetSelected = { minutes ->
                                startActivity(WidgetLaunch.startTileIntent(this@TileSheetActivity, minutes, categoryId, overtime, dnd, noPause))
                                finish()
                            },
                            onFreehandSelected = {},
                            title = null,
                            initialMinutes = defaults.minutes,
                            showFreehand = false,
                        )
                    }
                }
            }
        }
    }

}