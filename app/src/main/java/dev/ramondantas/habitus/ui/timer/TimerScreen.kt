package dev.ramondantas.habitus.ui.timer

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ramondantas.habitus.domain.TimerEvent
import dev.ramondantas.habitus.domain.TimerEventType
import dev.ramondantas.habitus.domain.TimerMode
import dev.ramondantas.habitus.domain.TimerState
import dev.ramondantas.habitus.domain.model.Habit
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.performSubtleLogFeedback
import dev.ramondantas.habitus.ui.theme.timerEventLabel
import dev.ramondantas.habitus.ui.theme.timerModeLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CountdownPresetsMinutes = listOf(15, 25, 45, 60)
private val EventTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHabitusStrings.current
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()

    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var lastNotifiedCompleteTimestamp by remember { mutableStateOf<Long?>(null) }

    val latestCompleteEvent = state.events.lastOrNull { it.type == TimerEventType.COMPLETE }
    LaunchedEffect(latestCompleteEvent) {
        if (latestCompleteEvent != null &&
            latestCompleteEvent.timestampMillis != lastNotifiedCompleteTimestamp
        ) {
            lastNotifiedCompleteTimestamp = latestCompleteEvent.timestampMillis
            if (state.completionNotificationEnabled) {
                playTimerCompletionFeedback(context)
            }
        }
    }

    val isSessionActive = state.isRunning || state.isPaused
    val focusedHabit = habits.firstOrNull { it.id == state.focusedHabitId }
    val ringColor = focusedHabit?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.primary

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.timerTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TimerModeTabs(
                selectedMode = state.mode,
                enabled = !isSessionActive,
                onSelectMode = viewModel::setMode
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.completionNotification,
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = state.completionNotificationEnabled,
                    onCheckedChange = viewModel::setCompletionNotificationEnabled
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FocusHabitDropdown(
                habits = habits,
                focusedHabit = focusedHabit,
                onSelectHabit = viewModel::setFocusedHabit
            )

            if (!isSessionActive && state.mode == TimerMode.COUNTDOWN) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isCustomDuration = CountdownPresetsMinutes.none { it * 60 == state.targetSeconds }
                    CountdownPresetsMinutes.forEach { minutes ->
                        FilterChip(
                            selected = state.targetSeconds == minutes * 60,
                            onClick = { viewModel.setTargetMinutes(minutes) },
                            label = { Text("$minutes ${strings.unitMinutePlural}") }
                        )
                    }
                    FilterChip(
                        selected = isCustomDuration,
                        onClick = { showCustomDurationDialog = true },
                        label = { Text(strings.timerCustomDuration) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                TimerProgressRing(
                    state = state,
                    activeColor = ringColor,
                    modifier = Modifier.size(210.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.displayTimeFormatted,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = focusedHabit?.name ?: strings.timerModeLabel(state.mode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TimerControlsRow(
                state = state,
                onStart = viewModel::start,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onLap = viewModel::recordLap,
                onStop = viewModel::stop
            )

            Spacer(modifier = Modifier.height(20.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.mode == TimerMode.STOPWATCH && state.laps.isNotEmpty()) {
                    item(key = "laps_header") {
                        Text(
                            text = strings.timerLapsHeader,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    val cumulativeLaps = state.laps.runningFold(0L) { acc, lap -> acc + lap }.drop(1)
                    val reversedLapIndices = state.laps.indices.reversed().toList()
                    items(reversedLapIndices, key = { idx -> "lap_$idx" }) { index ->
                        TimerLapRow(
                            lapNumber = index + 1,
                            lapSeconds = state.laps[index],
                            cumulativeSeconds = cumulativeLaps[index]
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                    item(key = "laps_spacer") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                item(key = "events_header") {
                    Text(
                        text = strings.sessionEvents,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (state.events.isEmpty()) {
                    item(key = "events_empty") {
                        Text(
                            text = strings.noEventsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.events.reversed()) { event ->
                        TimerEventRow(event = event)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }

    if (showCustomDurationDialog) {
        CustomCountdownDialog(
            initialTotalSeconds = state.targetSeconds,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { totalSeconds ->
                viewModel.setTargetSeconds(totalSeconds)
                showCustomDurationDialog = false
            }
        )
    }
}

@Composable
private fun TimerModeTabs(
    selectedMode: TimerMode,
    enabled: Boolean,
    onSelectMode: (TimerMode) -> Unit
) {
    val strings = LocalHabitusStrings.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimerMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { onSelectMode(mode) }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.timerModeLabel(mode),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusHabitDropdown(
    habits: List<Habit>,
    focusedHabit: Habit?,
    onSelectHabit: (String?) -> Unit
) {
    val strings = LocalHabitusStrings.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = strings.focusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (focusedHabit != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(focusedHabit.colorArgb))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = focusedHabit?.name ?: strings.none,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = strings.selectFocusHabit
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(strings.none) },
                onClick = {
                    onSelectHabit(null)
                    expanded = false
                }
            )
            habits.forEach { habit ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(habit.colorArgb))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(habit.name)
                        }
                    },
                    onClick = {
                        onSelectHabit(habit.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TimerProgressRing(
    state: TimerState,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepFraction = when (state.mode) {
        TimerMode.COUNTDOWN -> state.progressFraction
        TimerMode.STOPWATCH -> if (state.elapsedSeconds == 0) 0f else (state.elapsedSeconds % 60) / 60f
    }

    Canvas(modifier = modifier) {
        val strokeWidth = 12.dp.toPx()
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        if (sweepFraction > 0f) {
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * sweepFraction,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun TimerControlsRow(
    state: TimerState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onLap: () -> Unit,
    onStop: () -> Unit
) {
    val strings = LocalHabitusStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        when {
            !state.isRunning && !state.isPaused -> {
                Button(onClick = onStart) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.timerStart)
                }
            }
            state.isRunning -> {
                Button(onClick = onPause) {
                    Icon(imageVector = Icons.Default.Pause, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.timerPause)
                }
                if (state.mode == TimerMode.STOPWATCH) {
                    OutlinedButton(onClick = onLap) {
                        Text(strings.timerLap)
                    }
                }
                OutlinedButton(onClick = onStop) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.timerStop)
                }
            }
            state.isPaused -> {
                Button(onClick = onResume) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.timerResume)
                }
                if (state.mode == TimerMode.STOPWATCH) {
                    OutlinedButton(onClick = onLap) {
                        Text(strings.timerLap)
                    }
                }
                OutlinedButton(onClick = onStop) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.timerStop)
                }
            }
        }
    }
}

@Composable
private fun TimerEventRow(event: TimerEvent) {
    val strings = LocalHabitusStrings.current
    val formattedTime = remember(event.timestampMillis) {
        Instant.ofEpochMilli(event.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(EventTimeFormatter)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = strings.timerEventLabel(event.type),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = formattedTime,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimerLapRow(
    lapNumber: Int,
    lapSeconds: Long,
    cumulativeSeconds: Long
) {
    val strings = LocalHabitusStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${strings.timerLap} #$lapNumber",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "+${formatDurationSeconds(lapSeconds)} (${formatDurationSeconds(cumulativeSeconds)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CustomCountdownDialog(
    initialTotalSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val strings = LocalHabitusStrings.current
    var minutesText by remember { mutableStateOf((initialTotalSeconds / 60).toString()) }
    var secondsText by remember { mutableStateOf((initialTotalSeconds % 60).toString()) }

    val parsedMinutes = minutesText.toIntOrNull() ?: 0
    val parsedSeconds = secondsText.toIntOrNull() ?: 0
    val totalSeconds = parsedMinutes * 60 + parsedSeconds

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.timerCustomDuration) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { input ->
                        minutesText = input.filter(Char::isDigit).take(3)
                    },
                    label = { Text(strings.timerMinutesLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = secondsText,
                    onValueChange = { input ->
                        secondsText = input.filter(Char::isDigit).take(2)
                    },
                    label = { Text(strings.timerSecondsLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
        confirmButton = {
            TextButton(
                enabled = totalSeconds > 0,
                onClick = { onConfirm(totalSeconds) }
            ) {
                Text(strings.save)
            }
        }
    )
}

private fun formatDurationSeconds(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600L
    val minutes = (safeSeconds % 3600L) / 60L
    val seconds = safeSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun playTimerCompletionFeedback(context: Context) {
    performSubtleLogFeedback(context, true)
    val playedRingtone = runCatching {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return@runCatching false
        val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching false
        ringtone.play()
        true
    }.getOrDefault(false)

    if (!playedRingtone) {
        runCatching {
            val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
        }
    }
}
