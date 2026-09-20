package dev.focusdown.app.ui.settings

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
import dev.focusdown.app.ui.components.SubPageHeader
import dev.focusdown.app.ui.stats.categoryColor

// ---- Durations --------------------------------------------------------------------------

/** Add / edit / remove the quick-pick durations shown on the Timer screen. */
@Composable
internal fun DurationsPage(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val presets by viewModel.presetMinutes.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Int?>(null) }

    Column {
        SubPageHeader("Durations", "Quick picks on the Timer screen", onBack)

        SectionLabel("Presets")
        SettingsGroup {
            presets.forEach { minutes ->
                ManageRow(
                    leading = { Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = "$minutes min",
                    onEdit = { editing = minutes },
                    onDelete = { viewModel.deletePreset(minutes) },
                    canDelete = presets.size > 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        AddButton("Add duration") { adding = true }
        Hint("For a one-off time, tap the number in the middle of the Timer ring — it won't be saved here.")
    }

    if (adding) {
        MinutesDialog(title = "Add duration", initial = null, confirmLabel = "Add", existing = presets, onDismiss = { adding = false }) {
            viewModel.addPreset(it)
            adding = false
        }
    }
    editing?.let { old ->
        MinutesDialog(title = "Edit duration", initial = old, confirmLabel = "Save", existing = presets - old, onDismiss = { editing = null }) {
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
                label = { Text("Minutes") },
                modifier = Modifier.autoFocus(),
                singleLine = true,
                isError = duplicate,
                supportingText = { if (duplicate) Text("You already have a $minutes min preset") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton(onClick = { minutes?.let(onConfirm) }, enabled = valid) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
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
        SubPageHeader("Categories", "What a session counts as", onBack)

        SectionLabel("Categories")
        SettingsGroup {
            categories.forEach { category ->
                ManageRow(
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(categoryColor(category, scheme)),
                        )
                    },
                    title = category.label,
                    onEdit = { renaming = category },
                    onDelete = { deleting = category },
                    canDelete = categories.size > 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        AddButton("Add category") { adding = true }
        Hint("Renaming a category updates every session logged with it.")
    }

    if (adding) {
        NameDialog(title = "Add category", initial = "", confirmLabel = "Add", existing = categories.map { it.label }, onDismiss = { adding = false }) {
            viewModel.addCategory(it)
            adding = false
        }
    }
    renaming?.let { category ->
        NameDialog(
            title = "Rename category",
            initial = category.label,
            confirmLabel = "Save",
            existing = categories.filter { it.id != category.id }.map { it.label },
            onDismiss = { renaming = null },
        ) {
            viewModel.renameCategory(category, it)
            renaming = null
        }
    }
    deleting?.let { category ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${category.label}”?") },
            text = { Text("Sessions logged as ${category.label} are kept, but will show as Uncategorized.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category)
                    deleting = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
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
                label = { Text("Name") },
                modifier = Modifier.autoFocus(),
                singleLine = true,
                isError = duplicate,
                supportingText = { if (duplicate) Text("That category already exists") },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(trimmed) }, enabled = valid) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---- Shared bits ------------------------------------------------------------------------

@Composable
private fun ManageRow(
    leading: @Composable () -> Unit,
    title: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) { leading() }
            Spacer(modifier = Modifier.width(20.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit $title") }
            IconButton(onClick = onDelete, enabled = canDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete $title",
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
