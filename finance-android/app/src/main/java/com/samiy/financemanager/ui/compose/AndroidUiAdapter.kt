package com.samiy.financemanager.ui.compose

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.FinanceCoreRollup
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.MfTxDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiCycleSummary
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiExpenseTracker
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiReminderItem
import com.samiy.financemanager.ui.model.UiSavingsBreakdown
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.SipHelper
import com.samiy.financemanager.util.ThemeManager
import com.samiy.financemanager.widget.BudgetWidgetProvider
import kotlin.math.abs

object AndroidUiMapper {
    fun toSnapshot(
        db: FinanceDatabase?,
        queuedItems: List<QueuedMutationItem>,
        version: Long,
        appVersion: String = BuildConfig.VERSION_NAME,
        holdingsEnabled: Boolean = true
    ): UiDatabaseSnapshot {
        if (db == null) {
            return UiSnapshotBuilder.emptySnapshot(version, appVersion, queuedItems)
        }
        val cyc = db.currentCycle
        val pf = db.portfolioSummary

        val uiCards = db.creditCards.map { c ->
            UiCreditCard(
                id = c.id,
                cardName = c.cardName,
                billedAmount = c.billedAmount,
                unbilledAmount = c.unbilledAmount,
                dueDate = DateTimeHelper.formatDisplayDate(c.dueDate),
                lastPaid = DateTimeHelper.formatDisplayDate(c.lastPaid),
                status = c.status,
                daysRemaining = c.daysRemaining,
                isDueSoon = c.isDueSoon,
                isOverdue = c.isOverdue
            )
        }

        val uiPolicies = db.insurance.map { pol ->
            UiInsurance(
                policyNumber = pol.policyNumber,
                birthDate = DateTimeHelper.formatDisplayDate(pol.birthDate),
                subCategory = pol.subCategory,
                category = pol.category,
                premiumAmount = pol.premiumAmount,
                dueDate = pol.dueDate,
                formattedDueDate = DateTimeHelper.formatDisplayDate(pol.dueDate),
                lastPaid = pol.lastPaid,
                formattedLastPaid = DateTimeHelper.formatDisplayDate(pol.lastPaid),
                lastDate = pol.lastDate,
                formattedLastDate = DateTimeHelper.formatDisplayDate(pol.lastDate),
                installmentsRemaining = pol.installmentsRemaining,
                sumAssured = pol.sumAssured,
                notes = pol.notes,
                daysRemaining = pol.daysRemaining?.toLong(),
                isLicOrTataAia = pol.isLicOrTataAia,
                isDueSoon = pol.isDueSoon,
                isOverdue = pol.isOverdue,
                isMatured = pol.isFullyPaidOrMatured()
            )
        }

        val reminders = UiSnapshotBuilder.buildReminders(uiCards, uiPolicies)

        val sortedTxs = db.transactions.sortedWith(
            Comparator<Transaction> { a, b ->
                val dayCmp = b.epochDay.compareTo(a.epochDay)
                if (dayCmp != 0) return@Comparator dayCmp
                val l1 = a.id < 0
                val l2 = b.id < 0
                if (l1 != l2) return@Comparator if (l1) -1 else 1
                if (l1) b.syncUpdatedAt.compareTo(a.syncUpdatedAt) else b.id.compareTo(a.id)
            }
        )

        val activeHoldings = if (holdingsEnabled) db.holdings else emptyList()
        val insGoal = db.healthAndLifeInsuranceGoal
        val insFunded = insGoal?.let { FinanceCoreRollup.calculateGoalBalance(it, db.accounts, activeHoldings) } ?: 0.0
        val insTarget = insGoal?.targetAmount ?: 0.0

        val curUnits = if (holdingsEnabled) {
            if (pf.totalUnits > 0) pf.totalUnits else activeHoldings.sumOf { it.units }
        } else 0.0
        val effectiveNetWorth = if (holdingsEnabled) {
            db.estimatedNetWorth
        } else {
            FinanceCoreRollup.estimatedNetWorth(db.totalBankBalance, 0.0, db.totalLoanDebt)
        }
        val ccPayBal = db.creditCardPaymentBalance
        val uiLoans = UiSnapshotBuilder.injectPaymentBalanceLoan(
            db.loans.map { UiLoan(it.name, it.outstanding, it.interestRate, it.isDebt) },
            ccPayBal
        )

        return UiDatabaseSnapshot(
            version = version,
            appVersion = appVersion,
            estimatedNetWorth = effectiveNetWorth,
            totalBankBalance = db.totalBankBalance,
            totalHoldingsCurrent = if (holdingsEnabled) pf.currentValuation else 0.0,
            totalHoldingsInvested = if (holdingsEnabled) pf.totalInvested else 0.0,
            totalHoldingsOneDayChange = if (holdingsEnabled) pf.oneDayGain else 0.0,
            totalHoldingsOneDayPct = if (holdingsEnabled) pf.oneDayGainPercent else 0.0,
            totalHoldingsReturns = if (holdingsEnabled) pf.totalReturns else 0.0,
            totalHoldingsRoi = if (holdingsEnabled) pf.totalReturnsRoi else 0.0,
            afterTaxApprox = if (holdingsEnabled) pf.afterTaxApprox else 0.0,
            totalUnits = curUnits,
            latestNavDate = if (holdingsEnabled) DateTimeHelper.formatDisplayDate(pf.latestNavDate) else "",
            totalLoanDebt = db.totalLoanDebt,
            totalReceivables = db.totalReceivables,
            totalLedgers = db.totalLedgers,
            creditCardDueAmount = db.creditCardDueAmount,
            creditCardPaymentBalance = ccPayBal,
            totalCardBilled = db.totalCreditCardBilledAmount,
            totalCardUnbilled = db.totalCreditCardUnbilledAmount,
            totalSipMonthly = db.sips.sumOf { it.currentSip },
            totalAnnualInsurancePremiums = db.totalAnnualInsurancePremiums,
            insuranceFundedAmount = insFunded,
            insuranceTargetAmount = insTarget,
            currentCycle = UiCycleSummary(
                cycleName = cyc.cycleName,
                cycleMonth = cyc.cycleMonth,
                cycleYear = cyc.cycleYear,
                cycleMonthNumber = cyc.cycleMonthNumber,
                cycleStartDay = FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay),
                cycleStart = DateTimeHelper.formatDisplayDate(cyc.cycleStart),
                cycleEnd = DateTimeHelper.formatDisplayDate(cyc.cycleEnd),
                daysLeft = cyc.daysLeft,
                budget = cyc.budget,
                totalSpend = cyc.totalSpend,
                remainder = cyc.remainder,
                canSpendPerDay = cyc.canSpendPerDay,
                interestThisCycle = cyc.interestThisCycle,
                totalReceivables = db.totalReceivables
            ),
            accounts = db.accounts.map { UiAccount(it.name, it.currentBalance) },
            loans = uiLoans,
            creditCards = uiCards,
            holdings = activeHoldings.map { h ->
                UiHolding(
                    schemeName = h.schemeName,
                    schemeCode = h.schemeCode,
                    schemeId = h.schemeId,
                    category = h.category,
                    subCategory = h.subCategory,
                    savingsType = h.savingsType,
                    savingsCategory = h.savingsCategory,
                    units = h.units,
                    avgBuyingNav = h.avgBuyingNav,
                    investedValue = h.investedValue,
                    nav = h.nav,
                    formattedNavDate = h.formattedNavDate,
                    currentValue = h.currentValue,
                    returns = h.returns,
                    absReturn = h.absReturn,
                    oneDayChange = h.oneDayChange,
                    oneDayChangePercent = h.oneDayChangePercent
                )
            },
            savingsBreakdown = if (!holdingsEnabled) emptyList() else pf.savingsTypeBreakdown.map { s ->
                UiSavingsBreakdown(
                    name = s.name,
                    holdingsCount = s.holdingsCount,
                    currentValuation = s.currentValuation,
                    investedValue = s.investedValue,
                    oneDayChange = s.oneDayChange,
                    oneDayChangePercent = s.oneDayChangePercent
                )
            },
            mutualFundTransactions = if (!holdingsEnabled) emptyList() else db.mutualFundTransactions
                .map { m ->
                    m to (FinanceCoreMath.parseFlexibleDate(m.formattedDate)?.toEpochDay() ?: 0L)
                }
                .sortedByDescending { it.second }
                .map { (m, _) ->
                    UiMfTransaction(
                        id = m.id,
                        syncId = m.syncId,
                        schemeName = m.schemeName,
                        schemeId = m.schemeId,
                        schemeCode = m.schemeCode,
                        date = m.date,
                        formattedDate = m.formattedDate,
                        fundCategory = m.fundCategory,
                        fundSubCategory = m.fundSubCategory,
                        platform = m.platform,
                        subCategory = m.subCategory,
                        folioNumber = m.folioNumber,
                        amount = m.amount,
                        actualInvested = m.actualInvested,
                        units = m.units,
                        nav = m.nav,
                        currentNav = m.currentNav
                    )
                },
            transactions = UiSnapshotBuilder.combinePairedTransactions(sortedTxs.map { tx ->
                val fmtDate = tx.formattedDate
                val (cYear, cMonth, lbl) = UiSnapshotBuilder.resolveTransactionCycle(
                    year = tx.year,
                    month = tx.month,
                    formattedDate = fmtDate,
                    fallbackCycleYear = cyc.cycleYear,
                    fallbackCycleMonth = cyc.cycleMonthNumber,
                    cycleStartDay = FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay)
                )
                UiTransaction(
                    id = tx.id,
                    syncId = tx.syncId,
                    date = tx.date,
                    formattedDate = fmtDate,
                    epochDay = tx.epochDay,
                    credit = tx.credit,
                    debit = tx.debit,
                    net = tx.net,
                    remainder = tx.remainder,
                    debitWithoutSign = tx.debitWithoutSign,
                    category = tx.category,
                    subCategory = tx.subCategory,
                    type = tx.type,
                    account = tx.account,
                    loans = tx.loans,
                    year = tx.year,
                    month = tx.month,
                    cycleYear = cYear,
                    cycleMonth = cMonth,
                    cycleLabel = lbl,
                    description = tx.description,
                    taggedCreditCard = tx.taggedCreditCard,
                    isEffectingUnbilled = tx.isOffsetUnbilled,
                    ccOffsetTarget = tx.ccOffsetTarget,
                    syncState = tx.syncState
                )
            }),
            budget = db.budget.map { b ->
                UiBudget(b.year, b.month, b.monthNumber, b.budget, b.spend, b.remainder, b.canSpendPerDay, b.investment)
            },
            expenseTracker = db.expenseTracker.map { e ->
                UiExpenseTracker(e.expenseType, e.subCategory, e.previousMonthCost, e.currentMonthCost, e.deviation, e.isSaving, e.isGood)
            },
            sips = db.sips.map { s ->
                UiSip(s.fundName, s.role, s.currentSip, s.currentMonth, s.currentStatus, s.nextSip, s.nextMonth, s.nextStatus, s.bankAccount, s.platform)
            },
            goals = db.goals.map { g ->
                val resolved = FinanceCoreRollup.calculateGoalBalance(g, db.accounts, db.holdings)
                val pct = if (g.targetAmount > 0) (resolved / g.targetAmount) * 100.0 else g.achievedPercent
                UiGoal(g.name, g.targetAmount, g.currentAmount, resolved, pct, g.savingAllocationPercent, g.contributionJson, g.contributionSummary)
            },
            insurance = uiPolicies,
            categories = db.categories.orEmpty().filterNotNull().map {
                com.samiy.financemanager.ui.model.UiCategoryGroup(it.name, it.subCategories.toList())
            },
            allSubCategories = db.allSubCategories,
            reminders = reminders,
            pendingQueueCount = queuedItems.size,
            pendingQueueItems = queuedItems
        )
    }
}

