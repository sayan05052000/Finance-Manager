package com.samiy.financemanager.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.core.content.ContextCompat
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.model.FinanceDatabase
import java.text.NumberFormat
import java.util.Locale

object ReminderNotificationManager {
    private const val TAG = "ReminderNotifMgr"
    const val CHANNEL_ID = "due_date_reminders_channel"
    private const val PREF_NAME = "due_date_notifications_tracker"

    @JvmStatic
    fun createNotificationChannel(context: Context?) {
        if (context == null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Due Date Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily reminders for upcoming LIC/Tata AIA policies and Credit Card bills"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    @JvmStatic
    fun checkAndSendReminders(context: Context?, db: FinanceDatabase?) {
        if (context == null || db == null) return
        createNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.d(TAG, "Notification permission not granted, skipping notification posting.")
            return
        }

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayStr = FinanceCoreMath.currentIstDate().toString()
        val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
        val notificationManager = NotificationManagerCompat.from(context)

        db.insurance.forEach { p ->
            if (p.isLicOrTataAia && !p.isFullyPaidOrMatured()) {
                val days = p.daysRemaining
                if (days != null && days in 0..14) {
                    val itemKey = "policy_${p.policyNumber.trim()}"
                    if (todayStr != prefs.getString("last_notified_$itemKey", "")) {
                        val daysText = formatDaysText(days, p.dueDate)
                        val amountStr = currencyFormat.format(p.premiumAmount).replace("INR", "₹").replace(".00", "")
                        val title = "🛡️ Policy Premium Reminder: ${p.subCategory}"
                        val body = "Policy ${p.policyNumber} • $amountStr • $daysText"
                        sendNotification(context, notificationManager, itemKey.hashCode(), title, body)
                        prefs.edit { putString("last_notified_$itemKey", todayStr) }
                    }
                }
            }
        }

        db.creditCards.forEach { c ->
            if (c.billedAmount > 0) {
                val days = c.daysRemaining
                if (days != null && days in 0..14) {
                    val itemKey = "card_${c.cardName.trim()}"
                    if (todayStr != prefs.getString("last_notified_$itemKey", "")) {
                        val daysText = formatDaysText(days, c.dueDate)
                        val amountStr = currencyFormat.format(c.billedAmount).replace("INR", "₹").replace(".00", "")
                        val title = "💳 Credit Card Bill Due: ${c.cardName}"
                        val body = "$amountStr bill • $daysText"
                        sendNotification(context, notificationManager, itemKey.hashCode(), title, body)
                        prefs.edit { putString("last_notified_$itemKey", todayStr) }
                    }
                }
            }
        }

        // Remind once per day during the 1st–6th of the month for unpaid active SIPs.
        val istToday = FinanceCoreMath.currentIstDate()
        if (istToday.dayOfMonth in 1..6) {
            val unpaidSips = db.sips.filter {
                it.currentSip > 0.01 && !it.currentStatus.trim().equals("Paid", ignoreCase = true)
            }
            if (unpaidSips.isNotEmpty()) {
                val itemKey = "sip_due_${istToday.year}_${istToday.monthValue}"
                if (todayStr != prefs.getString("last_notified_$itemKey", "")) {
                    val total = unpaidSips.sumOf { it.currentSip }
                    val amountStr = currencyFormat.format(total).replace("INR", "₹").replace(".00", "")
                    val title = "📈 ${unpaidSips.size} Monthly SIP${if (unpaidSips.size == 1) "" else "s"} Pending"
                    val body = "$amountStr scheduled across ${unpaidSips.take(3).joinToString { it.fundName }}"
                    sendNotification(context, notificationManager, itemKey.hashCode(), title, body)
                    prefs.edit { putString("last_notified_$itemKey", todayStr) }
                }
            }
        }
    }

    private fun formatDaysText(days: Int, dueDate: String?): String = when (days) {
        0 -> "🚨 Due TODAY!"
        1 -> "⚠️ Due TOMORROW (1 day left)"
        else -> "⏳ Due in $days days ($dueDate)"
    }

    private fun sendNotification(
        context: Context,
        manager: NotificationManagerCompat,
        notificationId: Int,
        title: String,
        body: String
    ) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_finmngr)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            manager.notify(notificationId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException while posting notification: ${se.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Error posting notification", e)
        }
    }
}
