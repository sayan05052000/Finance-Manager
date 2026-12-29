package com.samiy.financemanager.core

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/**
 * Shared domain contracts implemented by Android Java DTOs and Windows Kotlin models
 * so portfolio, goal, loan, and net-worth calculations run through one single engine.
 */
interface CoreAccountLike {
    val accountName: String
    val accountBalance: Double
}

interface CoreLoanLike {
    val loanName: String
    val loanOutstanding: Double
    val loanIsDebt: Boolean
}

interface CoreCreditCardLike {
    val cardBilledAmount: Double
    val cardUnbilledAmount: Double
}

interface CoreTransactionLike {
    val txId: Long
    val txAccount: String
    val txLoans: String
    val txRemainder: Double
    val txEffectiveAmount: Double
    val txEpochDay: Long
}

interface CoreHoldingLike {
    val holdingSchemeName: String
    val holdingSavingsType: String
    val holdingSavingsCategory: String
    val holdingUnits: Double
    val holdingInvestedValue: Double
    val holdingCurrentValue: Double
    val holdingOneDayChange: Double
    val holdingNavEpochDay: Long
    val holdingFormattedNavDate: String
}

interface CoreGoalLike {
    val goalName: String
    val goalTargetAmount: Double
    val goalCurrentAmount: Double
    val goalSavingAllocationPercent: Double
    val goalContributionJson: String
}

data class CoreSavingsTypeRollup(
    val name: String,
    val holdingsCount: Int,
    val currentValuation: Double,
    val investedValue: Double,
    val oneDayChange: Double,
    val oneDayChangePercent: Double
)

data class CorePortfolioRollup(
    val totalInvested: Double,
    val currentValuation: Double,
    val oneDayGain: Double,
    val oneDayGainPercent: Double,
    val totalReturns: Double,
    val totalReturnsRoi: Double,
    val afterTaxApprox: Double,
    val totalAssetsCount: Int,
    val totalUnits: Double,
    val latestNavDate: String,
    val savingsTypeBreakdown: List<CoreSavingsTypeRollup>
)

data class ParsedGoalMfRule(
    val column: String,
    val value: String,
    val percent: Double
)

data class ParsedGoalContribution(
    val accounts: Map<String, Double>,
    val mutualFunds: List<ParsedGoalMfRule>
) {
    val isEmpty: Boolean get() = accounts.isEmpty() && mutualFunds.isEmpty()
}

/**
 * Unified rollup & goal allocation calculator shared across Android and Windows.
 */
object FinanceCoreRollup {

    /**
     * Parses a goal allocation value into percentage points (0..100+):
     * - `"50%"` -> `50.0`, `"1%"` -> `1.0`
     * - `0.5` / `"0.5"` -> `50.0`, `1` / `1.0` -> `100.0`
     * - `50` / `"50"` -> `50.0`
     * - null/blank -> `defaultRatio * 100.0`
     */
    @JvmStatic
    fun parseAllocationPercent(el: JsonElement?, defaultRatio: Double = 0.0): Double {
        if (el == null || el is JsonNull) return defaultRatio * 100.0
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return defaultRatio * 100.0
        if (raw.endsWith("%")) {
            return raw.removeSuffix("%").replace(",", "").trim().toDoubleOrNull() ?: 0.0
        }
        val num = raw.replace(",", "").trim().toDoubleOrNull() ?: return 0.0
        return if (num in 0.0..1.0) num * 100.0 else num
    }

