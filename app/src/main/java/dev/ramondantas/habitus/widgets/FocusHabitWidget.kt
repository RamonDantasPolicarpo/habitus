package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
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

class FocusHabitWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(DpSize(120.dp, 56.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HabitusApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = WidgetPrefs.load(context, appWidgetId)
        val settings = app.settingsRepository.settings.first()
        val palette = WidgetTheme.resolve(context, config.themeMode, settings.theme)
        val focus = WidgetDataLoader.loadFocusHabit(app)

        provideContent {
            FocusHabitContent(context, focus, palette)
        }
    }
}

@Composable
private fun FocusHabitContent(
    context: Context,
    focus: WidgetFocusSnapshot,
    palette: WidgetPalette
) {
    val next = focus.nextPending

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(palette.cardBgArgb)))
            .clickable(
                actionStartActivity(
                    WidgetLaunchIntents.openHabit(context, next?.habit?.id)
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (next == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hoje · ${focus.completedCount}/${focus.totalCount}",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.textSecondaryArgb)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = if (focus.totalCount == 0) "Sem hábitos hoje" else "Tudo concluído ✓",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(palette.textPrimaryArgb)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val density = context.resources.displayMetrics.density
                val barBitmap = WidgetBitmapRenderer.renderHorizontalProgressBarBitmap(
                    widthPx = (80f * density).toInt(),
                    heightPx = (4f * density).toInt(),
                    fraction = next.fraction,
                    activeColor = next.habit.colorArgb.toInt(),
                    trackColor = palette.trackArgb
                )
                Column(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hoje · ${focus.completedCount}/${focus.totalCount}",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(palette.textSecondaryArgb)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = next.habit.name,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(palette.textPrimaryArgb)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(3.dp))
                    androidx.glance.Image(
                        provider = androidx.glance.ImageProvider(barBitmap),
                        contentDescription = null,
                        contentScale = androidx.glance.layout.ContentScale.FillBounds,
                        modifier = GlanceModifier.fillMaxWidth().height(4.dp)
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${next.loggedAmount}/${next.targetAmount}",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(Color(palette.textSecondaryArgb)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                SegmentedHabitActionButton(
                    context = context,
                    progress = next,
                    palette = palette,
                    sizeDp = 46.dp
                )
            }
        }
    }
}

class FocusHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}
