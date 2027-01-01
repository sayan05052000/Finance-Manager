package com.samiy.financemanager.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.core.graphics.createBitmap
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale

/**
 * Theme-aware home-screen widget showing the active cycle remaining budget
 * (respecting One-Tap Privacy Mode), daily safe limit, progress bar, and a
 * direct `+ Expense` shortcut into Finance Manager.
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
        private data class WidgetThemeSpec(
            val startColor: Int,
            val endColor: Int,
            val orbColor: Int,
            val isLight: Boolean
        )

        private fun resolveWidgetTheme(presetId: String, isLight: Boolean): WidgetThemeSpec = when (presetId.lowercase(Locale.ROOT)) {
            "midnight_sapphire" -> WidgetThemeSpec(0xFF0F172A.toInt(), 0xFF1D4ED8.toInt(), 0x3338BDF8, false)
            "carbon_amethyst" -> WidgetThemeSpec(0xFF181028.toInt(), 0xFF7C3AED.toInt(), 0x33EC4899, false)
            "coral_pop" -> WidgetThemeSpec(0xFFEA580C.toInt(), 0xFFE11D48.toInt(), 0x33FDE047, false)
            "warm_linen" -> WidgetThemeSpec(0xFFFFF7ED.toInt(), 0xFFFED7AA.toInt(), 0x22EA580C, true)
            "mist_light" -> WidgetThemeSpec(0xFFF0F9FF.toInt(), 0xFFE0E7FF.toInt(), 0x220284C7, true)
            else -> if (isLight) {
                WidgetThemeSpec(0xFFF0F9FF.toInt(), 0xFFE0E7FF.toInt(), 0x220284C7, true)
            } else {
                WidgetThemeSpec(0xFF064E3B.toInt(), 0xFF0284C7.toInt(), 0x3334D399, false)
            }
        }

        private fun renderAuroraBackdrop(spec: WidgetThemeSpec): Bitmap {
            val w = 640
            val h = 240
            val bmp = createBitmap(w, h)
            val canvas = Canvas(bmp)
            val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val radius = 44f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), spec.startColor, spec.endColor, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)

            val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.orbColor }
            canvas.drawCircle(w * 0.88f, h * 0.16f, 120f, orbPaint)
            canvas.drawCircle(w * 0.12f, h * 0.92f, 95f, orbPaint)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = if (spec.isLight) 0x220F172A else 0x33FFFFFF
            }
            canvas.drawRoundRect(RectF(1f, 1f, w - 1f, h - 1f), radius, radius, rimPaint)
            return bmp
        }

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

            val presetId = ThemeManager.getSelectedThemePreset(context)
            val isLight = ThemeManager.isLightPastel(context)
            val spec = resolveWidgetTheme(presetId, isLight)
            val primaryText = if (spec.isLight) 0xFF0F172A.toInt() else Color.WHITE
            val secondaryText = if (spec.isLight) 0xFF334155.toInt() else 0xE2FFFFFF.toInt()

            try { views.setImageViewBitmap(R.id.ivWidgetBg, renderAuroraBackdrop(spec)) } catch (_: Exception) {}
            views.setTextColor(R.id.tvWidgetCycle, secondaryText)
            views.setTextColor(R.id.tvWidgetRemaining, primaryText)
            views.setTextColor(R.id.tvWidgetPerDay, if (spec.isLight) 0xFF0F172A.toInt() else Color.WHITE)
            views.setTextColor(R.id.btnWidgetAddExpense, if (spec.isLight) 0xFF0F172A.toInt() else Color.WHITE)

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

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val openAppIntent = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, 0, openAppIntent, flags))

            val addTxIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_ADD_TX
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            views.setOnClickPendingIntent(R.id.btnWidgetAddExpense, PendingIntent.getActivity(context, 101, addTxIntent, flags))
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
