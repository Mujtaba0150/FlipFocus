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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import dev.focusdown.app.domain.engine.PomodoroPlan
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.ui.components.FocusRing
import dev.focusdown.app.ui.components.PomodoroPlanFields
import dev.focusdown.app.ui.components.PomodoroPlanInput
import dev.focusdown.app.ui.components.PomodoroTimeline
import dev.focusdown.app.ui.components.ScreenTitle
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SwitchRow
import dev.focusdown.app.ui.components.pomodoroDetails
import dev.focusdown.app.ui.components.pomodoroLengths
import dev.focusdown.app.ui.theme.FaceDownOssTheme
import kotlinx.coroutines.launch

/**
 * Set up (or, from a long-press on Android 12+, change) a Pomodoro widget: its plan — a
 * preset or any numbers — the category its rounds are saved under (or ask each time), and
 * its own Do Not Disturb and no-pause choices.
 */
class PomodoroWidgetConfigActivity : AppCompatActivity() {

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
            val categories by repository.categories.collectAsState(initial = emptyList())
            val loaded = settings ?: return@setContent
            // The widget's current setup when changing it; the Timer screen's plan and switches for a new one.
            val initial by produceState<PomodoroWidgetConfig?>(null) {
                val glanceId = GlanceAppWidgetManager(this@PomodoroWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                val prefs = getAppWidgetState(this@PomodoroWidgetConfigActivity, PreferencesGlanceStateDefinition, glanceId)
                value = PomodoroWidgetConfig.from(prefs)
                    ?: PomodoroWidgetConfig(loaded.pomodoro, null, loaded.pomodoroDndEnabled && dnd.hasAccess(), loaded.pomodoroNoPauseEnabled)
            }
            FaceDownOssTheme(settings = loaded) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    initial?.let { start ->
                        if (categories.isNotEmpty()) ConfigScreen(
                            initial = start,
                            presets = loaded.pomodoroPresets,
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

    private fun save(config: PomodoroWidgetConfig) {
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@PomodoroWidgetConfigActivity).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(this@PomodoroWidgetConfigActivity, glanceId) { config.writeTo(it) }
            PomodoroWidget().update(this@PomodoroWidgetConfigActivity, glanceId)
            setResult(Activity.RESULT_OK, resultIntent())
            finish()
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigScreen(
    initial: PomodoroWidgetConfig,
    presets: List<PomodoroPlan>,
    categories: List<SessionCategory>,
    hasDndAccess: () -> Boolean,
    onOpenDndSettings: () -> Unit,
    onCancel: () -> Unit,
    onSave: (PomodoroWidgetConfig) -> Unit,
) {
    val input = remember { PomodoroPlanInput(initial.plan) }
    val plan = input.plan
    var categoryId by remember { mutableStateOf(categories.widgetSelection(initial.categoryId)) }
    var dnd by remember { mutableStateOf(initial.dnd) }
    var noPause by remember { mutableStateOf(initial.noPause) }
    var showDndAccess by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        ScreenTitle(stringResource(R.string.widget_pomodoro_name), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(20.dp))

        // What the widget will look like: the ring filled to the focus length, the timeline under the number.
        FocusRing(
            progress = ((plan?.focusMinutes ?: 0) / 60f).coerceAtMost(1f),
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(plan?.focusMinutes?.toString() ?: "--", style = MaterialTheme.typography.displayMedium)
                if (plan != null) PomodoroTimeline(plan, modifier = Modifier.width(80.dp), labels = false, barHeight = 4.dp)
            }
        }
        if (plan != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                pomodoroDetails(plan),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        SectionLabel(stringResource(R.string.pomodoro_presets))
        // Picking one fills the fields below; it shows as "Custom" once a field is changed.
        PresetDropdown(presets, plan, onPick = input::set)

        SectionLabel(stringResource(R.string.widget_pomodoro_custom))
        PomodoroPlanFields(input)

        SectionLabel(stringResource(R.string.category))
        WidgetCategoryRow(categories, categoryId) { categoryId = it }

        SectionLabel(stringResource(R.string.widget_timer_options))
        SettingsGroup {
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
                onClick = { plan?.let { onSave(PomodoroWidgetConfig(it, categoryId, dnd, noPause)) } },
                enabled = plan != null,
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

/** The presets in a dropdown: the closed field names the one in use, or "Custom". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetDropdown(presets: List<PomodoroPlan>, plan: PomodoroPlan?, onPick: (PomodoroPlan) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val current = presets.firstOrNull { it == plan }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = current?.let { pomodoroLengths(it) } ?: stringResource(R.string.widget_pomodoro_custom_plan),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            supportingText = current?.let { { Text(pomodoroDetails(it)) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            presets.forEach { preset ->
                DropdownMenuItem(
                    text = {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(pomodoroLengths(preset), style = MaterialTheme.typography.titleSmall)
                            Text(
                                pomodoroDetails(preset),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PomodoroTimeline(preset, labels = false, barHeight = 5.dp)
                        }
                    },
                    onClick = {
                        onPick(preset)
                        expanded = false
                    },
                )
            }
        }
    }
}
