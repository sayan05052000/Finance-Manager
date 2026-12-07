package com.samiy.financemanager.data

import android.content.Context
import com.google.gson.JsonObject
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.util.DateTimeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/**
 * Pure optimistic state-mutation helpers extracted from FinanceRepository so
 * balance deltas, credit card offsets, mutual fund holding deltas, and merge rules
 * remain cohesive, testable, and aligned with `:finance-core`.
 */
object OptimisticDatabaseMutator {

    @JvmStatic
    fun computeTransactionNet(tx: Transaction?): Double {
        if (tx == null) return 0.0
        val creditPart = if (tx.credit > 0) tx.credit else 0.0
        val debitPart = when {
            tx.debit != 0.0 -> tx.debit
            tx.debitWithoutSign > 0 -> -tx.debitWithoutSign
            else -> 0.0
        }
        return creditPart + debitPart
    }

    @JvmStatic
    fun resolveTransactionEntity(tx: Transaction?): String {
        if (tx == null) return ""
        val acc = tx.account?.trim().orEmpty()
        return if (acc.isNotEmpty()) acc else tx.loans?.trim().orEmpty()
    }

    @JvmStatic
    fun updateEntityBalance(targetDb: FinanceDatabase?, entityName: String?, delta: Double) {
        val name = entityName?.trim().orEmpty()
        if (targetDb == null || name.isEmpty() || delta == 0.0) return
        targetDb.accounts?.forEach { a ->
            if (a != null && a.name != null && a.name.trim().equals(name, ignoreCase = true)) {
                a.currentBalance = round((a.currentBalance + delta) * 100.0) / 100.0
                return
            }
        }
        targetDb.loans?.forEach { l ->
            if (l != null && l.name != null && l.name.trim().equals(name, ignoreCase = true)) {
                l.outstanding = round((l.outstanding + delta) * 100.0) / 100.0
                return
            }
        }
    }

    /**
     * Applies optimistic balance delta to Account and Loan entities referenced by a transaction
     * so offline loans (including PAYMENT and CREDIT CARD) stay accurate before Sheets sync.
     * When both an Account and a Loan are set on the same row (e.g. transfer from Bank to PAYMENT),
     * Account receives `netDelta` while Loan receives the opposite counterparty delta (`-netDelta`).
     */
    @JvmStatic
    fun applyTransactionEntityBalances(targetDb: FinanceDatabase?, tx: Transaction?, netDelta: Double) {
        if (targetDb == null || tx == null || netDelta == 0.0) return
        val acc = tx.account?.trim().orEmpty()
        val loan = tx.loans?.trim().orEmpty()
        if (acc.isNotEmpty()) {
            updateEntityBalance(targetDb, acc, netDelta)
        }
        if (loan.isNotEmpty() && !loan.equals(acc, ignoreCase = true)) {
            val loanDelta = if (acc.isNotEmpty()) -netDelta else netDelta
            updateEntityBalance(targetDb, loan, loanDelta)
        }
    }

