package com.samiy.financemanager.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale

/**
 * Home-screen widget showing the active 6th-to-5th cycle remaining budget
 * (respecting One-Tap Privacy Mode) and a 1-tap launch shortcut into Finance Manager.
 */
class BudgetWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repo = FinanceRepository.getInstance(context)
        repo.refreshLocalClockIfNeeded()
        val db = repo.database
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id, db)
        }
    }

    companion object {
        @JvmStatic
        fun requestWidgetUpdate(context: Context) {
            val db = FinanceRepository.getInstance(context).database
            updateAll(context, db)
        }

        @JvmStatic
        fun updateAll(context: Context, db: FinanceDatabase?) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, BudgetWidgetProvider::class.java))
                for (id in ids) {
                    updateWidget(context, mgr, id, db)
                }
            } catch (_: Exception) {
            }
        }

        @JvmStatic
        internal fun buildRemoteViews(context: Context, db: FinanceDatabase?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_budget)
            val fmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))

            val cycle = db?.currentCycle
            if (cycle != null) {
                views.setTextViewText(R.id.tvWidgetCycle, "${cycle.cycleName} · ${cycle.daysLeft}d left")
                val rem = ThemeManager.formatInr(context, cycle.remainder, fmt)
                val perDay = ThemeManager.formatInr(context, cycle.canSpendPerDay, fmt)
                views.setTextViewText(R.id.tvWidgetRemaining, rem)
                views.setTextViewText(R.id.tvWidgetPerDay, "$perDay/day")
                val pct = if (cycle.budget > 0.0) ((cycle.totalSpend / cycle.budget) * 100.0).toInt().coerceIn(0, 100) else 0
                views.setProgressBar(R.id.pbWidgetBudget, 100, pct, false)
            } else {
                views.setTextViewText(R.id.tvWidgetCycle, "Finance Manager")
                views.setTextViewText(R.id.tvWidgetRemaining, "Tap to sync")
                views.setTextViewText(R.id.tvWidgetPerDay, "Ready")
                views.setProgressBar(R.id.pbWidgetBudget, 100, 0, false)
            }

            val intent = Intent(context, MainActivity::class.java)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getActivity(context, 0, intent, flags)
            views.setOnClickPendingIntent(R.id.widgetRoot, pi)
            return views
        }

        private fun updateWidget(
            context: Context,
            mgr: AppWidgetManager,
            widgetId: Int,
            db: FinanceDatabase?
        ) {
            mgr.updateAppWidget(widgetId, buildRemoteViews(context, db))
        }
    }
}
