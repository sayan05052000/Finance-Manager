package com.samiy.financemanager.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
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

        if (!GoogleAuthManager.getInstance(context).isAuthorized) {
            Log.d(TAG, "User not authorized, skipping background sync.")
            return
        }

        val pendingResult = goAsync()
        val repository = FinanceRepository.getInstance(context)
        repository.syncWithGoogleSheets(object : FinanceRepository.DataCallback {
            override fun onLoaded(database: FinanceDatabase?) {
                if (database != null) {
                    ReminderNotificationManager.checkAndSendReminders(context, database)
                }
                pendingResult?.finish()
            }

            override fun onError(error: String?) {
                Log.w(TAG, "Background sync failed: $error")
                pendingResult?.finish()
            }
        })
    }

    companion object {
        private const val TAG = "AutoSyncReceiver"
        const val ACTION_AUTO_SYNC = "com.samiy.financemanager.ACTION_AUTO_SYNC"
    }
}
