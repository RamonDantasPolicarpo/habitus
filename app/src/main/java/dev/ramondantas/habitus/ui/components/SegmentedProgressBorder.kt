package dev.ramondantas.habitus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a rounded-square perimeter divided into [segments] equal rounded-cap arcs,
 * filling [fraction] smoothly in [activeColor] over [trackColor], starting at top-center
 * and progressing clockwise.
 */
@Composable
fun SegmentedProgressBorder(
    fraction: Float,
    segments: Int,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    strokeWidth: Dp = 3.dp,
    gapWidth: Dp = 5.dp
) {
    val perimeterPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val left = inset
        val top = inset
        val right = (size.width - inset).coerceAtLeast(left + 1f)
        val bottom = (size.height - inset).coerceAtLeast(top + 1f)
        val maxRadius = minOf(right - left, bottom - top) / 2f
        val r = cornerRadius.toPx().coerceIn(0f, maxRadius)
        val midX = (left + right) / 2f

        perimeterPath.reset()
        perimeterPath.moveTo(midX, top)
        perimeterPath.lineTo(right - r, top)
        if (r > 0f) {
            perimeterPath.arcTo(
                rect = Rect(right - 2f * r, top, right, top + 2f * r),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        perimeterPath.lineTo(right, bottom - r)
        if (r > 0f) {
            perimeterPath.arcTo(
                rect = Rect(right - 2f * r, bottom - 2f * r, right, bottom),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        perimeterPath.lineTo(left + r, bottom)
        if (r > 0f) {
            perimeterPath.arcTo(
                rect = Rect(left, bottom - 2f * r, left + 2f * r, bottom),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        perimeterPath.lineTo(left, top + r)
        if (r > 0f) {
            perimeterPath.arcTo(
                rect = Rect(left, top, left + 2f * r, top + 2f * r),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
        }
        perimeterPath.close()

        pathMeasure.setPath(perimeterPath, forceClosed = true)
        val totalLength = pathMeasure.length
        if (totalLength <= 0f) return@Canvas

        val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
        val clampedFraction = fraction.coerceIn(0f, 1f)
        val count = segments.coerceIn(1, 12)

        if (count == 1) {
            drawPath(path = perimeterPath, color = trackColor, style = strokeStyle)
            if (clampedFraction > 0f) {
                segmentPath.reset()
                pathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = totalLength * clampedFraction,
                    destination = segmentPath,
                    startWithMoveTo = true
                )
                drawPath(path = segmentPath, color = activeColor, style = strokeStyle)
            }
            return@Canvas
        }

        val slotLength = totalLength / count
        val gapPx = gapWidth.toPx().coerceAtMost(slotLength * 0.45f)
        val halfGap = gapPx / 2f
        val segLength = (slotLength - gapPx).coerceAtLeast(1f)
        val progressUnits = clampedFraction * count

        for (i in 0 until count) {
            val segStart = i * slotLength + halfGap
            val segEnd = segStart + segLength

            segmentPath.reset()
            pathMeasure.getSegment(
                startDistance = segStart,
                stopDistance = segEnd,
                destination = segmentPath,
                startWithMoveTo = true
            )
            drawPath(path = segmentPath, color = trackColor, style = strokeStyle)

            val segFill = (progressUnits - i).coerceIn(0f, 1f)
            if (segFill > 0f) {
                segmentPath.reset()
                pathMeasure.getSegment(
                    startDistance = segStart,
                    stopDistance = segStart + segLength * segFill,
                    destination = segmentPath,
                    startWithMoveTo = true
                )
                drawPath(path = segmentPath, color = activeColor, style = strokeStyle)
            }
        }
    }
}
