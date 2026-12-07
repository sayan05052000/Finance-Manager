package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.FinanceCoreRollup
import com.samiy.financemanager.core.QueuedMutationItem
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
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.abs
import kotlin.math.max

object DesktopUiMapper {
    private val fullMonthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    fun toSnapshot(
        db: DesktopDatabase,
        queuedItems: List<QueuedMutationItem>,
        version: Long,
        appVersion: String = "5.8"
    ): UiDatabaseSnapshot {
        val today = FinanceCoreMath.currentIstDate()
        val (cycYear, cycMonth) = FinanceCoreMath.cycleForDate(today)
        val prevYm = LocalDate.of(cycYear, cycMonth, 1).minusMonths(1)
        val startDate = LocalDate.of(cycYear, cycMonth, 6)
        val endDate = startDate.plusMonths(1).withDayOfMonth(5)
        val daysLeft = max(1, ChronoUnit.DAYS.between(today, endDate).toInt() + 1)

        val portfolio = FinanceCoreRollup.summarizePortfolio(db.holdings)
        val bankBal = db.totalBankBalance()
        val loanDebt = db.totalLoanDebt()
        val receivables = db.totalReceivables()
        val ledgers = db.totalLedgers()
        val ccDue = db.creditCardDueAmount()
        val ccPayBal = db.creditCardPaymentBalance()
        val uiLoans = db.loans.map {
            val resolvedOut = if (it.name.trim().equals("PAYMENT", true) && abs(it.outstanding) <= 0.005 && ccPayBal > 0.005) {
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
        val netWorth = FinanceCoreRollup.estimatedNetWorth(bankBal, portfolio.currentValuation, loanDebt)

        val sortedTxs = db.transactions.sortedWith(DesktopTransaction.DESC_COMPARATOR)
        var cycleSpend = 0.0
        var interestThisCycle = 0.0
        val currentMap = LinkedHashMap<String, Double>()
        val prevMap = LinkedHashMap<String, Double>()

        for (tx in sortedTxs) {
            val formatted = tx.formattedDate()
            val effAmt = tx.effectiveAmount()
            if (FinanceCoreMath.isTransactionInCycle(tx.year, tx.month, formatted, cycYear, cycMonth)) {
                if (tx.type.equals("Expense", true)) {
                    val spendAmt = if (tx.debitWithoutSign > 0) tx.debitWithoutSign else -effAmt
                    cycleSpend += spendAmt
                    val sub = tx.subCategory.ifBlank { tx.category.ifBlank { "General" } }
                    currentMap[sub] = (currentMap[sub] ?: 0.0) + spendAmt
                } else if (tx.subCategory.contains("Interest", true)) {
                    interestThisCycle += abs(effAmt)
                }
            } else if (FinanceCoreMath.isTransactionInCycle(tx.year, tx.month, formatted, prevYm.year, prevYm.monthValue)) {
                if (tx.type.equals("Expense", true)) {
                    val spendAmt = if (tx.debitWithoutSign > 0) tx.debitWithoutSign else -effAmt
                    val sub = tx.subCategory.ifBlank { tx.category.ifBlank { "General" } }
                    prevMap[sub] = (prevMap[sub] ?: 0.0) + spendAmt
                }
            }
        }

        val matchingBudget = db.budget.firstOrNull { it.year == cycYear && it.monthNumber == cycMonth }
        val budgetAmt = matchingBudget?.budget ?: 0.0
        val effectiveSpend = if (cycleSpend > 0) cycleSpend else (matchingBudget?.spend ?: 0.0)
        val remainder = if (budgetAmt > 0) budgetAmt - effectiveSpend else (matchingBudget?.remainder ?: -effectiveSpend)
        val perDay = if (daysLeft > 0) remainder / daysLeft else remainder

        val monthName = fullMonthNames[(cycMonth - 1).coerceIn(0, 11)]
        val currentCycle = UiCycleSummary(
            cycleName = "$monthName $cycYear",
            cycleMonth = monthName,
            cycleYear = cycYear,
            cycleMonthNumber = cycMonth,
            cycleStart = startDate.format(displayFmt),
            cycleEnd = endDate.format(displayFmt),
            daysLeft = daysLeft,
            budget = budgetAmt,
            totalSpend = effectiveSpend,
            remainder = remainder,
            canSpendPerDay = perDay,
            interestThisCycle = interestThisCycle,
            totalReceivables = receivables
        )

        val trackers = (currentMap.keys + prevMap.keys).distinct().map { sub ->
            val prevC = prevMap[sub] ?: 0.0
            val curC = currentMap[sub] ?: 0.0
            val dev = prevC - curC
            UiExpenseTracker(
                expenseType = "Expense",
                subCategory = sub,
                previousMonthCost = prevC,
                currentMonthCost = curC,
                deviation = abs(dev),
                isSaving = dev >= 0,
                isGood = dev >= 0
            )
        }.sortedByDescending { it.currentMonthCost }

        val uiCards = db.creditCards.map { c ->
            val dStr = c.formattedDueDate()
            val dLocal = FinanceCoreMath.parseFlexibleDate(dStr)
            val remDays = dLocal?.let { ChronoUnit.DAYS.between(today, it).toInt() }
            val isPaid = c.billedAmount <= 0 || c.status.equals("Paid", true)
            val overdue = !isPaid && remDays != null && remDays < 0
            val dueSoon = !isPaid && remDays != null && remDays in 0..5
            UiCreditCard(
                id = c.id,
                cardName = c.cardName,
                billedAmount = c.billedAmount,
                unbilledAmount = c.unbilledAmount,
                dueDate = dStr,
                lastPaid = DesktopDateHelper.formatDisplayDate(c.lastPaid),
                status = c.status,
                daysRemaining = remDays,
                isDueSoon = dueSoon,
                isOverdue = overdue
            )
        }

        val uiInsurance = db.insurance.map { p ->
            val matured = p.isFullyPaidOrMatured()
            val rem = p.daysRemaining()
            val overdue = !matured && rem != null && rem < 0
            val dueSoon = !matured && rem != null && rem in 0..15
            UiInsurance(
                policyNumber = p.policyNumber,
                birthDate = DesktopDateHelper.formatDisplayDate(p.birthDate),
                subCategory = p.subCategory,
                category = p.category,
                premiumAmount = p.premiumAmount,
                dueDate = p.dueDate,
                formattedDueDate = p.formattedDueDate(),
                lastPaid = p.lastPaid,
                formattedLastPaid = p.formattedLastPaid(),
                lastDate = p.lastDate,
                formattedLastDate = p.formattedLastDate(),
                installmentsRemaining = p.installmentsRemaining,
                sumAssured = p.sumAssured,
                notes = p.notes,
                daysRemaining = rem,
                isLicOrTataAia = p.isLicOrTataAia(),
                isDueSoon = dueSoon,
                isOverdue = overdue,
                isMatured = matured
            )
        }

        val reminders = buildList {
            uiCards.filter { it.isOverdue || it.isDueSoon }.forEach { c ->
                val tag = if (c.isOverdue) "OVERDUE (${abs(c.daysRemaining ?: 0)}d)" else "Due in ${c.daysRemaining ?: 0}d (${c.dueDate})"
                add(UiReminderItem("cc_${c.cardName}", c.cardName, "CARD", tag, c.billedAmount, cardRef = c))
            }
            uiInsurance.filter { it.isOverdue || it.isDueSoon }.forEach { pol ->
                val tag = if (pol.isOverdue) "OVERDUE (${abs(pol.daysRemaining ?: 0)}d)" else "Due in ${pol.daysRemaining ?: 0}d (${pol.formattedDueDate})"
                add(UiReminderItem("ins_${pol.policyNumber}", "${pol.subCategory} #${pol.policyNumber}", "POLICY", tag, pol.premiumAmount, policyRef = pol))
            }
        }

        val subCats = (db.categories.flatMap { listOf(it.name) + it.subCategories } +
            sortedTxs.mapNotNull { it.subCategory.ifBlank { null } })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val insGoal = db.healthAndLifeInsuranceGoal()
        val insFunded = insGoal?.let { db.calculateGoalBalance(it) } ?: 0.0
        val insTarget = insGoal?.targetAmount ?: 0.0

        return UiDatabaseSnapshot(
            version = version,
            appVersion = appVersion,
            estimatedNetWorth = netWorth,
            totalBankBalance = bankBal,
            totalHoldingsCurrent = portfolio.currentValuation,
            totalHoldingsInvested = portfolio.totalInvested,
            totalHoldingsOneDayChange = portfolio.oneDayGain,
            totalHoldingsOneDayPct = portfolio.oneDayGainPercent,
            totalHoldingsReturns = portfolio.totalReturns,
            totalHoldingsRoi = portfolio.totalReturnsRoi,
            afterTaxApprox = portfolio.afterTaxApprox,
            totalUnits = portfolio.totalUnits,
            latestNavDate = portfolio.latestNavDate,
            totalLoanDebt = loanDebt,
            totalReceivables = receivables,
            totalLedgers = ledgers,
            creditCardDueAmount = ccDue,
            creditCardPaymentBalance = ccPayBal,
            totalCardBilled = uiCards.sumOf { it.billedAmount },
            totalCardUnbilled = uiCards.sumOf { it.unbilledAmount },
            totalSipMonthly = db.totalSipMonthly(),
            totalAnnualInsurancePremiums = db.totalAnnualInsurancePremiums(),
            insuranceFundedAmount = insFunded,
            insuranceTargetAmount = insTarget,
            currentCycle = currentCycle,
            accounts = db.accounts.map { UiAccount(it.name, it.currentBalance) },
            loans = uiLoans,
            creditCards = uiCards,
            holdings = db.holdings.map { h ->
                UiHolding(
                    schemeName = h.schemeName,
                    category = h.category,
                    subCategory = h.subCategory,
                    savingsType = h.savingsType,
                    savingsCategory = h.savingsCategory,
                    units = h.units,
                    avgBuyingNav = h.avgBuyingNav,
                    investedValue = h.investedValue,
                    nav = h.nav,
                    formattedNavDate = h.formattedNavDate(),
                    currentValue = h.currentValue,
                    returns = h.returns,
                    absReturn = h.absReturn,
                    oneDayChange = h.oneDayChange,
                    oneDayChangePercent = h.oneDayChangePercent
                )
            },
            savingsBreakdown = portfolio.savingsTypeBreakdown.map { s ->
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
                .sortedByDescending { DesktopDateHelper.epochDay(it.formattedDate()) }
                .map { m ->
                    UiMfTransaction(
                        id = m.id,
                        syncId = m.syncId,
                        schemeName = m.schemeName,
                        schemeId = m.schemeId,
                        schemeCode = m.schemeCode,
                        date = m.date,
                        formattedDate = m.formattedDate(),
                        fundCategory = m.fundCategory,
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
                val fmtDate = tx.formattedDate()
                val effCycle = if (tx.year > 1900 && tx.month in 1..12) {
                    tx.year to tx.month
                } else {
                    FinanceCoreMath.parseFlexibleDate(fmtDate)?.let { FinanceCoreMath.cycleForDate(it) } ?: (cycYear to cycMonth)
                }
                val lbl = "${fullMonthNames[(effCycle.second - 1).coerceIn(0, 11)]} ${effCycle.first}"
                UiTransaction(
                    id = tx.id,
                    syncId = tx.syncId,
                    date = tx.date,
                    formattedDate = fmtDate,
                    epochDay = tx.epochDay(),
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
                    cycleYear = effCycle.first,
                    cycleMonth = effCycle.second,
                    cycleLabel = lbl,
                    description = tx.description,
                    taggedCreditCard = tx.taggedCreditCard,
                    isEffectingUnbilled = tx.isEffectingUnbilled,
                    ccOffsetTarget = tx.ccOffsetTarget,
                    syncState = tx.syncState
                )
            },
            budget = db.budget.map { b ->
                UiBudget(b.year, b.month, b.monthNumber, b.budget, b.spend, b.remainder, b.canSpendPerDay, b.investment)
            },
            expenseTracker = trackers,
            sips = db.sips.map { s ->
                UiSip(s.fundName, s.role, s.currentSip, s.currentMonth, s.currentStatus, s.nextSip, s.nextMonth, s.nextStatus, s.bankAccount, s.platform)
            },
            goals = db.goals.map { g ->
                val resolved = db.calculateGoalBalance(g)
                val pct = if (g.targetAmount > 0) (resolved / g.targetAmount) * 100.0 else g.achievedPercent
                UiGoal(g.name, g.targetAmount, g.currentAmount, resolved, pct, g.savingAllocationPercent, g.contributionJson, g.contributionSummary())
            },
            insurance = uiInsurance,
            allSubCategories = subCats,
            reminders = reminders,
            pendingQueueCount = queuedItems.size,
            pendingQueueItems = queuedItems
        )
    }

    fun nextMonthLabel(month: String?): String {
        val trimmed = month?.trim().orEmpty()
        if (trimmed.isEmpty()) return "Jan"
        val parts = trimmed.split(Regex("\\s+"))
        val monthPart = parts[0]
        var yearPart = if (parts.size > 1) parts[1].toIntOrNull() else null
        var idx = -1
        var isFull = false
        for (i in 0 until 12) {
            if (shortMonths[i].equals(monthPart, true)) { idx = i; isFull = false; break }
            if (fullMonthNames[i].equals(monthPart, true)) { idx = i; isFull = true; break }
        }
        if (idx == -1) idx = shortMonths.indexOfFirst { monthPart.lowercase(Locale.ROOT).startsWith(it.lowercase(Locale.ROOT)) }
        if (idx == -1) return "Jan"
        val nextIdx = (idx + 1) % 12
        val label = if (isFull) fullMonthNames[nextIdx] else shortMonths[nextIdx]
        return if (yearPart != null) {
            if (nextIdx == 0) yearPart += 1
            "$label $yearPart"
        } else label
    }
}

class DesktopUiActions(
    private val getDb: () -> DesktopDatabase,
    private val applyDb: (DesktopDatabase, String) -> Unit,
    private val onSyncRequested: (Boolean) -> Unit,
    private val onToggleDark: () -> Unit,
    private val onTogglePrivacy: () -> Unit,
    private val onShowToast: (String, Boolean) -> Unit,
    private val onStageUndoTx: (DesktopTransaction) -> Unit,
    private val repo: DesktopRepository
) : FinMngrUiActions {

    override fun onSync(force: Boolean): Unit = onSyncRequested(force)
    override fun onToggleTheme(): Unit = onToggleDark()
    override fun onTogglePrivacy(): Unit { this.onTogglePrivacy.invoke() }

    override fun onOpenAccountDialog() {
        val pending = repo.pendingMutationCount()
        onShowToast(
            if (pending > 0) "Desktop Local-First Cache • $pending queued change(s)"
            else "Connected to Live Google Sheets (AES-256 encrypted local cache)",
            false
        )
    }

    override fun onSaveTransaction(draft: TxDraft) {
        val db = getDb()
        val txMap = linkedMapOf<String, Any?>(
            "date" to draft.date,
            "type" to draft.type,
            "subCategory" to draft.subCategory,
            "account" to draft.account,
            "loans" to draft.loans,
            "credit" to draft.credit,
            "debitWithoutSign" to draft.debitWithoutSign,
            "debit" to draft.debit,
            "net" to draft.net,
            "description" to draft.description,
            "year" to draft.year,
            "month" to draft.month,
            "taggedCreditCard" to draft.taggedCreditCard,
            "isEffectingUnbilled" to draft.isEffectingUnbilled,
            "ccOffsetTarget" to draft.ccOffsetTarget
        )
        val existing = if (draft.existingId != 0L || draft.existingSyncId.isNotBlank()) {
            db.transactions.firstOrNull {
                (draft.existingSyncId.isNotBlank() && it.syncId == draft.existingSyncId) ||
                    (draft.existingId != 0L && it.id == draft.existingId)
            }
        } else null

        val updated = if (existing != null) {
            repo.stageEditTransaction(db, existing, txMap)
        } else {
            repo.stageAddTransaction(db, txMap)
        }
        applyDb(updated, if (existing != null) "Updated transaction (queued)" else "Added transaction (queued)")
    }

    override fun onDeleteTransaction(tx: UiTransaction) {
        val db = getDb()
        val target = db.transactions.firstOrNull {
            (tx.syncId.isNotBlank() && it.syncId == tx.syncId) || (tx.id != 0L && it.id == tx.id)
        } ?: return
        onStageUndoTx(target)
        val updated = repo.stageDeleteTransaction(db, target)
        applyDb(updated, "Deleted ${tx.subCategory.ifBlank { tx.type }}")
    }

    override fun onSortTransactionsByDate() {
        Thread {
            try {
                val sorted = repo.sortByDateASC()
                applyDb(sorted, "Sorted transactions by date ascending")
            } catch (e: Exception) {
                onShowToast("Sort failed: ${e.message}", true)
            }
        }.start()
    }

    override fun onAddMfTransaction(draft: MfTxDraft) {
        val raw = mapOf<String, Any?>(
            "schemeName" to draft.schemeName,
            "schemeCode" to draft.schemeCode,
            "schemeId" to draft.schemeId,
            "date" to draft.date,
            "fundCategory" to draft.fundCategory,
            "fundSubCategory" to draft.fundSubCategory,
            "platform" to draft.platform,
            "subCategory" to draft.subCategory,
            "folioNumber" to draft.folioNumber,
            "amount" to draft.amount,
            "actualInvested" to draft.actualInvested,
            "units" to draft.units,
            "nav" to draft.nav
        )
        val updated = repo.stageAddMfTransaction(getDb(), raw)
        applyDb(updated, "MF trade staged (${draft.schemeName})")
    }

    override fun onDeleteMfTransaction(tx: UiMfTransaction) {
        val db = getDb()
        val match = db.mutualFundTransactions.firstOrNull {
            (tx.syncId.isNotBlank() && it.syncId == tx.syncId) ||
                (it.id == tx.id && it.schemeName.equals(tx.schemeName, true) && abs(it.units - tx.units) <= 0.001)
        } ?: return
        val updated = repo.stageDeleteMfTransaction(db, match)
        applyDb(updated, "Deleted MF trade (${tx.schemeName})")
    }

    override fun onAdvanceSipCycle(sip: UiSip) {
        val curMonth = sip.nextMonth.ifBlank { DesktopUiMapper.nextMonthLabel(sip.currentMonth) }
        val curAmt = if (sip.nextSip > 0) sip.nextSip else sip.currentSip
        val nxtMonth = DesktopUiMapper.nextMonthLabel(curMonth)
        val payload = mapOf(
            "fundName" to sip.fundName,
            "role" to sip.role,
            "currentSip" to curAmt,
            "currentMonth" to curMonth,
            "currentStatus" to "Not Paid",
            "nextSip" to curAmt,
            "nextMonth" to nxtMonth,
            "nextStatus" to "Not Paid",
            "bankAccount" to sip.bankAccount,
            "platform" to sip.platform
        )
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "updateSip", "sip" to payload)) { d ->
            d.copy(sips = d.sips.map { s ->
                if (s.fundName.equals(sip.fundName, true)) {
                    s.copy(
                        currentMonth = curMonth,
                        currentSip = curAmt,
                        currentStatus = "Not Paid",
                        nextMonth = nxtMonth,
                        nextSip = curAmt,
                        nextStatus = "Not Paid"
                    )
                } else s
            })
        }
        applyDb(updated, "Advanced ${sip.fundName} to $curMonth")
    }

    override fun onUpdateSipStatus(sip: UiSip, whichMonth: String, status: String) {
        val updated = repo.stageRawAction(
            getDb(),
            mapOf("action" to "updateSipStatus", "fundName" to sip.fundName, "targetMonth" to whichMonth, "status" to status)
        ) { d ->
            d.copy(sips = d.sips.map { s ->
                if (s.fundName.equals(sip.fundName, true)) {
                    if (whichMonth == "next") s.copy(nextStatus = status) else s.copy(currentStatus = status)
                } else s
            })
        }
        applyDb(updated, "Updated ${sip.fundName} status → $status")
    }

    override fun onSaveSip(draft: SipDraft, isEdit: Boolean) {
        val map = mapOf(
            "fundName" to draft.fundName,
            "role" to draft.role,
            "currentSip" to draft.currentSip,
            "currentMonth" to draft.currentMonth,
            "currentStatus" to draft.currentStatus,
            "nextSip" to draft.nextSip,
            "nextMonth" to draft.nextMonth,
            "nextStatus" to draft.nextStatus,
            "bankAccount" to draft.bankAccount,
            "platform" to draft.platform
        )
        val actionName = if (isEdit) "updateSip" else "addSip"
        val updated = repo.stageRawAction(getDb(), mapOf("action" to actionName, "sip" to map)) { d ->
            if (isEdit) {
                d.copy(sips = d.sips.map { s ->
                    if (s.fundName.equals(draft.fundName, true)) {
                        s.copy(
                            role = draft.role,
                            currentSip = draft.currentSip,
                            currentStatus = draft.currentStatus,
                            nextSip = draft.nextSip,
                            nextStatus = draft.nextStatus,
                            bankAccount = draft.bankAccount,
                            platform = draft.platform
                        )
                    } else s
                })
            } else {
                d.copy(sips = d.sips + DesktopSip(
                    fundName = draft.fundName,
                    role = draft.role,
                    currentSip = draft.currentSip,
                    currentMonth = draft.currentMonth,
                    currentStatus = draft.currentStatus,
                    nextSip = draft.nextSip,
                    nextMonth = draft.nextMonth,
                    nextStatus = draft.nextStatus,
                    bankAccount = draft.bankAccount,
                    platform = draft.platform
                ))
            }
        }
        applyDb(updated, if (isEdit) "Updated SIP ${draft.fundName}" else "Added SIP ${draft.fundName}")
    }

    override fun onDeleteSip(fundName: String) {
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "deleteSip", "fundName" to fundName)) { d ->
            d.copy(sips = d.sips.filterNot { it.fundName.equals(fundName, true) })
        }
        applyDb(updated, "Removed SIP $fundName")
    }

