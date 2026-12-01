package dev.ramondantas.habitus.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.ramondantas.habitus.domain.ReportTimeframe
import dev.ramondantas.habitus.domain.TimerEventType
import dev.ramondantas.habitus.domain.TimerMode
import dev.ramondantas.habitus.domain.model.AppLanguage
import dev.ramondantas.habitus.domain.model.BuiltInView
import dev.ramondantas.habitus.domain.model.DurationPeriod
import dev.ramondantas.habitus.domain.model.GoalType
import dev.ramondantas.habitus.domain.model.HabitUnit
import dev.ramondantas.habitus.domain.model.HealthMetricType
import dev.ramondantas.habitus.domain.model.JournalEntryType
import dev.ramondantas.habitus.domain.model.TaskRepeatType
import dev.ramondantas.habitus.domain.model.TrackingType
import dev.ramondantas.habitus.domain.model.ViewCompletionMode
import java.util.Locale

@Immutable
interface HabitusStrings {
    val tabTracker: String
    val tabJournal: String
    val tabSchedule: String
    val tabSettings: String
    val today: String
    val habits: String
    val emptyHabitsHint: String
    val skipped: String
    val failed: String
    val settingsTitle: String
    val appearanceSection: String
    val themeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val languageLabel: String
    val calendarSection: String
    val startWeekOn: String
    val securitySection: String
    val appLockTitle: String
    val appLockSubtitle: String
    val driveSyncSection: String
    val driveSyncDesc: String
    val connectGoogle: String
    val connectedAs: String
    val lastSynced: String
    val notSyncedYet: String
    val syncNow: String
    val syncing: String
    val disconnect: String
    val backupSection: String
    val exportJson: String
    val importJson: String
    val detailTrackTab: String
    val detailStatsTab: String
    val detailHistoryTab: String
    val currentStreak: String
    val bestStreak: String
    val totalLogged: String
    val noEntriesYet: String
    val editHabit: String
    val skipPeriod: String
    val markFailed: String
    val clearStatus: String
    val deleteHabit: String
    val editEntry: String
    val amount: String
    val save: String
    val cancel: String
    val delete: String
    val insertAmount: String
    val goalLabel: String
    val noActivityDay: String
    val statsAll: String
    val statsYear: String
    val statsMonth: String
    val statsWeek: String
    val statsDay: String
    val totalPrefix: String
    val averagePrefix: String
    val perHour: String
    val perDay: String
    val perWeek: String
    val perMonth: String
    val habitRecords: String
    val dailyRecord: String
    val daysUnit: String
    val skipAction: String
    val failAction: String
    val entryTimeLabel: String
    val aboutSection: String
    val aboutDescription: String
    val githubRepoLabel: String
    val hapticTitle: String
    val hapticSubtitle: String
    val confirmDeleteHabitTitle: String
    val confirmDeleteHabitMessage: String
    val confirmDeleteTaskTitle: String
    val confirmDeleteTaskMessage: String
    val appLocked: String
    val unlockApp: String
    val backupSectionDesc: String
    val biometricUnavailable: String
    val quitResetHistory: String
    val quitMilestoneLabel: String
    val quitConfirmResetTitle: String
    val quitConfirmResetMessage: String
    val quitResetAction: String
    val timerCustomDuration: String
    val timerMinutesLabel: String
    val timerSecondsLabel: String
    val timerLap: String
    val timerLapsHeader: String
    val taskCustomDate: String
    val taskTimeLabel: String
    val taskClearTime: String
    val confirmDeleteNoteTitle: String
    val confirmDeleteNoteMessage: String
    val confirmDeleteReminderTitle: String
    val confirmDeleteReminderMessage: String
    val confirmDeleteViewTitle: String
    val confirmDeleteViewMessage: String
    // Locale & formatting
    val locale: Locale
    val shortDatePattern: String
    val timestampPattern: String
    val use24HourTime: Boolean
    // Common
    val create: String
    val close: String
    val none: String
    val tomorrow: String
    val yesterday: String
    val colorLabel: String
    val search: String
    val clearSearch: String
    val completed: String
    // Tasks
    val toDoList: String
    val collapseTasks: String
    val expandTasks: String
    val addTask: String
    val emptyTasksHint: String
    val newTask: String
    val editTask: String
    val taskTitleLabel: String
    val dueDateLabel: String
    val noDate: String
    val repeatLabel: String
    val repeatOnce: String
    val repeatDaily: String
    val repeatWeekly: String
    val repeatMonthly: String
    val repeatDaysOfWeekLabel: String
    val repeatDayOfMonthLabel: (Int) -> String
    val chooseDayOfMonthTitle: String
    // Habit Editor
    val newHabit: String
    val habitNameLabel: String
    val typeLabel: String
    val trackingCount: String
    val trackingSince: String
    val trackingHealthConnect: String
    val healthConnectMetricLabel: String
    val healthSteps: String
    val healthDistanceKm: String
    val healthWorkoutMinutes: String
    val healthCaloriesBurned: String
    val healthWeightKg: String
    val milestoneDaysLabel: String
    val targetLabel: String
    val stepLabel: String
    val goalCriteriaLabel: String
    val goalAtLeast: String
    val goalLessThan: String
    val periodLabel: String
    val periodHourly: String
    val periodDaily: String
    val periodWeekly: String
    val periodMonthly: String
    val periodYearly: String
    val periodAllTime: String
    val repeatDaysHint: String
    val unitLabel: String
    val unitTimeSingular: String
    val unitTimePlural: String
    val unitMinuteSingular: String
    val unitMinutePlural: String
    val unitHourSingular: String
    val unitHourPlural: String
    val unitCupSingular: String
    val unitCupPlural: String
    val unitPageSingular: String
    val unitPagePlural: String
    val unitStepSingular: String
    val unitStepPlural: String
    val unitKmSingular: String
    val unitKmPlural: String
    val unitMileSingular: String
    val unitMilePlural: String
    val unitCalorieSingular: String
    val unitCaloriePlural: String
    val unitCustomSingular: String
    val unitCustomPlural: String
    val customUnitLabel: String
    val tagsOptionalHint: String
    val tagsPlaceholder: String
    // Custom Views
    val viewsAndDisplay: String
    val builtInViews: String
    val viewToday: String
    val viewAllHabits: String
    val viewAllTasks: String
    val customViews: String
    val tagsPrefix: String
    val defaultLabel: String
    val completedItems: String
    val completionModeOrdered: String
    val completionModeBottom: String
    val completionModeHidden: String
    val addCustomViewButton: String
    val newCustomView: String
    val viewNameLabel: String
    val filterByTags: String
    val tagsCommaSeparated: String
    // Reports
    val habitReports: String
    val previousPeriod: String
    val nextPeriod: String
    val noActiveHabits: String
    // Timer
    val timerTitle: String
    val timerStopwatch: String
    val timerCountdown: String
    val completionNotification: String
    val sessionEvents: String
    val noEventsYet: String
    val focusLabel: String
    val selectFocusHabit: String
    val timerStart: String
    val timerPause: String
    val timerStop: String
    val timerResume: String
    val timerEventStart: String
    val timerEventPause: String
    val timerEventResume: String
    val timerEventStop: String
    val timerEventComplete: String
    // Journal
    val newJournalEntry: String
    val editJournalEntry: String
    val searchJournalPlaceholder: String
    val entryTypeNote: String
    val entryTypeMood: String
    val entryTypeHabitLog: String
    val noJournalEntries: String
    val emptyJournalHint: String
    val checked: String
    val unchecked: String
    val moreLinesSuffix: String
    val moodLabel: String
    val wordSingular: String
    val wordPlural: String
    val titleOptional: String
    val entryTypeLabel: String
    val addChecklistItem: String
    val writeNotePlaceholder: String
    val labelsCommaSeparated: String
    val linkToHabit: String
    // Schedule
    val addReminderBlock: String
    val previousWeek: String
    val nextWeek: String
    val newReminderBlock: String
    val editReminderBlock: String
    val habitSingular: String
    val taskSingular: String
    val createHabitFirst: String
    val createTaskFirst: String
    val timeLabel: String
    val reminderEnabled: String
    // Health Connect Badge
    val healthSyncingPrefix: String
    val healthUnavailable: String
    val healthPermissionRequired: String
    val healthSyncFailed: String
    val healthSyncPrefix: String
}

