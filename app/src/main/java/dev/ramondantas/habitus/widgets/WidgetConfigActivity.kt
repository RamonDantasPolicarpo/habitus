package dev.ramondantas.habitus.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.ramondantas.habitus.HabitusApplication
import dev.ramondantas.habitus.domain.model.ThemePreference
import dev.ramondantas.habitus.ui.theme.HabitusTheme
import kotlinx.coroutines.launch

private enum class ConfigKind {
    SINGLE_HABIT,
    HABIT_LIST,
    TASK_LIST,
    FOCUS_ONLY
}

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val providerClass = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)?.provider?.className.orEmpty()

        val configKind = when {
            providerClass.endsWith("HabitListWidgetReceiver") -> ConfigKind.HABIT_LIST
            providerClass.endsWith("TaskListWidgetReceiver") -> ConfigKind.TASK_LIST
            providerClass.endsWith("FocusHabitWidgetReceiver") -> ConfigKind.FOCUS_ONLY
            else -> ConfigKind.SINGLE_HABIT
        }

        val app = application as HabitusApplication
        val initial = WidgetPrefs.load(this, appWidgetId)

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (settings.theme) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> systemDark
            }

            HabitusTheme(darkTheme = useDark) {
                WidgetConfigScreen(
                    app = app,
                    appWidgetId = appWidgetId,
                    configKind = configKind,
                    initial = initial,
                    onSave = { updated ->
                        lifecycleScope.launch {
                            WidgetPrefs.save(this@WidgetConfigActivity, updated)
                            WidgetUpdateHelper.updateAllWidgets(this@WidgetConfigActivity)
                            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(RESULT_OK, resultValue)
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    app: HabitusApplication,
    appWidgetId: Int,
    configKind: ConfigKind,
    initial: WidgetConfig,
    onSave: (WidgetConfig) -> Unit
) {
    val habitsProgress by app.habitRepository.observeDayProgress().collectAsStateWithLifecycle(initialValue = emptyList())
    val customViews by app.customViewRepository.observeViews().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var themeMode by remember { mutableStateOf(initial.themeMode) }
    var selectedHabitId by remember { mutableStateOf(initial.habitId) }
    var habitListSource by remember { mutableStateOf(initial.habitListSource) }
    var customViewId by remember { mutableStateOf(initial.customViewId) }
    var selectedHabitIds by remember { mutableStateOf(initial.selectedHabitIds) }
    var taskListSource by remember { mutableStateOf(initial.taskListSource) }

    val effectiveHabitId = selectedHabitId ?: habitsProgress.firstOrNull()?.habit?.id

    Scaffold(
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            onSave(
                                initial.copy(
                                    appWidgetId = appWidgetId,
                                    themeMode = themeMode,
                                    habitId = effectiveHabitId,
                                    habitListSource = habitListSource,
                                    customViewId = customViewId ?: customViews.firstOrNull()?.id,
                                    selectedHabitIds = selectedHabitIds,
                                    taskListSource = taskListSource
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar Widget")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Configurar Widget",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            SectionTitle("Aparência")
            WidgetThemeMode.entries.forEach { mode ->
                OptionRow(
                    selected = themeMode == mode,
                    label = mode.label,
                    onClick = { themeMode = mode }
                )
            }

            when (configKind) {
                ConfigKind.SINGLE_HABIT -> {
                    SectionTitle("Hábito")
                    if (habitsProgress.isEmpty()) {
                        Text(
                            text = "Nenhum hábito cadastrado ainda.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        habitsProgress.forEach { item ->
                            OptionRow(
                                selected = effectiveHabitId == item.habit.id,
                                label = item.habit.name,
                                accentColor = Color(item.habit.colorArgb),
                                onClick = { selectedHabitId = item.habit.id }
                            )
                        }
                    }
                }

                ConfigKind.HABIT_LIST -> {
                    SectionTitle("Fonte dos Hábitos")
                    HabitListSource.entries.forEach { src ->
                        OptionRow(
                            selected = habitListSource == src,
                            label = src.label,
                            onClick = { habitListSource = src }
                        )
                    }

                    if (habitListSource == HabitListSource.CUSTOM_VIEW && customViews.isNotEmpty()) {
                        SectionTitle("Escolher Custom View")
                        customViews.forEach { view ->
                            OptionRow(
                                selected = (customViewId ?: customViews.firstOrNull()?.id) == view.id,
                                label = view.name,
                                onClick = { customViewId = view.id }
                            )
                        }
                    }

                    if (habitListSource == HabitListSource.MANUAL) {
                        SectionTitle("Selecionar Hábitos")
                        habitsProgress.forEach { item ->
                            val checked = item.habit.id in selectedHabitIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable {
                                        selectedHabitIds = if (checked) {
                                            selectedHabitIds - item.habit.id
                                        } else {
                                            selectedHabitIds + item.habit.id
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(item.habit.colorArgb))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(item.habit.name)
                            }
                        }
                    }
                }

                ConfigKind.TASK_LIST -> {
                    SectionTitle("Filtro de Tarefas")
                    TaskListSource.entries.forEach { src ->
                        OptionRow(
                            selected = taskListSource == src,
                            label = src.label,
                            onClick = { taskListSource = src }
                        )
                    }
                }

                ConfigKind.FOCUS_ONLY -> {
                    Text(
                        text = "Este widget mostra automaticamente o próximo hábito pendente do dia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun OptionRow(
    selected: Boolean,
    label: String,
    accentColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        if (accentColor != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
