package com.samiy.financemanager.util;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

/**
 * Resilient SwipeRefreshLayout dismissal helper to prevent stuck loading spinners
 * across tab switches and immediate layout invalidations.
 */
public final class SwipeRefreshHelper {
    private SwipeRefreshHelper() {}

    public static void stop(SwipeRefreshLayout swipeRefresh) {
        if (swipeRefresh == null) return;
        swipeRefresh.setRefreshing(false);
        swipeRefresh.clearAnimation();
        swipeRefresh.post(() -> {
            swipeRefresh.setRefreshing(false);
            swipeRefresh.clearAnimation();
        });
    }
}
