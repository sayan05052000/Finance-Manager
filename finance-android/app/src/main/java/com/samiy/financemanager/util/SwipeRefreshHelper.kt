package com.samiy.financemanager.util

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

object SwipeRefreshHelper {
    @JvmStatic
    fun stop(swipeRefresh: SwipeRefreshLayout?) {
        if (swipeRefresh != null && swipeRefresh.isRefreshing) {
            swipeRefresh.isRefreshing = false
        }
    }
}
