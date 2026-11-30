package dev.ramondantas.habitus.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TaskListWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as HabitusApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = WidgetPrefs.load(context, appWidgetId)
        val settings = app.settingsRepository.settings.first()
        val palette = WidgetTheme.resolve(context, config.themeMode, settings.theme)
        val tasks = WidgetDataLoader.loadTasks(app, config)

        provideContent {
            TaskListContent(context, tasks, palette)
        }
    }
}

@Composable
private fun TaskListContent(
    context: Context,
    tasks: List<TaskItem>,
    palette: WidgetPalette
) {
    val todayEpoch = LocalDate.now().toEpochDay()
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM")
    val density = context.resources.displayMetrics.density

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(Color(palette.cardBgArgb)))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tarefas",
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask = false))),
                style = TextStyle(
                    color = ColorProvider(Color(palette.textPrimaryArgb)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(8.dp)
                    .background(ColorProvider(Color(palette.surfaceVariantArgb)))
                    .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask = true))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.textPrimaryArgb)),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(GlanceModifier.height(6.dp))

        if (tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask = true))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tudo em dia! Toque em + para criar",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.textSecondaryArgb)),
                        fontSize = 12.sp
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items = tasks, itemId = { it.id.hashCode().toLong() }) { task ->
                    val isOverdue = task.dueEpochDay != null && task.dueEpochDay < todayEpoch
                    val dueLabel = buildString {
                        task.dueEpochDay?.let { epoch ->
                            append(
                                when {
                                    epoch == todayEpoch -> "Hoje"
                                    epoch < todayEpoch -> "Atrasada · ${LocalDate.ofEpochDay(epoch).format(dateFormatter)}"
                                    else -> LocalDate.ofEpochDay(epoch).format(dateFormatter)
                                }
                            )
                        }
                        task.dueTimeMinutes?.let { mins ->
                            if (isNotEmpty()) append(" · ")
                            append("%02d:%02d".format(mins / 60, mins % 60))
                        }
                    }

                    val taskColorInt = task.colorArgb.toInt()
                    val badgeIconColor = if (Color(task.colorArgb).luminance() > 0.5f) {
                        0xFF0F172A.toInt()
                    } else {
                        0xFFFFFFFF.toInt()
                    }
                    val badgeBitmap = WidgetBitmapRenderer.renderTaskBadgeBitmap(
                        sizePx = (32f * density).toInt(),
                        bgColor = taskColorInt,
                        iconColor = badgeIconColor,
                        isRepeating = task.repeatType != TaskRepeatType.NONE,
                        cornerRadiusPx = 9f * density
                    )
                    val checkboxBitmap = WidgetBitmapRenderer.renderTaskCheckboxBitmap(
                        sizePx = (30f * density).toInt(),
                        borderColor = taskColorInt,
                        fillColor = palette.surfaceVariantArgb,
                        cornerRadiusPx = 9f * density
                    )

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(badgeBitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier
                                .size(32.dp)
                                .cornerRadius(9.dp)
                                .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask = false)))
                        )
                        Spacer(GlanceModifier.width(10.dp))
                        Column(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(actionStartActivity(WidgetLaunchIntents.openTasks(context, openNewTask = false)))
                        ) {
                            Text(
                                text = task.title,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(palette.textPrimaryArgb)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (dueLabel.isNotEmpty()) {
                                Text(
                                    text = dueLabel,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(
                                            if (isOverdue) Color(0xFFFB7185) else Color(palette.textSecondaryArgb)
                                        ),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                        Spacer(GlanceModifier.width(8.dp))
                        Image(
                            provider = ImageProvider(checkboxBitmap),
                            contentDescription = task.title,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier
                                .size(30.dp)
                                .cornerRadius(9.dp)
                                .clickable(
                                    actionRunCallback<ToggleTaskWidgetAction>(
                                        actionParametersOf(WidgetActionParams.TaskId to task.id)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

class TaskListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskListWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}