object PtBrStrings : HabitusStrings {
    override val tabTracker = "Hábitos"
    override val tabJournal = "Diário"
    override val tabSchedule = "Agenda"
    override val tabSettings = "Ajustes"
    override val today = "Hoje"
    override val habits = "Hábitos"
    override val emptyHabitsHint = "Toque em + para criar seu primeiro hábito"
    override val skipped = "Pulado"
    override val failed = "Falhou"
    override val settingsTitle = "Ajustes"
    override val appearanceSection = "Aparência"
    override val themeLabel = "Tema"
    override val themeSystem = "Sistema"
    override val themeLight = "Claro"
    override val themeDark = "Escuro"
    override val languageLabel = "Idioma"
    override val calendarSection = "Calendário"
    override val startWeekOn = "Início da semana"
    override val securitySection = "Segurança"
    override val appLockTitle = "Bloqueio do app (Biometria)"
    override val appLockSubtitle = "Exigir biometria ou senha do aparelho ao abrir"
    override val driveSyncSection = "Sincronização Google Drive"
    override val driveSyncDesc = "Sincronize hábitos, registros, tarefas e notas entre dispositivos via appDataFolder."
    override val connectGoogle = "Conectar conta Google"
    override val connectedAs = "Conectado:"
    override val lastSynced = "Última sincronização:"
    override val notSyncedYet = "Ainda não sincronizado"
    override val syncNow = "Sincronizar agora"
    override val syncing = "Sincronizando..."
    override val disconnect = "Desconectar"
    override val backupSection = "Backup e Restauração"
    override val exportJson = "Exportar JSON"
    override val importJson = "Importar JSON"
    override val detailTrackTab = "Acompanhar"
    override val detailStatsTab = "Estatísticas"
    override val detailHistoryTab = "Histórico"
    override val currentStreak = "Sequência atual"
    override val bestStreak = "Melhor sequência"
    override val totalLogged = "Total registrado"
    override val noEntriesYet = "Nenhum registro encontrado"
    override val editHabit = "Editar hábito"
    override val skipPeriod = "Pular período"
    override val markFailed = "Marcar como falho"
    override val clearStatus = "Limpar status"
    override val deleteHabit = "Excluir hábito"
    override val editEntry = "Editar registro"
    override val amount = "Quantidade"
    override val save = "Salvar"
    override val cancel = "Cancelar"
    override val delete = "Excluir"
    override val insertAmount = "Inserir"
    override val goalLabel = "Meta"
    override val noActivityDay = "Nenhuma atividade"
    override val statsAll = "Tudo"
    override val statsYear = "Ano"
    override val statsMonth = "Mês"
    override val statsWeek = "Semana"
    override val statsDay = "Dia"
    override val totalPrefix = "Total"
    override val averagePrefix = "Média"
    override val perHour = "por hora"
    override val perDay = "por dia"
    override val perWeek = "por semana"
    override val perMonth = "por mês"
    override val habitRecords = "Recordes do hábito"
    override val dailyRecord = "Recorde diário"
    override val daysUnit = "dias"
    override val skipAction = "Pular"
    override val failAction = "Falhar"
    override val entryTimeLabel = "Horário (HH:mm)"
    override val aboutSection = "Sobre"
    override val aboutDescription = "Código aberto no GitHub — sem paywall, offline-first."
    override val githubRepoLabel = "Abrir repositório no GitHub"
    override val hapticTitle = "Vibração ao registrar"
    override val hapticSubtitle = "Pequena resposta tátil ao adicionar progresso"
    override val confirmDeleteHabitTitle = "Excluir hábito?"
    override val confirmDeleteHabitMessage = "Isso removerá o hábito e seus registros ativos."
    override val confirmDeleteTaskTitle = "Excluir tarefa?"
    override val confirmDeleteTaskMessage = "Esta tarefa será removida permanentemente."
    override val appLocked = "Habitus está bloqueado"
    override val unlockApp = "Desbloquear"
    override val backupSectionDesc = "Exporte ou restaure todos os hábitos, registros, tarefas, notas e ajustes em JSON."
    override val biometricUnavailable = "Configure biometria ou senha do aparelho para ativar"
    override val quitResetHistory = "Histórico de reinícios"
    override val quitMilestoneLabel = "Marco"
    override val quitConfirmResetTitle = "Reiniciar contagem?"
    override val quitConfirmResetMessage = "Seu contador atual será zerado e o reinício ficará salvo no histórico."
    override val quitResetAction = "Reiniciar"
    override val timerCustomDuration = "Personalizado"
    override val timerMinutesLabel = "Minutos"
    override val timerSecondsLabel = "Segundos"
    override val timerLap = "Volta"
    override val timerLapsHeader = "Voltas"
    override val taskCustomDate = "Escolher data"
    override val taskTimeLabel = "Horário (opcional)"
    override val taskClearTime = "Limpar horário"
    override val confirmDeleteNoteTitle = "Excluir nota?"
    override val confirmDeleteNoteMessage = "Esta nota será removida do diário."
    override val confirmDeleteReminderTitle = "Excluir lembrete?"
    override val confirmDeleteReminderMessage = "Este lembrete agendado será removido."
    override val confirmDeleteViewTitle = "Excluir visualização?"
    override val confirmDeleteViewMessage = "Esta visualização personalizada será removida."
    override val locale = Locale("pt", "BR")
    override val shortDatePattern = "d MMM"
    override val timestampPattern = "d MMM, HH:mm"
    override val use24HourTime = true
    override val create = "Criar"
    override val close = "Fechar"
    override val none = "Nenhum"
    override val tomorrow = "Amanhã"
    override val yesterday = "Ontem"
    override val colorLabel = "Cor"
    override val search = "Buscar"
    override val clearSearch = "Limpar busca"
    override val completed = "Concluída"
    override val toDoList = "Lista de tarefas"
    override val collapseTasks = "Recolher tarefas"
    override val expandTasks = "Expandir tarefas"
    override val addTask = "Adicionar tarefa"
    override val emptyTasksHint = "Nenhuma tarefa para hoje. Toque em + para adicionar."
    override val newTask = "Nova tarefa"
    override val editTask = "Editar tarefa"
    override val taskTitleLabel = "Título da tarefa"
    override val dueDateLabel = "Prazo"
    override val noDate = "Sem data"
    override val repeatLabel = "Repetir"
    override val repeatOnce = "Uma vez"
    override val repeatDaily = "Diária"
    override val repeatWeekly = "Semanal"
    override val repeatMonthly = "Mensal"
    override val repeatDaysOfWeekLabel = "Dias da semana"
    override val repeatDayOfMonthLabel: (Int) -> String = { day -> "Todo dia $day" }
    override val chooseDayOfMonthTitle = "Dia do mês"
    override val newHabit = "Novo hábito"
    override val habitNameLabel = "Nome do hábito"
    override val typeLabel = "Tipo"
    override val trackingCount = "Contagem"
    override val trackingSince = "Abstinência / Desde"
    override val trackingHealthConnect = "Health Connect"
    override val healthConnectMetricLabel = "Métrica do Health Connect"
    override val healthSteps = "Passos"
    override val healthDistanceKm = "Distância (km)"
    override val healthWorkoutMinutes = "Treino (min)"
    override val healthCaloriesBurned = "Calorias"
    override val healthWeightKg = "Peso (kg)"
    override val milestoneDaysLabel = "Marco (dias, opcional)"
    override val targetLabel = "Meta"
    override val stepLabel = "Incremento (+)"
    override val goalCriteriaLabel = "Critério"
    override val goalAtLeast = "Pelo menos"
    override val goalLessThan = "Menos de"
    override val periodLabel = "Período"
    override val periodHourly = "Por hora"
    override val periodDaily = "Diário"
    override val periodWeekly = "Semanal"
    override val periodMonthly = "Mensal"
    override val periodYearly = "Anual"
    override val periodAllTime = "Todo o período"
    override val repeatDaysHint = "Dias da semana (vazio = todos os dias)"
    override val unitLabel = "Unidade"
    override val unitTimeSingular = "vez"
    override val unitTimePlural = "vezes"
    override val unitMinuteSingular = "min"
    override val unitMinutePlural = "min"
    override val unitHourSingular = "h"
    override val unitHourPlural = "h"
    override val unitCupSingular = "copo"
    override val unitCupPlural = "copos"
    override val unitPageSingular = "página"
    override val unitPagePlural = "páginas"
    override val unitStepSingular = "passo"
    override val unitStepPlural = "passos"
    override val unitKmSingular = "km"
    override val unitKmPlural = "km"
    override val unitMileSingular = "milha"
    override val unitMilePlural = "milhas"
    override val unitCalorieSingular = "cal"
    override val unitCaloriePlural = "cal"
    override val unitCustomSingular = "personalizada"
    override val unitCustomPlural = "personalizada"
    override val customUnitLabel = "Nome da unidade personalizada"
    override val tagsOptionalHint = "Tags (opcional, separadas por vírgula)"
    override val tagsPlaceholder = "ex.: manhã, saúde"
    override val viewsAndDisplay = "Visualizações e exibição"
    override val builtInViews = "Visualizações padrão"
    override val viewToday = "Hoje"
    override val viewAllHabits = "Todos os hábitos"
    override val viewAllTasks = "Todas as tarefas"
    override val customViews = "Visualizações personalizadas"
    override val tagsPrefix = "Tags"
    override val defaultLabel = "Padrão"
    override val completedItems = "Itens concluídos"
    override val completionModeOrdered = "Manter na ordem"
    override val completionModeBottom = "Mover para o final"
    override val completionModeHidden = "Ocultar concluídos"
    override val addCustomViewButton = "+ Nova visualização personalizada"
    override val newCustomView = "Nova visualização personalizada"
    override val viewNameLabel = "Nome da visualização"
    override val filterByTags = "Filtrar por tags"
    override val tagsCommaSeparated = "Tags (separadas por vírgula)"
    override val habitReports = "Relatórios"
    override val previousPeriod = "Período anterior"
    override val nextPeriod = "Próximo período"
    override val noActiveHabits = "Nenhum hábito ativo ainda"
    override val timerTitle = "Temporizador"
    override val timerStopwatch = "Cronômetro"
    override val timerCountdown = "Contagem regressiva"
    override val completionNotification = "Notificação ao concluir"
    override val sessionEvents = "Eventos da sessão"
    override val noEventsYet = "Nenhum evento registrado ainda."
    override val focusLabel = "Foco:"
    override val selectFocusHabit = "Selecionar hábito em foco"
    override val timerStart = "Iniciar"
    override val timerPause = "Pausar"
    override val timerStop = "Parar"
    override val timerResume = "Retomar"
    override val timerEventStart = "Início"
    override val timerEventPause = "Pausa"
    override val timerEventResume = "Retomada"
    override val timerEventStop = "Parada"
    override val timerEventComplete = "Concluído"
    override val newJournalEntry = "Nova entrada no diário"
    override val editJournalEntry = "Editar entrada do diário"
    override val searchJournalPlaceholder = "Buscar notas, rótulos..."
    override val entryTypeNote = "Nota"
    override val entryTypeMood = "Humor"
    override val entryTypeHabitLog = "Registro de hábito"
    override val noJournalEntries = "Nenhuma entrada no diário ainda"
    override val emptyJournalHint = "Toque em + para registrar uma nota, humor ou reflexão"
    override val checked = "Marcado"
    override val unchecked = "Desmarcado"
    override val moreLinesSuffix = "linhas"
    override val moodLabel = "Humor"
    override val wordSingular = "palavra"
    override val wordPlural = "palavras"
    override val titleOptional = "Título (opcional)"
    override val entryTypeLabel = "Tipo de entrada"
    override val addChecklistItem = "Adicionar item de lista"
    override val writeNotePlaceholder = "Escreva sua nota..."
    override val labelsCommaSeparated = "Rótulos (separados por vírgula)"
    override val linkToHabit = "Vincular a um hábito"
    override val addReminderBlock = "Adicionar lembrete"
    override val previousWeek = "Semana anterior"
    override val nextWeek = "Próxima semana"
    override val newReminderBlock = "Novo lembrete"
    override val editReminderBlock = "Editar lembrete"
    override val habitSingular = "Hábito"
    override val taskSingular = "Tarefa"
    override val createHabitFirst = "Crie um hábito primeiro para agendar."
    override val createTaskFirst = "Crie uma tarefa primeiro para agendar."
    override val timeLabel = "Horário"
    override val reminderEnabled = "Lembrete ativado"
    override val healthSyncingPrefix = "Sincronizando"
    override val healthUnavailable = "Health Connect indisponível"
    override val healthPermissionRequired = "Permitir acesso ao Health"
    override val healthSyncFailed = "Falha na sincronização"
    override val healthSyncPrefix = "Sincronizar"
}

