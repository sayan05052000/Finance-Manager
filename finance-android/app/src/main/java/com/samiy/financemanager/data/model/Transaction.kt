package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.util.DateTimeHelper
import java.io.Serializable
import java.util.Locale

class Transaction : Serializable {
    @JvmField
    @SerializedName("id")
    var id: Long = 0L

    @JvmField
    @SerializedName("date")
    var date: String = ""

    @JvmField
    @SerializedName("credit")
    var credit: Double = 0.0

    @JvmField
    @SerializedName("debit")
    var debit: Double = 0.0

    @JvmField
    @SerializedName("net")
    var net: Double = 0.0

    @JvmField
    @SerializedName("remainder")
    var remainder: Double = 0.0

    @JvmField
    @SerializedName("subCategory")
    var subCategory: String = ""

    @JvmField
    @SerializedName("type")
    var type: String = "Expense"

    @JvmField
    @SerializedName("loans")
    var loans: String = ""

    @JvmField
    @SerializedName("account")
    var account: String = ""

    @JvmField
    @SerializedName("category")
    var category: String = ""

    @JvmField
    @SerializedName("year")
    var year: Int = 0

    @JvmField
    @SerializedName("month")
    var month: Int = 0

    @JvmField
    @SerializedName("debitWithoutSign")
    var debitWithoutSign: Double = 0.0

    /**
     * Column 14 in Transactions tab indicates if the transaction has been processed by the sheet
     * (e.g. 'Done' or empty).
     */
    @JvmField
    @SerializedName("scannedForBudgetAnalysis")
    var scannedForBudgetAnalysis: String = ""

    @JvmField
    @SerializedName("isProcessed")
    var isProcessed: Boolean = false

    @JvmField
    @SerializedName("description")
    var description: String = ""

    @JvmField
    @SerializedName("taggedCreditCard")
    var taggedCreditCard: String = ""

    @JvmField
    @SerializedName("isEffectingUnbilled")
    var isEffectingUnbilled: Boolean? = true

    @JvmField
    @SerializedName("ccOffsetTarget")
    var ccOffsetTarget: String = "unbilled" // "unbilled" or "billed"

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

    @JvmField
    @SerializedName("syncState")
    var syncState: String = "CLEAN"

    @get:JvmName("isOffsetUnbilled")
    val isOffsetUnbilled: Boolean
        get() {
            isEffectingUnbilled?.let { return it }
            return !ccOffsetTarget.orEmpty().trim().equals("billed", ignoreCase = true)
        }

    val displaySource: String
        get() {
            val l = loans.orEmpty().trim()
            if (l.isNotEmpty()) {
                val card = taggedCreditCard.orEmpty().trim()
                return if (card.isNotEmpty()) "$loans ($card)" else loans
            }
            if (account.orEmpty().trim().isNotEmpty()) {
                return account
            }
            return "General"
        }

    /**
     * A transaction is an expense ONLY if explicitly marked as "Expense".
     * A value in debit does not make it an expense (e.g. "Do not Consider", "Transfer", "Income").
     */
    @get:JvmName("isExpense")
    val isExpense: Boolean
        get() = "Expense".equals(type.orEmpty().trim(), ignoreCase = true)

    /**
     * If an expense has a positive debit, it means it is balancing out (refund, cashback, reversal).
     */
    @get:JvmName("isBalancingOut")
    val isBalancingOut: Boolean
        get() = isExpense && debit > 0

    /**
     * Net budget spend contribution:
     * - Returns 0 for non-expenses (e.g. transfers, "Do not Consider").
     * - Returns positive amount for normal expenses (debit < 0 -> -debit).
     * - Returns negative amount for balancing out expenses (debit > 0 -> -debit).
     */
    val expenseContribution: Double
        get() {
            if (!isExpense) return 0.0
            if (debit != 0.0) return -debit
            if (debitWithoutSign != 0.0) return debitWithoutSign
            return 0.0
        }

    val formattedDate: String
        get() {
            val formatted = DateTimeHelper.formatDisplayDate(date)
            if (month > 0 && formatted.contains("/")) {
                val parts = formatted.split("/")
                if (parts.size == 3) {
                    val d = parts[0].trim().toIntOrNull()
                    val m = parts[1].trim().toIntOrNull()
                    val y = parts[2].trim().toIntOrNull()
                    if (d == 5 && m == month && y != null && (year == 0 || y == year)) {
                        return String.format(Locale.US, "06/%02d/%04d", m, y)
                    }
                }
            }
            return formatted
        }

    val epochDay: Long
        get() {
            val clean = formattedDate
            val parts = when {
                clean.contains("/") -> clean.split("/")
                clean.contains("-") -> clean.split("-")
                else -> return 0L
            }
            if (parts.size == 3) {
                val p0 = parts[0].trim().toIntOrNull() ?: return 0L
                val p1 = parts[1].trim().toIntOrNull() ?: return 0L
                val p2 = parts[2].trim().toIntOrNull() ?: return 0L
                return if (p0 > 1000) {
                    p0.toLong() * 10000L + p1 * 100L + p2
                } else {
                    p2.toLong() * 10000L + p1 * 100L + p0
                }
            }
            return 0L
        }

    val cycleMonth: Int
        get() {
            if (month > 0) return month
            val clean = formattedDate
            if (clean.contains("/")) {
                val parts = clean.split("/")
                if (parts.size == 3) {
                    val d = parts[0].trim().toIntOrNull() ?: return 0
                    val m = parts[1].trim().toIntOrNull() ?: return 0
                    return if (d < 6) (if (m == 1) 12 else m - 1) else m
                }
            }
            return 0
        }

    val cycleYear: Int
        get() {
            if (year > 0) return year
            val clean = formattedDate
            if (clean.contains("/")) {
                val parts = clean.split("/")
                if (parts.size == 3) {
                    val d = parts[0].trim().toIntOrNull() ?: return 0
                    val m = parts[1].trim().toIntOrNull() ?: return 0
                    val y = parts[2].trim().toIntOrNull() ?: return 0
                    return if (d < 6 && m == 1) y - 1 else y
                }
            }
            return 0
        }

    fun isInCycle(cYear: Int, cMonth: Int): Boolean = cycleYear == cYear && cycleMonth == cMonth

    val resolvedYear: Int
        get() = cycleYear

    val resolvedMonth: Int
        get() = cycleMonth

    val cycleLabel: String
        get() {
            val m = cycleMonth
            val y = cycleYear
            return if (m in 1..12 && y > 0) "${MONTH_NAMES[m - 1]} $y" else ""
        }

    companion object {
        private val MONTH_NAMES = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        @JvmField
        val DATE_DESC_COMPARATOR: Comparator<Transaction?> = Comparator { t1, t2 ->
            if (t1 == null && t2 == null) return@Comparator 0
            if (t1 == null) return@Comparator 1
            if (t2 == null) return@Comparator -1
            val day1 = t1.epochDay
            val day2 = t2.epochDay
            if (day1 != day2) return@Comparator day2.compareTo(day1)
            val local1 = t1.id < 0
            val local2 = t2.id < 0
            if (local1 != local2) return@Comparator if (local1) -1 else 1
            if (local1) {
                val u1 = t1.syncUpdatedAt.orEmpty()
                val u2 = t2.syncUpdatedAt.orEmpty()
                val tsCmp = u2.compareTo(u1)
                if (tsCmp != 0) return@Comparator tsCmp
                return@Comparator t1.id.compareTo(t2.id)
            }
            t2.id.compareTo(t1.id)
        }
    }
}
