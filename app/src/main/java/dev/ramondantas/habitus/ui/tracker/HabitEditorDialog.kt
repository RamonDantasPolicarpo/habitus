package dev.ramondantas.habitus.ui.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun HabitEditorDialog(
    initialHabit: Habit? = null,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit
) {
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
        title = { Text(if (initialHabit == null) "New Habit" else "Edit Habit") },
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
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel("Type")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrackingType.entries.forEach { type ->
                        FilterChip(
                            selected = trackingType == type,
                            onClick = { trackingType = type },
                            label = { Text(type.label) }
                        )
                    }
                }

                if (trackingType == TrackingType.HEALTH_CONNECT) {
                    SectionLabel("Health Connect Metric")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthMetricType.entries.forEach { metric ->
                            FilterChip(
                                selected = healthMetric == metric,
                                onClick = { healthMetric = metric },
                                label = { Text(metric.label) }
                            )
                        }
                    }
                }

                if (trackingType == TrackingType.SINCE) {
                    OutlinedTextField(
                        value = milestoneDaysText,
                        onValueChange = { if (it.all(Char::isDigit)) milestoneDaysText = it },
                        label = { Text("Milestone (days, optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { if (it.all(Char::isDigit)) targetText = it },
                        label = { Text("Target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stepText,
                        onValueChange = { if (it.all(Char::isDigit)) stepText = it },
                        label = { Text("Step (+)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                SectionLabel("Goal")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedGoalType == type,
                            onClick = { selectedGoalType = type },
                            label = { Text(type.label) }
                        )
                    }
                }

                SectionLabel("Period")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DurationPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) }
                        )
                    }
                }

                if (selectedPeriod == DurationPeriod.DAILY) {
                    SectionLabel("Repeat days (empty = every day)")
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
                                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                SectionLabel("Unit")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(unit.plural) }
                        )
                    }
                }

                if (selectedUnit == HabitUnit.CUSTOM) {
                    OutlinedTextField(
                        value = customUnit,
                        onValueChange = { customUnit = it },
                        label = { Text("Custom unit label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                } // end COUNT options

                SectionLabel("Tags (optional, comma-separated)")
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("e.g. morning, health") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel("Color")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitusHabitPalette.forEach { colorArgb ->
                        val isSelected = selectedColor == colorArgb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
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
                Text(if (initialHabit == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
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
