package com.samiy.financemanager.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.QueuedMutationItem
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class FinMngrTab(val label: String) {
    OVERVIEW("Overview"),
    CYCLE("Cycle"),
    HOLDINGS("Holdings"),
    LEDGER("Ledger"),
    ACCOUNTS("Accounts")
}

@Immutable
data class UiCycleSummary(
    val cycleName: String = "Active Cycle",
    val cycleMonth: String = "",
    val cycleYear: Int = 2026,
    val cycleMonthNumber: Int = 1,
    val cycleStartDay: Int = 6,
    val cycleStart: String = "",
    val cycleEnd: String = "",
    val daysLeft: Int = 30,
    val budget: Double = 0.0,
    val totalSpend: Double = 0.0,
    val remainder: Double = 0.0,
    val canSpendPerDay: Double = 0.0,
    val interestThisCycle: Double = 0.0,
    val totalReceivables: Double = 0.0
)

@Immutable
data class UiAccount(
    val name: String,
    val currentBalance: Double
)

@Immutable
data class UiCategoryGroup(
    val name: String,
    val subCategories: List<String> = emptyList()
)

@Immutable
data class UiLoan(
    val name: String,
    val outstanding: Double,
    val interestRate: Double = 0.0,
    val isDebt: Boolean = true
)

@Immutable
data class UiCreditCard(
    val id: Int = 0,
    val cardName: String,
    val billedAmount: Double,
    val unbilledAmount: Double,
    val dueDate: String,
    val lastPaid: String = "",
    val status: String = "Unpaid",
    val daysRemaining: Int? = null,
    val isDueSoon: Boolean = false,
    val isOverdue: Boolean = false
) {
    val isPaid: Boolean get() = billedAmount <= 0 || status.equals("Paid", ignoreCase = true)
}

@Immutable
data class UiHolding(
    val schemeName: String,
    val schemeCode: String = "",
    val schemeId: String = "",
    val category: String = "",
    val subCategory: String = "",
    val savingsType: String = "",
    val savingsCategory: String = "",
    val units: Double = 0.0,
    val avgBuyingNav: Double = 0.0,
    val investedValue: Double = 0.0,
    val nav: Double = 0.0,
    val formattedNavDate: String = "",
    val currentValue: Double = 0.0,
    val returns: Double = 0.0,
    val absReturn: Double = 0.0,
    val oneDayChange: Double = 0.0,
    val oneDayChangePercent: Double = 0.0
)

@Immutable
data class UiSavingsBreakdown(
    val name: String,
    val holdingsCount: Int,
    val currentValuation: Double,
    val investedValue: Double,
    val oneDayChange: Double,
    val oneDayChangePercent: Double
)

@Immutable
data class UiMfTransaction(
    val id: Long,
    val syncId: String = "",
    val schemeName: String,
    val schemeId: String = "",
    val schemeCode: String = "",
    val date: String,
    val formattedDate: String,
    val fundCategory: String = "Equity",
    val fundSubCategory: String = "",
    val platform: String = "Groww",
    val subCategory: String = "Mutual Fund",
    val folioNumber: String = "",
    val amount: Double = 0.0,
    val actualInvested: Double = 0.0,
    val units: Double = 0.0,
    val nav: Double = 0.0,
    val currentNav: Double = 0.0
) {
    val isRedeem: Boolean get() = units < 0
    val displayAmount: Double get() = when {
        amount > 0 -> amount
        actualInvested > 0 -> actualInvested
        else -> abs(units * nav)
    }
}

