package com.samiy.financemanager.util;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.samiy.financemanager.auth.GoogleAuthManager;
import com.samiy.financemanager.data.FinanceRepository;
import com.samiy.financemanager.data.model.FinanceDatabase;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Doze-aware, battery-friendly WorkManager worker for periodic Google Sheets sync
 * and due-date reminder notifications.
 */
public class BackgroundSyncWorker extends Worker {
    private static final String TAG = "BackgroundSyncWorker";

    public BackgroundSyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            Log.d(TAG, "User not authorized, skipping background sync.");
            return Result.success();
        }

        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean(false);

        FinanceRepository.getInstance(context).syncWithGoogleSheets(new FinanceRepository.DataCallback() {
            @Override
            public void onLoaded(FinanceDatabase database) {
                if (database != null) {
                    ReminderNotificationManager.checkAndSendReminders(context, database);
                }
                success.set(true);
                latch.countDown();
            }

            @Override
            public void onError(String error) {
                Log.w(TAG, "Background sync failed: " + error);
                success.set(false);
                latch.countDown();
            }
        });

        try {
            boolean completed = latch.await(45, TimeUnit.SECONDS);
            if (!completed) {
                Log.w(TAG, "Background sync timed out.");
                return Result.retry();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.retry();
        }

        return success.get() ? Result.success() : Result.retry();
    }
}
