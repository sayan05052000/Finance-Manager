package com.samiy.financemanager.util

import android.content.Context
import android.util.Log
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.DriveLockBusyException
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.EncryptedCacheHelper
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
        val auth = GoogleAuthManager.getInstance(context)
        if (!auth.isSignedIn) {
            Log.d(TAG, "User not signed in, skipping background sync.")
            return Result.success()
        }

        val repo = FinanceRepository.getInstance(context)
        repo.awaitInitialCache(3000L)

        var sheetOk = true
        if (auth.isSheetAuthorized) {
            val latch = CountDownLatch(1)
            val sheetSuccess = AtomicBoolean(false)
            repo.syncWithGoogleSheets(object : FinanceRepository.DataCallback {
                override fun onLoaded(database: FinanceDatabase?) {
                    if (database != null) {
                        ReminderNotificationManager.checkAndSendReminders(context, database)
                    }
                    sheetSuccess.set(true)
                    latch.countDown()
                }

                override fun onError(error: String?) {
                    Log.w(TAG, "Background Sheet sync failed: $error")
                    sheetSuccess.set(false)
                    latch.countDown()
                }
            })
            sheetOk = try {
                latch.await(45, TimeUnit.SECONDS) && sheetSuccess.get()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                false
            }
        }

        var driveOk = true
        val email = auth.currentEmail?.trim().orEmpty()
        val driveEnabled = auth.isSheetAuthorized || EncryptedCacheHelper.isDriveSyncEnabled(context, email)
        if (email.isNotEmpty() && driveEnabled) {
            try {
                val token = auth.fetchDriveAccessTokenBlocking()
                val (mergedDb, _) = repo.syncWithGoogleDriveBlocking(token, email, forceUpload = false)
                ReminderNotificationManager.checkAndSendReminders(context, mergedDb)
            } catch (_: GoogleAuthManager.DriveAuthorizationNeededException) {
                Log.d(TAG, "Drive consent pending foreground approval; skipping background Drive sync.")
            } catch (_: DriveLockBusyException) {
                Log.d(TAG, "Drive lock held by another device; scheduling retry.")
                driveOk = false
            } catch (e: Exception) {
                Log.w(TAG, "Background Drive sync failed: ${e.message}")
                driveOk = false
            }
        }

        return if (sheetOk && driveOk) Result.success() else Result.retry()
    }

    companion object {
        private const val TAG = "BackgroundSyncWorker"
    }
}