@Immutable
data class UiTransaction(
    val id: Long,
    val syncId: String = "",
    val date: String,
    val formattedDate: String,
    val epochDay: Long,
    val credit: Double,
    val debit: Double,
    val net: Double,
    val remainder: Double,
    val debitWithoutSign: Double,
    val category: String,
    val subCategory: String,
    val type: String,
    val account: String,
    val loans: String,
    val year: Int,
    val month: Int,
    val cycleYear: Int,
    val cycleMonth: Int,
    val cycleLabel: String,
    val description: String,
    val taggedCreditCard: String,
    val isEffectingUnbilled: Boolean,
    val ccOffsetTarget: String,
    val syncState: String,
    val destinationAccount: String = "",
    val destinationLoans: String = "",
    val destinationTaggedCreditCard: String = "",
    val destinationIsEffectingUnbilled: Boolean = true
) {
    val isPairedDestination: Boolean
        get() = com.samiy.financemanager.core.SyncProtocol.isDestinationSyncId(syncId)

    val isExpense: Boolean get() = type.trim().equals("Expense", ignoreCase = true)
    val isBalancingOut: Boolean get() = isExpense && debit > 0
    val effectiveAmount: Double
        get() = FinanceCoreMath.resolveEffectiveTransactionAmount(net, credit, debit, debitWithoutSign)
    val displaySource: String
        get() = when {
            loans.isNotBlank() && taggedCreditCard.isNotBlank() -> "$loans ($taggedCreditCard)"
            loans.isNotBlank() -> loans
            account.isNotBlank() -> account
            else -> "General"
        }
    val displayDestination: String
        get() = when {
            destinationLoans.isNotBlank() && destinationTaggedCreditCard.isNotBlank() ->
                "$destinationLoans ($destinationTaggedCreditCard)"
            destinationLoans.isNotBlank() -> destinationLoans
            destinationAccount.isNotBlank() -> destinationAccount
            else -> ""
        }

    /** Zero-allocation case-insensitive search predicate across indexed transaction fields. */
    fun matchesQuery(q: String): Boolean =
        subCategory.contains(q, ignoreCase = true) ||
            description.contains(q, ignoreCase = true) ||
            account.contains(q, ignoreCase = true) ||
            loans.contains(q, ignoreCase = true) ||
            destinationAccount.contains(q, ignoreCase = true) ||
            destinationLoans.contains(q, ignoreCase = true) ||
            taggedCreditCard.contains(q, ignoreCase = true) ||
            destinationTaggedCreditCard.contains(q, ignoreCase = true) ||
            formattedDate.contains(q, ignoreCase = true) ||
            effectiveAmount.toString().contains(q)
}

@Immutable
data class UiBudget(
    val year: Int,
    val month: String,
    val monthNumber: Int,
    val budget: Double,
    val spend: Double,
    val remainder: Double,
    val canSpendPerDay: Double,
    val investment: Double
)

@Immutable
data class UiExpenseTracker(
    val expenseType: String,
    val subCategory: String,
    val previousMonthCost: Double,
    val currentMonthCost: Double,
    val deviation: Double,
    val isSaving: Boolean,
    val isGood: Boolean
)

@Immutable
data class UiSip(
    val fundName: String,
    val role: String,
    val currentSip: Double,
    val currentMonth: String,
    val currentStatus: String,
    val nextSip: Double,
    val nextMonth: String,
    val nextStatus: String,
    val bankAccount: String,
    val platform: String
)

@Immutable
data class UiGoal(
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val resolvedCurrent: Double,
    val achievedPercent: Double,
    val savingAllocationPercent: Double,
    val contributionJson: String,
    val contributionSummary: String
)

@Immutable
data class UiInsurance(
    val policyNumber: String,
    val birthDate: String = "",
    val subCategory: String = "",
    val category: String = "",
    val premiumAmount: Double = 0.0,
    val dueDate: String = "",
    val formattedDueDate: String = "",
    val lastPaid: String = "",
    val formattedLastPaid: String = "",
    val lastDate: String = "",
    val formattedLastDate: String = "",
    val installmentsRemaining: String = "",
    val sumAssured: Double = 0.0,
    val notes: String = "",
    val daysRemaining: Long? = null,
    val isLicOrTataAia: Boolean = false,
    val isDueSoon: Boolean = false,
    val isOverdue: Boolean = false,
    val isMatured: Boolean = false
)

@Immutable
data class UiReminderItem(
    val id: String,
    val title: String,
    val kind: String, // "CARD" or "POLICY"
    val subtitle: String,
    val amount: Double,
    val cardRef: UiCreditCard? = null,
    val policyRef: UiInsurance? = null
)

