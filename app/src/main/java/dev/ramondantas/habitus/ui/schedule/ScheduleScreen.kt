package dev.ramondantas.habitus.ui.schedule

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.ReminderSchedule
import dev.ramondantas.habitus.domain.model.ReminderScheduleCalculator
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

private const val START_HOUR = 0
private const val END_HOUR = 23
private val HOUR_HEIGHT = 56.dp
private val TIME_GUTTER_WIDTH = 52.dp

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier,
    startDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY
) {
    val strings = LocalHabitusStrings.current
    val weekOffset by viewModel.weekOffset.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }
    val weekStart = remember(weekOffset, today, startDayOfWeek) {
        today.plusWeeks(weekOffset.toLong())
            .with(TemporalAdjusters.previousOrSame(startDayOfWeek))
    }
    val weekDates = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }
    val blocksByDay = remember(schedules, weekStart) {
        ReminderScheduleCalculator.blocksForWeek(schedules, weekStart)
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ReminderSchedule?>(null) }
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSchedule = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.addReminderBlock)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            WeekNavigationHeader(
                weekStart = weekStart,
                onPreviousWeek = viewModel::previousWeek,
                onToday = viewModel::goToToday,
                onNextWeek = viewModel::nextWeek
            )

            DayColumnHeaders(
                weekDates = weekDates,
                today = today
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            HourlyWeekGrid(
                weekDates = weekDates,
                blocksByDay = blocksByDay,
                onBlockClick = { schedule ->
                    editingSchedule = schedule
                    showEditor = true
                }
            )
        }
    }

    if (showEditor) {
        ReminderEditorDialog(
            initial = editingSchedule,
            habits = habits,
            tasks = tasks,
            onDismiss = { showEditor = false },
            onSave = { schedule ->
                if (
                    schedule.enabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.saveSchedule(schedule)
                showEditor = false
            },
            onDelete = editingSchedule?.let { existing ->
                {
                    viewModel.deleteSchedule(existing.id)
                    showEditor = false
                }
            }
        )
    }
}

@Composable
private fun WeekNavigationHeader(
    weekStart: LocalDate,
    onPreviousWeek: () -> Unit,
    onToday: () -> Unit,
    onNextWeek: () -> Unit
) {
    val strings = LocalHabitusStrings.current
    val formatter = remember(strings.shortDatePattern, strings.locale) {
        DateTimeFormatter.ofPattern(strings.shortDatePattern, strings.locale)
    }
    val weekEnd = weekStart.plusDays(6)
    val rangeLabel = "${weekStart.format(formatter)} – ${weekEnd.format(formatter)}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = rangeLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousWeek) {
                Icon(Icons.Default.ChevronLeft, contentDescription = strings.previousWeek)
            }
            TextButton(onClick = onToday) {
                Text(strings.today)
            }
            IconButton(onClick = onNextWeek) {
                Icon(Icons.Default.ChevronRight, contentDescription = strings.nextWeek)
            }
        }
    }
}

@Composable
private fun DayColumnHeaders(
    weekDates: List<LocalDate>,
    today: LocalDate
) {
    val strings = LocalHabitusStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(TIME_GUTTER_WIDTH))
        weekDates.forEach { date ->
            val isToday = date == today
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, strings.locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    }
                )
            }
        }
    }
}

