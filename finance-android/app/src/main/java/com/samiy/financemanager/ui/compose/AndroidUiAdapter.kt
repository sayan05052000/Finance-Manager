package com.samiy.financemanager.ui.compose

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.FinanceCoreRollup
import com.samiy.financemanager.core.QueuedMutationItem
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
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.SipHelper
import com.samiy.financemanager.util.ThemeManager
import com.samiy.financemanager.widget.BudgetWidgetProvider
import kotlin.math.abs

object AndroidUiMapper {
    private val fullMonthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun toSnapshot(
        db: FinanceDatabase?,
        queuedItems: List<QueuedMutationItem>,
        version: Long,
        appVersion: String = BuildConfig.VERSION_NAME
    ): UiDatabaseSnapshot {
        if (db == null) {
            return UiDatabaseSnapshot(
                version = version,
                appVersion = appVersion,
                pendingQueueCount = queuedItems.size,
                pendingQueueItems = queuedItems
            )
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

        val reminders = buildList {
            uiCards.filter { !it.isPaid && (it.isOverdue || it.isDueSoon) }.forEach { c ->
                val rem = c.daysRemaining ?: 0
                val tag = if (c.isOverdue) "OVERDUE (${abs(rem)}d)" else "Due in ${rem}d (${c.dueDate})"
                add(UiReminderItem("cc_${c.cardName}", c.cardName, "CARD", tag, c.billedAmount, cardRef = c))
            }
            uiPolicies.filter { it.isLicOrTataAia && !it.isMatured && (it.isOverdue || it.isDueSoon) }.forEach { p ->
                val rem = p.daysRemaining ?: 0L
                val tag = if (p.isOverdue) "OVERDUE (${abs(rem)}d)" else "Due in ${rem}d (${p.formattedDueDate})"
                add(UiReminderItem("ins_${p.policyNumber}", "${p.subCategory} #${p.policyNumber}", "POLICY", tag, p.premiumAmount, policyRef = p))
            }
        }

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

        val insGoal = db.healthAndLifeInsuranceGoal
        val insFunded = insGoal?.let { FinanceCoreRollup.calculateGoalBalance(it, db.accounts, db.holdings) } ?: 0.0
        val insTarget = insGoal?.targetAmount ?: 0.0

        val curUnits = if (pf.totalUnits > 0) pf.totalUnits else db.holdings.sumOf { it.units }
        val ccPayBal = db.creditCardPaymentBalance
        val uiLoans = db.loans.map {
            val resolvedOut = if (it.name.trim().equals("PAYMENT", true) && kotlin.math.abs(it.outstanding) <= 0.005 && ccPayBal > 0.005) {
                ccPayBal
            } else {
                it.outstanding
            }
            UiLoan(it.name, resolvedOut, it.interestRate, it.isDebt)
        }.let { mapped ->
            if (ccPayBal > 0.005 && mapped.none { it.name.trim().equals("PAYMENT", true) }) {
                mapped + UiLoan("PAYMENT", ccPayBal, 0.0, false)
            } else mapped
        }

        return UiDatabaseSnapshot(
            version = version,
            appVersion = appVersion,
            estimatedNetWorth = db.estimatedNetWorth,
            totalBankBalance = db.totalBankBalance,
            totalHoldingsCurrent = pf.currentValuation,
            totalHoldingsInvested = pf.totalInvested,
            totalHoldingsOneDayChange = pf.oneDayGain,
            totalHoldingsOneDayPct = pf.oneDayGainPercent,
            totalHoldingsReturns = pf.totalReturns,
            totalHoldingsRoi = pf.totalReturnsRoi,
            afterTaxApprox = pf.afterTaxApprox,
            totalUnits = curUnits,
            latestNavDate = DateTimeHelper.formatDisplayDate(pf.latestNavDate),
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
            holdings = db.holdings.map { h ->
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
            savingsBreakdown = pf.savingsTypeBreakdown.map { s ->
                UiSavingsBreakdown(
                    name = s.name,
                    holdingsCount = s.holdingsCount,
                    currentValuation = s.currentValuation,
                    investedValue = s.investedValue,
                    oneDayChange = s.oneDayChange,
                    oneDayChangePercent = s.oneDayChangePercent
                )
            },
            mutualFundTransactions = db.mutualFundTransactions
                .sortedByDescending {
                    val f = it.formattedDate
                    FinanceCoreMath.parseFlexibleDate(f)?.toEpochDay() ?: 0L
                }
                .map { m ->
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
            transactions = sortedTxs.map { tx ->
                val fmtDate = tx.formattedDate
                val needsCycleFallback = tx.year <= 1900 || tx.month !in 1..12
                val fallbackCycle = if (needsCycleFallback) {
                    FinanceCoreMath.parseFlexibleDate(fmtDate)?.let { FinanceCoreMath.cycleForDate(it) }
                } else null
                val cYear = when {
                    tx.year > 1900 -> tx.year
                    fallbackCycle != null -> fallbackCycle.first
                    else -> cyc.cycleYear
                }
                val cMonth = when {
                    tx.month in 1..12 -> tx.month
                    fallbackCycle != null -> fallbackCycle.second
                    else -> cyc.cycleMonthNumber
                }
                val lbl = "${fullMonthNames[(cMonth - 1).coerceIn(0, 11)]} $cYear"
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
            },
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
    private val onTogglePrivacyUi: () -> Unit,
    private val onOpenAuthDialogUi: () -> Unit,
    private val onShowToast: (String, Boolean) -> Unit,
    private val onDatabaseMutated: (FinanceDatabase?) -> Unit = {},
    private val onRefreshQueueUi: () -> Unit,
    private val onStageUndoTx: (Transaction) -> Unit,
    private val onRequestHapticTick: () -> Unit,
    private val onRequestHapticConfirm: () -> Unit,
    private val onLaunchCsvSave: (fileName: String, csvContent: String) -> Unit
) : FinMngrUiActions {

    private fun cb(successMsg: String): FinanceRepository.DataCallback = object : FinanceRepository.DataCallback {
        override fun onLoaded(db: FinanceDatabase?) {
            BudgetWidgetProvider.requestWidgetUpdate(context)
            onDatabaseMutated(db)
            onRefreshQueueUi()
            onShowToast(successMsg, false)
        }

        override fun onError(error: String?) {
            onShowToast(error ?: "Operation failed", true)
        }
    }

    override fun onSync(force: Boolean) = onSyncRequested(force)
    override fun onToggleTheme() = onToggleThemeUi()
    override fun onTogglePrivacy() = onTogglePrivacyUi()
    override fun onOpenAccountDialog() = onOpenAuthDialogUi()

    override fun onSaveTransaction(draft: TxDraft) {
        val model = Transaction().apply {
            id = draft.existingId
            syncId = draft.existingSyncId
            date = draft.date
            type = draft.type
            subCategory = draft.subCategory
            account = draft.account
            loans = draft.loans
            credit = draft.credit
            debitWithoutSign = draft.debitWithoutSign
            debit = draft.debit
            net = draft.net
            description = draft.description
            year = draft.year
            month = draft.month
            taggedCreditCard = draft.taggedCreditCard
            isEffectingUnbilled = draft.isEffectingUnbilled
            ccOffsetTarget = draft.ccOffsetTarget
        }
        val isEdit = draft.existingId != 0L || draft.existingSyncId.isNotBlank()
        if (isEdit) {
            repository.editTransaction(model, cb("Updated transaction (queued)"))
        } else {
            repository.addTransaction(model, cb("Added transaction (queued)"))
        }
    }

    override fun onDeleteTransaction(tx: UiTransaction) {
        val db = repository.database ?: return
        val existing = db.transactions.firstOrNull {
            (tx.id != 0L && it.id == tx.id) || (tx.syncId.isNotBlank() && it.syncId == tx.syncId)
        }
        if (existing != null) onStageUndoTx(existing)
        repository.deleteTransaction(tx.id, cb("Deleted ${tx.subCategory.ifBlank { tx.type }}"))
    }

    override fun onSortTransactionsByDate() {
        repository.sortTransactionsByDate(cb("Sorted transactions by date ascending"))
    }

    override fun onAddMfTransaction(draft: MfTxDraft) {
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
}
