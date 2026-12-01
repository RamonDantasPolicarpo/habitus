package dev.ramondantas.habitus.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import java.time.LocalDate
import kotlin.math.floor

enum class WidgetButtonSymbol {
    PLUS,
    CHECK,
    RESET
}

object WidgetBitmapRenderer {

    /**
     * Renders a rounded-square action button with the exact [SegmentedProgressBorder] geometry
     * used inside the Habitus app.
     */
    fun renderSegmentedButtonBitmap(
        sizePx: Int,
        fraction: Float,
        segments: Int,
        activeColor: Int,
        trackColor: Int,
        fillColor: Int,
        iconColor: Int,
        cornerRadiusPx: Float,
        strokeWidthPx: Float,
        gapWidthPx: Float,
        symbol: WidgetButtonSymbol
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Inner rounded-square fill
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
        }
        val bgRect = RectF(0f, 0f, safeSize.toFloat(), safeSize.toFloat())
        canvas.drawRoundRect(bgRect, cornerRadiusPx, cornerRadiusPx, bgPaint)

        // Perimeter path matching SegmentedProgressBorder.kt (top-center clockwise)
        val inset = strokeWidthPx / 2f
        val left = inset
        val top = inset
        val right = (safeSize - inset).coerceAtLeast(left + 1f)
        val bottom = (safeSize - inset).coerceAtLeast(top + 1f)
        val maxR = minOf(right - left, bottom - top) / 2f
        val r = cornerRadiusPx.coerceIn(0f, maxR)
        val midX = (left + right) / 2f

        val perimeterPath = Path().apply {
            moveTo(midX, top)
            lineTo(right - r, top)
            if (r > 0f) {
                arcTo(RectF(right - 2f * r, top, right, top + 2f * r), -90f, 90f, false)
            }
            lineTo(right, bottom - r)
            if (r > 0f) {
                arcTo(RectF(right - 2f * r, bottom - 2f * r, right, bottom), 0f, 90f, false)
            }
            lineTo(left + r, bottom)
            if (r > 0f) {
                arcTo(RectF(left, bottom - 2f * r, left + 2f * r, bottom), 90f, 90f, false)
            }
            lineTo(left, top + r)
            if (r > 0f) {
                arcTo(RectF(left, top, left + 2f * r, top + 2f * r), 180f, 90f, false)
            }
            close()
        }

        val pathMeasure = PathMeasure(perimeterPath, true)
        val totalLength = pathMeasure.length
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val clampedFraction = fraction.coerceIn(0f, 1f)
        val count = segments.coerceIn(1, 12)
        val segmentPath = Path()

        if (totalLength > 0f) {
            if (count == 1) {
                strokePaint.color = trackColor
                canvas.drawPath(perimeterPath, strokePaint)
                if (clampedFraction > 0f) {
                    segmentPath.reset()
                    pathMeasure.getSegment(0f, totalLength * clampedFraction, segmentPath, true)
                    strokePaint.color = activeColor
                    canvas.drawPath(segmentPath, strokePaint)
                }
            } else {
                val slotLength = totalLength / count
                val gap = gapWidthPx.coerceAtMost(slotLength * 0.45f)
                val halfGap = gap / 2f
                val segLength = (slotLength - gap).coerceAtLeast(1f)
                val progressUnits = clampedFraction * count

                for (i in 0 until count) {
                    val segStart = i * slotLength + halfGap
                    val segEnd = segStart + segLength

                    segmentPath.reset()
                    pathMeasure.getSegment(segStart, segEnd, segmentPath, true)
                    strokePaint.color = trackColor
                    canvas.drawPath(segmentPath, strokePaint)

                    val segFill = (progressUnits - i).coerceIn(0f, 1f)
                    if (segFill > 0f) {
                        segmentPath.reset()
                        pathMeasure.getSegment(segStart, segStart + segLength * segFill, segmentPath, true)
                        strokePaint.color = activeColor
                        canvas.drawPath(segmentPath, strokePaint)
                    }
                }
            }
        }