    @JvmStatic
    fun buildBatchTransactionJson(tx: Transaction, op: String): JsonObject {
        val txObj = JsonObject()
        txObj.addProperty("op", op)
        if (tx.id != 0L) txObj.addProperty("id", tx.id)
        txObj.addProperty("syncId", tx.syncId ?: "")
        txObj.addProperty("syncUpdatedAt", tx.syncUpdatedAt ?: "")
        txObj.addProperty("date", tx.date ?: "")
        if (tx.credit != 0.0) txObj.addProperty("credit", tx.credit)
        else if ("edit" == op) txObj.addProperty("credit", 0)
        else txObj.addProperty("credit", "")

        if (tx.debitWithoutSign != 0.0) txObj.addProperty("debitWithoutSign", tx.debitWithoutSign)
        else if ("edit" == op) txObj.addProperty("debitWithoutSign", 0)
        else txObj.addProperty("debitWithoutSign", "")

        if (tx.debit != 0.0) txObj.addProperty("debit", tx.debit)
        else if (tx.debitWithoutSign != 0.0) txObj.addProperty("debit", -abs(tx.debitWithoutSign))
        else if ("edit" == op) txObj.addProperty("debit", 0)
        else txObj.addProperty("debit", "")

        if (tx.net != 0.0) txObj.addProperty("net", tx.net)
        else if ("edit" == op) txObj.addProperty("net", 0)
        else txObj.addProperty("net", "")

        if (tx.remainder != 0.0) txObj.addProperty("remainder", tx.remainder)
        else if ("edit" != op) txObj.addProperty("remainder", "")

        txObj.addProperty("type", tx.type ?: "")
        txObj.addProperty("category", "")
        txObj.addProperty("subCategory", tx.subCategory ?: "")
        txObj.addProperty("account", tx.account ?: "")
        txObj.addProperty("loans", tx.loans ?: "")
        txObj.addProperty("year", tx.year)
        txObj.addProperty("month", tx.month)
        val tagged = tx.taggedCreditCard?.trim().orEmpty()
        if (tagged.isNotEmpty()) {
            txObj.addProperty("taggedCreditCard", tagged)
        } else if ("edit" == op) {
            txObj.addProperty("taggedCreditCard", "")
        }
        txObj.addProperty("isEffectingUnbilled", tx.isOffsetUnbilled)
        val offset = tx.ccOffsetTarget?.trim().orEmpty()
        if (offset.isNotEmpty()) {
            txObj.addProperty("ccOffsetTarget", offset)
        }
        return txObj
    }

    @JvmStatic
    fun findMatchingHoldingForMfTx(currentDb: FinanceDatabase?, mfTx: MutualFundTransaction?): Holding? {
        val holdings = currentDb?.holdings ?: return null
        if (mfTx == null) return null
        val tCode = mfTx.schemeCode?.trim().orEmpty()
        val tId = mfTx.schemeId?.trim().orEmpty()
        val tName = mfTx.schemeName?.trim().orEmpty()
        val tSavings = mfTx.subCategory?.trim().orEmpty()
        val tPlatform = mfTx.platform?.trim().orEmpty()

        fun schemeMatches(h: Holding): Boolean =
            (tCode.isNotEmpty() && h.schemeCode?.trim().equals(tCode, ignoreCase = true)) ||
                (tId.isNotEmpty() && h.schemeId?.trim().equals(tId, ignoreCase = true)) ||
                (tName.isNotEmpty() && h.schemeName?.trim().equals(tName, ignoreCase = true))

        for (h in holdings) {
            if (h == null || !schemeMatches(h)) continue
            val bucketMatch = tSavings.isEmpty() || h.savingsType.isNullOrBlank() || h.savingsType.trim().equals(tSavings, ignoreCase = true)
            val platMatch = tPlatform.isEmpty() || h.source.isNullOrBlank() || h.source.trim().equals(tPlatform, ignoreCase = true)
            if (bucketMatch && platMatch) return h
        }
        return holdings.firstOrNull { it != null && schemeMatches(it) }
    }