@Immutable
data class UiDatabaseSnapshot(
    val version: Long = 0L,
    val appVersion: String = "7.4",
    val estimatedNetWorth: Double = 0.0,
    val totalBankBalance: Double = 0.0,
    val totalHoldingsCurrent: Double = 0.0,
    val totalHoldingsInvested: Double = 0.0,
    val totalHoldingsOneDayChange: Double = 0.0,
    val totalHoldingsOneDayPct: Double = 0.0,
    val totalHoldingsReturns: Double = 0.0,
    val totalHoldingsRoi: Double = 0.0,
    val afterTaxApprox: Double = 0.0,
    val totalUnits: Double = 0.0,
    val latestNavDate: String = "",
    val totalLoanDebt: Double = 0.0,
    val totalReceivables: Double = 0.0,
    val totalLedgers: Double = 0.0,
    val creditCardDueAmount: Double = 0.0,
    val creditCardPaymentBalance: Double = 0.0,
    val totalCardBilled: Double = 0.0,
    val totalCardUnbilled: Double = 0.0,
    val totalSipMonthly: Double = 0.0,
    val totalAnnualInsurancePremiums: Double = 0.0,
    val insuranceFundedAmount: Double = 0.0,
    val insuranceTargetAmount: Double = 0.0,
    val currentCycle: UiCycleSummary = UiCycleSummary(),
    val accounts: List<UiAccount> = emptyList(),
    val loans: List<UiLoan> = emptyList(),
    val creditCards: List<UiCreditCard> = emptyList(),
    val holdings: List<UiHolding> = emptyList(),
    val savingsBreakdown: List<UiSavingsBreakdown> = emptyList(),
    val mutualFundTransactions: List<UiMfTransaction> = emptyList(),
    val transactions: List<UiTransaction> = emptyList(),
    val budget: List<UiBudget> = emptyList(),
    val expenseTracker: List<UiExpenseTracker> = emptyList(),
    val sips: List<UiSip> = emptyList(),
    val goals: List<UiGoal> = emptyList(),
    val insurance: List<UiInsurance> = emptyList(),
    val categories: List<UiCategoryGroup> = emptyList(),
    val allSubCategories: List<String> = emptyList(),
    val reminders: List<UiReminderItem> = emptyList(),
    val pendingQueueCount: Int = 0,
    val pendingQueueItems: List<QueuedMutationItem> = emptyList()
)

data class TxDraft(
    val existingId: Long = 0L,
    val existingSyncId: String = "",
    val date: String,
    val type: String,
    val subCategory: String,
    val account: String,
    val loans: String,
    val credit: Double,
    val debitWithoutSign: Double,
    val debit: Double,
    val net: Double,
    val description: String,
    val year: Int,
    val month: Int,
    val taggedCreditCard: String,
    val isEffectingUnbilled: Boolean,
    val ccOffsetTarget: String,
    val destinationAccount: String = "",
    val destinationLoans: String = "",
    val destinationTaggedCreditCard: String = "",
    val destinationIsEffectingUnbilled: Boolean = true
) {
    fun destinationCounterpart(syncId: String): TxDraft? {
        if (destinationAccount.isBlank() && destinationLoans.isBlank()) return null
        return copy(
            existingId = 0L,
            existingSyncId = syncId,
            type = "Do not Consider",
            account = destinationAccount,
            loans = destinationLoans,
            credit = debitWithoutSign,
            debitWithoutSign = credit,
            debit = -credit,
            net = -net,
            taggedCreditCard = FinanceCoreMath.resolveTaggedCreditCard(destinationLoans, destinationTaggedCreditCard),
            isEffectingUnbilled = destinationIsEffectingUnbilled,
            ccOffsetTarget = if (destinationIsEffectingUnbilled) "unbilled" else "billed",
            destinationAccount = "",
            destinationLoans = "",
            destinationTaggedCreditCard = "",
            destinationIsEffectingUnbilled = true
        )
    }
}

data class MfTxDraft(
    val schemeName: String,
    val schemeCode: String,
    val schemeId: String,
    val date: String,
    val fundCategory: String,
    val fundSubCategory: String,
    val platform: String,
    val subCategory: String,
    val folioNumber: String,
    val amount: Double,
    val actualInvested: Double,
    val units: Double,
    val nav: Double
)

data class SipDraft(
    val fundName: String,
    val role: String,
    val currentSip: Double,
    val currentMonth: String = "",
    val currentStatus: String = "Not Paid",
    val nextSip: Double,
    val nextMonth: String = "",
    val nextStatus: String = "Not Paid",
    val bankAccount: String,
    val platform: String
)