@Composable
private fun HourlyWeekGrid(
    weekDates: List<LocalDate>,
    blocksByDay: Map<LocalDate, List<ReminderSchedule>>,
    onBlockClick: (ReminderSchedule) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val totalHours = END_HOUR - START_HOUR + 1
    val gridHeight = HOUR_HEIGHT * totalHours
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Left hour labels gutter
        Column(modifier = Modifier.width(TIME_GUTTER_WIDTH)) {
            for (hour in START_HOUR..END_HOUR) {
                Box(
                    modifier = Modifier
                        .height(HOUR_HEIGHT)
                        .fillMaxWidth()
                        .padding(end = 6.dp, top = 2.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Text(
                        text = formatHourLabel(hour, strings.use24HourTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        // 7-day time-block columns
        Box(
            modifier = Modifier
                .weight(1f)
                .height(gridHeight)
        ) {
            // Horizontal hour grid lines
            Column(modifier = Modifier.fillMaxSize()) {
                for (hour in START_HOUR..END_HOUR) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HOUR_HEIGHT)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    }
                }
            }

            // Day columns with scheduled time blocks
            Row(modifier = Modifier.fillMaxSize()) {
                weekDates.forEach { date ->
                    val daySchedules = blocksByDay[date].orEmpty()
                        .filter { it.hour in START_HOUR..END_HOUR }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                            )
                    ) {
                        daySchedules.forEach { schedule ->
                            val topOffsetDp =
                                ((schedule.hour - START_HOUR) + schedule.minute / 60f) * HOUR_HEIGHT.value
                            val blockHeightDp =
                                (schedule.durationMinutes / 60f * HOUR_HEIGHT.value).coerceAtLeast(24f)

                            ScheduleTimeBlock(
                                schedule = schedule,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .offset(y = topOffsetDp.dp)
                                    .height(blockHeightDp.dp),
                                onClick = { onBlockClick(schedule) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTimeBlock(
    schedule: ReminderSchedule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val blockColor = Color(schedule.colorArgb)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        color = blockColor.copy(alpha = 0.88f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (schedule.enabled) {
                    Icons.Default.Notifications
                } else {
                    Icons.Default.NotificationsOff
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(11.dp)
                    .padding(top = 1.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = schedule.title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReminderEditorDialog(
    initial: ReminderSchedule?,
    habits: List<Habit>,
    tasks: List<TaskItem>,
    onDismiss: () -> Unit,
    onSave: (ReminderSchedule) -> Unit,
    onDelete: (() -> Unit)?
) {
    val strings = LocalHabitusStrings.current
    var isHabit by remember(initial) { mutableStateOf(initial?.isHabit ?: habits.isNotEmpty()) }
    var selectedTargetId by remember(initial) {
        mutableStateOf(
            initial?.targetId
                ?: if (habits.isNotEmpty()) habits.first().id else tasks.firstOrNull()?.id.orEmpty()
        )
    }
    var hour by remember(initial) { mutableIntStateOf(initial?.hour ?: 9) }
    var minute by remember(initial) { mutableIntStateOf(initial?.minute ?: 0) }
    var durationMinutes by remember(initial) { mutableIntStateOf(initial?.durationMinutes ?: 30) }
    var selectedDays by remember(initial) {
        mutableStateOf(initial?.daysOfWeek ?: DayOfWeek.entries.toSet())
    }
    var enabled by remember(initial) { mutableStateOf(initial?.enabled ?: true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedHabit = habits.find { it.id == selectedTargetId }
    val selectedTask = tasks.find { it.id == selectedTargetId }
    val resolvedTitle = if (isHabit) {
        selectedHabit?.name ?: initial?.title.orEmpty()
    } else {
        selectedTask?.title ?: initial?.title.orEmpty()
    }
    val resolvedColor = if (isHabit) {
        selectedHabit?.colorArgb ?: initial?.colorArgb ?: 0xFF38BDF8
    } else {
        selectedTask?.colorArgb ?: initial?.colorArgb ?: 0xFF2DD4BF
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) strings.newReminderBlock else strings.editReminderBlock)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Habit vs Task toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isHabit,
                        onClick = {
                            isHabit = true
                            selectedTargetId = habits.firstOrNull()?.id.orEmpty()
                        },
                        label = { Text(strings.habitSingular) }
                    )
                    FilterChip(
                        selected = !isHabit,
                        onClick = {
                            isHabit = false
                            selectedTargetId = tasks.firstOrNull()?.id.orEmpty()
                        },
                        label = { Text(strings.taskSingular) }
                    )
                }

                // Target selector chips
                val targets = if (isHabit) {
                    habits.map { it.id to it.name }
                } else {
                    tasks.map { it.id to it.title }
                }
                if (targets.isEmpty()) {
                    Text(
                        text = if (isHabit) strings.createHabitFirst else strings.createTaskFirst,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targets.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedTargetId == id,
                                onClick = { selectedTargetId = id },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                // Time stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.timeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("-") }
                        Text(
                            text = "%02d:%02d".format(hour, minute),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
                    }
                }

                // Minute presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        FilterChip(
                            selected = minute == m,
                            onClick = { minute = m },
                            label = { Text(":%02d".format(m)) }
                        )
                    }
                }

                // Duration presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }

                // Days of week selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val orderedDays = listOf(
                        DayOfWeek.SUNDAY,
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SATURDAY
                    )
                    orderedDays.forEach { day ->
                        val active = day in selectedDays
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    selectedDays = if (active) selectedDays - day else selectedDays + day
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.getDisplayName(TextStyle.NARROW, strings.locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                // Enabled switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.reminderEnabled, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedTargetId.isNotBlank() && resolvedTitle.isNotBlank() && selectedDays.isNotEmpty(),
                onClick = {
                    val schedule = (initial ?: ReminderSchedule(
                        targetId = selectedTargetId,
                        isHabit = isHabit,
                        title = resolvedTitle,
                        colorArgb = resolvedColor,
                        hour = hour,
                        minute = minute
                    )).copy(
                        targetId = selectedTargetId,
                        isHabit = isHabit,
                        title = resolvedTitle,
                        colorArgb = resolvedColor,
                        hour = hour,
                        minute = minute,
                        durationMinutes = durationMinutes,
                        daysOfWeek = selectedDays,
                        enabled = enabled
                    )
                    onSave(schedule)
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text(strings.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.confirmDeleteReminderTitle) },
            text = { Text(strings.confirmDeleteReminderMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun formatHourLabel(hour: Int, use24HourTime: Boolean): String = if (use24HourTime) {
    "%02d:00".format(hour)
} else {
    when {
        hour == 0 -> "12 AM"
        hour < 12 -> "$hour AM"
        hour == 12 -> "12 PM"
        else -> "${hour - 12} PM"
    }
}