    /**
     * Leniently parses a goal's `contributionJson` into trimmed account and mutual-fund rules
     * (handles trailing commas, comments, double-encoded JSON, `%` strings, and key whitespace/casing).
     */
    @JvmStatic
    fun parseGoalContributions(contributionJson: String?): ParsedGoalContribution {
        val raw = contributionJson?.trim()?.removePrefix("\uFEFF").orEmpty()
        if (raw.isEmpty() || raw == "{}") return ParsedGoalContribution(emptyMap(), emptyList())
        val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return ParsedGoalContribution(emptyMap(), emptyList())

        val accMap = LinkedHashMap<String, Double>()
        val accObj = obj.entries.firstOrNull {
            val k = it.key.trim().lowercase(Locale.US)
            k == "accounts" || k == "account" || k == "bank_accounts"
        }?.value as? JsonObject
        accObj?.forEach { (k, v) ->
            val cleanKey = k.trim()
            if (cleanKey.isNotEmpty()) {
                accMap[cleanKey] = (accMap[cleanKey] ?: 0.0) + parseAllocationPercent(v, 0.0)
            }
        }

        val mfList = ArrayList<ParsedGoalMfRule>()
        val mfArr = obj.entries.firstOrNull {
            val k = it.key.trim().lowercase(Locale.US)
            k == "mutual_funds" || k == "mutualfunds" || k == "mutual funds" || k == "holdings"
        }?.value as? JsonArray
        mfArr?.forEach { el ->
            val rule = el as? JsonObject ?: return@forEach
            val valStr = FinanceCoreJson.str(rule, "value").trim()
            if (valStr.isNotEmpty()) {
                val col = FinanceCoreJson.str(rule, "column", "catgory").trim().ifEmpty { "catgory" }
                val pctEl = rule.entries.firstOrNull { it.key.trim().equals("percentage", ignoreCase = true) }?.value
                mfList.add(ParsedGoalMfRule(column = col, value = valStr, percent = parseAllocationPercent(pctEl, 1.0)))
            }
        }

        return ParsedGoalContribution(accMap, mfList)
    }

    @JvmStatic
    fun totalBankBalance(accounts: List<CoreAccountLike?>?): Double {
        if (accounts.isNullOrEmpty()) return 0.0
        var sum = 0.0
        for (a in accounts) {
            if (a != null) sum += a.accountBalance
        }
        return sum
    }

    @JvmStatic
    fun totalLoanDebt(loans: List<CoreLoanLike?>?): Double {
        if (loans.isNullOrEmpty()) return 0.0
        var sum = 0.0
        for (l in loans) {
            if (l != null && l.loanIsDebt) sum += abs(l.loanOutstanding)
        }
        return sum
    }

    @JvmStatic
    fun totalReceivables(loans: List<CoreLoanLike?>?): Double {
        if (loans.isNullOrEmpty()) return 0.0
        var sum = 0.0
        for (l in loans) {
            if (l != null && !l.loanIsDebt && l.loanOutstanding > 0) sum += l.loanOutstanding
        }
        return sum
    }

    @JvmStatic
    fun totalLedgers(loans: List<CoreLoanLike?>?): Double {
        if (loans.isNullOrEmpty()) return 0.0
        var sum = 0.0
        for (l in loans) {
            if (l != null && !l.loanIsDebt && l.loanOutstanding < 0) sum += abs(l.loanOutstanding)
        }
        return sum
    }

    @JvmStatic
    @JvmOverloads
    fun creditCardPaymentBalance(
        loans: List<CoreLoanLike?>?,
        fallbackReceivablePayment: Double = 0.0,
        transactions: List<CoreTransactionLike?>? = null,
        accounts: List<CoreAccountLike?>? = null
    ): Double {
        if (!loans.isNullOrEmpty()) {
            for (l in loans) {
                if (l != null && l.loanName.trim().equals("PAYMENT", ignoreCase = true)) {
                    if (abs(l.loanOutstanding) > 0.005) {
                        return abs(l.loanOutstanding)
                    }
                    break
                }
            }
        }
        if (!accounts.isNullOrEmpty()) {
            for (a in accounts) {
                if (a != null && a.accountName.trim().equals("PAYMENT", ignoreCase = true) && abs(a.accountBalance) > 0.005) {
                    return abs(a.accountBalance)
                }
            }
        }
        if (fallbackReceivablePayment > 0.005) {
            return fallbackReceivablePayment
        }
        return paymentBalanceFromTransactions(transactions)
    }

