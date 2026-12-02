package dev.focusdown.app.ui.settings

import dev.focusdown.app.ui.components.pomodoroDetails
import dev.focusdown.app.ui.components.pomodoroLengths
import dev.focusdown.app.ui.components.PomodoroTimeline
import dev.focusdown.app.ui.components.PomodoroPresetDialog
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.domain.engine.PomodoroPlan
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import dev.focusdown.app.ui.components.GROUP_ROW_SPACING
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.focusdown.app.ui.components.autoFocus
import dev.focusdown.app.ui.components.selectedAll
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.ui.components.SectionLabel
import dev.focusdown.app.ui.components.SettingsGroup
import dev.focusdown.app.ui.components.SwitchRow
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.ui.platform.LocalContext
import dev.focusdown.app.ui.components.SubPageHeader
import dev.focusdown.app.ui.stats.categoryColor
import androidx.compose.ui.res.stringResource
import dev.focusdown.app.R
import dev.focusdown.app.ui.components.displayLabel

// ---- Pomodoro presets ------------------------------------------------------------------

/** Add / edit / remove the Pomodoro presets shown on the Timer screen. */
@Composable
internal fun PomodoroPresetsPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    val presets = settings.pomodoroPresets
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Int?>(null) }
    val save = { change: (List<PomodoroPlan>) -> List<PomodoroPlan>, current: (PomodoroPlan) -> PomodoroPlan ->
        viewModel.update { it.copy(pomodoroPresets = change(it.pomodoroPresets), pomodoro = current(it.pomodoro)) }
    }

    Column {
        SubPageHeader(stringResource(R.string.presets), subtitle = stringResource(R.string.pomodoro), onBack = onBack)
        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroup {
            presets.forEachIndexed { index, plan ->
                ManageRow(
                    leading = { Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = pomodoroLengths(plan),
                    subtitle = pomodoroDetails(plan),
                    below = { PomodoroTimeline(plan, labels = false, barHeight = 6.dp) },
                    onEdit = { editing = index },
                    onDelete = { save({ it.filterIndexed { i, _ -> i != index } }, { it }) },
                    canDelete = presets.size > 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        AddButton(stringResource(R.string.pomodoro_add_preset)) { adding = true }
        Hint(stringResource(R.string.pomodoro_settings_hint))
    }

    if (adding) {
        PomodoroPresetDialog(title = stringResource(R.string.pomodoro_add_preset), initial = presets.last(), confirmLabel = stringResource(R.string.add), onDismiss = { adding = false }) { plan ->
            save({ it + plan }, { it })
            adding = false
        }
    }
    editing?.let { index ->
        val old = presets.getOrNull(index) ?: return@let
        PomodoroPresetDialog(title = stringResource(R.string.pomodoro_edit_preset), initial = old, confirmLabel = stringResource(R.string.save), onDismiss = { editing = null }) { plan ->
            // The Timer screen follows an edit to the preset it has picked.
            save({ list -> list.toMutableList().also { it[index] = plan } }, { current -> if (current == old) plan else current })
            editing = null
        }
    }
}

/** Pomodoro's session defaults: the switches a new Pomodoro starts with. */
@Composable
internal fun PomodoroDefaultsPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    Column {
        SubPageHeader(stringResource(R.string.session_defaults), subtitle = stringResource(R.string.pomodoro), onBack = onBack)
        SessionDefaults(
            viewModel = viewModel,
            dnd = settings.pomodoroDndEnabled,
            onDndChange = { on -> viewModel.update { it.copy(pomodoroDndEnabled = on) } },
            noPause = settings.pomodoroNoPauseEnabled,
            onNoPauseChange = { on -> viewModel.update { it.copy(pomodoroNoPauseEnabled = on) } },
        )
    }
}

// ---- Countdown --------------------------------------------------------------------------

/** Countdown's session defaults: the switches a new Countdown starts with. */
@Composable
internal fun CountdownDefaultsPage(settings: AppSettings, viewModel: SettingsViewModel, onBack: () -> Unit) {
    Column {
        SubPageHeader(stringResource(R.string.session_defaults), subtitle = stringResource(R.string.countdown), onBack = onBack)
        SessionDefaults(
            viewModel = viewModel,
            dnd = settings.dndEnabled,
            onDndChange = { on -> viewModel.update { it.copy(dndEnabled = on) } },
            noPause = settings.noPauseEnabled,
            onNoPauseChange = { on -> viewModel.update { it.copy(noPauseEnabled = on) } },
            overtime = settings.overtimeEnabled,
            onOvertimeChange = { on -> viewModel.update { it.copy(overtimeEnabled = on) } },
        )
    }
}

/** Add / edit / remove the quick-pick durations shown on the Timer screen. */
@Composable
internal fun CountdownPresetsPage(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val presets by viewModel.presetMinutes.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Int?>(null) }

    Column {
        SubPageHeader(stringResource(R.string.presets), subtitle = stringResource(R.string.countdown), onBack = onBack)
        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroup {
            presets.forEach { minutes ->
                ManageRow(
                    leading = { Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = stringResource(R.string.preset_minutes, minutes),
                    onEdit = { editing = minutes },
                    onDelete = { viewModel.deletePreset(minutes) },
                    canDelete = presets.size > 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        AddButton(stringResource(R.string.add_duration)) { adding = true }
        Hint(stringResource(R.string.durations_hint))
    }

    if (adding) {
        MinutesDialog(title = stringResource(R.string.add_duration), initial = null, confirmLabel = stringResource(R.string.add), existing = presets, onDismiss = { adding = false }) {
            viewModel.addPreset(it)
            adding = false
        }
    }
    editing?.let { old ->
        MinutesDialog(title = stringResource(R.string.edit_duration), initial = old, confirmLabel = stringResource(R.string.save), existing = presets - old, onDismiss = { editing = null }) {
            viewModel.editPreset(old, it)
            editing = null
        }
    }
}

@Composable
private fun MinutesDialog(
    title: String,
    initial: Int?,
    confirmLabel: String,
    existing: List<Int>,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var field by remember { mutableStateOf(selectedAll(initial?.toString().orEmpty())) }
    val text = field.text
    val minutes = text.toIntOrNull()
    val duplicate = minutes != null && minutes in existing
    val valid = minutes != null && minutes in 1..999 && !duplicate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { field = it.copy(text = it.text.filter(Char::isDigit).take(3)) },
                label = { Text(stringResource(R.string.minutes)) },
                modifier = Modifier.autoFocus(),
                singleLine = true,
                isError = duplicate,
                supportingText = { if (duplicate) Text(stringResource(R.string.duplicate_preset, minutes ?: 0)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton(onClick = { minutes?.let(onConfirm) }, enabled = valid) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---- Categories -------------------------------------------------------------------------

/** Add / rename / delete the categories sessions can be logged as. */
@Composable
internal fun CategoriesPage(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val categories by viewModel.categories.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<SessionCategory?>(null) }
    var deleting by remember { mutableStateOf<SessionCategory?>(null) }
    val scheme = MaterialTheme.colorScheme

    Column {
        SubPageHeader(stringResource(R.string.categories), subtitle = null, onBack = onBack)

        SectionLabel(stringResource(R.string.categories))
        ReorderableCategories(
            categories = categories,
            onReorder = viewModel::reorderCategories,
        ) { category, handle ->
            ManageRow(
                leading = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(categoryColor(category, scheme)),
                    )
                },
                title = category.displayLabel(),
                onEdit = { renaming = category },
                onDelete = { deleting = category },
                canDelete = categories.size > 1,
                dragHandle = handle,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        AddButton(stringResource(R.string.add_category)) { adding = true }
        Hint(stringResource(R.string.categories_hint))
    }

    if (adding) {
        NameDialog(title = stringResource(R.string.add_category), initial = "", confirmLabel = stringResource(R.string.add), existing = categories.map { it.displayLabel() }, onDismiss = { adding = false }) {
            viewModel.addCategory(it)
            adding = false
        }
    }
    renaming?.let { category ->
        val shownName = category.displayLabel()
        NameDialog(
            title = stringResource(R.string.rename_category),
            initial = shownName,
            confirmLabel = stringResource(R.string.save),
            existing = categories.filter { it.id != category.id }.map { it.displayLabel() },
            onDismiss = { renaming = null },
        ) {
            // Saving the name unchanged keeps a built-in category translatable.
            if (it != shownName) viewModel.renameCategory(category, it)
            renaming = null
        }
    }
    deleting?.let { category ->
        val shownName = category.displayLabel()
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_category_title, shownName)) },
            text = { Text(stringResource(R.string.delete_category_body, shownName)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category)
                    deleting = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    existing: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var field by remember { mutableStateOf(selectedAll(initial)) }
    val trimmed = field.text.trim()
    val duplicate = existing.any { it.equals(trimmed, ignoreCase = true) }
    val valid = trimmed.isNotEmpty() && trimmed.length <= 24 && !duplicate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { field = it.copy(text = it.text.take(24)) },
                label = { Text(stringResource(R.string.name)) },
                modifier = Modifier.autoFocus(),
                singleLine = true,
                isError = duplicate,
                supportingText = { if (duplicate) Text(stringResource(R.string.duplicate_category)) },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(trimmed) }, enabled = valid) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Drag-to-reorder for a short list. Each row can be dragged by its handle straight away, or by
 * long-pressing anywhere on it; the other rows swap past it as it crosses their midpoints, and
 * the new order is saved once, on release.
 */
@Composable
private fun ReorderableCategories(
    categories: List<SessionCategory>,
    onReorder: (List<String>) -> Unit,
    row: @Composable (category: SessionCategory, dragHandle: Modifier) -> Unit,
) {
    // Local copy that moves live while dragging; resynced whenever the saved list changes.
    var order by remember(categories) { mutableStateOf(categories) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowStep by remember { mutableFloatStateOf(0f) }
    val spacing = with(LocalDensity.current) { GROUP_ROW_SPACING.toPx() }
    val haptics = LocalHapticFeedback.current

    fun start(id: String) {
        draggingId = id
        dragOffset = 0f
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun drag(id: String, dy: Float) {
        dragOffset += dy
        val from = order.indexOfFirst { it.id == id }
        if (from < 0 || rowStep <= 0f) return
        val to = (from + (dragOffset / rowStep).roundToInt()).coerceIn(0, order.lastIndex)
        if (to != from) {
            order = order.toMutableList().apply { add(to, removeAt(from)) }
            dragOffset -= (to - from) * rowStep
        }
    }

    fun end() {
        draggingId = null
        dragOffset = 0f
        if (order.map { it.id } != categories.map { it.id }) onReorder(order.map { it.id })
    }

    SettingsGroup {
        order.forEach { category ->
            // Keyed so a row keeps its composition (and its in-progress gesture) as it moves.
            key(category.id) {
                val dragging = draggingId == category.id
                val gestures: suspend PointerInputScope.(Boolean) -> Unit = { afterLongPress ->
                    val onStart: (Offset) -> Unit = { start(category.id) }
                    val onDrag: (PointerInputChange, Offset) -> Unit = { change, amount ->
                        change.consume()
                        drag(category.id, amount.y)
                    }
                    if (afterLongPress) {
                        detectDragGesturesAfterLongPress(onDragStart = onStart, onDrag = onDrag, onDragEnd = ::end, onDragCancel = ::end)
                    } else {
                        detectDragGestures(onDragStart = onStart, onDrag = onDrag, onDragEnd = ::end, onDragCancel = ::end)
                    }
                }
                Box(
                    modifier = Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (dragging) dragOffset else 0f
                            shadowElevation = if (dragging) 12.dp.toPx() else 0f
                            scaleX = if (dragging) 1.02f else 1f
                            scaleY = if (dragging) 1.02f else 1f
                        }
                        .onSizeChanged { rowStep = it.height + spacing }
                        .pointerInput(category.id) { gestures(true) },
                ) {
                    row(category, Modifier.pointerInput(category.id) { gestures(false) })
                }
            }
        }
    }
}

// ---- Shared bits ------------------------------------------------------------------------

@Composable
private fun ManageRow(
    leading: @Composable () -> Unit,
    title: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean,
    subtitle: String? = null,
    /** Under the title and subtitle, e.g. a Pomodoro's timeline. */
    below: (@Composable () -> Unit)? = null,
    /** When set, shows a drag handle that this modifier makes draggable. */
    dragHandle: Modifier? = null,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = if (dragHandle != null) 4.dp else 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dragHandle != null) {
                Box(modifier = dragHandle.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.DragIndicator,
                        contentDescription = stringResource(R.string.drag_to_reorder_description, title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) { leading() }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (below != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    below()
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_item_description, title)) }
            IconButton(onClick = onDelete, enabled = canDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.delete_item_description, title),
                    tint = if (canDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                )
            }
        }
    }
}

@Composable
private fun AddButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp),
    )
}

