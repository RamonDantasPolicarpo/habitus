package dev.ramondantas.habitus.domain.model

import kotlin.math.roundToInt

enum class HealthMetricType(val label: String) {
    STEPS("Steps"),
    DISTANCE_KM("Distance (km)"),
    WORKOUT_MINUTES("Workout (min)"),
    CALORIES_BURNED("Calories"),
    WEIGHT_KG("Weight (kg)")
}

object HealthMetricAggregator {

    fun stepsTotal(samples: List<Long>): Int =
        samples
            .sumOf { it.coerceAtLeast(0L) }
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

    fun distanceMetersToKmInt(meters: Double): Int {
        if (!meters.isFinite() || meters <= 0.0) return 0
        val km = (meters / 1000.0).coerceAtMost(Int.MAX_VALUE.toDouble())
        return km.roundToInt().coerceAtLeast(0)
    }

    fun workoutMinutes(durationsMinutes: List<Long>): Int =
        durationsMinutes
            .sumOf { it.coerceAtLeast(0L) }
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

    fun caloriesTotal(kcal: Double): Int {
        if (!kcal.isFinite() || kcal <= 0.0) return 0
        return kcal.coerceAtMost(Int.MAX_VALUE.toDouble()).roundToInt().coerceAtLeast(0)
    }

    fun latestWeightKg(weightsKg: List<Double>): Int {
        val latest = weightsKg.lastOrNull { it.isFinite() && it > 0.0 } ?: return 0
        return latest.coerceAtMost(Int.MAX_VALUE.toDouble()).roundToInt().coerceAtLeast(0)
    }
}