    override fun onAddCreditCard(draft: CardDraft) {
        val map = mapOf(
            "cardName" to draft.cardName,
            "billedAmount" to draft.billedAmount,
            "unbilledAmount" to draft.unbilledAmount,
            "dueDate" to draft.dueDate,
            "status" to draft.status
        )
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "addCreditCard", "card" to map)) { d ->
            d.copy(creditCards = d.creditCards + DesktopCreditCard(
                cardName = draft.cardName,
                billedAmount = draft.billedAmount,
                unbilledAmount = draft.unbilledAmount,
                dueDate = draft.dueDate,
                status = draft.status
            ))
        }
        applyDb(updated, "Added card ${draft.cardName}")
    }

    override fun onUpdateCreditCard(draft: CardDraft) {
        val map = mapOf(
            "cardName" to draft.cardName,
            "billedAmount" to draft.billedAmount,
            "dueDate" to draft.dueDate
        )
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "updateCreditCard", "card" to map)) { d ->
            d.copy(creditCards = d.creditCards.map { c ->
                if (c.cardName.equals(draft.cardName, true)) {
                    c.copy(
                        billedAmount = draft.billedAmount,
                        dueDate = draft.dueDate,
                        status = if (draft.billedAmount > 0.01) "Unpaid" else "Paid"
                    )
                } else c
            })
        }
        applyDb(updated, "Updated card ${draft.cardName}")
    }

    override fun onMarkCardBilled(card: UiCreditCard) {
        val updated = repo.stageRawAction(
            getDb(),
            mapOf("action" to "markCreditCardBillGenerated", "card" to mapOf("cardName" to card.cardName, "unbilledAmount" to card.unbilledAmount))
        ) { d ->
            d.copy(creditCards = d.creditCards.map { c ->
                if (c.cardName.equals(card.cardName, true)) {
                    c.copy(billedAmount = c.billedAmount + c.unbilledAmount, unbilledAmount = 0.0, status = "Unpaid")
                } else c
            })
        }
        applyDb(updated, "Generated bill for ${card.cardName}")
    }

    override fun onMarkCardPaid(card: UiCreditCard) {
        val updated = repo.stageRawAction(
            getDb(),
            mapOf("action" to "markCreditCardPaid", "card" to mapOf("cardName" to card.cardName))
        ) { d ->
            d.copy(creditCards = d.creditCards.map { c ->
                if (c.cardName.equals(card.cardName, true)) c.copy(billedAmount = 0.0, status = "Paid") else c
            })
        }
        applyDb(updated, "Marked ${card.cardName} Paid")
    }

    override fun onSaveGoal(draft: GoalDraft) {
        val db = getDb()
        val candidate = DesktopGoal(
            name = draft.name,
            targetAmount = draft.targetAmount,
            currentAmount = draft.currentAmount,
            contributionJson = draft.contributionJson
        )
        val allocErr = FinanceCoreRollup.validateGoalAllocations(
            newGoal = candidate,
            existingGoals = db.goals.filterNot { it.name.equals(draft.oldName ?: draft.name, true) }
        )
        if (allocErr != null) {
            onShowToast(allocErr, true)
            return
        }
        val map = mapOf(
            "name" to draft.name,
            "targetAmount" to draft.targetAmount,
            "currentAmount" to draft.currentAmount,
            "contributionJson" to draft.contributionJson
        )
        val isEdit = !draft.oldName.isNullOrBlank()
        val payload = if (isEdit) {
            mapOf("action" to "updateGoal", "oldName" to draft.oldName, "goal" to map)
        } else {
            mapOf("action" to "addGoal", "goal" to map)
        }
        val updated = repo.stageRawAction(db, payload) { d ->
            if (isEdit) {
                d.copy(goals = d.goals.map { g ->
                    if (g.name.equals(draft.oldName, true)) candidate else g
                })
            } else {
                d.copy(goals = d.goals + candidate)
            }
        }
        applyDb(updated, if (isEdit) "Updated goal ${draft.name}" else "Added goal ${draft.name}")
    }

    override fun onDeleteGoal(goalName: String) {
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "deleteGoal", "name" to goalName)) { d ->
            d.copy(goals = d.goals.filterNot { it.name.equals(goalName, true) })
        }
        applyDb(updated, "Deleted goal $goalName")
    }

    override fun onAddPolicy(draft: PolicyDraft) {
        val map = mapOf(
            "policyNumber" to draft.policyNumber,
            "birthDate" to draft.birthDate,
            "subCategory" to draft.subCategory,
            "category" to draft.category,
            "premiumAmount" to draft.premiumAmount,
            "dueDate" to draft.dueDate,
            "lastPaid" to draft.lastPaid,
            "lastDate" to draft.lastDate,
            "sumAssured" to draft.sumAssured,
            "notes" to draft.notes
        )
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "addPolicy", "policy" to map)) { d ->
            d.copy(insurance = d.insurance + DesktopInsurance(
                policyNumber = draft.policyNumber,
                birthDate = draft.birthDate,
                subCategory = draft.subCategory,
                category = draft.category,
                premiumAmount = draft.premiumAmount,
                dueDate = draft.dueDate,
                lastPaid = draft.lastPaid,
                lastDate = draft.lastDate,
                sumAssured = draft.sumAssured,
                notes = draft.notes
            ))
        }
        applyDb(updated, "Added policy #${draft.policyNumber}")
    }

    override fun onUpdatePolicy(draft: PolicyDraft) {
        val map = mapOf(
            "policyNumber" to draft.policyNumber,
            "lastPaid" to draft.lastPaid,
            "dueDate" to draft.dueDate,
            "installmentsRemaining" to draft.installmentsRemaining
        )
        val updated = repo.stageRawAction(getDb(), mapOf("action" to "updatePolicy", "policy" to map)) { d ->
            d.copy(insurance = d.insurance.map { p ->
                if (p.policyNumber.equals(draft.policyNumber, true)) {
                    p.copy(
                        lastPaid = draft.lastPaid,
                        dueDate = draft.dueDate,
                        installmentsRemaining = draft.installmentsRemaining.ifBlank { p.installmentsRemaining }
                    )
                } else p
            })
        }
        applyDb(updated, "Updated policy #${draft.policyNumber}")
    }

    override fun onDiscardQueueItem(category: String, index: Int) {
        if (repo.discardQueuedItem(category, index)) {
            onShowToast("Discarded queued edit", false)
            applyDb(getDb(), "Discarded queued edit")
        }
    }

    override fun onClearQueue() {
        repo.clearAllQueued()
        applyDb(getDb(), "Cleared offline queue")
    }

    override fun onCopyText(text: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            onShowToast("Copied to clipboard", false)
        }
    }

    override fun onHapticTick() = Unit
    override fun onHapticConfirm() = Unit

    override fun onExportCsv(defaultFileName: String, headers: List<String>, rows: List<List<String>>) {
        val chooser = JFileChooser().apply {
            selectedFile = File(defaultFileName)
            fileFilter = FileNameExtensionFilter("CSV files (*.csv)", "csv")
        }
        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            runCatching {
                chooser.selectedFile.bufferedWriter().use { w ->
                    fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
                    w.write(headers.joinToString(",") { esc(it) })
                    w.newLine()
                    rows.forEach { row ->
                        w.write(row.joinToString(",") { esc(it) })
                        w.newLine()
                    }
                }
                onShowToast("Exported ${rows.size} rows to ${chooser.selectedFile.name}", false)
            }.onFailure { err ->
                onShowToast("CSV export failed: ${err.message}", true)
            }
        }
    }
}
