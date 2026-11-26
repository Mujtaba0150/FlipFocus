package dev.focusdown.app.ui.components

import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.layout.Layout
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.focusdown.app.R
import dev.focusdown.app.domain.engine.PomodoroPlan
import dev.focusdown.app.ui.home.WithTooltip

/** One block of a Pomodoro, in order: a round of focus, or the break after one. */
private data class Segment(val minutes: Int, val color: Color, val label: Int, val isBreak: Boolean = false)

/**
 * The whole Pomodoro drawn to scale: a bar per round of focus, with the breaks between them
 * (the long ones wider and stronger). With [labels], each block that's wide enough has its
 * minutes under it. With [tapForTimes], tapping a block shows its length in a tooltip.
 */
@Composable
fun PomodoroTimeline(
    plan: PomodoroPlan,
    modifier: Modifier = Modifier,
    labels: Boolean = true,
    barHeight: Dp = 14.dp,
    tapForTimes: Boolean = false,
) {
    val focus = MaterialTheme.colorScheme.primary
    val shortBreak = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    val longBreak = MaterialTheme.colorScheme.tertiary
    val segments = buildList {
        for (round in 1..plan.rounds) {
            add(Segment(plan.focusMinutes, focus, R.string.pomodoro_segment_focus))
            if (round < plan.rounds) {
                val long = plan.longBreakAfter(round)
                add(
                    if (long) Segment(plan.longBreakMinutes, longBreak, R.string.pomodoro_segment_long_break, isBreak = true)
                    else Segment(plan.shortBreakMinutes, shortBreak, R.string.pomodoro_segment_break, isBreak = true),
                )
            }
        }
    }
    // Widths by weight rather than measured from the space (BoxWithConstraints), which a
    // dropdown menu can't size: it asks its rows for their size first, and that crashed.
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            segments.forEach { segment ->
                Column(modifier = Modifier.weight(segment.minutes.toFloat()), horizontalAlignment = Alignment.CenterHorizontally) {
                    val bar = @Composable {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(barHeight / 2))
                                .background(segment.color),
                        )
                    }
                    if (tapForTimes) {
                        // Breaks in the tertiary colours, like their blocks.
                        WithTooltip(stringResource(segment.label, segment.minutes), showOnTap = true, tertiary = segment.isBreak) {
                            // Taller than the thin bar, so a block is easy to hit.
                            Box(modifier = Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) { bar() }
                        }
                    } else {
                        bar()
                    }
                    // Only where it fits; a block too narrow for its number goes without.
                    if (labels) {
                        IfWideEnough(minWidth = 20.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${segment.minutes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
    }
}

/**
 * Shows [content] only when the width on offer is at least [minWidth]; otherwise takes no
 * space. A plain layout, so it can be measured inside menus (unlike BoxWithConstraints).
 */
@Composable
private fun IfWideEnough(minWidth: Dp, content: @Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        if (constraints.maxWidth < minWidth.roundToPx()) return@Layout layout(0, 0) {}
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val width = placeables.maxOfOrNull { it.width } ?: 0
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.constrainWidth(width), height) {
            placeables.forEach { it.place((constraints.constrainWidth(width) - it.width) / 2, 0) }
        }
    }
}

/** "25 min focus, 5 min breaks". */
@Composable
fun pomodoroLengths(plan: PomodoroPlan): String =
    stringResource(R.string.pomodoro_lengths, plan.focusMinutes, plan.shortBreakMinutes)

/** "4 rounds · 1h 55m", with the long break when the plan has one. */
@Composable
fun pomodoroDetails(plan: PomodoroPlan): String {
    val rounds = pluralStringResource(R.plurals.pomodoro_rounds, plan.rounds, plan.rounds)
    val total = formatDurationShort(plan.totalMinutes * 60L)
    val hasLongBreak = (1 until plan.rounds).any { plan.longBreakAfter(it) }
    return if (hasLongBreak) {
        stringResource(R.string.pomodoro_details_long, rounds, total, plan.longBreakMinutes, plan.longBreakEvery)
    } else {
        stringResource(R.string.pomodoro_details, rounds, total)
    }
}