    @JvmStatic
    fun applyMfTxEffectToHoldings(currentDb: FinanceDatabase?, mfTx: MutualFundTransaction?, reverse: Boolean) {
        if (currentDb == null || mfTx == null) return
        if (currentDb.holdings == null) currentDb.holdings = ArrayList()
        val deltaUnits = if (reverse) -mfTx.units else mfTx.units
        if (abs(deltaUnits) <= 0.00001) return

        val txCost = when {
            mfTx.actualInvested > 0 -> mfTx.actualInvested
            mfTx.amount != 0.0 -> abs(mfTx.amount)
            else -> abs(mfTx.units) * mfTx.nav
        }
        val matched = findMatchingHoldingForMfTx(currentDb, mfTx)
        if (matched != null) {
            val delta = FinanceCoreMath.computeMfHoldingDelta(
                prevUnits = matched.units,
                prevInvested = matched.investedValue,
                holdingNav = matched.nav,
                holdingAvgNav = matched.avgBuyingNav,
                holdingCurrentValue = matched.currentValue,
                deltaUnits = deltaUnits,
                txCost = txCost,
                txNav = mfTx.nav,
                reverse = reverse
            )
            if (delta.removeHolding) {
                currentDb.holdings.remove(matched)
                return
            }
            matched.units = delta.units
            matched.investedValue = delta.investedValue
            matched.avgBuyingNav = delta.avgBuyingNav
            matched.currentValue = delta.currentValue
            matched.returns = delta.returns
            matched.absReturn = delta.absReturn
        } else if (deltaUnits > 0.0001) {
            val delta = FinanceCoreMath.computeMfHoldingDelta(
                prevUnits = 0.0,
                prevInvested = 0.0,
                holdingNav = mfTx.nav,
                holdingAvgNav = 0.0,
                holdingCurrentValue = 0.0,
                deltaUnits = deltaUnits,
                txCost = txCost,
                txNav = mfTx.nav,
                reverse = reverse
            )
            val h = Holding().apply {
                schemeName = mfTx.schemeName ?: ""
                schemeCode = mfTx.schemeCode ?: ""
                schemeId = mfTx.schemeId ?: ""
                category = mfTx.fundCategory ?: "Equity"
                subCategory = mfTx.fundSubCategory ?: "Small Cap"
                savingsType = mfTx.subCategory ?: "Mutual Fund"
                source = mfTx.platform ?: "Groww"
                units = delta.units
                nav = mfTx.nav
                avgBuyingNav = delta.avgBuyingNav
                investedValue = delta.investedValue
                currentValue = delta.currentValue
                returns = delta.returns
                absReturn = delta.absReturn
            }
            currentDb.holdings.add(h)
        }
    }

    private fun computeUnbilledDelta(tx: Transaction): Double {
        var delta = 0.0
        if (tx.debitWithoutSign > 0) delta += tx.debitWithoutSign
        else if (tx.debit < 0) delta += abs(tx.debit)
        if (tx.credit > 0) delta -= tx.credit
        if (delta == 0.0 && tx.net != 0.0) delta = -tx.net
        return delta
    }