object EnStrings : HabitusStrings {
    override val tabTracker = "Tracker"
    override val tabJournal = "Journal"
    override val tabSchedule = "Schedule"
    override val tabSettings = "Settings"
    override val today = "Today"
    override val habits = "Habits"
    override val emptyHabitsHint = "Tap + to create your first habit"
    override val skipped = "Skipped"
    override val failed = "Failed"
    override val settingsTitle = "Settings"
    override val appearanceSection = "Appearance"
    override val themeLabel = "Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val languageLabel = "Language"
    override val calendarSection = "Calendar"
    override val startWeekOn = "Start week on"
    override val securitySection = "Security"
    override val appLockTitle = "App Lock (Biometric)"
    override val appLockSubtitle = "Require biometric or device credential on launch"
    override val driveSyncSection = "Google Drive Sync"
    override val driveSyncDesc = "Sync habits, entries, tasks, and notes across devices via hidden Drive appDataFolder."
    override val connectGoogle = "Connect Google Account"
    override val connectedAs = "Connected:"
    override val lastSynced = "Last synced:"
    override val notSyncedYet = "Not synced yet"
    override val syncNow = "Sync now"
    override val syncing = "Syncing..."
    override val disconnect = "Disconnect"
    override val backupSection = "Backup & Restore"
    override val exportJson = "Export JSON"
    override val importJson = "Import JSON"
    override val detailTrackTab = "Track"
    override val detailStatsTab = "Stats"
    override val detailHistoryTab = "History"
    override val currentStreak = "Current streak"
    override val bestStreak = "Best streak"
    override val totalLogged = "Total logged"
    override val noEntriesYet = "No entries yet"
    override val editHabit = "Edit habit"
    override val skipPeriod = "Skip period"
    override val markFailed = "Mark failed"
    override val clearStatus = "Clear status"
    override val deleteHabit = "Delete habit"
    override val editEntry = "Edit entry"
    override val amount = "Amount"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val insertAmount = "Insert"
    override val goalLabel = "Goal"
    override val noActivityDay = "No activity"
    override val statsAll = "All"
    override val statsYear = "Year"
    override val statsMonth = "Month"
    override val statsWeek = "Week"
    override val statsDay = "Day"
    override val totalPrefix = "Total"
    override val averagePrefix = "Average"
    override val perHour = "per hour"
    override val perDay = "per day"
    override val perWeek = "per week"
    override val perMonth = "per month"
    override val habitRecords = "Habit records"
    override val dailyRecord = "Daily record"
    override val daysUnit = "days"
    override val skipAction = "Skip"
    override val failAction = "Fail"
    override val entryTimeLabel = "Time (HH:mm)"
    override val aboutSection = "About"
    override val aboutDescription = "Open source on GitHub — no paywall, offline-first."
    override val githubRepoLabel = "Open GitHub repository"
    override val hapticTitle = "Haptic feedback on log"
    override val hapticSubtitle = "Subtle vibration when logging habit progress"
    override val confirmDeleteHabitTitle = "Delete habit?"
    override val confirmDeleteHabitMessage = "This will remove the habit and its active entries."
    override val confirmDeleteTaskTitle = "Delete task?"
    override val confirmDeleteTaskMessage = "This task will be permanently removed."
    override val appLocked = "Habitus is locked"
    override val unlockApp = "Unlock"
    override val backupSectionDesc = "Export or restore all habits, entries, tasks, journal notes, and settings as JSON."
    override val biometricUnavailable = "Set up biometric or device credential on your phone first"
    override val quitResetHistory = "Reset history"
    override val quitMilestoneLabel = "Milestone"
    override val quitConfirmResetTitle = "Reset streak?"
    override val quitConfirmResetMessage = "Your current elapsed counter will reset to zero and be saved in history."
    override val quitResetAction = "Reset"
    override val timerCustomDuration = "Custom"
    override val timerMinutesLabel = "Minutes"
    override val timerSecondsLabel = "Seconds"
    override val timerLap = "Lap"
    override val timerLapsHeader = "Laps"
    override val taskCustomDate = "Pick date"
    override val taskTimeLabel = "Time (optional)"
    override val taskClearTime = "Clear time"
    override val confirmDeleteNoteTitle = "Delete note?"
    override val confirmDeleteNoteMessage = "This note will be removed from your journal."
    override val confirmDeleteReminderTitle = "Delete reminder?"
    override val confirmDeleteReminderMessage = "This scheduled reminder will be removed."
    override val confirmDeleteViewTitle = "Delete view?"
    override val confirmDeleteViewMessage = "This custom view will be removed."
    override val locale: Locale = Locale.ENGLISH
    override val shortDatePattern = "MMM d"
    override val timestampPattern = "MMM d, HH:mm"
    override val use24HourTime = false
    override val create = "Create"
    override val close = "Close"
    override val none = "None"
    override val tomorrow = "Tomorrow"
    override val yesterday = "Yesterday"
    override val colorLabel = "Color"
    override val search = "Search"
    override val clearSearch = "Clear search"
    override val completed = "Completed"
    override val toDoList = "To-Do List"
    override val collapseTasks = "Collapse tasks"
    override val expandTasks = "Expand tasks"
    override val addTask = "Add task"
    override val emptyTasksHint = "No tasks for today. Tap + to add one."
    override val newTask = "New Task"
    override val editTask = "Edit Task"
    override val taskTitleLabel = "Task title"
    override val dueDateLabel = "Due date"
    override val noDate = "No date"
    override val repeatLabel = "Repeat"
    override val repeatOnce = "Once"
    override val repeatDaily = "Daily"
    override val repeatWeekly = "Weekly"
    override val repeatMonthly = "Monthly"
    override val repeatDaysOfWeekLabel = "Days of week"
    override val repeatDayOfMonthLabel: (Int) -> String = { day -> "Day $day of month" }
    override val chooseDayOfMonthTitle = "Day of month"
    override val newHabit = "New Habit"
    override val habitNameLabel = "Habit name"
    override val typeLabel = "Type"
    override val trackingCount = "Count"
    override val trackingSince = "Quit / Since"
    override val trackingHealthConnect = "Health Connect"
    override val healthConnectMetricLabel = "Health Connect Metric"
    override val healthSteps = "Steps"
    override val healthDistanceKm = "Distance (km)"
    override val healthWorkoutMinutes = "Workout (min)"
    override val healthCaloriesBurned = "Calories"
    override val healthWeightKg = "Weight (kg)"
    override val milestoneDaysLabel = "Milestone (days, optional)"
    override val targetLabel = "Target"
    override val stepLabel = "Step (+)"
    override val goalCriteriaLabel = "Goal"
    override val goalAtLeast = "At least"
    override val goalLessThan = "Less than"
    override val periodLabel = "Period"
    override val periodHourly = "Hourly"
    override val periodDaily = "Daily"
    override val periodWeekly = "Weekly"
    override val periodMonthly = "Monthly"
    override val periodYearly = "Yearly"
    override val periodAllTime = "All Time"
    override val repeatDaysHint = "Repeat days (empty = every day)"
    override val unitLabel = "Unit"
    override val unitTimeSingular = "time"
    override val unitTimePlural = "times"
    override val unitMinuteSingular = "min"
    override val unitMinutePlural = "min"
    override val unitHourSingular = "hr"
    override val unitHourPlural = "hrs"
    override val unitCupSingular = "cup"
    override val unitCupPlural = "cups"
    override val unitPageSingular = "page"
    override val unitPagePlural = "pages"
    override val unitStepSingular = "step"
    override val unitStepPlural = "steps"
    override val unitKmSingular = "km"
    override val unitKmPlural = "km"
    override val unitMileSingular = "mi"
    override val unitMilePlural = "mi"
    override val unitCalorieSingular = "cal"
    override val unitCaloriePlural = "cal"
    override val unitCustomSingular = "unit"
    override val unitCustomPlural = "units"
    override val customUnitLabel = "Custom unit label"
    override val tagsOptionalHint = "Tags (optional, comma-separated)"
    override val tagsPlaceholder = "e.g. morning, health"
    override val viewsAndDisplay = "Views & Display"
    override val builtInViews = "Built-in views"
    override val viewToday = "Today View"
    override val viewAllHabits = "All Habits"
    override val viewAllTasks = "All Tasks"
    override val customViews = "Custom views"
    override val tagsPrefix = "Tags"
    override val defaultLabel = "Default"
    override val completedItems = "Completed items"
    override val completionModeOrdered = "Keep in order"
    override val completionModeBottom = "Move to bottom"
    override val completionModeHidden = "Hide completed"
    override val addCustomViewButton = "+ New custom view"
    override val newCustomView = "New custom view"
    override val viewNameLabel = "View name"
    override val filterByTags = "Filter by tags"
    override val tagsCommaSeparated = "Tags (comma-separated)"
    override val habitReports = "Habit Reports"
    override val previousPeriod = "Previous period"
    override val nextPeriod = "Next period"
    override val noActiveHabits = "No active habits yet"
    override val timerTitle = "Timer"
    override val timerStopwatch = "Stopwatch"
    override val timerCountdown = "Countdown"
    override val completionNotification = "Completion Notification"
    override val sessionEvents = "Session Events"
    override val noEventsYet = "No events recorded yet."
    override val focusLabel = "Focus:"
    override val selectFocusHabit = "Select Focus Habit"
    override val timerStart = "Start"
    override val timerPause = "Pause"
    override val timerStop = "Stop"
    override val timerResume = "Resume"
    override val timerEventStart = "Start"
    override val timerEventPause = "Pause"
    override val timerEventResume = "Resume"
    override val timerEventStop = "Stop"
    override val timerEventComplete = "Complete"
    override val newJournalEntry = "New Journal Entry"
    override val editJournalEntry = "Edit Journal Entry"
    override val searchJournalPlaceholder = "Search notes, labels..."
    override val entryTypeNote = "Note"
    override val entryTypeMood = "Mood"
    override val entryTypeHabitLog = "Habit Log"
    override val noJournalEntries = "No journal entries yet"
    override val emptyJournalHint = "Tap + to log a note, mood, or habit reflection"
    override val checked = "Checked"
    override val unchecked = "Unchecked"
    override val moreLinesSuffix = "more lines"
    override val moodLabel = "Mood"
    override val wordSingular = "word"
    override val wordPlural = "words"
    override val titleOptional = "Title (optional)"
    override val entryTypeLabel = "Entry type"
    override val addChecklistItem = "Add checklist item"
    override val writeNotePlaceholder = "Write your note..."
    override val labelsCommaSeparated = "Labels (comma-separated)"
    override val linkToHabit = "Link to Habit"
    override val addReminderBlock = "Add reminder block"
    override val previousWeek = "Previous week"
    override val nextWeek = "Next week"
    override val newReminderBlock = "New Reminder Block"
    override val editReminderBlock = "Edit Reminder Block"
    override val habitSingular = "Habit"
    override val taskSingular = "Task"
    override val createHabitFirst = "Create a habit first to schedule it."
    override val createTaskFirst = "Create a task first to schedule it."
    override val timeLabel = "Time"
    override val reminderEnabled = "Reminder enabled"
    override val healthSyncingPrefix = "Syncing"
    override val healthUnavailable = "Health Connect unavailable"
    override val healthPermissionRequired = "Grant Health access"
    override val healthSyncFailed = "Sync failed"
    override val healthSyncPrefix = "Sync"
}

