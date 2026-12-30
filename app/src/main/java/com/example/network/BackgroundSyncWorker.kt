package com.example.network

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.OnceAWeekApp
import java.util.concurrent.TimeUnit

/**
 * Battery-optimized, silent background peer check.
 * Runs periodically without showing a permanent "running in background" notification.
 * Only posts a notification when a brand-new photo, video, or comment arrives.
 */
class BackgroundSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? OnceAWeekApp ?: return Result.success()
        val profile = app.repository.getProfileOnce() ?: return Result.success()

        // Ensure the synchronized 10-minute slot alarm stays armed
        SyncSlotScheduler.scheduleNextSlot(applicationContext)
        app.startLocalServer(profile.serverPort)

        return runCatching {
            val groups = app.repository.getGroupsOnce()
            groups.filter { !it.isArchived }.forEach { group ->
                val hasEndpoints = app.repository.getEndpointsOnce(group.id).isNotEmpty()
                if (hasEndpoints) {
                    app.syncClient.syncGroup(group.id)
                }
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "once_a_week_silent_peer_sync"
        private const val INTERVAL_MINUTES = 15L

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<BackgroundSyncWorker>(
                INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
