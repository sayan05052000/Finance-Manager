package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreTransactionLike
import com.samiy.financemanager.core.SafeBool
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeNullableBool
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.util.DateTimeHelper
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.Locale
import java.io.Serializable as JavaSerializable

@Serializable
class Transaction : JavaSerializable, CoreTransactionLike {
    @JvmField
    @SerialName("id")
    @SerializedName("id")
    var id: SafeLong = 0L

    @JvmField
    @SerialName("date")
    @SerializedName("date")
    var date: SafeString = ""

    @JvmField
    @SerialName("credit")
    @SerializedName("credit")
    var credit: SafeDouble = 0.0

    @JvmField
    @SerialName("debit")
    @SerializedName("debit")
    var debit: SafeDouble = 0.0

    @JvmField
    @SerialName("net")
    @SerializedName("net")
    var net: SafeDouble = 0.0

    @JvmField
    @SerialName("remainder")
    @SerializedName("remainder")
    var remainder: SafeDouble = 0.0

    @JvmField
    @SerialName("subCategory")
    @SerializedName("subCategory")
    var subCategory: SafeString = ""

    @JvmField
    @SerialName("type")
    @SerializedName("type")
    var type: SafeString = "Expense"

    @JvmField
    @SerialName("loans")
    @SerializedName("loans")
    var loans: SafeString = ""

    @JvmField
    @SerialName("account")
    @SerializedName("account")
    var account: SafeString = ""

    @JvmField
    @SerialName("category")
    @SerializedName("category")
    var category: SafeString = ""

    @JvmField
    @SerialName("year")
    @SerializedName("year")
    var year: SafeInt = 0

    @JvmField
    @SerialName("month")
    @SerializedName("month")
    var month: SafeInt = 0

    @JvmField
    @SerialName("debitWithoutSign")
    @SerializedName("debitWithoutSign")
    var debitWithoutSign: SafeDouble = 0.0

    @JvmField
    @SerialName("scannedForBudgetAnalysis")
    @SerializedName("scannedForBudgetAnalysis")
    var scannedForBudgetAnalysis: SafeString = ""

    @JvmField
    @SerialName("isProcessed")
    @SerializedName("isProcessed")
    var isProcessed: SafeBool = false

    @JvmField
    @SerialName("description")
    @SerializedName("description")
    var description: SafeString = ""

    @JvmField
    @SerialName("taggedCreditCard")
    @SerializedName("taggedCreditCard")
    var taggedCreditCard: SafeString = ""

    @JvmField
    @SerialName("isEffectingUnbilled")
    @SerializedName("isEffectingUnbilled")
    var isEffectingUnbilled: SafeNullableBool = true

    @JvmField
    @SerialName("ccOffsetTarget")
    @SerializedName("ccOffsetTarget")
    var ccOffsetTarget: SafeString = "unbilled"

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

    @JvmField
    @SerialName("syncState")
    @SerializedName("syncState")
    var syncState: SafeString = "CLEAN"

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

    @get:JvmName("isExpense")
    val isExpense: Boolean
        get() = "Expense".equals(type.orEmpty().trim(), ignoreCase = true)

    @get:JvmName("isBalancingOut")
    val isBalancingOut: Boolean
        get() = isExpense && debit > 0

    val expenseContribution: Double
        get() {
            if (!isExpense) return 0.0
            if (debit != 0.0) return -debit
            if (debitWithoutSign != 0.0) return debitWithoutSign
            return 0.0
        }

    @Transient
    @kotlin.jvm.Transient
    private var cachedDateKey: String? = null

    @Transient
    @kotlin.jvm.Transient
    private var cachedFormattedDateVal: String = ""

    @Transient
    @kotlin.jvm.Transient
    private var cachedEpochKey: String? = null

    @Transient
    @kotlin.jvm.Transient
    private var cachedEpochDayVal: Long = Long.MIN_VALUE

