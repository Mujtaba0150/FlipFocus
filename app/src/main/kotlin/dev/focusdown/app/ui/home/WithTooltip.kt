package dev.focusdown.app.ui.home

import androidx.compose.foundation.BasicTooltipDefaults
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The app's one tooltip: a tonal pill (rounded box once the text wraps) pointing at [content].
 *
 * By default, long-pressing [content] shows [tooltipText], and it stays until the person taps
 * elsewhere. With [showOnTap], a plain tap shows it instead and it hides itself after a moment;
 * that's for things that aren't buttons, like the Pomodoro timeline's blocks.
 *
 * [tertiary] switches the colours from the primary family to the tertiary one (the Pomodoro
 * timeline's breaks).
 *
 * [modifier] is applied to the [TooltipBox] itself, not [content] — pass layout modifiers
 * like `Modifier.weight(1f)` here rather than on the wrapped content, since a Row/Column
 * only reads weight from its *direct* children, and content here sits one level deeper.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WithTooltip(
    tooltipText: String,
    modifier: Modifier = Modifier,
    showOnTap: Boolean = false,
    tertiary: Boolean = false,
    content: @Composable () -> Unit,
) {
    // A tooltip that's been dismissed (by a tap elsewhere, or timing out) won't open again,
    // since its state stays stuck, so each dismissal swaps in a fresh state.
    var opened by remember { mutableIntStateOf(0) }
    val state = remember(opened) {
        TooltipState(initialIsVisible = false, isPersistent = !showOnTap, mutatorMutex = BasicTooltipDefaults.GlobalMutatorMutex)
    }
    LaunchedEffect(state) {
        // Waits for it to be shown, then for it to go away again.
        snapshotFlow { state.isVisible }.first { it }
        snapshotFlow { state.isVisible }.first { !it }
        opened++
    }
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            val colors = MaterialTheme.colorScheme
            PlainTooltip(
                caretSize = TooltipDefaults.caretSize,
                shape = RoundedCornerShape(20.dp),
                containerColor = if (tertiary) colors.tertiaryContainer else colors.primaryContainer,
                contentColor = if (tertiary) colors.onTertiaryContainer else colors.onPrimaryContainer,
            ) {
                Text(
                    tooltipText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        },
        state = state,
        modifier = modifier,
        // The long press is TooltipBox's own; a tap is handled below.
        enableUserInput = !showOnTap,
    ) {
        if (showOnTap) {
            Box(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = tooltipText,
                ) { scope.launch { state.show() } },
            ) { content() }
        } else {
            content()
        }
    }
}
