package dev.ramondantas.habitus.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HabitusHabitPalette: List<Long> = listOf(
    0xFF38BDF8, // Sky Blue
    0xFF2DD4BF, // Teal Mint
    0xFF34D399, // Emerald
    0xFFFBBF24, // Warm Amber
    0xFFFB7185, // Coral Rose
    0xFFA78BFA, // Soft Violet
    0xFFF97316, // Tangerine
    0xFF60A5FA  // Cobalt
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF06202E),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF30363D)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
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
