package dev.ramondantas.habitus.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalHabitusHapticEnabled = staticCompositionLocalOf { true }

@Suppress("DEPRECATION")
fun performSubtleLogFeedback(context: Context, enabled: Boolean) {
    if (!enabled) return
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(22L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

val HabitusHabitPalette: List<Long> = listOf(
    0xFF38BDF8, // Sky Blue
    0xFF22D3EE, // Cyan
    0xFF2DD4BF, // Teal Mint
    0xFF34D399, // Emerald
    0xFFA3E635, // Lime
    0xFFFACC15, // Sun Gold
    0xFFFBBF24, // Warm Amber
    0xFFF97316, // Tangerine
    0xFFFB7185, // Coral Rose
    0xFFF87171, // Soft Red
    0xFFF472B6, // Pink
    0xFFE879F9, // Orchid
    0xFFA78BFA, // Soft Violet
    0xFF818CF8, // Indigo
    0xFF60A5FA, // Cobalt
    0xFF94A3B8  // Cool Slate
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF141416),
    primaryContainer = Color(0xFF26262B),
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF141416),
    secondaryContainer = Color(0xFF26262B),
    onSecondaryContainer = Color(0xFFF4F4F5),
    background = Color(0xFF141416),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF1E1E22),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF26262B),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF141416),
    surfaceContainerLow = Color(0xFF1A1A1E),
    surfaceContainer = Color(0xFF1E1E22),
    surfaceContainerHigh = Color(0xFF26262B),
    surfaceContainerHighest = Color(0xFF2E2E34),
    outline = Color(0xFF2E2E34),
    outlineVariant = Color(0xFF26262B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECECEF),
    onPrimaryContainer = Color(0xFF18181B),
    secondary = Color(0xFF71717A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECECEF),
    onSecondaryContainer = Color(0xFF18181B),
    background = Color(0xFFF7F7F8),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF71717A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F8),
    surfaceContainer = Color(0xFFF4F4F6),
    surfaceContainerHigh = Color(0xFFECECEF),
    surfaceContainerHighest = Color(0xFFE4E4E7),
    outline = Color(0xFFE4E4E7),
    outlineVariant = Color(0xFFE4E4E7)
)

@Composable
fun HabitusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
