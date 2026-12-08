package com.samiy.financemanager.data

import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.FinanceCoreRollup
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.samiy.financemanager.data.model.BudgetItem
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.ExpenseTrackerItem
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.PortfolioSummary
import com.samiy.financemanager.data.model.SavingsTypeSummary
import com.samiy.financemanager.data.model.Transaction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object CalculationEngine {

    class HoldingContributionDetail {
        @JvmField var schemeName: String = ""
        @JvmField var currentValue: Double = 0.0
        @JvmField var contributedValue: Double = 0.0
    }

    class GoalContributionItem {
        @JvmField var sourceName: String = ""
        @JvmField var sourceType: String = ""
        @JvmField var sourceTotal: Double = 0.0
        @JvmField var allocationPercentage: Double = 0.0
        @JvmField var contributedAmount: Double = 0.0
        @JvmField var holdingDetails: MutableList<HoldingContributionDetail> = ArrayList()
    }

    @Volatile
    private var lastRecalculatedDayKey: String = ""

    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    @JvmStatic
    fun recalculate(db: FinanceDatabase?) {
        if (db == null) return

        val rollup = FinanceCoreRollup.summarizePortfolio(db.holdings)
        val ps = db.portfolioSummary ?: PortfolioSummary().also { db.portfolioSummary = it }
        ps.totalInvested = rollup.totalInvested
        ps.currentValuation = rollup.currentValuation
        ps.oneDayGain = rollup.oneDayGain
        ps.oneDayGainPercent = rollup.oneDayGainPercent
        ps.totalReturns = rollup.totalReturns
        ps.totalReturnsRoi = rollup.totalReturnsRoi
        ps.afterTaxApprox = rollup.afterTaxApprox
        ps.totalAssetsCount = rollup.totalAssetsCount
        ps.totalUnits = rollup.totalUnits
        ps.latestNavDate = rollup.latestNavDate
        ps.savingsTypeBreakdown = rollup.savingsTypeBreakdown.mapTo(ArrayList(rollup.savingsTypeBreakdown.size)) { r ->
            SavingsTypeSummary().apply {
                name = r.name
                holdingsCount = r.holdingsCount
                currentValuation = r.currentValuation
                investedValue = r.investedValue
                oneDayChange = r.oneDayChange
                oneDayChangePercent = r.oneDayChangePercent
            }
        }

        updateCurrentCycle(db)
    }

    @JvmStatic
    fun refreshCycleClockIfDateChanged(db: FinanceDatabase?): Boolean {
        if (db == null) return false
        val todayKey = FinanceCoreMath.currentIstDate().toString()
        if (todayKey != lastRecalculatedDayKey || db.currentCycle == null || db.currentCycle.daysLeft <= 0) {
            recalculate(db)
            return true
        }
        return false
    }

    @JvmStatic
    fun updateCurrentCycle(db: FinanceDatabase?) {
        if (db == null) return
        val cycle = db.currentCycle ?: CurrentCycle().also { db.currentCycle = it }

        val todayIst = FinanceCoreMath.currentIstDate()
        lastRecalculatedDayKey = todayIst.toString()

        val cycleStartDay = FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay)
        val (cYear, cMonth) = FinanceCoreMath.cycleForDate(todayIst, cycleStartDay)
        val pastMonth = if (cMonth == 1) 12 else cMonth - 1
        val pastYear = if (cMonth == 1) cYear - 1 else cYear

        val cycleMonthName = "${MONTH_NAMES[cMonth - 1]} $cYear"
        val daysLeft = maxOf(1, FinanceCoreMath.computeCycleDaysLeft(cYear, cMonth, todayIst, cycleStartDay))
        val (cycStartDate, cycEndDate) = FinanceCoreMath.cycleBounds(cYear, cMonth, cycleStartDay)

        cycle.cycleYear = cYear
        cycle.cycleMonthNumber = cMonth
        cycle.cycleMonth = cycleMonthName
        cycle.cycleName = "$cycleMonthName ★ (Active)"
        cycle.cycleStart = FinanceCoreMath.formatDisplayDate(cycStartDate.toString())
        cycle.cycleEnd = FinanceCoreMath.formatDisplayDate(cycEndDate.toString())
        cycle.daysLeft = daysLeft

        var budgetAmount = 0.0
        val budgetList = db.budget
        if (!budgetList.isNullOrEmpty()) {
            for (b in budgetList) {
                if (b.year == cYear && b.monthNumber == cMonth && b.budget > 0) {
                    budgetAmount = b.budget
                    break
                }
            }
        } else if (cycle.budget > 0) {
            budgetAmount = cycle.budget
        }
        cycle.budget = budgetAmount

        // Single-pass scan over db.transactions for both active cycle & previous cycle
        var totalSpend = 0.0
        var interestOccurredAccounts = 0.0
        val subCatSpend = HashMap<String, Double>()
        val pastSubCatSpend = HashMap<String, Double>()

        val txList = db.transactions
        val hasTxList = !txList.isNullOrEmpty()
        if (txList != null) {
            for (t in txList) {
                if (t.isInCycle(cYear, cMonth, cycleStartDay)) {
                    if (t.isExpense) {
                        val contribution = t.expenseContribution
                        totalSpend += contribution
                        val sc = t.subCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "Other"
                        subCatSpend[sc] = (subCatSpend[sc] ?: 0.0) + contribution
                    }
                    val subCatLower = t.subCategory?.trim()?.lowercase(Locale.ROOT).orEmpty()
                    val catLower = t.category?.trim()?.lowercase(Locale.ROOT).orEmpty()
                    if (subCatLower.contains("interest") || catLower.contains("interest")) {
                        val acc = t.account?.trim().orEmpty()
                        val ln = t.loans?.trim().orEmpty()
                        val hasAccount = acc.isNotEmpty() && !acc.equals("none", ignoreCase = true) && acc != "-"
                        val hasLoan = ln.isNotEmpty() && !ln.equals("none", ignoreCase = true) && ln != "-"
                        if (hasAccount && !hasLoan) {
                            val amt = when {
                                t.credit > 0 -> t.credit
                                t.net > 0 -> t.net
                                t.debit > 0 -> t.debit
                                else -> 0.0
                            }
                            interestOccurredAccounts += amt
                        }
                    }
                } else if (t.isInCycle(pastYear, pastMonth, cycleStartDay) && t.isExpense) {
                    val contribution = t.expenseContribution
                    val sc = t.subCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "Other"
                    pastSubCatSpend[sc] = (pastSubCatSpend[sc] ?: 0.0) + contribution
                }
            }
        }

        cycle.totalSpend = round2(totalSpend)

        cycle.remainder = round2(cycle.budget - cycle.totalSpend)
        cycle.canSpendPerDay = if (daysLeft > 0) round2(cycle.remainder / daysLeft) else 0.0
        cycle.totalReceivables = db.totalReceivables

        if (interestOccurredAccounts > 0 || cycle.interestThisCycle == 0.0) {
            cycle.interestThisCycle = round2(interestOccurredAccounts)
        }

        if (db.expenseTracker == null) {
            db.expenseTracker = ArrayList()
        }

        val subCatSpendLower = HashMap<String, Double>(subCatSpend.size)
        for ((k, v) in subCatSpend) {
            subCatSpendLower[k.trim().lowercase(Locale.ROOT)] = v
        }

        val trackedSubCats = HashSet<String>()
        for (item in db.expenseTracker) {
            val scName = item.subCategory ?: continue
            val lowerKey = scName.trim().lowercase(Locale.ROOT)
            trackedSubCats.add(lowerKey)
            item.currentMonthCost = when {
                subCatSpendLower.containsKey(lowerKey) -> subCatSpendLower[lowerKey] ?: 0.0
                hasTxList -> 0.0
                else -> item.currentMonthCost
            }
            if (pastSubCatSpend.containsKey(scName) && item.previousMonthCost == 0.0) {
                item.previousMonthCost = pastSubCatSpend[scName] ?: 0.0
            }
            item.deviation = abs(item.currentMonthCost - item.previousMonthCost)
        }

        for ((sc, curr) in subCatSpend) {
            val lower = sc.trim().lowercase(Locale.ROOT)
            if (!trackedSubCats.contains(lower)) {
                val expenseType = when {
                    lower.contains("mutual fund") || lower.contains("saving") -> "Fixed Savings"
                    lower.contains("family") -> "Fixed Family Expense"
                    else -> "Variable Expense"
                }
                val prev = pastSubCatSpend[sc] ?: 0.0
                db.expenseTracker.add(ExpenseTrackerItem(expenseType, sc, curr, prev, curr))
                trackedSubCats.add(lower)
            }
        }

        if (db.goals == null) {
            db.goals = ArrayList()
        } else {
            for (g in db.goals) {
                if (g == null) continue
                val rule = g.contributionJson?.trim().orEmpty()
                if (rule.isNotEmpty() && rule != "{}") {
                    g.currentAmount = calculateGoalBalance(g, db)
                }
                g.achievedPercent = if (g.targetAmount > 0) {
                    round((g.currentAmount / g.targetAmount) * 1000.0) / 10.0
                } else 0.0
            }
        }

        if (db.insurance == null) {
            db.insurance = ArrayList()
        }

        if (subCatSpend.isNotEmpty()) {
            val scList = subCatSpend.entries.mapTo(ArrayList(subCatSpend.size)) { (key, value) ->
                val pct = if (cycle.totalSpend > 0) (value / cycle.totalSpend) * 100.0 else 0.0
                CurrentCycle.SubCategorySpend(key, round2(value), round(pct * 10.0) / 10.0)
            }
            scList.sortByDescending { it.amount }
            cycle.subCategories = scList
        }
    }

    @JvmStatic
    fun calculateGoalBalance(g: GoalItem?, db: FinanceDatabase?): Double {
        if (db == null || g == null) return 0.0
        return FinanceCoreRollup.calculateGoalBalance(g, db.accounts, db.holdings)
    }

    @JvmStatic
    fun getGoalContributionBreakdown(g: GoalItem?, db: FinanceDatabase?): List<GoalContributionItem> {
        val items = ArrayList<GoalContributionItem>()
        if (g == null) return items

        val rawJson = g.contributionJson?.trim().orEmpty()
        if (rawJson.isEmpty() || rawJson == "{}") {
            if (g.currentAmount > 0) {
                items.add(manualContributionItem(g.currentAmount))
            }
            return items
        }

        try {
            val obj = FinanceCoreJson.parseObjectOrNull(rawJson) ?: return items
            val accs = FinanceCoreJson.obj(obj, "accounts")
            if (accs != null && db?.accounts != null) {
                val accBalances = HashMap<String, Double>(db.accounts.size)
                for (a in db.accounts) {
                    a?.name?.let { accBalances[it.trim().uppercase(Locale.US)] = a.currentBalance }
                }
                for ((accName, pctEl) in accs) {
                    val pct = (pctEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 1.0
                    val balanceVal = accBalances[accName.trim().uppercase(Locale.US)] ?: 0.0
                    val pctPoints = if (pct <= 1.0) pct * 100.0 else pct
                    val contributed = balanceVal * (pctPoints / 100.0)
                    items.add(GoalContributionItem().apply {
                        sourceName = accName
                        sourceType = "Bank Account"
                        sourceTotal = balanceVal
                        allocationPercentage = pctPoints
                        contributedAmount = round2(contributed)
                    })
                }
            }

            val mfs = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds")
            if (mfs != null && db?.holdings != null) {
                for (elem in mfs) {
                    val rule = elem as? JsonObject ?: continue
                    val rawValue = FinanceCoreJson.str(rule, "value", "Mutual Fund").trim().ifEmpty { "Mutual Fund" }
                    val valLower = rawValue.lowercase(Locale.US)
                    val colName = FinanceCoreJson.str(rule, "column", "Type").trim().ifEmpty { "Type" }
                    val pct = FinanceCoreJson.num(rule, "percentage", 1.0)
                    val pctPoints = if (pct <= 1.0) pct * 100.0 else pct

                    val item = GoalContributionItem().apply {
                        sourceName = rawValue
                        sourceType = "Mutual Fund ($colName)"
                        allocationPercentage = pctPoints
                    }

                    var categoryTotal = 0.0
                    for (h in db.holdings) {
                        if (h == null) continue
                        val match = (h.savingsCategory?.trim()?.equals(valLower, ignoreCase = true) == true) ||
                            (h.savingsType?.trim()?.equals(valLower, ignoreCase = true) == true) ||
                            (h.schemeName?.trim()?.equals(valLower, ignoreCase = true) == true)
                        if (match) {
                            categoryTotal += h.currentValue
                            item.holdingDetails.add(HoldingContributionDetail().apply {
                                schemeName = h.schemeName?.trim()?.takeIf { it.isNotEmpty() } ?: "Fund Holding"
                                currentValue = h.currentValue
                                contributedValue = round2(h.currentValue * (pctPoints / 100.0))
                            })
                        }
                    }

                    item.sourceTotal = categoryTotal
                    item.contributedAmount = round2(categoryTotal * (pctPoints / 100.0))
                    items.add(item)
                }
            }

            if (items.isEmpty() && g.currentAmount > 0) {
                items.add(manualContributionItem(g.currentAmount))
            }
        } catch (_: Exception) {
        }

        return items
    }

    @JvmStatic
    fun getAccountAllocatedPercentage(accountName: String?, goals: List<GoalItem>?, excludeGoalName: String?): Double =
        FinanceCoreRollup.getAccountAllocatedPercentage(accountName, goals, excludeGoalName)

    @JvmStatic
    fun getMutualFundAllocatedPercentage(mfType: String?, goals: List<GoalItem>?, excludeGoalName: String?): Double =
        FinanceCoreRollup.getMutualFundAllocatedPercentage(mfType, goals, excludeGoalName)

    @JvmStatic
    fun validateGoalAllocations(newGoal: GoalItem?, existingGoals: List<GoalItem>?): String? =
        FinanceCoreRollup.validateGoalAllocations(newGoal, existingGoals)

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    private fun manualContributionItem(currentAmount: Double) = GoalContributionItem().apply {
        sourceName = "Initial / Manual Savings"
        sourceType = "Manual Tracking"
        sourceTotal = currentAmount
        allocationPercentage = 100.0
        contributedAmount = currentAmount
    }
}