class AndroidUiActions(
    private val context: Context,
    private val repository: FinanceRepository,
    private val onSyncRequested: (Boolean) -> Unit,
    private val onToggleThemeUi: () -> Unit,
    private val onSelectThemePresetUi: (String) -> Unit = { onToggleThemeUi() },
    private val onSetNonZeroAccountsOnlyUi: (Boolean) -> Unit = {},
    private val onTogglePrivacyUi: () -> Unit,
    private val onOpenAuthDialogUi: () -> Unit,
    private val onShowToast: (String, Boolean) -> Unit,
    private val onDatabaseMutated: (FinanceDatabase?) -> Unit = {},
    private val onRefreshQueueUi: () -> Unit,
    private val onStageUndoTx: (Transaction, Transaction?) -> Unit,
    private val onRequestHapticTick: () -> Unit,
    private val onRequestHapticConfirm: () -> Unit,
    private val onLaunchCsvSave: (fileName: String, csvContent: String) -> Unit
) : FinMngrUiActions {

    private fun cb(successMsg: String?): FinanceRepository.DataCallback = object : FinanceRepository.DataCallback {
        override fun onLoaded(db: FinanceDatabase?) {
            BudgetWidgetProvider.requestWidgetUpdate(context)
            onDatabaseMutated(db)
            onRefreshQueueUi()
            if (!successMsg.isNullOrBlank()) {
                onShowToast(successMsg, false)
            }
        }

        override fun onError(error: String?) {
            onShowToast(error ?: "Operation failed", true)
        }
    }

    override fun onSync(force: Boolean) = onSyncRequested(force)
    override fun onToggleTheme() = onToggleThemeUi()
    override fun onSelectThemePreset(presetId: String) = onSelectThemePresetUi(presetId)
    override fun onSetNonZeroAccountsOnly(enabled: Boolean) = onSetNonZeroAccountsOnlyUi(enabled)
    override fun onTogglePrivacy() = onTogglePrivacyUi()
    override fun onOpenAccountDialog() = onOpenAuthDialogUi()

    override fun onSaveTransaction(draft: TxDraft) {
        val isEdit = draft.existingId != 0L || draft.existingSyncId.isNotBlank()
        val sourceSyncId = draft.existingSyncId.ifBlank { SyncProtocol.newSyncId() }
        val sourceDraft = draft.copy(existingSyncId = sourceSyncId)
        val currentTransactions = repository.database?.transactions.orEmpty()
        val existingDestination = currentTransactions.firstOrNull {
            it != null && it.syncId == SyncProtocol.destinationSyncId(sourceSyncId)
        }
        val destinationDraft = sourceDraft
            .destinationCounterpart(SyncProtocol.destinationSyncId(sourceSyncId))
            ?.copy(existingId = existingDestination?.id ?: 0L)
        val model = sourceDraft.toTransaction()
        val destinationModel = destinationDraft?.toTransaction()
        val isSheetUser = com.samiy.financemanager.auth.GoogleAuthManager.getInstance(context).isSheetAuthorized
        if (isEdit) {
            repository.editTransaction(
                model,
                cb(if (isSheetUser) "Updated transaction (queued)" else "Updated transaction")
            )
        } else {
            repository.addTransaction(
                model,
                cb(if (isSheetUser) "Added transaction (queued)" else "Added transaction")
            )
        }
        when {
            destinationModel != null && existingDestination != null -> repository.editTransaction(
                destinationModel,
                cb(if (isSheetUser) "Updated destination transaction (queued)" else "Updated destination transaction")
            )
            destinationModel != null -> repository.addTransaction(
                destinationModel,
                cb(if (isSheetUser) "Added destination transaction (queued)" else "Added destination transaction")
            )
            existingDestination != null -> repository.deleteTransaction(
                existingDestination.id,
                cb(if (isSheetUser) "Removed destination transaction (queued)" else "Removed destination transaction")
            )
        }
    }

    private fun TxDraft.toTransaction(): Transaction = Transaction().apply {
        id = existingId
        syncId = existingSyncId
        date = this@toTransaction.date
        type = this@toTransaction.type
        subCategory = this@toTransaction.subCategory
        account = this@toTransaction.account
        loans = this@toTransaction.loans
        credit = this@toTransaction.credit
        debitWithoutSign = this@toTransaction.debitWithoutSign
        debit = this@toTransaction.debit
        net = this@toTransaction.net
        description = this@toTransaction.description
        year = this@toTransaction.year
        month = this@toTransaction.month
        taggedCreditCard = this@toTransaction.taggedCreditCard
        isEffectingUnbilled = this@toTransaction.isEffectingUnbilled
        ccOffsetTarget = this@toTransaction.ccOffsetTarget
    }

    override fun onDeleteTransaction(tx: UiTransaction) {
        val db = repository.database ?: return
        val existing = db.transactions.firstOrNull {
            (tx.id != 0L && it.id == tx.id) || (tx.syncId.isNotBlank() && it.syncId == tx.syncId)
        }
        if (existing == null) return
        val sourceSyncId = SyncProtocol.sourceSyncIdForDestination(existing.syncId)
        val pairedSyncId = if (sourceSyncId == null) {
            SyncProtocol.destinationSyncId(existing.syncId)
        } else {
            sourceSyncId
        }
        val paired = db.transactions.firstOrNull {
            it != null && it !== existing && it.syncId == pairedSyncId
        }
        onStageUndoTx(existing, paired)
        repository.deleteTransaction(existing.id, cb("Deleted ${tx.subCategory.ifBlank { tx.type }}"))
        paired?.let {
            repository.deleteTransaction(it.id, cb("Deleted paired destination transaction"))
        }
    }

    override fun onBatchDeleteTransactions(txs: List<UiTransaction>) {
        val db = repository.database ?: return
        val seenIds = HashSet<Long>()
        var deletedCount = 0
        txs.forEach { tx ->
            val existing = db.transactions.firstOrNull {
                (tx.id != 0L && it.id == tx.id) || (tx.syncId.isNotBlank() && it.syncId == tx.syncId)
            } ?: return@forEach
            if (!seenIds.add(existing.id)) return@forEach
            val sourceSyncId = SyncProtocol.sourceSyncIdForDestination(existing.syncId)
            val pairedSyncId = sourceSyncId ?: SyncProtocol.destinationSyncId(existing.syncId)
            val paired = db.transactions.firstOrNull {
                it != null && it !== existing && it.syncId == pairedSyncId
            }
            if (deletedCount == 0) {
                onStageUndoTx(existing, paired)
            }
            deletedCount++
            repository.deleteTransaction(existing.id, cb(null))
            paired?.takeIf { seenIds.add(it.id) }?.let {
                repository.deleteTransaction(it.id, cb(null))
            }
        }
        if (deletedCount > 0) {
            onShowToast("Deleted $deletedCount transaction(s)", false)
        }
    }

    override fun onSortTransactionsByDate() {
        repository.sortTransactionsByDate(cb("Sorted transactions by date ascending"))
    }

    override fun onAddMfTransaction(draft: MfTxDraft) {
        if (!com.samiy.financemanager.auth.GoogleAuthManager.getInstance(context).isSheetAuthorized) {
            onShowToast("Holdings are disabled for this account", true)
            return
        }
        val model = MutualFundTransaction().apply {
            schemeName = draft.schemeName
            schemeCode = draft.schemeCode
            schemeId = draft.schemeId
            date = draft.date
            fundCategory = draft.fundCategory
            fundSubCategory = draft.fundSubCategory
            platform = draft.platform
            subCategory = draft.subCategory
            folioNumber = draft.folioNumber
            amount = draft.amount
            actualInvested = draft.actualInvested
            units = draft.units
            nav = draft.nav
            currentNav = draft.nav
        }
        repository.addMutualFundTransaction(model, cb("Staged MF trade (${draft.schemeName})"))
    }

    override fun onDeleteMfTransaction(tx: UiMfTransaction) {
        if (!com.samiy.financemanager.auth.GoogleAuthManager.getInstance(context).isSheetAuthorized) {
            onShowToast("Holdings are disabled for this account", true)
            return
        }
        val db = repository.database ?: return
        val match = db.mutualFundTransactions.firstOrNull {
            (tx.syncId.isNotBlank() && it.syncId == tx.syncId) ||
                (it.id == tx.id && it.schemeName.equals(tx.schemeName, true) && abs(it.units - tx.units) <= 0.001)
        } ?: return
        repository.deleteMutualFundTransaction(match, cb("Deleted MF trade (${tx.schemeName})"))
    }

    override fun onAdvanceSipCycle(sip: UiSip) {
        val orig = repository.database?.sips?.firstOrNull { it.fundName.equals(sip.fundName, true) } ?: return
        val advanced = SipHelper.advanceSipCycle(orig) ?: return
        repository.updateSip(advanced, cb("Advanced ${sip.fundName} cycle"))
    }

    override fun onUpdateSipStatus(sip: UiSip, whichMonth: String, status: String) {
        repository.updateSipStatus(sip.fundName, whichMonth, status, cb("Updated ${sip.fundName} → $status"))
    }

    override fun onSaveSip(draft: SipDraft, isEdit: Boolean) {
        val item = SipItem().apply {
            fundName = draft.fundName
            role = draft.role
            currentSip = draft.currentSip
            currentMonth = draft.currentMonth
            currentStatus = draft.currentStatus
            nextSip = draft.nextSip
            nextMonth = draft.nextMonth
            nextStatus = draft.nextStatus
            bankAccount = draft.bankAccount
            platform = draft.platform
        }
        if (isEdit) {
            repository.updateSip(item, cb("Updated SIP ${draft.fundName}"))
        } else {
            repository.addSip(item, cb("Added SIP ${draft.fundName}"))
        }
    }

    override fun onDeleteSip(fundName: String) {
        repository.deleteSip(fundName, cb("Removed SIP $fundName"))
    }

    override fun onAddCreditCard(draft: CardDraft) {
        val card = CreditCard(0, draft.cardName, draft.billedAmount, draft.unbilledAmount, draft.dueDate, "", draft.status)
        repository.addCreditCard(card, cb("Added card ${draft.cardName}"))
    }

    override fun onUpdateCreditCard(draft: CardDraft) {
        val card = CreditCard(0, draft.cardName, draft.billedAmount, draft.unbilledAmount, draft.dueDate, "", draft.status)
        repository.updateCreditCard(card, cb("Updated card ${draft.cardName}"))
    }

    override fun onMarkCardBilled(card: UiCreditCard) {
        val c = repository.database?.creditCards?.firstOrNull { it.cardName.equals(card.cardName, true) }
            ?: CreditCard(card.id, card.cardName, card.billedAmount, card.unbilledAmount, card.dueDate, card.lastPaid, card.status)
        repository.markCreditCardBillGenerated(c, cb("Generated bill for ${card.cardName}"))
    }

    override fun onMarkCardPaid(card: UiCreditCard) {
        val c = repository.database?.creditCards?.firstOrNull { it.cardName.equals(card.cardName, true) }
            ?: CreditCard(card.id, card.cardName, card.billedAmount, card.unbilledAmount, card.dueDate, card.lastPaid, card.status)
        repository.markCreditCardPaid(c, cb("Marked ${card.cardName} Paid"))
    }

    override fun onSaveGoal(draft: GoalDraft) {
        val db = repository.database
        val item = GoalItem(draft.name, draft.targetAmount, draft.currentAmount, 0.0, 0.0, draft.contributionJson)
        if (db != null) {
            val allocErr = FinanceCoreRollup.validateGoalAllocations(
                item,
                db.goals.filterNot { it.name.equals(draft.oldName ?: draft.name, true) }
            )
            if (allocErr != null) {
                onShowToast(allocErr, true)
                return
            }
        }
        if (!draft.oldName.isNullOrBlank()) {
            repository.updateGoal(draft.oldName, item, cb("Updated goal ${draft.name}"))
        } else {
            repository.addGoal(item, cb("Added goal ${draft.name}"))
        }
    }

    override fun onDeleteGoal(goalName: String) {
        repository.deleteGoal(goalName, cb("Deleted goal $goalName"))
    }

    override fun onAddPolicy(draft: PolicyDraft) {
        val pol = InsurancePolicy(
            draft.policyNumber,
            draft.birthDate,
            draft.premiumAmount,
            draft.lastPaid,
            draft.dueDate,
            draft.lastDate,
            draft.installmentsRemaining,
            draft.subCategory,
            draft.category,
            draft.sumAssured,
            draft.notes
        )
        repository.addPolicy(pol, cb("Added policy #${draft.policyNumber}"))
    }

    override fun onUpdatePolicy(draft: PolicyDraft) {
        val pol = InsurancePolicy(
            draft.policyNumber,
            draft.birthDate,
            draft.premiumAmount,
            draft.lastPaid,
            draft.dueDate,
            draft.lastDate,
            draft.installmentsRemaining,
            draft.subCategory,
            draft.category,
            draft.sumAssured,
            draft.notes
        )
        repository.updatePolicy(pol, cb("Updated policy #${draft.policyNumber}"))
    }

    override fun onDiscardQueueItem(category: String, index: Int) {
        if (OfflineSyncBridge.discardQueuedItem(context, category, index)) {
            onRefreshQueueUi()
            onShowToast("Discarded queued item", false)
        }
    }

    override fun onClearQueue() {
        OfflineSyncBridge.clearAllQueued(context)
        onRefreshQueueUi()
        onShowToast("Cleared offline queue", false)
    }

    override fun onCopyText(text: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Finance Manager", text))
            onShowToast("Copied to clipboard", false)
        }
    }

    override fun onHapticTick() = onRequestHapticTick()
    override fun onHapticConfirm() = onRequestHapticConfirm()

    override fun onExportCsv(defaultFileName: String, headers: List<String>, rows: List<List<String>>) {
        fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
        val csv = buildString {
            appendLine(headers.joinToString(",") { esc(it) })
            rows.forEach { r -> appendLine(r.joinToString(",") { esc(it) }) }
        }
        onLaunchCsvSave(defaultFileName, csv)
    }

    override fun onAddCategory(draft: com.samiy.financemanager.ui.model.CategoryDraft) {
        repository.addCategory(draft.categoryName, draft.subCategory, cb("Added category ${draft.categoryName} / ${draft.subCategory}"))
    }

    override fun onDeleteCategory(categoryName: String, subCategory: String) {
        repository.deleteCategory(categoryName, subCategory, cb("Removed $subCategory from $categoryName"))
    }

    override fun onSaveAccount(draft: com.samiy.financemanager.ui.model.AccountDraft) {
        repository.saveAccount(draft.oldName, draft.name, draft.openingBalance, cb("Saved account ${draft.name}"))
    }

    override fun onDeleteAccount(name: String) {
        repository.deleteAccount(name, cb("Deleted account $name"))
    }

    override fun onSaveLoan(draft: com.samiy.financemanager.ui.model.LoanDraft) {
        repository.saveLoan(draft.oldName, draft.name, draft.openingBalance, draft.interestRate, draft.isDebt, cb("Saved loan ${draft.name}"))
    }

    override fun onDeleteLoan(name: String) {
        repository.deleteLoan(name, cb("Deleted loan $name"))
    }

    override fun onSaveCycleBudget(draft: com.samiy.financemanager.ui.model.BudgetDraft) {
        repository.saveCycleBudget(
            year = draft.year,
            monthNumber = draft.monthNumber,
            monthName = draft.monthName,
            budgetAmount = draft.budget,
            cycleStartDay = draft.cycleStartDay,
            callback = cb("Saved budget for ${draft.monthName} ${draft.year}")
        )
    }

    override fun onRefreshHoldingsNav() {
        if (!com.samiy.financemanager.auth.GoogleAuthManager.getInstance(context).isSheetAuthorized) {
            onShowToast("Holdings are disabled for this account", true)
            return
        }
        repository.refreshHoldingsNav { res ->
            res.onSuccess { count ->
                if (count > 0) {
                    repository.database?.let { onDatabaseMutated(it) }
                    onShowToast("Updated live AMFI NAV for $count holding(s)", false)
                } else {
                    onShowToast("No matching AMFI NAV quotes found — set Scheme Code in MF Trade", false)
                }
            }.onFailure { err ->
                onShowToast("NAV refresh failed: ${err.message}", true)
            }
        }
    }
}
