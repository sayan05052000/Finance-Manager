package com.samiy.financemanager.util

import com.samiy.financemanager.data.model.SipItem
import java.util.Locale

object SipHelper {

    @JvmField
    val SHORT_MONTHS = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    @JvmField
    val FULL_MONTHS = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    @JvmStatic
    fun getNextMonthName(month: String?): String {
        val trimmed = month?.trim().orEmpty()
        if (trimmed.isEmpty()) return "Jan"

        val parts = trimmed.split(Regex("\\s+"))
        val monthPart = parts[0]
        var yearPart = if (parts.size > 1) parts[1].toIntOrNull() else null

        var index = -1
        var isFull = false
        for (i in 0 until 12) {
            if (SHORT_MONTHS[i].equals(monthPart, ignoreCase = true)) {
                index = i
                isFull = false
                break
            }
            if (FULL_MONTHS[i].equals(monthPart, ignoreCase = true)) {
                index = i
                isFull = true
                break
            }
        }
        if (index == -1) {
            val lower = monthPart.lowercase(Locale.ROOT)
            index = SHORT_MONTHS.indexOfFirst { lower.startsWith(it.lowercase(Locale.ROOT)) }
        }
        if (index == -1) return "Jan"

        val nextIndex = (index + 1) % 12
        val label = if (isFull) FULL_MONTHS[nextIndex] else SHORT_MONTHS[nextIndex]
        return if (yearPart != null) {
            if (nextIndex == 0) yearPart += 1
            "$label $yearPart"
        } else {
            label
        }
    }

    @JvmStatic
    fun advanceSipCycle(source: SipItem?): SipItem? {
        if (source == null) return null
        return source.copy().apply {
            currentMonth = source.nextMonth?.trim()?.takeIf { it.isNotEmpty() }
                ?: getNextMonthName(source.currentMonth)
            currentSip = if (source.nextSip > 0) source.nextSip else source.currentSip
            currentStatus = "Not Paid"
            nextMonth = getNextMonthName(currentMonth)
            nextSip = currentSip
            nextStatus = "Not Paid"
        }
    }
}
