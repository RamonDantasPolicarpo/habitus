package dev.ramondantas.habitus.ui.tracker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitDayProgress
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.PeriodOverrideState
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    progress: HabitDayProgress,
    entries: List<HabitEntry>,
    onBack: () -> Unit,
    onIncrement: () -> Unit,
    onEditHabit: () -> Unit,
    onDeleteHabit: () -> Unit,
    onSetOverride: (PeriodOverrideState?) -> Unit,
    onUpdateEntryAmount: (HabitEntry, Int) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalHabitusStrings.current
    val habit = progress.habit
    val habitColor = Color(habit.colorArgb)

    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<HabitEntry?>(null) }

    val tabs = listOf(strings.detailTrackTab, strings.detailStatsTab, strings.detailHistoryTab)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(habitColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(habit.name, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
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
                                text = { Text(strings.skipPeriod) },
                                onClick = {
                                    menuExpanded = false
                                    onSetOverride(PeriodOverrideState.SKIPPED)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.markFailed) },
                                onClick = {
                                    menuExpanded = false
                                    onSetOverride(PeriodOverrideState.FAILED)
                                }
                            )
                            if (progress.overrideState != null) {
                                DropdownMenuItem(
                                    text = { Text(strings.clearStatus) },
                                    onClick = {
                                        menuExpanded = false
                                        onSetOverride(null)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.deleteHabit, color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteHabit()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> TrackTabContent(
                    progress = progress,
                    habitColor = habitColor,
                    onIncrement = onIncrement,
                    onSetOverride = onSetOverride
                )
                1 -> StatsTabContent(
                    progress = progress,
                    entries = entries,
                    habitColor = habitColor
                )
                2 -> HistoryTabContent(
                    habit = habit,
                    entries = entries,
                    onEditEntry = { editingEntry = it },
                    onDeleteEntry = onDeleteEntry
                )
            }
        }
    }

    editingEntry?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onSave = { newAmount ->
                onUpdateEntryAmount(entry, newAmount)
                editingEntry = null
            }
        )
    }
}

@Composable
private fun TrackTabContent(
    progress: HabitDayProgress,
    habitColor: Color,
    onIncrement: () -> Unit,
    onSetOverride: (PeriodOverrideState?) -> Unit
) {
    val strings = LocalHabitusStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = progress.selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${progress.loggedAmount} / ${progress.habit.unit.format(progress.targetAmount, progress.habit.customUnitLabel)}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = habitColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onIncrement,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+${progress.habit.incrementStep}")
                    }
                    OutlinedButton(
                        onClick = {
                            onSetOverride(if (progress.isSkipped) null else PeriodOverrideState.SKIPPED)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (progress.isSkipped) strings.clearStatus else strings.skipPeriod)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTabContent(
    progress: HabitDayProgress,
    entries: List<HabitEntry>,
    habitColor: Color
) {
    val strings = LocalHabitusStrings.current
    val totalLogged = entries.sumOf { it.amount }
    val activeDays = entries.map { it.epochDay }.distinct().size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = strings.currentStreak,
                value = "${progress.activeStreak}",
                accent = habitColor,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = strings.totalLogged,
                value = progress.habit.unit.format(totalLogged, progress.habit.customUnitLabel),
                accent = habitColor,
                modifier = Modifier.weight(1f)
            )
        }
        StatCard(
            label = strings.bestStreak,
            value = "$activeDays dias ativos",
            accent = habitColor,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun HistoryTabContent(
    habit: Habit,
    entries: List<HabitEntry>,
    onEditEntry: (HabitEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val strings = LocalHabitusStrings.current
    if (entries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = strings.noEntriesYet,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(entries, key = { it.id }) { entry ->
            val dateText = LocalDate.ofEpochDay(entry.epochDay).format(dateFormatter)
            val timeText = Instant.ofEpochMilli(entry.timestampMillis)
                .atZone(ZoneId.systemDefault())
                .format(timeFormatter)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = habit.unit.format(entry.amount, habit.customUnitLabel),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$dateText • $timeText",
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

@Composable
private fun EditEntryDialog(
    entry: HabitEntry,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val strings = LocalHabitusStrings.current
    var amountText by remember { mutableStateOf(entry.amount.toString()) }
    val parsed = amountText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editEntry) },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { if (it.all(Char::isDigit)) amountText = it },
                label = { Text(strings.amount) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(parsed) }) {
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
