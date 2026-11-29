package dev.ramondantas.habitus.ui.tracker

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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.HealthMetricType
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import dev.ramondantas.habitus.domain.model.TrackingType
import dev.ramondantas.habitus.ui.theme.HabitusHabitPalette
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.durationPeriodLabel
import dev.ramondantas.habitus.ui.theme.goalTypeLabel
import dev.ramondantas.habitus.ui.theme.healthMetricLabel
import dev.ramondantas.habitus.ui.theme.trackingTypeLabel
import dev.ramondantas.habitus.ui.theme.unitPluralLabel
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.concurrent.TimeUnit

@Composable
fun HabitEditorDialog(
    initialHabit: Habit? = null,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val strings = LocalHabitusStrings.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initialHabit?.name.orEmpty()) }
    var trackingType by remember { mutableStateOf(initialHabit?.trackingType ?: TrackingType.COUNT) }
    var healthMetric by remember { mutableStateOf(initialHabit?.healthMetricType ?: HealthMetricType.STEPS) }
    var milestoneDaysText by remember {
        mutableStateOf(
            initialHabit?.milestoneMillis?.let { TimeUnit.MILLISECONDS.toDays(it).toString() }.orEmpty()
        )
    }
    var targetText by remember { mutableStateOf((initialHabit?.targetAmount ?: 1).toString()) }
    var stepText by remember { mutableStateOf((initialHabit?.incrementStep ?: 1).toString()) }
    var selectedPeriod by remember { mutableStateOf(initialHabit?.durationPeriod ?: DurationPeriod.DAILY) }
    var selectedGoalType by remember { mutableStateOf(initialHabit?.goalType ?: GoalType.AT_LEAST) }
    var selectedUnit by remember { mutableStateOf(initialHabit?.unit ?: HabitUnit.TIME) }
    var customUnit by remember { mutableStateOf(initialHabit?.customUnitLabel.orEmpty()) }
    var selectedDays by remember { mutableStateOf(initialHabit?.repeatSchedule?.daysOfWeek ?: emptySet()) }
    var tagsInput by remember { mutableStateOf(initialHabit?.tags?.joinToString(", ").orEmpty()) }
    var selectedColor by remember { mutableLongStateOf(initialHabit?.colorArgb ?: HabitusHabitPalette.first()) }

    val targetValue = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val stepValue = stepText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialHabit == null) strings.newHabit else strings.editHabit) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.habitNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel(strings.typeLabel)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrackingType.entries.forEach { type ->
                        FilterChip(
                            selected = trackingType == type,
                            onClick = { trackingType = type },
                            label = { Text(strings.trackingTypeLabel(type)) }
                        )
                    }
                }

                if (trackingType == TrackingType.HEALTH_CONNECT) {
                    SectionLabel(strings.healthConnectMetricLabel)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthMetricType.entries.forEach { metric ->
                            FilterChip(
                                selected = healthMetric == metric,
                                onClick = { healthMetric = metric },
                                label = { Text(strings.healthMetricLabel(metric)) }
                            )
                        }
                    }
                }

                if (trackingType == TrackingType.SINCE) {
                    OutlinedTextField(
                        value = milestoneDaysText,
                        onValueChange = { if (it.all(Char::isDigit)) milestoneDaysText = it },
                        label = { Text(strings.milestoneDaysLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { if (it.all(Char::isDigit)) targetText = it },
                        label = { Text(strings.targetLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { if (it.all(Char::isDigit)) stepText = it },
                        label = { Text(strings.stepLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                SectionLabel(strings.goalCriteriaLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedGoalType == type,
                            onClick = { selectedGoalType = type },
                            label = { Text(strings.goalTypeLabel(type)) }
                        )
                    }
                }

                SectionLabel(strings.periodLabel)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DurationPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(strings.durationPeriodLabel(period)) }
                        )
                    }
                }

                if (selectedPeriod == DurationPeriod.DAILY) {
                    SectionLabel(strings.repeatDaysHint)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val isSelected = day in selectedDays
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        selectedDays = if (isSelected) selectedDays - day else selectedDays + day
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

                SectionLabel(strings.unitLabel)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(strings.unitPluralLabel(unit)) }
                        )
                    }
                }

                if (selectedUnit == HabitUnit.CUSTOM) {
                    OutlinedTextField(
                        value = customUnit,
                        onValueChange = { customUnit = it },
                        label = { Text(strings.customUnitLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                } // end COUNT options

                SectionLabel(strings.tagsOptionalHint)
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text(strings.tagsPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel(strings.colorLabel)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HabitusHabitPalette.forEach { colorArgb ->
                        val isSelected = selectedColor == colorArgb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorArgb))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = colorArgb }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val milestoneMillis = if (trackingType == TrackingType.SINCE) {
                        milestoneDaysText.toLongOrNull()?.takeIf { it > 0 }?.let { TimeUnit.DAYS.toMillis(it) }
                    } else null
                    val habit = (initialHabit ?: Habit(name = name, colorArgb = selectedColor)).copy(
                        name = name,
                        colorArgb = selectedColor,
                        trackingType = trackingType,
                        targetAmount = targetValue,
                        incrementStep = stepValue,
                        durationPeriod = selectedPeriod,
                        goalType = selectedGoalType,
                        unit = selectedUnit,
                        customUnitLabel = customUnit,
                        milestoneMillis = milestoneMillis,
                        repeatSchedule = RepeatSchedule(
                            daysOfWeek = if (selectedPeriod == DurationPeriod.DAILY) selectedDays else emptySet()
                        ),
                        tags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                        healthMetricType = if (trackingType == TrackingType.HEALTH_CONNECT) healthMetric else null
                    )
                    onSave(habit)
                },
                enabled = name.isNotBlank()
            ) {
                Text(if (initialHabit == null) strings.create else strings.save)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialHabit != null && onDelete != null) {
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
            title = { Text(strings.confirmDeleteHabitTitle) },
            text = { Text(strings.confirmDeleteHabitMessage) },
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

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}