fun HabitusStrings.taskRepeatLabel(type: TaskRepeatType): String = when (type) {
    TaskRepeatType.NONE -> repeatOnce
    TaskRepeatType.DAILY -> repeatDaily
    TaskRepeatType.WEEKLY -> repeatWeekly
    TaskRepeatType.MONTHLY -> repeatMonthly
}

fun HabitusStrings.trackingTypeLabel(type: TrackingType): String = when (type) {
    TrackingType.COUNT -> trackingCount
    TrackingType.SINCE -> trackingSince
    TrackingType.HEALTH_CONNECT -> trackingHealthConnect
}

fun HabitusStrings.healthMetricLabel(metric: HealthMetricType): String = when (metric) {
    HealthMetricType.STEPS -> healthSteps
    HealthMetricType.DISTANCE_KM -> healthDistanceKm
    HealthMetricType.WORKOUT_MINUTES -> healthWorkoutMinutes
    HealthMetricType.CALORIES_BURNED -> healthCaloriesBurned
    HealthMetricType.WEIGHT_KG -> healthWeightKg
}

fun HabitusStrings.goalTypeLabel(type: GoalType): String = when (type) {
    GoalType.AT_LEAST -> goalAtLeast
    GoalType.LESS_THAN -> goalLessThan
}

fun HabitusStrings.durationPeriodLabel(period: DurationPeriod): String = when (period) {
    DurationPeriod.HOURLY -> periodHourly
    DurationPeriod.DAILY -> periodDaily
    DurationPeriod.WEEKLY -> periodWeekly
    DurationPeriod.MONTHLY -> periodMonthly
    DurationPeriod.YEARLY -> periodYearly
    DurationPeriod.ALL -> periodAllTime
}