    /**
     * Reconstructs the unsynced/stale-sheet PAYMENT pool balance from PAYMENT-owned transactions
     * when Current Loan OutStanding returns 0. Uses the latest chronological anchor remainder plus
     * subsequent zero-remainder (unprocessed/local) net deltas, so legitimately settled (0) stays 0.
     */
    @JvmStatic
    fun paymentBalanceFromTransactions(transactions: List<CoreTransactionLike?>?): Double {
        if (transactions.isNullOrEmpty()) return 0.0
        val payTxs = ArrayList<CoreTransactionLike>()
        for (tx in transactions) {
            if (tx == null) continue
            val acc = tx.txAccount.trim()
            val ln = tx.txLoans.trim()
            val isPaymentLedger = (ln.equals("PAYMENT", ignoreCase = true) && acc.isEmpty()) ||
                acc.equals("PAYMENT", ignoreCase = true)
            if (isPaymentLedger) {
                payTxs.add(tx)
            }
        }
        if (payTxs.isEmpty()) return 0.0
        payTxs.sortWith(compareBy<CoreTransactionLike> { it.txEpochDay }.thenBy { it.txId })

        val latest = payTxs.last()
        if (abs(latest.txRemainder) > 0.005) {
            return abs(latest.txRemainder)
        }
        var anchorIdx = -1
        for (i in payTxs.lastIndex downTo 0) {
            if (abs(payTxs[i].txRemainder) > 0.005) {
                anchorIdx = i
                break
            }
        }
        var bal = if (anchorIdx >= 0) payTxs[anchorIdx].txRemainder else 0.0
        for (i in (anchorIdx + 1) until payTxs.size) {
            bal += payTxs[i].txEffectiveAmount
        }
        return max(0.0, bal)
    }

    @JvmStatic
    @JvmOverloads
    fun creditCardDueAmount(
        loans: List<CoreLoanLike?>?,
        fallbackReceivablePayment: Double = 0.0,
        transactions: List<CoreTransactionLike?>? = null,
        accounts: List<CoreAccountLike?>? = null
    ): Double {
        if (loans.isNullOrEmpty() && transactions.isNullOrEmpty()) return 0.0
        val paymentBal = creditCardPaymentBalance(loans, fallbackReceivablePayment, transactions, accounts)
        if (!loans.isNullOrEmpty()) {
            for (l in loans) {
                if (l != null && l.loanName.trim().equals("CREDIT CARD", ignoreCase = true)) {
                    return FinanceCoreMath.creditCardDueAmount(l.loanOutstanding, paymentBal)
                }
            }
        }
        return 0.0
    }

    /**
     * Credit card due equals total unbilled + billed obligations across tracked cards,
     * offset/covered by any advance balance in PAYMENT; falls back to the CREDIT CARD loan row
     * when card metadata is absent.
     */
    @JvmStatic
    @JvmOverloads
    fun creditCardDueAmount(
        creditCards: List<CoreCreditCardLike?>?,
        loans: List<CoreLoanLike?>?,
        fallbackReceivablePayment: Double = 0.0,
        transactions: List<CoreTransactionLike?>? = null,
        accounts: List<CoreAccountLike?>? = null
    ): Double {
        if (!creditCards.isNullOrEmpty()) {
            val paymentBal = creditCardPaymentBalance(loans, fallbackReceivablePayment, transactions, accounts)
            var grossDue = 0.0
            for (c in creditCards) {
                if (c != null) {
                    grossDue += max(0.0, c.cardBilledAmount) + max(0.0, c.cardUnbilledAmount)
                }
            }
            return max(0.0, grossDue - paymentBal)
        }
        return creditCardDueAmount(loans, fallbackReceivablePayment, transactions, accounts)
    }

    @JvmStatic
    fun estimatedNetWorth(bankBalance: Double, holdingsValuation: Double, loanDebt: Double): Double =
        (bankBalance + holdingsValuation) - loanDebt