data class CardDraft(
    val cardName: String,
    val billedAmount: Double,
    val unbilledAmount: Double,
    val dueDate: String,
    val status: String = "Unpaid"
)

data class GoalDraft(
    val oldName: String? = null,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val contributionJson: String
)

data class PolicyDraft(
    val policyNumber: String,
    val birthDate: String,
    val subCategory: String,
    val category: String,
    val premiumAmount: Double,
    val sumAssured: Double,
    val dueDate: String,
    val lastPaid: String,
    val lastDate: String,
    val installmentsRemaining: String,
    val notes: String
)

data class CategoryDraft(
    val categoryName: String,
    val subCategory: String
)

data class AccountDraft(
    val oldName: String? = null,
    val name: String,
    val openingBalance: Double
)

data class LoanDraft(
    val oldName: String? = null,
    val name: String,
    val openingBalance: Double,
    val interestRate: Double = 0.0,
    val isDebt: Boolean = true
)

data class BudgetDraft(
    val year: Int,
    val monthNumber: Int,
    val monthName: String,
    val budget: Double,
    val cycleStartDay: Int? = null
)

@Stable
interface FinMngrUiActions {
    fun onSync(force: Boolean)
    fun onToggleTheme()
    fun onSelectThemePreset(presetId: String) { onToggleTheme() }
    fun onSetNonZeroAccountsOnly(enabled: Boolean) {}
    fun onTogglePrivacy()
    fun onOpenAccountDialog()
    fun onSaveTransaction(draft: TxDraft)
    fun onDeleteTransaction(tx: UiTransaction)
    fun onBatchDeleteTransactions(txs: List<UiTransaction>) {
        txs.forEach { onDeleteTransaction(it) }
    }
    fun onSortTransactionsByDate()
    fun onAddMfTransaction(draft: MfTxDraft)
    fun onDeleteMfTransaction(tx: UiMfTransaction)
    fun onAdvanceSipCycle(sip: UiSip)
    fun onUpdateSipStatus(sip: UiSip, whichMonth: String, status: String)
    fun onSaveSip(draft: SipDraft, isEdit: Boolean)
    fun onDeleteSip(fundName: String)
    fun onAddCreditCard(draft: CardDraft)
    fun onUpdateCreditCard(draft: CardDraft)
    fun onMarkCardBilled(card: UiCreditCard)
    fun onMarkCardPaid(card: UiCreditCard)
    fun onSaveGoal(draft: GoalDraft)
    fun onDeleteGoal(goalName: String)
    fun onAddPolicy(draft: PolicyDraft)
    fun onUpdatePolicy(draft: PolicyDraft)
    fun onDiscardQueueItem(category: String, index: Int)
    fun onClearQueue()
    fun onCopyText(text: String)
    fun onHapticTick()
    fun onHapticConfirm()
    fun onExportCsv(defaultFileName: String, headers: List<String>, rows: List<List<String>>) {}
    fun onAddCategory(draft: CategoryDraft) {}
    fun onDeleteCategory(categoryName: String, subCategory: String) {}
    fun onSaveAccount(draft: AccountDraft) {}
    fun onDeleteAccount(name: String) {}
    fun onSaveLoan(draft: LoanDraft) {}
    fun onDeleteLoan(name: String) {}
    fun onSaveCycleBudget(draft: BudgetDraft) {}
    fun onRefreshHoldingsNav() {}
}

@Immutable
data class UiUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String = "",
    val downloadUrl: String,
    val fallbackUrl: String = "",
    val isWindows: Boolean = false
)

