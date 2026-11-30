package dev.ramondantas.habitus.widgets

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.TrackingType

@Composable
fun SegmentedHabitActionButton(
    context: Context,
    progress: HabitDayProgress,
    palette: WidgetPalette,
    sizeDp: Dp,
    quitFraction: Float = 0f
) {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp.value * density).toInt().coerceAtLeast(32)
    val habitColor = progress.habit.colorArgb.toInt()
    val isQuit = progress.habit.trackingType == TrackingType.SINCE
    val segments = if (isQuit) 1 else (progress.targetAmount / progress.habit.incrementStep.coerceAtLeast(1)).coerceIn(1, 12)
    val fraction = if (isQuit) quitFraction else progress.fraction
    val symbol = when {
        isQuit -> WidgetButtonSymbol.RESET
        progress.isCompleted -> WidgetButtonSymbol.CHECK
        else -> WidgetButtonSymbol.PLUS
    }

    val bitmap = WidgetBitmapRenderer.renderSegmentedButtonBitmap(
        sizePx = sizePx,
        fraction = fraction,
        segments = segments,
        activeColor = habitColor,
        trackColor = palette.trackArgb,
        fillColor = palette.surfaceVariantArgb,
        iconColor = if (progress.isCompleted && !isQuit) habitColor else palette.textPrimaryArgb,
        cornerRadiusPx = 12f * density,
        strokeWidthPx = 2.8f * density,
        gapWidthPx = 4.5f * density,
        symbol = symbol
    )

    val clickAction = if (isQuit) {
        actionStartActivity(WidgetLaunchIntents.openHabit(context, progress.habit.id))
    } else {
        actionRunCallback<LogHabitWidgetAction>(
            actionParametersOf(
                WidgetActionParams.HabitId to progress.habit.id,
                WidgetActionParams.IncrementStep to progress.habit.incrementStep
            )
        )
    }

    Image(
        provider = ImageProvider(bitmap),
        contentDescription = progress.habit.name,
        contentScale = ContentScale.Fit,
        modifier = GlanceModifier
            .size(sizeDp)
            .cornerRadius(12.dp)
            .clickable(clickAction)
    )
}

@Composable
fun WidgetEmptyState(
    context: Context,
    palette: WidgetPalette,
    message: String,
    openNewTask: Boolean = false
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(palette.cardBgArgb)))
            .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask)))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = TextStyle(
                color = ColorProvider(Color(palette.textSecondaryArgb)),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

fun formatHabitStats(snapshot: WidgetHabitSnapshot): String {
    val progress = snapshot.progress
    if (progress.habit.trackingType == TrackingType.SINCE) {
        return snapshot.quitElapsedLabel ?: "0m"
    }
    val base = "${progress.loggedAmount}/${progress.targetAmount}"
    return if (progress.activeStreak > 0) "$base · 🔥${progress.activeStreak}" else base
}

fun renderHeatmapForWidget(
    context: Context,
    widthDp: Float,
    heightDp: Float,
    rows: Int,
    snapshot: WidgetHabitSnapshot,
    palette: WidgetPalette
): Bitmap {
    val density = context.resources.displayMetrics.density
    val widthPx = (widthDp * density).toInt().coerceAtLeast(48)
    val heightPx = (heightDp * density).toInt().coerceAtLeast(24)
    return WidgetBitmapRenderer.renderHeatmapBitmap(
        widthPx = widthPx,
        heightPx = heightPx,
        rows = rows,
        intensitiesByEpochDay = snapshot.intensitiesByEpochDay,
        today = snapshot.progress.selectedDate,
        activeColor = snapshot.progress.habit.colorArgb.toInt(),
        emptyColor = palette.heatmapEmptyArgb,
        cellCornerRadiusPx = 3.5f * density,
        gapPx = 3f * density
    )
}
