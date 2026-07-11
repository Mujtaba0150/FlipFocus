package dev.focusdown.app.ui.home

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Wraps [content] so long-pressing it reveals [tooltipText].
 *
 * `TooltipBox`'s default `enableUserInput = true` already triggers the tooltip on a long
 * press (and on hover for pointer input). Using a *persistent* [rememberTooltipState] means
 * releasing the press doesn't immediately hide it again — it stays up until the person taps
 * elsewhere — rather than the default behavior of auto-dismissing on a fixed timer.
 *
 * [modifier] is applied to the [TooltipBox] itself, not [content] — pass layout modifiers
 * like `Modifier.weight(1f)` here rather than on the wrapped content, since a Row/Column
 * only reads weight from its *direct* children, and content here sits one level deeper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithTooltip(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltipText) } },
        // Persistent: stays open after the long-press is released, and is dismissed by
        // tapping elsewhere rather than on a fixed auto-hide timer.
        state = rememberTooltipState(isPersistent = true),
        modifier = modifier,
        content = content,
    )
}
