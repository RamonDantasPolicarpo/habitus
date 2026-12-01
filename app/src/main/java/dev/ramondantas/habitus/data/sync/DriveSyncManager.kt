package dev.ramondantas.habitus.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.data.backup.HabitusBackupPayload
import dev.ramondantas.habitus.data.backup.JsonBackupSerializer
import dev.ramondantas.habitus.data.local.HabitDao
import dev.ramondantas.habitus.data.local.HabitEntity
import dev.ramondantas.habitus.data.local.HabitEntryDao
import dev.ramondantas.habitus.data.local.HabitEntryEntity
import dev.ramondantas.habitus.data.local.JournalDao
import dev.ramondantas.habitus.data.local.JournalNoteEntity
import dev.ramondantas.habitus.data.local.TaskDao
import dev.ramondantas.habitus.data.local.TaskEntity
import dev.ramondantas.habitus.data.repository.SettingsRepository
import dev.ramondantas.habitus.domain.SyncMergeEngine
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.domain.model.HabitEntry
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.HealthMetricType
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.JournalNote
import dev.ramondantas.habitus.domain.model.RepeatSchedule
import dev.ramondantas.habitus.domain.model.TaskItem
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import dev.ramondantas.habitus.domain.model.TrackingType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.util.concurrent.TimeUnit

data class SyncUiState(
    val accountEmail: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val lastError: String? = null
)

class DriveSyncManager(
    private val context: Context,
    private val habitDao: HabitDao,
    private val habitEntryDao: HabitEntryDao,
    private val taskDao: TaskDao,
    private val journalDao: JournalDao,
    private val settingsRepository: SettingsRepository,
    private val driveClient: DriveAppDataClient = DriveAppDataClient()
) {
    private val appContext = context.applicationContext
    private val syncPrefs = appContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
    private val syncMutex = Mutex()

    private val _uiState = MutableStateFlow(
        SyncUiState(
            accountEmail = connectedAccountEmail(),
            lastSyncedAtMillis = syncPrefs.getLong(KEY_LAST_SYNCED_AT, -1L).takeIf { it > 0L }
        )
    )
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    fun buildSignInClient(): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE))
            .build()
        return GoogleSignIn.getClient(appContext, options)
    }

    fun connectedAccountEmail(): String? =
        GoogleSignIn.getLastSignedInAccount(appContext)?.email

    fun refreshAccountState() {
        _uiState.update { it.copy(accountEmail = connectedAccountEmail()) }
    }

    fun signOut() {
        buildSignInClient().signOut().addOnCompleteListener {
            _uiState.update {
                it.copy(
                    accountEmail = null,
                    lastError = null
                )
            }
        }
    }

    suspend fun syncNow(): Result<Long> = syncMutex.withLock {
        val account = GoogleSignIn.getLastSignedInAccount(appContext)
        val androidAccount = account?.account
        if (androidAccount == null) {
            val error = IllegalStateException("Google account not connected")
            _uiState.update { it.copy(accountEmail = null, isSyncing = false, lastError = error.message) }
            return@withLock Result.failure(error)
        }

        _uiState.update {
            it.copy(
                accountEmail = account.email,
                isSyncing = true,
                lastError = null
            )
        }

        return@withLock try {
            val syncedAt = withContext(Dispatchers.IO) {
                val accessToken = GoogleAuthUtil.getToken(
                    appContext,
                    androidAccount,
                    "oauth2:$DRIVE_APPDATA_SCOPE"
                )

                val localPayload = readLocalPayload()
                val existingFileId = driveClient.findBackupFileId(accessToken)
                val mergedPayload = if (existingFileId != null) {
                    val remoteJson = driveClient.downloadBackupJson(accessToken, existingFileId)
                    val remotePayload = JsonBackupSerializer.deserialize(remoteJson)
                    SyncMergeEngine.merge(localPayload, remotePayload)
                } else {
                    localPayload
                }

                persistMergedPayload(mergedPayload)

                val now = System.currentTimeMillis()
                val payloadToUpload = mergedPayload.copy(exportedAtMillis = now)
                val serialized = JsonBackupSerializer.serialize(payloadToUpload)
                driveClient.uploadBackupJson(
                    accessToken = accessToken,
                    existingFileId = existingFileId,
                    jsonContent = serialized
                )
                now
            }

            syncPrefs.edit().putLong(KEY_LAST_SYNCED_AT, syncedAt).apply()
            _uiState.update {
                it.copy(
                    accountEmail = account.email,
                    isSyncing = false,
                    lastSyncedAtMillis = syncedAt,
                    lastError = null
                )
            }
            dev.ramondantas.habitus.widgets.WidgetUpdateHelper.updateAllWidgets(context)
            Result.success(syncedAt)
        } catch (e: CancellationException) {
            _uiState.update { it.copy(isSyncing = false) }
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    lastError = e.message ?: e::class.java.simpleName
                )
            }
            Result.failure(e)
        }
    }

    fun schedulePeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<DriveSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerDebouncedSync() {
        if (connectedAccountEmail() == null) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setInitialDelay(DEBOUNCE_DELAY_SECONDS, TimeUnit.SECONDS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            DEBOUNCED_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private suspend fun readLocalPayload(): HabitusBackupPayload {
        val habits = habitDao.observeAllHabitsIncludingDeleted().first().map { it.toDomain() }
        val entries = habitEntryDao.observeAllEntriesIncludingDeleted().first().map { it.toDomain() }
        val tasks = taskDao.observeAllTasksIncludingDeleted().first().map { it.toDomain() }
        val notes = journalDao.observeAllNotesIncludingDeleted().first().map { it.toDomain() }
        val settings = settingsRepository.settings.value

        return HabitusBackupPayload(
            habits = habits,
            entries = entries,
            tasks = tasks,
            notes = notes,
            settings = settings,
            exportedAtMillis = System.currentTimeMillis()
        )
    }

    private suspend fun persistMergedPayload(payload: HabitusBackupPayload) {
        payload.habits.forEach { habit ->
            habitDao.upsert(habit.toEntity())
        }
        val habitIds = payload.habits.mapTo(HashSet()) { it.id }
        payload.entries.forEach { entry ->
            if (entry.habitId in habitIds) {
                habitEntryDao.upsert(entry.toEntity())
            }
        }
        payload.tasks.forEach { task ->
            taskDao.upsertTask(task.toEntity())
        }
        payload.notes.forEach { note ->
            journalDao.upsert(note.toEntity())
        }
        settingsRepository.updateSettings(payload.settings)
    }

    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val SYNC_PREFS_NAME = "habitus_sync_prefs"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at_millis"
        private const val PERIODIC_WORK_NAME = "habitus_drive_periodic_sync"
        private const val DEBOUNCED_WORK_NAME = "habitus_drive_debounced_sync"
        private const val DEBOUNCE_DELAY_SECONDS = 15L
    }
}

class DriveSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? HabitusApplication ?: return Result.failure()
        return app.driveSyncManager.syncNow().fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }
}

private fun HabitEntity.toDomain(): Habit {
    val days = repeatDaysCsv
        .split(",")
        .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let { DayOfWeek.valueOf(it) } }
        .toSet()
    val tags = tagsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    return Habit(
        id = id,
        name = name,
        colorArgb = colorArgb,
        trackingType = TrackingType.valueOf(trackingType),
        targetAmount = targetAmount,
        incrementStep = incrementStep,
        durationPeriod = DurationPeriod.valueOf(durationPeriod),
        goalType = GoalType.valueOf(goalType),
        unit = HabitUnit.valueOf(unit),
        customUnitLabel = customUnitLabel,
        repeatSchedule = RepeatSchedule(daysOfWeek = days, timesPerPeriod = timesPerPeriod),
        tags = tags,
        healthMetricType = healthMetricType?.let { HealthMetricType.valueOf(it) },
        milestoneMillis = milestoneMillis,
        lastResetAtMillis = lastResetAtMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        deletedAtMillis = deletedAtMillis
    )
}

private fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    colorArgb = colorArgb,
    trackingType = trackingType.name,
    targetAmount = targetAmount,
    incrementStep = incrementStep,
    durationPeriod = durationPeriod.name,
    goalType = goalType.name,
    unit = unit.name,
    customUnitLabel = customUnitLabel,
    repeatDaysCsv = repeatSchedule.daysOfWeek.joinToString(",") { it.name },
    timesPerPeriod = repeatSchedule.timesPerPeriod,
    tagsCsv = tags.joinToString(","),
    healthMetricType = healthMetricType?.name,
    milestoneMillis = milestoneMillis,
    lastResetAtMillis = lastResetAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun HabitEntryEntity.toDomain(): HabitEntry = HabitEntry(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    isReset = isReset,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)

private fun HabitEntry.toEntity(): HabitEntryEntity = HabitEntryEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    amount = amount,
    isReset = isReset,
    timestampMillis = timestampMillis,
    deletedAtMillis = deletedAtMillis
)

private fun TaskEntity.toDomain(): TaskItem = TaskItem(
    id = id,
    title = title,
    colorArgb = colorArgb,
    dueEpochDay = dueEpochDay,
    dueTimeMinutes = dueTimeMinutes,
    repeatType = TaskRepeatType.entries.find { it.name == repeatType } ?: TaskRepeatType.NONE,
    repeatDaysOfWeek = repeatDaysCsv
        .split(",")
        .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let { runCatching { java.time.DayOfWeek.valueOf(it) }.getOrNull() } }
        .toSet(),
    repeatDayOfMonth = repeatDayOfMonth,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    colorArgb = colorArgb,
    dueEpochDay = dueEpochDay,
    dueTimeMinutes = dueTimeMinutes,
    repeatType = repeatType.name,
    repeatDaysCsv = repeatDaysOfWeek.sortedBy { it.value }.joinToString(",") { it.name },
    repeatDayOfMonth = repeatDayOfMonth,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)

private fun JournalNoteEntity.toDomain(): JournalNote {
    val parsedLabels = labelsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val parsedType = JournalEntryType.entries.find { it.name == entryType } ?: JournalEntryType.NOTE
    return JournalNote(
        id = id,
        title = title,
        body = body,
        labels = parsedLabels,
        entryType = parsedType,
        linkedHabitId = linkedHabitId,
        moodPercent = moodPercent,
        wordCount = wordCount,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        deletedAtMillis = deletedAtMillis
    )
}

private fun JournalNote.toEntity(): JournalNoteEntity = JournalNoteEntity(
    id = id,
    title = title,
    body = body,
    labelsCsv = labels.joinToString(","),
    entryType = entryType.name,
    linkedHabitId = linkedHabitId,
    moodPercent = moodPercent,
    wordCount = wordCount,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
    deletedAtMillis = deletedAtMillis
)
