package com.samiy.financemanager.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.DriveLockBusyException
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.util.BackgroundSyncManager
import com.samiy.financemanager.util.ReminderNotificationManager

class AutoSyncReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return

        BackgroundSyncManager.scheduleNextSync(context)

        val action = intent?.action ?: ""
        if (Intent.ACTION_BOOT_COMPLETED == action) {
            Log.d(TAG, "Device rebooted; auto-sync rescheduled.")
            return
        }

        val auth = GoogleAuthManager.getInstance(context)
        if (!auth.isSignedIn) {
            Log.d(TAG, "User not signed in, skipping background sync.")
            return
        }

        val pendingResult = goAsync()
        val repository = FinanceRepository.getInstance(context)

        fun finishWithDriveSync() {
            Thread {
                try {
                    repository.awaitInitialCache(3000L)
                    val email = auth.currentEmail?.trim().orEmpty()
                    val driveEnabled = auth.isSheetAuthorized || EncryptedCacheHelper.isDriveSyncEnabled(context, email)
                    if (email.isNotEmpty() && driveEnabled) {
                        val token = auth.fetchDriveAccessTokenBlocking()
                        val (mergedDb, _) = repository.syncWithGoogleDriveBlocking(
                            accessToken = token,
                            expectedEmail = email,
                            forceUpload = false,
                            lockWaitTimeoutMs = 5_000L
                        )
                        ReminderNotificationManager.checkAndSendReminders(context, mergedDb)
                    } else if (repository.database != null) {
                        ReminderNotificationManager.checkAndSendReminders(context, repository.database)
                    }
                } catch (_: GoogleAuthManager.DriveAuthorizationNeededException) {
                    Log.d(TAG, "Drive consent pending foreground approval.")
                } catch (_: DriveLockBusyException) {
                    Log.d(TAG, "Drive lock busy during receiver tick; next cycle will sync.")
                } catch (e: Exception) {
                    Log.w(TAG, "Background Drive sync failed: $e")
                } finally {
                    pendingResult?.finish()
                }
            }.start()
        }

        if (auth.isSheetAuthorized) {
            repository.syncWithGoogleSheets(object : FinanceRepository.DataCallback {
                override fun onLoaded(database: FinanceDatabase?) {
                    if (database != null) {
                        ReminderNotificationManager.checkAndSendReminders(context, database)
                    }
                    finishWithDriveSync()
                }

                override fun onError(error: String?) {
                    Log.w(TAG, "Background Sheet sync failed: $error")
                    finishWithDriveSync()
                }
            })
        } else {
            finishWithDriveSync()
        }
    }

    companion object {
        private const val TAG = "AutoSyncReceiver"
        const val ACTION_AUTO_SYNC = "com.samiy.financemanager.ACTION_AUTO_SYNC"
    }
}
