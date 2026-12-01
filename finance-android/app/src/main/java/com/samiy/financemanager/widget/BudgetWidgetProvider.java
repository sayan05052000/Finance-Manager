package com.samiy.financemanager.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import com.samiy.financemanager.MainActivity;
import com.samiy.financemanager.R;
import com.samiy.financemanager.data.FinanceRepository;
import com.samiy.financemanager.data.model.CurrentCycle;
import com.samiy.financemanager.data.model.FinanceDatabase;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Home-screen widget showing the active 6th-to-5th cycle remaining budget
 * and a 1-tap launch shortcut into Finance Manager.
 */
public class BudgetWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        FinanceRepository repo = FinanceRepository.getInstance(context);
        repo.refreshLocalClockIfNeeded();
        FinanceDatabase db = repo.getDatabase();
        for (int id : appWidgetIds) {
            updateWidget(context, appWidgetManager, id, db);
        }
    }

    public static void updateAll(Context context, FinanceDatabase db) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, BudgetWidgetProvider.class));
            for (int id : ids) {
                updateWidget(context, mgr, id, db);
            }
        } catch (Exception ignored) {}
    }

    private static void updateWidget(Context context, AppWidgetManager mgr, int widgetId, FinanceDatabase db) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_budget);
        NumberFormat fmt = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

        if (db != null && db.currentCycle != null) {
            CurrentCycle c = db.currentCycle;
            views.setTextViewText(R.id.tvWidgetCycle, c.cycleName + " • " + c.daysLeft + "d left");
            String rem = fmt.format(c.remainder).replace("INR", "₹").replace(".00", "").trim();
            views.setTextViewText(R.id.tvWidgetRemaining, rem);
            String perDay = fmt.format(c.canSpendPerDay).replace("INR", "₹").replace(".00", "").trim();
            views.setTextViewText(R.id.tvWidgetPerDay, "Daily limit: " + perDay);
        } else {
            views.setTextViewText(R.id.tvWidgetCycle, "Finance Manager");
            views.setTextViewText(R.id.tvWidgetRemaining, "Tap to sync");
            views.setTextViewText(R.id.tvWidgetPerDay, "");
        }

        Intent intent = new Intent(context, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent, flags);
        views.setOnClickPendingIntent(R.id.widgetRoot, pi);

        mgr.updateAppWidget(widgetId, views);
    }
}
