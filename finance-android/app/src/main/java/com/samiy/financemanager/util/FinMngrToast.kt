package com.samiy.financemanager.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.samiy.financemanager.MainActivity

/**
 * In-app toast dispatcher that routes messages to MainActivity's custom animated banner
 * when hosted inside MainActivity, falling back to a standard system Toast otherwise.
 */
object FinMngrToast {

    enum class Type {
        UPDATING,
        SUCCESS,
        ERROR,
        INFO
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    @JvmStatic
    fun show(context: Context?, message: String?) {
        show(context, message, Toast.LENGTH_SHORT, Type.INFO)
    }

    @JvmStatic
    fun show(context: Context?, message: String?, duration: Int) {
        show(context, message, duration, Type.INFO)
    }

    @JvmStatic
    fun show(context: Context?, message: String?, type: Type) {
        val dur = if (type == Type.ERROR || type == Type.UPDATING) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        show(context, message, dur, type)
    }

    @JvmStatic
    fun showUpdating(context: Context?, message: String?) {
        show(context, message, Toast.LENGTH_LONG, Type.UPDATING)
    }

    @JvmStatic
    fun showSuccess(context: Context?, message: String?) {
        show(context, message, Toast.LENGTH_SHORT, Type.SUCCESS)
    }

    @JvmStatic
    fun showError(context: Context?, message: String?) {
        show(context, message, Toast.LENGTH_LONG, Type.ERROR)
    }

    @JvmStatic
    fun showInfo(context: Context?, message: String?) {
        show(context, message, Toast.LENGTH_SHORT, Type.INFO)
    }

    private fun show(context: Context?, message: String?, duration: Int, type: Type) {
        if (context == null || message.isNullOrBlank()) return
        val dispatch = Runnable {
            if (context is MainActivity && !context.isFinishing && !context.isDestroyed) {
                context.showInAppToast(message, type)
            } else {
                Toast.makeText(context.applicationContext, message, duration).show()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dispatch.run()
        } else {
            mainHandler.post(dispatch)
        }
    }
}
