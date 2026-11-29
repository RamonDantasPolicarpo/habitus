package dev.ramondantas.habitus.ui.tracker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.AveragePeriod
import dev.ramondantas.habitus.domain.HabitStatsCalculator
import dev.ramondantas.habitus.domain.StatsPoint
import dev.ramondantas.habitus.domain.StatsTimeframe
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.ui.components.SegmentedProgressBorder
import dev.ramondantas.habitus.ui.theme.LocalHabitusHapticEnabled
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.performSubtleLogFeedback
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.max

@Composable
fun HabitDetailScreen(
    progress: HabitDayProgress,
    selectedDate: LocalDate,
    entries: List<HabitEntry>,
    startDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    onSelectDate: (LocalDate) -> Unit,
    onBack: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onInsertAmount: (Int) -> Unit,
    onEditHabit: () -> Unit,
    onDeleteHabit: () -> Unit,
    onSetOverride: (PeriodOverrideState?) -> Unit,
    onUpdateEntryAmount: (HabitEntry, Int, Long) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val habit = progress.habit
    val habitColor = Color(habit.colorArgb)
    val onHabitColor = if (habitColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White

    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<HabitEntry?>(null) }
    var showInsertDialog by remember { mutableStateOf(false) }
    var showDeleteHabitConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val hapticEnabled = LocalHabitusHapticEnabled.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(habitColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        shape = RoundedCornerShape(12.dp),
                        color = onHabitColor.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = onHabitColor
                            )
                        }
                    }

                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onHabitColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        textAlign = TextAlign.Center
                    )

                    Box {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { menuExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = onHabitColor.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "Options",
                                    tint = onHabitColor
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.editHabit) },
                                onClick = {
                                    menuExpanded = false
                                    onEditHabit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.deleteHabit, color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteHabitConfirm = true
                                }
                            )
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = habitColor,
                    contentColor = onHabitColor,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = onHabitColor
                            )
                        }
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = strings.detailTrackTab,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                text = strings.detailStatsTab,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                text = strings.detailHistoryTab,
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> TrackTab(
                    progress = progress,
                    selectedDate = selectedDate,
                    entries = entries,
                    startDayOfWeek = startDayOfWeek,
                    habitColor = habitColor,
                    onHabitColor = onHabitColor,
                    onSelectDate = onSelectDate,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onOpenInsert = { showInsertDialog = true },
                    onSetOverride = onSetOverride,
                    onEditEntry = { editingEntry = it },
                    onDeleteEntry = onDeleteEntry
                )
                1 -> StatsTab(
                    progress = progress,
                    entries = entries,
                    startDayOfWeek = startDayOfWeek,
                    habitColor = habitColor
                )
                2 -> HistoryTab(
                    entries = entries,
                    progress = progress,
                    onEditEntry = { editingEntry = it },
                    onDeleteEntry = onDeleteEntry
                )
            }
        }
    }

    if (showInsertDialog) {
        val unitText = if (habit.unit == HabitUnit.CUSTOM && habit.customUnitLabel.isNotBlank()) {
            habit.customUnitLabel.trim()
        } else {
            habit.unit.plural
        }
        InsertAmountDialog(
            unitLabel = unitText,
            onDismiss = { showInsertDialog = false },
            onConfirm = { amount ->
                performSubtleLogFeedback(context, hapticEnabled)
                onInsertAmount(amount)
                showInsertDialog = false
            }
        )
    }

    if (showDeleteHabitConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteHabitConfirm = false },
            title = { Text(strings.confirmDeleteHabitTitle) },
            text = { Text(strings.confirmDeleteHabitMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteHabitConfirm = false
                        onDeleteHabit()
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteHabitConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    editingEntry?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onSave = { newAmount, newTimestampMillis ->
                onUpdateEntryAmount(entry, newAmount, newTimestampMillis)
                editingEntry = null
            }
        )
    }
}

