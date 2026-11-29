package dev.ramondantas.habitus.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dev.ramondantas.habitus.domain.model.HealthMetricAggregator
import dev.ramondantas.habitus.domain.model.HealthMetricType
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

class HealthConnectManager(
    private val context: Context
) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class)
    )

    fun isAvailable(): Boolean = try {
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    } catch (_: Exception) {
        false
    }

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable()) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readDailyMetric(metric: HealthMetricType, date: LocalDate): Int? {
        if (!hasAllPermissions()) return null

        val zone = ZoneId.systemDefault()
        val startTime = date.atStartOfDay(zone).toInstant()
        val endTime = date.plusDays(1).atStartOfDay(zone).toInstant()
        val timeRange = TimeRangeFilter.between(startTime, endTime)

        return try {
            val client = HealthConnectClient.getOrCreate(context)
            when (metric) {
                HealthMetricType.STEPS -> {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = timeRange
                        )
                    )
                    val totalSteps = response[StepsRecord.COUNT_TOTAL] ?: 0L
                    HealthMetricAggregator.stepsTotal(listOf(totalSteps))
                }

                HealthMetricType.DISTANCE_KM -> {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                            timeRangeFilter = timeRange
                        )
                    )
                    val meters = response[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
                    HealthMetricAggregator.distanceMetersToKmInt(meters)
                }

                HealthMetricType.WORKOUT_MINUTES -> {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL),
                            timeRangeFilter = timeRange
                        )
                    )
                    val duration = response[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL] ?: Duration.ZERO
                    HealthMetricAggregator.workoutMinutes(listOf(duration.toMinutes()))
                }

                HealthMetricType.CALORIES_BURNED -> {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                            timeRangeFilter = timeRange
                        )
                    )
                    val kcal = response[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0
                    HealthMetricAggregator.caloriesTotal(kcal)
                }

                HealthMetricType.WEIGHT_KG -> {
                    val response = client.readRecords(
                        ReadRecordsRequest(
                            recordType = WeightRecord::class,
                            timeRangeFilter = timeRange
                        )
                    )
                    val weightsKg = response.records
                        .sortedBy { it.time }
                        .map { it.weight.inKilograms }
                    HealthMetricAggregator.latestWeightKg(weightsKg)
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