/**
 * A mode's session defaults: the same switches as the icons on the Timer screen in that mode.
 * [overtime] is Countdown's only; Pomodoro passes `null`.
 */
@Composable
private fun SessionDefaults(
    viewModel: SettingsViewModel,
    dnd: Boolean,
    onDndChange: (Boolean) -> Unit,
    noPause: Boolean,
    onNoPauseChange: (Boolean) -> Unit,
    overtime: Boolean? = null,
    onOvertimeChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var showDndAccessDialog by remember { mutableStateOf(false) }

    Text(
        stringResource(R.string.session_defaults_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 12.dp),
    )
    SettingsGroup {
        SwitchRow(Icons.Outlined.DoNotDisturbOn, stringResource(R.string.do_not_disturb), stringResource(R.string.do_not_disturb_subtitle), dnd) { on ->
            if (on && !viewModel.hasDndAccess()) showDndAccessDialog = true else onDndChange(on)
        }
        if (overtime != null) {
            SwitchRow(Icons.Filled.MoreTime, stringResource(R.string.overtime), stringResource(R.string.overtime_subtitle), overtime, onCheckedChange = onOvertimeChange)
        }
        SwitchRow(Icons.Filled.Pause, stringResource(R.string.no_pause_mode), stringResource(R.string.no_pause_mode_subtitle), noPause, onCheckedChange = onNoPauseChange)
    }

    if (showDndAccessDialog) {
        AlertDialog(
            onDismissRequest = { showDndAccessDialog = false },
            title = { Text(stringResource(R.string.dnd_access_title)) },
            text = { Text(stringResource(R.string.dnd_access_body_settings)) },
            confirmButton = {
                TextButton(onClick = {
                    showDndAccessDialog = false
                    context.startActivity(viewModel.dndAccessSettingsIntent())
                }) { Text(stringResource(R.string.open_settings)) }
            },
            dismissButton = { TextButton(onClick = { showDndAccessDialog = false }) { Text(stringResource(R.string.not_now)) } },
        )
    }
}