    @JvmStatic
    fun summarizePortfolio(holdings: List<CoreHoldingLike?>?): CorePortfolioRollup {
        if (holdings.isNullOrEmpty()) {
            return CorePortfolioRollup(
                totalInvested = 0.0,
                currentValuation = 0.0,
                oneDayGain = 0.0,
                oneDayGainPercent = 0.0,
                totalReturns = 0.0,
                totalReturnsRoi = 0.0,
                afterTaxApprox = 0.0,
                totalAssetsCount = 0,
                totalUnits = 0.0,
                latestNavDate = "",
                savingsTypeBreakdown = emptyList()
            )
        }

        var totalInvested = 0.0
        var currentValuation = 0.0
        var oneDayGain = 0.0
        var totalUnits = 0.0
        var count = 0
        var maxNavEpoch = 0L
        var latestNavDate = ""

        val bySavingsType = LinkedHashMap<String, MutableList<CoreHoldingLike>>()

        for (h in holdings) {
            if (h == null) continue
            count++
            totalInvested += h.holdingInvestedValue
            currentValuation += h.holdingCurrentValue
            oneDayGain += h.holdingOneDayChange
            totalUnits += h.holdingUnits

            val ep = h.holdingNavEpochDay
            if (ep > maxNavEpoch) {
                maxNavEpoch = ep
                latestNavDate = h.holdingFormattedNavDate
            }

            val type = h.holdingSavingsType.trim().ifEmpty { "Other" }
            bySavingsType.getOrPut(type) { mutableListOf() }.add(h)
        }

        val oneDayGainPercent = if (currentValuation > 0) {
            (oneDayGain / (currentValuation - oneDayGain)) * 100.0
        } else 0.0
        val totalReturns = currentValuation - totalInvested
        val totalReturnsRoi = if (totalInvested > 0) (totalReturns / totalInvested) * 100.0 else 0.0
        val afterTaxApprox = max(0.0, totalReturns * 0.875)

        val breakdown = bySavingsType.map { (typeName, items) ->
            var sCurrent = 0.0
            var sInvested = 0.0
            var s1D = 0.0
            for (sh in items) {
                sCurrent += sh.holdingCurrentValue
                sInvested += sh.holdingInvestedValue
                s1D += sh.holdingOneDayChange
            }
            val pct = if (sCurrent > 0) (s1D / max(1.0, sCurrent - s1D)) * 100.0 else 0.0
            CoreSavingsTypeRollup(
                name = typeName,
                holdingsCount = items.size,
                currentValuation = sCurrent,
                investedValue = sInvested,
                oneDayChange = s1D,
                oneDayChangePercent = pct
            )
        }

        return CorePortfolioRollup(
            totalInvested = totalInvested,
            currentValuation = currentValuation,
            oneDayGain = oneDayGain,
            oneDayGainPercent = oneDayGainPercent,
            totalReturns = totalReturns,
            totalReturnsRoi = totalReturnsRoi,
            afterTaxApprox = afterTaxApprox,
            totalAssetsCount = count,
            totalUnits = totalUnits,
            latestNavDate = latestNavDate,
            savingsTypeBreakdown = breakdown
        )
    }

    @JvmStatic
    fun formatGoalContributionSummary(contributionJson: String?, savingAllocationPercent: Double): String {
        val raw = contributionJson?.trim().orEmpty()
        if (raw.isEmpty() || raw == "{}") {
            return if (savingAllocationPercent > 0) {
                String.format(Locale.US, "Allocation: %.0f%%", savingAllocationPercent)
            } else {
                "Manual Tracking"
            }
        }
        val parsed = parseGoalContributions(raw)
        if (parsed.isEmpty) {
            return if (FinanceCoreJson.parseObjectOrNull(raw) == null) "Linked Tracking" else "Manual Tracking"
        }
        val parts = mutableListOf<String>()
        parsed.accounts.forEach { (k, pct) ->
            parts.add("$k: ${String.format(Locale.US, "%.0f%%", pct)}")
        }
        parsed.mutualFunds.forEach { rule ->
            parts.add("${rule.value}: ${String.format(Locale.US, "%.0f%%", rule.percent)}")
        }
        return if (parts.isEmpty()) "Manual Tracking" else parts.joinToString(", ")
    }

    @JvmStatic
    fun calculateGoalBalance(
        goal: CoreGoalLike?,
        accounts: List<CoreAccountLike?>?,
        holdings: List<CoreHoldingLike?>?
    ): Double {
        if (goal == null) return 0.0
        val parsed = parseGoalContributions(goal.goalContributionJson)
        if (parsed.isEmpty) return goal.goalCurrentAmount

        var total = 0.0
        if (parsed.accounts.isNotEmpty() && !accounts.isNullOrEmpty()) {
            val balMap = HashMap<String, Double>()
            for (a in accounts) {
                if (a != null && a.accountName.isNotBlank()) {
                    balMap[a.accountName.trim().uppercase(Locale.US)] = a.accountBalance
                }
            }
            for ((accName, pct) in parsed.accounts) {
                val bal = balMap[accName.trim().uppercase(Locale.US)]
                if (bal != null) total += bal * (pct / 100.0)
            }
        }

        if (parsed.mutualFunds.isNotEmpty() && !holdings.isNullOrEmpty()) {
            for (rule in parsed.mutualFunds) {
                val valStr = rule.value.trim().lowercase(Locale.US)
                val ratio = rule.percent / 100.0
                for (h in holdings) {
                    if (h == null) continue
                    val match = h.holdingSavingsCategory.trim().equals(valStr, ignoreCase = true) ||
                        h.holdingSavingsType.trim().equals(valStr, ignoreCase = true) ||
                        h.holdingSchemeName.trim().equals(valStr, ignoreCase = true)
                    if (match) total += h.holdingCurrentValue * ratio
                }
            }
        }

        return round(total * 100.0) / 100.0
    }

