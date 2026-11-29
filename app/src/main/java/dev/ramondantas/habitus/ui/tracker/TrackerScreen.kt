package dev.ramondantas.habitus.ui.tracker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ramondantas.habitus.data.repository.CustomViewRepository
import dev.ramondantas.habitus.domain.model.BuiltInView
import dev.ramondantas.habitus.domain.model.CustomView
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TrackingType
import dev.ramondantas.habitus.domain.model.ViewCompletionMode
import dev.ramondantas.habitus.domain.model.ViewTransform
import dev.ramondantas.habitus.ui.tasks.TaskEditorDialog
import dev.ramondantas.habitus.ui.tasks.TasksSection
import dev.ramondantas.habitus.ui.tasks.TasksViewModel
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.views.ViewSwitcherDialog
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun TrackerScreen(
    viewModel: TrackerViewModel,
    tasksViewModel: TasksViewModel,
    customViewRepository: CustomViewRepository,
    onOpenReports: () -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val dayTasks by tasksViewModel.tasksForSelectedDate.collectAsStateWithLifecycle()
    val allTasks by tasksViewModel.allTasks.collectAsStateWithLifecycle()
    val customViews by customViewRepository.observeViews().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedDate) {
        tasksViewModel.selectDate(selectedDate)
    }

    var editorHabit by remember { mutableStateOf<Habit?>(null) }
    var selectedHabitId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showViewSwitcher by remember { mutableStateOf(false) }
    var activeBuiltInView by remember { mutableStateOf(BuiltInView.TODAY) }
    var activeCustomView by remember { mutableStateOf<CustomView?>(null) }
    var activeCompletionMode by remember { mutableStateOf(ViewCompletionMode.ORDERED) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    val showAllTasks = activeCustomView == null && activeBuiltInView == BuiltInView.ALL_TASKS
    val showAllHabitsOnly = activeCustomView == null && activeBuiltInView == BuiltInView.ALL_HABITS

    val strings = LocalHabitusStrings.current
    val today = LocalDate.now()
    val headerTitle = when {
        activeCustomView != null -> activeCustomView!!.name
        activeBuiltInView == BuiltInView.ALL_TASKS -> "All Tasks"
        activeBuiltInView == BuiltInView.ALL_HABITS -> "All Habits"
        selectedDate == today -> strings.today
        else -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }

    val availableTags = remember(habits) {
        habits.flatMap { it.habit.tags }.toSet()
    }
    val tagsByHabitId = remember(habits) {
        habits.associate { it.habit.id to it.habit.tags }
    }
    val effectiveMode = activeCustomView?.completionMode ?: activeCompletionMode
    val displayedHabits = remember(habits, activeCustomView, effectiveMode) {
        ViewTransform.applyToHabits(
            items = habits,
            tagsByHabitId = tagsByHabitId,
            activeTags = activeCustomView?.filterTags ?: emptySet(),
            completionMode = effectiveMode
        )
    }
    val rawTasks = if (showAllTasks) allTasks else dayTasks
    val displayedTasks = remember(rawTasks, effectiveMode) {
        ViewTransform.applyToTasks(rawTasks, effectiveMode)
    }

    val selectedHabitProgress = selectedHabitId?.let { id ->
        habits.find { it.habit.id == id }
    }
    if (selectedHabitProgress != null) {
        val habitEntries by viewModel.observeEntriesForHabit(selectedHabitProgress.habit.id)
            .collectAsStateWithLifecycle(initialValue = emptyList())
        HabitDetailScreen(
            progress = selectedHabitProgress,
            selectedDate = selectedDate,
            entries = habitEntries,
            onSelectDate = viewModel::selectDate,
            onBack = { selectedHabitId = null },
            onIncrement = { viewModel.incrementHabit(selectedHabitProgress.habit) },
            onDecrement = { viewModel.decrementHabit(selectedHabitProgress.habit) },
            onInsertAmount = { amount -> viewModel.logCustomAmount(selectedHabitProgress.habit, amount) },
            onEditHabit = { editorHabit = selectedHabitProgress.habit },
            onDeleteHabit = {
                viewModel.deleteHabit(selectedHabitProgress.habit)
                selectedHabitId = null
            },
            onSetOverride = { state -> viewModel.setPeriodOverride(selectedHabitProgress.habit, state) },
            onUpdateEntryAmount = { entry, newAmount -> viewModel.updateEntryAmount(entry, newAmount) },
            onDeleteEntry = { entryId -> viewModel.deleteEntry(entryId) }
        )
        editorHabit?.let { editing ->
            HabitEditorDialog(
                initialHabit = editing,
                onDismiss = { editorHabit = null },
                onSave = { updated ->
                    viewModel.saveHabit(updated)
                    editorHabit = null
                }
            )
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (showAllTasks) showCreateTaskDialog = true else showCreateDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (showAllTasks) "New Task" else "New Habit"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showViewSwitcher = true }) {
                        Icon(Icons.Default.Menu, contentDescription = "Switch View")
                    }
                    IconButton(onClick = onOpenReports) {
                        Icon(Icons.Default.BarChart, contentDescription = "Habit Reports")
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!showAllTasks && !showAllHabitsOnly) {
                        if (selectedDate != today) {
                            TextButton(onClick = viewModel::jumpToToday) {
                                Text(strings.today)
                            }
                        }
                        IconButton(onClick = { viewModel.shiftWeek(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                        }
                        IconButton(onClick = { viewModel.shiftWeek(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                        }
                    }
                    IconButton(onClick = onOpenTimer) {
                        Icon(Icons.Default.Timer, contentDescription = "Timer")
                    }
                }
            }

            if (!showAllTasks && !showAllHabitsOnly) {
                WeekStrip(
                    selectedDate = selectedDate,
                    today = today,
                    onSelectDate = viewModel::selectDate
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                if (!showAllHabitsOnly) {
                    item(key = "tasks_section") {
                        TasksSection(
                            tasks = displayedTasks,
                            onToggleTask = { task -> tasksViewModel.toggleTaskCompletion(task) },
                            onEditTask = { task -> editingTask = task },
                            onAddTask = { showCreateTaskDialog = true }
                        )
                    }
                }

                if (!showAllTasks) {
                    item(key = "habits_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.habits,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${displayedHabits.count { it.isCompleted }}/${displayedHabits.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (displayedHabits.isEmpty()) {
                        item(key = "habits_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.emptyHabitsHint,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(displayedHabits, key = { it.habit.id }) { item ->
                            if (item.habit.trackingType == TrackingType.SINCE) {
                                QuitHabitCard(
                                    name = item.habit.name,
                                    colorArgb = item.habit.colorArgb,
                                    lastResetAtMillis = item.habit.lastResetAtMillis ?: item.habit.createdAtMillis,
                                    milestoneMillis = item.habit.milestoneMillis,
                                    onReset = { viewModel.resetQuitHabit(item.habit) },
                                    onClick = { editorHabit = item.habit }
                                )
                            } else {
                                HabitCard(
                                    item = item,
                                    onIncrement = { viewModel.incrementHabit(item.habit) },
                                    onClick = { selectedHabitId = item.habit.id }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewSwitcher) {
        ViewSwitcherDialog(
            activeViewId = activeCustomView?.id ?: activeBuiltInView.id,
            activeCompletionMode = effectiveMode,
            customViews = customViews,
            availableTags = availableTags,
            onSelectBuiltInView = { view ->
                activeCustomView = null
                activeBuiltInView = view
            },
            onSelectCustomView = { view ->
                activeCustomView = view
                activeCompletionMode = view.completionMode
            },
            onChangeCompletionMode = { mode ->
                activeCompletionMode = mode
                activeCustomView?.let { cv ->
                    val updated = cv.copy(completionMode = mode)
                    activeCustomView = updated
                    scope.launch { customViewRepository.saveView(updated) }
                }
            },
            onCreateCustomView = { name, filterTags, mode ->
                scope.launch {
                    val created = customViewRepository.saveView(
                        CustomView(
                            name = name,
                            filterTags = filterTags,
                            completionMode = mode,
                            sortOrder = customViews.size
                        )
                    )
                    activeCustomView = created
                    activeCompletionMode = created.completionMode
                }
            },
            onDeleteCustomView = { id ->
                scope.launch {
                    customViewRepository.deleteView(id)
                    if (activeCustomView?.id == id) {
                        activeCustomView = null
                        activeBuiltInView = BuiltInView.TODAY
                    }
                }
            },
            onSetDefaultCustomView = { id ->
                scope.launch { customViewRepository.setDefaultView(id) }
            },
            onDismiss = { showViewSwitcher = false }
        )
    }

    if (showCreateDialog) {
        HabitEditorDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { habit ->
                viewModel.saveHabit(habit)
                showCreateDialog = false
            }
        )
    }

    editorHabit?.let { editing ->
        HabitEditorDialog(
            initialHabit = editing,
            onDismiss = { editorHabit = null },
            onSave = { updated ->
                viewModel.saveHabit(updated)
                editorHabit = null
            }
        )
    }

    if (showCreateTaskDialog) {
        TaskEditorDialog(
            defaultDate = selectedDate,
            onDismiss = { showCreateTaskDialog = false },
            onSave = { task ->
                tasksViewModel.saveTask(task)
                showCreateTaskDialog = false
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            initialTask = task,
            defaultDate = selectedDate,
            onDismiss = { editingTask = null },
            onSave = { updated ->
                tasksViewModel.saveTask(updated)
                editingTask = null
            },
            onDelete = {
                tasksViewModel.deleteTask(task.id)
                editingTask = null
            }
        )
    }
}

@Composable
private fun WeekStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    weekStart: DayOfWeek = DayOfWeek.SUNDAY
) {
    val startOfWeek = selectedDate.with(TemporalAdjusters.previousOrSame(weekStart))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (offset in 0..6) {
            val day = startOfWeek.plusDays(offset.toLong())
            val isSelected = day == selectedDate
            val isToday = day == today
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectDate(day) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCard(
    item: HabitDayProgress,
    onIncrement: () -> Unit,
    onClick: () -> Unit
) {
    val strings = LocalHabitusStrings.current
    val habitColor = Color(item.habit.colorArgb)
    val pillTextColor = if (habitColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.isScheduledOnDay && !item.isSkipped) 1f else 0.65f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(68.dp)) {
            if (item.fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(item.fraction)
                        .background(habitColor.copy(alpha = 0.14f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(habitColor)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = item.habit.name,
                            color = pillTextColor,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    StreakBadge(streak = item.activeStreak, accentColor = habitColor, active = item.isCompleted)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusText = when {
                        item.isSkipped -> strings.skipped
                        item.isFailed -> strings.failed
                        else -> "${item.loggedAmount} / ${item.habit.unit.format(item.targetAmount, item.habit.customUnitLabel)}"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    SegmentedProgressButton(
                        fraction = item.fraction,
                        completed = item.isCompleted,
                        accentColor = habitColor,
                        iconTint = pillTextColor,
                        onClick = onIncrement
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakBadge(streak: Int, accentColor: Color, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = streak.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = "Streak",
                modifier = Modifier.size(14.dp),
                tint = if (active || streak > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SegmentedProgressButton(
    fraction: Float,
    completed: Boolean,
    accentColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (completed) accentColor else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!completed) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                if (fraction > 0f) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        style = stroke
                    )
                }
            }
        }
        Icon(
            imageVector = if (completed) Icons.Default.Check else Icons.Default.Add,
            contentDescription = if (completed) "Completed" else "Increment",
            tint = if (completed) iconTint else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}
