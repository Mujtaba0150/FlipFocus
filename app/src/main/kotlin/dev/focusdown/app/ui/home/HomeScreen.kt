package dev.focusdown.app.ui.home

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionResult
import dev.focusdown.app.domain.engine.FocusTimerEngine
import dev.focusdown.app.domain.model.TimerPhase
import dev.focusdown.app.ui.components.FocusRing
import dev.focusdown.app.ui.components.ScreenTitle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val phase by viewModel.phase.collectAsState()
    val overtimeEnabled by viewModel.overtimeEnabled.collectAsState()
    val dndEnabled by viewModel.dndEnabled.collectAsState()
    val noPauseEnabled by viewModel.noPauseEnabled.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val presetMinutes by viewModel.presetMinutes.collectAsState()

    HomeScreen(
        modifier = modifier,
        phase = phase,
        overtimeEnabled = overtimeEnabled,
        dndEnabled = dndEnabled,
        noPauseEnabled = noPauseEnabled,
        selectedCategory = selectedCategory,
        categories = categories,
        presetMinutes = presetMinutes,
        onCategorySelected = viewModel::selectCategory,
        onCategoryAdded = viewModel::addCategory,
        onPresetAdded = viewModel::addPresetMinutes,
        onOvertimeToggled = viewModel::setOvertimeEnabled,
        onDndToggled = viewModel::setDndEnabled,
        onNoPauseToggled = viewModel::setNoPauseEnabled,
        hasDndAccess = viewModel::hasDndAccess,
        dndAccessSettingsIntent = viewModel::dndAccessSettingsIntent,
        onPresetSelected = viewModel::startPreset,
        onCustomConfirmed = viewModel::startCustom,
        onFreehandSelected = viewModel::startFreehand,
        onGiveUp = viewModel::giveUp,
        onEndSession = viewModel::endSession,
        onPause = viewModel::pause,
        onResume = viewModel::resume,
        onDismissResult = viewModel::dismissResult,
        onCompletedCategoryChanged = viewModel::updateCompletedSessionCategory,
        onCompletedNotesChanged = viewModel::updateCompletedSessionNotes,
    )
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    phase: TimerPhase,
    overtimeEnabled: Boolean,
    dndEnabled: Boolean,
    noPauseEnabled: Boolean,
    selectedCategory: SessionCategory,
    categories: List<SessionCategory>,
    presetMinutes: List<Int>,
    onCategorySelected: (SessionCategory) -> Unit,
    onCategoryAdded: (String) -> Unit,
    onPresetAdded: (Int) -> Unit,
    onOvertimeToggled: (Boolean) -> Unit,
    onDndToggled: (Boolean) -> Unit,
    onNoPauseToggled: (Boolean) -> Unit,
    hasDndAccess: () -> Boolean,
    dndAccessSettingsIntent: () -> Intent,
    onPresetSelected: (Int) -> Unit,
    onCustomConfirmed: (Int) -> Unit,
    onFreehandSelected: () -> Unit,
    onGiveUp: () -> Unit,
    onEndSession: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDismissResult: () -> Unit,
    onCompletedCategoryChanged: (SessionCategory) -> Unit,
    onCompletedNotesChanged: (String) -> Unit,
) {
    // Failed/Completed aren't full screens of their own — the setup screen underneath is
    // always this, so a session ending doesn't feel like hitting a dead end; a dialog just
    // floats on top of it until dismissed.
    val setupContent: @Composable () -> Unit = {
        SetupContent(
            overtimeEnabled = overtimeEnabled,
            dndEnabled = dndEnabled,
            noPauseEnabled = noPauseEnabled,
            selectedCategory = selectedCategory,
            categories = categories,
            presetMinutes = presetMinutes,
            onCategorySelected = onCategorySelected,
            onCategoryAdded = onCategoryAdded,
            onPresetAdded = onPresetAdded,
            onOvertimeToggled = onOvertimeToggled,
            onDndToggled = onDndToggled,
            onNoPauseToggled = onNoPauseToggled,
            hasDndAccess = hasDndAccess,
            dndAccessSettingsIntent = dndAccessSettingsIntent,
            onPresetSelected = onPresetSelected,
            onCustomConfirmed = onCustomConfirmed,
            onFreehandSelected = onFreehandSelected,
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (phase) {
            is TimerPhase.Idle -> setupContent()

            is TimerPhase.WaitingToStart -> if (phase.isResuming) {
                SessionContent(
                    state = SessionUiState.Resuming(phase.secondsLeft),
                    onPause = onPause,
                    onResume = onResume,
                    onGiveUp = onGiveUp,
                    onEndSession = onEndSession,
                )
            } else {
                WaitingToStartContent(secondsLeft = phase.secondsLeft, onCancel = onGiveUp)
            }

            is TimerPhase.Running -> SessionContent(
                state = SessionUiState.Running(phase.elapsedSeconds, phase.targetSeconds, phase.canFail, phase.isFaceDown),
                onPause = onPause,
                onResume = onResume,
                onGiveUp = onGiveUp,
                onEndSession = onEndSession,
            )

            is TimerPhase.GracePeriod -> SessionContent(
                state = SessionUiState.Grace(phase.elapsedSeconds, phase.targetSeconds, phase.graceSecondsLeft),
                onPause = onPause,
                onResume = onResume,
                onGiveUp = onGiveUp,
                onEndSession = onEndSession,
            )

            is TimerPhase.Paused -> SessionContent(
                state = SessionUiState.Paused(phase.elapsedSeconds, phase.targetSeconds, phase.canFail),
                onPause = onPause,
                onResume = onResume,
                onGiveUp = onGiveUp,
                onEndSession = onEndSession,
            )

            is TimerPhase.Failed -> {
                setupContent()
                SessionFailedDialog(onDismiss = onDismissResult)
            }

            is TimerPhase.Completed -> {
                setupContent()
                SessionCompleteDialog(
                    result = phase.result,
                    categories = categories,
                    onCategorySelected = onCompletedCategoryChanged,
                    onNotesChanged = onCompletedNotesChanged,
                    onDismiss = onDismissResult,
                )
            }
        }
    }
}

/** One entry in the duration-pill row: a saved preset, the "Custom" action, or "add a preset". */
private sealed interface DurationChipItem {
    data class Preset(val minutes: Int) : DurationChipItem
    data object Custom : DurationChipItem
    data object AddPreset : DurationChipItem
}

/**
 * Duration + category + overtime/DND are all just local picks until "Start" is tapped —
 * nothing here calls into the engine on its own, except Freehand, which starts immediately
 * (it has no target to configure, so there's nothing for Start to gate).
 *
 * Layout, top to bottom: title, then the duration ring + "ends at" (the hero element,
 * pinned near the top), then Overtime/DND below it with room to breathe, then flexible
 * space, then the bottom cluster — duration chips, categories, Start/Freehand — each
 * separated enough to read as its own group rather than one continuous block.
 */
@Composable
private fun SetupContent(
    overtimeEnabled: Boolean,
    dndEnabled: Boolean,
    noPauseEnabled: Boolean,
    selectedCategory: SessionCategory,
    categories: List<SessionCategory>,
    presetMinutes: List<Int>,
    onCategorySelected: (SessionCategory) -> Unit,
    onCategoryAdded: (String) -> Unit,
    onPresetAdded: (Int) -> Unit,
    onOvertimeToggled: (Boolean) -> Unit,
    onDndToggled: (Boolean) -> Unit,
    onNoPauseToggled: (Boolean) -> Unit,
    hasDndAccess: () -> Boolean,
    dndAccessSettingsIntent: () -> Intent,
    onPresetSelected: (Int) -> Unit,
    onCustomConfirmed: (Int) -> Unit,
    onFreehandSelected: () -> Unit,
) {
    val context = LocalContext.current
    var showDndAccessDialog by rememberSaveable { mutableStateOf(false) }

    val handleDndToggle: (Boolean) -> Unit = { enabled ->
        if (enabled && !hasDndAccess()) {
            showDndAccessDialog = true
        } else {
            onDndToggled(enabled)
        }
    }

    var selectedMinutes by rememberSaveable { mutableStateOf(presetMinutes.firstOrNull()) }
    var isCustomSelected by rememberSaveable { mutableStateOf(false) }
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    var showAddPresetDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }

    fun selectPreset(minutes: Int) {
        selectedMinutes = minutes
        isCustomSelected = false
    }

    val endsAtLabel = selectedMinutes?.let { "Ends at ${formatEndTime(it * 60L)}" } ?: "Ends at --:--"

    val chipItems = remember(presetMinutes) {
        presetMinutes.map { DurationChipItem.Preset(it) } + DurationChipItem.Custom + DurationChipItem.AddPreset
    }
    val splitIndex = (chipItems.size + 1) / 2
    val firstChipRow = chipItems.take(splitIndex)
    val secondChipRow = chipItems.drop(splitIndex)

    // Hero (ring + mode toggles) and controls (durations, categories, start) are laid out
    // top-to-bottom in portrait and side by side in landscape, where stacking them clips.
    val heroBlock: @Composable (Dp) -> Unit = { ringSize ->
        DurationRing(selectedMinutes = selectedMinutes, endsAtLabel = endsAtLabel, ringSize = ringSize)

        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            WithTooltip(
                tooltipText = "Once the timer ends, keep counting until you pick your phone back up to finish",
            ) {
                SlashToggleIconButton(
                    icon = Icons.Filled.MoreTime,
                    contentDescription = "Overtime",
                    checked = overtimeEnabled,
                    onCheckedChange = onOvertimeToggled,
                )
            }

            WithTooltip(tooltipText = "Silence notifications automatically while your phone is face down") {
                SlashToggleIconButton(
                    icon = Icons.Outlined.DoNotDisturbOn,
                    contentDescription = "Do Not Disturb while focused",
                    checked = dndEnabled,
                    onCheckedChange = handleDndToggle,
                )
            }

            WithTooltip(tooltipText = "No pause: keep the timer running even when you lift your phone") {
                SlashToggleIconButton(
                    icon = Icons.Filled.Lock,
                    contentDescription = "No pause mode",
                    checked = noPauseEnabled,
                    onCheckedChange = onNoPauseToggled,
                )
            }
        }
    }

    val controlsBlock: @Composable (Dp) -> Unit = { groupGap ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DurationChipRow(
                items = firstChipRow,
                selectedMinutes = selectedMinutes,
                isCustomSelected = isCustomSelected,
                onPresetTapped = ::selectPreset,
                onCustomTapped = { showCustomDialog = true },
                onAddPresetTapped = { showAddPresetDialog = true },
            )
            DurationChipRow(
                items = secondChipRow,
                selectedMinutes = selectedMinutes,
                isCustomSelected = isCustomSelected,
                onPresetTapped = ::selectPreset,
                onCustomTapped = { showCustomDialog = true },
                onAddPresetTapped = { showAddPresetDialog = true },
            )
        }

        Spacer(modifier = Modifier.height(groupGap))

        CategoryRow(
            categories = categories,
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected,
            onAddCategory = { showAddCategoryDialog = true },
        )

        Spacer(modifier = Modifier.height(groupGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                WithTooltip(tooltipText = "Begin the session with the selected duration and settings") {
                    Button(
                        onClick = {
                            if (isCustomSelected) {
                                selectedMinutes?.let(onCustomConfirmed)
                            } else {
                                selectedMinutes?.let(onPresetSelected)
                            }
                        },
                        enabled = selectedMinutes != null,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text("Start")
                    }
                }
            }

            Box(modifier = Modifier.size(56.dp)) {
                WithTooltip(tooltipText = "No timer \u2014 starts immediately and runs until you pick your phone back up") {
                    Button(
                        onClick = onFreehandSelected,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Filled.AllInclusive, contentDescription = "Start freehand")
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            val ringSize = (maxHeight - 90.dp).coerceIn(140.dp, 250.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    heroBlock(ringSize)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    controlsBlock(12.dp)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ScreenTitle("Timer")
                Spacer(modifier = Modifier.height(16.dp))
                heroBlock(250.dp)
                Spacer(modifier = Modifier.weight(1f))
                controlsBlock(24.dp)
            }
        }
    }

    if (showCustomDialog) {
        CustomDurationDialog(
            initialMinutes = selectedMinutes.takeIf { isCustomSelected },
            title = "Custom duration",
            confirmLabel = "Start",
            onConfirm = { minutes ->
                selectedMinutes = minutes
                isCustomSelected = true
                showCustomDialog = false
            },
            onDismiss = { showCustomDialog = false },
        )
    }

    if (showAddPresetDialog) {
        CustomDurationDialog(
            initialMinutes = null,
            title = "Add duration",
            confirmLabel = "Add",
            onConfirm = { minutes ->
                onPresetAdded(minutes)
                selectedMinutes = minutes
                isCustomSelected = false
                showAddPresetDialog = false
            },
            onDismiss = { showAddPresetDialog = false },
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onConfirm = { label ->
                onCategoryAdded(label)
                showAddCategoryDialog = false
            },
            onDismiss = { showAddCategoryDialog = false },
        )
    }

    if (showDndAccessDialog) {
        AlertDialog(
            onDismissRequest = { showDndAccessDialog = false },
            title = { Text("Allow Do Not Disturb access") },
            text = {
                Text(
                    "This needs Do Not Disturb access to silence notifications during a focus " +
                        "session. You'll be taken to system settings to grant it.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDndAccessDialog = false
                        context.startActivity(dndAccessSettingsIntent())
                    },
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDndAccessDialog = false }) { Text("Not now") }
            },
        )
    }
}