@androidx.compose.runtime.Immutable
data class FinMngrHostState(
    val snapshot: UiDatabaseSnapshot,
    val darkTheme: Boolean,
    val themePresetId: String = "",
    val nonZeroAccountsOnly: Boolean = false,
    val privacyMasked: Boolean,
    val isSyncing: Boolean,
    val toastMessage: String? = null,
    val toastIsError: Boolean = false,
    val authLabel: String = "Live Sheet",
    val isAuthorized: Boolean = true,
    val unauthorizedTitle: String = "You are not authorized",
    val unauthorizedReason: String = "",
    val unauthorizedButtonText: String = "Sign In",
    val activeTab: FinMngrTab = FinMngrTab.OVERVIEW,
    val showCommandPalette: Boolean = false,
    val showShortcutsHelp: Boolean = false,
    val externalOpenAddTxTrigger: Int = 0,
    val externalOpenAddMfTrigger: Int = 0,
    val externalLedgerSearchFocusTrigger: Int = 0,
    val undoDeletedTx: UiTransaction? = null,
    val hasPin: Boolean = false,
    val isPinLocked: Boolean = false,
    val fingerprintAvailable: Boolean = false,
    val peerHostIps: List<String> = emptyList(),
    val peerHostPort: Int = 0,
    val peerPairingCode: String = "",
    val signedInEmail: String = "",
    val sheetSyncEnabled: Boolean = true,
    val driveSyncEnabled: Boolean = true,
    val hasSeenUserGuide: Boolean = true,
    val availableUpdate: UiUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateProgress: Int? = null,
    val updateStatusMessage: String? = null,
    val updateError: String? = null
)

@Stable
data class FinMngrHostCallbacks(
    val onUnauthorizedAction: () -> Unit = {},
    val onSelectTab: (FinMngrTab) -> Unit,
    val onOpenCommandPalette: () -> Unit = {},
    val onDismissCommandPalette: () -> Unit = {},
    val onDismissShortcutsHelp: () -> Unit = {},
    val onUndoDeleteTx: (() -> Unit)? = null,
    val onDismissUndo: () -> Unit = {},
    val onVerifyPin: (String) -> Boolean = { true },
    val onSetPin: (currentPin: String?, newPin: String) -> String? = { _, _ -> null },
    val onRequestFingerprintUnlock: () -> Unit = {},
    val onLockNow: () -> Unit = {},
    val onRefreshPairingCode: () -> Unit = {},
    val onDiscoverPeers: suspend () -> List<com.samiy.financemanager.core.PeerDiscoveryInfo> = { emptyList() },
    val onIsPeerPaired: (deviceId: String) -> Boolean = { false },
    val onSyncWithPeer: suspend (hostIp: String, port: Int, pairingCode: String?) -> Result<String> = { _, _, _ -> Result.success("Synced") },
    val onSyncGoogleDrive: (suspend () -> Result<String>)? = null,
    val onOpenGoogleSetup: (() -> Unit)? = null,
    val onToggleDriveSync: ((Boolean) -> Unit)? = null,
    val onMarkUserGuideSeen: () -> Unit = {},
    val onCheckForUpdate: (() -> Unit)? = null,
    val onInstallUpdate: ((UiUpdateInfo) -> Unit)? = null,
    val onDismissUpdate: ((String) -> Unit)? = null,
    val onOpenUpdateFallbackUrl: ((String) -> Unit)? = null
)

object FinMngrFormat {
    fun formatInr(amount: Double, privacyMasked: Boolean, decimals: Int = 2): String {
        if (privacyMasked) return FinanceCoreMath.MASKED_CURRENCY
        val neg = amount < 0
        val absVal = abs(amount)
        val formattedAbs = formatIndianNumber(absVal, decimals)
        return if (neg) "-₹$formattedAbs" else "₹$formattedAbs"
    }

    fun formatCompactInr(amount: Double, privacyMasked: Boolean): String {
        if (privacyMasked) return "₹•••"
        val neg = amount < 0
        val absVal = abs(amount)
        val s = when {
            absVal >= 1_00_00_000.0 -> "${formatDecimal(absVal / 1_00_00_000.0, 2)}Cr"
            absVal >= 1_00_000.0 -> "${formatDecimal(absVal / 1_00_000.0, 2)}L"
            absVal >= 1_000.0 -> "${formatDecimal(absVal / 1_000.0, 1)}k"
            else -> formatIndianNumber(absVal, 0)
        }
        return if (neg) "-₹$s" else "₹$s"
    }

    fun formatDecimal(value: Double, decimals: Int): String {
        if (decimals <= 0) return value.roundToLong().toString()
        var factor = 1L
        repeat(decimals) { factor *= 10L }
        val scaled = (abs(value) * factor).roundToLong()
        val intPart = scaled / factor
        val fracPart = (scaled % factor).toString().padStart(decimals, '0')
        val prefix = if (value < 0 && scaled > 0) "-" else ""
        return "$prefix$intPart.$fracPart"
    }

