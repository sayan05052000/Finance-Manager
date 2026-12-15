package com.samiy.financemanager.core

import java.time.LocalDate

enum class OfflineChatIntentKind {
    TRANSACTION_DRAFT,
    ACTION_CONFIRM,
    ANSWER,
    CLARIFICATION
}

enum class OfflineSourceKind {
    ACCOUNT,
    CREDIT_CARD,
    LOAN
}

data class OfflineSourceOption(
    val label: String,
    val account: String = "",
    val loan: String = "",
    val taggedCard: String = "",
    val kind: OfflineSourceKind
)

data class OfflineChatTxSummary(
    val formattedDate: String,
    val cycleYear: Int,
    val cycleMonth: Int,
    val type: String,
    val subCategory: String,
    val description: String,
    val effectiveAmount: Double,
    val account: String = "",
    val loans: String = "",
    val taggedCreditCard: String = "",
    val id: Long = 0L,
    val syncId: String = ""
)

data class OfflineChatSipSummary(
    val fundName: String,
    val role: String = "Core",
    val currentSip: Double = 0.0,
    val currentMonth: String = "",
    val currentStatus: String = "Not Paid",
    val nextSip: Double = 0.0,
    val nextMonth: String = "",
    val nextStatus: String = "Not Paid",
    val bankAccount: String = "",
    val platform: String = "Groww"
)

data class OfflineChatGoalSummary(
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val resolvedCurrent: Double = currentAmount,
    val achievedPercent: Double = 0.0,
    val contributionJson: String = ""
)

data class OfflineChatPolicySummary(
    val policyNumber: String,
    val subCategory: String = "",
    val category: String = "",
    val premiumAmount: Double = 0.0,
    val sumAssured: Double = 0.0,
    val formattedDueDate: String = "",
    val dueDate: String = "",
    val lastPaid: String = "",
    val installmentsRemaining: String = "",
    val daysRemaining: Long? = null,
    val isMatured: Boolean = false
)

data class OfflineChatHoldingSummary(
    val schemeName: String,
    val schemeCode: String = "",
    val schemeId: String = "",
    val units: Double = 0.0,
    val investedValue: Double = 0.0,
    val currentValue: Double = 0.0,
    val returns: Double = 0.0,
    val absReturn: Double = 0.0,
    val oneDayChange: Double = 0.0
)

data class OfflineChatContext(
    val accountNames: List<String> = emptyList(),
    val loanNames: List<String> = emptyList(),
    val creditCardNames: List<String> = emptyList(),
    val subCategories: List<String> = emptyList(),
    val categoryGroups: Map<String, List<String>> = emptyMap(),
    val historicalNotesToSubCat: Map<String, String> = emptyMap(),
    val cycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY,
    val referenceDate: LocalDate = FinanceCoreMath.currentIstDate(),
    val privacyMasked: Boolean = false,
    val sheetSyncEnabled: Boolean = true,
    val holdingsEnabled: Boolean = false,
    val allowVitalTableManagement: Boolean = false,
    val estimatedNetWorth: Double = 0.0,
    val totalBankBalance: Double = 0.0,
    val creditCardDueAmount: Double = 0.0,
    val totalLoanDebt: Double = 0.0,
    val totalHoldingsInvested: Double = 0.0,
    val totalHoldingsCurrent: Double = 0.0,
    val totalHoldingsReturns: Double = 0.0,
    val totalHoldingsOneDayChange: Double = 0.0,
    val totalSipMonthly: Double = 0.0,
    val cycleLabel: String = "",
    val cycleYear: Int = referenceDate.year,
    val cycleMonthNumber: Int = referenceDate.monthValue,
    val cycleBudget: Double = 0.0,
    val cycleSpend: Double = 0.0,
    val cycleRemainder: Double = 0.0,
    val canSpendPerDay: Double = 0.0,
    val daysLeft: Int = 0,
    val accountBalances: Map<String, Double> = emptyMap(),
    val loanBalances: Map<String, Double> = emptyMap(),
    val cardDues: Map<String, Pair<Double, Double>> = emptyMap(),
    val currentCycleTransactions: List<OfflineChatTxSummary> = emptyList(),
    val recentTransactions: List<OfflineChatTxSummary> = emptyList(),
    val expenseTracker: Map<String, Double> = emptyMap(),
    val sips: List<OfflineChatSipSummary> = emptyList(),
    val goals: List<OfflineChatGoalSummary> = emptyList(),
    val policies: List<OfflineChatPolicySummary> = emptyList(),
    val holdings: List<OfflineChatHoldingSummary> = emptyList()
)

