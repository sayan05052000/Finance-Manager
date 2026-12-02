package com.samiy.financemanager.util

import android.graphics.Rect
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.TouchDelegate
import android.view.View
import kotlin.math.max

/**
 * Lightweight wrapper for tactile haptic feedback and >=48dp touch-target accessibility expansion.
 */
object HapticHelper {

    @JvmStatic
    fun tick(view: View?) {
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    @JvmStatic
    fun confirm(view: View?) {
        if (view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    @JvmStatic
    fun reject(view: View?) {
        if (view == null) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    @JvmStatic
    @JvmOverloads
    fun expandTouchTarget(view: View?, minDp: Int = 48) {
        val parent = view?.parent as? View ?: return
        val minPx = (minDp * view.resources.displayMetrics.density).toInt()
        parent.post {
            val rect = Rect()
            view.getHitRect(rect)
            val padH = max(0, (minPx - rect.width()) / 2)
            val padV = max(0, (minPx - rect.height()) / 2)
            if (padH > 0 || padV > 0) {
                rect.inset(-padH, -padV)
                parent.touchDelegate = TouchDelegate(rect, view)
            }
        }
    }
}
