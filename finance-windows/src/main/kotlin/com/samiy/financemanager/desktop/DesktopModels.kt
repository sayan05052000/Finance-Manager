package com.samiy.financemanager.desktop

import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DesktopDateHelper {
    private val UTC_TZ = TimeZone.getTimeZone("UTC")
    private val IST_TZ = TimeZone.getTimeZone("Asia/Kolkata")

    fun formatDisplayDate(dateStr: String?): String {
        if (dateStr.isNullOrBlank()) return ""
        val trimmed = dateStr.trim()
        if (trimmed.contains("T")) {
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss"
            )
            for (p in patterns) {
                try {
                    val parser = SimpleDateFormat(p, Locale.US).apply { timeZone = UTC_TZ }
                    val d: Date = parser.parse(trimmed) ?: continue
                    val out = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { timeZone = IST_TZ }
                    return out.format(d)
                } catch (_: Exception) {}
            }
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
        }
        return trimmed
    }

    fun epochDay(dateStr: String?): Long {
        val clean = formatDisplayDate(dateStr)
        val parts = clean.split("/", "-")
        if (parts.size == 3) {
            val p0 = parts[0].trim().toIntOrNull() ?: return 0L
            val p1 = parts[1].trim().toIntOrNull() ?: return 0L
            val p2 = parts[2].trim().toIntOrNull() ?: return 0L
            return if (p0 > 1000) p0 * 10000L + p1 * 100L + p2 else p2 * 10000L + p1 * 100L + p0
        }
        return 0L
    }
}

data class DesktopDatabase(
    @SerializedName("accounts") val accounts: List<DesktopAccount> = emptyList(),
    @SerializedName("loans") val loans: List<DesktopLoan> = emptyList(),
    @SerializedName("holdings") val holdings: List<DesktopHolding> = emptyList(),
    @SerializedName("transactions") val transactions: List<DesktopTransaction> = emptyList(),
    @SerializedName("mutualFundTransactions") val mutualFundTransactions: List<DesktopMfTransaction> = emptyList(),
    @SerializedName("sips") val sips: List<DesktopSip> = emptyList(),
    @SerializedName("creditCards") val creditCards: List<DesktopCreditCard> = emptyList(),
    @SerializedName("budget") val budget: List<DesktopBudget> = emptyList(),
    @SerializedName("goals") val goals: List<DesktopGoal> = emptyList(),
    @SerializedName("insurance") val insurance: List<DesktopInsurance> = emptyList(),
    @SerializedName("categories") val categories: List<DesktopCategory> = emptyList()
) {
    fun totalBankBalance(): Double = accounts.sumOf { it.currentBalance }

    fun creditCardPaymentBalance(): Double =
        loans.firstOrNull { it.name.equals("PAYMENT", ignoreCase = true) }?.let { abs(it.outstanding) } ?: 0.0

    fun creditCardDueAmount(): Double {
        val cc = loans.firstOrNull { it.name.equals("CREDIT CARD", ignoreCase = true) } ?: return 0.0
        return maxOf(0.0, abs(cc.outstanding) - creditCardPaymentBalance())
    }

    fun totalLoanDebt(): Double = loans.filter { it.isDebt }.sumOf { abs(it.outstanding) }

    fun totalReceivables(): Double = loans.filter { !it.isDebt && it.outstanding > 0 }.sumOf { it.outstanding }
    fun totalLedgers(): Double = loans.filter { !it.isDebt && it.outstanding < 0 }.sumOf { abs(it.outstanding) }
    fun totalHoldingsValue(): Double = holdings.sumOf { it.currentValue }
    fun totalHoldingsInvested(): Double = holdings.sumOf { it.investedValue }
    fun totalOneDayChange(): Double = holdings.sumOf { it.oneDayChange }
    fun totalSipMonthly(): Double = sips.sumOf { it.currentSip }
    fun estimatedNetWorth(): Double = (totalBankBalance() + totalHoldingsValue()) - totalLoanDebt()

    fun calculateGoalBalance(g: DesktopGoal): Double {
        val raw = g.contributionJson.trim()
        if (raw.isBlank() || raw == "{}") return g.currentAmount
        return try {
            val obj = JsonParser.parseString(raw).asJsonObject
            var total = 0.0
            if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                val accs = obj.getAsJsonObject("accounts")
                val balMap = accounts.associate { it.name.trim().uppercase() to it.currentBalance }
                for (accName in accs.keySet()) {
                    val pct = try { accs.get(accName).asDouble } catch (_: Exception) { 1.0 }
                    val bal = balMap[accName.trim().uppercase()]
                    if (bal != null) total += bal * pct
                }
            }
            val mfKey = if (obj.has("mutual_funds")) "mutual_funds" else "mutualFunds"
            if (obj.has(mfKey) && obj.get(mfKey).isJsonArray) {
                for (el in obj.getAsJsonArray(mfKey)) {
                    if (!el.isJsonObject) continue
                    val rule = el.asJsonObject
                    val valStr = rule.get("value")?.asString?.trim()?.lowercase() ?: ""
                    val pct = try { rule.get("percentage")?.asDouble ?: 1.0 } catch (_: Exception) { 1.0 }
                    for (h in holdings) {
                        val match = h.savingsCategory.trim().equals(valStr, true) ||
                            h.savingsType.trim().equals(valStr, true) ||
                            h.schemeName.trim().equals(valStr, true)
                        if (match) total += h.currentValue * pct
                    }
                }
            }
            kotlin.math.round(total * 100.0) / 100.0
        } catch (_: Exception) {
            g.currentAmount
        }
    }
}

