package com.samiy.financemanager.util

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BackgroundSyncManager {
    private const val TAG = "BackgroundSyncManager"
    private const val SYNC_WORK_NAME = "finmngr_periodic_sync"
    const val SYNC_INTERVAL_MINUTES = 15L

    @JvmStatic
    fun scheduleNextSync(context: Context?) {
        if (context == null) return
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val syncWork = PeriodicWorkRequest.Builder(
                BackgroundSyncWorker::class.java,
                SYNC_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                SYNC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncWork
            )
            Log.d(TAG, "Enqueued WorkManager periodic sync every $SYNC_INTERVAL_MINUTES minutes.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule WorkManager sync: ${e.message}")
        }
    }

    @JvmStatic
    fun cancelSync(context: Context?) {
        if (context == null) return
        try {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(SYNC_WORK_NAME)
        } catch (_: Exception) {}
    }
}
