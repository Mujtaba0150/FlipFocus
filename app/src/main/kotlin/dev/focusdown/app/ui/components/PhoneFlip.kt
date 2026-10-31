package dev.focusdown.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * A phone seen edge-on, lying on a table, turning over: face up at [angle] 0, face down at 180,
 * face up again at 360. The screen is the pale layer on one face, with a soft glow above it
 * while it faces up. [angle] is read only while drawing, so it can change every frame without
 * recomposing.
 */
@Composable
fun PhoneFlip(
    angle: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    contrast: Color = MaterialTheme.colorScheme.surface,
) {
    Canvas(modifier) { drawSideView(angle(), color, contrast) }
}

private fun DrawScope.drawSideView(angle: Float, color: Color, contrast: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val tableY = size.height / 2f + s * 0.22f
    val lineWidth = s * 0.025f
    drawLine(
        color = color.copy(alpha = 0.35f),
        start = Offset(cx - s * 0.46f, tableY),
        end = Offset(cx + s * 0.46f, tableY),
        strokeWidth = lineWidth,
        cap = StrokeCap.Round,
    )

    val w = s * 0.8f
    val t = s * 0.14f
    val rad = Math.toRadians(angle.toDouble())
    // Keep the lowest corner just above the table while it rolls, so it lifts as it turns.
    val halfHeight = (w / 2f) * abs(sin(rad)).toFloat() + (t / 2f) * abs(cos(rad)).toFloat()
    val center = Offset(cx, tableY - lineWidth - max(t / 2f, halfHeight))
    val faceUp = cos(rad).toFloat().coerceAtLeast(0f)
    val top = center.y - t / 2f

    rotate(degrees = angle, pivot = center) {
        // The screen's glow: a soft oval of light above the screen, gone once it faces down.
        if (faceUp > 0f) {
            val glowW = w * 0.8f
            val glowH = t * 2.4f
            scale(scaleX = 1f, scaleY = glowH / glowW, pivot = Offset(center.x, top)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to color.copy(alpha = 0.32f * faceUp),
                        1f to color.copy(alpha = 0f),
                        center = Offset(center.x, top),
                        radius = glowW / 2f,
                    ),
                    radius = glowW / 2f,
                    center = Offset(center.x, top),
                )
            }
        }
        // Body, then the screen as a pale layer along its top face, so face up and face
        // down look different.
        val corner = CornerRadius(t * 0.4f)
        drawRoundRect(color, Offset(center.x - w / 2f, top), Size(w, t), corner)
        val inset = t * 0.16f
        drawRoundRect(
            color = contrast.copy(alpha = 0.85f),
            topLeft = Offset(center.x - w / 2f + inset, top + inset),
            size = Size(w - inset * 2, t * 0.3f),
            cornerRadius = CornerRadius(t * 0.15f),
        )
    }
}