    @JvmStatic
    fun applyCreditCardTransactionEffect(db: FinanceDatabase?, cardName: String?, tx: Transaction?) {
        val cards = db?.creditCards ?: return
        val target = cardName?.trim().orEmpty()
        if (target.isEmpty() || tx == null) return
        val card: CreditCard = cards.firstOrNull {
            it != null && it.cardName != null && it.cardName.trim().equals(target, ignoreCase = true)
        } ?: return

        if (tx.isOffsetUnbilled) {
            val delta = computeUnbilledDelta(tx)
            var newUnbilled = card.unbilledAmount + delta
            if (card.unbilledAmount >= 0 && newUnbilled < 0) newUnbilled = 0.0
            card.unbilledAmount = round(newUnbilled * 100.0) / 100.0
        } else {
            val creditAmount = if (tx.credit > 0) tx.credit else if (tx.net > 0) tx.net else 0.0
            val newBilled = card.billedAmount - creditAmount
            if (newBilled <= 0 || abs(creditAmount - card.billedAmount) < 0.01) {
                card.billedAmount = 0.0
                card.dueDate = DateTimeHelper.advanceDateByOneMonth(card.dueDate)
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                }
                card.lastPaid = sdf.format(Date())
                card.status = "Paid"
            } else {
                card.billedAmount = round(newBilled * 100.0) / 100.0
                card.status = "Unpaid"
            }
        }
    }

    @JvmStatic
    fun revertCreditCardTransactionEffect(db: FinanceDatabase?, cardName: String?, tx: Transaction?) {
        val cards = db?.creditCards ?: return
        val target = cardName?.trim().orEmpty()
        if (target.isEmpty() || tx == null) return
        val card: CreditCard = cards.firstOrNull {
            it != null && it.cardName != null && it.cardName.trim().equals(target, ignoreCase = true)
        } ?: return

        if (tx.isOffsetUnbilled) {
            val delta = computeUnbilledDelta(tx)
            card.unbilledAmount = round(max(0.0, card.unbilledAmount - delta) * 100.0) / 100.0
        } else {
            val creditAmount = if (tx.credit > 0) tx.credit else if (tx.net > 0) tx.net else 0.0
            val wasPaid = card.billedAmount == 0.0 || "Paid".equals(card.status, ignoreCase = true)
            card.billedAmount = round((card.billedAmount + creditAmount) * 100.0) / 100.0
            if (wasPaid) {
                card.dueDate = DateTimeHelper.rollbackDateByOneMonth(card.dueDate)
                card.status = "Unpaid"
            }
        }
    }

    @JvmStatic
    fun mergeRecentLocalTransactions(context: Context, oldDb: FinanceDatabase?, newDb: FinanceDatabase?) {
        val oldList = oldDb?.transactions ?: return
        val newList = newDb?.transactions ?: return
        val now = System.currentTimeMillis()
        val hasBatchPending = OfflineSyncBridge.hasBatchPending(context)
        for (oldTx in oldList) {
            val isRecentLocal = (oldTx.id > 1000000000000L && (now - oldTx.id) < 180000L) ||
                (hasBatchPending && (oldTx.id < 0 || SyncProtocol.SYNC_STATE_DIRTY.equals(oldTx.syncState, ignoreCase = true)))
            if (!isRecentLocal) continue
            val match = newList.firstOrNull { isSameTransaction(oldTx, it) }
            if (match != null) {
                if (match.net == 0.0 && oldTx.net != 0.0) match.net = oldTx.net
                if (match.remainder == 0.0 && oldTx.remainder != 0.0) match.remainder = oldTx.remainder
                if (match.taggedCreditCard.isNullOrBlank() && !oldTx.taggedCreditCard.isNullOrBlank()) {
                    match.taggedCreditCard = oldTx.taggedCreditCard
                }
            } else {
                newList.add(0, oldTx)
                if (hasBatchPending) {
                    applyTransactionEntityBalances(newDb, oldTx, computeTransactionNet(oldTx))
                    val card = oldTx.taggedCreditCard.orEmpty().trim()
                    if (card.isNotEmpty()) {
                        applyCreditCardTransactionEffect(newDb, card, oldTx)
                    }
                }
            }
        }
    }

    @JvmStatic
    fun isSameTransaction(a: Transaction?, b: Transaction?): Boolean {
        if (a == null || b == null) return false
        if (SyncProtocol.isValidSyncId(a.syncId) && SyncProtocol.isValidSyncId(b.syncId) &&
            a.syncId.equals(b.syncId, ignoreCase = true)
        ) {
            return true
        }
        val aDebit = if (a.debit != 0.0) a.debit else if (a.debitWithoutSign > 0) -a.debitWithoutSign else 0.0
        val bDebit = if (b.debit != 0.0) b.debit else if (b.debitWithoutSign > 0) -b.debitWithoutSign else 0.0
        return eqTrim(a.date, b.date) &&
            abs(a.credit - b.credit) < 0.01 &&
            abs(aDebit - bDebit) < 0.01 &&
            eqTrim(a.subCategory, b.subCategory) &&
            eqTrim(a.account, b.account) &&
            eqTrim(a.loans, b.loans)
    }

    private fun eqTrim(s1: String?, s2: String?): Boolean =
        (s1?.trim().orEmpty()).equals(s2?.trim().orEmpty(), ignoreCase = true)
}
