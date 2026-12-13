package com.example.alerts

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AirQualityApiClient
import com.example.data.PreferencesRepository
import com.example.domain.AlertEvent
import com.example.domain.HealthGuidanceEngine
import java.util.UUID

/**
 * Play-policy-compliant background WorkManager worker that fetches live Open-Meteo AQI
 * for monitored locations and delivers push notifications when thresholds are exceeded.
 */
class PollutionAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = PreferencesRepository(applicationContext)
        val settings = prefsRepo.getAlertSettingsSnapshot()
        if (!settings.alertsEnabled) {
            return Result.success()
        }

        val monitoredLocations = prefsRepo.getMonitoredLocationsSnapshot()
        if (monitoredLocations.isEmpty()) {
            return Result.success()
        }

        val apiClient = AirQualityApiClient()
        val batchResult = apiClient.fetchBatchAirQuality(monitoredLocations)
        val snapshots = batchResult.getOrElse {
            return Result.retry()
        }

        val alertsTriggered = snapshots.values
            .filter { it.usAqi >= settings.thresholdAqi }
            .sortedByDescending { it.usAqi }

        alertsTriggered.take(3).forEachIndexed { idx, snapshot ->
            val precaution = HealthGuidanceEngine.quickVerdictSummary(
                snapshot = snapshot,
                profile = settings.sensitivityProfile
            )
            PollutionNotificationHelper.sendPollutionAlert(
                context = applicationContext,
                locationName = snapshot.location.name,
                usAqi = snapshot.usAqi,
                dominantPollutant = snapshot.dominantPollutant,
                precautionSummary = precaution,
                notificationId = 4100 + idx
            )
            prefsRepo.recordAlertEvent(
                AlertEvent(
                    id = UUID.randomUUID().toString(),
                    locationName = snapshot.location.name,
                    usAqi = snapshot.usAqi,
                    dominantPollutant = snapshot.dominantPollutant,
                    message = precaution,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }

        return Result.success()
    }
}
