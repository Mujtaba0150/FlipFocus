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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
    /**
     * For progress that changes every frame (an animation): read only while drawing, so the
     * ring isn't rebuilt each frame. Overrides [progress], with no smoothing of its own.
     */
    progressProvider: (() -> Float)? = null,
    /** Turns the whole ring clockwise by this many degrees, read only while drawing. */
    rotationProvider: (() -> Float)? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animatedProgress = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "ringProgress",
    )

    // Animated values are only read inside the Canvas below, while drawing — reading them here
    // would rebuild the ring (and its content) on every frame of the wave.
    val phase: State<Float>? = if (animate && ring.animate && ring.style == RingStyle.WAVY) {
        rememberInfiniteTransition(label = "ringWave").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(durationMillis = 3_000, easing = LinearEasing), RepeatMode.Restart),
            label = "ringWavePhase",
        )
    } else {
        null
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val wavePath = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progressProvider?.invoke()?.coerceIn(0f, 1f) ?: animatedProgress.value
            val turn = rotationProvider?.invoke() ?: 0f
            // Shift the wave back by the turn, so its crests stay put on screen while the arc
            // moves round, instead of the whole squiggle crawling along with it.
            val wavePhase = (phase?.value ?: 0f) - ring.waveCount * Math.toRadians(turn.toDouble()).toFloat()
            rotate(degrees = turn) { drawRing(p, color, trackColor, ring, wavePhase, wavePath) }
        }
        content()
    }
}

/** How faint the tail of a faded ring gets. */
private const val FADE_MIN_ALPHA = 0.3f

/** How much of a faded ring's arc (at the leading edge) fades; the rest is full colour. */
private const val FADE_PORTION = 1f / 3f

/**
 * A small full circle drawn in [style] — used as an icon wherever the ring style is shown
 * (e.g. the Appearance "Ring" tab), so the icon always matches the actual ring.
 */
@Composable
fun RingStyleIcon(style: RingStyle, color: Color, modifier: Modifier = Modifier) {
    FocusRing(
        progress = 1f,
        color = color,
        modifier = modifier,
        ring = RingSettings(
            style = style,
            thickness = 2f,
            waveAmplitude = 1.2f,
            waveCount = 9,
            showTrack = false,
            animate = false,
            fade = false,
        ),
    )
}

/**
 * Draws a still ring exactly as [FocusRing] would, outside of Compose UI — for the Timer
 * widget, which shows the person's ring style as an image.
 */
internal fun DrawScope.drawStillRing(progress: Float, color: Color, trackColor: Color, ring: RingSettings) =
    drawRing(progress.coerceIn(0f, 1f), color, trackColor, ring, phase = 0f)

private fun DrawScope.drawRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    ring: RingSettings,
    phase: Float,
    /** Reused between frames instead of allocating a new path each time. */
    wavePath: Path? = null,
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
        RingStyle.SOLID, RingStyle.DASHED -> {
            val stroke = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                pathEffect = if (ring.style == RingStyle.DASHED) {
                    PathEffect.dashPathEffect(floatArrayOf(strokePx * 0.8f, strokePx * 1.6f))
                } else {
                    null
                },
            )
            if (ring.fade) {
                // Full colour where the session started (12 o'clock), fading towards the
                // current time at the leading edge. Sweep gradients start at 3 o'clock, so the
                // canvas is rotated a quarter turn to line up with the ring. Past the leading
                // edge it ramps back to full colour, so the round start cap (which pokes
                // slightly "behind" 0°) matches the bright start instead of the faint end.
                val end = progress.coerceIn(0.001f, 1f)
                val brush = Brush.sweepGradient(
                    0f to color,
                    end * (1f - FADE_PORTION) to color,
                    end to color.copy(alpha = FADE_MIN_ALPHA),
                    1f to if (end >= 0.999f) color.copy(alpha = FADE_MIN_ALPHA) else color,
                    center = center,
                )
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = brush,
                        startAngle = 0f,
                        sweepAngle = progressSweep,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = stroke,
                    )
                }
            } else {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = progressSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = stroke,
                )
            }
        }

        RingStyle.WAVY -> {
            // Rebuilt every frame while the wave animates, so it's kept cheap: one reused path,
            // a point every 3° joined by smooth curves (through the midpoints) rather than a
            // point every 1.5° joined by straight lines, and bevel joins — round joins on every
            // one of those corners were most of the cost of drawing the ring on slower phones.
            val path = wavePath ?: Path()
            path.rewind()
            val startRad = -PI / 2
            val sweepRad = progressSweep / 180.0 * PI
            val steps = (progressSweep / 3f).toInt().coerceAtLeast(6)
            var prevX = 0f
            var prevY = 0f
            for (i in 0..steps) {
                val theta = startRad + sweepRad * i / steps
                val r = radius + amplitudePx * sin(ring.waveCount * (theta - startRad) - phase).toFloat()
                val x = center.x + r * cos(theta).toFloat()
                val y = center.y + r * sin(theta).toFloat()
                when (i) {
                    0 -> path.moveTo(x, y)
                    // Curve to the midpoint, using the previous point as the control point;
                    // the last segment runs straight to the end point.
                    steps -> { path.quadraticTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f); path.lineTo(x, y) }
                    else -> if (i > 1) path.quadraticTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f) else path.lineTo((prevX + x) / 2f, (prevY + y) / 2f)
                }
                prevX = x
                prevY = y
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Bevel),
            )
        }
    }
}
