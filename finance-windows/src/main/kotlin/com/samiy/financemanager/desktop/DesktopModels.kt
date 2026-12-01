package com.samiy.financemanager.desktop

import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.SyncProtocol
import java.util.Locale
import kotlin.math.abs

object DesktopDateHelper {
    fun formatDisplayDate(dateStr: String?): String = FinanceCoreMath.formatDisplayDate(dateStr)

    fun epochDay(dateStr: String?): Long {
        val clean = formatDisplayDate(dateStr)
        val parsed = FinanceCoreMath.parseFlexibleDate(clean)
        if (parsed != null) {
            return parsed.year * 10000L + parsed.monthValue * 100L + parsed.dayOfMonth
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
        return FinanceCoreMath.creditCardDueAmount(cc.outstanding, creditCardPaymentBalance())
    }

    fun totalLoanDebt(): Double = loans.filter { it.isDebt }.sumOf { abs(it.outstanding) }

    fun totalReceivables(): Double = loans.filter { !it.isDebt && it.outstanding > 0 }.sumOf { it.outstanding }
    fun totalLedgers(): Double = loans.filter { !it.isDebt && it.outstanding < 0 }.sumOf { abs(it.outstanding) }
    fun totalHoldingsValue(): Double = holdings.sumOf { it.currentValue }
    fun totalHoldingsInvested(): Double = holdings.sumOf { it.investedValue }
    fun totalOneDayChange(): Double = holdings.sumOf { it.oneDayChange }
    fun totalSipMonthly(): Double = sips.sumOf { it.currentSip }
    fun totalAnnualInsurancePremiums(): Double = insurance.sumOf { it.premiumAmount }
    fun healthAndLifeInsuranceGoal(): DesktopGoal? =
        goals.firstOrNull { it.name.contains("health and life insurance", ignoreCase = true) }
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
    @SerializedName("platform") val platform: String = "",
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = ""
)

data class DesktopCreditCard(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("cardName") val cardName: String = "",
    @SerializedName("billedAmount") val billedAmount: Double = 0.0,
    @SerializedName("unbilledAmount") val unbilledAmount: Double = 0.0,
    @SerializedName("dueDate") val dueDate: String = "",
    @SerializedName("lastPaid") val lastPaid: String = "",
    @SerializedName("status") val status: String = "Unpaid",
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = ""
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
    @SerializedName("contributionJson") val contributionJson: String = "{}",
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = ""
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
    @SerializedName("birthDate") val birthDate: String = "",
    @SerializedName("subCategory") val subCategory: String = "",
    @SerializedName("category") val category: String = "",
    @SerializedName("premiumAmount") val premiumAmount: Double = 0.0,
    @SerializedName("dueDate") val dueDate: String = "",
    @SerializedName("lastPaid") val lastPaid: String = "",
    @SerializedName("lastDate") val lastDate: String = "",
    @SerializedName("installmentsRemaining") val installmentsRemaining: String = "",
    @SerializedName("sumAssured") val sumAssured: Double = 0.0,
    @SerializedName("notes") val notes: String = "",
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = ""
) {
    fun formattedDueDate(): String = DesktopDateHelper.formatDisplayDate(dueDate)
    fun formattedLastPaid(): String = DesktopDateHelper.formatDisplayDate(lastPaid)
    fun formattedLastDate(): String = DesktopDateHelper.formatDisplayDate(lastDate)

    fun isLicOrTataAia(): Boolean {
        val sub = subCategory.uppercase(Locale.ROOT)
        val cat = category.uppercase(Locale.ROOT)
        val n = notes.uppercase(Locale.ROOT)
        return sub.contains("LIC") || sub.contains("TATA") ||
            cat.contains("LIC") || cat.contains("TATA") ||
            n.contains("LIC") || n.contains("TATA")
    }

    fun isFullyPaidOrMatured(): Boolean {
        val rem = installmentsRemaining.trim()
        if (rem.isNotEmpty()) {
            val remNum = rem.toDoubleOrNull()
            if (remNum != null && remNum <= 0.0) return true
            if (rem.equals("0", true) || rem.equals("0.0", true) ||
                rem.equals("matured", true) || rem.equals("completed", true)
            ) return true
        }
        val n = notes.lowercase(Locale.ROOT)
        if (n.contains("fully paid") || n.contains("matured") ||
            n.contains("surrender pending") || n.contains("stopped")
        ) return true

        val matDate = FinanceCoreMath.parseFlexibleDate(formattedLastDate())
        val paidDate = FinanceCoreMath.parseFlexibleDate(formattedLastPaid())
        if (matDate != null && paidDate != null) {
            if (paidDate.year >= matDate.year) return true
            val dueLocal = FinanceCoreMath.parseFlexibleDate(formattedDueDate())
            if (dueLocal != null && !dueLocal.isBefore(matDate) && (!paidDate.isBefore(dueLocal) || !paidDate.isBefore(matDate))) {
                return true
            }
        }
        return false
    }

    fun daysRemaining(): Long? {
        val d = FinanceCoreMath.parseFlexibleDate(formattedDueDate()) ?: return null
        val today = FinanceCoreMath.currentIstDate()
        return java.time.temporal.ChronoUnit.DAYS.between(today, d)
    }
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
    @SerializedName("currentNav") val currentNav: Double = 0.0,
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = ""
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
    @SerializedName("taggedCreditCard") val taggedCreditCard: String = "",
    @SerializedName("isEffectingUnbilled") val isEffectingUnbilled: Boolean = true,
    @SerializedName("ccOffsetTarget") val ccOffsetTarget: String = "",
    @SerializedName("syncId") val syncId: String = "",
    @SerializedName("syncUpdatedAt") val syncUpdatedAt: String = "",
    @SerializedName("syncState") val syncState: String = SyncProtocol.SYNC_STATE_CLEAN
) {
    fun formattedDate(): String = FinanceCoreMath.correctCycleDate(date, year, month)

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

    fun isInCycle(cycleYear: Int, cycleMonth: Int): Boolean =
        FinanceCoreMath.isTransactionInCycle(year, month, formattedDate(), cycleYear, cycleMonth)

    companion object {
        val DESC_COMPARATOR: Comparator<DesktopTransaction> = Comparator { t1, t2 ->
            val dayCmp = t2.epochDay().compareTo(t1.epochDay())
            if (dayCmp != 0) return@Comparator dayCmp
            val l1 = t1.id < 0
            val l2 = t2.id < 0
            if (l1 != l2) return@Comparator if (l1) -1 else 1
            if (l1) {
                val tsCmp = t2.syncUpdatedAt.compareTo(t1.syncUpdatedAt)
                if (tsCmp != 0) return@Comparator tsCmp
                return@Comparator t1.id.compareTo(t2.id)
            }
            t2.id.compareTo(t1.id)
        }
    }
}
