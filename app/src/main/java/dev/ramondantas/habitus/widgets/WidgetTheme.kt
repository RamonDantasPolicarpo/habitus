package dev.ramondantas.habitus.widgets

import android.content.Context
import android.content.res.Configuration
import dev.ramondantas.habitus.domain.model.ThemePreference

data class WidgetPalette(
    val cardBgArgb: Int,
    val surfaceVariantArgb: Int,
    val textPrimaryArgb: Int,
    val textSecondaryArgb: Int,
    val heatmapEmptyArgb: Int,
    val trackArgb: Int
)

object WidgetTheme {
    fun resolve(
        context: Context,
        themeMode: WidgetThemeMode,
        appTheme: ThemePreference
    ): WidgetPalette {
        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val useDark = when (themeMode) {
            WidgetThemeMode.DARK -> true
            WidgetThemeMode.LIGHT -> false
            WidgetThemeMode.TRANSLUCENT -> true
            WidgetThemeMode.AUTO -> when (appTheme) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> systemDark
            }
        }

        return when {
            themeMode == WidgetThemeMode.TRANSLUCENT -> WidgetPalette(
                cardBgArgb = 0x78141418.toInt(),
                surfaceVariantArgb = 0x9926262B.toInt(),
                textPrimaryArgb = 0xFFF4F4F5.toInt(),
                textSecondaryArgb = 0xFFD4D4D8.toInt(),
                heatmapEmptyArgb = 0x663A3A44.toInt(),
                trackArgb = 0x80464652.toInt()
            )
            useDark -> WidgetPalette(
                cardBgArgb = 0xFF1E1E22.toInt(),
                surfaceVariantArgb = 0xFF26262B.toInt(),
                textPrimaryArgb = 0xFFF4F4F5.toInt(),
                textSecondaryArgb = 0xFFA1A1AA.toInt(),
                heatmapEmptyArgb = 0xFF2C2C33.toInt(),
                trackArgb = 0xFF34343D.toInt()
            )
            else -> WidgetPalette(
                cardBgArgb = 0xFFFFFFFF.toInt(),
                surfaceVariantArgb = 0xFFECECEF.toInt(),
                textPrimaryArgb = 0xFF18181B.toInt(),
                textSecondaryArgb = 0xFF71717A.toInt(),
                heatmapEmptyArgb = 0xFFE4E4E7.toInt(),
                trackArgb = 0xFFD4D4D8.toInt()
            )
        }
    }
}
