package dev.focusdown.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.focusdown.app.R
import dev.focusdown.app.domain.model.DefaultCategories
import dev.focusdown.app.domain.model.SessionCategory

/**
 * The name to show for a category. Built-in categories are stored with English labels, so
 * while they're still unrenamed they're shown from string resources (and so get translated);
 * renamed and custom categories always show exactly what the person typed.
 */
@Composable
fun SessionCategory.displayLabel(): String =
    builtInLabelRes()?.let { stringResource(it) } ?: label

/** Display name for a possibly-missing category ("Uncategorized" when null). */
@Composable
fun SessionCategory?.displayLabelOrUncategorized(): String =
    this?.displayLabel() ?: stringResource(R.string.uncategorized)

/** [displayLabel] outside Compose, e.g. for the Quick Settings tile. */
fun SessionCategory.displayLabel(context: android.content.Context): String =
    builtInLabelRes()?.let(context::getString) ?: label

@StringRes
private fun SessionCategory.builtInLabelRes(): Int? {
    val builtIn = DefaultCategories.all.firstOrNull { it.id == id } ?: return null
    if (builtIn.label != label) return null // renamed by the person — show their name
    return when (builtIn) {
        DefaultCategories.WORK -> R.string.category_work
        DefaultCategories.STUDY -> R.string.category_study
        DefaultCategories.FOCUS -> R.string.category_focus
        DefaultCategories.OTHER -> R.string.category_other
        else -> null
    }
}