        // Center symbol (+, ✓, or ↻)
        val cx = safeSize / 2f
        val cy = safeSize / 2f
        val iconStroke = (safeSize * 0.08f).coerceIn(3f, 8f)
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = iconStroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = iconColor
        }
        val arm = safeSize * 0.17f

        when (symbol) {
            WidgetButtonSymbol.PLUS -> {
                canvas.drawLine(cx - arm, cy, cx + arm, cy, iconPaint)
                canvas.drawLine(cx, cy - arm, cx, cy + arm, iconPaint)
            }
            WidgetButtonSymbol.CHECK -> {
                val checkPath = Path().apply {
                    moveTo(cx - arm * 0.9f, cy + arm * 0.05f)
                    lineTo(cx - arm * 0.2f, cy + arm * 0.75f)
                    lineTo(cx + arm * 1.0f, cy - arm * 0.65f)
                }
                canvas.drawPath(checkPath, iconPaint)
            }
            WidgetButtonSymbol.RESET -> {
                val rArc = arm * 0.95f
                val arcRect = RectF(cx - rArc, cy - rArc, cx + rArc, cy + rArc)
                canvas.drawArc(arcRect, -45f, 270f, false, iconPaint)
                val tipX = cx + rArc * 0.7f
                val tipY = cy - rArc * 0.7f
                canvas.drawLine(tipX, tipY, tipX - arm * 0.5f, tipY, iconPaint)
                canvas.drawLine(tipX, tipY, tipX, tipY + arm * 0.5f, iconPaint)
            }
        }

        return bitmap
    }

    /**
     * Renders a crisp activity heatmap filling [widthPx] x [heightPx] with square rounded cells.
     * Today is placed at the rightmost column, bottom-most cell.
     */
    fun renderHeatmapBitmap(
        widthPx: Int,
        heightPx: Int,
        rows: Int,
        intensitiesByEpochDay: Map<Long, Float>,
        today: LocalDate,
        activeColor: Int,
        emptyColor: Int,
        gapPx: Float
    ): Bitmap {
        val safeW = widthPx.coerceAtLeast(32)
        val safeH = heightPx.coerceAtLeast(24)
        val safeRows = rows.coerceIn(1, 7)

        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Keep cells strictly square so they never stretch into ovals/circles
        val cellSize = ((safeH - gapPx * (safeRows - 1)) / safeRows.toFloat()).coerceAtLeast(6f)
        val cols = floor((safeW + gapPx) / (cellSize + gapPx)).toInt().coerceAtLeast(1)
        val gridWidth = cols * cellSize + (cols - 1) * gapPx
        val gridHeight = safeRows * cellSize + (safeRows - 1) * gapPx
        val offsetX = ((safeW - gridWidth) / 2f).coerceAtLeast(0f)
        val offsetY = ((safeH - gridHeight) / 2f).coerceAtLeast(0f)
        val cornerRadius = (cellSize * 0.24f).coerceAtLeast(2f)

        val totalCells = cols * safeRows
        val todayEpoch = today.toEpochDay()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val rect = RectF()

        for (col in 0 until cols) {
            for (row in 0 until safeRows) {
                val indexFromStart = col * safeRows + row
                val daysAgo = (totalCells - 1) - indexFromStart
                val epochDay = todayEpoch - daysAgo
                val intensity = (intensitiesByEpochDay[epochDay] ?: 0f).coerceIn(0f, 1f)

                paint.color = when {
                    intensity <= 0f -> emptyColor
                    intensity < 0.35f -> ColorUtils.blendARGB(emptyColor, activeColor, 0.38f)
                    intensity < 0.7f -> ColorUtils.blendARGB(emptyColor, activeColor, 0.65f)
                    intensity < 1f -> ColorUtils.blendARGB(emptyColor, activeColor, 0.85f)
                    else -> activeColor
                }

                val left = offsetX + col * (cellSize + gapPx)
                val top = offsetY + row * (cellSize + gapPx)
                rect.set(left, top, left + cellSize, top + cellSize)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
            }
        }

        return bitmap
    }

    /**
     * Renders a rounded-square Task badge (matching TasksSection in the app) or checkbox outline.
     */
    fun renderTaskBadgeBitmap(
        sizePx: Int,
        bgColor: Int,
        iconColor: Int,
        isRepeating: Boolean,
        cornerRadiusPx: Float
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = bgColor
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, safeSize.toFloat(), safeSize.toFloat()),
            cornerRadiusPx,
            cornerRadiusPx,
            bgPaint
        )

        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (safeSize * 0.09f).coerceIn(2.5f, 5f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = iconColor
        }
        val cx = safeSize / 2f
        val cy = safeSize / 2f
        val r = safeSize * 0.24f

        if (isRepeating) {
            // Two clean opposing arcs with arrowheads (matching Repeat icon)
            val arcRect = RectF(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(arcRect, -155f, 130f, false, iconPaint)
            canvas.drawArc(arcRect, 25f, 130f, false, iconPaint)
            val topRightX = cx + r * 0.88f
            val topRightY = cy - r * 0.42f
            canvas.drawLine(topRightX, topRightY, topRightX - r * 0.42f, topRightY - r * 0.1f, iconPaint)
            canvas.drawLine(topRightX, topRightY, topRightX + r * 0.08f, topRightY - r * 0.45f, iconPaint)
            val botLeftX = cx - r * 0.88f
            val botLeftY = cy + r * 0.42f
            canvas.drawLine(botLeftX, botLeftY, botLeftX + r * 0.42f, botLeftY + r * 0.1f, iconPaint)
            canvas.drawLine(botLeftX, botLeftY, botLeftX - r * 0.08f, botLeftY + r * 0.45f, iconPaint)
        } else {
            val path = Path().apply {
                moveTo(cx - r * 0.85f, cy + r * 0.05f)
                lineTo(cx - r * 0.2f, cy + r * 0.7f)
                lineTo(cx + r * 0.9f, cy - r * 0.6f)
            }
            canvas.drawPath(path, iconPaint)
        }
        return bitmap
    }

    fun renderTaskCheckboxBitmap(
        sizePx: Int,
        borderColor: Int,
        fillColor: Int
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = (safeSize * 0.08f).coerceIn(2.5f, 4.5f)
        val cx = safeSize / 2f
        val cy = safeSize / 2f
        val radius = (safeSize / 2f) - stroke

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = borderColor
        }
        canvas.drawCircle(cx, cy, radius, strokePaint)
        return bitmap
    }

    fun renderHorizontalProgressBarBitmap(
        widthPx: Int,
        heightPx: Int,
        fraction: Float,
        activeColor: Int,
        trackColor: Int
    ): Bitmap {
        val safeW = widthPx.coerceAtLeast(24)
        val safeH = heightPx.coerceAtLeast(6)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val r = safeH / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(RectF(0f, 0f, safeW.toFloat(), safeH.toFloat()), r, r, trackPaint)

        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val fillW = (safeW * clamped).coerceAtLeast(safeH.toFloat())
            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = activeColor
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillW, safeH.toFloat()), r, r, activePaint)
        }
        return bitmap
    }
}
