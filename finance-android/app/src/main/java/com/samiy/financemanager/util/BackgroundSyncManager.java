package com.samiy.financemanager.util;

import android.content.Context;
import android.util.Log;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class BackgroundSyncManager {
    private static final String TAG = "BackgroundSyncManager";
    private static final String SYNC_WORK_NAME = "finmngr_periodic_sync";
    public static final long SYNC_INTERVAL_MINUTES = 15L;

    /**
     * Schedules battery-friendly periodic background sync via WorkManager (requires network).
     */
    public static void scheduleNextSync(Context context) {
        if (context == null) return;
        try {
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build();

            PeriodicWorkRequest syncWork = new PeriodicWorkRequest.Builder(
                    BackgroundSyncWorker.class,
                    SYNC_INTERVAL_MINUTES,
                    TimeUnit.MINUTES
            )
                    .setConstraints(constraints)
                    .build();

            WorkManager.getInstance(context.getApplicationContext()).enqueueUniquePeriodicWork(
                    SYNC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    syncWork
            );
            Log.d(TAG, "Enqueued WorkManager periodic sync every " + SYNC_INTERVAL_MINUTES + " minutes.");
        } catch (Exception e) {
            Log.w(TAG, "Failed to schedule WorkManager sync: " + e.getMessage());
        }
    }

    /**
     * Cancels pending background sync work.
     */
    public static void cancelSync(Context context) {
        if (context == null) return;
        try {
            WorkManager.getInstance(context.getApplicationContext()).cancelUniqueWork(SYNC_WORK_NAME);
        } catch (Exception ignored) {}
    }
}
