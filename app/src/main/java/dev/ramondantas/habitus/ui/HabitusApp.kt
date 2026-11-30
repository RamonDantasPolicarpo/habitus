package dev.ramondantas.habitus.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ramondantas.habitus.data.backup.HabitusBackupPayload
import dev.ramondantas.habitus.data.backup.JsonBackupSerializer
import dev.ramondantas.habitus.data.health.HealthConnectManager
import dev.ramondantas.habitus.data.local.HabitusDatabase
import dev.ramondantas.habitus.data.repository.CustomViewRepository
import dev.ramondantas.habitus.data.repository.HabitRepository
import dev.ramondantas.habitus.data.repository.JournalRepository
import dev.ramondantas.habitus.data.repository.SettingsRepository
import dev.ramondantas.habitus.data.repository.TaskRepository
import dev.ramondantas.habitus.data.sync.DriveSyncManager
import dev.ramondantas.habitus.domain.model.ThemePreference
import dev.ramondantas.habitus.notifications.ReminderScheduler
import dev.ramondantas.habitus.ui.journal.JournalScreen
import dev.ramondantas.habitus.ui.journal.JournalViewModel
import dev.ramondantas.habitus.ui.reports.ReportsScreen
import dev.ramondantas.habitus.ui.reports.ReportsViewModel
import dev.ramondantas.habitus.ui.schedule.ScheduleScreen
import dev.ramondantas.habitus.ui.schedule.ScheduleViewModel
import dev.ramondantas.habitus.ui.settings.BiometricLockHelper
import dev.ramondantas.habitus.ui.settings.SettingsScreen
import dev.ramondantas.habitus.ui.tasks.TasksViewModel
import dev.ramondantas.habitus.ui.theme.HabitusIcons
import dev.ramondantas.habitus.ui.theme.HabitusTheme
import dev.ramondantas.habitus.ui.theme.LocalHabitusHapticEnabled
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.stringsFor
import dev.ramondantas.habitus.ui.timer.TimerScreen
import dev.ramondantas.habitus.ui.timer.TimerViewModel
import dev.ramondantas.habitus.ui.tracker.TrackerScreen
import dev.ramondantas.habitus.ui.tracker.TrackerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HabitusTab(val label: String, val icon: ImageVector) {
    Tracker("Tracker", HabitusIcons.Tasks),
    Journal("Journal", HabitusIcons.Journal),
    Schedule("Schedule", HabitusIcons.Calendar),
    Settings("Settings", HabitusIcons.Settings)
}