/** Every preset, each drawn and described in full; picking one closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroPresetSheet(
    presets: List<PomodoroPlan>,
    selected: PomodoroPlan,
    onPick: (PomodoroPlan) -> Unit,
    onAdd: (PomodoroPlan) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val adding = remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                stringResource(R.string.pomodoro_presets),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            presets.forEach { preset ->
                PomodoroPresetRow(preset, selected = preset == selected, onClick = { onPick(preset) })
            }
            TextButton(onClick = { adding.value = true }, modifier = Modifier.padding(horizontal = 12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.pomodoro_add_preset))
            }
        }
    }
    if (adding.value) {
        PomodoroPresetDialog(
            title = stringResource(R.string.pomodoro_add_preset),
            initial = selected,
            confirmLabel = stringResource(R.string.add),
            onDismiss = { adding.value = false },
        ) { plan ->
            adding.value = false
            onAdd(plan)
        }
    }
}

/** One preset described and drawn, ticked when [selected]; used by the presets sheet and the Pomodoro widget's setup. */
@Composable
fun PomodoroPresetRow(preset: PomodoroPlan, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f) else Color.Transparent)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(pomodoroLengths(preset), style = MaterialTheme.typography.titleMedium)
            Text(
                pomodoroDetails(preset),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            PomodoroTimeline(preset, labels = false, barHeight = 6.dp)
        }
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.CenterEnd) {
            if (selected) Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.swatch_selected), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * What's typed into a plan's five number fields. [plan] is `null` while any of them is empty
 * or out of its range.
 */
class PomodoroPlanInput(initial: PomodoroPlan) {
    private val texts = List(FIELDS.size) { i -> mutableStateOf(FIELDS[i].read(initial).toString()) }

    fun text(i: Int): String = texts[i].value
    fun setText(i: Int, input: String) { texts[i].value = input.filter(Char::isDigit).take(3) }
    fun value(i: Int): Int? = texts[i].value.toIntOrNull()?.takeIf { it in 1..FIELDS[i].max }

    /** Fills every field from [plan], e.g. a picked preset. */
    fun set(plan: PomodoroPlan) = FIELDS.forEachIndexed { i, field -> texts[i].value = field.read(plan).toString() }

    val plan: PomodoroPlan?
        get() {
            val v = FIELDS.indices.map(::value)
            return if (v.all { it != null }) PomodoroPlan(v[0]!!, v[1]!!, v[2]!!, v[3]!!, v[4]!!) else null
        }

    internal class Field(val label: Int, val max: Int, val read: (PomodoroPlan) -> Int)

    companion object {
        internal val FIELDS = listOf(
            Field(R.string.pomodoro_focus_minutes, 999) { it.focusMinutes },
            Field(R.string.pomodoro_short_break_minutes, 999) { it.shortBreakMinutes },
            Field(R.string.pomodoro_long_break_minutes, 999) { it.longBreakMinutes },
            Field(R.string.pomodoro_long_every_rounds, PomodoroPlan.MAX_ROUNDS) { it.longBreakEvery },
            Field(R.string.pomodoro_rounds_title, PomodoroPlan.MAX_ROUNDS) { it.rounds },
        )
    }
}

/** The five number fields, each checked against its range. */
@Composable
fun PomodoroPlanFields(input: PomodoroPlanInput, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PomodoroPlanInput.FIELDS.forEachIndexed { i, field ->
            val valid = input.value(i) != null
            OutlinedTextField(
                value = input.text(i),
                onValueChange = { input.setText(i, it) },
                label = { Text(stringResource(field.label)) },
                isError = !valid,
                supportingText = if (!valid) { { Text(stringResource(R.string.number_range, 1, field.max)) } } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Every number a preset holds, each checked against its range. */
@Composable
fun PomodoroPresetDialog(
    title: String,
    initial: PomodoroPlan,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (PomodoroPlan) -> Unit,
) {
    val input = remember { PomodoroPlanInput(initial) }
    val preview = input.plan
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // What the numbers add up to, as they're typed.
                if (preview != null) {
                    PomodoroTimeline(preview, labels = false, barHeight = 8.dp)
                    Text(
                        pomodoroDetails(preview),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                PomodoroPlanFields(input)
            }
        },
        confirmButton = {
            TextButton(onClick = { preview?.let(onConfirm) }, enabled = preview != null) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** The presets in a dropdown: the closed field names the one in use, or "Custom". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroPresetDropdown(presets: List<PomodoroPlan>, plan: PomodoroPlan?, onPick: (PomodoroPlan) -> Unit) {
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
