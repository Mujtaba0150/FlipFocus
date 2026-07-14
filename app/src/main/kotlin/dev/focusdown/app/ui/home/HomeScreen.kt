package dev.focusdown.app.ui.home

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionResult
import dev.focusdown.app.domain.model.TimerPhase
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
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val presetMinutes by viewModel.presetMinutes.collectAsState()

    HomeScreen(
        modifier = modifier,
        phase = phase,
        overtimeEnabled = overtimeEnabled,
        dndEnabled = dndEnabled,
        selectedCategory = selectedCategory,
        categories = categories,
        presetMinutes = presetMinutes,
        onCategorySelected = viewModel::selectCategory,
        onCategoryAdded = viewModel::addCategory,
        onPresetAdded = viewModel::addPresetMinutes,
        onOvertimeToggled = viewModel::setOvertimeEnabled,
        onDndToggled = viewModel::setDndEnabled,
        hasDndAccess = viewModel::hasDndAccess,
        dndAccessSettingsIntent = viewModel::dndAccessSettingsIntent,
        onPresetSelected = viewModel::startPreset,
        onCustomConfirmed = viewModel::startCustom,
        onFreehandSelected = viewModel::startFreehand,
        onGiveUp = viewModel::giveUp,
        onEndSession = viewModel::endSession,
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
    selectedCategory: SessionCategory,
    categories: List<SessionCategory>,
    presetMinutes: List<Int>,
    onCategorySelected: (SessionCategory) -> Unit,
    onCategoryAdded: (String) -> Unit,
    onPresetAdded: (Int) -> Unit,
    onOvertimeToggled: (Boolean) -> Unit,
    onDndToggled: (Boolean) -> Unit,
    hasDndAccess: () -> Boolean,
    dndAccessSettingsIntent: () -> Intent,
    onPresetSelected: (Int) -> Unit,
    onCustomConfirmed: (Int) -> Unit,
    onFreehandSelected: () -> Unit,
    onGiveUp: () -> Unit,
    onEndSession: () -> Unit,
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
            selectedCategory = selectedCategory,
            categories = categories,
            presetMinutes = presetMinutes,
            onCategorySelected = onCategorySelected,
            onCategoryAdded = onCategoryAdded,
            onPresetAdded = onPresetAdded,
            onOvertimeToggled = onOvertimeToggled,
            onDndToggled = onDndToggled,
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

            is TimerPhase.WaitingToStart -> WaitingToStartContent(
                secondsLeft = phase.secondsLeft,
                onCancel = onGiveUp,
            )

            is TimerPhase.Running -> ActiveSessionContent(
                elapsedSeconds = phase.elapsedSeconds,
                targetSeconds = phase.targetSeconds,
                canFail = phase.canFail,
                graceSecondsLeft = null,
                onGiveUp = onGiveUp,
                onEndSession = onEndSession,
            )

            is TimerPhase.GracePeriod -> ActiveSessionContent(
                elapsedSeconds = phase.elapsedSeconds,
                targetSeconds = phase.targetSeconds,
                canFail = phase.canFail,
                graceSecondsLeft = phase.graceSecondsLeft,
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
    selectedCategory: SessionCategory,
    categories: List<SessionCategory>,
    presetMinutes: List<Int>,
    onCategorySelected: (SessionCategory) -> Unit,
    onCategoryAdded: (String) -> Unit,
    onPresetAdded: (Int) -> Unit,
    onOvertimeToggled: (Boolean) -> Unit,
    onDndToggled: (Boolean) -> Unit,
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

    val durationLabel = if (selectedMinutes != null) "$selectedMinutes mins" else "Select a duration"
    val endsAtLabel = selectedMinutes?.let { "Ends at ${formatEndTime(it * 60L)}" } ?: "Ends at --:--"

    val chipItems = remember(presetMinutes) {
        presetMinutes.map { DurationChipItem.Preset(it) } + DurationChipItem.Custom + DurationChipItem.AddPreset
    }
    val splitIndex = (chipItems.size + 1) / 2
    val firstChipRow = chipItems.take(splitIndex)
    val secondChipRow = chipItems.drop(splitIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Focus session",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(32.dp))

        DurationRing(durationLabel = durationLabel, endsAtLabel = endsAtLabel)

        Spacer(modifier = Modifier.height(32.dp))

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
        }

        Spacer(modifier = Modifier.weight(1f))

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

        Spacer(modifier = Modifier.height(24.dp))

        CategoryRow(
            categories = categories,
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected,
            onAddCategory = { showAddCategoryDialog = true },
        )

        Spacer(modifier = Modifier.height(24.dp))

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

/** The circular border around the chosen duration and its computed end time — the screen's hero element. */
@Composable
private fun DurationRing(durationLabel: String, endsAtLabel: String) {
    Box(
        modifier = Modifier
            .size(220.dp)
            .border(width = 4.dp, color = MaterialTheme.colorScheme.primary, shape = CircleShape)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = endsAtLabel,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Flip your phone face down to begin",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "$secondsLeft",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        BottomActionButton(
            label = "Cancel",
            tooltipText = "Cancel before the session has even started \u2014 nothing is lost",
            onClick = onCancel,
        )
    }
}

@Composable
private fun ActiveSessionContent(
    elapsedSeconds: Long,
    targetSeconds: Long?,
    canFail: Boolean,
    graceSecondsLeft: Int?,
    onGiveUp: () -> Unit,
    onEndSession: () -> Unit,
) {
    var showGiveUpConfirmation by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (graceSecondsLeft != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Put your phone back down!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = "$graceSecondsLeft",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            Text(
                text = formatStopwatch(elapsedSeconds),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    targetSeconds == null -> "Freehand \u2014 picking your phone up ends the session"
                    !canFail -> "Overtime \u2014 picking your phone up ends the session immediately"
                    else -> "Ends at ${formatEndTime(targetSeconds - elapsedSeconds)}"
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }

        BottomActionButton(
            label = if (canFail) "Give Up" else "End Session",
            tooltipText = if (canFail) {
                "Abandon this session \u2014 it will not be logged"
            } else {
                "Stop now and log the time you've focused so far"
            },
            onClick = if (canFail) {
                { showGiveUpConfirmation = true }
            } else {
                onEndSession
            },
            colors = if (canFail) {
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            } else {
                ButtonDefaults.buttonColors()
            },
        )
    }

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
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/** Wall-clock time-of-day [secondsFromNow] seconds from now, e.g. "3:45 PM". */
private fun formatEndTime(secondsFromNow: Long): String {
    val endMillis = System.currentTimeMillis() + secondsFromNow.coerceAtLeast(0) * 1_000L
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(endMillis))
}