@Composable
fun HabitusApp(
    database: HabitusDatabase,
    habitRepository: HabitRepository,
    taskRepository: TaskRepository,
    customViewRepository: CustomViewRepository,
    journalRepository: JournalRepository,
    settingsRepository: SettingsRepository,
    reminderScheduler: ReminderScheduler,
    healthConnectManager: HealthConnectManager,
    driveSyncManager: DriveSyncManager
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val syncUiState by driveSyncManager.uiState.collectAsStateWithLifecycle()
    val signInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        driveSyncManager.refreshAccountState()
    }

    LaunchedEffect(Unit) {
        if (driveSyncManager.connectedAccountEmail() != null) {
            driveSyncManager.syncNow()
        }
    }
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (settings.theme) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    HabitusTheme(darkTheme = useDarkTheme) {
        CompositionLocalProvider(
            LocalHabitusStrings provides stringsFor(settings.language),
            LocalHabitusHapticEnabled provides settings.hapticEnabled
        ) {
            val strings = LocalHabitusStrings.current
            val context = LocalContext.current
        var isUnlocked by rememberSaveable { mutableStateOf(!settings.appLockEnabled) }

        LaunchedEffect(settings.appLockEnabled) {
            if (!settings.appLockEnabled || !BiometricLockHelper.canAuthenticate(context)) {
                isUnlocked = true
            } else if (!isUnlocked && context is FragmentActivity) {
                BiometricLockHelper.authenticate(
                    activity = context,
                    onSuccess = { isUnlocked = true }
                )
            }
        }

        if (settings.appLockEnabled && !isUnlocked && BiometricLockHelper.canAuthenticate(context)) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(HabitusIcons.Lock, contentDescription = strings.appLockTitle)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(strings.appLocked, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = {
                        if (context is FragmentActivity) {
                            BiometricLockHelper.authenticate(
                                activity = context,
                                onSuccess = { isUnlocked = true }
                            )
                        }
                    }) {
                        Text(strings.unlockApp)
                    }
                }
            }
            return@CompositionLocalProvider
        }

        var selectedTab by rememberSaveable { mutableStateOf(HabitusTab.Tracker) }
        var showReports by rememberSaveable { mutableStateOf(false) }
        var showTimer by rememberSaveable { mutableStateOf(false) }
        var settingsStatus by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

        val trackerViewModel: TrackerViewModel = viewModel(
            factory = TrackerViewModel.Factory(habitRepository)
        )
        val tasksViewModel: TasksViewModel = viewModel(
            factory = TasksViewModel.Factory(taskRepository)
        )
        val reportsViewModel: ReportsViewModel = viewModel(
            key = "reports_${settings.startDayOfWeek}",
            factory = ReportsViewModel.Factory(
                habitDao = database.habitDao(),
                habitEntryDao = database.habitEntryDao(),
                overrideDao = database.habitPeriodOverrideDao(),
                weekStart = settings.startDayOfWeek
            )
        )
        val timerViewModel: TimerViewModel = viewModel(
            factory = TimerViewModel.Factory(
                habitRepository = habitRepository,
                onCountdownCompleted = { habitName ->
                    reminderScheduler.showTimerCompletionNotification(habitName)
                }
            )
        )
        val timerState by timerViewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            combine(
                database.habitDao().observeActiveHabits(),
                database.habitEntryDao().observeAllActiveEntries(),
                database.taskDao().observeActiveTasks(),
                database.customViewDao().observeViews(),
                settingsRepository.settings
            ) { _, _, _, _, _ -> Unit }
                .drop(1)
                .collect {
                    dev.ramondantas.habitus.widgets.WidgetUpdateHelper.updateAllWidgets(context)
                }
        }

        LaunchedEffect(syncUiState.accountEmail) {
            if (syncUiState.accountEmail != null) {
                combine(
                    database.habitDao().observeAllHabitsIncludingDeleted(),
                    database.habitEntryDao().observeAllEntriesIncludingDeleted(),
                    database.taskDao().observeAllTasksIncludingDeleted(),
                    database.journalDao().observeAllNotesIncludingDeleted(),
                    settingsRepository.settings
                ) { _, _, _, _, _ -> Unit }
                    .drop(1)
                    .collect {
                        driveSyncManager.triggerDebouncedSync()
                    }
            }
        }
        val journalViewModel: JournalViewModel = viewModel(
            factory = JournalViewModel.Factory(journalRepository, habitRepository)
        )
        val scheduleViewModel: ScheduleViewModel = viewModel(
            factory = ScheduleViewModel.Factory(
                reminderDao = database.reminderDao(),
                habitRepository = habitRepository,
                taskRepository = taskRepository,
                reminderScheduler = reminderScheduler
            )
        )

        if (showReports) {
            BackHandler { showReports = false }
            ReportsScreen(
                viewModel = reportsViewModel,
                onClose = { showReports = false }
            )
            return@CompositionLocalProvider
        }

        if (showTimer) {
            BackHandler { showTimer = false }
            TimerScreen(
                viewModel = timerViewModel,
                onClose = { showTimer = false }
            )
            return@CompositionLocalProvider
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    HabitusTab.entries.forEach { tab ->
                        val tabLabel = when (tab) {
                            HabitusTab.Tracker -> strings.tabTracker
                            HabitusTab.Journal -> strings.tabJournal
                            HabitusTab.Schedule -> strings.tabSchedule
                            HabitusTab.Settings -> strings.tabSettings
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tabLabel) },
                            label = { Text(tabLabel) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "tab_crossfade"
                ) { tab ->
                when (tab) {
                    HabitusTab.Tracker -> TrackerScreen(
                        viewModel = trackerViewModel,
                        tasksViewModel = tasksViewModel,
                        customViewRepository = customViewRepository,
                        startDayOfWeek = settings.startDayOfWeek,
                        activeTimerLabel = if (timerState.isRunning || timerState.isPaused) {
                            timerState.displayTimeFormatted
                        } else {
                            null
                        },
                        onOpenReports = { showReports = true },
                        onOpenTimer = { showTimer = true }
                    )
                    HabitusTab.Journal -> JournalScreen(viewModel = journalViewModel)
                    HabitusTab.Schedule -> ScheduleScreen(
                        viewModel = scheduleViewModel,
                        startDayOfWeek = settings.startDayOfWeek
                    )
                    HabitusTab.Settings -> SettingsScreen(
                        settings = settings,
                        onThemeSelected = settingsRepository::setTheme,
                        onStartDaySelected = settingsRepository::setStartDayOfWeek,
                        onAppLockToggled = settingsRepository::setAppLockEnabled,
                        onLanguageSelected = settingsRepository::setLanguage,
                        onHapticToggled = settingsRepository::setHapticEnabled,
                        onExportJson = {},
                        onImportJson = {},
                        statusMessage = settingsStatus,
                        syncUiState = syncUiState,
                        onConnectGoogle = {
                            signInLauncher.launch(driveSyncManager.buildSignInClient().signInIntent)
                        },
                        onDisconnectGoogle = driveSyncManager::signOut,
                        onSyncNow = {
                            scope.launch { driveSyncManager.syncNow() }
                        },
                        onExportUriSelected = { uri: Uri ->
                            scope.launch {
                                settingsStatus = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val habits = habitRepository.observeDayProgress().first().map { it.habit }
                                        val entries = habitRepository.observeAllActiveEntries().first()
                                        val tasks = taskRepository.observeAllTasks().first()
                                        val notes = journalRepository.observeFilteredNotes().first()
                                        val json = JsonBackupSerializer.serialize(
                                            HabitusBackupPayload(
                                                habits = habits,
                                                entries = entries,
                                                tasks = tasks,
                                                notes = notes,
                                                settings = settings
                                            )
                                        )
                                        context.contentResolver.openOutputStream(uri)?.use {
                                            it.write(json.toByteArray())
                                        }
                                        "Backup exported successfully"
                                    }.getOrElse { "Export failed: ${it.message}" }
                                }
                            }
                        },
                        onImportUriSelected = { uri: Uri ->
                            scope.launch {
                                settingsStatus = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val json = context.contentResolver.openInputStream(uri)
                                            ?.bufferedReader()
                                            ?.use { it.readText() }
                                            ?: error("Unable to read file")
                                        val payload = JsonBackupSerializer.deserialize(json)
                                        payload.habits.forEach { habitRepository.saveHabit(it) }
                                        payload.entries.forEach { habitRepository.restoreEntry(it) }
                                        payload.tasks.forEach { taskRepository.saveTask(it) }
                                        payload.notes.forEach { journalRepository.saveNote(it, logToLinkedHabit = false) }
                                        settingsRepository.setTheme(payload.settings.theme)
                                        settingsRepository.setStartDayOfWeek(payload.settings.startDayOfWeek)
                                        settingsRepository.setAppLockEnabled(payload.settings.appLockEnabled)
                                        settingsRepository.setHapticEnabled(payload.settings.hapticEnabled)
                                        settingsRepository.setLanguage(payload.settings.language)
                                        "Backup imported (${payload.habits.size} habits, ${payload.tasks.size} tasks)"
                                    }.getOrElse { "Import failed: ${it.message}" }
                                }
                            }
                        }
                    )
                }
                }
            }
        }
        }
    }
}