data class DesktopAccount(
    @SerializedName("name") val name: String = "",
    @SerializedName("currentBalance") val currentBalance: Double = 0.0
)

data class DesktopLoan(
    @SerializedName("name") val name: String = "",
    @SerializedName("outstanding") val outstanding: Double = 0.0,
    @SerializedName("interestRate") val interestRate: Double = 0.0,
    @SerializedName("isDebt") val isDebt: Boolean = false
)

data class DesktopHolding(
    @SerializedName("schemeName") val schemeName: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("subCategory") val subCategory: String = "",
    @SerializedName("savingsType") val savingsType: String = "",
    @SerializedName("savingsCategory") val savingsCategory: String = "",
    @SerializedName("units") val units: Double = 0.0,
    @SerializedName("avgBuyingNav") val avgBuyingNav: Double = 0.0,
    @SerializedName("investedValue") val investedValue: Double = 0.0,
    @SerializedName("nav") val nav: Double = 0.0,
    @SerializedName("navDate") val navDate: String = "",
    @SerializedName("currentValue") val currentValue: Double = 0.0,
    @SerializedName("returns") val returns: Double = 0.0,
    @SerializedName("absReturn") val absReturn: Double = 0.0,
    @SerializedName("oneDayChange") val oneDayChange: Double = 0.0,
    @SerializedName("oneDayChangePercent") val oneDayChangePercent: Double = 0.0
) {
    fun formattedNavDate(): String = DesktopDateHelper.formatDisplayDate(navDate)
}

data class DesktopSip(
    @SerializedName("fundName") val fundName: String = "",
    @SerializedName("role") val role: String = "",
    @SerializedName("currentSip") val currentSip: Double = 0.0,
    @SerializedName("currentMonth") val currentMonth: String = "",
    @SerializedName("currentStatus") val currentStatus: String = "Not Paid",
    @SerializedName("nextSip") val nextSip: Double = 0.0,
    @SerializedName("nextMonth") val nextMonth: String = "",
    @SerializedName("nextStatus") val nextStatus: String = "Not Paid",
    @SerializedName("bankAccount") val bankAccount: String = "",
    @SerializedName("platform") val platform: String = ""
)

data class DesktopCreditCard(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("cardName") val cardName: String = "",
    @SerializedName("billedAmount") val billedAmount: Double = 0.0,
    @SerializedName("unbilledAmount") val unbilledAmount: Double = 0.0,
    @SerializedName("dueDate") val dueDate: String = "",
    @SerializedName("lastPaid") val lastPaid: String = "",
    @SerializedName("status") val status: String = "Unpaid"
) {
    fun formattedDueDate(): String = DesktopDateHelper.formatDisplayDate(dueDate)
}

data class DesktopBudget(
    @SerializedName("year") val year: Int = 0,
    @SerializedName("month") val month: String = "",
    @SerializedName("monthNumber") val monthNumber: Int = 0,
    @SerializedName("budget") val budget: Double = 0.0,
    @SerializedName("spend") val spend: Double = 0.0,
    @SerializedName("remainder") val remainder: Double = 0.0,
    @SerializedName("canSpendPerDay") val canSpendPerDay: Double = 0.0,
    @SerializedName("investment") val investment: Double = 0.0
)

data class DesktopGoal(
    @SerializedName("name") val name: String = "",
    @SerializedName("targetAmount") val targetAmount: Double = 0.0,
    @SerializedName("currentAmount") val currentAmount: Double = 0.0,
    @SerializedName("achievedPercent") val achievedPercent: Double = 0.0,
    @SerializedName("savingAllocationPercent") val savingAllocationPercent: Double = 0.0,
    @SerializedName("contributionJson") val contributionJson: String = "{}"
) {
    fun contributionSummary(): String {
        val raw = contributionJson.trim()
        if (raw.isBlank() || raw == "{}") {
            return if (savingAllocationPercent > 0) String.format(Locale.US, "Allocation: %.0f%%", savingAllocationPercent) else "Manual Tracking"
        }
        return try {
            val obj = JsonParser.parseString(raw).asJsonObject
            val parts = mutableListOf<String>()
            if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                obj.getAsJsonObject("accounts").entrySet().forEach { (k, v) ->
                    parts.add("$k: ${String.format(Locale.US, "%.0f%%", v.asDouble * 100)}")
                }
            }
            val mfKey = if (obj.has("mutual_funds")) "mutual_funds" else "mutualFunds"
            if (obj.has(mfKey) && obj.get(mfKey).isJsonArray) {
                obj.getAsJsonArray(mfKey).forEach { el ->
                    val r = el.asJsonObject
                    val v = r.get("value")?.asString ?: ""
                    val p = (r.get("percentage")?.asDouble ?: 0.0) * 100
                    parts.add("$v: ${String.format(Locale.US, "%.0f%%", p)}")
                }
            }
            if (parts.isEmpty()) "Manual Tracking" else parts.joinToString(", ")
        } catch (_: Exception) {
            "Manual Tracking"
        }
    }
}

