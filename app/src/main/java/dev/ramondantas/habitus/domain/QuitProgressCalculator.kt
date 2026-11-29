package dev.ramondantas.habitus.domain

data class ElapsedDuration(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
) {
    fun formatCompact(): String = when {
        days > 0L -> "${days}d, ${hours}h, ${minutes}m, ${seconds}s"
        hours > 0L -> "${hours}h, ${minutes}m, ${seconds}s"
        minutes > 0L -> "${minutes}m, ${seconds}s"
        else -> "${seconds}s"
    }
}

object QuitProgressCalculator {

    private const val SECONDS_PER_MINUTE = 60L
    private const val SECONDS_PER_HOUR = 3_600L
    private const val SECONDS_PER_DAY = 86_400L

    fun computeElapsed(startMillis: Long, nowMillis: Long): ElapsedDuration {
        val elapsedMillis = (nowMillis - startMillis).coerceAtLeast(0L)
        val totalSeconds = elapsedMillis / 1000L

        val days = totalSeconds / SECONDS_PER_DAY
        val hours = (totalSeconds % SECONDS_PER_DAY) / SECONDS_PER_HOUR
        val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE

        return ElapsedDuration(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds
        )
    }

    fun milestoneFraction(startMillis: Long, nowMillis: Long, milestoneMillis: Long?): Float {
        if (milestoneMillis == null || milestoneMillis <= 0L) return 0f
        val elapsedMillis = (nowMillis - startMillis).coerceAtLeast(0L)
        return (elapsedMillis.toFloat() / milestoneMillis.toFloat()).coerceIn(0f, 1f)
    }
}