@Composable
private fun TrackTab(
    progress: HabitDayProgress,
    selectedDate: LocalDate,
    entries: List<HabitEntry>,
    startDayOfWeek: DayOfWeek,
    habitColor: Color,
    onHabitColor: Color,
    onSelectDate: (LocalDate) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onOpenInsert: () -> Unit,
    onSetOverride: (PeriodOverrideState?) -> Unit,
    onEditEntry: (HabitEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val habit = progress.habit
    val locale = strings.locale
    val monthGridDate = YearMonth.from(selectedDate)
    val dayEntries = remember(entries, selectedDate) {
        entries.filter { it.epochDay == selectedDate.toEpochDay() && !it.isReset }
    }
    val amountsByDay = remember(entries) {
        entries.filter { !it.isReset }
            .groupBy { it.epochDay }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MonthCalendarGrid(
            yearMonth = monthGridDate,
            selectedDate = selectedDate,
            targetAmount = progress.targetAmount,
            amountsByDay = amountsByDay,
            habitColor = habitColor,
            onHabitColor = onHabitColor,
            onSelectDate = onSelectDate,
            weekStart = startDayOfWeek
        )

        // Date + streak bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = progress.activeStreak.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (progress.activeStreak > 0) habitColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM d", locale)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SmallSquareButton(onClick = { onSelectDate(selectedDate.minusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                }
                SmallSquareButton(
                    highlighted = selectedDate == LocalDate.now(),
                    highlightColor = habitColor,
                    onHighlightColor = onHabitColor,
                    onClick = { onSelectDate(LocalDate.now()) }
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = strings.today, modifier = Modifier.size(16.dp))
                }
                SmallSquareButton(onClick = { onSelectDate(selectedDate.plusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                }
            }
        }

        // Center - [ Progress Box ] +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(enabled = progress.loggedAmount > 0, onClick = onDecrement),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (progress.loggedAmount > 0) 0.8f else 0.35f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrement",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (progress.loggedAmount > 0) 1f else 0.4f)
                    )
                }
            }

            val segments = (progress.targetAmount / habit.incrementStep.coerceAtLeast(1)).coerceIn(1, 12)
            val animatedFraction by animateFloatAsState(
                targetValue = progress.fraction,
                animationSpec = tween(durationMillis = 260),
                label = "detail_counter_fraction"
            )
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                SegmentedProgressBorder(
                    fraction = animatedFraction,
                    segments = segments,
                    activeColor = habitColor,
                    trackColor = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 22.dp,
                    strokeWidth = 4.dp,
                    gapWidth = 8.dp
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(12.dp)
                ) {
                    val mainLabel = when {
                        progress.isSkipped -> strings.skipped
                        progress.isFailed -> strings.failed
                        else -> habit.unit.format(progress.loggedAmount, habit.customUnitLabel)
                    }
                    Text(
                        text = mainLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${strings.goalLabel}: ${habit.unit.format(progress.targetAmount, habit.customUnitLabel)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val context = LocalContext.current
            val hapticEnabled = LocalHabitusHapticEnabled.current
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(onClick = {
                        performSubtleLogFeedback(context, hapticEnabled)
                        onIncrement()
                    }),
                shape = CircleShape,
                color = habitColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increment",
                        tint = onHabitColor
                    )
                }
            }
        }

        // Action row below: # Insert | Skip | Fail
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1.3f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenInsert),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Tag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.insertAmount, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onSetOverride(if (progress.isSkipped) null else PeriodOverrideState.SKIPPED)
                    },
                shape = RoundedCornerShape(12.dp),
                color = if (progress.isSkipped) habitColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = strings.skipPeriod,
                        tint = if (progress.isSkipped) onHabitColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.skipAction,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (progress.isSkipped) onHabitColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onSetOverride(if (progress.isFailed) null else PeriodOverrideState.FAILED)
                    },
                shape = RoundedCornerShape(12.dp),
                color = if (progress.isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = strings.markFailed,
                        tint = if (progress.isFailed) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.failAction,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (progress.isFailed) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Day entries list
        if (dayEntries.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = strings.noActivityDay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 22.dp)
                )
            }
        } else {
            val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
            val zone = remember { ZoneId.systemDefault() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayEntries.forEach { entry ->
                    val timeLabel = Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).format(timeFormatter)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = habit.unit.format(entry.amount, habit.customUnitLabel),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onEditEntry(entry) }) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.editEntry, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    targetAmount: Int,
    amountsByDay: Map<Long, Int>,
    habitColor: Color,
    onHabitColor: Color,
    onSelectDate: (LocalDate) -> Unit,
    weekStart: DayOfWeek = DayOfWeek.SUNDAY
) {
    val locale = LocalHabitusStrings.current.locale
    val firstOfMonth = yearMonth.atDay(1)
    val gridStart = firstOfMonth.with(TemporalAdjusters.previousOrSame(weekStart))
    val lastOfMonth = yearMonth.atEndOfMonth()
    val totalDays = java.time.temporal.ChronoUnit.DAYS.between(gridStart, lastOfMonth).toInt() + 1
    val weeks = ((totalDays + 6) / 7).coerceAtLeast(5)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0..6) {
                val dow = weekStart.plus(i.toLong())
                Text(
                    text = dow.getDisplayName(TextStyle.SHORT, locale).lowercase(locale).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        for (w in 0 until weeks) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (d in 0..6) {
                    val date = gridStart.plusDays((w * 7 + d).toLong())
                    val isSelected = date == selectedDate
                    val isCurrentMonth = YearMonth.from(date) == yearMonth
                    val isToday = date == LocalDate.now()
                    val amount = amountsByDay[date.toEpochDay()] ?: 0
                    val fraction = (amount.toFloat() / targetAmount.coerceAtLeast(1)).coerceIn(0f, 1f)

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectDate(date) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) habitColor
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isCurrentMonth) 0.55f else 0.25f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                textDecoration = if (isToday && !isSelected) TextDecoration.Underline else TextDecoration.None,
                                color = if (isSelected) onHabitColor
                                else if (isCurrentMonth) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            if (fraction > 0f && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(0.75f * fraction)
                                        .padding(bottom = 3.dp)
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(habitColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallSquareButton(
    highlighted: Boolean = false,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    onHighlightColor: Color = MaterialTheme.colorScheme.onPrimary,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) highlightColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        contentColor = if (highlighted) onHighlightColor else MaterialTheme.colorScheme.onSurface
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun StatsTab(
    progress: HabitDayProgress,
    entries: List<HabitEntry>,
    startDayOfWeek: DayOfWeek,
    habitColor: Color
) {
    val strings = LocalHabitusStrings.current
    val habit = progress.habit
    val locale = strings.locale

    var timeframe by remember { mutableStateOf(StatsTimeframe.MONTH) }
    var anchorDate by remember { mutableStateOf(LocalDate.now()) }
    var averagePeriod by remember { mutableStateOf(AveragePeriod.WEEK) }

    val summary = remember(habit, entries, timeframe, anchorDate, startDayOfWeek) {
        HabitStatsCalculator.compute(
            habit = habit,
            entries = entries,
            timeframe = timeframe,
            anchorDate = anchorDate,
            weekStart = startDayOfWeek
        )
    }

    val averageValue = remember(summary.total, summary.periodDays, averagePeriod) {
        HabitStatsCalculator.computeAverage(
            total = summary.total,
            periodDays = summary.periodDays,
            averagePeriod = averagePeriod
        )
    }

    val timeframeTitle = when (timeframe) {
        StatsTimeframe.ALL -> strings.statsAll
        StatsTimeframe.YEAR -> anchorDate.year.toString()
        StatsTimeframe.MONTH -> anchorDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
        StatsTimeframe.WEEK -> {
            val start = anchorDate.with(TemporalAdjusters.previousOrSame(startDayOfWeek))
            val end = start.plusDays(6)
            "${start.format(DateTimeFormatter.ofPattern("d MMM", locale))} - ${end.format(DateTimeFormatter.ofPattern("d MMM", locale))}"
        }
        StatsTimeframe.DAY -> anchorDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
    }

    val timeframeShortLabel = when (timeframe) {
        StatsTimeframe.ALL -> strings.statsAll
        StatsTimeframe.YEAR -> strings.statsYear
        StatsTimeframe.MONTH -> strings.statsMonth
        StatsTimeframe.WEEK -> strings.statsWeek
        StatsTimeframe.DAY -> strings.statsDay
    }

    val avgUnitLabel = when (averagePeriod) {
        AveragePeriod.HOUR -> strings.perHour
        AveragePeriod.DAY -> strings.perDay
        AveragePeriod.WEEK -> strings.perWeek
        AveragePeriod.MONTH -> strings.perMonth
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Timeframe selector: Tudo / Ano / Mês / Semana / Dia
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                StatsTimeframe.ALL to strings.statsAll,
                StatsTimeframe.YEAR to strings.statsYear,
                StatsTimeframe.MONTH to strings.statsMonth,
                StatsTimeframe.WEEK to strings.statsWeek,
                StatsTimeframe.DAY to strings.statsDay
            ).forEach { (tf, label) ->
                val selected = timeframe == tf
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { timeframe = tf },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Period title + < Hoje >
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = timeframeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (timeframe != StatsTimeframe.ALL) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SmallSquareButton(onClick = {
                        anchorDate = when (timeframe) {
                            StatsTimeframe.YEAR -> anchorDate.minusYears(1)
                            StatsTimeframe.MONTH -> anchorDate.minusMonths(1)
                            StatsTimeframe.WEEK -> anchorDate.minusWeeks(1)
                            StatsTimeframe.DAY -> anchorDate.minusDays(1)
                            StatsTimeframe.ALL -> anchorDate
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    }
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { anchorDate = LocalDate.now() },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(strings.today, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                    SmallSquareButton(onClick = {
                        anchorDate = when (timeframe) {
                            StatsTimeframe.YEAR -> anchorDate.plusYears(1)
                            StatsTimeframe.MONTH -> anchorDate.plusMonths(1)
                            StatsTimeframe.WEEK -> anchorDate.plusWeeks(1)
                            StatsTimeframe.DAY -> anchorDate.plusDays(1)
                            StatsTimeframe.ALL -> anchorDate
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    }
                }
            }
        }

        // Line chart
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                LineChart(
                    points = summary.points,
                    lineColor = habitColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            }
        }

        // Total + Average (tapping Average cycles hour -> day -> week -> month)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${strings.totalPrefix}: $timeframeShortLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = summary.total.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val unitText = if (habit.unit == HabitUnit.CUSTOM && habit.customUnitLabel.isNotBlank()) {
                        habit.customUnitLabel.trim()
                    } else {
                        habit.unit.plural
                    }
                    Text(
                        text = unitText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { averagePeriod = averagePeriod.next() },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${strings.averagePrefix}: $timeframeShortLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = String.format(locale, "%.2f", averageValue),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val unitText = if (habit.unit == HabitUnit.CUSTOM && habit.customUnitLabel.isNotBlank()) {
                        habit.customUnitLabel.trim()
                    } else {
                        habit.unit.plural
                    }
                    Text(
                        text = "$unitText $avgUnitLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Habit records (simplified)
        Text(
            text = strings.habitRecords,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }

        RecordCard(
            title = strings.bestStreak,
            value = "${summary.bestStreak} ${strings.daysUnit}",
            subtitle = summary.bestStreakDate?.format(dateFormatter)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RecordCard(
                title = strings.currentStreak,
                value = "${progress.activeStreak} ${strings.daysUnit}",
                subtitle = null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            RecordCard(
                title = strings.dailyRecord,
                value = habit.unit.format(summary.dailyRecord, habit.customUnitLabel),
                subtitle = summary.dailyRecordDate?.format(dateFormatter),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LineChart(
    points: List<StatsPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (points.isEmpty()) return@Canvas
            val maxVal = max(1, points.maxOf { it.value })
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val usableHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width

            drawLine(
                color = axisColor,
                start = Offset(0f, size.height - padBottom),
                end = Offset(size.width, size.height - padBottom),
                strokeWidth = 1.dp.toPx()
            )

            val coords = points.mapIndexed { index, pt ->
                val x = if (points.size == 1) size.width / 2f else index * stepX
                val y = size.height - padBottom - (pt.value.toFloat() / maxVal) * usableHeight
                Offset(x, y)
            }

            if (coords.size > 1) {
                val fillPath = Path().apply {
                    moveTo(coords.first().x, size.height - padBottom)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height - padBottom)
                    close()
                }
                drawPath(path = fillPath, color = lineColor.copy(alpha = 0.18f))

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { index, pt ->
                if (points[index].value > 0 || points.size <= 12) {
                    drawCircle(
                        color = lineColor,
                        radius = if (points[index].value > 0) 3.5.dp.toPx() else 2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (points.isNotEmpty()) {
            val step = max(1, points.size / 6)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { index, pt ->
                    if (index % step == 0 || index == points.lastIndex) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordCard(
    title: String,
    value: String,
    subtitle: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HistoryTab(
    entries: List<HabitEntry>,
    progress: HabitDayProgress,
    onEditEntry: (HabitEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val zone = remember { ZoneId.systemDefault() }

    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.noEntriesYet,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                val dateLabel = LocalDate.ofEpochDay(entry.epochDay).format(dateFormatter)
                val timeLabel = Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).format(timeFormatter)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = progress.habit.unit.format(entry.amount, progress.habit.customUnitLabel),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$dateLabel • $timeLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onEditEntry(entry) }) {
                                Icon(Icons.Default.Edit, contentDescription = strings.editEntry)
                            }
                            IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsertAmountDialog(
    unitLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val strings = LocalHabitusStrings.current
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.insertAmount} ($unitLabel)") },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { value -> amountText = value.filter { it.isDigit() } },
                label = { Text(strings.amount) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = amountText.toIntOrNull()
                    if (parsed != null && parsed > 0) onConfirm(parsed)
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun EditEntryDialog(
    entry: HabitEntry,
    onDismiss: () -> Unit,
    onSave: (Int, Long) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val zone = remember { ZoneId.systemDefault() }
    val initialTime = remember(entry.id) {
        Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).toLocalTime()
    }
    var amountText by remember(entry.id) { mutableStateOf(entry.amount.toString()) }
    var hourText by remember(entry.id) { mutableStateOf("%02d".format(initialTime.hour)) }
    var minuteText by remember(entry.id) { mutableStateOf("%02d".format(initialTime.minute)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editEntry) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { value -> amountText = value.filter { it.isDigit() } },
                    label = { Text(strings.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.entryTimeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }.take(2)
                            hourText = digits
                        },
                        label = { Text("HH") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }.take(2)
                            minuteText = digits
                        },
                        label = { Text("mm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amountText.toIntOrNull()
                    val parsedHour = (hourText.toIntOrNull() ?: initialTime.hour).coerceIn(0, 23)
                    val parsedMinute = (minuteText.toIntOrNull() ?: initialTime.minute).coerceIn(0, 59)
                    if (parsedAmount != null && parsedAmount > 0) {
                        val updatedMillis = LocalDate.ofEpochDay(entry.epochDay)
                            .atTime(LocalTime.of(parsedHour, parsedMinute))
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        onSave(parsedAmount, updatedMillis)
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
