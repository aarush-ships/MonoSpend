package com.aarush.localtally.listener

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aarush.localtally.LocalTallyApp
import java.util.concurrent.TimeUnit

/**
 * Policy-compliant periodic watchdog (no foreground service abuse):
 * 1. Rebinds NotificationListenerService if killed by aggressive OEM ROMs.
 * 2. Purges expired non-starred notification logs past the user's retention window.
 */
class ListenerWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        SpendNotificationListenerService.requestRebindIfPermitted(applicationContext)
        val app = applicationContext as? LocalTallyApp
        if (app != null) {
            val retentionDays = app.settingsStore.settings.value.retentionDays
            app.repository.purgeOldAlerts(retentionDays)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "localtally_listener_watchdog"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ListenerWatchdogWorker>(
                15, TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
