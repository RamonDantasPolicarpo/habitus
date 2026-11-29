package dev.ramondantas.habitus.ui.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.HealthMetricType
import dev.ramondantas.habitus.ui.theme.EnStrings
import dev.ramondantas.habitus.ui.theme.HabitusStrings
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.healthMetricLabel

enum class HealthSyncStatus {
    IDLE,
    SYNCING,
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    ERROR
}

fun healthSyncStatusLabel(
    metricType: HealthMetricType,
    status: HealthSyncStatus,
    strings: HabitusStrings = EnStrings
): String =
    when (status) {
        HealthSyncStatus.IDLE -> strings.healthMetricLabel(metricType)
        HealthSyncStatus.SYNCING -> "${strings.healthSyncingPrefix} ${strings.healthMetricLabel(metricType)}…"
        HealthSyncStatus.UNAVAILABLE -> strings.healthUnavailable
        HealthSyncStatus.PERMISSION_REQUIRED -> strings.healthPermissionRequired
        HealthSyncStatus.ERROR -> strings.healthSyncFailed
    }

@Composable
fun HealthConnectCardBadge(
    metricType: HealthMetricType,
    status: HealthSyncStatus,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalHabitusStrings.current
    val isSyncing = status == HealthSyncStatus.SYNCING
    val isWarning = status == HealthSyncStatus.UNAVAILABLE ||
        status == HealthSyncStatus.PERMISSION_REQUIRED ||
        status == HealthSyncStatus.ERROR

    val containerColor = if (isWarning) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    }
    val contentColor = if (isWarning) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = healthSyncStatusLabel(metricType, status, strings),
                style = MaterialTheme.typography.labelSmall
            )
            IconButton(
                onClick = onSyncClick,
                enabled = !isSyncing,
                modifier = Modifier.size(28.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = contentColor
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "${strings.healthSyncPrefix} ${strings.healthMetricLabel(metricType)}",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