data class OfflineChatDraft(
    val date: String,
    val year: Int,
    val month: Int,
    val type: String,
    val subCategory: String,
    val description: String,
    val amount: Double,
    val credit: Double,
    val debitWithoutSign: Double,
    val debit: Double,
    val net: Double,
    val account: String = "",
    val loans: String = "",
    val taggedCreditCard: String = "",
    val isEffectingUnbilled: Boolean = true,
    val destinationAccount: String = "",
    val destinationLoans: String = "",
    val destinationTaggedCreditCard: String = "",
    val destinationIsEffectingUnbilled: Boolean = true
) {
    val hasSource: Boolean
        get() = account.isNotBlank() || loans.isNotBlank()

    val hasDestination: Boolean
        get() = destinationAccount.isNotBlank() || destinationLoans.isNotBlank()

    val sourceDisplay: String
        get() = when {
            loans.isNotBlank() && taggedCreditCard.isNotBlank() -> "$loans ($taggedCreditCard)"
            loans.isNotBlank() -> loans
            account.isNotBlank() -> account
            else -> "Not selected"
        }

    val destinationDisplay: String
        get() = when {
            destinationLoans.isNotBlank() && destinationTaggedCreditCard.isNotBlank() ->
                "$destinationLoans ($destinationTaggedCreditCard)"
            destinationLoans.isNotBlank() -> destinationLoans
            destinationAccount.isNotBlank() -> destinationAccount
            else -> ""
        }
}

sealed interface OfflineChatAction {
    val title: String
    val subtitle: String
    val badge: String
    val isDestructive: Boolean get() = false

    data class DeleteTransaction(
        val txId: Long,
        val txSyncId: String,
        val summaryLabel: String,
        val formattedDate: String,
        val amount: Double,
        override val title: String = "Delete Transaction",
        override val subtitle: String,
        override val badge: String = "DELETE TX"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class UpdateSipStatus(
        val fundName: String,
        val whichMonth: String = "current",
        val status: String,
        val amount: Double,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "SIP STATUS"
    ) : OfflineChatAction

    data class AdvanceSipCycle(
        val fundName: String,
        val amount: Double,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "ADVANCE SIP"
    ) : OfflineChatAction

    data class AddSip(
        val fundName: String,
        val role: String = "Core",
        val monthlyAmount: Double,
        val bankAccount: String = "",
        val platform: String = "Groww",
        override val title: String,
        override val subtitle: String,
        override val badge: String = "NEW SIP"
    ) : OfflineChatAction

    data class DeleteSip(
        val fundName: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "DELETE SIP"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class MarkCardPaid(
        val cardName: String,
        val billedAmount: Double,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "CARD PAID"
    ) : OfflineChatAction

    data class MarkCardBilled(
        val cardName: String,
        val unbilledAmount: Double,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "CARD BILL"
    ) : OfflineChatAction

    data class SaveCreditCard(
        val cardName: String,
        val billedAmount: Double,
        val unbilledAmount: Double = 0.0,
        val dueDate: String = "",
        val isEdit: Boolean = false,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "CREDIT CARD"
    ) : OfflineChatAction

    data class SaveGoal(
        val oldName: String? = null,
        val name: String,
        val targetAmount: Double,
        val currentAmount: Double,
        val contributionJson: String = "",
        override val title: String,
        override val subtitle: String,
        override val badge: String = "GOAL"
    ) : OfflineChatAction

    data class DeleteGoal(
        val goalName: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "DELETE GOAL"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class MarkPolicyPaid(
        val policyNumber: String,
        val policyTitle: String,
        val premiumAmount: Double,
        val nextDueDate: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "INSURANCE"
    ) : OfflineChatAction

    data class AddPolicy(
        val policyNumber: String,
        val subCategory: String,
        val category: String = "Insurance",
        val premiumAmount: Double,
        val sumAssured: Double = 0.0,
        val dueDate: String = "",
        override val title: String,
        override val subtitle: String,
        override val badge: String = "NEW POLICY"
    ) : OfflineChatAction

    data class AddCategory(
        val categoryName: String,
        val subCategory: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "CATEGORY"
    ) : OfflineChatAction

    data class DeleteCategory(
        val categoryName: String,
        val subCategory: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "REMOVE CAT"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class SaveAccount(
        val oldName: String? = null,
        val name: String,
        val openingBalance: Double,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "ACCOUNT"
    ) : OfflineChatAction

    data class DeleteAccount(
        val name: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "DELETE ACC"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class SaveLoan(
        val oldName: String? = null,
        val name: String,
        val openingBalance: Double,
        val interestRate: Double = 0.0,
        val isDebt: Boolean = true,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "LOAN"
    ) : OfflineChatAction

    data class DeleteLoan(
        val name: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "DELETE LOAN"
    ) : OfflineChatAction {
        override val isDestructive: Boolean get() = true
    }

    data class SaveCycleBudget(
        val year: Int,
        val monthNumber: Int,
        val monthName: String,
        val budget: Double,
        val cycleStartDay: Int? = null,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "BUDGET"
    ) : OfflineChatAction

    data class AddMfTrade(
        val schemeName: String,
        val schemeCode: String = "",
        val schemeId: String = "",
        val amount: Double,
        val units: Double,
        val nav: Double,
        val date: String,
        val platform: String = "Groww",
        override val title: String,
        override val subtitle: String,
        override val badge: String = "MF TRADE"
    ) : OfflineChatAction

    data class AppUtility(
        val command: String,
        override val title: String,
        override val subtitle: String,
        override val badge: String = "APP ACTION"
    ) : OfflineChatAction
}

data class OfflineChatReply(
    val kind: OfflineChatIntentKind,
    val message: String,
    val draft: OfflineChatDraft? = null,
    val action: OfflineChatAction? = null,
    val suggestedSources: List<OfflineSourceOption> = emptyList()
)
