package dev.focusdown.app.ui.components

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import dev.focusdown.app.domain.engine.PomodoroPlan
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.focusdown.app.R
import dev.focusdown.app.domain.model.SessionCategory

/**
 * Everything a session starts with: minutes (a preset or any amount), category, and the
 * overtime / Do Not Disturb / no-pause options. Used by the Quick Settings tile's sheet and
 * its defaults page in Settings. [minutes] is `null` while the field is empty or zero.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSetupForm(
    minutes: Int?,
    categoryId: String,
    overtime: Boolean,
    dnd: Boolean,
    noPause: Boolean,
    presets: List<Int>,
    categories: List<SessionCategory>,
    hasDndAccess: () -> Boolean,
    onOpenDndSettings: () -> Unit,
    onMinutesChange: (Int?) -> Unit,
    onCategoryChange: (String) -> Unit,
    onOvertimeChange: (Boolean) -> Unit,
    onDndChange: (Boolean) -> Unit,
    onNoPauseChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var minutesText by remember { mutableStateOf(minutes?.toString().orEmpty()) }
    var showDndAccess by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)

    Column(modifier = modifier) {
        SectionLabel(stringResource(R.string.presets))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                FilterChip(
                    selected = minutes == preset,
                    onClick = {
                        minutesText = preset.toString()
                        onMinutesChange(preset)
                    },
                    label = { Text("$preset") },
                    colors = chipColors,
                    border = null,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = minutesText,
            onValueChange = { input ->
                minutesText = input.filter(Char::isDigit).take(3)
                onMinutesChange(minutesText.toIntOrNull()?.takeIf { it > 0 })
            },
            label = { Text(stringResource(R.string.minutes)) },
            supportingText = { Text(stringResource(R.string.widget_timer_custom_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )

        SectionLabel(stringResource(R.string.category))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { onCategoryChange(category.id) },
                    label = { Text(category.displayLabel()) },
                    colors = chipColors,
                    border = null,
                )
            }
        }

        SectionLabel(stringResource(R.string.widget_timer_options))
        SettingsGroup {
            SwitchRow(Icons.Filled.MoreTime, stringResource(R.string.overtime), stringResource(R.string.overtime_subtitle), overtime, onCheckedChange = onOvertimeChange)
            SwitchRow(Icons.Filled.DoNotDisturbOn, stringResource(R.string.do_not_disturb), stringResource(R.string.do_not_disturb_subtitle), dnd) { on ->
                if (on && !hasDndAccess()) showDndAccess = true else onDndChange(on)
            }
            SwitchRow(Icons.Filled.PanTool, stringResource(R.string.no_pause_mode), stringResource(R.string.no_pause_mode_subtitle), noPause, onCheckedChange = onNoPauseChange)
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

/**
 * What the Pomodoro tile starts: a preset or any plan, category, and the Do Not Disturb /
 * no-pause options. Each change is passed on as made; a plan only once all its fields are valid.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PomodoroSetupForm(
    plan: PomodoroPlan,
    categoryId: String,
    dnd: Boolean,
    noPause: Boolean,
    presets: List<PomodoroPlan>,
    categories: List<SessionCategory>,
    hasDndAccess: () -> Boolean,
    onOpenDndSettings: () -> Unit,
    onPlanChange: (PomodoroPlan) -> Unit,
    onCategoryChange: (String) -> Unit,
    onDndChange: (Boolean) -> Unit,
    onNoPauseChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val input = remember { PomodoroPlanInput(plan) }
    val typed = input.plan
    val change by rememberUpdatedState(onPlanChange)
    LaunchedEffect(typed) { if (typed != null && typed != plan) change(typed) }
    var showDndAccess by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)

    Column(modifier = modifier) {
        SectionLabel(stringResource(R.string.pomodoro_presets))
        PomodoroPresetDropdown(presets, typed, onPick = input::set)

        SectionLabel(stringResource(R.string.widget_pomodoro_custom))
        PomodoroPlanFields(input)

        SectionLabel(stringResource(R.string.category))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { onCategoryChange(category.id) },
                    label = { Text(category.displayLabel()) },
                    colors = chipColors,
                    border = null,
                )
            }
        }

        SectionLabel(stringResource(R.string.widget_timer_options))
        SettingsGroup {
            SwitchRow(Icons.Filled.DoNotDisturbOn, stringResource(R.string.do_not_disturb), stringResource(R.string.do_not_disturb_subtitle), dnd) { on ->
                if (on && !hasDndAccess()) showDndAccess = true else onDndChange(on)
            }
            SwitchRow(Icons.Filled.PanTool, stringResource(R.string.no_pause_mode), stringResource(R.string.no_pause_mode_subtitle), noPause, onCheckedChange = onNoPauseChange)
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

/** The category with this id, or the first one if it's since been deleted. */
fun List<SessionCategory>.resolve(id: String): SessionCategory? = firstOrNull { it.id == id } ?: firstOrNull()