/** The hero ring: the chosen duration (as a share of an hour) with its computed end time. */
@Composable
private fun DurationRing(selectedMinutes: Int?, endsAtLabel: String, ringSize: Dp = 250.dp) {
    FocusRing(
        progress = ((selectedMinutes ?: 0) / 60f).coerceAtMost(1f),
        modifier = Modifier.size(ringSize),
    ) {
        // Small rings (landscape) get smaller text so it stays inside the circle.
        val compact = ringSize < 220.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = selectedMinutes?.toString() ?: "--",
                style = if (compact) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = if (selectedMinutes == 1) "min" else "mins",
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
            Text(
                text = endsAtLabel,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DurationChipRow(
    items: List<DurationChipItem>,
    selectedMinutes: Int?,
    isCustomSelected: Boolean,
    onPresetTapped: (Int) -> Unit,
    onCustomTapped: () -> Unit,
    onAddPresetTapped: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        items.forEach { item ->
            when (item) {
                is DurationChipItem.Preset -> {
                    WithTooltip(tooltipText = "Ends at ${formatEndTime(item.minutes * 60L)}") {
                        FilterChip(
                            selected = !isCustomSelected && selectedMinutes == item.minutes,
                            onClick = { onPresetTapped(item.minutes) },
                            label = { Text("${item.minutes}") },
                        )
                    }
                }

                DurationChipItem.Custom -> {
                    WithTooltip(
                        tooltipText = if (isCustomSelected) "Change the custom duration" else "Enter a custom number of minutes",
                    ) {
                        FilterChip(
                            selected = isCustomSelected,
                            onClick = onCustomTapped,
                            label = {
                                Text(if (isCustomSelected && selectedMinutes != null) "Custom: $selectedMinutes" else "Custom")
                            },
                        )
                    }
                }

                DurationChipItem.AddPreset -> {
                    WithTooltip(tooltipText = "Save a duration you use often") {
                        AssistChip(
                            onClick = onAddPresetTapped,
                            label = { Icon(Icons.Filled.Add, contentDescription = "Add a duration preset") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    categories: List<SessionCategory>,
    selectedCategory: SessionCategory,
    onCategorySelected: (SessionCategory) -> Unit,
    onAddCategory: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            WithTooltip(tooltipText = "Log this session as ${category.label}") {
                FilterChip(
                    selected = category == selectedCategory,
                    onClick = { onCategorySelected(category) },
                    label = { Text(category.label) },
                )
            }
        }

        WithTooltip(tooltipText = "Add a category you use often") {
            AssistChip(
                onClick = onAddCategory,
                label = { Icon(Icons.Filled.Add, contentDescription = "Add a category") },
            )
        }
    }
}

/**
 * An icon button acting as a boolean toggle: full-tint icon when [checked], the same icon
 * tinted red with a small diagonal slash when not — used for Overtime and DND so their
 * on/off state reads at a glance without needing a separate label + Switch each.
 */
@Composable
private fun SlashToggleIconButton(
    icon: ImageVector,
    contentDescription: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val haloColor = MaterialTheme.colorScheme.background

    IconToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = tint)
            if (!checked) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    // Inset well short of the corners so the slash reads as a small mark
                    // over the glyph, not a bar spanning the whole touch target.
                    val inset = size.minDimension * 0.28f
                    // A background-coloured halo first, so the slash stays visible over
                    // filled glyphs (e.g. the lock) instead of vanishing into them.
                    drawLine(
                        color = haloColor,
                        start = Offset(inset, size.height - inset),
                        end = Offset(size.width - inset, inset),
                        strokeWidth = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = tint,
                        start = Offset(inset, size.height - inset),
                        end = Offset(size.width - inset, inset),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomDurationDialog(
    initialMinutes: Int?,
    title: String,
    confirmLabel: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var minutesText by rememberSaveable { mutableStateOf(initialMinutes?.toString().orEmpty()) }
    val minutes = minutesText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input -> minutesText = input.filter(Char::isDigit) },
                    label = { Text("Minutes") },
                    singleLine = true,
                )
                Text(
                    text = if (minutes != null && minutes > 0) {
                        "Ends at ${formatEndTime(minutes * 60L)}"
                    } else {
                        "Enter how many minutes to focus for"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { minutes?.takeIf { it > 0 }?.let(onConfirm) },
                enabled = minutes != null && minutes > 0,
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddCategoryDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add category") },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Name") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { label.trim().takeIf { it.isNotEmpty() }?.let(onConfirm) },
                enabled = label.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * The single bottom action button shown on [WaitingToStartContent] ("Cancel") and
 * [ActiveSessionContent] ("Give Up"/"End Session"). Pulled out so both screens place it at
 * the exact same position with the exact same dimensions — jumping size/position between
 * those two states as a session progresses would be a jarring, inconsistent feel.
 */
@Composable
private fun BottomActionButton(
    label: String,
    tooltipText: String,
    onClick: () -> Unit,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        WithTooltip(tooltipText = tooltipText) {
            Button(
                onClick = onClick,
                colors = colors,
                modifier = Modifier.fillMaxSize(),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun WaitingToStartContent(
    secondsLeft: Int,
    onCancel: () -> Unit,
) {
    SessionLayout(
        portraitRingSize = 250.dp,
        ring = { size ->
            FocusRing(
                progress = secondsLeft / FocusTimerEngine.DEFAULT_STARTUP_GRACE_PERIOD_SECONDS.toFloat(),
                modifier = Modifier.size(size),
                animate = true,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$secondsLeft", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black)
                    Text("seconds", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
        message = {
            Text(
                text = "Flip your phone face down to begin",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        },
        actions = {
            BottomActionButton(
                label = "Cancel",
                tooltipText = "Cancel before the session has even started \u2014 nothing is lost",
                onClick = onCancel,
            )
        },
    )
}

/**
 * Shared frame for the waiting and in-session screens: ring, then message, then the action
 * buttons pinned to the bottom in portrait; ring on the left and message + actions on the
 * right in landscape, where a stacked layout doesn't fit.
 */
@Composable
private fun SessionLayout(
    portraitRingSize: Dp,
    ring: @Composable (Dp) -> Unit,
    message: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            val ringSize = (maxHeight - 48.dp).coerceIn(140.dp, portraitRingSize)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { ring(ringSize) }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    message()
                    Spacer(modifier = Modifier.height(24.dp))
                    actions()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ScreenTitle("Timer")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    ring(portraitRingSize)
                    Spacer(modifier = Modifier.height(32.dp))
                    message()
                }
                actions()
            }
        }
    }
}

/** Everything the in-session screen can be showing, flattened from the engine's phases. */
private sealed interface SessionUiState {
    val elapsedSeconds: Long
    val targetSeconds: Long?
    val canFail: Boolean

    data class Running(
        override val elapsedSeconds: Long,
        override val targetSeconds: Long?,
        override val canFail: Boolean,
        val isFaceDown: Boolean,
    ) : SessionUiState

    data class Grace(
        override val elapsedSeconds: Long,
        override val targetSeconds: Long?,
        val secondsLeft: Int,
    ) : SessionUiState {
        override val canFail: Boolean get() = true
    }

    data class Paused(
        override val elapsedSeconds: Long,
        override val targetSeconds: Long?,
        override val canFail: Boolean,
    ) : SessionUiState

    /** Resume was tapped; waiting for the phone to go face down again. */
    data class Resuming(val secondsLeft: Int) : SessionUiState {
        override val elapsedSeconds: Long get() = 0
        override val targetSeconds: Long? get() = null
        override val canFail: Boolean get() = true
    }
}

/**
 * The in-session screen: one ring whose colour and content follow the state (running,
 * overtime, grace countdown, paused, resuming), with Pause/Resume beside Give Up/End Session
 * in a fixed bottom row so the buttons never jump around between states.
 */
@Composable
private fun SessionContent(
    state: SessionUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onGiveUp: () -> Unit,
    onEndSession: () -> Unit,
) {
    var showGiveUpConfirmation by rememberSaveable { mutableStateOf(false) }
    // Resuming doesn't carry the session's own numbers — keep showing the last known ones.
    var lastElapsed by remember { mutableStateOf(0L) }
    var lastTarget by remember { mutableStateOf<Long?>(null) }
    var lastCanFail by remember { mutableStateOf(true) }
    if (state !is SessionUiState.Resuming) {
        lastElapsed = state.elapsedSeconds
        lastTarget = state.targetSeconds
        lastCanFail = state.canFail
    }
    val elapsed = lastElapsed
    val target = lastTarget
    val canFail = lastCanFail
    val inOvertime = target != null && elapsed >= target

    val colors = MaterialTheme.colorScheme
    val ringColor = when (state) {
        is SessionUiState.Grace -> colors.error
        is SessionUiState.Paused, is SessionUiState.Resuming -> colors.outline
        is SessionUiState.Running -> if (inOvertime) colors.tertiary else colors.primary
    }
    val ringProgress = when (state) {
        is SessionUiState.Grace -> state.secondsLeft / FocusTimerEngine.DEFAULT_GRACE_PERIOD_SECONDS.toFloat()
        is SessionUiState.Resuming -> state.secondsLeft / FocusTimerEngine.DEFAULT_STARTUP_GRACE_PERIOD_SECONDS.toFloat()
        else -> when {
            target == null -> (elapsed % 3600) / 3600f
            inOvertime -> 1f
            else -> elapsed / target.toFloat()
        }
    }

    val (bigText, smallText) = when (state) {
        is SessionUiState.Grace -> "${state.secondsLeft}" to "fail in"
        is SessionUiState.Resuming -> "${state.secondsLeft}" to "flip to resume"
        else -> when {
            target == null -> formatStopwatch(elapsed) to "elapsed"
            inOvertime -> "+" + formatStopwatch(elapsed - target) to "overtime"
            else -> formatStopwatch(target - elapsed) to "remaining"
        }
    }

    val (headline, detail) = when (state) {
        is SessionUiState.Grace -> "Keep focusing!" to "Put your phone back down to resume"
        is SessionUiState.Paused -> "Paused" to "Picking up your phone won't count against you"
        is SessionUiState.Resuming -> "Resuming" to "Flip your phone face down to carry on"
        is SessionUiState.Running -> when {
            !state.isFaceDown -> "Phone lifted" to "No pause mode is on — the timer keeps running"
            target == null -> "Freehand" to "Picking your phone up ends the session"
            inOvertime -> "Overtime" to "Picking your phone up ends the session"
            else -> "Timer in progress" to "Ends at ${formatEndTime(target - elapsed)}"
        }
    }

    SessionLayout(
        portraitRingSize = 270.dp,
        ring = { size ->
            FocusRing(
                progress = ringProgress,
                color = ringColor,
                trackColor = ringColor.copy(alpha = 0.25f),
                animate = state is SessionUiState.Running || state is SessionUiState.Grace,
                modifier = Modifier.size(size),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = bigText,
                        style = if (bigText.length > 5) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black,
                    )
                    Text(smallText, style = MaterialTheme.typography.titleMedium)
                }
            }
        },
        message = {
            Text(headline, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        },
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val isPaused = state is SessionUiState.Paused
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    WithTooltip(
                        tooltipText = when (state) {
                            is SessionUiState.Paused -> "Carry on — you'll be asked to flip your phone face down"
                            is SessionUiState.Resuming -> "Stay paused"
                            else -> "Freeze the timer without failing the session"
                        },
                    ) {
                        Button(
                            onClick = if (isPaused) onResume else onPause,
                            modifier = Modifier.fillMaxSize(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                when (state) {
                                    is SessionUiState.Paused -> "Resume"
                                    is SessionUiState.Resuming -> "Stay paused"
                                    else -> "Pause"
                                },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    WithTooltip(
                        tooltipText = if (canFail) {
                            "Abandon this session — it will not be logged"
                        } else {
                            "Stop now and log the time you've focused so far"
                        },
                    ) {
                        Button(
                            onClick = if (canFail) {
                                { showGiveUpConfirmation = true }
                            } else {
                                onEndSession
                            },
                            modifier = Modifier.fillMaxSize(),
                            colors = if (canFail) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                        ) {
                            Text(if (canFail) "Give Up" else "End Session")
                        }
                    }
                }
            }
        },
    )

    if (showGiveUpConfirmation) {
        AlertDialog(
            onDismissRequest = { showGiveUpConfirmation = false },
            title = { Text("Give up?") },
            text = { Text("This session won't be logged if you give up now.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGiveUpConfirmation = false
                        onGiveUp()
                    },
                ) {
                    Text("Give Up")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGiveUpConfirmation = false }) { Text("Keep Going") }
            },
        )
    }
}

@Composable
private fun SessionFailedDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Session failed", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "You didn't put your phone back down in time, so this one wasn't logged.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Text("Done")
                }
            }
        }
    }
}

/**
 * The session-complete dialog: three stat blocks up top (focused time, pickups, category —
 * each with a bold value over a muted label so they read as distinct facts at a glance,
 * not one run-on sentence), then the actual editable category picker and an optional notes
 * field below. Category taps and notes edits are pushed up to the ViewModel immediately —
 * there's no separate "Save" step for either.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCompleteDialog(
    result: SessionResult,
    categories: List<SessionCategory>,
    onCategorySelected: (SessionCategory) -> Unit,
    onNotesChanged: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember(result) { mutableStateOf(result.category) }
    var notes by remember(result) { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
            ) {
                Text("Nice work!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatBlock(value = formatDurationLong(result.focusedSeconds), label = "Focused")
                    StatBlock(
                        value = "${result.pickupCount}",
                        label = if (result.pickupCount == 1) "Pickup" else "Pickups",
                    )
                    StatBlock(value = selectedCategory.label, label = "Category")
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = category == selectedCategory,
                            onClick = {
                                selectedCategory = category
                                onCategorySelected(category)
                            },
                            label = { Text(category.label) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        onNotesChanged(it)
                    },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Text("Done")
                }
            }
        }
    }
}

/** A single stat with a bold, prominent value over a smaller muted label. */
@Composable
private fun StatBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "25m 30s" style — used in the completion dialog's stat block. */
private fun formatDurationLong(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return buildString {
        if (minutes > 0) append("${minutes}m ")
        append("${seconds}s")
    }
}

/** mm:ss stopwatch display for the active session. */
private fun formatStopwatch(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

/** Wall-clock time-of-day [secondsFromNow] seconds from now, e.g. "3:45 PM". */
private fun formatEndTime(secondsFromNow: Long): String {
    val endMillis = System.currentTimeMillis() + secondsFromNow.coerceAtLeast(0) * 1_000L
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(endMillis))
}