    @JvmStatic
    fun getAccountAllocatedPercentage(
        accountName: String?,
        goals: List<CoreGoalLike?>?,
        excludeGoalName: String?
    ): Double {
        if (accountName == null || goals.isNullOrEmpty()) return 0.0
        val cleanName = accountName.trim().uppercase(Locale.US)
        val cleanExclude = excludeGoalName?.trim()?.takeIf { it.isNotEmpty() }
        var totalPct = 0.0
        for (g in goals) {
            if (g == null) continue
            if (cleanExclude != null && g.goalName.trim().equals(cleanExclude, ignoreCase = true)) {
                continue
            }
            val parsed = parseGoalContributions(g.goalContributionJson)
            for ((key, pct) in parsed.accounts) {
                if (key.trim().uppercase(Locale.US) == cleanName) {
                    totalPct += pct
                }
            }
        }
        return round(totalPct * 10.0) / 10.0
    }

    @JvmStatic
    fun getMutualFundAllocatedPercentage(
        mfType: String?,
        goals: List<CoreGoalLike?>?,
        excludeGoalName: String?
    ): Double {
        if (mfType == null || goals.isNullOrEmpty()) return 0.0
        val cleanType = mfType.trim().lowercase(Locale.US)
        val cleanExclude = excludeGoalName?.trim()?.takeIf { it.isNotEmpty() }
        var totalPct = 0.0
        for (g in goals) {
            if (g == null) continue
            if (cleanExclude != null && g.goalName.trim().equals(cleanExclude, ignoreCase = true)) {
                continue
            }
            val parsed = parseGoalContributions(g.goalContributionJson)
            for (rule in parsed.mutualFunds) {
                if (rule.value.trim().lowercase(Locale.US) == cleanType) {
                    totalPct += rule.percent
                }
            }
        }
        return round(totalPct * 10.0) / 10.0
    }

    @JvmStatic
    fun validateGoalAllocations(
        newGoal: CoreGoalLike?,
        existingGoals: List<CoreGoalLike?>?
    ): String? {
        if (newGoal == null) return null
        val parsed = parseGoalContributions(newGoal.goalContributionJson)
        if (parsed.isEmpty) return null
        for ((key, incomingPct) in parsed.accounts) {
            val existingPct = getAccountAllocatedPercentage(key, existingGoals, newGoal.goalName)
            if (existingPct + incomingPct > 100.0001) {
                return "Total allocation for bank account '$key' would be " +
                    String.format(Locale.US, "%.1f", existingPct + incomingPct) + "% (already " +
                    String.format(Locale.US, "%.1f", existingPct) + "% allocated across goals). Allocation must be <= 100%!"
            }
        }
        val incomingMfTotals = LinkedHashMap<String, Double>()
        parsed.mutualFunds.forEach { rule ->
            val k = rule.value.trim().lowercase(Locale.US)
            incomingMfTotals[k] = (incomingMfTotals[k] ?: 0.0) + rule.percent
        }
        for ((normKey, incomingPct) in incomingMfTotals) {
            val displayKey = parsed.mutualFunds.first { it.value.trim().lowercase(Locale.US) == normKey }.value
            val existingPct = getMutualFundAllocatedPercentage(displayKey, existingGoals, newGoal.goalName)
            if (existingPct + incomingPct > 100.0001) {
                return "Total allocation for mutual fund '$displayKey' would be " +
                    String.format(Locale.US, "%.1f", existingPct + incomingPct) + "% (already " +
                    String.format(Locale.US, "%.1f", existingPct) + "% allocated across goals). Allocation must be <= 100%!"
            }
        }
        return null
    }
}
