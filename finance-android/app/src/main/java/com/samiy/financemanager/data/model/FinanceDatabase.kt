package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.FinanceCoreRollup
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import java.io.Serializable as JavaSerializable

@Serializable
class FinanceDatabase : JavaSerializable {
    @JvmField
    @SerialName("currentCycle")
    @SerializedName("currentCycle")
    var currentCycle: CurrentCycle = CurrentCycle()

    @JvmField
    @SerialName("portfolioSummary")
    @SerializedName("portfolioSummary")
    var portfolioSummary: PortfolioSummary = PortfolioSummary()

    @JvmField
    @SerialName("accounts")
    @SerializedName("accounts")
    var accounts: MutableList<Account> = ArrayList()

    @JvmField
    @SerialName("loans")
    @SerializedName("loans")
    var loans: MutableList<Loan> = ArrayList()

    @JvmField
    @SerialName("holdings")
    @SerializedName("holdings")
    var holdings: MutableList<Holding> = ArrayList()

    @JvmField
    @SerialName("transactions")
    @SerializedName("transactions")
    var transactions: MutableList<Transaction> = ArrayList()

    @JvmField
    @SerialName("mutualFundTransactions")
    @SerializedName("mutualFundTransactions")
    var mutualFundTransactions: MutableList<MutualFundTransaction> = ArrayList()

    @JvmField
    @SerialName("categories")
    @SerializedName("categories")
    var categories: MutableList<CategoryItem> = ArrayList()

    @JvmField
    @SerialName("budget")
    @SerializedName("budget")
    var budget: MutableList<BudgetItem> = ArrayList()

    @JvmField
    @SerialName("sips")
    @SerializedName("sips")
    var sips: MutableList<SipItem> = ArrayList()

    @JvmField
    @SerialName("expenseTracker")
    @SerializedName("expenseTracker")
    var expenseTracker: MutableList<ExpenseTrackerItem> = ArrayList()

    @JvmField
    @SerialName("goals")
    @SerializedName("goals")
    var goals: MutableList<GoalItem> = ArrayList()

    @JvmField
    @SerialName("insurance")
    @SerializedName("insurance")
    var insurance: MutableList<InsurancePolicy> = ArrayList()

    @JvmField
    @SerialName("creditCards")
    @SerializedName("creditCards")
    var creditCards: MutableList<CreditCard> = ArrayList()

    val totalBankBalance: Double
        get() = FinanceCoreRollup.totalBankBalance(accounts)

    val totalCreditCardBilledAmount: Double
        get() = creditCards?.sumOf { if (it != null && it.billedAmount > 0) it.billedAmount else 0.0 } ?: 0.0

    val totalCreditCardUnbilledAmount: Double
        get() = creditCards?.sumOf { if (it != null && it.unbilledAmount > 0) it.unbilledAmount else 0.0 } ?: 0.0

    val totalLoanDebt: Double
        get() = FinanceCoreRollup.totalLoanDebt(loans)

    val totalReceivables: Double
        get() = FinanceCoreRollup.totalReceivables(loans)

    val totalLedgers: Double
        get() = FinanceCoreRollup.totalLedgers(loans)

    val creditCardDueAmount: Double
        get() = FinanceCoreRollup.creditCardDueAmount(creditCards, loans, fallbackPaymentReceivable, transactions, accounts)

    val creditCardPaymentBalance: Double
        get() = FinanceCoreRollup.creditCardPaymentBalance(loans, fallbackPaymentReceivable, transactions, accounts)

    private val fallbackPaymentReceivable: Double
        get() {
            val recs = currentCycle?.receivables ?: return 0.0
            for (r in recs) {
                if (r != null && "PAYMENT".equals(r.source?.trim(), ignoreCase = true)) {
                    return r.amount
                }
            }
            return 0.0
        }

    val estimatedNetWorth: Double
        get() {
            val holdingsVal = portfolioSummary?.currentValuation ?: 0.0
            return FinanceCoreRollup.estimatedNetWorth(totalBankBalance, holdingsVal, totalLoanDebt)
        }

    val categoryNames: List<String>
        get() {
            val names = ArrayList<String>()
            categories?.forEach { c ->
                val trimmed = c?.name?.trim().orEmpty()
                if (trimmed.isNotEmpty()) names.add(trimmed)
            }
            return names
        }

    val allSubCategories: List<String>
        get() {
            val list = ArrayList<String>()
            val seen = HashSet<String>()
            categories?.forEach { c ->
                c?.subCategories?.forEach { sc ->
                    val trimmed = sc?.trim().orEmpty()
                    if (trimmed.isNotEmpty() && seen.add(trimmed)) {
                        list.add(trimmed)
                    }
                }
            }
            if (list.isEmpty()) {
                list.addAll(DEFAULT_SUB_CATEGORIES)
            }
            return list
        }

    val totalAnnualInsurancePremiums: Double
        get() = insurance?.sumOf { it?.premiumAmount ?: 0.0 } ?: 0.0

    val healthAndLifeInsuranceGoal: GoalItem?
        get() = goals?.firstOrNull {
            it?.name?.lowercase(Locale.ROOT)?.contains("health and life insurance") == true
        }

    companion object {
        private val DEFAULT_SUB_CATEGORIES = listOf(
            "Mutual Fund", "Credit Mutual Fund", "Family Mutual Fund", "Emergency Mutual Fund",
            "Kuvera Surplus(Family)", "Transit", "Food", "Electricity", "Water bill", "Groceries",
            "Mobile Bill", "Shopping", "House Rent", "CashBack", "Refund", "Salary", "Interest",
            "Credit Card", "Family Contribution ( Baba )", "Family Contribution ( Maa )",
            "Escess Spending From Past Month", "Health Insurance", "Term Insurance"
        )
    }
}
