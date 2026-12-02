package com.samiy.financemanager.util

import android.content.Context
import android.widget.EditText
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.dialog.CustomCalendarDialog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale

/**
 * Thread-safe, allocation-free date formatting and calendar math helpers using java.time.
 */
object DateTimeHelper {
    private val UTC_ZONE = ZoneId.of("UTC")
    private val IST_ZONE = ZoneId.of("Asia/Kolkata")
    private val DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
    private val ISO_LOCAL_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    @JvmStatic
    fun formatDisplayDate(dateStr: String?): String {
        val trimmed = dateStr?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""

        if (trimmed.contains("T")) {
            val formattedIso = runCatching {
                Instant.parse(trimmed).atZone(IST_ZONE).toLocalDate().format(DISPLAY_FMT)
            }.getOrNull() ?: runCatching {
                val head = if (trimmed.length >= 19) trimmed.substring(0, 19) else trimmed
                LocalDateTime.parse(head, ISO_LOCAL_FMT)
                    .atZone(UTC_ZONE)
                    .withZoneSameInstant(IST_ZONE)
                    .toLocalDate()
                    .format(DISPLAY_FMT)
            }.getOrNull()
            if (formattedIso != null) return formattedIso
        }

        if (trimmed.contains("/")) {
            val parts = trimmed.split("/")
            if (parts.size == 3) {
                val d = parts[0].trim().toIntOrNull()
                val m = parts[1].trim().toIntOrNull()
                val y = parts[2].trim().toIntOrNull()
                if (d != null && m != null && y != null) {
                    return String.format(Locale.US, "%02d/%02d/%04d", d, m, y)
                }
            }
            return trimmed
        }

        if (trimmed.contains("-")) {
            val parts = trimmed.split("-")
            if (parts.size == 3 && parts[0].length == 4) {
                return "${parts[2]}/${parts[1]}/${parts[0]}"
            }
        }

        return trimmed
    }

    @JvmStatic
    fun extractYear(dateStr: String?): Int {
        val clean = formatDisplayDate(dateStr)
        val parts = clean.split("/")
        return if (parts.size == 3) parts[2].trim().toIntOrNull() ?: 0 else 0
    }

    @JvmStatic
    fun extractMonth(dateStr: String?): Int {
        val clean = formatDisplayDate(dateStr)
        val parts = clean.split("/")
        return if (parts.size == 3) parts[1].trim().toIntOrNull() ?: 0 else 0
    }

    @JvmStatic
    fun showDatePickerDialog(context: Context?, targetEditText: EditText?) {
        if (context == null || targetEditText == null) return
        val currentText = targetEditText.text.toString().trim()
        CustomCalendarDialog(context, currentText) { _, _, _, formattedDate ->
            targetEditText.setText(formattedDate)
        }.show()
    }

    @JvmStatic
    fun setupDatePicker(editText: EditText?) {
        if (editText == null) return
        editText.isFocusable = false
        editText.isClickable = true
        editText.isCursorVisible = false
        editText.setOnClickListener { v -> showDatePickerDialog(v.context, editText) }
    }

    @JvmStatic
    fun setupPastDatePicker(editText: EditText?) {
        if (editText == null) return
        editText.isFocusable = false
        editText.isClickable = true
        editText.isCursorVisible = false
        editText.setOnClickListener { v ->
            val currentText = editText.text.toString().trim()
            val dialog = CustomCalendarDialog(v.context, currentText) { _, _, _, formattedDate ->
                editText.setText(formattedDate)
            }
            dialog.setMaxDate(Calendar.getInstance())
            dialog.show()
        }
    }

    @JvmStatic
    fun setupFutureDatePicker(editText: EditText?) {
        if (editText == null) return
        editText.isFocusable = false
        editText.isClickable = true
        editText.isCursorVisible = false
        editText.setOnClickListener { v ->
            val currentText = editText.text.toString().trim()
            val dialog = CustomCalendarDialog(v.context, currentText) { _, _, _, formattedDate ->
                editText.setText(formattedDate)
            }
            dialog.setMinDate(Calendar.getInstance())
            dialog.show()
        }
    }

    @JvmStatic
    fun setupDueDatePicker(editText: EditText?, maturityDateStr: String?) {
        if (editText == null) return
        editText.isFocusable = false
        editText.isClickable = true
        editText.isCursorVisible = false
        editText.setOnClickListener { v ->
            val currentText = editText.text.toString().trim()
            val dialog = CustomCalendarDialog(v.context, currentText) { _, _, _, formattedDate ->
                editText.setText(formattedDate)
            }
            dialog.setMinDate(Calendar.getInstance())

            val matClean = formatDisplayDate(maturityDateStr)
            if (matClean.contains("/")) {
                runCatching { LocalDate.parse(matClean, DISPLAY_FMT) }.getOrNull()?.let { matDate ->
                    val matCal = Calendar.getInstance().apply {
                        set(matDate.year, matDate.monthValue - 1, matDate.dayOfMonth)
                    }
                    dialog.setMaxDate(matCal)
                }
            }
            dialog.show()
        }
    }

    @JvmStatic
    fun getDaysRemaining(dateStr: String?): Int? {
        val clean = formatDisplayDate(dateStr)
        if (!clean.contains("/")) return null
        val targetDate = runCatching { LocalDate.parse(clean, DISPLAY_FMT) }.getOrNull() ?: return null
        val today = FinanceCoreMath.currentIstDate()
        return ChronoUnit.DAYS.between(today, targetDate).toInt()
    }

    @JvmStatic
    fun advanceDateByOneMonth(dateStr: String?): String {
        val raw = dateStr?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val clean = formatDisplayDate(raw)
        val parsed = runCatching { LocalDate.parse(clean, DISPLAY_FMT) }.getOrNull() ?: return raw
        return parsed.plusMonths(1).format(DISPLAY_FMT)
    }

    @JvmStatic
    fun rollbackDateByOneMonth(dateStr: String?): String {
        val raw = dateStr?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val clean = formatDisplayDate(raw)
        val parsed = runCatching { LocalDate.parse(clean, DISPLAY_FMT) }.getOrNull() ?: return raw
        return parsed.minusMonths(1).format(DISPLAY_FMT)
    }
}
