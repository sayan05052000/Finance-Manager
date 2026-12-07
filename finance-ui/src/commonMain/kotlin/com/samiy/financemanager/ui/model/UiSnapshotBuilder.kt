package com.samiy.financemanager.ui.model

import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.QueuedMutationItem
import kotlin.math.abs

/**
 * Shared snapshot post-processing and derived metrics builder used by both Android and Windows
 * Compose adapters so cycle reminders, PAYMENT card injection, subcategory indexing, and ledger
 * filtering stay identical across platforms.
 */
object UiSnapshotBuilder {
    val FULL_MONTH_NAMES: List<String> = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun injectPaymentBalanceLoan(loans: List<UiLoan>, creditCardPaymentBalance: Double): List<UiLoan> {
        val mapped = loans.map { loan ->
            val resolvedOut = if (
                loan.name.trim().equals("PAYMENT", ignoreCase = true) &&
                abs(loan.outstanding) <= 0.005 &&
                creditCardPaymentBalance > 0.005
            ) {
                creditCardPaymentBalance
            } else {
                loan.outstanding
            }
            if (resolvedOut == loan.outstanding) loan else loan.copy(outstanding = resolvedOut)
        }
        return if (creditCardPaymentBalance > 0.005 && mapped.none { it.name.trim().equals("PAYMENT", ignoreCase = true) }) {
            mapped + UiLoan("PAYMENT", creditCardPaymentBalance, 0.0, false)
        } else {
            mapped
        }
    }

    fun buildReminders(creditCards: List<UiCreditCard>, insurance: List<UiInsurance>): List<UiReminderItem> = buildList {
        creditCards.filter { !it.isPaid && (it.isOverdue || it.isDueSoon) }.forEach { c ->
            val rem = c.daysRemaining ?: 0
            val tag = if (c.isOverdue) "OVERDUE (${abs(rem)}d)" else "Due in ${rem}d (${c.dueDate})"
            add(UiReminderItem("cc_${c.cardName}", c.cardName, "CARD", tag, c.billedAmount, cardRef = c))
        }
        insurance.filter { it.isLicOrTataAia && !it.isMatured && (it.isOverdue || it.isDueSoon) }.forEach { p ->
            val rem = p.daysRemaining ?: 0L
            val tag = if (p.isOverdue) "OVERDUE (${abs(rem)}d)" else "Due in ${rem}d (${p.formattedDueDate})"
            add(UiReminderItem("ins_${p.policyNumber}", "${p.subCategory} #${p.policyNumber}", "POLICY", tag, p.premiumAmount, policyRef = p))
        }
    }

    fun resolveTransactionCycle(
        year: Int,
        month: Int,
        formattedDate: String,
        fallbackCycleYear: Int,
        fallbackCycleMonth: Int
    ): Triple<Int, Int, String> {
        val needsFallback = year <= 1900 || month !in 1..12
        val fallback = if (needsFallback) {
            FinanceCoreMath.parseFlexibleDate(formattedDate)?.let { FinanceCoreMath.cycleForDate(it) }
        } else null
        val cYear = when {
            year > 1900 -> year
            fallback != null -> fallback.first
            else -> fallbackCycleYear
        }
        val cMonth = when {
            month in 1..12 -> month
            fallback != null -> fallback.second
            else -> fallbackCycleMonth
        }
        val label = "${FULL_MONTH_NAMES[(cMonth - 1).coerceIn(0, 11)]} $cYear"
        return Triple(cYear, cMonth, label)
    }

    fun collectDistinctSubCategories(
        categoryNames: List<String>,
        subCategoriesFromMaster: List<String>,
        transactions: List<UiTransaction>
    ): List<String> = (
        categoryNames +
            subCategoriesFromMaster +
            transactions.mapNotNull { it.subCategory.ifBlank { null } }
        )
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()

    fun filterLedgerTransactions(
        transactions: List<UiTransaction>,
        query: String,
        cycleFilter: String,
        typeFilter: String,
        sourceFilter: String,
        subCatFilter: String,
        cycYear: Int,
        cycMonth: Int
    ): LedgerFilterResult {
        val q = query.trim().lowercase()
        val filtered = transactions.filter { tx ->
            val cycleOk = when (cycleFilter) {
                "All Cycles" -> true
                "Active Cycle" -> tx.cycleYear == cycYear && tx.cycleMonth == cycMonth
                else -> tx.cycleLabel.equals(cycleFilter, true)
            }
            val typeOk = typeFilter == "All Types" || tx.type.equals(typeFilter, true)
            val sourceOk = sourceFilter == "All Sources" ||
                tx.account.equals(sourceFilter, true) ||
                tx.loans.equals(sourceFilter, true)
            val subOk = subCatFilter == "All Categories" || tx.subCategory.equals(subCatFilter, true)
            val qOk = q.isEmpty() ||
                tx.subCategory.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.account.lowercase().contains(q) ||
                tx.loans.lowercase().contains(q) ||
                tx.taggedCreditCard.lowercase().contains(q) ||
                tx.formattedDate.contains(q) ||
                tx.effectiveAmount.toString().contains(q)
            cycleOk && typeOk && sourceOk && subOk && qOk
        }
        var totalSpend = 0.0
        var totalCredits = 0.0
        for (tx in filtered) {
            if (tx.isExpense) {
                totalSpend += if (tx.debit != 0.0) -tx.debit else tx.debitWithoutSign
            } else if (tx.effectiveAmount > 0) {
                totalCredits += tx.effectiveAmount
            }
        }
        return LedgerFilterResult(
            transactions = filtered,
            totalSpend = totalSpend,
            totalCredits = totalCredits
        )
    }

    fun emptySnapshot(version: Long, appVersion: String, queuedItems: List<QueuedMutationItem>): UiDatabaseSnapshot =
        UiDatabaseSnapshot(
            version = version,
            appVersion = appVersion,
            pendingQueueCount = queuedItems.size,
            pendingQueueItems = queuedItems
        )
}

data class LedgerFilterResult(
    val transactions: List<UiTransaction>,
    val totalSpend: Double,
    val totalCredits: Double
)