data class DesktopInsurance(
    @SerializedName("policyNumber") val policyNumber: String = "",
    @SerializedName("subCategory") val subCategory: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("premiumAmount") val premiumAmount: Double = 0.0,
    @SerializedName("dueDate") val dueDate: String = "",
    @SerializedName("lastPaid") val lastPaid: String = "",
    @SerializedName("installmentsRemaining") val installmentsRemaining: String = "",
    @SerializedName("sumAssured") val sumAssured: Double = 0.0
) {
    fun formattedDueDate(): String = DesktopDateHelper.formatDisplayDate(dueDate)
    fun formattedLastPaid(): String = DesktopDateHelper.formatDisplayDate(lastPaid)
}

data class DesktopCategory(
    @SerializedName("name") val name: String = "",
    @SerializedName("subCategories") val subCategories: List<String> = emptyList()
)

data class DesktopMfTransaction(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("schemeName") val schemeName: String = "",
    @SerializedName("schemeId") val schemeId: String = "",
    @SerializedName("schemeCode") val schemeCode: String = "",
    @SerializedName("date") val date: String = "",
    @SerializedName("fundCategory") val fundCategory: String = "",
    @SerializedName("platform") val platform: String = "",
    @SerializedName("subCategory") val subCategory: String = "",
    @SerializedName("folioNumber") val folioNumber: String = "",
    @SerializedName("amount") val amount: Double = 0.0,
    @SerializedName("actualInvested") val actualInvested: Double = 0.0,
    @SerializedName("units") val units: Double = 0.0,
    @SerializedName("nav") val nav: Double = 0.0,
    @SerializedName("currentNav") val currentNav: Double = 0.0
) {
    fun formattedDate(): String = DesktopDateHelper.formatDisplayDate(date)
    fun isRedeem(): Boolean = units < 0
}

data class DesktopTransaction(
    @SerializedName("id") val id: Long = 0,
    @SerializedName("date") val date: String = "",
    @SerializedName("credit") val credit: Double = 0.0,
    @SerializedName("debit") val debit: Double = 0.0,
    @SerializedName("net") val net: Double = 0.0,
    @SerializedName("subCategory") val subCategory: String = "",
    @SerializedName("type") val type: String = "Expense",
    @SerializedName("loans") val loans: String = "",
    @SerializedName("account") val account: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("year") val year: Int = 0,
    @SerializedName("month") val month: Int = 0,
    @SerializedName("debitWithoutSign") val debitWithoutSign: Double = 0.0,
    @SerializedName("description") val description: String = "",
    @SerializedName("taggedCreditCard") val taggedCreditCard: String = ""
) {
    fun formattedDate(): String {
        val formatted = DesktopDateHelper.formatDisplayDate(date)
        if (month > 0 && formatted.contains("/")) {
            val parts = formatted.split("/")
            if (parts.size == 3) {
                val d = parts[0].trim().toIntOrNull()
                val m = parts[1].trim().toIntOrNull()
                val y = parts[2].trim().toIntOrNull()
                if (d == 5 && m == month && (year == 0 || y == year)) {
                    return String.format(Locale.US, "06/%02d/%04d", m, y)
                }
            }
        }
        return formatted
    }

    fun epochDay(): Long = DesktopDateHelper.epochDay(formattedDate())

    fun displaySource(): String = when {
        loans.isNotBlank() && taggedCreditCard.isNotBlank() -> "$loans ($taggedCreditCard)"
        loans.isNotBlank() -> loans
        account.isNotBlank() -> account
        else -> "General"
    }

    fun effectiveAmount(): Double = when {
        net != 0.0 -> net
        credit > 0 -> credit
        debit != 0.0 -> debit
        debitWithoutSign > 0 -> -debitWithoutSign
        else -> 0.0
    }

    fun isInCycle(cycleYear: Int, cycleMonth: Int): Boolean {
        if (year > 0 && month > 0) return year == cycleYear && month == cycleMonth
        val parts = formattedDate().split("/", "-")
        if (parts.size != 3) return false
        val d = parts[0].trim().toIntOrNull() ?: return false
        val m = parts[1].trim().toIntOrNull() ?: return false
        val y = parts[2].trim().toIntOrNull() ?: return false
        val effM = if (d < 6) (if (m == 1) 12 else m - 1) else m
        val effY = if (d < 6 && m == 1) y - 1 else y
        return effY == cycleYear && effM == cycleMonth
    }
}
