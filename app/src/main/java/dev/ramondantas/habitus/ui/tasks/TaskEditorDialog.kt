package dev.ramondantas.habitus.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import dev.ramondantas.habitus.ui.theme.HabitusHabitPalette
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.taskRepeatLabel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    initialTask: TaskItem? = null,
    defaultDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onSave: (TaskItem) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val strings = LocalHabitusStrings.current
    val todayEpoch = defaultDate.toEpochDay()
    val tomorrowEpoch = defaultDate.plusDays(1).toEpochDay()

    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var dueEpochDay by remember {
        mutableStateOf<Long?>(if (initialTask != null) initialTask.dueEpochDay else todayEpoch)
    }
    val initialAnchorDate = remember(initialTask, defaultDate) {
        initialTask?.dueEpochDay?.let(LocalDate::ofEpochDay) ?: defaultDate
    }
    var dueTimeMinutes by remember { mutableStateOf<Int?>(initialTask?.dueTimeMinutes) }
    var repeatType by remember { mutableStateOf(initialTask?.repeatType ?: TaskRepeatType.NONE) }
    var repeatDaysOfWeek by remember {
        mutableStateOf(
            initialTask?.repeatDaysOfWeek?.takeIf { it.isNotEmpty() }
                ?: setOf(initialAnchorDate.dayOfWeek)
        )
    }
    var repeatDayOfMonth by remember {
        mutableIntStateOf(initialTask?.repeatDayOfMonth ?: initialAnchorDate.dayOfMonth)
    }
    var selectedColor by remember { mutableLongStateOf(initialTask?.colorArgb ?: HabitusHabitPalette.first()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDayOfMonthPicker by remember { mutableStateOf(false) }

    val onDueDateChanged: (Long?) -> Unit = { newEpochDay ->
        val previousDate = dueEpochDay?.let(LocalDate::ofEpochDay) ?: defaultDate
        dueEpochDay = newEpochDay
        if (newEpochDay != null) {
            val newDate = LocalDate.ofEpochDay(newEpochDay)
            if (repeatDaysOfWeek == setOf(previousDate.dayOfWeek)) {
                repeatDaysOfWeek = setOf(newDate.dayOfWeek)
            }
            if (repeatDayOfMonth == previousDate.dayOfMonth) {
                repeatDayOfMonth = newDate.dayOfMonth
            }
        }
    }

    val hasCustomDue = dueEpochDay != null && dueEpochDay != todayEpoch && dueEpochDay != tomorrowEpoch

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) strings.newTask else strings.editTask) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.taskTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = strings.dueDateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = dueEpochDay == null,
                        onClick = { onDueDateChanged(null) },
                        label = { Text(strings.noDate) }
                    )
                    FilterChip(
                        selected = dueEpochDay == todayEpoch,
                        onClick = { onDueDateChanged(todayEpoch) },
                        label = { Text(strings.today) }
                    )
                    FilterChip(
                        selected = dueEpochDay == tomorrowEpoch,
                        onClick = { onDueDateChanged(tomorrowEpoch) },
                        label = { Text(strings.tomorrow) }
                    )
                    val customLabel = if (hasCustomDue) {
                        LocalDate.ofEpochDay(dueEpochDay!!)
                            .format(DateTimeFormatter.ofPattern(strings.shortDatePattern, strings.locale))
                    } else {
                        strings.taskCustomDate
                    }
                    FilterChip(
                        selected = hasCustomDue,
                        onClick = { showDatePicker = true },
                        label = { Text(customLabel) }
                    )
                }

                Text(
                    text = strings.taskTimeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val formattedTime = dueTimeMinutes?.let { totalMinutes ->
                        val time = LocalTime.of(totalMinutes / 60, totalMinutes % 60)
                        val pattern = if (strings.use24HourTime) "HH:mm" else "h:mm a"
                        time.format(DateTimeFormatter.ofPattern(pattern, strings.locale))
                    }
                    FilterChip(
                        selected = dueTimeMinutes != null,
                        onClick = { showTimePicker = true },
                        label = { Text(formattedTime ?: strings.none) }
                    )
                    if (dueTimeMinutes != null) {
                        TextButton(onClick = { dueTimeMinutes = null }) {
                            Text(strings.taskClearTime)
                        }
                    }
                }

                Text(
                    text = strings.repeatLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskRepeatType.entries.forEach { type ->
                        FilterChip(
                            selected = repeatType == type,
                            onClick = {
                                repeatType = type
                                val anchor = dueEpochDay?.let(LocalDate::ofEpochDay) ?: defaultDate
                                if (type == TaskRepeatType.WEEKLY && repeatDaysOfWeek.isEmpty()) {
                                    repeatDaysOfWeek = setOf(anchor.dayOfWeek)
                                } else if (type == TaskRepeatType.MONTHLY && repeatDayOfMonth !in 1..31) {
                                    repeatDayOfMonth = anchor.dayOfMonth
                                }
                            },
                            label = { Text(strings.taskRepeatLabel(type)) }
                        )
                    }
                }

                if (repeatType == TaskRepeatType.WEEKLY) {
                    Text(
                        text = strings.repeatDaysOfWeekLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val isSelected = day in repeatDaysOfWeek
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        repeatDaysOfWeek = if (isSelected) {
                                            if (repeatDaysOfWeek.size > 1) repeatDaysOfWeek - day else repeatDaysOfWeek
                                        } else {
                                            repeatDaysOfWeek + day
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.getDisplayName(TextStyle.NARROW, strings.locale),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (repeatType == TaskRepeatType.MONTHLY) {
                    FilterChip(
                        selected = true,
                        onClick = { showDayOfMonthPicker = true },
                        label = { Text(strings.repeatDayOfMonthLabel(repeatDayOfMonth)) }
                    )
                }

                Text(
                    text = strings.colorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HabitusHabitPalette.forEach { argb ->
                        val isSelected = selectedColor == argb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            2.5.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = argb }
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialTask != null && onDelete != null) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text(
                            text = strings.delete,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val saved = (initialTask ?: TaskItem(
                        title = title.trim(),
                        colorArgb = selectedColor
                    )).copy(
                        title = title.trim(),
                        colorArgb = selectedColor,
                        dueEpochDay = dueEpochDay,
                        dueTimeMinutes = dueTimeMinutes,
                        repeatType = repeatType,
                        repeatDaysOfWeek = if (repeatType == TaskRepeatType.WEEKLY) repeatDaysOfWeek else emptySet(),
                        repeatDayOfMonth = if (repeatType == TaskRepeatType.MONTHLY) repeatDayOfMonth else null
                    )
                    onSave(saved)
                }
            ) {
                Text(strings.save)
            }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.confirmDeleteTaskTitle) },
            text = { Text(strings.confirmDeleteTaskMessage) },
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

    if (showDatePicker) {
        val initialMillis = remember(dueEpochDay, defaultDate) {
            val date = dueEpochDay?.let { LocalDate.ofEpochDay(it) } ?: defaultDate
            date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDueDateChanged(
                                Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toEpochDay()
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialHour = (dueTimeMinutes ?: (9 * 60)) / 60
        val initialMinute = (dueTimeMinutes ?: (9 * 60)) % 60
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = strings.use24HourTime
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(strings.taskTimeLabel) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueTimeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showDayOfMonthPicker) {
        AlertDialog(
            onDismissRequest = { showDayOfMonthPicker = false },
            title = { Text(strings.chooseDayOfMonthTitle) },
            text = {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..31).forEach { day ->
                        val isSelected = repeatDayOfMonth == day
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    repeatDayOfMonth = day
                                    if (dueEpochDay != null) {
                                        val base = LocalDate.ofEpochDay(dueEpochDay!!)
                                        val ym = YearMonth.from(base)
                                        val candidate = ym.atDay(minOf(day, ym.lengthOfMonth()))
                                        dueEpochDay = if (!candidate.isBefore(base)) {
                                            candidate.toEpochDay()
                                        } else {
                                            val nextYm = ym.plusMonths(1)
                                            nextYm.atDay(minOf(day, nextYm.lengthOfMonth())).toEpochDay()
                                        }
                                    }
                                    showDayOfMonthPicker = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDayOfMonthPicker = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