fun HabitusStrings.unitPluralLabel(unit: HabitUnit): String = when (unit) {
    HabitUnit.TIME -> unitTimePlural
    HabitUnit.MINUTE -> unitMinutePlural
    HabitUnit.HOUR -> unitHourPlural
    HabitUnit.CUP -> unitCupPlural
    HabitUnit.PAGE -> unitPagePlural
    HabitUnit.STEP -> unitStepPlural
    HabitUnit.KILOMETER -> unitKmPlural
    HabitUnit.MILE -> unitMilePlural
    HabitUnit.CALORIE -> unitCaloriePlural
    HabitUnit.CUSTOM -> unitCustomPlural
}

fun HabitusStrings.unitSingularLabel(unit: HabitUnit): String = when (unit) {
    HabitUnit.TIME -> unitTimeSingular
    HabitUnit.MINUTE -> unitMinuteSingular
    HabitUnit.HOUR -> unitHourSingular
    HabitUnit.CUP -> unitCupSingular
    HabitUnit.PAGE -> unitPageSingular
    HabitUnit.STEP -> unitStepSingular
    HabitUnit.KILOMETER -> unitKmSingular
    HabitUnit.MILE -> unitMileSingular
    HabitUnit.CALORIE -> unitCalorieSingular
    HabitUnit.CUSTOM -> unitCustomSingular
}

