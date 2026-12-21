package com.samiy.financemanager.util

import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.samiy.financemanager.core.FinanceCoreMath
import java.text.NumberFormat

/**
 * Manages persisted Day/Night Pastel theme and One-Tap Privacy Mode ("Hide Balances").
 */
object ThemeManager {

    const val PREF_NAME = "finmngr_theme_pref"
    const val KEY_THEME = "selected_theme"
    const val KEY_THEME_PRESET = "selected_theme_preset"
    const val KEY_DARK_PRESET = "last_dark_preset"
    const val KEY_LIGHT_PRESET = "last_light_preset"
    const val KEY_PRIVACY_MODE = "privacy_mode_enabled"
    const val KEY_NON_ZERO_ACCOUNTS = "non_zero_accounts_only"
    const val THEME_DARK_PASTEL = "dark_pastel"
    const val THEME_LIGHT_PASTEL = "light_pastel"
    const val DEFAULT_DARK_PRESET = "obsidian_emerald"
    const val DEFAULT_LIGHT_PRESET = "mist_light"

    @Volatile
    private var pendingThemeToast: Boolean = false

    @Volatile
    private var pendingIsLight: Boolean = false

    @JvmStatic
    fun getSelectedTheme(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, THEME_DARK_PASTEL) ?: THEME_DARK_PASTEL
    }

    @JvmStatic
    fun isLightPastel(context: Context): Boolean =
        THEME_LIGHT_PASTEL == getSelectedTheme(context)

    @JvmStatic
    fun applyTheme(context: Context) {
        val mode = if (isLightPastel(context)) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }

    @JvmStatic
    fun getSelectedThemePreset(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val fallback = if (isLightPastel(context)) DEFAULT_LIGHT_PRESET else DEFAULT_DARK_PRESET
        return prefs.getString(KEY_THEME_PRESET, fallback) ?: fallback
    }

    @JvmStatic
    fun setSelectedThemePreset(context: Context, presetId: String, isDark: Boolean) {
        val nextTheme = if (isDark) THEME_DARK_PASTEL else THEME_LIGHT_PASTEL
        val polarityKey = if (isDark) KEY_DARK_PRESET else KEY_LIGHT_PRESET
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, nextTheme)
            .putString(KEY_THEME_PRESET, presetId)
            .putString(polarityKey, presetId)
            .apply()
        pendingIsLight = !isDark
        pendingThemeToast = true
        applyTheme(context)
    }

    @JvmStatic
    fun toggleTheme(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val nextLight = !isLightPastel(context)
        val nextTheme = if (nextLight) THEME_LIGHT_PASTEL else THEME_DARK_PASTEL
        val polarityKey = if (nextLight) KEY_LIGHT_PRESET else KEY_DARK_PRESET
        val fallbackPreset = if (nextLight) DEFAULT_LIGHT_PRESET else DEFAULT_DARK_PRESET
        val nextPreset = prefs.getString(polarityKey, fallbackPreset) ?: fallbackPreset
        prefs.edit()
            .putString(KEY_THEME, nextTheme)
            .putString(KEY_THEME_PRESET, nextPreset)
            .apply()
        pendingIsLight = nextLight
        pendingThemeToast = true
        applyTheme(context)
    }

    @JvmStatic
    fun hasPendingThemeToast(): Boolean = pendingThemeToast

    @JvmStatic
    fun consumePendingThemeToast(): Boolean {
        pendingThemeToast = false
        return pendingIsLight
    }

    @JvmStatic
    fun isPrivacyMode(context: Context?): Boolean {
        if (context == null) return false
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PRIVACY_MODE, false)
    }

    @JvmStatic
    fun setPrivacyMode(context: Context?, enabled: Boolean) {
        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(KEY_PRIVACY_MODE, enabled)
            ?.apply()
    }

    @JvmStatic
    fun togglePrivacyMode(context: Context?): Boolean {
        val next = !isPrivacyMode(context)
        setPrivacyMode(context, next)
        return next
    }

    @JvmStatic
    fun isNonZeroAccountsOnly(context: Context?): Boolean {
        if (context == null) return false
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NON_ZERO_ACCOUNTS, false)
    }

    @JvmStatic
    fun setNonZeroAccountsOnly(context: Context?, enabled: Boolean) {
        context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(KEY_NON_ZERO_ACCOUNTS, enabled)
            ?.apply()
    }

    @JvmStatic
    fun maskIfPrivate(context: Context?, formattedText: String): String =
        FinanceCoreMath.maskCurrency(formattedText, isPrivacyMode(context))

    @JvmStatic
    fun formatInr(context: Context?, amount: Double, currencyFormat: NumberFormat): String {
        var formatted = currencyFormat.format(amount).replace("INR", "₹").replace(".00", "").trim()
        while (formatted.startsWith("₹₹")) {
            formatted = formatted.substring(1)
        }
        if (!formatted.startsWith("₹") && !formatted.startsWith("-₹") && !formatted.startsWith("+₹")) {
            formatted = "₹$formatted"
        }
        return maskIfPrivate(context, formatted)
    }
}
