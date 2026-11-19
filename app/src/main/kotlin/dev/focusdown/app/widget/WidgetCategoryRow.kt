package dev.focusdown.app.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.focusdown.app.R
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.ui.components.displayLabel

/**
 * A widget's category: "Ask every time" (`null`; the app asks before the session starts)
 * or one of the categories.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetCategoryRow(categories: List<SessionCategory>, selectedId: String?, onSelect: (String?) -> Unit) {
    val chipColors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.widget_category_ask)) },
            colors = chipColors,
            border = null,
        )
        categories.forEach { category ->
            FilterChip(
                selected = category.id == selectedId,
                onClick = { onSelect(category.id) },
                label = { Text(category.displayLabel()) },
                colors = chipColors,
                border = null,
            )
        }
    }
}

/** The category a widget was set to, as the setup screen should show it: a deleted one falls back to the first, as when it starts. */
fun List<SessionCategory>.widgetSelection(id: String?): String? = id?.let { wanted -> (firstOrNull { it.id == wanted } ?: firstOrNull())?.id }
