package dev.ramondantas.habitus.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    var repeatType by remember { mutableStateOf(initialTask?.repeatType ?: TaskRepeatType.NONE) }
    var selectedColor by remember { mutableLongStateOf(initialTask?.colorArgb ?: HabitusHabitPalette.first()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                        onClick = { dueEpochDay = null },
                        label = { Text(strings.noDate) }
                    )
                    FilterChip(
                        selected = dueEpochDay == todayEpoch,
                        onClick = { dueEpochDay = todayEpoch },
                        label = { Text(strings.today) }
                    )
                    FilterChip(
                        selected = dueEpochDay == tomorrowEpoch,
                        onClick = { dueEpochDay = tomorrowEpoch },
                        label = { Text(strings.tomorrow) }
                    )
                    if (hasCustomDue) {
                        val formatted = LocalDate.ofEpochDay(dueEpochDay!!)
                            .format(DateTimeFormatter.ofPattern(strings.shortDatePattern, strings.locale))
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = { Text(formatted) }
                        )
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
                            onClick = { repeatType = type },
                            label = { Text(strings.taskRepeatLabel(type)) }
                        )
                    }
                }

                Text(
                    text = strings.colorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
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
                        repeatType = repeatType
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
}
