package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import dev.ramondantas.habitus.domain.model.TrackingType
import kotlinx.coroutines.flow.first

class HabitListWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HabitusApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = WidgetPrefs.load(context, appWidgetId)
        val settings = app.settingsRepository.settings.first()
        val palette = WidgetTheme.resolve(context, config.themeMode, settings.theme)
        val habits = WidgetDataLoader.loadHabitListWithHeatmaps(app, config)

        provideContent {
            if (habits.isEmpty()) {
                WidgetEmptyState(context, palette, "Nenhum hábito para hoje")
            } else {
                HabitListContent(context, habits, palette)
            }
        }
    }
}

@Composable
private fun HabitListContent(
    context: Context,
    habits: List<WidgetHabitSnapshot>,
    palette: WidgetPalette
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(palette.cardBgArgb)))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
            items(items = habits, itemId = { it.progress.habit.id.hashCode().toLong() }) { snapshot ->
                val item = snapshot.progress
                val isDone = item.isCompleted
                val textAlpha = if (isDone) 0.55f else 1f
                val primaryColor = Color(palette.textPrimaryArgb).copy(alpha = textAlpha)
                val secondaryColor = Color(palette.textSecondaryArgb).copy(alpha = textAlpha)
                val accentColor = Color(item.habit.colorArgb.toInt()).copy(alpha = if (isDone) 0.55f else 1f)
                val subLabel = if (item.habit.trackingType == TrackingType.SINCE) {
                    "Quit"
                } else {
                    val base = "${item.loggedAmount}/${item.targetAmount}"
                    if (item.activeStreak > 0) "$base · 🔥${item.activeStreak}" else base
                }

                val miniHeatmapBitmap = if (item.habit.trackingType != TrackingType.SINCE) {
                    renderHeatmapForWidget(
                        context = context,
                        widthDp = 82f,
                        heightDp = 24f,
                        rows = 2,
                        snapshot = snapshot,
                        palette = palette
                    )
                } else null

                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(10.dp)
                        .clickable(actionStartActivity(WidgetLaunchIntents.openHabit(context, item.habit.id)))
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(4.dp)
                            .height(30.dp)
                            .cornerRadius(2.dp)
                            .background(ColorProvider(accentColor))
                    ) {}
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = item.habit.name,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(primaryColor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = subLabel,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(secondaryColor),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    if (miniHeatmapBitmap != null) {
                        Spacer(GlanceModifier.width(8.dp))
                        Image(
                            provider = ImageProvider(miniHeatmapBitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.width(82.dp).height(24.dp)
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    SegmentedHabitActionButton(
                        context = context,
                        progress = item,
                        palette = palette,
                        sizeDp = 38.dp
                    )
                }
            }
        }
    }
}

class HabitListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitListWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}