    override val txId: Long get() = id
    override val txAccount: String get() = account.orEmpty()
    override val txLoans: String get() = loans.orEmpty()
    override val txRemainder: Double get() = remainder
    override val txEffectiveAmount: Double
        get() = com.samiy.financemanager.core.FinanceCoreMath.resolveEffectiveTransactionAmount(
            net,
            credit,
            debit,
            debitWithoutSign
        )
    override val txEpochDay: Long get() = epochDay

    private fun isCanonicalDmy(s: String): Boolean {
        if (s.length != 10 || s[2] != '/' || s[5] != '/') return false
        return s[0] in '0'..'9' && s[1] in '0'..'9' &&
            s[3] in '0'..'9' && s[4] in '0'..'9' &&
            s[6] in '0'..'9' && s[7] in '0'..'9' && s[8] in '0'..'9' && s[9] in '0'..'9'
    }

    private fun twoDigits(a: Char, b: Char): Int = (a - '0') * 10 + (b - '0')

    private fun fourDigits(a: Char, b: Char, c: Char, d: Char): Int =
        (a - '0') * 1000 + (b - '0') * 100 + (c - '0') * 10 + (d - '0')

    val formattedDate: String
        get() {
            val raw = date.orEmpty()
            val yVal = year
            val mVal = month
            val key = "$raw|$yVal|$mVal"
            if (cachedDateKey == key) return cachedFormattedDateVal
            val trimmed = raw.trim()
            val formatted = if (isCanonicalDmy(trimmed)) trimmed else DateTimeHelper.formatDisplayDate(trimmed)
            val resolved = if (mVal > 0 && isCanonicalDmy(formatted)) {
                val d = twoDigits(formatted[0], formatted[1])
                val m = twoDigits(formatted[3], formatted[4])
                val y = fourDigits(formatted[6], formatted[7], formatted[8], formatted[9])
                if (d == 5 && m == mVal && (yVal == 0 || y == yVal)) {
                    "06${formatted.substring(2)}"
                } else {
                    formatted
                }
            } else if (mVal > 0 && formatted.contains("/")) {
                val parts = formatted.split("/")
                if (parts.size == 3) {
                    val d = parts[0].trim().toIntOrNull()
                    val m = parts[1].trim().toIntOrNull()
                    val y = parts[2].trim().toIntOrNull()
                    if (d == 5 && m == mVal && y != null && (yVal == 0 || y == yVal)) {
                        String.format(Locale.US, "06/%02d/%04d", m, y)
                    } else formatted
                } else formatted
            } else {
                formatted
            }
            cachedFormattedDateVal = resolved
            cachedDateKey = key
            return resolved
        }

    val epochDay: Long
        get() {
            val raw = date.orEmpty()
            val key = "$raw|$year|$month"
            if (cachedEpochKey == key && cachedEpochDayVal != Long.MIN_VALUE) return cachedEpochDayVal
            val clean = formattedDate
            val computed = if (isCanonicalDmy(clean)) {
                val d = twoDigits(clean[0], clean[1])
                val m = twoDigits(clean[3], clean[4])
                val y = fourDigits(clean[6], clean[7], clean[8], clean[9])
                y.toLong() * 10000L + m * 100L + d
            } else {
                val sep = if (clean.contains('/')) '/' else if (clean.contains('-')) '-' else '\u0000'
                if (sep == '\u0000') 0L else {
                    val parts = clean.split(sep)
                    if (parts.size == 3) {
                        val p0 = parts[0].trim().toIntOrNull()
                        val p1 = parts[1].trim().toIntOrNull()
                        val p2 = parts[2].trim().toIntOrNull()
                        if (p0 == null || p1 == null || p2 == null) 0L
                        else if (p0 > 1000) p0.toLong() * 10000L + p1 * 100L + p2
                        else p2.toLong() * 10000L + p1 * 100L + p0
                    } else 0L
                }
            }
            cachedEpochDayVal = computed
            cachedEpochKey = key
            return computed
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