fun HabitusStrings.formatUnit(unit: HabitUnit, count: Int, customLabel: String = ""): String {
    val unitText = when {
        unit == HabitUnit.CUSTOM && customLabel.isNotBlank() -> customLabel.trim()
        count == 1 -> unitSingularLabel(unit)
        else -> unitPluralLabel(unit)
    }
    return "$count $unitText"
}

fun HabitusStrings.builtInViewLabel(view: BuiltInView): String = when (view) {
    BuiltInView.TODAY -> viewToday
    BuiltInView.ALL_HABITS -> viewAllHabits
    BuiltInView.ALL_TASKS -> viewAllTasks
}

fun HabitusStrings.viewCompletionModeLabel(mode: ViewCompletionMode): String = when (mode) {
    ViewCompletionMode.ORDERED -> completionModeOrdered
    ViewCompletionMode.BOTTOM -> completionModeBottom
    ViewCompletionMode.HIDDEN -> completionModeHidden
}

fun HabitusStrings.reportTimeframeLabel(timeframe: ReportTimeframe): String = when (timeframe) {
    ReportTimeframe.WEEK -> statsWeek
    ReportTimeframe.MONTH -> statsMonth
    ReportTimeframe.YEAR -> statsYear
}

fun HabitusStrings.timerModeLabel(mode: TimerMode): String = when (mode) {
    TimerMode.STOPWATCH -> timerStopwatch
    TimerMode.COUNTDOWN -> timerCountdown
}

fun HabitusStrings.timerEventLabel(type: TimerEventType): String = when (type) {
    TimerEventType.START -> timerEventStart
    TimerEventType.PAUSE -> timerEventPause
    TimerEventType.RESUME -> timerEventResume
    TimerEventType.STOP -> timerEventStop
    TimerEventType.COMPLETE -> timerEventComplete
}

fun HabitusStrings.journalEntryTypeLabel(type: JournalEntryType): String = when (type) {
    JournalEntryType.NOTE -> entryTypeNote
    JournalEntryType.MOOD -> entryTypeMood
    JournalEntryType.HABIT_LOG -> entryTypeHabitLog
}

fun HabitusStrings.formatWordCount(count: Int): String {
    val label = if (count == 1) wordSingular else wordPlural
    return "$count $label"
}

fun stringsFor(language: AppLanguage): HabitusStrings = when (language) {
    AppLanguage.PT_BR -> PtBrStrings
    AppLanguage.EN -> EnStrings
}

val LocalHabitusStrings = staticCompositionLocalOf<HabitusStrings> { PtBrStrings }
