package com.samiy.financemanager.ui.model

import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.core.SyncProtocol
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

    fun combinePairedTransactions(transactions: List<UiTransaction>): List<UiTransaction> {
        val bySyncId = transactions.associateBy { it.syncId }
        return transactions.mapNotNull { tx ->
            val sourceSyncId = SyncProtocol.sourceSyncIdForDestination(tx.syncId)
            if (sourceSyncId != null && sourceSyncId in bySyncId) return@mapNotNull null
            val destination = if (sourceSyncId == null && tx.syncId.isNotBlank()) {
                bySyncId[SyncProtocol.destinationSyncId(tx.syncId)]
            } else {
                null
            }
            if (destination == null) tx else tx.copy(
                destinationAccount = destination.account,
                destinationLoans = destination.loans,
                destinationTaggedCreditCard = destination.taggedCreditCard,
                destinationIsEffectingUnbilled = destination.isEffectingUnbilled
            )
        }
    }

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
        fallbackCycleMonth: Int,
        cycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY
    ): Triple<Int, Int, String> {
        val cleanStartDay = FinanceCoreMath.sanitizeCycleStartDay(cycleStartDay)
        val parsed = FinanceCoreMath.parseFlexibleDate(formattedDate)
        val fromDate = parsed?.let { FinanceCoreMath.cycleForDate(it, cleanStartDay) }
        val needsFallback = year <= 1900 || month !in 1..12 || cleanStartDay != FinanceCoreMath.DEFAULT_CYCLE_START_DAY
        val cYear = when {
            needsFallback && fromDate != null -> fromDate.first
            year > 1900 -> year
            fromDate != null -> fromDate.first
            else -> fallbackCycleYear
        }
        val cMonth = when {
            needsFallback && fromDate != null -> fromDate.second
            month in 1..12 -> month
            fromDate != null -> fromDate.second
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

    fun filterMfTransactions(
        transactions: List<UiMfTransaction>,
        categoryFilter: String,
        subCategoryFilter: String,
        schemeFilter: String,
        typeFilter: String
    ): List<UiMfTransaction> = transactions.filter { tx ->
        val categoryMatches = categoryFilter.isBlank() || tx.fundCategory.equals(categoryFilter, ignoreCase = true)
        val subCategoryMatches = subCategoryFilter.isBlank() || tx.subCategory.equals(subCategoryFilter, ignoreCase = true)
        val schemeMatches = schemeFilter.isBlank() || tx.schemeName.equals(schemeFilter, ignoreCase = true)
        val typeMatches = when (typeFilter) {
            "Buy" -> !tx.isRedeem
            "Redeem" -> tx.isRedeem
            else -> true
        }
        categoryMatches && subCategoryMatches && schemeMatches && typeMatches
    }

    fun findMfHoldingForScheme(
        holdings: List<UiHolding>,
        schemeName: String,
        preferredSubCategory: String
    ): UiHolding? {
        val sameScheme = holdings.filter {
            it.schemeName.trim().equals(schemeName.trim(), ignoreCase = true)
        }
        return sameScheme.firstOrNull {
            preferredSubCategory.isNotBlank() &&
                it.savingsType.equals(preferredSubCategory, ignoreCase = true)
        } ?: sameScheme.firstOrNull()
    }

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
        val q = query.trim()
        val filtered = transactions.filter { tx ->
            val cycleOk = when (cycleFilter) {
                "All Cycles" -> true
                "Active Cycle" -> tx.cycleYear == cycYear && tx.cycleMonth == cycMonth
                else -> tx.cycleLabel.equals(cycleFilter, true)
            }
            val typeOk = typeFilter == "All Types" || tx.type.equals(typeFilter, true)
            val sourceOk = sourceFilter == "All Sources" ||
                tx.account.equals(sourceFilter, true) ||
                tx.loans.equals(sourceFilter, true) ||
                tx.destinationAccount.equals(sourceFilter, true) ||
                tx.destinationLoans.equals(sourceFilter, true)
            val subOk = subCatFilter == "All Categories" || tx.subCategory.equals(subCatFilter, true)
            val qOk = q.isEmpty() || tx.matchesQuery(q)
            cycleOk && typeOk && sourceOk && subOk && qOk
        }
        var totalSpend = 0.0
        var totalCredits = 0.0
        for (tx in filtered) {
            if (tx.isExpense) {
                totalSpend += if (tx.debit != 0.0) -tx.debit else tx.debitWithoutSign
            } else if (tx.type.trim().equals("Income", ignoreCase = true) && tx.effectiveAmount > 0) {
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

    private val shortMonths = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /**
     * Converts a `dd/MM/yyyy` ledger date into a human-friendly heading such as
     * `TODAY • 29 DEC`, `YESTERDAY • 28 DEC`, or `26 DEC` (adding year when not current year).
     */
    fun humanDateHeading(formattedDate: String, todayIst: java.time.LocalDate = java.time.LocalDate.now()): String {
        val raw = formattedDate.trim()
        if (raw.isEmpty()) return "UNDATED"
        val parts = raw.split('/')
        if (parts.size != 3) return raw.uppercase()
        val d = parts[0].toIntOrNull() ?: return raw.uppercase()
        val m = parts[1].toIntOrNull() ?: return raw.uppercase()
        val y = parts[2].toIntOrNull() ?: return raw.uppercase()
        if (m !in 1..12 || d !in 1..31) return raw.uppercase()
        val shortDate = if (y == todayIst.year) {
            "$d ${shortMonths[m - 1].uppercase()}"
        } else {
            "$d ${shortMonths[m - 1].uppercase()} $y"
        }
        val parsed = runCatching { java.time.LocalDate.of(y, m, d) }.getOrNull() ?: return shortDate
        return when (parsed) {
            todayIst -> "TODAY • $shortDate"
            todayIst.minusDays(1) -> "YESTERDAY • $shortDate"
            else -> shortDate
        }
    }
}

data class LedgerFilterResult(
    val transactions: List<UiTransaction>,
    val totalSpend: Double,
    val totalCredits: Double
)
