package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.ramondantas.habitus.HabitusApplication
import kotlinx.coroutines.flow.first

enum class SingleHabitVariant {
    COMPACT_2X1,
    BAR_HEATMAP_4X1,
    CARD_HEATMAP_RESPONSIVE
}

abstract class BaseSingleHabitWidget(
    private val variant: SingleHabitVariant
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = when (variant) {
        SingleHabitVariant.COMPACT_2X1 -> SizeMode.Responsive(setOf(DpSize(120.dp, 56.dp)))
        SingleHabitVariant.BAR_HEATMAP_4X1 -> SizeMode.Exact
        SingleHabitVariant.CARD_HEATMAP_RESPONSIVE -> SizeMode.Exact
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HabitusApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = WidgetPrefs.load(context, appWidgetId)
        val settings = app.settingsRepository.settings.first()
        val palette = WidgetTheme.resolve(context, config.themeMode, settings.theme)
        val snapshot = WidgetDataLoader.loadSingleHabit(app, config.habitId)

        provideContent {
            if (snapshot == null) {
                WidgetEmptyState(context, palette, "Crie um hábito no Habitus")
            } else {
                SingleHabitContent(context, variant, snapshot, palette)
            }
        }
    }
}

@Composable
private fun SingleHabitContent(
    context: Context,
    variant: SingleHabitVariant,
    snapshot: WidgetHabitSnapshot,
    palette: WidgetPalette
) {
    val progress = snapshot.progress
    val size = LocalSize.current
    val statsText = formatHabitStats(snapshot)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(palette.cardBgArgb)))
            .clickable(actionStartActivity(WidgetLaunchIntents.openHabit(context, progress.habit.id)))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        when (variant) {
            SingleHabitVariant.COMPACT_2X1 -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progress.habit.name,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(Color(palette.textPrimaryArgb)),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = statsText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(Color(palette.textSecondaryArgb)),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    SegmentedHabitActionButton(
                        context = context,
                        progress = progress,
                        palette = palette,
                        sizeDp = 48.dp,
                        quitFraction = snapshot.quitFraction
                    )
                }
            }

            SingleHabitVariant.BAR_HEATMAP_4X1 -> {
                val density = context.resources.displayMetrics.density
                val btnSizeDp = (size.height.value - 20f).coerceIn(44f, 58f)
                val heatmapWidthDp = (size.width.value - 24f - btnSizeDp - 10f).coerceAtLeast(80f)
                val heatmapHeightDp = (size.height.value - 20f - 20f).coerceAtLeast(24f)
                val heatmapBitmap = renderHeatmapForWidget(
                    context = context,
                    widthDp = heatmapWidthDp,
                    heightDp = heatmapHeightDp,
                    rows = 4,
                    snapshot = snapshot,
                    palette = palette
                )
                val estTextWidthDp = (progress.habit.name.length * 7.5f + statsText.length * 7f).coerceAtLeast(80f)
                val barWidthDp = (heatmapWidthDp - estTextWidthDp - 16f).coerceAtLeast(48f)
                val progressBarBitmap = WidgetBitmapRenderer.renderHorizontalProgressBarBitmap(
                    widthPx = (barWidthDp * density).toInt(),
                    heightPx = (5f * density).toInt(),
                    fraction = if (progress.habit.trackingType == dev.ramondantas.habitus.domain.model.TrackingType.SINCE) {
                        snapshot.quitFraction
                    } else {
                        progress.fraction
                    },
                    activeColor = progress.habit.colorArgb.toInt(),
                    trackColor = palette.trackArgb
                )

                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = progress.habit.name,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.textPrimaryArgb)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(GlanceModifier.width(8.dp))
                            Image(
                                provider = ImageProvider(progressBarBitmap),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = GlanceModifier.defaultWeight().height(5.dp)
                            )
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                text = statsText,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.textSecondaryArgb)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Image(
                            provider = ImageProvider(heatmapBitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    SegmentedHabitActionButton(
                        context = context,
                        progress = progress,
                        palette = palette,
                        sizeDp = btnSizeDp.dp,
                        quitFraction = snapshot.quitFraction
                    )
                }
            }

            SingleHabitVariant.CARD_HEATMAP_RESPONSIVE -> {
                val heatmapWidthDp = (size.width.value - 24f).coerceAtLeast(80f)
                val heatmapHeightDp = (size.height.value - 20f - 46f - 6f).coerceAtLeast(48f)
                val heatmapBitmap = renderHeatmapForWidget(
                    context = context,
                    widthDp = heatmapWidthDp,
                    heightDp = heatmapHeightDp,
                    rows = 7,
                    snapshot = snapshot,
                    palette = palette
                )

                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = progress.habit.name,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.textPrimaryArgb)),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(GlanceModifier.height(1.dp))
                            Text(
                                text = statsText,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.textSecondaryArgb)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                        Spacer(GlanceModifier.width(8.dp))
                        SegmentedHabitActionButton(
                            context = context,
                            progress = progress,
                            palette = palette,
                            sizeDp = 44.dp,
                            quitFraction = snapshot.quitFraction
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Image(
                        provider = ImageProvider(heatmapBitmap),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

class CompactHabitWidget : BaseSingleHabitWidget(SingleHabitVariant.COMPACT_2X1)
class BarHeatmapHabitWidget : BaseSingleHabitWidget(SingleHabitVariant.BAR_HEATMAP_4X1)
class CardHeatmapHabitWidget : BaseSingleHabitWidget(SingleHabitVariant.CARD_HEATMAP_RESPONSIVE)

class CompactHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}

class BarHeatmapHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BarHeatmapHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}

class CardHeatmapHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CardHeatmapHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}
