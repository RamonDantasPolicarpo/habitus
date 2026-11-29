package dev.ramondantas.habitus.domain

import dev.ramondantas.habitus.domain.model.HealthMetricAggregator
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthMetricAggregatorTest {

    @Test
    fun `stepsTotal sums positive samples and ignores negatives`() {
        assertEquals(0, HealthMetricAggregator.stepsTotal(emptyList()))
        assertEquals(8500, HealthMetricAggregator.stepsTotal(listOf(3200L, 5300L)))
        assertEquals(1200, HealthMetricAggregator.stepsTotal(listOf(-50L, 1200L)))
    }

    @Test
    fun `stepsTotal clamps values exceeding Int max`() {
        assertEquals(
            Int.MAX_VALUE,
            HealthMetricAggregator.stepsTotal(listOf(Int.MAX_VALUE.toLong(), 500L))
        )
    }

    @Test
    fun `distanceMetersToKmInt converts meters to rounded kilometers`() {
        assertEquals(0, HealthMetricAggregator.distanceMetersToKmInt(0.0))
        assertEquals(0, HealthMetricAggregator.distanceMetersToKmInt(-250.0))
        assertEquals(0, HealthMetricAggregator.distanceMetersToKmInt(Double.NaN))
        assertEquals(5, HealthMetricAggregator.distanceMetersToKmInt(5000.0))
        assertEquals(3, HealthMetricAggregator.distanceMetersToKmInt(2650.0))
        assertEquals(2, HealthMetricAggregator.distanceMetersToKmInt(2400.0))
    }

    @Test
    fun `workoutMinutes sums positive durations`() {
        assertEquals(0, HealthMetricAggregator.workoutMinutes(emptyList()))
        assertEquals(75, HealthMetricAggregator.workoutMinutes(listOf(30L, 45L)))
        assertEquals(20, HealthMetricAggregator.workoutMinutes(listOf(-10L, 20L)))
    }

    @Test
    fun `caloriesTotal rounds positive kcal and guards invalid values`() {
        assertEquals(0, HealthMetricAggregator.caloriesTotal(0.0))
        assertEquals(0, HealthMetricAggregator.caloriesTotal(-100.0))
        assertEquals(0, HealthMetricAggregator.caloriesTotal(Double.POSITIVE_INFINITY))
        assertEquals(420, HealthMetricAggregator.caloriesTotal(419.6))
        assertEquals(419, HealthMetricAggregator.caloriesTotal(419.4))
    }

    @Test
    fun `latestWeightKg returns rounded latest valid weight`() {
        assertEquals(0, HealthMetricAggregator.latestWeightKg(emptyList()))
        assertEquals(0, HealthMetricAggregator.latestWeightKg(listOf(0.0, -70.0, Double.NaN)))
        assertEquals(74, HealthMetricAggregator.latestWeightKg(listOf(75.2, 74.4)))
        assertEquals(75, HealthMetricAggregator.latestWeightKg(listOf(73.0, 74.8, -1.0)))
    }
}
