package dev.ramondantas.habitus.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ramondantas.habitus.data.local.HabitusDatabase
import dev.ramondantas.habitus.data.repository.CustomViewRepository
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.data.repository.TaskRepository
import dev.ramondantas.habitus.ui.journal.JournalScreen
import dev.ramondantas.habitus.ui.journal.JournalViewModel
import dev.ramondantas.habitus.ui.reports.ReportsScreen
import dev.ramondantas.habitus.ui.reports.ReportsViewModel
import dev.ramondantas.habitus.ui.tasks.TasksViewModel
import dev.ramondantas.habitus.ui.timer.TimerScreen
import dev.ramondantas.habitus.ui.timer.TimerViewModel
import dev.ramondantas.habitus.ui.tracker.TrackerScreen
import dev.ramondantas.habitus.ui.tracker.TrackerViewModel

enum class HabitusTab(val label: String, val icon: ImageVector) {
    Tracker("Tracker", Icons.Default.CheckBox),
    Journal("Journal", Icons.Default.Book),
    Schedule("Schedule", Icons.Default.CalendarMonth),
    Settings("Settings", Icons.Default.Settings)
}

@Composable
fun HabitusApp(
    database: HabitusDatabase,
    habitRepository: HabitRepository,
    taskRepository: TaskRepository,
    customViewRepository: CustomViewRepository,
    journalRepository: JournalRepository
) {
    var selectedTab by rememberSaveable { mutableStateOf(HabitusTab.Tracker) }
    var showReports by rememberSaveable { mutableStateOf(false) }
    var showTimer by rememberSaveable { mutableStateOf(false) }

    val trackerViewModel: TrackerViewModel = viewModel(
        factory = TrackerViewModel.Factory(habitRepository)
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(taskRepository)
    )
    val reportsViewModel: ReportsViewModel = viewModel(
        factory = ReportsViewModel.Factory(
            habitDao = database.habitDao(),
            habitEntryDao = database.habitEntryDao(),
            overrideDao = database.habitPeriodOverrideDao()
        )
    )
    val timerViewModel: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(habitRepository)
    )
    val journalViewModel: JournalViewModel = viewModel(
        factory = JournalViewModel.Factory(journalRepository, habitRepository)
    )

    if (showReports) {
        ReportsScreen(
            viewModel = reportsViewModel,
            onClose = { showReports = false }
        )
        return
    }

    if (showTimer) {
        TimerScreen(
            viewModel = timerViewModel,
            onClose = { showTimer = false }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                HabitusTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                HabitusTab.Tracker -> TrackerScreen(
                    viewModel = trackerViewModel,
                    tasksViewModel = tasksViewModel,
                    customViewRepository = customViewRepository,
                    onOpenReports = { showReports = true },
                    onOpenTimer = { showTimer = true }
                )
                HabitusTab.Journal -> JournalScreen(viewModel = journalViewModel)
                HabitusTab.Schedule -> PlaceholderTab("Schedule")
                HabitusTab.Settings -> PlaceholderTab("Settings")
            }
        }
    }
}

@Composable
private fun PlaceholderTab(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$title — coming next",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
