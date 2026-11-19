package dev.focusdown.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import dev.focusdown.app.R
import dev.focusdown.app.data.dnd.DoNotDisturbController
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.ui.components.FocusRing
import dev.focusdown.app.ui.components.ScreenTitle
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SwitchRow
import dev.focusdown.app.ui.theme.FaceDownOssTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Set up (or, from a long-press on Android 12+, change) a Timer widget: its minutes — a
 * preset or any amount — its category (or ask each time), and its own overtime, Do Not
 * Disturb and no-pause choices.
 */
class TimerWidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Backing out without saving means the widget isn't added.
        setResult(Activity.RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        enableEdgeToEdge()

        val settingsRepository = SettingsRepository(this)
        val repository = SessionRepository(AppDatabase.getInstance(this))
        val dnd = DoNotDisturbController(this)

        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = null)
            val presets by repository.presetMinutes.collectAsState(initial = emptyList())
            val categories by repository.categories.collectAsState(initial = emptyList())
            val loaded = settings ?: return@setContent
            // The widget's current setup when changing it; the app's own switches for a new one.
            val initial by androidx.compose.runtime.produceState<TimerWidgetConfig?>(null) {
                val glanceId = GlanceAppWidgetManager(this@TimerWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                val prefs = getAppWidgetState(this@TimerWidgetConfigActivity, PreferencesGlanceStateDefinition, glanceId)
                value = TimerWidgetConfig.from(prefs)
                    ?: TimerWidgetConfig(25, loaded.overtimeEnabled, loaded.dndEnabled && dnd.hasAccess(), loaded.noPauseEnabled)
            }
            FaceDownOssTheme(settings = loaded) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    initial?.let { start ->
                        ConfigScreen(
                            initial = start,
                            presets = presets,
                            categories = categories,
                            hasDndAccess = dnd::hasAccess,
                            onOpenDndSettings = { startActivity(dnd.accessSettingsIntent()) },
                            onCancel = { finish() },
                            onSave = ::save,
                        )
                    }
                }
            }
        }
    }

    private fun save(config: TimerWidgetConfig) {
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@TimerWidgetConfigActivity).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(this@TimerWidgetConfigActivity, glanceId) { config.writeTo(it) }
            TimerWidget().update(this@TimerWidgetConfigActivity, glanceId)
            setResult(Activity.RESULT_OK, resultIntent())
            finish()
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigScreen(
    initial: TimerWidgetConfig,
    presets: List<Int>,
    categories: List<dev.focusdown.app.domain.model.SessionCategory>,
    hasDndAccess: () -> Boolean,
    onOpenDndSettings: () -> Unit,
    onCancel: () -> Unit,
    onSave: (TimerWidgetConfig) -> Unit,
) {
    var minutesText by remember { mutableStateOf(initial.minutes.toString()) }
    var overtime by remember { mutableStateOf(initial.overtime) }
    var dnd by remember { mutableStateOf(initial.dnd) }
    var noPause by remember { mutableStateOf(initial.noPause) }
    var categoryId by remember(categories) { mutableStateOf(categories.widgetSelection(initial.categoryId)) }
    var showDndAccess by remember { mutableStateOf(false) }
    val minutes = minutesText.toIntOrNull()?.takeIf { it > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        ScreenTitle(stringResource(R.string.widget_timer_name), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(20.dp))

        // What the widget will look like: the ring filled to the amount, as on the Timer screen.
        FocusRing(
            progress = ((minutes ?: 0) / 60f).coerceAtMost(1f),
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            // Just the number, as on the widget.
            Text(minutes?.toString() ?: "--", style = MaterialTheme.typography.displayMedium)
        }

        SectionLabel(stringResource(R.string.presets))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                FilterChip(
                    selected = minutes == preset,
                    onClick = { minutesText = preset.toString() },
                    label = { Text("$preset") },
                    colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = null,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = minutesText,
            onValueChange = { input -> minutesText = input.filter(Char::isDigit).take(3) },
            label = { Text(stringResource(R.string.minutes)) },
            supportingText = { Text(stringResource(R.string.widget_timer_custom_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )

        SectionLabel(stringResource(R.string.category))
        WidgetCategoryRow(categories, categoryId) { categoryId = it }

        SectionLabel(stringResource(R.string.widget_timer_options))
        SettingsGroup {
            SwitchRow(Icons.Filled.MoreTime, stringResource(R.string.overtime), stringResource(R.string.overtime_subtitle), overtime) { overtime = it }
            SwitchRow(Icons.Filled.DoNotDisturbOn, stringResource(R.string.do_not_disturb), stringResource(R.string.do_not_disturb_subtitle), dnd) { on ->
                if (on && !hasDndAccess()) showDndAccess = true else dnd = on
            }
            SwitchRow(Icons.Filled.PanTool, stringResource(R.string.no_pause_mode), stringResource(R.string.no_pause_mode_subtitle), noPause) { noPause = it }
        }

        Spacer(modifier = Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(56.dp)) {
                Text(stringResource(R.string.cancel))
            }
            Button(
                onClick = { minutes?.let { onSave(TimerWidgetConfig(it, overtime, dnd, noPause, categoryId)) } },
                enabled = minutes != null,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }

    if (showDndAccess) {
        AlertDialog(
            onDismissRequest = { showDndAccess = false },
            title = { Text(stringResource(R.string.dnd_access_title)) },
            text = { Text(stringResource(R.string.dnd_access_body)) },
            confirmButton = {
                TextButton(onClick = { showDndAccess = false; onOpenDndSettings() }) { Text(stringResource(R.string.open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showDndAccess = false }) { Text(stringResource(R.string.not_now)) }
            },
        )
    }
}