    fun formatIndianNumber(absValue: Double, decimals: Int): String {
        val decStr = if (decimals > 0) {
            var factor = 1L
            repeat(decimals) { factor *= 10L }
            val scaled = (absValue * factor).roundToLong()
            val intVal = scaled / factor
            val fracVal = (scaled % factor).toString().padStart(decimals, '0')
            return "${groupIndianInteger(intVal)}.$fracVal"
        } else {
            return groupIndianInteger(absValue.roundToLong())
        }
    }

    private fun groupIndianInteger(num: Long): String {
        val s = num.toString()
        if (s.length <= 3) return s
        val last3 = s.substring(s.length - 3)
        var rem = s.substring(0, s.length - 3)
        val sb = StringBuilder()
        while (rem.length > 2) {
            sb.insert(0, "," + rem.substring(rem.length - 2))
            rem = rem.substring(0, rem.length - 2)
        }
        if (rem.isNotEmpty()) sb.insert(0, rem)
        return sb.append(",").append(last3).toString()
    }

    private val pickerDisplayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    /** Converts a flexible date string to UTC midnight epoch millis expected by Material3 DatePicker. */
    fun dateToPickerMillis(dateStr: String): Long {
        val local = FinanceCoreMath.parseFlexibleDate(dateStr.trim()) ?: FinanceCoreMath.currentIstDate()
        return local.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /** Converts UTC epoch millis from Material3 DatePicker back to dd/MM/yyyy without timezone shift. */
    fun pickerMillisToFormattedDate(millis: Long): String {
        val local = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
        return local.format(pickerDisplayFmt)
    }
}

object FinMngrLookups {
    fun foliosForFund(snapshot: UiDatabaseSnapshot, schemeName: String): List<String> {
        val target = schemeName.trim()
        if (target.isEmpty()) return emptyList()
        val holding = snapshot.holdings.firstOrNull { it.schemeName.trim().equals(target, ignoreCase = true) }
        val targetId = holding?.schemeId?.trim().orEmpty()
        val targetCode = holding?.schemeCode?.trim().orEmpty()
        val seen = HashSet<String>()
        val result = ArrayList<String>()
        for (tx in snapshot.mutualFundTransactions) {
            val folio = tx.folioNumber.trim()
            if (folio.isEmpty()) continue
            val sameName = tx.schemeName.trim().equals(target, ignoreCase = true)
            val sameId = targetId.isNotEmpty() && tx.schemeId.trim().equals(targetId, ignoreCase = true)
            val sameCode = targetCode.isNotEmpty() && tx.schemeCode.trim().equals(targetCode, ignoreCase = true)
            if (sameName || sameId || sameCode) {
                if (seen.add(folio.lowercase())) {
                    result.add(folio)
                }
            }
        }
        return result
    }

    fun transactionsForEntity(
        transactions: List<UiTransaction>,
        entityName: String,
        isLoanEntity: Boolean
    ): List<UiTransaction> {
        val target = entityName.trim()
        if (target.isEmpty()) return emptyList()
        return transactions.filter { tx ->
            if (isLoanEntity) {
                tx.loans.trim().equals(target, ignoreCase = true) ||
                    tx.account.trim().equals(target, ignoreCase = true) ||
                    tx.destinationLoans.trim().equals(target, ignoreCase = true) ||
                    tx.destinationAccount.trim().equals(target, ignoreCase = true)
            } else {
                tx.account.trim().equals(target, ignoreCase = true) ||
                    tx.destinationAccount.trim().equals(target, ignoreCase = true)
            }
        }
    }

    fun transactionsForCreditCard(
        transactions: List<UiTransaction>,
        cardName: String
    ): List<UiTransaction> {
        val target = cardName.trim()
        if (target.isEmpty()) return emptyList()
        return transactions.filter { tx ->
            tx.taggedCreditCard.trim().equals(target, ignoreCase = true) ||
                tx.destinationTaggedCreditCard.trim().equals(target, ignoreCase = true) ||
                tx.account.trim().equals(target, ignoreCase = true) ||
                tx.loans.trim().equals(target, ignoreCase = true) ||
                tx.destinationAccount.trim().equals(target, ignoreCase = true) ||
                tx.destinationLoans.trim().equals(target, ignoreCase = true)
        }
    }
}
