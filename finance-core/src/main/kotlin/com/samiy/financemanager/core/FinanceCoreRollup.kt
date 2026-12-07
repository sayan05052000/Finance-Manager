package com.samiy.financemanager.core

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

/**
 * Unified rollup & goal allocation calculator shared across Android and Windows.
 */
object FinanceCoreRollup {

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
        return try {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return "Linked Tracking"
            val parts = mutableListOf<String>()
            FinanceCoreJson.obj(obj, "accounts")?.let { accs ->
                for ((k, v) in accs) {
                    val pct = (v as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 0.0
                    parts.add("$k: ${String.format(Locale.US, "%.0f%%", pct * 100.0)}")
                }
            }
            val mfArr = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds")
            if (mfArr != null) {
                for (el in mfArr) {
                    val r = el as? JsonObject ?: continue
                    val v = FinanceCoreJson.str(r, "value")
                    val p = FinanceCoreJson.num(r, "percentage", 0.0) * 100.0
                    parts.add("$v: ${String.format(Locale.US, "%.0f%%", p)}")
                }
            }
            if (parts.isEmpty()) "Manual Tracking" else parts.joinToString(", ")
        } catch (_: Exception) {
            "Linked Tracking"
        }
    }

    @JvmStatic
    fun calculateGoalBalance(
        goal: CoreGoalLike?,
        accounts: List<CoreAccountLike?>?,
        holdings: List<CoreHoldingLike?>?
    ): Double {
        if (goal == null) return 0.0
        val raw = goal.goalContributionJson.trim()
        if (raw.isEmpty() || raw == "{}") return goal.goalCurrentAmount

        return try {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return goal.goalCurrentAmount
            var total = 0.0

            val accs = FinanceCoreJson.obj(obj, "accounts")
            if (accs != null && !accounts.isNullOrEmpty()) {
                val balMap = HashMap<String, Double>()
                for (a in accounts) {
                    if (a != null && a.accountName.isNotBlank()) {
                        balMap[a.accountName.trim().uppercase(Locale.US)] = a.accountBalance
                    }
                }
                for ((accName, pctEl) in accs) {
                    val pct = (pctEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 1.0
                    val bal = balMap[accName.trim().uppercase(Locale.US)]
                    if (bal != null) total += bal * pct
                }
            }

            val mfArr = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds")
            if (mfArr != null && !holdings.isNullOrEmpty()) {
                for (elem in mfArr) {
                    val rule = elem as? JsonObject ?: continue
                    val valStr = FinanceCoreJson.str(rule, "value").trim().lowercase(Locale.US)
                    val pct = FinanceCoreJson.num(rule, "percentage", 1.0)
                    for (h in holdings) {
                        if (h == null) continue
                        val match = h.holdingSavingsCategory.trim().equals(valStr, ignoreCase = true) ||
                            h.holdingSavingsType.trim().equals(valStr, ignoreCase = true) ||
                            h.holdingSchemeName.trim().equals(valStr, ignoreCase = true)
                        if (match) total += h.holdingCurrentValue * pct
                    }
                }
            }

            round(total * 100.0) / 100.0
        } catch (_: Exception) {
            goal.goalCurrentAmount
        }
    }

    @JvmStatic
    fun getAccountAllocatedPercentage(
        accountName: String?,
        goals: List<CoreGoalLike?>?,
        excludeGoalName: String?
    ): Double {
        if (accountName == null || goals.isNullOrEmpty()) return 0.0
        val cleanName = accountName.trim().uppercase(Locale.US)
        var totalPct = 0.0
        for (g in goals) {
            if (g == null) continue
            val raw = g.goalContributionJson.trim()
            if (raw.isEmpty()) continue
            if (excludeGoalName != null && g.goalName.trim().equals(excludeGoalName.trim(), ignoreCase = true)) {
                continue
            }
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val accs = FinanceCoreJson.obj(obj, "accounts") ?: continue
            for ((key, valEl) in accs) {
                if (key.trim().uppercase(Locale.US) == cleanName) {
                    val pct = (valEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 0.0
                    totalPct += if (pct <= 1.0) pct * 100.0 else pct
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
        var totalPct = 0.0
        for (g in goals) {
            if (g == null) continue
            val raw = g.goalContributionJson.trim()
            if (raw.isEmpty()) continue
            if (excludeGoalName != null && g.goalName.trim().equals(excludeGoalName.trim(), ignoreCase = true)) {
                continue
            }
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val mfArr = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds") ?: continue
            for (el in mfArr) {
                val rule = el as? JsonObject ?: continue
                val v = FinanceCoreJson.str(rule, "value").trim().lowercase(Locale.US)
                if (v == cleanType) {
                    val pct = FinanceCoreJson.num(rule, "percentage", 1.0)
                    totalPct += if (pct <= 1.0) pct * 100.0 else pct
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
        val raw = newGoal.goalContributionJson.trim()
        if (raw.isEmpty()) return null
        return try {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return null
            FinanceCoreJson.obj(obj, "accounts")?.let { accs ->
                for ((key, valEl) in accs) {
                    var incomingPct = (valEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 0.0
                    if (incomingPct <= 1.0) incomingPct *= 100.0
                    val existingPct = getAccountAllocatedPercentage(key, existingGoals, newGoal.goalName)
                    if (existingPct + incomingPct > 100.0001) {
                        return "Total allocation for bank account '$key' would be " +
                            String.format(Locale.US, "%.1f", existingPct + incomingPct) + "% (already " +
                            String.format(Locale.US, "%.1f", existingPct) + "% allocated across goals). Allocation must be <= 100%!"
                    }
                }
            }
            val mfArr = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds")
            if (mfArr != null) {
                for (el in mfArr) {
                    val rule = el as? JsonObject ?: continue
                    val v = FinanceCoreJson.str(rule, "value").trim()
                    var incomingPct = FinanceCoreJson.num(rule, "percentage", 100.0)
                    if (incomingPct <= 1.0) incomingPct *= 100.0
                    val existingPct = getMutualFundAllocatedPercentage(v, existingGoals, newGoal.goalName)
                    if (existingPct + incomingPct > 100.0001) {
                        return "Total allocation for mutual fund '$v' would be " +
                            String.format(Locale.US, "%.1f", existingPct + incomingPct) + "% (already " +
                            String.format(Locale.US, "%.1f", existingPct) + "% allocated across goals). Allocation must be <= 100%!"
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
