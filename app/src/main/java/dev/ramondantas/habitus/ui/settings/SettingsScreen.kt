package dev.ramondantas.habitus.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dev.ramondantas.habitus.data.sync.SyncUiState
import dev.ramondantas.habitus.domain.model.AppLanguage
import dev.ramondantas.habitus.domain.model.AppSettings
import dev.ramondantas.habitus.domain.model.ThemePreference
import dev.ramondantas.habitus.ui.theme.HabitusIcons
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object BiometricLockHelper {
    const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Boolean {
        val status = BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock Habitus",
        subtitle: String = "Verify your identity to continue",
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {},
        onCancel: () -> Unit = {}
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                val isCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                if (isCancel) {
                    onCancel()
                } else {
                    onError(errString.toString())
                }
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()
        prompt.authenticate(promptInfo)
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeSelected: (ThemePreference) -> Unit,
    onStartDaySelected: (DayOfWeek) -> Unit,
    onAppLockToggled: (Boolean) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier,
    onExportUriSelected: ((Uri) -> Unit)? = null,
    onImportUriSelected: ((Uri) -> Unit)? = null,
    statusMessage: String? = null,
    syncUiState: SyncUiState = SyncUiState(),
    onConnectGoogle: (() -> Unit)? = null,
    onDisconnectGoogle: (() -> Unit)? = null,
    onSyncNow: (() -> Unit)? = null,
    onLanguageSelected: ((AppLanguage) -> Unit)? = null,
    onHapticToggled: ((Boolean) -> Unit)? = null
) {
    val strings = LocalHabitusStrings.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportUriSelected?.invoke(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUriSelected?.invoke(uri)
        }
    }

    var weekDayMenuExpanded by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            SettingsSectionCard(title = strings.appearanceSection) {
                Text(
                    text = strings.themeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { index, option ->
                        val label = when (option) {
                            ThemePreference.SYSTEM -> strings.themeSystem
                            ThemePreference.LIGHT -> strings.themeLight
                            ThemePreference.DARK -> strings.themeDark
                        }
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemePreference.entries.size
                            ),
                            onClick = { onThemeSelected(option) },
                            selected = settings.theme == option
                        ) {
                            Text(text = label)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        TextButton(onClick = { languageMenuExpanded = true }) {
                            Text(text = settings.language.label)
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = strings.languageLabel
                            )
                        }
                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(text = lang.label) },
                                    onClick = {
                                        languageMenuExpanded = false
                                        onLanguageSelected?.invoke(lang)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.startWeekOn,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Box {
                        TextButton(onClick = { weekDayMenuExpanded = true }) {
                            Text(text = settings.startDayOfWeek.displayLabel())
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select start day of week"
                            )
                        }
                        DropdownMenu(
                            expanded = weekDayMenuExpanded,
                            onDismissRequest = { weekDayMenuExpanded = false }
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                DropdownMenuItem(
                                    text = { Text(text = day.displayLabel()) },
                                    onClick = {
                                        weekDayMenuExpanded = false
                                        onStartDaySelected(day)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.hapticTitle,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = strings.hapticSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.hapticEnabled,
                        onCheckedChange = { onHapticToggled?.invoke(it) },
                        colors = SwitchDefaults.colors(
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            }

            SettingsSectionCard(title = strings.securitySection) {
                val context = LocalContext.current
                val canAuthenticate = remember(context) { BiometricLockHelper.canAuthenticate(context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appLockTitle,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = if (canAuthenticate) strings.appLockSubtitle else strings.biometricUnavailable,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.appLockEnabled,
                        enabled = canAuthenticate || settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled || canAuthenticate) {
                                onAppLockToggled(enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            }

            SettingsSectionCard(title = strings.driveSyncSection) {
                val email = syncUiState.accountEmail
                if (email == null) {
                    Text(
                        text = strings.driveSyncDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onConnectGoogle?.invoke() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = HabitusIcons.Sync,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(strings.connectGoogle)
                    }
                } else {
                    Text(
                        text = "${strings.connectedAs} $email",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    val lastSyncedLabel = syncUiState.lastSyncedAtMillis?.let { millis ->
                        val formatted = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))
                        "${strings.lastSynced} $formatted"
                    } ?: strings.notSyncedYet
                    Text(
                        text = lastSyncedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    syncUiState.lastError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSyncNow?.invoke() },
                            enabled = !syncUiState.isSyncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = HabitusIcons.Sync,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(if (syncUiState.isSyncing) strings.syncing else strings.syncNow)
                        }
                        OutlinedButton(
                            onClick = { onDisconnectGoogle?.invoke() },
                            enabled = !syncUiState.isSyncing,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.disconnect)
                        }
                    }
                }
            }

            SettingsSectionCard(title = strings.backupSection) {
                Text(
                    text = strings.backupSectionDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (onExportUriSelected != null) {
                                exportLauncher.launch("habitus-backup.json")
                            } else {
                                onExportJson()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = strings.exportJson)
                    }
                    OutlinedButton(
                        onClick = {
                            if (onImportUriSelected != null) {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            } else {
                                onImportJson()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = strings.importJson)
                    }
                }
                if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            SettingsSectionCard(title = strings.aboutSection) {
                Text(
                    text = strings.aboutDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://github.com/RamonDantasPolicarpo/habitus")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = strings.githubRepoLabel)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

private fun DayOfWeek.displayLabel(): String {
    val locale = Locale.getDefault()
    return getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}
