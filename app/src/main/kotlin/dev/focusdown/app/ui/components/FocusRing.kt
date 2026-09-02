package dev.focusdown.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.data.settings.RingStyle
import dev.focusdown.app.ui.theme.LocalRingSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The circular progress ring used across the app. Style (wavy/solid/dashed), thickness, wave
 * shape, track visibility and animation all come from [ring], which defaults to the person's
 * Appearance settings — so every ring in the app changes together.
 *
 * @param progress 0..1 portion of the circle drawn in [color], starting at 12 o'clock.
 * @param animate whether the wave should drift (only takes effect if the setting allows it).
 */
@Composable
fun FocusRing(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
    animate: Boolean = false,
    ring: RingSettings = LocalRingSettings.current,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "ringProgress",
    )

    val phase = if (animate && ring.animate && ring.style == RingStyle.WAVY) {
        val transition = rememberInfiniteTransition(label = "ringWave")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(durationMillis = 3_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ringWavePhase",
        )
        value
    } else {
        0f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRing(animatedProgress, color, trackColor, ring, phase)
        }
        content()
    }
}

private fun DrawScope.drawRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    ring: RingSettings,
    phase: Float,
) {
    val strokePx = ring.thickness.dp.toPx()
    val amplitudePx = if (ring.style == RingStyle.WAVY) ring.waveAmplitude.dp.toPx() else 0f
    val radius = min(size.width, size.height) / 2f - strokePx / 2f - amplitudePx
    if (radius <= 0f) return
    val center = Offset(size.width / 2f, size.height / 2f)

    // Leave a small visual gap between the progress arc and the track, like a split ring.
    val gapDegrees = if (progress in 0.001f..0.999f) {
        Math.toDegrees(((strokePx * 1.6f + amplitudePx) / radius).toDouble()).toFloat()
    } else {
        0f
    }
    val progressSweep = 360f * progress

    if (ring.showTrack) {
        val trackStart = -90f + progressSweep + gapDegrees
        val trackSweep = 360f - progressSweep - gapDegrees * 2
        if (trackSweep > 0f) {
            drawArc(
                color = trackColor,
                startAngle = trackStart,
                sweepAngle = trackSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }

    if (progressSweep <= 0f) return

    when (ring.style) {
        RingStyle.SOLID -> drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = progressSweep,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        RingStyle.DASHED -> drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = progressSweep,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(strokePx * 0.8f, strokePx * 1.6f)),
            ),
        )

        RingStyle.WAVY -> {
            val path = Path()
            val startRad = -PI / 2
            val sweepRad = progressSweep / 180.0 * PI
            // ~1.5° per segment keeps the wave smooth without being wasteful.
            val steps = (progressSweep / 1.5f).toInt().coerceAtLeast(8)
            for (i in 0..steps) {
                val theta = startRad + sweepRad * i / steps
                val r = radius + amplitudePx * sin(ring.waveCount * (theta - startRad) - phase).toFloat()
                val x = center.x + r * cos(theta).toFloat()
                val y = center.y + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
