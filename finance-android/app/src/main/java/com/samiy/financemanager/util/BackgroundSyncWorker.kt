package com.samiy.financemanager.util

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class BackgroundSyncWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val context = applicationContext
        if (!GoogleAuthManager.getInstance(context).isAuthorized) {
            Log.d(TAG, "User not authorized, skipping background sync.")
            return Result.success()
        }

        val latch = CountDownLatch(1)
        val success = AtomicBoolean(false)

        val repo = FinanceRepository.getInstance(context)
        repo.awaitInitialCache(3000L)
        repo.syncWithGoogleSheets(object : FinanceRepository.DataCallback {
            override fun onLoaded(database: FinanceDatabase?) {
                if (database != null) {
                    ReminderNotificationManager.checkAndSendReminders(context, database)
                }
                success.set(true)
                latch.countDown()
            }

            override fun onError(error: String?) {
                Log.w(TAG, "Background sync failed: $error")
                success.set(false)
                latch.countDown()
            }
        })

        return try {
            if (!latch.await(45, TimeUnit.SECONDS)) {
                Log.w(TAG, "Background sync timed out.")
                Result.retry()
            } else if (success.get()) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "BackgroundSyncWorker"
    }
}
